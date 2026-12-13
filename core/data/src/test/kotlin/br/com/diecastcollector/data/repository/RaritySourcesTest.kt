package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityPhotoEvidence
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
 * Fontes e vínculos de foto de uma classificação (spec 021, T057).
 *
 * Cobre múltiplas fontes com fonte principal estável, a remoção em cascata quando a
 * classificação some e o vínculo com foto inexistente, descartado sem derrubar a
 * classificação e registrado na auditoria.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class RaritySourcesTest {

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
    public fun `varias fontes ficam gravadas e a principal e a elegivel mais antiga`() = runTest {
        val saved = repository.saveClassification(
            draft(
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.COLLECTOR,
                        title = "Fórum do colecionador",
                    ),
                    RaritySourceDraft(
                        category = RaritySourceCategory.MANUFACTURER_OFFICIAL,
                        title = "Catálogo oficial",
                        consultedAt = Instant.ofEpochMilli(NOW - 5_000),
                    ),
                    RaritySourceDraft(
                        category = RaritySourceCategory.DISTRIBUTOR,
                        title = "Distribuidor",
                        consultedAt = Instant.ofEpochMilli(NOW),
                    ),
                ),
            ),
        ).getOrThrow()

        val loaded = repository.findClassification(saved.id)!!.sources
        assertThat(loaded.map { it.title })
            .containsExactly("Fórum do colecionador", "Catálogo oficial", "Distribuidor")
        assertThat(loaded.map { it.category }).containsExactly(
            RaritySourceCategory.COLLECTOR,
            RaritySourceCategory.MANUFACTURER_OFFICIAL,
            RaritySourceCategory.DISTRIBUTOR,
        )
        assertThat(repository.findClassification(saved.id)!!.primarySource?.title)
            .isEqualTo("Catálogo oficial")
    }

    @Test
    public fun `remover classificacao apaga fontes e vinculos e preserva a foto`() = runTest {
        val saved = repository.saveClassification(
            draft(
                typeId = "rarity-error-car",
                exemplarId = "e1",
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(
                        category = RaritySourceCategory.MANUFACTURER_OFFICIAL,
                        title = "Catálogo oficial",
                    ),
                    RaritySourceDraft(
                        category = RaritySourceCategory.COLLECTOR,
                        title = "Grupo de colecionadores",
                    ),
                ),
                photos = listOf(RarityPhotoEvidence("p1", "frente")),
            ),
        ).getOrThrow()

        repository.removeClassification(saved.id).getOrThrow()

        assertThat(repository.findClassification(saved.id)).isNull()
        assertThat(count("SELECT COUNT(*) FROM rarity_source WHERE classification_id = ?", saved.id))
            .isEqualTo(0)
        assertThat(
            count(
                "SELECT COUNT(*) FROM rarity_classification_photo WHERE classification_id = ?",
                saved.id,
            ),
        ).isEqualTo(0)
        assertThat(count("SELECT COUNT(*) FROM photo WHERE id = 'p1'")).isEqualTo(1)
    }

    @Test
    public fun `foto inexistente e descartada sem derrubar a classificacao`() = runTest {
        val saved = repository.saveClassification(
            draft(
                typeId = "rarity-error-car",
                exemplarId = "e1",
                photos = listOf(
                    RarityPhotoEvidence("p1", "frente"),
                    RarityPhotoEvidence("p404", "não existe"),
                ),
            ),
        ).getOrThrow()

        assertThat(saved.photos).containsExactly(RarityPhotoEvidence("p1", "frente"))
        assertThat(count("SELECT COUNT(*) FROM rarity_classification_photo")).isEqualTo(1)
        assertThat(
            count(
                "SELECT COUNT(*) FROM history_entry " +
                    "WHERE entity_type = 'rarity_classification' AND entity_id = ? " +
                    "AND field = 'photo' AND old_value = 'p404'",
                saved.id,
            ),
        ).isEqualTo(1)
        assertThat(repository.observeByExemplar("e1").first()).hasSize(1)
    }

    private fun count(sql: String, vararg args: Any): Int =
        database.openHelper.readableDatabase.query(sql, args).use { cursor ->
            cursor.moveToFirst()
            cursor.getInt(0)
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
            "INSERT INTO exemplar (id, variant_id, internal_code, condition, status, row_version, " +
                "created_at, updated_at) VALUES ('e1', 'v1', 'HW-0001', 'LOOSE', 'OWNED', 0, 0, 0)",
        )
        db.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order) " +
                "VALUES ('p1', 'e1', 'FRONT', 'images/e1/front.jpg', 'abc', 1, 0)",
        )
    }

    private fun draft(
        typeId: String = "rarity-sth",
        variantId: String = "v1",
        exemplarId: String? = null,
        status: RarityStatus = RarityStatus.REPORTED,
        sources: List<RaritySourceDraft> = emptyList(),
        photos: List<RarityPhotoEvidence> = emptyList(),
    ) = RarityClassificationDraft(
        typeId = typeId,
        variantId = variantId,
        exemplarId = exemplarId,
        status = status,
        sources = sources,
        photos = photos,
    )

    private companion object {
        const val NOW: Long = 1_800_000_000_000L
    }
}
