# Segunda Auditoria Completa — Gerador de Anúncios Visuais (spec 038)

- **Data:** 2026-12-26
- **Branch:** `038-gerador-anuncios-visuais` (HEAD `f0ffbe7`)
- **Modo:** testes, validação visual e documentação (nenhuma correção aplicada no código de produção; sem commit/push/merge).
- **Auditoria anterior:** [auditoria-gerador-anuncios-2026-12-26.md](auditoria-gerador-anuncios-2026-12-26.md)
- **Ambiente:** emulador `emulator-5554` (`diecast_test` / Android 16 API 36, `1080×2340`, `440 dpi`), APK `:app:installDebug` recompilado e instalado a partir do `HEAD` (`f0ffbe7`), pacote isolado `br.com.diecastcollector.debug` (banco limpo antes da injeção do seed).

> [!IMPORTANT]
> O pacote `br.com.diecastcollector.debug` inicialmente instalado no emulador era de uma compilação anterior (`2026-12-26 16:59`, antes dos commits `6a7f048`..`f0ffbe7`). Ele foi recompilado e atualizado via `:app:installDebug` antes da execução dos fluxos oficiais. O pacote `br.com.diecastcollector` (release) não foi alterado.

---

## 1. Resumo executivo

A segunda auditoria executou **efetivamente** os testes de interface no emulador com massa de dados fictícios dedicada e renderizou **45 imagens JPEG reais** no ART/Android 16 cobrindo os 4 modelos visuais (`SPORT`, `PREMIUM`, `PROMO`, `BATCH`), os 2 formatos (`1080×1920` e `1080×1080`) e cenários extremos.

- **Testes automatizados unitários:** **verde** em todos os testes de anúncios (`core:domain`: 285/285; `core:data`: 518/518; `app`: 436/438, sendo 50 testes diretos do módulo de anúncios, **0 falhas**).
- **Falhas pré-existentes (registradas separadamente, não corrigidas):** 2 falhas em `HelpContextualCoverageTest` (`33 vs 35` telas e `42 vs 45` rotas). A terceira falha da auditoria anterior (`FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos`) **não se reproduziu** nesta execução.
- **Integridade do acervo e privacidade:** **aprovadas**. Diff do SQLite antes/depois confirmou zero alteração em `exemplar`, `duplicate_offer`, `negotiation` e `photo`. Todos os 45 JPEGs renderizados + o JPEG salvo na galeria (`anuncio-96b9ce1f.jpg`) tiveram `APP1/EXIF = false`, mesmo partindo de foto de entrada com EXIF (`APP1/EXIF = true`). Nenhuma série, preço de aquisição, valor estimado, frete, Correios, nota privada ou localização apareceu na arte.
- **Principais problemas encontrados:** **2 problemas Críticos/Altos visuais** no modelo **Lote** (fotos desaparecem atrás dos chips de nome em `SQUARE` com 6–8 itens; vírgula do preço sobrepõe `Preço negociável`/`Preço fixo`), **1 bug funcional Alto** (na Etapa 1 do anúncio individual, `ExemplarReadOnly` não recebe `selectedPhotoId`, deixando chip e miniatura travados em «Principal»), **1 falha de privacidade/contrato (FR-046)** (código interno `internalCode` exibido na seleção de exemplares do editor e de Duplicados), além de divergências de validação inline/Snackbar, sugestões em lote (FR-021), ausência de aviso de foto faltando no disco (FR-044), ausência de scroll no diálogo de lote de Duplicados, duplicação da marca `Diecast Collector` na arte e truncamento do texto promocional de 80 caracteres.
- **Recomendação final:** **REPROVAR para liberação imediata (APROVAR COM RESSALVAS somente após correção dos itens Críticos e Altos listados na seção 14).**

---

## 2. Métricas gerais

Contagem direta sobre os **84 cenários** consolidados na Matriz de Cobertura (seção 13):

| Métrica | Quantidade | Percentual |
|---|---:|---:|
| Total de cenários identificados | 84 | 100,0% |
| Total de cenários executados (Aprovado + Reprovado + Parcial) | 73 | 86,9% |
| Aprovados | 41 | 48,8% |
| Reprovados | 10 | 11,9% |
| Parciais | 22 | 26,2% |
| Bloqueados | 3 | 3,6% |
| Não executados | 8 | 9,5% |
| **Cobertura efetiva (executados / identificados)** | **73 / 84** | **86,9%** |

---

## 3. Massa de dados fictícios criada

Script isolado (fora do código de produção): salvo em `scratch/seed_ads_full.py` (saída em `build/ads-audit-2/seed/`, ignorada pelo Git). Não usa dados reais.

- **21 exemplares** (`16` elegíveis `OWNED` com oferta `SALE`/`TRADE`/`BOTH` + `5` casos especiais: `e013 UNAVAILABLE`, `e015` sem oferta, `e016` foto ausente no disco, `e017 SOLD`, `e018 ARCHIVED`).
- **6 fabricantes:** Hot Wheels, Matchbox, Mini GT, Tomica, Majorette, Greenlight.
- **5 escalas:** `1:64`, `1:43`, `1:32`, `1:24`, `1:18`.
- **14 modelos:** curtos (`Uno`, `F40`), médios (`Volkswagen Kombi T2 Pickup`, `Nissan Skyline GT-R (R34)`) e longos (`Toyota Supra MK4 Edição Especial de Colecionador Turbo 1995`, `Audi RS6 Avant Performance Wagon Cinza Nardo Coleção Especial`).
- **Duplicados:** `v001` (3 exemplares: `SALE`, `SALE`, `TRADE`), `v002` (2 exemplares: `TRADE`, `BOTH`), `v007` Kombi (2 exemplares: `BOTH`, `SALE`), `v010` Uno (2 exemplares: `TRADE` + sem oferta).
- **18 imagens reais** (`19` registros em `photo`, sendo 1 ausente no disco de propósito):
  - Horizontais: `1920×1080` (com EXIF fictício `APP1/EXIF=true`), `1200×800`, `800×600`, `320×180` (baixa res), `2400×900` (panorâmica).
  - Verticais: `1080×1920`, `800×1200`, `600×800`.
  - Quadradas: `1080×1080`, `800×800` (Kombi), `512×512`.
  - Múltiplas fotos em `e001` (`FRONT`, `BACK`, `PACKAGING`).
- **Sentinelas proibidos (FR-005/FR-010/FR-046):** `SERIE-PROIBIDA-CAR-CULTURE`, `SERIE-PROIBIDA-MAINLINE-JP`, `SERIE-PROIBIDA-LIMITED-ED`, `GAVETA-ESCRITORIO-99`, `NOTA-PRIVADA-SECRETA-001`, aquisição `R$ 37,99`, avaliação `R$ 999,00`, negociação `COMPRADOR-FAKE-01` (`R$ 123,45`), oferta `R$ 42,00`.

*Nota sobre enums no seed:* na primeira injeção, o script usou `'MINT'`, `'REAR'` e `'ROOM'` (valores inexistentes nos enums `Condition`, `PhotoAngle` e `LocationType`), causando crash em `DuplicateMappers.kt:14` e `ItemMappers.kt:89` ao abrir Duplicados/Variante. Os valores foram corrigidos no banco de teste e no script para `'SEALED'`, `'BACK'` e `'ENVIRONMENT'`. Observa-se apenas como nota de robustez que ambos os mappers usam `valueOf()` sem fallback.

---

## 4. Resultado dos testes automatizados

Comando executado com `JAVA_HOME=.tools/jdk-17`:
`./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --continue --no-daemon`

| Módulo / Suíte | Arquivos | Testes | Falhas | Erros | Ignorados | Status |
|---|---:|---:|---:|---:|---:|---|
| `:core:domain:test` (total) | 40 | 285 | 0 | 0 | 0 | APROVADO |
| ↳ `AdvertisementRulesTest` | 1 | 16 | 0 | 0 | 0 | APROVADO |
| `:core:data:testDebugUnitTest` (total) | 78 | 518 | 0 | 0 | 0 | APROVADO |
| ↳ `AdsContentMapperTest` | 1 | 3 | 0 | 0 | 0 | APROVADO |
| ↳ `AdsImageWriterTest` | 1 | 3 | 0 | 0 | 0 | APROVADO |
| ↳ `AdvertisementRepositoryImplTest` | 1 | 10 | 0 | 0 | 0 | APROVADO |
| `:app:testDebugUnitTest` (total) | 76 | 438 | 2 | 0 | 0 | FALHA (pré-existente) |
| ↳ `AdEditorViewModelTest` | 1 | 13 | 0 | 0 | 0 | APROVADO |
| ↳ `AdsListViewModelTest` | 1 | 5 | 0 | 0 | 0 | APROVADO |
| **AndroidTest real (emulador API 36)** `Audit2MatrixGeneratorAndroidTest` | 1 | 1 (45 artes) | 0 | 0 | 0 | APROVADO |

### Falhas pré-existentes (registradas separadamente, não corrigidas)

1. `HelpContextualCoverageTest > metadados de tela e cobertura nao mudaram nem tem segunda associacao` — `expected: 33, but was: 35`.
2. `HelpContextualCoverageTest > cada rota resolve para o capitulo declarado no manifest` — `expected: 42, but was: 45`.
3. *(Resolvida / não reproduzida nesta execução)* `FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos` — passou nesta execução.

