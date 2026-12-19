# Pesquisa e Decisões — Spec 030: Modelos mais valorizados (UX/UI)

**Data**: 2026-12-19 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Sem `NEEDS CLARIFICATION` técnico: todas as dúvidas de escopo foram resolvidas na spec/clarificação. As decisões abaixo fixam como reproduzir os padrões já aprovados sem alterar regras.

## D-01 — Base visual e reutilização

- **Decisão**: copiar o padrão local das telas 027/028/029 (sheet, chips, Top 5, cartão expansível, barra fixa) dentro de `ValuationScreen.kt`; reutilizar componentes já existentes.
- **Justificativa**: 029 registrou explicitamente o padrão local; extrair um componente compartilhado agora aumentaria o risco de regressão em três telas já validadas.
- **Alternativas**: extrair `ReportFiltersSheet`/`ReportCard` para `ReportComponents.kt` (rejeitada: mexe em outras telas sem necessidade); criar componentes novos (rejeitada: duplicaria mais).

## D-02 — Unidade do ranking e terminologia

- **Decisão**: manter linha = exemplar (FR-6100); exibir «exemplar» na ajuda e nos rótulos; título da tela inalterado.
- **Justificativa**: o calculador atual trata cada exemplar como linha independente, inclusive exemplares da mesma variante/modelo com códigos diferentes. Agrupar por modelo exigiria nova agregação e mudaria resultados da 025.
- **Alternativas**: agregar por modelo (fora do escopo; exigiria aprovação e novos cálculos).

## D-03 — Indicadores do Resumo

- **Decisão**: preservar os 6 `MetricCard` atuais e seus cálculos (`ValuationReport.completeBaseCount`, `appreciatedCount`, `depreciatedCount`, `stableCount`, `insufficientDataCount`, `inconsistentDatesCount`); nenhum total monetário novo.
- **Justificativa**: aprovado na clarificação; os 6 indicadores somam `consideredCount` (FR-6109) e já cobrem a leitura necessária. Totais financeiros exigiriam definir somas sobre subconjuntos com custo zero, exclusões e dados ausentes, além de alterar a regra da 025.
- **Alternativas**: somar aquisição/valor atual/valorização (rejeitada nesta etapa: novo cálculo financeiro sem aprovação); mostrar 3 cartões apenas (rejeitada: esconderia indicadores da 025).

## D-04 — Grade do Resumo e classes de janela

- **Decisão**: 3 colunas com fonte < 1.3; com fonte ≥ 1.3, 1 coluna em largura compacta e 2 em média/expandida; usar `LocalWindowSizeClass` existente (`isMediumOrWider`). Nunca mais de 3 colunas.
- **Justificativa**: atende ao pedido de adaptar à largura sem apertar rótulos longos («Sem dados suficientes», «Datas inconsistentes») em fonte ampliada. `WindowSizeClassLocal.kt` já existe e é fornecido pelo `MainActivity`.
- **Alternativas**: sempre 1 coluna em fonte grande (rejeitada em tablet: desperdiça largura); 3 colunas fixas (rejeitada: quebra rótulos em fonte 2.0).

## D-05 — Cartões: expansão, toque e campos

- **Decisão**: cartão recolhido mostra essenciais; expansão mostra variante, código, período (datas), fonte e linha de base. Toque no corpo abre a ficha; chevron separado expande. `expandedItems` fica no ViewModel (não `SavedStateHandle`).
- **Justificativa**: cumpre RF-05 sem inventar dados; separa gestos para não quebrar FR-6112 nem criar conflito de clique. Todos os campos atuais existem em `ValuationItem` (exceto `scale`, já existente em `ReportExemplar`).
- **Alternativas**: expansão com histórico (rejeitada: a tela não possui histórico de avaliações no relatório); cartão inteiro expandindo (rejeitada: tira a abertura direta da ficha); todos abertos por padrão (rejeitada: perde compactação e o Top 5 deixa de ser útil).

## D-06 — Barra percentual e casos ≤ 0 / não calculáveis

- **Decisão**: fração = `percentTenths / max(percentTenths positivos do ranking)`, limites 0..1; usar `ProgressBar` (core/ui, `surfaceVariant` + `primary`, 8 dp, cantos arredondados). Para percentual ≤ 0 ou nulo, fração 0 (trilho vazio) + texto com sinal/estado. Sem positivos no ranking, legenda própria e todos os trilhos vazios.
- **Justificativa**: alinha com o padrão coral das telas 027–029; evita confundir valorização percentual com participação no valor da coleção; não depende só de cor. `percentTenths = null` pode significar custo zero (percentual não calculável), tratado sem barra.
- **Alternativas**: barra por valorização absoluta (rejeitada na clarificação); barra em cor de erro para perdas (rejeitada: pode parecer categoria e não proporção); usar `LinearProgressIndicator` (evitada: `ProgressBar` já é o padrão do app e tem geometria estável).

## D-07 — Acessibilidade da barra, chips e expansão

- **Decisão**: `ProgressBar` recebe `Modifier.clearAndSetSemantics { contentDescription = <texto da barra>; progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) }` (ou `semantics` equivalente) com percentual e base; chips usam `LocalSelectionColors` e `FilterChip` já anuncia `selected`; chevron é `IconButton` com descrição «Expandir»/«Recolher» e estado expandido; posição é texto visível; título de seção com `heading()` (padrão `ReportSectionTitle`).
- **Justificativa**: atende IV.6/WCAG AA e RF-06/RF-12; TalkBack lê o significado sem depender do Canvas/Box da barra. Alvo do chevron ≥ 48 dp.
- **Alternativas**: barra sem semântica (rejeitada: seria decorativa e invisível ao leitor de tela); indicador só por cor (rejeitada).

