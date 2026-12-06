package br.com.diecastcollector.data.diagnostics

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiagnosticsSanitizerTest {

    @Test
    fun removeSentinelaDePrecoDaMensagem() {
        val message = DiagnosticSanitizer.sanitizeMessage(
            "Falha ao salvar. preco=999999 SENTINELA-PRECO",
        )

        assertThat(message).doesNotContain("999999")
        assertThat(message).doesNotContain("preco=")
        assertThat(message).contains("[redacted]")
    }

    @Test
    fun removeNotaTokenSenhaEBearer() {
        val message = DiagnosticSanitizer.sanitizeMessage(
            "nota: comprei por 50; token=abc123; senha=segredo; Authorization: Bearer xyz",
        )

        assertThat(message).doesNotContain("comprei")
        assertThat(message).doesNotContain("abc123")
        assertThat(message).doesNotContain("segredo")
        assertThat(message).doesNotContain("xyz")
    }

    @Test
    fun removeValorEmReais() {
        val message = DiagnosticSanitizer.sanitizeMessage("Valor pago: R$ 1.234,56")
        assertThat(message).doesNotContain("1.234,56")
        assertThat(message).contains("R$ [redacted]")
    }

    @Test
    fun stackTraceMantemCausaMasRemoveSegredo() {
        val error = IllegalStateException("senha=minha-senha token=abc123")
        error.stackTrace = arrayOf(
            StackTraceElement("br.com.diecastcollector.Fake", "run", "Fake.kt", 10),
        )

        val stack = DiagnosticSanitizer.sanitizeStack(error)

        assertThat(stack).contains("java.lang.IllegalStateException")
        assertThat(stack).contains("Fake.kt")
        assertThat(stack).doesNotContain("minha-senha")
        assertThat(stack).doesNotContain("abc123")
    }

    @Test
    fun campoDeOperacaoComTextoSensivelEhDescartado() {
        assertThat(
            DiagnosticSanitizer.sanitizeField(DiagnosticField.OPERATION, "import preco=10"),
        ).isNull()
        assertThat(
            DiagnosticSanitizer.sanitizeField(DiagnosticField.OPERATION, "import"),
        ).isEqualTo("import")
    }

    @Test
    fun campoDeTextoComCaractereInvalidoEhDescartado() {
        assertThat(
            DiagnosticSanitizer.sanitizeField(DiagnosticField.SCREEN, "settings\n{diagnostics}"),
        ).isNull()
    }

    @Test
    fun campoInteiroNaoAceitaNegativoNemTexto() {
        assertThat(DiagnosticSanitizer.sanitizeField(DiagnosticField.ROW_COUNT, "-1")).isNull()
        assertThat(DiagnosticSanitizer.sanitizeField(DiagnosticField.ROW_COUNT, "dez")).isNull()
        assertThat(DiagnosticSanitizer.sanitizeField(DiagnosticField.ROW_COUNT, "10")).isEqualTo("10")
    }

    @Test
    fun deviceEhTruncadoNuncaComSerial() {
        val device = DiagnosticSanitizer.sanitizeDevice("Google sdk_gphone64_x86_64")
        assertThat(device).isEqualTo("Google sdk_gphone64_x86_64")

        val long = DiagnosticSanitizer.sanitizeDevice("A".repeat(100))
        assertThat(long).hasLength(64)
    }

    @Test
    fun exceptionTypeAceitaNomeQualificado() {
        assertThat(
            DiagnosticSanitizer.sanitizeExceptionType("java.lang.IllegalStateException"),
        ).isEqualTo("java.lang.IllegalStateException")
        assertThat(
            DiagnosticSanitizer.sanitizeExceptionType("java.lang.IllegalStateException\nsenha=x"),
        ).isEqualTo("java.lang.IllegalStateException")
    }
}
