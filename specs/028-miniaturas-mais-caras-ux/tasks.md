# Tasks: Tela «Miniaturas mais caras» — UX/UI (spec 028)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/ranking-ui.md](contracts/ranking-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 9 da seção 3 e V.10 da constituição). Os testes existentes da 025 devem continuar verdes, adaptados apenas onde o comportamento visual mudou.

**Regra de ouro**: nenhuma tarefa pode remover filtro, indicador, campo do cartão, estado ou capacidade de exportação da feature 025. Cálculos, ordenação, desempate e dados persistidos não mudam. Top 5 é só apresentação.

**Base visual**: tela «Composição da coleção» (feature 027).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec)

- **US1 (P1)**: Cabeçalho padrão (título em 1 linha sem subtítulo, funil com badge e ajuda), indicadores compactos e duas linhas de chips — «Base de valor» e «Ordem» (RF-01, RF-03, RF-04, RF-05; 4.4.1, 4.4.3, 4.4.4).
- **US2 (P1)**: Filtros em bottom sheet com badge, período, faixa de valor, «Limpar filtros» e «Concluir» (RF-02; 4.4.2).
- **US3 (P1)**: Ranking em cartões com posição, todos os campos preservados, Top 5/«Ver todos (N)»/«Recolher» e ficha do exemplar (RF-05, RF-06, RF-07, RF-08; 4.4.5, 4.4.6).
- **US4 (P2)**: Origem e exportação em barra fixa abaixo da lista, formatos em sheet, todos os itens exportados (RF-09, RF-13; 4.4.7).
- **US5 (P2)**: Estados, persistência de estado, temas, acessibilidade e responsividade preservados (RF-10, RF-11, RF-12).

---

## Phase 1: Setup

- [X] T001 Registar a linha de base em `docs/validacao.md`: resultados atuais de `PriceRankingReportTest`, `PriceRankingReportUiTest` e da regressão dos relatórios, conforme `specs/028-miniaturas-mais-caras-ux/quickstart.md`.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [X] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as strings novas necessárias para a 028 (contador de filtros ativos, descrição do ícone de funil, «Concluir» do sheet se não existir chave reutilizável, «Ver todos (N)»/«Recolher» do relatório se não houver chave genérica). Reutilizar strings existentes (`report_filter_title`, `report_clear_filters`, títulos de período/valor, rótulos de base/ordem). Não apagar nem renomear chaves existentes.
- [X] T003 [P] Atualizar em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt` o objeto `PriceRankingTags`: manter todas as tags da 025 (`LIST`, `ORDER`, `ORIGIN`, `base()`, `item()`, `filterOption()`, `filterHeader()`, `filterShowMore()`, `metric()`) e adicionar as novas do contrato (`filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `order(DESC|ASC)`, `see-all`, `export-bar`).
- [X] T004 [P] Extrair o fade + seta das bordas de `app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt` para um novo `HorizontalScrollHintBox` em `core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/HorizontalScrollHintBox.kt`, com a mesma geometria e comportamento (fade 88 dp, gradientes com a cor de fundo, `ChevronLeft`/`ChevronRight`, descrição acessível configurável e tag opcional), e passar `CompositionScreen.kt` a usá-lo sem mudar comportamento nem tags da 027.
- [X] T005 Em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingViewModel.kt`, adicionar a `PriceRankingUiState`: `activeFilterCount: Int = filter.activeDimensionCount` (0..8, usando `PriceRankingFilter.activeDimensionCount`: cada dimensão não nula vale 1 — fabricante, série, escala, variante, localização, condição — mais 1 se período tem `fromDate` ou `toDate` e 1 se faixa tem `minValueCents` ou `maxValueCents`), `isFilterSheetOpen: Boolean = false` e `expanded: Boolean = false` (não persistidos). Adicionar as ações `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)` e `selectOrder(PriceSortOrder)`; manter `toggleOrder()` invertendo a ordem. Fazer `selectBase`, `selectOrder`/`toggleOrder`, `applyFilter` e `clearFilters` recolherem a lista (`expanded = false`). Preservar base, ordem, filtros e textos no `SavedStateHandle` com as mesmas chaves `report_priciest_*`.
- [X] T006 [P] Criar o teste unitário de `PriceRankingFilter.activeDimensionCount` (0..8) em `app/src/test/java/br/com/diecastcollector/feature/reports/PriceRankingFilterCountTest.kt`: filtro vazio = 0; 6 dimensões de exemplar = 6; período conta 1 com só `fromDate` ou só `toDate`; faixa conta 1 com só `minValueCents` ou só `maxValueCents`; todas juntas = 8.

**Checkpoint**: strings, tags, helper compartilhado e estado de apresentação prontos; a tela ainda não mudou visualmente.

---

## Phase 3: User Story 1 — Cabeçalho, indicadores e linhas de chips (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho padrão (voltar, título «Miniaturas mais caras» em 1 linha sem subtítulo, funil com badge e ajuda), os três indicadores em cartões compactos equilibrados e as duas linhas de chips — «Base de valor» e «Ordem» — na cor de seleção do tema, com fade + seta quando houver itens escondidos.

**Independent Test**: abrir a tela com dados de amostra; ver o título em 1 linha, o funil e a ajuda no topo; os três indicadores na mesma linha (e em 1 coluna com fonte ≥ 1.3); trocar base e ordem pelos chips e ver a seleção atualizada na cor do tema.

### Tests

- [X] T007 [US1] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt`: título «Miniaturas mais caras» em 1 linha sem subtítulo e sem «…» (também em 360 dp e com fonte 1.3/2.0, onde o título pode ocupar 2 linhas); funil presente; indicadores em 3 cartões na mesma linha com fonte normal e em 1 coluna com fonte ≥ 1.3; «Base de valor» e «Ordem» em linhas separadas de chips com as tags `base()`, `order()` e estado selecionado; troca de base/ordem reflete na seleção; `CompositionReportUiTest` continua verde após a extração do helper (T004).

