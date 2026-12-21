# Modelo de Dados e Apresentação — Spec 033: Diagnóstico e integridade

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

**Nenhuma tabela, coluna, migração ou esquema Room muda**: o banco permanece na versão 5. Os únicos dados novos são eventos de diagnóstico em JSONL (schema v1, mudança aditiva) e os dados em memória/WorkManager para a UI. Nenhum dado do acervo é escrito pelas verificações.

---

## 1. Eventos de diagnóstico (JSONL v1 — aditivo)

Arquivos privados `files/diagnostics/diagnostics-*.jsonl` (`DiagnosticsStore`: 4 arquivos, 512 KiB/arquivo, 2 MiB total, 14 dias). Campos e códigos atuais permanecem; apenas novos códigos/campos da allowlist são acrescentados.

### 1.1 Códigos de evento novos

| Código | Nível | Categoria | Origem | Quando |
|---|---|---|---|---|
| `INTEGRITY_CHECK_STARTED` | `INFO` | `DATA` | `CORE_DATA` | Início da verificação sob demanda |
| `INTEGRITY_CHECK_FINISHED` | `INFO` (Íntegro/Atenção) ou `WARN` (Falha) | `DATA` | `CORE_DATA` | Verificação executada; resultado consolidado |
| `INTEGRITY_CHECK_FAILED` | `ERROR` | `DATA` | `CORE_DATA` | Verificação não concluída (banco indisponível, erro inesperado) |

Eventos existentes reutilizados: `BACKUP_STARTED`, `OPERATION_FINISHED` (fim de backup/restauração), `BACKUP_FAILED`, `RESTORE_STARTED`, `RESTORE_FAILED`. O campo `OPERATION` distingue `backup`, `restore` e `restore_inspect`.

### 1.2 Campos novos da allowlist (`DiagnosticField`, `DiagnosticFieldKind`)

| Enum | `key` | Máx. | Tipo | Conteúdo |
|---|---|---|---|---|
| `RESULT_STATE` | `resultState` | 24 | `TEXT` | `intact`, `attention`, `failed`, `not_completed`, `validated`, `invalid`, `success`, `cancelled`, `failure` |
| `ISSUE_COUNT` | `issueCount` | 12 | `INTEGER` | Quantidade de inconsistências encontradas |
| `VIOLATION_COUNT` | `violationCount` | 12 | `INTEGER` | Violações de chave estrangeira |
| `SCHEMA_VERSION` | `schemaVersion` | 6 | `INTEGER` | Versão do esquema verificada/no pacote |
| `WARNING_COUNT` | `warningCount` | 12 | `INTEGER` | Avisos (ex.: fotos ausentes, ignorados no mesclar) |
| `MISSING_COUNT` | `missingCount` | 12 | `INTEGER` | Fotos ausentes |
| `ORPHAN_COUNT` | `orphanCount` | 12 | `INTEGER` | Fotos órfãs |
| `VALIDATION_CHECKS` | `validationChecks` | 200 | `TEXT` | Pares `chave:estado` separados por espaço: `format schema structure database fk counts photos` com `ok`, `warn` ou `fail` |
| `ENTITY_COUNTS_BEFORE` | `entityCountsBefore` | 512 | `TEXT` | Contagens antes: `models:250 exemplars:320 ...` (chaves do §2, camelCase) |
| `ENTITY_COUNTS_AFTER` | `entityCountsAfter` | 512 | `TEXT` | Contagens depois, no mesmo formato |
| `MODE` | `mode` | 12 | `TEXT` | `replace` ou `merge` |
| `PRESERVED` | `preserved` | 8 | `TEXT` | `true`, `false` ou `unknown` (dados anteriores preservados após falha/cancelamento) |

Além destes, os eventos usam campos já existentes: `OPERATION`, `STATUS`, `DURATION_MS`, `ERROR_CODE`, `REASON`, `ROW_COUNT`, `PHOTO_COUNT`, `APP_VERSION`, `FILE_BYTES`, `EVENT_COUNT`.

Regras de sanitização: valores gerados só pelo código, chaves fixas, inteiros ≥ 0, sem texto livre; `TEXT` respeita `[A-Za-z0-9 ...: ]` e `maxLength` do sanitizador vigente. Nenhum valor financeiro, observação, foto, caminho/URI ou conteúdo de registro entra em evento.

### 1.3 Exemplos de evento (ilustrativos)

