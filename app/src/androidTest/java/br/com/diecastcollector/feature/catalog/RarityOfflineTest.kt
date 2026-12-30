package br.com.diecastcollector.feature.catalog

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.entity.RarityTypeEntity
import br.com.diecastcollector.domain.model.HistoryEntry
import br.com.diecastcollector.domain.model.RarityClassification
import br.com.diecastcollector.domain.model.RarityFamily
import br.com.diecastcollector.domain.model.RarityFilter
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
import br.com.diecastcollector.domain.model.RarityType
import br.com.diecastcollector.ui.theme.DiecastTheme
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Raridades em modo avião (T086, NFR-008).
 *
 * Liga o modo avião de verdade no aparelho (via shell da instrumentação) antes de cada teste
 * e confirma pela configuração do sistema que ele está ativo — sem isso o teste não prova
 * nada sobre ficar offline. Com a rede desligada, exercita classificação e filtro na UI e,
 * logo abaixo, relatório e gestão de tipos no banco local (Room em memória com o mesmo seed
 * de produção). Também confere que o app não declara a permissão de internet.
 */
class RarityOfflineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext

    @Before
    fun ligaModoAviao() {
        shell("cmd connectivity airplane-mode enable")
        val valor = shell("settings get global airplane_mode_on").trim()
        assertEquals("O modo avião precisa estar ligado para o teste valer", "1", valor)
    }

    @After
    fun desligaModoAviao() {
        shell("cmd connectivity airplane-mode disable")
    }

    @Test
    fun classificacaoFuncionaEmModoAviao() {
        var removida: RarityClassification? = null
        composeRule.setContent {
            DiecastTheme {
                RaritySection(
                    classifications = listOf(classification()),
                    exemplarClassifications = emptyList(),
                    exemplars = emptyList(),
                    itemsEnabled = true,
                    onAdd = {},
                    onEdit = {},
                    onRemove = { removida = it },
                    onAddErrorCar = {},
                    historySource = FakeHistorySource(),
                )
            }
        }

        composeRule.onNodeWithText("Chase").assertIsDisplayed()
        composeRule.onNodeWithText("Informada pelo colecionador").assertIsDisplayed()
        composeRule.onNodeWithText("Remover").performClick()
        composeRule.onAllNodesWithText("Remover")[1].performClick()

        assertEquals("c1", removida?.id)
    }

    @Test
    fun filtroFuncionaEmModoAviao() {
        var aplicado: RarityFilter? = null
        composeRule.setContent {
            DiecastTheme {
                RarityFilterSheet(
                    types = types,
                    initial = RarityFilter(),
                    onDismiss = {},
                    onApply = { aplicado = it },
                )
            }
        }

        composeRule.onNodeWithText("Busca de tesouro").performClick()
        composeRule.onNodeWithText("Chase").performClick()
        composeRule.onNodeWithText("Confirmada").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Aplicar").performClick()

        val filtro = aplicado ?: error("O filtro não foi aplicado")
        assertEquals(setOf(RarityFamily.TREASURE_HUNT), filtro.families)
        assertEquals(setOf("rarity-chase"), filtro.typeIds)
        assertEquals(setOf(RarityStatus.CONFIRMED), filtro.statuses)
    }

    @Test
    fun relatorioEGestaoDeTiposFuncionamEmModoAviao() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.rarityDao()
            runBlocking {
                // Seed de produção instalado pelo CALLBACK: o catálogo local existe offline.
                assertEquals(17, dao.allTypes().size)
                assertTrue(dao.observeTypes(includeInactive = false).first().any { it.code == "CHASE" })

                val agora = Instant.now().toEpochMilli()
                val novo = RarityTypeEntity(
                    id = "rarity-offline-teste",
                    code = "OFFLINE-TESTE",
                    name = "Tipo offline",
                    family = RarityFamily.OTHER.name,
                    targetScope = RarityTargetScope.VARIANT.name,
                    isSystem = false,
                    createdAt = agora,
                    updatedAt = agora,
                )
                dao.insertType(novo)
                assertTrue(dao.allTypes().any { it.id == novo.id })

                dao.archiveType(novo.id, agora)
                assertFalse(
                    "Tipo arquivado sai da lista ativa",
                    dao.observeTypes(includeInactive = false).first().any { it.id == novo.id },
                )
                assertFalse(
                    "Arquivado também sai da lista com inativos",
                    dao.observeTypes(includeInactive = true).first().any { it.id == novo.id },
                )
                val arquivado = dao.findType(novo.id)
                    ?: error("Tipo arquivado não pode sumir do banco")
                assertEquals(false, arquivado.isActive)
                assertTrue("Arquivamento precisa gravar a data", arquivado.archivedAt != null)

                // Relatório de raridades é consulta local: responde offline, mesmo sem dados.
                assertTrue(
                    "Sem classificações, nenhuma contagem pode somar variantes ou exemplares",
                    dao.reportCounts().all { it.variantCount == 0 && it.exemplarCount == 0 },
                )
                assertTrue(dao.reportPending().isEmpty())
                assertEquals(0, dao.distinctVariantTotal())
                assertEquals(0, dao.distinctExemplarTotal())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun appNaoDeclaraPermissaoDeInternet() {
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS,
        )
        val permissoes = info.requestedPermissions.orEmpty().toList()
        assertFalse(
            "NFR-008: o app não pode declarar ${Manifest.permission.INTERNET}, senão o offline não é garantido",
            permissoes.contains(Manifest.permission.INTERNET),
        )
        assertFalse(permissoes.contains(Manifest.permission.ACCESS_NETWORK_STATE))
    }

    // Apoio --------------------------------------------------------------

    private fun shell(comando: String): String {
        val descriptor = instrumentation.uiAutomation.executeShellCommand(comando)
        return java.io.FileInputStream(descriptor.fileDescriptor).use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        }
    }

    private fun classification() = RarityClassification(
        id = "c1",
        typeId = "rarity-chase",
        typeName = "Chase",
        typeCode = "CHASE",
        family = RarityFamily.CHASE_SPECIAL,
        variantId = "v1",
        status = RarityStatus.REPORTED,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private val types = listOf(
        RarityType(
            id = "rarity-chase",
            code = "CHASE",
            name = "Chase",
            family = RarityFamily.CHASE_SPECIAL,
            targetScope = RarityTargetScope.VARIANT,
        ),
        RarityType(
            id = "rarity-th",
            code = "TH",
            name = "Treasure Hunt",
            family = RarityFamily.TREASURE_HUNT,
            targetScope = RarityTargetScope.VARIANT,
        ),
    )

    private class FakeHistorySource : RarityHistorySource {
        override val entries: StateFlow<List<HistoryEntry>> = MutableStateFlow(emptyList())

        override fun load(classificationId: String) = Unit

        override fun clear() = Unit
    }
}
