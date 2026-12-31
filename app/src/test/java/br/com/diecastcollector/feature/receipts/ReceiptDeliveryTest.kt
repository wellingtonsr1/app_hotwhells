package br.com.diecastcollector.feature.receipts

import android.content.Intent
import android.content.Context
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptIdentity
import br.com.diecastcollector.domain.model.ReceiptSnapshotSource
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T049 — entrega: nomes, MIME, intenção de compartilhamento e privacidade de URI (SPEC 040). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptDeliveryTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    public fun `nome de arquivo nao contem dados pessoais`(): Unit {
        val document = document()
        val pdf = ReceiptPdfPngRenderer.fileName(document, "pdf")
        val png = ReceiptPdfPngRenderer.fileName(document, "png", 1, 2)
        assertThat(pdf).isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev3.pdf")
        assertThat(png).isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev3-parte1-de2.png")
        assertThat(pdf).doesNotContain("João")
        assertThat(png).doesNotContain("Ana")
    }

    @Test
    public fun `compartilhar um pdf usa SEND com uri temporaria e permissao de leitura`(): Unit {
        val file = File(context.cacheDir, "receipts/comprovante-CP-A1B2C3D4E5F6-rev1.pdf")
        file.parentFile?.mkdirs()
        file.writeBytes(byteArrayOf(1, 2, 3))
        try {
            val intent = ReceiptShareLauncher.buildShareIntent(
                context,
                listOf(file),
                "application/pdf",
            )
            assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
            assertThat(intent.type).isEqualTo("application/pdf")
            assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
            @Suppress("DEPRECATION")
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            assertThat(uri).isNotNull()
            assertThat(uri!!.scheme).isEqualTo("content")
            assertThat(uri.authority).isEqualTo("${context.packageName}.fileprovider")

            val dir = File(context.cacheDir, "receipts")
            dir.mkdirs()
            val first = File(dir, "comprovante-CP-A1B2C3D4E5F6-rev1-parte1-de2.png").apply { writeBytes(byteArrayOf(1)) }
            val second = File(dir, "comprovante-CP-A1B2C3D4E5F6-rev1-parte2-de2.png").apply { writeBytes(byteArrayOf(2)) }
            try {
                val multiple = ReceiptShareLauncher.buildShareIntent(context, listOf(first, second), "image/png")
                assertThat(multiple.action).isEqualTo(Intent.ACTION_SEND_MULTIPLE)
                assertThat(multiple.type).isEqualTo("image/png")
                @Suppress("DEPRECATION")
                val uris = multiple.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                assertThat(uris).hasSize(2)
            } finally {
                first.delete()
                second.delete()
            }
        } finally {
            file.delete()
        }
    }

    @Test
    public fun `salvar png usa album e tipo do contrato`(): Unit {
        assertThat(ReceiptImageSaver.ALBUM_NAME).isEqualTo("DiecastCollector")
        assertThat(ReceiptImageSaver.MIME_TYPE).isEqualTo("image/png")
    }

    @Test
    public fun `salvar arquivo ausente devolve falha sem excecao`(): Unit {
        val result = ReceiptImageSaver.save(
            context,
            File(context.cacheDir, "nao-existe.png"),
            "comprovante.png",
        )
        assertThat(result.isFailure).isTrue()
    }

    private fun document(): ReceiptDocument = ReceiptDocument(
        title = ReceiptDocument.TITLE,
        subtitle = ReceiptDocument.SUBTITLE_SALE,
        displayCode = "CP-A1B2C3D4E5F6",
        revisionNumber = 3,
        negotiationId = "n1",
        dateTimeText = "01/05/2026 12:00",
        identity = ReceiptIdentity(displayName = "João"),
        snapshotSource = ReceiptSnapshotSource.NEGOTIATION_CLOSE,
    )
}
