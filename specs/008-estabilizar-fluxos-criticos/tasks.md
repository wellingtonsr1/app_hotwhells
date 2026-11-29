# Tasks: Estabilizar fluxos críticos de importação, imagem, backup e busca

**Input**: [`spec.md`](./spec.md), [`plan.md`](./plan.md), [`research.md`](./research.md), [`data-model.md`](./data-model.md), [`contracts/`](./contracts/), [`quickstart.md`](./quickstart.md) e Constituição v1.3.0

**Pré-requisitos**: plano aprovado. Nenhuma migração, dependência, rota ou permissão nova (D-10, FR-643/FR-644).

**Testes**: obrigatórios (V.1, V.2, V.4). Cada tarefa declara **Aceite** (critério verificável), **Teste** (como provar) e **Janela** (classe de janela; “não se aplica” quando não há interface).

**Estado nesta fase**: documento apenas. Nenhum arquivo de produção foi alterado.

## Formato: `[ID] [P?] [Story] Descrição — arquivo`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente).
- **[Story]**: US1–US5, conforme `spec.md`. Fases 1, 2 e 8 não têm rótulo.
- **Janela**: C = compacta < 600 dp, M = média 600–839 dp, E = expandida ≥ 840 dp, F = fonte do sistema em 200%, P = paisagem compacta.
- Toda tarefa cita o caminho exato do arquivo que cria ou altera.

> Numeração a partir de **T601** para não colidir com as specs 001–007 (a 007 usa T5xx).

---

## Phase 1: Setup (base compartilhada)

**Propósito**: medir o baseline e preparar os textos, antes de qualquer comportamento novo.

- [X] T601 Confirmar o baseline antes de tocar em código: árvore limpa, `./gradlew :app:assembleDebug`, `./gradlew testDebugUnitTest` e `./gradlew :app:lintDebug`, registrando falhas pré-existentes (não corrigi-las aqui). — `docs/validacao.md` (seção da feature 008)
  **Aceite**: build e suíte executados **antes** de qualquer alteração; falhas pré-existentes listadas por teste e motivo; nenhuma delas atribuída a esta feature.
  **Teste**: saída dos três comandos arquivada com data; comparação posterior no T652.
  **Janela**: não se aplica.

- [X] T602 [P] Acrescentar as cinco strings pt-BR em `app/src/main/res/values/strings.xml`: `media_reading_image` (“Lendo imagem…”), `media_read_error` (“Não foi possível ler a imagem. Tente escolher o arquivo novamente.”), `import_preview_creations` (“Serão criados: %1$d fabricantes · %2$d modelos · %3$d variantes · %4$d cores”), `import_preview_creations_aux` (“%1$d séries · %2$d coleções · %3$d marcas · %4$d veículos reais · %5$d localizações”) e ajustar `backup_merged_body` para “Os dados mesclados aparecem depois de reiniciar o aplicativo.” — `app/src/main/res/values/strings.xml`
  **Aceite**: textos conforme `contracts/ui-behavior-contract.md` §7; nenhum texto literal em Composable; terminologia existente preservada (exemplar, variante, série, coleção); nenhuma string nova fora desses usos.
  **Teste**: `./gradlew :app:lintDebug` sem `HardcodedText`; revisão de que `import_preview_summary` e `import_result_body` não foram removidas.
  **Janela**: C, F.

**Checkpoint**: baseline medido e textos prontos; nenhum comportamento alterado.

---

## Phase 2: Foundational (bloqueia US1)

**Propósito**: parsers de valor, códigos de erro e as leituras de snapshot com o índice de catálogo — tudo o que a importação usa para estimar e aplicar.

**⚠️ CRÍTICO**: nenhuma tarefa de US1 começa antes do checkpoint desta fase.

- [X] T603 [P] Acrescentar os códigos `INCOMPLETE_ACQUISITION("E009")` e `INCOMPLETE_REAL_VEHICLE("E010")` ao enum de erros, mantendo `E001`–`E008` intactos e o cabeçalho do relatório CSV. — `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/ImportErrorReport.kt`
  **Aceite**: `E009` e `E010` existem com esses códigos literais; `ImportErrorReport.HEADER` inalterado (`linha,campo,codigo,mensagem,valor_informado`); nenhum código existente renomeado.
  **Teste**: compilação de `:core:data` + `CsvImportContractTest` existente verde (sem novos casos ainda).
  **Janela**: não se aplica.

- [X] T604 [P] Criar o objeto de conversão compartilhado com `parseDate(raw): LocalDate?` (ISO `AAAA-MM-DD` e `dd/MM/uuuu`, ambos **estritos**), `toCents(raw): Long?` (`BigDecimal`, **duas casas**, `RoundingMode.HALF_UP`, negativo devolvido para o chamador sinalizar), `splitSecondaryColors(raw): List<String>` (separador `;`, nomes aparados, vazios descartados, repetições removidas) e `splitHierarchy(raw): List<String>` (separador `>`, níveis aparados). — `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/ImportValueParsers.kt`
  **Aceite**: aceita `2024-05-18` e `18/05/2024`; rejeita `31/02/2024`; aceita `19,90` e `19.90` → `1990`; `19,995` → `2000`; `-5,00` devolve valor negativo identificável; nenhuma dependência nova; sem `Double` no caminho monetário (Art. I.11).
  **Teste**: T605.
  **Janela**: não se aplica.

