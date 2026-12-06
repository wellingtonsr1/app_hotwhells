# Contrato — `XlsxReader` endurecido

**Requisitos**: FR-1201–FR-1233 · **Modelo**: [`../data-model.md`](../data-model.md) · **Pesquisa**:
[`../research.md`](../research.md) R-01–R-12

Este contrato descreve o comportamento observável do leitor. Nomes de classe e de função aparecem
como alvo de implementação/teste, não como requisito de produto.

---

## 1. Entrada

| Item | Contrato |
|---|---|
| Formato | pacote OOXML (ZIP) com a primeira aba em `xl/worksheets/sheetN.xml` |
| Entrada pública | `XlsxReader.toCsv(bytes: ByteArray): XlsxReadResult` — inalterada |
| Entrada interna | `XlsxReader.toCsv(bytes: ByteArray, limits: XlsxLimits): XlsxReadResult` — só teste |
| Limites | `XlsxLimits.PRODUCTION`: 20 MB compactado, 512 entradas, 32 MB por entrada, 96 MB no total, 256 níveis |
| Nada em disco | nenhum arquivo é extraído; o pacote é lido em memória |
| Nada gravado | o leitor não abre transação, não grava e não altera o banco |

---

## 2. Leitura em fluxo e limites

1. O primeiro `nextEntry` é lido; cada entrada, **inclusive diretório**, incrementa o contador de
   entradas **antes** de qualquer leitura.
2. Contador acima de `maxEntries` (512) → `E012`, sem ler o restante.
3. Cada entrada não diretório é lida em blocos de 32 KB com orçamento de `maxEntryBytes` (32 MB) e
   de `maxTotalBytes` restante (96 MB); ao ultrapassar qualquer um, a leitura para e o pacote é
   recusado com `E012`, sem terminar de descompactar.
4. O `ZipEntry.size` declarado **não** é usado para aceitar; `-1` ou valor mentiroso não impede o
   contador real de recusar.
5. Valor **exatamente** no limite é aceito; o limite é ultrapassado apenas **acima** dele.
6. ZIP inválido, truncado ou entrada corrompida → `E013`, com mensagem fixa e sem nome de entrada.
7. Entrada de diretório é ignorada como linha e **conta** para o limite; entrada vazia é aceita.
8. Nome com `..` ou `/` é só chave em memória; nenhum arquivo é gravado (não há path traversal).

---

## 3. Inspeção de DTD/entidade (garantia)

1. Antes de qualquer parse, cada entrada cujo nome termina em `.xml` ou `.rels` é inspecionada por
   texto — **inclusive** as não usadas pela primeira aba e as de `docProps`, `_rels`, `[Content_Types]`
   quando forem XML.
2. A inspeção reconhece `<!` seguido de espaços opcionais e de `DOCTYPE` ou `ENTITY`, sem diferenciar
   caixa. Encontrar → `E011`, antes do parse.
3. A inspeção é **fail closed**: `<!DOCTYPE`/`<!ENTITY` dentro de comentário XML ou CDATA também
   recusa (`D-18`).
4. A **palavra** `DOCTYPE`/`ENTITY` como texto de célula é aceita: no XML ela não tem o `<!` ou está
   escapada (`&lt;!DOCTYPE`), e a inspeção só reconhece o token `<!`.
5. Nenhum recurso externo é resolvido: nenhum arquivo, rede ou URI; nenhuma entidade é expandida;
   nenhuma sentinela aparece em campo, pré-visualização, relatório, mensagem ou log.
6. Partes binárias não são inspecionadas como XML; uma entrada com nome `.xml` que não é XML e contém
   o token é recusada (fail closed), sem tentar parse.

---

## 4. Parser endurecido (defesa em profundidade)

1. `DocumentBuilderFactory` com `isNamespaceAware = false` (mantido) e
   `isExpandEntityReferences = false`.
2. `setXIncludeAware(false)`, quando disponível, em `runCatching`.
3. `setFeature` para `disallow-doctype-decl`, `external-general-entities`,
   `external-parameter-entities` e `load-external-dtd` com `false`, **cada um** em `runCatching`.
4. Feature não suportada pelo parser do Android é registrada como indisponível e **não** derruba a
   leitura nem desabilita a inspeção; a garantia continua sendo §3 (III.11, FR-1207).
5. `EntityResolver` vazio devolve `InputSource(StringReader(""))` para qualquer resolução externa.
6. Nenhuma dependência nova de parser/sanitização; apenas `javax.xml.parsers` e `org.w3c.dom`.

---

## 5. Profundidade

