package br.com.diecastcollector.data.ficha

import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.ExemplarFicha
import br.com.diecastcollector.domain.model.FichaField
import br.com.diecastcollector.domain.model.FichaFormat
import br.com.diecastcollector.domain.model.FichaOptions
import br.com.diecastcollector.domain.model.IsoDate
import br.com.diecastcollector.domain.model.MoneyCents
import java.time.Instant
import java.time.LocalDate
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Montagem do conteúdo confirmado e privacidade por construção (T011, FR-008, R-008). */
public class FichaContentMapperTest {

    private val uuid = "b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d"
    private val generatedAt = Instant.parse("2026-12-24T15:30:00Z")

    private fun ficha(
        locationPath: String? = "Estante › Prateleira 2",
        notes: String? = "Caixa guardada com cuidado",
        acquisitionDate: IsoDate? = IsoDate(LocalDate.of(2026, 11, 2)),
        purchaseTotal: MoneyCents? = MoneyCents(7100),
        estimatedValue: MoneyCents? = MoneyCents(8500),
        estimatedDate: IsoDate? = IsoDate(LocalDate.of(2026, 11, 10)),
        estimatedSource: String? = "Colecionador",
    ): ExemplarFicha = ExemplarFicha(
        exemplarId = uuid,
        internalCode = "HW-000123",
        condition = Condition.SEALED,
        manufacturerName = "Hot Wheels",
        modelName = "Camaro",
        variantName = "Vermelho",
        releaseYear = 2024,
        notes = notes,
        locationPath = locationPath,
        acquisitionDate = acquisitionDate,
        purchaseTotal = purchaseTotal,
        estimatedValue = estimatedValue,
        estimatedDate = estimatedDate,
        estimatedSource = estimatedSource,
    )

    @Test
    public fun `opcao desligada nao entra no conteudo`() {
        val content = FichaContentMapper.buildContent(
            ficha = ficha(),
            options = FichaOptions(format = FichaFormat.PDF, enabledFields = emptySet()),
            generatedAt = generatedAt,
        )

        assertThat(content.locationPath).isNull()
        assertThat(content.notes).isNull()
        assertThat(content.acquisitionDate).isNull()
        assertThat(content.purchaseTotal).isNull()
        assertThat(content.estimatedValue).isNull()
        assertThat(content.estimatedDate).isNull()
        assertThat(content.estimatedSource).isNull()
    }

    @Test
    public fun `opcao ligada sem dado nao entra`() {
        val content = FichaContentMapper.buildContent(
            ficha = ficha(
                locationPath = null,
                notes = "   ",
                acquisitionDate = null,
                purchaseTotal = null,
                estimatedValue = null,
            ),
            options = FichaOptions(enabledFields = FichaField.entries.toSet()),
            generatedAt = generatedAt,
        )

        assertThat(content.locationPath).isNull()
        assertThat(content.notes).isNull()
        assertThat(content.acquisitionDate).isNull()
        assertThat(content.purchaseTotal).isNull()
        assertThat(content.estimatedValue).isNull()
    }

    @Test
    public fun `opcao ligada com dado entra`() {
        val content = FichaContentMapper.buildContent(
            ficha = ficha(),
            options = FichaOptions(enabledFields = FichaField.entries.toSet()),
            generatedAt = generatedAt,
        )

        assertThat(content.locationPath).isEqualTo("Estante › Prateleira 2")
        assertThat(content.notes).isEqualTo("Caixa guardada com cuidado")
        assertThat(content.acquisitionDate).isEqualTo(IsoDate(LocalDate.of(2026, 11, 2)))
        assertThat(content.purchaseTotal).isEqualTo(MoneyCents(7100))
        assertThat(content.estimatedValue).isEqualTo(MoneyCents(8500))
    }

    @Test
    public fun `estimativa sai com data e fonte quando houver`() {
        val content = FichaContentMapper.buildContent(
            ficha = ficha(),
            options = FichaOptions(enabledFields = setOf(FichaField.ESTIMATED_VALUE)),
            generatedAt = generatedAt,
        )

        assertThat(content.estimatedValue).isEqualTo(MoneyCents(8500))
        assertThat(content.estimatedDate).isEqualTo(IsoDate(LocalDate.of(2026, 11, 10)))
        assertThat(content.estimatedSource).isEqualTo("Colecionador")
    }

    @Test
    public fun `qrPayload usa o formato da etiqueta em minusculas`() {
        val content = FichaContentMapper.buildContent(
            ficha = ficha().copy(exemplarId = uuid.uppercase()),
            options = FichaOptions(),
            generatedAt = generatedAt,
        )

        assertThat(content.qrPayload).isEqualTo("DCC1:EX:$uuid")
    }

    @Test
    public fun `availableFields lista so opcionais com dado`() {
        val disponiveis = FichaContentMapper.availableFields(
            ficha(
                locationPath = "Estante",
                notes = null,
                acquisitionDate = null,
                purchaseTotal = null,
                estimatedValue = MoneyCents(100),
            ),
        )

        assertThat(disponiveis).containsExactly(FichaField.LOCATION, FichaField.ESTIMATED_VALUE)
    }

    @Test
    public fun `nome do arquivo e sanitizado e nao carrega valor local ou pessoa`() {
        assertThat(FichaContentMapper.fileName("HW 000/1", FichaFormat.PDF))
            .isEqualTo("ficha-HW-000-1.pdf")
        assertThat(FichaContentMapper.fileName("   ", FichaFormat.IMAGE))
            .isEqualTo("ficha-exemplar.png")
        assertThat(FichaContentMapper.fileName("HW-1", FichaFormat.IMAGE))
            .isEqualTo("ficha-HW-1.png")
    }

    @Test
    public fun `mime por formato`() {
        assertThat(FichaContentMapper.mimeType(FichaFormat.PDF)).isEqualTo("application/pdf")
        assertThat(FichaContentMapper.mimeType(FichaFormat.IMAGE)).isEqualTo("image/png")
    }
}
