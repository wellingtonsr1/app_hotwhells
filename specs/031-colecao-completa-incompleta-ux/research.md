# Pesquisa e Decisões — Spec 031: Coleção completa versus incompleta (UX/UI)

**Data**: 2026-12-19 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Sem `NEEDS CLARIFICATION` técnico: as dúvidas de escopo foram resolvidas na spec e na clarificação de 2026-12-19. As decisões abaixo fixam como reproduzir os padrões já aprovados sem alterar regras.

## D-01 — Base visual e reutilização

- **Decisão**: copiar o padrão local das telas 027/029/030 (sheet, chips, cartão expansível, barra fixa, largura máxima 720 dp) dentro de `CompletionScreen.kt`; reutilizar `SubscreenTopBar`, `HelpTopBarAction`, `MetricCard`, `ProgressBar`, `FilterChip` (core/ui), `HorizontalScrollHintBox`, `ReportExportBottomBar`, `ReportOriginNote`, `ReportStateMessage` e `ReportSectionTitle`.
- **Justificativa**: 029/030 registraram o padrão local; extrair componente compartilhado agora aumentaria o risco de regressão em telas já validadas.
- **Alternativas**: extrair `ReportFiltersSheet`/`ReportCard` para `ReportComponents.kt` (rejeitada: mexe em outras telas); criar componentes novos (rejeitada: duplicaria mais).

## D-02 — Regra de completude e terminologia

- **Decisão**: não alterar `CompletionReportCalculator` nem `CollectionProgressCalculator`. A tela mostra «exemplares esperados/adquiridos» para as unidades de `known`/`owned` e «Modelos presentes/faltantes» apenas para as listas de itens (`acquired`/`missing`); itens (`itemCount`) ficam na expansão. Ajuda explicita que completude usa exemplares esperados/adquiridos e que exemplares duplicados não compensam modelos faltantes.
- **Justificativa**: são as regras efetivas do RF06 (FR-6130–FR-6134); renomear «modelos» para exemplares só onde for verdade evita confusão sem mudar cálculo.
- **Alternativas**: calcular completude por modelos distintos (fora do escopo; mudaria resultados da 025).

## D-03 — Indicadores do Resumo e «Completude geral»

- **Decisão**: manter os 4 contadores atuais + «Coleções analisadas» e acrescentar 2 cartões derivados: «Exemplares esperados» (soma de `known`) e «Exemplares adquiridos» (soma de `owned`) sobre todas as coleções ativas. Bloco «Completude geral» = `(soma de owned ÷ soma de known)` das coleções com status `COMPLETA` ou `INCOMPLETA`, inteiro para baixo, `null` quando não há soma de `known` > 0; barra coral apenas quando não nulo e legenda com a base. Nenhum indicador novo entra em `CompletionReport`; são funções puras de exibição.
- **Justificativa**: aprovado na clarificação; `CompletionReport` já tem tudo para derivar sem tocar no domínio; excluir «Sem definição» e «Dados insuficientes» do agregado evita apresentar dados inconsistentes como completude. Os contadores continuam sobre todas as coleções (FR-6138).
- **Alternativas**: média simples de percentuais (rejeitada: regra diferente e enganosa); incluir dados insuficientes (rejeitada na clarificação); criar campo no domínio (rejeitada: desnecessário para exibição).

## D-04 — Grade do Resumo e classes de janela

- **Decisão**: 3 colunas com fonte < 1.3; com fonte ≥ 1.3, 1 coluna em compacto e 2 em médio/expandido (`LocalWindowSizeClass.isMediumOrWider`); nunca mais de 3 colunas. Bloco «Completude geral» em largura total abaixo da grade.
- **Justificativa**: padrão da 030; evita rótulos longos quebrados em fonte ampliada sem desperdiçar largura em tablet.
- **Alternativas**: 2 colunas fixas (rejeitada: cartões estreitos em fonte normal); 1 coluna sempre (rejeitada em tablet).

## D-05 — Filtros no ModalBottomSheet

- **Decisão**: mover o filtro de situação para `ModalBottomSheet`; seção única «Situação da coleção» com chips «Todos», «Completa», «Incompleta», «Sem definição», «Dados insuficientes»; aplicação imediata; «Limpar filtros» sempre visível; «Concluir» fecha; `isFilterSheetOpen` no ViewModel; filtro continua no `SavedStateHandle` (`report_completion_status`). Sem filtros novos.
- **Justificativa**: só existe o filtro de situação na 025; Fabricante/Série/Escala/Faixa não têm suporte; seguir 026/030. Badge no funil reflete 0/1.
- **Alternativas**: adotar «Resumo por situação» como abas fixas (rejeitada: duplicaria o filtro no sheet); filtros por faixa de completude (exige regra nova, não aprovada).

## D-06 — Agrupamento, ordenação e Top N

- **Decisão**: não adotar «Agrupar por» (não existe no RF06; grupo = coleção ativa). Ordenação mantém `ALPHABETICAL` e `PERCENT` com desempates atuais em chips com `HorizontalScrollHintBox`. Sem Top N: a lista nunca teve limite; exporta tudo.
- **Justificativa**: preserva o inventário funcional da 025; funcionalidades de outras telas não são copiadas sem suporte nos dados.
- **Alternativas**: agrupar coleções por fabricante/série/escala (exigiria nova agregação e classificação; rejeitada); limitar a 5 cartões (mudaria comportamento atual; rejeitada).

