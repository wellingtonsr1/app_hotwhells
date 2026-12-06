package br.com.diecastcollector.data.diagnostics

/**
 * Redação e validação aplicadas **antes** de qualquer persistência (Spec 015, RF-3044).
 *
 * A API do logger não aceita texto livre; este objeto é a segunda barreira para mensagens
 * de exceção e para valores que chegam de campos permitidos.
 */
public object DiagnosticSanitizer {

    private val controlChars = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F]""")
    private val whitespace = Regex("""\s+""")
    private val keyValueSecret = Regex(
        """(?i)\b(preco|preço|valor|nota|observacao|observação|senha|password|passwd|token|secret|pin|authorization|chave|api[_-]?key)\b\s*[:=][^\n]*""",
    )
    private val bearer = Regex("""(?i)\bbearer\s+[A-Za-z0-9._\-]+""")
    private val currency = Regex("""R\$\s?[\d.,]+""")
    private val safeText = Regex("""[A-Za-z0-9 .,_+:/()\-]+""")
    private val safeDevice = Regex("""[A-Za-z0-9 .,_+()\-]+""")
    private val safeVersion = Regex("""[A-Za-z0-9._+\-]+""")
    private val safeExceptionType = Regex("""[A-Za-z0-9_.$]+""")

    public fun sanitizeField(field: DiagnosticField, raw: String?): String? {
        val value = raw?.trim() ?: return null
        if (value.isEmpty()) return null
        return when (field.kind) {
            DiagnosticFieldKind.INTEGER ->
                value.toLongOrNull()?.takeIf { it >= 0 }?.toString()

            DiagnosticFieldKind.DEVICE -> sanitizeDevice(value)

            DiagnosticFieldKind.VERSION ->
                value.take(field.maxLength)
                    .takeIf { safeVersion.matches(it) }

            DiagnosticFieldKind.TEXT ->
                value.replace(controlChars, "")
                    .take(field.maxLength)
                    .takeIf { it.isNotBlank() && safeText.matches(it) && !containsSensitive(it) }
        }
    }

    public fun sanitizeMessage(raw: String?): String? =
        raw?.let { redact(it).replace(whitespace, " ").trim() }
            ?.take(200)
            ?.takeIf { it.isNotBlank() }

    public fun sanitizeStack(throwable: Throwable): String? =
        runCatching { sanitizeStackText(throwable.stackTraceToString()) }.getOrNull()

    public fun sanitizeStackText(raw: String): String? =
        raw.lineSequence()
            .take(33) // mensagem + até 32 quadros
            .joinToString("\n")
            .let(::redact)
            .take(16_384)
            .takeIf { it.isNotBlank() }

    public fun sanitizeExceptionType(raw: String?): String? =
        raw?.substringBefore('\n')
            ?.trim()
            ?.take(128)
            ?.takeIf { safeExceptionType.matches(it) }

    public fun sanitizeDevice(raw: String?): String? =
        raw?.trim()
            ?.replace(controlChars, "")
            ?.take(64)
            ?.takeIf { it.isNotBlank() && safeDevice.matches(it) }

    /** Detecta padrão de valor/segredo que ainda não foi removido. */
    public fun containsSensitive(text: String): Boolean =
        keyValueSecret.containsMatchIn(text) ||
            bearer.containsMatchIn(text) ||
            currency.containsMatchIn(text)

    private fun redact(text: String): String =
        bearer.replace(text, "bearer [redacted]")
            .let { sanitized ->
                keyValueSecret.replace(sanitized) { "[redacted]" }
            }
            .let { sanitized -> currency.replace(sanitized) { "R$ [redacted]" } }
}
