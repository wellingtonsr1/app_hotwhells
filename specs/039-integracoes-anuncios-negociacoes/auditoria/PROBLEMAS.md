# Problemas e divergências — SPEC 039 (auditoria, Etapa 1)

Data: 2026-12-29. Análise estática, sem correções. Severidade: Alta (bloqueia aceite), Média (risco funcional/rastreabilidade), Baixa (ajuste documental/menor).

## Divergências de implementação

| ID | Sev. | Requisito | Descrição | Evidência | Impacto |
|---|---|---|---|---|---|
| P-001 | Média | FR-601, FR-624, data-contract | Caminho antigo de encerramento sem motivo ainda existe no ViewModel e na tela: `onRequestStatus(ad, CLOSED/WITHDRAWN)`, `confirmClosed`/`onConfirmClosed` e diálogo «Negociação concluída». A UI atual não oferece as transições (`statusTransitions` não lista CLOSED/WITHDRAWN), mas uma chamada ao ViewModel grava status encerrado via `updateStatus` sem motivo, data ou histórico; o teste `AdsListViewModelTest.reservar muda direto e concluir pede confirmacao` ainda valida esse caminho. | `AdsListViewModel.kt` linhas 104–125 e 277–290; `AdsListScreen.kt` 277–290 e 603–606; `AdsListViewModelTest.kt` | Risco de encerrado legado espúrio por regressão ou reuso do VM; código morto na UI |
| P-002 | Média | FR-609, Q3, NFR-608 | Se o exemplar tem negociação ativa de tipo diferente do motivo escolhido no anúncio (ex.: anúncio → Vendido, negociação ativa TRADE), a tela de negociação exibe o título/contexto «Encerrar anúncio como vendido», conclui a troca (o hook grava TRADED) e o retorno mostra «Anúncio encerrado como vendido.» (a mensagem vem de `closeReason`, não do tipo real). | `NegotiationViewModel.kt` (`preselectType` sai se há ativa); `NegotiationScreen.kt` 91–95 e 119–121; `AppNavHost.kt` 835–849; `DuplicateRepositories.kt` (`closeTrade` → TRADED) | Mensagem/título divergentes do motivo gravado; usuário pode concluir tipo diferente do que escolheu sem aviso |
| P-003 | Baixa | FR-624, data-contract, R-039-05 | `closeAd` grava descrição também em `GAVE_UP` (`description = if (reason == OTHER) cleanDescription else cleanDescription` — ramos iguais). O data-contract diz `GAVE_UP → nulo`; a spec/data-model aceitam descrição complementar opcional nos demais motivos. | `AdvertisementRepositoryImpl.kt` (`closeAd`), `contracts/data-contract.md` (`GAVE_UP` nulo na transação) | Documento e código divergem; a UI não envia descrição para GAVE_UP, mas o repositório aceita |
| P-004 | Média | NFR-607 | ViewModels classificam erros por `reason.contains(...)` em texto livre (`fora do acervo`, `não existe`, `lote`, `Informe a descrição`, `200 caracteres`) em vez de código/enum tipado. | `AdsListViewModel.kt` (`shareError`, `reactivationError`, `closeError`); `AdEditorViewModel.kt` 713–719 | Mensagem de UI frágil a mudança de texto; erros não são plenamente tipados |
| P-005 | Baixa | FR-622, R-039-07 | Compartilhamento de anúncio CLOSED/WITHDRAWN é bloqueado pelo status em memória (`AdsListViewModel.onShare`, `AdEditorViewModel.runFinal`) sem chamar `validateShare`; a revalidação no domínio fica só para anúncios ativos. Efeito prático é conservador (não abre seletor). | `AdsListViewModel.kt` (`onShare`); `AdEditorViewModel.kt` 648–657 | Divergência formal de FR-622; estado em memória desatualizado (anúncio reativado em outra tela) bloqueia indevidamente até o refresh do Flow |
| P-006 | Baixa | FR-623 | No bloqueio de compartilhamento, o editor não oferece ação **Reativar** (apenas mensagem); a lista oferece Reativar para encerrados. | `AdEditorViewModel.kt` 648–657 e 708–728; `AdEditorScreen.kt` (sem ação de reativar) | Contrato pede explicar e oferecer Reativar |
| P-007 | Baixa | FR-618, FR-620, ui-contract | Mensagens de bloqueio na UI são genéricas («um exemplar do anúncio está fora do acervo / não existe mais») e não identificam o exemplar ofensor nem o status; o repositório gera mensagem com código do exemplar, mas o ViewModel descarta e usa string fixa. | `AdvertisementRepositoryImpl.kt` (`reactivationMessage`, `shareMessage`); `AdsListViewModel.kt` (`reactivationError`, `shareError`); `strings.xml` 2272–2276 | Contrato pedia identificação do impedimento |
| P-008 | Baixa | FR-620, ui-contract | `validateShare` retorna o mesmo texto «Este anúncio está encerrado…» para CLOSED e WITHDRAWN; o contrato tem texto próprio para WITHDRAWN («retirado de circulação»). A lista usa o texto próprio antes de chamar o repositório. | `AdvertisementRepositoryImpl.kt` (`shareMessage` NOT_ACTIVE) | Consistência de mensagem em chamadas diretas (editor/outros) |
| P-009 | Baixa | FR-625, ui-contract | Histórico de encerramentos mostra vínculo genérico «Venda concluída» / «Troca concluída», sem o valor («Venda concluída · R$ …») pedido no ui-contract; `closuresFor` não carrega dados da negociação. | `AdClosureDialogs.kt` (`AdClosureHistoryDialog`); `AdvertisementRepositoryImpl.kt` (`closuresFor`) | Informação de vínculo incompleta no histórico |
| P-010 | Baixa | data-contract, FR-603 | Em `closeSale`, o anúncio recebe `closed_at = closedAtMillis` (data da venda informada pelo usuário, início do dia; ou agora se vazia). O data-contract define `closed_at = now`. Na troca, usa o instante atual. | `DuplicateRepositories.kt` (`closeSale` chama `closeActiveAdsForExemplar(closedAtMillis = closedAt)`); `contracts/data-contract.md` | Data/hora do encerramento pode divergir do instante real e do contrato; é coerente com a data da negociação |
| P-011 | Média | SC-601, FR-603/604/634 | **Confirmado em E2.** No app, «lançamento financeiro» é derivado: `FinanceDao.observeDisposals` lista negociações `CLOSED` (venda e troca; troca com `amount` nulo); a tabela `movement` é de localização (FR-091) e não tem relação. `closeSale` grava 1 negociação CLOSED e `FinanceRepositoryTest."vendas e trocas concluidas ficam fora do investimento e no historico"` cobre venda com valor e troca sem valor. Não há assert de `observeDisposals` no fluxo iniciado pelo anúncio. | `FinanceDao.kt` (`observeDisposals`); `FinanceRepositoryTest.kt` linhas 153–195; `DuplicateRepositories.kt` (`closeSale`); `NegotiationRepositoryTest` | Terminologia da spec ambígua (sem tabela financeira própria); critério atendido pelo mecanismo único de negociação CLOSED; falta assert direto no fluxo do anúncio |
| P-012 | Baixa | FR-630, SC-604 | **Confirmado em E2.** Rollback por falha injetada só está coberto para a venda (`NegotiationRepositoryTest.falha no encerramento automatico desfaz a conclusao inteira`). Não há teste de rollback para `closeAd` (T039-096) nem para reativação (T039-130). | `AdvertisementRepositoryImplTest` (17 testes, sem falha injetada); `NegotiationRepositoryTest` | Cobertura parcial de SC-604 |
| P-013 | Baixa | FR-639/T056 | `README.md` não menciona a SPEC 039, embora T056 esteja marcado [x]. `docs/continua.md` e `docs/encerramento-spec-038.md` mencionam. | `grep` em `README.md`, `docs/dependencias.md` | Rastreabilidade documental |
| P-014 | Baixa | NFR-604 | O diálogo valida descrição obrigatória e limite de 200 caracteres na UI (usa `AdvertisementRules.MAX_CLOSURE_DESCRIPTION`, mas repete a lógica de trim/obrigatoriedade). O repositório revalida. | `AdClosureDialogs.kt` passo 1 | Aceitável como UX; registrar duplicação leve |
| P-015 | Baixa | T026, T031, T041, T057, T059 | Tarefas marcadas [x] sem evidência completa: fluxo instrumentado de **Trocado** concluindo (T026) e de recebido inválido; fluxo instrumentado de **troca pela ficha** (T031); conclusão instrumentada de **lote** (T041); T057 sem paisagem/tema/dobra/TalkBack; T059 com registro verde anterior à alteração visual do diálogo. | `AdClosureFlowTest.kt` (5 testes, lote só chega à tela de negociação); `ExemplarAdAutoCloseFlowTest.kt` (só venda); `AdClosureAccessibilityTest.kt`; `validacao-manual.md` | Rastreabilidade tarefa → evidência |
| P-016 | Média | FR-603, FR-635, T039-036 | Na conclusão da venda pelo anúncio, valor vazio bloqueia a gravação, mas a mensagem de erro (`negotiation_value_required`: «Informe o valor recebido para concluir a venda.») não aparece durante o diálogo: o estado `message` é consumido pela tela de negociação, que fica atrás do diálogo; o usuário não vê causa do bloqueio. | `NegotiationViewModel.onCloseSale`; `NegotiationScreen` (Snackbar atrás do diálogo); evidências `g1-ad1-venda-valor-vazio.png` e `-2.png` (manual, E2 funcional). | T039-036 REPROVADO; UX sem retorno visível no passo de venda |

