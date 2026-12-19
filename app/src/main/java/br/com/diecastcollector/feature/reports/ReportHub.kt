package br.com.diecastcollector.feature.reports

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.ui.graphics.vector.ImageVector
import br.com.diecastcollector.R

/** Seis relatórios analíticos do hub (FR-6002). */
public enum class ReportKind {
    COMPOSITION,
    PRICIEST,
    SPENDING,
    DUPLICATES,
    VALUATIONS,
    COMPLETION,
}

public data class ReportHubItem(
    val kind: ReportKind,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
)

/** Ordem fixa RF01–RF06 do hub (contrato §Hub). */
public fun reportHubItems(): List<ReportHubItem> = listOf(
    ReportHubItem(
        kind = ReportKind.COMPOSITION,
        titleRes = R.string.report_composition_screen_title,
        descriptionRes = R.string.report_composition_desc,
        icon = Icons.Filled.BarChart,
    ),
    ReportHubItem(
        kind = ReportKind.PRICIEST,
        titleRes = R.string.report_priciest_title,
        descriptionRes = R.string.report_priciest_desc,
        icon = Icons.Filled.AttachMoney,
    ),
    ReportHubItem(
        kind = ReportKind.SPENDING,
        titleRes = R.string.report_spending_title,
        descriptionRes = R.string.report_spending_desc,
        icon = Icons.Filled.DateRange,
    ),
    ReportHubItem(
        kind = ReportKind.DUPLICATES,
        titleRes = R.string.report_duplicates_title,
        descriptionRes = R.string.report_duplicates_desc,
        icon = Icons.Filled.ContentCopy,
    ),
    ReportHubItem(
        kind = ReportKind.VALUATIONS,
        titleRes = R.string.report_valuations_title,
        descriptionRes = R.string.report_valuations_desc,
        icon = Icons.AutoMirrored.Filled.TrendingUp,
    ),
    ReportHubItem(
        kind = ReportKind.COMPLETION,
        titleRes = R.string.report_completion_title,
        descriptionRes = R.string.report_completion_desc,
        icon = Icons.Filled.Checklist,
    ),
)

/** Filtro comum: seleção única por dimensão, combinação por E (FR-6161, FR-6163). */
public data class ReportFilter(
    val dimension: String = "",
    val selections: Map<String, String> = emptyMap(),
) {
    public val isActive: Boolean get() = selections.isNotEmpty()

    public val countActive: Int get() = selections.size

    /** A v1 aceita uma seleção por dimensão; faixas de valor ficam fora deste tipo. */
    public val isSingleValue: Boolean get() = selections.size <= 1

    public fun withSelection(dimension: String, value: String?): ReportFilter =
        if (value == null) {
            copy(selections = selections - dimension)
        } else {
            copy(selections = selections + (dimension to value))
        }

    public fun cleared(): ReportFilter = copy(selections = emptyMap())
}
