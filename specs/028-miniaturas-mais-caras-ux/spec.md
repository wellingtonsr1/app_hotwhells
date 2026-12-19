# Especificação Técnica: Tela "Miniaturas mais caras" (UX Aprimorada)

**Feature Branch**: `028-miniaturas-mais-caras-ux`
**Data**: 2026-12-18
**Status**: Especificado
**Input**: Refatoração UX/UI da tela «Miniaturas mais caras» (RF02), tendo como base o padrão visual e estrutural da tela **«Composição da coleção»** (feature `027-colecao-composicao-ux`) e, como referência complementar, da feature `026-gastos-por-periodo-ux`.

---

## 1. Visão Geral e Objetivo

Refatorar a tela **Miniaturas mais caras** (`PriceRankingScreen.kt` / `PriceRankingViewModel.kt`) para seguir o padrão visual e de organização da tela **Composição da coleção** (feature 027), com **Gastos por período** (feature 026) como referência complementar: cabeçalho compacto com título curto em 1 linha (sem subtítulo), ícone de filtro (funil) e ajuda, filtros em `ModalBottomSheet` com badge de filtros ativos, resumo em cartões compactos, critério de valor explícito em chips com a cor de seleção do tema (ciano no escuro, laranja no claro) e rolagem horizontal indicada por esmaecimento e seta, alternância de ordem e seleção de base em linha, ranking em cartões com foto destacada e hierarquia clara, Top 5 apenas visual com «Ver todos (N)»/«Recolher», origem e exportação em barra inferior compacta (formatos escolhidos em `ModalBottomSheet`).

A mudança é de apresentação e experiência de uso. **Nenhuma funcionalidade, filtro, indicador, cálculo, classificação, ordenação, informação ou exportação da feature 025 será removida, simplificada ou descontinuada.**

O critério de valorização é o ponto mais sensível: a tela classifica por **Valor estimado** (avaliação cadastrada do colecionador, padrão) ou por **Valor pago** (custo de aquisição: preço + frete − desconto). Esses valores têm naturezas diferentes e continuam separados, rotulados e sem mistura.

---

## Clarifications

### Session 2026-12-18

- Q: No painel de filtros, a seleção deve ser aplicada na hora em que o usuário toca na opção, ou só quando tocar em «Concluir»? → A: Aplicação imediata: cada opção aplica o filtro na hora; «Concluir» apenas fecha o painel; «Limpar filtros» limpa na hora. Mesmo comportamento atual da tela e das features 026/027.
- Q: O novo padrão da barra de exportação (botão compacto + sheet de formatos) deve valer só para esta tela ou já para todos os relatórios? → A: Em todos os relatórios: o padrão de barra inferior compacta com formatos em `ModalBottomSheet` é adotado em todos os relatórios avançados, sem remover nenhuma funcionalidade de exportação existente.
- Q: Na lista do ranking, a tela deve mostrar no máximo 5 itens ao abrir, com «Ver todos (N)»/«Recolher», ou mostrar todos os itens de uma vez? → A: Top 5 visual: no máximo 5 itens ao abrir, com «Ver todos (N)»/«Recolher»; indicadores, ordenação e exportação sempre usam todos os itens.
- Q: O seletor de critério (Valor estimado / Valor pago) e a ordem (Maior → menor / Menor → maior) devem ficar visíveis na tela principal ou dentro do painel de filtros? → A: Na tela principal, como chips em linha (cor de seleção do tema no selecionado, como na tela «Composição da coleção»), logo abaixo do resumo; o critério de classificação fica sempre explícito.
- Q: No painel de exportação, qual formato deve vir selecionado ao abrir: PDF já marcado ou nenhum formato marcado até o usuário escolher? → A: PDF já marcado por padrão; o usuário pode trocar ou tocar direto em «Continuar exportação».
- Q: Qual tela é a base visual e estrutural dos ajustes? → A: A tela **«Composição da coleção»** (feature 027, atualizada em 2026-12-18): título curto com subtítulo opcional, chips com a cor de seleção do tema, linha rolável com esmaecimento e seta quando há itens escondidos, resumo em `MetricCard`, Top 5 visual e barra de exportação compacta. «Gastos por período» (026) fica como referência complementar.
- Q: A tela «Miniaturas mais caras» deve mostrar um subtítulo abaixo do título, como em «Composição da coleção»? → A: Sem subtítulo: só o título «Miniaturas mais caras» em 1 linha. O título é curto e cabe sem corte (com fonte do sistema ≥ 1.3 pode ocupar 2 linhas); o critério de valor já aparece nos chips e nos cartões.
- Q: Como devem aparecer os controles de «Base de valor» e «Ordem» na tela? → A: Duas linhas de chips, cada uma com seu título: «Base de valor» (Valor estimado | Valor pago) e «Ordem» (Maior → menor | Menor → maior).