```json
{"schemaVersion":1,"eventId":"...","timestamp":"2026-12-20T12:00:00Z","level":"INFO","category":"DATA","origin":"CORE_DATA","event":"INTEGRITY_CHECK_FINISHED","correlationId":"...","fields":{"operation":"integrity_check","status":"success","resultState":"attention","issueCount":"2","violationCount":"0","schemaVersion":"5","missingCount":"1","orphanCount":"1","durationMs":"153"}}
```

```json
{"schemaVersion":1,"eventId":"...","timestamp":"2026-12-20T12:05:00Z","level":"INFO","category":"BACKUP","origin":"BACKUP","event":"OPERATION_FINISHED","correlationId":"...","fields":{"operation":"restore","status":"success","mode":"merge","resultState":"success","schemaVersion":"5","entityCountsBefore":"models:250 exemplars:320 photos:410","entityCountsAfter":"models:255 exemplars:330 photos:415","photoCount":"5","warningCount":"2","durationMs":"2100"}}
```

### 1.4 Leitura dos últimos resultados

A tela deriva o último resultado varrendo os eventos válidos (mesma fonte da exportação), do mais recente para o mais antigo:

- **Integridade**: último evento com `operation=integrity_check` (`INTEGRITY_CHECK_FINISHED`/`INTEGRITY_CHECK_FAILED`); se existir apenas `INTEGRITY_CHECK_STARTED` mais recente que o último fim, o estado é **Não concluído** (interrompido). Sem eventos → estado vazio.
- **Último backup**: último evento com `operation=backup` e `status` de conclusão (`OPERATION_FINISHED` ou `BACKUP_FAILED`).
- **Última restauração**: último evento com `operation=restore` e `status` de conclusão; apenas `RESTORE_STARTED` → **interrompida / não concluída**; sem eventos → estado vazio.

---

## 2. Entidades de relatório (contagens por entidade)

Mapa canônico `ReportEntity` (domínio) — chave camelCase usada em `ENTITY_COUNTS_*`, tabela de origem e rótulo exibido:

| Chave | Tabela | Rótulo pt-BR |
|---|---|---|
| `manufacturers` | `manufacturer` | Fabricantes |
| `brands` | `brand` | Marcas |
| `models` | `car_model` | Modelos |
| `series` | `series` | Séries |
| `variants` | `variant` | Variantes |
| `exemplars` | `exemplar` | Exemplares |
| `colors` | `color` | Cores |
| `locations` | `location` | Localizações |
| `collections` | `collection` | Coleções |
| `wishlist` | `wishlist_item` | Lista de desejos |
| `acquisitions` | `acquisition` | Aquisições |
| `valuations` | `valuation` | Avaliações |
| `movements` | `movement` | Movimentações |
| `photos` | `photo` | Fotografias |
| `rarityTypes` | `rarity_type` | Tipos de raridade |
| `rarityClassifications` | `rarity_classification` | Classificações de raridade |
| `negotiations` | `negotiation` | Negociações |
| `duplicateOffers` | `duplicate_offer` | Ofertas duplicadas |

Tabelas internas/derivadas (`search_index`, `app_setting`, `history_entry`) e de apoio (`recognition_result`, tabelas de junção) continuam cobertas pela conferência de contagens do backup (todas as tabelas de `DatabaseSchema`), mas não aparecem no relatório de restauração. A lista definitiva de entidades exibidas pode omitir linhas zeradas nos dois lados.

---

## 3. Modelos de domínio novos

### 3.1 Integridade (`core/domain/model/DatabaseIntegrity.kt`)

```kotlin
public enum class IntegrityState { INTACT, ATTENTION, FAILED, NOT_COMPLETED }

public enum class IntegrityCheckKind { STRUCTURE, FOREIGN_KEYS, SCHEMA_VERSION, REQUIRED_STRUCTURES, PHOTOS }

public data class IntegrityIssue(
    val kind: IntegrityCheckKind,
    val technicalCode: String,   // ex.: "TABLE_MISSING", "FK_VIOLATION", "INTEGRITY_MESSAGE"
    val count: Int,
    val detail: String? = null,  // texto técnico do SQLite (sem dados pessoais), limitado
)

public data class IntegrityCheckItem(
    val kind: IntegrityCheckKind,
    val passed: Boolean,
    val issueCount: Int,
    val detail: String? = null,
)

public data class DatabaseIntegrity(
    val state: IntegrityState,
    val checkedAt: Instant,
    val durationMs: Long,
    val schemaVersion: Int?,          // null se não legível
    val expectedSchemaVersion: Int,
    val items: List<IntegrityCheckItem>,
    val issues: List<IntegrityIssue>,
    val missingPhotos: Int = 0,
    val orphanPhotos: Int = 0,
    val completed: Boolean = true,
    val failureReason: String? = null, // código técnico; nunca conteúdo do acervo
) {
    val issueCount: Int get() = issues.sumOf { it.count }
}
```