*Observação técnica importante:* testes `AdsImageWriterTest` em Robolectric (JVM) retornam `Bitmap`/`Canvas` simulados (arquivos com tamanho idêntico por modelo/formato, ex.: `39010B` para todo `SPORT VERTICAL`). **Apenas** a execução real no ART/Android 16 do emulador (`Audit2MatrixGeneratorAndroidTest` e uso real do app) gerou pixels reais para avaliação visual.

---

## 5. Resultado dos testes no emulador

- **Build & install:** `:app:installDebug` OK (`BUILD SUCCESSFUL`).
- **Desempenho real de renderização (ART / API 36):** 45 imagens renderizadas em **1,677 s totais** (`13,0 ms` a `86,8 ms` por imagem — bem abaixo da meta SC-004 de `1 s` prévia / `2 s` final).
- **Fluxos exercitados com sucesso:**
  - Painel (`02`, `10`), Catálogo (`03`, `11`), Meus anúncios vazio (`12`), Duplicados (`20`) e diálogo de seleção de lote (`21`).
  - Detalhe de exemplar elegível `e001` (`70`) e bloqueio de exclusão com vínculo (`71`).
  - Detalhe de exemplar sem oferta `e015` (`73`) sem ação e com texto orientativo.
  - Detalhe de exemplar sem foto `e005` (`74`) e diálogo **Exemplar sem foto** (`75`).
  - Editor individual etapas 1→2→3→4 (`22`–`34`), validação de etapa vazia (`25`), preferências comerciais (`29`, `30`), troca dos 3 modelos e 2 formatos (`31`–`34`).
  - Salvamento na galeria (`Pictures/DiecastCollector/anuncio-96b9ce1f.jpg`, `1080×1920`, `157012B`, `EXIF={}`, `APP1=false`).
  - Abertura do Android Sharesheet (`35`) e cancelamento voltando intacto ao editor (`36`).
  - Meus anúncios com 1 item (`40`), Visualizador em tela cheia + botão X (`41`), menu ⋮ (`42`), transições `Disponível` → `Reservado` (`43`) → `Negociação concluída` com confirmação (`44`) → `Marcar disponível` → `Retirar` (`45`).
  - Aviso tonal `WITHDRAWN` no editor (`46`).
  - Persistência após `am force-stop` + relançamento (`50`).
  - Fluxo completo de lote com 3 itens incluindo `e016` com foto ausente no disco (`51`–`57`), confirmando preenchimento automático das preferências (`Pix`, `Dinheiro`, `Pagamento na retirada`, `Curitiba`, `PR`, `Batel`, `Disponível para venda!`) e salvamento (`anuncio-57caa6fe.jpg`, `185 KB`).
  - Responsividade e acessibilidade: Paisagem (`60`), Tema escuro (`61`), Tablet expandido `1280×800 dp` dois painéis (`62`), Fonte 200% (`63`).

---

## 6. Avaliação visual por modelo (imagens reais do emulador)

| Modelo | Vertical (1080×1920) | Quadrado (1080×1080) | Avaliação geral |
|---|---|---|---|
| **Esportivo (`SPORT`)** | Boa identidade visual (preto/vermelho/amarelo), preço em alto destaque, sem cortes na foto (`kombi_min`, `kombi_horiz_min`, `foto_vert_916`, `foto_pano`, `extenso_alto`). Porém: título branco `"Pickup"` cruza a faixa diagonal vermelha; ícone/rótulo vermelho sobre `#171717` com contraste limítrofe; `Diecast Collector` duplicado (topo + rodapé) sem promo; `promo80` truncado em 1 linha (`extenso_alto_sport_vertical.jpg`); nome do modelo 59 chars truncado (`...Turbo…`). | Boa hierarquia e leitura. Mesmo problema de `Diecast Collector` duplicado (topo + rodapé) e foto pequena quando há muita informação comercial. | **PARCIAL** (ajustar contraste de título/faixa, duplicação da marca e quebra de promo 80 chars). |
| **Premium (`PREMIUM`)** | Visual sóbrio e elegante (azul-noite/grafite/dourado, serifada no título). Melhor legibilidade geral entre os 3 individuais. Ressalvas: `Diecast Collector` duplicado sem promo; no cenário sem foto o retângulo cinza ocupa ~65% da altura (`semfoto_curto_premium_vertical.jpg`); com foto horizontal + info mínima, sobra espaçamento alto entre blocos. | Elegante e bem alinhado. `Diecast Collector` duplicado no rodapé; foto encolhe quando há muita info comercial. | **PARCIAL** (melhor individual; ajustar duplicação da marca e equilíbrio vertical sem foto). |
| **Promocional (`PROMO`)** | Alto contraste excelente (amarelo/preto no preço), boa identidade visual, ótima leitura no arquivo salvo da galeria (`anuncio-96b9ce1f.jpg`). Ressalvas: `Diecast Collector` duplicado sem promo; `promo80` truncado em 1 linha. | Bom destaque mesmo com preço máximo `R$ 1.000.000,00` (`preco_max_promo_q.jpg`) e emojis/Unicode (`🔥🚗✨ 日本語`, `emoji_unicode_promo_q.jpg`). Ressalvas: em `extenso_alto_promo_square.jpg`, a foto fica minúscula cercada de barras pretas laterais e `promo80` é truncado (`123456…`); `Diecast Collector` duplicado no rodapé. | **PARCIAL** (corrigir truncamento de promo 80 chars, tamanho da foto com info extensa no quadrado e marca duplicada). |
| **Lote (`BATCH`)** | Bom com 2 itens (`batch_2_min`, `batch_2_semfoto`). **Problemas graves em 4/6/8 itens:** (1) em `batch_6_ext_vertical.jpg`, a **vírgula de `R$ 680,00` sobrepõe `"Preço negociável"`**; (2) nos lotes de 6 e 8 itens os **chips de nome cobrem quase metade das fotos**; (3) `"e mais 2 exemplares"` em `batch_8_max_vertical.jpg` confunde itens com exemplares (são 2 itens, 3 exemplares). | **CRÍTICO:** em `batch_6_ext_square.jpg` e `batch_8_max_square.jpg`, as **fotos somem atrás dos chips de nome** (sobram só faixas de ~35 px com uma ponta roxa visível!). Além disso, `R$ 680,00` sobrepõe `"Preço negociável"`, `R$ 1.250,00` encosta em `"Preço fixo"`, `a partir de R$ 120,00` encosta em `"Preço fixo"` (`batch_2_semfoto_square.jpg`), e grade 3×2 para 4 itens deixa 2 slots vazios (`batch_4_unit_square.jpg`). | **REPROVADO** (bloqueador para liberação até corrigir grade/chips no quadrado e sobreposição do preço). |

### Investigação específica: área vazia na Kombi T2 Pickup

- Em `HEAD` (`f0ffbe7`), o `AdsImageWriter.kt` já **distribui** o espaço excedente (`leftover`) entre os gaps (`extra = leftover / gapSlots`) em vez de empilhar tudo como um único vazio abaixo do preço.
- **Resultado real:** em `kombi_min_sport_vertical.jpg`, `kombi_min_premium_vertical.jpg` e `kombi_min_promo_vertical.jpg` (foto quadrada `800×800`), a distribuição ficou equilibrada sem grande buraco inferior. Já em `kombi_horiz_min_sport_v.jpg` (foto `1920×1080` + informação comercial mínima no 9:16), a altura da foto é limitada pela proporção (`~535 px`) e ainda gera espaçamento vertical folgado entre a foto, o preço e o card de pagamento (~450 px distribuídos). No cenário sem foto (`semfoto_curto_premium_vertical.jpg`), o painel vazio ocupa grande parte da altura.
- **Comparação prévia vs arquivo exportado:** a pré-visualização da Etapa 4 (`31`–`34`, `56`) é **idêntica** ao JPEG exportado (`anuncio-96b9ce1f.jpg`), pois ambos usam o mesmo `AdsRenderer`.

---

## 7. Avaliação de usabilidade (UX / MD3)

- **Pontos positivos:** fluxo em 4 etapas claro com `LinearProgressIndicator`; chips compartilhados de `core/ui` (laranja, canto reto, borda reforçada) consistentes com o detalhe do exemplar; `SingleChoiceSegmentedButtonRow` em **Meus anúncios**; diálogo de tela cheia com botão X de 48 dp; confirmação explícita em **Negociação concluída**; dois painéis em paisagem/tablet; tema escuro limpo; fonte 200% sem sobreposição nem corte de rótulos.
- **Avaliação dos avisos vs `BackupWarningCard`:**
  - `WITHDRAWN` no editor (`46_withdrawn_editor_warning.png`): **segue o padrão tonal** (`Card` com `errorContainer`, ícone `Warning`, texto em `onErrorContainer`, padding `12 dp`), porém o tom `errorContainer` no tema claro fica muito sutil contra o fundo creme, e não oferece botão compacto **Reativar** (como o `BackupWarningCard` oferece **Criar backup**).
  - Avisos/erros **soltos (fora do padrão tonal MD3)**: `state.error` (linha 309), `noPhotoWarning` inline na Etapa 1 (linha 559), `ad_error_batch_min` (linha 620) e `ErrorsBlock` (linha 1072) de `AdEditorScreen.kt`.
