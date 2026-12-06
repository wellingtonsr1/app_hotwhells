# Implementation Plan: Endurecer a importação de planilhas XLSX

**Branch**: `main` (feature `014-endurecer-importacao`) | **Date**: 2026-12-04 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/014-endurecer-importacao/spec.md`, com a clarificação
de 2026-12-04 (limite de 20 MB no arquivo compactado, só XLSX; CSV inalterado) e as decisões
D-01–D-19.

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/xlsx-reader.md](./contracts/xlsx-reader.md) ·
[contracts/import-entry.md](./contracts/import-entry.md) ·
[contracts/import-format-amendment.md](./contracts/import-format-amendment.md) ·
[quickstart.md](./quickstart.md)

---

## Summary

Endurecer a leitura de XLSX já existente (`XlsxReader`) e a entrada da importação
(`TransferIo.readImportText`) para recusar, antes de interpretar: pacote compactado acima de
20 MB, ZIP com mais de 512 entradas, entrada acima de 32 MB ou total descompactado acima de 96 MB,
parte XML com DTD/entidade (inclusive em parte não usada, `.rels`, comentário ou CDATA), XML
malformado ou com aninhamento acima de 256 níveis. A leitura passa a ser em fluxo, com contador de
entradas e bytes, e o parser é endurecido como defesa em profundidade. O texto de célula deixa de ser
decodificado duas vezes. Nenhum arquivo, esquema, backup, dependência, permissão ou fluxo CSV muda.

Abordagem em uma frase: **a entrada da importação detecta o tipo nos primeiros bytes e aplica o limite
do arquivo antes de ler tudo; o `XlsxReader` conta e limita durante a descompactação; uma inspeção
textual de DTD/entidade antecede o parse; e o texto do DOM é usado como está, sem `unescapeXml`** —
sem biblioteca nova, sem segunda estrutura de dados e sem tocar no banco.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM target 17; AGP 8.9.2; Kotlin Coroutines 1.9.0.

**Primary Dependencies**: nenhuma nova. A leitura usa apenas `java.util.zip.ZipInputStream`,
`javax.xml.parsers.DocumentBuilderFactory` / `org.w3c.dom` e `java.io` da plataforma Android; na
borda, `android.content.ContentResolver`, `OpenableColumns` e `BufferedInputStream` já usados pelo
módulo `app`. Testes usam JUnit 4.13.2, Truth 1.4.4, Robolectric 4.14.1 e AndroidX Test já
presentes. `gradle/libs.versions.toml` não muda.

**Storage**: nenhum banco, nenhuma tabela e nenhuma migração. O arquivo continua chegando pelo SAF e
sendo lido em memória; nada é extraído para disco (D-05). A transação de gravação da importação
(`CsvImportService.apply`, fase 7) permanece intocada e atômica.

**Testing**:
- `:core:data:testDebugUnitTest` — leitura, limites, segurança, texto, profundidade, pacote e
  regressão (`XlsxReaderTest`, novos `XlsxSecurityTest`, `XlsxLimitsTest`, `XlsxTextDecodingTest`,
  `XlsxDepthTest`, `XlsxPackageTest`, `XlsxFileSizeTest`, `XlsxReaderRegressionTest`).
- `:app:testDebugUnitTest` — entrada da importação, códigos E011–E014 no pipeline, E001–E010
  inalterados, CSV preservado (`ImportSourceTest`, `CsvImportPipelineTest`,
  `CsvImportServiceTest`).
- `:app:connectedDebugAndroidTest` — segurança em API 26 e API 36, fluxo de recusa e nova escolha,
  mensagem com acessibilidade (`XlsxSecurityDeviceTest`, `ImportFlowTest`,
  `ImportAccessibilityTest`, `MultiWindowTest`).
- `:app:lintDebug` — sem erro e sem aviso novo nos arquivos alterados.

**Target Platform**: Android 8.0+ (API 26, `minSdk` 26), `compileSdk`/`targetSdk` 36;
smartphone, tablet e dobrável; retrato e paisagem; offline.

**Project Type**: aplicativo Android nativo multi-módulo (`app`, `core:*`, `benchmark`).

**Performance Goals**: recusa de pacote acima do limite ≤ 5 s no aparelho de referência das
Assumptions (NFR-1203, meta provisória); pico de
memória ao abrir XLSX ≤ 20 MB do arquivo compactado + 2 MB (NFR-1211); importação legítima de
10.000 linhas dentro de 10% do tempo atual (NFR-1204/SC-1206); nenhuma leitura carrega o arquivo
inteiro antes da verificação de tamanho (FR-1228/FR-1229). Metas a medir e registrar; não são garantias
até a medição (V.8, V.9).

**Constraints**: 0 dependências novas; 0 mudanças em esquema, migrações, backup, `applicationId`,
identidade visual, taxonomia ou telas de negócio; 0 permissões novas; funcionamento offline
preservado; CSV com comportamento idêntico ao atual; nenhuma extração para disco; manifesto e APK sem
crescimento por biblioteca nova (R.13); nenhum teste removido, ignorado ou afrouxado (V.4).

**Scale/Scope**: 1 leitor (`XlsxReader`), 1 entrada de importação (`TransferIo.readImportText`), 1
pipeline de erros (`CsvImportPipeline`/`CsvImportService`), 1 tela de importação (`ImportScreen`/
`ImportViewModel`, sem tela nova), 1 contrato de importação emendado, 1 manual e 1 inventário de ajuda
atualizados, 8 classes de teste novas ou ampliadas, 3 instrumentados. Limites: 20 MB compactado, 512
entradas, 32 MB por entrada, 96 MB no total, 256 níveis de XML.

**NEEDS CLARIFICATION**: nenhum. A pergunta de `/speckit-clarify` (2026-12-04) foi respondida e as
demais ambiguidades foram registradas como decisões D-14–D-19 na spec; os pontos de engenharia
restantes são decisões de `research.md`.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Princípio | Como o plano atende | Situação |
|---|---|---|
| **Art. I.6, I.9, I.10** (nenhuma perda silenciosa, desconhecido é `NULL`, migração não destrutiva) | A recusa é atômica e nada é gravado; campos desconhecidos continuam `NULL`; nenhum esquema ou migração é tocado | PASSA |
| **II.1–II.4** (modularidade, regra no domínio, dados isolados, sem SQL por concatenação) | Leitura e política de limites em `core:data`/`data/importexport`; a tela só apresenta o erro; nenhuma consulta nova | PASSA |
| **II.5** (não duplicar) | Uma política de limites (`XlsxLimits`) e uma inspeção de DTD/entidade usadas por todas as partes XML; nenhuma segunda implementação por chamador | PASSA |
| **III.4** (upload/arquivo malicioso) | Limites de compactação/descompactação, DTD/entidade proibidos, parser endurecido, nenhum recurso externo e nenhum caminho/conteúdo na mensagem | PASSA |
| **III.8 / III.11** (sem segredo em erro; nenhum controle desabilitado) | Mensagens fixas por código, sem caminho, parte, hash ou trecho; nenhuma feature de segurança é desligada para “fazer passar” | PASSA |
| **IV.4** (feedback explícito de falha) | A recusa mantém o cartão de erro existente, com código E011–E014, e permite escolher outro arquivo; E001–E010 continuam com o mesmo texto | PASSA |
| **V.1, V.2, V.4** (prova por teste, pirâmide, nada afrouxado) | Regras em JVM no `:core:data`; fluxo e adaptação instrumentados; nenhum teste existente é removido/ignorado; assinaturas atualizadas com as mesmas asserções | PASSA |
| **V.6, V.7** (erro tipado, log correlacionável) | `CsvFormatException` continua o erro tipado, agora com código E011–E014 na mensagem; log sem conteúdo do arquivo | PASSA |
| **V.8, V.9** (desempenho medido, metas provisórias) | Medição de memória/tempo registrada em `quickstart.md`; metas continuam provisórias até a medição | PASSA |
| **VI.10** (offline) | Nenhum fluxo novo toca rede; SAF e leitura local apenas | PASSA |
| **VII.2, VII.5, VII.10, VII.14** (janelas, sem conteúdo inacessível, acessibilidade, teste adaptativo) | A tela de recusa é a mesma, sem conteúdo novo; mensagem com fonte 200%, contraste e alvo ≥ 48 dp; teste em compacta e média/expandida | PASSA |
| **R.5, R.8, R.13, R.14, R.16** (dependência registrada, migração não destrutiva, memória monitorada, stack fixada, sem decisão discricionária) | Nenhuma dependência nova; nenhum banco; memória medida e limitada; Kotlin/Compose/Room/ML Kit intocados; nenhuma escolha tecnológica nova | PASSA |
| **G3** (plano e modelo de dados) | `research.md` resolve os pontos abertos; `data-model.md` sem entidade persistida; contratos definem limites, precedência e mensagens; invariantes verificáveis | PASSA |

**Nenhuma violação a justificar.** A feature é uma correção de segurança delimitada: um ponto de
política de limites, um de inspeção textual e uma remoção de transformação de texto. Não há novo
módulo, nova tabela, nova dependência ou novo fluxo de produto; o contrato de 30 colunas/10.000
linhas/20 MB continua o mesmo, apenas passa a ser verificado também na entrada.

**Reavaliação pós-desenho (2026-12-04)**: depois de `research.md`, `data-model.md` e dos três
contratos, o resultado continua **PASSA** em todos os itens. Nenhum artefato de fase 1 introduziu
dependência, tabela, migração, permissão ou tela; a única estrutura nova é a política de limites
interna `XlsxLimits` e o guard de profundidade, ambos em `core:data` e cobertos por teste de JVM. A
troca de limite de 20 MB do CSV para XLSX-only foi mantida e o CSV continua fora do escopo (S-07).

---

## Project Structure

### Documentation (this feature)

```text
specs/014-endurecer-importacao/
├── spec.md
├── plan.md                              # este arquivo
├── research.md                          # fase 0 (R-01–R-12)
├── data-model.md                        # fase 1
├── quickstart.md                        # fase 1 (roteiro de validação e medição)
├── contracts/
│   ├── xlsx-reader.md                   # limites, DTD/entidade, precedência, texto, profundidade
│   ├── import-entry.md                  # detecção de tipo, 20 MB compactado, CSV e mensagem
│   └── import-format-amendment.md       # emenda ao contrato 001 (E011–E014 e limites)
├── checklists/
│   └── requirements.md
└── tasks.md                             # fase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/
├── XlsxReader.kt          # + XlsxLimits, leitura limitada, inspeção DTD, parser endurecido,
│                          #   profundidade, remoção de unescapeXml
├── CsvReader.kt           # (sem mudança; CsvFormatException continua o erro tipado)
├── CsvImportPipeline.kt   # (sem mudança; E001–E010 intactos)
├── CsvImportService.kt    # (sem mudança; transação atômica preservada)
└── ImportErrorReport.kt    # (sem mudança; E001–E010 intactos)

