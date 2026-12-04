# Tasks: Navegação inteligente do Manual Completo

**Input**: Design documents from `specs/013-manual-navegacao-inteligente/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`

**Tests**: incluídos porque NFR-2006 e o plano de testes da spec exigem prova automatizada de
sumário, navegação, posição, retomada e ajuda contextual. Escrever o teste antes da implementação
quando a tarefa indicar; nenhum teste existente é removido, ignorado ou afrouxado (V.4).

**Organização**: fases por história, na ordem de prioridade da spec. Caminhos são relativos à raiz
do repositório.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: registrar o baseline e confirmar que a feature não introduz dependência nova.

- [X] T001 Registrar em `specs/013-manual-navegacao-inteligente/quickstart.md` o hash SHA-256 de `docs/manual/MANUAL_USUARIO_COMPLETO.md`, a contagem da suíte atual e as versões de Kotlin/Compose/Navigation/DataStore; confirmar que `gradle/libs.versions.toml` não muda (FR-2039, R-11).

**Checkpoint**: baseline registrado; nenhuma dependência nova autorizada.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: publicar as seções no pacote, modelá-las no app e criar as regras puras que todas as
histórias usam. **Nenhuma história começa antes desta fase.**

- [X] T002 Em `tools/manualgen/src/main/kotlin/br/com/diecastcollector/manualgen/HelpPackageWriter.kt`, emitir `topics[].sections` como `{id,title,anchor}` copiados de `Topic.sections`, na mesma ordem do JSON do tópico, sem criar seção sintética e mantendo `schema = 1` (FR-2002, FR-2006, contrato `toc-package` §1–2).
- [X] T003 Em `tools/manualgen/src/test/kotlin/br/com/diecastcollector/manualgen/ManifestSectionsTest.kt`, testar igualdade entre manifest e tópico, ordem, `id` único por tópico, `title`/`anchor` não vazios, determinismo e manifest ≤ 400 KB; o teste deve falhar se uma seção for omitida (NFR-2004).
- [X] T004 Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpModels.kt`, adicionar `HelpSectionSummary(id,title,anchor)` e `HelpTopicSummary.sections` com default `emptyList()`; em `HelpJson.manifest`, ler `sections` com `optJSONArray` (ausência = vazio; `anchor` ausente cai para `id`) (FR-2006, R-01).
- [X] T005 Em `app/src/test/java/br/com/diecastcollector/feature/help/AssetManualContentRepositoryTest.kt`, cobrir manifest com e sem `sections`, ordem preservada e ausência sem erro (T004).
- [X] T006 Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpProgress.kt`, implementar funções puras: `progressPercent(position,total)` com `position` 1-based e `round(position/total*100)`, `positionOf(topicId, orderedTopics)` e `validateReadingPosition(position, manifest): StoredReadingPosition?` — `null` para tópico inexistente/ilegível, cópia com `sectionId = null` para seção inexistente e a posição original quando tudo existe; total 0 → 0%, sem divisão por zero (FR-2013, FR-2028, clarificação Q4).
- [X] T007 Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpNavigationTest.kt`, testar `1/35 = 3%`, `35/35 = 100%`, total 0, posição fora da faixa, `sectionId` inexistente (retorna cópia com `sectionId = null`) e `topicId` inexistente (retorna `null`) (T006, FR-2028, SC-2005).
- [X] T008 Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpChapterItems.kt`, criar a lista tipada `ChapterItem` (`Title`, `IntroBlock`, `SectionHeader`, `Block`) com chaves estáveis; implementar `sectionItemIndex(topic,sectionId)` e `sectionAt(itemIndex,items)` (FR-2003, FR-2013, R-04).
- [X] T009 Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpChapterItemsTest.kt`, testar índices de título/introdução/seção, seção inexistente, seção sem blocos e tópico sem seções (T008).
- [X] T010 Em `app/src/main/java/br/com/diecastcollector/feature/help/ManualHistoryStore.kt`, adicionar `ReadingPosition(topicId,sectionId,updatedAt)`, `lastPosition()`, `recordPosition(topicId,sectionId)` e fazer `clearHistory()` remover lista **e** posição na mesma transação; JSON inválido/vazio → `null`, sem exceção (FR-2025–FR-2029, contrato `reading-position` §1–3).
- [X] T011 Em `app/src/test/java/br/com/diecastcollector/feature/help/ManualHistoryStoreTest.kt`, cobrir roundtrip com seção, `sectionId = null`, JSON corrompido, `topicId` vazio, limpeza dupla e preservação do histórico de 5 ao gravar posição (T010, SC-2008).
- [X] T012 Em `app/src/main/res/values/strings.xml`, adicionar rótulos pt-BR: «Sumário», «Voltar», «Início», «Capítulo anterior», «Próximo capítulo», «Continuar leitura», «Introdução», «Fechar sumário», «Expandir»/«Recolher» e formatos de posição/progresso; nenhum texto de manual é adicionado (FR-2035, FR-2037).
- [X] T013 Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt`, criar `HelpDestination` com a ordem `topicId, blockId, sectionId` e as tags de teste (`help-toc-action`, `help-toc-panel`, linhas, posição, progresso e controles) em um objeto `HelpTestTags`, sem alterar tags existentes; toda construção deve usar argumentos nomeados para não trocar `blockId` com `sectionId` (contrato `manual-navigation-ui` §2, §8).

