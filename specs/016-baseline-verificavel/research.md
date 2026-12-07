# Research: Baseline verificável de build, lint e testes

**Feature**: `016-baseline-verificavel` | **Date**: 2026-12-07
**Input**: [spec.md](./spec.md) e [plan.md](./plan.md)

Todas as decisões abaixo foram tomadas com evidência do repositório e do ambiente atual. Não resta
ponto em aberto para a fase de pesquisa.

---

## R-01 — JDK 17 obrigatório, registrado no relatório

**Decision**: Executar todas as medições com `JAVA_HOME=<repo>/.tools/jdk-17` e `PATH` prefixado;
registrar a saída de `java -version` (Temurin 17.0.21.1 neste ambiente).

**Rationale**: o `java` padrão é 11.0.33.1 e o build falha na configuração com
“Dependency requires at least JVM runtime version 17” (observado em 2026-12-07). Registrar a
versão evita comparar baselines gerados com JVM diferente.

**Alternatives considered**: usar o JDK do Android Studio (não existe nesta máquina);
`org.gradle.java.home` no `gradle.properties` (mudaria configuração do build, proibido por FR-014).

---

## R-02 — Invocações Gradle separadas, com código de saída próprio

**Decision**: rodar seis comandos independentes, cada um com log e código de saída:

1. `:app:assembleDebug`
2. `:app:lintDebug`
3. `:core:domain:test`
4. `:core:data:testDebugUnitTest`
5. `:core:ui:testDebugUnitTest`
6. `:app:testDebugUnitTest`

**Rationale**: uma única invocação para na primeira falha e esconde o estado das demais. Com
invocações separadas, cada etapa tem resultado inequívoco (FR-009, FR-017) e o relatório pode
registrar build vermelho e testes verdes, por exemplo.

**Alternatives considered**: `./gradlew ... --continue` (mistura resultados no mesmo código de
saída); uma tarefa agregadora nova (mudaria build, proibido).

---

## R-03 — Limpar saídas antigas antes de medir

**Decision**: antes das medições, remover:

```text
app/build/test-results/testDebugUnitTest/
app/build/reports/lint-results-debug.*
core/domain/build/test-results/test/
core/data/build/test-results/testDebugUnitTest/
core/ui/build/test-results/testDebugUnitTest/
```

**Rationale**: tarefas `UP-TO-DATE` não reescrevem os XMLs; sem limpar, o relatório pode ler um
resultado antigo e atribuí-lo ao commit atual. Limpar é mais barato que `--rerun-tasks` e não
altera o build.

**Alternatives considered**: `--rerun-tasks` (recompila tudo, ~4 min extras por execução);
`clean` completo (apaga também o APK e caches úteis, sem ganho de fidelidade).

---

## R-04 — Contagens de teste a partir dos XMLs JUnit

**Decision**: somar, por módulo/tarefa, os atributos `tests`, `skipped`, `failures` e `errors` e o
atributo `time` de cada `<testsuite>` em
`<module>/build/test-results/<task>/TEST-*.xml`. Contagens derivadas: executados = `tests`,
aprovados = `tests − failures − errors − skipped`, falhos = `failures + errors`, ignorados =
`skipped`.

**Rationale**: é a fonte que o Gradle produz, independente do formato do console, e cobre testes
parametrizados. O manifesto `testDebugUnitTest` tem um XML por classe.

**Alternatives considered**: contar linhas do console (não imprime totais em verde); API do Gradle
(exigiria init script novo, artefato de código).

---

## R-05 — Identidade de falha por módulo + classe + método + iteração

**Decision**: cada falha é registrada por módulo, `classname`, `name` do `<testcase>` e mensagem de
`<failure>`/`<error>`. O `name` já inclui o índice do parâmetro (por exemplo `caso[2]`), o que
distingue iterações.

**Rationale**: atende FR-007 e a clarificação de 2026-12-07; duas iterações que falham são duas
falhas. A mensagem é contexto, não identidade (mudar o texto não cria falha nova).

**Alternatives considered**: agrupar por método (perderia iterações); usar a mensagem como
identidade (instável).

---

## R-06 — Lint por regra + arquivo, linha informativa

**Decision**: ler `app/build/reports/lint-results-debug.xml`; registrar total de erros e avisos,
e cada `<issue>` por `id` + `location/@file`; `line`, `message` e `severity` são informativos.
Comparação entre execuções usa o conjunto de `(id, file)`.

**Rationale**: atende FR-005 e a clarificação; mover código não gera divergência falsa. O relatório
`.txt`/`.html` fica como leitura humana, mas a fonte é o XML.

**Alternatives considered**: comparar tudo (linha e mensagem) — qualquer refatoração pareceria
aviso novo; contar só o total — impediria detectar troca de avisos.

---

## R-07 — Captura de repositório e ambiente

**Decision**: registrar:

