# Implementation Plan: Estabilizar fluxos críticos de importação, imagem, backup e busca

**Branch**: `008-estabilizar-fluxos-criticos` | **Date**: 2026-11-29 | **Spec**: [`spec.md`](./spec.md)

**Input**: especificação `008-estabilizar-fluxos-criticos` (Draft aprovado para planejamento) e Constituição v1.3.0.

> **Natureza desta fase**: planejamento. Nenhum arquivo de produção foi alterado. As tarefas detalhadas virão em `tasks.md`; este documento fixa abordagem, arquivos, ordem e critérios de verificação.

## Summary

Cinco defeitos independentes, todos verificados no código, com uma raiz comum: **trabalho aceito e validado que não chega ao destino**. A importação valida 30 colunas e grava 7 campos; a captura lê arquivos na thread de interface; o ML Kit decodifica imagens inteiras; a restauração deixa pacotes no cache e escreve no banco fora da observação do Room; o diálogo de tela cheia mexe na janela da Activity; a busca não observa a tabela de fotos.

A abordagem é de **correção localizada**, sem esquema novo e sem dependência nova:

1. **Importação**: completar `CsvImportService.apply` com aquisição, localização hierárquica, série, coleção, marca, veículo real e cores secundárias, resolvidas por um índice de catálogo em memória (`ImportCatalogIndex`) construído por uma consulta por tabela. Novas regras de borda (E009 aquisição sem data, E010 veículo real incompleto) entram no pipeline. Série e cores secundárias passam a alimentar o fingerprint.
2. **Imagens**: leitura de URI em `Dispatchers.IO` com estado de carregamento e erro, no idioma já usado por `PhotoEditDialog` (`LaunchedEffect` + `withContext`); decodificação para ML Kit com amostragem de potência de 2 até 1.280 px e `recycle()` em `finally`.
3. **Backup**: temporários `backup-restore-*` apagados no fim da restauração, ao dispensar e por varredura de órfãos; MERGE mantém **somente** reiniciar e atualiza a observação do Room ao final.
4. **Diálogos**: `dialogInsetsPadding` vira extensão de `Modifier` que lê apenas a janela do diálogo e `WindowMetrics`, sem listener na Activity e sem `getIdentifier`.
5. **Busca**: `PhotoEntity` nas entidades observadas.

## Revisão da spec registrada nesta fase (G2/G3)

A spec foi revisada em um ponto, sem mudar a ação oferecida ao usuário: **FR-632 e a justificativa de D-09** passam a exigir que as consultas reativas já abertas reflitam o estado mesclado **antes** de o resultado ser exibido, e não apenas depois do reinício. Motivo: o pedido original pedia "consistência imediata da camada de observação do Room"; manter só o reinício deixaria uma janela em que sair da tela mostraria dados antigos. A ação oferecida continua sendo apenas **Reiniciar app** (D-09 preservada). A pesquisa (§12 de `research.md`) mostra que os gatilhos do Room são SQL e registram a escrita da conexão paralela, permitindo cumprir o requisito com API pública.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies atuais**: Compose BOM `2025.01.00`, Activity Compose, Navigation Compose, Hilt 2.53.1, Room 2.6.1, WorkManager 2.10.0, ML Kit Barcode/Text on-device, Coil

**Nova dependência**: **nenhuma** (R.4, R.5). A atualização da observação usa Room já presente; o teste de reatividade usa Room in-memory/Turbine já configurados em `core:data`

**Storage**: Room **v4**, **nenhuma migração**. Escrita em `manufacturer`, `brand`, `real_vehicle`, `car_model`, `series`, `collection`, `collection_item`, `color`, `variant`, `variant_secondary_color`, `exemplar`, `location`, `acquisition`, `history_entry`. Nenhuma coluna, índice ou tabela nova

