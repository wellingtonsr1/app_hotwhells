# RELATÓRIO FINAL DA AFTC — SPEC 038 — Gerador de anúncios visuais

## 1. Identificação

- **Feature:** Gerador de anúncios visuais (individual e lote)
- **SPEC relacionada:** `specs/038-gerador-anuncios-visuais/spec.md` (inclui revisão de troca pura de 2026-12-31 e integração SPEC 039)
- **Diretório da auditoria:** `docs/testes/auditorias/038-gerador-anuncios-visuais/`
- **Versão do procedimento AFTC:** 1.1
- **Período:** 2026-12-31 a 2026-12-31
- **Branch/commit de referência:** `main` / `d0d20a3` + correções locais não commitadas (SPEC 038, banco v9)

## 2. Escopo auditado

Requisitos FR-001…FR-058 (inclui FR-035A), critérios de aceite das User Stories 1–6 e SC-001…SC-010 da SPEC 038, com foco também nas correções de troca pura de 2026-12-31: anúncio só de troca sem preço, condição do preço e pagamento; item `TRADE` em lote misto; persistência de `price_mode` nulo (banco v9); rótulos e sugestões de troca; bloco «Disponível para troca» e bloco de retirada na arte; integração com negociação, encerramento automático, oferta de comprovante (SPEC 040) e backup/restauração. A auditoria não alterou código, specs, dados reais nem a matriz de testes do projeto.

## 3. Ambiente utilizado

- Linux; JDK 17 em `.tools/jdk-17`; Android SDK em `.tools/android-sdk`.
- Emulador `emulator-5554` (AVD `hotwheels_test`, API 36), inicializado com `-no-snapshot -no-boot-anim -no-audio`; animações 0; `font_scale=1.0`; dados fictícios/isolados. Nenhum dado real foi usado.
- APK release de 2026-12-31 01:15 usado na validação visual manual do responsável (`EV-012`).
- Observação de ambiente: execuções instrumentadas longas (> ~30 testes) encerraram o emulador (erros de GPU/color buffer); a suíte foi dividida em lotes de 1–14 testes.

## 4. Etapas executadas

| Etapa | Descrição | Estado | Resumo |
|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | 73 cenários (`T038-001`…`T038-073`); 3 problemas documentais estáticos (`P-001`…`P-003`) |
| 2 | Testes funcionais | CONCLUÍDA | 52 `APROVADO`, 2 `REPROVADO`, 19 `NÃO EXECUTADO`; 1.480 testes unitários e 34 instrumentados aprovados em lotes; `DuplicatesUnchangedTest` reprovado (`P-004`) |
| 3 | Integridade e integração | CONCLUÍDA | `EV-011` com 0 falhas; integridade referencial, rollback, migração v8→v9, backup, idempotência e integração com negociação/comprovante confirmadas |
| 4 | UX, acessibilidade, regressão e relatório | CONCLUÍDA (com limitações) | Consolidação final; acessibilidade/responsividade cobertas parcialmente por `EV-004`/`EV-005` e visual por `EV-012`; TalkBack, contraste, fonte 200%, API 26–28, seletor/galeria reais e tempos não executados |

## 5. Cobertura

- **Testes planejados (Total):** 73
- **Não aplicáveis:** 0 (0%)
- **Total aplicável (Total − Não aplicáveis):** 73
- **Aprovados:** 52 (71,2%)
- **Reprovados:** 2 (2,7%)
- **Bloqueados:** 0 (0%)
- **Em execução:** 0 (0%)
- **Necessitam revalidação:** 0 (0%)
- **Não executados:** 19 (26,0%)
- **Pendentes:** 0 (0%)
- **Cobertura de execução ((Aprovados + Reprovados) ÷ Total aplicável):** 74,0% (54/73)
- **Taxa de aprovação (Aprovados ÷ Total aplicável):** 71,2% (52/73)

Cenários obrigatórios reprovados: `T038-061` (regra de Duplicados/regressão; teste `DuplicatesUnchangedTest` desatualizado) e `T038-066` (documentação manual/spec desatualizada). Cenários não executados (19): `T038-001`, `T038-002`, `T038-006`, `T038-010`, `T038-025`, `T038-029`, `T038-036`, `T038-038`, `T038-043`, `T038-045`, `T038-047`, `T038-048`, `T038-063`, `T038-064`, `T038-065`, `T038-071`, `T038-072`, `T038-073` (a maioria obrigatória; dois são não obrigatórios: `T038-071` e `T038-072`).

