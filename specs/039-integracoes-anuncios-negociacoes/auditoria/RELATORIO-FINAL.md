# Relatório Final — Auditoria da SPEC 039

**Data:** 2026-12-29
**Escopo:** integração entre anúncios e negociações (SPEC 039), com regressão das SPECs 007 e 038.
**Modo:** auditoria somente leitura. Nenhum código, spec, teste ou dado real foi alterado. Sem commit, push ou merge.
**Baseline Git:** branch `main`, commit `fd7446e`, 86 entradas locais preservadas.

## 1. Resumo executivo

A auditoria cobriu 250 cenários em 4 etapas: análise documental/estática (E1), testes unitários, de dados e funcionais (E2), transações, migração e integridade (E3) e interface, acessibilidade, regressão e consolidação (E4).

Resultado dos cenários:

| Status | Quantidade | Percentual |
|---|---:|---:|
| Aprovados | 161 | 64,4% |
| Reprovados | 4 | 1,6% |
| Parciais | 76 | 30,4% |
| Bloqueados | 0 | 0,0% |
| Não executados | 9 | 3,6% |
| **Total** | **250** | **100%** |

Não há problemas críticos. Há 1 problema alto (P-002), 4 médios (P-001, P-004, P-011, P-016) e 12 baixos. Os fluxos centrais (encerrar anúncio, vender/trocar, encerramento automático, histórico, backup, migração 6→7) funcionam com evidência de execução. Há ressalvas de divergência de tipo com negociação ativa (P-002), falta de mensagem para valor vazio na venda (P-016), perda de estado do diálogo em rotação (P-017), lacunas de testes (P-012, P-015, R-11, R-12) e cobertura manual incompleta de acessibilidade (TalkBack, contraste, dobra).

**Recomendação:** **aprovada com ressalvas**.

## 2. Escopo auditado

- SPEC 039: encerramento de anúncio com motivo (`SOLD`/`TRADED`/`GAVE_UP`/`OTHER`), retirada, reativação, encerramento automático por venda/troca, bloqueio de compartilhamento, histórico de encerramentos, integração com financeiro, backup, migração 6→7, acessibilidade e regressão.
- Requisitos relacionados das SPECs 007 (acervo/anúncios/lote) e 038 (ajuda contextual, backup/restauração).
- Fora de escopo: correções, novas funcionalidades, alteração de specs e decisões de produto.

## 3. Ambiente utilizado

- Linux; JDK 17 em `.tools/jdk-17`; Android SDK/ADB em `.tools/android-sdk`; Gradle do projeto.
- Emulador AVD `diecast_test` (API 36, `emulator-5554`), app `br.com.diecastcollector.debug` (APK debug), banco de teste descartável no AVD (alterado apenas com dados de teste por SQL via `run-as`).
- Verificações SQL e de migração em cópias descartáveis fora do repositório (`/tmp/audit039-e3/`), construídas a partir de `schemas/6.json` e `schemas/7.json`.
- Configurações de tela alteradas para os testes (tema escuro, paisagem, fonte 200%) e restauradas ao final (tema claro, retrato, fonte 1.0, rotação automática).
- Nenhum banco real foi usado.

## 4. Cobertura das quatro etapas

| Etapa | Conteúdo | Resultado principal |
|---|---|---|
| E1 | Leitura de spec/plano/tarefas/constituição, análise estática e matriz de 250 cenários | 250 cenários; P-001–P-015, D-01–D-08, R-01–R-10 |
| E2 | Suíte unitária/dados/VM (`1321` testes verdes, 0 falhas), 30 testes instrumentados verdes (12 + 18), 46 cenários manuais | 1321 verdes; P-016; T039-036 reprovado; P-011/P-012 confirmados |
| E3 | SQL em transações/concorrência, rollback, migração 6→7 (vazio, com dados, falha), integridade, estado inconsistente no app, avaliação de 14 classes de teste | A1–A6 ok; B1–B3 ok; P-012/P-002 confirmados; R-11/R-12 |
| E4 | Interface do anúncio, diálogos, contador/erro 200+ caracteres, menus CLOSED/WITHDRAWN, tema escuro, paisagem, fonte 200%, 360dp (teste), Financeiro, regressão e consolidação | P-017; 13 cenários executados/observados; 250 classificados |

