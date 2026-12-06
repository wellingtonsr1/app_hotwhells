# Modelo de dados — Endurecer a importação de planilhas XLSX (014)

**Fase 1** · Nenhuma entidade nova em banco, nenhuma tabela, nenhuma migração e nenhuma mudança
de esquema. O modelo desta feature é de **leitura**: limites, resultado e erro. O banco continua o
mesmo; a transação de aplicação da importação (`CsvImportService.apply`) não muda (FR-1219/FR-1220).

---

## 1. `XlsxLimits` — política de limites (interna, não persistida)

| Campo | Tipo | Produção | Regra |
|---|---|---|---|
| `maxCompressedBytes` | Long | **20 MB** (`20 * 1024 * 1024`) | arquivo compactado acima → `E012` antes de ler tudo |
| `maxEntries` | Int | **512** | cada `nextEntry`, inclusive diretório, conta; 513 → `E012` |
| `maxEntryBytes` | Long | **32 MB** (`32 * 1024 * 1024`) | bytes descompactados de uma entrada; acima → `E012` |
| `maxTotalBytes` | Long | **96 MB** (`96 * 1024 * 1024`) | soma dos bytes descompactados; acima → `E012` |
| `maxDepth` | Int | **256** | profundidade de elementos XML; 257 → `E014` |

- `XlsxLimits` é `internal data class`, com `companion object { val PRODUCTION = ... }`.
- A sobrecarga `internal fun XlsxReader.toCsv(bytes, limits)` recebe os limites; a função pública
  `toCsv(bytes)` delega com `PRODUCTION` (R-10).
- Os testes usam valores reduzidos (por exemplo, 3 entradas, 4 KB por entrada, 8 KB no total,
  4 níveis) e **nunca** alteram `PRODUCTION`.
- Invariantes: `maxEntries > 0`; `maxEntryBytes > 0`; `maxTotalBytes ≥ maxEntryBytes`;
  `maxCompressedBytes > 0`; `maxDepth > 0`. Valores reduzidos em teste são apenas para prova; o
  comportamento de produção é fixo na spec.
- `maxCompressedBytes` é aplicado na **entrada** (`TransferIo.readImportText`), antes de o
  `XlsxReader` receber os bytes; `maxEntries`/`maxEntryBytes`/`maxTotalBytes`/`maxDepth` são
  aplicados no `XlsxReader`, durante a leitura.

---

## 2. `XlsxReadResult` — resultado existente, inalterado

| Campo | Tipo | Regra |
|---|---|---|
| `csv` | String | primeira aba convertida em CSV; mesma forma de hoje |
| `ignoredSheetCount` | Int | abas adicionais ignoradas; aviso mantido |
| `warnings` | List<String> | aviso de abas adicionais; nenhum texto novo |

Nenhum campo novo entra no resultado. O texto do CSV pode diferir apenas pela correção do duplo
unescape (R-06); o número de linhas e a forma do CSV não mudam.

---

## 3. `FileFailure` — erro de arquivo (não persistido)

| Campo | Tipo | Regra |
|---|---|---|
| `code` | `E011` \| `E012` \| `E013` \| `E014` | prefixo fixo da mensagem; não vira `ImportErrorCode` |
| `message` | String | pt-BR, fixa por código, sem caminho, nome de entrada, parte, hash ou trecho do conteúdo |

Transporte: `CsvFormatException` já existente, com `message = "<código>: <texto>"`. O
`ImportViewModel`/`TransferWorker` já capturam a exceção e a tela já exibe `state.failure`; nenhum
tipo novo, nenhuma coluna nova e nenhuma mudança no relatório de erros por linha (`E001`–`E010`).

| Código | Condição | Mensagem |
|---|---|---|
| `E011` | DTD/entidade em `.xml`/`.rels`, inclusive não usada, comentário ou CDATA | `E011: pacote XLSX com DTD ou entidade não é aceito.` |
| `E012` | compactado > 20 MB; entradas > 512; entrada > 32 MB; total > 96 MB | `E012: pacote XLSX acima do limite de tamanho.` |
| `E013` | ZIP inválido/truncado; entrada corrompida; arquivo que não é pacote | `E013: pacote XLSX inválido ou truncado.` |
| `E014` | XML malformado; profundidade > 256 | `E014: planilha XLSX com estrutura inválida.` |

