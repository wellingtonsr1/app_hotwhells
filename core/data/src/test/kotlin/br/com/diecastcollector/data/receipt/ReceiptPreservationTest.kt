package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T068 — preservação do snapshot e das revisões (SPEC 040, US6/CT-719–721). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptPreservationTest {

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
    public fun `alterar dados atuais e foto nao muda snapshot nem revisao anterior`(): Unit = runBlocking {
        val photo = fixture.insertPhoto("e1")
        fixture.insertNegotiation()
        val first = fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG)).getOrThrow()
        val snapshotBefore = fixture.database.receiptDao().findSnapshot("neg-1")!!
        val itemBefore = fixture.database.receiptDao().findSnapshotItems("neg-1").single()
        val storedPhoto = fixture.fileStore.resolve(itemBefore.photoSnapshotPath)!!
        val storedBytes = storedPhoto.readBytes()

        // Mudanças posteriores: negociação, exemplar, foto e modelo.
        fixture.database.negotiationDao().update(
            fixture.database.negotiationDao().findById("neg-1")!!.copy(counterparty = "Outra", amountCents = 99_900),
        )
        fixture.database.openHelper.writableDatabase.execSQL(
            "UPDATE exemplar SET condition = 'SEALED', notes = 'Alterado' WHERE id = 'e1'",
        )
        photo.writeBytes(byteArrayOf(1, 2, 3))
        fixture.database.carModelDao().update(
            fixture.database.carModelDao().findById("model1")!!.copy(name = "Outro modelo"),
        )

        val second = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-2", ReceiptFormat.PNG, ReceiptOptions(includeValues = false)),
        ).getOrThrow()

        assertThat(second.receipt.id).isEqualTo(first.receipt.id)
        assertThat(second.receipt.currentRevision).isEqualTo(2)
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isEqualTo(snapshotBefore)
        assertThat(fixture.database.receiptDao().findSnapshotItems("neg-1").single().photoSnapshotPath)
            .isEqualTo(itemBefore.photoSnapshotPath)
        assertThat(fixture.fileStore.resolve(itemBefore.photoSnapshotPath)!!.readBytes()).isEqualTo(storedBytes)

        // Documento da revisão 1 continua com dados congelados e conteúdo original.
        val preview = fixture.repository.preparePreview("neg-1", ReceiptOptions(), ReceiptIdentity()).getOrThrow()
        val texts = preview.document.blocks.flatMap { block ->
            when (block) {
                is br.com.diecastcollector.domain.model.ReceiptBlock.Item -> block.lines.map { it.value }
                is br.com.diecastcollector.domain.model.ReceiptBlock.SummaryLine -> listOf(block.value)
                is br.com.diecastcollector.domain.model.ReceiptBlock.FieldLine -> listOf(block.field.value)
                else -> emptyList()
            }
        }
        assertThat(texts).contains("Twin Mill")
        assertThat(texts).contains("Solto")
        assertThat(texts).doesNotContain("Outro modelo")
        // Revisão 1 é imutável.
        val firstRevision = fixture.repository.getRevision(first.revision.id)!!
        assertThat(firstRevision.contentHash).isEqualTo(first.revision.contentHash)
    }

    @Test
    public fun `foto removida do acervo nao impede consultar nem reemitir`(): Unit = runBlocking {
        fixture.insertPhoto("e1")
        fixture.insertNegotiation()
        val first = fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG)).getOrThrow()
        // Remove a foto original do acervo; a cópia congelada do snapshot permanece.
        fixture.database.openHelper.writableDatabase.execSQL("DELETE FROM photo WHERE exemplar_id = 'e1'")

        val preview = fixture.repository.preparePreview("neg-1", ReceiptOptions(), ReceiptIdentity()).getOrThrow()
        val second = fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-2", ReceiptFormat.PNG)).getOrThrow()

        assertThat(preview.hasReceipt).isTrue()
        assertThat(preview.snapshotSource).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION)
        val item = preview.document.blocks
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptBlock.Item>()
            .single()
        assertThat(item.photoPath).isNotNull()
        assertThat(item.photoUnavailable).isFalse()
        assertThat(second.receipt.id).isEqualTo(first.receipt.id)
        assertThat(second.receipt.currentRevision).isEqualTo(2)
    }

    @Test
    public fun `legado sem snapshot cria snapshot legado na primeira emissao`(): Unit = runBlocking {
        fixture.insertNegotiation(id = "legacy")
        assertThat(fixture.database.receiptDao().findSnapshot("legacy")).isNull()

        val preview = fixture.repository.preparePreview("legacy", ReceiptOptions(), ReceiptIdentity()).getOrThrow()
        assertThat(preview.document.legacyNotice).isNotNull()
        assertThat(fixture.database.receiptDao().findSnapshot("legacy")).isNull()

        fixture.repository.emit(ReceiptEmitRequest("legacy", "req-1", ReceiptFormat.PNG)).getOrThrow()

        val snapshot = fixture.database.receiptDao().findSnapshot("legacy")!!
        assertThat(snapshot.source).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION.name)
    }
}
