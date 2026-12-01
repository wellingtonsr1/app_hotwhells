# Implementation Plan: Pesquisa integrada ao Catálogo

**Branch**: `011-pesquisa-integrada-catalogo` | **Date**: 2026-12-01 | **Spec**: [`spec.md`](./spec.md)

**Input**: especificação `011-pesquisa-integrada-catalogo` (Draft, FR-901–FR-937, NFR-901–NFR-906, SC-901–SC-916) e Constituição v1.3.0.

> **Natureza desta fase**: planejamento. Nenhum arquivo de produção foi alterado. As tarefas detalhadas virão em `tasks.md`; este documento fixa abordagem, arquivos, contratos, ordem e critérios de verificação.

> **Scripts do Spec Kit**: `.specify/scripts/powershell/setup-plan.ps1` não pôde ser executado (`pwsh` não está instalado neste ambiente). Os dados que ele produziria foram derivados do estado real: `FEATURE_SPEC = specs/011-pesquisa-integrada-catalogo/spec.md`, `IMPL_PLAN = specs/011-pesquisa-integrada-catalogo/plan.md`, `FEATURE_DIR = specs/011-pesquisa-integrada-catalogo`, branch lógica `011-pesquisa-integrada-catalogo` (o repositório está em `main`, e a feature segue o padrão documental das specs 001–010 — sem branch Git própria). `.specify/extensions.yml` não existe, então não há hooks pré ou pós-plano.

## Summary

A spec pede que a pesquisa do Catálogo aconteça **na própria tela**, em tempo real, sem navegar para a tela Busca. O Catálogo já lista variantes com miniatura, contagem e navegação; a Busca já tem o mecanismo de correspondência textual por FTS. A implementação é de **apresentação e estado**, sem esquema, migração, dependência, consulta nova ou regra de negócio nova.

Quatro frentes, todas verificadas no código:

1. **Correspondência**: reutilizar `SearchRepository.variantIds(term, limit)`, que consulta a FTS `search_index` com os mesmos critérios da Busca (termo parcial, sem acento, prefixo). O resultado é um conjunto de ids de variante; a lista do Catálogo é filtrada em memória, preservando a ordem e a apresentação existentes.
2. **Estado reativo**: `CatalogViewModel` ganha o termo, o estado aberto/fechado do campo e um pipeline `debounce → flatMapLatest → variantIds`, combinado com as variantes já observadas. A consulta é cancelada a cada novo termo e refeita quando o acervo muda, sem perder a atualização após edição.
3. **Interface**: a lupa revela um campo na área superior; enquanto aberto, o campo substitui a linha do título. Ações separadas de limpar e encerrar, foco no campo e retorno à lupa, alvos de 48 dp, largura de leitura limitada nas janelas maiores e estado de "nenhum resultado" distinto do acervo vazio.
4. **Preservação da Busca**: a lupa deixa de navegar para a tela Busca; como o código atual tem **apenas esse ponto de entrada**, o campo ganha a ação «Busca avançada», que abre a tela Busca existente sem alterá-la. Sem isso, filtros, ordenação e modos de visualização ficariam inalcançáveis (FR-922).

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies atuais**: Compose BOM `2025.01.00`, Navigation Compose, Hilt 2.53.1, Room 2.6.1, kotlinx-coroutines; `AdaptiveGrid`, `VariantCard`, `OutlinedTextField`, `LocalWindowSizeClass` e `ItemThumbnail` já existentes

**Nova dependência**: **nenhuma** (R.4, R.5)

**Storage**: Room **v4**, **nenhuma migração**. Reuso da tabela FTS4 `search_index` e da consulta `SearchIndexDao.searchVariantIds`; nenhuma coluna, índice, tabela ou DAO novo

**Testing**: JUnit4 + fakes em `app/src/test` para o ViewModel; Compose UI Test em `app/src/androidTest` com `WindowSizeFrame`, `StateRestorationTester` e `createComposeRule`; `SearchRepositoryTest` existente cobre `variantIds` (parcial e vazio); `SearchScreenTest` existente deve permanecer verde

