package br.com.diecastcollector.feature.duplicates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.SubscreenTopBar
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.Condition
import br.com.diecastcollector.domain.model.DuplicateAvailability
import br.com.diecastcollector.domain.model.DuplicateExemplar
import br.com.diecastcollector.domain.model.DuplicateGroup
import br.com.diecastcollector.feature.catalog.labelRes
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.format.formatMoneyPtBr

/**
 * Duplicados por variante (T080/T084, FR-065–FR-067).
 *
 * Cada cartão é uma variante com mais de um exemplar possuído — o mesmo modelo em outra
 * pintura não entra. Do exemplar saem as duas ações da história: marcar disponibilidade e
 * negociar.
 */
@Composable
public fun DuplicatesScreen(
    onBack: () -> Unit,
    onOpenNegotiation: (exemplarId: String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateAd: (exemplarId: String) -> Unit = {},
    onCreateBatchAd: (exemplarIds: List<String>) -> Unit = {},
    adSavedMessage: String? = null,
    onAdSavedMessageShown: () -> Unit = {},
    viewModel: DuplicatesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    DuplicatesContent(
        state = state,
        onBack = onBack,
        onOpenNegotiation = onOpenNegotiation,
        onCreateAd = onCreateAd,
        onCreateBatchAd = onCreateBatchAd,
        onSelect = viewModel::onSelect,
        onDismissSheet = viewModel::onDismissSheet,
        onSaveOffer = viewModel::onSaveOffer,
        onMessageShown = viewModel::onMessageShown,
        adSavedMessage = adSavedMessage,
        onAdSavedMessageShown = onAdSavedMessageShown,
        modifier = modifier,
    )
}

/**
 * Corpo dos duplicados sem o ViewModel (T321).
 *
 * Existe para o teste medir as colunas por classe de janela sem semear o banco: a grade é
 * a mesma que a tela monta em produção, com as mesmas ações por cartão.
 */
@Composable
internal fun DuplicatesContent(
    state: DuplicatesUiState,
    onBack: () -> Unit,
    onOpenNegotiation: (exemplarId: String) -> Unit,
    onSelect: (String) -> Unit,
    onDismissSheet: () -> Unit,
    onSaveOffer: (DuplicateAvailability, Condition?, String, String) -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    onCreateAd: (exemplarId: String) -> Unit = {},
    onCreateBatchAd: (exemplarIds: List<String>) -> Unit = {},
    adSavedMessage: String? = null,
    onAdSavedMessageShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var batchDialogOpen by remember { mutableStateOf(false) }
    var batchSelection by remember { mutableStateOf(setOf<String>()) }
    val availableIds = state.groups.flatMap { group ->
        group.exemplars.filter { isAdAvailable(it) }.map { it.exemplar.id }
    }

    val messageText = state.message?.text()

    LaunchedEffect(state.message) {
        messageText?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }
    LaunchedEffect(adSavedMessage) {
        adSavedMessage?.let {
            snackbarHostState.showSnackbar(it)
            onAdSavedMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            SubscreenTopBar(
                title = stringResource(R.string.duplicates_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.duplicates_back),
            ) {
                if (availableIds.size >= 2) {
                    TextButton(onClick = {
                        batchSelection = emptySet()
                        batchDialogOpen = true
                    }) {
                        Text(stringResource(R.string.ads_duplicates_batch))
                    }
                }
                HelpTopBarAction()
            }

            when {
                state.loading -> Text(
                    text = stringResource(R.string.duplicates_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                state.groups.isEmpty() -> Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.duplicates_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.duplicates_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> AdaptiveGrid(
                    // Cada grupo traz os exemplares e duas ações por linha: 320 dp evita
                    // cartão apertado e ainda dá 2–3 colunas em 1.000 dp (T321).
                    minItemSize = 320.dp,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.groups, key = { it.variantId }) { group ->
                        DuplicateGroupCard(
                            group = group,
                            onSelect = onSelect,
                            onNegotiate = onOpenNegotiation,
                            onCreateAd = onCreateAd,
                        )
                    }
                }
            }
        }
    }

    if (batchDialogOpen) {
        AlertDialog(
            onDismissRequest = { batchDialogOpen = false },
            title = { Text(stringResource(R.string.ads_batch_select_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.groups.flatMap { it.exemplars }
                        .filter { isAdAvailable(it) }
                        .forEach { duplicate ->
                            val id = duplicate.exemplar.id
                            val checked = id in batchSelection
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        onValueChange = { value ->
                                            batchSelection = if (value) batchSelection + id else batchSelection - id
                                        },
                                        role = Role.Checkbox,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Text(
                                    // Sem código interno no formulário de anúncio (FR-046 / P-05).
                                    text = duplicate.modelName + " • " + stringResource(
                                        duplicate.exemplar.condition.labelRes(),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = batchSelection.size >= 2,
                    onClick = {
                        batchDialogOpen = false
                        onCreateBatchAd(batchSelection.toList())
                    },
                ) {
                    Text(stringResource(R.string.ads_batch_select_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { batchDialogOpen = false }) {
                    Text(stringResource(R.string.ad_cancel))
                }
            },
        )
    }

    state.selected?.let { selected ->
        ExemplarOfferSheet(
            subject = OfferSheetSubject(
                internalCode = selected.exemplar.internalCode,
                title = selected.modelName,
                condition = selected.exemplar.condition,
                offer = selected.offer,
            ),
            saving = state.saving,
            onDismiss = onDismissSheet,
            onSave = onSaveOffer,
        )
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    onSelect: (String) -> Unit,
    onNegotiate: (String) -> Unit,
    onCreateAd: (String) -> Unit,
) {
    val availableCount = group.exemplars.count(::isAdAvailable)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Miniatura à esquerda, identificação à direita — a mesma composição do
            // cartão do Catálogo, com o mesmo `ItemThumbnail` e o mesmo caminho de foto
            // principal. Sem foto, o marcador neutro mantém o cartão legível.
            Row(verticalAlignment = Alignment.CenterVertically) {
                ItemThumbnail(
                    photoPath = group.primaryPhotoPath,
                    contentDescription = groupPhotoDescription(group),
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = listOfNotNull(
                            group.manufacturerName,
                            group.modelName,
                            group.colorName,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.duplicates_count,
                            group.count,
                            group.count,
                        ) + " · " + pluralStringResource(
                            R.plurals.duplicates_available_count,
                            availableCount,
                            availableCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            group.exemplars.forEach { duplicate ->
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                DuplicateRow(
                    duplicate = duplicate,
                    onSelect = { onSelect(duplicate.exemplar.id) },
                    onNegotiate = { onNegotiate(duplicate.exemplar.id) },
                    onCreateAd = { onCreateAd(duplicate.exemplar.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DuplicateRow(
    duplicate: DuplicateExemplar,
    onSelect: () -> Unit,
    onNegotiate: () -> Unit,
    onCreateAd: () -> Unit,
) {
    val negotiating = duplicate.activeNegotiation != null
    val available = isAdAvailable(duplicate)
    val (badgeBg, badgeFg) = when {
        negotiating -> MaterialTheme.colorScheme.primaryContainer to
            MaterialTheme.colorScheme.onPrimaryContainer
        available -> MaterialTheme.colorScheme.secondaryContainer to
            MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to
            MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = duplicate.exemplar.internalCode,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(duplicate.exemplar.condition.labelRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = MaterialTheme.shapes.small,
            color = badgeBg,
            contentColor = badgeFg,
        ) {
            Text(
                text = offerLine(duplicate),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        // Ações compactas da spec 022 / commit 1b89404: mantêm os rótulos e regras das
        // specs 007 e 038, quebrando de linha em telas estreitas ou fonte ampliada.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
            verticalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
        ) {
            AppActionButton(
                label = stringResource(R.string.duplicates_offer_action),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onSelect,
                presentation = ActionPresentation.COMPACT,
            )
            AppActionButton(
                label = stringResource(R.string.duplicates_negotiate_action),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onNegotiate,
                enabled = !negotiating,
                presentation = ActionPresentation.COMPACT,
            )
            if (available) {
                AppActionButton(
                    label = stringResource(R.string.ads_duplicates_individual),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onCreateAd,
                    presentation = ActionPresentation.COMPACT,
                )
            }
        }
    }
}

/** Exemplar próprio, disponível para venda ou troca (spec 038, FR-001). */
private fun isAdAvailable(duplicate: DuplicateExemplar): Boolean {
    if (duplicate.exemplar.status != br.com.diecastcollector.domain.model.ExemplarStatus.OWNED) return false
    val availability = duplicate.offer?.availability ?: return false
    return availability == DuplicateAvailability.SALE ||
        availability == DuplicateAvailability.TRADE ||
        availability == DuplicateAvailability.BOTH
}

/**
 * Descrição da miniatura para o leitor de tela: modelo e cor, como no Catálogo.
 */
@Composable
private fun groupPhotoDescription(group: DuplicateGroup): String =
    stringResource(
        R.string.catalog_thumbnail_photo,
        listOfNotNull(group.modelName, group.colorName).joinToString(" · "),
    )

@Composable
private fun offerLine(duplicate: DuplicateExemplar): String {
    val availability = duplicate.offer?.availability
    val parts = buildList {
        if (availability == null || availability == DuplicateAvailability.UNAVAILABLE) {
            add(stringResource(R.string.duplicates_availability_unavailable))
        } else {
            add(stringResource(availability.labelRes()))
            duplicate.offer?.askingPrice?.let { add(formatMoneyPtBr(it.cents)) }
        }
        if (duplicate.activeNegotiation != null) {
            add(stringResource(R.string.duplicates_reserved))
        }
    }
    return parts.joinToString(" · ")
}
