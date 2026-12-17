# Plano de Implementação: Tela "Gastos por período" (UX Aprimorada)

**Spec**: [spec.md](file:///d:/IA/app_hotwhells/specs/026-gastos-por-periodo-ux/spec.md)
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)

---

## 1. Camada de Domínio e Regras de Agregação (`core/domain`)

1. **Normalização de Categorias** (`SpendingReport.kt` / helper de normalização):
   - Criar função pura para normalização de chave de fabricante (trim, lowercase, remoção de espaços extras para mapear `"hotwheels"` e `"Hot Wheels"` para `"Hot Wheels"`).
   - Criar função pura para normalização de séries (remoção opcional de prefixo `"HW "` na chave de agrupamento, mantendo rótulo canônico consistente para `"HW Race Day"` / `"Race Day"`, `"HW Celebration Racers"` / `"Celebration Racers"`, `"HW Screem Time"` / `"Screem Time"`).
2. **Métricas Complementares**:
   - Garantir que cada item agregado (mês, fabricante, série) exponha `totalAmount`, `count`, e `averageTicket` (`totalAmount / count` quando `count > 0`).
   - Garantir que a soma dos itens de cada aba seja consistente com o resumo (`totalSpent`, `purchaseCount`, `missingPriceCount`).
3. **Formatação e Concordância**:
   - Centralizar helpers de pluralização (`formatPurchasesCount(count)`, `formatOutputsCount(count)`) para uso na UI e no rodapé.

---

## 2. Camada de Estado e ViewModel (`app/feature/reports/SpendingViewModel.kt`)

1. **Estado de UI (`SpendingUiState`)**:
   - Adicionar `activeTab: SpendingTab` (`BY_MONTH`, `BY_MANUFACTURER`, `BY_SERIES`).
   - Adicionar `barScaleMode: BarScaleMode` (`PROPORTIONAL`, `READABLE`).
   - Adicionar `expandedTabs: Set<SpendingTab>` para controlar o estado **Top 5** vs. **Ver todas**.
   - Adicionar `selectedItemDetailKey: String?` para controlar o item expandido/tocado com detalhes complementares (*ticket médio*).
   - Adicionar `isFilterSheetOpen: Boolean` e `isHelpModalOpen: Boolean`.
   - Expor `activeFilterCount: Int` calculado a partir dos filtros ativos.
2. **Integração com Filtros e Exportação**:
   - Garantir que aplicar/limpar filtros no *bottom sheet* atualize imediatamente o resumo, a comparação com período anterior, as 3 abas e o rodapé.
   - Manter o fluxo de exportação (`PDF`, `CSV`, `XLSX`) via `ReportExport.kt` emitindo estado de confirmação visual (ex.: Snackbar/banner de sucesso) ao concluir.

---

## 3. Camada de UI, Modais e Abas (`app/feature/reports/SpendingScreen.kt` e `ReportComponents.kt`)

1. **Tema e Paleta**:
   - Fundo `#0b0b0c` / superfícies `#121214`, destaque único em coral `#ff6b6b` (substituindo qualquer ocorrência de azul ciano).
2. **Cabeçalho**:
   - Seta de voltar, título **"Gastos por período"**, botão `?` (abre `HelpRulesDialog`) e botão **"Filtrar"** com *badge* de `activeFilterCount`.
3. **Seletor de Período**:
   - `LazyRow` com `FilterChip`s horizontais roláveis, destaque em `#ff6b6b`.
4. **Resumo e Comparação**:
   - Dois cards lado a lado (**Total gasto** e **Compras** + indicador neutro `N sem valor informado`).
   - Bloco **Comparação com o período anterior** com estado neutro/informativo quando `sem base de comparação` (sem cor vermelha de alerta).
5. **Abas, Barras e Detalhes**:
   - `TabRow` / `SegmentedButton` para **Por mês**, **Por fabricante**, **Por série**.
   - Alternância **Proporcional** vs. **Legível** (ex.: escala logarítmica ou raiz quadrada normalizada no modo Legível para dar visibilidade a valores baixos).
   - Limite inicial de 5 itens com botão **"Ver todas"** / **"Recolher"**.
   - Toque na linha revela *ticket médio* e participação.
6. **Bottom Sheet de Filtros**:
   - `ModalBottomSheet` contendo `Fabricante`, `Série`, `Escala`, `Variante`, `Localização`, `Condição`, `Faixa de valor da base (R$)` e botão **"Limpar filtros"** com contraste adequado quando desabilitado.
7. **Rodapé e Exportação**:
   - Rodapé transparente com critérios da base e pluralização correta.
   - Seção **Exportação** (`PDF`, `CSV`, `XLSX`) + botão **Exportar relatório** com feedback visual.

---

## 4. Verificação e Testes

- **Unitários (`core:domain`)**: `SpendingReportTest.kt` cobrindo normalização de `"Hot Wheels"`/`"hotwheels"`, prefixos `"HW "`, cálculo de *ticket médio* e consistência de totais.
- **UI (`app/androidTest`)**: `SpendingReportUiTest.kt` cobrindo seleção de chips de período, abertura do modal de ajuda e *bottom sheet* de filtros, troca de abas, **Ver todas**, alternância **Proporcional**/**Legível**, concordância `1 compra`/`1 saída` e feedback de exportação.
