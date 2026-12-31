# Evidências — SPEC 039 (auditoria, Etapa 1)

Data: 2026-12-29. Estado no momento da análise: branch `main`, commit `fd7446e` («Ajusta tipografia e alinhamento do cartão do exemplar e do rótulo Foto»), 86 entradas no `git status` (69 modificados, 17 não rastreados). Nenhuma alteração de código, spec, banco ou teste foi feita nesta etapa.

## 1. Arquivos consultados

- AGENTS.md (regras de economia de tokens).
- `.specify/memory/constitution.md` (títulos e artigos I–VII: integridade, modularidade, segurança, usabilidade, qualidade, evolução, responsividade).
- `specs/039-integracoes-anuncios-negociacoes/` — `spec.md`, `plan.md`, `research.md`, `data-model.md`, `quickstart.md`, `validacao-manual.md`, `tasks.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`.
- `specs/007-negociar-qualquer-exemplar/spec.md` (trechos FR-516–FR-519, FR-527, revisão 2026-12-28).
- Código:
  - Domínio: `AdvertisementModels.kt`, `AdvertisementRules.kt`, `AdvertisementRepository.kt`.
  - Dados: `AppDatabase.kt` (VERSION 7, MIGRATION_6_7, CALLBACK), `DatabaseSchema.kt`, `AdvertisementEntity.kt`, `AdvertisementClosureEntity.kt`, `AppDatabase/7.json` (presença), `AdvertisementDao.kt`, `AdvertisementRepositoryImpl.kt`, `DuplicateRepositories.kt`, `FileBackupService.kt` (trechos 422, 884, 894), `BackupService.kt` (ReportEntity).
  - App: `AdsListViewModel.kt`, `AdsListScreen.kt`, `AdClosureDialogs.kt`, `AdEditorViewModel.kt` (runFinal/share), `AdTags.kt`, `NegotiationViewModel.kt`, `NegotiationScreen.kt`, `AppNavHost.kt` (rota e retorno), `strings.xml` (bloco de anúncios), `AdEditorScreen.kt`/`AdShareLauncher.kt` (grep).
- Testes: nomes de testes de `AdvertisementClosureRulesTest`, `AdvertisementRulesTest`, `AdvertisementRepositoryImplTest`, `NegotiationRepositoryTest`, `ExemplarAdAutoCloseTest`, `AdValidationPerformanceTest`, `MigrationTest`, `DatabaseIntegrityTest`, `AdvertisementClosureBackupTest`, `AdsListViewModelTest`, `AdEditorViewModelTest`, `NegotiationViewModelAdCloseTest`, `ExemplarNegotiationAutoCloseTest`, `AdClosureFlowTest`, `AdClosureAccessibilityTest`, `AdShareBlockedFlowTest`, `ExemplarAdAutoCloseFlowTest`, `AdEditorNavigationTest`, `HelpContextualCoverageTest`.

## 2. Verificação inicial

| Item | Estado observado |
|---|---|
| Branch | `main` |
| Commit | `fd7446e` |
| Alterações locais | 69 modificados + 17 não rastreados (inclui toda a SPEC 039 e correções de regressão da T059); nada commitado |
| Implementação da SPEC 039 | Presente e funcional no working tree; tarefas T001–T062 marcadas [x] em `tasks.md` |
| Banco | `AppDatabase.VERSION = 7`; migração `MIGRATION_6_7` registrada em `DatabaseModule`; schema 7 exportado (`schemas/.../7.json`); schemas 1–7 presentes |
| Migrações | `MIGRATION_1_2` … `MIGRATION_6_7` em `AppDatabase.kt`; `CALLBACK.onOpen` recria índices parciais de fingerprint e raridade |
| Backup | `DatabaseSchema.TABLES`, `EXPORT_TABLES` (derivado) e `MERGE_ORDER` incluem `advertisement_closure`; `ReportEntity` com «Encerramentos de anúncio» |
| Testes automatizados | Unitários: 28+ classes com cenários da 039 (detalhado na seção 3); instrumentados: `AdClosureFlowTest` (5), `AdClosureAccessibilityTest` (4), `AdShareBlockedFlowTest` (2), `ExemplarAdAutoCloseFlowTest` (1), mais regressões existentes |
| Ambiente de testes | Emulador `emulator-5554` (AVD `diecast_test`, API 36) ativo; `adb` em `.tools/android-sdk/platform-tools/adb`; JDK 17 em `.tools/jdk-17`; `JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew …` |
| Registros anteriores | Unitários verdes em 2026-12-29 (4 módulos); instrumentados 778/778 verdes em 2026-12-29 (logs em `.tools/connected-final-039.log`); nova rodada das classes de anúncios após ajuste visual do diálogo verde (`.tools/ui-close-tests2.log`, com 1 falha transitória de timeout em `AdClosureFlowTest.desistiDeVender...` aprovada ao repetir isolado em `.tools/ui-close-retry.log`) |
| APK release | Gerado em `app/build/outputs/apk/release/app-release.apk` (29/12 01:45), assinado com `keystore.properties`, 22,3 MB |

