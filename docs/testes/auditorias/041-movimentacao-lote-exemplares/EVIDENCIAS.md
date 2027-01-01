# EVIDÊNCIAS — SPEC 041 — Movimentação em Lote de Exemplares entre Localizações

- **Ambiente:** AVD `diecast_test` (Google `sdk_gphone64_x86_64`, API 36; `ANDROID_AVD_HOME=.tools/avd`) e suítes JVM (`./gradlew`) com JDK 17 em `.tools/jdk-17`
- **Dados:** dados fictícios/isolados (nunca dados reais em testes destrutivos)
- **Pasta de evidências:** `evidencias/` no diretório da auditoria
- **Convenção de arquivos:** `evidencias/EV-NNN-<descricao-curta>.<ext>`

## Estado

Etapas 1–4 concluídas (2026-12-31/2027-01-01). Evidências `EV-001`…`EV-013` registradas abaixo; 93/93 cenários `APROVADO`. Revalidação em 2027-01-01: `P-001` e `P-002` corrigidos e revalidados com `EV-014`. A seção «Evidências de implementação reaproveitáveis (fora da AFTC)» é histórica e não promove cenários na matriz.

## Evidências da AFTC

### EV-001 — Suíte JVM do app (`:app:testDebugUnitTest`)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-001`–`T041-009` (parcial), `T041-010`–`T041-046` (parcial), `T041-056`–`T041-061` (parcial), `T041-073`–`T041-086` (parcial)
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:test :app:testDebugUnitTest --console=plain`
- **Resultado obtido:** `BUILD SUCCESSFUL`; `:app:testDebugUnitTest` = 546 testes, 0 falhas, 0 erros, 0 puladas (resultados XML). Inclui `LocationBatchMoveViewModelTest` (14), `LocationBatchRulesTest` (8), `ExemplarDetailConflictTest`, `LocationsNameMatchesTest`, `HelpContextualCoverageTest`.
- **Arquivo de evidência:** `evidencias/EV-001-jvm-app.log`
- **Observações:** o mesmo comando manteve `:core:domain:test` e `:core:data:test` em cache/up-to-date; a execução deles está em EV-003.

### EV-002 — Testes instrumentados funcionais (AVD `diecast_test`, API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-001`–`T041-046`, `T041-058`, `T041-059`, `T041-061`, `T041-073`–`T041-086` (ver matriz)
- **Comando/procedimento:** APKs de debug e de teste reinstalados (`./gradlew :app:assembleDebug :app:assembleDebugAndroidTest`; `adb install -r -t ...`); execução por classe com `adb shell am instrument -w -r -e class <classe> br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner` (dados fictícios/semeados pelos próprios testes; AVD `diecast_test`, `ANDROID_AVD_HOME=.tools/avd`, headless).
- **Resultado obtido:** 5 classes, 49 testes, 0 falhas: `LocationContentsBatchSelectionTest` 25/25, `LocationsTest` 8/8, `ExemplarDetailScreenTest` 3/3, `LabelLocationItemsTest` 1/1, `CatalogScreenTest` 12/12 (`OK (…)` em cada classe; código de saída 0).
- **Arquivo de evidência:** `evidencias/EV-002-instrumentados-funcionais.log`
- **Observações:** primeira tentativa com o componente de runner errado falhou antes de rodar qualquer teste (corrigido para `br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`); o `LocationsTest#acoesFrequentesFicamVisiveisEMenuTemMoverExemplaresEExcluir` usa cartão com `exemplarCount = 0` e confirma o item «Mover exemplares» no menu — execução que confirma `P-001`.

### EV-003 — Suíte JVM de domínio e dados (`:core:domain:test`, `:core:data:test`)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-001`–`T041-009`, `T041-027`–`T041-043`, `T041-056`–`T041-060`, `T041-077`, `T041-079`, `T041-081`
- **Comando/procedimento:** `./gradlew :core:domain:cleanTest :core:data:cleanTest :core:domain:test :core:data:test` (domínio 341 em cache de build); `./gradlew :core:data:cleanTestDebugUnitTest :core:data:cleanTestReleaseUnitTest :core:data:testDebugUnitTest :core:data:testReleaseUnitTest` (dados reexecutados)
- **Resultado obtido:** `BUILD SUCCESSFUL`; domínio 341 testes, dados 624 (debug) + 624 (release), 0 falhas, 0 erros, 0 puladas (resultados XML). Inclui `ExemplarRepositoryTest` (`mover exemplar grava localizacao e movimentacao`, `mover com versao desatualizada…`, 6 testes de lote incluindo 1.000 exemplares), `LocationRepositoryTest`, `LocationBatchIntegrityTest` (2).
- **Arquivo de evidência:** `evidencias/EV-003-jvm-core.log`
- **Observações:** `LocationBatchIntegrityTest` também serve à Etapa 3; aqui cobre contagens, ficha e snapshot pós-lote.

