# Data Model: Diagnóstico local

**Feature**: `015-diagnostico-local` | **Date**: 2026-12-05

> **Aprovação T002 (2026-12-05)**: o solicitante aprovou a política de campos deste
> documento, a estratégia de crash de `contracts/crash-handler.md` e confirmou que o AF-14
> (resultado da exclusão total) permanece na Etapa 3. O MVP autorizado é US1 + US2.

O diagnóstico **não** usa o banco Room. As entidades abaixo descrevem o modelo em memória e o
formato persistido em JSON Lines. Nenhuma tabela, coluna, índice ou migração é criada.

---

## 1. Diagrama do mecanismo

```text
Operação (ViewModel/UseCase)
  │  DiagnosticsCorrelation.start()  -> CorrelationId
  │  logger.info(category, event, corr, fields)
  ▼
DiagnosticsLogger ──(allowlist + sanitização)──► Channel(256) ──► writer único (Dispatchers.IO)
                                                                       │
                                                                       ▼
                                                          filesDir/diagnostics/*.jsonl
                                                                       │
Ajustes ── summary() ──────────────────────────────────────────────────┤
Ajustes ── exportTo(OutputStream SAF) ── leitura + re-sanitização ─────┘

Thread.uncaughtExceptionHandler (DiecastApp)
  │  CrashReportWriter.appendSync(entry FATAL)
  └─► delegado anterior (comportamento padrão do Android)
```

---

## 2. Entidades

### 2.1 `DiagnosticEntry` (evento)

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `schemaVersion` | `Int` | sim | sempre `1` nesta versão; leitura descarta versão desconhecida |
| `eventId` | `String` (UUID) | sim | único por evento; nunca reutilizado |
| `timestamp` | `String` (ISO-8601 UTC, ms) | sim | `Instant.now()` no momento da criação; nunca hora local |
| `level` | `DiagnosticLevel` | sim | DEBUG, INFO, WARN, ERROR, FATAL |
| `category` | `DiagnosticCategory` | sim | APP, DATA, IMPORT, BACKUP, RECOGNITION, UI, SECURITY, DIAGNOSTICS |
| `origin` | `String` | sim | módulo/componente de origem; valor de allowlist (`APP`, `CORE_DATA`, `SETTINGS`, …) |
| `event` | `DiagnosticEvent` | sim | código estável do catálogo (§3) |
| `correlationId` | `String` (UUID) | sim | id da operação; próprio da ocorrência quando não há operação |
| `occurrenceId` | `String` (UUID) | não | presente em falha/ocorrência; agrupa eventos da mesma falha |
| `fields` | `Map<DiagnosticField, String>` | não | allowlist tipada (§4); sem texto livre |
| `exceptionType` | `String` | não | nome qualificado da classe, sanitizado e truncado em 128; **somente quando há `cause`** |
| `message` | `String` | não | mensagem técnica sanitizada de `cause`, ≤ 200 caracteres; nunca interpolada com dado do acervo; **omitida em evento sem exceção** (C12) |
| `stack` | `String` | não | stack trace sanitizado de `cause`, ≤ 32 quadros/16 KB; **omitido em evento sem exceção** |

### 2.2 `CorrelationId`

Valor imutável (UUID v4 em `String`). Criado no início de uma operação e encerrado no sucesso,
falha ou cancelamento. Não é persistido entre sessões e não é reutilizado. Não contém dado
pessoal, nome de modelo, coleção ou identificador de usuário.

### 2.3 `OccurrenceId`

UUID v4 por falha tratada ou fatal. Distinto do `correlationId`; permite agrupar “esta falha”
dentro de “esta operação”. Uma operação pode ter mais de uma ocorrência.

### 2.4 `DiagnosticsSummary`

| Campo | Tipo | Regra |
|---|---|---|
| `eventCount` | `Int` | linhas válidas nos arquivos retidos |
| `oldestTimestamp` | `Instant?` | timestamp do evento mais antigo, ou nulo sem eventos |
| `totalBytes` | `Long` | soma dos arquivos atuais |

Usado apenas pela UI de Ajustes; não contém evento nem conteúdo.