---

## 2. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- Manter seta de voltar, título «Miniaturas mais caras» em 1 linha com o mesmo comportamento do topo de «Composição da coleção» (redução automática do corpo para caber sem «…»; com fonte do sistema ≥ 1.3 pode usar até 2 linhas para não cortar), **sem subtítulo**, botão de ajuda (`?`) e adicionar ícone de filtro (funil) no cabeçalho.
- O ícone de filtro exibe badge numérico com a quantidade de filtros ativos (0..8 dimensões: fabricante, série, escala, variante, localização, condição, período e faixa de valor).
- O botão de ajuda mantém a ajuda contextual existente (`HelpTopBarAction`), sem modal novo.
- Não criar ações sem funcionalidade implementada.

### RF-02: Filtros em Bottom Sheet
- Mover todos os filtros existentes para um `ModalBottomSheet` aberto pelo ícone de funil, preservando exatamente as dimensões e regras atuais:
  - **Fabricante**, **Série** (inclui «Sem série»), **Escala**, **Variante**, **Localização**, **Condição** — seleção única com opção de desmarcar, aplicação imediata, opções derivadas dos dados atuais e «Mostrar mais/Mostrar menos» quando houver mais de 20 opções.
  - **Período pela data da base** (De/Até em `dd/mm/aaaa`, inclusivo, comparado com a data de referência da base escolhida).
  - **Faixa de valor da base (R$)** (mínimo/máximo em `R$`, inclusivo).
- Manter as validações e mensagens atuais para data inválida, valor inválido, período invertido e faixa invertida.
- Manter «Limpar filtros» sempre visível (com contraste adequado no estado desativado) e adicionar «Concluir» para fechar o sheet.
- Preservar seleções e textos digitados ao expandir/recolher seções e ao fechar/reabrir o sheet. Seções recolhíveis com cabeçalho de toque ≥ 48 dp.
- Não introduzir filtros novos (ex.: ano, código do fabricante, embalagem, situação do exemplar) sem correspondência já implementada.
- Filtros não alteram os registros originais da coleção.

### RF-03: Resumo e Indicadores
- Manter os três indicadores existentes em cartões compactos (`MetricCard`, valor em destaque): **Considerados**, **No ranking** e **Sem avaliação** (na base «Valor estimado») ou **Sem valor de aquisição** (na base «Valor pago»).
- Distribuição equilibrada: com fonte < 130% usar três colunas em linha (sem cartão isolado), com cartões de altura igual e rótulo em até 2 linhas; com fonte ≥ 130% usar uma coluna (mesmo padrão da 027).
- Os indicadores continuam refletindo a base, a ordem e os filtros ativos, com os mesmos cálculos de hoje.
- Não criar indicadores novos com cálculos arbitrários (ex.: maior/menor/média/total não existem hoje nesta tela). Ausência de valor nunca vira zero.

### RF-04: Critério de Valorização e Classificação (Base de Valor)
- Manter o seletor **Base de valor** com as duas opções existentes: **Valor estimado** (padrão) e **Valor pago**. Apresentar em linha própria de chips, com o título «Base de valor» acima, o selecionado na cor de seleção do tema (mesmo padrão dos agrupamentos de «Composição da coleção»); quando houver itens escondidos, indicar com esmaecimento e seta na borda.
- Deixar explícito na tela, no resumo e na exportação qual critério determina o ranking (rótulo da base ativa).
- Preservar as regras de classificação existentes:
  - **Valor estimado** = última avaliação cadastrada do exemplar, pela ordem atual (`date DESC, created_at DESC`), com data de referência e fonte quando existirem; exibir o aviso «Estimativa do colecionador — não é preço de mercado.»
  - **Valor pago** = custo total de aquisição pela regra única `Acquisition.totalCost()` (preço + frete − desconto), com data de aquisição como referência.
