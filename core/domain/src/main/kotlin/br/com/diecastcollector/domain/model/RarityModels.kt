package br.com.diecastcollector.domain.model

import java.time.Instant

/** Família de exibição da classificação (data-model.md §2). */
public enum class RarityFamily {
    TREASURE_HUNT,
    CHASE_SPECIAL,
    VARIANT,
    OTHER,
}

/** Onde o tipo pode ser associado: variante (regra) ou exemplar (Error Car). */
public enum class RarityTargetScope {
    VARIANT,
    EXEMPLAR,
}

/** Situação da classificação; a ordem declara a força (CONFIRMED é a mais forte). */
public enum class RarityStatus {
    CONFIRMED,
    DISPUTED,
    REPORTED,
    PENDING,
}

/** Categoria da fonte; só as três primeiras sustentam CONFIRMED (FR-3072). */
public enum class RaritySourceCategory {
    MANUFACTURER_OFFICIAL,
    DISTRIBUTOR,
    SPECIALIST_PUBLICATION,
    COLLECTOR,
    USER,
    OTHER,
    ;

    /** Só oficial, distribuidor e publicação especializada sustentam CONFIRMED (RN-03). */
    public val isEligible: Boolean
        get() = this == MANUFACTURER_OFFICIAL || this == DISTRIBUTOR ||
            this == SPECIALIST_PUBLICATION
}

/** Tipo do catálogo local de raridades (FR-3061, FR-3099). */
public data class RarityType(
    val id: String,
    val code: String,
    val name: String,
    val family: RarityFamily,
    val targetScope: RarityTargetScope = RarityTargetScope.VARIANT,
    val description: String? = null,
    val identifyingFeatures: String? = null,
    val isSystem: Boolean = false,
    val isActive: Boolean = true,
    val sortOrder: Int = 0,
    val archivedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "Nome do tipo é obrigatório." }
    }
}

/** Fonte que sustenta uma classificação (FR-3074). */
public data class RaritySource(
    val id: String,
    val classificationId: String,
    val category: RaritySourceCategory,
    val title: String,
    val reference: String? = null,
    val consultedAt: Instant? = null,
    val notes: String? = null,
    val createdAt: Instant,
)

/**
 * Foto existente do exemplar usada como evidência (D-06).
 * A legenda é opcional e o arquivo nunca é copiado: só o vínculo é gravado.
 */
public data class RarityPhotoEvidence(
    val photoId: String,
    val caption: String? = null,
)

/** Classificação de raridade de uma variante ou exemplar (D-01, FR-3060). */
public data class RarityClassification(
    val id: String,
    val typeId: String,
    val typeName: String,
    val typeCode: String,
    val family: RarityFamily,
    val variantId: String,
    val exemplarId: String? = null,
    val status: RarityStatus = RarityStatus.REPORTED,
    val editionName: String? = null,
    val seriesId: String? = null,
    val year: Int? = null,
    val manufacturerId: String? = null,
    val editionCode: String? = null,
    val productionQuantity: Int? = null,
    val region: String? = null,
    val eventName: String? = null,
    val storeName: String? = null,
    val specialFeatures: String? = null,
    val notes: String? = null,
    val sources: List<RaritySource> = emptyList(),
    val photos: List<RarityPhotoEvidence> = emptyList(),
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    /** Fonte principal: a elegível mais antiga; sem elegível, a mais antiga (data-model.md §7). */
    val primarySource: RaritySource?
        get() = sources
            .sortedWith(
                compareByDescending<RaritySource> { it.category.isEligible }
                    .thenBy { it.consultedAt ?: it.createdAt }
                    .thenBy { it.createdAt }
                    .thenBy { it.id },
            )
            .firstOrNull()
}

/** Entrada do selo: o que o cartão do Catálogo precisa mostrar. */
public data class RarityBadge(
    val typeId: String,
    val typeName: String,
    val typeCode: String,
    val family: RarityFamily,
    val status: RarityStatus,
)

/** Resumo por variante (data-model.md §7). */
public data class RaritySummary(
    val variantId: String,
    val badges: List<RarityBadge>,
    val strongestStatus: RarityStatus,
) {
    val count: Int get() = badges.size
}

/** Filtro do Catálogo: tipos/famílias e situação (OU dentro da dimensão). */
public data class RarityFilter(
    val typeIds: Set<String> = emptySet(),
    val families: Set<RarityFamily> = emptySet(),
    val statuses: Set<RarityStatus> = emptySet(),
) {
    val isEmpty: Boolean get() = typeIds.isEmpty() && families.isEmpty() && statuses.isEmpty()

    /** Uma variante passa se algum selo casar com tipos/famílias E se a situação for aceita. */
    public fun accepts(summary: RaritySummary?): Boolean {
        if (isEmpty) return true
        if (summary == null || summary.badges.isEmpty()) return false
        val byType = typeIds.isEmpty() && families.isEmpty() ||
            summary.badges.any { badge ->
                (typeIds.isEmpty() || badge.typeId in typeIds) &&
                    (families.isEmpty() || badge.family in families)
            }
        if (!byType) return false
        return statuses.isEmpty() || summary.strongestStatus in statuses
    }
}

/** Contagem por tipo para o relatório (FR-3086–FR-3088). */
public data class RarityCount(
    val typeId: String,
    val typeName: String,
    val family: RarityFamily,
    val variantCount: Int,
    val exemplarCount: Int,
)

/** Recorte de raridades do relatório de inventário. */
public data class RarityReport(
    val counts: List<RarityCount>,
    val pending: List<RarityPendingRow>,
    val variantTotal: Int,
    val exemplarTotal: Int,
)

/** Linha de pendência de confirmação. */
public data class RarityPendingRow(
    val variantId: String,
    val variantLabel: String,
    val typeName: String,
    val typeId: String,
    val status: RarityStatus,
    val eventName: String? = null,
    val storeName: String? = null,
    val region: String? = null,
    val editionName: String? = null,
    val editionCode: String? = null,
    val productionQuantity: Int? = null,
    val specialFeatures: String? = null,
    val notes: String? = null,
)

/** Entrada de fonte usada ao salvar (ainda sem id). */
public data class RaritySourceDraft(
    val category: RaritySourceCategory,
    val title: String,
    val reference: String? = null,
    val consultedAt: Instant? = null,
    val notes: String? = null,
)

/** Classificação a gravar; `id == null` cria, senão atualiza (RN-02). */
public data class RarityClassificationDraft(
    val id: String? = null,
    val typeId: String,
    val variantId: String,
    val exemplarId: String? = null,
    val status: RarityStatus = RarityStatus.REPORTED,
    val editionName: String? = null,
    val seriesId: String? = null,
    val year: Int? = null,
    val manufacturerId: String? = null,
    val editionCode: String? = null,
    val productionQuantity: Int? = null,
    val region: String? = null,
    val eventName: String? = null,
    val storeName: String? = null,
    val specialFeatures: String? = null,
    val notes: String? = null,
    val sources: List<RaritySourceDraft> = emptyList(),
    val photos: List<RarityPhotoEvidence> = emptyList(),
)
