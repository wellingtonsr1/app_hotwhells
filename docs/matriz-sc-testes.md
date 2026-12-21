# Matriz de Rastreabilidade SC → Testes (T150 / Art. V.1–V.2)

**Data da última revisão**: 2026-12-10 (**anterior**: 2026-11-20)  
**Versão**: 0.1.0 (versionCode 1)  
**Conformidade**: Requisito FR-133, Artigos V.1 e V.2 da Constituição.

Esta matriz mapeia cada um dos 14 Critérios de Sucesso (**SC-001** a **SC-014**) da v1
([spec.md](../specs/001-diecast-collector/spec.md)) para a tarefa associada e o respectivo
teste automatizado ou procedimento de verificação.

> **Estado atual (2026-12-10, spec 020):** a matriz foi revista contra o código e os testes
existentes. Os desvios de escopo de novembro deixaram de existir: importação (SC-006),
relatórios (SC-007) e sugestões no cadastro (SC-010) foram entregues dentro da v1, a
importação foi endurecida na spec 014 e os capítulos 20, 30 e 31 do manual documentam as
três funções. Onde o resultado não foi medido de
novo nesta revisão, a coluna **Situação** aponta a evidência antiga e não afirma reexecução.
Ver [auditoria-documentacao-2026-12-10.md](./auditoria-documentacao-2026-12-10.md).

---

## 1. Matriz de Cobertura

| Critério | Descrição Resumida | Tarefa | Teste Automatizado / Procedimento de Verificação | Situação |
|---|---|---|---|---|
| **SC-001** | Registrar novo exemplar em < 20 s sem redigitar modelo/variante | T029, T030, T031 | `CatalogFlowTest.catalogoAteDoisExemplaresDaMesmaVariante` (executou em 15,7 s no emulador) e `AddExemplarViewModelTest` | **Aprovado** |
| **SC-002** | Com 10.000 exemplares, lista < 1 s e busca < 300 ms | T058 | Teste de carga de busca FTS4 e listagem (`SearchPerformanceTest.kt`) | *Pendente de execução de carga* |
| **SC-003** | 100% das funções essenciais funcionam em modo avião | T138 | 51 testes instrumentados executados com `airplane_mode_on=1` (`connectedDebugAndroidTest`) | **Aprovado** |
| **SC-004** | Exportar e reimportar em outro aparelho restaura 100% das entidades | T119, T120, T153 | `BackupServiceTest`, `BackupIntegrityTest` e `RestorePerformanceTest` | **Aprovado** |
| **SC-005** | Variantes diferentes não duplicam; dois exemplares da mesma variante sempre duplicam | T089, T090 | `DuplicateQueryTest` (4 testes) e `DuplicatesFlowTest` (1 teste instrumentado) | **Aprovado** |
| **SC-006** | Importação de 1.000 linhas com prévia e relatório de erros linha a linha | T107, T113, T151 | Entregue na v1 (T107/T113) e endurecida na spec 014: `ImportSourceTest`, `ImportOperationCorrelationTest` e o capítulo 31 do manual, com capturas `31b-previa-com-erros.png` e `31c-importacao-concluida.png` | **Entregue** (execução medida em 22/11/2026) |
| **SC-007** | Relatório PDF no aparelho em < 10 s para 1.000 exemplares | T109, T117, T152 | Entregue na v1 (T109/T117/T152): `TransferOutputTest`, `TransferWorkerCorrelationTest`, capítulo 30 e capturas `30b` a `30e` (PDF, CSV e XLSX abertos) | **Entregue** (tempo abaixo de 10 s não medido na revisão de 2026-12-10) |
| **SC-008** | Formulários não perdem dados sob interrupção (rotação, morte de processo) | T034, T047 | `SavedStateHandle` em `AddExemplarViewModelTest` e `DraftRepositoryTest` | **Aprovado** |
| **SC-009** | Nenhum dado sai do aparelho sem ação explícita | T139 | [docs/revisao-seguranca.md](./revisao-seguranca.md), `tools:node="remove"` para `INTERNET` no manifesto compilado | **Aprovado** |
| **SC-010** | Sugestões automáticas nunca gravam sem confirmação | T121, T122 | Entregue em parte: sugestões de fabricante e modelo no cadastro (spec 011, `AutocompleteTest`) e leitura de código de barras (capítulo 20) só preenchem após confirmação | **Parcial** (sugestão por ML Kit fora do escopo; leitura real de código de barras não concluída — lac-01) |
| **SC-011** | 95% dos cadastros concluídos de primeira sem erro de preenchimento | T138 | Medição de usabilidade de campo; fluxo automatizado sem barreiras em `CatalogFlowTest` | *Pendente de amostragem de usuários* |
| **SC-012** | Operável com leitor de tela e fonte máxima (200%) sem quebras | T130, T138 | Correções de layout aplicadas em `SettingsScreen`, `DashboardScreen`, `AppNavHost` e `CatalogScreen` | **Corrigido (aguarda revalidação visual)** |
| **SC-013** | Restaurar backup de 1.000 exemplares e 2.000 fotos em < 5 min | T153 | `RestorePerformanceTest.restauracaoDeMilExemplaresEDuasMilFotos` (medido em **554 ms**) | **Aprovado** |
| **SC-014** | Responder exemplares, modelos e investimento em < 10 s ao abrir | T050, T138 | Abertura fria em **2,07–2,56 s** no emulador e exibição imediata no `DashboardScreen` | **Aprovado** |

---

## 2. Garantia de Não-Orfandade

Nenhum Critério de Sucesso está desprovido de teste unitário/instrumentado correspondente ou de classificação formal de versão.

---

## 3. Spec 033 — Diagnóstico e suporte (2026-12-21)

| Critério | Teste / evidência | Situação |
|---|---|---|
| **SC-001** | `DiagnosticsListingTest` (ordem, filtros, detalhe) e `DiagnosticsScreenTest` | Coberto por testes unitários e de UI |
| **SC-002** | `DatabaseIntegrityTest` (domínio e dados) e `DiagnosticsIntegrityViewModelTest` | Coberto por testes unitários |
| **SC-003** | `DiagnosticsListingTest` (derivação de última integridade/backup/restauração) e `DiagnosticsScreenTest` | Coberto |
| **SC-004** | `BackupServiceTest` (validação, falhas, backup anterior preservado) | Coberto por testes unitários |
| **SC-005** | `BackupServiceTest` (`REPLACE`/`MERGE`, rollback, cancelamento) e `BackupScreenTest` | Coberto |
| **SC-006** | `DiagnosticsListingTest` (exportação) e `DiagnosticsPrivacyDeviceTest` (aparelho) | Coberto |
| **SC-007** | Suítes de domínio, dados, app e instrumentados listadas em `docs/validacao.md` | Verde em 2026-12-21 |
| **SC-008** | `DiagnosticsScreenTest` e `BackupScreenTest` (360 dp, fonte 200%) e capturas da validação manual | Coberto nos testes de janela |
| **SC-009** | `DiagnosticsIntegrityViewModelTest` (acionamento único) e `DatabaseIntegrityTest` (mutex) | Coberto por testes unitários |
