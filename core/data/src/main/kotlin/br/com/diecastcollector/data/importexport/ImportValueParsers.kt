package br.com.diecastcollector.data.importexport

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Conversões da importação, usadas tanto na validação quanto na gravação.
 *
 * Existir em um só lugar evita o defeito clássico deste fluxo: a pré-visualização aceitar um
 * valor que a aplicação interpreta diferente. A data é lida nos dois formatos do contrato e o
 * dinheiro é convertido com `BigDecimal` para centavos — nunca `Double` (Art. I.11).
 */
internal object ImportValueParsers {

    private val BR_DATE: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT)

    /** ISO `AAAA-MM-DD` ou `dd/MM/aaaa`, ambos estritos; `null` quando não é data válida. */
    fun parseDate(raw: String): LocalDate? {
        val value = raw.trim()
        if (value.isEmpty()) return null
        return try {
            LocalDate.parse(value)
        } catch (_: DateTimeParseException) {
            try {
                LocalDate.parse(value, BR_DATE)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }

    /**
     * Converte um valor monetário do arquivo para centavos, arredondando meio-para-cima na
     * segunda casa. Devolve `null` quando não é número; negativo é devolvido como negativo
     * para o chamador recusar com o código próprio (E008).
     */
    fun toCents(raw: String): Long? {
        val value = raw.trim().replace(',', '.')
        if (value.isEmpty()) return null
        val amount = value.toBigDecimalOrNull() ?: return null
        return amount.setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .longValueExact()
    }

    /** Lista de cores secundárias: `;`, nomes aparados, vazios descartados, sem repetição. */
    fun splitSecondaryColors(raw: String?): List<String> {
        if (raw == null) return emptyList()
        return raw.split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    /**
     * Níveis de uma hierarquia separada por `>`.
     *
     * Os níveis são aparados e devolvidos **como estão**, inclusive vazios: a validação do
     * pipeline precisa enxergar `A >  > B` para recusar com E007. Quem grava só recebe linha
     * já validada e, ainda assim, descarta nível vazio por segurança.
     */
    fun splitHierarchy(raw: String?): List<String> {
        if (raw == null) return emptyList()
        return raw.split('>').map { it.trim() }
    }

    /** Converte texto para inteiro positivo do domínio de ano, ou `null`. */
    fun toYear(raw: String?): Int? = raw?.trim()?.takeIf { it.isNotEmpty() }?.toIntOrNull()

    private fun String.toBigDecimalOrNull(): BigDecimal? =
        try {
            BigDecimal(this)
        } catch (_: NumberFormatException) {
            null
        }
}
