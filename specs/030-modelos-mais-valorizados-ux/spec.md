# Especificação Técnica: Tela "Modelos mais valorizados" (UX/UI)

**Feature Branch**: `030-modelos-mais-valorizados-ux`
**Data**: 2026-12-19
**Status**: Especificado — clarificado em 2026-12-19; aguarda aprovação antes da implementação
**Input**: Refatoração UX/UI da tela «Modelos mais valorizados» (RF05 da feature `025-relatorios-avancados`), tendo como referência principal **«Composição da coleção»** (`027-colecao-composicao-ux`) e, como referências complementares, **«Gastos por período»** (`026`), **«Miniaturas mais caras»** (`028`) e **«Duplicatas disponíveis»** (`029`).

> **Entrega desta etapa:** somente esta especificação e as decisões de escopo. Nenhum código, teste, banco ou documentação de usuário foi alterado. A implementação começa só depois da aprovação.

---

## 1. Visão Geral e Objetivo

Refatorar a apresentação da tela **Modelos mais valorizados** (`ValuationScreen.kt` / `ValuationViewModel.kt`) para seguir a estrutura visual e os padrões de UX/UI já usados nos relatórios avançados: cabeçalho compacto com subtítulo, funil com badge e ajuda; filtros em `ModalBottomSheet`; resumo em cartões compactos; ordenação em chips; ranking em cartões com foto, posição, valores, sinal textual e barra proporcional; Top 5 visual; nota de origem e exportação em barra fixa no rodapé.

A mudança é de **apresentação e experiência de uso**. Nenhuma funcionalidade, filtro, indicador, cálculo, classificação, ordenação, exclusão, navegação ou capacidade de exportação da feature 025 será removida, simplificada ou trocada.

**Ponto crítico — o que «valorizado» significa nesta tela:** a implementação atual da 025 (FR-6100–FR-6114, RC-06) classifica **exemplares**, não modelos agregados. Cada linha é um exemplar com **custo de aquisição** e **avaliação atual estimada** válidos:

- **Valor de aquisição** = `Acquisition.totalCost()` = preço + frete − desconto; sem preço, não há custo.
- **Valor atual estimado** = última avaliação cadastrada (`date DESC, created_at DESC`); é estimativa do colecionador, **não** preço de mercado.
- **Variação absoluta** = valor atual − valor de aquisição (em centavos; pode ser negativa).
- **Variação percentual** = (variação absoluta ÷ custo) × 100, só quando o custo é maior que zero, 1 casa decimal, meio para cima, com sinal. Custo zero tem absoluta, mas percentual «não calculável».
- **Fora do ranking**: sem avaliação, sem valor de aquisição ou data de avaliação anterior à aquisição (datas inconsistentes). Esses exemplares são contados e listados com motivo, nunca tratados como R$ 0,00 ou 0%.

O título da tela «Modelos mais valorizados» é preservado. A unidade de linha continua sendo o exemplar (com código), e a interface deve deixar isso explícito, sem chamar exemplar de modelo (Constituição IV.3).

---

## Clarifications

### Session 2026-12-19

- Q: O Resumo deve manter só os 6 indicadores de contagem já existentes na 025 ou incluir totais financeiros derivados? → A: Manter os 6 indicadores atuais (com base completa, valorizados, desvalorizados, estáveis, sem dados suficientes e datas inconsistentes). Não criar somas monetárias nem percentual acumulado novos nesta refatoração.
- Q: A lista de ranking deve adotar Top 5 visual com «Ver todos (N)»/«Recolher», como nas telas 027 e 029? → A: Sim. No máximo 5 exemplares visíveis ao abrir; «Ver todos (N)» expande e «Recolher» volta a 5. Indicadores, ordenação e exportação sempre usam todos os itens.
- Q: Qual base deve ser usada pela barra proporcional dos cartões do ranking? → A: Percentual de valorização em relação ao maior percentual positivo do ranking. Itens com percentual não calculável ou ≤ 0 não usam barra coral: mostram sinal e texto («estável», «desvalorização», «não calculável»).
- Q: Ao abrir a ficha de um exemplar e voltar para a tela, o que deve ser preservado? → A: Preservar filtros, ordem, Top 5 aberto, cartões expandidos e posição de rolagem como estavam. A lista só recolhe para 5 ao mudar filtro ou ordem.
- Q: Como deve aparecer a barra nos cartões com variação percentual negativa, estável ou não calculável? → A: Mostrar o trilho neutro vazio, sem preenchimento coral, alinhado aos demais cartões; o sinal e o texto («desvalorização», «estável», «não calculável») dizem o significado.
- Q: Em tablet ou tela larga, com fonte ampliada (≥ 1,3), como o Resumo deve organizar os 6 cartões? → A: Adaptar à classe de janela: compacto com fonte ≥ 1,3 usa 1 coluna; médio/expandido com fonte ≥ 1,3 usa 2 colunas. Com fonte normal, até 3 colunas em qualquer largura.
- Q: No painel de filtros, o que deve acontecer ao tocar em «Concluir» com uma data ou faixa de valor inválida? → A: «Concluir» só fecha o painel e mantém o último filtro válido aplicado; o texto inválido e a mensagem ficam guardados para correção ao reabrir. O comportamento segue 026/027/028.
- Q: Em tablet ou orientação paisagem, como os cartões do ranking devem usar a largura extra? → A: Uma coluna, com largura útil máxima de 720 dp centralizada (padrão já usado nas listas do app), sem esticar os cartões.