- **Problemas de UX encontrados:**
  1. **Scroll compartilhado entre etapas** (`AdEditorScreen.kt`): ao avançar da Etapa 3 para a Etapa 4, a tela abre rolada no meio, escondendo `"Etapa 4 de 4"`, **Modelo visual** e **Formato**.
  2. **Snackbar cobrindo botões do rodapé** (`25_editor_ind_step2_blocked.png`, `30_prefs_saved_toast.png`): o Snackbar cobre parcialmente **Voltar**/**Continuar** e não há erros inline junto aos campos obrigatórios.
  3. **Card de Meus anúncios após «Visualizar»** (`45_status_withdrawn_list.png`): renderizar a imagem inteira em `9:16` dentro do card empurra **Reativar**/**Editar** para fora da tela (e antes de visualizar não há miniatura).
  4. **Ausência de diálogo de descarte ao sair com alterações não salvas** (exigido pelo `ui-contract.md`).
  5. **Diálogo de lote em Duplicados** (`21_duplicates_batch_dialog.png`) sem `verticalScroll` na lista.

---

## 8. Avaliação de acessibilidade

- **Aprovado:** alvos ≥ 48 dp nos botões, chips e itens clicáveis verificados; `contentDescription` em pré-visualização, botões de voltar, fechar, compartilhar e mais ações; roles semânticos (`RadioButton`, `Checkbox`, `Switch`); suporte a **fonte 200%** (`63_batch_step4_font200.png`) sem corte nem sobreposição; tema escuro com ótimo contraste (`61_batch_step4_dark.png`).
- **Pendências / riscos:**
  - **Barra de status no tema claro** (`10`, `12`, `20`, `22`, `25`, `34`, `40`, `46`, `56`, `70`, `73`): ícones e relógio **brancos sobre fundo bege claro** (quase ilegíveis em todo o app).
  - Contraste limítrofe no modelo `SPORT` entre título branco sobre faixa vermelha e ícone/rótulo vermelho sobre painel `#171717`.
  - Ausência de leitor de tela (TalkBack) executado manualmente.

---

## 9. Salvamento, compartilhamento e integridade

- **Galeria (`MediaStore`, API 36):** salvo em `/sdcard/Pictures/DiecastCollector/anuncio-96b9ce1f.jpg` (`157012 B`, `1080×1920`) e `anuncio-57caa6fe.jpg` (`185 KB`).
- **Android Sharesheet:** abriu com sucesso (`Quick Share`, `Print`, `Drive`, `Maps`, `Messages`). Cancelamento retornou ao editor sem erro.
- **WhatsApp:** não instalado no emulador (marcado como **BLOQUEADO**).
- **Permissão API 26–28 (`hw_test_26`):** **NÃO EXECUTADO** nesta rodada.
- **Integridade do banco (diff exato antes/depois):**
  - `exemplar`: **UNCHANGED**
  - `duplicate_offer`: **UNCHANGED**
  - `negotiation`: **UNCHANGED**
  - `photo`: **UNCHANGED**
- **EXIF / metadados:** foto de entrada `e004/h_hd_0.jpg` confirmada com `APP1/EXIF = true`; todos os 45 JPEGs gerados + `anuncio-96b9ce1f.jpg` confirmados com **`APP1/EXIF = false`**.
- **Preferências (`app_setting`):** confirmado salvamento em `ads.preferences` e preenchimento automático em novo anúncio de lote. Porém `pickupPhrase` **não** é salvo no JSON apesar de `ad_prefs_hint` afirmar que salva.

---

## 10. Limitações de ambiente e cenários não executados

- WhatsApp não instalado no emulador (bloqueia teste de envio direto no WhatsApp).
- AVD API 26 (`hw_test_26`) não inicializado nesta rodada (teste de permissão `WRITE_EXTERNAL_STORAGE` API 26–28 não executado).
- Simulação real de erro de I/O / disco cheio, interrupção no meio da renderização (13–86 ms), grande volume (100+ anúncios/miniaturas) e alteração concorrente de disponibilidade no meio da edição não executadas via UI.
- TalkBack ativo manualmente não executado.
- Alternância explícita de modo avião (offline) não executada via UI (emulador sem conta/rede do app; código 100% local sem cliente HTTP).

---

## 11. Problemas encontrados (classificados)

