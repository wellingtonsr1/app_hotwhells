# PROGRESSO — SPEC 041 — Movimentação em Lote de Exemplares entre Localizações

- **SPEC/feature:** 041 — Movimentação em lote de exemplares entre localizações
- **Diretório da auditoria:** `docs/testes/auditorias/041-movimentacao-lote-exemplares/`
- **Versão do procedimento AFTC:** 1.1
- **Início:** 2026-12-31 (Etapa 1)
- **Branch/commit de referência:** `main` / `9fb077c` + alterações da SPEC 041 no working tree (sem commit)
- **Modo:** auditoria sem alteração de código, specs ou dados reais

## Estado atual

- **Etapa atual:** 4 de 4 (concluída); auditoria encerrada e problemas corrigidos/revalidados
- **Estado:** CONCLUÍDA (revalidada em 2027-01-01)
- **Último teste concluído:** `T041-083` (revalidação de `P-001`; 93/93 `APROVADO`)
- **Próximo passo:** auditoria encerrada; nenhum problema aberto

## Etapas

| Etapa | Descrição | Estado | Concluída em | Resumo |
|---|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | 2026-12-31 | Requisitos, código, persistência, integrações, riscos e matriz de 93 cenários revisados; 2 problemas estáticos (`P-001`, `P-002`); todos os cenários `PENDENTE` |
| 2 | Testes funcionais | CONCLUÍDA | 2027-01-01 | JVM (app 546; domínio 341; dados 624×2) e instrumentados (5 classes, 49 testes) verdes; 55 `APROVADO`, 12 `NÃO EXECUTADO` (lacunas de teste); `P-001` confirmado |
| 3 | Integridade e integração | CONCLUÍDA | 2027-01-01 | Harness descartável (7/7), JVM focado (core 53, app 26) e instrumentado (25/25); 18 cenários `APROVADO`; nenhum problema novo |
| 4 | UX, acessibilidade, regressão e relatório final | CONCLUÍDA | 2027-01-01 | Desempenho, contraste, TalkBack, offline e UI/VM/dados (EV-007…EV-013); 20 cenários fechados; matriz 93/93 `APROVADO`; `RELATORIO-FINAL.md` emitido |

## Registro incremental

