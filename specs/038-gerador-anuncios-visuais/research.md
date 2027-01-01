# Research: Gerador de anúncios visuais

## Decisions

### R-001 — Disponibilidade reaproveitada de `duplicate_offer`
- **Decision**: A ação **Gerar anúncio** aparece quando o exemplar está `OWNED` e a oferta atual (`duplicate_offer.availability`) é `SALE`, `TRADE` ou `BOTH`. Nenhum campo ou tabela de disponibilidade é criado; `DuplicateRepository.observeOffer`/`offerFor` já fornecem a fonte única (FR-505/FR-507).
- **Rationale**: a oferta por exemplar já vale para qualquer exemplar possuído (spec 007, FR-501) e é a única fonte de verdade exibida em detalhe, Duplicados e lista. Criar outra marcação duplicaria estado.
- **Alternatives**: adicionar coluna "à venda" no exemplar (duplica estado, diverge de Duplicados); considerar só grupos de duplicados (exclui exemplar único, viola FR-501).

### R-002 — Anúncio em tabelas próprias (migração 5→6)
- **Decision**: criar `advertisement`, `advertisement_item` e `advertisement_payment` (detalhe em `data-model.md`). `advertisement_item.exemplar_id` FK `RESTRICT`; `advertisement_item.photo_id` FK `SET NULL`; `advertisement_payment.ad_id` FK `CASCADE`. Nenhuma coluna existente muda. `AppDatabase.VERSION` 5 → 6, com `MIGRATION_5_6` aditiva.
- **Rationale**: o anúncio guarda dados comerciais (preço, pagamento, retirada, contato, texto) que não pertencem ao exemplar nem à oferta; o estado do anúncio é independente do acervo (FR-040). 3FN (R.1) pede tabela filha para as formas de pagamento. `RESTRICT` no exemplar impede apagar exemplar com anúncio sem decisão explícita (Art. I.6); `SET NULL` na foto mantém o anúncio válido sem foto.
- **Alternatives**: JSON em `app_setting` (sem FK, sem consulta, sem trilha); anexar ao exemplar (mistura dado comercial com acervo e quebra FR-002).

### R-003 — Preferências em `app_setting`
- **Decision**: guardar as preferências comerciais como JSON versionado numa chave única (`ads.preferences`) em `app_setting`, via `SettingsRepository` já existente (FR-145/FR-171).
- **Rationale**: preferência global em chave/valor já tem tabela, backup e exportação; não exige migração nem tabela nova; não precisa de consulta relacional.
- **Alternatives**: DataStore próprio (fora do backup do banco); tabela nova de preferências (excesso para uma linha).

### R-004 — Fluxo em etapas com pré-visualização renderizada pelo mesmo escritor
- **Decision**: tela `AdEditorScreen` com 4 etapas (Dados e foto; Preço e pagamento; Retirada, contato e texto; Pré-visualização e arte). A pré-visualização é um `Bitmap` gerado por `AdsRenderer` (mesmo `AdsImageWriter` da imagem final) com debounce ~150 ms; tocar em **Gerar** renderiza a imagem final no mesmo pipeline e grava em `cacheDir/anuncios/`.
- **Rationale**: garante que o arquivo final é igual à pré-visualização (FR-031) e que texto não corta; separa `Bitmap` do ViewModel via interface, como em `FichaRenderer` (spec 037); evita tela única longa (FR-048).
- **Alternatives**: Compose Canvas para prévia e Canvas android para final (dois layouts, divergem); render só no fim (usuário não vê corte).

### R-005 — Geração de imagem em `Bitmap`/`Canvas` com layout programático por modelo
- **Decision**: `AdsImageWriter` no `:core:data`, em Kotlin/Android puro (`Bitmap`, `Canvas`, `Paint`, `StaticLayout`/`Typeface`), sem Compose bitmap nem biblioteca de imagem. Medidas em px para 1080 de largura; resolução 1080 × 1920 (vertical) e 1080 × 1080 (quadrado). Layout calculado por operações (texto, retângulo, foto) e recorte do texto com `ellipsize` explícito para nunca cortar.
- **Rationale**: já existe o mesmo padrão em `FichaImageWriter` e `PhotoProcessor`; não requer dependência nova (R.5/R.13); é testável em Robolectric; o texto é desenhado com Android `Paint`, que conhece a fonte real.
- **Alternatives**: Compose `GraphicsLayer`/`Picture.painter` (API 23+ mas acoplado ao Compose e mais frágil em teste); biblioteca externa (dependência e tamanho).

