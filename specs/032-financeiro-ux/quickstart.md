# Quickstart — Validação da Tela Financeiro (Spec 032)

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Contrato**: [contracts/finance-ui.md](contracts/finance-ui.md)

Guia de validação. Não contém implementação.

## Pré-requisitos

- JDK 17 local: `.tools/jdk-17`
- Android SDK local: `.tools/android-sdk`
- `ANDROID_USER_HOME=.tools/android-user-home`
- Emulador Android (API 26+) ou aparelho conectado (`adb devices`)

```bash
export JAVA_HOME=$PWD/.tools/jdk-17
export ANDROID_HOME=$PWD/.tools/android-sdk
export ANDROID_USER_HOME=$PWD/.tools/android-user-home
```

## 1. Compilar e instalar

```bash
./gradlew :app:compileDebugKotlin --offline
./gradlew :app:assembleDebug --offline
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 2. Testes automatizados

```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.finance.FinanceScreenTest
```

Resultado esperado: todos os casos verdes. Casos mínimos:
- Resumo (4 cartões), notas, histórico (vendas/trocas) e lista 5/ver todos preservados.
- Um mês aparece uma única vez; total e contagem não dobram com dois lançamentos no mesmo mês.
- Seletor de grupo troca entre fabricante, série e coleção; percentual/barra e estado vazio corretos.
- Período por preset e personalizado; `Limpar`/`Aplicar`; chip de preset limpo no personalizado.
- Estado vazio de mês/período filtrado sem resultados.
- "Ver relatório completo" aciona navegação para Gastos por período.
- 360 dp com fonte 200%: valor do cartão de grupo não sai da tela.

Regressão dos testes financeiros existentes:

```bash
./gradlew :core:data:testDebugUnitTest --offline --tests "*FinanceRepositoryTest"
./gradlew :app:testDebugUnitTest --offline
```

## 3. Validação manual no emulador

1. Abrir a aba **Financeiro**.
2. Conferir cabeçalho (ícone, "Financeiro", ajuda) e resumo com valores iguais aos de antes.
3. Conferir "Vendas e trocas" e "Ver todos (N)".
4. Em **Gastos por grupo**, alternar os três chips; conferir nome, valor, percentual, barra e 5/Ver todos/Recolher; conferir estado vazio de um grupo sem dados.
5. Em **Gastos por mês**, testar os três chips de período; abrir o cartão de período, testar `De`/`Até` com máscara e calendário, `Limpar` e `Aplicar`; confirmar que o teclado não cobre os campos.
6. Confirmar que nenhum mês aparece duplicado e que o total é a soma única dos meses.
7. Aplicar período sem resultados e conferir o estado vazio de filtro.
8. Tocar **Ver relatório completo** e confirmar a tela Gastos por período; voltar e conferir que a Financeiro manteve o estado.
9. Rolar até o fim e confirmar que "Ver relatório completo" e o último item não ficam sob a navegação inferior.
10. Repetir com tema claro e escuro, 360 dp, tablet, paisagem e fonte ampliada (≥ 200%).

## 4. Regressão financeira

Comparar os mesmos dados e filtros antes/depois:
- Investido, estimado, diferença, custo médio, vendas, trocas e notas idênticos.
- Gastos por fabricante/série/coleção idênticos (somas e ordem).
- Total do período igual à soma dos meses, sem duplicidade.
- Nenhum registro criado, alterado ou removido.

## 5. Documentação e entrega

- Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` capítulo 25 (seletor de grupo, "Ver relatório completo", estados vazios, período).
- Atualizar ajuda contextual se mencionar as seções antigas.
- Gerar APKs finais:

```bash
./gradlew :app:assembleDebug :app:assembleRelease --offline
```

- APKs: `app/build/outputs/apk/debug/app-debug.apk` e `app/build/outputs/apk/release/app-release.apk`.
