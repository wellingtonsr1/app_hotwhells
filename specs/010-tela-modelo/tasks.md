# Tasks: Tela de modelo

**Input**: [`spec.md`](./spec.md) (Draft, FR-801–FR-833, NFR-801–NFR-804, SC-801–SC-807), [`plan.md`](./plan.md) (decisões D-01…D-11) e Constituição v1.3.0

**Pré-requisitos**: plano aprovado em 2026-11-30. Não há `research.md`, `contracts/` nem `data-model.md`: as decisões técnicas e o contrato de dados/navegação estão no próprio plano (§Decisões técnicas, §Contrato de dados e navegação).

**Testes**: obrigatórios (V.1, V.2, V.4). Cada tarefa declara **Aceite** (critério verificável), **Teste** (como provar) e **Janela** (classe de janela; «não se aplica» quando não há interface).

**Estado nesta fase**: documento apenas. Nenhum arquivo de produção foi alterado.

**Numeração**: a partir de **T801**, para não colidir com as specs 001–009 (maior id existente: T712).

## Formato: `[ID] [P?] [Story] Descrição — arquivo`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US4, conforme `spec.md`
- **Janela**: C = compacta < 600 dp, M = média 600–839 dp, E = expandida ≥ 840 dp, F = fonte 200%, P = paisagem
- Nenhuma tarefa altera esquema Room, migração, `applicationId`, `app_name` ou dependência (FR-828, FR-829)

---

## Phase 1: Setup (base compartilhada)

**Propósito**: baseline medido e textos pt-BR prontos antes de qualquer comportamento novo.

- [x] T801 Confirmar o baseline antes de tocar em código: `git status` limpo, `./gradlew :app:assembleDebug`, `:core:domain:test`, `:core:data:testDebugUnitTest` e `:app:testDebugUnitTest` verdes, com a saída arquivada. **Aceite**: build e suítes passam **antes** de qualquer alteração; qualquer falha pré-existente é registrada com nome do teste e motivo, nunca mascarada. **Teste**: saída dos comandos em `docs/validacao.md` (seção da feature) e `git log --oneline -1` citado. **Janela**: build apenas. **Evidência (2026-11-30)**: `:app:assembleDebug` → `BUILD SUCCESSFUL in 4m 7s`; `:core:domain:test` → `BUILD SUCCESSFUL in 22s` (82 testes, 0 falhas); `:app:testDebugUnitTest` → `BUILD SUCCESSFUL in 45s` (130 testes, 0 falhas); `:core:data:testDebugUnitTest` → `228 tests completed, 4 failed`, `BUILD FAILED` (`DataControlRepositoryTest` ×3 e `RestorePerformanceTest` ×1) — as mesmas quatro falhas pré-existentes de Robolectric já registradas em 007/T501, alheias a esta spec. `git status --short` inicial sem arquivo de produção alterado (só docs das specs 007/010 e um documento renomeado em `docs/`), HEAD `81944e4`. Log `build-logs/t801-baseline.log`; transcrição em `docs/validacao.md` §16.

- [x] T802 [P] Acrescentar os textos pt-BR em `app/src/main/res/values/strings.xml`, no bloco «Tela de modelo»: `model_detail_manufacturer` («Fabricante»), `model_detail_not_informed` («não informado»), `model_detail_edit_variant` («Editar variante»), `model_detail_empty_title` («Nenhuma variante ainda»), `model_detail_empty_hint` («Crie a primeira variante para começar a registrar exemplares deste modelo.»), `model_detail_create_variant` («Criar variante»), `model_detail_not_found` («Modelo não encontrado»), `model_detail_not_found_hint` («Ele pode ter sido removido. Volte ao acervo para escolher outro.»), `model_detail_archived` («Modelo arquivado — somente leitura.»), `model_detail_highlight` («Aberta do acervo»), `model_detail_view_model` («Ver modelo»), `model_detail_back` («Voltar») e os *plurals* `model_detail_variant_count` (`%1$d variante` / `%1$d variantes`) e `model_detail_exemplar_count` (`%1$d exemplar` / `%1$d exemplares`). **Reutilizar**, sem reescrever: `model_form_*`, `incomplete_edit_model`, `incomplete_model_updated`, `catalog_thumbnail_photo`, `catalog_thumbnail_no_photo`, `catalog_exemplar_count`, `catalog_exemplar_none`, `catalog_open_exemplars`. **Aceite**: 14 chaves novas (12 `string` + 2 `plurals`), todas com `<xliff:g>` ou posição explícita; nenhuma chave duplicada ou sinônimo de texto já existente (II.5, IV.1); nenhum texto literal em Composable (FR-832). **Teste**: `./gradlew :app:lintDebug` sem `HardcodedText`; busca por `model_detail_` conferindo a lista. **Janela**: C, F. **Evidência (2026-11-30)**: `:app:lintDebug` → `BUILD SUCCESSFUL in 3m 25s`, `EXIT_LINT=0`, relatório `0 errors, 37 warnings` e `HardcodedText` com 0 ocorrências; as 14 chaves novas (`grep -c 'name="model_detail_'` = 14 → 12 `<string>` + 2 `<plurals>`) aparecem como `UnusedResources` — esperado até a tela existir (T811+) —, e as outras 23 advertências são o baseline anterior. Nenhuma chave duplicada (`uniq -d` vazio) e XML validado (`XML OK`). Log `build-logs/t802-lint.log`; `docs/validacao.md` §16.

**Checkpoint**: baseline registrado e vocabulário disponível; nada de comportamento alterado.

---

## Phase 2: Foundational (bloqueia todas as histórias)

**Propósito**: a projeção de variantes por modelo, as leituras do cabeçalho e a rota de leitura — tudo o que US1–US4 consomem.

