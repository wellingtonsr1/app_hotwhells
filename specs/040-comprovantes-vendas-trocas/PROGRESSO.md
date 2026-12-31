# Progresso — SPEC 040 Comprovantes de Vendas e Trocas

**Atualizado**: 2026-12-30

## Estado atual

- **Etapa**: especificação, planejamento técnico e `tasks.md` concluídos; decisões D-040-01…D-040-16 aprovadas e pesquisa técnica R-040-01…R-040-10 registrada; aguardando autorização expressa de implementação.
- **Implementação**: não iniciada (bloqueada por instrução e por aprovação pendente).
- **Auditoria AFTC**: não executada.
- **Commit/push/merge**: não realizados.

## Documentos analisados (reaproveitar na retomada)

- `AGENTS.md`, `specs/AGENTS.md`, `.specify/memory/constitution.md`
- `specs/007-negociar-qualquer-exemplar/spec.md`
- `specs/038-gerador-anuncios-visuais/spec.md` + `plan.md` + `data-model.md` + checklists/contratos
- `specs/039-integracoes-anuncios-negociacoes/spec.md` + contratos
- Código: entidades `NegotiationEntity`, `NegotiationEventEntity`, `ExemplarEntity`, `PhotoEntity`; `AppDatabase` v7; `DuplicateRepositories`; `NegotiationScreen`/`NegotiationViewModel`/`NegotiationHistoryScreen`; `FinanceDao`/`FinanceRepositoryImpl`; `FileBackupService`; `PdfReportWriter`/`PdfLabelWriter`/`ReportExport`/`LabelPrint`; `AdImageSaver`/`AdShareLauncher`/`FichaShareLauncher`; `SettingsScreen`; `Help*`/`docs/manual`; AFTC em `docs/testes/procedimentos/aftc/README.md`.

## Criados nesta etapa

- `specs/040-comprovantes-vendas-trocas/spec.md`
- `specs/040-comprovantes-vendas-trocas/plan.md`
- `specs/040-comprovantes-vendas-trocas/research.md`
- `specs/040-comprovantes-vendas-trocas/data-model.md`
- `specs/040-comprovantes-vendas-trocas/quickstart.md`
- `specs/040-comprovantes-vendas-trocas/tasks.md` (96 tarefas; 10 fases)
- `specs/040-comprovantes-vendas-trocas/analysis.md` (análise G5; 11 achados corrigidos)
- `specs/040-comprovantes-vendas-trocas/contracts/ui-contract.md`
- `specs/040-comprovantes-vendas-trocas/contracts/receipt-format.md`
- `specs/040-comprovantes-vendas-trocas/checklists/requirements.md`
- `specs/040-comprovantes-vendas-trocas/PROGRESSO.md`

## Alterados nas etapas documentais

- `specs/040-comprovantes-vendas-trocas/spec.md` (status e procedência)
- `specs/040-comprovantes-vendas-trocas/research.md` (R-040-01…R-040-10)
- `specs/040-comprovantes-vendas-trocas/data-model.md` (`request_id` e notas de schema/backup/exclusão)
- `specs/040-comprovantes-vendas-trocas/checklists/requirements.md` (checklist 21/21)

## Alterados nesta etapa

- Nenhum. (Não alterar `AGENTS.md`, Constituição, SPECs anteriores, código ou build.)

## Decisões aprovadas

- **Decisões arquiteturais D-040-01…D-040-16 aprovadas integralmente em 2026-12-30**, com as recomendações técnicas propostas (ver `research.md`).
- Aprovações de negócio já estão na SPEC: emissão opcional, sem criar nova modalidade, sem invenção de dados, valor estimado por avaliação, participantes desligados por padrão, foto principal, oferta em todos os fluxos e identidade do colecionador + contraparte.
- **Clarificações aprovadas em 2026-12-30** (5 perguntas): (1) valor estimado na troca vem da última avaliação registrada de cada exemplar até a data da negociação, congelada com a data; diferença só com os dois lados; valor da negociação separado como «valor informado»; (2) somente participantes ficam desligados por padrão no comprovante; (3) foto do comprovante é a principal (ou primeira disponível, ou alternativa visual); (4) oferta de comprovante aparece em todos os fluxos de conclusão, inclusive «Encerrar anúncio», antes de voltar; (5) participantes: identidade do colecionador (Ajustes) + contraparte da negociação, com papéis conforme venda/troca.

