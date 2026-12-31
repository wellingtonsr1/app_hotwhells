# Tasks: Emissão Opcional de Comprovantes de Vendas e Trocas

**Input**: Design documents from `/specs/040-comprovantes-vendas-trocas/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, contracts/receipt-format.md, quickstart.md

**Tests**: Incluídos. A constituição (Art. I.13, Art. V, V.10, Art. VII) e a spec (estratégia de testes e CT-701…CT-732) exigem testes de domínio, dados/migração, layout/renderização, ViewModel, instrumentados e regressão.

**Organization**: tarefas agrupadas por história de usuário. Ordem: histórias P1 (US1, US2, US3, US5), depois P2 (US4, US6, US7). Cada história tem critério de teste independente.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história da tarefa (US1–US7). Setup, Foundational e Polish não levam rótulo.
- Todos os caminhos são relativos à raiz do repositório.

## Path Conventions

- App Android: `app/src/main/java/br/com/diecastcollector/`, `app/src/test/java/br/com/diecastcollector/`, `app/src/androidTest/java/br/com/diecastcollector/`, `app/src/main/res/`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/`
- Testes de domínio: `core/domain/src/test/kotlin/br/com/diecastcollector/domain/`
- Testes de dados: `core/data/src/test/kotlin/br/com/diecastcollector/data/`
- Testes instrumentados de dados: `core/data/src/androidTest/kotlin/br/com/diecastcollector/data/`
- Docs: `docs/manual/`, `docs/dependencias.md`, `specs/040-comprovantes-vendas-trocas/`

## Constraints verbatim (data-model.md e contratos)

- `negotiation_snapshot`: PK/FK `negotiation_id` → `negotiation.id` `ON DELETE RESTRICT`; `source ∈ {NEGOTIATION_CLOSE, LEGACY_AT_EMISSION}`; imutável após criação; exclusão só em exclusão total de dados.
- `negotiation_snapshot_item`: `role ∈ {DELIVERED, RECEIVED}`; `UNIQUE(negotiation_id, role, sort_order)`; `quantity >= 1`; `estimated_value_cents` = última avaliação registrada até a data da negociação, com `estimated_value_date` ISO; `estimated_value_date` só existe quando `estimated_value_cents` não é nulo; `exemplar_id` informativo sem FK; `photo_unavailable` 0/1; `photo_sha256` da cópia congelada.
- `negotiation_receipt`: `negotiation_id` único (`ON DELETE RESTRICT`); `display_code UNIQUE` = `CP-` + 12 hex maiúsculos do UUID; `current_revision >= 1`; `row_version` para concorrência; sem `DELETE` pela UI.
- `negotiation_receipt_revision`: `request_id UNIQUE`; `UNIQUE(receipt_id, revision_number)`; `revision_number` sequencial 1..N; `format ∈ {PDF, PNG, PRINT}`; `snapshot_source` copiado; opções `include_*` 0/1; `issued_at` epoch millis; revisão imutável; identidade/logotipo congelados por revisão.
- Preferências: `app_setting` chave `receipts.preferences` (JSON); padrões: participantes desligados; fotos, valores, observações e detalhes do exemplar ligados; identificação visual do app ligada; formato padrão PDF. Logotipo opcional, validado, ≤ 256 KB e até 512×512 px.
- Layout: PDF A4 retrato 595×842 pt, margem 36 pt; PNG largura 1080 px, até 4000 px de altura por parte, partes numeradas; fotos com downscale até 1600 px no maior lado; documento sempre com fundo claro.
- Elegibilidade: apenas `CLOSED` + `SALE`/`TRADE`; negociação inexistente/aberta/reservada/cancelada bloqueia com motivo; dados mínimos: negociação concluída existente, tipo, data e ao menos um item identificável.
- Integridade: pré-visualização e cancelamento antes da confirmação não criam registro; primeira emissão confirmada cria comprovante + revisão 1; reemissão cria próxima revisão; nenhuma escrita em negociação, eventos, exemplar, fotos, ofertas, anúncios, financeiro ou relatórios.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: marcas de teste, strings iniciais e registro de dependências.

