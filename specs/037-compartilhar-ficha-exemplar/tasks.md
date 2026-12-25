# Tasks: Compartilhar a ficha do exemplar

**Input**: Design documents from `/specs/037-compartilhar-ficha-exemplar/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, contracts/ficha-format.md, quickstart.md

**Tests**: Incluídos. A constituição (Art. I.13, Art. V, V.10, Art. VII) e os critérios de sucesso da spec exigem testes de domínio, de consulta, de PDF/imagem e de fluxo.

**Organization**: Tarefas agrupadas por história de usuário (US1, US2, US3), na ordem de prioridade da spec.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história da tarefa (US1, US2, US3). Setup, Foundational e Polish não levam rótulo.
- Caminhos exatos em cada tarefa.

## Path Conventions

- App Android: `app/src/main/java/br/com/diecastcollector/`, `app/src/test/java/br/com/diecastcollector/`, `app/src/androidTest/java/br/com/diecastcollector/`, `app/src/main/res/values/strings.xml`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`, `core/domain/src/test/kotlin/br/com/diecastcollector/domain/`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/`, `core/data/src/test/kotlin/br/com/diecastcollector/data/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Textos e marcas de teste já definidos pelo contrato; sem tocar em banco, permissões ou dependências.

- [x] T001 Adicionar em `app/src/main/res/values/strings.xml` as chaves da tabela de strings de `specs/037-compartilhar-ficha-exemplar/contracts/ui-contract.md` (`ficha_share` até `ficha_caption`), reutilizando as strings existentes de condição, embalagem e situação do exemplar (não duplicar textos).
- [x] T002 [P] Criar `FichaTags` em `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaTags.kt` com as constantes do contrato: `SHARE_ACTION`, `SHEET`, `ALWAYS`, `OPTIONAL_PREFIX`, `FORMAT_PREFIX`, `NO_PHOTOS`, `GENERATE`, `CANCEL`, `RETRY`, `PROGRESS`.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Modelos de domínio, leitura somente leitura da ficha, montagem do conteúdo confirmado e nome do arquivo, usados por todas as histórias.

**⚠️ CRITICAL**: Nenhuma história pode começar antes desta fase.

