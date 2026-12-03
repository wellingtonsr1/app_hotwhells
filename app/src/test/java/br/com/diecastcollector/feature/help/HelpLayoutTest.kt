package br.com.diecastcollector.feature.help

import androidx.compose.ui.unit.dp
import br.com.diecastcollector.ui.components.windowSizeClassFor
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Classes de janela da central (T1041/T1042, V.10, SC-1010).
 *
 * A decisão é pura: compacta empilha, média e expandida abrem lista-detalhe. Os mesmos
 * tamanhos são renderizados no teste instrumentado, que confere que nada corta.
 */
public class HelpLayoutTest {

    @Test
    public fun `compacta empilha`() {
        listOf(320 to 640, 360 to 640, 411 to 891).forEach { (width, height) ->
            val sizeClass = windowSizeClassFor(width.dp, height.dp)
            assertThat(helpUsesTwoPane(sizeClass)).isFalse()
        }
    }

    @Test
    public fun `media e expandida abrem lista-detalhe`() {
        listOf(700 to 900, 840 to 1000, 900 to 800, 1200 to 900).forEach { (width, height) ->
            val sizeClass = windowSizeClassFor(width.dp, height.dp)
            assertThat(helpUsesTwoPane(sizeClass)).isTrue()
        }
    }

    @Test
    public fun `paisagem estreita continua empilhada`() {
        // 500x360 é paisagem de celular pequeno: largura ainda compacta.
        assertThat(helpUsesTwoPane(windowSizeClassFor(500.dp, 360.dp))).isFalse()
        // 640x360 já é largura média; aí a lista-detalhe vale (mesmo em paisagem).
        assertThat(helpUsesTwoPane(windowSizeClassFor(640.dp, 360.dp))).isTrue()
    }
}
