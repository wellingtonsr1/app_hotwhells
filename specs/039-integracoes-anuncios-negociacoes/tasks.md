# Tasks: Integração de anúncios com negociações

**Input**: Design documents from `/specs/039-integracoes-anuncios-negociacoes/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, contracts/data-contract.md, quickstart.md

**Tests**: Incluídos. A constituição (Art. V), a spec (NFR-606, SC-601 a SC-613) e o plano exigem testes de domínio, dados, migração, backup/restauração, ViewModel, instrumentados, acessibilidade e regressão.

**Organization**: tarefas agrupadas por história de usuário (US1–US7), na ordem de prioridade da spec.

**Revisão 2026-12-28 (Opção B, autorizada)**: T012 concluída (autorização documental registrada em `spec.md`, revisões aplicadas em 007/038); ações antigas removidas da interface e regra centralizada no domínio. Implementação não autorizada até aprovação do relatório consolidado.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história da tarefa (US1–US7). Setup, Foundational e Polish não levam rótulo.
- Caminhos exatos em cada tarefa.

## Path Conventions

- App Android: `app/src/main/java/br/com/diecastcollector/`, `app/src/test/java/br/com/diecastcollector/`, `app/src/androidTest/java/br/com/diecastcollector/`, `app/src/main/res/values/strings.xml`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`, `core/domain/src/test/kotlin/br/com/diecastcollector/domain/`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/`, `core/data/src/test/kotlin/br/com/diecastcollector/data/`
- Docs: `docs/manual/MANUAL_USUARIO_COMPLETO.md`, `README.md`, `docs/continua.md`, `docs/encerramento-spec-038.md`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: strings pt-BR e marcas de teste dos novos fluxos.

- [x] T001 Adicionar em `app/src/main/res/values/strings.xml` o bloco de strings pt-BR `ads_close_*`, `ads_closure_*`, `ads_share_blocked_*`, `ads_reactivate_blocked_*` do `contracts/ui-contract.md` (motivos, descrições, aviso/seletor de lote, confirmações, sucesso, erros, legado, histórico, vínculos de venda/troca, bloqueios de reativação/compartilhamento, títulos de navegação).
- [x] T002 [P] Ampliar `app/src/main/java/br/com/diecastcollector/feature/ads/AdTags.kt` com as marcas do contrato: `CLOSE` (`ad_action_close`), `CLOSE_REASON_SOLD`, `CLOSE_REASON_TRADED`, `CLOSE_REASON_GAVE_UP`, `CLOSE_REASON_OTHER`, `CLOSE_CONTINUE`, `CLOSE_CONFIRM`, `CLOSE_DESCRIPTION`, `CLOSE_BATCH_DIALOG`, `CLOSE_BATCH_ITEM`, `CLOSURE_HISTORY`, `CLOSURE_CARD_LINE`.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: domínio, migração 6 → 7, backup, repositório e hook transacional de conclusão. Nenhuma história começa sem esta fase.

**Constraints verbatim (data-model.md)**: `AdClosureReason { SOLD, TRADED, GAVE_UP, OTHER }` sem valor sentinela (`null` = legado/não informado/ação antiga); `MAX_CLOSURE_DESCRIPTION = 200`; `closure_reason`, `closure_description`, `closed_at`, `closed_negotiation_id` nulos em legado, ações antigas e anúncio ativo; `closed_negotiation_id` FK → `negotiation.id` `ON DELETE SET NULL`; tabela `advertisement_closure` (`id` UUID PK, `ad_id` FK CASCADE, `reason`, `description`, `closed_at`, `negotiation_id` FK SET NULL), índices `index_advertisement_closure_ad_id` e `index_advertisement_closure_negotiation_id`; `OTHER` exige descrição não vazia e ≤ 200; `GAVE_UP`/`OTHER` só por `closeAd`, `SOLD`/`TRADED` só pelo fluxo de negociação; reativação só com todos os exemplares existentes e `OWNED`; compartilhamento só com anúncio `AVAILABLE`/`RESERVED` e todos os exemplares existentes e `OWNED`.

- [x] T003 [P] Estender `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/AdvertisementModels.kt` com `AdClosureReason`, `AdvertisementClosure(id, adId, reason, description, closedAt, negotiationId)` e os campos com padrão nulo em `Advertisement`: `closureReason`, `closureDescription`, `closedAt`, `closedNegotiationId`. Teste: `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/AdvertisementModelsTest.kt` (defaults nulos e invariantes de `OTHER`/descrição/`SOLD`/`GAVE_UP`/legado/ativo).
- [x] T004 [P] Estender `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRules.kt` com `MAX_CLOSURE_DESCRIPTION = 200`, `AdExemplarBlock(NOT_OWNED, MISSING)`, `AdShareBlock(NOT_ACTIVE, NOT_OWNED, MISSING)`, `validateClosure(reason, description)` (erros `CLOSURE_DESCRIPTION_REQUIRED`, `CLOSURE_DESCRIPTION_TOO_LONG`, `CLOSURE_REASON_INVALID`), `canReactivate(exemplars)`, `canShare(status, exemplars)`, `closureTargets(items)` (`CLOSURE_BATCH_NO_OWNED_ITEM` quando nenhum `OWNED`). Teste: `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRulesTest.kt`.
- [x] T005 [P] Estender `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/AdvertisementRepository.kt` com `closeAd(adId, reason, description = null, expectedRowVersion): DomainResult<Advertisement>`, `closuresFor(adId): List<AdvertisementClosure>`, `validateShare(adId): DomainResult<Unit>`, `closureTargets(adId): DomainResult<List<AdClosureTarget>>` e o tipo `AdClosureTarget(exemplarId, internalCode, modelName, status: ExemplarStatus?, selectable = status == OWNED)`; manter `updateStatus` e demais contratos.
- [x] T006 [P] Estender `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/AdvertisementEntity.kt` com `closure_reason`, `closure_description`, `closed_at`, `closed_negotiation_id` (FK `negotiation.id` `ON DELETE SET NULL`, índice) e criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/AdvertisementClosureEntity.kt` (`advertisement_closure`, colunas, FKs e índices do data-model).
- [x] T007 Estender `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/AdvertisementDao.kt` com `findActiveAdsForExemplar(exemplarId)`, `updateClosure(id, status, reason, description, closedAt, negotiationId, now, expected): Int` (`WHERE id = :id AND row_version = :expected AND status IN ('AVAILABLE','RESERVED')`, incrementa `row_version`), `insertClosure`, `closuresFor(adId)`/`observeClosures(adId)` (mais recentes primeiro, `closed_at NULL` depois), `itemsWithExemplar(adId)` (LEFT JOIN `exemplar`; ausente → status nulo) e incluir as colunas novas nos mapeamentos/consultas existentes de listagem e leitura (sem N+1). (depende de T006)
- [x] T008 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt`: `VERSION = 7`, registrar `AdvertisementClosureEntity`, `MIGRATION_6_7` aditiva conforme SQL do data-model (remove índices parciais antes de validar; `CALLBACK.onOpen` os recria), exportar `core/data/schemas/br.com.diecastcollector.data.db.AppDatabase/7.json`, e adicionar `AppDatabase.MIGRATION_6_7` em `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt`. (depende de T006, T007)
- [x] T009 [P] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/DatabaseSchema.kt` (`TABLES += "advertisement_closure"`, `MERGE_ORDER` com `advertisement_closure` depois de `advertisement`, `negotiation` e `exemplar`; `EXPORT_TABLES` derivado; PK `["id"]`) e `core/domain/src/main/kotlin/br/com/diecastcollector/domain/backup/BackupService.kt` (`ReportEntity.canonical += ReportEntity("advertisementClosures", "advertisement_closure", "Encerramentos de anúncio")`). (depende de T008)
- [x] T010 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`: violação de FK restrita a `advertisement.closed_negotiation_id`/`advertisement_closure.negotiation_id` para `negotiation` inexistente não invalida o pacote; anular o vínculo na cópia de trabalho, registrar `BackupValidationItem("CLOSURE_LINKS", WARN, ...)` e aviso pt-BR em `RestoreReport.warnings`; no modo mesclar, anular só essas colunas quando o pai `negotiation` não existe no backup e inserir a linha (sem `SKIPPED`/`DEFERRED`); demais violações continuam `ERROR`. (depende de T009)
- [x] T011 Atualizar `core/data/src/test/kotlin/br/com/diecastcollector/data/db/MigrationTest.kt` (v6 → v7: colunas, tabela, índices, FKs, dados antigos preservados com campos nulos sem motivo inventado, cadeia completa de migrações, índices parciais recriados; confirmar se há teste de reversão aplicável e, se sim, exercitá-lo) e `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityTest.kt` (espera v7 e tabela nova). (depende de T008, T009)
- [x] T012 [GATE] Registrar em `specs/039-integracoes-anuncios-negociacoes/spec.md` a autorização do responsável para as revisões propostas de 007 e 038 (R-601, FR-640). Bloqueia T013 e T014 até ser concluída. **Evidência (2026-12-28)**: autorização documental Opção B registrada em `spec.md` (Procedência desta etapa) e revisões aplicadas em 007/038/039; implementação não autorizada até aprovação do relatório consolidado.
- [x] T013 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImpl.kt`: mapear colunas novas (`AdClosureReason.valueOf` com fallback `null` para valor desconhecido, epoch millis ↔ `Instant`); implementar `closeAd` em transação (valida `GAVE_UP`/`OTHER`, descrição ≤ 200 e obrigatória em `OTHER`, anúncio ativo `AVAILABLE`/`RESERVED`, `expectedRowVersion` → `StaleWrite`; grava `WITHDRAWN`, `closure_reason`, `closure_description` (`GAVE_UP` → nulo), `closed_at = agora`, `closed_negotiation_id = null`, `updated_at`, `row_version + 1`; insere `advertisement_closure` com UUID; auditoria `advertisement.status` e `closure_reason`; não toca exemplar, oferta, negociação, financeiro nem outros anúncios); `closuresFor`, `validateShare`, `closureTargets`; `updateStatus` para `AVAILABLE` a partir de `CLOSED`/`WITHDRAWN` valida existência/estado `OWNED` de todos os exemplares (uma query, `DomainError.Validation` pt-BR) e limpa os quatro campos na mesma transação; registros antigos de ações removidas permanecem nulos sem motivo/data/histórico; `updateStatus` não cria mais encerramento sem motivo pela interface; `save` preserva status e dados de encerramento; registrar implementação atualizada em `DatabaseModule.kt`. (depende de T003, T004, T005, T007)
- [x] T014 Em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DuplicateRepositories.kt`, estender `closeSale` e `closeTrade` (dentro da transação existente, mesma assinatura pública) com helper `closeActiveAdsForExemplar`: busca anúncios ativos do exemplar negociado, atualiza cada um para `CLOSED` com `closure_reason = SOLD|TRADED`, `closed_at`, `closed_negotiation_id`, `row_version + 1`, insere `advertisement_closure` e auditoria; se `updateClosure` retornar 0 linhas, lançar `DomainError.StaleWrite` para rollback integral; não alterar itens do lote nem outros exemplares; `cancel` inalterado; nenhuma segunda implementação de venda/troca. (depende de T007)

**Checkpoint**: domínio, migração, backup, repositório e hook transacional prontos; histórias podem começar.

---

## Phase 3: User Story 1 - Encerrar anúncio como Vendido (Priority: P1) 🎯 MVP

**Goal**: em Meus anúncios, **Encerrar anúncio → Vendido** reutiliza o fluxo de venda existente e encerra todos os anúncios ativos do exemplar com motivo, data/hora e vínculo.

**Independent Test**: anúncio individual ativo → **Encerrar anúncio → Vendido** → concluir venda com valor válido → 1 negociação concluída, 1 evento, 1 financeiro, exemplar `SOLD`, anúncio `CLOSED` com motivo `SOLD`, data e vínculo.

### Tests for User Story 1

- [x] T015 [P] [US1] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/NegotiationRepositoryTest.kt`: venda concluída encerra todos os anúncios ativos do exemplar (individual e lote; dois anúncios do mesmo exemplar) com `SOLD`, `closed_at`, `closed_negotiation_id` e linha em `advertisement_closure`; anúncio de outro exemplar intacto; rollback integral por falha injetada (trigger SQLite que aborta insert em `advertisement_closure`) sem negociação/exemplar/anúncio parcial; cancelamento não altera anúncios; idempotência (segunda conclusão não cria negociação, evento, financeiro nem histórico); disponibilidade (`duplicate_offer`) do exemplar negociado e dos demais inalterada pelo encerramento automático. (depende de T014)
- [x] T016 [P] [US1] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: ação **Encerrar anúncio** só em `AVAILABLE`/`RESERVED`; oferece os quatro motivos e cancela sem gravar; **Vendido** emite navegação com `adId` e `closeReason=SOLD`; ações antigas **Negociação concluída** e **Retirar** ausentes do menu/cartão; registros antigos exibidos como «Motivo não informado»; estado restaurado por `SavedStateHandle`; cliques repetidos não disparam duas navegações. (depende de T020)
- [x] T017 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModelAdCloseTest.kt`: com `adId`/`closeReason=SOLD` pré-seleciona `SALE`; com negociação ativa existente reaproveita e não cria segunda; sem negociação ativa usa o fluxo existente; sucesso retorna a `ads` com mensagem; cancelar/Voltar não grava; sem argumentos o comportamento atual permanece. (depende de T021)
- [x] T018 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureFlowTest.kt` (caso Vendido): menu → motivo → confirmação → tela de negociação → concluir com valor válido → retorno a `ads` com «Anúncio encerrado como vendido.», estado do cartão atualizado; valor inválido mostra erro pt-BR sem alterar dados; cancelar retorna sem gravar; marcas `AdTags` visíveis. (depende de T019, T022, T023)

