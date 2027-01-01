# Tasks: Gerador de anúncios visuais

**Input**: Design documents from `/specs/038-gerador-anuncios-visuais/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ui-contract.md, contracts/ad-format.md, quickstart.md

**Tests**: Incluídos. A constituição (Art. I.13, Art. V, V.10, Art. VII) e a spec (seção 16) exigem testes de domínio, de Room/migração, de render e de fluxo.

**Organization**: tarefas agrupadas por história de usuário (US1–US6), na ordem de prioridade da spec.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência de tarefa incompleta)
- **[Story]**: história da tarefa (US1–US6). Setup, Foundational e Polish não levam rótulo.
- Caminhos exatos em cada tarefa.

## Path Conventions

- App Android: `app/src/main/java/br/com/diecastcollector/`, `app/src/test/java/br/com/diecastcollector/`, `app/src/androidTest/java/br/com/diecastcollector/`, `app/src/main/res/values/strings.xml`
- Domínio: `core/domain/src/main/kotlin/br/com/diecastcollector/domain/`, `core/domain/src/test/kotlin/br/com/diecastcollector/domain/`
- Dados: `core/data/src/main/kotlin/br/com/diecastcollector/data/`, `core/data/src/test/kotlin/br/com/diecastcollector/data/`
- Docs: `docs/manual/MANUAL_USUARIO_COMPLETO.md`, `README.md`, `docs/dependencias.md`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: esqueleto de strings, marcas de teste e pastas da feature.

- [x] T001 Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdTags.kt` com as marcas do `contracts/ui-contract.md` (`ad_action_generate`, `ad_list`, `ad_editor`, `ad_step`, `ad_price`, `ad_payment_chips`, `ad_pickup`, `ad_pickup_toggle`, `ad_contact_toggle`, `ad_promo`, `ad_template`, `ad_format`, `ad_preview_image`, `ad_save`, `ad_share`, `ad_status`, `ad_preferences`, `ad_withdraw`) e adicionar em `app/src/main/res/values/strings.xml` o bloco inicial de strings pt-BR com prefixo `ad_` (títulos, etapas, rótulos, sugestões, frases de retirada, estados, erros `ad_error_price`, `ad_error_payment`, `ad_error_other_payment`, `ad_error_contact`, `ad_error_pickup`, `ad_error_save`, `ad_error_render`).
- [x] T002 [P] Registrar em `docs/dependencias.md` que a feature não adiciona dependências nem permissões novas em Android 10+ (e que `WRITE_EXTERNAL_STORAGE` é solicitada só em API 26–28 ao salvar na galeria).

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: domínio, banco/migração, repositório, preferências e renderização da imagem. Nenhuma história começa sem esta fase.

**Constraints verbatim (data-model.md)**: preço individual `> 0` e `≤ 100_000_000` centavos; lote `items.size ≥ 2` e ao menos 1 preço entre unitários e do conjunto; `quantity ∈ 1..99`; `promoText.length ≤ 80`; `contact.length ≤ 80` se ligado; `paymentOtherText.length ≤ 40` se outro; `paymentConditionText.length ≤ 60` se outra; textos de retirada ≤ 60; nenhum campo `series`, `internalCode`, `acquisition`, `valuation`, `notes` ou endereço completo.

