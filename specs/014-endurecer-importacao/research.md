# Research — Endurecer a importação de planilhas XLSX (014)

**Data**: 2026-12-04 · **Fase 0** do `/speckit-plan`

Cada decisão abaixo resolve um ponto que a especificação deixou em aberto na checklist de
planejamento. A spec fixou o **quê** (D-01–D-19); aqui fica o **como**, com a alternativa
rejeitada. Nenhuma dependência nova é necessária.

---

## R-01 — Limite de 20 MB do arquivo compactado aplicado na leitura, não no tamanho declarado

**Decisão**: `TransferIo.readImportText` lê o fluxo do SAF em blocos de 64 KB até o limite de
20 MB + 1 byte. Se passar de 20 MB, fecha o fluxo e lança `CsvFormatException` com
`E012` e mensagem fixa. O `OpenableColumns.SIZE`, o `DocumentFile.length()` e o
`AssetFileDescriptor.length` **não** são a fonte da decisão: podem vir `-1` ou mentir. O limite
só é aplicado ao caminho XLSX; o caminho CSV continua com `readBytes()` como hoje.

**Por quê**: o tamanho declarado pelo provedor não é confiável; a leitura limitada prova o
tamanho real e fecha o caminho que o achado AF-01 encontrou (o arquivo era lido inteiro antes de
qualquer limite). 20 MB é o limite já fixado no contrato (`import-format.md`) e na clarificação de
2026-12-04; acima disso o arquivo não é uma planilha de 10.000 linhas razoável.

**Alternativas consideradas**:

- *Confiar em `OpenableColumns.SIZE`*: provedores podem devolver `-1`, e um valor mentiroso
  deixaria o arquivo passar; o contador real é barato e determinístico.
- *Ler tudo e medir depois*: é exatamente o defeito que a feature corrige (OOM antes do limite).
- *Limitar também o CSV*: contraria FR-1223 e o escopo aprovado; o CSV grande fica registrado
  como S-07 em `spec.md`.

**Contrato atualizado**: [`contracts/import-entry.md`](./contracts/import-entry.md) §2.

---

## R-02 — Leitura do ZIP em fluxo, com contador de entradas e de bytes

**Decisão**: `XlsxReader.readEntries` troca `result[entry.name] = zip.readBytes()` por uma leitura
em blocos de 32 KB. Para cada `nextEntry` (inclusive diretório, que é ignorado mas conta), o
contador de entradas é incrementado e comparado com **512**. Cada entrada é lida em um
`ByteArrayOutputStream` com orçamento de **32 MB** e o total acumulado com **96 MB**; ao ultrapassar,
a leitura para e o pacote é recusado com `E012`, sem terminar de descompactar. O `entry.size`
declarado não é usado para aceitar; ele pode ser `-1` ou mentiroso.

**Por quê**: um ZIP de 100 KB pode declarar 1 KB e expandir 40 MB (zip bomb); só o contador real
prova o limite. A leitura em fluxo não extrai para disco (D-05) e mantém o pico de memória próximo
do limite de 20 MB compactado + margem (NFR-1211/SC-1211). Uma entrada que excede o limite é
recusada **durante** a leitura, não depois; o app não aloca os 40 MB.

**Alternativas consideradas**:

- *Confiar em `ZipEntry.size` e recusar antes de ler*: um `size` mentiroso (`-1`) passa; a leitura
  limitada prova.
- *Extrair para `cacheDir` e medir em disco*: D-05 proíbe extrair; além disso, um arquivo de 96 MB
  no cache consumiria armazenamento e exigiria limpeza.
- *Ler todas as entradas e medir no fim*: o OOM acontece antes de a medição terminar.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §2.

---

## R-03 — Inspeção textual de DTD/entidade em todas as partes `.xml` e `.rels`, antes do parse

