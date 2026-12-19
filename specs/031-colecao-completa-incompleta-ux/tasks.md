# Tasks: Tela «Coleção completa versus incompleta» — UX/UI (spec 031)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/completion-ui.md](contracts/completion-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 11 e constituição V.1/V.10). Os testes de domínio da 025 (`CompletionReportTest.kt`) ficam **intactos**; o que muda são apenas os passos de interação da UI que acompanham a nova apresentação.

**Regra de ouro**: nenhuma tarefa pode remover filtro, indicador, campo do cartão, estado ou capacidade de exportação da feature 025. Classificação, percentual da coleção, faltantes, ordenação, contadores de resumo, séries sem definição e colunas exportadas não mudam. «Completude geral» e totais de exemplares são só apresentação. Sem agrupamentos, filtros de faixa ou Top N novos.

**Base visual**: tela «Composição da coleção» (027); padrões de 026/029/030.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec)

- **US1 (P1)**: Cabeçalho padrão (título sem subtítulo — removido após revisão visual —, funil com badge 0/1 e ajuda), Resumo com os 4 contadores + «Coleções analisadas» + totais de exemplares em grade adaptativa, bloco «Completude geral» e ordenação em chips (RF-01, RF-03, RF-05; RF-12 em parte).
- **US2 (P1)**: Filtro de situação em `ModalBottomSheet`, com badge, «Limpar filtros», «Concluir» e aplicação imediata (RF-02, RF-04 ausente por não existir).
- **US3 (P1)**: Listagem em cartões expansíveis com nome, situação textual, percentual, X de Y exemplares, barra real, faltantes, listas atuais e «Abrir coleção» sempre visível; seção de séries sem definição recolhível; acessibilidade das barras (RF-06, RF-07, RF-08; RF-12).
- **US4 (P2)**: Origem/nota na rolagem e exportação em barra fixa abaixo da lista, formatos em sheet e conteúdo completo preservado (RF-09, RF-10).
- **US5 (P2)**: Estados, persistência, tema, acessibilidade, responsividade, documentação e regressão (RF-11, RF-12, RF-13).

---

## Phase 1: Setup

- [x] T001 Registar a linha de base em `docs/validacao.md` e `build-logs/`: resultados atuais de `CompletionReportTest` e `CompletionReportUiTest`, conforme `specs/031-colecao-completa-incompleta-ux/quickstart.md`. Guardar o mesmo seed/dados para a comparação de regressão.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as chaves novas necessárias (`report_completion_header_title` «Completude», descrição do funil/badge, `filters_done` «Concluir», `metric_total` «Coleções analisadas», `metric_expected` «Exemplares esperados», `metric_acquired` «Exemplares adquiridos», `overall_title` «Completude geral», legenda da base, `bar_desc`/`bar_desc_none`, `card_units` «%1$d de %2$d exemplares», `card_missing`, `expand`/`collapse`, `series_toggle`). Reutilizar chaves existentes quando o texto for igual (`report_filter_title`, `report_clear_filters`, `help_expand`/`help_collapse`); não apagar nem renomear chaves atuais.
- [x] T003 Em `app/src/main/java/br/com/diecastcollector/feature/reports/CompletionViewModel.kt`, adicionar ao `CompletionUiState` (todos com padrão) `activeFilterCount = if (statusFilter != null) 1 else 0`, `isFilterSheetOpen = false`, `expandedCollections: Set<String> = emptySet()`, `seriesExpanded = false`, além dos derivados de exibição calculados uma vez por emissão a partir das coleções **não filtradas** (reutilizar o `report` quando `statusFilter == null`; senão `CompletionReportCalculator.build(source, statusFilter = null, order = currentOrder)`): `totalKnown` (soma de `known`), `totalOwned` (soma de `owned`) e `overallPercent` (só coleções `COMPLETA`/`INCOMPLETA`: `(ownedSum × 100) / knownSum`, inteiro para baixo; `null` se `knownSum ≤ 0`). Criar `Presentation` em `MutableStateFlow` combinado no `state`; adicionar `setFilterSheetOpen(Boolean)`, `toggleCollectionExpanded(String)`, `setSeriesExpanded(Boolean)`; `selectStatusFilter`, `clearFilters` e `selectOrder` recolhem `expandedCollections`. Manter as mesmas chaves do `SavedStateHandle` (`report_completion_status`/`report_completion_order`), `retry` e demais ações. Não alterar `CompletionReport.kt` nem `CompletionReportCalculator`.

**Checkpoint**: strings e estado de apresentação prontos; a tela ainda não mudou visualmente; `CompletionReportTest` continua verde sem alteração.