Decisões de escopo tomadas a partir da implementação atual (sujeitas à aprovação):

- A análise não localizou um «Documento Mestre» no repositório; as fontes de verdade foram a Constituição, a spec 025, o código atual e o manual do usuário.
- O filtro «Modelo» citado como possibilidade no pedido **não existe** na 025 e não será criado; «Variante» continua sendo o filtro de identificação disponível.
- A ordenação existente tem apenas dois critérios (variação percentual e variação absoluta, ambas decrescentes); não serão criados «maior valor estimado», «maior valor de aquisição» ou «nome».
- O controle «Proporcional / Legível» não será adotado: não há gráfico de distribuição nem necessidade real; a barra é uma escala percentual linear simples declarada na legenda.
- «Valorização acumulada» e totais financeiros do Resumo ficam fora desta refatoração; exigiriam novos cálculos de exibição, não aprovados.
- O estado expandido/recolhido de cartões e lista, o sheet de filtros e o sheet de exportação são apenas de apresentação e não são gravados no `SavedStateHandle`; o estado visual (Top 5, cartões expandidos e rolagem) é preservado ao voltar da ficha enquanto a tela permanece na pilha de navegação.

---

## 2. Matriz de Preservação (implementação atual como fonte de verdade)

| Funcionalidade atual | Localização no código | Alteração proposta | Preservação |
| --- | --- | --- | --- |
| Linha = exemplar com custo e avaliação válidos; modelo/variante são identificação | `ValuationReportCalculator.build` (`ValuationReport.kt`, FR-6100) | Nenhuma mudança de regra; cartão deixa explícito o exemplar | Integral |
| Custo de aquisição = preço + frete − desconto; sem preço, fora do ranking | `toAcquisition` + `Acquisition.totalCost()` (FR-6101) | Só apresentação | Integral |
| Valor atual = última avaliação (`date DESC, created_at DESC`), rotulada como estimativa | `toValuation` + `ReportDao` (FR-6101) | Só apresentação; rótulo de estimativa mantido | Integral |
| Variação absoluta e percentual com sinal; custo zero não calculável; 1 casa, meio para cima | `ValuationItem.absoluteDiffCents`, `percentTenths`, `ReportMath.percentTenths` (FR-6102/6103) | Só apresentação; barra não altera valores | Integral |
| Fora do ranking: sem avaliação, sem aquisição, datas inconsistentes | `ValuationItem.from`, `ValuationExclusion` (FR-6104/6105) | Cartões compactos, mesma informação e motivo | Integral |
| População com todos os status; saídas marcadas | `ReportPopulation` (PD-01) + `isExit` | Manter marca «Saída» | Integral |
| Ordenação: percentual (padrão) ou absoluta, decrescente, com desempates atuais | `ValuationReportCalculator.build` (FR-6108) | Chips em linha, mesma lógica | Integral |
| 6 indicadores: base completa, valorizados, desvalorizados, estáveis, sem dados, datas inconsistentes | `ValuationIndicators` + `ValuationReport` (FR-6109) | Reorganizar em grade compacta de até 3 colunas; sem novos cálculos | Integral |
| 8 dimensões de filtro: fabricante, série (inclui «Sem série»), escala, variante, localização, condição, período da avaliação, faixa de valor atual | `ValuationFilter`, `ValuationFilterSection`, `CompositionOptionsBuilder` (FR-6110) | Mover para `ModalBottomSheet`; mesma lógica e validações | Integral |
| «Limpar filtros», «Mostrar mais/menos», seleção única por toque, aplicação imediata | `ReportFilterBar`, `ReportCollapsibleFilterHeader` | Manter no sheet e no estado filtrado vazio | Integral |
| Validações de data inválida, período invertido, valor inválido, faixa invertida | `ValuationViewModel.applyDateTexts`/`applyValueTexts` | Mensagens atuais preservadas | Integral |
| Persistência de ordem, filtros e textos no `SavedStateHandle` | `ValuationViewModel` (chaves `report_valuations_*`) | Manter mesmas chaves e comportamento | Integral |
| Linha do ranking: foto/placeholder, modelo, fabricante, série, variante, código, valores, datas, fonte, saída | `ValuationRow` (FR-6106) | Reorganizar em cartão compacto com posição, barra e expansão | Integral |
| Abertura da ficha do exemplar ao tocar na linha | `onOpenExemplar` (FR-6112) | Manter no toque do cartão | Integral |
| Exclusões listadas com motivo, datas e saída | `ValuationRow`/`ValuationExclusionRow` + `OriginSection` | Manter seção «Fora do ranking» | Integral |
| Nota de origem: considerados, no ranking, saídas, filtros; nota da base | `OriginSection` (FR-6113) | Manter conteúdo na rolagem | Integral |
| Exportação PDF/CSV/XLSX: resumo, tabela de ranking com 12 colunas, tabela de exclusões com 6 colunas, todos os itens | `valuationExportSpec` + `ReportExport.kt` | Mover botão para barra fixa e formatos para sheet; conteúdo e colunas iguais | Integral |
| Estados: carregando, erro + tentar, coleção vazia, filtro vazio + limpar, erro de filtro | `ValuationContent`/`ReportStateMessage` | Manter componentes e ações | Integral |
| Ajuda contextual | `HelpTopBarAction` + capítulo 38 do manual | Manter botão; detalhar as regras da valorização no texto de ajuda | Preservada e ampliada |

