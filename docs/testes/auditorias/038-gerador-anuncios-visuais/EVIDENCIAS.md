# EVIDÊNCIAS — SPEC 038 — Gerador de anúncios visuais

- **Ambiente:** Linux; JDK 17 (`.tools/jdk-17`); Android SDK (`.tools/android-sdk`); emulador `emulator-5554` (AVD `hotwheels_test`, API 36, `-no-snapshot`); dados fictícios/isolados (nunca dados reais em testes destrutivos)
- **Pasta de evidências:** `evidencias/` no diretório da auditoria
- **Convenção de arquivos:** `evidencias/EV-NNN-<descricao-curta>.<ext>`

> **Rodada 2 (2027-01-01):** a Etapa 1 foi estática (leitura de spec/código/manual), sem novos arquivos de execução. Evidências da rodada 1 (`EV-001`…`EV-027`) ficam preservadas e valem para os cenários não impactados pela SPEC 042; os novos registros desta rodada começam em `EV-028`.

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

### EV-017 — Execução manual: ação «Gerar anúncio» por oferta e ausência com UNAVAILABLE/não OWNED

- **Data:** 2026-12-31
- **Cenário(s):** `T038-001`, `T038-002`
- **Comando/procedimento:** APK release em API 36; exemplar fictício HW-000001 (`OWNED`, 3 fotos) com oferta alterada em Disponibilidade para SALE, TRADE, BOTH e UNAVAILABLE; detalhe aberto em cada oferta; HW-000002 alterado para status SOLD no banco de teste via `sqlite3` (ambiente isolado, depois restaurado para OWNED).
- **Resultado obtido:** **Gerar anúncio** visível nas três ofertas válidas; em UNAVAILABLE a ação some e aparece «Marque a disponibilidade como venda ou troca para gerar anúncio.»; exemplar SOLD sai da lista ativa (sem detalhe com a ação). Condição em `ExemplarDetailScreen.kt:376` exige `status == OWNED` e oferta SALE/TRADE/BOTH.
- **Arquivo de evidência:** `evidencias/EV-017-detalhe-gerar-anuncio-sale.png`, `evidencias/EV-017-detalhe-gerar-anuncio-sale.txt`, `evidencias/EV-017-detalhe-sem-gerar-anuncio-indisponivel.png`, `evidencias/EV-017-detalhe-gerar-anuncio-observacoes.txt`
- **Observações:** HW-000002 restaurado para OWNED após o teste.

### EV-018 — Execução manual: Catálogo com atalho «Anúncios» e Meus anúncios com lista

- **Data:** 2026-12-31
- **Cenário(s):** `T038-006`
- **Comando/procedimento:** API 36 e API 26; Catálogo → aba «Anúncios» (ao lado de «Duplicados»); captura de Meus anúncios com anúncios individuais e de lote, ações e menu; estado vazio reaproveitado de EV-015.
- **Resultado obtido:** aba «Anúncios» presente ao lado de «Duplicados» no Catálogo; Meus anúncios exibe «Anúncio individual» e «Anúncio em lote», cartões («Gol Quadrado» e «Lote com 2 exemplares») e ações Visualizar/Editar e menu com Compartilhar/Reservar/Encerrar/Histórico.
- **Arquivo de evidência:** `evidencias/EV-018-meus-anuncios-lista.png`, `evidencias/EV-018-meus-anuncios-lista.txt`, `evidencias/EV-018-catalogo-atalho-anuncios-api26.png`
- **Observações:** —

### EV-019 — Execução manual: escolha de foto do próprio exemplar na etapa 1

- **Data:** 2026-12-31
- **Cenário(s):** `T038-010`
- **Comando/procedimento:** API 36; exemplar HW-000001 com 3 fotos (retrato, quadrado e paisagem); editor etapa 1 com Principal selecionada; toque em «Foto 2»; comparação de pixels da prévia.
- **Resultado obtido:** etapa 1 lista apenas Principal, Foto 2 e Foto 3 do exemplar; Principal é o padrão (prévia vermelha, foto de retrato); Foto 2 alterou a prévia para verde (foto quadrada); não existe seletor de fotos de outro exemplar.
- **Arquivo de evidência:** `evidencias/EV-019-editor-etapa1-foto-principal.png`, `evidencias/EV-019-editor-etapa1-foto2.png`, `evidencias/EV-019-editor-etapa2.png`, `evidencias/EV-019-editor-etapa3.png`
- **Observações:** —

