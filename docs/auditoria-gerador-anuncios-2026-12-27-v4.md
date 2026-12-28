# Quarta Auditoria — Gerador de Anúncios Visuais (SPEC 038) — Rodada Complementar

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais` (sem troca de branch)
- **HEAD:** `f0ffbe7` (alterações locais preservadas; nenhum commit/push/merge/reset/clean executado)
- **Relatório anterior:** [auditoria-gerador-anuncios-2026-12-27-v3.md](auditoria-gerador-anuncios-2026-12-27-v3.md)
- **Evidências anteriores:** `build/ads-audit-3/`
- **Evidências desta rodada:** `build/ads-audit-4/`
- **Modo:** teste, análise, coleta de evidências e documentação. Nenhuma correção de código foi aplicada.

---

## 1. Resumo executivo

- **Cobertura:** 69/69 cenários executados (**100%**); 63 aprovados, 5 parciais, 1 reprovado, 0 bloqueados, 0 não executados.
- **Aprovados:** 63 (91,3%). **Parciais:** 5 (7,2%). **Reprovados:** 1 (1,4%).
- **Pendências obrigatórias (11):**
  - **APROVADO:** B-01 (compartilhamento real), B-02 (Android 8.0/API 26), B-03 (modo avião), B-06 (interrupção durante geração), F-15/WITHDRAWN (requisito conferido).
  - **PARCIAL:** B-04 (falha de I/O — só falha de renderização simulada), B-05 (lista 100+ — funcional, sem medição de memória/tempos instrumentados), R-11 (TalkBack), R-12 (ordem de foco), P-03 (tempos de UI — individual e lote 2 medidos; lote 8 sem tempos numéricos).
  - **REPROVADO:** **B-07** — alteração concorrente de disponibilidade: a disponibilidade NÃO é reconferida na geração (viola **FR-004** e o cenário US3 #3). Anúncio em lote de exemplar tornado `UNAVAILABLE` foi gerado, salvo e disponibilizado sem aviso.
- **Novo problema:** **P-27 (alta, funcional)** = B-07. Não há perda de dados nem corrupção de acervo.
- **Regressão:** `:core:domain:test` 286/286, `:core:data:testDebugUnitTest` 518/518, `:app:testDebugUnitTest` 440/440, `:app:assembleDebugAndroidTest` OK. P-15, P-21, P-23 e P-24 seguem verdes.
- **Integridade:** `exemplar`, `duplicate_offer`, `negotiation` preservados (diff vazio contra a linha de base); `photo` sem perdas (19 originais + 110 da massa de teste); nenhum dado real do usuário tocado (emuladores isolados).
- **Ressalvas documentais herdadas:** P-20 (manual desatualizado), P-25 (capítulo 39 duplicado), P-26 (contrato cita diálogo sem gatilho) continuam abertas.
- **Parecer:** **NÃO APROVADO para encerramento** — um único defeito funcional obrigatório (B-07/FR-004). Sem perda de dados, sem falha de integridade e sem incompatibilidade; a correção é localizada. Após corrigir B-07 e reexecutar B-07 + regressão, o parecer pode passar a **APROVADO COM RESSALVAS**.

### Números finais

| Indicador | Valor |
|---|---:|
| Cenários totais | 69 |
| Executados | 69 (100%) |
| Aprovados | 63 (91,3%) |
| Parciais | 5 (7,2%) |
| Reprovados | 1 (1,4%) |
| Bloqueados | 0 |
| Não executados | 0 |

---

## 2. Ambiente utilizado

| Item | Detalhe |
|---|---|
| API 36 | AVD `diecast_test` (Android 16, 1080×2340, 440 dpi), emulador-5554, pacote `br.com.diecastcollector.debug`, GPU por software (`swiftshader_indirect`) |
| API 26 | AVD `hw_test_26` (Android 8.0.0, API 26, x86_64, 1080×1920, 420 dpi), emulador-5556, mesmo pacote |
| Massa isolada | Seed de 21 exemplares/18–19 fotos (`tools/seed_21.sql`, `database-diffs/seeded.db`, imagens de `build/ads-audit-2/seed`) + 108 exemplares da massa B-05 (`tools/bulk/bulk.sql`, `bulk/images`) |
| API 27/28 | **Não executado** — não há imagens android-27/28 no SDK local |
| TalkBack | Ativado apenas no emulador de teste durante a rodada e restaurado (`null`/`0`) ao final |
| Modo avião | Ativado apenas no emulador de teste; restaurado (`airplane_mode_on=0`) |

**Incidente de ambiente (API 26):** o AVD `hw_test_26` estava em «Encryption unsuccessful» (CryptKeeper) e o `PackageInstaller` do sistema quebrava ao pedir permissão (`getPermissionFlags requires GRANT_RUNTIME_PERMISSIONS`). Causa: estado corrompido do AVD de teste. Foi reiniciado com `-wipe-data` (apenas AVD isolado), APK debug instalado e massa recriada. Depois disso todos os fluxos passaram, sem crash do app.

**Observação de método:** os tempos de UI da API 36 usam `dumpsys gfxinfo framestats` (quadros) e mtime do arquivo salvo (toque → arquivo). Emulador com GPU por software: valores conservadores. Detalhes em `build/ads-audit-4/performance/ui-summary.json`.

---

## 3. Escopo da auditoria

1. Pendências obrigatórias: B-01 a B-07.
2. Acessibilidade com TalkBack ativo: R-11 e R-12.
3. Desempenho de interface: P-03.
4. Verificação documental do requisito WITHDRAWN/**Reativar** (F-15).
5. Regressão direcionada: `:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`, `:app:assembleDebugAndroidTest`, com atenção a P-15, P-21, P-23 e P-24.
6. Relatório e evidências em `build/ads-audit-4/`.

Fora do escopo (não alterados): código-fonte, testes, banco, dependências, arquitetura, configurações globais do usuário.

---

## 4. Matriz consolidada dos 69 cenários

Atualização da matriz da terceira auditoria (`build/ads-audit-3/matriz-cobertura/matriz.md`). Cenários não alterados mantêm o status anterior.

| ID | Cenário | Status v3 | Status v4 | Evidência v4 |
|---|---|---|---|---|
| A-01..A-06 | Suítes de domínio, dados, app, instalação, build androidTest, gerador de 65 artes | APROVADO | **APROVADO** | `logs/regression.log`; `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` |
| V-01..V-14 | Matriz visual das 14 combinações de arte (65 + 65 artes) | APROVADO | **APROVADO** | `build/ads-audit-3/generated-ads` (preservado) |
| F-01..F-17 | Fluxos funcionais do editor, lote, estados, rascunho, preferências | APROVADO | **APROVADO** | `build/ads-audit-3/screenshots` + `build/ads-audit-4/screenshots` (API 26 e 36) |
| R-01..R-10, R-13, R-14 | Responsividade, temas, fonte, toque, semântica, diálogo de lote a 200% | APROVADO | **APROVADO** | preservado |
| R-11 | TalkBack ativo | NÃO EXECUTADO | **PARCIAL** | `accessibility/01`–`17`, `logs/R11_R12_evidencia.txt` |
| R-12 | Ordem de foco com leitor de tela | NÃO EXECUTADO | **PARCIAL** | `accessibility/10_tab_*`, `13_foco_retorno_dialogo` |
| I-01..I-07 | Integridade, privacidade, EXIF, MediaStore, Sharesheet | APROVADO | **APROVADO** | diffs sem alteração; `generated-ads/api26-*.jpg` |
| I-08 | Envio real a outro app | BLOQUEADO | **APROVADO** (via Impressão; Gmail recebeu Intent na API 26) | `screenshots/08`–`10`, `generated-ads/shared-B01.jpg`, `logs/B01_evidencia.txt` |
| P-01 | Tempo de renderização (65 artes) | APROVADO | **APROVADO** | `ads-audit-3/performance/render-summary.json` |
| P-02 | Comparação com auditorias anteriores | APROVADO | **APROVADO** | preservado |
| P-03 | Tempo de prévia/exportação pela UI | NÃO EXECUTADO | **PARCIAL** | `performance/ui-summary.json`, `performance/frames/` |
| B-01 | Compartilhamento real | BLOQUEADO | **APROVADO** (Impressão; Gmail na API 26; WhatsApp ausente) | `screenshots/08`–`10`, `75`–`76`, `logs/B01_evidencia.txt` |
| B-02 | Android API 26–28 e permissão | BLOQUEADO | **APROVADO (somente API 26)**; API 27/28 **NÃO EXECUTADO** | `screenshots/59`–`80`, `logs/B02_evidencia.txt` |
| B-03 | Modo avião | NÃO EXECUTADO | **APROVADO** | `screenshots/34`–`39` (ícone de avião na barra de status) |
| B-04 | Falha de disco/I-O | NÃO EXECUTADO | **PARCIAL** (falha de renderização tratada + retry; disco cheio/galeria não simulado) | `screenshots/40`–`42` |
| B-05 | Lista com 100+ exemplares | NÃO EXECUTADO | **PARCIAL** (108 exemplares; funcional sem travamento; sem medição de memória/tempos) | `screenshots/26`–`33` |
| B-06 | Interrupção durante geração | NÃO EXECUTADO | **APROVADO** (limitação: geração 17–81 ms) | `screenshots/20`–`25` |
| B-07 | Alteração concorrente de disponibilidade | NÃO EXECUTADO | **REPROVADO** | `logs/B07_evidencia.txt`, `screenshots/17`–`19` |

---

## 5. Resultado individual das 11 pendências

### B-01 — Compartilhamento real — **APROVADO**
- **Procedimento:** gerar arte, tocar «Compartilhar», escolher app compatível; na API 36 o serviço de Impressão; na API 26 o Gmail (sem conta) + inspeção do Intent/URI.
- **Esperado:** Sharesheet abre; app destinatário recebe o JPEG; permissão temporária de leitura; retorno sem travamento.
- **Obtido:** Sharesheet abriu; Impressão exibiu a arte na pré-visualização; JPEG recebido `shared-B01.jpg` (1080×1920, sem EXIF); volta ao app. Na API 26, Gmail recebeu `ACTION_SEND image/jpeg` com `content://…fileprovider/…` e `readUriPermissions` concedidas; volta ao app sem crash.
- **Limitação:** WhatsApp não instalado; nenhuma mensagem real enviada.
- **Impacto:** baixo. **Recomendação:** nenhuma obrigatória; validar WhatsApp quando disponível.

