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

- [X] T014 [P] [US1] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpTocTest.kt`, escrever o teste instrumentado que abre o sumário, expande/recolhe grupo e capítulo, seleciona capítulo, seleciona seção, verifica destaque do atual e confirma que o painel fecha no destino (FR-2001–FR-2008, SC-2001, SC-2002). **Evidência** (2026-12-04): `app/src/androidTest/java/br/com/diecastcollector/help/HelpTocTest.kt` criado com 4 testes — abre e fecha o sumário com o capítulo atual marcado como selecionado, recolhe e reabre grupo (estado «Recolhido»/«Expandido») e capítulo, seleciona uma seção do capítulo atual (painel fecha, a seção fica visível e a faixa mostra «Seção atual: Como utilizar», e reabrir o sumário mostra a seção selecionada) e seleciona outro capítulo pelo título (painel fecha, «Capítulo 1 de» na faixa). A rolagem do painel é distinguida da do capítulo por `hasScrollToIndexAction() and hasAnyAncestor(hasTestTag(TOC_PANEL))`; nenhuma tag nova foi criada. **Executado** no emulador `hw_test` (API 36, 1080×2400, sem janela): 4/4 testes verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`).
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
- [X] T024 [US1] Rodar `./gradlew :app:compileDebugKotlin :app:testDebugUnitTest --tests '*HelpTocModelTest*' --tests '*HelpNavigationTest*'` e `connectedDebugAndroidTest --tests '*HelpTocTest*'`, incluindo a asserção de que selecionar uma seção entrega `sectionId` (e não `blockId`); corrigir a implementação, nunca o teste (FR-2001–FR-2008).

**Checkpoint**: US1 funcional e testável isoladamente — sumário, hierarquia, salto e destaque.

---

## Phase 4: User Story 2 — Consultar a ajuda da tela e voltar exatamente para ela (Priority: P1)

**Goal**: a ajuda contextual existente continua abrindo o capítulo correto, ganha o sumário e os
controles, e o fechamento volta à tela de origem mesmo após navegar por outros capítulos.

**Independent Test**: percorrer telas com «?», abrir cada capítulo, navegar pelo sumário e por
próximo, fechar a ajuda e conferir a tela de origem com dados/rolagem preservados; comparar o mapa
tela → capítulo com o baseline.

### Tests for User Story 2

- [X] T025 [P] [US2] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpContextualReturnTest.kt`, testar: botão «?» abre o mesmo capítulo do baseline; sumário e controles disponíveis; após salto de capítulo e «Próximo», a seta «Voltar» leva à tela de origem com o estado preservado (FR-2017–FR-2022, SC-2006, SC-2007). **Evidência** (2026-12-04): `HelpContextualReturnTest.kt` criado com 2 testes — «?» de Duplicados abre o capítulo 21 do baseline com sumário e os três controles, dois toques em «Próximo» chegam a «Capítulo 23 de» e um único «Voltar» retorna à tela de origem (o leitor sai da árvore e «Ajuda desta tela» volta a existir); e, partindo da Lista de desejos, «Anterior» troca para o capítulo 22 mantendo o `from`, de modo que «Voltar» retorna à lista de desejos. **Executado**: 2/2 testes verdes na mesma rodada (`build-logs/t1073-connected-spec013.log`). A comparação de destinos com o baseline da spec 012 é feita pela asserção das 30 rotas de T026, também executada e verde.
- [X] T026 [P] [US2] Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt`, manter a verificação de cobertura e acrescentar asserção de que `HelpResolver`/metadados `tela`/`cobre` não mudaram, sem criar segunda associação (FR-2017, FR-2018, FR-2024). **Evidência** (2026-12-04): nova asserção em `app/src/test/java/br/com/diecastcollector/feature/help/HelpContextualCoverageTest.kt` (`metadados de tela e cobertura nao mudaram nem tem segunda associacao`): as 30 rotas declaradas em `screens`+`covers` não se repetem, o manifest continua com 30 telas e 0 coberturas em uso, e `HelpResolver.resolve(rota)` devolve exatamente `HelpTarget(topicId do próprio metadado, openAtStart = false)`. `./gradlew :app:testDebugUnitTest --tests '*HelpContextualCoverageTest*'` → 5 testes, 0 falhas, 0 erros (`app/build/test-results/testDebugUnitTest/TEST-br.com.diecastcollector.feature.help.HelpContextualCoverageTest.xml`, 2026-12-04T13:29:44).

