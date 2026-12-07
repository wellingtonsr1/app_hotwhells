# Quickstart: Baseline verificável (Etapa 0)

**Feature**: `016-baseline-verificavel` | **Data**: 2026-12-07
**Contrato do relatório**: [contracts/baseline-report.md](./contracts/baseline-report.md)
**Modelo**: [data-model.md](./data-model.md)

Este guia produz e valida uma execução de baseline. Nada aqui altera código, testes, build ou
dependências. O resultado versionado é uma subseção nova em `docs/validacao.md`; os logs ficam em
`build-logs/` (ignorado pelo Git).

---

## 1. Pré-requisitos

- Estação Linux com o repositório clonado.
- **JDK 17** (neste ambiente, `.tools/jdk-17`).
- Android SDK 36 e build-tools 36.0.0 (neste ambiente, `.tools/android-sdk` via `local.properties`).
- Ferramentas já instaladas: `git`, `java`, `python3`, `sha256sum`, `awk`, `sed` (e `xmllint` como
  alternativa).
- Árvore de trabalho limpa para um baseline **definitivo** (`git status --porcelain` vazio).

## 2. Preparar o ambiente

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export PATH="$JAVA_HOME/bin:$PATH"
java -version
./gradlew --version
```

O `java` padrão deste ambiente é 11 e o build falha na configuração com “Dependency requires at
least JVM runtime version 17”; por isso o `JAVA_HOME` explícito é obrigatório.

## 3. Registrar repositório e ambiente

```bash
TS=$(date +%Y%m%d-%H%M%S)
git rev-parse HEAD
git branch --show-current
git status --porcelain
date -Iseconds
uname -srm
./gradlew --version
grep '^sdk.dir=' local.properties
ls "$(grep '^sdk.dir=' local.properties | cut -d= -f2)/platforms"
ls "$(grep '^sdk.dir=' local.properties | cut -d= -f2)/build-tools"
```

Se `git status --porcelain` não estiver vazio, o relatório será **PROVISORIO**: liste os arquivos e
só aceite o baseline como definitivo depois de uma execução com árvore limpa.

## 4. Limpar saídas antigas (evita ler resultado obsoleto)

```bash
rm -rf app/build/test-results/testDebugUnitTest \
       app/build/reports/lint-results-debug.html \
       app/build/reports/lint-results-debug.txt \
       app/build/reports/lint-results-debug.xml \
       core/domain/build/test-results/test \
       core/data/build/test-results/testDebugUnitTest \
       core/ui/build/test-results/testDebugUnitTest
```

Tarefas `UP-TO-DATE` não reescrevem XML; sem limpar, o relatório pode atribuir um resultado antigo
ao commit atual.

## 5. Executar cada etapa, com log e código de saída

Uma invocação por etapa, para que uma falha não esconda as demais:

```bash
./gradlew :app:assembleDebug       > "build-logs/016-$TS-assembleDebug.log" 2>&1; echo "assembleDebug=$?"
./gradlew :app:lintDebug           > "build-logs/016-$TS-lintDebug.log" 2>&1;      echo "lintDebug=$?"
./gradlew :core:domain:test        > "build-logs/016-$TS-core-domain-test.log" 2>&1; echo "core-domain=$?"
./gradlew :core:data:testDebugUnitTest > "build-logs/016-$TS-core-data-test.log" 2>&1; echo "core-data=$?"
./gradlew :core:ui:testDebugUnitTest   > "build-logs/016-$TS-core-ui-test.log" 2>&1;   echo "core-ui=$?"
./gradlew :app:testDebugUnitTest       > "build-logs/016-$TS-app-test.log" 2>&1;      echo "app-test=$?"
```

Regras:

- `exitCode != 0` → `FALHA` naquela etapa; as seguintes ainda são executadas.
- Tarefa de teste sem `TEST-*.xml` e com `exitCode == 0` → `SEM_TESTES` (ex.: módulo `core:ui` sem
  testes), distinto de `NAO_EXECUTADA`; se `exitCode != 0`, registrar `FALHA` mesmo sem XML.
- Para uma execução **fresca**, acrescente `--no-build-cache` às tarefas de teste: sem isso o Gradle
  pode restaurar resultados em cache (observado em `core:data` na primeira execução) e as durações
  deixam de refletir uma execução real, embora as contagens continuem válidas.
- Não repetir automaticamente um teste que falhou. Se for necessário investigar instabilidade,
  faça uma **segunda execução explícita** e registre os dois resultados.

## 6. Extrair contagens de teste

```bash
python3 - <<'PY'
import glob, os, xml.etree.ElementTree as ET
mods = [
    ("core:domain", "core/domain/build/test-results/test"),
    ("core:data", "core/data/build/test-results/testDebugUnitTest"),
    ("core:ui", "core/ui/build/test-results/testDebugUnitTest"),
    ("app", "app/build/test-results/testDebugUnitTest"),
]
tot = {"executed": 0, "failed": 0, "skipped": 0}
for mod, d in mods:
    files = sorted(glob.glob(os.path.join(d, "TEST-*.xml")))
    e = f = s = 0
    for fp in files:
        root = ET.parse(fp).getroot()
        suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
        for ts in suites:
            e += int(ts.get("tests", 0))
            f += int(ts.get("failures", 0)) + int(ts.get("errors", 0))
            s += int(ts.get("skipped", 0))
    print(f"{mod}\tclasses={len(files)}\texecuted={e}\tpassed={e-f-s}\tfailed={f}\tskipped={s}")
    tot["executed"] += e; tot["failed"] += f; tot["skipped"] += s
