# Plano de Implementação: Tela «Miniaturas mais caras» (UX/UI — spec 028)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/ranking-ui.md](contracts/ranking-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025/026/027; branch da feature: `028-miniaturas-mais-caras-ux`
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)
**Base visual**: tela **Composição da coleção** (feature 027)

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3 (`ModalBottomSheet`), Hilt, Lifecycle ViewModel Compose. Sem dependências novas.
**Storage**: Não altera dados persistidos. Base, ordem (`PriceSortOrder`), filtros e textos continuam em `SavedStateHandle` com as mesmas chaves (`report_priciest_*`). Exportação via SAF (`ReportExportController`).
**Testing**: JUnit em `core:domain` (`PriceRankingReportTest.kt` — inalterado) e em `app/src/test` (`PriceRankingFilterCountTest.kt`, contagem de filtros ativos 0..8); Compose UI Test em `app/src/androidTest` (`PriceRankingReportUiTest.kt` atualizado + novos casos); benchmark (`ReportBenchmarkTest.kt`).
**Target Platform**: Android (smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem).
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms no benchmark de 500 exemplares).
**Constraints**: Não mudar cálculos, ordenação, desempate, filtros nem campos exportados; Top 5 só visual; não alterar tema global nem outras telas; idioma pt-BR; alvos ≥ 48 dp; contraste AA; temas claro e escuro; título em 1 linha sem subtítulo.
**Scale/Scope**: 1 tela (`PriceRankingScreen`), 1 ViewModel (`PriceRankingViewModel`), 1 helper de rolagem horizontal compartilhado, 1 arquivo de strings, 1 contrato de UI, 1 teste de UI atualizado.

## Referência visual (base: «Composição da coleção»)

