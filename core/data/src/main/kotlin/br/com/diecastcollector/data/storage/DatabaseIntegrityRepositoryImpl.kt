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

                existingTables = db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor: android.database.Cursor ->
                    buildSet {
                        while (cursor.moveToNext()) add(cursor.getString(0))
                    }
                }
                requiredPresent = DatabaseSchema.TABLES.all { it in existingTables }

                val fkViolations = db.query("PRAGMA foreign_key_check").use { it.count }
                // Vínculos de comprovante inválidos podem existir em banco restaurado com FK
                // desativada; são reportados sem apagar dados e compatíveis com schema 7.
                val receiptLinkViolations = countInvalidReceiptLinks(db, existingTables)
                foreignKeyViolations = fkViolations + receiptLinkViolations
                val fkOk = foreignKeyViolations == 0
                items += IntegrityCheckItem(IntegrityCheckKind.FOREIGN_KEYS, fkOk, "$foreignKeyViolations")
                if (!fkOk) {
                    val detail = buildString {
                        append("violacoes=$fkViolations")
                        if (receiptLinkViolations > 0) {
                            append(" comprovantes_vinculos_invalidos=$receiptLinkViolations")
                        }
                    }
                    issues += IntegrityIssue(IntegrityCheckKind.FOREIGN_KEYS, detail)
                }

                val schemaOk = schemaVersion == expectedVersion
                items += IntegrityCheckItem(IntegrityCheckKind.SCHEMA_VERSION, schemaOk, "$schemaVersion/$expectedVersion")
                if (!schemaOk) {
                    issues += IntegrityIssue(IntegrityCheckKind.SCHEMA_VERSION, "versao=$schemaVersion esperada=$expectedVersion")
                }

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

    /**
     * Conta vínculos de comprovante apontando para negociação/comprovante inexistente.
     * Tabelas ausentes (schema 7 restaurado) são ignoradas; nenhum dado é apagado.
     */
    private fun countInvalidReceiptLinks(
        db: androidx.sqlite.db.SupportSQLiteDatabase,
        tables: Set<String>,
    ): Int {
        var total = 0
        fun countIf(table: String, sql: String) {
            if (table in tables) {
                total += db.query(sql).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            }
        }
        countIf(
            "negotiation_snapshot",
            "SELECT COUNT(*) FROM negotiation_snapshot s " +
                "LEFT JOIN negotiation n ON n.id = s.negotiation_id WHERE n.id IS NULL",
        )
        countIf(
            "negotiation_snapshot_item",
            "SELECT COUNT(*) FROM negotiation_snapshot_item i " +
                "LEFT JOIN negotiation_snapshot s ON s.negotiation_id = i.negotiation_id " +
                "WHERE s.negotiation_id IS NULL",
        )
        countIf(
            "negotiation_receipt",
            "SELECT COUNT(*) FROM negotiation_receipt r " +
                "LEFT JOIN negotiation n ON n.id = r.negotiation_id WHERE n.id IS NULL",
        )
        countIf(
            "negotiation_receipt_revision",
            "SELECT COUNT(*) FROM negotiation_receipt_revision v " +
                "LEFT JOIN negotiation_receipt r ON r.id = v.receipt_id " +
                "WHERE r.id IS NULL",
        )
        return total
    }
}
