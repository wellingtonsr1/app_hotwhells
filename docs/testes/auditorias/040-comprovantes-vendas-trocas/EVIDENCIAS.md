# EVIDÊNCIAS — SPEC 040 — Comprovantes de vendas e trocas

- **Ambiente:** emulador Android `emulator-5554` (AVD `hotwheels_test`, API 36); JVM com `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2`
- **Dados:** dados fictícios/isolados (bancos de teste, `freshInstallRule`, Room em memória/migração de teste); nunca dados reais
- **Pasta de evidências:** `evidencias/` no diretório da auditoria
- **Convenção de arquivos:** `evidencias/EV-NNN-<descricao-curta>.<ext>`

Evidências pré-existentes da revisão visual (fora deste diretório, apenas referência):
`specs/040-comprovantes-vendas-trocas/evidencias/revisao-visual/comprovante-venda.png` e `comprovante-troca.png`. Serão reaproveitadas quando o cenário correspondente permitir; a evidência da AFTC deve registrar o comando/execução que valida o cenário.

## Registros

### EV-001 — Análise estática da SPEC 040 e da implementação

- **Data:** 2026-12-30
- **Cenário(s):** todos (planejamento)
- **Comando/procedimento:** leitura de `specs/040-comprovantes-vendas-trocas/{spec.md,plan.md,contracts/*,quickstart.md,PROGRESSO.md}`, `docs/testes/procedimentos/aftc/*`, código de `core/domain`/`core/data`/`app` e testes `*Receipt*`/`NegotiationRegressionTest`
- **Resultado obtido:** matriz completa (68 cenários) e 2 problemas estáticos registrados; nenhum teste de comportamento executado nesta etapa
- **Arquivo de evidência:** `evidencias/EV-001-analise-estatica.txt`
- **Observações:** Etapa 1 concluída; aguarda autorização explícita para a Etapa 2.

### EV-002 — Suítes JVM (domínio, dados e app)

- **Data:** 2026-12-30
- **Cenário(s):** `T040-001`…`T040-068` (parte JVM), `T040-055`
- **Comando/procedimento:** `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain`
- **Resultado obtido:** `:core:domain:test` 331 testes / 0 falhas; `:core:data:testDebugUnitTest` 607 testes / 0 falhas; `:app:testDebugUnitTest` 520 testes / 2 falhas (`HelpContextualCoverageTest`: 45→47 rotas e 35→36 telas). Build falhou apenas pelo app.
- **Arquivo de evidência:** `evidencias/EV-002-jvm-testes.log`
- **Observações:** Falha registrada em `P-003`. Testes unitários de comprovante dentro dessas suítes passaram.

### EV-003 — Testes instrumentados de renderização (core:data)

- **Data:** 2026-12-30
- **Cenário(s):** `T040-009`, `T040-013`, `T040-014`, `T040-023`, `T040-037`, `T040-044`, `T040-045`
- **Comando/procedimento:** `./gradlew :core:data:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...ReceiptPdfPngRendererTest,...ReceiptLayoutSampleTest` no emulador `hotwheels_test` (API 36)
- **Resultado obtido:** 7 testes, 0 falhas. Tempos: `pngGeraPartesNumeradasEm1080` 1,065 s; `cemItensEmPngSemEstouroDeMemoria` 1,24 s; `pdfGeraArquivoValidoComPaginasERessalva` 0,103 s; `fotoCorrompidaViraPlaceholderSemFalhar` 0,113 s; `logotipoInvalidoEOmitidoSemBloquear` 0,113 s; `sampleTrade` 0,176 s; `sampleSale` 0,284 s.
- **Arquivo de evidência:** `evidencias/EV-003-core-data-instrumentado.log`
- **Observações:** XML de resultados em `core/data/build/outputs/androidTest-results/connected/debug/`.

### EV-004 — Testes instrumentados do app (comprovantes e regressão relacionada)