**Checkpoint**: manifest com seções, modelos, regras puras, posição e rótulos prontos; histórias podem começar.

---

## Phase 3: User Story 1 — Encontrar qualquer capítulo ou seção pelo sumário (Priority: P1) 🎯 MVP

**Goal**: sumário hierárquico completo, aberto de qualquer capítulo, com salto direto para capítulo
ou seção e destaque do item atual.

**Independent Test**: abrir o manual, percorrer os 9 grupos, expandir/recolher um capítulo, abrir
um capítulo pelo título e outro por uma seção intermediária; conferir que cada destino abre no
ponto correto e que o capítulo/seção atual fica destacado.

### Tests for User Story 1

- [ ] T014 [P] [US1] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpTocTest.kt`, escrever o teste instrumentado que abre o sumário, expande/recolhe grupo e capítulo, seleciona capítulo, seleciona seção, verifica destaque do atual e confirma que o painel fecha no destino (FR-2001–FR-2008, SC-2001, SC-2002).
- [X] T015 [P] [US1] Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpTocModelTest.kt`, testar a construção da árvore a partir do manifest: grupos vazios omitidos, tópicos históricos ausentes, seções na ordem e nenhum item sem destino (FR-2002, FR-2008).

### Implementation for User Story 1

- [X] T016 [US1] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, adicionar `RouteArgs.SECTION_ID`, incluir `sectionId` na rota `help/topic/{topicId}` e em `Destination.HelpTopic.routeFor(topicId, blockId, sectionId, startAtBeginning, from)`; preservar os argumentos atuais e a rota `help` (contrato `manual-navigation-ui` §1).
- [X] T017 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt`, implementar `helpTocItems` como extensão de `LazyListScope` (grupo → capítulo → seção), com grupos expandidos por padrão, seções recolhidas fora do capítulo atual, recuo, chave estável, item atual destacado e `semantics { selected = true }` (FR-2002, FR-2005, R-09).
- [X] T018 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt`, implementar `HelpTocPanel` reutilizando `helpTocItems`, com cabeçalho «Sumário», fechar (48 dp), rolagem própria e conjunto de expandidos em `rememberSaveable` (FR-2004, FR-2007, contrato §4).
- [X] T019 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`, substituir a lista plana por `helpTocItems`, manter pesquisa/FAQ/histórico/versão como cabeçalho/rodapé da mesma `LazyColumn` e trocar `onOpenTopic` para `(HelpDestination) -> Unit`; busca e FAQ continuam passando `blockId` (FR-2001–FR-2007, FR-2016, R-09).
- [X] T020 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, adicionar a ação de sumário no topo e o painel `HelpTocPanel`; ao selecionar seção do capítulo atual, rolar até ela; ao selecionar outro capítulo, chamar `onOpenTopic(HelpDestination(...))` e fechar o painel; capítulo aberto por tela mantém acesso ao índice, a outros capítulos/seções, ao início e a anterior/próximo (FR-2003–FR-2007, FR-2019).
- [X] T021 [US1] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, ligar `sectionId` na navegação da central e do capítulo; ao vir do índice, passar `HelpDestination(topicId = topicId, sectionId = sectionId)` e `from` conforme o contexto (compacta) (FR-2003, FR-2020).
- [X] T022 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt`, adicionar `selectedSectionId` em `rememberSaveable` e fazer o índice da lista-detalhe abrir a seção no painel direito; selecionar capítulo zera a seção (FR-2003, FR-2004, VII.5).
- [X] T023 [US1] Atualizar em `app/src/androidTest/java/br/com/diecastcollector/help/HelpAdaptiveTest.kt` e `app/src/test/java/br/com/diecastcollector/feature/help/HelpViewModelTest.kt` as chamadas de `HelpTopicContent`/`HelpTopicUiState.Ready` para as novas assinaturas, mantendo as mesmas asserções (V.4).
- [ ] T024 [US1] Rodar `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests '*HelpTocModelTest*' --tests '*HelpNavigationTest*'` e `connectedDebugAndroidTest --tests '*HelpTocTest*'`, incluindo a asserção de que selecionar uma seção entrega `sectionId` (e não `blockId`); corrigir a implementação, nunca o teste (FR-2001–FR-2008).