- [X] T605 [P] Criar o teste JVM dos parsers, cobrindo datas válidas/ inválidas, centavos com vírgula/ponto, arredondamento meio-para-cima, negativo, lista de cores com vazios e repetição, e hierarquia com espaços. — `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/ImportValueParsersTest.kt`
  **Aceite**: cada regra do T604 tem ao menos um caso; nenhum teste depende de Android.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*ImportValueParsersTest*'`.
  **Janela**: não se aplica.

- [X] T606 [P] Acrescentar leituras de snapshot (uma consulta por tabela, somente ativas) para fabricante, marca, série raiz e veículo real, sem alterar nenhum método existente: `importSnapshot()`/`allActive()` em cada DAO. — `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/CatalogDao.kt`
  **Aceite**: SQL parametrizado (sem concatenação); `archived_at IS NULL` em fabricante, marca e série; veículo real sem filtro de arquivamento; nenhuma assinatura atual modificada; nenhum índice novo.
  **Teste**: exercitado em T609; `./gradlew :core:data:compileDebugKotlin`.
  **Janela**: não se aplica.

- [X] T607 [P] Acrescentar as leituras de snapshot de coleções (ativas, com `parent_id` e `manufacturer_id`) e de localizações (ativas, com `parent_id`), reutilizando `findByVariant`/`findChildren` existentes onde couber. — `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/CollectionsDao.kt` e `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/InventoryDao.kt`
  **Aceite**: consultas por tabela, filtradas por ativas; assinaturas existentes intactas; sem tocar em `observeActive`/`observeTree`.
  **Teste**: exercitado em T609; compilação de `:core:data`.
  **Janela**: não se aplica.

- [X] T608 Criar `ImportCatalogIndex` com chaves `(proprietário/pai + nome normalizado)`, resolução de fabricante, marca, veículo real (`make + model + year`), série raiz, coleção, localização e cor, e `companion object { suspend fun load(database): ImportCatalogIndex }`; ids sintéticos `preview:<tipo>:<chave>` apenas no modo estimativa. — `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/ImportCatalogIndex.kt` (depende de T604, T606, T607)
  **Aceite**: normalização `trim().lowercase(Locale.ROOT)`; entidade homônima **arquivada** não é reutilizada; entidade criada durante o lote entra no índice imediatamente; nenhuma consulta por linha; o índice não persiste nada por si.
  **Teste**: T609.
  **Janela**: não se aplica.

- [X] T609 Criar o teste do índice: reuso de homônimo ativo sem diferenciar caixa, não reuso de homônimo arquivado, criação de hierarquia de localização e de coleção no mesmo lote, chave de veículo real com e sem ano, e unicidade de marca por fabricante. — `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/ImportCatalogIndexTest.kt` (depende de T608)
  **Aceite**: cobre as chaves de `data-model.md` §1.2; prova que duas linhas do mesmo lote não criam duas entidades iguais.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*ImportCatalogIndexTest*'`.
  **Janela**: não se aplica.

**Checkpoint**: parsers, códigos e índice prontos — US1 pode começar.

---

## Phase 3: US1 (P1) — Importação completa 🎯 MVP

**Goal**: importar CSV/XLSX gravando todas as 30 colunas validadas, com regras de borda explícitas e sem perda silenciosa.

**Independent Test**: importar uma linha com as 30 colunas e conferir aquisição, localização hierárquica, série, coleção, marca, veículo real e cores secundárias no banco e nas telas; repetir com XLSX; reimportar sem duplicar.

- [X] T610 [US1] Aplicar E009 e E010 no pipeline, usando `ImportValueParsers`: E009 quando `data_aquisicao` está vazia e qualquer um de `preco`, `frete`, `desconto`, `loja`, `vendedor`, `moeda` está preenchido; E010 quando `veiculo_real` tem menos de duas palavras ou `ano_veiculo_real` vem sem `veiculo_real`. A âncora do E009 é `data_aquisicao` e a do E010 é `veiculo_real`. Manter `E001`–`E008` e a hierarquia de localização. — `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportPipeline.kt` (depende de T603, T604)
  **Aceite**: mensagens exatas: E009 “Informe a data de aquisição quando houver preço, frete, desconto, loja, vendedor ou moeda.” e E010 “Informe o veículo real como marca e modelo (ex.: Nissan Skyline) para usar o ano.”; linha com data inválida recebe **apenas** E003; linha sem dados de aquisição não recebe E009.
  **Teste**: T611.
  **Janela**: não se aplica.

- [X] T611 [US1] Estender o teste de contrato com E009 (preço sem data, frete sem data, moeda isolada), E010 (veículo real de uma palavra; ano sem veículo real), garantia de que `problems.filter { it.field == "preco" }` continua com um único problema nos casos existentes e de que data sem valores permanece válida. — `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/CsvImportContractTest.kt` (depende de T610)
  **Aceite**: nenhuma asserção existente afrouxada ou removida; fixtures que precisem de linha válida com preço ganham `data_aquisicao`; códigos e campos conferidos literalmente.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*CsvImportContractTest*'`.
  **Janela**: não se aplica.

