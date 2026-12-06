# Tasks: Endurecer a importação de planilhas XLSX

**Input**: Design documents from `/specs/014-endurecer-importacao/`

**Prerequisites**: `plan.md`, `spec.md` (histórias US1–US4), `research.md` (R-01–R-12),
`data-model.md` (`XlsxLimits`, `FileFailure`), `contracts/xlsx-reader.md`,
`contracts/import-entry.md`, `contracts/import-format-amendment.md`, `quickstart.md`

**Tests**: incluídos — a spec 014 lista a suíte obrigatória em §Testes e verificação, e o Art. V.1/V.4
exige prova por teste sem afrouxar. Escrever o teste antes e confirmar que ele falha.

**Organização**: tarefas agrupadas por história de usuário para implementação e teste independentes.

## Format: `[ID] [P?] [Story] Descrição`

- **[P]**: pode rodar em paralelo (arquivo diferente, sem dependência de tarefa incompleta)
- **[Story]**: US1 texto decodificado uma vez · US2 recusa de DTD/entidade · US3 recusa de pacote
  "bomba" · US4 entender a recusa e escolher outro arquivo
- Caminhos completos em cada tarefa

## Path Conventions

Projeto Android multi-módulo: leitura em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/`,
testes JVM em `core/data/src/test/kotlin/.../importexport/`, borda Android em
`app/src/main/java/br/com/diecastcollector/feature/transfer/`, testes de `app` em
`app/src/test/java/br/com/diecastcollector/feature/transfer/` e instrumentados em
`app/src/androidTest/java/br/com/diecastcollector/`.

> **Ajuste ao plano, registrado aqui**: `CsvImportPipelineTest` não existe no repositório — os testes
> do pipeline são `CsvImportContractTest.kt` e `CsvImportEdgeCasesTest.kt`, que são estendidos.
> `app/src/androidTest/java/br/com/diecastcollector/MultiWindowTest.kt` já existe; estender em vez de
> criar uma classe homônima em `transfer/`.

> **Ajuste da análise de 2026-12-04**: T033–T039 cobrem lacunas de cobertura apontadas na análise
> spec↔plano↔tarefas (BOM, precedência, memória por número de entradas, atomicidade, rede/telemetria,
> offline e tamanho do APK) e ficam na fase da história que provam; a numeração fora de ordem é
> intencional. `CsvImportServiceTest.kt` da spec §Testes é estendido em T036.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: ponto de partida medido, para que NFR-1204/SC-1206 (≤ 10% de degradação) possam ser
provados depois da mudança.

- [X] T001 Registrar o baseline antes de qualquer código: rodar `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest` e anotar contagem/falhas pré-existentes; medir 3 vezes o tempo e o pico de memória da importação de uma planilha legítima de 10.000 linhas (fixture de `ImportScaleTest`) e registrar os números em `docs/validacao.md`, seção «Endurecer a importação XLSX (014) — baseline», com data, JDK, aparelho/API e comando

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: política de limites e o ponto de injeção de teste usados pela US2 (profundidade) e pela
US3 (entradas, bytes, tamanho compactado). Nenhuma história pode começar antes disto.

**⚠️ CRITICAL**: nenhuma história começa antes desta fase.

- [X] T002 Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, declarar `internal data class XlsxLimits(maxCompressedBytes: Long, maxEntries: Int, maxEntryBytes: Long, maxTotalBytes: Long, maxDepth: Int)` com `companion object { val PRODUCTION = XlsxLimits(maxCompressedBytes = 20L * 1024 * 1024, maxEntries = 512, maxEntryBytes = 32L * 1024 * 1024, maxTotalBytes = 96L * 1024 * 1024, maxDepth = 256) }` e `init` exigindo `maxEntries > 0`, `maxEntryBytes > 0`, `maxTotalBytes >= maxEntryBytes`, `maxCompressedBytes > 0`, `maxDepth > 0` (data-model §1)
- [X] T003 Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, acrescentar a sobrecarga `internal fun XlsxReader.toCsv(bytes: ByteArray, limits: XlsxLimits): XlsxReadResult` e fazer a função pública `toCsv(bytes)` delegar para ela com `XlsxLimits.PRODUCTION`, sem mudar a assinatura pública nem `XlsxReadResult` (R-10, FR-1222)
- [X] T004 [P] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxTestFixtures.kt` com um construtor de ZIP em memória que aceita entradas arbitrárias (nome, `ByteArray`, tamanho declarado opcional inclusive `-1`, entradas de diretório, truncamento) e um construtor de XLSX mínimo com `workbook.xml`, `sharedStrings.xml` e uma folha, usado por T005, T009, T010, T015, T016, T017, T033, T034, T035

