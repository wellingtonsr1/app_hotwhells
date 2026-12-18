# Especificação Técnica: Tela "Gastos por período" (UX Aprimorada)

**Feature Branch**: `026-gastos-por-periodo-ux`
**Data**: 2026-12-17
**Status**: Especificado

---

## 1. Visão Geral e Objetivo

Refatorar a tela **Gastos por período** (`SpendingScreen.kt` / `SpendingViewModel.kt`) em modo escuro (`#0b0b0c` / `#121214`) com cor de destaque unificada em coral (`#ff6b6b`), eliminando o excesso de rolagem vertical, corrigindo inconsistências de dados e pluralização, unificando categorias duplicadas e organizando a navegação por abas e modais.

---

## Clarifications

### Session 2026-12-17

- Q: A nova diretriz (item 4.5) proíbe "fusões automáticas" de fabricantes e séries, mas o RF-05 não especifica se a unificação vale só para exibição. Como resolver o conflito? → A: Só exibição — a unificação ocorre apenas nos rankings, sem alterar dados persistidos; a origem plural (vários nomes) aparece de forma discreta. O item 4.5 é ajustado para refletir isso.
- Q: Qual posicionamento adotar para a área de exportação? → A: Barra fixa no rodapé com seletor de formato e botão Exportar, respeitando áreas seguras e barra de navegação; o conteúdo rola até o fim com espaço reservado (sem sobreposição).
- Q: Qual modo de escala das barras inicia selecionado? → A: Proporcional (sem persistir a escolha entre aberturas).
- Q: O botão de ajuda da tela deve abrir um modal ou manter a ajuda contextual existente? → A: Manter a ajuda contextual existente (`HelpTopBarAction`); não criar modal novo. O botão de filtros é um ícone de funil.
- Q: Qual texto usar no botão de expandir/recolher o ranking? → A: «Ver todos (N)» e «Recolher».

### Session 2026-12-18

- Q: O seletor de período mantém os 7 chips ou passa a um só controlo? → A: Opção B aprovada: um botão «Período» no topo que mostra o intervalo ativo e abre um `ModalBottomSheet` só com «De» e «Até» e «Aplicar». Os atalhos pré-definidos deixam de aparecer na tela; o domínio (`SpendingPeriodPreset`) e o padrão de 30 dias na primeira abertura são preservados.

---

## 2. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- Manter seta de voltar à esquerda, título **"Gastos por período"**, botão de ajuda (`?`) e ícone de filtro (funil).
- O botão de ajuda (`?`) mantém a ajuda contextual já existente (`HelpTopBarAction`), que abre a ajuda do relatório com as regras de cálculo (aquisições incluídas, exclusão de vendas/trocas, tratamento de itens sem valor informado). Não criar modal novo nesta refatoração. (ver Clarifications)
- O botão de filtros (ícone de funil) exibe um *badge* numérico quando houver filtros ativos (`activeFilterCount > 0`). (ver Clarifications)

### RF-02: Botão «Período» com Sheet «De»/«Até» (alterado em 2026-12-18; ver Clarifications)
- Substituir a linha de chips por um botão «Período» de largura total, com ícone de calendário, o rótulo «Período» e o intervalo ativo em destaque (ex.: `14/02/2026 a 15/03/2026`).
- Tocar no botão abre um `ModalBottomSheet` «Período» com dois campos, `De (dd/mm/aaaa)` e `Até (dd/mm/aaaa)`, preenchidos com o intervalo ativo, e o botão coral «Aplicar».
- «Aplicar» valida as datas (campos obrigatórios, formato válido e `De` não posterior a `Até`); em erro mostra a mensagem no sheet e mantém o período anterior. Em sucesso, aplica o intervalo, fecha o sheet e limpa o drill-down; os filtros são mantidos.
- Na primeira abertura, o período é «Últimos 30 dias» (intervalo resolvido a partir de hoje).

### RF-03: Resumo e Comparação com o Período Anterior
- Exibir dois cartões principais lado a lado:
  - **Total gasto** (formatado em BRL, ex.: `R$ 4.646,28`).
  - **Compras** (quantidade total, ex.: `228`), acompanhado de indicador neutro para itens sem valor informado (ex.: `0 sem valor informado`).