- Nunca substituir um valor pelo outro, nunca misturar naturezas diferentes no mesmo ranking e nunca considerar valor ausente como zero. Valor zero cadastrado continua sendo valor válido.
- Exemplar sem valor na base fica fora do ranking e é contado no indicador e na nota de origem.
- A diferença (estimado − pago) só é exibida quando os dois valores existem.

### RF-05: Ordem, Empates e Ranking
- Preservar a alternância de ordem existente: **Maior → menor** (padrão) / **Menor → maior**, em linha própria de chips com o título «Ordem» acima, o selecionado na cor de seleção do tema (ciano no escuro, laranja no claro), com forma e peso diferentes do não selecionado.
- Preservar o critério de ordenação e desempate atual: valor da base (decrescente ou crescente), depois nome do modelo (sem diferenciar caixa), depois código interno (sem diferenciar caixa). Não criar critérios de desempate que alterem silenciosamente o resultado original.
- Reorganizar o ranking em cartões de resultado com hierarquia clara:
  1. Posição no ranking (`1º`, `2º`, …) e fotografia principal da miniatura (`ItemThumbnail`, proporção preservada, placeholder atual quando não houver foto, descrição acessível «Foto principal de {código}»).
  2. Nome do modelo em destaque.
  3. Valor usado na classificação, identificado com a natureza da base ativa (ex.: «Valor estimado: R$ …» ou «Valor pago: R$ …»).
  4. Informações complementares: fabricante, série (ou «Sem série»), variante, código interno, data de referência, fonte (na base estimada), pago, estimado, diferença e marca de saída (exemplar vendido/trocado/arquivado).
- Nenhuma informação exibida hoje pode ser removida dos cartões; a posição no ranking é acréscimo apenas visual derivado da ordenação existente.
- O cartão inteiro continua abrindo a ficha do exemplar; sem ação de edição.

### RF-06: Top 5 e Expansão dos Resultados
- Mostrar inicialmente no máximo **5** itens, com botão «Ver todos (N)» / «Recolher» quando houver mais de 5. Trocar a base, a ordem ou aplicar/limpar filtro recolhe a lista para o Top 5. Estado expandido é só de apresentação e não é persistido.
- A limitação é exclusivamente visual: indicadores, contagens de origem, ordenação completa e exportação sempre usam todos os itens correspondentes aos filtros.
- Recolher afeta somente a visualização.

### RF-07: Detalhamento
- Preservar a abertura da ficha do exemplar ao tocar em um item do ranking (rota existente `ExemplarDetail`), incluindo o estado do relatório ao voltar.
- Manter todos os dados atuais do cartão acessíveis; não transformar a tela em formulário de edição nem alterar dados originais.

### RF-08: Normalização de Fabricantes e Séries
- Esta tela é um ranking por exemplar e não agrupa por fabricante ou série. Verificado: não há agrupamentos duplicados por variação de escrita a corrigir na exibição.
- Os nomes de fabricante e série continuam exibidos como cadastrados (com «Sem série» quando ausente). Nenhum nome é fundido, renomeado ou gravado.
- Se alguma variação de escrita for identificada em revisão futura, a proposta será apresentada separadamente, sem alteração de dados persistidos.

