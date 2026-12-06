# Contrato: Log estruturado (`DiagnosticsLogger`)

**Feature**: `015-diagnostico-local` | **Versão do schema**: 1

## API pública

```kotlin
// :core:data — br.com.diecastcollector.data.diagnostics

enum class DiagnosticLevel { DEBUG, INFO, WARN, ERROR, FATAL }

enum class DiagnosticCategory { APP, DATA, IMPORT, BACKUP, RECOGNITION, UI, SECURITY, DIAGNOSTICS }

enum class DiagnosticEvent(val code: String) { /* catálogo em data-model.md §3 */ }

enum class DiagnosticField(val key: String, val maxLength: Int) { /* allowlist em data-model.md §4 */ }

@JvmInline value class CorrelationId(val value: String)

interface DiagnosticsLogger {
    fun log(
        level: DiagnosticLevel,
        category: DiagnosticCategory,
        event: DiagnosticEvent,
        correlationId: CorrelationId,
        occurrenceId: String? = null,
        fields: Map<DiagnosticField, String> = emptyMap(),
        cause: Throwable? = null,
    )

    // Atalhos que apenas delegam, sem mensagem livre:
    fun debug(event: DiagnosticEvent, correlationId: CorrelationId, fields: Map<DiagnosticField, String> = emptyMap())
    fun info(event: DiagnosticEvent, correlationId: CorrelationId, fields: Map<DiagnosticField, String> = emptyMap())
    fun warn(event: DiagnosticEvent, correlationId: CorrelationId, occurrenceId: String? = null, fields: Map<DiagnosticField, String> = emptyMap(), cause: Throwable? = null)
    fun error(event: DiagnosticEvent, correlationId: CorrelationId, occurrenceId: String? = null, fields: Map<DiagnosticField, String> = emptyMap(), cause: Throwable? = null)
    fun fatal(event: DiagnosticEvent, correlationId: CorrelationId, occurrenceId: String? = null, fields: Map<DiagnosticField, String> = emptyMap(), cause: Throwable? = null)
}
```

**Não faz parte da API pública**: `fun log(message: String)`, `Map<String, Any>`, `toString()` de
entidade, `Bundle`, `Intent`, `Cursor`, `Throwable.message` usado sem sanitização. Não existe
sobrecarga que aceite texto livre. Isso é intencional (RF-3044).

`message` e `stack` existem **somente** quando `cause != null`; são derivados de `cause` e
sanitizados. Evento sem exceção não tem esses campos (C12).

## Garantias

| Garantia | Contrato |
|---|---|
| Não bloqueia | `log` não faz I/O na thread chamadora; usa `trySend` em canal limitado (256) |
| Não lança | Qualquer falha interna é contida; no máximo fallback fixo via `android.util.Log`, nunca recursivo |
| Formato | Uma linha JSON UTF-8 por evento, terminada em `\n`, `schemaVersion` 1 |
| Identidade | `eventId` UUID único; `timestamp` UTC ISO-8601 com ms; `correlationId` sempre presente |
| Nível | Exatamente um de DEBUG/INFO/WARN/ERROR/FATAL |
| Catálogo | `category`, `origin` e `event` são valores fechados; `event` é o código persistido |
| Campos | Somente `DiagnosticField`; valor validado e limitado; campo inválido é descartado |
| Sensível | Preço, nota, credencial, conteúdo de arquivo e dado do acervo não têm campo e não são aceitos |
| Ordem | Um único consumidor grava, preservando a ordem de chegada; ordem entre threads não é garantida |
| Descarte | Fila cheia descarta o evento e incrementa contador; o próximo evento persistido carrega `droppedCount` |

## Semântica dos níveis

| Nível | Uso | Exemplo |
|---|---|---|
| DEBUG | Detalhe de desenvolvimento; pode ser desligado por build | `OPERATION_STARTED` em build debug |
| INFO | Marco normal de operação | `APP_START`, `IMPORT_FINISHED` |
| WARN | Situação recuperável ou suspeita | `APP_UNCLEAN_EXIT`, `RECOGNITION_FAILED` |
| ERROR | Operação falhou, app continua | `IMPORT_FAILED`, `BACKUP_FAILED` |
| FATAL | Exceção não tratada; processo encerra | `APP_CRASH` |

## Categorias

`APP` (ciclo de vida/operação), `DATA` (exclusão/contagens), `IMPORT`, `BACKUP` (backup/restauração),
`RECOGNITION` (foto/código), `UI` (navegação/estado), `SECURITY` (violação de política),
`DIAGNOSTICS` (o próprio mecanismo).

## Sanitização (aplicada antes de enfileirar)

1. `cause` só contribui com `exceptionType`, `message` e `stack` (os dois últimos apenas quando
   há `cause`); nada de `toString()` do objeto.
2. `message`: remover `R$ …`, `preco=…`, `valor=…`, `nota=…`, `senha=…`, `password=…`, `token=…`,
   `secret=…`, `pin=…`, `authorization=…`, `bearer …`, `chave=…`; truncar em 200.
3. `stack`: manter no máximo 32 quadros/16 KB; aplicar a mesma remoção; nunca incluir argumentos
   capturados em mensagem de exceção.
4. `device`: permitir `[A-Za-z0-9 .,_+()-]`, truncar em 64; nunca serial/IMEI/`androidId`.
5. Se um campo ainda contiver padrão proibido depois da sanitização, omiti-lo e registrar
   `DIAGNOSTICS_FIELD_REJECTED` apenas com o **nome** do campo.

## Códigos de falha do próprio logger

| Situação | Efeito | Registro |
|---|---|---|
| Fila cheia | Evento descartado; app segue | `DIAGNOSTICS_DROPPED` no próximo persistido (`droppedCount`) |
| Escrita falhou | Evento perdido; app segue | Tentativa de `DIAGNOSTICS_WRITE_FAILED`; se falhar, fallback fixo e fim |
| Campo inválido | Campo descartado | `DIAGNOSTICS_FIELD_REJECTED` com `field` (nome) |
| Diretório ausente | Recriado na escrita | Nenhum evento extra se recriar |
| `schemaVersion` desconhecido na leitura | Linha ignorada na exportação | Contagem de ignorados no resultado da exportação |

## Critérios de aceite do contrato

- `DiagnosticsLoggerTest` cobre todos os campos obrigatórios, níveis, unicidade, catálogo,
  allowlist, rejeição sem valor, fila cheia e falha de escrita.
- `DiagnosticsSanitizerTest` cobre sentinelas de preço/nota/token/senha em `message` e `stack`.
- Nenhuma chamada no app usa texto livre; a compilação é a primeira barreira.
