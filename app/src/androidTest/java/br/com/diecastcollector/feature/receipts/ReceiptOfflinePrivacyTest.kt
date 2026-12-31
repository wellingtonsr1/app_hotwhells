package br.com.diecastcollector.feature.receipts

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.receipt.ReceiptPdfPngRenderer
import br.com.diecastcollector.domain.model.ReceiptDocument
import br.com.diecastcollector.domain.model.ReceiptIdentity
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/** T082 — privacidade: app sem INTERNET, nomes de arquivo sem dados pessoais, URI por FileProvider. */
@RunWith(AndroidJUnit4::class)
public class ReceiptOfflinePrivacyTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun appNaoDeclaraPermissaoDeInternet() {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val permissions = info.requestedPermissions?.toList().orEmpty()
        assertThat(permissions).doesNotContain("android.permission.INTERNET")
        assertThat(permissions).doesNotContain("android.permission.ACCESS_NETWORK_STATE")
    }

    @Test
    fun nomeDeArquivoNaoExpoeIdentidadeNemContraparte() {
        val document = ReceiptDocument(
            title = ReceiptDocument.TITLE,
            subtitle = ReceiptDocument.SUBTITLE_SALE,
            displayCode = "CP-A1B2C3D4E5F6",
            revisionNumber = 2,
            negotiationId = "n1",
            dateTimeText = "01/05/2026 12:00",
            identity = ReceiptIdentity(displayName = "João", collectionName = "Coleção Secreta"),
        )
        val pdf = ReceiptPdfPngRenderer.fileName(document, "pdf")
        val png = ReceiptPdfPngRenderer.fileName(document, "png", 2, 3)
        assertThat(pdf).isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev2.pdf")
        assertThat(png).isEqualTo("comprovante-CP-A1B2C3D4E5F6-rev2-parte2-de3.png")
        assertThat(pdf).doesNotContain("João")
        assertThat(png).doesNotContain("Secreta")
    }
}
