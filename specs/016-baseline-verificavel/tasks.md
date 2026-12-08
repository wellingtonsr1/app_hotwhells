# Tasks: Baseline verificável de build, lint e testes

**Input**: Design documents from `specs/016-baseline-verificavel/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md) (US1–US3), [research.md](./research.md)
(R-01–R-12), [data-model.md](./data-model.md), [contracts/baseline-report.md](./contracts/baseline-report.md)
e [quickstart.md](./quickstart.md)

**Tests**: **nenhuma tarefa de teste automatizado**. A spec declara que a própria etapa é a
verificação (`spec.md` §Testes e verificação); o produto é um relatório documental com evidências.
Nenhum teste existente é alterado, e nenhum teste novo é criado.

**Organização**: tarefas agrupadas por história de usuário. Setup e Foundation são bloqueantes.
A única entrega versionada é uma subseção em `docs/validacao.md`; logs ficam em `build-logs/`
(ignorado pelo Git).

## Format: `[ID] [P?] [Story] Descrição`

- **[P]**: pode rodar em paralelo (arquivo/dado diferente, sem dependência de tarefa incompleta)
- **[Story]**: US1 registrar o estado real · US2 repetir e comparar · US3 não mascarar
- Caminhos completos em cada tarefa

## Path Conventions

- Relatório versionado: `docs/validacao.md`
- Evidências locais: `build-logs/016-<timestamp>-<etapa>.log` (fora do Git)
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- Lint: `app/build/reports/lint-results-debug.xml` (e `.txt`/`.html` para leitura)
- Testes: `app/build/test-results/testDebugUnitTest/`,
  `core/domain/build/test-results/test/`,
  `core/data/build/test-results/testDebugUnitTest/`,
  `core/ui/build/test-results/testDebugUnitTest/`
- Toolchain: `.tools/jdk-17`, `.tools/android-sdk` (via `sdk.dir` em `local.properties`)

> **Ajuste de ambiente, registrado aqui**: `setup-tasks.ps1` é PowerShell e não há `pwsh`/
> `powershell` nesta máquina. A feature foi resolvida por `.specify/feature.json` e o template
> `.specify/templates/tasks-template.md`, como nas specs 013–015. Nenhum arquivo de código foi
> tocado.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: preparar a sessão de medição sem alterar o repositório.

- [X] T001 Confirmar os pré-requisitos em `.tools/jdk-17` e `.tools/android-sdk`: exportar `JAVA_HOME`/`PATH`, rodar `java -version` e conferir `sdk.dir` em `local.properties`; registrar as versões observadas para o relatório
- [X] T002 [P] Confirmar que `git status --porcelain` está vazio e que `build-logs/` continua no `.gitignore`; se houver sujeira, listar os arquivos e marcar o baseline como `PROVISORIO` desde o início

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: capturar o contexto que o relatório exige antes de qualquer medição.

**⚠️ CRITICAL**: nenhuma história começa sem estes dados.

- [X] T003 Capturar e guardar os metadados do repositório e do ambiente: `git rev-parse HEAD`, `git branch --show-current`, `git status --porcelain`, `date -Iseconds`, `uname -srm`, `./gradlew --version`, plataformas e build-tools de `.tools/android-sdk`, conforme R-07
- [X] T004 [P] Extrair de `README.md` e `docs/avaliacao-app.md` os números/afirmações atuais (118 unitários, 32 instrumentados, 6 avisos; achados da avaliação) para a tabela de divergência AF-15, sem editá-los
- [X] T005 Limpar saídas antigas antes de medir: `app/build/test-results/testDebugUnitTest/`, `app/build/reports/lint-results-debug.*`, `core/domain/build/test-results/test/`, `core/data/build/test-results/testDebugUnitTest/` e `core/ui/build/test-results/testDebugUnitTest/` (R-03)

**Checkpoint**: metadados, afirmações documentais e saídas limpas prontos.

---

## Phase 3: User Story 1 - Registrar o estado real (Priority: P1) 🎯 MVP

**Goal**: obter o retrato completo de build, lint e testes, com cada falha nomeada e cada artefato
com hash, registrado em `docs/validacao.md` conforme o contrato.

**Independent Test**: executar T006–T018 em uma árvore limpa e conferir que o relatório contém
todos os campos, que as contagens fecham e que cada falha aparece com módulo, classe e método.

### Implementation for User Story 1

- [X] T006 [US1] Executar `./gradlew :app:assembleDebug` com log em `build-logs/016-<ts>-assembleDebug.log` e registrar `exitCode`, duração e o APK em `app/build/outputs/apk/debug/app-debug.apk`
- [X] T007 [US1] Executar `./gradlew :app:lintDebug` com log em `build-logs/016-<ts>-lintDebug.log` e registrar `exitCode` e a existência de `app/build/reports/lint-results-debug.xml`; ausência do XML não significa zero
- [X] T008 [US1] Executar `./gradlew :core:domain:test` com log em `build-logs/016-<ts>-core-domain-test.log` e registrar `exitCode`; com `exitCode == 0` e sem `core/domain/build/test-results/test/TEST-*.xml`, registrar `SEM_TESTES`; com `exitCode != 0`, registrar `FALHA` mesmo sem XML
- [X] T009 [US1] Executar `./gradlew :core:data:testDebugUnitTest` com log em `build-logs/016-<ts>-core-data-test.log` e registrar `exitCode` e os XMLs em `core/data/build/test-results/testDebugUnitTest/`
- [X] T010 [US1] Executar `./gradlew :core:ui:testDebugUnitTest` com log em `build-logs/016-<ts>-core-ui-test.log` e registrar `exitCode`; com `exitCode == 0` e sem XML, registrar `SEM_TESTES`; com `exitCode != 0`, registrar `FALHA` mesmo sem XML
- [X] T011 [US1] Executar `./gradlew :app:testDebugUnitTest` com log em `build-logs/016-<ts>-app-test.log` e registrar `exitCode` e os XMLs em `app/build/test-results/testDebugUnitTest/`
- [X] T012 [US1] Extrair as contagens por módulo (`executed`, `passed`, `failed`, `skipped`, duração) dos XMLs JUnit de T008–T011 e conferir a invariante `passed + failed + skipped = executed`, conforme R-04; se um módulo falhou antes de gerar XML, registrar `contagens não disponíveis` com o `exitCode` da etapa, sem somar zero nem inferir aprovação
- [X] T013 [US1] Extrair cada falha por módulo, `classname` e `name` (iteração incluída), com a primeira linha da mensagem, a partir de `<failure>`/`<error>` dos XMLs, conforme R-05
- [X] T014 [US1] Extrair de `app/build/reports/lint-results-debug.xml` os totais de erros/avisos e o conjunto `(rule, file)`, com linha apenas informativa, conforme R-06; se `app/build/reports/lint-results-debug.xml` não existir, registrar `lint não disponível` com o `exitCode` de T007, sem registrar 0 erros/0 avisos
- [X] T015 [US1] Classificar cada falha como `PRE_EXISTENTE_PRESENTE`, `PRE_EXISTENTE_NAO_REPRODUZIDA` ou `NOVA`, comparando com T501 (3 × `DataControlRepositoryTest`, 1 × `RestorePerformanceTest`) e, se existir, com o baseline anterior, conforme R-09
- [X] T016 [US1] Calcular caminho relativo, bytes e SHA-256 de `app/build/outputs/apk/debug/app-debug.apk` e de cada log `build-logs/016-<ts>-*.log`, conforme R-08
- [X] T017 [US1] Escrever a subseção datada em `docs/validacao.md` seguindo a ordem e as seções de `specs/016-baseline-verificavel/contracts/baseline-report.md`, incluindo ambiente, etapas, testes, lint, falhas, divergência AF-15, artefatos e limitações; incluir as limitações de comparabilidade de FR-016 (instrumentados e aparelho fora do escopo, durações locais não são metas, ambientes diferentes não são comparáveis)
- [X] T018 [US1] Validar a subseção contra `contracts/baseline-report.md` §4: seções obrigatórias presentes, `exitCode`/`outcome` coerentes, contagens fechando, falhas nomeadas e `status` `PROVISORIO` ou `DEFINITIVO` justificado; conferir que a seção de limitações cobre FR-016; confirmar que T006–T011 foram tentados na mesma execução (início/fim no relatório) e que nenhuma etapa foi retomada de execução anterior. **Evidência (2026-12-07)**: subseção `Baseline da Etapa 0 — 2026-12-07 02:06` em `docs/validacao.md`, commit medido `0cfd1fa`, **665 testes / 664 aprovados / 1 falha nova** (`ManualStampTest`), core:ui `SEM_TESTES`, lint 0 erros/28 avisos, 7 artefatos com hash; T501 não reproduzida

**Checkpoint**: US1 entregue — o relatório prova o estado atual e serve de “antes”.

---

## Phase 4: User Story 2 - Repetir e comparar (Priority: P2)

**Goal**: provar que o procedimento é reexecutável e que duas execuções no mesmo commit produzem
as mesmas contagens e o mesmo conjunto de avisos.

**Independent Test**: repetir T006–T016 no mesmo commit, comparar com a subseção anterior e
verificar zero divergência de contagens; depois provocar uma falha controlada em cópia descartável
e confirmar que a classificação é `NOVA`.

### Implementation for User Story 2

- [X] T019 [US2] Repetir T005–T016 no mesmo commit e ambiente, com um `<ts>` novo, gerando logs e uma segunda subseção provisória em `docs/validacao.md`
- [X] T020 [US2] Comparar as duas execuções: contagens por módulo, conjunto de falhas por `module + className + method` e conjunto de lint por `(rule, file)`; registrar `zero divergência` ou o problema de reprodutibilidade em `docs/validacao.md`, sem normalizar. **Evidência (2026-12-07)**: execuções `…020547` e `…021618` com 665 testes/1 falha e lint 0/28 (16 pares) idênticos; APK com mesmo SHA-256. Ver `docs/validacao.md` §«Comparação entre execuções (T020)»
- [X] T021 [US2] Criar um worktree descartável com `git worktree add /tmp/016-t021 HEAD` (sem `build/` nem `.tools/`), reutilizar `JAVA_HOME` do repositório original e apontar o SDK criando `local.properties` com o mesmo `sdk.dir`; alterar uma classe de teste para falhar, executar apenas essa classe, classificar como `NOVA`, registrar a conferência em `docs/validacao.md`; remover com `git worktree remove --force /tmp/016-t021` e não commitar a alteração. **Evidência (2026-12-07)**: `PhotoEditTest > edicao padrao e neutra` alterado falhou no worktree e foi classificado como `NOVA`; worktree removido; log em `build-logs/016-t021-worktree.log`

**Checkpoint**: US2 entregue — o “depois” é comparável sem reconstrução manual.

---

## Phase 5: User Story 3 - Não mascarar nem afrouxar (Priority: P3)

**Goal**: garantir que o relatório não esconde falha, etapa não executada ou supressão.

**Independent Test**: inspecionar o diff do baseline e o relatório e confirmar que não há código,
teste ignorado, lint suprimido ou etapa registrada como verde sem execução.

### Implementation for User Story 3

- [X] T022 [P] [US3] Auditar `git status --short`, `git ls-files --others --exclude-standard`, `git diff --stat` e `git diff` do baseline: apenas `docs/validacao.md` e artefatos de `specs/016-baseline-verificavel/` podem aparecer; nenhum arquivo de código, teste, build, dependência ou configuração pode ter mudado (FR-014)
- [X] T023 [P] [US3] Auditar a subseção em `docs/validacao.md`: toda etapa `NAO_EXECUTADA`/`SEM_TESTES` tem motivo; toda falha tem módulo/classe/método; nenhuma falha aparece apenas como número agregado; as 4 de T501 têm estado declarado (FR-007–FR-009, SC-002, SC-007)
- [X] T024 [P] [US3] Auditar repetição em `docs/validacao.md` e nos logs de `build-logs/`: nenhum retry automático foi usado; se houve teste instável, os dois resultados estão registrados e o teste não foi apresentado como verde (FR-018)
- [X] T025 [US3] Revisar a subseção de `docs/validacao.md` contra todos os critérios de validade de `specs/016-baseline-verificavel/contracts/baseline-report.md` §4 e corrigir apenas a documentação, nunca números, testes ou lint

**Checkpoint**: US3 entregue — o baseline é honesto e rastreável.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: fechar o procedimento, commitar somente documentação e preparar a Etapa 1.

- [X] T026 [P] Reconciliar `quickstart.md` com a execução real: corrigir comando, caminho ou nome de saída que tenha divergido; não alterar o contrato nem afrouxar verificações
- [X] T027 Commitar a subseção em `docs/validacao.md` e os artefatos de `specs/016-baseline-verificavel/` (somente documentação) como commit A, com `reportCommit: pendente`; criar o commit B apenas registrando o hash de A em `reportCommit` e a data, sem outros arquivos (FR-002; evita autorreferência de hash)
- [X] T028 Confirmar que `docs/dependencias.md`, `settings.gradle.kts`, `app/build.gradle.kts`, `AndroidManifest.xml` e `core/*/build.gradle.kts` não têm diff, e que nenhuma dependência nova entrou (R.5)
- [X] T029 Reexecutar os critérios de aceite do `quickstart.md` §11 sobre a versão commitada e registrar a data da conferência. **Evidência (2026-12-07)**: commit A `458b182`, commit B `3c3a964`; 2 subseções completas, 665 = 664 + 1 + 0, lint 0/28 (16 pares), 12 logs + APK com hash conferido, diff de A só em `docs/validacao.md` e `specs/016-baseline-verificavel/`, árvore limpa na medição
- [X] T030 Apresentar o fechamento da Etapa 0 para revisão, referenciando `docs/validacao.md`: caminho da subseção, contagens, falhas nomeadas, hashes dos artefatos, divergência AF-15, limitações e confirmação de que nenhum código/teste/lint foi alterado

- [X] T031 Criar a spec `specs/017-restauracao-integridade/spec.md` alinhando AF-04, AF-05, AF-13 e AF-14, decisão de produto sobre `allowBackup`, textos de restauração e concorrência; testes de restauração e concorrência; Fora de escopo: não alterar backup automático nem migração de esquema.

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Phase 1 Setup (T001–T002)
        │
        ▼
Phase 2 Foundation (T003–T005)  ── bloqueia todas as histórias
        │
        ├──► Phase 3 US1 (T006–T018) ── P1 / MVP
        │        │
        │        ├──► Phase 4 US2 (T019–T021) ── P2, precisa do relatório de US1
        │        └──► Phase 5 US3 (T022–T025) ── P2, precisa do relatório de US1
        │
        ▼
Phase 6 Polish (T026–T030) ── depois de US1 + US2 + US3
```

### User Story Dependencies

| História | Depende de | Pode ser testada sozinha? |
|---|---|---|
| US1 (registrar) | Foundation | Sim: uma execução limpa gera o relatório completo |
| US2 (repetir) | US1 | Sim: segunda execução + comparação com a subseção de US1 |
| US3 (não mascarar) | US1 | Sim: auditoria do relatório e do diff, sem depender de US2 |

### Within Each User Story

- US1: medir cada etapa antes de extrair; extrair antes de escrever; escrever antes de validar.
- US2: repetir a medição antes de comparar; comparar antes do teste em cópia descartável.
- US3: auditar diff e conteúdo em paralelo; validar o contrato depois das auditorias.
- Polish: reconciliar quickstart antes de commitar; commitar antes de conferir a versão final.

---

## Parallel Opportunities

```text
# Setup:
T001 (toolchain)  ─┬─ T002 (árvore/build-logs)
                   └─ T004 (afirmações README/avaliação)

# US3 (somente leitura, arquivos/dados diferentes):
T022 (diff)  ─┬─ T023 (conteúdo)  ─┬─ T024 (retry)
              └────────────────────┴─ T025 (contrato) depois

# Polish:
T026 (quickstart)  ─┬─ T028 (preservação de build/dependências)
                    └─ T027/T029/T030 em sequência
```

**Regra de paralelismo**: não rodar duas invocações Gradle ao mesmo tempo (disputa de lock/daemon);
medições são sequenciais. [P] vale para leituras e auditorias independentes.

---

## Implementation Strategy

### MVP (P1): US1

1. T001–T002 (sessão pronta) → T003–T005 (contexto e saídas limpas).
2. T006–T011 (seis medições) → T012–T016 (contagens, falhas, lint, hashes).
3. T017–T018 (relatório + validação).
4. Sem US2/US3, já existe o “antes” completo, com falhas nomeadas; US2/US3 provam repetibilidade
   e honestidade antes de usar o baseline nas etapas seguintes.

### Incremental

- **Depois do MVP**: US2 (repetir/comparar) e US3 (auditorias) em qualquer ordem.
- **Fechamento**: Polish T026–T030; commits somente documentais e handoff para a Etapa 1.

### Escopo explicitamente fora

- Corrigir qualquer falha (inclusive T501), atualizar README/avaliação/status de specs (Etapa 8),
  criar CI ou script novo, medir desempenho/memória/instrumentados, alterar esquema, backup,
  `applicationId`, permissões ou comportamento do app.

---

## Format Validation

Todas as tarefas seguem `- [ ] TNNN [P?] [US?] descrição com caminho`. Total: **30 tarefas**
(2 Setup, 3 Foundation, 13 US1, 3 US2, 4 US3, 5 Polish). Nenhuma tarefa de teste automatizado,
por decisão registrada em `spec.md` §Testes e verificação.
