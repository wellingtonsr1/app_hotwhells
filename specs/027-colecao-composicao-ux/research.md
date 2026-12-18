# Research — Spec 027: Coleção por fabricante, série e escala (UX/UI)

**Data**: 2026-12-17

## 1. Situação atual do código (fonte do inventário)

- `CompositionScreen.kt` (681 linhas): filtros em lista vertical recolhível (`ReportFilterBar` + `ReportCollapsibleFilterGroup`), indicadores em 2 colunas (terceiro isolado), agrupamentos em grade de chips 2 colunas, gráfico `HorizontalBarChart`, lista de todos os grupos em `Card`, drill-down inline, `ReportOriginNote` e `ReportExportPanel` no fim da rolagem.
- `CompositionViewModel.kt`: estado `CompositionUiState` (loading, error, base, grouping, filter, options, report, selectedGroupKey); filtros/agrupamento/grupo no `SavedStateHandle`; sem estado de apresentação.
- `CompositionReport.kt`: `CompositionReportCalculator.build` agrupa por **id** (`manufacturer:<id>`, `series:<id>`), rótulo do primeiro membro do bucket, ordena por exemplares ↓, modelos ↓, rótulo. `CompositionOptionsBuilder` monta as opções por id.
- `ReportComponents.kt`: `HorizontalBarChart` já recebe `bars` e usa `reportBarFraction(value, max, legible)` — a escala legível já existe no componente.
- `SpendingScreen.kt` (026): já tem `ModalBottomSheet` de filtros, `ExportBottomBar`, `RankingTabs`, chips em `LazyRow`, `SpendingNameNormalizer`.

## 2. Decisões

### D-01 Normalização só de exibição reutilizando a 026
- **Decisão**: reutilizar `SpendingNameNormalizer` (`manufacturerKey`, `seriesKey`, `stripSeriesPrefix`) na agregação de `CompositionReportCalculator.build`. Chave do grupo passa a ser por nome normalizado (`manufacturer:<chave>`, `series:<chave>`, `scale:<escala>`, combinadas com `|`), mantendo `series:__no_series__` para «Sem série». Rótulo canônico: mais frequente; empate prefere maiúsculas e espaços (mesma regra da 026). `CompositionGroup.normalized = true` quando o bucket junta mais de uma grafia de nome.
- **Racional**: atende RF-08 e Clarifications; mesma semântica já validada na 026; não grava nada no banco.
- **Alternativas**: normalizar no ViewModel (duplicaria a agregação); criar novo normalizador (duplicação sem ganho).
- **Consequência**: chaves de grupo mudam; testes que usam `manufacturer:<id>` passam a usar a chave normalizada. Opções de filtro continuam por id e com rótulo original (filtro é por entidade; critérios não mudam).

### D-02 Estado de apresentação no ViewModel
- **Decisão**: adicionar a `CompositionUiState` os campos derivados `activeFilterCount` (conta dimensões não nulas, 0..6), `isFilterSheetOpen`, `barScaleMode` (`PROPORTIONAL` padrão), `expanded` (lista além do Top 5), e ações `setFilterSheetOpen`, `selectBarScale`, `setExpanded`. Enums `BarScaleMode` e `CompositionFilterCount` podem ser locais/arquivo da tela; filtros, agrupamento e grupo continuam no `SavedStateHandle`. Trocar agrupamento ou aplicar/limpar filtro recolhe a lista (`expanded = false`).
- **Racional**: segue o padrão da 026; não persiste preferência de escala/expansão (Clarifications).
- **Alternativas**: estado local `rememberSaveable` na tela (perderia a regra de recolher ao filtrar).

### D-03 Filtros no `ModalBottomSheet`
- **Decisão**: mover `FilterSection` para dentro de `ModalBottomSheet` (arestas `Expanded` + `safeDrawing`), com cabeçalho «Filtros», contador de ativos, «Limpar filtros» e «Concluir». Manter `ReportCollapsibleFilterGroup`, tags existentes (`filterHeader`, `filterOption`, `filterShowMore`) e seleção única com aplicação imediata. Estado de seções expandidas é local da tela, como hoje (`rememberSaveable`).
- **Racional**: mesmo padrão da 026; preserva todos os filtros e critérios.
- **Alternativas**: sheet com seleção pendente até «Aplicar» (mudaria o comportamento atual; rejeitado).