- **Data:** 2026-12-30
- **Cenário(s):** `T040-001`…`T040-068` (fluxos instrumentados) e `T040-055`
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<20 classes de receipts + AdClosureHistoryReceiptTest + NegotiationRegressionTest + ReceiptPreferencesScreenTest + AdClosureFlowTest + AdShareBlockedFlowTest + ExemplarAdAutoCloseFlowTest + BackupIntegrityTest>` em `hotwheels_test` (API 36)
- **Resultado obtido:** 35 testes executados, 32 aprovados, 3 falhas: `AdClosureFlowTest.outroMotivoExigeDescricaoValida` (timeout; passou na reexecução — `P-006`), `ExemplarAdAutoCloseFlowTest.vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar` (timeout aguardando «Venda concluída.» com a oferta aberta — `P-005`) e `BackupIntegrityTest.pacoteValidaComIndiceFtsNoSQLiteReal` (schemaVersion esperado 7, obtido 8 — `P-004`). Todos os testes do pacote `feature.receipts`, `AdClosureHistoryReceiptTest`, `NegotiationRegressionTest`, `ReceiptPreferencesScreenTest` e `AdShareBlockedFlowTest` passaram.
- **Arquivo de evidência:** `evidencias/EV-004-app-instrumentado.log`
- **Observações:** Resultados detalhados no log e no XML gerado (`app/build/outputs/androidTest-results/connected/debug/`).

### EV-005 — Reexecução de AdClosureFlowTest e ExemplarAdAutoCloseFlowTest

- **Data:** 2026-12-30
- **Cenário(s):** `T040-055`, `T040-033`
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...AdClosureFlowTest,...ExemplarAdAutoCloseFlowTest`
- **Resultado obtido:** 6 testes: 5 `AdClosureFlowTest` aprovados (inclusive `outroMotivoExigeDescricaoValida`, 6,901 s); 1 falha reprodutível em `ExemplarAdAutoCloseFlowTest.vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar` (timeout 15 s aguardando «Venda concluída.» enquanto o diálogo de oferta de comprovante está aberto; a mensagem só aparece após «Concluir sem comprovante»).
- **Arquivo de evidência:** `evidencias/EV-005-app-instrumentado-reexecucao.log`
- **Observações:** Confirma que a falha do `AdClosureFlowTest` foi de lote/flakiness (`P-006`) e que a do `ExemplarAdAutoCloseFlowTest` é reprodutível (`P-005`).

### EV-006 — Verificação do pacote de ajuda/manual

- **Data:** 2026-12-30
- **Cenário(s):** `T040-056`
- **Comando/procedimento:** `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :app:verifyManualHelp --console=plain`
- **Resultado obtido:** BUILD SUCCESSFUL — pacote de ajuda confere com a fonte (hash `643a3aed...c0807`) e com o commit `d0d20a3`.
- **Arquivo de evidência:** `evidencias/EV-006-verifica-manual.log`
- **Observações:** Complementa `ReceiptManualCoverageTest` (EV-002, aprovado). O teste `HelpContextualCoverageTest` falha por contagens fixas (`P-003`).

### EV-007 — Etapa 3 — integridade, migração e revisão da restauração

- **Data:** 2026-12-30
- **Cenário(s):** `T040-022`, `T040-042`, `T040-054`, `T040-057`, `T040-058`, `T040-060`, `T040-024`, `T040-026`, `T040-063`
- **Comando/procedimento:** reuso de execuções válidas de `EV-002` (`:core:data:testDebugUnitTest`, 607 testes, 0 falhas: `ReceiptMigrationTest`, `MigrationTest`, `ReceiptDaoTest`, `ReceiptRepositoryTest`, `ReceiptRecoveryTest`, `ReceiptFailureHandlingTest`, `ReceiptPreservationTest`, `NegotiationSnapshotRecorderTest`, `ReceiptFileStoreTest`, `ReceiptBackupTest`, `DatabaseIntegrityTest`, `BackupServiceTest`) e `EV-004`; revisão estática de `FileBackupService` (linhas 190–300 e 930–1000).
- **Resultado obtido:** integridade transacional, concorrência, imigração 7→8, backup de conteúdo e vínculo inválido reportado sem apagar dados aprovados. Restauração de backup com comprovantes/vínculo inválido não tem teste automatizado e não foi executada → `T040-022`/`T040-042` `NÃO EXECUTADO`, `P-007`.
- **Arquivo de evidência:** `evidencias/EV-007-integridade-revisao.txt`
- **Observações:** Nenhum código ou dado real alterado; nenhum novo teste executado além dos já registrados em `EV-002`/`EV-004`.

### EV-008 — UI com fonte 200% e tema escuro