- [x] T001 Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptTags.kt` com as tags do `contracts/ui-contract.md` (`receipt_offer_dialog`, `receipt_offer_emit`, `receipt_offer_decline`, `receipt_preview`, `receipt_preview_page_{n}`, `receipt_preview_summary`, `receipt_format_pdf`, `receipt_format_png`, `receipt_option_*`, `receipt_identity_*`, `receipt_action_save`, `receipt_action_share`, `receipt_action_print`, `receipt_action_back`, `receipt_progress`, `receipt_error`, `receipt_retry`, `receipt_history_action_{negotiationId}`, `receipt_settings`, `receipt_settings_save`, `receipt_settings_logo`, `receipt_legacy_notice`) e adicionar em `app/src/main/res/values/strings.xml` o bloco inicial de strings pt-BR com prefixo `receipt_` (títulos, oferta, opções, ações, ressalva, estados, erros e mensagens do contrato de UI).
- [x] T002 [P] Registrar em `docs/dependencias.md` que a SPEC 040 não adiciona dependências nem permissões novas, que PDF/PNG usam APIs nativas (`PdfDocument`, Canvas, Bitmap), que PDF usa SAF e PNG usa `MediaStore` (`Pictures/DiecastCollector`) com o mesmo tratamento existente de Android 8–9, e que o cache de comprovantes não entra no backup.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: modelos, regras, banco/migração 7→8, snapshot, arquivo, renderização base e injeção. Nenhuma história começa sem esta fase.

**⚠️ CRITICAL**: respeitar as restrições verbatim acima. Falhas de foto não falham a conclusão; renderização ocorre antes de persistir; nenhuma regra de negócio na UI.

### Implementation for Foundational

- [x] T003 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ReceiptModels.kt` com `Receipt`, `ReceiptRevision`, `ReceiptOptions`, `ReceiptPreferences`, `ReceiptIdentity`, `ReceiptFormat { PDF, PNG, PRINT }`, `ReceiptItemRole { DELIVERED, RECEIVED }`, `ReceiptSnapshotSource { NEGOTIATION_CLOSE, LEGACY_AT_EMISSION }`, `NegotiationSnapshot`, `NegotiationSnapshotItem`, `ReceiptDocument`, `ReceiptPage`, operações de desenho do layout puro e erros de estado/elegibilidade; padrões de opções conforme contrato (participantes `false`; fotos, valores, observações, detalhes e identificação visual do app `true`). Preferência de formato aceita somente `PDF`/`PNG`; `PRINT` é apenas formato de revisão gerada por impressão.
- [x] T004 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptRules.kt`: elegibilidade (`CLOSED` + `SALE`/`TRADE`), dados mínimos (item identificável = item com `exemplar_id`, `internal_code` ou `model_name` não vazio), código de exibição a partir do UUID (`CP-` + 12 hex maiúsculos, normalizado e verificado), defaults das opções, validação de opções/identidade/logotipo (≤ 256 KB; até 512×512; PNG/JPEG/WebP), mapeamento de participantes (colecionador = vendedor/participante; contraparte = comprador/participante; lado sem nome omitido), formatação BRL em pt-BR e regras de omissão de campos ausentes; teste em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptRulesTest.kt`.
- [x] T005 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt` com a montagem base de `ReceiptDocument` para venda (título **Comprovante particular de negociação**, subtítulo de venda, identificação, data/hora, item, quantidade 1, valor registrado sem afirmar pagamento, omissão de campos ausentes, ressalva obrigatória, fonte de snapshot/legado), sem regras de anúncio; teste em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilderTest.kt`.
- [x] T006 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/ReceiptRepository.kt` com `observeReceiptForExemplar`, `getReceiptForNegotiation`, `getRevision`, `preparePreview(negotiationId, options, identity)`, `emit(request)` (com `request_id` idempotente e opções/identidade/logotipo da revisão), `observePreferences`, `savePreferences`, `clearAllReceiptData` (somente para controle de dados), usando `DomainResult`/erros existentes e sem qualquer método de escrita em negociação/acervo/anúncios/financeiro.
- [x] T007 [P] Criar as entidades em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/NegotiationSnapshotEntity.kt`, `NegotiationSnapshotItemEntity.kt`, `NegotiationReceiptEntity.kt` e `NegotiationReceiptRevisionEntity.kt`, com tabelas `negotiation_snapshot`, `negotiation_snapshot_item`, `negotiation_receipt`, `negotiation_receipt_revision`, FKs/índices/unicidades e colunas do `data-model.md` (`UNIQUE(negotiation_id, role, sort_order)`, `quantity >= 1`, `UNIQUE(receipt_id, revision_number)`, `request_id UNIQUE`, `negotiation_id UNIQUE`, `display_code UNIQUE`, `include_*` 0/1, opções/identidade/logotipo congelados).
- [x] T008 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ReceiptDao.kt`: inserir snapshot/itens (falha em duplicado), inserir/atualizar comprovante com verificação de `row_version`, inserir revisão com detecção de `request_id`/unicidade, consultar comprovante/revisões por negociação/exemplar, observar resumos para histórico, consultar última avaliação do exemplar com data até a data da negociação, consultar exemplar/foto principal e preferências; nenhum `UPDATE` de conteúdo de snapshot/revisão.
- [x] T009 [P] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt` para `VERSION = 8` com as 4 entidades/DAO e `MIGRATION_7_8` aditiva (criação das tabelas/índices, sem alterar dados existentes) e gerar `core/data/schemas/br.com.diecastcollector.data.db.AppDatabase/8.json`; registrar migração no `DatabaseModule`.
- [x] T010 [P] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/DatabaseSchema.kt` com `TABLES`, chaves primárias e ordem de mesclagem das 4 tabelas novas, mantendo compatibilidade com schema 7 restaurado.
- [x] T011 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ReceiptFileStore.kt`: diretórios `filesDir/receipts/photos/`, `filesDir/receipts/logos/` e `cacheDir/receipts/`; cópia congelada de foto/logotipo com downscale de foto até 1600 px no maior lado, SHA-256 e promoção atômica por `rename`; validação de caminho relativo; escrita de temporários com extensão segura; limpeza de temporários; falha de foto retorna `photo_unavailable` sem lançar exceção de negociação.
- [x] T012 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ReceiptTempCleaner.kt` para limpar `cacheDir/receipts/` em abertura/falha/cancelamento e integrar a chamada na inicialização em `app/src/main/java/br/com/diecastcollector/DiecastApp.kt`.
- [x] T013 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/NegotiationSnapshotRecorder.kt`: capturar na transação de conclusão `negotiation_snapshot` (`NEGOTIATION_CLOSE`) e itens (`DELIVERED` = exemplar negociado; `RECEIVED` = exemplar recebido na troca, se houver), lendo dados existentes do exemplar/modelo/variante/fabricante/série/cor/condição/notas/código, última avaliação até a data de fechamento e foto principal (ou primeira disponível); copiar foto com checksum; em falha de cópia marcar `photo_unavailable = 1` e remover temporário; se a transação do banco falhar, remover arquivo promovido.
- [x] T014 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DuplicateRepositories.kt` para chamar `NegotiationSnapshotRecorder` dentro da transação de `closeSale`/`closeTrade`, depois das atualizações existentes, preservando rollback, eventos, anúncios e idempotência atuais.
- [x] T015 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptRepositoryImpl.kt`: `preparePreview` somente leitura; `emit` valida elegibilidade e dados mínimos, monta conteúdo, renderiza em IO antes de persistir e grava em transação única (snapshot legado + comprovante + revisão + `current_revision`, com retry por `row_version`, `request_id` idempotente e tratamento de corrida sem duplicar); reemissão gera próxima revisão; congela foto/logotipo por revisão; preferências em `app_setting` (`receipts.preferences`); limpa temporários em sucesso/falha.
- [x] T016 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptLayoutEngine.kt`: layout puro e determinístico que recebe `ReceiptDocument` + parâmetros A4 (595×842 pt, margem 36 pt) ou PNG (1080 px de largura, até 4000 px de altura por parte) + medidor de texto abstrato; gera páginas/partes com operações de desenho, quebra antes de bloco que não caiba, cabeçalho/rodapé, ressalva, numeração `Página X de Y`/`Parte X de N`, totais na última parte, sem cortes/órfãos.
- [x] T017 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptPdfPngRenderer.kt`: executar as operações do layout com `android.graphics.pdf.PdfDocument` + Canvas (PDF A4) e `Bitmap` + Canvas + `Bitmap.compress(PNG)` (PNG 1080 px), decodificar fotos/logotipo com downscale (1600 px), placeholder «Sem foto» quando ausente/corrompida, omitir logotipo inválido, fundo sempre claro, reciclar bitmaps, gerar arquivo temporário em `cacheDir/receipts/` e retornar metadados (nome, MIME, partes, páginas).
- [x] T018 Atualizar o módulo de injeção em `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt` (e módulo equivalente do domínio/app) para fornecer `ReceiptDao`, `MIGRATION_7_8`, `ReceiptFileStore`, `NegotiationSnapshotRecorder`, `ReceiptRepository`/`ReceiptRepositoryImpl`, `ReceiptLayoutEngine` e `ReceiptPdfPngRenderer`; manter bindings existentes e nenhum singleton mutável.

### Tests for Foundational

