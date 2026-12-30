# Data Contract: Integração de anúncios com negociações

## Domínio (`:core:domain`)

### Novos tipos

```kotlin
public enum class AdClosureReason { SOLD, TRADED, GAVE_UP, OTHER }

public data class AdvertisementClosure(
    public val id: String,
    public val adId: String,
    public val reason: AdClosureReason?,
    public val description: String?,
    public val closedAt: Instant?,
    public val negotiationId: String?,
)
```

`Advertisement` ganha (padrão `null`): `closureReason`, `closureDescription`, `closedAt`, `closedNegotiationId`.

### Regras puras (`AdvertisementRules` / `AdClosureRules`)

- `MAX_CLOSURE_DESCRIPTION = 200`.
- `validateClosure(reason, description)`: `OTHER` exige descrição não vazia e ≤ 200; demais aceitam descrição nula/≤ 200 (apenas `GAVE_UP`/`OTHER` aceitos por `closeAd`); `SOLD`/`TRADED` são aceitos somente pelo fluxo de negociação.
- `canReactivate(exemplars)`: todos existentes e `OWNED`; devolve bloqueio tipado (`MISSING`, `NOT_OWNED`) com exemplar ofensor.
- `canShare(status, exemplars)`: `AVAILABLE`/`RESERVED` e todos existentes e `OWNED`; senão bloqueio `NOT_ACTIVE`/`MISSING`/`NOT_OWNED`.
- `closureTargets(items)`: itens `OWNED` elegíveis para negociar no lote; nenhum → erro `CLOSURE_BATCH_NO_OWNED_ITEM`.

### `AdvertisementRepository` (estendido)

```kotlin
public suspend fun closeAd(
    adId: String,
    reason: AdClosureReason,          // GAVE_UP ou OTHER; SOLD/TRADED -> Validation
    description: String? = null,
    expectedRowVersion: Long,
): DomainResult<Advertisement>

public suspend fun closuresFor(adId: String): List<AdvertisementClosure>

public suspend fun validateShare(adId: String): DomainResult<Unit>

public suspend fun closureTargets(adId: String): DomainResult<List<AdClosureTarget>>
```

- `AdClosureTarget`: `exemplarId`, `internalCode`, `modelName`, `status: ExemplarStatus?`, `selectable: Boolean` (`status == OWNED`).
- Mantém `updateStatus(id, status, expectedRowVersion)`:
  - alvo `AVAILABLE` a partir de `CLOSED`/`WITHDRAWN`: valida reativação (todos os exemplares existem e `OWNED`), limpa os quatro campos de encerramento atuais e atualiza na mesma transação; retorna `DomainError.Validation` em pt-BR quando bloqueado.
  - alvo `CLOSED`/`WITHDRAWN`: não existe novo caminho de interface (ações antigas removidas — Q1/Q2 revisadas); registros históricos permanecem com campos nulos, sem linha de histórico. `updateStatus` só é usado para reservar/marcar disponível e para reativação validada.
  - `AVAILABLE`/`RESERVED` ↔ `RESERVED`/`AVAILABLE` (reservar/marcar disponível): inalterado.
- `closeAd`:
  - valida `reason in {GAVE_UP, OTHER}`, descrição (FR-606), anúncio existe e está ativo (`AVAILABLE`/`RESERVED`) e `row_version` esperado (`StaleWrite` se mudou ou já encerrou);
  - transação: `status = WITHDRAWN`, `closure_reason = reason`, `closure_description` (para `OTHER`; `GAVE_UP` nulo), `closed_at = agora`, `closed_negotiation_id = null`, `updated_at`, `row_version + 1`; insere `advertisement_closure`; registra auditoria em `advertisement` (status anterior → `WITHDRAWN`, motivo);
  - não chama DAO de exemplar, oferta, negociação ou financeiro; não altera outros anúncios.