**Checkpoint**: US1 funcional e testável isoladamente — sumário, hierarquia, salto e destaque.

---

## Phase 4: User Story 2 — Consultar a ajuda da tela e voltar exatamente para ela (Priority: P1)

**Goal**: a ajuda contextual existente continua abrindo o capítulo correto, ganha o sumário e os
controles, e o fechamento volta à tela de origem mesmo após navegar por outros capítulos.

**Independent Test**: percorrer telas com «?», abrir cada capítulo, navegar pelo sumário e por
próximo, fechar a ajuda e conferir a tela de origem com dados/rolagem preservados; comparar o mapa
tela → capítulo com o baseline.

### Tests for User Story 2

- [ ] T025 [P] [US2] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpContextualReturnTest.kt`, testar: botão «?» abre o mesmo capítulo do baseline; sumário e controles disponíveis; após salto de capítulo e «Próximo», a seta «Voltar» leva à tela de origem com o estado preservado (FR-2017–FR-2022, SC-2006, SC-2007).
- [ ] T026 [P] [US2] Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt`, manter a verificação de cobertura e acrescentar asserção de que `HelpResolver`/metadados `tela`/`cobre` não mudaram, sem criar segunda associação (FR-2017, FR-2018, FR-2024).

### Implementation for User Story 2

