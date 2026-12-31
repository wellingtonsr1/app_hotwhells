package br.com.diecastcollector.data.receipt

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptField
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/**
 * T023/T051 — layout puro (SPEC 040, contrato receipt-format.md).
 *
 * PDF A4 595×842, PNG 1080 com até 4000 px por parte, número «Página X de Y» / «Parte X
 * de Y», ressalva em todas as páginas, 100 itens sem corte e documento sempre claro.
 */
public class ReceiptLayoutEngineTest {

    private val now: Instant = Instant.parse("2026-05-01T12:00:00Z")
    private val engine = ReceiptLayoutEngine()

    @Test
    public fun `pdf usa A4 e pagina com rodape numerado em todas as paginas`(): Unit {
        val document = document(items = 30)
        val layout = engine.layout(document, ReceiptLayoutTarget.PdfA4)

        assertThat(layout.pages.size).isGreaterThan(1)
        layout.pages.forEachIndexed { index, page ->
            assertThat(page.width).isEqualTo(595f)
            assertThat(page.height).isEqualTo(842f)
            assertThat(page.index).isEqualTo(index)
            val texts = page.operations.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            val joined = texts.joinToString(" ") { it.text }
            assertThat(joined).contains("Página ${index + 1} de ${layout.pages.size}")
            assertThat(joined).contains("Não substitui documento fiscal ou comprovante bancário")
            // Nenhuma operação desenha fora da página.
            page.operations.forEach { op ->
                when (op) {
                    is br.com.diecastcollector.domain.model.ReceiptDrawOp.Text -> {
                        assertThat(op.x).isAtLeast(0f)
                        assertThat(op.y).isAtLeast(0f)
                        assertThat(op.y).isAtMost(page.height)
                    }
                    is br.com.diecastcollector.domain.model.ReceiptDrawOp.Image -> {
                        assertThat(op.x).isAtLeast(0f)
                        assertThat(op.y).isAtLeast(0f)
                        assertThat(op.y + op.height).isAtMost(page.height + 1f)
                    }
                    is br.com.diecastcollector.domain.model.ReceiptDrawOp.Rect -> {
                        assertThat(op.y + op.height).isAtMost(page.height + 1f)
                    }
                }
            }
        }
    }

    @Test
    public fun `png usa largura 1080 e partes numeradas`(): Unit {
        val layout = engine.layout(document(items = 80), ReceiptLayoutTarget.Png1080)

        assertThat(layout.pages.size).isGreaterThan(1)
        layout.pages.forEachIndexed { index, page ->
            assertThat(page.width).isEqualTo(1080f)
            assertThat(page.height).isAtLeast(1f)
            assertThat(page.height).isAtMost(4000f)
            val texts = page.operations.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
                .joinToString(" ") { it.text }
            assertThat(texts).contains("Parte ${index + 1} de ${layout.pages.size}")
        }
        // Paleta controlada: fundo claro + faixas de marca (vermelho/preto) e bordas.
        layout.pages.flatMap { it.operations }.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Rect>()
            .forEach { rect ->
                assertThat(rect.colorArgb).isIn(
                    listOf(
                        0xFFFFFFFFL, 0xFFF2F2F2L, 0xFFCCCCCCL,
                        0xFFD3242BL, 0xFF121212L,
                    ),
                )
            }
    }

    @Test
    public fun `cem itens cabem sem estourar limite de parte`(): Unit {
        val layout = engine.layout(document(items = 100), ReceiptLayoutTarget.Png1080)

        assertThat(layout.pages).isNotEmpty()
        layout.pages.forEach { page ->
            assertThat(page.height).isAtMost(4000f)
            assertThat(page.operations).isNotEmpty()
        }
        val allText = layout.pages.flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .joinToString(" ") { it.text }
        assertThat(allText).contains("Miniatura 100")
    }

