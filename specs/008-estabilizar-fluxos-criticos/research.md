# Research: estabilizar fluxos críticos

**Feature**: `008-estabilizar-fluxos-criticos` | **Data**: 2026-11-29

Investigação feita antes do plano, lendo o código em `main` e o histórico de testes. Cada achado traz arquivo e símbolo; nada aqui é suposição sobre o que deveria existir.

## 1. Importação: o que valida e o que grava

**Achado**: `CsvImportPipeline.KNOWN_COLUMNS` tem 30 nomes e `validateRow` valida todos eles (inclusive hierarquia de localização, domínio de condição/embalagem, data, valores e limites de texto). `CsvImportService.apply` grava somente:

| Gravado hoje | Como |
|---|---|
| `manufacturer` | `findByName` (NOCASE) ou `insert` |
| `car_model` | `findByIdentity(manufacturer, name, scale)` ou `insert` com `body_type`/`material` |
| `color` (principal) | `findByName` ou `insert` |
| `variant` | fingerprint com `seriesId = null` e `secondaryColorIds = emptyList()` |
| `exemplar` | `insert` com condição, embalagem, observações, `location_id = null` |

Não grava: `preco`, `frete`, `desconto`, `data_aquisicao`, `loja`, `vendedor`, `moeda`, `localizacao`, `serie`, `colecao`, `marca`, `veiculo_real`, `ano_veiculo_real`, `cores_secundarias`, `numero_colecao` (quando a variante já existe) — exatamente o diagnóstico da avaliação.

**Decisão**: completar a aplicação dentro de `CsvImportService.apply`, mantendo a transação única do lote.

**Por que não reutilizar `CollectionRepositoryImpl.addVariant`, `LocationRepositoryImpl.add` etc.**: esses repositórios abrem a própria transação (`TransactionRunner`), gravam auditoria com `source = "app"` e recusam duplicata com `DomainError.Duplicate` — o import precisa de origem `"import"`, de reuso silencioso e de uma única transação com rollback do lote inteiro. Chamar repositório por linha também multiplicaria consultas. O serviço usa DAOs, mas concentra as regras de resolução em um helper próprio (ver §3), sem duplicar regra de negócio da UI.

**Alternativas descartadas**: (a) mover a aplicação para `ImportDataUseCase` no domínio — exigiria contratos de repositório para todas as entidades auxiliares e não mudaria o resultado; (b) importar via repositórios — quebra atomicidade e origem da auditoria; (c) manter só o que grava hoje e documentar a perda — proibido por I.6.

## 2. Aquisição parcial e o `NOT NULL` de `acquisition.date`

**Achado**: `AcquisitionEntity.date` é `String` não nulo; `priceCents`, `shippingCents`, `discountCents`, `store`, `seller`, `method`, `notes` são anuláveis; `currency` tem default `BRL`. O contrato do CSV diz "vazio = não informado".

**Decisão**: linha com qualquer dado de aquisição e sem `data_aquisicao` é inválida (E009), ancorado no campo `data_aquisicao`. Data sem valores é válida e grava valores `NULL`. Moeda vazia com data → `BRL`.

**Por que não inventar a data**: `I.9` proíbe valor inventado. **Por que não importar e ignorar**: é a perda silenciosa que a feature corrige. **Por que não tornar a data anulável**: exigiria migração (proibida pelo escopo) e mudaria o significado do dado.

**Impacto em testes existentes**: `CsvImportContractTest` tem fixtures com `preco` e sem data (`aceita ponto e virgula...`, `E002 numero invalido e E008...`). Como o E009 é ancorado em `data_aquisicao`, os filtros por `preco`/`frete` desses testes continuam funcionando; as asserções que contam todos os problemas (`problems.single()`) não são usadas nesses dois casos. Nenhuma asserção precisa ser afrouxada; as fixtures ganham `data_aquisicao` quando o teste quiser uma linha válida com preço.

## 3. Resolução de entidades auxiliares sem N+1