---

## 3. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- `SubscreenTopBar` com seta de voltar, título «Modelos mais valorizados» com redução automática do corpo para caber sem «…» (1 linha com fonte normal; até 2 linhas com fonte do sistema ≥ 1.3), **subtítulo «Valorização da coleção»**, botão de filtro (funil) com badge e botão de ajuda (`?`).
- O badge só aparece quando há pelo menos uma dimensão ativa e mostra a contagem (1..8). Com zero filtros, só o funil aparece. Dimensões contadas: fabricante, série, escala, variante, localização, condição, período (se qualquer ponta preenchida) e faixa de valor (se qualquer limite preenchido). Não contar dimensões com valor vazio.
- Manter `HelpTopBarAction`, sem criar modal novo. O capítulo de ajuda dos relatórios analíticos passa a explicar, para esta tela: o que é valorização, a base de cálculo (custo de aquisição × avaliação atual), que a avaliação é estimativa do colecionador e não mercado, como funciona a ordenação, o que fica fora do ranking (sem avaliação, sem aquisição, datas inconsistentes, custo zero no percentual), a base da barra e como os filtros afetam os resultados.
- Nenhuma ação sem funcionalidade implementada.

### RF-02: Filtros em Bottom Sheet
- Mover os filtros extensos da tela para um `ModalBottomSheet`, aberto pelo funil, com as mesmas seções recolhíveis, opções derivadas dos dados atuais e seleção única com toque para desmarcar:
  1. Fabricante
  2. Série (inclui «Sem série»)
  3. Escala
  4. Variante
  5. Localização (inclui sublocalizações, como hoje)
  6. Condição
  7. Período pela data da avaliação atual (De/Até em `dd/mm/aaaa`, inclusivo)
  8. Faixa de valor atual estimado (R$ mínimo/máximo, inclusivo)
- Preservar aplicação imediata ao resultado, «Mostrar mais (N)/Mostrar menos» quando houver mais de 20 opções, estado ativo visível no cabeçalho da seção («1 selecionado»), «Limpar filtros» sempre visível (contraste adequado quando desativado) e «Concluir» para fechar.
- Preservar textos digitados e seleções ao expandir/recolher seções, fechar/reabrir o sheet e recriar a tela; o cabeçalho das seções tem alvo ≥ 48 dp.
- Preservar as validações e mensagens atuais: data inválida, período invertido, valor inválido e faixa invertida. Em erro, a mensagem fica visível dentro do sheet e os filtros válidos anteriores permanecem aplicados. «Concluir» fecha mesmo com erro; o texto inválido e a mensagem ficam guardados para correção ao reabrir, e o badge reflete apenas o filtro válido aplicado.
- Não criar filtro «Modelo», «Critério de valorização» nem qualquer outro sem suporte na 025. Filtros não alteram dados da coleção.
- Filtros ativos devem ser reconhecíveis pelo badge e pela nota de origem (resumo textual atual).

### RF-03: Resumo
- Seção «Resumo» com os **6 indicadores existentes** em `MetricCard` compactos, valor em destaque, rótulo em até 2 linhas, na ordem atual:
  1. Com base completa (`items.size`)
  2. Valorizados (`absoluteDiffCents > 0`)
  3. Desvalorizados (`absoluteDiffCents < 0`)
  4. Estáveis (`absoluteDiffCents == 0`, base completa)
  5. Sem dados suficientes (exclusões sem avaliação / sem aquisição)
  6. Datas inconsistentes