| Data/hora | Etapa | Grupo/teste | Resultado | Observação |
|---|---|---|---|---|
| 2026-12-31 | — | Pacote preparado (T096) | CONCLUÍDO | Matriz com 93 cenários (`T041-001`…`T041-093`), todos `PENDENTE`; evidências já existentes fora da AFTC listadas em `EVIDENCIAS.md`; nenhum cenário executado |
| 2026-12-31 | 1 | Análise e planejamento | CONCLUÍDO | Matriz revisada e completa; riscos de regressão e plano de ambiente registrados; `P-001` (menu em localização vazia, Média/P2) e `P-002` (KDoc trocado, Baixa/P3) abertos |
| 2027-01-01 | 2 | Suíte JVM (`:app` + `:core`) — EV-001, EV-003 | APROVADO | app 546/0; domínio 341/0; dados 624×2/0; 0 falhas |
| 2027-01-01 | 2 | Instrumentados funcionais (5 classes, 49 testes) — EV-002 | APROVADO | LocationContentsBatchSelectionTest 25, LocationsTest 8, ExemplarDetailScreenTest 3, LabelLocationItemsTest 1, CatalogScreenTest 12; 0 falhas |
| 2027-01-01 | 2 | Matriz — 67 cenários da etapa | CONCLUÍDO | 55 `APROVADO`, 12 `NÃO EXECUTADO` (004, 006, 007, 009, 019, 042, 043, 045, 046, 078, 080, 092); 26 restantes `PENDENTE` para as Etapas 3/4 |
| 2027-01-01 | 3 | Harness descartável de integridade — EV-004 | APROVADO | 7/7: rollback por falha no movimento e na atualização do 2º exemplar, exemplar removido, interrupção simulada (rollback), reabertura do banco, integrações (anúncio/negociação/aquisição/foto) e backup/restauração |
| 2027-01-01 | 3 | JVM foco Etapa 3 — EV-005 | APROVADO | core 53/53 (LocationBatchIntegrityTest 2, ExemplarRepositoryTest 17, BackupServiceTest 20, ReportRepositoryTest 8, ReportsRepositoryTest 6); app 26/26 (LocationBatchMoveViewModelTest 14, LocationBatchRulesTest 8, LocationsMessageTextTest 4); 0 falhas |
| 2027-01-01 | 3 | Instrumentado seleção/rotação — EV-006 | APROVADO | LocationContentsBatchSelectionTest 25/25 OK no AVD API 36, incluindo rotação na seleção/processamento e bloqueio de toque duplo |
| 2027-01-01 | 3 | Matriz — 18 cenários da etapa | CONCLUÍDO | 18 `APROVADO` (047–055, 062–068, 087, 093); acumulado 73 `APROVADO`, 12 `NÃO EXECUTADO`, 8 `PENDENTE` |
| 2027-01-01 | 4 | Desempenho instrumentado — EV-007 | APROVADO | `LocationBatchPerformanceTest` 2/2 OK; abertura 392 ms, busca 192 ms, lote 100 em 724 ms, lote 1.000 em 1148 ms (metas NFR-801 cumpridas) |
| 2027-01-01 | 4 | Contraste, TalkBack e offline — EV-008, EV-009, EV-010 | APROVADO | Contraste 1/1; TalkBack 1/1 com serviço ativo (após limpar diálogos do emulador); offline `LocationContentsBatchSelectionTest` 25/25 |
| 2027-01-01 | 4 | Fechamento das 12 lacunas da Etapa 2 — EV-011, EV-012, EV-013 | APROVADO | Dados 9/9, cancelamento no VM 2/2, UI sheet/aviso arquivada 2/2; 12 cenários promovidos a `APROVADO` |
| 2027-01-01 | 4 | Matriz e relatório final | CONCLUÍDO | 93 `APROVADO`, 0 `NÃO EXECUTADO`, 0 `PENDENTE`; classificação `APROVADA COM RESSALVAS`; `RELATORIO-FINAL.md` criado |
| 2027-01-01 | Revalidação | Correção de P-001 e P-002 — EV-014 | CORRIGIDO / REVALIDADO_OK | Menu oculta «Mover exemplares» em localização vazia; VM não abre o modo vazio; KDoc corrigido. JVM focado 23/23 e `LocationsTest` 9/9 OK |

## Etapa 1 — Análise e planejamento (2026-12-31)

### Escopo e fontes

- `specs/041-movimentacao-lote-exemplares/`: `spec.md` (62 FR, 14 NFR, 25 BR, 34 CA, 93 cenários `T041-001`…`T041-093`), `plan.md`, `data-model.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`, `research.md`, `tasks.md`, `analysis.md`, `PROGRESSO.md`.
- ADR `docs/adr-041-movimentacao-lote.md`; Constituição v1.3.0 (consistente com a implementação, sem emenda).
- Código lido (trechos): `LocationBatchRules.kt`, `LocationContentsViewModel.kt`, `LocationContentsScreen.kt`, `LocationsScreen.kt` (cartão e menu), `LocationTargetField.kt`, `AppNavHost.kt` (rota `locations/{locationId}?mover=`), `ExemplarDetailScreen.kt` (`MoveSheet`), `ExemplarRepositoryImpl.kt` (`move`, `moveMany`, `changeLocation`), `InventoryDao.kt` (`observeContents`), `LocationMappers.kt`, `LocationModels.kt`, `ItemRepositories.kt`, `strings.xml` (`location_batch_*`, 41 chaves).

### Resumo técnico verificado por leitura estática

