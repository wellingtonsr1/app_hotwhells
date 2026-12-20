# Pesquisa e Decisões — Spec 032: Tela Financeiro (UX/UI)

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Plano**: [plan.md](plan.md)

Sem `NEEDS CLARIFICATION` técnico. As três decisões de escopo foram resolvidas em 2026-12-20 (seletor de grupo; "Ver relatório completo" mantendo a lista; percentual/barra como exibição).

## D-01 — Base visual e reutilização de componentes

- **Decisão**: seguir o padrão de `SpendingScreen`/`CompletionScreen` e reutilizar `MetricCard`, `HorizontalScrollHintBox`, `ProgressBar`, `HelpTopBarAction`, `LocalWindowSizeClass` e `LocalSelectionColors`, sem extrair componente compartilhado novo.
- **Justificativa**: telas 026–031 já consolidaram o padrão; mudar `ReportComponents.kt` ou `core/ui` pode regredir outras telas.
- **Alternativas**: extrair `ReportPeriodCard`/`GroupSelector` para `ReportComponents` (rejeitada nesta entrega pelo risco de regressão); criar novos componentes globais (rejeitada).

## D-02 — Causa da duplicidade de meses

- **Decisão**: remover o bloco `visibleMonths`/botão "Ver todos" duplicado em `FinanceContent`; manter `byMonth` como vem do repositório e calcular total/contagem sobre a lista única.
- **Justificativa**: o mesmo trecho de renderização aparece duas vezes no mesmo escopo; consulta e ViewModel não duplicam dados. A duplicidade da captura ("12/2026" duas vezes) e a soma dobrada vêm da UI.
- **Alternativas**: deduplicar no ViewModel/consulta (rejeitada: mascararia o bug de renderização); alterar banco (proibido).

## D-03 — Seletor "Gastos por grupo"

- **Decisão**: seção única com título "Gastos por grupo" e chips `Fabricante`, `Série`, `Coleção` em `HorizontalScrollHintBox`; seleção única, `Fabricante` como padrão, estado em `rememberSaveable`; apenas o grupo selecionado é exibido; trocar de grupo recolhe para 5 itens.
- **Justificativa**: Q1 aprovou reduzir a altura da tela preservando os três agrupamentos e a ordenação existente.
- **Alternativas**: manter três seções (rejeitada em Q1); abas fixas Material (preferiu-se chips com o padrão dos relatórios).

## D-04 — Percentual e barra

- **Decisão**: percentual = `slice.cents / totalDoAgrupamento` (soma de todos os itens do grupo atual), exibido com 1 casa decimal em pt-BR (ex.: `82,2%`); barra com fração = percentual/100 via `ProgressBar`; total ≤ 0 → `—` e sem barra. Cálculo em função pura de exibição; domínio intocado. Descrição acessível no cartão/barra.
- **Justificativa**: Q3 aprovou percentual sobre o total do agrupamento e barra proporcional; a barra igual ao percentual reproduz os exemplos da spec (82,2% quase cheia, 6,0% curta).
- **Alternativas**: barra relativa ao maior item (rejeitada: no exemplo a barra de 82,2% seria 100% e distorceria a leitura); percentual arredondado ao inteiro (rejeitada: a spec ilustra uma casa decimal).

## D-05 — Resumo adaptativo

- **Decisão**: preservar os 4 cartões atuais, com `valueFirst = true` e notas atuais. Colunas: fonte < 1,3 → 2 (compacto) ou 4 (médio/expandido); fonte ≥ 1,3 → 1 (compacto) ou 2 (médio/expandido); largura útil máxima 720 dp.
- **Justificativa**: padrão 030/031 para classe de janela e `fontScale`; evita cartões altos e valores cortados.
- **Alternativas**: grade fixa 2×2 (rejeitada em tablet/fonte ampliada); 1 coluna sempre (rejeitada em tablet).

## D-06 — Período e chips

- **Decisão**: manter exatamente os 3 presets atuais (`thisMonth`, `lastMonth`, `last3`). "Últimos 6 meses" foi removido a pedido do usuário e não volta; "Últimos 12 meses" não existe e não será criado. Presets em chips com `HorizontalScrollHintBox`. Período personalizado mantém o diálogo com `DE`/`ATÉ`, máscara, calendário, `Limpar` e `Aplicar`, agora com tokens do tema. Ao aplicar período personalizado ou limpar, o chip de preset deixa de ficar selecionado.
- **Justificativa**: preserva comportamento aprovado anteriormente e evita reintroduzir opção removida; corrige estado visual incoerente.
- **Alternativas**: adicionar 6/12 meses (rejeitada: 6 foi removido a pedido; 12 não existe); trocar diálogo por bottom sheet (rejeitada: mudaria o fluxo de calendário já validado).

## D-07 — Estados vazios

- **Decisão**: componente local `EmptyFinanceState(icon, title, description)` compacto; mensagens específicas por grão (fabricante/série/coleção/mês). Quando o período não tem resultados, mensagem de "Nenhum gasto no período" distinta de base sem aquisições com valor. Textos em `strings.xml`.
- **Justificativa**: atende seção 8 da spec sem cartões altos e sem confundir ausência de dados com filtro vazio.
- **Alternativas**: reaproveitar `ReportStateMessage` de página inteira (rejeitada: grande demais dentro de uma seção); mesmo texto para tudo (rejeitada).

## D-08 — "Ver relatório completo"

- **Decisão**: botão ao fim da seção de mês chama `onOpenSpendingReport`; `FinanceScreen` recebe callback opcional com padrão vazio; `AppNavHost` navega para `Destination.ReportSpending.route` (rota já existente, tela com voltar). A lista mensal permanece na Financeiro.
- **Justificativa**: Q2 aprovou o botão mantendo a lista; callback opcional preserva previews/testes e evita acoplar ViewModel à navegação.
- **Alternativas**: remover a lista mensal (rejeitada em Q2); criar rota nova (rejeitada: já existe `ReportSpending`).

## D-09 — Cores, insets e acessibilidade

- **Decisão**: eliminar `Color(0xFF1C1C1E)`/`Color(0xFF2A2A2A)`; usar tokens `surfaceContainer*`, `outlineVariant`, `primary`, `onSurfaceVariant` e `LocalSelectionColors`. Manter `Scaffold`, `imePadding()` e adicionar inset inferior/rolagem até o fim. Títulos de seção com semântica de heading; chips com estado selecionado; barras e cartões com `contentDescription`/texto; alvos ≥ 48 dp.
- **Justificativa**: temas claro/escuro, contraste AA e TalkBack (Constituição IV.5/IV.6, VII.5).
- **Alternativas**: manter cores fixas (quebram tema claro); depender só de cor no percentual/barra (rejeitado: texto sempre presente).

## D-10 — Testes e documentação

- **Decisão**: adaptar `FinanceScreenTest` ao seletor e ampliar com: mês único (regressão da duplicidade), total único, 5/ver todos em grupo e histórico, estado vazio por grupo, chip de período, percentual/barra com total zero, fonte 200% em 360 dp, callback "Ver relatório completo". Testes de unidade para a função de percentual se extraída. Atualizar capítulo 25 do manual e ajuda contextual se o texto atual citar as seções antigas.
- **Justificativa**: cobre critérios de aceitação e evita regressão financeira; documentação obrigatória (FR-019).
- **Alternativas**: só manter o teste atual (insuficiente para a duplicidade e o seletor).
