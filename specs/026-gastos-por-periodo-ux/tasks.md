# Tarefas: Tela "Gastos por período" (UX Aprimorada)

**Referências**: [spec.md](file:///d:/IA/app_hotwhells/specs/026-gastos-por-periodo-ux/spec.md) | [plan.md](file:///d:/IA/app_hotwhells/specs/026-gastos-por-periodo-ux/plan.md)

---

## Camada 1: Regras de Agregação e Formatação de Dados (`core/domain` & `core/data`)

- [ ] **T001** Implementar normalização canônica de fabricantes em `SpendingReport.kt` (unificando `"Hot Wheels"`, `"hotwheels"` e variações de caixa/espaçamento).
- [ ] **T002** Implementar normalização canônica de séries em `SpendingReport.kt` (tratando prefixo `"HW "` como em `"HW Race Day"`/`"Race Day"`, `"HW Celebration Racers"`/`"Celebration Racers"`, `"HW Screem Time"`/`"Screem Time"`).
- [ ] **T003** Garantir cálculo de `averageTicket` e consistência exata entre os totais do resumo e as listas agregadas (mês, fabricante, série).
- [ ] **T004** Criar helpers de concordância singular/plural (`1 compra` vs. `N compras`; `1 saída` vs. `N saídas`) e aplicar nos modelos/formatadores.
- [ ] **T005** Atualizar `SpendingReportTest.kt` com casos de teste para normalização, pluralização e consistência de totais.

---

## Camada 2: Integração com Filtros, Estado e Exportação (`SpendingViewModel.kt` & `ReportExport.kt`)

- [ ] **T006** Atualizar `SpendingUiState` em `SpendingViewModel.kt` com: `activeTab`, `barScaleMode`, `expandedTabs`, `selectedItemDetailKey`, `isFilterSheetOpen`, `isHelpModalOpen` e `activeFilterCount`.
- [ ] **T007** Implementar ações no `SpendingViewModel` para alternar abas, alternar escala (**Proporcional** / **Legível**), expandir/recolher Top 5, selecionar item para detalhes e abrir/fechar modais.
- [ ] **T008** Integrar aplicação e limpeza de filtros (`Fabricante`, `Série`, `Escala`, `Variante`, `Localização`, `Condição`, `Faixa de valor da base (R$)`) com recálculo imediato do relatório e atualização do *badge*.
- [ ] **T009** Garantir emissão de feedback visual de confirmação após conclusão da exportação (`PDF`, `CSV`, `XLSX`) via `ReportExport.kt`.

---

## Camada 3: Componentização de UI, Modal e Abas (`SpendingScreen.kt` & `ReportComponents.kt`)

- [ ] **T010** Aplicar paleta dark (`#0b0b0c` / `#121214`) e cor de destaque única em coral (`#ff6b6b`), removendo o azul ciano da tela.
- [ ] **T011** Refatorar o cabeçalho com seta de voltar, título **"Gastos por período"**, botão `?` (abrindo modal explicativo das regras de cálculo) e botão **"Filtrar"** com *badge*.
- [ ] **T012** Substituir a grade vertical de períodos por `LazyRow` de chips horizontais roláveis com destaque em coral (`#ff6b6b`).
- [ ] **T013** Refatorar os cartões de resumo (**Total gasto** e **Compras** + indicador neutro `N sem valor informado`) e ajustar o bloco **Comparação com o período anterior** para tom informativo/neutro quando `sem base de comparação`.
- [ ] **T014** Implementar `ModalBottomSheet` de filtros com todos os campos e botão **"Limpar filtros"** com contraste adequado no estado desabilitado.
- [ ] **T015** Implementar navegação por abas (**Por mês**, **Por fabricante**, **Por série**), limite inicial **Top 5** com botão **"Ver todas"** / **"Recolher"**, alternância de escala (**Proporcional** vs. **Legível**) e expansão por toque para exibir *ticket médio*.
- [ ] **T016** Revisar rodapé da base considerada e seção de **Exportação** (`PDF`, `CSV`, `XLSX` + botão **Exportar relatório** + feedback visual).

---

## Camada 4: Testes de UI e Validação Final

- [ ] **T017** Atualizar `SpendingReportUiTest.kt` cobrindo chips de período, modal `?`, *bottom sheet* de filtros, abas, **Ver todas**, escala **Proporcional**/**Legível**, concordância `1 compra`/`1 saída` e exportação.
- [ ] **T018** Executar testes unitários (`testDebugUnitTest`) e instrumentados/UI (`SpendingReportUiTest`) validando todos os critérios de aceite.