### RF-09: Origem, Base de Cálculo e Exportação
- Manter a nota de origem com: exemplares considerados, quantidade no ranking, saídas, resumo dos filtros aplicados e base ativa.
- Manter a exportação em **PDF**, **CSV** e **XLSX** com todos os itens (não apenas o Top 5), respeitando base, ordem e filtros, com as mesmas 10 colunas atuais (código, modelo, fabricante, série, variante, pago, estimado, diferença, data de referência, fonte), resumo, base ativa e aviso de estimativa quando aplicável. Valores ausentes continuam como texto de ausência, nunca `R$ 0,00`.
- A exportação fica em **barra inferior compacta** com um único botão «Exportar relatório»; os formatos não ficam visíveis permanentemente. Desabilitada quando não houver dados ou o filtro esvaziar o resultado.
- Ao tocar em «Exportar relatório», abrir um `ModalBottomSheet` com o título «Exportar relatório», as opções **PDF** (marcado por padrão), **CSV** e **XLSX** (com descrição breve de cada formato e seleção única), um botão «Continuar exportação» e ação de fechar/voltar sem exportar.
- Confirmar a exportação gera o arquivo no formato escolhido e segue o fluxo de compartilhamento/salvamento existente; o feedback visual de confirmação só aparece depois da geração efetiva do arquivo.
- Fechar o painel sem exportar não altera filtros, base, ordem nem posição de rolagem da lista.
- **Cuidados técnicos da barra inferior:** a barra participa do layout (não sobrepõe o conteúdo); a lista recebe o espaço reservado e rola até o último resultado com o último cartão inteiramente visível; a barra respeita a área de navegação do Android e os insets do sistema; a barra permanece compacta durante a navegação; a seleção de formato só aparece quando o usuário solicita a exportação; a exportação sempre inclui todos os resultados, não apenas os itens visíveis.

### RF-10: Estados da Interface
- Manter os estados atuais: carregamento, erro com «Tentar novamente», coleção vazia, resultado vazio por filtro com «Limpar filtros», erros de validação de filtro, ocorrência de saídas e ausência de fotografia.
- Não confundir ausência de informação com valor zero.

### RF-11: Responsividade, Tema e Acessibilidade
- Manter Material Design 3, temas claro e escuro e tokens/componentes existentes do tema; não alterar o tema global. Cores: coral para ações e barras (`primary`), cor de seleção do tema para chips selecionados (ciano no escuro, laranja no claro), como em «Composição da coleção».
- Funcionar em smartphones e tablets, retrato e paisagem, com fonte ampliada (incluindo 200% no modo compacto), sem corte, sobreposição ou rolagem horizontal involuntária.
- Manter áreas de toque ≥ 48 dp, descrições de imagens e ícones, hierarquia semântica e contraste; não comunicar informação apenas por cor (ex.: saída com texto, não só cor).

### RF-12: Persistência de Estado
- Manter base, ordem, filtros, período e faixa de valor persistidos no `SavedStateHandle` com as mesmas chaves atuais.
- Estado de apresentação (sheet aberto, seções expandidas, lista expandida) não é persistido.

### RF-13: Barra de Exportação Compacta em Todos os Relatórios
- Manter o padrão de barra inferior compacta com «Exportar relatório» e formatos (PDF/CSV/XLSX) em `ModalBottomSheet` já adotado em **todos os relatórios avançados** (Gastos por período, Composição da coleção, Miniaturas mais caras, Duplicatas disponíveis, Modelos mais valorizados e Coleção completa versus incompleta), e verificar que esta tela segue o mesmo padrão.
- A mudança nos demais relatórios é restrita à barra de exportação e ao sheet de formatos: não alterar filtros, listas, indicadores, agrupamentos, navegação, cálculos ou dados desses relatórios.
- Preservar, em cada relatório, os formatos disponíveis, o conteúdo exportado, a seção de origem/resumo, o fluxo de salvamento/compartilhamento e o feedback de conclusão.
- Aplicar os mesmos cuidados técnicos em todos: barra no layout (sem sobreposição), insets e área de navegação respeitados, último cartão rolável até ficar inteiramente visível, barra compacta, formatos só no sheet, fechar sem perder estado e exportação com todos os resultados.
- Requer teste de regressão de exportação em todos os relatórios. Verificação em 2026-12-18: os demais relatórios já usam `ReportExportBottomBar`; resta só conferir na regressão.

---

## 3. Critérios de Aceite