**Testing**: JUnit4 + Robolectric em `:core:data` (`Room.inMemoryDatabaseBuilder`, `AppDatabase.CALLBACK`), JVM puro para o cálculo de amostragem e fingerprints, Compose UI Test/Espresso em `app/src/androidTest` com `DiecastTestRunner`, `WindowSizeRule`/`DeviceWindow` para classes de janela, Lint `:app:lintDebug`

**Target Platform**: Android `minSdk 26`, `targetSdk 36`; celular, tablet e dobrável; retrato e paisagem

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`, `benchmark`)

**Performance Goals**: importar 10.000 linhas sem consulta por linha e dentro do limite atual (`ImportScaleTest` < 10 s para pré-visualização); ML Kit com pico de bitmap ≤ 1.280 px; busca reflete foto em < 300 ms; nenhum bloqueio de thread principal na leitura de imagem

**Constraints**: offline total (VI.10); pt-BR (IV.1); sem mudança de esquema, backup, `applicationId`, `app_name` ou dependência (FR-643/FR-644); suíte existente verde sem afrouxar testes (V.4); Lint sem avisos novos (NFR-606); classes de janela compacta/média/expandida nos diálogos (VII.2, VII.14)

**Scale/Scope**: 48 requisitos funcionais, 9 NFRs, 15 critérios; **26 arquivos de produção** tocados — 13 em `core:data` (importação, DAOs, reconhecimento, backup) e 13 em `app` (mídia, captura, scanner, transferência — inclusive `TransferOutput` e `TransferIo` —, diálogos e `res/values/strings.xml`) —, dos quais **4 são novos** (`ImportCatalogIndex`, `ImportValueParsers`, `BitmapSampling`, `ImageUriReader`); **~12 arquivos de teste** novos/estendidos; 2 contratos e 3 documentos de usuário. `core:domain` **não** muda

## Constitution Check

*GATE: passa antes da Fase 0 e é revalidado após o desenho.*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| I.6 (sem perda silenciosa) | Toda coluna aceita é gravada ou a linha é rejeitada com motivo; E009/E010 explícitos | PASSA |
| I.7 (arquivamento) | Entidade homônima arquivada não é reutilizada nem reativada; cria-se nova ativa | PASSA |
| I.8 (trilha auditável) | `AuditLogWriter.recordAll` na mesma transação, `source = "import"`, incluindo divergência de marca/número de coleção | PASSA |
| I.9 (desconhecido é `NULL`) | Campos vazios não viram zero/texto; aquisição parcial é rejeitada, não completada com valor inventado | PASSA |
| I.10/I.12 (migração, escrita concorrente) | Nenhuma migração; fingerprint único preservado; exemplar importado nasce `row_version = 0` | PASSA |
| II.2 (regra fora da UI) | Resolução e gravação no serviço de dados; telas só exibem estimativa/resultado | PASSA |
| II.4 (SQL parametrizado) | Consultas por `@Query` com binding; nenhuma concatenação de entrada | PASSA |
| II.5 (sem duplicação) | Um resolvedor de catálogo para as duas fases (estimativa e aplicação); leitura de imagem em um helper; insets em uma extensão | PASSA |
| II.6 (testável sem UI) | Fingerprint, conversão de centavos, amostragem e resolvedor testados em JVM/Robolectric | PASSA |
| IV.4/IV.6 (feedback, acessibilidade) | Estados de carregamento e erro em pt-BR; alvos ≥ 48 dp; rótulos semânticos; fonte 200% | PASSA |
| V.1/V.2/V.4/V.10 (verificação) | Testes de dados, instrumentados e de janela; nenhum teste afrouxado; regressão completa | PASSA |
| VI.10/R.11 (offline, on-device) | Tudo local; ML Kit já embutido | PASSA |
| VII.2/VII.8/VII.10/VII.14 (janelas, insets, contraste, regressão) | Contrato de insets por classe de janela; verificação em gestos/três botões e temas | PASSA |
| R.6/R.8/R.12/R.13 (backup, SQLite, thread, memória) | Restauração testada e sem resíduo; nenhuma migração; I/O fora da main; limite de bitmap | PASSA |
| R.4/R.5 (dependência e decisão registrada) | Nenhuma dependência nova; decisões D-02/D-09 e pesquisa §10/§12 registradas | PASSA |

Sem violações a justificar em *Complexity Tracking*.

## Project Structure

### Documentação (esta feature)

```text
specs/008-estabilizar-fluxos-criticos/
├── spec.md              # requisitos (5 histórias, FR-601…FR-648)
├── plan.md              # este documento
├── research.md          # Fase 0: achados no código e alternativas
├── data-model.md        # Fase 1: entidades, invariantes, ciclos de vida
├── quickstart.md        # Fase 1: roteiro de verificação dos SC
├── contracts/
│   ├── import-persistence-contract.md  # 30 colunas → destino, E009/E010, garantias
│   └── ui-behavior-contract.md         # mídia, insets, backup, busca, strings
├── checklists/
│   └── requirements.md  # validação de qualidade da spec
└── tasks.md             # Fase 2 (/speckit-tasks — não criado aqui)
```

### Código (estrutura existente)

```text
core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/
├── CsvImportPipeline.kt        # +E009/E010, +parsers compartilhados; ImportPreview.creationEstimate
├── CsvImportService.kt         # aplicação completa (aquisição, localização, série, coleção, marca,
│                               # veículo real, cores), contagens e auditoria
├── ImportCatalogIndex.kt       # NOVO: snapshot + resolução por chave natural (estimar e aplicar)
├── ImportValueParsers.kt       # NOVO: data (ISO/dd/MM/aaaa) e centavos (BigDecimal HALF_UP)
├── ImportErrorReport.kt        # +INCOMPLETE_ACQUISITION(E009), +INCOMPLETE_REAL_VEHICLE(E010)
└── CsvReader.kt / XlsxReader.kt # inalterados

