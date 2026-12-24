# Data Model: Modo vitrine / apresentação

## Banco de dados

Nenhuma tabela, coluna ou migração nova. A versão do banco não muda. A vitrine só lê as tabelas existentes `exemplar`, `variant`, `car_model`, `manufacturer`, `color`, `photo`, `collection_item`.

## Entidades de leitura

### ShowcaseScope (domínio)

| Variante | Significado |
|---|---|
| `All` | Acervo inteiro (aberto pelo Catálogo) |
| `Collection(collectionId)` | Exemplares dos itens de uma coleção (aberto pelo detalhe da coleção) |

### ShowcaseItem (domínio)

| Campo | Tipo | Origem | Regra |
|---|---|---|---|
| `exemplarId` | `String` | `exemplar.id` | Chave estável usada em testes e no estado da tela |
| `manufacturerName` | `String` | `manufacturer.name` | Parte 1 da legenda |
| `modelName` | `String` | `car_model.name` | Parte 2 da legenda |
| `variantLabel` | `String?` | `color.name` | Parte 3 da legenda; `null` quando não há cor, e a legenda omite a parte |
| `photoPath` | `String` | `photo.path` | Caminho relativo a `filesDir`; sempre presente |

A legenda é `fabricante · modelo · variante`, sem valores, localização ou notas.

### ShowcaseRow (DAO)

Projeção SQL de uma linha: `exemplar_id`, `manufacturer_name`, `model_name`, `variant_label`, `photo_path`.

## Regras de seleção (SQL)

1. `exemplar.status = 'OWNED'` (exclui `SOLD`, `TRADED`, `ARCHIVED`).
2. `variant.archived_at IS NULL`.
3. Existe `photo` do exemplar; a foto escolhida segue a prioridade do catálogo: `ORDER BY (1 - is_primary), sort_order, captured_at` com `LIMIT 1`.
4. Escopo `All`: sem filtro de coleção.
5. Escopo `Collection`: exemplar cujo `variant_id` casa com um item de variante ativo da coleção **ou** cujo modelo da variante casa com um item de modelo ativo da coleção. `DISTINCT` evita exemplar repetido quando os dois itens existem. Item `non_collectible = 1` continua valendo (regra da spec, edge case).

## Ordem da sequência

- `All`: `manufacturer.name COLLATE NOCASE`, `car_model.name COLLATE NOCASE`, `variant.created_at`, `variant.id`, `exemplar.created_at`, `exemplar.id`.
- `Collection`: `COALESCE(manufacturer.name || ' · ' || car_model.name || COALESCE(' · ' || color.name, ''), car_model.name, '') COLLATE NOCASE`, depois `exemplar.created_at`, `exemplar.id`.

Ordem estável: o índice não muda quando um exemplo entra ou sai.

## Estado da tela (não persistido)

| Campo | Tipo | Regra |
|---|---|---|
| `loading` | `Boolean` | `true` até a primeira entrega do `Flow` |
| `items` | `List<ShowcaseItem>` | Lista do escopo atual |
| `currentIndex` | `Int` | Sempre `0` quando `items` não está vazia; `-1` quando vazia |
| `pausedByUser` | `Boolean` | Inicia `false`; alternado pelo botão Pausar/Retomar |
| `pausedBySystem` | `Boolean` | `true` entre `ON_PAUSE` e `ON_RESUME` |
| `legendVisible` | `Boolean` | Inicia `true` |
| `error` | `Boolean` | `true` quando a leitura falha |

Nada é gravado: preferências, índice e legenda se perdem ao fechar a vitrine (FR-012, FR-019).

## Transições

- `onItemsChanged`: itens iguais aos atuais → mantém índice. Lista vazia → índice `-1`. Índice fora da faixa → volta para o início (índice `0`) ou mantém se ainda válido.
- `next()`: `index = (index + 1) % size`.
- `previous()`: `index = (index - 1 + size) % size`.
- `skipUnloadable()`: avança um item (mesma regra de `next`); não faz nada com 0 ou 1 item.
- `togglePause()`: alterna `pausedByUser`.
- `toggleLegend()`: alterna `legendVisible`.
- `onSystemPause()` / `onSystemResume()`: liga e desliga `pausedBySystem`.
- `onError()`: define `error = true` só quando falha a leitura; o fluxo de fotos ausentes usa `skipUnloadable`.

Regra de avanço automático: roda só quando `items.size > 1`, `!pausedByUser`, `!pausedBySystem`, sem erro; espera 4 s e chama `next()`. Ao retomar ou despausar, espera 4 s de novo a partir do exemplar atual.

`ShowcasePager` (objeto puro no domínio): `next(index, size)` e `previous(index, size)` implementam as duas transições com ciclo; retornam `-1` quando `size <= 0`.

## Invariantes

- Nenhuma operação de escrita existe nesta feature.
- Com `items.size == 1`, o índice permanece `0` e o tempo não reinicia.
- Com `items` vazia, a tela mostra o estado vazio e não exibe foto, legenda nem controles de sequência.
- `photo_path` nunca é vazio; exemplar sem foto fica fora da sequência.