## 5. Matriz consolidada

Classificação por cenário em `MATRIZ-TESTES.md` — seção «Matriz consolidada — Etapa 4». Resumo:

| Status | Quantidade | Percentual |
|---|---:|---:|
| Aprovados | 161 | 64,4% |
| Reprovados | 4 | 1,6% |
| Parciais | 76 | 30,4% |
| Bloqueados | 0 | 0,0% |
| Não executados | 9 | 3,6% |
| **Total** | **250** | **100%** |

- **Reprovados (4):** T039-035 (P-002), T039-036 (P-016), T039-179 (P-009), T039-205 (P-017).
- **Parciais (76):** execução parcial ou análise estática/SQL sem execução completa na UI (ex.: rollback em `closeAd`/reativação sem teste automatizado; TalkBack; contraste; dobra; 360dp/tablet sem captura manual).
- **Não executados (9):** T039-059 (recebido inválido na UI), 165 (interrupção do app), 207 (TalkBack), 208 (contraste), 221 (ordem de foco), 222 (dobra), 227 (README), 232 (ajuda de legado), 243 (offline). T039-024 (paisagem/tema/dobra) é Parcial: paisagem e tema escuro observados; dobra não testada.
- **Bloqueados:** nenhum.

## 6. Problemas encontrados

Classificação: Crítico / Alto / Médio / Baixo. Passos, resultados e sugestões completos em `PROBLEMAS.md`.

| ID | Sev. | Requisito | Descrição | Esperado × Obtido | Evidência | Impacto | Sugestão (não implementar) |
|---|---|---|---|---|---|---|---|
| P-001 | Médio | FR-601/602 | Caminho antigo `updateStatus(CLOSED/WITHDRAWN)` ainda existe no ViewModel | UI deve usar só `closeAd` × VM mantém caminho legado | Inspeção `AdsListViewModel`; E1/E2 | Médio (risco de regressão futura; UI não o chama) | Remover/encapsular caminho legado e teste de ausência |
| P-002 | Alto | FR-608/609 | Negociação ativa de tipo divergente segue sem aviso/bloqueio | Bloquear ou avisar × conclui/grava com tipo divergente | Inspeção + SQL E3; T039-035 | Alto (dado de negociação pode divergir da escolha) | Decidir regra (bloquear/avisar) e cobrir com teste |
| P-003 | Baixo | FR-606 | Descrição contrato x spec em GAVE_UP | Contrato × regra da spec | Inspeção | Baixo | Alinhar contrato/spec |
| P-004 | Médio | FR-635 | Erros classificados por texto em vez de código tipado | Erro pt-BR estável × classificação textual | Inspeção/testes | Médio | Usar código tipado |
| P-005 | Baixo | FR-620 | Bloqueio de compartilhamento por estado em memória | Estado atual × possível desatualização | Inspeção | Baixo | Revalidar no repositório |
| P-006 | Baixo | FR-604 | Recebido inválido sem validação em algum caminho | Validação na UI × | Inspeção; T039-059 não executado | Baixo | Validar na UI e testar |
| P-007 | Baixo | FR-616/617 | Reativação de lote com item fora do acervo não tem teste de UI | Bloqueio com mensagem × regra sem teste dedicado | E2 manual | Baixo | Teste de reativação de lote |
| P-008 | Baixo | FR-620 | Compartilhamento de lote encerrado sem teste de UI | Bloqueio × parcial | E1/E2 | Baixo | Teste de UI |
| P-009 | Baixo | FR-625/631 | Descrição/vínculo de `advertisement_closure` incompleto em alguns caminhos | Preencher todos os vínculos × sem valor em alguns casos | T039-179 | Baixo | Completar vínculo e testar |
| P-010 | Baixo | FR-628 | Divergência contrato-dados em backup (coerente) | Contrato × comportamento coerente | Inspeção/teste backup | Baixo | Alinhar documentação |
| P-011 | Médio | SC-601 | «Movimentação financeira» = negociação CLOSED em `FinanceDao.observeDisposals`; `movement` é localização | Definição explícita × não documentada | E2/E3/Financeiro E4 | Médio (ambiguidade de requisito) | Documentar definição |
| P-012 | Baixo | FR-630 | Sem teste automatizado de rollback em `closeAd` e reativação | Cobertura × só venda coberta | E2/E3 | Baixo | Criar testes de falha injetada |
| P-013 | Baixo | Doc | `tasks.md`/`spec.md` desatualizados quanto ao status | Rastreabilidade × desatualizado | E1 | Baixo | Reconciliar docs em etapa autorizada |
| P-014 | Baixo | Doc | `validacao-manual.md` com pendências manuais (TalkBack/aparelho físico) | Evidência completa × pendências | E1 | Baixo | Atualizar após execução em aparelho |
| P-015 | Baixo | Testes | Tarefas [x] sem teste equivalente completo | Rastreabilidade × lacuna | E1/E3 | Baixo | Completar testes |
| P-016 | Médio | FR-604/635 | Venda com valor vazio bloqueia sem mensagem visível | Mensagem de erro clara × botão bloqueado sem texto | E2 manual; T039-036 | Médio (usuário não entende o bloqueio) | Exibir mensagem de erro no campo/botão |
| P-017 | Baixo | FR-636 | Diálogo de encerramento fecha ao girar tela/mudar fonte | Estado preservado × diálogo fecha | `AdsListScreen.kt:92-95`; E4 | Baixo/médio (perda de contexto) | Usar `rememberSaveable` |