- **Data:** 2026-12-30
- **Cenário(s):** `T040-050`, `T040-051`, `T040-052`
- **Comando/procedimento:** emulador `hotwheels_test` (API 36) com `font_scale=2.0` e `cmd uimode night yes`; `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<ReceiptSaleFlowTest,ReceiptTradeFlowTest,ReceiptOptionsFlowTest,ReceiptHistoryFlowTest,ReceiptPreservationFlowTest,ReceiptAccessibilityTest,ReceiptWindowClassTest,ReceiptPreferencesScreenTest>`; configuração restaurada para `font_scale=1.0` e `night no`.
- **Resultado obtido:** 16 testes executados, 16 aprovados, 0 falhas. Amostras PNG de venda e troca conferidas com fundo branco (255,255,255).
- **Arquivo de evidência:** `evidencias/EV-008-fonte200-tema-escuro.log` e `evidencias/EV-008-resultado-ui.txt`
- **Observações:** Não executadas: inspeção visual manual de corte/sobreposição, medição de alvos ≥ 48 dp, TalkBack falado, ordem de foco e contraste ≥ 4.5:1 (`T040-052` permanece `NÃO EXECUTADO`).

### EV-009 — Revalidação — suítes JVM

- **Data:** 2026-12-30
- **Cenário(s):** `T040-022`, `T040-041`, `T040-042`, `T040-047`, `T040-055`; problemas `P-001`…`P-008`
- **Comando/procedimento:** `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain`
- **Resultado obtido:** BUILD SUCCESSFUL — domínio 332 testes / 0 falhas; dados 609 / 0; app 520 / 0. Novos testes: `ReceiptBackupTest` (restauração preserva comprovantes/revisões/preferências/logotipo/foto; vínculo inválido remove só o inválido e avisa) e `ReceiptContentBuilderTest` (data sem hora 00:00 aparece só como data). `HelpContextualCoverageTest` e `BackupServiceTest` verdes.
- **Arquivo de evidência:** `evidencias/EV-009-revalidacao-jvm.log`
- **Observações:** `P-008` encontrado e corrigido durante a revalidação (`FileBackupService`).

### EV-010 — Revalidação — testes instrumentados do app

- **Data:** 2026-12-30
- **Cenário(s):** `T040-001`…`T040-068` (fluxos instrumentados), `T040-055`
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<20 classes de receipts + AdClosureHistoryReceiptTest + NegotiationRegressionTest + ReceiptPreferencesScreenTest + AdClosureFlowTest + ExemplarAdAutoCloseFlowTest + BackupIntegrityTest + AdShareBlockedFlowTest>` em `hotwheels_test` (API 36)
- **Resultado obtido:** 35 testes executados, 35 aprovados, 0 falhas (BUILD SUCCESSFUL, 2m30s), incluindo `BackupIntegrityTest`, `ExemplarAdAutoCloseFlowTest` e `AdClosureFlowTest`.
- **Arquivo de evidência:** `evidencias/EV-010-revalidacao-instrumentado.log`
- **Observações:** `P-004`, `P-005` e `P-006` revalidados nesta execução.

### EV-011 — Fechamento — suítes JVM finais

- **Data:** 2026-12-30
- **Cenário(s):** `T040-017`, `T040-030`, `T040-040`, `T040-052`; problemas `P-002`, `P-008`, `P-009`
- **Comando/procedimento:** `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain`
- **Resultado obtido:** BUILD SUCCESSFUL — domínio 334 testes / 0 falhas; dados 610 / 0; app 522 / 0. Novos testes verdes: cancelamento do seletor PDF e recusa de permissão (`ReceiptOptionsViewModelTest`); troca com valor zero e contraste das cores (`ReceiptContentBuilderTest`); valor negativo inválido no legado (`NegotiationSnapshotRecorderTest`).
- **Arquivo de evidência:** `evidencias/EV-011-fechamento-jvm.log`
- **Observações:** Nenhuma falha.

### EV-012 — Fechamento — testes instrumentados de comprovantes (API 36)

- **Data:** 2026-12-30
- **Cenário(s):** `T040-029`, `T040-052` e fluxos de comprovantes
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<todas as 11 classes *Test de feature/receipts>` em `hotwheels_test` (API 36); animações em 0 durante a execução e restauradas para 1.
- **Resultado obtido:** 26 testes executados, 25 aprovados, 1 pulado (teste exclusivo de Android 8), 0 falhas (BUILD SUCCESSFUL, 1m41s). Inclui impressão nativa via `PrintManager` com PDF real, alvos ≥ 48 dp, erro como estado vivo e o teste de permissão pulado por não se aplicar ao API 36.
- **Arquivo de evidência:** `evidencias/EV-012-fechamento-receipts-api36.log`
- **Observações:** `P-010` corrigido (linha de opção com 48 dp e papel `Switch`).