**Classificação pura** (`IntegrityRules.classify`), conforme Q3/FR-007:

1. `completed == false` → `NOT_COMPLETED`;
2. alguma verificação obrigatória falha — `integrity_check` diferente de `ok`, `foreign_key_check` com violações, estruturas obrigatórias ausentes ou versão do esquema diferente da esperada → `FAILED`;
3. todas obrigatórias aprovadas e `missingPhotos + orphanPhotos > 0` → `ATTENTION`;
4. caso contrário → `INTACT`.

Regras de detalhe: `detail` de `integrity_check` é o texto do SQLite/SQLite do pacote (limites: 10 linhas / 500 caracteres); `foreign_key_check` informa apenas tabela filha e tabela pai (sem `rowid` nem valores); `REQUIRED_STRUCTURES` informa nomes de tabelas ausentes (nomes técnicos, não dados do acervo). A verificação não altera nada.

### 3.2 Validação de backup (`core/domain/backup/BackupService.kt`)

```kotlin
public enum class BackupCheckStatus { OK, WARN, FAIL }

public enum class BackupCheck { FORMAT, SCHEMA, STRUCTURE, DATABASE, FOREIGN_KEYS, COUNTS, PHOTOS }

public data class BackupValidationItem(
    val check: BackupCheck,
    val status: BackupCheckStatus,
    val count: Int? = null,     // violações/ausentes/ignorados, quando aplicável
    val detail: String? = null, // mensagem técnica sem dados pessoais
)

public data class BackupValidation(
    val items: List<BackupValidationItem>,
    val warnings: Int = 0,
) {
    public val validated: Boolean get() = items.none { it.status == BackupCheckStatus.FAIL }
}
```

- `BACKUP_FORMAT_VERSION = 1` permanece.
- `BackupSummary` ganha `validation: BackupValidation? = null` (compatível com construtores existentes por valor padrão).
- `ValidatedBackup` ganha `validation: BackupValidation? = null`.
- Falhas obrigatórias continuam lançando `BackupException` com os mesmos `BackupFailure`; o item correspondente recebe `FAIL`; ausência de fotos na origem vira `PHOTOS = WARN` (não falha).

### 3.3 Relatório de restauração (`core/domain/backup/BackupService.kt`)

```kotlin
public data class RestoreReport(
    val restoredAt: Instant,
    val mode: RestoreMode,
    val backupFormatVersion: Int,
    val backupSchemaVersion: Int,
    val backupCreatedAt: Instant?,
    val beforeCounts: Map<ReportEntity, Int>,
    val afterCounts: Map<ReportEntity, Int>,
    val restoredPhotos: Int,
    val warnings: List<String>,      // códigos/tipos técnicos; UI traduz, sem dados pessoais
    val warningCount: Int,
    val summary: BackupSummary,
)
```

`BackupService.restore(packageFile, mode)` passa a devolver `RestoreReport`. Em sucesso: `summary` igual ao atual (com `validation`), `restoredAt = clock.instant()`, contagens por `ReportEntity`. Em falha: continua lançando `BackupException`; o chamador registra o evento de falha com `preserved` (true quando o rollback foi executado, false se o rollback também falhou, unknown quando o processo caiu no meio).

### 3.4 Resumo do diagnóstico (ampliado)

`DiagnosticsSummary` (em `core/data/.../diagnostics/DiagnosticsModels.kt`) ganha `newestTimestamp: Instant? = null`, `errorCount: Int = 0` (`ERROR`+`FATAL`), `warningCount: Int = 0` (`WARN`) — com padrões para não quebrar usos atuais. `eventCount`, `oldestTimestamp`, `totalBytes` permanecem.

---

## 4. Estado de apresentação (não persistido)

### 4.1 Tela Diagnóstico e suporte (`DiagnosticsViewModel.State`)