### Implementation

- [X] T008 [US1] Refatorar o topo de `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`: `SubscreenTopBar` com título `report_priciest_title`, sem subtítulo, `fitTitle = true` e `titleMaxLines = 1` (com `fontScale >= 1.3f`, `titleMaxLines = 2` para não cortar em fonte ampliada), ícone de funil (`Icons.Outlined.FilterList`, 48 dp) com badge numérico `activeFilterCount > 0` fora do `IconButton` (como na 027) e `HelpTopBarAction` preservado; ligar o funil a `onFilterSheetOpenChange`.
- [X] T009 [US1] Refatorar `Indicators` em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`: título com `ReportSectionTitle`, três `MetricCard` em linha quando `fontScale < 1.3f` (mesma altura, rótulo até 2 linhas) e 1 coluna quando `fontScale >= 1.3f`; mesmos valores, cálculos e tags `metric()`.
- [X] T010 [US1] Refatorar `BaseSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`: título `ReportSectionTitle` «Base de valor» + `HorizontalScrollHintBox` com `LazyRow` de `FilterChip` (`Valor estimado` padrão, `Valor pago`), alvo ≥ 48 dp, tags `base()` mantidas; usar `LocalSelectionColors` do tema (sem sobrescrever cores), com forma e peso diferentes no selecionado.
- [X] T011 [US1] Refatorar `OrderSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`: título «Ordem» + `HorizontalScrollHintBox` com `LazyRow` de dois `FilterChip` (`Maior → menor`, `Menor → maior`) chamando `onSelectOrder`, tags `order(DESC)`/`order(ASC)` (mantendo a tag `ORDER` no contêiner), mesmo visual de seleção; remover o `TextButton` de alternância da tela.

**Checkpoint**: US1 testável sozinha.

---

## Phase 4: User Story 2 — Filtros em bottom sheet (P1)

**Goal**: todas as 8 dimensões (fabricante, série + «Sem série», escala, variante, localização, condição, período pela data da base, faixa de valor da base) e «Limpar filtros» ficam num `ModalBottomSheet` aberto pelo funil, com badge, aplicação imediata, validação e «Concluir».

**Independent Test**: abrir o sheet, aplicar um filtro, ver o badge; digitar período/faixa e ver o erro de validação; limpar, fechar e reabrir mantendo seleções e textos.

### Tests

- [X] T012 [US2] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt` os testes de filtros para abrir o sheet pelo funil antes de escolher, e adicionar casos de: badge (`activeFilterCount` de 0 a 8), «Limpar filtros», «Concluir», seleção e textos preservados ao recolher/reabrir o sheet; manter cobertura de combinação de filtros, remoção, «Ver mais» (mais de 20 opções), período e faixa com validação (data inválida, período invertido, valor inválido, faixa invertida).