- [X] T612 [US1] Gravar aquisição na mesma transação do lote: `data_aquisicao` obrigatória (linha já validada), data em ISO, `price_cents`/`shipping_cents`/`discount_cents` via `toCents`, `currency` = `BRL` quando vazia, `store`/`seller` aparados, `method`/`notes` = `NULL`. — `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/CsvImportService.kt` (depende de T608, T610)
  **Aceite**: data sem valores grava três monetários `NULL`; valores sem data nunca chegam aqui (rejeitados no pipeline); nenhum `Double` no caminho; 1:1 com o exemplar recém-criado; nenhuma aquisição para duplicata.
  **Teste**: T618.
  **Janela**: não se aplica.

- [X] T613 [US1] Resolver e criar a hierarquia de `localizacao` por `>`, com tipos 1 = `CABINET`, 2 = `SHELF`, 3 = `CRATE`, 4+ = `COMPARTMENT`, reutilizando localização **ativa** de mesmo nome e mesmo pai, e vincular o exemplar ao nível mais profundo. — `CsvImportService.kt` (depende de T608)
  **Aceite**: cria apenas os níveis ausentes; homônima arquivada não é reutilizada nem reativada; nenhuma movimentação é criada (D-11); nível vazio nunca chega aqui (E007 no pipeline).
  **Teste**: T618.
  **Janela**: não se aplica.

- [X] T614 [US1] Resolver série e cores secundárias **antes** do fingerprint: criar/usar série raiz do fabricante; criar/usar cada cor secundária; calcular `CreateVariantUseCase.calculateFingerprint` com `seriesId` e `secondaryColorIds` reais; criar a variante ou reutilizar a existente; inserir apenas os vínculos de cor secundária ausentes (`findColorIds`). — `CsvImportService.kt` (depende de T608)
  **Aceite**: duas linhas idênticas exceto por série geram variantes distintas; idem para conjunto de cores; ordem diferente do mesmo conjunto gera a mesma variante; variante existente não é recalculada; nenhum vínculo duplicado (PK composta).
  **Teste**: T618 e T619.
  **Janela**: não se aplica.

- [X] T615 [US1] Resolver e criar marca e veículo real: marca única por fabricante, preenchendo `car_model.brand_id` quando nulo e **preservando** a existente quando divergente (com auditoria); veículo real com `make` = primeira palavra e `model` = restante, `year` = `ano_veiculo_real`, vinculado quando `real_vehicle_id` é nulo; completar `body_type` e `material` quando nulos. — `CsvImportService.kt` (depende de T608)
  **Aceite**: divergência não sobrescreve e gera entrada de auditoria; `car_model` existente só é atualizado quando há campo nulo a completar; nenhuma duplicata de marca/veículo real no mesmo lote.
  **Teste**: T618.
  **Janela**: não se aplica.

- [X] T616 [US1] Resolver e criar a hierarquia de `colecao` por `>` (fabricante da linha em cada nível, pai anterior), vincular a variante à coleção mais profunda por item de coleção com `expected = 1` e `model_id = NULL`, idempotente por `findByVariant`. — `CsvImportService.kt` (depende de T608)
  **Aceite**: coleção existente ativa é reutilizada; item existente não é duplicado; coleção arquivada não recebe item (segue a regra do domínio); nenhum item de modelo é criado.
  **Teste**: T618.
  **Janela**: não se aplica.

- [X] T617 [US1] Fechar a aplicação: contadores novos (`createdSeries`, `createdCollections`, `createdBrands`, `createdRealVehicles`, `createdLocations`, `createdAcquisitions`, com default `0`), `createdColors` contando também cores secundárias, e `AuditLogWriter.recordAll` dentro da transação com `source = "import"` registrando criação do exemplar e valores gravados (preço, condição, localização, vínculo de variante), além das divergências de marca e número de coleção. — `CsvImportService.kt` (depende de T612–T616)
  **Aceite**: uma entrada por exemplar criado; `source = "import"`; nada é escrito fora da transação; falha na auditoria desfaz o lote; contadores refletem exatamente o que foi criado.
  **Teste**: T618.
  **Janela**: não se aplica.

- [X] T618 [US1] Estender o teste de aplicação para as 30 colunas: uma linha completa (CSV e XLSX) conferindo aquisição, localização `Armário A > Estante 2 > Caixa 12` com tipos corretos, série, coleção e item, marca no modelo, veículo real com ano, cores secundárias e vínculos; além de data sem preço, cor secundária repetida, homônimo arquivado e campo já preenchido preservado. — `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/CsvImportServiceTest.kt` (depende de T617)
  **Aceite**: cada campo informado é lido de volta do banco; contagens de criação conferidas; nenhuma asserção existente removida; CSV e XLSX produzem o mesmo resultado.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*CsvImportServiceTest*'`.
  **Janela**: não se aplica.

- [X] T619 [US1] Cobrir atomicidade e idempotência no teste de aplicação: falha forçada no meio do lote (por exemplo, conflito de chave na última linha) desfaz exemplares, aquisições, localizações, séries, coleções, marcas, veículos reais e cores criados; reimportação mantém todas as contagens; duplicata por `codigo_interno` não grava dados parciais. — `CsvImportServiceTest.kt` (depende de T617)
  **Aceite**: após a falha, o banco está idêntico ao estado anterior em todas as tabelas tocadas; segunda importação não duplica nada; duplicata não cria aquisição nem vínculos.
  **Teste**: mesmo comando do T618.
  **Janela**: não se aplica.

