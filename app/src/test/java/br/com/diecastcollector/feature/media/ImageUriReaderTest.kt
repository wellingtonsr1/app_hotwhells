package br.com.diecastcollector.feature.media

import android.net.Uri
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A-03 — teto de bytes na leitura de imagem antes do downsample.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ImageUriReaderTest {

    private val resolver get() = RuntimeEnvironment.getApplication().contentResolver
    private val uri = Uri.parse("content://br.com.diecastcollector.test/imagem.jpg")

    @Test
    fun imagemAcimaDoLimiteFalhaComErroTipadoEParaDeLer() = runBlocking<Unit> {
        val endless = EndlessInputStream()

        val thrown = runCatching {
            readImageBytes(resolver, uri) { endless }
        }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(ImageTooLargeException::class.java)
        val tooLarge = thrown as ImageTooLargeException
        assertThat(tooLarge.limitBytes).isEqualTo(MAX_IMAGE_BYTES)
        // Leu o limite mais, no máximo, um bloco do buffer; não consumiu o fluxo infinito.
        assertThat(endless.readBytes)
            .isAtMost(MAX_IMAGE_BYTES + DEFAULT_BUFFER_SIZE.toLong())
        assertThat(endless.readBytes).isAtLeast(MAX_IMAGE_BYTES)
    }

    @Test
    fun imagemDentroDoLimiteDevolveOsBytesIntactos() = runBlocking<Unit> {
        val content = byteArrayOf(1, 2, 3, 4)

        val bytes = readImageBytes(resolver, uri) { ByteArrayInputStream(content) }

        assertThat(bytes).isEqualTo(content)
    }

    @Test
    fun fluxoVazioContinuaSendoErroDeLeituraTipado() = runBlocking<Unit> {
        val thrown = runCatching {
            readImageBytes(resolver, uri) { ByteArrayInputStream(ByteArray(0)) }
        }.exceptionOrNull()

        assertThat(thrown).isInstanceOf(ImageReadException::class.java)
        assertThat(thrown).isNotInstanceOf(ImageTooLargeException::class.java)
    }

    /** Fluxo infinito sem alocar 20 MB: gera zeros sob demanda e conta os bytes lidos. */
    private class EndlessInputStream : InputStream() {
        var readBytes: Long = 0L
            private set

        override fun read(): Int {
            readBytes += 1
            return 0
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            buffer.fill(0, offset, offset + length)
            readBytes += length
            return length
        }
    }
}
