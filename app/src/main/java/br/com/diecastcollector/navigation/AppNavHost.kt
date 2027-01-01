package br.com.diecastcollector.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.diecastcollector.R
import br.com.diecastcollector.feature.ads.AdEditorScreen
import br.com.diecastcollector.feature.ads.AdsListScreen
import br.com.diecastcollector.feature.catalog.AddExemplarScreen
import br.com.diecastcollector.feature.catalog.CatalogScreen
import br.com.diecastcollector.feature.catalog.CreateCatalogEntryScreen
import br.com.diecastcollector.feature.catalog.ExemplarDetailScreen
import br.com.diecastcollector.feature.catalog.FichaShareLauncher
import br.com.diecastcollector.feature.catalog.ExemplarEditScreen
import br.com.diecastcollector.feature.catalog.ExemplarListScreen
import br.com.diecastcollector.feature.catalog.IncompleteEntriesScreen
import br.com.diecastcollector.feature.catalog.ModelDetailScreen
import br.com.diecastcollector.feature.catalog.ModelFormScreen
import br.com.diecastcollector.feature.catalog.VariantEditScreen
import br.com.diecastcollector.feature.catalog.VariantFormScreen
import br.com.diecastcollector.feature.dashboard.DashboardScreen
import br.com.diecastcollector.feature.duplicates.DuplicatesScreen
import br.com.diecastcollector.feature.duplicates.NegotiationScreen
import br.com.diecastcollector.feature.finance.FinanceScreen
import br.com.diecastcollector.feature.help.HelpCenterScreen
import br.com.diecastcollector.feature.help.HelpContextViewModel
import br.com.diecastcollector.feature.help.HelpElementRef
import br.com.diecastcollector.feature.help.HelpResolver
import br.com.diecastcollector.feature.help.HelpTarget
import br.com.diecastcollector.feature.help.HelpTopicScreen
import br.com.diecastcollector.feature.labels.LabelPreviewRoute
import br.com.diecastcollector.feature.labels.LabelScanRoute
import br.com.diecastcollector.feature.labels.LabelSelectionRoute
import br.com.diecastcollector.feature.locations.LocationContentsScreen
import br.com.diecastcollector.feature.locations.LocationsScreen
import br.com.diecastcollector.feature.organization.CollectionDetailScreen
import br.com.diecastcollector.feature.organization.CollectionFormScreen
import br.com.diecastcollector.feature.organization.CollectionsScreen
import br.com.diecastcollector.feature.organization.SeriesScreen
import br.com.diecastcollector.feature.recognition.BarcodeScanScreen
import br.com.diecastcollector.feature.settings.AboutScreen
import br.com.diecastcollector.feature.showcase.ShowcaseScreen
import br.com.diecastcollector.feature.settings.DataControlRoute
import br.com.diecastcollector.feature.settings.DiagnosticsRoute
import br.com.diecastcollector.feature.settings.RarityTypesRoute
import br.com.diecastcollector.feature.settings.PrivacyPolicyScreen
import br.com.diecastcollector.feature.settings.SettingsRoute
import br.com.diecastcollector.feature.receipts.ReceiptPreferencesScreen
import br.com.diecastcollector.feature.receipts.ReceiptPreviewScreen
import br.com.diecastcollector.feature.reports.CompositionScreen
import br.com.diecastcollector.feature.reports.DuplicatesScreen
import br.com.diecastcollector.feature.reports.PriceRankingScreen
import br.com.diecastcollector.feature.reports.ReportKind
import br.com.diecastcollector.feature.reports.SpendingScreen
import br.com.diecastcollector.feature.reports.CompletionScreen
import br.com.diecastcollector.feature.reports.ReportsScreen
import br.com.diecastcollector.feature.reports.ValuationScreen
import br.com.diecastcollector.feature.transfer.BackupScreen
import br.com.diecastcollector.feature.transfer.ImportScreen
import br.com.diecastcollector.feature.wishlist.WishlistFormScreen
import br.com.diecastcollector.feature.wishlist.WishlistScreen
import br.com.diecastcollector.ui.components.LocalWindowSizeClass
import br.com.diecastcollector.ui.components.isMediumOrWider
import br.com.diecastcollector.ui.components.selectionNavigationBarItemColors
import br.com.diecastcollector.ui.components.selectionNavigationRailItemColors

/**
 * Rotas do aplicativo.
 *
 * Os identificadores ficam em um único lugar para que argumentos e nomes de tela não
 * divirjam entre telas. A convenção de `SavedStateHandle` associada a cada rota está em
 * [RouteArgs]: quem navega usa `navigate(destination.route(argumentos))` e quem recebe lê
 * pelo nome declarado aqui, nunca por string solta.
 */
/** Argumentos das rotas de etiquetas (spec 023, T029). */
private const val PRESET_ARG: String = "preset"
private const val PREVIEW_ARG: String = "preview"
private const val AUTO_PREVIEW_ARG: String = "autoPreview"

public sealed class Destination(public val route: String) {

    /** Painel do estado da coleção (US3): a primeira tela do app. */
    public data object Dashboard : Destination("dashboard")

    /** Acervo: a lista de miniaturas e o cadastro rápido (US1). */
    public data object Catalog : Destination("catalog")

    /** Busca e filtros do acervo (US4): tela própria, aberta do cabeçalho do catálogo. */

    /**
     * Primeiro passo da miniatura: fabricante, modelo e escala.
     *
     * O `code` opcional é o código de barras lido no reconhecimento: ele atravessa o
     * cadastro até o formulário da variante, onde vira o código do fabricante (FR-112).
     */
    public data object CreateEntry :
        Destination("catalog/create?${RouteArgs.CODE}={${RouteArgs.CODE}}") {
        public fun routeFor(code: String? = null): String =
            if (code.isNullOrBlank()) {
                "catalog/create"
            } else {
                "catalog/create?${RouteArgs.CODE}=${Uri.encode(code)}"
            }
    }

    /**
     * Cadastro completo a partir de um modelo já resolvido: variante, primeiro exemplar
     * e fotos. As fotos pertencem ao exemplar, por isso ele nasce nesta mesma tela.
     */
    public data object VariantForm :
        Destination("catalog/variant/{${RouteArgs.MODEL_ID}}?${RouteArgs.CODE}={${RouteArgs.CODE}}") {
        public fun routeFor(modelId: String, code: String? = null): String =
            if (code.isNullOrBlank()) {
                "catalog/variant/$modelId"
            } else {
                "catalog/variant/$modelId?${RouteArgs.CODE}=${Uri.encode(code)}"
            }
    }

    /** Modelos que pararam no primeiro passo e ainda não têm variante (FR-029). */
    public data object Incomplete : Destination("catalog/incomplete")

    /** Edição do modelo e do veículo real que ele representa (T043). */
    public data object ModelForm : Destination("catalog/model/{${RouteArgs.MODEL_ID}}") {
        public fun routeFor(modelId: String): String = "catalog/model/$modelId"
    }

