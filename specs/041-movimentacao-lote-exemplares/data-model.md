# Data Model: Movimentação em Lote de Exemplares entre Localizações

**Feature**: `041-movimentacao-lote-exemplares` · **Data**: 2026-12-31 · **Status**: modelo e transação aprovados em 2026-12-31 (D-041-05, D-041-11); implementação não iniciada · **Schema**: mantido em **v9** (nenhuma tabela/coluna nova; nenhuma migração)

## Princípios do modelo

1. Reaproveitar integralmente as tabelas existentes: `location`, `exemplar`, `movement` e `history_entry`.
2. O lote é uma **operação transitória**: não há entidade persistida de lote nesta versão (D-041-09). Cada exemplar movido recebe seu próprio `movement` e `history_entry` na mesma transação.
3. A única mudança de leitura é aditiva: `InventoryItem`/`InventoryRow`/`observeContents` passam a trazer `location_id` real e `row_version` do exemplar (D-041-05), para validação de origem/versão e agrupamento por origem. Nenhuma mudança de schema, backup ou migração.
4. Invariantes de integridade: um exemplar só muda de localização com registro de movimentação; toda versão mutada é conferida por `row_version`; tudo ou nada.

## Modelo existente reutilizado

```text
location (1) ──parent_id──> location (0..N)          hierarquia; FK RESTRICT; índice parent_id
location (1) ──location_id──> exemplar (0..N)        FK RESTRICT; índice location_id; NULL = sem localização
exemplar (1) ──exemplar_id──> movement (0..N)        FK RESTRICT; índice (exemplar_id, at DESC)
location (0..1) ──from_location_id──> movement       FK RESTRICT; NULL = sem origem
location (0..1) ──to_location_id──> movement         FK RESTRICT; NULL = sem destino
history_entry                                        trilha de auditoria (entity_type/entity_id/field/old/new/source/at)
```

### Tabela `location` (existente — sem alteração)

| Coluna | Tipo | Nulável | Observação |
|---|---|---|---|
| `id` | TEXT (UUID) | não | PK |
| `type` | TEXT | não | enum em inglês (ENVIRONMENT, CABINET, RACK, SHELF, CRATE, DRAWER, DISPLAY, COMPARTMENT, CUSTOM) |
| `name` | TEXT | não | nome exibido |
| `parent_id` | TEXT | sim | FK `location.id` (RESTRICT), índice; árvore livre; ciclo impedido no domínio |
| `archived_at` | INTEGER | sim | NULL = ativa; destinos devem ser ativas |
| `created_at`, `updated_at` | INTEGER (ms) | não | |

Contagens: não há coluna de contagem. `observeOwnedCounts()` agrupa `exemplar` OWNED por `location_id`; `LocationTree` soma a subárvore em memória (`subtreeExemplarCount`).

### Tabela `exemplar` (existente — só `location_id`, `row_version`/`updated_at` mudam na operação)

| Coluna | Tipo | Nulável | Observação |
|---|---|---|---|
| `id` | TEXT (UUID) | não | PK |
| `variant_id` | TEXT | não | FK `variant.id` (RESTRICT); não muda |
| `internal_code` | TEXT | não | único; não muda |
| `condition` | TEXT | não | SEALED/LOOSE/DAMAGED…; não muda |
| `packaging_condition` | TEXT | sim | não muda |
| `location_id` | TEXT | sim | FK `location.id` (RESTRICT); **único campo de vínculo alterado**; NULL = sem localização |
| `status` | TEXT | não | OWNED/…; o lote só trata OWNED (FR-835); não muda |
| `notes` | TEXT | sim | observações do exemplar; **não** recebe a observação da movimentação |
| `row_version` | INTEGER | não | concorrência otimista (Art. I.12); incrementada por `setLocation` |
| `created_at`, `updated_at` | INTEGER (ms) | não | `updated_at` atualizado por `setLocation` |

### Tabela `movement` (existente — um registro imutável por exemplar movido)

| Coluna | Tipo | Nulável | Observação |
|---|---|---|---|
| `id` | TEXT (UUID) | não | PK; novo UUID por registro (mesmo na operação em lote) |
| `exemplar_id` | TEXT | não | FK `exemplar.id` (RESTRICT); índice composto com `at` DESC |
| `at` | INTEGER (ms) | não | instante da operação (`Instant.now(clock).toEpochMilli()`); igual para todos os exemplares do lote |
| `from_location_id` | TEXT | sim | **origem real** de cada exemplar no momento da transação (ou NULL, se o exemplar estiver sem localização) |
| `to_location_id` | TEXT | sim | destino escolhido; NULL = Sem localização |
| `note` | TEXT | sim | observação da operação (trim; em branco → NULL); mesma para todos, se informada |

