# Tasks: Tela «Modelos mais valorizados» — UX/UI (spec 030)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/valuation-ui.md](contracts/valuation-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 11 e constituição V.1/V.10). Os testes existentes da 025 continuam verdes; o que muda são apenas os passos de interação que acompanham a nova apresentação, como em 028/029.

**Regra de ouro**: nenhuma tarefa pode remover filtro, indicador, campo do cartão, exclusão, estado ou capacidade de exportação da feature 025. Cálculos, ordenação, desempate, população, exclusões e colunas exportadas não mudam. Top 5 e barra são só apresentação. A linha continua sendo um exemplar.

**Base visual**: tela «Composição da coleção» (027); referências 026, 028 e 029.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec)

- **US1 (P1)**: Cabeçalho padrão (título, subtítulo «Valorização da coleção», funil com badge 0..8 e ajuda), Resumo com os 6 indicadores atuais em grade adaptativa à classe de janela e ordenação em chips (RF-01, RF-03, RF-04; RF-12 em parte).
- **US2 (P1)**: Filtros atuais (8 dimensões) em `ModalBottomSheet`, com badge, «Limpar filtros», «Concluir», validações preservadas e erro exibido no sheet (RF-02).
- **US3 (P1)**: Ranking em cartões expansíveis com posição, foto, escala, valores, sinais, barra percentual e legenda; Top 5 visual; exclusões compactas; ficha preservada no toque; retorno preserva estado e rolagem (RF-05, RF-06, RF-07, RF-08; RF-12).
- **US4 (P2)**: Origem/nota na rolagem e exportação em barra fixa abaixo da lista, formatos em sheet e conteúdo completo preservado (RF-09, RF-10).
- **US5 (P2)**: Estados, persistência, tema, acessibilidade, responsividade, documentação e regressão (RF-11, RF-12, RF-13).

---

## Phase 1: Setup

- [x] T001 Registar a linha de base em `docs/validacao.md` e `build-logs/`: resultados atuais de `ValuationReportTest`, `ReportModelsTest`, `ValuationReportUiTest` e `ReportBenchmarkTest`, conforme `specs/030-modelos-mais-valorizados-ux/quickstart.md`.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as chaves novas necessárias (`report_valuations_subtitle`, descrição do funil/badge, `filters_done` «Concluir», `see_all` «Ver todos (%1$d)», `see_less` «Recolher», `expand` «Expandir», `collapse` «Recolher», legenda da barra com e sem positivo, linha de base do cartão, `report_valuations_no_financial_data` «Não há valor de aquisição e avaliação atual suficientes para calcular valorização. Veja os exemplares fora do ranking.»). Reutilizar chaves existentes quando o texto for igual (`report_filter_title`, `report_clear_filters`, `help_expand`/`help_collapse`); não apagar nem renomear chaves atuais.
- [x] T003 [P] Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ValuationReport.kt`, adicionar `ValuationFilter.activeDimensionCount` (0..8: 6 dimensões não nulas + período com qualquer ponta + faixa com qualquer limite) e passar `exemplar.scale` para `ValuationItem.from`; não alterar `isActive`, validações, cálculo, filtros nem ordenação.
- [x] T004 [P] Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ReportModels.kt`, adicionar `val scale: String? = null` ao fim de `ValuationItem` e o parâmetro `scale: String? = null` em `ValuationItem.from`, apenas para exibição; não alterar `absoluteDiffCents`, `percentTenths`, exclusões ou qualquer regra.
- [x] T005 [P] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/ValuationFilterCountTest.kt`: filtro vazio = 0; 6 dimensões = 6; período conta 1 com só `fromDate` ou só `toDate`; faixa conta 1 com só mínimo ou só máximo; todas juntas = 8.
- [x] T006 [P] Em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/ValuationReportTest.kt`, acrescentar teste de que `ValuationItem.scale` é preenchida a partir de `ReportExemplar.scale` sem mudar valores, percentuais, exclusões ou ordenação; manter os testes atuais intactos.
- [x] T007 Em `app/src/main/java/br/com/diecastcollector/feature/reports/ValuationViewModel.kt`, adicionar ao `ValuationUiState` `activeFilterCount = filter.activeDimensionCount`, `isFilterSheetOpen = false`, `expanded = false` e `expandedItems: Set<String> = emptySet()`; criar `Presentation` em `MutableStateFlow` combinado no `state`; adicionar `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)` e `toggleItemExpanded(String)`; fazer `applyFilter`, `clearFilters` e `selectOrder` recolherem Top 5 e cartões (`expanded = false`, `expandedItems = emptySet()`). Manter as mesmas chaves do `SavedStateHandle`, `retry` e demais ações.

