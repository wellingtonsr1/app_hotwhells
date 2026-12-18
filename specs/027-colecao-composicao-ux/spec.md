# Especificação Técnica: Tela "Coleção por fabricante, série e escala" (UX Aprimorada)

**Feature Branch**: `027-colecao-composicao-ux`
**Data**: 2026-12-17
**Status**: Especificado
**Input**: Refatoração UX/UI da tela «Coleção por fabricante, série e escala» (RF01), seguindo o padrão da feature `026-gastos-por-periodo-ux`.

---

## 1. Visão Geral e Objetivo

Refatorar a tela **Coleção por fabricante, série e escala** (`CompositionScreen.kt` / `CompositionViewModel.kt`) para seguir o padrão visual e de organização adotado em **Gastos por período** (feature 026): cabeçalho compacto com ícone de filtro e ajuda, filtros em `ModalBottomSheet` com badge de filtros ativos, indicadores em cartões compactos e equilibrados, seleção de agrupamento em coral, cartões de resultado com barra de participação, Top 5 apenas visual com «Ver todos (N)»/«Recolher», base de cálculo e exportação em barra fixa no rodapé.

A mudança é de apresentação e experiência de uso. **Nenhuma funcionalidade, filtro, agrupamento, indicador, cálculo ou interação da feature 025 será removida, simplificada ou descontinuada.**

---

## Clarifications

### Session 2026-12-17

- Q: A unificação de fabricantes/séries equivalentes (`Hot Wheels` / `hotwheels`) deve alterar dados persistidos? → A: Não. A unificação vale somente para exibição na agregação/ranking; os dados originais ficam intactos e os nomes originais continuam visíveis nos detalhes. Mesma regra da 026.
- Q: O Top 5 limita a exportação ou os cálculos? → A: Não. O Top 5 é só apresentação inicial da lista; «Ver todos (N)» mostra todos os grupos; exportação, indicadores, gráfico e detalhes sempre usam todos os grupos.
- Q: Existe alternância de escala das barras nesta tela? → A: Não existia. Adotar a mesma da 026 (**Proporcional** padrão e **Legível**), sem persistir a escolha e sem alterar os valores/percentuais calculados.
- Q: Qual comportamento do sheet de filtros? → A: Seleção única por dimensão com aplicação imediata (comportamento atual preservado), «Limpar filtros» e botão «Concluir». O estado de abertura do sheet e a seção expandida são só de apresentação (não persistidos); filtros e agrupamento continuam no `SavedStateHandle`.
- Q: O botão de ajuda muda? → A: Não. Mantém `HelpTopBarAction` com o conteúdo atual.
- Q: Quais regras de unificação só de exibição valem na tela? → A: As mesmas da 026, em todos os seis agrupamentos: fabricante sem diferenciar caixa, acentos e espaços extras (`Hot Wheels` = `hotwheels`); série com as mesmas regras e ignorando o prefixo `HW ` (`HW Race Day` = `Race Day`). Nada é gravado no banco.
- Q: Como distribuir os três indicadores? → A: Os três em linha em fonte normal (cartões de altura igual, rótulo pode quebrar em até 2 linhas) e uma coluna com fonte ≥ 130%, sem cartão isolado.
- Q: Ao mudar o agrupamento ou aplicar um filtro, o que acontece com a lista expandida? → A: Volta ao Top 5. O estado expandido é só de apresentação e não é persistido.
- Q: Como apresentar os seis modos de «Agrupar por»? → A: Linha horizontal rolável de chips, como os períodos da 026, com o selecionado em coral.

---

## 2. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- Manter seta de voltar, título «Coleção por fabricante, série e escala» (até 2 linhas), botão de ajuda (`?`) e adicionar ícone de filtro (funil) no cabeçalho.
- O ícone de filtro exibe badge numérico com a quantidade de filtros ativos (0..6).
- O botão de ajuda mantém a ajuda contextual existente (`HelpTopBarAction`).

### RF-02: Filtros em Bottom Sheet
- Mover os filtros existentes para um `ModalBottomSheet` aberto pelo ícone de funil: **Fabricante**, **Série** (inclui «Sem série»), **Escala**, **Variante**, **Localização**, **Condição**, com as mesmas opções derivadas dos dados atuais.
- Cada dimensão continua de seleção única, com opção de desmarcar, e aplicação imediata ao resultado (mesmo comportamento atual).
- As opções de filtro continuam uma por entidade, com o rótulo original; a unificação de nomes vale só para os grupos exibidos.
- Seções recolhíveis com cabeçalho de toque ≥ 48 dp; opções com «Ver mais» quando houver muitas, como hoje.
- Manter a ação «Limpar filtros» sempre visível e legível no estado desativado; adicionar «Concluir» para fechar o sheet.
- Preservar seleções ao expandir/recolher seções e ao fechar/reabrir o sheet.
- Não alterar critérios de filtragem nem as chaves do `SavedStateHandle`.

