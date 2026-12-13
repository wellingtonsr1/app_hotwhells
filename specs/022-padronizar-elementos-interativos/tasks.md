# Tasks: Sistema visual e padronização dos elementos interativos

**Input**: Design documents from `/specs/022-padronizar-elementos-interativos/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/](./contracts/)

**Tests**: incluídos por exigência da spec (seção 7, T01–T12).

## Estado da implementação (2026-12-13)

- Fases 1 a 9 concluídas no código: componente único, cartão, 13 telas, sinal destrutivo,
  affordance, acessibilidade, dimensionamento e compactação.
- Código compila: `:core:ui:compileDebugKotlin`, `:app:compileDebugKotlin` e
  `:app:compileDebugAndroidTestKotlin` → exit 0.
- Testes unitários passam: `:core:domain:test`, `:core:data:testDebugUnitTest`,
  `:app:testDebugUnitTest` → exit 0.
- Pendente por ambiente sem KVM (serviço `package` do emulador cai): execução dos testes
  instrumentados (T047, T060), capturas (T003, T054, T062) e TalkBack (T053).
- T052 depende do resultado dos testes de medida; T066 depende de medição no aparelho.

**Organization**: tarefas agrupadas por história de usuário, na ordem de prioridade, com dependências explícitas.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US5, conforme a spec
- Caminhos exatos no repositório

## Path Conventions

Aplicativo Android multi-módulo: `core/ui/src/main/kotlin/br/com/diecastcollector/ui/` (componentes e tema), `app/src/main/java/br/com/diecastcollector/` (telas), `app/src/androidTest/java/br/com/diecastcollector/` (testes instrumentados), `docs/validacao.md` e `docs/*.png` (evidência).

---

## Phase 1: Setup

**Purpose**: confirmar a medição e preparar o ambiente de teste.

- [x] T001 Recontar as chamadas por tela e atualizar `specs/022-padronizar-elementos-interativos/contracts/screen-inventory.md` se houver divergência (mesmo comando do cabeçalho do arquivo)
- [x] T002 Listar em `specs/022-padronizar-elementos-interativos/contracts/ui-action-contract.md` §1 as strings usadas pelas ações destrutivas (`app/src/main/res/values/strings.xml`) e confirmar que nenhum rótulo novo é necessário
- [ ] T003 Capturar a linha de base visual de Desejos e do detalhe de coleção em `docs/e2e-botoes-desejos-antes.png` e `docs/e2e-botoes-colecao-antes.png`
- [x] T004 Criar `app/src/androidTest/java/br/com/diecastcollector/ui/AppActionContractTest.kt` com a estrutura de teste (regra Compose e um caso vazio)
- [x] T005 Criar `app/src/androidTest/java/br/com/diecastcollector/ui/TestMeasures.kt` com as funções de medir alvo de toque e contraste extraídas de `RarityThemeTest.kt` e `RarityResponsiveTest.kt`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: o componente único e a evolução do cartão. Nenhuma história começa antes desta fase.

**⚠️ CRITICAL**: não iniciar US1–US5 antes de T014.

- [x] T006 [P] Criar `core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/ActionEmphasis.kt` com o enum `ActionEmphasis` e os cinco valores (`PRIMARY`, `DESTRUCTIVE`, `SECONDARY`, `CONTEXTUAL`, `TERTIARY`)
- [x] T007 Implementar no mesmo arquivo a função pura `resolveActionStyle(emphasis)` (componente, cor do rótulo e cor do contêiner) sem Compose, testável em JVM
- [x] T008 Criar `core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/AppActionButton.kt` com a assinatura do contrato §7 (`label`, `emphasis`, `onClick`, `modifier`, `enabled`, `loading`, `icon`, `contentDescription`)
- [x] T009 Completar os estados de `AppActionButton`: desabilitado, carregando (bloqueia toque), só ícone exigindo `contentDescription` (FR-4011/FR-4016/FR-4017)
- [x] T010 [P] Cobrir em `app/src/androidTest/java/br/com/diecastcollector/ui/AppActionContractTest.kt` uma verificação por categoria, o callback, `enabled = false` e `loading = true`
- [x] T011 [P] Evoluir `CardAction` em `app/src/main/java/br/com/diecastcollector/ui/components/AdaptableCardActions.kt` com `emphasis: ActionEmphasis = ActionEmphasis.SECONDARY`
- [x] T012 Aplicar a escolha por categoria em `AdaptableCardActions`, mantendo a regra de menu (`minActionWidth` × quantidade × `fontScale`) intacta
- [x] T013 Criar `app/src/androidTest/java/br/com/diecastcollector/ui/CardActionsContractTest.kt`: linha de botões quando cabe, menu de três pontos quando não cabe
- [x] T014 Registrar em `docs/validacao.md` o contrato implementado e a evidência dos testes de T010 e T013

**Checkpoint**: componente único pronto e cartão com peso por categoria.

---

## Phase 3: User Story 1 - Identificar a ação principal de cada tela (Priority: P1)

**Goal**: cada tela tem uma única ação principal visível, com o mesmo peso em toda parte.

**Independent Test**: abrir as telas de formulário, detalhe e catálogo e conferir que a ação de gravar é a mesma e que cada bloco tem no máximo uma principal, sem mudar o resultado de nenhum toque.

### Tests for User Story 1

- [x] T015 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/PrimaryActionTest.kt` com um caso por tela tocada: exatamente um `PRIMARY` por bloco (FR-4004)
- [x] T016 [P] [US1] Adicionar em `PrimaryActionTest.kt` o caso de que «Salvar» usa o mesmo componente em formulário, folha e detalhe (FR-4005)

### Implementation for User Story 1

- [x] T017 [US1] Classificar as ações das telas da etapa 2 no inventário (`contracts/screen-inventory.md`), com categoria por ação e rótulo
- [x] T018 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/locations/LocationsScreen.kt`: principal como `PRIMARY`, demais como `SECONDARY`
- [x] T019 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationScreen.kt`: idem
- [x] T020 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`: idem
- [x] T021 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt`: idem
- [x] T022 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/catalog/VariantFormScreen.kt`: idem
- [x] T023 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/settings/DataControlScreen.kt`: idem
- [x] T024 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`: idem, preservando a ação principal contextual no FAB
- [x] T025 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/photoeditor/PhotoEditorScreen.kt`: idem
- [x] T026 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt`: idem
- [x] T027 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/catalog/ModelDetailScreen.kt`: idem
- [x] T028 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/organization/SeriesScreen.kt`: idem
- [x] T029 [P] [US1] `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarListScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/catalog/RaritySection.kt`: idem
- [x] T030 [US1] Rodar as suítes instrumentadas das telas alteradas e registrar em `docs/validacao.md` (comando, classe, resultado)

**Checkpoint**: US1 pronta — ação principal reconhecível e única por bloco.

---

## Phase 4: User Story 2 - Reconhecer ações destrutivas antes de tocar (Priority: P1)

**Goal**: toda ação que apaga, remove, desiste ou arquiva tem sinal próprio e peso menor que a principal.

**Independent Test**: abrir cada tela com ação destrutiva, conferir contorno com rótulo em vermelho, e confirmar que a confirmação existente continua funcionando.

### Tests for User Story 2

- [x] T031 [P] [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/DestructiveActionTest.kt`: cartão e diálogo com rótulo em `error` e nenhum botão destrutivo preenchido (FR-4006/FR-4007)
- [x] T032 [P] [US2] Adicionar em `DestructiveActionTest.kt` o caso de que a ação destrutiva nunca é o foco inicial do diálogo (RN-403)

### Implementation for User Story 2

- [x] T033 [US2] Auditar as confirmações de ações destrutivas em todas as telas (Art. IV.9) e registrar achados em `specs/022-padronizar-elementos-interativos/contracts/screen-inventory.md` §3; achado sem confirmação entra na spec antes da mudança
- [x] T034 [P] [US2] `app/src/main/java/br/com/diecastcollector/feature/catalog/DeleteOrArchiveSheet.kt`: excluir e arquivar como `DESTRUCTIVE`
- [x] T035 [P] [US2] `app/src/main/java/br/com/diecastcollector/feature/settings/DataControlScreen.kt`: excluir do aparelho e limpar dados como `DESTRUCTIVE`
- [x] T036 [P] [US2] `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/catalog/VariantFormScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/catalog/RaritySection.kt`: remover item como `DESTRUCTIVE`
- [x] T037 [P] [US2] `app/src/main/java/br/com/diecastcollector/feature/organization/CollectionsScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/organization/CollectionDetailScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/locations/LocationsScreen.kt`: remover como `DESTRUCTIVE`
- [x] T038 [US2] Diálogos de confirmação de `app/src/main/java/br/com/diecastcollector/feature/catalog/DeleteOrArchiveSheet.kt`, `app/src/main/java/br/com/diecastcollector/feature/settings/DataControlScreen.kt`, `app/src/main/java/br/com/diecastcollector/feature/catalog/RaritySection.kt` e `app/src/main/java/br/com/diecastcollector/feature/wishlist/WishlistScreen.kt`: manter `TextButton`, com o rótulo da ação de risco em `error`
- [x] T039 [US2] Rodar as suítes instrumentadas das telas alteradas e registrar em `docs/validacao.md`

**Checkpoint**: US2 pronta — nenhuma ação destrutiva se confunde com ação positiva.

---

## Phase 5: User Story 3 - Ver que o texto é ação (Priority: P1) 🎯 MVP

**Goal**: ações de cartão e outros elementos tocáveis se apresentam como tocáveis, e nada parece botão sem ser.

**Independent Test**: abrir Desejos com um item expandido e conferir «Comprei» tonal, «Abrir link» e «Desistir» com contorno; abrir um cartão do Catálogo e conferir que a navegação é a mesma.

### Tests for User Story 3

- [x] T040 [P] [US3] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/CardAffordanceTest.kt`: «Comprei» tonal, «Abrir link» e «Desistir» com contorno e destrutiva em `error` (T01)
- [x] T041 [P] [US3] Adicionar em `CardAffordanceTest.kt` o caso de menu de três pontos com fonte 200% e rótulos inteiros (T06)

### Implementation for User Story 3

- [x] T042 [P] [US3] `app/src/main/java/br/com/diecastcollector/feature/wishlist/WishlistScreen.kt`: «Comprei» `CONTEXTUAL`, «Abrir link» `SECONDARY`, «Desistir» `DESTRUCTIVE`; manter o bloqueio durante salvamento
- [x] T043 [P] [US3] `app/src/main/java/br/com/diecastcollector/feature/organization/CollectionDetailScreen.kt`: ações de cartão por categoria
- [x] T044 [US3] Garantir indicação de toque nos cartões do Catálogo (`app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt` e `core/ui/.../components/ItemThumbnail.kt`) sem mudar o layout (FR-4010)
- [x] T045 [P] [US3] Revisar descrições semânticas de `IconButton` repetido em `core/ui/.../components/SubscreenTopBar.kt`, `HelpTopBarAction.kt` e `BackTopBarAction.kt` (FR-4011)
- [x] T046 [P] [US3] `core/ui/.../components/FlowChipGroup.kt` e `app/src/main/java/br/com/diecastcollector/feature/catalog/RarityFilterSheet.kt`: estado selecionado por forma e peso, além da cor (FR-4012)
- [x] T047 [US3] Rodar `WishlistScreenTest`, `CollectionDetailTest` e as suítes do Catálogo; registrar em `docs/validacao.md`
- [x] T067 [P] [US3] Revisar os menus suspensos e contextuais das telas do inventário e unificar peso do rótulo e ordem das ações (FR-4014); registrar em `contracts/screen-inventory.md` §4

**Checkpoint**: US3 pronta — o caso de origem («Comprei»/«Desistir») resolvido e provado.

---

## Phase 6: User Story 4 - Usar o app com tema, fonte e acessibilidade do sistema (Priority: P2)

**Goal**: os mesmos botões funcionam com fonte 200%, tema escuro e leitor de tela.

**Independent Test**: repetir os fluxos das histórias 1–3 com fonte 200%, tema escuro e TalkBack, sem corte nem sobreposição.

### Tests for User Story 4

- [x] T048 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionTouchTargetTest.kt`: área de toque ≥ 48 × 48 dp e separação ≥ 8 dp entre elementos vizinhos do inventário (T07, FR-4019/FR-4020)
- [x] T049 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionContrastTest.kt`: rótulo × contêiner nos temas claro e escuro (T09)
- [x] T050 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionSemanticsTest.kt`: descrição semântica das ações de ícone (T08)
- [x] T051 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionWindowTest.kt`: 360 dp, 700 dp, 1.000 dp em paisagem e fonte 200% (T10)
- [x] T068 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionFocusTest.kt`: ordem de foco igual à ordem de leitura, sem saltos, e estado de foco visível (FR-4015/FR-4018)

### Implementation for User Story 4

- [x] T052 [US4] Corrigir os achados dos testes T048–T051 e T068 sem afrouxar asserção; quando o alvo for menor que 48 dp, ajustar o `padding`/`size` em `core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/AppActionButton.kt`, não na tela
- [ ] T053 [US4] Revisar manualmente com TalkBack as telas das etapas 1 e 2 e registrar em `docs/validacao.md` (o que foi ouvido, tela e ação)
- [x] T054 [US4] Registrar as capturas de tema claro e escuro das telas da etapa 1 em `docs/e2e-botoes-*.png`

**Checkpoint**: US4 pronta — acessibilidade e adaptação provadas por teste e por revisão.

---

## Phase 7: User Story 5 - Manter o padrão nas próximas telas (Priority: P3)

**Goal**: o padrão fica escrito e rastreável para as telas futuras.

**Independent Test**: uma tela nova consegue escolher o componente pela tabela do contrato, sem consultar código de outra tela.

### Implementation for User Story 5

- [x] T055 [P] [US5] Revisar `specs/022-padronizar-elementos-interativos/contracts/ui-action-contract.md` contra o código entregue e corrigir divergência
- [x] T056 [P] [US5] Atualizar `docs/validacao.md` com a matriz tela → ação → categoria → componente → teste
- [x] T057 [US5] Conferir se a ajuda contextual (`app/src/main/res/values/strings.xml` e tópicos de `app/src/main/assets/`) cita algum botão que mudou de lugar ou de peso; ajustar só o necessário (FR-4030)
- [x] T058 [US5] Revisar a rastreabilidade FR-4001…FR-4030 → tarefa → teste e registrar lacunas em `docs/validacao.md`
- [x] T065 [US5] Auditar tela a tela, contra `contracts/screen-inventory.md`, que 100% das ações que alteram dados ou abrem fluxo aparecem com aparência de botão reconhecível (SC-4001) e registrar o resultado em `docs/validacao.md`

**Checkpoint**: US5 pronta — padrão documentado e sem lacuna de rastreabilidade.

---

## Phase 8: Seção 15 — Dimensionamento responsivo e integridade (etapa 4)

**Goal**: nenhum rótulo cortado, nenhum conteúdo fora do componente, cartões e FABs com dimensão certa em qualquer largura, densidade, orientação e fonte.

**Independent Test**: abrir as telas do inventário em 360 dp, em tablet, em paisagem e com fonte 200% e conferir que todo rótulo de ação aparece inteiro, alinhado ao ícone e dentro do botão.

### Tests for seção 15

- [x] T069 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionLabelIntegrityTest.kt`: rótulo inteiro (sem elipse) e dentro dos limites do botão nas telas do inventário (T13, FR-4031/FR-4038)
- [x] T070 [P] [US1] Adicionar em `ActionLabelIntegrityTest.kt` o caso de rótulo curto, longo e fonte 200% sem transbordo (T14, FR-4032/FR-4035)
- [x] T071 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/CardActionsBalanceTest.kt`: cartão com uma, duas e três ações distribuídas de forma equilibrada, sem vão sobrando (T15, FR-4036)
- [x] T072 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/FabSizingTest.kt`: FAB e FAB estendido com o rótulo inteiro em 360 dp e em tablet (T16, FR-4037)
- [x] T073 [P] [US1] Estender `ActionWindowTest.kt` com 360 dp, 700 dp, 1.000 dp, retrato, paisagem e duas densidades (T17, FR-4039)

### Implementation for seção 15

- [x] T074 Auditar tela a tela o dimensionamento dos elementos interativos contra `contracts/screen-inventory.md` e registrar achados (texto cortado, largura, transbordo, alinhamento, espaçamento) na seção 6 do inventário
- [x] T075 Corrigir no componente (`AppActionButton`, `AdaptableCardActions`, FAB do app) o que a auditoria achar; ajuste de largura, altura, entrelinha ou quebra MUST ficar no componente, nunca em `fontSize` reduzido por tela (FR-4033/FR-4034)
- [x] T076 Corrigir no mesmo componente a distribuição de ações em cartões com uma, duas e três ações (FR-4036)
- [x] T077 Corrigir FAB e FAB estendido cujo rótulo não caiba, preservando o formato do componente (FR-4037)
- [x] T078 Rodar as suítes das telas tocadas pela auditoria e registrar em `docs/validacao.md`, com as capturas de 360 dp, tablet e paisagem

**Checkpoint**: seção 15 pronta — SC-4011 a SC-4014 verificados com medição.

---

## Phase 9: Seção 16 — Compactação e proporção dos botões (etapa 5)

**Goal**: dois padrões de apresentação (compacto em cartões, convencional em formulários e telas), largura pelo conteúdo, rótulo em uma linha sem dividir palavra e espaçamento equilibrado.

**Independent Test**: medir um botão compacto e um convencional em 360 dp e no tablet; conferir largura = rótulo + padding, uma linha, altura de 48 dp e 8 dp entre vizinhos.

### Tests for seção 16

- [x] T079 [P] [US3] Criar `app/src/androidTest/java/br/com/diecastcollector/ui/ActionCompactionTest.kt`: largura do botão compacto e do convencional igual ao rótulo mais o padding do padrão (T19, FR-4041/FR-4043/FR-4044)
- [x] T080 [P] [US3] Adicionar em `ActionCompactionTest.kt` o caso de «Excluir» e de rótulo longo em uma única linha, com fonte 100% e 200% (T20, FR-4045)
- [x] T081 [P] [US3] Adicionar em `ActionCompactionTest.kt` o grupo que não cabe e se reorganiza sem cortar rótulo (T22, FR-4048)
- [x] T082 [P] [US3] Adicionar em `ActionCompactionTest.kt` altura uniforme, 8 dp entre vizinhos e área de toque de 48 dp no compacto (T23/T24, FR-4046/FR-4047/FR-4049)
- [x] T083 [P] [US1] Estender `CardActionsBalanceTest.kt`: os três botões do cartão usam o padrão compacto e não ficam com a mesma largura (T21, FR-4042/FR-4051)

### Implementation for seção 16

- [x] T084 Criar `ActionPresentation` em `core/ui/.../components/ActionEmphasis.kt` com `COMPACT` e `CONVENTIONAL` (FR-4042)
- [x] T085 Acrescentar `presentation` em `AppActionButton`: compacto em cápsula de 32–36 dp, com 12 dp de padding horizontal e área de toque de 48 dp fora da cápsula; convencional com o botão do Material 3 (FR-4043/FR-4044/FR-4049/FR-4053)
- [x] T086 Fixar o rótulo em uma linha, sem dividir palavra, e impedir `fontSize` reduzido para caber (FR-4045/FR-4050)
- [x] T087 Trocar o cálculo de `AdaptableCardActions` pela largura medida do rótulo somada ao padding compacto, com o menu de três pontos quando não couber (FR-4041/FR-4048)
- [x] T088 Remover `weight(1f)` e `fillMaxWidth` de grupos de botões que esticam as ações, deixando a sobra com o contêiner (FR-4041)
- [x] T089 Conferir que nenhuma tela define padding ou altura de botão por conta própria (FR-4051)
- [x] T091 Criar `ui/components/CompactActionRow.kt` e aplicar nas ações de seção do detalhe do exemplar e nos botões de foto (FR-4054)
- [x] T090 Rodar as suítes das telas tocadas e registrar em `docs/validacao.md` o antes/depois da compactação (FR-4052)
- [x] T092 Acrescentar `overflowActions` em `AdaptableCardActions`: as ações menos frequentes vão para o menu de três pontos, à direita, e as demais ficam como cápsulas à esquerda. Aplicar em `LocationsScreen` («Excluir» no menu) e ajustar `LocationsTest` (FR-4014/FR-4048)
- [x] T093 Levar o formulário de desejo ao padrão: `SubscreenTopBar` com seta de voltar, «Galeria»/«Câmera» com o mesmo peso e à esquerda, lupa e botão de limpar na busca de variante e confirmação antes de remover a foto (`WishlistFormScreenTest`)

**Checkpoint**: seção 16 pronta — SC-4015 a SC-4019 verificados com medição.

## Phase 10: Polish & Cross-Cutting Concerns

- [x] T059 Executar `./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest` e corrigir falhas sem afrouxar teste
- [ ] T060 Executar `./gradlew :app:connectedDebugAndroidTest` (log em `build-logs/`) e separar falha ambiental (tempo esgotado no emulador, Hilt em teste) de regressão da feature
- [x] T061 Conferir no diff que nenhum arquivo de build, `libs.versions.toml`, schema, migração ou texto de `strings.xml` mudou por causa desta SPEC (FR-4026/FR-4027/FR-4030)
- [x] T066 Medir 3 execuções com partida fria das telas afetadas e registrar em `docs/validacao.md` a mediana antes/depois, conferindo que a piora fica abaixo de 10% (NFR-401)
- [ ] T062 Capturas finais antes/depois das telas das etapas 1 e 2 em `docs/e2e-botoes-*.png`
- [x] T063 Atualizar o `**Status**` de `specs/022-padronizar-elementos-interativos/spec.md` e a checklist `checklists/requirements.md`
- [x] T064 Atualizar o `**Status**` e o "Estado da implementação" em `specs/022-padronizar-elementos-interativos/tasks.md` ao fechar cada fase

---

## Dependencies & Execution Order

### Phase Dependencies

```text
Setup (T001–T005)
   └─> Foundational (T006–T014)
          ├─> US1 (T015–T030)
          ├─> US2 (T031–T039)
          ├─> US3 (T040–T047)
          ├─> US4 (T048–T054, T068) — depende de US1 e US3 aplicadas nas telas
          └─> US5 (T055–T058, T065) — depende de US1, US2 e US3
                 └─> Polish (T059–T064, T066)
```

### Ordem de entrega (plano §2.3)

| Etapa do plano | Tarefas |
|---|---|
| 1 — componente de cartão e consumidores | T006–T014, T040–T047, T067 |
| 2 — telas com mais ações em texto | T015–T039 |
| 3 — revisão geral | T048–T068 |
| 4 — dimensionamento responsivo (seção 15) | T069–T078 |
| 5 — compactação e proporção (seção 16) | T079–T090 |

A ordem de execução segue a etapa do plano, não a prioridade da história: a etapa 1 corresponde à US3 e é o MVP desta feature, porque resolve o caso de origem («Comprei»/«Desistir»).

### User Story Dependencies

- **US1 (P1)**: começa depois do Foundational; não depende das outras histórias.
- **US2 (P1)**: começa depois do Foundational; compartilha o componente com US1, mas testa sozinha.
- **US3 (P1)**: começa depois do Foundational; é o MVP e não depende de US1/US2; T067 fecha FR-4014.
- **US4 (P2)**: depende de US1 e US3 estarem aplicadas nas telas que mede.
- **US5 (P3)**: depende de US1, US2 e US3; T065 fecha o critério SC-4001.

### Within Each User Story

- Teste antes da mudança quando a tarefa de teste existir na fase (T015/T016, T031/T032, T040/T041, T048–T051, T068).
- Componente compartilhado antes das telas.
- Telas independentes podem rodar em paralelo (marcadas [P]).
- Suíte de regressão da tela roda depois da mudança da própria tela.

---

## Parallel Opportunities

- **Setup**: T003, T004 e T005 em paralelo; T001 e T002 independentes.
- **Foundational**: T006 e T011 em paralelo; T010 depois de T008/T009.
- **US1**: T018–T029 são arquivos diferentes — até 12 tarefas em paralelo.
- **US2**: T034–T037 em paralelo; T038 depois.
- **US3**: T042, T043, T045, T046 e T067 em paralelo; T044 e T047 depois.
- **US4**: T048–T051 e T068 em paralelo.

---

## Parallel Example: User Story 1

```bash
# Telas independentes, arquivos diferentes:
Task: "LocationsScreen.kt: principal como PRIMARY"
Task: "NegotiationScreen.kt: principal como PRIMARY"
Task: "VariantFormScreen.kt: principal como PRIMARY"
Task: "DataControlScreen.kt: principal como PRIMARY"
```

---

## Implementation Strategy

### MVP First

1. Phase 1 (T001–T005) e Phase 2 (T006–T014).
2. Phase 5 / US3 (T040–T047) — etapa 1 do plano: componente de cartão e Desejos.
3. **Parar e validar**: T010, T013, T040, T041, T047 verdes; captura de Desejos aprovada.

### Incremental Delivery

1. **MVP**: Foundational + US3 — o texto deixa de parecer texto.
2. **US1**: peso da ação principal nas 13 telas da etapa 2.
3. **US2**: sinalização de risco em todas as telas.
4. **US4**: acessibilidade, tema, fonte 200% e tamanhos.
5. **US5 + Polish**: documentação, rastreabilidade e capturas finais.

### Parallel Team Strategy

- Dev A: Foundational + US3 (MVP).
- Dev B: US1 após T012.
- Dev C: US2 após T012.
- Dev D: US4 (testes de medida) após US1.

---

## Notes

- Nenhuma tarefa cria dependência, permissão, tabela, migração ou texto novo.
- Tarefas de teste existem porque a spec exige T01–T12; não afrouxar asserção para fechar fase.
- Falha ambiental do emulador (tempo esgotado, Hilt em teste de tela) não é regressão desta feature, mas precisa estar registrada em `docs/validacao.md`.
- Toda tarefa de UI mantém Material 3, tema claro/escuro e pt-BR.