1. A tela segue o padrão visual de «Composição da coleção»: cabeçalho compacto com título curto em 1 linha (até 2 linhas em fonte ≥ 1.3, sempre sem «…»; sem subtítulo), funil (badge) e ajuda; filtros em `ModalBottomSheet`; resumo compacto; chips com a cor de seleção do tema e rolagem horizontal indicada; cartões de resultado; barra inferior compacta de exportação com formatos em sheet.
2. Todos os filtros atuais continuam disponíveis e funcionando: fabricante, série + «Sem série», escala, variante, localização, condição, período pela data da base e faixa de valor da base, com «Limpar filtros» e «Concluir».
3. O critério de valorização (Valor estimado / Valor pago) fica explícito na tela, no resumo e na exportação; valores de naturezas diferentes não se misturam; ausentes não viram zero.
4. Indicadores (Considerados, No ranking, Sem avaliação/Sem valor de aquisição) continuam corretos e equilibrados.
5. A ordenação, o desempate e o tratamento de valores ausentes permanecem iguais aos atuais.
6. O Top 5 é só apresentação; «Ver todos (N)» mostra todos os itens e a exportação contém todos os itens. A barra inferior mostra só o botão «Exportar relatório»; os formatos aparecem em `ModalBottomSheet` ao tocar no botão, e o último cartão rola até ficar inteiramente visível sem sobreposição da barra.
7. Todos os relatórios avançados usam a barra de exportação compacta com sheet de formatos, sem perder nenhum formato, conteúdo exportado ou fluxo de salvamento.
8. Todos os dados atuais do cartão (foto, modelo, fabricante, série, variante, código, valor da base, data de referência, fonte, pago, estimado, diferença, saída) continuam visíveis; tocar no cartão abre a ficha do exemplar.
9. Temas claro e escuro, smartphones e tablets, retrato e paisagem, fonte ampliada e áreas de toque ≥ 48 dp funcionam sem sobreposição nem corte.
10. Testes existentes e novos de UI/domínio ficam verdes, sem regressões nos demais relatórios.
11. Nenhum dado persistido ou regra de negócio é alterado.

---

## 4. DIRETRIZ COMPLEMENTAR — REFATORAÇÃO UX/UI DA TELA MINIATURAS MAIS CARAS

### 4.1. Referência visual e objetivo

Usar **Composição da coleção** (feature 027) como referência principal (base) de direção visual e organização e **Gastos por período** (feature 026) como referência complementar. Não copiar cegamente a estrutura funcional: reutilizar componentes e padrões quando couberem a este relatório.

Padrões da base «Composição da coleção» a replicar nesta tela:
- Topo com título curto em 1 linha (com redução automática para caber) e **sem subtítulo** nesta tela, mantendo funil com badge e ajuda.
- Linhas horizontais roláveis de chips (base de valor, ordem) com o selecionado na cor de seleção do tema, forma e peso diferentes; quando houver itens escondidos, esmaecimento e seta na borda, que somem ao chegar ao fim daquele lado.
- Resumo em `MetricCard` (3 em linha ou 1 coluna em fonte ≥ 130%).
- Cartões de resultado compactos, Top 5 visual com «Ver todos (N)»/«Recolher» e nota de origem.
- Barra inferior compacta com «Exportar relatório» e formatos em `ModalBottomSheet`.

Manter Material Design 3, identidade visual do Diecast Collector, temas claro e escuro e tokens/componentes do tema: coral para ações e barras e cor de seleção do tema para chips selecionados (como em «Composição da coleção»).

### 4.2. REGRA FUNDAMENTAL — PRESERVAR INTEGRALMENTE A FEATURE 025

**Nenhuma funcionalidade, recurso, informação, regra de negócio, filtro, cálculo, classificação, ordenação ou exportação implementada na feature `025-relatorios-avancados` poderá ser removida, simplificada ou descontinuada em razão desta refatoração.**

Se um recurso não aparecer na referência visual, ele deve ser reposicionado (seção, sheet, expansão ou detalhe), nunca eliminado.

### 4.3. Inventário da implementação atual (RF02 — feature 025)

Extraído de `PriceRankingScreen.kt`, `PriceRankingViewModel.kt`, `PriceRankingReport.kt` e testes:

| Recurso | Situação atual | Preservação |
| --- | --- | --- |
| Cabeçalho (voltar, título 2 linhas, ajuda contextual) | `SubscreenTopBar` + `HelpTopBarAction` | Mantido; ganha ícone de filtro |
| Filtros de dimensão (fabricante, série + «Sem série», escala, variante, localização, condição) | Lista vertical recolhível na tela, seleção única, aplicação imediata, «Ver mais» | Movidos para `ModalBottomSheet`; mesma lógica |
| Período pela data da base (De/Até) | Campos de texto no filtro, com validação | Mantido no sheet |
| Faixa de valor da base (mín/máx) | Campos de texto no filtro, com validação | Mantida no sheet |
| «Limpar filtros» sempre visível | `ReportFilterBar` | Mantido no sheet e no estado filtrado vazio |
| Persistência de base, ordem, filtros e textos | `SavedStateHandle` | Mantida, mesmas chaves |
| Indicadores (Considerados, No ranking, Sem avaliação / Sem valor de aquisição) | `MetricCard` em 2 colunas | 3 em linha / 1 coluna por fonte |
| Base de valor (Valor estimado padrão / Valor pago) | Grade de `FilterChip` 2 colunas | Linha própria rolável de chips sob o título «Base de valor», cor de seleção do tema no selecionado (esmaecimento + seta se houver itens escondidos) |
| Nota de estimativa e contagem de sem valor | Textos na lista | Mantidos |
| Ordem (Maior → menor / Menor → maior) | `TextButton` de alternância | Mantida, em linha própria de chips sob o título «Ordem», na cor de seleção do tema, com forma e peso diferentes |
| Ranking (foto, modelo, fabricante, série, variante, código, valor da base, data de referência, fonte, pago, estimado, diferença, saída) | `Card` por item | Mantido em cartões reorganizados + posição no ranking |
| Abertura da ficha do exemplar | Toque no cartão abre `ExemplarDetail` | Mantida |
| Origem (considerados, no ranking, saídas, filtros, base ativa) | `ReportOriginNote` | Mantida |
| Exportação PDF/CSV/XLSX com todos os itens e 10 colunas | `ReportExportPanel` no fim da lista, com formatos sempre visíveis | Mantida em barra inferior compacta (só «Exportar relatório»); formatos em `ModalBottomSheet`; todos os itens |
| Estados (carregando, erro + tentar, coleção vazia, filtro vazio + limpar) | `ReportStateMessage` | Mantidos |
| Ordenação, desempate e cálculos | `PriceRankingReportCalculator` | Inalterados |

### 4.4. Organização visual desejada

#### 4.4.1. Cabeçalho
Seta de voltar, título «Miniaturas mais caras» em 1 linha (até 2 linhas em fonte ≥ 1.3, sem «…»; sem subtítulo), ícone de filtro (funil) com badge e ajuda. Ocupar o mínimo de altura, sem quebra desnecessária do título.

#### 4.4.2. Filtros em Bottom Sheet
- Abrir por `ModalBottomSheet`; seções recolhíveis; opção selecionada na cor de seleção do tema (como em «Composição da coleção»); contraste adequado nos dois temas.
- «Limpar filtros» sempre visível; ação «Concluir» para fechar.
- Seleções e textos preservados ao navegar entre seções e reabrir o sheet.

#### 4.4.3. Resumo
Cartões compactos com valor em destaque e descrição; três em linha em fonte normal, uma coluna em fonte ≥ 130%; adaptação à largura e à fonte.

#### 4.4.4. Base de valor e Ordem
Duas linhas próprias de chips, cada uma com o título acima e rolagem horizontal indicada (esmaecimento e seta na borda) quando houver itens escondidos:
- «Base de valor»: **Valor estimado** / **Valor pago**.
- «Ordem»: **Maior → menor** / **Menor → maior**.
O chip selecionado usa a cor de seleção do tema, com forma e peso diferentes. O critério ativo fica sempre visível no cartão de cada item e no resumo/origem.

