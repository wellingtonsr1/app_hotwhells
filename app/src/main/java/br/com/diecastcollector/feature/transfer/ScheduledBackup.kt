package br.com.diecastcollector.feature.transfer

import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Configuração do backup automático agendado.
 *
 * Fica fora do banco, como o lembrete: restaurar um pacote não deve desligar nem trocar a
 * pasta do agendamento. O backup só roda com pasta escolhida, aparelho na tomada e
 * espaço livre.
 */
public data class ScheduledBackupConfig(
    val enabled: Boolean = false,
    val folderUri: String? = null,
    val folderName: String? = null,
    val intervalDays: Int = DEFAULT_INTERVAL_DAYS,
    val keepCopies: Int = DEFAULT_KEEP_COPIES,
    val lastRunAt: Instant? = null,
    val lastRunSucceeded: Boolean? = null,
    val lastRunDetail: String? = null,
) {

    public val canEnable: Boolean get() = folderUri != null

    /** Só agenda de fato quando ligado e com uma pasta autorizada. */
    public val active: Boolean get() = enabled && folderUri != null

    public companion object {
        public const val DEFAULT_INTERVAL_DAYS: Int = 7
        public const val DEFAULT_KEEP_COPIES: Int = 5
        public val INTERVAL_OPTIONS: List<Int> = listOf(7, 14, 30)
        public val KEEP_OPTIONS: List<Int> = listOf(2, 3, 5, 10)
    }
}

/**
 * Regras puras de nome e retenção dos backups automáticos.
 *
 * O prefixo é diferente do backup manual (`colecao-backup-auto-...`) para que a limpeza de
 * cópias antigas nunca apague um arquivo criado à mão na mesma pasta.
 */
public object ScheduledBackupFiles {

    public const val PREFIX: String = "colecao-backup-auto-"

    private val NAME_PATTERN = Regex("^colecao-backup-auto-\\d{8}-\\d{6}\\.zip$")
    private val FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    public fun name(now: LocalDateTime): String = PREFIX + now.format(FORMAT) + ".zip"

    public fun isAutomaticBackup(name: String): Boolean = NAME_PATTERN.matches(name)

    /**
     * Nomes mais antigos que excedem [keepCopies], contando o arquivo recém-criado.
     * Recebe só os arquivos anteriores ao novo; o formato do nome ordena por data.
     */
    public fun excess(names: List<String>, keepCopies: Int): List<String> {
        val previous = names.filter(::isAutomaticBackup).sorted()
        val remaining = (keepCopies - 1).coerceAtLeast(0)
        return if (previous.size <= remaining) emptyList() else previous.dropLast(remaining)
    }
}