## Divergências documentais (entre artefatos da SPEC 039 e specs 007/038)

| ID | Documentos | Descrição |
|---|---|---|
| D-01 | `data-model.md` x `contracts/data-contract.md` x `research.md` | Descrição em `GAVE_UP`: data-model e FR-624 dizem descrição complementar opcional nos demais motivos; data-contract e R-039-05 dizem `GAVE_UP → nulo`. |
| D-02 | `spec.md` (SC-601, FR-603) x `contracts/data-contract.md` x SPEC 007 | «Movimentação financeira/lançamento financeiro existente» não é entidade própria; na E2 confirmou-se que corresponde à negociação `CLOSED` em `observeDisposals` (FR-087, `FinanceController`); a spec usa «movimentação» para venda e nega para troca, mas a troca também aparece em `observeDisposals` (sem valor). Ver P-011. |
| D-03 | `data-model.md`/`data-contract.md` x código | `closed_at` do anúncio: contrato diz `agora`; código usa a data da venda informada (venda) e agora (troca) (ver P-010). |
| D-04 | `contracts/ui-contract.md` x código | Strings propostas (`ads_close_reason_other_hint`, `ads_close_confirm_action_gave_up`, `ads_close_confirm_action_other`, `ads_closure_reason_sold`, ..., `ads_close_saved_running`) diferem em nome das usadas (`ads_close_reason_other_field`, `ads_close_confirm_action_close`, `ads_closure_reason_sold_label`, `ads_close_saved_running`); sem impacto funcional. |
| D-05 | `contracts/ui-contract.md` x código | Histórico sem valor do vínculo (P-009); mensagens de bloqueio sem exemplar/status (P-007); texto de WITHDRAWN no repositório (P-008); editor sem Reativar (P-006). |
| D-06 | `.specify/memory/constitution.md` | Constituição localizada fora de `specs/`; nenhuma divergência de conteúdo identificada nos artigos citados pelo plano. |
| D-07 | `tasks.md` x testes | Tarefas [x] sem teste equivalente completo (P-015) e `validacao-manual.md` com pendências manuais (TalkBack/aparelho físico). |
| D-08 | `spec.md` (Status: aguardando autorização de implementação) | Cabeçalho de `spec.md` ainda diz «aguardando aprovação do relatório consolidado antes de qualquer implementação», apesar de a implementação já existir no working tree (não commitada). Atualizar status documental em etapa autorizada. |

