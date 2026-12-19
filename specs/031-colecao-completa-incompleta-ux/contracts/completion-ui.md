# Contrato de UI — Tela «Coleção completa versus incompleta» (031)

**Feature**: 031-colecao-completa-incompleta-ux | **Data**: 2026-12-19
Contrato interno de UI (Compose). Segue `specs/027-colecao-composicao-ux/contracts/composition-ui.md` (base visual) e os padrões de `specs/026-gastos-por-periodo-ux/contracts/spending-ui.md`, `specs/029-duplicatas-disponiveis-ux/contracts/duplicates-ui.md` e `specs/030-modelos-mais-valorizados-ux/contracts/valuation-ui.md`; preserva `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF06).

## 1. Estrutura da tela

1. **Topo** (`SubscreenTopBar`): seta voltar (`report_back`), título curto «Completude» (`report_completion_header_title`; `titleMaxLines = 1`; `fitTitle = true`; sem «…»; sem subtítulo), **funil** (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` (visível só se > 0; tag `report-completion-filters-badge`) e botão de ajuda (`HelpTopBarAction`). O nome completo «Coleção completa versus incompleta» (`report_completion_title`) continua na lista de relatórios, na ajuda, no manual e no título do relatório exportado.
2. **Barra fixa de exportação** (`report-completion-export-bar`): `Surface` tonal abaixo da lista, fora do `LazyColumn`, com `ReportExportBottomBar` e botão «Exportar relatório» (tag atual `report-completion-export`, altura ≥ 48 dp). Desabilitada em carregando/erro/coleção vazia/filtro vazio; presente no estado normal. Formatos em `ModalBottomSheet` do componente (PDF marcado por padrão, CSV, XLSX; fechar sem exportar não altera estado).
3. **Conteúdo rolável** (`report-completion-list`, `rememberLazyListState`, `weight(1f)`), nesta ordem:
   - **Estados**: carregando, erro + «Tentar novamente», coleção vazia (sem coleções e sem séries) e filtro vazio + «Limpar filtros» com `ReportStateMessage` atuais.
   - **Resumo**: título «Resumo» (`heading()`) + `MetricCard` (valor primeiro) na ordem: «Coleções analisadas» (`metric(\"total\")`), «Completas» (`complete`), «Incompletas» (`incomplete`), «Sem definição» (`undefined`), «Dados insuficientes» (`insufficient`), «Exemplares esperados» (`expected`), «Exemplares adquiridos» (`acquired`). Colunas: fonte < 1.3 → 3; fonte ≥ 1.3 → 1 em compacto, 2 em médio/expandido. Contadores e totais sobre **todas** as coleções ativas, mesmo com filtro.
   - **Completude geral** (`report-completion-overall`): percentual em destaque (tag `overall-percent`) e barra `ProgressBar` 8 dp com trilho neutro e preenchimento coral; legenda que identifica a base («Exemplares adquiridos de exemplares esperados · coleções completas e incompletas»). Só coleções com situação `COMPLETA` ou `INCOMPLETA`; sem base (`knownSum ≤ 0`) mostra «—» e nenhuma barra. Nunca é média simples de percentuais.
   - **Ordenar por**: título `report_completion_order_label` + `HorizontalScrollHintBox` com 2 `FilterChip`s — «Alfabética» (`order(\"ALPHABETICAL\")`, padrão) e «Maior percentual» (`order(\"PERCENT\")`); seleção nas cores de seleção do tema.
   - **Por grupo / lista de coleções**: cartões (`collection(id)`, tag atual) em 1 coluna:
     - **Recolhido**: nome em destaque (`titleMedium`); situação textual (`Completa`, `Incompleta`, `Sem definição`, `Dados insuficientes`); percentual («80%» ou «—»); «X de Y exemplares» quando `known > 0`; barra proporcional ao percentual real quando `percent != null`; «N exemplares faltantes» quando `missingUnits > 0`; ícone de expandir/recolher (`expand(id)`, descrição «Expandir»/«Recolher», alvo ≥ 48 dp); botão «Abrir coleção» (`openCollection(id)`, tag atual) sempre visível no rodapé.
     - **Expandido**: acrescenta as métricas atuais («Itens: … · Unidades esperadas: … · Adquiridas: … · Faltantes: …») e as listas «Faltantes» e «Adquiridos» com as strings atuais (`report_completion_item_missing`, `report_completion_item_acquired`). Nenhum campo some do cartão.
     - Toque no cartão (fora do botão «Abrir coleção») alterna recolhido/expandido; o botão abre a coleção (`onOpenCollection`).
     - Barra: fração = `percent / 100f`; descrição acessível «Nome, situação, P% de completude, X de Y exemplares» (ou «completude não calculável» quando nulo). Sem barra quando `percent == null`.
   - **Séries sem definição de itens esperados**: cabeçalho recolhível (`series-toggle`, ≥ 48 dp, título atual + contagem + chevron), fechado por padrão; ao abrir, lista fabricante · série no formato atual (`report_completion_series_line`). Sem percentual nem barra.
   - **Origem e nota**: `ReportOriginNote` atuais (coleções analisadas, séries sem definição, filtros; nota de histórico) no fim da rolagem, acima da barra fixa.