### R-006 — Arquivo JPEG de qualidade fixa; PNG descartado
- **Decision**: gerar JPEG (qualidade 92, `compress`) para compartilhar/salvar, com nome `anuncio-<id-curto>.jpg`; a imagem não recebe EXIF (bitmap comprimido não carrega metadados).
- **Rationale**: fotos de origem são JPEG; o arquivo fica menor para WhatsApp/Instagram; sem metadados pessoais (FR-046). A pré-visualização é um `Bitmap` e não é persistida.
- **Alternatives**: PNG (arquivos maiores para compartilhar); WebP (perda em apps antigos).

### R-007 — Compartilhamento pelo mesmo padrão de `FichaShareLauncher`
- **Decision**: extrair um launcher comum (`ShareFileLauncher`) ou reutilizar a lógica `ACTION_SEND` + `FileProvider` + `FLAG_GRANT_READ_URI_PERMISSION` para `Intent` de imagem `image/jpeg`. Arquivo temporário em `cacheDir/anuncios/`, coberto por `file_paths.xml` (`cache-path "."`). Ao fechar o fluxo, os temporários são limpos.
- **Rationale**: mesmo comportamento já validado na spec 037, sem permissão nova e sem `<queries>`; o seletor do Android já inclui WhatsApp e apps compatíveis.
- **Alternatives**: intent direto para WhatsApp (frágil, fora do escopo: "outros aplicativos compatíveis"); salvar e pedir ao usuário abrir o app.

### R-008 — Salvar na galeria com `MediaStore`; permissão só em API 26–28
- **Decision**: usar `MediaStore.Images.Media` com `RELATIVE_PATH = Pictures/DiecastCollector` (API ≥ 29, sem permissão). Em API 26–28, solicitar `WRITE_EXTERNAL_STORAGE` em contexto no toque de **Salvar**; se negada, explicar e manter **Compartilhar** disponível.
- **Rationale**: `minSdk = 26` (app/build.gradle.kts); R.9 exige permissões mínimas em contexto e recusa tratada como caminho válido. Nos aparelhos atuais a permissão nova não é necessária.
- **Alternatives**: salvar só na pasta privada do app (não serve para o usuário publicar); `MediaStore` sem tratativa em API 26–28 (quebraria).

### R-009 — Modelos visuais definidos por tokens em um só lugar
- **Decision**: `AdsStyle` (domínio) com paleta, tipografia, alinhamento e destaques por modelo; `AdsImageWriter` recebe `AdsContent + AdsTemplate + AdsFormat` e desenha. O modelo **Lote** só é permitido para lote; **Esportivo/Premium/Promocional/Minimalista/Futurista/Racing/Vintage/Luxo/Catálogo** só para individual (os 3 originais + 6 da SPEC 042). O nome exibido é `Diecast Collector`, sem logo de terceiro.
- **Rationale**: um ponto de verdade para cores e composição; trocar identidade visual depois é editar tokens; respeita IP.1/IP.3 e FR-024–FR-026.
- **Alternatives**: um layout por tela (duplicação); Compose preview (ver R-004).

### R-010 — Estado do anúncio e negociação são independentes
- **Decision**: `advertisement.status` (`AVAILABLE`, `RESERVED`, `CLOSED`, `WITHDRAWN`) é alterado só pela lista/edição do anúncio, com confirmação em `CLOSED`. Nenhuma chamada a `NegotiationRepository`, `DuplicateRepository.setOffer` ou `ExemplarDao` é feita por operações de anúncio. A conclusão real de venda/troca continua no fluxo de Negociação existente (spec 007).
- **Rationale**: FR-040/FR-041 e Art. I: estado comercial do anúncio não pode alterar acervo nem reservar exemplar sem a negociação existente.
- **Alternatives**: refletir negociação no estado do anúncio (acoplamento e divergência com o acervo); reservar exemplar ao marcar `RESERVED` (fora do escopo).

### R-011 — Duplicados e Catálogo como pontos de entrada
- **Decision**: a ação individual fica no detalhe do exemplar; a criação de lote parte de **Meus anúncios** e de **Duplicados** (seleção dos disponíveis); o atalho **Meus anúncios** fica na linha de atalhos do Catálogo, ao lado de **Duplicados**. Rotas novas: `ads` (lista) e `ads/edit?adId={adId}&exemplarId={exemplarId}&variantId={variantId}` (criação/edição).
- **Rationale**: segue o padrão de navegação existente (Duplicados é atalho do Catálogo, detalhe tem ações); evita nova aba no menu principal; atende FR-003 e FR-045 sem tocar nas regras de duplicidade.
- **Alternatives**: nova aba principal (muda a navegação do app); ação só dentro do detalhe (não atende lote a partir de Duplicados).

### R-012 — Ajuda contextual e manual no fim
- **Decision**: atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` com capítulo **Anúncios** e referências em §15 (detalhe do exemplar) e §21 (Duplicados); ajuda contextual dos novos pontos de entrada com o mesmo padrão da spec 037.
- **Rationale**: FR-051 e o manual é validado por rotas do host (verificações existentes do manual).