## 3. Cobertura automatizada mapeada (nomes exatos dos testes)

- Domínio: `AdvertisementClosureRulesTest` — 4 testes (descrição/limite, reativação, compartilhamento, itens de lote).
- Dados: `AdvertisementRepositoryImplTest` — 17 testes (12 da 038 + 5 de closeAd/closureTargets/validateShare/reativação/legado); `NegotiationRepositoryTest` — 16 (11 da 007 + 5 da 039: encerramento automático, troca, cancelamento, preservação, rollback, lote); `ExemplarAdAutoCloseTest` — 5; `AdValidationPerformanceTest` — 1.
- Migração/backup: `MigrationTest` — 14 (inclui `migracaoV6ParaV7AcrescentaEncerramentoDeAnuncio`); `AdvertisementClosureBackupTest` — 4; `DatabaseIntegrityTest` — 8 (atualizado para v7).
- ViewModel: `AdsListViewModelTest` — 12 (inclui desisti, outro motivo, compartilhar/reativar bloqueados, lote, histórico, toques repetidos; mantém teste do caminho antigo «concluir pede confirmação»); `AdEditorViewModelTest` — 42 (inclui compartilhar revalida exemplares, encerrado/retirado não compartilham); `NegotiationViewModelAdCloseTest` — 8; `ExemplarNegotiationAutoCloseTest` — 4.
- Interface: `AdClosureFlowTest` — 5 (Vendido completo; Desisti + reativar; Outro motivo; lote até a tela de negociação; legado/histórico); `AdClosureAccessibilityTest` — 4; `AdShareBlockedFlowTest` — 2; `ExemplarAdAutoCloseFlowTest` — 1 (venda).
- Ajuda: `HelpContextualCoverageTest` verifica «Encerrar anúncio», «Desisti de vender», «Outro motivo», «Reative antes de compartilhar».

## 4. Ausências e lacunas de evidência (ligadas a PROBLEMAS.md)

- Sem teste de conclusão instrumentada de **Trocado** pelo anúncio (T039-058/059) e de **troca pela ficha** (T039-075).
- Sem conclusão instrumentada de **lote** pelo anúncio (T039-112); o teste para na tela «Encerrar anúncio como trocado».
- Sem teste de rollback em `closeAd`/reativação (T039-096, T039-130).
- Sem teste de concorrência simultânea (T039-164).
- Sem teste de movimentação financeira da venda (T039-028).
- Sem teste de paisagem/tema claro-escuro/dobra/TalkBack (T039-024, T039-207/208/211/221–223).
- Sem teste negativo de UI para ausência das ações antigas (T039-005) e para CLOSED/WITHDRAWN no menu (T039-003/004).
- Sem teste do contador de 200 caracteres na UI (T039-018) e do bloqueio > 200 pela UI (T039-017).

## 5. Comandos de verificação usados (somente leitura)

- `git branch --show-current`, `git log -1 --oneline`, `git status --short`, `git diff --stat`.
- Greps direcionados em `core/domain`, `core/data`, `app/src/main`, `app/src/test`, `app/src/androidTest`, `strings.xml`, `specs/`.
- Extração de nomes de testes por script Python (somente leitura).
- `adb devices` (emulador presente).
- Nenhum teste, build, migração ou alteração de dados foi executado nesta etapa.


---

# Evidências — Etapa 2 (execução unitária/dados/ViewModel)

Data: 2026-12-29. Estado no momento: branch `main`, commit `fd7446e`, 86 entradas no `git status` (inalterado desde o checkpoint; nenhum arquivo do projeto modificado pela auditoria). Emulador não estava ativo (`adb devices` vazio); não usado na E2.

## 6. Execução da suíte unitária

