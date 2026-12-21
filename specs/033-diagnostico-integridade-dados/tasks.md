---
description: "Task list — Spec 033: Diagnóstico local e integridade dos dados"
---

# Tasks: Diagnóstico local e integridade dos dados (Spec 033)

**Input**: `specs/033-diagnostico-integridade-dados/` — `spec.md`, `plan.md`, `research.md`, `data-model.md`, `contracts/diagnostics-integrity.md`, `contracts/backup-restore-reports.md`, `quickstart.md`

**Prerequisites**: plano aprovado; decisões D1–D3 (spec) e D-01–D-12 (research) aplicadas; testes obrigatórios da spec incluídos nas fases das histórias.

**Organization**: tarefas agrupadas por história de usuário (US1–US4). Testes obrigatórios primeiro (falham antes da implementação).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história dona da tarefa (US1–US4); Setup, Foundational e Polish não têm rótulo
- Todas as tarefas têm caminho de arquivo

## Path Conventions

Projeto Android multi-módulo: `core/domain/src/main/kotlin/...`, `core/data/src/main/kotlin/...`, `app/src/main/java/...`, `app/src/main/res/values/strings.xml`; testes em `core/data/src/test/kotlin/...`, `app/src/test/java/...`, `app/src/androidTest/java/...`; documentos em `docs/manual/...` e `docs/...`.

---

## Phase 1: Setup

**Purpose**: confirmar a linha de base antes de tocar em código.

- [X] T001 [P] Executar a linha de base offline conforme `specs/033-diagnostico-integridade-dados/quickstart.md` (`:core:data:testDebugUnitTest` de diagnóstico/backup e `:app:testDebugUnitTest` de diagnóstico/transferência) e anotar o resultado em `specs/033-diagnostico-integridade-dados/quickstart.md` (nota de execução); nenhum código é alterado.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: base compartilhada por todas as histórias: tabela única do esquema, eventos/campos aditivos de diagnóstico e resumo ampliado.

**⚠️ CRITICAL**: nenhuma história começa antes desta fase.

- [X] T002 [P] Extrair a lista de tabelas de `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt` (`TABLES`, `EXPORT_TABLES`, `MERGE_ORDER`, `PRIMARY_KEYS`, `NATURAL_KEYS`) para `core/data/src/main/kotlin/br/com/diecastcollector/data/db/DatabaseSchema.kt`, incluindo `EXPECTED_VERSION = AppDatabase.VERSION`, e fazer `FileBackupService` e o futuro repositório de integridade usarem a mesma fonte (plano D-03/II.5); sem mudança de comportamento.
- [X] T003 [P] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticEvent.kt`, adicionar apenas `INTEGRITY_CHECK_STARTED`, `INTEGRITY_CHECK_FINISHED`, `INTEGRITY_CHECK_FAILED` (backup e restauração reutilizam eventos existentes com os campos novos); em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticField.kt`, adicionar `RESULT_STATE` (24, `TEXT`), `ISSUE_COUNT` (12, `INTEGER`), `VIOLATION_COUNT` (12, `INTEGER`), `SCHEMA_VERSION` (6, `INTEGER`), `WARNING_COUNT` (12, `INTEGER`), `MISSING_COUNT` (12, `INTEGER`), `ORPHAN_COUNT` (12, `INTEGER`), `VALIDATION_CHECKS` (200, `TEXT`), `ENTITY_COUNTS_BEFORE` (512, `TEXT`), `ENTITY_COUNTS_AFTER` (512, `TEXT`), `MODE` (12, `TEXT`), `PRESERVED` (8, `TEXT`) conforme `specs/033-diagnostico-integridade-dados/data-model.md` §1.2; mapear categoria dos novos eventos em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsLogger.kt` (`DATA`); ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsSanitizerTest.kt` e `DiagnosticsCodecTest.kt` para validar os formatos `check:estado` e `chave:valor` (só chaves fixas, inteiros ≥ 0, dentro do `maxLength`, sem `=`/`;`).
- [X] T004 [P] Ampliar `DiagnosticsSummary` em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsModels.kt` com `newestTimestamp: Instant? = null`, `errorCount: Int = 0` (`ERROR`+`FATAL`), `warningCount: Int = 0` (`WARN`), preenchendo os campos em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsStore.kt` (`summary()`), preservando `eventCount`, `oldestTimestamp`, `totalBytes` e os testes atuais (`core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsStorageTest.kt`).

