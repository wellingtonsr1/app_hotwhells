package br.com.diecastcollector.feature.settings

import android.content.Context
import br.com.diecastcollector.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Promessa única de backup (spec 017, FR-001/FR-002/FR-005/FR-017; SC-001).
 *
 * O teste protege a fonte única: Ajustes, política e tela de backup exibem o mesmo recurso,
 * e o recurso contém as cláusulas obrigatórias do contrato — sem promessa absoluta de que
 * nada sai do aparelho.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class BackupPromiseTextTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val promise: String = context.getString(R.string.backup_promise_shared)

    @Test
    public fun promessaCanonicaTemTodasAsClausulasObrigatorias() {
        assertThat(promise).contains("não envia dados para servidores próprios")
        assertThat(promise).contains("backup automático do Android pode copiar")
        assertThat(promise).contains("não as fotos")
        assertThat(promise).contains("pacote manual")
        assertThat(promise).contains("configurações do sistema")
        assertThat(promise).contains("não controla essa opção")
    }

    @Test
    public fun naoExistePromessaAbsolutaNosTextos() {
        assertThat(promise).doesNotContain("Nada do acervo sai do aparelho")
        assertThat(context.getString(R.string.privacy_body))
            .doesNotContain("Nada do acervo sai do aparelho")
    }

    @Test
    public fun textosAntigosForamSubstituídosPelaFonteUnica() {
        // Recursos removidos: se voltarem, o texto pode divergir da promessa canônica.
        assertThat(resourceId("settings_offline_note")).isEqualTo(0)
        assertThat(resourceId("backup_auto_note")).isEqualTo(0)
    }

    private fun resourceId(name: String): Int =
        context.resources.getIdentifier(name, "string", context.packageName)
}