---

## Phase 3: User Story 1 — Cabeçalho, Resumo, Completude geral e ordenação (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho padrão (voltar, título em até 2 linhas sem subtítulo, funil com badge e ajuda), o Resumo em cartões compactos com os contadores atuais e totais derivados, o bloco «Completude geral» com base explícita e os dois chips de ordenação.

**Independent Test**: abrir a tela com dados de amostra; ver título sem corte e sem subtítulo, funil e ajuda; 7 cartões com valores corretos; contadores iguais com e sem filtro; «Completude geral» calculada por soma (não média) e «—» sem base; grade 3 colunas com fonte normal e 1/2 colunas com fonte ≥ 1,3; trocar a ordem pelos chips e ver a lista atualizada.

### Tests

- [x] T004 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/reports/CompletionBarTest.kt` para os helpers internos: `completionOverallPercent` (soma de `owned` ÷ soma de `known` das coleções `COMPLETA`/`INCOMPLETA`, inteiro para baixo; exclui `SEM_DEFINICAO` e `DADOS_INSUFICIENTES`; `null` sem base; 0% e 100%); `completionBarFraction` (`null` → sem barra; 0/25/50/75/100 → fração correspondente); `completionBarDescription` («Nome, situação, P% de completude, X de Y exemplares» e «completude não calculável»).
- [x] T005 [US1] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompletionReportUiTest.kt`: título curto «Completude» em 1 linha, sem «…» e sem subtítulo, funil e ajuda presentes; nome completo mantido na exportação (360 dp e fontes 1.0/1.3/2.0); badge ausente sem filtro; os 7 `metric(...)` (`total`, `complete`, `incomplete`, `undefined`, `insufficient`, `expected`, `acquired`) presentes e corretos; resumo não muda com filtro; bloco `overall` com percentual, legenda da base e barra (e «—» sem barra quando não há coleções completas/incompletas); grade 3 colunas com fonte normal e 1 coluna em 360 dp/1.3 e 2 colunas em 1000 dp/1.3; chips `order(ALPHABETICAL)`/`order(PERCENT)` com seleção e troca refletida na lista.

### Implementation

- [x] T006 [US1] Refatorar o topo e a raiz de `app/src/main/java/br/com/diecastcollector/feature/reports/CompletionScreen.kt`: `SubscreenTopBar` com `report_completion_header_title` («Completude», 1 linha, sem subtítulo), `titleMaxLines = 1`, `fitTitle = true`; ações com funil (`Icons.Outlined.FilterList`, tag `filters-button`, descrição acessível, badge `filters-badge` visível só se `activeFilterCount > 0`) e `HelpTopBarAction`; callbacks opcionais `onOpenFilters`/`onCloseFilters` em `CompletionContent` (com padrão) ligados ao ViewModel em `CompletionScreen`; aplicar largura útil máxima de 720 dp centralizada ao corpo na classe média/expandida, mantendo topo e futuro rodapé na largura da tela.
- [x] T007 [US1] Em `CompletionScreen.kt`, criar os helpers internos `completionOverallPercent`, `completionBarFraction` e `completionBarDescription` e reescrever `CompletionIndicators`: título «Resumo» (`heading()`), 7 `MetricCard` (valor primeiro, `valueFirst = true`) com tags `metric(...)`, colunas `when { fontScale >= 1.3f && LocalWindowSizeClass.current.isMediumOrWider -> 2; fontScale >= 1.3f -> 1; else -> 3 }`, linhas com `Spacer` para completar; bloco «Completude geral» (tag `overall`) com percentual em destaque (tag `overall-percent`), `ProgressBar(8.dp)` só quando `overallPercent != null` e legenda `report_completion_overall_base`; usar `state.totalKnown`, `state.totalOwned` e `state.overallPercent`; sem cálculos novos no domínio.
- [x] T008 [US1] Refatorar `CompletionOrderSection` em `CompletionScreen.kt`: título «Ordenar por» (`report_completion_order_label`), `HorizontalScrollHintBox` com `Row` de `FilterChip`s e `LocalSelectionColors` do tema; preservar tags `order(...)`, seleção e comportamento de `selectOrder`.

**Checkpoint**: US1 testável e utilizável sozinha.

---

## Phase 4: User Story 2 — Filtro de situação em Bottom Sheet (P1)

**Goal**: o filtro de situação fica em um `ModalBottomSheet` aberto pelo funil, com badge, «Limpar filtros», «Concluir» e aplicação imediata.