- [X] T620 [US1] Preencher a estimativa da pré-visualização: novo campo `ImportPreview.creationEstimate` (default vazio) com fabricantes, modelos, variantes, cores, séries, coleções, marcas, veículos reais e localizações, calculado em `CsvImportService.preview` por simulação com `ImportCatalogIndex` e ids sintéticos, sem gravar. — `CsvImportPipeline.kt` e `CsvImportService.kt` (depende de T608)
  **Aceite**: base limpa ⇒ estimativa igual às contagens de `apply`; pré-visualização não cria nenhuma linha em nenhuma tabela; estimativa considera homônimo arquivado como criação.
  **Teste**: caso novo em `CsvImportServiceTest` comparando estimativa e resultado; comando do T618.
  **Janela**: não se aplica.

- [X] T621 [US1] Exibir a estimativa na pré-visualização com `import_preview_creations` e `import_preview_creations_aux`, mantendo o resumo atual e o botão de relatório. — `app/src/main/java/br/com/diecastcollector/feature/transfer/ImportScreen.kt` (depende de T602, T620)
  **Aceite**: as duas linhas aparecem somente quando há estimativa; em 360 dp com fonte 200% os números permanecem legíveis e os botões continuam alcançáveis; nenhum texto literal; nenhuma mudança no fluxo de confirmação.
  **Teste**: `./gradlew :app:assembleDebug` + verificação em C/E e F no T652; `:app:lintDebug` sem `HardcodedText`.
  **Janela**: C, M, E, F.

- [X] T622 [US1] Transportar as contagens novas pelo WorkManager: `TransferOutput.imported`/`readImported` gravam e leem séries, coleções, marcas, veículos reais, localizações e aquisições. — `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferOutput.kt` (depende de T617)
  **Aceite**: ida e volta preserva todas as contagens; resultados antigos (sem as chaves) leem `0`; nenhuma contagem existente perdida.
  **Teste**: T623 (`TransferOutputTest` estendido).
  **Janela**: não se aplica.

- [X] T623 [US1] Estender o teste de `TransferOutput` para as contagens novas, mantendo o caso atual das sete contagens. — `app/src/test/java/br/com/diecastcollector/feature/transfer/TransferOutputTest.kt` (depende de T622)
  **Aceite**: igualdade de ida e volta com valores diferentes de zero em todos os campos; caso antigo intacto.
  **Teste**: `./gradlew :app:testDebugUnitTest --tests '*TransferOutputTest*'`.
  **Janela**: não se aplica.

- [X] T624 [US1] Estender a medição de escala para 900 linhas válidas **com** entidades auxiliares (série, coleção, marca, veículo real, localização e cores), preservando o limite atual de 10.000 linhas/20 MB do contrato e a asserção de tempo existente (< 10 s para 1.000 linhas). — `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/ImportScaleTest.kt` (depende de T617)
  **Aceite**: nenhuma consulta por linha (o teste roda dentro do limite); asserção de tempo existente não afrouxada; contagens de criação conferidas.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*ImportScaleTest*'`.
  **Janela**: não se aplica.

- [X] T625 [US1] Verificar o índice de busca após o lote: variante importada presente uma única vez, com série, coleção, veículo real e fabricante; nenhuma escrita manual no índice; caso de modelo existente que ganha veículo real/marca reindexado. — `core/data/src/test/kotlin/br/com/diecastcollector/data/SearchIndexTest.kt` (depende de T617)
  **Aceite**: consulta ao índice comprova os quatro campos; contagem por variante = 1; nenhuma intervenção manual no índice no código de produção.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*SearchIndexTest*'`.
  **Janela**: não se aplica.

**Checkpoint**: US1 entregue — importação grava as 30 colunas, rejeita o que não pode gravar e não duplica.

---

## Phase 4: US2 (P1) — Captura e leitura de imagens sem bloquear 🎯 MVP

**Goal**: ler imagens fora da thread principal e reconhecer com bitmap limitado e liberado.

**Independent Test**: escolher uma foto de 12 MP e observar carregamento + revisão sem travar; fotografar embalagem para código de barras sem OOM; falha de leitura vira mensagem e não abre revisão.

- [X] T626 [P] [US2] Criar o helper de leitura de imagem com `suspend fun readImageBytes(resolver: ContentResolver, uri: Uri): ByteArray` executando `openInputStream(...).use { it.readBytes() }` em `withContext(Dispatchers.IO)` e lançando erro tipado local quando a origem não puder ser lida. — `app/src/main/java/br/com/diecastcollector/feature/media/ImageUriReader.kt`
  **Aceite**: nenhuma chamada de I/O fora do dispatcher; bytes devolvidos são exatamente os do arquivo (sem recompressão); nenhuma dependência nova.
  **Teste**: exercitado em T631 e T632 com resolvedor falso que registra a thread.
  **Janela**: não se aplica.

- [X] T627 [P] [US2] Criar a política de amostragem: `calculateInSampleSize(outWidth, outHeight, maxDimension = 1_280)` com fator **potência de 2** até o maior lado ≤ 1.280 px, e `decode(bytes, maxDimension): Bitmap?` com `inJustDecodeBounds` + `inSampleSize`. — `core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/BitmapSampling.kt`
  **Aceite**: 12 MP → fator 4 (4.000/4 = 1.000 e 3.000/4 = 750, ambos ≤ 1.280); 800 px → fator 1; dimensões inválidas → `null`; nenhum uso de `createScaledBitmap` após decode cheio.
  **Teste**: T628.
  **Janela**: não se aplica.