| Elemento | Decisão de implementação (padrão da 027) |
|---|---|
| Cabeçalho: voltar, título, funil, ajuda | `SubscreenTopBar` com título «Miniaturas mais caras» em 1 linha (`titleMaxLines = 1`, `fitTitle = true`, sem subtítulo; `titleMaxLines = 2` se `fontScale >= 1.3f`), funil (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` e `HelpTopBarAction` |
| Filtros em sheet | `ModalBottomSheet` com as 8 dimensões, «Limpar filtros» e «Concluir», aplicação imediata, seções recolhíveis, erro de validação dentro do sheet |
| Resumo compacto | 3 `MetricCard` em linha (1 coluna com fonte ≥ 130%) |
| Base de valor | Linha própria rolável de chips sob o título «Base de valor» (`Valor estimado` / `Valor pago`) |
| Ordem | Linha própria rolável de chips sob o título «Ordem» (`Maior → menor` / `Menor → maior`) |
| Estado selecionado | `LocalSelectionColors` do tema (ciano no escuro, laranja no claro) + forma e peso diferentes; sem sobrescrever a cor na tela |
| Linha rolável com itens escondidos | Esmaecimento e seta na borda (fade + `ChevronRight`/`ChevronLeft`), iguais à linha «Agrupar por» da 027; somem ao chegar ao fim daquele lado |
| Ranking | Cartões compactos: posição (`1º`, `2º`…), foto (`ItemThumbnail`), modelo em destaque, valor da base identificado, demais dados preservados; Top 5 visual + «Ver todos (N)»/«Recolher» |
| Origem e exportação | `ReportOriginNote` no fim da rolagem + barra fixa de exportação abaixo da lista (`ReportExportBottomBar`, formatos em `ModalBottomSheet`) |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Nenhuma escrita; ranking e filtros só leem. |
| II — Modularidade | PASS | Domínio calcula; ViewModel orquestra estado/persistência; tela só apresenta. |
| III — Segurança | PASS | Sem permissão nova; SAF já usado. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; chaves existentes preservadas. |
| IV.4 Feedback | PASS | Feedback de exportação só depois de gerar o arquivo (`createdFile`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes. |
| IV.6 Acessibilidade AA | PASS | Cores via `colorScheme`/`LocalSelectionColors`; `heading()`; fonte do sistema; descrição da foto preservada. |
| IV.7 Perda de entrada | PASS | Base, ordem, filtros e textos continuam em `SavedStateHandle`; estado de apresentação não persistido. |
| V.1/V.4 Testes verdes | PASS | Testes da 025 adaptados + novos testes de UI. |
| V.10 Classes de janela | PASS | Verificação compacta e maior com evidência registrada. |
| VII.5 Sem corte/sobreposição | PASS | Barra de exportação no layout (fora da lista); linhas roláveis indicadas com fade + seta. |
| VII (R.17/R.18) | PASS | Compose/Material 3; sem `screenOrientation` fixa. |
| Restrição 4.5 da diretriz | PASS | Sem mudança de regra, tema global ou dependência. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/028-miniaturas-mais-caras-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── ranking-ui.md
└── checklists/requirements.md

app/src/main/java/br/com/diecastcollector/feature/reports/
├── PriceRankingScreen.kt      # reorganização visual (principal arquivo alterado)
├── PriceRankingViewModel.kt   # estado de apresentação (sheet, Top 5, seleção de ordem/base)
└── ReportExport.kt            # reutilizado sem alteração

core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/
└── HorizontalScrollHintBox.kt # novo helper: fade + seta nas bordas (extraído da 027)

app/src/main/java/br/com/diecastcollector/feature/reports/CompositionScreen.kt
                               # passa a usar o helper extraído (sem mudar comportamento)

app/src/main/res/values/strings.xml   # só chaves novas necessárias

app/src/androidTest/java/br/com/diecastcollector/feature/reports/PriceRankingReportUiTest.kt
app/src/test/java/br/com/diecastcollector/feature/reports/PriceRankingFilterCountTest.kt
core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/PriceRankingReport.kt
                               # ganha apenas `PriceRankingFilter.activeDimensionCount` (derivado, sem mudar cálculo)
```

**Structure Decision**: manter a estrutura atual. O trabalho fica em `PriceRankingScreen`, `PriceRankingViewModel`, no helper compartilhado de indicador de rolagem horizontal e no derivado `PriceRankingFilter.activeDimensionCount` (só contagem de filtros para o badge). Não alterar os cálculos, a ordenação ou o desempate de `PriceRankingReportCalculator`, nem `ReportExport.kt`, `ReportComponents.kt` ou outras telas. Os blocos novos (sheet de filtros, barra de exportação fixa) são internos de `PriceRankingScreen.kt`, modelados nos da 027.

## Inventory 025 → preservação na 028

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Cabeçalho voltar + título + ajuda contextual | Preservado; título em 1 linha; ganha funil com badge |
| Filtros de dimensão (fabricante, série + «Sem série», escala, variante, localização, condição) | Preservados no `ModalBottomSheet`; mesma seleção única, aplicação imediata, «Ver mais» e tags |
| Período pela data da base (De/Até) | Preservado no sheet; mesma validação |
| Faixa de valor da base (mín/máx) | Preservada no sheet; mesma validação |
| «Limpar filtros» sempre visível | Preservado no sheet e no estado filtrado vazio |
| Persistência de base, ordem, filtros e textos | Preservada (`SavedStateHandle`, mesmas chaves) |
| Indicadores (Considerados, No ranking, Sem avaliação / Sem valor de aquisição) | Preservados em 3 cartões equilibrados; mesmos cálculos |
| Base de valor (Valor estimado padrão / Valor pago) | Linha rolável de chips com cor de seleção do tema |
| Ordem (Maior → menor / Menor → maior) | Linha rolável de chips com cor de seleção do tema |
| Nota de estimativa e contagem de sem valor | Preservadas |
| Ranking (todos os campos atuais) | Preservado em cartões reorganizados + posição no ranking |
| Abertura da ficha do exemplar | Preservada |
| Origem (considerados, no ranking, saídas, filtros, base ativa) | Preservada |
| Exportação PDF/CSV/XLSX com todos os itens e 10 colunas | Preservada em barra fixa abaixo da lista; formatos no sheet; todos os itens |
| Estados (carregando, erro + tentar, coleção vazia, filtro vazio + limpar) | Preservados |
| Ordenação, desempate e cálculos | Inalterados (`PriceRankingReportCalculator`); `PriceRankingReport.kt` só ganha `activeDimensionCount` para o badge |

Nenhum item é removido ou descontinuado.

## Componentes

**Reutilizados**: `SubscreenTopBar`, `HelpTopBarAction`, `MetricCard`, `FilterChip`, `ReportCollapsibleFilterGroup`, `ReportCollapsibleFilterHeader`, `ReportFilterBar`, `ReportSectionTitle`, `ReportStateMessage`, `ReportOriginNote`, `ItemThumbnail`, `ReportExportBottomBar`, `rememberReportExportController`, `PriceRankingReportCalculator`, `CompositionOptionsBuilder`, `LocalSelectionColors`.

**Extraído/novo**: `HorizontalScrollHintBox` (em `core/ui/.../components`, recebe estado de rolagem ou um `LazyListState` e desenha fade + seta nas bordas; usado por `CompositionScreen` e `PriceRankingScreen`); `SubscreenTopBar.fitTitle` (redução automática do título também sem subtítulo).

**Reorganizados (internos de `PriceRankingScreen.kt`)**: `PriceRankingFiltersSheet` (conteúdo do `FilterSection` movido + seção período/valor), `Indicators` (3 colunas / 1 coluna), `BaseSection` (linha de chips), `OrderSection` (linha de chips), `PriceRankingRow` (posição + cartão reorganizado), `seeAllToggle`, `PriceRankingExportBar`.

**ViewModel (`PriceRankingViewModel.kt`)**: novos campos de apresentação em `PriceRankingUiState` (`activeFilterCount`, `isFilterSheetOpen`, `expanded`) e ações (`setFilterSheetOpen`, `setExpanded`, `selectOrder`; `toggleOrder` mantido como atalho/retrocompatível quando fizer sentido). `selectBase`, `applyFilter`, `clearFilters` e `selectOrder` recolhem a lista (`expanded = false`).

**Domínio (`PriceRankingReport.kt`)**: ganha apenas `PriceRankingFilter.activeDimensionCount` (contagem derivada 0..8 para o badge); cálculos, ordenação e desempate inalterados.

## Phases

- **Phase 0 — Research**: [research.md](research.md).
- **Phase 1 — Design**: [data-model.md](data-model.md), [contracts/ranking-ui.md](contracts/ranking-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: helper de rolagem horizontal (extrair da 027) → ViewModel (sheet, Top 5, seleção) → tela → strings → testes → evidência visual.
- **Phase 4 — Validação**: unitários, instrumentados, benchmark e regressão dos relatórios; registrar em `docs/validacao.md`.

## Riscos

| Risco | Mitigação |
|---|---|
| Extração do helper de rolagem mudar o comportamento da 027 | Mover o código já verificado de `CompositionScreen` para o helper sem alterar constantes (88 dp, gradientes, setas); rodar `CompositionReportUiTest`. |
| Título sem subtítulo cortar em 360 dp ou fonte ampliada | `SubscreenTopBar` ganha `fitTitle = true` (reduz até 16 sp, sem «…») e a tela usa `titleMaxLines = 1` (2 com `fontScale >= 1.3f`). |
| Barra fixa cobrir o último cartão | Barra abaixo do `LazyColumn` (`weight(1f)`), como na 027; teste de rolagem até o fim. |
| Top 5 limitar exportação/indicadores | `priceRankingExportSpec`, indicadores e contagem leem `state.report.items` inteiro; teste de contagem. |
| Testes atuais quebrados (filtros na tela, ordem por botão) | Adaptar `PriceRankingReportUiTest` para abrir o sheet e tocar nos chips de ordem; manter tags existentes e adicionar novas. |
| Fonte grande / tela estreita | 3 colunas em fonte normal, 1 coluna ≥ 130%; linhas de chips roláveis com indicador; cartões com altura mínima 48 dp. |
| Contraste nos dois temas | Cor de seleção via `LocalSelectionColors`; texto via `colorScheme`; testar claro e escuro. |
| Regressão noutros relatórios | Não alterar `ReportExport`/`ReportComponents` nem telas 026/027 (exceto o uso do helper na 027); rodar suíte de relatórios UI. |

## Complexity Tracking

Sem violações da constituição; nenhuma complexidade adicional.
