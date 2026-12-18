# Research — Spec 026: Gastos por período (UX/UI)

**Feature**: 026-gastos-por-periodo-ux | **Data**: 2026-12-17

## R1 — Estado atual da feature 025 (inventário real do código)

| Recurso existente (025) | Onde está hoje |
|---|---|
| Cabeçalho com voltar + título (2 linhas) + ajuda contextual | `SubscreenTopBar` + `HelpTopBarAction` (`SpendingScreen.kt` ~L145) |
| Ajuda contextual (navega para a tela de ajuda) | `HelpTopBarAction` |
| Período em chips (7 presets) + campos de data do personalizado | `PeriodSection` (grade de 2 colunas; `SpendingTags.period`) |
| Filtros inline recolhíveis: fabricante, série, escala, variante, localização, condição, faixa de valor | `FilterSection` + `DimensionChips` + `ReportCollapsibleFilterGroup` |
| «Limpar filtros» | `FilterSection` → `clearAll` → `SpendingViewModel.clearFilters` |
| Validação de data/valor com mensagem | `SpendingViewModel.applyCustomDates/applyValueTexts` + `filterErrorRes` |
| Indicadores: Total gasto, Compras, Sem valor informado | `Indicators` + `MetricCard` |
| Comparação com período anterior (valor anterior, diferença, variação ou «sem base») | `ComparisonSection` |
| Rankings: Por mês, Por fabricante, Por série (barras horizontais clicáveis) | 3 × `HorizontalBarChart` |
| Escala Legível (raiz quadrada) já implementada no componente | `reportBarFraction(value, max, legible)` |
| Normalização de fabricante/série (só exibição, em memória) | `SpendingNameNormalizer`, `SpendingGroup.normalized` |
| Ticket médio por grupo/mês | `SpendingGroup.averageTicketCents`, `SpendingMonth.averageTicketCents` |
| Drill-down do grupo (aquisições) e abertura da ficha | `DrillDownHeader`, `AcquisitionRow`, `onOpenExemplar` |
| «Sem valor informado» (lista expansível de itens) | `WithoutValueHeader`, `WithoutValueRow` |
| Base de cálculo (período ativo, consideradas, saídas, filtros, vendas/trocas) | `OriginSection` + `ReportOriginNote` |
| Exportação PDF/CSV/XLSX com SAF, progresso, sucesso/falha | `ReportExportPanel` + `rememberReportExportController` (`ReportExport.kt`) |
| Preparação do conteúdo exportado (todas as tabelas, sem Top 5) | `spendingExportSpec` |
| Estado que sobrevive à recriação (período, filtros, drill) | `SavedStateHandle` no `SpendingViewModel` |
| Estados de carregamento, erro, base vazia, vazio por filtro | `ReportStateMessage` |
| Testes existentes | `SpendingReportTest.kt`, `SpendingReportUiTest.kt`, `ReportBenchmarkTest.kt` |

**Conclusão:** a maior parte do domínio previsto na 026 já existe. O trabalho da 026 fica na camada
`SpendingViewModel` + `SpendingScreen` (Estado de UI e apresentação), sem mudar cálculo.

## R2 — Normalização de nomes (conflito RF-05 × 4.5 resolvido)

- **Decisão:** unificação apenas de exibição; nada é gravado. Já é assim: `SpendingReportCalculator.buildGroups` agrupa em memória por chave normalizada e o rótulo canônico é escolhido só para exibição (`canonicalLabel`).
- **Rationale:** preserva o RF-05 e cumpre a diretriz 4.5. Dados persistidos não mudam.
- **Alternativas:** gravar nome canônico (rejeitada: altera dados sem aprovação); remover unificação (rejeitada: perde RF-05 aprovado).
- **Ação na UI:** mostrar marca discreta «unificado» nos grupos com `normalized = true` e o rótulo original de cada item nos detalhes/drill-down (já usa `item.manufacturerName`/`seriesName`).

## R3 — Modo de escala inicial e fórmula

- **Decisão:** `BarScaleMode.PROPORTIONAL` como padrão, não persistido; «Legível» usa a raiz quadrada já existente em `reportBarFraction(..., legible = true)`.
- **Rationale:** modo proporcional não distorce a leitura; escala legível ajuda valores baixos sem mudar valores textuais exibidos.

## R4 — Exportação em barra fixa no rodapé