**Decisão**: antes de qualquer parse, `XlsxReader` percorre as entradas cujo nome termina em
`.xml` ou `.rels` (inclusive as não usadas pela primeira aba) e procura a sequência `<!` seguida de
espaços opcionais e de `DOCTYPE` ou `ENTITY`, sem diferenciar caixa. Se encontrar, recusa o pacote
com `E011` antes do parse. A inspeção é **fail closed**: vale também dentro de comentário XML e
CDATA. A palavra `DOCTYPE`/`ENTITY` como texto de célula **não** é declaração: no XML ela aparece
como `DOCTYPE`, sem o `<!`, ou escapada como `&lt;!DOCTYPE`; a inspeção só reconhece o token `<!`.

**Por quê**: a configuração padrão do `DocumentBuilderFactory` permite DTD e entidades, e a
resolução externa depende do parser do aparelho; recusar antes do parse é a única garantia que não
depende da plataforma (D-01, FR-1206). Inspecionar todas as partes fecha a superfície: uma parte
não usada hoje pode ser usada amanhã, e a inspeção é barata. O reconhecimento de `<!` evita o falso
positivo com a palavra em texto de célula (FR-1209) e é determinístico o suficiente para testar.

**Alternativas consideradas**:

- *Inspecionar só `sharedStrings` e a primeira aba*: uma parte não usada (`docProps`, `styles`,
  `.rels`) com DTD passaria; a spec fixou todas as partes XML (D-15).
- *Parsear primeiro e inspecionar o DOM*: o parse já teria resolvido a entidade; a garantia viria
  tarde demais.
- *Inspecionar comentários com um parser XML*: exigiria parse antes da inspeção; o scan textual é
  mais barato e a decisão é fail closed (D-18).

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §3.

---

## R-04 — Parser endurecido como defesa em profundidade, sem depender dele

**Decisão**: `newDocument` configura o `DocumentBuilderFactory` com
`isExpandEntityReferences = false`, `setXIncludeAware(false)` quando disponível e, em blocos
independentes de `runCatching`, `setFeature` para `disallow-doctype-decl`,
`external-general-entities`, `external-parameter-entities` e `load-external-dtd` com valor `false`.
Cada feature não suportada pelo parser do Android é registrada como indisponível e **não** derruba a
leitura; a garantia continua sendo a inspeção textual (R-03). Um `EntityResolver` vazio devolve
`InputSource(StringReader(""))` para qualquer tentativa de resolução externa. `isNamespaceAware`
continua `false`.

**Por quê**: a plataforma Android usa versões diferentes do parser e nem toda feature Xerces está
disponível; tratar cada `setFeature` como obrigatório faria a leitura falhar em aparelho real ou
seria desabilitada para “funcionar”, violando III.11. A inspeção textual é a garantia; o parser
endurecido reduz a superfície quando a feature existe (D-02, FR-1207). O `EntityResolver` é a última
barreira se uma entidade escapar da inspeção.

**Alternativas consideradas**:

- *Só o parser endurecido*: em parser que não suporta `disallow-doctype-decl`, a proteção sumiria;
  a spec exige a inspeção como garantia.
- *Só a inspeção*: o parser ainda ficaria aberto como defesa em profundidade; a spec pede as duas.
- *Trocar por um parser de XML externo*: dependência nova, proibida (D-10/R.13).

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §4.

---

## R-05 — Profundidade máxima de 256 níveis verificada antes do parse

**Decisão**: `XmlDepthGuard.maxDepth(bytes)` percorre o XML como texto e conta a profundidade dos
elementos: ignora comentário `<!-- -->`, CDATA `<![CDATA[ ]]>`, instrução de processamento `<? ?>`
e a declaração `<?xml ?>`; conta `<nome ...>` e `</nome>` (com ou sem espaço) e trata `/>` como
autofechamento (não aumenta). Se a profundidade passar de **256**, recusa com `E014` antes do parse;
se o XML estiver malformado (tag não fechada, `<` solto), também recusa com `E014`, sem detalhe do
parser. O guard é executado depois da inspeção de DTD (R-03) e antes de `newDocument`.