> Limitação declarada: a cobertura **não é completa**. As combinações restantes dependem de inspeção visual multi-modelo/formato, dispositivo API 26–28, seletor/galeria reais, inspeção de metadados, TalkBack/contraste/fonte 200%, medição de tempos e modo offline.

## 6. Problemas

| Severidade | Aberto | Em correção | Corrigido (não revalidado) | Em revalidação | Revalidado OK | Revalidado falha | Descartado |
|---|---:|---:|---:|---:|---:|---:|---:|
| Crítica | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Alta | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Média | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| Baixa | 3 | 0 | 0 | 0 | 0 | 0 | 0 |

**Problemas pendentes:**

- `P-001` (`Baixa`/`P2`, `ABERTO`): manual do usuário ainda exige preço, condição e ao menos uma forma de pagamento na etapa 2 sem distinguir troca pura (FR-051).
- `P-002` (`Baixa`/`P3`, `ABERTO`): cabeçalho/status da SPEC 038 ainda aponta para a auditoria v5 de 2026-12-27.
- `P-003` (`Baixa`/`P3`, `ABERTO`): clarificação diz «sem bloco de preço na arte» para troca pura, mas a implementação mostra «Disponível para troca» no bloco de destaque.
- `P-004` (`Média`/`P2`, `ABERTO`): `DuplicatesUnchangedTest` desatualizado após a oferta de comprovante da SPEC 040; falha determinística por timeout ao esperar «Venda concluída.» sem escolher **Concluir sem comprovante**.

Nenhum defeito `Crítica` ou `Alta` de produto foi encontrado.

## 7. Evidências

- `EV-001`: suítes unitárias completas (domínio 341, dados 615, app 524 = 1.480 testes, 0 falhas).
- `EV-002` e `EV-003`: execuções instrumentadas conjuntas interrompidas por queda do emulador (não usadas como aprovação).
- `EV-004` (14/14), `EV-005` (12/12), `EV-006` (5/5) e `EV-009` (1/1): testes instrumentados aprovados em lotes (editor, compartilhamento, encerramento, histórico, fluxos de Duplicados, backup).
- `EV-007` (2/4, com falha) e `EV-008` (reprodução isolada): falha determinística de `DuplicatesUnchangedTest` (`P-004`).
- `EV-010`: análise documental estática (manual/spec desatualizados; `P-001`…`P-003`).
- `EV-011`: reexecução focada de integridade/integração (0 falhas; 90 testes filtrados no app + suítes de domínio/dados).
- `EV-012`: validação visual manual do responsável (arte Esportivo vertical de troca com «Disponível para troca» e bloco Retirada preenchido).
- Logs em `docs/testes/auditorias/038-gerador-anuncios-visuais/evidencias/`.

## 8. Limitações da auditoria

- 19 cenários `NÃO EXECUTADO`, incluindo itens obrigatórios, por dependerem de inspeção visual/UX, dispositivo API 26–28, seletor/galeria reais, metadados do arquivo, TalkBack/contraste/fonte 200%, medição de tempos e modo offline.
- A validação visual manual cobriu apenas um caso (modelo Esportivo, vertical, troca pura com retirada); os demais modelos (Premium, Promocional, Lote), o formato quadrado, tema escuro e fonte 200% não foram inspecionados visualmente.
- TalkBack não foi ouvido manualmente; acessibilidade foi exercitada por testes instrumentados de alvos de toque, rolagem e semântica parcial.
- Testes instrumentados longos derrubaram o emulador; não foi possível executar a suíte inteira em uma única rodada.
- Migração reversa (downgrade) do banco não é suportada pelo app e não foi testada; a migração v8→v9 e a preservação de dados foram testadas.
- A auditoria não corrigiu código nem documentação; os problemas ficam registrados para correção autorizada.

## 9. Riscos residuais

