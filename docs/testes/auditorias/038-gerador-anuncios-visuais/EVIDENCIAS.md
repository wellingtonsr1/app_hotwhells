# EVIDÊNCIAS — SPEC 038 — Gerador de anúncios visuais

- **Ambiente:** Linux; JDK 17 (`.tools/jdk-17`); Android SDK (`.tools/android-sdk`); emulador `emulator-5554` (AVD `hotwheels_test`, API 36, `-no-snapshot`); dados fictícios/isolados (nunca dados reais em testes destrutivos)
- **Pasta de evidências:** `evidencias/` no diretório da auditoria
- **Convenção de arquivos:** `evidencias/EV-NNN-<descricao-curta>.<ext>`

## Registros

### EV-001 — Suítes unitárias (domínio, dados e app) aprovadas

- **Data:** 2026-12-31
- **Cenário(s):** `T038-003`, `T038-004`, `T038-007`, `T038-008`, `T038-009`, `T038-011`…`T038-024`, `T038-026`…`T038-028`, `T038-030`, `T038-032`…`T038-035`, `T038-037`, `T038-039`, `T038-041`, `T038-042`, `T038-044`, `T038-046`, `T038-049`…`T038-060`, `T038-062`, `T038-067`…`T038-070`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --no-daemon --console=plain`
- **Resultado obtido:** `BUILD SUCCESSFUL` em 1m29s. Resultados JUnit: domínio 341 testes (0 falhas), dados 615 testes (0 falhas), app 524 testes (0 falhas) — 1.480 testes aprovados. Destaques: `AdvertisementRulesTest` 26 (regras de preço/condição/pagamento/troca/lote, retirada em troca pura, rótulos e sugestões); `AdsImageWriterTest` 4 (dimensões e arte de troca sem preço nos modelos/formatos); `AdsContentMapperTest` 3; `AdvertisementRepositoryImplTest` 25; `MigrationTest` 15 (inclui v8→v9); `AdvertisementClosureBackupTest` 5; `BackupServiceTest` 20; `DatabaseIntegrityTest` (domínio 10 e dados 9); `AdEditorViewModelTest` 45; `AdsListViewModelTest` 12; `ExemplarAdAutoCloseTest` 5; `AdValidationPerformanceTest` 1 (validação/listagem com 10 mil exemplares e 50 mil fotos; operações < 2 s, listagem < 5 s); testes de `feature/duplicates` (auto-close e negociação).
- **Arquivo de evidência:** `evidencias/EV-001-unitarios-ads.log`
- **Observações:** Execução completa dos três módulos; não cobre UI instrumental, permissões Android 8–9 nem inspeção visual.

### EV-002 — Primeira execução instrumental interrompida (emulador encerrou)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-049`…`T038-060` (execução conjunta; não conclusiva)
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=AdEditorNavigationTest,AdClosureFlowTest,AdClosureAccessibilityTest,AdClosureHistoryReceiptTest,AdShareBlockedFlowTest,DuplicatesFlowTest,DuplicatesResponsiveTest,DuplicatesUnchangedTest,ExemplarAdAutoCloseFlowTest,NegotiationRegressionTest,UniqueExemplarWarningTest,BackupIntegrityTest`
- **Resultado obtido:** interrompida no emulador (31/35 testes; 2 falhas; dispositivo `emulator-5554` sumiu e o processo do emulador encerrou). Falhas: `AdClosureFlowTest.desistiDeVenderRetiraSoOAnuncioEPermiteReativar` (nó «Encerrar anúncio» não encontrado) e `DuplicatesUnchangedTest.duplicadosMantemAsMassasEAsAcoes`.
- **Arquivo de evidência:** `evidencias/EV-002-instrumentados-ads.log`
- **Observações:** Não aprovado como evidência de sucesso. Emulador reiniciado e suíte dividida em lotes (EV-004 a EV-009). A falha de `AdClosureFlowTest` não se repetiu no lote aprovado EV-005.

### EV-003 — Segunda execução instrumental interrompida (emulador encerrou)

- **Data:** 2026-12-31
- **Cenário(s):** idem EV-002
- **Comando/procedimento:** mesma classe completa; emulador reiniciado com `-no-snapshot` e `-gpu swiftshader_indirect`.
- **Resultado obtido:** 31/35 testes; 1 falha reprovada (`DuplicatesUnchangedTest`); dispositivo `emulator-5554` sumiu após a falha; log do emulador com erros de color buffer/GPU.
- **Arquivo de evidência:** `evidencias/EV-003-instrumentados-ads.log`
- **Observações:** A falha de `DuplicatesUnchangedTest` foi reproduzida isoladamente (EV-008). Execução em lotes adotada para contornar a queda do emulador.

### EV-004 — Instrumentados: editor e compartilhamento bloqueado (14/14 aprovados)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-009`, `T038-021`, `T038-022`, `T038-024`, `T038-041`, `T038-042`, `T038-049`…`T038-053`, `T038-057`, `T038-059`, `T038-063` (parcial)
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.ads.AdEditorNavigationTest,br.com.diecastcollector.feature.ads.AdShareBlockedFlowTest`
- **Resultado obtido:** `BUILD SUCCESSFUL`; 14/14 testes; 0 falhas. Cobre: cabeçalho sem X e com Voltar/Cancelar/etapas/alvos ≥ 48 dp nas 4 etapas; cartão do exemplar sem série; confirmação de descarte; Voltar (seta e Android) preservando dados; cancelar sem dados retorna direto; troca pura oculta preço/condição/pagamento e mostra aviso (venda mantém controles); cabeçalho em tema claro/escuro e em compacto/médio/expandido; bloqueio de compartilhamento de anúncio retirado/encerrado/fora do acervo.
- **Arquivo de evidência:** `evidencias/EV-004-instrumentados-editor-share.log`
- **Observações:** Executado após reinício limpo do emulador.

### EV-005 — Instrumentados: encerramento e histórico (12/12 aprovados)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-004`, `T038-005`, `T038-056`…`T038-060`, `T038-063` (parcial)
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.ads.AdClosureFlowTest,br.com.diecastcollector.feature.ads.AdClosureAccessibilityTest,br.com.diecastcollector.feature.ads.AdClosureHistoryReceiptTest`
- **Resultado obtido:** `BUILD SUCCESSFUL`; 12/12 testes; 0 falhas. Cobre: encerrar como Vendido conclui venda e retorna com mensagem; Desisti de vender retira só o anúncio e permite reativar; Outro motivo valida descrição; lote pede item `OWNED` e avisa encerramento integral; anúncio legado mostra motivo não informado; alvos ≥ 48 dp e confirmação; erro inline e rolagem com fonte grande; lote lista itens com aviso/rolagem; diálogo adapta a média/expandida; ações de comprovante no histórico (elegível/in elegível).
- **Arquivo de evidência:** `evidencias/EV-005-instrumentados-encerramento.log`
- **Observações:** A falha de `AdClosureFlowTest` vista em EV-002 não se repetiu.

### EV-006 — Instrumentados: fluxos de Duplicados (5/5 aprovados)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-061` (parcial), `T038-068`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.duplicates.DuplicatesFlowTest,br.com.diecastcollector.feature.duplicates.ExemplarAdAutoCloseFlowTest,br.com.diecastcollector.feature.duplicates.NegotiationRegressionTest,br.com.diecastcollector.feature.duplicates.UniqueExemplarWarningTest`
- **Resultado obtido:** `BUILD SUCCESSFUL`; 5/5 testes; 0 falhas. Cobre fluxo de Duplicados, aviso de exemplar único, encerramento automático de anúncios pelo exemplar e regressão de negociação.
- **Arquivo de evidência:** `evidencias/EV-006-instrumentados-duplicados-fluxos.log`
- **Observações:** —

### EV-007 — Instrumentados: responsivo, Duplicados inalterados e backup (interrompido por falha)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-061`, `T038-064` (parcial), `T038-070`
- **Comando/procedimento:** `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=DuplicatesResponsiveTest,DuplicatesUnchangedTest,BackupIntegrityTest`
- **Resultado obtido:** `DuplicatesResponsiveTest` 2/2 aprovados; `DuplicatesUnchangedTest` **REPROVADO** (`ComposeTimeoutException` em `waitForText("Venda concluída.")`, linha 113); execução interrompida antes de concluir a classe. Emulador permaneceu ativo.
- **Arquivo de evidência:** `evidencias/EV-007-instrumentados-responsivo-backup.log`
- **Observações:** Falha reproduzida isoladamente em EV-008 e registrada em `P-004`.

