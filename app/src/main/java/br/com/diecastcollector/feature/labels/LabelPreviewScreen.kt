package br.com.diecastcollector.feature.labels

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.domain.label.LabelPage

/**
 * Prévia paginada do lote (T028, FR-4027–FR-4032).
 *
 * Mostra a contagem de etiquetas e de páginas, avisa sobre texto cortado e sobre o papel
 * simulado, e exporta o mesmo PDF pelo seletor do sistema.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = { Text(stringResource(R.string.labels_preview_title)) },
                navigationIcon = {
                    IconButton(onClick = onAdjust) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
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
            Text(
                text = stringResource(R.string.labels_page, state.pageIndex + 1, pages.size.coerceAtLeast(1)),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("labels_page_label"),
                style = MaterialTheme.typography.bodyMedium,
            )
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (pagina != null) {
                            Modifier.testTag("labels_preview_page_${state.pageIndex + 1}")
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (pagina != null) {
                    LabelPreviewCanvas(page = pagina, modifier = Modifier.padding(16.dp))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = { onPageChange(state.pageIndex - 1) },
                    enabled = state.pageIndex > 0,
                    modifier = Modifier.testTag("labels_previous_page"),
                ) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(R.string.labels_previous_page))
                }
                IconButton(
                    onClick = { onPageChange(state.pageIndex + 1) },
                    enabled = state.pageIndex < pages.lastIndex,
                    modifier = Modifier.testTag("labels_next_page"),
                ) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(R.string.labels_next_page))
                }
                Button(
                    onClick = onAdjust,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("labels_adjust"),
                ) {
                    Text(stringResource(R.string.labels_adjust))
                }
                Button(
                    onClick = onExport,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("labels_export"),
                ) {
                    Text(stringResource(R.string.labels_export))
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
