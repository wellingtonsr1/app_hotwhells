# Tasks: Identificação e classificação de raridades

**Input**: Design documents from `/specs/021-classificacao-raridades/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Tests**: incluídos por exigência da spec (seção 10, T01–T24).

**Organization**: tarefas agrupadas por história de usuário, na ordem de prioridade, com dependências explícitas.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US5, conforme a spec
- Caminhos exatos no repositório

## Path Conventions

Aplicativo Android multi-módulo: `app/src/main/java/br/com/diecastcollector/`, `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`, `core/data/src/main/kotlin/br/com/diecastcollector/data/`, testes em `src/test` e `src/androidTest`.

---

## Phase 1: Setup

**Purpose**: preparar strings, baseline e registrar o estado de partida.

- [x] T001 Registrar baseline em `docs/validacao.md`: schema v4, contagem atual de testes de `:core:domain`, `:core:data`, `:app` e comando usado (sem alterar resultados existentes)
- [x] T002 Adicionar em `app/src/main/res/values/strings.xml` os nomes pt-BR das famílias (Busca de tesouro, Chase e especiais, Variantes, Outras), situações (Confirmada, Informada pelo colecionador, Pendente de confirmação, Contestada) e categorias de fonte
- [x] T003 Adicionar em `app/src/main/res/values/strings.xml` as mensagens `RARITY_*` do contrato (`contracts/rarity-classification.md`, seção 2) e os rótulos de acessibilidade de selo, filtro e limpeza, seguindo a terminologia do contrato §7 (sem "rara" isolado)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: domínio, schema v5, seed, repositório e migração. Nenhuma história começa antes desta fase.

**⚠️ CRITICAL**: não iniciar US1–US5 antes de T020.

- [x] T004 [P] Criar enums e modelos em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/RarityModels.kt`: `RarityFamily`, `RarityTargetScope`, `RarityStatus` (ordem CONFIRMED > DISPUTED > REPORTED > PENDING), `RaritySourceCategory`, `RarityType`, `RaritySource`, `RarityClassification`, `RaritySummary`, `RarityFilter`
- [x] T005 [P] Implementar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/RarityRules.kt`: categorias elegíveis (`MANUFACTURER_OFFICIAL`, `DISTRIBUTOR`, `SPECIALIST_PUBLICATION`), situação mais forte, validação de tiragem (> 0), ano (1900–2100), nome de tipo (1–80, único sem caixa/acento) e chave lógica `(tipo, alvo)`
- [x] T006 Criar a interface `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/RarityRepository.kt` com observação de tipos/classificações/selos, contagens de relatório, salvar e remover (depende de T004)
- [x] T007 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/RarityTypeEntity.kt` (`code` único, `name` 1–80, `family`, `target_scope`, `is_system`, `is_active`, `sort_order`, `archived_at`, timestamps)
- [x] T008 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/RarityTypeManufacturerEntity.kt` (PK composta `rarity_type_id` + `manufacturer_id`, FKs `RESTRICT`)
- [x] T009 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/RarityClassificationEntity.kt` com os campos e FKs do `data-model.md` §3.3, inclusive `exemplar_id` anulável, `status`, `production_quantity` (> 0), `edition_code` ≤ 60 e `notes`
- [x] T010 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/RaritySourceEntity.kt` (`classification_id` FK CASCADE, `category`, `title` 1–160, `reference`, `consulted_at`)
- [x] T011 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/RarityClassificationPhotoEntity.kt` (PK composta `classification_id` + `photo_id`, FKs CASCADE, `caption`, `sort_order`)
- [x] T012 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/RarityDao.kt`: observação de tipos ativos, observação de classificações por variante/exemplar, observação de selos, consultas de relatório e operações de escrita (depende de T007–T011)
- [x] T013 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt`: versão 5, registrar as 5 entidades/DAOs, `MIGRATION_4_5` aditiva e criação dos índices únicos parciais `index_rarity_variant_type` e `index_rarity_exemplar_type` no `CALLBACK` (depende de T007–T012)
- [x] T014 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/RaritySeed.kt` com os 17 tipos, IDs estáveis e os textos de `description`/`identifying_features` do `data-model.md` §4 e §4.1, usando `INSERT OR IGNORE`; chamar `install(db)` no `CALLBACK.onOpen` após o índice parcial
- [x] T015 Exportar `core/data/schemas/.../5.json` e conferir que nenhuma tabela existente mudou (depende de T013)
- [x] T016 Implementar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/RarityRepositoryImpl.kt` com mapeamento entidade↔domínio, agregação de `RaritySummary` e transações de gravação (depende de T006, T012)
- [x] T017 Registrar o binding de `RarityRepository` em `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt` (depende de T016)
- [x] T018 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/db/RarityMigrationTest.kt`: v4→v5 preserva modelo/variante/exemplar/foto/valor/histórico, cria as 5 tabelas, instala 17 tipos e não inventa classificações
- [x] T019 [P] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/RarityRulesTest.kt` cobrindo fonte elegível, situação mais forte, dedupe e validações de nome/tiragem/ano
- [x] T020 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityRepositoryTest.kt` cobrindo seed, CRUD básico, unicidade por alvo e leitura de selos

**Checkpoint**: Schema v5, seed, repositório e testes de base prontos.

---

## Phase 3: User Story 1 - Registrar classificação com situação e fonte (Priority: P1) 🎯 MVP

**Goal**: classificar variantes (e Error Car no exemplar), editar, remover e registrar histórico, sem tornar o cadastro obrigatório.

**Independent Test**: criar variante, adicionar STH informada, confirmar com fonte, adicionar Chase, remover e reabrir conferindo persistência e histórico (T01–T03, T06–T08, T11).

### Tests for User Story 1

- [x] T021 [P] [US1] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/SaveRarityClassificationTest.kt`: TH/STH/Chase, situação padrão REPORTED, múltiplas classificações, duplicidade recusada, tiragem inválida
- [x] T022 [P] [US1] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/RemoveRarityClassificationTest.kt`: remoção idempotente, preservação de fotos/notas/valores, histórico de remoção
- [x] T023 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RaritySectionTest.kt`: seção vazia recolhida, adicionar/editar/remover, mensagens de validação