**Achado**: existem `findByName` para fabricante e cor, `findByIdentity` para modelo e `findActiveByFingerprint` para variante. **Não existem** leituras por nome para marca, série raiz, coleção por pai, veículo real e localização por pai. `CatalogDao.BrandDao`, `SeriesDao`, `CollectionDao`, `RealVehicleDao` e `LocationDao` só têm observação por `Flow` ou busca por id.

**Decisão**: um índice de catálogo em memória (`ImportCatalogIndex`) construído por **snapshot** no início de `preview`/`apply`, com uma consulta por tabela (`manufacturer`, `brand`, `series`, `collection`, `location`, `real_vehicle`, `color`) e chaves normalizadas (`trim().lowercase(Locale.ROOT)`), indexadas por `(ownerId, parentId, name)`. Entidades criadas durante o lote entram no índice na hora.

**Por que**: 10.000 linhas não podem disparar 5 consultas cada; o snapshot é de poucas tabelas pequenas e o custo é independente do número de linhas. Reaproveita as consultas existentes quando a entidade é única (fabricante/cor) para não divergir do comportamento atual, e usa o índice para as entidades novas.

**Alternativa descartada**: uma consulta `SELECT ... WHERE name IN (...)` por entidade e por lote — precisaria de `IN` dinâmico com centenas de parâmetros e ainda faria segunda rodada para hierarquias; o índice em memória é mais simples e testável.

**Nota de semântica**: `COLLATE NOCASE` do SQLite compara apenas ASCII. O índice usa `lowercase(Locale.ROOT)`; para nomes não ASCII o import pode considerar iguais nomes que o `findByName` do catálogo não consideraria. Isso não cria duplicata **dentro do lote**; o teste de reuso usa nomes ASCII e o comportamento é documentado no contrato.

## 4. Tipos de localização por profundidade

**Achado**: `LocationType` tem `ENVIRONMENT, CABINET, RACK, SHELF, CRATE, DRAWER, DISPLAY, COMPARTMENT, CUSTOM`. `LocationRepositoryImpl.add` valida nome não vazio e pai existente, mas não define tipo por profundidade. O exemplo do contrato é "Armário A > Estante 2 > Caixa 12".

**Decisão**: profundidade 1 → `CABINET`, 2 → `SHELF`, 3 → `CRATE`, 4+ → `COMPARTMENT`; homônima **ativa** com mesmo pai é reutilizada (comparação sem caixa); homônima arquivada não é reutilizada.

**Alternativa descartada**: `CUSTOM` em todos os níveis — perde a intenção do arquivo e obriga o usuário a reclassificar tudo. **Alternativa descartada**: um tipo por palavra ("armário", "caixa") — heurística de idioma, frágil e não documentada.

## 5. Coleção, marca e veículo real

**Achados**:

- `collection` tem `parent_id` e `manufacturer_id` anuláveis; `collection_item` exige `collection_id` e um de `variant_id`/`model_id`; `CollectionRepositoryImpl.addItem` verifica coleção arquivada e duplicata. Trigger `search_collection_item_ai` reindexa a variante ao inserir item.
- `brand` é única por (`manufacturer_id`, `name`); `car_model.brand_id` é anulável. Não há leitura por nome.
- `real_vehicle` exige `make` e `model` não vazios; o contrato descreve `veiculo_real` como "marca + modelo". Não há leitura por chave.

**Decisões**: coleção hierárquica por `>` com fabricante da linha e vínculo à coleção mais profunda; marca preenche `brand_id` quando nulo e nunca sobrescreve; veículo real usa a primeira palavra como `make` e o restante como `model`, com E010 quando não há duas palavras ou quando `ano_veiculo_real` vem sem `veiculo_real`.

**Por que E010 em vez de completar**: `real_vehicle.make`/`model` não nulos e o significado do campo no contrato; completar com o mesmo texto duplicaria o dado e enganaria a busca.