### EV-013 — Fechamento — Android 8 (API 26): permissão e impressão

- **Data:** 2026-12-30
- **Cenário(s):** `T040-029`, `T040-030`; problema `P-009`
- **Comando/procedimento:** AVD `hw_test_26` (API 26); APKs `app-debug.apk` e `app-debug-androidTest.apk` via adb; `am instrument` nos testes de `ReceiptDeliveryFlowTest` com permissão revogada, só WRITE, WRITE+READ e com o serviço `com.android.printspooler`.
- **Resultado obtido:** sem permissão → falha segura (`OK (1 test)`); só WRITE → `FileNotFoundException (Permission denied)`; READ+WRITE → salva em `Pictures/DiecastCollector` e lê de volta (`OK (1 test)`); impressão nativa → `OK (1 test)`.
- **Arquivo de evidência:** `evidencias/EV-013-fechamento-android8.txt`
- **Observações:** A falha com só WRITE gerou `P-009`; a tela passou a pedir READ+WRITE em API < 29. Diálogo de permissão do sistema não foi clicado manualmente.

### EV-014 — Fechamento — acessibilidade com TalkBack ativo

- **Data:** 2026-12-30
- **Cenário(s):** `T040-052`
- **Comando/procedimento:** `ReceiptAccessibilityTest` em `hotwheels_test` (API 36) com `enabled_accessibility_services = com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService` e `accessibility_enabled = 1`; `dumpsys accessibility` mostrou TalkBack ligado com `FEEDBACK_SPOKEN`.
- **Resultado obtido:** 6 testes executados, 6 aprovados, 0 falhas (BUILD SUCCESSFUL, 1m): rótulos, resumo textual, alvos ≥ 48 dp, erro como estado vivo e diálogo de oferta.
- **Arquivo de evidência:** `evidencias/EV-014-fechamento-talkback-ativo.log`
- **Observações:** A fala do TalkBack e a ordem de foco percebida por áudio não foram ouvidas manualmente; a semântica que o TalkBack consome foi exercitada com o serviço ativo.

### EV-015 — Fechamento complementar — `T040-043` (500 itens)

- **Data:** 2026-12-30
- **Cenário(s):** `T040-043`
- **Comando/procedimento:** teste novo `quinhentos itens com nomes e codigo longos quebram sem sair da pagina` em `ReceiptLayoutEngineTest`; suítes JVM `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain`.
- **Resultado obtido:** BUILD SUCCESSFUL — domínio 334/0 falhas; dados 611/0; app 522/0. Com 500 itens, nome longo no primeiro e código longo no último, nos alvos PDF A4 e PNG 1080: todos os 500 itens aparecem uma vez, código longo presente, rodapé numerado e ressalva em toda página, alturas dentro do limite e operações dentro da página, sem «null».
- **Arquivo de evidência:** `evidencias/EV-015-fechamento-043-jvm.log`
- **Observações:** Nenhuma falha; limite de 500 itens respeitado.

### EV-016 — Verificação de estado da auditoria (2026-12-31)

- **Data:** 2026-12-31
- **Cenário(s):** todos (verificação de impacto; nenhum cenário reaberto)
- **Comando/procedimento:** `git log` e `git diff --name-status` entre o baseline `d0d20a3`, o commit `228ded2` (que consolidou as correções auditadas) e o HEAD `9fb077c`, limitados a código, testes e specs.
- **Resultado obtido:** nenhum arquivo de código, teste ou spec da SPEC 040 foi alterado após `228ded2`. O commit `9fb077c` alterou apenas 2 testes instrumentados de `feature/catalog` (SPEC 039) e registros da auditoria da SPEC 039/índice. A auditoria fechada em 2026-12-30 permanece válida, sem cenários que voltem a `NECESSITA REVALIDAÇÃO`. A suíte unitária de 2026-12-31 (EV-022 da 039) passou com 2095 execuções e 0 falhas; 16 classes instrumentadas (EV-035 da 039) passaram com 47 testes e 0 falhas, incluindo `AdClosureReceiptFlowTest` e `ReceiptHistoryFlowTest`.
- **Arquivo de evidência:** `evidencias/EV-016-verificacao-estado-2026-12-31.txt`
- **Observações:** Verificação de estado sem execução de nova rodada. Nenhum código, spec ou teste da SPEC 040 foi alterado.
