# Tasks: Diagnóstico local estruturado, correlacionado e exportável

**Input**: Design documents from `specs/015-diagnostico-local/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md) (US1–US4), [research.md](./research.md)
(R-01–R-15), [data-model.md](./data-model.md) (schema, catálogo, política de campos),
[contracts/](./contracts/) (log, storage, export, crash) e [quickstart.md](./quickstart.md)

**Tests**: incluídos — a spec lista RT-01–RT-06 e o Art. V.1/V.2/V.4 exige prova por teste sem
afrouxar. Escrever o teste antes, confirmar que ele falha pelo motivo certo e só então implementar.

**Organização**: tarefas agrupadas por história de usuário para implementação e teste
independentes. A fase Foundation é bloqueante para todas.

## Format: `[ID] [P?] [Story] Descrição`

- **[P]**: pode rodar em paralelo (arquivo diferente, sem dependência de tarefa incompleta)
- **[Story]**: US1 falha fatal · US2 exportação segura · US3 correlação · US4 resiliência
- Caminhos completos em cada tarefa

## Path Conventions

Projeto Android multi-módulo:
- mecanismo em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/`
- testes JVM em `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/`
- integração/UI em `app/src/main/java/br/com/diecastcollector/`
- testes de `app` em `app/src/test/java/br/com/diecastcollector/` e
  `app/src/androidTest/java/br/com/diecastcollector/diagnostic/`

> **Ajuste ao plano, registrado aqui**: o projeto não usa `Toml` para `slf4j` — a dependência é
> hardcoded em `core/data/build.gradle.kts:59` (AF-02). A remoção é feita nesse arquivo, sem
> alterar `gradle/libs.versions.toml`. O `AppLogger` não tem nenhum consumidor (verificado por
> busca), então a remoção não exige migração de chamadas.

> **Gate de revisão**: T002 é uma aprovação humana da política de campos e da estratégia de
> crash. Nenhuma tarefa de implementação começa antes dela. Se a revisão mudar o inventário, a
> spec e o contrato são emendados antes do código.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: ponto de partida medido e aprovação da política de dados, para que a feature não
comece sobre um baseline desconhecido nem sobre uma allowlist não revisada.

- [X] T001 Registrar o baseline antes de qualquer código: rodar `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest` com JDK 17 e anotar contagem/falhas pré-existentes; medir 3 vezes o tempo de abertura do app debug em `hw_test` e registrar data, JDK, API e comando em `docs/validacao.md`, seção «Diagnóstico local (015) — baseline». **Evidência (2026-12-06/07)**: contagem pré-015 registrada em `docs/validacao.md` §14.1 (**508 testes, 0 falhas**, 287 + 221); 3 aberturas frias medidas em worktree limpo do commit `eac7c02` (anterior à spec 015) no `hw_test` API 36 (`2537 / 2445 / 2245 ms`, mediana **2.445 ms**), registradas em `docs/validacao.md` §19.1.
- [X] T002 Revisar e aprovar, com o responsável do produto, (a) o inventário de campos de `specs/015-diagnostico-local/data-model.md` §4, (b) a estratégia de crash de `contracts/crash-handler.md` e (c) a confirmação de que o AF-14 (exclusão total) permanece na Etapa 3 e **não** é implementado aqui; registrar data/responsável e a confirmação no topo de `data-model.md`. **Gate**: nenhuma tarefa T003+ começa sem esta aprovação
- [X] T003 [P] Criar os diretórios de teste `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/` e `app/src/androidTest/java/br/com/diecastcollector/diagnostic/` e confirmar que a suíte atual continua verde

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: catálogo, política de campos, sanitização, codec, logger, armazenamento e correlação.
Nenhuma história começa antes disto.

**⚠️ CRITICAL**: nenhuma história começa antes desta fase.