    /**
     * Leitura do modelo (Spec 010, FR-805): cabeçalho, variantes e ações do nível «modelo».
     *
     * `variantId` é opcional e destaca a variante de origem do toque no acervo (D-01).
     * Ele vive na rota — nada é guardado em memória entre telas (FR-812, FR-827).
     */
    public data object ModelDetail : Destination(
        "catalog/model/{${RouteArgs.MODEL_ID}}/detail?${RouteArgs.VARIANT_ID}={${RouteArgs.VARIANT_ID}}",
    ) {
        public fun routeFor(modelId: String, highlightVariantId: String? = null): String =
            if (highlightVariantId.isNullOrBlank()) {
                "catalog/model/$modelId/detail"
            } else {
                "catalog/model/$modelId/detail?${RouteArgs.VARIANT_ID}=${Uri.encode(highlightVariantId)}"
            }
    }

    /**
     * Cadastro rápido de exemplar (US1). O `variantId` chega por argumento e é lido do
     * `SavedStateHandle` no ViewModel — a tela nunca pede a variante de novo.
     */
    public data object AddExemplar : Destination("exemplar/add/{${RouteArgs.VARIANT_ID}}") {
        public fun routeFor(variantId: String): String = "exemplar/add/$variantId"
    }

    /** Unidades físicas de uma variante: entrada da edição e da movimentação (FR-028). */
    public data object ExemplarList :
        Destination("catalog/variant/{${RouteArgs.VARIANT_ID}}/exemplars") {
        public fun routeFor(variantId: String): String = "catalog/variant/$variantId/exemplars"
    }

    /** Ficha do exemplar (spec 024): somente leitura, com ações explícitas. */
    public data object ExemplarDetail : Destination("exemplar/{${RouteArgs.EXEMPLAR_ID}}") {
        public fun routeFor(exemplarId: String): String = "exemplar/$exemplarId"
    }

    /** Edição do exemplar (spec 024): condição, embalagem, observações e fotos. */
    public data object ExemplarEdit : Destination("exemplar/{${RouteArgs.EXEMPLAR_ID}}/edit") {
        public fun routeFor(exemplarId: String): String = "exemplar/$exemplarId/edit"
    }
    /** Coleções com progresso (US5): abertas do cabeçalho do catálogo. */
    public data object Collections : Destination("catalog/collections")

    /** Detalhe da coleção: percentual, faltantes e itens. */
    public data object CollectionDetail :
        Destination("collections/{${RouteArgs.COLLECTION_ID}}") {
        public fun routeFor(collectionId: String): String = "collections/$collectionId"
    }

    /** Formulário de coleção; sem argumento cria, com argumento edita. */
    public data object CollectionForm :
        Destination("collections/form?${RouteArgs.COLLECTION_ID}={${RouteArgs.COLLECTION_ID}}") {
        public fun routeFor(collectionId: String? = null): String =
            if (collectionId == null) {
                "collections/form"
            } else {
                "collections/form?${RouteArgs.COLLECTION_ID}=$collectionId"
            }
    }

    /**
     * Vitrine em tela cheia (spec 036). `collectionId` opcional: ausente = acervo
     * inteiro (aberto pelo Catálogo); presente = exemplares daquela coleção.
     */
    public data object Showcase :
        Destination("showcase?${RouteArgs.COLLECTION_ID}={${RouteArgs.COLLECTION_ID}}") {

        public fun routeFor(collectionId: String? = null): String =
            if (collectionId.isNullOrBlank()) {
                "showcase"
            } else {
                "showcase?${RouteArgs.COLLECTION_ID}=${Uri.encode(collectionId)}"
            }
    }

    /** Séries do fabricante, com criação, renomeação e arquivamento (FR-048–FR-049). */
    public data object Series : Destination("catalog/series")

    /** Leitura de código de barras com correspondência e aceite (US11). */
    public data object BarcodeScan : Destination("catalog/barcode")

    /** Duplicados por variante, com disponibilidade e negociação (US7). */
    public data object Duplicates : Destination("duplicates")

    /** Meus anúncios (spec 038, US5). */
    public data object Ads : Destination("ads")

    /** Editor de anúncio individual ou em lote (spec 038, US1–US4). */
    public data object AdEditor : Destination(
        "ads/edit?${RouteArgs.AD_ID}={${RouteArgs.AD_ID}}" +
            "&${RouteArgs.EXEMPLAR_ID}={${RouteArgs.EXEMPLAR_ID}}" +
            "&${RouteArgs.KIND}={${RouteArgs.KIND}}" +
            "&${RouteArgs.EXEMPLAR_IDS}={${RouteArgs.EXEMPLAR_IDS}}",
    ) {
        public fun routeFor(
            adId: String? = null,
            exemplarId: String? = null,
            kind: String? = null,
            exemplarIds: List<String> = emptyList(),
        ): String {
            val query = buildList {
                adId?.let { add("${RouteArgs.AD_ID}=$it") }
                exemplarId?.let { add("${RouteArgs.EXEMPLAR_ID}=$it") }
                kind?.let { add("${RouteArgs.KIND}=$it") }
                if (exemplarIds.isNotEmpty()) {
                    add("${RouteArgs.EXEMPLAR_IDS}=${exemplarIds.joinToString(",")}")
                }
            }
            return if (query.isEmpty()) "ads/edit" else "ads/edit?" + query.joinToString("&")
        }
    }

    /** Negociação e histórico de um exemplar duplicado (US7); modo encerramento (SPEC 039). */
    public data object Negotiation : Destination(
        "duplicates/{${RouteArgs.EXEMPLAR_ID}}/negotiation" +
            "?${RouteArgs.AD_ID}={${RouteArgs.AD_ID}}" +
            "&${RouteArgs.CLOSE_REASON}={${RouteArgs.CLOSE_REASON}}" +
            "&${RouteArgs.CLOSE_SOURCE}={${RouteArgs.CLOSE_SOURCE}}",
    ) {
        public fun routeFor(
            exemplarId: String,
            adId: String? = null,
            closeReason: String? = null,
            closeSource: String? = null,
        ): String {
            val query = buildList {
                adId?.takeIf { it.isNotBlank() }?.let { add("${RouteArgs.AD_ID}=$it") }
                closeReason?.takeIf { it.isNotBlank() }?.let {
                    add("${RouteArgs.CLOSE_REASON}=$it")
                }
                closeSource?.takeIf { it.isNotBlank() }?.let {
                    add("${RouteArgs.CLOSE_SOURCE}=$it")
                }
            }
            val base = "duplicates/$exemplarId/negotiation"
            return if (query.isEmpty()) base else "$base?${query.joinToString("&")}"
        }
    }

    /** Pré-visualização/emissão do comprovante de uma negociação (SPEC 040). */
    public data object Receipts : Destination("receipts/{${RouteArgs.NEGOTIATION_ID}}") {
        public fun routeFor(negotiationId: String): String = "receipts/$negotiationId"
    }

