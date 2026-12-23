# Tasks: Reformulação visual e funcional da tela Painel

**Input**: Design documents from `/specs/035-reformulacao-painel-ux/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, quickstart.md

**Tests**: Incluídos porque a spec exige os testes existentes sem regressão (SC-002, SC-007) e testes para os novos comportamentos.

**Organization**: Tarefas agrupadas por história de usuário (US1–US4) para permitir implementação e teste independentes.

**Precedência das clarificações da spec**: onde a spec e os documentos de apoio divergem, a spec vale:
- "Destaques da coleção" fica fora da v1 (FR-019).
- "Ver todas" expande a lista no próprio Painel (FR-012); não navega para fora.
- Todos os indicadores rápidos são apenas informativos (FR-004); nenhum é clicável.
- "Últimas aquisições" inicia com 5 itens (FR-007).
- O layout segue o mockup aprovado: card principal "Minha coleção", grade 2×2 de indicadores, aquisições em cartões com foto em largura total e seção recolhível "Resumo da coleção".

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: história dona da tarefa (US1–US4)
- Caminhos de arquivo exatos em cada tarefa

## Path Conventions

- App (Compose): `app/src/main/java/br/com/diecastcollector/`
- Recursos: `app/src/main/res/values/strings.xml`
- Navegação: `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DashboardModels.kt`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/DashboardDao.kt`, `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DashboardRepositoryImpl.kt`
- Testes: `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/feature/ListsResponsiveTest.kt`, `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/DashboardQueryTest.kt`

---

## Phase 1: Setup

**Purpose**: confirmar linha de base verde antes de mexer no Painel.

- [x] T001 Rodar `./gradlew :app:compileDebugKotlin` e os testes do Painel (`DashboardScreenTest`, `ListsResponsiveTest`) para registrar a linha de base; arquivos de referência: `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`, `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: estender os dados de aquisições recentes com foto e série, sem migração de banco (R-002).

**⚠️ CRITICAL**: nenhuma história deve começar antes desta fase. Nenhuma migração de banco é criada.

- [x] T002 Adicionar campos opcionais `photoPath: String? = null` e `series: String? = null` a `DashboardEntry`, mantendo `id`, `title` (modelo), `subtitle` (fabricante) e `date`; regra de `data-model.md`: "A ausência de foto é representada por `null`, não por string vazia." — `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DashboardModels.kt`
- [x] T003 Estender `DashboardEntryRow` com `@ColumnInfo(name = "photo_path") photoPath: String?` e `@ColumnInfo(name = "series_name") series: String?`; atualizar `observeLatestAcquisitions` (subconsulta da foto principal por `photo` do exemplar, `LEFT JOIN series s ON s.id = v.series_id`, `LIMIT 50` em vez de `LIMIT 5` para a expansão) e `observeLatestEntries` (subconsulta da foto principal, manter `LIMIT 5`); sem alterar o schema — `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/DashboardDao.kt`
- [x] T004 Mapear `photoPath` e `series` em `DashboardEntryRow.toEntry()`, convertendo branco em `null` (regra de `data-model.md`); manter `DashboardSnapshot` e todos os cálculos atuais intactos — `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DashboardRepositoryImpl.kt`
- [x] T005 [P] Adicionar strings pt-BR em `app/src/main/res/values/strings.xml`: "Minha coleção", "Exemplares cadastrados", descrições dos 4 indicadores rápidos, "Ver todas"/"Ver menos", "Resumo da coleção" e subtítulo "Modelos, variantes, séries, coleções e avaliações", ações expandir/recolher, "Resumo financeiro", "Estatísticas da coleção", descrições de conteúdo de ícones e estados; manter as strings `dashboard_*` usadas pelos testes existentes quando o texto for o mesmo
- [x] T006 [P] Adicionar marcas de teste em `DashboardTags` (card principal, indicadores rápidos, cartão de aquisição, botão "Ver todas", seção recolhível, resumo financeiro, estatísticas) preservando `DashboardTags.METRIC` nos cards de indicador — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`