## Decisões pendentes

- Nenhuma decisão arquitetural pendente. D-040-01…D-040-16 aprovadas.
- Planejamento concluído em 2026-12-30 (`plan.md`, `contracts/`, `quickstart.md`).
- Tarefas geradas em 2026-12-30 (`tasks.md`: T001–T096, fases Setup, Foundational, US1–US7, Polish).
- Análise G5 concluída em 2026-12-30 (`analysis.md`): 1 achado crítico, 3 altos, 3 médios e 4 baixos, todos corrigidos nos artefatos.
- Pendente: autorização expressa antes de implementar.

## Questões abertas

- D-040-04: se a cópia da foto falhar por espaço, confirmar política (recomendado: não falhar a conclusão; marcar `photo_unavailable` e permitir placeholder).
- D-040-09: definir altura máxima por parte PNG no planejamento/teste (proposta: 2000–4000 px).
- Clarificações de negócio de 2026-12-30 aplicadas; ver `spec.md` seção Clarifications.
- D-040-12: confirmar logotipo em `app_setting` (base64 limitado) versus arquivo privado incluído no backup.
- Verificar no planejamento se as opções técnicas de exibição (código, série, escala, cor, variante, condição) devem ficar agrupadas em «Detalhes do exemplar».

## Próxima ação

1. Decisões D-040-01…D-040-16 aprovadas, planejamento técnico e tarefas concluídos em 2026-12-30.
2. Obter autorização expressa de implementação.
3. Executar `tasks.md` na ordem Setup → Foundational → US1 (MVP) → US2 → US3 → US5 → US4 → US6 → US7 → Polish.

## Pendências técnicas registradas no plano

- Foto no snapshot: falha de cópia não falha a conclusão; marca `photo_unavailable` (R-040-04).
- PNG extenso: até 4000 px de altura por parte (R-040-01).
- Logotipo: `app_setting` + cópia congelada por revisão (R-040-07).
- Opções técnicas agrupadas em «Detalhes do exemplar» na pré-visualização (R-040-10).

## Retomada

- Ler primeiro este arquivo, `checklists/requirements.md` e a seção «Decisões pendentes de aprovação» de `spec.md`.
- Não reler integralmente o código já analisado sem necessidade.
- Não considerar nenhuma decisão pendente como aprovada.
- Não iniciar implementação, migração, testes destrutivos, commit, push ou merge sem autorização expressa.


## Implementação (2026-12-30)

**Autorização**: implementação iniciada por invocação direta do skill `speckit-implement`.

**Entregue (código)**:
- Domínio: `ReceiptModels.kt`, `ReceiptRules.kt`, `ReceiptContentBuilder.kt`, `ReceiptRepository.kt`.
- Dados: schema 8 aditivo (4 tabelas + `MIGRATION_7_8`), `ReceiptDao`, `ReceiptFileStore`,
  `ReceiptTempCleaner`, `NegotiationSnapshotRecorder`, `ReceiptRepositoryImpl` (preview
  somente leitura, emissão idempotente com retry e revisões, preferências JSON, limpeza
  total), `ReceiptLayoutEngine` (PDF A4/PNG 1080 paginados), `ReceiptPdfPngRenderer`
  (`PdfDocument`/Bitmap, recurso a caminho atual de foto na prévia legada).
- Backup/integridade: `ReferencedImagePaths`, `FileBackupService` (fotos/logotipos
  congelados no backup, restauração/merge, validação com aviso de vínculo inválido),
  `DataControlRepositoryImpl` (terceiro parâmetro opcional `receiptFileStore`).
