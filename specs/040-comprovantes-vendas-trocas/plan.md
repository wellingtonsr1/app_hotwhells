# Implementation Plan: Emissão Opcional de Comprovantes de Vendas e Trocas

**Branch**: `040-comprovantes-vendas-trocas` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/040-comprovantes-vendas-trocas/spec.md`

**Status**: PLANEJAMENTO TÉCNICO E TAREFAS CONCLUÍDOS — nenhuma implementação, migração, alteração de código, commit ou push foi realizado. A implementação depende de autorização expressa.

## Summary

Adicionar a emissão opcional de **comprovantes particulares de negociação** para vendas e trocas já concluídas. O usuário pode emitir após a conclusão (em qualquer fluxo, inclusive encerramento por anúncio) ou depois pelo histórico da negociação, visualizar a pré-visualização fiel ao arquivo, ajustar opções de privacidade/personalização, salvar em PDF ou PNG, compartilhar pelo seletor do Android, imprimir pelo serviço nativo e reemitir com o mesmo identificador.

A solução é 100% offline e local, sem biblioteca nova, sem conta e sem alterar negociação, acervo, anúncios, financeiro ou relatórios. Para preservar o histórico, a conclusão de novas negociações grava um snapshot imutável dos dados dos exemplares e da foto principal; negociações antigas sem snapshot são congeladas na primeira emissão com aviso de limitação. O banco passa de **v7 para v8** por migração aditiva com quatro tabelas novas; preferências ficam em `app_setting` (`receipts.preferences`). PDF e PNG são regenerados sob demanda a partir do snapshot e das opções da revisão; nenhum documento final é guardado como entidade persistente.

## Technical Context

**Language/Version**: Kotlin 2.x, Jetpack Compose, Android nativo (minSdk 26, targetSdk 36, compileSdk 36)

**Primary Dependencies**: já existentes — Compose Material 3 + `material3-adaptive`/`windowsizeclass`, Hilt, Room, Coroutines/Flow, Navigation Compose, AndroidX Core (`FileProvider`), Android `PdfDocument`, `Bitmap`/`Canvas`/`Paint`, `PrintManager`, SAF (`CreateDocument`), `MediaStore`. **Nenhuma dependência nova.**

**Storage**: Room (SQLite) v7 → v8; tabelas novas `negotiation_snapshot`, `negotiation_snapshot_item`, `negotiation_receipt`, `negotiation_receipt_revision`; preferências e logotipo em `app_setting` (JSON `receipts.preferences`); fotos de snapshot e logotipos congelados em `filesDir/receipts/...`; temporários em `cacheDir/receipts/` (nunca backup).

**Testing**: JUnit/Truth/Coroutines para domínio e dados JVM; Room em memória e `MigrationTestHelper` para schema/migração 7→8; testes JVM do layout puro e ViewModels; testes instrumentados para renderização PDF/PNG, fluxo, acessibilidade, responsividade, backup e regressão; `:app:generateManualHelp`/`verifyManualHelp` para o manual.

**Target Platform**: Android (smartphones, tablets e dobráveis; retrato e paisagem; tema claro e escuro; fonte até 200%)

**Project Type**: mobile-app (multi-módulo: `:core:domain`, `:core:data`, `:core:ui`, `:app`, `:tools:manualgen`)

**Performance Goals**: pré-visualização típica (até 10 itens) ≤ 1 s; PDF/PNG típicos ≤ 2 s; até 100 itens ≤ 5 s em aparelho de referência; interface não bloqueada; sem OOM; PNG ≤ 4000 px de altura por parte; geração e renderização em `Dispatchers.IO`.

**Constraints**: offline-first; grátis de rede/conta/serviço externo; sem migração destrutiva; sem alterar tabelas existentes; nenhuma escrita em negociação, acervo, ofertas, anúncios, financeiro, relatórios ou fotos (`photo`) na emissão — exceto o snapshot novo gravado na conclusão; PDF/PNG não persistentes; pt-BR; acessibilidade; classes de janela compacta/média/expandida; privacidade por padrão (participantes desligados); documento sempre claro, independente do tema do app.

**Scale/Scope**: exemplares ilimitados; fluxo atual gera 1 item entregue e 0–1 recebido; modelo de comprovante suporta N itens por lado para extensão futura; migração 7→8; 4 tabelas; 2 rotas novas (`receipts/{negotiationId}`, `settings/receipts`); 1 tela de pré-visualização/emissão + 1 tela de preferências + diálogo de oferta + ação no histórico.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Art. I (integridade)**: snapshot e revisões imutáveis; FK `RESTRICT`; unicidade de comprovante por negociação, código e número de revisão; `request_id` idempotente; `row_version` no comprovante; migração 7→8 aditiva e testada; nenhum dado existente reescrito; nenhuma escrita no acervo/financeiro pela emissão. **Passa.**
- **Art. II (modularidade)**: regras de elegibilidade, snapshot, conteúdo, identidade, opções e estados no domínio; persistência/renderização em `:core:data`; UI/ViewModel em `:app`; componentes de anúncio e comprovante separados, sem dependência circular; nenhuma regra de negócio na interface. **Passa.**
- **Art. III (segurança e privacidade)**: sem rede; preferências locais; arquivos em diretório privado; compartilhamento por URI temporária de leitura; sem logs de dados pessoais/financeiros; participantes desligados por padrão; ocultação de valores/nomes antes de compartilhar; logotipo validado e limitado. **Passa.**
- **Art. IV (idioma, usabilidade, acessibilidade)**: pt-BR; oferta opcional e não bloqueante; pré-visualização com resumo acessível; TalkBack/foco/contraste ≥ 4.5:1/alvos ≥ 48 dp; fonte 200%; manual e ajuda contextual atualizados; documento com ressalva de documento particular. **Passa.**
- **Art. V (qualidade, testes e verificabilidade)**: matriz FR/CA/CT coberta; testes unitários, dados/migração, renderização, ViewModel, instrumentados e regressão; falhas não afetam negociação concluída; G6 exige evidência por cenário. **Passa.**
- **Art. VI (evolução, offline, independência)**: reaproveita `FileProvider`, SAF, `MediaStore`, `PrintManager`, `PdfDocument`/Canvas, `app_setting`, `SettingsScreen`, `Help*`; nenhuma biblioteca nova; nenhuma mudança na Constituição. **Passa.**
- **Art. VII (responsividade)**: compacta/média/expandida; pré-visualização em dois painéis na expandida; retrato/paisagem; insets/dobra; sem corte/sobreposição; documento com layout próprio claro/legível. **Passa.**
- **R.1/R.8 (normalização/migração)**: snapshot normalizado em cabeçalho + itens; comprovante e revisões em tabelas próprias; migração aditiva com schema `8.json` e testes de migração. **Passa.**
- **R.5/R.13 (dependências)**: nenhuma dependência nova; nenhum build alterado nesta etapa. **Passa.**
- **R.9 (permissões)**: sem permissão nova; PNG em Android 8–9 reutiliza o tratamento existente de armazenamento dos anúncios; PDF via SAF. **Passa.**
- **R.12 (ciclo de vida)**: geração/renderização em IO; estado da pré-visualização/opções em `SavedStateHandle`; operação longa com progresso e cancelamento seguro. **Passa.**

**Gates: aprovados na Phase 0.** Reavaliados após a Phase 1 (ver seção Reavaliação): sem violações.

## Project Structure

### Documentation (this feature)

```text
specs/040-comprovantes-vendas-trocas/
├── plan.md              # Este arquivo
├── research.md          # Phase 0 — decisões D-040 e pesquisa técnica R-040
├── data-model.md        # Phase 1 — DER, dicionário, migração, backup
├── quickstart.md        # Phase 1 — roteiro de verificação manual
├── contracts/
│   ├── ui-contract.md       # rotas, oferta, histórico, pré-visualização, ajustes, acessibilidade
│   └── receipt-format.md    # conteúdo, layout, PDF/PNG, nomes, impressão/compartilhamento
├── checklists/
│   └── requirements.md
├── PROGRESSO.md
├── spec.md
└── tasks.md             # Phase 2 — 96 tarefas geradas em 2026-12-30
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/
│   └── ReceiptModels.kt              # Receipt, ReceiptRevision, ReceiptOptions, ReceiptPreferences,
│                                     # NegotiationSnapshot/Item, ReceiptDocument, enums, erros de estado
├── model/ReceiptRules.kt             # (ou em usecase) elegibilidade, código CP-<12hex>, defaults, bloqueios
├── repository/ReceiptRepository.kt   # observeReceiptsForExemplar, preparePreview, emit, preferences
└── usecase/
    └── ReceiptUseCases.kt            # PrepareReceiptPreview, EmitReceipt, Observe/SaveReceiptPreferences

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/
│   ├── AppDatabase.kt                # VERSION 8, entities, receiptDao(), MIGRATION_7_8
│   ├── DatabaseSchema.kt             # TABLES/MERGE_ORDER/PRIMARY_KEYS das 4 tabelas
│   ├── dao/ReceiptDao.kt             # snapshot/itens/comprovante/revisão + leitura de exemplar/avaliação
│   └── entity/
│       ├── NegotiationSnapshotEntity.kt
│       ├── NegotiationSnapshotItemEntity.kt
│       ├── NegotiationReceiptEntity.kt
│       └── NegotiationReceiptRevisionEntity.kt
├── receipt/
│   ├── NegotiationSnapshotRecorder.kt  # captura na conclusão (closeSale/closeTrade), foto, avaliação
│   ├── ReceiptRepositoryImpl.kt        # elegibilidade, legado, emissão atômica/idempotente, preferências
│   ├── ReceiptContentBuilder.kt        # snapshot -> ReceiptDocument (venda/troca, totais, privacidade)
│   ├── ReceiptLayoutEngine.kt          # layout puro: páginas/partes, operações de desenho, paginação
│   └── ReceiptPdfPngRenderer.kt        # PdfDocument/Canvas (A4) e Bitmap/Canvas (PNG 1080 px)
├── storage/
│   ├── ReceiptFileStore.kt             # cópia congelada de foto/logotipo, temporários, limpeza, hashes
│   └── ReceiptTempCleaner.kt           # limpeza de cacheDir/receipts na abertura/falha
├── repository/
│   └── DuplicateRepositories.kt        # closeSale/closeTrade chamam NegotiationSnapshotRecorder
├── db/ReferencedImagePaths.kt          # fotos de snapshot + logotipos, condicionado às tabelas existentes
├── storage/FileBackupService.kt        # backup/restauração dos dados novos e vínculos inválidos
├── storage/DatabaseIntegrityRepositoryImpl.kt  # usa DatabaseSchema; novas tabelas incluídas
├── repository/DataControlRepositoryImpl.kt     # limpeza de receipts/ no deleteAll
└── di/DatabaseModule.kt                # DAO, migration, binds do repositório/renderer

