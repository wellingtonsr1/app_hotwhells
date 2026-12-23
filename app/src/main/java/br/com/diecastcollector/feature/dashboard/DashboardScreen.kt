package br.com.diecastcollector.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.model.CollectionProgress
import br.com.diecastcollector.domain.model.DashboardEntry
import br.com.diecastcollector.domain.model.DashboardSnapshot
import br.com.diecastcollector.feature.settings.BackupReminder
import br.com.diecastcollector.feature.settings.BackupWarningCard
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.ProgressBar
import br.com.diecastcollector.ui.components.isMediumOrWider
import br.com.diecastcollector.ui.format.formatCentsPtBr
import br.com.diecastcollector.ui.format.formatIsoDatePtBr
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.abs

/** Marcas de teste das seções do painel (T323, spec 035). */
public object DashboardTags {
    public const val METRIC: String = "dashboard-metric"
    public const val MAIN_CARD: String = "dashboard-main-card"
    public const val ACQUISITION_ITEM: String = "dashboard-acquisition-item"
    public const val SEE_ALL: String = "dashboard-see-all"
    public const val SUMMARY_TOGGLE: String = "dashboard-summary-toggle"
    public const val FINANCIAL_SUMMARY: String = "dashboard-financial-summary"
    public const val STATISTICS: String = "dashboard-statistics"
}

/**
 * Painel do estado da coleção (US3, FR-001–FR-011; reformulado na spec 035).
 *
 * A tela não formata moeda nem percentual a partir do banco: recebe o snapshot já agregado
 * e só decide como mostrar. Quando a leitura falha, mostra erro — não zero.
 */
@Composable
public fun DashboardScreen(
    modifier: Modifier = Modifier,
    onBackup: () -> Unit = {},
    onExemplarClick: (String) -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reminder by viewModel.reminder.collectAsStateWithLifecycle()
    DashboardContent(
        state = state,
        reminder = reminder,
        onBackup = onBackup,
        onExemplarClick = onExemplarClick,
        modifier = modifier,
    )
}