    /** Lista de desejos (US6). */
    public data object Wishlist : Destination("wishlist")

    /** Formulário de desejo; sem argumento cria um novo, com argumento edita o existente. */
    public data object WishlistForm : Destination("wishlist/form?${RouteArgs.WISHLIST_ITEM_ID}={${RouteArgs.WISHLIST_ITEM_ID}}") {
        public fun routeFor(itemId: String? = null): String =
            if (itemId == null) "wishlist/form" else "wishlist/form?${RouteArgs.WISHLIST_ITEM_ID}=$itemId"
    }

    public data object Finance : Destination("finance")

    /**
     * Edição de variante incompleta: cor principal e ano (FR-029).
     *
     * O sufixo `/edit` não é decorativo: `VariantForm` já ocupa
     * `catalog/variant/{modelId}` e as duas rotas seriam idênticas para o NavHost, que
     * resolveria a edição para a tela de criação.
     */
    public data object VariantEdit : Destination("catalog/variant/{${RouteArgs.VARIANT_ID}}/edit") {
        public fun routeFor(variantId: String): String = "catalog/variant/$variantId/edit"
    }

    /** Árvore de localizações físicas (US9). */
    public data object Locations : Destination("locations")

    /** Inventário da localização e das sublocalizações (FR-094–FR-095). */
    public data object LocationContents : Destination("locations/{${RouteArgs.LOCATION_ID}}?${RouteArgs.MOVER}={${RouteArgs.MOVER}}") {
        public fun routeFor(locationId: String, mover: Boolean = false): String =
            "locations/$locationId" + if (mover) "?${RouteArgs.MOVER}=true" else ""
    }

    /**
     * Seleção de itens para o lote de etiquetas (spec 023, T027).
     *
     * `preset` é o contexto de abertura (`EX:<id>` ou `LC:<id>`) vindo dos pontos de entrada
     * do incremento 7. Sem deep link (P-06).
     */
    public data object Labels : Destination("labels?preset={preset}&autoPreview={autoPreview}") {
        /**
         * `autoPreview` abre a prévia direto quando a seleção do contexto fica pronta
         * (entrada pelo detalhe do exemplar, US6-1). «Ajustar» na prévia volta à seleção.
         */
        public fun routeFor(preset: String? = null, autoPreview: Boolean = false): String {
            val query = buildList {
                if (!preset.isNullOrBlank()) add("preset=${Uri.encode(preset)}")
                if (autoPreview) add("autoPreview=true")
            }
            return "labels" + if (query.isEmpty()) "" else "?${query.joinToString("&")}"
        }
    }

    /** Leitura de etiqueta por QR ou por código digitado (spec 023, T038). */
    public data object LabelScan : Destination("labelScan")

    /** Prévia paginada do lote de etiquetas (spec 023, T028). */
    public data object LabelPreview : Destination("labelPreview?preview={preview}") {
        /** Rota sem o argumento: o padrão `preview = true` marca a tela como prévia. */
        public fun routeFor(): String = "labelPreview"
    }

    /** Ajustes: hub das opções do app (T132, T133). */
    public data object Settings : Destination("settings")

    /** Backup manual: pacote com banco, fotos e manifesto (T119/T120). */
    public data object Backup : Destination("settings/backup")

    /** Relatórios em PDF gerados no aparelho (T118, FR-126–FR-128). */
    public data object Reports : Destination("settings/reports")

    /** RF01: coleção por fabricante, série e escala (spec 025). */
    public data object ReportComposition : Destination("settings/reports/composition")

    /** RF02: miniaturas mais caras (spec 025). */
    public data object ReportPriciest : Destination("settings/reports/priciest")

    /** RF03: gastos por período (spec 025). */
    public data object ReportSpending : Destination("settings/reports/spending")

    /** RF04: duplicatas disponíveis (spec 025). */
    public data object ReportDuplicates : Destination("settings/reports/duplicates")

    /** RF05: modelos mais valorizados (spec 025). */
    public data object ReportValuations : Destination("settings/reports/valuations")

    /** RF06: coleção completa versus incompleta (spec 025). */
    public data object ReportCompletion : Destination("settings/reports/completion")

    /** Importação de CSV com pré-visualização (T115, FR-134–FR-139). */
    public data object Import : Destination("settings/import")

    /** Exportação aberta e exclusão total dos dados do aparelho (T146). */
    public data object DataControl : Destination("settings/data")
    public data object Diagnostics : Destination("settings/diagnostics")

    /** Catálogo local de tipos de raridade (spec 021, FR-3062). */
    public data object RarityTypes : Destination("settings/rarity-types")
    public data object SettingsAbout : Destination("settings/about")
    public data object SettingsPrivacy : Destination("settings/privacy")
    public data object SettingsReceipts : Destination("settings/receipts")

    /** Central de ajuda (spec 012, T1019): índice, leitura e ajuda contextual. */
    public data object Help : Destination(
        "help?${RouteArgs.FOCUS}={${RouteArgs.FOCUS}}&${RouteArgs.FROM}={${RouteArgs.FROM}}",
    ) {
        public fun routeFor(from: String? = null, focusSearch: Boolean = false): String {
            val query = buildList {
                if (focusSearch) add("${RouteArgs.FOCUS}=${RouteArgs.FOCUS_SEARCH}")
                from?.takeIf { it.isNotBlank() }?.let { add("${RouteArgs.FROM}=${Uri.encode(it)}") }
            }
            return "help" + if (query.isEmpty()) "" else "?${query.joinToString("&")}"
        }
    }

    /**
     * Capítulo aberto pela ajuda contextual, pelo índice, pela leitura sequencial ou pela
     * busca. `blockId` marca o trecho encontrado (FR-1024) e `from` guarda a tela de origem
     * para a volta preservar o estado (FR-1002, SC-1009).
     */
    public data object HelpTopic : Destination(
        "help/topic/{${RouteArgs.TOPIC_ID}}?${RouteArgs.BLOCK_ID}={${RouteArgs.BLOCK_ID}}" +
            "&${RouteArgs.SECTION_ID}={${RouteArgs.SECTION_ID}}" +
            "&${RouteArgs.ENTRY}={${RouteArgs.ENTRY}}&${RouteArgs.FROM}={${RouteArgs.FROM}}",
    ) {
        public fun routeFor(
            topicId: String,
            blockId: String? = null,
            sectionId: String? = null,
            startAtBeginning: Boolean = false,
            from: String? = null,
        ): String {
            val query = buildList {
                blockId?.takeIf { it.isNotBlank() }?.let { add("${RouteArgs.BLOCK_ID}=${Uri.encode(it)}") }
                sectionId?.takeIf { it.isNotBlank() }?.let { add("${RouteArgs.SECTION_ID}=${Uri.encode(it)}") }
                if (startAtBeginning) add("${RouteArgs.ENTRY}=${RouteArgs.ENTRY_START}")
                from?.takeIf { it.isNotBlank() }?.let { add("${RouteArgs.FROM}=${Uri.encode(it)}") }
            }
            return "help/topic/$topicId" + if (query.isEmpty()) "" else "?${query.joinToString("&")}"
        }
    }
}

