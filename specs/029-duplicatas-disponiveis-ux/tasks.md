# Tasks: Tela «Duplicatas disponíveis» — UX/UI (spec 029)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/duplicates-ui.md](contracts/duplicates-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 11 da seção 3 e V.10 da constituição). Os testes existentes da 025 devem continuar verdes, adaptados apenas onde o comportamento visual mudou.

**Regra de ouro**: nenhuma tarefa pode remover filtro, indicador, campo do cartão, estado, negociação ou capacidade de exportação da feature 025. Cálculos, agrupamento, disponibilidade, ordenação e dados persistidos não mudam. Top 5 é só apresentação. Sem filtros novos, sem edição de oferta/negociação na tela.

**Base visual**: tela «Composição da coleção» (feature 027), com «Gastos por período» (026) e «Miniaturas mais caras» (028) como referências complementares.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec)

- **US1 (P1)**: Cabeçalho compacto com funil + badge 0..6, resumo com três cartões derivados, linha de apoio e distribuição por modalidade (RF-01, RF-03, RF-04).
- **US2 (P1)**: Filtros atuais em `ModalBottomSheet`, com badge, seleção única imediata, «Mostrar mais», «Limpar filtros», «Concluir» e persistência (RF-02).
- **US3 (P1)**: Cartões de grupo com todos os campos preservados, linhas de exemplar sempre visíveis, Top 5 visual com «Ver todos (N)»/«Recolher» e abertura da ficha (RF-05, RF-06, RF-09).
- **US4 (P2)**: Origem e nota preservadas; exportação em barra fixa com PDF/CSV/XLSX, todos os grupos/exemplares e sem sobreposição (RF-07, RF-08).
- **US5 (P2)**: Estados, persistência, temas, acessibilidade, responsividade e preservação integral da 025 (RF-10, RF-11).

---

## Phase 1: Setup

- [x] T001 Registar a linha de base em `docs/validacao.md`: resultados atuais de `DuplicatesReportTest` (7 testes), `DuplicatesReportUiTest` e da regressão dos relatórios antes da refatoração, conforme `specs/029-duplicatas-disponiveis-ux/quickstart.md`.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as chaves novas necessárias para a 029: rótulos dos cartões (`Variantes duplicadas`, `Exemplares adicionais`, `Exemplares disponíveis`), título da distribuição (`Disponibilidade dos exemplares`), descrição do funil, contador de filtros ativos, «Concluir», «Ver todos (N)»/«Recolher» e textos dos novos estados/tags visuais. Reutilizar strings existentes (`report_duplicates_summary`, `report_duplicates_exemplars_count`, `report_duplicates_availability_both`, `report_unavailable`, `report_no_offer`, `duplicates_availability_trade`, `duplicates_availability_sale`, `report_clear_filters`, `report_filter_title`). Não apagar nem renomear chaves existentes.
- [x] T003 [P] Atualizar em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` o objeto de tags do RF04: manter as tags atuais reais (`LIST`, `EXPORT`, `group()`, `exemplar()`, `filterOption()`, `filterHeader()`, `filterShowMore()` — tag `report-duplicates-filter-more-<dimensão>`, `metric("groups")`, `metric("available")` — novo significado «Exemplares disponíveis») e adicionar as novas do contrato (`report-duplicates-filters-button`, `report-duplicates-filters-badge`, `report-duplicates-filters-sheet`, `report-duplicates-filters-done`, `report-duplicates-origin`, `report-duplicates-note`, `metric("additional")`, `report-duplicates-availability`, `report-duplicates-availability-<STATUS>`, `report-duplicates-see-all`, `report-duplicates-export-bar`).
- [x] T004 [P] Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DuplicatesReport.kt`, adicionar somente derivados de leitura: `DuplicatesReportGroup.additionalExemplars = (total - 1).coerceAtLeast(0)`; `DuplicatesReport.additionalExemplarCount = groups.sumOf { it.total - 1 }`; `DuplicatesReport.availableExemplarCount = groups.sumOf { it.available }` (inclui o principal com oferta); `DuplicatesAvailabilityCounts` (trade, sale, both, unavailable, none, total); `DuplicatesReport.availabilityCounts` calculado sobre `offerStatus` de todos os exemplares; `DuplicatesFilter.activeDimensionCount` (0..6 dimensões não nulas). Não alterar `DuplicatesReportCalculator`, agrupamento por `variant_id`, disponibilidade, filtros, ordenação nem entidades persistidas.
- [x] T005 [P] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/DuplicatesReportMetricsTest.kt` cobrindo: `additionalExemplarCount = Σ(total − 1)` (principal não conta como adicional); `availableExemplarCount = Σ grupo.available` (principal com oferta conta; grupo sem oferta conta 0); `availabilityCounts` com as 5 modalidades e soma igual a `duplicateExemplars`/Σ total; `trade + sale + both == availableExemplarCount`; `Sem oferta` separado de `Não disponível`; negociação ativa não altera disponibilidade; `DuplicatesFilter.activeDimensionCount` de 0 a 6. Manter `DuplicatesReportTest.kt` inalterado e verde.
- [x] T006 [P] Em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesViewModel.kt`, adicionar a `DuplicatesUiState` (com valores padrão) `activeFilterCount: Int = filter.activeDimensionCount`, `isFilterSheetOpen: Boolean = false` e `expanded: Boolean = false`; manter estado de apresentação em `MutableStateFlow` no ViewModel; adicionar ações `setFilterSheetOpen(Boolean)` e `setExpanded(Boolean)`; fazer `applyFilter` e `clearFilters` recolherem a lista (`expanded = false`); preservar as 6 chaves `report_duplicates_*` do `SavedStateHandle` e não persistir estado de apresentação.

