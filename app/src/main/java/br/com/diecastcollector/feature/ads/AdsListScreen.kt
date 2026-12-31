package br.com.diecastcollector.feature.ads

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.diecastcollector.R
import br.com.diecastcollector.data.ads.AdsContentMapper
import br.com.diecastcollector.domain.model.AdClosureReason
import br.com.diecastcollector.domain.model.Advertisement
import br.com.diecastcollector.domain.model.AdvertisementKind
import br.com.diecastcollector.domain.model.AdvertisementStatus
import java.time.Instant
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.SubscreenTopBar
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Área «Meus anúncios» (spec 038, US5, ui-contract.md). */
@Composable
public fun AdsListScreen(
    onBack: () -> Unit,
    onOpenEditor: (adId: String) -> Unit,
    onCreateIndividual: () -> Unit,
    onCreateBatch: () -> Unit,
    modifier: Modifier = Modifier,
    adSavedMessage: String? = null,
    onAdSavedMessageShown: () -> Unit = {},
    onStartNegotiation: (exemplarId: String, adId: String, reason: String) -> Unit =
        { _, _, _ -> },
    onOpenReceipt: (negotiationId: String) -> Unit = {},
    viewModel: AdsListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = state.message?.text()
    var viewingId by rememberSaveable { mutableStateOf<String?>(null) }
    // P-017: salva só os ids; os diálogos são reconstruídos a partir do estado do ViewModel
    // e sobrevivem à recriação da Activity (rotação, mudança de fonte).
    var closeAdId by rememberSaveable { mutableStateOf<String?>(null) }
    var batchAdId by rememberSaveable { mutableStateOf<String?>(null) }
    var batchReasonName by rememberSaveable { mutableStateOf<String?>(null) }
    var historyAdId by rememberSaveable { mutableStateOf<String?>(null) }
    var closeAd by remember { mutableStateOf<Advertisement?>(null) }
    var batchAd by remember { mutableStateOf<Advertisement?>(null) }
    var batchReason by remember { mutableStateOf<AdClosureReason?>(null) }
    var historyAd by remember { mutableStateOf<Advertisement?>(null) }

    LaunchedEffect(closeAdId, state.ads) {
        closeAd = state.ads.firstOrNull { it.id == closeAdId }
    }
    LaunchedEffect(batchAdId, batchReasonName, state.ads) {
        batchAd = state.ads.firstOrNull { it.id == batchAdId }
        batchReason = batchReasonName?.let { name ->
            AdClosureReason.entries.firstOrNull { it.name == name }
        }
    }
    LaunchedEffect(historyAdId, state.ads) {
        historyAd = state.ads.firstOrNull { it.id == historyAdId }
    }
    // Ao abrir o diálogo e ao voltar da tela de comprovante, o histórico é recarregado
    // para refletir «Emitir comprovante» / «Ver comprovante» (FR-746a).
    LaunchedEffect(historyAdId) {
        historyAdId?.let(viewModel::onLoadClosures)
    }

    LaunchedEffect(state.message) {
        messageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onMessageShown()
        }
    }
    LaunchedEffect(adSavedMessage) {
        adSavedMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onAdSavedMessageShown()
        }
    }
    LaunchedEffect(state.shareEvent) {
        state.shareEvent?.let { event ->
            AdShareLauncher.share(context, event.file, event.displayName, event.mimeType)
            viewModel.onShareHandled()
        }
    }

    fun startCloseWithNegotiation(ad: Advertisement, reason: AdClosureReason) {
        closeAdId = null
        closeAd = null
        if (ad.kind == AdvertisementKind.BATCH) {
            batchAdId = ad.id
            batchReasonName = reason.name
            batchAd = ad
            batchReason = reason
            viewModel.onLoadCloseTargets(ad)
        } else {
            val exemplarId = ad.items.firstOrNull()?.exemplarId.orEmpty()
            if (exemplarId.isNotBlank()) onStartNegotiation(exemplarId, ad.id, reason.name)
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
                title = stringResource(R.string.ads_title),
                onBack = onBack,
                backContentDescription = stringResource(R.string.ads_back),
            )
            when {
                state.loading -> Text(
                    text = stringResource(R.string.ads_loading),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                state.ads.isEmpty() -> Column(
                    modifier = Modifier.padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    NewAdTypeSelector(
                        onCreateIndividual = onCreateIndividual,
                        onCreateBatch = onCreateBatch,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ads_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.ads_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NewAdTypeSelector(
                        modifier = Modifier.padding(top = 8.dp),
                        onCreateIndividual = onCreateIndividual,
                        onCreateBatch = onCreateBatch,
                    )
                    AdaptiveGrid(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(AdTags.LIST),
                        minItemSize = 320.dp,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.ads.size, key = { index -> state.ads[index].id }) { index ->
                            val ad = state.ads[index]
                            AdCard(
                                ad = ad,
                                title = state.titles[ad.id] ?: stringResource(R.string.ads_untitled),
                                previewBytes = state.previews[ad.id],
                                busy = state.busyId == ad.id,
                                onView = {
                                    viewingId = ad.id
                                    viewModel.onView(ad)
                                },
                                onShare = { viewModel.onShare(ad) },
                                onEdit = { onOpenEditor(ad.id) },
                                onStatus = { status -> viewModel.onRequestStatus(ad, status) },
                                onClose = { closeAdId = ad.id },
                                onHistory = {
                                    viewModel.onLoadClosures(ad)
                                    historyAdId = ad.id
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    state.ads.firstOrNull { it.id == viewingId }?.let { ad ->
        AdViewerDialog(
            bytes = state.previews[ad.id],
            onDismiss = { viewingId = null },
        )
    }

    closeAd?.let { ad ->
        AdCloseReasonDialog(
            onDismiss = { closeAdId = null },
            onSold = { startCloseWithNegotiation(ad, AdClosureReason.SOLD) },
            onTraded = { startCloseWithNegotiation(ad, AdClosureReason.TRADED) },
            onGaveUp = {
                viewModel.onCloseAd(ad, AdClosureReason.GAVE_UP)
                closeAdId = null
            },
            onOther = { description ->
                viewModel.onCloseAd(ad, AdClosureReason.OTHER, description)
                closeAdId = null
            },
            adTitle = state.titles[ad.id] ?: stringResource(R.string.ads_untitled),
            adPrice = priceLine(ad),
        )
    }

    batchAd?.let { ad ->
        val reason = batchReason
        if (reason != null && state.closeTargetsAdId == ad.id) {
            AdCloseBatchDialog(
                targets = state.closeTargets,
                onDismiss = {
                    batchAdId = null
                    batchReasonName = null
                    viewModel.onCloseTargetsConsumed()
                },
                onSelect = { target ->
                    if (ad.status == AdvertisementStatus.AVAILABLE ||
                        ad.status == AdvertisementStatus.RESERVED
                    ) {
                        onStartNegotiation(target.exemplarId, ad.id, reason.name)
                    }
                    batchAdId = null
                    batchReasonName = null
                    viewModel.onCloseTargetsConsumed()
                },
            )
        }
    }

    historyAd?.let { ad ->
        AdClosureHistoryDialog(
            closures = state.closures[ad.id].orEmpty(),
            onDismiss = { historyAdId = null },
            onOpenReceipt = onOpenReceipt,
        )
    }

}

/** Visualizador em tela cheia da arte; fecha pelo X, pelo botão Voltar ou pelo gesto de voltar. */
@Composable
private fun AdViewerDialog(
    bytes: ByteArray?,
    onDismiss: () -> Unit,
) {
    val description = stringResource(R.string.ad_preview_description)
    val bitmap = remember(bytes) {
        bytes?.let { data ->
            runCatching { BitmapFactory.decodeByteArray(data, 0, data.size) }.getOrNull()
        }
    }
    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag(AdTags.VIEWER),
            color = Color.Black,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = description,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(8.dp)
                        .size(48.dp)
                        .testTag(AdTags.VIEWER_CLOSE),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/** Seletor segmentado MD3 do tipo de anúncio a criar (individual ou lote). */
@Composable
private fun NewAdTypeSelector(
    onCreateIndividual: () -> Unit,
    onCreateBatch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        SegmentedButton(
            selected = selected == 0,
            onClick = {
                selected = 0
                onCreateIndividual()
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {},
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag(AdTags.NEW_INDIVIDUAL),
        ) {
            Text(stringResource(R.string.ads_new_individual))
        }
        SegmentedButton(
            selected = selected == 1,
            onClick = {
                selected = 1
                onCreateBatch()
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {},
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag(AdTags.NEW_BATCH),
        ) {
            Text(stringResource(R.string.ads_new_batch))
        }
    }
}

@Composable
private fun AdCard(
    ad: Advertisement,
    title: String,
    previewBytes: ByteArray?,
    busy: Boolean,
    onView: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onStatus: (AdvertisementStatus) -> Unit,
    onClose: () -> Unit,
    onHistory: () -> Unit,
) {
    val active = ad.status == AdvertisementStatus.AVAILABLE ||
        ad.status == AdvertisementStatus.RESERVED
    val ended = ad.status == AdvertisementStatus.CLOSED ||
        ad.status == AdvertisementStatus.WITHDRAWN
    val transitions = statusTransitions(ad.status)
    val menuStatuses = transitions
    val hasMenu = true
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = priceLine(ad),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = statusLabel(ad.status) + " • " +
                            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                                .withZone(ZoneId.systemDefault())
                                .format(ad.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag(AdTags.STATUS),
                    )
                    if (ended) {
                        Text(
                            text = closureLine(ad),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag(AdTags.CLOSURE_CARD_LINE),
                        )
                    }
                }
                if (hasMenu) {
                    CardOverflowMenu(
                        busy = busy,
                        active = active,
                        status = ad.status,
                        menuStatuses = menuStatuses,
                        onShare = onShare,
                        onStatus = onStatus,
                        onClose = onClose,
                        onHistory = onHistory,
                    )
                }
            }
            if (previewBytes != null) {
                // Miniatura compacta: a arte completa fica no visualizador em tela cheia (P-11).
                AdCardThumbnail(bytes = previewBytes)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (ended) {
                    FilledTonalButton(
                        onClick = { onStatus(AdvertisementStatus.AVAILABLE) },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.ads_status_reactivate))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onView,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.ads_action_view))
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    enabled = !busy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.ads_action_edit))
                }
            }
        }
    }
}

