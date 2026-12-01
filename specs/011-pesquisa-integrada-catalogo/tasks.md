# Tasks: Pesquisa integrada ao Catálogo

**Input**: [`spec.md`](./spec.md) (Draft, FR-901–FR-937, NFR-901–NFR-906, SC-901–SC-916), [`plan.md`](./plan.md) (decisões D-01…D-11) e Constituição v1.3.0

**Pré-requisitos**: plano aprovado em 2026-12-01. Não há `research.md`, `contracts/` nem `data-model.md`: as decisões técnicas e o contrato de estado/consulta estão no próprio plano (§Decisões técnicas, §Contrato de dados e comportamento).

**Testes**: obrigatórios (V.1, V.2, V.4). Cada tarefa declara **Aceite** (critério verificável), **Teste** (como provar), **Janela** (classe de janela; «não se aplica» quando não há interface) e **Evidência** (preenchida só com a saída real dos comandos, na execução).

**Estado nesta fase**: documento apenas. Nenhum arquivo de produção foi alterado. As **Evidência** estão como «a registrar» e só podem ser trocadas pela saída real dos comandos.

**Numeração**: a partir de **T901**, para não colidir com as specs 001–010 (maior id existente: T824).

## Formato: `[ID] [P?] [Story] Descrição — arquivo`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US4, conforme `spec.md`
- **Janela**: C = compacta < 600 dp, M = média 600–839 dp, E = expandida ≥ 840 dp, F = fonte 200%, P = paisagem/altura reduzida
- Nenhuma tarefa altera esquema Room, migração, rota existente, `applicationId`, `app_name`, permissão ou dependência (FR-924)

**Scripts do Spec Kit**: `.specify/scripts/powershell/setup-tasks.ps1` não pôde ser executado (`pwsh` não está instalado neste ambiente), como já registrado no `plan.md`. Os dados derivados do estado real são: `FEATURE_DIR = specs/011-pesquisa-integrada-catalogo`, `AVAILABLE_DOCS = [plan.md, spec.md, checklists/requirements.md]`, template `.specify/templates/tasks-template.md`. `.specify/extensions.yml` não existe: não há hooks `before_tasks` nem `after_tasks` a despachar.

---

## Phase 1: Setup (base compartilhada)

**Propósito**: baseline medido e vocabulário pt-BR pronto antes de qualquer comportamento novo.

- [ ] T901 Confirmar o baseline antes de tocar em código: `git status --short`, `./gradlew :app:assembleDebug`, `:core:domain:test`, `:app:testDebugUnitTest`, `:core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'`, archiving each output. **Aceite**: build e suítes passam **antes** de qualquer alteração; falha pré-existente é registrada com nome do teste e motivo, nunca mascarada — em particular as 4 falhas ambientais de `:core:data:testDebugUnitTest` (`DataControlRepositoryTest` ×3 e `RestorePerformanceTest`) já registradas nas specs 007 e 010. `SearchRepositoryTest` e `SearchScreenTest` são o baseline da tela Busca que FR-922 manda preservar. **Teste**: saída dos comandos registrada em `docs/validacao.md` §22 e `git log --oneline -1` citado. **Janela**: build apenas. **Evidência**: a registrar.

- [ ] T902 [P] Acrescentar os 5 textos pt-BR novos em `app/src/main/res/values/strings.xml`, no bloco do Catálogo: `catalog_search_clear` («Limpar pesquisa»), `catalog_search_close` («Encerrar pesquisa»), `catalog_search_advanced` («Busca avançada»), `catalog_search_empty_title` («Nenhum item encontrado») e `catalog_search_empty_hint` («Ajuste o termo ou limpe a pesquisa.»). **Reutilizar sem reescrever**: `search_hint` (placeholder), `search_open` (lupa), `catalog_title`, `catalog_empty_title`, `catalog_empty_hint`, `catalog_open_exemplars`. **Aceite**: 5 chaves novas, nenhuma duplicada nem sinônimo de texto já existente (II.5, FR-926), nenhum texto literal em Composable; nenhuma chave removida ou renomeada. **Teste**: `./gradlew :app:lintDebug` sem `HardcodedText`; `grep -c 'name="catalog_search_'` = 5 e XML validado. **Janela**: C, F. **Evidência**: a registrar.

**Checkpoint**: baseline registrado e vocabulário disponível; nenhum comportamento alterado.

---

