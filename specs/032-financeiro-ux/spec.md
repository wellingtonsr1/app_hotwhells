# Especificação Técnica: Tela Financeiro (UX/UI)

**Feature Branch**: `032-financeiro-ux`
**Data**: 2026-12-20
**Status**: Especificado — aguarda aprovação antes da implementação
**Input**: Refatoração UX/UI da tela **Financeiro** (`FinanceScreen.kt` / `FinanceViewModel.kt`), com referência em **Composição da coleção** (`027`), **Gastos por período** (`026`) e relatórios já refatorados (`028`–`031`).

> **Entrega desta etapa:** somente esta especificação, o inventário funcional, a matriz de preservação e o diagnóstico da duplicidade de meses. Nenhum código, teste, banco ou documentação foi alterado. A implementação só começa após a aprovação explícita do usuário.

---

## 1. Visão Geral e Objetivo

Organizar a tela Financeiro em hierarquia clara, alinhada aos demais relatórios, preservando todas as funcionalidades, indicadores e cálculos existentes. A mudança é de **apresentação e experiência de uso**: nenhum cálculo financeiro, filtro, agrupamento, ordenação ou dado será removido ou alterado.

**Fora de escopo:** banco de dados, migrações, regras financeiras, novos indicadores calculados, dependências, arquitetura, tema global, navegação principal e outros relatórios.

---

## 2. Inventário Funcional (código atual)

| Funcionalidade atual | Implementação encontrada | Problema identificado | Ajuste proposto | Preservação |
|---|---|---|---|---|
| Cabeçalho | Ícone `AttachMoney`, título "Financeiro", `HelpTopBarAction` | Sem problemas relevantes | Manter estrutura e altura; sem subtítulo | Integral |
| Resumo: investido | `MetricCard` "Total investido" (`summary.investedCents`) | Grade fixa 2×2; cartões altos; mistura com textos longos | Cartões compactos em grade adaptativa (1–3 colunas conforme largura/fonte) | Integral |
| Resumo: valor estimado | `MetricCard` "Valor estimado" (`summary.estimatedCents`) | Igual acima | Igual acima | Integral |
| Resumo: diferença | `MetricCard` "Diferença" com cor de erro se negativa | Igual acima; cor não é o único sinal? Valor monetário já traz sinal/contexto | Igual acima, mantendo cor condicional e valor | Integral |
| Resumo: custo médio | `MetricCard` "Custo médio" (`averageCostCents` ou "—") | Igual acima | Igual acima | Integral |
| Notas do resumo | Dica de valuation, data da última estimativa, exemplares sem valuation, exemplares sem valor | Textos soltos, pouco agrupados | Bloco compacto de notas técnicas abaixo da grade, mesma redação | Integral |
| Histórico financeiro | Título, 2 `MetricCard` (vendas, trocas), dica, lista de vendas/trocas (5 + "Ver todos") | Lista sem cartão/agrupamento visual; mistura com gastos | Seção própria com cartões compactos e lista em cartões/linhas agrupadas, mantendo 5 + ver todos | Integral |
| Gastos por fabricante | `SpendingSection` com 5 + "Ver todos", nome + valor | Três seções repetidas empilhadas; sem percentual/barra | Seletor único "Gastos por grupo" com cartões padronizados, percentual e barra | Integral |
| Gastos por série | `SpendingSection`, fallback "Sem série" | Idem | Mesmo seletor e cartões | Integral |
| Gastos por coleção | `SpendingSection`, fallback "Sem coleção" | Idem; estado vazio genérico | Mesmo seletor e cartões + estado vazio padronizado | Integral |
| Filtros de período (chips) | "Este mês", "Mês passado", "Últimos 3 meses" em rolagem horizontal | Sem indicação de rolagem; chip pode cortar na borda; estado selecionado sem vínculo com período aplicado | Chips padronizados com `HorizontalScrollHintBox`; manter os 3 presets atuais | Integral |
| Período personalizado | Diálogo com campos `De`/`Até`, máscara, seletores de data, Limpar/Aplicar | Cores fixas (`0xFF1C1C1E`) quebram tema claro | Cartão de período + diálogo no padrão de Gastos por período, usando tokens | Integral |
| Cartão de total do período | Total e "N meses exibido(s)" | Cálculo do total é feito na tela sobre a lista; mês duplicado infla total | Manter total e contagem derivados da mesma fonte, após corrigir duplicidade | Integral |
| Gastos por mês | Lista "MM/AAAA" + valor, 5 + ver todos, estado vazio genérico | **Meses duplicados** (bloco de renderização repetido no código); lista longa | Lista única, sem duplicidade, com rótulo amigável e ver todos | Integral |
| Duplicidade de meses | `FinanceScreen.kt` repete o bloco `visibleMonths.forEach` duas vezes (linhas ~447–478) no mesmo escopo | Renderiza cada mês duas vezes e o botão "Ver todos" duas vezes | Remover o bloco duplicado na implementação; não alterar dados | Correção aprovada na SPEC |
| Relatório completo | Não existe ação na tela | Sem acesso direto ao relatório completo | Adicionar "Ver relatório completo" mantendo a lista mensal | Integral (ação nova aprovada) |
| Ajuda contextual | `HelpTopBarAction` | Não verificado conteúdo específico | Atualizar texto somente se a UI mudar | Integral |
| Estados vazios | `EmptySpending` com texto genérico | Pouco amigável e igual para todos os casos | Estado vazio padronizado com título, descrição e ícone contextual | Integral |
| Navegação inferior | Barra principal do app | Padding inferior de 16 dp, sem confirmação de inset | Garantir respeito a insets e rolagem até o último item | Integral |