### EV-008 — Reprodução isolada da falha de DuplicadosUnchangedTest

- **Data:** 2026-12-31
- **Cenário(s):** `T038-061`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.duplicates.DuplicatesUnchangedTest`
- **Resultado obtido:** falha determinística (1/1): `ComposeTimeoutException: Condition still not satisfied after 10000 ms` em `DuplicatesUnchangedTest.kt:113` (`waitForText("Venda concluída.")`). Antes disso, o teste já tinha validado a tela de Duplicados (grupos B/C, ausência de A/D, oferta em A, ações por exemplar). A falha ocorre porque, após `Concluir venda`, o app abre a oferta de comprovante da SPEC 040 (`ReceiptOfferDialog`, que exige **Emitir comprovante** ou **Concluir sem comprovante**); o teste espera a mensagem antiga diretamente.
- **Arquivo de evidência:** `evidencias/EV-008-repro-duplicados-unchanged.log`
- **Observações:** Não é falha de regra de Duplicados nem da troca pura; é teste desatualizado após a SPEC 040 (registrado em `P-004`). O teste não foi alterado pela auditoria.

### EV-009 — Instrumentado: integridade de backup (aprovado)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-070`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.transfer.BackupIntegrityTest`
- **Resultado obtido:** `BUILD SUCCESSFUL` em 58s (1/1 teste instrumentado aprovado).
- **Arquivo de evidência:** `evidencias/EV-009-instrumentado-backup.log`
- **Observações:** Complementa `AdvertisementClosureBackupTest` e `BackupServiceTest` (EV-001) para o anúncio de troca.

### EV-010 — Análise documental estática (manual e spec desatualizados)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-066`
- **Comando/procedimento:** leitura dos trechos de `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 41 — Anúncios) e do cabeçalho/clarificações de `specs/038-gerador-anuncios-visuais/spec.md`.
- **Resultado obtido:** manual ainda orienta informar preço, condição e ao menos uma forma de pagamento na etapa 2 sem distinguir troca pura; cabeçalho da spec ainda remete à auditoria v5 de 2026-12-27; clarificação diz «sem bloco de preço na arte» enquanto a arte mostra o rótulo «Disponível para troca» no bloco de destaque. Problemas `P-001`, `P-002` e `P-003`.
- **Arquivo de evidência:** `evidencias/EV-010-trechos-documentacao.txt`
- **Observações:** Evidência documental estática; não substitui teste de UI do manual.

### EV-011 — Reexecução focada de integridade, migração, backup e integrações

- **Data:** 2026-12-31
- **Cenário(s):** `T038-003`, `T038-004`, `T038-005`, `T038-060`, `T038-061` (parcial), `T038-067`, `T038-068`, `T038-069`, `T038-070`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --no-daemon --console=plain --tests "*AdvertisementRulesTest" --tests "*AdvertisementClosureRulesTest" --tests "*DatabaseIntegrityTest" --tests "*MigrationTest" --tests "*AdvertisementRepositoryImplTest" --tests "*AdvertisementClosureBackupTest" --tests "*BackupServiceTest" --tests "*ExemplarAdAutoCloseTest" --tests "*ReceiptMigrationTest" --tests "*ReceiptBackupTest" --tests "br.com.diecastcollector.feature.duplicates.*" --tests "br.com.diecastcollector.feature.ads.*"`
- **Resultado obtido:** `BUILD SUCCESSFUL` em 59s, 0 falhas. No módulo app foram executados 90 testes filtrados: `AdEditorViewModelTest` 45, `AdsListViewModelTest` 12, `NegotiationViewModelAdCloseTest` 12, `NegotiationTypePreselectTest` 7, `ReceiptHistoryActionTest` 6, `ReceiptOfferFlowTest` 4, `ExemplarNegotiationAutoCloseTest` 4. Domínio e dados permanecem com os resultados íntegros de EV-001 (`AdvertisementRulesTest` 26, `AdvertisementClosureRulesTest` 4, `DatabaseIntegrityTest` 10+9, `MigrationTest` 15, `AdvertisementRepositoryImplTest` 25, `AdvertisementClosureBackupTest` 5, `BackupServiceTest` 20, `ExemplarAdAutoCloseTest` 5, `ReceiptMigrationTest` 1, `ReceiptBackupTest` 5 — todos 0 falhas).
- **Arquivo de evidência:** `evidencias/EV-011-integridade-focada.log`
- **Observações:** Cobre integridade referencial (FK bloqueando exclusão de exemplar com anúncio), atomicidade/rollback (falha no histórico em `closeAd` e na reativação), idempotência (toques repetidos, encerramento único), migração v8→v9 com `price_mode` nulo e preservação de dados, backup/restauração do anúncio de troca e integração com negociação/comprovante. Migração reversa (downgrade) não é suportada pelo app; não aplicável.