- [X] T004 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticLevel.kt` e `DiagnosticCategory.kt` com exatamente `DEBUG, INFO, WARN, ERROR, FATAL` e `APP, DATA, IMPORT, BACKUP, RECOGNITION, UI, SECURITY, DIAGNOSTICS` (sem TRACE, D-03/D-04)
- [X] T005 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticEvent.kt` com o catálogo fechado de `data-model.md` §3 (`code` persistido igual ao nome do enum; 24 códigos iniciais)
- [X] T006 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticField.kt` com a allowlist de `data-model.md` §4: `key`, `maxLength` e validador; campos proibidos **não** existem no enum; `device`/`message`/`stack` com mascaramento explícito
- [X] T007 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticEntry.kt` com os campos de `data-model.md` §2.1 (`schemaVersion=1`, `eventId` UUID, `timestamp` ISO-8601 UTC, `level`, `category`, `origin`, `event`, `correlationId`, `occurrenceId?`, `fields`, `exceptionType?`, `message? <= 200`, `stack? <= 32 quadros/16 KB`)
- [X] T008 [P] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsSanitizerTest.kt` (RT-04) com sentinelas únicas de preço, nota, token, senha e chave em `message` e `stack`, valor truncado, `exceptionType` preservado e padrão de segredo removido; confirmar que falha antes de T009
- [X] T009 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticSanitizer.kt` conforme `contracts/diagnostics-log.md` §Sanitização (padrões de valor/segredo, truncamento e omissão de campo que ainda contenha segredo)
- [X] T010 [P] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsCodecTest.kt` para o schema JSONL v1: ida e volta de todos os campos, escape de aspas/quebra, linha truncada, JSON inválido, `schemaVersion` desconhecido e campo fora da allowlist; confirmar falha antes de T011
- [X] T011 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticCodec.kt` com `encode(entry): String` (sem `\n` interno) e `decode(line): DiagnosticEntry?` revalidando a allowlist na leitura
- [X] T012 [P] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsLoggerTest.kt` (RT-01): campos obrigatórios, cinco níveis, timestamp UTC, `eventId` único, categoria/origem/código, campo inválido descartado com `DIAGNOSTICS_FIELD_REJECTED` sem valor, fila cheia (`droppedCount`) e falha de escrita que não lança; confirmar falha antes de T013
- [X] T013 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsLogger.kt` com API de `contracts/diagnostics-log.md`, `Channel(256)`, `trySend`, consumidor único em `Dispatchers.IO` e `SupervisorJob`, contador de descartados e fallback fixo não recursivo
- [X] T014 [P] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsStorageTest.kt` (RT-06): rotação em 512 KB, 4 arquivos, teto de 2 MB, retenção de 14 dias, arquivo ativo preservado, linha truncada ignorada, diretório ausente recriado, falha de escrita contida, 100.000 eventos, relógio retrocedendo e duas escritas concorrentes; confirmar falha antes de T015
- [X] T015 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsStore.kt` com `append`, `appendSync`, `summary`, `readValidEntries`, `prune` e limites de `contracts/diagnostics-storage.md` (512 KB × 4, 2 MB, 14 dias; arquivos `diagnostics-<epoch>.jsonl`)
- [X] T016 [P] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsCorrelationTest.kt` (RT-02): geração, propagação em corrotina e troca de dispatcher, dois escopos concorrentes isolados, `occurrenceId` distinto por falha, encerramento em sucesso/falha/cancelamento e não reutilização; confirmar falha antes de T017
- [X] T017 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsCorrelation.kt` com `CorrelationId`, `CorrelationScope`, `CorrelationElement` e `CorrelationId.current(context)` (ThreadLocal + referência ativa apenas para o handler, D-08)
- [X] T018 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsRepository.kt` (interface + impl) expondo apenas `summary()` e `exportTo(stream): ExportResult`, sem `DiagnosticEntry` para a UI
- [X] T019 Criar `app/src/main/java/br/com/diecastcollector/di/DiagnosticsModule.kt` com `@Binds` do repositório e provisão do logger/store em escopo de processo; sem singleton mutável global de correlação
- [X] T020 Remover `core/data/src/main/kotlin/br/com/diecastcollector/data/logging/AppLogger.kt`, remover `implementation("org.slf4j:slf4j-api:2.0.7")` de `core/data/build.gradle.kts` e registrar a remoção em `docs/dependencias.md`; confirmar por busca que não há referência órfã
- [X] T021 Rodar `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest :core:data:compileDebugKotlin :app:compileDebugKotlin` e corrigir o que quebrar; nenhum teste existente pode ser removido ou afrouxado

**Checkpoint**: o mecanismo compila, os unitários de logger/sanitização/codec/storage/correlação passam, o `AppLogger`/SLF4J não existem mais e a suíte existente está verde.

---

## Phase 3: User Story 1 - Saber por que o app fechou (Priority: P1)

**Goal**: falha não tratada gera entrada FATAL com nível, timestamp, correlação e stack
sanitizado; o processo encerra pelo comportamento padrão; a próxima abertura evidencia a sessão
não limpa.

**Independent Test**: instalar o handler com delegado falso, provocar falha em thread principal e
de background, verificar o arquivo e a delegação; no roteiro manual, derrubar o app e conferir
FATAL + `APP_UNCLEAN_EXIT`/`APP_EXIT_REASON` na reabertura.

### Tests for User Story 1

- [X] T022 [P] [US1] Escrever `app/src/test/java/br/com/diecastcollector/diagnostic/CrashHandlerTest.kt` (RT-03 em unidade): instalação idempotente, `previous` preservado, FATAL com `eventId`/timestamp/`occurrenceId`/correlação ativa, delegação exatamente uma vez, reentrância sem segundo registro, falha de escrita ainda delega e sentinela de preço/nota ausente; confirmar falha antes de T023
- [X] T023 [P] [US1] Escrever `app/src/test/java/br/com/diecastcollector/diagnostic/SessionRecoveryTest.kt`: `APP_START` sem `APP_STOP` → `APP_UNCLEAN_EXIT`; com `APP_STOP` → sem falso positivo; API < 30 sem `ApplicationExitInfo` → sem erro
- [X] T024 [P] [US1] Escrever `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsCrashDeviceTest.kt` (RT-03 instrumentado): handler com delegado falso, falha em main/background, registro persistido e legível na reabertura, delegado uma vez, banco/fotos intactos, processo de teste vivo

### Implementation for User Story 1

- [X] T025 [US1] Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/CrashReportWriter.kt` com escrita síncrona de uma linha (`appendSync`), sanitização de `Throwable`, `occurrenceId` novo e correlação ativa ou própria
- [X] T026 [US1] Implementar `app/src/main/java/br/com/diecastcollector/diagnostic/CrashHandler.kt` com `install(previous)` idempotente, `AtomicBoolean`, `try/catch` total e delegação única em `finally` (contrato `crash-handler.md`)
- [X] T027 [US1] Instalar o handler em `app/src/main/java/br/com/diecastcollector/DiecastApp.kt` após `super.onCreate()` e antes do uso do WorkManager; não alterar a configuração existente do WorkManager
- [X] T028 [US1] Implementar o marcador de sessão e a recuperação em `core/data/.../diagnostics/` e na ponte de `app`: `APP_START`, `APP_STOP`, `APP_UNCLEAN_EXIT`, `APP_EXIT_REASON` (API 30+, com `try/catch` de OEM) e `prune` na abertura
- [X] T029 [US1] Adicionar ao `DiecastApp`/lifecycle a chamada de `onSessionStop()` quando o app vai para segundo plano de forma ordenada, sem usar `onTerminate`
- [X] T030 [US1] Rodar `./gradlew :app:testDebugUnitTest --tests '*CrashHandlerTest' --tests '*SessionRecoveryTest'` e o instrumentado `DiagnosticsCrashDeviceTest` em `hw_test`; corrigir falhas de causa, sem afrouxar teste
- [X] T031 [US1] Executar o roteiro manual de crash real de `quickstart.md` §3.2 em build debug e registrar em `docs/validacao.md` a data, o aparelho/API, o comando e o resultado (FATAL + sessão não limpa)