### EV-004 — Harness descartável de integridade (Robolectric + Room, banco fictício)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-047`, `T041-049`, `T041-050`, `T041-051`, `T041-052`, `T041-062`–`T041-065`, `T041-066`, `T041-067`
- **Comando/procedimento:** teste temporário `Aftc041Etapa3TempTest` (Robolectric + Room em memória/arquivo temporário, dados fictícios), executado com `JAVA_HOME=.tools/jdk-17 ./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.repository.Aftc041Etapa3TempTest" --console=plain`; o arquivo de teste foi removido do repositório depois da execução e a fonte ficou guardada nesta pasta.
- **Resultado obtido:** `BUILD SUCCESSFUL`; 7/7 testes OK: (1) falha no insert do movimento (trigger `RAISE(ABORT)`) desfaz o lote inteiro; (2) falha na atualização do segundo exemplar desfaz o lote inteiro; (3) exemplar removido antes da confirmação devolve `NotFound` sem gravar nada; (4) interrupção simulada (transação SQL com escritas parciais + `ROLLBACK`) não deixa resíduo; (5) reabertura de banco em arquivo após o lote mantém localização, movimento e histórico; (6) lote preserva linhas reais de anúncio/item, negociação, aquisição e foto (snapshot só muda em `exemplar`, `movement`, `history_entry`); (7) backup após o lote contém `data/exemplar.json`, `data/movement.json` e `data/history_entry.json` com os dados novos, e a restauração devolve vínculo, movimento (origem/destino/observação) e histórico.
- **Arquivo de evidência:** `evidencias/EV-004-harness-etapa3.log`, `evidencias/EV-004-harness-etapa3.kt`
- **Observações:** a morte real do processo não foi simulada (cenários `T041-051` e `T041-087` aprovados por composição; ver matriz); a primeira execução do teste de interrupção falhou por bloqueio do SQLite ao reabrir a conexão ainda com transação aberta e foi refeita com rollback explícito.

### EV-005 — Suíte JVM focada da Etapa 3 (`:core:data:testDebugUnitTest` e `:app:testDebugUnitTest`)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-047`–`T041-049`, `T041-051`, `T041-053`–`T041-055`, `T041-062`–`T041-068`, `T041-087`, `T041-093`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:data:testDebugUnitTest --tests "...LocationBatchIntegrityTest" --tests "...ExemplarRepositoryTest" --tests "...BackupServiceTest" --tests "...ReportRepositoryTest" --tests "...ReportsRepositoryTest" --console=plain`; `./gradlew :app:testDebugUnitTest --tests "...LocationBatchMoveViewModelTest" --tests "...LocationBatchRulesTest" --tests "...LocationsMessageTextTest" --console=plain`.
- **Resultado obtido:** `BUILD SUCCESSFUL`; 0 falhas, 0 erros, 0 puladas. Core (dados): `LocationBatchIntegrityTest` 2/2, `ExemplarRepositoryTest` 17/17, `BackupServiceTest` 20/20, `ReportRepositoryTest` 8/8, `ReportsRepositoryTest` 6/6. App: `LocationBatchMoveViewModelTest` 14/14, `LocationBatchRulesTest` 8/8, `LocationsMessageTextTest` 4/4.
- **Arquivo de evidência:** `evidencias/EV-005-jvm-core.log`, `evidencias/EV-005-jvm-app.log`
- **Observações:** `T041-068` e `T041-093` e a reconciliação de `T041-047`/`T041-048` foram aprovados por composição de testes (registrado na matriz).