### RF-03: Resumo da Coleção (Indicadores)
- Manter **Modelos distintos**, **Exemplares** e **Grupos** em cartões compactos (`MetricCard`, valor em destaque).
- Distribuição equilibrada: com fonte < 130% usar três colunas em linha (sem cartão isolado), com cartões de altura igual e rótulo em até 2 linhas; com fonte ≥ 130% usar uma coluna. (ver Clarifications)
- Indicadores continuam atualizando com o filtro e o agrupamento ativos, com os mesmos cálculos de hoje.

### RF-04: Agrupar por
- Manter os **seis** modos: Fabricante, Série, Escala, Fabricante e série, Fabricante e escala, Série e escala.
- Apresentar em linha horizontal rolável de chips, como os períodos da 026, com o selecionado em coral (sem ciano). Os seis continuam acessíveis por rolagem horizontal. (ver Clarifications)
- O modo selecionado continua persistido no `SavedStateHandle` e trocar de agrupamento continua limpando o grupo aberto.

### RF-05: Resultados, Barras e Cartões
- Preservar o gráfico de barras por grupo com nome, exemplares, modelos e percentual, mantendo a escala proporcional aos valores calculados.
- Adicionar seletor de escala **Proporcional** (padrão) / **Legível**, sem persistir e sem alterar percentuais/valores exibidos.
- Apresentar a lista de grupos em cartões compactos com nome, modelos, exemplares, percentual e barra de participação; o cartão inteiro continua abrindo o drill-down do grupo.
- Preservar a regra atual de que o toque no cartão abre o detalhamento; para isso, a barra é só visual (não tem ação própria).
- Grupos com participação pequena continuam visíveis (barra com largura mínima visual, sem mudar o percentual calculado).

### RF-06: Lista por Agrupamento e Expansão
- Mostrar inicialmente no máximo **5** grupos, com botão «Ver todos (N)» / «Recolher» quando houver mais de 5. Trocar o agrupamento ou aplicar/limpar filtro recolhe a lista para o Top 5. (ver Clarifications)
- A limitação é exclusivamente visual: gráfico, indicadores, drill-down e exportação continuam usando todos os grupos.
- Ordem dos grupos permanece a calculada hoje (exemplares ↓ e rótulo).
- `Top 5` não limita a busca de grupos no drill-down: o grupo aberto continua acessível mesmo se estiver fora do Top 5.

### RF-07: Detalhes do Grupo e Ficha do Exemplar
- Manter o drill-down: título, nome do grupo, botão de voltar, lista de exemplares do grupo (código · modelo, variante, condição, localização, marca de saída quando aplicável).
- Tocar num exemplar continua abrindo a ficha do exemplar.
- O estado de grupo aberto continua no `SavedStateHandle`; filtros, agrupamento e grupo aberto continuam preservados ao voltar da ficha.

### RF-08: Normalização Só de Exibição
- Investigar fabricantes e séries equivalentes por diferença de caixa/espaços/prefixo (`Hot Wheels` / `hotwheels`; `HW Race Day` / `Race Day`).
- Unificar somente para exibição na agregação do relatório, em **todos os seis agrupamentos** (simples e combinados): fabricante sem diferenciar caixa, acentos e espaços extras (`Hot Wheels` = `hotwheels`); série com as mesmas regras e ignorando o prefixo `HW ` (`HW Race Day` = `Race Day`). Os grupos equivalentes aparecem juntos, somando modelos e exemplares, com o nome canônico escolhido para exibição e marca discreta de grupo normalizado, como na 026. (ver Clarifications)
- Os nomes originais continuam intactos nos dados e nas opções de filtro (uma opção por entidade). O cartão do grupo mostra o selo discreto «unificado» quando junta grafias diferentes; o detalhe lista os exemplares com os campos atuais; a exportação usa o rótulo canônico do grupo.
- Nenhum dado persistido é renomeado, fundido ou alterado.

### RF-09: Base de Cálculo e Exportação
- Manter o rodapé sobre a base considerada (exemplares considerados · saídas) e o resumo de filtros.
- Manter a exportação em `PDF`, `CSV` e `XLSX` com todos os grupos (grupo, modelos, exemplares, percentual), resumo (base, filtros, agrupamento, totais) e feedback visual só após gerar o arquivo.
- A exportação fica em **barra fixa no rodapé**, abaixo da lista (o conteúdo rola até o fim sem sobreposição), desabilitada quando não houver dados ou o filtro esvaziar o resultado.

