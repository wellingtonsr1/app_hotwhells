package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T021/T041/T042 (base) — emissão, idempotência, revisão e atomicidade (SPEC 040).
 *
 * Usa PNG nos fluxos de banco/renderização sob Robolectric; PDF e paginação têm testes
 * próprios no layout puro e no teste instrumentado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptRepositoryTest {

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
    public fun `preview nao cria snapshot nem comprovante`(): Unit = runBlocking {
        fixture.insertNegotiation()

        val preview = fixture.repository.preparePreview("neg-1", ReceiptOptions(), ReceiptIdentity()).getOrThrow()

        assertThat(preview.hasReceipt).isFalse()
        assertThat(preview.revisionNumber).isEqualTo(1)
        assertThat(preview.snapshotSource).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION)
        assertThat(preview.displayCode).matches("CP-[0-9A-F]{12}")
        assertThat(preview.document.displayCode).isEqualTo(preview.displayCode)
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findRevisions("x")).isEmpty()
    }

    @Test
    public fun `preview bloqueia negociacao aberta cancelada ou inexistente`(): Unit = runBlocking {
        fixture.insertNegotiation(id = "open", status = "OPEN", closedAt = null)
        fixture.insertNegotiation(id = "cancelled", status = "CANCELLED")

        val open = fixture.repository.preparePreview("open", ReceiptOptions(), ReceiptIdentity())
        assertThat(open.isFailure).isTrue()
        assertThat(open.exceptionOrNull()?.message).contains("ainda não foi concluída")

        val cancelled = fixture.repository.preparePreview("cancelled", ReceiptOptions(), ReceiptIdentity())
        assertThat(cancelled.isFailure).isTrue()
        assertThat(cancelled.exceptionOrNull()?.message).contains("cancelada")

        val missing = fixture.repository.preparePreview("nope", ReceiptOptions(), ReceiptIdentity())
        assertThat(missing.isFailure).isTrue()
        assertThat(missing.exceptionOrNull()?.message).contains("não encontrada")
    }

    @Test
    public fun `primeira emissao cria comprovante e revisao 1 sem tocar em negociacao`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val negotiationBefore = fixture.database.negotiationDao().findById("neg-1")!!
        val exemplarBefore = fixture.database.exemplarDao().findById("e1")!!

        val result = fixture.repository.emit(
            ReceiptEmitRequest(
                negotiationId = "neg-1",
                requestId = "req-1",
                format = ReceiptFormat.PNG,
                options = ReceiptOptions(includeParticipants = true),
                identity = ReceiptIdentity(displayName = "João"),
            ),
        ).getOrThrow()

        assertThat(result.receipt.negotiationId).isEqualTo("neg-1")
        assertThat(result.receipt.currentRevision).isEqualTo(1)
        assertThat(result.receipt.displayCode).matches("CP-[0-9A-F]{12}")
        assertThat(result.revision.revisionNumber).isEqualTo(1)
        assertThat(result.revision.requestId).isEqualTo("req-1")
        assertThat(result.revision.format).isEqualTo(ReceiptFormat.PNG)
        assertThat(result.revision.snapshotSource).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION)
        assertThat(result.revision.identity.displayName).isEqualTo("João")
        assertThat(result.revision.contentHash).isNotEmpty()

        // Snapshot legado foi congelado na primeira emissão confirmada.
        val snapshot = fixture.database.receiptDao().findSnapshot("neg-1")!!
        assertThat(snapshot.source).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION.name)
        assertThat(fixture.database.negotiationDao().findById("neg-1")).isEqualTo(negotiationBefore)
        assertThat(fixture.database.exemplarDao().findById("e1")).isEqualTo(exemplarBefore)
        // Nenhum arquivo final fica no cache de temporários.
        val cacheFiles = fixture.fileStore.cacheDir().listFiles()?.filter { it.name.startsWith("comprovante-") }.orEmpty()
        assertThat(cacheFiles).isEmpty()
        // Resumo disponível no histórico do exemplar.
        val summaries = fixture.repository.observeReceiptForExemplar("e1").first()
        assertThat(summaries.map { it.negotiationId to it.displayCode })
            .containsExactly("neg-1" to result.receipt.displayCode)
    }

    @Test
    public fun `mesmo request id devolve mesma revisao sem duplicar`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val request = ReceiptEmitRequest(
            negotiationId = "neg-1",
            requestId = "req-idem",
            format = ReceiptFormat.PNG,
        )

        val first = fixture.repository.emit(request).getOrThrow()
        val second = fixture.repository.emit(request).getOrThrow()

        assertThat(second.receipt.id).isEqualTo(first.receipt.id)
        assertThat(second.revision.id).isEqualTo(first.revision.id)
        assertThat(fixture.database.receiptDao().findRevisions(first.receipt.id)).hasSize(1)
    }

    @Test
    public fun `reemissao com outro request id cria revisao 2 e preserva a 1`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val first = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, ReceiptOptions(includeParticipants = false)),
        ).getOrThrow()
        val firstRevision = fixture.repository.getRevision(first.revision.id)!!

        val second = fixture.repository.emit(
            ReceiptEmitRequest(
                "neg-1", "req-2", ReceiptFormat.PNG,
                ReceiptOptions(includeParticipants = true),
                ReceiptIdentity(displayName = "João"),
            ),
        ).getOrThrow()

        assertThat(second.receipt.id).isEqualTo(first.receipt.id)
        assertThat(second.receipt.displayCode).isEqualTo(first.receipt.displayCode)
        assertThat(second.receipt.currentRevision).isEqualTo(2)
        assertThat(second.revision.revisionNumber).isEqualTo(2)
        assertThat(fixture.repository.getRevision(first.revision.id)).isEqualTo(firstRevision)
        assertThat(fixture.repository.getRevisions(first.receipt.id).map { it.revisionNumber })
            .containsExactly(1, 2).inOrder()
        assertThat(second.revision.contentHash).isNotEqualTo(firstRevision.contentHash)
    }

    @Test
    public fun `emissoes simultaneas com request ids diferentes geram revisoes distintas`(): Unit = runBlocking {
        fixture.insertNegotiation()

        val results = (1..4).map { index ->
            async { fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-$index", ReceiptFormat.PNG)) }
        }.awaitAll()

        assertThat(results.all { it.isSuccess }).isTrue()
        val receiptId = results.first().getOrThrow().receipt.id
        assertThat(fixture.repository.getRevisions(receiptId).map { it.revisionNumber })
            .containsExactly(1, 2, 3, 4)
    }

    @Test
    public fun `falha no renderizador nao deixa comprovante parcial`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val brokenRenderer = object : ReceiptPdfPngRenderer(fixture.fileStore) {
            override fun renderPng(document: br.com.diecastcollector.domain.model.ReceiptDocument):
                br.com.diecastcollector.data.receipt.RenderedReceipt = error("falha simulada")
        }
        val repository = ReceiptRepositoryImpl(
            database = fixture.database,
            transactionRunner = fixture.runner,
            fileStore = fixture.fileStore,
            tempCleaner = fixture.cleaner,
            snapshotRecorder = fixture.recorder,
            renderer = brokenRenderer,
            clock = fixture.clock,
        )

        val result = repository.emit(ReceiptEmitRequest("neg-1", "req-fail", ReceiptFormat.PNG))

        assertThat(result.isFailure).isTrue()
        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
    }

    @Test
    public fun `negociacao aberta e bloqueada na emissao`(): Unit = runBlocking {
        fixture.insertNegotiation(id = "open", status = "OPEN", closedAt = null)

        val result = fixture.repository.emit(ReceiptEmitRequest("open", "req-x", ReceiptFormat.PNG))

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()?.message).contains("ainda não foi concluída")
        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("open")).isNull()
    }
}