- App: oferta pós-conclusão (`ReceiptOfferDialog`), `ReceiptPreviewViewModel/Screen`,
  `ReceiptShareLauncher`, `ReceiptImageSaver`, `ReceiptPrint`, `ReceiptPreferencesViewModel/Screen`,
  linha **Comprovantes** em Ajustes, rotas `receipts/{negotiationId}` e `settings/receipts`,
  retorno ao fluxo de origem (inclui Meus anúncios), ação contextual no histórico,
  limpeza de cache na abertura (`DiecastApp`).
- Manual/ajuda: capítulo 42 «Comprovantes» com bloco `help` (`tela: receipts/{negotiationId}`,
  `cobre: settings/receipts`), grupo editorial em `tools/manualgen`, entradas em
  `INDICE_FUNCIONALIDADES.md`/`MATRIZ_COBERTURA.md`, `:app:generateManualHelp` passou
  (41 tópicos). `docs/dependencias.md` e matriz de rastreabilidade em
  `docs/testes/matrizes/040-comprovantes-vendas-trocas.md`.

**Testes executados (JVM/Robolectric)**:
- `:core:domain:test --tests "...Receipt*"` — 38 testes, OK.
- `:core:data:testDebugUnitTest` (receipt.*, ReceiptFileStoreTest, ReceiptBackupTest,
  ReceiptMigrationTest, ReceiptDaoTest) — OK (39 + 3 + backup).
- `:app:testDebugUnitTest` (feature.receipts.*, ReceiptHistoryActionTest,
  ReceiptOfferFlowTest, NegotiationViewModelAdCloseTest, ExemplarNegotiationAutoCloseTest) — OK.

**Correções encontradas pelos testes**:
- `ReceiptLayoutEngine.wrap` apagava o texto acumulado a cada palavra; corrigido.
- `ReceiptRepositoryImpl.emit` apagava o logotipo promovido no sucesso; corrigido.

**Testes instrumentados executados no emulador `hotwheels_test` (API 36)**:
- `:core:data:connectedDebugAndroidTest` — `ReceiptPdfPngRendererTest`: 5 testes, OK.
- `:app:connectedDebugAndroidTest` — `ReceiptSaleFlowTest` + `ReceiptHistoryFlowTest`:
  5 testes, OK.

**Fechamento (2026-12-30, continuação)**:
- T075: integridade reporta vínculos inválidos de comprovante sem apagar dados; teste em
  `DatabaseIntegrityTest` OK.
- T076/T085/T086: botão **Tentar novamente** quando a prévia falha; aviso de legado e
  bloqueio sem ações já presentes; limpeza de cache na abertura e recuperação testadas em
  `ReceiptRecoveryTest` OK.
- T078: `ReceiptRecoveryTest` OK. T093: `ReceiptManualCoverageTest` OK.
- Testes instrumentados executados no emulador `hotwheels_test` (API 36):
  - `ReceiptSaleFlowTest` (2), `ReceiptHistoryFlowTest` (3);
  - `ReceiptTradeFlowTest` (2), `ReceiptOptionsFlowTest` (2),
    `ReceiptDeliveryFlowTest` (3), `ReceiptPreservationFlowTest` (2),
    `ReceiptWindowClassTest` (1), `ReceiptAccessibilityTest` (2),
    `ReceiptOfflinePrivacyTest` (2), `ReceiptPreferencesScreenTest` (2),
    `NegotiationRegressionTest` (1) — todos OK após correção do teste de opções.
  - `ReceiptPdfPngRendererTest` (core): 5 OK.
- Regressão JVM: `MigrationTest` e `AdvertisementClosureBackupTest` atualizados para a
  migração 7→8; testes JVM de comprovante/backup/integridade/negociação passaram.
- Suíte JVM final filtrada: sem falhas (domínio, dados, app).

