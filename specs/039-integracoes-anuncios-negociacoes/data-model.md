# Data Model: Integração de anúncios com negociações

## Banco de dados

Migração **6 → 7** aditiva (`AppDatabase.VERSION = 7`, `MIGRATION_6_7`). Nenhuma tabela, coluna ou linha existente é removida ou reescrita. O índice parcial `index_variant_fingerprint_active` e os índices parciais de raridade saem antes da validação do Room e voltam no `CALLBACK.onOpen`, como nas migrações anteriores. Exportar schema `core/data/schemas/br.com.diecastcollector.data.db.AppDatabase/7.json`.

### Colunas novas em `advertisement`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `closure_reason` | TEXT | sim | `SOLD`, `TRADED`, `GAVE_UP`, `OTHER`; `NULL` = legado/não informado/ação antiga |
| `closure_description` | TEXT | sim | obrigatória quando `OTHER` (até 200 caracteres); opcional nos demais; `NULL` quando ausente |
| `closed_at` | INTEGER | sim | epoch millis do encerramento; `NULL` para legado e ações antigas |
| `closed_negotiation_id` | TEXT FK → `negotiation.id` | sim | `ON DELETE SET NULL`; preenchido em `SOLD`/`TRADED`; índice `index_advertisement_closed_negotiation_id` |

Regra: a reativação limpa essas quatro colunas (o estado do anúncio volta a `AVAILABLE`); o histórico não é apagado.

### Nova tabela `advertisement_closure` (histórico append-only)

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID gerado no cliente (VI.11) |
| `ad_id` | TEXT FK → `advertisement.id` | não | `ON UPDATE NO ACTION ON DELETE CASCADE` |
| `reason` | TEXT | sim | `SOLD`, `TRADED`, `GAVE_UP`, `OTHER`; `NULL` só se a linha for criada para ação antiga/legado |
| `description` | TEXT | sim | descrição do motivo (até 200); `NULL` se não houver |
| `closed_at` | INTEGER | sim | epoch millis; `NULL` para ação antiga/legado |
| `negotiation_id` | TEXT FK → `negotiation.id` | sim | `ON UPDATE NO ACTION ON DELETE SET NULL` |

Índices: `index_advertisement_closure_ad_id`, `index_advertisement_closure_negotiation_id`.

Regras:
- Toda operação de encerramento por motivo (`SOLD`, `TRADED`, `GAVE_UP`, `OTHER`) insere uma linha; o encerramento automático de vários anúncios na mesma venda/troca insere uma linha por anúncio encerrado.
- Reativar não remove linhas; encerrar novamente acrescenta nova linha.
- **Ações antigas** (`Negociação concluída`, `Retirar`) não inserem linha nem preenchem colunas de encerramento (Q2): o cartão exibe «Motivo não informado». Anúncios legados anteriores à v7 também não têm linha.
- Nenhum registro é excluído por `Encerrar anúncio`; único CASCADE possível é `advertisement_closure` → `advertisement`, e não há exclusão de anúncio na aplicação.

### Migração `MIGRATION_6_7` (resumo)

```sql
DROP INDEX IF EXISTS `index_variant_fingerprint_active`;
DROP INDEX IF EXISTS `index_rarity_variant_type`;
DROP INDEX IF EXISTS `index_rarity_exemplar_type`;
ALTER TABLE `advertisement` ADD COLUMN `closure_reason` TEXT;
ALTER TABLE `advertisement` ADD COLUMN `closure_description` TEXT;
ALTER TABLE `advertisement` ADD COLUMN `closed_at` INTEGER;
ALTER TABLE `advertisement` ADD COLUMN `closed_negotiation_id` TEXT
    REFERENCES `negotiation`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS `index_advertisement_closed_negotiation_id`
    ON `advertisement` (`closed_negotiation_id`);
CREATE TABLE IF NOT EXISTS `advertisement_closure` (...);
CREATE INDEX IF NOT EXISTS `index_advertisement_closure_ad_id` ...;
CREATE INDEX IF NOT EXISTS `index_advertisement_closure_negotiation_id` ...;
```

