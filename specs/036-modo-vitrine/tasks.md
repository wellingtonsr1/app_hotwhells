# Tasks: Modo vitrine / apresentação

**Input**: Design documents from `/specs/036-modo-vitrine/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, quickstart.md

**Tests**: Incluídos. A constituição (Art. I.13, Art. V, V.10, VII.14) e os critérios de sucesso da spec exigem testes de regra, consulta e fluxo.

**Organization**: Tarefas agrupadas por história de usuário (US1, US2, US3), na ordem de prioridade da spec.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história da tarefa (US1, US2, US3). Setup, Foundational e Polish não levam rótulo.
- Caminhos exatos em cada tarefa.

## Path Conventions

- App Android: `app/src/main/java/br/com/diecastcollector/`, `app/src/test/java/br/com/diecastcollector/`, `app/src/androidTest/java/br/com/diecastcollector/`, `app/src/main/res/values/strings.xml`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/`, `core/data/src/test/kotlin/br/com/diecastcollector/data/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Textos e marcas de teste já definidos pelo contrato, sem tocar em banco nem em dependências.

- [X] T001 Adicionar em `app/src/main/res/values/strings.xml` as chaves da tabela de strings de `specs/036-modo-vitrine/contracts/ui-contract.md`: `showcase_title`, `showcase_open`, `showcase_pause`, `showcase_resume`, `showcase_hide_legend`, `showcase_show_legend`, `showcase_exit`, `showcase_loading`, `showcase_empty_title`, `showcase_empty_message`, `showcase_error_title`, `showcase_error_message`, `showcase_photo_description` (`%1$s`), `showcase_counter` (`%1$d de %2$d`).
- [X] T002 [P] Criar `ShowcaseTags` em `app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseTags.kt` com as constantes do contrato: `ROOT`, `PHOTO`, `LEGEND`, `PAUSE`, `LEGEND_TOGGLE`, `EXIT`, `EMPTY`, `COUNTER`.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Modelos de domínio, consultas de leitura e repositório que todas as histórias usam.

**⚠️ CRITICAL**: Nenhuma história pode começar antes desta fase.

- [X] T003 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ShowcaseModels.kt` com `ShowcaseScope` (`All`, `Collection(collectionId: String)`), `ShowcaseItem(exemplarId, manufacturerName, modelName, variantLabel: String?, photoPath)` e `ShowcasePager` (`next(index, size)` e `previous(index, size)` com ciclo; retornam `-1` quando `size <= 0`; com `size == 1` retornam `0`).
- [X] T004 [P] Criar o contrato `ShowcaseRepository` em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/ShowcaseRepository.kt`: `fun observe(scope: ShowcaseScope): Flow<List<ShowcaseItem>>` (somente leitura, sem método de escrita).
- [X] T005 [P] Criar `ShowcaseDao` e `ShowcaseRow` em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ShowcaseDao.kt` com duas consultas: `observeAll()` e `observeCollection(collectionId)`. Regras (data-model.md): `exemplar.status = 'OWNED'`, `variant.archived_at IS NULL`, exemplar com `photo` (escolha por `ORDER BY (1 - is_primary), sort_order, captured_at LIMIT 1`), escopo de coleção com item de variante ou de modelo ativo (`collection.archived_at IS NULL`), `DISTINCT`, `non_collectible = 1` incluído; ordem estável do data-model.md.
- [X] T006 [P] Criar `ShowcaseQueryTest` em `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/ShowcaseQueryTest.kt` (Room em memória), cobrindo: só `OWNED` (fora `SOLD`, `TRADED`, `ARCHIVED`); exemplar sem foto fora; foto principal escolhida pela prioridade do catálogo; escopo `All` ordenado por fabricante/modelo/variante/exemplar; escopo de coleção com item de variante, item de modelo, item `non_collectible = 1` incluído e exemplar sem repetição quando os dois itens existem; ordem alfabética no escopo de coleção.
- [X] T007 Criar `ShowcaseRepositoryImpl` em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/ShowcaseRepositoryImpl.kt`, mapeando `ShowcaseRow` para `ShowcaseItem` e ligando `ShowcaseScope` às consultas do DAO (depende de T004, T005).
- [X] T008 Registrar a ligação `ShowcaseRepository -> ShowcaseRepositoryImpl` no módulo Hilt `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt` (depende de T007).

**Checkpoint**: dados e domínio prontos; histórias podem começar.

---

## Phase 3: User Story 1 - Apresentar os exemplares em sequência (Priority: P1) 🎯 MVP

**Goal**: Abrir a vitrine pelo detalhe de uma coleção ou pelo Catálogo e ver a foto principal de cada exemplar possuído, em tela cheia, avançando a cada 4 s em ciclo, com estado vazio e erro.

**Independent Test**: Abrir a vitrine de uma coleção com 2 ou mais exemplares com foto; conferir a primeira foto em tela cheia, o avanço após 4 s, o retorno ao primeiro depois do último, o escopo do Catálogo e o estado vazio.

### Tests for User Story 1

- [X] T009 [P] [US1] Criar `ShowcasePagerTest` em `app/src/test/java/br/com/diecastcollector/feature/showcase/ShowcasePagerTest.kt` (JUnit puro): avançar, voltar, ciclo nas duas pontas, lista com 1 item, lista vazia.
- [X] T010 [P] [US1] Criar `ShowcaseViewModelTest` em `app/src/test/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModelTest.kt` (Robolectric + Turbine, tempo virtual): carrega escopo da rota; avança a cada 4 s; volta ao início depois do último; com 1 item o índice não muda e o tempo não reinicia; lista vazia gera estado vazio; falha de leitura gera estado de erro; `skipUnloadable` avança um item (e não faz nada com 0 ou 1).

### Implementation for User Story 1

- [X] T011 [US1] Criar `ShowcaseViewModel` em `app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModel.kt`: lê `collectionId` do `SavedStateHandle`, monta `ShowcaseScope`, coleta `ShowcaseRepository.observe(scope)`, expõe `ShowcaseUiState` do data-model.md e roda o avanço automático de 4 s só com `items.size > 1`, sem pausa e sem erro; usa `ShowcasePager` para avançar e voltar (depende de T003, T004, T008, T009).
- [X] T012 [US1] Criar `ShowcaseScreen.kt` em `app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseScreen.kt` com: fundo `MaterialTheme.colorScheme.background`, foto em `AsyncImage` com `File(context.filesDir, photoPath)` e `ContentScale.Fit` centralizada, indicador de carregamento, legenda visível por padrão (`fabricante · modelo · variante`, sem valores, localização ou notas), estado vazio (`showcase_empty_title`, `showcase_empty_message`) com botão Sair, estado de erro (`showcase_error_title`, `showcase_error_message`) com botão Sair, e callback `onImageError = viewModel::skipUnloadable` no `AsyncImage` (depende de T001, T002, T011).
- [X] T013 [US1] Adicionar `Destination.Showcase` em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt`: rota `showcase?collectionId={collectionId}`, argumento `collectionId` opcional (`StringType`, `nullable = true`, `defaultValue = null`), `routeFor(collectionId: String? = null)`, e `composable` que abre `ShowcaseScreen(onExit = { navController.popBackStack() })` (depende de T012).
- [X] T014 [US1] Adicionar a entrada no detalhe da coleção em `app/src/main/java/br/com/diecastcollector/feature/organization/CollectionDetailScreen.kt`: parâmetro `onShowcase: () -> Unit`, ação «Vitrine» no cabeçalho (`AdaptableCardActions`, `CardAction` com `showcase_open`) quando houver progresso carregado, e ligação em `AppNavHost.kt` para `Destination.Showcase.routeFor(collectionId)`.
- [X] T015 [P] [US1] Adicionar a entrada no Catálogo em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt` e `CatalogContent`: parâmetro `onOpenShowcase: () -> Unit`, item «Vitrine» no menu de três pontos com marca `catalog_showcase`, e ligação em `AppNavHost.kt` para `Destination.Showcase.routeFor()`.
- [X] T016 [P] [US1] Criar `ShowcaseScreenTest` em `app/src/androidTest/java/br/com/diecastcollector/feature/showcase/ShowcaseScreenTest.kt` com os cenários US1 do quickstart: abrir pela coleção (item de variante e item de modelo), conferir foto em tela cheia e legenda; avanço automático após 4 s (`waitUntil` até 5 s); retorno ao primeiro depois do último; abrir pelo Catálogo com o acervo inteiro; estado vazio com botão Sair (depende de T013, T014, T015).

**Checkpoint**: US1 funcional e testável sozinha (MVP).

---

## Phase 4: User Story 2 - Controlar a apresentação e sair (Priority: P1)

**Goal**: Toque avança, arrastar volta, Pausar/Retomar, Ocultar/Mostrar legenda, Sair e Voltar do sistema; nada é alterado.

**Independent Test**: Na vitrine, tocar na foto, arrastar para voltar, pausar, retomar, ocultar a legenda, sair pelo botão e pelo Voltar do sistema; conferir a tela anterior e contagens de exemplares, fotos e itens iguais às de antes.

### Tests for User Story 2

- [X] T017 [P] [US2] Ampliar `ShowcaseViewModelTest` em `app/src/test/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModelTest.kt`: `togglePause` para o avanço e `togglePause` de novo reinicia a espera de 4 s; `previous` volta um e, no primeiro, vai ao último; `toggleLegend` alterna `legendVisible` mantendo o avanço; com 1 item, toque e arraste não mudam nada.
- [X] T018 [P] [US2] Ampliar `ShowcaseScreenTest` em `app/src/androidTest/java/br/com/diecastcollector/feature/showcase/ShowcaseScreenTest.kt`: toque avança; arrasto horizontal volta (e do primeiro vai ao último); Pausar congela e o rótulo vira Retomar; Retomar volta a avançar; Ocultar legenda esconde o texto e vira Mostrar legenda; Sair e Voltar do sistema fecham a vitrine; contagens de exemplares, fotos e itens de coleção iguais antes e depois da sessão (SC-006).

### Implementation for User Story 2

- [X] T019 [US2] Adicionar ao `ShowcaseViewModel` (`app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModel.kt`) `next()`, `previous()`, `togglePause()`, `toggleLegend()` e a regra de que despausar reinicia a espera de 4 s (depende de T011).
- [X] T020 [US2] Adicionar a `ShowcaseScreen.kt` (`app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseScreen.kt`): área da foto com `pointerInput` para toque (avança) e arrasto horizontal com limiar (volta), sem consumir o Voltar do sistema; legenda condicionada a `legendVisible`; barra de controles com Pausar/Retomar, Ocultar/Mostrar legenda e Sair, alvos ≥ 48 dp; estado de pausa visível em texto (não só por cor); contador «i de n» com `ShowcaseTags.COUNTER` (depende de T019).

**Checkpoint**: US1 e US2 completas.

---

## Phase 5: User Story 3 - Respeitar a aparência, a acessibilidade e a tela ligada (Priority: P2)

**Goal**: Tela ligada e barras ocultas enquanto a vitrine está ativa e em primeiro plano; restauração ao sair e ao ir para segundo plano; tema e fonte do sistema; pausa/retomada em interrupções; acessibilidade; adaptação por classe de janela.

**Independent Test**: Abrir a vitrine em tema claro e escuro, com fonte em 100% e 200%, sem toque; sair e conferir que o apagamento normal voltou; pôr o app em segundo plano e voltar no mesmo exemplar; repetir em janela compacta e em janela maior.

### Tests for User Story 3

- [X] T021 [P] [US3] Ampliar `ShowcaseViewModelTest` em `app/src/test/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModelTest.kt`: `onSystemPause` para o avanço; `onSystemResume` limpa a pausa do sistema, mantém `currentIndex`, mantém `pausedByUser` quando era `true` e espera 4 s antes de avançar de novo; rotação/recriação mantém o índice porque o estado vive no ViewModel.
- [X] T022 [P] [US3] Ampliar `ShowcaseScreenTest` em `app/src/androidTest/java/br/com/diecastcollector/feature/showcase/ShowcaseScreenTest.kt`: `FLAG_KEEP_SCREEN_ON` ligado com a vitrine aberta, desligado ao ir para segundo plano e religado ao voltar, e desligado depois de Sair; barras do sistema ocultas e restauradas ao ir para segundo plano, ao voltar e depois de Sair; botão Pausar e botão de legenda com descrição e estado no leitor de tela; tema claro e escuro; fonte em 200% sem corte nem sobreposição; ida para segundo plano e retorno no mesmo exemplar; rotação mantém o exemplar atual.
- [X] T023 [P] [US3] Ampliar `ShowcaseScreenTest` em `app/src/androidTest/java/br/com/diecastcollector/feature/showcase/ShowcaseScreenTest.kt` com a verificação por classe de janela (V.10, VII.14): vitrine em janela compacta (360 dp) e em janela média/expandida (700 dp), em retrato e paisagem, conferindo que a foto aparece inteira, que legenda e controles não se sobrepõem nem são cortados, que todos os alvos têm ≥ 48 dp e que legenda e controles ficam fora de `safeDrawing`; repetir a abertura pelo detalhe da coleção e pelo Catálogo para checar regressão das telas de origem.

### Implementation for User Story 3

- [X] T024 [US3] Adicionar ao `ShowcaseViewModel` (`app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseViewModel.kt`) `onSystemPause()`, `onSystemResume()` e as regras de retomada (depende de T019).
- [X] T025 [US3] Adicionar a `ShowcaseScreen.kt` (`app/src/main/java/br/com/diecastcollector/feature/showcase/ShowcaseScreen.kt`): `DisposableEffect` com a janela da activity para ligar `FLAG_KEEP_SCREEN_ON` e ocultar as barras do sistema via `WindowInsetsControllerCompat` com comportamento transitório por gesto; no `onDispose`, desligar o flag e mostrar as barras; observador do ciclo de vida (`LifecycleEventObserver`) chamando `onSystemPause`/`onSystemResume` e, em `ON_PAUSE`, desligando o flag e mostrando as barras, e em `ON_RESUME` religando o flag e ocultando as barras de novo; barras e flag reaplicados só enquanto a tela existe; legenda e controles respeitam `WindowInsets.safeDrawing`; composição por classe de janela conforme a spec (largura máxima de leitura da legenda na média/expandida, margens reduzidas em paisagem compacta) (depende de T024).
- [X] T026 [US3] Revisar a acessibilidade e a tipografia de `ShowcaseScreen.kt` e `ShowcaseTags.kt`: `contentDescription` em todos os controles e na foto (`showcase_photo_description` com fabricante, modelo e variante), alvos ≥ 48 dp, textos com `MaterialTheme.typography` sem tamanho fixo em sp e sem cor fixa, legenda e controles com quebra de linha/rolagem em fonte grande; conferir em dobra/recorte de câmera que nenhum controle fica coberto (depende de T025).

**Checkpoint**: US1, US2 e US3 completas.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Manual, ajuda contextual e validação final.

- [X] T027 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` com a seção da vitrine (como abrir pelo detalhe da coleção e pelo Catálogo, avanço de 4 s, toque, arrasto, Pausar/Retomar, legenda, Sair, tela ligada, tema/fonte, interrupções e o que fica fora da sequência) e a marcação de ajuda contextual do detalhe de coleção e do Catálogo; regenerar o pacote com `./gradlew :app:generateManualHelp` e conferir o resumo `manualgen: N tópicos`.
- [X] T028 [P] Conferir que a feature não muda o banco, o manifesto nem permissões (`git diff --stat`), que `ShowcaseRepository` e `ShowcaseDao` não têm método de escrita e que nenhuma tela nova usa cor ou tamanho fixos.
- [X] T029 Executar os comandos de `specs/036-modo-vitrine/quickstart.md` (`:app:testDebugUnitTest` de showcase, `:core:data:testDebugUnitTest` de `ShowcaseQueryTest`, `:app:connectedDebugAndroidTest` de `ShowcaseScreenTest`, `:app:compileDebugKotlin`) e preencher a seção «Evidência» do quickstart com data, testes e resultado.
- [X] T030 [P] Rodar os 10 cenários do quickstart no emulador/aparelho e registrar o resultado na seção «Evidência».

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: pode começar já; T001 e T002 em paralelo.
- **Foundational (Phase 2)**: depende do Setup e bloqueia todas as histórias. T003, T004, T005 e T006 em paralelo; T007 depende de T004, T005, T006; T008 depende de T007.
- **US1 (Phase 3)**: depende da Phase 2. T009 e T010 em paralelo; T011 depende de T003, T004, T008, T009; T012 depende de T001, T002, T011; T013 depende de T012; T014 e T015 dependem de T013; T016 depende de T013, T014, T015.
- **US2 (Phase 4)**: depende de US1. T017 e T018 em paralelo (o teste de tela depende de T020 para passar); T019 depende de T011; T020 depende de T019.
- **US3 (Phase 5)**: depende de US2. T021, T022 e T023 em paralelo (os testes de tela dependem de T025 e T026 para passar); T024 depende de T019; T025 depende de T024; T026 depende de T025.
- **Polish (Phase 6)**: depende de US1, US2 e US3.

