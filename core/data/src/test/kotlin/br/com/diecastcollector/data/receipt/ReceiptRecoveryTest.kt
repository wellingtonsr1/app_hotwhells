package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * T078 — recuperação após morte/cancelamento (SPEC 040, US7/CT-718, CT-726).
 *
 * Temporários de sessão anterior são limpos na abertura; falha no meio não deixa
 * comprovante pela metade nem consome o `requestId`; nova tentativa funciona.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptRecoveryTest {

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
    public fun `abertura limpa temporarios de sessao anterior sem apagar registros`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val result = fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG)).getOrThrow()
        val leftover = fixture.fileStore.newTempFile("comprovante-antigo", "pdf").apply { writeText("resto") }

        fixture.cleaner.cleanOnStartup()

        assertThat(leftover.exists()).isFalse()
        assertThat(fixture.repository.getReceiptForNegotiation("neg-1")?.id).isEqualTo(result.receipt.id)
        assertThat(fixture.repository.getRevisions(result.receipt.id)).hasSize(1)
    }

    @Test
    public fun `morte durante geracao nao cria registro nem consome request id`(): Unit = runBlocking {
        fixture.insertNegotiation()
        var fail = true
        val interruptedRenderer = object : ReceiptPdfPngRenderer(fixture.fileStore) {
            override fun renderPng(document: br.com.diecastcollector.domain.model.ReceiptDocument): RenderedReceipt {
                if (fail) {
                    // Simula interrupção no meio: deixa um temporário no cache.
                    fixture.fileStore.newTempFile("comprovante-interrompido", "png").writeText("parcial")
                    error("interrompido")
                }
                return super.renderPng(document)
            }
        }
        val repository = ReceiptRepositoryImpl(
            database = fixture.database,
            transactionRunner = fixture.runner,
            fileStore = fixture.fileStore,
            tempCleaner = fixture.cleaner,
            snapshotRecorder = fixture.recorder,
            renderer = interruptedRenderer,
            clock = fixture.clock,
        )

        val first = repository.emit(ReceiptEmitRequest("neg-1", "req-recupera", ReceiptFormat.PNG))
        assertThat(first.isFailure).isTrue()
        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
        assertThat(fixture.fileStore.cacheDir().listFiles().orEmpty().filter { it.name.startsWith("comprovante-interrompido") })
            .isNotEmpty()

        // Reabertura limpa o temporário e a mesma solicitação pode ser repetida.
        fixture.cleaner.cleanOnStartup()
        fail = false
        val retry = repository.emit(ReceiptEmitRequest("neg-1", "req-recupera", ReceiptFormat.PNG)).getOrThrow()
        assertThat(retry.receipt.currentRevision).isEqualTo(1)
        assertThat(fixture.fileStore.cacheDir().listFiles().orEmpty().filter { it.name.startsWith("comprovante-") })
            .isEmpty()
    }
}