**Checkpoint**: US1 funciona isoladamente — falha registrada, comportamento padrão preservado e recuperação na reabertura.

---

## Phase 4: User Story 2 - Exportar diagnóstico sem levar dados pessoais (Priority: P1)

**Goal**: Ajustes → Diagnóstico exporta JSONL por SAF, com metadados e eventos, sem preço, nota,
credencial, banco, foto, caminho ou URI; sucesso/falha informados.

**Independent Test**: gravar eventos com sentinelas, exportar para um `ByteArrayOutputStream` e
para o SAF real, ler de volta e provar que as sentinelas não existem e que os campos permitidos e
a correlação permanecem.

### Tests for User Story 2

- [X] T032 [P] [US2] Escrever `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsExportTest.kt` (RT-05): metadados + eventos, campos/correlação preservados, re-sanitização de arquivo adulterado, zero eventos, linha truncada ignorada, ausência de banco/fotos/caminho/URI e falha de escrita sem parcial; confirmar falha antes de T033
- [X] T033 [P] [US2] Escrever `app/src/test/java/br/com/diecastcollector/feature/settings/SettingsDiagnosticsViewModelTest.kt`: estados `idle/exporting/success(empty)/failure`, exportação duplicada bloqueada, mensagens sem caminho/URI e falha sem estado preso; confirmar falha antes de T039
- [X] T034 [P] [US2] Escrever `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsDiagnosticsWindowTest.kt` (Compose UI Test instrumentado): cartão presente, situação “N eventos · mais antigo em …”/“Nenhum registro”, botão ≥ 48 dp, semântica, contraste, fonte 200% e classes compacta (360 dp), média (700 dp) e expandida (1000 dp), com estado preservado na recriação (V.10/C1); confirmar falha antes de T040
- [X] T035 [P] [US2] Escrever `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsExportDeviceTest.kt` (SAF real em API 26 e 36: criar documento, exportar, ler de volta, cancelar sem arquivo, destino somente leitura com mensagem e documento vazio removido/sinalizado em falha) e `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsApiLevelTest.kt` (exportação, recuperação de sessão e ausência de erro sem `ApplicationExitInfo` em API 26 e 36); confirmar falha antes de T037/T040. **Evidência (2026-12-06/07)**: `DiagnosticsApiLevelTest.kt` verde em API 26 e 36 (3+3); `DiagnosticsExportDeviceTest` atualizado com fallback `FileProvider` para API < 29 e verde em API 36; `SettingsDiagnosticsSafTest.kt` criado e verde no `hw_test`/`hotwheels_test` API 36 (**3 testes, 0 falhas**: exportação via `ACTION_CREATE_DOCUMENT` lida de volta, cancelamento sem arquivo/erro e destino inacessível/não removível alertando arquivo vazio).
- [X] T036 [P] [US2] Escrever `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsPrivacyDeviceTest.kt` (RT-04 real): sentinelas de preço/nota/token/senha em execução, arquivo e exportação sem sentinela, banco e fotos inalterados

### Implementation for User Story 2