**Divergências documentais (D-01–D-08):** registradas em `PROBLEMAS.md`, sem alteração de specs.

## 7. Evidências

- `EVIDENCIAS.md` — seções 1 a 19.
- Logs: `.tools/audit039-etapa2-unit.log` (1321 verdes), `.tools/audit039-e2-funcional-targeted.log` (12 instrumentados), `.tools/audit039-e2-funcional-relacionados.log` (18 instrumentados).
- Capturas manuais: `auditoria/evidencias-etapa2/` (29 arquivos) e `auditoria/evidencias-etapa3/` (E3 + 11 capturas E4).
- Verificações técnicas E3: `evidencias-etapa3/transacoes-concorrencia.txt`, `migracao-6-7.txt`.
- Scripts/auxiliares temporários: `/tmp/audit039-e3/run_e3.py`, `/tmp/s.py`, `/tmp/ui.py` (fora do repositório).

## 8. Testes bloqueados

Nenhum cenário bloqueado (0). Limitações de ambiente: TalkBack não disponível/inoperante no AVD sem janela; aparelho físico e tablet reais ausentes; dobra não testável no AVD; contraste não medido instrumentalmente.

## 9. Testes não executados (9)

T039-059 (fluxo instrumentado de recebido inválido na UI), T039-165 (interrupção do app), T039-207 (TalkBack), T039-208 (contraste), T039-221 (ordem de foco com leitor), T039-222 (dobra), T039-227 (README), T039-232 (ajuda contextual com texto de legado), T039-243 (offline). Também permanecem parciais os itens de UI sem teste automatizado/dedicado indicados na matriz (inclui 024 — paisagem/tema observados, dobra não).

## 10. Riscos remanescentes

- R-01 (P-002): divergência de tipo com negociação ativa sem regra validada em teste.
- R-02 (P-001): caminho antigo no ViewModel.
- R-03 (P-004): classificação de erro por texto.
- R-04 (P-011): definição de «movimentação financeira».
- R-05 (P-012): rollback sem teste em `closeAd`/reativação.
- R-06 (P-015): fluxos instrumentados ausentes (Trocado/lote/troca pela ficha; recebido inválido).
- R-07: acessibilidade/responsividade sem TalkBack/contraste/dobra/aparelho físico.
- R-08 (P-005): bloqueio de compartilhamento por estado em memória.
- R-09 (P-013/P-015/D-08): documentação/tarefas desatualizadas.
- R-10: implementação não commitada (86 entradas) sobre `main`.
- R-11: banco sem restrição única para negociação ativa/eventos/closure (prevenção na app).
- R-12: sem teste de concorrência simultânea (T039-164).