- [x] T019 [P] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/ReceiptModelsTest.kt` e ampliar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptRulesTest.kt`: invariantes dos modelos, elegibilidade (`OPEN`/`RESERVED`/`CANCELLED`/inexistente), dados mínimos, código `CP-` + 12 hex, defaults (participantes desligados; demais ligados), validação de opções/identidade/logotipo, formatação BRL, participantes sem nomes, ausência de dados nunca vira sentinela.
- [x] T020 [P] Ampliar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilderTest.kt`: venda com todos os campos disponíveis, campos ausentes omitidos, quantidade 1, valor registrado sem afirmar pagamento, acentos/observações, ressalva em todas as páginas, título subtítulo, origem do snapshot/legado; nenhuma menção a nota fiscal/autenticação/pagamento confirmado.
- [x] T021 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/db/ReceiptDaoTest.kt` e `core/data/src/test/kotlin/br/com/diecastcollector/data/db/ReceiptMigrationTest.kt` (Room em memória + `MigrationTestHelper`): unicidades (`negotiation_id`, `display_code`, `(receipt_id, revision_number)`, `request_id`), FKs `RESTRICT`, impossibilidade de segundo snapshot/`UPDATE` de conteúdo, leitura de última avaliação com corte por data, migração 7→8 com schema `8.json`, preservação de dados existentes, abertura de banco novo no schema 8, restauração de backup antigo (v7→v8) e ida e volta por restauração de backup/versão anterior (8→7 não se aplica como downgrade direto do Room).
- [x] T022 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/NegotiationSnapshotRecorderTest.kt`: snapshot `NEGOTIATION_CLOSE` na venda e na troca (entregue e recebido), data de fechamento, estimativa congelada com data, foto principal/primeira disponível, falha de cópia marca `photo_unavailable` sem desfazer conclusão, falha de banco remove arquivo promovido, rollback de `closeSale`/`closeTrade` desfaz tudo.
- [x] T023 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptLayoutEngineTest.kt`: paginação A4, quebra antes de bloco, cabeçalho/rodapé/ressalva, PNG 1080 px e 4000 px por parte com partes numeradas, 100 itens sintéticos sem corte, totais na última parte, altura/fonte mínima legível, documento sempre claro.
- [x] T024 [P] Criar `core/data/src/androidTest/kotlin/br/com/diecastcollector/data/receipt/ReceiptPdfPngRendererTest.kt`: PDF válido/multipágina, acentos, imagens proporcionais, ressalva; PNG 1080 px, partes numeradas, sem cortes; foto ausente/corrompida/placeholder; logotipo inválido omitido; 100 itens sem OOM; nome/MIME e temporário em `cacheDir/receipts/`.
- [x] T025 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/ReceiptFileStoreTest.kt`: cópia de foto/logotipo com SHA-256, downscale 1600 px, promoção atômica, caminho relativo inválido, limpeza de temporários e falha de cópia sem efeito colateral.

**Checkpoint**: domínio, schema 8, snapshot, repositório, layout e renderizador prontos; nenhuma história iniciada.

---

## Phase 3: User Story 1 - Emitir comprovante após venda (Priority: P1) 🎯 MVP

**Goal**: concluir uma venda, escolher **Emitir comprovante** ou **Concluir sem comprovante**, abrir a pré-visualização com os dados registrados e emitir; cancelar/voltar não cria registro; nada muda no acervo/financeiro/anúncios.

**Independent Test**: concluir uma venda; recusar a oferta e conferir ausência de comprovante; repetir, aceitar e conferir pré-visualização e emissão; conferir que negociação, exemplar, eventos, anúncios e financeiro ficaram iguais; no fluxo de anúncio em lote, conferir que só o exemplar negociado entra.

### Tests for User Story 1 ⚠️

> Escrever os testes antes da implementação correspondente e confirmar que falham.

- [x] T026 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptOfferFlowTest.kt` (ou teste de domínio/repositório correspondente): venda conclui com oferta, **Concluir sem** não cria comprovante/snapshot, **Emitir** cria pré-visualização a partir do snapshot, voltar antes de confirmar não cria registro, emissão não altera negociação/exemplar/eventos/ofertas/anúncios/financeiro/relatórios; cobrir CT-701, CT-702 e CT-703.
- [x] T027 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptSaleFlowTest.kt`: fluxo de venda com oferta, recusa, aceite, pré-visualização, cancelamento por Voltar e retorno ao fluxo de origem; no encerramento por anúncio, retorno a Meus anúncios preserva a mensagem existente; anúncio em lote mostra só o exemplar negociado; contagem de ações NFR-705 (até 2 ações até a pré-visualização e até 2 ações adicionais para salvar/compartilhar) (CT-701, CT-702, CT-703).

### Implementation for User Story 1

- [x] T028 [P] [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptOfferDialog.kt`: diálogo M3 com título **Negociação concluída**, texto do contrato, ações **Emitir comprovante** e **Concluir sem comprovante**, tags `receipt_offer_*`, Back do sistema equivale a **Concluir sem comprovante**, alvos ≥ 48 dp e sem pré-geração de arquivo.
- [x] T029 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` (base): carregar pré-visualização via `preparePreview` (sem escrita), estado `loading/ready/working/error/emitted`, `SavedStateHandle` com negociação/opções, confirmar emissão com `request_id` único e bloqueio de toques repetidos, expor evento de retorno e feedback de código/revisão; sem regra de negócio duplicada.
- [x] T030 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` (base): barra com Voltar, resumo de identidade/código, pré-visualização do documento, estado de carregamento/erro e ações de confirmação básicas; layout inicial sem corte, usando `ReceiptTags` e strings `receipt_*`.
- [x] T031 [US1] Atualizar `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` com a rota `receipts/{negotiationId}` (argumento obrigatório), origem pela oferta e argumentos de retorno necessários para preservar o fluxo de anúncio sem regredir `adId`/`closeReason`/`closeSource=ADS`.
- [x] T032 [US1] Atualizar `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt`: após `closeSale`/`closeTrade` bem-sucedido, guardar negociação pendente de oferta (tipo, id, origem de retorno), expor `offerPending`, ações `emitReceipt`/`dismissOffer` e conclusão do fluxo atual (`finished`/mensagem) somente depois da escolha; não criar comprovante.
- [x] T033 [US1] Atualizar `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationScreen.kt`: exibir `ReceiptOfferDialog` quando `offerPending` após persistência; **Emitir** navega para `receipts/{negotiationId}` com retorno; **Concluir sem** segue o caminho atual; no fluxo de anúncio, fechar a emissão volta a Meus anúncios com a mensagem existente; nenhuma oferta aparece antes da persistência.
- [x] T034 [US1] Ajustar `app/src/test/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModelAdCloseTest.kt` (e teste equivalente de negociação) ao novo estado de oferta, mantendo as asserções de conclusão, encerramento de anúncios, mensagens e retorno de anúncio; adicionar cenários de aceitar/recusar oferta.

**Checkpoint**: US1 funcional e testável sozinha (MVP): oferta pós-venda, pré-visualização, emissão e cancelamento sem efeito colateral.

---

## Phase 4: User Story 2 - Emitir comprovante após troca (Priority: P1)

**Goal**: comprovante de troca com estrutura própria (**Miniaturas entregues**/**Miniaturas recebidas**), valor estimado com data, diferença só com os dois lados, valor informado separado, sem pagador inventado e sem financeiro.

**Independent Test**: concluir troca com e sem exemplar recebido; emitir; conferir seções, valores estimados/diferença/complemento, ausência de pagamento e de movimentação financeira.

### Tests for User Story 2 ⚠️

- [x] T035 [P] [US2] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptTradeContentTest.kt`: montagem de troca com recebido, troca sem recebido (ausência indicada/omitida sem item inventado), última avaliação até a data da negociação com data exibida, avaliação posterior ignorada, ausência de avaliação omite valor, diferença apenas com os dois lados, valor informado separado como **Valor informado na negociação** (complemento informado, quando aplicável), sem «quem pagou» sem campo registrado, título/subtítulo/ressalva; cobrir CT-704, CT-705, CT-706, CT-727 e CT-731 (layout N itens sintéticos).
- [x] T036 [P] [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/ReceiptTradeSnapshotTest.kt`: `closeTrade` grava snapshot com `DELIVERED` e `RECEIVED` (quando houver), avaliação com corte na data de fechamento, valor da negociação separado, troca não cria financeiro nem altera anúncios/exemplar além do fluxo existente; falha de foto não desfaz a troca.

### Implementation for User Story 2

- [x] T037 [US2] Ampliar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt` com a montagem de troca: seções **Miniaturas entregues** e **Miniaturas recebidas** (N itens por lado), dados de cada exemplar, valor estimado + data da avaliação, resumo de estimados por lado, diferença com lado maior quando ambos existirem, **Valor informado na negociação** (subtítulo opcional «Complemento informado»), separado, participantes opcionais, observações, ausência de pagador e ressalva; respeitar opções de ocultação.
- [x] T038 [US2] Ajustar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` e `ReceiptPreviewViewModel.kt` para renderizar as seções de troca vindas de `ReceiptDocument` (sem regra na UI), com título/subtítulo corretos e aviso de legado quando aplicável.
- [x] T039 [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptTradeFlowTest.kt`: concluir troca com recebido e sem recebido; oferta; pré-visualização com entregues/recebidas; valor informado sem pagamento/pagador; conferir que financeiro, acervo e anúncios não tiveram alteração extra; cobrir CT-704, CT-705, CT-706 e CT-727.

**Checkpoint**: venda e troca funcionam de forma independente com conteúdo próprio.

---

## Phase 5: User Story 3 - Emitir depois e reemitir pelo histórico (Priority: P1)

**Goal**: ação contextual no histórico (**Emitir comprovante**/**Ver comprovante**) para negociação `CLOSED` de venda/troca; emissão posterior; reemissão com mesmo código e nova revisão imutável; sem ação para `OPEN`/`RESERVED`/`CANCELLED`; dupla solicitação não duplica.