**Checkpoint**: strings, domínio e estado de apresentação prontos; a tela ainda não mudou visualmente.

---

## Phase 3: User Story 1 — Cabeçalho, Resumo e ordenação (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho padrão (voltar, título, subtítulo «Valorização da coleção», funil com badge e ajuda), os 6 indicadores em cartões compactos adaptados à classe de janela e os dois chips de ordenação na cor de seleção do tema.

**Independent Test**: abrir a tela com dados de amostra; ver título/subtítulo sem corte, funil e ajuda; os 6 indicadores com os mesmos valores; 3 colunas com fonte normal e 1/2 colunas com fonte ≥ 1,3 conforme largura; trocar a ordem pelos chips e ver a seleção e o ranking atualizados.

### Tests

- [x] T008 [US1] Atualizar/ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/reports/ValuationReportUiTest.kt`: título «Modelos mais valorizados» sem «…», subtítulo «Valorização da coleção», funil e ajuda presentes (360 dp e fontes 1.0/1.3/2.0); badge ausente com 0 filtros; os 6 `metric(...)` presentes e corretos; grade 3 colunas com fonte normal e 1 coluna em 360 dp/1.3 e 2 colunas em 1000 dp/1.3; incluir valores altos no Resumo (ex.: R$ 123.456,78) sem corte nem quebra inadequada; chips `order(PERCENT)`/`order(ABSOLUTE)` com seleção e troca refletida no ranking.

### Implementation

- [x] T009 [US1] Refatorar o topo de `app/src/main/java/br/com/diecastcollector/feature/reports/ValuationScreen.kt`: `SubscreenTopBar` com `report_valuations_title`, subtítulo `report_valuations_subtitle`, `titleMaxLines = if (fontScale >= 1.3f) 2 else 1`, `fitTitle = true`; ações com funil (`Icons.Outlined.FilterList`, tag `filters-button`, descrição acessível, badge `filters-badge` visível só se `activeFilterCount > 0`) e `HelpTopBarAction`; adicionar callback opcional `onOpenFilters`/`onCloseFilters` em `ValuationContent` (com padrão) e ligar ao ViewModel em `ValuationScreen`. Aplicar largura útil máxima de 720 dp centralizada ao corpo na classe média/expandida, mantendo topo e futuro rodapé na largura da tela.
- [x] T010 [US1] Reescrever `ValuationIndicators` em `ValuationScreen.kt` para grade adaptativa: `columns = when { fontScale >= 1.3f && LocalWindowSizeClass.current.isMediumOrWider -> 2; fontScale >= 1.3f -> 1; else -> 3 }`; manter ordem, rótulos, `valueFirst = true` e tags `metric(...)`; linhas com cartões de altura alinhada e `Spacer` para completar; sem valores financeiros novos.
- [x] T011 [US1] Refatorar `ValuationOrderSection` em `ValuationScreen.kt`: título «Ordenar por», `HorizontalScrollHintBox` (core/ui, já usado em 028/029) com `Row` de `FilterChip`s e `LocalSelectionColors` do tema; preservar tags `order(...)`, seleção e comportamento de `selectOrder`.

**Checkpoint**: US1 testável e utilizável sozinha.

---

## Phase 4: User Story 2 — Filtros em Bottom Sheet (P1)

**Goal**: os 8 filtros atuais ficam em um `ModalBottomSheet` aberto pelo funil, com badge, seções recolhíveis, «Limpar filtros», «Concluir», rolagem/insets e validações preservadas.

**Independent Test**: abrir o funil, aplicar/desmarcar filtros, usar «Mostrar mais», provocar erro de data/faixa e tocar em «Concluir»; conferir badge, resultados e textos preservados ao reabrir.

### Tests

- [x] T012 [US2] Atualizar/ampliar `ValuationReportUiTest.kt`: funil abre o sheet (`filters-sheet`) e mostra as 8 seções; seleção única aplica imediatamente; badge aparece com 1..8 filtros ativos e some ao limpar; «Mostrar mais»/«Mostrar menos» funciona; «Limpar filtros» limpa e desativa; «Concluir» fecha; erro de data/faixa aparece dentro do sheet, «Concluir» fecha mantendo o último filtro válido e o texto inválido permanece ao reabrir; filtros/ordem/textos sobrevivem a recriação do estado (`SavedStateHandle`).

### Implementation

- [x] T013 [US2] Em `ValuationScreen.kt`, transformar `ValuationFilterSection` no conteúdo de `ValuationFiltersSheet` (`ModalBottomSheet`, tag `filters-sheet`) com título «Filtros», contagem de filtros ativos, as 8 seções na ordem atual, campos/validações atuais, mensagem `state.filterErrorRes` dentro do sheet, `ReportFilterBar`/«Limpar filtros» sempre visível e botão «Concluir» (tag `filters-done`); rolagem vertical com `navigationBarsPadding`/`imePadding` e `skipPartiallyExpanded = true`.
- [x] T014 [US2] Ligar o sheet ao estado em `ValuationScreen.kt`: abrir por `setFilterSheetOpen(true)` no funil, fechar em «Concluir»/gesto/back; remover o item `filters` e o item `filter-error` da `LazyColumn`; manter todas as tags `filterOption(...)`, `filterHeader(...)` e `filterShowMore(...)`; preservar callbacks atuais de data/valor e «Limpar filtros». Nenhum filtro novo.

**Checkpoint**: filtros funcionam no sheet sem esconder nem alterar regras.

---

## Phase 5: User Story 3 — Ranking, barras, expansão, Top 5 e exclusões (P1)

**Goal**: o ranking usa cartões compactos expansíveis com posição, foto, escala, valores, sinais, barra percentual e legenda; Top 5 visual; exclusões compactas; toque abre a ficha e voltar preserva estado visual e rolagem.

**Independent Test**: com > 5 exemplares (valorizados, desvalorizados, estáveis, custo zero, saída, com/sem foto), conferir posições, textos, barras/legendas, expandir/recolher, abrir ficha e voltar, e «Ver todos (N)»/«Recolher»; conferir a seção «Fora do ranking».

### Tests

- [x] T015 [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/reports/ValuationBarTest.kt` para os helpers internos de barra: fração = percentual ÷ maior percentual positivo (limitada a 1); 0 para negativo, estável, custo zero e nulo; legenda numérica com o maior percentual; legenda «Sem valorização positiva no ranking» quando não houver positivo.
- [x] T016 [US3] Ampliar `ValuationReportUiTest.kt`: cartões com posição, foto/placeholder, modelo, fabricante · série, escala, campos essenciais e textos atuais (incluindo «Variação percentual: -20,0% · desvalorização» e «não calculável (aquisição igual a zero)»); expandir mostra variante, código, período, fonte e linha de base e recolher volta; toque no corpo chama `onOpenExemplar`, chevron não chama; seção «Fora do ranking» com motivos/datas/saída e sem clique; barras com semântica e estados ≤ 0/não calculáveis; incluir um exemplar com valores elevados (ex.: aquisição R$ 123.456,78 → atual R$ 234.567,89) e conferir que o cartão não corta nem quebra o valor de forma indevida.
- [x] T017 [US3] Ampliar `ValuationReportUiTest.kt`: com > 5 itens só 5 cartões visíveis; «Ver todos (N)»/«Recolher» (tag `see-all`, alvo ≥ 48 dp); indicadores e exportação continuam usando todos; mudar ordem/filtro/limpar recolhe Top 5 e cartões; abrir ficha e voltar preserva Top 5 aberto, cartão expandido e rolagem.

