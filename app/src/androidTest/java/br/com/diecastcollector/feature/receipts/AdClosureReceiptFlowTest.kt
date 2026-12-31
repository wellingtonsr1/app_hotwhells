package br.com.diecastcollector.feature.receipts

import android.content.ContentUris
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.AppSettingEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.DuplicateOfferEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.feature.ads.AdTags
import br.com.diecastcollector.testing.freshInstallRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * 040-A — emitir e reemitir comprovante pelo Histórico de encerramentos do anúncio,
 * com o exemplar fora do acervo ativo (FR-746a, cenários 5–6 da US3).
 */
@RunWith(AndroidJUnit4::class)
public class AdClosureReceiptFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    public val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @After
    public fun tearDown() {
        deleteExportedImages()
    }

    @Test
    fun emitirEReemitirPeloHistoricoComExemplarForaDoAcervoAtivo() {
        seedAds()
        val movementsBefore = movementCount()

        // 1. Conclui a venda pelo anúncio sem emitir a oferta pós-conclusão.
        openAds()
        openMenu()
        composeRule.onNodeWithText("Encerrar anúncio").performClick()
        waitForText("Vendido")
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_SOLD).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        waitForText("Continuar para venda")
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()
        waitForText("Encerrar anúncio como vendido")
        composeRule.onNodeWithText("Abrir negociação").performClick()
        waitForText("Negociação aberta.")
        waitForText("Concluir venda")
        composeRule.onAllNodesWithText("Concluir venda")[0].performClick()
        waitForText("Valor recebido (R$)")
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("120,00")
        composeRule.onNodeWithText("Concluir").performClick()
        waitForText("Concluir sem comprovante")
        composeRule.onNodeWithText("Concluir sem comprovante").performClick()
        waitForText("Anúncio encerrado como vendido.")

        assertThat(exemplarStatus("e1")).isEqualTo("SOLD")
        val negotiationId = closureNegotiationId("ad-1")
        assertThat(negotiationId).isNotEmpty()
        assertThat(receiptState(negotiationId)).isNull()

        // 2. Abre o histórico do anúncio e emite pelo vínculo do encerramento.
        openMenu()
        composeRule.onNodeWithText("Ver histórico de encerramentos").performClick()
        waitForText("Emitir comprovante")
        composeRule.onNodeWithText("Emitir comprovante").performClick()
        waitForReceiptReady()
        composeRule.onNodeWithTag(ReceiptTags.ACTION_SAVE).performClick()
        waitForText("Comprovante salvo.")

        val first = receiptState(negotiationId)
        assertThat(first).isNotNull()
        assertThat(first!!.currentRevision).isEqualTo(1)
        assertThat(first.revisions).isEqualTo(1)

        // 3. Volta: o diálogo continua no mesmo ponto e agora mostra «Ver comprovante».
        pressBack()
        waitForText("Ver comprovante")
        composeRule.onNodeWithText("Ver comprovante").performClick()
        waitForReceiptReady()
        composeRule.onNodeWithTag(ReceiptTags.ACTION_SAVE).performClick()
        waitForText("Comprovante salvo.")

        val second = receiptState(negotiationId)
        assertThat(second).isNotNull()
        assertThat(second!!.displayCode).isEqualTo(first.displayCode) // mesmo código de exibição
        assertThat(second.currentRevision).isEqualTo(2)
        assertThat(second.revisions).isEqualTo(2)

        pressBack()
        waitForText("Ver comprovante")

        // 4. Nada mudou no exemplar, no anúncio, no encerramento ou no financeiro.
        assertThat(exemplarStatus("e1")).isEqualTo("SOLD")
        assertThat(advertisementStatus("ad-1")).isEqualTo("CLOSED")
        assertThat(closureCount("ad-1")).isEqualTo(1)
        assertThat(movementCount()).isEqualTo(movementsBefore)
    }

    private fun openAds() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Anúncios")
        composeRule.onNodeWithText("Anúncios").performClick()
        waitForText("Meus anúncios")
    }

    private fun openMenu() {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription("Mais ações")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Mais ações")[0].performClick()
    }

    private fun waitForReceiptReady() {
        composeRule.waitUntil(TIMEOUT_MS) {
            runCatching {
                composeRule.onNodeWithTag(ReceiptTags.ACTION_SAVE).assertIsEnabled()
            }.isSuccess
        }
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    // ------------------------------------------------------------------ banco

    private fun seedAds(): Unit = runBlocking {
        withDb { database ->
            val t = 0L
            database.manufacturerDao().insert(ManufacturerEntity("m1", "Mattel", null, null, t, t))
            database.carModelDao().insert(
                CarModelEntity(
                    id = "model1", manufacturerId = "m1", name = "Twin Mill", scale = "1:64",
                    brandId = null, realVehicleId = null, bodyType = null, material = null,
                    countryOfManufacture = null, notes = null, archivedAt = null,
                    createdAt = t, updatedAt = t,
                ),
            )
            database.variantDao().insert(
                VariantEntity(
                    id = "v1", modelId = "model1", fingerprint = "fp-v1", seriesId = null,
                    primaryColorId = null, wheelsType = null, baseType = null, decoration = null,
                    releaseYear = 2024, collectionNumber = null, seriesNumber = null,
                    edition = null, manufacturerCode = null, packagingType = null,
                    archivedAt = null, createdAt = t, updatedAt = t,
                ),
            )
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = "e1", variantId = "v1", internalCode = "HW-e1", condition = "LOOSE",
                    packagingCondition = null, locationId = null, status = "OWNED", notes = null,
                    rowVersion = 0, createdAt = t, updatedAt = t,
                ),
            )
            database.duplicateDao().insertOffer(
                DuplicateOfferEntity(
                    id = "offer-e1", exemplarId = "e1", availability = "BOTH",
                    condition = null, askingPriceCents = 12_000L, notes = null,
                    createdAt = t, updatedAt = t,
                ),
            )
            database.advertisementDao().insertAdvertisement(
                AdvertisementEntity(
                    id = "ad-1", kind = "INDIVIDUAL", status = "AVAILABLE",
                    template = "SPORT", format = "VERTICAL", priceMode = "FIXED",
                    createdAt = t, updatedAt = t,
                ),
            )
            database.advertisementDao().insertItems(
                listOf(
                    AdvertisementItemEntity(
                        id = "ad-1-item-0", adId = "ad-1", exemplarId = "e1",
                        unitPriceCents = 12_000L, quantity = 1, sortOrder = 0,
                    ),
                ),
            )
            database.advertisementDao().insertPayments(
                listOf(AdvertisementPaymentEntity(adId = "ad-1", method = "PIX")),
            )
            // Formato PNG para o Salvar gravar direto na galeria, sem seletor SAF.
            database.appSettingDao().put(
                AppSettingEntity(key = "receipts.preferences", value = """{"preferredFormat":"PNG"}"""),
            )
        }
    }

    private fun exemplarStatus(id: String): String? = readDb { db ->
        db.exemplarDao().findById(id)?.status
    }

    private fun advertisementStatus(id: String): String? = readDb { db ->
        db.advertisementDao().findById(id)?.status
    }

    private fun closureCount(adId: String): Int = readDb { db ->
        db.advertisementDao().closuresFor(adId).size
    }

    private fun closureNegotiationId(adId: String): String = readDb { db ->
        db.advertisementDao().closuresFor(adId).firstOrNull()?.negotiationId.orEmpty()
    }

    private data class ReceiptState(val displayCode: String, val currentRevision: Int, val revisions: Int)

    private fun receiptState(negotiationId: String): ReceiptState? = readDb { db ->
        val receipt = db.receiptDao().findReceiptForNegotiation(negotiationId) ?: return@readDb null
        ReceiptState(
            displayCode = receipt.displayCode,
            currentRevision = receipt.currentRevision,
            revisions = db.receiptDao().findRevisions(receipt.id).size,
        )
    }

    private fun movementCount(): Int = readDb { db ->
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM movement").use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun <T> readDb(block: suspend (AppDatabase) -> T): T = runBlocking {
        withDb(block)
    }

    private suspend fun <T> withDb(block: suspend (AppDatabase) -> T): T {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addCallback(AppDatabase.CALLBACK)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9,
            )
            .build()
        return try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun deleteExportedImages() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME),
            "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
            arrayOf("comprovante-%"),
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val uri = ContentUris.withAppendedId(collection, cursor.getLong(0))
                context.contentResolver.delete(uri, null, null)
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}