**Por quê**: o DOM não expõe limite de profundidade; um XML de 10.000 níveis derruba a pilha durante
o parse ou a travessia. O tokenizador é barato, ignora o que não é elemento e é testável em JVM
(256 aceito, 257 recusado). A ordem — DTD antes da profundidade — segue D-16: uma bomba de DTD é
recusada sem varrer a estrutura.

**Alternativas consideradas**:

- *Limite no `DocumentBuilder`*: não existe API de profundidade no parser da plataforma.
- *Parsear e medir o DOM depois*: a pilha pode estourar antes da medição; o guard teria chegado
  tarde.
- *Limite por número de tags*: não mede profundidade; um XML plano com 1.000.000 de tags passaria.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §5.

---

## R-06 — `textContent` do DOM uma única vez; `unescapeXml` removido

**Decisão**: remover `XlsxReader.unescapeXml` e todas as suas chamadas. O texto de
`sharedStrings` (`collectText`), de `inlineStr` (`collectText`) e de valor (`childText`) passa a ser
usado como o DOM entrega. O `&amp;` literal de uma célula, que no XML é `&amp;amp;`, chega como
`&amp;` e **permanece** `&amp;`; `&lt;` literal chega como `&lt;` e permanece; `A & B` e `x < y`
permanecem como estão.

**Por quê**: o DOM já resolve `&amp;`, `&lt;`, `&gt;`, `&quot;` e `&apos;`; a substituição manual
era um **segundo** unescape e corrompia texto (AF-01, D-06). O texto do DOM é a fonte única; a
correção é a esperada e precisa ser documentada no contrato, porque reimportar um arquivo antigo com
`&amp;` literal passa a dar o resultado correto.

**Alternativas consideradas**:

- *Manter `unescapeXml` só para `inlineStr`*: o DOM já decodificou; o segundo unescape continuaria
  corrompendo.
- *Escapar de novo antes de usar*: duplicaria a transformação no sentido oposto e quebraria `&`.
- *Usar `getTextContent()` e “consertar” só `&amp;`*: ainda seria uma segunda transformação e
  quebraria `&amp;` literal.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §6.

---

## R-07 — E011–E014 em `CsvFormatException`, com mensagem fixa em pt-BR; E001–E010 intactos

**Decisão**: os erros de arquivo usam a exceção tipada já existente `CsvFormatException`, com a
mensagem começando pelo código:

| Código | Situação | Mensagem (fixa, sem detalhe do arquivo) |
|---|---|---|
| `E011` | parte XML com DTD/entidade, inclusive não usada, `.rels`, comentário ou CDATA | `E011: pacote XLSX com DTD ou entidade não é aceito.` |
| `E012` | arquivo compactado acima de 20 MB, mais de 512 entradas, 32 MB por entrada ou 96 MB no total | `E012: pacote XLSX acima do limite de tamanho.` |
| `E013` | ZIP inválido/truncado, entrada corrompida ou arquivo que não é um pacote válido | `E013: pacote XLSX inválido ou truncado.` |
| `E014` | XML malformado ou aninhamento acima de 256 níveis | `E014: planilha XLSX com estrutura inválida.` |

`ImportErrorCode` continua E001–E010 e não ganha valores novos: E011–E014 são erros de arquivo, não
de linha, e a tela já mostra `state.failure` com a mensagem. Nenhuma mensagem interpola caminho,
nome de entrada, parte, hash ou trecho do conteúdo (III.8/FR-1211).

**Por quê**: `CsvFormatException` já é o erro tipado que o `ImportViewModel` e o `TransferWorker`
capturam, e o cartão de erro já exibe `it.message`; criar um segundo tipo de erro para o arquivo
seria uma estrutura paralela para o mesmo fluxo (II.5). O código no início da mensagem é
correlacionável no log e legível na tela (V.6, V.7). E001–E010 continuam no relatório de erros por
linha, sem mudança de texto (FR-1221).