### D-04 Indicadores
- **Decisão**: 3 `MetricCard` na mesma linha em fonte < 130% (cada `weight(1f)`, `heightIn(min = ...)` e `Row` com `height(IntrinsicSize.Min)` para igualar alturas); 1 coluna em fonte ≥ 130%. Rótulos em até 2 linhas.
- **Racional**: Clarifications (3 em linha); evita cartão isolado.
- **Alternativas**: 2+1 (cartão isolado na linha de baixo).

### D-05 Agrupar por
- **Decisão**: `LazyRow` com os 6 `FilterChip` em coral (`colorScheme.primary`), tags `CompositionReportTags.grouping(...)` mantidas; padding de conteúdo horizontal 16 dp.
- **Racional**: Clarifications; uma linha de altura, consistente com os chips de período da 026.
- **Alternativas**: grade 2×3 (ocupa mais altura).

### D-06 Top 5 e expansão
- **Decisão**: cortar a lista exibida em 5 quando `expanded == false` e `groups.size > 5`; botão «Ver todos (N)» / «Recolher» com `CompositionReportTags.seeAll()` (novo). Gráfico, indicadores, drill-down e exportação usam `state.report.groups` completo.
- **Racional**: RF-06 e Clarifications.
- **Alternativas**: popularizar tudo (perde o ganho visual).

### D-07 Cartões de grupo com barra
- **Decisão**: `GroupRow` em `Card`, toque no cartão abre o grupo (comportamento atual), nome + percentual em destaque, linha «N exemplares · N modelos», barra `ReportProgressRow`/`LinearProgressIndicator` coral com fração de `reportBarFraction(value = exemplars, max = maior grupo, legible = scaleMode == READABLE)`; marca discreta «unificado» quando `group.normalized`.
- **Racional**: padrão visual da 026; barra não tem ação própria para não mesclar semântica de toque.
- **Alternativas**: barra clicável (conflito com o cartão).

### D-08 Escala Proporcional/Legível
- **Decisão**: seletor de dois `FilterChip` (Proporcional/Legível) ao lado do título do gráfico, com o mesmo `FilterChip` coral da 026; `HorizontalBarChart` continua recebendo `ReportBar`. Percentuais e textos não mudam.
- **Racional**: RF-05; o componente já suporta a escala legível.

### D-09 Barra fixa de exportação
- **Decisão**: `Column` com `LazyColumn(weight(1f))` + `CompositionExportBar` traduzida da `ExportBottomBar` da 026 (não alterar `SpendingScreen`), usando `ReportExportPanel(compactFormatLabel = ...)` e `testTag("report-composition-export-bar")`. O `ReportOriginNote` fica dentro da rolagem, antes do fim reservado.
- **Racional**: RF-09; evita tocar em arquivo da 026 e regressão noutras telas.
- **Alternativas**: extrair componente comum para `ReportComponents` (mudaria arquivo compartilhado; risco maior).

### D-10 Exportação preservada
- **Decisão**: `compositionExportSpec` continua lendo `state.report.groups` inteiro (sem Top 5) e mantendo colunas (grupo, modelos, exemplares, %), linhas de resumo e nome do arquivo.
- **Racional**: RF-06/RF-09.

### D-11 Recolher ao filtrar/agrupar
- **Decisão**: `applyFilter`, `clearFilters` e `selectGrouping` também colocam `expanded = false`.
- **Racional**: Clarifications.

## 3. Riscos derivados

- Testes de UI existentes que clicam em filtros na tela precisam abrir o sheet antes (`filters-button`).
- `fabricantesComCapitalizacaoDiferenteNaoSeMisturam` usa nomes não equivalentes (`hotweels`); continua válido; adicionar caso `hotwheels` unificado.
- Fontes grandes: o `LazyRow` de agrupamentos precisa de rolagem acessível; `performScrollToNode` no `LazyRow` ou `scrollToTag`.