| ID | Sev. | Tipo | Descrição | Passos p/ reproduzir | Esperado | Obtido | Evidência | Arquivos envolvidos | Recomendação |
|---|---|---|---|---|---|---|---|---|---|
| **P-01** | **Crítico** | Visual | No modelo **Lote** quadrado com 6–8 itens, as fotos ficam escondidas atrás dos chips de nome (~35 px de altura). | Gerar `BATCH` `SQUARE` com 6 ou 8 itens (ex.: `batch_6_ext_square.jpg`). | Fotos visíveis em grade legível sem sobreposição. | Só chips de nome visíveis e 1 ponta de foto aparecendo. | `generated-ads-real/batch_6_ext_square.jpg`, `batch_8_max_square.jpg` | `core/data/src/main/kotlin/br/com/diecastcollector/data/ads/AdsImageWriter.kt` | Limitar altura/tamanho do bloco de texto no quadrado, aumentar altura mínima da grade e posicionar rótulo abaixo/menor ou sobrepondo só com altura suficiente. |
| **P-02** | **Alto** | Visual | No modelo **Lote**, a vírgula/parte inferior do preço sobrepõe `"Preço negociável"`/`"Preço fixo"` (e `a partir de …` encosta nos rótulos). | Gerar `BATCH` com `R$ 680,00` (`NEGOTIABLE`), `R$ 1.250,00` ou `a partir de R$ 120,00` no quadrado. | Preço e condição com folga vertical sem toque/sobreposição. | Vírgula de `R$ 680,00` toca a letra `v` de `negociável`. | `generated-ads-real/batch_6_ext_vertical.jpg`, `batch_6_ext_square.jpg`, `batch_8_max_square.jpg`, `batch_2_semfoto_square.jpg` | `AdsImageWriter.kt` (`drawPriceBlock`) | Reduzir `priceSize` máximo em lote ou aumentar `priceHeight` e usar `FontMetrics` para calcular baseline exata. |
| **P-03** | **Alto** | Visual | Nos lotes verticais com 4–8 itens, o chip escuro do nome cobre o topo/metade das miniaturas. | Gerar `BATCH` `VERTICAL` com 6 ou 8 itens. | Miniaturas integralmente visíveis. | Chip cobre metade da foto (teto dos carros escondido). | `generated-ads-real/batch_6_ext_vertical.jpg`, `batch_8_max_vertical.jpg` | `AdsImageWriter.kt` (`drawPhotoGrid`, `drawPhotoLabel`) | Posicionar o nome em faixa abaixo da foto ou reduzir fonte/padding do chip e garantir altura mínima por célula. |
| **P-04** | **Alto** | Funcional | Na Etapa 1 do anúncio **individual**, selecionar «Foto 2»/«Foto 3» altera o `draft`, mas chip e miniatura ficam travados em «Principal». | Abrir exemplar `e001` (3 fotos) → tocar em «Foto 2». | Chip «Foto 2» marcado e miniatura atualizada. | Chip «Principal» permanece marcado e miniatura não muda (embora Etapa 4 use a Foto 2). | `screenshots/22_editor_ind_step1_3photos.png`, `23_editor_ind_step1_photo2.png`, `31_editor_ind_step4_sport_v_top.png` | `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt` (l. 549–554) | Passar `selectedPhotoId = draft.items.firstOrNull()?.photoId` para `ExemplarReadOnly`. |
| **P-05** | **Médio** | Privacidade / Contrato | `internalCode` (`COD-INT-xxx`) é exibido na lista de seleção do editor (individual/lote) e no diálogo de lote em Duplicados, divergindo de FR-046. | Abrir «Anúncio em lote» (Meus anúncios ou Duplicados). | Não exibir código interno no formulário de anúncio (FR-046). | Exibe `COD-INT-021 • Majorette • 1:64`. | `screenshots/21_duplicates_batch_dialog.png`, `51_batch_step1.png` | `AdEditorScreen.kt` (l. 601, 646), `DuplicatesScreen.kt` (l. 211) | Remover `internalCode` (ou confirmar exceção se for só para diferenciar duplicados na UI). |
| **P-06** | **Médio** | Funcional (FR-021) | Em anúncio de **lote**, sugestões de texto usam a disponibilidade do **1º exemplar disponível do acervo inteiro**, não dos selecionados. | Selecionar 3 itens `SALE` (`F40`, `Mustang`, `Charger`) → Etapa 3. | Não sugerir `"Aceito propostas de troca!"`. | Sugeriu `"Aceito propostas de troca!"`. | `screenshots/54_batch_step3_prefs_check.png` | `AdEditorScreen.kt` (l. 969) | Derivar `hasSale`/`hasTrade` da união/interseção dos exemplares selecionados no `draft.items`. |
| **P-07** | **Médio** | Funcional (FR-044) | Foto ausente no disco (`e016`) vira espaço reservado silenciosamente sem aviso ao usuário. | Criar lote com `Dodge Charger R/T` (`e016`). | Avisar sobre foto ausente + usar placeholder. | Placeholder aparece sem nenhum aviso. | `screenshots/56_batch_step4_preview.png` | `AdEditorViewModel.kt`, `AdvertisementRepositoryImpl.kt` | Detectar `photo.path` inexistente ao carregar/gerar e exibir aviso tonal/diálogo. |
| **P-08** | **Médio** | Visual | Texto promocional no limite de **80 caracteres** é truncado em 1 linha com `…` (vertical e quadrado), contrariando `ad-format.md`. | Gerar arte com `promo80` (80 chars). | Quebra em até 2 linhas sem perda de texto. | Cortado com `…` em 1 linha (`…Miniatura lacrada, …`). | `generated-ads-real/extenso_alto_sport_vertical.jpg`, `extenso_alto_promo_square.jpg`, `batch_6_ext_vertical.jpg` | `AdsImageWriter.kt` (`drawFooter`) | Permitir `wrap(..., maxLines = 2)` no rodapé reduzindo fonte até 28 px. |
| **P-09** | **Médio** | UX / MD3 | `rememberScrollState()` é compartilhado entre etapas; Etapa 4 abre rolada no meio, escondendo indicador, modelo e formato. | Rolar Etapa 3 e tocar «Continuar». | Etapa 4 iniciar no topo. | Abre direto em «Pré-visualização». | `screenshots/31_editor_ind_step4_sport_v_top.png` | `AdEditorScreen.kt` | Usar `LaunchedEffect(state.step) { scrollState.scrollTo(0) }` (ou scroll por etapa). |
| **P-10** | **Médio** | UX / MD3 | Etapa 2 sem erro inline junto aos campos e sem resumo no topo; Snackbar cobre botões «Voltar»/«Continuar». | Tocar «Continuar» vazio na Etapa 2. | Erros em pt-BR junto aos campos e resumo visível. | Só Snackbar cobrindo o rodapé. | `screenshots/25_editor_ind_step2_blocked.png` | `AdEditorScreen.kt` | Exibir erro tonal/inline nos campos após tentativa de avanço e evitar Snackbar por cima dos botões. |
| **P-11** | **Médio** | UX | Em **Meus anúncios**, após «Visualizar», a prévia inteira `9:16` é injetada no card empurrando «Reativar»/«Editar» para fora da dobra. | Salvar anúncio → Meus anúncios → «Visualizar» → fechar X. | Miniatura compacta no card mantendo ações visíveis. | Card fica maior que a tela inteira; ações somem abaixo da dobra. | `screenshots/45_status_withdrawn_list.png`, `45b_withdrawn_card_actions.png` | `AdsListScreen.kt` | Limitar altura da miniatura no card (ex.: `120 dp` ou thumbnail lateral), reservando tamanho cheio ao `AdViewerDialog`. |
| **P-12** | **Médio** | UX / Contrato | Sair do editor com alterações não salvas não pede confirmação de descarte (`ui-contract.md`). | Editar campos no editor e voltar. | AlertDialog «Descartar/Manter». | Sem `BackHandler` nem diálogo de confirmação (análise de código confirmada). | `AdEditorScreen.kt` | `AdEditorScreen.kt` | Adicionar `BackHandler` + `AlertDialog` quando `dirty`. |
| **P-13** | **Médio** | Funcional (FR-033) | `draft` e `step` ficam apenas em `MutableStateFlow`, não em `SavedStateHandle` (risco em process death). | Ver `AdEditorViewModel.kt`. | Persistir em `SavedStateHandle`. | Só args de navegação lidos do `SavedStateHandle`. | `AdEditorViewModel.kt` | `AdEditorViewModel.kt` | Serializar rascunho/etapa em `SavedStateHandle` para sobreviver a encerramento pelo sistema. |
| **P-14** | **Médio** | Funcional / UX | `ad_prefs_hint` diz que salva **frase de retirada**, mas `saveCurrentPreferences()` não salva `pickupPhrase`. | Salvar preferências e inspecionar `app_setting`. | JSON conter `pickupPhrase` (ou texto atualizado). | `pickupPhrase` ausente no JSON. | `build/ads-audit-2/` log de `app_setting` | `AdEditorViewModel.kt`, `strings.xml` (`ad_prefs_hint`) | Alinhar implementação e texto explicativo. |
| **P-15** | **Baixo** | UX / MD3 | Diálogo de seleção de lote em Duplicados (`AlertDialog`) não possui `verticalScroll`. | Ter 10+ duplicados disponíveis e abrir «Anúncio em lote». | Lista rolável com botões acessíveis. | `Column` simples sem rolagem. | `screenshots/21_duplicates_batch_dialog.png` | `DuplicatesScreen.kt` (l. 191) | Adicionar `Modifier.verticalScroll(rememberScrollState())`. |
| **P-16** | **Baixo** | Visual | Marca `Diecast Collector` aparece duplicada (topo e rodapé) em todos os quadrados e em todos os verticais sem texto promocional. | Gerar qualquer `SQUARE` ou `VERTICAL` sem promo. | Marca única. | Duas ocorrências (`topo` + `rodapé`). | `generated-ads-real/kombi_min_*.jpg`, `preco_max_promo_q.jpg` | `AdsImageWriter.kt` (`drawFooter`) | Omitir repetição no rodapé quando já exibida no cabeçalho. |
| **P-17** | **Baixo** | Visual | Texto `"e mais 2 exemplares"` no lote de 8 itens (11 exemplares) confunde **itens** com **exemplares**. | Gerar `batch_8_max_vertical.jpg`. | `"e mais 2 itens"` ou `"e mais 3 exemplares"`. | `"e mais 2 exemplares"` (`items.size - 6`). | `generated-ads-real/batch_8_max_vertical.jpg` | `AdsImageWriter.kt` (`buildInfoBlocks`) | Somar `quantity` dos itens excedentes ou dizer `"itens"`. |
| **P-18** | **Baixo** | Visual | Avisos inline de erro/sem foto/lote mínimo em `AdEditorScreen` usam texto solto em vez de `Card` tonal MD3; card `WITHDRAWN` não oferece botão «Reativar». | Ver `AdEditorScreen.kt` e `46_withdrawn_editor_warning.png`. | Consistência com `BackupWarningCard`. | `WITHDRAWN` usa `Card(errorContainer)` (sem botão); demais são texto solto. | `screenshots/46_withdrawn_editor_warning.png`, `51_batch_step1.png` | `AdEditorScreen.kt` | Padronizar avisos em `Card` tonal com ação contextual quando aplicável. |
| **P-19** | **Baixo** | Acessibilidade | Barra de status com ícones/hora **brancos sobre fundo bege claro** no tema claro (problema transversal). | Abrir qualquer tela no tema claro. | Ícones escuros na barra de status. | Ícones brancos quase invisíveis. | `screenshots/10`, `12`, `20`, `22`, `40`, `70`, `73` | Tema/edge-to-edge do app | Configurar `isAppearanceLightStatusBars = true` no tema claro. |
| **P-20** | **Baixo** | Contrato / Docs | Pequenas divergências de contrato e manual: atalho chama-se `Anúncios` (vs `Meus anúncios`); `Gerar anúncio` no detalhe está no corpo como `PRIMARY` (vs `SubscreenTopBar` `SECONDARY`); manual §40 diz *"no máximo 6 exemplares"* e *"miniatura na lista"*. | Comparar `spec`/`ui-contract`/`MANUAL_USUARIO_COMPLETO.md` com o app. | Documentação e UI alinhadas. | Divergências textuais/layout. | `screenshots/03`, `70`; `MANUAL_USUARIO_COMPLETO.md:4157,4174` | `strings.xml`, `ui-contract.md`, `MANUAL_USUARIO_COMPLETO.md` | Atualizar documentação/contrato ou ajustar rótulos/posição. |
| **P-21** | **Baixo** | Pré-existente | 2 falhas em `HelpContextualCoverageTest` (`33 vs 35` e `42 vs 45`). | `:app:testDebugUnitTest`. | Verde. | 2 falhas. | `build/ads-audit-2/unit-tests.log` | `HelpContextualCoverageTest.kt` | Atualizar metadados/manifest de ajuda contextual (em tarefa própria). |
| **P-22** | **Baixo** | Visual | No `BATCH` quadrado com 4 itens, grade `3×2` deixa 2 espaços vazios assimétricos. | Gerar `batch_4_unit_square.jpg`. | Grade `2×2` equilibrada. | `3` na linha 1 + `1` na linha 2. | `generated-ads-real/batch_4_unit_square.jpg` | `AdsImageWriter.kt` (`drawPhotoGrid`) | Para `4` itens, usar `2×2`. |

---

## 12. Prioridade das correções

1. **Prioridade 1 (Bloqueadores — antes de aprovar):** **P-01**, **P-02**, **P-03** (layout do lote e sobreposição de preço), **P-04** (seleção de foto no individual).
2. **Prioridade 2 (Alta / Média — qualidade e conformidade):** **P-05** (`internalCode`), **P-06** (sugestões em lote), **P-07** (aviso foto ausente), **P-08** (promo 80 chars), **P-09** (reset de scroll entre etapas), **P-10** (erros inline / Snackbar), **P-11** (card em Meus anúncios), **P-12** (confirmação ao sair), **P-13** (`SavedStateHandle`), **P-14** (`pickupPhrase` em preferências).
3. **Prioridade 3 (Baixa — polimento e documentação):** **P-15**, **P-16**, **P-17**, **P-18**, **P-19**, **P-20**, **P-21**, **P-22**.