- No bloco **Comparação com o período anterior**:
  - Quando não houver base histórica para variação percentual (`sem base de comparação`), exibir em tom informativo/neutro (em vez de vermelho de alerta), com breve explicação de que se trata do primeiro ciclo ou período sem histórico anterior.

### RF-04: Filtros em Bottom Sheet / Modal
- Mover os filtros (`Fabricante`, `Série`, `Escala`, `Variante`, `Localização`, `Condição`, `Faixa de valor da base (R$)`) e a ação **"Limpar filtros"** para um *ModalBottomSheet* acionado pelo botão **Filtrar**.
- Garantir contraste adequado no estado desativado de **"Limpar filtros"**.

### RF-05: Normalização de Dados e Concordância (Singular/Plural)
- Normalizar e agrupar fabricantes e séries equivalentes ou com diferença de caixa/prefixo na agregação:
  - Fabricantes: unificar variações como `"Hot Wheels"` e `"hotwheels"` sob uma forma canônica.
  - Séries: revisar e unificar variações como `"HW Race Day"` / `"Race Day"`, `"HW Celebration Racers"` / `"Celebration Racers"` e `"HW Screem Time"` / `"Screem Time"`.
  - A unificação vale **somente para exibição** nos rankings (agrupamento em memória). Nenhum nome cadastrado é gravado, renomeado ou alterado no banco. O nome canônico exibido no cartão é escolhido apenas para apresentação, com marca discreta de grupo normalizado; os nomes originais de cada item continuam visíveis nos detalhes. (ver Clarifications)
- Corrigir a concordância singular/plural em todos os contadores da tela e do rodapé:
  - `1 compra` (nunca `1 compras`), `N compras` para `N != 1`.
  - `1 saída` (nunca `1 saídas`), `N saídas` para `N != 1`.

### RF-06: Navegação por Abas, Barras e Detalhes
- Organizar os rankings em três abas: **Por mês**, **Por fabricante** e **Por série**.
- Limitar inicialmente cada lista ao **Top 5**, com botão **"Ver todos (N)"** / **"Recolher"** para expandir ou recolher a lista completa. (ver Clarifications)
- Incluir alternância de escala das barras (**Proporcional** vs. **Legível**) para facilitar a leitura de valores baixos frente ao maior item da lista. O modo inicial é **Proporcional** e a escolha não é persistida entre aberturas da tela. (ver Clarifications)
- Permitir toque em cada linha do ranking para exibir informações complementares (como *ticket médio* e participação percentual).

### RF-07: Critérios da Base e Exportação
- Manter o rodapé transparente sobre a base considerada (aquisições, quantidade considerada, saídas, exclusão de vendas e trocas).
- Manter a seção de **Exportação** com seletores de formato (`PDF`, `CSV`, `XLSX`) e botão **Exportar relatório** com feedback visual de confirmação ao concluir.
- A exportação fica em **barra fixa no rodapé**, conforme a diretriz 4.3.12: o conteúdo rola até o fim com espaço reservado equivalente à altura da barra, a barra respeita as áreas seguras e a barra de navegação do Android e nunca cobre os resultados. (ver Clarifications)

---

## 3. Critérios de Aceite

1. O usuário escolhe o período pelo botão «Período» e pelo sheet com «De» e «Até» (botão «Aplicar» em coral `#ff6b6b`).
2. O usuário abre e aplica/limpa filtros via *bottom sheet* sem ocupar espaço vertical permanente na tela.
3. O usuário navega entre as abas **Por mês**, **Por fabricante** e **Por série**, alterna escala (**Proporcional** / **Legível**), expande/recolhe além do Top 5 e toca em itens para ver detalhes.
4. Nenhum contador exibe `1 compras` ou `1 saídas`.
5. Categorias equivalentes (ex.: `"Hot Wheels"` / `"hotwheels"`, `"HW Race Day"` / `"Race Day"`) aparecem unificadas nos rankings.
6. Os totais do resumo batem exatamente com os valores detalhados nas listas e com a base de cálculo informada no rodapé.
7. A exportação (`PDF`, `CSV`, `XLSX`) exibe feedback visual de confirmação ao concluir.

