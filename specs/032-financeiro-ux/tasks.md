# Tasks: Tela Financeiro — UX/UI (spec 032)

**Input**: [spec.md](spec.md) | [plan.md](plan.md) | [research.md](research.md) | [data-model.md](data-model.md) | [contracts/finance-ui.md](contracts/finance-ui.md) | [quickstart.md](quickstart.md)

**Tests**: exigidos pela spec (critério de aceitação e constituição V.1/V.4/V.10). Os testes de domínio/dados existentes ficam intactos; os testes de UI acompanham a nova apresentação.

**Regra de ouro**: nenhuma tarefa altera cálculo, consulta, banco, ordenação, filtros, formatação monetária ou dados. "Últimos 6 meses" não volta; "Últimos 12 meses" não é criado. Percentual e barra são só exibição.

**Base visual**: Composição da coleção (027) e Gastos por período (026).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência)
- **[Story]**: história de usuário (US1..US4)
- Todas as tarefas têm caminho de arquivo

## User Stories

- **US1 (P1)**: Cabeçalho preservado e resumo financeiro em cartões compactos adaptativos com notas atuais (FR-001–FR-003, FR-015, FR-017).
- **US2 (P1)**: Gastos por grupo com seletor `Fabricante | Série | Coleção`, cartões com nome/valor/percentual/barra, 5/Ver todos e estados vazios (FR-005, FR-006, FR-007, FR-020, FR-022).
- **US3 (P1)**: Gastos por mês sem duplicidade, chips de período com indicação de rolagem, cartão de período/total, diálogo de datas com tokens, 5/Ver todos e "Ver relatório completo" (FR-008–FR-014, FR-021).
- **US4 (P2)**: Histórico de vendas e trocas preservado em cartões/listas compactas com 5/Ver todos (FR-004).

---

## Phase 1: Setup

- [x] T001 Confirmar ambiente (JDK 17, Android SDK, emulador) e registrar a linha de base de `FinanceScreenTest` e `FinanceRepositoryTest` conforme `specs/032-financeiro-ux/quickstart.md`; anotar a falha preexistente em `fabricanteLongoNaoEmpurraOValorParaForaEm360ComFonteDobrada` para comparação.

---

## Phase 2: Foundational (bloqueia todas as histórias)

- [x] T002 Remover de `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt` o bloco duplicado de renderização da lista mensal (`var showAllMonths`/`visibleMonths`/botão "Ver todos" repetidos), garantindo um único bloco com `byMonth.sumOf { it.cents }` e `byMonth.size` (FR-012; corrige a duplicidade de "12/2026").
- [x] T003 [P] Adicionar em `app/src/main/res/values/strings.xml` os textos novos: "Gastos por grupo", chips "Fabricante"/"Série"/"Coleção", estados vazios específicos por grupo e mês (título + descrição + "Nenhum gasto no período"), "Ver relatório completo"; preservar todas as chaves existentes.
- [x] T004 Trocar em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt` as cores fixas (`0xFF1C1C1E`, `0xFF2A2A2A`) por tokens do tema (`surfaceContainer*`, `outlineVariant`, `onSurfaceVariant`, `primary`) e revisar `padding`/`imePadding`/inset inferior e largura máxima 720 dp do corpo (FR-010, FR-014, FR-015).

**Checkpoint**: duplicidade removida, textos e tokens prontos. US1–US4 podem começar.

---

## Phase 3: User Story 1 — Resumo financeiro (P1) 🎯 MVP

**Goal**: resumo com os 4 indicadores atuais em cartões compactos adaptativos e notas preservadas.

**Independent Test**: abrir com dados e conferir 4 valores, notas e comportamento em fonte ampliada/tablet.

### Tests

- [x] T005 [US1] Atualizar `app/src/androidTest/java/br/com/diecastcollector/feature/finance/FinanceScreenTest.kt` para validar cabeçalho, os 4 indicadores e notas atuais, e um caso com `WindowSizeFrame` (360 dp, `fontScale = 2f`) garantindo ausência de corte no resumo.

### Implementation

- [x] T006 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, criar a grade adaptativa do resumo usando `LocalWindowSizeClass`/`fontScale` (fonte < 1,3: 2 colunas compacto e 4 médio/expandido; fonte ≥ 1,3: 1 compacto e 2 médio/expandido), com título de seção, `MetricCard(valueFirst = true)` e as mesmas notas de valuation/sem valor logo abaixo; preservar todos os valores e textos atuais (FR-002, FR-003, FR-015).

**Checkpoint**: resumo funcional e legível isoladamente.

---

## Phase 4: User Story 2 — Gastos por grupo (P1)

**Goal**: um grupo por vez com seletor de chips, cartões com percentual/barra, 5/Ver todos e vazio específico.

**Independent Test**: alternar Fabricante/Série/Coleção e conferir valores, percentual, barra, lista e estado vazio.

### Tests

- [x] T007 [US2] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/finance/FinanceScreenTest.kt`: chips de grupo trocam o agrupamento exibido; cada grupo mostra nome, valor, percentual e barra; 5 + "Ver todos (N)"/"Recolher"; estado vazio específico; nome longo em 360 dp com fonte 200% mantém o valor dentro da tela; percentual com total zero mostra "—" sem barra.