- **Pontos de acesso:** botão «Mover exemplares» no detalhe, só com itens no escopo (`state.items.isNotEmpty()`); item no menu do cartão da árvore, que abre a mesma rota com `mover=true` (flag consumida uma vez). Sem ponto novo no Catálogo e sem rota nova.
- **Estado:** seleção, pesquisa, passo, destino e observação vivem no `LocationContentsViewModel` e no `SavedStateHandle`; `executing` não é restaurado; seleção reconciliada por `invalidSelectedIds` (saiu da lista, mudou origem ou `row_version`).
- **Regras puras (`LocationBatchRules.kt`):** agrupamento por origem com «Sem localização» ao final, rótulos hierárquicos, opções ativas em pré-ordem, contagem no destino, normalização da observação.
- **Execução:** `moveMany` em transação única; valida lista vazia, duplicados, destino existente/ativo, exemplar existente/OWNED, `row_version`, origem igual ao destino; `changeLocation` faz `setLocation` + `movement` + `history_entry` por exemplar. Falhas desfazem tudo.
- **Individual:** `move` usa o mesmo `changeLocation`, mantendo assinatura e regras; `MoveSheet` usa `LocationTargetField` com os mesmos textos.
- **Persistência:** schema v9; `AppDatabase.kt` e migrações sem alteração; nenhuma dependência nova.
- **Integrações:** backup, relatórios, etiquetagem, anúncios, negociações, financeiro e comprovantes não foram alterados pela feature; `help`/manual atualizados nos tópicos existentes.

### Riscos de regressão e testes existentes aproveitáveis

| Área de risco | Testes a reexecutar na Etapa 2/4 |
|---|---|
| Movimentação individual (ficha e Catálogo) | `ExemplarRepositoryTest`, `ExemplarDetailViewModelTest`, `ExemplarDetailScreenTest`, `ExemplarDetailConflictTest` |
| Leitura de conteúdo e árvore | `LocationRepositoryTest`, `LocationsViewModelTest`, `LocationsTest`, `LocationContentsBatchSelectionTest` |
| Lote (regras, VM, dados) | `LocationBatchRulesTest`, `LocationBatchMoveViewModelTest`, `LocationBatchIntegrityTest`, `LocationBatchPerformanceTest` |
| Acessibilidade e tema | `LocationBatchContrastTest`, `LocationBatchTalkBackTest`, `ResponsiveCapturesTest` |
| Integrações | `BackupIntegrityTest`, `BackupScreenTest`, `LabelSelectionTest`, `LabelLocationItemsTest`, `CatalogScreenTest`, `HelpContextualCoverageTest` |

### Ambiente e isolamento (plano)

AVD `diecast_test` (API 36, headless, `ANDROID_AVD_HOME=.tools/avd`; APKs de debug e de teste instalados) e suítes JVM com `JAVA_HOME=.tools/jdk-17`. Dados fictícios em banco isolado (testes JVM/Room em memória e testes instrumentados que semeiam o próprio estado); nenhum dado real. TalkBack: ligado só no teste de acessibilidade, desligado na suíte comum. Modo avião para `T041-069`.

### Saída da etapa

- Matriz completa (`MATRIZ-TESTES.md`): 93 cenários, rastreabilidade FR/CA, cobertura de fluxos principal, alternativos, erro, cancelamento, repetição, vazios, inválidos, limites, combinações, interrupções, integrações, regressões, interface e acessibilidade. Todos `PENDENTE`.
- Problemas estáticos: `P-001` (Média/P2) e `P-002` (Baixa/P3) em `PROBLEMAS.md`.
- Próxima etapa: **Etapa 2 — Testes funcionais** (aguarda autorização explícita).

## Observações

- O pacote (matriz, índice de evidências reaproveitáveis, modelos de problema e retomada) foi preparado pela tarefa T096 da SPEC 041.
- Evidências de implementação (logs em `.tools/spec041-*.log`, resultados em `specs/041-movimentacao-lote-exemplares/PROGRESSO.md`) podem ser reaproveitadas na AFTC como ponto de partida, mas precisam virar registros `EV-NNN` deste diretório com execução confirmada.

## Etapa 2 — Testes funcionais (2027-01-01)

### Execução

- **JVM** (JDK 17, `.tools/jdk-17`): `:app:testDebugUnitTest` 546 testes; `:core:domain:test` 341; `:core:data:test` 624 (debug) + 624 (release). 0 falhas, 0 erros, 0 puladas. Evidências `EV-001` e `EV-003`.
- **Instrumentados** (AVD `diecast_test`, API 36, headless; APKs de debug e de teste reinstalados; dados fictícios): 5 classes, 49 testes, 0 falhas — `LocationContentsBatchSelectionTest` 25/25, `LocationsTest` 8/8, `ExemplarDetailScreenTest` 3/3, `LabelLocationItemsTest` 1/1, `CatalogScreenTest` 12/12. Evidência `EV-002`.
- **Ambiente:** emulador iniciado com `setsid nohup ... -avd diecast_test -no-window -no-audio -gpu swiftshader_indirect -no-snapshot -accel on`; a primeira tentativa de instrumentação usou o componente de runner errado (falhou sem executar testes) e foi refeita com `br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`.

