package br.com.diecastcollector.data.ads

import br.com.diecastcollector.domain.model.AdsTemplate

/**
 * Tokens visuais dos modelos (R-009). Cores fixas: a arte não segue o tema do app.
 * Nenhuma marca de terceiro é desenhada; o nome exibido é Diecast Collector (IP.1/IP.3).
 *
 * Os tokens de forma têm valores padrão iguais ao desenho original da SPEC 038: os modelos
 * Esportivo, Premium, Promocional e Lote mantêm a mesma identidade visual. Os modelos da
 * SPEC 042 só mudam tokens; o conteúdo e o layout compartilhado são os mesmos.
 */
public data class AdsPalette(
    val background: Int,
    val panel: Int,
    val primary: Int,
    val secondary: Int,
    val onBackground: Int,
    val onPanel: Int,
    val priceBackground: Int,
    val priceText: Int,
    val priceConditionText: Int,
    val badgeBackground: Int,
    val badgeText: Int,
    val serifTitle: Boolean,
    /** Raio dos painéis de foto e de informação. */
    val panelRadius: Float = 26f,
    /** Raio do bloco de preço. */
    val priceRadius: Float = 30f,
    /** Raio do recorte da fotografia. */
    val photoRadius: Float = 18f,
    /** Brilho diagonal no bloco de preço. */
    val priceSheen: Boolean = true,
    /** Faixa diagonal no rodapé. */
    val footerSlash: Boolean = true,
    /** Largura da barra de destaque sob o nome do app. */
    val headerAccentWidth: Float = 180f,
    /** Contorno opcional dos blocos de informação (ARGB). */
    val blockBorder: Int? = null,
    /** Espessura do contorno dos blocos. */
    val blockBorderWidth: Float = 2f,
)

public object AdsStyle {

    private const val BLACK = 0xFF0A0A0A.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
    private const val RED = 0xFFD32F2F.toInt()
    private const val YELLOW = 0xFFFFC107.toInt()
    private const val ORANGE = 0xFFFF6F00.toInt()
    private const val NIGHT = 0xFF131A24.toInt()
    private const val GRAPHITE = 0xFF1D2733.toInt()
    private const val GOLD = 0xFFD4AF37.toInt()
    private const val CREAM = 0xFFF5F1E8.toInt()
    private const val DEEP_BLUE = 0xFF12202B.toInt()
    private const val SKY = 0xFF4FC3F7.toInt()