- [X] T037 [US2] Implementar `DiagnosticsStore.exportTo(stream, metadata)` e a linha de metadados de `data-model.md` §2.5/§5, em streaming, com `skippedCount` e revalidação de cada evento
- [X] T038 [US2] Implementar `DiagnosticsRepository.summary()`/`exportTo(stream)` em `core/data/.../diagnostics/DiagnosticsRepository.kt` com `ExportResult` (`Success`, `Empty`, `Failure(OPEN_FAILED/WRITE_FAILED/CANCELLED/UNKNOWN)`)
- [X] T039 [US2] Estender `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsViewModel.kt` com `diagnosticsSummary`, `exporting`, `exportResult` e `exportTo(uri)` usando `@ApplicationContext` + `ContentResolver`, sem bloquear a main
- [X] T040 [US2] Adicionar o cartão “Diagnóstico” em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` dentro do `FormColumn` existente, com “Exportar diagnóstico”, situação, feedback e `rememberLauncherForActivityResult(CreateDocument)`; sem rota nova
- [X] T041 [P] [US2] Adicionar as strings pt-BR em `app/src/main/res/values/strings.xml`: título, subtítulo, situação, “Nenhum registro”, exportar, sucesso com eventos/bytes, vazio, falha de abertura/escrita; nenhum caminho ou URI na mensagem
- [X] T042 [US2] Implementar registro técnico da exportação: `EXPORT_STARTED`, `EXPORT_SUCCEEDED` (eventos/bytes), `EXPORT_FAILED` (motivo), sem URI/caminho, e correlação própria da exportação
- [X] T043 [US2] Rodar os testes de T032–T036 em `hw_test` (36) e no AVD API 26; corrigir falhas de causa e registrar as evidências em `docs/validacao.md`. **Evidência (2026-12-06)**: API 36 (`hotwheels_test`, `emulator-5554`) com `DiagnosticsExportDeviceTest` + `DiagnosticsPrivacyDeviceTest` + `DiagnosticsApiLevelTest` + `SettingsDiagnosticsWindowTest` = **14 testes, 0 falhas** (`build-logs/t015-t043-api36.xml`; a classe de UI passou de 7 para 9 testes com o ajuste de FR-3042); API 26 (`hw_test_26`, `emulator-5556`) com `DiagnosticsApiLevelTest` = **3 testes, 0 falhas** (`build-logs/t015-t043-api26.xml`); `DiagnosticsCrashDeviceTest` = **2 testes, 0 falhas** em API 36 (`build-logs/t015-t030-crash-api36.xml`). Correção de causa: `DiagnosticsExportDeviceTest` supunha armazenamento vazio, mas o processo do app grava `APP_START` na abertura e a corrida com o logger quebrava a contagem exata de 2 linhas; o teste passou a exigir metadados + exatamente `eventCount` eventos e decodificação de toda linha de evento. Limitações: o `DiagnosticsExportDeviceTest` continua restrito à API 29+ (`MediaStore.Downloads`) e o seletor SAF do sistema não é automatizado (ver T035).

**Checkpoint**: US2 funciona isoladamente — exportação segura, offline, acessível e sem dados proibidos.

---

## Phase 5: User Story 3 - Investigar um problema que não derrubou o app (Priority: P2)

**Goal**: cada operação relevante tem `correlationId`; eventos em módulos/threads diferentes se
relacionam; falhas tratadas têm `occurrenceId`; operações concorrentes ficam isoladas.

**Independent Test**: executar importação recusada, backup com falha simulada e duas operações
simultâneas; conferir ids distintos por operação, ids iguais dentro da operação e nenhum evento
cruzado.

### Tests for User Story 3

- [X] T044 [P] [US3] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsCorrelationTest.kt` com cenários de `withContext`, `async`, `flow`, duas importações concorrentes e backup simultâneo; confirmar falha antes de T045. **Evidência (2026-12-05)**: 5 testes verdes, incluindo propagação por `withContext`, `flow` e 10 escopos concorrentes sem ids repetidos (`:core:data:testDebugUnitTest --tests '*DiagnosticsCorrelationTest'`).
- [X] T045 [P] [US3] Escrever `app/src/test/java/br/com/diecastcollector/feature/settings/DiagnosticsOperationCorrelationTest.kt` verificando que importação, backup, restauração, exclusão, cadastro/edição e reconhecimento iniciam e encerram a correlação, inclusive em erro/cancelamento. **Evidência (2026-12-06/07)**: `DiagnosticsOperationCorrelationTest` (5 testes), `ImportOperationCorrelationTest` (5 testes com `FakeWorkManager`), `TransferWorkerCorrelationTest` (4 testes com `TestWorkerParams`, incluindo `cancelamentoDoWorkerEncerraOperacaoComoCanceladaERepassaCancellationException`), `CreateCatalogEntryViewModelTest` (5 testes) e testes de `DataControlViewModel`, `RecognitionViewModel`, `ModelForm`, `AddExemplar` e `VariantForm` — todos verdes na suíte JVM.

### Implementation for User Story 3

- [X] T046 [US3] Criar o helper de operação em `app/src/main/java/br/com/diecastcollector/diagnostic/` que cria o `CorrelationId`, emite `OPERATION_STARTED`/`OPERATION_FINISHED` e encerra em `finally`. **Evidência**: `DiagnosticsOperations.kt` com `OperationKind`, `OperationTracker`, `TrackedOperation`, `DefaultOperationTracker` e `NoopOperationTracker`; binding em `DiagnosticsModule`; `close()` finaliza de forma idempotente e `complete()` fecha o escopo em `finally`.
- [X] T047 [P] [US3] Integrar a correlação e os eventos `IMPORT_STARTED`/`IMPORT_FAILED`/`IMPORT_FINISHED` em `app/src/main/java/br/com/diecastcollector/feature/transfer/ImportViewModel.kt` (código E0xx e `rowCount`, sem nome/caminho/conteúdo do arquivo). **Evidência**: operação iniciada em `import()`, finalizada ao observar `SUCCEEDED` com `ROW_COUNT`, falha com `ERROR_CODE` extraído de `E0[0-9]{2}` e cancelamento no estado inesperado; compila e a suíte de app passou.
- [X] T048 [P] [US3] Integrar `BACKUP_*`/`RESTORE_*` em `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt` e `DataControlViewModel.kt`, com `fileBytes`/`attempt`, sem caminho/URI. **Evidência**: worker cobre backup/inspeção/restauração e `DataControlViewModel` cobre exportação; o campo `attempt` usa `runAttemptCount + 1`; testes de `DataControlViewModelTest` verificam início/fim de `BACKUP`.
- [X] T049 [P] [US3] Integrar `DATA_DELETE_*` em `app/src/main/java/br/com/diecastcollector/feature/settings/DataControlViewModel.kt`, sem alterar o comportamento de exclusão (AF-14 fica na Etapa 3). **Evidência**: início/fim correlacionados; `DataControlViewModelTest` mantém exclusão e contagens e verifica os dois eventos.
- [X] T050 [P] [US3] Integrar correlação em cadastro/edição de exemplar em `app/src/main/java/br/com/diecastcollector/feature/catalog/` e em reconhecimento em `app/src/main/java/br/com/diecastcollector/feature/recognition/` (`RECOGNITION_FAILED`, sem imagem/código). **Evidência**: `ModelFormViewModel`, `AddExemplarViewModel`, `VariantFormViewModel` e `CreateCatalogEntryViewModel` usam `CATALOG_SAVE`; `RecognitionViewModel` usa `RECOGNITION` com falha em WARN; testes de catálogo/reconhecimento verificam início/fim/falha.
- [X] T051 [US3] Revisar todos os pontos de chamada do logger no `app` e no `core` para garantir que **nenhum** usa texto livre, `toString()` de domínio, preço, nota, nome de modelo, caminho ou URI; registrar a busca no relatório de segurança. **Evidência (2026-12-05)**: `grep` encontrou 10 chamadas, todas com `event`/`fields` do catálogo; busca por `AppLogger|slf4j|LoggerFactory` não encontrou ocorrências; busca por `DiagnosticField.(PRICE|NOTE|MODEL|PATH|URI|NAME)` não encontrou campos. Os `toString()` restantes são de `UUID`, ano, contagens e `WorkManager`, não de domínio no logger. Registro em `docs/validacao.md` §14.4.
- [X] T052 [US3] Rodar `./gradlew :app:testDebugUnitTest --tests '*DiagnosticsOperationCorrelationTest'` e a suíte de importação/backup/exclusão; corrigir regressões sem mudar regra de negócio. **Evidência**: teste de correlação verde; suíte completa `:core:data:testDebugUnitTest :app:testDebugUnitTest` com **566 testes, 0 falhas** (325 + 241), incluindo importação, backup, exclusão, catálogo e reconhecimento. Também rodaram 15 testes instrumentados de regressão (8 de `BarcodeScanScreenTest` e 7 de `SettingsDiagnosticsWindowTest`), 0 falhas.

