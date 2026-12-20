# Contrato de UI — Tela Financeiro (Spec 032)

**Data**: 2026-12-20 | **Spec**: [spec.md](../spec.md) | **Plano**: [plan.md](../plan.md)

Contrato de apresentação e interação. Não cria API externa nem altera contrato de dados. Nomes de tags são sugestão de implementação; o comportamento é obrigatório.

## 1. Estrutura

```text
Column(fillMaxSize, padding 16 dp laterais, topo 12 dp)
├── Cabeçalho: ícone AttachMoney + "Financeiro" (1 linha) + HelpTopBarAction
└── Coluna rolável (weight 1, imePadding, inset inferior, spacing 12 dp)
    ├── Seção "Resumo financeiro": grade adaptativa de 4 MetricCard + notas atuais
    ├── Seção "Vendas e trocas": 2 MetricCard + dica + lista 5/Ver todos
    ├── Seção "Gastos por grupo"
    │   ├── Chips Fabricante | Série | Coleção (HorizontalScrollHintBox)
    │   ├── Cartões do grupo selecionado (5 + Ver todos/Recolher)
    │   └── Estado vazio do grupo
    ├── Seção "Gastos por mês"
    │   ├── Chips Este mês | Mês passado | Últimos 3 meses (HorizontalScrollHintBox)
    │   ├── Cartão de período (ícone, PERÍODO, intervalo, seta)
    │   ├── Cartão total (Total no período, total, N meses)
    │   ├── Lista mensal única (5 + Ver todos/Recolher) ou vazio
    │   └── Botão "Ver relatório completo"
    └── (Diálogos: período e calendário)
```

Em telas largas o conteúdo fica em 1 coluna com largura útil máxima de 720 dp centralizada; topo e navegação seguem a largura da tela.

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Abrir a tela | Grupo `Fabricante` selecionado; resumo, histórico, grupos, período e mês exibidos; nenhum mês repetido. |
| Tocar chip Fabricante/Série/Coleção | Troca o agrupamento visível; recolhe a lista do grupo para 5 itens; atualiza percentual/barra e estado vazio do grupo. |
| "Ver todos (N)" / "Recolher" | Alterna entre 5 itens e todos, em grupo, histórico e mês, sem alterar cálculos. |
| Tocar "Este mês" / "Mês passado" / "Últimos 3 meses" | Aplica o preset (intervalo e lista), destaca o chip e recolhe a lista mensal se necessário. |
| Tocar cartão de período | Abre o diálogo com `DE`/`ATÉ`, valores atuais, máscara, calendário, `Limpar` e `Aplicar`. |
| "Aplicar" período personalizado | Aplica intervalo, fecha o diálogo, limpa a seleção de preset e recolhe teclado. |
| "Limpar" período | Limpa intervalo e seleção de preset; mantém o comportamento atual. |
| Tocar "Ver relatório completo" | Navega para Gastos por período (`Destination.ReportSpending`); a lista mensal continua na Financeiro. |
| Tocar item do histórico | Comportamento atual preservado (item informativo). |
| Abrir com período sem resultados | Estado vazio "Nenhum gasto no período" (distinto de base sem dados). |
| Abrir sem aquisições com valor | Estado vazio específico do grupo/mês. |

## 3. Regras de exibição

- **Espaçamentos**: 16 dp entre seções (2× o espaçamento interno); 8 dp entre título, chips, cartões e itens da mesma seção; 8 dp entre linhas e colunas da grade de cartões; 8 dp entre itens de lista; 12 dp de padding interno em todos os cartões Surface (grupo, histórico, período, total); 8 dp entre seções internas da grade do resumo e 2 dp entre linhas de notas.

- **Cartão de grupo**: nome (até 2 linhas, ellipsis), valor em R$, percentual com 1 casa decimal (`82,2%` ou `—`), barra com fração = percentual/100; sem barra se total ≤ 0. Descrição acessível com nome, valor e percentual.
- **Estado vazio**: ícone contextual + título curto + descrição em `onSurfaceVariant`; compacto, sem cartão alto.
- **Total do período**: `sumOf { it.cents }` da lista única; contagem = `byMonth.size`.
- **Cores**: nenhuma cor fixa nova; usar tokens do tema e `LocalSelectionColors`. Funcionar em claro e escuro.
- **Chips**: rolagem horizontal com indicação de opções adicionais (`HorizontalScrollHintBox`); não cortar texto na borda; alvo ≥ 48 dp.
- **Teclado**: campos de data não podem ficar sob o teclado; `Aplicar` fecha o teclado.
- **Inset inferior**: último item (incluindo "Ver relatório completo") alcançável sem cobrir pela navegação.

## 4. Acessibilidade e responsividade

- Títulos de seção com semântica de heading; chips com estado selecionado; botões com rótulo claro; barra/percentual sempre em texto, não só cor.
- Alvos ≥ 48 dp para chips, botões, cartão de período, itens de calendário e ações.
- Fonte até 200%: sem corte de valores ou nomes; resumo reorganiza colunas; diálogo rolável.
- 360 dp, tablet, retrato e paisagem: sem sobreposição; corpo com máximo 720 dp em telas largas.

## 5. Tags de teste (proposta)

**Prefixos novos**: `finance-group-<MANUFACTURER|SERIES|COLLECTION>`, `finance-group-card-<índice>`, `finance-month-<AAAA-MM>`, `finance-preset-<thisMonth|lastMonth|last3>`, `finance-period-card`, `finance-total-period`, `finance-see-all-<history|group|month>`, `finance-open-report`, `finance-empty-<group|month|filtered>`.

**Mantidas/conhecidas**: `report-spending-*` não mudam (outra tela). Testes existentes que dependem de textos como "Gastos por fabricante" devem ser atualizados para o novo seletor.
