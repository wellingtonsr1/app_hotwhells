# Data/Domain Contract: Movimentação em Lote de Exemplares entre Localizações

**Feature**: `041-movimentacao-lote-exemplares` · **Data**: 2026-12-31 · **Status**: aprovado em 2026-12-31 (D-041-05, D-041-06, D-041-09, D-041-11); aguarda autorização de implementação · **Schema**: v9 (inalterado)

## 1. Extensão de leitura (aditiva, sem schema)

Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/LocationModels.kt`:

```kotlin
public data class InventoryItem(
    val exemplarId: String,
    val variantId: String,
    val title: String,          // "Fabricante · Modelo"
    val internalCode: String,
    val condition: Condition,
    val locationName: String?,  // nome da localização real (NULL = sem localização)
    val locationId: String? = null, // NOVO: ID da localização real
    val rowVersion: Long = 0L,      // NOVO: versão do exemplar no momento da leitura
)
```

Em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/InventoryDao.kt` (`LocationDao.observeContents`, `InventoryRow`): incluir `e.location_id AS location_id` e `e.row_version AS row_version`; `InventoryRow` ganha `locationId: String?` e `rowVersion: Long`. Em `LocationMappers.toDomain()`: mapear os dois campos. A CTE, o filtro (`status = 'OWNED' AND location_id IN subtree`) e a ordenação permanecem os mesmos. A consulta não muda o schema nem gera migração.

Contrato: todo item retornado tem `locationId != null` (por construção do WHERE); `locationName` é o nome correspondente (LEFT JOIN). `rowVersion` é o valor de `exemplar.row_version` no instante da leitura e serve como `expectedRowVersion` da movimentação (Art. I.12).

## 2. Domínio: solicitação de movimentação

Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/ItemRepositories.kt` (junto a `ExemplarRepository`):

```kotlin
/** Pedido de movimentação de um exemplar em lote (sem persistência). */
public data class ExemplarMoveRequest(
    val exemplarId: String,
    val expectedRowVersion: Long,
)
```

Assinatura aditiva em `ExemplarRepository`:

```kotlin
/**
 * Movimenta N exemplares para [toLocationId] (NULL = Sem localização) em UMA transação.
 * Registra um movement e a trilha de auditoria por exemplar. Tudo ou nada.
 * Erros: Validation (lista vazia/IDs duplicados/destino inválido/exemplar não elegível/
 * destino igual à origem), NotFound (exemplar/localização), StaleWrite (versão divergente),
 * Blocked (exemplar não disponível/regra de negócio), Storage (falha inesperada).
 * Retorna a quantidade movida ([requests].size).
 */