---

## 4. DIRETRIZ COMPLEMENTAR — REFATORAÇÃO UX/UI DA TELA GASTOS POR PERÍODO

### 4.1. Referência visual e objetivo

Utilizar as duas imagens de referência fornecidas como orientação para a reorganização visual da tela **Gastos por período**.

O objetivo é aproximar a interface do modelo apresentado nas imagens, melhorando a hierarquia visual, a organização dos componentes, o aproveitamento do espaço vertical e a facilidade de utilização em dispositivos móveis.

A implementação deverá preservar a identidade visual do Diecast Collector, utilizando Material Design 3, suporte aos temas claro e escuro e a cor coral como destaque.

As imagens são referências de organização e aparência, não uma autorização para reproduzir rigidamente dimensões ou eliminar funcionalidades existentes.

**Nota sobre as imagens de referência:** As imagens anexadas são referências visuais para a refatoração da tela Gastos por período. Utilize-as para orientar a organização dos componentes, hierarquia visual, espaçamentos, cartões, abas, rankings e exportação. Não as interprete como representação completa das funcionalidades existentes. Consulte a implementação da feature 025 e preserve integralmente todos os seus recursos, mesmo aqueles que não aparecem nas imagens.

### 4.2. REGRA FUNDAMENTAL — PRESERVAR INTEGRALMENTE A FEATURE 025

**Nenhuma funcionalidade, recurso, informação, regra de negócio, filtro, cálculo, agrupamento ou capacidade implementada na feature `025-relatorios-avancados` poderá ser removida, simplificada ou descontinuada em razão desta refatoração.**

A feature `026-gastos-por-periodo-ux` deverá atuar exclusivamente na reorganização, melhoria e adaptação da experiência do usuário.

Antes de implementar:

1. Examinar a branch e a implementação da feature `025-relatorios-avancados`.
2. Identificar todas as funcionalidades existentes na tela Gastos por período.
3. Mapear componentes, filtros, agrupamentos, cálculos, indicadores, gráficos, detalhes, exportações e interações.
4. Registrar quais recursos serão apenas reorganizados visualmente.
5. Identificar eventuais recursos que não aparecem nas imagens de referência, mas já existem na implementação anterior.

Todos esses recursos deverão continuar disponíveis após a refatoração.

**A ausência de um recurso nas imagens de referência não significa que ele possa ser removido.**

Se alguma funcionalidade existente não se encaixar diretamente na nova organização visual, deverá ser reposicionada, incorporada a uma seção expansível, modal, aba ou área de detalhes, mantendo sua disponibilidade e seu comportamento.

Não substituir funcionalidades existentes por versões simplificadas.

### 4.3. Organização visual desejada

#### 4.3.1. Cabeçalho

Seguir a referência visual:

- Seta de voltar à esquerda.
- Título Gastos por período.
- Botão de filtros representado por ícone.
- Botão de ajuda.

O botão de filtros deverá apresentar indicador numérico quando houver filtros ativos.

Preservar todas as funcionalidades atuais de navegação e ajuda.

#### 4.3.2. Seletor de período

Decisão de 2026-12-18 (ver Clarifications): um botão «Período» com o intervalo ativo abre um `ModalBottomSheet` só com «De» e «Até».

- O botão ocupa a largura disponível, tem alvo ≥ 48 dp, ícone de calendário, rótulo «Período» e o intervalo ativo.
- O sheet tem título «Período», os campos `De (dd/mm/aaaa)` e `Até (dd/mm/aaaa)` preenchidos com o intervalo ativo e o botão «Aplicar» em coral.
- Validação: campos obrigatórios, formato `dd/mm/aaaa` e `De <= Até`; erro no sheet mantém o período anterior.
- Aplicar fecha o sheet, atualiza o relatório e limpa o drill-down; os filtros são mantidos.
- O padrão da primeira abertura continua «Últimos 30 dias».

#### 4.3.3. Resumo