### B-02 — Android API 26–28 — **APROVADO para API 26** (API 27/28 NÃO EXECUTADO)
- **Procedimento:** no AVD API 26: instalar, abrir, gerar individual e lote, salvar, negar permissão, tentar novamente, permitir, compartilhar.
- **Esperado:** todos os fluxos funcionam com a permissão `WRITE_EXTERNAL_STORAGE`.
- **Obtido:** instalação OK; 19 exemplares carregados; individual e lote gerados; «Salvar» pediu permissão; **negar** mostrou «Permissão negada…», não criou arquivo e não travou; **nova tentativa** pediu permissão de novo; **permitir** gravou `anuncio-c8db4cf8.jpg` (1080×1920, sem EXIF) e snackbar «Imagem salva na galeria.»; lote gravou `anuncio-541244c8.jpg` (1080×1920); banco consistente; Sharesheet abriu; 0 `FATAL EXCEPTION`.
- **Limitação:** incidente de AVD corrompido contornado com wipe isolado; API 27/28 não existem no SDK local.
- **Impacto:** baixo. **Recomendação:** informar cobertura só de API 26; criar AVD 27/28 se exigido.

### B-03 — Modo avião — **APROVADO**
- **Procedimento:** modo avião ativo no emulador de teste; abrir Meus anúncios, listar exemplares, gerar individual e lote, salvar.
- **Obtido:** tela lista os exemplares com ícone de avião na barra (34); lote gerado/salvo (36–37) e individual gerado/salvo (38–39) sem rede. Manifesto remove `INTERNET` e `ACCESS_NETWORK_STATE` (`AndroidManifest.xml:14–15`).
- **Limitação:** alteração restrita ao emulador de teste (restaurado). **Impacto:** nenhum.