public suspend fun moveMany(
    requests: List<ExemplarMoveRequest>,
    toLocationId: String?,
    note: String?,
): DomainResult<Int>
```

Regras do contrato:
- `note`: `note?.trim()?.ifBlank { null }` (mesma regra do `move` individual); não altera `exemplar.notes`.
- A ordem de processamento é a da lista recebida; o resultado é a quantidade movida; a operação é atômica.
- `move` (individual) mantém assinatura, comportamento, mensagens e regra atual (mesma localização permitida com observação). Internamente pode compartilhar um helper privado com `moveMany`, desde que os testes existentes e novos de regressão confirmem comportamento idêntico.
- Nenhuma validação de negócio fica só na UI: a transação repete todas as validações (fonte de verdade).
- Sem `batch_id`/tabela/coluna nova; sem `insertAll` obrigatório (opcional dentro da transação como otimização, sem mudança de semântica).

## 3. Validações e erros (contrato normativo)

| Ordem | Verificação (dentro da transação) | Erro se falhar | Mensagem de UI (chave) |
|---|---|---|---|
| 1 | `requests.isNotEmpty()` | `DomainError.Validation` | `location_batch_error_empty` |
| 2 | IDs sem duplicidade (`Set.size == size`) | `DomainError.Validation` | `location_batch_error_duplicates` |
| 3 | Destino `null` OU (`locationDao.findById` existe e `archivedAt == null`) | `NotFound` / `Validation` | `location_batch_error_destination_missing` / `_archived` |
| 4 | Cada exemplar existe (`findById`) | `NotFound` | `location_batch_error_item_missing` |
| 5 | Cada exemplar está `OWNED` | `Validation`/`Blocked` | `location_batch_unavailable_items` |
| 6 | `current.rowVersion == request.expectedRowVersion` | `StaleWrite` | `location_batch_error_item_changed` |
| 7 | `current.locationId != toLocationId` (quando destino é localização; para `null`, sempre verdadeiro no escopo) | `Validation` | `location_batch_same_origin` |
| 8 | `setLocation(...)` afeta 1 linha | `StaleWrite` | idem |
| 9 | `movementDao.insert(...)` e `auditLogWriter.record(...)` | exceção → `Storage` | `location_batch_error_failed` |

Em qualquer falha, a transação desfaz tudo (nenhum exemplar, `movement`, `history_entry` ou contador alterado). As mensagens técnicas não vazam para o usuário; o diagnóstico registra IDs/contagem (sem dados sensíveis).

## 4. Operação atômica — fluxo de dados

Para cada exemplar, na mesma transação:
1. `exemplar.setLocation(id, toLocationId, millis, expectedVersion = expectedRowVersion)` — incrementa `row_version` e `updated_at`.
2. Insere `MovementEntity(id = UUID, exemplarId, at = millis, fromLocationId = current.locationId, toLocationId = toLocationId, note = noteNormalizada)`.
3. `auditLogWriter.record("exemplar", exemplarId, "location_id", current.locationId, toLocationId, "app", agora)`.

Invariantes: ver `data-model.md` (I-041-01…I-041-09). Tabela `movement` imutável; `history_entry` só recebe a linha de `location_id`.

## 5. Contrato de estado/ViewModel (para UI e testes)

- `LocationContentsViewModel` é a fonte de verdade da tela e do modo de seleção; estado exposto em `StateFlow`.
- `SelectedItem`: `exemplarId`, `locationId` (real), `rowVersion` (lidos da lista).
- `destinationId: String?` + `destinationChosen: Boolean` distinguem «não escolhido» de «Sem localização».
- `onConfirm()` ignora chamadas enquanto `executing == true` (idempotência de UI) e chama `exemplarRepository.moveMany(...)` uma vez; o botão fica desabilitado durante a execução.
- Após sucesso: estado volta a normal, seleção/observação limpas, `message` de sucesso (plural + destino); os Flows (`observeContents`, `observeActive`, `observeTree`, `observeOwnedCounts` e consultas do Catálogo) emitem e as telas atualizam.
- Falha: estado permanece em seleção/etapa apropriada com `message` de erro; seleção preservada; conflito de versão exige revisão/reconciliação (não repetição cega).
- Rotação/recriação: estado no ViewModel + `SavedStateHandle` (`query`, `selected` com versões, `destinationId/chosen`, `note`, `selectionMode`); `executing` não é restaurado como «em andamento» após morte do processo (o banco reflete o resultado real; seleção reconciliada).
- Regras de conciliação: ao receber nova lista, IDs selecionados ausentes/não elegíveis (ex.: `locationId` mudou ou `rowVersion` mudou) são sinalizados; o avanço fica bloqueado até revisão.

## 6. Compatibilidade e consumidores

- Consumidores atuais de `InventoryItem` (tela de conteúdo, `LabelLocationItemsTest`, `LocationsTest`, `LocationMappers`) continuam válidos (campos novos com default); atualizar apenas onde o dado novo for usado.
- `ExemplarRepository` (interface) ganha `moveMany`; implementações existentes de produção: `ExemplarRepositoryImpl`; fakes/mocks de teste que implementam a interface precisam do novo método (compilação guia; os testes novos usam fake/real Room conforme o caso).
- `LocationRepository`, `AppDatabase`, `DatabaseSchema`, backup, relatórios, anúncios, negociações, comprovantes e financeiro: **sem alteração**.
- `ExemplarDetailScreen`/`MoveSheet`: extração neutra do campo de destino (D-041-07), preservando textos/ordem/comportamento; testes instrumentados do fluxo individual devem continuar verdes.

## 7. Testes contratuais previstos

- **Unidade/domínio**: normalização de `note`, regras de seleção (resultados × todos), validação de destino×origem, IDs duplicados, sem seleção, pluralização/mensagens, reconciliação. (NFR-808)
- **Dados/Room (banco isolado)**: `moveMany` com 1/10/90/100/1.000 exemplares; origens distintas; Sem localização; observação; rollback em falha de `insert` de histórico (injeção/constraint); `StaleWrite`; exemplar não OWNED; destino arquivado/inexistente; duplicados; integridade `foreign_key_check`; `row_version`; preservação de `exemplar.notes` e demais tabelas.
- **Regressão**: `ExemplarRepositoryTest` (move individual), `LocationRepositoryTest` (12), `ExemplarDetailViewModelTest`/`ExemplarDetailConflictTest`, backup (`BackupServiceTest`, `BackupIntegrityTest`), relatórios (`ReportRepositoryImpl`), instrumentados de Localizações/etiquetas e ficha.