### Implementation

- [x] T018 [US3] Em `ValuationScreen.kt`, criar helpers internos `valuationBarFraction` e `valuationBarLegend` conforme `data-model.md` e reescrever `ValuationRow` como cartão compacto expansível: posição (`1º`, `2º`, …), `ItemThumbnail`, modelo, fabricante · série, escala, linhas essenciais com as strings atuais, barra `ProgressBar(8.dp)` com `clearAndSetSemantics`/`semantics` (percentual + base) e trilho vazio para ≤ 0/não calculáveis, marca «Saída», chevron `IconButton` (tag `expand(id)`, descrição «Expandir»/«Recolher») e área expandida com variante, código, datas, fonte e linha de base; manter tag `item(id)` no corpo clicável que abre a ficha (`onOpenExemplar`).
- [x] T019 [US3] Em `ValuationScreen.kt`, aplicar Top 5 visual (`visible = if (expanded || items.size <= 5) items else items.take(5)`; posição a partir da lista completa), legenda da barra (tag `bar-legend`) abaixo de «Ranking» e botão «Ver todos (N)»/«Recolher» (tag `see-all`) quando `items.size > 5`; conectar `expanded`/`setExpanded` ao ViewModel.
- [x] T020 [US3] Em `ValuationScreen.kt`, ajustar `ValuationExclusionRow` para cartão compacto da seção «Fora do ranking» (tag `exclusion(id)`), com modelo · código, motivo/datas, saída e sem posição/barra/expansão/clique; ocultar a seção quando não houver exclusões.