### B-04 — Falha de disco ou I/O — **PARCIAL**
- **Procedimento:** provocar falha de renderização em ambiente isolado (etapa 4 com foto/arquivo indisponível), tentar salvar e repetir após restauração.
- **Obtido:** erro tonal «Não foi possível gerar a imagem. Tente de novo.» com botão «Tentar de novo» (41); após restauração, nova tentativa abriu o Sharesheet (42); dados preservados.
- **Não executado:** armazenamento cheio e falha de escrita na galeria (não preencher armazenamento real). **Impacto:** baixo.

### B-05 — Lista com 100+ exemplares — **PARCIAL**
- **Procedimento:** massa isolada com 108 exemplares (131 no total, 129 fotos); abrir seleção do lote, rolar, selecionar/remover, gerar lote de 8.
- **Obtido:** lista abre e rola com 108 itens (26–30); seleção/remoção e mínimo 2 (31); lote de 8 aceito (spec não fixa máximo, só mínimo 2); etapa 2 mostra os 8 itens (31); prévia e arte do lote de 8 geradas (33–58). Sem travamento perceptível.
- **Limitação:** tempos de abertura/rolagem e consumo de memória não medidos instrumentalmente (o dump de UI do emulador leva ~2 s por consulta); busca/filtro não existem na seleção do lote (conforme contrato). **Impacto:** baixo.