## D-07 — Cartões expansíveis e «Abrir coleção»

- **Decisão**: cartão nasce recolhido; recolhido mostra nome, situação textual, percentual, «X de Y exemplares» (quando `known > 0`), barra (quando `percent != null`) e «N exemplares faltantes» (quando > 0), além do chevron. Expandido acrescenta métricas (itens, esperados, adquiridos, faltantes) e as listas «Faltantes»/«Adquiridos» com as strings atuais. «Abrir coleção» permanece sempre visível no rodapé (fora do clique de expansão), com a tag atual. `expandedCollections` no ViewModel, não no `SavedStateHandle`.
- **Justificativa**: atende RF-06 e a clarificação; preserva a navegação direta da 025; oculta do recolhido listas longas sem remover informação.
- **Alternativas**: botão só no expandido (rejeitada na clarificação); cartão inteiro abrindo a coleção (perderia a expansão).

## D-08 — Barras, situação e acessibilidade

- **Decisão**: `ProgressBar(fraction, barHeight = 8.dp)` com tokens do tema (trilho neutro, coral via `colorScheme.primary`); fração = `percent / 100f` quando `percent != null`, senão nenhuma barra. Descrição acessível: «Nome, situação, P% de completude, X de Y exemplares»; para nulo, «Nome, situação, completude não calculável». Situação e percentual sempre em texto; sem novos badges.
- **Justificativa**: RF-07 e RF-12; não usa cor como único meio e não representa desconhecido como 0%/100%.
- **Alternativas**: barra relativa ao grupo (rejeitada: o percentual tem significado absoluto); esconder percentual em nulo (rejeitada: melhor mostrar «—»).

## D-09 — Séries sem definição, origem e exportação

- **Decisão**: seção «Séries sem definição de itens esperados» recolhível, fechada por padrão (`seriesExpanded = false` no ViewModel), lista no formato atual. `OriginSection` inalterada. `completionExportSpec` inalterado no conteúdo e tornado `internal`; botão em barra fixa (`Surface` + `ReportExportBottomBar`), formatos em sheet pelo componente, PDF padrão.
- **Justificativa**: clarificação das séries; exportação precisa continuar exportando todos os resultados filtrados com as 7 + 2 colunas atuais.
- **Alternativas**: lista sempre aberta (rejeitada na clarificação); reescrever spec de exportação (rejeitada: risco de mudar colunas/dados).

## D-10 — Persistência e rolagem

- **Decisão**: filtro e ordem nas chaves atuais do `SavedStateHandle`; sheet, cartões expandidos e seção de séries no `Presentation` do ViewModel; posição de rolagem via `rememberLazyListState` da entrada de navegação. Trocar filtro/ordem/limpar recolhe os cartões expandidos, como em 030.
- **Justificativa**: atende IV.7 e aclarado na spec; estado visual não precisa sobreviver a morte do processo.
- **Alternativas**: tudo no `SavedStateHandle` (rejeitada).

## D-11 — Largura em telas grandes

- **Decisão**: corpo (Resumo, chips, cartões, séries, origem) limitado a 720 dp de largura útil centralizada; cabeçalho e barra de exportação ocupam a largura da tela com conteúdo interno alinhado ao mesmo limite.
- **Justificativa**: mesmo máximo já usado nas listas do app e nas telas 027/030; evita cartões esticados.
- **Alternativas**: largura total (rejeitada); duas colunas de cartões (rejeitada).

## D-12 — Testes existentes e adaptação

- **Decisão**: `CompletionReportTest` intacto; novo `CompletionBarTest` (JUnit) para `completionOverallPercent`, `completionBarFraction` e `completionBarDescription`; adaptar `CompletionReportUiTest` (filtro passa a abrir o sheet; exportação sai da `LazyColumn`; cartão nasce recolhido e expande com toque; séries fechadas por padrão) e acrescentar casos de cabeçalho, resumo, barras, acessibilidade, estados, rolagem até o fim e exportação.
- **Justificativa**: preserva a rastreabilidade das regras da 025 nos testes de domínio; só mudam passos de interação que acompanham a nova apresentação.
- **Alternativas**: reescrever os testes (rejeitada).

## D-13 — Ajuda e documentação

- **Decisão**: manter `HelpTopBarAction`; ampliar a subseção de «Coleção completa versus incompleta» no capítulo 38 de `docs/manual/MANUAL_USUARIO_COMPLETO.md` com critérios de completude, unidade (exemplares), percentual, duplicatas, dados insuficientes, filtros, «Completude geral», séries sem definição e exportação.
- **Justificativa**: o botão `?` resolve a rota `settings/reports/completion` para o capítulo com `cobre: ... settings/reports/completion`; o texto do manual é empacotado no build.
- **Alternativas**: modal próprio de ajuda (rejeitada: foge do padrão e do ADR-007).
