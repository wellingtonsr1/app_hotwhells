# PROGRESSO — Auditoria da SPEC 039

## Controle

- **Data e hora**: 2026-12-29 (após Etapa 3 — testes avançados) (-03)
- **Branch / commit**: `main` / `fd7446e` (alterações locais preservadas; 86 entradas no `git status`)
- **Etapa atual**: Etapa 3 de 4 — **testes avançados, transações e integridade** — CONCLUÍDA (aguardando autorização expressa para a Etapa 4)
- **Etapa 4**: não iniciada

## Atividades concluídas

### Etapa 1 — análise estática — concluída
Inventário funcional, matriz de 250 cenários (`T039-001` a `T039-250`), problemas P-001 a P-015, D-01 a D-08, R-01 a R-10, evidências e `RELATORIO-ETAPA1.md`.

### Etapa 2 — primeira rodada (suíte unitária/dados/ViewModel) — concluída
`BUILD SUCCESSFUL` com `--rerun-tasks`; 1321 testes, 0 falhas (domain 292, data 542, app 487; `core:ui` sem testes); log `.tools/audit039-etapa2-unit.log`; confirmação de P-011, P-002 e P-012; `AdValidationPerformanceTest` 1,262 s.

### Etapa 2 — testes funcionais completos (execução em ambiente isolado) — concluída
1. Ambiente: emulador `diecast_test` (API 36); app debug `br.com.diecastcollector.debug`; banco de teste isolado semeado via `sqlite3` (10 anúncios, 14 exemplares).
2. Testes instrumentados 039: 12/12 verdes, 0 falhas (`.tools/audit039-e2-funcional-targeted.log`).
3. Testes instrumentados relacionados (editor, Duplicados, ciclo de negociação pela ficha, disponibilidade): 18/18 verdes, 0 falhas (`.tools/audit039-e2-funcional-relacionados.log`).
4. Execução manual de UI com conferência de persistência no banco de teste: 46 cenários registrados (ver `MATRIZ-TESTES.md`, seção «Resultado da Etapa 2 — testes funcionais»), 29 capturas em `auditoria/evidencias-etapa2/`.
5. Fluxos executados: Vendido pelo anúncio; Trocado pelo anúncio em lote; Desisti; Outro motivo (validação vazia e gravação); Cancelar (motivo e confirmação); histórico/legado; reativação individual, legado e de lote (permitida e bloqueada); compartilhamento ativo e bloqueios (encerrado, exemplar vendido, lote parcial); troca pela ficha (encerramento automático de anúncio vinculado); comparação de fluxos; movimentação financeira (disposals).
6. Problema novo: **P-016** (venda com valor vazio bloqueia sem mensagem visível) → T039-036 REPROVADO.
7. Entregáveis: `MATRIZ-TESTES.md`, `EVIDENCIAS.md`, `PROBLEMAS.md`, `RELATORIO-ETAPA2.md`, este arquivo e `RETOMADA.md`.

### Etapa 3 — testes avançados, transações e integridade — concluída
1. Verificação técnica de transações (closeSale/closeTrade/closeAd/updateStatus), guarda por row_version, hooks e FK.
2. Simulações SQL em cópia descartável do banco de teste v7: concorrência/versão (A1), falha no closeAd (A2), falha por versão no exemplar no closeSale (A3), duplicidade de eventos sem guarda (A4), FK e integridade (A5/A6). Evidência: `evidencias-etapa3/transacoes-concorrencia.txt`.
3. Migração 6→7 em bancos descartáveis (vazio B1, com dados B2, falha no meio B3): estrutura, dados, legado nulo, índices parciais, FKs (SET NULL/CASCADE/RESTRICT), rollback. Evidência: `evidencias-etapa3/migracao-6-7.txt`.
4. Estados inconsistentes no app: motivo inválido (`BOGUS`) sem crash; menu de anúncio RESERVED com Encerrar anúncio. Capturas `e3-estado-inconsistente-lista.png` e `e3-menu-reserved.png`.
5. Integridade financeira e de lotes verificada no banco de teste v7; riscos R-11/R-12 registrados; 14 classes de teste avaliadas (verdes na E2).
6. Entregáveis: `RELATORIO-ETAPA3.md`, `MATRIZ-TESTES.md` (seção E3), `EVIDENCIAS.md` (seções 14–18), `PROBLEMAS.md`, este arquivo e `RETOMADA.md`.