## 11. Regressões identificadas

**Nenhuma regressão funcional identificada.**
- Suíte unitária completa verde: 1321 testes (domain 292, data 542, app 487; `core:ui` sem testes), 0 falhas.
- Testes instrumentados das áreas relacionadas verdes (30): anúncios (inclui criação/edição/compartilhamento/lote), negociação, duplicados, ajuda/acessibilidade.
- Verificação manual E2/E4: Catálogo, Meus anúncios, detalhes, editor, negociação (venda/troca/cancelamento), histórico e Financeiro operam com dados corretos; Financeiro mostra 1 Venda (R$ 120,00) e 2 Trocas após os fluxos.
- Ressalva: regressão de áreas sem teste instrumentado dedicado (ex.: ajuda contextual em UI, offline, compartilhamento de lote) fica parcial (ver matriz e riscos).

## 12. Avaliação de conformidade com a SPEC 039

- **Conforme com evidência de execução:** encerramento por motivo (SOLD/TRADED/GAVE_UP/OTHER), encerramento automático de anúncios por venda/troca (inclui lote), retirada/reativação, bloqueio de anúncio encerrado/retirado/exemplar fora do acervo, histórico de encerramentos (AD-4), exclusão de ações antigas na UI, migração 6→7 com rollback, integridade após operações, backup com dados de encerramento, integração financeira via negociações CLOSED, contador/erro de 200 caracteres, estados de tela iniciais.
- **Parcialmente conforme:** validação de tipo com negociação ativa (P-002), mensagem de valor vazio na venda (P-016), preservação de estado em recriação (P-017), cobertura de testes de rollback/concorrência (P-012/R-12), acessibilidade manual (TalkBack/contraste/dobra não executados), responsividade dobra/tablet sem captura manual, ajuda contextual de legado (T039-232).
- **Não conforme / divergente:** T039-035 (P-002), T039-036 (P-016), T039-179 (P-009), T039-205 (P-017); documentação de status desatualizada (P-013/D-08).

## 13. Recomendação

**Aprovada com ressalvas.**

Fundamento: 161 de 250 cenários (64,4%) aprovados com evidência de execução; 76 parciais (30,4%), majoritariamente por lacunas de testes/ambiente; 9 não executados (3,6%) e 4 reprovados (1,6%); nenhum crítico e nenhum bloqueado. Os fluxos principais e a migração estão funcionais e sem regressões funcionais identificadas. As ressalvas são P-002 (alto), P-016/P-001/P-004/P-011 (médios), P-017 e demais baixos, além de lacunas de cobertura manual de acessibilidade/responsividade.

Qualquer correção ou implementação depende de aprovação expressa do responsável. Não alterar código, specs ou testes sem essa autorização.


## Adendo — Correções autorizadas (2026-12-29)

Após aprovação do responsável, foram aplicadas correções para P-001, P-002, P-012, P-016, P-017 e D-08:
- P-001: caminho legado `updateStatus(CLOSED)` removido do VM/UI; bloqueio com mensagem `ads_close_use_action`.
- P-002: aviso em pt-BR (`ads_close_nav_mismatch`) na tela de negociação quando o motivo escolhido difere do tipo da negociação ativa reaproveitada.
- P-012: testes de rollback para `closeAd` (falha no insert de closure) e reativação (falha no update).
- P-016: validação inline no diálogo de venda (valor vazio/inválido, data inválida) sem fechar o diálogo.
- P-017: diálogos de encerramento/histórico reconstruídos por ids em `rememberSaveable`.
- D-08: status de `spec.md` atualizado para implementação no working tree.

Verificações: `AdvertisementRepositoryImplTest`, `AdsListViewModelTest`, `NegotiationViewModelAdCloseTest` verdes; build debug e compilação de androidTest verdes; 9 testes instrumentados (`AdClosureAccessibilityTest`, `AdClosureFlowTest`) verdes no AVD. Não houve verificação manual de UI após as correções (emulador não abriu o app na última tentativa); revisar visualmente o diálogo de venda vazio, o aviso de tipo divergente e a rotação com diálogo aberto.