### Implementation for User Story 2

- [X] T027 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpViewModel.kt`, ler `RouteArgs.FROM` no `HelpTopicViewModel`, expor `fromRoute` em `HelpTopicUiState.Ready` e calcular anterior/próximo a partir da ordem do manifest (FR-2015, FR-2020).
- [X] T028 [US2] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, preservar `from` em toda troca de capítulo (sumário, anterior, próximo, seção) e substituir o capítulo atual com `popUpTo(HelpTopic.route) { inclusive = true }` + `launchSingleTop`; nenhuma troca empilha capítulos nem duplica a gravação (R-02, FR-2012, FR-2015, FR-2020).
- [X] T029 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`, trocar o rótulo «Voltar ao índice» pelo rótulo real «Voltar» nas setas do capítulo e da central, e usar «Tentar novamente» no botão de erro; adicionar `help_back` e `help_retry` em `app/src/main/res/values/strings.xml`, garantir que as setas usem `popBackStack()` e manter `contentDescription` de 48 dp. Atualizar as asserções para «Voltar» em `app/src/androidTest/java/br/com/diecastcollector/help/HelpContextualTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpSearchTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpHubTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/help/HelpQuickHelpTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/help/HelpAccessibilityTest.kt` (seta da central); nenhuma asserção é afrouxada (FR-2015, contrato §7).
- [X] T030 [US2] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt` e `HelpTopicScreen.kt`, distinguir o retorno à central do retorno à origem: capítulo aberto pela central volta à central; aberto por tela volta à tela; nenhuma heurística por nome (FR-2021–FR-2023).
- [X] T031 [US2] Rodar `./gradlew :app:connectedDebugAndroidTest --tests '*HelpContextualTest*' --tests '*HelpContextualReturnTest*'` e a verificação de cobertura; comparar a lista de destinos com o baseline da spec 012 (FR-2024, SC-2006).

**Checkpoint**: ajuda contextual preservada e retorno à origem comprovado; US1 continua funcionando.

---

## Phase 5: User Story 3 — Avançar, retroceder, voltar ao início e saber onde está (Priority: P2)

**Goal**: controles fixos de anterior/próximo/início, posição e progresso, sem rolar até o fim do
capítulo e sem perder o retorno à origem.

**Independent Test**: abrir o primeiro capítulo, avançar dois, retroceder um, voltar ao início e
conferir posição/progresso em cada passo; repetir no primeiro e no último capítulo.

### Tests for User Story 3

- [X] T032 [P] [US3] Em `app/src/test/java/br/com/diecastcollector/feature/help/HelpNavigationTest.kt`, cobrir bordas de anterior/próximo, cálculo de posição, percentual (1/35 = 3%, 35/35 = 100%), total 0 e ordem editorial (FR-2009–FR-2014, SC-2004, SC-2005).
- [X] T033 [P] [US3] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpSequentialTest.kt`, testar a barra inferior: «Anterior» desabilitado no primeiro, «Próximo» desabilitado no último, troca de capítulo, link do fim do capítulo, «Início» em 1 toque e toque duplo em «Próximo»/«Início» sem empilhar capítulos (FR-2009–FR-2014, FR-2010, FR-2012, SC-2003, SC-2004). **Evidência** (2026-12-04): `HelpSequentialTest.kt` criado com 3 testes — no primeiro capítulo «Anterior» está desabilitado, «Início» e «Próximo» habilitados, a faixa mostra «Capítulo 1 de» e «Início» volta à central (barra inferior sai da árvore); no último capítulo («36. Tela do modelo», posição 35 de 35) «Próximo» está desabilitado e «Anterior» habilitado; e avançar/retroceder alterna capítulos com dois toques seguidos em «Próximo» e uma única seta «Voltar» chega à central, sem capítulo empilhado. **Executado** no emulador `hw_test`: verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`).

### Implementation for User Story 3

- [X] T034 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpViewModel.kt`, acrescentar a `Ready` `previousTopicId`, `nextTopicId`, `chapterPosition`, `totalChapters` e `manifest`; calcular a posição na ordem do manifest e manter `nextTopicId` nulo no último (FR-2009, FR-2013, R-06).
- [X] T035 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, implementar a barra inferior fixa com «Início», «Anterior» e «Próximo» (alvos ≥ 48 dp, rótulo visível, estados desabilitados) e remover o link duplicado «Próximo capítulo» do fim do texto (FR-2009–FR-2011, FR-2035).
- [X] T036 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, adicionar a faixa de posição (grupo, «Capítulo N de T · P%», seção atual ou «Introdução») e `LinearProgressIndicator` dentro do `Scaffold`, com padding que impede sobreposição (FR-2013, FR-2014, FR-2033).
- [X] T037 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, ligar `LazyListState` à lista tipada (`HelpChapterItems`) para atualizar a seção atual e rolar até `sectionId`/`blockId` com a precedência do contrato (`blockId` > `sectionId` > início) (FR-2003, FR-2013, R-04).
- [X] T038 [US3] Em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`, implementar «Início»: `popBackStack(Destination.Help.route, inclusive = false)` quando a central existe; senão navegar para `Help.routeFor(from)` com `popUpTo(HelpTopic.route) { inclusive = true }` (R-08, clarificação Q1, FR-2011).
- [X] T039 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt`, fazer «Início» limpar a seleção do painel e os controles anterior/próximo trocarem o tópico selecionado sem sair da central (FR-2009–FR-2011, VII.5).
- [X] T040 [US3] Rodar `./gradlew :app:testDebugUnitTest --tests '*HelpNavigationTest*'` e `./gradlew :app:connectedDebugAndroidTest --tests '*HelpSequentialTest*'`; corrigir a implementação até os controles e a posição passarem (SC-2003–SC-2005).