## Phase 2: Foundational (bloqueia todas as histórias)

**Propósito**: o estado de pesquisa, o pipeline reativo e os dublês de teste — tudo o que US1–US4 consomem.

**⚠️ CRÍTICO**: nenhuma história começa antes do checkpoint desta fase.

- [ ] T903 Estender `CatalogUiState` e o `CatalogViewModel` com o estado e o pipeline de busca em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogViewModel.kt`, conforme D-03/D-04/D-05: campos `query: String = ""` e `searchOpen: Boolean = false` **no fim da data class, com default**; `isEmpty` passa a exigir `query.isBlank()`; novo `noResults = !loading && variants.isEmpty() && query.isNotBlank()`; `SearchRepository` injetado como terceiro parâmetro do construtor; `variants = variantRepository.observeSummaries().shareIn(viewModelScope, WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)`; `matchingIds` com `debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }` (150 ms), `distinctUntilChanged`, `flatMapLatest` que devolve `flowOf(null)` para branco e `variants.map { searchRepository.variantIds(it, CATALOG_SEARCH_LIMIT).toSet() }.distinctUntilChanged()` para termo; `combine` de 5 fluxos filtrando `allVariants.filter { it.variantId in ids }`; ações `onOpenSearch()`, `onQueryChange(value)`, `onClearSearch()` (termo vazio, campo aberto), `onCloseSearch()` (termo vazio + `searchOpen = false`); `@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)`; `CATALOG_SEARCH_LIMIT = 20_000`. **Aceite**: nenhuma consulta com termo branco; limite de 20.000 documentado como proteção de consulta, não regra de negócio; nenhum `loading`/estado vazio intermediário por tecla (a lista anterior permanece até o novo conjunto); ordem do Catálogo preservada (não a ordem da FTS); uma única coleta de `observeSummaries()`; nenhum SQL, DAO, repositório ou esquema alterado (FR-923, FR-924); `SavedStateHandle` **não** usado (D-03). **Teste**: `./gradlew :app:compileDebugKotlin` e `:app:testDebugUnitTest` verdes. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T904 [P] Criar os dublês de teste da pesquisa em `app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogSearchFakes.kt`: `FakeVariantRepository` com `MutableStateFlow<List<VariantSummary>>` (emitir para simular inclusão/edição/exclusão), `FakeCarModelRepository` com `flowOf(emptyList())` e `FakeSearchRepository` com mapa `termo → ids`, contador de chamadas e registro dos termos recebidos. **Aceite**: os fakes implementam as interfaces de `core:domain` sem alterar as interfaces; o contador permite provar NFR-905 (chamadas por termo) e FR-936 (nenhuma chamada com branco); nenhum fake em código de produção. **Teste**: `./gradlew :app:compileDebugUnitTestKotlin`. **Janela**: não se aplica. **Evidência**: a registrar.

**Checkpoint**: estado e pipeline compilando, dublês prontos — US1 pode começar.

---

## Phase 3: US1 (P1) — Pesquisar sem sair do Catálogo, em tempo real 🎯 MVP

**Goal**: a lupa revela o campo na própria tela; a listagem filtra a partir do **primeiro caractere**, refina e amplia sem Enter; limpar restaura a lista, encerrar volta ao cabeçalho normal.

**Independent Test**: abrir o Catálogo, tocar na lupa, digitar `t` e conferir a lista já filtrada; digitar `tw`/`twin` e conferir o refino; apagar e conferir a ampliação; limpar e conferir a lista completa com o campo aberto; encerrar e conferir o título de volta; conferir que nenhuma navegação para `catalog/search` aconteceu.

- [ ] T905 [P] [US1] Escrever `app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogSearchViewModelTest.kt` (JVM, fakes de T904): `pesquisaFiltraNoPrimeiroCaractere`, `cadaCaractereRefina`, `apagarAmplia`, `semEnterAtualizaAoDigitar`, `limparRestauraListaEMantemCampoAberto`, `encerrarEscondeEClara`, `termoSemCorrespondenciaViraNoResults`, `acervoVazioComTermoMostraNoResults`, `acervoVazioSemTermoMantemEmpty`, `naoConsultaComTermoVazio`, `debounceLimitaConsultas`, `preservaOrdemDoCatalogo`, `semResultadosNaoZeraContagemDeIncompletos`, `termoSoComEspacosTratadoComoVazio`, `termoSemTokenNaoQuebra`, `termoMuitoLongoNaoQuebra`, `itemForaDaListaNaoEReintroduzido` e `processoEncerradoVoltaAoEstadoNormal`. Usar `runTest`, `Dispatchers.setMain(StandardTestDispatcher)` e coleta em `backgroundScope` para ativar o `stateIn`. **Aceite**: cada teste falharia se o comportamento correspondente não existisse (nenhuma asserção genérica); `debounceLimitaConsultas` prova 1 consulta para três teclas rápidas; `naoConsultaComTermoVazio` usa o contador do fake; `termoSoComEspacosTratadoComoVazio` prova que `"   "` é branco, recupera a lista completa e não exibe `noResults`; `termoSemTokenNaoQuebra` usa termo só de pontuação (`-*`), exige lista vazia com `noResults` e nenhuma exceção (FR-934); `termoMuitoLongoNaoQuebra` usa 500 caracteres e exige estado válido; `itemForaDaListaNaoEReintroduzido` faz o fake devolver o id de uma variante arquivada (ausente de `observeSummaries`) e prova que o filtro não a reintroduz (FR-913); `processoEncerradoVoltaAoEstadoNormal` instancia um segundo `CatalogViewModel` com os mesmos fakes e prova `query` vazia e `searchOpen = false`, sem persistência do termo entre sessões (D-03); nenhum `@Ignore` e nenhum `Thread.sleep` como sincronização. **Teste**: `./gradlew :app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T906 [US1] Implementar o campo inline no lugar da linha do título em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, conforme D-06: quando `state.searchOpen`, substituir a linha `catalog_title` + lupa por `[← encerrar] [OutlinedTextField weight(1f)] [X limpar quando query.isNotEmpty()]`; `Icons.AutoMirrored.Filled.ArrowBack` com `catalog_search_close`, `Icons.Filled.Close` com `catalog_search_clear`; `singleLine = true`, `placeholder = search_hint`, sem `label`; linha com `fillMaxWidth().widthIn(max = 720.dp)`; `FocusRequester` no campo com `LaunchedEffect(state.searchOpen)` pedindo foco; ao encerrar, `LocalSoftwareKeyboardController.current?.hide()` e `FocusRequester` na lupa devolvendo o foco. **Aceite**: fora da pesquisa a tela é exatamente a atual (título, lupa, atalhos, grade, FAB); todo alvo ≥ 48 dp; nenhum texto literal; o campo não perde foco ao digitar; o botão de limpar não rouba o foco. **Teste**: `./gradlew :app:compileDebugKotlin` e `:app:lintDebug` sem `HardcodedText`. **Janela**: C, M, E, F. **Evidência**: a registrar.

