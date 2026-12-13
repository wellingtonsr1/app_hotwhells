package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import com.google.common.truth.Truth.assertThat
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Recorte de raridades do relatório (spec 021, T065, SC-3024).
 *
 * A contagem é distinta por tipo: cada variante entra uma vez em cada tipo, cada exemplar
 * entra uma vez nos tipos de escopo exemplar e o total geral não soma os tipos. As
 * pendências listam apenas o que não está confirmado.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class RarityReportTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RarityRepositoryImpl

    @Before
    public fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(AppDatabase.CALLBACK)
            .build()
        repository = RarityRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            auditLogWriter = AuditLogWriter(database.historyDao()),
            clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC),
        )
        seedCatalog()
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `conta cada variante uma vez por tipo`() = runTest {
        repository.saveClassification(draft(typeId = TH, variantId = "v1")).getOrThrow()
        repository.saveClassification(draft(typeId = TH, variantId = "v2")).getOrThrow()
        repository.saveClassification(draft(typeId = CHASE, variantId = "v1")).getOrThrow()

        val report = repository.report()
        val th = report.counts.first { it.typeId == TH }
        val chase = report.counts.first { it.typeId == CHASE }

        assertThat(th.variantCount).isEqualTo(2)
        assertThat(chase.variantCount).isEqualTo(1)
        // SC-3024: o total é de variantes distintas, não a soma das contagens por tipo.
        assertThat(report.variantTotal).isEqualTo(2)
        assertThat(report.variantTotal)
            .isNotEqualTo(report.counts.sumOf { it.variantCount })
    }

    @Test
    public fun `error car conta por exemplar e nao multiplica a variante`() = runTest {
        repository.saveClassification(
            draft(typeId = ERROR_CAR, exemplarId = "e1"),
        ).getOrThrow()
        repository.saveClassification(
            draft(typeId = ERROR_CAR, exemplarId = "e2"),
        ).getOrThrow()

        val row = repository.report().counts.first { it.typeId == ERROR_CAR }

        assertThat(row.variantCount).isEqualTo(1)
        assertThat(row.exemplarCount).isEqualTo(2)
    }

    @Test
    public fun `pendentes listam somente o que nao esta confirmado`() = runTest {
        repository.saveClassification(
            draft(typeId = TH, variantId = "v1", status = RarityStatus.REPORTED),
        ).getOrThrow()
        repository.saveClassification(
            draft(
                typeId = CHASE,
                variantId = "v1",
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.MANUFACTURER_OFFICIAL,
                        title = "Catálogo oficial",
                    ),
                ),
            ),
        ).getOrThrow()
        repository.saveClassification(
            draft(typeId = ERROR_CAR, exemplarId = "e1", status = RarityStatus.PENDING),
        ).getOrThrow()

        val pending = repository.report().pending

        assertThat(pending).hasSize(2)
        assertThat(pending.map { it.typeId }).containsExactly(TH, ERROR_CAR)
        assertThat(pending.none { it.status == RarityStatus.CONFIRMED }).isTrue()
        assertThat(pending.first { it.typeId == TH }.variantLabel)
            .isEqualTo("Mattel · Twin Mill")
        assertThat(pending.first { it.typeId == ERROR_CAR }.status)
            .isEqualTo(RarityStatus.PENDING)
    }

    private fun seedCatalog() {
        val db = database.openHelper.writableDatabase
        db.execSQL(
            "INSERT INTO manufacturer (id, name, created_at, updated_at) VALUES ('m1', 'Mattel', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO car_model (id, manufacturer_id, name, scale, created_at, updated_at) " +
                "VALUES ('model1', 'm1', 'Twin Mill', '1:64', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                "VALUES ('v1', 'model1', 'fp-v1', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO variant (id, model_id, fingerprint, created_at, updated_at) " +
                "VALUES ('v2', 'model1', 'fp-v2', 0, 0)",
        )
        db.execSQL(
            "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, " +
                "created_at, updated_at) VALUES ('e1', 'v1', 'HW-0001', 'LOOSE', 'OWNED', 0, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, " +
                "created_at, updated_at) VALUES ('e2', 'v1', 'HW-0002', 'LOOSE', 'OWNED', 0, 0, 0)",
        )
    }

    private fun draft(
        typeId: String,
        variantId: String = "v1",
        exemplarId: String? = null,
        status: RarityStatus = RarityStatus.REPORTED,
        sources: List<RaritySourceDraft> = emptyList(),
    ) = RarityClassificationDraft(
        typeId = typeId,
        variantId = variantId,
        exemplarId = exemplarId,
        status = status,
        sources = sources,
    )

    private companion object {
        const val NOW: Long = 1_800_000_000_000L
        const val TH: String = "rarity-th"
        const val CHASE: String = "rarity-chase"
        const val ERROR_CAR: String = "rarity-error-car"
    }
}