## Atividade em execução

Nenhuma. Etapa 3 encerrada.

## Último cenário concluído

`T039-186` (`closure_reason` desconhecido não quebra a leitura) — executado no AVD de teste em 2026-12-29 (Etapa 3).

## Próximo cenário pendente

`T039-004` (anúncio WITHDRAWN não oferece Encerrar anúncio no menu) — primeiro item da ordem da matriz sem execução registrada para a Etapa 4.

## Quantidade de cenários

- Identificados: **250** (T039-001 a T039-250).
- Visão por etapa planejada: E1 = 14; E2 = 133; E3 = 63; E4 = 10; E2/E3 = 29; E1/E2 = 1.
- Execução manual/UI da Etapa 2 funcional: 46 cenários registrados.
- Testes instrumentados executados: 30 (12 + 18), 0 falhas.
- Suíte unitária/dados/ViewModel (rodada anterior): 1321 testes verdes, 0 falhas.
- Reprovados: 1 (T039-036 — P-016).
- Parciais por evidência/execução: 017, 018, 028, 035, 091, 096, 107, 118, 119, 120, 129, 130, 151, 164, 186, 192, 193, 194, 197, 232, 248, 250.
- Sem execução manual (ver cobertura automatizada): demais itens E3/E4 da matriz.

## Percentual de cobertura da Etapa 2

- Cenários com evidência de execução (manual + testes instrumentados/unitários mapeados): ver cálculo no `RELATORIO-ETAPA2.md`.
- Execução manual: 46/250 = 18,4% (todos com persistência e/ou captura).
- Suíte unitária: 1321 testes verdes (nenhum ignorado).
- Instrumentados: 30 testes verdes.

## Pendências para a Etapa 4

- Autorização para iniciar a Etapa 3.
- Cenários E3 sem execução manual nem teste instrumentado: menu RESERVED (002), ausência das ações antigas na UI (005), acessibilidade/TalkBack/contraste (207, 208, 221–223), paisagem/dobra/tema (024, 211, 222, 223), duplo toque na conclusão (039, 158), recriação de tela (046, 205, 206), cancelar/Voltar na negociação em modo anúncio na UI (042, 201), mensagens de erro de domínio na UI (044, 095), além de itens E3 de lote/reativação/compartilhamento.
- Lacunas de teste automatizado (não criar testes nesta auditoria): T039-035 (P-002), 096/130 (P-012), 164, 232.
- Reexaminar T039-017/018 na UI (limite e contador de 200 caracteres).
- P-011/D-02: terminologia de «movimentação financeira» (definida como negociação CLOSED em observeDisposals).

## Bloqueios

- Nenhum bloqueio técnico. Aguardando autorização expressa do responsável para a Etapa 3 (não iniciar antes).

## Localização das evidências

- `specs/039-integracoes-anuncios-negociacoes/auditoria/PROGRESSO.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/RETOMADA.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/MATRIZ-TESTES.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/EVIDENCIAS.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/PROBLEMAS.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/RELATORIO-ETAPA1.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/RELATORIO-ETAPA2.md`
- `specs/039-integracoes-anuncios-negociacoes/auditoria/evidencias-etapa2/` (29 imagens)
- Logs: `.tools/audit039-etapa2-unit.log`, `.tools/audit039-e2-funcional-targeted.log`, `.tools/audit039-e2-funcional-relacionados.log`, `.tools/audit039-e2-emulator.log`, `.tools/connected-final-039.log`.


## Atualização E4 — Etapa 4 concluída (2026-12-29)