### 2.5 `ExportMetadata`

Primeira linha do arquivo exportado:

| Campo | Tipo | Regra |
|---|---|---|
| `schemaVersion` | `Int` | `1` |
| `type` | `String` | `"export"` |
| `exportedAt` | `String` | ISO-8601 UTC no momento da exportação |
| `appVersion` | `String` | `versionName` do app |
| `apiLevel` | `Int` | `Build.VERSION.SDK_INT` |
| `device` | `String` | `Build.MANUFACTURER + " " + Build.MODEL`, ≤ 64, sanitizado |
| `from` | `String?` | timestamp do evento mais antigo exportado |
| `to` | `String?` | timestamp do evento mais recente exportado |

---

## 3. Catálogo de eventos (`DiagnosticEvent`)

Catálogo **fechado**. Código novo exige emenda a esta spec e atualização do contrato. O nome do
enum é o código persistido (`event`).

| Código | Nível típico | Categoria | Quando |
|---|---|---|---|
| `APP_START` | INFO | APP | Início de sessão |
| `APP_STOP` | INFO | APP | App vai para segundo plano de forma ordenada |
| `APP_UNCLEAN_EXIT` | WARN | APP | Sessão anterior sem `APP_STOP` |
| `APP_EXIT_REASON` | WARN | APP | Motivo de saída reportado por `ApplicationExitInfo` (API 30+) |
| `APP_CRASH` | FATAL | APP | Exceção não tratada capturada pelo handler |
| `OPERATION_STARTED` | INFO | APP | Início de operação correlacionada |
| `OPERATION_FINISHED` | INFO | APP | Fim com sucesso/cancelamento |
| `OPERATION_FAILED` | ERROR | APP | Falha tratada da operação |
| `IMPORT_STARTED` | INFO | IMPORT | Início da importação |
| `IMPORT_FAILED` | ERROR | IMPORT | Recusa/erro de importação |
| `IMPORT_FINISHED` | INFO | IMPORT | Importação concluída |
| `BACKUP_STARTED` | INFO | BACKUP | Início de backup/exportação de dados |
| `BACKUP_FAILED` | ERROR | BACKUP | Falha de backup |
| `RESTORE_STARTED` | INFO | BACKUP | Início de restauração |
| `RESTORE_FAILED` | ERROR | BACKUP | Falha de restauração |
| `DATA_DELETE_STARTED` | INFO | DATA | Início da exclusão total |
| `DATA_DELETE_FAILED` | ERROR | DATA | Falha da exclusão (sem mudar o comportamento) |
| `RECOGNITION_FAILED` | WARN | RECOGNITION | Falha de leitura de código/foto |
| `DIAGNOSTICS_FIELD_REJECTED` | WARN | DIAGNOSTICS | Campo fora da allowlist descartado (sem valor) |
| `DIAGNOSTICS_DROPPED` | WARN | DIAGNOSTICS | Eventos descartados por fila cheia (contagem) |
| `DIAGNOSTICS_WRITE_FAILED` | WARN | DIAGNOSTICS | Falha de escrita contida |
| `EXPORT_STARTED` | INFO | DIAGNOSTICS | Início da exportação |
| `EXPORT_SUCCEEDED` | INFO | DIAGNOSTICS | Exportação concluída (eventos/bytes) |
| `EXPORT_FAILED` | ERROR | DIAGNOSTICS | Exportação falhou (motivo, sem URI) |

> `APP_START`/`APP_STOP` são os únicos eventos de sessão; `APP_UNCLEAN_EXIT` é derivado na
> abertura seguinte, não gravado na sessão anterior.

---

## 4. Política de campos (`DiagnosticField`)

### 4.1 Classificação

| Classe | Regra |
|---|---|
| **Permitido** | Entra no arquivo após validação de tipo/tamanho |
| **Permitido com mascaramento** | Entra truncado ou com parte substituída (ex.: `device` com limite de 64; `message` sanitizada) |
| **Proibido** | Nem a API nem a exportação aceitam; não existe constante para ele |
| **Dependente de justificativa** | Só entra por emenda aprovada e revisão de privacidade |

### 4.2 Inventário

