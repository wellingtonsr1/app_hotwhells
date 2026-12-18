# Tasks: Tela «Gastos por período» — UX/UI (spec 026)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/spending-ui.md](contracts/spending-ui.md) | [quickstart.md](quickstart.md)

**Tests**: Os testes são exigidos pela spec (critério 12 da diretriz e V.10 da constituição). Os testes existentes da 025 devem continuar verdes.

**Regra de ouro**: nenhuma tarefa pode remover filtro, agrupamento, indicador, detalhe ou capacidade de exportação da feature 025. Não alterar cálculos em `core/domain`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US5)
- Todas as tarefas têm caminho de arquivo

## User Stories (derivadas da spec e da diretriz)

- **US1 (P1)**: Cabeçalho com filtros em ícone, período em chips roláveis, resumo compacto e comparação com período anterior (RF-01..RF-03, 4.3.1–4.3.4).
- **US2 (P1)**: Filtros em bottom sheet com badge e «Limpar filtros» (RF-04, 4.3.1).
- **US3 (P1)**: Rankings em abas (mês/fabricante/série), Top 5/Ver todos, escala Proporcional/Legível, cartões com participação e detalhe expansível (RF-06, 4.3.5–4.3.9).
- **US4 (P2)**: Base de cálculo preservada e exportação em barra fixa no rodapé, sem limitar a Top 5 (RF-07, 4.3.10–4.3.12).
- **US5 (P2)**: Preservação das regras e dados da 025 (normalização só de exibição, concordância, drill-down, sem valor informado) (RF-05, seção 2 da diretriz).

---

## Phase 1: Setup

- [x] T001 Registrar a linha de base: executar `SpendingReportTest` (unitário) e `SpendingReportUiTest` (instrumentado) e anotar o resultado em `docs/validacao.md` conforme `specs/026-gastos-por-periodo-ux/quickstart.md` (seções 1 e 2). *Fechada em 2026-12-17: a linha de base vem dos registos verdes da 025 em `docs/validacao.md` (`SpendingReportTest` 7/7 e `SpendingReportUiTest` 4/4, 2026-12-17); a suíte pós-mudança (9/9 UI + unitários) substitui essa medição e está registada na entrada da 026.*

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 [P] Adicionar em `app/src/main/res/values/strings.xml` somente as strings que faltam para a 026: participação percentual (`report_spending_share`), «Recolher» (trocar o texto exibido de `report_spending_see_less`, hoje «Ver menos»), detalhe do cartão, conteúdo das descrições de acessibilidade do ícone de filtro e da barra de exportação. Não apagar nem renomear chaves existentes.
- [x] T003 [P] Criar em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` os tipos e tags de UI da 026: `SpendingTab` (`MONTH`, `MANUFACTURER`, `SERIES`), `BarScaleMode` (`PROPORTIONAL`, `READABLE`), tags novas do contrato (`filters-button`, `filters-badge`, `filters-sheet`, `tab-*`, `scale-*`, `see-all-*`, `card-*`, `detail-*`, `comparison-card`, `export-bar`, `export-feedback`), mantendo todas as tags da 025.
- [x] T004 Em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingViewModel.kt`, adicionar ao `SpendingUiState` os campos derivados `activeFilterCount` (contagem de campos não nulos de `SpendingFilter`, 0..8), e o estado de apresentação `activeTab` (padrão `MONTH`), `barScaleMode` (padrão `PROPORTIONAL`, sem persistir), `expandedTabs: Set<SpendingTab>`, `selectedDetailKey: String?`, `isFilterSheetOpen`, com as ações de alternância. Não criar estado de modal de ajuda: o botão `?` mantém `HelpTopBarAction`. Preservar todo o estado existente e o `SavedStateHandle`.

**Checkpoint**: tipos, strings e estado prontos; nada visual mudou ainda.

---

## Phase 3: User Story 1 — Cabeçalho, período em chips, resumo e comparação (P1) 🎯 MVP

**Goal**: a tela abre com o cabeçalho da referência (filtros em ícone + badge, ajuda), período em chips horizontais roláveis com coral, dois/três cartões compactos de resumo e cartão de comparação com estado neutro sem base.

**Independent Test**: abrir a tela com dados de amostra; conferir chips roláveis (7 presets + personalizado), resumo lado a lado, comparação neutra e ajuda contextual.

### Tests

