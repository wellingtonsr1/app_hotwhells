# Receipt Format Contract: Comprovantes de Vendas e Trocas

**Feature**: `040-comprovantes-vendas-trocas` | **Data**: 2026-12-30 | **Spec**: [spec.md](../spec.md) | **Plano**: [plan.md](../plan.md)

## Natureza e textos fixos

- Título principal: **Comprovante particular de negociação**.
- Subtítulo por tipo: **Venda de miniatura** ou **Troca de miniaturas**.
- Ressalva obrigatória no rodapé de todas as páginas/partes: **«Documento particular de registro da negociação. Não substitui documento fiscal ou comprovante bancário.»**
- Nunca usar: «Nota fiscal», «NF-e», «DANFE», «Comprovante bancário», «Pagamento confirmado», símbolos/selos de governo, Receita Federal, banco ou autenticação eletrônica. Não desenhar QR de autenticação; não afirmar pagamento recebido.
- O documento é sempre claro (fundo branco/off-white, texto escuro, contraste ≥ 4.5:1), independente do tema do app.
- Identificação visual do app (nome/ícone) aparece no cabeçalho/rodapé somente quando `includeAppBranding = true`; identidade do colecionador só quando os campos opcionais estiverem preenchidos.

## Conteúdo — cabeçalho

1. Título **Comprovante particular de negociação** e subtítulo do tipo.
2. Identidade do colecionador (opcional): nome de exibição, nome da coleção, nome comercial/apelido, logotipo (se houver e `includeAppBranding` não se aplica à identidade; a identidade é exibida quando preenchida).
3. Identificação do documento:
   - **Comprovante**: código de exibição (`CP-` + 12 hex maiúsculos do UUID);
   - **Revisão**: exibida de forma discreta no rodapé e no cabeçalho mínimo das páginas seguintes somente quando houver revisão efetiva (`rev. N`, N > 1); a primeira emissão não exibe «rev. 1»; não é repetida no topo da primeira página; cada emissão confirmada continua gerando nova revisão imutável (FR-726);
   - **Negociação**: o UUID completo da negociação é vínculo interno (snapshot/comprovante/revisão) e MUST NOT aparecer no documento público, no resumo acessível nem no rodapé;
   - **Data/hora**: data e hora da negociação (`closed_at` no fuso local; exibir horário quando disponível); para legado, usar a data registrada da negociação.

Apresentação visual (quando `includeAppBranding = true`): faixa de marca escura com a logo do app, nome «Diecast Collector», slogan «Sua coleção. Sua garagem» e bandeira quadriculada; identidade do colecionador em cartão claro com rótulos (Nome de exibição, Nome da coleção, Nome comercial/apelido).

## Comprovante de venda

Seção **Miniaturas vendidas** com um item (fluxo atual; estrutura preparada para N):

- Foto principal (ou primeira disponível; placeholder/omissão conforme opção e disponibilidade).
- Modelo, fabricante.
- Série, escala, código do fabricante, cor, variante, estado de conservação — somente se existirem e a opção correspondente estiver ligada.
- Quantidade: 1 por exemplar no fluxo atual.
- Valor unitário: somente se registrado (no modelo atual não existe; omitir).
- Valor total/final: valor registrado da venda (`amount_cents`), quando existir; moeda BRL formatada em pt-BR (`R$ 0,00`).
- Descontos: somente se registrados (no modelo atual não existe; omitir).
- Forma de pagamento: somente se registrada (no modelo atual não existe; omitir).
- Observações: somente se existirem e `includeNotes = true`.

Resumo financeiro da venda:

- **Valor registrado da negociação**: valor final, sem afirmar pagamento.
- Quando valores estiverem ocultos (`includeValues = false`), omitir valores unitário/total/descontos e o resumo financeiro; manter a quantidade e os demais campos permitidos.

Participantes (somente se `includeParticipants = true` e houver nomes):

- **Vendedor**: nome de exibição do colecionador (se preenchido).
- **Comprador**: contraparte registrada na negociação (se preenchida).
- Lado sem nome é omitido; se nenhum nome houver, a seção é omitida.

Data e hora: data registrada da negociação; horário quando disponível.

## Comprovante de troca

Estrutura própria, sem tratar como venda:

### Miniaturas entregues

Um item por exemplar entregue (fluxo atual: 1):

