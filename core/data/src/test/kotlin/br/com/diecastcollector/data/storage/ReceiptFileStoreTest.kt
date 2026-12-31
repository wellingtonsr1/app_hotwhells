package br.com.diecastcollector.data.storage

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import java.io.File
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T025 — armazenamento privado de comprovante (SPEC 040, R-040-01/CT-716). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class ReceiptFileStoreTest {

    private lateinit var store: ReceiptFileStore
    private lateinit var context: android.content.Context

    @Before
    public fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        store = ReceiptFileStore(context)
    }

    @After
    public fun tearDown() {
        store.deleteAll()
    }

    @Test
    public fun `logotipo e gravado com sha e caminho relativo valido`(): Unit {
        val bytes = byteArrayOf(1, 2, 3, 4)
        val stored = store.storeLogo("rev-1", bytes, "image/png")!!

        assertThat(stored.relativePath).isEqualTo("receipts/logos/rev-1.png")
        assertThat(stored.sha256).isEqualTo(ReceiptFileStore.sha256(bytes))
        val file = store.resolve(stored.relativePath)
        assertThat(file).isNotNull()
        assertThat(file!!.readBytes()).isEqualTo(bytes)
        assertThat(store.resolve("receipts/logos/rev-1.png")!!.isFile).isTrue()
    }

    @Test
    public fun `copiar foto grava jpeg com sha e downscale maximo 1600`(): Unit {
        val source = File(context.cacheDir, "source-large.png")
        val bitmap = Bitmap.createBitmap(2400, 1200, Bitmap.Config.ARGB_8888)
        source.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()

        val stored = store.storePhoto("neg-1", "e1", source)!!

        assertThat(stored.relativePath).isEqualTo("receipts/photos/neg-1/e1.jpg")
        val file = store.resolve(stored.relativePath)!!
        assertThat(stored.sha256).isEqualTo(ReceiptFileStore.sha256(file))
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        assertThat(bounds.outWidth).isAtMost(1600)
        assertThat(bounds.outHeight).isAtMost(1600)
    }

    @Test
    public fun `foto inexistente ou invalida falha sem deixar temporario`(): Unit {
        val missing = File(context.cacheDir, "nao-existe.jpg")
        assertThat(store.storePhoto("neg-1", "e1", missing)).isNull()

        val dir = store.photosDir("neg-1")
        assertThat(dir.listFiles().orEmpty().filter { it.name.startsWith(".tmp-") }).isEmpty()
        assertThat(File(dir, "e1.jpg").exists()).isFalse()
    }

    @Test
    public fun `caminho relativo invalido e recusado`(): Unit {
        listOf(
            "",
            "/data/files/receipts/logos/a.png",
            "receipts/../../secret.txt",
            "images/e1/front.jpg",
            "other/logo.png",
        ).forEach { path ->
            assertThat(store.isValidRelativePath(path)).isFalse()
            assertThat(store.resolve(path)).isNull()
        }
        assertThat(store.isValidRelativePath("receipts/photos/neg-1/e1.jpg")).isTrue()
    }

    @Test
    public fun `limpar cache remove apenas temporarios de comprovantes`(): Unit {
        val temp = store.newTempFile("comprovante-teste", "pdf")
        temp.writeText("temp")
        val logo = store.storeLogo("rev-keep", byteArrayOf(9), "image/png")!!

        store.cleanCache()

        assertThat(temp.exists()).isFalse()
        assertThat(store.resolve(logo.relativePath)!!.isFile).isTrue()
        assertThat(store.cacheDir().exists()).isTrue()
    }

    @Test
    public fun `deleteAll remove fotos e logos e preserva demais imagens`(): Unit {
        val other = File(context.filesDir, "images/other/keep.jpg")
        other.parentFile?.mkdirs()
        other.writeText("keep")
        val logo = store.storeLogo("rev-1", byteArrayOf(1), "image/png")!!

        store.deleteAll()

        assertThat(store.resolve(logo.relativePath)).isNull()
        assertThat(store.resolvePhotoSource(other.relativeTo(context.filesDir).path)).isNotNull()
        other.delete()
        other.parentFile?.delete()
    }
}