    @Test
    public fun `quinhentos itens com nomes e codigo longos quebram sem sair da pagina`(): Unit {
        val longName = "Modelo muito longo ".repeat(6).trim()
        val longCode = "ABC-1234567890-EXTENSO-DE-CODIGO-LONGO"
        val snapshot = NegotiationSnapshot(
            negotiationId = "n1",
            source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            capturedAt = now,
            negotiationType = NegotiationType.SALE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = now,
            closedAt = now,
            items = List(500) { index ->
                NegotiationSnapshotItem(
                    id = "i$index",
                    negotiationId = "n1",
                    role = ReceiptItemRole.DELIVERED,
                    sortOrder = index,
                    exemplarId = "e$index",
                    modelName = if (index == 0) longName else "Miniatura ${index + 1}",
                    manufacturerCode = if (index == 499) longCode else null,
                    condition = Condition.LOOSE,
                )
            },
        )
        val built = ReceiptContentBuilder.build(
            snapshot = snapshot,
            options = ReceiptOptions(),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
        )
        assertThat(built.blocks.filterIsInstance<ReceiptBlock.Item>()).hasSize(500)
        val document = built.copy(blocks = built.blocks.map { block ->
            if (block is ReceiptBlock.Item) block.copy(photoPath = null, photoUnavailable = false, showPhoto = false)
            else block
        })

        listOf(ReceiptLayoutTarget.PdfA4, ReceiptLayoutTarget.Png1080).forEach { target ->
            val layout = engine.layout(document, target)
            assertThat(layout.pages.size).isGreaterThan(1)
            val texts = layout.pages.flatMap { it.operations }
                .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
                .map { it.text }
            for (index in 2..500) {
                assertThat(texts.count { it == "Miniatura $index" }).isEqualTo(1)
            }
            val joined = texts.joinToString("\n")
            assertThat(joined).contains("Modelo muito longo")
            assertThat(joined).contains(longCode)
            assertThat(texts).doesNotContain("null")
            layout.pages.forEachIndexed { pageIndex, page ->
                assertThat(page.height).isAtMost(target.maxHeight)
                assertThat(page.operations).isNotEmpty()
                val pageText = page.operations
                    .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
                    .joinToString(" ") { it.text }
                val footer = if (target == ReceiptLayoutTarget.PdfA4) "Página" else "Parte"
                assertThat(pageText).contains("$footer ${pageIndex + 1} de ${layout.pages.size}")
                assertThat(pageText).contains("Não substitui documento fiscal")
                page.operations.forEach { op ->
                    when (op) {
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Text -> {
                            assertThat(op.x).isAtLeast(0f)
                            assertThat(op.y).isAtLeast(0f)
                            assertThat(op.y).isAtMost(page.height)
                        }
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Rect -> {
                            assertThat(op.x).isAtLeast(0f)
                            assertThat(op.y).isAtLeast(0f)
                            assertThat(op.y + op.height).isAtMost(page.height + 1f)
                        }
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Image -> {
                            assertThat(op.y + op.height).isAtMost(page.height + 1f)
                        }
                    }
                }
            }
        }
    }

    @Test
    public fun `foto ausente mostra placeholder sem foto`(): Unit {
        val document = document(items = 1).copy(
            blocks = listOf(
                ReceiptBlock.Item(
                    lines = listOf(ReceiptField("Modelo", "Twin Mill")),
                    photoPath = null,
                    photoUnavailable = true,
                    showPhoto = true,
                ),
            ),
        )
        val layout = engine.layout(document, ReceiptLayoutTarget.PdfA4)
        val text = layout.pages.flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .joinToString("\n") { it.text }
        assertThat(text).contains(ReceiptDocument.PLACEHOLDER_PHOTO)
    }