core/data/src/test/kotlin/br/com/diecastcollector/data/importexport/
├── XlsxReaderTest.kt          # atualizado — comportamento atual preservado
├── XlsxSecurityTest.kt        # NOVO — DTD/entidade/parte não usada/.rels/comentário/CDATA
├── XlsxLimitsTest.kt          # NOVO — entradas, por entrada, total, declarado mentiroso
├── XlsxTextDecodingTest.kt    # NOVO — &amp; literal, <, >, rich text, xml:space, acentos
├── XlsxDepthTest.kt           # NOVO — 256/257 níveis, XML malformado
├── XlsxPackageTest.kt         # NOVO — ZIP truncado, não ZIP, entrada corrompida, diretório, ..
├── XlsxFileSizeTest.kt        # NOVO — 20 MB compactado, limites reduzidos em teste
└── XlsxReaderRegressionTest.kt# NOVO — corpus legítimo Excel/Sheets/LibreOffice

app/src/main/java/br/com/diecastcollector/feature/transfer/
├── ImportViewModel.kt     # (sem mudança de contrato; já exibe state.failure)
├── ImportScreen.kt        # (sem tela nova; mensagem existente)
├── TransferIo.kt          # + detecção de tipo nos primeiros bytes, limite de 20 MB,
│                          #   leitura limitada do XLSX, CSV inalterado
└── TransferWorker.kt      # (sem mudança; usa readImportText)

