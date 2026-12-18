# Data Model — Spec 026: Gastos por período

**Feature**: 026-gastos-por-periodo-ux | **Data**: 2026-12-17
**Nota:** nenhuma entidade persistida é alterada. O modelo abaixo é o modelo de domínio/UI em memória.

## Entidades de domínio existentes (sem mudança de cálculo)

### SpendingPeriod / SpendingPeriodPreset
- Presets: `LAST_7_DAYS`, `LAST_30_DAYS` (padrão), `LAST_90_DAYS`, `LAST_12_MONTHS`, `CURRENT_YEAR`, `PREVIOUS_YEAR`, `CUSTOM`.
- `from`, `to` (`IsoDate?`) só valem para `CUSTOM`.
- Regra: `isValid` = `CUSTOM` sem datas ou `from <= to`.

### SpendingFilter
- Campos: `manufacturerId`, `seriesId` (pode ser `CompositionFilter.NO_SERIES`), `scale`, `variantId`, `locationId`, `condition`, `minValueCents`, `maxValueCents`.
- `isActive`: qualquer campo não nulo. `rangeValid`: `min <= max`.

### SpendingGroup (fabricante/série)
- `key`, `label` (rótulo canônico de exibição), `totalCents`, `purchases`, `members: List<SpendingAcquisitionItem>`, `normalized: Boolean` (true quando o grupo uniu nomes diferentes na exibição).
- `averageTicketCents`: derivado, arredondado ao centavo (sem `Double`).
- `participacaoPercentual`: derivada na UI = `totalCents / report.totalCents` (0 quando total = 0); não gravada.

### SpendingMonth
- `yearMonth` (`yyyy-MM`), `totalCents`, `purchases`, `members`, `averageTicketCents`.

### SpendingComparison
- `previousTotalCents`, `differenceCents`, `percentTenths: Long?` (null quando anterior = 0), `comparable: Boolean`.
- Ausência de comparação (`SpendingReport.comparison == null`) ou `percentTenths == null` → estado neutro «sem base de comparação».

### SpendingReport
- `period`, `from`, `to`, `totalCents`, `purchases`, `withoutValue`, `byMonth`, `byManufacturer`, `bySeries`, `comparison`, `consideredCount`, `exitedCount`.
- Invariante mantida: `sum(byMonth.totalCents) == sum(byManufacturer) == sum(bySeries) == totalCents`.

### SpendingNameNormalizer
- `manufacturerKey(raw)`: remove acentos, caixa, pontuação, espaços.
- `seriesKey(raw)`: idem + remove prefixo `HW `.
- Uso: apenas chave de agrupamento em memória; nunca grava.

## Estado de UI (novo/ampliado em `SpendingUiState`)

Todos os campos de apresentação ficam em `SpendingUiState` (ViewModel). `activeTab`, `expandedTabs` e `selectedDetailKey` podem ser guardados com `rememberSaveable` na tela. `barScaleMode` começa em `PROPORTIONAL` e não é persistido. `isFilterSheetOpen` não é persistido.

| Campo | Tipo | Origem | Persistência |
|---|---|---|---|
| `activeTab` | `SpendingTab` (`MONTH`, `MANUFACTURER`, `SERIES`) | `SpendingUiState` (ViewModel) | `rememberSaveable` |
| `barScaleMode` | `BarScaleMode` (`PROPORTIONAL` padrão, `READABLE`) | `SpendingUiState` (ViewModel) | não persistido (decisão) |
| `expandedTabs` | `Set<SpendingTab>` | `SpendingUiState` (ViewModel) | `rememberSaveable` |
| `selectedDetailKey` | `String?` | `SpendingUiState` (ViewModel) | `rememberSaveable` |
| `isFilterSheetOpen` | `Boolean` | `SpendingUiState` (ViewModel) | não persistido |
| `activeFilterCount` | `Int` (derivado) | `filter` + período fora do padrão | derivado |

Campos existentes preservados: `period`, `filter`, `options`, `report`, `customFromText`, `customToText`, `minValueText`, `maxValueText`, `filterErrorRes`, `drillDownKind`, `drillDownKey`, `showWithoutValue`, `loading`, `error`, `baseExemplarCount`, `baseIsEmpty`.

## Regras de apresentação

1. Top 5 = só visualização; `report.by*` e `spendingExportSpec` sempre usam a lista completa.
2. Filtros ativos: `activeFilterCount` = número de campos não nulos em `SpendingFilter` (0..8). O período fora do padrão não entra no badge, continua destacado nos chips.
3. Participação percentual e ticket médio são calculados só para exibição; não alteram os valores financeiros.
4. Nomes originais nunca são substituídos nos dados; `label` canônico só no cartão do ranking.
5. Seletor de período (alterado em 2026-12-18): a UI usa só o intervalo «De»/«Até» do sheet, aplicado como `SpendingPeriodPreset.CUSTOM`. O enum e o cálculo dos presets permanecem no domínio; primeira abertura continua em `LAST_30_DAYS`. `isPeriodSheetOpen` não é persistido; os textos `De`/`Até` ficam em `customFromText`/`customToText`.
