# Análise Técnica Profunda — Diecast Collector

> **Estado atual (2026-12-10, spec 020):** este é um retrato estático de 2026-11-28, anterior
> às specs 011 a 019. Nada aqui foi reescrito; para o estado vigente use o
> [manual](./manual/MANUAL_USUARIO_COMPLETO.md) e a
> [auditoria da documentação](./auditoria-documentacao-2026-12-10.md).

**Data da análise:** 2026-11-28  
**Escopo avaliado:** Módulos `:app`, `:core:domain`, `:core:data`, `:core:ui` e `:benchmark` (~36.236 linhas de Kotlin em `main`, 138 arquivos de teste).  
**Método:** Inspeção estática do código-fonte, manifesto, configurações Gradle, schemas Room e relatório de Lint existente (`app/build/reports/lint-results-debug.txt`). *(Não houve execução de `./gradlew` nesta sessão devido a restrição de escrita no cache global do Gradle no sandbox.)*

---

## 1. Visão Geral da Arquitetura

O **Diecast Collector** é um aplicativo Android nativo, **offline-first**, voltado à catalogação de miniaturas em escala (1:64 e demais escalas) com separação explícita entre **fabricante → modelo → variante → exemplar**.

| Módulo | Responsabilidade | Principais tecnologias |
|---|---|---|
| `:core:domain` | Regras de negócio, modelos, validações, contratos de repositório e casos de uso ([`core/domain/build.gradle.kts`](../core/domain/build.gradle.kts)) | Kotlin puro (`kotlin-jvm`, `explicitApi()`), Coroutines |
| `:core:data` | Banco local, DAOs, mapeadores, armazenamento de fotos, backup/importação/relatórios e ML Kit ([`core/data/build.gradle.kts`](../core/data/build.gradle.kts)) | Room 2.6.1 (schema v4, FTS4), Hilt, ML Kit Barcode & Text |
| `:core:ui` | Design System, paleta Material 3, tipografia e formatadores ([`core/ui/build.gradle.kts`](../core/ui/build.gradle.kts)) | Jetpack Compose Material 3 |
| `:app` | Navegação, telas, ViewModels, workers de transferência e injeção de dependências ([`app/build.gradle.kts`](../app/build.gradle.kts)) | Compose BOM `2025.01.00`, Navigation Compose, Hilt, WorkManager 2.10.0, DataStore, Coil 2.7.0 |
| `:benchmark` | Geração de Baseline Profile e medição de desempenho ([`app/src/main/baseline-prof.txt`](../app/src/main/baseline-prof.txt)) | Macrobenchmark, ProfileInstaller |

---

## 2. Pontos Fortes