1. `XmlDepthGuard` conta a profundidade dos elementos antes do parse:
   - ignora comentário `<!-- -->`, CDATA `<![CDATA[ ]]>`, instrução `<? ?>` e declaração `<?xml ?>`;
   - conta `<nome ...>` e `</nome>`; `/>` autofechado não aumenta;
   - profundidade acima de **256** → `E014`;
   - XML malformado (tag não fechada, `<` solto) → `E014`, com mensagem fixa e sem detalhe do parser.
2. A verificação ocorre **depois** da inspeção de DTD (§3) e **antes** do parse (§4).
3. 256 níveis é aceito; 257 é recusado; o teste usa limites reduzidos para não criar XML gigante.

---

## 6. Texto

1. `textContent` do DOM é usado **uma única vez** para `sharedStrings`, `inlineStr` e valor.
2. `unescapeXml` é removido; nenhuma segunda substituição de `&lt;`, `&gt;`, `&quot;`, `&apos;` ou
   `&amp;`.
3. Resultado esperado:

| XML na célula | Texto no CSV |
|---|---|
| `&amp;amp;` (literal `&amp;`) | `&amp;` |
| `A &amp; B` | `A & B` |
| `x &lt; y` | `x < y` |
| `&amp;lt;` (literal `&lt;`) | `&lt;` |
| rich text com dois `t` | runs concatenados, na ordem |
| `xml:space` | espaços preservados como o parser entrega |

4. Acentos e emoji são preservados; nenhuma normalização nova é aplicada.
5. O CSV de saída continua com o mesmo número de linhas e a mesma forma; a única diferença é a
   correção do texto com `&amp;`/`&lt;` literal.

---

## 7. Erros

| Código | Condição | Mensagem fixa |
|---|---|---|
| `E011` | DTD/entidade em qualquer parte XML/`.rels`, inclusive não usada, comentário ou CDATA | `E011: pacote XLSX com DTD ou entidade não é aceito.` |
| `E012` | compactado > 20 MB; entradas > 512; entrada > 32 MB; total > 96 MB | `E012: pacote XLSX acima do limite de tamanho.` |
| `E013` | ZIP inválido/truncado; entrada corrompida; não é pacote | `E013: pacote XLSX inválido ou truncado.` |
| `E014` | XML malformado; profundidade > 256 | `E014: planilha XLSX com estrutura inválida.` |

- Erro tipado: `CsvFormatException` existente, com `message` acima.
- Nenhum caminho, nome de entrada, parte, URI, hash ou trecho do conteúdo na mensagem.
- `E001`–`E010` continuam no relatório por linha, com o texto atual; `ImportErrorCode` não muda.

---

## 8. Precedência

```text
1. tamanho do arquivo compactado (20 MB)            -> E012   (entrada)
2. entradas (512) e bytes descompactados (32/96 MB) -> E012   (leitura)
3. DTD/entidade em .xml/.rels                      -> E011   (inspeção)
4. ZIP inválido/truncado/entrada corrompida         -> E013   (leitura)
5. profundidade e parse/estrutura                   -> E014   (guard/parse)
```

- Pacote com mais de uma violação recebe o código da primeira verificação que falhar.
- A ordem é a mesma em `TransferIo` e em `XlsxReader`; o teste de precedência cobre pacote
  simultaneamente acima do limite e com DTD → `E012`.

---

## 9. Injeção de limites (teste)

- `internal data class XlsxLimits` com `PRODUCTION`.
- `internal fun toCsv(bytes, limits)` para o teste; `public fun toCsv(bytes)` usa `PRODUCTION`.
- Valores reduzidos em teste (por exemplo, 3 entradas, 4 KB por entrada, 8 KB no total, 4 níveis)
  provam as bordas sem alocar 96 MB ou 512 entradas.
- Nenhum caminho de produção lê os limites de preferência, ambiente ou argumento do usuário.

---

## 10. Testes de contrato

| Classe | Cobre |
|---|---|
| `XlsxReaderTest` | comportamento atual: primeira aba, abas adicionais, cabeçalho, `inlineStr` |
| `XlsxSecurityTest` | §3, §4: DTD em `sharedStrings`, parte não usada, `.rels`, comentário/CDATA, entidade externa/parâmetro, `billion laughs`, palavra `DOCTYPE`, `<! doctype`, `.xlsm` |
| `XlsxLimitsTest` | §2: 513 entradas, 32 MB por entrada, 96 MB no total, `size` mentiroso, exatamente no limite |
| `XlsxTextDecodingTest` | §6: todos os casos da tabela, rich text, `xml:space`, acentos/emoji |
| `XlsxDepthTest` | §5: 256/257, malformado |
| `XlsxPackageTest` | §2: ZIP truncado, não ZIP, entrada corrompida, diretório, `..` |
| `XlsxFileSizeTest` | §2/entrada: 20 MB compactado com limites reduzidos |
| `XlsxReaderRegressionTest` | corpus legítimo Excel/Sheets/LibreOffice |
