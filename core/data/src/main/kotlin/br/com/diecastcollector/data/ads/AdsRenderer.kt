package br.com.diecastcollector.data.ads

import br.com.diecastcollector.domain.model.AdsFormat
import br.com.diecastcollector.domain.model.AdsTemplate
import br.com.diecastcollector.domain.model.AdvertisementContent
import javax.inject.Inject

/**
 * Renderiza a arte do anúncio (interface no padrão de `FichaRenderer`).
 *
 * O ViewModel não depende de `Bitmap`/`Canvas`; os testes injetam um renderer falso e o
 * escritor é testado diretamente.
 */
public fun interface AdsRenderer {
    public fun render(
        content: AdvertisementContent,
        template: AdsTemplate,
        format: AdsFormat,
    ): ByteArray
}

/** Implementação de produção: JPEG com Bitmap/Canvas (1080 × 1920 ou 1080 × 1080). */
public class DefaultAdsRenderer @Inject constructor() : AdsRenderer {
    override fun render(
        content: AdvertisementContent,
        template: AdsTemplate,
        format: AdsFormat,
    ): ByteArray = AdsImageWriter().write(content, template, format)
}
