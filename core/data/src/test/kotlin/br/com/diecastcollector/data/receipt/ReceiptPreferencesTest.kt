package br.com.diecastcollector.data.receipt

import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.domain.model.ReceiptEmitRequest
import br.com.diecastcollector.domain.model.ReceiptFormat
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptLogo
import br.com.diecastcollector.domain.model.ReceiptOptions
import br.com.diecastcollector.domain.model.ReceiptPreferences
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T057 — preferências em `app_setting` chave `receipts.preferences` (SPEC 040, US4). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptPreferencesTest {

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
    public fun `sem registro devolve padroes com participantes desligados`(): Unit = runBlocking {
        val preferences = fixture.repository.observePreferences().first()

        assertThat(preferences.preferredFormat).isEqualTo(ReceiptFormat.PDF)
        assertThat(preferences.options).isEqualTo(ReceiptOptions())
        assertThat(preferences.options.includeParticipants).isFalse()
        assertThat(preferences.options.includePhotos).isTrue()
        assertThat(preferences.options.includeValues).isTrue()
        assertThat(preferences.options.includeNotes).isTrue()
        assertThat(preferences.identity).isEqualTo(ReceiptIdentity())
        assertThat(preferences.logo).isNull()
    }

    @Test
    public fun `salvar e recarregar preserva formato, identidade, opcoes e logotipo`(): Unit = runBlocking {
        val logo = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        val preferences = ReceiptPreferences(
            preferredFormat = ReceiptFormat.PNG,
            identity = ReceiptIdentity("João", "Coleção", "joao"),
            options = ReceiptOptions(includeParticipants = true, includeValues = false),
            logo = logo,
        )

        fixture.repository.savePreferences(preferences).getOrThrow()

        val loaded = fixture.repository.observePreferences().first()
        assertThat(loaded).isEqualTo(preferences)
        assertThat(fixture.database.appSettingDao().findValue("receipts.preferences")).isNotNull()
    }

    @Test
    public fun `formato de impressao e logotipo invalido sao recusados`(): Unit = runBlocking {
        val print = fixture.repository.savePreferences(ReceiptPreferences(preferredFormat = ReceiptFormat.PRINT))
        assertThat(print.isFailure).isTrue()

        val tooBig = ReceiptLogo(ByteArray(256 * 1024 + 1), "image/png", 10, 10)
        assertThat(fixture.repository.savePreferences(ReceiptPreferences(logo = tooBig)).isFailure).isTrue()

        val wrongMime = ReceiptLogo(byteArrayOf(1), "image/gif", 10, 10)
        assertThat(fixture.repository.savePreferences(ReceiptPreferences(logo = wrongMime)).isFailure).isTrue()

        val tooLargeDimension = ReceiptLogo(byteArrayOf(1), "image/png", 513, 10)
        assertThat(fixture.repository.savePreferences(ReceiptPreferences(logo = tooLargeDimension)).isFailure).isTrue()

        // Nada inválido foi persistido.
        assertThat(fixture.repository.observePreferences().first()).isEqualTo(ReceiptPreferences())
    }

    @Test
    public fun `logotipo invalido nao impede a emissao`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val invalid = ReceiptLogo(ByteArray(256 * 1024 + 1), "image/gif", 999, 999)

        val result = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-logo", ReceiptFormat.PNG, logo = invalid),
        )

        assertThat(result.isSuccess).isTrue()
        val revision = result.getOrThrow().revision
        assertThat(revision.logoSnapshotPath).isNull()
        assertThat(revision.logoSha256).isNull()
        assertThat(fixture.repository.getRevisions(result.getOrThrow().receipt.id).single().revisionNumber).isEqualTo(1)
    }

    @Test
    public fun `comprovante valido congela logotipo e nao altera revisao existente`(): Unit = runBlocking {
        fixture.insertNegotiation()
        val logoA = ReceiptLogo(byteArrayOf(1, 2, 3), "image/png", 10, 10)
        val logoB = ReceiptLogo(byteArrayOf(4, 5, 6), "image/jpeg", 10, 10)

        val first = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG, logo = logoA),
        ).getOrThrow()
        val second = fixture.repository.emit(
            ReceiptEmitRequest("neg-1", "req-2", ReceiptFormat.PNG, logo = logoB),
        ).getOrThrow()

        val firstRevision = fixture.repository.getRevision(first.revision.id)!!
        val secondRevision = fixture.repository.getRevision(second.revision.id)!!
        assertThat(firstRevision.logoSnapshotPath).endsWith(".png")
        assertThat(secondRevision.logoSnapshotPath).endsWith(".jpg")
        assertThat(firstRevision.logoSnapshotPath).isNotEqualTo(secondRevision.logoSnapshotPath)
        assertThat(fixture.fileStore.resolve(firstRevision.logoSnapshotPath)!!.readBytes())
            .isEqualTo(byteArrayOf(1, 2, 3))
    }

    @Test
    public fun `limpar dados remove preferencias e registros de comprovante`(): Unit = runBlocking {
        fixture.insertNegotiation()
        fixture.repository.savePreferences(ReceiptPreferences(preferredFormat = ReceiptFormat.PNG))
        fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG))

        fixture.repository.clearAllReceiptData().getOrThrow()

        assertThat(fixture.repository.observePreferences().first()).isEqualTo(ReceiptPreferences())
        assertThat(fixture.database.receiptDao().findReceiptForNegotiation("neg-1")).isNull()
        assertThat(fixture.database.receiptDao().findSnapshot("neg-1")).isNull()
        assertThat(fixture.database.negotiationDao().findById("neg-1")).isNotNull()
    }

    @Test
    public fun `snapshot legado continua congelado para reemissoes`(): Unit = runBlocking {
        fixture.insertNegotiation()
        fixture.repository.emit(ReceiptEmitRequest("neg-1", "req-1", ReceiptFormat.PNG))
        // Alterar dados atuais depois da primeira emissão.
        fixture.database.negotiationDao().update(
            fixture.database.negotiationDao().findById("neg-1")!!.copy(counterparty = "Outra pessoa"),
        )

        val preview = fixture.repository.preparePreview("neg-1", ReceiptOptions(includeParticipants = true), ReceiptIdentity("João")).getOrThrow()

        assertThat(preview.snapshotSource).isEqualTo(ReceiptSnapshotSource.LEGACY_AT_EMISSION)
        assertThat(preview.hasReceipt).isTrue()
        assertThat(preview.document.legacyNotice).isNotNull()
        val names = preview.document.blocks
            .filterIsInstance<br.com.diecastcollector.domain.model.ReceiptBlock.FieldLine>()
            .map { it.field.value }
        assertThat(names).contains("Ana")
        assertThat(names).doesNotContain("Outra pessoa")
    }
}
