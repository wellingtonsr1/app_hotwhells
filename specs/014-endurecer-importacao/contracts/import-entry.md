# Contrato — Entrada da importação (`TransferIo.readImportText`)

**Requisitos**: FR-1223, FR-1228, FR-1229, FR-1232 · **Modelo**:
[`../data-model.md`](../data-model.md) §4 · **Pesquisa**: [`../research.md`](../research.md) R-01, R-08

Este contrato descreve o caminho entre o seletor de documentos (SAF) e o `XlsxReader`. É a
**entrada** que o achado AF-01 encontrou lendo o arquivo inteiro antes de qualquer limite.

---

## 1. Detecção de tipo sem ler o arquivo inteiro

1. Abrir `contentResolver.openInputStream(source)` e envolver em `BufferedInputStream`.
2. `mark(2)` e ler **no máximo 2 bytes**; `reset()`.
3. Decidir XLSX se **qualquer** condição for verdadeira:
   - os dois primeiros bytes são `P` e `K` (assinatura ZIP);
   - o MIME contém `spreadsheet` (ex.: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`);
   - o MIME é `application/vnd.ms-excel`;
   - o nome de exibição (`OpenableColumns.DISPLAY_NAME`) termina em `.xlsx` ou `.xlsm`.
4. Caso contrário, o caminho é CSV — **exatamente** o de hoje.
5. A detecção **não** lê o restante do arquivo; o fluxo é reaberto/reaproveitado para a leitura
   limitada.

---

## 2. Limite do arquivo compactado (só XLSX)

1. No caminho XLSX, ler o fluxo em blocos de 64 KB até **20 MB + 1 byte**.
2. Acima de 20 MB → fechar o fluxo e lançar `CsvFormatException` com
   `E012: pacote XLSX acima do limite de tamanho.`
3. O limite é aplicado **antes** de qualquer leitura integral e **antes** de chamar o
   `XlsxReader`; o arquivo nunca é carregado inteiro antes da verificação (FR-1228/FR-1229).
4. `OpenableColumns.SIZE`, `DocumentFile.length()` e `AssetFileDescriptor.length()` **não** são a
   fonte da decisão: podem vir `-1` ou mentir; o contador real decide.
5. O limite do XLSX **não** se aplica ao CSV: o caminho CSV continua com `readBytes()` e
   `String(bytes, UTF_8)` como hoje (FR-1223).

---

## 3. Caminho XLSX

1. Bytes limitados (≤ 20 MB) são passados para `XlsxReader.toCsv(bytes)`.
2. O `XlsxReader` aplica os limites de descompactação e a inspeção de DTD (contrato
   [`xlsx-reader.md`](./xlsx-reader.md)).
3. O resultado (`XlsxReadResult.csv`) segue o pipeline de pré-visualização/aplicação existente.
4. Nenhuma transação é aberta na leitura; a aplicação (`CsvImportService.apply`) continua atômica e
   inalterada.

---

## 4. `.xls`, `.xlsm` e formatos fora do escopo

| Entrada | Contrato |
|---|---|
| `.xlsx` | aceito; limites e inspeção acima |
| `.xlsm` | aceito como OOXML; macros ignoradas, nada executado (D-17/FR-1232) |
| `.xls` binário renomeado para `.xlsx` | recusado com `E013: pacote XLSX inválido ou truncado.` (não é ZIP) |
| `.ods` | fora do escopo; comportamento atual (não é ZIP/planilha) |
| CSV | inalterado; sem limite de 20 MB, sem `XlsxReader` |
| planilha protegida/criptografada | fora do escopo; erro atual |

- `.xlsm` não ganha leitor de macro nem permissão; a ausência de interpretador de macro é uma
  propriedade do código, não uma promessa nova.
- Nenhuma permissão nova; nenhuma dependência nova; nenhum `ContentProvider` novo.

---

## 5. Mensagem e fluxo de recusa

1. A recusa chega à tela pelo `state.failure` existente; o cartão `import_error_title` já exibe a
   mensagem e o botão `import_dismiss`.
2. A mensagem começa pelo código (`E011`–`E014`) e é fixa, sem caminho, URI, nome de entrada,
   parte, hash ou trecho do conteúdo.
3. A recusa desliga `busy` e permite escolher outro arquivo; nenhum estado de carregamento fica
   preso (FR-1218).
4. Nada é gravado: banco com o mesmo hash de antes; nenhuma linha/entidade/auditoria/índice.
5. Fonte 200%, TalkBack, contraste ≥ 4.5:1 e alvo ≥ 48 dp continuam valendo; a tela não muda de
   estrutura.

---

## 6. Testes de contrato

| Classe | Cobre |
|---|---|
| `ImportSourceTest` | §1, §2, §4: assinatura/MIME sem leitura integral, 20 MB → E012, CSV inalterado, `.xls` → E013, `.xlsm` aceito |
| `CsvImportPipelineTest` | E011–E014 com mensagem pt-BR; E001–E010 intactos |
| `CsvImportServiceTest` | recusa antes da transação; hash do banco idêntico |
| `ImportFlowTest` | §5: escolher → recusar → mensagem → fechar → escolher outro |
| `ImportAccessibilityTest` | §5: fonte 200%, TalkBack, contraste, 48 dp, temas |
| `MultiWindowTest` | janela dividida não apaga estado da importação |
| `ImportScaleTest` | 10.000 linhas dentro de 10% do tempo atual |