- [X] T027 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpViewModel.kt`, ler `RouteArgs.FROM` no `HelpTopicViewModel`, expor `fromRoute` em `HelpTopicUiState.Ready` e calcular anterior/próximo a partir da ordem do manifest (FR-2015, FR-2020).
- [X] T028 [US2] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, preservar `from` em toda troca de capítulo (sumário, anterior, próximo, seção) e substituir o capítulo atual com `popUpTo(HelpTopic.route) { inclusive = true }` + `launchSingleTop`; nenhuma troca empilha capítulos nem duplica a gravação (R-02, FR-2012, FR-2015, FR-2020).
- [X] T029 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`, trocar o rótulo «Voltar ao índice» pelo rótulo real «Voltar» nas setas do capítulo e da central, e usar «Tentar novamente» no botão de erro; adicionar `help_back` e `help_retry` em `app/src/main/res/values/strings.xml`, garantir que as setas usem `popBackStack()` e manter `contentDescription` de 48 dp. Atualizar as asserções para «Voltar» em `app/src/androidTest/java/br/com/diecastcollector/help/HelpContextualTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpSearchTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpHubTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpQuickHelpTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/help/HelpAccessibilityTest.kt` (seta da central); nenhuma asserção é afrouxada (FR-2015, contrato §7).
- [X] T030 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt` e `HelpTopicScreen.kt`, distinguir o retorno à central do retorno à origem: capítulo aberto pela central volta à central; aberto por tela volta à tela; nenhuma heurística por nome (FR-2021–FR-2023).
- [ ] T031 [US2] Rodar `./gradlew :app:connectedDebugAndroidTest --tests '*HelpContextualTest*' --tests '*HelpContextualReturnTest*'` e a verificação de cobertura; comparar a lista de destinos com o baseline da spec 012 (FR-2024, SC-2006).

**Checkpoint**: ajuda contextual preservada e retorno à origem comprovado; US1 continua funcionando.

---

## Phase 5: User Story 3 — Avançar, retroceder, voltar ao início e saber onde está (Priority: P2)

**Goal**: controles fixos de anterior/próximo/início, posição e progresso, sem rolar até o fim do
capítulo e sem perder o retorno à origem.

**Independent Test**: abrir o primeiro capítulo, avançar dois, retroceder um, voltar ao início e
conferir posição/progresso em cada passo; repetir no primeiro e no último capítulo.

### Tests for User Story 3

- [X] T032 [P] [US3] Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpNavigationTest.kt`, cobrir bordas de anterior/próximo, cálculo de posição, percentual (1/35 = 3%, 35/35 = 100%), total 0 e ordem editorial (FR-2009–FR-2014, SC-2004, SC-2005).
- [ ] T033 [P] [US3] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpSequentialTest.kt`, testar a barra inferior: «Anterior» desabilitado no primeiro, «Próximo» desabilitado no último, troca de capítulo, link do fim do capítulo, «Início» em 1 toque e toque duplo em «Próximo»/«Início» sem empilhar capítulos (FR-2009–FR-2014, FR-2010, FR-2012, SC-2003, SC-2004).

### Implementation for User Story 3

- [X] T034 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpViewModel.kt`, acrescentar a `Ready` `previousTopicId`, `nextTopicId`, `chapterPosition`, `totalChapters` e `manifest`; calcular a posição na ordem do manifest e manter `nextTopicId` nulo no último (FR-2009, FR-2013, R-06).
- [X] T035 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, implementar a barra inferior fixa com «Início», «Anterior» e «Próximo» (alvos ≥ 48 dp, rótulo visível, estados desabilitados) e remover o link duplicado «Próximo capítulo» do fim do texto (FR-2009–FR-2011, FR-2035).
- [X] T036 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, adicionar a faixa de posição (grupo, «Capítulo N de T · P%», seção atual ou «Introdução») e `LinearProgressIndicator` dentro do `Scaffold`, com padding que impede sobreposição (FR-2013, FR-2014, FR-2033).
- [X] T037 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, ligar `LazyListState` à lista tipada (`HelpChapterItems`) para atualizar a seção atual e rolar até `sectionId`/`blockId` com a precedência do contrato (`blockId` > `sectionId` > início) (FR-2003, FR-2013, R-04).
- [X] T038 [US3] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, implementar «Início»: `popBackStack(Destination.Help.route, inclusive = false)` quando a central existe; senão navegar para `Help.routeFor(from)` com `popUpTo(HelpTopic.route) { inclusive = true }` (R-08, clarificação Q1, FR-2011).
- [X] T039 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt`, fazer «Início» limpar a seleção do painel e os controles anterior/próximo trocarem o tópico selecionado sem sair da central (FR-2009–FR-2011, VII.5).
- [ ] T040 [US3] Rodar `./gradlew :app:testDebugUnitTest --tests '*HelpNavigationTest*'` e `./gradlew :app:connectedDebugAndroidTest --tests '*HelpSequentialTest*'`; corrigir a implementação até os controles e a posição passarem (SC-2003–SC-2005).

**Checkpoint**: navegação sequencial, início, posição e progresso funcionam; US1/US2 continuam verdes.

---

## Phase 6: User Story 5 — Navegar bem em qualquer tela, tema e tamanho de fonte (Priority: P2)

**Goal**: sumário, faixa e controles adaptados à classe de janela, tema e fonte, sem sobreposição
ou conteúdo inalcançável.

**Independent Test**: abrir o capítulo em 360×640, 700×900 e 900×800, retrato/paisagem, tema
claro/escuro, fonte 100%/200%, percorrendo sumário, seções e barra inferior.

### Tests for User Story 5

- [ ] T041 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpResponsiveTocTest.kt`, testar gaveta na compacta e painel lateral sob demanda na média/expandida **no leitor**, ausência de sobreposição, fechamento por `BackHandler` e confirmação de que a central mantém a lista-detalhe existente (FR-2031–FR-2033, SC-2010).
- [ ] T042 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpAccessibilityTest.kt`, estender para anunciar expandido/recolhido, capítulo/seção atual, estado desabilitado dos controles e `ProgressBarRangeInfo` (FR-2035, SC-2010).
- [ ] T043 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpAdaptiveTest.kt`, cobrir fonte 200% e tema escuro com a nova faixa/barra, sem texto fora da janela e sem rolagem horizontal (FR-2034–FR-2036, VII.10).