app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt           # rotas receipts/{negotiationId}, settings/receipts; integração da oferta
├── feature/receipts/
│   ├── ReceiptOfferDialog.kt          # «Negociação concluída» / «Deseja emitir um comprovante?»
│   ├── ReceiptPreviewScreen.kt        # pré-visualização, opções, personalização, salvar/compartilhar/imprimir
│   ├── ReceiptPreviewViewModel.kt     # estado SavedStateHandle, geração IA/IO, confirmação, erros
│   ├── ReceiptPreferencesScreen.kt    # Ajustes → Comprovantes
│   ├── ReceiptPreferencesViewModel.kt
│   ├── ReceiptShareLauncher.kt        # ACTION_SEND/ACTION_SEND_MULTIPLE via FileProvider
│   ├── ReceiptImageSaver.kt           # PNG via MediaStore (Pictures/DiecastCollector)
│   ├── ReceiptPrint.kt                # PrintManager com PDF gerado
│   └── ReceiptTags.kt                 # test tags / acessibilidade
├── feature/duplicates/
│   ├── NegotiationViewModel.kt        # oferta pendente, histórico de comprovantes, finalização
│   ├── NegotiationScreen.kt           # diálogo de oferta; callback de abertura do comprovante
│   └── NegotiationHistoryScreen.kt    # ação «Emitir comprovante»/«Ver comprovante»
├── feature/settings/SettingsScreen.kt # linha «Comprovantes» na seção Dados e backup
└── res/values/strings.xml             # strings receipt_* (pt-BR)