app/src/test/java/br/com/diecastcollector/feature/transfer/
├── ImportSourceTest.kt    # NOVO — assinatura/MIME sem leitura integral, CSV inalterado,
│                          #   .xls renomeado E013, .xlsm aceito
├── CsvImportPipelineTest.kt   # atualizado — E011–E014 com mensagem; E001–E010 iguais
└── CsvImportServiceTest.kt    # mantido — recusa antes da transação; hash do banco

app/src/androidTest/java/br/com/diecastcollector/transfer/
├── XlsxSecurityDeviceTest.kt      # NOVO — API 26 e API 36
├── ImportFlowTest.kt              # NOVO — escolher → recusar → mensagem → escolher outro
├── ImportAccessibilityTest.kt      # NOVO — fonte 200%, TalkBack, contraste, 48 dp
└── MultiWindowTest.kt             # NOVO — janela dividida não apaga estado

specs/001-diecast-collector/contracts/import-format.md
                                # emenda: 20 MB compactado, limites de descompactação,
                                # E011–E014, partes inspecionadas, precedência, .xlsm

docs/manual/MANUAL_USUARIO_COMPLETO.md
                                # + descrição dos códigos E011–E014 e dos limites
docs/validacao.md               # + evidências desta feature (memória, tempo, corpus)
```

**Structure Decision**: mantém a arquitetura atual. A leitura e a política de segurança ficam em
`core:data` (`data/importexport`), onde já vivem `XlsxReader`, `CsvReader`, `CsvImportPipeline` e
`CsvImportService`; a borda Android (SAF, InputStream e mensagem) fica em `feature/transfer`, que já
depende de `core:data`. Nenhuma classe nova vai para `core:domain`; nenhuma tela nova é criada; o
`app` não ganha regra de segurança de arquivo, apenas a detecção de tipo e a leitura limitada do
arquivo escolhido, usando `XlsxReader` como ponto único de verdade. `ImportErrorCode` permanece com
E001–E010; E011–E014 são erros de arquivo carregados por `CsvFormatException`, sem ampliar o enum
de erro por linha.

---

## Decisões técnicas centrais

| ID | Decisão | Onde |
|---|---|---|
| **R-01** | Limite de 20 MB do arquivo compactado verificado na entrada, antes de ler o arquivo inteiro | `contracts/import-entry.md` §2 |
| **R-02** | Leitura do XLSX em fluxo, com contador de entradas e de bytes; nada extraído para disco | `contracts/xlsx-reader.md` §2 |
| **R-03** | Inspeção textual de DTD/entidade em todas as entradas `.xml`/`.rels`, antes do parse | `contracts/xlsx-reader.md` §3 |
| **R-04** | Parser endurecido como defesa em profundidade; a garantia é a inspeção | `contracts/xlsx-reader.md` §4 |
| **R-05** | Profundidade máxima de 256 níveis, verificada antes do parse | `contracts/xlsx-reader.md` §5 |
| **R-06** | `textContent` do DOM usado uma única vez; `unescapeXml` removido | `contracts/xlsx-reader.md` §6 |
| **R-07** | E011–E014 em `CsvFormatException`, com mensagem fixa em pt-BR; E001–E010 intactos | `contracts/xlsx-reader.md` §7 |
| **R-08** | `.xlsm` aceito como planilha; macros ignoradas e nada executado | `contracts/import-entry.md` §4 |
| **R-09** | Precedência: compactado → descompactado → DTD/entidade → parse | `contracts/xlsx-reader.md` §8 |
| **R-10** | Limites injetáveis apenas em teste, com valores reduzidos | `research.md` R-10 |
| **R-11** | Nenhuma dependência nova e nenhum ADR de tecnologia | `research.md` R-11 |
| **R-12** | Regras puras em JVM; fluxo/adaptabilidade instrumentados | `research.md` R-12 |

---

## Fases de implementação

### Fase A — Política de limites e leitura em fluxo do XLSX

1. `XlsxReader`: `XlsxLimits` interno com `maxCompressedBytes = 20 MB`, `maxEntries = 512`,
   `maxEntryBytes = 32 MB`, `maxTotalBytes = 96 MB` e `maxDepth = 256`; `toCsv(bytes)` público
   delega para a sobrecarga interna com os limites de produção (R-10).
2. `readEntries`: contar cada `nextEntry` (inclusive diretório) antes de ler; recusar acima de 512 com
   E012; ler cada entrada em blocos com orçamento restante, recusando acima de 32 MB por entrada ou
   96 MB no total, mesmo com `size` declarado `-1` ou mentiroso.
3. Detectar ZIP inválido/truncado e entrada corrompida; recusar com E013, sem vazar nome de entrada.
4. Testes `XlsxLimitsTest` e `XlsxPackageTest` com limites reduzidos em teste (entradas, por
   entrada, total, declarado mentiroso, exatamente no limite, ZIP truncado, não ZIP, entrada
   corrompida, diretório e nome `..`).

### Fase B — Inspeção de DTD/entidade, parser endurecido e profundidade

5. `newDocument`: inspecionar por texto cada entrada cujo nome termina em `.xml` ou `.rels`,
   reconhecendo `<!DOCTYPE`/`<!ENTITY` sem diferenciar caixa e tolerando espaços internos, e
   recusando o pacote com E011 antes do parse; a inspeção é fail closed e cobre comentário e CDATA
   (D-18); a palavra `DOCTYPE`/`ENTITY` como texto de célula não é declaração (FR-1209).
6. Configurar o `DocumentBuilderFactory` com DTD/entidades externas/parâmetros/expansão desabilitados
   quando a plataforma suportar; cada `setFeature` não suportado é tratado individualmente e não
   enfraquece a inspeção; definir `EntityResolver` vazio.
7. `XmlDepthGuard`: contar a profundidade dos elementos antes do parse; acima de 256 → E014; XML
   malformado → E014, com mensagem fixa e sem detalhe do parser.
8. Testes `XlsxSecurityTest` (DTD em `sharedStrings`, em parte não usada, em `.rels`, em
   comentário/CDATA, entidade externa com sentinela, entidade de parâmetro, `billion laughs`, texto
   `DOCTYPE`, `<! doctype` minúsculo/espaçado, `.xlsm`) e `XlsxDepthTest` (256/257, malformado).

### Fase C — Texto decodificado uma única vez

9. Remover `unescapeXml`; usar `textContent` do DOM para `sharedStrings`, `inlineStr` e valor; não
   aplicar segunda substituição.
10. Testes `XlsxTextDecodingTest`: `&amp;` literal continua `&amp;`; `A & B` continua `A & B`;
    `x < y` continua `x < y`; `&lt;` literal continua `&lt;`; rich text concatena runs; `xml:space`
    preserva espaços; acentos e emoji idênticos; `XlsxReaderTest` atualizado.
11. `XlsxReaderRegressionTest`: corpus legítimo de Excel, Google Sheets e LibreOffice gera o mesmo
    CSV de antes, exceto pelo texto corrigido.

### Fase D — Entrada da importação: tipo, limite e CSV intacto

12. `TransferIo.readImportText`: abrir o fluxo, ler no máximo 2 bytes com `BufferedInputStream` e
    `mark/reset`; decidir XLSX por assinatura `PK`, MIME de planilha (`spreadsheet`) ou
    `application/vnd.ms-excel`, ou nome `.xlsx`/`.xlsm`; os demais seguem o caminho CSV atual.
13. Caminho XLSX: aplicar o limite de 20 MB ao arquivo compactado antes de ler tudo (E012); ler no
    máximo 20 MB + 1 e recusar acima, sem carregar o arquivo inteiro (FR-1228/FR-1229); chamar
    `XlsxReader.toCsv` com os bytes limitados.
14. Caminho CSV: preservar exatamente `readBytes()` e `String(bytes, UTF_8)` de hoje; a detecção
    inicial lê só os primeiros bytes (FR-1229, FR-1223).
15. Testes `ImportSourceTest`: assinatura detectada sem leitura integral; CSV inalterado; `.xls`
    renomeado → E013; `.xlsm` → aceito; acima de 20 MB → E012 antes da leitura integral.
16. `CsvImportPipelineTest` e `CsvImportServiceTest`: E011–E014 aparecem com mensagem pt-BR;
    E001–E010 inalterados; a recusa acontece antes da transação; banco com hash idêntico.

### Fase E — Mensagem, fluxo de recusa e acessibilidade

17. `ImportScreen`/`ImportViewModel`: nenhuma tela nova; o cartão `import_error_title` já mostra
    `state.failure`; garantir mensagem do código E011–E014, botão de fechar e nova escolha de arquivo
    sem estado de carregamento preso (FR-1216–FR-1218, FR-1224).
18. `ImportFlowTest`: escolher arquivo hostil → recusa → mensagem com código → fechar → escolher
    arquivo legítimo → pré-visualização; nenhum estado preso.
19. `ImportAccessibilityTest`: fonte 200%, TalkBack, contraste ≥ 4.5:1, alvo ≥ 48 dp, temas claro e
    escuro; `MultiWindowTest`: janela dividida não apaga o estado da importação em andamento.

### Fase F — Contrato, documentação, medição e regressão

20. Emendar `specs/001-diecast-collector/contracts/import-format.md`: 20 MB do arquivo compactado
    (XLSX), 512 entradas, 32 MB por entrada, 96 MB no total, 256 níveis, E011–E014, partes
    inspecionadas, precedência e `.xlsm`; CSV permanece fora do escopo.
21. Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` e o inventário de ajuda com os códigos e os
    limites; regenerar com `:app:generateManualHelp` quando o texto do manual mudar.