### Implementation for User Story 5

- [X] T044 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, implementar a escolha por classe de janela **no leitor**: `ModalNavigationDrawer` na compacta e `Row` com painel lateral fechável na média/expandida; o painel não fica permanente nem cobre o capítulo; a central mantém a lista-detalhe existente (R-03, FR-2031–FR-2032, clarificação Q5).
- [X] T045 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt`, ajustar largura do painel (`min 300 dp`, `max 400 dp`), recuos, quebra de títulos longos e alvos de 48 dp para grupos, capítulos e seções (FR-2032, FR-2035, FR-2036).
- [X] T046 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, garantir que a barra inferior cresce com a fonte, que a faixa quebra em duas linhas e que nenhum conteúdo fica sob insets/dobra (FR-2033, FR-2036, VII.8).
- [ ] T047 [US5] Rodar `./gradlew :app:connectedDebugAndroidTest --tests '*HelpResponsiveTocTest*' --tests '*HelpAccessibilityTest*' --tests '*HelpAdaptiveTest*'`; corrigir layout/semântica até passar (SC-2010).

**Checkpoint**: adaptação por classe de janela, tema e fonte comprovada.

---

## Phase 7: User Story 4 — Retomar a leitura no ponto em que parou (Priority: P3)

**Goal**: a central oferece «Continuar leitura» no capítulo e seção salvos, sobrevive ao
encerramento do processo e cai em destino seguro se a posição ficar inválida.

**Independent Test**: abrir um capítulo, parar em uma seção, sair, encerrar o processo, reabrir a
central, continuar e conferir a seção; simular posição inválida e conferir o fallback.

### Tests for User Story 4

- [ ] T048 [P] [US4] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpLastPositionTest.kt`, testar gravação ao abrir/rolar, recriação da activity, retomada na seção com `sectionId` (não `blockId`), abertura pela lista de 5, **leitura em duas colunas no painel da central**, toque duplo sem duplicar a posição e limpeza com confirmação (FR-2025, FR-2028–FR-2029, SC-2008).
- [X] T049 [P] [US4] Em `app/src/test/java/br/com/diecastcollector/feature/help/ManualHistoryStoreTest.kt`, estender para posição inválida (tópico/seção removidos), JSON corrompido e limpeza que apaga lista + posição (FR-2028, SC-2008).

### Implementation for User Story 4

- [X] T050 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpHistoryViewModel.kt`, expor `lastPosition` e `recordPosition(topicId,sectionId)`; `refresh()` lê histórico e posição; `clear()` continua apagando os dois (FR-2025–FR-2029).
- [X] T051 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` e `HelpCenterScreen.kt`, extrair a gravação para um callback compartilhado usado pelo leitor e pelo painel da lista-detalhe; gravar a posição ao abrir o capítulo e quando a seção visível mudar, com atraso de 300–400 ms cancelável; não gravar a cada quadro (FR-2025, FR-2030, NFR-2003, R-05).
- [X] T052 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`, unificar «Continuar leitura» na seção «Continuar de onde parei» como primeiro item, mostrando capítulo/seção e abrindo `HelpDestination(topicId = topicId, sectionId = sectionId)`; excluir esse tópico da lista de recentes, ocultar quando o tópico não existe e cair no início quando só a seção não existe (FR-2026–FR-2028).
- [X] T053 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt`, garantir que a central recarregue `lastPosition` ao voltar de um capítulo e que a limpeza atualize a ação imediatamente (FR-2026, FR-2029).
- [ ] T054 [US4] Rodar `./gradlew :app:testDebugUnitTest --tests '*ManualHistoryStoreTest*'` e `./gradlew :app:connectedDebugAndroidTest --tests '*HelpLastPositionTest*'`; corrigir até retomada e limpeza passarem (SC-2008).