@Composable
internal fun DashboardContent(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    reminder: BackupReminder? = null,
    onBackup: () -> Unit = {},
    onExemplarClick: (String) -> Unit = {},
) {
    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            // Mesmo cabeçalho das demais telas (título em `headlineSmall` + ajuda à direita,
            // recuos de 16/12 dp).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.dashboard_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                HelpTopBarAction()
            }
            // Spec 017, FR-004: o colecionador vê no Painel que o backup completo está
            // pendente, com a data do último e o caminho para gerar o pacote manual.
            reminder?.let { current ->
                BackupWarningCard(
                    reminder = current,
                    onCreateBackup = onBackup,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val bodyModifier = Modifier.fillMaxSize()
                when (state) {
                    DashboardUiState.Loading -> Box(bodyModifier, contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                    is DashboardUiState.Error -> ErrorBody(bodyModifier, state)

                    is DashboardUiState.Ready -> if (state.snapshot.isEmpty) {
                        EmptyBody(bodyModifier)
                    } else {
                        DashboardBody(bodyModifier, state.snapshot, onExemplarClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBody(modifier: Modifier, state: DashboardUiState.Error) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.dashboard_error_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = state.message ?: stringResource(R.string.dashboard_error_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyBody(modifier: Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.dashboard_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.dashboard_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DashboardBody(
    modifier: Modifier,
    snapshot: DashboardSnapshot,
    onExemplarClick: (String) -> Unit,
) {
    var acquisitionsExpanded by rememberSaveable { mutableStateOf(false) }
    var summaryExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { CollectionMainCard(snapshot) }
        item { QuickIndicatorGrid(snapshot) }
        item {
            AcquisitionsSection(
                entries = snapshot.latestAcquisitions,
                expanded = acquisitionsExpanded,
                onToggleExpand = { acquisitionsExpanded = !acquisitionsExpanded },
                onExemplarClick = onExemplarClick,
            )
        }
        item {
            SummarySection(
                snapshot = snapshot,
                expanded = summaryExpanded,
                onToggle = { summaryExpanded = !summaryExpanded },
            )
        }
    }
}

/** Card principal "Minha coleção" (spec 035, FR-002, FR-003). */
@Composable
private fun CollectionMainCard(snapshot: DashboardSnapshot) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DashboardTags.MAIN_CARD),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.dashboard_main_card_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = snapshot.ownedExemplars.toString(),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = stringResource(R.string.dashboard_main_card_exemplars),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.dashboard_main_card_summary,
                        snapshot.distinctModels,
                        snapshot.distinctVariants,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/** Os quatro indicadores rápidos, apenas informativos (FR-004–FR-006). */
@Composable
private fun QuickIndicatorGrid(snapshot: DashboardSnapshot) {
    val windowSizeClass = LocalWindowSizeClass.current
    val fontScale = LocalConfiguration.current.fontScale
    val columns = if (fontScale >= FONT_SCALE_LIMIT || !windowSizeClass.isMediumOrWider) {
        COMPACT_INDICATOR_COLUMNS
    } else {
        WIDE_INDICATOR_COLUMNS
    }
    val items = listOf(
        QuickIndicatorItem(
            icon = Icons.Filled.FavoriteBorder,
            label = stringResource(R.string.dashboard_metric_wanted),
            value = snapshot.wantedItems.toString(),
        ),
        QuickIndicatorItem(
            icon = Icons.Filled.Payments,
            label = stringResource(R.string.dashboard_quick_invested),
            value = moneyText(snapshot.investedCents),
        ),
        QuickIndicatorItem(
            icon = Icons.Filled.ContentCopy,
            label = stringResource(R.string.dashboard_metric_duplicates),
            value = snapshot.variantsWithDuplicates.toString(),
        ),
        QuickIndicatorItem(
            icon = Icons.Filled.Factory,
            label = stringResource(R.string.dashboard_metric_manufacturers),
            value = snapshot.distinctManufacturers.toString(),
        ),
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { item ->
                    QuickIndicatorCard(
                        item = item,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private data class QuickIndicatorItem(
    val icon: ImageVector,
    val label: String,
    val value: String,
)

@Composable
private fun QuickIndicatorCard(
    item: QuickIndicatorItem,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.testTag(DashboardTags.METRIC),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = item.value,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
            )
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AcquisitionsSection(
    entries: List<DashboardEntry>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onExemplarClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dashboard_latest_acquisitions),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (entries.size > INITIAL_ACQUISITIONS) {
                TextButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag(DashboardTags.SEE_ALL),
                ) {
                    Text(
                        text = stringResource(
                            if (expanded) R.string.dashboard_show_less else R.string.dashboard_show_all,
                        ),
                    )
                }
            }
        }
        if (entries.isEmpty()) {
            Text(
                text = stringResource(R.string.dashboard_latest_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val visible = if (expanded) {
                entries.take(MAX_ACQUISITIONS)
            } else {
                entries.take(INITIAL_ACQUISITIONS)
            }
            visible.forEach { entry ->
                AcquisitionCard(entry = entry, onClick = { onExemplarClick(entry.id) })
            }
        }
    }
}

/** Cartão de aquisição recente com foto em largura total e texto abaixo (FR-007–FR-010). */
@Composable
private fun AcquisitionCard(
    entry: DashboardEntry,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DashboardTags.ACQUISITION_ITEM)
            .clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(PHOTO_ASPECT_RATIO)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val path = entry.photoPath
                var loadFailed by remember(path) { mutableStateOf(false) }
                when {
                    path == null -> Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = stringResource(R.string.catalog_thumbnail_no_photo),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )

                    loadFailed -> Icon(
                        imageVector = Icons.Filled.BrokenImage,
                        contentDescription = stringResource(R.string.photo_missing_description),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp),
                    )

                    else -> AsyncImage(
                        model = File(LocalContext.current.filesDir, path),
                        contentDescription = stringResource(R.string.catalog_thumbnail_photo, entry.title),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                        onError = { loadFailed = true },
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(text = entry.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = formatIsoDatePtBr(entry.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val details = listOfNotNull(
                    entry.subtitle.takeIf { it.isNotBlank() },
                    entry.series?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (details.isNotEmpty()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Seção recolhível "Resumo da coleção" (FR-026). */
@Composable
private fun SummarySection(
    snapshot: DashboardSnapshot,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(DashboardTags.SUMMARY_TOGGLE)
                .clickable(onClick = onToggle),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_summary_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_summary_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.dashboard_summary_collapse else R.string.dashboard_summary_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (expanded) {
            FinancialSummary(snapshot)
            StatisticsSection(snapshot)
            CollectionsSection(snapshot.collectionProgress)
            Section(stringResource(R.string.dashboard_latest_entries), snapshot.latestEntries)
        }
    }
}

/** Resumo financeiro: mesmos valores e o mesmo aviso de origem (FR-013–FR-016). */
@Composable
private fun FinancialSummary(snapshot: DashboardSnapshot) {
    Column(
        modifier = Modifier.testTag(DashboardTags.FINANCIAL_SUMMARY),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboard_financial_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_invested),
                    value = moneyText(snapshot.investedCents),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_estimated),
                    value = moneyText(snapshot.estimatedCents),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_difference),
                    value = moneyText(snapshot.estimatedDifferenceCents),
                    valueColor = if (snapshot.estimatedDifferenceCents < 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        Color.Unspecified
                    },
                )
            }
        }
        EstimateCard(snapshot)
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
        )
    }
}

/** Estatísticas da coleção com os seis indicadores de FR-017. */
@Composable
private fun StatisticsSection(snapshot: DashboardSnapshot) {
    Column(
        modifier = Modifier.testTag(DashboardTags.STATISTICS),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboard_statistics_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_models),
                    value = snapshot.distinctModels.toString(),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_variants),
                    value = snapshot.distinctVariants.toString(),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_manufacturers),
                    value = snapshot.distinctManufacturers.toString(),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_series),
                    value = snapshot.distinctSeries.toString(),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_collections),
                    value = snapshot.activeCollections.toString(),
                )
                SummaryRow(
                    label = stringResource(R.string.dashboard_metric_duplicates),
                    value = snapshot.variantsWithDuplicates.toString(),
                )
            }
        }
    }
}