- [x] T003 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/FichaModels.kt` com `ExemplarFicha` (campos do data-model.md; `acquisitionDate: IsoDate?`, `purchaseTotal: MoneyCents?`, `estimatedValue: MoneyCents?`, `estimatedDate: IsoDate?`, `estimatedSource: String?`, `photos: List<FichaPhoto>`, `negotiationOpen: Boolean`), `FichaPhoto(photoId, angle: PhotoAngle, path, isPrimary, width, height)`, `FichaFormat { PDF, IMAGE }`, `FichaField { LOCATION, NOTES, ACQUISITION_DATE, PURCHASE_PRICE, ESTIMATED_VALUE }`, `FichaOptions(format = PDF, enabledFields = emptySet())`, `FichaContent` (recorte fechado com fixos + opcionais confirmados, `qrPayload`, `generatedAt`, `appName`) e `FichaFile(file, mimeType, displayName)`. Invariantes do data-model.md: nome sem dado desligado/pessoal; `photo.path` nunca vazio.
- [x] T004 [P] Criar o contrato `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/FichaRepository.kt`: `suspend fun load(exemplarId: String): ExemplarFicha?` (somente leitura, sem método de escrita).
- [x] T005 Criar `FichaDao` e as projeções de linha em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/FichaDao.kt` com consultas de leitura conforme o data-model.md: exemplar + variante + modelo + fabricante + série (LEFT JOIN `series`) + cor + localização + aquisição + última avaliação (`ORDER BY date DESC, created_at DESC LIMIT 1`) + existência de negociação aberta; fotos do exemplar em `is_primary DESC, sort_order, captured_at` (incluindo `photo.angle`). Adicionar `fichaDao()` em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt` SEM mudar `VERSION` nem criar migração.
- [x] T006 Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/FichaDaoTest.kt` (Room em memória): exemplar com e sem série; com e sem aquisição; última avaliação escolhida entre várias; fotos na ordem da galeria (principal primeiro); exemplar vendido/arquivado; localização atual; negociação aberta; exemplar inexistente devolve nulo (depende de T005).
- [x] T007 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/FichaRepositoryImpl.kt`, mapeando as projeções para `ExemplarFicha` (incluindo `angle`, `releaseYear`, `seriesName`, `seriesNumber`, `collectionNumber`, `packagingCondition`, `status` e `negotiationOpen`) e devolvendo `null` quando o exemplar não existe (depende de T004, T005).
- [x] T008 Registrar a ligação `FichaRepository -> FichaRepositoryImpl` no módulo Hilt `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt` (depende de T007).
- [x] T009 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/ficha/FichaContentMapper.kt` (Kotlin puro): `buildContent(ficha, options, generatedAt): FichaContent` inclui os campos fixos e só os `FichaField` ligados em `options.enabledFields` E com dado presente; monta `qrPayload` com `LabelPayloadCodec.format(LabelType.EXEMPLAR, ficha.exemplarId)`; nome do arquivo `ficha-<codigo-sanitizado>.<pdf|png>` (`internalCode` em `[A-Za-z0-9-_]`, outros caracteres viram `-`, vazio vira `exemplar`); `availableFields(ficha): Set<FichaField>` só com opcionais que têm dado; MIME `application/pdf` ou `image/png` (depende de T003).
- [x] T010 [P] Criar `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/FichaModelsTest.kt` (JUnit puro): padrões de `FichaOptions` (`format == PDF`, `enabledFields` vazio); `FichaField` tem exatamente os 5 opcionais; invariantes de `FichaContent`/`FichaPhoto`.
- [x] T011 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/ficha/FichaContentMapperTest.kt` (JUnit puro): opção desligada não entra no conteúdo; opção ligada sem dado não entra; opção ligada com dado entra; estimativa sai marcada com data e fonte quando houver; `qrPayload` igual a `DCC1:EX:<uuid-em-minúsculas>`; nome sanitizado sem valor/local/pessoa; MIME por formato (depende de T009).

**Checkpoint**: dados, regra de conteúdo e nomes prontos; histórias podem começar.

---

## Phase 3: User Story 1 - Compartilhar a ficha de um exemplar (Priority: P1) 🎯 MVP

**Goal**: Tocar em **Compartilhar** no detalhe, confirmar o conteúdo, escolher PDF ou imagem, gerar o arquivo e abrir o seletor do Android; cancelar não gera nada.

**Independent Test**: Abrir um exemplar com foto, tocar em «Compartilhar», confirmar no padrão (PDF), conferir que o seletor recebe um PDF válido; repetir escolhendo Imagem e conferir o PNG.

### Tests for User Story 1

- [x] T012 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/catalog/FichaShareViewModelTest.kt` (Robolectric + Turbine, tempo virtual): abrir carrega a ficha e marca a folha aberta; «Gerar e compartilhar» no padrão PDF emite um `shareEvent` com arquivo `.pdf` de MIME `application/pdf`; escolher Imagem emite `.png` de MIME `image/png`; cancelar/fechar descarta a folha, limpa `cacheDir/fichas` e não emite evento; dois toques em gerar não emitem dois eventos; falha de leitura mostra `error` e não abre a folha com dados; falha de geração mostra `error`, não emite evento e permite tentar de novo.
- [x] T013 [P] [US1] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/ficha/PdfFichaWriterTest.kt` (JUnit puro): PDF começa com `%PDF-1.4` e termina com `%%EOF`; contém código interno, fabricante, modelo, condição; contém o QR do `DCC1:EX:<uuid>`; embute uma foto JPEG por foto informada via carregador (bytes sintéticos de JPEG); rodapé com app/data/hora e «página X de Y»; metadados `/Title` e `/Producer` neutros.
- [x] T014 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaImageWriterTest.kt`: PNG com assinatura correta, largura 1080 px, altura entre 1080 e 2400 px, pixels não vazios com foto/QR; fundo claro mesmo em tema escuro do app (visual fixo).
- [x] T015 [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareSheetTest.kt`: a barra do detalhe mostra «Compartilhar» (`exemplar_share`), oculta em `loading`/`notFound`; o toque abre a folha (`ficha-sheet`) com o nome do exemplar e o bloco «Sempre incluído»; ao confirmar, o callback de compartilhamento recebe `FichaFile` existente com o MIME escolhido (sem abrir o seletor real); cancelar/fechar não chama o callback; voltar do sistema fecha a folha e não o detalhe.

### Implementation for User Story 1

- [x] T016 [US1] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/ficha/PdfFichaWriter.kt`: PDF 1.4 em Kotlin puro (sem `PdfDocument`), texto Helvetica WinAnsi, QR vetorial a partir da matriz de `QrEncoder`, fotos JPEG embutidas via `/DCTDecode` com bytes originais do carregador `(path) -> ByteArray?` (arquivo ausente/ilegível devolve `null` e é omitido), A4 retrato 595×842 pt com margem 36 pt, paginação automática, rodapé com app/data/hora/página e código interno no cabeçalho; metadados neutros; conteúdo apenas de `FichaContent`, incluindo os campos fixos da FR-005 (fabricante, modelo, variante e ano, série, número na série, número na coleção, código, condição, embalagem, situação quando diferente de possuído, fotos com rótulo do ângulo, QR) (depende de T003, T009, T013; contrato `contracts/ficha-format.md`).
- [x] T017 [P] [US1] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/ficha/FichaImageWriter.kt`: PNG com `Bitmap`/`Canvas` do Android, largura 1080 px, altura pelo conteúdo entre 1080 e 2400 px, fundo branco e texto escuro fixos, foto principal ajustada sem corte, blocos fixos, QR ≥ 200 px, opcionais confirmados e rodapé; visual independente do tema (depende de T003, T009, T014).
- [x] T018 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareViewModel.kt` (`@HiltViewModel`, `SavedStateHandle` com `RouteArgs.EXEMPLAR_ID`): expõe `state: StateFlow<FichaShareUiState>` e `shareEvent` conforme o data-model.md; `open()` lê a ficha via `FichaRepository`, redefine `FichaOptions` para o padrão seguro e calcula `availableFields`; `close()`/`onDismiss()` descarta estado e limpa `cacheDir/fichas`; `toggleField(field)` só alterna se disponível; `selectFormat(format)`; `generate()` ignora se `generating`/`loading`/`ficha == null`, monta `FichaContent` pelo mapper, gera em `Dispatchers.IO` no formato escolhido, grava `cacheDir/fichas` e emite `shareEvent`; em exceção define erro tipado com mensagem e não emite evento; `onShareHandled()` limpa o evento; `retry()` repete leitura ou geração (depende de T003, T004, T008, T009, T012, T016, T017).
- [x] T019 [P] [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareLauncher.kt`: `buildShareIntent(context, fichaFile): Intent` com `ACTION_SEND`, `type` = MIME, `EXTRA_STREAM` = URI do `FileProvider` (`"${context.packageName}.fileprovider"`, `cache-path "."` já existente), `FLAG_GRANT_READ_URI_PERMISSION` e `EXTRA_TITLE`/título; `share(context, fichaFile)` abre `Intent.createChooser`; sem permissão nova e sem `<queries>` (depende de T003).
- [x] T020 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareSheet.kt` com a `ModalBottomSheet` do contrato: cabeçalho do exemplar, bloco fixo somente leitura, campos opcionais (ligados a `toggleField`), formato em grupo de rádio (`selectFormat`), aviso de privacidade, botão «Gerar e compartilhar» (`PRIMARY`, `ficha-generate`) com estado de geração (`ficha-progress`, texto `ficha_generating`, desabilitado e toque extra ignorado) e «Cancelar» (`ficha-cancel`), erro com «Tentar de novo» (`ficha-retry`); devolve o `FichaFile` do `shareEvent` pelo callback `onShare` e chama `onShareHandled`; usa `MaterialTheme`, `WindowInsets.safeDrawing`, rolagem e `FichaTags` (depende de T001, T002, T018).
- [x] T021 [US1] Ligar a entrada em `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt`: parâmetro `onShare: (FichaFile) -> Unit = {}`, ação «Compartilhar» (`AppActionButton` compacto `SECONDARY`, `ActionPresentation.COMPACT`, marca `exemplar_share`) no slot `actions` do `SubscreenTopBar`, visível só fora de `loading`/`notFound`; hospedar `FichaShareViewModel` + `FichaShareSheet` e lançar `FichaShareLauncher.share` no callback; em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` passar o callback ao detalhe. Sem rota nova (depende de T019, T020).

**Checkpoint**: US1 funcional e testável sozinha (MVP): abrir, confirmar PDF/imagem, gerar, receber arquivo, cancelar e tentar de novo.

---

## Phase 4: User Story 2 - Controlar o que entra na ficha (Priority: P1)

**Goal**: A confirmação lista os campos; opcionais sem dado não aparecem; todos os opcionais, inclusive financeiros, começam desligados; campo desligado nunca entra no arquivo, nome ou metadado; escolhas não são lembradas.

**Independent Test**: Abrir a folha, conferir padrões; marcar e desmarcar opcionais e gerar; conferir presença/ausência no arquivo; fechar e abrir de novo e conferir reset.

### Tests for User Story 2

- [x] T022 [P] [US2] Ampliar `app/src/test/java/br/com/diecastcollector/feature/catalog/FichaShareViewModelTest.kt`: `availableFields` só contém opcionais com dado (sem avaliação → sem `ESTIMATED_VALUE`, sem aquisição → sem `ACQUISITION_DATE`/`PURCHASE_PRICE`, sem local → sem `LOCATION`, notas em branco → sem `NOTES`); `toggleField` ignora campo indisponível; `selectFormat` alterna PDF/Imagem; fechar e abrir de novo restaura PDF e nenhum opcional marcado; gerar com `PURCHASE_PRICE`/`ESTIMATED_VALUE` ligados inclui o total da aquisição e o estimado com data/fonte; gerar com eles desligados não contém os valores (conteúdo e bytes) (depende de T018).
- [x] T023 [P] [US2] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/ficha/PdfFichaWriterTest.kt`: campo opcional desligado não aparece no texto do PDF, no nome do arquivo nem em `/Title`/`/Producer`; campos ligados e com dado aparecem na ordem do contrato; valor estimado sai como «Estimativa» com data e fonte; valor financeiro desligado não deixa rastro no conteúdo do PDF; sem opcionais marcados o bloco «Dados opcionais» não é desenhado.
- [x] T024 [US2] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareSheetTest.kt`: as linhas opcionais mostram apenas os campos com dado (apoio com valor/estimativa/local); todas começam desmarcadas; marcar altera o estado semântico da caixa; trocar formato alterna a seleção do rádio; aviso de privacidade visível; fechar e abrir de novo mostra tudo no padrão seguro.

### Implementation for User Story 2

- [x] T025 [US2] Detalhar a seção de opcionais em `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareSheet.kt`: linhas `ficha-option-<FIELD>` com caixa (`Checkbox`/`Switch`) + rótulo + texto de apoio (local, valor de compra, «Estimativa · data · fonte»); apenas para `availableFields`; todas desmarcadas com `FichaOptions` padrão; rótulo e apoio quebram linha em fonte 200%; sem cor fixa; grupo de formato com `selectableGroup` e `Role.RadioButton`; aviso de privacidade (`ficha_privacy_note`) (depende de T020, T024).
- [x] T026 [US2] Garantir a privacidade no fluxo do ViewModel e do mapper (`FichaShareViewModel.kt` e `FichaContentMapper.kt`): `open()` sempre recria `FichaOptions` no padrão; `generate()` monta `FichaContent` só com campos confirmados e disponíveis; nome do arquivo e metadados sem dado desligado; nenhum opcional desligado é passado aos escritores (depende de T009, T018, T022, T023).

**Checkpoint**: US1 e US2 completas; padrão seguro provado por teste.

---

## Phase 5: User Story 3 - Ficha completa, legível e fiel ao exemplar (Priority: P2)

**Goal**: PDF com todas as fotos na ordem da galeria e paginado; imagem com a foto principal em página única; QR do mesmo identificador das etiquetas; ficha sem fotos com aviso; folha acessível em 360 dp, tablet, paisagem, fonte 200% e temas; erro e cancelamento sem sobras.

### Tests for User Story 3

- [x] T027 [P] [US3] Ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/ficha/PdfFichaWriterTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaImageWriterTest.kt`: PDF com várias fotos mantém a ordem da galeria, uma por imagem embutida, com rótulo do ângulo quando houver, pagina quando não cabe e reduz foto mais alta que a página; foto ausente/ilegível é omitida sem travar; exemplar sem fotos gera PDF/PNG sem bloco de fotos; QR é exatamente `DCC1:EX:<uuid-em-minúsculas>` e decodifica com ZXing para o mesmo exemplar; imagem usa só a foto principal, inclui opcionais confirmados, trunca notas longas no limite de 2400 px e mantém QR ≥ 200 px; metadados neutros nos dois formatos.
- [x] T028 [P] [US3] Ampliar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareSheetTest.kt` e criar `FichaShareWindowTest.kt`: aviso `ficha-no-photos` quando o exemplar não tem fotos; folha em 360 dp, 700 dp e 1.000 dp, retrato e paisagem compacta (lista rola, ações fixas visíveis), fonte 200% sem corte/elipse/sobreposição; tema claro e escuro; alvos ≥ 48 dp; leitor de tela lê rótulo/estado das caixas e o formato selecionado; ordem de foco igual à visual; estado de geração mostra `ficha-generating` e desabilita o botão; erro mostra mensagem, «Tentar de novo» e «Cancelar»; contagens de exemplares/fotos/valores/locais/negociações iguais antes e depois de compartilhar (SC-005) (depende de T025).
- [x] T029 [US3] Cobrir o seletor do Android em teste instrumentado: `FichaShareLauncher.buildShareIntent` aponta `ACTION_SEND`, MIME correto (`application/pdf`/`image/png`), `EXTRA_STREAM` com URI do `FileProvider`, `FLAG_GRANT_READ_URI_PERMISSION` e leitura do URI pelo `ContentResolver` devolvendo os bytes do arquivo; cancelar a folha remove `cacheDir/fichas` (depende de T019, T018).

### Implementation for User Story 3

- [x] T030 [US3] Ajustar o layout e a acessibilidade de `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareSheet.kt` conforme `contracts/ui-contract.md`: `WindowInsets.safeDrawing`, largura máxima de leitura em média/expandida, rolagem na lista com rodapé de ações sempre visível em altura compacta, ações empilhadas quando faltar largura e em uma linha quando couberem, aviso sem fotos (`ficha-no-photos`), estados de carregamento/geração/erro, semântica de caixa/rádio/rótulo, `contentDescription` onde couber, contraste nos dois temas e nenhuma cor/tamanho fixo (depende de T025).
- [x] T031 [US3] Robustecer geração e limpeza em `FichaShareViewModel.kt`, `PdfFichaWriter.kt` e `FichaImageWriter.kt`: carregador de fotos omite arquivo ausente/ilegível sem exceção para o usuário; erro de geração tipado com mensagem `ficha_error_generate`; geração cancelada por fechar a folha não emite evento nem deixa arquivo; pasta `cacheDir/fichas` limpa ao abrir, ao gerar de novo, ao cancelar e ao fechar; nenhum arquivo aparece na galeria; visual da ficha independente do tema do app (depende de T016, T017, T018, T027, T030).

**Checkpoint**: US1, US2 e US3 completas.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Manual, ajuda contextual, verificação de não regressão e evidência.

- [x] T032 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` no capítulo do detalhe do exemplar (`tela: exemplar/{exemplarId}`) explicando «Compartilhar», os campos sempre incluídos, os opcionais e o padrão seguro, os formatos PDF/imagem, o aviso sem fotos e que nada é alterado; atualizar a ajuda contextual do detalhe se houver texto específico; rodar `./gradlew :app:generateManualHelp` e conferir `manualgen: N tópicos` sem rota nova.
- [x] T033 [P] Conferir não regressão e restrições: `git diff --stat` sem mudança em `AppDatabase.VERSION`/migrações, sem permissão nova no `AndroidManifest.xml`, sem dependência nova em `gradle/libs.versions.toml`; `FichaRepository`/`FichaDao` sem método de escrita; nenhuma cor ou tamanho fixo em `FichaShareSheet.kt`; `file_paths.xml` cobre `cacheDir/fichas`.
- [x] T034 Executar os comandos de `specs/037-compartilhar-ficha-exemplar/quickstart.md` (`:core:domain:testDebugUnitTest` de Ficha, `:core:data:testDebugUnitTest` de Ficha, `:app:testDebugUnitTest` de `FichaShareViewModelTest`, `:app:connectedDebugAndroidTest` de `FichaShareSheetTest`, `FichaShareWindowTest` e `FichaImageWriterTest`, `:app:compileDebugKotlin`) e preencher a seção «Evidência» do quickstart com data, testes e resultado.
- [x] T035 [P] Rodar os 11 cenários do quickstart no emulador/aparelho e registrar o resultado na seção «Evidência» (incluindo leitura do QR e abertura do PDF/PNG em app de destino).
- [x] T036 [P] Medir o tempo de geração (SC-003, meta ≤ 2 s) e verificar o funcionamento offline em modo avião (FR-018), registrando tempos e resultado na seção «Evidência».

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: pode começar já; T001 e T002 em paralelo.
- **Foundational (Phase 2)**: depende do Setup e bloqueia todas as histórias. T003, T004 e T009 podem começar em paralelo; T005 depende de T003 (tipos de projeção podem viver no DAO); T006 depende de T005; T007 depende de T004, T005; T008 depende de T007; T010 e T011 em paralelo (T011 depende de T009).
- **US1 (Phase 3)**: depende da Phase 2. T012, T013 e T014 em paralelo (os testes de implementação são escritos antes e falham até T016–T021); T015 depende da folha ainda inexistente (falha até T020/T021); T016 depende de T003, T009, T013; T017 depende de T003, T009, T014; T018 depende de T003, T004, T008, T009, T012, T016, T017; T019 depende de T003; T020 depende de T001, T002, T018; T021 depende de T019, T020.
- **US2 (Phase 4)**: depende da US1. T022 e T023 em paralelo; T024 depende de T020; T025 depende de T020, T024; T026 depende de T009, T018, T022, T023.
- **US3 (Phase 5)**: depende da US1. T027 e T028 em paralelo (T028 depende de T025 para os opcionais); T029 depende de T019, T018; T030 depende de T025; T031 depende de T016, T017, T018, T027, T030.
- **Polish (Phase 6)**: depende de US1, US2 e US3. T032, T033, T035 e T036 em paralelo; T034 depois de T031 e T030.

### User Story Dependencies

- **US1 (P1)**: começa depois da Phase 2; sem dependência de outras histórias.
- **US2 (P1)**: amplia a folha e o ViewModel da US1; testável sozinha por marcações, formatos e ausência de valores no arquivo.
- **US3 (P2)**: amplia os escritores e a folha da US1/US2; testável sozinha por geração de várias fotos, PNG, QR, acessibilidade e classes de janela.

### Within Each User Story

- Testes antes da implementação correspondente; devem falhar antes de implementar.
- Domínio antes de dados antes de ViewModel antes de folha antes de ligação na tela.
- Parar no checkpoint e validar a história.

### Parallel Opportunities

- T001 e T002 (Setup).
- T003, T004 e T009 (Foundational); T010 e T011 (testes de domínio/mapper).
- T012, T013 e T014 (testes US1).
- T022 e T023 (testes US2).
- T027 e T028 (testes US3).
- T032, T033 e T035 (Polish).

---

## Parallel Example: User Story 1

```bash
# Testes da US1 em paralelo:
Task: "T012 Criar FichaShareViewModelTest (Robolectric + Turbine)"
Task: "T013 Criar PdfFichaWriterTest (JUnit puro)"
Task: "T014 Criar FichaImageWriterTest (instrumentado)"

# Escritores em paralelo (arquivos diferentes):
Task: "T016 Criar PdfFichaWriter"
Task: "T017 Criar FichaImageWriter"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup (T001–T002).
2. Phase 2: Foundational (T003–T011).
3. Phase 3: US1 (T012–T021).
4. **STOP and VALIDATE**: abrir o detalhe de um exemplar, tocar «Compartilhar», gerar PDF e imagem, conferir o arquivo no seletor; cancelar sem sobras.
5. Se aprovado, seguir para US2 e US3.

### Incremental Delivery

1. Setup + Foundational → leitura, conteúdo e nomes prontos.
2. US1 → fluxo mínimo de compartilhamento (MVP).
3. US2 → controle de privacidade e campos opcionais provado em teste.
4. US3 → PDF paginado com todas as fotos, PNG, QR, acessibilidade, classes de janela e robustez.
5. Polish → manual, não regressão e evidência no quickstart.

---

## Notes

- Sem nova permissão, sem migração, sem dependência nova e sem dado persistido.
- `FichaRepository` e `FichaDao` só expõem leitura; não criar métodos de escrita.
- Nenhuma cor ou tamanho fixo na folha: usar `MaterialTheme`; a ficha gerada tem visual fixo de documento.
- Evitar conflito de arquivos: T018/T022/T026/T031 editam o mesmo ViewModel em ordem; T020/T025/T030 editam a mesma folha em ordem; T013/T023/T027 editam o mesmo teste de PDF em ordem; T015/T024/T028 editam o mesmo teste de folha em ordem.
- Testes que geram arquivos devem limpar `cacheDir/fichas` antes e depois.
- O seletor real do Android não é aberto em teste: a folha recebe callback `onShare` e o launcher é testado pelo `Intent`/URI.