- `git rev-parse HEAD`, `git branch --show-current`, `git status --porcelain` (lista de sujeira);
- `date -Iseconds` (com fuso);
- `uname -srm`;
- `java -version` (com `JAVA_HOME` explícito);
- `./gradlew --version` (Gradle e JVM usados);
- caminho do SDK (`sdk.dir` em `local.properties`), plataformas e build-tools instaladas;
- hash do commit que adiciona o relatório, quando diferente do HEAD medido.

**Rationale**: FR-002/FR-003 e a clarificação dos dois hashes. A árvore suja é registrada, e o
relatório é marcado provisório; o definitivo exige execução limpa.

**Alternatives considered**: guardar só a data (perde rastreabilidade); assumir o commit do
relatório como medido (incorreto: a documentação foi escrita depois).

---

## R-08 — Artefatos e hashes

**Decision**: para o APK de debug e cada log, registrar caminho relativo, tamanho em bytes e
SHA-256 (`sha256sum`). Logs em `build-logs/016-<timestamp>-<etapa>.log`.

**Rationale**: FR-010 e a conclusão de Etapa 0 (“hashes”). `build-logs/` é ignorado pelo Git, então
o relatório versionado carrega o hash e o quickstart permite regenerar o log.

**Alternatives considered**: commitar logs (ruído e risco de dados); guardar só o texto do console
(sem artefato verificável).

---

## R-09 — Classificação de falhas sem retry

**Decision**: comparar cada falha com:

1. o registro de T501 (27/11): 3 × `DataControlRepositoryTest` e 1 × `RestorePerformanceTest`;
2. o relatório de baseline anterior, quando existir.

Classificações: **pré-existente ainda presente**, **pré-existente não reproduzida**, **nova**.
Nenhuma repetição automática; uma segunda execução explícita registra ambos os resultados e marca
instabilidade.

**Rationale**: FR-008, FR-018 e SC-007. Retry automático mascararia a instabilidade e violaria
III.11.

**Alternatives considered**: repetir até passar (proibido); considerar T501 como “esperado” e não
reportar (esconderia regressão).

---

## R-10 — Estrutura do relatório

**Decision**: uma subseção datada por execução em `docs/validacao.md`, com ordem fixa: cabeçalho
(commit/branch/árvore/data), ambiente, tabela de etapas, tabela de testes por módulo, tabela de
lint, falhas nomeadas, divergência AF-15, artefatos com hash, limitações. Contrato detalhado em
[contracts/baseline-report.md](./contracts/baseline-report.md).

**Rationale**: FR-001/FR-011/FR-012 e a clarificação de histórico. Ordem e vocabulário estáveis
permitem comparação textual e por tabela entre execuções.

**Alternatives considered**: seção viva única (perde o “antes”); arquivo por execução (fragmenta a
documentação de validação já existente).

---

## R-11 — Sem script novo; comandos documentados

**Decision**: documentar comandos exatos no [quickstart.md](./quickstart.md), incluindo os trechos
de extração com `python3`/`xmllint` executados inline. Não criar script, tarefa Gradle ou arquivo
de build.

**Rationale**: FR-014 e FR-011. Ferramentas já existem no ambiente (Python 3.10, xmllint,
sha256sum, awk); um script versionado seria artefato de código que o baseline não deve adicionar.
Se o ambiente não tiver a ferramenta, o comando alternativo com `awk`/`grep` está no quickstart.

**Alternatives considered**: script `tools/baseline.sh` (mais cómodo, mas amplia o escopo e o
commit além de documentação); plugin Gradle (muda build).

---

## R-12 — Divergência AF-15

**Decision**: tabela “declarado × medido” com `README.md` (118 unitários / 32 instrumentados /
6 avisos) e `docs/avaliacao-app.md` (12 achados, vários já corrigidos) contra os números medidos;
registrar a data e a fonte de cada número. Não editar esses documentos nesta etapa.

**Rationale**: FR-013 e o problema declarado da etapa; a correção editorial é da Etapa 8.

**Alternatives considered**: corrigir o README agora (escopo da Etapa 8, mudaria mais um documento
sem medição das etapas seguintes).

---

## Ambiente observado em 2026-12-07

| Item | Valor |
|---|---|
| SO | Linux (Pop!_OS), `uname` registrado na execução |
| JDK padrão | OpenJDK 11.0.33.1 (não serve para o build) |
| JDK do baseline | Temurin 17.0.21.1 em `.tools/jdk-17` |
| Gradle | 8.11.1 (wrapper) |
| Android SDK | `.tools/android-sdk` (`sdk.dir`), plataformas 26 e 36, build-tools 36.0.0 |
| Ferramentas | `python3` 3.10.12, `xmllint`, `sha256sum`, `awk`, `sed` |
| Saídas | `app/build/test-results/testDebugUnitTest/`, `app/build/reports/lint-results-debug.xml`, `core/*/build/test-results/` |

Esses valores são o ponto de partida esperado; a execução real deve recapturá-los, não copiá-los.
