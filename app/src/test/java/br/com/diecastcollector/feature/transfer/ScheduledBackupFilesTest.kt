package br.com.diecastcollector.feature.transfer

import com.google.common.truth.Truth.assertThat
import java.time.LocalDateTime
import org.junit.Test

/** Regras puras do backup automático: nome próprio e retenção das últimas N cópias. */
public class ScheduledBackupFilesTest {

    @Test
    public fun nomeUsaPrefixoProprioEOrdenaPorData() {
        val name = ScheduledBackupFiles.name(LocalDateTime.of(2026, 12, 21, 22, 9, 5))

        assertThat(name).isEqualTo("colecao-backup-auto-20261221-220905.zip")
        assertThat(ScheduledBackupFiles.isAutomaticBackup(name)).isTrue()
    }

    @Test
    public fun backupManualNaoEntraNaRetencao() {
        assertThat(ScheduledBackupFiles.isAutomaticBackup("colecao-backup-20261221-220905.zip")).isFalse()
        val names = listOf(
            "colecao-backup-auto-20261201-120000.zip",
            "colecao-backup-20261101-120000.zip",
        )
        assertThat(ScheduledBackupFiles.excess(names, keepCopies = 2)).isEmpty()
    }

    @Test
    public fun mantemUltimasCopiasEApagaSoAsMaisAntigas() {
        val names = listOf(
            "colecao-backup-auto-20261203-120000.zip",
            "colecao-backup-auto-20261201-120000.zip",
            "colecao-backup-auto-20261202-120000.zip",
        )

        // O novo arquivo ocupa uma das 2 vagas; sobra só o mais recente dos anteriores.
        assertThat(ScheduledBackupFiles.excess(names, keepCopies = 2)).containsExactly(
            "colecao-backup-auto-20261201-120000.zip",
            "colecao-backup-auto-20261202-120000.zip",
        )
    }

    @Test
    public fun unaCopiaNaoMantemNenhumaAnterior() {
        val names = listOf("colecao-backup-auto-20261201-120000.zip")

        assertThat(ScheduledBackupFiles.excess(names, keepCopies = 1)).containsExactly(
            "colecao-backup-auto-20261201-120000.zip",
        )
    }
}