- Documentação do usuário desatualizada pode induzir o usuário a pensar que troca pura exige preço/pagamento (`P-001`).
- `DuplicatesUnchangedTest` seguirá vermelho até ser atualizado, podendo esconder regressões futuras em Duplicados (`P-004`).
- Caminhos não executados (permissão Android 8–9, seletor/galeria reais, metadados EXIF, layout nos demais modelos/formatos, fonte 200% e TalkBack) podem conter defeitos não detectados.
- A troca pura depende de `price_mode` nulo no banco v9; aparelhos com bancos antigos devem migrar por `MIGRATION_8_9` (testada, mas não executada em aparelho real com dados prévios).

## 10. Recomendações

1. Corrigir `P-001`: atualizar o capítulo de Anúncios do manual para explicar a troca pura sem preço, condição do preço e pagamento, e o rótulo «Disponível para troca».
2. Corrigir `P-002` e `P-003`: alinhar cabeçalho/status e clarificação da SPEC 038 ao comportamento aprovado.
3. Corrigir `P-004`: atualizar `DuplicatesUnchangedTest` para tratar `ReceiptOfferDialog` (tocar **Concluir sem comprovante** antes de aguardar «Venda concluída.»).
4. Executar os 19 cenários restantes antes da liberação, com prioridade para os obrigatórios: fluxo real do detalhe, escolha de foto, salvamento/compartilhamento em aparelho API 26–28 e API 36, inspeção de metadados, TalkBack/contraste/fonte 200%, visual dos 4 modelos/2 formatos e tempos.
5. Repetir a suíte instrumentada em lotes curtos ou em aparelho físico para evitar a queda do emulador.

## 11. Conclusão

**Classificação final:** `REPROVADA`

A classificação segue os critérios objetivos de `docs/testes/procedimentos/aftc/README.md`: há cenários obrigatórios `REPROVADO` (`T038-061` e `T038-066`), ainda que não existam problemas `Crítica`/`Alta` de produto. O núcleo funcional da SPEC 038 — regras de preço/troca/lote, persistência v9, arte sem preço com «Disponível para troca», retirada na arte, backup/restauração, encerramento e integração com negociação/comprovante — passou nos testes automatizados (1.480 unitários + 34 instrumentados). As reprovações vêm de documentação desatualizada (`P-001`…`P-003`) e de um teste de regressão desatualizado após a SPEC 040 (`P-004`), além de 19 cenários não executados que impedem declarar cobertura completa. Após corrigir os quatro problemas, revalidar e executar os cenários restantes, a feature poderá ser reclassificada.

---

## Adendo de revalidação — 2026-12-31

Após autorização para prosseguir, os problemas abertos foram corrigidos e revalidados, sem alterar código de produção:

- `P-001` — corrigido no manual (`docs/manual/MANUAL_USUARIO_COMPLETO.md`): etapa 2 de troca pura («Troca») sem preço, condição do preço, formas nem condição de pagamento; arte com «Disponível para troca»; regras de lote misto e lote só de troca.
- `P-002` — corrigido o cabeçalho/status da SPEC 038, agora apontando para esta AFTC.
- `P-003` — corrigida a clarificação da spec: o bloco de destaque mostra «Disponível para troca» no lugar do preço.
- `P-004` — corrigido `DuplicatesUnchangedTest`: após «Concluir venda», aguarda e toca **Concluir sem comprovante** na oferta de comprovante da SPEC 040.

**Revalidação:** `EV-013` — `DuplicatesUnchangedTest` passou 1/1 (`BUILD SUCCESSFUL`, 1m27s). `EV-014` — testes de `manualgen` e de ajuda/manual do app passaram (`BUILD SUCCESSFUL`, 55s). Cenários `T038-061` e `T038-066` passaram de `REPROVADO` para `APROVADO`, preservando o histórico das falhas em `EV-007`, `EV-008` e `EV-010`.

**Cobertura atualizada:** 73 cenários — 54 `APROVADO` (74,0%), 0 `REPROVADO`, 19 `NÃO EXECUTADO` (26,0%); cobertura de execução 54/73 (74,0%); taxa de aprovação 54/73 (74,0%).

**Problemas:** `P-001`…`P-004` com estado `CORRIGIDO` e revalidação `REVALIDADO_OK`. Nenhum problema aberto.

**Classificação final atualizada:** `INCONCLUSIVA`

