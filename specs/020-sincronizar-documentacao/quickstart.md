# Quickstart: validar a auditoria e a sincronização documental (020)

**Data**: 2026-12-09 | **Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md) ·
[contracts/documentacao.md](./contracts/documentacao.md)

---

## Pré-requisitos

- JDK 17 e Android SDK do projeto:

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_HOME="$PWD/.tools/android-sdk"
export ANDROID_SDK_ROOT="$PWD/.tools/android-sdk"
```

- Emulador/dispositivo Android (API 26–36) para os testes instrumentados de ajuda.
- Acesso ao app instalado com dados de exemplo representativos.

---

## 1. Conferir o inventário de destinos

```bash
./gradlew :app:manualRoutes
cat app/build/generated/manual/routes.txt
```

**Esperado**: a lista de padrões de rota extraída de `AppNavHost.kt`, sem a central de ajuda.
Cada linha precisa ter correspondência na `docs/manual/MATRIZ_COBERTURA.md` ou um achado
registrado no relatório.

---

## 2. Validar o manual antes de gerar a ajuda

```bash
./gradlew :tools:manualgen:test
```

**Esperado**: `BUILD SUCCESSFUL`, sem falha de parser, marcação ou extração. Erro aqui indica
capítulo sem bloco `help`, rota inexistente, `elementos:` inválido ou figura ausente.

---

## 3. Gerar o pacote de ajuda

```bash
./gradlew :app:generateManualHelp
```

**Esperado**: pacote em `app/build/generated/manual/assets/manual/` com `manifest.json`,
um JSON por tópico, `search.json` e as figuras referenciadas. Nenhum arquivo versionado em
`app/src/main/assets` é criado ou alterado.

---

## 4. Verificar a sincronização do pacote

```bash
./gradlew :app:verifyManualHelp
```

**Esperado**: `BUILD SUCCESSFUL`; hash de `MANUAL_USUARIO_COMPLETO.md` e commit do carimbo
coincidem com o `HEAD`. Falha significa manual editado sem regeneração ou cache restaurado —
rode a etapa 3 novamente.

---

## 5. Testes instrumentados de ajuda

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.help.HelpContextualTest,br.com.diecastcollector.help.HelpSearchTest,br.com.diecastcollector.help.HelpQuickHelpTest
```

**Esperado**: 0 falhas. A ajuda contextual resolve a tela de origem, a busca encontra o termo
no capítulo corrigido e a ajuda rápida de campo cita elementos existentes.

---

## 6. Testes das telas cujos textos mudaram

Para cada tela com capítulo reescrito, rodar o teste instrumentado correspondente (por
exemplo, `LocationsTest`, `WishlistScreenTest`, `SettingsScreenTest`). O relatório lista os
comandos executados e o resultado.

**Esperado**: 0 falhas; nenhum teste removido, ignorado ou afrouxado.

---

## 7. Build dos APKs

```bash
./gradlew :app:assembleDebug :app:assembleRelease
```

**Esperado**: `BUILD SUCCESSFUL`; o pacote de ajuda é regenerado como parte dos assets e os
APKs continuam instaláveis. Conferir o tamanho e registrar no relatório.

---

## 8. Conferir o relatório

Abrir `docs/auditoria-documentacao-<data>.md` e verificar:

- [x] inventário cobre 100% das telas alcançáveis;
- [x] todo achado tem classificação, evidência e estado final;
- [x] toda captura de tela alterada foi refeita e tem texto alternativo;
- [x] documentos históricos têm nota de estado atual e links (FR-021 aprovada);
- [x] pendências têm motivo, impacto, responsável e condição de conclusão;
- [x] limitações de cobertura estão declaradas;
- [x] a spec 020 linka o relatório.

---

## 9. Conferência por reprodução

Escolher três capítulos do manual (um de aba, um de formulário e um de detalhe), seguir os
passos no app instalado e comparar títulos, ações, mensagens e resultado.

**Esperado**: os três fluxos são concluídos sem passo ausente ou botão inexistente. Se algum
falhar, o capítulo volta para correção e o achado permanece aberto no relatório.

---

## Limitações esperadas

- Sem `pwsh` neste ambiente, os scripts `.specify/scripts/powershell/*` não executam; o
  mesmo resultado é obtido pelas tasks Gradle acima e pela leitura de `.specify/feature.json`.
- A auditoria visual depende de emulador/dispositivo; telas não acessadas são registradas como
  limitação, não como conformes.
