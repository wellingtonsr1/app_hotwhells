# Contrato de UI — Tela «Duplicatas disponíveis» (029)

**Feature**: 029-duplicatas-disponiveis-ux | **Data**: 2026-12-18
Contrato interno de UI (Compose). Segue `specs/027-colecao-composicao-ux/contracts/composition-ui.md` (base), `specs/026-gastos-por-periodo-ux/contracts/spending-ui.md` e `specs/028-miniaturas-mais-caras-ux/contracts/ranking-ui.md` (consistência), e preserva `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF04).

## 1. Estrutura da tela

1. **Topo**: seta voltar (`report_back`), título «Duplicatas disponíveis» em 1 linha (`titleMaxLines = 1`, `fitTitle = true`, sem subtítulo; `titleMaxLines = 2` se `fontScale >= 1.3f`), **ícone de filtro** com badge `activeFilterCount` (visível só se > 0), botão de ajuda (`HelpTopBarAction`).
2. **Lista rolável** (`report-duplicates-list`), nesta ordem:
   - **Erro**: `ReportStateMessage` com «Tentar novamente» (comportamento atual).
   - **Carregando**: indicador atual.
   - **Coleção vazia sem filtros**: `ReportStateMessage(EmptyCollection)` atual.
   - **Vazio por filtro**: `ReportStateMessage(EmptyByFilter)` com «Limpar filtros» (comportamento atual).
   - **Resumo**: título «Resumo» (`heading()`) + 3 `MetricCard` — **Variantes duplicadas** (`groups.size`), **Exemplares adicionais** (`additionalExemplarCount`), **Exemplares disponíveis** (`availableExemplarCount`); em linha com fonte < 130% (3 cartões de altura igual) ou 1 coluna com fonte ≥ 130%. Linha de apoio «N grupos · M com exemplar disponível» (`report_duplicates_summary`). Tags `metric("groups")`, `metric("additional")`, `metric("available")`. `report-duplicates-metric-available` passa a representar «Exemplares disponíveis» (`availableExemplarCount`); o antigo valor «Com exemplar disponível» fica na linha de apoio, sem essa tag.
   - **Disponibilidade dos exemplares**: título `report_duplicates_availability_title` + contagem «N exemplares em grupos duplicados» (`report_duplicates_exemplars_count`) + cartão com 5 `ReportProgressRow` na ordem **Troca**, **Venda**, **Ambos**, **Não disponível**, **Sem oferta**, com contagem e barra proporcional ao total de exemplares em grupos (`availabilityCounts`). Tags `report-duplicates-availability` e `report-duplicates-availability-<TRADE|SALE|BOTH|UNAVAILABLE|NONE>`.
   - **Grupos**: título atual da secção (quando aplicável) + cartões dos grupos visíveis (`visibleGroups`). Cada cartão preserva foto (`ItemThumbnail`) com placeholder e descrição, fabricante, modelo em destaque, série/variante, total de exemplares, contagem disponível, aviso «sem exemplar disponível» quando `available == 0`, resumo de negociação ativa e **todas as linhas de exemplares visíveis** (código, condição, disponibilidade, preço pedido, negociação ativa, saída), com toque abrindo a ficha (`onOpenExemplar`). Tags atuais `group(id)` e `exemplar(id)` preservadas.
   - **Top 5**: quando `groups.size > 5`, botão «Ver todos (N)»/«Recolher» (tag `report-duplicates-see-all`, altura ≥ 48 dp) abaixo dos cartões.
   - **Origem e nota**: as duas `ReportOriginNote` atuais (`report-duplicates-origin` e `report-duplicates-note`) no fim da rolagem.
3. **Barra fixa de exportação** (`report-duplicates-export-bar`), abaixo da lista e fora dela: `Surface` tonal + `ReportExportBottomBar` com botão «Exportar relatório» (tag `report-duplicates-export`); formatos PDF/CSV/XLSX em `ModalBottomSheet` (PDF marcado por padrão, «Continuar exportação», fechar sem exportar). Desabilitada quando carregando, com erro ou filtro vazio, como hoje. Respeita `safeDrawing`/`navigationBars`; a lista termina acima dela.
4. **`ModalBottomSheet` de filtros** (tag `report-duplicates-filters-sheet`): título «Filtros», contagem de ativos, seções recolhíveis **Fabricante**, **Série** (inclui «Sem série»), **Escala**, **Variante**, **Localização**, **Condição** (`ReportCollapsibleFilterGroup`, com «Mostrar mais»/«Mostrar menos» onde já existe), «Limpar filtros» sempre visível e «Concluir» (tag `report-duplicates-filters-done`). Sem filtros novos.

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar funil | Abre o sheet com filtros atuais; badge reflete filtros ativos (0..6). |
| Escolher dimensão no sheet | Aplica imediatamente (seleção única; tocar de novo desmarca); lista volta ao Top 5; resumo, distribuição, grupos, origem e exportação atualizam. |
| «Limpar filtros» | Zera as 6 dimensões e recolhe a lista ao Top 5; mantém o sheet aberto até «Concluir»/gesto de fechar. |
| «Concluir» | Fecha o sheet; seleções permanecem. |
| «Ver todos (N)» / «Recolher» | Alterna entre 5 primeiros e todos os grupos; não altera indicadores, distribuição, exportação nem dados. |
| Tocar exemplar | Abre a ficha do exemplar; voltar preserva filtros e estado de apresentação. |
| Tocar foto/cartão | Não abre ação de negociação nem edição; a tela não altera ofertas, preços ou negociações. |
| «Exportar relatório» | Abre o sheet de formatos; «Continuar exportação» gera o arquivo com todos os grupos/exemplares e só então mostra sucesso; fechar sem confirmar não altera estado. |

## 3. Tags de teste

**Mantidas**: `report-duplicates-list`, `report-duplicates-export`, `report-duplicates-group-<id>`, `report-duplicates-exemplar-<id>`, `report-duplicates-filter-<dimensão>-<valor>`, `report-duplicates-filter-header-<dimensão>`, `report-duplicates-filter-more-<dimensão>` (tag real de `filterShowMore()`), `report-duplicates-metric-groups`, `report-duplicates-metric-available` (novo significado: Exemplares disponíveis).

**Novas** (prefixo `report-duplicates-`): `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `origin`, `note`, `metric-additional`, `availability`, `availability-<STATUS>`, `see-all`, `export-bar`. Reaproveitar as chaves de tag já usadas por `ReportExportBottomBar`/sheet de formatos.

## 4. Acessibilidade e responsividade

- Alvos de toque ≥ 48 dp; `heading()` nos títulos; descrições semânticas nos ícones (voltar, funil, ajuda) e na foto (descrição atual preservada).
- Título em 1 linha com redução automática do corpo para caber sem «…»; 2 linhas com fonte ≥ 130%.
- Fonte ≥ 1.3: indicadores em 1 coluna; cartões, linhas de exemplar, distribuição e sheet crescem sem corte; utilizável em fonte até 200% no modo compacto.
- Compacto (360 dp), médio e expandido; retrato e paisagem; lista rola até a última linha/nota inteiramente visível acima da barra fixa.
- Temas claro e escuro via `MaterialTheme.colorScheme` e `LocalSelectionColors`, sem cores fixas novas; contraste AA.
- Exportação com todos os resultados filtrados, incluindo grupos além do Top 5; respeita os filtros ativos.
