# Tasks — Relatórios avançados da coleção (025)

**Spec**: `specs/025-relatorios-avancados/spec.md`
**Plan**: `specs/025-relatorios-avancados/plan.md`
**Branch alvo**: `025-relatorios-avancados`
**Estado**: todas as decisões de produto (PD-01 a PD-09) aprovadas em 2026-12-16; restam só pendências técnicas. Prontas para começar (T001).

## Decisões de base

- **PD-07 (decidido 2026-12-16)**: cada relatório tem estado próprio de filtros; não compartilhar filtros entre relatórios; voltar do drill-down preserva o estado do relatório aberto (FR-6163, FR-6168).
- **PD-09 (decidido 2026-12-16)**: RF03 abre com «Últimos 30 dias» (FR-6060); RF02 abre com «Valor estimado» (FR-6040).
- **PD-01 (decidido 2026-12-16)**: todos os status (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`) entram nos relatórios, com saídas identificadas separadamente; SC-005 compara o subconjunto `OWNED` e a nota de origem explica a diferença.
- **PD-02 (decidido 2026-12-16)**: linha = exemplar em RF02/RF05, com modelo e variante como identificação.
- **PD-04 (decidido 2026-12-16)**: gráficos nativos (Compose Canvas), sem biblioteca externa.
- **PD-05 (decidido 2026-12-16)**: PDF com indicadores e tabelas, XLSX com abas, CSV com a tabela principal; escritores existentes reutilizados.
- **PD-06 (decidido 2026-12-16)**: RF06 mostra só o estado atual, com a nota «Evolução histórica não disponível»; sem nova tabela ou migração.
- **PD-03 (decidido 2026-12-16, pela recomendação)**: «Categoria» não está disponível (sem campo no modelo); «Situação do exemplar» não é filtrável na v1; todos os status entram (PD-01). Nenhuma tela oferece filtro de Categoria ou de Situação (FR-6167).
- **PD-08 (decidido 2026-12-16, pela recomendação)**: RF03 compara automaticamente com a janela imediatamente anterior de mesma duração; anterior = 0 mostra «sem base de comparação».
- **Pendências restantes**: apenas a técnica — reutilizar DAOs existentes ou criar `ReportDao` simples, e estratégia de listas longas em RF02/RF05.

## Fase 0 — Pré-requisitos

- [x] T001 Verificar branch `025-relatorios-avancados` e estado limpo; ler `AGENTS.md`. Critério: `git branch --show-current` = 025. **Evidência (2026-12-16)**: branch `025-relatorios-avancados` criada a partir de `main` (`fcd538b`); `AGENTS.md` lido.
- [x] T002 Registrar suíte atual de regressão (Relatórios, Financeiro, Painel, Duplicados, Coleções, Ficha, Responsividade, Tema) como linha de base (SC-012). **Evidência (2026-12-16)**: `docs/validacao.md` §«Spec 025 — T001/T002»; JVM `core:domain` 182/0, `core:data` 414/5, `app` 305/2; instrumentados 122/6; falhas pré-existentes registradas; logs `build-logs/t025-baseline-unit*.log` e `build-logs/t025-baseline-connected.log`.

## Fase 1 — Fundação (módulo, rotas, hub, estados)

- [x] T003 Criar `ReportsDao`/consultas de relatório em `core:data` reaproveitando DAOs existentes (`FinanceDao`, `DashboardDao`, `DuplicateDao`, `ValuationDao`, `CollectionDao`) — FR-6329, FR-6300. (Pendência técnica: só criar DAO novo se não houver consulta equivalente.) **Evidência (2026-12-16)**: `ReportDao.observePopulation()` (todos os status, última avaliação `date DESC, created_at DESC`, foto principal, oferta/negociação sem N+1, PD-01) em `ReportDao.kt`, registado em `AppDatabase`; decisão registada: DAO novo simples porque não havia consulta equivalente com todos os status e última avaliação. `ReportDaoTest` 3/3.
- [x] T004 Definir modelos de domínio do relatório em `core:domain` reutilizando `Acquisition.totalCost()`, `CollectionProgressCalculator`, `MoneyCents`, `IsoDate` — FR-6022, RC-02 a RC-13. Teste unitário mínimo por cálculo. **Evidência (2026-12-16)**: `ReportModels.kt` (`ReportGrouping`, `CompositionGroup`, `PriceBase`, `PriceRankingItem`, `ValuationItem.from`, `CollectionReportItem.from`, `DuplicateGroupItem`, `ReportMath`); `ReportModelsTest` 9/9.
- [x] T005 Acrescentar rotas abaixo de `settings/reports` no `AppNavHost` para hub e 6 relatórios; manter as 5 abas e a rota atual — FR-6001, FR-6002, D-01. **Evidência (2026-12-16)**: `Destination.ReportComposition/Priciest/Spending/Duplicates/Valuations/Completion` e `composable` para hub e 6 relatórios; `ReportRoutesTest` 3/3.
- [x] T006 Reescrever `ReportsScreen`/`ReportsViewModel` como hub: seção «Relatórios analíticos» (6 cartões com título, descrição, ícone) e seção «Inventário» com exportação atual sem regressão — FR-6002, FR-6202. **Evidência (2026-12-16)**: `ReportsHubContent` + `ReportHubCard` + `reportHubItems()`; `ReportsContent` mantém a assinatura e a exportação atual (`InventoryExportContent`); `ReportsHubModelTest` 4/4; `ReportsHubUiTest` 2/2 no `hw_test`; `SettingsResponsiveTest` (Relatórios) 2/2 na regressão focada.
- [x] T007 Criar componentes comuns: barra de filtros com `FlowChipGroup` + «Limpar filtros», estado vazio/erro/carregando padrão, gráfico de barras horizontais nativo e barra de progresso — FR-6180–FR-6186, FR-6200, FR-6201. Padding: `SubscreenTopBar` + `FormColumn(16,12)` + `spacedBy(12.dp)`, cartões `16.dp`. **Evidência (2026-12-16)**: `ReportComponents.kt` (`ReportScreenScaffold`, `ReportFilterBar`, `ReportStateMessage`, `ReportOriginNote`, `HorizontalBarChart` nativo em Canvas, `ReportProgressRow` com `ProgressBar`); testes em `ReportsHubModelTest` e `ReportsHubUiTest`.
- [x] T008 Criar strings pt-BR do hub e dos relatórios (títulos, unidades, motivos de ausência, ressalva de estimativa) — FR-6009, FR-6324. **Evidência (2026-12-16)**: bloco `reports_hub_intro`/`report_*` em `app/src/main/res/values/strings.xml` (títulos, descrições, estados, unidades, ausências, ressalva existente `valuation_hint` reutilizada).
- [x] T009 Adicionar ajuda `?` (`HelpTopBarAction`), texto de origem/base/filtros nos padrões comuns e capítulo/registo de ecrã no manual do app para o hub e os 6 relatórios — FR-6007, FR-6010, FR-6206. **Evidência (2026-12-16)**: `HelpTopBarAction` no `ReportScreenScaffold` e no hub; `ReportOriginNote`; capítulo 38 «Relatórios analíticos» em `MANUAL_USUARIO_COMPLETO.md` (tela `settings/reports/composition` + 5 coberturas), capítulo 30 atualizado, grupo editorial em `manualgen/Main.kt`; `ReportHelpCoverageTest` 2/2; `HelpContextualCoverageTest` 5/5 e `ManualCoverageTest` 3/3 (contagens atualizadas para 32 telas / 41 rotas).

## Fase 2 — RF01 Composição (FR-6020–FR-6028)

- [x] T010 Implementar agregação dos 6 agrupamentos (fabricante; série; escala; fabricante+série; fabricante+escala; série+escala) sobre todos os status (PD-01), com modelos distintos, exemplares e percentual (1 casa, meio para cima) — FR-6020–FR-6024, RC-02, RC-03. **Evidência (2026-12-16)**: `CompositionReportCalculator` + `CompositionFilter` + `CompositionOptionsBuilder` em `core/domain/.../CompositionReport.kt`; população `ReportExemplar`/`ReportPopulation` e `ReportRepository` em `core/domain`; `ReportRepositoryImpl` combina `ReportDao.observePopulation()` com localizações ativas (filtro por sublocalização) e é ligado no `DatabaseModule`; ordenação exemplares ↓, modelos ↓, rótulo; cidade sem série `__no_series__`.
- [x] T011 Testes JUnit: 2 fabricantes, série vs «Sem série», escalas, modelos distintos vs exemplares, vazio sem 0% — Testes §12 itens 1–5. **Evidência (2026-12-16)**: `CompositionReportTest` 9/9 (domínio, inclui filtros E, localização com descendentes, opções e combinações); `ReportRepositoryTest` 2/2 (Robolectric + Room em memória, seed SQL real com todos os status e localização pai/filho); log `build-logs/t025-f2-tests.log`.
- [x] T012 Tela RF01: filtros (fabricante, série, escala, variante, localização, condição), seletor de agrupamento, barras + lista textual, drill-down para exemplares e ficha — FR-6020–FR-6028, FR-6160. **Evidência (2026-12-16)**: `CompositionScreen.kt` + `CompositionViewModel.kt` (estado em `SavedStateHandle`; filtros e agrupamento sobrevivem à recriação; `onOpenExemplar` abre `ExemplarDetail`); nota de origem com total, saídas e filtros; indicadores, `HorizontalBarChart` + lista textual, drill-down com volta aos grupos; `ReportFilterBar` passou a aceitar seções `ColumnScope`; strings pt-BR no bloco `report_composition_*`, `report_filter_*`, `report_grouping_*`; rota `settings/reports/composition` ligada no `AppNavHost`.
- [x] T013 Testes de UI RF01: agrupamento, drill-down e retorno com estado preservado — US1. **Evidência (2026-12-16)**: `CompositionReportUiTest` 3/3 no `hw_test` (API 36): alternar fabricante→série com barra/lista, drill-down e abertura do exemplar, retorno da ficha preservando agrupamento, filtro e drill-down; log `build-logs/t025-f2-connected.log`; compilação dos instrumentados em `build-logs/t025-f2-tests.log`.

## Fase 3 — RF02 Miniaturas mais caras (FR-6040–FR-6050)

- [x] T014 Implementar ranking com bases «Valor estimado» (padrão) e «Valor pago», ordenação desc/asc, contagem de excluídos por ausência — FR-6040–FR-6046, RC-04, RC-05, PD-09. **Evidência (2026-12-16)**: `PriceRankingReportCalculator` + `PriceSortOrder` + `PriceRankingFilter` + `PriceRankingReport` em `core/domain/.../PriceRankingReport.kt`; «Valor pago» reutiliza `Acquisition.totalCost()`, «Valor estimado» usa a última avaliação já resolvida pelo `ReportDao`; exemplares sem valor na base ficam fora e são contados; diferença só com os dois valores; filtros por dimensão + período pela data da base + faixa de valores inclusiva; `PriceRankingItem` ganhou `acquisitionDate`, `valuationDate` e `status` com valores padrão.
- [x] T015 Testes JUnit: ranking, valores ausentes fora do ranking (nunca R$ 0,00), diferença só com ambos — Testes §12 itens 6–7. **Evidência (2026-12-16)**: `PriceRankingReportTest` 7/7 (ordem desc/asc, bases, ausentes, diferença, avaliação zero válida, período por base com bordas, faixa/dimensões/localização com descendentes, status/saídas); `ReportRepositoryTest` 3/3 (novo teste com aquisição e avaliação reais no Room em memória); log `build-logs/t025-f3-tests.log`.
- [x] T016 Tela RF02: filtros aplicáveis + período pela data da base + faixa de valores, linha com foto/placeholder, rótulos «Pago», «Estimado», «Diferença», ressalva de estimativa, linha abre ficha — FR-6041, FR-6043–FR-6049. Lista em `LazyColumn` para coleções grandes (FR-6048, FR-6303). **Evidência (2026-12-16)**: `PriceRankingScreen.kt` + `PriceRankingViewModel.kt`; `LazyColumn` com conteúdo em `item`/`items`; nota de origem com base ativa, contagem, saídas e filtros; seletor «Valor estimado»/«Valor pago» (padrão estimado); alternância maior→menor/menor→maior; filtros das 6 dimensões, período `dd/mm/aaaa` pela data da base e faixa R$ com validação que mantém o último estado válido; linha com `ItemThumbnail`, modelo, fabricante, série/«Sem série», variante, código, valor da base, data de referência, fonte, «Pago», «Estimado», «Diferença», marca de saída e abertura de `ExemplarDetail`; ressalva `valuation_hint` só na base estimada; strings pt-BR; rota `settings/reports/priciest` ligada no `AppNavHost`.
- [x] T017 Testes de UI RF02: troca de base, ordem, linha abre ficha. **Evidência (2026-12-16)**: `PriceRankingReportUiTest` 3/3 no `hw_test` (API 36): troca de base com ressalva/ausentes, alternância de ordem e linha abrindo ficha; log `build-logs/t025-f3-connected.log`.

## Fase 4 — RF03 Gastos por período (FR-6060–FR-6074)

- [x] T018 Implementar `SpendingPeriod` com os 7 períodos (padrão «Últimos 30 dias»), janelas inclusivas, período personalizado (ponta aberta), validação de período invertido — FR-6060–FR-6062, RC-07, PD-09. Evidência: `SpendingReport.kt`, `SpendingReportTest` 7/7, `build-logs/t025-f4-tests.log`.
- [x] T019 Implementar totais, compras, sem valor informado, séries por mês (meses zerados só com duas pontas), por fabricante e por série, comparação com janela anterior — FR-6062–FR-6068, RC-08, RC-09, PD-08. Evidência: `SpendingReportCalculator`, `SpendingReportTest` 7/7, `ReportRepositoryTest` 4/4, `build-logs/t025-f4-tests.log`.
- [x] T020 Testes JUnit: cada preset, personalizado, bordas inclusivas, soma dos grupos = total, sem duplicar aquisição, vendas/trocas fora — Testes §12 itens 8–9. Evidência: `SpendingReportTest` 7/7, `ReportRepositoryTest.gastos reais somam aquisicoes do periodo e separam sem valor`, `build-logs/t025-f4-tests-red.log` e `build-logs/t025-f4-tests.log`.
- [x] T021 Tela RF03: seletor de período, filtros aplicáveis, indicadores, barras por mês/fabricante/série, comparação, drill-down de aquisições, bloco «Sem valor informado», linha abre ficha — FR-6070, FR-6071. Evidência: `SpendingViewModel.kt`, `SpendingScreen.kt`, rota `settings/reports/spending` em `AppNavHost.kt`, strings pt-BR, `build-logs/t025-f4-tests.log`.
- [x] T022 Testes de UI RF03: período inválido mantém o anterior, drill-down, filtros sem resultado desabilitam exportação. Evidência: `SpendingReportUiTest` 3/3 no `hw_test`, `build-logs/t025-f4-connected.log`.

## Fase 5 — RF04 Duplicatas disponíveis (FR-6080–FR-6088)

- [x] T023 Implementar grupos por `variant_id` com >1 exemplar da população (todos os status, PD-01), disponível = oferta `TRADE`/`SALE`/`BOTH`, negociação ativa separada — FR-6080–FR-6083, RC-10. Evidência: `DuplicatesReport.kt`, `DuplicatesReportTest` 7/7, `ReportRepositoryTest` 5/5, `build-logs/t025-f5-tests.log`.
- [x] T024 Testes JUnit: grupo só com >1 exemplar, variantes diferentes não são duplicata, disponível e negociação separadas — Testes §12 itens 10–11. Evidência: `DuplicatesReportTest` 7/7, `ReportRepositoryTest.duplicatas reais agrupam variante e separam disponibilidade de negociacao`, `build-logs/t025-f5-tests-red.log` e `build-logs/t025-f5-tests.log`.
- [x] T025 Tela RF04: filtros aplicáveis, ordenação padrão, cartões por grupo com exemplares (código, condição, disponibilidade), «Preço pedido na oferta» com rótulo, linha abre ficha — FR-6081–FR-6087. Evidência: `DuplicatesViewModel.kt`, `DuplicatesScreen.kt`, rota `settings/reports/duplicates` em `AppNavHost.kt`, strings pt-BR, `build-logs/t025-f5-tests.log`.
- [x] T026 Testes de UI RF04: estado vazio sem duplicatas, grupo com 0 disponíveis. Evidência: `DuplicatesReportUiTest` 3/3 no `hw_test` (vazio, 0 disponíveis, preço/negociação/ficha), `build-logs/t025-f5-connected.log`.

## Fase 6 — RF05 Modelos mais valorizados (FR-6100–FR-6114)

- [ ] T027 Implementar cálculo de valorização: absoluta e percentual (1 casa, meio para cima), custo zero com percentual não calculável, exclusões por motivo, datas inconsistentes — FR-6100–FR-6105, RC-06.
- [ ] T028 Testes JUnit: valorização, negativa, custo zero, sem avaliação/aquisição, data invertida — Testes §12 itens 12–14.
- [ ] T029 Tela RF05: indicadores de classificação, ordenação por percentual ou absoluto (sem ordenar percentual não calculável), filtros (período pela data da avaliação, faixa pelo valor atual), linha abre ficha; histórico no detalhe/ficha — FR-6106–FR-6113.
- [ ] T030 Testes de UI RF05: indicadores somam a base, sinal/texto de desvalorização, ordenação.

## Fase 7 — RF06 Coleção completa versus incompleta (FR-6130–FR-6142)

- [ ] T031 Implementar classificação de coleções ativas reutilizando `CollectionProgressCalculator`, com status Completa/Incompleta/Sem definição/Dados insuficientes — FR-6130–FR-6133, RC-11.
- [ ] T032 Testes JUnit: completa, incompleta, sem definição, dados insuficientes, série sem coleção, item apontando modelo, `expected > 1` — Testes §12 itens 15–16.
- [ ] T033 Tela RF06: filtro local por status e ordenação (alfabética/percentual), indicadores, barra de progresso por coleção, listas de adquiridos/faltantes, abertura de `CollectionDetail`, nota «Evolução histórica não disponível» — FR-6134–FR-6142.
- [ ] T034 Testes de UI RF06: filtro de status, vazio, abrir coleção e voltar com estado.

## Fase 8 — Filtros, exportação e qualidade

- [ ] T035 Filtros combinados em todas as telas: E entre dimensões, seleção única por dimensão, estado local por relatório (PD-07), preservação em rotação/recriação e retorno do drill-down; rejeitar filtros inválidos (data invertida, mínimo > máximo) mantendo o estado válido; «Limpar filtros» restaura os padrões; não oferecer filtro «Categoria» nem filtro «Situação do exemplar», e documentar as ausências (PD-03) — FR-6161–FR-6168. Testes de VM para aplicar/limpar.
- [ ] T036 Exportação por relatório: `ReportFormat` + `ReportWriters` + `PdfReportWriter` + SAF; título, data/hora, período, filtros, resumo, tabelas, unidades, ressalvas; nome `ReportWriters.fileName` com slug; desabilitada sem dados; neutralizar fórmulas em CSV/XLSX — FR-6280–FR-6288, FR-6265.
- [ ] T037 Testes unitários de exportação PDF/CSV/XLSX por relatório — Testes §12 item 22.
- [ ] T038 Responsividade/tema/acessibilidade: compacta/média/expandida, paisagem, fonte 200%, tema claro/escuro, alvos ≥ 48 dp, alternativa textual dos gráficos — FR-6220–FR-6226, FR-6240–FR-6245. Testes instrumentados (compacta + uma classe maior).
- [ ] T039 Testes de integração de consistência com Financeiro, Painel, Duplicados, Coleções e Inventário para o subconjunto `OWNED` (SC-005), com a diferença das saídas (PD-01) verificada na nota de origem e atualização após alteração cadastral (FR-6306).
- [ ] T040 Benchmark com `tools/benchmark_seed.py` no `hw_test_26`: abertura/filtro/exportação dentro de FR-6304/SC-010; registrar números.

## Rastreabilidade e pronto

- RF01 → T010–T013; RF02 → T014–T017; RF03 → T018–T022; RF04 → T023–T026; RF05 → T027–T030; RF06 → T031–T034; Filtros → T035; Exportação → T036–T037; UI/Acessibilidade → T038; Consistência/Desempenho → T039–T040; Hub/Base → T003–T009.
- Concluído quando: todos os itens marcados, SC-001 a SC-012 verificados e nenhuma regressão na suíte base (T002).
