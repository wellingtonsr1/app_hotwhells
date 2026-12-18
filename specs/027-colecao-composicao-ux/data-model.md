# Data Model — Spec 027: Coleção por fabricante, série e escala

**Data**: 2026-12-17

Nenhuma entidade persistida é alterada. O modelo abaixo é o resultado em memória da agregação do relatório e o estado de UI.

## Domínio (`core/domain/.../CompositionReport.kt`)

### `CompositionGroup` (existente, ganha campo opcional)

| Campo | Tipo | Regra |
|---|---|---|
| `key` | `String` | Chave de exibição: `manufacturer:<chave>`, `series:<chave>`, `scale:<escala>`, ou combinações com `\|`. `<chave>` = nome normalizado (caixa/acentos/espaços; série sem prefixo `HW `); série ausente = `__no_series__`. |
| `label` | `String` | Rótulo canônico: nome mais frequente no bucket; empate prefere maiúsculas e espaços extras; «Sem série» no caso sem série. |
| `distinctModels` | `Int` | Modelos distintos no bucket (cálculo atual). |
| `exemplars` | `Int` | Exemplares no bucket (cálculo atual). |
| `percentTenths` | `Long?` | Participação em décimos de ponto (cálculo atual); `null` sem total. |
| `normalized` | `Boolean = false` | `true` quando o bucket reúne mais de uma grafia do nome. Novo. |

Ordenação: `exemplars` ↓, `distinctModels` ↓, `label` (minúsculas) ↑ — inalterada.

### `CompositionReport` (existente)

| Campo | Regra |
|---|---|
| `grouping`, `totalModels`, `totalExemplars`, `groups`, `membersByKey`, `consideredExemplars`, `groupCount`, `exitedCount`, `isEmpty` | Inalterados. `membersByKey` e `groups` usam a nova chave de exibição. |

### `CompositionFilter` e `CompositionOptions` (existentes)

Inalterados: filtros por id de entidade, combinação por E, `NO_SERIES`; opções com rótulos originais (a normalização não altera as opções nem o filtro).

### `CompositionReportCalculator` (existente)

- `build(...)`: assinatura inalterada; passa a agrupar pela chave normalizada e preencher `normalized` (só exibição).
- `filter(...)` e `locationScope(...)`: inalterados.

## Estado de UI (`CompositionUiState`, `CompositionViewModel`)

| Campo | Tipo | Regra |
|---|---|---|
| `activeFilterCount` | `Int` | 0..6, dimensões não nulas de `CompositionFilter` (derivado). |
| `isFilterSheetOpen` | `Boolean` | Só apresentação; `false` inicial. |
| `barScaleMode` | `BarScaleMode` (`PROPORTIONAL` padrão, `READABLE`) | Só apresentação; não persistido. |
| `expanded` | `Boolean` | Lista além do Top 5; `false` inicial; volta a `false` ao trocar agrupamento ou aplicar/limpar filtro. |
| `grouping`, `filter`, `selectedGroupKey` | — | Persistidos no `SavedStateHandle` como hoje. |

Ações novas: `setFilterSheetOpen(Boolean)`, `selectBarScale(BarScaleMode)`, `setExpanded(Boolean)`.

## Exportação

`compositionExportSpec` continua usando todos os `report.groups` (colunas: grupo, modelos, exemplares, percentual) e o resumo com base, filtros, agrupamento e totais. O rótulo exportado é o `label` canônico; os nomes originais ficam nos registros detalhados/drill-down.
