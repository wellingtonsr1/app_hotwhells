package br.com.diecastcollector.data.label

import android.content.ContentResolver
import android.net.Uri
import br.com.diecastcollector.domain.label.LabelPage
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Destino do PDF: o fluxo que o seletor de ficheiros do sistema devolveu.
 *
 * A tela abre o seletor (`ACTION_CREATE_DOCUMENT`) e entrega aqui a `Uri` escolhida. Sem
 * escolha, a exportação não recebe destino e nada é gravado (FR-4035).
 */
public fun interface LabelOutputTarget {
    public fun open(): OutputStream
}

/** Desfecho da exportação: três casos distintos para a tela mostrar a mensagem certa. */
public sealed interface LabelExportResult {
    public data class Success(
        public val fileName: String,
        public val bytesWritten: Int,
        public val pageCount: Int,
    ) : LabelExportResult

    /** O usuário cancelou o seletor de ficheiros: não é falha e nada foi gravado. */
    public data object Cancelled : LabelExportResult

    public data class Failure(
        public val fileName: String,
        public val cause: Throwable,
    ) : LabelExportResult
}

/**
 * Exportação do PDF de etiquetas por SAF (T022, FR-4033, FR-4035, FR-4037).
 *
 * Gera o arquivo em memória, sem ficheiro temporário, e grava-o no destino escolhido. A
 * exportação só lê o acervo: nenhuma linha é alterada aqui (NFR-4010).
 */
public class LabelPdfExporter(
    private val now: () -> Date = { Date() },
) {

    /** Nome sugerido: `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf` (FR-4033). */
    public fun fileNameFor(date: Date): String =
        "etiquetas-diecast-" + SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.ROOT).format(date) + ".pdf"

    /**
     * Gera e grava o lote. [target] nulo significa seletor cancelado. [onProgress] recebe
     * 0..1: 90 % do desenho e o resto da gravação.
     */
    public suspend fun export(
        pages: List<LabelPage>,
        target: LabelOutputTarget?,
        onProgress: (Float) -> Unit = {},
    ): LabelExportResult = withContext(Dispatchers.IO) {
        val fileName = fileNameFor(now())
        if (target == null) return@withContext LabelExportResult.Cancelled

        try {
            val pdf = PdfLabelWriter.write(pages) { progresso -> onProgress(progresso * 0.9f) }
            val fluxo = target.open()
            fluxo.use { saida ->
                saida.write(pdf.bytes)
                saida.flush()
            }
            onProgress(1f)
            LabelExportResult.Success(
                fileName = fileName,
                bytesWritten = pdf.bytes.size,
                pageCount = pdf.pageCount,
            )
        } catch (erro: Exception) {
            LabelExportResult.Failure(fileName = fileName, cause = erro)
        }
    }

    public companion object {
        /** Destino sobre a `Uri` que o seletor do sistema devolveu. */
        public fun safTarget(resolver: ContentResolver, uri: Uri): LabelOutputTarget =
            LabelOutputTarget {
                resolver.openOutputStream(uri) ?: throw IOException("Destino do PDF indisponível.")
            }
    }
}