- [ ] T907 [US1] Implementar o estado de nenhum resultado em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, conforme D-07/D-11: quando `state.noResults`, um `Column` centralizado com `verticalScroll(rememberScrollState())` contendo `catalog_search_empty_title`, `catalog_search_empty_hint` e `TextButton` «Limpar pesquisa» (`onClearSearch`); o campo e o termo continuam visíveis acima; `isEmpty` sem termo continua usando `EmptyCatalog()` existente. **Aceite**: `noResults` e `isEmpty` são estados distintos e mutuamente exclusivos; acervo vazio **com** termo mostra nenhum resultado, não o estado vazio; nenhum texto novo fora de `strings.xml`; a mensagem é alcançável com a lista vazia e rolável. **Teste**: `./gradlew :app:compileDebugKotlin`. **Janela**: C, M, E, P. **Evidência**: a registrar.

- [ ] T908 [US1] Ligar `CatalogScreen`/`CatalogContent` às ações do ViewModel em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, conforme D-09: `CatalogContent` ganha `onOpenSearch`, `onCloseSearch`, `onClearSearch` e `onQueryChange` com default `{}` (para os testes existentes continuarem compilando); `CatalogScreen` repassa as quatro ações de `viewModel`; `state.variants` já chega filtrada e a tela não recalcula nada. **Aceite**: a assinatura de `CatalogScreen` mantém as demais ações intactas; nenhum teste existente alterado para compilar (defaults resolvem); a grade continua `AdaptiveGrid` com `items(state.variants, key = { it.variantId })` e `VariantCard` (FR-911). **Teste**: `./gradlew :app:compileDebugKotlin` e `:app:compileDebugAndroidTestKotlin`. **Janela**: C, M, E. **Evidência**: a registrar.

