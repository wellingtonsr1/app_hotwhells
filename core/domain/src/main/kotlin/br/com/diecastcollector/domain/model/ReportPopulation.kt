package br.com.diecastcollector.domain.model

/** Localização física ativa usada nos filtros dos relatórios (FR-6160). */
public data class ReportLocation(
    val id: String,
    val name: String,
    val parentId: String? = null,
)

/**
 * Exemplar da população dos relatórios (PD-01): todos os status entram.
 *
 * Campos financeiros ficam nulos quando o dado não existe; nunca viram zero (RC-13).
 */
public data class ReportExemplar(
    val exemplarId: String,
    val internalCode: String,
    val modelId: String,
    val modelName: String,
    val manufacturerId: String,
    val manufacturerName: String,
    val seriesId: String? = null,
    val seriesName: String? = null,
    val scale: String,
    val variantId: String,
    val colorName: String? = null,
    val releaseYear: Int? = null,
    val condition: String,
    val status: String,
    val locationId: String? = null,
    val locationName: String? = null,
    val primaryPhotoPath: String? = null,
    val acquisitionDate: String? = null,
    val acquisitionPriceCents: Long? = null,
    val acquisitionShippingCents: Long? = null,
    val acquisitionDiscountCents: Long? = null,
    val valuationValueCents: Long? = null,
    val valuationDate: String? = null,
    val valuationSource: String? = null,
    val offerAvailability: String? = null,
    val offerAskingPriceCents: Long? = null,
    val activeNegotiationType: String? = null,
    val activeNegotiationStatus: String? = null,
) {
    /** Rótulo curto da variante (cor e ano), quando houver. */
    public val variantLabel: String
        get() = listOfNotNull(
            colorName?.takeIf { it.isNotBlank() },
            releaseYear?.toString(),
        ).joinToString(" · ")

    /** Saídas entram nos relatórios, mas são identificadas à parte (PD-01). */
    public val isExit: Boolean
        get() = status != "OWNED"
}

/** População completa e localizações ativas para os filtros dos relatórios. */
public data class ReportPopulation(
    val exemplars: List<ReportExemplar> = emptyList(),
    val locations: List<ReportLocation> = emptyList(),
)