## D-08 — Filtros: sheet, erro e preservação

- **Decisão**: `ModalBottomSheet` com o conteúdo atual de `ValuationFilterSection` movido para dentro; erro de validação dentro do sheet; «Concluir» fecha mantendo o último filtro válido; texto inválido preservado no estado `input` para reabertura. `isFilterSheetOpen` no ViewModel; filtros/ordem/textos continuam no `SavedStateHandle`.
- **Justificativa**: segue clarificação e comportamento de 026/027/028; não perde entradas (IV.7); o sheet precisa de `verticalScroll` + `imePadding` para 8 seções e teclado.
- **Alternativas**: bloquear fechamento com erro (rejeitada na clarificação); descartar texto inválido (rejeitada).

## D-09 — Ordenação e Top 5

- **Decisão**: manter apenas `ValuationSortOrder.PERCENT` e `ABSOLUTE`; chips em `HorizontalScrollHintBox`; Top 5 visual com `expanded` no ViewModel, recolhido ao alterar filtro/ordem/limpar; posição sempre calculada sobre a lista completa ordenada.
- **Justificativa**: preserva FR-6108 e evita novos critérios; `HorizontalScrollHintBox` já foi extraído na 029 para o padrão de rolagem horizontal com esmaecimento/seta. Estado de apresentação no ViewModel sobrevive ao retorno da ficha (mesma entrada de navegação) sem ir para o `SavedStateHandle`.
- **Alternativas**: novos critérios (fora do escopo); gravar `expanded` no `SavedStateHandle` (rejeitada: spec diz que não é persistido; sobreviver a recriação não é requisito).

## D-10 — Persistência e rolagem ao voltar da ficha

- **Decisão**: filtros, ordem, textos no `SavedStateHandle` (chaves atuais); sheet, Top 5 e cartões expandidos no `Presentation` do ViewModel; posição de rolagem via `rememberLazyListState` + estado salvo da composição da entrada de navegação. Se o teste de retorno mostrar perda de rolagem, guardar `firstVisibleItemIndex/offset` no ViewModel (não no `SavedStateHandle`).
- **Justificativa**: atende clarificação de preservar tudo ao voltar sem tornar estado visual persistente entre processos.
- **Alternativas**: recriar estado ao voltar (rejeitada); guardar tudo em `SavedStateHandle` (rejeitada).

## D-11 — Exportação

- **Decisão**: manter `valuationExportSpec` com o mesmo conteúdo; torná-lo `internal` e colocar `ReportExportBottomBar` em `Surface` fixa abaixo da `LazyColumn`. Formatos em sheet já fornecidos por `ReportExportBottomBar` (PDF/CSV/XLSX, PDF padrão).
- **Justificativa**: evita duplicar a lógica de formatos e feedback; tornar `internal` permite testar o spec como na 029 (`duplicatesExportSpec`). A barra fixa atende RF-10 sem sobrepor conteúdo.
- **Alternativas**: manter o botão dentro da lista (rejeitada: rola com o conteúdo e não segue o padrão); reescrever o spec (rejeitada: risco de mudar colunas/dados).

## D-12 — Largura em telas grandes

- **Decisão**: corpo (Resumo, chips, lista, exclusões, nota) limitado a 720 dp de largura útil centralizada; cabeçalho e barra de exportação ocupam a largura da tela com conteúdo interno alinhado ao mesmo limite. Ranking sempre em 1 coluna.
- **Justificativa**: 720 dp já é o máximo usado em listas do app (`CatalogScreen`, `WishlistScreen`, `LocationsScreen`, `HelpTopicScreen`); atende à clarificação e evita cartões esticados.
- **Alternativas**: largura total (rejeitada); duas colunas de cartões (rejeitada na clarificação).

## D-13 — Testes existentes e adaptação

- **Decisão**: manter `ValuationReportTest` intacto; criar `ValuationFilterCountTest`; adaptar `ValuationReportUiTest` (as asserções de filtros inline passam a abrir o sheet; a exportação deixa de estar dentro da `LazyColumn`; o teste de fonte 200% verifica a barra fixa fora da lista e a rolagem até a nota). Verificar se `ReportBenchmarkTest` usa `ValuationContent` com a mesma assinatura (deve continuar sem alteração).
- **Justificativa**: os testes atuais validam regras da 025 que não podem quebrar; só mudam os passos de interação que acompanham a nova apresentação, como já ocorreu em 028/029.
- **Alternativas**: reescrever os testes (rejeitada: perderia a rastreabilidade das regras da 025).

## D-14 — Ajuda e documentação

- **Decisão**: manter `HelpTopBarAction`; o capítulo 38 de `docs/manual/MANUAL_USUARIO_COMPLETO.md` recebe a subseção de Modelos mais valorizados (o que é valorização, base custo × avaliação, estimativa ≠ mercado, ordenação, exclusões, custo zero, filtros, base da barra, exportação). O manual é empacotado no build via tarefa Gradle (`app/build.gradle.kts`, `manualSource`).
- **Justificativa**: o botão resolve a rota `settings/reports/valuations` para o capítulo `cobre: ... settings/reports/valuations ...`; não há modal próprio de ajuda.
- **Alternativas**: ajuda modal específica (rejeitada: foge do padrão 028/029 e do ADR-007); texto só em string (insuficiente para RF-01/RF-06).