- [ ] T909 [US1] Escrever `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchScreenTest.kt` (novo, `createComposeRule` + `WindowSizeFrame`, sem Hilt): `lupaAbreCampoEFoca`, `listaFiltradaEApresentada`, `refinoEAmpliacaoSaoRenderizados`, `semBotaoDeConfirmacao`, `limparMantemCampoVisivel`, `encerrarEscondeCampo`, `semResultadosMostraMensagemPropria`, `acervoVazioSemTermoMantemEstadoVazio`, `resultadoUsaCartaoDoCatalogo` (`CatalogTags.CARD`), `itemAbreDestinoDoCatalogo` (callback recebe a variante correta), `digitacaoRapidaNaoPerdeCaracteres` e `toqueDuploNaLupaNaoDuplicaCampoNemHistorico`. **Aceite**: os testes dirigem `CatalogContent` com estado hoisted (sem ViewModel nem Hilt); nenhuma asserção depende de texto hardcoded em produção; nenhuma navegação para a tela Busca é observada (SC-901); `digitacaoRapidaNaoPerdeCaracteres` insere 20 caracteres em sequência e exige o termo completo no campo, sem caractere perdido nem travamento (NFR-902); `toqueDuploNaLupaNaoDuplicaCampoNemHistorico` conta as chamadas de `onOpenSearch` e exige o campo aberto uma única vez, sem entrada extra de histórico; nenhum teste existente alterado. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest` com o emulador `hw_test` (API 36); se o emulador não subir, declarar **não executado**, nunca aprovado. **Janela**: C, M, E. **Evidência**: a registrar.

**Checkpoint (MVP)**: a pesquisa acontece dentro do Catálogo, em tempo real, sem navegar para a Busca; listagem normal volta ao limpar e ao encerrar.

---

## Phase 4: US2 (P2) — Preservar os recursos existentes da Busca e a identidade do Catálogo

**Goal**: os resultados usam a grade e o cartão do Catálogo, sem filtros/ordenação/modos novos; a tela Busca continua alcançável e intacta.

**Independent Test**: conferir o cartão do Catálogo nos resultados; tocar em «Busca avançada» e conferir que a tela Busca existente abre com filtros, ordenação e modos funcionando; conferir que o Catálogo não ganhou controles de filtro/ordenação/modo; editar um item durante a pesquisa e conferir a lista atualizada.

- [ ] T910 [US2] Acrescentar a ação «Busca avançada» ao campo em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt`, conforme D-02/D-06: `IconButton` com `Icons.Filled.FilterList` e content description `catalog_search_advanced`, chamando `onAdvancedSearch`; novo parâmetro `onAdvancedSearch: () -> Unit = {}` em `CatalogContent` e na assinatura de `CatalogScreen`. **Aceite**: alvo de 48 dp; ícone com rótulo semântico; a ação é rastreável a **FR-938** e abre a tela Busca existente sem alterar seu estado; nenhum filtro, ordenação ou modo de visualização acrescentado ao Catálogo (FR-910); o campo continua com `weight(1f)` e o texto não é espremido em 360 dp (D-10). **Teste**: `./gradlew :app:compileDebugKotlin`. **Janela**: C, M, E. **Evidência**: a registrar.