**Checkpoint**: US3 funciona isoladamente — a sequência de uma operação é reconstruível e operações concorrentes não se misturam.

---

## Phase 6: User Story 4 - O diagnóstico não pode custar a coleção (Priority: P2)

**Goal**: teto de 2 MB, retenção de 14 dias, falha de armazenamento contida, inicialização
imperceptível e diagnóstico fora do backup do Android.

**Independent Test**: gerar 100.000 eventos, derrubar a escrita e conferir teto/rotação/retenção;
medir abertura; inspecionar os XMLs de backup e o pacote manual.

- [X] T053 [P] [US4] Executar em `hw_test` a geração de 100.000 eventos sintéticos pelo harness de `DiagnosticsStorageTest` e medir tamanho final do diretório, pico de memória e tempo; se o teto de 2 MB ou a retenção de 14 dias falharem, corrigir T015 e repetir; registrar os números em `docs/validacao.md` (SC-3006, NFR-3003/NFR-3004) — não duplicar os testes unitários de T014. **Evidência (2026-12-05)**: harness instrumentado temporário no `hw_test` API 36 gerou 100.000 eventos em **45.312 ms**; diretório final `2.087.550 B` em 4 arquivos, maior `524.093 B`, 6.867 eventos retidos; PSS 175.124 kB → pico 176.804 kB → 171.108 kB. Controle JVM: 6.550 ms, `1.687.197 B`, 5.624 retidos. Teto de 2 MiB, limite de 512 KiB e rotação passaram; números em `docs/validacao.md` §14.
- [X] T054 [US4] Adicionar `<exclude domain="file" path="diagnostics" />` em `app/src/main/res/xml/backup_rules.xml` e nos blocos `cloud-backup` e `device-transfer` de `app/src/main/res/xml/data_extraction_rules.xml`, mantendo os includes e o exclude de `images`
- [X] T055 [P] [US4] Escrever `app/src/test/java/br/com/diecastcollector/diagnostic/BackupExclusionTest.kt` que lê os dois XMLs e falha se `diagnostics` não estiver excluído em todos os blocos; incluir verificação de que `images` continua excluído
- [X] T056 [US4] Medir e registrar em `docs/validacao.md`: acréscimo de abertura (3 execuções, mediana), exportação de 2 MB (3 execuções), volume de 100.000 eventos, memória do processo e hash SHA-256 do banco antes/depois de uma operação com diagnóstico ativo. **Evidência (2026-12-06)**: abertura fria no `hw_test` API 36, mediana **2.769 ms** com diretório vazio × **2.943 ms** com 2 MB (**+174 ms**, 3 execuções cada, `build-logs/t015-t056-startup.txt`). **Revisão (2026-12-06, §17)**: o +174 ms não se reproduziu sob medição pareada com APK de controle (2 MB − vazio: mediana −66 ms, IC95 [−189, +188]); o valor anterior era ruído do desenho em blocos e não sustenta conclusão; exportação de 2 MB em 3 execuções, **mediana 207 ms** na JVM/Robolectric e **990 ms** no aparelho, 2.000.712 bytes e 4.006 eventos; PSS ocioso **118.324 kB** e pico de **176.804 kB** na T053; `diecast.db`/`-wal` idênticos antes/depois (`f333587…`, `b86257e…`) enquanto o diagnóstico cresceu 613→1.494 bytes (`build-logs/t015-t056-dbhash.txt`). Limitações: comparação vazio × cheio em vez de build sem diagnóstico, e hash medido em sessão somente leitura; registradas em `docs/validacao.md` §14.2.
- [X] T057 [US4] Rodar `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsApiLevelTest.kt` em API 26 e API 36 (`hw_test`), verificando exportação, recuperação de sessão e ausência de erro sem `ApplicationExitInfo`. **Evidência (2026-12-06)**: AVD `hw_test_26` criado com `system-images;android-26;google_apis;x86_64` (`avdmanager create avd -n hw_test_26 -d "Nexus 5X"`); `DiagnosticsApiLevelTest` com **3 testes, 0 falhas** em API 26 (`emulator-5556`) e em API 36 (`hw_test`, executada duas vezes); API 26 não grava `APP_EXIT_REASON` e não lança exceção, e a recuperação grava `APP_UNCLEAN_EXIT` + novo `APP_START`. XML em `build-logs/t015-t057-api26.xml` e `build-logs/t015-t057-api36.xml`; limitação de contagem exata e do `DiagnosticsExportDeviceTest` em API 26 em `docs/validacao.md` §14.2
- [X] T058 [US4] Verificar o pacote de backup manual: gerar um backup em `hw_test` e confirmar que `diagnostics` não está no conteúdo, que banco/fotos/JSON/CSV continuam e que o formato/versão não mudou. **Evidência (2026-12-06)**: harness instrumentado no `hw_test` API 36 chamou o `FileBackupService` de produção sobre o banco real com uma foto, uma linha de catálogo e uma sentinela no diretório de diagnóstico; o ZIP gerado tem **51 entradas, nenhuma de diagnóstico**, com `data/diecast.db` (446.464 B), `images/e-t058/frente.jpg`, `data/manufacturer.json` e `CSV/photo.csv`, manifesto `format_version=1`/`schema_version=4` e sentinela ausente; pacote baixado em `build-logs/backup-t058-1796527602504.zip` e registrado em `docs/validacao.md` §14. Limitação: gerado por harness, não pelo seletor SAF do caminho Ajustes → Backup.