**Funcionalidades verificadas no código que NÃO existem hoje** (não criar sem aprovação): quantidade de aquisições no resumo, percentual por grupo, barra proporcional, presets "Últimos 6 meses"/"Últimos 12 meses", exportação na tela Financeiro.

---

## 3. Diagnóstico da Duplicidade de Meses

**Causa confirmada:** a lista mensal é renderizada por um bloco duplicado no composable da tela Financeiro — o trecho que monta `visibleMonths` e o botão "Ver todos" aparece duas vezes seguidas no mesmo escopo. Os dados do repositório não duplicam: a consulta agrupa por `yearMonth` e o ViewModel apenas repassa a lista.

Consequências observadas na captura: "12/2026 — R$ 2.553,50" aparece duas vezes e o total do período soma a lista já duplicada. **A correção é remover a repetição na camada de apresentação.** Nenhum registro, consulta ou valor financeiro será alterado.

---

## 4. Problemas Adicionais Identificados

- Cores fixas nos cartões de período/total e no ícone (`0xFF1C1C1E`, `0xFF2A2A2A`) ignoram tema claro e tokens.
- Resumo com 4 cartões + até 4 notas soltas gera altura excessiva antes do primeiro conteúdo financeiro.
- Três seções de gastos repetidas (fabricante, série, coleção), cada uma com até 5 linhas + "Ver todos", alongam a tela.
- Chips de período em `horizontalScroll` sem indicação de rolagem.
- Estados vazios usam o mesmo texto genérico e não diferenciam grão (fabricante, série, coleção, mês).
- Valores sem hierarquia tipográfica: resumo, totais e listas têm pesos parecidos.
- `selectedPreset` não é limpo quando o usuário escolhe período personalizado ou limpa o filtro.

---

## 5. Proposta Visual e Técnica (sujeita à aprovação)

```text
$ Financeiro                           [?]

Resumo financeiro
[ Total investido ] [ Valor estimado ]
[ Diferença       ] [ Custo médio    ]
(notas técnicas compactas)

Histórico financeiro
[ Vendas ] [ Trocas ]
(lista 5 + Ver todos)

Gastos por grupo
[ Fabricante ] [ Série ] [ Coleção ]
(cartões com nome, valor, percentual e barra proporcional)
(5 + Ver todos)

Gastos por mês
[ Este mês ] [ Mês passado ] [ Últimos 3 meses ]  →
Cartão de período (ícone, PERÍODO, intervalo, seta)
Cartão total (Total no período, R$ ..., N meses)
Lista mensal única (5 + Ver todos)
Ver relatório completo
```

**Técnica:** reutilizar componentes compartilhados (`MetricCard`, `HorizontalScrollHintBox`, padrão de cartão/barra dos relatórios 027–031, tokens de tema) e `FinanceUiState`/`FinanceViewModel` sem alterar consultas nem cálculos. A contagem de colunas do resumo segue a classe de janela e o `fontScale`, como na tela de completude.

---

## Clarifications

### Session 2026-12-20

- Q: Como mostrar os gastos por fabricante, série e coleção na tela Financeiro? → A: Seletor único "Gastos por grupo" com chips Fabricante | Série | Coleção, mostrando um agrupamento por vez.
- Q: A tela Financeiro deve ter a ação "Ver relatório completo" para Gastos por período? → A: Adicionar o botão "Ver relatório completo" mantendo a lista mensal na Financeiro.
- Q: Os cartões de gastos por grupo devem mostrar percentual e barra proporcional? → A: Sim. Cada cartão mostra nome, valor, percentual do total do grupo e barra proporcional; percentual e barra são derivação de exibição a partir dos mesmos dados, sem alterar cálculos do domínio.

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ler o resumo financeiro de imediato (Priority: P1)
Como dono da coleção, quero ver investido, estimado, diferença e custo médio em cartões compactos, para entender minha situação sem rolar muito.