**Independent Test**: abrir o funil, aplicar/desmarcar situação, usar «Limpar filtros» e «Concluir»; conferir badge, lista, estado de filtro vazio e persistência ao recriar o estado.

### Tests

- [x] T009 [US2] Atualizar/ampliar `CompletionReportUiTest.kt`: funil abre o sheet (`filters-sheet`) com «Todos» + 4 situações; seleção única aplica imediatamente e recolhe cartões expandidos; badge aparece com 1 filtro e some ao limpar; «Limpar filtros» limpa e desativa; «Concluir» fecha mantendo o filtro; filtro e ordem sobrevivem à recriação do estado (`SavedStateHandle`); sem filtros novos (não há Fabricante/Série/Escala/Faixa).

### Implementation

- [x] T010 [US2] Em `CompletionScreen.kt`, transformar a seção de filtro atual em `CompletionFiltersSheet` (`ModalBottomSheet`, tag `filters-sheet`, `skipPartiallyExpanded = true`): título «Filtros», seção «Situação da coleção», chips de seleção única «Todos» (`filter(null)`) e as 4 situações (tags `filter(...)` atuais), `navigationBarsPadding`/`imePadding` e rolagem vertical; `ReportFilterBar`/«Limpar filtros» sempre visível e botão «Concluir» (tag `filters-done`); abrir por `setFilterSheetOpen(true)` no funil e fechar em «Concluir»/gesto/back.
- [x] T011 [US2] Remover de `CompletionScreen.kt` o item `filters`, o estado `expandedFilters` e a tag obsoleta `filterHeader("status")`; preservar o estado de filtro vazio com `ReportStateMessage(EmptyByFilter)` + «Limpar filtros»; ligar `CompletionContent` aos callbacks/estado novos sem tornar nenhum parâmetro novo obrigatório.

**Checkpoint**: filtro funciona no sheet sem esconder nem alterar regras.

---

## Phase 5: User Story 3 — Cartões expansíveis, barras e séries recolhíveis (P1)

**Goal**: a lista usa cartões expansíveis com nome, situação textual, percentual, X de Y exemplares, barra real, faltantes e «Abrir coleção» sempre visível; expandido mostra as listas atuais; barras têm descrição acessível; séries sem definição ficam em seção recolhível fechada por padrão.

**Independent Test**: com coleções completa, incompleta, sem definição e dados insuficientes (incluindo 0% e 100%), conferir recolhido/expandido, barras e descrições, «Abrir coleção» nos dois estados, retorno preservando estado e seção de séries.

### Tests

- [x] T012 [US3] Ampliar `CompletionReportUiTest.kt`: cartão nasce recolhido com nome, situação textual, percentual ou «—», «X de Y exemplares», barra só quando percentual calculável e «N exemplares faltantes» quando > 0; em `known = 0`/`SEM_DEFINICAO` não há barra nem 0%/100%; toque no cartão/chevron (`expand(id)`) alterna e não abre a coleção; expandido mostra itens/esperados/adquiridos/faltantes e as listas «Faltantes»/«Adquiridos» com as strings atuais; `openCollection(id)` funciona no recolhido e no expandido; abrir a coleção e voltar preserva filtro, ordem, cartões expandidos, séries e rolagem; descrição acessível da barra com nome, situação, percentual e X de Y exemplares; situação e percentual sempre em texto (não só cor).
- [x] T013 [US3] Ampliar `CompletionReportUiTest.kt`: seção de séries sem definição fechada por padrão (lista não visível), cabeçalho `series-toggle` com título e contagem, toque expande/recolhe, mesmo conteúdo e ordem (`fabricante · série`), sem percentual nem barra; quando não houver séries, a seção não aparece.

### Implementation

- [x] T014 [US3] Em `CompletionScreen.kt`, reescrever `CompletionCollectionCard` como cartão expansível: recolhido com nome (`titleMedium`), `statusLabel`, percentual «P%»/«—», «X de Y exemplares» (`known > 0`), barra `ProgressBar(8.dp)` via `completionBarFraction`/`completionBarDescription` (sem barra quando `percent == null`; semântica com `clearAndSetSemantics`/`semantics`), «N exemplares faltantes» (`missingUnits > 0`) e chevron («Expandir»/«Recolher»); expandido acrescenta `report_completion_collection_metrics` e as listas `report_completion_missing_title`/`report_completion_acquired_title` com `CompletionItemLine`; toque no cartão (alvo ≥ 48 dp) alterna `expandedCollections`; botão «Abrir coleção» (tag `openCollection(id)` mantida) sempre visível no rodapé, fora do toggle; manter tag `collection(id)` e remover o antigo `ReportProgressRow` inline.
- [x] T015 [US3] Em `CompletionScreen.kt`, transformar a seção «Séries sem definição de itens esperados» em seção recolhível: cabeçalho clicável (`series-toggle`, ≥ 48 dp, título atual + contagem + chevron com descrição acessível) ligado a `seriesExpanded`/`setSeriesExpanded`; lista `report_completion_series_line` só quando aberta; manter ordem e conteúdo atuais.