**Checkpoint**: US4 funciona isoladamente — o diagnóstico não cresce sem limite, não derruba o app e não vaza para o backup.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: documentação, acessibilidade final, lint, suíte completa e preservação.

- [X] T059 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` com: o que é o diagnóstico, como exportar, o que é/não é registrado, limites (2 MB/14 dias), limitação de ANR e o fato de o arquivo não ir para o backup. **Evidência (2026-12-06)**: capítulo 28 (Ajustes) ganhou o cartão **Diagnóstico** na finalidade, identificação visual, tabela de elementos, passo de exportação, exemplo de situação, regras (4 arquivos, 512 KiB por arquivo, 2 MiB no total, 14 dias; allowlist do que é registrado, proibições, JSONL, fora do backup, limitação de ANR e falha anterior ao handler), mensagens de sucesso/vazio/falha, dicas e problemas comuns; revisões do manual registram a mudança em 06/12/2026
- [X] T060 [P] Atualizar `specs/002-manual-usuario/inventario.md` com a entrada do novo cartão “Diagnóstico” e o identificador de ajuda correspondente; regenerar o pacote da ajuda com `./gradlew :app:generateManualHelp`, rodar `./gradlew :app:verifyManualHelp` e `ManualStampTest`, atualizar o carimbo (sha/commit) e confirmar que nenhum teste foi afrouxado (C4). **Evidência (2026-12-06)**: `inventario.md` ganhou «Notas de conteúdo (spec 015)» com o cartão, estados e limites, apontando para o tópico `28-ajustes` (sem `elementos:`: o `ElementIdsContractTest` restringe ajuda rápida aos capítulos 8, 9, 11, 12 e 13 — nenhum teste foi alterado); `inventario-elementos.md` recebeu as 11 strings `settings_diagnostics_*`/plural. `generateManualHelp` gerou **35 tópicos, 67 figuras (0 ausentes), 1.564 termos**; `verifyManualHelp` confere com o carimbo `manual.sha256=e7c00fd9…d5d3302` e `stamp.commit=6fb6fd8`; `ManualStampTest` e os testes JVM de ajuda (`*help*`, 58 testes) passaram, incluindo `ElementIdsContractTest` e `HelpContextualCoverageTest`
- [X] T061 [P] Atualizar `docs/dependencias.md` com a remoção do `slf4j-api` e a justificativa; confirmar que nenhuma dependência nova foi adicionada
- [X] T062 Revisar acessibilidade do cartão e das mensagens em 360 dp/fonte 200%, temas claro e escuro, com TalkBack no `hw_test`; corrigir corte, contraste ou alvo < 48 dp. **Evidência parcial (2026-12-06, §18)**: cartão e mensagem de sucesso renderizados a 360 dp/200% nos dois temas, sem corte; botão 296 × 88 dp; menor contraste medido 5,18:1 (claro) e 6,75:1 (escuro); TalkBack 16.0 habilitado, árvore com os 4 nós na ordem visual e exportação concluída pelo cartão. **Pendente**: os anúncios falados não foram exercitados porque o `adb shell input` não é interceptado pela exploração por toque (swipe rolou a lista); revisão falada em aparelho físico. Capturas em `build-logs/t015-t062-a11y-*.png`. **Correção (2026-12-07)**: a mensagem de resultado da exportação não era região viva; o `Text` passou a usar `liveRegion = LiveRegionMode.Polite` (mesmo padrão da busca da ajuda) e `SettingsDiagnosticsWindowTest` ganhou `mensagemDeSucessoERegiaoVivaParaOLeitorDeTela` e `mensagemDeFalhaERegiaoVivaParaOLeitorDeTela`, verificando `SemanticsProperties.LiveRegion` — classe com **11 testes verdes** na suíte instrumentada completa (`build-logs/t015-1636-connected-api36.log`). **Fechamento (2026-12-07)**: o anúncio falado foi capturado do log do TalkBack em VERBOSE (`pref_log_level=2`) durante exportação real em 360 dp/200%: `nodeLiveRegion=1` e `Speaking fragment text="Diagnóstico exportado: 1 evento (1 KB)."` (`build-logs/t015-t062-talkback.log`, §18.4). A navegação usou toques do `adb` com a exploração por toque desligada (`touch_exploration_enabled 0`); o anúncio não depende do modo de entrada. Nome sugerido do arquivo já sem extensão duplicada (`diagnostico-diecast-2026-12-07-005116.json`). Arquivo exportado removido do Downloads. Tarefa concluída
- [X] T063 Rodar `./gradlew :app:lintDebug` e corrigir qualquer aviso novo nos arquivos alterados; **não** adicionar supressão de lint
- [X] T064 Rodar a suíte completa `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest :app:connectedDebugAndroidTest` e registrar contagem/falhas; nenhum teste removido, ignorado ou afrouxado. **Evidência (2026-12-06)**: JVM **573 testes, 0 falhas** (325 em `core:data`, 248 em `app`; eram 566 antes — +5 do `ImportOperationCorrelationTest` e +2 do ajuste de FR-3042); instrumentada no `hotwheels_test` API 36 **378 testes, 0 falhas, 0 erros** em **24m55s** (`build-logs/t015-t064-connected-api36.xml`). Depois do ajuste de FR-3042, foram reexecutados o JVM completo (573) e a classe de UI afetada (9 testes, `build-logs/t015-fr3042-window-api36.xml`); a suíte instrumentada inteira não foi repetida após essa mudança. Nenhum teste foi removido, ignorado ou afrouxado; a única alteração de teste de dispositivo foi a correção de causa do `DiagnosticsExportDeviceTest` (contagem fixa de linhas → metadados + `eventCount` + decodificação de cada evento), registrada em T043. **Revisão (2026-12-07)**: suíte instrumentada completa reexecutada no `hotwheels_test` (API 36) depois do ajuste de FR-3042 e da correção de `liveRegion` — **385 testes, 0 falhas, 0 ignorados** em **22m38s** (`build-logs/t015-1636-connected-api36.log`, `BUILD SUCCESSFUL`); JVM em **583 testes, 0 falhas** (`docs/validacao.md` §19)
- [X] T065 Verificar preservação com `git diff --stat` e `git diff` em `app/src/main/res/xml/`, `app/build.gradle.kts`, `settings.gradle.kts`, `*schemas*`, `AndroidManifest.xml` e `docs/dependencias.md`; confirmar zero mudança de esquema, migração, `applicationId`, `app_name` e permissões, e apenas a exclusão de `diagnostics` nos XMLs. Buscar `INTERNET`, `ACCESS_NETWORK_STATE`, `OkHttp`, `HttpURLConnection` e SDK de crash no código/manifesto e confirmar que nenhuma chamada de rede ou dependência externa entrou (NFR-3007/C11)
- [X] T066 Produzir o relatório de segurança e privacidade em `docs/validacao.md` §15: inventário revisado, sentinelas testadas, resultados RT-04, exclusão do backup, limitações (ANR, falha antes da instalação, persistência no crash) e confirmação de zero envio externo. **Evidência (2026-12-06)**: §15.1–§15.10 com inventário aprovado na T002, tabela de sentinelas e testes (sanitizer 9, logger 6, codec 6, export 5, crash 4, privacidade no aparelho 1), contagens completas (571 JVM + 378 instrumentados), exclusão dos dois backups e pacote manual de T058, permissões do manifesto mesclado de debug/release **sem `INTERNET`/`ACCESS_NETWORK_STATE`** e busca sem OkHttp/`HttpURLConnection`/Crashlytics/Sentry/Firebase. Sete limitações registradas. A pendência então encontrada em FR-3042/C10 (mensagem quando o `deleteDocument` falha) foi corrigida logo depois: nova string, estado `leftoverPossible` e testes JVM/UI (ver T066 e §15.9.5)
- [X] T067 Revisar os critérios de conclusão de `spec.md` §Critérios de conclusão (1–10) e a matriz de rastreabilidade; registrar pendências de medição como pendências, nunca como atendidas. **Evidência (2026-12-06)**: `docs/validacao.md` §16.1 com os 10 critérios e status (1, 2, 4, 6, 7, 8 e 10 atendidos; 3 e 5 parciais; 9 atendido após a decisão do NFR-3002 em §17: meta de 50 ms mantida, sem acréscimo detectável contra APK de controle e contra 2 MB), §16.2 com as 9 linhas da matriz e §16.3 com as pendências restantes (baseline histórico T001, TalkBack T062, SAF real T035, cancelamento do worker e `CreateCatalogEntryViewModel` T045, repetição da suíte instrumentada completa). A medição de §17 gerou `build-logs/t015-t067-nfr3002-startup.txt` e os arquivos de amostras; o APK de controle foi revertido e o normal reinstalado. A prova do custo síncrono (§17.4) instrumentou `DiecastApp.onCreate` com `System.nanoTime()` em build temporário: 20 aberturas, **`install + onStart` mediana 445 µs, média 739 µs, p95 2,2 ms e máximo 2,3 ms** contra o limite de 50 ms; `super.onCreate()` domina o total (mediana 26,7 ms). O patch foi revertido (`DiecastApp.kt` sem diff) e a busca por `NFR3002` no APK final retornou zero; amostras em `build-logs/t015-t067-oncreate-{summary,samples}.txt`. Lint reexecutado: **0 erros e 28 avisos, o mesmo conjunto anterior**, nenhum nos arquivos alterados e nenhuma supressão
- [X] T068 Apresentar o resultado da implementação para revisão final, com arquivos alterados, evidências e limitações; não fazer commit/push sem autorização. **Evidência (2026-12-06)**: revisão final apresentada com os arquivos alterados, as evidências de §14–§16, as pendências de §16.3 e a confirmação de que nada foi commitado ou enviado. Ver T067 para o parecer

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Phase 1 Setup (T001–T003)
        │  T002 é gate de revisão
        ▼
Phase 2 Foundational (T004–T021)  ── bloqueia todas as histórias
        │
        ├──► Phase 3 US1 (T022–T031) ── P1
        ├──► Phase 4 US2 (T032–T043) ── P1
        ├──► Phase 5 US3 (T044–T052) ── P2 (depende de US1? não; usa logger/correlação da Foundation)
        └──► Phase 6 US4 (T053–T058) ── P2 (depende de US1/US2 para gerar eventos e exportar)
                │
                ▼
        Phase 7 Polish (T059–T068)
```