**⚠️ CRÍTICO**: nenhuma história começa antes do checkpoint desta fase.

- [x] T803 [P] Acrescentar `modelId` a `VariantSummary` em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/VariantSummary.kt`, **como último campo** e com default `null` (`val modelId: String? = null`), documentando que é o modelo dono da variante e a origem da navegação do cartão (D-03). **Aceite**: nenhum outro campo, tipo ou ordem muda; as construções posicionais existentes (previews e testes de aparência) continuam compilando sem edição; nenhum valor inventado no default. **Teste**: `./gradlew :core:domain:test` e `:app:compileDebugKotlin`. **Janela**: não se aplica. **Evidência (2026-11-30)**: `:core:domain:compileKotlin`/`:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); `:core:domain:test` → `BUILD SUCCESSFUL`, **82 testes, 0 falhas, 0 erros** (13 classes, `core/domain/build/test-results/test`). Construções posicionais de `VariantSummary` (preview de `CatalogScreen.kt`) compilaram sem edição; `:app:testDebugUnitTest` → `BUILD SUCCESSFUL in 52s`, `EXIT=0`, **130 testes, 0 falhas, 0 erros** (18 classes), após completar os 5 fakes de `app/src/test` com os novos membros (`FakeVariantRepository` ×2, `FakeVariants`, `FakeVariantLookup`, `FakeCarModelRepository`, `FakeCarModels`, `FakeModelLookup`, `FakeRealVehicles`).

- [x] T804 [P] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/ItemDao.kt`: acrescentar `@ColumnInfo(name = "model_id") val modelId: String` a `VariantSummaryRow` e a consulta `observeSummariesByModel(modelId: String): Flow<List<VariantSummaryRow>>`, com o **mesmo** corpo de `observeSummaries()` (junções, subconsulta de foto com `ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at LIMIT 1`, contagem `e.status = 'OWNED'`) mais `AND v.model_id = :modelId`, `ORDER BY v.created_at` (D-02, SC-803). Compartilhar o texto do `SELECT … FROM … JOIN …` por `private const val`; **verificar na primeira compilação** se o KSP/Room aceita a concatenação na anotação `@Query` — se rejeitar, repetir o SQL literalmente nas duas anotações com comentário cruzado e registrar o motivo na evidência. **Aceite**: SQL parametrizado (II.4); as duas consultas usam o mesmo texto-base (`VARIANT_SUMMARY_SELECT`), então `observeSummaries()` conserva a mesma projeção (acrescida de `m.id AS model_id`), a mesma subconsulta de foto com `ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at LIMIT 1`, a mesma contagem `e.status = 'OWNED'` e a mesma ordenação do acervo — o que muda é só o texto da anotação, agora composto pela const, e o comportamento observável permanece o mesmo; variante arquivada fora (`v.archived_at IS NULL`); nenhuma consulta por linha; sem índice, coluna ou tabela nova. **Teste**: T808 + `./gradlew :core:data:compileDebugKotlin`. **Janela**: não se aplica. **Evidência (2026-11-30)**: KSP/Room aceitou a concatenação de `VARIANT_SUMMARY_SELECT` (const privada) nas duas anotações `@Query` — `:core:data:kspDebugKotlin` e `:core:data:compileDebugKotlin` sem erro, `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); nenhuma tabela/coluna nova (`model_id` já existia em `variant`). A anotação de `observeSummaries()` foi reescrita para `"$VARIANT_SUMMARY_SELECT WHERE v.archived_at IS NULL ORDER BY mf.name COLLATE NOCASE, m.name COLLATE NOCASE, v.created_at"`, ou seja, o **texto-fonte mudou** em relação ao SQL literal anterior (o SQL executado só acrescenta `m.id AS model_id`); o comportamento segue coberto pelos casos já existentes de `VariantRepositoryTest`, que passaram verdes na mesma execução (`tests="13" failures="0" errors="0"`).

- [x] T805 [P] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/CatalogDao.kt`: acrescentar `CarModelDao.observeById(id: String): Flow<CarModelEntity?>` **sem** filtro de arquivamento (o modelo arquivado precisa ser exibido em modo somente leitura) e `RealVehicleDao.findById(id: String): RealVehicleEntity?` (D-04). **Aceite**: `observeActive()` e as consultas existentes de `CarModelDao` intactas; SQL parametrizado; nenhum `JOIN` extra. **Teste**: T808 + `./gradlew :core:data:compileDebugKotlin`. **Janela**: não se aplica. **Evidência (2026-11-30)**: `:core:data:kspDebugKotlin` e `:core:data:compileDebugKotlin` sem erro, `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); `observeActive()` e as demais consultas de `CarModelDao` não foram tocadas.

- [x] T806 Expor as três leituras em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/CatalogRepositories.kt`: `VariantRepository.observeSummariesByModel(modelId: String): Flow<List<VariantSummary>>`, `CarModelRepository.observeById(modelId: String): Flow<CarModel?>` e `RealVehicleRepository.findById(id: String): RealVehicle?` (depende de T804, T805). **Aceite**: nenhuma assinatura existente muda e nenhum método é removido; as leituras devolvem domínio, nunca entidade. **Teste**: T807 + `./gradlew :core:domain:compileKotlin`. **Janela**: não se aplica. **Evidência (2026-11-30)**: `:core:domain:compileKotlin` → `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); a primeira execução de `:core:domain:compileTestKotlin` acusou 5 fakes sem os novos membros (`CreateCatalogEntryUseCaseTest`, `CreateModelUseCaseTest` e `CreateVariantUseCaseTest` sem `observeById`; `CreateVariantUseCaseTest` e `VariantMergeSplitTest` sem `observeSummariesByModel`) — corrigidos em `core/domain/src/test` e recompilados verdes (log `build-logs/t803-t808-testes.log` → `EXIT=1`; `build-logs/t803-t808-testes3.log` → `EXIT=0`).

