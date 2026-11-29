package br.com.diecastcollector.feature.transfer

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** T642 — cache de restauração limpo sem apagar operação viva (SC-609). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RestoreCacheTest {

    private lateinit var cacheDir: File

    @Before
    fun setUp() {
        cacheDir = RuntimeEnvironment.getApplication().cacheDir
        cacheDir.mkdirs()
    }

    @After
    fun tearDown() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    @Test
    fun `remove temporario antigo e preserva o recente`() {
        val old = File(cacheDir, "backup-restore-old.bin").apply {
            writeText("antigo")
            setLastModified(System.currentTimeMillis() - TimeUnit.HOURS.toMillis(25))
        }
        val recent = File(cacheDir, "backup-restore-recent.bin").apply { writeText("vivo") }
        val unrelated = File(cacheDir, "outro.bin").apply {
            writeText("não é nosso")
            setLastModified(0)
        }

        sweepRestoreCache(RuntimeEnvironment.getApplication())

        assertThat(old.exists()).isFalse()
        assertThat(recent.exists()).isTrue()
        assertThat(unrelated.exists()).isTrue()
    }

    @Test
    fun `remocao e idempotente e nao propaga erro`() {
        val file = File(cacheDir, "backup-restore-any.bin").apply { writeText("x") }

        deleteRestoreFile(file)
        deleteRestoreFile(file)

        assertThat(file.exists()).isFalse()
    }
}