Organizar os indicadores em cartões compactos, preferencialmente lado a lado:

- Total gasto.
- Quantidade de compras.

Manter também o indicador de itens sem valor informado.

Não eliminar outros indicadores já existentes na feature 025. Caso existam informações adicionais, deverão ser preservadas em posição adequada na hierarquia da tela.

#### 4.3.4. Comparação com o período anterior

Apresentar um cartão próprio para a comparação, conforme a referência.

Preservar:

- Período anterior.
- Valor anterior.
- Diferença financeira.
- Variação percentual, quando disponível.
- Indicação de ausência de base comparativa.

Quando não existir histórico suficiente, utilizar apresentação informativa e neutra (no sentido de não erro): pílula com ícone e cor informativa do tema (âmbar), sem `colorScheme.error` e sem indicar variação zero indevidamente.

#### 4.3.5. Rankings em abas

Organizar os rankings nas abas:

- Por mês.
- Por fabricante.
- Por série.

A navegação deverá manter o conteúdo correspondente a cada agrupamento.

Preservar todos os critérios de agrupamento, ordenação, cálculos e informações já existentes.

Caso a implementação anterior ofereça outros agrupamentos ou detalhamentos, eles também deverão continuar acessíveis, sem serem eliminados.

#### 4.3.6. Escala das barras

Apresentar o seletor:

- Proporcional.
- Legível.

Manter a indicação do modo selecionado.

O modo proporcional deverá representar fielmente as diferenças entre os valores.

O modo legível poderá ajustar a representação visual para facilitar a leitura de valores menores, sem modificar os valores financeiros ou percentuais reais.

#### 4.3.7. Cartões dos rankings

Utilizar cartões compactos, seguindo a referência visual.

Cada item poderá apresentar:

- Nome do fabricante, série ou período.
- Valor total gasto.
- Quantidade de compras.
- Participação percentual.
- Barra de representação.
- Indicador de detalhes expansíveis, quando aplicável.

Preservar os demais dados e informações complementares existentes.

A identificação de nomes normalizados poderá ser apresentada discretamente, sem substituir ou modificar indevidamente os nomes originais cadastrados.

#### 4.3.8. Expansão dos resultados

Apresentar inicialmente o Top 5 apenas quando a lista tiver mais de 5 itens, com a ação:

- Ver todos (N).
- Recolher.

Essa organização deverá ser apenas uma forma de controlar a quantidade de informações inicialmente visíveis.

**Não limitar a quantidade de registros processados, exibidos na exportação ou disponíveis ao usuário.**

Ao selecionar Ver todos, todos os registros correspondentes deverão continuar disponíveis.

Preservar os detalhes individuais, informações complementares e interações existentes.

#### 4.3.9. Detalhamento dos itens

Manter a possibilidade de abrir detalhes de cada item do ranking.

Preservar todas as informações já disponíveis na feature 025 e acrescentar as informações complementares previstas na SPEC 026, como ticket médio e participação percentual, quando os dados permitirem.

Não remover informações existentes apenas para reduzir o tamanho dos cartões.

#### 4.3.10. Base de cálculo

Manter uma área informativa sobre a base utilizada nos cálculos, próxima ao final da área de resultados, conforme a referência visual.

Preservar todas as informações existentes sobre:

- Aquisições consideradas.
- Quantidade de compras consideradas.
- Saídas.
- Vendas.
- Trocas.
- Critérios de inclusão e exclusão.
- Filtros ativos.
- Demais condições que influenciem os resultados.

A apresentação poderá ser compacta, mas deverá continuar transparente e compreensível.

#### 4.3.11. Exportação

Organizar a área de exportação próxima à parte inferior da tela, seguindo a referência visual.

Preservar:

- PDF.
- CSV.
- XLSX.
- Seleção de formato.
- Botão Exportar relatório.
- Feedback de sucesso ou falha.

Manter todas as opções, configurações e capacidades de exportação já existentes na feature 025, mesmo que não estejam representadas nas imagens.

A exportação deverá considerar todos os registros correspondentes aos filtros e critérios aplicados, não somente os cinco primeiros itens apresentados na tela.