Regras: `MovementDao.insert` ABORT; tabela nunca é atualizada nem apagada; sem coluna de lote nesta versão (D-041-09). Ordenação do histórico: `at DESC` por exemplar (cada exemplar tem um registro por operação; operações sucessivas no mesmo ms mantêm o comportamento atual do fluxo individual, sem alteração).

### Tabela `history_entry` (existente — trilha de auditoria)

Por exemplar movido, dentro da transação (`AuditLogWriter.record`): `entity_type = "exemplar"`, `entity_id = exemplarId`, `field = "location_id"`, `oldValue` = origem real (ou null), `newValue` = destino (ou null), `source = "app"`, `at` = instante da operação. Nenhum outro campo auditado.

## Extensão de leitura (aditiva, sem schema)

### Modelo de domínio `InventoryItem` (hoje → proposto)

| Campo | Hoje | Proposto | Motivo |
|---|---|---|---|
| `exemplarId` | sim | sim | seleção por ID única |
| `variantId` | sim | sim | (sem uso novo) |
| `title` | sim | sim | «Fabricante · Modelo» — exibição e busca |
| `internalCode` | sim | sim | exibição/identificação |
| `condition` | sim | sim | exibição |
| `locationName` | sim | sim | origem real exibida (nome; pode ser null) |
| `locationId` | — | **sim, `String? = null`** | origem real por ID (destino≠origem; agrupamento por origem; resumo) |
| `rowVersion` | — | **sim, `Long = 0L`** | versão esperada por exemplar (concorrência/detecção de alteração) |

Defaults preservam construtores existentes (`LabelLocationItemsTest`, `LocationsTest` e `LocationMappers`), sem quebra de compilação dos consumidores atuais.

### Consulta `LocationDao.observeContents` (hoje → extensão aditiva aprovada — D-041-05)

Mantém a CTE recursiva e o filtro; acrescenta duas colunas:

```sql
WITH RECURSIVE subtree(id) AS (
    SELECT id FROM location WHERE id = :locationId
    UNION ALL
    SELECT l.id FROM location l JOIN subtree s ON l.parent_id = s.id
)
SELECT e.id AS exemplar_id,
       e.variant_id AS variant_id,
       m.name AS model_name,
       mf.name AS manufacturer_name,
       e.internal_code AS internal_code,
       e.condition AS condition,
       e.location_id AS location_id,      -- NOVO
       e.row_version AS row_version,      -- NOVO
       loc.name AS location_name
FROM exemplar e
JOIN variant v ON v.id = e.variant_id
JOIN car_model m ON m.id = v.model_id
JOIN manufacturer mf ON mf.id = m.manufacturer_id
LEFT JOIN location loc ON loc.id = e.location_id
WHERE e.status = 'OWNED' AND e.location_id IN (SELECT id FROM subtree)
ORDER BY mf.name COLLATE NOCASE, m.name COLLATE NOCASE, e.internal_code
```

`InventoryRow` ganha `locationId` e `rowVersion`; `LocationMappers.toDomain()` os mapeia. Escopo e ordem não mudam. Quando a localização aberta é arquivada, a consulta continua retornando seus OWNED (aviso de arquivada mantido — FR-859).

### Objetos transitórios de domínio

| Objeto | Campos | Persistido? |
|---|---|---|
| `ExemplarMoveRequest` | `exemplarId: String`, `expectedRowVersion: Long` | Não |
| `BatchMoveOutcome` (retorno de `moveMany`, ou `Int`) | quantidade movida (`moved: Int`) | Não |
| Estado de seleção/etapa (UI/ViewModel) | `selectionMode`, `selected: Map<String, SelectedItem(exemplarId, locationId, rowVersion)>`, `query`, `destinationChosen`, `destinationId: String?`, `note`, `executing`, `message` | Não (só `SavedStateHandle`) |

## Transação de movimentação em lote (contrato aprovado — D-041-11)

Contrato (ver `contracts/data-contract.md`): `ExemplarRepository.moveMany(requests: List<ExemplarMoveRequest>, toLocationId: String?, note: String?)`.

Pseudocódigo dentro de **uma** `transactionRunner.inTransaction`:

1. `if (requests.isEmpty()) throw DomainError.Validation("Nenhum exemplar selecionado.")`.
2. `if (requests.map { it.exemplarId }.toSet().size != requests.size) throw DomainError.Validation("...")` (IDs duplicados).
3. Destino: se `toLocationId != null`, `locationDao.findById(toLocationId)` deve existir e ter `archivedAt == null`; senão `DomainError.NotFound`/`Validation` («A localização de destino não existe/está arquivada.»).
4. `now = Instant.now(clock)`, `millis = now.toEpochMilli()`.
5. Para cada request (ordem estável):
   - `current = exemplarDao.findById(id)`; ausente → `NotFound`.
   - `current.status == OWNED`? não → `Validation`/`Blocked` («... não está disponível no acervo.»).
   - `current.rowVersion == expectedRowVersion`? não → `StaleWrite` (desfaz tudo).
   - `current.locationId != toLocationId`? não → `Validation` («... já está na localização de destino.»). Como `toLocationId == null` e a origem real é não nula no escopo, «Sem localização» é sempre diferente.
   - `updated = exemplarDao.setLocation(id, toLocationId, millis, expectedVersion = expectedRowVersion)`; `updated == 0` → `StaleWrite`.
   - `movementDao.insert(MovementEntity(UUID, exemplarId = id, at = millis, fromLocationId = current.locationId, toLocationId = toLocationId, note = note?.trim()?.ifBlank { null }))`.
   - `auditLogWriter.record("exemplar", id, "location_id", current.locationId, toLocationId, "app", now)`.
6. Retorna `requests.size`. Qualquer exceção lançada dentro do bloco desfaz **todas** as alterações (Room/`withTransaction`).

`ExemplarRepositoryImpl.move` (individual) permanece com a mesma assinatura e comportamento; internamente pode reutilizar um helper privado equivalente para um exemplar (sem alterar regras, mensagens, conflito nem auditoria). A validação `origem != destino` é específica do lote (D-041-06); o individual mantém a regra de «mesma localização só com observação».

### Validações de tela (antes de chamar o repositório)

- `selected` não vazio; `destinationChosen` verdadeiro (destino pode ser `null` = Sem localização).
- Nenhum selecionado com `locationId == destinationId` (quando `destinationId != null`): bloquear, informar quantidade/lista e permitir desmarcar os afetados (FR-825).
- Seleção reconciliada com a lista atual: exemplares que saíram do escopo/elegibilidade são sinalizados; não avançar enquanto houver inválidos (FR-821/837).
- Validações do repositório são repetidas na transação (fonte de verdade).

## Invariantes e regras de integridade

| ID | Invariante | Verificação |
|---|---|---|
| I-041-01 | Toda alteração de `exemplar.location_id` em lote tem um `movement` correspondente na mesma transação. | Teste de integração com falha injetada (rollback) e consulta; `foreign_key_check`. |
| I-041-02 | Nenhum `movement` é criado sem alteração de `location_id` (e vice-versa). | Idem; asserção no repositório/teste. |
| I-041-03 | `row_version` de cada exemplar movido é incrementada uma vez; a versão esperada confere. | Teste de concorrência (duas operações) → segunda falha sem gravar. |
| I-041-04 | A origem registrada (`from_location_id`) é exatamente a localização real anterior de cada exemplar. | Teste com origens distintas (localização + sublocalização). |
| I-041-05 | `movement.note` recebe a observação da operação (ou NULL); `exemplar.notes` não muda. | Teste com e sem observação; comparação antes/depois. |
| I-041-06 | `location`, `exemplar` (demais colunas), fotos, aquisições, avaliações, anúncios, negociações, comprovantes e financeiro não mudam. | Snapshot antes/depois em teste de integração. |
| I-041-07 | Destino `NULL` grava `location_id = NULL`, `to_location_id = NULL`; exemplar continua `OWNED`. | Teste de lote para Sem localização. |
| I-041-08 | Histórico anterior e `history_entry` anterior permanecem intactos. | Teste de movimentações sucessivas. |
| I-041-09 | Schema permanece v9; `DatabaseSchema.TABLES`/`EXPORT_TABLES` inalterados; `foreign_key_check` vazio. | `MigrationTest`/`DatabaseIntegrityTest` existentes + teste de integridade pós-lote. |

## Backup, restauração e migração

- **Backup/restauração**: sem alteração. `location` e `movement` já fazem parte das tabelas exportadas (`data/diecast.db`); backups futuros refletem os novos vínculos/históricos/observações; restauração preserva tudo. Validar com `BackupServiceTest`/`BackupIntegrityTest` e cenário T041-066/067.
- **Migração**: não se aplica (v9 mantida). Nenhuma tabela/coluna/índice novo; nenhuma migração destrutiva.

## Impacto em modelos/testes existentes

- `InventoryItem` (dois campos novos com default), `InventoryRow`/`observeContents` (duas colunas), `LocationMappers` (mapeamento). Consumidores atuais continuam compilando; testes existentes de lista/label validam o comportamento.
- `ExemplarRepository` ganha `moveMany` (aditivo). Implementações/fakes de teste devem implementar o novo método (ou usar default que lance/retorne falha, se adotado pela equipe; recomenda-se implementar em fakes usados).
- Nenhum impacto em `AppDatabase`, `DatabaseSchema`, backup, relatórios, anúncios, negociações, comprovantes ou financeiro.