**Independent Test**: concluir sem emitir; abrir histórico e emitir; reabrir e reemitir com outra opção; conferir mesmo identificador, revisão incrementada, revisão anterior preservada e ausência de nova negociação.

### Tests for User Story 3 ⚠️

- [x] T040 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/duplicates/ReceiptHistoryActionTest.kt`: histórico mostra **Emitir comprovante** sem comprovante e **Ver comprovante** com comprovante para `CLOSED` `SALE`/`TRADE`; nenhuma ação para `OPEN`/`RESERVED`/`CANCELLED`; explicação de elegibilidade quando relevante; cobrir CT-707 e CT-725.
- [x] T041 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptReissueAtomicityTest.kt`: primeira emissão confirmada cria comprovante + revisão 1; reemissão mantém UUID/código e cria revisão N+1 preservando a anterior; mesmo `request_id` devolve a mesma revisão; duas emissões simultâneas geram revisões distintas sem duplicar comprovante/código; conflito de `row_version` faz retry; falha de persistência não deixa estado parcial; cobrir CT-708 e CT-724.
- [x] T042 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewReissueTest.kt`: abrir comprovante existente carrega revisão atual e opções; reemitir com opções diferentes gera nova revisão; duplo toque/ações simultâneas bloqueiam e não duplicam; cancelar seletor após confirmar mantém comprovante; recriação de tela preserva negociação/opções.

### Implementation for User Story 3

- [x] T043 [US3] Ampliar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptRepositoryImpl.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ReceiptDao.kt`: observação de resumos por exemplar para o histórico (código, revisão atual, origem do snapshot), leitura de comprovante/revisões por negociação, bloqueio explícito para estados inelegíveis e vínculo inválido de negociação sem reemitir.
- [x] T044 [US3] Ampliar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt`: modo visualizar/reemitir conforme comprovante existente, revisão atual, atualização após emissão, opções iniciais a partir da revisão/padrões, numeração exibida e resultados/erros; manter `SavedStateHandle`.
- [x] T045 [US3] Atualizar `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt`: observar comprovantes por exemplar do histórico, expor estado da ação contextual (sem comprovante/com comprovante/inelegível) e navegar para `receipts/{negotiationId}` sem criar registro.
- [x] T046 [US3] Atualizar `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationHistoryScreen.kt`: exibir **uma** ação contextual por cartão elegível (`Emitir comprovante` ou `Ver comprovante`) com código/revisão quando existir; nenhuma ação para `OPEN`/`RESERVED`/`CANCELLED`; tag `receipt_history_action_{negotiationId}`.
- [x] T047 [US3] Ajustar `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` e o retorno da tela de comprovante para reabrir corretamente a partir do histórico e da oferta, preservando argumentos/estado e sem duplicar entradas no back stack.
- [x] T048 [US3] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptHistoryFlowTest.kt`: concluir sem emitir, emitir pelo histórico, reabrir, reemitir com opção diferente e conferir mesmo código/novo número de revisão; negociação aberta/reservada/cancelada sem ação; cobrir CT-707, CT-708, CT-724 e CT-725.

**Checkpoint**: emissão posterior e reemissão funcionam com identidade estável e revisões preservadas.

---

## Phase 6: User Story 5 - Salvar, compartilhar e imprimir offline (Priority: P1)

**Goal**: PDF/PNG gerados sob demanda e entregues por SAF, `MediaStore`, seletor Android e `PrintManager`, sem rede; cancelar destino não desfaz negociação/comprovante; documentos extensos em páginas/partes.

**Independent Test**: em modo avião, gerar PDF e PNG, salvar ambos, abrir seletor de compartilhamento e diálogo de impressão; cancelar destinos; documento de 100 itens sem corte.

### Tests for User Story 5 ⚠️

- [x] T049 [P] [US5] Criar `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptDeliveryTest.kt`: nomes seguros `comprovante-CP-<código>-rev<N>-parteX-deY.ext`, MIME correto, `ACTION_SEND`/`ACTION_SEND_MULTIPLE`, URI(s) `FileProvider` com permissão temporária, salvamento PDF via SAF, PNG via `MediaStore` (`Pictures/DiecastCollector`), impressão via `PrintManager`/adapter com PDF e revisão persistida com `format = PRINT` mesmo com PNG selecionado, contagem de ações NFR-705, cancelamento de destino mantém comprovante e não gera erro de negociação, limpeza de temporários; CT-713, CT-714, CT-715, CT-717, CT-729, CT-732.
- [x] T050 [P] [US5] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptDeliveryFlowTest.kt`: salvar PDF e abrir; salvar PNG; compartilhar e cancelar; imprimir quando houver serviço (revisão `format = PRINT` sempre com PDF) e ocultar/desabilitar quando não houver; modo avião em todas as ações; permissão negada em Android 8–9 tratada; cobrir CT-713, CT-714, CT-715, CT-717, CT-729, CT-730 e CT-732.
- [x] T051 [P] [US5] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptSegmentationTest.kt` (ou ampliar `ReceiptLayoutEngineTest.kt`): PDF multipágina e PNG segmentado para 100 itens, partes numeradas com cabeçalho/rodapé/ressalva, totais na última parte, fonte nunca abaixo do legível, sem corte; cobrir CT-714, CT-723 e CT-731.

### Implementation for User Story 5

- [x] T052 [P] [US5] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptShareLauncher.kt`: `ACTION_SEND` para PDF/PNG único e `ACTION_SEND_MULTIPLE` para PNG segmentado; `EXTRA_STREAM`/`EXTRA_STREAM` múltiplo via `FileProvider` (`FLAG_GRANT_READ_URI_PERMISSION`), MIME `application/pdf`/`image/png`, chooser nativo sem envio automático; reutilizar o padrão de `AdShareLauncher.kt`/`FichaShareLauncher.kt`.
- [x] T053 [P] [US5] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptImageSaver.kt`: salvar PNG(s) em `Pictures/DiecastCollector` via `MediaStore` (Android 10+ sem permissão), reutilizando o tratamento existente de permissão em Android 8–9 de `AdImageSaver.kt`; tratar permissão negada, falta de espaço e falha de escrita com mensagens `receipt_*` e limpeza.
- [x] T054 [P] [US5] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPrint.kt`: `PrintManager` + `PrintDocumentAdapter` usando o PDF gerado (job «Comprovante Diecast Collector»), verificar disponibilidade do serviço, não bloquear Salvar/Compartilhar/PNG quando ausente.
- [x] T055 [US5] Ampliar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` e `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt`: ações **Salvar** (PDF via `ActivityResultContracts.CreateDocument("application/pdf")`; PNG via `ReceiptImageSaver`), **Compartilhar** e **Imprimir** (sempre gera PDF e persiste revisão com `format = PRINT`, mesmo que o formato selecionado seja PNG) somente após pré-visualização válida; confirmar emissão (persistir revisão com o formato correspondente: PDF/PNG/PRINT) antes da entrega; estado `working` bloqueia repetição; cancelar seletor não gera erro; ocultar/desabilitar Imprimir sem serviço; limpar temporários após entrega/cancelamento/falha.
- [x] T056 [US5] Atualizar `app/src/main/AndroidManifest.xml`/`app/src/main/res/xml/file_paths.xml` somente se necessário para expor `cacheDir/receipts/` ao `FileProvider`, sem ampliar diretórios além do necessário e sem permissão nova (exceto o tratamento existente de Android 8–9).

