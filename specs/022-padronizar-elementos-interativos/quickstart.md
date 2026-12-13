# Quickstart de validação — padronização dos elementos interativos

**Feature**: `022-padronizar-elementos-interativos` | **Data**: 2026-12-12

Guia para provar, em cada etapa, que o padrão está aplicado e que nada mudou de
comportamento. Referências: [contrato de UI](./contracts/ui-action-contract.md),
[inventário](./contracts/screen-inventory.md), [spec](./spec.md).

## Pré-requisitos

- Emulador ou aparelho Android API 26+ com o APK de debug instalado.
- Java 17 e SDK do projeto (o `local.properties` já aponta para `.tools/android-sdk`).
- Fonte do sistema em 100% para os testes padrão; o teste de acessibilidade muda para 200%.

Comandos base (na raiz do projeto):

```bash
export JAVA_HOME=$PWD/.tools/jdk-17
export ANDROID_SDK_ROOT=$PWD/.tools/android-sdk
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## 1. Teste de contrato do componente (etapa 1)

Prova que a categoria escolhe o componente, que o toque chama o callback e que a ação
desabilitada não dispara nada.

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ui.AppActionContractTest
```

Esperado: todos verdes. Um caso por categoria: principal, destrutiva, secundária, contextual
e complementar (`TERTIARY`); mais um caso de `enabled = false` e um de `loading = true`.

## 2. Etapa 1 — Lista de desejos e detalhe de coleção

1. Abrir **Desejos** e expandir um item.
2. Conferir: «Comprei» tonal; «Abrir link» com contorno; «Desistir» com contorno e rótulo em
   vermelho.
3. Tocar em «Comprei» e confirmar o comportamento atual (diálogo de confirmação e criação da
   aquisição).
4. Repetir em **Coleções → detalhe**, nas ações de cartão.
5. Estreitar a tela (ou usar fonte 200%): as três ações viram menu de três pontos, com os
   rótulos inteiros.

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.wishlist.WishlistScreenTest
```

Captura: `docs/e2e-botoes-desejos.png` (antes e depois).

## 3. Etapa 2 — telas com mais ações em texto

Para cada tela da coluna `Etapa 2` do inventário:

1. Listar as ações visíveis e classificar (principal, secundária, destrutiva, complementar,
   contextual).
2. Conferir que só existe uma principal por bloco.
3. Conferir que nenhuma ação de dado ou de fluxo ficou como texto puro.
4. Tocar em cada ação e confirmar que o resultado é o mesmo de antes.
5. Rodar a classe instrumentada da tela.

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.locations.LocationsScreenTest
```

Cadastre antes/depois em `docs/validacao.md`, com tela, categoria e componente.

## 4. Acessibilidade e dimensões

1. **Fonte 200%**: `adb shell settings put system font_scale 2.0`; reabrir as telas das
   etapas 1 e 2; nenhum rótulo cortado. Devolver com `1.0`.
2. **Tema escuro**: Ajustes → Aparência → Escuro; conferir contraste do rótulo destrutivo e
   da superfície do botão.
3. **Tamanhos**: 360 dp, 700 dp (tablet/dobrável), 1.000 dp em paisagem. Nada sobreposto.
4. **TalkBack**: foco em cada ação de ícone; deve anunciar a ação, não «botão».

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ui.AppActionAccessibilityTest
```

## 5. Regressão

```bash
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

Esperado: nenhuma falha nova. Falhas ambientais conhecidas do emulador (tempo esgotado em
fluxos longos, Hilt em teste de tela) continuam registradas em `docs/validacao.md` e não
contam como regressão desta feature — mas nenhuma classe tocada por esta SPEC pode ficar
vermelha.

## 6. Critério de saída por etapa

- Testes da etapa verdes.
- Nenhuma ação principal repetida no mesmo bloco.
- Nenhuma ação destrutiva preenchida ou com peso de principal.
- Captura antes/depois registrada.
- `docs/validacao.md` atualizado com telas, categorias e evidência.