- [x] T005 [US1] Adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt` testes de UI: chips de período visíveis e selecionáveis (incluindo o personalizado com campos `De`/`Até`), resumo com Total/Compras/Sem valor informado e comparação sem base em estado neutro (sem cor de erro e sem «0%»). Incluir concordância no resumo e na base: `1 compra`/`N compras` e `1 saída`/`N saídas`. **Atualizado em 2026-12-18 para o botão «Período» + sheet «De»/«Até».**

### Implementation

- [x] T006 [US1] Refatorar o cabeçalho em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt`: usar `SubscreenTopBar` com voltar, título «Gastos por período», ícone de filtro com badge numérico (`activeFilterCount > 0`) e `HelpTopBarAction` preservado.
- [x] T007 [US1] Substituir `PeriodSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` por `LazyRow` de chips horizontais roláveis com os 7 presets, destaque em `colorScheme.primary` (coral) e campos `CUSTOM_FROM`/`CUSTOM_TO` preservados quando `CUSTOM`. **Superado em 2026-12-18 por T024 (botão «Período» + sheet «De»/«Até»).**
- [x] T008 [US1] Refatorar `Indicators` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` para o bloco «Resumo» da referência: pílula «N sem valor informado» e cartões compactos com `MetricCard` (valor em destaque acima do rótulo), lado a lado e em 1 coluna quando `fontScale >= 1.3`.
- [x] T009 [US1] Refatorar `ComparisonSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` para cartão próprio com duas colunas («Período anterior» e «Diferença»), variação percentual e pílula de aviso informativa (âmbar do tema + ícone) «Sem base de comparação (primeiro período registrado)» quando `comparison == null` ou `percentTenths == null`, nunca com `colorScheme.error`.

**Checkpoint**: US1 testável sozinha.

---

## Phase 4: User Story 2 — Filtros em bottom sheet (P1)

**Goal**: todos os filtros e «Limpar filtros» ficam em `ModalBottomSheet` aberto pelo ícone de filtro; aplicar/limpar recalcula resumo, comparação, abas, base e exportação; erro de validação continua visível.

**Independent Test**: abrir o sheet, aplicar um filtro, ver o badge, limpar, fechar e reabrir mantendo o estado.

### Tests

- [x] T010 [US2] Adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt` testes de UI: abrir o sheet pelo ícone, aplicar filtro e ver o badge, limpar filtros (badge some), erro de data/valor visível e estado mantido ao fechar e reabrir o sheet.

### Implementation

- [x] T011 [US2] Mover o conteúdo de `FilterSection` para um `ModalBottomSheet` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` (novo `FilterBottomSheet`), reutilizando `ReportCollapsibleFilterGroup`, `DimensionChips` e o campo de faixa de valor; manter as 7 dimensões (fabricante, série, escala, variante, localização, condição, faixa) e «Limpar filtros».
- [x] T012 [US2] Ligar o ícone de filtro do cabeçalho ao estado `isFilterSheetOpen` e remover o bloco de filtros inline de `LazyColumn` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt`, mantendo a mensagem `filterErrorRes` no sheet e na tela.
- [x] T013 [US2] Garantir em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingViewModel.kt` que aplicar/limpar filtros fecha ou mantém o sheet sem perder dados e que `clearFilters` continua limpando período, textos e drill-down como na 025.

**Checkpoint**: US2 testável sozinha.

---

## Phase 5: User Story 3 — Rankings em abas, Top 5, escala e detalhes (P1)

**Goal**: abas Por mês / Por fabricante / Por série, seletor Proporcional (padrão) / Legível, cartões compactos com valor, compras, participação, barra e selo «unificado», Top 5 com «Ver todos (N)»/«Recolher», detalhes expansíveis com ticket médio e ação «Ver aquisições» para o drill-down existente.

**Independent Test**: alternar abas; ver Top 5; expandir e recolher; alternar escala sem mudar valores; tocar cartão e abrir drill-down.

### Tests

- [x] T014 [US3] Adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt` testes de UI: navegação entre as 3 abas, Top 5 e «Ver todos (N)»/«Recolher», escala Proporcional selecionada ao abrir, troca para Legível sem mudar valores exibidos, detalhe com ticket médio e participação, selo «unificado», abertura do drill-down e concordância nos cartões (`1 compra`/`N compras`).

### Implementation

