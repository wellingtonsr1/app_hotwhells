# Research: Compartilhar a ficha do exemplar

## Decisions

### R-001 — Leitura única da ficha, sem escrita nem migração
- **Decision**: Criar `FichaRepository` (contrato de leitura com `load(exemplarId): ExemplarFicha?`) e `FichaDao` somente leitura com consultas que juntam exemplar, variante, modelo, fabricante, série, cor, localização, aquisição e a última avaliação, mais as fotos na ordem da galeria (principal primeiro). Nenhuma tabela, coluna ou migração nova; a versão do banco continua a atual.
- **Rationale**: O detalhe do exemplar já carrega quase tudo, mas `VariantSummary` não traz série nem número na série exigidos pela FR-005. Uma leitura coesa e testável evita ampliar um modelo compartilhado e mantém o compartilhamento independente da tela. Também garante que a ficha use o estado atual do banco no momento do toque, não uma cópia antiga.
- **Alternatives considered**: Estender `VariantSummary` com série/número (altera modelo usado em catálogo, listas e testes; maior regressão); montar a ficha só com o estado da tela (sem série e sujeita a dados pendentes de edição).

### R-002 — Confirmação em folha inferior, sem rota nova
- **Decision**: A ação **Compartilhar** fica na barra superior do detalhe do exemplar (`SubscreenTopBar`, slot `actions`), ao lado de «Etiqueta», com `AppActionButton` compacto `SECONDARY` e marca `exemplar_share`. O toque abre uma `ModalBottomSheet` no próprio detalhe, hospedada por `FichaShareSheet`, com estado em `FichaShareViewModel`.
- **Rationale**: O app já usa folhas para confirmação e exportação (`ReportExport`, diálogos); a folha evita rota nova, estado em memória entre telas e capítulo novo no manual (o `manualgen` valida rotas do host, não folhas). Um ViewModel próprio evita inchar `ExemplarDetailViewModel`, que já concentra edição, fotos, negociação e conflitos.
- **Alternatives considered**: Tela dedicada com rota `share` (mais navegação, capítulo novo no manual, estado para recriação); diálogo de confirmação (pouco espaço para lista de campos e formatos em fonte 200%).

### R-003 — PDF em Kotlin puro, com fotos JPEG embutidas
- **Decision**: Criar `PdfFichaWriter` em `:core:data`, no mesmo formato dos escritores existentes (`PdfReportWriter`, `PdfLabelWriter`): PDF 1.4 montado à mão, texto vetorial Helvetica com WinAnsi, QR desenhado módulo a módulo a partir da matriz do `QrEncoder`, e fotos embutidas como fluxos `/DCTDecode` lendo os bytes do JPEG já gravado em `filesDir/images/...`. As fotos são JPEG normalizado pelo `ImageStore` (sem EXIF de orientação; orientação aplicada ao bitmap no processamento). Cada foto entra na proporção real, ajustada à largura útil da página, paginando quando não couber.
- **Rationale**: Mantém o padrão do projeto: os escritores atuais evitam `android.graphics.pdf.PdfDocument` porque ele depende de código nativo e não roda em teste JVM. Embutir JPEG por `DCTDecode` não precisa de decodificação nem de biblioteca externa e mantém o teste rápido e determinístico. Reaproveita a fonte Helvetica e o desenho de QR já usados nas etiquetas.
- **Alternatives considered**: `PdfDocument` + `Canvas` no `:app` (só testável em aparelho, quebra o padrão dos PDFs do projeto); decodificar para bitmap e recomprimir (perde qualidade e exige `BitmapFactory` no `:core:data`); biblioteca de PDF nova (Art. VI, R.13).

### R-004 — Imagem PNG em página única
- **Decision**: Criar `FichaImageWriter` em `:core:data` com `Bitmap` e `Canvas` do Android (mesmo módulo que já usa `Bitmap` no `ImageStore`): largura fixa de 1080 px, altura pelo conteúdo limitada a 2400 px, fundo claro, texto escuro, foto principal ajustada sem corte, blocos de dados e QR. O visual é independente do tema do app (FR-016); a confirmação segue o tema.
- **Rationale**: O Android já está disponível em `:core:data`; o formato de página única com a foto principal foi decidido na clarificação. A largura de 1080 px mantém nitidez em conversas e leitura em celular.
- **Alternatives considered**: Capturar o composable com `graphicsLayer` (frágil fora da tela, depende do tema e da composição); gerar imagem no servidor (proibido: offline); SVG (não abre como imagem na maioria dos seletores).