**Checkpoint**: strings, tags, derivados de domínio e estado de apresentação prontos; a tela ainda não mudou visualmente.

---

## Phase 3: User Story 1 — Cabeçalho, resumo e distribuição (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho padrão (voltar, título «Duplicatas disponíveis» em 1 linha sem subtítulo, funil com badge 0..6 e ajuda), o «Resumo» com 3 cartões derivados e «Disponibilidade dos exemplares» com 5 linhas proporcionais ao total de exemplares em grupos.

**Independent Test**: abrir a tela com dados de amostra; ver o título em 1 linha, o funil com badge 0; conferir os 3 indicadores (variantes duplicadas, exemplares adicionais, exemplares disponíveis), a linha «N grupos · M com exemplar disponível» e as 5 linhas de disponibilidade (Troca, Venda, Ambos, Não disponível, Sem oferta) com contagens e barras; conferir 1 coluna com fonte ≥ 130 % e ausência da secção em estados vazios.

### Tests

- [x] T007 [US1] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt`: título «Duplicatas disponíveis» em 1 linha sem subtítulo e sem «…» (2 linhas com fonte ≥ 1.3); ajuda; funil presente; badge ausente/vazio com 0 e presente com filtro ativo (0..6); atualizar asserções existentes que usam `metric("available")` para a nova semântica («Exemplares disponíveis»; o antigo «Com exemplar disponível» fica na linha de apoio sem essa tag); 3 cartões do Resumo com valores derivados (Variantes duplicadas = grupos, Exemplares adicionais = Σ(total−1), Exemplares disponíveis = Σ disponíveis) e linha «N grupos · M com exemplar disponível»; distribuição com 5 linhas na ordem Troca, Venda, Ambos, Não disponível, Sem oferta, contagens e proporção; 3 cartões em linha com fonte normal e 1 coluna com fonte ≥ 130%; distribuição/resumo ocultos em coleção vazia e filtro vazio.

### Implementation

- [x] T008 [US1] Refatorar o topo de `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt`: `SubscreenTopBar` com título `report_duplicates_title`, sem subtítulo, `fitTitle = true` e `titleMaxLines = 1` (2 com `fontScale >= 1.3f`), ícone de funil (`Icons.Outlined.FilterList`, alvo 48 dp) com badge numérico `activeFilterCount > 0` (contido no Box do ícone, como na 027/028) e `HelpTopBarAction` preservado; ligar o funil a `onFilterSheetOpenChange(true)`.
- [x] T009 [US1] Refatorar `Indicators` em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt`: secção «Resumo» com `ReportSectionTitle` + 3 `MetricCard` (`variants` = `groups.size`, `additional` = `additionalExemplarCount`, `available` = `availableExemplarCount`), em linha com fonte < 130% (mesma altura, rótulo na base, como na 028) e 1 coluna com fonte ≥ 130%; manter `metric("groups")`, `metric("available")` e adicionar `metric("additional")`; exibir a linha de apoio `report_duplicates_summary` com `groups.size` e `availableGroupCount`; usar `LocalSelectionColors`/`colorScheme`, sem cor fixa.
- [x] T010 [US1] Criar em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` a secção «Disponibilidade dos exemplares» (`report_duplicates_availability_title`): contagem `report_duplicates_exemplars_count` com `duplicateExemplars`; cartão com 5 `ReportProgressRow` na ordem Troca, Venda, Ambos, Não disponível, Sem oferta usando `availabilityCounts`; fração = contagem / total de exemplares em grupos (0 se total 0); tags `report-duplicates-availability` e `report-duplicates-availability-<TRADE|SALE|BOTH|UNAVAILABLE|NONE>`; exibir apenas quando houver grupos (não exibir no vazio/filtro vazio).

**Checkpoint**: US1 testável sozinha.

---

## Phase 4: User Story 2 — Filtros em bottom sheet (P1)

**Goal**: os 6 filtros atuais (fabricante, série + «Sem série», escala, variante, localização, condição) ficam num `ModalBottomSheet` aberto pelo funil, com badge 0..6, aplicação imediata, «Mostrar mais»/«Mostrar menos» (textos atuais do componente), «Limpar filtros» e «Concluir», preservando seleções e chaves do `SavedStateHandle`.

**Independent Test**: abrir o sheet, aplicar um filtro e ver o badge e o resultado atualizados; limpar; fechar e reabrir mantendo seleções; recolher/reabrir seções sem perder escolhas; confirmar que não existem filtros novos.

### Tests

- [x] T011 [US2] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt` os testes de filtros para abrir o sheet pelo funil antes de escolher, e cobrir: as 6 seções (`manufacturer`, `series`, `scale`, `variant`, `location`, `condition`) com `series` incluindo «Sem série»; seleção única aplicada imediatamente e toque de novo desmarca; badge 0..6; «Mostrar mais»/«Mostrar menos» com mais de 20 opções; «Limpar filtros» sempre visível (desabilitado sem filtro); «Concluir» fecha o sheet; seleções preservadas ao recolher/reabrir seções e ao fechar/reabrir o sheet; ausência de filtros de disponibilidade/quantidade/período/valor; indicadores, distribuição, lista e exportação respeitam o filtro ativo.

