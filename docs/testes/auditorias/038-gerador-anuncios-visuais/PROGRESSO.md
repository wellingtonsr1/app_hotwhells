# PROGRESSO — SPEC 038 — Gerador de anúncios visuais

## Rodada 2 — AFTC 2027-01-01 (concluída)

- **Motivo:** a SPEC 042 alterou o gerador de anúncios (6 novos modelos, `AdsStyle`, `AdsImageWriter`, seleção na etapa 4, textos e manual). As evidências da rodada 1 (2026-12-31) seguem preservadas; os cenários impactados voltaram a `NECESSITA REVALIDAÇÃO`.
- **Etapa atual:** 4 de 4 + revalidação de `P-006` (CONCLUÍDA em 2027-01-01).
- **Base:** `main` / `de5ce38` + alterações da SPEC 042 no working tree (sem commit).
- **Versão do procedimento AFTC:** 1.1.

### Etapa 1 — Rodada 2 (2027-01-01)

- Requisitos: `specs/038-gerador-anuncios-visuais/spec.md` (FR-001…FR-058, SC-001…SC-010) e SPEC 042 (ampliação para 9 modelos).
- Implementação alterada: `AdvertisementModels.kt` (enum com 6 valores novos), `AdvertisementRules.kt` (`individualTemplates`), `AdsStyle.kt` (tokens de forma e 6 paletas), `AdsImageWriter.kt` (fundos dos 6 modelos e uso dos tokens), `AdsContentMapper.kt` e `AdEditorScreen.kt` (rótulos), `strings.xml` e manual.
- Persistência: coluna `template` TEXT grava o nome do enum; sem migração; banco segue v9.
- Matriz: 73 cenários da rodada 1 (12 marcados `NECESSITA REVALIDAÇÃO`: `T038-035`…`T038-040`, `T038-042`, `T038-048`, `T038-063`, `T038-064`, `T038-066`, `T038-071`) + 10 novos (`T038-074`…`T038-083`) = 83 cenários.
- Problema estático novo: `P-006` (Baixa/P3) — spec/plano/quickstart/contratos da SPEC 038 e README ainda descrevem 3/4 modelos e não citam os 9 modelos da SPEC 042.
- Ambiente: AVD `diecast_test` (API 36) em execução (`emulator-5554`); APK release instalado; dados fictícios.
### Etapa 2 — Rodada 2 (2027-01-01)

- **JVM (EV-028):** suíte completa reexecutada (`--rerun-tasks`): 1518 testes, 0 falhas (`AdvertisementRulesTest` 26, `AdsImageWriterTest` 7, `AdvertisementRepositoryImplTest` 26, `AdEditorViewModelTest` 46, `AdsListViewModelTest` 12).
- **Instrumentado (EV-029):** `AdEditorNavigationTest` + classes de encerramento/compartilhamento de anúncios no AVD `diecast_test` API 36: 28/28 OK (72,9 s).
- **Visual (EV-030):** 22 imagens (18 combinações + 4 sem foto); 16 inspecionadas visualmente, sem corte/sobreposição e com identidades distintas.
- **Documentação (EV-031):** manual atualizado; documentos da SPEC 038 e README ainda com 3/4 modelos (`P-006`).
- **Cenários:** 12 `NECESSITA REVALIDAÇÃO` + 10 novos executados e registrados; 11 revalidados `APROVADO`, 1 `REPROVADO` (`T038-066`, `P-006`); 10 novos `APROVADO`; 61 da rodada 1 seguem `APROVADO` por reutilização de evidência. Acumulado: 82 `APROVADO`, 1 `REPROVADO`, 0 pendentes (83/83 executados).
- **Problemas:** `P-006` (Baixa/P3, `ABERTO`), único problema aberto; nenhum `Crítica`/`Alta`.
- **Limitações:** TalkBack falado não exercitado; medição de desempenho dos novos modelos feita em JVM/Robolectric; sem nova medição de UI no emulador (referência da rodada 1 em `EV-026`).
### Etapa 3 — Rodada 2 (2027-01-01)

