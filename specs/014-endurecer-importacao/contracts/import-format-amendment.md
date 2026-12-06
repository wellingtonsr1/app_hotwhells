# Emenda proposta — Contrato de importação (`specs/001-diecast-collector/contracts/import-format.md`)

**Requisitos**: FR-1201–FR-1233 · **Contrato alterado**:
[`specs/001-diecast-collector/contracts/import-format.md`](../../001-diecast-collector/contracts/import-format.md)

Este arquivo descreve a **emenda** que a implementação da 014 deve aplicar ao contrato 001. O
contrato 001 **não** é alterado nesta fase de planejamento; a emenda entra junto com o código, na
mesma entrega, e o contrato continua sendo a fonte única do que o app aceita ler.

---

## 1. Tabela “Formatos aceitos” — substituir por

| Item | Regra |
|---|---|
| Extensões | `.csv`, `.xlsx` (primeira planilha do arquivo), `.xlsm` (OOXML; macros ignoradas) |
| Codificação | UTF-8 (com ou sem BOM); Latin-1 aceito apenas com aviso na pré-visualização |
| Delimitador CSV | `,` ou `;`, detectado pela primeira linha |
| Cabeçalho | obrigatório, na primeira linha |
| Limite de linhas | 10.000 linhas por arquivo |
| Limite do arquivo | **20 MB** para o arquivo **compactado** (XLSX); CSV mantém o comportamento atual |
| Limite de descompactação | **512 entradas**, **32 MB por entrada**, **96 MB no total** |
| Limite de estrutura | **256 níveis** de aninhamento XML |
| Planilha | o app lê a primeira aba; abas adicionais são ignoradas com aviso |
| Segurança | nenhum DTD/entidade; nenhum recurso externo; nenhum texto decodificado duas vezes |
| Fora do escopo | `.xls` binário, `.ods`, planilha criptografada; CSV grande e leitura integral (S-07) |

---

## 2. Seção “Fases da importação” — ajustar as fases 1 e 2

1. **Leitura**: abre o arquivo via SAF, detecta o tipo nos **primeiros bytes** (assinatura ZIP ou
   MIME de planilha) e aplica o limite de **20 MB do arquivo compactado** antes de ler tudo; CSV
   segue o caminho atual.
2. **Parse**: converte cada linha em um registro tipado; **antes**, o XLSX passa pela inspeção de
   DTD/entidade e pelos limites de descompactação e profundidade; nunca grava.

As fases 3–7 (validação, duplicidade, pré-visualização, confirmação e aplicação) permanecem
inalteradas.

---

## 3. Seção “Relatório de erros” — acrescentar

| Código | Significado | Ação sugerida ao usuário |
|---|---|---|
| `E011` | pacote XLSX com DTD ou entidade | escolher um arquivo sem DTD/entidade; nada foi importado |
| `E012` | pacote XLSX acima do limite de tamanho | reduzir o arquivo/planilha; nada foi importado |
| `E013` | pacote XLSX inválido ou truncado | escolher um arquivo `.xlsx`/`.xlsm` válido; nada foi importado |
| `E014` | planilha XLSX com estrutura inválida | corrigir/reexportar a planilha; nada foi importado |

Os códigos `E001`–`E010` permanecem com o mesmo significado, o mesmo texto e o mesmo relatório
`linha,campo,codigo,mensagem,valor_informado`.

---

## 4. Seção “Garantias” — acrescentar

- O arquivo XLSX compactado acima de **20 MB** é recusado com `E012` **antes** de ser carregado
  inteiro em memória; a leitura é limitada e nada é extraído para disco.
- O ZIP com mais de **512 entradas**, uma entrada acima de **32 MB** ou total acima de **96 MB** é
  recusado com `E012` **durante** a leitura, sem terminar de descompactar.
- Qualquer parte XML ou `.rels` com DTD/entidade, inclusive não usada, em comentário ou CDATA, é
  recusada com `E011` antes do parse; nenhum recurso externo é resolvido.
- XML malformado ou com mais de **256 níveis** é recusado com `E014`; ZIP inválido/truncado é
  recusado com `E013`.
- O texto é decodificado **uma única vez**; `&amp;` e `&lt;` literais são preservados.
- `.xlsm` é aceito como planilha; macros são ignoradas e nada é executado.
- A recusa é atômica: banco com o mesmo hash de antes; nada é gravado.
- O CSV permanece **inalterado** nesta feature; o limite e a leitura em fluxo do CSV ficam em S-07.

---

## 5. Critério de aceite da emenda

- [x] A tabela “Formatos aceitos” contém 20 MB compactado, 512/32 MB/96 MB e 256 níveis.
- [x] A seção “Fases” descreve a detecção nos primeiros bytes e o limite antes da leitura integral.
- [x] O relatório contém E011–E014 e mantém E001–E010 intactos.
- [x] As garantias descrevem inspeção de todas as partes, precedência e `.xlsm`.
- [x] O contrato 001 e o manual do usuário continuam coerentes com o código e com a spec 014.
- [x] Nenhuma linha do contrato promete limite que o código não aplica.

> Emenda aplicada em 2026-12-05 ao contrato 001, ao manual e ao inventário; verificada por
> `:app:verifyManualHelp` e pela suíte de importação (ver `docs/validacao.md` §13).