### EV-020 — Execução manual: prévias dos 4 modelos × 2 formatos

- **Data:** 2026-12-31
- **Cenário(s):** `T038-038`
- **Comando/procedimento:** API 36; editor etapa 4; capturas de Esportivo, Premium e Promocional (vertical e quadrado) e de Lote (vertical e quadrado), com rolagem para ver o trecho inferior do vertical.
- **Resultado obtido:** nenhum corte, sobreposição ou distorção nas prévias; foto mantém proporção; blocos de preço/pagamento/itens/retirada e texto legíveis nos dois formatos.
- **Arquivo de evidência:** `evidencias/EV-020-esportivo-vertical.png`, `EV-020-esportivo-quadrado.png`, `EV-020-premium-vertical.png`, `EV-020-premium-quadrado.png`, `EV-020-promocional-vertical.png`, `EV-020-promocional-quadrado.png`, `EV-020-promocional-vertical-inferior.png`, `EV-020-lote-vertical.png`, `EV-020-lote-vertical-inferior.png`, `EV-020-lote-quadrado.png`
- **Observações:** Arte validada nos modelos e formatos do editor; troca pura consta em EV-012 e EV-001.

### EV-021 — Execução manual: salvar na galeria e compartilhar offline

- **Data:** 2026-12-31
- **Cenário(s):** `T038-043`
- **Comando/procedimento:** API 36 em modo avião (`cmd connectivity airplane-mode enable`); Salvar no anúncio individual vertical (Esportivo) e no lote quadrado; verificação de arquivo e metadados; Compartilhar pelo menu do anúncio.
- **Resultado obtido:** arquivos `Pictures/DiecastCollector/anuncio-a43b74f2.jpg` (1080×1920) e `anuncio-5d89c0ee.jpg` (1080×1080), JPEG sem EXIF; nova gravação offline também funcionou; seletor do Android abriu com «Sharing image», Quick Share/Print/Drive/Messages etc.
- **Arquivo de evidência:** `evidencias/EV-021-imagem-salva-anuncio-a43b74f2.jpg`, `evidencias/EV-021-imagem-salva-lote-anuncio-5d89c0ee.jpg`, `evidencias/EV-021-seletor-compartilhamento.png`
- **Observações:** —

### EV-022 — Execução manual: permissão de escrita em API 26 e salvamento sem permissão em API 36

- **Data:** 2026-12-31
- **Cenário(s):** `T038-047`, `T038-043` (API 26)
- **Comando/procedimento:** Emulador `hw_test_26` (API 26, x86_64) com `app-debug.apk` (package debug); dados limpos; Salvar sem permissão; negar; Compartilhar; Salvar e permitir.
- **Resultado obtido:** diálogo «Allow Diecast Collector to access photos, media, and files on your device?»; ao negar, mensagem «Permissão negada. Use «Compartilhar» para enviar a imagem.» e seletor do Android abriu com `anuncio-5f529452.jpg`; ao permitir, `WRITE_EXTERNAL_STORAGE: granted=true` e arquivo salvo em `Pictures/DiecastCollector`; em API 36 salvou sem pedir permissão.
- **Arquivo de evidência:** `evidencias/EV-022-api26-dialogo-permissao.png`, `EV-022-api26-apos-negacao.png`, `EV-022-api26-seletor-apos-negacao.png`, `EV-022-api26-apos-permitir.png`
- **Observações:** APK release é arm-only e não instala em API 26 x86_64; usado o APK debug x86_64 do mesmo código.

### EV-023 — Execução manual: foto removida usa espaço reservado «Sem foto»

- **Data:** 2026-12-31
- **Cenário(s):** `T038-048`
- **Comando/procedimento:** API 36; backup e remoção do arquivo da foto escolhida do anúncio salvo no armazenamento interno do app; reabertura do anúncio em Editar até a etapa 1 e a etapa 4.
- **Resultado obtido:** etapa 1 mostra «Sem foto» no lugar da foto; prévia da arte mostra «Sem foto» no painel da foto; sem erro nem quebra dos demais dados; arquivo restaurado depois.
- **Arquivo de evidência:** `evidencias/EV-023-foto-removida-preview.png`, `evidencias/EV-023-foto-removida-etapa1-sem-foto.png`
- **Observações:** O aviso observado é o rótulo «Sem foto» no campo e na arte; não há diálogo/toast adicional.

