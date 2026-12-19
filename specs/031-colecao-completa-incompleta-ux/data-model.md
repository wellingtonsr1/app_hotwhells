# Data Model — Spec 031: Coleção completa versus incompleta (UX/UI)

**Data**: 2026-12-19 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Nenhuma entidade persistida, tabela, migração, consulta ou regra de cálculo é alterada. O documento cobre o domínio existente (sem mudanças), o estado de UI (apresentação) e as regras derivadas de exibição/exportação.

## Domínio existente (`CompletionReport.kt`) — inalterado

### `CompletionCollection`

| Campo | Tipo | Regra (preservada) |
|---|---|---|
| `collectionId`, `name` | `String` | Identidade e nome da coleção ativa. |
| `known`, `owned` | `Int` | Soma de exemplares esperados/adquiridos dos itens colecionáveis, via `CollectionProgressCalculator`. |
| `itemCount` | `Int` | Quantidade de itens da coleção. |
| `status` | `CollectionReportStatus` | `COMPLETA` (`owned ≥ known`, `known > 0`), `INCOMPLETA`, `SEM_DEFINICAO` (`known ≤ 0`) ou `DADOS_INSUFICIENTES` (alvo arquivado/ausente ou esperado 0 com outro positivo). |
| `missing`, `acquired` | `List<CollectionItemStatus>` | Itens colecionáveis faltantes/adquiridos, ordenados por rótulo. |
| `percent` (derivado) | `Int?` | `(owned × 100) / known`, limite 0..100; `null` quando `known ≤ 0`. |
| `missingUnits` (derivado) | `Int` | `(known − owned).coerceAtLeast(0)`. |
| `missingItemLines`, `acquiredItemLines` | `Int` | Tamanho das listas. |

### `CompletionReport`

Inalterados: `collections` (filtradas por situação e ordenadas), `seriesWithoutDefinition` (série + fabricante, sem coleção coberta), `statusFilter`, `order`, `totalCount`, `completeCount`, `incompleteCount`, `undefinedCount`, `insufficientCount`, `isEmpty`. Contagens sempre sobre todas as coleções ativas (FR-6138).

### `CompletionReportCalculator` e `CollectionProgressCalculator`

Nenhuma alteração: classificação, percentual, faltantes, ordenação e séries sem definição continuam exatamente iguais.

### Persistência

Sem alteração. `SavedStateHandle` mantém `report_completion_status` (nome do enum ou ausente) e `report_completion_order` (`ALPHABETICAL` padrão). Nenhum estado visual novo é gravado no `SavedStateHandle`.

## Estado de UI (`CompletionUiState` / `CompletionViewModel`)

| Campo | Tipo | Regra |
|---|---|---|
| `loading`, `error`, `sourceIsEmpty`, `statusFilter`, `order`, `report` | — | Como hoje. |
| `activeFilterCount` (**novo**) | `Int` | `1` se `statusFilter != null`, senão `0`. Só leitura, para o badge. |
| `isFilterSheetOpen` (**novo**) | `Boolean` | `false` inicial; abre/fecha o `ModalBottomSheet`. |
| `expandedCollections` (**novo**) | `Set<String>` | `emptySet()` inicial: ids de coleções com cartão expandido. Recolhe ao mudar filtro ou ordem. |
| `seriesExpanded` (**novo**) | `Boolean` | `false` inicial: seção de séries sem definição recolhida. |

Origem: `Presentation` em `MutableStateFlow` combinado no `state` (padrão de `DuplicatesViewModel`/`ValuationViewModel`), sem chaves novas no `SavedStateHandle`. Ações novas: `setFilterSheetOpen(Boolean)`, `toggleCollectionExpanded(String)`, `setSeriesExpanded(Boolean)`. Ações atuais mantidas: `selectStatusFilter`, `clearFilters`, `selectOrder`, `retry` — as três primeiras também limpam `expandedCollections`.

## Regras de apresentação (derivados só de tela, sem tocar no domínio)

| Regra | Fórmula | Observação |
|---|---|---|
| Total de exemplares esperados | `collections.sumOf { it.known }` | Sobre todas as coleções ativas (`report.collections` é filtrado; usar os contadores/listas não filtrados — ver abaixo). |
| Total de exemplares adquiridos | `collections.sumOf { it.owned }` | Idem. |
| Completude geral | `pct = (ownedSum × 100) / knownSum` (inteiro, para baixo) das coleções com `status` `COMPLETA` ou `INCOMPLETA`; `null` se `knownSum ≤ 0` | **Não** é média de percentuais; exclui «Sem definição» e «Dados insuficientes». |
| Fração da barra | `percent / 100f` quando `percent != null`; sem barra quando `null` | Nunca representa desconhecido como 0%/100%. |
| Descrição acessível da barra | «Nome, situação, P% de completude, X de Y exemplares»; para `null`, «Nome, situação, completude não calculável» | Usada no cartão. |
| Cartão expandido | `collection.collectionId in expandedCollections` | Recolhido: nome, situação, percentual, X de Y exemplares, barra, faltantes, chevron, «Abrir coleção». Expandido: + itens/esperados/adquiridos/faltantes em texto e listas atuais. |
| Séries sem definição | visíveis só se `seriesExpanded` | Fechada por padrão; cabeçalho com contagem. |
| Exportação | `report.collections` + `report.seriesWithoutDefinition` inteiros | Ignora estado de expansão; respeita filtro aplicado. |

**Atenção de implementação:** como `report.collections` é a lista **filtrada** por situação, os totais derivados de exemplares e a «Completude geral» devem usar as coleções **não filtradas**. Opções sem alterar o domínio: (a) derivar do resultado do filtro quando `statusFilter == null` e, com filtro ativo, somar pelas listas `missing`/`acquired` não serve (unidades de itens incompletos); (b) adicionar em `CompletionUiState` o `report` sem filtro ou campos derivados preenchidos no ViewModel a partir da fonte. Decisão do plano: manter no ViewModel o `report` completo (sem filtro) para os indicadores e aplicar o filtro apenas na lista exibida, sem mudar `CompletionReportCalculator`; o `CompletionUiState` ganha `totalKnown`/`totalOwned`/`overallPercent` (derivados puros calculados uma vez por emissão). Ver [contracts/completion-ui.md](contracts/completion-ui.md).

## Exibição e exportação

- **Resumo**: `MetricCard` com valor primeiro — «Coleções analisadas» (`total`), «Completas», «Incompletas», «Sem definição», «Dados insuficientes», «Exemplares esperados», «Exemplares adquiridos»; 3 colunas (fonte < 1.3), 1 em compacto / 2 em médio+expandido (fonte ≥ 1.3).
- **Completude geral**: percentual em destaque, barra coral e legenda «Base: exemplares adquiridos de exemplares esperados · coleções completas e incompletas».
- **Cores**: `MaterialTheme.colorScheme.primary` para ações/barra e `LocalSelectionColors` nos chips; sem cor hardcoded.
- **Exportação**: `ReportExportSpec` atual preservado (`internal`) — título, resumo, tabela de coleções com 7 colunas (grupo, itens, esperados, adquiridos, faltantes, percentual, situação) e tabela de séries sem definição com 2 colunas (fabricante, série); formatos PDF/CSV/XLSX no sheet do `ReportExportBottomBar`.
- **Largura**: corpo em 1 coluna com largura útil máxima de 720 dp centralizada em telas largas; topo e barra de exportação ocupam a largura da tela com conteúdo interno alinhado.
