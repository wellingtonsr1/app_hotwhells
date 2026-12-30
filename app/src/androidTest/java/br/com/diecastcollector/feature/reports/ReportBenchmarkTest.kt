package br.com.diecastcollector.feature.reports

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.diecastcollector.testing.freshInstallRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.repository.ReportRepositoryImpl
import br.com.diecastcollector.domain.model.CollectionItemStatus
import br.com.diecastcollector.domain.model.CollectionReportStatus
import br.com.diecastcollector.domain.model.CompletionCollectionSource
import br.com.diecastcollector.domain.model.CompletionReportCalculator
import br.com.diecastcollector.domain.model.CompletionSeries
import br.com.diecastcollector.domain.model.CompletionSortOrder
import br.com.diecastcollector.domain.model.CompletionSource
import br.com.diecastcollector.domain.model.CompositionOptionsBuilder
import br.com.diecastcollector.domain.model.CompositionReportCalculator
import br.com.diecastcollector.domain.model.DuplicatesFilter
import br.com.diecastcollector.domain.model.DuplicatesReportCalculator
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingFilter
import br.com.diecastcollector.domain.model.PriceRankingReportCalculator
import br.com.diecastcollector.domain.model.ReportExemplar
import br.com.diecastcollector.domain.model.ReportGrouping
import br.com.diecastcollector.domain.model.SpendingFilter
import br.com.diecastcollector.domain.model.SpendingPeriod
import br.com.diecastcollector.domain.model.SpendingPeriodPreset
import br.com.diecastcollector.domain.model.SpendingReportCalculator
import br.com.diecastcollector.domain.model.ValuationFilter
import br.com.diecastcollector.domain.model.ValuationReportCalculator
import br.com.diecastcollector.data.importexport.ReportFormat
import br.com.diecastcollector.ui.theme.DiecastTheme
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.util.Date
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith

/**
 * T040 / FR-6304 / SC-010: base de 500 exemplares do `tools/benchmark_seed.py` no
 * `hw_test_26`. Mede abertura/renderização, filtro e exportação dos seis relatórios.
 *
 * O `seed.sql` é lido de `/data/local/tmp/t025-seed.sql` e aplicado ao banco local na
 * primeira execução (se houver menos de 500 exemplares).
 */
@RunWith(AndroidJUnit4::class)
public class ReportBenchmarkTest {

    public val composeRule = createComposeRule()
    private val freshInstall = freshInstallRule()

    @get:Rule
    public val rules: TestRule = RuleChain.outerRule(freshInstall).around(composeRule)