- [X] T628 [P] [US2] Criar o teste JVM da política de amostragem com 12 MP, 8 MP, 2 MP, 800 px, imagem quadrada e retangular, conferindo potência de 2 e limite. — `core/data/src/test/kotlin/br/com/diecastcollector/data/recognition/BitmapSamplingTest.kt`
  **Aceite**: todos os casos verificam `maiorLado / fator ≤ 1.280`; nenhum caso depende de Android.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*BitmapSamplingTest*'`.
  **Janela**: não se aplica.

- [X] T629 [US2] Tornar a escolha/captura assíncrona em `PhotoCaptureActions`: callbacks guardam o URI, `LaunchedEffect` lê via `readImageBytes`, `reading` desabilita os botões e mostra indicador + `media_reading_image`, sucesso abre a revisão existente, falha mostra `media_read_error` e encerra o estado; temporário da câmera apagado no callback e em caso de erro. — `app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt` (depende de T602, T626)
  **Aceite**: nenhuma leitura em callback; cancelamento/saída da tela não abre revisão; empilhamento dos botões em 360 dp/fonte 200% mantido; revisão/edição/"tirar novamente" inalterados.
  **Teste**: T631.
  **Janela**: C, M, E, F, P.

- [X] T630 [US2] Tornar a leitura assíncrona no scanner: callbacks guardam o URI, `LaunchedEffect` lê via `readImageBytes` e chama `viewModel.onImageCaptured(bytes)`; falha mostra `media_read_error` local, sem confundir com falha de reconhecimento. — `app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt` (depende de T602, T626)
  **Aceite**: `state.busy` continua cobrindo o reconhecimento; indicador local cobre só a leitura; `readBytes` nunca no callback; temporário `barcode_capture_*` continua sendo criado/descartado como hoje.
  **Teste**: T632.
  **Janela**: C, F.

- [X] T631 [US2] Estender `PhotoCaptureTest`: resolvedor falso registra a thread de `openInputStream` e prova que não é a main; indicador de carregamento aparece e desaparece; falha de leitura exibe mensagem e não abre revisão; cancelar na revisão continua descartando. — `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/PhotoCaptureTest.kt` (depende de T629)
  **Aceite**: asserções existentes (permissão negada, bytes da câmera, cancelar, empilhamento) continuam; casos novos cobrem thread, carregamento e erro.
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.PhotoCaptureTest`.
  **Janela**: C, E, F.

- [X] T632 [US2] Estender `BarcodeScanScreenTest` com o caminho de leitura: carregamento visível, bytes entregues ao ViewModel, falha com mensagem e ausência de bloqueio da main. — `app/src/androidTest/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreenTest.kt` (depende de T630)
  **Aceite**: fluxo por texto e permissão negada intactos; nenhum teste existente adaptado para passar; novo caso verifica thread e estado.
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.recognition.BarcodeScanScreenTest`.
  **Janela**: C, F.

- [X] T633 [US2] Integrar a amostragem nos provedores ML Kit, decodificando com `BitmapSampling.decode(bytes)` e liberando o bitmap em `finally` (inclusive em erro de `Tasks.await`). — `core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/MlKitBarcodeProvider.kt` e `MlKitTextProvider.kt` (depende de T627)
  **Aceite**: maior lado decodificado ≤ 1.280 px; `recycle()` sempre executado; nenhuma referência ao bitmap sobrevive à função; falha vira `DomainError.RecognitionUnavailable` / proposta “não identificado” como hoje; nenhuma chamada de rede.
  **Teste**: T634 e `RecognitionProviderTest` existente verde.
  **Janela**: não se aplica.