core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/
├── CatalogDao.kt               # +snapshots de marca/série; nenhuma assinatura existente muda
├── CollectionsDao.kt           # +snapshot de coleções e item por variante (já existe)
└── InventoryDao.kt             # +snapshot de localizações; aquisição já tem insert

core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/SearchDao.kt
└── observedEntities += PhotoEntity::class

core/data/src/main/kotlin/br/com/diecastcollector/data/recognition/
├── BitmapSampling.kt           # NOVO: decodeBounds, calculateInSampleSize, decode+recycle
├── MlKitBarcodeProvider.kt     # usa BitmapSampling com finally
└── MlKitTextProvider.kt        # idem

core/data/src/main/kotlin/br/com/diecastcollector/data/storage/
└── FileBackupService.kt        # merge: atualização da observação ao final (sem mudar formato)

app/src/main/java/br/com/diecastcollector/feature/media/ImageUriReader.kt   # NOVO: leitura em IO
app/src/main/java/br/com/diecastcollector/feature/catalog/PhotoCapture.kt    # leitura assíncrona + estado
app/src/main/java/br/com/diecastcollector/feature/recognition/BarcodeScanScreen.kt # idem
app/src/main/java/br/com/diecastcollector/feature/transfer/TransferWorker.kt # limpeza + varredura
app/src/main/java/br/com/diecastcollector/feature/transfer/BackupViewModel.kt# apaga temporário ao dispensar
app/src/main/java/br/com/diecastcollector/feature/transfer/BackupScreen.kt   # mesclagem só reinicia
app/src/main/java/br/com/diecastcollector/feature/transfer/TransferOutput.kt  # novas contagens no Data
app/src/main/java/br/com/diecastcollector/feature/transfer/TransferIo.kt      # limpeza/varredura do cache de restauração
app/src/main/java/br/com/diecastcollector/feature/transfer/ImportScreen.kt   # +estimativa de criação
app/src/main/java/br/com/diecastcollector/ui/components/DialogInsets.kt      # reescrito (extensão)
app/src/main/java/br/com/diecastcollector/ui/components/MediaDialogScaffold.kt# call site da extensão
app/src/main/java/br/com/diecastcollector/feature/photoeditor/PhotoEditorScreen.kt # call site
app/src/main/res/values/strings.xml                                          # 5 strings novas/ajustadas