22. Medir e registrar em `docs/validacao.md`: pico de memória (≤ 22 MB), tempo de recusa (≤ 5 s),
    importação legítima de 10.000 linhas (≤ 10% do tempo atual), corpus de Excel/Sheets/LibreOffice
    e hashes do banco antes/depois; metas provisórias até a medição (V.8, V.9).
23. Rodar a suíte completa, `lintDebug` e o `git diff` de garantia: sem esquema, migração,
    permissão, `applicationId`, nome, backup, dependência ou tela de negócio.

---

## Verificação

| Verificação | Comando | Critério |
|---|---|---|
| Política, limites e pacote | `./gradlew :core:data:testDebugUnitTest --tests '*XlsxLimitsTest*' --tests '*XlsxPackageTest*'` | 513 entradas, 32 MB por entrada, 96 MB total, `size` mentiroso, exatamente no limite, ZIP truncado, não ZIP e entrada corrompida recusados com E012/E013 |
| Segurança e profundidade | `./gradlew :core:data:testDebugUnitTest --tests '*XlsxSecurityTest*' --tests '*XlsxDepthTest*'` | DTD/entidade em qualquer parte/`.rels`/comentário/CDATA → E011; externa não resolvida; 257 níveis e XML malformado → E014 |
| Texto | `./gradlew :core:data:testDebugUnitTest --tests '*XlsxTextDecodingTest*'` | `&amp;`, `&lt;` e `<` literais preservados; rich text e `xml:space` concatenados; acentos/emoji idênticos |
| Regressão do leitor | `./gradlew :core:data:testDebugUnitTest --tests '*XlsxReaderTest*' --tests '*XlsxReaderRegressionTest*'` | mesma saída do baseline, exceto correção do duplo unescape |
| Entrada da importação | `./gradlew :app:testDebugUnitTest --tests '*ImportSourceTest*'` | assinatura/MIME sem leitura integral; 20 MB → E012; CSV inalterado; `.xls` → E013; `.xlsm` aceito |
| Pipeline e banco | `./gradlew :app:testDebugUnitTest --tests '*CsvImportPipelineTest*' --tests '*CsvImportServiceTest*'` | E011–E014 com mensagem pt-BR; E001–E010 iguais; recusa antes da transação; hash do banco idêntico |
| Fluxo e acessibilidade | `./gradlew :app:connectedDebugAndroidTest --tests '*ImportFlowTest*' --tests '*ImportAccessibilityTest*' --tests '*MultiWindowTest*'` | recusa, mensagem, nova escolha sem estado preso; fonte 200%, TalkBack, contraste e 48 dp; janela dividida |
| Segurança no aparelho | `./gradlew :app:connectedDebugAndroidTest --tests '*XlsxSecurityDeviceTest*'` | mesmos casos em API 26 e API 36; nenhuma leitura externa; sentinela ausente |
| Regressão completa | `./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:lintDebug` | tudo verde; nenhum teste removido/ignorado; sem aviso novo |
| Escala | `./gradlew :app:testDebugUnitTest --tests '*ImportScaleTest*'` | 10.000 linhas válidas dentro de 10% do tempo atual |
| Contrato e manual | inspeção de `import-format.md`, `MANUAL_USUARIO_COMPLETO.md` e inventário | E011–E014 e limites descritos; CSV declarado inalterado |
| Memória e tempo | medição registrada em `docs/validacao.md` | pico ≤ 22 MB; recusa ≤ 5 s; metas provisórias até medir |
| Diff de garantia | `git diff --stat` + inspeção de `schemas/`, `AndroidManifest.xml`, `build.gradle.kts`, `applicationId`, backup e telas | sem esquema, migração, permissão, `applicationId`, nome, backup, dependência ou tela de negócio |