### R-005 — QR e identificação reutilizados das etiquetas
- **Decision**: O QR da ficha usa `LabelPayloadCodec.format(LabelType.EXEMPLAR, exemplarId)` — o mesmo `DCC1:EX:<uuid>` das etiquetas — e o `QrEncoder` (ZXing) já injetado no projeto. Leitor do app já resolve esse payload para o exemplar.
- **Rationale**: Cumpre FR-007 sem formato novo e sem rede; etiqueta e ficha apontam para o mesmo exemplar. O teste de ida e volta (`QrRoundTripTest`, `LabelScanTest`) já cobre a resolução.
- **Alternatives considered**: QR com URL ou JSON (quebraria o offline e a resolução atual); QR só com o código interno (o código interno é digitável e já existe no resolver, mas o QR das etiquetas é o padrão).

### R-006 — Arquivo temporário e seletor do Android
- **Decision**: Gravar em `File(context.cacheDir, "fichas/<nome>")`, após limpar a pasta `fichas`; expor com `FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)` — o `cache-path "."` atual já cobre o cache. Disparar `Intent(Intent.ACTION_SEND)` com `type` `application/pdf` ou `image/png`, `EXTRA_STREAM` e `FLAG_GRANT_READ_URI_PERMISSION`, dentro de `Intent.createChooser`. Sem permissão nova e sem `<queries>`.
- **Rationale**: É o fluxo padrão do Android e o `FileProvider` já está declarado no manifesto para a câmera. A pasta própria no cache permite limpar sem tocar em outros arquivos e não aparece na galeria. Nada é compartilhado sem o toque de confirmação.
- **Alternatives considered**: Gravar em `filesDir` (arquivo permanente, lixo no backup); SAF «Salvar como» (não atende ao seletor de compartilhar); `MediaStore` (exigiria permissão/coleção de mídia e apareceria na galeria).

### R-007 — Opções sempre no padrão seguro
- **Decision**: `FichaOptions` nasce a cada abertura com `format = PDF` e todos os opcionais (incluindo os financeiros) desligados. O estado vive só no `FichaShareViewModel` (memória) e é descartado ao fechar a folha. Campos opcionais sem dado no exemplar não aparecem na folha. Enquanto gera, o botão fica desabilitado com andamento e um segundo toque é ignorado.
- **Rationale**: Cumpre FR-003 e FR-013 e impede expor valor financeiro por engano em compartilhamentos futuros. Não há preferência persistida, então não há migração nem nova chave em DataStore.
- **Alternatives considered**: Lembrar as últimas escolhas (risco de reexpor valores); persistir por exemplar (mais estado e privacidade).

### R-008 — Privacidade garantida por construção
- **Decision**: `FichaContentMapper` monta um `FichaContent` fechado contendo apenas os blocos confirmados e disponíveis; os escritores recebem só esse conteúdo e não consultam o banco. Nome do arquivo é `ficha-<codigo-interno-sanitizado>.<ext>`; metadados do PDF são neutros («Ficha <código>», produtor «Diecast Collector»). Data desligada não entra em bloco, nome nem metadado.
- **Rationale**: Atende FR-008 e o risco central da ideia; o teste unitário do mapper prova a ausência dos campos desligados sem depender de inspeção visual. O nome do arquivo não contém valor, local nem nome de pessoa.
- **Alternatives considered**: Filtrar na hora de desenhar (um caminho novo pode esquecer o filtro); incluir tudo e só esconder na tela (não atende FR-008).

### R-009 — Testes em camadas
- **Decision**:
  1. JVM puro (domínio): padrões de `FichaOptions`, regra de campos disponíveis/desligados, montagem de `FichaContent`, nome do arquivo.
  2. Room em memória (`:core:data`): consulta da ficha (exemplar com e sem série, com e sem aquisição, última avaliação mais recente, fotos na ordem da galeria, exemplar arquivado/vendido).
  3. JVM puro (`:core:data`): `PdfFichaWriter` — PDF válido, texto dos campos, ausência de campo desligado, todas as fotos, paginação, sem fotos, QR do payload do exemplar, metadados.
  4. Robolectric ou instrumentado: `FichaImageWriter` — dimensões, PNG válido, foto principal, blocos e QR.
  5. Robolectric + Turbine (`:app`): `FichaShareViewModel` — abertura reseta opções, toggles, formato, geração bloqueada, toque duplo, erro, evento de compartilhar, limpeza do arquivo ao cancelar/fechar.
  6. Compose instrumentado (`:app`): ação «Compartilhar» no detalhe, folha com padrões, aviso sem fotos, fonte 200%, 360 dp/700 dp/1000 dp, tema claro/escuro, estado de geração, callback de compartilhamento (sem abrir o seletor real).
- **Rationale**: Segue a pirâmide do projeto; o que é lógica pura roda em JVM; o que depende de Android (Bitmap, FileProvider, folha) fica em teste instrumentado/Robolectric. Sem aparelho, os testes de imagem e de folha exigem emulador, como nas features anteriores.
- **Alternatives considered**: Só teste instrumentado (lento e frágil para regra e PDF); testar o seletor real do Android (não determinístico).