### Implementation for User Story 1

- [x] T024 [US1] Implementar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/RarityUseCases.kt` (`SaveRarityClassification`, `RemoveRarityClassification`, `SaveRarityType`, `SetRarityTypeActive`) com as pré/pós-condições do contrato §1 e `history_entry` (`entity_type = "rarity_classification"`)
- [x] T025 [US1] Implementar a gravação transacional de classificação e fontes em `RarityRepositoryImpl.kt`, incluindo o rebaixamento de CONFIRMED quando a última fonte elegível é removida
- [x] T026 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/RarityEditorSheet.kt`: seletor por família com busca, tipo, situação, fonte única (título/categoria/referência), campos essenciais e ações salvar/cancelar
- [x] T027 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/RaritySection.kt`: bloco recolhível, lista com tipo/situação/fonte, histórico e remoção com confirmação
- [x] T028 [US1] Integrar `RaritySection` e `RarityEditorSheet` em `app/src/main/java/br/com/diecastcollector/feature/catalog/VariantFormScreen.kt`, exibindo a seção apenas em edição e a dica "Salve a variante para registrar classificações" no cadastro novo
- [x] T029 [US1] Estender `app/src/main/java/br/com/diecastcollector/feature/catalog/VariantFormViewModel.kt` para carregar tipos ativos, classificação da variante e executar salvar/remover com feedback de sucesso/falha
- [x] T030 [US1] Adicionar em `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailViewModel.kt` e `ExemplarDetailScreen.kt` o fluxo "Registrar erro de fabricação", limitado a tipos `EXEMPLAR`, com vínculo ao exemplar e histórico
- [x] T031 [US1] Exibir em `RaritySection.kt` o bloco "Por exemplar" com os Error Cars da variante, código interno e atalho para a ficha do exemplar
- [x] T032 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/settings/RarityTypesScreen.kt` e `RarityTypesViewModel.kt`: listar por família, criar/editar tipo de usuário, ativar/desativar e excluir somente sem uso
- [x] T033 [US1] Adicionar a entrada "Tipos de raridade" em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt`
- [x] T034 [US1] Registrar os dados complementares editáveis da classificação (edição, série, ano, fabricante, código, tiragem, região, evento, loja, descrição, observações) no editor, deixando todos opcionais
- [x] T035 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/catalog/VariantFormRarityTest.kt` para estado de carregamento, salvamento e erro de fonte
- [x] T036 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/settings/RarityTypesViewModelTest.kt` para ativar/desativar, nome duplicado e exclusão bloqueada
- [x] T037 [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ErrorCarTest.kt`: classificar um exemplar não altera o selo da variante nem outro exemplar
- [x] T038 [US1] Verificar manualmente em `quickstart.md` §3–§4 e registrar o resultado em `docs/validacao.md`