### Implementation

- [x] T008 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, criar o enum interno `FinanceGroup` (`MANUFACTURER`, `SERIES`, `COLLECTION`), o estado `selectedGroup` em `rememberSaveable` (padrão `MANUFACTURER`), o `showAllGroup` que recolhe ao trocar de grupo, funções puras de percentual/barra (`total > 0`, 1 casa decimal pt-BR, fração `percentual/100`) e a seção "Gastos por grupo" com `HorizontalScrollHintBox` e chips de seleção única usando `LocalSelectionColors` (FR-005, FR-020, FR-022).
- [x] T009 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, implementar os cartões de grupo (`SpendingGroupCard`) com nome (até 2 linhas), valor, percentual, `ProgressBar` proporcional e descrição acessível, mantendo fallback "Sem série"/"Sem coleção", 5 + "Ver todos (N)"/"Recolher", ordenação original e estado vazio compacto por grupo (FR-005, FR-006, FR-007, FR-016); criar neste arquivo o componente local `EmptyFinanceState(icon, title, description)` (ícone contextual, título e descrição compactos) e usá-lo nos estados vazios de grupo (T012 reutiliza o mesmo componente para o estado vazio de mês/período filtrado).

**Checkpoint**: os três agrupamentos funcionam pelo seletor, sem perder dados.

---

## Phase 5: User Story 3 — Gastos por mês (P1)

**Goal**: período e lista mensal sem duplicidade, com presets, período personalizado, total e acesso ao relatório completo.

**Independent Test**: aplicar cada preset e período personalizado; conferir mês único, total, estados vazios e botão "Ver relatório completo".

### Tests

- [x] T010 [US3] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/finance/FinanceScreenTest.kt`: um único `PeriodSpending("2026-11")` mostra um único "11/2026" e total único; chips "Este mês"/"Mês passado"/"Últimos 3 meses"; cartão de período e diálogo com `DE`/`ATÉ`/calendário/Limpar/Aplicar; período sem resultados mostra estado vazio de filtro; "Ver relatório completo" aciona o callback; "Ver todos (N)"/"Recolher" na lista mensal; confirmar também a navegação real para Gastos por período (teste de integração do `AppNavHost` ou passo obrigatório em T017 em que tocar o botão abre a tela Gastos por período e voltar preserva o estado da Financeiro) (FR-021).

### Implementation

- [x] T011 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, refatorar a seção de período: chips dos 3 presets atuais em `HorizontalScrollHintBox`, cartão de período com ícone/rótulo/intervalo/seta usando tokens, diálogo de datas com máscara e calendário preservados; limpar `selectedPreset` ao aplicar período personalizado ou "Limpar"; manter teclado longe dos campos (FR-008–FR-010).
- [x] T012 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, ajustar o cartão de total do período e a lista mensal única (5 + "Ver todos (N)"/"Recolher", formato atual `MM/AAAA`, chave estável por `yearMonth`), com estado vazio específico de mês e de período filtrado sem resultados (FR-007, FR-011, FR-013).
- [x] T013 [US3] Adicionar o botão "Ver relatório completo" ao fim da seção de mês e o parâmetro opcional `onOpenSpendingReport: () -> Unit = {}` em `FinanceScreen`/`FinanceContent` em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`; ligar o callback em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` para navegar a `Destination.ReportSpending.route`, mantendo a lista mensal (FR-021).

**Checkpoint**: mês e período corretos, sem duplicidade, com navegação para o relatório.

---

## Phase 6: User Story 4 — Histórico financeiro (P2)

**Goal**: vendas e trocas preservadas com apresentação compacta e 5/Ver todos.

**Independent Test**: conferir totais de vendas/trocas, dica, lista e detalhes dos eventos.

### Tests

- [x] T014 [US4] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/finance/FinanceScreenTest.kt` para o histórico: totais atuais, dica, lista 5 + "Ver todos (N)"/"Recolher", detalhes (valor, contraparte, recebido) e estado vazio, sem confundir com gastos.