## Riscos identificados

> Atualização E3 (2026-12-29): novos riscos R-11 (sem restrições únicas de banco para negociação ativa/eventos/closure; prevenção na app) e R-12 (sem teste de concorrência real); P-012 confirmado (sem teste automatizado de rollback em closeAd/reativação; simulação SQL aprovada); T039-002 e T039-186 aprovados em execução; migração 6→7 validada em bancos descartáveis (vazio, com dados, falha com rollback).

> Atualização E2 funcional (2026-12-29): P-016 identificado em execução manual; P-002 (negociação ativa de tipo divergente) permanece sem teste de execução; T039-036 reprovado.

> Atualização E2 (2026-12-29): P-011 e P-012 confirmados; R-04/R-05 mantidos como lacunas de teste; P-002 confirmado por inspeção (sem teste de tipo divergente).

| Risco | Descrição | Mitigação sugerida (E2–E4) |
|---|---|---|
| R-01 | Mensagem/motivo divergente com negociação ativa de outro tipo (P-002) | Criar cenário e teste que valide tipo ativo vs closeReason; decidir bloqueio ou aviso |
| R-02 | Caminho antigo de encerramento sem motivo ainda ativo no VM (P-001) | Teste de regressão que garanta ausência de `updateStatus(CLOSED/WITHDRAWN)` pela UI e revisar remoção |
| R-03 | Classificação de erro por texto (P-004) | Cobertura de mensagens nos testes e considerar código tipado em etapa autorizada |
| R-04 | «Movimentação financeira» sem evidência (P-011) | Definir entidade e cobrir com teste |
| R-05 | Rollback só coberto na venda (P-012) | Testes de falha injetada em closeAd e reativação |
| R-06 | Fluxos instrumentados ausentes (Trocado/lote/troca pela ficha) (P-015) | Completar testes E3 |
| R-07 | Acessibilidade/responsividade não manual (TalkBack, paisagem, dobra, tema) | Executar E4 com registro |
| R-08 | Estado em memória para bloqueio de compartilhamento (P-005) | Cobertura de estado desatualizado |
| R-09 | Tarefas/documentos marcados concluídos sem evidência atualizada (P-013/P-015/D-08) | Reconciliar status ao final da E4 |
| R-10 | Implementação não commitada (86 entradas) sobre `main` | Preservar; não commitar sem autorização; registrar hash antes/depois das etapas |
| R-11 | Duplicidade de negociação ativa/eventos/closure sem restrição única no schema; mitigada por checagem de status na app | Manter testes de idempotência; avaliar índices únicos parciais em etapa autorizada |
| R-12 | Sem teste automatizado de concorrência simultânea (T039-164) | Criar cenário/teste em etapa autorizada |


