package br.com.diecastcollector.data.importexport

import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RarityStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Formato de raridade no CSV (contrato §2.1, itens 1–5; casos normativos §3).
 *
 * Só a parte textual: tipo inexistente depende do banco e é testado em `RarityImportTest`.
 */
public class RarityImportFormatTest {

    private fun values(
        raridades: String? = null,
        situacao: String? = null,
        fonte: String? = null,
    ): Map<String, String> = buildMap {
        put("fabricante", "Fabricante A")
        put("modelo", "Modelo X")
        raridades?.let { put(RarityImportFormat.COLUMN_TYPES, it) }
        situacao?.let { put(RarityImportFormat.COLUMN_STATUS, it) }
        fonte?.let { put(RarityImportFormat.COLUMN_SOURCE, it) }
    }

    @Test
    public fun `tipos sao separados por ponto e virgula`() {
        assertThat(RarityImportFormat.typeTokens("Chase; Exclusividade de loja ;;"))
            .containsExactly("Chase", "Exclusividade de loja").inOrder()
        assertThat(RarityImportFormat.typeTokens(null)).isEmpty()
    }

    @Test
    public fun `situacao ausente vale informada`() {
        assertThat(RarityImportFormat.status(null)).isEqualTo(RarityStatus.REPORTED)
        assertThat(RarityImportFormat.status("CONFIRMADA")).isEqualTo(RarityStatus.CONFIRMED)
        assertThat(RarityImportFormat.status("contestada")).isEqualTo(RarityStatus.DISPUTED)
    }

    @Test
    public fun `fonte le titulo categoria e referencia`() {
        val source = RarityImportFormat.source("Catálogo 2024|oficial|https://exemplo/catalogo")

        assertThat(source).isNotNull()
        assertThat(source!!.title).isEqualTo("Catálogo 2024")
        assertThat(source.category).isEqualTo(RaritySourceCategory.MANUFACTURER_OFFICIAL)
        assertThat(source.reference).isEqualTo("https://exemplo/catalogo")
    }

    @Test
    public fun `categoria ausente vira outra`() {
        assertThat(RarityImportFormat.source("Guia do colecionador")!!.category)
            .isEqualTo(RaritySourceCategory.OTHER)
    }

    @Test
    public fun `th informada sem fonte e aceita`() {
        assertThat(RarityImportFormat.problems(1, values(raridades = "Treasure Hunt (TH)", situacao = "informada")))
            .isEmpty()
    }

    @Test
    public fun `sth confirmada com fonte oficial e aceita`() {
        assertThat(
            RarityImportFormat.problems(
                2,
                values(
                    raridades = "Super Treasure Hunt (STH)",
                    situacao = "confirmada",
                    fonte = "Catálogo 2024|oficial|https://exemplo",
                ),
            ),
        ).isEmpty()
    }

    @Test
    public fun `confirmada com fonte de colecionador e recusada`() {
        val problems = RarityImportFormat.problems(
            3,
            values(
                raridades = "Chase",
                situacao = "confirmada",
                fonte = "Blog do colecionador|colecionador|",
            ),
        )

        assertThat(problems.map { it.code }).containsExactly(ImportErrorCode.RARITY_SOURCE_INELIGIBLE)
        assertThat(problems.single().field).isEqualTo(RarityImportFormat.COLUMN_SOURCE)
    }

    @Test
    public fun `confirmada sem fonte e recusada`() {
        val problems = RarityImportFormat.problems(
            4,
            values(raridades = "Chase", situacao = "confirmada"),
        )

        assertThat(problems.map { it.code }).containsExactly(ImportErrorCode.RARITY_SOURCE_INELIGIBLE)
    }

    @Test
    public fun `situacao desconhecida e recusada`() {
        val problems = RarityImportFormat.problems(
            5,
            values(raridades = "Chase", situacao = "talvez"),
        )

        assertThat(problems.map { it.code }).containsExactly(ImportErrorCode.RARITY_INVALID_STATUS)
    }

    @Test
    public fun `contestada sem fonte e recusada`() {
        val problems = RarityImportFormat.problems(
            8,
            values(raridades = "Chase", situacao = "contestada"),
        )

        assertThat(problems.map { it.code })
            .containsExactly(ImportErrorCode.RARITY_DISPUTE_WITHOUT_SOURCE)
    }

    @Test
    public fun `contestada com fonte e aceita`() {
        assertThat(
            RarityImportFormat.problems(
                9,
                values(
                    raridades = "Chase",
                    situacao = "contestada",
                    fonte = "Fórum de colecionadores|colecionador|",
                ),
            ),
        ).isEmpty()
    }

    @Test
    public fun `fonte exportada pelo app e aceita na volta`() {
        val problems = RarityImportFormat.problems(
            10,
            values(
                raridades = "TH",
                situacao = "confirmada",
                fonte = "Guia 2024|publicacao",
            ),
        )

        assertThat(problems).isEmpty()
    }

    @Test
    public fun `linha sem raridade nao e validada nem gera erro`() {
        assertThat(RarityImportFormat.problems(6, values())).isEmpty()
    }

    @Test
    public fun `fonte sem titulo e recusada`() {
        val problems = RarityImportFormat.problems(
            7,
            values(raridades = "Chase", situacao = "informada", fonte = "|oficial|https://exemplo"),
        )

        assertThat(problems.map { it.code }).containsExactly(ImportErrorCode.RARITY_SOURCE_INVALID)
    }
}