- Foto principal/primeira disponível/placeholder.
- Modelo, fabricante.
- Série, escala, código do fabricante, cor, variante, estado de conservação conforme opções/disponibilidade.
- Quantidade: 1 no fluxo atual.
- Valor estimado: última avaliação registrada do exemplar com data até a data da negociação, congelada no snapshot, exibida com a data da avaliação (ex.: «Valor estimado: R$ 80,00 (avaliação de 20/12/2026)»); se não houver avaliação, omitir.
- Observações do item, se houver e `includeNotes`.

### Miniaturas recebidas

Um item por exemplar recebido (fluxo atual: 0 ou 1; se ausente, exibir «Nenhum exemplar recebido informado» apenas quando fizer sentido ou omitir a seção com nota clara; não inventar item):

- Foto principal/primeira disponível/placeholder.
- Modelo, fabricante.
- Série, escala, código do fabricante, cor, variante, estado de conservação conforme opções/disponibilidade.
- Quantidade: 1 no fluxo atual.
- Valor estimado (mesma regra da última avaliação com data até a negociação).
- Observações do item, se houver.

### Resumo da troca

- **Valor estimado — entregues**: soma dos valores estimados dos itens entregues, quando houver.
- **Valor estimado — recebidas**: soma dos valores estimados dos itens recebidos, quando houver.
- **Diferença estimada**: somente quando os dois lados tiverem valor estimado; apresentar o valor absoluto e quem fica com o valor maior (ex.: «Diferença estimada: R$ 20,00 a mais nas entregues») sem afirmar pagamento.
- **Valor informado na negociação** (subtítulo opcional «Complemento informado»): valor único registrado na abertura da negociação (`amount_cents`), quando existir, exibido separado do valor estimado em faixa de destaque, sem afirmar que foi pago. «Quem pagou» somente se houver dado registrado (no modelo atual não há; omitir).
- Se `includeValues = false`, omitir todos os valores estimados, diferença e complemento.

Participantes (se `includeParticipants = true` e houver nomes): **Participantes** com nome de exibição do colecionador e contraparte da negociação, omitindo cada lado sem nome.

## Campos opcionais e regras de omissão

- Campo sem dado registrado é omitido; nunca usar `0`, `R$ 0,00`, data de emissão, «N/A» ou texto inventado como substituto.
- Campos controlados por opção (fotos, valores, participantes, observações, código do fabricante, série, escala, cor, variante, estado de conservação, identificação visual do app) são omitidos quando a opção estiver desligada, sem alterar o snapshot.
- `snapshot_source = LEGACY_AT_EMISSION`: exibir aviso discreto no documento e na pré-visualização: «Dados disponíveis na primeira emissão; o cadastro pode ter mudado após a negociação.» (não apresentar como dado original comprovado).
- Foto ausente, removida, corrompida ou com checksum divergente: desenhar placeholder (cartão neutro com ícone/descrição «Sem foto») ou omitir o bloco de foto conforme a opção; falha nunca bloqueia a geração.
- Logotipo inválido/ausente: omitir sem erro.

## Layout e paginação

### PDF

- A4 retrato, 595 × 842 pt, margem 36 pt (área útil 523 × 770 pt).
- Cabeçalho com título/subtítulo, identidade e identificação; corpo com seções; resumo financeiro; participantes; observações; rodapé com ressalva, código, revisão (quando > 1) e número de página (`Página X de Y`). Exemplo de linha: `Comprovante CP-… · Página 1 de 2`; com revisão: `Comprovante CP-… · rev. 2 · Página 1 de 2`.
- Itens: foto à esquerda e dados à direita; modelo em destaque; rótulos discretos e valores em destaque, alinhados; linhas de atributo ausentes são omitidas; o cartão do item não é dividido entre páginas quando cabe em uma página.
- Quebra de página automática antes de bloco que não caiba; títulos de seção não ficam órfãos no fim da página; totais e ressalva nunca são cortados; imagens proporcionais (`contain`) com legenda/margem; sem sobreposição.
- Texto em pt-BR, acentos e caracteres especiais suportados pela fonte do sistema; quebra por largura medida; nenhum texto sai da área útil.
- PDF válido, legível em smartphones/computadores, imprimível, offline; sem metadados pessoais além do necessário (título do documento e autor genérico «Diecast Collector» se suportado).

### PNG