- [x] T003 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/AdvertisementModels.kt` com `Advertisement`, `AdvertisementItem`, `AdPreferences`, `AdvertisementContent`, `AdItemContent`, `AdFile`, `AdvertisementKind { INDIVIDUAL, BATCH }`, `AdvertisementStatus { AVAILABLE, RESERVED, CLOSED, WITHDRAWN }`, `AdsTemplate { SPORT, PREMIUM, PROMO, BATCH }`, `AdsFormat { VERTICAL, SQUARE }`, `AdPriceMode { FIXED, NEGOTIABLE }`, `AdPaymentMethod { PIX, CASH, CREDIT_CARD, DEBIT_CARD, BANK_TRANSFER, OTHER }`, `AdPaymentCondition { ON_RESERVATION, ON_PICKUP, OTHER }`, `AdPickupPhrase { HANDS_ON, AGREED_LOCATION, INFORMED_CITY }` e `FICHA`/`ADS_APP_NAME = "Diecast Collector"`; invariantes de preço, textos e quantidades no domínio. Teste: `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/AdvertisementModelsTest.kt`.
- [x] T004 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRules.kt`: validação de etapas, preço pt-BR (`R$ 1.234,56`), condição do preço única para o anúncio inteiro (individual e lote), sugestões de texto promocional respeitando `SALE`/`TRADE`, frases de retirada, exigência de cidade/UF só com `Exibir retirada`, e montagem de `AdvertisementContent` sem série/financeiros/notas/endereço completo. Teste: `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/AdvertisementRulesTest.kt`.
- [x] T005 [P] Criar `core/domain/src/main/kotlin/br/com/diecastcollector/domain/repository/AdvertisementRepository.kt`: `observeAll`, `observeById`, `getById`, `save` (transacional), `updateStatus`, `updateItemPhoto`, `loadPreferences`, `savePreferences`, `clearPreferences`, consulta de exemplares disponíveis por ids. Nenhum método escreve no acervo.
- [x] T006 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/AdvertisementEntity.kt` (`advertisement`), `AdvertisementItemEntity.kt` (`advertisement_item`, FK `ad_id` CASCADE, `exemplar_id` RESTRICT, `photo_id` SET NULL, único `(ad_id, exemplar_id)`) e `AdvertisementPaymentEntity.kt` (`advertisement_payment`, PK `(ad_id, method)`), com colunas e índices do `data-model.md`.
- [x] T007 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/AdvertisementDao.kt`: CRUD, upsert transacional de anúncio + itens + pagamentos, consulta da lista com contagem de itens (sem N+1), leitura de um anúncio com itens e pagamentos, mudança de estado com `row_version`.
- [x] T008 Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt`: `VERSION = 6`, registrar as 3 entidades e `AdvertisementDao`, adicionar `MIGRATION_5_6` aditiva. Teste: `core/data/src/test/kotlin/br/com/diecastcollector/data/db/Migration5To6Test.kt` (ida e reversão) e manter verdes os testes de migração existentes (depende de T006, T007).
- [x] T009 [P] Atualizar `core/data/src/main/kotlin/br/com/diecastcollector/data/db/DatabaseSchema.kt` (`TABLES`, `EXPORT_TABLES`, `MERGE_ORDER`, `PRIMARY_KEYS` com `advertisement_payment → [ad_id, method]`) e `core/domain/src/main/kotlin/br/com/diecastcollector/domain/backup/BackupService.kt` (`ReportEntity.canonical`: `advertisements`, `advertisementItems`, `advertisementPayments`). Testes: `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/DatabaseIntegrityTest.kt`, `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/AdvertisementBackupTest.kt`.
- [x] T010 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImpl.kt` e mapeadores; registrar em `core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt`. Regras: `save` grava tudo numa transação; `updateStatus` não toca acervo; preferências em `app_setting` chave `ads.preferences` (JSON versionado; limpar apaga a chave) (depende de T003, T005, T007). Teste: `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/AdvertisementRepositoryImplTest.kt`.
- [x] T011 [P] Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsContentMapper.kt` e `AdsStyle.kt` (tokens de paleta/tipografia dos modelos Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo, Catálogo e Lote; os 6 novos ampliados pela SPEC 042; `appName = "Diecast Collector"`; nenhum campo proibido). Teste: `core/data/src/test/kotlin/br/com/diecastcollector/data/ads/AdsContentMapperTest.kt` (verifica ausência de série, frete, aquisição, estimado, notas, código interno, endereço completo).
- [x] T012 Criar `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsRenderer.kt` (interface) e `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsImageWriter.kt` (Bitmap/Canvas, Kotlin/Android puro, sem dependência nova): JPEG qualidade 92; `VERTICAL` 1080 × 1920 e `SQUARE` 1080 × 1080; margens 64 px (vertical) e 56 px (quadrado); foto em proporção sem distorção; espaço reservado legível; texto com quebra/redução e nunca cortado ou sobreposto; 9 modelos × 2 formatos (3 originais + 6 da SPEC 042); lote com grade de até 6 fotos e total. Testes: `core/data/src/test/kotlin/br/com/diecastcollector/data/ads/AdsRendererContractTest.kt` e `AdsImageWriterTest.kt` (Robolectric: dimensões, pixels de fundo/preço, limites de texto, ausência de EXIF/metadados no JPEG gerado).
- [x] T013 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/db/AdvertisementDaoTest.kt` (Room em memória: FKs RESTRICT/SET NULL/CASCADE, upsert transacional, lista sem N+1, `row_version`) (depende de T007).

**Checkpoint**: domínio, banco, migração, repositório, backup e renderização prontos; histórias podem começar.

---

## Phase 3: User Story 1 - Gerar anúncio individual (Priority: P1) 🎯 MVP

**Goal**: a partir do detalhe de um exemplar disponível, gerar, salvar e compartilhar um anúncio individual.