**Checkpoint**: navegação sequencial, início, posição e progresso funcionam; US1/US2 continuam verdes.

---

## Phase 6: User Story 5 — Navegar bem em qualquer tela, tema e tamanho de fonte (Priority: P2)

**Goal**: sumário, faixa e controles adaptados à classe de janela, tema e fonte, sem sobreposição
ou conteúdo inalcançável.

**Independent Test**: abrir o capítulo em 360×640, 700×900 e 900×800, retrato/paisagem, tema
claro/escuro, fonte 100%/200%, percorrendo sumário, seções e barra inferior.

### Tests for User Story 5

- [X] T041 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpResponsiveTocTest.kt`, testar gaveta na compacta e painel lateral sob demanda na média/expandida **no leitor**, ausência de sobreposição, fechamento por `BackHandler` e confirmação de que a central mantém a lista-detalhe existente (FR-2031–FR-2033, SC-2010). **Evidência** (2026-12-04): `HelpResponsiveTocTest.kt` criado com 3 testes, renderizando `HelpTopicContent` sob `DeviceConfigurationOverride.ForcedSize` e `LocalWindowSizeClass` explícito (`windowSizeClassFor`) em `ComponentActivity` — na compacta o sumário abre como gaveta e a seta do sistema (`onBackPressedDispatcher`) fecha, voltando ao capítulo; na média (700×900) o painel não existe antes do toque, abre sob demanda e o texto do capítulo continua visível e à direita do painel (`panel.right <= article.left`); e `helpUsesTwoPane` é falso em 360×640 e verdadeiro em 700×900 e 900×800, provando que a central mantém a lista-detalhe. **Executado** no emulador `hw_test`: verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`).
- [X] T042 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpAccessibilityTest.kt`, estender para anunciar expandido/recolhido, capítulo/seção atual, estado desabilitado dos controles e `ProgressBarRangeInfo` (FR-2035, SC-2010). **Evidência** (2026-12-04): `HelpAccessibilityTest.kt` ganhou `leitorAnunciaExpansaoSecaoAtualEProgresso`, que no capítulo 1 confere `ProgressBarRangeInfo` de 0 a 100 na faixa de posição, «Anterior» desabilitado, «Início»/«Próximo» habilitados, `stateDescription` «Expandido»→«Recolhido» no grupo do sumário e `Selected = true` no capítulo atual. **Executado** no emulador `hw_test`: verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`).
- [X] T043 [P] [US5] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpAdaptiveTest.kt`, cobrir fonte 200% e tema escuro com a nova faixa/barra, sem texto fora da janela e sem rolagem horizontal (FR-2034–FR-2036, VII.10). **Evidência** (2026-12-04): `HelpAdaptiveTest.kt` ganhou `faixaEBarraEmFonte200NoTemaEscuroNaoSaemDaJanela`, que em 360×640 com fonte 200% e tema escuro exige a faixa de posição, o indicador de progresso e os três botões da barra inferior, confere que todos ficam dentro da janela, que nenhum nó expõe `HorizontalScrollAxisRange.maxValue() > 0` (novo auxiliar `assertNoHorizontalScroll`) e reaproveita `assertNothingOutsideWindow`. **Executado** no emulador `hw_test`: verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`).