/** Nomes dos argumentos de navegação, iguais às chaves lidas do `SavedStateHandle`. */
public object RouteArgs {
    public const val EXEMPLAR_ID: String = "exemplarId"
    public const val NEGOTIATION_ID: String = "negotiationId"
    public const val RECEIPT_RETURNED: String = "receiptReturned"
    public const val AD_ID: String = "adId"
    public const val CLOSE_REASON: String = "closeReason"
    public const val CLOSE_SOURCE: String = "closeSource"
    public const val KIND: String = "kind"
    public const val EXEMPLAR_IDS: String = "exemplarIds"
    public const val VARIANT_ID: String = "variantId"
    public const val MODEL_ID: String = "modelId"
    public const val PHOTO_ID: String = "photoId"
    public const val WISHLIST_ITEM_ID: String = "itemId"
    public const val COLLECTION_ID: String = "collectionId"
    public const val LOCATION_ID: String = "locationId"

    /** Abre o conteúdo da localização já no modo de movimentação em lote (spec 041, D-041-02). */
    public const val MOVER: String = "mover"

    /** Código de barras lido que acompanha o cadastro (FR-112). */
    public const val CODE: String = "code"

    /** Confirmação que a tela de edição devolve para a lista de incompletos. */
    public const val INCOMPLETE_MESSAGE: String = "incompleteMessage"

    /** Confirmação de salvamento que o editor de anúncio devolve à tela de origem. */
    public const val AD_SAVED_MESSAGE: String = "adSavedMessage"

    /** Pedido de abrir a folha de filtro de raridade ao voltar para o Catálogo (T053). */
    public const val OPEN_RARITY_FILTER: String = "openRarityFilter"

    /** Central de ajuda (spec 012): capítulo aberto, bloco de origem e rota de retorno. */
    public const val TOPIC_ID: String = "topicId"
    public const val BLOCK_ID: String = "blockId"
    public const val SECTION_ID: String = "sectionId"
    public const val FROM: String = "from"

    /** Abre a central com o campo de pesquisa focado (FR-1006). */
    public const val FOCUS: String = "focus"
    public const val FOCUS_SEARCH: String = "search"

    /** Estado inicial do capítulo; `start` abre o capítulo-mãe no início (D-08). */
    public const val ENTRY: String = "entry"
    public const val ENTRY_START: String = "start"
}

/** Marcas de teste das duas formas de navegação (T322). */
public object AppShellTags {
    public const val NAVIGATION_BAR: String = "shell-navigation-bar"
    public const val NAVIGATION_RAIL: String = "shell-navigation-rail"
}

/**
 * Rótulo de aba.
 *
 * A fonte acompanha o sistema até o tamanho que cabe na barra (1×) e para aí: com fonte a
 * 200%, cinco nomes a 24 sp precisariam de ~120 dp cada nos ~78 dp de uma aba em 360–420 dp,
 * e qualquer quebra em duas linhas partia a palavra ("Paine/l", "Finan/ceiro"). Sem escalar
 * além de 1×, o rótulo aparece inteiro em uma linha, e o nome da aba continua completo na
 * semântica pelo `contentDescription` do ícone. Fundir, esconder ou encolher o texto abaixo
 * do padrão seria pior que mantê-lo no tamanho de desenho.
 */