**Checkpoint**: base compila, testes existentes seguem verdes e os eventos/campos novos podem ser usados pelas histórias.

---

## Phase 3: User Story 1 — Consultar eventos técnicos no app (Priority: P1) 🎯 MVP

**Goal**: tela própria **Diagnóstico e suporte** com resumo, eventos recentes (ordem, filtros, contagem, detalhe, paginação, vazio) e exportação preservada; cartão em Configurações vira atalho mantendo resumo e exportação.

**Independent Test**: abrir a tela pelo cartão, conferir resumo, filtrar por nível/período/categoria, abrir um evento, checar estado vazio, exportar e comparar com a fonte.

### Tests for User Story 1

- [ ] T005 [P] [US1] Ampliar os testes de dados em `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/` (ex.: novo `DiagnosticsListingTest.kt` e ajustes em `DiagnosticsExportTest.kt`): listagem ordenada por data decrescente, filtros de nível (`ALL`, `INFO` = `DEBUG`+`INFO`, `WARN`, `ERROR` = `ERROR`+`FATAL`), período (`ALL`, `TODAY`, `LAST_7_DAYS`, `LAST_30_DAYS`, `CUSTOM`), categoria, `totalFound`, paginação por 100, detalhe por `eventId` (nulo quando expirado), estado vazio, privacidade (sem valores/notas/fotos) e exportação igual à fonte.
- [ ] T006 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/settings/DiagnosticsViewModelTest.kt` cobrindo: resumo com novos campos, estado vazio, filtros e contagem, paginação ("Mostrar mais"), detalhe e fechamento, exportação reutilizando o fluxo SAF atual; ajustar `SettingsDiagnosticsViewModelTest.kt`/`DiagnosticsOperationCorrelationTest.kt` apenas para o novo cartão/rota, sem enfraquecer asserções.
- [ ] T007 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/DiagnosticsScreenTest.kt` (UI Compose): abrir pelo cartão, título "Diagnóstico e suporte", resumo (total/erros/avisos/mais recente/mais antigo), filtros e contagem, lista mais recente → mais antiga, detalhe sem dados sensíveis, estados vazios, paginação, exportação, e caso 360 dp com `fontScale = 2f` sem corte/sobreposição; ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsDiagnosticsWindowTest.kt` para o cartão com atalho.

### Implementation for User Story 1

- [X] T008 [US1] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/diagnostics/DiagnosticsRepository.kt` e modelos de diagnóstico, adicionar os tipos de leitura (`DiagnosticsFilter`, `DiagnosticsPage`, `DiagnosticEventSummary`, `DiagnosticEventDetail`) e os métodos `page(filter, offset, limit)` e `detail(eventId)` em `DefaultDiagnosticsRepository`, executando em `Dispatchers.IO` e reutilizando `DiagnosticsStore.readValidEntries()` (mesma fonte da exportação), com rótulos de campos/eventos derivados no app (FR-001–FR-004, contrato §2); atualizar usos/testes existentes sem quebrar `summary()`/`exportTo()`.
- [X] T009 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/settings/DiagnosticsViewModel.kt` e ampliar `DiagnosticsUiState.kt` com estado da tela (resumo, filtros, lista paginada, `totalFound`, carregando, detalhe, exportação reutilizando `DiagnosticsExportUiResult`, seções expansíveis), aplicando os filtros e recomeçando a paginação ao mudar filtro; carregar fora da thread principal (FR-001–FR-005, FR-021).
- [X] T010 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/settings/DiagnosticsScreen.kt` com `SubscreenTopBar` (título "Diagnóstico e suporte", voltar, `HelpTopBarAction`), `FormColumn` rolável e seções expansíveis de resumo, eventos recentes (filtros de nível/período/categoria com `HorizontalScrollHintBox`, diálogo de período personalizado com `De`/`Até`, contagem, lista, "Mostrar mais", estados vazios) e exportação; folha `ModalBottomSheet` com detalhes do evento (identificador, data/hora, nível, categoria, origem, mensagem técnica, tipo de exceção, campos permitidos; sem stack e sem dados do acervo); strings pt-BR em `app/src/main/res/values/strings.xml` (sem remover as atuais) (FR-001–FR-005, FR-017–FR-019, FR-022, FR-023).
- [X] T011 [US1] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, adicionar `Destination.Diagnostics("settings/diagnostics")` e o composable correspondente; em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` e `SettingsViewModel.kt`, transformar o cartão em "Diagnóstico e suporte" com resumo e "Exportar diagnóstico" preservados e ação de abrir a tela (FR-004, FR-017, plano D-01); textos no `strings.xml`.

**Checkpoint**: US1 funcional e testável isoladamente (MVP): eventos visíveis, filtráveis, detalháveis e exportáveis, sem alterar dados.

---

## Phase 4: User Story 2 — Verificar integridade do banco sob demanda (Priority: P2)

**Goal**: botão "Verificar integridade do banco" somente leitura, resultado consolidado (Íntegro/Atenção/Falha/Não concluído), detalhes técnicos, registro no diagnóstico e consulta do último resultado.

**Independent Test**: tocar no botão com banco íntegro (resultado Íntegro) e, em banco isolado, com inconsistência (Falha) ou fotos ausentes/órfãs (Atenção); conferir dados inalterados e resultado persistido.

### Tests for User Story 2

- [ ] T012 [P] [US2] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/DatabaseIntegrityTest.kt`: matriz de classificação pura (não concluído → `NOT_COMPLETED`; integridade/FK/estrutura/versão → `FAILED`; obrigatórios ok + fotos ausentes/órfãs → `ATTENTION`; tudo ok → `INTACT`), `issueCount`, detalhes limitados; nenhum caso marca íntegro quando verificação obrigatória não terminou (Q3/FR-007).
- [ ] T013 [P] [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityTest.kt` com bancos temporários isolados (nunca o banco real): banco íntegro; tabela obrigatória ausente; versão de esquema diferente; chave estrangeira violada (criada só no banco de teste, com `foreign_keys` desligadas na criação); fotos ausentes/órfãs via `PhotoIntegrityRepository`; falha/banco indisponível → `NOT_COMPLETED`; execuções simultâneas bloqueadas (uma por vez); snapshot das tabelas antes/depois idêntico (somente leitura).
- [ ] T014 [P] [US2] Criar `app/src/test/java/br/com/diecastcollector/feature/settings/DiagnosticsIntegrityViewModelTest.kt` e ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/diagnostics/` para: acionamento único (botão bloqueado durante a execução), atualização do estado e mensagem de erro, registro do evento resumido e derivação de `latestIntegrity` (concluído, falha e `INTEGRITY_CHECK_STARTED` mais recente → interrompido/Não concluído).
- [ ] T015 [P] [US2] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/DiagnosticsScreenTest.kt` para a seção de integridade: botão acessível, indicador "Verificando…", bloqueio de toque duplo, resultado com data/duração/contagem, folha de detalhes técnicos sem dados pessoais, estado vazio e anúncio por região viva.

### Implementation for User Story 2

- [X] T016 [US2] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DatabaseIntegrity.kt` (`IntegrityState`, `IntegrityCheckKind`, `IntegrityIssue`, `IntegrityCheckItem`, `DatabaseIntegrity`, `IntegrityRules.classify`), conforme `data-model.md` §3.1 e Q3: `FAILED` para `integrity_check != "ok"`, violação de FK, estrutura obrigatória ausente ou versão diferente de `AppDatabase.VERSION`; `ATTENTION` para obrigatórios ok com fotos ausentes/órfãs > 0; `NOT_COMPLETED` quando verificação obrigatória não terminou; detalhes sem valores pessoais.
- [X] T017 [US2] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/DatabaseIntegrityRepository.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityRepositoryImpl.kt`: em `Dispatchers.IO`, com `Mutex`, executar `PRAGMA integrity_check` e `PRAGMA foreign_key_check` na conexão do Room (aberta para escrita, sem escrever — mesmo motivo FTS4), comparar versão com `AppDatabase.VERSION`, conferir tabelas de `DatabaseSchema.TABLES`, chamar `PhotoIntegrityRepository.audit()`, montar itens/issues/duração; capturar erro/cancelamento como `NOT_COMPLETED` sem crash; registrar binding em `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt` (FR-006–FR-008, plano D-02/D-03).
- [X] T018 [US2] Registrar o resultado resumido da verificação no diagnóstico: adicionar `OperationKind.INTEGRITY` em `app/src/main/java/br/com/diecastcollector/diagnostic/DiagnosticsOperations.kt` (eventos `INTEGRITY_CHECK_STARTED`/`INTEGRITY_CHECK_FINISHED`/`INTEGRITY_CHECK_FAILED`, categoria `DATA`, origem `CORE_DATA`), com campos `OPERATION=integrity_check`, `STATUS`, `RESULT_STATE`, `ISSUE_COUNT`, `VIOLATION_COUNT`, `SCHEMA_VERSION`, `MISSING_COUNT`, `ORPHAN_COUNT`, `DURATION_MS` (nível `INFO` para Íntegro/Atenção, `WARN` para Falha, `ERROR` para Não concluído); adicionar `latestIntegrity()` em `DiagnosticsRepository`/`DefaultDiagnosticsRepository` (último fim ou `STARTED` mais recente → interrompido); garantir que o registro do evento não altera o resultado exibido (FR-009, contrato §2).
- [X] T019 [US2] Integrar a seção "Integridade do banco" em `app/src/main/java/br/com/diecastcollector/feature/settings/DiagnosticsScreen.kt` e `DiagnosticsViewModel.kt`: botão "Verificar integridade do banco" (≥ 48 dp), indicador de progresso, bloqueio de reexecução, último resultado (estado por texto + ícone, data/hora, duração, quantidade de inconsistências), folha de detalhes com itens, contagem e descrição técnica, estado vazio e ajuda da seção; textos em `app/src/main/res/values/strings.xml`; estados de erro claros em pt-BR (FR-006–FR-009, FR-018, FR-019, FR-023).

**Checkpoint**: US2 funciona isoladamente: verificação sob demanda, somente leitura, com resultado e registro consultável.

---

## Phase 5: User Story 3 — Backup validado antes de concluir (Priority: P3)

**Goal**: criar backup em temporário, validar formato/esquema/estrutura/banco/chaves/contagens da origem/fotos, só então gravar no destino, mostrar resumo da validação, preservar backup anterior em falha e registrar no diagnóstico.

**Independent Test**: gerar backup válido e conferir tabela de validação e "Backup validado"; em teste isolado, provocar contagem divergente, esquema incompatível, arquivo ausente, foto corrompida e falta de espaço; conferir falha sem tocar no backup anterior.

### Tests for User Story 3

- [ ] T020 [P] [US3] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/BackupServiceTest.kt` (e `RarityBackupTest.kt` se necessário): backup válido → `BackupValidation.validated=true` com itens `FORMAT`, `SCHEMA`, `STRUCTURE`, `DATABASE`, `FOREIGN_KEYS`, `COUNTS`, `PHOTOS`; contagem divergente contra a origem → `COUNT_MISMATCH`; esquema incompatível → `NEWER_SCHEMA`; arquivo obrigatório ausente na criação → falha e destino intocado; foto listada com hash/tamanho divergente → falha; foto referenciada ausente na origem → `PHOTOS=WARN` sem falhar; falha de escrita/espaço → `WRITE_FAILED`, temporário removido, backup anterior preservado; `inspect` de backup antigo compatível continua aceito; conferir que o destino SAF/arquivo só é escrito depois da validação.
- [ ] T021 [P] [US3] Ampliar `app/src/test/java/br/com/diecastcollector/feature/transfer/TransferOutputTest.kt`, `TransferWorkerCorrelationTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/feature/transfer/BackupScreenTest.kt`: validação viaja pelos primitivos do WorkManager; evento de backup registra `VALIDATION_CHECKS`, `SCHEMA_VERSION`, `WARNING_COUNT`, `MISSING_COUNT` e `ROW_COUNT`; tela mostra tabela por verificação e "Backup validado" apenas em sucesso; falha mostra motivo, preservação do backup anterior e não mostra sucesso; derivação de `latestBackup` (sucesso e falha), com 360 dp/fonte ampliada.
- [ ] T022 [P] [US3] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/DiagnosticsScreenTest.kt` para a seção "Última operação de backup": data, resultado, verificações, avisos, detalhes, estado vazio e 360 dp/fonte ampliada.

### Implementation for User Story 3

- [X] T023 [P] [US3] Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/backup/BackupService.kt`, adicionar `BackupCheckStatus`, `BackupCheck`, `BackupValidationItem`, `BackupValidation` (`validated` = nenhum item `FAIL`), `ReportEntity` (mapa canônico do `data-model.md` §2: chave camelCase, tabela, rótulo) e o campo `validation: BackupValidation? = null` em `BackupSummary` e `ValidatedBackup`, mantendo `BACKUP_FORMAT_VERSION = 1` e todos os construtores/`BackupFailure` atuais.
- [X] T024 [US3] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`, refatorar `validate()` para montar `BackupValidation` (itens e estados) preservando os mesmos `BackupFailure`/mensagens na primeira falha obrigatória; acrescentar: comparação das contagens declaradas com as contagens esperadas da origem (na criação), exigência das tabelas de `DatabaseSchema.TABLES` na criação e subconjunto compatível para backup antigo, verificação de vínculo `photo.path` × entradas `images/` do manifesto e de `missing_images` (ausente na origem = `WARN`; arquivo listado ausente/divergente = `FAIL`) (FR-010, FR-011, D-05, D-06).
- [X] T025 [US3] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`, alterar `create()` para o fluxo temporário: gerar o ZIP completo em arquivo temporário privado (cache), capturar contagens esperadas da origem no snapshot, validar o pacote gerado com a mesma rotina de `validate`/`inspect`, e só então abrir/copiar para o `OutputStream` do destino; em falha lançar `BackupException` sem escrever no destino; apagar temporários em `finally`; preencher `BackupSummary.validation`; `inspect()` devolve `ValidatedBackup.validation` (FR-010–FR-012, D-05, D-06).
- [X] T026 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferOutput.kt` e `TransferWorker.kt`, transportar e registrar os dados de validação: campos primitivos (checks no formato `chave:estado`, `warningCount`, `missingCount`, `schemaVersion`, resultado), `finish`/`fail` do `OperationKind.BACKUP` com `VALIDATION_CHECKS`, `RESULT_STATE`, `SCHEMA_VERSION`, `WARNING_COUNT`, `MISSING_COUNT` e `ROW_COUNT`; em `DiagnosticsRepository`/`DefaultDiagnosticsRepository` adicionar `latestBackup()` (último `OPERATION_FINISHED` ou `BACKUP_FAILED` com `operation=backup`) (FR-009, FR-012, D-08, D-09).
- [X] T027 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupViewModel.kt` e `BackupScreen.kt`, exibir após criar a tabela de validação (Formato, Esquema, Integridade do banco, Chaves estrangeiras, Contagem de registros, Fotografias, Resultado final "Backup validado") com `OK`/`Aviso`/`Falha` em texto + ícone, avisos de fotos ausentes e mensagem de preservação do backup anterior em falha; em `DiagnosticsScreen.kt` e `DiagnosticsViewModel.kt`, adicionar a seção "Última operação de backup" (data, resultado, verificações, avisos, detalhes) com estado vazio e ajuda da seção; textos em `app/src/main/res/values/strings.xml` (FR-003, FR-012, FR-017, FR-018, contrato backup §4).

**Checkpoint**: US3 conclui só com backup validado e deixa o resultado consultável no diagnóstico.

---

## Phase 6: User Story 4 — Relatório da restauração (Priority: P4)

**Goal**: restauração devolve relatório (modo, versões, contagens antes/depois por entidade, fotos, avisos, resultado), preserva proteções atuais, informa falha/cancelamento e permite consultar a última restauração no diagnóstico.

**Independent Test**: restaurar backup válido por `REPLACE` e por `MERGE`, conferir relatório e tabela antes/depois com o rótulo correto; em teste isolado, provocar falha/cancelamento e conferir preservação; reabrir a tela de diagnóstico e ver a última restauração.

### Tests for User Story 4

- [ ] T028 [P] [US4] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/BackupServiceTest.kt`: `restore(REPLACE)` → `RestoreReport` com "antes" do banco local, "depois" do pacote validado, `restoredPhotos = imageCount`, avisos de fotos ausentes; `restore(MERGE)` → "depois" lido do banco vivo igual ao estado real, inclusões refletidas e exemplares ignorados em avisos, fotos novas contadas; backup antigo compatível restaura; falha no meio aciona rollback e `BackupException` mantendo dados/fotos; cancelamento durante a cópia executa rollback e relança `CancellationException`; contagens "depois" nunca vêm do manifesto no modo `MERGE`.
- [ ] T029 [P] [US4] Ampliar `app/src/test/java/br/com/diecastcollector/feature/transfer/TransferOutputTest.kt`, `TransferWorkerCorrelationTest.kt` e os testes de dados de diagnóstico para: relatório trafega por primitivos do WorkManager; `finish`/`fail`/`cancel` do `RESTORE` registram `MODE`, `RESULT_STATE`, `ENTITY_COUNTS_BEFORE/AFTER`, `PHOTO_COUNT`, `WARNING_COUNT`, `PRESERVED`; derivação de `latestRestore()` para sucesso, falha, cancelada e `RESTORE_STARTED` sem fim → interrompida; nenhum dado pessoal nos campos.
- [ ] T030 [P] [US4] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/transfer/BackupScreenTest.kt` e `DiagnosticsScreenTest.kt`: após `REPLACE` e `MERGE`, relatório com data, versão do backup/esquema, tabela "Entidade | Antes | Depois" e rótulo correto (substituição × inclusão), fotos, avisos e resultado; falha/cancelamento mostra preservação dos dados anteriores e nenhum texto de sucesso; seção "Última restauração" no diagnóstico com estado vazio e interrompido; 360 dp/fonte ampliada sem corte.

### Implementation for User Story 4

- [X] T031 [US4] Em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/backup/BackupService.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`, adicionar `RestoreReport` (`data-model.md` §3.3) e mudar `restore()` para devolvê-lo: ler contagens "antes" do banco vivo antes de restaurar (`ReportEntity`), preencher "depois" por `REPLACE` (contagens do pacote validado) ou `MERGE` (contagens do banco vivo após a transação; ampliar `MergeOutcome` com inclusões por entidade e fotos novas copiadas), avisos técnicos, versões; manter revalidação, cópia de segurança, rollback, fechamento do banco e confirmação; garantir rollback no cancelamento e relançar `CancellationException`; atualizar chamadas existentes em `app/.../TransferWorker.kt` e testes para compilar sem remover verificações (FR-013–FR-015, D-07).
- [X] T032 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferOutput.kt` e `TransferWorker.kt`, transportar o `RestoreReport` em primitivos (modo, `schemaVersion`, `backupCreatedAt`, `beforeCounts`/`afterCounts` em `chave:valor`, fotos, avisos, resultado, `PRESERVED`) e gravar nos eventos de restauração (`finish`/`fail`/`cancel`) os campos do contrato; em falha identificar `PRESERVED=true` quando o rollback foi executado e `false` quando o rollback falhar; registrar `status=cancelled` no cancelamento; em `DiagnosticsRepository`/`DefaultDiagnosticsRepository` adicionar `latestRestore()` (sucesso/cancelada/falha/interrompida) (FR-015, FR-016, D-08, D-09).
- [X] T033 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupViewModel.kt` e `BackupScreen.kt`, substituir/complementar os estados `restored`/`merged` pelo relatório: tabela antes/depois com rótulo de modo, versões, fotos, avisos, resultado final e seção expansível para não alongar a tela; preservar o aviso de reabrir o app e todas as ações/confirmar/cancelar atuais; em falha/cancelamento exibir mensagem clara de cancelada/interrompida e de preservação; textos em `app/src/main/res/values/strings.xml` (FR-013–FR-015, contrato backup §4).
- [X] T034 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/settings/DiagnosticsScreen.kt`, `DiagnosticsViewModel.kt` e `DiagnosticsUiState.kt`, adicionar a seção "Última restauração": data/hora, modo, resultado (incluindo "Interrompida — não foi possível confirmar se os dados anteriores foram preservados"), versão do backup/esquema, contagens antes/depois, fotos, avisos, preservação em falha, detalhes expansíveis, estado vazio quando não há evento e ajuda da seção (FR-014, FR-016, FR-017, FR-018, contrato §4); textos no `strings.xml`.

**Checkpoint**: todas as histórias funcionam de forma independente e integrada; o diagnóstico mostra os últimos resultados de verificação, backup e restauração.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: documentação, acessibilidade, revisão de erros/privacidade, validação no emulador e entrega.

- [X] T035 Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md`: novo capítulo **Diagnóstico e suporte** com `<!-- help tela: settings/diagnostics -->`, seções com títulos/âncoras (resumo, integridade, eventos e filtros, última operação de backup, última restauração, exportação), o que é e o que não é registrado, estados e mensagens; atualizar o capítulo 29 (validação de backup e relatório de restauração) e o capítulo de Ajustes; atualizar `docs/manual/INDICE_FUNCIONALIDADES.md`, `docs/manual/MATRIZ_COBERTURA.md` e `docs/manual/LIMITACOES_DOCUMENTACAO.md` se aplicável; em `AppNavHost.kt`/`DiagnosticsScreen.kt`, ligar os botões de ajuda das seções a `Destination.HelpTopic.routeFor(topicId, sectionId = ...)` quando a âncora existir; visualizar o pacote de ajuda embarcado com `:app:generateManualHelp`; rodar `:app:verifyManualHelp --offline` e `:app:manualRoutes --offline` sem falhas (FR-020, FR-024, D-11).
- [ ] T036 [P] Atualizar a documentação técnica existente em `docs/` relacionada a diagnóstico, backup e restauração e a documentação de testes (novos eventos/campos, verificações de integridade, validação de backup, relatório de restauração, comandos do `quickstart.md`); registrar a mudança no histórico de alterações do manual (`docs/manual/MANUAL_USUARIO_COMPLETO.md`) e em `docs/alterar.txt` (FR-024).
- [ ] T037 Revisar acessibilidade e responsividade em `app/src/main/java/br/com/diecastcollector/feature/settings/DiagnosticsScreen.kt`, `SettingsScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt` e `app/src/main/res/values/strings.xml`: títulos com `semantics { heading() }`, descrição de ícones acionáveis, estado sempre em texto + ícone (não só cor), alvos ≥ 48 dp, regiões vivas para conclusão de verificação/exportação, fonte 200% sem corte, 360 dp/tablet/paisagem sem sobreposição ou rolagem horizontal, insets/navegação; ampliar `app/src/androidTest/java/br/com/diecastcollector/ResponsiveAccessibilityTest.kt` e os testes de janela das telas de diagnóstico/backup (FR-018, FR-019, SC-008, SC-009).
- [ ] T038 Revisar tratamento de erros e privacidade em todo o fluxo: mensagens pt-BR para banco indisponível, falha de verificação, chave estrangeira, esquema incompatível, backup incompleto, contagem divergente, foto ausente, falta de espaço, falha de leitura/gravação, restauração interrompida e exportação; confirmar ausência de valores financeiros, notas, fotos, caminhos/URIs ou conteúdo do acervo em eventos, tela e exportação; conferir estados vazios após retenção de 14 dias; nenhum fechamento inesperado do app; ampliar `app/src/androidTest/java/br/com/diecastcollector/diagnostic/DiagnosticsPrivacyDeviceTest.kt` e `DiagnosticsExportDeviceTest.kt` se necessário (FR-022, FR-023, SC-006, contrato diagnóstico §5, contrato backup §4).
- [X] T039 Executar os cenários de `specs/033-diagnostico-integridade-dados/quickstart.md` no emulador `diecast_test` (tema claro e escuro, 360 dp com fonte 200%, tablet, TalkBack, verificação de integridade, backup válido e falha isolada, restauração `REPLACE`/`MERGE` e falha/cancelamento, consulta do último resultado, exportação, ajuda por seção) e corrigir os achados; anotar o resultado no próprio `quickstart.md` (SC-001–SC-009).
- [X] T040 [P] Executar a suíte final offline (`:core:domain:testDebugUnitTest`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`, testes instrumentados de diagnóstico/backup/`ResponsiveAccessibilityTest`, `:app:verifyManualHelp`), corrigir apenas falhas causadas pela mudança e gerar `app/build/outputs/apk/debug/app-debug.apk` e `app/build/outputs/apk/release/app-release.apk` com `./gradlew :app:assembleDebug :app:assembleRelease --offline`; conferir no diff que `AppDatabase` continua `version = 5` sem migração nova, que não há dependência nova e que nenhuma funcionalidade existente foi removida (SC-007, restrições da Spec).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)** → **Foundational (T002–T004)** → histórias.
- **US1 (T005–T011)**: depende de T002–T004; é o MVP e base de leitura/diagnóstico para as demais. T005–T007 (testes) podem rodar em paralelo; T008 → T009 → T010 → T011 (mesmos arquivos/strings em sequência).
- **US2 (T012–T019)**: depende de T002, T003 e T008 (repositório de diagnóstico); T012–T015 podem rodar em paralelo; T016 → T017 → T018 → T019.
- **US3 (T020–T027)**: depende de T002, T003, T008 e T019 (seção de diagnóstico já criada); T020–T022 em paralelo; T023 → T024 → T025 → T026 → T027.
- **US4 (T028–T034)**: depende de T023–T025 (`BackupValidation`/`create`/`validate`), T026 (transporte de resultados) e T027 (tela de backup); T028–T030 em paralelo; T031 → T032 → T033 → T034.
- **Polish (T035–T040)**: T035–T038 podem rodar em paralelo entre si (arquivos diferentes com cuidado com `strings.xml`/`DiagnosticsScreen.kt`); T039 depende da implementação e dos testes; T040 depende de T039 e de tudo.
- `strings.xml` e `DiagnosticsScreen.kt`/`DiagnosticsViewModel.kt` são tocados por US1–US4 e Polish: evitar edições simultâneas nos mesmos arquivos (marcar apenas tarefas de arquivos realmente distintos como [P]).