### Resultado da Etapa 2 (67 cenários previstos)

- **55 `APROVADO`** (com `EV-001`/`EV-002`/`EV-003`).
- **12 `NÃO EXECUTADO`** (lacunas de teste automatizado, sem defeito encontrado): `T041-004` (individual para Sem localização), `T041-006` (individual sem observação), `T041-007` (cancelar no sheet individual), `T041-009` (lote → individual), `T041-019` (variação de condição), `T041-042` (A→B→C no mesmo exemplar), `T041-043` (origem nula → destino), `T041-045` (Cancelar no destino), `T041-046` (Cancelar na confirmação), `T041-078` (mover de volta), `T041-080` (individual → lote), `T041-092` (localização aberta arquivada).
- **26 `PENDENTE`**: Etapa 3 (047–055, 062–068, 087, 093) e Etapa 4 (069–072, 088–091).
- **Estratégia de cobertura:** onde não há teste único da combinação, o cenário foi aprovado por composição de testes executados e isso está registrado no campo «Resultado obtido» da matriz (012, 017, 028, 058, 061, 081). Não há cobertura exaustiva de todas as combinações de entrada × estado × ação; as lacunas estão listadas acima.

### Problemas

- `P-001` **confirmado em execução** (EV-002): o cartão com `exemplarCount = 0` mostra «Mover exemplares» no menu (`LocationsTest`); na tela de conteúdo sem itens a ação não aparece. Mantido `Média/P2`, `ABERTO`.
- `P-002` sem alteração (estático, `Baixa/P3`).
- Nenhum problema novo.

### Registros atualizados

`MATRIZ-TESTES.md` (67 cenários com resultado, estado, evidência e data; 26 `PENDENTE`), `EVIDENCIAS.md` (`EV-001`…`EV-003`), `PROBLEMAS.md`, `PROGRESSO.md` e `RETOMADA.md`. Nenhum código ou dado real foi alterado.

## Etapa 3 — Integridade e integração (2027-01-01)

### Execução

- **Harness descartável** (Robolectric + Room em memória e em arquivo temporário, dados fictícios): `Aftc041Etapa3TempTest` 7/7 OK — rollback total em falha injetada (trigger `RAISE(ABORT)`) no insert do movimento e na atualização do segundo exemplar; exemplar removido antes da confirmação devolve `NotFound` sem gravar nada; interrupção simulada (escritas parciais + `ROLLBACK`) sem resíduo; reabertura do banco em arquivo após o lote mantém localização, movimento e histórico; snapshot com linhas reais de anúncio/item, negociação, aquisição e foto confirma que só `exemplar`, `movement` e `history_entry` mudam; backup após o lote inclui vínculos/histórico (`data/exemplar.json`, `data/movement.json`, `data/history_entry.json`) e a restauração devolve tudo. O arquivo de teste foi removido do repositório depois; fonte e log ficaram em `evidencias/EV-004-harness-etapa3.kt` e `.log`. Evidência `EV-004`.
- **JVM focado** (`JAVA_HOME=.tools/jdk-17`): `:core:data:testDebugUnitTest` 53/53 (`LocationBatchIntegrityTest` 2, `ExemplarRepositoryTest` 17, `BackupServiceTest` 20, `ReportRepositoryTest` 8, `ReportsRepositoryTest` 6) e `:app:testDebugUnitTest` 26/26 (`LocationBatchMoveViewModelTest` 14, `LocationBatchRulesTest` 8, `LocationsMessageTextTest` 4), 0 falhas. Evidência `EV-005`.
- **Instrumentado** (AVD `diecast_test`, API 36, headless): `LocationContentsBatchSelectionTest` 25/25 OK, incluindo `rotacaoDuranteSelecaoEProcessamentoMantemEstadoEBotoes` e `confirmacaoEmAndamentoBloqueiaNovoToque`. Evidência `EV-006`.
- **Ambiente:** emulador já em execução desde a Etapa 2; APKs de debug/teste de 2027-01-01 reutilizados (código do app inalterado). Primeira execução do teste de interrupção falhou por bloqueio do SQLite ao reabrir a conexão ainda com transação aberta; refeito com `ROLLBACK` explícito e aprovado.