**Checkpoint**: US3 testável sozinha; ranking legível, acessível e expansível.

---

## Phase 6: User Story 4 — Origem e exportação em barra fixa (P2)

**Goal**: a nota de origem fica no fim da rolagem e a exportação fica em uma barra inferior fixa, fora da lista, com formatos em sheet e todo o conteúdo preservado.

**Independent Test**: rolar até o último cartão/nota e ver tudo acima da barra; abrir «Exportar relatório», ver PDF marcado por padrão e CSV/XLSX disponíveis; conferir o spec exportado com todos os itens e colunas.

### Tests

- [x] T021 [US4] Ampliar `ValuationReportUiTest.kt`: `export-bar` fixa fora de `report-valuations-list` e botão `report-valuations-export` com altura ≥ 48 dp; rolar até o último cartão/nota e confirmar que não ficam sob a barra em 360 dp/fonte 200% e em 1000 dp (ranking em 1 coluna, largura útil ≤ 720 dp); abrir sheet de formatos com PDF selecionado, CSV e XLSX; exportação desabilitada em loading/erro/vazio; `valuationExportSpec` mantém resumo/nota, tabela de ranking com 12 colunas, exclusões com 6 colunas, todos os itens e filtros aplicados.

### Implementation

- [x] T022 [US4] Em `ValuationScreen.kt`, mover `ReportExportBottomBar` para uma barra fixa fora da `LazyColumn` (`Column` com `LazyColumn(weight(1f))` + `Surface(tonalElevation = 3.dp, testTag(EXPORT_BAR))` contendo a barra e o controller atual); remover o item `export` da lista; manter o botão desabilitado em `filteredEmpty` e a barra ausente em loading/erro/coleção vazia; respeitar `safeDrawing`/insets.
- [x] T023 [US4] Em `ValuationScreen.kt`, tornar `valuationExportSpec` `internal` sem mudar título, slug `modelos-mais-valorizados`, resumo, tabela de ranking (12 colunas), exclusões (6 colunas) nem dados; manter `OriginSection` como último bloco rolável com espaço final para a barra fixa e largura alinhada a 720 dp.

**Checkpoint**: US4 testável sozinha; barra fixa não encobre conteúdo e exportação permanece completa.

---

## Phase 7: User Story 5 — Estados, acessibilidade, documentação e regressão (P2)

**Goal**: estados atuais, persistência, temas, acessibilidade e responsividade validados; ajuda/manual atualizados; testes e regressões verdes.

**Independent Test**: rodar roteiro do `quickstart.md` (unitários, UI, benchmark, regressão) e conferir manual/ajuda e estados.

### Tests

- [x] T024 [US5] Ampliar `ValuationReportUiTest.kt` para estados e acessibilidade: carregando, erro + «Tentar novamente», coleção vazia, filtro vazio + «Limpar filtros»; com exemplares mas todos fora do ranking, exibir o aviso `report_valuations_no_financial_data`, a seção «Fora do ranking» e não exibir mensagem de coleção vazia; valores ausentes nunca como R$ 0,00; títulos semânticos, alvos ≥ 48 dp, descrições de funil/badge/chevron/barras; verificar foco visível e navegação por D-pad/teclado no funil, chips de ordem, sheet, chevron, «Ver todos» e «Exportar relatório»; temas claro/escuro sem cor fixa (seleção de chips usa `LocalSelectionColors`).

### Implementation