docs/manual/
├── MANUAL_USUARIO_COMPLETO.md         # capítulo de comprovantes + atualização de Negociação/Ajustes
├── INDICE_FUNCIONALIDADES.md          # rotas novas
└── MATRIZ_COBERTURA.md                # cobertura do manual/ajuda (se aplicável)

core/domain/src/test/...                # regras, conteúdo, identidade, opções, legado
core/data/src/test/...                  # DAO, migração 7→8, snapshot, idempotência, backup, layout JVM, preferências
core/data/src/androidTest/...           # renderização PDF/PNG? (ou em app/src/androidTest)
app/src/test/...                        # ViewModels, utilidades, ajuda/manual
app/src/androidTest/...                 # fluxos, acessibilidade, responsividade, temas, salvar/compartilhar/imprimir
```

**Structure Decision**: manter a arquitetura modular existente. Regra de negócio e modelos em `:core:domain`; Room, snapshot, arquivos privados, backup e renderização em `:core:data`; telas/ViewModels, navegação, SAF/MediaStore/FileProvider/PrintManager e strings em `:app`; manual em `docs/manual/` com geração pelo `manualgen`. Não criar módulo novo.

## Fase 0 — Pesquisa e decisões consolidadas

As decisões de negócio **D-040-01…D-040-16** foram aprovadas em 2026-12-30 (`research.md`). A pesquisa técnica de planejamento **R-040-01…R-040-10** (também em `research.md`) resolve os detalhes restantes:

- **Layout/renderização (R-040-01/R-040-09)**: `ReceiptLayoutEngine` puro emite páginas com operações de desenho; PDF nativo `PdfDocument` A4 595 × 842 pt (margem 36 pt); PNG nativo `Bitmap`/Canvas 1080 px de largura, até 4000 px de altura por parte, múltiplas partes numeradas; medidor de texto abstrato para testes JVM; fotos com downscale até 1600 px no maior lado; sem dependência nova.
- **Rotas e telas (R-040-02)**: `receipts/{negotiationId}` (pré-visualização/emissão) e `settings/receipts` (Ajustes → Comprovantes, linha na seção Dados e backup); oferta em `NegotiationScreen`; ação no histórico; retorno e mensagens existentes de anúncio preservados.
- **Persistência/idempotência (R-040-03/R-040-06)**: `request_id` único na revisão; renderizar antes de persistir; transação única para snapshot legado + comprovante + revisão; `row_version` com retry; PDF/PNG temporários limpos.
- **Foto (R-040-04)**: cópia imutável com checksum; falha de cópia não desfaz a negociação (marca `photo_unavailable = 1`); arquivo promovido removido se o banco falhar.
- **Backup/integridade (R-040-05)**: `ReferencedImagePaths` ciente das tabelas novas; `DatabaseSchema` atualizado; restauração de backup antigo schema 7 válida; vínculo inválido de comprovante não reemitido; `deleteAll` remove `filesDir/receipts/` e cache.
- **Preferências/logotipo (R-040-07)**: `receipts.preferences` em `app_setting`; logotipo validado/limitado e congelado por revisão; ajustes individuais na pré-visualização valem só para a revisão.
- **Manual/testes (R-040-08)**: atualizar manual/índice/cobertura e executar `:app:generateManualHelp`; testes JVM + instrumentados + regressão.

Nenhum `NEEDS CLARIFICATION` permanece no Technical Context.

## Fase 1 — Design e contratos

- **Modelo de dados** ([data-model.md](./data-model.md)): 4 tabelas novas (snapshot, itens, comprovante, revisões com `request_id`), preferências em `app_setting`, migração aditiva 7→8, regras de imutabilidade, backup/restauração e operações transacionais.
- **Contrato de interface** ([contracts/ui-contract.md](./contracts/ui-contract.md)): pontos de entrada, rotas, diálogo de oferta, ação no histórico, pré-visualização, Ajustes → Comprovantes, estados/erros, acessibilidade, classes de janela, strings/tags e manual.
- **Contrato do documento** ([contracts/receipt-format.md](./contracts/receipt-format.md)): conteúdo de venda/troca, campos opcionais e regras de omissão, ressalva, identidade, PDF/PNG, nomes de arquivo, impressão e compartilhamento.
- **Quickstart** ([quickstart.md](./quickstart.md)): roteiro de verificação manual e comandos de teste, sem código de implementação.

## Detalhamento de integração

### 1. Domínio (`:core:domain`)

- Modelos puros para comprovante, revisão, snapshot, itens, opções, preferências e documento renderizável; enums `ReceiptFormat`, `ReceiptItemRole`, `ReceiptSnapshotSource`.
- Regras puras: elegibilidade (`CLOSED` + `SALE`/`TRADE`), dados mínimos, código de exibição (`CP-` + 12 hex maiúsculos do UUID), defaults (participantes desligados; demais ligados), validação de opções/logotipo, cálculo de totais/diferença quando os dois lados têm valor estimado, mapeamento de participantes (colecionador + contraparte), montagem de `ReceiptDocument` com omissão de campos ausentes e ressalva.
- Interface `ReceiptRepository` e casos de uso; erros via `DomainError`/`DomainResult` com mensagens pt-BR mapeadas na UI.

### 2. Dados e snapshot (`:core:data`)

- `NegotiationSnapshotRecorder` chamado dentro da transação de `closeSale`/`closeTrade`, depois das atualizações existentes: lê negociação, exemplar negociado e recebido (se houver), variante/modelo/fabricante/série/cor/condição/notas/código, última avaliação com data até a data de fechamento, foto principal (ou primeira disponível); grava snapshot + itens e copia a foto para `filesDir/receipts/photos/<negotiationId>/...` com SHA-256. Falha de cópia marca `photo_unavailable = 1` sem falhar a conclusão; falha de banco remove arquivo promovido.
- Para legado sem snapshot, a primeira emissão confirmada cria snapshot `LEGACY_AT_EMISSION` com os dados atuais e aviso; reemissões usam o snapshot congelado.
- `ReceiptRepositoryImpl`: `preparePreview` é somente leitura (não cria snapshot/comprovante); `emit` valida elegibilidade, monta conteúdo, renderiza em `Dispatchers.IO` com renderer injetado e persiste em transação única; `request_id` evita revisão duplicada; `row_version`/unicidade tratam concorrência; atualiza `current_revision`.
- Renderer: `ReceiptLayoutEngine` puro + `ReceiptPdfPngRenderer` nativo. PDF e PNG usam o mesmo `ReceiptDocument`; layout do PDF A4 e do PNG 1080 px são determinísticos. Pré-visualização usa o mesmo layout/documento no formato escolhido.

### 3. Interface e integração (`:app`)

- **Após conclusão**: `NegotiationViewModel` passa a guardar a negociação concluída pendente de oferta; `NegotiationScreen` exibe `ReceiptOfferDialog` com **Emitir comprovante** e **Concluir sem comprovante**. **Concluir sem** segue exatamente o caminho atual (mensagem ou `finished` para anúncio). **Emitir** abre `receipts/{negotiationId}`; no fluxo de anúncio, o retorno para Meus anúncios e a mensagem existente são preservados após fechar a emissão.
- **Histórico**: `NegotiationViewModel` observa resumos de comprovante por exemplar; `NegotiationHistoryScreen` mostra **Emitir comprovante** ou **Ver comprovante** somente para negociação `CLOSED` de venda/troca; demais estados não mostram ação.
- **Pré-visualização**: tela adaptativa; em compacta, coluna com prévia e controles; em expandida, dois painéis (controles + prévia). Ações: **Voltar**, **Salvar**, **Compartilhar**, **Imprimir** (se houver serviço). Opções: formato, exibição (fotos/valores/participantes/observações/detalhes do exemplar/identificação do app) e personalização opcional da identidade/logotipo; resumo textual acessível do documento; indicador de progresso e cancelamento.
- **Ajustes → Comprovantes**: rota `settings/receipts` aberta por linha própria no grupo Dados e backup; formato preferido, identidade opcional, logotipo (validação/remoção) e padrões de exibição; salvar/cancelar com feedback.
- **Salvar/compartilhar/imprimir**: PDF via `ActivityResultContracts.CreateDocument("application/pdf")`; PNG via `MediaStore` (`Pictures/DiecastCollector`), com tratamento existente de permissão em Android 8–9; compartilhamento `ACTION_SEND`/`ACTION_SEND_MULTIPLE` por `FileProvider`; impressão `PrintManager` + `PrintDocumentAdapter` com PDF. A entrega ocorre depois da emissão persistida; cancelar o destino não desfaz a negociação nem o comprovante.
- **Erros**: mensagens pt-BR específicas para geração, foto, espaço, salvamento, compartilhamento, permissão, dados incompletos, negociação inválida, morte do app e concorrência; nova tentativa segura; temporários limpos.

### 4. Backup, integridade e privacidade

- `DatabaseSchema` e `ReferencedImagePaths` atualizados de forma compatível com banco schema 7 restaurado; `FileBackupService` inclui fotos de snapshot e logotipos; exportados/cache continuam fora.
- Restauração valida vínculos; comprovante órfão não é reemitido e gera aviso; dados válidos preservados.
- `DataControlRepositoryImpl.deleteAll` remove `filesDir/receipts/` e cache; `DatabaseIntegrityRepositoryImpl` passa a exigir as tabelas novas no schema 8.
- Privacidade: nenhum nome/valor/observação em logs; compartilhamento só por URI temporária; opções aplicadas apenas ao documento/revisão; dados originais intactos.

### 5. Manual e ajuda

- Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` (capítulo de Negociação/Ajustes e novo capítulo de Comprovantes com emissão, emissão posterior, personalização, ocultar valores/dados, salvar, compartilhar, reimprimir/reemitir, limitações e diferença para documento fiscal), `INDICE_FUNCIONALIDADES.md` e cobertura; adicionar ajuda contextual nas telas novas; executar `:app:generateManualHelp` e manter `verifyManualHelp` verde.

