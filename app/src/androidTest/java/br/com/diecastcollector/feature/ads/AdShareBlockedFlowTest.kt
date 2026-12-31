package br.com.diecastcollector.feature.ads

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.MainActivity
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.AdvertisementEntity
import br.com.diecastcollector.data.db.entity.AdvertisementItemEntity
import br.com.diecastcollector.data.db.entity.AdvertisementPaymentEntity
import br.com.diecastcollector.data.db.entity.CarModelEntity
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
 * T047 (SPEC 039, US6): compartilhamento bloqueado na hora com mensagem pt-BR quando o
 * exemplar está fora do acervo ou o anúncio está encerrado, sem abrir o seletor.
 */
@RunWith(AndroidJUnit4::class)
class AdShareBlockedFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun anuncioAtivoComExemplarForaDoAcervoNaoCompartilha() {
        seed(exemplarStatus = "SOLD", adStatus = "AVAILABLE")

        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Anúncios")
        composeRule.onNodeWithText("Anúncios").performClick()
        waitForText("Meus anúncios")
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription("Mais ações").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Mais ações")[0].performClick()
        composeRule.onNodeWithText("Compartilhar").performClick()

        waitForText("Não é possível compartilhar")
    }

    @Test
    fun anuncioEncerradoNaoCompartilhaPelaLista() {
        seed(exemplarStatus = "OWNED", adStatus = "CLOSED")

        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Anúncios")
        composeRule.onNodeWithText("Anúncios").performClick()
        waitForText("Meus anúncios")
        waitForText("Encerrado")
        // O menu de anúncio encerrado não oferece Compartilhar.
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription("Mais ações").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Mais ações")[0].performClick()
        composeRule.onAllNodesWithText("Compartilhar").fetchSemanticsNodes().let { nodes ->
            assert(nodes.isEmpty()) { "Anúncio encerrado não deve oferecer Compartilhar no menu" }
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun seed(exemplarStatus: String, adStatus: String): Unit = runBlocking {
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
            database.exemplarDao().insert(
                ExemplarEntity(
                    id = "e1", variantId = "v1", internalCode = "HW-0001", condition = "LOOSE",
                    packagingCondition = null, locationId = null, status = exemplarStatus,
                    notes = null, rowVersion = 0, createdAt = t, updatedAt = t,
                ),
            )
            database.advertisementDao().insertAdvertisement(
                AdvertisementEntity(
                    id = "ad-1", kind = "INDIVIDUAL", status = adStatus, template = "SPORT",
                    format = "VERTICAL", priceMode = "FIXED", createdAt = t, updatedAt = t,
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
        } finally {
            database.close()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
