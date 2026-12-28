package br.com.diecastcollector.data.ads

import br.com.diecastcollector.domain.model.AdsTemplate

/**
 * Tokens visuais dos modelos (R-009). Cores fixas: a arte não segue o tema do app.
 * Nenhuma marca de terceiro é desenhada; o nome exibido é Diecast Collector (IP.1/IP.3).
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
    }
}