## Fase 2 — Estratégia de testes (para `tasks.md`)

- **Unitários/JVM**: regras de elegibilidade, dados mínimos, código de exibição, defaults, validação de opções, montagem de conteúdo venda/troca, omissão de campos, participantes, diferença/complemento, snapshot/legado, layout puro (paginação, quebra, alturas, PNG partes), nomes de arquivo, limpeza e mensagens.
- **Dados/migração/backup**: DAOs e transações; snapshot na conclusão e rollback; primeira emissão idempotente/concorrente (`request_id`, unicidade, `row_version`); revisões imutáveis; migração 7→8 com `MigrationTestHelper` (schema `8.json`, preservação de dados, ida/volta por backup); backup/restauração novo e antigo; vínculo inválido; `ReferencedImagePaths`; `deleteAll`.
- **Renderização**: JVM do layout + instrumentados para PDF (abre, multipágina, acentos, imagens, proporção, ressalva) e PNG (1080 px, partes numeradas, sem cortes, 100 itens); foto ausente/corrompida/cópia indisponível; logotipo inválido.
- **ViewModels/UI**: oferta após venda/troca (inclusive encerramento por anúncio), concluir sem, abrir prévia, voltar, opções, salvar/compartilhar/imprimir com fakes, erros, cancelamentos, duplo toque, rotação/`SavedStateHandle`; histórico; Ajustes → Comprovantes.
- **Instrumentados**: fluxos completos, classes de janela, paisagem/retrato, tema claro/escuro, fonte 200%, TalkBack/foco/contraste/alvos, offline, intents de compartilhamento/impressão/SAF/MediaStore, restauração; regressão de negociação, anúncios, backup, ajuda e manual.
- **Evidência (G6)**: cada CT-701…CT-732 deve ter teste automatizado ou evidência registrada; nenhuma falha ignorada ou assert enfraquecido; a futura AFTC usa os IDs da SPEC sem resultados fictícios.