| Campo (`DiagnosticField`) | Classe | Tipo/limite | Observação |
|---|---|---|---|
| `operation` | Permitido | enum/texto curto ≤ 40 | nome estável da operação |
| `screen` | Permitido | id de rota ≤ 40 | ex.: `settings.diagnostics` |
| `module` | Permitido | enum ≤ 20 | `APP`, `CORE_DATA`, … |
| `status` | Permitido | enum ≤ 20 | `success`, `failure`, `cancelled` |
| `reason` | Permitido | enum ≤ 40 | motivo técnico fechado |
| `errorCode` | Permitido | `E0xx`/código estável ≤ 16 | sem mensagem de usuário |
| `rowCount` | Permitido | inteiro ≥ 0 | contagem, nunca conteúdo |
| `lineCount` | Permitido | inteiro ≥ 0 | contagem |
| `itemCount` | Permitido | inteiro ≥ 0 | contagem |
| `photoCount` | Permitido | inteiro ≥ 0 | contagem |
| `fileBytes` | Permitido | inteiro ≥ 0 | tamanho, sem nome/caminho |
| `durationMs` | Permitido | inteiro ≥ 0 | tempo da operação |
| `eventCount` | Permitido | inteiro ≥ 0 | eventos exportados |
| `exportBytes` | Permitido | inteiro ≥ 0 | bytes exportados |
| `droppedCount` | Permitido | inteiro ≥ 0 | fila cheia |
| `attempt` | Permitido | inteiro ≥ 1 | tentativa de restauração/importação |
| `thread` | Permitido | nome ≤ 64 | thread de origem do crash |
| `apiLevel` | Permitido | inteiro 26–99 | ambiente técnico |
| `appVersion` | Permitido | semver ≤ 32 | versão do app |
| `buildType` | Permitido | `debug`/`release` | ambiente técnico |
| `device` | Permitido com mascaramento | ≤ 64, `[A-Za-z0-9 .,_+()-]` | modelo técnico, sem serial/IMEI |
| `exitReason` | Permitido | inteiro 0–20 | `ApplicationExitInfo` |
| `exceptionType` | Permitido com mascaramento | ≤ 128 | nome de classe, sem mensagem |
| `message` | Permitido com mascaramento | ≤ 200 | sanitizada por padrão de valor/segredo |
| `stack` | Permitido com mascaramento | ≤ 32 quadros/16 KB | sanitizado; somente `Throwable` |
| `price`, `priceCents`, `valor` | **Proibido** | — | preço/valor financeiro |
| `notes`, `note`, `observacao`, `observações` | **Proibido** | — | nota/observação pessoal |
| `modelName`, `serie`, `collection`, `marca` | **Proibido** | — | dado do acervo |
| `photo`, `imagePath`, `imageUri` | **Proibido** | — | foto/conteúdo |
| `password`, `pin`, `token`, `secret`, `apiKey`, `credential`, `authorization` | **Proibido** | — | credencial/segredo |
| `filePath`, `uri`, `documentUri` | **Proibido** | — | caminho/URI escolhido pelo usuário |
| `email`, `userName`, `accountId`, `deviceId`, `imei`, `serial` | **Proibido** | — | informação pessoal/identificador |
| `rawContent`, `cellText`, `csvLine` | **Proibido** | — | conteúdo de arquivo |

### 4.3 Validação

- `DiagnosticField` é `enum` com `key`, `maxLength` e `validator`. Valor que não passa no
  validador é descartado (não truncado silenciosamente, exceto `device`/`message`/`stack`, que têm
  mascaramento explícito).
- Chave desconhecida (ex.: arquivo adulterado ou versão futura) é descartada na leitura.
- Campo proibido não existe no enum; um chamador não consegue nem compilar.
- `message`/`stack` são preenchidos **apenas** a partir de `cause`; evento sem exceção não tem
  esses campos. Ambos passam pelo sanitizador e são truncados; se ainda contiverem padrão de
  segredo após a sanitização, o campo é omitido e `DIAGNOSTICS_FIELD_REJECTED` registra o nome
  (C12).

---

## 5. Schema JSONL (v1)