- Os 6 indicadores continuam somando `consideredCount` (com filtros); preservar os cálculos derivados atuais de `ValuationReport` sem criar somas monetárias, percentual acumulado ou novos cálculos financeiros.
- Layout adaptado à classe de janela, sem dimensões fixas que quebrem a partir de 360 dp: com fonte normal (< 1.3), até 3 cartões por linha em qualquer largura (duas linhas de 3); com fonte ≥ 1.3, 1 coluna em largura compacta (celular) e 2 colunas em largura média/expandida (tablet). Altura alinhada por linha, sem quebra inadequada de números e sem reduzir a fonte para caber.
- Valores ausentes nunca aparecem como zero financeiro.

### RF-04: Ordenação
- Preservar apenas os dois critérios existentes, em chips em linha abaixo do Resumo, na cor de seleção do tema e com estado selecionado semanticamente identificado:
  - «Percentual» (padrão) — ordena por variação percentual
  - «Absoluto» — ordena por variação absoluta
- A troca de ordem recalcula o ranking com a mesma lógica de desempate da 025 (percentual: não calculáveis por último, depois absoluta, nome, código; absoluta: depois percentual, nome, código).
- Não criar critérios novos. A ordenação ativa fica visível na tela e persiste no `SavedStateHandle` (chave atual).

### RF-05: Ranking em Cartões
- Reorganizar a listagem em cartões compactos no padrão de Composição da coleção, preservando a linha = exemplar. Cada cartão mostra:
  - Posição no ranking (1º, 2º, …) quando o exemplar está no ranking.
  - Foto principal via `ItemThumbnail` (proporção preservada, placeholder padrão quando ausente, descrição acessível atual).
  - Nome do modelo em destaque; fabricante · série (ou «Sem série»); escala (dado já disponível em `ReportExemplar.scale`, exibido junto à identificação).
  - Valores essenciais no cartão recolhido: «Aquisição» (ou «Sem valor de aquisição»), «Valor atual estimado» (ou «Sem avaliação»), variação absoluta com sinal e variação percentual com sinal e texto («valorização», «desvalorização», «estável», «não calculável (aquisição igual a zero)»).
  - Barra proporcional conforme RF-06; marca «Saída» quando `isExit`.
  - Controle de expansão (chevron com descrição «Expandir»/«Recolher» e alvo ≥ 48 dp).
- O toque no corpo do cartão mantém a abertura da ficha do exemplar (`onOpenExemplar`, FR-6112). O chevron toca apenas o estado expandido.
- Área expandida mostra somente informações já existentes: variante, código interno, período aquisição → data da avaliação atual, fonte da avaliação (quando houver), status de saída (quando aplicável) e a nota de base de cálculo. Não criar histórico financeiro, exemplares associados inexistentes ou valores fictícios.
- Cartão recolhido prioriza leitura essencial; em fonte ampliada o conteúdo expande em altura sem corte nem sobreposição.
- Todos os cartões usam o padrão de imagem em miniatura do catálogo; não carregar resolução desnecessária.
- O ranking e as exclusões ficam em uma coluna, com largura útil máxima de 720 dp centralizada em telas largas (tablet/paisagem); não criar grade de cartões.

### RF-06: Barras de Valorização
- Reutilizar visual de barra dos relatórios: trilho neutro (`surfaceVariant`/token equivalente), preenchimento coral (`primary`), cantos arredondados, espessura e espaçamento consistentes.
- Base da barra: **percentual de valorização do exemplar dividido pelo maior percentual positivo do ranking filtrado**, limitado a 100%; rótulo/legenda acessível informa o percentual e a base («em relação à maior valorização do ranking: X%»). A base fica explicada na ajuda e em legenda da seção.
- Exemplares com percentual ≤ 0 ou não calculável **não** exibem preenchimento coral: mostram o trilho neutro vazio, alinhado aos demais cartões, com sinal e texto («estável», «desvalorização», «não calculável»). Nunca comunicar o significado só por cor.
- Quando não houver nenhum percentual positivo no ranking, todas as barras ficam com o trilho vazio e a legenda não exibe base numérica (mostra «Sem valorização positiva no ranking»).
- A barra é só indicador visual: não altera valores, percentuais, ordenação nem exportação. Não confundir com participação no valor da coleção.
- Acessibilidade: descrição semântica com valor/percentual e base; não anunciar apenas a imagem da barra.

### RF-07: Ranking Resumido (Top 5 Visual)
- Mostrar no máximo 5 exemplares do ranking ao abrir. Com mais de 5, exibir controle «Ver todos (N)» (N = total de itens do ranking) e, aberto, «Recolher».
- O Top 5 é só visual: indicadores, ordenação, posição, contagem «Fora do ranking» e exportação usam sempre todos os itens filtrados.
- Alterar ordem, filtro ou limpar filtros recolhe a lista para 5 e volta ao topo da listagem.
- Ao abrir a ficha de um exemplar e voltar, preservar filtros, ordem, Top 5 aberto, cartões expandidos e posição de rolagem (mesma entrada de navegação).
- Não limitar a seção «Fora do ranking» pelo Top 5.
- Sem itens no ranking, o controle não aparece; quando houver somente exclusões, preservar a seção de exclusões.