**Checkpoint**: retomada durável e segura; todas as histórias funcionam juntas.

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: fechar documentação, desempenho, conteúdo e regressão.

- [X] T055 [P] Atualizar `specs/013-manual-navegacao-inteligente/contracts/manual-navigation-ui.md` e `contracts/toc-package.md` se a implementação revelar um detalhe de assinatura/rota diferente do planejado, mantendo os mesmos requisitos (G3 documentação viva).
- [X] T056 [P] Revisar `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` para remover nomes obsoletos (`onBackToIndex`), garantir que o link final e a barra inferior chamem a mesma ação e que nenhum texto do manual esteja no código (FR-2037, II.5).
- [ ] T057 Medir abertura do sumário, troca de capítulo e salto de seção em aparelho/emulador; registrar data, aparelho, mediana/p90 e comparação com ≤ 300 ms em `specs/013-manual-navegacao-inteligente/quickstart.md` (NFR-2001, SC-2011).
- [X] T058 Medir `app/build/generated/manual/assets/manual/manifest.json` (≤ 400 KB) e `app/build/outputs/apk/debug/app-debug.apk` antes/depois; registrar que não há figura nova nem dependência nova (NFR-2002, R.13).
- [X] T059 Comparar o SHA-256 de `docs/manual/MANUAL_USUARIO_COMPLETO.md` com o baseline de T001 e verificar que nenhum capítulo/seção/figura saiu do pacote (SC-2009, FR-2037).
- [ ] T060 Rodar a regressão completa (`:tools:manualgen:test`, `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`, `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:verifyManualHelp`, `:app:lintDebug`), comparar com o baseline de T001 e registrar falhas pré-existentes idênticas em `specs/013-manual-navegacao-inteligente/quickstart.md`; nenhum teste é removido, ignorado ou afrouxado (V.4, FR-2040, SC-2012).
- [X] T061 Revisar `git diff` e confirmar que não há alteração em esquema Room, migração, permissões, `AndroidManifest.xml`, `applicationId`, `versionName`/`versionCode`, `bottomTabs`, telas de negócio, `screens`/`covers`/`relation` do manifest ou texto do manual (FR-2038, SC-2012).
- [ ] T062 Executar o roteiro do `quickstart.md` nas classes compacta, média e expandida, retrato/paisagem, tema claro/escuro, fonte 100%/200% e TalkBack/D-pad, incluindo o `force-stop` e a reabertura do item «Retomada após processo encerrado»; registrar evidências e limitações (FR-2027, SC-2010, VII.14).
- [ ] T063 Atualizar `specs/013-manual-navegacao-inteligente/checklists/requirements.md` e o estado da spec para refletir a implementação, sem marcar concluído o que não tiver evidência (V.1, G6).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001)**: começa imediatamente.
- **Foundational (T002–T013)**: depende de T001; **bloqueia todas as histórias**.
- **US1 (T014–T024)**: depende da fase 2. É o MVP.
- **US2 (T025–T031)**: depende da fase 2 e das rotas/painel de US1 (T016–T021); pode começar depois de US1.
- **US3 (T032–T040)**: depende da fase 2 e de US1 (T016, T020, T008); pode começar em paralelo com US2 se as alterações de `AppNavHost` forem coordenadas.
- **US5 (T041–T047)**: depende de US1 (T017–T020) e US3 (T035–T036).
- **US4 (T048–T054)**: depende da fase 2 (T010), de US1 (T016/T020) e de US3 (T034/T037) para registrar a seção visível.
- **Polish (T055–T063)**: depende de todas as histórias desejadas.