- [X] T634 [US2] Criar teste instrumentado de imagem grande: JPEG de 12 MP lido pelo provedor, sem `OutOfMemoryError`, com resultado de código correto, 100 repetições observando memória residente, e caso de imagem pequena conferindo que o valor lido não muda. — `app/src/androidTest/java/br/com/diecastcollector/feature/recognition/MlKitLargeImageTest.kt` (depende de T633)
  **Aceite**: nenhuma falha de memória; dimensão decodificada conferida; mesma leitura em imagem pequena e grande quando o código é legível; bitmap reciclado em sucesso e falha (observável por ausência de crescimento e por caminho de erro executado).
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.recognition.MlKitLargeImageTest`.
  **Janela**: não se aplica.

**Checkpoint**: US2 entregue — foto e scanner não bloqueiam a interface e não estouram memória.

---

## Phase 5: US3 (P2) — Ciclo de restauração limpo e consistente

**Goal**: nenhum pacote residual no cache e nenhuma tela com dados anteriores à mesclagem.

**Independent Test**: inspecionar/restaurar e conferir o cache vazio ao final; dispensar e conferir o cache; mesclar e ver apenas reiniciar, com consultas abertas já atualizadas.

- [X] T635 [US3] Acrescentar helpers de cache em `TransferIo`: `deleteRestoreFile(file)` idempotente e `sweepRestoreCache(context, now)` que remove `backup-restore-*` com `lastModified` anterior a **24 h**, ignorando falhas de remoção. — `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferIo.kt`
  **Aceite**: não remove arquivo recente (operação viva); remoção idempotente; nenhuma exceção de I/O propaga para a operação principal.
  **Teste**: T642.
  **Janela**: não se aplica.

- [X] T636 [US3] Limpar o temporário no worker: `restore()` apaga o arquivo em `finally` (sucesso ou falha); `inspect()` apaga a cópia quando a inspeção lança e chama `sweepRestoreCache` antes de criar novo temporário. — `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt` (depende de T635)
  **Aceite**: nenhum `backup-restore-*` ao final de qualquer caminho; arquivo em uso por restauração viva não é removido; falha da restauração mantém banco e fotos anteriores.
  **Teste**: T642.
  **Janela**: não se aplica.

- [X] T637 [US3] Apagar o temporário ao dispensar: `dismissPending()` captura o `File` do estado, limpa o pendente e chama `deleteRestoreFile` em `Dispatchers.IO` via `viewModelScope`. — `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupViewModel.kt` (depende de T635)
  **Aceite**: cancelar não grava nada e remove o arquivo; arquivo já removido não causa erro; nenhum trabalho de I/O na main.
  **Teste**: T642 (helper) + T641 (fluxo de tela).
  **Janela**: não se aplica.

- [X] T638 [US3] Atualizar a observação do Room ao final do MERGE, depois do commit e do resumo, com `database.invalidationTracker.refreshVersionsAsync()` e KDoc explicando que os gatilhos são SQL e registram a escrita da conexão paralela. — `core/data/src/main/kotlin/br/com/diecastcollector/data/storage/FileBackupService.kt`
  **Aceite**: formato do pacote e modo de mesclagem inalterados; nenhuma tabela/coluna muda; se a API não compilar na versão do Room, **parar** e aplicar o fallback do contrato (fechar o banco + reabrir nos testes), registrando a decisão.
  **Teste**: T639.
  **Janela**: não se aplica.

- [X] T639 [US3] Provar a consistência pós-mesclagem: coletar um `Flow` de exemplares com Room real, mesclar e verificar nova emissão com os itens mesclados, sem reiniciar; manter os testes de mesclagem existentes (dois lados preservados, duas mesclagens sem duplicar). — `core/data/src/test/kotlin/br/com/diecastcollector/data/storage/BackupServiceTest.kt` (depende de T638)
  **Aceite**: o `Flow` reemite com o estado novo; asserções existentes preservadas; nenhum teste ignorado.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*BackupServiceTest*'`.
  **Janela**: não se aplica.

- [X] T640 [US3] Remover a ação **Dispensar** do cartão de mesclagem, deixando apenas **Reiniciar app**, com o texto ajustado explicando que os dados aparecem ao reiniciar. — `app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt` (depende de T602)
  **Aceite**: estado `merged` não expõe caminho para permanecer na sessão; estado `restored` intocado; `pending` continua com as três ações.
  **Teste**: T641.
  **Janela**: C, M, E, F.

- [X] T641 [US3] Atualizar o teste de tela: cartão de mesclagem com apenas “Reiniciar app” (sem “Fechar”), texto novo, e confirmação de que restaurar/cancelar continuam iguais. — `app/src/androidTest/java/br/com/diecastcollector/feature/transfer/BackupScreenTest.kt` (depende de T640)
  **Aceite**: casos existentes de resumo/confirmação preservados; asserção nova falha se o botão de dispensar voltar.
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.transfer.BackupScreenTest`.
  **Janela**: C, E, F.

- [X] T642 [US3] Criar teste dos helpers de cache (arquivo recente preservado, arquivo antigo removido, remoção idempotente, temporário apagado após restauração) e estender o teste do worker para conferir o cache vazio. — `app/src/test/java/br/com/diecastcollector/feature/transfer/RestoreCacheTest.kt` e `app/src/androidTest/java/br/com/diecastcollector/feature/transfer/TransferWorkerTest.kt` (depende de T636, T637)
  **Aceite**: cobre SC-609 nos quatro caminhos (inspeção falha, restauração ok, restauração falha, dispensar) e o órfão antigo; nenhum arquivo recente apagado.
  **Teste**: `./gradlew :app:testDebugUnitTest --tests '*RestoreCacheTest*'` e o comando de `TransferWorkerTest`.
  **Janela**: não se aplica.

**Checkpoint**: US3 entregue — cache limpo e mesclagem sem estado velho.

---

## Phase 6: US4 (P2) — Insets de diálogos sem tocar na janela hospedeira

**Goal**: rodapé alcançável em qualquer navegação/tamanho/tema, sem alterar os insets da tela que abriu o diálogo.

**Independent Test**: abrir/fechar o diálogo em gestos e três botões e comparar o padding da tela hospedeira; verificar rodapé e ações em 360/700/1.000 dp, claro e escuro, fonte 200%.

- [X] T643 [US4] Reescrever `dialogInsetsPadding` como extensão `Modifier.dialogInsetsPadding()`: fonte 1 = `WindowInsets.safeDrawing` da janela do diálogo; fonte 2 = leitura passiva de `ViewCompat.getRootWindowInsets(view)` repetida uma vez após o primeiro frame; fonte 3 = `currentWindowMetrics` (API ≥ 30); por lado, o maior valor; remover `findActivity`, listener na Activity, `requestApplyInsets`, `onDispose` e `navigationBarHeightPx`/`getIdentifier`. — `app/src/main/java/br/com/diecastcollector/ui/components/DialogInsets.kt`
  **Aceite**: nenhuma referência ao `decorView` da Activity; nenhuma chamada a `resources.getIdentifier`; `minSdk 26` compilando; sem fallback por dimensão de recurso; `WindowInsets` aplicado uma única vez.
  **Teste**: T645 e T646.
  **Janela**: C, M, E, F, P.

- [X] T644 [US4] Atualizar os dois pontos de uso para a extensão: `Modifier.dialogInsetsPadding()` em vez de `.then(dialogInsetsPadding())`. — `app/src/main/java/br/com/diecastcollector/ui/components/MediaDialogScaffold.kt` e `app/src/main/java/br/com/diecastcollector/feature/photoeditor/PhotoEditorScreen.kt` (depende de T643)
  **Aceite**: nenhum outro uso do nome antigo; nenhum parâmetro de layout alterado; editor e visualizador mantêm conteúdo e botão fechar.
  **Teste**: `./gradlew :app:assembleDebug` + T645.
  **Janela**: C, E.

- [X] T645 [US4] Criar teste instrumentado do diálogo: abrir/fechar em gestos e três botões conferindo padding da hospedeira antes/depois; rodapé e fechar tocáveis; janela compacta e expandida (360/1.000 dp), retrato e paisagem, claro e escuro, fonte 200%. — `app/src/androidTest/java/br/com/diecastcollector/ui/components/DialogInsetsResponsiveTest.kt` (depende de T644)
  **Aceite**: cobre SC-611; nenhuma asserção baseada em altura fixa; teste falha se o listener da Activity for instalado/removido (verificação por comportamento da hospedeira).
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ui.components.DialogInsetsResponsiveTest`.
  **Janela**: C, E, F, P.