Invariantes:
- Toda recusa é atômica: nada é gravado, nenhuma transação é aberta (FR-1219).
- A mensagem não contém `entry.name`, caminho do arquivo, URI, parte interna, hash ou conteúdo
  (FR-1211, III.8).
- `E001`–`E010` continuam no relatório por linha, com o mesmo texto (FR-1221).
- O código escolhido é o da primeira verificação na ordem de R-09/D-16.

---

## 4. Fluxo de estados da importação (sem persistência)

```text
[inicial]
  -- escolher arquivo --> [lendo]
  [lendo] -- válido ----------------> [pré-visualização]
  [lendo] -- E011/E012/E013/E014 ----> [recusa: código + mensagem + fechar]
  [recusa] -- fechar ----------------> [inicial]        (permite escolher outro)
  [recusa] -- escolher outro --------> [lendo]
  [pré-visualização] -- importar -----> [aplicando]     (inalterado)
  [aplicando] -- sucesso/falha -------> [resultado]     (inalterado)
```

- `busy` já cobre `lendo` e `aplicando`; a recusa **sempre** o desliga (FR-1218).
- Nenhum estado novo é persistido; nenhuma preferência, nenhum `DataStore` e nenhum banco.
- A recusa não apaga a coleção: o banco permanece com o mesmo hash de antes (FR-1219).

---

## 5. Entidades existentes intocadas

| Entidade/arquivo | Situação |
|---|---|
| `ManufacturerEntity`, `BrandEntity`, `CarModelEntity`, `VariantEntity`, `ExemplarEntity`, `AcquisitionEntity`, `CollectionEntity`, `LocationEntity`, `ColorEntity`, `SeriesEntity` | sem mudança de campo, tabela, DAO ou migração |
| `CsvImportService.apply` / `withTransaction` | sem mudança; a transação continua única e atômica |
| `ImportPreview`, `ImportRowResult`, `ImportProblem`, `ImportErrorCode` | sem mudança de campo ou valor; `E001`–`E010` intactos |
| `ImportApplyResult`, `TransferOutput` | sem mudança de contrato |
| `AndroidManifest.xml`, `applicationId`, backup, permissões | sem mudança |

---

## 6. Validações derivadas dos requisitos

| Regra | Requisito |
|---|---|
| Compactado acima de 20 MB → `E012` antes de ler tudo | FR-1228, NFR-1211, SC-1211 |
| 513 entradas, 32 MB por entrada ou 96 MB no total → `E012` durante a leitura | FR-1201–FR-1205, FR-1231 |
| `size` declarado `-1`/mentiroso não decide; contador real decide | FR-1204, NFR-1201 |
| DTD/entidade em qualquer `.xml`/`.rels`, inclusive não usada, `.rels`, comentário ou CDATA → `E011` | FR-1206, FR-1230, FR-1233 |
| Nenhum recurso externo resolvido; sentinela ausente | FR-1208 |
| 257 níveis ou XML malformado → `E014` | FR-1210, FR-1211 |
| Texto do DOM uma vez; `&amp;`/`&lt;` literais preservados | FR-1212–FR-1215 |
| `.xlsm` aceito, macro ignorada, nada executado | FR-1232 |
| Recusa atômica, banco com o mesmo hash | FR-1219 |
| Mensagem fixa, sem caminho/conteúdo, com código | FR-1211, FR-1216–FR-1218 |
| CSV inalterado | FR-1223, FR-1229 |

---

## 7. O que **não** muda

`core:domain`, DAOs, Room, migrações, backup, restauração, exportação, relatórios, telas de
negócio, abas, `applicationId`, `versionName`/`versionCode`, permissões, `AndroidManifest.xml`,
dependências (`gradle/libs.versions.toml`) e `CsvImportService.apply`. O contrato de 30 colunas,
10.000 linhas e 20 MB continua o mesmo; a única mudança é a verificação do arquivo antes da leitura.