### Implementation

- [X] T013 [US2] Mover o conteúdo de `FilterSection` de `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt` para um novo `PriceRankingFiltersSheet` dentro de `ModalBottomSheet` (`FILTER_SHEET`), com título «Filtros», contador de ativos, as 6 seções `ReportCollapsibleFilterGroup`, as seções «Período» e «Faixa de valor» com `ReportCollapsibleFilterHeader` + `OutlinedTextField` (rótulos e validações atuais), texto de erro (`filterErrorRes`) dentro do sheet, «Limpar filtros» sempre visível (contraste adequado no estado desativado) e «Concluir» (`FILTERS_DONE`); preservar tags `filterHeader()`, `filterOption()` e `filterShowMore()`.
- [X] T014 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`, ligar o funil ao estado `isFilterSheetOpen` (ViewModel) com abertura/fechamento do sheet, remover o bloco de filtros inline do `LazyColumn`, manter as seções expandidas em `rememberSaveable` local da tela e preservar os callbacks atuais (`onFilterChange`, `onClearFilters`, `onFromDateChange`, `onToDateChange`, `onMinValueChange`, `onMaxValueChange`).
- [X] T015 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingViewModel.kt`, garantir que `applyFilter`, `clearFilters` e os updates de data/valor mantêm exatamente as regras atuais (seleção única, `NO_SERIES`, validação e erro), preservam filtros e textos no `SavedStateHandle` e recolhem a lista (`expanded = false`); nada de estado de sheet ou expansão no `SavedStateHandle`.

**Checkpoint**: US2 testável sozinha.

---

## Phase 5: User Story 3 — Ranking, Top 5 e ficha do exemplar (P1)

**Goal**: ranking em cartões reorganizados com posição (`1º`, `2º`…), foto, modelo em destaque, valor da base identificado e todos os campos atuais; Top 5 visual com «Ver todos (N)»/«Recolher»; toque no cartão abre a ficha do exemplar e preserva o estado ao voltar.

**Independent Test**: ver o Top 5, expandir e recolher; conferir todos os campos do cartão e a posição; tocar num cartão, abrir a ficha e voltar; confirmar que trocar base, ordem ou filtro recolhe a lista.

### Tests

- [X] T016 [US3] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt`: posição no ranking (`1º`, `2º`…) e todos os campos atuais exibidos (foto com descrição, modelo, fabricante, série/«Sem série», variante, código, valor da base com rótulo da base ativa, data de referência, fonte quando estimado, pago, estimado, diferença quando existir, marca de saída); Top 5 → «Ver todos (N)» → «Recolher» com mais de 5 itens; recolher ao trocar base, trocar ordem, aplicar filtro e limpar filtro; indicadores, contagem e `priceRankingExportSpec` com todos os itens (não truncados pelo Top 5); cartão abre a ficha e o retorno preserva base, ordem, filtros e posição da lista.

### Implementation

- [X] T017 [US3] Refatorar `PriceRankingRow` em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`: receber `position: Int` (1-based) e exibir posição (`1º`, `2º`…) junto à foto `ItemThumbnail` (mesma descrição `report_priciest_photo_desc`), modelo em destaque, linha do valor da base (`report_priciest_base_value`, rótulo da base ativa) e todos os campos atuais de fabricante/série/variante/código/data/fonte/pago/estimado/diferença/saída; cartão inteiro continua abrindo a ficha, com `heading()` no título do item; tag `item(id)` preservada.
- [X] T018 [US3] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt` o corte visual do Top 5 (primeiros 5 itens quando `expanded == false` e `items.size > 5`) com botão `seeAll()` («Ver todos (N)»/«Recolher») usando `expanded` do ViewModel; indicadores, origem, contagem e exportação continuam lendo `state.report.items` inteiro.
- [X] T019 [US3] Preservar em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt` a abertura da ficha (`onOpenExemplar`, rota existente `ExemplarDetail`) e todos os estados/notas atuais (aviso «Estimativa do colecionador — não é preço de mercado.», contagem de exemplares sem valor na base, `ReportStateMessage` de vazio por filtro com «Limpar filtros»); nenhum cálculo, desempate ou ordenação alterado.