- `closuresFor`: retorna linhas de `advertisement_closure` mais recentes primeiro; sem inventar valores nulos.
- `validateShare`: uma query de anúncio + itens + estado dos exemplares; exige status ativo e todos `OWNED`/existentes; `DomainError.Validation` com código/mensagem para a UI.
- `closureTargets`: uma query de itens + estado do exemplar; usado no seletor de lote e na validação do alvo.

### `DuplicateUseCases` / `NegotiationRepository`

- `CloseSaleUseCase` e `CloseTradeUseCase` mantêm assinaturas e regras (valor obrigatório; recebido `OWNED` e diferente; observação opcional).
- `NegotiationRepository.closeSale`/`closeTrade` mantêm assinaturas; efeito colateral transacional novo descrito abaixo.

## Dados (`:core:data`)

### `AdvertisementDao` (novos métodos)

- `findActiveAdsForExemplar(exemplarId): List<AdvertisementEntity>` (join `advertisement_item`; status `AVAILABLE`/`RESERVED`).
- `updateClosure(id, status, reason, description, closedAt, negotiationId, now, expected): Int` (atualiza status, campos de encerramento, `updated_at`, `row_version + 1`; `WHERE id = :id AND row_version = :expected AND status IN ('AVAILABLE','RESERVED')`).
- `insertClosure(entity: AdvertisementClosureEntity)`.
- `observeClosures(adId)` / `closuresFor(adId)`.
- `itemsWithExemplar(adId): List<AdItemExemplarRow>` (itens + `exemplar.status`, `internal_code`, `model_name`, `exemplar` LEFT JOIN; exemplar ausente → status nulo).
- `findById`, `observeAll` etc. incluem as colunas novas no mapeamento (`toDomain`/`toEntity`).

### `NegotiationRepositoryImpl.closeSale` / `closeTrade` (dentro da transação existente)

Ordem:
1. `activeNegotiation(negotiationId)` e validações atuais (tipo, valor/troca, exemplar recebido).
2. Atualização da negociação (`CLOSED`, `closedAt`, valor/recebido) e inserção de `NegotiationEventEntity` (texto atual).
3. Atualização do exemplar (`SOLD`/`TRADED`) com `expectedVersion` e auditoria (como hoje).
4. **Novo**: `closeActiveAdsForExemplar(exemplarId = current.exemplarId, reason = SOLD|TRADED, negotiationId, at = closedAt)`:
   - consulta `findActiveAdsForExemplar`;
   - para cada anúncio: `updateClosure(... status=CLOSED, reason, description=null, closedAt=now, negotiationId, expected=rowVersion)`; se `rows == 0` lançar `DomainError.StaleWrite` (força rollback);
   - inserir `AdvertisementClosureEntity` (UUID, `adId`, `reason`, `null`, `now`, `negotiationId`);
   - registrar auditoria em `advertisement` (status antigo → `CLOSED`, motivo; sem tocar `exemplar` além do já registrado).
5. Conclusão da transação; qualquer exceção em qualquer passo → rollback integral (`Result.failure(mapError)`), sem anúncio ativo residual, sem negociação concluída parcial.

Observações:
- O hook atende tanto encerramento iniciado pelo anúncio quanto pelo fluxo de negociação da tela da miniatura, da ficha ou de Duplicados, pois todos passam por `closeSale`/`closeTrade`; a regra é centralizada no repositório, não na interface.
- `at` nos anúncios encerrados (P-010): na venda, `closed_at = closedAt` da negociação (data da venda informada, início do dia; ou agora se vazia); na troca, `at = now`. O anúncio fica coerente com a data da negociação concluída.
- Anúncios de lote são uma única linha em `advertisement`; `advertisement_item` não muda.
- `cancel` permanece inalterado: não altera exemplar, anúncios, financeiro nem emite eventos de conclusão.
- Idempotência: segunda chamada de conclusão cai em `activeNegotiation` (negociação já fechada → erro de validação, sem novos registros); segunda chamada de `closeAd`/`updateStatus` cai em `StaleWrite`/estado inválido (sem nova linha de histórico).

### `AdvertisementRepositoryImpl`