---

## 13. Matriz de cobertura completa

| ID | Cenário | Modelo | Formato | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|---|
| A-01 | `:core:domain:test` | — | — | Verde | 285/285 (16 ads) | APROVADO | `build/ads-audit-2/unit-tests.log` |
| A-02 | `:core:data:testDebugUnitTest` | — | — | Verde | 518/518 (16 ads) | APROVADO | `build/ads-audit-2/unit-tests.log` |
| A-03 | `:app:testDebugUnitTest` (ads) | — | — | Verde | 18/18 ads | APROVADO | `build/ads-audit-2/unit-tests.log` |
| A-04 | `:app:testDebugUnitTest` (regressão ajuda) | — | — | Verde | 2 falhas pré-existentes | REPROVADO | `HelpContextualCoverageTest` |
| A-05 | `:app:installDebug` (HEAD) | — | — | Build & install OK | OK | APROVADO | `build/ads-audit-2/install-debug.log` |
| A-06 | Render real 45 artes no emulador | Todos | Vert./Quad. | 45 OK, dim. exatas, sem EXIF | 45/45 OK em 1,677 s | APROVADO | `generated-ads-real/manifest.txt` |
| FR-001 | `Gerar anúncio` só se OWNED + SALE/TRADE/BOTH | — | — | Visível e001; ausente e015 + dica | Conforme (posição diverge do contrato) | APROVADO | `70`, `73` |
| FR-002 | Não altera acervo | Ind./Lote | Vert./Quad. | Zero alteração | Diff SQLite: `UNCHANGED` | APROVADO | `db_*_before/after.txt` |
| FR-003 | Área Meus anúncios + atalho no Catálogo | — | — | Lista + Novo ind./lote | Atalho `Anúncios` (não `Meus anúncios`) | PARCIAL | `03`, `12`, `40` |
| FR-004 | Lote só OWNED com oferta, min 2 | Lote | — | 16 elegíveis, min 2 | Filtrado corretamente | APROVADO | `51_batch_step1.png` |
| FR-005 | Dados automáticos; sem série | Ind./Lote | Vert./Quad. | Modelo/fab/escala; sem série | Conforme | APROVADO | `22`, `anuncio-96b9ce1f.jpg` |
| FR-006 | Escolher foto do próprio exemplar | Ind. | — | Chip e thumb mudam | Arte muda, mas UI trava em «Principal» | REPROVADO | `22`, `23`, `31` (P-04) |
| FR-007 | Exemplar sem foto avisa e permite continuar | Ind. | — | Diálogo + placeholder | Diálogo OK + placeholder OK | APROVADO | `75`, `semfoto_curto_*` |
| FR-008 | Preço individual > 0 até R$ 1M | Ind. | Vert./Quad. | `R$ 1.000.000,00` OK; vazio bloqueia | OK (validação) | APROVADO | `25`, `preco_max_promo_q.jpg` |
| FR-009 | Condição Fixo/Negociável sem padrão | Ind./Lote | — | Sem padrão presumido | Conforme | APROVADO | `25`, `53` |
| FR-010 | Não usa aquisição/estimado como preço | Ind. | — | Campo vazio | Campo abriu vazio | APROVADO | `24`, `25` |
| FR-011 | Lote: preços unit. e/ou conjunto | Lote | Vert./Quad. | Independentes | Unitários e conjunto OK | APROVADO | `batch_4_unit_*`, `batch_6_ext_*` |
| FR-012 | Lote: quantidade 1..99 e total | Lote | Vert./Quad. | Exibe un. e total | OK (mas `"e mais 2 exemplares"` impreciso) | PARCIAL | `batch_8_max_*` (P-17) |
| FR-013 | Formas de pagamento (≥1) + Outra ≤40 | Ind./Lote | Vert./Quad. | Chips + validação | OK nos testes e na UI | APROVADO | `25`, `extenso_alto_*` |
| FR-014 | Condição de pagamento opcional | Ind./Lote | Vert./Quad. | Escolha única + Outra | OK | APROVADO | `25`, `extenso_alto_*` |
| FR-015 | Sem campo de parcelas | Ind./Lote | — | Ausente | Ausente | APROVADO | `24`, `53` |
| FR-016 | Seletor Exibir retirada; sem logradouro | Ind./Lote | Vert./Quad. | Liga/desliga; sem rua/nº | Conforme | APROVADO | `28`, `55`, `kombi_min_*` |
| FR-017 | Frase de retirada (3 opções) | Ind./Lote | Vert./Quad. | Sugestão sem impor | Conforme | APROVADO | `29`, `55` |
| FR-018 | Sem frete/Correios/transportadora | Ind./Lote | Vert./Quad. | Ausente | Ausente em UI e artes | APROVADO | Todas as imagens |
| FR-019 | Contato opcional via switch | Ind./Lote | Vert./Quad. | Ausente se desligado | Ausente em `anuncio-96b9ce1f.jpg` | APROVADO | `28`, `anuncio-96b9ce1f.jpg` |
| FR-020 | Sem autopreenchimento de dados pessoais | — | — | Só digitado/preferência | Campo vazio por padrão | APROVADO | `27`, `54` |
| FR-021 | Promo ≤80 chars + sugestões pela oferta | Ind./Lote | Vert./Quad. | Ind. OK; lote falha | Lote `SALE` sugeriu troca | REPROVADO | `27`, `54` (P-06) |
| FR-022 | Salvar/carregar preferências comerciais | Ind./Lote | — | Preenche novos anúncios | Preenche (falta `pickupPhrase`) | PARCIAL | `53`, `55` (P-14) |
| FR-023 | Editar anúncio não altera preferências | Ind./Lote | — | Ação explícita + limpar | Unitário OK; UI salvar OK | APROVADO | `29`, `30`, `AdEditorViewModelTest` |
| FR-024 | 4 modelos (3 ind. + Lote) | Todos | — | Troca na prévia | Conforme | APROVADO | `31`–`34`, `56` |
| FR-025 | Identidade visual dos 4 modelos | Todos | Vert./Quad. | Conforme descrição | 3 ind. OK; Lote com bugs graves | PARCIAL | Seção 6 |
| FR-026 | Sem marca de terceiro; `Diecast Collector` | Todos | Vert./Quad. | Presente sem 3º | Presente (duplicada topo/rodapé) | PARCIAL | `kombi_min_*` (P-16) |
| FR-027 | Vertical 1080×1920 e Quadrado 1080×1080 | Todos | Vert./Quad. | Dimensões exatas | 45/45 exatas | APROVADO | `manifest.txt` |
| FR-028 | Sem distorção, corte ou sobreposição | Todos | Vert./Quad. | Zero corte/sobreposição | Sobreposição de preço e fotos ocultas no Lote | REPROVADO | `batch_6_*`, `batch_8_*` (P-01..P-03) |
| FR-029 | Lote até 6 fotos + total informado | Lote | Vert./Quad. | 6 fotos + total | Total OK; fotos somem no quadrado | REPROVADO | `batch_8_max_square.jpg` (P-01) |
| FR-030 | Pré-visualização reflete alterações | Ind./Lote | Vert./Quad. | Reflete campos | Conforme | APROVADO | `31`–`34`, `56` |
| FR-031 | Prévia = imagem final | Ind. | Vert. | Mesmo renderer | Idêntico a `anuncio-96b9ce1f.jpg` | APROVADO | `34`, `anuncio-96b9ce1f.jpg` |
| FR-032 | Validação bloqueia com erro visível | Ind. | — | Inline + resumo | Bloqueia, mas só Snackbar cobre rodapé | PARCIAL | `25` (P-10) |
| FR-033 | Preserva dados em rotação/tema/processo | Lote | Vert. | Rotação/tema OK | Rotação/tema OK; `draft` não está em `SavedStateHandle` | PARCIAL | `60`, `61` (P-13) |
| FR-034 | Salvar na galeria e Compartilhar offline | Ind./Lote | Vert. | Galeria + Sharesheet | Ambos OK | APROVADO | `35`, `anuncio-96b9ce1f.jpg` |
| FR-035 | Revisão na prévia antes de salvar | Ind./Lote | — | Sem auto-post | Conforme | APROVADO | `34`, `56` |
| FR-035A | Grava automaticamente ao Salvar/Compartilhar | Ind./Lote | — | Sem botão extra | Conforme (2 anúncios gravados) | APROVADO | `40`, DB |
| FR-036 | `FileProvider` + nome sem dados pessoais | Ind. | Vert. | `anuncio-<8>.jpg` | `anuncio-96b9ce1f.jpg` | APROVADO | `gallery-pulled/` |
| FR-037 | Indicador + ignora toque repetido + retry | Ind. | — | Busy desabilita botões | Unitário OK; UI visual OK | PARCIAL | `AdEditorViewModelTest` |
| FR-038 | Permissão API 26–28 ao salvar | — | — | Solicita em contexto | Não testado no `hw_test_26` | NÃO EXECUTADO | — |
| FR-039 | Meus anúncios: listar/visualizar/editar/compartilhar/retirar | Ind. | Vert. | Completo | Funcional; UX ruim após «Visualizar» | PARCIAL | `40`–`45` (P-11) |
| FR-040 | 4 estados independentes do acervo | Ind. | — | 4 estados OK | Todos testados; DB intacto | APROVADO | `40`–`45`, DB diff |
| FR-041 | `CLOSED` pede confirmação explícita | Ind. | — | AlertDialog claro | Confirmado | APROVADO | `44_confirm_closed_dialog.png` |
| FR-042 | `WITHDRAWN` bloqueia share; sem exclusão | Ind. | — | Sem share + aviso | Bloqueio na lista e no editor | APROVADO | `45`, `46` |
| FR-043 | Bloqueio de exclusão de exemplar com anúncio | — | — | Bloqueia com explicação | Bloqueado (mensagem genérica) | PARCIAL | `71_detail_e001_bottom.png` |
| FR-044 | Foto ausente na geração avisa + placeholder | Lote | Vert. | Aviso + placeholder | Placeholder OK, sem aviso | REPROVADO | `56_batch_step4_preview.png` (P-07) |
| FR-045 | Duplicados → anúncio ind./lote | Ind./Lote | — | Seleção múltipla | OK (sem scroll no diálogo) | PARCIAL | `20`, `21` (P-15) |
| FR-046 | Privacidade arte/form/arquivo/EXIF | Todos | Vert./Quad. | Sem proibidos/EXIF | Arte/EXIF OK; form exibe `internalCode` | PARCIAL | `manifest.txt`, `21`, `51` (P-05) |
| FR-047 | MD3, temas, 48 dp, contraste, fonte 200% | Todos | — | Conforme | Escuro e 200% OK; status bar claro e avisos soltos | PARCIAL | `61`, `63`, `46` (P-18, P-19) |
| FR-048 | Formulário em 4 etapas | Ind./Lote | — | Navegação frente/trás | Scroll não reseta; sem diálogo descarte | PARCIAL | `31` (P-09, P-12) |
| FR-049 | Compacta, média, expandida, paisagem | Todos | — | Sem corte | Compacta, paisagem, expandida OK | APROVADO | `34`, `60`, `62` |
| FR-050 | Estado vazio, erros acionáveis, sucesso | — | — | Mensagens claras | Estado vazio OK; Snackbar cobre rodapé | PARCIAL | `12`, `25`, `30` (P-10) |
| FR-051 | Manual, ajuda contextual, docs | — | — | Consistente | Falhas `HelpContextualCoverageTest` + divergências manual | REPROVADO | `unit-tests.log`, `MANUAL_USUARIO_COMPLETO.md` (P-20, P-21) |
| MV-01 | `SPORT` `VERTICAL` (min/std/semfoto/extenso) | SPORT | 1080×1920 | Sem corte/sobreposição | `promo80` truncado; título sobre faixa | PARCIAL | `generated-ads-real/*sport_vertical*` |
| MV-02 | `SPORT` `SQUARE` (min/std/semfoto/extenso) | SPORT | 1080×1080 | Sem corte/sobreposição | Marca duplicada; `promo80` truncado | PARCIAL | `generated-ads-real/*sport_square*` |
| MV-03 | `PREMIUM` `VERTICAL` (min/std/semfoto/extenso) | PREMIUM | 1080×1920 | Sem corte/sobreposição | Elegante; marca duplicada sem promo | PARCIAL | `generated-ads-real/*premium_vertical*` |
| MV-04 | `PREMIUM` `SQUARE` (min/std/semfoto/extenso) | PREMIUM | 1080×1080 | Sem corte/sobreposição | Marca duplicada; foto pequena no extenso | PARCIAL | `generated-ads-real/*premium_square*` |
| MV-05 | `PROMO` `VERTICAL` (min/std/semfoto/extenso) | PROMO | 1080×1920 | Sem corte/sobreposição | Alto contraste; `promo80` truncado | PARCIAL | `generated-ads-real/*promo_vertical*` |
| MV-06 | `PROMO` `SQUARE` (min/std/semfoto/extenso/max/emoji) | PROMO | 1080×1080 | Sem corte/sobreposição | Emoji/R$1M OK; foto minúscula no extenso | PARCIAL | `generated-ads-real/*promo_square*`, `emoji_*` |
| MV-07 | `BATCH` `VERTICAL` (2/4/6/8/semfoto) | BATCH | 1080×1920 | Grade + preço legíveis | Chip cobre foto; vírgula sobre `negociável` | REPROVADO | `generated-ads-real/batch_*_vertical.jpg` |
| MV-08 | `BATCH` `SQUARE` (2/4/6/8/semfoto) | BATCH | 1080×1080 | Grade + preço legíveis | Fotos somem em 6–8 itens; preço sobrepõe | REPROVADO | `generated-ads-real/batch_*_square.jpg` |
| MV-09 | Investigação Kombi T2 Pickup (quad e horiz) | Ind. | 1080×1920 | Sem buraco vazio inferior | Melhorou (distribuído nos gaps); folga na horiz | PARCIAL | `kombi_min_*`, `kombi_horiz_min_*` |
| MV-10 | Proporções extremas (9:16, 2:3, panorâmica, 320×180) | Ind. | Vert./Quad. | Sem distorção nem corte | 4 pontos de canto intactos | APROVADO | `foto_vert_*`, `foto_pano_*`, `foto_baixa_*` |
| MV-11 | Texto promocional 80 chars | Todos | Vert./Quad. | Até 2 linhas sem perda | Truncado com `…` em 1 linha | REPROVADO | `extenso_alto_*`, `batch_6_ext_*` |
| MV-12 | EXIF removido de foto com APP1/EXIF | Ind. | Vert./Quad. | `APP1/EXIF=false` | 45/45 + galeria `false` | APROVADO | `manifest.txt`, `gallery-pulled/` |
| EX-01 | Compartilhamento pelo WhatsApp | Ind. | Vert. | Abre WhatsApp | WhatsApp ausente no emulador | BLOQUEADO | — |
| EX-02 | Cancelamento do Sharesheet | Ind. | Vert. | Retorna intacto | Conforme | APROVADO | `36_after_share_cancel.png` |
| EX-03 | Compartilhamento/salvamento repetido | Ind. | Vert. | Atualiza arquivo | 1 arquivo por id na galeria | APROVADO | `gallery-pulled/` |
| EX-04 | Persistência após reiniciar o app | Ind. | Vert. | Mantém lista e estado | Conforme (`Retirado`) | APROVADO | `50_after_restart_ads_list.png` |
| EX-05 | Falha de armazenamento / disco cheio | — | — | Mensagem clara + retry | Não simulado no emulador | NÃO EXECUTADO | — |
| EX-06 | Funcionamento offline (modo avião) | — | — | Funciona sem rede | Não alternado modo avião | NÃO EXECUTADO | — |
| EX-07 | Toques rápidos / duplo clique | — | — | Ignora duplicado | Unitário OK; UI manual não repetida | NÃO EXECUTADO | — |
| EX-08 | Interrupção durante geração | — | — | Recupera sem corromper | Não simulado (render 13–86 ms) | NÃO EXECUTADO | — |
| EX-09 | Alteração de disponibilidade durante edição | — | — | Avisa e recarrega | Não simulado na UI | NÃO EXECUTADO | — |
| EX-10 | Grande quantidade de anúncios / miniaturas | — | — | Lista < 1 s | Não semeado 100+ itens | NÃO EXECUTADO | — |
| EX-11 | Classe de janela Média (600–839 dp) | — | — | Largura limitada / 2 col. | Não capturada separadamente | NÃO EXECUTADO | — |
| EX-12 | TalkBack ativo em todo o fluxo | — | — | Leitura e foco coerentes | Não executado manualmente | BLOQUEADO | — |
| EX-13 | Outros apps no Sharesheet (Drive/Messages) | Ind. | Vert. | Listados no seletor | Listados (`Quick Share`, `Drive`, `Messages`...) | APROVADO | `35_sharesheet.png` |
| EX-14 | Envio real a app de destino | Ind. | Vert. | Imagem anexada | Sem conta/destino configurado no emulador | BLOQUEADO | — |

