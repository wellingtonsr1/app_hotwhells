# Quickstart — validação da busca tolerante e da remoção do OCR

**Feature**: 019 · **Data**: 2026-12-08

## Pré-requisitos

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_HOME="$PWD/.tools/android-sdk"
export ANDROID_SDK_ROOT="$PWD/.tools/android-sdk"
```

Emulador para os testes instrumentados: AVD `hw_test` (API 36).

## 1. Unidade da preparação do termo

```bash
./gradlew :core:data:testDebugUnitTest --tests '*SearchQueryTest*'
```

Esperado: todos os casos da tabela de `contracts/search-query.md` verdes, incluindo
`F-150 → f* 150*`, separadores repetidos, vazio e só separadores.

## 2. Busca no banco real (Robolectric)

```bash
./gradlew :core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'
```

Esperado: os casos novos de `F-150`, `GT-R` e `1:64` encontram os itens; acentos, caixa e
prefixos continuam verdes; termo de duas partes não retorna item com apenas uma delas.

## 3. Performance

```bash
./gradlew :core:data:testDebugUnitTest --tests '*SearchPerformanceTest*'
```

Esperado: meta de 300 ms para 10.000 exemplares mantida; registrar o número medido.

## 4. Busca na UI

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest
```

Esperado: digitar `F-150` no Catálogo encontra o item; estados de limpar, encerrar e nenhum
resultado continuam iguais.

## 5. Remoção do OCR

```bash
./gradlew :app:assembleDebug :app:assembleRelease
./gradlew :core:data:testDebugUnitTest --tests '*RecognitionProviderTest*'
```

Esperado:

- build sem `mlkit-text`;
- fluxo de código de barras verde;
- nenhuma referência a `MlKitTextProvider`, `PackagingTextParser` ou `@TextRecognition`;
- APK de release medido e registrado (antes/depois).

## 6. Regressão e evidência

```bash
./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest --tests '*NavigationBarTest*'
```

Registrar em `docs/validacao.md`: comandos, saídas, tamanho do APK e limitações
(`F150` sem separador fora do escopo). Nenhum teste de comportamento mantido pode ser
removido, ignorado ou afrouxado.

## 7. Conferência manual (opcional)

1. Abrir o Catálogo e pesquisar `F-150`, `GT-R`, `1:64`; conferir os itens e a ausência de
   resultados falsos.
2. Pesquisar `---`; conferir que a listagem normal volta.
3. Abrir o fluxo de código de barras; conferir leitura, correspondências, revisão e aceite.
4. Procurar qualquer opção de OCR de embalagem; não deve existir.
