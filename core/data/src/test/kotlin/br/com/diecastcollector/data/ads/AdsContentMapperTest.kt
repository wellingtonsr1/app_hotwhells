package br.com.diecastcollector.data.ads

import br.com.diecastcollector.domain.model.AdItemContent
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPickupContent
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.MoneyCents
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test

/** Textos de apoio da arte (spec 038, T011). Só campos permitidos, em pt-BR. */
public class AdsContentMapperTest {

    private fun content(kind: AdvertisementKind): AdvertisementContent = AdvertisementContent(
        kind = kind,
        template = if (kind == AdvertisementKind.BATCH) AdsTemplate.BATCH else AdsTemplate.SPORT,
        format = AdsFormat.VERTICAL,
        priceMode = AdPriceMode.FIXED,
        items = listOf(
            AdItemContent(
                exemplarId = "e1",
                modelName = "Camaro",
                manufacturerName = "Hot Wheels",
                scale = "1:64",
                unitPrice = MoneyCents(12_000),
                quantity = 2,
            ),
            AdItemContent(
                exemplarId = "e2",
                modelName = "Fusca",
                manufacturerName = "Hot Wheels",
                scale = "1:64",
                unitPrice = MoneyCents(8_000),
            ),
        ),
        generatedAt = Instant.parse("2026-12-26T12:00:00Z"),
    )

    @Test
    public fun `titulo e subtitulo seguem o tipo`(): Unit {
        val single = content(AdvertisementKind.INDIVIDUAL)
        assertThat(AdsContentMapper.title(single)).isEqualTo("Camaro")
        assertThat(AdsContentMapper.subtitle(single)).isEqualTo("Hot Wheels • 1:64")

        val batch = content(AdvertisementKind.BATCH)
        assertThat(AdsContentMapper.title(batch)).isEqualTo("Lote com 3 exemplares")
        assertThat(AdsContentMapper.totalPieces(batch)).isEqualTo(2)
    }

    @Test
    public fun `rotulos de pagamento, condicao e retirada em pt-BR`(): Unit {
        assertThat(AdsContentMapper.paymentLabels(
            listOf(AdPaymentMethod.PIX, AdPaymentMethod.OTHER),
            "Cheque",
        )).containsExactly("Pix", "Cheque").inOrder()
        assertThat(AdsContentMapper.paymentConditionLabel(AdPaymentCondition.ON_PICKUP, null))
            .contains("retirada")
        assertThat(AdsContentMapper.paymentConditionLabel(AdPaymentCondition.OTHER, "Na entrega"))
            .isEqualTo("Na entrega")
        assertThat(
            AdsContentMapper.pickupLines(
                AdPickupContent(
                    phrase = AdPickupPhrase.AGREED_LOCATION,
                    city = "Curitiba",
                    state = "PR",
                    neighborhood = "Batel",
                ),
            ),
        ).contains("Curitiba - PR")
        assertThat(AdsContentMapper.paymentConditionLabel(AdPaymentCondition.ON_RESERVATION, null))
            .isNotEmpty()
    }

    @Test
    public fun `preco e nome de arquivo`(): Unit {
        assertThat(AdsContentMapper.priceText(MoneyCents(100_000_000)))
            .isEqualTo("R$ 1.000.000,00")
        val name = AdsContentMapper.fileName("b2a1c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d")
        assertThat(name).startsWith("anuncio-")
        assertThat(name).endsWith(".jpg")
        assertThat(name.removePrefix("anuncio-").removeSuffix(".jpg")).hasLength(8)
    }
}