---

## 14. Caminho das evidências

- **Screenshots da UI (53 PNGs):** `build/ads-audit-2/screenshots/`
- **Artes reais renderizadas no emulador (45 JPEGs + `manifest.txt`):** `build/ads-audit-2/generated-ads-real/`
- **JPEG salvo na galeria pelo app:** `build/ads-audit-2/gallery-pulled/anuncio-96b9ce1f.jpg`
- **Logs de build, testes, crash do seed e diff de integridade (14 arquivos):** `build/ads-audit-2/`
  - `unit-tests.log`, `install-debug.log`, `matrix-android.log`, `assemble-matrix-test.log`, `duplicates-crash.log`
  - `db_exemplar_before.txt` / `after.txt`, `db_offer_before.txt` / `after.txt`, `db_neg_before.txt` / `after.txt`, `db_photo_before.txt` / `after.txt`
- **Seed fictício gerado:** `build/ads-audit-2/seed/` (`seed.sql` + `images/`)
- **Scripts auxiliares (fora do código de produção):** diretório de scratch da sessão (`seed_ads_full.py`, `emu_ui.py`, `Audit2MatrixGeneratorAndroidTest.kt`).

---

## 15. Decisão / Próximo passo

**Recomendação:** **REPROVAR a feature até correção dos problemas Críticos/Altos (`P-01` a `P-04`)** e revisão dos itens Médios (`P-05` a `P-14`).

