package br.com.diecastcollector.domain.model

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import org.junit.Assert.assertThrows
import org.junit.Test

/** Modelos e invariantes da ficha do exemplar (spec 037, T010). */
public class FichaModelsTest {

    private val uuid = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d"

    @Test
    public fun `opcoes nascem em PDF e sem opcionais ligados`() {
        val options = FichaOptions()

        assertThat(options.format).isEqualTo(FichaFormat.PDF)
        assertThat(options.enabledFields).isEmpty()
    }

    @Test
    public fun `campos opcionais sao exatamente os cinco do contrato`() {
        assertThat(FichaField.entries).containsExactly(
            FichaField.LOCATION,
            FichaField.NOTES,
            FichaField.ACQUISITION_DATE,
            FichaField.PURCHASE_PRICE,
            FichaField.ESTIMATED_VALUE,
        ).inOrder()
    }

    @Test
    public fun `foto recusa caminho vazio`() {
        assertThrows(IllegalArgumentException::class.java) {
            FichaPhoto(photoId = "p1", angle = PhotoAngle.FRONT, path = " ")
        }
    }

    @Test
    public fun `conteudo recusa QR fora do formato da etiqueta`() {
        assertThrows(IllegalArgumentException::class.java) {
            FichaContent(
                exemplarId = uuid,
                internalCode = "HW-1",
                status = ExemplarStatus.OWNED,
                condition = Condition.SEALED,
                manufacturerName = "Hot Wheels",
                modelName = "Camaro",
                qrPayload = "OUTRO",
                generatedAt = Instant.parse("2026-12-24T12:00:00Z"),
            )
        }
    }

    @Test
    public fun `conteudo recusa codigo interno vazio`() {
        assertThrows(IllegalArgumentException::class.java) {
            FichaContent(
                exemplarId = uuid,
                internalCode = " ",
                status = ExemplarStatus.OWNED,
                condition = Condition.SEALED,
                manufacturerName = "Hot Wheels",
                modelName = "Camaro",
                photos = listOf(FichaPhoto("p1", PhotoAngle.FRONT, "images/e1/a.jpg")),
                qrPayload = "DCC1:EX:$uuid",
                generatedAt = Instant.parse("2026-12-24T12:00:00Z"),
            )
        }
    }

    @Test
    public fun `arquivo da ficha exige nome`() {
        assertThrows(IllegalArgumentException::class.java) {
            FichaFile(File("ficha.pdf"), FichaFormat.PDF.mimeType, " ")
        }
    }

    @Test
    public fun `mimes dos formatos sao os do contrato`() {
        assertThat(FichaFormat.PDF.mimeType).isEqualTo("application/pdf")
        assertThat(FichaFormat.IMAGE.mimeType).isEqualTo("image/png")
        assertThat(FichaFormat.PDF.extension).isEqualTo("pdf")
        assertThat(FichaFormat.IMAGE.extension).isEqualTo("png")
    }
}