**Checkpoint**: dados de foto e série disponíveis no snapshot; nenhuma regra de negócio alterada.

---

## Phase 3: User Story 1 — Resumo da coleção moderno e hierárquico (Priority: P1) 🎯 MVP

**Goal**: card principal "Minha coleção" com o total de exemplares e grade 2×2 de indicadores rápidos abaixo, com cabeçalho compacto.

**Independent Test**: abrir o Painel com snapshot não vazio e verificar card principal, 4 indicadores rápidos e ordem das seções.

### Implementation for User Story 1

- [x] T007 [US1] Criar o card principal (`CollectionMainCard`) no estilo do mockup: rótulo "Minha coleção", total de exemplares em destaque (`snapshot.ownedExemplars`), texto "Exemplares cadastrados", resumo "X modelos · Y variantes" (`snapshot.distinctModels`, `snapshot.distinctVariants`) e ícone decorativo; tudo lido do snapshot, sem números fixos (FR-002, FR-003) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T008 [US1] Criar os 4 indicadores rápidos em grade 2×2 no celular: "Lista de desejos", "Total investido", "Variantes repetidas" e "Fabricantes", cada um com ícone contextual com descrição de conteúdo, valor em destaque e descrição abaixo; todos apenas informativos, sem `clickable` (FR-004, FR-005, clarificação da spec); grade adaptativa por `LocalWindowSizeClass` (2 colunas no compacto; 4 nas janelas média/expandida) e 2 colunas com `fontScale >= 1.3f`; manter `DashboardTags.METRIC` e `valueFirst = true` (FR-006) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T009 [US1] Reorganizar `DashboardBody` e o cabeçalho na ordem do contrato: cabeçalho compacto (ícone, título "Painel", ajuda contextual), aviso de backup quando aplicável, card principal, indicadores rápidos; remover a grade antiga de 11 indicadores do topo; não criar seção "Destaques da coleção" (FR-001, FR-019, FR-023) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T010 [US1] Ajustar `DashboardScreenTest` para o novo layout (card principal com "Minha coleção" e total, 4 indicadores rápidos, rolagem preservada) — `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt`

**Checkpoint**: US1 funcional e testável isoladamente.

---

## Phase 4: User Story 2 — Últimas aquisições com fotografias reais (Priority: P1)

**Goal**: lista vertical de cartões com foto grande em largura total, 5 itens iniciais, foto real sem deformação, toque abre o exemplar, "Ver todas" expande no Painel.

**Independent Test**: com snapshot de aquisições com e sem `photoPath`, verificar cartões com foto, placeholder, expansão de "Ver todas" e callback de abertura do exemplar.

### Implementation for User Story 2