### B-06 — Interrupção durante geração — **APROVADO (com limitação)**
- **Procedimento:** foto de alta resolução (`tools/big_e004.jpg`) na etapa 4; processo encerrado durante a geração; reabertura do app.
- **Obtido:** lista reabre consistente (22); anúncio editável após o encerramento (23–24); arte regeradada e salva com «Imagem salva na galeria.» (25); banco íntegro. Geração dura 17–81 ms (v3), o que limita interrupção determinística.
- **Limitação:** morte no instante exato da escrita não reproduzida de forma determinística; nenhum arquivo parcial ou registro inconsistente observado. **Impacto:** baixo.

### B-07 — Alteração concorrente de disponibilidade — **REPROVADO**
- **Procedimento:** lote com 2 exemplares (F40/e014 e Ford Mustang GT/e004) na etapa 4; `duplicate_offer` de e014 alterado para `UNAVAILABLE` via sqlite no banco isolado; «Salvar» tocado.
- **Esperado (FR-004 / US3 #3 / contrato):** reconferir disponibilidade na geração; avisar, remover o indisponível e pedir confirmação antes de gerar/compartilhar.
- **Obtido:** editor manteve os 2 itens; «Salvar» persistiu anúncio `BATCH AVAILABLE` com e014 e e004 e gerou arte; nenhum aviso; `RunFinal` e `AdvertisementRepositoryImpl.save` não reconferem disponibilidade; `buildContent()` usa `getExemplar()` sem filtro. Evidência: `logs/B07_evidencia.txt`, `screenshots/17`–`19`, consulta de banco.
- **Causa provável:** ausência de revalidação de `duplicate_offer`/exemplar no `AdEditorViewModel.runFinal()` e no repositório.
- **Impacto:** médio-alto — permite anunciar exemplar indisponível; não afeta integridade do acervo. **Status: REPROVADO.**

### R-11 — TalkBack ativo — **PARCIAL**
- **Procedimento:** TalkBack ativado no emulador de teste (permissão de notificação concedida); árvore de acessibilidade, foco e TTS observados em editor (etapas 1, 3 e 4), erros e diálogo.
- **Obtido:** títulos, instruções, botões «Voltar/Salvar/Compartilhar», linhas `checkable` com estado `checked`, erros inline («Corrija antes de gerar…»), diálogo de descarte e imagem «Pré-visualização do anúncio» presentes na árvore; TTS confirmado no logcat a cada foco; ícones decorativos sem foco.
- **Limitação:** áudio não gravado (emulador sem áudio); navegação por gesto de swipe não reproduzida de forma confiável via adb; parte dos fluxos operada com TalkBack desligado e verificada pela árvore. **Sem defeito comprovado; validação plena pendente.** Impacto: baixo.

### R-12 — Ordem de foco — **PARCIAL**
- **Procedimento:** navegação por TAB no TalkBack e medição das caixas de foco.
- **Obtido:** ordem visual lógica: Voltar → linhas de exemplares 1..5 (y crescente); retorno do foco para «Voltar» após fechar o diálogo de descarte; sem armadilha de foco observada.
- **Limitação:** sequência linear completa (incluindo textos não acionáveis) não percorrida por falta de gesto confiável via adb. **Impacto:** baixo.

### P-03 — Desempenho da interface — **PARCIAL**
- **Procedimento:** medição na API 36 (GPU por software) com `framestats` e mtime do arquivo.
- **Obtido:**
  - Individual (F40, foto 1080×1080, R$ 12.000,00): entrada da etapa 4 com prévia estabilizada em **0,32 s** (1º quadro 0,10 s); troca vertical→quadrado ≈ **0,89–0,98 s**; quadrado→vertical **0,97 s** (1º quadro 0,03 s); salvar na galeria **0,65–0,73 s**; snackbar confirmado.
  - Lote de 2 (F40 + Ford Mustang GT, foto 1920×1080 de 651.840 B): troca de formato ≈ **0,98–1,00 s** (1º quadro ~0,02–0,03 s, 28 quadros); prévia inicial concluída entre 0,1 s e 1,5 s (limitado à captura); salvar **0,72–0,78 s**.
  - Sem congelamentos; tempos internos de referência da v3: 42,3 ms/arte (máx. 81,4 ms).
- **Limitação:** lote de 8 já tinha sido executado visualmente (54–58) sem tempos numéricos gravados e não foi remedido; tempo de abertura do módulo não medido isoladamente. **Impacto:** baixo.

### F-15 / WITHDRAWN — Reativar — **APROVADO (com ressalva documental P-26)**
Ver seção 7.

---

## 6. Resultado dos testes de regressão

`build/ads-audit-4/logs/regression.log` (`./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebugAndroidTest`, BUILD SUCCESSFUL em 1m56s):

| Suíte/tarefa | Resultado |
|---|---|
| `:core:domain:test` | **286/286**, 0 falhas, 0 ignorados |
| `:core:data:testDebugUnitTest` | **518/518**, 0 falhas, 0 ignorados |
| `:app:testDebugUnitTest` | **440/440**, 0 falhas, 0 ignorados |
| `:app:assembleDebugAndroidTest` | **OK** — `app-debug-androidTest.apk` gerado |

- Nenhum teste foi alterado nesta rodada.
- P-15 (rolagem dos diálogos): coberto por `AdvertisementRulesTest`/UI; diálogo de lote rolou até o último item na API 26 e na API 36.
- P-21 (ajuda contextual): `HelpContextualCoverageTest` verde (440/440).
- P-23 (foto vertical no quadrado): `AdsImageWriterTest`/`AdsContentMapperTest` verdes; prévia individual quadrada exibida corretamente.
- P-24 (compilação androidTest): assemble OK.

---

## 7. Verificação do requisito WITHDRAWN / Reativar

| Pergunta | Resposta | Trecho |
|---|---|---|
| A ação **Reativar** está prevista na spec? | **Sim.** | `spec.md:26` («pode ser reativado»); `spec.md:104` (teste independente da US4: «reativar e compartilhar de novo») |
| Existe requisito explícito autorizando? | **Sim, em dois níveis.** | **FR-042** (`spec.md:237`): anúncio Retirado não pode ser compartilhado direto e o app deve **explicar e oferecer reativar**; **US4 #4** (`spec.md:111`): ao tentar compartilhar um Retirado, o app explica e oferece reativar antes de compartilhar |
| Comportamento implementado corresponde? | **Parcialmente, conforme o contrato de UI.** | Lista: cartão Retirado mostra **Reativar** e **Editar**, sem Compartilhar (`ui-contract.md:40,42`); Reativar funciona (v3, `screenshots/36`, `51`). Editor: botão **Compartilhar** é substituído por cartão de aviso e `AdEditorViewModel` bloqueia `onShare` (`ui-contract.md:58`) — logo o diálogo «ao tentar compartilhar» não pode ser acionado |
| Existe divergência documentação × implementação? | **Sim, documental (P-26, baixa).** | `ui-contract.md:45` e US4 #4 citam diálogo com opção **Reativar**, mas `ui-contract.md:58` remove o botão que o acionaria; a oferta de reativação existe na lista, não no editor |

**Classificação:** divergência documental de prioridade baixa (não remove capacidade: reativar está disponível e funciona na lista; FR-042 é atendido pelo app). **Recomendação:** ajustar o texto de `spec.md:111` e `ui-contract.md:45` para «a lista oferece Reativar; o editor explica o bloqueio», ou (se desejado) incluir botão Reativar no cartão do editor. **Nenhuma funcionalidade foi alterada nesta auditoria.**

---

## 8. Novos problemas encontrados

| ID | Prioridade | Descrição | Causa provável | Impacto | Proposta de correção (não aplicada) |
|---|---|---|---|---|---|
| **P-27** | **Alta (funcional)** | B-07: disponibilidade não é reconferida na geração/salvamento do lote. Anúncio com exemplar tornado `UNAVAILABLE` é persistido e compartilhável. | `AdEditorViewModel.runFinal()` e `AdvertisementRepositoryImpl.save()` não revalidam a oferta/exemplar; `buildContent()` não filtra disponibilidade. | Viola FR-004/US3 #3; pode anunciar item indisponível; sem perda de dados. | Na geração/salvamento, recarregar a oferta/exemplar dos itens; se algum ficou indisponível, remover, avisar e pedir confirmação do lote atualizado (ou bloquear com mensagem). Adicionar teste de domínio/ViewModel/repositório para o cenário. |

Ressalvas herdadas ainda abertas: **P-20** (manual desatualizado), **P-25** (dois capítulos 39 no manual), **P-26** (divergência documental acima). Nenhum outro defeito novo foi observado nesta rodada.

---

## 9. Evidências

Diretório `build/ads-audit-4/` (evidências de `build/ads-audit-3/` preservadas):

- `logs/`: `B01_evidencia.txt`, `B02_evidencia.txt`, `B07_evidencia.txt`, `R11_R12_evidencia.txt`, `regression.log`, `emulator-api36.log`, `emulator-api26*.log`, `install-*.log`.
- `screenshots/`: 00–80 (B-01 07–10; B-07 17–19; B-06 20–25; B-05 26–33; B-03 34–39; B-04 40–42; P-03 43–58; API 26 59–80).
- `generated-ads/`: `shared-B01.jpg`, `api26-individual.jpg`, `api26-batch.jpg` (todos 1080×1920, sem EXIF).
- `performance/`: `ui-summary.json`, `p03_individual.json`, `p03_framestats_batch2.json`, `save_batch2.json`, `frames/` (quadros da transição da etapa 4).
- `accessibility/`: capturas, árvores XML (`tree_step1*.xml`, `tree_dialog_descarte.xml`, `tree_erro_validacao.xml`, `tree_step4_api26.xml`).
- `database-diffs/`: linha de base, `seeded.db`, `with_ad1.db`, instantâneo.
- `tools/`: `uia.py`, `seed_21.sql`, `bulk/bulk.sql`, `bulk/images`, `big_e004.jpg` (ferramentas de teste, fora do código de produção).

**Preservação dos dados:** nos dois emuladores de teste, `exemplar` e `duplicate_offer` dos 21 exemplares originais comparam iguais à linha de base (`exemplar_baseline.txt`, `offer_baseline.txt`) — inclusão de e014 `SALE` confirmada; `photo` = 129 (19 originais + 110 massa B-05); `advertisement` = 2 registros de teste (1 INDIVIDUAL, 1 BATCH). Nenhum dado real do usuário foi acessado ou alterado.

**Arquivos criados/modificados nesta rodada:** apenas `build/ads-audit-4/**` (evidências) e `docs/auditoria-gerador-anuncios-2026-12-27-v4.md`. Nenhum arquivo de `app/`, `core/`, `specs/` ou teste foi modificado; alterações locais anteriores do working tree foram preservadas; sem commit/push/merge/reset/clean.

---

## 10. Limitações

- API 27 e 28 não testadas (sem imagens no SDK local).
- WhatsApp ausente; envio real por Gmail não concluído (sem conta); nenhuma mensagem enviada.
- B-04: só falha de renderização simulada; disco cheio e falha de escrita na galeria não simulados.
- B-05: memória e tempos de lista não medidos instrumentalmente; sem busca/filtro na seleção do lote (contrato).
- B-06: morte durante escrita não determinística (geração 17–81 ms).
- TalkBack: áudio não gravado (emulador sem áudio); navegação linear por swipe não reproduzida via adb.
- P-03: lote de 8 sem tempos numéricos nesta reexecução; tempo de abertura do módulo não medido; emulador com GPU por software (tempos conservadores).
- Evidências de B-03/B-04/B-05/B-06 foram coletadas na sessão anterior desta mesma rodada; a retomada manteve os arquivos e não as refez.

---

## 11. Riscos residuais

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Anunciar exemplar indisponível (B-07/P-27) | Atual | Médio-alto | Corrigir P-27 antes da liberação |
| Textos de contrato/spec divergentes (P-26, P-20, P-25) | Atual | Baixo | Ajuste documental |
| API 27/28 não homologadas | Atual | Baixo | Cobrir depois; app já usa API 26+ e MediaStore/arquivo |
| Falha de escrita na galeria/disco cheio | Baixa | Médio | Complementar teste de I/O isolado |
| Acessibilidade não validada em 100% | Média | Baixo-médio | Executar roteiro TalkBack manual em aparelho físico |

---

## 12. Parecer de liberação

**NÃO APROVADO para encerramento da SPEC 038.**

- Motivo único: **B-07 / P-27 REPROVADO** — FR-004 (MUST: «a disponibilidade MUST ser reconferida na geração») e cenário US3 #3 não atendidos; anúncio em lote com exemplar indisponível foi gerado e salvo sem aviso.
- Não há defeito crítico, perda de dados, falha de integridade ou incompatibilidade obrigatória; as 5 pendências parciais têm causa/limitação documentada.
- **Plano de correção priorizado (aguardando autorização):**
  1. **Alta — P-27:** revalidar disponibilidade dos exemplares ao gerar/salvar o lote; remover/avisar/confirmar antes de gerar e compartilhar; testes de domínio/ViewModel/repositório.
  2. **Baixa — documentação:** ajustar US4 #4, `ui-contract.md:45` (P-26), manual (P-20, P-25).
  3. **Baixa — cobertura:** API 27/28, WhatsApp, falha de escrita em galeria, TalkBack manual em aparelho, tempos do lote 8.
- Após corrigir P-27 e reexecutar B-07 + regressão (`:core:domain:test`, `:core:data:testDebugUnitTest`, `:app:testDebugUnitTest`, `:app:assembleDebugAndroidTest`), o parecer esperado é **APROVADO COM RESSALVAS**.