### Resultado da Etapa 3 (18 cenários previstos)

- **18 `APROVADO`**: `T041-047`–`T041-055`, `T041-062`–`T041-068`, `T041-087`, `T041-093`.
- **Composição registrada na matriz:** `T041-051` e `T041-087` (morte real do processo não simulada; simulação SQL de rollback + restauração de `SavedStateHandle` e reconciliação), `T041-068` (contagem por localização + testes de relatório) e `T041-093` (rollback + classificação/strings pt-BR no VM/tela).
- **Acumulado:** 73 `APROVADO`, 12 `NÃO EXECUTADO` (lacunas da Etapa 2), 8 `PENDENTE` (Etapa 4: `T041-069`–`T041-072`, `T041-088`–`T041-091`); 0 `REPROVADO`, 0 `BLOQUEADO`.

### Problemas

- Nenhum problema novo. `P-001` (Média/P2) e `P-002` (Baixa/P3) permanecem `ABERTO` sem alteração.
- Riscos remanescentes: morte real do processo não exercitada por instrumentação (coberta por simulação de rollback e restauração de estado); relatório pós-lote validado por composição.

### Registros atualizados

`MATRIZ-TESTES.md` (18 cenários da etapa com resultado, estado, evidência e data; 8 `PENDENTE`), `EVIDENCIAS.md` (`EV-004`…`EV-006`), `PROBLEMAS.md`, `PROGRESSO.md`, `RETOMADA.md` e índice `docs/testes/auditorias/README.md`. Nenhum código do app, spec ou dado real foi alterado.

## Etapa 4 — UX, acessibilidade, regressão e relatório final (2027-01-01)

### Execução

- **Desempenho (`EV-007`):** `LocationBatchPerformanceTest` 2/2 OK no AVD API 36 — abertura do modo com 1.000 exemplares em 392 ms (meta ≤ 1000 ms), busca sobre 1.000 em 192 ms (mediana, meta ≤ 300 ms), lote de 100 em 724 ms (meta ≤ 2000 ms) e lote de 1.000 em 1148 ms (meta ≤ 10000 ms); todas as metas NFR-801 cumpridas.
- **Contraste (`EV-008`):** `LocationBatchContrastTest` 1/1 OK nos temas claro e escuro.
- **TalkBack (`EV-009`):** `LocationBatchTalkBackTest` 1/1 OK com o serviço ativo (`enabled=true touchExploration=true`): árvore de acessibilidade com caixa checkable e estado, `ACTION_CLICK` aceito, papel/estado/liveRegion/contagem conferidos na semântica. As duas primeiras tentativas falharam por diálogo de ANR do SystemUI e permissão de notificação do TalkBack em foco no emulador; depois de limpar a tela e conceder a permissão, passou (não é defeito da feature). Sem escuta do áudio do sintetizador.
- **Offline (`EV-010`):** com modo avião ativo (`airplane_mode_on=1`), `LocationContentsBatchSelectionTest` 25/25 OK em 84 s; modo avião restaurado ao final.
- **Fechamento das lacunas da Etapa 2 (`EV-011`, `EV-012`, `EV-013`):** harnesses descartáveis, removidos do repositório após a execução — dados (Robolectric + Room) 9/9: individual para Sem localização, individual sem observação, individual após lote, condições diferentes, A→B→C, origem nula, mover de volta, lote após individual e localização arquivada; VM 2/2: cancelar destino e cancelar confirmação; UI 2/2: cancelar no sheet individual e aviso de localização arquivada.
- **Regressão:** reutilizados `EV-001` (app JVM 546/0), `EV-003` (domínio 341/0, dados 624×2/0) e os instrumentados `EV-002`, `EV-006`, `EV-007`, `EV-008`, `EV-009`, `EV-010`; codebase do app inalterado desde `EV-001`–`EV-003`. As duas falhas instrumentadas pré-existentes fora do escopo (`SettingsKeyboardFocusDeviceTest`, `HelpSequentialTest`) seguem documentadas em `docs/correcoes-falhas-regressao-2026-12-31.md` e não foram reexecutadas.
- **Interface/responsividade/regressão visual:** cobertas por testes de UI das classes de janela, rolagem, barra fixa, tema e fonte 200% (`EV-006`, `EV-002`); não houve revisão visual manual por capturas nesta etapa.