- [x] T011 [US2] Reescrever a seção "Últimas aquisições" como lista vertical de cartões no estilo do mockup: fotografia em largura total preservando a proporção original (sem deformação; `ContentScale.Fit` sobre fundo neutro), placeholder padrão quando `photoPath` for `null`, texto abaixo com nome do modelo e data de aquisição e, quando disponíveis, fabricante e série; sem selo de origem; cartão clicável chama `onExemplarClick(entry.id)` (FR-007–FR-010) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T012 [US2] Mostrar inicialmente 5 itens de `latestAcquisitions` e o botão "Ver todas" ao lado do título; ao tocar, expandir a lista no próprio Painel (sem navegação externa), expandindo até os 50 itens carregados (FR-012); se houver 5 itens ou menos, o botão não aparece; estado de expansão preservado em recriação (`rememberSaveable`) e botão alternando para "Ver menos" (FR-007, FR-012, clarificação da spec) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T013 [US2] Passar `onExemplarClick: (String) -> Unit = {}` por `DashboardScreen`/`DashboardContent` e conectar na rota `Dashboard` para `navController.navigate(Destination.ExemplarDetail.routeFor(exemplarId))` (FR-011) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`, `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`
- [x] T014 [US2] Atualizar `DashboardScreenTest` com `DashboardEntry` contendo `photoPath` e `series`, listas com 6+ itens e com 51 itens (expande e mostra 50); testar 5 iniciais, cartão com foto e com modelo e data, fabricante e série quando disponíveis, botão ausente com 5 ou menos, expansão ao tocar em "Ver todas", placeholder sem foto e chamada de `onExemplarClick` (FR-007–FR-012, SC-002) — `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt`

**Checkpoint**: US2 funcional e testável isoladamente.

---

## Phase 5: User Story 3 — Resumo financeiro e estatísticas (Priority: P2)

**Goal**: seção recolhível "Resumo da coleção" com resumo financeiro, estatísticas, progresso das coleções e últimos cadastros, preservando todos os cálculos e o aviso de estimativa.

**Independent Test**: com snapshot financeiro e estatístico, verificar a seção recolhida por padrão, a expansão e, dentro dela, valores, aviso de avaliações e os seis itens de estatística.

### Implementation for User Story 3

- [x] T015 [US3] Criar a seção recolhível "Resumo da coleção" no estilo do mockup: título, subtítulo "Modelos, variantes, séries, coleções e avaliações" e seta de expandir/recolher; inicia recolhida, alterna no toque e preserva o estado em recriação (`rememberSaveable`); quando expandida, mostra na ordem: "Resumo financeiro", "Estatísticas da coleção", "Progresso das coleções" (`CollectionsSection`) e "Últimos cadastros" (FR-026) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T016 [US3] Criar a seção "Resumo financeiro" com total investido, valor estimado e diferença (sinal negativo legível, como hoje), incorporando o conteúdo do `EstimateCard`: aviso de origem das avaliações, data de referência e quantidade de exemplares sem avaliação; nunca chamar o estimado de preço de mercado; valores em centavos vêm do snapshot, sem novo cálculo (FR-013–FR-016, FR-020) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T017 [US3] Criar a seção "Estatísticas da coleção" com modelos, variantes, fabricantes, séries, coleções ativas e variantes repetidas; não repetir indicadores além dos exigidos por FR-004/FR-017 (FR-017, FR-018) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T018 [US3] Atualizar testes: `DashboardScreenTest` (seção recolhida por padrão, expansão e estado preservado, resumo financeiro, aviso de estimativa, estatísticas; asserção de que o valor estimado aparece com o rótulo de estimativa e sem o texto "valor de mercado" — FR-015) e `DashboardQueryTest` (novas colunas `photo_path` e `series_name`, lista de aquisições com `LIMIT 50`, ausência de foto como `null`) — `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt`, `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/DashboardQueryTest.kt`

**Checkpoint**: US3 funcional e testável isoladamente.

---

## Phase 6: User Story 4 — Estados, temas e responsividade (Priority: P3)

**Goal**: carregamento, erro, vazio, tema claro/escuro e larguras adaptadas sem quebra.

**Independent Test**: simular `Loading`, `Error`, `Ready(isEmpty)` e `Ready` nos tamanhos 360/700/1000 dp e nos dois temas.

### Implementation for User Story 4

- [x] T019 [US4] Revisar os estados de carregamento, erro e coleção vazia mantendo as mensagens atuais e garantindo que falha não vire zero; usar apenas tokens de `MaterialTheme.colorScheme` nos novos cards e indicadores para contraste nos temas claro e escuro (FR-021, FR-024, SC-005) — `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T020 [US4] Ajustar `ListsResponsiveTest` para a nova grade de indicadores rápidos (2 colunas em 360 dp; 4 em 700 e 1000 dp), cobrindo também paisagem de smartphone e largura de tablet, e garantir alvos de toque >= 48 dp e título sem corte com `fontScale` ampliado nos novos componentes (FR-025, SC-006) — `app/src/androidTest/java/br/com/diecastcollector/feature/ListsResponsiveTest.kt`, `app/src/main/java/br/com/diecastcollector/feature/dashboard/DashboardScreen.kt`
- [x] T021 [US4] Testar no `DashboardScreenTest`: estados de erro/vazio, bordas com valores zerados (lista de desejos vazia, sem duplicatas, sem avaliações), card principal e 4 indicadores visíveis sem rolagem em 360 × 640 dp (SC-001), e tema claro/escuro com contraste >= 4.5:1 (SC-005, Const. IV.6), registrando a evidência; rodar `DashboardScreenTest`, `ListsResponsiveTest` e `DashboardQueryTest` para confirmar SC-001 e SC-007 (os testes instrumentados exigem emulador/aparelho) — `app/src/androidTest/java/br/com/diecastcollector/feature/dashboard/DashboardScreenTest.kt` — feito 2026-12-22, evidência em `quickstart.md`

