package br.com.diecastcollector.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

/** Agrupamentos do RF01 (FR-6020). */
public enum class ReportGrouping {
    MANUFACTURER,
    SERIES,
    SCALE,
    MANUFACTURER_SERIES,
    MANUFACTURER_SCALE,
    SERIES_SCALE,
}

/** Linha agregada de composição: modelos distintos, exemplares e participação (RC-02/RC-03). */
public data class CompositionGroup(
    val key: String,
    val label: String,
    val distinctModels: Int,
    val exemplars: Int,
    /** Percentual em décimos de ponto (333 = 33,3%). `null` quando o total é zero. */
    val percentTenths: Long?,
    /** `true` quando o grupo reúne mais de uma grafia do mesmo nome (só exibição). */
    val normalized: Boolean = false,
)

/** Base de valor do RF02 (FR-6040, PD-09). */
public enum class PriceBase { ESTIMATED, PAID }

/** Linha do ranking de miniaturas mais caras (PD-02: linha = exemplar). */
public data class PriceRankingItem(
    val exemplarId: String,
    val internalCode: String,
    val modelName: String,
    val manufacturerName: String,
    val seriesName: String? = null,
    val variantLabel: String? = null,
    val primaryPhotoPath: String? = null,
    val baseValueCents: Long,
    val referenceDate: IsoDate? = null,
    val paidCents: Long? = null,
    val estimatedCents: Long? = null,
    val valuationSource: String? = null,
    val acquisitionDate: IsoDate? = null,
    val valuationDate: IsoDate? = null,
    /** Status do exemplar (PD-01): saídas aparecem marcadas na linha. */
    val status: String? = null,
) {
    public val isExit: Boolean get() = status != null && status != "OWNED"

    /** Estimado − pago; só existe quando os dois valores existem (FR-6046). */
    public val differenceCents: Long?
        get() = if (paidCents != null && estimatedCents != null) {
            estimatedCents - paidCents
        } else {
            null
        }
}

/** Motivo de exclusão do ranking do RF05 (FR-6104, FR-6105). */
public enum class ValuationExclusion {
    SEM_AVALIACAO,
    SEM_AQUISICAO,
    DATAS_INCONSISTENTES,
}

/**
 * Linha do RF05: custo de aquisição × avaliação atual.
 *
 * Reutiliza `Acquisition.totalCost()` e `Valuation` na fábrica [from]. O percentual só é
 * calculado quando o custo é maior que zero; custo zero tem absoluta e percentual nulo
 * (FR-6102, FR-6103).
 */
public data class ValuationItem(
    val exemplarId: String,
    val internalCode: String,
    val modelName: String,
    val manufacturerName: String,
    val seriesName: String? = null,
    val variantLabel: String? = null,
    val primaryPhotoPath: String? = null,
    val paidCents: Long? = null,
    val currentCents: Long? = null,
    val acquisitionDate: IsoDate? = null,
    val valuationDate: IsoDate? = null,
    val valuationSource: String? = null,
    val exclusion: ValuationExclusion? = null,
    /** Status do exemplar (PD-01): saídas aparecem marcadas na linha. */
    val status: String? = null,
    /** Escala do exemplar (só exibição no cartão). */
    val scale: String? = null,
) {
    public val isExit: Boolean get() = status != null && status != "OWNED"

    /** Valor atual − custo de aquisição; nulo quando falta dado ou há data inconsistente. */
    public val absoluteDiffCents: Long?
        get() = if (exclusion == null && paidCents != null && currentCents != null) {
            currentCents - paidCents
        } else {
            null
        }

    /** Percentual em décimos de ponto; nulo quando custo ausente, zero ou exclusão. */
    public val percentTenths: Long?
        get() {
            val paid = paidCents ?: return null
            val current = currentCents ?: return null
            if (exclusion != null || paid <= 0L) return null
            return ReportMath.percentTenths(current - paid, paid)
        }

    public val isCalculable: Boolean
        get() = exclusion == null && paidCents != null && currentCents != null

    public val percentNotCalculableZeroCost: Boolean
        get() = exclusion == null && paidCents == 0L && currentCents != null

    public companion object {
        public fun from(
            exemplarId: String,
            internalCode: String,
            modelName: String,
            manufacturerName: String,
            seriesName: String? = null,
            variantLabel: String? = null,
            primaryPhotoPath: String? = null,
            acquisition: Acquisition?,
            valuation: Valuation?,
            status: String? = null,
            scale: String? = null,
        ): ValuationItem {
            val paid = acquisition?.totalCost()?.cents
            val current = valuation?.value?.cents
            val exclusion = when {
                valuation == null -> ValuationExclusion.SEM_AVALIACAO
                paid == null -> ValuationExclusion.SEM_AQUISICAO
                acquisition?.date?.let { valuation.date.value.isBefore(it.value) } == true ->
                    ValuationExclusion.DATAS_INCONSISTENTES
                else -> null
            }
            return ValuationItem(
                exemplarId = exemplarId,
                internalCode = internalCode,
                modelName = modelName,
                manufacturerName = manufacturerName,
                seriesName = seriesName,
                variantLabel = variantLabel,
                primaryPhotoPath = primaryPhotoPath,
                paidCents = paid,
                currentCents = current,
                acquisitionDate = acquisition?.date,
                valuationDate = valuation?.date,
                valuationSource = valuation?.source,
                exclusion = exclusion,
                status = status,
                scale = scale,
            )
        }
    }
}