- [x] T015 [US3] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` a navegação por abas em controle segmentado (`PrimaryTabRow`/`TabRow`) para Mês, Fabricante e Série, trocando a lista exibida e mantendo o drill-down acessível; na mesma linha, nota discreta «Nomes normalizados (ex: Hot Wheels)» e o seletor de escala.
- [x] T016 [US3] Criar o seletor de escala «Proporcional»/«Legível» em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt`, com modo inicial `PROPORTIONAL` e uso de `reportBarFraction(value, max, legible)` para a barra; valores financeiros e percentuais reais não mudam.
- [x] T017 [US3] Criar `RankingCard` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` (ou componente reutilizável em `ReportComponents.kt` se não afetar outras telas) com nome, valor total, compras com plural, participação percentual (`totalCents / report.totalCents`, 0 se total 0), barra, indicador de detalhe, selo discreto «unificado» quando `normalized = true`, e preservação de todos os dados complementares.
- [x] T018 [US3] Implementar em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` a expansão Top 5 → «Ver todos (N)» / «Recolher» por aba (estado `expandedTabs`), sem limitar processamento, exportação ou acesso aos demais registros.
- [x] T019 [US3] Implementar o detalhe expansível do cartão em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` (`averageTicketCents`, participação, nomes originais dos itens) e a ação «Ver aquisições» que chama `onOpenGroup`, preservando `DrillDownHeader` e `AcquisitionRow` com todos os campos da 025.

**Checkpoint**: US3 testável sozinha; totais das listas continuam iguais ao resumo.

---

## Phase 6: User Story 4 — Base de cálculo e exportação em barra fixa (P2)

**Goal**: bloco de base de cálculo compacto mas completo no fim dos resultados; barra de exportação persistente no rodapé com PDF/CSV/XLSX e feedback após gerar o arquivo, sem cobrir conteúdo nem a barra de navegação.

**Independent Test**: exportar em PDF/CSV/XLSX com mais de 5 grupos; conferir que o arquivo contém todos os registros; rolar até o fim e ver o último item e o bloco de base.

### Tests

- [x] T020 [US4] Adicionar em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt` testes de UI: barra de exportação visível com o seletor de formato e o botão, feedback só após a geração, rolagem até o fim sem sobreposição, e conferência do conteúdo de `spendingExportSpec` com todos os registros (mais de 5 grupos, não truncado).

### Implementation

- [x] T021 [US4] Implementar a barra fixa de exportação em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt`, reutilizando `ReportExportPanel(compactFormatLabel = ...)` e `rememberReportExportController` no layout da referência («Exportar formato» à esquerda, chips à direita, botão coral de largura total), respeitando `navigationBars`/`safeDrawing`, e reservando espaço no fim do `LazyColumn` (altura da barra + insets).
- [x] T022 [US4] Mover o feedback de sucesso/falha da exportação para a área da barra (banner/cartão acima ou `Snackbar`), mantendo o texto e o botão «Fechar», sem cobrir os resultados, em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt`.
- [x] T023 [US4] Preservar e compactar `OriginSection` em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` como pílula contornada com período ativo, base considerada, saídas, filtros ativos e ressalva de vendas/trocas; manter `spendingExportSpec` exportando perMonth/perManufacturer/perSeries/perWithoutValue completos e o resumo.

**Checkpoint**: US4 testável sozinha.

---

## Phase 7: User Story 5 — Preservação de regras, dados e concordância (P2)

**Goal**: garantir que a refatoração não muda cálculo, normalização persistida, concordância nem recursos da 025.

**Independent Test**: rodar `SpendingReportTest` e conferir tela contra o inventário do `plan.md`.

### Tests

- [x] T024 [P] [US5] Revisar e ampliar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/SpendingReportTest.kt` apenas para cobrir: normalização de fabricante/série somente em memória (nenhum nome original alterado), `averageTicketCents`, participação derivada e soma dos grupos igual ao total. Não mudar expectativas existentes.

### Implementation

