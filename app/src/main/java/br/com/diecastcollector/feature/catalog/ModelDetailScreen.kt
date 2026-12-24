package br.com.diecastcollector.feature.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import br.com.diecastcollector.R
import br.com.diecastcollector.ui.components.HelpTopBarAction
import br.com.diecastcollector.domain.model.RealVehicle
import br.com.diecastcollector.domain.model.VariantSummary
import br.com.diecastcollector.ui.components.ActionEmphasis
import br.com.diecastcollector.ui.components.ActionPresentation
import br.com.diecastcollector.ui.components.AdaptiveGrid
import br.com.diecastcollector.ui.components.AppActionButton
import br.com.diecastcollector.ui.components.AppActionDefaults
import br.com.diecastcollector.ui.components.ItemThumbnail
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.isMediumOrWider

/** Marcas de teste da tela do modelo (T813). */
public object ModelDetailTags {
    public const val VARIANT_CARD: String = "model-detail-variant"
}

/**
 * Leitura do modelo: cabeçalho, dados de apoio, lista de variantes e ações do nível «modelo»
 * (FR-807–FR-821, D-10, D-11).
 *
 * A tela não decide nada: só emite callbacks e apresenta o estado. Nenhum formulário é
 * reimplementado aqui (FR-831) — editar abre a tela de edição, que já existe. Nos estados
 * de borda ela continua legível: modelo ausente, modelo arquivado em modo somente leitura,
 * variante sem variantes e campo opcional vazio.
 */