- [ ] T911 [US2] Trocar a navegação da lupa em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` (linha 426): `onOpenSearch = { navController.navigate(Destination.Search.route) }` → `onAdvancedSearch = { navController.navigate(Destination.Search.route) }`. **Aceite**: apenas essa linha muda; `Destination.Search`, `SearchScreen`, `SearchViewModel` e a rota `catalog/search` permanecem intactos (FR-922); abrir/encerrar o campo não cria entrada no histórico (NFR-904); nenhum outro ponto de entrada da Busca é removido. **Teste**: `./gradlew :app:compileDebugKotlin`; `git diff app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` com uma linha alterada. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T912 [US2] Estender `app/src/test/java/br/com/diecastcollector/feature/catalog/CatalogSearchViewModelTest.kt` com `consultaRefeitaQuandoAcervoMuda`: emitir um novo `List<VariantSummary>` no `FakeVariantRepository` durante a pesquisa e provar que o repositório de busca é consultado de novo com o mesmo termo e que a lista reflete a mudança. **Aceite**: o teste falha se o fluxo interno deixar de observar `variants` (conjunto de ids obsoleto); nenhum teste removido ou afrouxado; nenhuma alteração em `CatalogViewModel.kt` para "fazer o teste passar" que não esteja em T903. **Teste**: `./gradlew :app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T913 [US2] Estender `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchScreenTest.kt` com `buscaAvancadaDisparaCallback`, `catalogoNaoTemControlesDeFiltro` (ausência dos rótulos de filtro/ordenação/modos da Busca), `resultadoNaoUsaCartaoDaBusca`, `mensagemDeNenhumResultadoTemSemantica` e `resultadosMantemDescricaoSemantica`. **Aceite**: os cinco cobrem FR-910/FR-922/**FR-938** e US2 cenários 1–3 e 6; `mensagemDeNenhumResultadoTemSemantica` exige título e dica em semântica mesclada (um único nó anunciável) e a ação «Limpar pesquisa» com rótulo próprio (FR-917); `resultadosMantemDescricaoSemantica` exige que cada cartão preserve a descrição da miniatura já usada no Catálogo (`catalog_thumbnail_photo`/`catalog_thumbnail_no_photo`) durante a pesquisa (FR-917, Art. IV.6); nenhuma asserção apoiada em implementação interna; nenhum teste existente alterado. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: C, E. **Evidência**: a registrar.

- [ ] T914 [US2] Provar a preservação da tela Busca como regressão: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.search.SearchScreenTest` e `:core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'`. **Aceite**: ambas verdes **sem edição** de `SearchScreen.kt`, `SearchViewModel.kt`, `SearchRepository*` ou dos testes; 0 falhas; se algo falhar, a causa é corrigida no código da feature, nunca no teste da Busca (FR-927, SC-907). **Teste**: saída dos dois comandos. **Janela**: C, M, E. **Evidência**: a registrar.

**Checkpoint**: Busca preservada e alcançável; Catálogo sem segunda superfície de filtros.

---

## Phase 5: US3 (P3) — Abrir os detalhes e continuar no Catálogo

**Goal**: tocar num resultado abre o mesmo detalhe do Catálogo; voltar preserva termo e resultados; a navegação inferior permanece visível e sem entradas duplicadas.

**Independent Test**: pesquisar, tocar num resultado e conferir o detalhe correto; voltar e conferir termo e resultados; alternar abas e voltar ao Catálogo sem histórico duplicado.

- [ ] T915 [US3] Escrever `app/src/androidTest/java/br/com/diecastcollector/CatalogSearchFlowTest.kt` — no **pacote raiz**, junto de `CatalogFlowTest.kt`, `CatalogFlowExpandedTest.kt`, `CadastroToquesTest.kt` e `DemoRecordingTest.kt` — com `AppNavHost` (como os fluxos existentes): `resultadoAbreODetalheDoCatalogo`, `voltarPreservaTermoEResultados`, `navegacaoInferiorVisivelDuranteAPesquisa`, `trocarDeAbaNaoDuplicaEntradasNoHistorico`. **Aceite**: usa o destino real `Destination.ModelDetail` (nenhuma rota nova); prova FR-914/FR-905/FR-906 e NFR-904; a classe fica no pacote `br.com.diecastcollector`, como os demais testes de fluxo, e não em `feature.catalog`; nenhum teste existente alterado; se o `AppNavHost` exigir Hilt, seguir o padrão dos testes de fluxo já existentes no projeto. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.CatalogSearchFlowTest`. **Janela**: C. **Evidência**: a registrar.

- [ ] T916 [US3] Provar a continuidade da listagem sob refino em `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchScreenTest.kt`: `rolagemPreservadaAoRefinar` (rolar até um item, digitar um termo que o mantenha, conferir que continua visível) e `listaNaoPiscaAoTrocarTermo` (o conjunto anterior permanece até o novo chegar, sem estado vazio intermediário). **Aceite**: cobrem FR-937/SC-916; a asserção de rolagem usa `performScrollToIndex`/semântica, não captura de tela; nenhum `Thread.sleep` como sincronização. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: C, E. **Evidência**: a registrar.

**Checkpoint**: pesquisa navegável de ponta a ponta, sem sair do Catálogo e sem perder estado.

---

## Phase 6: US4 (P4) — A pesquisa se adapta à janela, ao tema e à fonte

**Goal**: campo, ações e resultados inteiros e alcançáveis em compacta, média e expandida, retrato e paisagem, claro e escuro, fonte 100% e 200%, com o teclado aberto.

**Independent Test**: renderizar o Catálogo com a pesquisa aberta em 360, 700 e 1.000 dp, nos dois temas e com fonte 200%, conferindo ausência de corte, sobreposição, rolagem horizontal e ação inalcançável.

- [ ] T917 [P] [US4] `compactaMediaExpandidaSemCorte` em `CatalogSearchScreenTest.kt` com `WindowSizeFrame(360.dp/700.dp/1_000.dp)` + `assertWindowWidthClass`: campo visível, ações alcançáveis, sem rolagem horizontal, grade em coluna única em 360 dp e colunas preservadas acima disso; campo limitado a 720 dp em média/expandida. **Aceite**: cobre FR-918/FR-919/SC-908; usa a classe derivada por `windowSizeClassFor`, nunca injetada à mão (VII.3, VII.14); sem corte de texto essencial. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: C, M, E. **Evidência**: a registrar.

- [ ] T918 [US4] `fonteDobradaETemaEscuro` em `CatalogSearchScreenTest.kt`: com `fontScale = 2f` e `DiecastTheme(darkTheme = true)`, campo, termo, botões de limpar/encerrar e mensagem de nenhum resultado continuam visíveis e com alvo ≥ 48 dp. **Aceite**: cobre FR-920; prova que nenhum texto essencial é cortado em 200%; usa as cores do tema (nenhuma cor fixa introduzida). **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: C, F. **Evidência**: a registrar.

- [ ] T919 [US4] `paisagemComTecladoMantemListaAlcancavel` em `CatalogSearchScreenTest.kt`: `WindowSizeFrame(width = 700.dp, height = 360.dp)` e `performScrollTo`/`performScrollToIndex` provando campo e resultados alcançáveis sob altura reduzida e insets. **Aceite**: cobre FR-921/SC-908; se o emulador não permitir IME real, o teste mede a altura reduzida e a limitação é declarada **não executada** para o caso de IME, nunca aprovada por analogia (V.8). **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: P. **Evidência**: a registrar.

- [ ] T920 [US4] `acoesTemAlvoDe48DpEFocoVoltaALupa` em `CatalogSearchScreenTest.kt`: medir os limites de lupa, encerrar, limpar e busca avançada com `getUnclippedBoundsInRoot` (≥ 48 dp nas duas dimensões) e provar o foco no campo ao abrir e o retorno à lupa ao encerrar. **Aceite**: cobre FR-916; usa a folga de `Float` já adotada na spec 010 (medir `>= 48f` diretamente sobre dp medido tende a falhar por `47,99999`, como no `DialogInsetsResponsiveTest`, corrigido **na causa**); nenhuma tolerância nova que enfraqueça o critério. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`. **Janela**: C, F. **Evidência**: a registrar.

**Checkpoint**: a pesquisa é utilizável em todas as classes de janela exigidas pela spec.

---

## Phase 7: Polish (transversal)

**Propósito**: fechar lint, regressão, medição de desempenho e escopo, com evidência real.

- [ ] T921 Rodar lint e as suítes de unidade dos módulos afetados: `./gradlew :app:lintDebug :core:domain:test :app:testDebugUnitTest :core:data:testDebugUnitTest`. **Aceite**: `lintDebug` sem `HardcodedText` e sem `UnusedResource` das chaves de T902; 0 falhas nas suítes **exceto** as 4 falhas ambientais pré-existentes de `:core:data:testDebugUnitTest` (`DataControlRepositoryTest` ×3, `RestorePerformanceTest`), registradas nominalmente e nunca atribuídas à feature; nenhum teste removido, ignorado ou afrouxado (FR-927). **Teste**: saída dos comandos arquivada em `build-logs/` e transcrita em `docs/validacao.md`. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T922 Rodar a suíte instrumentada completa: `./gradlew :app:connectedDebugAndroidTest`, incluindo `br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest`, `br.com.diecastcollector.CatalogSearchFlowTest`, `br.com.diecastcollector.feature.catalog.CatalogSearchPerformanceTest`, `br.com.diecastcollector.feature.catalog.CatalogScreenTest`, `br.com.diecastcollector.CatalogFlowTest`, `br.com.diecastcollector.CatalogFlowExpandedTest`, `br.com.diecastcollector.feature.search.SearchScreenTest`, `br.com.diecastcollector.CadastroToquesTest` e `br.com.diecastcollector.DemoRecordingTest` (nome completo de cada classe, porque convivem em pacotes diferentes). **Aceite**: 0 falhas; os fluxos que tocam o Catálogo continuam verdes sem alteração de teste — se algum precisar mudar por causa da feature, a mudança é justificada no registro e não enfraquece asserção; falha pré-existente é reproduzida isolada e declarada; teste não executado é declarado **não executado**. **Teste**: XML de resultado da suíte + contagem `tests`/`failures`. **Janela**: C, M, E. **Evidência**: a registrar.

- [ ] T923 Medir a resposta da pesquisa para o volume de referência (NFR-901, SC-909, meta provisória de R.7): instrumentar em `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogSearchPerformanceTest.kt` a consulta `variantIds` e a atualização da lista com 10.000 exemplares, medir no emulador de referência (`hw_test`, API 36) com comando reproduzível e registrar número, aparelho e data. **Aceite**: número medido e registrado **ou** meta declarada **não verificada** — nunca aprovada sem medição (V.8); se > 300 ms, ajustar `SEARCH_DEBOUNCE_MS`/pipeline por medição, não por suposição; a consulta continua fora da thread principal e a lista sob demanda. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchPerformanceTest` + leitura do logcat. **Janela**: não se aplica. **Evidência**: a registrar.

- [ ] T924 Fechar escopo e documentação: `git diff --stat` de `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`, `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt` e `core/domain` comprovando **ausência** de esquema, migração, dependência, permissão, `applicationId`, `app_name` e regra de negócio alterados (FR-924, SC-910); `MigrationTest` verde; transcrever toda a execução em `docs/validacao.md` §22. **Aceite**: `git diff --stat` dos arquivos proibidos vazio; `core/domain` e `core:data` sem alteração; `MigrationTest` 0 falhas; §22 com comandos, saídas e limitações; nenhuma evidência inventada. **Teste**: `git diff --stat` anexado + `./gradlew :core:data:testDebugUnitTest --tests '*MigrationTest*'`. **Janela**: não se aplica. **Evidência**: a registrar.

---

## Dependências & ordem de execução

### Dependências de fase

- **Phase 1 (Setup)**: sem dependência — T901 primeiro, T902 em paralelo.
- **Phase 2 (Foundational)**: depende de T901/T902 — **bloqueia** todas as histórias. T903 ∥ T904.
- **Phase 3 (US1)**: depois do checkpoint da Fase 2. T905 ∥ T906; T907 depois de T906; T908 depois de T906/T907; T909 depois de T908.
- **Phase 4 (US2)**: depois de US1. T910 depois de T906; T911 depois de T910; T912 depois de T905; T913 depois de T910/T911; T914 independente de T913, mas depois de T911.
- **Phase 5 (US3)**: depois de US2. T915 depois de T911/T913; T916 depois de **T909** (estende o arquivo criado ali) e de T907.
- **Phase 6 (US4)**: depois de US3. T917 depois de **T909**/T908; T918 depois de T917; T919 depois de T918; T920 depois de T909 e de T910. As quatro editam o **mesmo** `CatalogSearchScreenTest.kt`, por isso são sequenciais — nenhuma leva `[P]`.
- **Phase 7 (Polish)**: depois das histórias entregues. T921 ∥ T923; T922 e T924 ao final.