- [x] T807 Implementar as leituras: em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SupportRepositories.kt`, extrair `VariantSummaryRow.toSummary()` privado (usado por `observeSummaries()` e por `observeSummariesByModel()`) preenchendo `modelId`; em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/CatalogRepositoryImpl.kt`, `CarModelRepositoryImpl.observeById` com `toDomain()`; em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/RealVehicleRepositoryImpl.kt`, `findById` (depende de T806). **Aceite**: um único mapeamento de linha de variante (II.5); nenhuma consulta por linha e nenhuma lista inteira carregada para exibir um registro (FR-830); `set*`/`update`/`archive` intocados. **Teste**: T808. **Janela**: não se aplica. **Evidência (2026-11-30)**: `:core:data:compileDebugKotlin` → `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); `:core:data:testDebugUnitTest --tests '*VariantRepositoryTest*' --tests '*CarModelRepositoryTest*'` → `BUILD SUCCESSFUL in 17s`, `EXIT=0` (log `build-logs/t803-t808-testes3.log`).

- [x] T808 Estender os testes de dados: em `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/VariantRepositoryTest.kt`, casos que cobrem só as variantes do modelo pedido com foto principal na prioridade do catálogo e contagem `OWNED`, modelo sem variante devolvendo lista vazia, variante arquivada fora da lista e contagem ignorando exemplar vendido; em `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/CarModelRepositoryTest.kt`, `observeById` reemitindo o nome novo após `update` e modelo arquivado ainda legível (depende de T807). **Aceite**: FR-811, FR-818 e SC-803 provados no nível de dados; `modelId` da linha igual ao do modelo consultado; nenhuma asserção existente afrouxada; `MigrationTest` continua verde. **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*VariantRepositoryTest*' --tests '*CarModelRepositoryTest*'`. **Janela**: não se aplica. **Evidência (2026-11-30)**: `BUILD SUCCESSFUL in 17s`, `EXIT=0` (log `build-logs/t803-t808-testes3.log`); `VariantRepositoryTest` → `tests="13" skipped="0" failures="0" errors="0"` (3 casos novos: lista por modelo com foto/contagem, modelo sem variante, variante arquivada); `CarModelRepositoryTest` → `tests="11" skipped="0" failures="0" errors="0"` (2 casos novos: reemissão do nome após `update` e leitura de arquivado).

- [x] T809 [P] Criar `Destination.ModelDetail` em `app/src/main/java/br/com/diecastcollector/navigation/`: `catalog/model/{modelId}/detail?variantId={variantId}` com `routeFor(modelId: String, highlightVariantId: String? = null)`, usando `RouteArgs.MODEL_ID`/`RouteArgs.VARIANT_ID` e argumento de variante **opcional** (D-01). **Aceite**: `Destination.ModelForm` (`catalog/model/{modelId}`) e todas as rotas existentes permanecem idênticas em nome e argumentos (FR-805, FR-828); `variantId` vive na rota, não em memória (FR-812, FR-827); `routeFor` sem variante não produz `?variantId=`. **Teste**: `./gradlew :app:compileDebugKotlin` + T814 (colisão de rotas exercitada em tela). **Janela**: não se aplica. **Evidência (2026-11-30)**: `:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 41s`, `EXIT=0` (log `build-logs/t803-t809-compile.log`); rota criada com `RouteArgs.MODEL_ID`/`RouteArgs.VARIANT_ID` e `variantId` opcional; `ModelForm.routeFor` e as demais rotas intactas.

**Checkpoint**: dados, contratos de leitura e rota prontos; nenhuma tela nova ainda.

---

## Phase 3: US1 (P1) — Abrir o modelo pelo acervo e reconhecer suas variantes 🎯 MVP

**Goal**: o cartão do acervo leva à tela do **modelo**, com cabeçalho de leitura e as variantes ativas, a de origem identificada.

**Independent Test**: semear um modelo com duas variantes de cores diferentes, uma com foto e outra sem; abrir o acervo, tocar no cartão de uma delas e conferir as duas variantes na tela do modelo, com a tocada identificada.