- [x] T025 [US5] Revisar os textos de contagem em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` para usar as plurais existentes (`1 compra`/`N compras`, `1 saída`/`N saídas`) em cartões, comparativo, base e rodapé.
- [x] T026 [US5] Conferir em `app/src/main/java/br/com/diecastcollector/feature/reports/SpendingScreen.kt` que continuam disponíveis: lista «Sem valor informado» com alternar, todos os estados (`Loading`, `Error`, `Empty`, `EmptyByFilter`), mensagens de validação, abertura de ficha do exemplar, e que `SpendingReport.kt` não sofreu alteração de regra.

**Checkpoint**: todas as histórias funcionam juntas; nenhum item da matriz do `plan.md` foi perdido.

---

## Phase 8: Polish e validação final

- [x] T027 Verificar responsividade em `app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt` ou em evidência de execução: compacto (360 dp) e classe maior (tablet/dobrável), retrato e paisagem, sem sobreposição (V.10, VII.12).
- [x] T028 Verificar temas claro e escuro e fonte do sistema 1.3 na tela real; registrar capturas em `build-logs/` e resultado em `docs/validacao.md`.
- [x] T029 Executar `ReportBenchmarkTest` e confirmar abertura < 2000 ms, filtro < 1000 ms e exportação < 5000 ms; registrar em `docs/validacao.md`.
- [x] T030 Executar a série completa do `quickstart.md` (unitários, `SpendingReportUiTest`, benchmark) e, se `ReportComponents.kt`/`ReportExport.kt` forem alterados, também os testes de UI dos demais relatórios; registrar em `docs/validacao.md`.
- [x] T031 Preencher em `docs/validacao.md` a matriz de preservação da 025 e o resumo da entrega (alterações, testes, evidências, pendências), conforme a seção 7 da diretriz.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)**: sem dependências.
- **Foundational (T002–T004)**: depende de T001; bloqueia todas as histórias.
- **US1 (T005–T009)**: depende de Foundational. É o MVP visual.
- **US2 (T010–T013)**: depende de Foundational e do cabeçalho de T006 (ícone de filtro).
- **US3 (T014–T019)**: depende de Foundational e de T008 (cartões/indicadores) para o layout base.
- **US4 (T020–T023)**: depende de Foundational; integra-se a T022/T023 sem quebrar US1–US3.
- **US5 (T024–T026)**: depende de Foundational; pode rodar em paralelo com US2–US4.
- **Polish (T027–T031)**: depende de todas as histórias.

### Parallel Opportunities

- T002 e T003: paralelos (arquivos diferentes).
- T005 (teste) e T006–T009: sequência no mesmo arquivo `SpendingScreen.kt`; T005 pode ser escrito em paralelo a T002/T003.
- T024 (`SpendingReportTest.kt`) pode rodar em paralelo com US2, US3 e US4.
- T027–T029 podem ser executados em sequência de validação após a implementação.

### Dentro de cada história

- Testes antes da implementação (T005 → T006..T009; T010 → T011..T013; T014 → T015..T019; T020 → T021..T023).
- Implementação antes de integração.
- História validada antes de passar à próxima prioridade.

---

## Implementation Strategy

### MVP First

1. T001 Setup + T002–T004 Foundational.
2. US1 completa (T005–T009): cabeçalho, chips, resumo e comparação.
3. Parar e validar US1 com os testes de UI.

### Entrega incremental

1. Fundação pronta.
2. US1 → validar.
3. US2 → validar filtros no sheet.
4. US3 → validar abas/Top 5/escala/detalhes.
5. US4 → validar base e barra de exportação.
6. US5 → confirmar preservação de regras e dados.
7. Polish → responsividade, temas, benchmark, matriz em `docs/validacao.md`.

---

## Alteração aprovada 2026-12-18 — Opção B: botão «Período» + sheet «De»/«Até»

**Objetivo**: substituir a linha de chips de período por um botão «Período» que mostra o intervalo ativo e abre um `ModalBottomSheet` só com `De`, `Até` e «Aplicar».

- [x] T024 [US1] Atualizar `SpendingViewModel.kt` (`isPeriodSheetOpen`, `openPeriodSheet` preenche «De»/«Até» com o intervalo ativo, `updateCustomFrom/To` só editam, `applyCustomPeriod` valida e aplica, `clearFilters` fecha o sheet) e `SpendingScreen.kt` (`PeriodButton`, `PeriodBottomSheet`, tags `PERIOD_BUTTON`/`PERIOD_SHEET`/`PERIOD_CLOSE`/`PERIOD_APPLY`, período e origem mostram o intervalo resolvido); strings `report_spending_period_hint/apply/required`; `spending-ui.md`, `spec.md` e `data-model.md` atualizados.
- [x] T025 [US1] Atualizar `SpendingReportUiTest.kt` para o botão/sheet (erro mantém período anterior, sheet preenchido e aplicação de novo intervalo, resumo sem base, concordância) e validar em `hw_test` (evidência em `docs/validacao.md` e `build-logs/t026-period-sheet-connected.log`).
- [x] T026 [US1] Confirmar que o domínio (`SpendingPeriodPreset`, `SpendingPeriodCalculator`) e os testes `SpendingReportTest` ficam inalterados; primeira abertura continua em «Últimos 30 dias».

## Notes

- [P] = arquivos diferentes, sem dependência.
- Nenhuma tarefa altera `core/domain` em regra de cálculo; T024 só adiciona cobertura.
- Manter tags e strings da 025; só acrescentar.
- Exportação sempre com todos os registros (`state.report`), nunca só o Top 5.
- Commitar apenas documentação de spec nesta etapa; código entra nas fases de implementação.