**Independent Test**: abrir exemplar com oferta `SALE`, tocar **Gerar anúncio**, preencher etapas, gerar arte, salvar em `Pictures/DiecastCollector` e compartilhar pelo seletor; o anúncio é gravado em Meus anúncios e o acervo fica igual.

### Tests for User Story 1

- [x] T014 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarDetailAdActionTest.kt`: ação aparece com exemplar `OWNED` e oferta `SALE`/`TRADE`/`BOTH`; não aparece com `UNAVAILABLE` ou sem oferta (depende de T017).
- [x] T015 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdEditorViewModelTest.kt`: validação por etapa, preço, pagamento, contato, retirada, geração de pré-visualização/imagem final, gravação do anúncio só em **Salvar**/**Compartilhar**, descarte sem gravar, estado preservado em `SavedStateHandle`, falha de render (depende de T018).
- [x] T016 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdImageSaverTest.kt` (Robolectric: MediaStore API ≥ 29 sem permissão; API 26–28 com permissão concedida/negada) e `AdShareLauncherTest.kt` (`ACTION_SEND` imagem JPEG, URI `FileProvider`, grant de leitura) (depende de T021, T022).

### Implementation for User Story 1

- [x] T017 [US1] Em `app/src/main/java/br/com/diecastcollector/feature/catalog/ExemplarDetailScreen.kt`, exibir **Gerar anúncio** (`AppActionButton` compacto `SECONDARY`, marca `ad_action_generate`) na barra de ações somente quando o exemplar está `OWNED` e a oferta reativa é `SALE`, `TRADE` ou `BOTH`; ocultar nos demais casos.
- [x] T018 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt` (`@HiltViewModel`, `SavedStateHandle`): 4 etapas, validação, carregamento de exemplar/fotos/oferta, preferências, debounce de pré-visualização (~150 ms), render final em `Dispatchers.IO`, gravação do anúncio no toque de **Salvar**/**Compartilhar** (sem botão «Salvar anúncio»), limpeza de `cacheDir/anuncios/`, erros tipados (depende de T004, T005, T010, T011, T012).
- [x] T019 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt`: 4 etapas (Dados e foto; Preço e pagamento; Retirada, contato e texto; Pré-visualização e arte), seleção de foto do próprio exemplar (padrão principal), campos somente leitura de modelo/fabricante/escala (sem série), preço e condição Fixo/Negociável (uma para o anúncio inteiro), chips de pagamento + Outra forma, condição de pagamento, **Exibir retirada** (cidade/UF obrigatórias se ligado), frase de retirada, **Exibir contato**, texto promocional com sugestões, **Salvar**, **Compartilhar**, mensagem de erro acionável com **Tentar de novo** (FR-037); sem botão «Salvar anúncio» (depende de T001, T018).
- [x] T020 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdPreview.kt`: exibe o `Bitmap` da pré-visualização com `ContentScale.Fit`, `contentDescription` «Pré-visualização do anúncio» e estado de geração (depende de T001).
- [x] T021 [US1] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdImageSaver.kt`: gravação via `MediaStore` em `Pictures/DiecastCollector` (API ≥ 29 sem permissão; API 26–28 solicita `WRITE_EXTERNAL_STORAGE` em contexto, com recusa tratada como caminho válido); nome `anuncio-<8 primeiros caracteres do id>.jpg`; erro acionável sem perder os dados (depende de T001).
- [x] T022 [US1] Reutilizar/extrair launcher de compartilhamento em `app/src/main/java/br/com/diecastcollector/feature/ads/AdShareLauncher.kt` (padrão de `app/src/main/java/br/com/diecastcollector/feature/catalog/FichaShareLauncher.kt`): `ACTION_SEND` `image/jpeg`, `EXTRA_STREAM` via `FileProvider`, `FLAG_GRANT_READ_URI_PERMISSION`; limpa temporários ao fechar (depende de T001).
- [x] T023 [US1] Adicionar em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` as rotas `Ads` (lista) e `AdEditor` (criação/edição com `adId`, `exemplarId`, `kind`) e ligar o detalhe à rota de criação individual; retorno preserva o estado (depende de T017, T019).
- [x] T024 [P] [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdEditorScreenTest.kt`: fluxo feliz em 4 etapas, validações, Salvar gera arquivo e anúncio, Compartilhar emite intent, erro de geração mostra **Tentar de novo** e recupera, rotas e retorno, estado preservado após recriação (depende de T019, T020, T023).
- [x] T025 [P] [US1] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdPersistenceOnSaveTest.kt`: tocar em **Salvar** ou **Compartilhar** grava o anúncio; sair antes não cria anúncio; nenhuma alteração em exemplar, oferta, negociação ou foto (depende de T018).

**Checkpoint**: US1 funcional e testável sozinha (MVP): gerar, salvar, compartilhar e gravar anúncio individual; acervo intacto.

---

## Phase 4: User Story 2 - Conferir e editar antes de gerar (Priority: P1)

**Goal**: a pré-visualização reflete cada alteração e é igual à imagem final; erro visível bloqueia a geração.

**Independent Test**: alterar modelo, foto, preço, texto, pagamento, retirada e contato e ver a arte mudar sem corte; comparar pré-visualização e arquivo final.

### Tests for User Story 2

- [x] T026 [P] [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdEditorWindowClassTest.kt`: compacta (360 dp), média e expandida, paisagem, fonte 200%, tema claro/escuro; sem corte, sobreposição ou elemento inacessível (depende de T028, T029).
- [x] T027 [P] [US2] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdPreviewSyncTest.kt`: cada alteração atualiza a pré-visualização com debounce; imagem final é idêntica à pré-visualização; erro de validação bloqueia gerar/salvar/compartilhar com causa visível (depende de T026).

### Implementation for User Story 2

- [x] T028 [US2] Ampliar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt`: atualização da pré-visualização a cada alteração (com debounce e cancelamento do render anterior), troca de modelo (os 9 modelos individuais: Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo) e formato (Vertical/Quadrado) refletida na arte, validação contínua por etapa, imagem final renderizada pelo mesmo pipeline da pré-visualização (depende de T018).
- [x] T029 [US2] Ampliar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt` e `AdPreview.kt`: layout em dois painéis em janela expandida (formulário + pré-visualização), largura de leitura limitada em média/expandida, resumo de erros no topo, indicador de geração e bloqueio de toques repetidos (depende de T019, T020, T028).

**Checkpoint**: edição em tempo real e pré-visualização fiel provadas em teste nas classes de janela.

---

## Phase 5: User Story 3 - Anúncio de lote (Priority: P2)

**Goal**: selecionar 2+ exemplares disponíveis e gerar uma arte conjunta com preços independentes, quantidade e total.

**Independent Test**: selecionar exemplares com preços diferentes, gerar o lote, conferir preços por item, preço do conjunto, quantidade e grade de fotos.

### Tests for User Story 3

- [x] T030 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdBatchViewModelTest.kt`: só `OWNED` com oferta `SALE`/`TRADE`/`BOTH`; mínimo 2; preços unitários independentes; preço do conjunto opcional; ao menos um preço; quantidade `1..99`; template `BATCH` obrigatório; item que deixa de estar disponível é removido com aviso; mais de 6 exemplares informa o total (depende de T032).
- [x] T031 [P] [US3] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/duplicates/DuplicatesAdEntryTest.kt`: iniciar anúncio individual e lote a partir de `app/src/main/java/br/com/diecastcollector/feature/duplicates/DuplicatesScreen.kt`; só disponíveis entram; regras de duplicidade inalteradas (depende de T033); e ampliar `core/data/src/test/kotlin/br/com/diecastcollector/data/ads/AdBatchWriterTest.kt`: lote com 2, 6 e 7 exemplares, preço por item e do conjunto, quantidade, nenhum corte.

### Implementation for User Story 3

- [x] T032 [US3] Ampliar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorViewModel.kt`: modo lote (seleção, reconferência de disponibilidade na geração, preços por unidade por item, preço do conjunto, quantidade por item, remover/adicionar itens) (depende de T018).
- [x] T033 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/duplicates/DuplicatesScreen.kt`, adicionar ação para iniciar anúncio individual/lote com seleção múltipla dos exemplares disponíveis, abrindo `AdEditor`; ampliar `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt` e `AdTags.kt` com a etapa 1 e a etapa 2 do lote (lista de itens, foto, preço unitário, preço do conjunto, quantidade) (depende de T019, T023, T032).

**Checkpoint**: lote funcional e testável sozinho, com Duplicados iniciando a criação sem mudar regras de duplicidade.

---

## Phase 6: User Story 4 - Preferências comerciais (Priority: P2)

**Goal**: salvar preferências e preencher novos anúncios, sem que editar um anúncio altere as preferências.

**Independent Test**: salvar preferências, abrir novo anúncio preenchido, alterar um campo e conferir que a preferência continua igual; limpar e conferir campos vazios.

### Tests for User Story 4

- [x] T034 [P] [US4] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdPreferencesTest.kt`: preferências preenchem novo anúncio (formas de pagamento, condição, cidade/UF/bairro, texto, contato); contato só entra na arte com **Exibir contato** ligado; salvar anúncio não altera preferências; limpar apaga a chave `ads.preferences`; limpar não apaga anúncios; sem preferência salva, o campo de contato abre vazio e nunca é preenchido com dados do dispositivo ou de conta (FR-020) (depende de T035).

### Implementation for User Story 4

- [x] T035 [US4] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdPreferencesSheet.kt` e ampliar `AdEditorViewModel.kt`/`AdEditorScreen.kt`: botão **Salvar como preferências** e **Limpar preferências**; preencher campos do novo anúncio com as preferências salvas (contato guardado só aparece na arte com o seletor ligado); campo de contato só é preenchido por digitação ou preferência salva, nunca por dados do dispositivo ou de conta (FR-020); salvar preferências é ação explícita (depende de T010, T018, T019).

**Checkpoint**: preferências preenchem, salvam, limpam e não são alteradas por edição de anúncio.

---

## Phase 7: User Story 5 - Meus anúncios (Priority: P3)

**Goal**: listar, visualizar, compartilhar de novo, editar, gerar nova arte, mudar estado e retirar/reativar anúncios sem alterar o acervo.

**Independent Test**: gerar um anúncio, abrir **Meus anúncios**, mudar estado para Retirado, conferir acervo igual, reativar e compartilhar.

### Tests for User Story 5

- [x] T036 [P] [US5] Criar `app/src/test/java/br/com/diecastcollector/feature/ads/AdsListViewModelTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdsListScreenTest.kt`: lista com título/preço/estado/data; botões **Novo anúncio individual** e **Novo anúncio de lote** (vazio e lista); ações visualizar, compartilhar, editar, gerar nova arte, mudar estado; `CLOSED` exige confirmação explícita; `WITHDRAWN` não compartilha e oferece reativar; não existe exclusão definitiva; estado vazio (depende de T037, T038).
- [x] T037 [P] [US5] Criar `app/src/test/java/br/com/diecastcollector/feature/catalog/ExemplarDeleteWithAdTest.kt`: excluir exemplar com anúncio é bloqueado com mensagem explicativa; arquivar/vender/trocar não apaga o anúncio; excluir exemplar sem anúncio continua funcionando (depende de T038).

### Implementation for User Story 5

- [x] T038 [US5] Criar `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListScreen.kt` e `app/src/main/java/br/com/diecastcollector/feature/ads/AdsListViewModel.kt`: lista com miniatura/título/preço/estado/data; botões **Novo anúncio individual** e **Novo anúncio de lote** (estado vazio e lista, FR-003); ações visualizar, compartilhar, editar, gerar nova arte, mudar estado (Disponível/Reservado/Negociação concluída/Retirado), confirmações, reativar, estado vazio; bloquear exclusão de exemplar com anúncio com explicação no fluxo existente; atalho **Meus anúncios** em `app/src/main/java/br/com/diecastcollector/feature/catalog/CatalogScreen.kt` e rota `Ads` em `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` (depende de T005, T010, T023).

**Checkpoint**: ciclo completo do anúncio (gerar, listar, editar, mudar estado, retirar/reativar) sem tocar no acervo.

---

## Phase 8: User Story 6 - Exemplar sem fotografia (Priority: P3)

**Goal**: avisar e gerar a arte com espaço reservado quando o exemplar não tem foto.

**Independent Test**: iniciar anúncio de exemplar sem foto, ver aviso, confirmar e conferir arte com espaço reservado.

### Tests for User Story 6

- [x] T039 [P] [US6] Ampliar `app/src/test/java/br/com/diecastcollector/feature/ads/AdEditorViewModelTest.kt` e `core/data/src/test/kotlin/br/com/diecastcollector/data/ads/AdsImageWriterTest.kt`: exemplar sem foto avisa e permite continuar/cancelar; arte com espaço reservado legível; foto escolhida apagada depois usa espaço reservado ou pede nova escolha sem quebrar os demais dados (depende de T040).

### Implementation for User Story 6

- [x] T040 [US6] Ampliar `AdEditorViewModel.kt` e `AdEditorScreen.kt`: fluxo de aviso sem foto (continuar com espaço reservado ou cancelar) e fallback quando a foto escolhida não existe mais (o desenho do espaço reservado já está em T012), sem usar foto de outro exemplar (depende de T012, T018, T019).

**Checkpoint**: exemplar sem foto e foto removida tratados sem bloqueio e sem imagem trocada.

---

## Phase 9: Polish & Cross-Cutting Concerns

- [ ] T041 Acessibilidade e strings: revisar `app/src/main/res/values/strings.xml` (todos os textos pt-BR com prefixo `ad_`), descrições semânticas, ordem de foco, alvos ≥ 48 dp, contraste ≥ 4.5:1, fonte 200%. Criar `app/src/androidTest/java/br/com/diecastcollector/feature/ads/AdAccessibilityTest.kt`. *(Permanece aberta/não concluída: R-11 TalkBack e R-12 ordem de foco seguem parciais — ressalvas não impeditivas da auditoria v5.)*
- [x] T042 [P] Documentação: atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` com capítulo **Anúncios** e referências em §15 (detalhe do exemplar) e §21 (Duplicados); ajuda contextual dos novos pontos de entrada; `README.md` e `docs/dependencias.md` se necessário.
- [ ] T043 Verificação final: executar as suítes focadas e de regressão de exemplar, Duplicados, Negociação, Ficha 037, backup, integridade e migração 5→6; registrar evidências do `quickstart.md` (incluindo classes compacta e expandida, temas claro/escuro/fonte 200%, operação em modo avião sem rede e ausência de permissão `INTERNET` no manifesto); registrar tempos medidos de abertura, pré-visualização e geração final (SC-001, SC-004). *(Parcial: regressão executada e aprovada na auditoria v5 — 1.262/1.262 testes; ressalvas B-04, B-05, R-11 e R-12 permanecem. Não marcada como concluída.)*
- [x] T044 Produzir `specs/038-gerador-anuncios-visuais/analysis.md` (portão G5): matriz de rastreabilidade Constituição ↔ spec (FR/SC) ↔ plano ↔ tarefas ↔ testes, sem contradição; apontar requisito sem teste.

---

## Phase 10: Correções da segunda auditoria (P-01..P-14)

Relatório e evidências: [docs/correcoes-gerador-anuncios-2026-12-26.md](../../docs/correcoes-gerador-anuncios-2026-12-26.md) e `build/ads-correcoes-3/`.

- [x] T045 P-01/P-03 — Grade do lote com legenda fora da foto e altura mínima por cenário (`AdsImageWriter`).
- [x] T046 P-02 — Preço e condição do lote sem sobreposição, com ajuste por largura e altura (`FontMetrics`).
- [x] T047 P-04 — `selectedPhotoId` propagado em `ExemplarReadOnly`.
- [x] T048 P-05 — Código interno removido do formulário de anúncio e do diálogo de lote em Duplicados.
- [x] T049 P-06 — `AdvertisementRules.suggestionsFor` + uso dos exemplares selecionados; teste de domínio.
- [x] T050 P-07 — Aviso tonal de foto ausente no armazenamento antes de gerar.
- [x] T051 P-08 — Texto promocional em até 2 linhas, sem truncar 80 caracteres.
- [x] T052 P-09 — Rolagem reposicionada no topo a cada etapa.
- [x] T053 P-10 — Erros inline por etapa em `Card` tonal; Snackbar de validação suprimido.
- [x] T054 P-11 — Miniatura compacta no card de Meus anúncios; arte completa no visualizador.
- [x] T055 P-12 — Confirmação de descarte com `BackHandler` + `AlertDialog` quando `dirty`.
- [x] T056 P-13 — Rascunho e etapa em `SavedStateHandle` (`Serializable`); teste de restauração. Morte de processo no aparelho não simulada.
- [x] T057 P-14 — `pickupPhrase` persistido, carregado e aplicado das preferências; testes de domínio, repositório e ViewModel.
- [x] T058 Validação visual (64 artes reais) e funcional no emulador API 36; integridade do banco conferida; relatório produzido. Ver ressalvas da seção 6 do relatório.

---

## Phase 11: Auditorias finais e encerramento (v3–v5)

Relatórios: [v3](../../docs/auditoria-gerador-anuncios-2026-12-27-v3.md), [v4](../../docs/auditoria-gerador-anuncios-2026-12-27-v4.md) e [v5](../../docs/auditoria-gerador-anuncios-2026-12-27-v5.md). Evidências: `build/ads-audit-3/`, `build/ads-audit-4/`, `build/ads-audit-5/`.

- [x] T059 P-15 — Rolagem dos diálogos.
- [x] T060 P-20 — Atualização do manual do usuário.
- [x] T061 P-21 — Ajuda contextual.
- [x] T062 P-23 — Composição visual.
- [x] T063 P-24 — Compilação AndroidTest (`:app:assembleDebugAndroidTest` OK).
- [x] T064 P-25 — Numeração e referências do manual (capítulos 40 e 41).
- [x] T065 P-26 — Contrato e US4 #4 (anúncio Retirado e Reativar na lista).
- [x] T066 P-27 — Revalidação de disponibilidade antes de gerar, salvar ou compartilhar (18 testes novos; regressão 1.262/1.262).
- [x] T067 Encerramento formal da SPEC 038: documentação atualizada e parecer registrado.

**Status final**: CONCLUÍDA COM RESSALVAS (2026-12-27) — parecer **APROVADO COM RESSALVAS** (auditoria v5). Execução 100% (69/69), aprovação 94,2% (65 aprovados, 4 parciais), 0 reprovados, 0 bloqueados, 0 não executados; 0 defeitos impeditivos conhecidos.

**Ressalvas não impeditivas aceitas**: B-04 (falha real de I/O/disco cheio não simulada), B-05 (memória em massa ampliada não medida; lote de 8 validado), R-11 (TalkBack sem validação falada completa) e R-12 (ordem de foco sem navegação manual completa). Cobertura complementar: API 26 validada; APIs 27 e 28 não validadas individualmente; compartilhamento real validado; WhatsApp não validado especificamente; P-03 aprovado incluindo lote de 8.

**Pendência externa (SPEC 037)**: `FichaShareViewModelTest` intermitente — passou na reexecução; não alterado; investigar separadamente no escopo da SPEC 037.

Encerramento: [docs/encerramento-spec-038.md](../../docs/encerramento-spec-038.md).

---

## Phase 12: Correção de navegação Wizard (2026-12-27)

Relatório de origem: correção solicitada após auditoria v5; evidências em `build/audit-038-nav/`.

- [x] T068 Editor como rota única com etapas internas; `AdEditorUiState.finished` sinaliza apenas salvamento bem-sucedido; `onSaved` grava `RouteArgs.AD_SAVED_MESSAGE` na entrada anterior e faz `popBackStack()`.
- [x] T069 Guardas em `runFinal()` contra `busy`, `finished` e compartilhamento duplicado; `discardDraft()` limpa rascunho temporário e chaves do `SavedStateHandle`.
- [x] T070 X em todas as quatro etapas com descrição acessível «Fechar gerador de anúncios» e área de toque ≥ 48 dp; confirmação «Descartar anúncio?» com «Continuar editando» e «Descartar e sair»; fechamento direto sem dados pendentes.
- [x] T071 `BackHandler` e confirmação de descarte em `AdEditorContent`; Voltar do Android segue a regra da seta.
- [x] T072 Compartilhamento mantém a etapa 4 (limitação documentada do Android); mensagem de salvamento exibida pela tela de origem via `Snackbar`.
- [x] T073 Testes unitários em `AdEditorViewModelTest.kt` (salvamento, erro, toques repetidos, compartilhamento, cancelamento, falha, tentativa novamente, descarte, navegação entre etapas).
- [x] T074 Teste instrumentado `AdEditorNavigationTest.kt` (X, acessibilidade, confirmação, fechamento, Voltar, classes de janela e temas claro/escuro); 9/9 no API 36 e 9/9 no API 26.
- [x] T075 Documentação da SPEC 038 atualizada (spec/plan/tasks/ui-contract/manual/encerramento).
- [x] T076 Validação final (2026-12-28): suíte unitária completa 1.271/1.271; instrumentados 20/20 no API 36 e 20/20 no API 26 (`AdEditorNavigationTest`, `FichaShareSheetTest`, `FichaShareWindowTest`); `:app:assembleDebug` e `:app:assembleDebugAndroidTest` OK. Verificações manuais de TalkBack, ordem de foco e revisão visual completa permanecem pendentes.

## Phase 13: Ajuste de UX — Navegação do Gerador (2026-12-28)

Relatório de origem: ajuste de UX da SPEC 038; evidências em `build/audit-038-ux/`. Substitui T070/T074 quanto ao X e ao botão Voltar do rodapé.

- [x] T077 Remover o ícone X do cabeçalho nas quatro etapas; manter seta Voltar, título, indicador de etapa e progresso.
- [x] T078 Substituir o botão Voltar do rodapé por Cancelar nas quatro etapas (secundário); etapas 1–3 com Cancelar/Continuar e etapa 4 com Cancelar/Salvar/Compartilhar.
- [x] T079 Reutilizar a confirmação e `discardDraft()`: «Descartar alterações?» com «As alterações não salvas serão descartadas. Deseja realmente sair?», «Continuar editando» e «Descartar e sair»; sem alterações, retorno direto à origem.
- [x] T080 Atualizar `AdEditorNavigationTest.kt` (10 testes: ausência do X, Cancelar nas quatro etapas, cancelamento com/sem dados, continuar editando, descarte, seta, Voltar do Android, área de toque, acessibilidade, temas claro/escuro e classes de janela).
- [x] T081 Atualizar documentação: spec (FR-053 a FR-055), plan, tasks, ui-contract, manual do usuário e encerramento; remover referências ao X e ao Voltar do rodapé como controles existentes.
- [x] T082 Validar: 21/21 instrumentados no API 36 e 21/21 no API 26; suíte unitária completa 1.271/1.271; `:app:assembleDebug` e `:app:assembleDebugAndroidTest` OK.
- [x] T083 Etapa 1: dados do exemplar em cartão com título «Informações do exemplar» (Modelo, Fabricante e Escala), sem «Somente leitura»; teste `cartaoDoExemplarMostraInformacoesSemSomenteLeitura`; `AdEditorNavigationTest` 11/11 no API 36 e APK release gerado.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 Setup (T001–T002)**: sem dependências; pode começar já.
- **Phase 2 Foundational (T003–T013)**: depende de T001; bloqueia todas as histórias.
- **Phase 3 US1 (T014–T025)**: depende de T003–T012; entrega o MVP.
- **Phase 4 US2 (T026–T029)**: depende de T018–T020 (US1).
- **Phase 5 US3 (T030–T033)**: depende de T018–T020 e T023; pode rodar em paralelo com US2/US4 depois de US1.
- **Phase 6 US4 (T034–T035)**: depende de T010, T018, T019; pode rodar em paralelo com US2/US3.
- **Phase 7 US5 (T036–T038)**: depende de T018–T023; pode rodar depois de US1/US3.
- **Phase 8 US6 (T039–T040)**: depende de T012, T018, T019; pode rodar em paralelo com US2/US3/US4.
- **Phase 9 Polish (T041–T044)**: depende de todas as histórias; T041 deve vir antes de T043/T044.

### User Story Dependencies

- US1: sem dependência de outra história (MVP).
- US2: depende de US1.
- US3: depende de US1.
- US4: depende de US1/US3 (preferências completas incluem retirada).
- US5: depende de US1/US3.
- US6: depende de US1.

### Within Each User Story

- Testes primeiro (quando listados); depois implementação na ordem de dependência indicada em cada tarefa.
- Arquivos editados em sequência não podem ficar `[P]` (ex.: `AdEditorViewModel.kt` em T018/T028/T032/T035/T040; `AdEditorScreen.kt` em T019/T029/T033/T035/T040; `AdsImageWriter.kt` em T012/T040).

---

## Parallel Example: User Story 1

```bash
# Testes da US1 em paralelo (arquivos diferentes):
Task: "T014 ExemplarDetailAdActionTest"
Task: "T015 AdEditorViewModelTest"
Task: "T016 AdImageSaverTest + AdShareLauncherTest"

# Implementação independente em paralelo:
Task: "T021 AdImageSaver"
Task: "T022 AdShareLauncher"
```

## Parallel Example: User Story 3

```bash
Task: "T030 AdBatchViewModelTest"
Task: "T031 DuplicatesAdEntryTest + AdBatchWriterTest"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Phase 1: Setup (T001–T002).
2. Phase 2: Foundational (T003–T013).
3. Phase 3: US1 (T014–T025).
4. **STOP and VALIDATE**: gerar, salvar e compartilhar um anúncio individual; anúncio gravado em Meus anúncios; acervo intacto.
5. Se aprovado, seguir para US2, US3, US4, US6 e US5.

### Incremental Delivery

1. Setup + Foundational → modelos, banco (migração 5→6), repositório, backup e renderização prontos.
2. US1 → fluxo individual (MVP).
3. US2 → pré-visualização sincronizada e responsiva.
4. US3 → lote com Duplicados.
5. US4 → preferências comerciais.
6. US6 → sem foto e foto removida.
7. US5 → Meus anúncios e estados.
8. Polish → acessibilidade, documentação, regressão e G5.

---

## Notes

- Sem dependência nova; sem permissão nova em Android 10+.
- Migração 5→6 aditiva; nunca destrutiva.
- Nenhuma operação de anúncio escreve em `exemplar`, `duplicate_offer`, `negotiation` ou `photo`.
- `AdsImageWriter` usa só `Bitmap`/`Canvas`/`Paint` e JPEG qualidade 92; sem EXIF.
- Testes que geram arquivos devem limpar `cacheDir/anuncios/` antes e depois.
- O seletor real do Android não abre em teste: o ViewModel/screen emite evento e o launcher é testado pelo `Intent`/URI.
- Sequência real de specs: 038 (a pasta `027` já está ocupada por `027-colecao-composicao-ux`).
