package br.com.diecastcollector.feature.labels

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.label.LabelPage
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.SubscreenTopBar

/**
 * Prévia paginada do lote (T028, FR-4027–FR-4032).
 *
 * Mostra a contagem de etiquetas e de páginas, avisa sobre texto cortado e sobre o papel
 * simulado, e exporta o mesmo PDF pelo seletor do sistema.
 */
@Composable
public fun LabelPreviewContent(
    pages: List<LabelPage>,
    state: LabelsUiState,
    onExport: () -> Unit,
    onAdjust: () -> Unit,
    onPageChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagina = pages.getOrNull(state.pageIndex)
    val totalEtiquetas = pages.sumOf { it.labels.size }
    val cortes = pages.flatMap { it.labels }.any { it.truncations.isNotEmpty() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SubscreenTopBar(
                title = stringResource(R.string.labels_preview_title),
                onBack = onAdjust,
                backContentDescription = stringResource(R.string.labels_back),
                modifier = Modifier.statusBarsPadding(),
            )
        },
    ) { espaco ->
        Column(
            modifier = Modifier
                .padding(espaco)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("labels_preview_screen"),
        ) {
            Text(
                text = stringResource(
                    R.string.labels_preview_summary,
                    pluralStringResource(R.plurals.labels_units, totalEtiquetas, totalEtiquetas),
                    pluralStringResource(R.plurals.labels_pages_count, pages.size, pages.size),
                ),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("labels_preview_summary"),
                style = MaterialTheme.typography.titleMedium,
            )
            // Setas junto da contagem de páginas: no rodapé, os quatro controles passavam
            // da largura em 360 dp e «Exportar PDF» caía sozinho para outra linha.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.labels_page, state.pageIndex + 1, pages.size.coerceAtLeast(1)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("labels_page_label"),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (pages.size > 1) {
                    IconButton(
                        onClick = { onPageChange(state.pageIndex - 1) },
                        enabled = state.pageIndex > 0,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("labels_previous_page"),
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.labels_previous_page))
                    }
                    IconButton(
                        onClick = { onPageChange(state.pageIndex + 1) },
                        enabled = state.pageIndex < pages.lastIndex,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("labels_next_page"),
                    ) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.labels_next_page))
                    }
                }
            }
            Text(
                text = stringResource(R.string.labels_light_note),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("labels_light_note"),
                style = MaterialTheme.typography.bodySmall,
            )
            if (cortes) {
                Text(
                    text = stringResource(R.string.labels_truncation_warning),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("labels_truncation_warning"),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(
                        if (pagina != null) {
                            Modifier.testTag("labels_preview_page_${state.pageIndex + 1}")
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (pagina != null) {
                    // A folha cabe na largura e na altura restantes: com `fillMaxWidth` fixo a
                    // proporção A4 passava da altura do espaço e desenhava sobre as ações.
                    val proporcao = pagina.widthMm / pagina.heightMm
                    val largura = minOf(maxWidth - 32.dp, (maxHeight - 32.dp) * proporcao)
                        .coerceAtLeast(0.dp)
                    LabelPreviewCanvas(
                        page = pagina,
                        modifier = Modifier.width(largura),
                    )
                }
            }
            val stacked = LocalDensity.current.fontScale > 1.3f
            if (stacked) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppActionButton(
                        label = stringResource(R.string.labels_adjust),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = onAdjust,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("labels_adjust"),
                    )
                    AppActionButton(
                        label = stringResource(R.string.labels_export),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("labels_export"),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppActionButton(
                        label = stringResource(R.string.labels_adjust),
                        emphasis = ActionEmphasis.SECONDARY,
                        onClick = onAdjust,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("labels_adjust"),
                    )
                    AppActionButton(
                        label = stringResource(R.string.labels_export),
                        emphasis = ActionEmphasis.PRIMARY,
                        onClick = onExport,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("labels_export"),
                    )
                }
            }
        }
    }
}

/** Rota da prévia: exporta por SAF com o seletor de ficheiros do sistema (FR-4033, FR-4035). */
@Composable
public fun LabelPreviewRoute(
    onAdjust: () -> Unit,
    viewModel: LabelsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val pages by viewModel.pages.collectAsState()
    val contexto = LocalContext.current
    val seletor = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { resultado ->
        val uri = resultado.data?.data
        viewModel.export(uri?.let { LabelsViewModel.safTarget(contexto.contentResolver, it) })
    }

    LabelPreviewContent(
        pages = pages,
        state = state,
        onExport = {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/pdf"
                putExtra(Intent.EXTRA_TITLE, viewModel.suggestedFileName())
            }
            seletor.launch(intent)
        },
        onAdjust = onAdjust,
        onPageChange = viewModel::onPageChange,
    )
}