## Reavaliação pós-Phase 1

- **Art. I**: modelo com FKs `RESTRICT`, unicidades e migração aditiva; nenhuma coluna existente alterada. Passa.
- **Art. II**: fronteiras domínio/dados/app mantidas; sem regra na UI; anúncios e comprovantes separados. Passa.
- **Art. III**: privacidade por padrão, cache privado, URI temporária, sem logs sensíveis. Passa.
- **Art. IV**: pt-BR, acessibilidade, ajuda contextual e manual previstos. Passa.
- **Art. V**: estratégia cobre unitários, integração, render, UI, integridade e regressão. Passa.
- **Art. VI**: nenhuma dependência nova; offline; APIs nativas e padrões existentes. Passa.
- **Art. VII**: layouts adaptativos e documento claro/contraste; sem corte. Passa.
- **R.1/R.8/R.9/R.12**: normalização, migração aditiva testada, permissões existentes, geração em IO e estado salvo. Passa.

Nenhuma violação exige justificativa; `Complexity Tracking` permanece vazio.

## Riscos e mitigação no plano

- **R-701 efeitos colaterais**: snapshot só na conclusão (aprovado) e leitura na emissão; testes de contagem/estado antes/depois.
- **R-702 histórico mutável**: snapshot imutável + cópia de foto com checksum; falha de foto não derruba a negociação.
- **R-703 duplicidade/concorrência**: `request_id`, unicidade de negociação/código/revisão, `row_version`, retry seguro.
- **R-704 invenção de dados**: conteúdo montado apenas de campos existentes; legado com aviso e bloqueio sem dados mínimos.
- **R-705 documento enganoso**: título/ressalva fixos no contrato de formato; testes de texto.
- **R-706 privacidade**: participantes desligados, sem logs, cache privado, limpeza; resumo antes de compartilhar.
- **R-707 regressão**: oferta só após persistência; **Concluir sem** mantém caminho atual; regressão de negociação/anúncios/backup/ajuda.
- **R-708 renderização**: layout paginado + teste 100 itens + downscale de fotos + PNG 4000 px/parte.
- **R-709 backup**: schema/ReferencedImagePaths compatíveis; testes com backup antigo/novo e vínculo inválido.
- **R-710 acessibilidade/manual**: contrato de UI + testes instrumentados + `generateManualHelp`/cobertura.