- Auditoria das 4 etapas concluída. Nenhum código, spec ou teste alterado; sem commit/push/merge; `git status` inalterado (86 entradas).
- Executados nesta etapa: T039-003, 004, 005, 017, 018, 020, 024 (parcial), 205 (reprovado — P-017), 211, 213 (parcial), 223; observado Financeiro (T039-028/054).
- P-017 criado (diálogo fecha ao girar tela/mudar fonte; `remember` em `AdsListScreen.kt:92-95`).
- Matriz consolidada: Aprovados 161 (64,4%), Reprovados 4 (1,6%), Parciais 76 (30,4%), Bloqueados 0, Não executados 9 (3,6%), Total 250 (100%).
- Relatório final consolidado: `RELATORIO-FINAL.md`.
- Recomendação: **aprovada com ressalvas** (sem problemas críticos; P-002 alto; P-016/P-017/P-001/P-004/P-011 médios; lacunas de testes e cobertura manual registradas).
- Pendência: aguardar aprovação expressa do usuário antes de qualquer correção/implementação.


## Correções autorizadas (2026-12-29)

- P-001: removido o caminho legado de encerramento por `updateStatus(CLOSED)` da UI/VM; `onRequestStatus(CLOSED)` agora bloqueia com mensagem `ads_close_use_action`. Teste `AdsListViewModelTest` atualizado.
- P-002: adicionado aviso `ads_close_nav_mismatch` na tela de negociação quando o motivo escolhido difere do tipo da negociação ativa reaproveitada (`NegotiationUiState.closeReasonMismatch`); 3 testes adicionados em `NegotiationViewModelAdCloseTest`.
- P-012: 2 testes de rollback adicionados em `AdvertisementRepositoryImplTest` (falha no insert de closure em `closeAd`; falha na reativação).
- P-016: diálogo de conclusão de venda valida valor/data inline, mantém o diálogo aberto e exibe mensagem (`negotiation_value_required`, `error_invalid_money`, `error_invalid_date`).
- P-017: estado dos diálogos de encerramento/histórico passou a usar ids em `rememberSaveable` em `AdsListScreen.kt`.
- D-08: status de `spec.md` atualizado.
- Verificação: `:core:data:testDebugUnitTest --tests AdvertisementRepositoryImplTest` verde; `:app:testDebugUnitTest` (AdsListViewModelTest, NegotiationViewModelAdCloseTest) verde; `:app:assembleDebug` + `compileDebugAndroidTestKotlin` verdes; 9 testes instrumentados (`AdClosureAccessibilityTest`, `AdClosureFlowTest`) verdes no AVD `diecast_test`.
- Não corrigidos nesta rodada (registrados): P-003, P-004, P-005 (revalidação já existente), P-006 a P-011, P-013 a P-015.

## Fechamento pós-correções (2026-12-29)

- Suíte unitária completa reexecutada após as correções: `BUILD SUCCESSFUL` (`.tools/final-unit.log`); 1326 execuções (domain 292, data 544, app 490; data inclui variante release duplicada), 0 falhas.
- Matriz consolidada: 164 aprovados (65,6%), 1 reprovado (T039-179/P-009, 0,4%), 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%).
- `MATRIZ-TESTES.md`, `PROBLEMAS.md`, `EVIDENCIAS.md` e `RELATORIO-FINAL.md` atualizados com a verificação manual pós-correções.
- Sem commit/push/merge; `git status` com 86 entradas.


## Correções aplicadas 2 (2026-12-29)

- Corrigidos: P-004, P-007, P-008, P-009, P-011 (definição registrada), P-013 e P-015 (tarefas reconciliadas e `validacao-manual.md` atualizado).
- Novos testes: P-008 e P-009 em `AdvertisementRepositoryImplTest`; asserts de P-004/P-007 atualizados em `AdsListViewModelTest` e `AdEditorViewModelTest`.
- Verificação: suíte unitária completa verde (`.tools/fix2-unit.log`); 12 instrumentados verdes no AVD (`AdClosureAccessibilityTest`, `AdClosureFlowTest`, `AdShareBlockedFlowTest`, `ExemplarAdAutoCloseFlowTest`; `.tools/fix2-instrumented.log`).
- Matriz final: 165 aprovados (66,0%), 0 reprovados, 76 parciais (30,4%), 0 bloqueados, 9 não executados (3,6%).
- Sem commit/push/merge; `git status` alterado apenas por código/testes/docs deste repositório.


