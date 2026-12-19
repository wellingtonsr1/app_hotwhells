# Plano de Implementação: Tela «Coleção completa versus incompleta» (UX/UI — spec 031)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/completion-ui.md](contracts/completion-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025–030; branch da feature: `031-colecao-completa-incompleta-ux`
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)
**Base visual**: **Composição da coleção** (027); referência complementar 026 e padrões de 029/030

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`, JDK 17.
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3 (`ModalBottomSheet`), Hilt, Lifecycle ViewModel Compose, `LocalWindowSizeClass` existente. **Sem dependências novas.**
**Storage**: Não altera banco, schema, migrações ou consultas. Filtro e ordem continuam no `SavedStateHandle` com as chaves atuais `report_completion_status` e `report_completion_order`. Exportação via `ReportExportController` existente.
**Testing**: JUnit em `core:domain` (`CompletionReportTest.kt` existente, **sem alteração**); Compose UI Test em `app/src/androidTest` (`CompletionReportUiTest.kt` adaptado + casos novos); novo teste unitário de helpers de barra em `app/src/test`; regressão dos relatórios (`CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`).
**Target Platform**: Android — smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem.
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter os limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms). Lista em `LazyColumn`, percentuais derivados calculados uma vez por relatório, sem cálculo por recomposição; expandir cartão não recalcula o relatório.
**Constraints**: Não mudar classificação, percentual da coleção, faltantes, ordenação, contadores de resumo, séries sem definição, filtros nem colunas exportadas; sem agrupamentos, filtros de faixa ou Top N novos; «Completude geral» só como derivado de exibição sobre coleções completas/incompletas; não alterar tema global, navegação, banco, outros relatórios ou componentes compartilhados; pt-BR; alvos ≥ 48 dp; contraste AA; temas claro/escuro; largura útil máxima de 720 dp em telas largas.
**Scale/Scope**: 1 tela (`CompletionScreen`), 1 ViewModel (`CompletionViewModel`), 0 arquivos de domínio alterados, 1 arquivo de strings, 1 contrato de UI, testes de UI/unitários e documentação (manual + validação).

## Referência visual (base: «Composição da coleção»)

| Elemento | Decisão de implementação (padrão 027/029/030) | 
|---|---|
| Cabeçalho | `SubscreenTopBar`: voltar, título curto «Completude» (`report_completion_header_title`; `titleMaxLines = 1`; `fitTitle = true`; sem «…»; sem subtítulo), funil (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` (só visível se > 0; 0 ou 1) e `HelpTopBarAction`; o nome completo `report_completion_title` permanece na lista, ajuda, manual e exportação |
| Filtros | `ModalBottomSheet` com título «Filtros», seção «Situação da coleção» e chips de seleção única (Todos + 4 situações), aplicação imediata, «Limpar filtros» sempre visível e «Concluir»; mesmo filtro existente |
| Resumo | Título «Resumo» (`heading()`) + `MetricCard` compactos, valor primeiro: «Coleções analisadas», «Completas», «Incompletas», «Sem definição», «Dados insuficientes», «Exemplares esperados», «Exemplares adquiridos». Até 3 colunas com fonte < 1.3; com fonte ≥ 1.3, 1 coluna em compacto e 2 em média/expandida. Bloco «Completude geral» com percentual, barra coral e legenda da base |
| Ordenação | Rótulo «Ordenar por» + linha rolável de 2 `FilterChip`s («Alfabética», «Maior percentual») com `LocalSelectionColors` e `HorizontalScrollHintBox`, como 028/029/030 |
| Listagem | Cartões expansíveis em 1 coluna (máx. 720 dp centralizado em telas largas): recolhido com nome, situação textual, percentual, «X de Y exemplares», barra, faltantes e chevron; expandido com métricas, «Modelos presentes» e «Modelos faltantes»; botão «Abrir coleção» sempre visível no rodapé |
| Séries sem definição | Seção recolhível, fechada por padrão, com lista fabricante · série; sem percentual nem barra |
| Base/exportação | `ReportOriginNote` no fim da rolagem; barra fixa abaixo da lista (`Surface` + `ReportExportBottomBar`, formatos PDF/CSV/XLSX em `ModalBottomSheet`, PDF padrão) |
| Cores | Ações/barras via `colorScheme.primary` (coral do tema); chips via `LocalSelectionColors`; nenhuma cor fixa nova |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Tela só lê o relatório de coleções; nenhuma escrita, exclusão ou migração. |
| I.3 — Modelo / exemplar | PASS | Ajuda e cartões distinguem completude, modelos/itens e exemplares; `CompletionReportCalculator` e `CollectionProgressCalculator` inalterados. |
| II — Modularidade | PASS | Só derivados de leitura na tela; estado de apresentação no ViewModel; tela só apresenta. |
| III — Segurança | PASS | Sem permissão nova; SAF já usado na exportação. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; chaves e rótulos atuais preservados. |
| IV.4 Feedback | PASS | Exportação só confirma depois de gerar o arquivo (`ReportExportBottomBar`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes; largura útil máx. 720 dp em telas largas. |
| IV.6 Acessibilidade AA | PASS | Semântica de títulos, funil/badge, barras, chevron e filtros; contraste via tokens; situação e percentual sempre em texto. |
| IV.7 Perda de entrada | PASS | Filtro e ordem nas mesmas chaves do `SavedStateHandle`; estado visual não gravado nele. |
| V.1/V.4 Testes verdes | PASS | `CompletionReportTest` intocado; testes de UI preservados/ampliados; teste unitário de helpers. |
| V.10 Classes de janela | PASS | Resumo adapta colunas à classe de janela; lista em 1 coluna com largura máxima. |
| VII.5 Sem corte/sobreposição | PASS | Barra fixa fora do `LazyColumn`, que recebe `weight(1f)`; rolagem até o fim; sheet com rolagem. |
| VII (R.17/R.18) | PASS | Compose/Material 3 e `LocalWindowSizeClass`; sem orientação fixa nem dimensões rígidas. |
| Restrição da diretriz | PASS | Sem mudança de regra, banco, tema global, dependências, navegação ou outras telas. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/031-colecao-completa-incompleta-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── completion-ui.md
└── checklists/requirements.md

core/domain/  (nenhuma alteração prevista)
└── src/main/.../CompletionReport.kt   # mantido intacto
└── src/test/.../CompletionReportTest.kt  # mantido intacto

app/src/main/java/br/com/diecastcollector/feature/reports/
├── CompletionScreen.kt       # refatoração visual (principal arquivo alterado)
└── CompletionViewModel.kt    # estado de apresentação (sheet, cartões, séries)

app/src/main/res/values/strings.xml   # somente chaves novas necessárias

app/src/test/java/br/com/diecastcollector/feature/reports/
└── CompletionBarTest.kt      # novo: helpers puros de percentual/barra/descrição

app/src/androidTest/java/br/com/diecastcollector/feature/reports/
└── CompletionReportUiTest.kt # adaptado + novos casos

docs/manual/MANUAL_USUARIO_COMPLETO.md  # capítulo 38: seção de Coleção completa versus incompleta
docs/validacao.md                        # registro após implementação
```

**Structure Decision**: manter a estrutura atual. `CompletionContent` mantém os parâmetros atuais; novos callbacks/parâmetros, se necessários, têm valor padrão. Sheet de filtros, barra fixa e seção de séries ficam internas de `CompletionScreen.kt` (padrão local de 029/030, sem extrair componente compartilhado). `completionExportSpec` passa de `private` a `internal` para permitir teste de conteúdo, como `valuationExportSpec`/`duplicatesExportSpec`. Helpers puros de apresentação (`completionOverallPercent`, `completionBarFraction`, `completionBarDescription`) ficam internos de `CompletionScreen.kt` (ou arquivo `CompletionPresentation.kt` local, se preferível) para teste unitário. Não alterar `ReportComponents.kt`, `ReportExport.kt`, `CompletionReport.kt`, navegação ou outras telas.

## Inventory 025 → preservação na 031

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Classificação completa/incompleta/sem definição/dados insuficientes pela regra única | Preservada; `CompletionReportCalculator` e `CollectionProgressCalculator` intocados |
| Percentual inteiro para baixo e nulo quando `known ≤ 0` | Preservado; barra usa o percentual real; nulo não desenha barra |
| Faltantes = `known − owned` (não negativo) | Preservado |
| Listas de faltantes e adquiridos em ordem alfabética, com unidades e esperado | Preservadas no cartão expandido |
| 4 contadores + total sobre todas as coleções ativas, mesmo com filtro | Preservados em grade adaptativa; totais derivados de exemplares e «Completude geral» como exibição |
| Filtro de situação (Todos + 4), aplicação imediata, «Limpar filtros» | Movido para `ModalBottomSheet`; mesma lógica |
| Persistência de filtro e ordem no `SavedStateHandle` | Mesmas chaves `report_completion_status`/`report_completion_order` |
| Ordenação alfabética (padrão) e por percentual (decrescente, nulos por último, desempate por nome) | Inalterada; chips em linha |
| Séries ativas sem definição de itens esperados | Seção recolhível fechada por padrão; mesmo conteúdo e ordem |
| Cartão da coleção com todos os campos | Preservado; essenciais no recolhido, complementares na expansão |
| «Abrir coleção» navegando para a coleção | Preservado; botão sempre visível no rodapé do cartão |
| Nota de origem e nota de histórico | Preservadas |
| Exportação PDF/CSV/XLSX (resumo, 7 + 2 colunas, todos os resultados filtrados) | Preservada; botão em barra fixa e formatos em sheet |
| Estados: carregando, erro + tentar, coleção vazia, filtro vazio + limpar | Preservados |
| Ajuda contextual | `HelpTopBarAction` preservado; capítulo 38 ampliado com as regras de completude |

Nenhum item é removido, simplificado ou descontinuado.

## Componentes e mudanças

**Domínio**: nenhuma alteração. `CompletionReport.kt`, `CompletionReportCalculator`, `CollectionProgressCalculator`, enums e contagens ficam intactos.

**ViewModel (`CompletionViewModel.kt`)**:
- `CompletionUiState` ganha (todos com padrão): `activeFilterCount = if (statusFilter != null) 1 else 0`, `isFilterSheetOpen = false`, `expandedCollections: Set<String> = emptySet()`, `seriesExpanded = false`.
- Novo `Presentation` em `MutableStateFlow` combinado no `state` (mesmo padrão de `DuplicatesViewModel`/`ValuationViewModel`), sem chaves no `SavedStateHandle`.
- Ações novas: `setFilterSheetOpen(Boolean)`, `toggleCollectionExpanded(String)`, `setSeriesExpanded(Boolean)`.
- `selectStatusFilter`, `clearFilters` e `selectOrder` recolhem cartões (`expandedCollections = emptySet()`), como em 030. `clearFilters` mantém o comportamento atual. Filtro e ordem continuam nas mesmas chaves e leitura atuais.

**Tela (`CompletionScreen.kt`)**:
- Raiz: `Column` com `fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)`; topo; conteúdo rolável com `weight(1f)`; barra fixa `Surface(tonalElevation = 3.dp)` com `ReportExportBottomBar`. Estados que hoje não têm exportação (carregando/erro/base vazia) continuam sem barra; no estado normal (inclusive filtro vazio) a barra aparece desabilitada quando `filteredEmpty`.
- `CompletionContent` mantém assinatura atual. `LazyColumn` com `rememberLazyListState`; itens com chaves estáveis.
- Topo: `SubscreenTopBar(title = report_completion_header_title, ...)` («Completude», 1 linha), sem subtítulo, com funil+badge (`filters-button`, `filters-badge`) e `HelpTopBarAction`; `completionExportSpec` continua usando `report_completion_title`.
- Sheet (`CompletionFiltersSheet`): `ModalBottomSheet(skipPartiallyExpanded = true)`, `Column` rolável com `imePadding`/`navigationBarsPadding`, título «Filtros», seção «Situação da coleção», chips «Todos» + 4 situações (tags `filter(...)` atuais), «Limpar filtros» e «Concluir» (`filters-done`).
- Resumo: grade de `MetricCard` (valor primeiro) com chaves `total` (totalCount), `complete`, `incomplete`, `undefined`, `insufficient`, `expected` (soma de `known`), `acquired` (soma de `owned`). Colunas: `fontScale >= 1.3f && isMediumOrWider -> 2`; `fontScale >= 1.3f -> 1`; senão `3`. Bloco «Completude geral» (tag `overall`): percentual via `completionOverallPercent(report)`, barra via `ProgressBar(completionBarFraction(...))`, legenda `report_completion_overall_base`.
- Ordem: título `report_completion_order_label` + `HorizontalScrollHintBox` com linha de `FilterChip`s (tags atuais `order(...)`), cores `LocalSelectionColors`.
- Lista:
  - `visibleCollections = state.report.collections` (sem limite).
  - Cartão `CompletionCollectionCard`: `Card(onClick)` expande/recolhe (alvo ≥ 48 dp; tag do cartão mantida `collection(id)`); recolhido com nome em `titleMedium`, situação textual (`statusLabel`), percentual «80%»/«—», «X de Y exemplares» (quando `known > 0`), barra quando `percent != null`, «N exemplares faltantes» quando `missingUnits > 0`, ícone de expandir/recolher com descrição acessível (tag `expand(id)`). Expandido acrescenta linha de métricas atual (`report_completion_collection_metrics`), títulos e linhas de faltantes/adquiridos atuais. Botão «Abrir coleção» (tag `openCollection(id)` mantida) sempre visível no rodapé, fora do toggle de expansão.
  - Barra: `completionBarFraction(collection.percent)` = `percent / 100f` quando não nulo; descrição acessível via `completionBarDescription(...)`; sem barra para percentual nulo.
  - Seção séries: cabeçalho clicável (tag `series-toggle`, ≥ 48 dp, título atual + contagem + chevron) alterna `seriesExpanded` (fechado por padrão); lista de linhas `report_completion_series_line` quando aberta.
- Origem: `OriginSection` inalterada, penúltimo item da lista, com `Spacer` final pequeno.
- Exportação: `completionExportSpec` mantém strings, tabelas (7 + 2 colunas) e linhas (todos os resultados filtrados); apenas troca `private` por `internal`.
- Helpers internos puros: `completionOverallPercent(report)`, `completionBarFraction(percent)`, `completionBarDescription(name, statusLabel, percent, owned, known)`.
- Strings novas (prefixo `report_completion_`): `subtitle`, `filters_button_desc`, `filters_badge_desc`, `filters_active_count`, `filters_done`, `metric_total`, `metric_expected`, `metric_acquired`, `overall_title`, `overall_percent`, `overall_base`, `bar_desc`/`bar_desc_none`, `card_units`, `card_missing`, `expand`, `collapse`, `series_toggle`. Reaproveitar chaves existentes quando o texto for igual. Não remover nem renomear chaves existentes.

## Phases

- **Phase 0 — Research**: [research.md](research.md).
- **Phase 1 — Design**: [data-model.md](data-model.md), [contracts/completion-ui.md](contracts/completion-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: ViewModel/estado de apresentação → helpers e testes unitários → tela (topo, sheet, resumo/completude geral, chips, cartões, séries, barra fixa) → strings → testes de UI/exportação → manual/ajuda.
- **Phase 4 — Validação**: unitários, instrumentados e regressão; capturas e registro em `docs/validacao.md`.

## Riscos

| Risco | Mitigação |
|---|---|
| «Completude geral» ser lida como média ou incluir dados insuficientes | Base explícita na legenda («exemplares adquiridos de exemplares esperados · coleções completas e incompletas»); helper puro testado com nulo, 0% e 100%; teste de UI garante exclusão de sem definição/dados insuficientes. |
| Confundir completude, modelos e exemplares | Textos dizem «exemplares esperados/adquiridos»; «Modelos presentes/faltantes» usam itens; ajuda explica a diferença; contadores de itens (`itemCount`) permanecem na expansão. |
| Barra representar desconhecido como 0%/100% | `percent == null` não desenha barra nem «0%»; mostra «—» e situação textual; teste com `known = 0`. |
| Tela padrão mudando classificação | `CompletionReport.kt` intocado e `CompletionReportTest` sem alteração; regressão com mesmos dados e filtros. |
| Testes atuais assumirem filtros inline e exportação dentro da lista | Adaptar `CompletionReportUiTest` para abrir o sheet e para a barra fixa; manter tags atuais (`LIST`, `EXPORT`, `filter(...)`, `order(...)`, `collection(...)`, `openCollection(...)`, `metric(...)`) e criar `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `expand(...)`, `series-toggle`, `overall`, `export-bar`. |
| Estado visual perdido ao abrir coleção e voltar | `isFilterSheetOpen`, `expandedCollections` e `seriesExpanded` no `Presentation` do ViewModel; rolagem via `rememberLazyListState`; teste de retorno. |
| Barra fixa encobrir último cartão/série/nota em fonte 200% | Barra fora do `LazyColumn(weight(1f))`; teste com 360 dp/fonte 2.0 e tablet rolando até a nota e verificando visibilidade acima da barra. |
| Título/subtítulo cortados em 360 dp/fonte 200% | `SubscreenTopBar` com `fitTitle`/`titleMaxLines`; verificação visual e teste de ausência de «…». |
| Texto do capítulo 38 afetar outras telas de ajuda | Acréscimo de subseção só de Coleção completa versus incompleta, sem alterar as demais seções nem o vínculo `cobre:`. |
| Regressão noutros relatórios | Não alterar `ReportComponents`/`ReportExport`/outras telas; rodar suítes de 026–030. |

## Complexity Tracking

Sem violações da constituição; nenhuma dependência, entidade persistida ou abstração compartilhada nova. A complexidade adicional resume-se a: (1) helpers puros de apresentação da «Completude geral» e da barra; (2) estado visual no ViewModel; (3) componentes internos do sheet, cartão expansível, seção de séries e barra fixa.
