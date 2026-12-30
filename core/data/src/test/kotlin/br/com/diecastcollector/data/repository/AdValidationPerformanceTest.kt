package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementStatus
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.Executor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * T060 (SPEC 039): validação de compartilhamento, reativação, encerramento de lote e listagem
 * de Meus anúncios em escala — 10.000 exemplares e 50.000 fotos.
 *
 * O teste também conta as consultas executadas: `validateShare` e reativação precisam de um
 * número fixo de consultas (uma por anúncio, não uma por item) para garantir que não há
 * consulta por linha.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class AdValidationPerformanceTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: AdvertisementRepositoryImpl

    private val clock: Clock = Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC)
    private val queryCount = java.util.concurrent.atomic.AtomicInteger(0)

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(DB_NAME)
        val directExecutor = Executor { command -> command.run() }
        database = Room.databaseBuilder(context, AppDatabase::class.java, DB_NAME)
            .addCallback(AppDatabase.CALLBACK)
            .setQueryCallback(
                androidx.room.RoomDatabase.QueryCallback { _, _ -> queryCount.incrementAndGet() },
                directExecutor,
            )
            .allowMainThreadQueries()
            .build()
        repository = AdvertisementRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            clock = clock,
            context = context,
        )
        runBlocking { seed() }
    }

    @After
    public fun tearDown() {
        runCatching { database.close() }
        context.deleteDatabase(DB_NAME)
    }

    @Test
    public fun validacoesEListagemComDezMilExemplaresECinquentaMilFotos() = runBlocking {
        // Lote com 100 exemplares: validação e reativação não podem consultar por item.
        val batchId = "ad-lote"
        val singleId = "ad-ind"
        seedAds(singleId, batchId)

        queryCount.set(0)
        val startedShare = System.nanoTime()
        val share = repository.validateShare(singleId)
        val shareMs = (System.nanoTime() - startedShare) / 1_000_000
        val shareQueries = queryCount.getAndSet(0)

        val startedBatchShare = System.nanoTime()
        val batchShare = repository.validateShare(batchId)
        val batchShareMs = (System.nanoTime() - startedBatchShare) / 1_000_000
        val batchShareQueries = queryCount.getAndSet(0)

        assertThat(share.isSuccess).isTrue()
        assertThat(batchShare.isSuccess).isTrue()

        // Encerra o individual e mede reativação (limpa campos + valida).
        val ad = repository.getById(singleId)!!
        val closed = repository.closeAd(
            ad.id,
            AdClosureReason.GAVE_UP,
            null,
            ad.rowVersion,
        ).getOrThrow()
        queryCount.set(0)
        val startedReactivate = System.nanoTime()
        val reactivated = repository.updateStatus(
            closed.id,
            AdvertisementStatus.AVAILABLE,
            closed.rowVersion,
        ).getOrThrow()
        val reactivateMs = (System.nanoTime() - startedReactivate) / 1_000_000
        val reactivateQueries = queryCount.getAndSet(0)
        assertThat(reactivated.status).isEqualTo(AdvertisementStatus.AVAILABLE)

        val startedCloseBatch = System.nanoTime()
        val batch = repository.getById(batchId)!!
        val batchClosed = repository.closeAd(
            batch.id,
            AdClosureReason.GAVE_UP,
            null,
            batch.rowVersion,
        ).getOrThrow()
        val closeBatchMs = (System.nanoTime() - startedCloseBatch) / 1_000_000
        val closeBatchQueries = queryCount.getAndSet(0)
        assertThat(batchClosed.status).isEqualTo(AdvertisementStatus.WITHDRAWN)

        val startedList = System.nanoTime()
        val ads = repository.observeAll().first()
        val listMs = (System.nanoTime() - startedList) / 1_000_000
        val listQueries = queryCount.getAndSet(0)
        assertThat(ads).hasSize(2)

        println(
            "T060 — 10.000 exemplares/50.000 fotos: validateShare(individual)=${shareMs}ms/${shareQueries}q, " +
                "validateShare(lote)=${batchShareMs}ms/${batchShareQueries}q, " +
                "reativação=${reactivateMs}ms/${reactivateQueries}q, " +
                "encerramento de lote=${closeBatchMs}ms/${closeBatchQueries}q, " +
                "Meus anúncios=${listMs}ms/${listQueries}q",
        )

        // Limite generoso: garante que não há varredura de fotos nem consulta por linha.
        assertThat(shareMs).isLessThan(2_000L)
        assertThat(batchShareMs).isLessThan(2_000L)
        assertThat(reactivateMs).isLessThan(2_000L)
        assertThat(closeBatchMs).isLessThan(2_000L)
        assertThat(listMs).isLessThan(5_000L)

        // Número fixo de consultas para validação e reativação, independente dos itens do lote
        // (100 itens no lote; com consulta por linha passaria de 100).
        assertThat(shareQueries).isAtMost(10)
        assertThat(batchShareQueries).isAtMost(10)
        assertThat(reactivateQueries).isLessThan(30)
        assertThat(closeBatchQueries).isLessThan(60)
        assertThat(listQueries).isLessThan(60)
    }

    private suspend fun seed() {
        val db = database.openHelper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)")
            db.execSQL(
                "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                    "VALUES ('cm1', 'm1', 'Twin Mill', '1:64', 0, 0)",
            )
            db.execSQL(
                "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                    "VALUES ('v1', 'cm1', 'fp-1', 0, 0)",
            )
            for (index in 0 until EXEMPLARS) {
                val exemplarId = "e$index"
                db.execSQL(
                    "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, created_at, updated_at) " +
                        "VALUES (?, 'v1', ?, 'LOOSE', 'OWNED', 0, 0, 0)",
                    arrayOf<Any>(exemplarId, "HW-%06d".format(index)),
                )
            }
            for (index in 0 until PHOTOS) {
                val exemplarId = "e${index % EXEMPLARS}"
                db.execSQL(
                    "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order, width, height, bytes, captured_at) " +
                        "VALUES (?, ?, 'FRONT', ?, 'c', ?, ?, 800, 600, 100, 0)",
                    arrayOf<Any>(
                        "p$index",
                        exemplarId,
                        "images/$exemplarId/p$index.jpg",
                        if (index < EXEMPLARS) 1 else 0,
                        index % 5,
                    ),
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private suspend fun seedAds(singleId: String, batchId: String) {
        val db = database.openHelper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "INSERT INTO advertisement (id, kind, status, template, format, price_mode, created_at, updated_at, row_version) " +
                    "VALUES (?, 'INDIVIDUAL', 'AVAILABLE', 'SPORT', 'VERTICAL', 'FIXED', 0, 0, 0)",
                arrayOf<Any>(singleId),
            )
            db.execSQL(
                "INSERT INTO advertisement_item (id, ad_id, exemplar_id, unit_price_cents, quantity, sort_order) " +
                    "VALUES ('it-ind', ?, 'e0', 1000, 1, 0)",
                arrayOf<Any>(singleId),
            )
            db.execSQL("INSERT INTO advertisement_payment (ad_id, method) VALUES (?, 'PIX')", arrayOf<Any>(singleId))

            db.execSQL(
                "INSERT INTO advertisement (id, kind, status, template, format, price_mode, created_at, updated_at, row_version) " +
                    "VALUES (?, 'BATCH', 'AVAILABLE', 'BATCH', 'VERTICAL', 'FIXED', 0, 0, 0)",
                arrayOf<Any>(batchId),
            )
            for (index in 0 until 100) {
                db.execSQL(
                    "INSERT INTO advertisement_item (id, ad_id, exemplar_id, unit_price_cents, quantity, sort_order) " +
                        "VALUES (?, ?, ?, 1000, 1, ?)",
                    arrayOf<Any>("it-batch-$index", batchId, "e${index + 1}", index),
                )
            }
            db.execSQL("INSERT INTO advertisement_payment (ad_id, method) VALUES (?, 'PIX')", arrayOf<Any>(batchId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private companion object {
        const val DB_NAME = "ad-validation-performance-test.db"
        const val EXEMPLARS = 10_000
        const val PHOTOS = 50_000
    }
}