**Extensão 040-A — acesso pelo histórico de encerramento (2026-12-30, aprovada)**:
- Projeção somente leitura em `AdvertisementClosure` (`receiptEligible`, `hasReceipt`) e
  `AdvertisementRepositoryImpl.closuresFor` usando `ReceiptRules.eligibility` e
  `negotiation_receipt` existente; sem migração e sem escrita em anúncio/encerramento/
  exemplar/acervo/financeiro.
- Ação **Emitir comprovante** / **Ver comprovante** em `AdClosureHistoryDialog`
  (`closureReceiptAction`, tag `receipt_closure_action_{closureId}`); callback
  `onOpenReceipt` em `AdsListScreen`/`AppNavHost` para `receipts/{negotiationId}`. O
  histórico é recarregado ao abrir o diálogo e ao voltar da tela de comprovante, mantendo
  o diálogo aberto e o restante do fluxo de anúncios igual.
- Testes: JVM `AdvertisementRepositoryImplTest` (2 novos) e `ReceiptHistoryActionTest`
  (2 novos) OK; emulador `hotwheels_test` API 36: `AdClosureHistoryReceiptTest` (3) +
  `AdClosureReceiptFlowTest` (1, fluxo completo com exemplar `SOLD` fora do acervo ativo)
  OK; regressão `AdClosureFlowTest` (5) OK após ajustar o fluxo à oferta pós-conclusão.
- Manual cap. 42, `tasks.md` (T097–T103), `plan.md` (extensão marcada como implementada),
  matriz de rastreabilidade e este arquivo atualizados.

**Limitações ainda não verificadas em aparelho**:
- TalkBack manual, rotação/paisagem, fonte 200%, tema escuro visual e permissões
  Android 8–9. Os testes instrumentados de 4 arquivos existentes ajustados para a
  migração 7→8 compilaram, mas não foram executados nesta rodada.
- `ReceiptPerformanceTest` mede tempo em JVM, não em aparelho de referência.

## Revisão visual dos comprovantes (2026-12-30)

**Etapas**: 1 Análise OK; 2 Planejamento OK; 3 Comprovante de venda OK; 4 Comprovante de troca OK; 5 Exportação OK; 6 Testes OK; 7 Documentação OK.

**Alterações visuais e regras de apresentação**:
- Cabeçalho de marca preto com logo oficial do app (recorte da arte do ícone em `core/data/src/main/resources/br/com/diecastcollector/data/receipt/brand_logo.png`, carregado pelo renderizador via `ReceiptDocument.APP_LOGO_PATH`), nome «Diecast Collector», slogan «Sua coleção. Sua garagem», bandeira quadriculada e filete vermelho; imagem proporcional (`contain`).
- Título/subtítulo centralizados. Identidade do emissor em cartão claro com rótulos (Nome de exibição, Nome da coleção, Nome comercial/apelido); campos vazios/nulos não aparecem.
- Data da Negociação e Horário em cartões lado a lado com ícones; Nº do Comprovante em cartão largo, em linha única. O UUID da negociação não aparece no documento público nem no resumo acessível; o vínculo interno permanece no snapshot/comprovante/revisão.
- Itens: cartão com foto à esquerda (proporção preservada; «Sem foto» quando ausente) e dados à direita; Modelo em destaque; linhas com rótulo discreto e valor em destaque; atributo ausente é omitido.
- Venda: resumo «Valor registrado da negociação» em faixa vermelha. Troca: estimativas em cartões claros; «Valor informado na negociação» (nota «Complemento informado») em faixa vermelha, sem afirmar pagamento.
- Revisão: a primeira emissão não exibe «rev. 1»; revisão > 1 aparece de forma discreta no rodapé e no cabeçalho mínimo das páginas seguintes. A pré-visualização e o feedback de emissão também só mostram revisão quando > 1.
- Rodapé: ressalva obrigatória, `Comprovante <código> · [rev. N · ]Página/Parte X de Y`, faixa escura com bandeira, marca e data (com rev. N quando > 1); sem UUID.
- Aviso de snapshot legado não é mais desenhado duas vezes quando presente em `legacyNotice` e em bloco `Notice`.