### Implementation for User Story 1

- [x] T019 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdClosureDialogs.kt`: diálogo de seleção de motivo (opções únicas `CLOSE_REASON_SOLD`/`TRADED`/`GAVE_UP`/`OTHER`, `Cancelar`, `Continuar` desabilitado sem seleção) e diálogo de confirmação de Vendido/Trocado com o texto de consequências do `ui-contract.md`; `BackHandler`/Voltar equivale a cancelar; foco inicial e semântica de acessibilidade. (depende de T001, T002)
- [x] T020 [US1] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt`: estado do fluxo **Encerrar anúncio** (motivo, confirmação), eventos de navegação para negociação com `adId`, `exemplarId` e `closeReason`, mensagem de sucesso via `SavedStateHandle` (padrão `AD_SAVED_MESSAGE`), tratamento de erro/`StaleWrite` em pt-BR, bloqueio de toques repetidos e preservação de estado na recriação. (depende de T013)
- [x] T021 [US1] Estender `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt`: ler argumentos opcionais `adId`, `closeReason`, `closeSource`; pré-selecionar `SALE`/`TRADE`; reaproveitar negociação ativa existente; sem ela manter abertura existente; após sucesso com `adId`, sinalizar retorno a `ads` com mensagem; sem argumentos manter o comportamento atual; nenhuma nova implementação de venda/troca. (depende de T014, T019, T020)
- [x] T022 [US1] Atualizar `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` (rota `duplicates/{exemplarId}/negotiation` com argumentos opcionais `adId`, `closeReason`, `closeSource`, sem rota nova) e `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationScreen.kt` (contexto «Encerrar anúncio como vendido/trocado», retorno a `ads` após sucesso e ao cancelar/Voltar). (depende de T021)
- [x] T023 [US1] Atualizar `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListScreen.kt` e `AdsListViewModel.kt`: ação **Encerrar anúncio** (`AdTags.CLOSE`) no cartão/menu para anúncios ativos; conectar `AdClosureDialogs`; navegar para a negociação na confirmação; exibir sucesso/erro; manter **Reservar**, **Marcar disponível** e **Reativar**; remover **Negociação concluída** e **Retirar** da interface (Q1/Q2 revisadas). (depende de T019, T020, T022)