core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/         # estendidos/novos
core/data/src/test/kotlin/br/com/diecastcollector/data/recognition/          # amostragem (JVM)
core/data/src/test/kotlin/br/com/diecastcollector/data/db/                   # reatividade da busca
core/data/src/test/kotlin/br/com/diecastcollector/data/storage/              # merge reativo
app/src/androidTest/java/br/com/diecastcollector/feature/                    # captura, diálogo, backup
```

**Structure Decision**: mantém a arquitetura atual (II.1–II.4, VII.13). Nada muda de módulo nem de camada. Os três arquivos novos de `core:data` são coesão da importação/reconhecimento, não novos módulos; o novo arquivo em `app/feature/media` evita que a tela de reconhecimento dependa da tela de catálogo só para ler bytes.

## Estratégia técnica

### 1. Importação — pipeline e valores

`CsvImportPipeline` passa a:

- usar `ImportValueParsers.parseDate` (ISO estrito e `dd/MM/uuuu` estrito) para validar e normalizar — a mesma função que o serviço usa para gravar, evitando divergência de aceitação;
- validar **E009**: se `data_aquisicao` está vazia e qualquer um de `preco`, `frete`, `desconto`, `loja`, `vendedor`, `moeda` está preenchido → problema ancorado em `data_aquisicao`;
- validar **E010**: `veiculo_real` com menos de duas palavras, ou `ano_veiculo_real` preenchido sem `veiculo_real` → problema ancorado em `veiculo_real`;
- manter todas as regras existentes (`E001`–`E008`), inclusive a hierarquia de localização;
- expor `ImportPreview.creationEstimate` (default `EMPTY`), preenchido fora do pipeline.

`ImportValueParsers` (novo, `core:data/importexport`):

```kotlin
internal object ImportValueParsers {
    fun parseDate(raw: String): LocalDate?          // ISO ou dd/MM/uuuu, estrito
    fun toCents(raw: String): Long?                 // BigDecimal, 2 casas, HALF_UP
    fun splitSecondaryColors(raw: String?): List<String>
    fun splitHierarchy(raw: String?): List<String>  // níveis aparados, sem vazios internos
}
```

### 2. Importação — resolução de catálogo

`ImportCatalogIndex` (novo):

```kotlin
internal class ImportCatalogIndex private constructor(
    private val entries: MutableMap<Key, String>,   // Key = tipo + proprietário/pai + nome normalizado
) {
    fun manufacturerId(name: String, create: (String) -> String): String
    fun brandId(manufacturerId: String, name: String, create: () -> String): String
    fun realVehicleId(make: String, model: String, year: Int?, create: () -> String): String
    fun seriesId(manufacturerId: String, name: String, create: () -> String): String
    fun collectionId(parentId: String?, manufacturerId: String, name: String, create: () -> String): String
    fun locationId(parentId: String?, name: String, depth: Int, create: () -> String): String
    fun colorId(name: String, create: () -> String): String

    companion object {
        suspend fun load(database: AppDatabase, colorsOnly: Boolean = false): ImportCatalogIndex
        fun emptyForPreview(): ImportCatalogIndex
    }
}
```

- `load` faz **uma** consulta por tabela (`manufacturer`, `brand`, `series`, `collection`, `location`, `real_vehicle`, `color`) filtrando `archived_at IS NULL` (exceto cor/veículo real, que não arquivam).
- Para estimativa, os `create` devolvem ids sintéticos `preview:<tipo>:<chave>`; para aplicação, inserem de verdade e devolvem o UUID.
- Fabricante e cor continuam usando `findByName` quando não estão no índice? **Não**: para consistência entre estimativa e aplicação, ambos passam pelo índice (o snapshot já os contém). O comportamento de reaproveitamento é o mesmo; `findByName` permanece intocado para o restante do app.
- As leituras de snapshot são métodos `suspend` novos nos DAOs existentes (`CatalogDao`, `CollectionsDao`, `InventoryDao`), sem alterar assinaturas atuais.

### 3. Importação — aplicação por linha

Ordem dentro do `for (row in preview.rows)` (já dentro de `database.withTransaction`):

1. fabricante → 2. marca (cria e preenche `brand_id` do modelo quando nulo) → 3. veículo real (E010 já barrado no pipeline; `ano_veiculo_real` no `year`) → 4. modelo (identidade existente; completa `brand_id`, `real_vehicle_id`, `body_type`, `material` quando nulos, com `carModelDao().update` e auditoria) → 5. série → 6. cor principal → 7. cores secundárias (cria/usa e monta lista de ids) → 8. coleção (hierarquia e id do nível mais profundo) → 9. `fingerprint` com `seriesId` e `secondaryColorIds` → 10. variante (usa existente ou cria; completa `collection_number`/`packaging_type` quando nulos; insere apenas as cores secundárias ausentes via `findColorIds`) → 11. localização (hierarquia, tipos por profundidade) → 12. exemplar (com `location_id`) → 13. aquisição (se `parseDate` presente em linha já validada) → 14. item de coleção (`findByVariant` antes de inserir) → 15. entradas de auditoria acumuladas.

Regras de contagem: `createdColors` inclui cores secundárias; novos contadores para série, coleção, marca, veículo real, localização e aquisição.

Auditoria: por exemplar, uma entrada `"exemplar"`/`"created"` e entradas dos valores relevantes (preço, condição, localização, vínculo de variante, série, coleção); divergências de marca/número de coleção entram como `"model"`/`"brand"` e `"variant"`/`"collection_number"` com valor antigo e novo. `AuditLogWriter.recordAll` é chamado **dentro** da transação.

Sem movimentação: `MovementEntity` não é criada (D-11).

### 4. Importação — pré-visualização

`CsvImportService.preview(text)`:

1. lê códigos existentes (como hoje);
2. roda `CsvImportPipeline.preview`;
3. carrega `ImportCatalogIndex`;
4. simula linha a linha **sem gravar**, com ids sintéticos, contando entidades e variantes;
5. devolve `preview.copy(creationEstimate = …)`.

`ImportScreen.PreviewCard` ganha duas linhas de texto (`import_preview_creations` e `import_preview_creations_aux`) e mantém o restante. `ImportApplyResult` ganha os contadores (com default `0`, para não quebrar construtores existentes), e `TransferOutput.imported`/`readImported` passam a transportá-los pelo `Data` do WorkManager, de modo que o resultado exibido após a importação não perca os números novos. `TransferOutputTest` é estendido para cobrir as contagens.

### 5. Importação — testes

| Teste | Cobre |
|---|---|
| `CsvImportServiceTest` (estendido) | 30 colunas ponta a ponta; aquisição (data/centavos/moeda/loja/vendedor, data sem preço, preço sem data rejeitado); localização hierárquica com reuso e tipos; série/coleção/marca/veículo real/cores; reimportação idempotente; atomicidade com falha forçada |
| `CsvImportContractTest` (estendido) | E009, E010, arredondamento de centavos, deduplicação de cores, hierarquias inválidas mantêm E006/E007 |
| `ImportScaleTest` (estendido) | 900 linhas válidas com entidades auxiliares; tempo e ausência de N+1 |
| Novo `ImportCatalogIndexTest` | Chaves normalizadas, homônima arquivada ignorada, reuso entre linhas do mesmo lote |
| `SearchIndexTest` (estendido) | Após lote, índice tem série/coleção/veículo real/fabricante corretos |
| `TransferOutputTest` (estendido, `app/src/test`) | Contagens novas preservadas na ida e volta pelo `Data` do WorkManager |

### 6. Captura e leitura de imagem

`app/.../feature/media/ImageUriReader.kt`:

```kotlin
internal suspend fun readImageBytes(
    resolver: ContentResolver,
    uri: Uri,
): ByteArray = withContext(Dispatchers.IO) { … }   // falha de leitura = exceção tipada local
```

`PhotoCaptureActions`:

- `var pendingUri: Uri?`, `var reading by remember`, `var readFailure by remember`;
- callbacks de galeria/câmera apenas guardam `pendingUri` e `reading = true`;
- `LaunchedEffect(pendingUri)` lê em IO; sucesso → `pending = PendingCapture(bytes, fromCamera)`; falha → `readFailure = true`, `reading = false`;
- enquanto `reading`, os dois botões ficam desabilitados e uma linha com `CircularProgressIndicator` + `media_reading_image` aparece (dentro do mesmo `BoxWithConstraints`, sem quebrar o empilhamento em 360 dp/fonte 200%);
- falha → `AlertDialog` com `media_read_error` e ação de fechar;
- câmera: `tempCameraFile` continua sendo apagado no callback e também após a leitura/erro.

`BarcodeScanScreen`:

- `var pendingUri` no composable; callbacks guardam o URI;
- `LaunchedEffect(pendingUri)` lê e chama `viewModel.onImageCaptured(bytes)`; falha → `viewModel` recebe erro de leitura? Não: a mensagem é local (`media_read_error`) para não misturar com falha de reconhecimento;
- `state.busy` continua cobrindo o reconhecimento; o indicador local cobre apenas a leitura.

### 7. ML Kit

`core/data/.../recognition/BitmapSampling.kt`:

```kotlin
internal object BitmapSampling {
    const val MAX_DIMENSION = 1_280
    fun calculateInSampleSize(outWidth: Int, outHeight: Int, maxDimension: Int = MAX_DIMENSION): Int
    fun decode(bytes: ByteArray, maxDimension: Int = MAX_DIMENSION): Bitmap?   // bounds + inSampleSize
}
```

- `calculateInSampleSize`: fator 1; dobra enquanto `maiorLado / fator > maxDimension`.
- `decode`: `inJustDecodeBounds` → sem `outWidth`/`outHeight` válidos devolve `null`; senão decodifica com o fator.
- Provedores: `val bitmap = BitmapSampling.decode(bytes) ?: throw DomainError.RecognitionUnavailable`, `try { …Tasks.await… } finally { bitmap.recycle() }`. O `InputImage` é criado e consumido dentro do `try`; nada mantém referência depois.

### 8. Backup

`TransferWorker`:

- `restore()`: `try { summary = backupService.restore(...) } finally { file.delete() }` — apaga também quando `restore` lança;
- `inspect()`: antes de `copyUriToCache`, `sweepRestoreCache(applicationContext)`; após `backupService.inspect(copy)` falhar, apaga a cópia antes de propagar;
- `sweepRestoreCache`: lista `cacheDir` por prefixo `backup-restore-`, remove `lastModified < now - 24h`; ignora falhas de remoção (arquivo em uso), sem mascarar erro da operação principal.

`BackupViewModel.dismissPending()`: guarda o `File` do `pending`, limpa o estado e apaga em `viewModelScope.launch(Dispatchers.IO)`; `delete()` é idempotente.

`FileBackupService.merge`: ao final, depois do commit e do cálculo do resumo, `database.invalidationTracker.refreshVersionsAsync()`. KDoc explica por que: os gatilhos do Room são SQL e registram a escrita da conexão paralela; sem o refresh, os `Flow`s só acordariam na próxima transação do Room. Se a chamada não compilar na versão 2.6.1, a implementação MUST fechar o banco e adaptar `BackupServiceTest` (reabrir), como registrado no contrato de UI.

`BackupScreen`: cartão `merged` perde o `TextButton` de dispensar; mantém apenas **Reiniciar app** com `backup_merged_body` ajustado.

### 9. Diálogos — insets

`DialogInsets.kt` reescrito:

```kotlin
@Composable
internal fun Modifier.dialogInsetsPadding(): Modifier {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val composeInsets = WindowInsets.safeDrawing.asPaddingValues()
    var rootInsets by remember(view) { mutableStateOf(IntArray(4)) }
    val metricsInsets = remember(view) { systemBarInsetsFromWindowMetrics(view.context) }

    LaunchedEffect(view) {
        withFrameNanos { }                          // após o primeiro frame, sem listener
        rootInsets = rootWindowInsetsOf(view)
    }

    fun sidePx(index: Int): Int = maxOf(composePx(index), rootInsets[index], metricsInsets[index])
    return Modifier.padding(...)                     // start/top/end/bottom por sidePx
}
```

- removidos: `findActivity`, `setOnApplyWindowInsetsListener`, `requestApplyInsets`, `onDispose`, `navigationBarHeightPx`, `getIdentifier`;
- `rootWindowInsetsOf(view)` = `ViewCompat.getRootWindowInsets(view)?.getInsets(systemBars | displayCutout)` convertido em `IntArray`; leitura única, passiva;
- call sites: `MediaDialogScaffold` e `PhotoEditorScreen` passam de `.then(dialogInsetsPadding())` para `.dialogInsetsPadding()`;
- sem fallback inventado: se as três fontes derem zero na base, nada é adicionado.

### 10. Busca

`SearchDao.observeResults` recebe `PhotoEntity::class` na lista `observedEntities`. Nenhuma mudança de query, projection ou repositório.

### 11. Strings

Cinco entradas em `res/values/strings.xml`, conforme `contracts/ui-behavior-contract.md` §7. Nenhum texto existente é removido; `backup_merged_body` é ajustado.

## Ordem de implementação

1. **Fundação de valores e códigos**: `ImportValueParsers`, `E009`/`E010`, testes puros do pipeline. (Sem risco de regressão em dados.)
2. **Snapshot e resolvedor**: leituras de snapshot nos DAOs, `ImportCatalogIndex`, testes do índice.
3. **Aplicação**: aquisição → localização → série/coleção/marca/veículo real/cores → fingerprint → auditoria; contadores. Testes de serviço e contrato.
4. **Pré-visualização**: estimativa, `ImportScreen` e strings; teste de paridade estimativa × aplicação.
5. **Imagens**: `ImageUriReader`, `PhotoCapture`, `BarcodeScanScreen`, strings, testes instrumentados e de thread.
6. **ML Kit**: `BitmapSampling`, provedores, teste JVM do fator e instrumentado de 12 MP.
7. **Backup**: limpeza no worker/ViewModel, varredura, refresh do MERGE, tela e testes.
8. **Diálogos**: reescrita de `DialogInsets`, call sites, testes de janela/tema e Lint.
9. **Busca**: `PhotoEntity` e teste de reatividade.
10. **Documentação e evidências**: contrato de formato da 001, manual, inventário; suíte completa e registro de medições.

Cada passo termina com o teste que o cobre verde antes do próximo; passos 5–9 são independentes entre si e podem mudar de ordem sem afetar o resultado.

## Testes planejados e comandos

**Unidade/dados (`:core:data`)**

```bash
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.importexport.*"
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.db.SearchDaoPhotoReactivityTest"
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.storage.BackupServiceTest"
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.recognition.BitmapSamplingTest"
```

**Interface/instrumentado (`:app`)**

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.PhotoCaptureTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.transfer.BackupScreenTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.recognition.BarcodeScanScreenTest
```