**Alternativas descartadas**: (a) criar sempre uma coleção nova por linha — polui o catálogo e quebra FR-051; (b) usar `marca` como marca do **veículo real** — o contrato diz que `marca` é a marca da miniatura; (c) ignorar `ano_veiculo_real` quando não há veículo real — descarte silencioso.

## 6. Identidade da variante com série e cores secundárias

**Achado**: `CreateVariantUseCase.calculateFingerprint` já recebe `seriesId` e `secondaryColorIds` (ordenados, minúsculos) e o índice único parcial `variant(fingerprint) WHERE archived_at IS NULL` existe. O import passa `null`/`emptyList()`.

**Decisão**: resolver série e cores **antes** do fingerprint e passá-las. Para variante já existente (mesmo fingerprint), garantir os vínculos de cor secundária que faltarem (`findColorIds` + `insertAll` apenas dos ausentes) e completar `collectionNumber`/`packagingType` quando nulos.

**Por que não recalcular fingerprints existentes**: mudaria identidade já referenciada por backups e exigiria migração; linhas com `codigo_interno` existente são puladas antes da resolução de variante, então o cenário de duplicação por reimportação não surge nesses casos.

**Achado relevante**: `numero_colecao` não entra no fingerprint. Sem a regra de "completar quando nulo", importar um segundo exemplar com número de coleção diferente perderia o valor — por isso ele entra no conjunto de campos completados (e a divergência vai para a auditoria).

## 7. Auditoria e índice de busca dentro da transação

**Achados**:

- `AuditLogWriter.recordAll` insere vários `history_entry` em um `insertAll`; pode ser chamado dentro de `database.withTransaction` (Room compartilha a transação).
- `SearchIndexSync` instala triggers no `onOpen`: `variant` INSERT/UPDATE/DELETE, `car_model` **UPDATE**, `series` UPDATE, `manufacturer` UPDATE, `collection` UPDATE, `collection_item` INSERT/UPDATE/DELETE, `real_vehicle` UPDATE. Não há trigger de INSERT em `car_model`.
- A inserção da variante já reindexa com `JOIN car_model`, `real_vehicle`, `series` e subconsulta de `collection_item`.

**Decisão**: nenhuma escrita manual no índice. A ordem do import garante o índice correto: modelo com marca/veículo real antes da variante; série antes da variante; item de coleção depois da variante (trigger reindexa). Modelo **existente** que ganha marca/veículo real dispara `car_model` UPDATE → reindex. Sem trigger de `car_model` INSERT porque a variante ainda não existe nesse momento.

**Verificação**: teste de dados que importa com série/coleção/veículo real e consulta o índice (ou a busca) depois do lote.

**Alternativa descartada**: reconstruir o índice inteiro após o lote — custo desnecessário e concorrência com telas abertas.

## 8. Pré-visualização com contagens de criação

**Achado**: `ImportPreview` é produzido por `CsvImportPipeline.preview` (puro) e exibido por `ImportScreen.PreviewCard`, que mostra `totalRows/validRows/invalidRows/duplicateRows` e o botão de relatório. `ImportViewModel` guarda `ImportPreview` diretamente.

**Decisão**: novo `ImportCreationEstimate` dentro de `ImportPreview` (com default vazio, para não quebrar chamadas existentes), preenchido por `CsvImportService.preview` ao simular a resolução com o `ImportCatalogIndex` e ids sintéticos (`preview:<tipo>:<chave>`). A tela ganha duas linhas de texto (novas strings pt-BR). `ImportApplyResult` ganha contagens de séries, coleções, marcas, veículos reais e localizações (além das atuais), usadas nos testes e disponíveis para a tela.

**Por que simular**: contar variantes exige o fingerprint, que depende de ids de modelo/cor/série; ids sintéticos determinísticos dão a contagem sem gravar nada e sem inventar identidade real. O teste compara estimativa e resultado em base limpa.

**Alternativa descartada**: contar apenas entidades de nome (sem variante/modelo) — não atende FR-624.