## Correções aplicadas 3 (2026-12-29)

- Corrigidos P-003, P-005, P-006, P-010 e P-014.
- Testes novos: P-003 (`AdvertisementRepositoryImplTest`) e P-006 (`AdEditorViewModelTest`); fakes de compartilhamento atualizados.
- Verificação: suíte unitária completa + build debug verdes (`.tools/fix3-unit.log`); 12 instrumentados verdes no AVD (`AdClosureAccessibilityTest`, `AdClosureFlowTest`, `AdShareBlockedFlowTest`, `ExemplarAdAutoCloseFlowTest`; `.tools/fix3-instrumented.log`).
- Abertos: riscos R-07/R-11/R-12 e tarefas T026/T031/T041/T057 (P-015, evidência instrumentada parcial).
- Sem commit/push/merge.


## Nova rodada de revalidação — Etapa 1 concluída (2026-12-31)

- Pedido: «Execute a AFTC da SPEC 039.» Auditoria anterior concluída em 2026-12-29 neste mesmo diretório; reutilizada sem recriação (ponteiro no índice `docs/testes/auditorias/README.md`).
- Verificação de estado: HEAD `228ded2` (2026-12-31), 58 entradas no `git status`; baseline da auditoria concluída: `d0d20a3`. O commit `228ded2` alterou áreas da SPEC 039 (comprovantes/SPEC 040 e troca pura/SPEC 038).
- Etapa 1 (análise de impacto) concluída: cenários impactados voltam a `NECESSITA REVALIDAÇÃO` (ver MATRIZ-TESTES, seção «Revalidação — 2026-12-31»); problemas corrigidos que tocam arquivos alterados voltam a revalidação.
- Evidência: `evidencias-revalidacao/EV-021-diff-revalidacao-2026-12-31.txt`; EVIDENCIAS.md seção 21.
- Nenhum teste de comportamento executado; nenhum código/spec/teste alterado; sem commit/push/merge.
- Etapa atual: Etapa 1 de 4 (nova rodada) — CONCLUÍDA. Próxima etapa: Etapa 2 (testes funcionais), aguardando autorização explícita.


## Nova rodada de revalidação — Etapa 2 EM EXECUÇÃO (2026-12-31)

- Autorização explícita recebida («Autorizo a Etapa 2 da AFTC da SPEC 039»).
- Em execução: suíte unitária completa (T039-233), build/debug e testes instrumentados relacionados no AVD `diecast_test`.
- Cenários-alvo: `NECESSITA REVALIDAÇÃO` (MATRIZ-TESTES, seção «Revalidação — 2026-12-31»).


## Nova rodada de revalidação — Etapa 2 concluída (2026-12-31)

- Suíte unitária completa: `BUILD SUCCESSFUL` (5m 19s); domain 341, data 1230, app 524 — 2095 execuções, 0 falhas (EV-022). T039-233 APROVADO.
- Testes instrumentados direcionados (16 classes, 47 testes) no AVD `diecast_test`: 45 verdes, 2 reprovados (EV-023). Falhas determinísticas (EV-024): `ExemplarNegotiationFlowTest.abrirConcluirVendaPelaFichaAtualizaListaEDuplicados` e `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` — esperam «Venda concluída.» sem tratar a oferta de comprovante da SPEC 040.
- Novo problema: **P-018** (Média/P1). T039-234 e T039-236 REPROVADOS.
- Demais cenários da revalidação (blocos A–D) revalidados com testes verdes; P-001, P-002, P-003, P-004, P-005, P-006, P-007, P-008, P-009 e P-012 revalidados por testes. P-016/P-017: revisão estática ok; reexecução manual pendente.
- Nenhum código, spec ou teste alterado; sem commit/push/merge.
- Etapa atual: Etapa 2 de 4 (nova rodada) — CONCLUÍDA. Próxima etapa: Etapa 3 (integridade e integração), aguardando autorização explícita.


## Nova rodada de revalidação — Etapa 3 EM EXECUÇÃO (2026-12-31)

- Autorização explícita recebida («Autorizo a Etapa 3 da AFTC da SPEC 039»).
- Em execução: revalidação de integridade, `MIGRATION_8_9`, FKs/vínculos, transações/rollback e concorrência em banco descartável.


