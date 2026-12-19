# Research — Spec 029: Duplicatas disponíveis

**Data**: 2026-12-18
**Base visual**: tela «Composição da coleção» (feature 027)

## 1. Estado atual da tela

- **Arquivo**: `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` (~530 linhas).
- **ViewModel**: `DuplicatesViewModel.kt` — filtros em `SavedStateHandle` (6 chaves `report_duplicates_*`), relatório calculado por `DuplicatesReportCalculator.build`, opções por `CompositionOptionsBuilder`.
- **Domínio**: `core/domain/.../DuplicatesReport.kt` — `DuplicatesReportGroup` (variantId, fabricante, modelo, série, variante, foto, exemplares), `DuplicateReportExemplar` (código, condição, status, foto, offerStatus, askingPriceCents, negotiationType/Status), `DuplicatesReport` (groups, consideredCount, exitedCount; derivados `availableGroupCount`, `duplicateExemplars`), `DuplicatesReportCalculator` (agrupa por `variant_id`; só > 1 exemplar; ordena total ↓, disponível ↓, nomes; exemplares por código).
- **Tela atual**: `SubscreenTopBar` simples; filtros inline (`ReportFilterBar` + 6 `DimensionChips`); 3 `MetricCard` em 2 colunas; todos os grupos em `Card` com foto, campos, aviso sem disponível, negociação ativa e linhas de exemplar clicáveis; origem em duas `ReportOriginNote`; exportação como item da `LazyColumn` (`ReportExportBottomBar`).
- **Testes**: `DuplicatesReportTest.kt` (domínio: 7 testes), `DuplicatesReportUiTest.kt` (3 testes: vazio, grupo sem disponíveis/exemplares, disponível/preço/negociação/ficha, exportação visível com fonte 200%/tablet), `ReportBenchmarkTest.kt` inclui `DuplicatesContent`.

## 2. Decisões de design

### D-01 — Cabeçalho sem subtítulo e título em 1 linha
- **Decisão**: `SubscreenTopBar` com `titleMaxLines = 1` (2 se `fontScale >= 1.3f`) e `fitTitle = true`; funil com badge `activeFilterCount` 0..6 e `HelpTopBarAction`.
- **Racional**: mesmo padrão da 028 para títulos curtos; «Composição da coleção» usa subtítulo por ter título genérico. Evita corte em 360 dp.
- **Alternativas**: manter 2 linhas com subtítulo (ocuparia mais altura e não há subtítulo natural).

### D-02 — Filtros em `ModalBottomSheet`
- **Decisão**: mover as 6 dimensões existentes para sheet com seções recolhíveis (`ReportCollapsibleFilterGroup`), aplicação imediata, «Limpar filtros» sempre visível e «Concluir».
- **Racional**: padrão consolidado em 026/027/028. A seleção única e o comportamento atual (tocar de novo desmarca) são preservados; as tags existentes continuam nas opções/headers.
- **Alternativas**: manter filtros inline (primeira dobra ocupada; diverge da referência). Fundir filtros de disponibilidade (fora do escopo aprovado na clarificação).

### D-03 — Indicadores derivados de leitura no domínio
- **Decisão**: adicionar a `DuplicatesReport` e `DuplicatesReportGroup` apenas propriedades calculadas:
  - `additionalExemplars` por grupo = `total - 1`.
  - `additionalExemplarCount` = `Σ(total - 1)`.
  - `availableExemplarCount` = `Σ group.available` (inclui exemplar principal com oferta, regra da 025).
  - `availabilityCounts` = contagem de exemplares por `offerStatus` (`TRADE`, `SALE`, `BOTH`, `UNAVAILABLE`, `NONE`) e total.
- **Racional**: cálculos simples e testáveis sem UI, sem alterar `DuplicatesReportCalculator` nem dados; evita duplicar contagem na tela/exportação.
- **Alternativas**: calcular no ViewModel/Composable (difícil testar sem UI; regra espalhada). Alterar o calculador para gerar novos campos (risco de tocar regras preservadas).

### D-04 — Rótulos de disponibilidade preservados
- **Decisão**: usar os rótulos atuais: Troca, Venda, Ambos (`report_duplicates_availability_both`), Não disponível (`report_unavailable`), Sem oferta (`report_no_offer`). O bloco novo «Disponibilidade dos exemplares» usa exatamente esses cinco estados.
- **Racional**: preserva a terminologia da 025 e evita confundir «Indisponível» (conceito da spec) com o texto exibido; testes existentes esperam «Troca/Venda: Não disponível» e «Sem oferta».
- **Alternativas**: renomear «Não disponível» para «Indisponível» (quebra textos e referências atuais).