**Checkpoint**: entrega offline completa (PDF, PNG, compartilhamento, impressão) sem efeito colateral e sem dependência externa.

---

## Phase 7: User Story 4 - Personalizar, ocultar dados e conferir a pré-visualização (Priority: P2)

**Goal**: **Ajustes → Comprovantes** com formato preferido, identidade opcional, logotipo validado e padrões; opções individuais por emissão; prévia fiel e resumo de privacidade; padrões iniciais com participantes desligados; dados originais intactos.

**Independent Test**: abrir Ajustes → Comprovantes, salvar identidade/logotipo/padrões; abrir nova emissão e conferir aplicação; desligar valores/participantes/fotos e conferir prévia/arquivo e dados originais intactos; emitir sem identidade e sem logotipo.

### Tests for User Story 4 ⚠️

- [x] T057 [P] [US4] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptPreferencesTest.kt`: persistência em `app_setting` chave `receipts.preferences`, defaults (participantes desligados; fotos/valores/observações/detalhes/identificação visual ligados; PDF), salvar/carregar/limpar, validação de logotipo (tipo, ≤ 256 KB, até 512×512), logotipo inválido não impede emissão, preferências não alteram dados originais nem revisões existentes; ler preferências salvas em nova emissão; ajuste individual não sobrescreve padrões.
- [x] T058 [P] [US4] Criar `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptOptionsViewModelTest.kt`: alterações de opções/identidade/logotipo atualizam a prévia com debounce e cancelamento do trabalho anterior, validação de campos, estado preservado em `SavedStateHandle` na recriação, resumo de dados incluídos/ocultos, emissão com/sem identidade e com logotipo inválido; cobrir CT-710, CT-711, CT-712 e CT-728 (parte de prévia).
- [x] T059 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptOptionsFlowTest.kt`: alternar formato/opções, conferir prévia atualizada e resumo de privacidade; ocultar valores/participantes/observações/fotos antes de compartilhar e conferir ausência no arquivo; personalizar identidade/logotipo; emitir sem dados opcionais; conferir **Ajustes → Comprovantes** (salvar/cancelar, validação de logotipo, padrões aplicados a nova emissão); cobrir CT-710, CT-711, CT-712 e CT-728.
- [x] T060 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/ReceiptPreferencesScreenTest.kt`: layout, campos opcionais vazios, contadores/limites, selecionar logotipo pelo Photo Picker/SAF e remover, cancelar seletor, arquivo inválido, URI/permissão negada sem bloquear a tela, salvar com feedback, descartar alterações, preservação após recriação de tela.

### Implementation for User Story 4

- [x] T061 [US4] Ampliar `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptRepositoryImpl.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ReceiptDao.kt` para preferências em `app_setting` (`receipts.preferences`), identidade opcional, logotipo persistido e cópia congelada por revisão, incluindo cópia do logotipo selecionado para `filesDir/receipts/logos/` via `ReceiptFileStore`; expor `observePreferences`/`savePreferences`; aplicar padrões quando a emissão começa, sem alterar revisões/snapshot.
- [x] T062 [US4] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreferencesViewModel.kt`: carregar/salvar preferências, validar logotipo, estado do seletor de logotipo (Photo Picker/SAF) e de URI/permissão negada, estado de campos editados, descarte/cancelamento, `SavedStateHandle` e mensagens de sucesso/erro.
- [x] T063 [US4] Criar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreferencesScreen.kt`: tela **Comprovantes** com formato preferido, identidade opcional (nome de exibição, coleção, nome comercial/apelido), botão **Selecionar logotipo** com o seletor de imagens já usado no app (Photo Picker/SAF), cópia para armazenamento privado pelo `ReceiptFileStore`, validação de tipo/tamanho/dimensões, pré-visualização e remoção, switches de padrões (**Fotos**, **Valores**, **Participantes** desligado, **Observações**, **Identificação visual do app**, **Detalhes do exemplar** com seus campos), ações Salvar/Voltar, tags/strings do contrato e sem campos obrigatórios.
- [x] T064 [US4] Atualizar `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt`: adicionar a linha **Comprovantes** no grupo **Dados e backup**, com tag `receipt_settings` e navegação para `settings/receipts`.
- [x] T065 [US4] Atualizar `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`: registrar `settings/receipts` e ligar a linha de Ajustes, preservando o retorno a Ajustes.
- [x] T066 [US4] Ampliar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt`: grupo **Ajustes da emissão** com formato PDF/PNG, switches de exibição, seção expansível **Detalhes do exemplar** (código do fabricante, série, escala, cor, variante, estado de conservação), personalização (nome de exibição, coleção, apelido, logotipo) com valores das preferências e ajustes só da revisão, resumo de privacidade («Inclui valores/Valores ocultos», «Inclui participantes/Participantes ocultos» e lembrete de documento particular), resumo textual acessível do conteúdo e prévia fiel ao formato/opções.
- [x] T067 [US4] Ajustar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt`/`core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptLayoutEngine.kt` para refletir todas as opções individuais (fotos, valores, participantes, observações, código do fabricante, série, escala, cor, variante, condição, identificação visual do app), identidade/logotipo por revisão e omissão de cada bloco; nunca alterar snapshot/dados originais; teste unitário adicional em `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptOptionsContentTest.kt`.

**Checkpoint**: personalização, privacidade e pré-visualização fiel funcionam isoladamente; dados originais intactos.

---

## Phase 8: User Story 6 - Preservação histórica, negociações antigas e backup (Priority: P2)

**Goal**: snapshot e revisões imutáveis; legado congelado na primeira emissão com aviso e bloqueio sem dados mínimos; comprovante sobrevive a alteração/remoção/arquivamento do exemplar; backup/restauração novos e antigos preservam dados e tratam vínculo inválido; controle de dados limpa arquivos.

**Independent Test**: emitir, alterar nome/cor/condição/foto, remover/arquivar exemplar e reemitir com dados congelados; emitir legado com aviso; restaurar backup novo e antigo; restaurar comprovante com vínculo inválido; conferir `deleteAll`.

### Tests for User Story 6 ⚠️

- [x] T068 [P] [US6] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptPreservationTest.kt`: após emissão, alterar modelo/cor/condição/foto/avaliação e reemitir mantendo snapshot e foto congelados; remover/arquivar exemplar e continuar acessível/reemitível; revisão anterior imutável; legado sem snapshot cria `LEGACY_AT_EMISSION` na primeira emissão confirmada com aviso e congela para reemissões; negociação sem dados mínimos bloqueia com motivo; item sem `exemplar_id`/`internal_code`/`model_name` bloqueia; cobrir CT-719, CT-720, CT-721.
- [x] T069 [P] [US6] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/ReceiptBackupTest.kt`: backup inclui tabelas novas, fotos de snapshot e logotipo; não inclui PDF/PNG exportados nem `cacheDir/receipts/`; restauração preserva ids/vínculos/revisões/preferências sem duplicar; backup antigo schema 7 restaura e funciona como legado; comprovante com negociação inexistente informa indisponibilidade sem reemitir nem apagar válidos; `ReferencedImagePaths` reconhece tabelas/arquivos; `DataControlRepositoryImpl.deleteAll` remove as 4 tabelas novas, `filesDir/receipts/` e `cacheDir/receipts/` sem afetar as demais limpezas.
- [x] T070 [P] [US6] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptPreservationFlowTest.kt`: emitir, alterar cadastro/foto, reemitir e conferir documento; aviso de legado na pré-visualização; bloqueio por dados insuficientes; restauração de backup e continuidade; cobrir CT-719, CT-720, CT-721 e CT-722.