- **Foco JVM (EV-032):** `AdvertisementRulesTest` 26, `AdvertisementClosureRulesTest` 4, `AdvertisementRepositoryImplTest` 26, `AdvertisementClosureBackupTest` 5, `MigrationTest` 15, `DatabaseIntegrityTest` 9, `ExemplarAdAutoCloseTest` 5, `NegotiationRepositoryTest` 16, `BackupServiceTest` 20 e harness descartável `Aftc038Rodada2TempTest` 1 — 128 testes, 0 falhas (log `EV-032-rodada2-integridade.log`).
- **Harness descartável:** backup/restauração com os 6 novos modelos + SPORT/BATCH; roundtrip preserva template, status, itens e pagamentos; `PRAGMA foreign_key_check` vazio e `PRAGMA integrity_check` = ok. Fonte em `evidencias/EV-032-harness-integridade.kt`; arquivo temporário removido do repositório.
- **App (EV-033):** `BackupExclusionTest` 2, `ExemplarDetailConflictTest` 5, `ExemplarNegotiationAutoCloseTest` 4, `NegotiationViewModelAdCloseTest` 12 — 23 testes, 0 falhas (log `EV-033-rodada2-integridade-app.log`).
- **Migração/backup:** schema v9 inalterado; `template` continua TEXT pelo nome do enum; anúncios antigos e novos convivem no mesmo banco.
- **Novo cenário:** `T038-084` (backup/restauração dos novos modelos) `APROVADO` com `EV-032`.
- **Problemas:** nenhum novo; `P-006` (Baixa/P3, `ABERTO`) permanece.
### Etapa 4 — Rodada 2 (2027-01-01)

- **UX/responsividade/acessibilidade:** cobertas por `EV-029`: 9 modelos selecionáveis em 360/700/1000 dp, paisagem e fonte 200%, tema claro/escuro, alvos ≥48 dp, etapa 4 mantida; contraste dos chips reutiliza o padrão MD3 medido na rodada 1; TalkBack falado não exercitado (limitação).
- **Regressão:** `EV-028` (JVM completa 1518/1518), `EV-029` (instrumentado de anúncios 28/28) e `EV-033` (integrações do app 23/23); nenhuma falha.
- **Relatório final:** `RELATORIO-FINAL.md` recebeu seção «Relatório da Rodada 2 — AFTC 2027-01-01».
- **Matriz consolidada:** 84 cenários — 83 `APROVADO`, 1 `REPROVADO` (`T038-066`, `P-006`), 0 pendentes; cobertura 100%; taxa de aprovação 98,8%.
- **Classificação:** `REPROVADA` por 1 cenário obrigatório reprovado (`P-006`, documentação, Baixa/P3). Sem problemas `Crítica`/`Alta`/`Média`.
- **Próxima ação:** nenhuma — rodada 2 encerrada.

### Revalidação — `P-006` (2027-01-01)

- **Autorização:** «autorizo a correção de P-006».
- **Correção:** documentação atualizada para os 9 modelos individuais + Lote no lote, com referência à SPEC 042: `spec.md` (FR-024, FR-025, SC-003), `plan.md`, `quickstart.md`, `contracts/ui-contract.md`, `contracts/ad-format.md`, `research.md`, `analysis.md`, `tasks.md` e `README.md`.
- **Evidência `EV-034`:** busca textual sem menções residuais a 3/4 modelos; `:tools:manualgen:test` (22 testes) e `HelpContextualCoverageTest` (6 testes) aprovados — 28 testes, 0 falhas (`BUILD SUCCESSFUL` em 1m34s).
- **Problemas:** `P-006` `CORRIGIDO` / `REVALIDADO_OK`; nenhum aberto.
- **Matriz:** `T038-066` passou a `APROVADO`; 84/84 `APROVADO` (100%); 0 `REPROVADO`.
- **Classificação:** `APROVADA`.

- **SPEC/feature:** 038 — Gerador de anúncios visuais
- **Diretório da auditoria:** `docs/testes/auditorias/038-gerador-anuncios-visuais/`
- **Versão do procedimento AFTC:** 1.1
- **Início:** 2026-12-31
- **Branch/commit de referência:** `main` / `d0d20a3` + correções locais não commitadas (SPEC 038, incluindo troca pura e banco v9)
- **Modo:** auditoria sem alteração de código, specs ou dados reais

## Estado atual

- **Etapa atual:** 4 de 4 + correções/revalidação + execução complementar dos 12 cenários restantes (2026-12-31)
- **Estado:** `CONCLUIDA` — classificação final `APROVADA` (73/73 `APROVADO`; `P-001`…`P-005` `REVALIDADO_OK`; limitações registradas: TalkBack não exercitado por áudio; tempos medidos em emulador)
- **Último teste concluído:** revalidação de `P-005` (`EV-027`) em API 36
- **Próximo teste:** — (nenhum cenário ou problema pendente)