### User Story Dependencies

| História | Depende de | Entrega independente |
|---|---|---|
| US1 | Foundational | sumário + salto para capítulo/seção |
| US2 | US1 (rotas/painel) | ajuda contextual + retorno à origem |
| US3 | Foundational + US1 (rota) | anterior/próximo/início + posição/progresso |
| US5 | US1 + US3 | adaptação por janela/tema/fonte |
| US4 | Foundational + US1 + US3 | retomada durável |

### Within Each User Story

- Testes primeiro; implementação depois; rodar o teste da história e corrigir a causa.
- Modelos/regras antes da UI.
- UI antes da integração de navegação.
- Regressão da história antes de avançar.

### Parallel Opportunities

- **Foundational**: T002/T003 (gerador + teste) podem ser feitos juntos; T004/T005 (modelos + teste), T006/T007 (regras + teste), T008/T009 (itens + teste), T010/T011 (store + teste) e T012/T013 (rótulos/tags) são pares independentes — desde que cada par não edite o mesmo arquivo ao mesmo tempo.
- **US1**: T014 e T015 (testes em arquivos distintos) em paralelo; T017/T018 (`HelpToc.kt`) são sequenciais entre si; T019 (`HelpHubScreen`), T020 (`HelpTopicScreen`) e T022 (`HelpCenterScreen`) podem ser paralelos depois de T017.
- **US2**: T025 e T026 em paralelo; T027/T028/T029/T030 são sequenciais em `HelpViewModel`/`AppNavHost`/`HelpTopicScreen`/`HelpCenterScreen`.
- **US3**: T032 e T033 em paralelo; T034 antes de T035–T037; T038/T039 podem ser paralelos a T035/T036 por arquivos distintos.
- **US5**: T041–T043 em paralelo; T044–T046 sequenciais em `HelpTopicScreen` e `HelpToc`.
- **US4**: T048 e T049 em paralelo; T050 antes de T051/T052/T053; T051/T052 podem ser paralelos (arquivos distintos).
- **Polish**: T055/T056 em paralelo; T057–T059 podem ser medidos em paralelo com T060 depois da implementação.

---

## Parallel Example: User Story 1

```bash
# Depois de Foundational, escrever os testes em paralelo:
Task: "Em app/src/androidTest/java/br/com/diecastcollector/help/HelpTocTest.kt ..."
Task: "Em app/src/test/java/br/com/diecastcollector/feature/help/HelpTocModelTest.kt ..."

# Depois de HelpToc.kt (T017/T018), implementar as três superfícies em paralelo:
Task: "Em app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt ..."
Task: "Em app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt ..."
Task: "Em app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt ..."
```

---

## Implementation Strategy

### MVP First (User Story 1)

1. T001 Setup.
2. T002–T013 Foundational (manifest, modelos, regras, posição, strings).
3. T014–T024 US1.
4. **Parar e validar**: sumário completo, salto para capítulo/seção, destaque, sem regressão de
   busca/FAQ/ajuda contextual.
5. Demonstrar o MVP antes de avançar.

### Incremental Delivery

1. Foundational + US1 → sumário e acesso direto (MVP).
2. US2 → ajuda contextual e retorno à origem.
3. US3 → controles fixos, posição, progresso e início.
4. US5 → adaptação por classe de janela, tema e fonte.
5. US4 → retomada da última posição.
6. Polish → medições, regressão, conteúdo e evidências.

Cada incremento mantém as histórias anteriores verdes; nenhum requisito de conteúdo, banco,
permissão ou tela de negócio é alterado.

---

## Notes

- `[P]` = arquivos diferentes, sem dependência pendente; não marcar dois comandos no mesmo arquivo.
- `[USn]` mapeia a tarefa à história da `spec.md`.
- Tarefas de teste descrevem o comportamento esperado; a implementação não pode afrouxar asserções.
- O hash da fonte do manual é a prova de que nenhum texto foi alterado (T001/T059).
- Nenhuma tarefa cria dependência, tabela, migração, permissão, aba ou rota de negócio.
