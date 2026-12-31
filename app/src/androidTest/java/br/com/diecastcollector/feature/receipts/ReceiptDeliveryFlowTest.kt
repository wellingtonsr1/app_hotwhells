package br.com.diecastcollector.feature.receipts

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.R
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** T050 — entrega real no aparelho: salvar PNG na galeria, compartilhar e imprimir (quando houver). */
@RunWith(AndroidJUnit4::class)
public class ReceiptDeliveryFlowTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    public fun tearDown() {
        context.cacheDir.resolve("receipts").deleteRecursively()
    }

    @Test
    fun salvaPngNaGaleriaComNomeDoContrato() {
        val name = "comprovante-CP-A1B2C3D4E5F6-rev1-teste.png"
        val source = File(context.cacheDir, "receipts/$name").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }

        val result = ReceiptImageSaver.save(context, source, name)

        assertThat(result.exceptionOrNull()?.toString()).isNull()
        assertThat(result.isSuccess).isTrue()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            val album = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                ReceiptImageSaver.ALBUM_NAME,
            )
            val saved = File(album, name)
            assertThat(saved.isFile).isTrue()
            assertThat(saved.readBytes().toList()).isEqualTo(source.readBytes().toList())
            saved.delete()
            return
        }
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        var found: Uri? = null
        context.contentResolver.query(
            collection,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.DISPLAY_NAME} = ?",
            arrayOf(name),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                found = ContentUris.withAppendedId(collection, cursor.getLong(0))
            }
        }
        assertThat(found).isNotNull()
        found?.let { uri -> context.contentResolver.delete(uri, null, null) }
    }

    @Test
    fun compartilharUsaFileProviderEPermissaoDeLeitura() {
        val file = File(context.cacheDir, "receipts/comprovante-CP-A1B2C3D4E5F6-rev1.pdf").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(0x25, 0x50, 0x44, 0x46))
        }
        val intent = ReceiptShareLauncher.buildShareIntent(context, listOf(file), "application/pdf")

        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("application/pdf")
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
        @Suppress("DEPRECATION")
        val uri: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        assertThat(uri).isNotNull()
        assertThat(uri!!.scheme).isEqualTo("content")
    }

    @Test
    fun imprimirNaoLancaSemServicoEDependeDoAparelho() {
        val available = ReceiptPrint.isAvailable(context)
        // O resultado varia com o emulador/aparelho; a chamada precisa ser segura.
        assertThat(available).isAnyOf(true, false)
    }

    @Test
    fun imprimirEntregaPdfAoPrintManagerQuandoHaServico() {
        assumeTrue(ReceiptPrint.isAvailable(context))
        val pdf = File(context.cacheDir, "receipts/comprovante-impressao.pdf")
        pdf.parentFile?.mkdirs()
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page.canvas.drawColor(Color.WHITE)
        document.finishPage(page)
        pdf.outputStream().use { output -> document.writeTo(output) }
        document.close()

        var result: Result<Unit>? = null
        val scenario = androidx.test.core.app.ActivityScenario.launch(br.com.diecastcollector.MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                result = ReceiptPrint.print(activity, pdf, activity.getString(R.string.receipt_print_job))
            }
        } finally {
            scenario.close()
        }

        assertThat(result?.exceptionOrNull()?.toString()).isNull()
        assertThat(result?.isSuccess).isTrue()
    }

    @Test
    fun salvarPngNoAndroid8SemPermissaoFalhaComSeguranca() {
        assumeTrue(Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
        assumeTrue(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED,
        )
        val source = File(context.cacheDir, "receipts/sem-permissao.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))
        }

        val result = ReceiptImageSaver.save(context, source, "sem-permissao.png")

        assertThat(result.isFailure).isTrue()
    }
}