- [x] T810 Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/ModelDetailViewModel.kt`: `ModelDetailUiState` de D-05 (`modelId`, `modelName`, `manufacturerName`, `scale`, `bodyType`, `material`, `countryOfManufacture`, `notes`, `realVehicle`, `variants`, `highlightVariantId`, `archived`, `notFound`, `loading`) com `variantCount`, `exemplarCount` e `hasDetails` derivados da própria lista; modelo por `observeById`, fabricante e veículo real por `findById` **após cada emissão** do modelo (`flatMapLatest`), variantes por `observeSummariesByModel`; `highlightVariantId` lido do `SavedStateHandle`; `modelId` ausente/inexistente vira `notFound` (D-04, D-05) (depende de T806, T807). **Aceite**: nenhuma regra de negócio nova (II.2, FR-829); nenhuma consulta por linha (FR-830); campo ausente permanece `null` no estado, nunca `""`/`0`/sentinela (FR-819); nenhuma contagem armazenada (FR-810). **Teste**: `app/src/test/java/br/com/diecastcollector/feature/catalog/ModelDetailViewModelTest.kt` — cabeçalho completo, sem veículo real, totais somados, modelo ausente → `notFound`, modelo arquivado → `archived`, destaque vindo do argumento (6 casos, repositórios falsos). **Janela**: não se aplica. **Evidência (2026-11-30)**: `:app:testDebugUnitTest --tests '*ModelDetailViewModelTest*'` → `BUILD SUCCESSFUL in 20s`, `EXIT=0` (log `build-logs/t810-testes3.log`), XML `tests="6" skipped="0" failures="0" errors="0"`. Iterações: `build-logs/t810-t814-testes.log` → `EXIT=1` (compilação: `Manufacturer` exige `createdAt`/`updatedAt`) e os 4 primeiros casos falharam com `loading` ainda `true` porque `stateIn(WhileSubscribed)` não inicia sem coletor — o teste passou a coletar em `backgroundScope`, como a tela faz. As falhas intermediárias ficaram registradas, não mascaradas.

- [x] T811 Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/ModelDetailScreen.kt`: `LazyVerticalGrid` adaptativo (`AdaptiveGrid`, `minItemSize = 320.dp`) com o cabeçalho como item de largura total (`GridItemSpan(maxLineSpan)`) usando `widthIn(max = 720.dp)`; cabeçalho com nome, fabricante, escala, veículo real e detalhes (carroceria, material, país, notas) omitindo a seção quando todos vazios; linha de variante com `ItemThumbnail`, cor, ano, contagem de exemplares e selo `model_detail_highlight`; totais de variantes e de exemplares com rótulos distintos (IV.3); estados de borda de D-11 (vazio com «Criar variante», não encontrado com «Voltar», arquivado somente leitura, campo vazio como «não informado») (depende de T802, T809, T810). **Aceite**: nenhum formulário reimplementado (FR-831); campo ausente exibido como «não informado» e seção de detalhes omitida quando todos vazios (FR-808, FR-809); cores e tipografia do `MaterialTheme` (FR-824); miniatura cai no marcador neutro sem espaço vazio ou imagem quebrada (FR-817); a tela não navega sozinha — só emite callbacks; arquivado não oferece edição, adição nem criação. **Teste**: `:app:compileDebugKotlin` + T813. **Janela**: C/M/E, F, P. **Evidência (2026-11-30)**: `:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 19s`, `EXIT=0` (log `build-logs/t810-t812-compile.log`); `:app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL` (log `build-logs/t810-t814-testes2.log`); a tela foi exercitada em T813, com 8 casos verdes no emulador. **Nota (2026-11-30, T820)**: o `minItemSize` fixo de 320 dp deixava 600–651 dp em coluna única, contra FR-822; a tela passou a usar 240 dp da média em diante e 320 dp na compacta, pela `LocalWindowSizeClass` (`ModelDetailScreen.kt`), sem `DisplayMetrics`.