### User Story Dependencies

- **US1 (P1)**: começa depois da Phase 2; sem dependência de outras histórias.
- **US2 (P1)**: usa o ViewModel e a tela da US1; testável sozinha com toque, arrasto, pausa, legenda e saída.
- **US3 (P2)**: usa a tela da US1/US2; testável sozinha por flag da janela, barras, tema, fonte, ciclo de vida, classes de janela e leitor de tela.

### Within Each User Story

- Testes antes da implementação correspondente; devem falhar antes de implementar.
- Domínio antes de dados antes de ViewModel antes de tela antes de navegação.
- Parar no checkpoint e validar a história.

### Parallel Opportunities

- T001 e T002 (Setup).
- T003, T004, T005 e T006 (Foundational).
- T009 e T010 (testes US1).
- T015 (entrada do Catálogo) em paralelo com T014 (entrada da coleção).
- T017 e T018 (testes US2).
- T021, T022 e T023 (testes US3).
- T027, T028 e T030 (Polish).

---

## Parallel Example: User Story 1

```bash
# Testes da US1 em paralelo:
Task: "T009 Criar ShowcasePagerTest (JUnit puro)"
Task: "T010 Criar ShowcaseViewModelTest (Robolectric + Turbine)"

# Entradas em paralelo (arquivos diferentes):
Task: "T014 Adicionar ação Vitrine no detalhe da coleção"
Task: "T015 Adicionar item Vitrine no menu do Catálogo"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup (T001–T002).
2. Phase 2: Foundational (T003–T008).
3. Phase 3: US1 (T009–T016).
4. **STOP and VALIDATE**: abrir a vitrine de uma coleção e do Catálogo; conferir avanço de 4 s, ciclo e estado vazio.
5. Se aprovado, seguir para US2 e US3.

### Incremental Delivery

1. Setup + Foundational → dados e regras prontos.
2. US1 → sequência automática em tela cheia (MVP).
3. US2 → controle total e saída.
4. US3 → tela ligada, barras, tema, fonte, acessibilidade, classes de janela e interrupções.
5. Polish → manual, ajuda contextual, evidência no quickstart.

---

## Notes

- Sem nova permissão, sem migração e sem dado persistido.
- `ShowcaseRepository` só expõe leitura; não criar métodos de escrita.
- Nenhuma cor ou tamanho fixo na tela nova: usar `MaterialTheme`.
- Evitar conflito de arquivos: T011/T019/T024 editam o mesmo ViewModel em ordem; T012/T020/T025/T026 editam a mesma tela em ordem; T009/T010/T017/T021 editam os mesmos testes em ordem; T016/T018/T022/T023 editam o mesmo teste de tela em ordem.
- Testes de tela que dependem de tempo usam `waitUntil` com limite de 5 s para o intervalo de 4 s.
- `FLAG_KEEP_SCREEN_ON` e barras do sistema são desligados/restaurados também ao ir para segundo plano (FR-009, R-004).