**Aguardando aprovação antes de iniciar qualquer correção.**
































Antes de iniciar qualquer correção, leia integralmente o relatório `docs/auditoria-gerador-anuncios-2026-12-26-v2.md` e consulte as evidências disponíveis em `build/ads-audit-2/`.

Utilize o relatório completo como referência principal para as correções, incluindo os problemas que não foram detalhados neste prompt.

Não se limite ao resumo executivo. Consulte a matriz de cobertura, os resultados dos testes e as evidências visuais.

# SPEC 038 — Correção do Gerador de Anúncios Visuais

## 1. Autorização

Autorizo a implementação das correções identificadas na segunda auditoria do Gerador de Anúncios Visuais.

- Projeto: Diecast Collector
- Branch: `038-gerador-anuncios-visuais`
- HEAD de referência: `f0ffbe7`
- Relatório: `docs/auditoria-gerador-anuncios-2026-12-26-v2.md`
- Escopo: correções P-01 a P-14.
- Não realizar commit, push, merge ou criação de outra branch.

O objetivo é corrigir os problemas identificados sem comprometer as funcionalidades existentes.

---

## 2. Análise inicial obrigatória

Antes de modificar qualquer arquivo:

1. Consultar `AGENTS.md` e as instruções específicas do projeto.
2. Confirmar a branch e o HEAD.
3. Verificar o estado do repositório.
4. Ler o relatório completo da segunda auditoria.
5. Consultar a SPEC 038, seu plano e suas tarefas.
6. Identificar os arquivos diretamente envolvidos nas correções.
7. Consultar as evidências visuais existentes em `build/ads-audit-2/`.

Evitar releituras desnecessárias de arquivos já analisados.

Utilizar a política de economia de tokens definida no projeto.

Não sobrescrever alterações existentes que não pertençam a esta tarefa.

---

# ETAPA 1 — Correções críticas e altas

## P-01 — Fotos ocultas nos anúncios em lote

**Prioridade: crítica.**

Problema:

No modelo Lote quadrado, com 6 ou 8 itens, as fotos ficam praticamente escondidas pelos chips de identificação.

### Correção esperada

- Reorganizar a distribuição vertical dos elementos.
- Garantir área útil suficiente para cada fotografia.
- Impedir que os nomes cubram as fotografias.
- Ajustar dinamicamente o layout conforme a quantidade de exemplares.
- Preservar a proporção das imagens.
- Evitar cortes excessivos das miniaturas.
- Manter a legibilidade dos textos.

### Validar

- Lotes com 1, 2, 3, 4, 5, 6, 7 e 8 exemplares.
- Formato quadrado.
- Formato vertical.
- Fotos horizontais, verticais e quadradas.
- Fotos com proporções extremas.

### Critério de aceite

Nenhuma fotografia poderá ficar escondida atrás dos chips ou de outros elementos.

---

## P-02 — Sobreposição dos preços

**Prioridade: alta.**

Problema:

O valor monetário sobrepõe os rótulos comerciais no modelo Lote.

### Correção esperada

- Separar adequadamente preço e condição comercial.
- Garantir espaçamento mínimo entre os elementos.
- Implementar dimensionamento adaptativo dos textos.
- Considerar valores monetários maiores.
- Considerar preços fixos, negociáveis e a partir de.
- Evitar sobreposição, truncamento indevido e saída dos limites da arte.

### Exemplos obrigatórios

- R$ 9,90
- R$ 120,00
- R$ 680,00
- R$ 1.250,00
- R$ 10.000,00
- A partir de R$ 120,00

### Critério de aceite

Todos os valores e rótulos devem permanecer legíveis, sem sobreposição, nas duas resoluções.

---

## P-03 — Chips cobrindo fotografias

**Prioridade: alta.**

Problema:

Nos anúncios verticais com 6 a 8 itens, os chips dos nomes ocupam uma parcela excessiva das fotografias.

### Correção esperada

- Reduzir a altura dos chips.
- Ajustar padding e tamanho da tipografia.
- Preferir posicionamento fora da área principal da fotografia.
- Adaptar o layout conforme a quantidade de itens.
- Manter contraste adequado.
- Evitar sobreposição desnecessária.

A fotografia da miniatura deve ser o principal elemento visual do anúncio.

### Critério de aceite

Os nomes devem permanecer identificáveis sem comprometer a visualização das miniaturas.

---

## P-04 — Seleção visual da fotografia

**Prioridade: alta.**

Arquivo identificado:

`app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt`

Componente:

`ExemplarReadOnly`

### Correção esperada

- Propagar corretamente o `selectedPhotoId`.
- Atualizar o chip da fotografia selecionada.
- Atualizar a miniatura exibida.
- Garantir consistência entre seleção, prévia e arte final.
- Preservar a fotografia selecionada durante a navegação entre etapas.

### Critério de aceite

Ao selecionar Foto 2 ou Foto 3, a interface deverá refletir imediatamente a seleção realizada.

A arte final deverá continuar utilizando a fotografia correta.

---

# ETAPA 2 — Correções funcionais e de UX

## P-05 — Exposição de códigos internos

**Prioridade: média.**

Remover a exibição de códigos internos como `COD-INT-xxx`:

- Na seleção de exemplares.
- No diálogo de seleção de lote em Duplicados.
- Em outros pontos do Gerador de Anúncios abrangidos pelo FR-046.

Não excluir os códigos do banco de dados.

A alteração deve ser exclusivamente na apresentação, respeitando os requisitos da SPEC 038.

---

## P-06 — Sugestões promocionais incorretas

**Prioridade: média.**

Problema:

As sugestões promocionais de anúncios em lote utilizam o primeiro exemplar disponível do acervo, em vez dos exemplares selecionados.

### Correção esperada

- Gerar sugestões exclusivamente com base nos itens selecionados.
- Respeitar a modalidade de negociação.
- Não sugerir troca quando os itens selecionados forem exclusivamente para venda.
- Tratar corretamente lotes com modalidades diferentes.
- Não consultar itens externos ao lote para definir a sugestão.

Adicionar testes automatizados para essas situações.

---

## P-07 — Fotografia indisponível

**Prioridade: média.**

Implementar aviso prévio quando a fotografia cadastrada não estiver disponível no armazenamento.

Respeitar o FR-044.

### Comportamento esperado

- Informar claramente a ausência da fotografia.
- Identificar o exemplar afetado.
- Evitar falhas na geração.
- Manter comportamento alternativo previsto na especificação.
- Não excluir registros nem modificar o acervo automaticamente.

O usuário não deve descobrir o problema somente depois de gerar o anúncio.

---

## P-08 — Texto promocional truncado

**Prioridade: média.**

Problema:

Textos promocionais de até 80 caracteres são truncados em uma única linha.

### Correção esperada

- Permitir quebra de linha.
- Ajustar o espaço destinado ao texto.
- Preservar o limite definido na SPEC.
- Evitar sobreposição com outros elementos.
- Garantir legibilidade nas duas resoluções.

Validar textos curtos, médios e no limite máximo permitido.

---

## P-09 — Rolagem compartilhada entre etapas

**Prioridade: média.**

Corrigir o compartilhamento indevido do estado de rolagem entre etapas do editor.

### Comportamento esperado

- Cada etapa deve possuir gerenciamento adequado de rolagem.
- Ao avançar, a nova etapa deve iniciar em posição apropriada.
- Ao retornar, preservar a posição anterior quando fizer sentido.
- Não ocultar campos ou ações importantes.

---

## P-10 — Snackbar e erros de validação

**Prioridade: média.**

Problema:

O Snackbar interfere nos botões Voltar e Continuar, e a Etapa 2 não apresenta adequadamente os erros de validação.

### Correção esperada

- Exibir erros próximos aos campos correspondentes.
- Utilizar componentes compatíveis com Material 3.
- Não bloquear ou cobrir os botões de navegação.
- Informar claramente o que precisa ser corrigido.
- Garantir acessibilidade das mensagens.

---

## P-11 — Visualização em Meus anúncios

**Prioridade: média.**

Problema:

A prévia completa em 9:16 é exibida dentro do card após tocar em Visualizar.

### Correção esperada

- Evitar expansão exagerada dos cards.
- Implementar visualização ampliada em componente apropriado.
- Preservar a proporção original da arte.
- Permitir fechamento simples.
- Adaptar a visualização para celulares e tablets.
- Manter a listagem organizada.

---

## P-12 — Confirmação de descarte

**Prioridade: média.**

Implementar confirmação ao sair do editor quando existirem alterações não salvas.

### Comportamento esperado

Apresentar diálogo Material 3 com:

**Descartar alterações?**

Mensagem:

As alterações realizadas neste anúncio ainda não foram salvas.

Ações:

- Continuar editando.
- Descartar alterações.

