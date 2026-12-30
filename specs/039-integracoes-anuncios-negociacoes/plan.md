# Implementation Plan: Integração de anúncios com negociações

**Branch**: `039-integracoes-anuncios-negociacoes` (em `main`) | **Date**: 2026-12-28 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/039-integracoes-anuncios-negociacoes/spec.md` (aprovada em 2026-12-28, G1)

## Summary

Integrar o encerramento de anúncios da SPEC 038 ao fluxo de negociação da SPEC 007 sem criar um segundo fluxo. O encerramento por motivo usa `closeSale`/`closeTrade` existentes para **Vendido** e **Trocado**; **Desisti de vender** e **Outro motivo** alteram só o anúncio. A conclusão de venda/troca (por qualquer tela) encerra todos os anúncios ativos do exemplar na mesma transação. Anúncio de lote é encerrado inteiro quando um item é negociado, sem alterar os demais exemplares. Reativação e compartilhamento validam o estado real dos exemplares no domínio/persistência. Persistência: migração aditiva 6 → 7 com motivo (`AdClosureReason`), descrição, data/hora, vínculo com negociação e histórico append-only de encerramentos; legado fica com motivo não informado. As ações antigas **Negociação concluída** e **Retirar** são removidas da interface (Q1/Q2 revisadas na Opção B); a regra fica centralizada no domínio e os registros antigos permanecem como legado.

## Technical Context

**Language/Version**: Kotlin, Jetpack Compose (minSdk 26, targetSdk 36)

**Primary Dependencies**: Compose Material 3 + `material3-adaptive`/`windowsizeclass` (já usados), Hilt, Room, Coroutines/Flow, Navigation Compose, JUnit/Robolectric/Compose UI Test (já usados)

**Storage**: Room (SQLite) v6 → v7; tabelas existentes `advertisement`, `advertisement_item`, `negotiation`, `exemplar`; nova tabela `advertisement_closure`; novas colunas em `advertisement`; backup JSON/CSV via `DatabaseSchema`

**Testing**: JUnit + Robolectric (regras, ViewModels), Room em memória (migração 6→7, repositórios, transação, backup/restauração), Compose UI Test instrumentado (fluxo, acessibilidade, classes de janela, temas)

**Target Platform**: Android (smartphones, tablets e dobráveis, retrato e paisagem)

**Project Type**: mobile-app

**Performance Goals**: listas e validações sem consulta por linha; abertura de listas < 1 s com 10.000 exemplares e 50.000 fotos (R.7); confirmação de encerramento reflete na lista em < 300 ms

**Constraints**: offline-first; transação única para conclusão + encerramento de anúncios; nenhuma dependência nova; migração não destrutiva; nenhum dado inventado para legado; interface pt-BR, tema claro/escuro, fonte 200%, classes compacta/média/expandida; regras de negócio no domínio/repositório (II.2, VII.11)

**Scale/Scope**: exemplares ilimitados; lotes com 2+ itens; 1 enum novo (`AdClosureReason`); 1 tabela nova; 4 colunas novas em `advertisement`; 1 rota existente estendida com argumentos opcionais (`duplicates/{exemplarId}/negotiation`), sem rota nova; telas alteradas: Meus anúncios, editor/pré-visualização, negociação, ajuda/manual

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Art. I (integridade)**: migração 6 → 7 aditiva, não destrutiva, versionada e testada; FKs declaradas (`advertisement_closure.ad_id` CASCADE, `exemplar_id` RESTRICT existente, `negotiation_id` SET NULL); histórico append-only; desconhecidos como `NULL` (motivo/data legado), sem sentinela; conclusão + encerramento na mesma transação; `row_version` preservado. Passa.
- **Art. II (modularidade)**: regras puras em `AdvertisementRules`/novo `AdClosureRules` no `:core:domain`; persistência e transação em `:core:data`; ViewModels em `:app`; sem regra na UI; sem segunda implementação de venda/troca. Passa.
- **Art. III (segurança e privacidade)**: sem rede; sem dados pessoais novos; descrição de motivo é texto do usuário local; logs sem dados sensíveis. Passa.
- **Art. IV (idioma, usabilidade, acessibilidade)**: pt-BR; confirmação de operações que alteram acervo; cancelar antes de gravar; feedback explícito; TalkBack, foco, contraste, alvos ≥ 48 dp, fonte 200%. Passa.
- **Art. V (qualidade e testes)**: testes de domínio, dados com Room real, migração 6→7, backup/restauração, instrumentados, falha/rollback, idempotência e regressão; sem teste afrouxado. Passa.
- **Art. VI (evolução e offline)**: tudo offline; sem dependência externa; backup portátil preserva novos campos; sem quebra de contrato de dados existente. Passa.
- **Art. VII (responsividade)**: diálogos/folhas adaptam-se a compacta, média e expandida; sem corte/sobreposição; insets e dobra respeitados; estado e regras iguais em qualquer tamanho. Passa.
- **R.8/R.12**: Room com transações e migração testada; operações em `Dispatchers.IO`/coroutines, sem bloquear a thread principal. Passa.

Gates: aprovados. Reavaliados após a Phase 1: sem violações.

**R-601**: a implementação depende de autorização registrada para as revisões propostas de FR-002/FR-039/FR-040/FR-041/FR-042/FR-043/FR-045/SC-006 da SPEC 038 e de FR-516/FR-517/FR-518/BR-508 da SPEC 007. Sem autorização, executar apenas Setup e Foundational até o portão.

## Project Structure

### Documentation (this feature)

```text
specs/039-integracoes-anuncios-negociacoes/
├── plan.md              # Este arquivo
├── research.md          # Phase 0 — decisões (R-039-xx)
├── data-model.md        # Phase 1 — DER, dicionário, migração, backup
├── quickstart.md        # Phase 1 — roteiro de verificação manual
├── contracts/
│   ├── ui-contract.md       # fluxo, diálogos, rotas, strings, tags, acessibilidade
│   └── data-contract.md     # repositório/DAOs, transação, backup/restauração
├── spec.md
└── tasks.md             # Phase 2 (não criado por /speckit-plan)
```

### Source Code (repository root)

```text
core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/AdvertisementModels.kt                 # AdClosureReason, AdvertisementClosure, campos de encerramento em Advertisement
├── model/AdClosureValidation.kt                 # (ou em AdvertisementModels) erros/resultado de reativação e compartilhamento
├── repository/AdvertisementRepository.kt        # closeAd (GAVE_UP/OTHER), closuresFor, validateShare, itens com estado
├── repository/NegotiationRepository.kt          # contrato existente preservado (closeSale/closeTrade)
└── usecase/AdvertisementRules.kt                # regras puras de motivo, descrição (200), reativação, compartilhamento, lote

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/AppDatabase.kt                           # VERSION 7, entidade AdvertisementClosureEntity, MIGRATION_6_7
├── db/entity/AdvertisementEntity.kt             # colunas closure_reason, closure_description, closed_at, closed_negotiation_id
├── db/entity/AdvertisementClosureEntity.kt      # nova tabela advertisement_closure
├── db/dao/AdvertisementDao.kt                   # closeAd, historico, ads ativos por exemplar, itens+status, validacoes
├── db/DatabaseSchema.kt                         # advertisement_closure em TABLES/EXPORT_TABLES/MERGE_ORDER
├── db/AppDatabase.kt / schemas/.../7.json       # schema exportado da v7
├── di/DatabaseModule.kt                         # addMigrations(MIGRATION_6_7)
├── repository/AdvertisementRepositoryImpl.kt    # encerramento por motivo, validacao de reativacao/compartilhamento, historico
├── repository/DuplicateRepositories.kt          # hook transacional em closeSale/closeTrade (encerra anuncios ativos)
├── storage/FileBackupService.kt                 # sanitiza vinculo invalido de negociacao com aviso (Q5)
└── domain/backup/BackupService.kt               # ReportEntity.canonical com advertisementClosures (se aplicavel)