    @Test
    public fun `opcao sem fotos nao reserva area de imagem`(): Unit {
        val withoutPhoto = document(items = 1).copy(
            includeAppBranding = false,
            blocks = listOf(
                ReceiptBlock.Item(
                    lines = listOf(ReceiptField("Modelo", "Twin Mill")),
                    showPhoto = false,
                ),
            ),
        )
        val withPhoto = withoutPhoto.copy(
            blocks = listOf(
                ReceiptBlock.Item(
                    lines = listOf(ReceiptField("Modelo", "Twin Mill")),
                    photoPath = "receipts/photos/n1/e1.jpg",
                    showPhoto = true,
                ),
            ),
        )
        val opsWithout = engine.layout(withoutPhoto, ReceiptLayoutTarget.PdfA4).pages.flatMap { it.operations }
        val opsWith = engine.layout(withPhoto, ReceiptLayoutTarget.PdfA4).pages.flatMap { it.operations }
        assertThat(opsWithout.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Image>()).isEmpty()
        assertThat(opsWith.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Image>()).hasSize(1)
        assertThat(opsWith.size).isGreaterThan(opsWithout.size)
    }

    @Test
    public fun `documento publico oculta uuid da negociacao e revisao inicial`(): Unit {
        val secretId = "a154f3d8-85c4-4b1b-8671-3934f33910d0"
        val doc = document(items = 1).copy(negotiationId = secretId)
        val text = engine.layout(doc, ReceiptLayoutTarget.Png1080).pages
            .flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .joinToString("\n") { it.text }
        assertThat(text).doesNotContain(secretId)
        assertThat(text).doesNotContain("Negociação:")
        assertThat(text).doesNotContain("rev.")
        assertThat(text).contains("Comprovante CP-A1B2C3D4E5F6 · Parte 1 de 1")
        assertThat(text).contains("CP-A1B2C3D4E5F6")
    }

    @Test
    public fun `revisao maior que um aparece de forma discreta no rodape`(): Unit {
        val doc = document(items = 1).copy(revisionNumber = 2, negotiationId = "segredo-uuid")
        val text = engine.layout(doc, ReceiptLayoutTarget.PdfA4).pages
            .flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .joinToString("\n") { it.text }
        assertThat(text).contains("Comprovante CP-A1B2C3D4E5F6 · rev. 2 · Página 1 de 1")
        assertThat(text).contains("rev. 2 ·")
        assertThat(text).doesNotContain("segredo-uuid")
    }

    @Test
    public fun `codigo do comprovante fica em uma unica linha`(): Unit {
        val texts = engine.layout(document(items = 1), ReceiptLayoutTarget.Png1080).pages
            .flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .map { it.text }
        assertThat(texts.count { it == "CP-A1B2C3D4E5F6" }).isEqualTo(1)
        assertThat(texts.none { it.startsWith("CP-A1B2C3D4E5F6 ") }).isTrue()
    }

    @Test
    public fun `paginacao preserva cada item uma vez em todas as quantidades`(): Unit {
        listOf(1, 2, 5, 10, 20).forEach { count ->
            listOf(ReceiptLayoutTarget.PdfA4, ReceiptLayoutTarget.Png1080).forEach { target ->
                val layout = engine.layout(document(items = count), target)
                assertThat(layout.pages).isNotEmpty()
                val texts = layout.pages.flatMap { it.operations }
                    .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
                    .map { it.text }
                for (index in 1..count) {
                    assertThat(texts.count { it == "Miniatura $index" }).isEqualTo(1)
                }
                layout.pages.forEach { page ->
                    assertThat(page.operations).isNotEmpty()
                    assertThat(page.height).isAtMost(target.maxHeight)
                    page.operations.forEach { op ->
                        when (op) {
                            is br.com.diecastcollector.domain.model.ReceiptDrawOp.Text ->
                                assertThat(op.y).isAtMost(page.height)
                            is br.com.diecastcollector.domain.model.ReceiptDrawOp.Rect ->
                                assertThat(op.y + op.height).isAtMost(page.height + 1f)
                            is br.com.diecastcollector.domain.model.ReceiptDrawOp.Image ->
                                assertThat(op.y + op.height).isAtMost(page.height + 1f)
                        }
                    }
                }
            }
        }
    }