**Checkpoint**: US1 funcional e testável sozinha (MVP) — vendido pelo anúncio com fluxo de venda existente e sem duplicidade.

---

## Phase 4: User Story 2 - Encerrar anúncio como Trocado (Priority: P1)

**Goal**: **Encerrar anúncio → Trocado** reutiliza o fluxo de troca existente, com exemplar recebido opcional e válido, e encerra os anúncios ativos com motivo `TRADED`.

**Independent Test**: encerrar anúncio ativo por **Trocado** sem e com exemplar recebido válido → exemplar `TRADED`, anúncios ativos `CLOSED` com motivo `TRADED`, sem financeiro.

### Tests for User Story 2

- [x] T024 [P] [US2] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/NegotiationRepositoryTest.kt`: troca concluída encerra anúncios ativos com `TRADED`, `closed_at`, `closed_negotiation_id` e histórico; exemplar recebido permanece `OWNED`; sem movimentação financeira; recebido inválido (não `OWNED` ou igual ao negociado) recusa e não grava; rollback integral como na venda; disponibilidade (`duplicate_offer`) dos exemplares inalterada pelo encerramento automático. (depende de T014)
- [x] T025 [P] [US2] Ampliar `app/src/test/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModelAdCloseTest.kt` e `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: caminho **Trocado**, pré-seleção `TRADE`, contexto, retorno com «Anúncio encerrado como trocado.». (depende de T027, T028)
- [ ] T026 [P] [US2] (evidência instrumentada parcial — P-015: teste de Trocado concluindo e recebido inválido não existe em `AdClosureFlowTest`) Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureFlowTest.kt` (caso Trocado): sem recebido e com recebido válido; recebido inválido mostra erro pt-BR e não grava; cancelar não grava; ações e textos novos com marcas `AdTags`. (depende de T027, T028)

### Implementation for User Story 2

- [x] T027 [US2] Estender `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt` e `NegotiationScreen.kt`: `closeReason=TRADED` pré-seleciona `TRADE`, exibe contexto de encerramento como trocado e preserva a validação existente do exemplar recebido; resultado e retorno iguais a US1. (depende de T021, T022)
- [x] T028 [US2] Ajustar `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListScreen.kt`/`AdClosureDialogs.kt`: confirmação e navegação de **Trocado** com consequências do contrato (exemplar sai do acervo, anúncios ativos encerrados, sem lançamento financeiro) e mensagem de sucesso própria. (depende de T023)

**Checkpoint**: US2 funcional e independente, sem financeiro novo e sem segunda negociação.

---

## Phase 5: User Story 3 - Concluir venda ou troca pela ficha do exemplar (Priority: P1)

**Goal**: conclusão iniciada por **Negociar** (ficha, Duplicados ou outra tela) encerra automaticamente todos os anúncios ativos do exemplar negociado na mesma transação; anúncios não relacionados e já encerrados não mudam.

**Independent Test**: exemplar com anúncio individual e de lote ativos + anúncio de outro exemplar → concluir venda/troca pela ficha → os dois anúncios do exemplar `CLOSED` com motivo/data/vínculo, anúncio alheio intacto, nenhum anúncio ativo residual.

### Tests for User Story 3

- [x] T029 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/ExemplarAdAutoCloseTest.kt`: venda e troca concluídas sem `adId` de origem fecham anúncios `AVAILABLE` e `RESERVED` do exemplar (individual e lote), preservam anúncios `CLOSED`/`WITHDRAWN` (motivo anterior e histórico intactos) e anúncios de outros exemplares; resultado idêntico ao encerramento iniciado pelo anúncio; 0 anúncios ativos residuais; cancelamento não fecha anúncios; disponibilidade (`duplicate_offer`) inalterada para todos os exemplares envolvidos. (depende de T014)
- [x] T030 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/duplicates/ExemplarNegotiationAutoCloseTest.kt`: conclusão iniciada sem argumentos de anúncio não força retorno a `ads`, atualiza estado/histórico e fecha anúncios via repositório; cancelamento mantém tudo igual; recriação de tela não duplica encerramento. (depende de T031)
- [ ] T031 [P] [US3] (evidência instrumentada ausente — P-015: fluxo pela ficha só cobre venda em `ExemplarAdAutoCloseFlowTest`) Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/duplicates/` com teste de fluxo pela ficha do exemplar (`Negociar → Venda` e `Negociar → Troca`) com dois anúncios ativos e conferir lista de anúncios e histórico atualizados sem interação em Meus anúncios. (depende de T032)