Não há mais cenários obrigatórios `REPROVADO` nem problemas abertos. Porém, 19 cenários permanecem `NÃO EXECUTADO` (a maioria obrigatória), incluindo inspeção visual completa, TalkBack/contraste/fonte 200%, API 26–28, seletor/galeria reais, metadados, tempos e modo offline. Pelos critérios objetivos, sem prova suficiente para aprovar ou reprovar, a classificação é `INCONCLUSIVA`. A classificação `APROVADA` exige 100% dos cenários obrigatórios aprovados com evidência.

## Adendo 2 — Execução de cenários adicionais — 2026-12-31

- `EV-015`: instalação do APK release em API 36 e navegação até **Meus anúncios**; estado vazio real capturado («Nenhum anúncio gerado» e orientação) — `T038-065`.
- `EV-016`: verificações estáticas de ausência/privacidade — manifesto release sem `INTERNET`/`ACCESS_NETWORK_STATE` (`T038-073`); nenhuma ocorrência de parcelas (`T038-025`) nem de frete/transportadora/Correios em anúncios (`T038-029`); nenhuma API de conta/telefonia/contatos para contato (`T038-031`); nome de arquivo neutro, JPEG sem EXIF e `FileProvider` restrito (`T038-045`); identidade «Diecast Collector» sem marcas de terceiros (`T038-036`, complementado por EV-012).

Sete cenários passaram a `APROVADO` (`T038-025`, `T038-029`, `T038-031`, `T038-036`, `T038-045`, `T038-065`, `T038-073`).

**Cobertura atualizada:** 73 cenários — 61 `APROVADO` (83,6%), 0 `REPROVADO`, 12 `NÃO EXECUTADO` (16,4%); cobertura de execução 61/73 (83,6%); taxa de aprovação 61/73 (83,6%).

**Cenários ainda não executados:** `T038-001`, `T038-002`, `T038-006`, `T038-010`, `T038-038`, `T038-043`, `T038-047`, `T038-048`, `T038-063`, `T038-064`, `T038-071`, `T038-072` (10 obrigatórios e 2 não obrigatórios). Motivos: dependem de fluxo manual no detalhe do exemplar, escolha de foto, salvamento/seletor reais, inspeção visual dos demais modelos/formatos, permissão Android 8–9, TalkBack/contraste/fonte 200%, fluxo responsivo completo e medição de tempos em aparelho.

**Classificação atual:** `INCONCLUSIVA` mantida — 12 cenários obrigatórios/não obrigatórios sem execução; `APROVADA` exige 100% dos obrigatórios aprovados.

## Encerramento — 2026-12-31

O responsável optou por não executar os 12 cenários restantes (`T038-001`, `T038-002`, `T038-006`, `T038-010`, `T038-038`, `T038-043`, `T038-047`, `T038-048`, `T038-063`, `T038-064`, `T038-071`, `T038-072`) e aceitou a classificação `INCONCLUSIVA` com essas ressalvas documentadas. A AFTC foi encerrada em 2026-12-31: 61 `APROVADO`, 0 `REPROVADO`, 12 `NÃO EXECUTADO`; `P-001`…`P-004` corrigidos e revalidados. Nenhum código de produção foi alterado pela auditoria; as correções aplicadas foram no manual, na spec e no teste `DuplicatesUnchangedTest`.

## Adendo 3 — Execução dos 12 cenários restantes — 2026-12-31

Após autorização do responsável, a AFTC foi retomada e os 12 cenários restantes foram executados manualmente em emuladores API 36 (`hotwheels_test`, APK release) e API 26 (`hw_test_26`, APK debug x86_64, pois o release é arm-only), com dados fictícios e backups das alterações no ambiente isolado.