- [X] T646 [US4] Rodar o Lint e registrar que `InternalInsetResource`, `DiscouragedApi` e `ModifierFactoryExtensionFunction` não aparecem mais em `DialogInsets`, sem avisos novos nos arquivos alterados. — `docs/validacao.md`
  **Aceite**: relatório comparado ao baseline do T601; somente remoções nesses três avisos; nenhum `HardcodedText`.
  **Teste**: `./gradlew :app:lintDebug`.
  **Janela**: não se aplica.

**Checkpoint**: US4 entregue — diálogo adaptável sem efeito colateral na Activity.

---

## Phase 7: US5 (P3) — Busca reativa a fotos

**Goal**: busca aberta reflete foto adicionada, removida ou trocada sem ação do usuário.

**Independent Test**: com a busca aberta, trocar/remover a foto principal por outra tela e ver o cartão atualizado; repetir com duas buscas abertas.

- [X] T647 [US5] Incluir `PhotoEntity::class` em `observedEntities` de `observeResults`, sem tocar na query, na projeção ou no repositório. — `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/SearchDao.kt`
  **Aceite**: lista passa a ter 13 entidades; nenhuma consulta nova; filtros e ordenação inalterados; nenhum índice novo.
  **Teste**: T648 e T649.
  **Janela**: não se aplica.

- [X] T648 [US5] Criar teste de reatividade do DAO: coletar `observeResults`, inserir foto, trocar `is_primary`/caminho, remover e verificar nova emissão com `primary_photo_path` correto e conjunto de resultados igual. — `core/data/src/test/kotlin/br/com/diecastcollector/data/db/SearchDaoPhotoReactivityTest.kt` (depende de T647)
  **Aceite**: cada evento produz nova emissão; nenhuma emissão espúria ao mudar outra tabela; resultado/filtros preservados.
  **Teste**: `./gradlew :core:data:testDebugUnitTest --tests '*SearchDaoPhotoReactivityTest*'`.
  **Janela**: não se aplica.