### RF-08: Fora do Ranking
- Preservar a seção «Fora do ranking» com todos os exemplares excluídos, mantendo motivo (sem avaliação, sem valor de aquisição, datas inconsistentes com as duas datas), modelo, código, marca «Saída» e demais dados atuais.
- Aplicar apresentação compacta em cartões consistente com o ranking, sem posição, barra ou variação; não abrir folha de detalhes financeiros fictícios.
- Manter a abertura da ficha? **Não existe hoje** nas linhas de exclusão; não criar ação nova sem aprovação. (As linhas de exclusão continuam só informativas, como na 025.)
- Secção oculta quando não houver exclusões (evitar zero falso).

### RF-09: Nota de Origem
- Manter no corpo rolável, depois das listas e antes da barra de exportação, o `ReportOriginNote` atual: base considerada, no ranking, saídas, filtros ativos e a nota sobre custo/avaliação/estimativa/custo zero.
- Nenhum texto da nota pode afirmar valor de mercado nem mudar o significado dos cálculos.

### RF-10: Exportação do Relatório
- Barra inferior fixa, participando do layout (não sobrepõe cartões), com `Surface`, `ReportExportBottomBar` e um único botão coral «Exportar relatório», respeitando insets/área de navegação e alvo ≥ 48 dp.
- Ao tocar, abrir sheet de formatos como nas demais telas: **PDF** (selecionado por padrão), **CSV** e **XLSX**, com descrição breve, «Continuar exportação» e fechar sem exportar. Feedback de sucesso/erro só depois da geração efetiva do arquivo.
- Preservar o `valuationExportSpec`: título, slug `modelos-mais-valorizados`, linhas de resumo atuais (incluindo base, valorizados, desvalorizados, estáveis, sem dados, datas inconsistentes e nota), tabela de ranking com as mesmas 12 colunas e tabela de exclusões com as mesmas 6 colunas.
- Exportar sempre **todos** os resultados e exclusões filtrados, independentemente do Top 5 e do estado de expansão dos cartões. Exportação desabilitada em carregamento, erro ou filtro vazio.
- A lista recebe espaço reservado para a barra; rolar até o final deve deixar o último cartão/nota inteiramente visíveis, sem conteúdo encoberto.

### RF-11: Estados da Interface
- Manter e cobrir por testes: carregando (`ReportStateMessage.Loading`), erro com «Tentar novamente», coleção vazia (sem exemplares), filtro sem resultado com «Limpar filtros», erro de validação de filtro, ausência de dados financeiros/filtro que exclui todos, ocorrência de saídas e ausência de fotografia.
- Em «sem dados financeiros», informar que não há custo/avaliação suficientes para calcular valorização; nunca exibir valores financeiros inventados nem R$ 0,00 para ausente.
- Quando a base tiver exemplares mas todos fora do ranking, exibir a seção de exclusões e a explicação; não mostrar mensagem de coleção vazia.

### RF-12: Responsividade, Tema, Acessibilidade, Persistência e Desempenho
- Material Design 3 com tokens/componentes existentes; temas claro e escuro; sem cores hardcoded. Coral para ação/barra; cor de seleção do tema para chips selecionados.
- Smartphones e tablets, retrato e paisagem, densidades diferentes, larguras a partir de 360 dp e fonte ampliada até 200%: sem corte, sobreposição ou rolagem horizontal involuntária. Em telas largas, o corpo (Resumo, chips, ranking, exclusões e nota) mantém uma coluna de largura útil máxima de 720 dp centralizada, sem esticar cartões; cabeçalho e barra de exportação acompanham a largura da tela com o conteúdo interno alinhado a essa largura.
- Áreas de toque ≥ 48 dp, descrições semânticas de ícones/fotos/funil/badge/barras/chevron, hierarquia de títulos, contraste adequado e identificação textual de valores positivos e negativos; estado de filtros, expansão e seleção anunciados.
- Preservar as chaves atuais do `SavedStateHandle` (`report_valuations_*`) para ordem, filtros e textos; não gravar no `SavedStateHandle` estados de apresentação (sheet, seções, lista, cartões expandidos). No retorno da ficha, manter esses estados enquanto a tela permanecer na pilha de navegação.
- Usar `LazyColumn` com chaves estáveis, evitar cálculos/consultas em recomposição (derivados do relatório atual) e carregar imagens em miniatura. Não executar cálculo pesado na thread principal.
- A listagem e o cálculo continuam vindo do `ValuationReportCalculator` observando a população; nenhuma alteração de regra, consulta ou banco.

