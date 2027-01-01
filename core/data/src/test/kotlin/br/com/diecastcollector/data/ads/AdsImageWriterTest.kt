package br.com.diecastcollector.data.ads

import android.graphics.BitmapFactory
import br.com.diecastcollector.domain.model.AdItemContent
import br.com.diecastcollector.domain.model.AdPaymentCondition
import br.com.diecastcollector.domain.model.AdPaymentMethod
import br.com.diecastcollector.domain.model.AdPickupContent
import br.com.diecastcollector.domain.model.AdPriceMode
import br.com.diecastcollector.domain.model.AdPickupPhrase
import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementContent
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.MoneyCents
import com.google.common.truth.Truth.assertThat
import java.time.Instant
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Arte JPEG do anúncio (spec 038, contrato `ad-format.md`). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
public class AdsImageWriterTest {

    private val writer = AdsImageWriter()

    private fun content(kind: AdvertisementKind, template: AdsTemplate): AdvertisementContent =
        AdvertisementContent(
            kind = kind,
            template = template,
            format = AdsFormat.VERTICAL,
            promoText = "Oferta imperdível".takeIf { kind == AdvertisementKind.INDIVIDUAL },
            priceMode = AdPriceMode.FIXED,
            items = if (kind == AdvertisementKind.INDIVIDUAL) {
                listOf(
                    AdItemContent(
                        exemplarId = "e1",
                        modelName = "Camaro",
                        manufacturerName = "Hot Wheels",
                        scale = "1:64",
                        unitPrice = MoneyCents(12_000),
                    ),
                )
            } else {
                (1..3).map {
                    AdItemContent(
                        exemplarId = "e$it",
                        modelName = "Modelo $it",
                        manufacturerName = "Hot Wheels",
                        scale = "1:64",
                        unitPrice = MoneyCents(5_000),
                        quantity = it,
                    )
                }
            },
            batchPrice = MoneyCents(45_000).takeIf { kind == AdvertisementKind.BATCH },
            paymentMethods = listOf(AdPaymentMethod.PIX, AdPaymentMethod.CASH),
            paymentCondition = AdPaymentCondition.ON_PICKUP,
            pickup = AdPickupContent(
                phrase = AdPickupPhrase.INFORMED_CITY,
                city = "Curitiba",
                state = "PR",
                neighborhood = "Batel",
            ),
            contactText = "Falar com João",
            generatedAt = Instant.parse("2026-12-26T12:00:00Z"),
        )

    @Test
    public fun `vertical gera jpeg 1080 por 1920`(): Unit {
        val bytes = writer.write(
            content(AdvertisementKind.INDIVIDUAL, AdsTemplate.SPORT),
            AdsTemplate.SPORT,
            AdsFormat.VERTICAL,
        )
        assertThat(bytes.size).isGreaterThan(1000)
        assertThat(bytes[0]).isEqualTo(0xFF.toByte())
        assertThat(bytes[1]).isEqualTo(0xD8.toByte())
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        assertThat(options.outWidth).isEqualTo(1080)
        assertThat(options.outHeight).isEqualTo(1920)
        assertThat(bytes[bytes.size - 2]).isEqualTo(0xFF.toByte())
        assertThat(bytes[bytes.size - 1]).isEqualTo(0xD9.toByte())
    }

    @Test
    public fun `quadrado gera jpeg 1080 por 1080 em todos os modelos`(): Unit {
        listOf(
            AdsTemplate.SPORT to AdvertisementKind.INDIVIDUAL,
            AdsTemplate.PREMIUM to AdvertisementKind.INDIVIDUAL,
            AdsTemplate.PROMO to AdvertisementKind.INDIVIDUAL,
            AdsTemplate.BATCH to AdvertisementKind.BATCH,
        ).forEach { (template, kind) ->
            val bytes = writer.write(content(kind, template), template, AdsFormat.SQUARE)
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            assertThat(options.outWidth).isEqualTo(1080)
            assertThat(options.outHeight).isEqualTo(1080)
            assertThat(bytes[0]).isEqualTo(0xFF.toByte())
            assertThat(bytes[1]).isEqualTo(0xD8.toByte())
        }
    }