## 9. Leitura de imagem fora da thread principal

**Achado**: `PhotoEditDialog` já faz o padrão correto: `LaunchedEffect(sourceKey)` + `withContext(Dispatchers.IO)` + estado de carregamento + diálogo de erro. `PhotoCapture` e `BarcodeScanScreen` fazem `openInputStream(...).readBytes()` dentro do callback do launcher (thread principal).

**Decisão**: extrair `suspend fun readImageBytes(resolver, uri): ByteArray` (helper em `app/.../feature/media/`, `internal`, com `withContext(Dispatchers.IO)`) e usá-lo nos dois pontos. Em `PhotoCaptureActions`, o callback guarda `pendingUri` e um `LaunchedEffect(pendingUri)` lê e abre a revisão; enquanto isso, `reading = true` desabilita os botões e mostra uma linha com indicador + string `photo_reading`. Falha → `AlertDialog` com string pt-BR e temporário da câmera removido. Em `BarcodeScanScreen`, o callback guarda `pendingUri`; `LaunchedEffect(pendingUri)` lê e chama `viewModel.onImageCaptured(bytes)`; o `busy` do ViewModel continua cobrindo o reconhecimento.

**Por que `LaunchedEffect` e não `rememberCoroutineScope().launch`**: é o idioma já usado em `PhotoEditDialog`, cancela ao sair da composição e sobrevive à recomposição sem duplicar leitura.

**Alternativa descartada**: ler no `RecognitionViewModel` com `ContentResolver` — acoplaria Android/Context ao ViewModel e duplicaria o helper.

**Observação de teste**: `PhotoCaptureTest` já tem `ContentResolver` falso; ele passa a registrar a thread de `openInputStream` para provar que não é a main.

## 10. Decodificação segura no ML Kit

**Achado**: `MlKitBarcodeProvider.scanFirstValue` e `MlKitTextProvider.readText` fazem `BitmapFactory.decodeByteArray` em resolução cheia, criam `InputImage.fromBitmap(bitmap, 0)` e nunca reciclam. Ambos já rodam em `Dispatchers.IO` com `Tasks.await`, e o `bitmap` não escapa da função.

**Decisão**: novo helper `recodeForRecognition` (`internal object BitmapSampling`) com:

1. `decodeBounds` (`inJustDecodeBounds = true`) para obter dimensões sem alocar pixels;
2. `calculateInSampleSize(outWidth, outHeight, maxDimension = 1280)`: maior lado ≤ 1280, fator potência de 2;
3. `decode` com `inSampleSize`, `inPreferredConfig = ARGB_8888` (padrão do ML Kit);
4. `recycle()` em `finally`, depois do `Tasks.await` — o ML Kit já consumiu o bitmap quando a Task conclui.

**Por que 1.280 px**: preserva leitura de código de barras e texto de cartela; reduz o pico de memória de uma foto 12 MP (~48 MB em ARGB_8888) para ~6,5 MB em 1.280×960. Potência de 2 é exigência do decodificador; 1.280/2 = 640, então fotos de 4.000 px usam fator 4.

**Alternativas descartadas**: (a) `Bitmap.createScaledBitmap` depois do decode cheio — o pico de memória já teria acontecido; (b) limite de 2.048 px — não reduz o suficiente para aparelhos de 2 GB; (c) reciclar antes do `await` — inválido, o ML Kit lê durante a Task.

**Teste**: cálculo do fator em JVM (puro) e decodificação real em instrumentado com JPEG de 12 MP; `bitmap.isRecycled` não é observável de fora, então o teste mede o tamanho decodificado e roda 100 iterações observando memória, além de verificar que a leitura continua correta.

## 11. `DialogInsets`: estado atual e fontes confiáveis

**Achados**:

- `dialogInsetsPadding()` instala `ViewCompat.setOnApplyWindowInsetsListener` no `decorView` da Activity e o remove com `null` no `onDispose`, apagando qualquer listener anterior da própria Activity.
- Usa `resources.getIdentifier("navigation_bar_height", "dimen", "android")` (Lint `DiscouragedApi`/`InternalInsetResource`).
- Já lê `WindowInsets.safeDrawing` da janela do diálogo e `WindowManager.currentWindowMetrics` (API 30+), com fallback.
- `MediaDialogScaffold` usa `DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)` e chama `.then(dialogInsetsPadding())`; `PhotoEditorScreen` faz o mesmo.
- `minSdk 26`: `WindowMetrics` não existe antes de 30; `ViewCompat.getRootWindowInsets(view)` existe em todas.

**Decisão**: reescrever como extensão `Modifier.dialogInsetsPadding()`:

1. `WindowInsets.safeDrawing` da composição do diálogo (fonte principal);
2. leitura **passiva** de `ViewCompat.getRootWindowInsets(view)` da própria janela do diálogo, repetida uma vez após o primeiro frame (`LaunchedEffect`), sem listener;
3. `currentWindowMetrics.windowInsets.getInsetsIgnoringVisibility(...)` quando API ≥ 30;
4. por lado, o **maior** valor (evita padding duplo);
5. nenhum fallback por dimensão de recurso: se nada reportar embaixo, vale o que a janela do diálogo reportar.

**Por que a leitura passiva após o primeiro frame**: no primeiro `onCompose`, `rootWindowInsets` da janela recém-criada pode ser `null`; após o layout ele existe. Não é preciso listener porque insets de janela de diálogo não mudam durante a exibição (rotação recria a janela).

**Lint**: a extensão resolve `ModifierFactoryExtensionFunction`; remover `getIdentifier` resolve `DiscouragedApi`/`InternalInsetResource`.

**Alternativa descartada**: manter o listener na Activity com restauração do listener anterior — continua sendo estado de outra janela e não há API pública para ler o listener atual para restaurá-lo corretamente.

## 12. Backup: temporários e mesclagem

**Achados**:

- `TransferWorker.inspect()` copia o URI para `backup-restore-*.bin` e devolve o caminho no `Data`; `restore()` lê `TransferOutput.FILE`.
- `restore()` não apaga o arquivo; `BackupViewModel.dismissPending()` só limpa `pending` da memória.
- `FileBackupService.merge` grava por `SQLiteDatabase.openDatabase(livePath)` (conexão paralela) numa transação própria; o Room segue aberto e não recebe `endTransaction`, então não atualiza o `InvalidationTracker`.
- O `REPLACE` fecha o banco (`database.close()`), e a tela não oferece **Dispensar** para o estado restaurado; o `MERGE` oferece (`BackupScreen` cartão `merged`).
- A `app` usa DataStore/`BackupReminderStore` em outros pontos, mas não há marcador persistido de "reinício pendente".

**Decisões**:

1. `restore()` apaga o arquivo em `finally` (sucesso ou falha), depois de o serviço terminar de usá-lo.
2. `dismissPending()` apaga o arquivo do `pending` em `Dispatchers.IO` (via `viewModelScope`), tolerando arquivo já removido.
3. Varredura de órfãos no início de `ACTION_INSPECT`: remove `backup-restore-*` no `cacheDir` com `lastModified` mais antigo que 24 h, preservando o arquivo de uma restauração viva (que é recente).
4. Depois do commit do MERGE, chamar a atualização pública do `InvalidationTracker` (`database.invalidationTracker.refreshVersionsAsync()`), de modo que `Flow`s abertos reajam ao estado mesclado. Os gatilhos do Room já registram as mudanças porque são triggers SQL no arquivo, disparados também pela conexão paralela.
5. A tela de mesclagem perde **Dispensar** e mantém apenas **Reiniciar app** (D-09 da spec, agora com a consistência imediata exigida por FR-632).