@Composable
public fun ModelDetailScreen(
    onBack: () -> Unit,
    onEditModel: (modelId: String) -> Unit,
    onEditVariant: (variantId: String) -> Unit,
    onAddExemplar: (variantId: String) -> Unit,
    onOpenExemplars: (variantId: String) -> Unit,
    onCreateVariant: (modelId: String) -> Unit,
    onOpenRarityFilter: () -> Unit,
    modifier: Modifier = Modifier,
    editedMessage: String? = null,
    onEditedMessageShown: () -> Unit = {},
    viewModel: ModelDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // A edição do modelo acontece em outra tela e volta por popBackStack; a confirmação
    // viaja pelo SavedStateHandle da entrada, como em Incompletos e na lista de exemplares
    // (D-09). Sem retorno com sucesso, nenhuma mensagem aparece.
    LaunchedEffect(editedMessage) {
        editedMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            onEditedMessageShown()
        }
    }

    ModelDetailContent(
        state = state,
        onBack = onBack,
        onEditModel = onEditModel,
        onEditVariant = onEditVariant,
        onAddExemplar = onAddExemplar,
        onOpenExemplars = onOpenExemplars,
        onCreateVariant = onCreateVariant,
        onOpenRarityFilter = onOpenRarityFilter,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

@Composable
internal fun ModelDetailContent(
    state: ModelDetailUiState,
    onBack: () -> Unit,
    onEditModel: (String) -> Unit,
    onEditVariant: (String) -> Unit,
    onAddExemplar: (String) -> Unit,
    onOpenExemplars: (String) -> Unit,
    onCreateVariant: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRarityFilter: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            state.loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.notFound -> NotFoundState(
                onBack = onBack,
                modifier = Modifier.fillMaxSize().padding(padding),
            )

            else -> {
                // Colunas pela classe de janela, nunca por `DisplayMetrics` (VII.3):
                // na compacta o mínimo de 320 dp garante uma coluna só; da média em
                // diante 240 dp permite duas colunas já em 600 dp, como FR-822 exige
                // (com 320 dp, 600–651 dp continuavam em coluna única).
                val minItemSize = if (LocalWindowSizeClass.current.isMediumOrWider) {
                    240.dp
                } else {
                    320.dp
                }
                AdaptiveGrid(
                    modifier = Modifier.padding(padding),
                    minItemSize = minItemSize,
                ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ModelHeader(
                        state = state,
                        onBack = onBack,
                        onEditModel = { onEditModel(state.modelId) },
                        onOpenRarityFilter = onOpenRarityFilter,
                    )
                }
                if (state.variants.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyVariants(
                            onCreateVariant = { onCreateVariant(state.modelId) },
                        )
                    }
                } else {
                    items(state.variants, key = { it.variantId }) { variant ->
                        VariantRow(
                            variant = variant,
                            archived = state.archived,
                            highlighted = variant.variantId == state.highlightVariantId,
                            onOpenExemplars = { onOpenExemplars(variant.variantId) },
                            onEditVariant = { onEditVariant(variant.variantId) },
                            onAddExemplar = { onAddExemplar(variant.variantId) },
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun ModelHeader(
    state: ModelDetailUiState,
    onBack: () -> Unit,
    onEditModel: () -> Unit,
    onOpenRarityFilter: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .padding(bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-12).dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.model_detail_back),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .offset(x = (-8).dp)
                    .padding(bottom = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.create_entry_model).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = state.modelName,
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            // O topo fica só com o título e a ajuda: «Editar modelo» desce para o corpo
            // como ação secundária, sem competir com o título (padrão de ação da tela).
            HelpTopBarAction()
        }

        // «Editar modelo» fica na linha das contagens, como ação secundária compacta:
        // sai da frente do título e não acrescenta altura ao cabeçalho. Modelo arquivado
        // é leitura pura: nenhuma ação de escrita aparece (D-11).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = pluralCounts(state.variantCount, state.exemplarCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (!state.archived) {
                AppActionButton(
                    label = stringResource(R.string.incomplete_edit_model),
                    emphasis = ActionEmphasis.SECONDARY,
                    onClick = onEditModel,
                    presentation = ActionPresentation.COMPACT,
                )
            }
        }

        // Spec 021, T053: resumo do recorte de raridades do modelo, com atalho para o
        // filtro do Catálogo. Sem variante classificada não há o que filtrar.
        if (state.variantCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pluralStringResource(
                        R.plurals.model_detail_rarity_summary,
                        state.variantCount,
                        state.classifiedVariantCount,
                        state.variantCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (state.classifiedVariantCount > 0) {
                    TextButton(onClick = onOpenRarityFilter) {
                        Text(stringResource(R.string.model_detail_rarity_filter))
                    }
                }
            }
        }

        if (state.archived) {
            Text(
                text = stringResource(R.string.model_detail_archived),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        DetailLine(
            label = stringResource(R.string.model_detail_manufacturer),
            value = state.manufacturerName,
        )
        DetailLine(
            label = stringResource(R.string.model_form_scale),
            value = state.scale,
        )
        DetailLine(
            label = stringResource(R.string.model_form_real_vehicle),
            value = state.realVehicle?.label(),
        )

        if (state.hasDetails) {
            DetailLine(stringResource(R.string.model_form_body), state.bodyType)
            DetailLine(stringResource(R.string.model_form_material), state.material)
            DetailLine(stringResource(R.string.model_form_country), state.countryOfManufacture)
            DetailLine(stringResource(R.string.model_form_notes), state.notes)
        }
    }
}

/**
 * Linha «rótulo: valor». O valor ausente é dito em texto, nunca deixado em branco: um campo
 * vazio na tela não distingue «não informado» de falha de carregamento (FR-808).
 */
@Composable
private fun DetailLine(label: String, value: String?) {
    Text(
        text = "$label: ${value ?: stringResource(R.string.model_detail_not_informed)}",
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariantRow(
    variant: VariantSummary,
    archived: Boolean,
    highlighted: Boolean,
    onOpenExemplars: () -> Unit,
    onEditVariant: () -> Unit,
    onAddExemplar: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(ModelDetailTags.VARIANT_CARD),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // O corpo abre as unidades; os botões ficam fora desta área para não
            // dispararem a navegação errada (FR-813–FR-815).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenExemplars)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemThumbnail(
                    photoPath = variant.primaryPhotoPath,
                    contentDescription = photoDescription(variant),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = variant.colorName ?: stringResource(R.string.model_detail_not_informed),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = variantDetails(variant),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (highlighted) {
                        // Destaque informativo, não ação: cor neutra de texto secundário.
                        // O vermelho do tema é reservado para ação principal e destrutiva.
                        Text(
                            text = stringResource(R.string.model_detail_highlight),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (!archived) {
                // Ações do cartão alinhadas à esquerda, junto do conteúdo. «Editar
                // variante» segue link (FR-4003) e «+ Exemplar» vira cápsula compacta,
                // porque cria dado e é a ação principal da linha (FR-4042).
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        AppActionDefaults.Spacing,
                        Alignment.Start,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppActionDefaults.Spacing),
                ) {
                    TextButton(onClick = onEditVariant) {
                        Text(stringResource(R.string.model_detail_edit_variant))
                    }
                    AppActionButton(
                        label = stringResource(R.string.exemplars_add),
                        emphasis = ActionEmphasis.CONTEXTUAL,
                        onClick = onAddExemplar,
                        presentation = ActionPresentation.COMPACT,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVariants(onCreateVariant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp)
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.model_detail_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.model_detail_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        AppActionButton(
            label = stringResource(R.string.model_detail_create_variant),
            emphasis = ActionEmphasis.PRIMARY,
            onClick = onCreateVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun NotFoundState(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.model_detail_not_found),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.model_detail_not_found_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            AppActionButton(
                label = stringResource(R.string.model_detail_back),
                emphasis = ActionEmphasis.SECONDARY,
                onClick = onBack,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun pluralCounts(variantCount: Int, exemplarCount: Int): String {
    val variants = pluralStringResource(
        R.plurals.model_detail_variant_count,
        variantCount,
        variantCount,
    )
    val exemplars = pluralStringResource(
        R.plurals.model_detail_exemplar_count,
        exemplarCount,
        exemplarCount,
    )
    return "$variants · $exemplars"
}

/** Segunda linha da variante: ano e unidades, montados na apresentação (Art. IV). */
@Composable
private fun variantDetails(variant: VariantSummary): String {
    val exemplars = if (variant.exemplarCount == 0) {
        stringResource(R.string.catalog_exemplar_none)
    } else {
        pluralStringResource(
            R.plurals.catalog_exemplar_count,
            variant.exemplarCount,
            variant.exemplarCount,
        )
    }
    return listOfNotNull(variant.releaseYear?.toString(), exemplars).joinToString(" · ")
}

/** Descrição da miniatura: modelo · cor · ano, para duas variantes não soarem iguais. */
@Composable
private fun photoDescription(variant: VariantSummary): String = stringResource(
    R.string.catalog_thumbnail_photo,
    listOfNotNull(
        variant.modelName,
        variant.colorName,
        variant.releaseYear?.toString(),
    ).joinToString(" · "),
)

/** Marca, modelo e ano do veículo real, quando houver (FR-808). */
private fun RealVehicle.label(): String = listOfNotNull(
    make,
    model,
    year?.toString(),
).joinToString(" ")
