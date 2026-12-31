package br.com.diecastcollector.data.receipt

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
import java.io.File
import java.time.Instant
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReceiptLayoutSampleTest {

    @Test
    fun sampleSale() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = br.com.diecastcollector.data.storage.ReceiptFileStore(context)
        val renderer = ReceiptPdfPngRenderer(store)
        val now = Instant.parse("2026-05-01T12:00:00Z")
        val document = ReceiptContentBuilder.build(
            snapshot = NegotiationSnapshot(
                negotiationId = "n1",
                source = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
                capturedAt = now,
                negotiationType = NegotiationType.SALE,
                negotiationStatus = NegotiationStatus.CLOSED,
                startedAt = now,
                closedAt = now,
                counterparty = "Comprador Exemplo",
                amount = br.com.diecastcollector.domain.model.MoneyCents(12500),
                notes = "Observação da negociação",
                items = listOf(
                    NegotiationSnapshotItem(
                        id = "i1", negotiationId = "n1", role = ReceiptItemRole.DELIVERED,
                        sortOrder = 0, exemplarId = "e1", modelName = "Twin Mill",
                        manufacturerName = "Mattel", seriesName = "Hot Wheels", scale = "1:64",
                        manufacturerCode = "HW-01", colorName = "Vermelho", variantName = "Rara",
                        condition = Condition.LOOSE, notes = "Item com observação",
                    ),
                ),
            ),
            options = ReceiptOptions(),
            identity = ReceiptIdentity(displayName = "João", collectionName = "Diecast", alias = "Diecast Store"),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
        )
        val png = renderer.renderPng(document)
        png.files.first().copyTo(File(context.getExternalFilesDir(null), "sample-sale-png.png"), overwrite = true)
        val pdf = renderer.renderPdf(document)
        pdf.files.first().copyTo(File(context.getExternalFilesDir(null), "sample-sale.pdf"), overwrite = true)
    }

    @Test
    fun sampleTrade() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = br.com.diecastcollector.data.storage.ReceiptFileStore(context)
        val renderer = ReceiptPdfPngRenderer(store)
        val now = Instant.parse("2026-05-01T12:00:00Z")
        val document = ReceiptContentBuilder.build(
            snapshot = NegotiationSnapshot(
                negotiationId = "n2",
                source = ReceiptSnapshotSource.LEGACY_AT_EMISSION,
                capturedAt = now,
                negotiationType = NegotiationType.TRADE,
                negotiationStatus = NegotiationStatus.CLOSED,
                startedAt = now,
                closedAt = now,
                counterparty = "Colega",
                amount = br.com.diecastcollector.domain.model.MoneyCents(2000),
                items = listOf(
                    NegotiationSnapshotItem(
                        id = "i1", negotiationId = "n2", role = ReceiptItemRole.DELIVERED,
                        sortOrder = 0, exemplarId = "e1", modelName = "Bone Shaker",
                        manufacturerName = "Mattel", condition = Condition.SEALED,
                        estimatedValue = br.com.diecastcollector.domain.model.MoneyCents(8000),
                        estimatedValueDate = br.com.diecastcollector.domain.model.IsoDate(java.time.LocalDate.parse("2026-12-20")),
                    ),
                    NegotiationSnapshotItem(
                        id = "i2", negotiationId = "n2", role = ReceiptItemRole.RECEIVED,
                        sortOrder = 0, exemplarId = "e2", modelName = "Twin Mill",
                        manufacturerName = "Mattel", condition = Condition.LOOSE,
                        estimatedValue = br.com.diecastcollector.domain.model.MoneyCents(6000),
                        estimatedValueDate = br.com.diecastcollector.domain.model.IsoDate(java.time.LocalDate.parse("2026-12-20")),
                    ),
                ),
            ),
            options = br.com.diecastcollector.domain.model.ReceiptOptions(includePhotos = true),
            identity = br.com.diecastcollector.domain.model.ReceiptIdentity(displayName = "João"),
            displayCode = "CP-B2C3D4E5F6A1",
            revisionNumber = 2,
        )
        val png = renderer.renderPng(document)
        png.files.first().copyTo(File(context.getExternalFilesDir(null), "sample-trade-png.png"), overwrite = true)
    }
}