# Research — Spec 028: Miniaturas mais caras (UX/UI)

**Data**: 2026-12-18
**Base visual**: tela «Composição da coleção» (feature 027)

## 1. Situação atual do código (fonte do inventário)

- `PriceRankingScreen.kt` (845 linhas): `SubscreenTopBar` só com título (2 linhas) e ajuda; filtros inline em `LazyColumn` (`ReportFilterBar` + `ReportCollapsibleFilterGroup` + 2 seções período/valor com `OutlinedTextField`); `Indicators` em até 2 colunas (`MetricCard`); `BaseSection` em grade de `FilterChip` 2 colunas; `OrderSection` com `TextButton` de alternância; `PriceRankingRow` em `Card` com `ItemThumbnail` e todos os campos; `ReportExportBottomBar` como item do fim da lista (já com formatos em `ModalBottomSheet`); `ReportOriginNote`.
- `PriceRankingViewModel.kt` (327 linhas): estado `PriceRankingUiState` (loading, error, base, order, filter, options, report, textos de entrada, erro de validação). Base, ordem, filtros e textos no `SavedStateHandle` (`report_priciest_*`). Sem estado de apresentação (sheet aberto, Top 5).
- `PriceRankingReport.kt`: `PriceRankingReportCalculator.build` filtra, calcula valor pela base, ordena (valor desc/asc, modelo, código interno) e conta considerados/sem valor/saídas. Não muda.
- `ReportExport.kt`: `ReportExportBottomBar` já implementa botão compacto «Exportar relatório» + `ExportFormatSheet` (PDF padrão/CSV/XLSX, fechar, «Continuar exportação»). Todos os relatórios avançados já o usam (a 026 via `ExportBottomBar`, que o encapsula). **RF-13 já está atendido no código atual**; resta trazer a barra da 028 para baixo da lista, fixa.
- `CompositionScreen.kt` (027): referência da base — `LocalSelectionColors` do tema (sem sobrescrever), `LazyRow` de chips, fade + seta nas bordas direito/esquerda com `drawBehind` e `ChevronRight`/`ChevronLeft`, `MetricCard` 3 em linha / 1 coluna ≥ 130%, Top 5 + «Ver todos (N)»/«Recolher», barra fixa de exportação abaixo da lista.
- `SubscreenTopBar.kt`: aceita `subtitle` opcional e reduz o título em passos de 1 sp até caber; sem subtítulo mantém `headlineSmall` e `titleMaxLines`.

## 2. Decisões

### D-01 Cabeçalho
- **Decisão**: `SubscreenTopBar(title = "Miniaturas mais caras", titleMaxLines = 1, fitTitle = true, onBack, backContentDescription)` sem subtítulo, com o ajuste automático do corpo do título (redução em passos de 1 sp até 16 sp, sem «…») disponível também sem subtítulo pelo novo parâmetro `fitTitle`; com `fontScale >= 1.3f`, `titleMaxLines = 2` para não cortar em fonte ampliada. Ações: funil (`Icons.Outlined.FilterList`, `IconButton` 48 dp) com badge numérico fora do botão (como na 027) + `HelpTopBarAction`. Badge visível só se `activeFilterCount > 0`.
- **Racional**: Clarifications (sem subtítulo) e padrão da base; título curto cabe em 1 linha sem corte.
- **Alternativas**: subtítulo com o critério (rejeitado: repete os chips e aumenta a altura).

### D-02 Filtros em `ModalBottomSheet`
- **Decisão**: mover o `FilterSection` para `PriceRankingFiltersSheet` (arestas `Expanded`, `safeDrawing`, rolagem vertical), com título «Filtros», contador `N filtros ativos`, as 6 dimensões em `ReportCollapsibleFilterGroup` (tags existentes), as seções «Período» e «Faixa de valor» com `ReportCollapsibleFilterHeader` + `OutlinedTextField` de `De`/`Até` e `Mínimo`/`Máximo` (validação e erro atuais exibidos dentro do sheet), «Limpar filtros» sempre visível e «Concluir» (`FILTERS_DONE`). Aplicação imediata. Seções expandidas continuam em estado local `rememberSaveable` da tela; textos digitados continuam no `SavedStateHandle`; trocar de dimensão não fecha o sheet.
- **Racional**: RF-02 e Clarifications; preserva 100% das regras atuais.
- **Alternativas**: seleção pendente até «Aplicar» (muda comportamento; rejeitado).

### D-03 Badge de filtros ativos
- **Decisão**: `activeFilterCount` derivado em `PriceRankingUiState` a partir de `PriceRankingFilter.activeDimensionCount` (novo derivado no domínio, coberto por `PriceRankingFilterCountTest`): conta dimensões não nulas em `PriceRankingFilter` (fabricante, série, escala, variante, localização, condição) + 1 se período tem `fromDate` ou `toDate` + 1 se faixa tem `minValueCents` ou `maxValueCents`. Faixa 0..8. Igual à área de opções da 027.
- **Racional**: RF-01; mostra dimensões ativas, não quantidade de campos.

### D-04 Resumo
- **Decisão**: `Indicators` com 3 `MetricCard` em linha quando `fontScale < 1.3f` (cada `weight(1f)`, mesma altura) e 1 coluna quando `fontScale >= 1.3f`; rótulos até 2 linhas; mesmos valores e chaves de tag.
- **Racional**: RF-03 e padrão da 027 (hoje são 2 colunas com cartão isolado).
- **Alternativas**: manter 2+1 (rejeitado: cartão isolado).