### Implementation

- [x] T012 [US2] Criar `DuplicatesFiltersSheet` em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` dentro de `ModalBottomSheet` (`skipPartiallyExpanded = true`): título «Filtros», contador de filtros ativos quando > 0, 6 `ReportCollapsibleFilterGroup` (Fabricante, Série, Escala, Variante, Localização, Condição com rótulos atuais de `Condition`), «Limpar filtros» sempre visível (desabilitado quando `!filter.isActive`) e «Concluir» (`report-duplicates-filters-done`); manter tags `filterHeader()`, `filterOption()` e `filterShowMore()`; usar `FilterChip`/`LocalSelectionColors` do tema, sem sobrescrever cores.
- [x] T013 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt`, remover o bloco de filtros inline do `LazyColumn`, abrir/fechar o sheet pelo estado `isFilterSheetOpen` do ViewModel, manter as seções expandidas em `rememberSaveable` local da tela e preservar os callbacks atuais (`onFilterChange`, `onClearFilters`, `onFilterSheetOpenChange`); não criar filtros novos nem alterar as regras de seleção de `DuplicatesViewModel`.

**Checkpoint**: US2 testável sozinha.

---

## Phase 5: User Story 3 — Grupos, Top 5 e ficha do exemplar (P1)

**Goal**: cartões de grupo compactos com todos os campos atuais preservados, todas as linhas de exemplar visíveis, Top 5 visual com «Ver todos (N)»/«Recolher» e abertura da ficha ao tocar no exemplar.

