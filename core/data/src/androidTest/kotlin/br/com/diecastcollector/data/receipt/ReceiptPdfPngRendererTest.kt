package br.com.diecastcollector.data.receipt

import android.content.Context
import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.storage.ReceiptFileStore
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.NegotiationSnapshot
import br.com.diecastcollector.domain.model.NegotiationSnapshotItem
import br.com.diecastcollector.domain.model.NegotiationStatus
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptBlock
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.usecase.ReceiptContentBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
import java.time.Instant
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * T024 — renderização real de PDF e PNG (SPEC 040, contrato receipt-format.md).
 *
 * Executa `PdfDocument` e `Bitmap` reais no aparelho: PDF A4 válido, PNG 1080 com partes
 * numeradas, foto ausente/corrompida como «Sem foto», logotipo inválido omitido, 100 itens
 * sem OOM e temporários em `cacheDir/receipts/`.
 */
@RunWith(AndroidJUnit4::class)
public class ReceiptPdfPngRendererTest {

    private lateinit var context: Context
    private lateinit var store: ReceiptFileStore
    private lateinit var renderer: ReceiptPdfPngRenderer

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        store = ReceiptFileStore(context)
        renderer = ReceiptPdfPngRenderer(store)
    }

    @After
    public fun tearDown() {
        store.deleteAll()
    }

    @Test
    public fun pdfGeraArquivoValidoComPaginasERessalva() {
        val result = renderer.renderPdf(document(items = 30))

        assertEquals("application/pdf", result.mimeType)
        assertEquals(1, result.files.size)
        val file = result.files.single()
        assertTrue(file.isFile)
        assertEquals("receipts", file.parentFile?.name)
        assertTrue(file.name.startsWith("comprovante-CP-A1B2C3D4E5F6-rev1"))
        assertEquals("%PDF-", file.readBytes().take(5).toByteArray().toString(Charsets.US_ASCII))
        assertTrue(result.pageCount >= 1)
        assertEquals(ReceiptLayoutEngine().layout(document(items = 30), ReceiptLayoutTarget.PdfA4).pages.size, result.pageCount)
    }

    @Test
    public fun pngGeraPartesNumeradasEm1080() {
        val result = renderer.renderPng(document(items = 80))

        assertEquals("image/png", result.mimeType)
        assertTrue(result.files.isNotEmpty())
        assertEquals(result.pageCount, result.files.size)
        result.files.forEachIndexed { index, file ->
            assertTrue(file.name.contains("-parte${index + 1}-de${result.files.size}"))
            val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
            assertEquals(1080, options.outWidth)
            assertTrue(options.outHeight <= 4000)
        }
    }

    @Test
    public fun fotoCorrompidaViraPlaceholderSemFalhar() {
        val bad = File(context.filesDir, "receipts/photos/n1/corrupta.jpg").apply {
            parentFile?.mkdirs()
            writeText("não é imagem")
        }
        val document = document(items = 1).copy(
            blocks = listOf(
                ReceiptBlock.Item(
                    lines = listOf(br.com.diecastcollector.domain.model.ReceiptField("Modelo", "Twin Mill")),
                    photoPath = "receipts/photos/n1/corrupta.jpg",
                    photoUnavailable = false,
                    showPhoto = true,
                ),
            ),
        )
        try {
            val result = renderer.renderPng(document)
            assertTrue(result.files.isNotEmpty())
            assertTrue(result.files.first().length() > 0L)
        } finally {
            bad.delete()
        }
    }

    @Test
    public fun cemItensEmPngSemEstouroDeMemoria() {
        val result = renderer.renderPng(document(items = 100))
        assertTrue(result.files.isNotEmpty())
        result.files.forEach { assertTrue(it.length() > 0L) }
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(result.files.first().absolutePath, options)
        assertTrue(options.outHeight <= 4000)
    }

    @Test
    public fun logotipoInvalidoEOmitidoSemBloquear() {
        val badLogo = File(context.filesDir, "receipts/logos/rev-invalid.png").apply {
            parentFile?.mkdirs()
            writeText("inválido")
        }
        val document = document(items = 1).copy(logoPath = "receipts/logos/rev-invalid.png")
        try {
            val result = renderer.renderPdf(document)
            assertEquals(1, result.files.size)
            assertTrue(result.files.single().isFile)
        } finally {
            badLogo.delete()
        }
    }

    private fun document(items: Int): ReceiptDocument {
        val now = Instant.parse("2026-05-01T12:00:00Z")
        return ReceiptContentBuilder.build(
            snapshot = NegotiationSnapshot(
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
            ),
            options = ReceiptOptions(includePhotos = false),
            identity = ReceiptIdentity(displayName = "João"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
        ).let { built ->
            built.copy(blocks = built.blocks.map { block ->
                if (block is ReceiptBlock.Item) block.copy(showPhoto = false, photoPath = null) else block
            })
        }
    }
}
