package br.com.diecastcollector.feature.duplicates

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import br.com.diecastcollector.data.db.entity.CarModelEntity
import br.com.diecastcollector.data.db.entity.DuplicateOfferEntity
import br.com.diecastcollector.data.db.entity.ExemplarEntity
import br.com.diecastcollector.data.db.entity.ManufacturerEntity
import br.com.diecastcollector.data.db.entity.VariantEntity
import br.com.diecastcollector.testing.freshInstallRule
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * T031 (SPEC 039, US3): conclusão pela ficha/duplicados encerra automaticamente os anúncios
 * ativos do exemplar com motivo e vínculo, sem interação em Meus anúncios.
 */
@RunWith(AndroidJUnit4::class)
class ExemplarAdAutoCloseFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar() {
        seed()

        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Duplicados")
        composeRule.onNodeWithText("Duplicados").performClick()
        waitForText("Mattel · Twin Mill")

        composeRule.onAllNodesWithText("Negociar")[0].performClick()
        waitForText("Nova negociação")
        composeRule.onNodeWithText("Abrir negociação").performClick()
        waitForText("Negociação aberta.")
        composeRule.onNodeWithText("Concluir venda").performClick()
        waitForText("Valor recebido (R$)")
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("90,00")
        composeRule.onNodeWithText("Concluir").performClick()
        // A oferta de comprovante aparece depois da persistência (FR-745).
        waitForText("Concluir sem comprovante")
        composeRule.onNodeWithText("Concluir sem comprovante").performClick()
        waitForText("Venda concluída.")

        // Volta ao catálogo e abre Meus anúncios: os dois anúncios estão encerrados por venda.
        repeat(3) {
            if (composeRule.onAllNodesWithText("Anúncios").fetchSemanticsNodes().isNotEmpty()) return@repeat
            composeRule.runOnUiThread {
                composeRule.activity.onBackPressedDispatcher.onBackPressed()
            }
            composeRule.waitForIdle()
            Thread.sleep(500)
        }
        waitForText("Anúncios")
        composeRule.onNodeWithText("Anúncios").performClick()
        waitForText("Meus anúncios")
        waitForText("Encerrado")
        waitForText("Vendido")
        composeRule.onAllNodesWithText("Disponível").fetchSemanticsNodes().let { nodes ->
            assert(nodes.isEmpty()) { "Os anúncios ativos deveriam estar encerrados após a venda" }
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun seed(): Unit = runBlocking {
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
        try {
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
            listOf("e1", "e2", "e3").forEach { id ->
                database.exemplarDao().insert(
                    ExemplarEntity(
                        id = id, variantId = "v1", internalCode = "HW-$id", condition = "LOOSE",
                        packagingCondition = null, locationId = null, status = "OWNED",
                        notes = null, rowVersion = 0, createdAt = t, updatedAt = t,
                    ),
                )
            }
            database.duplicateDao().insertOffer(
                DuplicateOfferEntity(
                    id = "offer-e1", exemplarId = "e1", availability = "SALE",
                    condition = null, askingPriceCents = 9_000L, notes = null,
                    createdAt = t, updatedAt = t,
                ),
            )
            listOf("ad-1", "ad-2").forEach { adId ->
                database.advertisementDao().insertAdvertisement(
                    AdvertisementEntity(
                        id = adId, kind = "INDIVIDUAL", status = "AVAILABLE", template = "SPORT",
                        format = "VERTICAL", priceMode = "FIXED", createdAt = t, updatedAt = t,
                    ),
                )
                database.advertisementDao().insertItems(
                    listOf(
                        AdvertisementItemEntity(
                            id = "$adId-item-0", adId = adId, exemplarId = "e1",
                            unitPriceCents = 9_000L, quantity = 1, sortOrder = 0,
                        ),
                    ),
                )
                database.advertisementDao().insertPayments(
                    listOf(AdvertisementPaymentEntity(adId = adId, method = "PIX")),
                )
            }
        } finally {
            database.close()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
