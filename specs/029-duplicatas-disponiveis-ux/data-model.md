# Data Model — Spec 029: Duplicatas disponíveis

**Data**: 2026-12-18
**Base visual**: tela «Composição da coleção» (feature 027)

Nenhuma entidade persistida, tabela, migração ou cálculo existente é alterado. O modelo cobre os dados de domínio já existentes, os derivados de leitura novos e o estado de UI.

## Domínio existente (`core/domain/.../DuplicatesReport.kt` — inalterado, exceto derivados)

### `ReportAvailability` (existente)

| Valor | Rótulo exibido atual |
|---|---|
| `TRADE` | Troca |
| `SALE` | Venda |
| `BOTH` | Ambos |
| `UNAVAILABLE` | Não disponível (conceito «Indisponível» na spec) |
| `NONE` | Sem oferta |

`TRADE`, `SALE` e `BOTH` contam como disponível; `UNAVAILABLE` e `NONE` não contam.

### `DuplicatesFilter` (existente + derivado)

| Campo | Tipo | Regra |
|---|---|---|
| `manufacturerId`, `seriesId`, `scale`, `variantId`, `locationId`, `condition` | `String?` | As 6 dimensões atuais; `seriesId = NO_SERIES` para «Sem série». |
| `activeDimensionCount` (novo, derivado) | `Int` | 0..6: número de dimensões não nulas. Só leitura, para o badge do funil. |

Persistência: mesmas chaves `report_duplicates_*` em `SavedStateHandle`. Sem filtros novos.

### `DuplicateReportExemplar` (existente)

Inalterado: `id` (código do exemplar), condição, `availability`, foto, `offerStatus`, `askingPriceCents`, `negotiationType`, `negotiationStatus`.

### `DuplicatesReportGroup` (existente + derivado)

Inalterado: `variantId`, fabricante, modelo, série, variante, foto, `exemplars`, `total`, `available`, `activeNegotiations`. Regra de existência preservada: só variantes com `total > 1`; exemplares ordenados por código; `available` = exemplares com `offerStatus` em `TRADE`/`SALE`/`BOTH`, incluindo o principal.

| Campo novo (derivado) | Tipo | Regra |
|---|---|---|
| `additionalExemplars` | `Int` | `(total - 1).coerceAtLeast(0)` — exemplares além do principal. |

### `DuplicatesReport` (existente + derivados)

Inalterado: `groups` (ordenados por total ↓, disponível ↓, fabricante/modelo/variante), `consideredCount`, `exitedCount`; derivados atuais `availableGroupCount`, `duplicateExemplars`.

| Campo novo (derivado) | Tipo | Regra |
|---|---|---|
| `additionalExemplarCount` | `Int` | `groups.sumOf { it.total - 1 }` = `Σ(total − 1)`. |
| `availableExemplarCount` | `Int` | `groups.sumOf { it.available }` = `Σ grupo.available`; inclui o exemplar principal com oferta (regra da 025). |
| `availabilityCounts` | `DuplicatesAvailabilityCounts` | Contagem de exemplares por `offerStatus` em todos os grupos; `total` = soma das 5 modalidades. |

### `DuplicatesAvailabilityCounts` (novo, só leitura)

| Campo | Tipo | Regra |
|---|---|---|
| `trade` | `Int` | Exemplares com `offerStatus == TRADE`. |
| `sale` | `Int` | Exemplares com `offerStatus == SALE`. |
| `both` | `Int` | Exemplares com `offerStatus == BOTH`. |
| `unavailable` | `Int` | Exemplares com `offerStatus == UNAVAILABLE`. |
| `none` | `Int` | Exemplares com `offerStatus == NONE`. |
| `total` (derivado) | `Int` | `trade + sale + both + unavailable + none` = soma de `total` dos grupos. |

Invariantes testáveis:
- `trade + sale + both == availableExemplarCount` (pois `available` na 025 = oferta disponível).
- `trade + sale + both + unavailable + none == groups.sumOf { it.total } == duplicateExemplars.size` (conforme `duplicateExemplars` atual).
- `additionalExemplarCount == groups.sumOf { it.total } - groups.size`.
- `additionalExemplarCount` não se confunde com `availableExemplarCount` (ex.: grupo com 2 exemplares, nenhum disponível → adicional = 1, disponível = 0).
- O exemplar principal entra em `availableExemplarCount` e na distribuição, mas não em `additionalExemplarCount`.

## Estado de UI (`DuplicatesUiState`, `DuplicatesViewModel`)

| Campo | Tipo | Regra |
|---|---|---|
| `activeFilterCount` (novo) | `Int` | 0..6, derivado de `filter.activeDimensionCount`. |
| `isFilterSheetOpen` (novo) | `Boolean` | `false` inicial; só apresentação; não persistido. |
| `expanded` (novo) | `Boolean` | `false` inicial: até 5 grupos visíveis quando `groups.size > 5`; volta a `false` ao aplicar filtro ou limpar filtros. Não persistido. |
| `filter`, `options`, `report`, `loading`, `error`, `route` | — | Como hoje. |

Ações novas: `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`. Ações existentes preservadas: `applyFilter`, `clearFilters`, `retry`. `applyFilter` e `clearFilters` recolhem a lista (`expanded = false`).

## Exibição e exportação

- **Grupos visíveis**: `groups.take(5)` quando `!expanded && groups.size > 5`; senão `groups` inteiro. Botão «Ver todos (N)»/«Recolher» aparece só quando `groups.size > 5`; `N = groups.size`.
- **Indicadores, distribuição, contagem e exportação**: leem `report` inteiro, nunca a lista reduzida.
- **Exportação**: `ReportExportSpec` preservado — `slug = "duplicatas-disponiveis"`, 3 linhas de resumo (`report_duplicates_origin`, `report_duplicates_summary`, `report_duplicates_note`), tabela com as 9 colunas atuais e uma linha por exemplar de todos os grupos, respeitando os filtros ativos. Formatos PDF/CSV/XLSX no sheet de `ReportExportBottomBar`.
- **Cores**: `LocalSelectionColors` do tema nos chips (ciano no escuro, laranja no claro); ações, barras e textos via `colorScheme`; sem cor fixa nova.