**Alternativas consideradas**:

- *Adicionar E011–E014 a `ImportErrorCode`*: mudaria o enum de erro por linha e o relatório CSV,
  que não têm esses erros; confundiria linha com arquivo.
- *Novo `XlsxSecurityException` público*: segunda exceção para o mesmo fluxo, sem ganho; a tela não
  precisa de tipo, precisa de mensagem e código.
- *Mensagem com nome da entrada*: vazaria conteúdo do arquivo (III.8) e quebraria o teste de
  sentinela.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §7 e
[`contracts/import-format-amendment.md`](./contracts/import-format-amendment.md).

---

## R-08 — `.xlsm` aceito como planilha; macros ignoradas e nada executado

**Decisão**: `.xlsm` continua entrando pelo caminho XLSX (assinatura `PK`/MIME de planilha) e é
lido como qualquer OOXML. Nenhuma macro é interpretada ou executada: o leitor só lê o XML de dados e
ignora as partes `vbaProject.bin`. O arquivo não é recusado e o comportamento é o mesmo de hoje.

**Por quê**: o leitor nunca executou macro; recusar `.xlsm` quebraria usuários que exportam nesse
formato (D-17). A aceitação mantém o comportamento atual, e a ausência de interpretador de macro é
uma propriedade do código, não uma promessa nova. Nenhuma dependência ou permissão é adicionada.

**Alternativas consideradas**:

- *Recusar `.xlsm` com E013*: reduziria a superfície, mas quebraria o fluxo atual sem necessidade;
  o arquivo não é executado.
- *Aceitar e tentar ler a macro*: exigiria um interpretador de VBA, dependência nova e superfície
  muito maior.

**Contrato atualizado**: [`contracts/import-entry.md`](./contracts/import-entry.md) §4.

---

## R-09 — Precedência determinística: compactado → descompactado → DTD/entidade → parse

**Decisão**: a ordem de verificação é:

1. tamanho do arquivo compactado (20 MB) → `E012`;
2. entradas e bytes descompactados (512/32 MB/96 MB) → `E012`;
3. DTD/entidade em `.xml`/`.rels` → `E011`;
4. profundidade e parse/estrutura → `E014` (ZIP inválido → `E013` na etapa 2).

Um pacote com mais de uma violação recebe o código da primeira verificação que falhar. A ordem é a
mesma em `TransferIo` e em `XlsxReader`, para que o teste seja determinístico.

**Por quê**: verificações baratas primeiro, e nenhuma descompactação de uma bomba para descobrir um
DTD (D-16). A ordem também evita que um arquivo de 2 GB chegue ao parser: o limite da entrada falha
antes (FR-1228). Um pacote que é ZIP inválido e tem DTD recebe E013 (pacote), não E011, porque não
há parte XML para inspecionar.

**Alternativas consideradas**:

- *DTD antes do tamanho*: exigiria descompactar uma bomba para inspecionar as partes; o limite deve
  vir primeiro.
- *Parse antes de DTD*: o parse resolveria a entidade antes da inspeção.
- *Sem ordem definida*: o código do erro dependeria da implementação e o teste ficaria instável.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §8.

---

## R-10 — Limites injetáveis apenas em teste, com valores reduzidos

**Decisão**: `XlsxReader` ganha uma sobrecarga `internal fun toCsv(bytes: ByteArray, limits:
XlsxLimits)` e a pública `toCsv(bytes)` delega com `XlsxLimits.PRODUCTION`. `XlsxLimits` é `internal
data class` com os cinco limites. Os testes de `:core:data` (mesmo módulo) chamam a sobrecarga com
valores pequenos — 3 entradas, 4 KB por entrada, 8 KB no total, 4 níveis — para provar as bordas sem
alocar 96 MB ou 512 entradas. A produção nunca passa valores reduzidos; nenhum caminho público
expõe a sobrecarga.