- [x] T812 Ligar a tela em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` e mudar o cartão do acervo (D-07): entrada de `Destination.ModelDetail` com `modelId` e `variantId` opcional; `CatalogScreen` passa a entregar a variante (`onVariantClick: (VariantSummary) -> Unit`) e o `NavHost` navega para `ModelDetail.routeFor(modelId, variantId)` apenas quando `modelId != null` (guarda defensiva, sem inventar destino); «Ver exemplares» mantém callback e destino (depende de T811). **Aceite**: 1 toque do acervo ao modelo e 2 toques ao formulário de edição (SC-801); nenhuma rota existente muda; nenhum `navArgument` novo em rota existente; nenhum ciclo no histórico (NFR-804); `AddExemplar` deixa de ser destino do toque no cartão, como especificado na spec. **Teste**: T814 + `./gradlew :app:compileDebugKotlin`. **Janela**: C. **Evidência (2026-11-30)**: `:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 19s`, `EXIT=0` (log `build-logs/t810-t812-compile.log`); `:app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL` (log `build-logs/t810-t814-testes2.log`); `CatalogScreenTest` verde no emulador (T814).

- [x] T813 Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailScreenTest.kt`: nome, escala, fabricante e veículo real; «não informado» nos campos vazios; lista com foto e contagem; marcador neutro em variante sem foto; selo da variante de origem; estado vazio com ação; modelo inexistente com «Voltar»; modelo arquivado sem ações de edição/adição (depende de T811). **Aceite**: FR-807–FR-810, FR-812, FR-816, FR-817 e FR-819 provados em tela; nenhuma asserção de teste existente alterada. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailScreenTest`. **Janela**: C. **Evidência (2026-11-30)**: `Starting 19 tests on hw_test(AVD) - 16`; `hw_test(AVD) - 16 Tests 19/19 completed. (0 skipped) (0 failed)`; `BUILD SUCCESSFUL in 2m 24s`, `EXIT=0` (log `build-logs/t813-t814-connected.log`). No XML consolidado, `ModelDetailScreenTest` → 8 casos, `failures="0" errors="0" skipped="0"`.

- [x] T814 Ajustar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/CatalogScreenTest.kt`: o toque no cartão entrega `modelId` e `variantId` ao mesmo tempo e abre a tela do modelo; «Ver exemplares» continua no destino de exemplares; «Editar modelo» abre o formulário, provando que as duas rotas `catalog/model/...` não colidem (depende de T812). **Aceite**: asserção mais forte que a anterior, nunca afrouxada (FR-833); colisão de rotas coberta (FR-805). **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogScreenTest`. **Janela**: C. **Evidência (2026-11-30)**: `Starting 19 tests on hw_test(AVD) - 16`; `19/19 completed. (0 skipped) (0 failed)`; `BUILD SUCCESSFUL in 2m 24s`, `EXIT=0` (log `build-logs/t813-t814-connected.log`). `CatalogScreenTest` → 11 casos, `failures="0" errors="0" skipped="0"`, incluindo o toque que entrega `modelId` + `variantId` e a checagem de que `ModelDetail.route` não colide com `ModelForm.route`.

**Checkpoint**: US1 entregue — o nível «modelo» existe e é alcançável pelo acervo.

---

## Phase 4: US2 (P2) — Corrigir os dados do modelo a partir da própria tela

**Goal**: «Editar modelo» na tela do modelo, com volta, dados atualizados e confirmação.

**Independent Test**: abrir um modelo pela tela nova, acionar «Editar modelo», alterar o nome e salvar; conferir o novo nome no cabeçalho e na volta ao acervo.

- [x] T815 Acrescentar «Editar modelo» ao cabeçalho e o retorno com confirmação (D-09): botão no `ModelDetailScreen` emitindo `onEditModel(modelId)`, callback ligado em `AppNavHost` para `Destination.ModelForm.routeFor(modelId)`, e a tela lendo `previousBackStackEntry.savedStateHandle[RouteArgs.INCOMPLETE_MESSAGE]` para exibir snackbar com `incomplete_model_updated` (depende de T811, T812). **Aceite**: nenhum campo do formulário é duplicado na tela (FR-831); rótulo reutiliza `incomplete_edit_model`; nome e escala atualizados chegam pelo `Flow` do modelo, sem recarga manual (FR-820); mensagem visível só quando há retorno com sucesso. **Teste**: T816. **Janela**: C/M/E, F. **Evidência (2026-11-30)**: `:app:compileDebugKotlin` e `:app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL in 36s`, `EXIT=0` (log `build-logs/t815-t818-compile.log`); o retorno com confirmação foi exercitado de ponta a ponta por T816, verde no emulador.

- [x] T816 Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailEditFlowTest.kt`: abrir o modelo pelo acervo, acionar «Editar modelo», alterar o nome, salvar, voltar e conferir nome novo no cabeçalho, confirmação visível, lista de variantes e contagens inalteradas e nome novo também no acervo (depende de T815). **Aceite**: FR-804, FR-806, FR-820 e o cenário 4 da US2 provados; nenhum registro recriado (mesmos ids de variante); nenhuma edição de esquema. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailEditFlowTest`. **Janela**: C. **Evidência (2026-11-30)**: `Starting 5 tests on hw_test(AVD) - 16`; `BUILD SUCCESSFUL in 45s`, `EXIT=0` (log `build-logs/t816-t818-connected2.log`); XML consolidado `tests="5" failures="0" errors="0" skipped="0"`, com 1 caso de `ModelDetailEditFlowTest`. Iteração registrada: `build-logs/t816-t818-connected.log` → `EXIT=1`, porque a snackbar real é «Modelo atualizado.» (com ponto) e a espera usava o texto sem ponto; a asserção passou a esperar a string completa.

**Checkpoint**: US2 entregue — editar o modelo deixou de depender da lista de exemplares.

---

## Phase 5: US3 (P3) — Agir sobre a variante sem passar pelo acervo

**Goal**: cada linha de variante oferece «Editar variante», «Adicionar exemplar» e a abertura da lista de exemplares.

**Independent Test**: a partir da tela do modelo, adicionar um exemplar a uma variante, voltar e conferir que só a contagem daquela linha aumentou.

- [x] T817 Acrescentar as ações por linha em `ModelDetailScreen.kt`: `onEditVariant(variantId)` → `Destination.VariantEdit`, `onAddExemplar(variantId)` → `Destination.AddExemplar` e toque no corpo do cartão → `Destination.ExemplarList`, com os botões **fora** da área `clickable` e em `FlowRow` para não cortar com fonte 200% (D-06) (depende de T811). **Aceite**: alvos distintos e ≥ 48 dp (FR-813–FR-815, FR-825); tocar numa ação não abre os exemplares por engano; nenhuma navegação disparada pelo estado; rótulos `model_detail_edit_variant`/`catalog_open_exemplars` (IV.1). **Teste**: T819, T820, T821. **Janela**: C/M/E, F, P. **Evidência (2026-11-30)**: `:app:compileDebugKotlin` → `BUILD SUCCESSFUL in 36s`, `EXIT=0` (log `build-logs/t815-t818-compile.log`); as ações por linha já existem desde T811 (botões fora da área `clickable`, em `FlowRow`). A prova comportamental desta tarefa está nas tarefas T819–T821. **Tarefa reaberta em 2026-11-30** e fechada em 2026-11-30: T819 (`Starting 11 tests`, `failures="0"`), T820 e T821 verdes no emulador provam as ações por linha, a adaptação e a acessibilidade (log `build-logs/t819-t821-connected8.log`, `BUILD SUCCESSFUL in 1m 5s`, `EXIT=0`).

- [x] T818 Acrescentar «Ver modelo» à lista de exemplares (D-08): `onOpenModel: (modelId: String) -> Unit = {}` e `TextButton` com `model_detail_view_model` ao lado do «Editar modelo» existente em `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarListScreen.kt`, ligado em `AppNavHost` para `ModelDetail.routeFor(modelId)` — **reutilizando** a entrada criada em T812, sem duplicar destino nem `navArgument`; ajustar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarNegotiationResponsiveTest.kt` para exigir os dois botões visíveis e acionáveis (depende de T809, T812). **Aceite**: «Editar modelo» não é removido nem movido (FR-803); `ExemplarListUiState` não muda de assinatura; nenhum destino novo. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ExemplarNegotiationResponsiveTest`. **Janela**: C/M/E, F, P. **Evidência (2026-11-30)**: `Starting 5 tests on hw_test(AVD) - 16`; `BUILD SUCCESSFUL in 45s`, `EXIT=0` (log `build-logs/t816-t818-connected2.log`); XML consolidado `tests="5" failures="0" errors="0"`, com 4 casos de `ExemplarNegotiationResponsiveTest` (3 existentes + `listaMostraVerModeloEEditarModeloEmTodasAsJanelas`), todos verdes. Iteração registrada: no primeiro run (`build-logs/t816-t818-connected.log` → `EXIT=1`) o alvo de «Disponibilidade» mediu 83 px contra 126 px mínimos porque o cartão ficou parcialmente fora da janela com o cabeçalho maior — o teste passou a rolar até a ação antes de medir.

- [x] T819 Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailActionsTest.kt`: «Editar variante» abre a edição daquela variante; «Adicionar exemplar» abre o cadastro rápido; toque na linha abre os exemplares; após adicionar um exemplar e voltar, só a contagem daquela linha aumenta; após editar cor/ano, a linha reflete o novo estado; tocar em «Adicionar exemplar» não dispara outra navegação (depende de T817). **Aceite**: FR-813, FR-814, FR-815, FR-820 e SC-804 provados; nenhuma linha vizinha alterada; sem recarga manual. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailActionsTest`. **Janela**: C. **Evidência (2026-11-30)**: as três classes de teste rodaram juntas no `hw_test(AVD) - 16` — `Starting 11 tests`, `BUILD SUCCESSFUL in 1m 5s`, `EXIT=0` (log `build-logs/t819-t821-connected8.log`); no XML consolidado, `ModelDetailActionsTest` = 4 casos (3 de ação + recriação) e `failures="0" errors="0" skipped="0"`. Observação registrada: o botão de adicionar exemplar usa o rótulo real `exemplars_add` («+ Exemplar»), reutilizado da lista de exemplares; a tarefa descreve a ação como «Adicionar exemplar».

**Checkpoint**: US3 entregue — a tela é o hub do modelo.

---

## Phase 6: US4 (P4) — A tela se adapta à janela, ao tema e à fonte

**Goal**: comportamento declarado e verificado em cada classe de janela, nos dois temas e com fonte ampliada.

**Independent Test**: renderizar a tela em 360 dp, 700 dp e 1.000 dp, nos dois temas e com fonte 200%, sem corte, sobreposição ou rolagem horizontal.

- [ ] T820 Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailResponsiveTest.kt`, usando `WindowSizeFrame`/`WindowSizeRule`/`DeviceWindow` já existentes: 360/700/1.000 dp em retrato e paisagem, fonte 100% e 200%, temas claro e escuro; conferir coluna única na compacta, colunas na média/expandida, largura de leitura limitada no cabeçalho, ausência de corte/sobreposição/rolagem horizontal e ações alcançáveis; rotação preservando modelo e variante destacada (depende de T811, T817). **Aceite**: FR-821, FR-822, FR-823 e FR-827 e SC-805 provados; nenhum `DisplayMetrics` usado para decidir colunas (VII.3); falha em qualquer combinação mantém a tarefa aberta. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailResponsiveTest`. **Janela**: C/M/E, F, P. **Evidência (2026-11-30)**: `ModelDetailResponsiveTest` = 1 caso com as 16 combinações (360/700/1.000 dp + paisagem 640 × 360 dp × fontes 100%/200% × temas claro/escuro), `failures="0"`, dentro de `Starting 11 tests` / `BUILD SUCCESSFUL in 1m 5s` / `EXIT=0` (log `build-logs/t819-t821-connected8.log`). A recriação de janela (FR-812, FR-827) foi movida para `ModelDetailActionsTest.recriacaoDaJanelaPreservaModeloEVarianteDestacada`, porque `createAndroidComposeRule<MainActivity>` não aceita `setContent` do `WindowSizeFrame`; a prova é a mesma e está no mesmo XML. A falha inicial em 600–651 dp revelou que `minItemSize = 320.dp` contrariava FR-822, corrigido em `ModelDetailScreen.kt` (ver nota em T811).

- [ ] T821 Garantir e provar acessibilidade em `ModelDetailScreen.kt`: descrição semântica da miniatura derivada de modelo, cor e ano (`catalog_thumbnail_photo`), rótulos legíveis por TalkBack nos botões («Editar variante», «Adicionar exemplar», «Editar modelo», «Ver modelo»), alvos ≥ 48×48 dp e ordem de foco cabeçalho → variantes → ações; criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailAccessibilityTest.kt` com asserções de semântica e de tamanho mínimo de alvo (depende de T817). **Aceite**: FR-825, FR-826 e VII.10 provados; estado nunca depende só de cor (IV.6); nenhuma descrição repetida ou vazia. **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.ModelDetailAccessibilityTest` + `:app:lintDebug`. **Janela**: C, F. **Evidência (2026-11-30)**: `ModelDetailAccessibilityTest` = 6 casos, `failures="0"` no XML consolidado de `Starting 11 tests` / `BUILD SUCCESSFUL in 1m 5s` / `EXIT=0` (log `build-logs/t819-t821-connected8.log`): miniatura com `catalog_thumbnail_photo`, rótulos dos quatro botões, alvo ≥ 48×48 dp (`Editar modelo`, `Editar variante`, `+ Exemplar`, `Ver modelo`), selo e destaque como texto e cabeçalho antes da lista. O `lintDebug` de T802 (0 erros, 37 avisos) continua sendo a evidência de lint; a tarefa não introduziu texto literal.

**Checkpoint**: US4 entregue — a tela nasce adaptável e acessível, não presa a um tamanho.

---

## Phase 7: Polish (transversal)

**Propósito**: fechar lint, regressão e as metas não funcionais, com evidência.

- [x] T822 Rodar lint e as suítes de unidade de todos os módulos afetados: `./gradlew :app:lintDebug :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest`. **Aceite**: `lintDebug` sem `HardcodedText`, sem erro novo de acessibilidade e sem `UnusedResource` das chaves de T802; 0 falhas nas suítes; nenhum teste removido, ignorado ou afrouxado (FR-833); qualquer falha pré-existente registrada nominalmente, nunca atribuída à feature. **Teste**: saída dos comandos anexada à evidência. **Janela**: não se aplica. **Evidência (2026-11-30)**: `./gradlew :app:lintDebug :core:domain:test :app:testDebugUnitTest --rerun` → `BUILD SUCCESSFUL in 47s`, `EXIT=0` (log `build-logs/t822-lint-unit2.log`); lint novo em `app/build/reports/lint-results-debug.txt`: `0 errors, 24 warnings`, `HardcodedText` = 0 ocorrências e nenhuma das chaves `model_detail_*` em `UnusedResources` (as 37 advertências de T802 incluíam as 14 chaves ainda não usadas). Suítes: `:core:domain:test` 82 testes/0 falhas; `:app:testDebugUnitTest` 136/0. A rodada completa `:core:data:testDebugUnitTest` (log `build-logs/t822-lint-unit.log`) deu `233 tests completed, 4 failed`, com as **4 falhas ambientais pré-existentes da Fase 1**: `DataControlRepositoryTest` (3 casos de armazenamento/exclusão) e `RestorePerformanceTest.restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos` (`SQLiteConstraintException`/`DomainError.Storage`); `MigrationTest` = 10/0. Nenhum teste foi removido, ignorado ou afrouxado.

- [x] T823 Fechamento de regressão e de escopo: `./gradlew :app:connectedDebugAndroidTest` (suíte instrumentada completa, incluindo `ModelDetailScreenTest`, `ModelDetailEditFlowTest`, `ModelDetailActionsTest`, `ModelDetailResponsiveTest`, `ModelDetailAccessibilityTest`, `CatalogScreenTest` e `ExemplarNegotiationResponsiveTest` ajustados) + `git diff` de `app/build.gradle.kts`, `gradle/libs.versions.toml`, `AppDatabase.kt`, manifest e `core/domain` comprovando **ausência** de esquema, migração, dependência, `applicationId`, `app_name` e regra de identificação alterados (FR-828, FR-829, SC-807); `MigrationTest` verde. **Aceite**: 0 falhas; nenhuma permissão, chamada externa ou telemetria nova (NFR-803); SC-802 e SC-806 provados pela suíte; nenhum arquivo proibido no `git diff --stat`; `core/domain` mudou apenas em `VariantSummary.modelId` e nas três assinaturas de leitura; nenhum teste alterado para passar. **Teste**: `git diff --stat` anexado + saída da suíte. **Janela**: C/M/E, F, P. **Evidência parcial (2026-11-30)**: suíte completa `Starting 300 tests on hw_test(AVD) - 16` → `298` verdes e `2 failure(s)`, `BUILD FAILED in 18m 45s`, `EXIT=1` (log `build-logs/t823-connected-full2.log`). As duas falhas são de `br.com.diecastcollector.ui.components.DialogInsetsResponsiveTest` (fechar com 40,0 × 40,0 dp medindo `39,99999` em `Float` contra `>= 40f`), arquivo **intocado** (`git diff HEAD -- app/src/.../ui` vazio, teste de 2026-11-29) e fora do escopo da spec; reproduzido isolado em `build-logs/t823-dialog-connected.log`. Todas as classes da spec 010 passaram, inclusive `ModelDetailPerformanceTest`. Regressões de D-07 corrigidas: `CatalogFlowTest`, `CatalogFlowExpandedTest`, `CadastroToquesTest` (8 → 9 toques) e `DemoRecordingTest` (verdes em `build-logs/t823-demo-connected.log`, `EXIT=0`). Escopo: `git status --short` de `app/build.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml` e `AppDatabase.kt` vazio; `core/domain` só com `VariantSummary.modelId` + 3 assinaturas de leitura (mais testes). `git diff --stat` em `build-logs/t823-diff-stat.txt`. **Fechamento (2026-11-30)**: causa do diálogo corrigida no componente, não no teste — o `IconButton` do Material 3 mede 40 dp por padrão e passou a `Modifier.size(48.dp)` em `MediaDialogScaffold.kt` (o afastamento de 8 dp saiu para um `Box` invólucro). `DialogInsetsResponsiveTest` isolado → `Starting 2 tests`, `BUILD SUCCESSFUL in 34s`, `EXIT=0` (log `build-logs/t823-dialog-fix2.log`). Suíte completa refeita → `Starting 300 tests on hw_test(AVD) - 16`, `BUILD SUCCESSFUL in 18m 35s`, `EXIT=0`, XML consolidado `tests="300" failures="0"`, `0` linhas `FAILED` (log `build-logs/t823-connected-full3.log`). Nenhum teste foi alterado nesta correção; SC-802, SC-806 e SC-807 ficam provados por esta execução.

- [x] T824 Medir a abertura da tela com 50 variantes (NFR-801, meta provisória de R.7): instrumentar a carga do modelo e da lista, medir no aparelho de referência com comando reproduzível e registrar número, aparelho e data. **Aceite**: número medido e registrado, ou meta declarada **não verificada** — nunca aprovada sem medição (V.8); a lista continua carregada sob demanda em `LazyVerticalGrid`, sem trabalho na thread principal (NFR-802); SC-803 comprovado pela consulta única de T804/T808, não por inspeção visual. **Teste**: medição reproduzível + registro em `docs/validacao.md`. **Janela**: C, E. **Evidência (2026-11-30)**: instrumentado em `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ModelDetailPerformanceTest.kt`; `:app:compileDebugAndroidTestKotlin` → `BUILD SUCCESSFUL in 42s`, `EXIT=0` (log `build-logs/t824-compile.log`); `:app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=...ModelDetailPerformanceTest` → `Starting 1 tests`, `BUILD SUCCESSFUL in 23s`, `EXIT=0`, XML `tests="1" failures="0"` (log `build-logs/t824-connected2.log`). Medida no emulador `hw_test(AVD) - 16` (16 KB page, Android 16) em 2026-11-30, lida do logcat: `NFR-801/SC-803: consulta única de 50 variantes em 6ms` e `NFR-801: abertura da tela com 50 variantes em 609ms (meta provisória < 1000ms) — CUMPRIDA`. **Limitações**: emulador por software não é aparelho de referência; a abertura inclui composição + consulta, com uma abertura de aquecimento antes da medida; a lista segue `LazyVerticalGrid` e só compõe os cartões visíveis (asserção do próprio teste).

---

## Dependências & ordem de execução

### Dependências de fase

- **Phase 1 (Setup)**: sem dependência — T801 primeiro, T802 em paralelo.
- **Phase 2 (Foundational)**: depende de T801/T802 — **bloqueia** todas as histórias.
  - T803 ∥ T804 ∥ T805 ∥ T809; T806 depois de T804/T805; T807 depois de T806; T808 depois de T807.
- **Phase 3 (US1)**: depois do checkpoint da Fase 2. T810 depois de T806/T807; T811 depois de T810; T812 depois de T811; T813 depois de T811; T814 depois de T812.
- **Phase 4 (US2)**: depois de US1 (T815 depende de T811/T812); T816 depois de T815.
- **Phase 5 (US3)**: depois de US1. T817 depois de T811; T818 independente de T817, mas depois de T812 (reutiliza a entrada do destino no `NavHost`); T819 depois de T817.
- **Phase 6 (US4)**: depois de US3 (T820 depende de T811/T817; T821 de T817).
- **Phase 7 (Polish)**: depois das histórias que se decidir entregar.

### Dependências entre histórias

| História | Depende de | Observação |
|---|---|---|
| US1 (P1) | Fase 2 | entrega valor sozinha: nível «modelo» alcançável pelo acervo |
| US2 (P2) | US1 | «Editar modelo» precisa do cabeçalho para exibir o resultado |
| US3 (P3) | US1 | as ações por linha precisam da lista de variantes |
| US4 (P4) | US1, US3 | mede e estressa a tela já completa |

### Oportunidades de paralelismo

- Fase 2: T803 (domínio) ∥ T804 (DAO de variantes) ∥ T805 (DAOs de modelo/veículo) ∥ T809 (rota), com T806→T807→T808 em série.
- Fase 3: T813 (teste de tela) pode ser escrito junto de T811; T814 (ajuste do catálogo) corre em paralelo com T813.
- Fase 5: T818 («Ver modelo») não depende de T817, mas depende de T812 — as duas tarefas editam `AppNavHost.kt`, então não rodam no mesmo trilho.
- Fase 7: T822 (lint + unidade) ∥ T824 (medição), com T823 por último.

---

## Exemplo de execução paralela

```bash
# Fase 2 — quatro trilhos independentes
Trilho A: T803 (VariantSummary.modelId)
Trilho B: T804 → T806 → T807 → T808 (projeção por modelo → domínio → impl → testes)
Trilho C: T805 → T806 (observeById, findById)
Trilho D: T809 (Destination.ModelDetail)

