# Plano de Implementação: Tela «Modelos mais valorizados» (UX/UI — spec 030)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/valuation-ui.md](contracts/valuation-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025/026/027/028/029; branch da feature: `030-modelos-mais-valorizados-ux`
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)
**Base visual**: **Composição da coleção** (027); referências complementares 026, 028 e 029

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`, JDK 17.
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3 (`ModalBottomSheet`), Hilt, Lifecycle ViewModel Compose, `LocalWindowSizeClass` já existente (`app/ui/components/WindowSizeClassLocal.kt`). **Sem dependências novas.**
**Storage**: Não altera banco, schema, migrações ou consultas. Filtros, ordem e textos continuam em `SavedStateHandle` com as mesmas chaves `report_valuations_*`. Exportação via SAF/`ReportExportController` existente.
**Testing**: JUnit em `core:domain` (`ValuationReportTest.kt` existente + `ValuationFilterCountTest.kt` novo + verificação de `scale`); Compose UI Test em `app/src/androidTest` (`ValuationReportUiTest.kt` adaptado + novos casos de sheet, Top 5, cartões, barras, estados, barra fixa e exportação); `ReportBenchmarkTest.kt`; regressão dos relatórios 026–029 e da ficha do exemplar.
**Target Platform**: Android — smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem.
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter os limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms no benchmark de 500 exemplares). Listas em `LazyColumn`, derivados de barra calculados uma vez por relatório, sem cálculo por recomposição.
**Constraints**: Não mudar cálculo, filtros, população, exclusões, ordenação, desempate nem colunas exportadas; linha = exemplar; sem totais financeiros novos; Top 5 só visual; barra relativa ao maior percentual positivo; sem filtros nem ordenações novas; não alterar tema global, navegação, banco, outros relatórios ou outras telas; pt-BR; alvos ≥ 48 dp; contraste AA; temas claro/escuro; título com subtítulo; largura útil máxima de 720 dp em telas largas.
**Scale/Scope**: 1 tela (`ValuationScreen`), 1 ViewModel (`ValuationViewModel`), 1 arquivo de domínio (`ValuationReport.kt`, `ReportModels.kt` para `scale`), 1 arquivo de strings, 1 contrato de UI, testes de domínio/UI/benchmark e documentação (manual + validação).

## Referência visual (base: «Composição da coleção»)

| Elemento | Decisão de implementação (padrão 027/028/029) |
|---|---|
| Cabeçalho | `SubscreenTopBar`: voltar, título «Modelos mais valorizados» (`titleMaxLines = 1` com `fontScale < 1.3f`, `2` com `fontScale >= 1.3f`; `fitTitle = true`), subtítulo «Valorização da coleção», funil (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` (só visível se > 0) e `HelpTopBarAction` |
| Filtros | `ModalBottomSheet` com as 8 dimensões atuais em seções recolhíveis, «Limpar filtros» sempre visível e «Concluir»; aplicação imediata, seleção única, «Mostrar mais (N)»/«Mostrar menos», validações e mensagens atuais |
| Resumo | Título «Resumo» (`heading()`) + 6 `MetricCard` atuais, valor primeiro; 3 colunas com fonte < 1.3; com fonte ≥ 1.3, 1 coluna em largura compacta e 2 colunas em média/expandida (`LocalWindowSizeClass.isMediumOrWider`); máximo 3 colunas em qualquer largura |
| Ordem | Título «Ordenar por variação» + linha de largura total com 2 `FilterChip`s de largura igual (`weight(1f)`, rótulo centralizado): «Percentual» e «Absoluto», com `LocalSelectionColors` |
| Ranking | Cartões compactos em 1 coluna (máx. 720 dp centralizado em telas largas), com posição, foto, modelo, fabricante · série, escala, valores, variações, barra percentual, saída e chevron de expansão; Top 5 visual + «Ver todos (N)»/«Recolher» |
| Exclusões | «Fora do ranking» com cartões compactos (modelo · código, motivo, datas, saída), sem barra, posição ou expansão; toque não abre ficha (comportamento atual) |
| Base/exportação | `ReportOriginNote` no fim da rolagem; barra fixa abaixo da lista (`Surface` + `ReportExportBottomBar`, formatos PDF/CSV/XLSX em `ModalBottomSheet`, PDF padrão) |
| Cores | Ações/barras via `colorScheme.primary`; chips via `LocalSelectionColors`; nenhuma cor fixa nova |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Tela só lê a população e abre a ficha; nenhuma escrita, exclusão ou migração. |
| I.3 — Modelo / variante / exemplar | PASS | Linha continua exemplar (FR-6100); rótulos e ajuda deixam isso explícito; `ValuationReportCalculator` inalterado. |
| II — Modularidade | PASS | Só derivados de leitura no domínio; estado de apresentação no ViewModel; tela só apresenta. |
| III — Segurança | PASS | Sem permissão nova; SAF já usado na exportação. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; chaves e rótulos atuais preservados. |
| IV.4 Feedback | PASS | Exportação só confirma depois de gerar o arquivo (`createdFile`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes; largura útil máx. 720 dp em telas largas. |
| IV.6 Acessibilidade AA | PASS | Semântica de títulos, funil/badge, barras, chevron e filtros; contraste via tokens; texto acompanha o sinal. |
| IV.7 Perda de entrada | PASS | Filtros/ordem/textos nas mesmas chaves do `SavedStateHandle`; estado visual não gravado nele. |
| V.1/V.4 Testes verdes | PASS | Testes da 025 preservados; novos testes de domínio, UI e exportação. |
| V.10 Classes de janela | PASS | Resumo adapta colunas à classe de janela; ranking em 1 coluna com largura máxima. |
| VII.5 Sem corte/sobreposição | PASS | Barra fixa fora do `LazyColumn`, que recebe `weight(1f)`; rolagem até o fim; sheet com rolagem. |
| VII (R.17/R.18) | PASS | Compose/Material 3 e `LocalWindowSizeClass`; sem orientação fixa nem dimensões rígidas. |
| Restrição da diretriz | PASS | Sem mudança de regra, banco, tema global, dependências, navegação ou outras telas. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/030-modelos-mais-valorizados-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── valuation-ui.md
└── checklists/requirements.md

core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/
├── ValuationReport.kt          # só ValuationFilter.activeDimensionCount
└── ReportModels.kt             # só campo de leitura ValuationItem.scale (padrão null)

core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/
├── ValuationReportTest.kt          # existente, preservado (ajuste só se necessário)
├── ReportModelsTest.kt             # existente, preservado
└── ValuationFilterCountTest.kt     # novo: activeDimensionCount 0..8

app/src/main/java/br/com/diecastcollector/feature/reports/
├── ValuationScreen.kt          # refatoração visual (principal arquivo alterado)
└── ValuationViewModel.kt       # estado de apresentação (sheet, Top 5, cartões expandidos, contagem)

app/src/main/res/values/strings.xml   # somente chaves novas necessárias

app/src/androidTest/java/br/com/diecastcollector/feature/reports/
├── ValuationReportUiTest.kt    # adaptado + novos casos
└── ReportBenchmarkTest.kt      # sem mudança prevista (parâmetros novos com padrão)

docs/manual/MANUAL_USUARIO_COMPLETO.md  # capítulo 38: seção de Modelos mais valorizados
docs/validacao.md                        # registro após implementação
```

**Structure Decision**: manter a estrutura atual. `ValuationContent` mantém os parâmetros atuais; novos callbacks/parâmetros, se necessários, têm valor padrão. A sheet de filtros e a barra fixa ficam internas de `ValuationScreen.kt`, copiando o padrão local de 028/029 (sem extrair componente compartilhado). `valuationExportSpec` passa de `private` a `internal` para permitir teste de conteúdo, como em `duplicatesExportSpec`. Não alterar `ReportComponents.kt`, `ReportExport.kt`, `CompositionOptionsBuilder`, navegação ou outras telas.

## Inventory 025 → preservação na 030

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Linha = exemplar; custo + avaliação válidos; modelo/variante são identificação | Preservada; `scale` exibida como dado de leitura; ajuda e rótulos esclarecem exemplar |
| Custo de aquisição (`Acquisition.totalCost()`), valor atual (última avaliação) e rótulo de estimativa | Preservados sem alteração de fórmula ou texto de nota |
| Variação absoluta/percentual com sinal; custo zero sem percentual; 1 casa, meio para cima | Preservados; barra só visual, sem alterar valores |
| Exclusões: sem avaliação, sem aquisição, datas inconsistentes | Preservadas na seção «Fora do ranking», com motivo, datas e saída |
| População com todos os status e marca de saída | Preservada |
| Ordenação por percentual (padrão) ou absoluta, com desempates | Inalterada; chips em linha com seleção do tema |
| 6 indicadores de contagem | Preservados em grade adaptativa; sem somas financeiras novas |
| 8 filtros (6 dimensões + período + faixa) com «Limpar filtros» e validações | Movidos para `ModalBottomSheet`; mesma lógica, tags e chaves |
| Persistência no `SavedStateHandle` | Mesmas chaves `report_valuations_*` |
| Cartão/linha com foto, modelo, fabricante, série, variante, código, valores, datas, fonte, saída | Preservado; campos essenciais no recolhido, complementares na expansão |
| Toque na linha abre a ficha do exemplar | Preservado no corpo do cartão; voltar preserva estado visual e rolagem |
| Nota de origem (considerados, ranking, saídas, filtros, nota) | Preservada |
| Exportação PDF/CSV/XLSX (resumo, 12 + 6 colunas, todos os itens) | Preservada; botão em barra fixa e formatos em sheet |
| Estados: carregando, erro + tentar, base vazia, filtro vazio + limpar, erro de filtro | Preservados; mensagem de validação exibida dentro do sheet |
| Ajuda contextual | `HelpTopBarAction` preservado; capítulo 38 ampliado com as regras da valorização |

Nenhum item é removido, simplificado ou descontinuado.

## Componentes e mudanças

**Domínio (`ValuationReport.kt`, `ReportModels.kt`)**:
- `ValuationFilter.activeDimensionCount`: 6 dimensões não nulas + (período com qualquer ponta) + (faixa com qualquer limite) = 0..8. Só leitura, para o badge; `isActive`, `periodValid` e `rangeValid` inalterados.
- `ValuationItem.scale: String? = null`: campo de leitura no fim do data class, preenchido em `ValuationItem.from` a partir de `ReportExemplar.scale`. Nenhum cálculo, exclusão ou ordenação muda. Default `null` evita quebrar construções existentes em testes (ex.: `ReportModelsTest`).

**ViewModel (`ValuationViewModel.kt`)**:
- `ValuationUiState` ganha (todos com padrão): `activeFilterCount = filter.activeDimensionCount`, `isFilterSheetOpen = false`, `expanded = false` (Top 5), `expandedItems: Set<String> = emptySet()` (cartões expandidos).
- Novo `Presentation` em `MutableStateFlow` combinado no `state` (mesmo padrão de `DuplicatesViewModel`), sem chaves no `SavedStateHandle`.
- Ações novas: `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`, `toggleItemExpanded(String)`.
- `applyFilter` e `clearFilters` recolhem o Top 5 (`expanded = false`) e fecham cartões (`expandedItems = emptySet()`); `selectOrder` faz o mesmo. Filtros/ordem/textos e `retry` mantêm o comportamento atual.
- `clearFilters` continua limpando textos/erros; `open`/`close` do sheet não altera filtros.

**Tela (`ValuationScreen.kt`)**:
- Raiz: `Column` com `fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)`; topo; conteúdo rolável com `weight(1f)`; na barra fixa, `Surface(tonalElevation = 3.dp)` com `ReportExportBottomBar`. Estados que hoje não têm exportação (carregando/erro/base vazia) continuam sem barra; no estado normal (inclusive filtro vazio) a barra aparece desabilitada quando `filteredEmpty`.
- `ValuationContent` mantém assinatura atual; nenhum parâmetro novo obrigatório. A `LazyColumn` tem `rememberLazyListState`; a chave de itens garante preservação ao voltar da ficha (mesma entrada de navegação).
- Topo: `SubscreenTopBar(title = report_valuations_title, subtitle = report_valuations_subtitle, onBack, backContentDescription = report_back, titleMaxLines = if (fontScale >= 1.3f) 2 else 1, fitTitle = true)` com `actions = { FilterIconWithBadge; HelpTopBarAction }`. Badge `BadgedBox` com `PluralString`/contagem, tag `filters-badge`; só visível se `activeFilterCount > 0`.
- Sheet (`ValuationFiltersSheet`): `ModalBottomSheet(sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true))` com tag `filters-sheet`, `Column` rolável (`verticalScroll` + `imePadding`/`navigationBarsPadding`), título «Filtros», contagem de ativos, seções atuais na ordem atual (Fabricante, Série, Escala, Variante, Localização, Condição, Período, Faixa de valor), campos/validações atuais, erro `state.filterErrorRes` exibido dentro do sheet, `ReportFilterBar`/«Limpar filtros» sempre visível, «Concluir» no rodapé do sheet. Reaproveitar `ReportCollapsibleFilterGroup` e `ReportCollapsibleFilterHeader`; redução de código transferindo a função atual `ValuationFilterSection` para o conteúdo do sheet.
- Resumo: `ValuationIndicators` reescrito para grade: `columns = when { fontScale >= 1.3f && LocalWindowSizeClass.current.isMediumOrWider -> 2; fontScale >= 1.3f -> 1; else -> 3 }`. Mantém ordem, rótulos, tags `metric(...)` e `valueFirst = true`; linhas com `weight(1f)` e `Spacer` para completar.
- Ordem: título `report_valuations_order_label` + `HorizontalScrollHintBox` com `Row` de `FilterChip`s (tags atuais `order(...)`), cores `LocalSelectionColors` (padrão 028/029).
- Ranking:
  - `visible = if (expanded || items.size <= 5) items else items.take(5)`. Cada item recebe posição `index + 1` do ranking inteiro.
  - `maxPositivePercentTenths = items.maxOfOrNull { it.percentTenths?.takeIf { p -> p > 0 } ?: 0L } ?: 0L`.
  - `valuationBarFraction(item) = if (max > 0 && item.percentTenths != null && item.percentTenths > 0) item.percentTenths / max else 0f`, truncado em 1f. Usar `ProgressBar(fraction, barHeight = 8.dp)` (core/ui) com `Modifier.clearAndSetSemantics`/`semantics` informando percentual e base; para itens ≤ 0/não calculáveis, `fraction = 0f` e descrição textual de estado.
  - `valuationBarLegend(report)` = «Barra: variação percentual em relação à maior valorização do ranking (%1$s)» com o maior percentual formatado, ou «Sem valorização positiva no ranking» quando `max <= 0`. Exibida abaixo do título «Ranking» (ou acima do Top 5) e explicada na ajuda.
  - Cartão `ValuationRow` refeito:
    - Rótulo de posição (`1º`, `2º`, …), foto `ItemThumbnail` (mesma descrição/placeholder), modelo em `titleMedium`, fabricante · série, escala.
    - Corpo clicável abre a ficha (`onOpenExemplar`, tag `item(id)` no cartão); `IconButton`/chevron separado com descrição «Expandir»/«Recolher» (tag `expand(id)`), alterna `expandedItems`.
    - Colapsado: linhas essenciais com as strings atuais (`report_valuations_paid`, `report_valuations_current`, `report_valuations_absolute`, `report_valuations_percent` com direção), barra + legenda visual quando aplicável, marca de saída. Layout compacto: valores em linhas curtas; não duplicar texto na expansão.
    - Expandido: variante, código interno, período aquisição → avaliação (`report_valuations_dates`), fonte (`report_priciest_source`), movidos do corpo atual para cá; mais a linha de base (`report_valuations_card_basis`: «Base: valor atual estimado − custo de aquisição»). Nenhum campo é perdido: os que saem do recolhido aparecem na expansão.
    - Campos essenciais que já existem continuam acessíveis por texto e TalkBack em ambos os estados.
  - Seção «Fora do ranking»: `ValuationExclusionRow` em cartão compacto, com modelo · código, motivo/datas, saída; tag `exclusion(id)` nova; sem onClick, barra ou chevron.
  - Após cartões/exclusões, se `items.size > 5`: botão «Ver todos (N)»/«Recolher» (`TextButton`, altura ≥ 48 dp, tag `see-all`) que chama `setExpanded`.
- Origem: `OriginSection` inalterada, movida para o penúltimo item da lista, com `Spacer` final pequeno para a barra fixa.
- Exportação: `valuationExportSpec` permanece com as mesmas strings, tabela de ranking (12 colunas) e tabela de exclusões (6 colunas), lendo `state.report.items` e `exclusions` inteiros. Apenas troca `private` por `internal`.
- Strings novas (prefixo `report_valuations_`): `subtitle`, `filters_button_desc`, `filters_badge_desc` (ou plural), `filters_active_count` (reutilizar chave se existir), `filters_done` («Concluir»), `see_all` («Ver todos (%1$d)»), `see_less` («Recolher»), `expand`, `collapse`, `bar_legend`, `bar_legend_none`, `card_basis`, `exclusion_photo_not_applicable` só se necessário. Reaproveitar `help_expand`/`help_collapse` se o texto for igual. Não remover nem renomear chaves existentes.

## Phases

- **Phase 0 — Research**: [research.md](research.md).
- **Phase 1 — Design**: [data-model.md](data-model.md), [contracts/valuation-ui.md](contracts/valuation-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: domínio + testes de contagem → ViewModel/estado de apresentação → tela (topo, sheet, resumo, chips, cartões/Top 5/barras, barra fixa) → strings → testes de UI/exportação → manual/ajuda.
- **Phase 4 — Validação**: unitários, instrumentados, benchmark e regressão; capturas e registro em `docs/validacao.md`.

## Riscos

| Risco | Mitigação |
|---|---|
| Confundir exemplar com modelo no título «Modelos mais valorizados» | Help e textos dizem «exemplares»; cartão mostra código/variante na expansão; nenhum agrupamento novo; teste de domínio garante que exemplares do mesmo modelo continuam em linhas separadas. |
| Novos campos de leitura (`scale`, `activeDimensionCount`) alterarem regra ou exportação | Campos só de apresentação; `ValuationReportTest` atual continua verde; colunas exportadas e ordem inalteradas; teste de contagem 0..8. |
| Barra induzir leitura errada (participação/perda como ganho) | Base percentual relativa ao maior positivo na legenda e na semântica; ≤ 0 e não calculáveis com trilho vazio e texto; teste com negativos, estáveis, custo zero e sem positivos. |
| Conflito entre toque no cartão (abre ficha) e chevron (expande) | Corpo e `IconButton` separados, alvo ≥ 48 dp; teste de UI aciona cada um e verifica a ação correta. |
| Estado visual perdido ao voltar da ficha | `expanded`, `expandedItems`, filtros e ordem no ViewModel da entrada; rolagem via `rememberLazyListState`; teste de retorno preservando Top 5 aberto, cartão expandido e rolagem. |
| Barra fixa encobrir último cartão/nota em fonte 200% | Barra fora do `LazyColumn(weight(1f))`; teste com 360 dp/fonte 2.0 e tablet rolando até a nota e verificando visibilidade acima da barra. |
| Testes atuais assumirem filtros inline e exportação dentro da lista | Adaptar `ValuationReportUiTest` para abrir o sheet e para a barra fixa; manter tags existentes (`LIST`, `EXPORT`, `order()`, `item()`, `metric()`, `filter*`) e adicionar `EXPORT_BAR`, `filters-button`, `filters-badge`, `filters-sheet`, `filters-done`, `see-all`, `expand()`, `exclusion()`. |
| Título/subtítulo cortados em 360 dp/fonte 200% | `SubscreenTopBar` com `fitTitle`/`titleMaxLines`; verificação visual e teste de altura/ausência de «…». |
| Texto do capítulo 38 afetar outras telas de ajuda | Acréscimo de uma subseção só de Modelos mais valorizados, sem alterar as demais seções nem o vínculo `cobre:`. |
| Regressão noutros relatórios | Não alterar `ReportComponents`/`ReportExport`/outras telas; rodar suítes de 026–029, benchmark e testes de ficha do exemplar. |

## Complexity Tracking

Sem violações da constituição; nenhuma dependência, entidade persistida ou abstração compartilhada nova. A complexidade adicional resume-se a: (1) um derivado de contagem de filtros e um campo de leitura `scale`; (2) estado visual no ViewModel; (3) componentes internos do sheet, cartão expansível e barra fixa.