/**
 * Selo de estimativa (T055): diz de onde vem o número e quantos exemplares ficaram fora.
 * Sem esse aviso, "estimado" pareceria avaliação de mercado.
 */
@Composable
private fun EstimateCard(snapshot: DashboardSnapshot) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.dashboard_estimate_badge),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.dashboard_estimate_note),
                style = MaterialTheme.typography.bodySmall,
            )
            snapshot.latestValuationDate?.let { date ->
                Text(
                    text = stringResource(R.string.dashboard_estimate_until, formatIsoDatePtBr(date)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (snapshot.exemplarsWithoutValuation > 0) {
                Text(
                    text = pluralStringResource(
                        R.plurals.dashboard_estimate_missing,
                        snapshot.exemplarsWithoutValuation,
                        snapshot.exemplarsWithoutValuation,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, entries: List<DashboardEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        if (entries.isEmpty()) {
            Text(
                text = stringResource(R.string.dashboard_latest_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Card {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    entries.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = entry.title, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = entry.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = formatIsoDatePtBr(entry.date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionsSection(progress: List<CollectionProgress>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.dashboard_collections),
            style = MaterialTheme.typography.titleMedium,
        )
        if (progress.isEmpty()) {
            Text(
                text = stringResource(R.string.dashboard_collections_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    progress.forEach { CollectionRow(it) }
                }
            }
        }
    }
}

@Composable
private fun CollectionRow(progress: CollectionProgress) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = progress.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = pluralStringResource(
                    R.plurals.dashboard_collection_progress,
                    progress.known,
                    progress.owned,
                    progress.known,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProgressBar(fraction = progress.percent / 100f, barHeight = 6.dp)
    }
}

/** `R$ 1.234,56`; a formatação de centavos vem de `core/ui` (T098). */
@Composable
private fun moneyText(cents: Long): String {
    val absolute = stringResource(R.string.dashboard_money, formatCentsPtBr(abs(cents)))
    return if (cents < 0L) "-$absolute" else absolute
}

private const val INITIAL_ACQUISITIONS = 5
private const val MAX_ACQUISITIONS = 50
private const val COMPACT_INDICATOR_COLUMNS = 2
private const val WIDE_INDICATOR_COLUMNS = 4
private const val FONT_SCALE_LIMIT = 1.3f
private const val PHOTO_ASPECT_RATIO = 4f / 3f