### EV-012 — Validação visual manual do responsável (captura da arte de troca)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-027` (complemento visual), `T038-036` (parcial)
- **Comando/procedimento:** inspeção visual da captura enviada pelo responsável na conversa (etapa 4 do editor, modelo Esportivo, formato vertical), após instalar o APK release de 2026-12-31 01:15.
- **Resultado obtido:** arte exibe «Diecast Collector», título «Gol Quadrado G1», «Diverplás • 1:18», foto do exemplar, bloco de destaque «Disponível para troca» (sem preço) e bloco «Retirada — Retirada em local combinado • Bayeux/João Pessoa - PB». Sem sobreposição ou corte visível nesse caso.
- **Arquivo de evidência:** captura anexada pelo responsável na conversa (não copiada para `evidencias/`); registrada nesta entrada.
- **Observações:** Cobre somente o modelo Esportivo vertical com esses dados; os demais modelos/formatos, fonte 200%, tema escuro e demais telas não foram inspecionados visualmente.

### EV-013 — Revalidação de P-004: DuplicatesUnchangedTest atualizado

- **Data:** 2026-12-31
- **Cenário(s):** `T038-061`
- **Comando/procedimento:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.duplicates.DuplicatesUnchangedTest` após ajustar o teste para aguardar e tocar **Concluir sem comprovante** na oferta de comprovante da SPEC 040.
- **Resultado obtido:** `BUILD SUCCESSFUL` em 1m27s; 1/1 teste aprovado, 0 falhas. O teste conclui a venda, valida «Venda concluída.» e confirma a saída do grupo B de Duplicados quando resta uma unidade.
- **Arquivo de evidência:** `evidencias/EV-013-revalidacao-duplicados-unchanged.log`
- **Observações:** Histórico da falha preservado em EV-007 e EV-008. Correção aplicada em `app/src/androidTest/java/br/com/diecastcollector/feature/duplicates/DuplicatesUnchangedTest.kt`.

### EV-014 — Revalidação de P-001/P-002/P-003: documentação e spec alinhadas

- **Data:** 2026-12-31
- **Cenário(s):** `T038-066`
- **Comando/procedimento:** atualização de `docs/manual/MANUAL_USUARIO_COMPLETO.md` (etapa 2 de troca pura, lote misto e lote só de troca), do cabeçalho e da clarificação de `specs/038-gerador-anuncios-visuais/spec.md`; execução de `./gradlew :tools:manualgen:test :app:testDebugUnitTest --no-daemon --console=plain --tests "br.com.diecastcollector.feature.help.*" --tests "*Manual*"`.
- **Resultado obtido:** `BUILD SUCCESSFUL` em 55s, 0 falhas nos testes de geração/validação do manual e de ajuda/manual do app. Manual agora explica que, em anúncio só de troca, a etapa 2 chama **Troca**, não pede preço, condição do preço, formas nem condição de pagamento, e a arte mostra «Disponível para troca»; lote misto e lote só de troca descritos. Spec registra a revisão de 2026-12-31, aponta para a AFTC vigente e descreve o bloco de destaque com «Disponível para troca» no lugar do preço.
- **Arquivo de evidência:** `evidencias/EV-014-revalidacao-documentacao.log`, `evidencias/EV-014-diff-correcoes.txt`
- **Observações:** —

### EV-015 — Execução manual: estado vazio de Meus anúncios (APK release, API 36)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-065`
- **Comando/procedimento:** instalação de `app/build/outputs/apk/release/app-release.apk` no `emulator-5554` (API 36) com dados limpos; conclusão do onboarding; Catálogo → Anúncios; captura da tela e do dump de UI via `adb shell uiautomator dump`.
- **Resultado obtido:** tela «Meus anúncios» com títulos «Anúncio em lote» e «Anúncio individual», estado vazio «Nenhum anúncio gerado» e orientação «Marque um exemplar como disponível para venda ou troca e toque em «Gerar anúncio».». Captura e textos salvos.
- **Arquivo de evidência:** `evidencias/EV-015-ui-anuncios-vazio.png`, `evidencias/EV-015-ui-anuncios-vazio.txt`
- **Observações:** Cobre estado vazio real; erros e feedback de sucesso já estavam cobertos por EV-001, EV-004 e EV-005.

