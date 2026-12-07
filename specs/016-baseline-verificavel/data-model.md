# Data Model: Baseline verificável

**Feature**: `016-baseline-verificavel` | **Date**: 2026-12-07
**Fontes**: [spec.md](./spec.md) FR-001–FR-018, [research.md](./research.md) R-01–R-12,
[contracts/baseline-report.md](./contracts/baseline-report.md)

Este modelo descreve o **conteúdo do relatório documental**, não tabelas de banco. Nada aqui é
persistido no aplicativo; o único armazenamento versionado é `docs/validacao.md`.

---

## BaselineRun (execução de baseline)

Retrato de uma execução; uma subseção datada em `docs/validacao.md`.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `id` | texto | Sim | `016-<YYYY-MM-DD>-<HHmmss>` (data/hora local com fuso) |
| `measuredCommit` | hash | Sim | `git rev-parse HEAD` antes de escrever o relatório |
| `reportCommit` | hash | Sim quando diferente | Commit que adiciona o relatório; “pendente” até o commit |
| `branch` | texto | Sim | `git branch --show-current` |
| `treeState` | enum | Sim | `LIMPA` ou `SUJA` |
| `dirtyFiles` | lista | Sim quando `SUJA` | Saída de `git status --porcelain`, arquivo por linha |
| `status` | enum | Sim | `PROVISORIO` (árvore suja ou etapa faltando) ou `DEFINITIVO` |
| `timestamp` | data/hora | Sim | ISO-8601 com fuso |
| `environment` | Environment | Sim | Ver abaixo |
| `steps` | lista de StepMeasurement | Sim | Ordem fixa: build, lint, domínio, dados, ui, app |
| `testTotals` | contagem | Sim | Soma de todos os módulos; derivada de `steps` |
| `lintSummary` | contagem | Sim | Erros e avisos; derivada do passo de lint |
| `failures` | lista de TestFailure | Sim (pode ser vazia) | Nomeadas individualmente |
| `lintFindings` | lista de LintFinding | Sim (pode ser vazia) | Comparadas por regra + arquivo |
| `docDivergences` | lista de DocDivergence | Sim (pode ser vazia) | AF-15 |
| `artifacts` | lista de Artifact | Sim | APK + logs |
| `limitations` | lista de texto | Sim | Itens não executados e restrições de comparação |

**Regras de validação**

- `status = DEFINITIVO` exige `treeState = LIMPA` e todos os `steps` com resultado definido;
  `reportCommit` pode ser “pendente” no commit que adiciona o relatório e MUST ser preenchido no
  commit seguinte.
- `status = PROVISORIO` deve declarar o motivo (árvore suja, etapa não executada, interrupção).
- Nenhuma execução anterior pode ser sobrescrita; `id` é único no documento.

---

## Environment (ambiente)

| Campo | Obrigatório | Origem |
|---|---|---|
| `os` | Sim | `uname -srm` |
| `jdkVersion` | Sim | `java -version` com `JAVA_HOME` explícito |
| `gradleVersion` | Sim | `./gradlew --version` |
| `gradleJvm` | Sim | Linha “JVM” de `./gradlew --version` |
| `sdkPath` | Sim | `sdk.dir` de `local.properties` |
| `platforms` | Sim | Diretórios em `<sdk>/platforms` |
| `buildTools` | Sim | Diretórios em `<sdk>/build-tools` |

---

## StepMeasurement (medição de etapa)

| Campo | Tipo | Regra |
|---|---|---|
| `name` | enum | `assembleDebug`, `lintDebug`, `core-domain-test`, `core-data-testDebugUnitTest`, `core-ui-testDebugUnitTest`, `app-testDebugUnitTest` |
| `command` | texto | Comando exato executado |
| `exitCode` | inteiro | Código real; nunca inferido |
| `outcome` | enum | `SUCESSO`, `FALHA`, `SEM_TESTES`, `NAO_EXECUTADA` |
| `durationSeconds` | decimal | Do log/console; informativo |
| `log` | Artifact | Caminho, tamanho e SHA-256 |
| `testCounts` | TestCounts | Somente etapas de teste |
| `notes` | texto | Motivo de `SEM_TESTES`/`NAO_EXECUTADA` |