### Implementation for User Story 6

- [x] T071 [US6] Completar em `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptRepositoryImpl.kt`, `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt` e `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` o fluxo legado: na pré-visualização, dados atuais + aviso; na primeira confirmação, snapshot `LEGACY_AT_EMISSION` + itens na mesma transação do comprovante/revisão; dados mínimos ausentes bloqueiam com motivo claro (item identificável = `exemplar_id`, `internal_code` ou `model_name` não vazio); nunca inventar item/data/valor/participante; texto exibido «Dados disponíveis na primeira emissão…» no documento e na prévia.
- [x] T072 [US6] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/ReferencedImagePaths.kt` para reconhecer `negotiation_snapshot_item.photo_snapshot_path` e `negotiation_receipt_revision.logo_snapshot_path`, somente quando as tabelas existirem (banco schema 7 restaurado), sem incluir temporários/cache.
- [x] T073 [US6] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`: incluir arquivos de fotos de snapshot/logotipo com validação de caminho e checksum; tratar backup antigo sem tabelas novas; na restauração, validar vínculos e sinalizar comprovante com negociação inválida sem apagar dados válidos nem inventar vínculo; contagens opcionais de comprovantes/revisões sem quebrar manifest antigo.
- [x] T074 [US6] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DataControlRepositoryImpl.kt`: exclusão total limpa tabelas novas e remove `filesDir/receipts/` e `cacheDir/receipts/`, sem deixar arquivos órfãos e sem afetar outras limpezas existentes.
- [x] T075 [US6] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityRepositoryImpl.kt` (e expectativas de integridade) para exigir as tabelas novas no schema 8, manter compatibilidade com schema 7 restaurado/migrado e reportar vínculos inválidos sem apagar dados; teste em `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityRepositoryTest.kt` (ou ampliar teste existente equivalente).
- [x] T076 [US6] Ajustar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt`/`app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` para mostrar aviso de legado, estado de vínculo inválido/indisponível e bloqueio de dados mínimos, sem botões de entrega quando inelegível.

**Checkpoint**: histórico congelado, legado, backup e controle de dados funcionam de forma independente e segura.

---

## Phase 9: User Story 7 - Funcionar em qualquer tela, com acessibilidade e erros claros (Priority: P2)

**Goal**: classes de janela/temas/fonte 200%/TalkBack; documento sempre claro; erros em pt-BR com nova tentativa segura; falha de foto não bloqueia; cancelamento/morte do app sem estado parcial; desempenho e privacidade.

**Independent Test**: repetir o fluxo em compacta/expandida, retrato/paisagem, claro/escuro, fonte 200% e TalkBack; provocar foto ausente/corrompida, falha de geração, falta de espaço/permissão/destino, cancelamento e encerramento durante geração; conferir mensagens, foco, limpeza e integridade.

### Tests for User Story 7 ⚠️

- [x] T077 [P] [US7] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptFailureHandlingTest.kt` e `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptErrorViewModelTest.kt`: foto ausente/corrompida/`photo_unavailable` gera placeholder/omissão sem falhar; falha de PDF/PNG; falha de persistência sem estado parcial; falta de espaço/permissão/destino indisponível; cancelar prévia não cria registro; cancelar destino após confirmar mantém comprovante; duplo toque e ações simultâneas; mensagens pt-BR e nova tentativa segura; cobrir CT-709, CT-716, CT-718, CT-730.
- [x] T078 [P] [US7] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptRecoveryTest.kt`: morte simulada/cancelamento durante geração e reabertura; nenhum comprovante/revisão parcial; `cacheDir/receipts/` limpo na abertura; negociação intacta; falha de cópia de foto não compromete conclusão; cobrir CT-726.
- [x] T079 [P] [US7] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptWindowClassTest.kt`: compacta (360 dp), média e expandida; retrato/paisagem; tablet/dobrável/insets; tema claro/escuro; fonte 200%; pré-visualização/ajustes sem corte/sobreposição/botão fixo cobrindo conteúdo; documento sempre claro; ações com alvos ≥ 48 dp.
- [x] T080 [P] [US7] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptAccessibilityTest.kt`: TalkBack/descrições semânticas de títulos, ações, switches, opções, estados, erros, progresso e páginas; ordem de foco; contraste ≥ 4.5:1; nenhuma informação só por cor; resumo textual do documento acessível e equivalente ao conteúdo; alvos ≥ 48 dp.
- [x] T081 [P] [US7] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptPerformanceTest.kt` (ou ampliar teste de performance existente): pré-visualização típica ≤ 1 s, PDF/PNG típicos ≤ 2 s, até 100 itens ≤ 5 s em aparelho de referência/benchmark, geração em IO, sem bloqueio da UI e sem OOM; registrar método/condições sem resultados fictícios.
- [x] T082 [P] [US7] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptOfflinePrivacyTest.kt`: modo avião em emitir/salvar/compartilhar/imprimir/reemitir; nenhuma chamada de rede; nenhum dado pessoal/financeiro em logs, nomes de arquivo ou metadados; URI temporária; cache privado; cobrir CT-732.

### Implementation for User Story 7

- [x] T083 [US7] Ajustar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreferencesScreen.kt` para classes de janela compacta/média/expandida (dois painéis na expandida), rolagem independente, insets/dobra, sem botão fixo cobrindo conteúdo, fonte 200% sem truncar ações e documento/prévia sempre claro nos temas claro/escuro.
- [x] T084 [US7] Ajustar `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreferencesScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptOfferDialog.kt` e `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptTags.kt` para acessibilidade: semântica/headings, rótulos de switches/opções, ordem de foco, descrição de página/parte, resumo textual expansível do documento, progresso/erros anunciados, contraste e alvos; nenhuma informação apenas por cor.
- [x] T085 [US7] Implementar em `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt`/`app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` e helpers de entrega o tratamento completo de erros e mensagens `receipt_*` do contrato (geração, foto, espaço, salvamento, compartilhamento, permissão, impressão ausente, legado, dados incompletos, estado incompatível, destino indisponível), com **Tentar novamente** seguro, limpeza de temporários e bloqueio de repetição; nenhuma falha desfaz negociação/acervo/anúncios/financeiro.
- [x] T086 [US7] Reforçar em `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ReceiptTempCleaner.kt`, `app/src/main/java/br/com/diecastcollector/DiecastApp.kt`, `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptRepositoryImpl.kt` a recuperação após morte/cancelamento: limpeza de `cacheDir/receipts/` na abertura, nenhum registro pela metade, promoção/remoção segura de arquivos e estado de prévia preservado em `SavedStateHandle`.
- [x] T087 [US7] Ajustar renderização em `core/data/src/main/kotlin/br/com/diecastcollector/data/receipt/ReceiptPdfPngRenderer.kt`/`core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt` para placeholders de foto ausente/corrompida e fallback de logotipo inválido, sem bloquear geração e sem alterar snapshot; garantir documento claro e metadados mínimos.

**Checkpoint**: interface adaptativa, acessível, offline, com erros claros e recuperação segura em todos os fluxos.

---

## Phase 10: Polish & Cross-Cutting Concerns

**Purpose**: manual/ajuda, regressão, rastreabilidade e validação final.