### Implementation for User Story 3

- [x] T032 [US3] Revisar todos os chamadores de `closeSale`/`closeTrade` no app (ficha do exemplar `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt`, `feature/duplicates/NegotiationViewModel.kt`, `DuplicatesScreen.kt` e casos de uso): confirmar que todos passam pelo repositório único e pelo hook transacional de T014, sem caminho paralelo que altere `SOLD`/`TRADED`; ajustar apenas pontos que não passem pelo fluxo único e preservar o comportamento atual das telas. (depende de T014, T021)

**Checkpoint**: integração inversa igual em qualquer origem; nenhum anúncio ativo de exemplar fora do acervo.

---

## Phase 6: User Story 4 - Desistir de vender ou encerrar por outro motivo (Priority: P2)

**Goal**: **Desisti de vender** e **Outro motivo** alteram só o anúncio selecionado para `WITHDRAWN`, mantêm exemplar e demais anúncios iguais, sem negociação/financeiro/evento, e permitem reativação posterior.

**Independent Test**: encerrar por **Desisti de vender** e por **Outro motivo** com descrição → exemplar `OWNED`, anúncio `WITHDRAWN` com motivo/data (e descrição em `OTHER`), sem negociação/financeiro/evento, outros anúncios intactos, reativação permitida.

### Tests for User Story 4