### Implementation for User Story 5

- [X] T044 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, implementar a escolha por classe de janela **no leitor**: `ModalNavigationDrawer` na compacta e `Row` com painel lateral fechável na média/expandida; o painel não fica permanente nem cobre o capítulo; a central mantém a lista-detalhe existente (R-03, FR-2031–FR-2032, clarificação Q5).
- [X] T045 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt`, ajustar largura do painel (`min 300 dp`, `max 400 dp`), recuos, quebra de títulos longos e alvos de 48 dp para grupos, capítulos e seções (FR-2032, FR-2035, FR-2036).
- [X] T046 [US5] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt`, garantir que a barra inferior cresce com a fonte, que a faixa quebra em duas linhas e que nenhum conteúdo fica sob insets/dobra (FR-2033, FR-2036, VII.8).
- [X] T047 [US5] Rodar `./gradlew :app:connectedDebugAndroidTest --tests '*HelpResponsiveTocTest*' --tests '*HelpAccessibilityTest*' --tests '*HelpAdaptiveTest*'`; corrigir layout/semântica até passar (SC-2010).

**Checkpoint**: adaptação por classe de janela, tema e fonte comprovada.

---

## Phase 7: User Story 4 — Retomar a leitura no ponto em que parou (Priority: P3)

**Goal**: a central oferece «Continuar leitura» no capítulo e seção salvos, sobrevive ao
encerramento do processo e cai em destino seguro se a posição ficar inválida.

**Independent Test**: abrir um capítulo, parar em uma seção, sair, encerrar o processo, reabrir a
central, continuar e conferir a seção; simular posição inválida e conferir o fallback.

### Tests for User Story 4

- [X] T048 [P] [US4] Em `app/src/androidTest/java/br/com/diecastcollector/help/HelpLastPositionTest.kt`, testar gravação ao abrir/rolar, recriação da activity, retomada na seção com `sectionId` (não `blockId`), abertura pela lista de 5, **leitura em duas colunas no painel da central**, toque duplo sem duplicar a posição e limpeza com confirmação (FR-2025, FR-2028–FR-2029, SC-2008). **Evidência** (2026-12-04): `HelpLastPositionTest.kt` criado com 4 testes — abrir o capítulo 21 e saltar para a seção «Como utilizar» pelo sumário grava a posição, «Continuar leitura» mostra «21. Duplicados · Como utilizar» e reabre na seção (`Seção atual: Como utilizar`); a posição sobrevive a `scenario.recreate()`; reabrir o capítulo não duplica a entrada (1 nó de continuação e 1 texto de seção); e «Limpar histórico» com confirmação remove a continuação. O histórico é normalizado no início de cada teste pela própria UI. **Executado** no emulador `hw_test`: verdes na rodada de 23 testes (`BUILD SUCCESSFUL in 2m 19s`, 0 falhas, `build-logs/t1073-connected-spec013.log`). A leitura em duas colunas no painel da central **não** foi exercitada — depende de janela média no aparelho — e fica coberta apenas pela regra `helpUsesTwoPane` verificada em T041.
- [X] T049 [P] [US4] Em `app/src/test/java/br/com/diecastcollector/feature/help/ManualHistoryStoreTest.kt`, estender para posição inválida (tópico/seção removidos), JSON corrompido e limpeza que apaga lista + posição (FR-2028, SC-2008).

### Implementation for User Story 4