- [x] T088 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md`: novo capítulo de **Comprovantes** (emitir na conclusão, emitir depois, personalizar, ocultar valores/dados, salvar, compartilhar, imprimir, reemitir, limitações de lote/misto e campos inexistentes, diferença para documento fiscal, tratamento de problemas/FAQ) e ajustar capítulos de Negociação, Ajustes e Anúncios.
- [x] T089 [P] Atualizar `docs/manual/INDICE_FUNCIONALIDADES.md` e `docs/manual/MATRIZ_COBERTURA.md` (ou equivalente) com as rotas `receipts/{negotiationId}` e `settings/receipts`, telas, ajuda contextual e cobertura do manual.
- [x] T090 [P] Adicionar ajuda contextual (`HelpTopBarAction` ou padrão existente) em `ReceiptPreviewScreen.kt` e `ReceiptPreferencesScreen.kt` e no fluxo de negociação; atualizar os tópicos/helpers do manual em `app/src/main/java/br/com/diecastcollector/feature/help/` (caminho existente) e executar `:app:generateManualHelp`.
- [x] T091 [P] Atualizar `specs/040-comprovantes-vendas-trocas/quickstart.md` ou criar a matriz de rastreabilidade `docs/testes/matrizes/040-comprovantes-vendas-trocas.md` ligando FR/CA/CT-701…CT-732 aos testes implementados, sem marcar cenários com evidência inexistente.
- [x] T092 [P] Criar/ajustar testes de regressão em `app/src/androidTest/java/br/com/diecastcollector/feature/duplicates/NegotiationRegressionTest.kt` (ou suíte existente) e nos testes de anúncios/backup/ajuda para garantir que catálogo, negociação, Duplicados, anúncios, financeiro, relatórios, backup e ajuda continuam iguais; nenhum teste removido, afrouxado ou cortado.
- [x] T093 [P] Adicionar verificação de cobertura do manual/rotas/ajuda em `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptManualCoverageTest.kt`: rotas novas documentadas, strings `receipt_*` usadas, tópicos de ajuda existentes, `verifyManualHelp` compatível.
- [x] T094 Executar a suíte relevante e registrar evidências reais em `specs/040-comprovantes-vendas-trocas/PROGRESSO.md` e/ou `docs/testes/auditorias/` (comandos, resultados, limitações e pendências de aparelho físico/TalkBack), sem resultados fictícios; validar o roteiro do `quickstart.md`.
- [x] T095 Revisar código e dependências: confirmar ausência de biblioteca/permissão nova, ausência de regra de negócio na UI, domínios de anúncio/comprovante separados, logs sem dados sensíveis, temporários fora do backup e `git diff` sem alterações não relacionadas; registrar decisões pendentes, se houver.
- [x] T096 Atualizar o estado final em `specs/040-comprovantes-vendas-trocas/spec.md`, `plan.md`, `checklists/requirements.md` e `PROGRESSO.md` somente com o que foi efetivamente entregue/verificado; manter `tasks.md` com `[x]` apenas nas tarefas com evidência completa.

---

## Phase 11: Extensão 040-A — acesso pelo histórico de encerramento (FR-746a)

**Goal**: abrir o comprovante (emitir/ver/reemitir) pelo **Histórico de encerramentos** do anúncio, mesmo com o exemplar fora do acervo ativo; sem migração e sem escrita em anúncio/encerramento/exemplar/acervo/financeiro.

- [x] T097 [US3] Atualizar a projeção de encerramento (`AdvertisementClosure`, `AdvertisementRepositoryImpl.closuresFor`) com `receiptEligible` e `hasReceipt` (somente leitura, reutilizando `negotiationId` e `ReceiptRules.eligibility`; sem migração).
- [x] T098 [US3] Adicionar ação contextual **Emitir comprovante** / **Ver comprovante** nos itens do **Histórico de encerramentos** (`AdClosureHistoryDialog`, `closureReceiptAction`, tag `receipt_closure_action_{closureId}`), com callback `onOpenReceipt` para `receipts/{negotiationId}` (`AdsListScreen`, `AdsListViewModel`, `AppNavHost`).
- [x] T099 [US3] Ocultar a ação em encerramentos sem vínculo/inelegíveis e recarregar o histórico ao voltar da tela de comprovante, preservando diálogo, filtro e mensagem do fluxo de anúncios.
- [x] T100 [US3] Testes JVM de projeção, vínculo nulo/inelegível, presença de comprovante e não alteração de anúncio/exemplar (`AdvertisementRepositoryImplTest`, `ReceiptHistoryActionTest`).
- [x] T101 [US3] Teste instrumentado do fluxo completo com exemplar fora do acervo ativo (`AdClosureReceiptFlowTest`) e do diálogo de histórico (`AdClosureHistoryReceiptTest`).
- [x] T102 [US3] Testes de regressão de anúncios (`AdClosureFlowTest`, ajustado à oferta pós-conclusão) e histórico por exemplar; suítes filtradas de comprovantes sem falhas.
- [x] T103 [US3] Atualizar manual (cap. 42), matriz de testes e `PROGRESSO.md` com evidências.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependência; inicia imediatamente.
- **Foundational (Phase 2: T003–T025)**: depende do Setup; **BLOQUEIA** todas as histórias.
- **US1 (Phase 3: T026–T034)**: depende do Foundational. MVP.
- **US2 (Phase 4: T035–T039)**: depende do Foundational + T005/T030/T038 base da pré-visualização (US1); conteúdo de troca é independente do fluxo de venda.
- **US3 (Phase 5: T040–T048)**: depende do Foundational + rota/pré-visualização base (US1); histórico pode ser implementado depois de US1/US2.
- **US5 (Phase 6: T049–T056)**: depende do Foundational + `ReceiptPreviewViewModel`/`ReceiptPreviewScreen` (US1/US3); entrega pode rodar em paralelo com US2/US4 após a pré-visualização base.
- **US4 (Phase 7: T057–T067)**: depende do Foundational + pré-visualização base (US1); Ajustes e opções podem ser feitos em paralelo com US5.
- **US6 (Phase 8: T068–T076)**: depende do Foundational + emissão/pré-visualização (US1/US3); backup/legado independente de US4/US5.
- **US7 (Phase 9: T077–T087)**: depende de US1, US2, US4 e US5 para cobrir a interface/entrega completa.
- **Polish (Phase 10: T088–T096)**: depende de todas as histórias.

### Within Each User Story

- Testes listados primeiro devem **falhar** antes da implementação correspondente.
- Ordem: domínio/dados → ViewModel → tela/integração → testes instrumentados (cada tarefa indica dependências).
- Tarefas sem `[P]` têm dependência implícita indicada no texto ou na ordem da fase.

### Parallel Opportunities

- Setup: T001 e T002 em paralelo.
- Foundational: T003, T004, T005, T006, T007, T008, T010, T011, T012, T013, T016, T017 podem iniciar em paralelo; T009 depende de T007/T008; T014 depende de T013; T015/T018 dependem dos anteriores; T019–T025 em paralelo após a implementação correspondente.
- US1: T026, T027, T028 em paralelo; depois T029–T034.
- US2: T035 e T036 em paralelo; T037–T039 em sequência.
- US3: T040, T041, T042 em paralelo; T043–T048 em sequência.
- US5: T049, T050, T051 em paralelo; T052, T053, T054, T056 em paralelo; T055 depois.
- US4: T057, T058, T059, T060 em paralelo; T061–T067 em sequência/paralelo por arquivo.
- US6: T068, T069, T070 em paralelo; T071–T076 por arquivo.
- US7: T077–T082 em paralelo; T083–T087 em paralelo por arquivo, com dependências de UI.
- Polish: T088, T089, T090, T091, T092, T093 em paralelo; T094–T096 em sequência.

---

## Parallel Example: Foundational

```text
T003 ReceiptModels.kt          T007 Entidades Room          T013 NegotiationSnapshotRecorder
T004 ReceiptRules.kt           T008 ReceiptDao.kt           T016 ReceiptLayoutEngine
T005 ReceiptContentBuilder.kt  T011 ReceiptFileStore.kt     T017 ReceiptPdfPngRenderer
T006 ReceiptRepository.kt      T012 ReceiptTempCleaner.kt
```

## Parallel Example: User Story 5

```text
T049 ReceiptDeliveryTest.kt
T050 ReceiptDeliveryFlowTest.kt
T051 ReceiptSegmentationTest.kt
T052 ReceiptShareLauncher.kt
T053 ReceiptImageSaver.kt
T054 ReceiptPrint.kt
T056 AndroidManifest/file_paths (se necessário)
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Completar Setup (T001–T002).
2. Completar Foundational (T003–T025) — bloqueia todas as histórias.
3. Completar US1 (T026–T034).
4. **PARAR e VALIDAR**: executar US1 isoladamente (oferta, pré-view, emissão, cancelamento, integridade de negociação/acervo/anúncios/financeiro).
5. Demonstrar entrega incremental.