#### 4.4.5. Ranking
Cartões compactos com foto e posição à esquerda, nome em destaque, valor da base identificado em segundo nível, informações complementares organizadas abaixo; nenhuma informação atual removida. Top 5 só visual com «Ver todos (N)»/«Recolher».

#### 4.4.6. Detalhes
A ficha do exemplar continua acessível pelo toque no cartão; nenhuma navegação ou destino alterado.

#### 4.4.7. Origem e exportação
Base e resumo de filtros visíveis; barra inferior compacta com o botão «Exportar relatório» (sem formatos visíveis permanentemente); ao tocar, abrir `ModalBottomSheet` com PDF/CSV/XLSX, «Continuar exportação» e fechar; barra fora da sobreposição (participa do layout, respeita insets e área de navegação, lista rola até o último cartão inteiramente visível); fechar o painel preserva filtros e rolagem; feedback só após gerar o arquivo; todos os itens exportados.

### 4.5. Restrições técnicas

- A barra inferior de exportação não deve sobrepor a lista: deve participar do layout, e a lista deve receber o espaço reservado (inclusive o inferior).
- Não alterar cálculos, ordenação, critérios de inclusão/exclusão, desempate ou dados persistidos.
- Não limitar indicadores nem exportação ao Top 5.
- Não remover filtros, informações, campos ou detalhes.
- Não modificar outras telas, o tema global, dependências ou versões.
- Preferir reutilizar componentes da 026/027/relatórios (`ModalBottomSheet`, `MetricCard`, `FilterChip`, `SubscreenTopBar` com título em 1 linha, `ReportStateMessage`, tags, padrões de cor de seleção e de ação) antes de criar novos.
- O `ReportExportPanel` compartilhado pode ser ajustado para o novo padrão de barra compacta com sheet, porque a adoção em todos os relatórios foi aprovada (RF-13). Ajustar com cuidado para preservar formato, conteúdo e fluxo de exportação de cada relatório.

### 4.6. Critérios de aceite adicionais

1. A nova interface segue o padrão visual de «Composição da coleção» sem descaracterizar o relatório.
2. Todos os recursos da feature 025 continuam disponíveis.
3. O Top 5 não limita indicadores, ordenação nem exportação.
4. A barra inferior permanece compacta (só o botão), os formatos só aparecem no sheet ao tocar no botão, e a lista rola até o último cartão inteiramente visível sem sobreposição da barra.
5. Temas claro/escuro, smartphones/tablets, paisagem/retrato e fonte ampliada funcionam sem corte ou sobreposição.
6. Testes existentes continuam aprovados e novos testes cobrem sheet, badge, base de valor, ordem, Top 5, posição, barra compacta com sheet de formatos, rolagem até o último cartão e preservação.

### 4.7. Entrega obrigatória

Antes de implementar: inventário, diagnóstico da interface atual, comparação com a 026/027, mapeamento de preservação, componentes reutilizados/reorganizados, arquivos, riscos e estratégia de testes.

Após implementar: resumo, matriz antes/depois, arquivos modificados, testes e resultados, evidências visuais, pendências e riscos.

**DIRETRIZ FINAL: Refatorar a tela Miniaturas mais caras seguindo o padrão de UX/UI da tela «Composição da coleção» (feature 027), com «Gastos por período» (026) como referência complementar, preservando integralmente todas as funcionalidades da feature 025, sem retirar, reduzir ou descaracterizar qualquer recurso existente.**

---

## 5. Edge Cases