- Comando: `JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :core:domain:test :core:data:test :core:ui:test :app:testDebugUnitTest --rerun-tasks --console=plain`.
- Log: `.tools/audit039-etapa2-unit.log`; resultado `BUILD SUCCESSFUL in 5m 24s`; 146 tarefas executadas (146 executed); `EXIT=0`.
- Contagem por módulo (XML de `build/test-results`):
  - `:core:domain:test` — 41 classes, 292 testes, 0 falhas, 0 erros, 0 ignorados.
  - `:core:data:testDebugUnitTest` — 81 classes, 542 testes, 0 falhas, 0 erros, 0 ignorados.
  - `:core:ui:testDebugUnitTest` — módulo sem testes (`src/test` inexistente; 0 testes).
  - `:app:testDebugUnitTest` — 78 classes, 487 testes, 0 falhas, 0 erros, 0 ignorados.
  - **Total: 1321 testes executados, 0 falhas, 0 ignorados.**
- Desempenho (T039-242): `AdValidationPerformanceTest.validacoesEListagemComDezMilExemplaresECinquentaMilFotos` verde, 1,262 s.

## 7. Verificações pontuais da E2 (leitura direcionada)

| Item | Resultado |
|---|---|
| P-011 / T039-028 / T039-054 | «Lançamento financeiro» = negociação `CLOSED` listada por `FinanceDao.observeDisposals` (venda com valor, troca com `amount` nulo); `movement` é tabela de localização (FR-091). Coberto por `FinanceRepositoryTest.vendas e trocas concluidas ficam fora do investimento e no historico`. Sem assert de `observeDisposals` no fluxo do anúncio. |
| P-002 / T039-035 | `NegotiationViewModel.preselectType` retorna se há negociação ativa; o tipo efetivo vem da negociação ativa. Não há teste que valide tipo ativo divergente de `closeReason`. Divergência confirmada. |
| P-012 / T039-096 / T039-130 | Nenhum teste injeta falha em `closeAd` ou em reativação; só `NegotiationRepositoryTest.falha no encerramento automatico desfaz a conclusao inteira` (venda). |
| T039-088 | `AdvertisementRepositoryImplTest.closeAd valida descricao e recusa sold traded` aceita 200 caracteres e recusa 201. |
| T039-118/119/120 | `AdvertisementRepositoryImplTest.reativacao valida exemplares limpa campos e preserva historico` cobre SOLD; domínio cobre status != OWNED e ausência (`AdvertisementClosureRulesTest`). |
| T039-194/197/192/193 | `AdvertisementClosureBackupTest` tem 4 testes: roundtrip (1 encerramento), pacote antigo, vínculo inválido em replace e em mesclagem; sem cenário de lote, 2 encerramentos ou coluna do anúncio com vínculo inválido. |
| T039-232 | `HelpContextualCoverageTest` não verifica texto de legado. |
| T039-245/246 | Sem assert em `history_entry`/`AuditLogWriter` nos testes de anúncio/negociação. |
| T039-109/125 | Sem teste de reativação de lote. |
| T039-164 | Sem teste de concorrência simultânea. |

## 8. Limitações

- Sem emulador ativo: cenários E3 (instrumentados) não foram executados nesta etapa.
- Nenhum arquivo de código, spec, banco, migração ou teste foi alterado; nenhum commit/push/merge.


---

# Evidências — Etapa 2 (testes funcionais em ambiente isolado)

Data: 2026-12-29. Estado: branch `main`, commit `fd7446e`, 86 entradas no `git status` (inalterado; nenhum arquivo do projeto modificado pela auditoria).

## 9. Ambiente e dados de teste

- Emulador `diecast_test` (API 36, `emulator-5554`), iniciado do zero.
- App debug `br.com.diecastcollector.debug` (APK `app/build/outputs/apk/debug/app-debug.apk`).
- Banco de teste `databases/diecast.db` (isolado no AVD): semeado via `adb shell run-as ... sqlite3` com 14 exemplares e 10 anúncios (individuais e lotes; status AVAILABLE/CLOSED/WITHDRAWN; exemplares OWNED/SOLD/TRADED). Nenhum dado do usuário foi usado.
- O banco de teste foi descartado; o AVD é de teste.

## 10. Logs de execução

- `.tools/audit039-e2-funcional-targeted.log` — 12 testes, 0 falhas, `BUILD SUCCESSFUL` em 2m39s (AdClosureFlowTest, AdClosureAccessibilityTest, AdShareBlockedFlowTest, ExemplarAdAutoCloseFlowTest).
- `.tools/audit039-e2-funcional-relacionados.log` — 18 testes, 0 falhas, `BUILD SUCCESSFUL` em 1m40s (AdEditorNavigationTest, DuplicatesFlowTest, DuplicatesResponsiveTest, DuplicatesUnchangedTest, ExemplarNegotiationLifecycleTest, ExemplarAvailabilityFlowTest).