/** Miniatura do cartão com altura limitada, sem esconder as ações (P-11). */
@Composable
private fun AdCardThumbnail(bytes: ByteArray) {
    val description = stringResource(R.string.ad_preview_description)
    val bitmap = remember(bytes) {
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 180.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = Modifier.heightIn(max = 180.dp).fillMaxWidth(),
            )
        }
    }
}

/** Ações secundárias do cartão: Compartilhar e as transições de estado válidas. */
@Composable
private fun CardOverflowMenu(
    busy: Boolean,
    active: Boolean,
    status: AdvertisementStatus,
    menuStatuses: List<AdvertisementStatus>,
    onShare: () -> Unit,
    onStatus: (AdvertisementStatus) -> Unit,
    onClose: () -> Unit,
    onHistory: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            enabled = !busy,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.common_more_actions),
                modifier = Modifier.size(24.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (active) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ads_action_close)) },
                    enabled = !busy,
                    modifier = Modifier.testTag(AdTags.CLOSE),
                    onClick = {
                        expanded = false
                        onClose()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ads_action_share)) },
                    enabled = !busy,
                    onClick = {
                        expanded = false
                        onShare()
                    },
                )
            }
            menuStatuses.forEach { target ->
                DropdownMenuItem(
                    text = { Text(statusActionLabel(status, target)) },
                    enabled = !busy,
                    onClick = {
                        expanded = false
                        onStatus(target)
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ads_closure_history_action)) },
                enabled = !busy,
                modifier = Modifier.testTag(AdTags.CLOSURE_HISTORY),
                onClick = {
                    expanded = false
                    onHistory()
                },
            )
        }
    }
}