@Composable
private fun TabLabel(@StringRes label: Int) {
    val densidade = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = densidade.density,
            fontScale = densidade.fontScale.coerceAtMost(1f),
        ),
    ) {
        Text(
            text = stringResource(label),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Aba da barra inferior: rota, rótulo e ícone. Só rotas de primeiro nível entram aqui. */
private data class BottomTab(
    val destination: Destination,
    @StringRes val label: Int,
    val icon: ImageVector,
)

private val bottomTabs: List<BottomTab> = listOf(
    BottomTab(Destination.Dashboard, R.string.dashboard_tab, Icons.Filled.Home),
    BottomTab(Destination.Catalog, R.string.catalog_tab, Icons.Filled.ViewList),
    BottomTab(Destination.Wishlist, R.string.wishlist_tab, Icons.Filled.FavoriteBorder),
    BottomTab(Destination.Finance, R.string.finance_tab, Icons.Filled.AttachMoney),
    BottomTab(Destination.Settings, R.string.settings_tab, Icons.Filled.Settings),
)

@Composable
public fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: Destination = Destination.Dashboard,
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val windowSizeClass = LocalWindowSizeClass.current
    val context = LocalContext.current
    // Trilho a partir da classe média (600 dp); na compacta a barra inferior continua.
    val useRail = windowSizeClass.isMediumOrWider
    // Telas de detalhe não têm navegação principal, nas duas formas.
    val isTopLevel = bottomTabs.any { it.destination.route == currentRoute }

    val onTabSelected: (BottomTab, Boolean) -> Unit = { tab, selected ->
        if (!selected) {
            navController.navigate(tab.destination.route) {
                // Trocar de aba não empilha: volta ao início do grafo e preserva o
                // estado de cada aba.
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        // O padding do Scaffold externo é só o da barra: as telas de dentro já tratam as
        // barras do sistema, e somar as duas daria margem dobrada no topo.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!useRail && isTopLevel) {
                NavigationBar(modifier = Modifier.testTag(AppShellTags.NAVIGATION_BAR)) {
                    bottomTabs.forEach { tab ->
                        val selected = backStackEntry?.destination?.hierarchy
                            ?.any { it.route == tab.destination.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onTabSelected(tab, selected) },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.label)) },
                            label = { TabLabel(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopLevel) {
                NavigationRail(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .testTag(AppShellTags.NAVIGATION_RAIL),
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = backStackEntry?.destination?.hierarchy
                            ?.any { it.route == tab.destination.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onTabSelected(tab, selected) },
                            icon = {
                                Icon(tab.icon, contentDescription = stringResource(tab.label))
                            },
                            label = { TabLabel(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
            // Rota da tela atual para a ajuda contextual (T1019, R-09). Dentro da própria
            // central não há ajuda contextual: o leitor não documenta a si mesmo.
            val helpRoute = currentRoute?.takeUnless { it.startsWith("help") }
            // O manifest vive no shell: as telas não conhecem Hilt para pedir ajuda
            // (FR-1003, FR-1012) e o botão continua funcionando em preview/teste isolado.
            val shellHelp: HelpContextViewModel = hiltViewModel()
            val helpManifest by shellHelp.manifest.collectAsState()
            CompositionLocalProvider(
                LocalHelpContext provides helpRoute,
                LocalHelpTarget provides { route ->
                    helpManifest?.let { HelpResolver.resolve(route, it) }
                },
                LocalHelpElement provides { elementId -> shellHelp.element(elementId) },
                // FR-1003/FR-1016a: o botão das telas abre o capítulo resolvido pela rota.
                // `launchSingleTop` evita empilhar duas telas no toque duplo (T1033).
                LocalHelpNavigation provides { target: HelpTarget ->
                    navController.navigate(
                        Destination.HelpTopic.routeFor(
                            topicId = target.topicId,
                            startAtBeginning = target.openAtStart,
                            from = helpRoute,
                        ),
                    ) { launchSingleTop = true }
                },
            ) {
            NavHost(
                navController = navController,
                startDestination = startDestination.route,
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(150)) },
                popEnterTransition = { fadeIn(animationSpec = tween(150)) },
                popExitTransition = { fadeOut(animationSpec = tween(150)) },
                // O padding do shell entra uma vez só: a barra inferior já reservou o
                // espaço dela (e o inset do sistema). Consumir esse inset evita que o
                // Scaffold de cada tela reserve a barra de navegação do aparelho outra
                // vez, o que deixava um vão vazio acima da barra (a grade do catálogo
                // terminava no meio da tela e o FAB subia junto).
                modifier = Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                composable(Destination.Dashboard.route) {
                    DashboardScreen(
                        onBackup = { navController.navigate(Destination.Backup.route) },
                        onExemplarClick = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.Catalog.route) {
                    CatalogScreen(
                        // O cartão abre o modelo e leva a variante de origem para o
                        // destaque (spec 010, D-07); sem modelo projetado não se inventa
                        // destino e o toque não navega.
                        onVariantClick = { variant ->
                            variant.modelId?.let { modelId ->
                                navController.navigate(
                                    Destination.ModelDetail.routeFor(modelId, variant.variantId),
                                )
                            }
                        },
                        onOpenExemplars = { variantId ->
                            navController.navigate(Destination.ExemplarList.routeFor(variantId))
                        },
                        onCreateEntry = { navController.navigate(Destination.CreateEntry.routeFor()) },
                        onOpenIncomplete = { navController.navigate(Destination.Incomplete.route) },
                        onOpenCollections = { navController.navigate(Destination.Collections.route) },
                        onOpenDuplicates = { navController.navigate(Destination.Duplicates.route) },
                        onOpenBarcode = { navController.navigate(Destination.BarcodeScan.route) },
                        onOpenLabelScan = { navController.navigate(Destination.LabelScan.route) },
                        onOpenShowcase = { navController.navigate(Destination.Showcase.routeFor()) },
                        onOpenAds = { navController.navigate(Destination.Ads.route) },
                        // T046: etiquetar os resultados do filtro ativo (FR-4047).
                        onLabel = { preset -> navController.navigate(Destination.Labels.routeFor(preset)) },
                    )
                }
                composable(Destination.Ads.route) { entry ->
                    val messages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(
                            RouteArgs.AD_SAVED_MESSAGE,
                            null,
                        )
                    }
                    val adSavedMessage by messages.collectAsState()
                    AdsListScreen(
                        onBack = { navController.popBackStack() },
                        onOpenEditor = { adId ->
                            navController.navigate(Destination.AdEditor.routeFor(adId = adId))
                        },
                        onCreateIndividual = {
                            navController.navigate(Destination.AdEditor.routeFor(kind = "INDIVIDUAL"))
                        },
                        onCreateBatch = {
                            navController.navigate(Destination.AdEditor.routeFor(kind = "BATCH"))
                        },
                        adSavedMessage = adSavedMessage,
                        onAdSavedMessageShown = {
                            entry.savedStateHandle[RouteArgs.AD_SAVED_MESSAGE] = null
                        },
                        onStartNegotiation = { exemplarId, adId, reason ->
                            navController.navigate(
                                Destination.Negotiation.routeFor(
                                    exemplarId = exemplarId,
                                    adId = adId,
                                    closeReason = reason,
                                    closeSource = "ADS",
                                ),
                            )
                        },
                        onOpenReceipt = { negotiationId ->
                            navController.navigate(Destination.Receipts.routeFor(negotiationId))
                        },
                    )
                }
                composable(
                    route = Destination.AdEditor.route,
                    arguments = listOf(
                        navArgument(RouteArgs.AD_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        },
                        navArgument(RouteArgs.EXEMPLAR_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        },
                        navArgument(RouteArgs.KIND) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        },
                        navArgument(RouteArgs.EXEMPLAR_IDS) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = ""
                        },
                    ),
                ) {
                    val savedMessage = stringResource(R.string.ad_saved)
                    AdEditorScreen(
                        onBack = { navController.popBackStack() },
                        onOpenAds = { navController.navigate(Destination.Ads.route) },
                        onSaved = {
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                RouteArgs.AD_SAVED_MESSAGE,
                                savedMessage,
                            )
                            navController.popBackStack()
                        },
                    )
                }
                composable(Destination.BarcodeScan.route) {
                    BarcodeScanScreen(
                        onBack = { navController.popBackStack() },
                        onUseVariant = { variantId ->
                            navController.navigate(Destination.AddExemplar.routeFor(variantId))
                        },
                        onCreateManual = { code ->
                            navController.navigate(Destination.CreateEntry.routeFor(code))
                        },
                    )
                }
                composable(Destination.Duplicates.route) { entry ->
                    val messages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(
                            RouteArgs.AD_SAVED_MESSAGE,
                            null,
                        )
                    }
                    val adSavedMessage by messages.collectAsState()
                    DuplicatesScreen(
                        onBack = { navController.popBackStack() },
                        onOpenNegotiation = { exemplarId ->
                            navController.navigate(Destination.Negotiation.routeFor(exemplarId))
                        },
                        onCreateAd = { exemplarId ->
                            navController.navigate(Destination.AdEditor.routeFor(exemplarId = exemplarId))
                        },
                        onCreateBatchAd = { exemplarIds ->
                            navController.navigate(
                                Destination.AdEditor.routeFor(
                                    kind = "BATCH",
                                    exemplarIds = exemplarIds,
                                ),
                            )
                        },
                        adSavedMessage = adSavedMessage,
                        onAdSavedMessageShown = {
                            entry.savedStateHandle[RouteArgs.AD_SAVED_MESSAGE] = null
                        },
                    )
                }
                composable(
                    route = Destination.Negotiation.route,
                    arguments = listOf(
                        navArgument(RouteArgs.EXEMPLAR_ID) { type = NavType.StringType },
                        navArgument(RouteArgs.AD_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.CLOSE_REASON) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.CLOSE_SOURCE) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val closeSource = entry.arguments?.getString(RouteArgs.CLOSE_SOURCE)
                    val closeReason = entry.arguments?.getString(RouteArgs.CLOSE_REASON)
                    val soldMessage = stringResource(R.string.ads_close_saved_running)
                    val tradedMessage = stringResource(R.string.ads_close_saved_trade)
                    val receiptReturnedFlow = remember(entry) {
                        entry.savedStateHandle.getStateFlow<Boolean>(RouteArgs.RECEIPT_RETURNED, false)
                    }
                    val receiptReturned by receiptReturnedFlow.collectAsState()
                    NegotiationScreen(
                        onBack = { navController.popBackStack() },
                        onOpenReceipt = { negotiationId ->
                            navController.navigate(Destination.Receipts.routeFor(negotiationId))
                        },
                        receiptReturned = receiptReturned,
                        onReceiptReturnConsumed = {
                            entry.savedStateHandle[RouteArgs.RECEIPT_RETURNED] = false
                        },
                        onFinished = {
                            if (closeSource == "ADS") {
                                val message = if (closeReason == "TRADED") tradedMessage else soldMessage
                                navController.previousBackStackEntry?.savedStateHandle?.set(
                                    RouteArgs.AD_SAVED_MESSAGE,
                                    message,
                                )
                            }
                            navController.popBackStack()
                        },
                    )
                }
                composable(
                    route = Destination.Receipts.route,
                    arguments = listOf(
                        navArgument(RouteArgs.NEGOTIATION_ID) { type = NavType.StringType },
                    ),
                ) {
                    ReceiptPreviewScreen(
                        onBack = {
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                RouteArgs.RECEIPT_RETURNED,
                                true,
                            )
                            navController.popBackStack()
                        },
                    )
                }
                composable(Destination.Collections.route) {
                    CollectionsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCollection = { collectionId ->
                            navController.navigate(Destination.CollectionDetail.routeFor(collectionId))
                        },
                        onCreate = { navController.navigate(Destination.CollectionForm.routeFor()) },
                        onOpenSeries = { navController.navigate(Destination.Series.route) },
                    )
                }
                composable(
                    route = Destination.CollectionDetail.route,
                    arguments = listOf(
                        navArgument(RouteArgs.COLLECTION_ID) { type = NavType.StringType },
                    ),
                ) { entry ->
                    CollectionDetailScreen(
                        onBack = { navController.popBackStack() },
                        onEdit = { collectionId ->
                            navController.navigate(Destination.CollectionForm.routeFor(collectionId))
                        },
                        onShowcase = { collectionId ->
                            navController.navigate(Destination.Showcase.routeFor(collectionId))
                        },
                    )
                }
                composable(
                    route = Destination.Showcase.route,
                    arguments = listOf(
                        navArgument(RouteArgs.COLLECTION_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) {
                    ShowcaseScreen(onExit = { navController.popBackStack() })
                }
                composable(
                    route = Destination.CollectionForm.route,
                    arguments = listOf(
                        navArgument(RouteArgs.COLLECTION_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) {
                    CollectionFormScreen(onDone = { navController.popBackStack() })
                }
                composable(Destination.Series.route) {
                    SeriesScreen(onBack = { navController.popBackStack() })
                }
                // Cadastro da miniatura em dois passos: o modelo é resolvido primeiro e a
                // variante (com o primeiro exemplar e as fotos) vem em seguida.
                composable(Destination.Incomplete.route) { entry ->
                    // A confirmação vem da tela que editou: ela sai antes de a mensagem ser
                    // lida, então o resultado viaja pelo SavedStateHandle da própria lista.
                    val messages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(RouteArgs.INCOMPLETE_MESSAGE, null)
                    }
                    val message by messages.collectAsState()
                    IncompleteEntriesScreen(
                        onBack = { navController.popBackStack() },
                        onSelectModel = { modelId ->
                            navController.navigate(Destination.VariantForm.routeFor(modelId))
                        },
                        onEditModel = { modelId ->
                            navController.navigate(Destination.ModelForm.routeFor(modelId))
                        },
                        onEditVariant = { variantId ->
                            navController.navigate(Destination.VariantEdit.routeFor(variantId))
                        },
                        message = message,
                        onMessageShown = {
                            entry.savedStateHandle[RouteArgs.INCOMPLETE_MESSAGE] = null
                        },
                    )
                }
                composable(
                    route = Destination.VariantEdit.route,
                    arguments = listOf(navArgument(RouteArgs.VARIANT_ID) { type = NavType.StringType }),
                ) {
                    val variantUpdated = stringResource(R.string.incomplete_variant_updated)
                    VariantEditScreen(
                        variantId = it.arguments?.getString(RouteArgs.VARIANT_ID).orEmpty(),
                        onBack = { navController.popBackStack() },
                        onSaved = {
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                RouteArgs.INCOMPLETE_MESSAGE,
                                variantUpdated,
                            )
                            navController.popBackStack()
                        },
                    )
                }
                composable(
                    route = Destination.ModelForm.route,
                    arguments = listOf(
                        navArgument(RouteArgs.MODEL_ID) { type = NavType.StringType },
                    ),
                ) {
                    val modelUpdated = stringResource(R.string.incomplete_model_updated)
                    ModelFormScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = {
                            navController.previousBackStackEntry?.savedStateHandle?.set(
                                RouteArgs.INCOMPLETE_MESSAGE,
                                modelUpdated,
                            )
                            navController.popBackStack()
                        },
                    )
                }
                // Leitura do modelo (spec 010). A rota tem sufixo próprio porque
                // `catalog/model/{modelId}` já é o formulário: duas rotas com o mesmo
                // padrão fariam o NavHost resolver uma pela outra.
                composable(
                    route = Destination.ModelDetail.route,
                    arguments = listOf(
                        navArgument(RouteArgs.MODEL_ID) { type = NavType.StringType },
                        navArgument(RouteArgs.VARIANT_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    // A confirmação da edição volta pela entrada que abriu o formulário:
                    // a tela que salvou sai antes de a mensagem ser lida (D-09).
                    val editedMessages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(
                            RouteArgs.INCOMPLETE_MESSAGE,
                            null,
                        )
                    }
                    val editedMessage by editedMessages.collectAsState()
                    ModelDetailScreen(
                        onBack = { navController.popBackStack() },
                        editedMessage = editedMessage,
                        onEditedMessageShown = {
                            entry.savedStateHandle[RouteArgs.INCOMPLETE_MESSAGE] = null
                        },
                        onEditModel = { modelId ->
                            navController.navigate(Destination.ModelForm.routeFor(modelId))
                        },
                        onEditVariant = { variantId ->
                            navController.navigate(Destination.VariantEdit.routeFor(variantId))
                        },
                        onAddExemplar = { variantId ->
                            navController.navigate(Destination.AddExemplar.routeFor(variantId))
                        },
                        onOpenExemplars = { variantId ->
                            navController.navigate(Destination.ExemplarList.routeFor(variantId))
                        },
                        onCreateVariant = { modelId ->
                            navController.navigate(Destination.VariantForm.routeFor(modelId))
                        },
                        // T053: volta ao Catálogo e pede a abertura da folha de filtro. O
                        // pedido vai pelo SavedStateHandle da aba, que continua na pilha.
                        onOpenRarityFilter = {
                            val catalog = runCatching {
                                navController.getBackStackEntry(Destination.Catalog.route)
                            }.getOrNull()
                            if (catalog != null) {
                                catalog.savedStateHandle[RouteArgs.OPEN_RARITY_FILTER] = true
                                navController.popBackStack(
                                    Destination.Catalog.route,
                                    inclusive = false,
                                )
                            } else {
                                navController.navigate(Destination.Catalog.route)
                            }
                        },
                    )
                }
                composable(
                    route = Destination.CreateEntry.route,
                    arguments = listOf(
                        navArgument(RouteArgs.CODE) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val code = entry.arguments?.getString(RouteArgs.CODE)
                    CreateCatalogEntryScreen(
                        onBack = { navController.popBackStack() },
                        onModelCreated = { modelId ->
                            // Cadastrar a miniatura é uma intenção só: o modelo resolvido segue
                            // direto para a variante, que cria o exemplar e recebe as fotos — e
                            // leva adiante o código lido, se houver (FR-112).
                            navController.popBackStack()
                            navController.navigate(Destination.VariantForm.routeFor(modelId, code))
                        },
                    )
                }
                composable(
                    route = Destination.VariantForm.route,
                    arguments = listOf(
                        navArgument(RouteArgs.MODEL_ID) { type = NavType.StringType },
                        navArgument(RouteArgs.CODE) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    VariantFormScreen(
                        modelId = entry.arguments?.getString(RouteArgs.MODEL_ID).orEmpty(),
                        initialManufacturerCode = entry.arguments?.getString(RouteArgs.CODE),
                        onBack = { navController.popBackStack() },
                        // Volta para quem abriu: catálogo no cadastro novo, lista de incompletos
                        // quando a variante está sendo criada para completar um modelo órfão.
                        onVariantSaved = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Destination.AddExemplar.route,
                    arguments = listOf(navArgument(RouteArgs.VARIANT_ID) { type = NavType.StringType }),
                ) {
                    AddExemplarScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Destination.ExemplarList.route,
                    arguments = listOf(navArgument(RouteArgs.VARIANT_ID) { type = NavType.StringType }),
                ) { entry ->
                    // A confirmação da edição do modelo volta pelo SavedStateHandle desta
                    // entrada; a tela a mostra no snackbar e limpa o valor.
                    val messages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(RouteArgs.INCOMPLETE_MESSAGE, null)
                    }
                    val message by messages.collectAsState()
                    ExemplarListScreen(
                        onBack = { navController.popBackStack() },
                        onAddExemplar = { variantId ->
                            navController.navigate(Destination.AddExemplar.routeFor(variantId))
                        },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                        onOpenNegotiation = { exemplarId ->
                            navController.navigate(Destination.Negotiation.routeFor(exemplarId))
                        },
                        // T044: etiquetar os exemplares desta variante (FR-4047).
                        onLabel = { preset -> navController.navigate(Destination.Labels.routeFor(preset)) },
                        onEditModel = { modelId ->
                            navController.navigate(Destination.ModelForm.routeFor(modelId))
                        },
                        // Reaproveita a entrada criada em T812: sem destino novo e sem
                        // argumento novo (D-08).
                        onOpenModel = { modelId ->
                            navController.navigate(Destination.ModelDetail.routeFor(modelId))
                        },
                        editedMessage = message,
                        onEditedMessageShown = {
                            entry.savedStateHandle[RouteArgs.INCOMPLETE_MESSAGE] = null
                        },
                    )
                }
                composable(
                    route = Destination.ExemplarDetail.route,
                    arguments = listOf(navArgument(RouteArgs.EXEMPLAR_ID) { type = NavType.StringType }),
                ) { entry ->
                    val exemplarId = entry.arguments?.getString(RouteArgs.EXEMPLAR_ID).orEmpty()
                    val messages = remember(entry) {
                        entry.savedStateHandle.getStateFlow<String?>(
                            RouteArgs.AD_SAVED_MESSAGE,
                            null,
                        )
                    }
                    val adSavedMessage by messages.collectAsState()
                    ExemplarDetailScreen(
                        onDone = { navController.popBackStack() },
                        onEdit = {
                            navController.navigate(Destination.ExemplarEdit.routeFor(exemplarId))
                        },
                        onOpenNegotiation = { id ->
                            navController.navigate(Destination.Negotiation.routeFor(id))
                        },
                        // T044: «Etiqueta» no exemplar aberto (FR-4047); vai direto à prévia (US6-1).
                        onLabel = { preset ->
                            navController.navigate(
                                Destination.Labels.routeFor(preset, autoPreview = true),
                            )
                        },
                        onShare = { file -> FichaShareLauncher.share(context, file) },
                        onGenerateAd = {
                            navController.navigate(Destination.AdEditor.routeFor(exemplarId = exemplarId))
                        },
                        adSavedMessage = adSavedMessage,
                        onAdSavedMessageShown = {
                            entry.savedStateHandle[RouteArgs.AD_SAVED_MESSAGE] = null
                        },
                    )
                }
                composable(
                    route = Destination.ExemplarEdit.route,
                    arguments = listOf(navArgument(RouteArgs.EXEMPLAR_ID) { type = NavType.StringType }),
                ) {
                    ExemplarEditScreen(onClose = { navController.popBackStack() })
                }
                composable(Destination.Wishlist.route) {
                    WishlistScreen(
                        onAdd = { navController.navigate(Destination.WishlistForm.routeFor()) },
                        onEdit = { itemId ->
                            navController.navigate(Destination.WishlistForm.routeFor(itemId))
                        },
                    )
                }
                composable(
                    route = Destination.WishlistForm.route,
                    arguments = listOf(
                        navArgument(RouteArgs.WISHLIST_ITEM_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) {
                    WishlistFormScreen(
                        onSaved = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Destination.Finance.route) {
                    FinanceScreen(
                        onOpenSpendingReport = {
                            navController.navigate(Destination.ReportSpending.route)
                        },
                    )
                }
                composable(Destination.Locations.route) {
                    LocationsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenContents = { locationId ->
                            navController.navigate(Destination.LocationContents.routeFor(locationId))
                        },
                        // T045: «Etiquetar itens» na árvore (FR-4047).
                        onLabel = { preset -> navController.navigate(Destination.Labels.routeFor(preset)) },
                        // Spec 041: «Mover exemplares» abre o conteúdo já no modo de seleção.
                        onMoveExemplars = { locationId ->
                            navController.navigate(Destination.LocationContents.routeFor(locationId, mover = true))
                        },
                    )
                }
                composable(
                    route = Destination.LocationContents.route,
                    arguments = listOf(
                        navArgument(RouteArgs.LOCATION_ID) { type = NavType.StringType },
                        navArgument(RouteArgs.MOVER) {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
                ) {
                    LocationContentsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                        // T045: «Etiquetar esta localização» (FR-4047).
                        onLabel = { preset -> navController.navigate(Destination.Labels.routeFor(preset)) },
                    )
                }
                composable(
                    route = Destination.Labels.route,
                    arguments = listOf(
                        navArgument(PRESET_ARG) { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument(AUTO_PREVIEW_ARG) { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    LabelSelectionRoute(
                        onPreview = { navController.navigate(Destination.LabelPreview.routeFor()) },
                        onBack = { navController.popBackStack() },
                        autoPreview = entry.arguments?.getBoolean(AUTO_PREVIEW_ARG) ?: false,
                    )
                }
                composable(Destination.LabelScan.route) {
                    LabelScanRoute(
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                        onOpenLocation = { locationId ->
                            navController.navigate(Destination.LocationContents.routeFor(locationId))
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Destination.LabelPreview.route,
                    arguments = listOf(
                        navArgument(PREVIEW_ARG) { type = NavType.BoolType; defaultValue = true },
                    ),
                ) {
                    LabelPreviewRoute(onAdjust = { navController.popBackStack() })
                }
                composable(Destination.Settings.route) {
                    SettingsRoute(
                        onHelp = { navController.navigate(Destination.Help.routeFor(from = Destination.Settings.route)) },
                        onAbout = { navController.navigate(Destination.SettingsAbout.route) },
                        onPrivacy = { navController.navigate(Destination.SettingsPrivacy.route) },
                        onLocations = { navController.navigate(Destination.Locations.route) },
                        onBackup = { navController.navigate(Destination.Backup.route) },
                        onDataControl = { navController.navigate(Destination.DataControl.route) },
                        onDiagnostics = { navController.navigate(Destination.Diagnostics.route) },
                        onRarityTypes = { navController.navigate(Destination.RarityTypes.route) },
                        onReceipts = { navController.navigate(Destination.SettingsReceipts.route) },
                        onReports = { navController.navigate(Destination.Reports.route) },
                        onImport = { navController.navigate(Destination.Import.route) },
                    )
                }
                composable(Destination.SettingsReceipts.route) {
                    ReceiptPreferencesScreen(onBack = { navController.popBackStack() })
                }
                composable(Destination.Backup.route) {
                    BackupScreen(onBack = { navController.popBackStack() })
                }
                composable(Destination.Diagnostics.route) {
                    DiagnosticsRoute(onBack = { navController.popBackStack() })
                }
                composable(Destination.Reports.route) {
                    ReportsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenReport = { kind ->
                            val destination = when (kind) {
                                ReportKind.COMPOSITION -> Destination.ReportComposition
                                ReportKind.PRICIEST -> Destination.ReportPriciest
                                ReportKind.SPENDING -> Destination.ReportSpending
                                ReportKind.DUPLICATES -> Destination.ReportDuplicates
                                ReportKind.VALUATIONS -> Destination.ReportValuations
                                ReportKind.COMPLETION -> Destination.ReportCompletion
                            }
                            navController.navigate(destination.route)
                        },
                    )
                }
                composable(Destination.ReportComposition.route) {
                    CompositionScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.ReportPriciest.route) {
                    PriceRankingScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.ReportSpending.route) {
                    SpendingScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.ReportDuplicates.route) {
                    DuplicatesScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.ReportValuations.route) {
                    ValuationScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExemplar = { exemplarId ->
                            navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))
                        },
                    )
                }
                composable(Destination.ReportCompletion.route) {
                    CompletionScreen(
                        onBack = { navController.popBackStack() },
                        onOpenCollection = { collectionId ->
                            navController.navigate(Destination.CollectionDetail.routeFor(collectionId))
                        },
                    )
                }
                composable(Destination.Import.route) {
                    ImportScreen(onBack = { navController.popBackStack() })
                }
                composable(Destination.DataControl.route) {
                    DataControlRoute(onBack = { navController.popBackStack() })
                }
                composable(Destination.RarityTypes.route) {
                    RarityTypesRoute(onBack = { navController.popBackStack() })
                }
                composable(Destination.SettingsAbout.route) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
                composable(Destination.SettingsPrivacy.route) {
                    PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    route = Destination.Help.route,
                    arguments = listOf(
                        navArgument(RouteArgs.FOCUS) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.FROM) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    HelpCenterScreen(
                        onBack = { navController.popBackStack() },
                        searchFocus = entry.arguments?.getString(RouteArgs.FOCUS) ==
                            RouteArgs.FOCUS_SEARCH,
                        onOpenTopic = { destination ->
                            navController.navigate(
                                Destination.HelpTopic.routeFor(
                                    topicId = destination.topicId,
                                    blockId = destination.blockId,
                                    sectionId = destination.sectionId,
                                    from = Destination.Help.route,
                                ),
                            ) { launchSingleTop = true }
                        },
                    )
                }
                composable(
                    route = Destination.HelpTopic.route,
                    arguments = listOf(
                        navArgument(RouteArgs.TOPIC_ID) { type = NavType.StringType },
                        navArgument(RouteArgs.BLOCK_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.SECTION_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.ENTRY) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(RouteArgs.FROM) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
                ) { entry ->
                    val from = entry.arguments?.getString(RouteArgs.FROM)
                    HelpTopicScreen(
                        onBack = { navController.popBackStack() },
                        onOpenTopic = { destination ->
                            navController.navigate(
                                Destination.HelpTopic.routeFor(
                                    topicId = destination.topicId,
                                    blockId = destination.blockId,
                                    sectionId = destination.sectionId,
                                    from = from,
                                ),
                            ) {
                                popUpTo(Destination.HelpTopic.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        onHome = {
                            if (!navController.popBackStack(Destination.Help.route, false)) {
                                navController.navigate(
                                    Destination.Help.routeFor(from = from),
                                ) {
                                    popUpTo(Destination.HelpTopic.route) { inclusive = true }
                                }
                            }
                        },
                        onSearch = {
                            navController.navigate(
                                Destination.Help.routeFor(
                                    from = from ?: Destination.Help.route,
                                    focusSearch = true,
                                ),
                            )
                        },
                    )
                }
            }
            }
        }
    }
}

/**
 * Padrão de rota da tela atual, para o botão de ajuda contextual (R-09).
 *
 * `null` dentro da central: telas de leitura da ajuda não oferecem ajuda sobre si mesmas.
 */
public val LocalHelpContext: ProvidableCompositionLocal<String?> = compositionLocalOf { null }

/** Abre o capítulo da ajuda contextual; provido pelo shell para o botão das telas. */
public val LocalHelpNavigation: ProvidableCompositionLocal<(HelpTarget) -> Unit> =
    staticCompositionLocalOf { {} }

/** Resolve a rota atual no manifest; devolve `null` quando não há ajuda para a tela. */
public val LocalHelpTarget: ProvidableCompositionLocal<(String) -> HelpTarget?> =
    staticCompositionLocalOf { { null } }

/** Leitura sob demanda do texto de ajuda rápida de um campo. */
public val LocalHelpElement: ProvidableCompositionLocal<suspend (String) -> HelpElementRef?> =
    staticCompositionLocalOf { { null } }
