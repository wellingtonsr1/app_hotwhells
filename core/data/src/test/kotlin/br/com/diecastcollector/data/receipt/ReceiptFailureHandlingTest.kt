package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptOptions
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T077 — falhas e novas tentativas (SPEC 040, US7/CT-709, CT-716, CT-718). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptFailureHandlingTest {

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
    public fun `foto ausente gera placeholder e emissao conclui`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val result = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, ReceiptOptions(includePhotos = true)),
        )
        assertThat(result.isSuccess).isTrue()
        // Snapshot legado sem foto: item marcado indisponível, documento sem imagem.
        val preview = fixture.repository.preparePreview("neg-1", ReceiptOptions(), ReceiptIdentity()).getOrThrow()
        val item = preview.document.blocks
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptBlock.Item>()
            .single()
        assertThat(item.photoUnavailable).isTrue()
        assertThat(item.photoPath).isNull()
    }

    @Test
    public fun `falha de renderizacao nao persiste nada e nao consome request id`(): Unit = runBlocking {
        fixture.insertNegotiation()
        var fail = true
        val flaky = object : ReceiptPdfPngRenderer(fixture.fileStore) {
            override fun renderPng(document: br.com.diecastcollector.domain.model.ReceiptDocument): RenderedReceipt {
                if (fail) error("falha de renderização")
                return super.renderPng(document)
            }
        }
        val repository = ReceiptRepositoryImpl(
            database = fixture.database,
            transactionRunner = fixture.runner,
            fileStore = fixture.fileStore,
            tempCleaner = fixture.cleaner,
            snapshotRecorder = fixture.recorder,
            renderer = flaky,
            clock = fixture.clock,
        )

        val failed = repository.emit(ReceiptEmitRequest("neg-1", "req-retry", ReceiptFormat.PNG))
        assertThat(failed.isFailure).isTrue()
        assertThat(fixture.database.receiptDao().findRevisionByRequestId("req-retry")).isNull()

        fail = false
        val ok = repository.emit(ReceiptEmitRequest("neg-1", "req-retry", ReceiptFormat.PNG))
        assertThat(ok.isSuccess).isTrue()
        assertThat(ok.getOrThrow().receipt.currentRevision).isEqualTo(1)
    }

    @Test
    public fun `request id repetido com falha anterior pode ser tentado de novo`(): Unit = runBlocking {
        fixture.insertNegotiation()
        // Identidade inválida falha antes de qualquer gravação.
        val invalidIdentity = ReceiptIdentity(displayName = "x".repeat(121))
        val failed = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, identity = invalidIdentity),
        )
        assertThat(failed.isFailure).isTrue()

        val retried = fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG))
        assertThat(retried.isSuccess).isTrue()
        assertThat(retried.getOrThrow().receipt.currentRevision).isEqualTo(1)
    }

    @Test
    public fun `cancelar previa nao cria registro`(): Unit = runBlocking {
        fixture.insertNegotiation()
        fixture.repository.preparePreview("neg-1", ReceiptOptions(), ReceiptIdentity()).getOrThrow()

        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
    }

    @Test
    public fun `erros usam mensagens em pt-BR`(): Unit = runBlocking {
        fixture.insertNegotiation(id = "open", status = "OPEN", closedAt = null)
        val open = fixture.repository.emit(ReceiptEmitRequest("open", "req-1", ReceiptFormat.PNG))
        assertThat(open.exceptionOrNull()?.message).isEqualTo("Esta negociação ainda não foi concluída.")

        fixture.insertNegotiation(id = "cancel", status = "CANCELLED")
        val cancelled = fixture.repository.emit(ReceiptEmitRequest("cancel", "req-2", ReceiptFormat.PNG))
        assertThat(cancelled.exceptionOrNull()?.message).isEqualTo("Negociação cancelada não gera comprovante.")
    }
}