- **US1** e **US2** podem andar em paralelo depois da Foundation, mas o teste independente de US1
  usa a exportação; para o MVP, entregar US1 + US2 juntas.
- **US3** é independente de US1/US2; integra operações e pode começar assim que a Foundation
  estiver pronta. Para demonstrar a correlação de ponta a ponta, precisa de US2 (exportação) ou
  de leitura direta do arquivo nos testes.
- **US4** depende de US1/US2 para gerar volume e exportar no teste de teto; as tarefas de XML de
  backup (T054/T055) são independentes.
- **Polish** depende de todas as histórias que forem entregues.

### User Story Dependencies

| História | Depende de | Pode ser testada sozinha? |
|---|---|---|
| US1 (falha fatal) | Foundation | Sim, com delegado falso e arquivo local |
| US2 (exportação) | Foundation + eventos gerados | Sim, com eventos sintéticos no teste |
| US3 (correlação) | Foundation | Sim, com logger e operações instrumentadas |
| US4 (resiliência) | Foundation; US1/US2 para o cenário completo | Sim para rotação/retenção/backup XML |

### Within Each User Story

- Teste antes da implementação; confirmar a falha esperada.
- Modelo/contrato → implementação → integração → teste de dispositivo → evidência.
- Nenhuma tarefa altera esquema, migração, backup (formato), `applicationId` ou regra de negócio.