    @Test
    public fun `identidade mostra somente os campos preenchidos`(): Unit {
        val doc = document(items = 1).copy(
            identity = ReceiptIdentity(displayName = "João", collectionName = null, alias = null),
        )
        val texts = engine.layout(doc, ReceiptLayoutTarget.PdfA4).pages
            .flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .map { it.text }
        assertThat(texts).contains("Nome de exibição")
        assertThat(texts).contains("João")
        assertThat(texts).doesNotContain("Nome da coleção")
        assertThat(texts).doesNotContain("Nome comercial/apelido")
    }

    @Test
    public fun `nomes e codigo longos quebram sem sair da pagina`(): Unit {
        val longCode = "ABC-1234567890-EXTENSO"
        val doc = document(items = 1).copy(
            identity = ReceiptIdentity(
                displayName = "Nome de exibição muito longo".repeat(6).trim(),
                collectionName = "Coleção".repeat(10).trim(),
                alias = "Apelido".repeat(8).trim(),
            ),
            blocks = listOf(
                ReceiptBlock.Heading("Miniaturas vendidas"),
                ReceiptBlock.Item(
                    lines = listOf(
                        ReceiptField("Modelo", "Modelo muito longo".repeat(5).trim()),
                        ReceiptField("Fabricante", "Fabricante"),
                        ReceiptField("Código do fabricante", longCode),
                    ),
                    showPhoto = false,
                ),
            ),
        )
        listOf(ReceiptLayoutTarget.PdfA4, ReceiptLayoutTarget.Png1080).forEach { target ->
            val layout = engine.layout(doc, target)
            val texts = layout.pages.flatMap { it.operations }
                .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
                .map { it.text }
            assertThat(texts).doesNotContain("null")
            assertThat(texts).contains(longCode)
            layout.pages.forEach { page ->
                page.operations.forEach { op ->
                    when (op) {
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Text ->
                            assertThat(op.y).isAtMost(page.height)
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Rect ->
                            assertThat(op.y + op.height).isAtMost(page.height + 1f)
                        is br.com.diecastcollector.domain.model.ReceiptDrawOp.Image ->
                            assertThat(op.y + op.height).isAtMost(page.height + 1f)
                    }
                }
            }
        }
    }

    @Test
    public fun `aviso de legado aparece uma unica vez`(): Unit {
        val base = document(items = 1)
        val doc = base.copy(
            legacyNotice = ReceiptDocument.LEGACY_NOTICE,
            blocks = listOf(ReceiptBlock.Notice(ReceiptDocument.LEGACY_NOTICE)) + base.blocks,
        )
        val texts = engine.layout(doc, ReceiptLayoutTarget.Png1080).pages
            .flatMap { it.operations }
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptDrawOp.Text>()
            .map { it.text }
        assertThat(texts.count { it.contains("Dados disponíveis na primeira emissão") }).isEqualTo(1)
    }

    @Test
    public fun `nome de arquivo segue contrato`(): Unit {
        val document = document(items = 1)
        assertThat(ReceiptPdfPngRenderer.fileName(document, "pdf", null, null))
            .isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev1.pdf")
        assertThat(ReceiptPdfPngRenderer.fileName(document, "png", 2, 3))
            .isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev1-parte2-de3.png")
    }

    private fun document(items: Int): ReceiptDocument {
        val snapshot = NegotiationSnapshot(
            negotiationId = "n1",
            source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
            capturedAt = now,
            negotiationType = NegotiationType.SALE,
            negotiationStatus = NegotiationStatus.CLOSED,
            startedAt = now,
            closedAt = now,
            items = List(items) { index ->
                NegotiationSnapshotItem(
                    id = "i$index",
                    negotiationId = "n1",
                    role = ReceiptItemRole.DELIVERED,
                    sortOrder = index,
                    exemplarId = "e$index",
                    modelName = "Miniatura ${index + 1}",
                    condition = Condition.LOOSE,
                )
            },
        )
        val built = ReceiptContentBuilder.build(
            snapshot = snapshot,
            options = ReceiptOptions(),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
        )
        return built.copy(blocks = built.blocks.map { block ->
            if (block is ReceiptBlock.Item) block.copy(photoPath = null, photoUnavailable = false, showPhoto = false)
            else block
        })
    }
}