### D-05 «Base de valor» e «Ordem» em duas linhas de chips
- **Decisão**: duas linhas próprias, cada uma com `ReportSectionTitle`/título e `HorizontalScrollHintBox` + `LazyRow` de `FilterChip`:
  - «Base de valor»: `Valor estimado` (padrão) e `Valor pago`; tags `PriceRankingTags.base(base)` mantidas.
  - «Ordem»: `Maior → menor` (padrão) e `Menor → maior`; novas tags `report-priciest-order-DESC`/`-ASC` (`PriceRankingTags.order(order)`).
  O chip selecionado usa `LocalSelectionColors` do tema (ciano no escuro, laranja no claro) e forma/peso próprios (já em `FilterChip`). Se os chips não couberem, o helper mostra fade + seta (direita/esquerda) que somem ao fim da rolagem.
- **Racional**: Clarifications (duas linhas de chips); a tela não sobrescreve mais `LocalSelectionColors`.
- **Alternativas**: uma linha com base à esquerda e ordem à direita (rejeitado: aperta em 360 dp/fonte grande); manter botão de alternância (rejeitado por Clarifications).

### D-06 Helper de rolagem horizontal
- **Decisão**: extrair o código de fade + seta já verificado em `CompositionScreen` para `HorizontalScrollHintBox` em `core/ui/.../components`: recebe um `LazyListState` e o conteúdo do `LazyRow` (slot), desenha o fade nas bordas com `drawBehind` (mesma geometria: 88 dp, gradientes e cores do tema) e sobrepõe `Icon` `ChevronLeft`/`ChevronRight` com `contentDescription` próprio. `CompositionScreen` passa a usá-lo (mesmo comportamento e tags podem ser passadas por parâmetro).
- **Racional**: evita duplicar lógica e garante o mesmo visual nas duas telas.
- **Alternativas**: copiar o bloco para `PriceRankingScreen` (duplicação; risco de divergir).

### D-07 Ranking, posição e Top 5
- **Decisão**: `state.expanded` (padrão `false`) corta a lista exibida em 5 itens; botão «Ver todos (N)» / «Recolher» com tag nova `PriceRankingTags.seeAll()`. `selectBase`, `selectOrder`/`toggleOrder`, `applyFilter` e `clearFilters` colocam `expanded = false`. Indicadores, origem, exportação e contagem usam `state.report.items` inteiro.
- **Racional**: RF-06 e padrão da 027.

### D-08 Cartão do ranking
- **Decisão**: `PriceRankingRow` recebe `position: Int` (1-based) e mostra `1º`, `2º`… acima/destacado + `ItemThumbnail` com a descrição atual; modelo em `titleMedium`; linha do valor da base (`report_priciest_base_value`, rótulo da base ativa); demais campos atuais (fabricante · série, variante · código, data de referência, fonte quando estimado, pago, estimado, diferença quando existir, marca de saída). Ordem visual: posição + foto → modelo e demais dados → valor da base em destaque; todos os textos atuais permanecem. Cartão inteiro continua abrindo a ficha (`ExemplarDetail`).
- **Racional**: RF-05 e RF-07; nenhum campo removido.

### D-09 Origem e barra fixa de exportação
- **Decisão**: mover `ReportExportBottomBar` para fora do `LazyColumn`, em `PriceRankingExportBar` (Surface com `tonalElevation`, `testTag("report-priciest-export-bar")`) abaixo da lista, em `Column` com `LazyColumn(weight(1f))`. Itens da lista: indicadores, base, ordem, erro de filtro, e depois notas/lista/origem (`OriginSection` antes do espaço final). Feedback e sheet de formatos continuam os da 025/026; `priceRankingExportSpec` lê `state.report.items` inteiro.
- **Racional**: RF-09 e padrão da 027; a barra participa do layout e não cobre o último cartão.

### D-10 Filtro de período e faixa: textos preservados
- **Decisão**: `PriceRankingFiltersSheet` recebe os mesmos callbacks e rótulos atuais (`onFromDateChange`, `onToDateChange`, `onMinValueChange`, `onMaxValueChange`) e mostra `filterErrorRes` logo abaixo dos campos da seção correspondente (ou no rodapé do sheet). Reabrir o sheet mantém textos e seleções. «Limpar filtros» limpa filtros, textos e erro.
- **Racional**: RF-02 e RF-12; nada do comportamento atual muda.

### D-11 Estado de apresentação no ViewModel
- **Decisão**: adicionar a `PriceRankingUiState`: `activeFilterCount: Int = 0`, `isFilterSheetOpen: Boolean = false`, `expanded: Boolean = false`; ações `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`, `selectOrder(PriceSortOrder)`; manter `toggleOrder()` como atalho (inverte a ordem) para não quebrar chamadas existentes. `selectOrder`/`selectBase`/`applyFilter`/`clearFilters` recolhem a lista. Nada de apresentação vai para o `SavedStateHandle`.
- **Racional**: RF-12 e padrão da 027.

### D-12 RF-13 (barra compacta em todos os relatórios)
- **Decisão**: verificado no código: `CompositionScreen`, `DuplicatesScreen`, `ValuationScreen`, `CompletionScreen` e `SpendingScreen` (via `ExportBottomBar`) já usam `ReportExportBottomBar` com `ModalBottomSheet` de formatos. Nenhuma alteração necessária noutras telas. A 028 só garante regressão verde nesses relatórios.
- **Racional**: evita mexer em telas já conformes.

## 3. Riscos derivados

- Testes de UI atuais abrem filtros na tela e alternam ordem por `TextButton`; serão adaptados para abrir o sheet (`FILTERS_BUTTON`) e tocar nos chips de ordem.
- Extração do helper de rolagem exige rodar `CompositionReportUiTest` para confirmar que nada mudou na 027.
- Em fonte 200% e 360 dp, a barra fixa e os chips precisam de rolagem; o topo deve permanecer em 1 linha (redução automática).