**Checkpoint**: US1 funcional e testável: classificar, confirmar, editar, remover e registrar Error Car.

---

## Phase 4: User Story 2 - Distinguir classificação, confirmação e valor (Priority: P1)

**Goal**: impedir que "raro" vire "confirmado" ou "valioso"; o app nunca infere raridade nem altera finanças.

**Independent Test**: confirmar bloqueio com fonte de colecionador, ausência de classificação automática e imutabilidade de valores/estimativas (T09, T10, T23, T24).

### Tests for User Story 2

- [x] T039 [P] [US2] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/RarityConfirmationTest.kt`: CONFIRMED só com fonte elegível (SC-3022); colecionador/usuário mantém REPORTED; remover última fonte elegível rebaixa; DISPUTED exige fonte de qualquer categoria ou observação com ≥ 10 caracteres
- [x] T040 [P] [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityFinancialIsolationTest.kt`: classificar/confirmar/remover não altera aquisição, avaliação, movimentos nem totais (SC-3027)
- [x] T041 [P] [US2] Estender `app/src/androidTest/.../RaritySectionTest.kt` com o cenário de fonte inelegível: opção Confirmada bloqueada e explicação visível

### Implementation for User Story 2

- [x] T042 [US2] Centralizar a validação de fonte e a mensagem `RARITY_SOURCE_INELIGIBLE` em `RarityRules.kt` e aplicá-la em `RarityUseCases.kt` e na importação futura, sem duplicar regra na UI
- [x] T043 [US2] Ajustar `RaritySection.kt`/`RarityEditorSheet.kt` para exibir situação como texto + ícone, nunca "rara" isolado (SC-3021), e mostrar a fonte resumida apenas quando existir; aplicar a terminologia do contrato §7
- [x] T044 [US2] Auditar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/RarityRepository.kt` e `RarityUseCases.kt`: nenhuma assinatura/importação referencia `valuation`/`acquisition`; registrar a evidência em `docs/validacao.md` (a cobertura comportamental fica em T040)

**Checkpoint**: classificação, confirmação e valor permanecem independentes.

---

## Phase 5: User Story 3 - Encontrar peças especiais no Catálogo (Priority: P2)

**Goal**: selo discreto no cartão, filtro por tipo/situação e busca por tipo, com cada variante uma única vez.

**Independent Test**: com A(TH confirmada), B(Chase informada), C(STH pendente), D(sem), E(Chase+STH), validar selos, filtros OU/E, busca e estado vazio (T12–T14, T20).

### Tests for User Story 3

- [x] T045 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/db/RarityBadgeQueryTest.kt`: uma linha por tipo, variante arquivada fora, agregação correta de situação mais forte
- [x] T046 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogRarityFilterTest.kt`: OU entre tipos/situações, E entre dimensões, limpar busca preserva filtro e vice-versa
- [x] T047 [P] [US3] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogRarityTest.kt`: selo, contagem, folha de detalhe, filtro, chips e estado vazio

### Implementation for User Story 3