### EV-006 — Testes instrumentados da seleção (AVD `diecast_test`, API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-053`, `T041-054`, `T041-055`
- **Comando/procedimento:** APKs de debug/teste já instalados em 2027-01-01; `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationContentsBatchSelectionTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner` (dados semeados pelo próprio teste; AVD `diecast_test`, headless).
- **Resultado obtido:** `OK (25 tests)`; 25/25, 0 falhas. Inclui `rotacaoDuranteSelecaoEProcessamentoMantemEstadoEBotoes` (rotação na seleção e durante o processamento) e `confirmacaoEmAndamentoBloqueiaNovoToque`.
- **Arquivo de evidência:** `evidencias/EV-006-instrumentados-selecao.log`
- **Observações:** mesma classe já executada em EV-002; reexecutada para dar evidência direta aos cenários de rotação/toque duplo da Etapa 3.

### EV-007 — Desempenho da movimentação em lote (AVD `diecast_test`, API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-070`, `T041-071`, `T041-072`
- **Comando/procedimento:** `adb logcat -c`; `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationBatchPerformanceTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`; `adb logcat -d | grep NFR-801` (dados fictícios semeados pelo teste: 1.000 + 100 exemplares).
- **Resultado obtido:** `OK (2 tests)`. Medições NFR-801: abertura do modo com 1.000 exemplares em 392 ms (meta ≤ 1000 ms — cumprida); busca sobre 1.000 em 192 ms (mediana de 3, meta ≤ 300 ms — cumprida); lote de 1.000 em 1148 ms (meta ≤ 10000 ms — cumprida); lote de 100 em 724 ms (meta ≤ 2000 ms — cumprida). O lote de 500 é coberto pelo VM em EV-005 (volume 100/500/1.000 em lote único) por composição.
- **Arquivo de evidência:** `evidencias/EV-007-desempenho.log`, `evidencias/EV-007-desempenho-nfr.log`
- **Observações:** emulador por software (headless); as metas são provisórias (NFR-801) e os números são os do aparelho virtual, não de hardware físico.

### EV-008 — Contraste nos temas claro e escuro (AVD API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-090`
- **Comando/procedimento:** `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationBatchContrastTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`.
- **Resultado obtido:** `OK (1 test)` — pares de contraste do modo de seleção e da confirmação conferidos nos temas claro e escuro (WCAG 2.1).
- **Arquivo de evidência:** `evidencias/EV-008-contraste.log`

### EV-009 — TalkBack ativo (AVD API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-088`
- **Comando/procedimento:** `adb shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService`; `accessibility_enabled 1`; `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationBatchTalkBackTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`; configurações restauradas ao final (`accessibility_enabled 0`, serviço apagado).
- **Resultado obtido:** `OK (1 test)`. Logcat: `servicos=...TalkBackService enabled=true touchExploration=true`; nó da linha com `checkable=true stateDescription=Não selecionado`; `ACTION_CLICK ... retornou=true`; semântica do Compose confirma `Role.Checkbox`, `ToggleableState.On`, `StateDescription=Selecionado`, `LiveRegion.Polite` em «1 selecionado» e `Role.Button` em «Mover 1 exemplar». Sem escuta do áudio do sintetizador (emulador headless).
- **Arquivo de evidência:** `evidencias/EV-009-talkback.log`, `evidencias/EV-009-talkback-logcat.txt`
- **Observações:** as duas primeiras tentativas falharam porque o emulador estava com diálogo de ANR do SystemUI e diálogo de permissão de notificação do TalkBack em foco (árvore de acessibilidade vazia). Depois de dispensar os diálogos e conceder `POST_NOTIFICATIONS` ao TalkBack, o teste passou. Não é defeito da feature.

### EV-010 — Modo avião / offline (AVD API 36)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-069`
- **Comando/procedimento:** `adb shell cmd connectivity airplane-mode enable` (`airplane_mode_on=1`); `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationContentsBatchSelectionTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`; modo avião desligado ao final (`airplane_mode_on=0`).
- **Resultado obtido:** `OK (25 tests)` em 84 s — todo o fluxo de seleção, pesquisa, destino, confirmação, cancelamento, vazio, rotação, tema e fonte funciona sem rede, com dados fictícios.
- **Arquivo de evidência:** `evidencias/EV-010-offline.log`