**Target Platform**: Android `minSdk 26`, `targetSdk 36`; celular (a partir de 360 dp), tablet e dobrável; retrato e paisagem

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`, `benchmark`)

**Performance Goals**: resultados em até **300 ms** para o volume de referência de 10.000 exemplares (NFR-901, meta provisória R.7); **1** consulta FTS por pausa de digitação (e novamente quando o acervo muda durante a pesquisa), com cancelamento das anteriores (NFR-905); **1** consulta de catálogo compartilhada entre a lista e o gatilho de busca (sem duplicar a consulta existente)

**Constraints**: offline (VI.10); pt-BR com textos em `strings.xml` (IV.1, FR-926); sem esquema, migração, `applicationId` ou dependência (FR-924); suíte existente verde sem afrouxar testes (FR-927, V.4); classes de janela compacta/média/expandida (VII.2, VII.14); toque mínimo 48 dp e TalkBack (IV.6, VII.10); estado preservado em rotação/recriação de janela, mas não entre sessões (FR-905 e edge case de processo encerrado)

**Scale/Scope**: 37 FRs, 6 NFRs, 16 SCs; **3 arquivos de produção** (`CatalogViewModel.kt`, `CatalogScreen.kt`, `AppNavHost.kt`) + `strings.xml`; **4 arquivos de teste** novos/estendidos — `CatalogSearchViewModelTest.kt` em JVM e `CatalogSearchScreenTest.kt`, `CatalogSearchFlowTest.kt` e `CatalogSearchPerformanceTest.kt` instrumentados — mais os dublês em `CatalogSearchFakes.kt`; `SearchScreen.kt`, `SearchViewModel.kt`, `SearchRepository*` e o banco **não mudam**

## Constitution Check

*GATE: passa antes da Fase 0 e é revalidado após o desenho.*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| I.1–I.2 (modelo → variante → exemplar) | A pesquisa só **lê** os ids de variante já indexados; nenhuma entidade é criada, fundida ou reordenada | PASSA |
| I.4 (identificador estável) | O filtro usa `variantId` já existente; a lista e a chave dos itens não mudam | PASSA |
| I.9 (desconhecido é `NULL`/«não informado») | Nenhum campo novo de dado; termo vazio não vira valor de negócio | PASSA |
| II.2 (regra no domínio) | O ViewModel só combina leituras e aplica um filtro de apresentação; a correspondência continua no repositório de busca | PASSA |
| II.4 (SQL parametrizado) | Nenhum SQL novo; a consulta FTS existente usa `MATCH :query` com sanitização de tokens | PASSA |
| II.5 (sem duplicação) | Reuso de `variantIds`, `AdaptiveGrid`, `VariantCard`, `ItemThumbnail`, `OutlinedTextField` e textos existentes; nenhuma segunda busca ou cartão | PASSA |
| II.6 (testável sem UI) | ViewModel testado em JVM com fakes; UI testada com estado hoisted, sem Hilt | PASSA |
| IV.3 (exemplares ≠ modelos) | A lista continua sendo de variantes; nenhuma contagem ou cartão de exemplar é introduzido | PASSA |
| IV.4/IV.6 (feedback, acessibilidade) | Estado de nenhum resultado com ação; rótulos em ícones; foco no campo e retorno à lupa; alvos ≥ 48 dp | PASSA |
| IV.7 (estado em interrupção) | ViewModel sobrevive a rotação/redimensionamento; processo encerrado volta ao estado normal, como a spec exige | PASSA |
| V.1/V.2/V.4/V.10 (verificação) | Testes JVM + instrumentados por classe de janela; nenhum teste removido ou afrouxado | PASSA |
| VI.10 (offline) | FTS local; nenhuma chamada externa, permissão ou telemetria | PASSA |
| VII.2/VII.5/VII.7/VII.8/VII.9/VII.10/VII.14 (interface) | Campo adaptativo, sem corte/rolagem horizontal; largura de leitura limitada; insets do teclado; tema e fonte ampliada; identidade do Catálogo | PASSA |
| R.7/R.12 (volume, thread) | Consulta FTS indexada fora da thread principal; debounce + cancelamento; lista sob demanda no `LazyVerticalGrid` | PASSA |
| R.4/R.5 (decisão e dependência) | Nenhuma dependência; decisões de entrada, estado e pipeline registradas aqui e na spec | PASSA |

Sem violações a justificar em *Complexity Tracking*.

## Project Structure

### Documentação (esta feature)

```text
specs/011-pesquisa-integrada-catalogo/
├── spec.md              # requisitos (4 histórias, FR-901…FR-937)
├── plan.md              # este documento
├── checklists/
│   └── requirements.md  # validação de qualidade da spec (já existente)
└── tasks.md             # Fase 2 (/speckit-tasks)
```

Não há `research.md`, `contracts/` nem `data-model.md` separados: todas as dúvidas técnicas foram resolvidas em inspeção de código e estão registradas nas seções **Decisões técnicas** e **Contrato de dados e comportamento** abaixo, no mesmo formato enxuto adotado pelas specs 009 e 010. Não existe interface externa (API, CLI, formato de arquivo) a contratar; o contrato desta feature é de estado, consulta reutilizada e apresentação.

### Código (estrutura existente)

```text
app/src/main/java/br/com/diecastcollector/
├── feature/catalog/
│   ├── CatalogViewModel.kt   # + query/searchOpen, + pipeline de correspondência, + ações
│   └── CatalogScreen.kt      # + campo inline, + limpar/encerrar/Busca avançada, + nenhum resultado
├── navigation/AppNavHost.kt  # lupa deixa de navegar; + onAdvancedSearch para a rota existente
app/src/main/res/values/strings.xml  # + textos do campo, ações e nenhum resultado
app/src/test/java/br/com/diecastcollector/feature/catalog/
├── CatalogSearchViewModelTest.kt    # NOVO: filtro, debounce, limpar/encerrar, reatividade
└── CatalogSearchFakes.kt            # NOVO: FakeVariantRepository, FakeCarModelRepository, FakeSearchRepository
app/src/androidTest/java/br/com/diecastcollector/
├── CatalogSearchFlowTest.kt         # NOVO: resultado → detalhe, volta preservando termo, navegação inferior
└── feature/catalog/
    ├── CatalogSearchScreenTest.kt       # NOVO: campo, ações, nenhum resultado, classes de janela
    ├── CatalogSearchPerformanceTest.kt  # NOVO: medição de NFR-901 com 10.000 exemplares
    └── CatalogScreenTest.kt             # inalterado na assinatura; cobre a regressão do estado fechado