Resultados de medição serão registrados em `docs/validacao.md` quando existirem; as metas continuam
**provisórias** (V.9).

---

## Riscos e mitigação

| Risco | Impacto | Mitigação |
|---|---|---|
| Limite de 20 MB recusar XLSX legítimo | Usuário não consegue importar | Medir o tamanho compactado de arquivos reais e do corpus de 10.000 linhas antes de fixar; ajuste por emenda |
| Leitura em fluxo alterar o caminho CSV | Regressão em CSV | Detecção de tipo nos primeiros bytes + teste de regressão; `readBytes()` do CSV preservado |
| Inspeção textual recusar `DOCTYPE` em texto de célula | Falso positivo | A inspeção reconhece `<!DOCTYPE`/`<!ENTITY`, não a palavra `DOCTYPE`; teste com a palavra em célula |
| Parser do Android não suportar as features de segurança | Configuração incompleta | A inspeção textual é a garantia; features são defesa em profundidade; teste em API 26 e 36 |
| `XmlDepthGuard` recusar XML legítimo por falso positivo | Importação recusada | Tokenizador que ignora comentário, CDATA e PI; corpus legítimo e teste 256/257 |
| Remoção de `unescapeXml` mudar texto de arquivos antigos | Diferença em reimportação | Correção é a esperada (D-06); corpus golden com `&amp;` literal e contrato documentado |
| `size` declarado mentiroso contornar o limite | OOM | Contador de bytes durante a leitura, nunca o `size` declarado; teste com `-1` e 1 KB→40 MB |
| ZIP truncado/entrada corrompida vazar nome de entrada | Informação exposta | Mensagem fixa E013, sem interpolar nome; teste com sentinela |
| Leitura em fluxo aumentar o tempo de importação | Importação lenta | Contador simples, sem segunda passagem; medição em `ImportScaleTest` e NFR-1204 |
| Teste de limite exigir arquivo gigante | Suíte pesada | Limites reduzidos em teste (R-10), sem alocar o limite de produção |
| Recusa deixar estado de carregamento preso | Tela travada | Estado derivado do fluxo de importação; limpeza em falha; teste instrumentado |
| Regressão em backup, esquema ou telas | Quebra de função estável | Suíte completa, `git diff` e revisão de contrato/manual |

**Dependências**: nenhuma externa ou nova. Depende do fluxo de importação existente, do seletor de
documentos (SAF), do Room v4 e das telas de importação atuais.

---

## Complexity Tracking

Nenhuma violação constitucional. A complexidade adicional é: (a) uma política de limites injetável,
(b) um contador de bytes/entradas durante a leitura, (c) um tokenizador de profundidade e (d) uma
inspeção textual de DTD — todos justificados por FR-1201–FR-1233 e registrados em `research.md`, sem
nova tabela, novo módulo, nova dependência ou novo fluxo de produto.