- [X] T649 [US5] Verificar na interface: busca aberta atualiza o cartão ao trocar a foto principal em menos de 300 ms, cai para a próxima foto ao remover e atualiza as duas buscas em janela dividida. — `app/src/androidTest/java/br/com/diecastcollector/feature/search/SearchPhotoReactivityTest.kt` (depende de T647)
  **Aceite**: SC-612 coberto; nenhum recarregamento manual; latência medida com espera até a condição e limite explícito.
  **Teste**: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.search.SearchPhotoReactivityTest`.
  **Janela**: C, E.

**Checkpoint**: US5 entregue — busca sempre com a foto atual.

---

## Phase 8: Polish e transversal

**Propósito**: documentação, regressão completa, Lint e evidências — sem comportamento novo.

- [X] T650 [P] Atualizar o contrato de formato da spec 001: E009 e E010, regras de criação automática (localização por profundidade, coleção, série, marca, veículo real, cor secundária), aquisição parcial e vínculo de coleção. — `specs/001-diecast-collector/contracts/import-format.md`
  **Aceite**: tabela de códigos inclui E009/E010; colunas descrevem o destino persistido; nenhuma regra existente contradita; documento aponta para o contrato de persistência desta feature.
  **Teste**: revisão textual + `grep` dos códigos; sem comando de build.
  **Janela**: não se aplica.

- [X] T651 [P] Atualizar a documentação de usuário: o que a importação grava, a exigência de data de aquisição quando há valores, o formato de veículo real, o que acontece ao mesclar backup e que a busca reflete a foto atual. — `docs/manual/MANUAL_USUARIO_COMPLETO.md` e `specs/002-manual-usuario/inventario.md`
  **Aceite**: linguagem de colecionador em pt-BR; nenhuma promessa de importação idempotente sem `codigo_interno`; seção de backup explica o reinício após mesclar; nenhuma captura nova obrigatória.
  **Teste**: revisão textual; `grep` dos termos “E009”, “data de aquisição”, “mesclar”.
  **Janela**: não se aplica.

- [X] T652 Rodar a regressão completa e a preservação: suíte de unidade de todos os módulos, instrumentados afetados e `:app:lintDebug`; comparar com o baseline do T601; conferir por `git diff --stat` que não houve mudança em `core/data/schemas`, `AppDatabase.kt`, migrações, `AndroidManifest.xml`, `applicationId`, `app_name` ou dependências, registrando o resultado. — `docs/validacao.md` (depende de T601–T651)
  **Aceite**: 0 falhas novas; nenhum teste removido/ignorado/afrouxado (V.4); avisos de Lint apenas iguais ou menores que o baseline; diff de preservação vazio nos arquivos citados; `ImportScaleTest` e testes de backup/busca verdes.
  **Teste**: `./gradlew testDebugUnitTest`, `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=br.com.diecastcollector.feature.transfer`, `./gradlew :app:lintDebug`, `git diff --stat`.
  **Janela**: C, E, F (evidência de regressão visual).

- [X] T653 Registrar as evidências no formato do [`quickstart.md`](./quickstart.md): comando, data, saída resumida e limitações (por exemplo, teste instrumentado não executado por falta de dispositivo). — `docs/validacao.md` (depende de T652)
  **Aceite**: cada SC-601–SC-615 tem evidência ou limitação declarada explicitamente; nenhum SC marcado como verificado sem comando/saída; capturas por classe de janela e tema anexadas quando houver interface.
  **Teste**: revisão da matriz de evidências do quickstart contra a saída arquivada.
  **Janela**: não se aplica.

---

## Dependências

```text
T601 (baseline)
  ├── T602 (strings) ──────────────────────────┐
  └── T603 ─ T604 ─ T605                       │
              │                                │
              ├── T606 ─┐                      │
              └── T607 ─┴── T608 ─ T609        │
                              │                │
US1: T610 ─ T611              │                │
     T612 ─ T613 ─ T614 ─ T615 ─ T616 ─ T617 ─┤
                                             │
     T617 ─ T618, T619, T620 ─ T621 ◄────────┘ (T621 usa T602)
     T617 ─ T622 ─ T623
     T617 ─ T624, T625

US2 (independente de US1): T626 ─ T629 ─ T631
                            T627 ─ T628
                            T627 ─ T633 ─ T634
                            T626 ─ T630 ─ T632

US3 (independente): T635 ─ T636 ─ T642
                    T635 ─ T637 ─ T642
                    T638 ─ T639
                    T602 ─ T640 ─ T641

US4 (independente): T643 ─ T644 ─ T645 ─ T646

US5 (independente): T647 ─ T648, T649

Tudo ─ T650, T651 ─ T652 ─ T653
```

**Ordem mínima**: T601 → (T603–T609) → US1 → regressão. US2–US5 podem começar em paralelo a US1 por desenvolvedores diferentes, pois não compartilham arquivos de produção com a importação.

## Oportunidades de paralelismo

| Conjunto | Tarefas | Condição |
|---|---|---|
| Base de dados sem importação | T606, T607 | Arquivos de DAO diferentes (T602/T603/T604 podem rodar junto) |
| Imagens | T626 + T627 + T628 | Helper, política e teste em arquivos diferentes |
| Provedores ML Kit | T633 (barcode e texto no mesmo passo) + T634 | Só depois de T627 |
| Backup e diálogos | US3 e US4 inteiras | Não tocam os mesmos arquivos |
| Busca | T647 + T648 + T649 | DAO e testes isolados do restante |
| Documentação | T650 + T651 | Arquivos diferentes |

## Estratégia de entrega (MVP)

- **MVP 1 (P1, recomendado)**: US1 + US2 — os dois defeitos que perdem dado e travam a tela. Entrega com importação completa e imagens seguras; US3–US5 ficam para o incremento seguinte.
- **Incremento 2**: US3 (backup) — independente do MVP, pode entrar antes ou depois de US2 se houver prioridade operacional.
- **Incremento 3**: US4 e US5 — correções menores, mas com verificação de janela e Lint obrigatória.
- Nenhum incremento altera esquema, backup, `applicationId` ou dependências; todos podem ser revertidos individualmente (plan §Rollback).

## Validação de formato

- Todas as tarefas começam com `- [ ] T6xx`.
- `[P]` usado somente em tarefas de arquivos distintos e sem dependência pendente.
- `[US1]`–`[US5]` somente nas fases 3–7; fases 1, 2 e 8 sem rótulo.
- Toda descrição cita caminho de arquivo (produção, teste ou documento).
- Toda tarefa tem **Aceite**, **Teste** e **Janela**.
