package br.com.diecastcollector.data.receipt

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/**
 * T081 — desempenho do layout puro em JVM.
 *
 * Método: layout de documento com 100 itens no alvo PDF A4 e PNG 1080, sem imagens,
 * medido com `System.nanoTime` em JVM de teste (Robolectric não é aparelho de referência).
 * Os limites aqui são folgados (5 s) e valem como detecção de regressão grosseira; a
 * medição de aparelho é feita no teste instrumentado de renderização.
 */
public class ReceiptPerformanceTest {

    @Test
    public fun `layout de 100 itens termina dentro de 5 segundos em JVM`(): Unit {
        val document = buildDocument()
        val engine = ReceiptLayoutEngine()

        // Aquecimento curto para descartar custo de carregamento de classes.
        engine.layout(document, ReceiptLayoutTarget.PdfA4)

        val start = System.nanoTime()
        val pdf = engine.layout(document, ReceiptLayoutTarget.PdfA4)
        val png = engine.layout(document, ReceiptLayoutTarget.Png1080)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000

        println("ReceiptPerformanceTest: 100 itens PDF=${pdf.pages.size} páginas, PNG=${png.pages.size} partes, ${elapsedMs} ms")
        assertThat(pdf.pages).isNotEmpty()
        assertThat(png.pages).isNotEmpty()
        assertThat(elapsedMs).isLessThan(5_000L)
    }

    private fun buildDocument() = ReceiptContentBuilder.build(
        snapshot = NegotiationSnapshot(
            negotiationId = "perf",
            source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            capturedAt = Instant.parse("2026-05-01T12:00:00Z"),
            negotiationType = NegotiationType.SALE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = Instant.parse("2026-05-01T11:00:00Z"),
            closedAt = Instant.parse("2026-05-01T12:00:00Z"),
            items = List(100) { index ->
                NegotiationSnapshotItem(
                    id = "i$index",
                    negotiationId = "perf",
                    role = ReceiptItemRole.DELIVERED,
                    sortOrder = index,
                    exemplarId = "e$index",
                    modelName = "Miniatura ${index + 1}",
                    manufacturerName = "Mattel",
                    manufacturerCode = "HW-${index + 1}",
                    condition = Condition.LOOSE,
                )
            },
        ),
        options = ReceiptOptions(includePhotos = false),
        identity = ReceiptIdentity(displayName = "João"),
        displayCode = "CP-A1B2C3D4E5F6",
        revisionNumber = 1,
    )
}