- [x] T025 [US5] Revisar `ValuationScreen.kt` e `ValuationViewModel.kt` para preservar todos os estados/notas atuais, mensagens de erro do sheet, chaves `report_valuations_*` e nenhum estado visual no `SavedStateHandle`; implementar o aviso `report_valuations_no_financial_data` quando `report.items` estiver vazio e `report.exclusions` não vazia, sem alterar cálculos; garantir foco visível e ordem de foco nos controles interativos, sem prender o foco nos cartões; conferir `heading()`, descrições semânticas, contraste via tokens, responsividade (360 dp a tablet/paisagem, fonte até 200%) e ausência de cálculo pesado em recomposição; não alterar `ReportComponents.kt`, `ReportExport.kt`, tema global, navegação ou outras telas.
- [x] T026 [US5] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 38 — Relatórios analíticos): adicionar subseção de «Modelos mais valorizados» com o que representa a valorização, base custo de aquisição × avaliação atual (estimativa do colecionador, não preço de mercado), ordenação, exclusões (sem avaliação, sem aquisição, datas inconsistentes), custo zero sem percentual, filtros aplicáveis, base da barra percentual, Top 5 só visual, formatos PDF/CSV/XLSX e limitações; não alterar textos dos demais relatórios nem documentar nada não implementado.
- [x] T027 [US5] Rodar os testes do `quickstart.md`: domínio (`ValuationReportTest`, `ValuationFilterCountTest`, `ReportModelsTest`), `ValuationReportUiTest`, `ValuationBarTest`, `ReportBenchmarkTest` e regressão dos relatórios 026–029; confirmar que `ReportBenchmarkTest.kt` compila sem mudança; executar `:app:generateManualHelp` e confirmar que o capítulo 38 inclui a subseção de Modelos mais valorizados e que a rota `settings/reports/valuations` permanece no manifesto; registrar resultados/logs em `build-logs/`.

---

## Phase 8: Polish & Cross-Cutting Concerns

- [x] T028 Gerar capturas no emulador `hw_test` (tema claro/escuro, fonte 1.0/1.3/2.0, 360 dp e tablet/paisagem, sheet de filtros, sheet de exportação, cartão expandido, ranking com > 5 itens e exclusões) em `build-logs/` e revisar visualmente: título/subtítulo sem corte, grade do Resumo, chips, barras/legendas, barra fixa sem sobreposição; abrir o botão `?` e confirmar que a ajuda mostra a subseção de valorização.
- [x] T029 Atualizar `docs/validacao.md` com a seção 030: resultados de testes, matriz de preservação 025 → 030, evidências visuais e pendências; marcar a matriz de preservação em `specs/030-modelos-mais-valorizados-ux/quickstart.md`.
- [x] T030 Revisão final: conferir que apenas os arquivos previstos foram alterados, que `ValuationReportCalculator`/`ReportMath`/`ReportDao`/colunas de exportação estão intactos, que nenhum teste foi enfraquecido e que a documentação corresponde ao implementado; corrigir qualquer pendência antes de encerrar.

---

## Dependencies & Execution Order

- **Setup (T001)** → **Foundational (T002–T007)** bloqueia todas as histórias.
- T003, T004, T005, T006 e T002 podem ser paralelos; T007 depende de T003 para compilar (`activeDimensionCount`).
- **US1 (T008–T011)** depende de T002/T003/T004/T007. É o MVP mínimo visível.
- **US2 (T012–T014)** depende de T009 (funil/callback) e T007 (sheet state).
- **US3 (T015–T020)** depende de T007 e de T003/T004 (`scale` e cartões); T016 pode ser escrito em paralelo; T015 depende dos helpers de T018; T019 depende de T018; T020 é independente dos cartões de ranking.
- **US4 (T021–T023)** depende de US3 (lista/Top 5) e de T009 (layout raiz); T023 mantém origem/spec.
- **US5 (T024–T027)** depende de todas as histórias; T026 (manual) pode ser feita em paralelo a T025.
- **Polish (T028–T030)** depende de T027.

## Parallel Execution Examples

- **Foundational**: T002 (strings), T003 (domínio calculador), T004 (modelo), T005 (teste de contagem) e T006 (teste de `scale`) em paralelo — arquivos diferentes; T007 depois de T003.
- **US1**: T008 (testes) pode ser preparado enquanto T009/T010/T011 são implementados em sequência no mesmo arquivo `ValuationScreen.kt`.
- **US3**: T016/T017 (`ValuationReportUiTest.kt`) podem ser preparados em paralelo à implementação; T015 (`ValuationBarTest.kt`) vem depois dos helpers de T018.
- **US5**: T025 (código) e T026 (manual) em arquivos diferentes, em paralelo.

## Implementation Strategy

1. **MVP (US1)**: topo + Resumo + ordenação. Entrega valor visual imediato e já exercita a grade adaptativa e o badge (estado).
2. **US2**: mover filtros para o sheet, mantendo 8 dimensões e validações.
3. **US3**: ranking em cartões expansíveis, barras/legendas, Top 5, exclusões e preservação ao voltar da ficha.
4. **US4**: origem na rolagem + barra fixa de exportação.
5. **US5**: estados, acessibilidade, documentação/ajuda, regressão e evidência visual.

Cada fase termina com seus testes verdes; os testes de domínio da 025 devem permanecer verdes em todas as etapas.
