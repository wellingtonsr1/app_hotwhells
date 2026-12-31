package br.com.diecastcollector.data.db

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptFixture
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotEntity
import br.com.diecastcollector.data.db.entity.NegotiationSnapshotItemEntity
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T021 — restrições do schema 8 (SPEC 040, data-model.md): unicidade, FK restritiva e ordem. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptDaoTest {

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
    public fun `snapshot duplicado e recusado`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val dao = fixture.database.receiptDao()
        val snapshot = NegotiationSnapshotEntity(
            negotiationId = "neg-1",
            source = "LEGACY_AT_EMISSION",
            capturedAt = 1L,
            negotiationType = "SALE",
            negotiationStatus = "CLOSED",
            startedAt = 0L,
            closedAt = 1L,
            counterparty = null,
            channel = null,
            amountCents = null,
            currency = null,
            notes = null,
            deliveredExemplarId = "e1",
            receivedExemplarId = null,
            rowVersion = 0L,
        )
        dao.insertSnapshot(snapshot)

        val duplicate = runCatching { dao.insertSnapshot(snapshot) }
        assertThat(duplicate.isFailure).isTrue()
    }

    @Test
    public fun `item duplicado por papel e ordem e recusado`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val dao = fixture.database.receiptDao()
        dao.insertSnapshot(
            NegotiationSnapshotEntity(
                negotiationId = "neg-1", source = "LEGACY_AT_EMISSION", capturedAt = 1L,
                negotiationType = "SALE", negotiationStatus = "CLOSED", startedAt = 0L, closedAt = 1L,
                counterparty = null, channel = null, amountCents = null, currency = null, notes = null,
                deliveredExemplarId = "e1", receivedExemplarId = null, rowVersion = 0L,
            ),
        )
        val item = NegotiationSnapshotItemEntity(
            id = "i1", negotiationId = "neg-1", role = "DELIVERED", sortOrder = 0,
            exemplarId = "e1", internalCode = null, modelName = "Twin Mill", manufacturerName = null,
            seriesName = null, scale = null, manufacturerCode = null, colorName = null,
            variantName = null, condition = null, quantity = 1, estimatedValueCents = null,
            estimatedValueDate = null, notes = null, photoSnapshotPath = null,
            photoSha256 = null, photoUnavailable = false,
        )
        dao.insertSnapshotItems(listOf(item))
        val duplicate = runCatching { dao.insertSnapshotItems(listOf(item.copy(id = "i2"))) }
        assertThat(duplicate.isFailure).isTrue()
    }

    @Test
    public fun `negociacao com snapshot nao pode ser excluida`(): Unit = runBlocking {
        fixture.insertNegotiation()
        fixture.recorder.record("neg-1")
        val delete = runCatching {
            fixture.database.openHelper.writableDatabase.execSQL(
                "DELETE FROM negotiation WHERE id = 'neg-1'",
            )
        }
        assertThat(delete.isFailure).isTrue()
    }
}