- [x] T048 [US3] Implementar `RarityDao.observeBadges()` e a agregação `Map<variantId, RaritySummary>` em `RarityRepositoryImpl.kt` (depende de T012/T016)
- [x] T049 [US3] Estender `CatalogViewModel.kt` com estado de filtro (tipos, situações), aplicação OU/E em memória, união de IDs por nome de tipo na busca e preservação de estado
- [x] T050 [US3] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/RarityBadge.kt`: ícone + contagem, cor neutra, `contentDescription` com contagem e situação mais forte
- [x] T051 [US3] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/RarityFilterSheet.kt`: seções Tipo (por família) e Situação, seleção múltipla, limpar filtros e contagem de ativos
- [x] T052 [US3] Integrar em `CatalogScreen.kt`: selo no cartão, ação Filtrar no cabeçalho, chips ativos, estado vazio com "Limpar filtros" e "Limpar busca" separados, sem deslocar o layout existente
- [x] T053 [US3] Exibir resumo "N de M variantes classificadas" em `ModelDetailScreen.kt`/`ModelDetailViewModel.kt`, com atalho para o filtro
- [x] T054 [US3] Adicionar teste de performance em `app/src/androidTest/.../CatalogRarityPerformanceTest.kt` (ou estender o teste existente) medindo o filtro com 10.000 exemplares e registrando o valor (SC-3023)
- [x] T055 [US3] Validar busca por "chase"/"treasure" sem alterar `SearchIndexSync` nem o schema do FTS4; cobrir em `CatalogRarityFilterTest.kt`
- [x] T056 [US3] Verificar `quickstart.md` §5 e registrar evidência em `docs/validacao.md`

**Checkpoint**: descoberta completa no Catálogo, sem duplicar variantes.

---

## Phase 6: User Story 4 - Evidências, fontes e informações complementares (Priority: P2)

**Goal**: registrar múltiplas fontes, referências e fotos existentes do exemplar, com campos opcionais e adequados ao tipo.

**Independent Test**: adicionar duas fontes, referência, foto do exemplar e campos complementares; reabrir e conferir; deixar campos vazios e salvar (T04, T10, T16).

### Tests for User Story 4

- [x] T057 [P] [US4] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RaritySourcesTest.kt`: múltiplas fontes, CASCADE na remoção da classificação, foto inexistente descartada com aviso
- [x] T058 [P] [US4] Estender `app/src/androidTest/.../RaritySectionTest.kt`: fontes múltiplas, seletor de fotos do exemplar, campos vazios permitidos

### Implementation for User Story 4

- [x] T059 [US4] Adicionar ao `RarityDao.kt` as operações de fontes e vínculo de fotos, e ao `RarityRepositoryImpl.kt` os métodos correspondentes (depende de T016)
- [x] T060 [US4] Ampliar `RarityEditorSheet.kt` com lista de fontes (adicionar/remover, categoria, título, referência, data da consulta) e validação de confirmação
- [x] T061 [US4] Adicionar ao editor o seletor de fotos existentes do exemplar (`PhotoGrid`/repositório de fotos), com legenda e sem copiar arquivo
- [x] T062 [US4] Exibir a fonte principal e a contagem de fontes/fotos na `RaritySection.kt`, com atalho para o histórico
- [x] T063 [US4] Garantir que campos não aplicáveis ao tipo permaneçam ocultos ou desabilitados, sem validação obrigatória (contrato §1/Acessibilidade)
- [x] T064 [US4] Verificar `quickstart.md` §3 (itens 7–9) e §6 e registrar em `docs/validacao.md`

**Checkpoint**: classificação sustentável por evidências, sem novo armazenamento de fotos.

---

## Phase 7: User Story 5 - Relatórios, importação, exportação e backup (Priority: P3)

**Goal**: recorte de raridades sem contagem dupla e persistência completa em CSV/backup.

**Independent Test**: gerar relatório com E(Chase+STH), exportar, reimportar, restaurar backup e conferir totais/fontes/históricos (T15, T18).

### Tests for User Story 5

- [x] T065 [P] [US5] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityReportTest.kt`: contagem distinta por tipo (SC-3024), total sem soma de tipos, Error Car por exemplar, pendentes
- [x] T066 [P] [US5] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/RarityImportServiceTest.kt` (com `RarityImportFormatTest.kt` para o formato): colunas opcionais, tipo desconhecido/desativado, Error Car por CSV, confirmação sem fonte recusada, reimportação idempotente
- [x] T067 [P] [US5] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/RarityBackupTest.kt`: roundtrip com tipos de seed e de usuário, fontes, fotos e histórico; restauração sobre banco com seed

### Implementation for User Story 5