### RF-10: Estados e Concordância
- Manter os estados de carregamento, erro com «Tentar novamente», coleção vazia e filtro sem resultado com «Limpar filtros».
- Manter a concordância singular/plural de contadores e a posição do conteúdo após filtro/agrupamento, sem quebrar a rolagem.

---

## 3. Critérios de Aceite

1. A tela segue o padrão visual de Gastos por período: cabeçalho compacto com funil (badge) e ajuda, filtros em `ModalBottomSheet`, resumo compacto, chips coral, cartões com barra e barra fixa de exportação.
2. Todos os seis filtros continuam disponíveis e funcionando igual a hoje, com «Limpar filtros» e «Concluir».
3. Os seis modos de agrupamento continuam disponíveis e funcionando.
4. Os indicadores (modelos distintos, exemplares, grupos) continuam corretos e equilibrados.
5. Resultados, percentuais e barras continuam coerentes com os cálculos atuais.
6. O Top 5 é só apresentação; «Ver todos (N)» mostra todos os grupos e a exportação contém todos os grupos.
7. Drill-down e ficha do exemplar continuam acessíveis e preservam estado ao voltar.
8. Nomes equivalentes aparecem unificados só na exibição; dados persistidos não mudam.
9. Temas claro e escuro, smartphones e tablets, fonte ampliada, rolagem e áreas de toque ≥ 48 dp funcionam sem sobreposição nem corte.
10. Testes existentes e novos de UI/domínio ficam verdes.

---

## 4. DIRETRIZ COMPLEMENTAR — REFATORAÇÃO UX/UI DA TELA COLEÇÃO POR FABRICANTE, SÉRIE E ESCALA

### 4.1. Referência visual e objetivo

Usar como referência visual a captura atual da tela (estado a melhorar) e a tela **Gastos por período** após a refatoração 026 (direção visual desejada). Não copiar cegamente a estrutura funcional de Gastos por período: reutilizar seus padrões visuais e componentes quando couberem a este relatório.

Manter Material Design 3, identidade visual do Diecast Collector, coral como destaque, temas claro e escuro e tokens/componentes do tema (sem valores arbitrários nem alteração global de cores).

### 4.2. REGRA FUNDAMENTAL — PRESERVAR INTEGRALMENTE A FEATURE 025

**Nenhuma funcionalidade, recurso, informação, regra de negócio, filtro, cálculo, agrupamento ou capacidade implementada na feature `025-relatorios-avancados` poderá ser removida, simplificada ou descontinuada em razão desta refatoração.**

Se um recurso não aparecer na referência visual, ele deve ser reposicionado (seção, sheet, expansão ou detalhe), nunca eliminado.

### 4.3. Inventário da implementação atual (RF01 — feature 025)

Extraído de `CompositionScreen.kt`, `CompositionViewModel.kt`, `CompositionReport.kt` e testes:

| Recurso | Situação atual | Preservação |
| --- | --- | --- |
| Cabeçalho (voltar, título 2 linhas, ajuda contextual) | `SubscreenTopBar` + `HelpTopBarAction` | Mantido; ganha ícone de filtro |
| Filtros (fabricante, série + «Sem série», escala, variante, localização, condição) | Lista vertical recolhível na tela, seleção única, aplicação imediata, «Ver mais» | Movidos para `ModalBottomSheet`; mesma lógica |
| «Limpar filtros» sempre visível | `ReportFilterBar` | Mantido no sheet e no estado filtrado vazio |
| Persistência de filtros, agrupamento e grupo aberto | `SavedStateHandle` | Mantido |
| Indicadores (modelos distintos, exemplares, grupos) | 3 `MetricCard` em 2 colunas (1 isolado) | 3 colunas / 1 coluna por fonte |
| 6 agrupamentos | Grade de `FilterChip` 2 colunas (1 coluna ≥ 150%) | Mantidos os 6, linha horizontal rolável, destaque coral |
| Estados (carregando, erro + tentar, coleção vazia, filtro vazio + limpar) | `ReportStateMessage` | Mantidos |
| Gráfico de barras por grupo | `HorizontalBarChart` com exemplares, modelos, % | Mantido + escala Proporcional/Legível |
| Lista de grupos | Todos os grupos em `Card` (nome, modelos, exemplares, %) | Top 5 visual + «Ver todos (N)»/«Recolher», cartão com barra |
| Drill-down do grupo | Título, nome, voltar, exemplares do grupo | Mantido |
| Linha de exemplar e abertura da ficha | Código · modelo, variante, condição, localização, saída | Mantida, sem mesclar semântica |
| Base de cálculo e resumo de filtros | `ReportOriginNote` | Mantidos |
| Exportação PDF/CSV/XLSX com todos os grupos | `ReportExportPanel` no fim da lista | Mantida em barra fixa, todos os grupos |
| Ajuda contextual | `HelpTopBarAction` | Mantida |
| Ordenação e cálculos | `CompositionReportCalculator` | Inalterados |