Uma linha por evento, sem quebra interna (o stack é escapado como `\n`), terminada em `\n`.

```json
{"schemaVersion":1,"eventId":"8b0f...","timestamp":"2026-12-05T17:04:11.482Z","level":"ERROR","category":"IMPORT","origin":"APP","event":"IMPORT_FAILED","correlationId":"2f7c...","occurrenceId":"9a31...","fields":{"operation":"import","errorCode":"E012","lineCount":"0","fileBytes":"9437184"},"exceptionType":"br.com.diecastcollector.data.importexport.CsvFormatException","message":"Limite do pacote excedido","stack":"..."}
```

Regras de codificação:
- UTF-8, sem BOM.
- `fields` sempre objeto; chaves são `DiagnosticField.key`; valores sempre string.
- `stack` ausente quando não há `Throwable`; presente e sanitizado em FATAL.
- `occurrenceId` ausente em eventos que não são de falha.
- Linha inválida/truncada é ignorada na leitura; o writer sempre termina a linha com `\n`.
- Versão desconhecida (`schemaVersion > 1`) é ignorada na exportação; a UI informa quantos
  eventos foram ignorados (campo permitido `skippedCount`, se necessário — sem conteúdo).

### 5.1 Exemplo de arquivo exportado

```text
{"schemaVersion":1,"type":"export","exportedAt":"2026-12-05T17:10:00.001Z","appVersion":"0.1.0","apiLevel":36,"device":"Google sdk_gphone64_x86_64","from":"2026-12-05T16:58:02.110Z","to":"2026-12-05T17:09:59.900Z"}
{"schemaVersion":1,"eventId":"…","timestamp":"…","level":"INFO","category":"APP","origin":"APP","event":"APP_START","correlationId":"…","fields":{"appVersion":"0.1.0","apiLevel":"36"}}
{"schemaVersion":1,"eventId":"…","timestamp":"…","level":"FATAL","category":"APP","origin":"APP","event":"APP_CRASH","correlationId":"…","occurrenceId":"…","fields":{"thread":"main"},"exceptionType":"java.lang.IllegalStateException","message":"Falha ao abrir a tela","stack":"…"}
```

---

## 6. Ciclo de vida e estados

### 6.1 Correlação

```text
[start] -> ativa (correlationId, ThreadLocal + CoroutineContext + referência ativa)
   │ evento: OPERATION_STARTED
   ├─ falha tratada: occurrenceId novo -> OPERATION_FAILED
   ├─ sucesso: OPERATION_FINISHED
   └─ cancelamento: OPERATION_FINISHED (status=cancelled)
[close] -> encerrada (ids limpos; nunca reutilizados)
```

### 6.2 Sessão

```text
APP_START (sessão N)
   ├─ APP_STOP  -> encerrada ordenadamente
   └─ sem STOP  -> na abertura N+1: APP_UNCLEAN_EXIT
                    └─ API 30+: APP_EXIT_REASON (se disponível)
```

### 6.3 Arquivo de diagnóstico

```text
ativo (< 512 KB) --append--> ativo
ativo --(novo evento excederia 512 KB)--> rotaciona: fecha ativo, abre novo, remove > 3 antigos
abertura/rotação --> remove arquivos com lastModified > 14 dias
total > 2 MB após rotação --> remove o mais antigo
```

---

## 7. Invariantes

1. `eventId` é único e não muda depois de gravado.
2. `correlationId` nunca é vazio, nunca é dado pessoal e não é reutilizado.
3. `occurrenceId`, quando presente, pertence a exatamente uma falha.
4. `level`/`category`/`event` pertencem aos enums fechados.
5. Nenhum valor fora da allowlist é persistido.
6. Nenhum preço, nota, credencial, conteúdo de arquivo ou dado do acervo é persistido.
7. O total do diretório é ≤ 2 MB e nenhum arquivo tem mais de 14 dias.
8. Toda linha persistida termina com `\n`; linha truncada é ignorada, nunca “consertada”.
9. Falha do diagnóstico não altera o resultado de nenhuma operação de negócio.
10. O banco Room não é lido nem escrito pelo diagnóstico.