O `CALLBACK.onOpen` volta a criar os índices parciais. `DatabaseModule.provideDatabase` inclui `AppDatabase.MIGRATION_6_7`.

### Backup, integridade e exportação

- `DatabaseSchema.TABLES`: incluir `advertisement_closure`.
- `DatabaseSchema.EXPORT_TABLES`: incluir automaticamente (derivado de `TABLES`).
- `DatabaseSchema.MERGE_ORDER`: `advertisement_closure` depois de `advertisement`, `negotiation` e `exemplar` (pais antes dos filhos).
- `DatabaseSchema.PRIMARY_KEYS`: `advertisement_closure` → `["id"]` (padrão).
- `BackupService.ReportEntity.canonical`: acrescentar `ReportEntity("advertisementClosures", "advertisement_closure", "Encerramentos de anúncio")`; conferir contagem em backups antigos sem a tabela (comportamento existente de tabela ausente).
- `FileBackupService`:
  - Validação do pacote: violação de FK restrita a `advertisement.closed_negotiation_id` ou `advertisement_closure.negotiation_id` para negociação inexistente vira **sanitização**: o valor é anulado na cópia de trabalho e registrado um `WARN` + aviso em `RestoreReport.warnings` (Q5).
  - Mesclagem: para essas colunas, se o pai `negotiation` não existir no backup, anular a coluna e inserir a linha (não adiar/diferir nem descartar), contabilizando aviso.
  - Modalidade substituir: usa o banco do pacote sanitizado; restauração antiga (≤ v6) é migrada pelo Room para v7 com campos nulos.
- `DatabaseIntegrityRepositoryImpl` usa `AppDatabase.VERSION` e `DatabaseSchema.TABLES`: passa a esperar v7 e a tabela nova; testes existentes atualizados.

## Modelos de domínio

### `AdClosureReason` (novo enum)

`SOLD`, `TRADED`, `GAVE_UP`, `OTHER`. Sem valor sentinela; ausência = `null`.

### `AdvertisementClosure` (novo, histórico)

`id: String`, `adId: String`, `reason: AdClosureReason?`, `description: String?`, `closedAt: Instant?`, `negotiationId: String?`.

### `Advertisement` (estendido)

Acrescentar, ao final, com padrão nulo (compatível com chamadas existentes):
`closureReason: AdClosureReason? = null`, `closureDescription: String? = null`, `closedAt: Instant? = null`, `closedNegotiationId: String? = null`.

Invariantes:
- `closureReason == OTHER` exige `closureDescription` não vazia e ≤ 200 caracteres.
- `closureDescription`, quando presente, ≤ 200 caracteres.
- `SOLD`/`TRADED` implicam `closedAt != null` e `closedNegotiationId != null` quando o encerramento vem do fluxo novo.
- `GAVE_UP`/`OTHER` implicam `closedAt != null` e `closedNegotiationId == null`.
- Legado/ações antigas: todos os quatro campos nulos.
- Enquanto o anúncio está ativo (`AVAILABLE`/`RESERVED`), os quatro campos são nulos (limpos na reativação).

### Erros de validação (novos em `AdValidationError` ou enum próprio de encerramento)

- `CLOSURE_DESCRIPTION_REQUIRED`, `CLOSURE_DESCRIPTION_TOO_LONG`, `CLOSURE_REASON_INVALID`, `CLOSURE_NOT_ACTIVE`, `CLOSURE_EXEMPLAR_NOT_OWNED`, `CLOSURE_BATCH_NO_OWNED_ITEM`.
- Bloqueios de reativação/compartilhamento: representados em regra tipada (`AdExemplarBlock`: `NOT_OWNED`, `MISSING`) e convertidos em `DomainError.Validation` com mensagem pt-BR no repositório.

## Contratos de dados (resumo; detalhe em `contracts/data-contract.md`)

