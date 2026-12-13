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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Isolamento entre classificação e duplicados (spec 021, T076, FR-3065/FR-3079).
 *
 * Classificar, confirmar e remover não podem tocar no `fingerprint` da variante nem nos
 * grupos de exemplares duplicados: são projeções independentes do acervo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class RarityDuplicateIsolationTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: RarityRepositoryImpl
    private lateinit var duplicates: DuplicateRepositoryImpl
    private lateinit var variants: VariantRepositoryImpl

    @Before
    public fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(AppDatabase.CALLBACK)
            .build()
        val clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)
        repository = RarityRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            auditLogWriter = AuditLogWriter(database.historyDao()),
            clock = clock,
        )
        duplicates = DuplicateRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            clock = clock,
        )
        variants = VariantRepositoryImpl(
            database = database,
            transactionRunner = TransactionRunner(database),
            auditLogWriter = AuditLogWriter(database.historyDao()),
            clock = clock,
        )
        seedCatalog()
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun `classificar confirmar e remover nao altera fingerprint nem duplicados`() = runTest {
        val beforeFingerprint = variants.findById(VARIANT_ID)?.fingerprint
        val beforeGroups = duplicateSnapshot()
        assertThat(beforeFingerprint).isEqualTo("fp-v1")
        assertThat(beforeGroups).hasSize(1)
        assertThat(beforeGroups.single().second).containsExactly("e1", "e2")

        val saved = repository.saveClassification(
            draft(status = RarityStatus.REPORTED),
        ).getOrThrow()
        assertThat(variants.findById(VARIANT_ID)?.fingerprint).isEqualTo(beforeFingerprint)
        assertThat(duplicateSnapshot()).isEqualTo(beforeGroups)

        repository.saveClassification(
            draft(
                id = saved.id,
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.MANUFACTURER_OFFICIAL,
                        title = "Catálogo oficial",
                    ),
                ),
            ),
        ).getOrThrow()
        assertThat(variants.findById(VARIANT_ID)?.fingerprint).isEqualTo(beforeFingerprint)
        assertThat(duplicateSnapshot()).isEqualTo(beforeGroups)

        repository.removeClassification(saved.id).getOrThrow()
        assertThat(variants.findById(VARIANT_ID)?.fingerprint).isEqualTo(beforeFingerprint)
        assertThat(duplicateSnapshot()).isEqualTo(beforeGroups)
    }

    /** Grupos com os ids ordenados: a ordem interna do SQL não faz parte do contrato. */
    private suspend fun duplicateSnapshot(): List<Pair<String, List<String>>> =
        duplicates.observeGroups().first().map { group ->
            group.variantId to group.exemplars.map { it.exemplar.id }.sorted()
        }

    private fun draft(
        id: String? = null,
        typeId: String = "rarity-sth",
        status: RarityStatus = RarityStatus.REPORTED,
        sources: List<RaritySourceDraft> = emptyList(),
    ) = RarityClassificationDraft(
        id = id,
        typeId = typeId,
        variantId = VARIANT_ID,
        status = status,
        sources = sources,
    )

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
                "VALUES ('$VARIANT_ID', 'model1', 'fp-v1', 0, 0)",
        )
        listOf("e1", "e2").forEach { exemplarId ->
            db.execSQL(
                "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, " +
                    "row_version, created_at, updated_at) " +
                    "VALUES ('$exemplarId', '$VARIANT_ID', 'HW-$exemplarId', 'LOOSE', 'OWNED', 0, 0, 0)",
            )
        }
    }

    private companion object {
        const val NOW: Long = 1_800_000_000_000L
        const val VARIANT_ID: String = "v1"
    }
}