### 4.4. Organização visual desejada

#### 4.4.1. Cabeçalho
Seta de voltar, título, ícone de filtro (funil) com badge e ajuda. Ocupar o mínimo de altura.

#### 4.4.2. Filtros em Bottom Sheet
- Abrir por `ModalBottomSheet`; seções recolhíveis; opção selecionada em coral; contraste adequado nos dois temas.
- «Limpar filtros» sempre visível; ação «Concluir» para fechar.
- Seleções preservadas ao navegar entre seções e reabrir o sheet.

#### 4.4.3. Resumo
Cartões compactos com valor em destaque e descrição; distribuição equilibrada; adaptação à largura e à fonte.

#### 4.4.4. Agrupar por
Seis modos em linha horizontal rolável de chips, responsivos, com coral no selecionado. Nenhum modo removido.

#### 4.4.5. Resultados e barras
Nome, exemplares, modelos, percentual e barra legíveis; proporcionalidade preservada; grupos pequenos visíveis; alternativa Proporcional/Legível.

#### 4.4.6. Lista e expansão
Cartões compactos com hierarquia clara, informações complementares preservadas, interação atual (abrir grupo) mantida. Top 5 só visual com «Ver todos (N)»/«Recolher».

#### 4.4.7. Detalhes
Todos os detalhes atuais continuam acessíveis; nenhuma navegação ou destino alterado.

#### 4.4.8. Base e exportação
Base e resumo de filtros visíveis; exportação em barra fixa no rodapé com formato e botão; feedback só após gerar o arquivo; todos os grupos exportados.

### 4.5. Restrições técnicas

- Não alterar cálculos, ordenação, critérios de inclusão/exclusão nem dados persistidos.
- Não realizar fusões automáticas de fabricantes/séries nos dados persistidos; unificação só de exibição (ver RF-08 e Clarifications).
- Não limitar exportação nem indicadores ao Top 5.
- Não remover filtros, agrupamentos, informações ou detalhes.
- Não modificar outras telas, o tema global, dependências ou versões.
- Preferir reutilizar componentes da 026/relatórios (`ModalBottomSheet`, `ExportBottomBar`, tags, padrões de coral) antes de criar novos.

### 4.6. Critérios de aceite adicionais

1. A nova interface segue o padrão visual de Gastos por período sem descaracterizar o relatório.
2. Todos os recursos da feature 025 continuam disponíveis.
3. O Top 5 não limita cálculos, gráfico nem exportação.
4. Temas claro/escuro, smartphones/tablets, paisagem/retrato e fonte ampliada funcionam sem corte ou sobreposição.
5. Testes existentes continuam aprovados e novos testes cobrem sheet, badge, Top 5, escala, normalização e preservação.

### 4.7. Entrega obrigatória

Antes de implementar: inventário, diagnóstico da interface atual, comparação com a 026, mapeamento de preservação, componentes reutilizados/reorganizados, arquivos, riscos e estratégia de testes.

Após implementar: resumo, matriz antes/depois, arquivos modificados, testes e resultados, evidências visuais, pendências e riscos.

**DIRETRIZ FINAL: Refatorar a tela Coleção por fabricante, série e escala seguindo o padrão de UX/UI de Gastos por período, preservando integralmente todas as funcionalidades da feature 025, sem retirar, reduzir ou descaracterizar qualquer recurso existente.**

---

## Assumptions

- O padrão 026 (coral, `ModalBottomSheet`, barra fixa de exportação, Top 5 visual, normalização só de exibição, escala Proporcional/Legível) é a referência aprovada a reutilizar.
- «Coleção por fabricante, série e escala» corresponde ao RF01 já implementado em `CompositionScreen.kt` e já com padrão visual parcial da 025 (filtros recolhíveis, `MetricCard`, origem e exportação no fim).
- A tela mantém o mesmo ponto de entrada e a mesma rota; não há novos destinos de navegação.
- A normalização de exibição pode ser feita na agregação do relatório, como na 026, sem mudar contratos de dados nem o banco.
