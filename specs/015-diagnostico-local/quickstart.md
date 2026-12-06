# Quickstart: validar o diagnóstico local

**Feature**: `015-diagnostico-local` | **Date**: 2026-12-05

Roteiro para provar o comportamento da feature depois da implementação. Não contém código de
produção; os detalhes de API estão nos contratos.

## Pré-requisitos

```bash
export JAVA_HOME=$PWD/.tools/jdk-17
export ANDROID_HOME=$PWD/.tools/android-sdk
export ANDROID_SDK_ROOT=$PWD/.tools/android-sdk
```

- JDK 17 (o JDK 11 padrão quebra o build).
- SDK Android 36 e `hw_test` (API 36) para os instrumentados principais.
- AVD API 26 para o teste de compatibilidade (`DiagnosticsApiLevelTest`).
- Nenhuma permissão, conta, rede ou serviço externo é necessária.

## 1. Build e testes rápidos

```bash
# Compilação
./gradlew :core:data:compileDebugKotlin :app:compileDebugKotlin

# Unitários do mecanismo
./gradlew :core:data:testDebugUnitTest \
  --tests '*DiagnosticsLoggerTest' \
  --tests '*DiagnosticsSanitizerTest' \
  --tests '*DiagnosticsCorrelationTest' \
  --tests '*DiagnosticsStorageTest' \
  --tests '*DiagnosticsExportTest'

# Unitários da integração
./gradlew :app:testDebugUnitTest \
  --tests '*CrashHandlerTest' \
  --tests '*SessionRecoveryTest' \
  --tests '*SettingsDiagnosticsViewModelTest'
```

**Esperado**: BUILD SUCCESSFUL; todos os testes verdes; nenhum teste existente removido ou
ignorado.

## 2. Privacidade (RT-04)

O teste automatizado é a prova principal; a inspeção abaixo é complementar.

```bash
# 1. Executar o teste com sentinelas (unidade + instrumentado)
./gradlew :core:data:testDebugUnitTest --tests '*DiagnosticsSanitizerTest'
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsPrivacyDeviceTest

# 2. Procurar as sentinelas no código de teste para confirmar que são únicas
grep -R "SENTINELA" core/data/src/test app/src/test app/src/androidTest

# 3. Depois de gerar um diagnóstico no emulador, puxar o arquivo e procurar as sentinelas
adb shell run-as br.com.diecastcollector ls files/diagnostics
adb exec-out run-as br.com.diecastcollector cat files/diagnostics/diagnostics-*.jsonl \
  > /tmp/diagnostico.jsonl
grep -Ei "SENTINELA|R\\$|preco|valor|nota|senha|password|token|secret|pin" /tmp/diagnostico.jsonl
```

**Esperado**: o `grep` não encontra nenhuma sentinela nem valor de preço/nota/credencial. Campos
permitidos (`errorCode`, `rowCount`, `correlationId`, `occurrenceId`, `level`, `timestamp`)
continuam presentes.

## 3. Falha fatal (RT-03)

### 3.1 Automatizado (não mata o processo de teste)

```bash
export ANDROID_AVD_HOME=$PWD/.tools/avd
$ANDROID_HOME/emulator/emulator -avd hw_test -no-window -no-audio -no-snapshot \
  -gpu swiftshader_indirect &
adb wait-for-device
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsCrashDeviceTest
adb emu kill
```

**Esperado**: 1 entrada FATAL com `eventId`, `timestamp`, `correlationId`, `occurrenceId` e stack;
delegado de teste chamado uma vez; arquivo legível na reabertura; nenhum dado real perdido.

### 3.2 Manual (processo real)

1. Instalar o debug em `hw_test`: `./gradlew :app:installDebug`.
2. Abrir o app, iniciar uma operação (ex.: importação) e disparar o gatilho de crash de debug
   definido na implementação (apenas `debug`, nunca `release`).
3. Confirmar que o app **fecha** (comportamento padrão do Android).
4. Reabrir, ir a Ajustes → Diagnóstico, exportar.
5. Conferir: `APP_CRASH` FATAL, `APP_UNCLEAN_EXIT` e, em API 30+, `APP_EXIT_REASON`; o
   `correlationId` do crash é o mesmo dos eventos anteriores da operação.

> Se o gatilho de debug não for implementado, usar `adb shell am crash br.com.diecastcollector`
> em um build debug e registrar a limitação (o crash vem do sistema, sem correlação de operação).