/** Status do RF06 (FR-6133). */
public enum class CollectionReportStatus {
    COMPLETA,
    INCOMPLETA,
    SEM_DEFINICAO,
    DADOS_INSUFICIENTES,
}

/** Progresso de uma coleção reutilizando a regra de `CollectionProgressCalculator` (RC-11). */
public data class CollectionReportItem(
    val collectionId: String,
    val name: String,
    val known: Int,
    val owned: Int,
    val itemCount: Int = 0,
    val status: CollectionReportStatus,
) {
    /** Percentual inteiro igual ao do Painel/Coleções; `null` quando `known = 0`. */
    public val percent: Int?
        get() = if (known <= 0) null else ((owned.toLong() * 100L) / known.toLong()).toInt().coerceIn(0, 100)

    public val missingUnits: Int get() = (known - owned).coerceAtLeast(0)

    public companion object {
        public fun from(
            progress: CollectionProgress,
            insufficientData: Boolean = false,
        ): CollectionReportItem {
            val status = when {
                insufficientData -> CollectionReportStatus.DADOS_INSUFICIENTES
                progress.known <= 0 -> CollectionReportStatus.SEM_DEFINICAO
                progress.owned >= progress.known -> CollectionReportStatus.COMPLETA
                else -> CollectionReportStatus.INCOMPLETA
            }
            return CollectionReportItem(
                collectionId = progress.id,
                name = progress.name,
                known = progress.known,
                owned = progress.owned,
                itemCount = progress.itemCount,
                status = status,
            )
        }
    }
}

/** Grupo do RF04: exemplares da mesma variante (RC-10). */
public data class DuplicateGroupItem(
    val variantId: String,
    val manufacturerName: String,
    val modelName: String,
    val seriesName: String? = null,
    val variantLabel: String? = null,
    val primaryPhotoPath: String? = null,
    val total: Int,
    val available: Int,
)

/** Cálculos percentuais comuns aos relatórios (RC-03, RC-06). */
public object ReportMath {

    /**
     * Percentual em décimos de ponto (333 = 33,3%), arredondado a uma casa com meio para
     * cima. `null` quando o denominador é zero: ausência não vira 0%.
     */
    public fun percentTenths(numerator: Long, denominator: Long): Long? {
        if (denominator <= 0L) return null
        return BigDecimal(numerator)
            .multiply(BigDecimal(1000))
            .divide(BigDecimal(denominator), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    /** Formata décimos de ponto como `33,3%` ou `-12,5%`. */
    public fun formatPercent(tenths: Long): String {
        val sign = if (tenths < 0) "-" else ""
        val abs = kotlin.math.abs(tenths)
        return "$sign${abs / 10},${abs % 10}%"
    }

    /** Como [formatPercent], com `+` explícito para valores positivos. */
    public fun formatSignedPercent(tenths: Long): String {
        val sign = if (tenths > 0) "+" else ""
        return "$sign${formatPercent(tenths)}"
    }
}