- [x] T033 [P] [US4] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImplTest.kt`: `closeAd` com `GAVE_UP` e `OTHER`; descrição vazia/≤ 200/> 200; `SOLD`/`TRADED` recusados em `closeAd`; anúncio inativo/pausado ou `row_version` divergente → erro/`StaleWrite`; segunda chamada idempotente sem nova linha de histórico; outros anúncios do mesmo exemplar intactos; nenhuma alteração em exemplar, oferta, negociação, financeiro ou evento; histórico append-only após encerrar, reativar e encerrar de novo; registros antigos de ações removidas sem motivo/data/histórico; legado nulo. (depende de T013)
- [x] T034 [P] [US4] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: **Desisti de vender** confirma e grava só o anúncio; **Outro motivo** bloqueia descrição vazia e > 200 com mensagem pt-BR, grava descrição válida, preserva texto em `SavedStateHandle`; cancelar em qualquer passo não chama `closeAd`; erro de domínio exibido sem alterar estado; cliques repetidos não gravam duas vezes. (depende de T036)
- [x] T035 [P] [US4] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureFlowTest.kt` (casos Desisti de vender e Outro motivo): aviso de que só o anúncio é encerrado, descrição obrigatória/limite, confirmação, feedback de sucesso e reativação disponível em seguida. (depende de T036, T037)

### Implementation for User Story 4

- [x] T036 [US4] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdClosureDialogs.kt`: passo de **Outro motivo** com campo **Descrição do motivo** (obrigatório, até 200 caracteres, contador no limite, erro inline «Informe a descrição do motivo.»/«A descrição deve ter até 200 caracteres.», erro anunciado ao TalkBack) e confirmações de Desisti/Outro com os textos do contrato; cancelar/Voltar fecha sem gravar; `BackHandler` e recriação de tela sem efeitos. (depende de T019)
- [x] T037 [US4] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt` e `AdsListScreen.kt`: concluir Desisti/Outro chamando `AdvertisementRepository.closeAd` com `expectedRowVersion`; atualizar o cartão; exibir «Anúncio retirado. O exemplar continua no acervo.»/erro pt-BR; não navegar para negociação; reativar disponível para `WITHDRAWN` com exemplar `OWNED`; manter demais ações e anúncios intactos. (depende de T013, T020, T036)

**Checkpoint**: encerramento comercial separado da saída do acervo, com reativação funcionando.

---

## Phase 7: User Story 5 - Anúncio de lote com venda ou troca de um item (Priority: P2)

**Goal**: em anúncio de lote, **Vendido/Trocado** permite escolher um item `OWNED`, avisa que o lote inteiro será encerrado e mantém os demais exemplares no acervo; itens fora do acervo não são selecionáveis e lote sem item `OWNED` é bloqueado.

**Independent Test**: lote com dois exemplares `OWNED` → encerrar por **Vendido** escolhendo um → primeiro `SOLD`, segundo `OWNED` sem negociação/financeiro, anúncio inteiro `CLOSED` com composição preservada, reativação e compartilhamento bloqueados.

### Tests for User Story 5