### EV-024 — Execução manual: tema escuro e fonte 200%

- **Data:** 2026-12-31
- **Cenário(s):** `T038-063`
- **Comando/procedimento:** API 36; `cmd uimode night yes` e `settings put system font_scale 2.0`; capturas de Meus anúncios e das etapas 1–4 do editor; cálculo de contraste dos tokens de `Theme.kt`/`Color.kt`.
- **Resultado obtido:** tema escuro consistente em lista e editor; fonte 200% legível e rolável, sem corte/sobreposição; observada quebra de palavra em «Quantidade» na etapa 2 do lote (`P-005`). Contrastes: texto mínimo 4,60:1 (FlameRed sobre Chalk), onPrimary/primary 5,18:1 no claro e 6,75:1 no escuro, chips selecionados 6,16:1; chips não selecionados no escuro (#B0B0B0 sobre #121212) > 4,5:1; bordas 3,13:1.
- **Arquivo de evidência:** `evidencias/EV-024-tema-escuro-lista.png`, `EV-024-tema-escuro-editor-etapa1.png`, `EV-024-tema-escuro-editor-etapa2.png`, `EV-024-tema-escuro-editor-etapa4.png`, `EV-024-fonte200-meus-anuncios.png`, `EV-024-fonte200-editor-etapa1.png`, `EV-024-fonte200-editor-etapa2.png`, `EV-024-fonte200-editor-etapa3.png`, `EV-024-fonte200-editor-etapa4.png`, `EV-024-fonte200-preview-editor.png`
- **Observações:** TalkBack está instalado no emulador, mas não foi exercitado por áudio (emulador headless); rótulos semânticos foram verificados por `content-desc` nos dumps e alvos ≥48 dp em EV-004/EV-005.

### EV-025 — Execução manual: responsividade (compacto, médio, expandido e paisagem)

- **Data:** 2026-12-31
- **Cenário(s):** `T038-064`
- **Comando/procedimento:** API 36; paisagem (`user_rotation=1`), depois `wm size 1600x2560` + `wm density 320` (≈800 dp, classe média); navegação por Meus anúncios e pelas 4 etapas do editor; restauração de `wm size/density reset`.
- **Resultado obtido:** compacto retrato (411 dp), expandido em paisagem (≈914 dp, duas colunas/painel duplo) e médio (800 dp, duas colunas) sem corte, sobreposição ou rolagem horizontal; conteúdo rolável; insets respeitados.
- **Arquivo de evidência:** `evidencias/EV-025-paisagem-meus-anuncios.png`, `EV-025-paisagem-editor-etapa1.png`, `EV-025-paisagem-editor-etapa2.png`, `EV-025-paisagem-editor-etapa3.png`, `EV-025-paisagem-editor-etapa4.png`, `EV-025-medio-meus-anuncios.png`, `EV-025-medio-editor-etapa1.png`, `EV-025-medio-editor-etapa4.png`
- **Observações:** —

### EV-026 — Medição de tempos: prévia, imagem final e roteiro até a prévia

- **Data:** 2026-12-31
- **Cenário(s):** `T038-071`, `T038-072`
- **Comando/procedimento:** API 36: alternância de modelo (Esportivo/Premium/Promocional) e formato com polling de `screencap` bruto; salvamento com polling de `ls` em `Pictures/DiecastCollector`; roteiro automatizado de Meus anúncios → Anúncio individual → prévia com preferências salvas. API 26 (dados limpos, sem preferências): roteiro do detalhe → Gerar anúncio → prévia com dumps `uiautomator` e IME desativado.
- **Resultado obtido:** troca de prévia 925–951–1004–959 ms (uma medição 1,004 s, dentro da margem de erro da ferramenta); geração+salvamento da imagem final 267 ms; roteiro com preferências 15,27 s; primeiro uso 18,72 s. Todos os tempos incluem latência das ferramentas de auditoria (ADB/uiautomator).
- **Arquivo de evidência:** resultados registrados nesta entrada (saída de terminal); sem arquivo dedicado.
- **Observações:** Medições em emulador, não em aparelho físico de médio porte; nenhum indicador de andamento apareceu porque a prévia renderiza em <1 s.

### EV-027 — Revalidação de P-005: etapa 2 do lote em fonte 200% e fonte normal

- **Data:** 2026-12-31
- **Cenário(s):** `T038-063`
- **Comando/procedimento:** após corrigir `AdEditorScreen.kt` (empilhar preço/quantidade quando `fontScale > 1.3f`), `JAVA_HOME=.tools/jdk-17 ./gradlew :app:assembleDebug :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.ads.AdEditorViewModelTest" --no-daemon --console=plain`; instalação do APK debug em API 36; lote com 2 exemplares `Venda`; etapa 2 capturada em fonte normal (1,0) e em fonte 200% (`settings put system font_scale 2.0`).
- **Resultado obtido:** `BUILD SUCCESSFUL` em 2m12s; `AdEditorViewModelTest` aprovado. Em fonte 200%, «Preço por unidade (R$)» e «Quantidade» ficam empilhados em largura total e «Quantidade» aparece em linha única; em fonte normal permanecem lado a lado como antes.
- **Arquivo de evidência:** `evidencias/EV-027-revalidacao-P005-fonte200.png`, `evidencias/EV-027-revalidacao-P005-fonte-normal.png`
- **Observações:** Evidência anterior da falha preservada em `EV-024-fonte200-editor-etapa2.png`.

## EV-028 — Rodada 2 — Suíte JVM completa (2027-01-01)

- **Comando:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --rerun-tasks --console=plain`
- **Log:** `evidencias/EV-028-rodada2-jvm.log`
- **Resultado obtido:** `BUILD SUCCESSFUL in 2m 40s`; **1518 testes**, 0 falhas, 0 erros, 0 puladas.
- **Destaques:** `AdvertisementRulesTest` 26/26 (9 modelos individuais, lote só Lote); `AdsImageWriterTest` 7/7 (18 combinações, artes distintas, campos vazios/extensos, lote); `AdvertisementRepositoryImplTest` 26/26 (persistência dos novos modelos pelo nome); `AdEditorViewModelTest` 46/46 (troca entre 9 modelos preserva dados sem salvar, recriação de tela).

## EV-029 — Rodada 2 — Instrumentado de anúncios no emulador (2027-01-01)

- **Ambiente:** AVD `diecast_test`, API 36 (`emulator-5554`), headless; dados fictícios.
- **Comando:** `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.ads.AdEditorNavigationTest,br.com.diecastcollector.feature.ads.AdClosureAccessibilityTest,br.com.diecastcollector.feature.ads.AdClosureFlowTest,br.com.diecastcollector.feature.ads.AdClosureHistoryReceiptTest,br.com.diecastcollector.feature.ads.AdShareBlockedFlowTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`
- **Log:** `evidencias/EV-029-rodada2-instrumentado-ads.log`
- **Resultado obtido:** `OK (28 tests)` em 72,9 s; 0 falhas.
- **Cobre:** `noveModelosDisponiveisNaEtapa4EMantemDadosAoTrocar`, `noveModelosCaberEmCelularTabletPaisagemEFonte200` (360/700/1000 dp, paisagem, fonte 200%), tema claro/escuro, alvos ≥48 dp, etapa 4 preservada; regressão de encerramento e compartilhamento de anúncios.

## EV-030 — Rodada 2 — Imagens dos 9 modelos e 2 formatos (2027-01-01)

- **Arquivos:** `evidencias/EV-030-rodada2-*.jpg` (22 imagens: 9 modelos × vertical/quadrado + 4 sem foto).
- **Origem:** renderizações geradas pelo `AdsImageWriter` com os mesmos dados e a mesma foto fictícia (dados fictícios), copiadas das evidências da SPEC 042.
- **Inspeção:** 16 de 22 imagens revisadas visualmente (os 9 modelos em pelo menos um formato, os 6 novos no quadrado, 1 sem foto). Sem texto cortado ou sobreposto; identidades distintas (Racing≠Esportivo, Luxo≠Premium; Futurista, Vintage, Minimalista e Catálogo próprios); nome «Diecast Collector»; sem marca de terceiro. Dimensões conferidas: 1080×1920 ou 1080×1080.

## EV-031 — Rodada 2 — Leitura estática da documentação (2027-01-01)

- **Arquivos lidos:** `docs/manual/MANUAL_USUARIO_COMPLETO.md`, `specs/038-gerador-anuncios-visuais/spec.md`, `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `README.md`.
- **Resultado obtido:** manual lista os 9 modelos e a regra de troca sem perder dados; `spec.md` FR-024/FR-025/SC-003, `plan.md`, `quickstart.md`, contrato de UI e README ainda citam 3 ou 4 modelos. Registrado como `P-006`; `T038-066` `REPROVADO`.

## EV-032 — Rodada 2/Etapa 3 — Integridade e backup (2027-01-01)

- **Comando:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test --tests "*AdvertisementRulesTest*" --tests "*AdvertisementClosureRulesTest*" :core:data:testDebugUnitTest --tests "*AdvertisementRepositoryImplTest*" --tests "*AdvertisementClosureBackupTest*" --tests "*MigrationTest*" --tests "*DatabaseIntegrityTest*" --tests "*ExemplarAdAutoCloseTest*" --tests "*NegotiationRepositoryTest*" --tests "*BackupServiceTest*" --tests "*Aftc038Rodada2TempTest*" --rerun-tasks --console=plain`
- **Log:** `evidencias/EV-032-rodada2-integridade.log`
- **Resultado obtido:** `BUILD SUCCESSFUL in 1m 3s`; 128 testes, 0 falhas — `AdvertisementRulesTest` 26, `AdvertisementClosureRulesTest` 4, `AdvertisementRepositoryImplTest` 26, `AdvertisementClosureBackupTest` 5, `MigrationTest` 15, `DatabaseIntegrityTest` 9, `ExemplarAdAutoCloseTest` 5, `NegotiationRepositoryTest` 16, `BackupServiceTest` 20, `Aftc038Rodada2TempTest` 1 (e `ReceiptMigrationTest` 1).
- **Harness descartável:** fonte preservada em `evidencias/EV-032-harness-integridade.kt`, removido do repositório após a execução. Backup/restauração com SPORT, BATCH, MINIMAL, FUTURISTIC, RACING, VINTAGE, LUXURY e CATALOG; após `RestoreMode.REPLACE`, todos os templates, itens e pagamentos preservados; `PRAGMA foreign_key_check` sem violações e `PRAGMA integrity_check` = `ok`.

## EV-033 — Rodada 2/Etapa 3 — Integrações no app (2027-01-01)

- **Comando:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:testDebugUnitTest --tests "*NegotiationViewModelAdCloseTest*" --tests "*ExemplarNegotiationAutoCloseTest*" --tests "*BackupExclusionTest*" --tests "*ExemplarDetailConflictTest*" --rerun-tasks --console=plain`
- **Log:** `evidencias/EV-033-rodada2-integridade-app.log`
- **Resultado obtido:** `BUILD SUCCESSFUL in 1m 33s`; 23 testes, 0 falhas — `BackupExclusionTest` 2, `ExemplarDetailConflictTest` 5, `ExemplarNegotiationAutoCloseTest` 4, `NegotiationViewModelAdCloseTest` 12.

## EV-034 — Rodada 2 — Revalidação de P-006 (2027-01-01)

- **Correção:** documentação alinhada aos 9 modelos individuais + Lote no lote, com referência à SPEC 042: `specs/038-gerador-anuncios-visuais/spec.md` (FR-024, FR-025, SC-003), `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `contracts/ad-format.md`, `research.md`, `analysis.md`, `tasks.md` e `README.md`.
- **Verificação textual:** busca por «3 modelos», «4 modelos», «quatro modelos» e lista antiga sem resultado residual nos arquivos.
- **Comando:** `JAVA_HOME=.tools/jdk-17 ./gradlew :tools:manualgen:test :app:testDebugUnitTest --tests "*HelpContextualCoverageTest*" --rerun-tasks --console=plain`
- **Log:** `evidencias/EV-034-revalidacao-P006.log`
- **Resultado obtido:** `BUILD SUCCESSFUL in 1m 34s`; 28 testes, 0 falhas (`manualgen`: Args 3, ExtractorsWriter 5, ManifestSections 2, ParserValidator 12; `HelpContextualCoverageTest` 6).
- **Cenário:** `T038-066` → `APROVADO`; `P-006` → `CORRIGIDO` / `REVALIDADO_OK`.