- Largura fixa **1080 px**; altura cresce com o conteúdo até **4000 px por parte**.
- Se o conteúdo couber em até 4000 px de altura: um único PNG.
- Se exceder: dividir em partes sequenciais `parte 1 de N`, `parte 2 de N`, …; cada parte repete cabeçalho mínimo (título/código) e rodapé (código, revisão, «Parte X de Y», ressalva); nenhum bloco é cortado no meio; totais ficam na última parte.
- Fundo claro, contraste adequado; margem interna consistente (ex.: 64 px); imagens proporcionais; texto legível em tamanho de mensagem (corpo principal ≥ 26 px equivalente; nunca reduzir abaixo do mínimo legível para caber).
- Compressão PNG sem perda, tamanho controlado; sem metadados EXIF/localização.

### Layout puro

- `ReceiptLayoutEngine` recebe `ReceiptDocument` + parâmetros de página (A4 ou PNG) + medidor de texto abstrato e devolve páginas/partes com operações de desenho. Testes JVM verificam quebra, alturas, páginas/partes, totais e ausência de corte; renderers apenas executam as operações.

## Nomes de arquivo

- Padrão seguro/ASCII: `comprovante-<CP-CODE>-rev<N>-<negociacaoCurta>.pdf` ou `.png`.
- Exemplo: `comprovante-CP-7F3A9C2B1D4E-rev1.pdf`; PNG segmentado: `comprovante-CP-7F3A9C2B1D4E-rev1-parte1-de3.png`.
- Nenhum nome de participante, valor ou observação no nome do arquivo; nenhum caractere inválido para SAF/MediaStore.

## Pré-visualização

- A pré-visualização usa o mesmo `ReceiptDocument` e o mesmo layout do formato selecionado; alterar formato/opções atualiza a prévia com debounce.
- PDF: páginas A4 renderizadas como imagens de prévia; PNG: partes renderizadas. Em ambos, mostra contagem de páginas/partes e permite navegar/rolar.
- Emitir somente após confirmação em **Salvar**, **Compartilhar** ou **Imprimir**; nenhum arquivo é gerado apenas por abrir a prévia.

## Renderização, offline e integridade

- PDF via `android.graphics.pdf.PdfDocument` + Canvas; PNG via `Bitmap` + Canvas + `Bitmap.compress(PNG)`; decodificação de fotos com downscale (maior lado até 1600 px); sem dependência externa.
- Renderização em `Dispatchers.IO`; progresso/cancelamento; bitmaps reciclados; temporários em `cacheDir/receipts/` e removidos após entrega/cancelamento/falha.
- PDF/PNG não são guardados no banco nem em pasta permanente do app; reemissão regenera a partir do snapshot/opções da revisão.
- Impressão: `PrintManager` + `PrintDocumentAdapter` usando o PDF gerado; nome do job «Comprovante Diecast Collector». Tocar em **Imprimir** sempre gera PDF e persiste a revisão com `format = PRINT`, mesmo que o formato selecionado na pré-visualização seja PNG; `PRINT` nunca é salvo em preferências.
- Compartilhamento: `ACTION_SEND` para PDF/PNG único; `ACTION_SEND_MULTIPLE` para PNG segmentado; URI(s) de `FileProvider` com `FLAG_GRANT_READ_URI_PERMISSION`; MIME `application/pdf` ou `image/png`; sem escolha automática de destino.
- Salvamento: PDF por SAF (`CreateDocument`); PNG via `MediaStore` em `Pictures/DiecastCollector` (Android 10+ sem permissão; Android 8–9 com o tratamento existente de permissão); partes PNG salvas com o sufixo correspondente.

## Exemplos de conteúdo (contrato)

Venda: título, código `CP-…`, rev. 1, negociação `<id>`, data/hora; item com foto, modelo, fabricante, série, escala, código, cor, variante, condição, quantidade 1; resumo «Valor registrado da negociação: R$ …»; participantes se ligados; observações se houver; ressalva.

Troca: título, código, rev. 1, negociação, data; **Miniaturas entregues** (item + valor estimado com data, se houver) e **Miniaturas recebidas** (item + valor estimado com data, se houver); resumo «Valor estimado — entregues», «Valor estimado — recebidas», «Diferença estimada» (se ambos), «Valor informado na negociação» (se registrado), sem pagador inventado; participantes se ligados; observações; ressalva.

Estes exemplos orientam testes de conteúdo; textos finais em pt-BR devem ser extraídos do `ReceiptDocument` e verificados por testes de renderização/instrumentados.