**Independent Test**: com > 5 grupos, ver só 5; expandir e recolher; ao trocar filtro, voltar ao Top 5; conferir todos os campos do cartão (foto/placeholder/descrição, fabricante, modelo, série, variante, totais, aviso sem disponível, negociação ativa, exemplares com código/condição/disponibilidade/preço pedido/negociação ativa/saída); tocar num exemplar e confirmar a abertura da ficha; indicadores, distribuição e exportação continuam usando todos os grupos.

### Tests

- [x] T014 [US3] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt`: com > 5 grupos só 5 visíveis, botão `report-duplicates-see-all` com «Ver todos (N)» → todos os grupos → «Recolher»; aplicar/limpar filtro recolhe para o Top 5; indicadores, distribuição, contagem e exportação usam todos os grupos (não o Top 5); cartão preserva foto com descrição/placeholder, fabricante, modelo, série/«Sem série», variante, «N exemplares · M disponíveis», aviso «Nenhum exemplar disponível», «N com negociação ativa», preço pedido, negociação ativa separada da disponibilidade e marca de saída; linhas de exemplar sempre visíveis; toque no exemplar chama `onOpenExemplar`; nenhuma ação de edição de oferta/negociação na tela.

### Implementation

- [x] T015 [US3] Refatorar `DuplicatesGroupCard` e `DuplicateExemplarRow` em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt`: manter foto (`ItemThumbnail` com placeholder e descrição atual), fabricante/modelo/série/variante, contagens, avisos, negociação ativa, linhas de exemplar na ordem atual (código, condição, disponibilidade, preço pedido, negociação ativa, saída) e toque abrindo `onOpenExemplar`; compactar espaçamentos no padrão da 027/028 sem remover campos, tags `group()`/`exemplar()` ou estado; não adicionar negociação/edição na tela.
- [x] T016 [US3] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` o corte visual `visibleGroups` (até 5 grupos quando `expanded == false` e `groups.size > 5`) e o botão «Ver todos (N)»/«Recolher» (`report-duplicates-see-all`, alvo ≥ 48 dp) ligado a `onExpandedChange`; indicadores, distribuição, origem, contagem e exportação leem `state.report.groups` inteiro; `applyFilter`/`clearFilters` recolhem a lista pelo ViewModel; manter os estados vazios/filtro vazio e o Top 5 apenas como apresentação.

**Checkpoint**: US3 testável sozinha; indicadores e distribuição coerentes com os dados filtrados.

---

## Phase 6: User Story 4 — Origem e barra fixa de exportação (P2)

**Goal**: origem e nota preservadas no fim da rolagem; exportação em barra fixa abaixo da lista, com PDF/CSV/XLSX em `ModalBottomSheet` (PDF padrão), feedback só após gerar o arquivo, todos os grupos/exemplares e 9 colunas, sem sobrepor o conteúdo.

**Independent Test**: rolar até o último cartão e a nota de origem e confirmar que ficam acima da barra; tocar em «Exportar relatório», conferir o sheet (PDF marcado), fechar sem exportar (estado preservado) e confirmar a geração; verificar que o conteúdo inclui grupos além do Top 5, filtros, resumo, nota e 9 colunas; verificar botão desabilitado em loading/erro/filtro vazio.

### Tests

- [x] T017 [US4] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt`: barra fixa `report-duplicates-export-bar` visível fora da lista com `report-duplicates-export` (altura ≥ 48 dp); botão desabilitado em carregando/erro/filtro vazio e habilitado com dados; abertura do sheet de formatos com PDF selecionado por padrão e opções CSV/XLSX; fechar sem confirmar não altera filtros/estado; confirmação gera o arquivo e só então mostra feedback; rolagem até o último cartão e origem/nota sem sobreposição da barra; `ReportExportSpec` preservado (título, slug `duplicatas-disponiveis`, 3 linhas de resumo, tabela com 9 colunas e uma linha por exemplar de todos os grupos, inclusive além do Top 5) e respeitando filtros; manter cenários de fonte 200%/1000 dp, claro/escuro.