**Checkpoint**: US3 testável sozinha; informações essenciais no cartão recolhido e nenhum campo perdido.

---

## Phase 6: User Story 4 — Origem e exportação em barra fixa (P2)

**Goal**: a nota de origem fica no fim da rolagem e a exportação fica em uma barra inferior fixa, fora da lista, com formatos em sheet e todo o conteúdo preservado.

**Independent Test**: rolar até o último cartão/série/nota e ver tudo acima da barra; abrir «Exportar relatório», ver PDF marcado por padrão e CSV/XLSX disponíveis; conferir o spec exportado com todos os resultados filtrados e colunas.

### Tests

- [x] T016 [US4] Ampliar `CompletionReportUiTest.kt`: `export-bar` fixa fora de `report-completion-list` e botão `report-completion-export` com altura ≥ 48 dp; rolar até o último cartão/série/nota e confirmar que não ficam sob a barra em 360 dp/fonte 200% e em 1000 dp (lista em 1 coluna, largura útil ≤ 720 dp); abrir sheet de formatos com PDF selecionado, CSV e XLSX; exportação desabilitada em loading/erro/vazio; `completionExportSpec` mantém título, resumo, tabela de coleções com 7 colunas (grupo, itens, esperados, adquiridos, faltantes, percentual, situação), tabela de séries com 2 colunas (fabricante, série), todos os resultados filtrados e notas.

### Implementation

- [x] T017 [US4] Em `CompletionScreen.kt`, mover `ReportExportBottomBar` para uma barra fixa fora da `LazyColumn` (`Column` com `LazyColumn(weight(1f))` + `Surface(tonalElevation = 3.dp, testTag(EXPORT_BAR))` contendo a barra e o controller atual); remover o item `export` da lista; manter o botão desabilitado em `filteredEmpty` e a barra ausente em loading/erro/coleção vazia; respeitar `safeDrawing`/insets; tornar `completionExportSpec` `internal` sem mudar título, resumo, colunas, linhas ou notas; manter `OriginSection` como último bloco rolável com espaço final para a barra fixa e largura alinhada a 720 dp.

**Checkpoint**: US4 testável sozinha; barra fixa não encobre conteúdo e exportação permanece completa.

---

## Phase 7: User Story 5 — Estados, acessibilidade, documentação e regressão (P2)

**Goal**: estados atuais, persistência, temas, acessibilidade e responsividade validados; ajuda/manual atualizados; testes e regressões verdes.

**Independent Test**: rodar roteiro do `quickstart.md` (unitários, UI, regressão) e conferir manual/ajuda e estados.

### Tests

- [x] T018 [US5] Ampliar `CompletionReportUiTest.kt` para estados e acessibilidade: carregando, erro + «Tentar novamente», coleção vazia, filtro vazio + «Limpar filtros»; títulos semânticos (`heading()`), alvos ≥ 48 dp, descrições de funil/badge/chevron/cartão/barra/cabeçalho de séries; foco visível e navegação por D-pad/teclado no funil, chips de ordem, sheet, cartões, «Abrir coleção», séries e «Exportar relatório»; temas claro/escuro sem cor fixa (seleção de chips usa `LocalSelectionColors`); estados «Sem definição» e «Dados insuficientes» sem percentual fictício.

### Implementation

