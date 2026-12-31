package br.com.diecastcollector.feature.ads

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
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
 * Encerramento de anúncia pela tela Meus anúncios (SPEC 039, US1/US2/US4/US5/US7):
 * menu → motivo → confirmação → tela de negociação → retorno; desisti/outro sem negociação;
 * lote; histórico e legado.
 */
@RunWith(AndroidJUnit4::class)
class AdClosureFlowTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()
    private val freshInstall = freshInstallRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    fun encerrarComoVendidoConcluiVendaERetornaComMensagem() {
        seedAds(AdSeed("ad-1", "AVAILABLE", "e1"))

        openAds()
        openMenu()
        composeRule.onNodeWithText("Encerrar anúncio").performClick()
        waitForText("Vendido")
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_SOLD).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        waitForText("Continuar para venda")
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()
        waitForText("Encerrar anúncio como vendido")

        // Sem negociação ativa: abre a negociação existente e conclui a venda.
        composeRule.onNodeWithText("Abrir negociação").performClick()
        waitForText("Negociação aberta.")
        waitForText("Concluir venda")
        composeRule.onAllNodesWithText("Concluir venda")[0].performClick()
        waitForText("Valor recebido (R$)")
        composeRule.onAllNodes(androidx.compose.ui.test.hasSetTextAction())[0]
            .performTextInput("120,00")
        composeRule.onNodeWithText("Concluir").performClick()
        waitForText("Concluir sem comprovante")
        composeRule.onNodeWithText("Concluir sem comprovante").performClick()

        waitForText("Anúncio encerrado como vendido.")
        waitForText("Encerrado")
    }

    @Test
    fun desistiDeVenderRetiraSoOAnuncioEPermiteReativar() {
        seedAds(AdSeed("ad-1", "AVAILABLE", "e1"))

        openAds()
        openMenu()
        composeRule.onNodeWithText("Encerrar anúncio").performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_GAVE_UP).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        waitForText("Encerrar somente este anúncio?")
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()

        waitForText("Retirado")
        composeRule.onNodeWithText("Reativar").performClick()
        waitForText("Disponível")
    }

    @Test
    fun outroMotivoExigeDescricaoValida() {
        seedAds(AdSeed("ad-1", "AVAILABLE", "e1"))

        openAds()
        openMenu()
        composeRule.onNodeWithText("Encerrar anúncio").performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_OTHER).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        waitForText("Descrição do motivo")
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()
        waitForText("Informe a descrição do motivo.")
        composeRule.onNodeWithTag(AdTags.CLOSE_DESCRIPTION).performTextInput("Guardei para mim")
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()
        waitForText("Retirado")
    }

    @Test
    fun lotePedeItemOwnedEAvisaEncerramentoIntegral() {
        seedAds(AdSeed("ad-lote", "AVAILABLE", "e1", "e2"))

        openAds()
        openMenu()
        composeRule.onNodeWithText("Encerrar anúncio").performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_REASON_TRADED).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONTINUE).performClick()
        composeRule.onNodeWithTag(AdTags.CLOSE_CONFIRM).performClick()

        waitForText("Qual exemplar será negociado?")
        waitForText("O anúncio de lote inteiro será encerrado.")
        composeRule.onNodeWithTag(AdTags.CLOSE_BATCH_DIALOG).assertIsDisplayed()
        composeRule.onAllNodesWithText("HW-e1")[0].performClick()
        waitForText("Encerrar anúncio como trocado")
    }

    @Test
    fun anuncioLegadoMostraMotivoNaoInformadoEHistorico() {
        seedAds(AdSeed("ad-legado", "CLOSED", "e1"))

        openAds()
        waitForText("Motivo não informado")
        openMenu()
        composeRule.onNodeWithText("Ver histórico de encerramentos").performClick()
        waitForText("Motivo não informado. Este anúncio foi encerrado por uma versão anterior ou por uma ação antiga.")
        composeRule.onNodeWithText("Fechar").performClick()
        composeRule.onAllNodesWithText("Histórico de encerramentos").assertCountEquals(0)
    }

    private fun openAds() {
        composeRule.onNodeWithText("Catálogo").performClick()
        waitForText("Anúncios")
        composeRule.onNodeWithText("Anúncios").performClick()
        waitForText("Meus anúncios")
    }

    private fun openMenu() {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithContentDescription("Mais ações").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithContentDescription("Mais ações")[0].performClick()
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun seedAds(vararg seeds: AdSeed): Unit = runBlocking {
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
            listOf("e1", "e2").forEach { id ->
                database.exemplarDao().insert(
                    ExemplarEntity(
                        id = id, variantId = "v1", internalCode = "HW-$id", condition = "LOOSE",
                        packagingCondition = null, locationId = null, status = "OWNED", notes = null,
                        rowVersion = 0, createdAt = t, updatedAt = t,
                    ),
                )
                database.duplicateDao().insertOffer(
                    DuplicateOfferEntity(
                        id = "offer-$id", exemplarId = id, availability = "BOTH",
                        condition = null, askingPriceCents = 12_000L, notes = null,
                        createdAt = t, updatedAt = t,
                    ),
                )
            }
            seeds.forEach { seed ->
                val batch = seed.exemplarIds.size > 1
                database.advertisementDao().insertAdvertisement(
                    AdvertisementEntity(
                        id = seed.id,
                        kind = if (batch) "BATCH" else "INDIVIDUAL",
                        status = seed.status,
                        template = if (batch) "BATCH" else "SPORT",
                        format = "VERTICAL",
                        priceMode = "FIXED",
                        createdAt = t,
                        updatedAt = t,
                    ),
                )
                database.advertisementDao().insertItems(
                    seed.exemplarIds.mapIndexed { index, exemplarId ->
                        AdvertisementItemEntity(
                            id = "${seed.id}-item-$index",
                            adId = seed.id,
                            exemplarId = exemplarId,
                            unitPriceCents = 12_000L,
                            quantity = 1,
                            sortOrder = index,
                        )
                    },
                )
                database.advertisementDao().insertPayments(
                    listOf(AdvertisementPaymentEntity(adId = seed.id, method = "PIX")),
                )
            }
        } finally {
            database.close()
        }
    }

    private class AdSeed(val id: String, val status: String, vararg val exemplarIds: String)

    private companion object {
        const val TIMEOUT_MS = 30_000L
    }
}