- Mapear colunas novas `Entity ↔ Domain` (`closureReason` via `AdClosureReason.valueOf` com fallback nulo para valor desconhecido, `closedAt` epoch millis ↔ `Instant`, `closedNegotiationId`).
- `closeAd`, `closuresFor`, `validateShare`, `closureTargets` usando `transactionRunner.inTransaction` quando houver escrita.
- `updateStatus` com validação de reativação e limpeza dos campos atuais; ações antigas removidas da interface; registros históricos sem dados inventados.
- `save`: preservar status atual; não alterar campos de encerramento (anúncio ativo); edição de anúncio `CLOSED`/`WITHDRAWN` mantém os dados de encerramento (comportamento de edição atual preservado, sem alterar acervo).
- `buildContent`: sem mudança de regra; só permite renderizar para compartilhar após `validateShare` no chamador.

### Backup/restauração (`FileBackupService`, `DatabaseSchema`, `BackupService`)

- Schema:
  - `DatabaseSchema.TABLES += "advertisement_closure"`.
  - `DatabaseSchema.MERGE_ORDER`: inserir `advertisement_closure` depois de `advertisement` e `negotiation` (ordem topológica existente).
  - `ReportEntity.canonical += ReportEntity("advertisementClosures", "advertisement_closure", "Encerramentos de anúncio")`.
- Validação do pacote: após `PRAGMA foreign_key_check`, se as violações forem exclusivamente vínculos `advertisement.closed_negotiation_id`/`advertisement_closure.negotiation_id` para `negotiation` ausente, anular esses vínculos na cópia temporária e registrar `BackupValidationItem("CLOSURE_LINKS", WARN, "...")`; o restante permanece `ERROR`. Sem outras violações, `FOREIGN_KEYS` continua `OK`.
- Restauração: avisos de vínculo anulado entram em `RestoreReport.warnings`; para o modo substituir, o banco do pacote sanitizado é usado; para mesclar, `mergeRow` anula apenas essas colunas quando o pai `negotiation` não está no backup e insere a linha, contabilizando aviso (não `SKIPPED`/`DEFERRED`).
- `advertisement`/`advertisement_closure` preservam motivo, descrição, data/hora e vínculo; backup antigo (≤ v6) restaura via `MIGRATION_6_7` com campos nulos (legado).
- Testes: preservação dos novos campos, sanitização com aviso, backup antigo, contagem/validação de tabela nova, integridade após restauração.

### Auditoria e logs

- `AuditLogWriter.record`: entidade `advertisement`, `field = "status"` (valor anterior → `CLOSED`/`WITHDRAWN`) e `field = "closure_reason"` (motivo) quando aplicável; fonte `"app"`; sem dados sensíveis.
- Falhas retornam `DomainError` tipado (`Validation`, `NotFound`, `StaleWrite`, `Storage`) com mensagem pt-BR; logs estruturados existentes preservados.

### Testes de contrato de dados (alvos)

- `NegotiationRepositoryTest`: venda/troca fecham anúncios ativos (individual, lote, dois anúncios; outro anúncio de outro exemplar intacto); campos/histórico corretos; rollback via falha injetada (ex.: trigger SQLite que aborta insert em `advertisement_closure`) mantendo negociação/exemplar/anúncios; cancelamento não altera anúncios; idempotência.
- `AdvertisementRepositoryImplTest`: `closeAd` para `GAVE_UP`/`OTHER`, validação de descrição, idempotência/`StaleWrite`, reativação bloqueada/permitida, compartilhamento bloqueado/permitido, lote sem item `OWNED`, histórico append-only, registros de ações antigas/legado sem dados, legado.
- `MigrationTest`: v6 → v7 (colunas, tabela, índices, FKs, dados antigos preservados, sem motivo inventado), cadeia completa de migrações.
- Backup: `BackupServiceTest`/novo teste de anúncios (campos preservados, vínculo inválido anulado com aviso, backup antigo), `DatabaseIntegrityTest`/`DiagnosticsListingTest` atualizados para v7.