- [x] T068 [US5] Adicionar as consultas de relatório em `RarityDao.kt` (`COUNT(DISTINCT variant_id)`, distribuição por fabricante/série/ano, pendentes) e expô-las em `RarityRepositoryImpl.kt`
- [x] T069 [US5] Estender `ReportsRepository.kt`: colunas `raridades`, `raridade_situacao`, `raridade_fonte` e `error_cars` no CSV de inventário; planilhas "Raridades", "Por variante" e "Pendentes" no XLSX; seções "Raridades - resumo", "- por variante" e "- pendentes" no PDF de relatório, com o rodapé de contagem
- [x] T070 [US5] Ajustar `ReportsScreen.kt`/`ReportsViewModel.kt` para informar a inclusão do recorte e a regra de contagem, sem criar tela nova
- [x] T071 [US5] Adicionar `raridades`, `raridade_situacao`, `raridade_fonte` (e `error_cars`) a `KNOWN_COLUMNS` em `CsvImportPipeline.kt` e validar os formatos do contrato em `RarityImportFormat.kt`
- [x] T072 [US5] Implementar em `CsvImportService.kt` a criação/atualização idempotente de classificações por tipo + variante, com erro localizado e sem confirmação inválida
- [x] T073 [US5] Incluir as 5 tabelas em `FileBackupService.TABLES`, `MERGE_ORDER` e `PRIMARY_KEYS` (`rarity_classification_photo` com PK composta), mantendo `search_index` fora
- [x] T074 [US5] Verificar `quickstart.md` §7–§8 e registrar totais, arquivos gerados e roundtrip em `docs/validacao.md`

**Checkpoint**: relatório e persistência completos, sem contagem dupla.

---

## Phase 8: Remediação da análise (2026-12-10)

**Purpose**: fechar os gaps G1, G2, G4, G5 e G7 identificados no `/speckit-analyze`.