### Incremental Delivery

1. Setup + Foundational → fundação pronta (schema 8, snapshot, renderização).
2. US1 → MVP: venda com oferta e pré-visualização.
3. US2 → troca com estrutura própria.
4. US3 → histórico, emissão posterior e reemissão.
5. US5 → salvar/compartilhar/imprimir offline (PDF/PNG).
6. US4 → Ajustes → Comprovantes, personalização e privacidade.
7. US6 → legado, preservação histórica e backup.
8. US7 → responsividade, acessibilidade, erros, recuperação e desempenho.
9. Polish → manual/ajuda, regressão, rastreabilidade e validação final.

---

## Traceability Summary (CT → tarefas de teste principais)

| CT | Tarefas principais |
|---|---|
| CT-701, CT-702, CT-703 | T026, T027 |
| CT-704, CT-705, CT-706, CT-727, CT-731 | T035, T036, T039 |
| CT-707, CT-725 | T040, T048 |
| CT-708, CT-724 | T041, T042, T048 |
| CT-709 | T077, T087 |
| CT-710, CT-711, CT-712, CT-728 | T058, T059, T067 |
| CT-713, CT-714, CT-715, CT-717, CT-729, CT-732 | T049, T050, T082 |
| CT-716, CT-718, CT-730 | T077, T085 |
| CT-719, CT-720, CT-721, CT-722 | T068, T069, T070 |
| CT-723 | T023, T051 |
| CT-726 | T078, T086 |
| CT-732 | T049, T050, T082 |

## Notes

- `[P]` = arquivos diferentes, sem dependência de tarefa incompleta.
- `[Story]` mapeia a tarefa à história de usuário (US1–US7).
- Testes devem falhar antes da implementação correspondente; não enfraquecer asserções nem remover testes existentes.
- Nenhuma dependência nova, nenhuma alteração da Constituição, nenhuma escrita em negociação/acervo/anúncios/financeiro pela emissão.
- `tasks.md` é executável por uma LLM sem contexto adicional: cada tarefa cita arquivo e comportamento exatos.
- Implementação somente após autorização expressa; esta lista não executa código, migração, build, teste, commit ou push.

## Rastreabilidade constitucional e de requisitos (Anexo B / G5)

Esta matriz referencia todos os artigos e regras da Constituição aplicáveis a cada grupo de tarefas/testes. O detalhamento por cenário está na tabela CT acima e no texto de cada tarefa.

| Tarefas | Artigos e regras da Constituição | Requisitos e critérios principais |
|---|---|---|
| T001–T002 | Art. II.7, IV.1, IV.4, V.1, VII.12; R.2 | FR-733, FR-762; NFR-714, NFR-715 |
| T003–T006 | Art. I.4, I.9, I.11, I.12, II.1–II.6, IV.8, V.1–V.3, VI.11 | FR-702, FR-711–FR-717, FR-725, FR-731, FR-733; NFR-708, NFR-709 |
| T007–T010 | Art. I.4–I.10, I.12, V.2, V.5; R.1, R.2 | FR-719, FR-723, FR-725, FR-757; CA-721 |
| T011–T014 | Art. I.5–I.9, I.12, II.2, III.7–III.8, V.1–V.2, R.2, R.3 | FR-704, FR-719, FR-722–FR-724, FR-736, FR-760 |
| T015–T018 | Art. I.5, I.12, II.2–II.6, V.1–V.2, V.6, VI.10, VII.13 | FR-702, FR-704, FR-725–FR-728, FR-736, FR-740–FR-742, FR-759–FR-761; NFR-711, NFR-713 |
| T019–T025 | Art. I.9–I.12, II.6, V.1–V.5, V.8–V.10, VI.10, VII.10 | FR-702, FR-711–FR-718, FR-725–FR-728, FR-740–FR-741, FR-757; NFR-703, NFR-709; CA-721 |
| T026–T039 | Art. I.8–I.12, II.2, IV.1, IV.4–IV.7, V.1–V.2, V.10, VII.2, VII.5, VII.10–VII.12 | FR-701–FR-718, FR-745; NFR-705; CT-701–CT-706, CT-727, CT-731 |
| T040–T048 | Art. I.12, II.2, IV.3–IV.4, IV.7, V.1–V.2, V.10, VII.5, VII.10–VII.12 | FR-709–FR-710, FR-725–FR-729, FR-746–FR-747; CT-707, CT-708, CT-724, CT-725 |
| T049–T056 | Art. II.2, III.7–III.8, IV.1, IV.4–IV.5, V.1–V.2, V.10, VI.10, VII.5, VII.10–VII.12; R.9 | FR-708, FR-736, FR-738–FR-744; NFR-701–NFR-705, NFR-710; CT-713–CT-715, CT-717, CT-729, CT-732 |
| T057–T067 | Art. I.9, II.2, III.7–III.8, IV.1, IV.4, IV.6–IV.7, V.1–V.2, V.10, VII.2, VII.5, VII.10–VII.12 | FR-707, FR-732–FR-735, FR-737–FR-738; NFR-706, NFR-707, NFR-714; CT-710–CT-712, CT-728 |
| T068–T076 | Art. I.5–I.10, I.12, III.7, V.1–V.2, V.5, VI.7, VI.10–VI.11; R.1, R.2 | FR-719–FR-724, FR-757–FR-758, FR-760; CA-720–CA-722; CT-719–CT-722 |
| T077–T087 | Art. I.12, III.7–III.8, IV.1, IV.4–IV.7, V.1–V.2, V.8–V.10, VI.10, VII.1–VII.12; R.9, R.12 | FR-708, FR-730, FR-736, FR-748–FR-751, FR-759–FR-761; NFR-701–NFR-707, NFR-713; CT-709, CT-716, CT-718, CT-723, CT-726, CT-730 |
| T088–T096 | Art. I.8, II.2, IV.1, IV.4, IV.6, V.1–V.2, V.4, V.8–V.10, VI.10, VII.10, VII.12; Anexo B; G4–G6 | FR-756, FR-762–FR-763; NFR-708–NFR-712, NFR-715; CA-730–CA-732 |
| T097–T103 | Art. I.12, II.2, IV.3–IV.4, IV.7, V.1–V.2, V.10 | FR-746a, FR-752, FR-754, FR-756; CT-707, CT-708, CT-724, CT-725 |

**Cobertura da matriz:** T001–T103 (103/103 tarefas).