### Resultado da Etapa 4 (20 cenários fechados: 8 pendentes + 12 lacunas da Etapa 2)

- **20 `APROVADO`** (com composição registrada onde aplicável): `T041-069`–`T041-072`, `T041-088`–`T041-091`, `T041-004`, `T041-006`, `T041-007`, `T041-009`, `T041-019`, `T041-042`, `T041-043`, `T041-045`, `T041-046`, `T041-078`, `T041-080`, `T041-092`.
- **Matriz final:** **93 `APROVADO`** (100%), 0 `REPROVADO`, 0 `BLOQUEADO`, 0 `NÃO EXECUTADO`, 0 `PENDENTE`. Cobertura de execução 100%; taxa de aprovação 100%.
- **Classificação final:** `APROVADA COM RESSALVAS` — todos os cenários obrigatórios e complementares aprovados e zero problemas `Crítica`/`Alta`; permanecem abertos `P-001` (Média/P2) e `P-002` (Baixa/P3).

### Problemas

- Nenhum problema novo. `P-001` e `P-002` permanecem `ABERTO`/`NAO_REVALIDADO`.

### Registros atualizados

`MATRIZ-TESTES.md` (93/93 com resultado, estado, evidência e data), `EVIDENCIAS.md` (`EV-007`…`EV-013`), `PROBLEMAS.md`, `PROGRESSO.md`, `RETOMADA.md`, `RELATORIO-FINAL.md` (novo), índice `docs/testes/auditorias/README.md` e `docs/testes/procedimentos/aftc/README.md` não alterado. Nenhum código do app, spec ou dado real foi alterado; os arquivos temporários de teste foram removidos.

## Revalidação — Correções de P-001 e P-002 (2027-01-01)

- **Autorização:** «faça as correções» (correção dos problemas abertos da AFTC).
- **P-001 (Média/P2):** `LocationsScreen.kt` passou a ocultar «Mover exemplares» no menu do cartão quando `row.exemplarCount == 0` (mantendo «Excluir»); `LocationContentsViewModel.kt` só inicia o modo de seleção pela flag `mover=true` quando o primeiro conjunto de exemplares da localização não está vazio (em localização vazia o modo não abre). Testes: `LocationsTest#acoesFrequentesFicamVisiveisEMenuTemMoverExemplaresEExcluir` (agora com 2 exemplares), novo `menuDeLocalizacaoVaziaNaoOfereceMoverExemplares` e novo teste de VM `abrir com mover em localizacao vazia nao inicia selecao`.
- **P-002 (Baixa/P3):** KDoc de `ExemplarDependents` movido para imediatamente acima do tipo em `ItemRepositories.kt`; `ExemplarMoveRequest` ficou com o seu próprio KDoc.
- **Evidência `EV-014`:** JVM focado `LocationBatchMoveViewModelTest` 15/15, `LocationsViewModelTest` 4/4, `LocationsMessageTextTest` 4/4; instrumentado `LocationsTest` 9/9 OK no AVD API 36 (APKs de debug e de teste reconstruídos e reinstalados). 0 falhas.
- **Matriz:** `T041-074` e `T041-083` atualizados com a revalidação (`EV-014`), preservando as evidências anteriores; 93/93 `APROVADO`.
- **Problemas:** `P-001` e `P-002` passaram a `CORRIGIDO` / `REVALIDADO_OK`; nenhum problema aberto.
- **Relatório:** adendo em `RELATORIO-FINAL.md`; classificação atualizada para `APROVADA` conforme os critérios objetivos (93/93 cenários aprovados e zero problemas abertos).