**Checkpoint**: `XlsxLimits.PRODUCTION` compila, `toCsv(bytes)` continua com a mesma assinatura e a suíte atual permanece verde.

---

## Phase 3: User Story 1 - Importar planilha legítima sem perder nenhum caractere (Priority: P1) 🎯 MVP

**Goal**: o texto da célula é usado como o parser entrega, uma única vez; `&amp;`, `&lt;`, `A & B`,
rich text, `xml:space` e emoji chegam ao banco idênticos ao arquivo.

**Independent Test**: importar o corpus de Excel/Google Sheets/LibreOffice com `&amp;` literal e
comparar campo a campo o que foi gravado com o texto esperado.

### Tests for User Story 1 ⚠️ (escrever primeiro, confirmar que falham)

- [X] T005 [P] [US1] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxTextDecodingTest.kt` cobrindo `&amp;` literal → `&amp;`, `A & B` → `A & B`, `x < y` → `x < y`, `&lt;` literal → `&lt;`, rich text com vários `<t>` concatenado na ordem do documento, `xml:space="preserve"` mantendo os espaços das pontas, `inlineStr` igual a `sharedStrings`, acentos e emoji idênticos (FR-1212–FR-1214, D-06, D-09)
- [X] T006 [P] [US1] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxReaderRegressionTest.kt` com o corpus golden de Excel, Google Sheets e LibreOffice comparando o CSV gerado com a saída de referência anterior, diferindo **só** pelo texto corrigido (FR-1215, D-09)
- [X] T007 [US1] Atualizar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxReaderTest.kt`: as asserções de texto com `&amp;`/`&lt;` passam a esperar o literal preservado, mantendo as mesmas asserções de linha, aba adicional e erro — nenhum teste é removido, ignorado ou afrouxado (FR-1224, V.4)

### Implementation for User Story 1

- [X] T008 [US1] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, remover `unescapeXml` por completo e usar `textContent` do DOM direto nos pontos de `sharedStrings`, `inlineStr` e valor da célula, sem nenhuma substituição de `&lt;`, `&gt;`, `&quot;`, `&apos;` ou `&amp;` depois do parse (FR-1212, D-06)

**Checkpoint**: `./gradlew :core:data:testDebugUnitTest --tests '*XlsxTextDecodingTest*' --tests '*XlsxReaderTest*' --tests '*XlsxReaderRegressionTest*'` verde — US1 testável sozinha.

---

## Phase 4: User Story 2 - Recusar planilha que tenta ler outro arquivo (Priority: P1)

**Goal**: nenhuma parte XML declara DTD/entidade; nada externo é resolvido; XML acima de 256 níveis
ou malformado é recusado. Arquivo sem DTD continua aceito, inclusive com a palavra `DOCTYPE` em texto.

**Independent Test**: importar XLSX com `<!DOCTYPE … <!ENTITY xxe SYSTEM "file:///…">>` e verificar E011,
sentinela ausente em campo/pré-visualização/relatório/mensagem/log e banco intacto.

### Tests for User Story 2 ⚠️ (escrever primeiro, confirmar que falham)

- [X] T009 [P] [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxSecurityTest.kt`: DTD em `sharedStrings` e na folha → E011; DTD em parte não usada e em `.rels` → E011; DTD em comentário e em CDATA → E011 (fail closed); entidade externa com sentinela → E011 e sentinela ausente; entidade de parâmetro → E011; «billion laughs» → E011 sem crescimento de memória; `<! doctype` minúsculo/espaçado → E011; palavra `DOCTYPE` como texto de célula → aceito; `.xlsm` com macro → aceito e macro ignorada (FR-1206, FR-1209, FR-1230, FR-1232, FR-1233, D-01, D-15, D-17, D-18)
- [X] T010 [P] [US2] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxDepthTest.kt`: 257 níveis → E014; 256 níveis → aceito; XML malformado → E014; mensagem sem caminho, parte interna, hash ou trecho (FR-1210, FR-1211, D-12)
- [X] T011 [P] [US2] Criar `app/src/androidTest/java/br/com/diecastcollector/transfer/XlsxSecurityDeviceTest.kt` rodando os mesmos casos de DTD/entidade com sentinela em **API 26 e API 36**, com o mesmo resultado (NFR-1206, SC-1207)
- [X] T033 [P] [US2] Estender `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxSecurityTest.kt` com XML UTF-8 **com BOM opcional** aceito e conteúdo igual ao mesmo XML sem BOM; nenhuma outra codificação presumida (FR-1210, D-13)

### Implementation for User Story 2

- [X] T012 [US2] Em `XlsxReader.kt`, inspecionar por texto **todas** as entradas cujo nome termina em `.xml` ou `.rels` (inclusive as não usadas pela primeira aba) antes do parse: reconhecer declaração `<!DOCTYPE`/`<!ENTITY` sem diferenciar caixa e tolerando espaços internos, recusar o pacote com E011, tratar a palavra solta em texto de célula como aceita e falhar fechado em comentário/CDATA (FR-1206, FR-1209, FR-1230, FR-1233, D-01, D-15, D-18)
- [X] T013 [US2] Ainda em `XlsxReader.kt`, endurecer `newDocument`: manter `isNamespaceAware = false`, desabilitar DTD, entidades externas, entidades de parâmetro e expansão de referências com cada `setFeature` em `try`/`catch` individual (feature não suportada não enfraquece T012), definir `EntityResolver` vazio e não resolver nenhum recurso externo (FR-1207, FR-1208, D-02)
- [X] T014 [US2] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, acrescentar o guard de profundidade antes do parse: contar o aninhamento de elementos ignorando comentário, CDATA e instrução de processamento; acima de `limits.maxDepth` → E014; XML malformado → E014 (FR-1210, FR-1211, D-12)

**Checkpoint**: `./gradlew :core:data:testDebugUnitTest --tests '*XlsxSecurityTest*' --tests '*XlsxDepthTest*'` verde — US2 testável sozinha; `XlsxSecurityDeviceTest` roda em API 26 e 36.

---

## Phase 5: User Story 3 - Recusar planilha "bomba" sem travar nem faltar memória (Priority: P1)

**Goal**: arquivo compactado acima de 20 MB, mais de 512 entradas, entrada acima de 32 MB, total
acima de 96 MB, tamanho declarado mentiroso, ZIP truncado/entrada corrompida → recusa com E012/E013
durante a leitura; CSV e `.xlsm` sem mudança.

**Independent Test**: importar pacote com entrada que expande além do limite, pacote com entradas acima
do limite e pacote com tamanho declarado `-1`; verificar E012/E013, ausência de OOM/ANR, banco
inalterado e pico de memória medido.

### Tests for User Story 3 ⚠️ (escrever primeiro, confirmar que falham)

- [X] T015 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxLimitsTest.kt` com limites reduzidos injetados (nunca alterando `PRODUCTION`): 513 entradas → E012; entrada acima do limite → E012; total acima do limite → E012; valor exatamente no limite → aceito; `size` declarado `-1`/mentiroso (1 KB declarado, 40 MB reais) → contador recusa; total e por entrada sem ler a entrada inteira (FR-1201–FR-1203, FR-1204, D-03, D-04, D-11)
- [X] T016 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxPackageTest.kt`: ZIP truncado → E013; arquivo que não é ZIP → E013; entrada corrompida → E013; entrada de diretório ignorada mas contada no limite; nome com `..`/`/` não cria arquivo; mensagem sem o nome da entrada (FR-1204, FR-1205, D-05)
- [X] T017 [P] [US3] Criar `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/XlsxFileSizeTest.kt`: XLSX compactado acima do limite reduzido em teste → E012 **antes** de ler o arquivo inteiro; arquivo dentro do limite → aceito; o caso de 21 MB fica descrito em `docs/validacao.md`, nunca como fixture no repositório (FR-1228, SC-1211, D-11, D-14)
- [X] T034 [P] [US3] Estender `XlsxLimitsTest.kt` com a precedência de D-16: pacote acima do limite **e** com DTD ao mesmo tempo → `E012` (camada de tamanho/entradas antes da inspeção), nunca `E011`; dentro do limite com DTD → `E011` (FR-1228, FR-1231, D-16)
- [X] T035 [P] [US3] Estender `XlsxLimitsTest.kt`: pico de memória independente do número de entradas — 1 entrada e 400 entradas com o mesmo conteúdo e limites reduzidos, sem crescimento do pico (NFR-1202, D-11)
- [X] T036 [P] [US3] Estender `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/CsvImportServiceTest.kt`: recusa antes de abrir a transação e hash do banco idêntico depois da recusa (FR-1219, FR-1221, SC-1201)
- [X] T018 [P] [US3] Criar `app/src/test/java/br/com/diecastcollector/feature/transfer/ImportSourceTest.kt`: assinatura ZIP/MIME detectada nos primeiros bytes sem leitura integral; CSV mantém comportamento e consumo; `.xls` binário renomeado → E013; `.xlsm` → aceito; acima de 20 MB → E012 antes da leitura integral (FR-1229, NFR-1212, D-14, D-17)

### Implementation for User Story 3

- [X] T019 [US3] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, reescrever `readEntries` para ler em fluxo com `ZipInputStream`: contar cada `nextEntry` (inclusive diretório) antes de ler e recusar acima de `maxEntries`; ler cada entrada em blocos com orçamento restante, recusando acima de `maxEntryBytes` ou `maxTotalBytes` mesmo com `size` ausente, `-1` ou mentiroso; nunca decidir pelo tamanho declarado; não manter a entrada inteira depois de estourar; nada é extraído para disco (FR-1201–FR-1204, D-03, D-04, D-05)
- [X] T020 [US3] Ainda em `XlsxReader.kt`, detectar ZIP inválido/truncado e entrada corrompida, recusando com E013 e mensagem fixa, sem exceção não tratada e sem interpolar nome de entrada (FR-1205, D-07)
- [X] T021 [US3] Em `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferIo.kt`, trocar `openInputStream(source)?.use { it.readBytes() }` por leitura limitada: envolver em `BufferedInputStream`, ler no máximo 2 bytes com `mark`/`reset` para decidir XLSX (assinatura `PK`, MIME de planilha ou nome `.xlsx`/`.xlsm`) e aplicar o limite `XlsxLimits.PRODUCTION.maxCompressedBytes` (20 MB) antes de ler tudo, recusando acima com E012 e os bytes excedentes descartados; o caminho CSV mantém `readBytes()` e `String(bytes, UTF_8)` exatamente como hoje (FR-1228, FR-1229, NFR-1211, NFR-1212, D-14)
- [X] T022 [P] [US3] Estender `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/ImportScaleTest.kt` com o caso de 10.000 linhas legítimas aceitas dentro dos limites, registrando tempo e pico de memória para comparar com o baseline de T001 (NFR-1204, SC-1206)

**Checkpoint**: `./gradlew :core:data:testDebugUnitTest --tests '*XlsxLimitsTest*' --tests '*XlsxPackageTest*' --tests '*XlsxFileSizeTest*' --tests '*ImportScaleTest*'` e `./gradlew :app:testDebugUnitTest --tests '*ImportSourceTest*'` verdes — US3 testável sozinha, CSV e `.xlsm` preservados.

---

## Phase 6: User Story 4 - Entender a recusa e escolher outro arquivo (Priority: P2)

**Goal**: mensagem fixa em pt-BR por código, sem caminho/parte/hash/conteúdo; tela volta ao estado
inicial sem carregamento preso; escolher outro arquivo funciona; acessibilidade preservada.

**Independent Test**: forçar cada código E011–E014 e conferir mensagem, ausência de termos internos,
retorno ao estado inicial e nova seleção de arquivo.

### Tests for User Story 4 ⚠️ (escrever primeiro, confirmar que falham)

- [X] T023 [P] [US4] Estender `core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/CsvImportContractTest.kt` (o plano o chamava de `CsvImportPipelineTest`): E011–E014 chegam como `CsvFormatException` com mensagem `"<código>: <texto>"` em pt-BR, E001–E010 com o mesmo texto de antes, CSV sem nenhum código novo e o relatório de erros com **exatamente uma entrada por recusa**, sem caminho ou conteúdo (FR-1216, FR-1217, D-07)
- [X] T024 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/transfer/ImportFlowTest.kt`: escolher arquivo hostil → recusa → mensagem com código → fechar → escolher arquivo legítimo → pré-visualização, em janela compacta e expandida, sem estado de carregamento preso em nenhum passo (FR-1218, SC-1210)
- [X] T025 [P] [US4] Criar `app/src/androidTest/java/br/com/diecastcollector/transfer/ImportAccessibilityTest.kt`: mensagem de recusa com fonte 200%, TalkBack com rótulo semântico, contraste ≥ 4.5:1, alvo ≥ 48 dp, temas claro e escuro (NFR-1207, SC-1210)
- [X] T026 [P] [US4] Estender `app/src/androidTest/java/br/com/diecastcollector/MultiWindowTest.kt` com o caso de recusa de importação em janela dividida que não apaga o estado da importação em andamento na outra janela (FR-1218, NFR-1201)

