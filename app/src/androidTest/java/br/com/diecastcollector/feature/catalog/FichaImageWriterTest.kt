package br.com.diecastcollector.feature.catalog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.diecastcollector.data.ficha.FichaImageWriter
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarStatus
import br.com.diecastcollector.domain.model.FichaContent
import br.com.diecastcollector.domain.model.FichaPhoto
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import br.com.diecastcollector.domain.model.PhotoAngle
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Imagem PNG da ficha (spec 037, T014/T027).
 *
 * O PNG é gerado no aparelho com `Bitmap`/`Canvas` reais e conferido por leitura do
 * arquivo: assinatura, largura fixa de 1080 px, altura entre 1080 e 2400 px, fundo claro,
 * uso só da foto principal, opcionais confirmados e QR presente.
 */
@RunWith(AndroidJUnit4::class)
class FichaImageWriterTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun encodeJpeg(color: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color)
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private fun content(
        photos: List<FichaPhoto>,
        location: String? = null,
        notes: String? = null,
        purchase: MoneyCents? = null,
        estimated: MoneyCents? = null,
        qrPayload: String = "DCC1:EX:11111111-1111-1111-1111-111111111111",
    ): FichaContent = FichaContent(
        exemplarId = qrPayload.removePrefix("DCC1:EX:"),
        internalCode = "HW-0001",
        status = ExemplarStatus.OWNED,
        condition = Condition.LOOSE,
        manufacturerName = "Hot Wheels",
        modelName = "Twin Mill",
        variantName = "Azul",
        releaseYear = 2020,
        locationPath = location,
        notes = notes,
        purchaseTotal = purchase,
        estimatedValue = estimated,
        estimatedDate = estimated?.let { IsoDate(LocalDate.of(2026, 11, 1)) },
        estimatedSource = estimated?.let { "Colecionador" },
        photos = photos,
        qrPayload = qrPayload,
        generatedAt = Instant.parse("2026-12-20T14:30:00Z"),
    )

    private fun write(content: FichaContent, loader: (String) -> ByteArray? = { null }): ByteArray =
        FichaImageWriter(zone = ZoneId.of("America/Sao_Paulo")).write(content, loader)

    @Test
    fun pngTemAssinaturaLarguraEFundoClaroComFotoPrincipal() {
        val primary = FichaPhoto("p1", PhotoAngle.FRONT, "photos/p1.jpg", isPrimary = true)
        val secondary = FichaPhoto("p2", PhotoAngle.BACK, "photos/p2.jpg")
        val red = encodeJpeg(Color.rgb(220, 20, 20))
        val blue = encodeJpeg(Color.rgb(20, 20, 220))

        val bytes = write(content(listOf(primary, secondary))) { path ->
            when (path) {
                "photos/p1.jpg" -> red
                "photos/p2.jpg" -> blue
                else -> null
            }
        }

        assertThat(bytes[0].toInt() and 0xFF).isEqualTo(0x89)
        assertThat(bytes[1].toInt() and 0xFF).isEqualTo(0x50)
        assertThat(bytes[2].toInt() and 0xFF).isEqualTo(0x4E)
        assertThat(bytes[3].toInt() and 0xFF).isEqualTo(0x47)

        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertThat(png).isNotNull()
        assertThat(png.width).isEqualTo(1080)
        assertThat(png.height).isAtLeast(1080)
        assertThat(png.height).isAtMost(2400)

        // Fundo branco fixo, independente do tema do app.
        assertThat(png.getPixel(4, 4)).isEqualTo(Color.WHITE)

        // Foto principal presente (vermelha) e secundária ausente (azul).
        var redPixels = 0
        var bluePixels = 0
        for (y in 0 until png.height step 8) {
            for (x in 0 until png.width step 8) {
                val pixel = png.getPixel(x, y)
                val r = Color.red(pixel)
                val b = Color.blue(pixel)
                if (r > 150 && b < 110) redPixels++
                if (b > 150 && r < 110) bluePixels++
            }
        }
        assertThat(redPixels).isGreaterThan(0)
        assertThat(bluePixels).isEqualTo(0)
        png.recycle()
    }

    @Test
    fun exemplarSemFotosGeraPngValido() {
        val bytes = write(content(emptyList()))
        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertThat(png).isNotNull()
        assertThat(png.width).isEqualTo(1080)
        assertThat(png.height).isIn(1080..2400)
        png.recycle()
    }

    @Test
    fun opcionaisConfirmadosEntramEEstimativaAparece() {
        val semOpcionais = write(content(emptyList()))
        val comOpcionais = write(
            content(
                photos = emptyList(),
                location = "Estante › Prateleira 2",
                notes = "Caixa original\nCom desgaste na pintura",
                purchase = MoneyCents(12345),
                estimated = MoneyCents(20000),
            ),
        )
        assertThat(comOpcionais).isNotEqualTo(semOpcionais)

        val png = BitmapFactory.decodeByteArray(comOpcionais, 0, comOpcionais.size)
        assertThat(png.width).isEqualTo(1080)
        assertThat(png.height).isIn(1080..2400)
        png.recycle()
    }

    @Test
    fun notasLongasNaoPassamDe2400Px() {
        val notas = (1..200).joinToString("\n") { "Linha $it com observação longa do colecionador" }
        val bytes = write(content(emptyList(), notes = notas))
        val png = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertThat(png).isNotNull()
        assertThat(png.width).isEqualTo(1080)
        assertThat(png.height).isIn(1080..2400)
        png.recycle()
    }

    @Test
    fun qrMudaComOPayload() {
        val a = write(content(emptyList(), qrPayload = "DCC1:EX:11111111-1111-1111-1111-111111111111"))
        val b = write(content(emptyList(), qrPayload = "DCC1:EX:22222222-2222-2222-2222-222222222222"))
        assertThat(a).isNotEqualTo(b)
    }
}