- `AdvertisementDao`: consultas de itens com estado do exemplar (`internalCode`, `status`, `modelName`, `photo` etc.), anúncios ativos por exemplar, atualização de encerramento com `row_version`, inserção/listagem de `advertisement_closure`.
- `AdvertisementRepository`: `closeAd(adId, reason, description, expectedRowVersion)`, `closuresFor(adId)`, `validateShare(adId)`, `closureTargets(adId)`, mantendo `updateStatus` (com validação de reativação), `getAvailableExemplars`, `save`, `observeAll`, `buildContent`.
- `NegotiationRepositoryImpl.closeSale/closeTrade`: mesma assinatura pública; passa a encerrar anúncios ativos na transação existente (sem alterar `NegotiationRepository`).

## Transições de estado

### Anúncio

| De | Ação | Para | Campos de encerramento | Histórico |
|---|---|---|---|---|
| `AVAILABLE`/`RESERVED` | Encerrar → Vendido/Trocado (via negociação) | `CLOSED` | `SOLD`/`TRADED`, `closed_at`, `closed_negotiation_id` | nova linha |
| `AVAILABLE`/`RESERVED` | Venda/troca concluída pela ficha | `CLOSED` | idem | nova linha |
| `AVAILABLE`/`RESERVED` | Encerrar → Desisti de vender | `WITHDRAWN` | `GAVE_UP`, `closed_at`, sem vínculo | nova linha |
| `AVAILABLE`/`RESERVED` | Encerrar → Outro motivo | `WITHDRAWN` | `OTHER`, descrição, `closed_at`, sem vínculo | nova linha |
| `AVAILABLE`/`RESERVED` | Ação antiga Negociação concluída/Retirar | `CLOSED`/`WITHDRAWN` | todos nulos | nenhuma |
| `CLOSED`/`WITHDRAWN` | Reativar (todos exemplares `OWNED`/existentes) | `AVAILABLE` | limpos | preservado |
| `CLOSED`/`WITHDRAWN` | Reativar com exemplar fora do acervo/ausente | inalterado | inalterados | inalterado |
| qualquer | Excluir | não permitido | — | — |

### Exemplar

Inalterado em relação à SPEC 007: venda `OWNED → SOLD`; troca `OWNED → TRADED`; desistência/outro motivo/cancelamento mantêm `OWNED`; `SOLD`/`TRADED`/`ARCHIVED` não entram em nova negociação nem encerramento.

## Consultas e índices relevantes

1. **Anúncios ativos por exemplar**: `SELECT a.* FROM advertisement a JOIN advertisement_item i ON i.ad_id = a.id WHERE i.exemplar_id = :exemplarId AND a.status IN ('AVAILABLE','RESERVED') ORDER BY a.id`. Usa índice existente de `advertisement_item.exemplar_id` e `advertisement.status`.
2. **Itens e estado dos exemplares de um anúncio**: `SELECT i.*, e.status AS exemplar_status, e.internal_code ... FROM advertisement_item i LEFT JOIN exemplar e ON e.id = i.exemplar_id WHERE i.ad_id = :adId ORDER BY i.sort_order, i.id` (uma consulta; exemplar ausente vem com status nulo → bloqueio `MISSING`).
3. **Histórico**: `SELECT * FROM advertisement_closure WHERE ad_id = :adId ORDER BY closed_at IS NULL, closed_at DESC, rowid DESC` (ou ordenação estável equivalente definida em tarefas; sem inventar data).
4. **Compartilhamento/reativação**: uma consulta de itens+exemplares por anúncio; regra pura avalia todos os itens. Sem consulta por linha.

## Impacto em entidades existentes

- `Negotiation`, `NegotiationEvent`, `Exemplar`, `DuplicateOffer`: sem mudança de schema; apenas a conclusão passa a atualizar anúncios na mesma transação.
- `advertisement_item`: sem mudança; composição do lote permanece mesmo após encerramento.
- Nenhuma tabela de negociação/financeiro duplicada; nenhum registro financeiro novo além do já gerado pelo fluxo de venda existente.