```

**Structure Decision**: mantém a arquitetura atual (II.1–II.4, VII.13). A feature fica no módulo de feature já existente (`feature/catalog`), porque compartilha estado, listagem e navegação com o Catálogo. Nenhum módulo, rota ou tela nova. A tela Busca e o mecanismo de busca permanecem onde estão.

## Decisões técnicas

### D-01 — Reuso de `SearchRepository.variantIds` como única fonte de correspondência

`SearchRepository` já expõe `suspend fun variantIds(query: String, limit: Int = 50): List<String>`. A implementação usa a FTS4 `search_index` com `MATCH :query LIMIT :limit`, e `toFtsMatch` transforma `"skyline r34"` em `"skyline* r34*"` (termo parcial, ordem livre, sem acento). É exatamente o critério da Busca (FR-935).

O Catálogo passa a chamar:

```kotlin
searchRepository.variantIds(term, limit = CATALOG_SEARCH_LIMIT).toSet()
```

com `CATALOG_SEARCH_LIMIT = 20_000` — acima do volume de referência de 10.000 exemplares e compatível com a lista de variantes que o Catálogo já carrega inteira. O limite não é uma regra de negócio; é uma proteção de consulta. Se o acervo crescer além dele, a medição de R.7 e o teste de volume devem reavaliar o valor.

**Por que não `observeResults`**: a Busca devolve **exemplares** (`SearchResultItem`), com filtros de situação e cartão próprios. O Catálogo lista **variantes**, inclusive as que ainda não têm exemplar. Usar `observeResults` perderia variantes sem exemplar e traria o cartão errado (D-03 da spec).

**Por que não uma consulta nova em `ItemDao`**: duplicaria o critério textual (FTS, prefixo, acento) e o SQL do Catálogo; a spec proíbe uma segunda implementação de pesquisa (FR-923, II.5). Nenhum arquivo de `core:domain` ou `core:data` muda.

**Por que filtrar em memória**: a lista de variantes já está carregada e ordenada pelo Catálogo; filtrar por `variantId` preserva a ordem, a chave dos itens, a miniatura e a contagem. A alternativa — uma consulta SQL que já devolvesse a projeção filtrada — exigiria uma nova consulta com o mesmo `SELECT` do Catálogo e não traria ganho para o volume atual.

### D-02 — Preservar o acesso à tela Busca com «Busca avançada»

**Fato verificado no código (2026-12-01)**: a lupa do Catálogo é o **único** ponto de entrada da tela Busca em produção (`AppNavHost.kt:426`); não há aba, atalho ou outro `navigate(Destination.Search.route)`. Se a lupa passar a abrir o campo inline e essa navegação for simplesmente removida, a tela Busca — com filtros, ordenação e modos de visualização — fica inalcançável. Isso contraria FR-922 e a própria justificativa da D-01 da spec.

**Decisão**: o campo inline ganha uma ação **«Busca avançada»** — **FR-938**, requisito de primeira classe na spec — (ícone `Icons.Filled.FilterList`, já disponível por `material-icons-extended`, content description `catalog_search_advanced`). Ela chama `onAdvancedSearch`, que o `AppNavHost` liga à rota existente `Destination.Search.route`. A tela Busca, seu ViewModel, seus filtros, sua ordenação e seus modos **não mudam**.

**Por que essa é a menor alteração**: um `IconButton` de 48 dp no campo, um callback e uma string. Não move filtros para o Catálogo, não duplica controles e não cria rota. Preserva o comportamento atual da Busca e dá ao usuário um caminho explícito para os recursos que a busca inline não oferece.

**Alternativa rejeitada**: manter a lupa navegando para a Busca. Contraria FR-901/FR-902 e o pedido central.

**Alternativa rejeitada**: remover a tela Busca. Contraria FR-922 e o pedido explícito de preservá-la.

**Alternativa rejeitada**: abrir a Busca por toque longo na lupa. Não é descobrível nem acessível por TalkBack/D-pad.

**Alternativa rejeitada**: levar o termo digitado para a Busca. Exigiria um argumento novo na rota e mudança no `SearchViewModel`; é escopo separado e não é pedido pela spec. A ação abre a Busca no estado atual dela.

### D-03 — Estado no ViewModel, sem `SavedStateHandle`

`query` e `searchOpen` são `MutableStateFlow` no `CatalogViewModel`:

```kotlin
private val query = MutableStateFlow("")
private val searchOpen = MutableStateFlow(false)
```

O ViewModel é escopado ao `NavBackStackEntry` do Catálogo; sobrevive a rotação, redimensionamento e recriação da janela, que é o que FR-905 pede. **Não** usar `SavedStateHandle`: ele persistiria o termo através de morte de processo, e o edge case da spec diz que, ao reabrir após processo encerrado em segundo plano, o Catálogo volta ao estado normal e o termo não é persistido entre sessões.

**Ações**:

| Ação | Efeito |
|---|---|
| `onOpenSearch()` | `searchOpen = true`; não limpa o termo (na prática ele já está vazio após encerrar) |
| `onQueryChange(value)` | `query = value` |
| `onClearSearch()` | `query = ""`; campo continua aberto e focado |
| `onCloseSearch()` | `searchOpen = false` e `query = ""`; cabeçalho normal volta; teclado é escondido na tela |

**Por que não `SavedStateHandle`**: a alternativa mais comum seria guardar os dois valores nele, mas isso contradiz o comportamento explicitamente especificado para processo encerrado. A rotação já é coberta pelo escopo do ViewModel; não há ganho em persistir mais.

**Alternativa rejeitada**: estado na própria `CatalogScreen` com `rememberSaveable`. Perderia o termo ao navegar para o detalhe e voltar? Não necessariamente, mas colocaria regra de filtragem na composição e duplicaria o estado do ViewModel (II.2/II.6).

### D-04 — Pipeline reativo, consulta compartilhada e atualização após mudança do acervo

O `CatalogViewModel` hoje coleta `variantRepository.observeSummaries()` e `carModelRepository.observeIncomplete()` num `combine`. O novo desenho compartilha a lista de variantes para não abrir uma segunda consulta de catálogo:

```kotlin
private val variants = variantRepository.observeSummaries()
    .shareIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), replay = 1)

