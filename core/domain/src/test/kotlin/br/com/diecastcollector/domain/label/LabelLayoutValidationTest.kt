package br.com.diecastcollector.domain.label

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Legibilidade mínima e validações da prévia (T017, RN-03, RN-04, FR-4012, T19).
 *
 * O QR precisa de 20 mm de lado e de um módulo de pelo menos 0,33 mm a 300 dpi. Um bloqueio
 * tem de explicar-se: a tela mostra a mensagem e a prévia fica fechada.
 */
public class LabelLayoutValidationTest {

    private val encoder = QrEncoder { _, _ ->
        val lado = 37
        QrMatrix(lado, BooleanArray(lado * lado) { false })
    }
    private val engine = LabelLayoutEngine(encoder)

    private val item = LabelItem(
        type = LabelType.EXEMPLAR,
        entityId = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d",
        code = "HW-000123",
        name = "Porsche 911",
    )

    private fun recusa(outcome: LabelLayoutOutcome): LabelLayoutOutcome.Rejected {
        assertThat(outcome).isInstanceOf(LabelLayoutOutcome.Rejected::class.java)
        return outcome as LabelLayoutOutcome.Rejected
    }

    @Test
    public fun `QR menor que vinte milimetros e recusado com explicacao`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(qrSideMm = 16f)

        val recusa = recusa(engine.layout(config, LabelTemplates.MINIATURA, listOf(item)))

        assertThat(recusa.errors).contains(LabelLayoutError.QR_TOO_SMALL)
        assertThat(recusa.message).contains("20")
    }

    @Test
    public fun `QR com vinte milimetros e aceite`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(qrSideMm = 20f)

        val pagina = (engine.layout(config, LabelTemplates.MINIATURA, listOf(item)) as LabelLayoutOutcome.Ready).pages.single()

        assertThat(pagina.labels.single().qr!!.sideMm).isWithin(0.01f).of(20f)
    }

    @Test
    public fun `modulo impresso tem ao menos zero virgula trinta e tres milimetros em todos os modelos`() {
        LabelTemplates.all.forEach { template ->
            val pagina = (engine.layout(LabelTemplates.configFor(template), template, listOf(item)) as LabelLayoutOutcome.Ready)
                .pages
                .single()
            val qr = pagina.labels.single().qr!!

            val moduloMm = qr.sideMm / qr.matrix.size
            assertThat(moduloMm).isAtLeast(0.33f)
        }
    }

    @Test
    public fun `etiqueta 25 por 15 com QR e recusada porque o QR nao cabe`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(
            labelWidthMm = 25f,
            labelHeightMm = 15f,
        )

        val recusa = recusa(engine.layout(config, LabelTemplates.MINIATURA, listOf(item)))

        assertThat(recusa.errors).contains(LabelLayoutError.QR_TOO_SMALL)
    }

    @Test
    public fun `QR e codigo ocultos ao mesmo tempo sao recusados`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(showQr = false, showCode = false)

        val recusa = recusa(engine.layout(config, LabelTemplates.MINIATURA, listOf(item)))

        assertThat(recusa.errors).contains(LabelLayoutError.NOTHING_VISIBLE)
    }

    @Test
    public fun `sem QR o codigo passa a ser obrigatorio`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(showQr = false)

        val etiqueta = (engine.layout(config, LabelTemplates.MINIATURA, listOf(item)) as LabelLayoutOutcome.Ready)
            .pages
            .single()
            .labels
            .single()

        assertThat(etiqueta.qr).isNull()
        assertThat(etiqueta.code).isNotNull()
    }

    @Test
    public fun `sem codigo o QR fica mas o campo de codigo desaparece`() {
        val config = LabelTemplates.configFor(LabelTemplates.MINIATURA).copy(showCode = false)

        val etiqueta = (engine.layout(config, LabelTemplates.MINIATURA, listOf(item)) as LabelLayoutOutcome.Ready)
            .pages
            .single()
            .labels
            .single()

        assertThat(etiqueta.qr).isNotNull()
        assertThat(etiqueta.code).isNull()
    }

    @Test
    public fun `QR tem zona quieta reservada dentro do lado impresso`() {
        val etiqueta = (engine.layout(LabelTemplates.configFor(LabelTemplates.MINIATURA), LabelTemplates.MINIATURA, listOf(item))
            as LabelLayoutOutcome.Ready).pages.single().labels.single()

        // O codificador entrega a matriz já com 4 módulos de margem (contrato §1).
        assertThat(etiqueta.qr!!.quietZoneModules).isAtLeast(4)
    }
}