**Why this priority**: é o topo da hierarquia financeira.
**Independent Test**: abrir a tela com dados e conferir os 4 valores e as notas.

**Acceptance Scenarios**:
1. **Given** aquisições com valor, **When** abro Financeiro, **Then** vejo os 4 indicadores formatados em R$ e as notas existentes.
2. **Given** aquisições sem valor ou sem valuation, **When** abro Financeiro, **Then** as notas correspondentes aparecem sem transformar ausência em zero.
3. **Given** fonte ampliada, **When** aumento `fontScale`, **Then** os cartões reorganizam colunas e nenhum valor é cortado.

### User Story 2 - Analisar gastos por grupo (Priority: P1)
Como dono da coleção, quero ver os maiores gastos por fabricante, série e coleção em cartões padronizados e acessar o restante quando quiser.

**Independent Test**: conferir totais, ordenação, 5 primeiros, "Ver todos (N)", recolher e abrir tudo.

**Acceptance Scenarios**:
1. **Given** mais de 5 itens no grupo, **When** abro a seção, **Then** vejo 5 e o botão "Ver todos (N)"; ao tocar, vejo todos e "Recolher".
2. **Given** grupo sem dados, **When** abro a seção, **Then** vejo estado vazio amigável e específico do grão.
3. **Given** nome longo, **When** exibo em 360 dp, **Then** o valor permanece visível e o nome trunca em até 2 linhas.

### User Story 3 - Filtrar e ler gastos por mês (Priority: P1)
Como dono da coleção, quero escolher um período e ver o total e os meses, sem meses repetidos.

**Independent Test**: aplicar cada preset e período personalizado; conferir total, contagem e lista.

**Acceptance Scenarios**:
1. **Given** dois lançamentos em dezembro/2026, **When** aplico período com dezembro, **Then** "12/2026" aparece uma única vez e o total soma uma vez.
2. **Given** presets, **When** toco "Este mês", "Mês passado" ou "Últimos 3 meses", **Then** o intervalo e a lista atualizam e o chip selecionado fica destacado.
3. **Given** período personalizado, **When** abro o cartão de período e uso `Limpar`/`Aplicar`, **Then** o estado é consistente com o filtro aplicado e o teclado não cobre os campos.
4. **Given** período sem resultados, **When** aplico, **Then** vejo estado vazio de resultado filtrado, diferente de ausência de dados.

### User Story 4 - Consultar histórico financeiro (Priority: P2)
Como dono da coleção, quero ver vendas e trocas concluídas sem confundi-las com gastos.

**Independent Test**: conferir totais de vendas/trocas, lista 5 + ver todos e detalhes por item.

**Acceptance Scenarios**:
1. **Given** vendas e trocas, **When** abro Financeiro, **Then** vejo os totais e a lista preservada.
2. **Given** mais de 5 eventos, **When** toco "Ver todos (N)", **Then** vejo todos e posso recolher.

### Edge Cases
- Aquisição sem valor não entra como zero no custo médio; valores zerados válidos seguem a regra atual.
- Período com datas invertidas ou inválidas mantém as mensagens atuais.
- Mês com múltiplas aquisições soma uma única vez.
- Valores com centavos e formatação `R$ 1.234,56`.
- Valores nulos/fallback "Sem fabricante/série/coleção" conforme regra atual.
- Fonte ampliada e tablet: sem corte de valores e sem cartões esticados.
- Barra inferior não cobre o último registro.

