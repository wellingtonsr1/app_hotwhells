# Relatório da Etapa 3 — Auditoria da SPEC 039

Data: 2026-12-29. Base: `main`, commit `fd7446e`, 86 entradas no `git status` (inalterado). Ambiente isolado: emulador `diecast_test` (API 36), app debug, banco de teste descartável. Nenhum código de produção, spec ou teste foi alterado; sem commit/push/merge.

## 1. Escopo executado

1. Verificação técnica da implementação (transações, update otimista, hooks, FKs, migração) em domínio/dados.
2. Simulação SQL em cópias descartáveis do banco de teste v7: concorrência/versão, falha no meio de `closeAd` e `closeSale`, duplicidade de eventos, FK e integridade.
3. Migração 6→7 em bancos descartáveis: vazio, com dados (anúncios ativo/encerrado/lote, negociações, eventos, histórico), e com falha no meio.
4. Verificação de estados inconsistentes no app (motivo inválido; anúncio RESERVED) e nos dados de teste.
5. Avaliação dos testes automatizados existentes (resultados da rodada unitária da E2 e 30 instrumentados).

## 2. Atomicidade e transações

- `NegotiationRepositoryImpl.closeSale/closeTrade` executam negociação, evento, exemplar, encerramento de anúncios, `advertisement_closure` e auditoria dentro de `transactionRunner.inTransaction` (hook `closeActiveAdsForExemplar`).
- `AdvertisementRepositoryImpl.closeAd` e `updateStatus` (reativação) também executam em `transactionRunner.inTransaction`; `updateClosure/reactivate` verificam `row_version` (0 linhas → `StaleWrite`).
- Teste automatizado de rollback existente: `NegotiationRepositoryTest.falha no encerramento automatico desfaz a conclusao inteira` (trigger `BEFORE INSERT` em `advertisement_closure` aborta; negociação segue RESERVED, exemplar OWNED, anúncio AVAILABLE, sem closure) — verde na E2.
- **Simulação SQL (A2/A3)**: falha injetada no insert de closure durante `closeAd` e falha por versão divergente na atualização do exemplar durante `closeSale`: rollback integral, estado anterior preservado (ad8 AVAILABLE, sem linha de closure; negociação OPEN, sem evento, exemplar OWNED/5).
- **Lacuna (P-012)**: não há teste automatizado de falha injetada em `closeAd` nem em `updateStatus`/reativação; a garantia vem do código transacional e do teste de venda.
- Observação: `closeAd` usa `inTransaction` e, após a transação, faz `getById`; `updateStatus` retorna `rows` dentro do bloco — sem anomalia observada.

## 3. Concorrência e duplicidade

- Guarda de versão otimista (`row_version`) confirmada em SQL: primeira atualização altera 1 linha e incrementa a versão; segunda com versão antiga obtém 0 linhas (equivalente a `StaleWrite`). Estado final consistente (ad3 RESERVED/1).
- Duplicidade bloqueada por lógica da app (existentes verdes): segunda negociação ativa recusada; conclusão de negociação já fechada recusada; `closeAd` em estado inativo recusado sem duplicar histórico; `StaleWrite` em `closeAd`; toques repetidos no encerramento (ViewModel) gravam uma vez; recriar tela não duplica.
- **Risco R-11**: não há restrição única no schema para negociação ativa por exemplar nem para linhas de evento/closure; a prevenção depende das checagens de status na app. Simulação A4 mostrou que dois inserts diretos de evento são aceitos pelo schema (fora do fluxo da app).
- **Risco R-12**: não há teste automatizado de concorrência simultânea real (duas origens ao mesmo tempo) nem de venda e troca concorrentes (T039-164); `DuplicatesFlow`/transaction runner não foram exercitados em paralelo.
- Reabertura do app durante operação: não executada (sem teste/evidência). Integridade do banco de teste após encerramento abrupto do app permaneceu ok (`integrity_check=ok`).

## 4. Integridade dos lotes

- Verificado no banco de teste v7: anúncio de lote encerrado pelo item negociado mantém o outro exemplar intacto (e6 SOLD, sem novos registros); anúncio ad3 (e3/e4, outro lote) permaneceu AVAILABLE com exemplares OWNED; vínculos `closed_negotiation_id` coerentes; disponibilidade (`duplicate_offer`) inalterada em todos os exemplares; compartilhamento bloqueado para lote parcial (ad4 com e6 fora do acervo); reativação de lote bloqueada (ad6, e10 TRADED) e permitida quando todos OWNED (ad5).
- Invariantes SQL: 0 anúncios ativos com item não-OWNED exceto o caso semeado propositalmente (ad8/e12 SOLD); 0 itens órfãos; 0 closures duplicadas; 0 exemplares com mais de uma negociação ativa.
- Limitação de dados de teste: ad6 e ad7 foram semeados já com `closure_reason` e sem linha em `advertisement_closure` (2 linhas "fechadas sem closure" no banco de teste); todas as closures criadas pela app (ad1, ad2, ad4, ad10) têm linha correspondente.