## Nova rodada de revalidação — Etapa 3 concluída (2026-12-31)

- Simulação SQL em banco descartável (EV-026/EV-027): migração 8→9 preserva anúncios, itens, pagamentos, closures e valores; `price_mode` nulo aceito; índices/FK recriados; `foreign_key_check` vazio; CASCADE/RESTRICT/SET NULL; rollback em falha de FK; `row_version` obsoleto afeta 0 linhas. Comportamento do app (FKs desligadas no onUpgrade): 13 PASS / 0 FAIL.
- Base automatizada verde da Etapa 2: MigrationTest 15, DatabaseIntegrityTest 9, AdvertisementClosureBackupTest 5, BackupServiceTest 20, AdvertisementRepositoryImplTest 25, NegotiationRepositoryTest 16, BackupIntegrityTest, AdClosureReceiptFlowTest, AdClosureHistoryReceiptTest.
- Risco novo **R-13** (Baixo): `DROP TABLE advertisement` na migração cascateia se FKs ativas; no app não ocorre (migração antes do onOpen).
- Nenhum problema novo; sem alteração de código/spec/testes; sem commit/push/merge.
- Etapa atual: Etapa 3 de 4 (nova rodada) — CONCLUÍDA. Próxima etapa: Etapa 4 (UX, acessibilidade, regressão e relatório final), aguardando autorização explícita.


## Nova rodada de revalidação — Etapa 4 EM EXECUÇÃO (2026-12-31)

- Autorização explícita recebida («Autorizo a Etapa 4 da AFTC da SPEC 039»).
- Em execução: revalidação manual de P-016/P-017 em UI, itens de responsividade/tema, regressão final e consolidação do relatório.


## Nova rodada de revalidação — Etapa 4 concluída (2026-12-31)

- Revalidação manual no AVD: P-017 (diálogo permanece aberto e seleção preservada após rotação — EV-029/EV-030) e P-016 (erro inline «Informe o valor recebido para concluir a venda.» com diálogo aberto — EV-033) APROVADOS.
- TalkBack (207, 221), contraste (208), dobra (222) e aparelho físico/tablet (R-07) permanecem não executados/parciais (limitação de ambiente).
- Contagens finais (250): 163 APROVADO (65,2%), 2 REPROVADO (T039-234 e T039-236 — P-018), 76 PARCIAL (30,4%), 0 BLOQUEADO, 9 NÃO EXECUTADO (3,6%). Cobertura de execução 66,0%.
- Classificação final: **REPROVADA** (critério objetivo: cenário obrigatório REPROVADO — SC-613). Sem problemas Críticos/Altos.
- Relatório final: `RELATORIO-FINAL.md`, Adendo 5. Pendência: P-018; riscos R-07, R-11, R-12, R-13.
- Nenhum código/spec/teste alterado; sem commit/push/merge. Nova rodada encerrada; aguardando decisão do responsável.


## Correção autorizada de P-018 e revalidação (2026-12-31)

- Autorização recebida («corrija»): correção de P-018.
- Ajustados `ExemplarNegotiationFlowTest` e `ExemplarNegotiationLifecycleTest`: após «Concluir», aguardam e tocam «Concluir sem comprovante» antes de verificar «Venda concluída.» / «Troca concluída.».
- Execução: 2 classes / 2 testes verdes (`BUILD SUCCESSFUL in 38s`; EV-034) e 16 classes / 47 testes verdes (`BUILD SUCCESSFUL in 2m 52s`; EV-035), zero falhas.
- **P-018 corrigido e revalidado**; T039-234 e T039-236 → APROVADO. Contagens finais: 165 APROVADO (66,0%), 0 REPROVADO, 76 PARCIAL (30,4%), 9 NÃO EXECUTADO (3,6%). **Classificação final: APROVADA COM RESSALVAS**.
- Nenhum código de produção alterado; sem commit/push/merge. Auditoria encerrada.
- Encerramento decidido pelo responsável em 2026-12-31 (opção 1 — encerrar como está): sem ações pendentes.
