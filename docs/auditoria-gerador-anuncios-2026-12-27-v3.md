# Terceira Auditoria Independente — Gerador de Anúncios Visuais (spec 038)

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais`
- **HEAD:** `f0ffbe7` (working tree com alterações não commitadas preservadas)
- **Modo:** testes, inspeção visual e documentação. Nenhuma correção aplicada.
- **Relatórios de referência:** [auditoria-gerador-anuncios-2026-12-26-v2.md](auditoria-gerador-anuncios-2026-12-26-v2.md) e [correcoes-gerador-anuncios-2026-12-26.md](correcoes-gerador-anuncios-2026-12-26.md).
- **Ambiente:** emulador `diecast_test` (Android 16 / API 36, `1080×2340`, 440 dpi), pacote `br.com.diecastcollector.debug`, massa fictícia da segunda auditoria (21 exemplares, 19 fotos). AVD API 26 não iniciado.
- **Evidências:** `build/ads-audit-3/` — `generated-ads/`, `screenshots/`, `comparativos/`, `logs/`, `database-diffs/`, `performance/`, `matriz-cobertura/`, `gallery-pulled/`, `tools/`.

---

## 1. Resumo executivo

- **Situação geral:** os problemas críticos e altos da segunda auditoria estão resolvidos e foram reproduzidos de forma independente em artes reais e no aplicativo. Não há regressão nos fluxos testados.
- **Resolvidos:** P-01 a P-14 (P-04, P-13 e P-14 agora com validação completa no aparelho), além de P-16, P-17 e P-22 (alterações já no working tree).
- **Parcialmente resolvidos:** P-20 (documentação desatualizada).
- **Corrigido depois da auditoria:** **P-23** — foto retrato no individual quadrado agora ocupa uma coluna lateral grande, com preço e dados à direita (seção 13).
- **Confirmado conforme a spec:** **P-18** — FR-042 exige explicar e oferecer reativar; a lista oferece **Reativar** (testado) e o card do editor segue o contrato de UI (aviso sem ação). Registrada a ressalva documental P-26 (seção 12).
- **Confirmado e corrigido (era parcial):** **P-15** — o diálogo de lote não tinha rolagem; com fonte 200% ou janela 800×1400, itens ficavam cortados. Rolagem adicionada e validada (seção 11).
- **Corrigido depois da auditoria:** P-21 (expectativas de `HelpContextualCoverageTest` desatualizadas; ver seção 10).
- **Novos problemas:**
  - **P-23** (média, visual): no anúncio individual quadrado com foto 9:16 e muita informação, a foto fica pequena.
  - **P-24** (média, testes): resíduo não versionado `app/src/androidTest/kotlin/br/com/minhasfinancas/visual/VisualCaptureTest.kt` impedia compilar `:app:assembleDebugAndroidTest`. **Corrigido em 2026-12-27** (seção 9).
  - **P-25** (baixa, documentação — novo, aberto): o manual tem dois capítulos numerados 39 («Diagnóstico e suporte» e «Vitrine»); «Anúncios» é o 40. Numeração não foi alterada sem aprovação.
- **P-13:** testado com morte real de processo (`am kill`) e restauração pela tarefa recente: etapa 3, preço R$ 680,00, «Preço negociável», exemplar e foto foram recuperados.
- **Limitações:** WhatsApp, API 26–28, TalkBack ativo, modo avião, falha de I/O, 100+ exemplares e envio real pelo Sharesheet não executados (motivos na seção 12.3).
- **Recomendação:** **APROVADO COM RESSALVAS** — nenhum problema crítico/alto permanece; as ressalvas são de prioridade média/baixa e os itens bloqueados não impedem a liberação com a validação descrita.

---

## 2. Matriz dos 22 problemas (+2 novos)

| ID | Prioridade | Situação anterior | Resultado atual | Evidência | Impede liberação? |
|---|---|---|---|---|---|
| P-01 | Crítica | Fotos escondidas atrás dos chips no Lote quadrado 6–8 | **APROVADO** — legenda em faixa abaixo da foto; fotos visíveis em 2–8 itens | `generated-ads/ads_audit3_out/batch_6_*`, `batch_7_*`, `batch_8_*`; `comparativos/` | Não |
| P-02 | Alta | Preço sobrepunha «Preço negociável/fixo» | **APROVADO** — R$ 9,90; 120,00; 680,00; 1.250,00; 10.000,00; 1.000.000,00; «a partir de» sem sobreposição | `preco_*_batch_*`, `a_partir_12000_*` | Não |
| P-03 | Alta | Chips cobriam fotos no Lote vertical 6–8 | **APROVADO** — nomes abaixo da foto, foto inteira visível | `batch_6_ext_vertical`, `batch_8_max_vertical` | Não |
| P-04 | Alta | Chip/miniatura travados em «Principal» | **APROVADO** — chip, miniatura, prévia e JPEG exportado seguem Foto 2/Foto 3; seleção persiste ao navegar | `screenshots/10`–`14`, `35`; `gallery-pulled/anuncio-04ea7dda.jpg` | Não |
| P-05 | Média | `COD-INT` no formulário e no diálogo de lote | **APROVADO** — sem código interno nos dois pontos; banco intacto | `screenshots/26`; etapa 1 do editor | Não |
| P-06 | Média | Sugestões usavam exemplar externo ao lote | **APROVADO** — lote só venda não sugere troca | `screenshots/27` | Não |
| P-07 | Média | Foto ausente no disco sem aviso | **APROVADO** — aviso tonal antes de gerar, nomeando o exemplar | `screenshots/25` | Não |
| P-08 | Média | Promo de até 80 caracteres truncada em 1 linha | **APROVADO** — 80 caracteres em 2 linhas, sem perda | `extenso_alto_*`, `batch_6_ext_*` | Não |
| P-09 | Média | Rolagem compartilhada entre etapas | **APROVADO** — Etapa 4 abre no topo com modelo e formato | `screenshots/04`, `38` | Não |
| P-10 | Média | Snackbar cobria botões; sem erros inline | **APROVADO** — erros em `Card` tonal acima dos campos; snackbar de validação suprimido | `screenshots/16` | Não |
| P-11 | Média | Prévia 9:16 inflava o card | **APROVADO** — miniatura ≤ 180 dp; arte completa no visualizador | `screenshots/28`, `29` | Não |
| P-12 | Média | Sem confirmação ao sair com alterações | **APROVADO** — diálogo no Voltar do sistema e da barra; sem diálogo após salvar ou sem alterações | `screenshots/15`, `18` | Não |
| P-13 | Média | Rascunho só em memória | **APROVADO** — `SavedStateHandle`; recuperou etapa 3, preço, modalidade, exemplar e foto após morte de processo | `screenshots/20`–`23` | Não |
| P-14 | Média | `pickupPhrase` não persistido | **APROVADO** — JSON contém `AGREED_LOCATION`; frase reaplicada ao reabrir | `database-diffs/preferences_after.json`, `screenshots/24` | Não |
| P-15 | Baixa | Diálogo de lote sem rolagem | **APROVADO** — defeito confirmado e corrigido; fonte 200% e janela 800×1400 rolam até o último item, com botões visíveis | `screenshots/43`–`49`; `logs/p15-build.log` | Não |
| P-16 | Baixa | Marca duplicada no rodapé | **APROVADO** — marca só no cabeçalho quando não há promo | todas as artes sem promo | Não |
| P-17 | Baixa | «e mais 2 exemplares» impreciso | **APROVADO** — «e mais 2 itens (4 exemplares)» | `batch_8_max_vertical` | Não |
| P-18 | Baixa | Avisos soltos; card `WITHDRAWN` sem ação | **APROVADO** — avisos em `Card` tonal; editor mostra o card do contrato e bloqueia compartilhar; a lista oferece **Reativar**, que funciona | `screenshots/16`, `25`, `36`, `51` | Não |
| P-19 | Baixa | Ícones da barra de status brancos no tema claro | **APROVADO (não reproduzido)** — ícones escuros e legíveis nas capturas desta rodada | `screenshots/29`, `31`, `36` | Não |
| P-20 | Baixa | Divergências manual/contrato | **PARCIAL** — manual ainda descreve «miniatura na lista» e o atalho «Anúncios» | `docs/manual/MANUAL_USUARIO_COMPLETO.md:4157` | Não |
| P-21 | Baixa | 2 falhas de `HelpContextualCoverageTest` | **APROVADO** — expectativas estavam desatualizadas (33→35 telas, 42→45 rotas, 9→10 coberturas); capítulos 39 e 40 têm conteúdo real; suíte 440/440 | `logs/help-tests-pos-correcao.log`, `logs/app-unit-tests-pos-p21.log` | Não |
| P-22 | Baixa | Grade 3×2 com 4 itens | **APROVADO** — grade 2×2 equilibrada | `batch_4_unit_square` | Não |
| **P-23** | **Média (novo)** | — | **APROVADO** — foto retrato no individual quadrado vai para uma coluna à esquerda (~390×740 px); preço e dados ficam à direita | `generated-ads/ads_audit3_fix/extenso_alto_*_square.jpg`, `screenshots/54` | Não |
| **P-24** | **Média (novo)** | — | **APROVADO** — resíduo movido para `docs/arquivos-isolados/`; `:app:assembleDebugAndroidTest` compila e gera o APK de teste | `logs/app-androidtest-assemble-pos-correcao.log` | Não |
| **P-25** | **Baixa (novo)** | — | **ABERTO** — capítulo 39 duplicado no manual («Diagnóstico e suporte» e «Vitrine»); TOC sem «Anúncios» foi corrigido | `docs/manual/MANUAL_USUARIO_COMPLETO.md:2879,4031` | Não |
| **P-26** | **Baixa (novo)** | — | **ABERTO (documental)** — o contrato de UI cita diálogo com **Reativar** ao tentar compartilhar um anúncio retirado, mas o próprio contrato substitui o botão por um aviso; não existe botão para acionar o diálogo | `specs/038-.../contracts/ui-contract.md:45,58`; `spec.md:111` | Não |

### Classificação da ressalva do anúncio individual quadrado (P-23)

- **Não é limitação aceitável:** a fotografia deixa de ser o elemento principal, contrariando o contrato `ad-format.md`.
- **Não é prioridade alta:** a imagem é exibida inteira, sem corte, distorção ou sobreposição; o anúncio é legível e exportável.
- **Classificação: problema visual de prioridade média**, não impeditivo. Ocorre só em quadrado com foto 9:16 e informação comercial completa; não afeta o modelo Lote nem o formato vertical. **Corrigido em 2026-12-27 (seção 13).**

---

## 3. Cobertura

| Métrica | Quantidade | Percentual |
|---|---:|---:|
| Cenários identificados | 69 | 100% |
| Executados (aprovado + parcial + reprovado) | 58 | 84,1% |
| Aprovados | 58 | 84,1% |
| Parciais | 0 | 0% |
| Reprovados | 0 | 0% |
| Bloqueados | 2 | 3,0% |
| Não executados | 9 | 13,4% |

Detalhe por cenário: `build/ads-audit-3/matriz-cobertura/matriz.md`. Cobertura executada não é taxa de aprovação: 58 de 58 executados foram aprovados (100%), mas 11 cenários não foram executados ou ficaram bloqueados. Depois das correções de P-24, P-21, P-15, P-18 (sem mudança de código) e P-23, o build instrumentado compila, a suíte do app passa, o diálogo de lote rola e a foto ganha destaque no quadrado.

---

## 4. Resultados técnicos

### 4.1 Build e testes

- `:app:installDebug`: **OK**.
- `:core:domain:test`: **286/286**.
- `:core:data:testDebugUnitTest`: **518/518**.
- `:app:testDebugUnitTest`: **440/440** (0 falhas, 0 ignorados). Antes da correção de P-21 eram 438/440.
- `:app:assembleDebugAndroidTest`: **OK** após a correção de P-24; APK de teste gerado em 02:19.
- Teste instrumentado do gerador (core:data): **OK**, 65 artes reais.

### 4.2 Inspeção visual

- 65 JPEGs inspecionados: 34 verticais (1080×1920) e 31 quadrados (1080×1080), todos sem EXIF.
- P-01/P-03: fotos integralmente visíveis em lotes de 2 a 8 itens, nos dois formatos.
- P-02: nenhum valor tocou os rótulos, inclusive R$ 1.000.000,00 e «a partir de R$ 120,00».
- P-08: texto de 80 caracteres completo em duas linhas.
- V-14/P-23: foto pequena no quadrado com 9:16 e informação extensa (ver seção 2).

### 4.3 Integridade e privacidade

- `exemplar`, `duplicate_offer` e `negotiation`: **inalterados** em relação ao estado final da auditoria v2.
- `photo`: **19 registros**, sem perda.
- `advertisement`: 4 registros de teste (3 anteriores + 1 criado nesta auditoria).
- Nenhuma arte exibiu código interno, série, nota privada, aquisição, avaliação, frete ou endereço.
- JPEG da galeria (`anuncio-04ea7dda.jpg`): 1080×1920, sem EXIF.

### 4.4 Desempenho (ART/API 36, 65 artes)

| Métrica | Valor |
|---|---:|
| Tempo total | 2.747,6 ms |
| Média por arte | 42,3 ms |
| Mínimo | 17,2 ms |
| Máximo | 81,4 ms |

Comparação: v2 = 45 artes/1.677 ms; correções = 64 artes/2.176 ms. Sem regressão relevante; máximo continua abaixo de 1 s (SC-004).

### 4.5 Responsividade e acessibilidade

- Retrato, paisagem, compacta, média (720 dp), expandida (1080 dp), tema claro/escuro e fonte 200% sem sobreposição ou corte de rótulos.
- Alvos de toque medidos: 132 px = 48 dp em 440 dpi.
- Descrições semânticas presentes (Voltar, Mais ações, Fechar, prévia).
- TalkBack presente no emulador, mas não ativado; leitura e ordem de foco não verificadas.

---

## 5. Evidências visuais

- **Artes (65):** `build/ads-audit-3/generated-ads/ads_audit3_out/` + `manifest.txt`.
- **Capturas (45):** `build/ads-audit-3/screenshots/` (P-04, P-05, P-06, P-07, P-09, P-10, P-11, P-12, P-13, P-14, P-15, P-18, P-23, responsividade, Sharesheet).
- **Comparativos antes/depois (8 pares):** `build/ads-audit-3/comparativos/{antes,depois}/` — `batch_6_ext_square`, `batch_8_max_square`, `batch_6_ext_vertical`, `batch_8_max_vertical`, `batch_2_semfoto_square`, `batch_4_unit_square`, `extenso_alto_promo_square`, `extenso_alto_sport_vertical`.
- **JPEG exportado:** `build/ads-audit-3/gallery-pulled/anuncio-04ea7dda.jpg`.
- **Diffs do banco:** `build/ads-audit-3/database-diffs/`.
- **Desempenho:** `build/ads-audit-3/performance/render-summary.json`.
- **Logs:** `build/ads-audit-3/logs/`.
- **Gerador usado (temporário, removido do repositório):** `build/ads-audit-3/tools/Audit3MatrixGeneratorAndroidTest.kt`.

---

## 6. Auditoria do working tree

Alterações não commitadas preservadas, separadas por origem:

- **Correções P-01..P-14:** `AdsImageWriter.kt`, `AdsStyle.kt` (contraste do SPORT), `AdEditorScreen.kt`, `AdEditorViewModel.kt`, `AdsListScreen.kt`, `DuplicatesScreen.kt`, `AdvertisementModels.kt`, `AdvertisementRules.kt`, `AdvertisementRepositoryImpl.kt`, `strings.xml`, testes correspondentes, `plan.md` e `tasks.md`.
- **P-16/P-17 (pré-existentes):** trechos no `AdsImageWriter.kt` (marca única e «N itens (M exemplares)»).
- **Documentação:** `docs/correcoes-gerador-anuncios-2026-12-26.md`, relatórios anteriores e este relatório.
- **Resíduos de teste:** `docs/arquivos-isolados/minhasfinancas/visual/VisualCaptureTest.kt` (P-24, preservado fora do source set) e `tools/seed_ads.py` (massa fictícia, fora do código de produção).
- **Fora do escopo:** `docs/colecao-backup-20261223-121140.zip` (arquivo de backup já existente).

Nenhuma alteração indevida, duplicação de código ou resíduo do gerador desta auditoria ficou no working tree. O gerador temporário foi removido e arquivado em `build/ads-audit-3/tools/`.

---

## 7. Limitações

- WhatsApp não instalado; envio real pelo Sharesheet sem destino configurado.
- AVD API 26–28 não iniciado; permissão de armazenamento antiga não testada.
- TalkBack não ativado; acessibilidade validada só por semântica, alvos de toque e testes automatizados.
- Modo avião, falha de I/O, 100+ exemplares, interrupção de geração e alteração concorrente não executados.
- Tempo de prévia/exportação pela interface não medido; só o renderizador foi cronometrado.
- Duas artes do gerador (`batch_2_min`, `batch_4_unit`) foram criadas sem preço; são conteúdo inválido para o app (a validação impede) e servem só para testar grade. Não são defeito do produto.

---

## 8. Recomendação final

**APROVADO COM RESSALVAS.**

- Nenhum problema crítico ou alto permanece entre P-01 e P-14.
- Ressalvas não impeditivas, todas documentais: **P-20** (manual desatualizado), **P-25** (capítulo 39 duplicado no manual) e **P-26** (contrato cita diálogo sem gatilho). P-23, P-24, P-21 e P-15 foram corrigidos depois da auditoria.

---

## 9. Correção de P-24 (2026-12-27, autorizada)

- **Causa:** `app/src/androidTest/kotlin/br/com/minhasfinancas/visual/VisualCaptureTest.kt` é um teste do aplicativo «Minhas Finanças» (`package br.com.minhasfinancas.visual`), sem versão no Git, colocado por engano no source set deste projeto. O compilador não encontrava `br.com.minhasfinancas.MainActivity` nem `onRoot`.
- **Ação:** o arquivo foi movido, sem mudança de conteúdo, para `docs/arquivos-isolados/minhasfinancas/visual/VisualCaptureTest.kt`. O diretório vazio foi removido. Nada do trabalho alheio foi apagado.
- **Registro:** `docs/arquivos-isolados/README.md` explica a origem, o motivo e como devolver o teste ao projeto de origem.
- **Verificação:** `JAVA_HOME=.tools/jdk-17 ./gradlew :app:assembleDebugAndroidTest --no-daemon` terminou com código 0 e gerou `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk`. Log: `build/ads-audit-3/logs/app-androidtest-assemble-pos-correcao.log`.
- A liberação da versão depende da autorização do responsável. Nenhuma correção adicional foi aplicada nesta auditoria.

---

## 10. Correção de P-21 (2026-12-27, autorizada)

- **Diagnóstico:** as 2 falhas eram expectativas desatualizadas, não falta de ajuda.
  - `cada rota resolve para o capitulo declarado no manifest`: esperava 42 rotas e encontrou 45.
  - `metadados de tela e cobertura nao mudaram nem tem segunda associacao`: esperava 33 telas e encontrou 35 (cobriram-se 10 rotas).
- **Origem da diferença:** a spec 036 adicionou a tela `showcase` (capítulo «Vitrine») e a spec 038 adicionou a tela `ads` e a cobertura `ads/edit` (capítulo 40 «Anúncios»). As rotas existem em `AppNavHost` (`Destination.Showcase`, `Destination.Ads`, `Destination.AdEditor`) e os capítulos têm texto e metadados `<!-- help tela: ... cobre: ... -->` no manual.
- **Alteração no teste:** números atualizados para 35 telas, 10 coberturas e 45 rotas, com comentários explicando a composição. Foi adicionada uma verificação por rota: o capítulo associado precisa ter `blocks > 0` (conteúdo real), para que os números não passem com capítulos vazios.
- **Manual:** o sumário não listava o capítulo 40; foi incluída a linha `40. [Anúncios](#40-anuncios)` em `docs/manual/MANUAL_USUARIO_COMPLETO.md`.
- **Observação (P-25, aberta):** o manual tem dois capítulos numerados 39 — «39. Diagnóstico e suporte» (linha 2879) e «39. Vitrine» (linha 4031). A numeração não foi alterada. Recomenda-se renumerar Vitrine para 40 e Anúncios para 41, com atualização do sumário e das referências cruzadas, após aprovação.
- **Verificação:** testes de ajuda (15 classes) e `:app:testDebugUnitTest` completo: **440/440**, 0 falhas, 0 ignorados. Logs: `build/ads-audit-3/logs/help-tests-pos-correcao.log` e `build/ads-audit-3/logs/app-unit-tests-pos-p21.log`.

---

## 11. Confirmação de P-15 (2026-12-27, autorizada)

O diálogo «Escolha os exemplares do lote» (Duplicados → Anúncio em lote) foi aberto com os 8 exemplares disponíveis em três configurações:

| Configuração | Itens visíveis | Botões | Rolagem | Resultado |
|---|---|---|---|---|
| 1080×2340, 440 dpi, fonte 100% | 8 de 8 | visíveis | não precisa | OK |
| 1080×2340, fonte 200% | 6 de 8 | visíveis | gesto não move a lista | **REPROVADO** |
| 800×1400, 440 dpi, fonte 100% | 5 de 8 | visíveis | gesto não move a lista | **REPROVADO** |

- **Causa:** `DuplicatesScreen.kt` usa `Column` no slot `text` do `AlertDialog`, sem `verticalScroll`. O slot limita a altura e corta o conteúdo excedente.
- **Prova:** o dump de acessibilidade não tem nenhum nó `scrollable="true"`. Após o gesto de arrastar, a posição do primeiro item não mudou e os itens cortados continuam ausentes (`Kombi` não aparece no dump).
- **Impacto:** em fonte ampliada ou janela pequena, o usuário não consegue selecionar todos os exemplares. Os exemplares cortados não têm alternativa de seleção nesse diálogo.
- **Classificação antes da correção:** PARCIAL → **REPROVADO**, prioridade baixa.
- **Correção aplicada (autorizada em 2026-12-27):** `Modifier.verticalScroll(rememberScrollState())` na `Column` do slot `text` do `AlertDialog`, em `DuplicatesScreen.kt`. Nenhum outro comportamento mudou.
- **Validação após a correção:**

| Configuração | Antes | Depois |
|---|---|---|
| 1080×2340, fonte 200% | 6 de 8 itens; sem rolagem | 8 de 8 alcançáveis; rolagem presente; botões visíveis |
| 800×1400, fonte 100% | 5 de 8 itens; sem rolagem | 8 de 8 alcançáveis; rolagem presente; botões visíveis |

  Também selecionei dois exemplares após rolar e o botão «Gerar anúncio do lote» ficou habilitado. Nenhum anúncio foi criado.
- **Regressão:** `:app:testDebugUnitTest` **440/440**, 0 falhas (`logs/app-unit-tests-pos-p15.log`). Build: `logs/p15-build.log`.
- **Evidências:** falha em `screenshots/41`–`45`; correção em `46_p15_corrigido_fonte200_topo.png`, `47_p15_corrigido_fonte200_rolado.png`, `48_p15_corrigido_janela800_topo.png`, `49_p15_corrigido_janela800_rolado.png`.
- **Restauração:** tamanho 1080×2340, densidade 440 e fonte 100% confirmados no fim do teste.

---

## 12. Verificação de P-18 (2026-12-27, autorizada)

**Pergunta:** a spec exige a ação **Reativar** no card do editor?

- **FR-042:** «Um anúncio Retirado MUST NOT ser compartilhado diretamente; o app MUST explicar e oferecer reativar.» A exigência é do aplicativo, não de uma tela específica.
- **Contrato de UI, item 40:** no cartão da lista, as ações de um anúncio Retirado são **Reativar** e **Editar**.
- **Contrato de UI, item 58:** no editor, o botão **Compartilhar** é substituído por um aviso (`Card` com `errorContainer`, ícone `Warning`, padding 12 dp, texto em `onErrorContainer`). O contrato não pede botão nesse card.
- **Conclusão:** a spec **não** exige Reativar dentro do card do editor. A oferta de reativação existe na lista, e o editor apenas explica o bloqueio. Não houve mudança de código.

**Comportamento conferido no emulador**

- Na lista, o cartão Retirado não tem menu ⋮ (sem **Compartilhar**), e mostra **Reativar** e **Editar**.
- Toquei em **Reativar**: o anúncio voltou para Disponível. Depois usei o menu ⋮ → **Retirar** para restaurar o estado anterior.
- No editor, o card de aviso aparece no lugar de **Compartilhar** e o ViewModel bloqueia `onShare`.

**Ressalva registrada (P-26, documental, baixa):** o contrato de UI (item 45) e o cenário de aceitação US4 #4 falam em diálogo com **Reativar** «ao tentar compartilhar» um anúncio retirado, mas o item 58 remove o controle de compartilhar. Sem botão, o diálogo não tem como ser acionado. O texto do contrato e do cenário precisa ser ajustado (por exemplo: «a lista oferece Reativar; o editor explica o bloqueio»). Nenhum código foi alterado por causa disso.
- **Evidência:** `screenshots/36` (lista Retirado sem menu e com Reativar) e `51_p18_reativado.png`.

---

## 13. Correção de P-23 (2026-12-27, autorizada)

- **Causa:** no individual quadrado, a foto ocupava a largura toda do painel. Com foto retrato (9:16), o ajuste por altura deixava a imagem pequena (~180×320 px) e sobrava área escura à esquerda e à direita.
- **Correção:** `AdsImageWriter` agora detecta foto retrato (`altura > 1,15 × largura`) em anúncio individual quadrado e usa duas colunas: foto à esquerda, preço e blocos comerciais à direita. A foto cresce até a altura disponível. Se o conteúdo não couber nos tamanhos mínimos, o código volta ao layout empilhado.
- **Tamanho resultante:** foto com cerca de 390×740 px na arte de 1080×1080, sem corte e sem esticar.
- **Validação:** matriz de 65 artes regerada no emulador (`generated-ads/ads_audit3_fix/`). Os três cenários «extenso_alto» quadrados mostram a foto em destaque, preço e dados legíveis, sem sobreposição. Lote quadrado e fotos 1:1/panorâmicas ficaram iguais.
- **Prévia no app:** editor do anúncio Nissan, foto «Foto 3» (900×1200), formato Quadrado: a prévia mostra o layout novo (`screenshots/54_p23_preview_foto3.png`). A edição foi descartada; o banco não mudou (19 fotos; anúncios preservados).
- **Testes:** `:core:data:testDebugUnitTest --tests '*AdsImageWriterTest' --tests '*AdsContentMapperTest'` verde; `:app:assembleDebug` verde; APK instalado para a inspeção. Logs: `logs/p23-data-tests.log`, `logs/p23-app-build.log`, `logs/p23-androidtest-build.log`.
- **Evidências:** `screenshots/52`, `53`, `54`; artes em `generated-ads/ads_audit3_fix/` (comparar com `ads_audit3_out/`).