### D-05 — Top 5 visual e linhas de exemplares sempre visíveis
- **Decisão**: `visibleGroups` = 5 primeiros quando `!expanded && groups.size > 5`; botão «Ver todos (N)»/«Recolher» (tag `SEE_ALL`, ≥ 48 dp); aplicar/limpar filtro recolhe. Cada cartão continua mostrando todas as linhas de exemplares.
- **Racional**: decisão clarificada; reduz rolagem sem esconder informação por trás de expansões adicionais; exportação e números leem o relatório completo.
- **Alternativas**: mostrar todos os grupos (lista longa, diverge da referência); recolher exemplares por grupo (muda o comportamento atual e exigiria estado extra).

### D-06 — Exportação em barra fixa
- **Decisão**: mover `ReportExportBottomBar` para fora do `LazyColumn`, dentro de `Surface` tonal (`EXPORT_BAR`, tag `EXPORT` preservada no botão), como em 027/028. Fluxo de formato/confirmação em `ModalBottomSheet` reutilizado de `ReportExport.kt`.
- **Racional**: evita rolar até o fim para exportar e elimina sobreposição; o `ReportExportSpec` (3 linhas de resumo, 9 colunas, uma linha por exemplar de todos os grupos) é preservado integralmente.
- **Alternativas**: manter como último item da lista (padrão antigo da 025; diverge da referência).

### D-07 — Estado de apresentação e persistência
- **Decisão**: `DuplicatesUiState` ganha `activeFilterCount`, `isFilterSheetOpen`, `expanded` com valores padrão; estado de apresentação em `MutableStateFlow` no ViewModel; chaves `report_duplicates_*` e `readFilter`/`applyFilter` inalterados; ações `setFilterSheetOpen`, `setExpanded`; `applyFilter`/`clearFilters` definem `expanded = false`.
- **Racional**: espelha 028; evita persistir estado efêmero; mantém compatibilidade dos testes existentes que constroem `DuplicatesUiState`/`DuplicatesContent`.
- **Alternativas**: persistir em `SavedStateHandle` (sem requisito; mudaria chaves).

### D-08 — Sem edição de negociação nem novos filtros/agrupamentos
- **Decisão**: a tela só lê dados e abre a ficha; não altera oferta/negociação; não cria filtros de disponibilidade/quantidade nem modos de agrupamento/ordenação.
- **Racional**: clarificações e preservação da 025; o fluxo «Catálogo → Duplicados → Negociar» e a ficha continuam responsáveis pelas alterações.
- **Alternativas**: adicionar atalhos de oferta na tela (escopo novo, risco de duplicar fluxo/confirmações).

### D-09 — Sheet local, sem extrair componente compartilhado
- **Decisão**: implementar `DuplicatesFiltersSheet` dentro de `DuplicatesScreen.kt`, reutilizando `ReportCollapsibleFilterGroup` e `ReportFilterBar`; não extrair wrapper comum nesta feature.
- **Racional**: as sheets 027/028 já são locais e têm conteúdos diferentes; extrair agora obrigaria a tocar outras telas. A regra compartilhada (seções, opções, tags) já está em `ReportComponents.kt`.
- **Alternativas**: extrair `ReportFiltersSheetScaffold` (pode ser feito no futuro se surgir terceira variação idêntica).

### D-10 — Testes de exportação com formatos
- **Decisão**: cobrir na UI o botão da barra fixa + sheet de formato/confirmação (PDF/CSV/XLSX) e verificar que o `ReportExportSpec` de duplicatas contém todos os grupos, resumo e as 9 colunas; reutilizar os testes existentes do exportador para geração de arquivo.
- **Racional**: fecha a lacuna registrada na 028 e atende RF-08/critério 8.
- **Alternativas**: testar apenas visibilidade do botão (não garante formatos nem conteúdo).

## 3. Arquivos e impacto

| Arquivo | Impacto |
|---|---|
| `DuplicatesScreen.kt` | Alto — reorganização visual e novos blocos internos |
| `DuplicatesViewModel.kt` | Médio — estado de apresentação e contagem de filtros |
| `DuplicatesReport.kt` | Baixo — propriedades derivadas de leitura e `activeDimensionCount` |
| `strings.xml` | Baixo — chaves novas, sem remover/alterar existentes |
| `DuplicatesReportUiTest.kt` | Alto — testes adaptados e novos |
| `ReportBenchmarkTest.kt` | Baixo — eventual ajuste de chamada |
| `DuplicatesReportTest.kt` | Nenhum (preservado); novo `DuplicatesReportMetricsTest.kt` |

Sem alterações em `DuplicatesReportCalculator`, `DuplicatesFilter`, `ReportExport.kt`, `ReportComponents.kt`, navegação, banco, tema global ou outras telas.