## 11. Evidências visuais (manual UI)

Pasta `specs/039-integracoes-anuncios-negociacoes/auditoria/evidencias-etapa2/` — 29 capturas:

- Grupo 1 (Vendido pelo anúncio): `g1-ad1-menu.png`, `g1-ad1-dialog-motivos.png`, `g1-ad1-confirmacao-vendido.png`, `g1-ad1-negociacao-modo-venda.png`, `g1-ad1-venda-valor-vazio.png`, `g1-ad1-venda-valor-vazio-2.png`, `g1-ad1-venda-concluida.png`.
- Grupo 2 (legado/reativação): `g2-legado-historico.png`, `g2-reativar-bloqueado-sold.png`, `g2-reativar-legado.png`.
- Grupo 3 (Outro motivo): `g3-outro-motivo-passo1.png`, `g3-outro-motivo-erro-vazio.png`, `g3-outro-motivo-erro-201.png`, `g3-outro-motivo-historico.png`.
- Grupo 4 (compartilhar bloqueado exemplar vendido): `g4-compartilhar-exemplar-vendido-bloqueado.png`.
- Grupo 5 (lote/troca): `g5-compartilhar-lote-parcial-bloqueado.png`, `g5-lote-confirmacao-troca.png`, `g5-lote-seletor.png`, `g5-lote-tela-troca.png`, `g5-lote-troca-dialogo.png`, `g5-lote-troca-concluida.png`.
- Grupo 6 (Desisti): `g6-desisti-confirmacao.png`, `g6-desisti-concluido.png`.
- Grupo 7 (reativação de lote): `g7-lista-fim.png`, `g7-reativar-lote-bloqueado.png`, `g7-reativar-lote-permitido.png`.
- Grupo 8 (compartilhar ativo): `g8-compartilhar-ativo.png`.
- Grupo 9 (ficha): `g9-ficha-negociar.png`, `g9-ficha-troca-concluida.png`.

## 12. Evidências de persistência (banco de teste)

- Venda pelo anúncio (ad1/e1): `advertisement` ad1 CLOSED, closure_reason SOLD, closed_at 1798513200000 (29/12/2026 00:00), closed_negotiation_id = negociação; `exemplar` e1 SOLD; `advertisement_closure` 1 linha (SOLD); `negotiation` SALE CLOSED 12000; `negotiation_event` «Reservado para negociação» e «Venda concluída» 12000; `history_entry` advertisement/status, closure_reason e exemplar/status.
- Outro motivo (ad2): WITHDRAWN/OTHER, descrição gravada, closed_at, closure row; depois reativado (campos nulos) mantendo a linha de histórico; então troca pela ficha: ad2 CLOSED/TRADED com 2 linhas históricas (OTHER e TRADED).
- Desisti (ad10/e14): WITHDRAWN/GAVE_UP, descrição nula, closure row; e14 OWNED e row_version 0.
- Troca pelo anúncio em lote (ad4/e5/e6): ad4 CLOSED/TRADED com vínculo; e5 TRADED (row_version 1); e6 permaneceu SOLD; negociação TRADE CLOSED com amount nulo; `movement` e `acquisition` sem registros; `observeDisposals` (negociação CLOSED) lista SALE com 12000 e TRADE sem valor.
- Reativação: ad9 (legado) e ad5 (lote, todos OWNED) → AVAILABLE com campos nulos; ad1 (e1 SOLD) e ad6 (e10 TRADED) permaneceram CLOSED.
- Legado (ad9): sem closure_reason/closed_at e sem linha em advertisement_closure antes de reativar.

## 13. Observações e problemas

- **P-016 (novo)**: na conclusão da venda com valor vazio, o diálogo permanece aberto e nada é gravado, mas a mensagem «Informe o valor recebido para concluir a venda.» não fica visível (state.message da tela fica encoberto pelo diálogo). Evidências `g1-ad1-venda-valor-vazio.png` e `-2.png`.
- **T039-017**: a digitação de 201 caracteres via `adb input text` foi truncada pelo IME (51 caracteres), impedindo validar o limite pela UI; o limite é coberto por teste de dados E2.
- **Limitacões**: o banco de teste foi semeado com SQL direto; ad5/ad6 nasceram sem linha em advertisement_closure, o que é limitação dos dados de teste (não do app). A lista de Meus anúncios foi recarregada por reinício do app após edições externas do banco de teste.


