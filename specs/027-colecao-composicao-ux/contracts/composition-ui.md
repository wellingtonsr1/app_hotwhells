# Contrato de UI — Tela «Coleção por fabricante, série e escala» (027)

**Feature**: 027-colecao-composicao-ux | **Data**: 2026-12-17
Contrato interno de UI (Compose). Complementa `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF01) e segue o padrão de `specs/026-gastos-por-periodo-ux/contracts/spending-ui.md`.

## 1. Estrutura da tela

1. **Topo**: seta voltar (`report_back`), título curto «Composição da coleção» (até 2 linhas) com subtítulo «Por fabricante, série e escala» (atualizado em 2026-12-18; o cartão do hub usa o mesmo título curto e o título da exportação mantém o nome completo), **ícone de filtro** com badge `activeFilterCount` (visível só se > 0), botão de ajuda (`HelpTopBarAction`).
2. **Lista rolável** (`CompositionReportTags.LIST`), nesta ordem:
   - **Resumo**: título «Resumo» e 3 `MetricCard` (Modelos distintos, Exemplares, Grupos) em linha em fonte < 130% (altura igual, rótulo até 2 linhas) ou 1 coluna ≥ 130%. Tags `CompositionReportTags.metric("models"|"exemplars"|"groups")`.
   - **Agrupar por**: `LazyRow` com os 6 modos (Fabricante, Série, Escala, Fabricante e série, Fabricante e escala, Série e escala), chip selecionado com a cor de seleção do tema (ciano no escuro, laranja no claro — atualizado em 2026-12-18). A rolagem horizontal é indicada por esmaecimento e seta (`GROUPING_HINT_END`/`GROUPING_HINT_START`) que somem quando não há mais itens naquele lado. Tags `CompositionReportTags.grouping(grouping)`.
   - **Filtro vazio**: `ReportStateMessage(EmptyByFilter, onClearFilters)` como hoje.
   - **Drill-down** (quando `selectedGroup != null`): título, nome do grupo, botão voltar (`DRILLDOWN_BACK`), linhas de exemplar (`exemplar(id)`) tocáveis para abrir a ficha.
   - **Resultados** (quando não há drill-down e há grupos): título «Por grupo»; seletor «Proporcional» | «Legível»; gráfico `HorizontalBarChart` com todos os grupos; título «Grupos»; cartões dos grupos (até 5 sem `expanded`, todos com `expanded`); botão «Ver todos (N)»/«Recolher» quando `groups.size > 5`. Tag do botão: `CompositionReportTags.seeAll()`.
   - **Base de cálculo**: `ReportOriginNote` com base considerada (exemplares, saídas) e resumo de filtros.
3. **Barra fixa de exportação** (`CompositionReportTags.EXPORT_BAR`), abaixo da lista: `ReportExportPanel(compactFormatLabel = ...)` com PDF/CSV/XLSX e botão «Exportar relatório»; feedback só depois de gerar o arquivo. Respeita `navigationBars`/`safeDrawing`; a lista termina acima dela.
4. **`ModalBottomSheet` de filtros** (`CompositionReportTags.FILTER_SHEET`): título «Filtros», contador de ativos, as 6 seções `ReportCollapsibleFilterGroup` (Fabricante, Série, Escala, Variante, Localização, Condição), «Limpar filtros» sempre visível e «Concluir» (`CompositionReportTags.FILTERS_DONE`).

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar funil | Abre o sheet; badge reflete filtros ativos (0..6). |
| Escolher opção no sheet | Aplica imediatamente (seleção única; tocar de novo desmarca); resultados, indicadores e gráfico atualizam; lista volta ao Top 5. Critério por id de entidade; opções com rótulo original mesmo quando a grafia coincide com outra. |
| «Limpar filtros» | Zera as 6 dimensões; recolhe seções; mantém agrupamento; lista volta ao Top 5. |
| «Concluir» | Fecha o sheet; seleções permanecem. |
| Trocar agrupamento | Recalcula grupos; limpa grupo aberto; lista volta ao Top 5. |
| «Ver todos (N)» / «Recolher» | Alterna a exibição entre 5 primeiros e todos os grupos. |
| Tocar escala | Alterna `PROPORTIONAL`/`READABLE`; só a escala visual das barras muda; textos e percentuais iguais. |
| Tocar cartão de grupo | Abre o drill-down do grupo (comportamento atual). |
| Tocar exemplar | Abre a ficha do exemplar. |
| Voltar da ficha | Preserva agrupamento, filtros e grupo aberto (como hoje). |
| Exportar | Gera arquivo com todos os grupos e o resumo; só então mostra sucesso. |

## 3. Tags de teste

**Mantidas**: `report-composition-list`, `report-composition-drilldown-back`, `grouping-<GROUPING>`, `group-<key>`, `exemplar-<id>`, `filter-<dimensão>-<valor>`, `filter-header-<dimensão>`, `filter-more-<dimensão>`, `metric-<key>`, `report-composition-export`.

**Novas** (prefixo `report-composition-`): `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `scale-proportional`, `scale-legible`, `see-all`, `export-bar`.

## 4. Acessibilidade e responsividade

- Alvos de toque ≥ 48 dp; `heading()` nos títulos; rótulos semânticos nos ícones (funil, ajuda, voltar).
- Fonte ≥ 1.3: indicadores em 1 coluna; cartões e chips crescem sem corte; `LazyRow` de agrupamentos rolável.
- Compacto (360 dp), médio e expandido; retrato e paisagem; sem sobreposição da barra de exportação.
- Temas claro e escuro via `MaterialTheme.colorScheme` e `LocalSelectionColors`, sem cores fixas: ações/ barras usam `primary`; chips selecionados usam a cor de seleção do tema (ciano no escuro, laranja no claro).
