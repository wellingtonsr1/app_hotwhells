package br.com.diecastcollector.data.repository

import br.com.diecastcollector.data.db.AppDatabase
import br.com.diecastcollector.data.db.AuditLogWriter
import br.com.diecastcollector.data.db.TransactionRunner
import br.com.diecastcollector.data.db.entity.PhotoEntity
import br.com.diecastcollector.data.mapper.toDomain
import br.com.diecastcollector.data.storage.ImageStore
import br.com.diecastcollector.domain.error.DomainError
import br.com.diecastcollector.domain.error.DomainResult
import br.com.diecastcollector.domain.model.Photo
import br.com.diecastcollector.domain.model.PhotoAngle
import br.com.diecastcollector.domain.repository.PhotoRepository
import java.io.ByteArrayInputStream
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repositório de fotografias (T045, T046 - US2, FR-020, FR-021).
 *
 * Garante que:
 * 1. O arquivo binário é comprimido e armazenado pelo ImageStore fora do banco (R.2).
 * 2. O registro no Room grava metadados (checksum, dimensões, ângulo, ordem).
 * 3. A primeira foto adicionada torna-se automaticamente a principal (isPrimary = true).
 * 4. A alteração de foto principal desmarca a anterior em transação atômica.
 * 5. A remoção apaga o registro no banco e o arquivo do armazenamento interno.
 */