---

# Evidências — Etapa 3 (testes avançados, transações e integridade)

Data: 2026-12-29. Base: `main`, commit `fd7446e`, 86 entradas no `git status` (inalterado). Nenhum código de produção, spec, teste ou banco real foi alterado. Banco de teste do AVD `diecast_test` copiado por dump SQL (`sqlite3 .dump`) para `/tmp/audit039-e3/` (descartável).

## 14. Verificação do banco de teste v7

- `PRAGMA integrity_check = ok`; `PRAGMA foreign_key_check = []`.
- Contagens: 10 anúncios, 14 exemplares, 3 negociações (todas CLOSED), 5 linhas em `advertisement_closure`, 16 em `history_entry`, 6 eventos; `movement = 0` e `acquisition = 0`.
- Invariantes: 0 closures duplicadas; 0 exemplares com mais de uma negociação ativa; 0 itens órfãos; 0 anúncios ativos com exemplar fora do acervo originados pela app (ad8/e12 SOLD é caso semeado; ad6/ad7 sem linha de closure são limitação de dados semeados).
- Negociações: 1 SALE CLOSED com 12000 (e1), 2 TRADE CLOSED sem valor (e5, e2), cada uma com 2 eventos; anúncios ad1/ad4/ad2 fechados com vínculo; ad10 WITHDRAWN GAVE_UP; ad5/ad9 reativados.

## 15. Transações e concorrência (SQL em cópia descartável)

Arquivo: `evidencias-etapa3/transacoes-concorrencia.txt` (script em `/tmp/audit039-e3/run_e3.py`).

- A1 — update otimista: 1ª atualização altera 1 linha; 2ª com `row_version` antiga retorna 0 linhas (equivalente a StaleWrite); ad3 RESERVED/1.
- A2 — falha no meio de closeAd (trigger BEFORE INSERT em advertisement_closure): rollback; ad8 permanece AVAILABLE, sem closure.
- A3 — falha por versão divergente na atualização do exemplar após fechar negociação e inserir evento: rollback; negociação OPEN, 0 eventos, exemplar OWNED/5.
- A4 — dois inserts diretos de evento em negociação CLOSED são aceitos pelo schema (sem restrição única); a app bloqueia por status (R-11).
- A5 — FK inexistente em advertisement_item rejeitada; `foreign_key_check=[]`.
- A6 — `integrity_check=ok`.

## 16. Migração 6→7 (bancos descartáveis)

Arquivo: `evidencias-etapa3/migracao-6-7.txt`. Esquema v6 obtido de `schemas/6.json`; SQL copiado de `MIGRATION_6_7` e `CALLBACK.onOpen`.

- B1 — banco vazio: migração ok; `user_version=7`; `advertisement_closure` criada; 4 colunas novas; `integrity_check=ok`; `foreign_key_check=[]`.
- B2 — banco com dados (anúncios AVAILABLE/CLOSED/BATCH WITHDRAWN, itens, pagamentos, negociações OPEN/CLOSED, eventos, histórico, ofertas): contagens preservadas (3/3/2/2/2/1/0), campos novos NULL nos anúncios antigos, índices parciais recriados, FK ok; closure com vínculo válido aceita; DELETE de negociação sem eventos → SET NULL em `advertisement.closed_negotiation_id`; DELETE de negociação com eventos → rejeitado (FK negotiation_event RESTRICT).
- B3 — falha injetada no meio: rollback integral; `user_version=6`, sem colunas novas, sem tabela closure, dados preservados, `integrity_check=ok`.

## 17. Verificação no app (AVD de teste)

- ad7 com `closure_reason='BOGUS'`: lista mostra «Encerrado» + «Motivo não informado», sem crash (`e3-estado-inconsistente-lista.png`).
- ad3 RESERVED: menu mostra Encerrar anúncio, Compartilhar, Marcar disponível, Ver histórico (`e3-menu-reserved.png`).

## 18. Testes automatizados avaliados (E2, XML em `build/test-results`)

MigrationTest 14, DatabaseIntegrityTest 8, AdvertisementRepositoryImplTest 17, NegotiationRepositoryTest 16, ExemplarAdAutoCloseTest 5, AdvertisementClosureRulesTest 4, AdvertisementClosureBackupTest 4, BackupServiceTest 20, FinanceRepositoryTest 5, AdValidationPerformanceTest 1, AdsListViewModelTest 12, AdEditorViewModelTest 42, NegotiationViewModelAdCloseTest 8, ExemplarNegotiationAutoCloseTest 4; todos verdes, 0 falhas. Instrumentados: 30 verdes (logs E2).