- [x] T075 [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RarityNoAutoClassificationTest.kt`: editor abre sem tipo selecionado, nenhuma tela sugere raridade por cor/preço/aparência e nada exibe "rara" sem situação (FR-3076/SC-3028)
- [x] T076 [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/RarityDuplicateIsolationTest.kt`: `fingerprint` e grupos de duplicados idênticos antes/depois de salvar, confirmar e remover classificação (FR-3065/FR-3079)
- [x] T077 [US1] Estender `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/SaveRarityClassificationTest.kt`: exemplar de outra variante rejeitado, escopo de tipo incompatível recusado, segundo Error Car do mesmo tipo no mesmo exemplar bloqueado (I-R1/I-R3) e DISPUTED sem fonte/observação curta recusado
- [x] T078 [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/RarityTapCountTest.kt`: da ficha até a classificação salva em ≤ 3 toques (SC-3020); registrar o número em `docs/validacao.md`
- [x] T079 [US1] Implementar/validar o split em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/ExemplarRepositoryImpl.kt` (`reassignVariant`): Error Car acompanha o exemplar, classificação de variante fica na origem e nada é copiado; cobrir em `core/data/src/test/.../RarityRepositoryTest.kt` (T22)

**Checkpoint**: gaps de aceitação G1, G2, G4, G5 e G7 fechados.

---

## Phase 9: Polish & Cross-Cutting Concerns

- [x] T080 [P] Implementar a consolidação de classificações em `SupportRepositories.kt` (`mergeVariants`) conforme `data-model.md` §8 e cobrir em `MergeVariantsUseCase`/teste dedicado
- [x] T081 [P] Encerrar Error Cars na exclusão física de exemplar em `ExemplarRepositoryImpl.kt`, gravando histórico antes de remover, e cobrir em teste de repositório
- [x] T082 [P] Garantir que arquivamento/reativação de variante não apague classificações e que elas saiam/voltem das projeções, com teste em `RarityRepositoryTest.kt`/`RarityBadgeQueryTest.kt`
- [x] T083 [P] Cobrir tema claro/escuro de selo, chips, folha e editor em `app/src/androidTest/.../RarityThemeTest.kt`
- [x] T084 [P] Cobrir 360 dp, tablet/dobrável, retrato/paisagem e fonte 200% em `app/src/androidTest/.../RarityResponsiveTest.kt`
- [x] T085 [P] Revisar rótulos de acessibilidade de selo, filtro, chips e editor com TalkBack; corrigir o que faltar em `strings.xml` e Composables
- [x] T086 [P] Cobrir modo avião em teste instrumentado de classificação, filtro, relatório e gestão de tipos (`RarityOfflineTest.kt`)
- [x] T087 Executar `./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest` e corrigir falhas sem afrouxar testes
- [x] T088 Executar `./gradlew :app:connectedDebugAndroidTest` em aparelho/emulador API 26+ e registrar contagem/falhas
- [x] T089 Executar `./gradlew :app:assembleDebug` e conferir que o schema 5 é o exportado, que não há dependência nova e que nenhum código novo chama rede (NFR-008); registrar a auditoria em `docs/validacao.md`
- [x] T090 Atualizar `docs/validacao.md` com T01–T24, tempos, capturas e limitações (CSV aplica uma situação por linha; Error Car é manual)
- [x] T091 Revisar a matriz de rastreabilidade da spec contra as tarefas em `specs/021-classificacao-raridades/spec.md` e registrar em `docs/validacao.md` requisito/tarefa/teste sem lacunas

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Setup (T001–T003)
   └─> Foundational (T004–T020)
          ├─> US1 (T021–T038)
          │      ├─> US2 (T039–T044)
          │      ├─> US4 (T057–T064)
          │      └─> US5 (T065–T074)
          ├─> US3 (T045–T056) — depende de T016, não de US1
          ├─> Remediação (T075–T079) — depende de US1/US2
          └─> Polish (T080–T091) — depende de todas as histórias e da remediação
```

### User Story Dependencies

- **US1 (P1)**: depende de Foundational. Entrega o MVP funcional.
- **US2 (P1)**: depende de US1 (mesmo editor/regras). Sem US1, não há o que confirmar.
- **US3 (P2)**: depende de T016 (selos) e T012; não exige US1 implementada para testes de projeção, mas o fluxo ponta a ponta pressupõe US1.
- **US4 (P2)**: depende de US1 (editor e classificação existentes).
- **US5 (P3)**: depende de Foundational e US1; importação pressupõe tipos e regras.

### Within Each User Story

- Testes primeiro; implementação até o teste passar.
- Modelo/DAO → repositório → caso de uso → ViewModel → Composable.
- Tarefas [P] tocam arquivos distintos e podem ser paralelizadas.

### Parallel Opportunities

- Foundational: T007–T011 (5 entidades) em paralelo; T018–T020 (3 suítes) em paralelo.
- US1: T021–T023 em paralelo; depois T024–T034 em sequência de dependência; T035–T036 em paralelo.
- US3: T045–T047 em paralelo; T050/T051 em paralelo; T048/T049/T052 em sequência.
- US4: T057–T058 em paralelo; T059→T060→T061→T062.
- US5: T065–T067 em paralelo; T068→T069→T070; T071→T072; T073 isolado.
- Remediação: T075–T079 em paralelo por arquivos distintos (T077 e T079 ampliam suítes distintas).
- Polish: T080–T086 em paralelo por arquivos distintos; T087–T089 em sequência.

## Parallel Execution Examples

```text
Foundational:
  T007 RarityTypeEntity.kt
  T008 RarityTypeManufacturerEntity.kt
  T009 RarityClassificationEntity.kt
  T010 RaritySourceEntity.kt
  T011 RarityClassificationPhotoEntity.kt

US3:
  T050 RarityBadge.kt
  T051 RarityFilterSheet.kt
  T045 RarityBadgeQueryTest.kt

US5:
  T065 RarityReportTest.kt
  T066 RarityImportFormatTest.kt + RarityImportServiceTest.kt
  T067 RarityBackupTest.kt

Remediação:
  T075 RarityNoAutoClassificationTest.kt
  T076 RarityDuplicateIsolationTest.kt
  T078 RarityTapCountTest.kt
```

## Implementation Strategy

### MVP First

1. Setup + Foundational.
2. US1 (classificar/editar/remover + histórico + Error Car).
3. US2 (confirmação e isolamento financeiro).
4. **Parar e validar**: T01–T03, T06–T11, T16, T23–T24, mais os critérios exercitados por T075–T079.

### Incremental Delivery

1. **MVP**: US1 + US2 — registro confiável e distinção classificação/valor.
2. **Descoberta**: US3 — selos, filtro e busca.
3. **Evidências**: US4 — fontes, referências e fotos.
4. **Persistência e relatórios**: US5 — relatórios, CSV e backup.
5. **Remediação**: T075–T079 — sem classificação automática, isolamento de duplicados, exemplar inválido, contagem de toques e split.
6. **Endurecimento**: Polish T080–T091 — merge, exclusão, tema, responsividade, offline, performance e evidências.

### Parallel Team Strategy

- Dev A: Foundational + US1.
- Dev B: US3 (após T016).
- Dev C: US5 relatórios/importação/backup (após Foundational).
- Dev D: testes de tema/responsividade/acessibilidade (após US1).

## Estado da implementação (2026-12-12)

Todas as tarefas T001–T091 estão fechadas. Fechamento em 2026-12-12: T001 (baseline em
worktree do commit `71bc977`: schema 4, 82 + 336 + 281 testes), T038/T056/T064 (verificação
manual no AVD com capturas em `docs/e2e-raridade-*.png`), T088 (`:app:connectedDebugAndroidTest`:
457 testes, 39 falhas ambientais fora de raridade, **41 testes de raridade com 0 falhas**),
T090 e T091 (cenários T01–T24 e matriz de rastreabilidade).

Correções feitas para fechar a fase:

- `app/src/androidTest` (13 arquivos): o banco auxiliar dos testes passou a incluir
  `MIGRATION_2_3`, `MIGRATION_3_4` e `MIGRATION_4_5` (36 falhas por "migration from 4 to 5").
- `RarityOfflineTest.filtroFuncionaEmModoAviao`: `performScrollTo()` antes do chip de situação
  (o emulador estava em `font_scale=2.0`).
- `RarityDao.observeByVariant`: passou a exigir `exemplar_id IS NULL`; sem isso o Error Car
  aparecia na lista da variante (FR-3064/D-01). Coberto em `RarityRepositoryTest`.

## Estado da implementação (2026-12-11)

Implementadas as fases Setup, Foundational, US1 (núcleo), US2 e US3, mais backup, união de
variantes, exclusão de exemplar e, em US5, o CSV de raridades (exportação no inventário e
importação com validação de fonte) e as planilhas "Raridades" e "Pendentes" do XLSX.
Pendentes: testes instrumentados e demais tarefas de remediação/polish. Em 2026-12-11 foram
fechadas T030 (Error Car na ficha do exemplar), T034 (série e fabricante no editor), T035 e
T036 (testes unitários da ficha e da gestão de tipos), T053 (resumo no detalhe do modelo,
com atalho que abre o filtro do Catálogo), T057 (teste de fontes, cascade e foto inexistente),
T061 (fotos de evidência com legenda), T062 (contagem de fontes/fotos e histórico da
classificação), T065 (teste do relatório de raridades), T070 (aviso do recorte e da regra de
contagem em Relatórios), T076 (isolamento de duplicados), T077 (pré-condições de
escopo/exemplar no domínio), T023 (seção vazia, adicionar/editar/remover e Error Car),
T041/T058 (fonte inelegível, fontes múltiplas, fotos do exemplar e campos vazios), T075 (teste
instrumentado de ausência de classificação automática), T078 (3 toques até salvar, medido no
emulador), T037 (Error Car de um exemplar isolado da variante e do irmão), T047 (selo,
contagem, filtro, chips e estado vazio no Catálogo), T046 (OU/E do filtro e independência
busca/filtro), T054 (filtro com
10.000 exemplares: 9 ms nos selos, 1 ms no filtro em memória e 763 ms pela interface) e T082
(arquivamento/reativação de variante preservando classificações). A evidência está em
`docs/validacao.md`.

### Limitações declaradas

- **Uma situação por linha no CSV:** as colunas `raridade_situacao` e `raridade_fonte` valem
  para todos os tipos da mesma linha. Para situações ou fontes diferentes por tipo, o usuário
  ajusta depois na ficha da variante (contrato `rarity-import-export.md` §2.1, item 6).
- **Error Car não entra por CSV:** o tipo de escopo `EXEMPLAR` é recusado com `E025`; o
  registro continua manual na ficha do exemplar (contrato §2.1, item 9).
- **Linha inválida não grava nada:** raridade inválida recusa a linha inteira, inclusive o
  exemplar, porque a política atual do importador é por linha, não por campo.

## Notes

- Tarefas de teste existem porque a spec exige T01–T24; não afrouxar asserções para fechar fase.
- Nenhuma tarefa cria dependência, permissão, tabela financeira ou tela de avaliação.
- Toda tarefa de UI deve manter Material 3, tema claro/escuro e pt-BR.
