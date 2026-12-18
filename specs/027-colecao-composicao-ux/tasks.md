# Tasks: Tela «Coleção por fabricante, série e escala» — UX/UI (spec 027)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/composition-ui.md](contracts/composition-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 10 da seção 3 e V.10 da constituição). Os testes existentes da 025 devem continuar verdes, adaptados apenas onde o comportamento visual mudou.

**Regra de ouro**: nenhuma tarefa pode remover filtro, agrupamento, indicador, detalhe ou capacidade de exportação da feature 025. Os cálculos, a ordenação e os dados persistidos não mudam. A normalização vale só para exibição.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec e da diretriz)

- **US1 (P1)**: Cabeçalho padrão (funil com badge + ajuda), indicadores compactos em linha e agrupamentos em linha rolável coral (RF-01, RF-03, RF-04; 4.4.1–4.4.4).
- **US2 (P1)**: Filtros em bottom sheet com badge, «Limpar filtros» e «Concluir» (RF-02; 4.4.2).
- **US3 (P1)**: Resultados em cartões com barra, Top 5/«Ver todos (N)»/«Recolher», escala Proporcional/Legível e drill-down preservado (RF-05, RF-06, RF-07; 4.4.5–4.4.7).
- **US4 (P2)**: Base de cálculo e exportação em barra fixa no rodapé, com todos os grupos (RF-09; 4.4.8).
- **US5 (P2)**: Normalização só de exibição, concordância, estados e persistência preservados (RF-08, RF-10).

---

## Phase 1: Setup