### Implementation for User Story 4

- [X] T027 [US4] Em `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt`, implementar as mensagens fixas por código de `data-model.md` §3 — `E011: pacote XLSX com DTD ou entidade não é aceito.`, `E012: pacote XLSX acima do limite de tamanho.`, `E013: pacote XLSX inválido ou truncado.`, `E014: planilha XLSX com estrutura inválida.` — sempre com o código primeiro, sem caminho, nome de entrada, parte, URI, hash ou conteúdo do arquivo, e sem tocar no texto de E001–E010 (FR-1216, FR-1217, III.8, V.6)
- [X] T028 [US4] Verificar em `app/src/main/java/br/com/diecastcollector/feature/transfer/ImportViewModel.kt` e `ImportScreen.kt`: `state.failure` já apresenta a mensagem com o código, `busy` é desligado em toda recusa e nenhum estado de carregamento permanece; ajustar apenas o que T024–T026 provarem necessário, sem criar tela, estado persistido, `DataStore` ou mudança de navegação (FR-1218, NFR-1208, D-08)

**Checkpoint**: as quatro histórias funcionam juntas — recusa explicada, bancos com o mesmo hash e nova seleção disponível.

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T029 [P] Emendar `specs/001-diecast-collector/contracts/import-format.md`: 20 MB do arquivo compactado (XLSX), 512 entradas, 32 MB por entrada, 96 MB no total, 256 níveis, E011–E014, partes inspecionadas (`.xml`/`.rels`), ordem de verificação e `.xlsm`; declarar CSV fora do escopo e inalterado (FR-1223, FR-1225, D-14)
- [X] T030 [P] Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` e o inventário da ajuda com os códigos E011–E014, os limites e o que fazer ao receber a recusa; regenerar o pacote com `./gradlew :app:generateManualHelp` e confirmar `:app:verifyManualHelp` verde (FR-1225, T029)
- [X] T031 [P] Medir e registrar em `docs/validacao.md` (seção da feature 014): pico de memória da recusa (≤ 22 MB), tempo de recusa (≤ 5 s), importação legítima de 10.000 linhas comparada ao baseline de T001 (≤ 10%), corpus de Excel/Sheets/LibreOffice e hash do banco antes/depois da recusa; marcar as metas como provisórias até a medição (NFR-1201–NFR-1205, NFR-1211, V.8, V.9)
- [X] T032 Rodar a regressão completa e o diff de garantia: `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest :app:lintDebug` e, em aparelho/emulador API 26 e 36, `:app:connectedDebugAndroidTest`; `git diff --stat` + inspeção de `schemas/`, `AndroidManifest.xml`, `build.gradle.kts`, `applicationId`, backup e telas confirmando zero esquema, migração, permissão, dependência, `applicationId`, `app_name`, formato de backup e tela de negócio; nenhum teste removido, ignorado ou
afrouxado e nenhum `@Suppress`/`lint.xml` novo nos arquivos alterados (FR-1221, FR-1222, FR-1224,
FR-1226, SC-1208, SC-1209)
- [X] T037 [P] Verificar ausência de rede e telemetria no diff dos arquivos alterados: nenhuma permissão de rede nova, nenhum import/chamada de rede, nenhum SDK de analytics/telemetria e nenhum envio do arquivo ou de parte dele para fora do aparelho; registrar a checagem em `docs/validacao.md` (FR-1220, III.7, III.8, VI.10)
- [X] T038 [P] Provar a importação offline em `app/src/androidTest/java/br/com/diecastcollector/transfer/ImportFlowTest.kt`: rodar com o aparelho em modo avião e sem a permissão `INTERNET` no manifesto de teste, confirmando arquivo escolhido pelo SAF, recusa e importação legítima idênticas (FR-1227, VI.10, R.9)
- [X] T039 [P] Medir o tamanho do APK de `assembleDebug` antes/depois e registrar em `docs/validacao.md`; diferença só do código, sem biblioteca nova (NFR-1210, R.13)

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sem dependência; começa imediatamente e é a base de comparação de T022/T031.
- **Foundational (Phase 2)**: depende de T001. T002 é pré-requisito de T003, T012, T014, T019 e T021.
  **Bloqueia todas as histórias.**
- **US1 (Phase 3)**: depende de T002/T003 (o teste usa a sobrecarga com limites) e T004.
- **US2 (Phase 4)**: depende de T002 (usa `maxDepth`), T005? não — usa T004 para as fixtures e T012
  precisa que T009 já exista (teste primeiro).
- **US3 (Phase 5)**: depende de T002/T003, T004 e T021 (borda) e T019 (leitura).
- **US4 (Phase 6)**: depende dos códigos de T012–T014 e T019–T021 existirem; pode ser escrito em
  paralelo com US2/US3 desde que os testes usem as fixtures de T004.
- **Polish (Phase 7)**: depende de US1–US4 completas.

### User Story Dependencies

- **US1 (P1)**: independente; não depende de outra história.
- **US2 (P1)**: independente de US1; compartilha `XlsxReader.kt` (conflito de arquivo com US1/US3,
  então rodar em sequência ou dividir por bloco).
- **US3 (P1)**: independente de US1/US2 em comportamento; a borda (`TransferIo.kt`) é arquivo próprio.
- **US4 (P2)**: usa os códigos das três histórias P1, mas o teste de fluxo pode ser escrito antes.

### Within Each User Story

- Testes primeiro e falhando antes da implementação.
- Política (`XlsxLimits`) antes de quem a usa.
- Implementação antes dos testes instrumentados que a exercitam no aparelho.
- Nenhum teste existente removido, ignorado ou afrouxado.

### Parallel Opportunities

- T004 pode rodar em paralelo com T002/T003.
- Em US1: T005 e T006 em paralelo; T007 depois de T008 não é necessário — T007 pode ser feito junto
  com T005, mas só falha depois de T008.
- Em US2: T009, T010, T011 e T033 em paralelo; T012 → T013 → T014 em sequência (mesmo arquivo).
- Em US3: T015, T016, T017, T018 e T034–T036 em paralelo (T034/T035 em `XlsxLimitsTest.kt`, então
  dividir por bloco ou sequenciar entre si); T019 → T020 em sequência; T021 e T022 em paralelo com
  T019 (arquivos diferentes).
- Em US4: T023–T026 em paralelo; T027 → T028 em sequência.
- Em Polish: T029, T030, T031 e T037–T039 em paralelo; T032 por último.

---

## Parallel Example: User Story 3

```bash
# Testes da US3 juntos (arquivos diferentes):
Task: "Criar XlsxLimitsTest.kt"
Task: "Criar XlsxPackageTest.kt"
Task: "Criar XlsxFileSizeTest.kt"
Task: "Criar ImportSourceTest.kt"

