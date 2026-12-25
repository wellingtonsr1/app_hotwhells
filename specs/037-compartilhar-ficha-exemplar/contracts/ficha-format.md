# Ficha Format Contract: Compartilhar a ficha do exemplar

## Arquivo

| Item | Regra |
|---|---|
| Pasta | `cacheDir/fichas/` (temporário do app; não aparece na galeria). A pasta é limpa antes de cada geração e ao fechar/cancelar |
| Nome (PDF) | `ficha-<codigo-sanitizado>.pdf` |
| Nome (imagem) | `ficha-<codigo-sanitizado>.png` |
| Sanitização | `internalCode` em `[A-Za-z0-9-_]`; qualquer outro caractere vira `-`; vazio vira `exemplar` |
| Metadados do PDF | `/Title (Ficha <codigo>)`, `/Producer (Diecast Collector)`; nenhum valor, local, nota ou nome de pessoa |
| MIME | `application/pdf` ou `image/png` |
| Compartilhamento | `Intent(ACTION_SEND)` com `EXTRA_STREAM` = `FileProvider` do arquivo, `FLAG_GRANT_READ_URI_PERMISSION`, em `Intent.createChooser` |
| Sem dados desligados | Nome, corpo e metadados não contêm campo desligado (FR-008) |

## Conteúdo — bloco fixo

Ordem e presença:

1. **Cabeçalho**: «Ficha do exemplar», nome do app («Diecast Collector»), código interno e data/hora de geração (pt-BR, `dd/MM/aaaa HH:mm`).
2. **Identificação** (`ficha_section_identification`): Fabricante, Modelo, Variante (cor; omitir se nula), Ano (quando houver), Série (quando houver), Número na série (quando houver), Número na coleção (quando houver), Código (sempre).
3. **Fotos**:
   - PDF: todas as fotos do exemplar, na ordem da galeria (principal primeiro), sem corte, cada uma com o rótulo do ângulo quando houver.
   - Imagem: somente a foto principal, ajustada sem corte.
   - Sem fotos: bloco de fotos omitido (sem placeholder).
   - Foto cujo arquivo não existe/está ilegível: omitida; o restante da ficha é gerado.
4. **Condição e situação** (`ficha_section_condition`): Condição (sempre), Embalagem (quando houver), Situação (quando diferente de possuído: vendido, trocado, arquivado ou em negociação).
5. **QR de identificação**: matriz gerada por `QrEncoder` (ZXing) com o texto `DCC1:EX:<exemplarId-em-minúsculas>` — idêntico ao QR da etiqueta do exemplar. Desenhado em tamanho legível (≥ 22 mm no PDF; ≥ 200 px na imagem) com o código interno em texto ao lado/abaixo. Gerado offline.

## Conteúdo — bloco opcional

Só entra quando o campo foi marcado **e** existe dado. Ordem:

| Opção | Bloco | Observação |
|---|---|---|
| `LOCATION` | Localização | Caminho do local atual (ex.: «Estante › Prateleira 2»); omitir se nulo |
| `NOTES` | Notas | Texto quebrado em linhas; preservar quebras; omitir se vazio |
| `ACQUISITION_DATE` | Data de aquisição | `dd/MM/aaaa`; omitir se não houver aquisição |
| `PURCHASE_PRICE` | Valor de compra | Total da aquisição em reais (`R$ 0,00`); omitir se não houver valor |
| `ESTIMATED_VALUE` | Valor estimado | Identificado como **estimativa**: «Estimativa: R$ X», com data da avaliação e fonte quando houver («Estimativa: R$ X · dd/MM/aaaa · fonte»). Omitir se não houver avaliação (Art. IV.8) |

O bloco de dados opcionais só é desenhado se pelo menos um opcional marcado tiver dado.

## PDF

- Página A4 retrato (595 × 842 pt), margem de 36 pt; fundo branco, texto preto/cinza escuro; fontes base Helvetica (WinAnsi) — igual aos PDFs de relatório e etiqueta.
- Layout: cabeçalho com app + «Ficha do exemplar» à esquerda e código + modelo à direita; foto principal em cartão à esquerda com cartão do QR à direita («Escaneie p/ abrir ficha»); «Identificação» em duas sub-colunas e «Condição e situação» ao lado, linhas no formato «Rótulo: valor»; «Dados opcionais»; «Registro fotográfico» em grade de 3 colunas com cartões de tamanho igual e legenda dentro do cartão.
- Título da seção em negrito, linhas de rótulo/valor em 9–9,5 pt.
- Foto: proporção preservada, largura útil total (523 pt) ou limitada para não sobrar página em branco; se a foto não couber no espaço restante, abre página nova. Foto mais alta que uma página é reduzida até caber na área útil.
- Rodapé em todas as páginas: «Gerado por Diecast Collector em <dd/MM/aaaa HH:mm>» e «página X de Y»; código interno no cabeçalho.
- QR vetorial (módulos como retângulos preenchidos), nunca bitmap.
- Fotos JPEG embutidas via `/DCTDecode` com os bytes originais do arquivo (sem recomprimir); dimensões lidas do cabeçalho JPEG (SOF) ou dos campos `width`/`height` da `Photo`.
- PDF 1.4 montado em Kotlin puro em `:core:data` (`PdfFichaWriter`), no mesmo padrão de `PdfReportWriter`/`PdfLabelWriter`; nenhuma dependência nova.
- Saída determinística para o mesmo conteúdo, exceto a data/hora de geração (injetada).

## Imagem (PNG)

- Largura fixa 1080 px; altura pelo conteúdo, mínimo 1080 px e máximo 2400 px. Se o conteúdo passar do máximo, a foto e os espaçamentos são reduzidos primeiro; se ainda passar (notas muito longas), as notas são truncadas com reticências e a ficha continua válida.
- Fundo branco `#FFFFFF`, texto escuro. Layout: cabeçalho com ícone e nome do app + «Ficha do exemplar»; título do modelo com a condição em destaque e subtítulo «Variante · Ano»; foto principal em cartão com legenda centralizada do ângulo; «Identificação» em duas colunas; «Condição e situação» com rótulo à esquerda e valor à direita; opcionais confirmados; rodapé com QR ≥ 200 px ao lado do código interno + «Identificação do exemplar» e «Gerado por <app>» + data/hora.
- Visual fixo de documento, independente do tema do app; a confirmação segue o tema do app.
- `FichaImageWriter` em `:core:data` com `Bitmap`/`Canvas` do Android.

## Valores e formatação

- Moeda: `R$ 1.234,56` (pt-BR, separador de milhar `.` e decimal `,`), reutilizando o formatador existente do app.
- Datas: `dd/MM/aaaa`; data/hora de geração com hora e minuto.
- Textos em pt-BR (Art. IV.1); nenhum texto em inglês no arquivo (exceto nome próprio do app).

## Testes de contrato

- `PdfFichaWriterTest` (JVM): começa com `%PDF-1.4`, termina com `%%EOF`, contém os rótulos e valores confirmados; não contém os desligados; tem uma imagem `/DCTDecode` por foto; pagina quando não cabe; gera QR do payload; metadados neutros; nome do arquivo sanitizado.
- `FichaImageWriterTest` (instrumentado/Robolectric): PNG com assinatura correta, largura 1080, altura entre 1080 e 2400, pixels não vazios.
- `FichaContentMapperTest` (JVM): opção desligada não entra; opção sem dado não entra; estimativa com data/fonte quando houver.
