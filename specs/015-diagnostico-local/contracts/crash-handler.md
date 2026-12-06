# Contrato: Handler global de falhas (`CrashHandler`)

**Feature**: `015-diagnostico-local` | **Versão**: 1

## Instalação

```kotlin
// :app — DiecastApp.onCreate()
override fun onCreate() {
    super.onCreate()                       // Hilt injeta as dependências
    crashHandler.install()                 // antes de WorkManager/qualquer trabalho que possa falhar
    diagnostics.onSessionStart()           // APP_START + retenção + recuperação
}
```

`install()`:

1. Guarda `Thread.getDefaultUncaughtExceptionHandler()` como `previous`.
2. Cria o handler e chama `Thread.setDefaultUncaughtExceptionHandler(this)`.
3. É idempotente: instalar duas vezes mantém o mesmo `previous` e não encadeia handlers.

## Comportamento em `uncaughtException(thread, throwable)`

1. `AtomicBoolean.compareAndSet(false, true)`; se já estiver em tratamento, **não** registra de
   novo e chama o `previous` (se existir) para não engolir a falha.
2. Monta `DiagnosticEntry` FATAL (`APP_CRASH`) com:
   - `eventId` e `occurrenceId` novos;
   - `correlationId`: o da operação ativa (ThreadLocal/correferência), ou um novo se não houver;
   - `thread`: nome da thread (≤ 64);
   - `exceptionType`, `message` sanitizada e `stack` sanitizado;
   - `appVersion`, `apiLevel`, `buildType`.
3. Serializa uma linha e chama `DiagnosticsStore.appendSync(entry)` (síncrono, uma tentativa).
4. Em `finally`, chama `previous.uncaughtException(thread, throwable)` exatamente uma vez. Se
   `previous` for nulo, não chama nada: o Android aplica o comportamento padrão (processo
   encerra).

**Nunca**: mostra diálogo/Activity, segura a thread, tenta “recuperar” a operação, mata o processo
manualmente, escreve no banco, acessa rede ou chama `logger.log` (fila) no caminho fatal.

## Garantias

| Garantia | Como |
|---|---|
| Comportamento padrão preservado | Delegação única ao `previous` em `finally` |
| Sem loop | `AtomicBoolean` + nenhuma chamada recursiva ao logger |
| Sem crash do handler | Todo o corpo em `try/catch`; falha de escrita não lança |
| Registro mínimo | Uma linha síncrona; sem rotação no caminho fatal |
| Processo encerra | O `previous`/sistema encerra; o handler não interfere |
| Sem dado sensível | Sanitização antes de escrever; `toString()` de domínio nunca usado |

## Limitações documentadas

1. **Falha antes da instalação** (antes de `DiecastApp.onCreate` terminar) não é capturada.
2. **Persistência pode falhar** (sem espaço/permissão): não há registro FATAL; a abertura
   seguinte registra `APP_UNCLEAN_EXIT` e, em API 30+, `APP_EXIT_REASON`.
3. **ANR não é interceptado** em tempo real; é evidenciado por `ApplicationExitInfo` quando o
   sistema reportar (D-21).
4. **Kill do sistema/OOM** não passa pelo handler; mesma recuperação da limitação 2.
5. **Teste automatizado** usa delegado falso e não prova o encerramento real do processo; o
   roteiro manual em `quickstart.md` cobre esse passo (D-24).

## Recuperação de sessão

```kotlin
fun onSessionStart(now: Instant)
```

- Lê o último marcador de sessão (`APP_START` sem `APP_STOP` correspondente).
- Se a sessão anterior não terminou: grava `APP_UNCLEAN_EXIT` (WARN) com `appVersion`/`apiLevel`.
- API 30+: consulta `ActivityManager.getHistoricalProcessExitReasons()` (janela desde o último
  `APP_START`) e grava `APP_EXIT_REASON` com `exitReason`/timestamp; envolto em `try/catch`
  (`SecurityException`, `IllegalArgumentException`, OEM) e sem permissão.
- API 26–29: apenas o marcador; nenhum erro.
- Grava `APP_START` da sessão atual por último.
- Executa `prune(now)`.

`onSessionStop()` grava `APP_STOP` quando o app vai para segundo plano de forma ordenada. Não é
gravado em `onTerminate` (não é chamado em produção).

## Contrato de teste

`CrashHandlerTest` (JVM, delegado falso):
- instalação idempotente e `previous` preservado;
- FATAL com todos os campos; correlação ativa; ocorrência própria;
- delegação exatamente uma vez (inclusive quando a escrita falha);
- reentrância não gera segundo registro nem segundo delegate;
- mensagem/stack com sentinela de preço/nota → ausente no arquivo.

`DiagnosticsCrashDeviceTest` (instrumentado, delegado falso):
- falha em thread main e background;
- arquivo persistido e legível na reabertura;
- delegate chamado uma vez; processo de teste continua vivo;
- banco/fotos intactos.

**Prova manual** (registrada em `docs/validacao.md`): instalar o app, provocar falha em build
debug por um gatilho de teste, confirmar que o app fecha, reabrir e exportar; conferir FATAL +
`APP_UNCLEAN_EXIT`/`APP_EXIT_REASON`.