    @Test
    public fun `anuncio so de troca gera arte sem preco em todos os modelos e formatos`(): Unit {
        val individuals = listOf(AdsTemplate.SPORT, AdsTemplate.PREMIUM, AdsTemplate.PROMO)
        val templates = individuals.map { it to AdvertisementKind.INDIVIDUAL } +
            (AdsTemplate.BATCH to AdvertisementKind.BATCH)
        templates.forEach { (template, kind) ->
            val base = content(kind, template)
            val semPreco = base.copy(
                promoText = "Disponível para troca",
                priceMode = null,
                batchPrice = null,
                items = base.items.map { it.copy(unitPrice = null) },
            )
            listOf(AdsFormat.VERTICAL, AdsFormat.SQUARE).forEach { format ->
                val bytes = writer.write(semPreco, template, format)
                assertThat(bytes.size).isGreaterThan(1000)
                assertThat(bytes[0]).isEqualTo(0xFF.toByte())
                assertThat(bytes[1]).isEqualTo(0xD8.toByte())
            }
        }
    }

    @Test
    public fun `lote aceita varias fotos e quantidade`(): Unit {
        val bytes = writer.write(
            content(AdvertisementKind.BATCH, AdsTemplate.BATCH),
            AdsTemplate.BATCH,
            AdsFormat.VERTICAL,
        )
        assertThat(bytes.size).isGreaterThan(1000)
    }

    @Test
    public fun `os nove modelos geram jpeg nos dois formatos`(): Unit {
        val templates = listOf(
            AdsTemplate.SPORT,
            AdsTemplate.PREMIUM,
            AdsTemplate.PROMO,
            AdsTemplate.MINIMAL,
            AdsTemplate.FUTURISTIC,
            AdsTemplate.RACING,
            AdsTemplate.VINTAGE,
            AdsTemplate.LUXURY,
            AdsTemplate.CATALOG,
        )
        templates.forEach { template ->
            AdsFormat.entries.forEach { format ->
                val bytes = writer.write(
                    content(AdvertisementKind.INDIVIDUAL, template),
                    template,
                    format,
                )
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                assertThat(options.outWidth).isEqualTo(1080)
                assertThat(options.outHeight).isEqualTo(
                    if (format == AdsFormat.VERTICAL) 1920 else 1080,
                )
                assertThat(bytes.size).isGreaterThan(1000)
                assertThat(bytes[0]).isEqualTo(0xFF.toByte())
                assertThat(bytes[1]).isEqualTo(0xD8.toByte())
            }
        }
    }

    @Test
    public fun `cada modelo gera arte visual diferente`(): Unit {
        val templates = listOf(
            AdsTemplate.SPORT,
            AdsTemplate.PREMIUM,
            AdsTemplate.PROMO,
            AdsTemplate.MINIMAL,
            AdsTemplate.FUTURISTIC,
            AdsTemplate.RACING,
            AdsTemplate.VINTAGE,
            AdsTemplate.LUXURY,
            AdsTemplate.CATALOG,
        )
        val rendered = templates.map { template ->
            template to writer.write(
                content(AdvertisementKind.INDIVIDUAL, template),
                template,
                AdsFormat.VERTICAL,
            ).toList()
        }
        for (i in rendered.indices) {
            for (j in i + 1 until rendered.size) {
                assertThat(rendered[i].second)
                    .isNotEqualTo(rendered[j].second)
            }
        }
    }

    @Test
    public fun `novos modelos aceitam campos vazios e textos extensos`(): Unit {
        val longos = listOf(
            AdsTemplate.MINIMAL,
            AdsTemplate.FUTURISTIC,
            AdsTemplate.RACING,
            AdsTemplate.VINTAGE,
            AdsTemplate.LUXURY,
            AdsTemplate.CATALOG,
        )
        longos.forEach { template ->
            val base = content(AdvertisementKind.INDIVIDUAL, template)
            val extenso = base.copy(
                promoText = null,
                contactText = null,
                pickup = null,
                paymentMethods = emptyList(),
                paymentCondition = null,
                items = base.items.map {
                    it.copy(
                        modelName = "Nome muito extenso de miniatura de coleção edição especial".repeat(2),
                        manufacturerName = "Fabricante com nome longo",
                        scale = "1:18",
                    )
                },
            )
            AdsFormat.entries.forEach { format ->
                val bytes = writer.write(extenso, template, format)
                assertThat(bytes.size).isGreaterThan(1000)
            }
        }
    }
}