**Checkpoint**: US3 testável sozinha; indicadores e cartões coerentes com a base ativa.

---

## Phase 6: User Story 4 — Origem e barra fixa de exportação (P2)

**Goal**: origem e base ativa visíveis no fim da rolagem; barra fixa abaixo da lista com «Exportar relatório»; formatos PDF/CSV/XLSX em `ModalBottomSheet` (PDF padrão); feedback só após gerar o arquivo; exportação sempre com todos os itens; a barra não cobre o último cartão.

**Independent Test**: rolar até o fim e ver o último cartão inteiramente acima da barra; tocar em «Exportar relatório», conferir o sheet (PDF marcado), continuar e ver o feedback; confirmar 10 colunas e todos os itens no conteúdo exportado.

### Tests

- [X] T020 [US4] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt`: barra fixa visível (`EXPORT_BAR`), abertura do sheet de formatos com PDF marcado por padrão, fechar sem exportar mantém filtros/base/ordem, confirmação gera o arquivo e só então mostra feedback; rolagem até o último cartão sem sobreposição da barra; exportação com todos os itens em PDF/CSV/XLSX (mesmo com Top 5 recolhido) e colunas/resumo preservados; manter o teste de fonte 200%/1000 dp.

### Implementation

- [X] T021 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`, mover `ReportExportBottomBar` para uma barra fixa `PriceRankingExportBar` abaixo da lista: `Column` com `LazyColumn(weight(1f))` + `Surface` (`tonalElevation`, `testTag(EXPORT_BAR)`) contendo `ReportExportBottomBar` com `rememberReportExportController`; remover o item «export» do `LazyColumn`; respeitar `safeDrawing`/`navigationBars` e o alvo de 48 dp do botão.
- [X] T022 [US4] Manter em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt` o `OriginSection` dentro da rolagem (antes do espaço final da lista) e o `priceRankingExportSpec` inalterado (10 colunas, resumo com base ativa, contagem de sem valor e aviso de estimativa quando a base é «Valor estimado»), sempre lendo `state.report.items` inteiro.
- [X] T023 [US4] Verificar no código e na regressão que a RF-13 já está atendida nos demais relatórios (`CompositionScreen`, `SpendingScreen`, `DuplicatesScreen`, `ValuationScreen`, `CompletionScreen` usam `ReportExportBottomBar` a partir de `app/src/main/java/br/com/diecastcollector/feature/reports/ReportExport.kt`); nenhuma alteração noutras telas. Rodar os testes de exportação dos relatórios como regressão.

**Checkpoint**: US4 testável sozinha.

---

## Phase 7: User Story 5 — Estados, persistência e regras preservadas (P2)

**Goal**: estados de carregamento, erro, coleção vazia, filtro vazio, notas e persistência continuam iguais; nenhum dado persistido, cálculo ou ordenação muda; nenhum recurso da 025 é removido.

**Independent Test**: rodar `PriceRankingReportTest` e conferir na tela os estados e a persistência de base, ordem, filtros e textos após recriar a tela.

### Tests

- [X] T024 [P] [US5] Garantir em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/PriceRankingReportTest.kt` a suíte atual verde (base estimado/pago, ordenação e desempate, filtros, período/faixa, valores ausentes sem virar zero, zero válido, saídas); nenhuma regra alterada.
- [X] T025 [US5] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt` para cobrir estados (carregando, erro + tentar, coleção vazia, filtro vazio + limpar filtros), valores ausentes como texto de ausência (nunca R$ 0,00) e preservação de base, ordem, filtros e textos na recriação do estado; continuar cobrindo o retorno da ficha sem perder estado.

### Implementation

- [X] T026 [US5] Revisar `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingViewModel.kt` e `PriceRankingScreen.kt` para manter todos os estados/notas atuais (carregando, erro + tentar, vazia, filtro vazio + limpar, erro de filtro, aviso de estimativa, contagem de sem valor), as mesmas chaves do `SavedStateHandle` e nenhum estado de apresentação persistido; usar apenas `colorScheme`/`LocalSelectionColors` (sem cores fixas) e manter descrições semânticas (`HelpTopBarAction`, voltar, funil, foto).

**Checkpoint**: US5 testável sozinha.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [X] T027 Revisar acessibilidade e responsividade em `app/src/main/java/br/com/diecastcollector/feature/reports/PriceRankingScreen.kt`, `PriceRankingViewModel.kt` e `HorizontalScrollHintBox.kt`: alvos ≥ 48 dp, `heading()` nos títulos, descrições das setas de rolagem e ícones, fonte 2.0 numa coluna, compacto (360 dp) e largura maior, linhas de chips roláveis com fade + seta, sem corte nem sobreposição, temas claro e escuro.
- [X] T028 Rodar as validações de `specs/028-miniaturas-mais-caras-ux/quickstart.md`: `PriceRankingReportTest`, `PriceRankingReportUiTest`, `ReportBenchmarkTest` (com seed) e regressão dos demais relatórios (`CompositionReportUiTest`, `SpendingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest`); registrar em `docs/validacao.md` com a matriz de preservação e logs em `build-logs/`.
- [X] T029 Capturar e revisar imagens da nova tela (tema claro e escuro, fonte 1.0 e 1.3, compacto e maior) em `build-logs/`, comparar com «Composição da coleção» e registrar em `docs/validacao.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)**: sem dependências.
- **Foundational (T002–T006)**: depende de T001; bloqueia todas as histórias.
- **US1 (T007–T011)**: depende de Foundational (T004 para as linhas de chips, T005 para o estado/ordem).
- **US2 (T012–T015)**: depende de Foundational e do funil de T008.
- **US3 (T016–T019)**: depende de Foundational; integra-se a US1 (topo e chips) e US2 (estado do sheet).
- **US4 (T020–T023)**: depende de Foundational e de US3 (T017/T018) para a lista e o Top 5.
- **US5 (T024–T026)**: depende de Foundational; pode rodar em paralelo com US2–US4.
- **Polish (T027–T029)**: depende de todas as histórias.

