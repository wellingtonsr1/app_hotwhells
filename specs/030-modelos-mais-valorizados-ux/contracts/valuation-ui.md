# Contrato de UI — Tela «Modelos mais valorizados» (030)

**Feature**: 030-modelos-mais-valorizados-ux | **Data**: 2026-12-19
Contrato interno de UI (Compose). Segue `specs/027-colecao-composicao-ux/contracts/composition-ui.md` (base), `specs/026-gastos-por-periodo-ux/contracts/spending-ui.md`, `specs/028-miniaturas-mais-caras-ux/contracts/ranking-ui.md` e `specs/029-duplicatas-disponiveis-ux/contracts/duplicates-ui.md` (consistência), e preserva `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF05).

## 1. Estrutura da tela

1. **Topo** (`SubscreenTopBar`): seta voltar (`report_back`), título «Modelos mais valorizados» (`titleMaxLines = 1` com fonte < 1.3; `2` com fonte ≥ 1.3; `fitTitle = true`; sem «…»), subtítulo «Valorização da coleção», **funil** (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` (visível só se > 0; tag `report-valuations-filters-badge`), botão de ajuda (`HelpTopBarAction`).
2. **Barra fixa de exportação** (`report-valuations-export-bar`): `Surface` tonal abaixo da lista, fora do `LazyColumn`, com `ReportExportBottomBar` e botão «Exportar relatório» (tag atual `report-valuations-export`, altura ≥ 48 dp). Desabilitada em carregando/erro/sem coleção/filtro vazio; presente no estado normal. Formatos em `ModalBottomSheet` do componente (PDF marcado por padrão, CSV, XLSX; «Continuar exportação»; fechar sem exportar).
3. **Conteúdo rolável** (`report-valuations-list`, `rememberLazyListState`, `weight(1f)`), nesta ordem:
   - **Estados**: carregando, erro + «Tentar novamente», coleção vazia (sem exemplares) e filtro vazio + «Limpar filtros» com `ReportStateMessage` atuais.
   - **Resumo**: título «Resumo» (`heading()`) + 6 `MetricCard` na ordem atual: Com base completa (`metric("complete")`), Valorizados (`metric("appreciated")`), Desvalorizados (`metric("depreciated")`), Estáveis (`metric("stable")`), Sem dados suficientes (`metric("insufficient")`), Datas inconsistentes (`metric("inconsistent")`); valor em destaque. Colunas: fonte < 1.3 → 3; fonte ≥ 1.3 → 1 em compacto, 2 em médio/expandido.
   - **Ordenar por**: título `report_valuations_order_label` + linha rolável com `HorizontalScrollHintBox` e 2 `FilterChip`s — «Variação percentual» (`order("PERCENT")`), «Variação absoluta» (`order("ABSOLUTE")`); seleção na cor de seleção do tema.
   - **Ranking**: título «Ranking» (`report_valuations_result_title`) + legenda da barra (`report-valuations-bar-legend`), depois cartões dos exemplares visíveis (`visibleItems`):
     - Tag do cartão `report-valuations-item-<exemplarId>`; corpo clicável abre a ficha (`onOpenExemplar`).
     - Recolhido: posição (`1º`, `2º`, …), foto `ItemThumbnail` (descrição/placeholder atuais), modelo em destaque, fabricante · série (ou «Sem série»), escala, «Valor de aquisição: …» (ou ausência), «Valor atual estimado: …» (ou ausência), «Variação absoluta: …», «Variação percentual: … · valorização|desvalorização|estável» (ou «não calculável (aquisição igual a zero)»), barra, «Saída» se aplicável e chevron.
     - Barra: `ProgressBar` 8 dp, trilho neutro e preenchimento coral proporcional ao maior percentual positivo do ranking; itens ≤ 0/não calculáveis com trilho vazio; descrição acessível com percentual e base; sem positivos → legenda «Sem valorização positiva no ranking».
     - Expandido (chevron com tag `report-valuations-expand-<id>`, descrição «Expandir»/«Recolher», alvo ≥ 48 dp): acrescenta variante, código interno, período aquisição → avaliação, fonte da avaliação (se houver) e linha «Base: valor atual estimado − custo de aquisição». Nenhum campo some do cartão.
   - **Top 5**: se `items.size > 5`, botão «Ver todos (N)»/«Recolher» (tag `report-valuations-see-all`, altura ≥ 48 dp) abaixo dos cartões.
   - **Sem dados financeiros**: quando `report.items` estiver vazio e houver exclusões, mostrar o aviso `report_valuations_no_financial_data` («Não há valor de aquisição e avaliação atual suficientes para calcular valorização. Veja os exemplares fora do ranking.») antes da seção «Fora do ranking».
   - **Fora do ranking** (se houver exclusões): título «Fora do ranking» + cartões compactos (tag `report-valuations-exclusion-<id>`) com modelo · código, motivo («Sem avaliação», «Sem valor de aquisição» ou «Datas inconsistentes: aquisição X · avaliação Y»), datas e «Saída»; sem posição, barra, chevron ou clique.
   - **Origem e nota**: `ReportOriginNote` atuais (considerados, no ranking, saídas, filtros; nota da base/estimativa/custo zero) no fim da rolagem, acima da barra fixa.