print("TOTAL", tot)
PY
```

Conferência: `passed + failed + skipped = executed` e o total é a soma dos módulos.

## 7. Nomear cada falha

```bash
python3 - <<'PY'
import glob, os, xml.etree.ElementTree as ET
mods = [
    ("core:domain", "core/domain/build/test-results/test"),
    ("core:data", "core/data/build/test-results/testDebugUnitTest"),
    ("core:ui", "core/ui/build/test-results/testDebugUnitTest"),
    ("app", "app/build/test-results/testDebugUnitTest"),
]
for mod, d in mods:
    for fp in sorted(glob.glob(os.path.join(d, "TEST-*.xml"))):
        root = ET.parse(fp).getroot()
        suites = [root] if root.tag == "testsuite" else root.findall("testsuite")
        for ts in suites:
            for tc in ts.findall("testcase"):
                for kind in ("failure", "error"):
                    node = tc.find(kind)
                    if node is not None:
                        text = (node.get("message") or (node.text or "")).strip()
                        msg = text.splitlines()[0] if text else ""
                        print(f"{mod}\t{tc.get('classname')}\t{tc.get('name')}\t{msg}")
PY
```

Cada linha vira uma entrada na tabela de falhas. O `name` inclui a iteração do teste parametrizado
(ex.: `caso[2]`); não agrupe por método. Classifique comparando com T501 (3 ×
`DataControlRepositoryTest`, 1 × `RestorePerformanceTest`) e com o baseline anterior.

## 8. Extrair lint por regra + arquivo

```bash
python3 - <<'PY'
import xml.etree.ElementTree as ET
root = ET.parse("app/build/reports/lint-results-debug.xml").getroot()
issues = root.findall("issue")
errs = sum(1 for i in issues if i.get("severity") == "Error")
warns = sum(1 for i in issues if i.get("severity") == "Warning")
print(f"errors={errs}\twarnings={warns}")
seen = set()
for i in issues:
    loc = i.find("location")
    seen.add((i.get("id") or "?", loc.get("file") if loc is not None else "?"))
for rule, file in sorted(seen):
    print(f"{rule}\t{file}")
PY
```

A comparação entre execuções usa `(rule, file)`; a linha é só localização.

## 9. Hashes dos artefatos

```bash
sha256sum app/build/outputs/apk/debug/app-debug.apk
wc -c app/build/outputs/apk/debug/app-debug.apk
for f in build-logs/016-$TS-*.log; do sha256sum "$f"; wc -c "$f"; done
```

## 10. Escrever o relatório

1. Abra `docs/validacao.md` e acrescente uma **subseção nova** no fim:
   `## Baseline da Etapa 0 — <data/hora>`.
2. Preencha na ordem do [contrato](./contracts/baseline-report.md): identidade, ambiente, etapas,
   testes, lint, falhas nomeadas, divergência AF-15, artefatos, limitações.
3. Registre `measuredCommit` (HEAD medido) e `reportCommit` como “pendente” até o commit.
4. Inclua a tabela “declarado × medido” com os números do `README.md` e de
   `docs/avaliacao-app.md`; não edite esses documentos.
5. Se alguma etapa não foi executada, registre-a com o motivo; nunca como sucesso.

## 11. Conferir o aceite

- [ ] Todas as seções do contrato existem, mesmo as vazias (“Nenhuma falha.”).
- [ ] As contagens fecham (`passed + failed + skipped = executed`) e batem com os módulos.
- [ ] Toda falha está nomeada e classificada; as 4 de T501 têm estado declarado.
- [ ] Lint tem totais e o conjunto `(rule, file)` do dia.
- [ ] Artefatos existem, com bytes e SHA-256 corretos.
- [ ] A divergência AF-15 tem números declarados e medidos.
- [ ] O diff do commit de baseline toca somente documentação (e logs fora do Git).
- [ ] `status` é `DEFINITIVO` apenas com árvore limpa e todas as etapas tentadas.

## 12. Repetir depois de cada etapa

Use o mesmo procedimento, com um `TS` novo e uma subseção nova. Compare com o baseline anterior:

- testes por módulo e conjunto de falhas (`module + className + method`);
- lint por `(rule, file)`;
- classifique cada falha como “ainda presente”, “corrigida/não reproduzida” ou “nova”.

Divergência entre duas execuções no mesmo commit é problema de reprodutibilidade: registre, não
normalize.

## 13. Problemas comuns

| Sintoma | Causa provável | Ação |
|---|---|---|
| Build falha com “requires at least JVM runtime version 17” | `JAVA_HOME`/`PATH` no JDK 11 | Refaça o passo 2 |
| Contagem zero em um módulo | Tarefa sem testes ou XML limpo sem execução | Registre `SEM_TESTES`; rode a tarefa novamente |
| XML antigo com data anterior | Saída não foi limpa | Refaça o passo 4 |
| Teste falha e passa na repetição | Instabilidade | Registre os dois resultados; não marque verde |
| Aviso de lint muda de linha | Refatoração sem aviso novo | Compare por `(rule, file)` |
| Relatório não fecha | Falta etapa ou falha sem nome | Corrija a execução, não o número |