## Extensão 040-A — acesso pelo histórico de encerramento (implementada em 2026-12-30)

**Motivação**: venda/troca concluída arquiva o exemplar; sem duplicado, o exemplar sai do
acervo ativo e o histórico por exemplar fica inacessível. O comprovante não emitido ou já
emitido precisa continuar acessível sem reabrir o acervo. Requisito: FR-746a e cenários
5–6 da User Story 3.

**Desenho**
- **Dados**: reutilizar `AdvertisementClosure.negotiationId` / `advertisement_closure.negotiation_id`
  já existente (FK opcional, `SET_NULL`). Sem migração, sem coluna nova, schema permanece 8.
- **Domínio**: nenhuma regra nova de negócio; estender apenas a projeção já usada pelo
  histórico de encerramento com o `negotiationId` e a existência/disponibilidade do
  comprovante, ou derivar isso do estado já observado na lista de anúncios. Elegibilidade
  continua sendo decidida por `ReceiptRepository`/domínio de comprovante ao abrir a rota.
- **Interface**: `HistoryDialog`/lista de encerramentos recebe `onOpenReceipt: (negotiationId) -> Unit`
  e, por item, exibe **Emitir comprovante** ou **Ver comprovante** apenas quando houver
  negociação `CLOSED` de `SALE`/`TRADE` vinculada. A navegação usa a rota existente
  `receipts/{negotiationId}` (`Destination.Receipts.routeFor`). O retorno deve cair no
  mesmo ponto do diálogo/lista sem mudar mensagem, filtro ou estado de anúncio.