---

## Parallel Opportunities

```text
# Foundation, depois de T004–T007:
T008 (sanitizer test)  ─┬─ T009 sanitizer
T010 (codec test)      ─┼─ T011 codec
T012 (logger test)     ─┼─ T013 logger
T014 (storage test)    ─┼─ T015 store
T016 (correlation test)┴─ T017 correlation
T018 repository / T019 DI / T020 remoção podem rodar em paralelo entre si.

# US1:
T022 CrashHandlerTest ─┬─ T023 SessionRecoveryTest ─┬─ T024 device test
                       └─ T025 writer → T026 handler → T027 install → T028 sessão → T029 stop

# US2:
T032 export test ─┬─ T033 viewmodel test ─┬─ T034 UI test
                  ├─ T035 SAF test
                  └─ T036 privacy test
T037 exportTo → T038 repository → T039 VM → T040 UI → T041 strings → T042 eventos

# US3:
T044 correlation test ─┬─ T046 helper
T045 operation test   ─┴─ T047–T050 integrações (arquivos diferentes)

# US4:
T054 XMLs ─┬─ T055 backup exclusion test
T053 volume test ─┬─ T056 medições
T057 API 26/36 ───┴─ T058 pacote manual
```

**Regra de paralelismo**: só marcar `[P]` quando os arquivos forem diferentes e a tarefa não
depender de uma incompleta. Dentro da mesma história, o teste e a implementação do mesmo arquivo
não são paralelos.

---

## Implementation Strategy

### MVP (P1): US1 + US2

1. T001 baseline → T002 aprovação da política → Phase 2 Foundation.
2. US1: handler, escrita síncrona, recuperação de sessão.
3. US2: exportação + cartão em Ajustes.
4. Prova: falha FATAL com correlação, arquivo exportado sem preço/nota, app encerra normalmente.
5. Sem US3/US4, o diagnóstico já atende o critério central de aceite; a correlação fica limitada
   ao crash e a operações ainda não instrumentadas.

### Incremental

- **Depois do MVP**: US3 (correlação nas operações) e US4 (volume/backup) em qualquer ordem.
- **Fechamento**: T059–T068; documentação, lint, suíte e evidências.

### Escopo explicitamente fora

- Correção do AF-14 (exclusão total) — Etapa 3.
- Visualizador de logs, filtro por período, ANR em tempo real, envio remoto, novo módulo,
  nova dependência, nova permissão, nova rota, mudança de esquema/backup/`applicationId`.

---

## Format Validation

Todas as tarefas seguem `- [ ] TNNN [P?] [US?] descrição com caminho`. Tarefas de Setup,
Foundation e Polish não têm rótulo de história; tarefas de US1–US4 têm. Total: **68 tarefas**
(3 Setup, 18 Foundation, 10 US1, 12 US2, 9 US3, 6 US4, 10 Polish).
