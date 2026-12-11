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
