package br.com.diecastcollector.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.RaritySeed
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.model.RarityClassificationDraft
import br.com.diecastcollector.domain.model.RarityPhotoEvidence
import br.com.diecastcollector.domain.model.RaritySourceCategory
import br.com.diecastcollector.domain.model.RaritySourceDraft
import br.com.diecastcollector.domain.model.RarityStatus
import br.com.diecastcollector.domain.model.RarityTargetScope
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
 * Repositório de raridade sobre o banco real (T01–T03, T06, T07, T14, T16, T21).
 *
 * O banco em memória usa o mesmo callback do app: seed dos 17 tipos, FKs ligadas e índices
 * parciais de unicidade por tipo e alvo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class RarityRepositoryTest {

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
                "created_at, updated_at) VALUES ('e2', 'v2', 'HW-0002', 'LOOSE', 'OWNED', 0, 0, 0)",
        )
    }

    private fun variantRepository(): VariantRepositoryImpl = VariantRepositoryImpl(
        database = database,
        transactionRunner = TransactionRunner(database),
        auditLogWriter = AuditLogWriter(database.historyDao()),
        clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC),
    )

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

    @Test
    public fun `seed instala os tipos predefinidos`() = runTest {
        val types = repository.observeTypes(includeInactive = true).first()

        assertThat(types).hasSize(RaritySeed.seededCount)
        assertThat(types.map { it.code }).containsAtLeast("TH", "STH", "CHASE", "ERROR_CAR")
        assertThat(types.first { it.code == "ERROR_CAR" }.targetScope)
            .isEqualTo(RarityTargetScope.EXEMPLAR)
    }

    @Test
    public fun `salvar classificacao grava historico e aparece na variante`() = runTest {
        val saved = repository.saveClassification(draft()).getOrThrow()

        assertThat(saved.status).isEqualTo(RarityStatus.REPORTED)
        assertThat(repository.observeByVariant("v1").first()).hasSize(1)
        val history = database.historyDao().observeFor("rarity_classification", saved.id).first()
        assertThat(history.map { it.field }).contains("created")
    }

    @Test
    public fun `mesmo tipo na mesma variante e recusado`() = runTest {
        repository.saveClassification(draft()).getOrThrow()
        val repeated = repository.saveClassification(draft())

        assertThat(repeated.exceptionOrNull()).isEqualTo(DomainError.Duplicate)
    }

    @Test
    public fun `confirmar sem fonte elegivel e recusado`() = runTest {
        val outcome = repository.saveClassification(
            draft(
                status = RarityStatus.CONFIRMED,
                sources = listOf(RaritySourceDraft(RaritySourceCategory.COLLECTOR, "Fórum")),
            ),
        )

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
    }

    @Test
    public fun `error car fica no exemplar e nao cria selo na variante`() = runTest {
        repository.saveClassification(
            draft(typeId = "rarity-error-car", exemplarId = "e1"),
        ).getOrThrow()

        assertThat(repository.observeByExemplar("e1").first()).hasSize(1)
        assertThat(repository.observeByVariant("v1").first()).isEmpty()
        assertThat(repository.observeBadges().first()).isEmpty()
    }

    @Test
    public fun `exemplar de outra variante e recusado`() = runTest {
        val outcome = repository.saveClassification(
            draft(typeId = "rarity-error-car", variantId = "v1", exemplarId = "e2"),
        )

        assertThat(outcome.exceptionOrNull()).isInstanceOf(DomainError.Validation::class.java)
    }

    @Test
    public fun `selos agregam por variante e ignoram variante arquivada`() = runTest {
        repository.saveClassification(draft(typeId = "rarity-th")).getOrThrow()
        repository.saveClassification(draft(typeId = "rarity-chase")).getOrThrow()
        repository.saveClassification(draft(variantId = "v2")).getOrThrow()

        val badges = repository.observeBadges().first()
        assertThat(badges["v1"]?.count).isEqualTo(2)
        assertThat(badges["v1"]?.strongestStatus).isEqualTo(RarityStatus.REPORTED)

        database.openHelper.writableDatabase.execSQL(
            "UPDATE variant SET archived_at = 1 WHERE id = 'v2'",
        )
        assertThat(repository.observeBadges().first().keys).containsExactly("v1")
    }

    @Test
    public fun `remover classificacao preserva exemplar e fotos`() = runTest {
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order) " +
                "VALUES ('p1', 'e1', 'FRONT', 'images/e1/front.jpg', 'abc', 1, 0)",
        )
        val saved = repository.saveClassification(draft()).getOrThrow()

        repository.removeClassification(saved.id).getOrThrow()

        assertThat(repository.observeByVariant("v1").first()).isEmpty()
        val photos = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM photo WHERE exemplar_id = 'e1'")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(photos).isEqualTo(1)
    }

    @Test
    public fun `foto de evidencia guarda legenda sem copiar arquivo`() = runTest {
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO photo (id, exemplar_id, angle, path, checksum, is_primary, sort_order) " +
                "VALUES ('p1', 'e1', 'FRONT', 'images/e1/front.jpg', 'abc', 1, 0)",
        )
        val saved = repository.saveClassification(
            draft(
                typeId = "rarity-error-car",
                exemplarId = "e1",
                photos = listOf(RarityPhotoEvidence("p1", "frente")),
            ),
        ).getOrThrow()

        assertThat(saved.photos).containsExactly(RarityPhotoEvidence("p1", "frente"))
        val copies = database.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM photo WHERE exemplar_id = 'e1'")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(copies).isEqualTo(1)
    }

    @Test
    public fun `arquivar variante preserva classificacoes e as retira das projecoes`() = runTest {
        repository.saveClassification(
            draft(
                typeId = "rarity-th",
                variantId = "v1",
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(RaritySourceCategory.MANUFACTURER_OFFICIAL, "Catálogo"),
                ),
            ),
        ).getOrThrow()
        val savedV2 = repository.saveClassification(
            draft(typeId = "rarity-th", variantId = "v2"),
        ).getOrThrow()
        repository.saveClassification(
            draft(typeId = "rarity-error-car", variantId = "v2", exemplarId = "e2"),
        ).getOrThrow()

        variantRepository().archive("v2").getOrThrow()

        // Nada foi apagado: o arquivamento só muda a projeção.
        val v2 = repository.observeByVariant("v2").first()
        assertThat(v2.map { it.id }).contains(savedV2.id)
        assertThat(v2).hasSize(1)
        // O Error Car continua no exemplar: só não aparece na lista da variante (D-01).
        assertThat(repository.observeByExemplar("e2").first()).hasSize(1)

        val report = repository.report()
        assertThat(repository.observeBadges().first().keys).containsExactly("v1")
        assertThat(report.counts.first { it.typeId == "rarity-th" }.variantCount).isEqualTo(1)
        assertThat(report.counts.first { it.typeId == "rarity-error-car" }.exemplarCount)
            .isEqualTo(0)
        assertThat(report.variantTotal).isEqualTo(1)
        assertThat(report.exemplarTotal).isEqualTo(0)
        assertThat(report.pending).isEmpty()
    }

    @Test
    public fun `reativar variante devolve as classificacoes as projecoes`() = runTest {
        repository.saveClassification(
            draft(typeId = "rarity-th", variantId = "v2"),
        ).getOrThrow()
        variantRepository().archive("v2").getOrThrow()
        assertThat(repository.observeBadges().first().keys).doesNotContain("v2")

        // Sem operação de reativação no repositório: o teste devolve a variante ao acervo
        // pelo mesmo campo que o arquivamento alterou (quickstart §8, item 6).
        database.openHelper.writableDatabase.execSQL(
            "UPDATE variant SET archived_at = NULL WHERE id = 'v2'",
        )

        assertThat(repository.observeBadges().first().keys).contains("v2")
        assertThat(repository.report().variantTotal).isEqualTo(1)
        assertThat(
            database.openHelper.readableDatabase
                .query("SELECT COUNT(*) FROM rarity_classification WHERE variant_id = 'v2'")
                .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) },
        ).isEqualTo(1)
    }

    @Test
    public fun `relatorio conta cada variante uma vez por tipo`() = runTest {
        repository.saveClassification(draft(typeId = "rarity-chase")).getOrThrow()
        repository.saveClassification(draft(typeId = "rarity-sth")).getOrThrow()

        val report = repository.report()
        val chase = report.counts.first { it.typeId == "rarity-chase" }
        val sth = report.counts.first { it.typeId == "rarity-sth" }

        assertThat(chase.variantCount).isEqualTo(1)
        assertThat(sth.variantCount).isEqualTo(1)
        assertThat(report.variantTotal).isEqualTo(1)
        assertThat(report.pending).hasSize(2)
    }

    @Test
    public fun `classificacao nao altera valores financeiros`() = runTest {
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO acquisition (id, exemplar_id, date, price_cents, created_at, updated_at) " +
                "VALUES ('a1', 'e1', '2024-01-01', 5000, 0, 0)",
        )
        val before = database.openHelper.readableDatabase
            .query("SELECT SUM(price_cents) FROM acquisition")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }

        val saved = repository.saveClassification(
            draft(
                status = RarityStatus.CONFIRMED,
                sources = listOf(
                    RaritySourceDraft(RaritySourceCategory.MANUFACTURER_OFFICIAL, "Catálogo"),
                ),
            ),
        ).getOrThrow()
        repository.removeClassification(saved.id).getOrThrow()

        val after = database.openHelper.readableDatabase
            .query("SELECT SUM(price_cents) FROM acquisition")
            .use { cursor -> cursor.moveToFirst(); cursor.getInt(0) }
        assertThat(after).isEqualTo(before)
    }

    private companion object {
        const val NOW = 1_700_000_000_000L
    }
}
