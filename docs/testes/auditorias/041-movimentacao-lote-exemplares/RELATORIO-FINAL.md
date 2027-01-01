# RELATÓRIO FINAL DA AFTC — SPEC 041 — Movimentação em Lote de Exemplares entre Localizações

## 1. Identificação

- **Feature:** Movimentação em lote de exemplares entre localizações
- **SPEC relacionada:** `specs/041-movimentacao-lote-exemplares/spec.md`
- **Diretório da auditoria:** `docs/testes/auditorias/041-movimentacao-lote-exemplares/`
- **Versão do procedimento AFTC:** 1.1
- **Período:** 2026-12-31 a 2027-01-01

## 2. Escopo auditado

Funcionalidade da SPEC 041: seleção de exemplares na localização (incluindo sublocalizações), pesquisa e seleção em massa, escolha de destino ativo ou «Sem localização», observação, confirmação, execução em lote atômica, histórico e trilha de auditoria, contagens e integrações (catálogo, etiquetas, anúncios, negociações, financeiro, fotos, backup/restauração, relatórios), movimentação individual preservada, estados vazios/erro/cancelamento, rotação e morte de tela, acessibilidade, desempenho e regressão.

Auditoria somente leitura: nenhum código de produção, spec, requisito ou dado real foi alterado; nenhum commit/push/merge foi feito. Os testes temporários descartáveis usaram bancos fictícios/isolados e foram removidos após a execução.

## 3. Ambiente utilizado

- JVM com JDK 17 (`JAVA_HOME=.tools/jdk-17`); Gradle do projeto.
- Emulador Android `emulator-5554` (AVD `diecast_test`, Google `sdk_gphone64_x86_64`, API 36, 1080×2340, headless), com APKs de debug e de teste instalados em 2027-01-01.
- Testes JVM/Robolectric, testes instrumentados Compose e harnesses descartáveis com dados fictícios e bancos em memória/arquivo temporário; nenhum dado real do acervo.
- Branch `main`, commit `9fb077c` + alterações da SPEC 041 no working tree (sem commit).
- TalkBack ativo apenas durante `EV-009`; modo avião ativo apenas durante `EV-010`; ambos restaurados ao final.

## 4. Etapas executadas

| Etapa | Descrição | Estado | Resumo |
|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | Requisitos, código, persistência, integrações, riscos e matriz de 93 cenários revisados (2026-12-31); problemas estáticos `P-001` (Média/P2) e `P-002` (Baixa/P3) |
| 2 | Testes funcionais | CONCLUÍDA | JVM: app 546/0, domínio 341/0, dados 624×2/0; instrumentados: 5 classes, 49 testes, 0 falhas; 55 `APROVADO`, 12 lacunas `NÃO EXECUTADO`; `P-001` confirmado em execução |
| 3 | Integridade e integração | CONCLUÍDA | Harness descartável 7/7 (rollback, falha injetada, reabertura, integrações e backup/restauração), JVM focado 79/79, instrumentado 25/25; 18 cenários `APROVADO`; nenhum problema novo |
| 4 | UX, acessibilidade, regressão e relatório final | CONCLUÍDA | Desempenho (`EV-007`), contraste (`EV-008`), TalkBack (`EV-009`), offline (`EV-010`), fechamento das 12 lacunas da Etapa 2 (`EV-011`…`EV-013`); 20 cenários fechados; matriz 93/93 `APROVADO`; relatório emitido |

## 5. Cobertura

- **Testes planejados (Total):** 93
- **Não aplicáveis:** 0 (0%)
- **Total aplicável (Total − Não aplicáveis):** 93
- **Aprovados:** 93 (100%)
- **Reprovados:** 0 (0%)
- **Bloqueados:** 0 (0%)
- **Em execução:** 0 (0%)
- **Necessitam revalidação:** 0 (0%)
- **Não executados:** 0 (0%)
- **Pendentes:** 0 (0%)
- **Cobertura de execução ((Aprovados + Reprovados) ÷ Total aplicável):** 100%
- **Taxa de aprovação (Aprovados ÷ Total aplicável):** 100%

Cenários com aprovação por composição (registrados na matriz): `T041-012`, `T041-017`, `T041-028`, `T041-047`, `T041-051`, `T041-054`, `T041-061`, `T041-068`, `T041-071`, `T041-081`, `T041-087`, `T041-088`, `T041-093`.

## 6. Problemas

| Severidade | Aberto | Em correção | Corrigido (não revalidado) | Em revalidação | Revalidado OK | Revalidado falha | Descartado |
|---|---:|---:|---:|---:|---:|---:|---:|
| Crítica | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Alta | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Média | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| Baixa | 1 | 0 | 0 | 0 | 0 | 0 | 0 |

**Problemas pendentes (todos `ABERTO` / `NAO_REVALIDADO`):**
- `P-001` (Média/P2): o menu de três pontos do cartão da árvore oferece «Mover exemplares» em localização vazia (`exemplarCount = 0`), sem guarda; a tela de conteúdo sem itens não mostra a ação. Confirmado em execução (`EV-002`); tensão entre FR-803 (item no menu) e BR-824/FR-802 (ação só com exemplares).
- `P-002` (Baixa/P3): KDoc de `ExemplarDependents` posicionado acima de `ExemplarMoveRequest` em `ItemRepositories.kt` (defeito de documentação).