## Atualização E4 — novo problema e classificação de severidade

> Atualização E4 (2026-12-29): P-017 identificado em execução manual (diálogo de encerramento fechado ao girar a tela). Classificação de severidade consolidada no `RELATORIO-FINAL.md`.

### P-017 — Diálogo de encerramento fechado ao girar a tela ou mudar fonte

- **Identificador:** P-017.
- **Severidade:** Baixo.
- **Descrição:** O estado dos diálogos de encerramento (individual e em lote) e do histórico é mantido com `remember`, não `rememberSaveable`, em `AdsListScreen.kt` (linhas 92–95). Quando a Activity é recriada (rotação, mudança de fonte), o diálogo fecha e o fluxo volta à lista; seleção de motivo e descrição em edição são perdidas.
- **Requisito afetado:** FR-636 (preservação de estado na recriação) / T039-205.
- **Passos para reprodução:** 1) Abrir Meus anúncios; 2) tocar em Mais ações → Encerrar anúncio; 3) girar a tela (ou alterar tamanho da fonte); 4) observar a tela.
- **Resultado esperado:** diálogo e conteúdo digitado preservados após a recriação.
- **Resultado obtido:** diálogo desaparece; lista reaparece sem contexto do fluxo.
- **Evidências:** `evidencias-etapa3/e4-dialogo-paisagem.png` (diálogo reaberto em paisagem) e observação registrada na E4; código `AdsListScreen.kt:92-95`.
- **Impacto:** baixo/médio (perda de contexto do fluxo em rotação; sem perda de dados gravados).
- **Sugestão de correção (não implementar nesta auditoria):** usar `rememberSaveable` para `closeAd`, `batchAd`, `batchReason` e `historyAd` (ou manter o estado no ViewModel).