## 4. Exportação (RT-05)

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsExportDeviceTest
```

Manual:
1. Ajustes → Diagnóstico: conferir “N eventos · mais antigo em …”.
2. “Exportar diagnóstico” → escolher pasta → confirmar.
3. Abrir o `.jsonl` em um editor/`jq`:
   ```bash
   head -1 diagnostico-diecast-*.jsonl | jq .
   wc -l diagnostico-diecast-*.jsonl
   ```
4. Conferir metadados (`schemaVersion`, `exportedAt`, `appVersion`, `apiLevel`, `device`,
   `from`, `to`) e eventos com nível/timestamp/correlação.
5. Cancelar o seletor: nenhum arquivo, nenhuma mensagem de erro.
6. Destino somente leitura/cheio: mensagem em pt-BR, sem arquivo parcial, app utilizável.

**Esperado**: exportação funciona offline, sem banco/fotos/caminho/URI; sucesso informa eventos
e bytes.

## 5. Armazenamento, volume e retenção (RT-06)

```bash
./gradlew :core:data:testDebugUnitTest --tests '*DiagnosticsStorageTest'
```

Cenários cobertos: 512 KB por arquivo, 4 arquivos, teto de 2 MB, retenção de 14 dias, linha
truncada ignorada, diretório ausente, falha de escrita contida, 100.000 eventos, relógio
retrocedendo.

No emulador, conferir o teto após uso:

```bash
adb shell run-as br.com.diecastcollector du -b files/diagnostics
```

**Esperado**: total ≤ 2.097.152 bytes; nenhum arquivo com mais de 14 dias.

## 6. Compatibilidade e regressão

```bash
# Classes de janela e fonte 200% (V.10)
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.SettingsDiagnosticsWindowTest

# API 26 (criar/subir o AVD api26 antes)
$ANDROID_HOME/emulator/emulator -avd api26 -no-window -no-audio -no-snapshot -gpu swiftshader_indirect &
adb wait-for-device
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsApiLevelTest

# Suíte de regressão de Ajustes/backup/importação
./gradlew :app:connectedDebugAndroidTest

# Lint
./gradlew :app:lintDebug
```

**Esperado**: mesmo resultado observável em API 26 e 36; sem `ApplicationExitInfo` em API 26, sem
erro; suíte existente verde; lint sem aviso novo e sem supressão.

## 7. Preservação (antes de declarar concluído)

```bash
git diff --stat -- '*schemas*' '*AndroidManifest.xml' 'app/build.gradle.kts' 'settings.gradle.kts'
git diff -- '*backup*' '*data_extraction*'
git diff -- 'core/data/build.gradle.kts' 'docs/dependencias.md'
```

**Esperado**:
- zero mudança em esquema/migração, `applicationId`, `app_name` e permissões;
- somente a exclusão de `diagnostics` nos dois XMLs de backup;
- `slf4j-api` removida e `AppLogger.kt` apagado;
- `docs/dependencias.md` atualizado.

## 8. Medições a registrar em `docs/validacao.md`

| Medição | Como | Meta provisória |
|---|---|---|
| Abertura | 3 execuções, mediana, com e sem diagnóstico | ≤ 50 ms de acréscimo |
| Exportação | 3 execuções de um arquivo de 2 MB | ≤ 3 s |
| Volume | 100.000 eventos sintéticos | ≤ 2 MB e sem ANR |
| Memória | perfil do processo antes/depois de 10.000 eventos | sem crescimento ilimitado |
| Banco | hash SHA-256 antes/depois de operação com diagnóstico | idêntico |

Registrar data, JDK, aparelho/API, comando e resultado. Sem medição, as metas continuam
provisórias (V.8/V.9).

## 9. Critério de saída

O roteiro está concluído quando:

1. Unitários e instrumentados verdes, incluindo RT-01–RT-06.
2. Sentinelas de preço/nota/token ausentes no arquivo e na exportação.
3. Falha fatal registra FATAL + correlação e o processo encerra pelo comportamento padrão.
4. Exportação funciona offline e não inclui banco/fotos/caminho/URI.
5. Teto de 2 MB e retenção de 14 dias comprovados.
6. API 26 e 36 com o mesmo resultado observável.
7. Esquema, backup, `applicationId`, permissões e identidade visual intactos.
8. Lint sem avisos novos e sem supressão; documentação e evidências atualizadas.