/** Transições diretas válidas: só reservar/marcar disponível; encerrar usa Encerrar anúncio. */
private fun statusTransitions(status: AdvertisementStatus): List<AdvertisementStatus> = when (status) {
    AdvertisementStatus.AVAILABLE -> listOf(AdvertisementStatus.RESERVED)
    AdvertisementStatus.RESERVED -> listOf(AdvertisementStatus.AVAILABLE)
    AdvertisementStatus.CLOSED, AdvertisementStatus.WITHDRAWN -> emptyList()
}

@Composable
private fun closureLine(ad: Advertisement): String {
    val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        .withZone(ZoneId.systemDefault())
    val label = when (ad.closureReason) {
        AdClosureReason.SOLD -> stringResource(R.string.ads_closure_reason_sold_label)
        AdClosureReason.TRADED -> stringResource(R.string.ads_closure_reason_traded_label)
        AdClosureReason.GAVE_UP -> stringResource(R.string.ads_closure_reason_gave_up_label)
        AdClosureReason.OTHER -> stringResource(R.string.ads_closure_reason_other_label)
        null -> stringResource(R.string.ads_closure_reason_unknown)
    }
    val date = ad.closedAt?.let { " em ${formatter.format(it as Instant)}" }.orEmpty()
    return label + date
}

@Composable
private fun statusActionLabel(
    current: AdvertisementStatus,
    target: AdvertisementStatus,
): String = stringResource(
    when (target) {
        AdvertisementStatus.AVAILABLE -> if (current == AdvertisementStatus.WITHDRAWN) {
            R.string.ads_status_reactivate
        } else {
            R.string.ads_status_set_available
        }
        AdvertisementStatus.RESERVED -> R.string.ads_status_set_reserved
        AdvertisementStatus.CLOSED -> R.string.ads_status_set_closed
        AdvertisementStatus.WITHDRAWN -> R.string.ads_status_set_withdrawn
    },
)

private fun priceLine(ad: Advertisement): String = when (ad.kind) {
    AdvertisementKind.INDIVIDUAL -> AdsContentMapper.priceText(ad.items.firstOrNull()?.unitPrice).orEmpty()
    AdvertisementKind.BATCH -> {
        if (ad.batchPrice != null) {
            AdsContentMapper.priceText(ad.batchPrice).orEmpty()
        } else {
            val lowest = ad.items.mapNotNull { it.unitPrice }.minByOrNull { it.cents }
            if (lowest != null) "a partir de ${AdsContentMapper.priceText(lowest)}" else ""
        }
    }
}.ifEmpty { "Disponível para troca" }

@Composable
private fun statusLabel(status: AdvertisementStatus): String = stringResource(
    when (status) {
        AdvertisementStatus.AVAILABLE -> R.string.ads_status_available
        AdvertisementStatus.RESERVED -> R.string.ads_status_reserved
        AdvertisementStatus.CLOSED -> R.string.ads_status_closed
        AdvertisementStatus.WITHDRAWN -> R.string.ads_status_withdrawn
    },
)