### Classificação de severidade dos problemas (final)

| Severidade | Problemas |
|---|---|
| Crítico | nenhum |
| Alto | P-002 |
| Médio | P-001, P-004, P-011, P-016 |
| Baixo | P-003, P-005, P-006, P-007, P-008, P-009, P-010, P-012, P-013, P-014, P-015, P-017 |

Descrições, requisitos, reprodução, resultados, evidências, impacto e sugestão de correção por problema estão nas seções P-001 a P-017 e no consolidado do `RELATORIO-FINAL.md`.


## Correções aplicadas (2026-12-29)

- Corrigidos: P-001, P-002, P-012, P-016, P-017 e D-08.
- Permanecem abertos (não corrigidos nesta rodada): P-003, P-004, P-005 (há revalidação em `validateShare`), P-006 a P-011, P-013 a P-015 e riscos R-01 a R-12 (reavaliar após as correções).


## Verificação manual das correções (2026-12-29)

- P-002, P-016 e P-017 verificados no AVD `diecast_test` (EVIDENCIAS.md seção 20; capturas `e5-fix-*.png`). Cenários T039-035, T039-036 e T039-205 passam a APROVADO.
- P-001, P-012 e D-08 confirmados por testes/build (ver seção «Correções aplicadas»). Permanem abertos: P-003, P-004, P-005, P-006 a P-011, P-013 a P-015.


## Correções aplicadas 2 (2026-12-29)

- P-004: classificação por texto substituída por `DomainError.Validation.tag` (`ValidationTag`) em `DomainError.kt`, `AdvertisementRepositoryImpl`, `AdsListViewModel`, `AdEditorViewModel` e helper `AdErrorMessages.kt`.
- P-007: bloqueios de exemplar fora do acervo exibem o código do exemplar ofensor (`ads_share_blocked_out_of_collection_code`, `ads_reactivate_blocked_not_owned_code`), via `detail` no erro tipado.
- P-008: `validateShare` diferencia CLOSED («encerrado») de WITHDRAWN («retirado de circulação»), com tags próprios e teste `P-008`.
- P-009: `AdvertisementClosure.linkedAmountCents` preenchido em `closuresFor`; histórico exibe «Venda/Troca concluída · R$ …»; teste `P-009` adicionado; T039-179 aprovado.
- P-011: definição de «lançamento financeiro» registrada em `validacao-manual.md` (negociação CLOSED derivada em `observeDisposals`; `movement` é localização).
- P-013: `README.md` passou a citar a SPEC 039 e o relatório final.
- P-015: `tasks.md` reconciliado — T026, T031, T041 e T057 voltaram a `[ ]` com a lacuna anotada; T059 mantido `[x]` com evidência da suíte completa; T061 atualizado em `validacao-manual.md`.
- Testes: unitários completos verdes (`.tools/fix2-unit.log`); 12 instrumentados verdes no AVD (`AdClosureAccessibilityTest`, `AdClosureFlowTest`, `AdShareBlockedFlowTest`, `ExemplarAdAutoCloseFlowTest`; `.tools/fix2-instrumented.log`).
- Abertos nesta rodada: P-003, P-005 (revalidação já existe em `validateShare`), P-006, P-010, P-014 e R-07/R-11/R-12.