### RF-13: Preservação da Feature 025 e Escopo
- Não alterar `ValuationReportCalculator`, `ValuationItem` (exceto acrescentar campo de leitura `scale` preenchido de `ReportExemplar.scale`), `ReportMath`, `Acquisition.totalCost()`, consultas do `ReportDao`, filtros/regras de cálculo, ordenação, população, exclusões ou formato exportado.
- Adicionar somente `ValuationFilter.activeDimensionCount` (derivado de leitura, 0..8) para o badge, sem mudar `isActive`/validações.
- Não alterar schema, migrações, dependências, arquitetura, tema global, navegação, rota `settings/reports/valuations` ou outras telas/relatórios.
- `ValuationContent` continua testável com estado; manter as tags atuais (`LIST`, `EXPORT`, `order()`, `item()`, `filterOption()`, `filterHeader()`, `filterShowMore()`, `metric()`) e acrescentar as necessárias para funil, badge, sheet, «Concluir», «Ver todos», «Recolher», expandir/recolher e barra fixa.
- Atualizar a documentação pertinente depois da implementação (manual do usuário, ajuda contextual, documentação técnica e `docs/validacao.md`), sem documentar nada não implementado.

---

## 4. Critérios de Aceite

1. A tela segue a estrutura visual de Composição da coleção: cabeçalho com voltar, título, subtítulo «Valorização da coleção», funil com badge visível só quando há filtro ativo (1..8) e ajuda; sheet de filtros; cartões de resumo compactos; chips de ordenação; cartões de ranking; Top 5 visual; nota de origem; barra fixa de exportação.
2. Os 8 filtros atuais (incluindo período e faixa de valor) funcionam no sheet com seleção única, aplicação imediata, «Mostrar mais», «Limpar filtros», «Concluir» e validações preservadas; nenhum filtro novo é criado.
3. Os 6 indicadores atuais permanecem com os mesmos valores e somam os considerados; nenhum total financeiro novo é inventado; «modelos» e «exemplares» não são confundidos.
4. A ordenação preserva os dois critérios atuais, com desempate idêntico; um exemplar caro não é confundido com um exemplar muito valorizado.
5. Os cartões preservam foto/placeholder, posição, modelo, fabricante, série, escala, aquisição, valor atual, variações absoluta e percentual com sinal e texto, saída e abertura da ficha; expansão mostra só dados existentes.
6. A barra representa o percentual em relação à maior valorização positiva do ranking, com legenda/descrição acessível; negativos, estáveis e não calculáveis usam trilho neutro vazio com sinal e texto, sem aparecer como valorização positiva nem depender só de cor.
7. O Top 5 visual mostra no máximo 5 itens, com «Ver todos (N)»/«Recolher», sem limitar indicadores nem exportação; ao voltar da ficha, o estado visual e a rolagem são preservados.
8. Estados de carregamento, erro, base vazia, filtro vazio, exclusões e ausência de dados financeiros são preservados e testados.
9. Exportação em PDF, CSV e XLSX continua gerando resumo, tabela de ranking com 12 colunas e tabela de exclusões com 6 colunas, todos os itens, respeitando filtros e sem sobreposição da barra fixa.
10. Temas claro/escuro, smartphone/tablet, retrato/paisagem, fonte 200% e acessibilidade (TalkBack, alvos ≥ 48 dp, descrições semânticas) validados; em telas largas, ranking em uma coluna com largura útil máxima de 720 dp; nenhuma alteração em banco, tema global, navegação, dependências ou outras telas.
11. Testes existentes da 025 para RF05 continuam verdes; novos testes de domínio, UI e exportação cobrem a refatoração; resultados financeiros são idênticos antes e depois com os mesmos dados e filtros.

---

## 5. Análise Complementar

### 5.1. Implementação atual (RF05)

| Aspecto | Situação atual (`ValuationScreen.kt`/`ValuationViewModel.kt`) | Lacuna para o padrão 027–029 |
| --- | --- | --- |
| Cabeçalho | `SubscreenTopBar` com voltar, título até 2 linhas e ajuda; sem subtítulo, sem funil | Sem subtítulo, sem indicador de filtros ativos |
| Filtros | 8 dimensões inline em `LazyColumn` com seções recolhíveis e `ReportFilterBar` | Ocupam a primeira dobra; não usam `ModalBottomSheet` |
| Resumo | 6 `MetricCard` em 2 colunas (1 com fonte ≥ 1.3) | Grade desequilibrada e fora do padrão de 3 colunas |
| Ordem | 2 `FilterChip`s em `FlowChipGroup` | Corrigir para o padrão de chips com cor de seleção do tema/fade |
| Ranking | `ValuationRow` com foto, campos completos em texto vertical, sem posição/barra/expansão | Lista longa, sem leitura de relance; sem Top 5 |
| Exclusões | `ValuationExclusionRow` com motivo e datas | Preservar, ajustar ao cartão compacto |
| Nota de origem | `ReportOriginNote` no fim da lista | Preservar conteúdo |
| Exportação | `ReportExportBottomBar` como item do fim da `LazyColumn` | Barra rola com a lista; mover para rodapé fixo |
| Estados | `ReportStateMessage` | Preservar |
| Ajuda | `HelpTopBarAction` → capítulo 38 | Texto específico de valorização ausente no manual |