- Coleção vazia: estado vazio explicativo, sem ranking nem exportação habilitada.
- Todos os exemplares sem valor na base escolhida: indicador mostra o total sem valor, ranking vazio, origem explica a ausência e exportação desabilitada.
- Filtro sem correspondência: estado vazio com «Limpar filtros».
- Valor zero cadastrado: é válido e aparece no ranking (não é ausência).
- Empate de valores: desempate atual por modelo e código interno mantido; posição no ranking segue a ordem resultante.
- Período invertido, data inválida, faixa invertida ou valor inválido: mensagem de validação atual, sem aplicar o filtro inválido.
- Exemplar sem fotografia: placeholder atual.
- Exemplar vendido/trocado/arquivado: continua entrando no ranking (todos os status) e marcado como saída por texto e cor.
- Fonte de troca/aquisição ausente: valores ausentes exibidos como texto de ausência, nunca zero.
- Fonte de avaliação ausente na base estimada: linha de fonte omitida, sem inventar valor.
- Painel de exportação fechado sem confirmar: nenhum arquivo é gerado e o estado da tela (filtros, base, ordem e rolagem) permanece igual.
- Exportação com muitos itens ou com o Top 5 recolhido: o arquivo contém todos os itens, não só os visíveis.
- Lista rolada até o fim com fonte ampliada e barra de navegação do Android: o último cartão fica inteiramente visível acima da barra inferior.

## 6. Key Entities

- **Exemplar do relatório**: miniatura com identificação (código interno, modelo, fabricante, série, variante, cor, ano, escala), fotografia principal, status, localização, condição, dados de aquisição e última avaliação.
- **Base de valor**: critério de classificação — «Valor estimado» (última avaliação cadastrada) ou «Valor pago» (custo total de aquisição).
- **Filtro do relatório**: fabricante, série (inclui «Sem série»), escala, variante, localização, condição, período pela data da base e faixa de valor da base.
- **Item do ranking**: exemplar com valor da base, data de referência, valores pago e estimado, diferença, fonte e posição.

## 7. Success Criteria (Measurable Outcomes)

- **SC-001**: Todos os filtros existentes (8 dimensões) ficam acessíveis pelo sheet e o badge reflete o número de dimensões ativas em 100% dos casos.
- **SC-002**: Em 100% dos itens, o valor usado na classificação aparece identificado com a base ativa; nenhum valor ausente é exibido como R$ 0,00.
- **SC-003**: A exportação contém a mesma quantidade de itens do ranking completo (não apenas os 5 exibidos) em PDF, CSV e XLSX, e o último cartão pode ser rolado até ficar inteiramente visível acima da barra inferior compacta.
- **SC-004**: A ordenação e o desempate resultantes são idênticos aos da implementação 025 para os mesmos dados, base e ordem.
- **SC-005**: A tela funciona sem corte ou sobreposição em smartphones e tablets, retrato e paisagem, temas claro e escuro, com fonte ampliada até 200% no modo compacto.
- **SC-006**: Os testes unitários e de interface existentes e novos ficam verdes, sem regressão nos demais relatórios.

## Assumptions

- O padrão da tela «Composição da coleção» (027) — título curto em 1 linha, chips com cor de seleção do tema, linha rolável com esmaecimento e seta, `ModalBottomSheet` com «Concluir», badge no funil, Top 5 visual com «Ver todos (N)»/«Recolher» — é a base aprovada a reutilizar. Nesta tela não há subtítulo.
- A barra de exportação segue o padrão recomendado em todos os relatórios avançados: barra inferior compacta com «Exportar relatório» e formatos em `ModalBottomSheet`, com PDF marcado por padrão (ver RF-13).
- O painel de exportação usa `ModalBottomSheet`, coerente com o sheet de filtros já adotado nas features 026/027.
- O Top 5 é adotado como apresentação inicial por ser o padrão das telas refatoradas; não limita dados nem exportação.
- Os indicadores existentes (Considerados, No ranking, Sem valor) são os únicos a manter; não há indicadores de maior/menor/média/total na feature 025 e novos cálculos não foram aprovados.
- A posição no ranking é um acréscimo apenas visual derivado da ordenação determinística existente.
- A tela mantém o mesmo ponto de entrada e a mesma rota; não há novos destinos de navegação.
- Não há normalização de exibição nesta tela porque o ranking é por exemplar, não agrupado por fabricante/série.
- Este documento segue o formato das features 026/027 e está pronto para `/speckit-clarify` e `/speckit-plan`.
- Ajuste de base em 2026-12-18: a referência principal passou a ser a tela «Composição da coleção» (027), já com título curto + subtítulo, chips na cor de seleção do tema e indicador de rolagem horizontal; o cartão do hub também usa o nome curto «Composição da coleção».