**Derivação de `outcome`**: `exitCode != 0` → `FALHA`; tarefa de teste sem XML → `SEM_TESTES`;
comando não tentado → `NAO_EXECUTADA` com motivo; caso contrário, `SUCESSO`.

---

## TestCounts (contagens de teste)

| Campo | Regra |
|---|---|
| `executed` | Soma de `tests` dos `<testsuite>` |
| `passed` | `executed − failed − skipped` |
| `failed` | Soma de `failures + errors` |
| `skipped` | Soma de `skipped` |
| `durationSeconds` | Soma de `time` |

Invariantes: `passed + failed + skipped = executed`; `failed ≥ 0`; contagens por módulo somam o
total. Divergência entre console e XML é registrada como problema de reprodutibilidade.

---

## TestFailure (falha nomeada)

| Campo | Tipo | Regra |
|---|---|---|
| `module` | enum | `core:domain`, `core:data`, `core:ui`, `app` |
| `className` | texto | `classname` do `<testcase>` |
| `method` | texto | `name` do `<testcase>` (inclui iteração/parâmetro) |
| `message` | texto | Primeira linha da mensagem de `<failure>`/`<error>` |
| `classification` | enum | `PRE_EXISTENTE_PRESENTE`, `PRE_EXISTENTE_NAO_REPRODUZIDA`, `NOVA` |
| `reference` | texto | Registro de T501 ou `id` do baseline anterior |

**Regra de classificação** (R-09): correspondência por `module + className + method` contra T501 e
o relatório anterior. Falha em T501 e presente agora → `PRE_EXISTENTE_PRESENTE`; em T501 e ausente
agora → `PRE_EXISTENTE_NAO_REPRODUZIDA` (declarada na seção de limitações/observações); sem
correspondência → `NOVA`.

---

## LintFinding (aviso de lint)

| Campo | Tipo | Regra |
|---|---|---|
| `rule` | texto | `id` do `<issue>` |
| `file` | texto | `location/@file` relativo ao repositório |
| `line` | inteiro | Informativo; não entra na comparação |
| `severity` | enum | `Error`, `Warning`, `Information` |
| `message` | texto | Informativo |

**Identidade de comparação**: `(rule, file)`. O relatório registra o conjunto ordenado por
`rule` e `file`, e a diferença para o baseline anterior.

---

## Artifact (evidência)

| Campo | Regra |
|---|---|
| `path` | Caminho relativo ao repositório |
| `bytes` | Tamanho real |
| `sha256` | Hash do arquivo |
| `kind` | `APK`, `LOG_TEST`, `LOG_LINT`, `LOG_BUILD` |

---

## DocDivergence (AF-15)

| Campo | Regra |
|---|---|
| `source` | `README.md` ou `docs/avaliacao-app.md` |
| `claimed` | Números/afirmações como estão no documento |
| `measured` | Números medidos nesta execução |
| `note` | Explicação curta; não corrige o documento (Etapa 8) |

---

## Relações e ciclo de vida

```text
BaselineRun 1 ── * StepMeasurement
BaselineRun 1 ── * TestFailure
BaselineRun 1 ── * LintFinding
BaselineRun 1 ── * Artifact
BaselineRun 1 ── * DocDivergence
StepMeasurement 1 ── 0..1 TestCounts
```

Estados: `PROVISORIO` → (execução limpa completa) → `DEFINITIVO`. Um run provisório nunca é
promovido por edição: exige nova execução. Runs anteriores permanecem imutáveis no documento.

---

## Fora do modelo

- Tabelas, entidades Room, migrações, `applicationId`, backup, permissões.
- Dados do aplicativo, preços, notas, fotos ou conteúdo da coleção.
- Métricas de desempenho ou tamanho de APK de release (não fazem parte da Etapa 0).