- **Decisão:** usar `Scaffold.bottomBar` (ou `Box` + `align(Alignment.BottomCenter)`) com a barra de exportação compacta (`ReportExportPanel(compactFormatLabel = ...)` já suporta a variante de uma linha) e reservar `contentPadding` inferior no `LazyColumn` igual à altura da barra + insets de navegação.
- **Rationale:** resolve o item 4.3.12 e evita sobreposição. O `Scaffold` já cuida de `WindowInsets`; a tela continua com `safeDrawing`.
- **Alternativas:** manter a exportação só no fim da rolagem (rejeitada pelo usuário em clarify); barra fixa só em celulares (rejeitada).
- **Feedback:** o controlador atual só define `createdFile` depois de gravar o arquivo (feedback após geração efetiva). A barra fixa deve mostrar o feedback (sucesso/falha) em cartão/banner acima da barra ou via `Snackbar` — sem cobrir os resultados.

## R5 — Filtros em `ModalBottomSheet`

- **Decisão:** mover `FilterSection` para um `ModalBottomSheet` acionado por ícone de filtro no topo, com `activeFilterCount` no badge. A contagem já pode ser derivada de `state.filter` (8 campos) mais o período fora do padrão, conforme `filtersActive` atual.
- **Rationale:** libera espaço vertical, mantém todos os filtros. Estados de texto (`customFromText`, etc.) já vivem no ViewModel; fechar o sheet não perde dados.
- **Alternativas:** manter filtros inline (rejeitada: ocupa espaço); tela separada de filtros (mais mudança estrutural).

## R6 — Abas e Top 5

- **Decisão:** `TabRow`/`PrimaryTabRow` com 3 abas; cada aba mostra Top 5 por padrão com `Ver todos (N)` / `Recolher`. Estado `expandedTabs` e `selectedTab` na tela/ViewModel. O `drill-down` continua existindo (`openGroup`) e é acionado pelo toque no cartão.
- **Rationale:** a lista completa continua no `report.by*`; exportação usa `state.report` inteiro (`spendingExportSpec`), então nunca é limitada ao Top 5.
- **Alternativas:** paginação (desnecessária; listas pequenas).

## R7 — Comparação sem base

- **Decisão:** exibir cartão neutro com «Sem base de comparação (primeiro período registrado)» quando `comparison == null` ou `percentTenths == null`; não usar cor de erro nem «0%».
- **Rationale:** cumpre 4.3.4 sem inventar variação.

## R8 — Design tokens e tema

- **Decisão:** usar `MaterialTheme.colorScheme` (primary = coral do tema da app) e não fixar cores hexadecimais na tela, para funcionar nos temas claro e escuro. Manter a paleta existente do app sem alterar o tema global (restrição 4.5).
- **Rationale:** o tema atual já usa coral como `primary`; hardcode quebraria modo claro. Conferir contraste ≥ 4.5:1 (IV.6).

## R9 — Responsividade (Artigo VII, V.10)

- **Decisão:** coluna única em compacto; em largura ≥ 600 dp (média/expandida), cartões de resumo lado a lado e conteúdo com largura máxima confortável. Testar compacto (360 dp) e uma classe maior no instrumentado ou registrar evidência de execução.
- **Rationale:** cumpre VII.12 e V.10 sem novas dependências (R.17: já existe `material3-window-size-class` no projeto).

## R10 — Testes

- **Decisão:** ampliar `SpendingReportUiTest.kt` para: badge de filtros, sheet de filtros, chips roláveis, abas, Top 5/Ver todos, escala Proporcional/Legível, detalhes (ticket médio/participação), comparação sem base, barra fixa sem sobreposição, concordância `1 compra`/`1 saída`. Manter os 5 testes atuais verdes.
- **Rationale:** critérios de aceite 11 e 12 da diretriz.

## R11 — Imagens de referência (nota acrescentada à spec)

- **Decisão:** usar as imagens anexadas só para orientar organização, hierarquia, espaçamentos, cartões, abas, rankings e exportação; o escopo funcional vem da implementação da 025.
- **Rationale:** a spec registra que as imagens não representam todas as funcionalidades existentes. Recursos ausentes nas imagens (ex.: variante, localização, condição, faixa de valor, lista «Sem valor informado», campos de data do personalizado) continuam disponíveis.
- **Detalhes visuais adotados:** pílula «N sem valor informado» no topo do resumo; cartão de comparação em duas colunas com pílula de aviso informativa (âmbar, não erro); abas segmentadas; nota de nomes normalizados + seletor de escala na mesma linha; cartões de ranking agrupados em um contêiner com divisórias; «Ver todos (N)» de largura total; base em pílula contornada; rodapé de exportação com formatos à direita e botão coral de largura total.