4. **`ModalBottomSheet` de filtros** (tag `report-valuations-filters-sheet`): título «Filtros», contagem de ativos, seções recolhíveis na ordem atual — Fabricante, Série (inclui «Sem série»), Escala, Variante, Localização, Condição, Período pela data da avaliação atual (De/Até), Faixa de valor atual estimado (mín./máx.) — com «Mostrar mais (N)»/«Mostrar menos», «Limpar filtros» sempre visível e «Concluir» (tag `report-valuations-filters-done`). Erro de validação visível dentro do sheet. Rolagem vertical e insets de teclado/navegação respeitados. Sem filtros novos.
5. **Largura**: em telas largas, o corpo (Resumo, chips, cartões, exclusões, origem) fica em 1 coluna com largura útil máxima de 720 dp centralizada; topo e barra de exportação usam a largura da tela com conteúdo interno alinhado.

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar funil | Abre o sheet com filtros e textos atuais; badge reflete o filtro válido aplicado (0..8). |
| Selecionar dimensão no sheet | Aplica imediatamente (seleção única; tocar de novo desmarca); recolhe Top 5 e cartões expandidos; atualiza indicadores, ranking, exclusões, origem, legenda e exportação. |
| «Limpar filtros» | Limpa filtros, textos e erros; recolhe Top 5 e cartões; sheet permanece aberto até «Concluir»/fechar. |
| «Concluir» | Fecha o sheet; mantém último filtro válido e seleções; se houver erro, texto e mensagem ficam guardados para reabrir. |
| «Ver todos (N)» / «Recolher» | Alterna entre 5 primeiros e todos os exemplares; não altera indicadores, posições, exclusões nem exportação. |
| Tocar no corpo do cartão | Abre a ficha do exemplar; voltar preserva filtros, ordem, Top 5 aberto, cartões expandidos e rolagem. |
| Tocar no chevron | Alterna o cartão entre recolhido e expandido; não abre a ficha. |
| «Exportar relatório» | Abre o sheet de formatos; «Continuar exportação» gera o arquivo com todos os exemplares e exclusões filtrados e só então mostra sucesso; fechar sem confirmar não altera estado. |

## 3. Tags de teste

**Mantidas**: `report-valuations-list`, `report-valuations-export`, `report-valuations-order-<PERCENT|ABSOLUTE>`, `report-valuations-item-<id>`, `report-valuations-filter-<dimensão>-<valor>`, `report-valuations-filter-header-<dimensão>`, `report-valuations-filter-more-<dimensão>`, `report-valuations-metric-<complete|appreciated|depreciated|stable|insufficient|inconsistent>`.

**Novas** (prefixo `report-valuations-`): `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `see-all`, `expand-<id>`, `exclusion-<id>`, `export-bar`, `bar-legend`. Reaproveitar as tags internas do sheet de formatos de `ReportExportBottomBar`.

## 4. Acessibilidade e responsividade

- Alvos ≥ 48 dp (funil, ajuda, voltar, chips, chevron, «Ver todos», «Concluir», exportar); `heading()` nos títulos de seção; descrições semânticas em funil/badge, chevron («Expandir»/«Recolher»), foto (descrição atual).
- Barra com descrição acessível do percentual e da base; informação nunca só por cor (sinais e textos «valorização», «desvalorização», «estável», «não calculável», «Saída»).
- Título em 1 linha sem «…» com fonte normal e até 2 linhas com fonte ≥ 1.3, sem sobrepor funil/ajuda; subtítulo visível.
- Fonte até 200% no modo compacto: cartões, sheet e barra crescem sem corte; última linha e nota acessíveis acima da barra fixa.
- Compacto (360 dp), médio e expandido; retrato e paisagem; resumo adapta colunas à classe de janela; ranking em 1 coluna com máximo 720 dp.
- Temas claro e escuro via tokens/`LocalSelectionColors`; contraste AA; sem cores fixas novas.
- Exportação com todos os itens filtrados (além do Top 5), resumo, 12 + 6 colunas e nota; feedback só após gerar o arquivo.
