# Modelo de Dados e Apresentação — Spec 032: Financeiro

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Nenhuma entidade persistida, tabela, coluna, consulta ou cálculo de domínio muda. Este documento descreve apenas os dados já existentes e o estado de apresentação da tela.

## Entidades existentes (inalteradas)

### `FinanceSummary` (`core/domain/.../FinanceModels.kt`)
| Campo | Origem | Uso na tela |
|---|---|---|
| `investedCents` | agregação existente | cartão "Total investido" |
| `estimatedCents` | agregação existente | cartão "Valor estimado" |
| `differenceCents` (derivado) | `estimatedCents - investedCents` | cartão "Diferença"; cor de erro se negativo |
| `averageCostCents` (derivado) | `investedCents / exemplarsWithValue`; `null` se sem valor | cartão "Custo médio" (`Sem valor` quando nulo) |
| `ownedExemplars` | agregação existente | nota "exemplares sem valor" |
| `exemplarsWithValue` | agregação existente | base do custo médio |
| `exemplarsWithoutValuation` | agregação existente | nota de valuation |
| `latestValuationDate` | agregação existente | nota "Avaliações até …" |

Validações preservadas: ausência de valor não vira R$ 0,00; média de zero itens é nula; diferença pode ser negativa.

### `SpendingSlice`
| Campo | Uso |
|---|---|
| `label: String?` | nome do fabricante/série/coleção; fallback "Sem série"/"Sem coleção" |
| `cents: Long` | valor total do grupo |

Listas atuais (ordenadas pelo repositório): `byManufacturer`, `bySeries`, `byCollection`. Nenhuma ordenação é refeita na tela.

### `PeriodSpending`
| Campo | Uso |
|---|---|
| `yearMonth: String` (`AAAA-MM`) | rótulo `MM/AAAA` via `formatYearMonthPtBr` |
| `cents: Long` | valor do mês |

Lista `byMonth` já filtrada por `FinancePeriod` e ordenada pelo repositório. Unicidade: um item por `yearMonth`. A duplicidade observada era de renderização, não de dados.

### `FinancialHistory` / `FinancialDisposal`
Campos e rótulos atuais preservados (vendas, trocas, valor, contraparte, código, item, tipo, data).

## Estado de apresentação (novo, não persistido)

| Estado | Tipo | Onde | Regra |
|---|---|---|---|
| `selectedGroup` | `FinanceGroup` (`MANUFACTURER`, `SERIES`, `COLLECTION`) | `rememberSaveable` na tela | Padrão `MANUFACTURER`; alternar mostra um grupo por vez e recolhe a lista do grupo para 5 itens. |
| `showAllHistory` | `Boolean` | `rememberSaveable` | 5 itens; "Ver todos (N)"/"Recolher"; estado existente da seção. |
| `showAllGroup` | `Boolean` | `rememberSaveable` | 5 itens do grupo atual; recolhe ao trocar de grupo. |
| `showAllMonths` | `Boolean` | `rememberSaveable` | 5 meses; "Ver todos (N)"/"Recolher". |
| `selectedPreset` | `String?` | `rememberSaveable` | Um dos 3 presets atuais; limpo ao aplicar período personalizado ou `Limpar`. |
| `showPeriodDialog` | `Boolean` | `rememberState` | Abre o diálogo de período. |
| `datePickerField` | `String?` | `rememberState` | Seletor de data para `De`/`Até`. |
| `openReport` | callback `() -> Unit` | parâmetro da tela | Navega para Gastos por período. |

## Derivados de exibição (funções puras, sem alterar domínio)

- **Total do agrupamento**: `soma de slice.cents` de todos os itens do grupo selecionado (não só os 5 visíveis).
- **Percentual do grupo**: `if (total > 0) slice.cents * 100.0 / total else null`; formatação pt-BR com 1 casa decimal (`82,2%`); `null` exibe `—` e não desenha barra.
- **Fração da barra**: `(percentual / 100f).coerceIn(0f, 1f)`; sem barra quando percentual nulo.
- **Total do período**: `byMonth.sumOf { it.cents }` sobre lista única.
- **Contagem de meses**: `byMonth.size` (plural atual `N meses exibido(s)`).
- **Limite visual**: `TOP_VISIBLE = 5`; cálculos e totais nunca usam a lista limitada.

## Invariantes de preservação

1. Nenhum valor exibido muda em relação ao código atual, exceto a soma do total do período que deixa de contar meses duplicados.
2. Ordenação de fabricante/série/coleção/mês e histórico permanece a do repositório/ViewModel.
3. Aquisições sem valor continuam fora do custo médio e não entram como zero.
4. Nenhum campo novo é adicionado a modelos de domínio, banco ou exportação.
5. O estado visual não é gravado em banco nem em `SavedStateHandle` além das chaves já existentes.