private val matchingIds: Flow<Set<String>?> =
    query
        .debounce { term -> if (term.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()
        .flatMapLatest { term ->
            if (term.isBlank()) {
                flowOf(null)
            } else {
                variants
                    .map { searchRepository.variantIds(term, CATALOG_SEARCH_LIMIT).toSet() }
                    .distinctUntilChanged()
            }
        }

public val state: StateFlow<CatalogUiState> = combine(
    variants,
    carModelRepository.observeIncomplete(),
    query,
    searchOpen,
    matchingIds,
) { allVariants, incomplete, term, open, ids ->
    CatalogUiState(
        variants = if (ids == null) allVariants else allVariants.filter { it.variantId in ids },
        loading = false,
        incompleteCount = incomplete.size,
        query = term,
        searchOpen = open,
    )
}.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
    initialValue = CatalogUiState(),
)
```

Pontos que a implementação deve respeitar:

- **Primeiro caractere**: o `debounce` é aplicado ao termo, não ao resultado; com `SEARCH_DEBOUNCE_MS = 150L`, o primeiro caractere dispara a consulta depois de 150 ms. É curto o bastante para a lista parecer imediata e evita uma consulta por tecla em digitação rápida. O valor é ponto de partida; a medição de R.7 decide se ajusta. **Termo vazio não espera**: o seletor do `debounce` devolve `0L` para branco, para a lista normal voltar no mesmo instante em que o último caractere é apagado (e para o estado inicial não ficar 150 ms em carregamento).
- **Cancelamento**: `flatMapLatest` cancela a consulta anterior; se o usuário digitar `t`, `tw`, `twi` em menos de 150 ms, só a última consulta sobrevive.
- **Sem Enter**: não há ação de confirmação; `onQueryChange` atualiza o estado e o pipeline reage.
- **Atualização após mudança do acervo**: o fluxo interno observa `variants`; quando uma variante é incluída, editada, arquivada ou excluída, a lista reemite e a consulta FTS é refeita com o mesmo termo. Isso evita um conjunto de ids obsoleto (US2, cenário 5) e cobre o edge case de edição durante a pesquisa.
- **Sem consulta com termo vazio**: `if (term.isBlank()) flowOf(null)` devolve `null`, e o estado mostra a lista inteira sem tocar no repositório de busca.
- **Ordem preservada**: o filtro é `allVariants.filter { it.variantId in ids }`; a ordem do Catálogo é mantida, e não a ordem (não especificada) da FTS.
- **Sem piscar**: não existe `searching`/`loading` por tecla. Enquanto a nova consulta não chega, o `StateFlow` mantém o último conjunto e a última lista; a tela não troca para um estado vazio intermediário. `loading` só é `true` na carga inicial do Catálogo.
- **Uma consulta de catálogo**: `shareIn(replay = 1)` faz a lista observada uma vez e a compartilha entre o `combine` e o gatilho de busca. A alternativa — duas coletas de `observeSummaries()` — duplicaria a consulta durante a pesquisa e foi rejeitada.
- **Thread**: `variantIds` é `suspend` e o Room executa a consulta fora da thread principal; o `map` só transforma o resultado.

**Alternativa rejeitada**: `SearchRepository.observeResults` reativo. Devolve exemplares, não variantes, e não cobre variante sem exemplar.

**Alternativa rejeitada**: reconsultar o catálogo a cada termo com uma consulta SQL filtrada. Duplicaria o `SELECT` do Catálogo e a lógica textual; a lista já está em memória.

**Nota de implementação**: o `debounce` com seletor e o `flatMapLatest` exigem `@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)` no ViewModel, como já ocorre em `SearchViewModel`.

### D-05 — `CatalogUiState` e a diferença entre acervo vazio e nenhum resultado

Dois campos entram no fim da data class, com default, para não quebrar as construções existentes (todas usam argumentos nomeados):

```kotlin
public data class CatalogUiState(
    val variants: List<VariantSummary> = emptyList(),
    val loading: Boolean = true,
    val incompleteCount: Int = 0,
    val query: String = "",
    val searchOpen: Boolean = false,
) {
    public val isEmpty: Boolean get() = !loading && variants.isEmpty() && query.isBlank()
    public val noResults: Boolean get() = !loading && variants.isEmpty() && query.isNotBlank()
    public val hasIncomplete: Boolean get() = incompleteCount > 0
}
```

- `isEmpty` continua significando **acervo vazio** (sem termo); o texto atual «Nenhuma miniatura ainda» permanece.
- `noResults` é **nenhum resultado para o termo**; texto próprio e ação de limpar.
- Com acervo vazio e termo digitado, `noResults` vence: a spec pede o estado de nenhum resultado, não uma tela em branco.
- `variants` no estado é a lista **já filtrada**; a tela não recalcula nada.

### D-06 — Campo inline no lugar da linha do título

Quando `searchOpen` é `true`, a linha do título (`catalog_title` + lupa) é substituída por uma linha de campo:

```text
[← encerrar] [ OutlinedTextField: "Nome, série, coleção ou código" ] [X limpar] [☰ Busca avançada]
```

- **Encerrar**: `IconButton` com `Icons.AutoMirrored.Filled.ArrowBack`, content description `catalog_search_close`; chama `onCloseSearch`.
- **Campo**: `OutlinedTextField`, `singleLine = true`, `placeholder = search_hint` (já existente), `Modifier.weight(1f)`; sem `label` flutuante para não ganhar altura. O foco vai para ele ao abrir.
- **Limpar**: `IconButton` com `Icons.Filled.Close`, content description `catalog_search_clear`, visível só quando `query.isNotEmpty()`; chama `onClearSearch` e mantém o campo aberto.
- **Busca avançada**: `IconButton` com `Icons.Filled.FilterList`, content description `catalog_search_advanced`; chama `onAdvancedSearch` (D-02).
- **Largura**: a linha do campo usa `fillMaxWidth().widthIn(max = 720.dp)`; em compacta ocupa a largura disponível, em média/expandida limita a leitura (FR-919). O `Column` já tem `padding(horizontal = 16.dp)`.
- **Alvos**: `IconButton` do Material3 tem 48 dp; o campo tem altura mínima de 56 dp. Nada abaixo de 48 dp.
- **Foco e teclado**: `FocusRequester` no campo; `LaunchedEffect(state.searchOpen) { if (state.searchOpen) requestFocus() }`. Ao encerrar, `LocalSoftwareKeyboardController.current?.hide()` e um `FocusRequester` na lupa devolve o foco (FR-916). O campo não perde foco a cada caractere.
- **Aparência normal**: fora da pesquisa, a tela é exatamente a atual — título, lupa, atalhos, grade e FAB. O campo só existe enquanto `searchOpen`.

**Por que substituir o título, e não empilhar abaixo dele**: em compacta com o teclado aberto, duas linhas de cabeçalho (título + campo) mais os atalhos reduzem a área da lista; a substituição mantém a altura próxima da atual e é o padrão de busca em barras superiores. O título volta ao encerrar.

**Alternativa rejeitada**: campo sempre visível. Altera a aparência normal e adiciona altura permanente (D-02 da spec).

**Alternativa rejeitada**: `SearchBar` do Material3. É um componente novo para o projeto e traz comportamento de expansão próprio; o `OutlinedTextField` já é usado na Busca e mantém a consistência (II.5).

### D-07 — Resultados, nenhum resultado e preservação da listagem

- **Resultados**: o mesmo `AdaptiveGrid` e o mesmo `VariantCard`, com `items(state.variants, key = { it.variantId })`. Nenhum cartão, miniatura, contagem ou ação nova. O toque continua entregando `VariantSummary` ao `onVariantClick` existente.
- **Nenhum resultado**: um `Column` centralizado, com `verticalScroll(rememberScrollState())` para continuar alcançável com o teclado, contendo:
  - `catalog_search_empty_title` («Nenhum item encontrado»);
  - `catalog_search_empty_hint` («Ajuste o termo ou limpe a pesquisa.»);
  - `TextButton` «Limpar pesquisa» (`onClearSearch`).
  O campo e o termo continuam visíveis acima; o botão de encerrar também continua disponível.
- **Acervo vazio sem termo**: `EmptyCatalog()` existente, sem mudança.
- **Arquivados**: `observeSummaries()` já os exclui; o filtro por ids não os reintroduz. Nenhum tratamento extra.
- **Sem foto**: `ItemThumbnail` já mostra o marcador neutro; nenhuma mudança.
- **Volta do detalhe**: o `NavBackStackEntry` do Catálogo e seu ViewModel continuam vivos; o termo e os resultados permanecem. Nenhuma entrada nova no histórico.

### D-08 — Rolagem, piscadas e teclado

- A grade permanece composta enquanto houver resultados; `items(key = variantId)` preserva a identidade dos cartões e a posição de rolagem. Quando o item atual deixa de existir, o `LazyVerticalGrid` fixa a posição no item mais próximo/topo, sem animação artificial.
- Não há troca para `loading` nem spinner entre teclas; a lista anterior permanece até o novo conjunto chegar (D-04).
- O estado de nenhum resultado só aparece quando o conjunto chega vazio; não é um estado intermediário.
- O `Scaffold` do Catálogo já aplica os insets; o campo fica acima da lista. Com o teclado, a lista continua rolável e o campo visível. O `contentPadding` inferior de 96 dp da grade é mantido para o FAB.
- O botão de limpar não rouba o foco do campo; o teclado continua disponível.

### D-09 — Assinaturas e navegação

`CatalogViewModel` passa a receber `SearchRepository`:

```kotlin
@HiltViewModel
public class CatalogViewModel @Inject constructor(
    variantRepository: VariantRepository,
    carModelRepository: CarModelRepository,
    searchRepository: SearchRepository,
) : ViewModel()
```

`CatalogScreen` deixa de receber a navegação da lupa e passa a receber a ação da Busca avançada:

```kotlin
public fun CatalogScreen(
    onVariantClick: (VariantSummary) -> Unit,
    onOpenExemplars: (variantId: String) -> Unit,
    onCreateEntry: () -> Unit,
    onOpenIncomplete: () -> Unit,
    onAdvancedSearch: () -> Unit,
    onOpenCollections: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenBarcode: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = hiltViewModel(),
)
```

Ela liga o `CatalogContent` às ações do ViewModel (`onOpenSearch`, `onCloseSearch`, `onClearSearch`, `onQueryChange`) e repassa `onAdvancedSearch`.

`CatalogContent` ganha, com defaults `{}` para não quebrar os testes existentes:

```kotlin
onOpenSearch: () -> Unit = {},
onCloseSearch: () -> Unit = {},
onClearSearch: () -> Unit = {},
onQueryChange: (String) -> Unit = {},
onAdvancedSearch: () -> Unit = {},
```

`AppNavHost` troca apenas a linha da lupa:

```kotlin
// antes
onOpenSearch = { navController.navigate(Destination.Search.route) },
// depois
onAdvancedSearch = { navController.navigate(Destination.Search.route) },
```

A rota `Destination.Search`, a tela Busca e o `SearchViewModel` não mudam. Abrir/encerrar o campo **não** cria entrada no histórico (NFR-904).

### D-10 — Classes de janela

| Classe | Largura | Comportamento |
|---|---|---|
| Compacta | < 600 dp | Campo ocupa a largura disponível; botões de 48 dp; grade em coluna única como hoje; atalhos continuam na linha com rolagem horizontal; teclado não cobre o campo; lista rolável |
| Média | 600–839 dp | Campo com `widthIn(max = 720.dp)` alinhado ao início; grade mantém as colunas adaptativas atuais; sem rolagem horizontal |
| Expandida | ≥ 840 dp | Mesmo limite de leitura no campo; grade mantém o aproveitamento atual; ações visíveis |
| Paisagem / altura compacta | — | Campo e resultados utilizáveis; lista rolável; nada sob insets ou sob a dobra |
| Fonte 200% / tema escuro | — | Campo, termo, ícones e mensagem legíveis; cores do tema; ícones de 48 dp; nenhum texto essencial cortado |

A decisão de layout continua vindo de `LocalWindowSizeClass`/`AdaptiveGrid`, nunca de `DisplayMetrics` (VII.3). O campo não usa `WindowSizeClass` próprio: `widthIn(max = 720.dp)` já cobre compacta/média/expandida.

### D-11 — Estados de borda

| Situação | Apresentação |
|---|---|
| Termo vazio | Listagem normal; sem mensagem de nenhum resultado |
| Termo só com espaços | Tratado como vazio (`isBlank`); listagem normal |
| Nenhum resultado | `catalog_search_empty_title`/`_hint` + «Limpar pesquisa»; campo e termo visíveis |
| Acervo vazio + termo | Estado de nenhum resultado, não o acervo vazio |
| Acervo vazio sem termo | `EmptyCatalog` existente |
| Caracteres especiais | `toFtsMatch` sanitiza; se não sobrar token, a lista fica vazia e mostra nenhum resultado; sem erro técnico |
| Item sem foto | Marcador neutro do `ItemThumbnail` |
| Item arquivado | Fora da lista, como hoje |
| Edição durante a pesquisa | A lista reemite e a consulta é refeita (D-04) |
| Rotação/redimensionamento | ViewModel preserva termo e estado aberto |
| Processo encerrado | ViewModel novo; Catálogo normal; termo não persistido |
| Toque duplo na lupa | `searchOpen` já é `true`; nenhuma entrada de histórico |

## Contrato de dados e comportamento

### Consulta reutilizada

```sql
SELECT variant_id
FROM search_index
WHERE search_index MATCH :query
LIMIT :limit
```

`query` é o termo sanitizado por `toFtsMatch`: tokens alfanuméricos separados por espaço, cada um com `*` (prefixo). `limit = 20_000`. A consulta é a mesma da Busca; nenhum SQL novo.

### Pipeline de estado

```text
query ──debounce(0 se vazio; 150 ms se não)──distinctUntilChanged──flatMapLatest──┐
                                                            ├─ variantIds(term, 20_000) → Set<String>