### EV-011 — Harness descartável de fechamento de lacunas de dados (Robolectric + Room)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-004`, `T041-006`, `T041-009`, `T041-019`, `T041-042`, `T041-043`, `T041-078`, `T041-080`, `T041-092`
- **Comando/procedimento:** teste temporário `Aftc041Etapa4TempTest` (Robolectric + Room em memória, dados fictícios), executado com `JAVA_HOME=.tools/jdk-17 ./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.repository.Aftc041Etapa4TempTest" --console=plain`; arquivo removido do repositório depois (fonte guardada nesta pasta).
- **Resultado obtido:** `BUILD SUCCESSFUL`; 9/9 OK: individual para Sem localização; individual sem observação; individual após lote; condições LOOSE/SEALED/DAMAGED listadas e movidas; A→B→C com 2 movimentos e 2 trilhas; exemplar originalmente sem localização (from NULL); repetir lote movendo de volta; lote após individual; localização arquivada (origem move para destino ativo e Sem localização; destino arquivado bloqueado sem gravar).
- **Arquivo de evidência:** `evidencias/EV-011-harness-etapa4-dados.log`, `evidencias/EV-011-harness-etapa4-dados.kt`

### EV-012 — Harness descartável de cancelamento no VM (JVM do app)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-045`, `T041-046`
- **Comando/procedimento:** teste temporário `Aftc041Etapa4VmTempTest` (fakes em memória), executado com `JAVA_HOME=.tools/jdk-17 ./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.locations.Aftc041Etapa4VmTempTest" --console=plain`; arquivo removido do repositório depois.
- **Resultado obtido:** `BUILD SUCCESSFUL`; 2/2 OK: cancelar a escolha do destino volta a SELECTING mantendo seleção, pesquisa e observação; cancelar a confirmação volta a DESTINATION mantendo seleção, destino e observação, sem chamar o repositório.
- **Arquivo de evidência:** `evidencias/EV-012-harness-etapa4-vm.log`, `evidencias/EV-012-harness-etapa4-vm.kt`

### EV-013 — Harness descartável de UI (sheet individual e aviso de arquivada)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-007`, `T041-092`
- **Comando/procedimento:** teste temporário `Aftc041Etapa4UiTempTest`, compilado com `./gradlew :app:assembleDebugAndroidTest` e executado no AVD API 36 com `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.Aftc041Etapa4UiTempTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`; arquivo removido do repositório depois.
- **Resultado obtido:** `OK (2 tests)`: «Cancelar» no sheet «Mover» fecha o diálogo sem chamar `onMove`; tela de conteúdo com localização arquivada exibe o aviso «Esta localização está arquivada. O conteúdo continua visível.». O APK de teste instalado no AVD contém a classe temporária; o APK do app não foi alterado.
- **Arquivo de evidência:** `evidencias/EV-013-harness-etapa4-ui.log`, `evidencias/EV-013-harness-etapa4-ui.kt`

### EV-014 — Revalidação das correções de P-001 e P-002 (2027-01-01)

- **Data:** 2027-01-01
- **Cenário(s):** `T041-074`, `T041-083` (revalidação após correção de `P-001`); `P-002` (documentação)
- **Comando/procedimento:** após corrigir `LocationsScreen.kt` (menu do cartão oculta «Mover exemplares» quando `exemplarCount = 0`), `LocationContentsViewModel.kt` (flag `mover=true` só inicia o modo se houver exemplares no escopo) e `ItemRepositories.kt` (KDoc de `ExemplarDependents` movido para o tipo correto): `./gradlew :app:testDebugUnitTest --tests "...LocationBatchMoveViewModelTest" --tests "...LocationsViewModelTest" --tests "...LocationsMessageTextTest"`; `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest`; APKs reinstalados no AVD `diecast_test` (API 36); `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.locations.LocationsTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`.
- **Resultado obtido:** JVM: `LocationBatchMoveViewModelTest` 15/15 (inclui novo `abrir com mover em localizacao vazia nao inicia selecao`), `LocationsViewModelTest` 4/4, `LocationsMessageTextTest` 4/4; 0 falhas. Instrumentado: `LocationsTest` 9/9 OK (inclui novo `menuDeLocalizacaoVaziaNaoOfereceMoverExemplares` e o teste de menu com exemplares, atualizado para localização com 2 exemplares). `BUILD SUCCESSFUL`.
- **Arquivo de evidência:** `evidencias/EV-014-revalidacao-jvm.log`, `evidencias/EV-014-revalidacao-instrumentado.log`
- **Observações:** o KDoc de `P-002` foi conferido por leitura do arquivo após a edição; a correção de `P-001` preserva `FR-803` (o item do menu continua existindo quando há exemplares) e atende `BR-824` (em localização vazia o item não aparece e o modo não abre vazio).

## Evidências de implementação reaproveitáveis (fora da AFTC)

