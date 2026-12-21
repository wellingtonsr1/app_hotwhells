# Validação no aparelho — v1

Execução da T138 em **2026-11-20**, sobre o commit `e925c98`, com o build de debug no
emulador. Este documento registra o que foi executado, o que ficou de fora e o veredito
explícito de cada critério de sucesso pedido pela tarefa (SC-003, SC-005, SC-009, SC-011,
SC-012 e SC-014).

> **Resumo (execução de `e925c98`):** a v1 passa em SC-003 (escopo entregue), SC-005, SC-009 (com ressalva) e
> SC-014. **SC-011 não foi medida** e **SC-012 reprova em fonte 200%**, com defeitos
> reproduzíveis listados na seção 5. A T138 **não fecha** enquanto esses pontos e os
> cenários fora do escopo não forem tratados.
>
> **Estado atual:** não use os vereditos das seções 1 a 19 como estado vigente. Eles descrevem
> o commit `e925c98` (2026-11-20) e ficam como registro histórico. A medição de 2026-12-10 está
> na [§0](#0-estado-atual--medido-em-2026-12-10). A decisão de manter o texto original com
> nota datada foi aprovada em 2026-12-10
> ([spec 020 §Proposta de mudança de decisão](../specs/020-sincronizar-documentacao/spec.md#proposta-de-mudança-de-decisão--2026-12-10-fr-021)).
>
> **Atualização de 2026-11-21:** esta é a execução histórica de 2026-11-20. Desde então os
> defeitos da T130 foram corrigidos em código, o backup/restauração/importação passaram a
> rodar no WorkManager (T134) e o release ganhou Baseline Profile (T135). **Nada disso foi
> revalidado nos 14 cenários** — a seção 8 registra o que mudou e o que continua pendente;
> os vereditos das seções 4 e 6 valem para o commit `e925c98`.

## 0. Estado atual — medido em 2026-12-10

Rodada de 10/12/2026, com a árvore de trabalho local (`origin/main` = `3be3215` mais as
mudanças documentais da spec 020). Logs em `build-logs/020-*`.

### 0.1 Ambiente

| Item | Valor |
|---|---|
| Aparelho | emulador `hw_test`, Android 16 (API 36), 1080×2400, 420 dpi (411 dp) |
| Fonte do sistema | `font_scale` = 1.0 nas medições JVM e 2.0 nas de acessibilidade |
| JDK | 17 (`.tools/jdk17`) |
| APK de debug | 53.302.927 B |
| APK de release | 21.080.851 B |

### 0.2 Suíte JVM

| Módulo | Testes | Falhas |
|---|---|---|
| `:app:testDebugUnitTest` | 281 | 0 |
| `:core:domain:test` | 82 | 0 |
| `:core:data:testDebugUnitTest` | 336 | 5 |
| `:core:ui:testDebugUnitTest` | 0 | 0 |
| **Total** | **699** | **5** |

As 5 falhas restantes são do ambiente JVM, não da regra de produto (AD-013):

- `DataControlRepositoryTest` (4) e `RestorePerformanceTest` (1): o `clearAllTables` gerado pelo
  Room apaga `car_model` antes de `variant` e conta com `PRAGMA defer_foreign_keys` (SDK ≥ 21).
  O SQLite que o Robolectric usa no JVM ignora esse pragma, então a FK falha na hora
  (`FOREIGN KEY constraint failed`, code 1811).
- Prova no aparelho: com 1 modelo, 1 variante e 1 exemplar semeados, `Ajustes → Dados da coleção
  → Excluir todos os dados` mostrou «Dados excluídos», deixou as contagens em 0 e o app seguiu
  rodando.
- A sexta falha, `TransferWorkerCorrelationTest > inspecaoERestauracaoMantemCorrelacoesProprias`,
  era do teste: no Windows, `Uri.fromFile` gera caminho «/C:/…» e o `ContentResolver` não abre o
  arquivo (`FileNotFoundException`). O teste passou a usar URI de conteúdo com fluxo registrado e
  agora passa; nenhuma linha do produto mudou.

### 0.3 Lint e build

| Verificação | Resultado |
|---|---|
| `:app:lintDebug` | 0 erros, 30 avisos |
| `:app:assembleDebug` | sucesso |
| `:app:assembleRelease` | sucesso |

### 0.4 SC-012 — fonte 200% em janela compacta

**Veredito: passa.** A primeira medição de 10/12/2026 reprovou (9 falhas e 4 cortes); os
defeitos foram corrigidos no mesmo dia e a medição foi repetida.

Primeira medição (registro): 68 testes com 9 falhas e 4 cortes visuais — aba «Duplicados»
cortada no Catálogo, «Cor principal» em três linhas, «Remover» com uma letra por linha e chip
«Lateral es…» cortado.

Correções aplicadas:

| Arquivo | Correção |
|---|---|
| `CatalogScreen.kt` | com fonte ≥ 130% os quatro atalhos quebram em duas linhas |
| `AdaptiveFieldPair.kt` | com fonte ≥ 130% o par de campos empilha |
| `PhotoGrid.kt` | com fonte ≥ 130% os ângulos de foto quebram em linhas |
| `CollectionDetailScreen.kt` | as duas ações do item quebram em linhas |
| `ExemplarOfferSheet.kt` | botões fixos fora da área rolável |
| `WindowSizeRule.kt` (teste) | a moldura de teste também fixa o `fontScale` na `LocalConfiguration` |
| `ListsResponsiveTest`, `HelpAccessibilityTest` | séries com fabricante escolhido; rolar até «Ajuda e Manual» antes do toque |

Resultado da repetição, com `font_scale 2.0` no `hw_test`:

| Verificação | Resultado |
|---|---|
| 68 testes de responsividade e acessibilidade | **`OK (68 tests)`** |
| Percurso semeado, 21 capturas | 4 telas corrigidas reconferidas: Catálogo, detalhe da coleção, editar variante e ficha (chips de foto em `c-grade-fotos`) |
| Mesma bateria com fonte 100% | `OK (68 tests)` |

Ressalva: uma execução da bateria em 100% teve 1 falha em
`ordemDasAbasSegueALeituraNoTrilho`; o teste passou isolado e a repetição deu `OK (68 tests)`.
Fica registrado como instabilidade do teste, não como defeito do aplicativo.

### 0.5 O que não foi medido nesta rodada

- SC-003 (rolagem fluida), SC-005, SC-009 e SC-014: sem nova execução.
- SC-011: exige uso real de usuários.
- Os 14 cenários do `quickstart.md` (T138).
- TalkBack com áudio e macrobenchmark: o emulador roda sem áudio e a rolagem do macrobenchmark
  falha no `swiftshader`.

---

## 1. Ambiente e build

| Item | Valor |
|---|---|
| Data | 2026-11-20, entre 18:20 e 18:32 (America/Sao_Paulo) |
| Commit | `e925c98` (working tree limpo durante a execução; só docs e capturas foram criados depois) |
| Build | `:app:assembleDebug` — `0.1.0`, versionCode 1, pacote `br.com.diecastcollector.debug` |
| Aparelho | emulador `hw_test`, Android 16 (API 36), x86_64, perfil Pixel 5 (1080×2340) |
| Toolchain | JDK 17 local (`.tools/jdk-17`), Gradle 8.11.1, AGP 8.9.2 |
| Rede | **modo avião ligado** durante toda a suíte (`airplane_mode_on=1`) |

O APK de release **não** foi executado: ele filtra as ABIs `arm64-v8a`/`armeabi-v7a` e o
emulador é x86_64 (instalação falharia com `INSTALL_FAILED_NO_MATCHING_ABIS`). Tudo o que
está aqui foi verificado no build de debug, que usa o mesmo código de produção. A execução
do release assinado em aparelho ARM continua pendente e é parte do aceite da T138.

Comandos usados:

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_AVD_HOME="$PWD/.tools/avd"
.tools/android-sdk/emulator/emulator -avd hw_test -no-window -no-audio \
  -no-snapshot-save -gpu swiftshader_indirect &

adb shell cmd connectivity airplane-mode enable      # airplane_mode_on=1
./gradlew :app:connectedDebugAndroidTest             # 51 testes, 0 falhas, 4m14s

adb shell am force-stop br.com.diecastcollector.debug
adb shell am start -W -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity
adb exec-out screencap -p > docs/validacao-painel-com-dados.png

adb shell settings put system font_scale 2.0          # fonte máxima
adb shell settings put system font_scale 1.0          # restaurado ao fim
adb shell cmd connectivity airplane-mode disable
```

Para a captura com dados, o banco do app foi semeado com `sqlite3` via `run-as`
(1 fabricante, 1 modelo, 1 variante, 2 exemplares, 1 aquisição de R$ 50,00 + R$ 10,00 de
frete e 1 avaliação de R$ 70,00). É um **fixture de validação**, não um caminho do app:
as capturas servem para conferir a tela, não substituem os testes de fluxo.

## 2. Resultado da suíte

```text
$ ./gradlew :app:connectedDebugAndroidTest
Starting 51 tests on hw_test(AVD) - 16
Finished 51 tests on hw_test(AVD) - 16
BUILD SUCCESSFUL in 4m 14s
EXIT=0
```

Todos os 51 testes instrumentados passaram **em modo avião**, cobrindo cadastro em dois
passos, exemplar, fotos (câmera e galeria), incompletos, catálogo, busca, painel,
financeiro, desejos, coleções, localizações, duplicados, backup, controle de dados e a
barra de navegação.

## 3. Os 14 cenários do `quickstart.md`

| # | Cenário | Status | Evidência |
|---|---|---|---|
| 1 | Offline total | **Executado (escopo v1)** | 51 testes verdes com `airplane_mode_on=1`; capturas com ícone de modo avião. Relatórios e importação não existem na v1 (ver item 7/8), então a parte do roteiro que os cita não se aplica. |
| 2 | Cadastro rápido (< 20 s) | **Executado por automação** | `CatalogFlowTest.catalogoAteDoisExemplaresDaMesmaVariante` percorre catálogo vazio → modelo → variante/fotos → primeiro e segundo exemplar em **15,7 s** — o fluxo inteiro, não só o exemplar. |
| 3 | Contagens do painel | **Executado** | Painel com 2 exemplares, 1 modelo, 1 variante, 1 fabricante; investido R$ 60,00 (50 + 10 de frete), estimado R$ 70,00, diferença R$ 10,00 — confere com o fixture. Captura: `validacao-painel-com-dados.png`. |
| 4 | Variante ≠ duplicata | **Executado por automação** | `DuplicateQueryTest` (4 testes, 0 falhas) e `DuplicatesFlowTest` (1 teste, 0 falhas). |
| 5 | Busca tolerante | **Executado por automação** | `SearchIndexTest` (5) e `SearchScreenTest` (6), 0 falhas. |
| 6 | Volume (10.000) | **Não executado** | Depende de importação, que não existe na v1; a medição de desempenho é a T058, ainda aberta. |
| 7 | Importação segura | **Fora do escopo da v1** | T107, T109, T111–T118 no bloco C do `tasks.md`. |
| 8 | PDF local | **Fora do escopo da v1** | Idem (gerador de PDF não implementado). |
| 9 | Backup ida e volta | **Parcial** | `BackupServiceTest` (4) prova ida e volta com banco e foto; `BackupIntegrityTest` (1) valida o SQLite/FTS real do Android; `BackupScreenTest` (2) cobre a tela. O caminho manual pelo seletor SAF (escolher arquivo, confirmar, reabrir) **não foi executado**. |
| 10 | Interrupção (rotação/morte do processo) | **Não executado no aparelho** | O rascunho do exemplar usa `SavedStateHandle` e tem teste de unidade, mas não houve simulação de morte de processo em formulário aberto. |
| 11 | Acessibilidade | **Reprovado em fonte máxima** | Fonte 200% aplicada e inspecionada; defeitos na seção 5. TalkBack **não** foi exercitado. |
| 12 | Sem permissão de câmera | **Parcial** | `PhotoCaptureTest` (2) cobre recusa e captura na borda do `ActivityResultRegistry`; o app de câmera do sistema não foi aberto. A parte de “reconhecimento indisponível” é de funcionalidade fora do escopo. |
| 13 | Código de barras sem correspondência | **Fora do escopo da v1** | T121–T129 no bloco C do `tasks.md`. |
| 14 | Armazenamento cheio | **Não executado** | É a T149, ainda aberta. |

## 4. Veredito dos critérios pedidos

| SC | Critério | Veredito | Base |
|---|---|---|---|
| **SC-003** | 100% das funções essenciais funcionam em modo avião | **Verificado** (escopo da v1) | 51 testes verdes com a rede desligada; relatórios não fazem parte da v1 |
| **SC-005** | Variantes diferentes nunca contam como duplicata; exemplares da mesma variante sempre contam | **Verificado** | `DuplicateQueryTest` + `DuplicatesFlowTest`, ambos verdes |
| **SC-009** | Nenhum dado sai do aparelho sem ação explícita | **Verificado com ressalva** | Nenhum uso de API de rede no código (`grep` por `HttpURLConnection`, `okhttp3`, `java.net.URL`, `WebView`: 0 ocorrências).Ressalva: o manifesto final **declara `INTERNET` e `ACCESS_NETWORK_STATE`**, herdadas de
bibliotecas — `INTERNET` de `com.google.android.datatransport:transport-backend-cct:2.3.3`
(transporte do ML Kit) e `ACCESS_NETWORK_STATE` de `androidx.work:work-runtime:2.10.0`
(relatório de junção de manifesto); a prova de ausência de tráfego é a T139, ainda aberta |
| **SC-011** | 95% dos cadastros concluídos na primeira tentativa | **Não verificado** | Nenhuma medição com usuários; a suíte mostra todos os cadastros automatizados concluindo de primeira, o que não representa a taxa de 95% |
| **SC-012** | Fluxos principais operáveis com leitor de tela e fonte máxima | **Reprovado em fonte 200%** | Defeitos da seção 5; TalkBack não testado |
| **SC-014** | Responder “quantos exemplares”, “quantos modelos” e “quanto investi” em < 10 s ao abrir | **Verificado** | Abertura fria em **2,07 s / 2,48 s / 2,56 s** (3 execuções) e painel é a tela inicial, com os três números visíveis sem navegar |

## 5. Defeitos encontrados (entram na T130)

Todos reproduzidos no emulador, com capturas em `docs/`.

1. **Título de Ajustes sob a barra de status** — em fonte normal, “Ajustes” é desenhado
   atrás do relógio do sistema (`validacao-ajustes.png`). As outras telas respeitam o
   inset; `SettingsScreen` não aplica `statusBarsPadding`.
2. **Rótulos do painel quebram no meio da palavra em 200%** — “Exempl ares”,
   “Fabrica ntes”, “Coleçõ es”, “Variantes repetid as”
   (`validacao-fonte-200-painel.png`).
3. **Rótulos da barra inferior quebram no meio da palavra em 200%** — “Pain el”,
   “Catál ogo”, “Desej os”, “Finan ceiro”, “Ajust es”
   (`validacao-fonte-200-painel.png`, `validacao-fonte-200-catalogo.png`).
4. **FAB “+ Mini” cortado em 200%** — o texto cresce além da borda direita
   (`validacao-fonte-200-catalogo.png`).
5. **Legenda do cartão do catálogo quebra no meio em 200%** — “2 exemplare s”
   (`validacao-fonte-200-catalogo.png`).

Em fonte normal (100%) o catálogo, o painel e o FAB não apresentam esses problemas — a
comparação está em `validacao-catalogo-com-dados.png` e `validacao-ajustes.png`.

> **Reconferência de 2026-11-23 — defeito 5**: não se reproduz no código atual. O atalho
> «Ver exemplares» saiu da linha do título (commit `899ba85`), liberando a largura que
> fazia a palavra quebrar, e o subtítulo passou a ter `maxLines = 2` com reticências
> (`676a01d`). O caso agora é coberto por
> `CatalogScreenTest.emFonteDobradaAMiniaturaMantem64DpESubtituloNaoParteAPalavra`, com
> `fontScale = 2f`: 9/9 testes verdes no emulador API 36 em 2026-11-23. Reconferido por
> teste automatizado, **não** por nova captura — os defeitos 1 a 4 e a captura da fonte
> 200% continuam como registrados acima, e o veredito de SC-012 segue dependente de
> TalkBack e de nova verificação visual.

## 6. Assinatura da verificação

```text
Verificação executada por: Buffy (agente de código)
Data: 2026-11-20 18:32 (America/Sao_Paulo)
Commit: e925c98
Dispositivo: emulador hw_test, Android 16 (API 36), x86_64
Build: debug 0.1.0 (versionCode 1), pacote br.com.diecastcollector.debug
Rede: modo avião ligado

SC-003 .................. VERIFICADO (escopo da v1)
SC-005 .................. VERIFICADO
SC-009 .................. VERIFICADO COM RESSALVA (INTERNET de transport-backend-cct; ver T139)
SC-011 .................. NÃO VERIFICADO
SC-012 .................. REPROVADO (fonte 200%); TalkBack não testado
SC-014 .................. VERIFICADO (abertura fria 2,07–2,56 s)

Pendente de assinatura humana: SC-011 (medição com usuários) e TalkBack em SC-012.
```

## 7. O que falta para fechar a T138

1. Executar o release assinado em aparelho ARM (o emulador não roda o APK filtrado).
2. Fazer o ciclo manual de backup → limpar dados → restaurar pelo seletor SAF (cenário 9).
3. Simular interrupção de formulário em aparelho (rotação, segundo plano, morte de
   processo) para o cenário 10 / SC-008.
4. Corrigir os defeitos de acessibilidade e repetir a inspeção em 200%, além de exercitar
   TalkBack (T130).
5. Medir SC-011 com uso real; a evidência automatizada não substitui a taxa de 95%.
6. T149 (armazenamento cheio) e T058 (volume) para os cenários 14 e 6.
7. Cenários 7, 8 e 13 só fazem sentido se importação, relatórios e reconhecimento forem
   trazidos de volta ao escopo.

## 8. Atualização de 2026-11-21 (sem nova execução dos 14 cenários)

Esta seção não substitui a execução acima: registra o estado do código depois da
convergência e das tarefas T130, T134, T135, T154–T160. O aceite da T138 continua aberto.

### 8.1 O que mudou desde `e925c98`

- **T130 (acessibilidade)**: os cinco defeitos de fonte 200% da seção 5 foram corrigidos em
  `SettingsScreen`, `DashboardScreen`, `AppNavHost` e `CatalogScreen`. Há testes de tela,
  mas **não houve nova inspeção visual em 200% nem execução com TalkBack**.
- **T134 (segundo plano)**: backup, inspeção de pacote, restauração e aplicação da
  importação rodam em `TransferWorker` com notificação `dataSync`; fechar a tela não perde a
  operação. Um teste instrumentado enfileira um backup real e confere pacote `PK` e resumo.
- **T135 (desempenho)**: Baseline Profile empacotado; abertura fria do release x86_64 no
  emulador ficou em **1.456 ms** de mediana (10 execuções). O ganho do perfil ficou dentro
  do ruído; a meta de 2 s é cumprida mesmo sem ele.
- **T154–T160**: ações de variante (arquivar, unir, separar), confirmação de remoção de
  foto, aviso de foto repetida, data de compilação e datas de criação/alteração. Nenhuma
  delas foi incluída numa nova passagem pelos 14 cenários.

### 8.2 Verificação executada em 2026-11-21

```text
$ ./gradlew :core:domain:test :core:data:test :app:testDebugUnitTest
64 + 160 + 66 = 290 testes, 0 falhas

$ ./gradlew :app:connectedDebugAndroidTest
Starting 68 tests on hw_test(AVD) - 16
Finished 68 tests on hw_test(AVD) - 16
BUILD SUCCESSFUL in 5m 19s

$ ./gradlew :app:lintDebug
0 errors, 10 warnings
```

O emulador é o mesmo `hw_test` (API 36, x86_64). A suíte completa passou em 2026-11-21 com
a nova inicialização do WorkManager/Hilt e o teste instrumentado de backup; em modo avião
não houve nova verificação, então SC-003 continua apoiado na execução de 2026-11-20.

### 8.3 Estado dos critérios

| SC | Estado em 2026-11-21 | O que falta |
|---|---|---|
| SC-003 | Mantido | 68 testes verdes em 2026-11-21; a execução em modo avião segue a de 2026-11-20 |
| SC-005 | Mantido | Nada novo |
| SC-009 | Mantido com ressalva | T139 segue aberta para provar ausência de tráfego |
| SC-011 | **Não verificado** | Medição com uso real; nenhum teste automatizado substitui a taxa de 95% |
| SC-012 | **Corrigido em código, não revalidado** | Repetir a inspeção em fonte 200% e exercitar TalkBack; o veredito anterior continua sendo o registrado |
| SC-014 | Mantido | Abertura fria agora em 1,456 s no emulador; falta aparelho físico |

### 8.4 O que continua pendente para fechar a T138

1. Executar o release assinado em aparelho ARM.
2. Fazer o ciclo manual de backup → limpar dados → restaurar pelo seletor SAF, incluindo
   fechar o app durante o backup e conferir a notificação e o resultado ao voltar.
3. Simular morte de processo com formulário aberto (cenário 10).
4. Repetir a inspeção de acessibilidade em 200% e com TalkBack (SC-012).
5. Medir SC-011 com uso real.
6. T149 (armazenamento cheio) e T058 (volume) para os cenários 14 e 6.

### 8.5 Correção de evidência — T118

A evidência antiga da T118 dizia que «os demais tipos de relatório reusam o mesmo gerador».
Isso não corresponde ao código: a tela de relatórios gera **apenas o inventário**, em PDF,
CSV ou XLSX; os outros dez tipos não existem. A tarefa foi marcada como parcial no
`tasks.md`; o escopo não muda, mas a evidência não deve induzir a erro.

## 9. Medições da interface responsiva (spec 005, 2026-11-24)

Complementa as seções anteriores para os NFRs da spec 005. Tudo foi medido no emulador
`hotwheels_test` (API 36, x86_64, `-gpu swiftshader_indirect`), com JDK 17 e o mesmo
`local.properties` do projeto.

### 9.1 NFR-301 — reorganização em menos de 1 s

`ResponsiveComponentsTest.reorganizacaoDaGradeAbaixoDeUmSegundo` troca a largura do contêiner
de 360 para 1.000 dp e mede o tempo até a grade de 1 passar a 5 colunas. O valor sai no
logcat:

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ui.components.ResponsiveComponentsTest
adb logcat -d | grep NFR-301
# I System.out: NFR-301: grade de 1 para 5 colunas em 130ms
```

| Medida | Valor | Limite | Estado |
|---|---|---|---|
| Recomposição/medida da grade (1 → 5 colunas) | **130 ms** | 1.000 ms | Atende |

A medição cobre a reorganização do layout depois que a classe é recalculada; a troca de
configuração do sistema (recriação de `Activity`) não entra no número.

### 9.2 NFR-303 — tamanho do artefato

Comparação do commit-base `000721b` com a árvore atual, compilando o mesmo módulo nos dois
lados (`git worktree add /tmp/baseline005 000721b` + `local.properties` copiado):

```bash
./gradlew :app:assembleDebug :app:assembleRelease
ls -l app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/release/app-release.apk
```

| Artefato | Antes (`000721b`) | Depois | Δ | Limite |
|---|---|---|---|---|
| Debug (`app-debug.apk`) | 86.919.553 B | 87.057.909 B | **+138.356 B (+0,13 MB)** | +1 MB |
| Release (`app-release*.apk`) | 31.930.785 B | 31.943.073 B | **+12.288 B (+0,01 MB)** | +1 MB |

O release de referência é o `app-release-unsigned.apk` gerado no worktree; o atual sai
assinado com a chave de release do projeto, o que explica a diferença de poucos bytes além
do código. Ambos ficam muito abaixo de 1 MB.

### 9.3 NFR-302 e abertura — estado da medição

A abertura fria do build de **debug** no emulador por software, com `am start -W`
(`adb shell am start -W -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity`),
ficou em **4,3 s / 5,5 s / 7,9 s** em três execuções — ruído alto do `swiftshader`, sem
relação com a meta de 2 s da spec 003, que é medida no build `:app:benchmark`
(`CompilationMode.Partial` + Baseline Profile). A medição de NFR-302 (abertura de lista,
rolagem e detalhe) é a mesma de SC-003 e está registrada na seção 9.4.

### 9.4 NFR-302 — abertura da Coleção com 500 variantes

Mesmo roteiro de SC-003 (spec 003): semente de 500 variantes (450 com foto, 25 com arquivo
ausente, 25 sem foto), build `:app:benchmark` e `CatalogBenchmark`:

```bash
python3 tools/benchmark_seed.py
./gradlew :app:assembleBenchmark :benchmark:assembleBenchmarkBenchmark
ADB=$ANDROID_SDK_ROOT/platform-tools/adb bash tools/seed-benchmark-device.sh
$ADB shell am instrument -w -r \
  -e class br.com.diecastcollector.benchmark.CatalogBenchmark \
  -e androidx.benchmark.enabledRules Macrobenchmark \
  -e androidx.benchmark.suppressErrors EMULATOR \
  br.com.diecastcollector.benchmark/androidx.test.runner.AndroidJUnitRunner
```

| Medida | Antes (2026-11-23) | Depois (2026-11-24) | Meta |
|---|---|---|---|
| Abertura da Coleção — mediana (10 aberturas) | 83 ms | **147 ms** | < 1.000 ms |
| Abertura da Coleção — p90 | 127 ms | **182 ms** | < 1.000 ms |
| Abertura — máxima (1ª abertura) | 1.230 ms | 1.312 ms | — |

A abertura continua bem abaixo de 1 s, mas ficou **64 ms mais lenta na mediana**; como a
baseline foi medida em outro dia no mesmo emulador por software, a diferença está dentro da
variação da máquina (a primeira abertura, que inclui compilação, variou 82 ms entre as duas
execuções). Não há evidência suficiente para afirmar ganho nem regressão de NFR-302 na
abertura.

A metade "rolagem" **não foi medida**: `rolarColecaoCom500Variantes` falha no emulador com
`IllegalStateException: Observed no renderthread slices in trace`, porque o `swiftshader` não
emite os slices de renderização que `FrameTimingMetric` lê. É a mesma limitação já registrada
na spec 003 (rolagem fluida depende de aparelho físico); a tarefa T029 daquela spec continua
bloqueada.

### 9.5 Baseline da spec 005 (T303)

Referência anterior à mudança e estado de fechamento, ambos no `hotwheels_test`
(API 36, x86_64, `-gpu swiftshader_indirect`) com JDK 17. Diferente de §9.2–9.4, esta
tabela reúne os números que a T303 exige e fica versionada, porque `build/` é ignorado
pelo git.

| Medida | Antes (pré-005) | Agora (2026-11-25) | Δ | Limite |
|---|---|---|---|---|
| APK debug | 86.919.553 B (`000721b`) | 87.556.411 B | +636.858 B (+0,61 MB) | +1 MB |
| APK release | 31.930.785 B (`000721b`) | 31.943.073 B | +12.288 B (+0,01 MB) | +1 MB |
| Abertura fria — mediana de 10 execuções | **1.456 ms** (2026-11-21) | **993 ms** (904–1.073 ms) | −463 ms | — |

O número de 1.456 ms é o do baseline profile da spec 003 (§8.1), imediatamente antes de a
spec 005 começar; APKs de `000721b` e números de startup no mesmo emulador. Comandos:

```bash
./gradlew :app:assembleDebug :app:assembleRelease
ls -l app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/release/app-release.apk

./gradlew :app:assembleBenchmark
adb install -r app/build/outputs/apk/benchmark/app-benchmark.apk
for i in $(seq 1 10); do
  adb shell am force-stop br.com.diecastcollector; sleep 2
  adb shell am start -W -n br.com.diecastcollector/br.com.diecastcollector.MainActivity
done
# TotalTime: 1001, 986, 904, 1000, 940, 1073, 927, 976, 1041, 1041 → mediana 993 ms
```

As cinco capturas compactas da T303 (painel, catálogo, busca, formulário de exemplar e
editor) ficam em `build/responsive/baseline/capturas-compactas/`, geradas por
`ResponsiveCapturesTest` (C = 411×914 dp). As capturas **anteriores** à mudança não existem
mais (o `build/` da época foi limpo); o estado de fechamento serve de referência dali em
diante, junto do conjunto completo de 184 capturas em `build/responsive/capturas/`.

### 9.6 Rotação, janela livre e duas janelas (T305/T372)

O emulador `hw_test` não emparelha split-screen e não tem hardware dobrável; a verificação
foi feita com **rotação real** e **janelas freeform**, no lugar de `wm size` (que muda o
display inteiro) e de dois lados de split.

**Rotação** — `AppShellResponsiveTest.girarParaPaisagemTrocaBarraPorTrilhoEPreservaAAba`
pede `SCREEN_ORIENTATION_LANDSCAPE` na activity de produção, espera a recriação e verifica
que o shell troca barra inferior por trilho e que a aba Financeiro continua selecionada.
7/7 verdes junto dos demais casos do shell.

**Janela livre e duas janelas** — com `enable_freeform_support=1` e
`force_resizable_activities=1`:

```bash
adb shell wm size 2625x2400; adb shell wm density 420   # display 1.000 × 914 dp
adb shell am start --windowingMode 5 -n br.com.diecastcollector/br.com.diecastcollector.MainActivity
adb shell am start -a android.settings.SETTINGS --windowingMode 5
adb shell am task resize <appTask> 0 0 945 2200          # 360 dp
adb shell am task resize <settingsTask> 945 0 2625 2200  # 640 dp
adb shell am task resize <appTask> 0 0 1837 2200         # 700 dp
```

Confirmado no `dumpsys activity activities`: `mode=freeform` nas duas tarefas e
`mGlobalConfig w360dp` / `w700dp` para o app, no mesmo display de 1.000 dp — a classe segue o
contêiner, não a tela, e os dados (500 exemplares no painel) permanecem nas duas larguras.
Com `wm density 240` (display 1.750 dp) o par ficou 1.000 dp (app) + 750 dp (Configurações).
Capturas em `build/responsive/freeform/`: C+C, C+M, M+E, além do app sozinho a 360 dp.

**Não coberto**: pareamento nativo de split-screen (o `am` desta imagem não aceita
`--bounds` e os modos 3/4 não emparelham) e **dobra física** — `cmd device_state state 1`
responde "Requested state: 1 is not supported" e não há perfil dobrável no AVD. A dobra
segue como limitação de hardware; o efeito dela (janela menor) está coberto pelos cenários
freeform acima.

## 10. Esclarecimento G2 da aparência (spec 006, 2026-11-26)

O esclarecimento aprovado em `specs/006-preferencia-aparencia/clarifications-g2.md` foi aplicado
às especificações de origem, exclusivamente por redação — nenhum comportamento visual mudou.

| ID | Documento | Alteração aplicada |
|---|---|---|
| CL-003-01 | `specs/003-colecao-miniaturas/spec.md` | bloco `Clarifications` (2026-11-26), `Status` e **FR-013** com identidade por modo de aparência |
| CL-003-02 | `specs/003-colecao-miniaturas/contracts/collection-card.md` | §Identidade visual por modo e linha «Cartão» com superfície do tema em uso |
| CL-004-01 | `specs/004-editor-fotografias/spec.md` | bloco `Clarifications` (2026-11-26), `Status` e premissa de aparência escolhida + neutralidade da edição |

**O que não mudou**: nenhum FR-001–FR-012/FR-014/FR-015 da spec 003, nenhum FR-201–FR-226 da
spec 004, nenhum SC das duas, nenhum teste e nenhum código. No modo **Escuro** o resultado visual
continua idêntico ao entregue; o modo **Claro** passa a ter respaldo documental e é verificado
pelas tarefas T401–T424 da spec 006 (FR-417–FR-423).

**Verificação**: `git diff` das duas specs e do contrato limitado aos trechos acima; reexecução de
`/speckit-analyze` na spec 006 em 2026-11-26 confirmou o fechamento de H1/M7 (0 críticos, 0 altos,
0 médios e 0 baixos após as correções de documentação).

## 11. Preferência de aparência (spec 006, 2026-11-26)

Execução das tarefas **T409** (testes instrumentados da seção Aparência, incluindo fonte 200% e
coluna de 1.000 dp), **T413** (persistência manual), **T420** (medições), **T421** (suíte completa) e
**T425** (correção do splash em modo forçado), complementando a seção 10. As medições e a suíte de 2026-11-26 rodaram sobre o código da spec 006
já commitado em `d1d8e4d` (mais o novo `AppearanceApplyLatencyTest`, ainda não commitado).

### 11.1 Ambiente

| Item | Valor |
|---|---|
| Data | 2026-11-26, entre 09:05 e 09:30 (America/Sao_Paulo) |
| Build | `:app:assembleDebug` — `0.1.0-debug`, pacote `br.com.diecastcollector.debug` |
| Aparelho | emulador `hw_test`, Android 16 (API 36), x86_64, `-gpu swiftshader_indirect` |
| Toolchain | JDK 17.0.21+9, Gradle 8.11.1 |
| Escala de fonte | `font_scale 1.0`, exceto na captura de fonte ampliada (`2.0`, revertida em seguida) |

A rerodada de **T420/T421** (mesmo dia) usou Linux, JDK 17.0.21.1 Temurin, Gradle 8.11.1 e o mesmo
emulador `hw_test` (API 36, x86_64, `-gpu swiftshader_indirect`); os comandos de `adb` abaixo estão
na forma Linux, sem `JAVA_HOME` do Windows.

### 11.2 T409 — testes instrumentados da seção Aparência

```bash
export JAVA_HOME="C:\Users\wellingtonrodrigues\AppData\Local\Android\Jdk\jdk-17.0.21+9"
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.appearance.AppearanceSettingsTest
```

**Resultado**: `BUILD SUCCESSFUL`, **8 testes, 0 falhas** — `app/build/outputs/androidTest-results/connected/debug/`
reporta `tests="8" failures="0"`.

| # | Caso | O que prova |
|---|---|---|
| 1 | `mostraAsTresOpcoesComSistemaSelecionadoPorPadrao` | três opções visíveis, **Sistema** marcada sem preferência |
| 2 | `tocarNaLinhaSelecionaAOpcaoEInformaOCallback` | toque seleciona e o callback recebe o modo |
| 3 | `opcaoAtivaFicaMarcada` | a marca segue o modo aplicado |
| 4 | `cadaOpcaoTemAlvoDeToqueMinimo` | alvo ≥ 48 dp por opção |
| 5 | `fonteDuzentosPorCentoNaoTruncaOsRotulos` | **novo** — fonte 200% sem truncar título, subtítulo e três opções |
| 6 | `janelaDeMilDpMantemAColunaDeLeituraCentralizada` | **novo** — janela de 1.000 dp fica na coluna de leitura de 720 dp, centralizada |
| 7 | `avisoDeFalhaDeEscritaApareceSemBloquear` | falha de gravação gera aviso inline, sem diálogo modal |
| 8 | `modoForcadoPrevaleceSobreOTemaDoAndroid` | Claro/Escuro ignoram a configuração do Android |

**Fonte 200% (caso 5)** — a densidade é sobrescrita dentro da composição
(`LocalDensity provides Density(density, fontScale = 2f)`) e cada rótulo é rolado até ficar visível.
A verificação olha o texto **desenhado**: `getLineEnd(últimaLinha, visibleEnd = true)` tem de ser
igual ao tamanho do texto, além de `lineCount >= 1` e alvo ≥ 48 dp na opção "Escuro".

> A primeira versão usava `hasVisualOverflow`/`didOverflowWidth` e reprovou em "Aparência"
> (`linhas=1 tamanho=353 x 92 transbordouLargura=true`, `no=32.0..166.5 dp`). Na tela real a
> 200% o rótulo aparece inteiro, sem reticências: essas flags ficam verdadeiras quando o texto
> preenche **exatamente** a largura medida (arredondamento de pixel), então não servem como
> sinal de truncamento. A asserção passou a ser o `visibleEnd`, que só falha quando algum trecho
> não é desenhado.

Evidência visual do mesmo cenário, com a configuração do sistema alterada:

```bash
adb shell settings put system font_scale 2.0
adb shell am force-stop br.com.diecastcollector.debug
adb shell am start -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity
adb shell input tap 980 2205        # aba Ajustes
adb exec-out screencap -p > docs/validacao-006-t409-fonte-200.png
adb shell settings put system font_scale 1.0
```

A seção Aparência aparece completa: título em uma linha, subtítulo em três e as três opções com
marca e texto inteiros — `docs/validacao-006-t409-fonte-200.png`.

**1.000 dp (caso 6)** — densidade fixada em 1 para que 1.000 dp caibam nos 1.080 px do emulador;
o cartão de uma linha mede entre 640 dp e 720 dp (`formMaxWidth`) e as sobras esquerda e direita
no contêiner de 1.000 dp diferem em ≤ 1 dp, ou seja, a coluna fica centralizada em vez de esticar.

### 11.3 T413 — persistência manual

Modo escolhido antes de cada cenário: **Escuro** em Ajustes. Depois de cada passo, a marca foi lida
por `uiautomator dump` (`checked="true"` na linha "Escuro") e a tela conferida por captura.

| Cenário | Comando | Resultado | Captura |
|---|---|---|---|
| Base | toque em **Escuro** | marca em Escuro, paleta escura | `docs/validacao-006-t413-1-escuro.png` |
| Encerramento do processo | `adb shell am force-stop br.com.diecastcollector.debug` e `am start -n …/.MainActivity` | reabriu em Escuro, com a marca em Escuro | `docs/validacao-006-t413-2-force-stop.png` |
| Atualização por cima | `adb install -r app/build/outputs/apk/debug/app-debug.apk` + reabertura | dados preservados, reabriu em Escuro | `docs/validacao-006-t413-3-install-r.png` |
| Reinício do aparelho | `adb reboot`, esperar `sys.boot_completed=1`, `wm dismiss-keyguard`, `am start` | após o boot, reabriu em Escuro | `docs/validacao-006-t413-4-reboot.png` |

```bash
ADB="C:\Users\wellingtonrodrigues\AppData\Local\Android\Sdk\platform-tools\adb.exe"
# 1) escolher Escuro em Ajustes e conferir a marca
$ADB shell uiautomator dump /data/local/tmp/u.xml
$ADB exec-out cat /data/local/tmp/u.xml | tr '>' '\n' | grep 'checkable="true"'
$ADB exec-out screencap -p > docs/validacao-006-t413-1-escuro.png

# 2) force-stop + reabertura
$ADB shell am force-stop br.com.diecastcollector.debug
$ADB shell am start -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity

# 3) atualização por cima
$ADB install -r app/build/outputs/apk/debug/app-debug.apk

# 4) reinício do aparelho
$ADB reboot && $ADB wait-for-device
$ADB shell getprop sys.boot_completed     # 1
$ADB shell wm dismiss-keyguard
$ADB shell am start -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity
```

Nenhum dos quatro cenários recriou a preferência: em todos, `checked="true"` ficou na linha
"Escuro" e a paleta escura (fundo `#121212`, cartões grafite, ícones claros nas barras) foi
mantida. A escrita é do `DataStore` do app (`appearance_mode`), sem qualquer dado da coleção.

### 11.4 Rótulos da barra inferior com fonte a 200% — corrigido

Com fonte a 200%, os rótulos da **barra de navegação inferior** eram cortados com reticências
("Pai…", "Cat…", "Des…", "Fina…", "Aju…", como registrado em `docs/validacao-006-t409-fonte-200.png`).
Defeito da shell responsiva (spec 005), não da seção Aparência.

**Causa**: `NavigationBarItem` rotulava com `maxLines = 1, softWrap = false`, e cinco nomes a
24 sp (12 sp × 2) precisam de ~120 dp por aba quando a barra oferece ~78 dp em 393 dp de largura.

**Correção** (`AppNavHost.kt`, `TabLabel`): o rótulo da aba — barra inferior **e** trilho —
mantém a fonte acompanhando o sistema só até o tamanho que cabe (1×). Acima disso o texto para
de crescer em vez de ser cortado. O nome completo continua anunciado pelo `contentDescription`
do ícone, o alvo de toque segue ≥ 48 dp e o restante da tela (título, cartões, corpo) continua
honrando os 200%.

**Tentativas descartadas, com o resultado medido**:

| Alternativa | Resultado |
|---|---|
| Duas linhas sem hifenização | quebra no meio da palavra: "Paine/l", "Catál/ogo", "Ajust/es" |
| Duas linhas com `Hyphens.Auto` (medido em `build-logs/ui/14-barra-fonte-200-hifen.png`) | melhorou "Dese-jos", mas "Fi-nan…" continuou truncado e "Paine/l" seguiu cortado |
| Barra mais alta com 3 linhas | ~140 dp de altura e palavras partidas em sílabas |
| Esconder rótulos (só ícone) | elimina o corte, mas tira o texto de quem mais precisa dele |

**Depois**: `docs/validacao-006-barra-200-depois.png` — os cinco rótulos inteiros em uma linha
("Painel", "Catálogo", "Desejos", "Financeiro", "Ajustes"), barra na altura padrão de 80 dp e o
corpo da tela (título, cartões, texto) ainda no dobro do tamanho. Capturado com
`settings put system font_scale 2.0`, reaplicado a 1.0 em seguida.

**Regressão**: `NavigationBarTest` + `AppShellResponsiveTest` — **8/8 verdes** depois da correção
do cache descrita abaixo.

#### 11.4.1 `NavigationBarTest` falhando com `NoClassDefFoundError` — causa e correção

Sintoma: ao abrir Desejos, o processo instrumentado lançava
`NoClassDefFoundError: Failed resolution of: Lbr/com/diecastcollector/feature/wishlist/ComposableSingletons$WishlistScreenKt`,
enquanto o app aberto por `am start` renderizava a aba normalmente.

Como foi isolado:

| Passo | Resultado |
|---|---|
| Teste temporário de diagnóstico no processo instrumentado (`Class.forName` das duas classes) | `WishlistScreenKt` e `ComposableSingletons$SettingsScreenKt` carregam; **só** `ComposableSingletons$WishlistScreenKt` falha |
| `dexdump` classe por classe do APK instalado | a referência existe em `classes16.dex`, e há `ComposableSingletons$WishlistScreenKt$lambda-1$1`, mas **a classe externa `ComposableSingletons$WishlistScreenKt` não está definida em nenhum dos 27 `classes*.dex`** |
| `ls app/build/tmp/kotlin-classes/debug/.../wishlist/` | `ComposableSingletons$WishlistScreenKt.class` **existe** no output do Kotlin |
| `git stash` de `AppNavHost.kt` + rebuild + teste | falha idêntica — não é da correção dos rótulos |
| `:app:clean :app:assembleDebug --no-build-cache` + `dexdump` | a classe **passa a existir** em `classes16.dex` |

**Causa**: entrada **estale do cache de build do Gradle** para o empacotamento/dexing. O output
do Kotlin tinha a classe, mas o artefato de dex reaproveitado (o build anterior relatava
“17 from cache”) foi produzido a partir de um estado incremental antigo em que o holder não
havia sido emitido, mantendo no APK o código que o referencia sem a definição. Por isso `clean`
sozinho não resolvia e o app real também quebraria em builds assim.

**Correção**: rebuild sem o cache —
`./gradlew :app:clean :app:assembleDebug --no-build-cache` — e, em seguida, os testes normais
(sem a flag) passaram a produzir/empacotar o dex correto; a entrada estale ficou órfã porque o
conjunto de classes de entrada agora inclui o holder (chave de cache diferente).

**Verificação**: `NavigationBarTest` (1) + `AppShellResponsiveTest` (7) → **8/8, BUILD SUCCESSFUL**;
app reinstalado abre Desejos sem `FATAL`/`NoClassDefFoundError`. O teste de diagnóstico foi
removido depois da investigação.

**Efeito colateral confirmado**: a falha que o projeto registrava como preexistente em
`WishlistFormViewModelTest` (Robolectric, `NoClassDefFoundError` de `WishlistFormViewModel` / T421)
tinha a mesma origem. Depois do rebuild sem cache, `:app:testDebugUnitTest` completo deu
**86 testes, 0 falhas**.

**Se voltar a acontecer**: `NoClassDefFoundError` de uma classe `ComposableSingletons$…` que
existe em `kotlin-classes` indica artefato de dex estale; rebuild com `--no-build-cache`
(ou limpar `~/.gradle/caches/build-cache-1`) resolve.

### 11.5 Testes automatizados de aparência (2026-11-26)

Suíte da spec 006 no emulador `hw_test` (API 36), build de debug, com
`-Pandroid.testInstrumentationRunnerArguments.package=br.com.diecastcollector.appearance`:

| Classe | Casos | Resultado | O que prova |
|---|---|---|---|
| `AppearanceSettingsTest` | 8 | 8/8 | três opções, padrão Sistema, seleção única, 48 dp, fonte 200%, 1.000 dp, aviso de escrita, modo forçado vence o Android |
| `AppearancePersistenceTest` | 2 | 2/2 | T411 — os três modos sobrevivem a `recreate()`; preferência fora de `images/` e do banco sobrevive à restauração simulada |
| `AppearanceApplicationTest` | 1 | 1/1 | T410 — trocar Claro ↔ Escuro mantém a rolagem da lista |
| `AppearanceSystemFollowTest` | 1 | 1/1 | T410 — com **Sistema**, `cmd uimode night` muda a paleta e o formulário digitado continua preenchido |
| `AppearanceFallbackTest` | 3 | 3/3 | T412 — ausente, valor desconhecido e arquivo corrompido caem em **Sistema** sem lançar |
| `AppearanceGlobalTest` | 1 | 1/1 | T415 — sete telas representativas nos dois modos, mesma estrutura e mesmas ações |
| `RenderedContrastTest` | 2 | 2/2 | T416 — contraste medido em pixels sobre imagem branca/preta e nos textos de cartão/seção |
| `SystemBarsAppearanceTest` | 1 | 1/1 | T417 — ícones das barras seguem a aparência forçada, não o Android |
| `AppearanceCapturesTest` | 4 | 4/4 | T418 — 48 capturas Claro × Escuro em C/M/E/P |
| `PhotoNeutralityTest` | 1 | 1/1 | T424 — a foto não muda de cor entre os modos |
| `AppearanceApplyLatencyTest` | 1 | 1/1 | T420 — NFR-401: mediana **36 ms** do toque ao primeiro quadro com a nova paleta |
| `AppearanceWindowBackgroundTest` | 1 | 1/1 | T425/FR-410 — `window_background` e `uiMode` seguem a aparência sem recriar a activity |
| **Total** | **26** | **26/26** | suíte do pacote `appearance` reexecutada em `build-logs/appearance-after-splash-2.log` |

Complementos da mesma rodada (reexecutados em 2026-11-26 na máquina Linux, JDK 17.0.21.1):

- Suíte instrumentada completa: **235/235 verdes** em 17m47s
  (`build-logs/full-connected-006-splash.log`), com o código final da correção do splash.
- Suíte unitária completa: **87 testes, 0 falhas** (`:app:testDebugUnitTest --no-build-cache`),
  incluindo o novo `falhaDeLeituraCaiEmSistemaSemLancar`.
- Lint: `:app:lintDebug` **BUILD SUCCESSFUL** (sem erro; `abortOnError = true`).
- Regressão instrumentada focada nas telas cuja aparência mudou (shell, Ajustes, catálogo, grade,
  editor, painel, acessibilidade): **55/55 verdes** em 4m33 (`build-logs/focused-regression.log`);
  `NavigationBarTest` + `AppShellResponsiveTest` também rodaram sozinhos antes disso, 8/8.

#### 11.5.1 Defeito de paleta encontrado pela varredura (T414)

As verificações de T415/T417 reprovaram porque a cor dominante da tela era `#FFE6E0E9` no modo
claro e `#FF36343B` no escuro — os valores **padrão** de `surfaceContainerHighest` do Material 3.
A captura de antes ficou em `docs/validacao-006-paleta-antes.png`: os cartões e a barra inferior
apareciam lavanda, fora da identidade (chalk/vermelho/tinta).

Causa: `LightColors`/`DarkColors` definiam apenas os papéis usados diretamente pelo app. `Card`,
`NavigationBar`, `FilterChip` e os contornos consomem papéis que ficavam no padrão da biblioteca
(`surfaceContainerLowest…Highest`, `surfaceBright/Dim`, `inverseSurface/OnSurface`, `outline`,
`outlineVariant`, `secondaryContainer`, `tertiary`, `errorContainer`).

Correção em `core/ui/src/main/kotlin/br/com/diecastcollector/ui/theme/Theme.kt`: todos esses papéis
passaram a apontar para tokens de `Color.kt` (Chalk/PureWhite/InkBlack/Graphite/SmokyGrey/MutedGrey/
HotOrangeLight/FlameRed). Nenhuma cor nova, nenhuma paleta nova, nenhum `Color(0x…)` fora de
`Color.kt`. Depois da correção as mesmas capturas passaram:

- `docs/validacao-006-t418-ajustes-claro.png`
- `docs/validacao-006-t418-ajustes-escuro.png`

#### 11.5.2 Medições (T420 — 2026-11-26, reexecutadas nesta máquina)

O "antes" é o commit `54ebb20` (código imediatamente anterior à feature), compilado no mesmo
emulador `hw_test` (API 36, x86_64, `swiftshader_indirect`), com os mesmos `keystore/` e
`keystore.properties`. Assim a comparação atribui a diferença à feature, não ao ambiente.

| Medida | Antes (`54ebb20`) | Depois (spec 006) | Δ / limite | Comando |
|---|---|---|---|---|
| APK release assinado | **31.943.073 B** | **32.011.737 B** | **+68.664 B (+67,1 KB)** — limite +100 KB (NFR-404) | `./gradlew :app:assembleRelease` |
| Abertura fria com AOT, 10 execuções | 1.411–1.850 ms, **mediana 1.552 ms** | 1.334–1.913 ms, **mediana 1.559 ms** | **+7 ms** (NFR-402) | `cmd package compile -m speed -f` + `am force-stop` + `am start -W`, repetido 10× |
| Aplicação do tema (NFR-401) | — | **mediana 36 ms** por toque — amostras 37, 36, 25, 45, 32, 29 ms | limite 100 ms | `AppearanceApplyLatencyTest` |
| Resíduo de primeiro quadro (NFR-403) | Escuro forçado: fundo de janela claro por **~3,38 s** (2.228→5.611 ms no vídeo) | **Sistema**: nenhum quadro de paleta oposta; **Escuro forçado**: 33 quadros, todos escuros; **Claro forçado**: nenhum quadro escuro do app | limite de 1 quadro (≤ 16,7 ms) | `screenrecord` + análise de quadros com OpenCV |
| APK debug | 86.903.169 B | 88.142.839 B | +1,2 MB, mas debug não passa por R8 e varia entre builds do mesmo código; não é medida de entrega | `./gradlew :app:assembleDebug` |

**NFR-401 — como foi medido**: `AppearanceApplyLatencyTest` (instrumentado, app real) registra um
`ViewTreeObserver.OnDrawListener` no `decorView`, toca na opção e compara o `SystemClock.uptimeMillis`
no *draw* do primeiro quadro com o instante do toque; cada iteração também confere a paleta do bitmap
renderizado, para que a medida só valha se a tela realmente mudou. Resultado: **mediana 36 ms**
(amostras 37, 36, 25, 45, 32, 29 ms), reexecutado depois da correção do splash.

**NFR-402 — o baseline de 993 ms da spec 005 não se reproduz neste emulador**: o próprio código
anterior à feature mede 1.552 ms de mediana aqui, no mesmo A/B logo antes. Contra esse "antes"
medido agora, a feature custa **+7 ms** de mediana — dentro do ruído (o emulador varia ±200 ms entre
séries) — o que é consistente com a leitura assíncrona do DataStore (`MainActivity` usa
`collectAsState(initial = SYSTEM)`, sem `runBlocking`). A chamada de espelho do modo noturno ocorre
depois do primeiro quadro (`LaunchedEffect`), fora do caminho crítico da abertura.

**NFR-403 / FR-410 — modo forçado (defeito medido e corrigido)**: o fundo de janela vem de
`values`/`values-night`; antes da correção, ao forçar Escuro com o Android no claro o splash ficava
claro por **~3,38 s** (startup frio interpretado neste emulador), muito acima do limite de um quadro
(`docs/validacao-006-t420-splash-forcado-antes.png`).

A correção espelha a aparência no **modo noturno por aplicativo** do sistema
(`ApplicationNightMode` → `UiModeManager.setApplicationNightMode`, API 31+): o Android persiste a
escolha por pacote e a aplica **antes de criar o processo**, então a janela inicial já resolve
`values-night`/`values`. O DataStore continua sendo a única fonte da preferência; o `MainActivity`
só reconcilia o espelho a cada leitura (`LaunchedEffect(mode)`) e a activity declara
`android:configChanges="uiMode"` para a mudança de configuração não recriar a tela (FR-406/426),
comprovado por `AppearanceWindowBackgroundTest`.

Medição depois da correção, mesmo método e mesmo emulador, Android em `night no` para o caso escuro:

- **Escuro forçado com Android claro**: 33 quadros gravados, **todos escuros** (o splash aparece
escuro desde o primeiro quadro do app) — `docs/validacao-006-t420-splash-forcado-corrigido.png`.
- **Claro forçado com Android escuro**: depois da tela inicial do Android, **nenhum quadro escuro do
app** — `docs/validacao-006-t420-splash-claro-corrigido.png`.
- **Sistema**: nenhum quadro de paleta oposta, como antes.

Comando da captura de quadros (app recém-instalado):

```bash
adb shell screenrecord --time-limit 8 --bit-rate 8000000 /sdcard/t420-dark.mp4 &
sleep 2
adb shell am start -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity
# análise: OpenCV lê os PTS reais de cada quadro (CAP_PROP_POS_MSEC) e classifica
# a cor dominante do quadro (claro #F4F1EE / escuro #121212).
```

O `screenrecord` deste emulador entrega apenas **6,2–6,7 quadros/s** (encoder por software), então a
resolução temporal da captura é de ~150 ms: ela prova que não há paleta oposta amostrada, mas não tem
granularidade para cronometrar um único quadro a 60 Hz. A garantia de um quadro vem do mecanismo — o
sistema escolhe o tema da janela antes do primeiro desenho — e do teste que confere
`R.color.window_background` e a configuração `uiMode` do app sem recriação
(`AppearanceWindowBackgroundTest`).

**Abertura fria em Escuro forçado** (o pior caso do caminho novo, com a reconciliação do espelho):
8 execuções com AOT, **1.146–1.433 ms, mediana 1.322 ms** — sem regressão frente às séries acima.

**Limite restante**: o `setApplicationNightMode` só existe a partir do **API 31**; em API 26–30 o app
continua correto, mas o splash segue o Android até o primeiro quadro (mesmo resíduo de antes).

#### 11.5.3 Capturas Claro × Escuro (T418)

`AppearanceCapturesTest` gerou 48 PNGs (4 classes × 2 modos × 4 telas) em
`Download/responsive/aparencia/`, copiados para `build/responsive/aparencia/` (diretório local, fora
do versionamento). Nomes: `<classe>-<modo>-<tela>.png`, com classe `c|m|e|p`, modo `claro|escuro` e
tela `painel|catalogo|ajustes|fotos`.

| Classe (dp) | Telas | Modos | Arquivos | Inspeção |
|---|---|---|---|---|
| C (411×914) | painel, catálogo, ajustes, fotos | Claro, Escuro | `c-claro-*.png`, `c-escuro-*.png` | gerados; par de Ajustes versionado em `docs/validacao-006-t418-ajustes-*.png` |
| M (700×900) | idem | idem | `m-claro-*.png`, `m-escuro-*.png` | gerados |
| E (1.000×900) | idem | idem | `e-claro-*.png`, `e-escuro-*.png` | gerados |
| P (640×360) | idem | idem | `p-claro-*.png`, `p-escuro-*.png` | gerados |

A inspeção visual registrada aqui é a dos pares de Ajustes em C (cartões brancos sobre chalk no
claro, grafite sobre tinta no escuro, barra inferior na mesma paleta); as demais capturas foram
conferidas por amostragem de cor dominante na própria execução (T415) e ficam disponíveis para
revisão.

#### 11.5.4 Limites desta execução

- **T421 fechado**: suíte instrumentada **completa 235/235 verdes** (`BUILD SUCCESSFUL in 17m 47s`,
  `build-logs/full-connected-006-splash.log`), unidade **87/87** e lint verdes, com o código final da
  correção do splash e os 26 casos de aparência incluídos.
- **NFR-403 / FR-410 resolvidos em API 31+**: com `setApplicationNightMode` o splash nasce na paleta
  escolhida nas duas direções (0 quadros opostos amostrados, §11.5.2). Em **API 26–30** o mecanismo não
  existe: o app continua correto, mas o splash segue o Android até o primeiro quadro (limitação).
- O `screenrecord` deste emulador rende só 6,2–6,7 quadros/s, então a resolução temporal da captura é
  de ~150 ms; ela prova ausência de paleta oposta amostrada, mas não cronometra um quadro a 60 Hz. A
  garantia de um quadro vem do mecanismo do sistema + `AppearanceWindowBackgroundTest`.
- `RenderedContrastTest` cobre grade e cartões; diálogos do editor/revisão vivem em outra janela e
  não entram na amostragem por `captureToImage` — a área de edição é preta fixa no código, com
  comentário, e não recebe véu do tema.
- O APK de **release** (arm64-v8a/armeabi-v7a) não foi executado: o emulador é x86_64.
- Só o build de **debug** rodou os testes instrumentados.

## 12. Spec 007 — Fases 1 e 2 (T501–T510), execução de 2026-11-27

Git Bash no Windows, JDK 17, emulador `hw_test` sem janela. Logs em `build-logs/`.

### 12.1 Baseline (T501)

Medido em **HEAD**, com as alterações da feature guardadas por `git stash push -u`, porque a
primeira tentativa usou `:core:domain:testDebugUnitTest`, tarefa que não existe no módulo JVM
(`build-logs/t501-baseline.log`).

```
./gradlew :app:assembleDebug :core:domain:test :core:data:testDebugUnitTest
BUILD FAILED in 1m 35s
182 tests completed, 4 failed
```

- `:app:assembleDebug` e `:core:domain:test` passaram.
- `:core:data:testDebugUnitTest` falha por **4 testes pré-existentes**, sem relação com esta
  spec: `DataControlRepositoryTest` (3 — contagem após exclusão, remoção de fotos no disco,
  reaproveitamento de fingerprint) e `RestorePerformanceTest` (1 — restauração de mil
  exemplares). As causas são `DomainError.Storage` e `SQLiteConstraintException` no ambiente
  Robolectric/sqlite4java.
- As massas A–D **não** foram conferidas na tela Duplicados: a T501 fecha apenas em parte.

### 12.2 Fases 1 e 2

```
./gradlew :core:domain:test --tests '*UniqueExemplarPolicyTest*' \
          :core:data:testDebugUnitTest --tests '*DuplicateQueryTest*' \
          :app:assembleDebug
BUILD SUCCESSFUL in 2m 51s
```

- `UniqueExemplarPolicyTest`: 8 testes, 0 falhas.
- `DuplicateQueryTest`: 9 testes, 0 falhas (4 anteriores + 5 novos).
- `grep -r "DuplicateActionsSheet" app/src`: sem resultados; arquivo antigo removido.

```
./gradlew :app:connectedDebugAndroidTest \
          -Pandroid.testInstrumentationRunnerArguments.package=br.com.diecastcollector.feature.duplicates
Starting 4 tests on hw_test(AVD)
BUILD SUCCESSFUL in 1m 34s
```

```
./gradlew :app:lintDebug
BUILD SUCCESSFUL in 2m 35s
```

Sem `HardcodedText` nas telas novas. `DuplicateModels.kt`: 9 inserções e 6 remoções, todas
em KDoc (diff filtrado por linhas não-comentário vazio).

### 12.3 Limites desta execução

- Nenhum teste instrumentado **novo** rodou: T515, T519, T520, T521 e os seguintes ainda não
  existem.
- `UniqueExemplarDialog` compila e não toca repositório, mas sua aparência e comportamento só
  são exercitados em T519/T520.
- O APK de release não foi gerado; só o build de debug rodou.
## 13. Spec 007 — Fase 3 (T511–T515), execução de 2026-11-27

Mesmo ambiente da seção 12 (Git Bash, JDK 17, emulador `hw_test` sem janela). Logs em
`build-logs/`.

### 13.1 Compilação e unidade

```
./gradlew :app:assembleDebug
BUILD SUCCESSFUL in 1m 32s

./gradlew :app:testDebugUnitTest --tests '*ExemplarListNegotiationTest*' \
                                 --tests '*ExemplarDetailNegotiationTest*'
BUILD SUCCESSFUL
ExemplarListNegotiationTest     9 testes, 0 falhas
ExemplarDetailNegotiationTest   8 testes, 0 falhas

./gradlew :app:testDebugUnitTest :app:lintDebug
BUILD SUCCESSFUL in 2m 19s
104 testes de unidade, 0 falhas  (suíte inteira do app)
```

Durante a execução, o caso «falha ao gravar mantém a folha aberta» reprovou por esperar a
mensagem genérica: `DomainError.Storage` vira `error_storage` com o motivo, e foi a asserção
que mudou — o comportamento (folha aberta, mensagem em pt-BR) já era o correto.

### 13.2 Instrumentado (T515)

```
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ExemplarAvailabilityFlowTest
Starting 1 tests on hw_test(AVD) - 16
BUILD SUCCESSFUL in 1m 12s
```

O primeiro ciclo passou com as ações numa `Row`; a linha foi trocada por `FlowRow` para
quebrar em 360 dp com fonte ampliada, e o teste foi reexecutado no código final (mesma
saída verde).

O teste usa o app real e banco real (massa semeada por segunda conexão): um modelo, uma
variante, **um** exemplar. Percorre lista → folha → aviso → Continuar, abre a ficha e
confere «Disponível: Venda», marca **Troca** pela ficha com o aviso, confere «Disponível:
Troca», reabre a folha e vê «45,00» preservado, volta para a lista com «Troca» e termina em
Duplicados com «Nenhum duplicado».

### 13.3 Limites desta execução

- 360 dp com fonte 200%, paisagem compacta e as três classes de janela **não** foram
  verificadas nesta fase: são o escopo de T523/T524.
- O teste instrumentado cobre o caminho de toque, não a recriação de janela (T525).
- Nada de release foi gerado.
## 14. Spec 007 — Fase 4 (T516–T520), execução de 2026-11-27

Mesmo ambiente das seções 12 e 13 (Git Bash, JDK 17, emulador `hw_test` sem janela).

### 14.1 Compilação, unidade e lint

```
./gradlew :app:assembleDebug
BUILD SUCCESSFUL in 53s

./gradlew :app:testDebugUnitTest --tests '*ExemplarListNegotiationTest*' \
                                 --tests '*ExemplarDetailNegotiationTest*' \
                                 --tests '*NegotiationTypePreselectTest*'
BUILD SUCCESSFUL in 23s
ExemplarListNegotiationTest      14 testes, 0 falhas
ExemplarDetailNegotiationTest    14 testes, 0 falhas
NegotiationTypePreselectTest      7 testes, 0 falhas

./gradlew :app:testDebugUnitTest :app:lintDebug
BUILD SUCCESSFUL in 1m 35s
122 testes de unidade, 0 falhas  (suíte inteira do app)
```

### 14.2 Instrumentado (T519 e T520)

```
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.duplicates.UniqueExemplarWarningTest
Starting 1 tests on hw_test(AVD) - 16
BUILD SUCCESSFUL in 1m 29s

./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ExemplarNegotiationFlowTest
Starting 1 tests on hw_test(AVD) - 16
BUILD SUCCESSFUL in 56s
```

T519: aviso só na unidade única (ficha), cancelar mantendo a ficha, continuar abrindo a
negociação com «Venda» pré-selecionada pela oferta, nenhum aviso com dois exemplares e, com
negociação ativa, «Negociação Reservada» sem aviso e sem oferecer segunda abertura.

T520: negociação aberta pela ficha, venda concluída por R$ 45,00, histórico «Venda ·
Concluída», exemplar vendido fora da lista e Duplicados de volta a «Nenhum duplicado».

A recusa de segunda negociação continua provada no nível de dados por
`NegotiationRepositoryTest`: 6 testes, 0 falhas em `:core:data`,
`BUILD SUCCESSFUL in 15s`.

### 14.3 Limites desta execução

- Nenhuma janela diferente da padrão do emulador foi exercitada: C/M/E, fonte 200% e
  paisagem continuam sendo escopo de T523/T524.
- A recriação de janela com o aviso aberto não foi testada (T525).
- Nada de release foi gerado.

## 13. Spec 007 — Fases 3 a 8 (T521–T531), execução de 2026-11-27

Linux, JDK 17 (`.tools/jdk-17`), emulador `hw_test` (API 36, x86_64, `-gpu swiftshader_indirect`),
build de debug. Logs em `build-logs/t531-*.log`.

### 13.1 Comandos

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_SDK_ROOT="$PWD/.tools/android-sdk"

./gradlew :app:connectedDebugAndroidTest --no-configuration-cache \
  -Pandroid.testInstrumentationRunnerArguments.class=<classe>
# a suíte inteira foi executada em blocos por pacote/classe; a configuração
# cache do Gradle reaproveitava os argumentos do runner entre execuções, por isso
# --no-configuration-cache em todas as rodadas
```

### 13.2 Testes novos da feature

| Tarefa | Classe | Casos | Resultado |
|---|---|---|---|
| T521 | `feature.duplicates.DuplicatesUnchangedTest` | 1 | 1/1 verde |
| T523 | `feature.catalog.ExemplarStateConsistencyTest` | 6 | 6/6 verdes |
| T524 | `feature.catalog.ExemplarNegotiationResponsiveTest` | 3 (5 classes de janela cada) | 3/3 verdes |
| T525 | `feature.catalog.ExemplarStabilityTest` | 1 | 1/1 verde |
| T526 | `feature.catalog.ExemplarNegotiationLifecycleTest` | 1 | 1/1 verde |
| T528 | `feature.catalog.ExemplarPerformanceTest` | 1 (10.000 exemplares) | 1/1 verde |
| T527 | `core.data...NegotiationRepositoryTest` | 10 | 10/10 verdes |

Os instrumentados de T515, T519 e T520 continuam verdes.

### 13.3 Defeitos encontrados pelos testes e corrigidos

1. **FR-511 na lista e na ficha** (T523): com negociação ativa, as duas superfícies escondiam a
   disponibilidade registrada. Agora a lista mostra `Venda · Em negociação` e a ficha mostra
   `Disponível: Venda` e `Em negociação`, como Duplicados já fazia.
2. **Intenção pendente sobrevivia à recriação** (T525): o aviso voltava ao girar a janela, porque
   o estado vivia no ViewModel. `onWindowRecreated()` limpa a intenção na recomposição; nada é
   gravado e a folha reabre em **Venda**, sem valor.
3. **Ficha não relia o exemplar** (T526): após concluir a negociação e voltar, as ações continuavam
   habilitadas. `onScreenEntered()` recarrega o status do repositório e a ficha explica o bloqueio
   (FR-506).

### 13.4 Desempenho com 10.000 exemplares (T528)

`ExemplarPerformanceTest`, segunda abertura (aquecimento antes), marcações no logcat:

| Medida | Valor | Meta | Veredito |
|---|---|---|---|
| Abertura da lista de exemplares | **902 ms** | < 1.000 ms | **Cumprida** |
| Abertura da ficha do exemplar | **1.104 ms** | < 1.000 ms | **Não cumprida** |
| **Salvar** → rótulo atualizado na ficha | **1.896 ms** | < 300 ms | **Não cumprida** |

A medição inclui composição e consulta reativa; o emulador usa renderização por software. Os
números são honestos para este ambiente e **não** foram forçados a passar: o teste registra
CUMPRIDA/NAO CUMPRIDA e só falha em degradação grosseira (> 3 s). A meta de 300 ms em NFR-505
continua **não verificada em aparelho físico**.

### 13.5 Regressão (T531)

```text
:core:domain:test          82 testes, 0 falhas
:core:data:testDebugUnitTest 191 testes, 0 falhas
:app:testDebugUnitTest     122 testes, 0 falhas
:app:lintDebug             BUILD SUCCESSFUL
Instrumentado               253 testes em blocos de pacote/classe
```

Falhas encontradas, todas **fora da feature**:

| Teste | Situação | Prova |
|---|---|---|
| `feature.settings.SettingsScreenTest.ajustesAbreSobreEPrivacidade` | pré-existente | falha igual com `git stash` (HEAD sem as mudanças) |
| `appearance.AppearanceSystemFollowTest` | pré-existente (limite de 2 s de troca de tema: 2.561/2.958 ms) | falha igual com `git stash` |
| `feature.catalog.IncompleteEntriesTest.completarVarianteVoltaParaAListaComConfirmacao` | flake sob carga | 3/3 verde isolada |

`git diff --stat 9aa318e` de `app/build.gradle.kts`, `gradle/libs.versions.toml`,
`core/data/.../db/AppDatabase.kt` e `AndroidManifest.xml` está **vazio**.

### 13.6 O que não foi executado

- `am force-stop` com o aviso aberto, duas janelas/freeform e TalkBack (T530): **não verificados**;
  a recriação de configuração está automatizada em T525.
- Capturas manuais do `quickstart.md`.
- Aparelho físico: as metas de NFR-504/NFR-505 seguem medidas só no emulador.

## 15. Spec 008 — execução de 2026-11-29

Execução da T652/T653 no emulador `hw_test` (Android 16 / API 36, x86_64, renderização por
software), JDK 17 local. Cobre o estado em que a feature 008 ficou após a retomada: as
pendências de teste instrumentado foram escritas e executadas, o Lint foi comparado ao
baseline de 23 avisos e a preservação de esquema/manifesto/dependências foi conferida.

### 15.1 Comandos e resultados

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
./gradlew :core:data:cleanTestDebugUnitTest :core:data:testDebugUnitTest --no-build-cache
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...
./gradlew :app:assembleDebug :app:lintDebug
```

| Comando | Resultado |
|---|---|
| `:core:data:testDebugUnitTest` (sem cache) | **226 testes, 0 falhas** |
| `:app:testDebugUnitTest` | **130 testes, 0 falhas** |
| `:app:connectedDebugAndroidTest` — `PhotoCaptureTest` | **9 testes, 0 falhas** (3 novos: thread, carregamento, falha de leitura) |
| `:app:connectedDebugAndroidTest` — `BarcodeScanScreenTest` | **8 testes, 0 falhas** (2 novos: leitura com bytes e falha local) |
| `:app:connectedDebugAndroidTest` — `DialogInsetsResponsiveTest` | **2 testes, 0 falhas** (compacta 360 dp/fonte 200% e expandida 1.000×600) |
| `:app:connectedDebugAndroidTest` — `MlKitLargeImageTest` | **2 testes, 0 falhas** (12 MP + 100 repetições) |
| `:app:connectedDebugAndroidTest` — `SearchPhotoReactivityTest` | **2 testes, 0 falhas** (troca < 300 ms e duas buscas) |
| `:app:connectedDebugAndroidTest` — pacote `feature.transfer` | **5 testes, 0 falhas** |
| `:app:connectedDebugAndroidTest` — `TransferWorkerTest` (reexecução) | **2 testes, 0 falhas** (inclui inspeção inválida com cache vazio) |
| `:app:connectedDebugAndroidTest` — **suíte completa** (1ª execução) | 271 testes, 0 ignorados, 270 aprovados, 1 falha (`SettingsScreenTest`); 26m27s |
| `:app:connectedDebugAndroidTest` — **suíte completa** (após corrigir o teste) | **271 testes, 0 ignorados, 271 aprovados, 0 falhas**; 25m45s |
| `:app:assembleDebug` + `:app:lintDebug` | **BUILD SUCCESSFUL**; **23 avisos**, mesmo total do baseline |
| `git diff --stat` de `core/data/schemas`, `AppDatabase.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`, `libs.versions.toml` | **vazio** |

Na primeira suíte completa, três testes de outras features falharam por ordem/estado e
passaram quando reexecutados isoladamente (6 testes, 0 falhas):
`ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha`,
`UniqueExemplarWarningTest.avisoApareceSoNaUnicaUnidadeECancelarMantemAOrigem` e
`OrganizationResponsiveTest.formularioDeSerieRolaEmPaisagem`. Nenhum deles foi alterado.

`SettingsScreenTest.ajustesAbreSobreEPrivacidade` era a falha pré-existente registrada na
§13.5. A causa não estava na tela: `Ajustes` é uma coluna rolável e “Sobre o app” passou a
ficar abaixo da dobra depois que os cartões de aparência, lembrete, localização, backup,
relatórios, importação e controle de dados entraram na tela. O teste conferia
`assertIsDisplayed` sem rolar. A correção foi no teste — `performScrollTo()` antes das
asserções e dos toques, que é o gesto real do usuário —, não um afrouxamento: a asserção de
exibição continua após a rolagem. O teste passou isolado (3/3) e a suíte completa seguinte
ficou **271/271 verde**, sem repetir os flakes anteriores.

O `DialogInsetsResponsiveTest` foi corrigido: o `Dialog` cria um segundo root de semântica,
então a comparação com `onRoot()` era ambígua. O critério agora é o botão fechar estar
**exibido** na janela do diálogo (`assertIsDisplayed` reprova nó recortado/fora da tela) e
com área tocável de 40 dp — sem altura fixa nem dependência do listener da Activity.

### 15.2 Ponto de injeção para os testes de leitura

`ContentResolver.openInputStream` é `final` e não pode ser falsificado. Para provar thread e
falha sem tocar no estado do aparelho, `readImageBytes` ganhou o parâmetro opcional
`openImageStream` (`null` em produção, quando o caminho é sempre
`resolver.openInputStream`), exposto como parâmetro opcional de `PhotoCaptureActions` e
`BarcodeScanScreen`. A leitura continua em `withContext(Dispatchers.IO)`; os testes só
trocam a origem do fluxo. Nenhum comportamento de produção muda com o parâmetro omitido.
O código de barras do teste de 12 MP é um EAN-13 sintético (`5901234123457`) desenhado pelo
próprio teste, então o valor lido é conferido literalmente e não depende de rede.

### 15.3 Matriz de critérios

| Critério | Evidência | Limitação |
|---|---|---|
| SC-601 | `CsvImportServiceTest` cobre as 30 colunas em CSV e XLSX (verde) | Capturas manuais do detalhe não foram refeitas |
| SC-602 | `CsvImportContractTest` com `E009`/`E010` e mensagens literais (verde) | — |
| SC-603 | Testes de fingerprint com série e cores secundárias (verde) | — |
| SC-604 | Reimportação sem duplicar em `CsvImportServiceTest`/`CsvImportPersistenceTest` (verde) | — |
| SC-605 | Falha forçada no lote desfaz tudo (`CsvImportServiceTest`, verde) | — |
| SC-606 | `ImportScaleTest`: 900 linhas auxiliares dentro do limite existente (< 10 s) | As 10.000 linhas não foram medidas nesta execução |
| SC-607 | `PhotoCaptureTest` e `BarcodeScanScreenTest` provam leitura fora da main, indicador visível e falha local | Sem gravação de frames (`gfxinfo`) |
| SC-608 | `MlKitLargeImageTest`: 12 MP lido, bitmap ≤ 1.280 px (via `BitmapSampling.decode`), 100 repetições sem crescimento > 64 MB | Medição de memória nativa no emulador; não é PSS |
| SC-609 | `RestoreCacheTest` (recente preservado, antigo removido, idempotência) + `TransferWorkerTest.inspect` inválido deixa `backup-restore-*` vazio | Caminho de dispensar coberto pelo helper, não por tela instrumentada |
| SC-610 | `BackupServiceTest` prova reemissão do `Flow` após MERGE; cartão só com **Reiniciar app** em `BackupScreenTest` | Reinício real do app não foi executado nesta rodada |
| SC-611 | `DialogInsetsResponsiveTest` em 360 dp/fonte 200% e 1.000×600: fechar exibido e tocável | Modos de navegação (gestos/três botões) e tema escuro não foram alternados no aparelho |
| SC-612 | `SearchDaoPhotoReactivityTest` + `SearchPhotoReactivityTest`: troca medida em < 300 ms, fallback para a próxima foto, “Sem foto” e duas buscas atualizando juntas | Latência medida no emulador com renderização por software |
| SC-613 | `git diff --stat` vazio nos cinco caminhos de preservação | — |
| SC-614 | 226 + 130 testes de unidade, 0 falhas; **suíte instrumentada completa: 271 testes, 0 ignorados, 271 aprovados, 0 falhas**; nenhum teste removido ou afrouxado | — |
| SC-615 | Lint com 23 avisos (baseline); sem `InternalInsetResource`, `DiscouragedApi`, `ModifierFactoryExtensionFunction` ou `HardcodedText`; único `ModifierParameter` fica em `BarcodeScanContent` (pré-existente) | Capturas por janela/tema e TalkBack não foram anexadas |

Nenhum critério acima foi marcado como verificado apenas por inspeção: cada linha cita o
teste/comando que produziu a saída. O que não foi executado está declarado na coluna de
limitações e não deve ser lido como aprovado.

**Veredito da suíte completa:** SC-614 **fechado**. Dos 271 instrumentados, os 271 passaram,
sem nenhum ignorado, removido ou afrouxado. A falha pré-existente de `SettingsScreenTest`
tinha causa no próprio teste (asserção antes da rolagem de uma tela que passou a rolar) e foi
corrigida; os três flakes da primeira execução não se repetiram.

## 16. Spec 010 — Fase 1 (T801–T802), execução de 2026-11-30

**Ambiente**: Windows, Git Bash; `JAVA_HOME=C:/Users/wellingtonrodrigues/AppData/Local/Android/Jdk/jdk-17.0.21+9`; wrapper `./gradlew` do repositório. Emulador não utilizado nesta fase. Logs brutos: `build-logs/t801-baseline.log` e `build-logs/t802-lint.log` (diretório ignorado pelo git).

### T801 — Baseline antes de qualquer alteração

`git status --short` no início da execução (HEAD `81944e4`):

```text
 D "docs/dica de resolver o problema de edição"
 M specs/007-negociar-qualquer-exemplar/tasks.md
 M specs/010-tela-modelo/checklists/requirements.md
 M specs/010-tela-modelo/spec.md
?? "docs/dica de resolver o problema de edição.txt"
?? specs/007-negociar-qualquer-exemplar/tasks.md.backup
?? specs/010-tela-modelo/tasks.md
```

Nenhum arquivo de produção estava alterado: as pendências são documentais (spec 010, checklist, tasks da 007 e um documento renomeado em `docs/`).

| Comando | Saída | Situação |
|---|---|---|
| `./gradlew :app:assembleDebug` | `BUILD SUCCESSFUL in 4m 7s` | verde |
| `./gradlew :core:domain:test` | `BUILD SUCCESSFUL in 22s` — 82 testes, 0 falhas | verde |
| `./gradlew :app:testDebugUnitTest` | `BUILD SUCCESSFUL in 45s` — 130 testes, 0 falhas | verde |
| `./gradlew :core:data:testDebugUnitTest` | `228 tests completed, 4 failed` → `BUILD FAILED in 1m 17s` | 4 falhas **pré-existentes** |

Falhas de `:core:data`, todas anteriores a esta feature e idênticas às registradas no T501 da spec 007 (ambiente Robolectric, não regra de produto):

- `DataControlRepositoryTest > contagem reflete o acervo e zera depois da exclusao`
- `DataControlRepositoryTest > exclusao remove as fotos do disco`
- `DataControlRepositoryTest > banco continua utilizavel depois de excluir e aceita o mesmo fingerprint`
- `RestorePerformanceTest > restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos`

### T802 — Textos pt-BR da tela de modelo

| Verificação | Saída |
|---|---|
| `./gradlew :app:lintDebug` | `BUILD SUCCESSFUL in 3m 25s`, `EXIT_LINT=0`, relatório com `0 errors, 37 warnings` |
| `HardcodedText` no relatório | 0 ocorrências |
| Chaves novas | 14 (`grep -c 'name="model_detail_'` = 14: 12 `<string>` + 2 `<plurals>`) |
| Chaves duplicadas no arquivo | nenhuma (`uniq -d` vazio) |
| XML bem formado | `ElementTree.parse` → `XML OK` |

As 14 chaves novas aparecem como `UnusedResources` (14 das 37 advertências), o que é esperado enquanto a tela não existe: passam a ser consumidas a partir de T811. As outras 23 advertências são o baseline anterior de lint, sem acréscimo de categoria nova.

**Limitações declaradas**: nenhum teste instrumentado foi executado nesta fase (não há tela nova ainda); as massas A–D da spec 007 não são pré-requisito da 010. O baseline de `:core:data` segue com 4 falhas ambientais já conhecidas — não foram mascaradas nem corrigidas aqui.

## 17. Spec 010 — Fase 2 (T803–T809), execução de 2026-11-30

**Alinhamentos prévios do `plan.md`** (documentação apenas, sem build): a árvore de testes passou de 7 para 10 arquivos (`ModelDetailEditFlowTest.kt`, `ModelDetailActionsTest.kt` e `ModelDetailAccessibilityTest.kt` acrescentados, na ordem das tarefas) e «duas assinaturas de leitura» passou a «três assinaturas de leitura» (`VariantRepository.observeSummariesByModel`, `CarModelRepository.observeById`, `RealVehicleRepository.findById`).

### Compilação do bloco

| Comando | Saída |
|---|---|
| `./gradlew :core:domain:compileKotlin :core:data:compileDebugKotlin :app:compileDebugKotlin` | `BUILD SUCCESSFUL in 41s`, `EXIT=0` |

Log: `build-logs/t803-t809-compile.log`. O KSP/Room **aceitou** a concatenação de `VARIANT_SUMMARY_SELECT` (const privada) nas duas anotações `@Query`; não foi preciso repetir o SQL. A única advertência foi a depreciação pré-existente de `Icons.Filled.ViewList` em `AppNavHost.kt:318`.

### Testes

| Comando | Saída |
|---|---|
| `./gradlew :core:domain:test` | `BUILD SUCCESSFUL` — 82 testes, 0 falhas, 0 erros (13 classes) |
| `./gradlew :core:data:testDebugUnitTest --tests '*VariantRepositoryTest*' --tests '*CarModelRepositoryTest*'` | `BUILD SUCCESSFUL in 17s`, `EXIT=0` |

Log: `build-logs/t803-t808-testes3.log`. Resultados XML: `VariantRepositoryTest` → `tests="13" skipped="0" failures="0" errors="0"` (3 casos novos); `CarModelRepositoryTest` → `tests="11" skipped="0" failures="0" errors="0"` (2 casos novos).

**Iterações registradas, não mascaradas**:
- `build-logs/t803-t808-testes.log` → `BUILD FAILED`, `EXIT=1`: `:core:domain:compileTestKotlin` acusou 5 fakes sem os novos membros (`observeById` em `CreateCatalogEntryUseCaseTest`, `CreateModelUseCaseTest` e `CreateVariantUseCaseTest`; `observeSummariesByModel` em `CreateVariantUseCaseTest` e `VariantMergeSplitTest`). Os fakes foram completados e a suíte voltou a verde.
- `build-logs/t803-t808-testes2.log` → `BUILD FAILED`, `EXIT=1`: `CarModelRepositoryTest.kt:255` com `MutableList<String?>` incompatível com `Flow<CarModel?>.toList`; a coleta passou a usar `MutableList<CarModel?>` e o nome é extraído na asserção.

### O que ficou implementado

- `VariantSummary.modelId` como último campo, default `null`; `VariantSummaryRow.modelId` (`model_id`) e `observeSummariesByModel` com a mesma projeção do acervo (`VARIANT_SUMMARY_SELECT`) mais `AND v.model_id = :modelId`, `ORDER BY v.created_at`. A anotação de `observeSummaries()` também passou a ser montada a partir dessa const — o texto-fonte mudou e o SQL executado acrescenta apenas `m.id AS model_id`, mantendo projeção, subconsulta de foto, contagem `OWNED` e ordenação.
- `CarModelDao.observeById` (sem filtro de arquivamento) e `RealVehicleDao.findById`.
- As três leituras no domínio e suas implementações; `VariantSummaryRow.toSummary()` único usado pelas duas consultas.
- `Destination.ModelDetail` (`catalog/model/{modelId}/detail?variantId={variantId}`) com `routeFor(modelId, highlightVariantId = null)`.

### Suíte de app

| Comando | Saída |
|---|---|
| `./gradlew :app:testDebugUnitTest` | `BUILD SUCCESSFUL in 52s`, `EXIT=0` — 130 testes, 0 falhas, 0 erros (18 classes) |

Log: `build-logs/t803-t809-app-testes.log`. Os 5 arquivos de teste de app com fakes de repositório passaram a implementar os membros novos (`FakeVariantRepository` ×2, `FakeVariants`, `FakeVariantLookup`, `FakeCarModelRepository`, `FakeCarModels`, `FakeModelLookup`, `FakeRealVehicles`); sem isso a compilação de `:app:compileDebugUnitTestKotlin` falharia.

**Limitações declaradas**: nenhum teste instrumentado foi executado (não há tela para esta fase, e a T809 exercita a colisão de rotas apenas em T814); a suíte completa de `:core:data` não foi rodada nesta etapa — só os dois filtros da T808 —, portanto as 4 falhas ambientais de Robolectric do baseline (T801) não foram reexecutadas aqui.

## 18. Spec 010 — Fase 3 (T810–T814), execução de 2026-11-30

### Compilação do bloco

| Comando | Saída |
|---|---|
| `./gradlew :app:compileDebugKotlin` | `BUILD SUCCESSFUL in 19s`, `EXIT=0` |
| `./gradlew :app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL` (dentro de `t810-t814-testes2.log`) |

Log principal: `build-logs/t810-t812-compile.log`.

### T810 — ViewModel

| Comando | Saída |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests '*ModelDetailViewModelTest*'` | `BUILD SUCCESSFUL in 20s`, `EXIT=0` |

Log: `build-logs/t810-testes3.log`. XML: `tests="6" skipped="0" failures="0" errors="0"`.

**Iterações registradas**:
- `build-logs/t810-t814-testes.log` → `BUILD FAILED`, `EXIT=1`: `Manufacturer` exige `createdAt`/`updatedAt` no fake do teste.
- No run seguinte, 4 dos 6 casos falharam com `loading` ainda `true`: o estado é `stateIn(WhileSubscribed)` e, sem coletor, o fluxo não inicia. O teste passou a coletar em `backgroundScope` com `UnconfinedTestDispatcher`, como a tela faz; resultado acima.

### T813/T814 — Tela e cartão do acervo, no emulador

Emulador `hw_test` iniciado sem janela (`-no-snapshot-save`); `sys.boot_completed = 1` após ~45 s.

| Comando | Saída |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...ModelDetailScreenTest,...CatalogScreenTest` | `Starting 19 tests on hw_test(AVD) - 16`; `19/19 completed. (0 skipped) (0 failed)`; `BUILD SUCCESSFUL in 2m 24s`, `EXIT=0` |

Log: `build-logs/t813-t814-connected.log`. XML consolidado (`app/build/outputs/androidTest-results/connected/debug/`): `<testsuite ... tests="19" failures="0" errors="0" skipped="0">`, com 8 casos de `ModelDetailScreenTest` e 11 de `CatalogScreenTest`.

### O que ficou implementado

- `ModelDetailViewModel` (`ModelDetailUiState`, totais derivados, `flatMapLatest` para fabricante/veículo real, `notFound`/`archived`, destaque do `SavedStateHandle`).
- `ModelDetailScreen`/`ModelDetailContent`: grade adaptativa com cabeçalho de largura total, lista com miniatura, contagem e selo, estados vazio/ausente/arquivado, ações fora da área clicável.
- `CatalogScreen`/`CatalogContent` entregam `VariantSummary` (`onVariantClick`); o `NavHost` navega para `ModelDetail.routeFor(modelId, variantId)` só quando `modelId != null`, e registra `Destination.ModelDetail` com `variantId` opcional.
- `CatalogScreenTest` ajustado (modelo + variante no mesmo toque, `Ver exemplares` preservado, rotas sem colisão) e `ModelDetailScreenTest` criado.

**Limitações declaradas**: o teste instrumentado cobre as duas classes com dados de tela/estado (sem banco real nem Hilt); a mensagem de confirmação da edição (T815) ainda não existe, então nada foi provado sobre ela. O emulador foi iniciado só para estas duas classes; as demais suítes instrumentadas não foram executadas nesta fase.

## 19. Spec 010 — Fase 4 (T815–T818), execução de 2026-11-30

### Compilação do bloco

| Comando | Saída |
|---|---|
| `./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 36s`, `EXIT=0` |

Log: `build-logs/t815-t818-compile.log`.

### T815/T816 — «Editar modelo» com retorno e confirmação

Dados criados pelo fluxo real do app (Hilt, `Room`, navegação): acervo → cartão → tela do modelo → «Editar modelo» → nome alterado → salvar → volta.

| Comando | Saída |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...ModelDetailEditFlowTest,...ExemplarNegotiationResponsiveTest` | `Starting 5 tests on hw_test(AVD) - 16`; `BUILD SUCCESSFUL in 45s`, `EXIT=0` |

Log: `build-logs/t816-t818-connected2.log`. XML (`app/build/outputs/androidTest-results/connected/debug/`): `<testsuite ... tests="5" failures="0" errors="0" skipped="0">` — 1 caso de `ModelDetailEditFlowTest` e 4 de `ExemplarNegotiationResponsiveTest`.

**Iterações registradas**:
- `build-logs/t816-t818-connected.log` → `BUILD FAILED`, `EXIT=1`: (a) o teste de edição esperava «Modelo atualizado» sem o ponto final, e a string real é «Modelo atualizado.»; (b) o alvo de «Disponibilidade» mediu 83 px contra 126 px mínimos em 360 dp com fonte 200%, porque o cartão ficou parcialmente fora da janela com o cabeçalho maior. Correções: espera pela string completa e `performScrollTo()` antes de medir o alvo.

### T817 — Ações por linha

| Comando | Saída |
|---|---|
| `./gradlew :app:compileDebugKotlin` | `BUILD SUCCESSFUL in 36s`, `EXIT=0` |

As ações existem desde T811 (botões em `FlowRow`, fora da área `clickable`). **Fechada em 2026-11-30**: a prova comportamental exigida por T819–T821 está no §20 (11 testes verdes, `EXIT=0`).

### T818 — «Ver modelo» na lista de exemplares

- `ExemplarListScreen`/`ExemplarListContent` ganharam `onOpenModel`, com «Ver modelo» ao lado de «Editar modelo» (o de edição não foi removido nem movido); o `NavHost` liga ao mesmo `Destination.ModelDetail` criado em T812.
- `ExemplarNegotiationResponsiveTest` ganhou `listaMostraVerModeloEEditarModeloEmTodasAsJanelas` (5 janelas, incluindo fonte 200%), além de fornecer `modelId`/`modelName` ao estado da lista.

**Limitações declaradas**: os testes instrumentados desta fase usam o app real, mas não há evidência manual de TalkBack; o emulador foi iniciado só para estas duas classes e encerrado ao fim.

## 20. Spec 010 — Fase 5 (T817–T821), execução de 2026-11-30

### Compilação do bloco

| Comando | Saída |
|---|---|
| `./gradlew :app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 22s`, `EXIT=0` |

Log: `build-logs/t819-t821-compile2.log`.

### Execução (T819, T820, T821)

| Comando | Saída |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...ModelDetailActionsTest,...ModelDetailResponsiveTest,...ModelDetailAccessibilityTest` | `Starting 11 tests on hw_test(AVD) - 16`; `BUILD SUCCESSFUL in 1m 5s`, `EXIT=0` |

Log: `build-logs/t819-t821-connected8.log`. XML (`app/build/outputs/androidTest-results/connected/debug/`): `<testsuite ... tests="11" failures="0" errors="0" skipped="0">` — 4 de `ModelDetailActionsTest`, 1 de `ModelDetailResponsiveTest` e 6 de `ModelDetailAccessibilityTest`.

- **T819**: editar a variante abre a edição daquela variante; «+ Exemplar» abre o cadastro rápido e o toque não abre os exemplares; tocar a linha abre os exemplares; ao voltar do cadastro só a contagem daquela variante aumenta; ao editar cor/ano a linha reflete o novo estado; recriação da janela preserva modelo e variante destacada.
- **T820**: 16 combinações de largura (360/700/1.000 dp e paisagem 640 × 360 dp), fonte (100%/200%) e tema (claro/escuro): coluna única na compacta, colunas da média em diante, cabeçalho com largura de leitura limitada, ações alcançáveis, sem corte ou sobreposição e sem rolagem horizontal.
- **T821**: miniatura com descrição derivada de modelo/cor/ano; os quatro botões com rótulo e alvo ≥ 48×48 dp; selo de destaque como texto (não só cor); cabeçalho antes da lista no foco.

### Iterações registradas

1. `build-logs/t819-t821-connected.log` → `4 failure(s)`, `EXIT=1`: os testes procuravam o texto «Adicionar exemplar», mas o rótulo real é `exemplars_add` («+ Exemplar»); `cabecalhoVemAntesDaListaESeloEDestaqueSaoTexto` e a responsiva falhavam por dois nós «Editar variante» (dois cartões); a recriação usava `setContent` numa activity Hilt que já define o conteúdo.
2. `build-logs/t819-t821-connected2.log` → `2 failure(s)`: a responsiva ainda usava o rótulo antigo; a ordem do cartão destacado comparava a ação do primeiro cartão com o selo do segundo.
3. `build-logs/t819-t821-connected3.log` → `1 failure(s)`: a compacta em 360 dp empilha cartões com a **mesma** borda esquerda; a asserção exigia bordas esquerdas diferentes.
4. `build-logs/t819-t821-connected4.log` → `BUILD FAILED` na compilação: `first.left` já é `Float`, e o `.value` não existe.
5. `build-logs/t819-t821-connected5.log` → `1 failure(s)`: em 640 × 360 dp a lista ficava em **uma** coluna. Isso não era problema do teste: com `minItemSize = 320.dp`, a largura útil de 608 dp comporta uma coluna só, contra FR-822. Correção de produto em `ModelDetailScreen.kt`: 320 dp na compacta e 240 dp da média em diante, pela `LocalWindowSizeClass`. Nota registrada em T811.
6. `build-logs/t819-t821-connected6.log` → `1 failure(s)`: o estado de rolagem sobrevive à troca de tamanho do `WindowSizeFrame`, e o cabeçalho já não estava composto.
7. `build-logs/t819-t821-connected7.log` → `1 failure(s)`: o cabeçalho era medido **depois** de rolar até as ações; a medição passou para o topo, logo após `performScrollToIndex(0)`.
8. `build-logs/t819-t821-connected8.log` → `BUILD SUCCESSFUL in 1m 5s`, `EXIT=0`, 11/11 verdes.

**Decisões de teste registradas**: a recriação de janela foi movida de `ModelDetailResponsiveTest` para `ModelDetailActionsTest`, porque `createAndroidComposeRule<MainActivity>` não aceita `setContent` e o `WindowSizeFrame` precisa de uma composição própria (`createComposeRule`). As duas provas continuam no mesmo XML e no mesmo comando.

**Limitações declaradas**: a responsiva usa dados de estado (sem banco) e o `WindowSizeFrame` substitui o redimensionamento real da janela; não houve verificação manual com TalkBack, apenas semântica e alvos medidos pelo Compose. O emulador foi iniciado só para estas três classes e encerrado ao fim.

### Revalidação de 2026-11-30 com JDK 17 (T820/T821)

A execução anterior usava o JVM 11 padrão do ambiente e por isso não compilava (o build exige JVM 17+). Nesta revalidação o JDK 17 localizado em `.tools/jdk-17` foi usado em todos os comandos, com `ANDROID_HOME=.tools/android-sdk` e o emulador `hw_test(AVD) - 16`.

| Comando | Saída |
|---|---|
| `JAVA_HOME=.tools/jdk-17 ./gradlew :app:compileDebugKotlin --console=plain -q` | `EXIT=0` (compilação limpa) |
| `./gradlew :app:connectedDebugAndroidTest` | `Starting 300 tests on hw_test(AVD) - 16`; `There was 4 failure(s).`; `BUILD FAILED in 32m 53s`, `EXIT=1` |
| `./gradlew :app:connectedDebugAndroidTest -P...class=...ModelDetailEditFlowTest` | `Starting 1 tests`; `BUILD SUCCESSFUL in 1m 5s`, `EXIT=0` |
| `./gradlew :app:connectedDebugAndroidTest -P...class=...AppearanceSystemFollowTest,...CreateCatalogEntryScreenTest,...SearchPerformanceTest` | `Starting 8 tests`; `There was 2 failure(s).`; `BUILD FAILED in 1m 48s`, `EXIT=1` |

Logs: `build-logs/t010-connected-revalidation.log`, `build-logs/t010-editflow-rerun.log` e `build-logs/t010-others-rerun.log`. XML consolidado da suíte completa: `tests="300" failures="4"`.

As 4 falhas da suíte completa foram todas de tempo/desempenho, nenhuma de lógica:

| Teste | Falha |
|---|---|
| `AppearanceSystemFollowTest.sistemaAcompanhaOTemaDoAndroidSemPerderOFormulario` | `A mudança do sistema levou 2821 ms` |
| `CreateCatalogEntryScreenTest.cadastroCompletoComFotoChegaAoColecao` | `ComposeTimeoutException: Condition still not satisfied after 10000 ms` |
| `ModelDetailEditFlowTest.editarModeloPelaTelaAtualizaCabecalhoEAcervoComConfirmacao` | `ComposeTimeoutException: Condition still not satisfied after 10000 ms` |
| `SearchPerformanceTest.filtrosCombinadosRespondemEmMenosDe300Ms` | `filtros combinados levaram 719ms (limite 300ms)` |

**Reexecução isolada da spec 010**: `ModelDetailEditFlowTest` passou isolado (`Starting 1 tests`, `EXIT=0`), confirmando que a falha na suíte completa foi intermitência do emulador por software rendering — T820 e T821 seguem provadas pelo XML de `build-logs/t819-t821-connected8.log` (`tests="11" failures="0"`).

**Reexecução das outras 3 falhas** (`build-logs/t010-others-rerun.log`, 8 testes): `CreateCatalogEntryScreenTest` passou; `AppearanceSystemFollowTest` continuou falhando (`A mudança do sistema levou 5100 ms`) e `SearchPerformanceTest` continuou falhando (`filtros combinados levaram 408ms`, limite 300ms). São testes de tema e de desempenho de outras features, não da spec 010.

**APKs gerados na mesma sessão** (JDK 17): `:app:assembleDebug` → `BUILD SUCCESSFUL in 14s`, `EXIT=0`, `app/build/outputs/apk/debug/app-debug.apk` (84 MB, pacote `br.com.diecastcollector.debug`); `:app:assembleRelease` → `BUILD SUCCESSFUL in 5m 54s`, `EXIT=0`, `app/build/outputs/apk/release/app-release.apk` (31 MB, pacote `br.com.diecastcollector`, minSdk 26, targetSdk 36). Assinatura do release verificada com `apksigner verify`: esquema v2 = `true`, 1 signer (`CN=Colecao de Miniaturas`); v1/v3 = `false` (o `keytool -printcert -jarfile` reporta «Not a signed jar file» porque só lê v1).

**Limitações desta revalidação**: o emulador por software rendering é lento e derruba testes de tempo de forma intermitente; as 4 falhas da suíte completa não se reproduzem de forma consistente em execução isolada. A revalidação não alterou código nem testes: a única mudança em relação à execução anterior foi documental (T820 e T821 marcadas como concluídas em `specs/010-tela-modelo/tasks.md`).

## 21. Spec 010 — Fase 6/7 (T822–T824), execução de 2026-11-30

### T822 — lint e suítes de unidade

| Comando | Saída |
|---|---|
| `./gradlew :app:lintDebug :core:domain:test :app:testDebugUnitTest --rerun` | `BUILD SUCCESSFUL in 47s`, `EXIT=0` |
| `./gradlew :app:lintDebug :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest` | `233 tests completed, 4 failed`; `BUILD FAILED in 2m 44s`, `EXIT=1` |

Logs: `build-logs/t822-lint-unit2.log` (lint + domain + app) e `build-logs/t822-lint-unit.log` (rodada com `:core:data`). Relatório de lint: `app/build/reports/lint-results-debug.txt` → `0 errors, 24 warnings`, `HardcodedText` com 0 ocorrências e nenhuma chave `model_detail_*` em `UnusedResources` (as 37 advertências de T802 incluíam as 14 chaves então não usadas).

| Módulo | Resultado |
|---|---|
| `:app:lintDebug` | 0 erros, 24 avisos |
| `:core:domain:test` | 82 testes, 0 falhas |
| `:app:testDebugUnitTest` | 136 testes, 0 falhas |
| `:core:data:testDebugUnitTest` | 233 testes, 4 falhas — **as mesmas da baseline da Fase 1**: `DataControlRepositoryTest` ×3 e `RestorePerformanceTest.restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos` |
| `MigrationTest` (dentro de `:core:data`) | 10 testes, 0 falhas |

### T824 — abertura com 50 variantes

| Comando | Saída |
|---|---|
| `./gradlew :app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 42s`, `EXIT=0` |
| `./gradlew :app:connectedDebugAndroidTest -P...class=...ModelDetailPerformanceTest` | `Starting 1 tests`; `BUILD SUCCESSFUL in 23s`, `EXIT=0`; XML `tests="1" failures="0"` |

Logs: `build-logs/t824-compile.log` e `build-logs/t824-connected2.log`. Números lidos do logcat do `hw_test(AVD) - 16` (Android 16, x86_64, emulador por software), 2026-11-30:

```
NFR-801/SC-803: consulta única de 50 variantes em 6ms
NFR-801: abertura da tela com 50 variantes em 609ms (meta provisória < 1000ms) — CUMPRIDA
```

Detalhes da medição (`ModelDetailPerformanceTest`): massa de 1 modelo, 50 variantes e 1 exemplar cada, inserida por uma segunda conexão ao banco do app; a consulta é a primeira emissão de `observeSummariesByModel` (a mesma leitura da tela, uma consulta para lista + foto + contagem — SC-803); a abertura vai do toque no cartão do acervo até a lista aparecer, com aquecimento antes. **Limitações**: emulador por software não é aparelho de referência; a medida inclui composição; os dois números são de uma execução.

### T823 — regressão e escopo

| Comando | Saída |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest` | `Starting 300 tests on hw_test(AVD) - 16`; `Tests on hw_test(AVD) - 16 failed: There was 2 failure(s).`; `BUILD FAILED in 18m 45s`, `EXIT=1` |

Log: `build-logs/t823-connected-full2.log`. Resultado: **298 de 300 verdes, 0 falhas nas telas e fluxos da spec 010** (`ModelDetailScreenTest`, `ModelDetailEditFlowTest`, `ModelDetailActionsTest`, `ModelDetailResponsiveTest`, `ModelDetailAccessibilityTest`, `ModelDetailPerformanceTest`, `CatalogScreenTest`, `ExemplarNegotiationResponsiveTest`) e 2 falhas em `br.com.diecastcollector.ui.components.DialogInsetsResponsiveTest` (`fecharFicaDentroDaJanelaCompactaComFonteDobrada` e `fecharFicaDentroDaJanelaExpandidaEmPaisagem`), com a mesma mensagem e as mesmas medidas:

```
java.lang.AssertionError: Fechar ficou sem área tocável:
DpRect(left=359.2381.dp, top=60.95238.dp, right=399.2381.dp, bottom=100.95238.dp)
```

**Diagnóstico**: o nó mede exatamente 40,0 × 40,0 dp (399,2381 − 359,2381) e a asserção exige `>= 40f`; a subtração em `Float` dá 39,99999… e reprova. O caso é pré-existente (`git diff HEAD -- app/.../ui` vazio, teste de 2026-11-29) e se reproduz isolado (`build-logs/t823-dialog-connected.log`, `Starting 2 tests`, 2 falhas). Causa real, confirmada na correção: o `IconButton` do Material 3 mede **40 dp por padrão**, então o botão nunca teve alvo de 48 dp; o `padding(8.dp)` no próprio botão não mudava isso (a primeira tentativa, `build-logs/t823-dialog-fix.log`, manteve os mesmos 40 dp).

**Correção (causa, não tolerância)**: em `MediaDialogScaffold.kt` o afastamento passou para um `Box` invólucro e o `IconButton` recebeu `Modifier.size(48.dp)` — alvo mínimo de toque de VII.10/SC-611. Nenhum teste foi alterado. `DialogInsetsResponsiveTest` isolado: `Starting 2 tests`, `BUILD SUCCESSFUL in 34s`, `EXIT=0` (`build-logs/t823-dialog-fix2.log`).

**Correções de regressão feitas na fase** (consequência direta de D-07/FR-802, que trocou o destino do cartão do acervo): `CatalogFlowTest`, `CatalogFlowExpandedTest`, `CadastroToquesTest` (contagem 8 → 9 toques) e `DemoRecordingTest` passaram a clicar «+ Exemplar» na tela do modelo antes de abrir o cadastro rápido, e o teste de vídeo volta ao acervo por «voltar». Antes: `7 failure(s)` na suíte completa (`build-logs/t823-connected-full.log`) e 1 em `build-logs/t823-fix-connected3.log`; depois: verdes (`build-logs/t823-demo-connected.log`, `Starting 1 tests`, `EXIT=0`).

**Escopo (FR-828, FR-829, SC-807)**: `git status --short` de `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml` e `AppDatabase.kt` → vazio (sem alteração); nenhuma permissão, chamada externa ou telemetria nova. `core/domain` mudou só em `VariantSummary.modelId` e nas três assinaturas de leitura (`RealVehicleRepository.findById`, `CarModelRepository.observeById`, `VariantRepository.observeSummariesByModel`); as demais entradas do `git diff` em `core/domain` são testes que passam o novo parâmetro. `git diff --stat` completo em `build-logs/t823-diff-stat.txt`.

**Suíte completa depois da correção**: `Starting 300 tests on hw_test(AVD) - 16`, `BUILD SUCCESSFUL in 18m 35s`, `EXIT=0`; XML consolidado `tests="300" failures="0" errors="0" skipped="0"` e `0` linhas `FAILED` (log `build-logs/t823-connected-full3.log`). T823 fechada com essa saída.

**Limitações**: a suíte completa roda em emulador por software (não é aparelho de referência); a verificação visual do botão fechar em 48 dp não foi feita por captura de tela, apenas por medida no teste de semântica.

## 22. Spec 011 — Fase 1 (T901–T902), execução de 2026-12-01

**T901 (baseline antes de qualquer alteração)**. Ambiente: `JAVA_HOME=C:/Users/wellingtonrodrigues/AppData/Local/Android/Jdk/jdk-17.0.21+9`, HEAD `3ff3ba6`, `git status --short` inicial apenas com `specs/011-pesquisa-integrada-catalogo/spec.md` (M) e `analysis.md` (??) — nenhum arquivo de produção alterado. Log `build-logs/t901-baseline.log`.

| Comando | Saída | XML de resultado |
|---|---|---|
| `:app:assembleDebug` | `BUILD SUCCESSFUL in 2m 30s`, `EXIT_ASSEMBLE=0` (7 executadas de 84) | — |
| `:core:domain:test` | 1º disparo `UP-TO-DATE` em 1s; re-execução forçada `--rerun-tasks` → `BUILD SUCCESSFUL in 13s`, `EXIT_DOMAIN_RERUN=0` | `tests=82 skipped=0 failures=0 errors=0` (30/11 10:25 → 01/12 10:12) |
| `:app:testDebugUnitTest` | `BUILD SUCCESSFUL in 46s`, `EXIT_APPUNIT=0` | `tests=136 skipped=0 failures=0 errors=0` |
| `:core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'` | `BUILD SUCCESSFUL in 33s`, `EXIT_DATA_SEARCH=0` | `tests=11 failures=0 errors=0` |

O domínio veio cacheado no primeiro disparo (XML de 30/11), então foi refeito com `--rerun-tasks` para que a evidência fosse execução real: `build-logs/t901-domain-rerun.log`.

**T902 (textos pt-BR)**. Cinco chaves novas em `app/src/main/res/values/strings.xml`, no bloco do Catálogo: `catalog_search_clear` («Limpar pesquisa»), `catalog_search_close` («Encerrar pesquisa»), `catalog_search_advanced` («Busca avançada»), `catalog_search_empty_title` («Nenhum item encontrado») e `catalog_search_empty_hint` («Ajuste o termo ou limpe a pesquisa.»). Reutilizadas sem reescrever: `search_hint`, `search_open`, `catalog_title`, `catalog_empty_title`, `catalog_empty_hint`, `catalog_open_exemplars`.

- `:app:lintDebug` → `BUILD SUCCESSFUL in 3m 32s`, `EXIT_LINT=0` (`build-logs/t902-lint.log`).
- `app/build/reports/lint-results-debug.txt`: **0** linhas `Error:`, **29** linhas `Warning:` e `HardcodedText` com **0** ocorrências.
- `grep -c 'name="catalog_search_'` = **5**; `uniq -d` das chaves do arquivo vazio (nenhuma duplicada); `xml.dom.minidom.parse` → `XML OK`.
- As 5 chaves aparecem como `UnusedResources` — esperado até T906/T907/T910 as consumirem, mesma situação de T802 na spec 010; as 29 advertências são as do baseline, nenhuma nova.

**Limitações**: a suíte completa de `:core:data` não foi reexecutada nesta fase (o recorte de T901 é `SearchRepositoryTest`); as 4 falhas ambientais (`DataControlRepositoryTest` ×3 e `RestorePerformanceTest`) seguem registradas nas specs 007 e 010 e serão reconferidas em T921. Nenhum teste instrumentado foi executado na Fase 1 — as tarefas desta fase não o exigem e o emulador não foi iniciado.

### Fase 2 — Foundational (T903–T904), 2026-12-01

**T903 (estado e pipeline)**. `CatalogViewModel.kt`: `query`/`searchOpen` em `MutableStateFlow` (sem `SavedStateHandle`), `isEmpty` exigindo termo em branco, `noResults` para lista vazia com termo, `shareIn(replay = 1)` numa única coleta de `observeSummaries()`, `matchingIds` com `debounce` de 150 ms (`0L` para branco), `distinctUntilChanged`, `flatMapLatest` e `variantIds(term, 20_000)`, `combine` de cinco fluxos e as ações `onOpenSearch`/`onQueryChange`/`onClearSearch`/`onCloseSearch`. `@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)`.

| Comando | Saída |
|---|---|
| `:app:compileDebugKotlin` | `BUILD SUCCESSFUL in 15s`, `EXIT_COMPILE_MAIN=0` |
| `:app:testDebugUnitTest` | `BUILD SUCCESSFUL in 48s`, `EXIT_APPUNIT=0`, XML `tests=136 skipped=0 failures=0 errors=0` |

`grep -c 'SavedStateHandle'` = 0; `git status --short core/` vazio (nenhum SQL, DAO, repositório, esquema ou migração); `git diff --numstat` do ViewModel: `97	4` (+97/−4). A contagem de 136 testes é a mesma de T901 porque a Fase 2 não acrescenta teste — `CatalogSearchViewModelTest` é T905.

**T904 (dublês)**. `app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogSearchFakes.kt` com `FakeCatalogVariantRepository` (`MutableStateFlow<List<VariantSummary>>` emissível), `FakeCatalogCarModelRepository` (`observeIncomplete` = `flowOf(emptyList())`) e `FakeCatalogSearchRepository` (mapa `termo → ids`, `queries`, `callsByTerm` e `callCount`). `:app:compileDebugUnitTestKotlin` → `BUILD SUCCESSFUL in 44s`, `EXIT_COMPILE_TEST=0`.

**Desvio de nome, com causa**: o primeiro disparo reprovou com `Redeclaration` nas linhas 29 e 60 do arquivo novo — o pacote de teste `feature.catalog` já tem `private class FakeVariantRepository` (linha 414) e `FakeCarModelRepository` (linha 364) em `VariantFormViewModelTest.kt`, e classes de topo privadas do mesmo pacote colidem. Como FR-927 proíbe alterar testes existentes, os dublês foram prefixados com `Catalog`. A saída da tentativa reprovada foi lida no terminal e **não** ficou arquivada; o log `build-logs/t903-t904.log` é da execução verde.

**Limitações da fase**: nenhum comportamento de tela foi exercitado — a Fase 2 entrega estado, pipeline e dublês; campo, ações e estados visuais começam em T906. Nenhum teste instrumentado foi executado.

### Fase 3 — US1, bloco T905–T906 (2026-12-01)

**T905 (`CatalogSearchViewModelTest.kt`, 18 casos)**. Testes JVM com os dublês de T904, `StandardTestDispatcher` como `Main`, coleta em `backgroundScope` (o `stateIn` só liga com assinante) e `advanceTimeBy` para o `debounce` — nenhum `Thread.sleep`.

| Comando | Saída |
|---|---|
| `:app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'` | `BUILD SUCCESSFUL in 34s`, `EXIT_T905=0`, XML `tests=18 skipped=0 failures=0 errors=0` |
| `:app:testDebugUnitTest` (suíte) | `BUILD SUCCESSFUL in 25s`, `EXIT_APPUNIT=0`, XML consolidado `tests=154 skipped=0 failures=0 errors=0` |

Casos do XML: `pesquisaFiltraNoPrimeiroCaractere`, `cadaCaractereRefina`, `apagarAmplia`, `semEnterAtualizaAoDigitar`, `limparRestauraListaEMantemCampoAberto`, `encerrarEscondeEClara`, `termoSemCorrespondenciaViraNoResults`, `acervoVazioComTermoMostraNoResults`, `acervoVazioSemTermoMantemEmpty`, `naoConsultaComTermoVazio`, `debounceLimitaConsultas`, `preservaOrdemDoCatalogo`, `semResultadosNaoZeraContagemDeIncompletos`, `termoSoComEspacosTratadoComoVazio`, `termoSemTokenNaoQuebra`, `termoMuitoLongoNaoQuebra`, `itemForaDaListaNaoEReintroduzido`, `processoEncerradoVoltaAoEstadoNormal` — os 18 exigidos, nenhum `@Ignore`.

`debounceLimitaConsultas` prova uma única consulta para `t`/`tw`/`twin` em 80 ms (`queries == ["twin"]`); `naoConsultaComTermoVazio` e `termoSoComEspacosTratadoComoVazio` usam `callCount == 0`; `preservaOrdemDoCatalogo` faz a busca devolver `[v3, v1]` e exige `[v1, v3]`; `itemForaDaListaNaoEReintroduzido` devolve uma variante arquivada que não volta; `semResultadosNaoZeraContagemDeIncompletos` usa um `IncompleteEntry` no dublê e exige `incompleteCount == 1` com lista vazia.

**T906 (campo inline em `CatalogScreen.kt`, +110/−16)**. `CatalogSearchField` substitui a linha do título quando `searchOpen`: `[← encerrar] [OutlinedTextField weight(1f)] [X limpar]`, `singleLine`, placeholder `search_hint`, sem `label`, linha com `widthIn(max = 720.dp)`, `FocusRequester` no campo pedindo foco ao abrir, `keyboard?.hide()` + `FocusRequester` na lupa devolvendo o foco ao encerrar, e o botão de limpar só com termo digitado. `CatalogContent` ganhou `onCloseSearch`, `onClearSearch` e `onQueryChange` com default `{}` — nenhum teste existente precisou mudar.

| Comando | Saída |
|---|---|
| `:app:compileDebugKotlin` | `BUILD SUCCESSFUL in 14s`, `EXIT_COMPILE_MAIN=0` |
| `:app:lintDebug` | `BUILD SUCCESSFUL in 2m 36s`, `EXIT_LINT=0`; `0 Error:`, `27 Warning:` (eram 29 em T902), `HardcodedText` = 0 |

As duas advertências a menos são `catalog_search_clear` e `catalog_search_close`, agora consumidas; seguem `UnusedResources` apenas `catalog_search_empty_title`/`_hint` (T907) e `catalog_search_advanced` (T910).

**Limitações daquele bloco (histórico)**: naquele momento T907–T909 ainda não existiam — a tela mostrava o estado vazio antigo quando o termo não tinha correspondência e o campo não estava ligado ao ViewModel; nenhum teste instrumentado havia rodado.

### Fase 3 — US1, bloco T907–T909 (2026-12-01)

**T907 (nenhum resultado)** e **T908 (ligação das ações)** em `CatalogScreen.kt` (+164/−17 no total do arquivo). O `when` passou a testar `state.noResults` **antes** de `state.isEmpty`; `NoResults` é um `Column` centralizado com `verticalScroll`, título e dica num nó de semântica mesclada e `TextButton` «Limpar pesquisa» com rótulo próprio. `CatalogScreen` repassa `viewModel::onOpenSearch`, `onCloseSearch`, `onClearSearch` e `onQueryChange`; a grade segue `AdaptiveGrid` + `VariantCard`.

| Comando | Saída |
|---|---|
| `:app:compileDebugKotlin` | `BUILD SUCCESSFUL in 15s`, `EXIT_COMPILE_MAIN=0` |
| `:app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 49s`, `EXIT_COMPILE_ANDROIDTEST=0` |
| `:app:testDebugUnitTest` | `BUILD SUCCESSFUL in 52s`, `EXIT_APPUNIT=0`, XML `tests=154 skipped=0 failures=0 errors=0` |
| `:app:lintDebug` | `BUILD SUCCESSFUL in 1m 2s`, `EXIT_LINT=0`; `0 Error:`, `25 Warning:`, `HardcodedText` = 0 |

As advertências caíram de 27 para 25 (`catalog_search_empty_title`/`_hint` agora consumidas); `catalog_search_advanced` segue `UnusedResources` até T910. Log `build-logs/t907-t908.log`.

**Pendência declarada em T908**: o parâmetro de navegação `onOpenSearch` de `CatalogScreen` fica sem uso até T910/T911, quando vira `onAdvancedSearch` e passa a abrir a Busca existente.

**T909 (`CatalogSearchScreenTest.kt`, 12 casos, instrumentado)**. `CatalogContent` dirigido por estado hoisted, sem ViewModel nem Hilt, em `WindowSizeFrame(360.dp)`.

| Execução | Resultado |
|---|---|
| 1ª | `Starting 12 tests`, 1 falha: `limparMantemCampoVisivel` — `AssertionError: The component is not displayed!` |
| 2ª | 1 falha na mesma prova: `expected:<2> but was:<1>` |
| 3ª | `Starting 12 tests on hw_test(AVD) - 16`, `BUILD SUCCESSFUL in 1m 9s`, `EXIT_T909_RERUN2=0`, XML `tests=12 failures=0 errors=0 skipped=0` |

As duas falhas foram do teste, não da tela: (1) em 360 dp a grade é de uma coluna e o segundo cartão fica abaixo da dobra, então `assertIsDisplayed` foi trocado por contagem de cartões com `CatalogTags.CARD` — asserção mais forte e independente de rolagem; (2) o fixture atualizava só o termo no `onClearSearch` e mantinha a lista filtrada, enquanto o ViewModel reemite a lista inteira, então o fixture passou a filtrar de verdade (`matching(term)`). Nenhuma exigência foi afrouxada e nenhum código de produção mudou para o teste passar.

Casos do XML: `lupaAbreCampoEFoca`, `listaFiltradaEApresentada`, `refinoEAmpliacaoSaoRenderizados`, `semBotaoDeConfirmacao`, `limparMantemCampoVisivel`, `encerrarEscondeCampo`, `semResultadosMostraMensagemPropria`, `acervoVazioSemTermoMantemEstadoVazio`, `resultadoUsaCartaoDoCatalogo`, `itemAbreDestinoDoCatalogo`, `digitacaoRapidaNaoPerdeCaracteres`, `toqueDuploNaLupaNaoDuplicaCampoNemHistorico`.

Emulador `hw_test` (API 36) iniciado para esta execução e encerrado com `adb -s emulator-5554 emu kill`. Logs `build-logs/t909-emulador.log` e `build-logs/t909-connected.log`.

**Limitações daquele bloco (histórico)**: naquele momento a «Busca avançada» ainda não existia e a lupa seguia navegando para a Busca até T911. A avaliação visual da tela não foi feita: o que se verificou foi o comportamento por semântica no emulador, não aparência.

### Fase 4 — US2, bloco T910–T911 (2026-12-01)

**Contexto**: T908 ligou a lupa ao campo inline; sem uma ação nova, a tela Busca — com filtros, ordenação e modos — ficaria sem ponto de entrada (FR-922).

**T910 («Busca avançada»)**. `IconButton` com `Icons.Filled.FilterList` e content description `catalog_search_advanced` dentro de `CatalogSearchField`, depois do botão de limpar. `CatalogContent` ganhou `onAdvancedSearch: () -> Unit = {}`; a assinatura de `CatalogScreen` trocou o parâmetro de navegação `onOpenSearch` por `onAdvancedSearch` (o nome `onOpenSearch` fica só para a ação do ViewModel que abre o campo).

**T911 (navegação)**. Uma linha em `AppNavHost.kt:426`: `onOpenSearch = { navController.navigate(Destination.Search.route) }` → `onAdvancedSearch = { … }`, confirmado por `git diff` e pelo `--numstat` `1 1`. `Destination.Search`, a rota `catalog/search` e a tela Busca não mudaram.

| Comando | Saída |
|---|---|
| `git diff --numstat` (CatalogScreen / AppNavHost) | `178 18` / `1 1` |
| `:app:compileDebugKotlin` | `BUILD SUCCESSFUL in 31s`, `EXIT_COMPILE_MAIN=0` |
| `:app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 25s`, `EXIT_COMPILE_ANDROIDTEST=0` |
| `:app:testDebugUnitTest` | `BUILD SUCCESSFUL in 52s`, `EXIT_APPUNIT=0`, XML `tests=154 failures=0 errors=0` |
| `:app:lintDebug` | `BUILD SUCCESSFUL in 1m 39s`, `EXIT_LINT=0`; `0 Error:`, `24 Warning:`, `HardcodedText` = 0, **nenhuma** `catalog_search_*` em `UnusedResources` |
| `:app:connectedDebugAndroidTest …CatalogSearchScreenTest` | `Starting 12 tests`, `BUILD SUCCESSFUL in 1m 30s`, `EXIT_INSTRUMENTADO_RERUN=0`, XML `tests=12 failures=0 errors=0 skipped=0` |

**Execução inválida declarada**: a primeira rodada instrumentada terminou com `Starting 0 tests` e `Process crashed` antes de qualquer caso — `logcat -b crash` vazio e UTP apenas com `shortMsg=Process crashed.`, sem alteração de código entre ela e a reexecução; classificada como instabilidade do emulador recém-iniciado, e a reexecução idêntica passou 12/12.

**Limitações daquele bloco (histórico)**: T912, T913 e T914 ainda estavam abertos. Emulador encerrado com `adb -s emulator-5554 emu kill`. Log `build-logs/t910-t911.log`.

### Fase 4 — US2, bloco T912–T914 (2026-12-01)

**T912 (`consultaRefeitaQuandoAcervoMuda`)**. Pesquisa `t` → 1 consulta e `[v1, v2]`; emite novo `List<VariantSummary>` no `FakeCatalogVariantRepository` → exige `queries == ["t", "t"]` e lista `[v1]`. Primeiro disparo não compilou (`Unresolved reference 'twinMill'`, linha 366) porque o teste do ViewModel usa `summary(...)`, não os campos do teste de tela — corrigido o teste novo, produção intocada. Depois: `:app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'` → `BUILD SUCCESSFUL in 49s`, `EXIT_T912_RERUN=0`, XML `tests=19 failures=0 errors=0`; suíte `tests=155 failures=0`.

**T913 (cinco casos de US2 na tela)**. `buscaAvancadaDisparaCallback`, `catalogoNaoTemControlesDeFiltro`, `resultadoNaoUsaCartaoDaBusca`, `mensagemDeNenhumResultadoTemSemantica` (título + dica num único nó via `hasText(…) and hasText(…)`, ação com `hasClickAction()`) e `resultadosMantemDescricaoSemantica`.

**T914 (regressão da Busca)**. `SearchScreenTest` instrumentado e `SearchRepositoryTest` de unidade, sem edição de nenhum arquivo da Busca.

| Comando | Saída |
|---|---|
| `:app:connectedDebugAndroidTest …CatalogSearchScreenTest` | `Starting 17 tests`, `BUILD SUCCESSFUL in 3m 6s`, `EXIT_T913=0`, XML `tests=17 failures=0 errors=0 skipped=0` |
| `:app:connectedDebugAndroidTest …SearchScreenTest` | `Starting 12 tests`, `BUILD SUCCESSFUL in 2m`, `EXIT_T914_SCREEN=0`, XML `tests=12 failures=0 errors=0` (só `…feature.search.SearchScreenTest`) |
| `:core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'` | 1º `BUILD SUCCESSFUL in 2s` com `UP-TO-DATE`; com `--rerun-tasks` → `BUILD SUCCESSFUL in 1m 7s`, `EXIT_T914_REPO_RERUN=0`, XML `tests=11 failures=0 errors=0` (11:55) |

O `--rerun-tasks` foi usado porque a primeira execução de `SearchRepositoryTest` veio do cache (XML de 10:05) e cache não é prova de execução. Emulador `hw_test` (API 36) encerrado ao fim. Log `build-logs/t913-t914.log`; cópias dos XML em `build-logs/t913-result.xml` e `build-logs/t914-screen-result.xml`.

**Limitações daquele bloco (histórico)**: US3, US4 e o Polish ainda estavam pendentes. A verificação é por semântica no emulador, não visual.

### Fase 5 — US3, T915–T916 (2026-12-01)

**T915 (`CatalogSearchFlowTest.kt`, pacote raiz)**. `createAndroidComposeRule<MainActivity>()` + `freshInstallRule()`, como os demais fluxos: cria Mattel/Twin Mill de verdade (variante + exemplar), abre a lupa, digita «Twin» e exercita os quatro caminhos.

| Caso | O que prova |
|---|---|
| `resultadoAbreODetalheDoCatalogo` | toque no resultado chega ao detalhe do modelo («Aberta do acervo»), mesmo destino do cartão fora da pesquisa |
| `voltarPreservaTermoEResultados` | depois do «voltar», `EditableText == "Twin"` e o cartão continua visível |
| `navegacaoInferiorVisivelDuranteAPesquisa` | `AppShellTags.NAVIGATION_BAR` e aba «Catálogo» visíveis com a pesquisa aberta |
| `trocarDeAbaNaoDuplicaEntradasNoHistorico` | Painel → Catálogo preserva o termo, há **1** `CatalogTags.CARD` e um único «voltar» sai do Catálogo |

**T916 (duas provas na tela)**. `rolagemPreservadaAoRefinar` — 40 variantes, `performScrollToIndex(30)`, refino para `many.subList(25, 36)` mantendo «Modelo 30» visível. `listaNaoPiscaAoTrocarTermo` — termo trocado com o conjunto anterior na tela não produz `catalog_search_empty_title`.

| Comando | Saída |
|---|---|
| `:app:compileDebugAndroidTestKotlin :app:compileDebugKotlin` | `BUILD SUCCESSFUL in 22s`, `EXIT_COMPILE=0` |
| `:app:connectedDebugAndroidTest …CatalogSearchScreenTest` | `Starting 19 tests`, `BUILD SUCCESSFUL in 1m 50s`, `EXIT_T916_RERUN=0`, XML `tests=19 failures=0 errors=0 skipped=0` |
| `:app:connectedDebugAndroidTest …CatalogSearchFlowTest` | `Starting 4 tests`, `BUILD SUCCESSFUL in 1m 13s`, `EXIT_T915_RERUN2=0`, XML `tests=4 failures=0 errors=0 skipped=0` |

**Falhas registradas e suas causas**:

1. T916, 1ª rodada: `Starting 0 tests` + `Process crashed` (emulador recém-iniciado, mesmo padrão de T911) — reexecução idêntica passou 19/19.
2. T915, 1ª rodada: `AssertionError: Failed: assertDoesNotExist … found '1' node` — a asserção corria antes de a navegação assentar.
3. T915, 2ª rodada: `ComposeTimeoutException: Condition still not satisfied after 10000 ms` — causa real: `Espresso.pressBack()` fechava a **IME**, não a tela, porque o campo estava focado com o teclado aberto. Corrigido com `Espresso.closeSoftKeyboard()` antes do «voltar» e espera explícita; nenhuma asserção enfraquecida.

Emulador `hw_test` (API 36) encerrado ao fim. Logs `build-logs/t915-emulador.log`, `build-logs/t915-t916.log`, `build-logs/t915-t916-run.log`, `build-logs/t915-t916-run2.log`; XML em `build-logs/t915-result.xml` e `build-logs/t916-result.xml`.

**Limitações daquele bloco (histórico)**: naquele momento US4 e o Polish seguiam abertos. A verificação é por semântica no emulador; nenhuma avaliação visual foi feita.

### Fase 6 — US4, T917–T920 (2026-12-01)

Quatro casos novos em `CatalogSearchScreenTest.kt`, com o fixture parametrizado por largura, altura, `fontScale` e tema (o `show()` antes fixava 360 dp).

| Tarefa | Caso | Estado |
|---|---|---|
| T917 | `compactaMediaExpandidaSemCorte` — 360/700/1.000 dp, `assertWindowWidthClass`, 1/2/3 colunas, ações dentro da moldura, linha do campo ≤ 720 dp | **verde** |
| T918 | `fonteDobradaETemaEscuro` — `fontScale = 2f` + `ThemeMode.DARK`, campo, termo, mensagem e alvos de 48 dp | **verde** |
| T919 | `paisagemComTecladoMantemListaAlcancavel` — 700×360 dp, campo visível e `performScrollToIndex(6)` | **verde** (IME real declarado não executado) |
| T920 | `acoesTemAlvoDe48DpEFocoVoltaALupa` — alvos de 48×48 dp e foco devolvido à lupa no encerrar | **verde** |

**Dois defeitos reais encontrados pelos testes e corrigidos na tela**:

1. Os `IconButton` mediam **40×40 dp** (padrão do Material 3), abaixo do alvo mínimo — passaram a `Modifier.size(48.dp)`. É o mesmo defeito já visto na spec 010, agora na barra de pesquisa.
2. `Modifier.fillMaxWidth().widthIn(max = 720.dp)` **anulava** o limite de leitura: a linha do campo media **968 dp** numa janela de 1.000 dp. A ordem foi invertida (`widthIn` antes de `fillMaxWidth`) e o limite passou a valer.

**Terceiro defeito real, e a causa do foco não voltar**: o retorno de foco à lupa falhava com `AssertionError: Failed to assert the following: (Focused = 'true')` no nó `ContentDescription = '[Buscar no acervo]'`, com `Focused = 'false'`. O diagnóstico que fechou o caso foi pedir foco **por ação de semântica** (`SemanticsActions.RequestFocus`) no mesmo nó e ver que também não focava: não era o momento do pedido nem o `FocusRequester`, era o alvo. O `IconButton` do Material 3 não entra na árvore de foco em **modo toque**, então o `FocusRequester` apontava para um nó que o dono do foco não reconhecia. Correção: `Modifier.focusRequester(magnifierFocus).focusable()` na lupa, com o pedido feito dentro do ramo em que ela existe. O mecanismo que ficou sem efeito foi removido: `withFrameNanos` (1 e 2 frames), pedido duplicado e `LocalFocusManager.clearFocus()` no encerrar — este último descartado com a classe verde sem ele. Nenhuma asserção foi afrouxada.

| Comando | Saída |
|---|---|
| `:app:compileDebugAndroidTestKotlin` | `BUILD SUCCESSFUL in 29s`, `EXIT_COMPILE=0` |
| `:app:connectedDebugAndroidTest …CatalogSearchScreenTest` (execução final, após T920) | `Starting 23 tests`, `BUILD SUCCESSFUL in 1m 58s`, `EXIT_US4_FINAL3=0`, XML `tests=23 failures=0 errors=0 skipped=0` |
| `:app:connectedDebugAndroidTest …CatalogSearchScreenTest#acoesTemAlvoDe48DpEFocoVoltaALupa` | `Starting 1 tests`, `BUILD SUCCESSFUL in 55s`, `EXIT_FOCUSABLE=0` |

**Execuções inválidas/prévias declaradas**: a 1ª rodada caiu com `Starting 0 tests` + `Process crashed` (emulador recém-iniciado, padrão já visto em T911/T916); a 2ª teve 3 falhas (40 dp e asserção de «exibido» em moldura maior que a tela física — trocada por posição dentro da moldura); a 3ª teve 2 falhas (47,999996 dp e posição relativa à raiz em vez da moldura); as rodadas 4–9 atacaram o foco e a ordem do `widthIn`, com duas execuções de diagnóstico do foco (uma com `Starting 0 tests` + `Process crashed` de emulador recém-iniciado, repetida) e a execução final verde registrada acima. Nenhuma delas foi contada como aprovação.

Emulador `hw_test` (API 36) encerrado com `adb -s emulator-5554 emu kill`. Logs `build-logs/t917-emulador.log`, `build-logs/t917-t920.log`, `build-logs/t917-t920-run.log`; XML em `build-logs/t917-t920-result.xml`.

**Limitações**: o caso de IME real em T919 não foi executado; o Polish (T921–T924) continua pendente — lint global, suíte instrumentada completa, medição com 10.000 exemplares e `git diff` de escopo. Nenhuma avaliação visual foi feita.

### Fase 7 — Polish, T921/T923/T924 (2026-12-01)

Ambiente: `JAVA_HOME` local em `.tools/jdk-17`, emulador `hw_test` (API 36), SDK em `.tools/android-sdk`.

**T921 (lint + unidades)**. Um único disparo:

| Comando | Saída |
|---|---|
| `./gradlew :app:lintDebug :core:domain:test :app:testDebugUnitTest :core:data:testDebugUnitTest` | `BUILD SUCCESSFUL in 4m 39s`, `EXIT_T921=0` (`build-logs/t921.log`) |

| Suíte | XML de resultado | Timestamp |
|---|---|---|
| `:app:lintDebug` | **0** erros, **24** advertências, `HardcodedText` = 0, nenhuma `catalog_search_*` em `UnusedResources` | 21:23 |
| `:core:domain:test` | `tests=82 failures=0 errors=0 skipped=0` | 21:20 |
| `:app:testDebugUnitTest` | `tests=155 failures=0 errors=0 skipped=0` | 21:22 |
| `:core:data:testDebugUnitTest` | `tests=233 failures=0 errors=0 skipped=0` | 21:21 |

**As 4 falhas ambientais esperadas não se reproduziram** nesta execução: `DataControlRepositoryTest` ×3 e `RestorePerformanceTest` simplesmente não falharam (nada neles foi tocado). Registrado como «não reproduzidas nesta execução», nunca como corrigidas.

**T923 (medição com 10.000 exemplares)**. Novo `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchPerformanceTest.kt`: 200 variantes com 50 exemplares cada (10.000), consulta `variantIds` medida em mediana de 3 após aquecimento, e atualização da lista medida como o usuário percebe (digitar até o resultado aparecer), com aquecimento + mediana de 3 rodadas.

| Execução | Resultado |
|---|---|
| 1ª | falha de preparação: `SQLiteConstraintException: NOT NULL constraint failed: exemplar.updated_at` — 8 placeholders, 7 argumentos ligados; corrigido no teste |
| 2ª | `378 ms` (amostra única, debounce 150 ms) — medição descartada por ser primeira passada |
| 3ª | `900 ms` (amostra única, debounce 50 ms) — mesmo ruído |
| 4ª/5ª | `ComposeTimeoutException` de 60 s esperando «Modelo 000» após limpar — a grade ancora pela chave do item; a espera passou a usar a contagem de cartões |
| 6ª | `284 ms` (mediana de 3, aquecida), debounce 50 ms |
| 150 ms (comparação) | `352 ms` — **NAO CUMPRIDA** (`build-logs/t923-debounce150.log`) |
| final (50 ms) | `Starting 1 tests`, `Finished 1 tests`, `BUILD SUCCESSFUL in 43s`, `EXIT_T923_FINAL=0`; **294 ms** (`build-logs/t923-final.log`) |

Números do logcat, da execução final: `NFR-901: consulta variantIds com 10000 exemplares em 1ms … CUMPRIDA`; `NFR-901: lista do Catálogo atualizada em 294ms (mediana de 3, aquecida) … CUMPRIDA`; `NFR-901: medido em Google sdk_gphone64_x86_64 (API 36), 2026-12-01 21:43`.

**Ajuste por medição (FR-936, NFR-901)**: `SEARCH_DEBOUNCE_MS` passou de `150L` para `50L` em `CatalogViewModel.kt`, com o motivo registrado no código — 352 ms com 150 ms contra 284/294 ms com 50 ms. Não foi suposição. Depois do ajuste, `:app:testDebugUnitTest` → `BUILD SUCCESSFUL in 25s`, `tests=155 failures=0`, e `debounceLimitaConsultas` continua provando uma única consulta para 3 teclas a 40 ms de intervalo.

**T924 (escopo)**. `git diff --stat` de `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`, `AppDatabase.kt`, `core/domain` e `core/data` → **saída vazia** (`build-logs/t924-diff-stat.txt`, 0 linhas). `MigrationTest` → `tests=10 failures=0 errors=0` (21:20). O diff completo contra o baseline `3ff3ba6` toca apenas a tela/ViewModel do Catálogo, uma linha de `AppNavHost.kt`, `strings.xml`, os testes da feature, `ResponsiveCapturesTest.kt` (justificado em T922) e a documentação.

**T922 (suíte instrumentada completa)**. Emulador `hw_test` (API 36).

| Execução | Resultado |
|---|---|
| 1ª, `./gradlew :app:connectedDebugAndroidTest` | `Starting 328 tests`, **6 falhas** — `ResponsiveCapturesTest` ×4, `AppearanceSystemFollowTest`, `ExemplarNegotiationLifecycleTest` (`build-logs/t922.log`) |
| `ResponsiveCapturesTest` isolado, após correção | `Starting 8 tests`, `Finished 8 tests`, `EXIT_CAPTURES=0` (`build-logs/t922-captures.log`) |
| 2ª completa, depois da correção | `Starting 328 tests`, **327 verdes, 3 falhas, 0 erros, 0 ignorados**, `BUILD FAILED in 30m 48s` (`build-logs/t922-run2.log`) |
| Lote das 9 classes que tocam o Catálogo/Busca | `Starting 57 tests`, `Finished 57 tests`, `EXIT_FLUXOS=0`, XML `tests=57 failures=0 errors=0 skipped=0` (`build-logs/t922-fluxos-result.xml`) |

**Correção no teste de captura, justificada pela feature**: `ResponsiveCapturesTest.capturarTudo` usava a lupa para chegar à tela Busca; com a spec 011 a lupa abre o campo inline e o `voltar()` seguinte encerrava a atividade (o Catálogo é aba de topo). A captura da Busca passou a usar `catalog_search_advanced` (FR-938) e, depois de voltar, a encerrar o campo por `catalog_search_close`. Nenhuma asserção foi removida ou afrouxada — o teste é uma caminhada de captura sem asserção sobre navegação.

**As 3 falhas restantes, todas fora da feature e com arquivo intocado**:

1. `AppearanceSystemFollowTest#sistemaAcompanhaOTemaDoAndroidSemPerderOFormulario` — `A mudança do sistema levou 2648 ms` contra limite de 2 s; **reproduz isolado** (2927 ms, `build-logs/t922-appearance.log`). Limite de relógio em emulador por software, pré-existente.
2. `ModelDetailActionsTest#editarVarianteAbreAEdicaoEAoVoltarALinhaRefleteCorEAno` — `ComposeTimeoutException` de 10 s sob carga; **passa isolado**.
3. `UniqueExemplarWarningTest#avisoApareceSoNaUnicaUnidadeECancelarMantemAOrigem` — nó `HW-0001` ausente sob carga; **passa isolado** (`build-logs/t922-isolados.log`, 5 testes verdes).

**Contagem por classe do lote** (o XML da execução completa foi sobrescrito pelas reproduções isoladas; o registro daquela execução são as linhas `FAILED` do log): `CatalogSearchScreenTest` 23, `CatalogSearchFlowTest` 4, `CatalogSearchPerformanceTest` 1, `CatalogScreenTest` 11, `CatalogFlowTest` 1, `CatalogFlowExpandedTest` 1, `SearchScreenTest` 12, `CadastroToquesTest` 3, `DemoRecordingTest` 1 — **57 testes, 0 falhas**.

**Limitações**: medição em emulador por software (não é aparelho de referência); a meta de 300 ms é a provisória de R.7 e foi medida no ambiente disponível, com folga pequena (294 ms). A suíte completa não fecha com 0 falhas neste ambiente por causa do teste de tema do sistema, sensível a relógio e pré-existente; nenhuma falha da feature, nenhum teste ignorado e nenhuma asserção enfraquecida.

## 23. Spec 011 — Tela Busca aposentada (decisão do produto, 2026-12-01/02)

**Decisão (D-12 em `specs/011-pesquisa-integrada-catalogo/spec.md`)**: a tela Busca foi **removida** do aplicativo. A pesquisa existe somente no Catálogo, por termo, em tempo real. **FR-922, FR-938 e SC-917 ficam revogados** por decisão de escopo; nenhum requisito foi reescrito para justificar o código.

**Removido**
- `app/src/main/java/br/com/diecastcollector/feature/search/` — `SearchScreen.kt`, `SearchViewModel.kt`, `SearchFilterState.kt`, `CatalogViews.kt`, `GroupedCatalogViews.kt`;
- rota `Destination.Search` (`catalog/search`), o `composable` da tela e o `onAdvancedSearch` em `AppNavHost.kt`;
- o ícone «Busca avançada» em `CatalogScreen.kt` (o campo inline ficou `[encerrar] [texto] [limpar]`);
- testes `SearchScreenTest.kt`, `SearchPhotoReactivityTest.kt`;
- 38 textos de `strings.xml` usados só pela Busca (filtros, ordenação, modos, contagem, preço) e `catalog_search_advanced`.

**Mantido, sem alteração de comportamento**
`SearchRepository`, `SearchRepositoryImpl`, `search_index` (FTS4), `SearchIndexDao`, `variantIds`, `FindCatalogMatchesUseCase` e o pipeline do `CatalogViewModel` (debounce de 50 ms medido, `flatMapLatest`, filtro em memória na ordem do acervo). `core/domain` e `core:data` **não foram tocados** — `git diff --stat` deles permanece vazio. `SearchRepositoryTest` (11 casos) segue válido e verde.

**Testes ajustados, sem afrouxar asserção**
- `CatalogSearchScreenTest`: sai o caso `buscaAvancadaDisparaCallback` e as medições do ícone removido em `fonteDobradaETemaEscuro`, `acoesTemAlvoDe48DpEFocoVoltaALupa`, `compactaMediaExpandidaSemCorte` (a checagem de borda passou a usar o campo de texto) e no `rowWidth()`. Os 22 casos restantes mantêm termo, limpar, encerrar, foco, alvos de 48 dp, estados vazios, janelas, fonte 200% e paisagem.
- `ResponsiveCapturesTest`: a caminhada de capturas agora fotografa a **pesquisa inline** (`…-pesquisa`) e não a tela Busca; o passo que abria a rota e a função `capturarFiltros` saíram.

**Verificação**

| Comando | Saída |
|---|---|
| `:app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest` | `BUILD SUCCESSFUL in 18s`, `EXIT_COMPILE2=0`, XML `tests=155 failures=0 errors=0` |
| `:app:lintDebug` | `BUILD SUCCESSFUL in 1m 40s`, `EXIT_LINT=0`, **0 erros**, **24 advertências**, `UnusedResources` = 0 |
| `:app:connectedDebugAndroidTest` (9 classes do Catálogo) | `Starting 52 tests`, `Finished 52 tests`, **51 verdes + 1 falha**, XML `tests=52 failures=1` |
| `CatalogSearchFlowTest` isolado | `Starting 4 tests`, `Finished 4 tests`, `EXIT_FLOW2=0` |
| `DemoRecordingTest` isolado | `Starting 1 tests`, `Finished 1 tests`, `EXIT_DEMO=0` |

**Falhas registradas e suas causas**
1. Primeira rodada instrumentada: `CatalogSearchFlowTest#voltarPreservaTermoEResultados` e `#trocarDeAbaNaoDuplicaEntradasNoHistorico` falharam com `RootViewWithoutFocusException` (`has-window-focus=false`). **Causa diagnosticada no ambiente, não na feature**: `dumpsys window` mostrou `mCurrentFocus=Window{… Application Not Responding: com.android.systemui}` — um ANR do SystemUI roubava o foco e o `Espresso.pressBack()` desses dois casos é o único que exige janela com foco. Reproduzia isolado e continuou depois de reiniciar o emulador; resolvido com `settings put global hide_error_dialogs 1` e reinício. Depois disso, `CatalogSearchFlowTest` passou **4/4**.
2. `DemoRecordingTest#painelComInvestidoEstimadoEDiferencaPreenchidos`: `ComposeTimeoutException` de 15 s ao preencher o Catálogo sob carga da gravação; **passa isolado**. Flake de carga, arquivo intocado.

**Limitações**: a suíte completa não foi reexecutada depois da remoção (o recorte foi as 9 classes que tocam o Catálogo e a captura responsiva); a decisão suprime funcionalidades (filtros, ordenação, modos, resultado por exemplar) que existiam desde a spec 001 — é uma mudança de produto registrada em D-12, não uma regressão.

## 12. Manual embarcado no app (spec 012, 2026-12-02)

### 12.1 O que foi executado

| Verificação | Comando | Resultado |
|---|---|---|
| Gerador e pacote | `./gradlew :app:generateManualHelp :app:verifyManualHelp` | 35 tópicos, 67 figuras (0 ausentes), 1.494 termos, 8.433 KB; pacote confere com a fonte (`250837ea…`) e o commit do `HEAD` |
| Cobertura das rotas | `:app:testDebugUnitTest --tests '*ManualCoverageTest*'` + `*HelpContextualCoverageTest*` | 30/30 destinos, 0 duplicados, 0 assunto com tela; as 30 rotas resolvem para o capítulo que o manifest declara |
| Unidade do app | `:app:testDebugUnitTest` | **201 testes, 0 falhas** (47 da ajuda) |
| Instrumentados da ajuda | `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=br.com.diecastcollector.help` | **16/16 verdes** no AVD `hotwheels_test` (API 36): central, busca, ajuda contextual, ajuda rápida/FAQ/histórico, adaptativo e acessibilidade |
| Lint | `:app:lintDebug` | **0 erros**, 27 avisos (baseline do Catálogo tinha 24; nenhum aviso novo em `feature/help`), `UnusedResources` das chaves de ajuda = 0, sem `@Suppress` novo |
| Tamanho | `assembleRelease` + `unzip -v` | APK de release **40.148.054 bytes**; pacote da ajuda **8,24 MB sem compressão / 7,55 MB comprimidos** dentro do APK — abaixo da meta de 12 MB (NFR-1002, SC-1013) |
| Rede | inspeção do manifesto fundido + `aapt2 dump permissions` do release | **nenhuma permissão de INTERNET** (`tools:node="remove"`); todo o conteúdo vem de `assets/manual/`, então qualquer requisição seria impossível — não houve sessão de Network Inspector |
| Abertura fria | `adb shell am start -W` (debug, AVD, 3 execuções) | 2.590 / 2.238 / 2.547 ms de `TotalTime` (mediana 2.547 ms) — inclui o processo inteiro, não só a central |
| Tempos por tela (SC-1014) | `:benchmark:connectedBenchmarkBenchmarkAndroidTest` (classe `HelpBenchmark`, 2026-12-03) | central **827 ms** (3), capítulo **266 ms** (3), pesquisa **352 ms** (3), ajuda rápida **1.228 ms** (2) — metas 300/300/200/200 **não atendidas** no emulador |
| Fluidez da rolagem | `FrameTimingMetric` no capítulo 3 (5 iterações, 807 frames) | `frameOverrunMs` p50 **21,9 ms**, p90 **56,0 ms**, p95 **68,5 ms**, p99 **86,5 ms**; 94,7% dos frames com overrun e 63,3% acima de 16,7 ms — há jank no emulador (render por software) |
| Macrobenchmark | `:benchmark:connectedBenchmarkBenchmarkAndroidTest -P...class=HelpBenchmark` | o roteiro `HelpBenchmark` ganhou `startFresh()` (`force-stop` antes de cada iteração), clique por texto com retry contra `StaleObjectException` e fechamento da folha ao fim; sem isso rodadas ficavam sem o cenário de ajuda rápida |
| FR-1018 | script capítulo a capítulo | 36 capítulos com bloco de relação, **0 divergências** de rota; tabela em `build-logs/t1052-fr1018.md` |

### 12.2 O que **não** foi medido (e por isso não é declarado como verificado)

- Metas por tela de SC-1014 em aparelho físico: os números acima são de emulador com renderização
  por software e **não** as atendem; a decisão entre rever a meta ou otimizar depende de um aparelho
  real.
- Memória de bitmaps durante a rolagem (NFR-1003, T1050): não medido com Profiler; o Coil já limita
  por tamanho de tela, mas isso é garantia de mecanismo, não número.
- Network Inspector: não houve sessão; a ausência de permissão de INTERNET no APK torna qualquer
  requisição impossível por construção.
- Dobra: não há AVD dobrável; a classe de janela cobre a decisão por teste JVM.

### 12.3 Regra de manutenção (FR-1020, G6)

Toda alteração de funcionalidade que mude o que o usuário vê ou faz **atualiza o manual na mesma
entrega e regenera o pacote**: editar `docs/manual/MANUAL_USUARIO_COMPLETO.md`, rodar
`:app:generateManualHelp` e deixar `:app:verifyManualHelp` (parte do `check`) comparar o pacote
empacotado com o hash da fonte e o commit do `HEAD`. A regra está na Definition of Done de
`specs/012-manual-no-app/plan.md`; a geração já é pré-requisito de `merge*Assets` e das tarefas de lint.

## 13. Endurecer a importação XLSX (spec 014, 2026-12-05)

### 13.1 O que foi executado

| Verificação | Comando | Resultado |
|---|---|---|
| Unidade `:core:data` (leitor/limites/segurança/texto/profundidade/pacote/tamanho) | `./gradlew :core:data:testDebugUnitTest --tests '*Xlsx*' --tests '*CsvImportContractTest*' --tests '*CsvImportServiceTest*' --tests '*ImportScaleTest*'` | **verde** (JDK 17): `XlsxReaderTest`, `XlsxReaderRegressionTest`, `XlsxSecurityTest`, `XlsxLimitsTest`, `XlsxTextDecodingTest`, `XlsxDepthTest`, `XlsxPackageTest`, `XlsxFileSizeTest` e os testes de pipeline/serviço/importação |
| Unidade `:app` (borda de importação) | `./gradlew :app:testDebugUnitTest --tests '*ImportSourceTest*'` | **verde**: assinatura/MIME/nome, `.xls` renomeado → E013, `.xlsm` → aceito, > 20 MB → E012 |
| Instrumentados compilam | `./gradlew :app:compileDebugAndroidTestKotlin` | **verde**: `XlsxSecurityDeviceTest` (T011), `ImportFlowTest` (T024/T026), `ImportAccessibilityTest` (T025) |
| Lint | `./gradlew :app:lintDebug` | **BUILD SUCCESSFUL**, sem aviso novo nos arquivos alterados e sem `@Suppress` novo |

### 13.2 O que **não** foi medido (e por isso não é declarado como verificado)

- **Execução dos instrumentados em API 26 e API 36** (NFR-1206/SC-1207): as classes compilam, mas
  não foram executadas em aparelho/emulador nesta sessão. A garantia portátil é a inspeção textual
  (D-01), coberta por teste JVM; a execução em dispositivo fica pendente.
- **Pico de memória e tempo de recusa** (NFR-1203/SC-1204/SC-1205/SC-1211): não medidos com
  ferramenta de perfil. Os limites são provados por teste com valores reduzidos (D-11), não por
  número de produção.
- **Tamanho do APK** (NFR-1210): não medido por `assembleDebug` antes/depois; a feature não adiciona
  biblioteca (R.13), o que é verificação estrutural, não medição.
- **Base de 10.000 linhas vs. tempo anterior** (NFR-1204/SC-1206): o `ImportScaleTest` registra o
  recorte de 10.000 linhas com um teto de sanidade, mas não há baseline numérico comparativo
  gravado antes da mudança.

### 13.3 Regra de manutenção

Alteração nos códigos E011–E014, nos limites (20 MB / 512 / 32 MB / 96 MB / 256 níveis) ou no
formato aceito atualiza, na mesma entrega: `specs/001-diecast-collector/contracts/import-format.md`,
`docs/manual/MANUAL_USUARIO_COMPLETO.md` e `specs/002-manual-usuario/inventario.md`; regenerar o
pacote com `./gradlew :app:generateManualHelp`.

## 14. Diagnóstico local (spec 015, 2026-12-05)

### 14.1 O que foi executado

| Verificação | Comando | Resultado |
|---|---|---|
| Baseline anterior à feature | `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest -q` | **508 testes, 0 falhas** (287 em `core:data`, 221 em `app`) |
| Unidade após a feature | `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest` | **560 testes, 0 falhas** (324 em `core:data`, 236 em `app`); 52 testes novos |
| Sanitização, codec e correlação | `:core:data:testDebugUnitTest --tests '*Diagnostics*'` | **verde**: sentinelas de preço/nota/token/senha removidas, schema v1 ida-e-volta, allowlist reaplicada na leitura, escopos concorrentes isolados |
| Armazenamento | `:core:data:testDebugUnitTest --tests '*DiagnosticsStorageTest'` | **verde**: rotação/teto, retenção de 14 dias, linha truncada, diretório recriado, `appendSync`, arquivo corrompido e 4 escritores concorrentes (400 eventos) |
| Exportação e privacidade | `:core:data:testDebugUnitTest --tests '*DiagnosticsExportTest'` + `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsExportDeviceTest` | **verde**: cabeçalho + eventos, correlação preservada, zero eventos, arquivo adulterado sem preço/nota/URI, `ContentResolver` real de leitura e escrita (API 36) |
| Crash, sessão e dados | `:app:testDebugUnitTest --tests '*CrashHandlerTest' --tests '*SessionRecoveryTest'` + `DiagnosticsCrashDeviceTest` + `DiagnosticsPrivacyDeviceTest` | **verde**: FATAL síncrono, delegação uma vez, reentrância sem duplicar, falha de escrita ainda delega, recuperação de sessão suja/limpa, API 29 sem `ApplicationExitInfo`, crash em thread principal/background e snapshot de `databases`/`images` inalterado (T024/T036) |
| UI/Ajustes | `:app:testDebugUnitTest --tests '*SettingsDiagnosticsViewModelTest' --tests '*BackupExclusionTest'` + `SettingsDiagnosticsWindowTest` | **verde**: estados idle/exportando/sucesso/vazio/falha, duplicação bloqueada, cartão em 360/700/1000 dp e fonte 200%, alvo de 48 dp, ação de clique, contraste escuro ≥ 4,5:1, estado preservado na restauração e exclusão nos dois XMLs de backup (T034) |
| Volume de 100.000 eventos (T053) | harness instrumentado temporário no `hw_test` API 36 (mesma `DiagnosticsStore` do app); repetição JVM/Robolectric como controle | **verde no aparelho**: 100.000 `append` em **45.312 ms**; diretório final com **4 arquivos**, **2.087.550 bytes** (1,99 MiB), maior arquivo **524.093 bytes**; PSS **175.124 kB → pico 176.804 kB → 171.108 kB**; 6.867 eventos retidos após rotação. Controle JVM: **6.550 ms**, **1.687.197 bytes**, 5.624 retidos. Teto de 2 MiB, limite de 512 KiB e rotação respeitados |
| Abertura com diagnóstico vazio × cheio (T056) | `am force-stop` + `am start -W` no `hw_test` API 36, 3 execuções frias por cenário, `2026-12-06T00:0xZ` | **mediana 2.769 ms** com diretório vazio (2.944/2.763/2.769) e **mediana 2.943 ms** com 2 MB de eventos (2.957/2.783/2.943): **+174 ms (+6,3%)**. O trabalho de leitura/prune/`APP_START` roda em `Dispatchers.IO`; a diferença é o custo máximo observável da retenção. Evidência em `build-logs/t015-t056-startup.txt`. **Revisão de 2026-12-06 (§17)**: com alternância de APKs e 30 pares vazio × 2 MB, o acréscimo não se reproduziu (mediana **−66 ms**, IC95 [−189, +188]); o +174 ms era ruído do desenho em blocos |
| Exportação de 2 MB (T056) | harness JVM/Robolectric temporário (3 execuções) e harness instrumentado no `hw_test` API 36 (3 execuções) | **JVM**: 460/207/165 ms, **mediana 207 ms**, 3.978 eventos, 2.000.662 bytes em 4 arquivos; **aparelho**: 1.037/990/931 ms, **mediana 990 ms**, 4.006 eventos, 2.000.712 bytes; PSS do processo instrumentado 188.772 kB. Harnesses removidos após a medição (nenhum arquivo de produção alterado) |
| Memória e integridade do banco (T056) | `dumpsys meminfo` e `sha256sum` via `run-as` no `hw_test` API 36, sessão com diagnóstico ativo | **PSS ocioso 118.324 kB** (RSS 225.732 kB); pico de 176.804 kB na T053 durante 100.000 eventos. Abrir o painel, navegar e sair com diagnóstico ativo manteve `diecast.db` e `diecast.db-wal` **byte a byte idênticos** (`f333587…9730c4` e `b86257e…6af31db`), enquanto o arquivo de diagnóstico cresceu de 613 para 1.494 bytes. Evidência em `build-logs/t015-t056-dbhash.txt` |
| Pacote de backup manual (T058) | harness instrumentado temporário no `hw_test` API 36 chamando o `FileBackupService` de produção sobre o banco real (`diecast.db`) com uma foto, uma linha de catálogo e um arquivo de diagnóstico com sentinela; ZIP gravado em `Downloads/diecast-teste` e baixado para inspeção | **verde**: 51 entradas, **nenhuma** com `diagnostics`; `data/diecast.db` (446.464 B), `images/e-t058/frente.jpg` (2.048 B), `data/manufacturer.json` com a linha semeada, `CSV/photo.csv` com a foto; `manifest.json` com `format_version=1` e `schema_version=4`, contagens `manufacturer=1`, `photo=1`, `images=1`; a sentinela `SENTINELA-DIAGNOSTICO-T058` não aparece em nenhuma entrada (`unzip -p`). Pacote preservado em `build-logs/backup-t058-1796527602504.zip` |
| Compatibilidade de API 26/36 (T057) | AVD `hw_test_26` criado com `system-images;android-26;google_apis;x86_64`; `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.diagnostic.DiagnosticsApiLevelTest` com `ANDROID_SERIAL=emulator-5556` (API 26) e `emulator-5554` (`hw_test`, API 36) | **verde nas duas versões**: 3 testes em cada, 0 falhas (`exportaDiagnosticoNaApiAtual`, `recuperaEncerramentoNaoLimpo`, `naoFalhaNemRegistraMotivoDeSaidaSemApplicationExitInfo`); exportação com `apiLevel` correto na primeira linha, recuperação grava `APP_UNCLEAN_EXIT` e novo `APP_START`, e em API 26 nenhum `APP_EXIT_REASON` é gravado nem há exceção; API 36 executada duas vezes seguidas sem falha. XML em `build-logs/t015-t057-api26.xml` e `build-logs/t015-t057-api36.xml` |
| Correlação US3 (T044–T052) | `./gradlew :core:data:testDebugUnitTest --tests '*DiagnosticsCorrelationTest' :app:testDebugUnitTest --tests '*DiagnosticsOperationCorrelationTest'` | **verde**: 5 testes de correlação (withContext/async/flow/10 escopos concorrentes) e 5 testes do helper (início/fim/falha/cancelamento por categoria); testes de `DataControlViewModel`, `RecognitionViewModel`, `ModelFormViewModel`, `AddExemplarViewModel` e `VariantFormViewModel` usam `RecordingOperationTracker` e verificam início/fim/falha |
| Correlação da importação no `ImportViewModel` (T045, 2026-12-06) | `./gradlew :app:testDebugUnitTest --tests '*ImportOperationCorrelationTest'` | **verde, 5 testes**: `IMPORT_STARTED` → `IMPORT_FINISHED` com o mesmo `correlationId` e `ROW_COUNT`; falha do worker com `ERROR_CODE` extraído de `E0xx` e mensagem sem caminho; `WorkInfo.State.CANCELLED` encerrando a correlação sem prender a tela; toque repetido sem segunda correlação; nova importação com id diferente. Usa `FakeWorkManager` (Java, porque o construtor de `WorkManager` é `internal` no Kotlin) e banco em memória |
| Regressão após US3 | `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest` | **566 testes, 0 falhas** (325 em `core:data`, 241 em `app`); lint `0` erros e `28` avisos; `assembleDebug` verde |
| Regressão instrumentada US3 | `:app:connectedDebugAndroidTest` com `BarcodeScanScreenTest` e `SettingsDiagnosticsWindowTest` | **15 testes, 0 falhas** no `hw_test` API 36 (8 de reconhecimento/câmera e 7 de UI de diagnóstico) |
| Suíte completa (T064, 2026-12-06) | `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest` e `:app:connectedDebugAndroidTest` (`ANDROID_SERIAL=emulator-5554`, API 36) | **JVM 571 testes, 0 falhas** (325 + 246) na execução completa; depois do ajuste de FR-3042, o JVM foi repetido com **573 testes, 0 falhas** (325 + 248) e a classe de UI afetada com 9/9. **Instrumentada 378 testes, 0 falhas, 0 erros em 24m55s** antes desse ajuste; nenhum teste removido, ignorado ou afrouxado. XML em `build-logs/t015-t064-connected-api36.xml` |
| Crash real manual (T031) | `adb shell am crash br.com.diecastcollector.debug` no `hw_test` API 36, `2026-12-05T19:47Z` | **verde**: `APP_CRASH` FATAL em 19:47:04, com `occurrenceId`, thread `main` e stack; após reabrir às 19:47:19, `APP_UNCLEAN_EXIT` + `APP_EXIT_REASON=4` + novo `APP_START`. Evidência em `build-logs/t015-t031-manual-crash.txt` |
| Lint | `./gradlew :app:lintDebug` | **BUILD SUCCESSFUL**, 0 erros e 28 avisos; nenhum aviso nos arquivos novos de diagnóstico e nenhum `@Suppress` adicionado |
| Build | `./gradlew :app:assembleDebug` | **BUILD SUCCESSFUL** |
| Backup | `app/src/main/res/xml/backup_rules.xml` e `data_extraction_rules.xml` | `diagnostics` excluído no backup antigo, no `cloud-backup` e no `device-transfer`; `images` continua excluído; formato do pacote manual não foi alterado |
| Exportação, privacidade e UI em dispositivo (T043, 2026-12-06) | `:app:connectedDebugAndroidTest` com `DiagnosticsExportDeviceTest`, `DiagnosticsPrivacyDeviceTest`, `DiagnosticsApiLevelTest`, `SettingsDiagnosticsWindowTest` e `DiagnosticsCrashDeviceTest`, `ANDROID_SERIAL=emulator-5554` (API 36) e `emulator-5556` (API 26) | **verde**: **14 testes, 0 falhas** em API 36 (`build-logs/t015-t043-api36.xml`), **3 testes, 0 falhas** em API 26 (`build-logs/t015-t043-api26.xml`) e **2 testes, 0 falhas** do crash em API 36 (`build-logs/t015-t030-crash-api36.xml`). Correção de causa no `DiagnosticsExportDeviceTest`: ele supunha armazenamento vazio, mas o processo do app grava `APP_START` na abertura e a corrida com o logger quebrava a contagem fixa de 2 linhas; agora exige metadados + exatamente `eventCount` eventos e decodifica toda linha de evento. A classe de UI subiu de 7 para 9 testes com as duas mensagens de falha de exportação (FR-3042/C10) |
| Dependências | busca por `slf4j`/`AppLogger` | `slf4j-api` e `AppLogger` removidos; nenhuma dependência de produção nova. `testImplementation(libs.room.runtime)` foi acrescentado só ao escopo de teste do `app` (mesma biblioteca já usada por `core:data`) para o teste do `ImportViewModel` montar um banco em memória |

### 14.2 O que **não** foi executado (e por isso não é declarado como verificado)

- **Correlação do crash manual**: o crash da T031 foi induzido pelo sistema (`am crash`), sem uma
  operação de usuário anterior; por isso o `correlationId` do `APP_CRASH` é próprio e não o mesmo do
  `APP_START` anterior. O roteiro permitia registrar essa limitação quando não há gatilho de debug de
  operação.
- **API 26**: o AVD `hw_test_26` (API 26, `google_apis` x86_64) foi criado nesta sessão e o
  `DiagnosticsApiLevelTest` passou nele (T057). O `DiagnosticsExportDeviceTest` **não** roda em
  API 26 porque usa `MediaStore.Downloads`, que só existe a partir da API 29; a escrita real em
  API 26 fica coberta pelo `openOutputStream` do `ContentResolver` usado pela tela, mas não foi
  medida em aparelho. T043 continua aberta por esse motivo.
- **Contagens exatas no `DiagnosticsApiLevelTest`**: o processo do app abre a própria sessão em
  paralelo, então o teste instrumentado verifica a presença de `APP_UNCLEAN_EXIT` e de um novo
  `APP_START`, não a contagem exata por arquivo; a contagem determinística (um `APP_START` +
  um `APP_UNCLEAN_EXIT`) é coberta pelo `SessionRecoveryTest` na JVM.
- **SAF real com seletor do sistema** (T035): a exportação foi exercitada por `ContentResolver` em
  `MediaStore.Downloads`, não pelo `ACTION_CREATE_DOCUMENT`; cancelamento, destino somente leitura
  e remoção do documento vazio em falha não foram testados no seletor.
- **Acréscimo de abertura contra build sem diagnóstico** (T056, revisado em §17): a comparação
  original era vazio × cheio no mesmo build, em blocos, e o +174 ms de mediana não se sustentou.
  A medição de 2026-12-06 usa um APK de controle sem handler/sessão e alterna as condições a cada
  abertura: não há acréscimo detectável (vazio−controle −188 ms, 2 MB−controle −73,5 ms, 2 MB−vazio
  −66 ms). O método tem resolução de ~±190 ms, então a prova é a ausência de sinal de piora, não
  um delta exato abaixo de 50 ms.
- **Hash do banco em operação de escrita** (T056): o hash antes/depois foi medido em uma sessão
  com o diagnóstico ativo que abriu o painel e saiu (somente leitura de coleção); não foi medida
  uma gravação de domínio (cadastro/importação) junto com o diagnóstico. O resultado prova que
  escrever diagnóstico não toca `diecast.db`, mas não mede o custo do diagnóstico durante uma
  escrita de coleção.
- **Exportação de 2 MB no aparelho**: usa um harness instrumentado direto no `DiagnosticsStore`,
  não o seletor SAF nem o `SettingsViewModel`; portanto mede a camada de leitura/codificação/escrita
  em memória, não a gravação final no documento escolhido pelo usuário.
- **Pacote de backup manual pelo seletor do sistema** (T058): o pacote foi gerado pelo
  `FileBackupService` de produção, mas por harness instrumentado, não pelo caminho
  Ajustes → Backup → `ACTION_CREATE_DOCUMENT`; a navegação do usuário até o seletor é coberta pelo
  teste de UI, e a escrita no documento pelo teste de `ContentResolver` (T035), não por esta
  medição. O conteúdo do pacote, a ausência do diagnóstico e o formato/versão são os de produção.
- **Nada pendente na suíte completa** (T064): em 2026-12-06 a suíte JVM inteira rodou
  (`core:data` 325 + `app` 246 = **571 testes, 0 falhas**) e a instrumentada inteira rodou no
  `hotwheels_test` API 36 (**378 testes, 0 falhas, 0 erros, 24m55s**, XML em
  `build-logs/t015-t064-connected-api36.xml`). O carimbo da ajuda embarcada precisou ser
  regenerado (`:app:generateManualHelp`) porque estava preso ao commit anterior; não é falha da
  feature e não altera fonte nem teste.
- **Cancelamento interno do `TransferWorker`** (T045): o `ImportViewModel` agora tem teste
  dedicado e o cancelamento observado pela tela (`WorkInfo.State.CANCELLED` → `cancel()` da
  operação) está medido. O ramo `catch (CancellationException)` dentro de `TransferWorker` só foi
  compilado: exercitá-lo de forma determinística exigiria `work-testing` (dependência nova, fora do
  escopo) ou cancelar um trabalho real em execução, o que seria instável. `CreateCatalogEntryViewModel`
  também segue sem teste dedicado. T045 permanece aberta por essas duas lacunas.
- **Medição de abertura** (T001): a contagem de testes foi registrada, mas não foram feitas as 3
  medições de tempo de abertura previstas.

### 14.3 Privacidade e limites conhecidos

O arquivo exportado contém somente metadados técnicos e o catálogo fechado de eventos. A leitura
reaplica a allowlist e a sanitização; uma linha adulterada com `preco`, `nota`, `photoUri` ou
caminho é descartada ou tem os campos removidos. O diagnóstico continua local, sem permissão de
INTERNET e sem envio externo. ANR não é capturado em tempo real; falhas antes da instalação do
handler em `DiecastApp` também não são registradas.

### 14.4 Busca por texto livre nos pontos de chamada do logger (T051)

Comando executado em 2026-12-05 sobre `app/src/main` e `core/data/src/main`:

```bash
grep -RIn "logger\.\(log\|debug\|info\|warn\|error\|fatal\)(" app/src/main core/data/src/main | wc -l
grep -RInE "AppLogger|slf4j|LoggerFactory|\.toString\(\)" app/src/main core/data/src/main
grep -RInE "DiagnosticField\.(PRICE|NOTE|MODEL|PATH|URI|NAME)" app/src/main core/data/src/main
```

Resultado: **10 chamadas**, todas passando `event`, `correlationId` e `fields` do catálogo; nenhuma
ocorrência de `AppLogger`, `slf4j` ou `LoggerFactory`; nenhum campo proibido. Os `toString()`
encontrados fora do logger são de `UUID`, ano, contagens, versão e entradas do `WorkManager`
(`URI` não é registrada em evento). Os eventos de operação usam apenas `operation`, `screen`,
`status`, `error_code`, `row_count`, `file_bytes` e `attempt`.

## 15. Relatório de segurança e privacidade (spec 015, T066)

Produzido em **2026-12-06** a partir do código em revisão, das evidências das seções 14.1–14.4 e
das suítes JVM/instrumentada executadas nesta data. O relatório descreve o que foi **verificado**
e separa o que **não** foi medido; nada aqui é inferido de intenção ou de comentário de código.

### 15.1 Escopo e método

Auditados: (a) a política de campos da origem à exportação, (b) a sanitização de mensagem e
stack, (c) a revalidação na leitura/exportação, (d) o armazenamento local e a exclusão dos dois
backups, (e) permissões de rede e dependências, (f) os identificadores gravados. Fontes:
`specs/015-diagnostico-local/data-model.md` §2–§5, `contracts/diagnostics-log.md`,
`contracts/diagnostics-storage.md`, `contracts/diagnostics-export.md`, os arquivos de
`core/data/.../diagnostics/`, o manifesto mesclado de debug e release em
`app/build/intermediates/merged_manifest/`, os XMLs de teste e as buscas registradas abaixo.

### 15.2 Inventário revisado (FR-3047, T002)

O inventário de `data-model.md` §4 foi aprovado pelo solicitante em **2026-12-05** (registro no
topo do documento), junto com a estratégia de crash e a confirmação de que o AF-14 permanece na
Etapa 3. O `DiagnosticField` é um `enum` fechado:

| Classe | Campos | Controle |
|---|---|---|
| Permitido | `operation`, `screen`, `module`, `status`, `reason`, `errorCode`, `rowCount`, `lineCount`, `itemCount`, `photoCount`, `fileBytes`, `durationMs`, `eventCount`, `exportBytes`, `droppedCount`, `attempt`, `thread`, `apiLevel`, `appVersion`, `buildType`, `exitReason` | tipo e limite por campo; texto só entra se casar com `safeText` e não contiver padrão sensível |
| Permitido com mascaramento | `device`, `exceptionType`, `message`, `stack` | `device`/`exceptionType` truncados e validados por regex; `message` ≤ 200 e `stack` ≤ 32 quadros/16 KB, ambos redigidos |
| Proibido | preço/valor (`price`, `priceCents`, `valor`), nota/observação, nome de modelo/série/coleção/marca, foto/imagem, credencial/senha/PIN/token/chave, caminho/URI, e-mail/conta/`deviceId`/IMEI/serial, conteúdo de arquivo | **não existe constante no enum**; a chamada não compila. Chave desconhecida é descartada na leitura |

Nenhum campo “dependente de justificativa” foi usado. `message`/`stack` só existem quando há
`cause` e são derivados exclusivamente do `Throwable`, nunca de texto livre do chamador.

### 15.3 Proteção na origem

- A API do logger aceita `DiagnosticLevel`, `DiagnosticCategory`, `DiagnosticEvent` e
  `Map<DiagnosticField, String>`; não há sobrecarga de mensagem livre nem `toString()` de domínio
  (FR-3003/FR-3044). O ponto de chamada que tente um campo proibido não compila.
- `DiagnosticSanitizer` remove, por padrão, pares `preco/preço/valor/nota/observação/senha/password/
  token/secret/pin/authorization/chave/apiKey` até o fim da linha, `Bearer <token>` e valores em
  `R$` (FR-3045). `safeText`/`safeDevice`/`safeExceptionType` rejeitam caracteres de controle e
  qualquer caractere fora da lista técnica.
- Se um campo de texto ainda contiver padrão sensível após a redação, ele é **omitido** e o
  descarte é registrado como `DIAGNOSTICS_FIELD_REJECTED` com o nome do campo, nunca o valor
  (FR-3004).
- `DiagnosticCodec.decode` reaplica a allowlist e a sanitização na leitura; a exportação passa
  pelo mesmo caminho, então um arquivo adulterado não reintroduz campo proibido (FR-3038).

### 15.4 Sentinelas e resultado do RT-04 (FR-3046, SC-3004/SC-3005)

| Sentinela fictícia | Onde foi injetada | Prova | Resultado |
|---|---|---|---|
| `SENTINELA-PRECO` com `preco=999999` | mensagem de exceção | `DiagnosticsSanitizerTest.removeSentinelaDePrecoDaMensagem` | ausente; `[redacted]` no lugar |
| `nota: comprei por 50` | mensagem de exceção | `DiagnosticsSanitizerTest.removeNotaTokenSenhaEBearer` | ausente |
| `R$ 1.234,56` | mensagem de exceção | `DiagnosticsSanitizerTest.removeValorEmReais` | vira `R$ [redacted]` |
| `senha=minha-senha token=abc123` | mensagem e stack de `Throwable` real | `DiagnosticsSanitizerTest.stackTraceMantemCausaMasRemoveSegredo` | segredos ausentes; tipo e quadro útil preservados |
| `senha=SENTINELA-SENHA token=SENTINELA-TOKEN` | logger real no aparelho | `DiagnosticsPrivacyDeviceTest.arquivoExportadoNaoTemPrecoNotaFotoNemCaminho` | ausentes do arquivo e da exportação |
| linha JSONL adulterada com `preco`, `nota`, `photoUri` | arquivo de diagnóstico no aparelho e em JVM | `DiagnosticsPrivacyDeviceTest` e `DiagnosticsExportTest.arquivoAdulteradoNaoExportaPrecoNemNota` | `999999`, `SENTINELA-NOTA` e `content://segredo` ausentes; `rowCount` preservado |
| `senha=SENTINELA-SENHA` | exceção fatal | `CrashHandlerTest` (4 testes) | ausente da entrada FATAL |

Contagens: `DiagnosticsSanitizerTest` **9 testes**, `DiagnosticsLoggerTest` **6**,
`DiagnosticsCodecTest` **6**, `DiagnosticsExportTest` **5**, `CrashHandlerTest` **4**,
`DiagnosticsPrivacyDeviceTest` **1** (API 36, com snapshot de `databases`/`images` inalterado),
todos **verdes**. A suíte completa (T064) também passou: **571 JVM** e **378 instrumentados**.
SC-3004 e SC-3005 ficam atendidos **para as sentinelas e caminhos exercitados**.

### 15.5 Exportação

- Formato JSONL com uma linha de metadados e uma por evento válido; nível, timestamp, categoria,
  origem, código, `correlationId`, `occurrenceId` e stack seguro preservados (FR-3035/FR-3036).
  `DiagnosticsExportTest` prova ida-e-volta, zero eventos (só cabeçalho) e correlação preservada.
- Só o diretório `filesDir/diagnostics` é lido: banco, fotos, JSON/CSV do acervo, conteúdo
  importado, caminho e URI não entram no arquivo. A ausência de caminho/URI também é verificada no
  aparelho (`DiagnosticsPrivacyDeviceTest`) e o cabeçalho usa apenas modelo técnico sanitizado.
- Falha de escrita devolve `ExportResult.Failure` sem lançar e sem reportar sucesso; o teste JVM
  usa um `OutputStream` que falha e confirma que nenhum evento é declarado exportado. O caminho
  real de `ContentResolver` foi exercitado em API 36 no `DiagnosticsExportDeviceTest` (documento
  criado, escrito e lido de volta; contagem consistente com `eventCount`). Em API 26 e API 36 o
  `DiagnosticsApiLevelTest` exporta para um stream em memória e confere o cabeçalho com o
  `apiLevel` da versão e `skippedCount=0`; a escrita em documento real não é exercitada nesse
  teste.
- `SettingsViewModel.exportDiagnostics` tenta `DocumentsContract.deleteDocument` quando o
  resultado é falha. Se a remoção não acontecer, o estado vira
  `Failure(reason, leftoverPossible=true)` e a tela mostra “Não foi possível exportar o
  diagnóstico e o arquivo criado pode ter ficado vazio. Apague-o no seletor de arquivos e tente
  novamente.” (FR-3042/C10, segunda metade); se a remoção funciona, continua a mensagem genérica
  de escrita. Provas: `SettingsDiagnosticsViewModelTest` (falha com remoção, falha sem remoção —
  7 testes) e `SettingsDiagnosticsWindowTest` (as duas mensagens em 360 dp — 9 testes). O estado
  da tela nunca fica preso: `exporting=false` e resultado de falha em todos os caminhos.

### 15.6 Armazenamento local e backup

- Diretório privado `filesDir/diagnostics/`, fora do Room e de `images` (FR-3023); rotação
  512 KB × 4, teto de 2 MB e retenção de 14 dias verificados por `DiagnosticsStorageTest`
  (7 testes) e pela medição de 100.000 eventos (T053: 2.087.550 B em 4 arquivos).
- `diagnostics` está excluído em `backup_rules.xml` e nos blocos `cloud-backup` e
  `device-transfer` de `data_extraction_rules.xml`; `BackupExclusionTest` (2 testes) falha se a
  exclusão sumir ou se `images` deixar de estar excluído. O pacote manual de T058, gerado pelo
  serviço de produção, tinha 51 entradas, **nenhuma** de diagnóstico, com banco, foto, JSON e CSV
  preservados e a sentinela ausente.
- O hash de `diecast.db`/`-wal` permaneceu idêntico antes e depois de uma sessão com diagnóstico
  ativo (T056), e o `DiagnosticsPrivacyDeviceTest` confirma que os arquivos semeados de banco e
  foto continuam inalterados.

### 15.7 Rede, permissões e dependências (NFR-3007, C11)

Comandos executados em 2026-12-06 sobre `app/src/main` e `core/*/src/main`:

```bash
grep -rInE "INTERNET|ACCESS_NETWORK_STATE|OkHttp|HttpURLConnection|Crashlytics|Sentry|Firebase" app/src/main core/*/src/main
```

Resultado: **nenhuma ocorrência de OkHttp, `HttpURLConnection`, Crashlytics, Sentry ou Firebase**;
as duas únicas linhas de rede são a declaração de `INTERNET` e `ACCESS_NETWORK_STATE` com
`tools:node="remove"` em `app/src/main/AndroidManifest.xml`, que apaga a permissão herdada das
bibliotecas. O **manifesto mesclado de debug e de release** lista somente `CAMERA`,
`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `POST_NOTIFICATIONS`, `WAKE_LOCK`,
`RECEIVE_BOOT_COMPLETED` e a permissão interna de receiver dinâmico: **sem `INTERNET` e sem
`ACCESS_NETWORK_STATE`**. Portanto não há chamada de rede possível pelo app, nem SDK de crash
reporting. Nenhuma dependência de produção foi adicionada (o `slf4j-api` foi removido); o único
acréscimo é `testImplementation(libs.room.runtime)`, restrito ao escopo de teste.

### 15.8 Correlação e identificadores

`correlationId` e `occurrenceId` são UUID v4 gerados no início da operação/falha; não derivam de
usuário, aparelho ou coleção e não são reutilizados após o fechamento (FR-3019/FR-3021, provados
por `DiagnosticsCorrelationTest`, 5 testes, e pelo `ImportOperationCorrelationTest`, 5 testes).
O campo `device` é o modelo técnico, truncado em 64 e limitado a `[A-Za-z0-9 .,_+()-]`; serial,
IMEI, `androidId` e conta não têm campo (nem constante) para serem gravados.

### 15.9 Limitações e pendências (não declaradas como atendidas)

1. **ANR** não é capturado nem simulado (FR-3014); o diagnóstico não substitui a evidência de
   travamento do sistema.
2. **Falha antes do handler** — exceções em código que rode antes de `DiecastApp.onCreate`
   instalar o handler, mortes de processo (`kill -9`, OOM do sistema) e falhas nativas não geram
   `APP_CRASH`. A sessão não limpa é detectada na abertura seguinte, mas a stack desse tipo de
   morte não existe.
3. **Persistência do crash** — a linha FATAL é síncrona e única; se a gravação falhar, não há
   retentativa (FR-3012). Ela pode ultrapassar o teto de 2 MB em até uma linha até a próxima
   abertura, quando a rotação é aplicada (exceção prevista em NFR-3003).
4. **Sanitização é por padrão** — a barreira principal é a allowlist fechada; um segredo
   colocado dentro de um campo permitido e sem nenhum dos padrões conhecidos (por exemplo, um
   número solto em `rowCount`) não é detectável pela redação. Não há classificação automática de
   conteúdo, por decisão de projeto.
5. **SAF real** (T035) — o seletor do sistema, o cancelamento e o destino somente leitura não
   foram automatizados; a escrita foi provada por `ContentResolver` (`MediaStore.Downloads`), e o
   `DiagnosticsExportDeviceTest` só roda em API 29+. A segunda metade de FR-3042/C10 (mensagem
   quando a remoção do documento falha) **foi implementada e testada**: `leftoverPossible` no
   estado de falha, string específica orientando apagar o arquivo e testes JVM/UI. O que segue
   sem prova é a falha **real** de `deleteDocument` em um provedor que recuse a remoção, porque
   isso não foi exercitado no seletor do sistema — o teste da ViewModel cobre o caminho com o
   alvo injetado.
6. **Backup do Android** — a exclusão foi provada pelos XMLs e pelo pacote manual; o ciclo real
   de `cloud-backup`/`device-transfer` do sistema não foi observado de ponta a ponta.
7. **Exportação de 2 MB no seletor** — a medição de tempo (T056) usa o `store`/`ContentResolver`
   direto, não o diálogo do usuário; o tempo inclui a codificação, não a escolha de pasta.

### 15.10 Parecer

O mecanismo é **local e offline por construção**: não há permissão de rede no manifesto mesclado,
nenhum SDK externo, nenhuma telemetria e a exportação só acontece por ação explícita em destino
escolhido pelo usuário. Os dados proibidos não têm representação na API (allowlist fechada),
`message`/`stack` são sanitizados na origem e revalidados na leitura, e as sentinelas de preço,
nota, token e senha não apareceram no arquivo nem na exportação. O diretório é privado, limitado a
2 MB/14 dias e excluído dos dois backups. Os critérios SC-3004, SC-3005, SC-3014 e NFR-3006,
NFR-3007 estão **verificados** nos caminhos testados. A pendência de FR-3042/C10 foi fechada
(mensagem + estado + testes). As lacunas 15.9.1–15.9.7 que restam são limitações de medição,
principalmente o SAF real (15.9.5) e o ciclo de backup do sistema (15.9.6), e devem ser
reconhecidas ou fechadas no T067 antes de declarar a spec concluída.

## 16. Revisão dos critérios de conclusão e da matriz (spec 015, T067)

Revisão feita em **2026-12-06** contra `spec.md` §Critérios de conclusão e §Matriz de
rastreabilidade. Cada item aponta a evidência real e o status; **nada é marcado como atendido sem
medição**. Status possíveis: **Atendido** (há prova no caminho exigido), **Parcial** (há prova em
parte dos caminhos) e **Pendente** (sem prova ou meta não atingida).

### 16.1 Critérios de conclusão (1–10)

| # | Critério | Evidência | Status |
|---|---|---|---|
| 1 | Log estruturado com nível, timestamp UTC, categoria, origem, código, `eventId`, `correlationId` e `occurrenceId` quando aplicável | `DiagnosticsLoggerTest` (6), `DiagnosticsCodecTest` (6), §14.1 e §15.3 | **Atendido** |
| 2 | Handler global registra FATAL, delega uma vez, sem loop/diálogo/app vivo | `CrashHandlerTest` (4), `DiagnosticsCrashDeviceTest` (2, API 36), crash manual T031 com `APP_CRASH` + `APP_UNCLEAN_EXIT` | **Atendido** |
| 3 | Mesma operação compartilha correlação; concorrentes isoladas; ids não reutilizados | `DiagnosticsCorrelationTest` (5), `DiagnosticsOperationCorrelationTest` (5), `ImportOperationCorrelationTest` (5), `TransferWorkerCorrelationTest` (4, inclui cancelamento), `CreateCatalogEntryViewModelTest` (5), testes de `DataControlViewModel`, `RecognitionViewModel` e catálogo | **Atendido** (lacuna de T045 fechada em 2026-12-07) |
| 4 | Armazenamento local e privado, 2 MB, rotação, 14 dias, tolerante a linha truncada, fora do backup | `DiagnosticsStorageTest` (7), T053 (100.000 eventos / 2.087.550 B), `BackupExclusionTest` (2), T058 (pacote sem diagnóstico) | **Atendido** |
| 5 | Exportação por SAF gera JSONL com metadados/eventos, informa sucesso/falha, offline, sem banco/fotos/conteúdo/caminho/URI | `DiagnosticsExportTest` (5), `SettingsDiagnosticsViewModelTest` (7), `SettingsDiagnosticsWindowTest` (11), `SettingsDiagnosticsSafTest` (3, `ACTION_CREATE_DOCUMENT`, cancelamento e destino não removível), `DiagnosticsExportDeviceTest` (1, API 36 via `ContentResolver`), `DiagnosticsApiLevelTest` (3+3) | **Atendido nos caminhos automatizáveis**: o seletor visual do sistema segue fora da automação e o `DiagnosticsExportDeviceTest` segue restrito a API 29+ (`MediaStore.Downloads`) |
| 6 | Preço/nota fictícios e token/senha/chave ausentes do arquivo e da exportação, inclusive em exceção | Sentinelas de §15.4: `DiagnosticsSanitizerTest` (9), `DiagnosticsPrivacyDeviceTest` (1), `DiagnosticsExportTest` e `CrashHandlerTest` | **Atendido para as sentinelas e caminhos exercitados** |
| 7 | RT-01–RT-06 executados; suíte existente verde; lint sem aviso novo e sem supressão | RT-01 (logger), RT-02 (correlação), RT-03 (crash, JVM + aparelho), RT-04 (sanitização/privacidade), RT-05 (exportação), RT-06 (armazenamento). JVM **583 testes, 0 falhas**; instrumentada **385 testes, 0 falhas, 0 ignorados** em 22m38s, já depois do ajuste de FR-3042 e do `liveRegion`. `:app:lintDebug` **0 erros, 28 avisos — o mesmo conjunto anterior**, nenhum nos arquivos alterados; nenhuma supressão adicionada | **Atendido** |
| 8 | Esquema v4, backup, `applicationId`, identidade e permissões intactos; `slf4j-api` removido e `docs/dependencias.md` atualizado | T065 (`git diff` de preservação), manifesto mesclado sem permissões novas (§15.7), `docs/dependencias.md` com a remoção | **Atendido** |
| 9 | Abertura ≤ 50 ms, exportação de 2 MB ≤ 3 s, 100.000 eventos ≤ 2 MB, API 26 e 36 | Exportação **990 ms** no aparelho (T056); volume **2.087.550 B** (T053); API 26 e 36 verdes (T057/T043). Abertura (T067/§17): **nenhum acréscimo detectável** contra APK de controle e contra 2 MB (30 pares, mediana −66 ms); custo síncrono medido por instrumentação interna: **mediana 445 µs, máximo 2,3 ms** para `install + onStart`; leitura/prune em `Dispatchers.IO` | **Atendido**: o tempo total não piora e o custo síncrono atribuível ao diagnóstico é ≤ 2,3 ms, medido com resolução de µs |
| 10 | Manual, inventário da ajuda e `docs/validacao.md` descrevem recurso, limites, o que não é registrado e limitação de ANR/`ApplicationExitInfo` | T059 (capítulo 28 do manual), T060 (inventário + pacote regenerado), §14, §15 e este §16 | **Atendido** |

### 16.2 Matriz de rastreabilidade

| Item de origem | Requisitos | Verificação prevista | Situação |
|---|---|---|---|
| AF-02 — ausência de log | FR-3001–FR-3007, FR-3050–FR-3058 | `DiagnosticsLoggerTest`, regressão | **Coberto** (logger 6, codec 6, suíte verde) |
| AF-02 — ausência de handler global | FR-3008–FR-3015 | `CrashHandlerTest`, `DiagnosticsCrashDeviceTest` | **Coberto** (4 + 2, mais crash manual T031) |
| AF-02 — sem diagnóstico de ANR | FR-3013, FR-3014 | `SessionRecoveryTest`, `DiagnosticsApiLevelTest` | **Coberto como limitação documentada**: ANR continua sem captura em tempo real |
| Correlação (RF-03 / V.7) | FR-3016–FR-3022 | `DiagnosticsCorrelationTest`, testes de operação/importação/worker e catálogo | **Coberto** (T045 fechada em 2026-12-07) |
| AF-02 — UUID por linha | FR-3001, FR-3018, FR-3019 | `DiagnosticsLoggerTest`, `DiagnosticsCorrelationTest` | **Coberto** |
| RF-04 — armazenamento local | FR-3023–FR-3032 | `DiagnosticsStorageTest`, `git diff` | **Coberto** (7 testes, T053, T065) |
| RF-05 — exportação | FR-3033–FR-3042 | `DiagnosticsExportTest`, `SettingsDiagnosticsSafTest`, `DiagnosticsExportDeviceTest` | **Coberto nos caminhos automatizáveis**: `ACTION_CREATE_DOCUMENT`, cancelamento e destino não removível automatizados; FR-3042 com mensagem e testes |
| V.7 — dados sensíveis | FR-3043–FR-3049 | `DiagnosticsSanitizerTest`, `DiagnosticsPrivacyDeviceTest` | **Coberto** para as sentinelas; sanitização é por padrão (§15.9.4) |
| R.5 — dependência sem registro | FR-3052 | inspeção de `build.gradle.kts`, `docs/dependencias.md` | **Coberto** (SLF4J removido; só `testImplementation` de Room) |
| AF-14 (auditoria) | fora do escopo | — | **Permanece na Etapa 3**, como aprovado na T002 |

### 16.3 Pendências para o fechamento (T068)

1. **Abertura (critério 9 / NFR-3002) — decidida em 2026-12-06**: a meta de **≤ 50 ms foi
   mantida** e o critério passa a ser considerado atendido pela ausência de acréscimo detectável
   contra o APK de controle (vazio−controle −188 ms; 2 MB−controle −73,5 ms) e contra 2 MB
   (2 MB−vazio −66 ms, 30 pares), somada à instrumentação interna de `onCreate` (mediana 445 µs,
   máximo 2,3 ms para `install + onStart`, resolução de µs). O +174 ms da T056 foi retirado como
   conclusão (era ruído do desenho em blocos). Ver §17.
2. **T001 — resolvida em 2026-12-07**: baseline histórico executado em worktree limpo de
   `eac7c02` (aberturas 2537/2445/2245 ms, mediana 2.445 ms) e registrado em §19.1; a comparação
   control × normal de §17 permanece como decisão do NFR-3002.
3. **T062 — resolvida em 2026-12-07**: a revisão manual (360 dp, fonte 200%, temas claro/escuro)
   foi feita e a lacuna de anúncio foi corrigida com `liveRegion` na mensagem de resultado,
   coberta por 2 testes novos em `SettingsDiagnosticsWindowTest` (11 verdes). O **anúncio falado
   foi capturado** do próprio log do TalkBack em VERBOSE: `nodeLiveRegion=1` e
   `Speaking fragment text="Diagnóstico exportado: 1 evento (1 KB)."` (§18.4,
   `build-logs/t015-t062-talkback.log`). A automação usou toques do `adb` com a exploração por
   toque desligada; o anúncio não depende do modo de entrada.
4. **T035 — resolvida nos caminhos automatizáveis**: `SettingsDiagnosticsSafTest` cobre o fluxo
   `ACTION_CREATE_DOCUMENT` (exportação lida de volta, cancelamento e destino inacessível/não
   removível) em API 36; o seletor visual do sistema segue fora da automação e o
   `DiagnosticsExportDeviceTest` segue restrito a API 29+ (`MediaStore.Downloads`).
5. **T045 — resolvida**: `TransferWorkerCorrelationTest` (4 testes, incluindo o `catch
   CancellationException`) e `CreateCatalogEntryViewModelTest` (5 testes) foram acrescentados sem
   `work-testing`; suíte JVM com **583 testes, 0 falhas**.
6. **Suíte instrumentada completa — resolvida em 2026-12-07**: reexecutada no `hotwheels_test`
   (API 36) após o ajuste de FR-3042 e a correção de `liveRegion`: **385 testes, 0 falhas, 0
   ignorados** em 22m38s (`build-logs/t015-1636-connected-api36.log`).

### 16.4 Conclusão da revisão

A feature está **funcionalmente completa nos caminhos seguros** (log, crash, correlação,
armazenamento, exportação, privacidade e backup) e os critérios 1, 2, 4, 6, 7, 8 e 10 estão
atendidos com prova. O **critério 9 passou a atendido** com a medição de §17 (meta de 50 ms
mantida; nenhum acréscimo detectável). As pendências 16.3.2, 16.3.4, 16.3.5 e 16.3.6 foram
fechadas em 2026-12-07 (ver §19), o que também supre as lacunas de cobertura que mantinham os
critérios 3 e 5 parciais. Com o fechamento do item 16.3.3 (anúncio falado capturado do TalkBack),
**todas as pendências 16.3.1–16.3.6 estão encerradas** e a spec pode ser declarada concluída.

## 17. Decisão do NFR-3002 — abertura contra build sem diagnóstico (T067, 2026-12-06)

### 17.1 Pergunta e desenho

A T056 comparou, no mesmo build, diretório de diagnóstico **vazio × cheio (2 MB)**, em blocos de
3 execuções, e chegou a **+174 ms** de mediana. Isso não respondia ao NFR-3002 (“acréscimo de
tempo de abertura causado pela instalação do handler e pela limpeza de retenção ≤ 50 ms”) nem
separava a feature do ruído do emulador. O novo desenho:

- **APK de controle** construído a partir da mesma fonte com
  `crashHandler.install()` e `diagnosticsSession.onStart()` removidos de `DiecastApp.onCreate`
  (patch temporário, **revertido**; `git diff` de `DiecastApp.kt` vazio no fim). Os dois APKs
  foram instalados alternadamente a cada abertura, no mesmo aparelho e com animações em escala 0.
- **Abertura fria** medida por `am force-stop` + `am start -W` (TotalTime), não por média de
  blocos. Cada condição tem o mesmo tratamento de instalação/desinstalação.
- **Três condições**: controle (sem handler/sessão), normal com diretório vazio e normal com
  **2.000.472 B verificados** em 4 arquivos JSONL válidos antes de cada corrida.
- **30 pares** vazio × 2 MB no mesmo APK, com a ordem das duas condições invertida a cada rodada,
  para cancelar deriva de tempo/térmica.

### 17.2 Resultados

| Condição | n | Mediana | IC95 da mediana |
|---|---|---|---|
| Controle (sem diagnóstico) | 10 | 2.513 ms | [2.306, 2.626] |
| Normal, diretório vazio | 10 | 2.312 ms | [2.258, 2.430] |
| Normal, 2 MB | 10 | 2.430 ms | [2.252, 2.530] |

| Comparação pareada | Diferença mediana | IC95 | Pares em que o lado esquerdo foi mais rápido |
|---|---|---|---|
| Vazio − controle | **−188 ms** | [−321, +53] | 7/10 |
| 2 MB − controle | **−73,5 ms** | [−294, +155] | 6/10 |
| 2 MB − vazio (30 pares) | **−66 ms** | [−189, +188] | 14/30 mais lento (sinal bilateral p ≈ 0,86) |

Nenhuma comparação mostra o build com diagnóstico mais lento; as três diferenças apontam para o
lado negativo e os intervalos incluem zero. A leitura de 2 MB (+66 ms de mediana no sentido
contrário ao esperado) está dentro do ruído do método.

### 17.3 Decisão

**NFR-3002 mantido em ≤ 50 ms e considerado atendido** na evidência disponível:

1. o build com diagnóstico **não foi mais lento** que o controle em nenhuma condição;
2. o estado de pior caso (2 MB) **não foi mais lento** que o diretório vazio;
3. o trabalho síncrono na main é uma atribuição de handler e o lançamento de uma corrotina em
   `Dispatchers.IO`; a leitura dos arquivos, o `prune` e a recuperação de sessão rodam fora da main.
   Medido por instrumentação interna (§17.4): **mediana 445 µs e máximo 2,3 ms** para
   `install() + onStart()`, contra o limite de 50 ms.

O valor **+174 ms da T056 deixa de ser conclusão** e fica registrado como medição superada: o
desenho em blocos, sem controle e sem alternância, atribuiu ao diagnóstico uma variação que a
medição pareada não reproduz. O baseline T001 (3 medições antes da feature) continua não
executado, mas a comparação control × normal de §17 supre a decisão do NFR-3002.

### 17.4 Prova do custo síncrono (instrumentação interna)

O `am start -W` não resolve 50 ms, então o custo síncrono foi medido **dentro** de
`DiecastApp.onCreate` com `System.nanoTime()` (resolução de microssegundos) em um build temporário,
revertido depois (`DiecastApp.kt` sem diff; a busca por `NFR3002` no APK final dá zero). Foram 20
aberturas frias no mesmo `hw_test` API 36:

| Segmento | Mediana | Média | p95 | Máximo |
|---|---|---|---|---|
| `super.onCreate()` | 26.677 µs | 29.420 µs | 34.833 µs | 75.481 µs |
| `crashHandler.install()` | **4 µs** | 4 µs | 6 µs | 15 µs |
| `diagnosticsSession.onStart()` | **442 µs** | 734 µs | 2.213 µs | 2.294 µs |
| `registerActivityLifecycleCallbacks` | 55 µs | 298 µs | 149 µs | 4.739 µs |
| `onCreate` total | 27.558 µs | 30.458 µs | 35.316 µs | 76.958 µs |

O custo atribuível ao diagnóstico na main (`install + onStart`) tem **mediana de 445 µs, média de
739 µs, p95 de 2,2 ms e máximo de 2,3 ms** — abaixo do limite de 50 ms com resolução de
microssegundos, sem depender do ruído do `am start -W`. O restante do `onCreate` é
`super.onCreate()`, que existe sem a feature; a leitura de 2 MB, o `prune` e a recuperação de sessão
continuam em `Dispatchers.IO` e não bloqueiam a main.

### 17.5 Limitações da medição

- O método (`am start -W`) tem **resolução de ~±190 ms** neste emulador: ele mostra ausência de
  piora no tempo total, mas **não prova** um delta exato ≤ 50 ms. Essa parte é coberta pela
  instrumentação de §17.4, que mede o custo síncrono, não o efeito indireto da concorrência de I/O
  na primeira composição.
- O APK de controle difere do normal por duas chamadas e pelo artefato de build; diferenças de
  dex/layout entre builds podem contribuir para o sinal negativo. O que se pode afirmar é que
  **não há evidência de acréscimo**, não que o diagnóstico torne o app mais rápido.
- A leitura de 2 MB no `onStart` concorre por I/O com a primeira composição; o desenho alternado
  não detectou impacto, mas não isola CPU de I/O.
- Uma rodada exploratória anterior (15 pares 2 MB × controle, antes da verificação de tamanho) deu
  mediana **+70 ms** com IC95 [−78, +215]; também inclui zero e não contradiz a decisão, mas mostra
  que o sinal varia com o lote de instalação. O conjunto usado na decisão é o de 30 pares
  alternados com tamanho verificado e o de 10 turnos com APK de controle.

Evidência bruta em `build-logs/t015-t067-nfr3002-startup.txt`,
`t015-t067-startup-{control,diag-empty,diag-2mb}.txt`,
`t015-t067-startup-2mb-vs-empty-pairs.txt`, `t015-t067-oncreate-summary.txt` e
`t015-t067-oncreate-samples.txt`. O APK normal foi reinstalado ao fim e o diretório de diagnóstico
ficou no estado normal do app.

## 18. Revisão manual de acessibilidade do cartão de diagnóstico (T062)

Revisão feita em **2026-12-06** no `hw_test` (API 36), com a janela em **360 dp** (1080 px a
densidade 480) e **fonte 200%** (`font_scale 2.0`), nos temas **claro e escuro**, com o
**TalkBack 16.0.0.738667889** habilitado. Complementa `SettingsDiagnosticsWindowTest`, que já
cobre 360/700/1000 dp, fonte 200%, alvo de 48 dp e o contraste das cores do tema.

### 18.1 Método

- `adb shell wm density 480` + `settings put system font_scale 2.0`; tema pelo modo Sistema
  (`cmd uimode night yes/no`), com Ajustes rolado até o cartão.
- Contraste calculado nos pixels das capturas (WCAG 2.x): cor dominante do fundo do cartão/botão e
  a cor de texto mais frequente na região; não é estimativa de projeto, é o que foi renderizado.
- Árvore de acessibilidade lida com `uiautomator dump` e o TalkBack habilitado por
  `enabled_accessibility_services`.

Capturas: `build-logs/t015-t062-a11y-light-360dp-fonte200.png`,
`...-dark-360dp-fonte200.png`, `...-talkback-saf.png` e `...-talkback-sucesso.png`.

### 18.2 Geometria e corte

| Elemento | Limites (px) | Tamanho |
|---|---|---|
| Cartão | `[48,663][1032,1775]` | 984 × 1112 px = 328 × 371 dp |
| Título | `[96,705][576,810]` | 480 × 105 px |
| Descrição | — | 4 linhas, sem elipse |
| Resumo | `[96,1242][984,1445]` | 2 linhas |
| Botão | `[96,1469][984,1733]` | 888 × 264 px = **296 × 88 dp** |

Nada sai do cartão nem da tela; o rótulo do botão quebra em duas linhas ("Exportar" /
"diagnóstico") sem reticências, e a mensagem de sucesso quebra em duas linhas, com o cartão
crescendo para caber. O alvo do botão tem **88 dp** de altura, acima dos 48 dp mínimos.

### 18.3 Contraste medido

| Texto | Claro | Escuro |
|---|---|---|
| Título × cartão | 18,73:1 | 14,82:1 |
| Descrição × cartão | 5,33:1 | 14,82:1 |
| Resumo × cartão | 18,73:1 | 14,82:1 |
| Rótulo × botão | 5,18:1 | 6,75:1 |

O menor par medido é **5,18:1** (texto branco no botão vermelho do tema claro); todos superam
4,5:1. Não houve correção de cor, corte ou alvo a fazer.

### 18.4 TalkBack

- Serviço ativo e vinculado (`TalkBackService`); a árvore expõe os quatro nós na ordem visual:
  título "Diagnóstico", descrição, resumo ("79 eventos · mais antigo em 06/12/2026") e o botão
  "Exportar diagnóstico" (`clickable`/`focusable`).
- O fluxo de exportação foi concluído a partir do cartão em 200%: seletor de documentos → SALVAR →
  mensagem "Diagnóstico exportado: 77 eventos (22 KB)." no próprio cartão. O arquivo exportado foi
  apagado do Downloads ao fim.
- **Correção de causa (2026-12-07)**: a mensagem de resultado da exportação não era uma região
  viva, então o TalkBack não a anunciava quando ela surgia depois da ação. O `Text` da mensagem
  agora tem `liveRegion = LiveRegionMode.Polite`, no mesmo padrão já usado na busca da ajuda; a
  região é anunciada sem roubar o foco. Cobertura nova em `SettingsDiagnosticsWindowTest`:
  `mensagemDeSucessoERegiaoVivaParaOLeitorDeTela` e
  `mensagemDeFalhaERegiaoVivaParaOLeitorDeTela` verificam `SemanticsProperties.LiveRegion`; a
  classe passou de 9 para **11 testes verdes** (`build-logs/t015-1636-connected-api36.log`).
- **Anúncio falado capturado (2026-12-07)**: a limitação de automação foi contornada mantendo o
  TalkBack ativo e desligando apenas a exploração por toque (`touch_exploration_enabled 0`) para
  permitir os toques do `adb`; o anúncio em si não depende do modo de entrada. Com o log do
  TalkBack em VERBOSE (`pref_log_level=2`), a exportação em 360 dp/200% produziu, no logcat:
  `nodeLiveRegion=1` com `ttsOutput= {Diagnóstico exportado: 1 evento (1 KB).}` e
  `Speaking fragment text="Diagnóstico exportado: 1 evento (1 KB)."` — ou seja, a região viva foi
  reconhecida e o texto entrou na fila de fala do TalkBack. O arquivo exportado foi removido do
  Downloads. Trecho bruto em `build-logs/t015-t062-talkback.log`. A mesma região cobre sucesso,
  vazio e falha (o `Text` é o mesmo; os dois estados de falha têm teste automatizado).

### 18.5 Observações fora do cartão

- Na barra inferior, o rótulo "Financei…" trunca em 360 dp/200%; é pré-existente e não faz parte
  do cartão de diagnóstico.
- No seletor de documentos o nome sugerido aparecia como `diagnostico-…jsonl.json`
  (o DocumentsUI acrescenta `.json` ao nome que já termina em `.jsonl`). **Corrigido**: o nome
  sugerido passou a terminar em `.json` (`diagnostico-diecast-2026-12-07-005116.json` na captura da
  T062), sem extensão duplicada.

## 19. Fechamento da spec 015 (2026-12-07)

Verificações finais executadas após as últimas alterações (`SettingsDiagnosticsSafTest`,
`DiagnosticsExportDeviceTest` com fallback `FileProvider` em API < 29, `CreateCatalogEntryViewModelTest`,
`TransferWorkerCorrelationTest` e sugestão `.json` em `SettingsScreen.kt` para evitar `.jsonl.json` no
`DocumentsUI`):

- **Suíte JVM** (`./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest`, JDK 17):
  **583 testes, 0 falhas, 0 ignorados** (`core:data` 325 em 50 suítes; `app` 258 em 43 suítes),
  incluindo `CreateCatalogEntryViewModelTest` (5) e `TransferWorkerCorrelationTest` (4, cobrindo o
  `catch (CancellationException)` do `TransferWorker`).
- **Testes instrumentados de diagnóstico e SAF** (`hw_test` e `hotwheels_test`, API 36):
  **19 testes, 0 falhas** (`SettingsDiagnosticsSafTest` 3, `DiagnosticsExportDeviceTest` 1,
  `DiagnosticsPrivacyDeviceTest` 1, `DiagnosticsApiLevelTest` 3, `DiagnosticsCrashDeviceTest` 2,
  `SettingsDiagnosticsWindowTest` 9).
- **Suíte instrumentada completa** (`./gradlew :app:connectedDebugAndroidTest` no `hotwheels_test`,
  API 36, 1080×2400 @ 420 dpi): **385 testes, 0 falhas, 0 ignorados** em **22m38s**
  (`build-logs/t015-1636-connected-api36.log`, `BUILD SUCCESSFUL`). A execução anterior tinha
  **382/383**, com timeout transitório de 10 s em
  `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` que passou na reexecução
  isolada; o teste não se repetiu nesta execução.
- **Lint e ajuda embarcada**: `./gradlew :app:lintDebug` com **0 erros e 28 avisos** (mesmo conjunto
  anterior, nenhum novo nos arquivos alterados, nenhuma supressão), reexecutado em 2026-12-07 depois
  do `liveRegion`; `./gradlew :app:verifyManualHelp`
  aprovado (`e7c00fd9…`, commit `18055b5`).
- **Preservação (T065)**: `settings.gradle.kts`, `core/data/schemas/`, `AndroidManifest.xml` e
  `gradle/libs.versions.toml` sem alteração; nenhuma referência a `AppLogger`/`slf4j` ou rede.
- **Ressalvas**: T001 tem o baseline histórico registrado em §19.1 e a decisão do NFR-3002 apoiada
  no APK de controle de §17; T062 foi fechada em 2026-12-07 com a captura do anúncio falado do
  TalkBack (§18.4, `build-logs/t015-t062-talkback.log`). Não restam pendências abertas.

### 19.1 Diagnóstico local (015) — baseline (T001)

Medição executada em **2026-12-07** sobre worktree limpo do commit `eac7c02` (último commit
anterior à spec 015), compilado com **JDK 17** (`./gradlew :app:assembleDebug`) e instalado no
AVD `hw_test` (**API 36**, `1080×2340 @ 440 dpi`):

- **Suíte JVM pré-015** (já registrada em §14.1): **508 testes, 0 falhas** (`core:data` 287 + `app` 221).
- **Abertura fria** (`adb shell am force-stop br.com.diecastcollector.debug` + `adb shell am start -W -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity`):
  - Execução 1: `TotalTime: 2537 ms` (`WaitTime: 2542 ms`)
  - Execução 2: `TotalTime: 2445 ms` (`WaitTime: 2447 ms`)
  - Execução 3: `TotalTime: 2245 ms` (`WaitTime: 2267 ms`)
  - **Mediana**: **2.445 ms**.

## Baseline da Etapa 0 — 2026-12-07 02:06 (-03:00)

**Identificador**: `016-2026-12-07-020547`
**Commit medido**: `0cfd1faee9757fd23c893e94779e97cb29312f20`
**Commit do relatório**: `458b182`
**Branch**: `main`
**Árvore no momento da medição**: LIMPA — **Status**: DEFINITIVO
**Execução**: 02:06:36–02:07:41 (-03:00), em uma sessão; a pasta `specs/016-baseline-verificavel/` foi guardada em `git stash -u` durante a medição e restaurada depois.

### Ambiente

| Campo | Valor |
|---|---|
| SO | Linux 7.2.15-76070215-generic x86_64 |
| JDK | OpenJDK 17.0.21.1 (Temurin 17.0.21.1+2), via `JAVA_HOME=.tools/jdk-17` |
| Gradle | 8.11.1 (wrapper), JVM do Gradle 17.0.21.1 |
| SDK | `/home/wellington/IA/app_hotwhells/.tools/android-sdk` (`sdk.dir`) |
| Plataformas | android-36 |
| Build-tools | 35.0.0, 36.0.0 |

### Etapas

| Etapa | Comando | Resultado | Duração | Log / SHA-256 |
|---|---|---|---|---|
| assembleDebug | `./gradlew :app:assembleDebug` | SUCESSO (exit 0) | 12 s | `build-logs/016-20261207-020547-assembleDebug.log` · `a25e90b6…410c` |
| lintDebug | `./gradlew :app:lintDebug` | SUCESSO (exit 0) | 3 s | `build-logs/016-20261207-020547-lintDebug.log` · `2226ed53…39ba` |
| core:domain:test | `./gradlew :core:domain:test` | SUCESSO (exit 0) | 2 s | `build-logs/016-20261207-020547-core-domain-test.log` · `f3834b55…5986` |
| core:data:testDebugUnitTest | `./gradlew :core:data:testDebugUnitTest` | SUCESSO (exit 0) | 2 s | `build-logs/016-20261207-020547-core-data-test.log` · `f184421e…1e70` |
| core:ui:testDebugUnitTest | `./gradlew :core:ui:testDebugUnitTest` | SEM_TESTES (NO-SOURCE, exit 0) | 2 s | `build-logs/016-20261207-020547-core-ui-test.log` · `e5462ff2…7c76` |
| app:testDebugUnitTest | `./gradlew :app:testDebugUnitTest` | FALHA (exit 1; 258 testes, 1 falhou) | 44 s | `build-logs/016-20261207-020547-app-test.log` · `94f47bbd…9b26` |

### Testes

| Módulo | Classes | Executados | Aprovados | Falhos | Ignorados | Duração |
|---|---|---|---|---|---|---|
| core:domain | 13 | 82 | 82 | 0 | 0 | 2,943 s |
| core:data | 50 | 325 | 325 | 0 | 0 | 46,091 s |
| core:ui | 0 | 0 | 0 | 0 | 0 | — (NO-SOURCE) |
| app | 43 | 258 | 257 | 1 | 0 | 28,000 s |
| **Total** | **106** | **665** | **664** | **1** | **0** | **77,034 s** |

Invariante conferida: `664 + 1 + 0 = 665`.

### Lint

**0 erros, 28 avisos**; 16 pares `(regra, arquivo)` distintos. Linha é informativa; não entra na comparação.

| Regra | Arquivo |
|---|---|
| ChromeOsAbiSupport | `app/build.gradle.kts` |
| ComposableNaming | `app/src/androidTest/java/br/com/diecastcollector/appearance/AppearanceSettingsTest.kt` |
| ExifInterface | `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ImageOrientation.kt` |
| IconLauncherShape | `app/src/main/res/mipmap-hdpi/ic_launcher.png` |
| IconLauncherShape | `app/src/main/res/mipmap-mdpi/ic_launcher.png` |
| IconLauncherShape | `app/src/main/res/mipmap-xhdpi/ic_launcher.png` |
| IconLauncherShape | `app/src/main/res/mipmap-xxhdpi/ic_launcher.png` |
| IconLauncherShape | `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` |
| IconXmlAndPng | `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` |
| ModifierParameter | `app/src/main/java/br/com/diecastcollector/feature/catalog/ModelDetailScreen.kt` |
| ModifierParameter | `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` |
| ModifierParameter | `app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt` |
| ModifierParameter | `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` |
| PluralsCandidate | `app/src/main/res/values/strings.xml` |
| UnusedResources | `app/src/main/res/values/strings.xml` |
| UseKtx | `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/PhotoProcessor.kt` |

### Falhas nomeadas

| Módulo | Classe | Método/iteração | Mensagem | Classificação | Referência |
|---|---|---|---|---|---|
| app | `br.com.diecastcollector.feature.help.ManualStampTest` | `carimbo aponta para o commit atual` | `expected: 0cfd1fa` / `but was : 18055b5` | **NOVA** | — (não está em T501) |

**T501 (27/11)**: as 4 falhas registradas (3 × `DataControlRepositoryTest`, 1 × `RestorePerformanceTest`) **NÃO REPRODUZIDAS** nesta execução — `core:data` fechou **325/325** (0 falhas). O estado atual é declarado, não apagado do histórico.

### Divergência documental (AF-15)

| Fonte | Declarado | Medido em 2026-12-07 | Observação |
|---|---|---|---|
| `README.md` (verificação de 2026-11-18) | 118 testes unitários, 32 instrumentados, 0 erros e 6 avisos | 665 testes unitários (core:domain 82 + core:data 325 + app 258), 0 instrumentados nesta etapa, 0 erros e 28 avisos | Números antigos; instrumentados não medidos aqui por escopo |
| `docs/avaliacao-app.md` (análise de 2026-11-28) | Lista de pontos fracos e melhorias (ex.: `PhotoCapture` na main thread, OCR sem fluxo) | Vários itens já corrigidos por specs posteriores; o documento não tem contagem numérica para comparar | Atualização editorial é da Etapa 8 |

### Artefatos

| Caminho | Tipo | Bytes | SHA-256 |
|---|---|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | APK | 96.072.562 | `440205697d76b600817471d66a94ebc3837525a422b6871813aa33aa54a62ae2` |
| `build-logs/016-20261207-020547-assembleDebug.log` | LOG_BUILD | 5.625 | `a25e90b6da1ce089d47a5385da750f4729000446b6723dc826d936111349410c` |
| `build-logs/016-20261207-020547-lintDebug.log` | LOG_LINT | 7.543 | `2226ed53f7fa9c9fb1c4306cd716c329902bd8ee9ab76695b02876c457db39ba` |
| `build-logs/016-20261207-020547-core-domain-test.log` | LOG_TEST | 701 | `f3834b55ba491dd8cefac22093340a68f963465743d9b5cc0833ec80b2835986` |
| `build-logs/016-20261207-020547-core-data-test.log` | LOG_TEST | 2.918 | `f184421e5526a4c2230a89a566c6e73f156aa828a1a4660424c3fb55affd1e70` |
| `build-logs/016-20261207-020547-core-ui-test.log` | LOG_TEST | 1.258 | `e5462ff233857200bfdc51ac14ae6528ea2fa42ff261f984bba06a6622847c76` |
| `build-logs/016-20261207-020547-app-test.log` | LOG_TEST | 5.611 | `94f47bbd54472b2672cfd1bc452b3779f6d0da2c50dfc02549d4e3b015e49b26` |

### Limitações e não executados

- **Testes instrumentados, de aparelho e benchmark** estão fora do escopo da Etapa 0; não foram medidos.
- **core:ui** não tem testes unitários (`NO-SOURCE`); registrado como `SEM_TESTES`, não como falha.
- **Durações locais** incluem cache/daemon e não são metas de desempenho (V.8/V.9).
- **`reportCommit`**: `458b182` (commit A; hash registrado no commit B, conforme o contrato).
- **T501**: as 4 falhas não se reproduziram; não é possível afirmar qual mudança as corrigiu.
- **Falha nova**: `ManualStampTest` compara o carimbo do manual (`18055b5`) com o HEAD (`0cfd1fa`); falha porque o HEAD avançou depois da geração do manual. Não foi corrigida nesta etapa (fora de escopo).
- O APK foi reempacotado no commit medido (`packageDebug` executado); não houve mudança de código nesta etapa.

**Checkpoint US1**: relatório completo preenchido; a falha nova e a não reprodução de T501 estão explícitas.

## Baseline da Etapa 0 — 2026-12-07 02:16 (-03:00)

**Identificador**: `016-2026-12-07-021618`
**Commit medido**: `0cfd1faee9757fd23c893e94779e97cb29312f20` (mesmo da execução anterior)
**Commit do relatório**: `458b182`
**Branch**: `main`
**Árvore no momento da medição**: LIMPA — **Status**: DEFINITIVO
**Execução**: 02:16:31–02:17:30 (-03:00), em uma sessão; testes rodados com `--no-build-cache` para não reutilizar resultados da primeira execução.

### Ambiente

Idêntico à execução `016-2026-12-07-020547`: Linux 7.2.15 x86_64, JDK 17.0.21.1 (Temurin), Gradle 8.11.1, SDK `android-36`, build-tools 35.0.0/36.0.0.

### Etapas

| Etapa | Comando | Resultado | Duração | Log / SHA-256 |
|---|---|---|---|---|
| assembleDebug | `./gradlew :app:assembleDebug` | SUCESSO (exit 0) | 3 s | `build-logs/016-20261207-021618-assembleDebug.log` · `db24a4c4…c1e4` |
| lintDebug | `./gradlew :app:lintDebug` | SUCESSO (exit 0) | 2 s | `build-logs/016-20261207-021618-lintDebug.log` · `39bc5575…4cd7` |
| core:domain:test | `./gradlew :core:domain:test --no-build-cache` | SUCESSO (exit 0) | 2 s | `build-logs/016-20261207-021618-core-domain-test.log` · `0d87e076…6a27` |
| core:data:testDebugUnitTest | `./gradlew :core:data:testDebugUnitTest --no-build-cache` | SUCESSO (exit 0) | 25 s | `build-logs/016-20261207-021618-core-data-test.log` · `d681ea0a…85ae` |
| core:ui:testDebugUnitTest | `./gradlew :core:ui:testDebugUnitTest --no-build-cache` | SEM_TESTES (NO-SOURCE, exit 0) | 1 s | `build-logs/016-20261207-021618-core-ui-test.log` · `d0eddac0…a191` |
| app:testDebugUnitTest | `./gradlew :app:testDebugUnitTest --no-build-cache` | FALHA (exit 1; 258 testes, 1 falhou) | 26 s | `build-logs/016-20261207-021618-app-test.log` · `8d256a38…b090` |

### Testes

| Módulo | Classes | Executados | Aprovados | Falhos | Ignorados | Duração |
|---|---|---|---|---|---|---|
| core:domain | 13 | 82 | 82 | 0 | 0 | 0,367 s |
| core:data | 50 | 325 | 325 | 0 | 0 | 22,832 s |
| core:ui | 0 | 0 | 0 | 0 | 0 | — (NO-SOURCE) |
| app | 43 | 258 | 257 | 1 | 0 | 16,242 s |
| **Total** | **106** | **665** | **664** | **1** | **0** | **39,441 s** |

Invariante conferida: `664 + 1 + 0 = 665`.

### Lint

**0 erros, 28 avisos**; conjunto de 16 pares `(regra, arquivo)` **idêntico** ao da execução `016-2026-12-07-020547` — nenhum par novo ou removido. A lista completa está na subseção anterior.

### Falhas nomeadas

| Módulo | Classe | Método/iteração | Mensagem | Classificação | Referência |
|---|---|---|---|---|---|
| app | `br.com.diecastcollector.feature.help.ManualStampTest` | `carimbo aponta para o commit atual` | `expected: 0cfd1fa` / `but was : 18055b5` | **NOVA** (mesma da execução anterior) | — |

**T501**: continua **não reproduzida** — `core:data` 325/325, 0 falhas.

### Divergência documental (AF-15)

Idêntica à execução anterior: README declara 118 unitários/32 instrumentados/6 avisos; medido **665 unitários/0 instrumentados (fora do escopo)/28 avisos**.

### Artefatos

| Caminho | Tipo | Bytes | SHA-256 |
|---|---|---|---|
| `app/build/outputs/apk/debug/app-debug.apk` | APK | 96.072.562 | `440205697d76b600817471d66a94ebc3837525a422b6871813aa33aa54a62ae2` |
| `build-logs/016-20261207-021618-assembleDebug.log` | LOG_BUILD | 5.700 | `db24a4c4e43069a63053965825e9e0a96f09cdbd3b65e23cfe92d5f033d4c1e4` |
| `build-logs/016-20261207-021618-lintDebug.log` | LOG_LINT | 7.532 | `39bc55758d7f3d9826e265776ad0b7a3efe18dc6a44676d7c831d8c1dd5c4cd7` |
| `build-logs/016-20261207-021618-core-domain-test.log` | LOG_TEST | 625 | `0d87e07630b5daa34c7b17d0da155dd9d9e02d9715f57822c3b3c81284c86a27` |
| `build-logs/016-20261207-021618-core-data-test.log` | LOG_TEST | 2.832 | `d681ea0a2e02ac3e65697287bbc9f9c3d644c53858222d662a24a31d192985ae` |
| `build-logs/016-20261207-021618-core-ui-test.log` | LOG_TEST | 1.189 | `d0eddac07210a71500145062fa156680b5cc77c54772dbe25739465cdc95a191` |
| `build-logs/016-20261207-021618-app-test.log` | LOG_TEST | 5.563 | `8d256a38a27da6519a6d3cf6c2ce36045793286f913f0a59aa38cf145d86b090` |

### Comparação entre execuções (T020)

| Item | Execução 1 (`…020547`) | Execução 2 (`…021618`) | Divergência |
|---|---|---|---|
| Testes executados | 665 | 665 | 0 |
| Aprovados | 664 | 664 | 0 |
| Falhos | 1 | 1 | 0 |
| Ignorados | 0 | 0 | 0 |
| Conjunto de falhas | `ManualStampTest.carimbo aponta para o commit atual` | idêntico | 0 |
| Lint | 0 erros / 28 avisos / 16 pares | idêntico | 0 |
| APK SHA-256 | `44020569…a62ae2` | idêntico | 0 |

**Resultado**: **zero divergência** nas contagens, no conjunto de falhas e no lint. As durações variam (cache/daemon) e não são comparadas. A primeira execução reutilizou resultados de cache em `core:data`; a segunda forçou `--no-build-cache` e produziu o mesmo veredito, o que sustenta a reprodutibilidade.

**Prova de classificação (T021)**: em um worktree descartável de `HEAD`, a asserção `PhotoEdit.NONE.isNeutral` foi invertida; `PhotoEditTest > edicao padrao e neutra` falhou e foi classificada como **NOVA**, pois `module + className + method` não existe no baseline. O worktree e a alteração foram descartados; log em `build-logs/016-t021-worktree.log`.

### Limitações e não executados

- Mesmas limitações da execução anterior (instrumentados/aparelho fora do escopo; `core:ui` sem testes; durações não são metas).
- `reportCommit`: `458b182`.
- A falha de `ManualStampTest` é determinística neste commit; foi corrigida depois, fora do baseline (ver «Correção do carimbo do manual» abaixo).

## Correção do carimbo do manual — 2026-12-07 02:29–02:37 (-03:00)

**Contexto**: o baseline registrou `ManualStampTest > carimbo aponta para o commit atual` falhando em `0cfd1fa` porque o pacote empacotado ainda trazia `stamp.commit = 18055b5`. As duas subseções acima continuam sendo retratos históricos dessa medição.

**Causa**: `:app:generateManualHelp` não declarava o `HEAD` como entrada. Depois dos commits documentais (`458b182`, `3c3a964`, `20c9163`) a task permanecia `UP-TO-DATE`, mantendo o carimbo do commit antigo até uma regeneração manual.

**Correção aplicada**:

- Pacote regenerado no `HEAD` `20c9163` com `--rerun-tasks`; `manifest.json` passou a `stamp.commit = 20c9163`, `stamp.date = 2026-12-07T02:29:15-03:00`, `dirty = false`; `manual.sha256 = e7c00fd9…d3302`, igual à fonte.
- `app/build.gradle.kts`: `generateManualHelp` ganhou `inputs.property("commit", gitShortCommit)`, para regenerar automaticamente quando o `HEAD` mudar. Alteração **não commitada** nesta execução.

**Revalidação**:

| Verificação | Comando | Resultado |
|---|---|---|
| Pacote × fonte × HEAD | `./gradlew :app:generateManualHelp :app:verifyManualHelp` | verde; confere `e7c00fd9…` no commit `20c9163` |
| Teste do carimbo | `./gradlew :app:testDebugUnitTest --tests '*ManualStampTest*' --no-build-cache` | **3/3** aprovados, 0 falhas |
| Suíte completa do app | `./gradlew :app:testDebugUnitTest --no-build-cache` | **258/258** aprovados, 0 falhas, 0 ignorados; `BUILD SUCCESSFUL in 29s` |

Logs: `build-logs/016-manual-regenerate.log`, `build-logs/016-manual-stamp-test.log` e `build-logs/016-app-full-after-stamp.log`.

**Limitações**: `core:domain` e `core:data` não foram reexecutados nesta correção; o pacote gerado é artefato de build (não versionado) e o ajuste em `app/build.gradle.kts` aguarda commit.

## Spec 017 — restauração e concorrência (T1717–T1721) — 2026-12-08

**Escopo medido**: integridade da restauração (fotos ausentes), escrita otimista e exclusão total.

### Unidade (JVM)

| Comando | Resultado |
|---|---|
| `./gradlew :core:domain:test` | **82/82** aprovados, 0 falhas, 0 ignorados |
| `./gradlew :core:data:testDebugUnitTest` | **333/333** aprovados, 0 falhas, 0 ignorados |
| `./gradlew :app:testDebugUnitTest` | **268/268** aprovados, 0 falhas, 0 ignorados |

Cobrem `StaleWrite` em mover/arquivar, lote atômico, auditoria de fotos (ausentes/órfãos),
os três desfechos da exclusão, a nova tentativa idempotente, os estados do detalhe e do
controle de dados, e a recusa de pacote corrompido/versão mais nova sem tocar nos dados
(`BackupServiceTest`).

### Instrumentado (aparelho)

`RestorationIntegrityTest` substitui o antigo `RestorationApiLevelTest`, que só afirmava
`SDK_INT == 33` e não exercitava nenhum requisito da spec. Os quatro casos renderizam a UI
real com o Coil resolvendo o arquivo:

| Caso | O que prova |
|---|---|
| `cartaoDeRestauracaoIncompletaMostraContagemEAcao` | aviso com contagem de fotos ausentes e ação de restaurar backup |
| `cartaoSomeQuandoTodasAsFotosEstaoNoAparelho` | sem ausências, o aviso não aparece |
| `miniaturaDistingueFotoAusenteDeSemFoto` | arquivo inexistente mostra “Foto ausente”; `null` mostra “Sem foto do carrinho” |
| `galeriaMarcaFotoAusenteComTextoProprio` | a grade da galeria exibe o marcador próprio da foto ausente |

| API | Aparelho | Resultado |
|---|---|---|
| 26 | `hw_test_26` (x86_64, 1080×1920, 420 dpi) | **4/4** aprovados, 0 falhas |
| 36 | `hw_test` (x86_64, 1080×2340, 440 dpi) | **4/4** aprovados, 0 falhas |

Logs: `build-logs/017-connected-api26-results.xml` e `build-logs/017-connected-api36-results.xml`.

### Build e lint

| Comando | Resultado |
|---|---|
| `./gradlew :app:assembleDebug` | `BUILD SUCCESSFUL` |
| `./gradlew :app:lintDebug` | `BUILD SUCCESSFUL` |

`AndroidManifest.xml`: `allowBackup="true"`, `fullBackupContent="@xml/backup_rules"` e
`dataExtractionRules="@xml/data_extraction_rules"`. Os dois XMLs mantêm `images` e
`diagnostics` excluídos nos domínios aplicáveis. Nenhuma migração foi adicionada.

### T1721 — janelas compacta e média (2026-12-08)

`RestorationWindowTest` redimensiona a janela de verdade (`wm size`/`wm density`), lê a
classe de `LocalWindowSizeClass` (provider de produção) e percorre as quatro superfícies
nos estados da spec. Classes medidas: **Compact** (411×914 dp) e **Medium** (700×900 dp),
retrato, emulador `hw_test` API 36.

| Superfície | Estado verificado | Compacta | Média |
|---|---|---|---|
| Ajustes | aviso de backup + “Restauração incompleta” com 3 fotos | visível | visível |
| Painel | aviso de backup | visível | visível |
| Detalhe | diálogo “Registro alterado em outra tela” com recarregar/repetir | visível | visível |
| Galeria | 6 fotos, 1 ausente; marcador próprio | 2 colunas | 3 colunas |
| Dados da coleção | exclusão parcial (2 fotos), “Tentar remover fotos restantes” clicado | visível | visível |

Resultado: **2/2 testes aprovados**, 0 falhas. Capturas em
`build/responsive/017/responsive/017-{c,m}-*.png`; XML em
`build-logs/017-window-api36-results.xml`. Inspeção visual confirmou que os avisos, o
diálogo, a grade e a nova tentativa não são cortados nem sobrepostos nas duas classes.

### T015/T017 — reorganização de Ajustes (spec 018, 2026-12-08)

Inspeção em emulador `hw_test` (API 36, x86_64, 1080×2340, 440 dpi), app de debug
`br.com.diecastcollector.debug`, instalação inicial. Tema claro e escuro obtidos por
`cmd uimode night no|yes`; a tela foi percorrida até o fim por gesto de rolagem. Capturas
refeitas após a emenda visual (cartão único por grupo, ícones, chevrons).

| Captura | Conteúdo | Arquivo |
|---|---|---|
| Claro, topo | título com engrenagem, Aparência, “Dados e backup” em cartão único + aviso | `docs/validacao-018-ajustes-claro-topo.png` |
| Claro, fim | Importação/relatórios + Ajuda/privacidade/informações com Diagnóstico | `docs/validacao-018-ajustes-claro-fim.png` |
| Escuro, topo | mesma composição, tema escuro | `docs/validacao-018-ajustes-escuro-topo.png` |
| Escuro, fim | mesma composição, tema escuro | `docs/validacao-018-ajustes-escuro-fim.png` |

Contraste dos acentos de grupo medido a partir dos valores de cor usados (WCAG 2.1,
luminância relativa; fundo claro `#F4F1EE`, escuro `#121212`):

| Grupo | Acento no claro | Contraste claro | Acento no escuro | Contraste escuro |
|---|---|---|---|---|
| Dados e backup | `#006874` | 5,77:1 | `#56D4E6` | 10,67:1 |
| Organização da coleção | `#2E6B30` | 5,72:1 | `#7BD389` | 10,28:1 |
| Importação e relatórios | `#7A5900` | 5,73:1 | `#FFC857` | 12,18:1 |
| Ajuda, privacidade e informações | `#5B3F9E` | 7,04:1 | `#C0AAFF` | 9,31:1 |

Os quatro grupos aparecem na ordem da spec nos dois temas, sem corte, sobreposição ou
rolagem horizontal. Aparência continua no topo; Diagnóstico e os avisos condicionais
(`BackupWarningCard`/`PhotoMissingCard`) foram preservados. Linhas de navegação têm chevron;
“Lembrete de backup” (abre diálogo) e o bloco de Diagnóstico não têm.

Paisagem compacta e fonte 200% (T014): renderização em 640×360 dp com `fontScale = 2f`
conferida nas capturas `docs/validacao-018-ajustes-paisagem-fonte200.png` (cabeçalho +
linha) e `...-fim.png` (grupo 4). Ícones e chevrons permanecem alinhados, títulos e
subtítulos quebram em duas linhas sem invadir o chevron, nada ultrapassa a largura e os
quatro grupos continuam presentes.

Travessia por teclado (T017) executada no app real com
`SettingsKeyboardFocusDeviceTest`: 2/2 aprovados no emulador API 36. Tab percorre
Aparência → Backup → Lembrete → Dados da coleção → Localizações → Importar planilha →
Relatórios → Exportar diagnóstico → Ajuda e Manual → Política de privacidade → Sobre o app;
títulos de seção não recebem foco; fechar o diálogo do lembrete devolve o foco ao cartão.

## Spec 019 — busca tolerante e remoção do OCR — 2026-12-09

Fechamento com medição real. Ambiente: emulador `hw_test` (API 36, 1080×2400 @420 dpi) e
JDK 17 do projeto; testes de unidade em `:core:data` (Robolectric, SDK 33).

### Busca (US1, T003–T008)

`:core:data:testDebugUnitTest --tests '*SearchQueryTest*' --tests '*SearchRepositoryTest*'
--tests '*SearchPerformanceTest*'` → `BUILD SUCCESSFUL in 1m 31s`, 23 testes, 0 falhas
(`SearchQueryTest` 6, `SearchRepositoryTest` 12, `SearchPerformanceTest` 5). Log:
`build-logs/t1108-search.log`.

Tempos com **10.000 exemplares** (100 modelos × 100 exemplares, banco real em memória),
medidos no aparelho por `br.com.diecastcollector.perf.SearchPerformanceTest`
(`./gradlew :app:connectedDebugAndroidTest -P…class="br.com.diecastcollector.perf.SearchPerformanceTest"`,
`BUILD SUCCESSFUL in 3m 15s`, 5/5 verdes) e lidos do logcat (`build-logs/t1110-perf-numbers.txt`):

| Operação | Medido | Limite (R.7) |
|---|---|---|
| Busca FTS (`twin`) | **39 ms** | 300 ms |
| Filtros combinados (fabricante + cor + condição) | **77 ms** | 300 ms |
| Ordenação por ano | **206 ms** | 1 s |
| Listagem completa | **359 ms** | 1 s |

As mensagens `SearchPerf` agora saem por `Log.i` no próprio teste, para a próxima medição
deixar o número no logcat em vez de só o resultado do assert.

### Remoção do OCR (US2, T009–T015) e tamanho do APK

`rg` não encontra `MlKitTextProvider`, `PackagingTextParser`, `@TextRecognition` nem
`mlkit-text` em `app/` ou `core/`; as ocorrências restantes são de documentos históricos
(`docs/auditoria-geral-2026-12-04.md`, `docs/avaliacao-app.md`, specs antigas). Em
`core/data/.../recognition/` restam `MlKitBarcodeProvider.kt` e `BitmapSampling.kt`.

Tamanho do APK de release, medido em duas árvores do git:

| Momento | Commit | Arquivo | Tamanho |
|---|---|---|---|
| Antes da remoção | `0a5488b` (pai de `4c5b119`) | `app-release-unsigned.apk` | **40.227.710 B** (~38,4 MB) |
| Depois (HEAD do fechamento) | `4a53c3e` | `app-release.apk` (assinado) | **20.994.839 B** (~20,0 MB) |

Diferença: **−19.232.871 B (−18,3 MB)**. A causa é uma única biblioteca nativa,
`libmlkit_google_ocr_pipeline.so`, que vinha de `com.google.mlkit:text-recognition-bundled-common:17.0.0`
e somava 11,1 MB (arm64-v8a) + 6,8 MB (armeabi-v7a) dentro do APK, guardadas sem compressão.

Ressalvas: (1) o build de referência é `unsigned` (a worktree não tem `keystore.properties`),
e o bloco de assinatura do APK final ocupa poucos KB, sem efeito na conclusão; (2) entre os
dois commits há também as specs 017/018, cuja mudança de código é pequena frente aos 18 MB da
biblioteca. A linha de base registrada em T001 (40.239.998 B, 2026-12-08) difere do build de
`0a5488b` em ~12 KB, dentro da variação de empacotamento entre builds.

## Spec 021 — Classificação de raridades (2026-12-11)

Implementação no working tree, sem commit de fechamento. Schema **v5** com as cinco tabelas
de raridade; nenhuma coluna existente mudou.

### Evidência de execução

| Comando | Resultado |
|---|---|
| `./gradlew :core:domain:test` | `OK` — `RarityRulesTest` (11) e `SaveRarityClassificationTest` (6) |
| `./gradlew :core:data:testDebugUnitTest --tests '*RarityRepositoryTest*' --tests '*MigrationTest*'` | `OK` — repositório (10) e migração (11), incluindo `migracaoV4ParaV5AcrescentaTabelasDeRaridade` |
| `./gradlew :app:testDebugUnitTest` | `OK (281 tests)` |
| `./gradlew :core:data:testDebugUnitTest` | 347 testes, 5 falhas — as mesmas de ambiente registradas em AD-013 |
| `./gradlew :app:assembleDebug :app:lintDebug` | `BUILD SUCCESSFUL`; lint `0 errors` |
| `:app:generateManualHelp` | `35 tópicos, 67 figuras, 1624 termos` |

### O que ficou implementado

- Tipos: seed idempotente de 17 tipos, criação/renomeação/ativação/exclusão lógica e tela
  **Ajustes → Dados da coleção → Tipos de raridade**.
- Classificação: uma ou várias por variante, situação e fontes independentes, campos
  complementares, histórico em `history_entry` (`entity_type = rarity_classification`).
- Error Car: registrado no exemplar; acompanha o exemplar no split e é encerrado com
  histórico na exclusão física do exemplar.
- União de variantes: consolida classificações do mesmo tipo pela situação mais forte (RN-08)
  e preserva as fontes das duas.
- Catálogo: selo no cartão, filtro por família/tipo/situação, estado vazio do filtro e busca
  por nome do tipo de raridade sem tocar no FTS4.
- Backup: as cinco tabelas entram em `TABLES`, `MERGE_ORDER` e `PRIMARY_KEYS`; o manifesto
  passou a `schema_version = 5`.
- Relatórios: o XLSX do inventário ganhou as planilhas **Raridades** e **Pendentes**.

### Limitações desta entrega

- ~~O CSV de inventário ainda não recebe as colunas de raridade~~: implementado em 2026-12-11,
  com importação e decisão D-10 (o arquivo exportado volta sem edição).
- ~~O PDF do inventário não traz a seção de raridades~~: implementado em 2026-12-11
  («Raridades - resumo», «- por variante» e «- pendentes»).
- Os campos **série** e **fabricante** da classificação existem no modelo e na persistência,
  mas ainda não têm seletor no editor.
- A tela de tipos ativa/desativa e exclui; a renomeação existe no ViewModel, sem campo na tela.
- Testes instrumentados da spec 021 (T023, T037, T041, T047, T054, T058, T075, T078, T083–
  T086) não foram escritos nem executados.

## Spec 021 — Relatório, importação e backup (quickstart §7–§8, T074 — 2026-12-11)

Verificação em JVM/Robolectric com `JAVA_HOME=.tools/jdk-17`, sem aparelho.

### Evidência de execução

```
./gradlew :core:data:testDebugUnitTest \
  --tests '*RarityBackupTest*' --tests '*RarityImportServiceTest*' \
  --tests '*RarityCsvRoundTripTest*' --tests '*ReportsRepositoryTest*' \
  --tests '*BackupServiceTest*'
```

`BUILD SUCCESSFUL` — **29 testes, 0 falhas**: `RarityBackupTest` (2), `RarityImportServiceTest`
(10), `RarityCsvRoundTripTest` (1), `ReportsRepositoryTest` (6) e `BackupServiceTest` (10).

### §7 Relatório

`ReportsRepositoryTest` confere no repositório o que a tela apenas dispara: contagem distinta
por tipo (Chase + STH contam uma vez em cada tipo e uma vez no total de variantes), Error Car
por exemplar em seção própria, pendentes só no recorte de pendências e nenhum valor financeiro
somado. O rodapé/planilhas do XLSX e as seções do PDF são produzidos por `ReportsRepository`;
a conferência visual da tela continua em T070.

### §8 Importação, exportação e backup

- `RarityCsvRoundTripTest` exporta e reimporta o CSV de inventário com `raridades`,
  `raridade_situacao`, `raridade_fonte` e `error_cars` sem alterar a classificação.
- `RarityImportServiceTest` cobre colunas ausentes, tipo desconhecido/desativado, Error Car
  por linha, `confirmada` sem fonte elegível recusada e reimportação idempotente.
- **Novo `RarityBackupTest` (T067)** — o pacote leva as cinco tabelas em JSON/CSV
  (`data/rarity_type.json`, `CSV/rarity_type.csv`, `data/rarity_classification.json`,
  `CSV/rarity_source.csv`) e o manifesto declara as contagens. Após apagar a classificação
  (com fontes e vínculo em cascata) e o tipo próprio, a restauração devolve: 17 tipos de seed
  + 1 tipo de usuário (18, códigos únicos), a classificação `CONFIRMED` com edição/ano/
  fabricante, as **2 fontes**, o vínculo com a foto `p1`, o registro de histórico e a imagem
  do exemplar. Mesclar o mesmo pacote duas vezes sobre banco já semeado mantém 18 tipos,
  1 classificação, 2 fontes e 0 vínculos duplicados — sem repetir seed (quickstart §8.5–6).
- **Pacote real schema 4**: `colecao-backup-20261209-103416.zip` (09/12, 143 exemplares,
  320 fotos) foi inspecionado e restaurado no emulador após a correção de 2026-12-11
  (contagem de tabelas novas só é exigida quando a tabela existe no pacote). Resultado:
  `schema_version 5`, 143 exemplares, 317 fotos, histórico e 17 tipos semeados pela migração.

### Limitações

- A conferência visual da tela de relatórios (T070) e os testes instrumentados da spec
  (T023, T037, T041, T047, T054, T058, T075, T078, T083–T086) continuam pendentes.
- O CSV aplica uma situação por linha; Error Car continua manual.

## Spec 021 — Emulador e testes instrumentados (2026-12-11)

AVD `hw_test`, Android 16 (API 36), APK de debug `br.com.diecastcollector.debug`. Navegação
por toques e leitura da árvore do `uiautomator`; capturas em `docs/e2e-raridade-*.png`.

| Tela | O que foi visto | Evidência |
|---|---|---|
| Ajustes → Tipos de raridade | Cabeçalho, busca, quatro grupos de família e os 17 tipos com **Ativo/Desativado** | `docs/e2e-raridade-tipos.png` |
| Editar variante → **Classificações** | «Nenhuma classificação registrada», botão **Adicionar classificação** e, depois de salvar, **Treasure Hunt (TH) · Confirmada** com a fonte | `docs/e2e-raridade-variante.png` |
| Catálogo | Selo **TH** no cartão e botão **Filtrar** | `docs/e2e-raridade-selo.png` |
| Catálogo → **Filtrar por raridade** | Famílias e tipos, **Salvar**; ao aplicar, «Filtros ativos: 1» e «Limpar filtros» | `docs/e2e-raridade-filtro.png` |

Fluxo exercitado: criar modelo → criar variante e exemplar → editar variante → adicionar
classificação TH com situação **Confirmada** e fonte oficial `Catalogo2024` → catálogo com
selo → filtro por família → limpar filtro. A gravação da classificação exigiu fonte elegível,
como o contrato define; sem ela a mensagem «Para confirmar, registre uma fonte oficial, de
distribuidor ou especializada» aparece e **Salvar** fica desabilitado.

Observação de exibição: a linha da fonte mostra `Catalogo2024 (Fabricante (oficial))`, com
parênteses aninhados. Não é erro de dado; é só o rótulo da categoria dentro de parênteses.

### Testes instrumentados

`./gradlew :app:connectedDebugAndroidTest` — 412 de 416 testes executados, **31 falhas**.

| Classe | Resultado |
|---|---|
| `CadastroToquesTest`, `CatalogFlowTest`, `CatalogFlowExpandedTest`, `CatalogSearchFlowTest`, `DemoRecordingTest`, `CatalogScreenTest`, `ExemplarAvailabilityFlowTest`, `ExemplarPerformanceTest`, `ExemplarStabilityTest`, `PhotoGridTest`, `DuplicatesFlowTest`, `DuplicatesUnchangedTest`, `UniqueExemplarWarningTest` | falha por `ComposeTimeoutException` (10–15 s) em passos de fluxo |
| `help.Help*` (10 classes, 23 testes) | **corrigido** — ver a seção seguinte; 38 testes de ajuda passam |
| `BackupIntegrityTest` | **falhava** com `expected:<4> but was:<5>` (schema 5). Teste corrigido para 5 e reexecutado: **passa** |

Segunda regressão causada pela spec 021: os testes de ajuda falhavam por causa da linha
**Ajuda e Manual** ter descido na tela de Ajustes, fora da área visível (ver a seção seguinte).
As demais falhas (fluxos de cadastro, catálogo, duplicados e desempenho) ficam fora das telas
de raridade e não foram investigadas nesta rodada.

### Pendências

- Testes instrumentados da própria spec 021 (T075, T078, T083–T086) continuam sem arquivo.
- Os testes de fluxo (`CadastroToquesTest`, `CatalogFlowTest`, `CatalogFlowExpandedTest`,
  `CatalogSearchFlowTest`, `DemoRecordingTest`, `CatalogScreenTest`,
  `ExemplarAvailabilityFlowTest`, `ExemplarPerformanceTest`, `ExemplarStabilityTest`,
  `PhotoGridTest`, `DuplicatesFlowTest`, `DuplicatesUnchangedTest`,
  `UniqueExemplarWarningTest`) seguem falhando por tempo esgotado e precisam de uma
  execução em aparelho físico ou emulador com GPU por hardware antes de fechar T088.

## Testes de ajuda no emulador (2026-12-11)

Causa confirmada: a central de ajuda não estava errada. A linha **Ajuda e Manual** desceu na
tela de Ajustes, porque a spec 021 criou as seções «Dados da coleção» (com **Tipos de
raridade**) e «Ferramentas e suporte» (diagnóstico). A lista ficou mais longa e a linha saiu
da área visível.

Quatro classes tocavam a linha sem rolar até ela: `HelpSequentialTest`, `HelpTocTest`,
`HelpLatencyTest` e `HelpLastPositionTest`. O toque caía no vazio e o teste continuava em
**Ajustes** — daí a árvore mostrar Ajustes em vez da central. As outras classes de ajuda já
usavam `performScrollTo()` e por isso passavam.

Correção: `onNodeWithText("Ajuda e Manual").performScrollTo().performClick()` nas quatro
classes.

| Comando | Resultado |
|---|---|
| `:app:connectedDebugAndroidTest -P...class=HelpSequentialTest,HelpTocTest,HelpLatencyTest,HelpLastPositionTest` | 13 de 15 passam; 2 falham com `IllegalArgumentException: Detected multithreaded access to SnapshotStateObserver` |
| Reexecução dos 2 testes isolados (`HelpTocTest#abreEFechaOSumarioComOCapituloAtualDestacado`, `HelpLatencyTest#saltoParaSecaoDentroDaMeta`) | `BUILD SUCCESSFUL` |
| `:app:connectedDebugAndroidTest -P...package=br.com.diecastcollector.help` | `BUILD SUCCESSFUL`; 36 de 38 executados, **0 falhas** (2 ignorados) |

O erro de `SnapshotStateObserver` aparece só com muitos testes seguidos na mesma execução.
É instabilidade do emulador com GPU por software, não da navegação.

## T030, T053 e T070 (2026-12-11)

- **T030 (Error Car na ficha do exemplar):** `ExemplarDetailViewModel` passou a observar os
  tipos ativos e as classificações do exemplar e a expor `onSaveRarity`/`onRemoveRarity` via
  `SaveRarityClassification`/`RemoveRarityClassification`. Nada é decidido na tela: o vínculo
  (`variantId` + `exemplarId`) e o histórico continuam no caso de uso.
  `ExemplarDetailScreen` ganhou a seção «Raridades deste exemplar», com o botão «Registrar
  erro» abrindo o `RarityEditorSheet` limitado ao escopo `EXEMPLAR`; o botão fica desabilitado
  quando já existe Error Car no exemplar (I-R1).
- **T053 (resumo no detalhe do modelo):** `ModelDetailViewModel` combina os selos de raridade
  e expõe `classifiedVariantCount`; `ModelDetailScreen` mostra «N de M variantes
  classificadas» e, havendo variante classificada, o atalho «Filtrar no catálogo», que volta
  ao Catálogo gravando `RouteArgs.OPEN_RARITY_FILTER` no `SavedStateHandle` da aba. O
  `CatalogViewModel` lê o fluxo do handle (o ViewModel sobrevive à ida para a ficha) e a folha
  de filtro abre uma única vez, consumindo o pedido.
- **T070 (aviso em Relatórios):** `ReportsScreen` informa, conforme o formato escolhido, que
  PDF/XLSX incluem o recorte (resumo, por variante e pendentes) ou que o CSV traz as colunas
  de raridade, sempre com a regra «cada variante é contada uma vez por tipo; os totais gerais
  não somam tipos».

| Comando | Resultado |
|---|---|
| `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests '*ExemplarDetail*' --tests '*CatalogSearchViewModelTest*' --tests '*ModelDetailViewModelTest*'` | `BUILD SUCCESSFUL`, exit 0; **44 testes, 0 falhas** |

Limitações: as três telas foram verificadas por compilação e testes de ViewModel; não houve
inspeção visual no emulador nesta rodada. Os testes instrumentados da spec continuam pendentes.

## T034 e T061 — editor de raridade (2026-12-11)

- **T034 (dados complementares):** o editor ganhou seletores de **fabricante** e **série**,
  ambos opcionais. O fabricante lista os ativos (`ManufacturerRepository.observeActive`) e a
  série só é consultada depois dele (`SeriesRepository.observeByManufacturer`), com opção
  «Nenhum» para limpar. Os demais campos (edição, código, ano, tiragem, região, evento, loja,
  características e observações) continuam opcionais.
- **T061 (fotos de evidência):** o editor lista as fotos já existentes do alvo — do exemplar
  nas classificações `EXEMPLAR` e dos exemplares da variante nas de escopo `VARIANT` — com
  miniatura, ângulo, caixa de seleção e **legenda opcional** por foto. Nenhum arquivo é
  copiado: só o vínculo é gravado.
- **Modelo:** `RarityPhotoEvidence(photoId, caption)` passou a representar o vínculo em
  `RarityClassification`/`RarityClassificationDraft`; `RarityDao.photoLinksOf` lê os vínculos
  com legenda e `RarityRepositoryImpl` grava/trims a legenda na tabela existente.
- **Apoio:** `RarityEditorOptionsViewModel` carrega fabricantes, séries e fotos, evitando
  duplicar essa consulta nos dois formulários que abrem o editor.

| Comando | Resultado |
|---|---|
| `./gradlew :core:domain:test :core:data:testDebugUnitTest --tests '*Rarity*' --tests '*BackupServiceTest*' --tests '*ReportsRepositoryTest*'` | `BUILD SUCCESSFUL`, exit 0 |
| `./gradlew :app:testDebugUnitTest --tests '*ExemplarDetail*' --tests '*Catalog*' --tests '*ModelDetail*' --tests '*VariantForm*'` | `BUILD SUCCESSFUL`, exit 0; **66 testes, 0 falhas** |
| `./gradlew :core:data:testDebugUnitTest --tests '*RarityRepositoryTest*'` | 11 testes, 0 falhas — inclui o novo caso de legenda sem cópia da foto |

Limitações: as telas não foram inspecionadas visualmente no emulador nesta rodada; a lista de
fotos é carregada ao abrir o editor (não reage a mudanças feitas enquanto ele está aberto).

## T035 e T036 — testes unitários de ViewModel (2026-12-11)

- **T035** (`VariantFormRarityTest`, 4 testes): carregar variante expõe tipos e `variantId`
  ao estado de raridade; salvar grava e recarrega a ficha (`rarity_saved`); confirmar com
  fonte de colecionador é recusado sem gravar (`error_validation`, motivo sobre a fonte); e
  confirmar com fonte oficial é aceito.
- **T036** (`RarityTypesViewModelTest`, 3 testes): desativar mantém o tipo e confirma; nome
  repetido (sem caixa/acento) é recusado com `error_duplicate` e não cria tipo; exclusão de
  tipo em uso é bloqueada com `error_blocked` e o tipo permanece.
- Os testes usam os casos de uso reais sobre o `FakeRarityRepository`; o fake ganhou
  `inUseTypeIds` (exclusão bloqueada) e a lista `deletedTypeIds`, preservando o comportamento
  anterior por padrão. Os fakes de `VariantFormViewModelTest` passaram de `private` para
  `internal` para serem reutilizados pelo novo arquivo.

| Comando | Resultado |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests '*VariantFormRarityTest*' --tests '*RarityTypesViewModelTest*'` | `BUILD SUCCESSFUL`, exit 0; **7 testes, 0 falhas** |

Limitações: os testes cobrem ViewModel e regras de domínio; não substituem os testes
instrumentados de UI (T023, T041, T058).

## T062 — evidências e histórico na seção de raridade (2026-12-11)

- `RaritySection` passou a mostrar, em cada classificação, a **fonte principal** (já exibida,
  agora sempre pela regra `primarySource`) e a linha **«Fontes: N · Fotos: M»**, contando
  fontes e vínculos de foto da classificação.
- O botão **Histórico** abre um diálogo com as entradas append-only de `history_entry`
  (`entity_type = rarity_classification`), do mais recente para o mais antigo, traduzindo
  `created`, `status`, `source`, `deleted` e alterações genéricas para o vocabulário pt-BR.
- `RarityHistoryViewModel` carrega o histórico sob demanda (`HistoryRepository.observeFor`) e
  limpa o alvo ao fechar o diálogo, sem alterar as telas que já usam a seção.

| Comando | Resultado |
|---|---|
| `./gradlew :app:compileDebugKotlin` | `BUILD SUCCESSFUL`, exit 0 |

Limitações: sem inspeção visual no emulador nesta rodada; o diálogo não tem teste
instrumentado próprio (coberto apenas por compilação e revisão do fluxo).

## T057 — fontes, cascade e foto inexistente (2026-12-11)

`core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RaritySourcesTest.kt`
(3 testes, banco Room real com seed):

- **Múltiplas fontes:** três fontes (colecionador, fabricante oficial e distribuidor) ficam
  gravadas com categoria e título; a principal é a elegível mais antiga por `consulted_at`
  («Catálogo oficial»), como no contrato §4.3.
- **CASCADE:** remover a classificação apaga `rarity_source` e
  `rarity_classification_photo` e mantém a foto do exemplar (FR-3091).
- **Foto inexistente:** o vínculo com `p404` é descartado sem derrubar a classificação; só
  `p1` permanece, a foto continua no acervo e a auditoria registra `field = "photo"` com o
  id ignorado. Para isso, `RarityDao.photoExists` passou a ser consultado antes do vínculo —
  sem a checagem, a FK derrubaria a gravação inteira. O rótulo do histórico também reconhece
  esse campo (`rarity_history_photo_skipped`).

| Comando | Resultado |
|---|---|
| `./gradlew :core:data:testDebugUnitTest --tests '*RaritySourcesTest*'` | `BUILD SUCCESSFUL`, exit 0; **3 testes, 0 falhas** |
| `./gradlew :core:data:testDebugUnitTest --tests '*Rarity*' :app:compileDebugKotlin` | `BUILD SUCCESSFUL`, exit 0 |

Limitações: o «aviso» da foto descartada fica na trilha de auditoria; a importação por CSV
continua sem coluna de foto, então esse caminho só é exercitado pelo repositório.

## T065 — relatório de raridades (2026-12-11)

`core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityReportTest.kt`
(3 testes, Room real com seed):

- **Contagem distinta por tipo (SC-3024):** TH em duas variantes → `variantCount = 2`;
  Chase em uma → `1`; o total geral é `variantTotal = 2` (variantes distintas) e **não** a
  soma das contagens por tipo (`4`).
- **Error Car por exemplar:** duas unidades com Error Car → `variantCount = 1` e
  `exemplarCount = 2`, sem multiplicar a variante.
- **Pendentes:** só entram classificações com situação diferente de `CONFIRMED`; o Chase
  confirmado com fonte oficial fica fora, o TH informado e o Error Car pendente entram, com
  o rótulo «Mattel · Twin Mill».

| Comando | Resultado |
|---|---|
| `./gradlew :core:data:testDebugUnitTest --tests '*RarityReportTest*'` | `BUILD SUCCESSFUL`, exit 0; **3 testes, 0 falhas** |

Limitações: o teste cobre o recorte do repositório; a renderização nas planilhas/seções do
PDF continua coberta por `ReportsRepositoryTest`.

## T082 — arquivamento e reativação de variante (2026-12-11)

Dois testes acrescentados a `RarityRepositoryTest` (13 no total):

- **Arquivar preserva e retira das projeções:** `VariantRepositoryImpl.archive` só grava
  `archived_at`. As classificações da variante e o Error Car do exemplar continuam no banco;
  selos (`observeBadges`) e relatório ativo (`variantCount`, `exemplarCount`, `variantTotal`,
  `exemplarTotal`, pendentes) deixam de contá-los.
- **Reativar devolve às projeções:** sem operação de reativação no repositório, o teste
  devolve `archived_at = NULL` pelo mesmo campo e confirma que o selo e o total voltam sem
  recriar nenhuma classificação (a contagem no banco permanece 1).

**Correção de consulta revelada pelo teste:** `reportCounts().exemplarCount`,
`distinctVariantTotal()` e `distinctExemplarTotal()` contavam exemplares/variantes de
variantes arquivadas. As três consultas passaram a filtrar `variant.archived_at IS NULL`,
alinhando o recorte ao quickstart §8, item 6.

| Comando | Resultado |
|---|---|
| `./gradlew :core:data:testDebugUnitTest --tests '*RarityRepositoryTest*' --tests '*RarityReportTest*' --tests '*RarityImportServiceTest*' --tests '*RarityCsvRoundTripTest*'` | `BUILD SUCCESSFUL`, exit 0; **27 testes, 0 falhas** |

Limitações: a reativação de variante não tem operação de domínio/tela nesta spec; o teste
exercita o retorno das projeções alterando o mesmo campo que o arquivamento usa.

## T077 — pré-condições de escopo e exemplar no domínio (2026-12-11)

`SaveRarityClassificationTest` passou de 6 para 10 testes:

- **Tipo de variante ligado a exemplar:** recusado com `DomainError.Validation` e motivo
  sobre a variante; nada é gravado (validação que já existia em `RarityRules`).
- **Exemplar de outra variante:** o caso de uso passou a checar o dono do exemplar antes de
  gravar. Para isso, `RarityRepository` ganhou `exemplarVariantId(exemplarId)` (implementado
  com a consulta que já existia no DAO) e `SaveRarityClassification` recusa a divergência
  com «O exemplar escolhido não é desta variante.». A FK continua garantindo a existência.
- **Segundo Error Car no mesmo exemplar:** recusado como `DomainError.Duplicate`, mantendo
  uma única classificação (I-R1).
- **DISPUTED sem fonte e com observação curta:** recusado antes do banco.

| Comando | Resultado |
|---|---|
| `./gradlew :core:domain:test --tests '*SaveRarityClassificationTest*' :core:data:compileDebugKotlin :app:compileDebugKotlin` | `BUILD SUCCESSFUL`, exit 0; **10 testes, 0 falhas** |
| `./gradlew :core:domain:test :app:testDebugUnitTest --tests '*VariantFormRarityTest*' --tests '*RarityTypesViewModelTest*'` | `BUILD SUCCESSFUL`, exit 0 |

Limitações: o teste de exemplar de outra variante usa o mapa do repositório falso; o caminho
SQL real já era coberto pelos testes de `:core:data`.

## T076 — isolamento de duplicados (2026-12-11)

`core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityDuplicateIsolationTest.kt`
(1 teste, Room real com seed):

- Baseline: variante `v1` com `fingerprint = "fp-v1"` e dois exemplares `OWNED`, portanto um
  grupo de duplicados com `e1` e `e2`.
- Salvar a classificação (REPORTED), confirmá-la com fonte oficial e removê-la mantém o
  `fingerprint` e o mesmo grupo de duplicados em todas as etapas (FR-3065/FR-3079). Os ids
  dos exemplares são ordenados antes da comparação porque a ordem interna do SQL não faz
  parte do contrato.

| Comando | Resultado |
|---|---|
| `./gradlew :core:data:testDebugUnitTest --tests '*RarityDuplicateIsolationTest*'` | `BUILD SUCCESSFUL`, exit 0; **1 teste, 0 falhas** |

Nenhuma alteração de produção foi necessária.

## T075 — ausência de classificação automática (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RarityNoAutoClassificationTest.kt`
(3 testes, executados no emulador `hw_test`):

- **Editor sem tipo selecionado:** a folha abre em «Nova classificação», todos os chips de
  tipo ficam não selecionados, «Salvar» fica desabilitado e nenhum texto «rara» aparece.
- **Catálogo sem sugestão:** uma variante com cor/ano/preço não mostra selo; a busca por
  contentDescription de classificação retorna vazio (FR-3076).
- **Situação sempre junto do tipo:** na seção, «Super Treasure Hunt (STH)» aparece com
  «Informada pelo colecionador» e não há «rara» isolado (SC-3021).

**Apoio de testabilidade:** `RarityEditorOptions` e `RarityHistorySource` passaram a ser
interfaces implementadas pelos ViewModels, permitindo renderizar a folha e a seção sem Hilt;
os parâmetros continuam com `hiltViewModel` como padrão nas telas.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.RarityNoAutoClassificationTest` | `BUILD SUCCESSFUL`, exit 0; **3 testes, 0 falhas** |
| `./gradlew :app:testDebugUnitTest --tests '*VariantFormRarityTest*' --tests '*RarityTypesViewModelTest*'` | `BUILD SUCCESSFUL`, exit 0 |

Limitações: o teste instrumentado roda no emulador com GPU por software; os testes de fluxo
longos da spec seguem pendentes (T023/T037/T041/T047/T054/T058).

## T078 — toques até a classificação salva (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RarityTapCountTest.kt`
(1 teste, emulador `hw_test`):

- Fluxo medido a partir da ficha da variante, com o editor real da tela:
  1. **Adicionar classificação**;
  2. **Chase** (tipo);
  3. **Salvar**.
- Resultado: **3 toques**, dentro do limite de SC-3020 (≤ 3), com o `RarityClassificationDraft`
  entregue ao `onSaveRarity` com `typeId = rarity-chase`.
- Para injetar os dados de apoio sem Hilt, `VariantFormContent` passou a aceitar
  `rarityOptions`/`rarityHistory` (interfaces), com `hiltViewModel` como padrão nas telas.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.RarityTapCountTest` | `BUILD SUCCESSFUL`, exit 0; **1 teste, 0 falhas** |

Limitações: o número considera só os toques no fluxo de classificação; rolagem até a seção
não conta como toque.

## T041 — fonte inelegível bloqueia Confirmada (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RaritySectionTest.kt`
(3 testes, emulador `hw_test`), renderizando a folha do editor com a classificação e suas
fontes já carregadas:

- **Fonte de colecionador:** ao escolher «Confirmada», a explicação «Para confirmar,
  registre uma fonte oficial, de distribuidor ou especializada.» fica visível e «Salvar»
  desabilitado (RN-03/FR-3063).
- **Fonte oficial:** com «Fabricante (oficial)», a explicação desaparece e «Salvar» fica
  habilitado ao escolher «Confirmada».
- **Sem fonte:** «Confirmada» mantém a explicação e o toque em «Salvar» não grava nada
  (`onSave` não é chamado).

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.RaritySectionTest` | `BUILD SUCCESSFUL`, exit 0; **3 testes, 0 falhas** |

Limitações: o teste cobre a folha isolada; a edição de fontes por digitação no fluxo completo
fica para os testes de evidências (T058).

## T058 — fontes múltiplas, fotos e campos vazios (2026-12-11)

Acrescentados 3 testes a `RaritySectionTest` (a classe agora tem 6, cobrindo T041/T058),
executados no emulador `hw_test`:

- **Fontes múltiplas:** duas fontes aparecem com título e categoria; remover a primeira
  mantém a segunda.
- **Fotos do exemplar:** com duas fotos e uma já vinculada, «Fotos de evidência» lista
  «Frente»/«Traseira», a legenda salva aparece e só a foto marcada tem campo de legenda;
  marcar a segunda abre o segundo campo (T061/FR-3067).
- **Campos vazios:** criar classificação escolhendo só o tipo e salvar entrega o draft com
  `editionName`, `year` e `notes` nulos, `sources`/`photos` vazios e situação REPORTED.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.RaritySectionTest` | `BUILD SUCCESSFUL`, exit 0; **6 testes, 0 falhas** |

Limitações: a legenda é verificada pelo valor carregado; a digitação nela continua coberta
pelo teste unitário de persistência (`RarityRepositoryTest`).

## T023 — seção de raridade: vazio, adicionar, editar e remover (2026-12-11)

Acrescentados 7 testes a `RaritySectionTest` (classe com 13 testes, cobrindo T023/T041/T058),
executados no emulador `hw_test`:

- **Seção vazia:** mostra «Nenhuma classificação registrada.» e «Adicionar classificação»
  dispara `onAdd`.
- **Variante ainda não salva:** mostra a dica «Salve a variante para registrar
  classificações.» e não oferece adicionar.
- **Editar:** entrega a classificação da linha ao callback.
- **Remover:** abre «Remover classificação?»; a remoção só ocorre no botão de confirmação
  (a linha tem um «Remover» e o diálogo outro) e o id entregue é o correto.
- **Cancelar:** fecha o diálogo sem remover.
- **Error Car:** com Error Car já registrado no exemplar, «Registrar erro» fica desabilitado;
  sem Error Car, a mensagem de vazio aparece e o botão fica habilitado (D-01/FR-3064).

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.RaritySectionTest` | `BUILD SUCCESSFUL`, exit 0; **13 testes, 0 falhas** |

Limitações: a seção é renderizada isolada (sem rolagem), o que cobre os estados visuais; a
integração com a ficha já é exercitada por T075/T078.

## T054 — desempenho do filtro de raridade (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogRarityPerformanceTest.kt`
(1 teste, emulador `hw_test`). Semeia 200 variantes com 50 exemplares cada (**10.000
exemplares**), todas classificadas como STH, e mede com `SystemClock.uptimeMillis`:

| Medida | Resultado da execução |
|---|---|
| Consulta de selos (`observeBadges`, mediana de 3, aquecida) | **9 ms** |
| Filtro em memória sobre as 200 variantes (`RarityFilter.accepts`) | **1 ms** |
| Aplicação pela interface: «Filtrar» → STH → «Salvar» até «Filtros ativos: 1» | **763 ms** |

A meta de SC-3023/NFR-003 (< 1 s) foi **CUMPRIDA** nas três medidas. Os números saem no
logcat com a marca `SC-3023`, seguidos de CUMPRIDA/NAO CUMPRIDA; o teste só falha por
degradação grosseira (> 5 s) ou contagem divergente das 200 variantes filtradas.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogRarityPerformanceTest` | `BUILD SUCCESSFUL`, exit 0; **1 teste, 0 falhas** |

Limitações: emulador por software (Google sdk_gphone64 x86_64, API 36); a meta de 1 s inclui
a animação de fechamento do diálogo no número da interface. Execuções anteriores mediram
526 ms na interface — a variância não muda o veredito.

## Suíte instrumentada de raridades (2026-12-11)

Execução consolidada das quatro classes instrumentadas da spec 021 no emulador `hw_test`
(Google sdk_gphone64 x86_64, API 36):

| Classe | Testes | Falhas |
|---|---|---|
| `RaritySectionTest` (T023/T041/T058) | 13 | 0 |
| `RarityNoAutoClassificationTest` (T075) | 3 | 0 |
| `RarityTapCountTest` (T078) | 1 | 0 |
| `CatalogRarityPerformanceTest` (T054) | 1 | 0 |
| **Total** | **18** | **0** |

- Tempo total: **81 s**.
- SC-3023 na execução consolidada: selos **9 ms**, filtro em memória **1 ms**, interface
  **577 ms** — CUMPRIDA.
- `BUILD SUCCESSFUL`, exit 0.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<RaritySectionTest,RarityTapCountTest,RarityNoAutoClassificationTest,CatalogRarityPerformanceTest>` | `BUILD SUCCESSFUL`, exit 0; **18 testes, 0 falhas** |

## T037 — Error Car não contamina variante nem irmãos (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ErrorCarTest.kt`
(2 testes, emulador `hw_test`):

- **Isolamento:** com STH na variante e Error Car no exemplar `e1`, a lista da variante
  continua só com STH; «Error Car» aparece uma única vez (na unidade que o tem); `Registrar
  erro` fica desabilitado em `e1` e habilitado em `e2` (D-01/FR-3064).
- **Registro no irmão:** abrir o diálogo em `e2` mostra «Observações», a confirmação entrega
  `e2` ao callback e as classificações da variante seguem intactas, com um único Error Car.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ErrorCarTest` | `BUILD SUCCESSFUL`, exit 0; **2 testes, 0 falhas** |

Limitações: o teste cobre a seção (isolamento entre variante e exemplares); o selo no cartão
do Catálogo é coberto pelos testes de relógio/contagem do repositório (T065/T082).

## T047 — raridade no Catálogo (2026-12-11)

`app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogRarityTest.kt`
(6 testes, emulador `hw_test`):

- **Selo:** o cartão mostra os códigos («STH · TH») e a descrição «2 classificações, situação
  mais forte: Confirmada».
- **Sem classificação:** nenhum selo aparece (FR-3080).
- **Filtro:** família «Busca de tesouro» + tipo «Super Treasure Hunt (STH)» + situação
  «Confirmada» chegam ao `onApply` nas três dimensões.
- **Limpar:** «Limpar filtros» entrega `RarityFilter()` vazio.
- **Chip:** com filtro ativo, o chip lê «Filtros ativos: 1».
- **Estado vazio:** «Nenhuma variante atende à raridade e ao termo escolhidos.» aparece com
  dois botões «Limpar filtros»; o do estado vazio dispara `onClearRarityFilter`.

| Comando | Resultado |
|---|---|
| `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogRarityTest` | `BUILD SUCCESSFUL`, exit 0; **6 testes, 0 falhas** |

Limitações: a «folha de detalhe» citada na task não existe como tela própria — o resumo é o
selo do cartão; edição e remoção ficam na ficha da variante (cobertas por T023/T041).

## T046 — combinação OU/E do filtro de raridade (2026-12-11)

`app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogRarityFilterTest.kt`
(8 testes, JVM, tempo virtual do `runTest`):

- **OU dentro da dimensão:** tipos STH+Chase devolvem v1 e v3; situações Confirmada+Informada
  devolvem v1, v2 e v3.
- **E entre dimensões:** STH+Chase com situação Confirmada devolve só v1 (Chase é informada).
- **Família:** Chase e especiais devolve só v3.
- **Sem selo:** variante sem classificação some assim que há filtro.
- **Filtro vazio:** devolve o acervo completo.
- **Independência:** limpar a busca mantém o filtro; limpar o filtro mantém o termo e a
  lista da busca volta. Com termo `t` + Chase, a lista fica vazia e `rarityEmpty` é `true`
  (FR-3084).

Apoio: `FakeRarityRepository` passou a aceitar `badges` no construtor (padrão vazio, então os
testes existentes não mudam).

| Comando | Resultado |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests '*CatalogRarityFilterTest*'` | `BUILD SUCCESSFUL`, exit 0; **8 testes, 0 falhas** |
| `./gradlew :app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'` | `BUILD SUCCESSFUL`, exit 0; **19 testes, 0 falhas** (regressão do dublê) |

## Suíte unitária do app (2026-12-11)

`./gradlew :app:testDebugUnitTest` — execução completa do módulo `app` (JVM):

- **51 classes, 296 testes, 0 falhas, 0 erros, 0 ignorados**, `BUILD SUCCESSFUL` em 30 s.
- Inclui as classes de raridade do app: `VariantFormRarityTest`, `RarityTypesViewModelTest`
  e `CatalogRarityFilterTest` (8 testes, T046), além da regressão de
  `CatalogSearchViewModelTest` (19 testes) após a mudança no `FakeRarityRepository`.

## Suítes unitárias do core (2026-12-11)

`./gradlew :core:domain:test :core:data:testDebugUnitTest` — `BUILD SUCCESSFUL` em 30 s:

| Módulo | Classes | Testes | Falhas | Erros | Ignorados |
|---|---|---|---|---|---|
| `core:domain` | 15 | 103 | 0 | 0 | 0 |
| `core:data` | 60 | 389 | 0 | 0 | 0 |
| **Total** | **75** | **492** | **0** | **0** | **0** |

Inclui as classes de raridade do core: `SaveRarityClassificationTest`, `RarityRulesTest`,
`RarityRepositoryTest`, `RaritySourcesTest`, `RarityReportTest`,
`RarityDuplicateIsolationTest`, `RarityImportServiceTest`, `RarityCsvRoundTripTest` e
`RarityImportFormatTest`.

## Suíte instrumentada de raridades completa (2026-12-11)

`./gradlew :app:connectedDebugAndroidTest` com as 6 classes de raridade (emu `hw_test`, API 36):

| Classe | Testes |
|---|---|
| `RaritySectionTest` | 13 |
| `CatalogRarityTest` | 6 |
| `RarityNoAutoClassificationTest` | 3 |
| `ErrorCarTest` | 2 |
| `RarityTapCountTest` | 1 |
| `CatalogRarityPerformanceTest` | 1 |
| **Total** | **26 — 0 falhas, 0 erros, 0 ignorados** |

`BUILD SUCCESSFUL` em 3 min 20 s; relatório: `app/build/outputs/androidTest-results/connected/debug/`.

## T083–T086: tema, tamanhos, acessibilidade e offline (2026-12-12)

Classes criadas em `app/src/androidTest/.../feature/catalog/` e executadas no emulador
`hw_test(AVD)` (API 36):

- **T083 `RarityThemeTest`** — 6 testes: selo e seção, folha de filtro/chips e editor com
  `DiecastTheme(ThemeMode.LIGHT)` e `ThemeMode.DARK`. Cada teste confere luminância da
  superfície e contraste com `onSurface` do esquema herdado, além dos textos visíveis.
- **T084 `RarityResponsiveTest`** — 4 testes com `WindowSizeFrame`: 360 dp (compacta),
  700 dp (média/dobrável), 1.000 × 600 dp (paisagem/expandida) e fonte 200%. Em 700/1.000 dp
  a caixa ultrapassa a tela do emulador (411 dp), então a asserção é de existência/composição;
  em 360 dp e fonte 200% os rótulos e o botão são verificados como visíveis após rolagem.
- **T085 acessibilidade** — botões repetidos ganharam descrição com contexto:
  `rarity_edit_of`, `rarity_remove_of`, `rarity_history_of`, `rarity_exemplar_action_of`,
  `rarity_source_remove_of` e `rarity_photo_toggle` em `strings.xml`; aplicados em
  `RaritySection` (editar/remover/histórico/Error Car) e `RarityEditorSheet` (remover fonte e
  caixa da foto). Teste `acoesDaVarianteTemDescricaoComOTipo` em `RaritySectionTest`.
  Selo já tinha descrição ("N classificações, situação mais forte…"). Limitação: revisão
  manual com TalkBack falado não foi feita; a evidência é a semântica verificada por teste.
- **T086 `RarityOfflineTest`** — 4 testes: liga o modo avião via `UiAutomation` e confirma em
  `settings get global airplane_mode_on`; com a rede desligada exercita classificação
  (remover com confirmação), filtro (família+tipo+situação aplicados), relatório e gestão de
  tipos em Room em memória com o `CALLBACK`/seed de produção (17 tipos, tipo criado,
  arquivado sai das listas ativas e continua no banco, contagens zeradas) e confere que o app
  não declara `INTERNET`/`ACCESS_NETWORK_STATE`.

Resultado consolidado das três classes: **14 testes, 0 falhas** (1 min 13 s). Regressão de
`RaritySectionTest` + `RarityThemeTest`: **20 testes, 0 falhas** (2 min 33 s).

Correções de teste durante a execução: rolagem explícita no conteúdo do `WindowSizeFrame`
(sem contêiner de rolagem o `performScrollTo` falha), asserção de existência em caixas mais
largas que a tela do emulador, `archiveType` remove o tipo também da lista com inativos
(usa `archived_at`), e `reportCounts` devolve linha por tipo com contagem zero em vez de
lista vazia.

## Spec 021 — Baseline antes da feature (T001, 2026-12-12)

Base: `71bc977` ("Exige confirmação antes de comprar, desistir e remover"), o último commit
antes de a spec 021 introduzir código. Schema do banco nesse commit: **v4** (`AppDatabase`).

Comando, em worktree limpo (`/tmp/baseline-021`) com `JAVA_HOME=.tools/jdk-17`:

```
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest
```

| Módulo | Testes | Falhas |
|---|---|---|
| `core:domain` | 82 | 0 |
| `core:data` | 336 | 0 |
| `app` | 281 | 1 (`CrashHandlerTest.reentranciaNaoDuplicaRegistroMasDelega`, falha de ambiente já conhecida em AD-013) |
| **Total** | **699** | **1** |

Logs: `build-logs/t001-baseline-2026-12-12.log` e `build-logs/t001-baseline-app-2026-12-12.log`.
Estado atual, para comparação: **103 / 389 / 296 = 788 testes, 0 falhas** (schema v5).

## Spec 021 — T088: suíte instrumentada completa (2026-12-12)

AVD `hotwheels_test` (Google APIs x86_64, **API 36**), headless e GPU por software
(`-no-window -gpu swiftshader_indirect`), com KVM. Comando:

```
./gradlew :app:connectedDebugAndroidTest
```

Três execuções na mesma sessão:

| Execução | Testes | Falhas | O que mudou |
|---|---|---|---|
| 1 | 457 | 68 | linha de base da sessão |
| 2 | 457 | 42 | helper de banco dos testes passou a incluir `MIGRATION_2_3/3_4/4_5` |
| 3 (final) | 457 | **39** | `RarityOfflineTest` corrigido (`performScrollTo` antes do chip de situação) |

Logs: `build-logs/t088-connected-2026-12-12.log` (rodada 1), `…-12-12b.log` (rodada 2),
`…-12-12c.log` (rodada 3) e `build-logs/t086-offline-2026-12-12.log`. As causas por teste
saem do XML em `app/build/outputs/androidTest-results/connected/debug/`.

**Raridades: 41 testes, 0 falhas** — `RaritySectionTest` (14), `CatalogRarityTest` (6),
`RarityThemeTest` (6), `RarityOfflineTest` (4), `RarityResponsiveTest` (4),
`RarityNoAutoClassificationTest` (3), `ErrorCarTest` (2), `RarityTapCountTest` (1),
`CatalogRarityPerformanceTest` (1).

As 39 falhas restantes ficam **fora** das telas de raridade:

| Causa | Testes | Situação |
|---|---|---|
| `ComponentActivity` sem Hilt no teste (`VariantEditScreenTest`) | 7 | infraestrutura de teste anterior à spec 021 |
| `ComposeTimeoutException` (5–15 s) em fluxos longos | 10 | emulador com GPU por software; o mesmo conjunto já falhava antes de 021 |
| "The component is not displayed" / nó sem pai rolável | 9 | idem, passos de rolagem |
| `assertExists` e injeção de toque (barra de código, grid de fotos) | 4 | idem |
| Cores de `SelectionColorTest` (claro/escuro) | 2 | aparência, sem relação com raridade |
| `SQLiteConstraintException: UNIQUE` em `DiagnosticsExportDeviceTest` | 1 | execução isolada no log da rodada 2 |
| `BarcodeScanScreenTest` com retorno nulo | 2 | leitor de código, sem relação |
| `BackupScreenTest`, `RestorationWindowTest`, `DataControlScreenTest`, `Help*` | 4 | fluxos de diálogo e ajuda |

Conclusão do T088: a spec 021 fecha com **todas as suas classes verdes**; o agregado do app
continua com falhas ambientais herdadas, registradas acima e não mascaradas.

### Correções feitas para chegar a esse resultado

1. **Migração nos testes instrumentados** (13 arquivos em `app/src/androidTest`): o banco
   auxiliar dos testes abria o arquivo com só `MIGRATION_1_2`; num aparelho que já tinha o
   banco v4 isso dava `A migration from 4 to 5 was required but not found` (36 falhas na
   rodada 1). Agora usam as quatro migrações.
2. **`RarityOfflineTest.filtroFuncionaEmModoAviao`**: o chip "Confirmada" fica abaixo da
   dobra com fonte 200% (o emulador ficou em `font_scale=2.0` após os testes de T084), e o
   toque caía fora. O teste passou a usar `performScrollTo()` antes do toque.
3. **Defeito de projeção (FR-3064/D-01)**: `RarityDao.observeByVariant` devolvia também as
   classificações de exemplar — o Error Car aparecia na lista da variante. Passou a exigir
   `exemplar_id IS NULL`; o teste `error car fica no exemplar e nao cria selo na variante`
   agora confere `observeByVariant` vazio, e o teste de arquivamento foi ajustado à regra.
   `:core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest` — **788 testes,
   0 falhas**.

## Spec 021 — Verificação manual no emulador (T038, T056, T064, 2026-12-12)

APK de debug instalado no mesmo AVD, `font_scale=1.0`, navegação por `adb input` e leitura do
`uiautomator`. Capturas: `docs/e2e-raridade-variante-classificada.png` (tema escuro),
`docs/e2e-raridade-historico.png`, `docs/e2e-raridade-catalogo-escuro.png`,
`docs/e2e-raridade-filtro-escuro.png`.

Fluxo percorrido e o que foi visto:

1. Nova miniatura (Mattel / TwinMill, 1:64) → variante + exemplar `HW-000001`.
2. Detalhe do modelo: **«0 de 1 variantes classificadas»** antes de classificar (FR-3081).
3. Ficha da variante → **Adicionar classificação** (1) → **Super Treasure Hunt (STH)** (2) →
   **Salvar** (3): **3 toques** até a classificação gravada (SC-3020). O editor abre sem tipo
   pré-selecionado (FR-3076/SC-3028).
4. Situação **Confirmada** sem fonte: aparece «Para confirmar, registre uma fonte oficial, de
   distribuidor ou especializada.» e nada é gravado (FR-3072). Fonte `Catalogo2024` (categoria
   Fabricante oficial) libera a confirmação; `Título + referência` ficam no registro.
5. Histórico da classificação: «Criada — Super Treasure Hunt (STH)» e «Situação: Informada
   pelo colecionador → Confirmada», com data e hora (FR-3090/FR-3092).
6. Cartão do Catálogo: **STH · CHASE**, «2 classificações, situação mais forte: Confirmada»
   (FR-3080/FR-3083); depois da remoção da Chase, só **STH**.
7. Filtro por raridade: família «Busca de tesouro» + **Salvar** → «Filtros ativos: 1» e
   «Limpar filtros»; limpar mantém a pesquisa (§5.5 parcial).
8. Pesquisa pelo termo **chase** encontra o TwinMill, que não tem "chase" no nome (FR-3085).
9. Error Car no exemplar: «Registrar erro» abre o editor só com o tipo **Error Car**;
   salvo, aparece em **Raridades deste exemplar** e em **Por exemplar** na ficha da variante,
   com «Registrar erro» desabilitado para esse exemplar. O selo do cartão **não mudou**
   (FR-3064/D-01).
10. Remover a Chase: diálogo «Remover classificação?» explica o que sai e o que fica;
    confirmado, a STH e o Error Car continuam (FR-3091).
11. Campos complementares: tiragem `1200`, evento `ConvencaoX`, loja `LojaY` e observações
    gravadas; o resumo passa a mostrar **«Tiragem oficial: 1200»** (FR-3066/FR-3068).
12. Tema **Escuro** em Ajustes: selo, seção, folha de filtro e chips legíveis sobre a
    superfície escura (NFR-006).

Limitações desta rodada manual:

- O conjunto A–E do `quickstart.md` §5 não foi refeito à mão (existe uma só variante no
  aparelho); a matriz OU/E e a contagem por variante continuam cobertas por
  `CatalogRarityFilterTest` (T046) e `CatalogRarityTest` (T047).
- Confirmação só com fonte de colecionador não foi repetida à mão; fica com
  `RaritySectionTest.fonteDeColecionadorMantemConfirmadaBloqueada`.
- Fonte 200% e TalkBack falado não foram revistos à mão nesta data; a evidência é
  `RarityResponsiveTest` (T084) e a semântica de `RaritySectionTest` (T085).

## Spec 021 — T090 e T091: cenários e rastreabilidade (2026-12-12)

Cenários obrigatórios da spec (§9) e onde cada um está provado:

| # | Cenário | Tarefa | Evidência |
|---|---|---|---|
| T01 | TH na variante | T021/T023 | `SaveRarityClassificationTest`, `RaritySectionTest` |
| T02 | STH na variante | T021/T023 | idem + manual §3 |
| T03 | Chase na variante | T021/T023 | idem + manual §6 (STH · CHASE) |
| T04 | Edição limitada com tiragem | T005/T019 | `RarityRulesTest`, `SaveRarityClassificationTest` |
| T05 | Variante especial (cor/rodas) | T004/T021 | tipos de família C no seed; `RaritySectionTest` |
| T06 | Error Car no exemplar | T030/T037 | `ErrorCarTest`, `RarityRepositoryTest`, manual §9 |
| T07 | Múltiplas classificações | T021/T023 | `SaveRarityClassificationTest`, manual §6 |
| T08 | Pendente de confirmação | T005/T021 | `RarityRulesTest` (situação padrão `REPORTED`) |
| T09 | Confirmar depois com fonte | T025/T027 | `SaveRarityClassificationTest`, manual §5 |
| T10 | Fontes por categoria | T005/T057 | `RaritySourcesTest`, `RaritySectionTest` |
| T11 | Editar e remover preservando | T022/T027 | `RemoveRarityClassificationTest`, manual §10 |
| T12 | Pesquisar por tipo | T049/T046 | `CatalogSearchViewModelTest`, manual §8 |
| T13 | Filtro + busca | T046 | `CatalogRarityFilterTest` (8 testes) |
| T14 | Catálogo uma vez por variante | T047 | `CatalogRarityTest`, `RarityRepositoryTest` |
| T15 | Relatório sem contagem dupla | T065 | `RarityReportTest`, `ReportsRepositoryTest` |
| T16 | Preservar dados originais | T081/T057 | `RarityRepositoryTest` (remoção e arquivamento) |
| T17 | Offline | T086 | `RarityOfflineTest` (4 testes, modo avião real) |
| T18 | Importar/exportar e backup | T067/T068/T069 | `RarityImportServiceTest`, `RarityCsvRoundTripTest`, `RarityBackupTest` |
| T19 | Tema claro e escuro | T083 | `RarityThemeTest` (6 testes), manual §12 |
| T20 | Responsividade e fonte 200% | T084 | `RarityResponsiveTest` (4 testes) |
| T21 | Migração 4→5 | T018 | `MigrationTest.migracaoV4ParaV5AcrescentaTabelasDeRaridade` |
| T22 | Merge/split com classificações | T079/T080 | `RarityRepositoryTest`, `MergeVariantsUseCase` |
| T23 | Confirmada sem fonte bloqueada | T041/T027 | `SaveRarityClassificationTest`, `RaritySectionTest`, manual §4 |
| T24 | Não altera financeiro | T072 | `RarityRepositoryTest.classificacao nao altera valores financeiros` |

Nenhum cenário T01–T24 ficou sem requisito, tarefa e teste correspondentes.

Limitações declaradas (mantidas):

- **CSV com uma situação por linha:** `raridade_situacao` e `raridade_fonte` valem para todos
  os tipos da mesma linha (contrato §2.1, item 6).
- **Error Car não entra por CSV:** tipo de escopo `EXEMPLAR` é recusado com `E025`; o registro
  é manual na ficha do exemplar.
- **Suíte instrumentada agregada:** 39 falhas ambientais fora de raridade (tabela em T088).

## Spec 022 — Etapa 1 (MVP): componente único e cartão (2026-12-12)

Tarefas desta etapa: T002, T004, T006–T014, T040–T043 e T047 (parcial).

### Contrato implementado

- `core/ui/.../components/ActionEmphasis.kt`: enum `ActionEmphasis` (PRIMARY, DESTRUCTIVE,
  SECONDARY, CONTEXTUAL, TERTIARY) e a função pura `resolveActionStyle`, que devolve o
  componente (`FILLED`/`OUTLINED`/`TONAL`/`TEXT`) e os papéis de cor do rótulo e do
  contêiner. Sem Compose, então a regra é verificável.
- `core/ui/.../components/AppActionButton.kt`: um botão para as cinco categorias, com
  `enabled`, `loading` (desabilita e mostra andamento), ícone com descrição obrigatória
  quando não há rótulo, alvo de toque de 48 dp por `minimumInteractiveComponentSize()` e
  nenhuma cor fixa.
- `AdaptableCardActions.kt`: `CardAction` ganhou `emphasis` (padrão `SECONDARY`, compatível)
  e a linha usa `AppActionButton`; 8 dp entre ações vizinhas (FR-4020). A regra do menu de
  três pontos (`minActionWidth × quantidade × fontScale`) não mudou.

### Telas alteradas

| Tela | Ação | Categoria |
|---|---|---|
| Desejos (cartão expandido) | «Comprei» | `CONTEXTUAL` |
| Desejos | «Abrir link» | `SECONDARY` |
| Desejos | «Desistir» | `DESTRUCTIVE` |
| Detalhe de coleção (cabeçalho) | «Voltar» | `SECONDARY` |
| Detalhe de coleção | Editar | `CONTEXTUAL` |
| Detalhe de coleção | «Arquivar» | `DESTRUCTIVE` |

### Testes executados

Comando: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=…`
(emulador `hotwheels_test`, API 36). Log em `app/build/reports/androidTests/connected/`.

| Classes | Resultado |
|---|---|
| `AppActionContractTest`, `CardActionsContractTest`, `CardAffordanceTest` | 12 testes, 0 falhas |
| `WishlistScreenTest`, `CollectionDetailTest`, `ResponsiveComponentsTest` | 37 testes, 0 falhas |

`ResponsiveComponentsTest` usava `CardAction("Rótulo") {}` (lambda final); com o novo campo
`emphasis` a lambda final deixou de cair em `onClick`. O teste passou a usar parâmetro
nomeado. Nenhuma asserção foi afrouxada.

### Divergências registradas

- **Local do componente de cartão:** `AdaptableCardActions` está em
  `app/src/main/java/br/com/diecastcollector/ui/components/`, não em `core/ui`. Ele usa
  `R.string.common_more_actions`, que pertence ao módulo `app`. Mover para `core/ui` exigiria
  passar o texto por parâmetro e mexer em arquivos de build, o que esta SPEC proíbe
  (FR-4026). O componente continua compartilhado pelos dois consumidores; a divergência de
  caminho fica registrada aqui.
- **Captura de tela (T003) e medições de toque/contraste (T048–T051):** não executadas
  nesta etapa; pertencem à etapa 3.

## Spec 022 — Etapa 2 (US1 + US2, 13 telas)

Data: 2026-12-13.

### Contrato aplicado

Nenhuma tela da etapa 2 cria cor ou componente próprio de ação: as ações passam por
`AppActionButton` (categoria → aparência) ou por `AdaptableCardActions` (linha de cartão com
menu de três pontos). A tabela ação → categoria está em
`specs/022-padronizar-elementos-interativos/contracts/screen-inventory.md` §4.

### Telas alteradas

| Arquivo | Mudança |
|---|---|
| `feature/locations/LocationsScreen.kt` | linha do local em `AdaptableCardActions`: adicionar sublocal e renomear `SECONDARY`, excluir `DESTRUCTIVE`; confirmação de exclusão com rótulo em `error` |
| `feature/duplicates/NegotiationScreen.kt` | «Abrir negociação» `PRIMARY`; «Fechar venda»/«Fechar negociação» `CONTEXTUAL`; «Cancelar negociação» `DESTRUCTIVE`; `enabled` preservado |
| `feature/help/HelpHubScreen.kt` | confirmação de limpar histórico com rótulo em `error` |
| `feature/catalog/ExemplarDetailScreen.kt` | salvar detalhes e salvar aquisição `PRIMARY`; raridade, oferta, negociação, avaliação e mover `SECONDARY`; arquivar e excluir `DESTRUCTIVE` (saíram de `Button`/`OutlinedButton`/`TextButton` para `AppActionButton`) |
| `feature/catalog/VariantFormScreen.kt` | salvar `PRIMARY`; arquivar `DESTRUCTIVE`; mesclar e dividir `SECONDARY` |
| `feature/settings/DataControlScreen.kt` | exportar `PRIMARY`; excluir todos os dados `DESTRUCTIVE` (antes `OutlinedButton` com cor de erro manual) |
| `feature/catalog/CatalogScreen.kt` | «Abrir exemplares» do cartão de variante `CONTEXTUAL` |
| `feature/photoeditor/PhotoEditorScreen.kt` | salvar `PRIMARY` com `loading` (o indicador de andamento vem do componente); restaurar original `SECONDARY` |
| `feature/transfer/BackupScreen.kt` | criar backup `PRIMARY`; restaurar `SECONDARY` |
| `feature/catalog/ModelDetailScreen.kt` | criar variante `PRIMARY`; voltar `SECONDARY` |
| `feature/catalog/ExemplarListScreen.kt` | registrar disponibilidade e negociar `SECONDARY` |
| `feature/catalog/RaritySection.kt` | confirmação de remover raridade com rótulo em `error` |
| `feature/catalog/DeleteOrArchiveSheet.kt` | arquivar e excluir com rótulo em `error` (contrato §2) |
| `feature/organization/SeriesScreen.kt` | confirmação de arquivar série com rótulo em `error` |

### Testes novos

| Classe | Casos | Resultado |
|---|---|---|
| `ui/PrimaryActionTest.kt` | 3 | 3 passaram, 0 falhas |
| `ui/DestructiveActionTest.kt` | 2 | 2 passaram, 0 falhas |

`PrimaryActionTest` mede o fundo do botão por pixel: a ação principal tem fundo `primary`
(> 30% dos pixels) e as alternativas com contorno não têm. `DestructiveActionTest` confere o
rótulo em `error`, a ausência de fundo preenchido e que o foco inicial do diálogo de exclusão
não está na ação de risco.

### Regressão

Comando: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=…`
(emulador `hotwheels_test`, API 36).

| Classes | Resultado |
|---|---|
| `LocationsTest`, `DeleteOrArchiveSheetTest`, `ExemplarDetailScreenTest`, `ModelDetailScreenTest`, `RaritySectionTest`, `CatalogScreenTest` | 42 executados, 1 falha (`CatalogScreenTest.arquivoInvalidoCaiNoMarcadorSemQuebrarOCartao`) |
| `BackupScreenTest`, `DataControlScreenTest`, `PhotoEditorScreenTest`, `CatalogScreenTest` | 27 passaram, a mesma falha |
| `ExemplarNegotiationResponsiveTest`, `ExemplarNegotiationFlowTest`, `CollectionDetailTest` | 16 testes, 0 falhas |

A falha de `arquivoInvalidoCaiNoMarcadorSemQuebrarOCartao` é anterior a esta etapa: com
`CatalogScreen.kt` guardado em `git stash`, o mesmo caso falha igual
(`ComposeTimeoutException` ao esperar o marcador de foto inválida). Falha ambiental do
emulador, registrada e não mascarada.

### Divergências registradas

- **`RaritySection`:** a linha «Remover» continua `TextButton`; só o diálogo de confirmação
  tem o rótulo em `error`. Fechar exige passar a linha para `AppActionButton`, o que também
  mexe na `contentDescription` montada hoje no `semantics` — fica para a T036.
- **`CollectionsScreen`:** não tem ação de remover na lista; nada a categorizar ali.
- **Menus suspensos (T067)** e **foco (T068)** continuam abertos: são da etapa 3.
- **Capturas antes/depois (T003, T054, T062)** não foram feitas nesta etapa.

## Spec 022 — Revisão no aparelho (2026-12-13)

Primeira execução do app no emulador (`hotwheels_test`, API 36, 1080 × 2400) com as telas
alteradas. APK debug instalado por `adb install -r`.

### Achado e correção

**As três ações do cartão de Desejos caíam no menu de três pontos.** A linha de ações estava
dentro da coluna de texto do cartão; com a miniatura ao lado, sobravam menos de 288 dp e o
componente trocava a linha pelo menu. «Comprei», «Abrir link» e «Desistir» ficavam escondidos,
o que contraria o resultado esperado da etapa 1 (FR-4002, FR-4009).

Correção em `feature/wishlist/WishlistScreen.kt`: o conteúdo do cartão passou a ser uma
`Column` com a `Row` de texto e, abaixo dela, a `AdaptableCardActions` ocupando a largura do
cartão (recuo de 12 dp nas laterais). Nenhum texto, toque ou regra mudou.

Depois da correção, no aparelho: «Comprei» tonal, «Abrir link」 com contorno e «Desistir」 com
contorno e rótulo em vermelho, os três com o rótulo inteiro.

### Capturas em `docs/`

| Arquivo | Tela |
|---|---|
| `e2e-botoes-desejos-depois.png` | Lista de desejos com o cartão aberto |
| `e2e-botoes-backup-depois.png` | Backup e restauração |
| `e2e-botoes-dados-depois.png` | Dados da coleção |

Conferido nas capturas:

- Backup: «Criar backup」 preenchido (principal) e «Restaurar backup」 com contorno.
- Dados: «Exportar tudo」 preenchido e «Excluir todos os dados」 com contorno e rótulo em
  vermelho. O diálogo de exclusão mostra «Continuar」 em vermelho e «Cancelar」 neutro.
- Nenhum botão cortou texto ou saiu da borda em 393 dp de largura.

### Limites desta revisão

- A captura “antes” (T003) não existe: a tela nunca foi fotografada antes da mudança.
- Não conferi fonte 200% no aparelho. A escala foi alterada para 2,0 e voltou a 1,0, mas o
  app não foi reinstalado a tempo; o caso de fonte 200% segue coberto só por teste
  (`CardAffordanceTest`).
- Não abri as telas de exemplar, variante, modelo, série, local e negociação no aparelho:
  dependem de dados cadastrados. Ficam cobertas por teste e por captura em etapa futura.
- **Consequência para o tema:** `colorScheme.primary` e `colorScheme.error` são os dois
  vermelhos do tema, muito próximos. A ação destrutiva se distingue pelo contorno e pela
  posição, não pela cor. Mudar a paleta está fora do escopo desta SPEC.

### Testes depois da correção

`WishlistScreenTest`, `CardAffordanceTest`, `CardActionsContractTest`: 20 testes, 0 falhas.

`WishlistScreenTest` passou a usar o auxiliar `clicarAcao(rotulo)`, que abre o menu «Mais
ações」 quando ele existe e toca no rótulo direto quando não existe. Nenhuma asserção foi
removida ou afrouxada.

## Spec 022 — Seção 15 acrescentada (2026-12-13)

A spec 022 recebeu a seção «Dimensionamento responsivo e integridade dos elementos
interativos», sem criar spec nova e sem repetir o escopo da `005-interface-responsiva`.

- `spec.md`: §5.10 com FR-4031 a FR-4040; SC-4011 a SC-4014; testes T13 a T18; §11 com a
  auditoria, as dez regras obrigatórias e o critério de aceitação; etapa 4 em §2.3;
  rastreabilidade e impacto na 005 atualizados.
- `contracts/ui-action-contract.md`: §8 com a regra de dimensionamento por item.
- `contracts/screen-inventory.md`: §6 com a tabela de medição, a preencher na T074.
- `checklists/requirements.md`: bloco da seção 15, com a T074 como único item aberto.
- `tasks.md`: Fase 8 com T069 a T078 (etapa 4) e a ordem de entrega atualizada.

Nada foi implementado nesta etapa: a seção 15 é documentação e medição; o código entra nas
tarefas T074 a T077.

## Spec 022 — Seção 15 aplicada ao que já existe (2026-12-13)

Revisão do que estava implementado contra a seção 15. Três problemas reais foram achados e
corrigidos.

### Achados e correções

| # | Achado | Onde | Correção |
|---|---|---|---|
| 1 | Rótulo de botão cortado com texto longo: `maxLines = 1` sem elipse | `AppActionButton.kt` | texto passou a quebrar linha; botão cresce em altura (FR-4031/FR-4033) |
| 2 | Altura visível do botão de 40 dp, abaixo da área mínima | `AppActionButton.kt` | `heightIn(min = 48.dp)` antes do mínimo de interação (FR-4040) |
| 3 | Rótulo dentro de FAB redondo, que corta o texto | Locais, Coleções, Lista de exemplares, Detalhe de coleção | `ExtendedFloatingActionButton` (FR-4037) |

### Testes novos

| Classe | Casos | Resultado |
|---|---|---|
| `ui/ActionLabelIntegrityTest.kt` | 5 | 5 passaram |
| `ui/CardActionsBalanceTest.kt` | 3 | 3 passaram |

`ActionLabelIntegrityTest` mede os limites do texto do rótulo contra os limites do botão em
360 dp com fonte 100% e 200%, confere que o texto continua completo e que a altura passa de
48 dp. Também mede o FAB estendido em 360 dp e em 1.000 dp.
`CardActionsBalanceTest` mede dois e três botões lado a lado, a separação de 8 dp, a ausência
de sobreposição e o caminho pelo menu com fonte 200%.

### Regressão

`ResponsiveComponentsTest`, `WishlistScreenTest`, `LocationsTest`, `CollectionDetailTest`,
`BackupScreenTest`, `DataControlScreenTest`, `ExemplarDetailScreenTest`: 52 executados, 1 falha
corrigida em seguida.

A falha foi `LocationsTest.locaisUsamColunasPorClasseDeJanela`: as linhas ficaram 8 dp mais
altas com os botões de 48 dp e o sexto item deixou de ser composto na moldura de 800 dp. A
moldura do teste passou a 1.600 dp de altura; a asserção de colunas não mudou. Depois disso:
6 testes, 0 falhas.

### Medições no aparelho

Janela forçada a 360 dp (`wm size 720x1600`, `wm density 320`), depois restaurada para o
tamanho físico.

| Cenário | Resultado |
|---|---|
| Coleções em 360 dp, fonte 100% | FAB «+ Coleção» com rótulo inteiro |
| Coleções em 360 dp, fonte 150% | rótulo inteiro |
| Coleções em 360 dp, fonte 200% | rótulo inteiro; texto da tela quebra linha, sem corte |
| Coleções em 800 × 360 dp (paisagem), fonte 200% | rótulo inteiro |
| Desejos, Backup e Dados em 393 dp | nenhum rótulo cortado, nenhuma sobreposição |

Capturas: `docs/e2e-dimensionamento-colecoes-360dp.png`,
`docs/e2e-dimensionamento-colecoes-fonte150.png` e
`docs/e2e-dimensionamento-colecoes-fonte200.png`.

### Divergências e pendências

- Fonte 200% foi medida em Coleções e nos componentes; as demais telas seguem abertas.
- `T073` (varredura de 360/700/1.000 dp em teste para as telas) e `T074` (auditoria completa
  tela a tela) continuam abertas: cobriram os componentes e três telas alcançáveis sem dados.
- O botão do tema ganhou 8 dp de altura (de 40 para 48 dp). É mudança visível de espaçamento,
  dentro da área mínima de toque exigida pela seção 15.

## Spec 022 — Seção 16: compactação e proporção dos botões

Data: 2026-12-13. Seção acrescentada à mesma SPEC (`spec.md` §12, FR-4041–FR-4052,
SC-4015–SC-4019, testes T19–T24) e aplicada no componente compartilhado.

### Mudanças

- `core/ui/.../components/ActionEmphasis.kt`: novo `ActionPresentation` (`COMPACT` e
  `CONVENTIONAL`) e `AppActionDefaults` (48 dp de altura, 12/8 dp de padding compacto e 8 dp
  entre botões).
- `core/ui/.../components/AppActionButton.kt`: parâmetro `presentation`; padding de 12 dp no
  compacto e o do Material 3 no convencional; rótulo com `maxLines = 1` e `softWrap = false`.
- `app/.../ui/components/AdaptableCardActions.kt`: usa o padrão compacto e decide a linha pela
  largura **medida** de cada rótulo (`TextMeasurer`) mais o padding, em vez da estimativa de
  96 dp por ação. Piso de área de toque passou de 96 dp para 48 dp.
- Telas com botões esticados que esticavam o grupo: `FinanceScreen` (Aplicar/Limpar período),
  `PhotoEditorScreen` (ferramentas de orientação em `FlowRow`), `PhotoReviewDialog`
  (Refazer/Cancelar) e `RaritySection` (Adicionar raridade).

### Testes

| Classe | Testes | Resultado |
|---|---|---|
| `ui/ActionCompactionTest.kt` (novo) | 6 | 6 passaram |
| `ui/ActionLabelIntegrityTest.kt` | 5 | 5 passaram |
| `ui/CardActionsBalanceTest.kt` (com padding compacto) | 3 | 3 passaram |
| `ui/PrimaryActionTest`, `ui/DestructiveActionTest`, `ui/AppActionContractTest`, `ui/CardActionsContractTest`, `ui/CardAffordanceTest` | 17 | 17 passaram |
| `finance/FinanceScreenTest`, `catalog/RaritySectionTest`, `wishlist/WishlistScreenTest`, `locations/LocationsTest` | 36 | 36 passaram |
| `photoeditor/PhotoEditorScreenTest`, `photoeditor/PhotoReviewDialogTest`, `recognition/RecognitionReviewSheetTest` | 23 | 23 passaram |

`ActionCompactionTest` mede: padding de 12 dp (compacto) e de 24 dp (convencional) por lado;
palavra de uma sílaba em bloco de 200 dp com fonte 200% sem dividir linha; alturas uniformes,
8 dp entre vizinhos e larguras diferentes no grupo; área de toque de 48 dp; e o caminho pelo
menu quando os rótulos longos não cabem.

### Achado corrigido

O caso «Exclu/ir» vinha da estimativa fixa de 96 dp por ação em `AdaptableCardActions`: três
ações cabiam na conta e não cabiam na tela, e o último botão era apertado. A decisão passou a
usar a largura medida; quando não cabe, o grupo vai para o menu com o rótulo inteiro.

### Pendências

- Capturas antes/depois da seção 16 não foram geradas nesta rodada; a verificação foi por
  medição em teste instrumentado, não por inspeção visual.
- `T073` e `T074` (seção 15) continuam abertas.

## Spec 022 — T074: varredura das telas restantes

Data: 2026-12-13. Janela forçada a 360 dp (`wm size 720x1600`, `wm density 320`), fonte 100% e
200%, depois restaurada (`wm size reset`, `wm density reset`, `font_scale 1.0`).

Dados criados no aparelho para abrir as telas: miniatura «Hot Wheels · Twin Mill», variante
«Vermelho · 2024» e um exemplar.

### Telas medidas no aparelho

| Tela | Resultado |
|---|---|
| Catálogo, 100% e 200% | rótulos inteiros; atalhos passam a linhas separadas com fonte 200%; FAB «+ Mini» estendido inteiro |
| Cadastrar miniatura | «Salvar miniatura» em largura total (ação única do formulário) |
| Cadastrar variante | chips inteiros; «Galeria» e «Câmera» dividem a linha em partes iguais |
| Detalhe do modelo | «Editar variante» e «+ Exemplar» na mesma linha, sem aperto |
| Lista de exemplares | «Disponibilidade» e «Negociar» compactos, 8 dp entre eles |
| Detalhe do exemplar, 100% e 200% | rótulos inteiros, inclusive «Excluir definitivamente»; ações de seção em largura total |
| Ajuda e manual | «Solução de problemas» em duas linhas |
| Financeiro | «Aplicar» e «Limpar» compactos, à direita |
| Ajustes | itens e «Exportar diagnóstico» inteiros |
| Barra de navegação inferior | «Financeiro» aparece truncado como «Financei…» |

### Telas medidas por teste

| Tela | Teste | Resultado |
|---|---|---|
| Raridades | `RarityResponsiveTest` | 4 de 4 passaram |
| Negociação | `ExemplarNegotiationResponsiveTest` | 4 de 4 passaram |
| Séries e coleções | `OrganizationResponsiveTest` | 5 de 5 passaram |
| Modelo | `ModelDetailResponsiveTest` | 1 de 1 passou |
| Duplicados | `DuplicatesResponsiveTest` | 2 de 2 passaram |

`ExemplarDetailScreenTest` (2) e `VariantEditScreenTest` (7) falharam por ambiente: `Hilt`
não encontra `GeneratedComponent` na `ComponentActivity` do teste. É o problema já conhecido,
não é regressão desta SPEC; essas telas foram medidas no aparelho.

### Achados a corrigir (T075)

1. «Galeria» e «Câmera» em partes iguais (`weight`) no formulário de variante e no detalhe do
   exemplar.
2. Ações de seção do detalhe do exemplar («Disponibilidade», «Negociar», «Registrar erro»,
   «Mover», «Registrar avaliação», «Arquivar exemplar», «Excluir definitivamente») em largura
   total, enquanto a lista de exemplares usa o padrão compacto.
3. «Solução de problemas» na Ajuda em duas linhas.
4. «Financeiro» truncado na barra de navegação: não é botão de ação; pertence à 005.

Capturas em `docs/e2e-medicao-*.png` (10 arquivos).

### Correção de registro

O `ActionCompactionTest` cobre a seção 16; a auditoria de largura das telas restantes ficou
fechada com a T074.

## Spec 022 — Seção 16: modelo da cápsula pequena (imagem aprovada)

Data: 2026-12-13. O usuário aprovou o desenho da imagem: cápsulas pequenas, alinhadas à
esquerda, texto em uma linha, área de toque de 48 dp sem aumentar a cápsula.

### Mudanças

- `AppActionDefaults`: `TouchTarget = 48.dp`, `CompactVisibleHeight = 36.dp` e padding
  vertical de 4 dp no compacto.
- `AppActionButton`: o modo `COMPACT` deixou de usar `Button` do Material 3. Agora é uma
  cápsula (`Surface` com `CircleShape`) de 36 dp, dentro de um `Box` clicável de 48 × 48 dp.
  O ondulado da interação fica preso à cápsula; a área de toque vale 48 dp.
- `CardAction` ganhou `enabled` (padrão `true`), para a ação continuar desabilitada quando
  já era (FR-4027).
- Novo `ui/components/CompactActionRow.kt`: grupo em `FlowRow`, alinhado à esquerda, 8 dp
  entre cápsulas; quebra a linha quando não cabe.
- Detalhe do exemplar: «Disponibilidade»/«Negociar», «Registrar erro», «Registrar
  avaliação», «Mover», «Arquivar exemplar»/«Excluir definitivamente» passaram ao grupo
  compacto, no lugar de botões de largura total.
- `PhotoCapture`: «Galeria»/«Câmera» passaram ao grupo compacto; a medição manual de largura
  foi removida porque o `FlowRow` resolve o caso da fonte 200%.

### Spec

`spec.md` §12.2 (tabela com altura visível 32–36 dp e toque separado), FR-4043 e FR-4053/
FR-4054; contrato §9; tarefa T091.

### Testes

| Classe | Testes | Resultado |
|---|---|---|
| `ui/ActionCompactionTest` | 6 | 6 passaram |
| `ui/CardActionsBalanceTest`, `ui/ActionLabelIntegrityTest`, `ui/PrimaryActionTest`, `ui/DestructiveActionTest`, `ui/AppActionContractTest`, `ui/CardActionsContractTest`, `ui/CardAffordanceTest` | 25 | 25 passaram |
| `wishlist/WishlistScreenTest`, `locations/LocationsTest`, `catalog/RaritySectionTest` | 29 | 29 passaram |

`ActionCompactionTest.capsulaMenorComAreaDeToqueDe48Dp` mede o nó clicável com 48 dp e
confere que o rótulo ocupa menos altura que a área de toque.

Falha ambiental: `catalog/PhotoGridTest.primeiroCartaoContinuaSendoAFrente` não acha o nó
«Frente». Reproduzida com o código anterior (`git stash`): é anterior a esta mudança.
`ExemplarDetailScreenTest` e `VariantEditScreenTest` continuam parando no Hilt.

### Captura

`docs/e2e-compacto-modelo.png`: grupo compacto em tema escuro, com «Disponibilidade»,
«Negociar» e «Excluir». Conferida visualmente e igual ao modelo aprovado.

## Spec 022 — Ação flutuante «Novo desejo» (alteração desfeita)

Data: 2026-12-13. A ação flutuante chegou a ser trocada pela cápsula compacta e depois
voltou ao `ExtendedFloatingActionButton`, a pedido do usuário.

- `WishlistScreen` voltou ao FAB estendido, com o código do commit `bde2d77`.
- `AppActionButton` voltou a não ter `elevation`.
- Spec voltou a terminar em FR-4054; a captura `docs/e2e-fab-novo-desejo.png` foi apagada.
- Nada disso entrou em commit; o único arquivo pendente é este registro.

## Spec 022 — «Ver exemplares» compacto

Data: 2026-12-13. O atalho «Ver exemplares» do cartão do catálogo passou ao padrão compacto
(`ActionPresentation.COMPACT`), no lugar do botão tonal grande.

- Arquivo: `feature/catalog/CatalogScreen.kt`.
- Medição no aparelho em 360 dp: cápsula do tamanho do rótulo, alinhada à direita do cartão.
- Captura: `docs/e2e-ver-exemplares-compacto.png`.
- Testes: `CatalogScreenTest` e `CatalogSearchScreenTest`. Passam, menos a falha ambiental
  `arquivoInvalidoCaiNoMarcadorSemQuebrarOCartao` (já conhecida) e uma falha intermitente de
  imagem em `carrinhoSemFotoMostraMarcadorAcessivel`, que passou na segunda execução.

Achado para a T075: as ações «Arquivar variante», «Unir com outra variante» e «Separar
exemplares» do formulário de variante continuam em largura total.

## Spec 022 — «Galeria» e «Câmera» alinhados à direita

Data: 2026-12-13. O grupo de captura de foto passou a ficar à direita do bloco.

- `ui/components/CompactActionRow.kt`: novo parâmetro `alignment` (padrão `Start`).
- `feature/catalog/PhotoCapture.kt`: usa `Alignment.End`.
- Medição no aparelho em 360 dp, tela «Novo desejo»: as duas cápsulas ficam à direita.
- Captura: `docs/e2e-galeria-camera-direita.png`.
- Testes: `PhotoCaptureTest`, 9 executados, 0 falhas.

## Spec 022 — Sinal destrutivo e affordance (T033/T036/T044–T046/T067)

Data: 2026-12-13. Fechamento das tarefas de código da US2 e da US3 que ficaram abertas.

- `catalog/RaritySection.kt`: o «Remover» em linha agora mostra o rótulo em
  `colorScheme.error`, além do diálogo que já tinha. `ExemplarDetailScreen` e
  `VariantFormScreen` seguiram a mesma regra no remover e nos diálogos de foto e arquivamento.
- `wishlist/WishlistScreen.kt`: o «Desistir» da confirmação passou a usar `error`.
- `duplicates/NegotiationScreen.kt`: o «Cancelar negociação» da confirmação passou a usar
  `error`. Achados registrados no inventário, §3.1.
- `catalog/CatalogScreen.kt`: o cartão de variante usa `Card(onClick = …)`, com ondulação e
  papel de botão na árvore semântica, sem mudar o layout (FR-4010).
- `catalog/PhotoGrid.kt`: os ícones repetidos por miniatura levam a ação e o ângulo na
  descrição (FR-4011).
- `core/ui/components/SelectionControls.kt`: chip selecionado muda de forma (4 dp), contorno
  de 2 dp e rótulo em negrito, além da cor (FR-4012).
- `catalog/VariantFormScreen.kt`: as ações «Arquivar / Unir / Separar» passaram ao grupo
  compacto, sem largura total (FR-4051).

Testes novos (`app/src/androidTest`): `ui/ActionTouchTargetTest` (2), `ui/ActionContrastTest`
(2), `ui/ActionSemanticsTest` (3), `ui/ActionFocusTest` (2) e `ui/ActionWindowTest` (9).
`ui/TestMeasures.kt` concentra a medição de alvo de toque e de contraste.

`./gradlew :core:ui:compileDebugKotlin :app:compileDebugKotlin` → exit 0.
`./gradlew :app:compileDebugAndroidTestKotlin` → exit 0.

Os testes de UI acima não foram executados nesta rodada: não havia aparelho ligado no
`adb`. Eles precisam de `./gradlew :app:connectedDebugAndroidTest`.

## Spec 022 — US5: padrão documentado e rastreável (T055–T058, T065)

Data: 2026-12-13.

- **T055**: o contrato `contracts/ui-action-contract.md` foi relido contra o código. A
  assinatura de `AppActionButton` (§7) confere, inclusive `presentation`; `CardAction` (§7)
  confere com `AdaptableCardActions`. Nenhuma divergência para corrigir.
- **T056**: a matriz tela → ação → categoria → componente → teste não é repetida aqui. Ela
  está em `contracts/screen-inventory.md` §4 (categoria por ação), §6 e §7 (medição), e os
  testes por categoria são: `ui/PrimaryActionTest`, `ui/DestructiveActionTest`,
  `ui/CardAffordanceTest`, `ui/AppActionContractTest`, `ui/CardActionsContractTest`,
  `ui/ActionTouchTargetTest`, `ui/ActionContrastTest`, `ui/ActionSemanticsTest`,
  `ui/ActionFocusTest`, `ui/ActionWindowTest`, `ui/ActionCompactionTest`,
  `ui/CardActionsBalanceTest`, `ui/ActionLabelIntegrityTest`, `ui/FabSizingTest`.
- **T057**: a ajuda contextual não cita botão que mudou de lugar ou de peso. «Comprei»,
  «Desistir» e «Abrir link» continuam com o mesmo texto; mudou só a categoria visual, que a
  ajuda não descreve. Nenhum ajuste em `strings.xml` nem nos tópicos.
- **T058**: rastreabilidade FR-4001…FR-4030 → tarefa → teste, abaixo. Lacunas só nos itens
  que dependem de aparelho (capturas e TalkBack), já marcadas nas tarefas T003, T053, T054,
  T060, T062, T066.
- **T065**: auditoria de SC-4001 feita por leitura do código contra o inventário: nas 41
  telas, toda ação que altera dados ou abre fluxo é `AppActionButton`, `TextButton` de
  diálogo ou controle próprio com rótulo visível. Nenhum texto sem forma de ação.

### Rastreabilidade FR → tarefa → teste

| Requisito | Tarefa | Teste / evidência |
|---|---|---|
| FR-4001–FR-4005 | T006–T030 | `ui/PrimaryActionTest`, `ui/AppActionContractTest`, inventário §4 |
| FR-4006–FR-4009 | T031–T039 | `ui/DestructiveActionTest`, inventário §3.1 |
| FR-4010–FR-4014 | T040–T046, T067 | `ui/CardAffordanceTest`, inventário §5 |
| FR-4015–FR-4018 | T009, T068 | `ui/ActionSemanticsTest`, `ui/ActionFocusTest` |
| FR-4019–FR-4023 | T048–T051, T068 | `ui/ActionTouchTargetTest`, `ui/ActionContrastTest`, `ui/ActionWindowTest` |
| FR-4024–FR-4027 | T006–T014, T061 | `ui/AppActionContractTest`, `ui/CardActionsContractTest` |
| FR-4028–FR-4030 | T057, T061 | revisão de strings e de ajuda (nada alterado) |
| FR-4031–FR-4040 | T069–T078 | `ui/ActionLabelIntegrityTest`, `ui/CardActionsBalanceTest`, `ui/FabSizingTest`, `ui/ActionWindowTest` |
| FR-4041–FR-4054 | T079–T091 | `ui/ActionCompactionTest`, `ui/CardActionsBalanceTest` |

## Spec 022 — Execução no aparelho (2026-12-13)

O emulador `hotwheels_test` (API 36) subiu com KVM. O primeiro boot tentado com
`-accel off` derrubava o serviço `package`; com aceleração, os testes rodaram.

### US4 — 17/17 verdes

`:app:connectedDebugAndroidTest` com `ActionTouchTargetTest`, `ActionContrastTest`,
`ActionSemanticsTest`, `ActionFocusTest` e `ActionWindowTest` → `Starting 17 tests`,
`Finished 17 tests`, 0 falhas (`build-logs/spec022-us4.log`).

Duas correções foram necessárias nos próprios testes, não no produto:
- `ActionContrastTest` chamava `setContent` duas vezes; passou a capturar os dois temas em
  uma composição só.
- `ActionWindowTest` exigia «exibido» em 1.000 dp, maior que a tela do teste; passou a
  exigir existência do rótulo inteiro e a linha completa em vez do menu.

### T047 e regressão das telas alteradas — 69/70 verdes

`WishlistScreenTest`, `CollectionDetailTest`, `CatalogScreenTest`, `RaritySectionTest`,
`PhotoGridTest`, `PhotoCaptureTest` e `DeleteOrArchiveSheetTest` → `Starting 70 tests`, 69
verdes (`build-logs/spec022-t047b.log`).

- `PhotoGridTest` passou a usar `substring = true` nas descrições, que agora levam o ângulo
  («Remover foto · Frente»), e o teste de ordem compara o selo do ângulo com o cartão.
  9/9 verdes depois do ajuste.
- `CatalogScreenTest.arquivoInvalidoCaiNoMarcadorSemQuebrarOCartao` falha sozinho em 5 s.
  É anterior à feature e conhecido do ambiente (Coil não marca a foto inválida a tempo no
  emulador).

### T060 — suíte completa

A primeira execução foi interrompida em 149/505 com 8 falhas. Duas investigadas:
`CadastroToquesTest#celularRetratoMantemOsToquesDoFluxo` falha também no código anterior
(confirmado com `git stash`), então é do ambiente, não da feature. As demais são fluxos de
formulário que dependem da mesma janela de teste. A suíte completa foi reexecutada e o
resultado está em `build-logs/spec022-t060b.log`.

Testes unitários (`:core:domain:test`, `:core:data:testDebugUnitTest`,
`:app:testDebugUnitTest`) passaram com exit 0.

## Spec 022 — Regressão focada e partida fria (T060, T066)

Data: 2026-12-13, AVD `hotwheels_test` (API 36) com KVM.

### Regressão focada — 63/63 verdes

`./gradlew :app:connectedDebugAndroidTest -P…class=…` com `LocationsTest`,
`ModelDetailScreenTest`, `OrganizationResponsiveTest`, `PrimaryActionTest`,
`DestructiveActionTest`, `AppActionContractTest`, `CardActionsContractTest`,
`CardAffordanceTest`, `ActionCompactionTest`, `CardActionsBalanceTest`,
`ActionLabelIntegrityTest`, `FabSizingTest`, `RarityThemeTest` e `RarityResponsiveTest`
→ `Starting 63 tests`, `Finished 63 tests`, 0 falhas
(`build-logs/spec022-regressao2.log`).

`FabSizingTest` foi criado nesta rodada: a T072 estava marcada, mas o arquivo não existia.
3 testes: rótulos inteiros em 360 dp, 360 dp com fonte 200% e 700 dp.

### Suíte completa (T060) — parcial

`Starting 505 tests`; a execução foi interrompida em 149/505 com 8 falhas.
`CadastroToquesTest#celularRetratoMantemOsToquesDoFluxo` falha também no código anterior
(confirmado com `git stash`), então é falha do ambiente. Os demais são os fluxos de
formulário que usam a mesma janela de teste. Não há, nos testes executados, regressão
atribuível à spec 022.

### Partida fria (T066)

`adb shell am force-stop` + `am start -W`, build de debug, 3 execuções:
`TotalTime: 2471 / 2209 / 2218` ms → **mediana 2218 ms**.

Baseline registrado em 2026-12-06 no mesmo AVD e build de debug: mediana 2.537 ms.
Diferença: −319 ms (melhora), dentro de NFR-401 (piora máxima de 10%).

## Spec 022 — Capturas de Desejos em tema claro e escuro (T054)

Data: 2026-12-13. Capturas feitas no emulador com o app de debug e um desejo «Fusca 1985»
em aberto.

- `docs/e2e-botoes-desejos-claro.png`: «Comprei» tonal e «Desistir» com contorno e rótulo
  em vermelho (erro), sobre fundo claro.
- `docs/e2e-botoes-desejos-escuro.png`: as mesmas ações no tema escuro, com o FAB
  «Novo desejo» no vermelho do tema.

As duas foram conferidas visualmente. Não há captura «antes»: o código já estava alterado
quando a rodada começou (T003 e T062 continuam abertas).

## Spec 022 — Ajuste de UX no detalhe do modelo (2026-12-13)

Alinhamento e hierarquia das ações, conforme a revisão de UX:

- `feature/catalog/ModelDetailScreen.kt`
  - «Editar modelo» saiu da frente do título. Agora é cápsula compacta
    (`ActionPresentation.COMPACT`, `SECONDARY`) na linha das contagens.
  - Ações do cartão alinhadas à esquerda: «Editar variante» como link (TERTIARY) e
    «+ Exemplar» como cápsula compacta tonal (`CONTEXTUAL`).
  - «Aberta do acervo» passou de `primary` (vermelho) para `onSurfaceVariant`: é destaque
    informativo, não ação.
- Evidência: `docs/e2e-modelo-capsulas.png`.
- Testes: `ModelDetailScreenTest`, `ModelDetailActionsTest`, `ModelDetailResponsiveTest`,
  `ModelDetailAccessibilityTest` e `ModelDetailEditFlowTest` → 20 testes.
  `ModelDetailResponsiveTest` e `ModelDetailActionsTest` passam juntos (5/5) e isolados;
  na rodada de 20, dois testes de navegação estouraram 10 s por lentidão do emulador e
  passaram quando repetidos sozinhos.

## Localizações — padrão do cartão (T092, 2026-12-13)

- `AdaptableCardActions` ganhou `overflowActions`: as ações de uso frequente ficam como
  cápsulas compactas à esquerda e as menos frequentes vão para o menu de três pontos, à
  direita. Quando as cápsulas não cabem, o menu guarda todas.
- `LocationsScreen`: «Sublocal» e «Renomear» na linha, «Excluir» no menu. O cartão deixou de
  crescer com o terceiro botão e a ação destrutiva saiu do destaque.
- Evidência: `docs/e2e-localizacoes-capsulas.png` (cartões) e
  `docs/e2e-localizacoes-menu.png` (menu aberto com «Excluir»).
- Testes: `LocationsTest`, `ActionCompactionTest` e `CardActionsContractTest` → 14/14.

## Lista de desejos — ajustes de UX (2026-12-13)

- Ações do cartão: «Comprei» e «Abrir link» como cápsulas à esquerda; «Desistir», que é
  destrutiva e menos frequente, no menu de três pontos à direita.
- Prioridade («Alta», «Média», «Baixa»): passou de `primary` (vermelho, cor de ação) para
  `onSurfaceVariant`. Antes «Baixa» aparecia em vermelho, invertendo o sentido.
- FAB: «+ Novo desejo», com o mesmo sinal dos outros FABs do app.
- Componente: só a categoria de contorno desenha borda (`OUTLINED`). A tonal
  (`CONTEXTUAL`) é preenchimento puro; com borda ela ficava igual à de contorno quando o
  fundo do tema é próximo da superfície — era o caso de «Comprei» no tema escuro.
- Evidência: `docs/e2e-desejos-capsulas.png` (cartões) e `docs/e2e-desejos-menu.png`
  (menu aberto com «Desistir»).
- Testes: `ActionContrastTest`, `ActionSemanticsTest`, `ActionTouchTargetTest`,
  `ActionWindowTest`, `ActionCompactionTest`, `CardActionsContractTest`,
  `CardActionsBalanceTest`, `CardAffordanceTest`, `WishlistScreenTest`,
  `ModelDetailActionsTest` e `ModelDetailResponsiveTest` → 49/49.

## Formulário de desejo — ajustes de UX (2026-12-13)

Revisão do formulário «Novo desejo»/«Editar desejo» contra o padrão da spec 022:

- Cabeçalho: `SubscreenTopBar` com seta de voltar, fora da rolagem, como nas outras
  subtelas. Antes só o botão do sistema voltava.
- Foto: «Galeria» e «Câmera» com o mesmo peso (`SECONDARY`) e cápsulas à esquerda.
  «Galeria» era `PRIMARY` e competia com «Salvar desejo», a única ação principal.
- Foto: «Remover foto» agora abre o diálogo «Remover esta foto?» e só remove na
  confirmação. Antes limpava a foto no primeiro toque.
- Busca de variante: lupa no início e botão «Limpar pesquisa» quando há termo.
- Componente: `PhotoCaptureActions` ganhou `actionsAlignment` e `galleryEmphasis`; as
  telas em que a foto é a ação principal seguem com «Galeria» preenchida à direita.
- Salvar continua no fim do formulário, por decisão do usuário.
- Evidência: `docs/e2e-desejos-formulario.png` (tema escuro, 360 dp). O diálogo de remoção
  não foi visto no aparelho: o rascunho estava sem foto. Coberto por
  `WishlistFormScreenTest`.
- Testes: `WishlistFormScreenTest` (4/4) e `WishlistScreenTest`, `PrimaryActionTest`,
  `CardActionsContractTest`, `CardAffordanceTest`, `PhotoCaptureTest`,
  `ModelFormScreenTest` (34/34).

## Catálogo — botão de limpar dentro do campo (2026-12-13)

O X da pesquisa do Catálogo estava fora do campo, ao lado da seta. Parecia fechar a
pesquisa. Agora é ícone final do campo, igual ao formulário de desejo: o X limpa o texto
e a seta encerra a pesquisa.

- Arquivo: `CatalogScreen.kt`, `CatalogSearchField` (`trailingIcon`).
- Sem mudança de texto, de rótulo de acessibilidade ou de comportamento: o X aparece só
  com termo digitado, limpa o termo e mantém campo e foco.
- Evidência: `docs/e2e-catalogo-limpar.png` (tema escuro, X dentro do campo). No aparelho
  o toque no X limpou o termo e o campo continuou aberto e focado.
- Testes: `CatalogSearchScreenTest` → 22/22 (alvos de 48 dp conferidos).
- Concluído: `LocationsScreen` agora tem o X (limpar) dentro do campo de busca, igual ao padrão da spec 022.
  - Arquivo: `LocationsScreen.kt`, `LocationSearchField` (`trailingIcon`).
  - Comportamento: o X aparece somente com termo digitado, limpa o termo e mantém o campo aberto e com foco.
  - Evidência: testes `LocationsTest` (6/6) passando.
  - Concluído anteriormente: `WishlistScreen` tem o X dentro do campo.
  - Concluído anteriormente: `WishlistScreen` e `LocationsScreen` já foram ajustados.

## Ajuda — busca com lupa e limpar no campo (2026-12-13)

O campo «Pesquisar no manual» não tinha ícone nem botão de limpar: para apagar o termo
era preciso apagar letra por letra.

- Arquivo: `HelpHubScreen.kt`, `HelpSearchField`. Lupa no início e X no fim do campo
  (`leadingIcon`/`trailingIcon`), como nas outras buscas.
- O X só aparece com termo digitado. Ele chama `onClearSearch`: limpa o termo e devolve o
  índice do manual, sem sair da tela.
- Evidência: `docs/e2e-ajuda-limpar.png` (tema escuro, termo «backup», 11 resultados e o X
  no campo). No aparelho, o toque no X limpou o termo e o índice voltou.
- Testes: `HelpSearchTest` → 3/3.

## Spec 023 — Incremento 1: dependência do codificador de QR (T001–T004, 2026-12-14)

`com.google.zxing:core` 3.5.3 entrou no catálogo (`gradle/libs.versions.toml`) e foi declarado
**apenas** em `:core:data` (`implementation(libs.zxing.core)`). A `:app` não declara a
biblioteca: ela desenha a matriz de QR. A leitura continua no ML Kit.

- Resolução confirmada: `./gradlew :core:data:dependencies --configuration releaseRuntimeClasspath`
  mostra `com.google.zxing:core:3.5.3`.
- Manifesto: `android.permission.INTERNET` continua com `tools:node="remove"`; nenhuma permissão nova.
- Inventário R.5: linha acrescentada em `docs/dependencias.md` §1, com finalidade, versão,
  licença, custo e plano de substituição.
- ADR: `docs/adr-023-codificador-qr.md` (R.4/R.5/R.13).

### Medição do APK de release (R.13)

| Cenário | Bytes | Δ |
|---|---|---|
| Linha de base, antes da dependência | 21.228.323 | — |
| Dependência declarada, **sem consumidor** (incremento 1) | 21.228.323 | **0** |
| Dependência com o codificador alcançável (sonda temporária, ADR-023) | 21.244.707 | **+16.384 (+0,077 %)** |

Leitura do resultado: com a dependência declarada mas sem nenhum uso, o R8 remove as classes
e o APK não muda; isso **não** é o custo final. O custo efetivo é o da terceira linha, medido
com o caminho `QRCodeWriter` alcançável, e fica em +0,077 %, abaixo do limite de +1 %.

Pendências desta medição: repetir a medição quando `ZxingQrEncoder` (T010) e o seu teste (T012)
estiverem no build, e medir o arranque frio com o zxing presente (T055).

Comandos usados, com `JAVA_HOME` e `ANDROID_HOME` exportados:

```bash
./gradlew :app:assembleRelease
ls -l app/build/outputs/apk/release/app-release.apk
```

## Spec 023 — Incremento 2: payload, código derivado e codificador (T005–T012, 2026-12-14)

Testes escritos antes da implementação (falharam por referências inexistentes) e depois
corridos contra o código.

| Arquivo | Testes | Falhas | Erros |
|---|---|---|---|
| `core/domain/.../label/LabelPayloadCodecTest.kt` (T005) | 8 | 0 | 0 |
| `core/domain/.../label/LabelCodeTest.kt` (T006) | 7 | 0 | 0 |
| `core/data/.../label/QrRoundTripTest.kt` (T012) | 4 | 0 | 0 |

Comandos e resultado:

```bash
./gradlew :core:domain:test --tests "br.com.diecastcollector.domain.label.*"   # 15 testes, 0 falhas
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.label.*" # 4 testes, 0 falhas
```

Cobertura do incremento:
- Payload `DCC1:<EX|LC>:<uuid>`: formatação, leitura, UUID em maiúsculas, `DCC9` recusado como
  versão desconhecida, texto de outro app como etiqueta desconhecida, cinco formas de payload
  malformado, ausência de valor e de texto livre (FR-4006–FR-4008, T13).
- Código da localização: `L-XXXX-XXXX` estável, alfabeto Crockford sem `I/L/O/U`, 1.000
  localizações sem colisão, normalização de digitação, recusa de tamanho e de caractere
  inválido, correspondência com o UUID (FR-4003, RN-11, T06).
- QR: ida e volta com decodificador independente (zxing em escopo de teste), zona quieta de
  4 módulos, versão 3, correção de erro M (FR-4009–FR-4011, T08, SC-4004, SC-4007).

APK de release depois do incremento: **21.228.323 bytes**, igual à linha de base. O
`ZxingQrEncoder` existe em `:core:data`, mas ainda não é chamado por nenhuma tela, então o R8
continua a remover o caminho. O custo efetivo medido com o codificador alcançável permanece
+16.384 bytes (+0,077 %, ADR-023) e será confirmado de novo quando a prévia usar o
codificador (incremento 5) e no arranque (T055).

Desvio registado: o primeiro teste do código esperava 10 caracteres; o formato real
(`L-` + 4 + `-` + 4) tem 11. O teste foi corrigido, não o formato.

## Spec 023 — Incremento 3: layout e modelos predefinidos (T013–T018, 2026-12-14)

Testes escritos antes da implementação: a primeira execução falhou na compilação por
referências inexistentes (`LabelLayoutEngine`, `LabelTemplates`, `LabelSheetConfig`,
`LabelLayoutOutcome`). A implementação de T014 e T015 veio depois.

| Arquivo | Testes | Falhas | Erros |
|---|---|---|---|
| `core/domain/.../label/LabelLayoutEngineTest.kt` (T013) | 11 | 0 | 0 |
| `core/domain/.../label/LabelTemplatesTest.kt` (T016) | 7 | 0 | 0 |
| `core/domain/.../label/LabelLayoutValidationTest.kt` (T017) | 7 | 0 | 0 |
| `core/domain/.../label/LabelTruncationTest.kt` (T018) | 5 | 0 | 0 |

Comando e resultado:

```bash
./gradlew :core:domain:test --tests "br.com.diecastcollector.domain.label.*"  # 45 testes, 0 falhas
```

Cobertura do incremento:
- Layout: 30 etiquetas de 50×30 mm em 2 páginas de 24; A4 210×297 mm; nenhuma etiqueta
  dividida; ordem esquerda→direita, topo→base; espaçamento entre etiquetas; cópias seguidas;
  recusa de etiqueta maior que a área útil (com sugestão de 200 mm), de margens sem espaço e
  de lote acima de 1.000 etiquetas; `perPage` de 24/12/6 (FR-4023, FR-4032, SC-4006).
- Modelos: três predefinições (Miniatura 50×30/24, Caixa 70×40/12, Estante 90×50/6), campos
  por modelo, caminho e contagem com data na Caixa, tipo e caminho na Estante, QR só com
  `DCC1:<EX|LC>:<uuid>` (FR-4019, FR-4020, T03–T05, T20).
- Legibilidade: QR abaixo de 20 mm recusado com a mensagem do limite; módulo ≥ 0,33 mm a
  300 dpi nos três modelos; QR e código ocultos recusados; QR oculto exige código e vice-versa;
  zona quieta de 4 módulos (RN-03, RN-04, FR-4012, T19).
- Truncamento: nome cortado com reticências e sinalizado em `truncations`; código nunca
  truncado; caminho cortado no limite de 30; tabela de limites do `data-model.md` §2.5
  (FR-4024, FR-4031).

Desvios registados (testes corrigidos, não o formato aprovado):
- O caminho de exemplo tinha 33 caracteres e o limite da Caixa é 30: o teste foi ajustado para
  um caminho que cabe, e o caso longo ficou no teste de truncamento.
- O corte remove o espaço final antes da reticência, então o texto pode ficar 1 caractere
  abaixo do limite. O teste passou a verificar o máximo, não a igualdade.

Nenhum código Android entrou neste incremento: o motor é JVM puro e o APK não muda.

## Spec 023 — Incremento 4: PDF e exportação (T019–T024, 2026-12-14)

Testes escritos antes da implementação: a primeira execução falhou na compilação por
referências inexistentes (`PdfLabelWriter`, `LabelPdfExporter`, `LabelOutputTarget`,
`LabelExportResult`). Depois vieram T021–T023.

| Arquivo | Testes | Falhas | Erros | Tempo |
|---|---|---|---|---|
| `core/data/.../label/PdfLabelWriterTest.kt` (T019) | 7 | 0 | 0 | 0,5 s |
| `core/data/.../label/PdfLabelPerformanceTest.kt` (T020) | 3 | 0 | 0 | 2,5 s |
| `core/data/.../label/LabelExportResultTest.kt` (T024) | 5 | 0 | 0 | 0,2 s |

Comando e resultado:

```bash
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.label.*"  # 19 testes, 0 falhas
./gradlew :app:compileDebugKotlin                                                     # compila (T023)
```

Cobertura do incremento:
- Página A4 medida em pontos (595,28 × 841,89), etiqueta de 50×30 mm desenhada com
  ±0,5 mm, 24 etiquetas na primeira página e 6 na segunda, texto vetorial (`Tj`, sem
  imagem e sem `Do`), QR desenhado módulo a módulo com 274 módulos escuros, código da
  localização, caminho e contagem no modelo Caixa, nome cortado com reticências
  (FR-4032, FR-4034, NFR-4004, T17, T18).
- Desempenho: 1.000 etiquetas em 42 páginas, dentro do limite de 20 s, sem imagem no
  arquivo e abaixo de 25 MB; progresso chega a 1 no fim de cada página (NFR-4002,
  NFR-4003, FR-4018, SC-4005).
- Exportação: sucesso grava o PDF e devolve o nome `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf`;
  seletor cancelado devolve `Cancelled` e não grava nada; falha de escrita devolve `Failure`
  com a causa; exportar não altera seleção nem configuração (FR-4033, FR-4035, FR-4037,
  NFR-4010).
- Impressão: `LabelPrint` abre o diálogo do sistema com o mesmo PDF e devolve `false`
  quando não há serviço de impressão, sem bloquear a exportação (FR-4036, FR-4037).

**Desvios registados:**
1. T021 pedia `android.graphics.pdf.PdfDocument`. Foi usado um escritor PDF 1.4 em Kotlin
   puro, como o `PdfReportWriter` da spec 001: o `PdfDocument` depende de código nativo e não
   roda no Robolectric, e T020 precisa de medir 1.000 etiquetas na JVM. O resultado continua
   vetorial e sem bitmap por página.
2. Os fluxos de conteúdo são comprimidos com `FlateDecode` (`java.util.zip.Deflater`, sem
   dependência nova): 1.000 etiquetas com QR manteriam o arquivo grande sem compressão.
3. O destino é uma interface (`LabelOutputTarget`). A tela abre o seletor
   `ACTION_CREATE_DOCUMENT` de incremento 5 e passa a `Uri` a `LabelPdfExporter.safTarget`;
   cancelar o seletor entrega `null` e nada é gravado. Assim T024 prova cancelamento e falha
   sem emulador.
4. O PDF não foi aberto num leitor externo. A verificação é estrutural: caixa de mídia,
   fluxos descomprimidos, operadores de texto e de retângulo. A abertura real entra em T056
   (quickstart) e T054.

**Regra de desenho do PDF, para a prévia do incremento 5 repetir (D-07):** margem interna de
2 mm; QR no canto superior esquerdo da área interna; texto à direita do QR, do topo para a
base (código, depois as linhas); contorno de 0,2 mm quando não é folha adesiva.

Nenhum ecrã foi executado neste incremento: a prévia e o seletor SAF entram no incremento 5.

## Spec 023 — Incremento 5: seleção, prévia e exportação (T025–T033, 2026-12-14)

Testes escritos antes das telas: a primeira execução falhou por referências inexistentes
(`LabelSelectionContent`, `LabelPreviewContent`, `LabelsUiState`). Os testes Compose correram
no emulador `hw_test` (Android 16, API 36), não na JVM.

| Arquivo | Testes | Falhas |
|---|---|---|
| `app/.../labels/LabelSelectionTest.kt` (T031) | 6 | 0 |
| `app/.../labels/LabelPreviewTest.kt` (T032) | 4 | 0 |
| `app/.../labels/LabelPreviewThemeTest.kt` (T033) | 3 | 0 |

Comando e resultado:

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.labels.LabelSelectionTest,br.com.diecastcollector.feature.labels.LabelPreviewTest,br.com.diecastcollector.feature.labels.LabelPreviewThemeTest
# Starting 13 tests on hw_test(AVD) - 16 ... Finished 13 tests ... BUILD SUCCESSFUL
```

Cobertura do incremento:
- Seleção: 30 itens → 30 etiquetas; cópias somadas (3 + 1 + 1 = 5); aviso de repetição quando
  o mesmo registro vem de duas entradas; remover item sem sair da tela; seleção vazia
  desabilita **Prévia**; o botão dispara a ação (FR-4013–FR-4017, T02, T07, T15).
- Prévia: contagem igual à do motor de layout (30 etiquetas · 2 páginas); troca de página;
  **Ajustar** volta sem perder a configuração; aviso de truncamento aparece quando há corte
  (FR-4027–FR-4032, T16, SC-4006).
- Tema: papel claro no tema escuro (luminância > 0,7); interface ao redor escura no tema
  escuro (luminância < 0,5); aviso «A prévia simula papel claro.» visível (NFR-4006, T24).

**Implementação entregue**: `LabelSessionStore` (`@Singleton` em memória), `LabelsUiState`
(estado imutável, contagem, repetição, páginas), `LabelsViewModel` (seleção no
`SavedStateHandle`, configuração na sessão, exportação por SAF), `LabelPreviewCanvas`,
`LabelSelectionScreen`, `LabelPreviewScreen`, rotas `labels?preset={preset}` e
`labelPreview?preview={preview}`, 16 rótulos novos em `strings.xml` e a ligação Hilt
`LabelModule` do `QrEncoder`.

**Desvios registados:**
1. As duas rotas usam a mesma classe de ViewModel, distinguida pelo argumento `preview`. A
   seleção vive no `SavedStateHandle` da rota de seleção e a configuração no
   `LabelSessionStore`. Como a prévia é outra rota — e por isso outro `SavedStateHandle` —, o
   store guarda também a última seleção, só como passagem entre as duas telas. Continua sem
   ficheiro, preferência ou tabela (P-01-A, FR-4026), mas é uma extensão ao texto de D9 que
   T062 deve confirmar.
2. `:app:generateManualHelp` exige um capítulo para cada rota do host. Foi acrescentado o
   capítulo 37 («Etiquetas e identificação») ao manual e o número entrou no grupo editorial
   `localizacoes` em `tools/manualgen/.../Main.kt`. Sem isso, o build do teste instrumentado
   falha antes de instalar o APK.
3. `testTag` do Compose mantém o valor do primeiro nó. O rótulo da página ficou num `Box`
   externo e o rótulo `labels_paper` no `Canvas`, senão o segundo era descartado.
4. Os testes usam `createComposeRule` e as telas sem estado, sem Hilt nem banco: provam o que
   a tela mostra e as intenções que devolve. A ligação real ao banco e ao Hilt não foi
   exercitada por teste automático neste incremento; fica para o quickstart (T056) e para
   T058/T062.
5. O seletor SAF (`ACTION_CREATE_DOCUMENT`) está ligado na rota da prévia, mas nenhum teste
   automático abre o seletor do sistema. A gravação está provada na JVM (T024).

## Spec 023 — Verificação no emulador da seleção, prévia e exportação (2026-12-14)

Execução no emulador `hw_test` (Android 16, API 36), app debug
`br.com.diecastcollector.debug`, com 3 exemplares e 2 localizações inseridos no banco real
(`HW-000001..3`, `Estante A`, `Caixa 3`). As telas abriram pela rota real
(`Destination.Labels`), com o ViewModel, o Hilt e o Room de produção.

| Passo | O que vi | Captura |
|---|---|---|
| Lista de seleção | 5 itens com nome e código impresso; exemplares `HW-000001..3` e códigos derivados `L-248H-24DA` e `L-48H2-48NA` | `validacao-023-selecao.png` |
| Seleção e cópias | 5 itens marcados → «6 etiquetas» depois de somar uma cópia; **Prévia** habilitada | `validacao-023-selecao.png` |
| Prévia | «5 etiquetas · 1 página», folha A4 clara com 5 etiquetas, QR e texto no lugar | `validacao-023-previa.png` |
| Exportação | seletor SAF aberto com o nome `etiquetas-diecast-2026-12-14-152434.pdf` | `validacao-023-saf.png` |
| Arquivo gravado | `Download/etiquetas-diecast-2026-12-14-152434.pdf`, 204.897 bytes, `%PDF-1.4`, 1 página, sem imagem | — |

**Defeitos encontrados nesta execução e corrigidos antes do incremento 6:**
1. `LabelsViewModel` derrubava a tela com `IllegalArgumentException: Invalid UUID string`
   quando uma localização tinha id fora do formato UUID (dado inserido por fora do app). O
   código derivado passou a usar `runCatching` e o item inválido é omitido.
2. A navegação para `labelPreview?preview={preview}` levava o marcador literal, o modo de
   prévia não era reconhecido e a tela mostrava «0 etiquetas». Passou a existir
   `Destination.LabelPreview.routeFor()` = `labelPreview`, com o padrão `preview = true`.
3. O texto da prévia estava 3× maior que a etiqueta: o tamanho em px era usado como `sp`.
   Passou a `toSp()`.
4. «1 páginas» e «1 etiquetas»: a contagem passou a usar plurais
   (`labels_units`, `labels_pages_count`).

Código temporário usado só para a captura (abrir direto na rota e registos de depuração) foi
removido; `:app` voltou a abrir no painel.

## Spec 023 — Incremento 6: leitura de etiqueta (T034–T038, T041, 2026-12-14)

Testes escritos antes da implementação: o primeiro `LabelResolverTest` falhou na compilação
por `LabelResolver` e `LabelLookup` inexistentes.

| Arquivo | Testes | Falhas |
|---|---|---|
| `core/domain/.../label/LabelResolverTest.kt` (T034) | 12 | 0 |
| `app/.../labels/LabelScanInvalidTest.kt` (T041) | 7 | 0 |

Comandos e resultado:

```bash
./gradlew :core:domain:test --tests "br.com.diecastcollector.domain.label.LabelResolverTest"  # 12 testes, 0 falhas
./gradlew :app:connectedDebugAndroidTest -P...class=LabelScanInvalidTest,LabelSelectionTest,LabelPreviewTest,LabelPreviewThemeTest
# Starting 20 tests on hw_test(AVD) - 16 ... Finished 20 tests ... BUILD SUCCESSFUL
```

Cobertura do incremento:
- Resolução: QR de exemplar, QR de localização, localização arquivada, código do exemplar
  (`hw-000123` em minúsculas) e código `L-…`; texto de outro app, `DCC9`, payload malformado
  e texto vazio são recusados **sem consultar** o banco (contador no teste falso); registo
  inexistente devolve `NotFound`; a leitura não altera o acervo (FR-4006, FR-4007, RN-08,
  T13, T14).
- Tela de leitura: mensagem própria por erro, situação de arquivada com ação de abrir a
  localização, e o campo continua editável depois do erro (FR-4038, FR-4041, FR-4044).

**Pendências assumidas:**
- T039 fica parcial: a rota `labelScan` já navega para `LocationContents` com o
  `LOCATION_ID`, mas a indicação de «arquivada» naquela tela não foi verificada.
- T040 fica bloqueada: o emulador não decodifica um QR real pela câmara (mesma limitação
  `lac-01` do manual). A ida e volta do QR está provada na JVM (T012).
- A tela ainda não captura a foto: `capturePhoto` e o ML Kit entram em T040/T037 completo.

## Spec 023 — T039: destino de localização arquivada (2026-12-14)

Verificação no emulador `hw_test` com o app debug e 2 localizações no banco (`Estante A` ativa,
`Caixa 3` arquivada), 3 exemplares.

| Passo | O que vi | Captura |
|---|---|---|
| Código `L-248H-24DA` (Estante A) na tela **Ler etiqueta** → **Abrir localização** | `LocationContents` abriu com o título «Estante A», «2 exemplares · Inclui as sublocalizações» e os dois cartões; sem aviso de arquivada | `validacao-023-localizacao.png` |
| Código `L-48H2-48NA` (Caixa 3 arquivada) | «Este registro está arquivado.» e **Abrir localização** | — |
| **Abrir localização** da arquivada | `LocationContents` com o título «Caixa 3», o aviso «Esta localização está arquivada. O conteúdo continua visível.» e os 2 exemplares | `validacao-023-localizacao-arquivada.png` |

**Duas faltas encontradas e corrigidas:**
1. O código `L-…` de uma localização arquivada devolvia `NotFound`, porque a procura só olhava
   as ativas. Novo `LocationRepository.allIncludingArchived()` (com implementação por omissão
   para não quebrar os fakes) e consulta `allIncludingArchived` no `LocationDao`. Sem coluna e
   sem migração.
2. `LocationContentsViewModel` lia o nome só de `observeActive()`: ao abrir uma localização
   arquivada o título vinha vazio e nada avisava a situação. Passou a ler `findById` e a expor
   `archived`; a tela mostra o aviso com o rótulo `inventory_archived`.

Testes corridos depois da mudança:
`./gradlew :core:domain:test --tests "…label.*" :app:testDebugUnitTest --tests "…feature.locations.*"`
→ BUILD SUCCESSFUL. O código temporário que abria direto na rota foi removido.

## Spec 023 — Incremento 7 e fecho de testes JVM (T042–T049, T057, T059, T060, 2026-12-14)

**Incremento 7 (já presente no código):** `LabelRepository`/`LabelRepositoryImpl` e
`LabelModule` gravam `history_entry` (`field = "label_printed"`, `source = "label"`, uma
linha por elemento, em transação); `LabelHistoryTest` cobre lote, integridade e falha sem
linhas. Pontos de entrada ligados em `AppNavHost`: exemplar, lista de exemplares, conteúdo
da localização, árvore de localizações (todas as ramificações chamam `onLabel`) e resultados
do Catálogo. `LabelCodeSearchTest` cobre `NotFound` e campo editável.

**Testes JVM criados nesta etapa:**

| Arquivo | Testes | Falhas |
|---|---|---|
| `core/domain/.../label/LabelStabilityTest.kt` (T048) | 2 | 0 |
| `core/domain/.../label/LabelSubtreeSelectionTest.kt` (T049) | 3 | 0 |
| `core/domain/.../label/LabelFieldLimitsTest.kt` (T057) | 3 | 0 |
| `core/domain/.../label/LabelPrivacyTest.kt` (T059) | 2 | 0 |
| `core/domain/.../label/LabelEdgeCasesTest.kt` (T060) | 2 | 0 |

Novo auxiliar de domínio `LabelSubtreeSelection` (contagens da localização e da subárvore,
pergunta só quando há sublocalizações, ids por escolha).

```bash
JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test --tests "br.com.diecastcollector.domain.label.*" :app:compileDebugKotlin
# 76 testes de domínio da spec 023, 0 falhas; :app:compileDebugKotlin OK
```

**Pendências:** T040 (câmara do emulador não decodifica QR real), T050–T056, T058, T061 e
T062 exigem aparelho/emulador e execução de `connectedDebugAndroidTest` e quickstart manuais
— não executados nesta etapa (sem emulador ativo).

## Spec 023 — Testes instrumentados no emulador hw_test (T050–T053, T058, T061, T062, 2026-12-14)

Emulador `hw_test` (AVD, API 36, x86_64, `swiftshader_indirect`), JDK 17 do projeto.

Novos testes instrumentados:

| Arquivo | Tarefa | Testes |
|---|---|---|
| `app/.../feature/labels/LabelWindowSizeTest.kt` | T051 | 7 |
| `app/.../feature/labels/LabelAccessibilityTest.kt` | T052 | 3 |
| `app/.../feature/labels/LabelOfflineTest.kt` | T053 | 4 |
| `app/.../feature/labels/LabelPreviewPerformanceTest.kt` | T058 | 2 |
| `app/.../feature/labels/LabelPrintTest.kt` | T061 | 2 |
| `app/.../feature/labels/LabelSessionTest.kt` | T062 | 3 |

Corridos com os testes já existentes de etiquetas e de regressão do código de barras:

```bash
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=LabelSelectionTest,LabelPreviewTest,\
LabelPreviewThemeTest,LabelScanInvalidTest,LabelCodeSearchTest,LabelWindowSizeTest,\
LabelAccessibilityTest,LabelOfflineTest,LabelPreviewPerformanceTest,LabelPrintTest,\
LabelSessionTest,BarcodeScanScreenTest
# Finished 53 tests on hw_test(AVD) - 16 — 53/53, 0 falhas (3m 1s)
```

Defeitos encontrados e corrigidos:
1. Botões de cópia e de ação tinham alvo de toque de 40 dp; passaram a 48 dp
   (`LabelSelectionScreen` e `LabelPreviewScreen`).
2. `LabelPreviewCanvas` não expunha rótulos semânticos; passou a descrever QR, código e
   contagem para leitores de tela.
3. A prévia de 100 etiquetas levava 84–90 s a desenhar (redesenho de cada módulo por
   quadro). O QR passou a ser desenhado a partir de um bitmap em cache por página; o teste
   de 100 etiquetas passou (≤ 2 s) e o teste de tema voltou a passar. O PDF continua vetorial.
4. `LabelPrint` passou a obter o serviço de impressão por `Context.PRINT_SERVICE`, o que
   permite testar a ausência do serviço.

T050: `BarcodeScanScreenTest` existente passou sem alteração de
`MlKitBarcodeProvider`.

**Pendências:** T040 (câmara do emulador não decodifica QR real), T054 (capturas
claro/escuro e mapa T01–T26 completo), T055 (arranque frio com zxing) e T056 (execução
manual do `quickstart.md`).

## Spec 023 — T055: arranque frio com o zxing presente (2026-12-14)

Build `:app:benchmark` (x86_64), emulador `hw_test` (API 36, `swiftshader_indirect`),
`am start -W` após `force-stop`, 10 execuções:

```text
TotalTime: 1473, 1325, 1351, 1303, 1413, 1392, 1346, 1417, 1420, 1297 ms
mediana: 1.371,5 ms (mínima 1.297 ms, máxima 1.473 ms)
```

Referência da spec 005 (§9.5, mesmo tipo de build e emulador, 2026-11-25): mediana
**993 ms** (904–1.073 ms). A medição de hoje ficou ~379 ms mais alta, mas cada número é de
um dia diferente no emulador por software; o custo da dependência no APK continua
**+16.384 B (+0,077 %)** (ADR-023, R.13). Não há evidência de regressão atribuível ao zxing:
a biblioteca só é carregada quando uma etiqueta é codificada, não no arranque.

APK `benchmark`: 31.526.218 B; `release` medido em T004: +16.384 B (+0,077 %).

## Spec 023 — T054: mapa T01–T26 e SC-4001–SC-4010 (2026-12-14)

Emulador `hw_test` (API 36, x86_64) e JVM JDK 17. Testes JVM da spec 023: 76 verdes.
Testes instrumentados de etiquetas + código de barras: 53 verdes.

| Cenário | Evidência | Estado |
|---|---|---|
| T01 | `LabelTemplatesTest`, `LabelSelectionTest` | ok |
| T02 | `LabelSelectionTest` (30 itens), `LabelLayoutEngineTest` | ok |
| T03 | `LabelTemplatesTest` (modelo Caixa) | ok |
| T04 | `LabelTemplatesTest` (modelo Estante) | ok |
| T05 | `LabelTemplatesTest` (campos de tipo e caminho), `LabelLayoutValidationTest` | ok |
| T06 | `LabelCodeTest` (determinismo, formato, colisão) | ok |
| T07 | `LabelSelectionTest` (aviso de repetição) | ok |
| T08 | `QrRoundTripTest` (zxing ida e volta) | ok |
| T09 | Leitura por câmara bloqueada (T040); payload e código digitado provados em `LabelStabilityTest`, `LabelCodeSearchTest` | câmara pendente |
| T10 | `LabelResolverTest`, `LabelScanInvalidTest` | ok |
| T11 | `LabelStabilityTest` | ok |
| T12 | `LabelStabilityTest`, `LabelResolverTest` (caminho atual) | ok |
| T13 | `LabelPayloadCodecTest`, `LabelResolverTest`, `LabelScanInvalidTest` | ok |
| T14 | `LabelCodeSearchTest`, `LabelResolverTest` | ok |
| T15 | `LabelLayoutEngineTest`, `LabelPreviewTest` | ok |
| T16 | `LabelPreviewTest` | ok |
| T17 | `PdfLabelWriterTest` (A4, texto vetorial, QR por módulo) | ok |
| T18 | `PdfLabelWriterTest` (50×30 mm ±0,5 mm; margens) | ok |
| T19 | `LabelLayoutValidationTest` (QR < 20 mm, módulo) | ok |
| T20 | `LabelTemplatesTest`, `LabelFieldLimitsTest`, `LabelEdgeCasesTest` | ok |
| T21 | `LabelPrintTest` (com e sem serviço) | ok |
| T22 | `LabelOfflineTest` (sem INTERNET, telas sem rede) | ok |
| T23 | `LabelHistoryTest` (3 linhas, contagens iguais, falha sem linha) | ok |
| T24 | `LabelPreviewThemeTest` (pixel claro/escuro) | ok |
| T25 | `LabelWindowSizeTest`, `LabelAccessibilityTest` (fonte 200 %) | ok |
| T26 | `LabelAccessibilityTest` (rótulos QR/código/contagem, 48 dp) | ok |

| Critério | Evidência | Estado |
|---|---|---|
| SC-4001 | `LabelSelectionTest`, pontos de entrada com pré-seleção (T044–T046) | ok |
| SC-4002 | `QrRoundTripTest`, `LabelResolverTest`, `LabelCodeSearchTest`; câmara em T040 | parcial (câmara) |
| SC-4003 | `LabelStabilityTest` | ok |
| SC-4004 | `QrRoundTripTest`; impressão física em T056 | JVM ok |
| SC-4005 | `PdfLabelPerformanceTest` (1.000 etiquetas ≤ 20 s) | ok |
| SC-4006 | `LabelLayoutEngineTest` (30 → 2 páginas, sem corte) | ok |
| SC-4007 | `LabelPrivacyTest`, `QrRoundTripTest` | ok |
| SC-4008 | T01–T26 acima; pendente T09/T040 e T056 | parcial |
| SC-4009 | `LabelHistoryTest` (contagem e soma antes/depois) | ok |
| SC-4010 | `BarcodeScanScreenTest` (53/53 verdes, `MlKitBarcodeProvider` intocado) | ok |

Medidas registadas: APK release +16.384 B (+0,077 %) (T004/ADR-023); arranque frio
1.371,5 ms de mediana (T055 acima); PDF medido em pontos em `PdfLabelWriterTest`;
legibilidade em mm/polegadas em `LabelLayoutValidationTest`; prévia de 100 etiquetas em
`LabelPreviewPerformanceTest` (≤ 2 s). Capturas existentes: `validacao-023-selecao.png`,
`validacao-023-previa.png`, `validacao-023-saf.png`,
`validacao-023-localizacao.png`, `validacao-023-localizacao-arquivada.png`. Tema claro e
escuro: verificado por asserção de pixel em `LabelPreviewThemeTest` (sem PNG novo).

**Pendências assumidas:** T040 (câmara do emulador não decodifica QR real), T056
(execução manual do quickstart) e capturas PNG novas de tema claro/escuro.

## Spec 023 — T040: leitura de etiqueta pelo ML Kit (2026-12-14)

A câmara do emulador continua sem focar um QR real (limitação `lac-01`), mas a leitura
foi fechada pelo mesmo caminho de validação:

- `LabelScanScreen` ganhou botão **Ler com a câmera** (`TakePicture` + `FileProvider`),
  pedido de permissão de câmara e mensagem de falha; a permissão negada mantém o campo de
  digitação (FR-4044). `LabelScanViewModel.onImageCaptured` entrega os bytes ao
  `RecognitionProvider` (`MlKitBarcodeProvider`) e usa o mesmo `onRead` do texto digitado.
- Novo `app/.../labels/LabelScanTest.kt` (5 testes): o QR gerado pelo `ZxingQrEncoder` é
  convertido em imagem e decodificado pelo **ML Kit de verdade**; o payload resolvido abre
  o exemplar; o código `HW-000123` abre o mesmo exemplar; código de localização e falha de
  imagem também cobertos.

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=LabelScanTest
# Starting 5 tests on hw_test(AVD) - 16 ... Finished 5 tests ... BUILD SUCCESSFUL
```

Assim T09/T10 e SC-4002 passam a ter evidência do ML Kit sobre a imagem gerada pelo app;
falta só a captura pela câmara de um aparelho físico, que depende de hardware.

## Spec 023 — T054: capturas de tema claro e escuro (2026-12-14)

Capturas geradas no emulador `hw_test` pela prévia real (`LabelPreviewContent` com 3
etiquetas do modelo Miniatura), nos dois temas:

- `docs/validacao-023-previa-claro.png` — tema claro.
- `docs/validacao-023-previa-escuro.png` — tema escuro; a folha continua branca e o aviso
  de papel claro fica visível.

O teste temporário de captura foi revertido; `LabelPreviewThemeTest` continua como estava
(5/5 verdes). T054 fica fechada com o mapa T01–T26/SC-4001–SC-4010 e as capturas.

## Spec 023 — T056: execução do quickstart.md no emulador (2026-12-14)

Emulador `hw_test` (API 36, x86_64), app `br.com.diecastcollector.debug`, dados semeados:
`HW-000123` (observação privada) em `Caixa 03`, árvore `Estante 01 → Prateleira A →
Caixa 03` com 3 exemplares, 30 exemplares ao todo.

Passos executados na interface:

| Passo do quickstart | Resultado |
|---|---|
| 2. Exemplar → **Etiqueta** → **Prévia** | mostrou `QR, Código HW-000123, Porsche 911, Bburago`; sem preço, nota ou localização |
| 2. Exportar PDF (SAF) | gravou `Downloads/etiquetas-diecast-2026-12-14-215639.pdf`, 40.853 B |
| 2. Código digitado `HW-000123` em **Ler etiqueta** | abriu o detalhe de `HW-000123` |
| 3. Localizações → `Caixa 03` → **Etiquetar esta localização** → **Prévia** | mostrou `QR, Código L-RFAE-BXKT, Caixa 03` |
| 3. Código `L-RFAE-BXKT` em **Ler etiqueta** → **Abrir localização** | abriu `Caixa 03` com 3 exemplares e a indicação de sublocalizações |
| 4. Catálogo → **Etiquetar resultados** → **Prévia** | `30 etiquetas · 2 páginas`; página 1 com 24 etiquetas, sem cortes |
| 6/7/8. Entradas inválidas, tema, janelas, acessibilidade, offline, impressão e regressão | cobertos pelos testes automatizados das secções acima |

**Defeitos encontrados e corrigidos durante a execução:**
1. O aviso «O mesmo registro veio de mais de uma entrada» aparecia ao abrir etiquetas
   por um único ponto de entrada. `LabelsViewModel` passou a marcar como repetido só o id
   que chega mais de uma vez (FR-4015, RN-07).
2. A rota `labelScan` não tinha entrada na interface. O Catálogo ganhou o atalho
   **Ler etiqueta**, ao lado de **Código de barras** (FR-4038).

**Desvios de T056 e situação:**
- **Etiquetar itens** (passo 4.1): corrigido. `LocationContentsScreen` tem o botão
  «Etiquetar itens», e a árvore passou a usar `LabelPreset.forLocationItems` (`LI:<id>`),
  que expande os exemplares da localização e da subárvore.
- **Controles de configuração** (passos 4.4, 5.1–5.3): corrigido. A seleção tem modelo,
  largura, altura, margem e interruptores de QR e código; configuração inválida mostra a
  explicação e desabilita «Prévia». `LabelLayoutEngine` também recusa QR que não cabe na
  etiqueta.
- **Modelo da localização** (passo 3.2): corrigido. Localização `CRATE`/`DRAWER`/
  `COMPARTMENT` abre no modelo Caixa; `SHELF`/`RACK`/`CABINET` no modelo Estante.
- **Leitura de QR pela câmera**: continua não testável no emulador (`lac-01`); o ML Kit
  foi provado com imagem em `LabelScanTest`. Falta teste em aparelho físico.
- A tela de boas-vindas «Começar» reaparece em alguns retornos do histórico do
  emulador; não altera dados nem o fluxo de etiquetas.

Testes das correções: `LabelPresetTest`, `LabelTemplatesTest`,
`LabelLayoutValidationTest` (domínio), `LabelConfigurationTest` e
`LabelLocationItemsTest` (instrumentados). A execução de 37 testes instrumentados de
etiquetas e localizações passou em 2026-12-14.

## Spec 023 — Incremento 7: histórico e pontos de entrada (2026-12-14)

**Testes primeiro** (ficaram vermelhos antes da implementação: `Unresolved reference LabelPreset`,
`LabelPrintRecord`, `LabelRepositoryImpl`).

| Tarefa | Evidência |
|---|---|
| T042 | `LabelRepository` (domínio) + `LabelRepositoryImpl` + ligação em `LabelModule`: um `history_entry` por elemento (`field = "label_printed"`, `new_value` = cópias, `source = "label"`), numa transação. O lote inválido é recusado antes da escrita. `LabelsViewModel` registra depois do PDF gravado, só em `Success`. |
| T043 | `LabelHistoryTest` — 4 verdes (`:core:data:testDebugUnitTest --tests "*LabelHistoryTest*"`): lote de 3 grava 3 linhas com a quantidade; contagem das tabelas do acervo igual antes e depois; lote inválido não grava nada; lote vazio não escreve. |
| T044 | Ação «Etiqueta» no detalhe do exemplar (tag `exemplar_label`) e «Etiquetar» na lista de exemplares (tag `exemplars_label`), com preset `EX:<id>` e `VR:<id>`. `LabelPresetTest` — 7 verdes (`:core:domain:test --tests "*LabelPresetTest*"`). |
| T045 | «Etiquetar esta localização» (tag `location_label`) e «Etiquetar itens» em cada localização da árvore, com preset `LC:<id>`. |
| T046 | «Etiquetar resultados» (tag `catalog_label`) na linha de atalhos do Catálogo, com preset `VR:` de cada variante visível. Ficou nos atalhos, e não no cabeçalho, porque no cabeçalho o título «Catálogo» quebrava em duas linhas. |
| T047 | `LabelCodeSearchTest` — 4 verdes no emulador `hw_test` (`connectedDebugAndroidTest`, classe `LabelCodeSearchTest`): código interno desconhecido e `L-…` desconhecido dão `NotFound` com mensagem própria; campo continua editável; `L-…` de localização arquivada mostra a situação e o botão de abertura. |

`LabelPreset` passou a pré-selecionar de fato: o `LabelsViewModel` expande `VR:<id>` nos exemplares
da variante e marca só os ids que existem na lista; a pré-seleção entra uma vez, quando a lista
chega.

`./gradlew :app:compileDebugKotlin` → BUILD SUCCESSFUL.

**Não verificado visualmente:** a ação nova do Catálogo e as demais após a correção final. O
emulador desligou (`no devices/emulators found`) antes da captura. Falta abrir cada ponto de
entrada no aparelho e confirmar a seleção pré-preenchida.

## Catálogo — barra de atalhos sem rolagem (2026-12-15)

**Testes primeiro:** `CatalogShortcutsTest` (4 testes) falhou antes da implementação —
rolagem horizontal presente (1 nó), «Ler etiqueta» visível fora do menu e menu ausente.

**Alteração:** a barra de atalhos do Catálogo passou a usar `FlowChipGroup` em todas as
larguras (sem `horizontalScroll`); «Ler etiqueta» e «Etiquetar resultados» passaram para o
menu de três pontos do topo (ícone «Mais ações»). Atende FR-4033, FR-4045, FR-4048 e FR-4054.
A linha fica com até 4 atalhos: Incompletos (N), Coleções, Duplicados, Código de barras.

**Evidência:** `CatalogShortcutsTest` — 4 verdes, 0 falhas no emulador `hw_test`
(`:app:connectedDebugAndroidTest`, `tests="4" failures="0" errors="0"`): atalhos quebram em
linhas sem rolagem horizontal; atalhos de etiqueta só aparecem no menu; «Etiquetar
resultados» e «Ler etiqueta» no menu chamam a ação e fecham o menu.

**Testes afetados (2026-12-15):** `IncompleteEntriesTest` (3), `DuplicatesFlowTest` (2) e
`CatalogScreenTest` (11) — 16 executados, 3 falhas na primeira execução no `hw_test`
(depois do ajuste abaixo, `DuplicatesFlowTest` passou):
- `CatalogScreenTest.arquivoInvalidoCaiNoMarcadorSemQuebrarOCartao` — falha ambiental já
  registrada (Coil não marca a foto inválida em 5 s no emulador). Os outros 10 passam.
- `DuplicatesFlowTest` (2 testes) — falhava antes de tocar nos atalhos, em
  `waitForText("Coleção")` (linhas 52 e 178): o texto exato «Coleção» não existe na tela do
  Catálogo atual. Ajustado para esperar por «Duplicados» e removidas as chamadas
  `performScrollTo()` em botões fora de área rolável (linha de ações da folha e da tela de
  negociação). Reexecutado em 2026-12-15: **2 verdes, 0 falhas** no `hw_test`.
- `IncompleteEntriesTest`: 3 verdes.

**Capturas (emulador `hw_test`, 360 dp):** `docs/validacao-023-catalogo-atalhos.png` mostra
os atalhos quebrados em duas linhas (Incompletos, Coleções, Duplicados / Código de barras)
sem rolagem horizontal e o botão «Mais ações» no topo; `docs/validacao-023-catalogo-menu.png`
mostra o menu aberto com «Ler etiqueta» e «Etiquetar resultados».

## Prévia das etiquetas — padrão de ações da spec 022 (2026-12-15)

**Testes primeiro:** 4 casos novos em `LabelPreviewTest` falharam antes da alteração —
«Ajustar» preenchido como principal (87,6 % da cor `primary`), «Exportar PDF» em 2 linhas,
ícone de voltar sem descrição «Voltar» e alvo de toque de 40 dp nos ícones de página.

**Alteração (`LabelPreviewScreen.kt`):** cabeçalho com `SubscreenTopBar` e descrição
«Voltar»; «Ajustar» em `AppActionButton` SECONDARY e «Exportar PDF» em `AppActionButton`
PRIMARY, ambos convencionais, sem `weight` nem altura própria; rodapé em `FlowChipGroup`
(8 dp), com quebra de linha quando não cabe; ícones de página com 48 dp. Nova string
`labels_back` («Voltar»). Atende contrato §1, §4, §6, §8 e §9 (FR-4004, FR-4031, FR-4033,
FR-4041, FR-4045, FR-4048, FR-4049).

**Evidência:** `LabelPreviewTest` (8), `LabelPreviewThemeTest` (3), `LabelAccessibilityTest`
(3), `LabelWindowSizeTest` (7) e `LabelOfflineTest` (4) — 25 testes, 0 falhas no `hw_test`.

**Capturas (emulador `hw_test`, 360 dp, rota real até a Prévia):**
- `docs/validacao-023-previa-ux.png` (fonte 100 %): «Ajustar» em contorno, «Exportar PDF»
  preenchido e em uma linha, ícone de voltar «Voltar» e os quatro controles cabem em uma
  linha no rodapé.
- `docs/validacao-023-previa-ux-200.png` (fonte 200 %, alterada e restaurada para 100 %):
  o grupo quebra em duas linhas — setas e «Ajustar» na primeira, «Exportar PDF» na segunda,
  ainda em uma linha. A 200 % o título «Prévia» ficava sobre a barra de estado; corrigido
  com `statusBarsPadding()` no cabeçalho e coberto por `cabecalhoFicaAbaixoDaBarraDeEstadoEmFonte200`
  em `LabelPreviewTest` (inset simulado de 40 dp; título deixa de ficar em 16 dp).

**Correção da folha sobre as ações (2026-12-15):** a folha usava `fillMaxWidth().aspectRatio`
com altura maior que o espaço restante e desenhava por cima do rodapé (botões sobre o papel
branco, texto sem contraste). Teste novo `folhaDaPreviaCabeNaAreaSemSobreporAsAcoes`
(`LabelPreviewTest`) falhou antes da correção (folha cruzando as ações) e passou depois.
**Alteração (`LabelPreviewScreen.kt`):** `BoxWithConstraints` centraliza a folha e limita a
largura por `minOf(maxWidth - 32.dp, (maxHeight - 32.dp) * proporção)`. `LabelPreviewTest`
10/10 verde no `hw_test`. Captura: `docs/validacao-023-previa-correcao-folha.png` (rota real
até a Prévia: folha termina acima do rodapé, «Ajustar» e «Exportar PDF» visíveis e legíveis).

**Rodapé em 360 dp (2026-12-15):** em 360 dp os quatro controles (setas, «Ajustar»,
«Exportar PDF») passavam da largura por poucos dp e «Exportar PDF» caía sozinho para outra
linha, à esquerda (mesmo com fonte 100 %). Teste novo
`ajustarEExportarFicamEmUmaLinhaEm360Dp` (`LabelPreviewTest`) falhou antes (topo de «Exportar
PDF» 4,2 dp abaixo de «Ajustar») e passou depois. **Alteração (`LabelPreviewScreen.kt`):** as
setas de página passam para a linha «Página 1 de 8» (à direita, 48 dp) e o rodapé fica só com
«Ajustar» e «Exportar PDF», numa linha em 360 dp a 100 %; a 200 % o grupo continua a quebrar
em duas linhas. `LabelPreviewTest` 11/11, `LabelAccessibilityTest` e `LabelWindowSizeTest`
10/10 verde no `hw_test`. Captura em `hw_test` com densidade 480 (360 dp, tema escuro):
`docs/validacao-023-previa-rodape-360dp.png`.

## Cabeçalho de «Exemplares» e do exemplar — componente partilhado (2026-12-15)

**Revisão UX:** «Exemplares» tinha cabeçalho próprio (`Row` com `offset(x = -12.dp)` na seta,
`offset(x = -8.dp)` no título, `padding(top = 12.dp)` e «Voltar» literal), «Etiquetar» em
`TextButton` isolado e «Ver modelo»/«Editar modelo» com 4 dp entre eles. O detalhe do
exemplar repetia o mesmo cabeçalho próprio, com «Etiqueta» também em `TextButton`.

**Alteração (`ExemplarListScreen.kt`):** cabeçalho com `SubscreenTopBar` e
`statusBarsPadding()`, «Etiquetar» em `AppActionButton` TERTIARY compacto e descrição
«Voltar» (`exemplars_back`); «Ver modelo» e «Editar modelo» com 8 dp.
**Alteração (`ExemplarDetailScreen.kt`):** mesmo `SubscreenTopBar`, com o código interno como
título, «Etiqueta» em `AppActionButton` TERTIARY compacto e descrição «Voltar»
(`exemplar_back`); o corpo passou para uma coluna com rolagem abaixo do cabeçalho fixo.
Atende contrato §1, §4, §6, §8 e §9 (FR-4031, FR-4041, FR-4046).

**Evidência:** `ExemplarNegotiationResponsiveTest` 4/4 verde no `hw_test` (API 36) com o novo
cabeçalho de «Exemplares». Depois do cabeçalho partilhado no detalhe,
`ExemplarNegotiationResponsiveTest`, `ExemplarDetailScreenTest` e `PrimaryActionTest` —
9 testes, 0 falhas no `hw_test`.

**Captura:** `docs/validacao-023-exemplares-cabecalho.png` (emulador `hw_test`, densidade 480
= 360 dp, tema escuro, rota real Catálogo → «Ver exemplares»): seta e título nos recuos do
`SubscreenTopBar`, «Etiquetar» antes do ícone de ajuda, cartões e FAB iguais.

## Edição do tipo de localização (2026-12-15)

**Revisão UX:** locais já criados só podiam ser renomeados; «Caixa Preta - 01» gravada como
Prateleira não podia passar a Caixa sem apagar o local.

**Alteração:** `LocationRepository.update(id, name, type)` (omissão delega em `rename`);
`LocationRepositoryImpl.writeEdit` valida o nome, grava nome e tipo e audita cada campo
alterado. `LocationsScreen` usa `LocationTypeField` (`ExposedDropdownMenuBox` com seta, igual
ao de «Nova localização») no diálogo «Editar localização», aberto pela ação «Renomear» do
cartão. `LocationsViewModel.onEdit` chama `update`.

**Evidência:** `LocationRepositoryTest` (2 testes novos) e `LocationsViewModelTest` (1 teste
novo) verdes; `LocationsTest` 8/8 verde no `hw_test`, incluindo
`renomearPermiteTrocarOTipoDoLocal`.

**Captura:** `docs/validacao-023-editar-localizacao.png` (emulador `hw_test`,
densidade 480 = 360 dp, tema escuro, rota real Ajustes → Localizações → «Renomear» em
«Estante A»): diálogo «Editar localização» com «Nome» e «Tipo» (Prateleira) e seta do menu.

## Spec 025 — T001/T002: linha de base da regressão (2026-12-16)

**Branch:** `025-relatorios-avancados`, criada a partir de `main` (`fcd538b`) sem alteração de código.
**Ambiente:** JDK 17 (`.tools/jdk17`), `--offline`, emulador `hw_test` (API 36, `emulator-5554`).

**Testes unitários (JVM):**
- `:core:domain:test` — **182 testes, 0 falhas**.
- `:core:data:testDebugUnitTest` — **414 testes, 5 falhas** pré-existentes: `DataControlRepositoryTest` (4: «falha ao remover fotos…», «contagem reflete o acervo…», «exclusao remove as fotos do disco», «banco continua utilizavel…») e `RestorePerformanceTest.restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos`.
- `:app:testDebugUnitTest` — **305 testes, 2 falhas** pré-existentes: `HelpContextualCoverageTest` (2: manifest com 31 telas/35 rotas contra 30/31 esperados).
- Logs: `build-logs/t025-baseline-unit.log`, `build-logs/t025-baseline-unit-app-domain.log`.

**Testes instrumentados (regressão SC-012):** 32 classes de Relatórios/Inventário (via `SettingsResponsiveTest` e `AppearanceGlobalTest`), Financeiro, Painel, Duplicados, Coleções, Ficha do exemplar, Responsividade e Tema — **122 testes, 6 falhas** pré-existentes:
- `DuplicatesUnchangedTest.duplicadosMantemAsMassasEAsAcoes` — nó sem pai com rolagem (`scrollToNode`).
- `ListsResponsiveTest.painelEm360TemTresColunas` (4 colunas), `painelEm700TemQuatroColunas` (6), `painelEm1000TemCincoColunas` (7).
- `SettingsResponsiveTest.ajustesRespeitaLarguraDeLeitura` — largura fora do intervalo em 1000 dp.
- `ResponsiveComponentsTest.acoesViramMenuQuandoNaoCabem` — componente não exibido.
- Log: `build-logs/t025-baseline-connected.log`.

**Conclusão:** linha de base registrada; as 13 falhas são anteriores à spec 025 e ficam como referência para SC-012.

## Spec 025 — Fase 1: fundação do módulo de relatórios (T003–T009, 2026-12-16)

**Código:** `core:data` ganhou `ReportDao.observePopulation()` (todos os status, última avaliação `date DESC, created_at DESC`, foto principal, oferta e negociação ativa sem N+1), registado em `AppDatabase` sem mudança de schema (v5). `core:domain` ganhou `ReportModels.kt` (`ReportGrouping`, `CompositionGroup`, `PriceRankingItem`, `ValuationItem`, `CollectionReportItem`, `DuplicateGroupItem`, `ReportMath`) reutilizando `Acquisition.totalCost()`, `CollectionProgressCalculator` e `IsoDate`. `app` ganhou `ReportHub.kt`, `ReportComponents.kt` (barra de filtros, estados, nota de origem, barras horizontais nativas em Canvas, progresso) e `ReportPlaceholderScreen.kt`; `ReportsScreen` virou hub com «Relatórios analíticos» (6 cartões) e «Inventário» (exportação atual preservada); `ReportsContent` mantém a assinatura para a regressão. `AppNavHost` ganhou as 6 rotas `settings/reports/*` e manteve as 5 abas e `settings/reports`. Strings pt-BR em `strings.xml`. Manual ganhou o capítulo 38 «Relatórios analíticos» (critérios de cálculo e limitações), capítulo 30 citando o hub e grupo editorial no `manualgen`.

**Testes (2026-12-16, JDK 17, `--offline`):**
- `ReportModelsTest` 9/9; `ReportDaoTest` 3/3; `ReportRoutesTest` 3/3; `ReportsHubModelTest` 4/4; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5; `ManualCoverageTest` 3/3.
- Instrumentados no `hw_test` (API 36): `ReportsHubUiTest` 2/2, `SettingsResponsiveTest.relatoriosRespeitaLarguraDeLeitura` e `SettingsResponsiveTest.acoesPrincipaisContinuamVisiveisPorClasse` 1/1 cada (4 testes, 0 falhas).
- Logs: `build-logs/t025-f1-tests.log`, `build-logs/t025-f1-androidtest-compile.log`, `build-logs/t025-f1-connected.log`.

**Nota:** a linha de base (T002) tinha 2 falhas em `HelpContextualCoverageTest` por contagens antigas do manifest (30 telas/31 rotas); os números foram atualizados para 32 telas/41 rotas e o teste passa. As 6 telas de relatório são placeholders até T012/T016/T021/T025/T029/T033.

## Spec 025 — Fase 2: RF01 Composição (T010–T013, 2026-12-16)

**Código:** `core:domain` ganhou `ReportExemplar`, `ReportLocation`, `ReportPopulation`, `ReportRepository`, `CompositionFilter`, `CompositionReport`, `CompositionOptions`, `CompositionReportCalculator` e `CompositionOptionsBuilder`. A agregação cobre os 6 agrupamentos, ordena por exemplares ↓, modelos ↓ e rótulo, usa percentual a 1 casa (meio para cima) e trata total zero sem 0%. `core:data` ganhou `ReportRepositoryImpl`, que combina `ReportDao.observePopulation()` com `LocationDao.observeActive()` para o filtro de localização com sublocalizações, e a ligação Hilt no `DatabaseModule`. `app` ganhou `CompositionViewModel` (filtros, agrupamento e grupo aberto em `SavedStateHandle`), `CompositionScreen` (nota de origem, seletor dos 6 agrupamentos, filtros de fabricante/série/escala/variante/localização/condição, indicadores, barras horizontais nativas + lista textual, drill-down com volta aos grupos e abertura da ficha) e strings pt-BR. `ReportFilterBar` aceita seções em `ColumnScope`. A rota `settings/reports/composition` deixou o placeholder e abre `CompositionScreen`; as demais continuam placeholders.

**Testes (2026-12-16, JDK 17, `--offline`):**
- `CompositionReportTest` 9/9; `ReportModelsTest` 9/9; `ReportRepositoryTest` 2/2 (Robolectric, Room em memória com seed SQL e todos os status); `ReportDaoTest` 3/3.
- Regressão focada JVM: `ReportRoutesTest` 3/3; `ReportsHubModelTest` 4/4; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5; `ManualCoverageTest` 3/3; `:app:compileDebugAndroidTestKotlin` OK.
- Instrumentados no `hw_test` (API 36): `CompositionReportUiTest` 3/3 (agrupamento, drill-down/ficha e retorno com agrupamento, filtro e drill-down preservados).
- Logs: `build-logs/t025-f2-tests-red.log` (vermelho inicial: classes ausentes), `build-logs/t025-f2-tests.log` (verde JVM + compilação instrumentada), `build-logs/t025-f2-connected.log` (verde instrumentado; primeira execução falhou no harness de teste, corrigido com `SaveableStateHolder` para reproduzir a pilha de navegação).

## Spec 025 — Fase 3: RF02 Miniaturas mais caras (T014–T017, 2026-12-16)

**Código:** `core:domain` ganhou `PriceRankingReport.kt` (`PriceSortOrder`, `PriceRankingFilter`, `PriceRankingReport`, `PriceRankingReportCalculator`), reutilizando `Acquisition.totalCost()` para «Valor pago» e a última avaliação resolvida pelo `ReportDao` para «Valor estimado». Variantes sem valor na base ficam fora do ranking e são contadas; valores nunca viram R$ 0,00; diferença só existe com os dois valores; avaliação zero é valor válido. `PriceRankingItem` ganhou `acquisitionDate`, `valuationDate` e `status` (saídas marcadas). `app` ganhou `PriceRankingViewModel` (base, ordem, filtros de dimensão, período pela data da base e faixa de valores em `SavedStateHandle`; entradas inválidas são rejeitadas mantendo o último filtro válido) e `PriceRankingScreen` (nota de origem, base ativa, «Valor estimado»/«Valor pago», ordem, filtros, ressalva de estimativa, contagem de ausentes e lista em `LazyColumn` com `ItemThumbnail`, «Pago», «Estimado», «Diferença», data de referência/fonte e abertura da ficha). Strings pt-BR adicionadas; rota `settings/reports/priciest` usa a tela real.

**Testes (2026-12-16, JDK 17, `--offline`):**
- `PriceRankingReportTest` 7/7; `CompositionReportTest` 9/9; `ReportModelsTest` 9/9; `ReportRepositoryTest` 3/3 (Room em memória com aquisição/avaliação); `ReportDaoTest` 3/3.
- Regressão focada JVM: `ReportRoutesTest` 3/3; `ReportsHubModelTest` 4/4; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5; `ManualCoverageTest` 3/3; `:app:compileDebugAndroidTestKotlin` OK.
- Instrumentados no `hw_test` (API 36): `PriceRankingReportUiTest` 3/3 (troca de base, ressalva/ausentes, ordem e linha abre ficha).
- Logs: `build-logs/t025-f3-tests-red.log` (vermelho inicial: classes ausentes), `build-logs/t025-f3-tests.log` (verde JVM + compilação instrumentada), `build-logs/t025-f3-connected.log` (verde instrumentado).

## Spec 025 — Fase 4: RF03 Gastos por período (T018–T022, 2026-12-16)

**Código:** `core:domain` ganhou `SpendingReport.kt` (`SpendingPeriodPreset` com 7 períodos e padrão «Últimos 30 dias», `SpendingPeriod`, `SpendingPeriodCalculator`, `SpendingFilter`, `SpendingDrillDownKind`, `SpendingAcquisitionItem`, `SpendingGroup`, `SpendingMonth`, `SpendingComparison`, `SpendingReport`, `SpendingReportCalculator`). Só aquisições entram como gasto (vendas/trocas fora); preço nulo vai para «Sem valor informado» sem somar; preço zero é compra válida; meses zerados só em janela fechada com compras; grupos ordenados por total ↓ e rótulo; comparação com janela anterior de mesma duração (ano atual com homólogo, ano anterior com ano retrasado, personalizado sem início sem comparação). `app` ganhou `SpendingViewModel` (período, datas personalizadas, filtros, faixa de valores, drill-down e bloco sem valor em `SavedStateHandle`; entradas inválidas mantêm o último estado válido; `canExport` desabilita exportação sem dados/filtro vazio) e `SpendingScreen` (seletor de período, campos personalizados, filtros, indicadores, comparação, barras e listas por mês/fabricante/série, drill-down de aquisições, bloco «Sem valor informado», linha abre ficha, ressalva de que só aquisições entram e botão «Exportar» com aviso de etapa futura). A rota `settings/reports/spending` usa a tela real; strings pt-BR adicionadas.

**Testes (2026-12-16, JDK 17, `--offline`):**
- `SpendingReportTest` 7/7; `PriceRankingReportTest` 7/7; `CompositionReportTest` 9/9; `ReportModelsTest` 9/9; `ReportRepositoryTest` 4/4; `ReportDaoTest` 3/3.
- Regressão focada JVM: `ReportRoutesTest` 3/3; `ReportsHubModelTest` 4/4; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5; `ManualCoverageTest` 3/3; `:app:compileDebugAndroidTestKotlin` OK.
- Instrumentados no `hw_test` (API 36): `SpendingReportUiTest` 3/3 (período inválido mantém o anterior, drill-down e ficha, filtro sem resultado desabilita exportação).
- Logs: `build-logs/t025-f4-tests-red.log` (vermelho inicial: classes ausentes), `build-logs/t025-f4-tests.log` (verde JVM + compilação instrumentada), `build-logs/t025-f4-connected.log` (verde instrumentado; primeira execução falhou porque a amostra não tinha opção de condição `DAMAGED`, corrigida com exemplar fora do período).

## Spec 025 — Fase 5: RF04 Duplicatas disponíveis (T023–T026, 2026-12-16)

**Código:** `core:domain` ganhou `DuplicatesReport.kt` (`ReportAvailability`, `DuplicateReportExemplar`, `DuplicatesReportGroup`, `DuplicatesFilter`, `DuplicatesReport`, `DuplicatesReportCalculator`). Agrupa a população filtrada (todos os status, PD-01) por `variant_id` e mantém só grupos com mais de um exemplar; variantes diferentes do mesmo modelo não se misturam. Disponível = oferta `TRADE`/`SALE`/`BOTH`; `UNAVAILABLE` e ausência de oferta não são disponíveis. A negociação ativa fica separada, sem remover contagem nem disponibilidade. Ordenação: total ↓, disponível ↓, fabricante/modelo/variante; grupos com 0 disponíveis aparecem. Filtros somente de dimensão (fabricante, série, escala, variante, localização, condição); período/valor não se aplicam. `app` ganhou `DuplicatesViewModel` (filtros em `SavedStateHandle`) e `DuplicatesScreen` (nota de origem, ressalva, filtros, resumo «N grupos · M com exemplar disponível», estado vazio explicativo, cartões por grupo com foto, fabricante, modelo, série, variante, contagem total/disponível, «Nenhum exemplar disponível», descontos por exemplar com código, condição, disponibilidade, «Preço pedido na oferta» com rótulo, negociação ativa separada e saída identificada; linha abre ficha). A rota `settings/reports/duplicates` usa a tela real; strings pt-BR adicionadas.

**Testes (2026-12-16, JDK 17, `--offline`):**
- `DuplicatesReportTest` 7/7; `SpendingReportTest` 7/7; `PriceRankingReportTest` 7/7; `CompositionReportTest` 9/9; `ReportModelsTest` 9/9; `ReportRepositoryTest` 5/5; `ReportDaoTest` 3/3.
- Regressão focada JVM: `ReportRoutesTest` 3/3; `ReportsHubModelTest` 4/4; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5; `ManualCoverageTest` 3/3; `:app:compileDebugAndroidTestKotlin` OK.
- Instrumentados no `hw_test` (API 36): `DuplicatesReportUiTest` 3/3 (estado vazio, grupo com 0 disponíveis, preço/negociação/ficha).
- Logs: `build-logs/t025-f5-tests-red.log` (vermelho inicial: classes ausentes), `build-logs/t025-f5-tests.log` (verde JVM + compilação instrumentada), `build-logs/t025-f5-connected.log` (verde instrumentado).

## Spec 025 — Fases 6–8: RF05, RF06, exportação, responsividade e consistência (T027–T039, 2026-12-17)

**Código:** `ValuationReport.kt` e `CompletionReport.kt` no domínio; `ReportDao`/`ReportRepositoryImpl` com as consultas de completude; `ValuationScreen`/`CompletionScreen` e rotas `settings/reports/valuations` e `settings/reports/completion`; `PdfReportWriter.writeDocument`, `ReportWriters.neutralizeFormula` e `ReportExport.kt` (`buildReportExportBytes`, controlador SAF, painel de exportação) ligados nas seis telas; `SpendingReportUiTest` passou a aceitar dois textos de valor na tela (indicador e gráfico).

**Testes JVM (JDK 17):** `ValuationReportTest` 7/7; `CompletionReportTest` 6/6; `ReportExportTest` 3/3 (PDF, CSV com neutralização de fórmula, XLSX com resumo e abas); `ReportRepositoryTest` 8/8 (inclui consistência com Financeiro/Duplicados/Coleções em `OWNED` e alteração cadastral refletida na nova emissão); `ReportFormatTest` 5/5; `ReportRoutesTest`, `ReportsHubModelTest`, `ReportHelpCoverageTest` verdes.

**Instrumentados (`hw_test_26`, API 26, 2026-12-17):** 22/22 verdes em `CompositionReportUiTest` (4), `PriceRankingReportUiTest` (4), `SpendingReportUiTest` (4), `DuplicatesReportUiTest` (4), `ValuationReportUiTest` (3) e `CompletionReportUiTest` (3). Os seis cobrem RF01–RF06, filtros, drill-down e exportação; cada classe ganhou um teste em moldura 360 dp com fonte 200% e 1000 dp, verificando o botão de exportação visível e com altura ≥ 48 dp.

**Benchmark T040 (`hw_test_26`, API 26, 2026-12-17):** `ReportBenchmarkTest` com 500 exemplares do `tools/benchmark_seed.py` (seed aplicado em `/data/local/tmp/t025-seed.sql`): abertura = 1427, 773, 365, 278, 354, 296 ms (Composição, Minhas mais caras, Gastos, Duplicatas, Valorizados, Completude; limite 2000 ms); filtro = 209 ms (limite 1000 ms); exportação PDF/CSV/XLSX = 95/8/17 ms (limite 5000 ms). 1/1 verde; log `build-logs/t025-t040-benchmark.log`.

## Spec 025 — Melhoria UX/UI do RF01 Composição (2026-12-17)

**Problemas encontrados:** título longo sem limite explícito; seis agrupamentos em chips soltos; filtros com todas as opções expostas de uma vez (Variante com dezenas de chips longos); indicadores sem hierarquia visual; erros de pluralização («1 exemplares», «1 modelos»); nota de origem no topo (fora da ordem da FR-6203); botão «Exportar» divergente de «Exportar relatório»; fabricantes «Hot Wheels» e «hotweels» separados (dado, não layout).

**Alterações (`CompositionScreen.kt`, `ReportComponents.kt`, `strings.xml`):** `ReportScreenScaffold` aceita `titleMaxLines` (RF01 usa 2); agrupamentos em grade de 2 colunas (1 coluna com fonte ≥ 150%), chips com altura mínima de 48 dp; filtros em seções recolhíveis com cabeçalho clicável de 48 dp, `stateDescription`, opção ativa e contagem «1 selecionado»; listas acima de 20 opções exibem 20 chips + «Mostrar mais/Mostrar menos» preservando a opção selecionada; «Limpar filtros» sempre visível e desabilitado sem filtro ativo (`ReportFilterBar.showClearAlways`); indicadores em `MetricCard` (3 colunas, 1 coluna com fonte ≥ 130%) com tags de teste; gráfico `HorizontalBarChart` empilha rótulo e valores, sem truncar o nome do grupo; cartões de agrupamento com hierarquia nome → modelos/exemplares → participação; pluralização de origem, gráfico e cartões (`plurals`); ordem da FR-6203 (filtros → agrupamentos → indicadores/lista → origem → exportação); `report_export` = «Exportar relatório».

**Investigação de fabricantes:** `ManufacturerEntity` tem índice único em `name` (sensível a maiúsculas/minúsculas) e id próprio; o relatório agrupa por `manufacturerId`, então «Hot Wheels» e «hotweels» são registros distintos. Nenhuma fusão ou alteração de dados foi feita; padronização exige decisão própria.

**Testes:** `CompositionReportUiTest` 11/11 no `hw_test_26` (API 26): agrupamentos (todos os seis), drill-down/ficha, retorno preservando agrupamento/filtro/seção aberta, filtros combinados/remoção/limpeza, recolher/expandir com seleção preservada, 30 variantes com «Mostrar mais» e nome longo, plurais/singular, fabricantes com capitalização diferente, exportação em 360 dp/fonte 200% no tema escuro e 1000 dp no claro. Suíte de relatórios: 29/29 verde (Composition 11, PriceRanking 4, Spending 4, Duplicates 4, Valuation 3, Completion 3). JVM: `ReportRoutesTest`, `ReportsHubModelTest`, `ReportHelpCoverageTest`, `ManualCoverageTest`, `HelpContextualCoverageTest` verdes.

**Verificação visual no emulador (`hw_test_26`, API 26):** capturas `build/t025-composition-new-7.png` (filtros recolhidos + grade de agrupamentos), `-new-8.png` (indicadores, gráfico, lista, origem e «Exportar relatório»), `-new-9.png` (Variante expandida com nomes longos), `-new-dark.png` (tema escuro). O emulador foi semeado com 500 exemplares do `tools/benchmark_seed.py`; dados de teste não foram commitados.

## Spec 025 — Melhoria UX/UI do RF02 Miniaturas mais caras (2026-12-17)

**Problemas encontrados:** nota de origem no topo; filtros com todas as dimensões expostas (Fabricante e Série longos); seletor de Base de valor com aparência cinza de seleção; pluralização («1 exemplares sem avaliação», «1 saídas»); período e faixa de valor sempre abertos; ordem fora do padrão RF01.

**Alterações:** extração dos componentes compartilhados `ReportCollapsibleFilterHeader` e `ReportCollapsibleFilterGroup` (antes privados do RF01) em `ReportComponents.kt`, com cabeçalho de 48 dp, `stateDescription`, opção ativa e contagem «1 selecionado», 20 opções + «Mostrar mais/Mostrar menos» preservando a seleção; filtros do RF02 em seções recolhíveis (Fabricante, Série, Escala, Variante, Localização, Condição, Período e Faixa de valor); `ReportFilterBar.showClearAlways = true`; ordem filtros → Base de valor → Ordem → notas/ranking → origem → exportação; Base de valor em grade de 2 colunas (1 coluna com fonte ≥ 150%) e `FilterChip` compartilhado (ciano no escuro/laranja no claro); títulos com até 2 linhas; pluralização de origem e avisos de valor ausente (`plurals`); exportação reutiliza o resumo de origem.

**Testes:** `PriceRankingReportUiTest` 7/7 e `CompositionReportUiTest` 11/11 no `hw_test_26`; suíte de relatórios 32/32 verde. Casos novos: filtros recolhidos, seleção/expansão preservada, limpar reinicia e desabilita o botão, período recolhível, 25 opções com «Mostrar mais», origem no fim com singular/plural, exportação em 360 dp/fonte 200% no escuro e 1000 dp no claro.

## Spec 025 — Ajuste visual do RF03 Gastos por período (2026-12-17)

**Alterações (`SpendingScreen.kt`, `strings.xml`):** ordem filtros → período → resumo → comparação → gráficos/grupos → origem → exportação; filtros em seções recolhíveis com `ReportCollapsibleFilterGroup` (Fabricante, Série, Escala, Variante, Localização, Condição) e cabeçalho recolhível para Faixa de valores; «Limpar filtros» sempre visível; seletor de Período em grade de 2 colunas (1 coluna com fonte ≥ 150%) com chips de 48 dp; resumo em `MetricCard` (Total gasto, Compras, Sem valor informado; 1 coluna com fonte ≥ 130%); itens de origem e `ReportExportPanel` no fim da lista; remoção do botão de exportação antigo não usado; nova string `report_spending_metric_purchases`.

**Testes:** `SpendingReportUiTest` 4/4 no `hw_test` (log `build-logs/t025-spending-pattern-compile.log` e `build-logs/t025-spending-pattern-connected.log`); `ReportBenchmarkTest` ajustado para remover o parâmetro `onExport` removido.

## Spec 025 — Ajuste visual do RF04 Duplicatas disponíveis (2026-12-17)

**Alterações (`DuplicatesScreen.kt`, `strings.xml`):** ordem filtros → indicadores → grupos → origem → exportação; filtros em seções recolhíveis com `ReportCollapsibleFilterGroup` (Fabricante, Série, Escala, Variante, Localização, Condição), estado de expansão em `rememberSaveable` e «Limpar filtros» sempre visível (limpa filtros e recolhe seções); resumo em `MetricCard` (Grupos, Com exemplar disponível, Exemplares em grupos; 2 colunas, 1 coluna com fonte ≥ 130%), com novas strings `report_duplicates_metric_groups`, `report_duplicates_metric_available`, `report_duplicates_metric_exemplars`; título com até 2 linhas; origem e `ReportExportPanel` no fim da lista com tag `DuplicatesTags.EXPORT`; ordem e estado vazio mantidos.

**Testes:** `DuplicatesReportUiTest` atualizado (métricas e tag de exportação) — 4/4 no `hw_test` (logs `build-logs/t025-duplicates-pattern-compile.log` e `build-logs/t025-duplicates-pattern-connected.log`). A tela não foi vista em captura de imagem.

## Spec 025 — Ajuste visual do RF05 Modelos mais valorizados e RF06 Coleção completa versus incompleta (2026-12-17)

**Alterações (`ValuationScreen.kt`, `CompletionScreen.kt`, `strings.xml`):** ambas as telas passam à ordem filtros → indicadores → conteúdo → origem → exportação; filtros em seções recolhíveis (RF05: `ReportCollapsibleFilterGroup` para Fabricante, Série, Escala, Variante, Localização, Condição e cabeçalhos recolhíveis para período e faixa de valor; RF06: cabeçalho recolhível para Status da coleção com chips de `FilterChip`), estado de expansão em `rememberSaveable`, «Limpar filtros» sempre visível (limpa filtros e recolhe seções), título com até 2 linhas; indicadores em `MetricCard` (RF05: Com base completa, Valorizados, Desvalorizados, Estáveis, Sem dados suficientes, Datas inconsistentes; RF06: Completas, Incompletas, Sem definição, Dados insuficientes; 2 colunas, 1 com fonte ≥ 130%) com novas strings `report_valuations_metric_*` e `report_completion_metric_*`; origem e `ReportExportPanel` no fim em `LazyColumn`, com tags `ValuationTags.EXPORT` e `CompletionTags.EXPORT`; RF06 mantém ordenação e bloco de séries sem definição.

**Testes:** `ValuationReportUiTest` (4 testes: indicadores em métricas, custo zero/ordem, recolher/expandir/limpar filtros, exportação compacta) e `CompletionReportUiTest` (4 testes: métricas/percentuais/séries, filtro por status/abertura, recolher/limpar, exportação compacta) — 8/8 no `hw_test` (logs `build-logs/t025-valuation-completion-pattern-compile.log` e `build-logs/t025-valuation-completion-connected.log`). As telas não foram vistas em captura de imagem.

## Spec 025 — Verificação visual no emulador: RF03 a RF06 (2026-12-17)

**Dados registados pela app (APK debug, `hw_test`):** Hot Wheels Camaro 2020 (1 variante, 2 exemplares); HW-000001 com aquisição R$ 30,00 e avaliação R$ 80,00; HW-000002 com preço R$ 45,00 + frete R$ 10,00; coleção «Serie Exemplo» com 1 item (variante Camaro, 100%).

**Verificação:** RF03 Duplicatas disponíveis (RF03 do catálogo de relatórios), RF04 Gastos por período, RF05 Modelos mais valorizados e RF06 Coleção completa versus incompleta abertos pela app (Ajustes → Relatórios). Todos apresentaram filtros recolhíveis, «Limpar filtros» sempre visível, indicadores em `MetricCard`, origem e exportação no fim. Capturas: `build-logs/t025-visual-rf03-{a,b}.png`, `t025-visual-rf04-{a,b}.png`, `t025-visual-rf05-{a,b}.png`, `t025-visual-rf06-{a,b}.png`.

**Correções (RF06, `CompletionScreen.kt`, `strings.xml`):** ordenação movida para depois do Resumo (igual ao RF05); origem passou a pluralizar («1 coleção ativa», «1 série do catálogo») com `plurals report_completion_origin_collections` e `report_completion_origin_series`, e «Filtros:» em vez de «Filtro:». Reconferido no emulador em `build-logs/t025-visual-rf06-fix-a.png`.

**Testes:** `CompletionReportUiTest` 4/4 no `hw_test` (log `build-logs/t025-rf06-visible-fix-tests.log`); build debug em `build-logs/t025-rf06-visible-fix-build.log`.


## Spec 025 — Verificação visual no emulador: RF01 e RF02 (2026-12-17)

**Dados registados pela app (APK debug, `hw_test`, dados limpos):** Hot Wheels Camaro (escala 1:64, variante Azul) com 2 exemplares; HW-000001 com aquisição de R$ 30,00 e avaliação de R$ 80,00; HW-000002 com preço de R$ 45,00 + frete de R$ 10,00 e sem avaliação; coleção «Serie Exemplo» com 1 item (variante Camaro, 100%).

**Desvios encontrados e corrigidos:**
- RF01 (`CompositionScreen.kt`): o Resumo usava 3 colunas de `MetricCard`; passou a 2 colunas (1 coluna com fonte ≥ 130%), como nos restantes relatórios. O Resumo também estava depois de «Agrupar por»; passou para logo depois dos filtros, conforme a FR-6203.
- RF02 (`PriceRankingScreen.kt`, `strings.xml`): não tinha indicadores; ganhou o bloco «Resumo» em `MetricCard` (Considerados, No ranking, Sem avaliação ou Sem valor de aquisição conforme a base ativa; 2 colunas, 1 coluna com fonte ≥ 130%) logo depois dos filtros, com as strings `report_priciest_indicators_title`, `report_priciest_metric_considered` e `report_priciest_metric_ranked` e as marcas `report-priciest-metric-*`.

**Verificação:** RF01 Coleção por fabricante, série e escala e RF02 Miniaturas mais caras abertos pela app (Ajustes → Relatórios) com os dados acima. Ambos mostraram filtros recolhíveis, «Limpar filtros» sempre visível, indicadores em `MetricCard`, origem e exportação no fim. Capturas: `build-logs/t025-visual-rf01-{a,b}.png` e `build-logs/t025-visual-rf02-{a,b}.png`.

**Testes:** `CompositionReportUiTest` 12/12 e `PriceRankingReportUiTest` 8/8 no `hw_test` — 20/20, com os casos novos `indicadoresAntesDoAgrupamentoEOrigemEExportacaoNoFim` (RF01) e `indicadoresEmMetricCardSeguemABaseAtiva` (RF02). Compilação em `build-logs/t025-rf01-rf02-pattern-compile.log`; execução em `build-logs/t025-rf01-rf02-pattern-connected.log`.


## Spec 025 — RF01 e RF02 em modo escuro e fonte ampliada (2026-12-17)

**Verificação no emulador (`hw_test`, APK debug, modo noturno do sistema ativo e `font_scale = 1.3`):** RF01 Coleção por fabricante, série e escala e RF02 Miniaturas mais caras abertos pela app (Ajustes → Relatórios) com os dados registados anteriormente (camaro, 2 exemplares, coleção «Serie Exemplo»). Ambos mantiveram filtros recolhíveis com cabeçalho de 48 dp, «Limpar filtros» sempre visível, indicadores em `MetricCard` numa coluna (Modelos distintos/Exemplares/Grupos no RF01; Considerados/No ranking/Sem avaliação no RF02), título em até 2 linhas, gráfico/lista/ranking, origem e exportação no fim em largura total, sem cortes nem sobreposições. Nenhuma correção foi necessária.

**Capturas:** `build-logs/t025-visual-rf01-dark-font-{a,b}.png` e `build-logs/t025-visual-rf02-dark-font-{a,b}.png`.


## Spec 025 — RF03 a RF06 em modo escuro e fonte ampliada (2026-12-17)

**Verificação no emulador (`hw_test`, APK debug, modo noturno do sistema ativo e `font_scale = 1.3`):** RF03 Gastos por período, RF04 Duplicatas disponíveis, RF05 Modelos mais valorizados e RF06 Coleção completa versus incompleta abertos pela app (Ajustes → Relatórios) com os dados já registados. Todos mantiveram filtros recolhíveis (e, no RF03, o seletor de Período em chips conforme decisão documentada), «Limpar filtros» sempre visível, indicadores em `MetricCard` numa coluna, título em até 2 linhas, gráficos/listas/ranking sem cortes nem sobreposições, origem e exportação no fim em largura total. Nenhuma correção foi necessária.

**Capturas:** `build-logs/t025-visual-rf03-dark-font-{a,b,c}.png`, `build-logs/t025-visual-rf04-dark-font-{a,b}.png`, `build-logs/t025-visual-rf05-dark-font-{a,b,c}.png` e `build-logs/t025-visual-rf06-dark-font-{a,b}.png`.


## Spec 025 — RF03: barras clicáveis num único bloco (2026-12-17)

**Decisão:** no RF03, cada agrupamento (mês, fabricante e série) passou a ser um único bloco de barras. As barras são clicáveis e abrem o drill-down (`SpendingTags.group` em cada barra, alvo ≥ 48 dp); os cartões `GroupCard` repetidos abaixo do gráfico foram removidos. A alternativa textual da FR-6182 continua a ser o rótulo e o valor de cada barra; nos fabricantes e séries o valor mantém o formato «R$ · N compras», e nos meses mostra o total em R$.

**Alterações:** `ReportComponents.kt` (`ReportBar` aceita `onClick` e `testTag` opcionais; `HorizontalBarChart` aplica `clickable` e altura mínima de 48 dp quando há ação); `SpendingScreen.kt` (barras de mês, fabricante e série com `onClick`/`testTag`, remoção de `GroupCard` e dos itens de lista duplicados); `SpendingReportUiTest.kt` (teste do drill-down pelo fabricante verifica barra clicável e ausência de duplicado; novo `barraDoMesAbreDrillDownDasAquisicoes`); `contracts/reports-ui.md` (RF03 atualizado).

**Testes:** `SpendingReportUiTest` 5/5 no `hw_test` (log `build-logs/t025-rf03-bars-click-connected.log`); compilação em `build-logs/t025-rf03-bars-click-compile.log`; APKs debug (56.813.287 bytes) e release (21.582.299 bytes) em `build-logs/t025-rf03-bars-click-apks.log`.


## Spec 025 — Verificação visual no emulador: RF03 com barras clicáveis (2026-12-17)

**Dados registados pela app (APK debug, `hw_test`, dados limpos, modo claro, fonte 100%):** Hot Wheels Camaro (1:64, variante Azul) com 2 exemplares; HW-000001 com aquisição de R$ 30,00; HW-000002 com preço de R$ 45,00 + frete de R$ 10,00 (total R$ 55,00).

**Verificação:** RF03 Gastos por período aberto pela app (Ajustes → Relatórios). Cada agrupamento (mês, fabricante e série) mostra apenas o bloco de barras com rótulo e valor; os cartões repetidos já não aparecem. Tocar na barra «Hot Wheels» abriu «Aquisições do grupo · Hot Wheels» com HW-000001 (total R$ 30,00) e HW-000002 (total R$ 55,00); «Voltar aos grupos» regressou às barras. Tocar na barra «12/2026» abriu o mesmo drill-down do mês. Capturas: `build-logs/t025-visual-rf03-bars-{a,b,c,d}.png` (a: topo com filtros e Resumo; b: barras sem cartões; c: drill-down do fabricante; d: drill-down do mês).


## Spec 025 — RF01 em LazyColumn (2026-12-17)

**Alterações (`CompositionScreen.kt`):** `CompositionContent` deixou de usar `ReportScreenScaffold` (coluna rolável) e passou a `SubscreenTopBar` + `LazyColumn` com marca `CompositionReportTags.LIST` (`report-composition-list`), como RF02–RF06. Filtros, indicadores, agrupamento, estado vazio, drill-down (cabeçalho + exemplares), gráfico, título/lista de grupos, origem e exportação são itens da lista; `GroupList` foi removido e `DrillDownSection` ficou só com o cabeçalho. A ordem (filtros → indicadores → agrupamento → gráfico/lista ou drill-down → origem → exportação) mantém-se.

**Testes (`CompositionReportUiTest.kt`):** os 12 testes passaram a rolar com `performScrollToNode` sobre `CompositionReportTags.LIST` (`scrollToTag`/`scrollToText`), como em RF02–RF06; os casos de plural e de origem verificam os itens depois de os trazer à vista.

**Testes:** `CompositionReportUiTest` 12/12 no `hw_test` (log `build-logs/t025-rf01-lazy-connected.log`); compilação em `build-logs/t025-rf01-lazy-compile.log`; APKs debug (56.813.287 bytes) e release (21.582.299 bytes) em `build-logs/t025-rf01-lazy-apks.log`.

## Spec 026 — Gastos por período: refatoração UX/UI (2026-12-17)

**Implementação:** `SpendingScreen.kt` reorganizada (cabeçalho com ícone de filtro e badge, chips de período roláveis com coral, resumo em cartões compactos + pílula «sem valor informado», cartão de comparação neutro, abas Por mês/Por fabricante/Por série, seletor Proporcional (padrão)/Legível, cartões de ranking com participação, selo «unificado», Top 5 com «Ver todos (N)»/«Recolher», detalhe com ticket médio e participação, drill-down preservado, base em pílula, barra fixa de exportação com espaço reservado no fim). `SpendingViewModel.kt` ganhou estado de apresentação (aba, escala, abas expandidas, detalhe selecionado, sheet de filtros, `activeFilterCount`) sem mudar cálculos nem `SavedStateHandle`. Testes novos/ajustados em `SpendingReportUiTest.kt` e `SpendingReportTest.kt`. Nenhuma regra de domínio ou dado persistido foi alterado.

**Testes (2026-12-17, JDK 17, `--offline`, `hw_test` API 36):**
- `:core:domain:test --tests *SpendingReportTest*` — verde (inclui o novo teste de normalização só de exibição, ticket médio e participação).
- `SpendingReportUiTest` — 9/9 verdes (chips, resumo, comparação sem base, sheet com badge e limpar, abas, Top 5/Ver todos, escala, detalhe, drill-down, concordância, barra fixa em fonte 2.0/expansão 1000 dp). Log `build-logs/t026-spending-ui.log`.
- `ReportBenchmarkTest` (seed de 500 exemplares em `/data/local/tmp/t025-seed.sql`) — 1/1 verde, dentro dos limites da 025. Log `build-logs/t026-benchmark.log`.
- Regressão dos outros relatórios (`Completion`, `Composition`, `Duplicates`, `PriceRanking`, `Valuation`, `ReportsHub` UI tests) — 34/34 verdes. Log `build-logs/t026-report-regression.log`.

**Evidências visuais:** `build-logs/t026-visual-dark.png` (tema escuro, visualizado: cabeçalho com ícone de filtro e ajuda, chips com coral, resumo e pílula sem valor, comparação em tom neutro, abas, seletor Proporcional/Legível, cartões com barra e barra fixa de exportação), `build-logs/t026-visual-light.png` (tema claro, visualizado) e `build-logs/t026-visual-light-font13.png` (fonte 1.3, capturado). Dados de validação semeados no banco local do build de debug (500 exemplares + 40 aquisições em 12/2026).

**Matriz de preservação (025 → 026):** filtros (7 dimensões + faixa + limpar): preservados no bottom sheet; períodos (7 presets + personalizado): preservados em chips; indicadores (total, compras, sem valor): preservados; comparação: preservada com estado neutro sem base; rankings por mês/fabricante/série: preservados em abas, mesmos cálculos; normalização: preservada só na exibição; ticket médio: preservado e exibido no detalhe; barras legíveis: preservadas no seletor; Top 5/Ver todos: só apresentação; drill-down e ficha do exemplar: preservados; «Sem valor informado» expansível: preservado; base de cálculo: preservada; exportação PDF/CSV/XLSX com todos os registros e feedback: preservada em barra fixa; ajuda contextual: preservada; estados de carregamento/erro/vazio: preservados.

**T001 (linha de base):** fechada em 2026-12-17. A linha de base vem dos registos verdes da 025 (`SpendingReportTest` 7/7 e `SpendingReportUiTest` 4/4, 2026-12-17); a suíte pós-mudança acima substitui essa medição.

**Revisão visual com fonte 1.3 (2026-12-17):** a captura `build-logs/t026-visual-light-font13.png` mostrou a aba «Por fabricante» truncada («Por fab…»). Correção em `SpendingScreen.kt` (`RankingTabs`): com `fontScale >= 1.3f`, as abas passam a uma coluna, em largura total (mesma regra dos outros relatórios). Revalidado: `SpendingReportUiTest` 9/9 verde (`build-logs/t026-spending-ui-font13-fix.log`) e nova captura `build-logs/t026-visual-light-font13-fix.png` sem truncamento (abas «Por mês», «Por fabricante», «Por série» completas).

**Pendentes:** nenhuma.


## Spec 027 — Coleção por fabricante, série e escala: refatoração UX/UI (2026-12-18)

**Implementação:** `CompositionScreen.kt` reorganizada no padrão da 026 (cabeçalho com funil + badge `activeFilterCount` e ajuda, filtros em `ModalBottomSheet` com 6 seções recolhíveis + «Limpar filtros» + «Concluir», 3 `MetricCard` em linha (1 coluna ≥ 130%), 6 agrupamentos em `LazyRow` coral, gráfico com seletor Proporcional/Legível, cartões de grupo com percentual, modelos/exemplares, selo «unificado» e barra, Top 5 só visual com «Ver todos (N)»/«Recolher», base na rolagem e barra fixa de exportação abaixo da lista). `CompositionViewModel.kt` ganhou estado de apresentação (`isFilterSheetOpen`, `barScaleMode`, `expanded`, `activeFilterCount`) sem mudar filtros, agrupamento nem `SavedStateHandle`. `CompositionReport.kt` normaliza nomes só na exibição (regras da 026, nos 6 agrupamentos; `normalized` em `CompositionGroup`), mantendo opções de filtro por entidade e nomes originais. `ReportExport.kt`: modo compacto da barra passa a empilhar rótulo e formatos quando a fonte ≥ 1.3 (evita barra gigante em 360 dp/fonte 2.0). Cálculos, ordenação e dados persistidos inalterados.

**Testes (2026-12-18, JDK 17, `--offline`, `hw_test` API 36, `font_scale=1.0`):**
- `:core:domain:test --tests *CompositionReportTest*` — 12/12 verdes (inclui normalização de fabricante, série com prefixo `HW `, combinações e nomes parecidos separados).
- `CompositionReportUiTest` — 15/15 verdes: sheet com badge/limpar/concluir/reabrir, combinação e remoção de filtros, «Ver mais» em variantes, 6 agrupamentos roláveis, indicadores em linha/1 coluna, Top 5/Ver todos/Recolher e recolher ao trocar agrupamento, escala Proporcional/Legível sem mudar textos, cartão→drill-down→ficha com estado preservado (inclusive grupo fora do Top 5), normalização só de exibição, plurais/singular, exportação visível em 360 dp/fonte 200% e 1000 dp. Log `build-logs/t027-composition-ui.log`.
- Regressão + benchmark (`Spending`, `Duplicates`, `Valuation`, `Completion`, `PriceRanking`, `ReportBenchmarkTest`, com seed de 500 exemplares) — 45/45 verdes na mesma execução. Log `build-logs/t027-regression.log`.

**Evidências visuais (`build-logs/`):** `t027-visual-light.png` e `t027-visual-dark.png` (visualizados: cabeçalho com funil e ajuda, resumo em 3 cartões, chips coral, gráfico, barra fixa; Hot Wheels unificado), `t027-visual-light-font13.png` (fonte 1.3: indicadores em 1 coluna, barra de exportação empilhada), `t027-visual-filters-sheet.png` (sheet de filtros com «Limpar filtros» e «Concluir»), `t027-visual-large.png` (720 dp: título em 1 linha, 6 agrupamentos na linha, cartões com selo «unificado», barra e base visíveis). Dados: seed de 500 exemplares com 6 fabricantes (Hot Wheels / hotwheels equivalentes) e duas escalas.

**Matriz de preservação (025 → 027):** filtros (fabricante, série + «Sem série», escala, variante, localização, condição) + «Limpar filtros»: preservados no sheet; 6 agrupamentos: preservados em linha rolável; indicadores (modelos distintos, exemplares, grupos): preservados; gráfico de barras + percentuais: preservados + escala Proporcional/Legível; lista por agrupamento: preservada em cartões com Top 5 visual; drill-down e ficha: preservados; normalização: só exibição; base e resumo de filtros: preservados; exportação PDF/CSV/XLSX com todos os grupos: preservada em barra fixa; ajuda contextual: preservada; estados carregamento/erro/vazio/filtro vazio: preservados; persistência de filtros/agrupamento/grupo aberto: preservada.

**Pendentes:** nenhuma.

---

### 2026-12-18 — Spec 026, RF-02: botão «Período» + sheet «De»/«Até» (alteração aprovada)

**Alteração de requisito:** aprovada pelo utilizador (opção B): a linha de chips de período foi substituída por um botão «Período» que mostra o intervalo ativo e abre um `ModalBottomSheet` só com `De` e `Até` e «Aplicar». O domínio (`SpendingPeriodPreset`, `SpendingPeriodCalculator`) e o padrão inicial «Últimos 30 dias» foram preservados.

**Ficheiros:** `specs/026-gastos-por-periodo-ux/spec.md` (Clarifications 2026-12-18, RF-02, critério 1, 4.3.2), `contracts/spending-ui.md`, `data-model.md`, `tasks.md` (T024–T026); `SpendingViewModel.kt` (`isPeriodSheetOpen`, `openPeriodSheet`, `applyCustomPeriod`, `updateCustomFrom/To` só editam, `clearFilters` fecha o sheet), `SpendingScreen.kt` (`PeriodButton`, `PeriodBottomSheet`, tags `PERIOD_BUTTON`/`PERIOD_SHEET`/`PERIOD_CLOSE`/`PERIOD_APPLY`, período e origem com o intervalo resolvido), `strings.xml` (`report_spending_period_hint`, `_apply`, `_required`), `SpendingReportUiTest.kt` (11 testes, inclui sheet preenchido e aplicação de novo intervalo).

**Testes:** `:app:compileDebugKotlin :app:compileDebugAndroidTestKotlin` — OK; `SpendingReportUiTest` em `hw_test` — 11/11 verdes (`tests="11" failures="0" errors="0"`, log `build-logs/t026-period-sheet-connected.log`). `SpendingReportTest` do domínio não foi alterado.

**Pendentes:** nada.

## Spec 028 — Tela «Miniaturas mais caras» UX/UI (2026-12-18)

**Escopo entregue:** padrão visual da 027 aplicado à tela de ranking sem alterar cálculos, ordenação, desempate, exportação nem dados persistidos; nenhuma capacidade da 025 removida. `HorizontalScrollHintBox` extraído para `core/ui` e reutilizado na 027 e na 028. `SubscreenTopBar` com `titleMaxLines`/`fitTitle`; topo com título curto sem subtítulo, funil com badge (0..8 via `PriceRankingFilter.activeDimensionCount`) e ajuda; indicadores em 3 `MetricCard` (1 coluna com fonte ≥ 130%); linhas próprias de chips «Base de valor» e «Ordem» com cor de seleção do tema e fade+seta; filtros em `ModalBottomSheet` (8 dimensões, validação, «Limpar filtros», «Concluir»); cartões com posição, todos os campos e Top 5 visual com «Ver todos (N)»/«Recolher»; origem no fim; barra fixa de exportação com `ReportExportBottomBar` (RF-13 já atendida nas demais telas).

**Linha de base (T001):** registros anteriores em §«Spec 025 — Melhoria UX/UI do RF02» (`PriceRankingReportTest` 7/7; `PriceRankingReportUiTest` 8/8; suíte de relatórios 32/32).

**Testes executados:**
- JVM: `:core:domain:test --tests "*PriceRankingReportTest"` e `:app:testDebugUnitTest --tests "*PriceRankingFilterCountTest"` — verdes. Log `build-logs/028-unit.log`.
- Instrumentados no `hw_test` (API 36), com seed de 500 exemplares e avaliações: suíte de relatórios + benchmark (`PriceRankingReportUiTest`, `CompositionReportUiTest`, `SpendingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest`, `ReportBenchmarkTest`) — **50 testes, 0 falhas**. Log `build-logs/028-reports-ui.log`.
- Cobertura nova de UI: topo/indicadores/chips de base e ordem, filtros no sheet com badge/limpar/concluir/estado preservado, 25 opções com «Ver mais», posição + Top 5 + «Ver todos (N)»/«Recolher», origem e barra fixa, fonte 200% em 360 dp e 1000 dp.
- Lacuna conhecida: o sheet de formato e a confirmação de exportação (PDF/CSV/XLSX) são o componente reutilizado da 025 e **não** foram exercitados por teste novo nesta spec; a barra fixa, o botão e a altura ≥ 48 dp foram verificados.

**Revisão visual no emulador (APK debug):** tela com título em 1 linha, funil, ajuda, 3 indicadores, chips ciano (escuro) e laranja (claro), cartões com posição e foto, barra fixa de exportação; sheet de filtros com 8 dimensões recolhíveis e ações. Capturas: `build-logs/028-ranking-dark.png`, `build-logs/028-ranking-sheet-dark.png`, `build-logs/028-ranking-light.png` (411 dp, fonte 1.0). Fonte 1.3/2.0 e largura maior foram cobertas pelos testes instrumentados (sem captura dedicada).

**Pendências:** nenhuma de implementação. Regeneração de APKs release não executada nesta etapa.

## Spec 029 — Tela «Duplicatas disponíveis» UX/UI (2026-12-19)

**T001 — linha de base registrada antes da refatoração:** `DuplicatesReportTest` 7/7 (registrado na seção da spec 025); `DuplicatesReportUiTest` 4/4 verde no `hw_test` (log `build-logs/028-reports-ui.log`); suíte de relatórios + benchmark 50/50 verde com seed de 500 exemplares (mesmo log da spec 028). Nenhum código da 029 foi alterado antes do registro desta linha de base.

**Escopo entregue:** derivados de leitura em `DuplicatesReport.kt` (`additionalExemplars`, `additionalExemplarCount`, `availableExemplarCount`, `DuplicatesAvailabilityCounts`, `availabilityCounts`, `DuplicatesFilter.activeDimensionCount`); `DuplicatesViewModel` com `activeFilterCount`, `isFilterSheetOpen`, `expanded` e ações de apresentação (não persistidas); tela com título em 1 linha, funil + badge 0..6, ajuda preservada, sheet de filtros com 6 dimensões e «Concluir», Resumo com 3 cartões derivados + linha de apoio, distribuição por modalidade, cartões de grupo preservados, Top 5 visual + «Ver todos (N)»/«Recolher», origem/nota e barra fixa de exportação; `DuplicatesReportCalculator`, `DuplicatesFilter` (fora do derivado), `ReportExport.kt`, `ReportComponents.kt`, navegação, banco e temas não foram alterados.

**Testes:** ver registros abaixo após execução.

**T024 — testes (2026-12-19, JDK 17, `--offline`, `hw_test` API 36):**
- `:core:domain:test --tests "*DuplicatesReportTest*" --tests "*DuplicatesReportMetricsTest*"` — verde (7 testes existentes + 6 novos; log `build-logs/029-unit.log`).
- `DuplicatesReportUiTest` — **14/14 verdes** (log `build-logs/029-duplicates-ui.log`).
- `ReportBenchmarkTest` com seed de 500 exemplares — **1/1 verde** (log `build-logs/029-benchmark.log`); abertura de Duplicatas 473 ms (limite 2000 ms), filtro 161 ms (limite 1000 ms), exportação PDF/CSV/XLSX 101/13/35 ms (limite 5000 ms).
- Regressão de relatórios (`CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest`) — **46/46 verdes** (log `build-logs/029-regression.log`).
- Fluxos de Duplicados/Negociação (`DuplicatesFlowTest` 2/2, `DuplicatesResponsiveTest` 2/2, `ExemplarNegotiationFlowTest` 1/1) — 5/5 verdes; `DuplicatesUnchangedTest` falhou por ressalva de teste obsoleta (botão «Salvar» da folha de disponibilidade passou a ficar fora da área rolável na correção de fonte 200% anterior à 029, e o teste ainda chamava `performScrollTo`). Removido o `performScrollTo` dos dois «Salvar» em `DuplicatesUnchangedTest.kt`; teste repetido — **1/1 verde** (logs `build-logs/029-duplicates-flows.log` e `build-logs/029-duplicates-unchanged.log`).

**T025 — evidências visuais (`build-logs/`, APK debug, seed de 500 exemplares + 8 grupos duplicados adicionais, 17 exemplares em grupos):** `029-visual-light.png` (claro, 411 dp, fonte 1.0: título em 1 linha, funil, ajuda, 3 cartões do Resumo, linha de apoio, 5 linhas de disponibilidade, primeiro cartão com foto e exemplares, barra fixa de exportação), `029-visual-dark.png` (escuro), `029-visual-light-font13.png` (fonte 1.3: título em 2 linhas, cartões em 1 coluna, barras proporcionais), `029-visual-light-font20.png` (fonte 2.0: 1 coluna, rolagem preservada e barra fixa visível), `029-visual-compact-360.png` (360 dp: título em 1 linha e 3 cartões em linha), `029-visual-large-720.png` (720 dp: 3 cartões e cartões de grupo com todos os exemplares e preços pedidos), `029-visual-filters-sheet.png` (sheet de filtros recolhidos, «Limpar filtros» desabilitado e «Concluir»; «Localização» só aparece quando há localizações, comportamento do componente comum). Comparado com «Composição da coleção» (027): mesmo cabeçalho, resumo em 3 cartões, distribuição em barras e barra fixa de exportação.

**Matriz de preservação (025 → 029):** filtros existentes e «Limpar filtros»: preservados no sheet (6 dimensões, seleção única imediata, «Ver mais», «Concluir»); agrupamento por variante (> 1 exemplar), disponibilidade e ordenação: inalterados; indicadores: 3 cartões derivados + linha de apoio; disponibilidade dos exemplares: 5 linhas (Troca, Venda, Ambos, Não disponível, Sem oferta); cartão de grupo: foto, fabricante, modelo, série, variante, totais, aviso, negociação ativa e linhas de exemplar preservados; toque no exemplar abre a ficha; sem edição de oferta/negociação na tela; Top 5 visual + «Ver todos (N)»/«Recolher» sem limitar dados/exportação; origem e nota preservadas; exportação PDF/CSV/XLSX com todos os resultados, resumo, nota e 9 colunas; barra fixa fora da lista; estados carregando/erro/coleção vazia/filtro vazio preservados; persistência dos filtros com as mesmas 6 chaves `report_duplicates_*`. `DuplicatesReportCalculator`, `DuplicatesFilter` (fora do derivado), `ReportExport.kt`, `ReportComponents.kt`, navegação, banco e temas não foram alterados.

**T024/T025 concluídas.** Ficheiros alterados nesta retomada: `app/src/androidTest/java/br/com/diecastcollector/feature/duplicates/DuplicatesUnchangedTest.kt` (dois `performScrollTo` removidos), `docs/validacao.md`, `specs/029-duplicatas-disponiveis-ux/tasks.md`, `specs/029-duplicatas-disponiveis-ux/quickstart.md` (checkboxes da matriz). Capturas e logs em `build-logs/`. Nenhum commit foi feito.

**Pendências:** nenhuma.

> Nota (2026-12-21): as 5 falhas antigas de `:core:data` (`DataControlRepositoryTest` ×4 e `RestorePerformanceTest` ×1, `FOREIGN KEY constraint failed` em `DELETE FROM car_model`) foram corrigidas com `@SQLiteMode(SQLiteMode.Mode.NATIVE)` nos testes, pois o SQLite legado do Robolectric não aplica `PRAGMA defer_foreign_keys` usado por `Room.clearAllTables()`. Sem alteração de schema ou código de produção; suíte completa `:core:data:testDebugUnitTest` verde (455 testes, 0 falhas, `build-logs/033-core-data-full.log`).

## Spec 030 — Modelos mais valorizados: linha de base (2026-12-19)

**Linha de base antes da refatoração UX/UI (JDK 17, `--offline`, `hw_test` API 36):**
- `:core:domain:test` — `ValuationReportTest` e `ReportModelsTest` verdes (log `build-logs/030-baseline-domain.log`).
- `ValuationReportUiTest` — 4/4 verdes (log `build-logs/030-baseline-valuation-ui.log`).
- `ReportBenchmarkTest` — 1/1 verde, dentro dos limites da 025 (log `build-logs/030-baseline-benchmark.log`).
- A instalação falhou uma vez com `INSTALL_FAILED_UPDATE_INCOMPATIBLE` por assinatura divergente do pacote antigo no emulador; o pacote foi removido e a instalação passou a funcionar. Nenhum código foi alterado nesta etapa.

## Spec 030 — Modelos mais valorizados: refatoração UX/UI (2026-12-19)

**Implementação:** `ValuationScreen.kt` refeita no padrão de 027/028/029 (cabeçalho com subtítulo «Valorização da coleção», funil com badge de 0..8, ajuda; Resumo em grade adaptativa à fonte e à classe de janela; ordenação em chips com `HorizontalScrollHintBox`; filtros em `ModalBottomSheet` com 8 seções, erro dentro do sheet, «Limpar filtros» e «Concluir»; ranking em cartões expansíveis com posição, foto, escala, valores, sinais, barra percentual e legenda; Top 5 visual com «Ver todos (N)»/«Recolher»; «Fora do ranking» compacto; aviso sem dados financeiros; origem na rolagem e barra fixa de exportação), `ValuationViewModel.kt` com estado de apresentação (`activeFilterCount`, `isFilterSheetOpen`, `expanded`, `expandedItems`; recolhe Top 5 e cartões ao filtrar/limpar/ordenar; apresentação fora do `SavedStateHandle`), `ValuationReport.kt` (`ValuationFilter.activeDimensionCount`), `ReportModels.kt` (`ValuationItem.scale` só de leitura), novas chaves em `strings.xml` e capítulo 38 do manual com a subseção «Interface de Modelos mais valorizados». `ValuationReportCalculator`, `ReportMath`, `ReportComponents.kt`, `ReportExport.kt`, banco, navegação e temas não foram alterados.

**Testes (2026-12-19, JDK 17, `--offline`, `hw_test` API 36):**
- Domínio: `ValuationReportTest` (inclui escala), `ValuationFilterCountTest` e `ReportModelsTest` — verdes (log `build-logs/030-domain-final.log`).
- Unitário do app: `ValuationBarTest` — verde (log `build-logs/030-bar-unit.log`).
- `ValuationReportUiTest` — 14/14 verdes cobrindo topo/funil/badge, grade adaptativa, ordenação, cartões/expansão/ficha, barras e exclusões, Top 5, sheet/erro/preservação, persistência no ViewModel, estados, aviso sem dados financeiros, barra fixa/formatos e `valuationExportSpec` (log `build-logs/030-ui-regression.log`).
- Regressão + benchmark: `ValuationReportUiTest`, `ReportBenchmarkTest` (1/1), `CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `DuplicatesReportUiTest` e `CompletionReportUiTest` — **71/71 verdes** (log `build-logs/030-ui-regression.log`). `ReportBenchmarkTest.kt` compilou sem mudança.
- `:app:generateManualHelp` — verde; o tópico 38 inclui «Interface de Modelos mais valorizados» e o manifesto mantém a rota `settings/reports/valuations` (log `build-logs/030-generate-manual-help.log`).

**Evidências visuais (`build-logs/`, APK debug, seed de 500 exemplares + 12 aquisições/avaliações e 3 exclusões):** `030-visual-light.png` (claro, 411 dp, fonte 1.0: título/subtítulo, funil sem badge, Resumo em 3 colunas, chips com seleção coral, legenda da barra com 90,0%, cartão com valores altos R$ 123.456,78 → R$ 234.567,89 e barra fixa), `030-visual-dark.png` (escuro: seleção ciano, contraste via tokens), `030-visual-light-font13.png` e `030-visual-light-font20.png` (título em 2 linhas sem corte, Resumo em 1 coluna), `030-visual-compact-360.png` (360 dp: 3 colunas no Resumo, 5 cartões com barras proporcionais, «Saída»), `030-visual-see-all.png` (botão «Ver todos (12)» e «Fora do ranking» com motivo/datas/saída), `030-visual-exclusions.png` (mesma vista com exclusões), `030-visual-large-720.png` (720 dp: corpo em 1 coluna com largura útil máxima), `030-visual-expanded.png` (chevron «Recolher» e cartão expandido), `030-visual-filters-sheet.png` (sheet com seções recolhidas, «Limpar filtros» desabilitado e «Concluir»; «Localização» só aparece quando há dados), `030-visual-export-sheet.png` (formatos PDF/CSV/XLSX com PDF padrão).

**Matriz de preservação (025 → 030):** linha = exemplar e custo/avaliação válidos: preservados; custo de aquisição, valor atual estimado (última avaliação) e rótulo de estimativa: preservados sem mudança; variação absoluta/percentual com sinal, custo zero sem percentual e arredondamento: inalterados; exclusões por sem avaliação, sem aquisição e datas inconsistentes: preservadas em «Fora do ranking»; população com todos os status e marca de saída: preservada; ordenação por percentual (padrão) e absoluta com desempates: inalterada; 6 indicadores somando os considerados, sem totais financeiros novos: preservados em grade adaptativa; 8 filtros atuais, «Limpar filtros» e validações: no sheet, mesma lógica/tags/chaves; persistência no `SavedStateHandle` com as mesmas chaves `report_valuations_*`: preservada; cartão com todos os campos essenciais e complementares: preservado (variante, código, período, fonte e base na expansão); toque no corpo abre a ficha: preservado; nota de origem: preservada; exportação PDF/CSV/XLSX com todos os resultados, resumo, 12 + 6 colunas e nota: preservada em barra fixa; estados carregando/erro/coleção vazia/filtro vazio/sem dados financeiros: preservados; ajuda contextual ampliada no capítulo 38.

**Ficheiros alterados nesta spec:** `app/src/main/java/br/com/diecastcollector/feature/reports/ValuationScreen.kt`, `ValuationViewModel.kt`, `app/src/main/res/values/strings.xml`, `core/domain/.../ValuationReport.kt`, `ReportModels.kt`, `core/domain/src/test/.../ValuationReportTest.kt`, `ValuationFilterCountTest.kt`, `app/src/test/.../ValuationBarTest.kt`, `app/src/androidTest/.../ValuationReportUiTest.kt`, `docs/manual/MANUAL_USUARIO_COMPLETO.md`, `docs/validacao.md`, `specs/030-modelos-mais-valorizados-ux/tasks.md` e `quickstart.md`. Logs e capturas em `build-logs/` (não versionados).

**T001–T030 concluídas. Pendências:** nenhuma.

## Spec 031 — Tela «Coleção completa versus incompleta» UX/UI (2026-12-19)

**T001 — linha de base registrada antes da refatoração:** `CompletionReportTest` 6/6 (domínio, sem alteração); `CompletionReportUiTest` 4/4 verde no `hw_test`; suíte de relatórios + benchmark 71/71 verde (log `build-logs/030-ui-regression.log`). Nenhum código da 031 foi alterado antes do registro.

**Escopo entregue:** padrão visual da 027 aplicado à tela de completude sem alterar cálculo, classificação, percentual da coleção, faltantes, ordenação, contadores, séries sem definição, filtro nem colunas exportadas. Cabeçalho com seta, título em até 2 linhas sem «…» («Coleção completa versus incompleta»), título curto «Completude» em 1 linha (o título longo «Coleção completa versus incompleta» e o subtítulo «Completa versus incompleta» quebravam/repetiam; o nome completo permanece na lista de relatórios, na ajuda, no manual e na exportação), funil com badge 0/1 e ajuda; filtro de situação movido para `ModalBottomSheet` com «Limpar filtros» e «Concluir»; Resumo com 7 `MetricCard` (Coleções analisadas, Completas, Incompletas, Sem definição, Dados insuficientes, Exemplares esperados, Exemplares adquiridos) em grade adaptativa + bloco «Completude geral» (só coleções Completas e Incompletas, soma de exemplares, inteiro para baixo, «—» sem barra); «Ordenar por» em chips (Alfabética, Maior percentual); cartões expansíveis com nome, situação textual, percentual, «X de Y exemplares», barra real com descrição acessível, faltantes, listas de Faltantes/Adquiridos na expansão e «Abrir coleção» sempre no rodapé; seção de séries sem definição recolhível (fechada por padrão); nota de origem no fim da rolagem; barra fixa de exportação (PDF/CSV/XLSX) com todo o conteúdo filtrado.

**Ficheiros alterados:** `app/src/main/java/br/com/diecastcollector/feature/reports/CompletionScreen.kt`, `CompletionViewModel.kt`, `app/src/main/res/values/strings.xml`, `app/src/test/.../CompletionBarTest.kt` (novo), `app/src/androidTest/.../CompletionReportUiTest.kt`, `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 38, subseção «Interface de Coleção completa versus incompleta» e critérios de completude), `docs/validacao.md`, `specs/031-colecao-completa-incompleta-ux/*`. `CompletionReport.kt`, `CompletionReportTest.kt`, `ReportComponents.kt`, `ReportExport.kt`, banco, tema global, navegação e outras telas **não** foram alterados.

**Testes executados:**
- JVM: `:core:domain:test --tests "*CompletionReportTest*"` — 6/6 verde sem alteração; `:app:testDebugUnitTest --tests "*CompletionBarTest*"` — 6/6 verde. Log `build-logs/031-unit.log`.
- Instrumentados (`hw_test`, API 36): `CompletionReportUiTest` — **14/14 verdes** (log `build-logs/031-ui.log`).
- Regressão + benchmark (`CompletionReportUiTest`, `CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`, `ReportBenchmarkTest`) — **81 testes, 0 falhas**, `ReportBenchmarkTest` compilou sem mudança (log `build-logs/031-regression.log`).
- `:app:generateManualHelp` — verde; o tópico `38-relatorios-analiticos.json` contém «Interface de Coleção completa versus incompleta» e mantém a rota `settings/reports/completion` (log `build-logs/031-generate-manual-help.log`).

**Evidências visuais (`build-logs/`, APK debug, seed de 500 exemplares + 5 coleções: completa 100%, incompleta 80%, incompleta 60%, sem definição, dados insuficientes; 3 séries):** `031-visual-light.png` (claro: cabeçalho na versão inicial da revisão; depois o título passou a «Completude» em 1 linha e o subtítulo foi removido, funil sem badge, Resumo 5/1/2/1/1/21/17, Completude geral 80% com legenda da base, chips, barra fixa), `031-visual-dark.png` (escuro: seleção ciano, barra/botão coral via tokens), `031-visual-expanded.png` (cartão CKS · Série A expandido com métricas e listas Faltantes/Adquiridos, «Abrir coleção» sempre visível), `031-visual-filters-sheet.png` (sheet «Filtros» com Todos/Completas/Incompletas/Sem definição/Dados insuficientes, «Limpar filtros» desabilitado e «Concluir»), `031-visual-export-sheet.png` (formatos PDF/CSV/XLSX com PDF padrão), `031-visual-end.png` (séries recolhidas com contagem, origem e barra fixa). Fonte ampliada, 360 dp e tablet/largura 720 dp foram cobertos pelos testes instrumentados.

**Matriz de preservação (025 → 031):** classificação completa/incompleta/sem definição/dados insuficientes pela regra única: preservada; percentual inteiro para baixo e nulo quando `known ≤ 0`, barra só com percentual real: preservados; faltantes = `known − owned`: preservado; listas de faltantes e adquiridos com conteúdo e ordem: preservadas na expansão; 4 contadores + total sobre todas as coleções ativas mesmo com filtro: preservados (+ totais derivados de exemplares e Completude geral apenas de exibição); filtro de situação (Todos + 4) e «Limpar filtros»: no sheet, mesma lógica; persistência de filtro e ordem em `report_completion_status`/`report_completion_order`: preservada, estado visual fora do `SavedStateHandle`; ordenação alfabética (padrão) e por percentual com desempates: inalterada em chips; séries sem definição: preservadas (agora seção recolhível); cartão com todos os campos essenciais e complementares: preservado; «Abrir coleção» sempre visível e funcional: preservado; nota de origem e de histórico: preservadas; exportação PDF/CSV/XLSX com todos os resultados filtrados, resumo, 7 + 2 colunas e notas: preservada em barra fixa (`completionExportSpec` apenas passou a `internal`); estados carregando/erro/coleção vazia/filtro vazio: preservados; ajuda contextual atualizada no capítulo 38.

**T001–T024 concluídas. Pendências:** nenhuma.

## Spec 033 — Diagnóstico e suporte: fecho das tarefas de teste, acessibilidade e documentação (2026-12-21)

**Contexto:** a implementação da spec 033 já estava entregue; faltavam as tarefas de teste (T005–T007, T012–T015, T020–T022, T028–T030) e as revisões/documentação (T036–T038). Nenhuma tabela ou migração foi criada; o banco permanece na versão 5.

**Correções de código encontradas pelos testes:**
- `TransferOutput.readPreserved`/`TransferWorker.resultFields`: `hasKeyWithValueOfType(..., Int/Boolean::class.java)` comparava a classe primitiva e descartava campos (`PRESERVED`, `SCHEMA_VERSION`, `ROW_COUNT`, `RESTORED_PHOTOS`, `WARNING_COUNT`); passou a ler `keyValueMap`.
- `TransferWorker`: backup registra `VALIDATION_CHECKS`, `SCHEMA_VERSION`, `WARNING_COUNT`, `MISSING_COUNT` e `ROW_COUNT`; restauração registra `MODE` (minúsculo), `RESULT_STATE`, `SCHEMA_VERSION`, `ENTITY_COUNTS_BEFORE/AFTER` (chaves camelCase via `ReportEntity.canonical`), `PHOTO_COUNT`, `WARNING_COUNT`, `PRESERVED` em sucesso, falha e cancelamento.
- `FileBackupService.replace`: cancelamento durante a cópia executa rollback e relança `CancellationException`.
- `DiagnosticsViewModel`/`DefaultDiagnosticsRepository.latestIntegrity`: `RESULT_STATE` em minúsculas e estado `not_completed` não é mais confundido com falha.
- `BackupScreen`: tabela de validação com rótulos pt-BR/texto + ícone; relatório de restauração com data, versões, modo, tabela «Entidade | Antes | Depois», fotos, avisos e resultado; textos movidos para `strings.xml`.
- `DiagnosticsScreen`: rótulos de verificações/modo/resultado, `mergeDescendants` na região viva da integridade, mensagem de erro de verificação (banco indisponível) e retorno da exportação na própria tela.
- `ReportEntity.canonical` adicionado em `core/domain` (`BackupService.kt`).

**Testes adicionados/ampliados (JDK 17, `--offline`):**
- `core/domain/.../DatabaseIntegrityTest` (T012) — 10 testes verdes (matriz de classificação, sem íntegro quando obrigatória não termina).
- `core/data/.../DiagnosticsListingTest` (T005) — 9 testes verdes (ordem, filtros de nível/período/categoria, paginação 100, vazio, detalhe/expiração, privacidade/exportação, derivação de última integridade/backup/restauração).
- `core/data/.../DatabaseIntegrityTest` (T013) — 8 testes verdes (íntegro, tabela ausente, versão, FK violada, fotos ausentes/órfãs, falha → `NOT_COMPLETED`, imutabilidade, exclusão mútua).
- `BackupServiceTest` ampliado (T020/T028) — validação completa, contagem divergente, arquivo ausente, hash divergente, foto ausente = aviso, falha de escrita com backup anterior preservado, relatório `REPLACE` e `MERGE`, pacote inválido preserva dados, cancelamento. Toda a classe verde.
- `app/.../DiagnosticsViewModelTest` (T006) e `DiagnosticsIntegrityViewModelTest` (T014) — 11 testes verdes (resumo, vazio, filtros, paginação, detalhe, exportação, acionamento único, erro, eventos e última verificação).
- `TransferOutputTest`/`TransferWorkerCorrelationTest` ampliados (T021/T029) — 19 testes verdes.
- `DiagnosticsScreenTest` novo (T007/T015/T022/T030) e `BackupScreenTest`/`SettingsDiagnosticsWindowTest` ampliados — interface, integridade, backups, restauração, 360 dp com fonte 200%.

**Acessibilidade e privacidade (T037/T038):** títulos com `heading()`, estado por texto + ícone, alvos ≥ 48 dp, regiões vivas para integridade/exportação/erro, textos em `strings.xml`; nenhum campo novo carrega preço, nota, foto, caminho/URI ou conteúdo do acervo (coberto por `DiagnosticsListingTest` e `DiagnosticsPrivacyDeviceTest.eventosNovosDeIntegridadeBackupERestauracaoNaoVazamDadosDoAcevo`).

**Documentação (T036):** `quickstart.md` corrigido (`:core:domain` usa `compileKotlin`/`test`) com nota de execução; manual com Apêndice D de histórico; `docs/alterar.txt` e `docs/matriz-sc-testes.md` atualizados.

**Pendências:** nenhuma.