## 5. Migração 6 → 7 (bancos descartáveis)

- SQL executado: `MIGRATION_6_7` (drops de índices parciais, 4 colunas em `advertisement`, índice, tabela `advertisement_closure` com FKs CASCADE/SET NULL, 2 índices) + `CALLBACK.onOpen` (recriação dos índices parciais de fingerprint e raridade).
- **B1 banco vazio**: migração ok; `user_version=7`; tabela `advertisement_closure` criada; 4 colunas presentes; `integrity_check=ok`; `foreign_key_check=[]`.
- **B2 banco com dados** (3 anúncios: AVAILABLE, CLOSED, BATCH WITHDRAWN; 3 itens; 2 pagamentos; 2 negociações OPEN/CLOSED; 2 eventos; 1 histórico; ofertas): migração ok; dados preservados (contagens 3/3/2/2/2/1/0); campos novos dos anúncios antigos ficam NULL (legado, sem backfill); índices parciais recriados; `foreign_key_check=[]`; `integrity_check=ok`; INSERT em `advertisement_closure` com vínculo válido aceito; DELETE de negociação sem eventos vinculada aplica `SET NULL` em `advertisement.closed_negotiation_id`; DELETE de negociação com eventos é rejeitado pela FK `negotiation_event` (RESTRICT, proteção de histórico).
- **B3 falha no meio da migração**: erro injetado na última etapa; rollback integral mantém `user_version=6`, sem colunas novas, sem tabela closure, dados preservados e `integrity_check=ok`.
- Teste automatizado existente `MigrationTest` (14 testes, incluindo `migracaoV6ParaV7AcrescentaEncerramentoDeAnuncio`, `foreignKeysSaoAplicadas`, `migracoesCobremTodasAsVersoesDoSchema`) verde na E2. Reversão/downgrade não prevista (T039-172 pendente). A migração nunca foi executada no banco real do usuário.

## 6. Estados inconsistentes

- **Motivo desconhecido**: ad7 com `closure_reason='BOGUS'` e status CLOSED — lista exibe «Encerrado» + «Motivo não informado», sem crash (fallback `runCatching` confirmado em execução).
- **Anúncio RESERVED**: menu exibe Encerrar anúncio, Compartilhar, Marcar disponível e Ver histórico (T039-002 aprovado).
- **Anúncio ativo com exemplar fora do acervo** (ad8/e12 SOLD): compartilhamento bloqueado; reativação bloqueada; (fechamento não testado para esse estado).
- **Registro legado sem motivo** (ad9): histórico com texto de legado, reativação permitida; **vínculo ausente** (ad2 antes da troca/reaberto) tratado como legado.
- **Vínculo inválido em backup**: coberto por `AdvertisementClosureBackupTest` (4 testes verdes: replace, merge, pacote antigo).
- **Operação já concluída**: negociação CLOSED recusa nova conclusão; anúncio inativo recusa novo `closeAd` (testes verdes).
- `PRAGMA foreign_key_check` vazio e `PRAGMA integrity_check = ok` no banco de teste v7 e no banco de dados de migração.

## 7. Integridade financeira

- No banco de teste v7: `movement=0`, `acquisition=0` (sem lançamentos novos em venda/troca/desisti/outro). `observeDisposals` (negociações CLOSED) lista 1 SALE com 12000 e 2 TRADE com valor nulo; 3 negociações CLOSED, 1 por exemplar, sem duplicatas.
- Venda gera somente negociação CLOSED + 2 eventos + exemplar SOLD + anúncio CLOSED/closure/vínculo + auditoria; troca gera negociação CLOSED (sem valor) + 2 eventos + exemplar TRADED + anúncios CLOSED/closure/vínculo + auditoria; Desisti/Outro não geram negociação, evento ou financeiro; cancelamento não foi exercitado nesta rodada (coberto por testes de dados E2; sem negociação CANCELLED no banco de teste).
- Falhas: rollback de venda coberto por teste; falhas de `closeAd`/reativação simuladas em SQL não deixam registros parciais. Repetição: bloqueada por status/negociação (testes verdes); sem duplicação no banco de teste.