---

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema MUST manter o cabeçalho com ícone, título "Financeiro" e ajuda contextual, em uma linha, com área de toque acessível.
- **FR-002**: O sistema MUST manter os 4 indicadores atuais do resumo (investido, estimado, diferença, custo médio) com os mesmos valores e formatação pt-BR, e todas as notas atuais.
- **FR-003**: O sistema MUST organizar o resumo em grade de cartões compactos, com colunas adaptativas pela largura e `fontScale`, sem cortar valores.
- **FR-004**: O sistema MUST preservar o histórico financeiro (vendas, trocas, dica e lista com 5 + "Ver todos (N)" + "Recolher").
- **FR-005**: O sistema MUST preservar todos os agrupamentos de gastos (fabricante, série, coleção), a ordenação atual, o limite inicial de 5 itens, "Ver todos (N)" e "Recolher", sem limitar cálculos.
- **FR-006**: Os cartões de grupo MUST mostrar nome, valor, percentual do total do grupo e barra proporcional; percentual e barra MUST ser derivados de exibição a partir dos mesmos valores agregados, sem alterar cálculos do domínio, e a barra MUST ter descrição acessível.
- **FR-007**: O sistema MUST usar estados vazios padronizados com título, descrição e ícone contextual, diferenciando ausência de dados de resultado filtrado vazio.
- **FR-008**: O sistema MUST preservar os 3 presets atuais ("Este mês", "Mês passado", "Últimos 3 meses"), em chips com rolagem horizontal e indicação de opções adicionais.
- **FR-009**: O sistema MUST preservar o período personalizado com `De`/`Até`, máscara, calendário, `Limpar` e `Aplicar`, com teclado que não cubra os campos.
- **FR-010**: O cartão de período MUST seguir o padrão visual de Gastos por período e usar tokens do tema (claro e escuro).
- **FR-011**: O sistema MUST manter o cartão de total do período com total e contagem de meses, usando os mesmos dados e regras de formatação.
- **FR-012**: A lista de gastos por mês MUST exibir cada mês uma única vez, sem duplicar linhas, botões ou valores; a causa é o bloco de renderização repetido.
- **FR-013**: O sistema MUST preservar o limite inicial de 5 meses, "Ver todos (N)" e "Recolher".
- **FR-014**: A tela MUST respeitar os insets do Android e a barra de navegação inferior, permitindo rolar até o último item.
- **FR-015**: A tela MUST funcionar em smartphones, tablets, retrato, paisagem, tema claro/escuro e fontes ampliadas, sem sobreposição.
- **FR-016**: Todos os valores financeiros e agrupamentos MUST ter descrição acessível (TalkBack), e a seleção dos filtros e o estado de expansão MUST ser semanticamente identificáveis.
- **FR-017**: O sistema MUST preservar integralmente cálculos, agrupamentos, filtros, arredondamento, formatação, fretes, descontos, totais e tratamento de aquisições sem valor.
- **FR-018**: O sistema MUST NOT alterar banco, migrações, dependências, arquitetura, tema global ou outros relatórios.
- **FR-019**: O sistema MUST atualizar manual do usuário, ajuda contextual e documentação técnica quando a apresentação mudar.
- **FR-020**: A seção "Gastos por grupo" MUST usar um seletor único com chips `Fabricante | Série | Coleção`, mostrando um agrupamento por vez, com o primeiro selecionado por padrão; os três agrupamentos e seus dados permanecem preservados.
- **FR-021**: A tela MUST oferecer a ação "Ver relatório completo" que abre Gastos por período, mantendo na Financeiro o resumo e a lista mensal atuais.
- **FR-022**: O percentual de cada grupo MUST ser calculado sobre o total do agrupamento exibido (soma dos grupos daquele agrupamento), e não sobre o total investido nem sobre outro agrupamento.

### Key Entities

- **Resumo financeiro**: investido, estimado, diferença, custo médio, notas de cobertura/valuation.
- **Histórico financeiro**: vendas, trocas e eventos concluídos (fora dos gastos).
- **Gasto agregado**: grupo (fabricante/série/coleção) e valor em centavos.
- **Gasto mensal**: mês (`AAAA-MM`) e valor em centavos, filtrado por período.
- **Período**: data inicial e final opcionais.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Com os mesmos dados e filtros, todos os valores financeiros exibidos antes e depois são idênticos, exceto pela duplicidade indevida de meses agora corrigida.
- **SC-002**: Cada mês aparece exatamente uma vez na lista; o total do período corresponde à soma única dos meses.
- **SC-003**: 100% das funcionalidades do inventário permanecem acessíveis, incluindo histórico, os três agrupamentos, presets, período personalizado e "Ver todos/Recolher".
- **SC-004**: A tela funciona sem corte ou sobreposição em 360 dp, tablet, retrato/paisagem, temas claro/escuro e `fontScale` ampliado.
- **SC-005**: A rolagem alcança o último item sem ser coberto pela navegação inferior.
- **SC-006**: Os testes automatizados existentes forem aprovados, sem novas falhas de UI/financeiro.
- **SC-007**: A documentação de usuário, ajuda e documentação técnica descrevem a tela implementada.

## Assumptions

- Os 3 presets atuais são a base; "Últimos 6 meses" foi removido a pedido do usuário e não será reintroduzido. "Últimos 12 meses" não existe hoje e não será criado sem aprovação.
- "Quantidade de aquisições" no resumo é apenas ilustrativa na SPEC; não há cálculo disponível hoje e não será criado sem aprovação.
- Percentual e barra, aprovados em Q3, são derivação de exibição a partir dos mesmos valores agregados, sem alterar cálculos do domínio.
- A contagem de meses e o total continuam derivados da lista filtrada de meses.
- O padrão visual segue os relatórios 026–031 e os componentes compartilhados existentes.
- Ações não existentes hoje (exportação própria, novos filtros) ficam fora desta entrega.