- [x] T001 Registar a linha de base em `docs/validacao.md`: resultados verdes já registados da 025 para `CompositionReportTest` (9/9) e `CompositionReportUiTest` (12/12), conforme `specs/027-colecao-composicao-ux/quickstart.md`.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as strings novas necessárias para a 027: descrição de acessibilidade do ícone de filtro, ``Concluir` do sheet, «Filtros», ``Ver todos (N)`, ``Recolher`, «Proporcional», «Legível», participação, selo «unificado», «Filtros ativos: N» e «Exportar formato». Não apagar nem renomear chaves existentes.
- [x] T003 [P] Criar em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` os tipos e tags da 027: `BarScaleMode` (`PROPORTIONAL`, `READABLE`), tags novas do contrato (`filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `scale-proportional`, `scale-legible`, `see-all`, `export-bar`), mantendo todas as tags da 025 (`LIST`, `DRILLDOWN_BACK`, `grouping()`, `group()`, `exemplar()`, `filter*()`, `metric()`).
- [x] T004 Em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionReport.kt`, adicionar `normalized: Boolean = false` a `CompositionGroup` (RF-08; `data-model.md`): `true` quando o bucket reúne mais de uma grafia do nome. Não mudar os demais campos nem a assinatura de `build`, `filter` ou `locationScope`.
- [x] T005 Em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionViewModel.kt`, adicionar a `CompositionUiState` os campos derivados `activeFilterCount` (0..6, dimensões não nulas de `CompositionFilter`), e o estado de apresentação `isFilterSheetOpen` (padrão `false`), `barScaleMode` (padrão `PROPORTIONAL`, não persistido), `expanded` (padrão `false`, não persistido), com as ações `setFilterSheetOpen`, `selectBarScale`, `setExpanded`. Preservar `grouping`, `filter` e `selectedGroupKey` no `SavedStateHandle`. Não criar estado de modal de ajuda: o botão `?` mantém `HelpTopBarAction`.

**Checkpoint**: strings, tags, campo de domínio e estado prontos; nada visual mudou ainda.

---

## Phase 3: User Story 1 — Cabeçalho, indicadores e agrupamentos (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho padrão (voltar, título, funil com badge, ajuda), os três indicadores em cartões compactos equilibrados e os seis agrupamentos em linha horizontal rolável com destaque coral.

**Independent Test**: abrir a tela com dados de amostra; ver o funil e a ajuda no topo, os três indicadores na mesma linha (e em 1 coluna com fonte 2.0) e os seis agrupamentos acessíveis por rolagem horizontal.

### Tests

- [x] T006 [US1] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt` o teste `todosOsSeisAgrupamentosFicamSelecionados` para a linha rolável, e adicionar teste dos três indicadores na mesma linha com fonte normal e em uma coluna com fonte ≥ 1.3, sem perder as tags `metric()`.

### Implementation

- [x] T007 [US1] Refatorar o cabeçalho de `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt`: `SubscreenTopBar` com voltar, título «Coleção por fabricante, série e escala» (até 2 linhas), ícone de funil (`Icons.Filled.FilterList`, 48 dp) com badge numérico `activeFilterCount > 0` (fora do `IconButton`, para não mesclar a semântica) e `HelpTopBarAction` preservado.
- [x] T008 [US1] Refatorar `Indicators` em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt`: título «Resumo» e três `MetricCard` (Modelos distintos, Exemplares, Grupos) em linha com fonte < 1.3, com cartões de altura igual e rótulo em até 2 linhas; uma coluna com fonte ≥ 1.3. Não mudar os valores nem os cálculos.
- [x] T009 [US1] Refatorar `GroupingSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt`: os seis modos em `LazyRow` de `FilterChip` com seleção coral (`colorScheme.primary`/`onPrimary`), alvo ≥ 48 dp, tags `CompositionReportTags.grouping(...)` mantidas e `selectGrouping` preservado.

**Checkpoint**: US1 testável sozinha.

---

## Phase 4: User Story 2 — Filtros em bottom sheet (P1)

**Goal**: todos os seis filtros e «Limpar filtros» ficam num `ModalBottomSheet` aberto pelo funil, com badge, seleção única aplicada na hora e botão «Concluir».

**Independent Test**: abrir o sheet, aplicar um filtro, ver o badge, limpar, fechar e reabrir mantendo a seleção.

### Tests

- [x] T010 [US2] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt` os testes de filtros para abrir o sheet pelo funil antes de escolher e adicionar caso de badge (`activeFilterCount`), «Limpar filtros», «Concluir» e estado mantido ao reabrir; preservar a cobertura de combinação de filtros, remoção e «Ver mais».

### Implementation

- [x] T011 [US2] Mover o conteúdo de `FilterSection` de `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` para um novo `CompositionFiltersSheet` dentro de `ModalBottomSheet`, com título «Filtros»/«Filtros ativos: N», as seis seções `ReportCollapsibleFilterGroup` (fabricante, série + «Sem série», escala, variante, localização, condição), «Ver mais» e tags `filter*()` preservadas.
- [x] T012 [US2] Ligar o ícone de funil ao estado `isFilterSheetOpen` e remover o bloco de filtros inline do `LazyColumn` em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt`; manter «Limpar filtros» sempre visível (contraste adequado no estado desativado) e adicionar «Concluir» (`filters-done`) para fechar o sheet.
- [x] T013 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionViewModel.kt`, garantir que `applyFilter` e `clearFilters` mantêm os critérios atuais (seleção única, `NO_SERIES`, localização com descendentes), preservam filtros/agrupamento no `SavedStateHandle` e recolhem a lista (`expanded = false`).

**Checkpoint**: US2 testável sozinha.

---

## Phase 5: User Story 3 — Resultados, Top 5, escala e drill-down (P1)

**Goal**: gráfico de barras com seletor Proporcional (padrão)/Legível, cartões de grupo compactos com nome, exemplares, modelos, percentual e barra coral, Top 5 com «Ver todos (N)»/«Recolher», drill-down e ficha preservados.

**Independent Test**: ver o Top 5; expandir e recolher; alternar a escala sem mudar textos; tocar num cartão e abrir a ficha de um exemplar; voltar e ver o estado preservado.

### Tests

- [x] T014 [US3] Atualizar/adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt` testes de UI: cartões com barra e percentual, Top 5 → «Ver todos (N)» → «Recolher» com mais de 5 grupos, escala Proporcional selecionada ao abrir e troca para Legível sem mudar valores exibidos, recolher ao trocar agrupamento ou filtrar, drill-down e ficha preservados, e conteúdo de `compositionExportSpec` com todos os grupos (não truncado pelo Top 5). Cobrir também: abrir um grupo com a lista recolhida no Top 5 e, após abrir e voltar da ficha, o drill-down do mesmo grupo continua visível.
- [x] T015 [US3] Refatorar `ChartSection` e adicionar o seletor de escala em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt`: `FilterChip` «Proporcional»/«Legível» com coral, `barScaleMode` do ViewModel, `HorizontalBarChart` sem mudar `ReportBar` nem percentuais.
- [x] T016 [US3] Refatorar `GroupRow` em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` para cartão compacto com nome, participação percentual em destaque, «N exemplares · N modelos» (plurais atuais), barra coral (`reportBarFraction(exemplars, maiorGrupo, legible)`) e selo discreto «unificado» quando `group.normalized`; o toque no cartão continua abrindo o drill-down (barra sem ação própria).
- [x] T017 [US3] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` o corte visual do Top 5 com botão `see-all` («Ver todos (N)»/«Recolher») quando `report.groups.size > 5`, usando `expanded` do ViewModel; gráfico, indicadores, drill-down e exportação continuam lendo `state.report.groups` inteiro.
- [x] T018 [US3] Preservar em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` o `DrillDownSection`, o `ExemplarRow` e a abertura da ficha; manter `selectedGroupKey` no `SavedStateHandle`, `DRILLDOWN_BACK` e as tags `exemplar()`, sem mesclar a semântica do cartão. Garantir que o drill-down não depende de `expanded`: o grupo aberto continua visível mesmo fora dos 5 primeiros.

**Checkpoint**: US3 testável sozinha; totais, percentuais e barras coerentes com o resumo.

---

## Phase 6: User Story 4 — Base de cálculo e exportação em barra fixa (P2)

**Goal**: base de cálculo e resumo de filtros visíveis no fim da rolagem; barra fixa de exportação abaixo da lista, com PDF/CSV/XLSX e feedback só após gerar o arquivo, sem cobrir o conteúdo.

**Independent Test**: rolar até o fim e ver o último item e a base; trocar formato e exportar; conferir que o arquivo contém todos os grupos.

### Tests

- [x] T019 [US4] Atualizar/adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt` testes de UI: barra de exportação visível (`export-bar`), feedback só após gerar, rolagem até o último item sem sobreposição e exportação com todos os grupos mesmo com Top 5 ativo; manter o teste de fonte 200%/1000 dp.

### Implementation

- [x] T020 [US4] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` o layout `Column` com `LazyColumn(weight(1f))` + `CompositionExportBar` fixa abaixo da lista (modelada na `ExportBottomBar` da 026, sem alterar `SpendingScreen.kt`), reutilizando `ReportExportPanel(compactFormatLabel = ...)` e `rememberReportExportController`, com `navigationBars`/`safeDrawing` respeitados e `testTag(EXPORT_BAR)`.
- [x] T021 [US4] Manter em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` o `ReportOriginNote` dentro da rolagem, antes do fim (`compositionOriginBase` + resumo de filtros), e preservar `compositionExportSpec` com resumo (base, filtros, agrupamento, totais) e tabela completa (grupo, modelos, exemplares, percentual), lendo sempre `state.report.groups`.

**Checkpoint**: US4 testável sozinha.

---

## Phase 7: User Story 5 — Normalização só de exibição e regras preservadas (P2)

**Goal**: nomes equivalentes (caixa, acentos, espaços; série sem prefixo `HW `) agrupam-se só na exibição, em todos os seis modos, sem mudar dados persistidos nem filtros; cálculos e ordem continuam iguais.

**Independent Test**: rodar `CompositionReportTest` e conferir na tela que `Hot Wheels`/`hotwheels` e `HW Race Day`/`Race Day` aparecem juntos com selo «unificado», e que os nomes originais continuam nos detalhes e nas opções de filtro.

### Tests

- [x] T022 [P] [US5] Atualizar/ampliar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/CompositionReportTest.kt`: normalização de fabricante (`Hot Wheels`/`hotwheels`) e de série (`HW Race Day`/`Race Day`) nos agrupamentos simples e combinados, soma de modelos/exemplares no bucket, `normalized = true`, nomes originais intocados, e nomes parecidos não equivalentes (`hotweels`) permanecem separados; manter os testes atuais (ajustados só às novas chaves, se necessário).
- [x] T023 [US5] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt` o caso de fabricantes com grafias diferentes: passar a verificar a unificação só de exibição (um só grupo com «unificado»), as duas opções originais no filtro e os nomes originais no drill-down; manter plurais/singular na origem, gráfico e cartões.

### Implementation

- [x] T024 [US5] Implementar em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/CompositionReport.kt` a agregação por chave normalizada (reutilizando `SpendingNameNormalizer.manufacturerKey`/`seriesKey`/`stripSeriesPrefix`), com chave `manufacturer:<chave>`/`series:<chave>`/`scale:<escala>` e combinações por `|`, `series:__no_series__` para «Sem série», rótulo canônico (mais frequente; empate prefere maiúsculas e espaços) e `normalized`; métricas, percentuais, ordenação e filtros por id inalterados.
- [x] T025 [US5] Manter em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` os estados de carregamento, erro + tentar, coleção vazia e filtro vazio + limpar filtros, e o resumo de filtros/opções com rótulos originais; não alterar `CompositionOptionsBuilder` nem o `filter` do domínio.

**Checkpoint**: US5 testável sozinha; cálculos conferidos com a suíte de domínio.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T026 Revisar acessibilidade e responsividade em `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` e `CompositionViewModel.kt`: alvos ≥ 48 dp, `heading()` nos títulos, descrições dos ícones (funil, voltar, ajuda), fonte 2.0 numa coluna, 360 dp e largura maior, sem corte nem sobreposição; cores só do `colorScheme`.
- [x] T027 Rodar as validações de `specs/027-colecao-composicao-ux/quickstart.md`: `CompositionReportTest`, `CompositionReportUiTest`, `ReportBenchmarkTest` (com seed) e regressão dos outros relatórios UI; registar em `docs/validacao.md` com a matriz de preservação e os logs em `build-logs/`.
- [x] T028 Capturar e revisar imagens da nova tela (tema claro e escuro, fonte 1.0 e 1.3, compacto e maior) em `build-logs/`, confirmar a referência visual e registar no `docs/validacao.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)**: sem dependências.
- **Foundational (T002–T005)**: depende de T001; bloqueia todas as histórias.
- **US1 (T006–T009)**: depende de Foundational.
- **US2 (T010–T013)**: depende de Foundational e do cabeçalho de T007 (ícone de funil).
- **US3 (T014–T018)**: depende de Foundational; integra-se a T008/T009 para o layout base.
- **US4 (T019–T021)**: depende de Foundational e de US3 (T016/T017) para a lista com Top 5.
- **US5 (T022–T025)**: depende de Foundational; pode rodar em paralelo com US2–US4.
- **Polish (T026–T028)**: depende de todas as histórias.

### Parallel Opportunities

- T002 e T003: paralelos (arquivos diferentes).
- T004 e T005: paralelos (domínio e ViewModel).
- T022 (`CompositionReportTest.kt`) pode rodar em paralelo com US2, US3 e US4.
- T026–T028 em sequência, após a implementação.

### Dentro de cada história

- Teste antes da implementação (T006 → T007..T009; T010 → T011..T013; T014 → T015..T018; T019 → T020..T021; T022 → T024..T025).
- História validada antes de passar à próxima.

---

## Implementation Strategy

### MVP First

1. T001 + T002–T005.
2. US1 completa (T006–T009): cabeçalho, resumo e agrupamentos.
3. Parar e validar US1 com o teste de UI.

### Entrega incremental

1. Fundação pronta.
2. US1 → validar.
3. US2 → filtros no sheet.
4. US3 → cartões, Top 5 e escala.
5. US4 → base e barra de exportação.
6. US5 → normalização só de exibição e regras.
7. Polish → acessibilidade, validação, evidências.
