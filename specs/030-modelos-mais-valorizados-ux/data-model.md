# Data Model — Spec 030: Modelos mais valorizados (UX/UI)

**Data**: 2026-12-19 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Nenhuma entidade persistida, tabela, migração, consulta ou cálculo financeiro é alterado. O documento cobre o domínio existente com os dois acréscimos de leitura, o estado de UI e as regras de apresentação/exportação.

## Domínio existente (`ValuationReport.kt`, `ReportModels.kt`, `ValuationReportCalculator`)

### `ValuationFilter` (existente + derivado)

| Campo | Tipo | Regra |
|---|---|---|
| `manufacturerId`, `seriesId`, `scale`, `variantId`, `locationId`, `condition` | `String?` | As 6 dimensões atuais; `NO_SERIES` para «Sem série». |
| `fromDate`, `toDate` | `IsoDate?` | Período pela data da avaliação atual, inclusivo; `fromDate > toDate` inválido. |
| `minValueCents`, `maxValueCents` | `Long?` | Faixa sobre o valor atual estimado, inclusiva; `min > max` inválida. |
| `isActive`, `periodValid`, `rangeValid` | `Boolean` | Inalterados. |
| `activeDimensionCount` (**novo, derivado**) | `Int` | 0..8: 6 dimensões não nulas + (período com qualquer ponta ≠ nula) + (faixa com qualquer limite ≠ nulo). Só leitura, para o badge. |

Persistência: mesmas chaves `report_valuations_*` (`manufacturer`, `series`, `scale`, `variant`, `location`, `condition`, `from_date`, `to_date`, `min_value`, `max_value`, `from_text`, `to_text`, `min_text`, `max_text`) no `SavedStateHandle`. Nenhum filtro novo.

### `ValuationItem` (existente + campo de leitura)

Inalterados: `exemplarId`, `internalCode`, `modelName`, `manufacturerName`, `seriesName`, `variantLabel`, `primaryPhotoPath`, `paidCents`, `currentCents`, `acquisitionDate`, `valuationDate`, `valuationSource`, `exclusion`, `status`; derivados `isExit`, `absoluteDiffCents`, `percentTenths`, `isCalculable`, `percentNotCalculableZeroCost`.

| Campo novo (leitura) | Tipo | Origem | Regra |
|---|---|---|---|
| `scale` | `String? = null` | `ReportExemplar.scale` | Só exibição no cartão. Default `null` preserva construtores existentes; `ValuationItem.from` recebe `scale` (novo parâmetro com default) e o preenche. |

### `ValuationReport` e `ValuationReportCalculator`

Inalterados: `order` (PERCENT padrão; ABSOLUTE), `items` ordenados, `exclusions` por nome/código, `consideredCount`, `exitedCount`; derivados `completeBaseCount`, `appreciatedCount`, `depreciatedCount`, `stableCount`, `insufficientDataCount`, `inconsistentDatesCount`, `isEmpty`. Regras de exclusão (sem avaliação, sem aquisição, datas inconsistentes), população (todos os status, saída marcada), `Acquisition.totalCost()` e arredondamento percentual (1 casa, meio para cima) não mudam.

## Estado de UI (`ValuationUiState`, `ValuationViewModel`)

| Campo | Tipo | Regra |
|---|---|---|
| `loading`, `error`, `baseIsEmpty`, `order`, `filter`, `options`, `report`, textos e `filterErrorRes` | — | Como hoje. |
| `activeFilterCount` (**novo**) | `Int` | `filter.activeDimensionCount` (0..8). |
| `isFilterSheetOpen` (**novo**) | `Boolean` | `false` inicial; abre/fecha o sheet; não vai para `SavedStateHandle`. |
| `expanded` (**novo**) | `Boolean` | `false` inicial: até 5 exemplares visíveis quando `report.items.size > 5`. Recolhe (`false`) ao aplicar filtro, limpar filtros ou trocar a ordem. |
| `expandedItems` (**novo**) | `Set<String>` | `emptySet()` inicial: ids de exemplares com cartão expandido. Recolhe (`emptySet()`) ao aplicar filtro, limpar filtros ou trocar a ordem. |

Origem: `Presentation` em `MutableStateFlow` combinado com dados/ordem/filtro/input no `state`, no padrão de `DuplicatesViewModel`. Ações novas: `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`, `toggleItemExpanded(String)`. Ações atuais mantidas: `selectOrder`, `applyFilter`, `clearFilters`, `updateFromDate`, `updateToDate`, `updateMinValue`, `updateMaxValue`, `retry`.

Na validação: `applyFilter`/`clearFilters`/`selectOrder` também limpam `expandedItems`; `clearFilters` zera textos e erros como hoje. Erros de filtro são exibidos no sheet; o estado guarda o texto inválido e a última mensagem até correção/limpeza.

## Regras de apresentação (derivados só de tela)

| Regra | Fórmula | Observação |
|---|---|---|
| Posição no ranking | índice (1-based) em `report.items` | Índice sempre sobre a lista completa ordenada; Top 5 só recorta a exibição. |
| Itens visíveis | `if (expanded || items.size <= 5) items else items.take(5)` | `N` do botão = `items.size`. |
| Maior percentual positivo | `items.maxOfOrNull { it.percentTenths?.takeIf { p -> p > 0 } ?: 0L } ?: 0L` | Usa `percentTenths` (décimos); base da barra. |
| Fração da barra | `if (max > 0 && p != null && p > 0) (p / max.toFloat()).coerceIn(0f, 1f) else 0f` | ≤ 0 ou nulo → trilho vazio; nunca coral. |
| Legenda da barra | com `max > 0`: percentual formatado de `max`; senão «Sem valorização positiva no ranking» | Visível e explicada na ajuda; descrição acessível em cada barra. |
| Cartão expandido | `item.exemplarId in expandedItems` | Conteúdo extra: variante, código, período, fonte, linha de base. |
| Exclusões | `report.exclusions` | Sem posição, barra, expansão ou abertura de ficha (comportamento atual). |
| Exportação | `report.items` + `report.exclusions` inteiros | Ignora Top 5 e expansão; respeita filtros aplicados. |

## Exibição e exportação

- **Resumo**: 6 `MetricCard` atuais (`complete`, `appreciated`, `depreciated`, `stable`, `insufficient`, `inconsistent`), `valueFirst = true`; 3 colunas (fonte < 1.3), ou 1 coluna em compacto / 2 em médio+expandido (fonte ≥ 1.3).
- **Cores**: `MaterialTheme.colorScheme.primary` para ações/barra e `LocalSelectionColors` nos chips; sem cor hardcoded.
- **Exportação**: `ReportExportSpec` atual preservado, agora `internal` — título, slug `modelos-mais-valorizados`, resumo com base/indicadores/nota, tabela de ranking com as 12 colunas atuais e tabela de exclusões com as 6 colunas atuais; formatos PDF/CSV/XLSX no sheet do `ReportExportBottomBar`, feedback só após gerar o arquivo.
- **Largura**: corpo em 1 coluna com largura útil máxima de 720 dp centralizada em telas largas; topo e barra de exportação ocupam a largura da tela com conteúdo interno alinhado.