# Depois, com a leitura em fluxo pronta:
Task: "Estender ImportScaleTest.kt com 10.000 linhas"
```

---

## Implementation Strategy

### MVP First

1. Phase 1 (T001) — baseline medido.
2. Phase 2 (T002–T004) — política de limites e fixtures.
3. Phase 3 (T005–T008) — **US1**: o duplo unescape é a perda silenciosa de dado (Art. I.6), a
   correção mais grave e a que não depende de limite algum.
4. **PARAR e VALIDAR** US1 com o corpus legítimo de três ferramentas.

### Incremental Delivery

1. Setup + Foundational → base pronta.
2. US1 → corpus sem perda de caractere → MVP.
3. US2 → recusa de DTD/entidade (afrouxa ou não o parser, mas a inspeção é a garantia).
4. US3 → recusa de pacote "bomba" e limite de 20 MB na entrada, com CSV intacto.
5. US4 → mensagem, retorno ao estado inicial e acessibilidade.
6. Polish → contrato, manual, medição e regressão.

### Parallel Team Strategy

1. Equipe faz T001–T004 junto.
2. Depois: dev A → US1 (`XlsxReader.kt`, texto); dev B → US2 (mesmo arquivo: **coordenar por bloco**
   ou sequenciar); dev C → US3 (`TransferIo.kt` + `readEntries`); dev D → US4 (testes
   instrumentados e mensagens).
3. Polish junto, com T032 por último.

---

## Notes

- `[P]` só vale entre arquivos diferentes; as tarefas de `XlsxReader.kt` (T002, T003, T008, T012–T014,
  T019, T020, T027) são sequenciais entre si.
- Cada história é testável sozinha pelos comandos do «Checkpoint».
- Limites reduzidos só em teste; `XlsxLimits.PRODUCTION` nunca muda em teste (R-10).
- Medições são metas provisórias até T031 (V.8, V.9); nenhum resultado é declarado sem evidência.
- O aparelho de referência é o emulador `hw_test` (Android 16/API 36, x86_64), o mesmo de
  `docs/validacao.md`; T001, T031 e T038 usam esse aparelho.
