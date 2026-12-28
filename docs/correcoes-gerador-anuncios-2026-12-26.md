# Correções do Gerador de Anúncios Visuais (spec 038) — pós-segunda auditoria

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais` (HEAD de referência `f0ffbe7`, sem commit/push/merge)
- **Relatório de origem:** [auditoria-gerador-anuncios-2026-12-26-v2.md](auditoria-gerador-anuncios-2026-12-26-v2.md)
- **Escopo autorizado:** P-01 a P-14 (e refinamentos 3.1/3.2). P-15 a P-22 não foram tratados, exceto P-16/P-17 que já estavam no working tree antes desta etapa.
- **Evidências:** `build/ads-correcoes-3/` (`generated-ads/`, `screenshots/`, `comparativos/`, `logs/`, `database-diffs/`, `gallery-pulled/`, `tools/`).
- **Ambiente:** emulador `diecast_test` (Android 16 / API 36, `1080×2340`, 440 dpi), pacote de teste `br.com.diecastcollector.debug` com a massa fictícia da segunda auditoria (19 exemplares, 21 registros de exemplar, 19 fotos).

---

## 1. Resumo executivo

- **Correções implementadas:** P-01 a P-12 e P-14. P-13 implementado com `SavedStateHandle` e teste unitário; a morte de processo no aparelho não foi simulada (só rotação).
- **Correções pendentes:** nenhuma das autorizadas. P-13 fica como **PARCIAL** apenas pela falta de simulação de morte de processo no emulador.
- **Problemas encontrados durante a implementação:**
  - O working tree já continha alterações parciais de P-01/P-02/P-08/P-14/P-16/P-17; elas foram preservadas e completadas.
  - O teste unitário `AdEditorViewModelTest` esperava Snackbar (`ad_error_step`) ao bloquear avanço; foi atualizado para o novo comportamento (erros inline), conforme P-10.
  - O gerador de matriz da auditoria anterior não estava mais no repositório; foi recriado (64 artes) e a fonte ficou em `build/ads-correcoes-3/tools/`.
- **Situação geral do módulo:** os bloqueadores visuais do modelo Lote e a seleção de foto do anúncio individual foram corrigidos e verificados em imagens reais e no emulador. Restam apenas itens de baixa prioridade fora do escopo autorizado (P-15, P-18 parcial, P-19, P-20, P-21, P-22) e a foto pequena no quadrado com muita informação (ressalva visual de baixa severidade).

---

## 2. Matriz de correções

| ID | Prioridade | Arquivos alterados | Solução aplicada | Testes / evidências | Resultado |
|---|---|---|---|---|---|
| **P-01** | Crítica | `core/data/.../ads/AdsImageWriter.kt` | Grade do lote com legenda em faixa **abaixo** da foto (nunca sobre ela), altura mínima de foto por cenário, grade 2×2 para 4 itens, compactação progressiva de textos no quadrado. | 64 artes reais; `batch_3/5/6/7/8_*`; `comparativos/antes` vs `depois` (`batch_6_ext_square`, `batch_8_max_square`). | **APROVADO** |
| **P-02** | Alta | `AdsImageWriter.kt` (`drawPriceBlock`) | Preço e rótulos com áreas separadas por `FontMetrics`; corpo do preço reduzido por largura **e** altura; rótulo de condição ancorado pela base. | Artes `preco_990`, `preco_12000`, `preco_68000`, `preco_125000`, `preco_1000000`, `a_partir_12000_*` (V e Q). | **APROVADO** |
| **P-03** | Alta | `AdsImageWriter.kt` (`drawPhotoGrid`, `drawPhotoLabelBar`) | Faixa de nome compacta (≤ 38 px vertical / ≤ 26 px quadrado) fora da área da foto; tipografia ajustada; contraste mantido. | `batch_6_ext_vertical`, `batch_7_vertical`, `batch_8_max_vertical`. | **APROVADO** |
| **P-04** | Alta | `AdEditorScreen.kt` | `ExemplarReadOnly` recebe `selectedPhotoId = draft.items.firstOrNull()?.photoId`. | `screenshots/01_p04_foto2_selecionada.png` (chip «Foto 2» ativo e miniatura trocada); arte salva usa a foto escolhida. | **APROVADO** |
| **P-05** | Média | `AdEditorScreen.kt`, `DuplicatesScreen.kt` | Código interno removido da seleção de exemplares e do diálogo de lote em Duplicados; banco intacto. | `screenshots/08_p05_dialogo_lote.png`; etapa 1 sem `COD-INT`. | **APROVADO** |
| **P-06** | Média | `AdvertisementRules.kt` (`suggestionsFor`), `AdEditorScreen.kt` | Sugestões derivadas só dos exemplares selecionados; modalidades misturadas tratadas. | Teste `sugestoes usam somente a disponibilidade dos itens selecionados`; `screenshots/09_p06_sugestoes_lote.png` (lote só venda sem «Aceito propostas de troca!»). | **APROVADO** |
| **P-07** | Média | `AdEditorScreen.kt` (`MissingPhotoNotice`) | Aviso tonal antes de gerar quando a foto cadastrada não existe no disco; identifica o exemplar; placeholder mantido; acervo não é alterado. | `screenshots/07_p07_foto_ausente.png` (Dodge Charger R/T). | **APROVADO** |
| **P-08** | Média | `AdsImageWriter.kt` (`drawFooter`) | Texto promocional quebra em até 2 linhas, reduzindo a fonte até 24–28 px, sem truncar 80 caracteres. | `extenso_alto_*` (V e Q), `batch_6_ext_*`, `emoji_unicode_promo_q`. | **APROVADO** |
| **P-09** | Média | `AdEditorScreen.kt` | `LaunchedEffect(state.step)` reposiciona a rolagem no topo a cada etapa. | `screenshots/04_p09_etapa4_topo.png` (Etapa 4 abre em «Etapa 4 de 4», modelo e formato). | **APROVADO** |
| **P-10** | Média | `AdEditorViewModel.kt`, `AdEditorScreen.kt`, `strings.xml` | Erros da etapa em `Card` tonal MD3 junto aos campos (`validationShown`/`stepErrors`); Snackbar suprimido para erro de validação; avisos soltos convertidos em `TonalMessage`. | `screenshots/02_p10_erros_inline_etapa2.png`; teste `avancar etapa exige campos obrigatorios` atualizado. | **APROVADO** |
| **P-11** | Média | `AdsListScreen.kt` | Miniatura do card limitada a 180 dp; arte completa só no visualizador em tela cheia (`ContentScale.Fit`). | `screenshots/05_p11_visualizador.png`, `06_p11_card_compacto.png`. | **APROVADO** |
| **P-12** | Média | `AdEditorScreen.kt`, `AdEditorViewModel.kt` (`dirty`), `strings.xml` | `BackHandler` + `AlertDialog` «Descartar alterações?» quando `dirty`; botão Voltar do sistema e barra superior; sem diálogo após salvar. | `screenshots/03_p12_confirmar_descarte.png`; teste `alteracoes marcadas como pendentes e limpas ao salvar`. | **APROVADO** |
| **P-13** | Média | `AdvertisementModels.kt` (`Serializable`), `AdEditorViewModel.kt` (`restore`/`persist`) | Rascunho e etapa gravados no `SavedStateHandle` (sem bitmaps); restauração recarrega exemplares/anúncio. | Teste `rascunho e etapa sobrevivem a recriacao da tela`; `screenshots/10_p13_rotacao.png` (rotação preserva etapa e valores). Morte de processo não simulada no aparelho. | **PARCIAL** |
| **P-14** | Média | `AdvertisementModels.kt`, `AdvertisementRepositoryImpl.kt`, `AdvertisementRules.kt`, `AdEditorViewModel.kt` | `pickupPhrase` incluído em `AdPreferences`, no JSON de `ads.preferences`, no `applyPreferences` e em `saveCurrentPreferences`. | JSON real no emulador contém `"pickupPhrase":"AGREED_LOCATION"`; testes de domínio, repositório e ViewModel. | **APROVADO** |

### Refinamentos complementares (Etapa 3)

- **3.1 Distribuição de espaço:** o excedente por vão foi limitado (110 px vertical / 70 px quadrado); o restante fica na área da foto ou é redistribuído; painel de «Sem foto» limitado a 620 px (vertical) / 400 px (quadrado). Evidências: `kombi_horiz_min_*_v`, `semfoto_curto_*`.
- **3.2 Avisos e mensagens:** avisos de erro/sem foto/lote mínimo padronizados em `Card` tonal MD3; `WITHDRAWN` mantém `errorContainer` sem ação «Reativar» (não autorizado criar funcionalidade). Tema escuro conferido em `screenshots/11_tema_escuro_etapa2.png`.
- **P-16/P-17 (já presentes no working tree):** marca única no rodapé quando não há promo; texto «e mais N itens (M exemplares)».

---

## 3. Resultados dos testes

Comando: `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --continue --no-daemon` (log em `build/ads-correcoes-3/logs/unit-tests.log`).

| Módulo | Testes | Aprovados | Reprovados | Observação |
|---|---:|---:|---:|---|
| `:core:domain:test` | 286 | 286 | 0 | +1 teste novo (P-06) e assert de P-14 |
| `:core:data:testDebugUnitTest` | 518 | 518 | 0 | assert de P-14 no teste de preferências |
| `:app:testDebugUnitTest` | 440 | 438 | 2 | 2 falhas **pré-existentes** de `HelpContextualCoverageTest` |
| **Total** | **1244** | **1242** | **2** | |

- **Falhas pré-existentes (não corrigidas):** `HelpContextualCoverageTest > metadados de tela e cobertura nao mudaram nem tem segunda associacao` e `HelpContextualCoverageTest > cada rota resolve para o capitulo declarado no manifest`.
- **Novas falhas:** 0.
- **Build/instalação:** `:app:installDebug` OK.
- **Testes instrumentados:** `Audit3MatrixGeneratorAndroidTest` (64 artes) OK no emulador API 36; APK de teste instalado manualmente para preservar a saída.

---

## 4. Evidências visuais

- **64 artes JPEG reais (1080×1920 e 1080×1080):** `build/ads-correcoes-3/generated-ads/ads_correcoes3_out/` + `manifest.txt`.
  - Desempenho: **2.176 s** para 64 artes (máx. **68,1 ms**), sem regressão frente à segunda auditoria (1,677 s / 45 artes, máx. 86,8 ms).
  - Cobertura: 4 modelos, 2 formatos, lotes de 2 a 8 itens, preços R$ 9,90 a R$ 1.000.000,00, «a partir de», promo de 80 caracteres, emojis/Unicode, fotos 9:16, 2:3, 16:9, 3:2, panorâmica, baixa resolução e ausência de foto.
- **Comparativos antes/depois:** `build/ads-correcoes-3/comparativos/{antes,depois}/` (8 pares, incluindo `batch_6_ext_square`, `batch_8_max_square`, `batch_6_ext_vertical`, `batch_8_max_vertical`, `batch_2_semfoto_square`, `extenso_alto_promo_square`, `semfoto_curto_premium_vertical`, `kombi_horiz_min_sport_v`).
- **Capturas de tela (11):** `build/ads-correcoes-3/screenshots/` (P-04, P-05, P-06, P-07, P-09, P-10, P-11, P-12, P-13, tema escuro).
- **JPEG salvo na galeria:** `build/ads-correcoes-3/gallery-pulled/anuncio-6640b171.jpg` — 1080×1920, sem EXIF (`getexif()` vazio).

### Inspeção visual — resumo

- **Lote quadrado 6/8 itens:** fotos visíveis, nomes em faixa abaixo, sem sobreposição (P-01/P-03 corrigidos).
- **Lote vertical 3/6/7 itens:** fotos inteiras, nomes legíveis abaixo; «e mais 1 item» correto.
- **Preços:** R$ 9,90; R$ 120,00; R$ 680,00; R$ 1.250,00; R$ 10.000,00; R$ 1.000.000,00 e «a partir de R$ 120,00» sem tocar os rótulos (P-02 corrigido).
- **Promo 80 caracteres:** duas linhas completas, sem «…» (P-08 corrigido).
- **Ressalva remanescente (baixa):** no quadrado individual com muita informação e foto 9:16, a foto fica pequena dentro do painel (já registrado como parcial em MV-04/MV-06; fora de P-01..P-14).

---

## 5. Integridade dos dados

Comparação das tabelas do banco de teste (`build/ads-correcoes-3/database-diffs/`) com o estado final da segunda auditoria:

| Tabela | Resultado |
|---|---|
| `exemplar` | **INALTERADA** (21 registros, mesmos status e `row_version`) |
| `duplicate_offer` | **INALTERADA** (20 registros) |
| `negotiation` | **INALTERADA** (1 registro) |
| `photo` | **INALTERADA** (19 registros; nenhuma foto removida) |
| `advertisement` | 3 anúncios (2 da auditoria anterior + 1 criado nesta rodada) |
| `app_setting` (`ads.preferences`) | atualizado com `pickupPhrase` (P-14) |

- Nenhum dado real foi usado; a massa é a fictícia da auditoria anterior.
- Nenhum JPEG gerado contém EXIF (o gerador grava JPEG sem metadados; amostra da galeria conferida).

---

## 6. Limitações desta validação

- **P-13:** morte de processo (process death) não foi simulada no aparelho; validada por teste unitário com o mesmo `SavedStateHandle` e por rotação real.
- **Classe de janela Média (600–839 dp):** não capturada nesta rodada (mesma limitação da auditoria anterior).
- **WhatsApp / API 26–28 / TalkBack / modo avião / falha de disco:** não executados (fora do escopo das correções; mesmas limitações da auditoria anterior).
- **P-15 a P-22:** não corrigidos por estarem fora do escopo autorizado (P-16/P-17 já estavam no working tree).

---

## 7. Recomendação de liberação

**APROVADO COM RESSALVAS.**

- Nenhum problema crítico ou alto permanece entre P-01 e P-14.
- Ressalvas: P-13 sem simulação de morte de processo no aparelho; itens de baixa prioridade P-15, P-18 (ação «Reativar» no card `WITHDRAWN`), P-19 (barra de status no tema claro), P-20 (divergências de documentação), P-21 (falhas pré-existentes de ajuda contextual) e P-22 (grade 4 itens — já corrigida no código do lote, sem regressão observada).
- A liberação da versão permanece condicionada à autorização do responsável e à terceira auditoria independente.
