# Quickstart: validar a integridade da restauração (017)

**Feature**: `017-restauracao-integridade` | **Date**: 2026-12-07

Passos para implementar e conferir cada critério. Comandos assumem a raiz do projeto.

## Pré-requisitos

- JDK **17** (o JDK 11 padrão do ambiente não configura o projeto):

  ```bash
  export JAVA_HOME="$PWD/.tools/jdk-17"
  export PATH="$JAVA_HOME/bin:$PATH"
  java -version   # deve imprimir 17.x
  ```

- Android SDK local (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- AVD de testes já existente `diecast_test` (API 36). Para SC-007 também é preciso um AVD **API 26**
  (a imagem de sistema existe em `.tools/android-sdk/system-images/android-26`).

## 1. Compilar antes de testar

```bash
./gradlew :core:domain:compileDebugKotlin :core:data:compileDebugKotlin :app:compileDebugKotlin
```

Assinaturas alteradas (C1/C3) quebram chamadores de propósito: corrija todos, não adicione valores
default para “passar”.

## 2. Testes de unidade

```bash
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest
```

Cobertura mínima esperada (C1–C3):

- `ExemplarRepositoryTest`: `move`/`archive` com versão antiga ⇒ `StaleWrite`, valor anterior intacto;
  versão atual ⇒ sucesso e `row_version + 1`.
- Teste de localização (`SupportRepositories`): lote com uma versão desatualizada ⇒ nenhum exemplar
  muda, nenhuma movimentação é gravada.
- `PhotoIntegrityRepositoryTest`: 0 ausentes; N ausentes; órfão contado e não apagado.
- `DataControlRepositoryTest`: falha do banco ⇒ `failure`; banco ok + fotos falham ⇒
  `PhotosPending(n)`; nova tentativa ⇒ `Complete`; repetir com pasta vazia não falha.
- ViewModel: conflito expõe recarregar/repetir; `PhotosPending` expõe a ação de nova tentativa.

## 3. Verificação instrumentada (API 26 e API 36)

```bash
# API 36 (AVD existente)
.tools/android-sdk/emulator/emulator -avd diecast_test -no-window -no-audio &
.tools/android-sdk/platform-tools/adb wait-for-device
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.RestoreIntegrityTest

# API 26 (criar uma vez, se ainda não existir)
echo no | .tools/android-sdk/cmdline-tools/latest/bin/avdmanager create avd \
  -n diecast_api26 -k "system-images;android-26;google_apis;x86_64" -d pixel_2
.tools/android-sdk/emulator/emulator -avd diecast_api26 -no-window -no-audio &
.tools/android-sdk/platform-tools/adb wait-for-device
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.RestoreIntegrityTest
```

Registre **os dois** resultados (C6/SC-007). Se o AVD API 26 não estiver disponível, registre como
pendência — nunca como aprovado.

## 4. Roteiro manual de restauração

1. Popular o acervo (2 exemplares com foto, 1 localização, 1 desejo, 1 valor financeiro).
2. Gerar backup manual em “Backup e restauração” e copiar o arquivo para fora do aparelho.
3. Simular restauração do sistema: `adb shell pm clear <applicationId>` **não** é equivalente; use
   `adb shell run-as <applicationId> rm -rf files/images` após reabrir com o banco no lugar.
4. Abrir o app e conferir: ids, vínculos, contagens, finanças preservados; cada foto com marcador
   “foto ausente”; aviso de restauração incompleta com caminho para o backup manual.
5. Restaurar o pacote manual; conferir fotos de volta e marcadores ausentes.
6. Repetir abrindo com as fotos presentes: nenhum marcador de ausência.
7. Restauração inválida: tentar restaurar um pacote corrompido (ou de esquema mais novo). O app
   deve recusar, manter os dados atuais e oferecer o caminho de recuperação — nunca apresentar
   estado parcial como restauração concluída.

## 5. Concorrência (C1)

Com duas instâncias da tela de detalhe (ou teste instrumentado equivalente):

1. Ler o exemplar em A e B.
2. Em A, mover de local; em B, alterar estado com a versão antiga.
3. B deve receber conflito; o valor de A permanece; `row_version` só subiu uma vez.
4. Repetir com localização × arquivamento e estado × arquivamento.
5. Após “Recarregar” e repetir, a operação conclui.

## 6. Exclusão total (C3)

1. Com o acervo populado, provocar falha de remoção de fotos (teste com `ImageStore` falso).
2. Conferir a mensagem “dados apagados, fotos restantes” e a ação “Tentar remover fotos restantes”.
3. Executar a nova tentativa; conferir `Complete` e pasta `images` vazia.
4. Repetir a nova tentativa com a pasta vazia: deve concluir sem erro.
5. Simular falha antes da limpeza do banco: mensagem de falha total, nenhum dado apresentado como
   apagado.

## 7. Textos (C4/C5)

- Ajustes, Política, tela de backup e ajuda devem exibir a **mesma** frase canônica (fonte única em
  `strings.xml`).
- Nenhuma ocorrência de “nada do acervo sai do aparelho” pode permanecer.
- O roteiro de restauração deve estar acessível na ajuda e no manual.

## 8. Suíte completa

```bash
./gradlew :app:assembleDebug :app:lintDebug :core:domain:test \
  :core:data:testDebugUnitTest :core:ui:testDebugUnitTest :app:testDebugUnitTest
```

Registrar resultado em `docs/validacao.md` (subseção datada, padrão da spec 016), com 0 migração,
0 mudança de `applicationId` e 0 teste removido/ignorado/afrouxado.