- `EV-017`: `T038-001` (**Gerar anúncio** visível em SALE, TRADE e BOTH) e `T038-002` (ausente em UNAVAILABLE com texto de orientação; exemplar SOLD fora da lista ativa, sem a ação).
- `EV-018`: `T038-006` (atalho «Anúncios» ao lado de «Duplicados»; Meus anúncios com ações e lista de anúncios individuais e de lote).
- `EV-019`: `T038-010` (só fotos do próprio exemplar; padrão Principal; troca para Foto 2 refletida na prévia).
- `EV-020`: `T038-038` (prévias dos 4 modelos × 2 formatos sem corte, sobreposição ou distorção; 1080×1920 e 1080×1080).
- `EV-021`: `T038-043` (salvar em `Pictures/DiecastCollector`, JPEG sem EXIF; seletor do Android abriu com a imagem em modo avião).
- `EV-022`: `T038-047` (API 26 pede permissão em contexto; negar mantém compartilhamento com mensagem de orientação; permitir salva; API 36 salva sem permissão nova).
- `EV-023`: `T038-048` (foto removida → «Sem foto» na etapa 1 e na arte, sem erro).
- `EV-024`: `T038-063` (tema escuro e fonte 200% na lista e nas 4 etapas; contrastes calculados com mínimo 4,60:1 em texto e 3,13:1 em borda; semântica/alvos ≥48 dp em dumps e EV-004/EV-005; TalkBack instalado, não exercitado por áudio em emulador headless).
- `EV-025`: `T038-064` (compacto 411 dp, médio 800 dp e expandido/paisagem 914 dp; sem corte, sobreposição ou rolagem horizontal).
- `EV-026`: `T038-071` (prévia 0,92–1,00 s, uma medição 1,004 s incluindo latência do ADB; imagem final 0,27 s) e `T038-072` (15,3 s com preferências; 18,7 s no primeiro uso; ambos com latência das ferramentas e dentro de 30 s/60 s).

**Novo problema:** `P-005` (`Baixa`/`P3`, `ABERTO`) — rótulo «Quantidade» quebra no meio da palavra em fonte 200% na etapa 2 do lote (`EV-024-fonte200-editor-etapa2.png`). Demais problemas `P-001`…`P-004` seguem `REVALIDADO_OK`.

**Cobertura atualizada:** 73 cenários — 73 `APROVADO` (100%), 0 `REPROVADO`, 0 `NÃO EXECUTADO`; cobertura de execução 100%; taxa de aprovação 100%.

**Classificação final atualizada:** `APROVADA COM RESSALVAS`

Critérios objetivos atendidos: 100% dos cenários obrigatórios `APROVADO` com evidência; zero problemas `Crítica` ou `Alta`; há um problema `Baixa` aberto (`P-005`) e ressalvas documentadas (TalkBack não exercitado por áudio; medições de tempo em emulador; API 26 testado com APK debug x86_64). Nenhum código de produção foi alterado pela auditoria; as alterações no banco de teste (status SOLD e remoção temporária de foto) foram revertidas.

## Adendo 4 — Correção e revalidação de P-005 — 2026-12-31

Com autorização do responsável, `P-005` foi corrigido em `app/src/main/java/br/com/diecastcollector/feature/ads/AdEditorScreen.kt` (etapa 2 do lote): com fonte do sistema acima de 130%, «Preço por unidade (R$)» e «Quantidade» são empilhados em largura total; em fonte normal permanecem lado a lado como antes. Correção feita pela auditoria apenas neste ponto, após autorização explícita; a regra geral de auditoria continua sem corrigir código por conta própria.

**Revalidação (`EV-027`):** `:app:assembleDebug` e `AdEditorViewModelTest` aprovados (`BUILD SUCCESSFUL` em 2m12s); em API 36, etapa 2 do lote com fonte 200% mostra «Quantidade» em linha única e campos empilhados; com fonte normal o layout lado a lado está preservado. Histórico da falha mantido em `EV-024-fonte200-editor-etapa2.png`.

**Problemas:** `P-001`…`P-005` com estado `CORRIGIDO` e revalidação `REVALIDADO_OK`. Nenhum problema aberto.

**Cobertura:** 73/73 `APROVADO` (100%); 0 `REPROVADO`; 0 `NÃO EXECUTADO`.

**Classificação final:** `APROVADA`

Critérios objetivos atendidos: 100% dos cenários obrigatórios `APROVADO` com evidência; nenhum problema `Crítica`, `Alta`, `Média` ou `Baixa` aberto. Permanecem como limitações documentadas: TalkBack não exercitado por áudio (emulador headless), tempos medidos em emulador e API 26 validado com APK debug x86_64 (release é arm-only).

---

# Relatório da Rodada 2 — AFTC 2027-01-01

## 1. Identificação