### Dependências entre histórias

| História | Depende de | Observação |
|---|---|---|
| US1 (P1) | Fase 2 | entrega valor sozinha: pesquisar sem sair do Catálogo, em tempo real |
| US2 (P2) | US1 | «Busca avançada» vive no campo criado em US1 |
| US3 (P3) | US2 | a navegação para o detalhe precisa da lupa já não navegando |
| US4 (P4) | US3 | mede e estressa a tela já completa |

### Oportunidades de paralelismo

- Fase 1: T901 (baseline) ∥ T902 (strings).
- Fase 2: T903 (ViewModel) ∥ T904 (dublês) — arquivos diferentes.
- Fase 3: T905 (teste JVM) pode ser escrito junto de T906 (campo), ambos antes de T908 (ligação), que é o que os testes de UI de T909 exercitam.
- Fase 6: T917 → T918 → T919 → T920 em **série**, porque todas editam `CatalogSearchScreenTest.kt`; os casos são independentes entre si, mas o arquivo é único.
- Fase 7: T921 (lint + unidade) ∥ T923 (medição); depois T922 (suíte completa) e T924 (escopo/documentação).

---

## Exemplo de execução paralela

```bash
# Fase 2 — dois trilhos independentes
Trilho A: T903 (CatalogUiState + pipeline + ações)
Trilho B: T904 (CatalogSearchFakes.kt)

# Fase 3 — teste e tela em paralelo, ligação depois
Trilho A: T905 (CatalogSearchViewModelTest.kt)
Trilho B: T906 → T907 (campo inline → nenhum resultado)
Depois: T908 (ligação das ações) → T909 (CatalogSearchScreenTest.kt)

# Fase 6 — mesmo arquivo, portanto em série
T917 (360/700/1.000 dp) → T918 (fonte 200%/tema escuro) → T919 (paisagem/altura reduzida)
→ T920 (alvos 48 dp + foco)

# Fase 7 — verificação independente
Trilho A: T921 (lint + unidade)   Trilho B: T923 (NFR-901 com 10.000)
Depois: T922 (suíte instrumentada completa) → T924 (escopo + docs/validacao.md §22)
```