| Origem | Conteúdo | Cenários candidatos |
|---|---|---|
| `.tools/spec041-jvm-fechamento.log`, `.tools/spec041-jvm-t094.log` | Suítes JVM (`:core:data:test`, `:core:domain:test`, `:app:testDebugUnitTest`): 887 testes, 0 falhas | `T041-001`…`T041-009`, `T041-010`…`T041-019`, `T041-020`…`T041-026`, `T041-027`…`T041-043`, `T041-044`…`T041-053`, `T041-070`…`T041-072`, `T041-079`, `T041-080`, `T041-081`, `T041-082`, `T041-084`…`T041-086` |
| `.tools/spec041-integridade-teste.log` | `LocationBatchIntegrityTest` (JVM, Robolectric + Room em memória) 2/2 OK: `foreign_key_check` vazio, schema v9, snapshot de todas as tabelas, contagem por localização, observação própria preservada | `T041-036`…`T041-043`, `T041-049`…`T041-052`, `T041-056`…`T041-060`, `T041-065`, `T041-066`…`T041-068`, `T041-077`, `T041-078` |
| `.tools/spec041-selection-tests-fechamento.log` | `LocationContentsBatchSelectionTest` 25/25 OK no AVD API 36 (seleção, pesquisa, destino, confirmação, descarte, vazio, nomes semelhantes, sublocalizações vazias, rotação) | `T041-010`…`T041-033`, `T041-044`…`T041-046`, `T041-051`, `T041-054`, `T041-055`, `T041-073`…`T041-077`, `T041-083`…`T041-086`, `T041-089`, `T041-091`, `T041-092` |
| `.tools/spec041-performance.log` | `LocationBatchPerformanceTest` 2/2 OK: abertura 257 ms; busca 182 ms (mediana, aquecida); lote de 100 em 520 ms; lote de 1.000 em 905 ms | `T041-070`, `T041-071`, `T041-072` |
| `.tools/spec041-contraste-evidencia.txt`, `.tools/spec041-contraste.log` | `LocationBatchContrastTest` 1/1 OK: pares WCAG 2.1 nos temas claro e escuro (menor texto 5,03:1) | `T041-090` |
| `.tools/spec041-talkback-evidencia.txt`, `.tools/spec041-talkback.log` | `LocationBatchTalkBackTest` 1/1 OK com TalkBack ativo (`com.google.android.marvin.talkback/.TalkBackService`): estado, `stateDescription`, `liveRegion`, ação `ACTION_CLICK`; limitação: leitura de árvore do Android no snapshot anterior; sem escuta de áudio | `T041-088` |
| `.tools/spec041-capturas.log`, `build/responsive/capturas/` | `ResponsiveCapturesTest` (9 métodos OK, incluindo `capturasSelecaoClaroEEscuro`): capturas do modo de seleção e da confirmação nos temas claro e escuro | `T041-089`, `T041-090`, `T041-091` |
| `.tools/spec041-regressao-lote-01..14.log`, `.tools/spec041-regressao-lote-99.log` | Regressão instrumentada (183 classes, 838 entradas: 831 ok, 2 falhas pré-existentes, 2 puladas, 3 não executadas) | `T041-001`…`T041-009`, `T041-059`, `T041-060`, `T041-061`…`T041-069`, `T041-079`, `T041-080`, `T041-082` |
| `.tools/spec041-offline.log` | Em modo avião: `LocationContentsBatchSelectionTest` + `LocationBatchContrastTest` = 26/26 OK | `T041-069` |
| `specs/041-movimentacao-lote-exemplares/PROGRESSO.md` | Registro consolidado de todas as etapas de implementação e pendências | Todos |

## Limitações conhecidas do ambiente de implementação

- Testes instrumentados executados em emulador headless (não em aparelho físico); o emulador
  caiu algumas vezes em `ExemplarDetailResponsiveTest` (teste não relacionado à SPEC 041).
- Duas falhas instrumentadas pré-existentes, não relacionadas à SPEC 041:
  `SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao` e
  `HelpSequentialTest#ultimoCapituloNaoTemProximo` (detalhes em
  `docs/correcoes-falhas-regressao-2026-12-31.md`).
- TalkBack validado por semântica e ações de acessibilidade, sem escuta de áudio.
- Morte do processo no meio da execução não foi simulada (T063 parcial; ver `PROGRESSO.md`).