| Campo | Tipo | Regra |
|---|---|---|
| `summary` | `DiagnosticsSummary` | Derivado de todos os eventos válidos |
| `integrity` | `IntegritySectionState` | Último resultado + `running` + resultado da execução atual (ou evento anterior) |
| `events` | `EventListState` | Itens da página atual, total encontrado, `hasMore`, filtros aplicados, carregando |
| `filters` | `DiagnosticsFilter` | `level: LevelFilter` (`ALL`, `INFO`, `WARN`, `ERROR`), `period: PeriodFilter` (`ALL`, `TODAY`, `LAST_7_DAYS`, `LAST_30_DAYS`, `CUSTOM(from,to)`), `category: DiagnosticCategory?` |
| `selectedEvent` | `DiagnosticEventDetail?` | Aberto em folha de detalhes; `null` fecha |
| `integrityDetail` | `IntegrityDetailState?` | Folha de detalhes de inconsistências |
| `lastBackup` | `LastBackupState` | Derivado do último evento de backup (validação, data, estado) |
| `lastRestore` | `LastRestoreState` | Derivado do último evento de restauração (modo, versão, antes/depois, fotos, avisos, resultado, `interrupted`) |
| `exporting` / `exportResult` | iguais aos atuais | Reutilizam `DiagnosticsExportUiResult` |
| `expandedSections` | `Set<Section>` | Estado visual (resumo, integridade, eventos, backup, restauração, exportação) |

### 4.2 Itens de exibição

- **`DiagnosticEventSummary`**: `eventId`, `timestamp`, `level`, `category`, `origin`, `eventCode`, `shortDescription` (rótulo do evento, derivado do código; sem conteúdo do acervo).
- **`DiagnosticEventDetail`**: `eventId`, `timestamp`, `level`, `category`, `origin`, `eventCode`, `message`, `exceptionType`, `fields: List<Pair<String, String>>` (chave da allowlist + valor já sanitizado). `stack` não é exibido na tela (continua apenas na exportação).
- **`LastBackupState`**: `createdAt`, `resultState` (`validated`/`invalid`/`failure`), `validationChecks`, `warnings`, `missingImages`, `errorCode?`.
- **`LastRestoreState`**: `restoredAt`, `mode`, `resultState` (`success`/`cancelled`/`failure`/`interrupted`), `schemaVersion`, `beforeCounts`, `afterCounts`, `photos`, `warnings`, `preserved`, `errorCode?`.
- **`IntegritySectionState`**: `running`, `last: IntegrityLastRun?` (`checkedAt`, `durationMs`, `state`, `issueCount`, `items`, `issues`, `missingPhotos`, `orphanPhotos`), `message` (erro de execução em pt-BR).
- **`DiagnosticsFilter`**: persistido apenas em `rememberSaveable` na tela (sem banco). O período personalizado guarda datas locais (início/fim inclusivos, como nos relatórios existentes).

### 4.3 Backup e restauração (`BackupViewModel.State`)

Acrescentar aos campos atuais (todos preservados):

| Campo | Tipo | Regra |
|---|---|---|
| `created.validation` | `BackupValidation?` | Já em `BackupSummary`; a tela mostra tabela de verificações e resultado final |
| `restoredReport` / `mergedReport` | `RestoreReport?` | Substituem/complementam `restored`/`merged`; a tela mostra contagens e comparação antes/depois conforme o modo |
| `failureDetail` / `failurePreserved` | `String?` / `Boolean?` | Mensagem clara de cancelada/interrompida e se os dados anteriores foram preservados |

As strings de avisos da restauração são códigos técnicos (`MISSING_PHOTOS`, `DUPLICATE_SKIPPED`, `PHOTOS_SKIPPED`, `ROLLBACK_DONE` etc.) traduzidos em `strings.xml`.

---

## 5. Invariantes

1. Nenhuma linha do banco da coleção é criada, alterada, excluída ou migrada por diagnóstico, verificação de integridade, criação de backup (além do snapshot/leitura) ou inspeção.
2. `search_index` é derivado e continua fora da exportação aberta e do relatório de restauração.
3. Backups v1 continuam legíveis; a leitura aceita esquema ≤ versão do app.
4. Nenhum evento novo carrega nome de modelo/exemplar, preço, observação, foto, caminho/URI ou conteúdo de registro.
5. A exportação continua sendo a mesma fonte e o mesmo formato JSONL (cabeçalho + eventos), agora com os eventos novos incluídos.
6. Os campos/valores novos cabem nas regras atuais do `DiagnosticSanitizer` (allowlist + padrão de texto/limite).
7. A retenção de 14 dias/2 MiB por projeto continua valendo; resultados antigos podem desaparecer e a tela mostra estado vazio amigável.