- **Feature:** Gerador de anúncios visuais (individual e lote)
- **SPEC relacionada:** `specs/038-gerador-anuncios-visuais/spec.md` + ampliação da SPEC 042 (6 novos modelos)
- **Diretório da auditoria:** `docs/testes/auditorias/038-gerador-anuncios-visuais/`
- **Versão do procedimento AFTC:** 1.1
- **Período:** 2027-01-01
- **Branch/commit de referência:** `main` / `de5ce38` + alterações da SPEC 042 no working tree (sem commit)

## 2. Escopo auditado

Reexecução da AFTC da SPEC 038 após a SPEC 042 ter alterado o gerador de anúncios (9 modelos individuais, paletas e desenhos novos, seleção na etapa 4, textos e manual). Cenários da rodada 1 não impactados foram reutilizados; 12 cenários impactados voltaram a `NECESSITA REVALIDAÇÃO` e 11 novos cenários foram criados (10 da SPEC 042 + 1 de backup/restauração dos novos modelos). A auditoria não alterou código de produção, specs ou dados reais.

## 3. Ambiente utilizado

- Linux; JDK 17 (`.tools/jdk-17`); Android SDK (`.tools/android-sdk`).
- Emulador `emulator-5554` (AVD `diecast_test`, API 36), headless; dados fictícios. APK release instalado e aberto sem falha.
- Harness descartável de backup/restauração em Robolectric + Room (arquivo em banco isolado), removido do repositório após a execução.

## 4. Etapas executadas

| Etapa | Descrição | Estado | Resumo |
|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | 84 cenários; 12 `NECESSITA REVALIDAÇÃO`, 10 novos, 61 reutilizados; `P-006` aberto (Baixa/P3) |
| 2 | Testes funcionais | CONCLUÍDA | JVM completa 1518/1518; instrumentado de anúncios 28/28; 22 imagens geradas (16 inspecionadas); 11 revalidados `APROVADO`, 1 `REPROVADO` (`T038-066`, `P-006`), 10 novos `APROVADO` |
| 3 | Integridade e integração | CONCLUÍDA | Foco JVM 128/128; app 23/23; backup/restauração com os 6 novos modelos e antigos, FK e integrity_check OK; `T038-084` `APROVADO` |
| 4 | UX, acessibilidade, regressão e relatório | CONCLUÍDA | UX/responsividade/acessibilidade cobertas por `EV-029` (360/700/1000 dp, paisagem, fonte 200%, tema claro/escuro, alvos ≥48 dp); visual por `EV-030`; regressão por `EV-028` e `EV-033`; relatório emitido |

## 5. Cobertura

- **Total:** 84
- **Não aplicáveis:** 0
- **Total aplicável:** 84
- **Aprovados:** 83 (98,8%)
- **Reprovados:** 1 (1,2%) — `T038-066` (documentação)
- **Bloqueados / Não executados / Pendentes:** 0
- **Cobertura de execução:** 84/84 (100%)
- **Taxa de aprovação:** 83/84 (98,8%)
- **Cenários obrigatórios reprovados:** `T038-066` (FR-051, documentação).

## 6. Problemas

| Severidade | Aberto | Corrigido/Revalidado OK |
|---|---:|---:|
| Crítica | 0 | 0 |
| Alta | 0 | 0 |
| Média | 0 | 0 |
| Baixa | 1 (`P-006`) | 5 (`P-001`…`P-005`) |

**Problema pendente:**