# Fase 5 — tela e entrada pela lista de exemplares em paralelo
Trilho A: T817 → T819 (ações da variante + teste)
Trilho B: T818 (Ver modelo na lista de exemplares)

# Fase 7 — verificação independente
Trilho A: T822 (lint + unidade)   Trilho B: T824 (medição NFR-801)
Depois: T823 (regressão completa + git diff)
```

---

## Estratégia de implementação

### MVP primeiro (US1 apenas)

1. Fase 1 + Fase 2 completas (dados, contratos de leitura, rota).
2. Fase 3 (T810–T814).
3. **Parar e validar**: cartão do acervo abre o modelo, variantes com foto/contagem, destacada identificada, estados vazio/não encontrado/arquivado, «Editar modelo» em 2 toques.
4. O MVP já cria o nível de navegação que hoje não existe — é o valor central da spec.

### Entrega incremental

1. Setup + Foundational → dados e rota prontos, nenhuma tela nova.
2. US1 → validar → o modelo é um destino (MVP).
3. US2 → validar → corrigir o modelo a partir da tela, com confirmação.
4. US3 → validar → a tela vira hub da variante, com «Ver modelo» também na lista de exemplares.
5. US4 → validar → classes de janela, temas, fonte 200%, TalkBack e rotação.
6. Polish → lint, regressão, `git diff` de escopo e medição de NFR-801.

### Regras de execução

- Nenhuma tarefa altera esquema, migração, rota existente, dependência, `applicationId` ou `app_name` (FR-828).
- Toda tarefa de código termina com `./gradlew :app:compileDebugKotlin` (ou o módulo afetado) verde e sem `lintDebug` novo.
- Teste que falha é corrigido na causa; nenhum `@Ignore`, nenhum teste removido e nenhuma asserção enfraquecida (V.4, FR-833).
- Evidência só com a saída real dos comandos; teste instrumentado não executado é declarado **não executado**, nunca aprovado.
- Commit apenas quando o usuário pedir, ao fim de um bloco lógico.

---

## Notas

- `[P]` = arquivos diferentes, sem dependência pendente.
- `[USn]` mapeia a tarefa à história da spec, para rastreabilidade no G5.
- O maior risco da feature é a colisão entre `catalog/model/{modelId}` (formulário) e `catalog/model/{modelId}/detail` (leitura): coberta por T809 e exercitada em T814.
- A mudança de destino do cartão do acervo (D-07/FR-802) é a decisão de maior impacto: `AddExemplar` deixa de abrir no toque do cartão e passa a um toque na linha da variante (T817). Reverter é uma linha no `NavHost` (rollback do plano).
- A projeção de variantes existe **uma vez** (constantes no DAO + `toSummary()` no repositório); duplicá-la em memória contrariaria SC-803 e FR-830.