**Lint e suíte**

```bash
./gradlew :app:lintDebug
./gradlew testDebugUnitTest
```

**Novos testes, por critério**

| Critério | Teste |
|---|---|
| SC-601/SC-602 | `CsvImportServiceTest` (CSV e XLSX), `CsvImportContractTest` |
| SC-603 | `CsvImportServiceTest` (série/cores) + comparação de fingerprint existente |
| SC-604/SC-605 | `CsvImportServiceTest` (reimportação, falha forçada) |
| SC-606 | `ImportScaleTest` |
| SC-607 | `PhotoCaptureTest` (thread + carregamento), `BarcodeScanScreenTest` |
| SC-608 | `BitmapSamplingTest` (JVM) + `MlKitSamplingTest` (instrumentado, 12 MP, 100 iterações) |
| SC-609 | `TransferWorkerTest` (cache) + `BackupViewModelTest`/`BackupScreenTest` |
| SC-610 | `BackupServiceTest` (Flow reativo após MERGE) + `BackupScreenTest` |
| SC-611 | `DialogInsetsResponsiveTest` (gestos/três botões × claro/escuro × 360/700/1000 dp) |
| SC-612 | `SearchDaoPhotoReactivityTest` + `SearchScreenTest` (multijanela) |
| SC-613 | `git diff --stat` de esquema/migrações/manifesto/Gradle |
| SC-614 | suíte completa |
| SC-615 | `:app:lintDebug` + testes de janela |