### Implementation

- [x] T018 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt`, mover `ReportExportBottomBar` para uma barra fixa `DuplicatesExportBar` abaixo da lista: `Column` com `LazyColumn(weight(1f))` + `Surface` (`tonalElevation`, tag `report-duplicates-export-bar`) contendo `ReportExportBottomBar` com `rememberReportExportController` e tag `report-duplicates-export`; remover o item de exportação do `LazyColumn`; respeitar `safeDrawing`/`navigationBars` e o alvo de 48 dp; desabilitar conforme o estado atual (carregando, erro ou `filteredEmpty`).
- [x] T019 [US4] Preservar em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` as duas `ReportOriginNote` (`ORIGIN`/nota) dentro da rolagem antes do fim da lista e o `ReportExportSpec` de duplicatas inalterado (slug, resumo, nota, 9 colunas, todas as linhas por exemplar de todos os grupos); não alterar `ReportExport.kt`, `ReportComponents.kt` nem outras telas.

**Checkpoint**: US4 testável sozinha.

---

## Phase 7: User Story 5 — Estados, acessibilidade e preservação da 025 (P2)

**Goal**: estados, persistência, temas, acessibilidade e responsividade preservados; nenhum cálculo, filtro, dado persistido ou fluxo da 025 é removido; nenhuma alteração fora do escopo.

**Independent Test**: conferir na tela carregando, erro + «Tentar novamente», coleção vazia e filtro vazio + «Limpar filtros»; recriar o estado e confirmar filtros preservados nas mesmas chaves; conferir temas claro/escuro, fonte 200 %, compacto/tablet e alvos de toque; rodar os testes de domínio e a regressão de Duplicados/Negociação.

### Tests

