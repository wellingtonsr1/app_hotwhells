package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.NegotiationType
import br.com.diecastcollector.domain.model.ReceiptItemRole
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import br.com.diecastcollector.domain.repository.NewNegotiation
import com.google.common.truth.Truth.assertThat
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T022/T036 — snapshot no fechamento (SPEC 040, FR-003/FR-005).
 *
 * Venda e troca congelam itens e valores; avaliação usada é a última até a data do
 * fechamento; foto copiada para `receipts/photos/`; falha de foto não derruba a conclusão.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class NegotiationSnapshotRecorderTest {

    private lateinit var fixture: ReceiptFixture

    @Before
    public fun setUp() {
        fixture = ReceiptFixture(InstrumentationRegistry.getInstrumentation().targetContext)
        runBlocking { fixture.seedCatalog() }
    }

    @After
    public fun tearDown() {
        fixture.close()
    }

    @Test
    public fun `venda concluida grava snapshot com item e foto congelada`(): Unit = runBlocking {
        val photo = fixture.insertPhoto("e1")
        val opened = fixture.negotiations.open(
            NewNegotiation("e1", NegotiationType.SALE, counterparty = "Ana"),
        ).getOrThrow()

        fixture.negotiations.closeSale(opened.id, MoneyCents(12_500), null).getOrThrow()

        val snapshot = fixture.database.receiptDao().findSnapshot(opened.id)!!
        assertThat(snapshot.source).isEqualTo(ReceiptSnapshotSource.NEGOTIATION_CLOSE.name)
        assertThat(snapshot.negotiationType).isEqualTo("SALE")
        assertThat(snapshot.negotiationStatus).isEqualTo("CLOSED")
        assertThat(snapshot.amountCents).isEqualTo(12_500L)
        assertThat(snapshot.counterparty).isEqualTo("Ana")
        assertThat(snapshot.closedAt).isNotNull()

        val items = fixture.database.receiptDao().findSnapshotItems(opened.id)
        assertThat(items).hasSize(1)
        val item = items.single()
        assertThat(item.role).isEqualTo(ReceiptItemRole.DELIVERED.name)
        assertThat(item.exemplarId).isEqualTo("e1")
        assertThat(item.modelName).isEqualTo("Twin Mill")
        assertThat(item.manufacturerName).isEqualTo("Mattel")
        assertThat(item.manufacturerCode).isEqualTo("HW-001")
        assertThat(item.condition).isEqualTo("LOOSE")
        assertThat(item.photoUnavailable).isFalse()
        assertThat(item.photoSnapshotPath).isNotNull()
        val stored = fixture.fileStore.resolve(item.photoSnapshotPath)!!
        assertThat(stored.isFile).isTrue()
        assertThat(item.photoSha256).isEqualTo(br.com.diecastcollector.data.storage.ReceiptFileStore.sha256(stored))
        assertThat(photo.exists()).isTrue()
    }

    @Test
    public fun `troca grava entregue e recebido com ultima avaliacao ate o fechamento`(): Unit = runBlocking {
        fixture.insertValuation("e1", 15_000, "2026-04-10")
        fixture.insertValuation("e1", 99_900, "2026-06-01")
        fixture.insertValuation("e2", 8_000, "2026-04-20")
        val opened = fixture.negotiations.open(NewNegotiation("e1", NegotiationType.TRADE)).getOrThrow()

        fixture.negotiations.closeTrade(opened.id, "e2", "Troca combinada").getOrThrow()

        val items = fixture.database.receiptDao().findSnapshotItems(opened.id)
        assertThat(items.map { it.role to it.exemplarId }).containsExactly(
            "DELIVERED" to "e1",
            "RECEIVED" to "e2",
        )
        val delivered = items.first { it.role == "DELIVERED" }
        assertThat(delivered.estimatedValueCents).isEqualTo(15_000L)
        assertThat(delivered.estimatedValueDate).isEqualTo("2026-04-10")
        val received = items.first { it.role == "RECEIVED" }
        assertThat(received.estimatedValueCents).isEqualTo(8_000L)
        assertThat(received.estimatedValueDate).isEqualTo("2026-04-20")
        assertThat(fixture.database.receiptDao().findSnapshot(opened.id)!!.receivedExemplarId)
            .isEqualTo("e2")
    }

    @Test
    public fun `falha ao copiar foto marca indisponivel e conclui a venda`(): Unit = runBlocking {
        // Linha de foto apontando para arquivo inexistente.
        val opened = fixture.negotiations.open(NewNegotiation("e1", NegotiationType.SALE)).getOrThrow()
        fixture.database.photoDao().insert(
            br.com.diecastcollector.data.db.entity.PhotoEntity(
                id = "missing",
                exemplarId = "e1",
                angle = "FRONT",
                path = "images/receipt-test/missing.jpg",
                checksum = "sha",
                isPrimary = true,
                sortOrder = 0,
                width = 1,
                height = 1,
                bytes = 1,
                capturedAt = 1L,
            ),
        )

        val result = fixture.negotiations.closeSale(opened.id, MoneyCents(5_000), null)

        assertThat(result.isSuccess).isTrue()
        val item = fixture.database.receiptDao().findSnapshotItems(opened.id).single()
        assertThat(item.photoUnavailable).isTrue()
        assertThat(item.photoSnapshotPath).isNull()
        assertThat(item.photoSha256).isNull()
    }

    @Test
    public fun `snapshot legado transitorio le dados atuais sem gravar`(): Unit = runBlocking {
        fixture.insertPhoto("e1")
        fixture.insertNegotiation(id = "legacy", status = "CLOSED", amountCents = 7_000)

        val snapshot = fixture.recorder.buildTransientSnapshot("legacy")!!

        assertThat(snapshot.source).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION)
        assertThat(snapshot.negotiationType).isEqualTo(NegotiationType.SALE)
        assertThat(snapshot.amount).isEqualTo(MoneyCents(7_000))
        assertThat(snapshot.items.single().modelName).isEqualTo("Twin Mill")
        assertThat(snapshot.items.single().photoSnapshotPath).isEqualTo("images/receipt-test/e1.jpg")
        assertThat(fixture.database.receiptDao().findSnapshot("legacy")).isNull()
        assertThat(File(fixture.fileStore.photosDir("legacy"), "e1.jpg").exists()).isFalse()
    }

    @Test
    public fun `valor negativo invalido no legado e omitido sem inventar valor`(): Unit = runBlocking {
        fixture.insertNegotiation(id = "legacy-negative", status = "CLOSED", amountCents = -100)

        val snapshot = fixture.recorder.buildTransientSnapshot("legacy-negative")!!

        assertThat(snapshot.amount).isNull()
        val document = br.com.diecastcollector.domain.usecase.ReceiptContentBuilder.build(
            snapshot = snapshot,
            options = br.com.diecastcollector.domain.model.ReceiptOptions(includeValues = true),
            identity = br.com.diecastcollector.domain.model.ReceiptIdentity(),
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 1,
        )
        assertThat(document.blocks.filterIsInstance<br.com.diecastcollector.domain.model.ReceiptBlock.SummaryLine>()
            .map { it.label })
            .doesNotContain("Valor informado na negociação")
    }

    @Test
    public fun `snapshot nao e sobrescrito se ja existir`(): Unit = runBlocking {
        fixture.insertPhoto("e1")
        fixture.insertNegotiation(id = "closed")
        fixture.recorder.record("closed")
        val before = fixture.database.receiptDao().findSnapshot("closed")!!

        val promoted = fixture.recorder.record("closed")

        assertThat(promoted).isEmpty()
        assertThat(fixture.database.receiptDao().findSnapshot("closed")).isEqualTo(before)
        assertThat(fixture.database.receiptDao().findSnapshotItems("closed")).hasSize(1)
    }
}