4. **`ModalBottomSheet` de filtros** (tag `report-completion-filters-sheet`): título «Filtros», seção «Situação da coleção» com chips de seleção única «Todos» (`filter(null)`), «Completa», «Incompleta», «Sem definição», «Dados insuficientes» (tags `filter(STATUS)` atuais); aplicação imediata; «Limpar filtros» sempre visível e «Concluir» (`report-completion-filters-done`); rolagem vertical e insets respeitados. Sem filtros novos.
5. **Largura**: em telas largas, o corpo fica em 1 coluna com largura útil máxima de 720 dp centralizada; topo e barra de exportação usam a largura da tela com conteúdo interno alinhado.

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar funil | Abre o sheet com o filtro atual; badge mostra 1 quando ativo, oculto quando nulo. |
| Selecionar situação no sheet | Aplica imediatamente; recolhe cartões expandidos; atualiza lista, estados, origem e exportação. Resumo/Completude geral não mudam (sempre todas as coleções ativas). |
| «Limpar filtros» | Remove filtro e recolhe cartões; sheet permanece aberto até «Concluir»/fechar. |
| «Concluir» | Fecha o sheet; mantém o filtro aplicado. |
| Tocar no cartão / chevron | Alterna o cartão entre recolhido e expandido; não abre a coleção. |
| «Abrir coleção» | Navega para a coleção (`onOpenCollection`); voltar preserva filtro, ordem, cartões expandidos, séries e rolagem. |
| Tocar no cabeçalho de séries | Expande/recolhe a lista de séries sem definição. |
| «Exportar relatório» | Abre o sheet de formatos; gerar o arquivo exporta todos os resultados filtrados (7 + 2 colunas) e só então confirma sucesso. |

## 3. Tags de teste

**Mantidas**: `report-completion-list`, `report-completion-export`, `report-completion-filter-<STATUS|ALL>`, `report-completion-order-<ALPHABETICAL|PERCENT>`, `report-completion-collection-<id>`, `report-completion-open-<id>`, `report-completion-metric-<complete|incomplete|undefined|insufficient>`.

**Novas** (prefixo `report-completion-`): `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `expand-<id>`, `series-toggle`, `overall`, `overall-percent`, `export-bar`, e `metric-<total|expected|acquired>`. Removida: `report-completion-filter-header-status` (o sheet tem seção única, sem recolhimento).

## 4. Acessibilidade e responsividade

- Alvos ≥ 48 dp (funil, ajuda, voltar, chips, cartão/chevron, «Abrir coleção», «Concluir», exportar, cabeçalho de séries); `heading()` nos títulos de seção; descrições semânticas em funil/badge, chevron («Expandir»/«Recolher»), barras e seção de séries.
- Barra com descrição acessível do percentual e das unidades; estado e percentual sempre em texto (nunca só cor).
- Título «Completude» em 1 linha, sem «…», sem sobrepor funil/ajuda; sem subtítulo (removido após revisão visual).
- Fonte até 200% no modo compacto: cartões, sheet e barra crescem sem corte; última linha, séries e nota acessíveis acima da barra fixa.
- Compacto (360 dp), médio e expandido; retrato e paisagem; resumo adapta colunas à classe de janela; lista em 1 coluna com máximo 720 dp.
- Temas claro e escuro via tokens/`LocalSelectionColors`; contraste AA; sem cores fixas novas.
- Exportação com todos os resultados filtrados, resumo, 7 + 2 colunas e notas; feedback só após gerar o arquivo.