## Riscos e mitigação

| Risco | Impacto | Mitigação |
|---|---|---|
| E009 rejeitar arquivos que antes importavam | Usuário vê erro novo | Rejeição explícita substitui perda; mensagem aponta a data; contrato e manual atualizados; fixtures existentes continuam válidas pelo código ancorado em `data_aquisicao` |
| Índice em memória divergir de `COLLATE NOCASE` em nomes não ASCII | Duplicata de entidade | Testes com nomes reais do domínio; regra documentada; reuso não cria duplicata dentro do lote |
| Custo do snapshot em catálogo grande | Pré-visualização lenta | Uma consulta por tabela, sem colunas de texto longo; `ImportScaleTest` mede; nenhuma consulta por linha |
| Refresh do MERGE não disponível na versão do Room | Contrato não cumprido | Verificação na primeira compilação; fallback explícito (fechar banco) e adaptação dos testes, registrado no contrato |
| Varredura de cache apagar restauração viva | Restauração falha | Critério de idade (24 h) + teste de arquivo recente preservado |
| Duração da leitura em IO abrir revisão após sair da tela | Revisão fantasma | `LaunchedEffect` cancela com a composição; teste de saída durante leitura |
| Amostragem reduzir leitura de código pequeno | Código não lido | Fator 1 abaixo do limite; teste comparando imagem pequena e grande |
| Inset ausente em API 26–29 | Rodapé sob a barra | Teste instrumentado em API antiga; sem dimensão inventada; `WindowInsets` da janela como fonte |
| Testes existentes de backup/busca mudarem de intenção | Perda de cobertura | Ajustes só de assinatura/estado esperado; asserções preservadas (V.4) |