- **Separação (FR-756)**: anúncios não chamam repositório de comprovante nem montam
  documento; só expõem o vínculo e navegam. Nenhuma escrita em anúncio, encerramento,
  exemplar, acervo ou financeiro.
- **Exclusão/arquivamento**: o exemplar continua fora do acervo ativo; a consulta do
  comprovante usa a negociação e o snapshot já preservados. Vínculo inválido ou negociação
  inexistente oculta a ação; falha ao abrir mostra o erro em pt-BR da própria rota de
  comprovante.

**Fora de escopo**: reativar exemplar, reabrir anúncio, histórico global de negociações,
mudar schema/backup, alterar o fluxo de oferta pós-conclusão (FR-745) ou o histórico por
exemplar (FR-746).

**Testes previstos**
- JVM: projeção do encerramento com/sem `negotiationId`; elegibilidade; encerramento com
  vínculo nulo/negociação ausente; garantia de que o resumo não altera anúncio/exemplar.
- Instrumentado: venda por anúncio com exemplar arquivado → **Meus anúncios → Ver histórico
  de encerramentos** → **Emitir comprovante** → salvar/reemitir; conferir exemplar ainda
  inativo, anúncio e financeiro inalterados; voltar e ver mensagem/filtro preservados.
- Regressão: histórico por exemplar, oferta pós-conclusão, backup/integridade e manual.

