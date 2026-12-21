package br.com.diecastcollector.domain.backup

import java.io.File
import java.io.OutputStream
import java.time.Instant

/** Versão do formato do pacote; a leitura só aceita as conhecidas (FR-143). */
public const val BACKUP_FORMAT_VERSION: Int = 1

/** Um arquivo do pacote, com o tamanho e o hash conferidos na restauração. */
public data class BackupFileEntry(
    val path: String,
    val bytes: Long,
    val sha256: String,
)

/**
 * O que o pacote declara sobre si mesmo. É o que a tela mostra **antes** de o usuário
 * confirmar a substituição dos dados (FR-143).
 */
public data class BackupSummary(
    val createdAt: Instant,
    val schemaVersion: Int,
    val appVersion: String,
    val device: String?,
    val counts: Map<String, Int>,
    val imageCount: Int,
    val totalBytes: Long,
    val missingImages: Int = 0,
    val validation: BackupValidation? = null,
)

public enum class BackupCheckStatus {
    OK,
    WARN,
    FAIL,
}

public data class BackupCheck(
    val code: String,
    val status: BackupCheckStatus,
    val detail: String? = null,
)

public data class BackupValidationItem(
    val check: String,
    val status: BackupCheckStatus,
    val detail: String? = null,
)

public data class BackupValidation(
    val items: List<BackupValidationItem> = emptyList(),
    val validated: Boolean = items.none { it.status == BackupCheckStatus.FAIL },
    val warningCount: Int = items.count { it.status == BackupCheckStatus.WARN },
    val missingCount: Int = 0,
)

public data class ReportEntity(
    val key: String,
    val table: String,
    val label: String,
)

public data class RestoreReport(
    val mode: RestoreMode,
    val restoredAt: Instant,
    val backupSchemaVersion: Int,
    val appSchemaVersion: Int,
    val beforeCounts: Map<String, Int>,
    val afterCounts: Map<String, Int>,
    val restoredPhotos: Int,
    val warningCount: Int,
    val warnings: List<String> = emptyList(),
    val resultState: String,
    val preserved: Boolean,
    val interrupted: Boolean = false,
)

/** Pacote já validado, pronto para restauração. */
public data class ValidatedBackup(
    val file: File,
    val summary: BackupSummary,
    val files: List<BackupFileEntry>,
)

/** Motivos de recusa; a tela traduz cada um em mensagem acionável. */
public enum class BackupFailure {
    NOT_A_PACKAGE,
    UNSUPPORTED_FORMAT,
    MISSING_FILE,
    SIZE_MISMATCH,
    CHECKSUM_MISMATCH,
    COUNT_MISMATCH,
    INVALID_DATABASE,
    NEWER_SCHEMA,
    FOREIGN_KEY_BROKEN,
    WRITE_FAILED,
}

public class BackupException(
    public val failure: BackupFailure,
    message: String,
    cause: Throwable? = null,
    public val preserved: Boolean? = null,
) : Exception(message, cause)

/** Como o pacote é aplicado sobre os dados atuais (contrato, "Modos de restauração"). */
public enum class RestoreMode {
    /** Apaga o banco atual e grava o backup (primeiro uso em aparelho novo). */
    REPLACE,

    /** Mantém os dois lados, sem sobrescrever nada silenciosamente (FR-144). */
    MERGE,
}

/**
 * Backup manual (FR-140–FR-145, T119): pacote autocontido com o banco, as fotos e um
 * manifesto verificável.
 *
 * Regras que a implementação precisa cumprir:
 * - criar o pacote em streaming, sem montar o zip inteiro em memória;
 * - validar tudo **antes** de tocar nos dados atuais; qualquer falha não grava nada;
 * - a substituição só acontece após confirmação explícita da tela (FR-163).
 *
 * A restauração substitui os dados e fecha o banco injetado: o app precisa ser reaberto
 * depois (o chamador avisa o usuário).
 */
public interface BackupService {

    public suspend fun create(
        output: OutputStream,
        appVersion: String,
        deviceName: String?,
    ): BackupSummary

    public suspend fun inspect(packageFile: File): ValidatedBackup

    public suspend fun restore(
        packageFile: File,
        mode: RestoreMode = RestoreMode.REPLACE,
    ): RestoreReport
}
