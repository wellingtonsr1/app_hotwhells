package br.com.diecastcollector.data.storage

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.DatabaseSchema
import br.com.diecastcollector.domain.model.DatabaseIntegrity
import br.com.diecastcollector.domain.model.IntegrityCheckItem
import br.com.diecastcollector.domain.model.IntegrityCheckKind
import br.com.diecastcollector.domain.model.IntegrityIssue
import br.com.diecastcollector.domain.model.IntegrityRules
import br.com.diecastcollector.domain.model.IntegrityState
import br.com.diecastcollector.domain.model.PhotoIntegrity
import br.com.diecastcollector.domain.repository.DatabaseIntegrityRepository
import br.com.diecastcollector.domain.repository.PhotoIntegrityRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant

public class DatabaseIntegrityRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val photoIntegrityRepository: PhotoIntegrityRepository,
) : DatabaseIntegrityRepository {

    private val mutex = Mutex()

    override suspend fun check(): DatabaseIntegrity = withContext(Dispatchers.IO) {
        mutex.withLock {
            val startedAt = System.currentTimeMillis()
            var completed = false
            var structuralOk = false
            var foreignKeyViolations = 0
            var schemaVersion = 0
            val expectedVersion = AppDatabase.VERSION
            var requiredPresent = false
            var existingTables: Set<String> = emptySet()
            var missingPhotos = 0
            var orphanPhotos = 0
            val issues = mutableListOf<IntegrityIssue>()
            val items = mutableListOf<IntegrityCheckItem>()

            try {
                val db = database.openHelper.writableDatabase
                schemaVersion = db.version
                val integrity = db.query("PRAGMA integrity_check").use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else "sem resposta"
                }
                structuralOk = integrity == "ok"
                items += IntegrityCheckItem(IntegrityCheckKind.STRUCTURAL, structuralOk, integrity)
                if (!structuralOk) {
                    issues += IntegrityIssue(IntegrityCheckKind.STRUCTURAL, "integrity_check=$integrity")
                }

                foreignKeyViolations = db.query("PRAGMA foreign_key_check").use { it.count }
                val fkOk = foreignKeyViolations == 0
                items += IntegrityCheckItem(IntegrityCheckKind.FOREIGN_KEYS, fkOk, "$foreignKeyViolations")
                if (!fkOk) {
                    issues += IntegrityIssue(IntegrityCheckKind.FOREIGN_KEYS, "violacoes=$foreignKeyViolations")
                }

                val schemaOk = schemaVersion == expectedVersion
                items += IntegrityCheckItem(IntegrityCheckKind.SCHEMA_VERSION, schemaOk, "$schemaVersion/$expectedVersion")
                if (!schemaOk) {
                    issues += IntegrityIssue(IntegrityCheckKind.SCHEMA_VERSION, "versao=$schemaVersion esperada=$expectedVersion")
                }

                existingTables = db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor: android.database.Cursor ->
                    buildSet {
                        while (cursor.moveToNext()) add(cursor.getString(0))
                    }
                }
                requiredPresent = DatabaseSchema.TABLES.all { it in existingTables }
                items += IntegrityCheckItem(IntegrityCheckKind.REQUIRED_STRUCTURES, requiredPresent, "${existingTables.size} tabelas")
                if (!requiredPresent) {
                    val missing = DatabaseSchema.TABLES.filter { it !in existingTables }
                    issues += IntegrityIssue(IntegrityCheckKind.REQUIRED_STRUCTURES, "ausentes=${missing.joinToString(",")}")
                }

                val photo: PhotoIntegrity = photoIntegrityRepository.audit()
                missingPhotos = photo.missing
                orphanPhotos = photo.orphans
                val photosOk = missingPhotos == 0 && orphanPhotos == 0
                items += IntegrityCheckItem(IntegrityCheckKind.PHOTOS, photosOk, "ausentes=$missingPhotos orfas=$orphanPhotos")
                if (missingPhotos > 0) {
                    issues += IntegrityIssue(IntegrityCheckKind.PHOTOS, "fotos ausentes=$missingPhotos")
                }
                if (orphanPhotos > 0) {
                    issues += IntegrityIssue(IntegrityCheckKind.PHOTOS, "fotos orfas=$orphanPhotos")
                }

                completed = true
            } catch (e: Exception) {
                completed = false
                issues += IntegrityIssue(IntegrityCheckKind.STRUCTURAL, e.message ?: "falha")
            }

            val state = IntegrityRules.classify(
                completed = completed,
                structuralOk = structuralOk,
                foreignKeyViolations = foreignKeyViolations,
                schemaVersionMatch = schemaVersion == expectedVersion,
                requiredStructuresPresent = requiredPresent,
                missingPhotos = missingPhotos,
                orphanPhotos = orphanPhotos,
            )

            val issueCount = issues.size
            val duration = System.currentTimeMillis() - startedAt
            DatabaseIntegrity(
                state = state,
                checkedAt = Instant.now(),
                durationMs = duration,
                schemaVersion = schemaVersion,
                expectedSchemaVersion = expectedVersion,
                issueCount = issueCount,
                violationCount = foreignKeyViolations,
                missingPhotos = missingPhotos,
                orphanPhotos = orphanPhotos,
                items = items,
                issues = issues,
            )
        }
    }
}