### Implementation

- [x] T015 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt`, ajustar `FinancialHistorySection`/`DisposalRowItem` ao padrão visual das demais seções (título, `MetricCard` compactos, linhas com separação discreta, 5 + "Ver todos (N)"/"Recolher"), preservando todos os campos, rótulos e regras atuais (FR-004).

**Checkpoint**: histórico preservado e consistente com o restante da tela.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [x] T016 Revisar em `app/src/main/java/br/com/diecastcollector/feature/finance/FinanceScreen.kt` acessibilidade e responsividade: semântica de títulos/chips/cartões/barras/botões, alvos ≥ 48 dp, texto sempre acompanhando cor, fonte até 200%, 360 dp/tablet/paisagem, rolagem até o último item sem cobrir pela navegação inferior (FR-014–FR-016).
- [x] T017 Executar os cenários do `specs/032-financeiro-ux/quickstart.md` no emulador (temas claro/escuro, smartphone/tablet, retrato/paisagem, fonte ampliada, período personalizado, vazio, último item) e corrigir achados; confirmar resultados financeiros idênticos aos da linha de base (SC-001–SC-006).
- [x] T018 Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 25 Financeiro) com o seletor de grupo, "Ver relatório completo", estados vazios, período personalizado e a regra de percentual/barra; regenerar o pacote de ajuda embarcada (`:app:generateManualHelp`) e rodar `ReportHelpCoverageTest` para confirmar o tópico contextual (FR-019, SC-007).
- [x] T019 Executar a suíte final de `FinanceScreenTest` e os testes financeiros existentes, corrigir apenas falhas causadas pela mudança e gerar `app/build/outputs/apk/debug/app-debug.apk` e `app/build/outputs/apk/release/app-release.apk`; conferir no diff que `core/domain/src`, `core/data/src`, tema global e outras telas não foram alterados, exceto `AppNavHost.kt` para o callback do relatório (FR-017, FR-018, SC-006).

---

## Dependencies & Execution Order

- **Setup (T001)** → **Foundational (T002–T004)** → histórias.
- **US1 (T005–T006)**: independente; é o MVP visual.
- **US2 (T007–T009)**: depende de T002–T004; T008 → T009.
- **US3 (T010–T013)**: depende de T002–T004; T011 → T012 → T013.
- **US4 (T014–T015)**: depende de T004; pode rodar em paralelo com US1/US2/US3 na implementação, mas os testes compartilham `FinanceScreenTest.kt`.
- **Polish (T016–T019)**: depende de todas as histórias.
- `strings.xml` (T003) e `docs/manual` (T018) podem rodar em paralelo com `FinanceScreen.kt`; evitar edições simultâneas no mesmo arquivo.

## Parallel Example

```text
T003 strings.xml  ||  T004 tokens/insets em FinanceScreen.kt
T008 grupo (tela) ||  T011 período (tela) — somente após T004, em sequência no mesmo arquivo
T018 manual       ||  T016 revisão de acessibilidade
```

## Implementation Strategy

1. **MVP (US1)**: corrigir a duplicidade e o resumo; já entrega valor visual sem mudar dados.
2. **Incremento 2 (US2)**: seletor de grupo + cartões com percentual/barra + vazios.
3. **Incremento 3 (US3)**: período, total, mês único e "Ver relatório completo".
4. **Incremento 4 (US4)**: histórico compacto.
5. **Finalização**: acessibilidade, validação no emulador, manual e APKs.