**Checkpoint**: todas as histórias funcionais e validadas.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: alinhamento documental e validação final.

- [x] T022 [P] Alinhar os documentos de apoio às clarificações da spec e ao mockup (concluído no refinamento da análise): `contracts/ui-contract.md` com expansão no próprio Painel, indicadores apenas informativos, cartão de aquisição com foto grande e seção recolhível "Resumo da coleção"; `research.md` com R-005 e R-007 — `specs/035-reformulacao-painel-ux/contracts/ui-contract.md`, `specs/035-reformulacao-painel-ux/research.md`
- [x] T023 Executar a validação do quickstart: `./gradlew :app:compileDebugKotlin` e `./gradlew :app:connectedDebugAndroidTest --tests "br.com.diecastcollector.feature.dashboard.DashboardScreenTest"` (se houver emulador), conferindo também a seção "Destaques da coleção" ausente, o selo de origem ausente e a navegação inferior inalterada; registrar arquivos modificados e pendências — `specs/035-reformulacao-painel-ux/quickstart.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependências
- **Foundational (Phase 2)**: depende do Setup; bloqueia todas as histórias
- **US1 (Phase 3)**: depende da Fase 2
- **US2 (Phase 4)**: depende da Fase 2; integra com US1 no mesmo arquivo `DashboardScreen.kt`
- **US3 (Phase 5)**: depende da Fase 2; integra com US1 no mesmo arquivo `DashboardScreen.kt`
- **US4 (Phase 6)**: depende de US1–US3
- **Polish (Phase 7)**: depende das histórias desejadas

### User Story Dependencies

- **US1 (P1)**: começa após a Fase 2; entrega o MVP
- **US2 (P1)**: começa após a Fase 2; a seção é independente, mas edita o mesmo arquivo de US1
- **US3 (P2)**: começa após a Fase 2; edita o mesmo arquivo de US1/US2
- **US4 (P3)**: valida e ajusta o conjunto

### Within Each User Story

- Dados (T002–T004) antes das seções que usam foto/série
- Seção antes de atualizar os testes
- Story completa antes da próxima prioridade

### Parallel Opportunities

- T005 e T006 rodam em paralelo entre si
- T022 roda em paralelo com as demais tarefas de polish
- Trabalho simultâneo em US1/US2/US3 exige coordenação: todos editam `DashboardScreen.kt`

---

## Parallel Example: Foundational

```bash
Task: "T005 Adicionar strings pt-BR em app/src/main/res/values/strings.xml"
Task: "T006 Adicionar marcas de teste em DashboardTags em DashboardScreen.kt"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Fase 1: Setup (T001)
2. Fase 2: Foundational (T002–T006)
3. Fase 3: US1 (T007–T010)
4. **PARAR e VALIDAR**: testar US1 isoladamente
5. Demonstração se aprovado

### Incremental Delivery

1. Setup + Foundational → base pronta
2. US1 → testar → entregar (MVP)
3. US2 → testar → entregar
4. US3 → testar → entregar
5. US4 + Polish → validar e entregar

---

## Notes

- Nenhuma migração de banco; nenhum cálculo financeiro ou estatístico novo
- [P] = arquivos diferentes, sem dependência pendente
- A seção "Destaques da coleção" não é criada na v1 (FR-019)
- Os indicadores rápidos são informativos (FR-004); "Ver todas" expande no Painel (FR-012)
- O layout segue o mockup aprovado; o selo de origem da foto não entra na v1
- Testes instrumentados só rodam com emulador/aparelho conectado