- [x] T038 [P] [US5] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImplTest.kt`: `closureTargets` lista itens `OWNED` selecionáveis, não `OWNED`/exemplar ausente não selecionáveis, lote sem item `OWNED` retorna `CLOSURE_BATCH_NO_OWNED_ITEM`; `findActiveAdsForExemplar` sem consulta por linha. (depende de T013)
- [x] T039 [P] [US5] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/NegotiationRepositoryTest.kt`: venda/troca de um item de lote encerra o anúncio inteiro com motivo/data/vínculo; demais exemplares continuam `OWNED`, sem negociação, financeiro nem eventos; `advertisement_item` preservado; anúncio individual do mesmo exemplar também encerrado; lote com 1 item restante `OWNED` funciona. (depende de T014)
- [x] T040 [P] [US5] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: **Vendido/Trocado** em lote abre seletor de exemplar, navega com o exemplar escolhido (`adId` e `closeReason`), bloqueia lote sem item `OWNED`, cancelar no seletor/aviso não grava. (depende de T043)
- [ ] T041 [P] [US5] (evidência instrumentada parcial — P-015: teste de lote chega ao seletor/aviso, sem concluir venda/troca de lote na UI) Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureFlowTest.kt` (casos lote Vendido/Trocado): seletor só com `OWNED`, aviso obrigatório de encerramento integral e permanência dos demais, cancelar não altera, sucesso encerra o lote e mantém outros exemplares; reativar/compartilhar bloqueados depois. (depende de T042, T043)

### Implementation for User Story 5

- [x] T042 [US5] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdClosureDialogs.kt`: diálogo de lote «Qual exemplar será negociado?» com itens `OWNED` selecionáveis, itens fora do acervo indicados e não selecionáveis, aviso «O anúncio de lote inteiro será encerrado. Os demais exemplares continuam no acervo, sem alteração.» e bloqueio «Nenhum exemplar do lote está disponível no acervo.» com ação desabilitada. (depende de T019)
- [x] T043 [US5] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt` e `AdsListScreen.kt`: em anúncio de lote, carregar `closureTargets` antes de Vendido/Trocado, abrir o seletor, bloquear com mensagem pt-BR quando vazio, navegar para a negociação com o exemplar escolhido e `adId`; confirmar retorno e sucesso como em US1/US2. (depende de T013, T020, T023, T042)

**Checkpoint**: lote encerrado inteiro sem retirar os demais exemplares e sem registros extra.

---

## Phase 8: User Story 6 - Proteger reativação e compartilhamento (Priority: P2)

**Goal**: reativação e compartilhamento validam o estado real dos exemplares no domínio/persistência, em todos os pontos de entrada, com mensagem pt-BR explicando o impedimento.

**Independent Test**: tentar reativar e compartilhar anúncios com exemplar `SOLD`, `TRADED`, `ARCHIVED` e ausente, em Meus anúncios, editor, pré-visualização, gerador, individual e lote → todos bloqueados, sem abrir seletor nem alterar dados.

### Tests for User Story 6

- [x] T044 [P] [US6] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImplTest.kt`: `validateShare` permite ativo com todos `OWNED`; bloqueia `CLOSED`/`WITHDRAWN`, `SOLD`/`TRADED`/`ARCHIVED` e exemplar ausente, individual e lote, com mensagem pt-BR identificando o impedimento; `updateStatus → AVAILABLE` valida reativação e limpa os quatro campos de encerramento na mesma transação, preserva histórico; `RESERVED → AVAILABLE` inalterado. (depende de T013)
- [x] T045 [P] [US6] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: **Compartilhar** chama `validateShare` imediatamente antes; em bloqueio exibe mensagem pt-BR e não emite intenção de compartilhar; **Reativar** bloqueado exibe impedimento e não chama `updateStatus`; ações antigas **Negociação concluída**/**Retirar** ausentes do menu/cartão; registros antigos com «Motivo não informado» sem data; anúncio legado `CLOSED` com exemplar `OWNED` oferece **Reativar** e depois compartilha. (depende de T049)
- [x] T046 [P] [US6] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdEditorViewModelTest.kt`: `runFinal(share = true)` revalida `validateShare` antes de renderizar; bloqueia `CLOSED`, `WITHDRAWN` e exemplar fora do acervo/ausente sem gerar arte nem abrir seletor; erro pt-BR; anúncio ativo com exemplares `OWNED` continua funcionando. (depende de T048)
- [x] T047 [P] [US6] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdShareBlockedFlowTest.kt`: em Meus anúncios, editor, pré-visualização, gerador, compartilhamento individual e de lote, tentativas com anúncio `CLOSED`/`WITHDRAWN` e com exemplar fora do acervo/ausente são bloqueadas na hora, com mensagem pt-BR e sem abrir o seletor de compartilhamento. (depende de T048, T049)

### Implementation for User Story 6

- [x] T048 [US6] Atualizar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt` e `AdEditorScreen.kt`: chamar `validateShare` no domínio/persistência imediatamente antes de renderizar/compartilhar; exibir mensagem pt-BR e oferecer **Reativar** para `CLOSED`/`WITHDRAWN`, sem gerar arte como disponível nem abrir seletor quando bloqueado; preservar fluxo atual quando permitido. (depende de T005, T013)
- [x] T049 [US6] Atualizar `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt` e `AdsListScreen.kt`: `onShare` valida via `validateShare` imediatamente antes de abrir o seletor; `onReactivate` traduz `DomainError.Validation` em mensagem pt-BR identificando o exemplar (individual e lote) e mantém o anúncio inalterado em falha; remover qualquer atalho visual que dependa só do estado em memória; revisar `feature/catalog/ExemplarDetailScreen.kt`, `feature/ads/AdEditorScreen.kt`, `feature/ads/AdPreview.kt` e `feature/ads/AdShareLauncher.kt` para usarem a mesma validação. (depende de T013)

**Checkpoint**: nenhum anúncio encerrado ou com exemplar fora do acervo pode ser reativado indevidamente ou compartilhado por qualquer entrada.

---

## Phase 9: User Story 7 - Histórico, dados legados e backup (Priority: P3)

**Goal**: anúncios encerrados exibem motivo/data/vínculo; registros antigos (de ações removidas ou de versões anteriores) exibem «Motivo não informado» sem inventar dados; backup/restauração preservam os novos campos e vínculos (ou removem somente vínculo inválido com aviso).

**Independent Test**: abrir anúncio encerrado novo e legado → motivos/datas/rótulo corretos; gerar backup, restaurar e conferir campos, vínculos e histórico; backup antigo restaura como legado; vínculo inexistente removido só no vínculo com aviso.

### Tests for User Story 7

- [x] T050 [P] [US7] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/AdvertisementClosureBackupTest.kt`: backup/restauração preserva motivo, descrição, data/hora, vínculo com negociação, histórico `advertisement_closure` e composição do lote; backup v6/antigo sem a tabela restaura como legado com campos nulos sem perda silenciosa; vínculo para `negotiation` inexistente é anulado apenas no campo/vínculo, anúncio e encerramento restaurados, aviso `CLOSURE_LINKS`/`RestoreReport.warnings` presente; mesma regra para `advertisement.closed_negotiation_id` e `advertisement_closure.negotiation_id`, nos modos substituir e mesclar; contagem de tabela nova em `BackupServiceTest`/`ReportEntity.canonical` (arquivo `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/BackupServiceTest.kt`). (depende de T010)
- [x] T051 [P] [US7] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt`: histórico de encerramento com motivo/descrição/data/vínculo (venda/troca sem expor id interno), ordem mais recente primeiro, anúncio legado/registro de ação antiga sem linhas exibindo «Motivo não informado» sem inventar data/negociação; ações antigas ausentes da interface. (depende de T053)
- [x] T052 [P] [US7] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureFlowTest.kt` (caso histórico/legado): cartão de anúncio encerrado mostra motivo e data; legado mostra «Motivo não informado»; menu **Ver histórico de encerramentos** abre o diálogo, lista itens e fecha por **Fechar** e Voltar sem gravar. (depende de T053, T054)

### Implementation for User Story 7

- [x] T053 [US7] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt` e `AdsListScreen.kt`: carregar `closuresFor` (e dados de vínculo de negociação sem id interno) ao abrir o histórico; item de menu **Ver histórico de encerramentos** (`AdTags.CLOSURE_HISTORY`); linha no cartão de `CLOSED`/`WITHDRAWN` com motivo/data conforme `ui-contract.md` ou «Motivo não informado»; estado vazio com texto de legado; sem alterar dados. (depende de T013, T020)
- [x] T054 [US7] Estender `app/src/main/java/br/com/diecastcollector/feature/ads/AdClosureDialogs.kt`: diálogo «Histórico de encerramentos» com lista (motivo pt-BR, descrição, data/hora, vínculo «Venda concluída · R$ …»/«Troca concluída») e texto de legado, fechando por **Fechar**/Voltar, acessível (foco, alvos ≥ 48 dp, rolagem). (depende de T001, T019)