## Adendo 2 — Fechamento pós-correções (2026-12-29)

- P-002, P-016 e P-017 verificados manualmente no AVD: aviso de tipo divergente exibido; erro inline de valor vazio exibido sem fechar o diálogo; diálogo de encerramento preservado após rotação (capturas `evidencias-etapa3/e5-fix-*.png`, EVIDENCIAS.md seção 20).
- Matriz consolidada atualizada: **164 aprovados (65,6%), 1 reprovado (0,4%), 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%), total 250**.
- Único reprovado remanescente: T039-179 (P-009, baixo, vínculo sem valor em `advertisement_closure`).
- Verificação automatizada: suíte unitária completa registrada em `.tools/final-unit.log`; testes instrumentados de encerramento (`AdClosureAccessibilityTest`, `AdClosureFlowTest`) verdes após as correções.
- Recomendação mantida: **aprovada com ressalvas** (sem problemas críticos; P-009 e itens P-003/P-004/P-006 a P-015 permanecem abertos; lacunas de acessibilidade manual e de testes R-11/R-12).


## Adendo 3 — Segunda rodada de correções (2026-12-29)

- P-004 (erros tipados com `ValidationTag`), P-007 (código do exemplar ofensor na mensagem), P-008 (texto próprio para WITHDRAWN no repositório), P-009 (valor da negociação no histórico), P-011 (definição documentada), P-013 (README cita a SPEC 039) e P-015 (tarefas reconciliadas; T026/T031/T041/T057 em aberto com lacuna anotada).
- T039-179 passou a APROVADO; matriz final: **165 aprovados (66,0%), 0 reprovados, 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%), total 250**.
- Verificação: suíte unitária completa verde e 12 instrumentados verdes no AVD.
- Itens ainda abertos: P-003, P-005, P-006, P-010, P-014; riscos R-07 (TalkBack/contraste/dobra/aparelho físico), R-11 e R-12; tarefas T026/T031/T041/T057 sem evidência completa.
- Recomendação mantida: **aprovada com ressalvas** (nenhum problema crítico/alto; ressalvas documentais, acessibilidade manual e lacunas de testes).


## Adendo 4 — Terceira rodada de correções (2026-12-29)

- P-003 (GAVE_UP sem descrição, conforme contrato), P-005 (`onShare` sempre revalida no repositório), P-006 (ação **Reativar** no editor para anúncio encerrado/retirado), P-010 (data-contract alinhado à data da venda) e P-014 (diálogo usa a validação do domínio).
- Verificação: suíte unitária completa e build debug verdes; 12 instrumentados verdes no AVD. Ver `.tools/fix3-unit.log` e `.tools/fix3-instrumented.log`.
- Todos os problemas P-001 a P-017 foram corrigidos ou documentados. Permanecem como ressalvas: R-07 (TalkBack/contraste/dobra/aparelho físico), R-11, R-12 e as tarefas T026/T031/T041/T057 sem evidência instrumentada completa (P-015).
- Recomendação mantida: **aprovada com ressalvas**; sem problemas críticos, altos ou médios abertos.


## Adendo 5 — Nova rodada de revalidação AFTC (2026-12-31)