### Parallel Opportunities

- T002, T003 e T004: paralelos (arquivos diferentes).
- T024 (`PriceRankingReportTest.kt`) pode rodar em paralelo com US2–US4.
- T007 e T012/T016/T020/T025 editam o mesmo `PriceRankingReportUiTest.kt`; rodar em sequência.
- T027–T029 em sequência, após a implementação.

### Dentro de cada história

- Teste antes da implementação (T007 → T008..T011; T012 → T013..T015; T016 → T017..T019; T020 → T021..T022; T025 → T026).
- História validada antes de passar à próxima.

---

## Parallel Example: Foundational

```bash
# T002, T003 e T004 podem rodar em paralelo (arquivos diferentes):
Task: "Adicionar strings novas em app/src/main/res/values/strings.xml"
Task: "Adicionar tags novas em PriceRankingScreen.kt"
Task: "Extrair HorizontalScrollHintBox em core/ui/.../components/HorizontalScrollHintBox.kt e usá-lo em CompositionScreen.kt"
```

---

## Implementation Strategy

### MVP First

1. T001 + T002–T006.
2. US1 completa (T007–T011): topo, indicadores, base de valor e ordem.
3. Parar e validar US1 com o teste de UI.

### Entrega incremental

1. Fundação pronta.
2. US1 → validar.
3. US2 → filtros no sheet.
4. US3 → cartões, posição e Top 5.
5. US4 → origem e barra fixa de exportação.
6. US5 → estados, persistência e regras preservadas.
7. Polish → acessibilidade, validação, evidências.

---

## Notes

- [P] tasks = arquivos diferentes, sem dependência.
- [Story] label mapeia a tarefa para a história correspondente.
- A barra de exportação fixa não pode sobrepor a lista.
- Não alterar cálculos, ordenação ou dados persistidos; Top 5 é só visual.
- Verificar testes falhando antes de implementar a tarefa correspondente.