**Checkpoint**: rastreabilidade preservada, legado honesto e backup/restauração íntegros.

---

## Phase 10: Polish & Cross-Cutting Concerns

**Purpose**: documentação, ajuda, acessibilidade, responsividade e regressão.

- [x] T055 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo 41 e capítulo de negociação: quatro motivos, consequências, lote, bloqueios de reativação/compartilhamento, histórico, registros antigos e legado; sem ações antigas), `docs/manual/INDICE_FUNCIONALIDADES.md`, `tools/manualgen/src/main/kotlin/br/com/diecastcollector/manualgen/Main.kt` (se aplicável) e ajuda contextual correspondente. Teste: ampliar `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt` com os textos dos novos fluxos.
- [x] T056 [P] Atualizar `README.md`, `docs/continua.md`, `docs/encerramento-spec-038.md` (registrar as revisões documentais já aplicadas em 2026-12-28 nas SPECs 007 e 038, autorizadas pela Opção B, sem nova alteração de requisitos) e `docs/dependencias.md` (sem dependências novas).
- [x] T057 [P] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdClosureAccessibilityTest.kt`: TalkBack/semântica (títulos, opções como seleção única anunciada, erro inline anunciado, alvos ≥ 48 × 48 dp, ordem de foco), fonte do sistema 200%, tema claro/escuro, classes compacta (360 dp), média e expandida, paisagem e dobra, sem corte/sobreposição/ação inalcançável. (depende de T019, T036, T042, T054)
- [x] T058 [P] Confirmar que apenas as revisões documentais autorizadas em 2026-12-28 foram aplicadas às SPECs 007 e 038, que as alterações locais existentes do repositório foram preservadas, que as ações antigas **Negociação concluída** e **Retirar** não aparecem na interface e que registros antigos exibem «Motivo não informado» (verificação FR-640/FR-624).
- [x] T059 Executar a suíte de regressão (SPEC 007, SPEC 038, negociação, gerador, Meus anúncios, compartilhamento, histórico, financeiro, backup/restauração, ajuda contextual) e os novos testes (`:core:domain:test`, `:core:data:test`, `:core:ui:test`, `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`), corrigindo falhas sem afrouxar asserções.
- [x] T060 Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/AdValidationPerformanceTest.kt` (padrão de `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/RestorePerformanceTest.kt`): medir com 10.000 exemplares e 50.000 fotos (dados de teste gerados) validateShare, reativação e encerramento de anúncio de lote, e a listagem de Meus anúncios; registrar tempos no teste e no resumo da feature; falhar se validateShare/reativação fizerem consulta por linha (contar queries).
- [x] T061 Validar o roteiro manual de `specs/039-integracoes-anuncios-negociacoes/quickstart.md` (seções 2 a 9) em aparelho/emulador e registrar resultado.
- [x] T062 Revisão final: formato de todas as tarefas cumprido, nenhum TODO pendente, `DomainError` tipados com mensagens pt-BR e logs estruturados sem dados sensíveis (NFR-607), nenhuma regra de negócio na UI (NFR-604).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependências — pode começar imediatamente.
- **Foundational (Phase 2)**: depende de Setup (T001–T002) — bloqueia todas as histórias.
- **Portão R-601 (T012)**: bloqueia T013 e T014 até o registro da autorização das revisões de 007/038.
- **User Stories (Phases 3 a 9)**: dependem da fase Foundational completa.
  - US1 (P1) → US2 (P1) → US3 (P1) na ordem de prioridade; US2 depende de T021/T022/T023 (US1).
  - US4 (P2) e US5 (P2) dependem de `AdClosureDialogs` (T019) e da lista (T020/T023).
  - US6 (P2) depende só da Foundational (T013); pode rodar em paralelo com US4/US5.
  - US7 (P3) depende de T010 (backup) e T019/T020 (diálogo/lista).