O feedback de sucesso somente deverá ser apresentado após a geração efetiva do arquivo.

#### 4.3.12. Posicionamento da exportação

Avaliar a utilização de uma área inferior fixa ou persistente para as ações de exportação, conforme a referência. **Decisão (ver Clarifications): adotar barra fixa no rodapé.**

Se adotada:

- Não encobrir os resultados.
- Considerar as barras de navegação do Android.
- Respeitar as áreas seguras do dispositivo.
- Garantir que o conteúdo possa ser rolado até o final.
- Evitar sobreposição de componentes.
- Manter acessibilidade e responsividade.

### 4.4. Funcionalidades que devem permanecer disponíveis

A IA deverá elaborar uma matriz comparativa entre a implementação anterior e a nova implementação.

A matriz deverá conter:

| Funcionalidade anterior | Situação após refatoração |
|---|---|
| Filtros existentes | Preservados e reorganizados |
| Períodos disponíveis | Preservados |
| Agrupamentos | Preservados |
| Indicadores financeiros | Preservados |
| Comparação de períodos | Preservada |
| Rankings | Preservados |
| Barras e percentuais | Preservados |
| Detalhes dos registros | Preservados |
| Critérios da base | Preservados |
| Exportação | Preservada |
| Ajuda contextual | Preservada |
| Demais recursos identificados na feature 025 | Preservados |

A matriz deverá ser preenchida com os recursos reais encontrados no código, e não somente com os exemplos desta tabela.

Nenhum item poderá ser classificado como removido ou descontinuado sem autorização expressa.

### 4.5. Restrições técnicas

- Não modificar regras financeiras para facilitar a reorganização visual.
- Não alterar os critérios de cálculo.
- Não excluir filtros.
- Não eliminar agrupamentos.
- Não remover campos ou informações dos relatórios.
- Não limitar a exportação ao Top 5.
- Não realizar fusões automáticas de fabricantes ou séries **nos dados persistidos**. A unificação de nomes equivalentes é permitida apenas como agrupamento de exibição nos rankings, sem gravar alterações (ver Clarifications).
- Não alterar dados persistidos sem aprovação.
- Não duplicar componentes ou serviços já existentes sem necessidade.
- Não modificar funcionalidades de outras telas.
- Não alterar globalmente o tema do aplicativo.
- Não atualizar dependências ou versões sem justificativa e aprovação.

Priorizar a reutilização dos componentes existentes e a menor quantidade possível de mudanças estruturais.

### 4.6. Critérios de aceite adicionais

1. A nova interface apresenta organização visual semelhante às imagens de referência.
2. Todas as funcionalidades da feature 025 continuam disponíveis.
3. Nenhum filtro, agrupamento, indicador ou capacidade de exportação foi removido.
4. O Top 5 é apenas uma apresentação inicial, sem limitar os dados completos.
5. Todos os detalhes anteriores continuam acessíveis.
6. Os cálculos financeiros permanecem consistentes.
7. A exportação contém todos os registros correspondentes à consulta.
8. Os temas claro e escuro continuam funcionando.
9. A tela permanece responsiva em smartphones e tablets.
10. A navegação e a rolagem não apresentam sobreposição.
11. Os testes existentes continuam aprovados.
12. Os novos testes de interface e interação são aprovados.

### 4.7. Entrega obrigatória

Antes de implementar, apresentar:

- Inventário das funcionalidades existentes na feature 025.
- Mapeamento de como cada funcionalidade será preservada na nova interface.
- Componentes que serão reutilizados.
- Componentes que precisarão ser reorganizados ou criados.
- Arquivos que serão modificados.
- Riscos identificados.

Após a implementação, apresentar:

- Matriz de preservação das funcionalidades.
- Resumo das alterações.
- Testes realizados.
- Evidências da validação visual.
- Problemas pendentes.

**DIRETRIZ FINAL: A feature 026 deverá melhorar a experiência visual e a organização da tela Gastos por período sem retirar, reduzir ou descaracterizar qualquer funcionalidade existente na feature 025. A mudança é de apresentação e experiência de uso, não de redução de escopo funcional.**