- [x] T019 [US5] Revisar `CompletionScreen.kt` e `CompletionViewModel.kt` para preservar todos os estados/notas atuais, chaves `report_completion_*` e nenhum estado visual no `SavedStateHandle`; garantir `heading()`, descrições semânticas, contraste via tokens, responsividade (360 dp a tablet/paisagem, fonte até 200%), ausência de cálculo pesado em recomposição (expandir cartão não recalcula relatório) e nenhuma alteração em `ReportComponents.kt`, `ReportExport.kt`, `CompletionReport.kt`, tema global, navegação ou outras telas.
- [x] T020 [US5] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 38 — Relatórios analíticos): atualizar a subseção «Coleção completa versus incompleta» com os critérios de completude, unidade (exemplares esperados/adquiridos), diferença entre coleção, modelos (itens) e exemplares, percentual (inteiro para baixo, «—» sem base), duplicatas não compensam modelos faltantes, situações (completa, incompleta, sem definição, dados insuficientes), filtro de situação, «Completude geral» (base: coleções completas e incompletas; não é média), ordenação, séries sem definição, exportação PDF/CSV/XLSX com todos os resultados filtrados e limitações (sem histórico de completude; lista de desejos não é item previsto); não documentar nada não implementado.
- [x] T021 [US5] Rodar os testes do `quickstart.md`: domínio (`CompletionReportTest`, sem alteração), `CompletionBarTest`, `CompletionReportUiTest` regressão dos relatórios (`CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`), `ReportBenchmarkTest` (confirmar que compila sem mudança, que os novos campos têm padrão e que as medianas permanecem dentro dos limites da 025); confirmar que `CompletionReport.kt` não foi alterado; executar `:app:generateManualHelp` e confirmar que o capítulo 38 inclui a subseção atualizada e que a rota `settings/reports/completion` permanece no manifesto; registrar resultados/logs em `build-logs/`.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T022 Gerar capturas no emulador `hw_test` (tema claro/escuro, fonte 1.0/1.3/2.0, 360 dp e tablet/paisagem, sheet de filtros, sheet de exportação, cartão recolhido e expandido, séries abertas/fechadas, Completude geral com e sem base) em `build-logs/` e revisar visualmente: título «Completude» em 1 linha sem corte, grade do Resumo, chips, barras/legendas, barra fixa sem sobreposição; abrir o botão `?` e confirmar a subseção de completude.
- [x] T023 Atualizar `docs/validacao.md` com a seção 031: resultados de testes, matriz de preservação 025 → 031, evidências visuais e pendências; marcar a matriz de preservação em `specs/031-colecao-completa-incompleta-ux/quickstart.md`.
- [x] T024 Revisão final: conferir que apenas os arquivos previstos foram alterados (sem `CompletionReport.kt`, `ReportComponents.kt`, `ReportExport.kt` ou outras telas), que classificação, percentual, faltantes, ordenação, contadores, séries e colunas de exportação estão intactos, que nenhum teste foi enfraquecido e que a documentação corresponde ao implementado; corrigir qualquer pendência antes de encerrar.

---

## Dependencies & Execution Order

- **Setup (T001)** → **Foundational (T002–T003)** bloqueia todas as histórias.
- T002 e T003 podem ser paralelos (arquivos diferentes); T003 depende só de `CompletionReportCalculator` existente (sem mudança).
- **US1 (T004–T008)** depende de T002/T003. É o MVP mínimo visível. T004 (teste unitário) depende dos helpers de T007 para compilar/rodar; pode ser escrito em paralelo.
- **US2 (T009–T011)** depende de T006 (funil/callbacks) e T003 (estado do sheet).
- **US3 (T012–T015)** depende de T003 (`expandedCollections`, `seriesExpanded`), T007 (helpers de barra) e T006 (layout raiz); T012/T013 (testes) podem ser preparados em paralelo à implementação.
- **US4 (T016–T017)** depende de US3 (lista de cartões/séries) e de T006 (layout raiz); T017 mantém origem/spec.
- **US5 (T018–T021)** depende de todas as histórias; T019 pode ser feito em paralelo a T020 (manual).
- **Polish (T022–T024)** depende de T021.

## Parallel Execution Examples

- **Foundational**: T002 (strings) e T003 (ViewModel) em paralelo — arquivos diferentes.
- **US1**: T004 (`CompletionBarTest.kt`) e T005 (`CompletionReportUiTest.kt`) podem ser preparados em paralelo à implementação; T006/T007/T008 alteram o mesmo `CompletionScreen.kt` e rodam em sequência.
- **US3**: T012/T013 (testes) em paralelo à implementação T014/T015.
- **US5**: T019 (código) e T020 (manual) em arquivos diferentes, em paralelo.

## Implementation Strategy

1. **MVP (US1)**: topo + Resumo + «Completude geral» + ordenação. Entrega valor visual imediato e exercita a grade adaptativa, o badge e os derivados de exibição.
2. **US2**: mover o filtro de situação para o sheet, mantendo opções e persistência.
3. **US3**: cartões expansíveis com barras, situação textual, «Abrir coleção» sempre visível e séries recolhíveis.
4. **US4**: origem na rolagem + barra fixa de exportação.
5. **US5**: estados, acessibilidade, documentação/ajuda, regressão e evidência visual.

Cada fase termina com seus testes verdes; `CompletionReportTest` deve permanecer verde e intocado em todas as etapas.
