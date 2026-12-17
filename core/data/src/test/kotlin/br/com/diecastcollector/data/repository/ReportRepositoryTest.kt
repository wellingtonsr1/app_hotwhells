package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.domain.model.CompositionFilter
import br.com.diecastcollector.domain.model.CompositionReportCalculator
import br.com.diecastcollector.domain.model.DuplicatesReportCalculator
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.PriceBase
import br.com.diecastcollector.domain.model.PriceRankingReportCalculator
import br.com.diecastcollector.domain.model.ReportGrouping
import br.com.diecastcollector.domain.model.SpendingPeriod
import br.com.diecastcollector.domain.model.SpendingPeriodPreset
import br.com.diecastcollector.domain.model.SpendingReportCalculator
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * RF01 na camada de dados (T011, itens 1–5): a população real do `ReportDao` alimenta a
 * agregação com todos os status (PD-01) e filtros por dimensão.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReportRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ReportRepositoryImpl

    @Before
    public fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .build()
        repository = ReportRepositoryImpl(database)
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `populacao real agrega fabricante serie escala e modelos`(): Unit = runBlocking {
        seed()

        val population = repository.observePopulation().first()
        assertThat(population.exemplars).hasSize(4)
        assertThat(population.exemplars.map { it.status })
            .containsExactly("OWNED", "SOLD", "TRADED", "ARCHIVED")
        assertThat(population.locations.map { it.id }).containsExactly("loc1", "loc2")

        val byManufacturer = CompositionReportCalculator.build(
            population.exemplars,
            ReportGrouping.MANUFACTURER,
            locations = population.locations,
        )
        assertThat(byManufacturer.totalModels).isEqualTo(3)
        assertThat(byManufacturer.totalExemplars).isEqualTo(4)
        assertThat(byManufacturer.exitedCount).isEqualTo(3)
        assertThat(byManufacturer.groups.map { it.label }).containsExactly("Hot Wheels", "Matchbox").inOrder()
        assertThat(byManufacturer.groups[0].distinctModels).isEqualTo(2)
        assertThat(byManufacturer.groups[0].exemplars).isEqualTo(3)
        assertThat(byManufacturer.groups[0].percentTenths).isEqualTo(750L)
        assertThat(byManufacturer.groups[1].exemplars).isEqualTo(1)
        assertThat(byManufacturer.groups[1].percentTenths).isEqualTo(250L)

        val bySeries = CompositionReportCalculator.build(
            population.exemplars,
            ReportGrouping.SERIES,
        )
        // Mesmo com 2 exemplares cada, «Sem série» tem 2 modelos contra 1 de Mainline;
        // o desempate é por modelos (FR-6024).
        assertThat(bySeries.groups.map { it.label }).containsExactly("Sem série", "Mainline").inOrder()
        assertThat(bySeries.groups[0].distinctModels).isEqualTo(2)
        assertThat(bySeries.groups[1].exemplars).isEqualTo(2)

        val byScale = CompositionReportCalculator.build(
            population.exemplars,
            ReportGrouping.SCALE,
        )
        assertThat(byScale.groups.map { it.label }).containsExactly("1:64", "1:18").inOrder()

        val bySubLocation = CompositionReportCalculator.build(
            population.exemplars,
            ReportGrouping.MANUFACTURER,
            filter = CompositionFilter(locationId = "loc1"),
            locations = population.locations,
        )
        assertThat(bySubLocation.totalExemplars).isEqualTo(1)
        assertThat(bySubLocation.consideredExemplars.single().exemplarId).isEqualTo("e1")
    }

    @Test
    public fun `banco vazio nao inventa grupos nem zero por cento`(): Unit = runBlocking {
        val population = repository.observePopulation().first()
        val report = CompositionReportCalculator.build(population.exemplars, ReportGrouping.MANUFACTURER)

        assertThat(population.exemplars).isEmpty()
        assertThat(report.isEmpty).isTrue()
        assertThat(report.groups).isEmpty()
        assertThat(report.totalExemplars).isEqualTo(0)
    }

    @Test
    public fun `ranking real usa ultima avaliacao e custo total da aquisicao`(): Unit = runBlocking {
        seed()

        val population = repository.observePopulation().first()
        val estimated = PriceRankingReportCalculator.build(population.exemplars, PriceBase.ESTIMATED)
        assertThat(estimated.items.map { it.internalCode }).containsExactly("HW-1", "HW-3").inOrder()
        assertThat(estimated.items.map { it.baseValueCents }).containsExactly(13000L, 8000L).inOrder()
        assertThat(estimated.withoutBaseValueCount).isEqualTo(2)
        val hw1Estimated = estimated.items.first { it.internalCode == "HW-1" }
        assertThat(hw1Estimated.paidCents).isEqualTo(10300L)
        assertThat(hw1Estimated.estimatedCents).isEqualTo(13000L)
        assertThat(hw1Estimated.differenceCents).isEqualTo(2700L)
        assertThat(estimated.items.first { it.internalCode == "HW-3" }.differenceCents).isNull()

        val paid = PriceRankingReportCalculator.build(population.exemplars, PriceBase.PAID)
        assertThat(paid.items.map { it.internalCode }).containsExactly("HW-1", "HW-2").inOrder()
        assertThat(paid.items.map { it.baseValueCents }).containsExactly(10300L, 5000L).inOrder()
        assertThat(paid.withoutBaseValueCount).isEqualTo(2)
        assertThat(paid.items.first { it.internalCode == "HW-2" }.differenceCents).isNull()
    }

    @Test
    public fun `gastos reais somam aquisicoes do periodo e separam sem valor`(): Unit = runBlocking {
        seed()

        val population = repository.observePopulation().first()
        val report = SpendingReportCalculator.build(
            exemplars = population.exemplars,
            period = SpendingPeriod(SpendingPeriodPreset.CURRENT_YEAR),
            today = IsoDate.parseIsoOrNull("2026-03-15")!!,
        )

        assertThat(report.totalCents).isEqualTo(15300L)
        assertThat(report.purchases).isEqualTo(2)
        assertThat(report.withoutValue.map { it.internalCode }).containsExactly("HW-3")
        assertThat(report.byManufacturer.single().totalCents).isEqualTo(15300L)
        assertThat(report.bySeries.sumOf { it.totalCents }).isEqualTo(report.totalCents)
        assertThat(report.byMonth.map { it.yearMonth })
            .containsExactly("2026-01", "2026-02", "2026-03").inOrder()
        assertThat(report.byMonth.map { it.totalCents })
            .containsExactly(15300L, 0L, 0L).inOrder()
        assertThat(report.comparison?.previousTotalCents).isEqualTo(0L)
        assertThat(report.comparison?.percentTenths).isNull()
        assertThat(report.byMonth.flatMap { it.members }.map { it.exemplarId }.distinct())
            .containsExactly("e1", "e2")
    }

    @Test
    public fun `duplicatas reais agrupam variante e separam disponibilidade de negociacao`(): Unit = runBlocking {
        seed()
        val db = database.openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v4', 'cm1', 'fp4', 's1', NULL, NULL, NULL, NULL, 2024, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO exemplar (id, variant_id, internal_code, condition, packaging_condition, " +
                "location_id, status, notes, row_version, created_at, updated_at) " +
                "VALUES ('e5', 'v4', 'HW-4', 'SEALED', NULL, NULL, 'OWNED', NULL, 0, 5, 5)",
        )
        db.execSQL(
            "INSERT INTO duplicate_offer (id, exemplar_id, availability, condition, asking_price_cents, notes, created_at, updated_at) " +
                "VALUES ('o1', 'e1', 'SALE', NULL, 7000, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO duplicate_offer (id, exemplar_id, availability, condition, asking_price_cents, notes, created_at, updated_at) " +
                "VALUES ('o2', 'e2', 'UNAVAILABLE', NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO negotiation (id, exemplar_id, type, counterparty, channel, status, started_at, " +
                "closed_at, amount_cents, currency, notes, received_exemplar_id) " +
                "VALUES ('n1', 'e1', 'SALE', NULL, NULL, 'OPEN', 0, NULL, NULL, NULL, NULL, NULL)",
        )

        val population = repository.observePopulation().first()
        val report = DuplicatesReportCalculator.build(population.exemplars)

        assertThat(population.exemplars).hasSize(5)
        assertThat(report.groups.map { it.variantId }).containsExactly("v1")
        val group = report.groups.single()
        assertThat(group.total).isEqualTo(2)
        assertThat(group.available).isEqualTo(1)
        assertThat(group.exemplars.map { it.internalCode }).containsExactly("HW-1", "HW-2").inOrder()
        val e1 = group.exemplars.first { it.exemplarId == "e1" }
        assertThat(e1.offerStatus.name).isEqualTo("SALE")
        assertThat(e1.askingPriceCents).isEqualTo(7000L)
        assertThat(e1.hasActiveNegotiation).isTrue()
        assertThat(e1.isAvailable).isTrue()
        val e2 = group.exemplars.first { it.exemplarId == "e2" }
        assertThat(e2.offerStatus.name).isEqualTo("UNAVAILABLE")
        assertThat(e2.isAvailable).isFalse()
        assertThat(group.activeNegotiationCount).isEqualTo(1)
        assertThat(report.consideredCount).isEqualTo(5)
    }

    @Test
    public fun `completude real usa regra de posse owned e series sem colecao`(): Unit = runBlocking {
        seed()
        val db = database.openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO series (id, manufacturer_id, name, parent_id, kind, year, archived_at, created_at, updated_at) " +
                "VALUES ('s2', 'mf1', 'Premium', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO collection (id, name, description, parent_id, manufacturer_id, archived_at, created_at, updated_at) " +
                "VALUES ('c1', 'Minha coleção', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO collection (id, name, description, parent_id, manufacturer_id, archived_at, created_at, updated_at) " +
                "VALUES ('c2', 'Arquivada', NULL, NULL, NULL, 1, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO collection_item (id, collection_id, variant_id, model_id, expected, non_collectible, notes) " +
                "VALUES ('i1', 'c1', 'v1', NULL, 2, 0, NULL)",
        )
        db.execSQL(
            "INSERT INTO collection_item (id, collection_id, variant_id, model_id, expected, non_collectible, notes) " +
                "VALUES ('i2', 'c1', 'v2', NULL, 1, 0, NULL)",
        )
        db.execSQL(
            "INSERT INTO collection_item (id, collection_id, variant_id, model_id, expected, non_collectible, notes) " +
                "VALUES ('i3', 'c2', 'v1', NULL, 1, 0, NULL)",
        )

        val source = repository.observeCompletionSource().first()
        val report = br.com.diecastcollector.domain.model.CompletionReportCalculator.build(source)

        assertThat(source.collections.map { it.id }).containsExactly("c1")
        val collection = report.collections.single()
        assertThat(collection.known).isEqualTo(3)
        // e1 é OWNED (1 de 2); e2 é SOLD e e3 é TRADED: não contam como possuídos.
        assertThat(collection.owned).isEqualTo(1)
        assertThat(collection.status)
            .isEqualTo(br.com.diecastcollector.domain.model.CollectionReportStatus.INCOMPLETA)
        assertThat(collection.percent).isEqualTo(33)
        assertThat(report.seriesWithoutDefinition.map { it.id }).containsExactly("s2")
    }

    @Test
    public fun `relatorios conferem com financeiro e duplicados no subconjunto owned`(): Unit = runBlocking {
        seed()

        val population = repository.observePopulation().first()
        val owned = population.exemplars.filter { it.status == "OWNED" }

        val finance = database.financeDao().observeSummary().first()
        assertThat(owned).hasSize(finance.ownedExemplars)
        val composition = CompositionReportCalculator.build(owned, ReportGrouping.MANUFACTURER)
        assertThat(composition.totalExemplars).isEqualTo(finance.ownedExemplars)
        val paidRanking = PriceRankingReportCalculator.build(owned, PriceBase.PAID)
        assertThat(paidRanking.items.sumOf { it.baseValueCents }).isEqualTo(finance.investedCents)

        val duplicateDaoGroups = database.duplicateDao().observeDuplicates().first()
            .map { it.exemplar.variantId }
            .distinct()
        val reportAll = DuplicatesReportCalculator.build(population.exemplars)
        val reportOwned = DuplicatesReportCalculator.build(owned)
        // PD-01: o relatório inclui todos os status; no subconjunto OWNED confere com Duplicados.
        assertThat(reportAll.groups.map { it.variantId }).containsExactly("v1")
        assertThat(reportAll.exitedCount).isEqualTo(3)
        assertThat(reportOwned.groups.map { it.variantId }).isEqualTo(duplicateDaoGroups)
    }

    @Test
    public fun `alteracao cadastral atualiza a proxima emissao dos relatorios`(): Unit = runBlocking {
        seed()
        val before = repository.observePopulation().first()
        assertThat(DuplicatesReportCalculator.build(before.exemplars).exitedCount).isEqualTo(3)

        val db = database.openHelper.writableDatabase
        db.execSQL("UPDATE exemplar SET status = 'OWNED', updated_at = 99 WHERE id = 'e2'")
        db.execSQL("UPDATE acquisition SET price_cents = 20000, updated_at = 99 WHERE id = 'a1'")

        val after = repository.observePopulation().first()
        val duplicates = DuplicatesReportCalculator.build(after.exemplars)
        assertThat(duplicates.exitedCount).isEqualTo(2)
        val paid = PriceRankingReportCalculator.build(after.exemplars, PriceBase.PAID)
        assertThat(paid.items.first { it.internalCode == "HW-1" }.baseValueCents)
            .isEqualTo(20300L)
    }

    private fun seed() {
        val db = database.openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO manufacturer (id, name, country, archived_at, created_at, updated_at) " +
                "VALUES ('mf1', 'Hot Wheels', NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO manufacturer (id, name, country, archived_at, created_at, updated_at) " +
                "VALUES ('mf2', 'Matchbox', NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO series (id, manufacturer_id, name, parent_id, kind, year, archived_at, created_at, updated_at) " +
                "VALUES ('s1', 'mf1', 'Mainline', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, brand_id, real_vehicle_id, " +
                "body_type, material, country_of_manufacture, notes, archived_at, created_at, updated_at) " +
                "VALUES ('cm1', 'mf1', 'Twin Mill', '1:64', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, brand_id, real_vehicle_id, " +
                "body_type, material, country_of_manufacture, notes, archived_at, created_at, updated_at) " +
                "VALUES ('cm2', 'mf1', 'Bone Shaker', '1:64', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, brand_id, real_vehicle_id, " +
                "body_type, material, country_of_manufacture, notes, archived_at, created_at, updated_at) " +
                "VALUES ('cm3', 'mf2', 'MBX', '1:18', NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v1', 'cm1', 'fp1', 's1', NULL, NULL, NULL, NULL, 2024, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v2', 'cm2', 'fp2', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v3', 'cm3', 'fp3', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO location (id, type, name, parent_id, archived_at, created_at, updated_at) " +
                "VALUES ('loc1', 'RACK', 'Estante A', NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO location (id, type, name, parent_id, archived_at, created_at, updated_at) " +
                "VALUES ('loc2', 'SHELF', 'Prateleira B', 'loc1', NULL, 0, 0)",
        )
        listOf(
            listOf("e1", "v1", "HW-1", "SEALED", "loc2", "OWNED"),
            listOf("e2", "v1", "HW-2", "LOOSE", "NULL", "SOLD"),
            listOf("e3", "v2", "HW-3", "DAMAGED", "NULL", "TRADED"),
            listOf("e4", "v3", "MB-1", "SEALED", "NULL", "ARCHIVED"),
        ).forEachIndexed { index, row ->
            val locationSql = if (row[4] == "NULL") "NULL" else "'${row[4]}'"
            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, packaging_condition, " +
                    "location_id, status, notes, row_version, created_at, updated_at) " +
                    "VALUES ('${row[0]}', '${row[1]}', '${row[2]}', '${row[3]}', NULL, $locationSql, " +
                    "'${row[5]}', NULL, 0, ${index + 1}, ${index + 1})",
            )
        }
        db.execSQL(
            "INSERT INTO acquisition (id, exemplar_id, date, price_cents, shipping_cents, discount_cents, " +
                "currency, store, seller, method, notes, created_at, updated_at) " +
                "VALUES ('a1', 'e1', '2026-01-10', 10000, 500, 200, 'BRL', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO acquisition (id, exemplar_id, date, price_cents, shipping_cents, discount_cents, " +
                "currency, store, seller, method, notes, created_at, updated_at) " +
                "VALUES ('a2', 'e2', '2026-01-15', 5000, NULL, NULL, 'BRL', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO acquisition (id, exemplar_id, date, price_cents, shipping_cents, discount_cents, " +
                "currency, store, seller, method, notes, created_at, updated_at) " +
                "VALUES ('a3', 'e3', '2026-02-01', NULL, 300, NULL, 'BRL', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO valuation (id, exemplar_id, value_cents, currency, date, source, notes, created_at) " +
                "VALUES ('val1', 'e1', 13000, 'BRL', '2026-02-01', 'Fonte', NULL, 1)",
        )
        db.execSQL(
            "INSERT INTO valuation (id, exemplar_id, value_cents, currency, date, source, notes, created_at) " +
                "VALUES ('val2', 'e3', 8000, 'BRL', '2026-01-20', 'Fonte', NULL, 1)",
        )
    }
}
