# Contrato de UI — Tela «Miniaturas mais caras» (028)

**Feature**: 028-miniaturas-mais-caras-ux | **Data**: 2026-12-18
Contrato interno de UI (Compose). Segue `specs/027-colecao-composicao-ux/contracts/composition-ui.md` (base) e `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF02).

## 1. Estrutura da tela

1. **Topo**: seta voltar (`report_back`), título «Miniaturas mais caras» em 1 linha (`titleMaxLines = 1`, sem subtítulo), **ícone de filtro** com badge `activeFilterCount` (visível só se > 0), botão de ajuda (`HelpTopBarAction`).
2. **Lista rolável** (`PriceRankingTags.LIST`), nesta ordem:
   - **Resumo**: título «Resumo» e 3 `MetricCard` (Considerados, No ranking, Sem avaliação / Sem valor de aquisição) em linha com fonte < 130% (altura igual, rótulo até 2 linhas) ou 1 coluna com fonte ≥ 130%. Tags `PriceRankingTags.metric("considered"|"ranked"|"missing")`.
   - **Base de valor**: título «Base de valor» + linha rolável de chips com **Valor estimado** (padrão) e **Valor pago**; chip selecionado na cor de seleção do tema (ciano no escuro, laranja no claro), forma e peso diferentes. Tags `PriceRankingTags.base(base)`. Quando os chips não couberem, fade + seta (`ChevronRight`/`ChevronLeft`) na borda, que somem ao chegar ao fim daquele lado.
   - **Ordem**: título «Ordem» + linha rolável de chips com **Maior → menor** (padrão) e **Menor → maior**; mesmo visual e indicação de rolagem. Tags `PriceRankingTags.order(order)` (novas) — a linha pode manter a tag `ORDER` no contêiner.
   - **Erro de validação de filtro**: texto em `colorScheme.error` (quando houver).
   - **Vazio por filtro** (`filteredEmpty`): `ReportStateMessage(EmptyByFilter)` com «Limpar filtros».
   - **Notas e ranking** (quando há itens): aviso «Estimativa do colecionador — não é preço de mercado.» quando a base é «Valor estimado»; contagem de exemplares sem valor na base; título «Ranking» (`report_priciest_result_title`); cartões do ranking (até 5 sem `expanded`), botão «Ver todos (N)»/«Recolher» quando `items.size > 5` (`PriceRankingTags.seeAll()`).
   - **Origem** (`ORIGIN`): `ReportOriginNote` com base considerada, no ranking, saídas, filtros e base ativa.
3. **Barra fixa de exportação** (`PriceRankingTags.EXPORT_BAR`), abaixo da lista: `ReportExportBottomBar` com botão «Exportar relatório»; formatos PDF/CSV/XLSX em `ModalBottomSheet` (PDF marcado por padrão, «Continuar exportação», fechar sem exportar). Feedback só depois de gerar o arquivo. Respeita `safeDrawing`/`navigationBars`; a lista termina acima dela.
4. **`ModalBottomSheet` de filtros** (`PriceRankingTags.FILTER_SHEET`): título «Filtros», contador de ativos, seções recolhíveis Fabricante, Série, Escala, Variante, Localização, Condição (`ReportCollapsibleFilterGroup`), **Período** (De/Até em `dd/mm/aaaa`) e **Faixa de valor** (Mínimo/Máximo em R$), erro de validação no sheet, «Limpar filtros» sempre visível e «Concluir» (`FILTERS_DONE`).

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar funil | Abre o sheet com filtros e textos atuais; badge reflete filtros ativos (0..8). |
| Escolher dimensão no sheet | Aplica imediatamente (seleção única; tocar de novo desmarca); lista volta ao Top 5; indicadores, notas, ranking e origem atualizam. |
| Digitar período/faixa inválida | Mostra a mensagem atual no sheet e não aplica o filtro inválido; mantém o período/faixa anterior. |
| «Limpar filtros» | Zera as 8 dimensões, textos e erro; recolhe seções; lista volta ao Top 5; mantém base e ordem. |
| «Concluir» | Fecha o sheet; seleções e textos permanecem. |
| Tocar «Valor estimado»/«Valor pago» | Troca a base; recalcula ranking e indicadores; lista volta ao Top 5; nota de estimativa aparece/some conforme a base. |
| Tocar «Maior → menor»/«Menor → maior» | Troca a ordem; lista volta ao Top 5. |
| «Ver todos (N)» / «Recolher» | Alterna entre 5 primeiros e todos os itens; não altera dados nem exportação. |
| Tocar cartão | Abre a ficha do exemplar (`ExemplarDetail`); voltar preserva base, ordem, filtros e topo da lista. |
| «Exportar relatório» | Abre o sheet de formatos; «Continuar exportação» gera o arquivo com **todos** os itens e só então mostra sucesso; fechar sem confirmar não altera estado. |

## 3. Tags de teste

**Mantidas**: `report-priciest-list`, `report-priciest-order`, `report-priciest-origin`, `report-priciest-base-<BASE>`, `report-priciest-item-<id>`, `report-priciest-filter-<dimensão>-<valor>`, `report-priciest-filter-header-<dimensão>`, `report-priciest-filter-show-more-<dimensão>`, `report-priciest-metric-<key>`.

**Novas** (prefixo `report-priciest-`): `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `order-<DESC|ASC>`, `see-all`, `export-bar`. Reaproveitar as chaves de tag já usadas por `ReportExportBottomBar` para o sheet de formatos.

## 4. Acessibilidade e responsividade

- Alvos de toque ≥ 48 dp; `heading()` nos títulos; descrições semânticas nos ícones (voltar, funil, ajuda) e na foto (`report_priciest_photo_desc`).
- Título em 1 linha (redução automática do corpo para caber sem «…»); linhas de chips roláveis com indicação visual (fade + seta) e descrição acessível nas setas.
- Fonte ≥ 1.3: indicadores em 1 coluna; cartões e chips crescem sem corte; sheet e barra continuam utilizáveis em fonte até 200% no modo compacto.
- Compacto (360 dp), médio e expandido; retrato e paisagem; lista rola até o último cartão inteiramente visível acima da barra fixa.
- Temas claro e escuro via `MaterialTheme.colorScheme` e `LocalSelectionColors` (seleção de chips usa a cor de seleção do tema), sem cores fixas.