## 19. Evidências da Etapa 4 (2026-12-29)

Arquivos em `auditoria/evidencias-etapa3/` (capturas manuais da E4):

- `e4-menu-withdrawn.png` — menu «Mais ações» de anúncio WITHDRAWN: só «Ver histórico de encerramentos» (T039-004 aprovado).
- `e4-contador-outro-motivo.png` — passo «Outro motivo» (T039-017/018).
- `e4-contador-200.png` — contador visível acima do limite (243/200).
- `e4-outro-motivo-201.png` — erro inline «A descrição deve ter até 200 caracteres.» com 244/200; ad3 permaneceu RESERVED.
- `e4-dialogo-tema-escuro.png` — diálogo em tema escuro.
- `e4-dialogo-paisagem.png` / `e4-dialogo-paisagem-scroll.png` — diálogo em paisagem, rolável.
- `e4-dialogo-fonte-200.png` / `e4-dialogo-fonte-200-scroll.png` — diálogo com fonte 200%, rolável; todas as opções alcançáveis após rolagem.
- `e4-dialogo-selecao-vendido.png` — seleção de motivo.
- `e4-financeiro.png` — tela Financeiro: R$ 120,00 em vendas (1 Venda), 2 Trocas concluídas.

Outras observações E4:
- Rotação durante diálogo fecha o diálogo (P-017); dialog não persiste estado.
- Menu de ad10 (R$110, WITHDRAWN) e ad7 (R$107, CLOSED) sem «Encerrar anúncio»; ações antigas «Negociação concluída»/«Retirar» ausentes nas telas observadas.
- TalkBack não disponível/inoperante no AVD sem janela; contraste não medido; dobra não testada; 360dp/tablet cobertos por `AdClosureAccessibilityTest` (verde na E2), sem captura manual.
- Emulador restaurado: fonte 1.0, tema claro, rotação automática; ad3 segue RESERVED; nenhum dado de teste novo semeado.

## 20. Verificação manual das correções no AVD (2026-12-29)

- P-002: `e5-fix-p002-mismatch.png` — anúncio R$101 (e1) com negociação ativa TRADE e escolha «Vendido»: tela mostra o aviso «Este exemplar já tem uma negociação ativa de outro tipo...» e a negociação ativa «Troca / Concluir troca».
- P-016: `e5-fix-p016-venda-vazia.png` — diálogo «Concluir venda» com valor vazio e toque em «Concluir»: erro inline «Informe o valor recebido para concluir a venda.» exibido; diálogo permanece aberto; nada gravado.
- P-017: `e5-fix-p017-rotacao.png` — diálogo «Encerrar anúncio» aberto em anúncio em lote e rotação para paisagem: diálogo permanece aberto com as opções.
- Banco de teste do AVD recriado do seed de teste (`/tmp/seed039.sql`) e negociações de teste inseridas para e1 (TRADE) e e12 (SALE); configurações restauradas (retrato, rotação automática).

## 21. Nova rodada de revalidação — análise de impacto (Etapa 1, 2026-12-31)

- Pedido: «Execute a AFTC da SPEC 039.» Auditoria anterior (4 etapas, 2026-12-29) reutilizada no mesmo diretório; sem recriação (índice `docs/testes/auditorias/README.md`).
- Baseline da auditoria concluída: commit `d0d20a3` (auditoria original registrada sobre `fd7446e` + working tree).
- Novo baseline: HEAD `228ded2` (2026-12-31 03:05), branch `main`; working tree com 58 entradas (inclui `AdEditorScreen.kt` e `AdsImageWriter.kt` modificados — ajuste local de layout em fonte > 1,3 e arte; documentos/evidências da auditoria 038).
- Evidência gerada (comandos somente leitura): `evidencias-revalidacao/EV-021-diff-revalidacao-2026-12-31.txt`.
- Alterações em `d0d20a3..HEAD` que impactam a SPEC 039:
  1. `NegotiationViewModel.kt` / `NegotiationScreen.kt` — após concluir venda/troca há oferta de comprovante (`ReceiptOfferPending`); no modo anúncio (`fromAd`) `finished` só ocorre em «Concluir sem comprovante»; «Emitir comprovante» abre a tela de comprovante e o retorno chama `onReceiptFlowClosed()`.
  2. `AdsListViewModel.kt` / `AdsListScreen.kt` / `AdClosureDialogs.kt` — histórico recarrega ao abrir (`LaunchedEffect(historyAdId)`); ação «Emitir/Ver comprovante» por linha do histórico (`onOpenReceipt`); cartão de anúncio sem preço exibe «Disponível para troca».
  3. `AdEditorViewModel.kt` / `AdEditorScreen.kt` — troca pura dispensa preço/condição/pagamento; sincronização de disponibilidade; reabertura infere `TRADE`; ajuste local de layout (campos empilhados com fonte > 1,3).
  4. Persistência — `AdvertisementEntity.priceMode` anulável; `AppDatabase.MIGRATION_8_9` recria `advertisement` sem perda; schema `9.json`; `DatabaseSchema` e `ReferencedImagePaths` atualizados.
  5. `AdvertisementRepositoryImpl.kt` não foi alterado em `d0d20a3..HEAD` (regras da 039 preservadas). `AppNavHost.kt` ganhou rotas de comprovante e retorno.