- [x] T020 [US5] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/DuplicatesReportUiTest.kt` para cobrir: carregando; erro com «Tentar novamente» chamando `onRetry`; coleção vazia sem indicadores/distribuição; filtro vazio com «Limpar filtros» chamando o callback; ausência de secções/zero falso no vazio; persistência dos filtros com as mesmas chaves `report_duplicates_*`; descrições semânticas de voltar/funil/ajuda/foto; seleção de chips na cor do tema (ciano no escuro/laranja no claro) sem cor fixa.
- [x] T021 [US5] Revisar `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesViewModel.kt` e `DuplicatesScreen.kt` para manter todos os estados e mensagens atuais, as 6 dimensões e chaves do `SavedStateHandle`, nenhum estado de apresentação persistido, `heading()` nos títulos, alvos ≥ 48 dp, descrições semânticas e uso apenas de `colorScheme`/`LocalSelectionColors`. Confirmar no código que `DuplicatesReportCalculator`, `DuplicatesReport.kt` (fora dos derivados de T004), `DuplicatesFilter` (fora de `activeDimensionCount`), navegação, banco, tema global, `Vitrine3DScreen` e outras telas não foram alterados.

**Checkpoint**: US5 testável sozinha.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T022 Revisar acessibilidade e responsividade em `app/src/main/java/br/com/diecastcollector/feature/reports/DuplicatesScreen.kt` e `DuplicatesViewModel.kt`: alvos ≥ 48 dp, `heading()` nas secções, descrições de ícones/fotos, fonte 2.0 em 1 coluna, compacto (360 dp), tablet/paisagem, rolagem até o último cartão/nota acima da barra fixa, temas claro e escuro, contraste AA e seleção dos chips pela cor do tema.
- [x] T023 Ajustar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/ReportBenchmarkTest.kt` apenas se a assinatura de `DuplicatesContent`/`DuplicatesUiState` mudar (parâmetros novos com valor padrão devem evitar mudança); confirmar que os limites da 025 continuam (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms).
- [x] T024 Rodar as validações de `specs/029-duplicatas-disponiveis-ux/quickstart.md`: `DuplicatesReportTest` e `DuplicatesReportMetricsTest`; `DuplicatesReportUiTest`; `ReportBenchmarkTest` com seed; regressão de `CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest` e fluxos de Duplicados/Negociação; registrar resultados e matriz de preservação RF-01..RF-11 em `docs/validacao.md` com logs em `build-logs/`.
- [x] T025 Capturar e revisar imagens da nova tela (tema claro e escuro, fonte 1.0 e 1.3/2.0, compacto 360 dp e maior) em `build-logs/`, comparar com «Composição da coleção» e registrar em `docs/validacao.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)**: sem dependências.
- **Foundational (T002–T006)**: depende de T001; bloqueia todas as histórias.
- **US1 (T007–T010)**: depende de Foundational (T004 para derivados, T006 para estado).
- **US2 (T011–T013)**: depende de Foundational e do funil de T008.
- **US3 (T014–T016)**: depende de Foundational; integra-se a US1 (topo/resumo) e US2 (estado do sheet).
- **US4 (T017–T019)**: depende de Foundational e de US3 (T015/T016) para a lista e o Top 5.
- **US5 (T020–T021)**: depende de Foundational; pode rodar em paralelo com US2–US4.
- **Polish (T022–T025)**: depende de todas as histórias.

### Parallel Opportunities

- T002, T003, T004, T005 e T006: paralelos entre si (arquivos diferentes); T006 depende logicamente de T004 para `activeDimensionCount` já estar disponível.
- T020/T021 podem correr em paralelo com US2–US4 (mesmo `DuplicatesReportUiTest.kt` exige sequência nas edições de teste).
- T007, T011, T014 e T017 editam o mesmo `DuplicatesReportUiTest.kt`; rodar em sequência.
- T024 e T025 em sequência, após a implementação e T023.

### Dentro de cada história

- Teste antes da implementação (T007 → T008..T010; T011 → T012..T013; T014 → T015..T016; T017 → T018..T019; T020 → T021).
- História validada antes de passar à próxima.
- Nenhuma tarefa pode alterar `DuplicatesReportCalculator`/regras da 025, banco, dependências, tema global ou outras telas.

---

## Parallel Example: Foundational

```bash
# T002, T003, T004 e T005 podem rodar em paralelo (arquivos diferentes):
Task: "Adicionar strings novas em app/src/main/res/values/strings.xml"
Task: "Adicionar tags novas em DuplicatesScreen.kt"
Task: "Adicionar derivados de leitura em DuplicatesReport.kt"
Task: "Criar DuplicatesReportMetricsTest.kt"
```

---

## Implementation Strategy

### MVP First

1. T001 + T002–T006.
2. US1 completa (T007–T010): topo, resumo, linha de apoio e distribuição.
3. Parar e validar US1 com o teste de UI.

### Entrega incremental

1. Fundação pronta.
2. US1 → validar.
3. US2 → filtros no sheet.
4. US3 → cartões, Top 5 e ficha.
5. US4 → origem e barra fixa de exportação.
6. US5 → estados, persistência e preservação.
7. Polish → acessibilidade, validação, benchmark e evidências visuais.

---

## Notes

- [P] tasks = arquivos diferentes, sem dependência.
- [Story] label mapeia a tarefa para a história correspondente.
- A barra de exportação fixa não pode sobrepor a lista, o último cartão ou a nota de origem.
- Não alterar cálculos, agrupamento, ordenação ou dados persistidos; Top 5 é só visual.
- Não criar filtros novos nem ações de negociação na tela de relatório.
- Verificar os testes existentes/novos antes de considerar cada história concluída.