**Regras existentes analisadas (não alteradas)**:
- Revisão: `FR-726` e `ReceiptRepositoryImpl.emit` mantêm nova revisão imutável a cada emissão confirmada; a mudança de incremento exigiria alterar regra de negócio/contrato de idempotência e foi mantida. Só a apresentação foi suavizada.
- Horário da venda: `closeSale` grava a data escolhida (sem hora) à meia-noite local; o comprovante mostra o `closed_at` registrado. Regra de negócio/financeiro preservada; o horário 00:00 em venda com data explícita permanece como limitação conhecida.
- Complemento da troca: o modelo atual não registra sentido (pago/recebido); mantidos os rótulos aprovados «Valor informado na negociação» e «Complemento informado», sem inventar pagador.

**Componentes reutilizados**: `ReceiptModels`, `ReceiptContentBuilder`, `ReceiptRules`, `ReceiptLayoutEngine`, `ReceiptPdfPngRenderer` (mesmo motor para prévia, PDF, PNG, compartilhamento e impressão), `ReceiptFileStore`, telas/fluxos existentes de pré-visualização, salvar, compartilhar e imprimir. Sem migração de banco, sem nova dependência.

**Arquivos modificados**:
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ReceiptModels.kt`
- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptLayoutEngine.kt`
- `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptPdfPngRenderer.kt`
- `core/data/src/main/resources/br/com/diecastcollector/data/receipt/brand_logo.png` (novo)
- `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt`
- `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt`
- `app/src/main/res/values/strings.xml`
- Testes: `ReceiptLayoutEngineTest.kt`, `ReceiptContentBuilderTest.kt`, `ReceiptTradeContentTest.kt`
- Documentação: `contracts/receipt-format.md`, `PROGRESSO.md`, `docs/testes/matrizes/040-comprovantes-vendas-trocas.md`

**Testes executados (JVM/Robolectric)**:
- `:core:domain:test --tests "br.com.diecastcollector.domain.usecase.Receipt*"` — OK (30 testes na pasta de resultados).
- `:core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.receipt.*"` e `--tests "*Receipt*"` — OK (51 testes).
- `:app:testDebugUnitTest --tests "br.com.diecastcollector.feature.receipts.*"` + regressão de negociação (`Receipt*`, `NegotiationViewModelAdCloseTest`, `ExemplarNegotiationAutoCloseTest`) — OK (44 testes).
- Cobertura nova: UUID oculto e ausência de «rev. 1»; revisão > 1 discreta; código em linha única; paginação com 1/2/5/10/20 itens sem perder/duplicar; identidade só com campos preenchidos; nomes/código longos sem sair da página; aviso de legado uma única vez; resumo acessível sem UUID; complemento da troca em destaque.

**Testes instrumentados (emulador `hotwheels_test`, API 36)**:
- `ReceiptPdfPngRendererTest` (core) — 5 OK.
- `br.com.diecastcollector.feature.receipts.*` (app) — 20 OK.
- `NegotiationRegressionTest` + `ReceiptPreferencesScreenTest` — 3 OK.
- `ReceiptLayoutSampleTest` — 2 OK; amostras PNG de venda e troca geradas, inspecionadas visualmente e salvas em `specs/040-comprovantes-vendas-trocas/evidencias/revisao-visual/` (`comprovante-venda.png`, `comprovante-troca.png`). A inspeção revelou e corrigiu a duplicação do aviso de legado na troca.

**Pendências/limitações**:
- Horário 00:00 em venda concluída com data explícita (regra existente de fechamento).
- Direção do complemento («pago/recebido pelo usuário») não existe no modelo atual.
- TalkBack manual, rotação/paisagem, fonte 200%, tema escuro visual e permissões Android 8–9 não verificados nesta rodada.
- Nenhum commit/push/merge realizado.