- Ambiente no início desta etapa: `adb devices` sem dispositivos (emulador inativo); AVD `diecast_test` disponível em `.tools/avd`; JDK 17 em `.tools/jdk-17`. Nenhum teste de comportamento foi executado nesta etapa.
- Nenhum arquivo de produção, spec ou teste foi alterado nesta etapa; sem commit, push ou merge.
- Origem das alterações confirmada pelo responsável em 2026-12-31: os ajustes nas áreas da SPEC 039 decorrem da implementação da SPEC 040 (comprovantes de vendas e trocas) e são necessários. A revalidação confirma que a integração da SPEC 039 permanece correta após esses ajustes.

## 22. Revalidação — Etapa 2 (execução, 2026-12-31)

Arquivos em `auditoria/evidencias-revalidacao/`:

- `EV-021-diff-revalidacao-2026-12-31.txt` — análise de impacto (Etapa 1).
- `EV-022-suite-unitaria-2026-12-31.log` — suíte unitária completa (`BUILD SUCCESSFUL in 5m 19s`; EXIT 0).
- `EV-023-instrumentados-2026-12-31.log` — 16 classes instrumentadas; 47 testes executados; 45 aprovados; 2 reprovados.
- `EV-024-instrumentados-repeticao-falhas-2026-12-31.log` — repetição isolada das 2 classes com falha; falhas determinísticas.
- `EV-025-resumo-etapa2-2026-12-31.txt` — resumo consolidado (contagens, classes, causa das falhas).

Ambiente: emulador `diecast_test` (API 36, `emulator-5554`) iniciado em modo headless; banco de teste do app de debug (dados dos testes instrumentados; nenhum dado real).

Resultados:
- Suíte unitária: domain 341, data 1230 (debug+release), app 524 — 2095 execuções, 0 falhas, 0 erros, 0 ignorados; `core:ui` sem testes.
- Instrumentados: 45/47 verdes. Falhas: `ExemplarNegotiationFlowTest.abrirConcluirVendaPelaFichaAtualizaListaEDuplicados` e `ExemplarNegotiationLifecycleTest.vendaTrocaECancelamentoPelaFicha` (timeout ao esperar «Venda concluída.», porque a oferta de comprovante da SPEC 040 antecede a mensagem). Problema **P-018**.
- Revisão estática: `AdsListScreen.kt:93-96` mantém `rememberSaveable` (P-017); `NegotiationScreen.kt:429` mantém a validação inline de valor vazio (P-016).
- Nenhum código, spec ou teste foi alterado; sem commit, push ou merge.

## 23. Revalidação — Etapa 3 (integridade e integração, 2026-12-31)

Arquivos em `auditoria/evidencias-revalidacao/`:

- `EV-026-integridade-migracao-2026-12-31.txt` — diagnóstico da migração 8→9 com FKs ativas durante a migração (12 PASS / 1 FAIL; ver R-13).
- `EV-027-integridade-migracao-app-2026-12-31.txt` — simulação com o comportamento do app (FKs desligadas no onUpgrade; ligadas no onOpen): **13 PASS / 0 FAIL**.
- `EV-028-resumo-etapa3-2026-12-31.txt` — resumo consolidado.
- Script descartável (fora do controle de versão): `.tools/audit039-e3-reval/run_e3_reval.py`; bancos descartáveis em `.tools/audit039-e3-reval/`.

