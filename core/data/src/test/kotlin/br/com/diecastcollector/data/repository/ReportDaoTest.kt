package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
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
 * Consulta base dos relatórios (T003, FR-6329, FR-6300, PD-01).
 *
 * O seed é SQL cru para exercitar as consultas de verdade: todos os status entram,
 * a última avaliação segue `date DESC, created_at DESC`, a foto principal segue a
 * mesma prioridade do catálogo e oferta/negociação vêm sem N+1.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReportDaoTest {

    private lateinit var database: AppDatabase

    @Before
    public fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addCallback(AppDatabase.CALLBACK)
            .build()
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun populacaoIncluiTodosOsStatusECamposRelacionados(): Unit = runBlocking {
        seed()

        val rows = database.reportDao().observePopulation().first()
        val byCode = rows.associateBy { it.internalCode }

        assertThat(rows).hasSize(4)
        assertThat(byCode.keys).containsExactly("HW-1", "HW-2", "HW-3", "HW-4")
        assertThat(byCode.values.map { it.status }).containsExactly(
            "OWNED", "SOLD", "TRADED", "ARCHIVED",
        )

        val e1 = byCode.getValue("HW-1")
        assertThat(e1.manufacturerName).isEqualTo("Hot Wheels")
        assertThat(e1.modelName).isEqualTo("Twin Mill")
        assertThat(e1.scale).isEqualTo("1:64")
        assertThat(e1.seriesName).isEqualTo("Mainline")
        assertThat(e1.colorName).isEqualTo("Vermelho")
        assertThat(e1.releaseYear).isEqualTo(2024)
        assertThat(e1.locationName).isEqualTo("Estante A")
        assertThat(e1.condition).isEqualTo("SEALED")

        // Última avaliação: mesma data, created_at maior vence.
        assertThat(e1.valuationValueCents).isEqualTo(13000L)
        assertThat(e1.valuationDate).isEqualTo("2026-01-15")
        assertThat(e1.valuationSource).isEqualTo("Fonte")

        // Foto principal: is_primary vence sort_order/captured_at.
        assertThat(e1.primaryPhotoPath).isEqualTo("images/b.jpg")

        // Oferta e negociação ativa vêm na mesma linha, sem confundir os conceitos.
        assertThat(e1.offerAvailability).isEqualTo("SALE")
        assertThat(e1.offerAskingPriceCents).isEqualTo(15000L)
        assertThat(e1.activeNegotiationType).isEqualTo("SALE")

        // Sem série é null (a tela usa «Sem série»), não texto inventado.
        val e3 = byCode.getValue("HW-3")
        assertThat(e3.seriesName).isNull()
        assertThat(e3.colorName).isNull()
        assertThat(e3.acquisitionPriceCents).isNull()
        assertThat(e3.valuationValueCents).isNull()
        assertThat(e3.offerAvailability).isNull()
        assertThat(e3.activeNegotiationType).isNull()
    }

    @Test
    public fun aquisicaoSemPrecoNaoViraZero(): Unit = runBlocking {
        seed()

        val e2 = database.reportDao().observePopulation().first()
            .first { it.internalCode == "HW-2" }

        assertThat(e2.acquisitionDate).isEqualTo("2026-02-01")
        assertThat(e2.acquisitionPriceCents).isNull()
        assertThat(e2.acquisitionShippingCents).isEqualTo(300L)
        assertThat(e2.acquisitionDiscountCents).isNull()
    }

    @Test
    public fun bancoVazioDevolveListaVazia(): Unit = runBlocking {
        assertThat(database.reportDao().observePopulation().first()).isEmpty()
    }

    private fun seed() {
        val db = database.openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO manufacturer (id, name, country, archived_at, created_at, updated_at) " +
                "VALUES ('mf1', 'Hot Wheels', NULL, NULL, 0, 0)",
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
        db.execSQL("INSERT INTO color (id, name, hex) VALUES ('c1', 'Vermelho', NULL)")
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v1', 'cm1', 'fp1', 's1', 'c1', NULL, NULL, NULL, 2024, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, series_id, primary_color_id, wheels_type, " +
                "base_type, decoration, release_year, collection_number, series_number, edition, " +
                "manufacturer_code, packaging_type, archived_at, created_at, updated_at) " +
                "VALUES ('v2', 'cm1', 'fp2', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO location (id, type, name, parent_id, archived_at, created_at, updated_at) " +
                "VALUES ('loc1', 'RACK', 'Estante A', NULL, NULL, 0, 0)",
        )
        listOf(
            Triple("e1", "v1", "HW-1") to Triple("SEALED", "loc1", "OWNED"),
            Triple("e2", "v1", "HW-2") to Triple("LOOSE", "NULL", "SOLD"),
            Triple("e3", "v2", "HW-3") to Triple("DAMAGED", "NULL", "TRADED"),
            Triple("e4", "v2", "HW-4") to Triple("SEALED", "NULL", "ARCHIVED"),
        ).forEachIndexed { index, (exemplar, rest) ->
            val (id, variantId, code) = exemplar
            val (condition, location, status) = rest
            val locationSql = if (location == "NULL") "NULL" else "'$location'"
            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, packaging_condition, " +
                    "location_id, status, notes, row_version, created_at, updated_at) " +
                    "VALUES ('$id', '$variantId', '$code', '$condition', NULL, $locationSql, " +
                    "'$status', NULL, 0, ${index + 1}, ${index + 1})",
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
                "VALUES ('a2', 'e2', '2026-02-01', NULL, 300, NULL, 'BRL', NULL, NULL, NULL, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO valuation (id, exemplar_id, value_cents, currency, date, source, notes, created_at) " +
                "VALUES ('val1', 'e1', 9000, 'BRL', '2025-12-01', 'Antiga', NULL, 1)",
        )
        db.execSQL(
            "INSERT INTO valuation (id, exemplar_id, value_cents, currency, date, source, notes, created_at) " +
                "VALUES ('val2', 'e1', 12000, 'BRL', '2026-01-15', 'Fonte antiga', NULL, 2)",
        )
        db.execSQL(
            "INSERT INTO valuation (id, exemplar_id, value_cents, currency, date, source, notes, created_at) " +
                "VALUES ('val3', 'e1', 13000, 'BRL', '2026-01-15', 'Fonte', NULL, 3)",
        )
        db.execSQL(
            "INSERT INTO duplicate_offer (id, exemplar_id, availability, condition, asking_price_cents, notes, created_at, updated_at) " +
                "VALUES ('o1', 'e1', 'SALE', NULL, 15000, NULL, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO negotiation (id, exemplar_id, type, counterparty, channel, status, started_at, " +
                "closed_at, amount_cents, currency, notes, received_exemplar_id) " +
                "VALUES ('n1', 'e1', 'SALE', NULL, NULL, 'OPEN', 0, NULL, NULL, NULL, NULL, NULL)",
        )
        db.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order, " +
                "width, height, bytes, captured_at, original_path, edit_params, edited_at) " +
                "VALUES ('p1', 'e1', 'FRONT', 'images/a.jpg', 'c1', 0, 1, NULL, NULL, NULL, 10, NULL, NULL, NULL)",
        )
        db.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order, " +
                "width, height, bytes, captured_at, original_path, edit_params, edited_at) " +
                "VALUES ('p2', 'e1', 'FRONT', 'images/b.jpg', 'c2', 1, 2, NULL, NULL, NULL, 20, NULL, NULL, NULL)",
        )
        db.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order, " +
                "width, height, bytes, captured_at, original_path, edit_params, edited_at) " +
                "VALUES ('p3', 'e1', 'FRONT', 'images/c.jpg', 'c3', 0, 0, NULL, NULL, NULL, 30, NULL, NULL, NULL)",
        )
    }
}