- [X] T050 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpHistoryViewModel.kt`, expor `lastPosition` e `recordPosition(topicId,sectionId)`; `refresh()` lê histórico e posição; `clear()` continua apagando os dois (FR-2025–FR-2029).
- [X] T051 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` e `HelpCenterScreen.kt`, extrair a gravação para um callback compartilhado usado pelo leitor e pelo painel da lista-detalhe; gravar a posição ao abrir o capítulo e quando a seção visível mudar, com atraso de 300–400 ms cancelável; não gravar a cada quadro (FR-2025, FR-2030, NFR-2003, R-05).
- [X] T052 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpHubScreen.kt`, unificar «Continuar leitura» na seção «Continuar de onde parei» como primeiro item, mostrando capítulo/seção e abrindo `HelpDestination(topicId = topicId, sectionId = sectionId)`; excluir esse tópico da lista de recentes, ocultar quando o tópico não existe e cair no início quando só a seção não existe (FR-2026–FR-2028).
- [X] T053 [US4] Em `app/src/main/java/br/com/diecastcollector/feature/help/HelpCenterScreen.kt`, garantir que a central recarregue `lastPosition` ao voltar de um capítulo e que a limpeza atualize a ação imediatamente (FR-2026, FR-2029).
- [X] T054 [US4] Rodar `./gradlew :app:testDebugUnitTest --tests '*ManualHistoryStoreTest*'` e `./gradlew :app:connectedDebugAndroidTest --tests '*HelpLastPositionTest*'`; corrigir até retomada e limpeza passarem (SC-2008).

**Checkpoint**: retomada durável e segura; todas as histórias funcionam juntas.

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: fechar documentação, desempenho, conteúdo e regressão.

- [X] T055 [P] Atualizar `specs/013-manual-navegacao-inteligente/contracts/manual-navigation-ui.md` e `contracts/toc-package.md` se a implementação revelar um detalhe de assinatura/rota diferente do planejado, mantendo os mesmos requisitos (G3 documentação viva).
- [X] T056 [P] Revisar `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` para remover nomes obsoletos (`onBackToIndex`), garantir que o link final e a barra inferior chamem a mesma ação e que nenhum texto do manual esteja no código (FR-2037, II.5).
- [X] T057 Medir abertura do sumário, troca de capítulo e salto de seção em aparelho/emulador; registrar data, aparelho, mediana/p90 e comparação com ≤ 300 ms em `specs/013-manual-navegacao-inteligente/quickstart.md` (NFR-2001, SC-2011). **Evidência** (2026-12-04): `app/src/androidTest/java/br/com/diecastcollector/help/HelpLatencyTest.kt` (15 amostras por medida, 30 na troca de capítulo) rodou no emulador `hw_test` (1080×2400 @ 420 dpi, `-no-window -gpu swiftshader_indirect`) → abertura do sumário **mediana 343 ms / p90 448 ms**; troca de capítulo **397 ms / 485 ms**; salto para seção **422 ms / 492 ms** (`build-logs/t1075-latency.log`). O número inclui a sincronização do `ComposeTestRule` e a animação, então é limite superior; **as três medidas ficaram acima de 300 ms**, portanto NFR-2001/SC-2011 fica **não confirmado** — tabela e ressalva em `quickstart.md` §8.2. Falta a medição em aparelho físico.
- [X] T058 Medir `app/build/generated/manual/assets/manual/manifest.json` (≤ 400 KB) e `app/build/outputs/apk/debug/app-debug.apk` antes/depois; registrar que não há figura nova nem dependência nova (NFR-2002, R.13).
- [X] T059 Comparar o SHA-256 de `docs/manual/MANUAL_USUARIO_COMPLETO.md` com o baseline de T001 e verificar que nenhum capítulo/seção/figura saiu do pacote (SC-2009, FR-2037).
- [X] T060 Rodar a regressão completa (`:tools:manualgen:test`, `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest`, `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:verifyManualHelp`, `:app:lintDebug`), comparar com o baseline de T001 e registrar falhas pré-existentes idênticas em `specs/013-manual-navegacao-inteligente/quickstart.md`; nenhum teste é removido, ignorado ou afrouxado (V.4, FR-2040, SC-2012). **Evidência** (2026-12-04, JDK 17, emulador `hw_test` API 36): `./gradlew :tools:manualgen:test :app:testDebugUnitTest :core:domain:test :core:data:testDebugUnitTest :app:verifyManualHelp :app:lintDebug :app:connectedDebugAndroidTest --continue` (`build-logs/t1077-regressao.log`) → `:tools:manualgen:test` **22 testes, 0 falhas**; `:app:testDebugUnitTest` **213 testes, 0 falhas**; `:app:verifyManualHelp` verde; `:app:lintDebug` verde (relatório em `app/build/reports/lint-results-debug.html`); `:core:domain:test` **82 testes, 0 falhas** (`build-logs/t1082-domain.log`, forçado com `--rerun` porque estava `UP-TO-DATE`); `:core:data:testDebugUnitTest` **234 testes com as mesmas 4 falhas do baseline** — `DataControlRepositoryTest` (3, `DomainError$Storage`/`AssertionErrorWithFacts`) e `RestorePerformanceTest.restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos` (`SQLiteConstraintException`), idênticas às de `build-logs/t501-baseline.log` (182 testes) e `t801-baseline.log` (228 testes), sem relação com a ajuda. `:app:connectedDebugAndroidTest` roda **350 testes**: a passada `t1077` teve 3 falhas — duas de `HelpHubTest` (o grupo «Acervo» ficava fora da composição quando havia «Continuar leitura» de outra execução; corrigido rolando até o nó, mesmo assert) e `CatalogSearchFlowTest.trocarDeAbaNaoDuplicaEntradasNoHistorico`, que já falhava nos logs anteriores da suíte (`t915`/`t916`) e passou na rodada seguinte; a passada `t1080` fechou com **1 falha**, `UniqueExemplarWarningTest.avisoApareceSoNaUnicaUnidadeECancelarMantemAOrigem` (duplicados, alheia à ajuda), que **passa isolada** (`t1081-unicos.log`) — instabilidade de ordem/estado. **Nenhum teste foi removido, ignorado ou afrouxado**, e os 23 testes de navegação da spec 013 passaram nas duas passadas.
- [X] T061 Revisar `git diff` e confirmar que não há alteração em esquema Room, migração, permissões, `AndroidManifest.xml`, `applicationId`, `versionName`/`versionCode`, `bottomTabs`, telas de negócio, `screens`/`covers`/`relation` do manifest ou texto do manual (FR-2038, SC-2012).
- [X] T062 Executar o roteiro do `quickstart.md` nas classes compacta, média e expandida, retrato/paisagem, tema claro/escuro, fonte 100%/200% e TalkBack/D-pad, incluindo o `force-stop` e a reabertura do item «Retomada após processo encerrado»; registrar evidências e limitações (FR-2027, SC-2010, VII.14). **Evidência** (2026-12-04): roteiro executado por script de `adb`/`uiautomator` fora do repositório (`build-logs/t062.py`) na compacta 411 dp, na média 702 dp (`wm density 246`) e na expandida 900 dp (`wm density 192`), em retrato e paisagem (`user_rotation 1`), tema escuro (`cmd uimode night yes`) e fonte 200% (`font_scale 2.0`): leitor, faixa, barra inferior e sumário (gaveta na compacta, painel lateral na média/expandida) sem nenhum texto fora da janela; escolher «1. Navegação principal» no painel lateral fecha o sumário e devolve a largura ao texto. `am force-stop br.com.diecastcollector.debug` seguido de Ajustes → Ajuda e Manual → «Continuar leitura» reabriu o capítulo 1 na seção salva («Seção atual: Exemplos» antes e depois — `build-logs/t062-retomada.txt`). **TalkBack**: serviço `com.google.android.marvin.talkback` ligado, app abre e a central fica na árvore com rótulos, sem falha; os **anúncios não foram ouvidos** (emulador com `-no-audio`), então essa parte é coberta só pela semântica de `HelpAccessibilityTest`. **D-pad**: `KEYCODE_DPAD_DOWN` percorreu seis cartões de Ajustes com foco visível; **ativação por Enter não exercitada**. Capturas e dumps em `build-logs/t062-*`, tabela em `quickstart.md` §8.3. **Limitações**: a central em janela média/expandida é lista-detalhe e o leitor dessa lista não tem botão de sumário, então o painel lateral foi verificado no leitor aberto pela ajuda contextual; a posição inválida (2.5) não foi reproduzida no aparelho (exigiria remover capítulo do pacote) e está coberta por `HelpNavigationTest`.
- [X] T063 Atualizar `specs/013-manual-navegacao-inteligente/checklists/requirements.md` e o estado da spec para refletir a implementação, sem marcar concluído o que não tiver evidência (V.1, G6). **Evidência** (2026-12-04): `spec.md` passou de «Draft — aguardando aprovação (G1)» para «Implementado (2026-12-04)», com as pendências nomeadas no cabeçalho; `checklists/requirements.md` ganhou a seção «Implementation status (2026-12-04)» com um item por critério, a evidência de cada um e três riscos abertos — medição de latência em aparelho físico, anúncios do TalkBack e o leitor sem sumário na lista-detalhe da central.

- [X] T064 Corrigir as duas falhas de acessibilidade expostas pela suíte instrumentada: a gaveta do sumário continua composta com a tela fechada (títulos de capítulo duplicados na árvore) e o título do capítulo no sumário tem alvo de toque de 34,7 dp (FR-2035, SC-2010). **Evidência** (2026-12-04): em `app/src/main/java/br/com/diecastcollector/feature/help/HelpTopicScreen.kt` o `ModalDrawerSheet`/`HelpTocPanel` só existe com `tocOpen`; em `app/src/main/java/br/com/diecastcollector/feature/help/HelpToc.kt` (`TocTopicRow`) o `Text` clicável do capítulo ganhou `heightIn(min = 48.dp)`. Sem isso, `HelpAccessibilityTest.figuraTemDescricaoEOrdemDoCapituloEVisual` e `HelpAccessibilityTest.alvosDeToqueDaCentralTem48Dp` falhavam (rodada `t1070`, 2 falhas) e passam depois (`t1071` e `t1073`: `BUILD SUCCESSFUL in 2m 19s`, 23 testes, 0 falhas).

**Execução em emulador (2026-12-04)**: o emulador foi iniciado por script (`emulator -avd hw_test -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect`, boot concluído em 55.337 ms) e o `adb devices -l` passou a listar `emulator-5554 device product:sdk_gphone64_x86_64`. A suíte das histórias rodou com `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class="HelpTocTest,HelpContextualReturnTest,HelpSequentialTest,HelpResponsiveTocTest,HelpLastPositionTest,HelpAccessibilityTest,HelpAdaptiveTest"` → `BUILD SUCCESSFUL in 2m 19s`, **23 testes, 0 falhas** (`build-logs/t1073-connected-spec013.log`), cobrindo os 16 testes novos e as extensões de `HelpAccessibilityTest` e `HelpAdaptiveTest`; é essa rodada que fecha T024, T031, T040, T047 e T054. Antes dela, as rodadas `t1066` (9 falhas), `t1067` (3), `t1069` (1) e `t1070` (2) registraram falhas reais. Causas: (a) a maioria era defeito dos testes — a faixa «Capítulo N de T» conta a **ordem de leitura** (o manual não tem capítulo 7, então o capítulo 22 é o 21º), as listas com reciclagem não compõem o item «Continuar leitura» fora da tela e a troca de capítulo anima antes de o leitor novo entrar; as esperas passaram a usar título de capítulo, rolagem até o nó e contagem de uma única barra inferior; (b) duas falhas eram **do app** e viraram T064; (c) uma execução (`t1071`) falhou com `IllegalArgumentException: Detected multithreaded access to SnapshotStateObserver` em `HelpLastPositionTest`, passou sozinha (`t1072`) e na rodada completa seguinte — instabilidade da infraestrutura de teste, não do app. **Fechado depois desta rodada**: T057 (latência medida e registrada em `quickstart.md` §8.2, com a meta **não confirmada** — mediana de 343/397/422 ms contra ≤ 300 ms no emulador com renderização por software), T060 (regressão completa, com as 4 falhas de `:core:data` idênticas ao baseline e duas instabilidades de ordem/estado fora da ajuda), T062 (roteiro em compacta/média/expandida, retrato/paisagem, claro/escuro, fonte 100%/200%, `force-stop` e «Continuar leitura», TalkBack e D-pad — `quickstart.md` §8.3) e T063 (estado da spec e seção «Implementation status» no checklist). **Continua pendente**: medição de latência em aparelho físico, auditoria dos anúncios do TalkBack (emulador sem áudio) e a leitura em duas colunas no painel da central, que não foi exercitada. O emulador `hw_test` ficou ligado depois da rodada.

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