Nenhum problema novo foi aberto nas Etapas 3 e 4.

## 7. Evidências

- `EV-001` — JVM do app: `:app:testDebugUnitTest` 546/0 (`evidencias/EV-001-jvm-app.log`)
- `EV-002` — instrumentados funcionais: 5 classes, 49 testes, 0 falhas (`evidencias/EV-002-instrumentados-funcionais.log`, `EV-002-status.txt`)
- `EV-003` — JVM de domínio e dados: domínio 341/0, dados 624 (debug) + 624 (release)/0 (`evidencias/EV-003-jvm-core.log`)
- `EV-004` — harness descartável de integridade: 7/7; rollback total em falha injetada, exemplar removido, interrupção simulada (rollback), reabertura do banco, integrações intactas, backup/restauração com vínculo/movimento/histórico (`evidencias/EV-004-harness-etapa3.log`, `.kt`)
- `EV-005` — JVM focado da Etapa 3: core 53/53 (`LocationBatchIntegrityTest` 2, `ExemplarRepositoryTest` 17, `BackupServiceTest` 20, `ReportRepositoryTest` 8, `ReportsRepositoryTest` 6) e app 26/26 (`LocationBatchMoveViewModelTest` 14, `LocationBatchRulesTest` 8, `LocationsMessageTextTest` 4) (`evidencias/EV-005-jvm-core.log`, `EV-005-jvm-app.log`)
- `EV-006` — instrumentado de seleção/rotação: `LocationContentsBatchSelectionTest` 25/25 (`evidencias/EV-006-instrumentados-selecao.log`)
- `EV-007` — desempenho: `LocationBatchPerformanceTest` 2/2; abertura 392 ms, busca 192 ms, lote 100 em 724 ms, lote 1.000 em 1148 ms, todas as metas NFR-801 cumpridas (`evidencias/EV-007-desempenho.log`, `EV-007-desempenho-nfr.log`)
- `EV-008` — contraste: `LocationBatchContrastTest` 1/1 nos temas claro e escuro (`evidencias/EV-008-contraste.log`)
- `EV-009` — TalkBack ativo: `LocationBatchTalkBackTest` 1/1, árvore/semântica e `ACTION_CLICK` conferidos; sem escuta de áudio (`evidencias/EV-009-talkback.log`, `EV-009-talkback-logcat.txt`)
- `EV-010` — offline/modo avião: `LocationContentsBatchSelectionTest` 25/25 (`evidencias/EV-010-offline.log`)
- `EV-011` — harness descartável de dados: 9/9, fechando `T041-004`, `006`, `009`, `019`, `042`, `043`, `078`, `080`, `092` (`evidencias/EV-011-harness-etapa4-dados.log`, `.kt`)
- `EV-012` — harness descartável de VM: 2/2, cancelar destino e cancelar confirmação (`T041-045`, `T041-046`) (`evidencias/EV-012-harness-etapa4-vm.log`, `.kt`)
- `EV-013` — harness descartável de UI: 2/2, cancelar no sheet individual (`T041-007`) e aviso de localização arquivada (`T041-092`) (`evidencias/EV-013-harness-etapa4-ui.log`, `.kt`)
- Matriz completa em `MATRIZ-TESTES.md`; problemas em `PROBLEMAS.md`.

## 8. Limitações da auditoria

- A auditoria não alterou código nem testes; correções dependem de autorização expressa.
- O emulador foi usado em modo headless e por software; desempenho (`EV-007`) e TalkBack (`EV-009`) refletem o aparelho virtual, não hardware físico.
- `T041-051` (interrupção do app durante a execução) e `T041-087` (morte do processo na seleção) foram aprovados por composição: simulação SQL de rollback de transação não confirmada, testes de rollback total e restauração de `SavedStateHandle`; a morte real do processo não foi provocada.
- `T041-088` (TalkBack) foi validado por árvore de acessibilidade, ações e semântica com o serviço ativo; a fala/ordem percebida por áudio não foi ouvida. As duas primeiras tentativas falharam por diálogos de sistema do emulador (ANR do SystemUI e permissão de notificação do TalkBack); após limpar a tela, passou.
- `T041-068` (relatórios após lote) e `T041-071` (lote de 500) foram aprovados por composição (contagem por localização + testes de relatório; VM de volume + desempenho medido em 100 e 1.000).
- Não houve revisão visual manual por capturas nesta etapa; interface e responsividade foram verificadas por testes de UI (classes de janela, rolagem, barra fixa, tema e fonte 200%).
- As duas falhas instrumentadas pré-existentes fora do escopo (`SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao` e `HelpSequentialTest#ultimoCapituloNaoTemProximo`), documentadas em `docs/correcoes-falhas-regressao-2026-12-31.md`, não foram reexecutadas nesta auditoria.

## 9. Riscos residuais