app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt                     # RouteArgs de encerramento na rota de negociacao existente (sem rota nova)
├── feature/ads/AdsListViewModel.kt              # Encerrar anuncio (4 motivos), lote, historico, bloqueios, regra centralizada
├── feature/ads/AdsListScreen.kt                 # menu, dialogos de motivo/confirmacao/lote/historico, textos de bloqueio
├── feature/ads/AdClosureDialogs.kt              # componentes compartilhados de motivo/confirmacao/lote/historico
├── feature/ads/AdEditorViewModel.kt             # revalidacao imediata de compartilhamento (usa repositorio)
├── feature/ads/AdEditorScreen.kt                # aviso de bloqueio para CLOSED/WITHDRAWN/fora do acervo
├── feature/duplicates/NegotiationViewModel.kt   # args opcionais de encerramento, retorno a Meus anuncios
├── feature/duplicates/NegotiationScreen.kt      # contexto de encerramento e confirmacao de lote/conclusao
├── feature/catalog/ExemplarDetailScreen.kt      # revisao de textos de bloqueio (se necessario)
└── res/values/strings.xml                       # textos pt-BR novos

core/data/src/test/kotlin/...                     # NegotiationRepositoryTest, AdvertisementRepositoryImplTest, MigrationTest, backup
app/src/test/java/...                             # AdsListViewModelTest, AdEditorViewModelTest, negociacao
app/src/androidTest/java/...                      # novo AdClosureFlowTest + regressões (negociacao, editor, ajuda)
docs/manual/MANUAL_USUARIO_COMPLETO.md            # capítulo 41 e capítulo de negociação
docs/continua.md, docs/encerramento-spec-038.md, README.md, tools/manualgen (se aplicavel), ajuda contextual
```

**Structure Decision**: manter a arquitetura por módulos existente (`:core:domain`, `:core:data`, `:core:ui`, `:app`). Nenhum módulo, biblioteca ou rota nova. O encerramento por motivo vive em `AdvertisementRepository`/`AdClosureDialogs`; a conclusão e o encerramento automático compartilham a transação de `NegotiationRepositoryImpl.closeSale/closeTrade`. A rota de negociação existente recebe argumentos opcionais para o modo «encerrar anúncio».

## Phase 0 — Research (resumo)

Decisões completas em [research.md](./research.md): `AdClosureReason` com quatro valores e legado/não informado como `NULL`; migração 6→7 com `advertisement_closure` append-only; hook transacional único em `closeSale`/`closeTrade`; reutilização da rota/tela de negociação com argumentos opcionais; validações de reativação e compartilhamento no domínio/persistência; tratamento de lote; registros antigos de ações removidas sem dados inventados; centralização da regra no domínio; sanitização de vínculo inválido na restauração com aviso; padrões de acessibilidade/responsividade; documentação.

## Phase 1 — Design & Contracts

Artefatos gerados: [data-model.md](./data-model.md), [contracts/ui-contract.md](./contracts/ui-contract.md), [contracts/data-contract.md](./contracts/data-contract.md), [quickstart.md](./quickstart.md).

### Pontos de integração principais

1. **Encerramento pelo anúncio (Vendido/Trocado)**: `AdsListScreen` → seleção de motivo (e exemplar no lote) → confirmação com consequências → navegação para a negociação existente com `exemplarId` e argumentos `adId`/`closeReason` → `NegotiationViewModel` reaproveita negociação ativa ou abre pelo fluxo existente → `CloseSaleUseCase`/`CloseTradeUseCase` → `NegotiationRepositoryImpl.closeSale/closeTrade` (transação única) → atualiza negociação, evento, exemplar, financeiro existente, encerra todos os anúncios ativos vinculados e grava `advertisement_closure` → retorna a `ads` com mensagem de sucesso.
2. **Encerramento sem negociação (Desisti/Outro)**: `AdsListViewModel` → `AdvertisementRepository.closeAd(...)` (transação única) → `WITHDRAWN` + motivo/data/histórico → sem tocar exemplar, negociação ou financeiro.
3. **Integração inversa**: qualquer conclusão de venda/troca chama o mesmo hook transacional; atende tela do exemplar, Duplicados e anúncio.
4. **Reativação**: `updateStatus` para `AVAILABLE` a partir de `CLOSED`/`WITHDRAWN` valida todos os exemplares (`OWNED` e existentes) antes de atualizar; bloqueia com mensagem.
5. **Compartilhamento**: `validateShare` revalida no domínio/persistência (anúncio ativo + todos os exemplares `OWNED`/existentes); chamado em `AdsListViewModel.onShare` e `AdEditorViewModel.runFinal(share=true)` imediatamente antes de renderizar/compartilhar.
6. **Regra centralizada e ações antigas removidas**: a regra de encerramento fica no domínio e no repositório, não na interface; a tela do anúncio e o fluxo de negociação iniciado pela tela da miniatura usam a mesma regra e o mesmo hook transacional. As ações antigas **Negociação concluída** e **Retirar** são removidas da interface (Q1/Q2 revisadas na Opção B); registros antigos permanecem com campos nulos e exibem «motivo não informado».
7. **Backup/restauração**: novos dados via `DatabaseSchema`; vínculo de negociação inexistente é removido só no próprio vínculo com aviso (Q5); backup antigo restaura como legado.

## Complexity Tracking

Nenhuma violação identificada. Não há nova camada, módulo, biblioteca ou tabela de negócio paralela; a única tabela nova é o histórico de encerramento exigido por FR-626.