### 5.2. Referências visuais e componentes reutilizáveis

- **Composição da coleção (027)**: cabeçalho com subtítulo, funil + badge, sheet de filtros, resumo em `MetricCard`, cartões expansíveis com barra coral, Top 5 e barra fixa de exportação.
- **Gastos por período (026)**: padrão de `ModalBottomSheet`, seções recolhíveis, ajuda e barra inferior.
- **Miniaturas mais caras (028)** e **Duplicatas disponíveis (029)**: título com `fitTitle`/`titleMaxLines`, badge de filtros ativos, chips com `LocalSelectionColors` e `HorizontalScrollHintBox`, Top 5 visual, sheet de formatos de exportação, barra fixa testada em fonte 200%.
- Componentes: `SubscreenTopBar`, `HelpTopBarAction`, `ModalBottomSheet`, `FilterChip`, `HorizonalScrollHintBox`/`FlowChipGroup`, `MetricCard`, `ReportSectionTitle`, `ReportStateMessage`, `ReportOriginNote`, `ItemThumbnail`, `ReportExportBottomBar`, `rememberReportExportController`, `ExportTable`, `ReportExportSpec`, `CompositionOptionsBuilder`, `ValuationFilter`/`ValuationReport`/`ValuationItem`.
- Candidatos a reutilização sem alterar outras telas: estrutura de sheet de filtros (copiar o padrão local de 028/029); não extrair componente compartilhado sem necessidade comprovada.

### 5.3. Arquivos previstos (após aprovação)

| Arquivo | Alteração prevista |
| --- | --- |
| `app/src/main/java/br/com/diecastcollector/feature/reports/ValuationScreen.kt` | Refatoração visual completa (topo, sheet, resumo, chips, cartões expansíveis, Top 5, barra fixa, tags) |
| `app/src/main/java/br/com/diecastcollector/feature/reports/ValuationViewModel.kt` | Estado de apresentação (sheet, lista, cartões expandidos) e contagem de filtros ativos; chaves atuais inalteradas |
| `app/src/main/java/br/com/diecastcollector/feature/reports/ReportComponents.kt` (se o plano justificar) | Extração de helper de layout/barra sem mudar comportamento de outras telas |
| `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/ValuationReport.kt` | `ValuationFilter.activeDimensionCount` (0..8) e campo de leitura `scale` em `ValuationItem`; nenhuma regra alterada |
| `app/src/main/res/values/strings.xml` | Strings novas (subtítulo, funil/badge, sheet/concluir, top5/recolher, expandir/recolher, barra/legenda, ajuda) sem remover chaves atuais |
| `core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/ValuationReportTest.kt` (existente) e novo teste de contagem de filtros | Preservação das regras atuais + contagem 0..8 (badge visível só com filtro ativo) |
| `app/src/androidTest/java/br/com/diecastcollector/feature/reports/ValuationReportUiTest.kt` | Testes adaptados e novos (sheet, badge, Top 5, expansão, barra, barra fixa, estados, exportação) |
| `app/src/androidTest/java/br/com/diecastcollector/feature/reports/ReportBenchmarkTest.kt` | Ajuste de assinatura/chamada se necessário |
| `docs/manual/MANUAL_USUARIO_COMPLETO.md` | Capítulo 38: seção específica de Modelos mais valorizados (critérios, base, filtros, barra, exportação, limitações) |
| `docs/validacao.md` | Registo de testes, capturas e pendências após a implementação |

**Não alterar**: cálculos/filtros/consultas da 025, banco, dependências, tema global, navegação, outras telas e outros relatórios.

### 5.4. Estratégia de testes

**Domínio (JVM)**
- Preservar os testes atuais de `ValuationReportTest` (custo/avaliação, variação absoluta/percentual, custo zero, exclusões, datas inconsistentes, filtros, ordenação, desempate, população vazia, saídas).
- `ValuationFilter.activeDimensionCount`: vazio = 0; 6 dimensões = 6; período conta 1 com só `fromDate` ou só `toDate`; faixa conta 1 com só mínimo ou só máximo; todas = 8.
- Verificar que `scale` é apenas transportada para exibição sem alterar `absoluteDiffCents`/`percentTenths`/exclusões.

