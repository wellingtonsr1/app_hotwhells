# Especificação Técnica: Tela "Gastos por período" (UX Aprimorada)

**Feature Branch**: `026-gastos-por-periodo-ux`
**Data**: 2026-12-17
**Status**: Especificado

---

## 1. Visão Geral e Objetivo

Refatorar a tela **Gastos por período** (`SpendingScreen.kt` / `SpendingViewModel.kt`) em modo escuro (`#0b0b0c` / `#121214`) com cor de destaque unificada em coral (`#ff6b6b`), eliminando o excesso de rolagem vertical, corrigindo inconsistências de dados e pluralização, unificando categorias duplicadas e organizando a navegação por abas e modais.

---

## 2. Requisitos Funcionais (RF)

### RF-01: Cabeçalho e Ações Principais
- Manter seta de voltar à esquerda, título **"Gastos por período"**, botão de ajuda (`?`) e botão **"Filtrar"**.
- O botão de ajuda (`?`) deve abrir um modal explicando as regras de cálculo (aquisições incluídas, exclusão de vendas/trocas, tratamento de itens sem valor informado).
- O botão **"Filtrar"** deve exibir um *badge* numérico quando houver filtros ativos (`activeFilterCount > 0`).

### RF-02: Seletor de Período em Chips Horizontais
- Substituir a grade vertical de períodos por uma linha de chips horizontais roláveis:
  - `Últimos 7 dias`, `Últimos 30 dias`, `Últimos 90 dias`, `Últimos 12 meses`, `Ano atual`, `Ano anterior`, `Personalizado`.
- Destacar o chip selecionado exclusivamente com a cor coral (`#ff6b6b`), removendo o azul ciano usado anteriormente.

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
- Corrigir a concordância singular/plural em todos os contadores da tela e do rodapé:
  - `1 compra` (nunca `1 compras`), `N compras` para `N != 1`.
  - `1 saída` (nunca `1 saídas`), `N saídas` para `N != 1`.

### RF-06: Navegação por Abas, Barras e Detalhes
- Organizar os rankings em três abas: **Por mês**, **Por fabricante** e **Por série**.
- Limitar inicialmente cada lista ao **Top 5**, com botão **"Ver todas"** / **"Recolher"** para expandir ou recolher a lista completa.
- Incluir alternância de escala das barras (**Proporcional** vs. **Legível**) para facilitar a leitura de valores baixos frente ao maior item da lista.
- Permitir toque em cada linha do ranking para exibir informações complementares (como *ticket médio* e participação percentual).

### RF-07: Critérios da Base e Exportação
- Manter o rodapé transparente sobre a base considerada (aquisições, quantidade considerada, saídas, exclusão de vendas e trocas).
- Manter a seção de **Exportação** com seletores de formato (`PDF`, `CSV`, `XLSX`) e botão **Exportar relatório** com feedback visual de confirmação ao concluir.

---

## 3. Critérios de Aceite

1. O usuário alterna entre períodos via chips horizontais roláveis com destaque em coral (`#ff6b6b`).
2. O usuário abre e aplica/limpa filtros via *bottom sheet* sem ocupar espaço vertical permanente na tela.
3. O usuário navega entre as abas **Por mês**, **Por fabricante** e **Por série**, alterna escala (**Proporcional** / **Legível**), expande/recolhe além do Top 5 e toca em itens para ver detalhes.
4. Nenhum contador exibe `1 compras` ou `1 saídas`.
5. Categorias equivalentes (ex.: `"Hot Wheels"` / `"hotwheels"`, `"HW Race Day"` / `"Race Day"`) aparecem unificadas nos rankings.
6. Os totais do resumo batem exatamente com os valores detalhados nas listas e com a base de cálculo informada no rodapé.
7. A exportação (`PDF`, `CSV`, `XLSX`) exibe feedback visual de confirmação ao concluir.