## Etapas

| Etapa | Descrição | Estado | Concluída em | Resumo |
|---|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | 2026-12-31 | 73 cenários; 3 problemas documentais estáticos |
| 2 | Testes funcionais | CONCLUÍDA | 2026-12-31 | 52 `APROVADO`, 2 `REPROVADO`, 19 `NÃO EXECUTADO`; 1.480 unitários e 34 instrumentados aprovados; `P-004` aberto |
| 3 | Integridade e integração | CONCLUÍDA | 2026-12-31 | `EV-011` 0 falhas; integridade referencial, rollback, migração v8→v9, backup, idempotência e integração com negociação/comprovante confirmadas; nenhum problema novo |
| 4 | UX, acessibilidade, regressão e relatório final | CONCLUÍDA | 2026-12-31 | Relatório final emitido; revalidado em 2026-12-31 (`P-001`…`P-004` corrigidos); execução complementar dos 12 cenários restantes (`EV-017`…`EV-026`) resultou em 73 `APROVADO`, 0 `REPROVADO`, 0 `NÃO EXECUTADO`; `P-005` (`Baixa`/`P3`) aberto; classificação `APROVADA COM RESSALVAS` |

## Registro incremental

| Data/hora | Etapa | Grupo/teste | Resultado | Observação |
|---|---|---|---|---|
| 2026-12-31 | 1 | Análise de requisitos, código, testes e ambiente | CONCLUÍDO | Matriz com `T038-001`…`T038-073`; `P-001`…`P-003` |
| 2026-12-31 | 2 | Suítes unitárias (domínio, dados, app) | APROVADO | EV-001: 1.480 testes, 0 falhas |
| 2026-12-31 | 2 | Instrumentados (execução conjunta) | INTERROMPIDO | EV-002/EV-003 |
| 2026-12-31 | 2 | Instrumentados em lotes | APROVADO/REPROVADO | EV-004 14/14, EV-005 12/12, EV-006 5/5, EV-007 2/4 (falha), EV-009 1/1 |
| 2026-12-31 | 2 | Reprodução isolada `DuplicatesUnchangedTest` | REPROVADO | EV-008; `P-004` |
| 2026-12-31 | 2 | Análise documental (manual/spec) | REPROVADO | EV-010; `P-001`…`P-003` |
| 2026-12-31 | 3 | Reexecução focada de integridade/integração | APROVADO | EV-011: 0 falhas; nenhum problema novo |
| 2026-12-31 | 4 | Consolidação de UX/acessibilidade/regressão e relatório final | CONCLUÍDO | EV-012; `RELATORIO-FINAL.md`; classificação inicial `REPROVADA` |
| 2026-12-31 | 4 | Correção e revalidação de `P-001`…`P-004` | APROVADO | EV-013 (DuplicatesUnchangedTest 1/1) e EV-014 (manual/spec + testes de ajuda/manual); `T038-061` e `T038-066` → `APROVADO`; adendo no relatório; classificação `INCONCLUSIVA` |
| 2026-12-31 | 4 | Execução adicional de cenários (estado vazio + verificações estáticas) | APROVADO | EV-015/EV-016; 7 cenários → `APROVADO`; restam 12 `NÃO EXECUTADO`; classificação `INCONCLUSIVA` |
| 2026-12-31 | 4 | Encerramento da AFTC | CONCLUÍDO | Responsável optou por aceitar `INCONCLUSIVA`; 12 cenários `NÃO EXECUTADO` registrados como ressalva; nenhuma correção pendente |
| 2026-12-31 | 2/4 | Execução complementar dos 12 cenários restantes (`EV-017`…`EV-026`) | APROVADO | API 36 e API 26: ação por oferta, ausência com UNAVAILABLE/não OWNED, Meus anúncios/atalho, foto do exemplar, 4 modelos × 2 formatos, salvar/compartilhar offline, permissão API 26, foto removida, tema escuro/fonte 200%, responsividade e tempos; 12 cenários → `APROVADO`; `P-005` aberto (`Baixa`/`P3`) |
| 2026-12-31 | 4 | Correção e revalidação de `P-005` | APROVADO | `EV-027`: build debug e `AdEditorViewModelTest` aprovados; etapa 2 do lote com campos empilhados em fonte 200% e «Quantidade» em linha única; fonte normal preservada; `P-005` → `REVALIDADO_OK`; classificação `APROVADA` |