**UI (instrumentado)**
- Cabeçalho: título, subtítulo, funil e badge visível só quando ativo (1..8); badge atualiza ao filtrar/limpar; título sem «…» em 360 dp e fontes 1.0/1.3/2.0.
- Sheet: abre/fecha, 8 seções, «Mostrar mais», seleção única aplica imediatamente, «Limpar filtros» e «Concluir», seleções/textos preservados ao reabrir, mensagens de validação; «Concluir» com erro fecha mantendo o último filtro válido e guarda o texto para correção.
- Resumo: 6 indicadores presentes e corretos; 3 colunas com fonte normal, 1 coluna com fonte ≥ 1.3; sem valores monetários novos.
- Chips de ordem: 2 critérios, seleção visível no tema, troca recalcula o ranking.
- Cartões: foto/placeholder e descrição, posição, campos essenciais, sinais e textos de valorização/desvalorização/estável/não calculável, escala, saída; expandir/recolher mostra só dados existentes; toque no corpo abre a ficha.
- Barras: positivos proporcionais ao maior percentual positivo; negativos/estáveis/não calculáveis com trilho neutro vazio e texto; descrição acessível e legenda da base; sem positivos no ranking, legenda «Sem valorização positiva no ranking» e trilhos vazios.
- Top 5: com > 5 itens só 5 visíveis; «Ver todos (N)»/«Recolher»; filtro/ordem recolhe; exportação e indicadores usam todos; abrir a ficha e voltar preserva Top 5 aberto, cartões expandidos e rolagem.
- Exclusões: seção completa, motivos e datas; oculta quando não há exclusões.
- Barra fixa: botão ≥ 48 dp, fonte 200%, tablet/paisagem (ranking em 1 coluna com no máximo 720 dp de largura útil, centralizado), rolagem até o último cartão e nota sem sobreposição; sheet de formatos com PDF marcado; exportação desabilitada em loading/erro/vazio.
- Estados: loading, erro + tentar, coleção vazia, filtro vazio + limpar, sem dados financeiros, saídas.

**Exportação**
- PDF, CSV e XLSX com resumo, tabela de ranking (12 colunas), tabela de exclusões (6 colunas), todos os itens (além do Top 5), filtros aplicados; feedback só após gerar o arquivo.

**Regressão**
- Testes da 025 de RF05, `ReportBenchmarkTest`, demais telas de relatórios (027–029), ficha do exemplar (abertura e retorno preservando estado) e fluxos que dependem da população de relatórios.

### 5.5. Riscos e pendências

- **Terminologia**: o título fala em «modelos», mas a linha é um exemplar. O risco de confundir modelo/variante/exemplar é mitigado por rótulos e pela ajuda; `ValuationReportCalculator` não muda.
- **Novos campos de leitura**: `scale` em `ValuationItem` e `activeDimensionCount` em `ValuationFilter` são só apresentação; revisar que nenhum teste/exportação mude.
- **Barra**: base percentual relativa ao maior positivo precisa de legenda visível e descrição acessível para não ser lida como participação na coleção; casos ≤ 0 e não calculáveis exigem texto explícito.
- **Expansão do cartão**: o corpo do cartão já abre a ficha; o chevron precisa de área de toque separada e sem conflito de gesto.
- **Barra fixa**: reduz a altura útil; padding/insets e testes com fonte 200% e tablet garantem acesso ao último item e à nota de origem.
- **Top 5**: pode esconder itens ao abrir; «Ver todos (N)» e exportação completa mitigam; estado não persiste.
- **Ajuda**: o capítulo 38 é compartilhado por seis telas; acrescentar a seção de valorização sem alterar o texto das demais.
- **Escopo**: qualquer indicador financeiro agregado ou nova ordenação depende de aprovação e de novo cálculo; ficam fora desta refatoração.

---

## Assumptions

- A base visual principal é a composição (027); as telas 026, 028 e 029 definem padrões já aprovados para sheet, chips, Top 5, help e exportação.
- A tela mantém o mesmo destino (`settings/reports/valuations`), o mesmo ViewModel e o mesmo contrato testável de `ValuationContent`.
- A unidade do ranking continua sendo o exemplar; não haverá agregação por modelo/variante nesta refatoração.
- Os seis indicadores existentes são suficientes para o Resumo; não serão criados totais financeiros, percentual acumulado ou indicadores de «valorização média».
- O Top 5 é somente visual; exportação, indicadores, posições e ordenação usam todos os itens filtrados.
- Os filtros permanecem os 8 existentes; não serão criados filtros de modelo, ano, código ou situação do exemplar.
- A barra representa o percentual de valorização em relação à maior valorização positiva do ranking filtrado; não representa participação no valor da coleção.
- Nenhuma alteração de dependências, banco, tema global, navegação ou outras telas sem aprovação e justificativa.