Não apresentar confirmação quando não houver alterações pendentes.

Considerar botão Voltar do sistema e navegação pela barra superior.

---

## P-13 — Preservação do rascunho

**Prioridade: média.**

Problema:

O rascunho e a etapa atual não são adequadamente preservados durante recriações da tela.

### Correção esperada

- Utilizar `SavedStateHandle` ou mecanismo equivalente compatível com a arquitetura.
- Preservar a etapa atual.
- Preservar os campos preenchidos.
- Preservar os exemplares selecionados.
- Preservar a fotografia selecionada.
- Preservar modelo e formato.
- Preservar as informações comerciais.

Evitar armazenar bitmaps ou objetos excessivamente grandes no estado salvo.

Validar rotação, recriação da Activity e restauração de estado.

---

## P-14 — Preferência pickupPhrase

**Prioridade: média.**

Corrigir a ausência de persistência da propriedade `pickupPhrase` em `ads.preferences`.

### Comportamento esperado

- Salvar a informação corretamente.
- Recuperar a preferência ao reabrir o editor.
- Respeitar valores existentes.
- Tratar instalações anteriores sem essa preferência.
- Não provocar perda de dados.

Adicionar testes de persistência e recuperação.

---

# ETAPA 3 — Refinamentos visuais complementares

## 3.1 — Distribuição de espaço

Revisar os anúncios com:

- Fotografia horizontal.
- Informações comerciais mínimas.
- Formato vertical 1080×1920.

Reduzir espaços vazios excessivos sem deformar a fotografia ou comprometer a composição.

Não prejudicar as artes que já apresentam distribuição adequada.

## 3.2 — Avisos e mensagens

Padronizar os avisos do editor conforme Material 3.

Revisar:

- Avisos de indisponibilidade.
- Erros de validação.
- Mensagens informativas.
- Estado WITHDRAWN.
- Contraste no tema claro e escuro.

Avaliar a ausência da ação Reativar no estado WITHDRAWN conforme os requisitos existentes.

Não criar novas funcionalidades fora do escopo sem autorização.

---

# ETAPA 4 — Restrições de implementação

## 4.1 — Preservação da arquitetura

Não realizar refatoração geral do módulo.

Priorizar alterações pontuais e reutilização dos componentes existentes.

Não alterar desnecessariamente:

- Arquitetura do aplicativo.
- Banco de dados.
- Regras de negócio.
- Navegação principal.
- Identidade visual.
- Dependências.
- Configurações de distribuição.

## 4.2 — Preservação dos dados

Não modificar os dados reais do acervo durante os testes.

Utilizar exclusivamente massa fictícia e ambiente de teste isolado.

Garantir integridade das tabelas relacionadas a:

- Exemplar.
- Duplicate offer.
- Negotiation.
- Photo.

## 4.3 — Funcionalidades que devem permanecer intactas

- Os quatro modelos de anúncios.
- Geração individual.
- Geração em lote.
- Exportação JPEG.
- Resolução 1080×1920.
- Resolução 1080×1080.
- Remoção de metadados EXIF.
- Salvamento na galeria.
- Android Sharesheet.
- Cancelamento de compartilhamento.
- Regras comerciais existentes.
- Privacidade dos dados.
- Desempenho da geração.

Não incluir informações proibidas nas artes.

---

# ETAPA 5 — Testes automatizados

Executar os testes dos módulos afetados e a suíte de regressão.

Validar, no mínimo:

- `:core:domain:test`
- `:core:data:testDebugUnitTest`
- `:app:testDebugUnitTest`
- `:app:installDebug`

Criar testes de regressão para os problemas corrigidos sempre que tecnicamente viável.

Registrar separadamente as falhas preexistentes do `HelpContextualCoverageTest`.

Não alterar testes de outros módulos apenas para obter resultado verde.

Se alguma falha nova surgir, investigar sua relação com as alterações realizadas.

---

# ETAPA 6 — Validação visual obrigatória

A aprovação não poderá ser baseada exclusivamente em testes unitários ou compilação.

Utilizar o emulador `diecast_test`, Android 16 / API 36.

## 6.1 — Gerar novamente as 45 artes

Reutilizar a matriz da segunda auditoria.

Gerar imagens JPEG reais, contemplando:

- Todos os modelos.
- Ambos os formatos.
- Diferentes quantidades de exemplares.
- Lotes com 6, 7 e 8 itens.
- Diferentes condições comerciais.
- Valores monetários extensos.
- Textos promocionais longos.
- Fotografias com diferentes proporções.
- Fotografias ausentes.
- Informações comerciais mínimas e completas.

## 6.2 — Comparação antes e depois

Comparar especialmente as artes que apresentaram problemas P-01, P-02 e P-03.

Salvar as novas evidências em:

`build/ads-correcoes-3/`

Organizar em:

- `generated-ads/`
- `screenshots/`
- `comparativos/`
- `logs/`
- `database-diffs/`

Não sobrescrever as evidências da segunda auditoria.

## 6.3 — Inspeção visual efetiva

Abrir e inspecionar as imagens geradas.

Verificar:

- Fotografias visíveis.
- Ausência de sobreposição.
- Ausência de cortes indevidos.
- Legibilidade dos preços.
- Legibilidade dos nomes.
- Distribuição equilibrada.
- Contraste.
- Espaçamento.
- Aproveitamento da área.
- Consistência entre os modelos.

Não considerar uma imagem aprovada apenas porque foi gerada corretamente.

---

# ETAPA 7 — Validação funcional no emulador

Executar os fluxos completos:

1. Criar anúncio individual.
2. Selecionar diferentes fotografias.
3. Alterar informações comerciais.
4. Avançar e retornar entre etapas.
5. Sair com alterações pendentes.
6. Descartar alterações.
7. Continuar editando.
8. Recriar a tela.
9. Recuperar o rascunho.
10. Criar anúncio em lote.
11. Alterar exemplares selecionados.
12. Validar sugestões promocionais.
13. Validar fotografias ausentes.
14. Visualizar em Meus anúncios.
15. Salvar na galeria.
16. Compartilhar.
17. Cancelar compartilhamento.
18. Verificar persistência de pickupPhrase.

Validar os temas claro e escuro.

Testar também a classe de janela Média, entre 600 e 839 dp, se o ambiente permitir.

Registrar explicitamente qualquer limitação que impeça um teste.

---

# ETAPA 8 — Integridade e desempenho

Executar novamente a comparação do banco de dados antes e depois dos testes.

Confirmar:

- Ausência de alterações indevidas no acervo.
- Ausência de perda de fotografias.
- Ausência de alterações indevidas em negociações.
- Ausência de exposição de dados proibidos.
- Ausência de metadados EXIF nas imagens exportadas.
- Ausência de regressões relevantes de desempenho.

Comparar os tempos de geração com os resultados da segunda auditoria.

---

# ETAPA 9 — Documentação

Atualizar a documentação da SPEC 038 conforme as alterações efetivamente realizadas.

Manter alinhados:

- Especificação.
- Plano de implementação.
- Tarefas.
- Manual do usuário.
- Documentação técnica.
- Matriz de cobertura.
- Relatório de correções.

Não marcar uma tarefa como concluída sem evidência de validação.

Criar o relatório:

`docs/correcoes-gerador-anuncios-2026-12-26.md`

---

# ETAPA 10 — Relatório final obrigatório

Apresentar:

## 10.1 — Resumo executivo

- Correções implementadas.
- Correções pendentes.
- Problemas encontrados durante a implementação.
- Situação geral do módulo.

## 10.2 — Matriz de correções

Para cada problema P-01 a P-14, informar:

- Identificador.
- Prioridade.
- Arquivos alterados.
- Solução aplicada.
- Testes realizados.
- Evidências.
- Resultado: aprovado, parcial, reprovado ou bloqueado.

## 10.3 — Resultados dos testes

Informar:

- Quantidade de testes executados.
- Quantidade de aprovados.
- Quantidade de reprovados.
- Falhas preexistentes.
- Novas falhas, se houver.

## 10.4 — Evidências visuais

Informar os caminhos das artes e capturas de tela.

Destacar as comparações antes e depois dos problemas críticos.

## 10.5 — Integridade dos dados

Apresentar o resultado da comparação do banco de dados.

## 10.6 — Recomendação de liberação

Classificar o resultado como:

- APROVADO.
- APROVADO COM RESSALVAS.
- REPROVADO.

Não recomendar liberação se permanecerem problemas críticos ou altos.

---

# 11. Regras finais

- Não realizar commit.
- Não realizar push.
- Não realizar merge.
- Não criar outra branch.
- Não modificar funcionalidades fora do escopo.
- Não corrigir silenciosamente problemas de outros módulos.
- Não apagar evidências anteriores.
- Não utilizar dados reais para testes.
- Não declarar testes aprovados sem execução.
- Não declarar validação visual sem inspeção das artes.
- Não modificar requisitos aprovados sem autorização.

Caso seja identificada a necessidade de mudança arquitetural, alteração de banco de dados ou ampliação significativa do escopo, interromper essa parte e solicitar aprovação.

Ao concluir, apresentar o relatório completo e aguardar minha autorização para a terceira auditoria independente.

**A implementação das correções está autorizada. A liberação da versão ainda não está autorizada.**