---

## Estratégia de implementação

### MVP primeiro (US1 apenas)

1. Fase 1 + Fase 2 completas (baseline, textos, estado, pipeline, dublês).
2. Fase 3 (T905–T909).
3. **Parar e validar**: lupa abre o campo no Catálogo, primeiro caractere já filtra, refino e ampliação sem Enter, limpar/voltar/encerrar, mensagem de nenhum resultado, resultado abrindo o detalhe do Catálogo.
4. O MVP já entrega o valor central da spec: a busca deixa de ser um destino e passa a filtrar a listagem que está na frente do usuário.

### Entrega incremental

1. Setup + Foundational → estado e pipeline prontos, nenhuma tela alterada.
2. US1 → validar → pesquisa inline em tempo real (MVP).
3. US2 → validar → Busca preservada e alcançável por «Busca avançada», Catálogo sem filtros novos.
4. US3 → validar → detalhe e volta preservando a pesquisa, navegação inferior intacta.
5. US4 → validar → classes de janela, temas, fonte 200%, paisagem e alvos de toque.
6. Polish → lint, regressão completa, medição de 300 ms e `git diff` de escopo.

### Regras de execução

- Nenhuma tarefa altera esquema, migração, rota existente, dependência, permissão, `applicationId` ou `app_name` (FR-924).
- Toda tarefa de código termina com `./gradlew :app:compileDebugKotlin` (ou o módulo afetado) verde e sem `lintDebug` novo.
- Teste que falha é corrigido na causa; nenhum `@Ignore`, nenhum teste removido e nenhuma asserção enfraquecida (V.4, FR-927).
- Evidência só com a saída real dos comandos; teste instrumentado não executado é declarado **não executado**, nunca aprovado.
- O `JAVA_HOME` é o do ambiente local (registrado em T901); o emulador é `hw_test` (API 36) e deve ser encerrado com `adb -s emulator-5554 emu kill` ao fim da execução.
- Commit apenas quando o usuário pedir, ao fim de um bloco lógico.

---

## Notas

- `[P]` = arquivos diferentes, sem dependência pendente.
- `[USn]` mapeia a tarefa à história da spec, para rastreabilidade no G5.
- O maior risco da feature é o **desempenho por tecla**: coberto por T903 (debounce + `flatMapLatest`), T905 (`debounceLimitaConsultas`, `naoConsultaComTermoVazio`) e T923 (medição com 10.000 exemplares). O valor de 150 ms é ponto de partida, ajustável só por medição.
- O segundo risco é a **tela Busca ficar inalcançável**: a lupa era o único ponto de entrada (`AppNavHost.kt:426`). Coberto por T910/T911 (ação «Busca avançada») e T913/T914.
- `variantIds` devolve **ids de variante**; o Catálogo lista variantes, inclusive sem exemplar. Usar `observeResults` (exemplares) seria erro de modelo de dados e está rejeitado em D-01 do plano.
- O estado é de sessão (D-03): sobrevive a rotação/recriação de janela pelo escopo do ViewModel, mas **não** é persistido entre sessões — `SavedStateHandle` ficou de fora de propósito.
- A ordem da lista filtrada é a do Catálogo (`allVariants.filter { ... }`), nunca a ordem da FTS.
