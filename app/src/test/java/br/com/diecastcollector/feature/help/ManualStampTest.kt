package br.com.diecastcollector.feature.help

import br.com.diecastcollector.BuildConfig
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.nio.file.Files
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Carimbo do pacote de ajuda (T1015, FR-1010, FR-1012, SC-1012).
 *
 * Confere o pacote **empacotado** contra a fonte atual e o `HEAD`, pelo mesmo critério de
 * `:app:verifyManualHelp`: `manual.sha256` e `stamp.commit`. Também confere a versão do app,
 * que a central exibe. Se o manual mudou sem regenerar, este teste falha.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class ManualStampTest {

    private val manifest: JSONObject = JSONObject(
        RuntimeEnvironment.getApplication().assets
            .open("manual/manifest.json").bufferedReader().use { it.readText() },
    )

    @Test
    public fun `carimbo corresponde a fonte atual`() {
        val source = listOf(
            File("../docs/manual/MANUAL_USUARIO_COMPLETO.md"),
            File("docs/manual/MANUAL_USUARIO_COMPLETO.md"),
        ).firstOrNull { it.isFile }

        // Fora do repositório não há fonte para comparar: o teste é pulado, nunca aprovado.
        org.junit.Assume.assumeTrue(source != null)
        val digest = Files.newInputStream(source!!.toPath()).use { input ->
            java.security.MessageDigest.getInstance("SHA-256").digest(input.readBytes())
        }
        val actual = digest.joinToString("") { "%02x".format(it) }
        assertThat(manifest.getJSONObject("manual").getString("sha256")).isEqualTo(actual)
    }

    @Test
    public fun `carimbo aponta para o commit atual`() {
        val head = runCatching {
            val process = ProcessBuilder("git", "rev-parse", "--short", "HEAD")
                .redirectErrorStream(true)
                .start()
            process.inputStream.bufferedReader().readText().trim()
        }.getOrNull()
        org.junit.Assume.assumeTrue(!head.isNullOrBlank())

        assertThat(manifest.getJSONObject("stamp").getString("commit")).isEqualTo(head)
    }

    @Test
    public fun `versao do app do pacote e a do build`() {
        val app = manifest.getJSONObject("app")
        // O pacote é gerado com `defaultConfig` (0.1.0); no debug o BuildConfig carrega o
        // sufixo `-debug`, que não faz parte da versão exibida na central.
        val buildName = BuildConfig.VERSION_NAME.removeSuffix("-debug")
        assertThat(app.getString("versionName")).isEqualTo(buildName)
        assertThat(app.getInt("versionCode")).isEqualTo(BuildConfig.VERSION_CODE)
    }
}