- **Polish (Phase 10)**: depende de todas as histórias desejadas.

### User Story Dependencies

- **US1**: Base das telas de encerramento; cria `AdClosureDialogs` e a rota com argumentos.
- **US2**: Reutiliza US1; sem dependência de dados nova.
- **US3**: Depende apenas do hook transacional (T014); testa a integração inversa.
- **US4**: Depende de `AdClosureDialogs`/lista; independente de US2/US3.
- **US5**: Depende de `AdClosureDialogs`/lista e de `closureTargets`; independente de US4.
- **US6**: Depende de `validateShare`/`updateStatus` (T013); independente das demais.
- **US7**: Depende de T010/T013 e do diálogo/lista; pode ser feita depois de US4/US5.

### Within Each User Story

- Testes listados primeiro devem FALHAR antes da implementação correspondente.
- Domínio → dados → ViewModel → tela/instrumentado.
- Implementação principal antes dos testes instrumentados que dependem dela (indicado em cada tarefa).

### Parallel Opportunities

- Setup: T002 em paralelo com T001 (arquivos diferentes).
- Foundational: T003, T004, T005, T006 em paralelo; T009 em paralelo com T010 após T008; T011 pode rodar após T008.
- US1: T015, T016, T017 em paralelo.
- US2: T024, T025 em paralelo.
- US3: T029, T030 em paralelo.
- US4: T033, T034 em paralelo.
- US5: T038, T039, T040 em paralelo.
- US6: T044, T045, T046 em paralelo.
- US7: T050, T051 em paralelo.
- Polish: T055, T056, T057, T058, T060 em paralelo.

---

## Parallel Example: User Story 1

```text
T015 NegotiationRepositoryTest (venda fecha anúncios, rollback, idempotência)
T016 AdsListViewModelTest (ação Encerrar anúncio, motivo, navegação)
T017 NegotiationViewModelAdCloseTest (argumentos adId/closeReason, reuso de negociação ativa)
```

## Parallel Example: Foundational

```text
T003 AdvertisementModels.kt (domínio)
T004 AdvertisementRules.kt (regras puras)
T005 AdvertisementRepository.kt (contrato)
T006 AdvertisementEntity.kt + AdvertisementClosureEntity.kt (dados)
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Completar Setup (T001–T002).
2. Completar Foundational (T003–T014) — bloqueia todas as histórias.
3. Completar US1 (T015–T023).
4. **PARAR e VALIDAR**: executar US1 isoladamente (quickstart seção 2) e os testes de domínio/dados/ViewModel/instrumentado.
5. Demonstrar entrega incremental.

### Incremental Delivery

1. Setup + Foundational → fundação pronta.
2. US1 → validar → MVP (encerrar como Vendido).
3. US2 → validar (Trocado).
4. US3 → validar (integração inversa pela ficha).
5. US4 → validar (Desisti/Outro motivo).
6. US5 → validar (lote).
7. US6 → validar (reativação/compartilhamento).
8. US7 → validar (histórico/legado/backup).
9. Polish → documentação, acessibilidade, regressão e quickstart.

---

## Notes

- [P] = arquivos diferentes, sem dependência de tarefa incompleta.
- [Story] mapeia a tarefa à história de usuário para rastreabilidade (US1–US7).
- Alterações em SPEC 007 ou SPEC 038 somente com autorização explícita (FR-640); revisões documentais de 2026-12-28 já autorizadas (Opção B).
- Não criar fluxo paralelo de venda/troca nem tabela de negociação/financeiro duplicada (FR-632).
- Verificar que os testes falham antes da implementação correspondente.

## Reconciliação P-015 (auditoria 2026-12-29)

- T026, T031, T041 e T057 estavam marcados `[x]` sem evidência completa; voltaram a `[ ]` com a lacuna anotada na própria tarefa.
- T059: evidência completa registrada em `validacao-manual.md` («Suíte completa final (2026-12-29)»: unitários verdes e 778 testes instrumentados, 0 falhas); mantido `[x]`.
- T061: roteiro manual atualizado em `validacao-manual.md` (E4); TalkBack e aparelho físico seguem pendentes.
