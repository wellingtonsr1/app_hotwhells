package br.com.diecastcollector.feature.receipts

import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test

/** T093 — cobertura do manual/rotas/ajuda para comprovantes (SPEC 040, T088–T090). */
public class ReceiptManualCoverageTest {

    private val projectRoot: File = File("..").canonicalFile
    private val manual: String = File(projectRoot, "docs/manual/MANUAL_USUARIO_COMPLETO.md").readText()
    private val index: String = File(projectRoot, "docs/manual/INDICE_FUNCIONALIDADES.md").readText()
    private val strings: String =
        File(projectRoot, "app/src/main/res/values/strings.xml").readText()
    private val navHost: String =
        File(projectRoot, "app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt").readText()

    @Test
    public fun `rotas novas estao documentadas com bloco de ajuda`(): Unit {
        assertThat(manual).contains("# 42. Comprovantes")
        assertThat(manual).contains("<!-- help\ntela: receipts/{negotiationId}\ncobre: settings/receipts\n-->")
        assertThat(manual).contains("### Elementos da tela")
        assertThat(manual).contains("### Problemas comuns")
        assertThat(index).contains("receipts/{negotiationId}")
        assertThat(index).contains("settings/receipts")
        assertThat(index).contains("42. Comprovantes")
    }

    @Test
    public fun `rotas do host usam as constantes do contrato`(): Unit {
        assertThat(navHost).contains("Destination(\"receipts/{${'$'}{RouteArgs.NEGOTIATION_ID}}\")")
        assertThat(navHost).contains("Destination(\"settings/receipts\")")
    }

    @Test
    public fun `strings receipt usadas existem no arquivo de recursos`(): Unit {
        val keys = Regex("<string name=\"(receipt_[a-z0-9_]+)\"").findAll(strings)
            .map { it.groupValues[1] }
            .toSet()
        assertThat(keys).containsAtLeast(
            "receipt_offer_title",
            "receipt_offer_emit",
            "receipt_offer_decline",
            "receipt_preferences_title",
            "receipt_action_save",
            "receipt_action_share",
            "receipt_action_print",
            "receipt_action_retry",
            "receipt_legacy_notice",
            "receipt_error_generation",
            "receipt_error_save",
            "receipt_error_invalid_logo",
        )
        assertThat(keys.size).isGreaterThan(40)
    }

    @Test
    public fun `ajuda contextual e usada nas duas telas novas`(): Unit {
        val preview = File(projectRoot, "app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt").readText()
        val prefs = File(projectRoot, "app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreferencesScreen.kt").readText()
        assertThat(preview).contains("HelpTopBarAction()")
        assertThat(prefs).contains("HelpTopBarAction()")
    }
}