## Correções aplicadas 3 (2026-12-29)

- P-003: `closeAd` grava `closure_description` apenas para `OTHER`; `GAVE_UP` grava nulo, conforme o data-contract. Teste `P-003` adicionado.
- P-005: `onShare` da lista deixou de bloquear pelo status em memória e sempre chama `validateShare` no repositório; o editor já revalidava. Fakes de teste atualizados para refletir o repositório.
- P-006: o editor agora mostra aviso para anúncio `CLOSED`/`WITHDRAWN` e oferece a ação **Reativar** (`AdEditorViewModel.onReactivate`), com mensagem e erro tipados. Teste `P-006` adicionado.
- P-010: data-contract alinhado ao comportamento coerente: `closed_at` dos anúncios na venda = data da venda informada (na troca = agora).
- P-014: o diálogo de «Outro motivo» passou a usar `AdvertisementRules.validateClosure` do domínio em vez de repetir trim/obrigatoriedade/limite.
- Verificação: testes focados verdes; suíte unitária completa + `assembleDebug` verdes (`.tools/fix3-unit.log`); 12 instrumentados verdes no AVD (`.tools/fix3-instrumented.log`).
- Todos os problemas P-001 a P-017 estão corrigidos ou com definição registrada. Restam riscos R-07 (TalkBack/contraste/dobra/aparelho físico), R-11, R-12 e tarefas T026/T031/T041/T057 sem evidência completa.


## Nova rodada de revalidação (2026-12-31)

- O commit `228ded2` alterou arquivos envolvidos em P-001, P-002, P-004, P-005, P-006, P-007, P-008, P-009, P-016 e P-017. Pelo procedimento `06-revalidacao.md`, essas correções voltam a `NECESSITA REVALIDAÇÃO` até nova execução com evidência.
- P-003, P-010, P-011, P-012, P-013, P-014 e P-015 (documentação/testes) são reavaliados na execução.
- Riscos remanescentes sem alteração: R-07 (TalkBack/contraste/dobra/aparelho físico), R-11 (sem restrição única de banco) e R-12 (sem teste de concorrência simultânea).
- Nenhum problema novo identificado na análise estática desta etapa (Etapa 1, 2026-12-31).


## Etapa 2 da revalidação — problema novo (2026-12-31)

### P-018 — Testes instrumentados de negociação pela ficha falham após a oferta de comprovante (SPEC 040)

- **Identificador:** P-018.
- **Severidade:** Média. **Prioridade:** P1.
- **Requisito afetado:** SC-613 (regressão/qualidade); T039-234 (suíte instrumentada verde); T039-236 (regressão de negociação e Duplicados).
- **Descrição:** `ExemplarNegotiationFlowTest.abrirConcluirVendaPelaFichaAtualizaListaEDuplicados` e `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` esperam «Venda concluída.» logo após «Concluir». A SPEC 040 inseriu a oferta de comprovante («Negociação concluída» → «Emitir comprovante» / «Concluir sem comprovante») antes da mensagem. Os dois testes não foram atualizados e falham por timeout de 10 s.
- **Passos para reprodução:** executar os dois testes no AVD `diecast_test`; ou abrir ficha → Negociar → Abrir negociação → Concluir venda → informar valor → Concluir e observar o diálogo de oferta de comprovante.
- **Resultado esperado:** testes instrumentados existentes verdes (atualizados para tratar a oferta de comprovante, como `AdClosureFlowTest` e `ExemplarAdAutoCloseFlowTest`).
- **Resultado obtido:** 2 falhas determinísticas (`ComposeTimeoutException: Condition still not satisfied after 10000 ms`), confirmadas em repetição isolada.
- **Evidências:** `evidencias-revalidacao/EV-023-instrumentados-2026-12-31.log`, `EV-024-instrumentados-repeticao-falhas-2026-12-31.log`, `EV-025-resumo-etapa2-2026-12-31.txt`; EVIDENCIAS.md seção 22.
- **Impacto:** suíte instrumentada não verde; T039-234 e T039-236 ficam REPROVADOS. O comportamento exigido pela SPEC 039 (fechar anúncios, não forçar retorno) segue coberto por testes unitários e instrumentados verdes.
- **Sugestão de correção (não implementar nesta auditoria):** atualizar os dois testes para aguardar e tocar «Concluir sem comprovante» (ou «Emitir comprovante») antes de verificar «Venda concluída.».
- **Estado:** ABERTO (identificado na Etapa 2 da revalidação, 2026-12-31).
- **Teste relacionado:** `ExemplarNegotiationFlowTest`, `ExemplarNegotiationLifecycleTest`.