**Riscos verificados**: (a) se a versão do Room não expuser a operação de refresh, o plano recusa a alternativa e volta ao fechamento do banco no MERGE, com adaptação dos testes de `BackupServiceTest` (o teste do REPLACE já reabre o banco com `openDatabase()`); (b) a varredura por idade não pode apagar o arquivo de uma restauração em andamento — por isso o critério de 24 h; (c) apagar em `dismissPending` precisa ser idempotente.

**Alternativas descartadas**: (a) invalidar/publicar um marcador persistido e bloquear o app com diálogo — nova superfície e estado persistido, desproporcional; (b) fechar o banco no MERGE com a API pública disponível — quebraria os testes de mesclagem e telas abertas sem necessidade; (c) apagar todos os temporários no início de qualquer operação — apagaria o arquivo pendente que o usuário ainda pode restaurar.

## 13. Reatividade da busca a fotos

**Achado**: `SearchDao.observeResults` declara 12 entidades em `observedEntities`, sem `PhotoEntity`. A query projeta `primary_photo_path` vindo de `photo`; sem a tabela declarada, o Room não instala observer/trigger de invalidação nela, e a `Flow` não reemite ao mudar a foto.

**Decisão**: adicionar `PhotoEntity::class` à lista. A query não muda; a ordenação e os filtros continuam iguais.

**Alternativa descartada**: observar `photo` por uma segunda `Flow` e "acordar" a primeira — gambiarra de reemissão, duas consultas e estado duplicado.

**Teste**: `Room.inMemoryDatabaseBuilder` com `AppDatabase.CALLBACK`, coletar `observeResults` com Turbine/coroutines-test, inserir/atualizar/remover foto e verificar nova emissão com o `primary_photo_path` correto.

## 14. O que não muda (verificado)

| Item | Evidência |
|---|---|
| Esquema Room v4 | `AppDatabase`/`schemas/` sem alteração; nenhuma entidade nova |
| Formato de backup | `FileBackupService` mantém `manifest.json`, versão de formato e tabelas exportadas |
| `applicationId`/`app_name` | `app/build.gradle.kts`, `AndroidManifest.xml` intocados |
| Rotas | Nenhuma rota nova; nenhuma assinatura de navegação muda |
| Dependências | Nenhuma nova; `refreshVersionsAsync` é API de `room-runtime` já presente |
| Fingerprints existentes | Nenhum recálculo retroativo |
| Permissões | Nenhuma nova (`R.9`) |

## 15. Testes existentes que serão estendidos ou ajustados

| Arquivo | Situação |
|---|---|
| `CsvImportServiceTest` | Estendido com aquisição, localização, série, coleção, marca, veículo real, cores e atomicidade; fixtures atuais sem aquisição continuam válidas |
| `CsvImportContractTest` | Ganha casos E009/E010; fixtures de `preco` podem receber `data_aquisicao` para continuarem válidas, sem afrouxar asserções |
| `ImportScaleTest` | Ganha medição do lote completo (900 válidas com entidades auxiliares) |
| `BackupServiceTest` | Ganha teste de `Flow` reativo após MERGE; testes de mesclagem existentes não mudam se o banco permanecer aberto |
| `TransferWorkerTest` | Ganha inspeção/restauração com verificação de cache limpo |
| `PhotoCaptureTest` | Ganha asserção de thread e de estado de carregamento; o resolvedor falso atual é reutilizado |
| `BackupScreenTest` / `BackupViewModel` | Ajustados para o cartão de mesclagem sem **Dispensar** |
| `MultiWindowTest`/`ResponsiveCapturesTest` | Reaproveitados para o diálogo em compacta/expandida |

## 16. ADR

**Decisão**: nenhum ADR novo. Não há tecnologia, dependência, esquema ou contrato externo novo. As duas escolhas com alternativa relevante — exige reinício no MERGE e amostragem de 1.280 px — já estão registradas na spec (D-02, D-09) e detalhadas aqui. A única revisão de spec feita nesta fase foi ampliar FR-632/D-09 para exigir atualização imediata da observação, sem mudar a ação oferecida ao usuário.