## Rollback

Cada frente é independente e reversível por arquivo: importação (aplicação/pipeline), imagens (helper/provedores), backup (worker/ViewModel/serviço/tela), diálogos (`DialogInsets` + 2 call sites), busca (uma linha no DAO). Nenhuma delas exige migração de dados, então reverter código não deixa o banco em estado inválido. Dados importados pela versão nova continuam legíveis pela antiga (mesmas tabelas); a única diferença é que a versão antiga voltaria a descartar colunas na importação — motivo para não reverter a importação depois de usada em produção.

## ADRs

Nenhum ADR novo: não há tecnologia, dependência, esquema ou contrato externo novo. As decisões com alternativa relevante estão na spec (D-02 amostragem, D-03 aquisição, D-04 veículo real, D-09 mesclagem) e detalhadas em `research.md` (§10, §12).

## Complexity Tracking

Sem violações constitucionais; nada a justificar.

## Fase 2 (próximo passo)

`/speckit-tasks` deve produzir `tasks.md` com:

- tarefas por arquivo e por passo da §Ordem de implementação, cada uma com critério de aceite e teste associado;
- tarefas de teste separadas das de produção quando o teste for novo (ex.: `ImportCatalogIndexTest`, `SearchDaoPhotoReactivityTest`, `DialogInsetsResponsiveTest`);
- tarefas de documentação (`contracts/import-format.md` da 001, manual §importação/backup, inventário);
- dependências explícitas (passo 1 antes de 3; 2 antes de 3; 4 depende de 1–3; 5–9 independentes).