- `P-001` aberto: o menu do cartão oferece a ação de movimentação em localização vazia, abrindo o modo de seleção sem itens; há contorno (tela vazia e botão desabilitado), mas o comportamento diverge de BR-824/FR-802.
- `P-002` aberto: KDoc trocado pode confundir manutenção; sem impacto funcional.
- Teste de TalkBack mostrou-se sensível a diálogos de sistema do emulador; em CI sem limpeza de estado pode falhar por ambiente, não por regressão.
- Morte real do processo durante a transação não foi exercitada em aparelho; a garantia vem do SQLite/Room e dos testes de rollback.
- Desempenho medido apenas em emulador virtual; em hardware antigo os tempos podem variar (metas provisórias NFR-801).

## 10. Recomendações

1. Corrigir `P-001`: esconder/desabilitar «Mover exemplares» no menu do cartão quando `exemplarCount = 0`, ou alinhar explicitamente FR-803 e BR-824 na SPEC, e revalidar `T041-074`/`T041-083`.
2. Corrigir `P-002`: mover o KDoc de `ExemplarDependents` para a declaração correta em `ItemRepositories.kt`.
3. Opcional: adicionar teste instrumentado do snackbar de erro (`T041-093`) e um teste de morte real do processo/ActivityScenario recreation durante o lote (`T041-051`, `T041-087`).
4. Em futuras execuções, limpar diálogos de sistema do emulador (ANR/permissão do TalkBack) antes de `LocationBatchTalkBackTest`, ou torná-lo mais tolerante à demora de inicialização do serviço.
5. Tratar as duas falhas instrumentadas pré-existentes fora do escopo para manter a suíte de regressão verde; repetir desempenho e TalkBack em hardware físico quando disponível.

## 11. Conclusão

**Classificação final:** APROVADA COM RESSALVAS

Todos os 93 cenários da matriz estão `APROVADO` com evidência registrada (`EV-001`…`EV-013`), incluindo os 80 cenários obrigatórios e os 13 complementares; cobertura de execução e taxa de aprovação de 100%. Não há problemas `Crítica` ou `Alta`, cenário `REPROVADO`, `BLOQUEADO` ou `NÃO EXECUTADO`. Permanecem abertos `P-001` (Média/P2) e `P-002` (Baixa/P3), além das limitações de ambiente registradas (emulador virtual, sem áudio do TalkBack, morte real do processo e revisão visual manual não executadas), o que enquadra a feature como `APROVADA COM RESSALVAS` conforme os critérios objetivos de `docs/testes/procedimentos/aftc/README.md`.

> Critérios objetivos de classificação: `docs/testes/procedimentos/aftc/README.md`.

---

# ADENDO — REVALIDAÇÃO DAS CORREÇÕES (2027-01-01)

Revalidação autorizada pelo responsável («faça as correções»). A classificação anterior (`APROVADA COM RESSALVAS`) permanece registrada como histórico; este adendo atualiza o estado.

## Correções aplicadas

- `P-001` (Média/P2): o menu do cartão da árvore oculta «Mover exemplares» quando `exemplarCount == 0` (`LocationsScreen.kt`); a flag `mover=true` só inicia o modo de seleção quando a localização tem exemplares no escopo (`LocationContentsViewModel.kt`). O menu continua com o item quando há exemplares (FR-803) e a localização vazia não oferece a ação (BR-824). Testes: `LocationsTest` atualizado para localização com 2 exemplares, novo `menuDeLocalizacaoVaziaNaoOfereceMoverExemplares` e novo teste de VM `abrir com mover em localizacao vazia nao inicia selecao`.
- `P-002` (Baixa/P3): KDoc de `ExemplarDependents` movido para acima do tipo correto em `ItemRepositories.kt`; `ExemplarMoveRequest` mantém o seu próprio KDoc.

## Evidências

- `EV-014`: JVM focado `LocationBatchMoveViewModelTest` 15/15, `LocationsViewModelTest` 4/4, `LocationsMessageTextTest` 4/4; instrumentado `LocationsTest` 9/9 OK no AVD API 36 (APKs de debug e de teste reconstruídos e reinstalados); 0 falhas (`evidencias/EV-014-revalidacao-jvm.log`, `evidencias/EV-014-revalidacao-instrumentado.log`).

## Cobertura e problemas

- Matriz: 93/93 `APROVADO` (100%); `T041-074` e `T041-083` atualizados com `EV-014`, preservando as evidências anteriores.
- `P-001` e `P-002`: `CORRIGIDO` / `REVALIDADO_OK`; zero problemas abertos; zero `Crítica`/`Alta`.

## Classificação atualizada

**Classificação final:** APROVADA

Critério objetivo: 100% dos cenários (obrigatórios e complementares) `APROVADO` com evidência; zero problemas `Crítica`, `Alta`, `Média` ou `Baixa` abertos; nenhum cenário obrigatório `REPROVADO`, `BLOQUEADO`, `NÃO EXECUTADO` ou `NECESSITA REVALIDAÇÃO`. Permanecem registradas como limitações da auditoria, sem status de problema, as condições de ambiente já documentadas na seção 8 (emulador virtual, TalkBack sem escuta de áudio, morte real do processo não simulada e ausência de revisão visual por capturas).