## 8. Testes automatizados existentes avaliados (E2, verdes)

`AdvertisementClosureRulesTest` (4), `AdvertisementRepositoryImplTest` (17), `NegotiationRepositoryTest` (16), `ExemplarAdAutoCloseTest` (5), `AdValidationPerformanceTest` (1), `MigrationTest` (14), `DatabaseIntegrityTest` (8), `AdvertisementClosureBackupTest` (4), `BackupServiceTest` (20), `FinanceRepositoryTest` (5), `AdsListViewModelTest` (12), `AdEditorViewModelTest` (42), `NegotiationViewModelAdCloseTest` (8), `ExemplarNegotiationAutoCloseTest` (4); instrumentados: 30 (12 da 039 + 18 relacionados).

Cobertura avaliada: domínio (regras de descrição/reativação/compartilhamento/lote) — boa; repositórios/transações — boa, com falta de teste de falha em `closeAd`/reativação; migração — boa (v1→v7 e v6→v7); persistência/integridade/backup — boa; histórico — boa; regressão — ampla.

Testes inexistentes/insuficientes registrados: rollback em `closeAd`/reativação (T039-096/130), concorrência real (T039-164), negociação ativa de tipo divergente (T039-035), ajuda contextual de legado (T039-232), limite/contador de descrição na UI (T039-017/018), falha durante movimentação financeira (não há entidade própria).

## 9. Falhas encontradas

- Nenhuma nova falha de produto nesta etapa.
- Problemas anteriores confirmados: P-012 (lacuna de testes de rollback fora da venda), P-002 (sem teste de tipo divergente), P-011/D-02 (terminologia financeira).
- Riscos críticos: R-11 (ausência de restrições únicas de banco para duplicidade de negociação ativa/eventos/closure — mitigado na app, não no schema), R-12 (sem teste de concorrência real), R-04/R-05 (lacunas de teste).

## 10. Cenários da matriz (Etapa 3)

- APROVADOS nesta etapa: T039-002 (manual), T039-186 (manual), T039-154/167–171/185 (testes automatizados verdes + SQL), T039-096/130 (simulação SQL satisfatória; teste automatizado ausente), T039-151/164 (simulação SQL; concorrência real sem teste).
- PARCIAIS: T039-028 (sem assert direto financeiro), T039-035, T039-096, T039-130, T039-151, T039-164, T039-248.
- NAO_EXECUTADO: T039-172 (reversão não prevista), T039-232, T039-164 (parte concorrente real), T039-130 (parte automatizada).
- Ver `MATRIZ-TESTES.md` — seção «Resultado da Etapa 3 — testes avançados».

## 11. Cobertura acumulada

- E1: 250 cenários mapeados (100% inventariados).
- E2: 46 cenários executados manualmente; 30 instrumentados; 1321 testes unitários verdes.
- E3: verificação SQL de transações/concorrência (6 verificações), migração 6→7 em 3 bancos descartáveis, 2 verificações de estado inconsistente no app, 14+ classes de teste avaliadas; 4 documentos de evidência técnica em `auditoria/evidencias-etapa3/`.

## 12. Pendências para a Etapa 4

- Executar e registrar os cenários remanescentes (acessibilidade/TalkBack, contraste, paisagem/dobra/tema, ajuda contextual, reconciliação documental P-013/P-015/D-08, README T039-227, validação manual final).
- Confirmar T039-004 (menu WITHDRAWN), T039-005 (ações antigas ausentes), T039-042/201 (Voltar em modo anúncio), T039-039/158 (duplo toque), T039-046/205/206 (recriação), T039-196 (aviso restauração UI), T039-232 (ajuda legado).
- Revisar riscos R-11/R-12 e P-012/P-002 com o responsável (sem correção nesta auditoria).
- Reconciliação de tarefas [x] sem evidência completa (P-015).

## 13. Evidências

- `auditoria/evidencias-etapa3/transacoes-concorrencia.txt` (A1–A6) e `migracao-6-7.txt` (B1–B3) — saída dos scripts SQL em bancos descartáveis.
- Capturas: `auditoria/evidencias-etapa3/e3-menu-reserved.png`, `e3-estado-inconsistente-lista.png`.
- Logs das suítes: `.tools/audit039-etapa2-unit.log`, `.tools/audit039-e2-funcional-targeted.log`, `.tools/audit039-e2-funcional-relacionados.log`.
- Banco de teste v7: dump/consultas de integridade copiados para `/tmp/audit039-e3/` (descartável, fora do repositório).
