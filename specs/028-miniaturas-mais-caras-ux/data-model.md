# Data Model — Spec 028: Miniaturas mais caras

**Data**: 2026-12-18
**Base visual**: tela «Composição da coleção» (feature 027)

Nenhuma entidade persistida é alterada. O domínio do ranking continua igual; o modelo abaixo cobre o estado de UI e os dados exibidos.

## Domínio (`core/domain/.../PriceRankingReport.kt` — inalterado)

### `PriceRankingFilter` (existente)

| Campo | Tipo | Regra |
|---|---|---|
| `manufacturerId`, `seriesId`, `scale`, `variantId`, `locationId`, `condition` | `String?` | Dimensões por entidade; `seriesId = NO_SERIES` para «Sem série». |
| `fromDate`, `toDate` | `IsoDate?` | Período pela data da base, inclusivo, `fromDate <= toDate`. |
| `minValueCents`, `maxValueCents` | `Long?` | Faixa de valor da base, inclusiva, `min <= max`. |

### `PriceRankingReport` e `PriceRankingItem` (existentes)

Inalterados: `base`, `order`, `items` (ordenados por valor da base, modelo, código interno), `consideredCount`, `withoutBaseValueCount`, `exitedCount`; cada item traz código, modelo, fabricante, série, variante, foto, valor da base, data de referência, pago, estimado, diferença, fonte, datas e status. A posição no ranking (`1º`, `2º`…) é derivada do índice da lista só na exibição e não é gravada nem exportada como campo novo (a ordem das linhas exportadas continua a mesma).

## Estado de UI (`PriceRankingUiState`, `PriceRankingViewModel`)

| Campo | Tipo | Regra |
|---|---|---|
| `activeFilterCount` | `Int` | 0..8: número de dimensões ativas — fabricante, série, escala, variante, localização, condição (cada uma vale 1 quando não nula) + período (1 se `fromDate` ou `toDate` preenchido) + faixa de valor (1 se `minValueCents` ou `maxValueCents` preenchido). Derivado de `filter`. |
| `isFilterSheetOpen` | `Boolean` | Só apresentação; `false` inicial; não persistido. |
| `expanded` | `Boolean` | Lista além do Top 5 (5 itens visíveis quando `false` e houver mais que 5); `false` inicial; volta a `false` ao trocar base, trocar ordem, aplicar filtro ou limpar filtros. Não persistido. |
| `base`, `order`, `filter`, textos de data/valor, `options`, `report`, `filterErrorRes` | — | Persistidos/derivados como hoje (`SavedStateHandle`, chaves `report_priciest_*`). |

Ações novas: `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`, `selectOrder(PriceSortOrder)`. Ações existentes mantidas: `selectBase`, `toggleOrder` (inverte a ordem), `applyFilter`, `clearFilters`, `updateFromDate`, `updateToDate`, `updateMinValue`, `updateMaxValue`, `retry`.

## Exibição e exportação

- **Lista exibida**: `items.take(5)` quando `expanded == false` e `items.size > 5`; senão `items` inteiro. Indicadores, origem, contagem de «Ver todos (N)» e exportação leem `report.items` inteiro.
- **Exportação**: `priceRankingExportSpec` inalterado (10 colunas, resumo com base ativa, contagem de sem valor e aviso de estimativa quando a base é «Valor estimado»), formatos no `ModalBottomSheet` via `ReportExportBottomBar`.
- **Cores**: seleção de chips via `LocalSelectionColors` (ciano no escuro, laranja no claro); ações/barras via `colorScheme`; nenhuma cor fixa nova.