    public fun palette(template: AdsTemplate): AdsPalette = when (template) {
        AdsTemplate.SPORT -> AdsPalette(
            background = BLACK,
            panel = 0xFF171717.toInt(),
            primary = 0xFFFF5252.toInt(),
            secondary = YELLOW,
            onBackground = WHITE,
            onPanel = WHITE,
            priceBackground = RED,
            priceText = WHITE,
            priceConditionText = WHITE,
            badgeBackground = YELLOW,
            badgeText = BLACK,
            serifTitle = false,
        )
        AdsTemplate.PREMIUM -> AdsPalette(
            background = NIGHT,
            panel = GRAPHITE,
            primary = GOLD,
            secondary = GOLD,
            onBackground = CREAM,
            onPanel = CREAM,
            priceBackground = GRAPHITE,
            priceText = GOLD,
            priceConditionText = GOLD,
            badgeBackground = GOLD,
            badgeText = NIGHT,
            serifTitle = true,
        )
        AdsTemplate.PROMO -> AdsPalette(
            background = BLACK,
            panel = 0xFF1A1A1A.toInt(),
            primary = YELLOW,
            secondary = ORANGE,
            onBackground = WHITE,
            onPanel = WHITE,
            priceBackground = YELLOW,
            priceText = BLACK,
            priceConditionText = BLACK,
            badgeBackground = ORANGE,
            badgeText = BLACK,
            serifTitle = false,
        )
        AdsTemplate.BATCH -> AdsPalette(
            background = DEEP_BLUE,
            panel = 0xFF1A2E3D.toInt(),
            primary = SKY,
            secondary = YELLOW,
            onBackground = WHITE,
            onPanel = WHITE,
            priceBackground = SKY,
            priceText = DEEP_BLUE,
            priceConditionText = DEEP_BLUE,
            badgeBackground = YELLOW,
            badgeText = DEEP_BLUE,
            serifTitle = false,
        )
        // SPEC 042 — Minimalista: branco/cinza-claro/grafite, vermelho pontual, linhas finas.
        AdsTemplate.MINIMAL -> AdsPalette(
            background = 0xFFF6F7F9.toInt(),
            panel = WHITE,
            primary = 0xFF2B2F36.toInt(),
            secondary = RED,
            onBackground = 0xFF1F2328.toInt(),
            onPanel = 0xFF1F2328.toInt(),
            priceBackground = 0xFF2B2F36.toInt(),
            priceText = WHITE,
            priceConditionText = 0xFFE5E7EB.toInt(),
            badgeBackground = RED,
            badgeText = WHITE,
            serifTitle = false,
            panelRadius = 10f,
            priceRadius = 12f,
            photoRadius = 8f,
            priceSheen = false,
            footerSlash = false,
            headerAccentWidth = 96f,
            blockBorder = 0xFFD8DCE2.toInt(),
        )
        // SPEC 042 — Futurista: azul-escuro/preto com ciano e roxo, molduras angulares.
        AdsTemplate.FUTURISTIC -> AdsPalette(
            background = 0xFF05070F.toInt(),
            panel = 0xFF0E1B2E.toInt(),
            primary = 0xFF22D3EE.toInt(),
            secondary = 0xFF8B5CF6.toInt(),
            onBackground = 0xFFE6F6FF.toInt(),
            onPanel = 0xFFE6F6FF.toInt(),
            priceBackground = 0xFF0A1B2B.toInt(),
            priceText = 0xFF67E8F9.toInt(),
            priceConditionText = 0xFFE6F6FF.toInt(),
            badgeBackground = 0xFF8B5CF6.toInt(),
            badgeText = WHITE,
            serifTitle = false,
            panelRadius = 2f,
            priceRadius = 2f,
            photoRadius = 2f,
            priceSheen = true,
            footerSlash = true,
            headerAccentWidth = 240f,
            blockBorder = 0x8022D3EE.toInt(),
        )
        // SPEC 042 — Racing: vermelho/preto/branco, amarelo de detalhe, bandeira quadriculada.
        AdsTemplate.RACING -> AdsPalette(
            background = 0xFF0C0C0C.toInt(),
            panel = 0xFF1C1C1C.toInt(),
            primary = 0xFFE53935.toInt(),
            secondary = 0xFFFFD600.toInt(),
            onBackground = WHITE,
            onPanel = WHITE,
            priceBackground = 0xFFE53935.toInt(),
            priceText = WHITE,
            priceConditionText = WHITE,
            badgeBackground = 0xFFFFD600.toInt(),
            badgeText = BLACK,
            serifTitle = false,
            panelRadius = 2f,
            priceRadius = 2f,
            photoRadius = 2f,
            priceSheen = false,
            footerSlash = true,
            headerAccentWidth = 300f,
        )
        // SPEC 042 — Vintage: creme/bege/marrom, vermelho-escuro e verde-oliva, papel envelhecido.
        AdsTemplate.VINTAGE -> AdsPalette(
            background = 0xFFF0E4CB.toInt(),
            panel = 0xFFFAF2E0.toInt(),
            primary = 0xFF8C2F28.toInt(),
            secondary = 0xFF6B6B3A.toInt(),
            onBackground = 0xFF3B2A1E.toInt(),
            onPanel = 0xFF3B2A1E.toInt(),
            priceBackground = 0xFF8C2F28.toInt(),
            priceText = 0xFFF7EBD3.toInt(),
            priceConditionText = 0xFFF7EBD3.toInt(),
            badgeBackground = 0xFF3E2C1F.toInt(),
            badgeText = 0xFFF2E6CE.toInt(),
            serifTitle = true,
            panelRadius = 6f,
            priceRadius = 6f,
            photoRadius = 3f,
            priceSheen = false,
            footerSlash = false,
            headerAccentWidth = 150f,
            blockBorder = 0xFFB08A5A.toInt(),
            blockBorderWidth = 3f,
        )
        // SPEC 042 — Luxo: preto/grafite com champanhe e dourado discreto, acabamento metálico.
        AdsTemplate.LUXURY -> AdsPalette(
            background = 0xFF0A0A0B.toInt(),
            panel = 0xFF161618.toInt(),
            primary = 0xFFD9C39A.toInt(),
            secondary = 0xFFB08D57.toInt(),
            onBackground = 0xFFF4EFE6.toInt(),
            onPanel = 0xFFF4EFE6.toInt(),
            priceBackground = 0xFF131315.toInt(),
            priceText = 0xFFE8D7B0.toInt(),
            priceConditionText = 0xFFCDBB95.toInt(),
            badgeBackground = 0xFF121214.toInt(),
            badgeText = 0xFFD9C39A.toInt(),
            serifTitle = true,
            panelRadius = 0f,
            priceRadius = 0f,
            photoRadius = 0f,
            priceSheen = true,
            footerSlash = false,
            headerAccentWidth = 120f,
            blockBorder = 0xFFB08D57.toInt(),
        )
        // SPEC 042 — Catálogo: branco/cinza/azul/grafite, grade, divisórias e alinhamento reto.
        AdsTemplate.CATALOG -> AdsPalette(
            background = WHITE,
            panel = 0xFFF2F4F7.toInt(),
            primary = 0xFF1F5FAF.toInt(),
            secondary = 0xFFC62828.toInt(),
            onBackground = 0xFF1E242B.toInt(),
            onPanel = 0xFF1E242B.toInt(),
            priceBackground = 0xFF1F5FAF.toInt(),
            priceText = WHITE,
            priceConditionText = WHITE,
            badgeBackground = 0xFFE8EDF3.toInt(),
            badgeText = 0xFF1E242B.toInt(),
            serifTitle = false,
            panelRadius = 0f,
            priceRadius = 0f,
            photoRadius = 0f,
            priceSheen = false,
            footerSlash = false,
            headerAccentWidth = 320f,
            blockBorder = 0xFFC9D2DC.toInt(),
        )
    }
}
