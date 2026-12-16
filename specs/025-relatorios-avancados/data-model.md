# Data Model — Relatórios avançados da coleção

**Feature**: 025-relatorios-avancados | **Data**: 2026-12-16
Complementa [spec.md](./spec.md) §3 e §7 e [research.md](./research.md).

## Sem alteração de schema
Nenhuma tabela, coluna ou migração nova. Room continua na versão 5 (FR-6330, PD-06). Não há escrita: todos os relatórios são somente leitura (RN-01).

## Entidades existentes usadas (leitura)

| Entidade (Room) | Campos usados | Relatórios |
|---|---|---|
| `exemplar` | `id`, `variant_id`, `internal_code`, `condition`, `status`, `location_id` | RF01–RF05 |
| `variant` | `id`, `model_id`, `series_id`, `release_year` | RF01–RF05 |
| `car_model` | `id`, `manufacturer_id`, `name`, `scale` | RF01–RF05 |
| `manufacturer` | `id`, `name` | RF01–RF05 |
| `series` | `id`, `name` | RF01–RF05 |
| `color` | `id`, `name` | rótulos |
| `photo` | `exemplar_id`, `path`, `is_primary`, `sort_order`, `captured_at` | RF02, RF04, RF05 |
| `acquisition` | `exemplar_id`, `date`, `price_cents`, `shipping_cents`, `discount_cents` | RF02, RF03, RF05 |
| `valuation` | `exemplar_id`, `value_cents`, `date`, `source`, `created_at` | RF02, RF05 |
| `duplicate_offer` | `exemplar_id`, `availability`, `asking_price_cents` | RF04 |
| `negotiation` | `exemplar_id`, `status`, `closed_at` | RF04 |
| `collection`, `collection_item` | `id`, `name`, `archived_at`, `variant_id`/`model_id`, `expected`, `non_collectible` | RF06 |
| `location` | `id`, `name`, `parent_id`, `archived_at` | filtro Localização |

População: todos os status (PD-01). Saídas (`SOLD`, `TRADED`, `ARCHIVED`) identificadas à parte.

## Modelos derivados (só memória / DTO de consulta)

| Modelo | Campos | Origem |
|---|---|---|
| `CompositionGroup` (RF01) | dimensões do agrupamento, `distinctModels`, `exemplars`, `percent` | `car_model.id`, `exemplar.id`, total |
| `PriceRankingItem` (RF02) | `exemplarId`, modelo, variante, `baseValueCents`, `referenceDate`, `paidCents?`, `estimatedCents?`, `differenceCents?` | aquisição e/ou última avaliação |
| `SpendingSummary` (RF03) | `periodStart?`, `periodEnd?`, `totalCents`, `purchases`, `withoutValue`, séries por mês/fabricante/série, comparação com janela anterior | `acquisition.date` |
| `DuplicateGroupItem` (RF04) | variante, `total`, `available`, exemplares (`internalCode`, condição, disponibilidade, negociação ativa) | `variant_id` com >1 exemplar |
| `ValuationItem` (RF05) | `exemplarId`, `paidCents`, `currentCents`, `absoluteDiff`, `percentDiff?`, motivo de exclusão (`SEM_AVALIACAO`, `SEM_AQUISICAO`, `DATAS_INCONSISTENTES`) | aquisição × última avaliação |
| `CollectionReportItem` (RF06) | `collectionId`, `known`, `owned`, `missing`, `percent: Int?`, status (`COMPLETA`, `INCOMPLETA`, `SEM_DEFINICAO`, `DADOS_INSUFICIENTES`) | `CollectionProgressCalculator` |

## Regras de ausência e cálculo
- `null` = ausente, com texto próprio; nunca `R$ 0,00` (RC-13).
- Percentuais RF01/RF02/RF03/RF05: 1 casa, meio para cima; RF06: inteiro do `CollectionProgressCalculator` (RC-12).
- Período ausente/invertido não aplica; última avaliação por `date DESC, created_at DESC` (RC-05).

## Estado de tela (ViewModel)
Cada relatório guarda: filtros ativos, agrupamento/base/período/ordem; padrões RF03 «Últimos 30 dias», RF02 «Valor estimado» (PD-09); estado local, sem partilha (PD-07).