Resultados:
- Migração 8→9 preserva `advertisement` (3 linhas, valores originais), `advertisement_item` (2), `advertisement_payment` (1), `advertisement_closure` (1), `negotiation`, `negotiation_event` e `exemplar`; `price_mode` aceita nulo e as colunas conferem com o schema 9; 3 índices e FK (`closed_negotiation_id` → `negotiation` SET NULL) recriados; `PRAGMA foreign_key_check` vazio.
- Integridade: CASCADE (anúncio → itens/pagamentos/closures), RESTRICT (exemplar referenciado), SET NULL (negociação → vínculo do anúncio); rollback em falha de FK preserva o estado; `row_version` obsoleto afeta 0 linhas.
- Base automatizada verde da Etapa 2: MigrationTest 15, DatabaseIntegrityTest 9, AdvertisementClosureBackupTest 5, BackupServiceTest 20, ReceiptBackupTest, AdvertisementRepositoryImplTest 25, NegotiationRepositoryTest 16, ExemplarAdAutoCloseTest 5, BackupIntegrityTest (instrumentado), AdClosureReceiptFlowTest e AdClosureHistoryReceiptTest.
- Risco novo R-13 (Baixo): o `DROP TABLE advertisement` da migração 8→9 cascateia se executada com FKs ativas; no app a migração roda antes do onOpen, com FKs desligadas, então não ocorre.
- Nenhum código, spec ou teste foi alterado; sem commit, push ou merge.

## 24. Revalidação — Etapa 4 (UX, acessibilidade, regressão e consolidação, 2026-12-31)

Ambiente: AVD `diecast_test` (API 36, `emulator-5554`); APK debug instalado (`br.com.diecastcollector.debug`), banco de teste próprio do app (v9) com dados fictícios semeados em cópia descartável (1 fabricante, 1 modelo, 1 variante, 1 exemplar `HW-9001` OWNED, 1 anúncio individual AVAILABLE a R$ 120,00). Configurações restauradas ao final (rotação automática e retrato). Scripts descartáveis em `.tools/audit039-e4-reval/` (fora do controle de versão).

Revalidação manual (capturas em `auditoria/evidencias-revalidacao/`):
- **P-017 / T039-205** — menu ⋮ → Encerrar anúncio em retrato (EV-029, «Continuar» desabilitado); tocar «Vendido» e girar para paisagem: o diálogo permaneceu aberto com «Vendido» selecionado e «Continuar» habilitado (EV-030). **REVALIDADO (APROVADO)**.
- **P-016 / T039-036** — Encerrar anúncio → Vendido → Continuar para venda → Abrir negociação → Concluir venda; diálogo com «Valor recebido (R$)» vazio (EV-031). Tocar «Concluir»: mensagem inline «Informe o valor recebido para concluir a venda.» exibida e o diálogo permaneceu aberto; nenhum dado gravado (EV-033; EV-032 registra o diálogo antes do erro). **REVALIDADO (APROVADO)**.
- Itens não viáveis no AVD headless permanecem como em 2026-12-29: TalkBack (T039-207, 221), contraste instrumental (T039-208), dobra (T039-222), aparelho físico/tablet (R-07). Paisagem/tema/fonte do diálogo mantêm as evidências da E4 anterior (o diálogo de encerramento não mudou visualmente). O histórico ganhou a ação de comprovante; coberta por `AdClosureHistoryReceiptTest` (3 testes verdes).
- Evidências da nova rodada: EV-021 a EV-025 (E1/E2), EV-026 a EV-028 (E3), EV-029 a EV-033 (E4).
- Nenhum código, spec ou teste foi alterado; sem commit, push ou merge.

## 25. Correção de P-018 e revalidação (2026-12-31)

- Autorização: «corrija» do responsável, após a recomendação da Etapa 4.
- Alteração: em `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ExemplarNegotiationFlowTest.kt` e `ExemplarNegotiationLifecycleTest.kt`, após «Concluir» (venda e troca), os testes aguardam e tocam «Concluir sem comprovante» antes de verificar «Venda concluída.» / «Troca concluída.» (mesmo padrão de `AdClosureFlowTest` e `ExemplarAdAutoCloseFlowTest`).
- Execução 1 (EV-034): as duas classes no AVD `diecast_test` — 2 testes, `BUILD SUCCESSFUL in 38s`, EXIT 0.
- Execução 2 (EV-035): 16 classes direcionadas — `Starting 47 tests`, `Finished 47 tests`, `BUILD SUCCESSFUL in 2m 52s`, EXIT 0 (zero falhas).
- Resultado: **P-018 corrigido e revalidado**; T039-234 e T039-236 passam a `APROVADO` (histórico de `REPROVADO`/P-018 preservado). Nenhum código de produção alterado; apenas testes instrumentados. Sem commit, push ou merge.