### Story Completion Order

```text
T001 → T002–T004 → US1 (MVP) → US2 → US3 → US4 → T035–T040
```

### Parallel Example

```text
T005 core/data testes || T006 app ViewModel testes || T007 UI testes   (mesmo após Foundational)
T012 classificação   || T013 repositório integridade testes || T014 VM testes || T015 UI testes (US2)
T020 BackupService testes || T021 Worker/UI testes || T022 Diagnóstico UI (US3)
T028 RestoreReport testes || T029 Worker/latestRestore testes || T030 UI testes (US4)
T036 docs técnicos || T037 acessibilidade || T038 erros/privacidade
```

---

## Implementation Strategy

1. **MVP (US1)**: tela própria **Diagnóstico e suporte** com resumo, eventos, filtros, detalhes, paginação, vazio e exportação; cartão em Configurações vira atalho. Entrega valor sem tocar em backup nem banco.
2. **Incremento 2 (US2)**: verificação de integridade somente leitura, resultado, detalhes e registro no diagnóstico.
3. **Incremento 3 (US3)**: validação do backup antes de concluir, preservação do backup anterior e seção de último backup.
4. **Incremento 4 (US4)**: relatório de restauração com antes/depois, falha/cancelamento e seção de última restauração.
5. **Finalização (Polish)**: manual/ajuda, documentação, acessibilidade, erros/privacidade, validação no emulador, regressão e APKs.

---

## Format Validation

- Todas as tarefas usam `- [ ]`, ID sequencial `T001`–`T040`, rótulo de história apenas nas fases US1–US4 (`[US1]`–`[US4]`), `[P]` só em arquivos distintos e caminho de arquivo ou documento explícito na descrição.
- Contagem: Setup 1; Foundational 3; US1 7; US2 8; US3 8; US4 7; Polish 6; **total 40 tarefas**.