- **Identificação:** AFTC da SPEC 039 — nova rodada de revalidação (procedimento AFTC v1.1), no diretório original `specs/039-integracoes-anuncios-negociacoes/auditoria/`, sem recriação.
- **Baseline:** branch `main`, HEAD `228ded2` (2026-12-31); baseline da auditoria anterior `d0d20a3`. Working tree preservado; nenhum código, spec ou teste alterado nas etapas.
- **Escopo:** revalidar a integração anúncios↔negociações após o commit `228ded2` (SPEC 040 — comprovantes; SPEC 038 — anúncios de troca pura). Origem dos ajustes na 039 confirmada pelo responsável em 2026-12-31.
- **Etapas:** E1 análise de impacto (EV-021); E2 suíte unitária, instrumentados e revalidação manual de P-016/P-017 (EV-022 a EV-025, EV-029 a EV-033); E3 integridade/migração 8→9 em banco descartável (EV-026 a EV-028); E4 UX/acessibilidade/regressão/consolidação.
- **Contagens finais (matriz de 250 cenários):** APROVADO 163 (65,2%), REPROVADO 2 (0,8%), PARCIAL 76 (30,4%), BLOQUEADO 0, NÃO EXECUTADO 9 (3,6%). Total aplicável 250; cobertura de execução 66,0%; taxa de aprovação 65,2%.
- **Execução:** suíte unitária completa com 2095 execuções verdes (domain 341, data 1230, app 524; 0 falhas); instrumentados direcionados 45/47 verdes (16 classes); P-016 e P-017 revalidados manualmente; migração 8→9 e integridade com 13 PASS / 0 FAIL no caminho do app.
- **Problemas:** P-001 a P-017 corrigidos/documentados na rodada anterior e revalidados (testes verdes; P-016/P-017 manual). **P-018 ABERTO (Média/P1):** `ExemplarNegotiationFlowTest.abrirConcluirVendaPelaFichaAtualizaListaEDuplicados` e `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` falham (timeout) porque esperam «Venda concluída.» sem tratar a oferta de comprovante da SPEC 040.
- **Riscos residuais:** R-07 (TalkBack/contraste/dobra/aparelho físico), R-11 (sem índice único de banco), R-12 (sem teste de concorrência simultânea), R-13 (migração 8→9 depende de FK desligada no onUpgrade; sem impacto no app).
- **Classificação final: REPROVADA.** Critério objetivo do procedimento: cenários obrigatórios T039-234 (suíte instrumentada verde) e T039-236 (regressão de negociação e Duplicados), vinculados a SC-613, REPROVADOS por P-018. Não há problema Crítico nem Alto e não há regressão funcional comprovada da SPEC 039; a reprovação decorre de testes instrumentados desatualizados pela oferta de comprovante da SPEC 040.
- **Recomendação:** corrigir P-018 (atualizar os dois testes para aguardar e tocar «Concluir sem comprovante» ou «Emitir comprovante» antes de verificar «Venda concluída.», como em `AdClosureFlowTest` e `ExemplarAdAutoCloseFlowTest`) e reexecutar os testes instrumentados; em seguida revalidar pelo procedimento `06-revalidacao.md`. As demais pendências (R-07) exigem validação manual futura. Nenhuma correção nesta auditoria sem autorização expressa.


## Adendo 6 — Correção de P-018 e revalidação (2026-12-31)

- **Autorização:** «corrija» do responsável, após a recomendação do Adendo 5.
- **Correção:** `ExemplarNegotiationFlowTest` e `ExemplarNegotiationLifecycleTest` passaram a aguardar e tocar «Concluir sem comprovante» após «Concluir» (venda e troca), antes de verificar «Venda concluída.» / «Troca concluída.». Nenhum código de produção foi alterado.
- **Revalidação:** EV-034 (2 classes, 2 testes verdes) e EV-035 (16 classes, 47 testes verdes, zero falhas). **P-018 → CORRIGIDO/REVALIDADO.** T039-234 e T039-236 → `APROVADO`.
- **Contagens finais:** APROVADO 165 (66,0%), REPROVADO 0, PARCIAL 76 (30,4%), BLOQUEADO 0, NÃO EXECUTADO 9 (3,6%), total 250; cobertura de execução 66,0%; taxa de aprovação 66,0%.
- **Classificação final da nova rodada: APROVADA COM RESSALVAS.** Cenários obrigatórios aprovados (inclusive T039-234 e T039-236); zero problemas Críticos/Altos abertos. Ressalvas: itens manuais de acessibilidade/responsividade (R-07), cenários parciais/não executados e riscos R-11, R-12 e R-13.
- **Recomendação:** encerrar a revalidação e manter as ressalvas e riscos registrados. Sem commit, push ou merge.
- **Encerramento:** decidido pelo responsável em 2026-12-31 (opção 1 — encerrar como está). Auditoria encerrada, sem ações pendentes.