**Tarefas implementadas (T097–T103 em `tasks.md`)**
- T097 [US3] Atualizar projeção/modelo de encerramento com `negotiationId` e resumo de
  comprovante, sem migração (somente leitura).
- T098 [US3] Adicionar ação contextual **Emitir/Ver comprovante** nos itens do **Histórico de
  encerramentos**, com callback de navegação para `receipts/{negotiationId}`.
- T099 [US3] Ocultar a ação em encerramentos sem vínculo/elegibilidade e preservar retorno,
  filtro e mensagem do fluxo de anúncios.
- T100 [US3] Testes JVM de projeção, vínculo nulo/inexistente e não alteração de anúncio/exemplar.
- T101 [US3] Teste instrumentado do fluxo completo com exemplar fora do acervo ativo.
- T102 [US3] Testes de regressão de anúncios, histórico por exemplar, backup e ajuda.
- T103 [US3] Atualizar manual (cap. 42), matriz de testes, `PROGRESSO.md` e evidências.

**Riscos**: duplicar ações/fluxos (mitigado por reutilizar rota e domínio existentes);
acoplar anúncios a comprovantes (mitigado por callback e projeção somente leitura);
alterar estado do anúncio ao voltar (mitigado por manter diálogo/lista e testar retorno).

## Entregáveis desta fase

- `plan.md` (este arquivo)
- `research.md` atualizado com decisões de planejamento
- `data-model.md` consolidado com `request_id` e notas de schema/backup/exclusão
- `contracts/ui-contract.md` e `contracts/receipt-format.md`
- `quickstart.md`

**Fase seguinte**: `tasks.md` gerado em 2026-12-30 (96 tarefas; ver `tasks.md`). Nenhum código de implementação, migração, teste, build, commit, push ou AFTC foi executado.