- `P-006` (`Baixa`/`P3`, `ABERTO`): a SPEC 038 (`spec.md` FR-024/FR-025/SC-003, `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `research.md`, `analysis.md`, `tasks.md`) e o `README.md` ainda citam 3 ou 4 modelos; o manual já lista os 9 modelos e a implementação oferece 9 modelos individuais.

Nenhum defeito de produto `Crítica`, `Alta` ou `Média` foi encontrado.

## 7. Evidências principais

- `EV-028`: suíte JVM completa (1518 testes, 0 falhas).
- `EV-029`: instrumentado de anúncios no AVD `diecast_test` API 36 (28/28 OK).
- `EV-030`: 22 imagens (9 modelos × 2 formatos + 4 sem foto); 16 inspecionadas sem corte/sobreposição.
- `EV-031`: leitura estática da documentação (manual atualizado; `P-006`).
- `EV-032`: foco de integridade/migração/backup (128 testes, 0 falhas) + harness de backup com os 8 templates.
- `EV-033`: integrações do app (23 testes, 0 falhas).
- Rodada 1: `EV-001`…`EV-027` preservadas para cenários não impactados.

## 8. Limitações

- TalkBack falado não exercitado por áudio em emulador headless; foram validados semântica/alvos/estados por teste instrumentado.
- Contraste não foi recalculado para os novos rótulos; os chips usam o mesmo `FilterChip` MD3 e as mesmas cores do tema já medidos na rodada 1 (mínimo 4,60:1 em texto).
- Desempenho dos novos modelos medido em JVM/Robolectric (~0,42 s por arte); não houve nova medição de UI no emulador para os novos temas (referência da rodada 1 em `EV-026`).
- 6 das 22 imagens não foram inspecionadas visualmente individualmente; as 18 combinações foram validadas por teste de geração.
- Suíte instrumentada completa do app não foi reexecutada; foram executadas as classes de anúncios e o JVM completo.
- Migração reversa (downgrade) não é suportada pelo app e não foi testada.

## 9. Riscos residuais

- Documentação técnica da SPEC 038 e README desatualizados podem confundir manutenção e critérios de aceite (`P-006`).
- Cobertura visual/áudio limitada conforme acima.

## 10. Recomendações

1. Corrigir `P-006`: atualizar `specs/038-gerador-anuncios-visuais/` (FR-024/FR-025/SC-003, plano, quickstart, contratos, research, analysis, tasks) e `README.md` para citar os 9 modelos ou referenciar a SPEC 042.
2. Após a correção, revalidar `P-006` e `T038-066` conforme `06-revalidacao.md`.
3. Opcional: medir tempos de prévia e arte no aparelho com os novos modelos e revisar as 6 imagens restantes.

## 11. Conclusão

**Classificação final da rodada 2:** `REPROVADA`

Pelo critério objetivo do procedimento, há 1 cenário obrigatório `REPROVADO` (`T038-066`, documentação) e 1 problema `Baixa`/`P3` aberto (`P-006`). Todos os demais cenários (83/84) foram aprovados com evidência, incluindo os 9 modelos, as 18 combinações de formato, a troca sem perda de dados, a persistência sem migração, o backup/restauração e a regressão de anúncios. Não há problema `Crítica`, `Alta` ou `Média`. Após corrigir `P-006` e revalidar, a classificação esperada é `APROVADA`.

## Adendo de revalidação da Rodada 2 — 2027-01-01 (P-006)

Com autorização do responsável («autorizo a correção de P-006»), a documentação foi corrigida:

- `specs/038-gerador-anuncios-visuais/spec.md`: FR-024 e FR-025 com os 9 modelos individuais + Lote no lote e descrição visual dos 6 novos; SC-003 com «nove modelos».
- `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `contracts/ad-format.md`, `research.md`, `analysis.md` e `tasks.md`: listas de modelos, contagem de modelos/formatos e seções de identidade visual atualizadas com referência à SPEC 042.
- `README.md`: linha de Anúncios com os 9 modelos individuais + Lote.

**Revalidação (`EV-034`):** busca textual sem menções residuais a 3/4 modelos; `:tools:manualgen:test` (22 testes) e `HelpContextualCoverageTest` (6 testes) aprovados — 28 testes, 0 falhas.

**Problemas:** `P-006` `CORRIGIDO` / `REVALIDADO_OK`; `P-001`…`P-006` todos revalidados; nenhum problema aberto.

**Cobertura:** 84 cenários — 84 `APROVADO` (100%), 0 `REPROVADO`, 0 pendentes; cobertura de execução 100%; taxa de aprovação 100%.

**Classificação final da rodada 2:** `APROVADA`

Critérios objetivos atendidos: 100% dos cenários obrigatórios `APROVADO` com evidência; zero problemas `Crítica`, `Alta`, `Média` ou `Baixa` abertos. Permanecem as limitações documentadas: TalkBack falado não exercitado, contraste dos novos chips reaproveitado do tema, desempenho medido em JVM/Robolectric, 6 imagens não inspecionadas individualmente e suíte instrumentada completa do app não reexecutada.