@Singleton
public class PhotoRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val imageStore: ImageStore,
    private val transactionRunner: TransactionRunner,
    private val auditLogWriter: AuditLogWriter,
    private val clock: Clock,
) : PhotoRepository {

    override fun observeByExemplar(exemplarId: String): Flow<List<Photo>> =
        database.photoDao().observeByExemplar(exemplarId).map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observePrimaryPathsByVariant(variantId: String): Flow<Map<String, String>> =
        database.photoDao().observePrimaryPathsByVariant(variantId).map { rows ->
            rows.associate { it.exemplarId to it.path }
        }

    override suspend fun add(
        exemplarId: String,
        angle: PhotoAngle,
        source: ByteArray,
    ): DomainResult<Photo> = try {
        val stored = imageStore.save(
            exemplarId = exemplarId,
            source = ByteArrayInputStream(source),
            angle = angle.name,
        )

        val photo = transactionRunner.inTransaction {
            val count = database.photoDao().countRegularByExemplar(exemplarId)
            val isFirst = count == 0
            val entity = PhotoEntity(
                id = UUID.randomUUID().toString(),
                exemplarId = exemplarId,
                angle = angle.name,
                path = stored.relativePath,
                checksum = stored.checksum,
                isPrimary = isFirst,
                sortOrder = count,
                width = stored.width,
                height = stored.height,
                bytes = stored.bytes,
                capturedAt = Instant.now(clock).toEpochMilli(),
            )
            database.photoDao().insert(entity)
            auditLogWriter.record("photo", entity.id, "created", null, entity.path, "app")
            entity.toDomain()
        }
        Result.success(photo)
    } catch (error: Throwable) {
        Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao gravar foto."))
    }

    /**
     * Sequência 360° (spec 033 em teste): grava cada quadro pelo mesmo `ImageStore` da
     * captura (compressão, EXIF e limite de tamanho) e troca os registros numa transação.
     * Os arquivos antigos só são apagados depois do commit.
     */
    override suspend fun replaceTurnFrames(
        exemplarId: String,
        frames: List<ByteArray>,
    ): DomainResult<List<Photo>> {
        if (frames.any { it.isEmpty() }) {
            return Result.failure(DomainError.Storage("Um quadro da sequência 360° está vazio."))
        }

        val saved = mutableListOf<br.com.diecastcollector.data.storage.StoredImage>()
        try {
            frames.forEach { bytes ->
                saved += imageStore.save(
                    exemplarId = exemplarId,
                    source = ByteArrayInputStream(bytes),
                    angle = PhotoAngle.TURN_360.name,
                )
            }
        } catch (error: Throwable) {
            // Nada foi commitado ainda: os arquivos recém-gravados não devem sobrar.
            saved.forEach { stored -> runCatching { imageStore.delete(stored.relativePath) } }
            return Result.failure(
                if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao gravar a sequência 360°."),
            )
        }

        try {
            val now = Instant.now(clock).toEpochMilli()
            val (replaced, created) = transactionRunner.inTransaction {
                val old = database.photoDao().findByAngle(exemplarId, PhotoAngle.TURN_360.name)
                database.photoDao().deleteByAngle(exemplarId, PhotoAngle.TURN_360.name)
                val entities = saved.mapIndexed { index, stored ->
                    PhotoEntity(
                        id = UUID.randomUUID().toString(),
                        exemplarId = exemplarId,
                        angle = PhotoAngle.TURN_360.name,
                        path = stored.relativePath,
                        checksum = stored.checksum,
                        isPrimary = false,
                        sortOrder = index,
                        width = stored.width,
                        height = stored.height,
                        bytes = stored.bytes,
                        capturedAt = now + index,
                    )
                }
                entities.forEach { database.photoDao().insert(it) }
                auditLogWriter.record(
                    "photo",
                    exemplarId,
                    "turn360_replaced",
                    old.size.toString(),
                    entities.size.toString(),
                    "app",
                )
                old to entities
            }

            // Só depois do commit os arquivos antigos saem; o original, se houver, também.
            replaced.forEach { photo ->
                runCatching { imageStore.delete(photo.path) }
                photo.originalPath?.takeIf { it != photo.path }?.let { original ->
                    runCatching { imageStore.delete(original) }
                }
            }
            return Result.success(created.map { it.toDomain() })
        } catch (error: Throwable) {
            saved.forEach { stored -> runCatching { imageStore.delete(stored.relativePath) } }
            return Result.failure(
                if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao gravar a sequência 360°."),
            )
        }
    }

    override suspend fun setPrimary(exemplarId: String, photoId: String): DomainResult<Unit> = try {
        transactionRunner.inTransaction {
            database.photoDao().clearPrimary(exemplarId)
            database.photoDao().markPrimary(photoId)
            auditLogWriter.record("photo", photoId, "set_primary", null, exemplarId, "app")
        }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao definir foto principal."))
    }

    /** Troca só o rótulo do ângulo; o arquivo da imagem não é tocado. */
    override suspend fun updateAngle(photoId: String, angle: PhotoAngle): DomainResult<Photo> {
        return try {
        val photo = database.photoDao().findById(photoId)
            ?: return Result.failure(DomainError.NotFound)
        if (photo.angle == angle.name) return Result.success(photo.toDomain())

        transactionRunner.inTransaction {
            database.photoDao().updateAngle(photoId, angle.name)
            auditLogWriter.record("photo", photoId, "angle_changed", photo.angle, angle.name, "app")
        }
        val updated = database.photoDao().findById(photoId) ?: photo
        Result.success(updated.toDomain())
    } catch (error: Throwable) {
        Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao alterar o ângulo da foto."))
    }
    }

    override suspend fun remove(photoId: String): DomainResult<Unit> = try {
        val photo = database.photoDao().findById(photoId)
            ?: return Result.failure(DomainError.NotFound)

        transactionRunner.inTransaction {
            database.photoDao().delete(photoId)
            auditLogWriter.record("photo", photoId, "deleted", photo.path, null, "app")
        }
        imageStore.delete(photo.path)
        // Original preservado também sai junto: sem o registro ele ficaria órfão (FR-214).
        photo.originalPath?.takeIf { it != photo.path }?.let { imageStore.delete(it) }
        Result.success(Unit)
    } catch (error: Throwable) {
        Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao excluir foto."))
    }

    /**
     * Edição não destrutiva (FR-214–FR-218).
     *
     * O arquivo em `original_path` nunca é tocado; a derivada é gravada em arquivo novo e
     * só depois o registro passa a apontá-la. Isso garante que uma falha no meio do
     * caminho deixe a foto anterior exatamente como estava.
     */
    override suspend fun saveEdit(
        photoId: String,
        edited: ByteArray,
        editParams: String,
    ): DomainResult<Photo> {
        return try {
            val photo = database.photoDao().findById(photoId)
                ?: return Result.failure(DomainError.NotFound)
            if (edited.isEmpty()) {
                return Result.failure(DomainError.Storage("A imagem editada está vazia."))
            }

            val originalPath = photo.originalPath ?: photo.path
            // Sem o original no disco não há como prometer restauração: recusa em vez de
            // transformar a derivada em novo "original".
            val originalAvailable = imageStore.exists(originalPath)
            if (!originalAvailable) {
                return Result.failure(
                    DomainError.Storage("O arquivo original desta foto não está mais disponível."),
                )
            }

            val stored = imageStore.saveDerived(
                exemplarId = photo.exemplarId,
                source = ByteArrayInputStream(edited),
                angle = photo.angle,
            )

            try {
                transactionRunner.inTransaction {
                    database.photoDao().updateEdited(
                        photoId = photoId,
                        path = stored.relativePath,
                        checksum = stored.checksum,
                        width = stored.width,
                        height = stored.height,
                        bytes = stored.bytes,
                        originalPath = originalPath,
                        editParams = editParams,
                        editedAt = Instant.now(clock).toEpochMilli(),
                    )
                    auditLogWriter.record(
                        "photo",
                        photoId,
                        "edited",
                        photo.path,
                        stored.relativePath,
                        "app",
                    )
                }
        } catch (error: Throwable) {
            // Nada foi commitado: a derivada recém-gravada não deve sobrar no aparelho.
            runCatching { imageStore.delete(stored.relativePath) }
            throw error
        }

        // Derivada anterior só sai depois do commit. O original nunca entra aqui.
        if (photo.path != originalPath) {
            runCatching { imageStore.delete(photo.path) }
        }

        val updated = database.photoDao().findById(photoId) ?: photo
        Result.success(updated.toDomain())
        } catch (error: Throwable) {
            Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao salvar a foto editada."))
        }
    }

    /** Restauração do original (FR-216): apaga a derivada e volta o caminho exibido. */
    override suspend fun restoreOriginal(photoId: String): DomainResult<Photo> {
        return try {
            val photo = database.photoDao().findById(photoId)
                ?: return Result.failure(DomainError.NotFound)
            val originalPath = photo.originalPath
                ?: return Result.failure(DomainError.NotFound)

            val original = imageStore.inspect(originalPath)
                ?: return Result.failure(
                    DomainError.Storage("O arquivo original desta foto não está mais disponível."),
                )

            transactionRunner.inTransaction {
                database.photoDao().updateRestored(
                    photoId = photoId,
                    path = originalPath,
                    checksum = original.checksum,
                    width = original.width,
                    height = original.height,
                    bytes = original.bytes,
                )
                auditLogWriter.record("photo", photoId, "restored", photo.path, originalPath, "app")
            }

            if (photo.path != originalPath) {
                runCatching { imageStore.delete(photo.path) }
            }

            val updated = database.photoDao().findById(photoId) ?: photo
            Result.success(updated.toDomain())
        } catch (error: Throwable) {
            Result.failure(if (error is DomainError) error else DomainError.Storage(error.message ?: "Falha ao restaurar a foto original."))
        }
    }
}