    @Test
    public fun aberturaFiltroEExportacaoNaBaseDe500() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME)
            .addCallback(AppDatabase.CALLBACK)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
            )
            .build()
        try {
            seedIfNeeded(db)
            val population = runBlocking { ReportRepositoryImpl(db).observePopulation().first() }
            assertThat(population.exemplars).hasSize(500)

            val exemplars = benchmarkExemplars(population.exemplars)
            val options = CompositionOptionsBuilder.from(exemplars, emptyList())
            val today = IsoDate.parseIsoOrNull("2026-03-15")!!

            val composition = measureCalc {
                CompositionReportCalculator.build(exemplars, ReportGrouping.MANUFACTURER)
            }
            val paidRanking = measureCalc {
                PriceRankingReportCalculator.build(exemplars, PriceBase.PAID)
            }
            val spending = measureCalc {
                SpendingReportCalculator.build(
                    exemplars = exemplars,
                    period = SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
                    filter = SpendingFilter(),
                    today = today,
                )
            }
            val duplicates = measureCalc {
                DuplicatesReportCalculator.build(exemplars, DuplicatesFilter())
            }
            val valuation = measureCalc {
                ValuationReportCalculator.build(
                    exemplars = exemplars,
                    filter = ValuationFilter(),
                )
            }
            val completionSource = completionSource()
            val completion = measureCalc {
                CompletionReportCalculator.build(
                    source = completionSource,
                    statusFilter = null,
                    order = CompletionSortOrder.ALPHABETICAL,
                )
            }
            val calcMs = listOf(
                composition.ms, paidRanking.ms, spending.ms,
                duplicates.ms, valuation.ms, completion.ms,
            )
            println("T040 calculo(ms)=" + calcMs.joinToString(","))

            var filterMs = 0L
            val compositionState = mutableStateOf(
                CompositionUiState(
                    loading = false,
                    baseExemplarCount = exemplars.size,
                    baseIsEmpty = false,
                    grouping = ReportGrouping.MANUFACTURER,
                    options = options,
                    report = composition.value,
                ),
            )
            val priceState = mutableStateOf(
                PriceRankingUiState(
                    loading = false,
                    baseExemplarCount = exemplars.size,
                    baseIsEmpty = false,
                    base = PriceBase.PAID,
                    options = options,
                    report = paidRanking.value,
                ),
            )
            val spendingState = mutableStateOf(
                SpendingUiState(
                    loading = false,
                    baseExemplarCount = exemplars.size,
                    baseIsEmpty = false,
                    period = SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
                    options = options,
                    report = spending.value,
                ),
            )
            val duplicatesState = mutableStateOf(
                DuplicatesUiState(
                    loading = false,
                    baseIsEmpty = false,
                    options = options,
                    report = duplicates.value,
                ),
            )
            val valuationState = mutableStateOf(
                ValuationUiState(
                    loading = false,
                    baseIsEmpty = false,
                    options = options,
                    report = valuation.value,
                ),
            )
            val completionState = mutableStateOf(
                CompletionUiState(
                    loading = false,
                    sourceIsEmpty = false,
                    order = CompletionSortOrder.ALPHABETICAL,
                    report = completion.value,
                ),
            )

            val screen = mutableStateOf<Int?>(null)
            composeRule.setContent {
                DiecastTheme {
                    when (screen.value) {
                        0 -> CompositionContent(
                            state = compositionState.value,
                            onBack = {},
                            onSelectGrouping = {},
                            onFilterChange = {},
                            onClearFilters = {},
                            onOpenGroup = {},
                            onCloseGroup = {},
                            onOpenExemplar = {},
                        )
                        1 -> PriceRankingContent(
                            state = priceState.value,
                            onBack = {},
                            onSelectBase = {},
                            onSelectOrder = {},
                            onFilterChange = {},
                            onClearFilters = {},
                            onFromDateChange = {},
                            onToDateChange = {},
                            onMinValueChange = {},
                            onMaxValueChange = {},
                            onOpenExemplar = {},
                        )
                        2 -> SpendingContent(
                            state = spendingState.value,
                            onBack = {},
                            onSelectPreset = {},
                            onCustomFromChange = {},
                            onCustomToChange = {},
                            onFilterChange = {},
                            onClearFilters = {},
                            onMinValueChange = {},
                            onMaxValueChange = {},
                            onOpenGroup = { _, _ -> },
                            onCloseGroup = {},
                            onToggleWithoutValue = {},
                            onOpenExemplar = {},
                        )
                        3 -> DuplicatesContent(
                            state = duplicatesState.value,
                            onBack = {},
                            onFilterChange = {},
                            onClearFilters = {},
                            onOpenExemplar = {},
                        )
                        4 -> ValuationContent(
                            state = valuationState.value,
                            onBack = {},
                            onSelectOrder = {},
                            onFilterChange = {},
                            onClearFilters = {},
                            onFromDateChange = {},
                            onToDateChange = {},
                            onMinValueChange = {},
                            onMaxValueChange = {},
                            onOpenExemplar = {},
                        )
                        5 -> CompletionContent(
                            state = completionState.value,
                            onBack = {},
                            onSelectStatus = {},
                            onClearFilters = {},
                            onSelectOrder = {},
                            onOpenCollection = {},
                        )
                    }
                }
            }
            composeRule.waitForIdle()

            val renderMs = mutableListOf<Long>()
            for (index in 0..5) {
                val start = System.nanoTime()
                screen.value = index
                composeRule.waitForIdle()
                renderMs += (System.nanoTime() - start) / 1_000_000
            }
            val openingMs = calcMs.mapIndexed { i, calc -> calc + renderMs[i] }
            println("T040 abertura(ms)=" + openingMs.joinToString(","))
            println("T040 render(ms)=" + renderMs.joinToString(","))

            // Filtro: aplica condição LOOSE em Minhas mais caras e re-renderiza com 500 linhas.
            screen.value = 1
            composeRule.waitForIdle()
            val filterStart = System.nanoTime()
            val filtered = PriceRankingReportCalculator.build(
                exemplars = exemplars,
                base = PriceBase.PAID,
                filter = PriceRankingFilter(condition = "LOOSE"),
            )
            priceState.value = priceState.value.copy(
                filter = PriceRankingFilter(condition = "LOOSE"),
                report = filtered,
            )
            composeRule.waitForIdle()
            filterMs = (System.nanoTime() - filterStart) / 1_000_000
            println("T040 filtro(ms)=$filterMs")

            val exportSpec = ReportExportSpec(
                title = "Benchmark T040",
                slug = "benchmark-t040",
                summaryLines = listOf(
                    "Base: 500 exemplares",
                    "Filtro: condição LOOSE",
                    "Estimativa do colecionador — não é preço de mercado.",
                ),
                tables = listOf(
                    ExportTable(
                        name = "Modelos mais valorizados",
                        headers = listOf("Código", "Modelo", "Estimado (R$)"),
                        rows = valuation.value.items.map { item ->
                            listOf(
                                item.internalCode,
                                item.modelName,
                                item.currentCents?.let { "R$ %.2f".format(it / 100.0) } ?: "—",
                            )
                        },
                        footer = "Estimativa do colecionador — não é preço de mercado.",
                    ),
                ),
            )
            val generatedAt = Date(1_700_000_000_000L)
            val exportMs = ReportFormat.entries.associateWith { format ->
                val start = System.nanoTime()
                val bytes = buildReportExportBytes(exportSpec, format, generatedAt)
                assertThat(bytes).isNotEmpty()
                (System.nanoTime() - start) / 1_000_000
            }
            println("T040 exportacao(ms)=" + exportMs.entries.joinToString(",") { "${it.key}:${it.value}" })

            openingMs.forEachIndexed { i, ms ->
                com.google.common.truth.Truth.assertWithMessage(
                    "Abertura do relatório $i acima de 2 s: $ms ms",
                ).that(ms).isAtMost(2_000L)
            }
            com.google.common.truth.Truth.assertWithMessage(
                "Filtro acima de 1 s: $filterMs ms",
            ).that(filterMs).isAtMost(1_000L)
            exportMs.forEach { (format, ms) ->
                com.google.common.truth.Truth.assertWithMessage(
                    "Exportação $format acima de 5 s: $ms ms",
                ).that(ms).isAtMost(5_000L)
            }
        } finally {
            db.close()
        }
    }

    private data class Measured<T>(val value: T, val ms: Long)

    private fun <T> measureCalc(block: () -> T): Measured<T> {
        val start = System.nanoTime()
        val value = block()
        return Measured(value, (System.nanoTime() - start) / 1_000_000)
    }

    private fun seedIfNeeded(db: AppDatabase) {
        val sql = db.openHelper.readableDatabase
        val count = sql.query("SELECT COUNT(*) FROM exemplar").use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
        }
        if (count >= 500) return
        val file = File("/data/local/tmp/t025-seed.sql")
        check(file.isFile) { "Seed ausente: ${file.absolutePath}" }
        val writable = db.openHelper.writableDatabase
        file.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("--") }
            .forEach { statement -> writable.execSQL(statement) }
    }

    private fun benchmarkExemplars(base: List<ReportExemplar>): List<ReportExemplar> =
        base.mapIndexed { index, exemplar ->
            val month = (index % 2) + 1
            val day = 1 + (index % 27)
            val date = "2026-0$month-${day.toString().padStart(2, '0')}"
            exemplar.copy(
                seriesId = "s${index % 10}",
                seriesName = "Série ${index % 10}",
                acquisitionDate = date,
                acquisitionPriceCents = 1000L + index * 10L,
                acquisitionShippingCents = 100L,
                acquisitionDiscountCents = 0L,
                valuationValueCents = 1200L + index * 12L,
                valuationDate = "2026-03-01",
                valuationSource = "Benchmark",
                offerAvailability = if (index < 100) "SALE" else null,
                activeNegotiationType = null,
                activeNegotiationStatus = null,
                variantId = base[index - (index % 2)].variantId,
            )
        }

    private fun completionSource(): CompletionSource = CompletionSource(
        collections = (0 until 20).map { c ->
            CompletionCollectionSource(
                id = "col$c",
                name = "Coleção $c",
                items = (0 until 25).map { i ->
                    val owned = if (i % 2 == 0) 1 else c % 2
                    CollectionItemStatus(
                        itemId = "ci-$c-$i",
                        collectionId = "col$c",
                        variantId = "v${(c * 25 + i) % 500}",
                        label = "Modelo ${c * 25 + i}",
                        expected = 1,
                        ownedExemplars = owned,
                    )
                },
                seriesIds = setOf("s${c % 10}"),
            )
        },
        series = (0 until 20).map { s -> CompletionSeries("s$s", "Série $s", "Hot Wheels") },
    )
}