## Etapa 3 da revalidação — integridade (2026-12-31)

- Nenhum problema novo identificado. Migração 8→9, schema 9, FKs/vínculos, rollback e `row_version` validados em banco descartável (EV-027: 13 PASS / 0 FAIL) e pelos testes verdes da Etapa 2 (MigrationTest 15, DatabaseIntegrityTest 9, AdvertisementClosureBackupTest 5, BackupServiceTest 20, AdvertisementRepositoryImplTest 25, NegotiationRepositoryTest 16).
- **R-13 (Baixo, novo):** o `DROP TABLE advertisement` da `MIGRATION_8_9` dispara `ON DELETE CASCADE` e remove `advertisement_item`, `advertisement_payment` e `advertisement_closure` se a migração for executada com `foreign_keys = ON` (diagnóstico EV-026: 12 PASS / 1 FAIL). No app, o Room executa a migração no `onUpgrade` antes do `onOpen` (FKs desligadas; o `AppDatabase_Impl` liga FK no onOpen), então os dados são preservados — confirmado por `MigrationTest.migracaoV8ParaV9PermitePriceModeNuloSemPerderDados` e EV-027. **Sugestão (não implementar):** desligar a FK explicitamente na migração (ou evitar `DROP`/`CASCADE` com tabela auxiliar) para reduzir a dependência do comportamento do Room.
- Riscos mantidos: R-07 (manual), R-11 (sem índice único de banco), R-12 (sem teste de concorrência simultânea).


## Etapa 4 — revalidação manual e classificação (2026-12-31)

- **P-016 e P-017 revalidados manualmente** no AVD (EV-030, EV-033): erro inline de valor vazio e diálogo preservado com seleção após rotação. Estado: resolvidos/revalidados (fechados).
- **P-018 permanece ABERTO** (Média/P1, 2 testes instrumentados de negociação pela ficha falham — ver seção da Etapa 2).
- **Classificação final da nova rodada: REPROVADA**, pelo critério objetivo: cenários obrigatórios T039-234 e T039-236 REPROVADOS (SC-613 — suíte de regressão verde). Não há problema Crítico nem Alto e não há regressão funcional comprovada da SPEC 039; a falha está em testes desatualizados pela oferta de comprovante da SPEC 040.
- Riscos residuais: R-07 (TalkBack/contraste/dobra/aparelho físico), R-11, R-12, R-13.


## Correção e revalidação de P-018 (2026-12-31)

- **Data de correção:** 2026-12-31. **Data de revalidação:** 2026-12-31.
- **Correção autorizada («corrija»):** atualizados `ExemplarNegotiationFlowTest` e `ExemplarNegotiationLifecycleTest` para aguardar e tocar «Concluir sem comprovante» após «Concluir» (venda e troca), antes de verificar «Venda concluída.» / «Troca concluída.».
- **Revalidação:** 2 classes / 2 testes verdes (EV-034); 16 classes direcionadas / 47 testes verdes (EV-035), zero falhas.
- **Estado:** **CORRIGIDO / REVALIDADO** (fechado). T039-234 e T039-236 → `APROVADO` (histórico preservado).
- **Observação:** permanecem as ressalvas de acessibilidade manual (R-07) e os riscos R-11, R-12 e R-13; não há problema Crítico, Alto ou Médio aberto.