### EV-016 — Verificações estáticas: offline, privacidade, contato, parcelas, frete, identidade e nome de arquivo

- **Data:** 2026-12-31
- **Cenário(s):** `T038-025`, `T038-029`, `T038-031`, `T038-036`, `T038-045`, `T038-073`
- **Comando/procedimento:** inspeção do manifesto mesclado release, de `AdsImageWriter.kt`, `AdsContentMapper.kt`, `AdsStyle.kt`, `AdEditorViewModel.kt`, `strings.xml` e da pasta `feature/ads`; combinada com os testes já aprovados em EV-001/EV-004/EV-012.
- **Resultado obtido:** manifesto release sem `INTERNET` e sem `ACCESS_NETWORK_STATE` (removidos com `tools:node="remove"`); nenhuma ocorrência de «parcela» em anúncios; nenhuma ocorrência de frete/transportadora/Correios em textos, regras ou arte de anúncios (apenas comentário de conteúdo proibido e strings de outras features); nome de arquivo `anuncio-<8 primeiros caracteres do id>.jpg`; imagem escrita só com `Bitmap.compress(JPEG)` sem uso de `ExifInterface`; `FileProvider` não exportado com `grantUriPermissions`; `AdsStyle` declara que nenhuma marca de terceiro é desenhada e o writer não contém marcas/logotipos; nenhuma API de conta/telefonia/contatos no editor de anúncios (contato só vem de digitação ou preferência).
- **Arquivo de evidência:** `evidencias/EV-016-verificacoes-estaticas-e-vazio.txt`
- **Observações:** Evidência de ausência por análise estática, complementada por execução dos testes indicados; não substitui inspeção visual de todos os modelos/formatos nem teste em aparelho físico de galeria.
