package br.com.diecastcollector.feature.media

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Origem escolhida que não pôde ser lida — distinto de falha do reconhecimento. */
internal class ImageReadException(message: String, cause: Throwable? = null) :
    IOException(message, cause)

/**
 * Lê os bytes de uma imagem escolhida/capturada fora da main thread (T626).
 *
 * A leitura acontece no dispatcher de I/O porque o Photo Picker e a câmera entregam URIs de
 * provedores que podem ir ao disco ou à nuvem. Os bytes são devolvidos como estão: a
 * redução de resolução é responsabilidade de quem decodifica ([br.com.diecastcollector.data.recognition.BitmapSampling]).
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
        val bytes = (openImageStream ?: resolver::openInputStream)(uri)?.use { it.readBytes() }
            ?: throw ImageReadException("A origem não abriu um fluxo de leitura.")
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