**Por quê**: um teste que precisa de um arquivo de 97 MB seria lento e pesado; a injeção prova a
mesma regra com valores pequenos (D-11). A sobrecarga interna preserva a API pública de `XlsxReader`
e não muda o chamador (`TransferIo`/`TransferWorker`), que continua usando `toCsv(bytes)`.

**Alternativas consideradas**:

- *Constantes fixas e teste com arquivo gigante*: pesado e frágil; a suíte passaria a alocar 96 MB.
- *Tornar `XlsxLimits` público*: ampliaria a API sem consumidor externo; a política é detalhe de
  `core:data`.
- *Injetar por variável de ambiente ou preferência*: mudaria comportamento em produção e abriria
  caminho para afrouxar o limite.

**Contrato atualizado**: [`contracts/xlsx-reader.md`](./contracts/xlsx-reader.md) §9.

---

## R-11 — Nenhuma dependência nova e nenhum ADR de tecnologia

**Decisão**: usar apenas `java.util.zip`, `javax.xml.parsers`, `org.w3c.dom` e `java.io` da
plataforma, além de `android.content.ContentResolver`/`OpenableColumns` já usados por
`feature/transfer`. `gradle/libs.versions.toml` não muda; nenhuma biblioteca de sanitização de XML,
de XLSX ou de streaming entra no projeto. Nenhum ADR é necessário: não há escolha de tecnologia
nova, apenas correção de código existente (R.4 vale para escolha, e não há escolha).

**Por quê**: toda a funcionalidade é composição de APIs já usadas; uma biblioteca de XLSX/sanitização
seria dependência nova, com licença, tamanho e superfície a avaliar, e violaria R.13/D-10. O leitor
atual já lê o formato necessário; o que falta é limite e inspeção.

**Alternativas consideradas**:

- *Apache POI ou outra biblioteca de XLSX*: dependência grande, licença, método e superfície nova;
  o requisito é recusar, não ler mais formatos.
- *Biblioteca de sanitização de XML*: o parser e a inspeção já resolvem; dependência nova sem ganho.
- *`XmlPullParser` no lugar do DOM*: reescreveria o leitor inteiro sem necessidade; o DOM já
  entrega o texto.

---

## R-12 — Testes: JVM para regras, instrumentados para fluxo e adaptação

**Decisão**:

| Camada | Cobertura |
|---|---|
| `:core:data:testDebugUnitTest` | limites, DTD/entidade, texto, profundidade, pacote, regressão do leitor; corpus legítimo e hostil em memória |
| `:app:testDebugUnitTest` | detecção de tipo e limite na entrada, E011–E014 no pipeline, E001–E010 intactos, CSV preservado, recusa antes da transação |
| `:app:connectedDebugAndroidTest` | segurança em API 26/36, fluxo de recusa e nova escolha, acessibilidade, janela dividida |
| Regressão | `XlsxReaderTest`, `CsvImportServiceTest`, `CsvImportPipelineTest`, suíte de importação, `lintDebug` |

**Por quê**: as regras de limite, inspeção, profundidade e texto são puras e baratas em JVM; o
`TransferIo` depende de `ContentResolver` e do SAF, e o fluxo de recusa depende de tela, então só se
provam instrumentados (V.1, V.2, V.10). Nenhum teste é removido ou afrouxado; os existentes que
mudam de assinatura mantêm as mesmas asserções (V.4).

**Alternativas consideradas**:

- *Tudo instrumentado*: lento e frágil; regra pura não precisa de aparelho.
- *Tudo em JVM com mock de `ContentResolver`*: não prova o SAF, a permissão nem o fluxo de tela.
- *Não testar a entrada e confiar no `XlsxReader`*: o limite de 20 MB e a detecção de tipo ficariam
  sem prova; o defeito que o achado encontrou está justamente na entrada.
