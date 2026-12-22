package br.com.diecastcollector.feature.media

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Origem escolhida que não pôde ser lida — distinto de falha do reconhecimento. */
internal open class ImageReadException(message: String, cause: Throwable? = null) :
    IOException(message, cause)

/** A imagem passou do teto de leitura e foi interrompida antes de ocupar a memória inteira. */
internal class ImageTooLargeException(
    val limitBytes: Long,
) : ImageReadException("A imagem excede o limite de leitura de ${limitBytes / (1024 * 1024)} MB.")

/** Teto de bytes lidos de uma única imagem (20 MB), antes da redução de resolução. */
internal const val MAX_IMAGE_BYTES: Long = 20L * 1024 * 1024

/**
 * Lê os bytes de uma imagem escolhida/capturada fora da main thread (T626).
 *
 * A leitura acontece no dispatcher de I/O porque o Photo Picker e a câmera entregam URIs de
 * provedores que podem ir ao disco ou à nuvem. Os bytes são devolvidos como estão: a
 * redução de resolução é responsabilidade de quem decodifica ([br.com.diecastcollector.data.recognition.BitmapSampling]).
 *
 * A leitura para ao passar de [MAX_IMAGE_BYTES] e lança [ImageTooLargeException], para que
 * uma imagem enorme ou maliciosa não cause pico de memória antes do downsample.
 *
 * `openImageStream` existe para os testes instrumentados observarem a leitura (thread e
 * falha): as bordas do `ContentResolver` são `final` e não podem ser falsificadas. Em
 * produção o caminho é sempre `resolver.openInputStream`.
 */
internal suspend fun readImageBytes(
    resolver: ContentResolver,
    uri: Uri,
    openImageStream: ((Uri) -> InputStream?)? = null,
): ByteArray = withContext(Dispatchers.IO) {
    try {
        val bytes = (openImageStream ?: resolver::openInputStream)(uri)?.use { stream ->
            stream.readUpTo(MAX_IMAGE_BYTES)
        } ?: throw ImageReadException("A origem não abriu um fluxo de leitura.")
        if (bytes.isEmpty()) throw ImageReadException("A imagem está vazia.")
        bytes
    } catch (failure: ImageReadException) {
        throw failure
    } catch (failure: IOException) {
        throw ImageReadException("Falha ao ler a imagem.", failure)
    } catch (failure: SecurityException) {
        throw ImageReadException("Sem permissão para ler a imagem.", failure)
    }
}

private fun InputStream.readUpTo(limitBytes: Long): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        total += read
        if (total > limitBytes) throw ImageTooLargeException(limitBytes)
        output.write(buffer, 0, read)
    }
    return output.toByteArray()
}