variants (shareIn replay=1) ───────────────────────────────┘

variants + incomplete + query + searchOpen + ids
        └── combine ──> CatalogUiState(variants filtradas, query, searchOpen, ...)
```

| Termo | `searchOpen` | Lista de variantes | Ids | Resultado na tela |
|---|---|---|---|---|
| vazio | false | todas | `null` | Catálogo normal |
| vazio | true | todas | `null` | Campo aberto + catálogo normal |
| não vazio | true | correspondentes | conjunto | Grade filtrada |
| não vazio | true | vazia (sem correspondência) | conjunto vazio | Nenhum resultado |
| não vazio | true | vazia (acervo vazio) | conjunto vazio | Nenhum resultado |
| não vazio, consulta em andamento | true | anterior | anterior | Lista anterior até o novo conjunto chegar |

### Ações da interface

| Elemento | Ação | Efeito |
|---|---|---|
| Lupa (fechado) | `onOpenSearch` | Abre o campo e foca |
| ← (aberto) | `onCloseSearch` | Esconde o campo, limpa o termo e volta ao cabeçalho normal |
| X (aberto, com termo) | `onClearSearch` | Limpa o termo; campo aberto e focado |
| ☰ (aberto) | `onAdvancedSearch` | Navega para `catalog/search` (tela Busca existente) |
| Cartão de resultado | `onVariantClick` | Mesmo destino de detalhe do Catálogo |
| «Ver exemplares» | `onOpenExemplars` | Mesmo destino atual |

## Textos (pt-BR)

| Chave | Texto | Situação |
|---|---|---|
| `catalog_search_clear` | Limpar pesquisa | nova |
| `catalog_search_close` | Encerrar pesquisa | nova |
| `catalog_search_advanced` | Busca avançada | nova (FR-938) |
| `catalog_search_empty_title` | Nenhum item encontrado | nova |
| `catalog_search_empty_hint` | Ajuste o termo ou limpe a pesquisa. | nova |
| `search_hint` | Nome, série, coleção ou código | reutilizada (placeholder) |
| `search_open` | Buscar no acervo | reutilizada (lupa) |
| `catalog_title` | Coleção | reutilizada |
| `catalog_empty_title` / `catalog_empty_hint` | — | reutilizadas no acervo vazio |
| `catalog_open_exemplars` | Ver exemplares | reutilizada |

Nenhum texto literal em Composable (FR-926).

## Testes planejados

### ViewModel (`app/src/test`, JVM com fakes)

| Teste | Cobre |
|---|---|
| `pesquisaFiltraNoPrimeiroCaractere` | FR-928/SC-911: com `"t"`, a lista já contém só as variantes correspondentes |
| `cadaCaractereRefina` | FR-929/FR-930/SC-912: `"tw"` → subconjunto; `"twin"` → menor ainda |
| `apagarAmplia` | FR-931/SC-913: de `"twin"` para `"tw"`, a lista volta a incluir os itens excluídos |
| `semEnterAtualizaAoDigitar` | FR-932/SC-914: só `onQueryChange` já altera o estado |
| `limparRestauraListaEMantemCampoAberto` | FR-904/SC-903: `onClearSearch` zera o termo e `searchOpen` continua `true` |
| `encerrarEscondeEClara` | FR-904: `onCloseSearch` zera o termo e `searchOpen` vira `false` |
| `termoSemCorrespondenciaViraNoResults` | FR-912/SC-905: `noResults = true` e `isEmpty = false` |
| `acervoVazioComTermoMostraNoResults` | Edge case: `noResults` vence `isEmpty` |
| `acervoVazioSemTermoMantemEmpty` | Regressão do estado vazio atual |
| `naoConsultaComTermoVazio` | FR-936/NFR-905: `variantIds` não é chamado com branco |
| `debounceLimitaConsultas` | NFR-905: três teclas rápidas → 1 consulta após o intervalo |
| `consultaRefeitaQuandoAcervoMuda` | US2/edge: a lista reemite e o conjunto de ids é recalculado |
| `preservaOrdemDoCatalogo` | FR-911: a lista filtrada mantém a ordem relativa original |
| `semResultadosNaoZeraContagemDeIncompletos` | FR-925: `incompleteCount` continua disponível |
| `termoSoComEspacosTratadoComoVazio` | Edge case/FR-909: `"   "` é branco, a lista completa volta e `noResults` fica `false` |
| `termoSemTokenNaoQuebra` | FR-934/FR-936: termo só de pontuação (`-*`) dá lista vazia com `noResults`, sem exceção |
| `termoMuitoLongoNaoQuebra` | Edge case: 500 caracteres produzem estado válido, sem quebrar a tela nem a consulta |
| `itemForaDaListaNaoEReintroduzido` | FR-913: id de variante arquivada devolvido pelo fake não é reintroduzido na listagem |
| `processoEncerradoVoltaAoEstadoNormal` | Edge case/D-03: novo `CatalogViewModel` nasce com `query` vazia e `searchOpen = false`; o termo não persiste entre sessões |

Fakes: `FakeVariantRepository` com `MutableStateFlow<List<VariantSummary>>`, `FakeCarModelRepository` com `flowOf(emptyList())` e `FakeSearchRepository` com mapa `termo → ids` e contador de chamadas. Usar `runTest`, `Dispatchers.setMain(StandardTestDispatcher)` e coleta em `backgroundScope` para ativar o `stateIn`.

### Interface (`:app`, instrumentado)

| Teste | Cobre |
|---|---|
| `lupaAbreCampoEFoca` | FR-901/FR-916: campo visível, título oculto, foco no campo |
| `listaFiltradaEApresentada` | FR-911: com estado filtrado, a grade apresenta só os itens correspondentes (o filtro em si é provado em `CatalogSearchViewModelTest`) |
| `refinoEAmpliacaoSaoRenderizados` | FR-911: listas menores e maiores são apresentadas corretamente (o refino e a ampliação são provados em `CatalogSearchViewModelTest`) |
| `semBotaoDeConfirmacao` | FR-932: o campo não expõe botão nem gesto de confirmação — digitar já apresenta o resultado |
| `limparMantemCampoVisivel` | FR-904: X limpa e o campo continua |
| `encerrarEscondeCampo` | FR-904: ← fecha e o título volta |
| `buscaAvancadaDisparaCallback` | FR-938/FR-922/D-02: ação abre a tela Busca existente sem alterar seu estado |
| `catalogoNaoTemControlesDeFiltro` | FR-910/FR-938: filtros/ordenação/modos continuam só na Busca, alcançáveis por «Busca avançada» |
| `semResultadosMostraMensagemPropria` | FR-912: texto novo, distinto de `catalog_empty_title` |
| `acervoVazioSemTermoMantemEstadoVazio` | Regressão do estado vazio |
| `resultadoUsaCartaoDoCatalogo` | FR-911: `CatalogTags.CARD` e nome do modelo; sem cartão da Busca |
| `resultadoNaoUsaCartaoDaBusca` | FR-911/D-03: nenhuma apresentação da tela Busca na listagem |
| `itemAbreDestinoDoCatalogo` | FR-914: callback recebe a variante correta |
| `acoesTemAlvoDe48DpEFocoVoltaALupa` | FR-916: limites dos alvos e foco de volta à lupa ao encerrar |
| `rolagemPreservadaAoRefinar` | FR-937/SC-916: rolar até um item e filtrar mantendo-o visível |
| `listaNaoPiscaAoTrocarTermo` | FR-937/SC-916: a lista anterior permanece até o novo conjunto chegar |
| `compactaMediaExpandidaSemCorte` | FR-918/FR-919/SC-908: 360/700/1.000 dp, sem rolagem horizontal; campo ≤ 720 dp |
| `fonteDobradaETemaEscuro` | FR-920: campo, ícones e mensagem legíveis |
| `paisagemComTecladoMantemListaAlcancavel` | FR-921: altura reduzida; campo e resultados alcançáveis |
| `digitacaoRapidaNaoPerdeCaracteres` | NFR-902: 20 caracteres em sequência, termo completo no campo, sem caractere perdido |
| `toqueDuploNaLupaNaoDuplicaCampoNemHistorico` | FR-901/edge: uma única abertura do campo, sem entrada extra de histórico |
| `mensagemDeNenhumResultadoTemSemantica` | FR-917: título e dica em semântica mesclada; «Limpar pesquisa» com rótulo próprio |
| `resultadosMantemDescricaoSemantica` | FR-917: cada cartão preserva `catalog_thumbnail_photo`/`catalog_thumbnail_no_photo` durante a pesquisa |
| `CatalogScreenTest` (existente) | Regressão: título, lupa, cartões e «Ver exemplares» no estado fechado |

O teste de teclado/IME fica declarado como **não executado** se o emulador não permitir insets reais; nesse caso, a verificação é feita por `WindowSizeFrame` com altura reduzida e `performScrollTo`.

### Fluxo e navegação (`:app`, instrumentado — `br.com.diecastcollector.CatalogSearchFlowTest`, pacote raiz)

| Teste | Cobre |
|---|---|
| `resultadoAbreODetalheDoCatalogo` | FR-914: tocar no resultado abre `Destination.ModelDetail` daquele item |
| `voltarPreservaTermoEResultados` | FR-905/FR-914: ao voltar, termo e resultados continuam |
| `navegacaoInferiorVisivelDuranteAPesquisa` | FR-906/SC-906: a navegação inferior permanece visível e funcional |
| `trocarDeAbaNaoDuplicaEntradasNoHistorico` | FR-906/NFR-904: alternar abas não empilha entradas |

Usa o `AppNavHost` real (nenhuma rota nova) e cobre US3 de ponta a ponta; se o `AppNavHost` exigir Hilt, segue o padrão dos testes de fluxo já existentes no projeto.

### Desempenho (NFR-901, SC-909 — `CatalogSearchPerformanceTest.kt`)

| Teste | Cobre |
|---|---|
| `respostaDaPesquisaComDezMilExemplares` | NFR-901: consulta `variantIds` + atualização da lista com 10.000 exemplares em até 300 ms |

Medição no emulador de referência (`hw_test`, API 36), com número, aparelho e data registrados; se a meta não for atingida, o valor de `SEARCH_DEBOUNCE_MS`/o pipeline é ajustado **por medição**, e se não houver medição a meta é declarada **não verificada** (V.8).

### Comandos

```bash
JAVA_HOME=.tools/jdk-17 ./gradlew :app:testDebugUnitTest --tests '*CatalogSearchViewModelTest*'
JAVA_HOME=.tools/jdk-17 ./gradlew :app:compileDebugKotlin
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.CatalogSearchFlowTest
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogSearchPerformanceTest
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.CatalogScreenTest
JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.search.SearchScreenTest
JAVA_HOME=.tools/jdk-17 ./gradlew :core:data:testDebugUnitTest --tests '*SearchRepositoryTest*'
JAVA_HOME=.tools/jdk-17 ./gradlew :app:lintDebug
```

O build usa o toolchain local (`JAVA_HOME` em `.tools/jdk-17`, `ANDROID_HOME=.tools/android-sdk`, emulador `hw_test` API 36). Se o emulador não estiver disponível, os testes instrumentados ficam declarados como **não executados**, nunca como aprovados.

## Ordem de implementação

1. **Estado e pipeline** (D-01, D-03, D-04, D-05): `CatalogViewModel` com `query`/`searchOpen`, `shareIn`, `debounce`, `flatMapLatest`, `variantIds` e filtro; testes JVM verdes.
2. **Textos** (D-11): chaves novas em `strings.xml`.
3. **Interface** (D-06, D-07, D-08, D-10): campo inline, ações, nenhum resultado, foco, largura e estados; `CatalogContent` com callbacks default; testes instrumentados.
4. **Navegação** (D-02, D-09): `CatalogScreen` e `AppNavHost`; a lupa abre inline e «Busca avançada» abre a rota existente.
5. **Verificação final**: regressão de `CatalogScreenTest`, `SearchScreenTest` e `SearchRepositoryTest`; lint; medição de 300 ms; `git diff` sem esquema/migração/dependência/`applicationId`.

Os passos 1–4 são sequenciais; os testes de cada passo entram junto com o código que cobrem.

## Riscos e mitigação

| Risco | Impacto | Mitigação |
|---|---|---|
| Tela Busca sem ponto de entrada | Filtros/ordenação/modos ficam inalcançáveis | D-02: ação «Busca avançada» no campo; teste de navegação; rota e tela intactas |
| Consulta duplicada do catálogo durante a pesquisa | Desempenho | `shareIn(replay = 1)` compartilha a lista; teste de contagem de consultas do catálogo (se viável) e medição |
| Debounce de 150 ms perceptível | Sensação de atraso | Medir com 10.000 exemplares; ajustar para baixo ou remover o debounce, mantendo o cancelamento |
| Piscada ao primeiro caractere | Lista “pula” | Manter a lista anterior até o novo conjunto; nenhum `loading` por tecla; teste de estado |
| Conjunto de ids obsoleto após edição | Item editado continua/some indevidamente | O fluxo interno observa `variants` e refaz a consulta (D-04); teste `consultaRefeitaQuandoAcervoMuda` |
| Rolagem perdida ao filtrar | Usuário perde o ponto | `items(key = variantId)`; grade não é recriada; teste de rolagem |
| Campo coberto pelo teclado | Ação inalcançável | Insets do `Scaffold`; campo no topo; lista rolável; teste de altura reduzida |
| Dois ícones no campo em 360 dp | Texto espremido | Limpar só aparece com termo; ícones de 48 dp; campo com `weight(1f)`; teste em compacta |
| FTS com termo especial | Erro técnico | `toFtsMatch` sanitiza; termo sem token vira lista vazia com estado de nenhum resultado |
| Limite de 20.000 | Resultados truncados em acervo maior | Acima do volume de referência; documentar e reavaliar na medição de volume |
| `shareIn` atrasar a primeira emissão | Estado de carregamento prolongado | `initialValue = CatalogUiState()` (loading) já existe; a primeira emissão desliga o loading |
| Testes instrumentados instáveis no emulador | Falso negativo | Reprovar isoladamente; declarar flakiness e reexecutar, como nas specs anteriores |

## Rollback

Tudo é reversível por arquivo, sem migração: o campo, o estado e o pipeline são aditivos; remover a ação «Busca avançada» e devolver `onOpenSearch = { navigate(Search) }` no `AppNavHost` restaura o comportamento anterior. Nenhum dado gravado muda de formato, e a tela Busca nunca é alterada. O `git checkout` dos três arquivos de produção + `strings.xml` volta ao estado atual.

## ADRs

Nenhum ADR novo: não há tecnologia, dependência, esquema ou contrato externo novo. As decisões com alternativa relevante — reuso da FTS, acesso à Busca, estado sem `SavedStateHandle` e pipeline reativo — estão registradas nas seções acima e na spec.

## Complexity Tracking

Sem violações constitucionais; nada a justificar.

## Fase 2 (próximo passo)

`tasks.md` gerado em seguida, com tarefas por arquivo, critério de aceite, teste associado e classe de janela, numeradas a partir de **T901** para não colidir com as specs 001–010 (maior id existente: T821).