### 2.1 Privacidade e Offline-First por Construção
- **Bloqueio físico de rede:** [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml#L9-L15) remove explicitamente permissões transitivas (`INTERNET` e `ACCESS_NETWORK_STATE` via `tools:node="remove"`), garantindo que nenhuma dependência realize tráfego externo.
- **Permissões mínimas:** A seleção de fotos usa `ActivityResultContracts.PickVisualMedia` (Photo Picker) e backup/importação/relatórios usam Storage Access Framework (`CreateDocument`/`OpenDocument`), evitando permissões amplas de armazenamento.
- **Sanitização de EXIF com preservação visual:** `FileImageStore` ([`ImageStore.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ImageStore.kt#L207-L246)) aplica a orientação EXIF diretamente nos pixels antes de recomprimir em JPEG, descartando metadados sensíveis (como GPS) sem deixar fotos de câmera rotacionadas incorretamente.

### 2.2 Modelagem de Dados, Transações e Concorrência
- **Identidade única de variantes:** `CreateVariantUseCase.calculateFingerprint` ([`CreateVariantUseCase.kt`](../core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/CreateVariantUseCase.kt#L115-L143)) gera hash SHA-256 normalizado dos atributos da variante, apoiado por índice único parcial (`CREATE UNIQUE INDEX ... ON variant(fingerprint) WHERE archived_at IS NULL`) em [`AppDatabase.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/AppDatabase.kt#L265-L271). Isso impede duplicidade ativa e libera o fingerprint ao arquivar.
- **Integridade referencial e schema versionado:** `PRAGMA foreign_keys = ON` é aplicado em toda abertura (`CALLBACK.onOpen`), `exportSchema = true` mantém os JSONs em `core/data/schemas/`, e as migrações (`MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`) preservam os dados sem `fallbackToDestructiveMigration`.
- **Operações atômicas e trava otimista:** [`ExemplarRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/ExemplarRepositoryImpl.kt#L65-L184) cria exemplar + movimentação inicial + aquisição + registro de auditoria (`AuditLogWriter`) em uma única transação, além de aplicar controle otimista (`rowVersion` + `DomainError.StaleWrite`) em atualizações de exemplar.

### 2.3 Busca FTS4 e Filtros Combináveis
- **Busca tolerante a acentos e ordem:** [`SearchIndexEntity.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/entity/SearchIndexEntity.kt) utiliza FTS4 com `TOKENIZER_UNICODE61` e `remove_diacritics=1`.
- **Sincronização automática e auto-reparo:** [`SearchIndexSync.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/SearchIndexSync.kt) instala triggers idempotentes nas tabelas relacionadas (`variant`, `car_model`, `series`, `manufacturer`, `collection`, `collection_item`, `real_vehicle`) e reconstrói o índice na abertura caso a contagem divirja.
- **13 dimensões de filtro:** [`SearchRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryImpl.kt#L91-L182) constrói queries parametrizadas com placeholders e usa CTE recursiva (`WITH RECURSIVE subtree`) para incluir sublocalizações ao filtrar por localização pai.

### 2.4 Backup, Restauração e Exportação Aberta
- **Pacote autocontido e verificável:** [`FileBackupService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt) executa `PRAGMA wal_checkpoint(TRUNCATE)`, empacota banco + fotos (incluindo `original_path` de edições) + tabelas exportadas em JSON e CSV + `README.txt` + `manifest.json` com SHA-256 e contagens por tabela.
- **Validação rigorosa e segurança na extração:** A extração verifica *Zip Slip* ([`FileBackupService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt#L697-L703)) e a validação executa `PRAGMA integrity_check`, `PRAGMA foreign_key_check`, conferência de versão, tamanho e SHA-256 antes de substituir dados.
- **Rollback seguro:** No modo `REPLACE`, o serviço copia banco e fotos atuais para `.pre-restore-*` e restaura em caso de falha; operações longas rodam em `TransferWorker` ([`TransferWorker.kt`](../app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt)) via WorkManager com `ForegroundInfo`.

### 2.5 UI Adaptativa, Identidade Visual e Edição de Fotos
- **Responsividade real:** [`AppNavHost.kt`](../app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt#L312-L370) alterna entre `NavigationBar` e `NavigationRail` via `LocalWindowSizeClass`, limita `fontScale` em rótulos de aba (`TabLabel`) para evitar quebra de palavra a 200% e abre painel lateral de filtros em telas expandidas ([`SearchScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/search/SearchScreen.kt#L170-L180)).
- **Troca de aparência sem perda de estado:** [`MainActivity.kt`](../app/src/main/java/br/com/diecastcollector/MainActivity.kt#L36-L80) declara `android:configChanges="uiMode"`, espelha a preferência de [`AppearancePreferences.kt`](../app/src/main/java/br/com/diecastcollector/appearance/AppearancePreferences.kt) e ajusta as barras do sistema em `SideEffect`. [`Theme.kt`](../core/ui/src/main/kotlin/br/com/diecastcollector/ui/theme/Theme.kt) define explicitamente todos os papéis de superfície do Material 3.
- **Edição não destrutiva de fotografias:** `AndroidPhotoProcessor` ([`PhotoProcessor.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/PhotoProcessor.kt)) usa o mesmo pipeline para prévia e exportação, preservando `original_path`, enquanto [`CardBoundsDetector.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/CardBoundsDetector.kt) sugere o recorte automático da cartela.

---

## 3. Pontos Fracos e Riscos Técnicos

### 3.1 Lacunas Funcionais e Código Morto

1. **Importação CSV/XLSX descarta colunas validadas pelo próprio pipeline**
   - [`CsvImportPipeline.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportPipeline.kt#L50-L56) aceita e valida 30 colunas (`fabricante`, `marca`, `modelo`, `veiculo_real`, `ano_veiculo_real`, `escala`, `serie`, `colecao`, `ano_lancamento`, `numero_colecao`, `codigo_fabricante`, `cor_principal`, `cores_secundarias`, `tipo_carroceria`, `material`, `rodas`, `base`, `decoracao`, `condicao`, `condicao_embalagem`, `codigo_interno`, `data_aquisicao`, `preco`, `frete`, `desconto`, `moeda`, `loja`, `vendedor`, `localizacao`, `observacoes`).
   - Entretanto, [`CsvImportService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportService.kt#L71-L179) persiste apenas fabricante, modelo, cor principal, variante e exemplar básico — **ignorando silenciosamente** aquisição (`preco`, `frete`, `desconto`, `data_aquisicao`, `loja`, `vendedor`, `moeda`), `localizacao`, `serie`, `colecao`, `marca`, `veiculo_real`/`ano_veiculo_real` e `cores_secundarias`.

2. **OCR de embalagem (`MlKitTextProvider`) sem fluxo na UI**
   - [`MlKitTextProvider.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt) (`@TextRecognition`) e [`PackagingTextParser.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/PackagingTextParser.kt) estão implementados em `:core:data` e vinculados no Hilt ([`DatabaseModule.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/di/DatabaseModule.kt#L252-L255)), mas apenas `@BarcodeRecognition` é injetado em [`RecognitionViewModel.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/RecognitionViewModel.kt#L34-L38). O app inclui o peso da biblioteca de OCR sem oferecer o recurso na interface.

3. **`AppLogger` morto e sem binding SLF4J**
   - [`AppLogger.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/logging/AppLogger.kt) depende de `org.slf4j:slf4j-api:2.0.7` ([`core/data/build.gradle.kts`](../core/data/build.gradle.kts#L59)) sem nenhum binding de runtime configurado, não tem chamadas em nenhum módulo, ignora o parâmetro `module` dentro de `log()` (logando sempre `modulePrefix`) e possui `timestampUtc()` sem uso.

4. **Reatividade incompleta da busca ao alterar fotos**
   - Em [`SearchDao.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/SearchDao.kt#L67-L83), `observedEntities` do `@RawQuery` de `observeResults` não inclui `PhotoEntity::class`. Adicionar, remover ou trocar a foto principal de um exemplar não atualiza automaticamente uma tela de busca aberta.

### 3.2 Concorrência, Memória e I/O

5. **Leitura síncrona de fotos na Main Thread**
   - [`PhotoCapture.kt`](../app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt#L73-L88) e [`BarcodeScanScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt#L78-L79) executam `context.contentResolver.openInputStream(uri)?.use { it.readBytes() }` diretamente no callback do `ActivityResultLauncher` (UI thread), carregando fotos de câmera/galeria inteiras em memória e bloqueando a thread principal.

6. **`RestoreMode.MERGE` escreve fora do Room**
   - [`FileBackupService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt#L256-L278) abre uma conexão `SQLiteDatabase` paralela enquanto o `AppDatabase` singleton do Room segue aberto. As alterações não passam pelo `InvalidationTracker` do Room: se o usuário clicar em *Dispensar* em vez de *Reiniciar* em [`BackupScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt#L213-L215), os `Flow`s ativos permanecem com dados desatualizados, além do risco de contenção/lock em WAL se houver escrita simultânea.

7. **Arquivos temporários residuais no cache após inspeção de backup**
   - [`TransferWorker.kt`](../app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt#L90) cria uma cópia `backup-restore-*.bin` no `cacheDir` via `copyUriToCache`, mas esse arquivo não é removido após concluir `restore()` nem ao cancelar em `BackupViewModel.dismissPending()`.

8. **Riscos no leitor XLSX e na decodificação para ML Kit**
   - [`XlsxReader.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt#L44-L56) lê todas as entradas do ZIP para memória (`zip.readBytes()`) sem limite de tamanho (risco de OOM / *zip bomb*), instancia `DocumentBuilderFactory.newInstance()` sem desabilitar DTDs/entidades externas e chama `unescapeXml()` sobre texto já decodificado pelo parser DOM (duplo unescape de entidades como `&amp;lt;`).
   - [`MlKitBarcodeProvider.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitBarcodeProvider.kt#L56-L66) e [`MlKitTextProvider.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt#L56-L66) decodificam o `Bitmap` completo sem `inSampleSize` e não chamam `bitmap.recycle()`.

### 3.3 Escalabilidade, Edge Cases e Polimento

9. **Ausência de paginação e observação ampla de listas**
   - As listas principais (`VariantDao.observeSummaries()`, `SearchDao.observeResults()`, `ExemplarDao.observeOwned()`) carregam todos os registros em memória sem `Paging 3`. Em [`NegotiationViewModel.kt`](../app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt#L92-L110), o ViewModel observa **todas** as variantes do catálogo para obter o título de 1 variante e **todos** os exemplares possuídos para o seletor de troca.

10. **Edge cases na busca FTS4 e na geração de PDF**
    - Em [`SearchRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryImpl.kt#L204-L210), `toFtsMatch()` remove caracteres não alfanuméricos com `filter { it.isLetterOrDigit() }`. Termos com hífen ou dois-pontos (`F-150`, `1:64`) viram `F150*` / `164*`, divergindo da tokenização do `unicode61` (`f` e `150`).
    - Em [`PdfReportWriter.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/PdfReportWriter.kt#L88-L216), `drawTotals()` não verifica quebra de página quando a última linha termina próxima à margem inferior, não sanitiza `\n`/`\r` no texto PDF e codifica com `Charsets.ISO_8859_1` (diferente de `WinAnsiEncoding` para `€`, `—`, `™` e incapaz de representar caracteres JDM não latinos, que viram `?`).

11. **`DialogInsets` e avisos de Lint pendentes**
    - [`DialogInsets.kt`](../app/src/main/java/br/com/diecastcollector/ui/components/DialogInsets.kt#L54-L69) registra `ViewCompat.setOnApplyWindowInsetsListener` no `decorView` da `Activity` e o remove (`null`) no `onDispose`, podendo limpar o listener da própria Activity ao fechar um diálogo em tela cheia; também utiliza `resources.getIdentifier("navigation_bar_height", ...)`.
    - [`app/build/reports/lint-results-debug.txt`](../app/build/reports/lint-results-debug.txt) aponta 0 erros e **24 avisos**, incluindo `android.media.ExifInterface` em [`ImageOrientation.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/storage/ImageOrientation.kt#L4) (`ExifInterface`), `InternalInsetResource`/`DiscouragedApi`/`ModifierFactoryExtensionFunction` em `DialogInsets.kt`, `PluralsCandidate` em `strings.xml` e `IconXmlAndPng`/`IconLauncherShape` nos ícones.

12. **Atrito na abertura e idioma único**
    - [`MainActivity.kt`](../app/src/main/java/br/com/diecastcollector/MainActivity.kt#L55-L85) exibe a `WelcomeScreen` em todo *cold start* (exigindo um toque em *Começar*), o que adiciona fricção para consultas rápidas em campo.
    - Os recursos de texto existem apenas no idioma padrão (`values/`, em pt-BR), sem `values-en`.

---

## 4. Plano de Melhorias Priorizado

### Curto Prazo — Alta Prioridade
1. **Completar a importação em [`CsvImportService.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportService.kt):** persistir `acquisition`, `location` (criando a hierarquia separada por `>`), `series`, `collection_item`, `brand`, `real_vehicle` e `variant_secondary_color` na mesma transação — alinhando a execução às 30 colunas validadas em `CsvImportPipeline`.
2. **Mover leitura de imagens para `Dispatchers.IO`:** tirar `openInputStream(uri).readBytes()` da UI thread em [`PhotoCapture.kt`](../app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt) e [`BarcodeScanScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt), aplicando limite/downsampling antes de manter bytes em estado.
3. **Corrigir [`DialogInsets.kt`](../app/src/main/java/br/com/diecastcollector/ui/components/DialogInsets.kt):** parar de sobrescrever/limpar o `OnApplyWindowInsetsListener` do `decorView` da Activity e remover o uso de `resources.getIdentifier(...)`, mantendo apenas `WindowInsets.safeDrawing` do diálogo + leitura passiva de `WindowInsetsCompat` / `WindowMetrics`.
4. **Higienizar ciclo de backup e reatividade da busca:**
   - Remover arquivos `backup-restore-*.bin` do `cacheDir` após `restore()` ou `dismissPending()`.
   - Após `RestoreMode.MERGE`, invalidar explicitamente o `InvalidationTracker` do Room (ou remover o botão *Dispensar* para exigir reinício do processo, como no `REPLACE`).
   - Adicionar `PhotoEntity::class` em `observedEntities` de `SearchDao.observeResults`.

### Médio Prazo — Média Prioridade
5. **Endurecer parsers (`XlsxReader` e `PdfReportWriter`):**
   - Limitar o tamanho máximo por entrada e total descompactado em [`XlsxReader.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt), configurar `DocumentBuilderFactory` contra XXE (`disallow-doctype-decl`) e remover o `unescapeXml()` redundante.
   - Em [`PdfReportWriter.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/PdfReportWriter.kt), verificar quebra de página antes de `drawTotals()`, substituir `\r`/`\n` em strings PDF e usar `Cp1252` para compatibilidade real com `WinAnsiEncoding`.
6. **Melhorar busca FTS4 e ML Kit:**
   - Em [`SearchRepositoryImpl.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/SearchRepositoryImpl.kt), quebrar tokens em `-`, `/` e `:` antes de aplicar `*` (ex.: `F-150` → `f* 150*`).
   - Decodificar imagens com `inSampleSize` (~1280 px) e chamar `bitmap.recycle()` após `InputImage.fromBitmap` em `MlKitBarcodeProvider` e `MlKitTextProvider`.
7. **Otimizar queries e paginação:**
   - Em [`NegotiationViewModel.kt`](../app/src/main/java/br/com/diecastcollector/feature/duplicates/NegotiationViewModel.kt), criar consulta dedicada por `variantId` e filtrar exemplares elegíveis para troca sob demanda.
   - Introduzir `Paging 3` (ou carregamento incremental) no catálogo e na busca para coleções acima de 1.000 itens.
8. **Limpar dívida técnica e avisos de Lint:**
   - Integrar `MlKitTextProvider` a um fluxo real de leitura de cartela ou remover a dependência caso não faça parte do escopo ativo.
   - Remover `AppLogger` + `slf4j-api` (ou conectá-lo a um mecanismo real de diagnóstico local).
   - Trocar `android.media.ExifInterface` por `androidx.exifinterface.media.ExifInterface` e converter os `PluralsCandidate` de `strings.xml` em `<plurals>`.

### Longo Prazo — Evolução de Produto e UX
9. **Entrada direta no painel após o primeiro uso:** tornar a `WelcomeScreen` opcional nos ajustes (ou exibida apenas na primeira abertura) para acelerar o registro rápido em campo.
10. **Leitura de código de barras ao vivo:** migrar de foto estática (`TakePicture`) para câmera contínua (CameraX + `ImageAnalysis` com ML Kit) com suporte a lanterna.
11. **Lembrete ativo de backup:** aproveitar a permissão `POST_NOTIFICATIONS` já declarada para agendar notificações periódicas locais via `WorkManager` conforme o intervalo definido em `BackupReminder`.

---

## 5. Funcionalidades Recomendadas para Implementação

Sugestões de alto valor para colecionadores que mantêm o princípio **100% offline-first** do aplicativo e aproveitam a arquitetura existente:

1. **Conectar o OCR de Embalagem ao Cadastro *(aproveita backend já pronto)***
   - **Contexto:** [`MlKitTextProvider.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt), [`PackagingTextParser.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/PackagingTextParser.kt) e [`RecognitionReviewSheet.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/RecognitionReviewSheet.kt) já extraem **fabricante, modelo, série, ano e código** da foto da cartela, mas não possuem fluxo na UI.
   - **Proposta:** Adicionar um botão *"Ler texto da cartela"* em `CreateCatalogEntryScreen` / `VariantFormScreen` usando `@TextRecognition` e exibindo a revisão campo a campo antes de preencher o formulário.

2. **"Modo Caçada" (Scanner ao Vivo + Checagem Instantânea em Loja)**
   - **Contexto:** Hoje [`BarcodeScanScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt) exige capturar uma foto estática (`TakePicture`) por leitura.
   - **Proposta:** Usar CameraX + `BarcodeScanning` em tempo real (sem salvar imagem em disco) para mostrar imediatamente se a miniatura **já existe no acervo** (quantidade e condição), se está na **Lista de Desejos** (com atalho para *"Comprei"*) ou atalho de 1 toque para cadastrar exemplar.

3. **Compartilhamento de Card de Troca/Venda e Lista de Faltantes (via `Intent.ACTION_SEND`)**
   - **Contexto:** O app já gerencia disponibilidade e negociação (`DuplicatesScreen`, `ExemplarOfferSheet`) e progresso de coleções (`CollectionDetailScreen`), mas não gera anúncios prontos para grupos de WhatsApp/Telegram/feiras.
   - **Proposta:** Gerar localmente um **card visual (PNG/JPEG)** ou **texto formatado** com foto principal, modelo, cor/ano, condição e preço pedido/troca, além de exportação em texto dos itens faltantes de uma coleção via *Share Sheet* do Android (sem exigir rede no app).

4. **Compra em Lote e Ações em Lote (Movimentação / Rateio)**
   - **Contexto:** Compras múltiplas no mesmo pedido e reorganização de dezenas de exemplares entre caixas e estantes atualmente exigem edição individual.
   - **Proposta:** Seleção múltipla em [`SearchScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/search/SearchScreen.kt) e [`LocationContentsScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/locations/LocationContentsScreen.kt) para movimentação em lote, além de cadastro de múltiplas aquisições com data/loja/vendedor compartilhados e rateio automático de frete e desconto.

5. **Clonar Variante Existente (*Recolors* e Variações de Roda/Base)**
   - **Contexto:** É frequente cadastrar novas pinturas ou variações de roda/base para o mesmo molde/ano/série.
   - **Proposta:** Ação *"Nova variante a partir desta"* em `ExemplarListScreen` / `VariantFormScreen`, pré-preenchendo série, ano, rodas, base e decoração para alterar apenas cor e código do fabricante.

6. **Relatórios Filtrados e Relatório Patrimonial/Seguro com Fotos**
   - **Contexto:** [`PdfReportWriter.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/PdfReportWriter.kt#L18-L22) já define `PdfReportFilters`, mas [`ReportsRepository.kt`](../core/data/src/main/kotlin/br/com/diecastcollector/data/repository/ReportsRepository.kt#L59-L70) e [`ReportsScreen.kt`](../app/src/main/java/br/com/diecastcollector/feature/reports/ReportsScreen.kt) exportam apenas o inventário completo sem filtros nem valores.
   - **Proposta:** Expor filtros (coleção, localização, condição, status) na tela de relatórios e incluir opção de relatório patrimonial/seguro com valor investido, última avaliação e miniatura da foto principal.

7. **Lembrete Ativo e Backup Programado em Pasta Local**
   - **Contexto:** `BackupReminder` existe apenas como indicador visual em Ajustes, embora `POST_NOTIFICATIONS` já esteja declarado no manifesto.
   - **Proposta:** Agendar verificação periódica com `WorkManager` para notificar quando o intervalo de backup vencer e, opcionalmente, gravar backup automático em pasta SAF autorizada via `OpenDocumentTree`.
   
   
   
   
   spec: Incorporar o Manual do Usuário completo (produzido na Spec 002 em docs/manual/) dentro do aplicativo Android Diecast Collector para consulta 100% offline a partir da tela de Ajustes, 
    mantendo uma única fonte de verdade a partir de docs/manual/MANUAL_USUARIO_COMPLETO.md (e seus capítulos, tabelas, diagramas e capturas em docs/manual/capturas/).
  
    Requisitos principais:
    1. Acesso e navegação: adicionar uma opção "Manual do usuário" em Ajustes (no mesmo padrão de "Sobre o app" e "Política de privacidade"), abrindo uma tela dedicada com sumário/índice 
    navegável por capítulos e seções.
    2. Busca no manual: permitir buscar por termo, tela, botão ou tópico (ex.: "duplicados", "indisponível", "backup", "código de barras"), levando o usuário diretamente ao capítulo/seção
    correspondente com destaque ou rolagem até o trecho.
    3. Leitura e mídia: renderizar o conteúdo de forma nativa em Kotlin + Jetpack Compose (respeitando a regra R.14 da constituição, sem WebView), exibindo títulos, listas, passos        
    numerados, tabelas/quadros de elementos e as capturas de tela reais com suporte a zoom/ampliação em tela cheia.
    4. Tema e responsividade: seguir imediatamente o tema ativo do aplicativo (Sistema, Claro e Escuro da Spec 006) com contraste acessível (Art. IV) e adaptar o layout às classes de     
    janela compacta, média e expandida (Spec 005 / Art. VII) — por exemplo, sumário lateral em telas médias/expandidas e navegação empilhada ou folha de sumário em telas compactas.       
    5. Fonte única e impacto no APK (Art. II e R.13): gerar ou empacotar os dados estruturados e imagens otimizadas (ex.: conversão/compressão controlada para WebP) a partir de           
    docs/manual/ por script/etapa reproduzível no repositório, sem duplicar manutenção manual de textos e medindo o impacto no tamanho do APK e no startup.
    6. Testes: cobrir carregamento offline, navegação por capítulos, busca, exibição de imagens e verificação nas classes de janela suportadas e nos modos claro e escuro.
  
    Fora de escopo:
    - Uso de WebView ou dependência de internet/servidor externo.
    - Edição do manual pelo usuário dentro do app.                                                                                                                                         
    - Alteração no modelo de domínio da coleção ou no esquema do banco Room.  
    
    
    spec: Aqui está um prompt pronto para colar no /speckit.specify, já adaptado à arquitetura real do projeto (incluindo o detalhe de que CreateCatalogEntryScreen e VariantFormScreen ficam em   
  etapas separadas do cadastro):                                                                                                                                                           
                                                                                                                                                                                           
    Conectar o reconhecimento de texto de embalagem (OCR on-device) já existente no backend — MlKitTextProvider, PackagingTextParser (injetado via @TextRecognition) e
    RecognitionReviewSheet — ao fluxo de cadastro manual de miniaturas em CreateCatalogEntryScreen e VariantFormScreen / VariantEditScreen, mantendo o cadastro 100% utilizável offline e
    sem câmera.
               
    Requisitos principais:                                                                                                                                                                
    1. Ponto de entrada nas telas de cadastro:
       - Adicionar a ação "Ler texto da cartela" em CreateCatalogEntryScreen e em VariantFormScreen (e avaliar suporte em VariantEditScreen quando aplicável).
       - Permitir capturar foto da embalagem pela câmera (solicitando permissão apenas no contexto da ação, conforme R.9) ou escolher imagem da galeria/Photo Picker, além de aproveitar a
       foto da embalagem quando já anexada no formulário de variante.
    2. Processamento e revisão campo a campo (FR-104, FR-105, Art. IV):
       - Enviar os bytes da imagem para o RecognitionProvider qualificado com @TextRecognition (MlKitTextProvider) e exibir o resultado na RecognitionReviewSheet existente.
       - Manter todas as sugestões desmarcadas por padrão; aplicar somente os campos explicitamente aceitos pelo usuário e nunca gravar no banco automaticamente.            
       - Quando a leitura for inconclusiva, exibir o estado "não identificado" sem inventar valores nem alterar o formulário; se o provedor falhar ou a permissão de câmera for negada,
       informar de forma clara e manter o cadastro manual intacto.                                                                                                                      
    3. Mapeamento entre telas e preservação de entrada (Art. IV.7):
       - Em CreateCatalogEntryScreen: aplicar FABRICANTE (MANUFACTURER) e MODELO (MODEL) diretamente no formulário; se o usuário também aceitar SÉRIE (SERIES), ANO (YEAR) ou CÓDIGO (CODE)
       na mesma leitura da cartela, encaminhar esses valores aceitos para pré-preencher a etapa seguinte (VariantFormScreen), sem exigir nova foto da embalagem.
       - Em VariantFormScreen / VariantEditScreen: aplicar SÉRIE (SERIES), ANO (YEAR, validando formato numérico) e CÓDIGO DO FABRICANTE (CODE) no formulário, sem sobrescrever
       silenciosamente valores que o usuário já digitou após a leitura.                                                                                                                    
    4. Tema, responsividade e offline (Specs 005, 006 e R.11/R.14):    
       - Implementação nativa em Kotlin + Jetpack Compose, 100% offline.
       - Respeitar os temas Sistema, Claro e Escuro e adaptar botões, folha de revisão e seletor de origem da imagem às classes de janela compacta, média e expandida (Art. VII).
    5. Testes e verificabilidade (Art. V):
       - Cobrir ViewModels e telas com testes de: aplicação seletiva campo a campo, encaminhamento de campos da etapa 1 para a etapa 2, leitura inconclusiva ("não identificado"),
       erro/recusa de câmera sem bloquear o formulário manual, preservação de campos já preenchidos e verificação em janela compacta e expandida.                                    
                                                                                                                                                  
    Fora de escopo:
    - Alterações no modelo de domínio ou esquema do banco Room.
    - Envio de fotos para nuvem/API externa ou reconhecimento visual de carroceria sem texto.
    - Cadastro automático sem revisão e confirmação manual do usuário.
    
    
    
    
    Sim — olhando os pontos levantados em docs/avaliacao-app.md e conferindo direto no código, há 5 correções que valem ser feitas antes de novas features (principalmente se você for mexer 
  com câmera/OCR ou importação agora):
  
  1. Leitura de fotos na Main Thread e sem redução no ML Kit (crítico se for plugar o OCR agora)                                                                                           
  
  • app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt:72-90 e app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt:77-80 executam    
  openInputStream(uri)?.use { it.readBytes() } diretamente na thread de interface.
  • core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitTextProvider.kt:56-66 (e
  core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitBarcodeProvider.kt:56-66) decodificam o Bitmap em resolução máxima sem inSampleSize e sem bitmap.recycle().      
  • Por que corrigir antes: fotos de câmera moderna têm vários MB; resolver isso para Dispatchers.IO + downsampling evita travamento na UI e risco de OutOfMemoryError quando o fluxo de   
  OCR entrar.
  
  2. Importação CSV/XLSX descartando colunas validadas (risco de perda silenciosa de dados)
  
  • core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportService.kt:120-178 persiste apenas fabricante, modelo, cor principal, variante básica e exemplar,         
  ignorando silenciosamente aquisição (preco, frete, desconto, data_aquisicao, loja, vendedor, moeda), localizacao, serie, colecao, marca, veiculo_real e cores_secundarias (mesmo depois  
  de validá-los na prévia).
  
  3. Ciclo de restauração de backup (MERGE fora do Room e lixo no cache)
  
  • No modo MERGE, core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt:256-278 escreve via SQLiteDatabase.openDatabase paralelo ao Room; se o usuário tocar
  em Dispensar em app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt:213-215 em vez de reiniciar o app, os Flows abertos continuam com dados antigos.              
  • app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt:90-109 copia o backup para backup-restore-*.bin no cacheDir e nunca apaga o arquivo temporário depois do  
  restore() ou do cancelamento, acumulando backups inteiros com fotos no cache.
  
  4. DialogInsets mexendo no listener da Activity
  
  • Em app/src/main/java/br/com/diecastcollector/ui/components/DialogInsets.kt:54-70, o DisposableEffect sobrescreve ViewCompat.setOnApplyWindowInsetsListener no decorView da Activity e  
  define null no onDispose, podendo apagar o tratamento de insets da Activity após fechar diálogos.
  
  5. Busca não atualiza ao alterar foto principal
  
  • Em core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/SearchDao.kt:67-83, observedEntities de observeResults não inclui PhotoEntity::class, então trocar ou remover foto não
  reflete na tela de busca aberta.
  ──────
  Os demais itens da avaliação (AppLogger sem uso, Paging 3, avisos menores de Lint, endurecimento de XlsxReader/PdfReportWriter e toFtsMatch) são melhorias válidas, mas não bloqueiam    
  novas funcionalidades no curto prazo.
  
  Se quiser, posso gerar um prompt de SpecKit (ou corrigir diretamente) focado nesses itens 1 a 5 antes de partir para as próximas features.



correçaõ: Aqui está o prompt pronto para colar no /speckit.specify, cobrindo os 5 itens prioritários e já alinhado às regras da .specify/memory/constitution.md:                                   
  
    Estabilizar fluxos críticos de importação, captura/leitura de imagens, restauração de backup, diálogos adaptativos e reatividade da busca no aplicativo Android Diecast Collector,     
    eliminando perdas silenciosas de dados, bloqueio da thread principal, vazamento de cache e inconsistências de estado, sem alterar o esquema do banco Room nem quebrar compatibilidade  
    com backups existentes.
  
    Requisitos principais:
    1. Leitura de fotos fora da Main Thread e decodificação segura no ML Kit (R.12, Art. V):
       - Mover a leitura de URI via ContentResolver (openInputStream/readBytes) para Dispatchers.IO em PhotoCapture.kt e BarcodeScanScreen.kt, exibindo estado de carregamento quando      
       aplicável e impedindo leitura síncrona na thread de interface.
       - Em MlKitBarcodeProvider.kt e MlKitTextProvider.kt, decodificar imagens com downsampling (inSampleSize com limite máximo de dimensão adequado ao reconhecimento) e garantir        
       reciclagem explícita do Bitmap após o processamento (bitmap.recycle() em bloco seguro), evitando OOM em fotos de alta resolução.
    2. Completar a persistência da importação CSV/XLSX em CsvImportService.kt (Art. I, FR-134–FR-139):
       - Persistir, na mesma transação atômica de cada linha importada, todas as colunas já aceitas e validadas em CsvImportPipeline.kt que hoje são descartadas:
         - Aquisição (preco, frete, desconto, data_aquisicao, loja, vendedor, moeda) quando houver dados de aquisição informados.
         - Localização (localizacao, resolvendo ou criando a hierarquia separada por ">" e vinculando ao exemplar).
         - Série (serie), coleção (colecao), marca (marca), veículo real (veiculo_real / ano_veiculo_real) e cores secundárias (cores_secundarias), incorporando serie e cores_secundarias 
         corretamente ao cálculo de fingerprint de variante (CreateVariantUseCase.calculateFingerprint).
       - Definir explicitamente na spec as regras de borda para criação automática de entidades auxiliares ausentes (localização, série, coleção, marca, veículo real, cor secundária) e   
       aquisição parcial (ex.: preço sem data ou data sem preço), mantendo atomicidade e geração de AuditLog/SearchIndex.
    3. Higienizar o ciclo de restauração de backup (R.6, Art. I):
       - Em TransferWorker.kt e BackupViewModel.kt, remover os arquivos temporários backup-restore-*.bin do cacheDir após a conclusão da restauração (sucesso ou falha) e ao dispensar uma 
       restauração pendente (dismissPending()).
       - No RestoreMode.MERGE (FileBackupService.kt / BackupScreen.kt), garantir consistência imediata da camada de observação do Room (invalidando tabelas/InvalidationTracker ou         
       removendo a opção de permanecer na sessão sem reiniciar o processo, alinhando ao comportamento seguro do REPLACE).
    4. Corrigir gerenciamento de insets em DialogInsets.kt (Art. IV, Art. VII):
       - Parar de sobrescrever e limpar (setOnApplyWindowInsetsListener(..., null)) o listener do decorView da Activity pai no onDispose, e eliminar o uso de
       resources.getIdentifier("navigation_bar_height", ...).
       - Usar apenas WindowInsets da própria janela do diálogo combinados com leitura passiva de WindowMetrics / RootWindowInsets, preservando acessibilidade em barras de navegação e     
       gestos nas classes de janela compacta, média e expandida.
    5. Corrigir reatividade da busca ao alterar fotos (Art. II):
       - Em SearchDao.kt, incluir PhotoEntity::class em observedEntities de observeResults para que adicionar, remover ou trocar a foto principal atualize imediatamente qualquer tela de  
       busca aberta.
  
    Testes e verificação (Art. V):
    - Testes unitários e de repositório em :core:data cobrindo: importação completa das 30 colunas de CSV/XLSX (incluindo aquisição, localização hierárquica, série, coleção, marca,       
    veículo real e cores secundárias), decodificação segura de imagens grandes no ML Kit, limpeza de arquivos temporários e reatividade de SearchDao ao alterar fotos.
    - Testes de UI/instrumentados e verificação de Lint sem novos avisos para DialogInsets (diálogos em modo janela compacta e expandida, temas claro e escuro) e fluxo de captura/leitura 
    sem bloqueio da UI thread.
  
    Fora de escopo:
    - Migração de esquema do Room ou alteração de formato de backup.
    - Paginação com Paging 3, scanner ao vivo com CameraX ou novas telas de funcionalidade.
    
    
    
    Não rode  /speckit-implement  de novo agora. Ele começa lendo o  tasks.md , e como as tarefas ainda não estão marcadas como  [X] , ele pode refazer o que já está pronto ou se perder no meio.

O melhor ao voltar é pedir diretamente, por exemplo:
> Continue a implementação da feature 008 a partir de  specs/008-estabilizar-fluxos-criticos/progresso-implementacao.md . Já está implementado o que consta como concluído; faça só as pendências: reexecutar o teste de insets e escrever/rodar os instrumentados restantes.


Assim o agente lê o handoff e continua de onde paramos.

Se preferir usar o fluxo do Speckit, o comando aceita orientação/filtro. Nesse caso algo como:

// text
/speckit-implement continuar apenas as pendências descritas em specs/008-estabilizar-fluxos-criticos/progresso-implementacao.md; não refazer as tarefas já implementadas

Mas, antes de continuar, uma boa prática é salvar o estado atual num commit de trabalho:

// bash
git switch -c feature/008-wip
git add app core docs specs/001-diecast-collector/contracts/import-format.md \
  specs/002-manual-usuario/inventario.md specs/008-estabilizar-fluxos-criticos
git commit -m "wip: implementação parcial da feature 008"

Não inclua  docs/Untitled Document 1  nem  docs/avaliacao-app.md , que já estavam soltos antes.
























# SPEC — EXIBIÇÃO DE FOTOGRAFIAS NA TELA DUPLICADOS

## Objetivo

Adicionar fotografias das miniaturas na tela Duplicados do Diecast Collector, seguindo o padrão visual e o comportamento já utilizado na tela Catálogo.

## 1. Auditoria inicial

Antes de implementar:

1. Inspecionar a tela Catálogo e identificar como as fotografias são carregadas e exibidas.
2. Identificar qual fotografia é considerada principal para cada miniatura, variante ou exemplar.
3. Verificar como a tela Duplicados obtém os dados dos modelos, variantes e exemplares.
4. Identificar componentes visuais reutilizáveis.
5. Verificar o comportamento quando não existe fotografia cadastrada.

Não presumir a estrutura do banco de dados. Utilizar a arquitetura existente.

## 2. Requisitos funcionais

- Exibir uma fotografia representativa na identificação de cada grupo de duplicados.
- Priorizar a fotografia principal já cadastrada e utilizada pelo Catálogo.
- Reutilizar o mecanismo de carregamento, cache e apresentação de imagens existente.
- Preservar os dados atuais:
  - Fabricante;
  - Modelo;
  - Variante;
  - Cor;
  - Quantidade de exemplares;
  - Identificação individual dos exemplares;
  - Estado de conservação;
  - Disponibilidade;
  - Ação de negociação.

## 3. Requisitos visuais

- Posicionar a fotografia à esquerda da identificação do grupo.
- Apresentar as informações do modelo e da variante à direita.
- Manter a quantidade de exemplares em destaque.
- Preservar a identificação e as ações individuais de cada exemplar.
- Utilizar dimensões, proporções, cantos e comportamento de imagem compatíveis com o Catálogo.
- Adaptar a composição a diferentes tamanhos de tela.
- Evitar que a fotografia prejudique a leitura ou provoque sobreposição de informações.

## 4. Ausência de fotografia

Quando não existir fotografia:

- Exibir o mesmo placeholder utilizado no Catálogo, se aplicável.
- Não apresentar espaços vazios ou imagens quebradas.
- Não impedir a exibição dos duplicados.

## 5. Requisitos técnicos

- Priorizar a reutilização dos componentes existentes.
- Não duplicar desnecessariamente a lógica de carregamento de imagens.
- Evitar consultas individuais excessivas ao banco de dados.
- Preservar o desempenho da tela.
- Não modificar o banco de dados sem necessidade comprovada.
- Não alterar as regras de identificação de duplicados.

## 6. Testes e critérios de aceitação

Verificar:

1. Grupo de duplicados com fotografia cadastrada.
2. Grupo sem fotografia.
3. Grupo com vários exemplares.
4. Diferentes variantes do mesmo modelo.
5. Carregamento e rolagem da lista.
6. Compatibilidade com tema claro e escuro.
7. Responsividade em diferentes tamanhos de tela.
8. Funcionamento das ações Disponibilidade e Negociar.

A implementação não poderá alterar a identificação dos duplicados nem comprometer qualquer funcionalidade existente.

## 7. Processo Spec Kit

Executar o fluxo:

- Specify;
- Plan;
- Tasks;
- Analyze;
- Implement;
- Testes e validação de regressão.

Antes de implementar, apresentar a análise dos componentes existentes e explicar como será feita a reutilização do padrão do Catálogo.

Realizar somente as alterações necessárias para esta funcionalidade.

Minha recomendação: não criar um mecanismo novo de fotografias para Duplicados. Se o Catálogo já mostra a foto principal corretamente, a tela Duplicados deve aproveitar exatamente a mesma origem e o mesmo padrão. Isso mantém a identidade visual e evita manutenção duplicada.

