# Contrato de UI — Tela «Gastos por período» (026)

**Feature**: 026-gastos-por-periodo-ux | **Data**: 2026-12-17
Contrato interno de UI (Compose). Complementa `specs/025-relatorios-avancados/contracts/reports-ui.md` (RF03), que continua válido.

## 1. Estrutura da tela

1. **Topo**: seta voltar (`report_back`), título «Gastos por período» (até 2 linhas), **ícone de filtro** com badge `activeFilterCount` (visível só se > 0), botão de ajuda (`HelpTopBarAction`).
2. **Botão «Período»** (alterado em 2026-12-18): botão de largura total (`SpendingTags.PERIOD_BUTTON`, alvo ≥ 48 dp) com ícone de calendário, rótulo «Período» e intervalo ativo. Abre `ModalBottomSheet` (`PERIOD_SHEET`) só com `De`/`Até` (`CUSTOM_FROM`, `CUSTOM_TO`, preenchidos com o intervalo ativo, máscara `dd/mm/aaaa` e ícone de calendário com `DatePickerDialog` igual ao da tela Financeiro), botão coral «Aplicar» (`PERIOD_APPLY`) e fechar (`PERIOD_CLOSE`). Erro de validação aparece no sheet e mantém o período anterior.
3. **Resumo**: título «Resumo» com a pílula «N sem valor informado» à direita; cartões compactos — «Total gasto» (valor em destaque acima do rótulo), «Compras» e «Sem valor informado» (lado a lado; 1 coluna com fonte grande). Tags: `SpendingTags.metric("total"|"purchases"|"without")`.
4. **Comparação** (se `report.comparison != null`): cartão com duas colunas («Período anterior» e «Diferença»), variação percentual e pílula de aviso informativa (âmbar do tema + ícone, nunca `colorScheme.error`) com «Sem base de comparação (primeiro período registrado)» quando não há base.
5. **Abas**: controle segmentado com «Por mês», «Por fabricante» e «Por série» (seleção em coral). Abaixo, na mesma linha, nota discreta «Nomes normalizados (ex: Hot Wheels)» à esquerda e seletor «Proporcional» | «Legível» à direita. A aba ativa mostra:
   - seletor de escala «Proporcional» | «Legível» com indicação do modo ativo;
   - Top 5 cartões compactos (nome, valor total, N compras, participação %, barra, indicador de detalhes, selo «unificado» quando `group.normalized`);
   - ação «Ver todos (N)» / «Recolher» quando há mais de 5 itens;
   - toque no cartão expande detalhes (ticket médio, participação) e a ação «Ver aquisições» abre o drill-down (`onOpenGroup`).
6. **Drill-down** (quando `drillDownKind/key` != null): cabeçalho do grupo, «Voltar aos grupos», lista de aquisições (todos os campos atuais: código, modelo, fabricante, série, data, preço, frete, desconto, total, saída) tocáveis para abrir a ficha.
7. **Sem valor informado**: cabeçalho com contagem e alternar lista; itens tocáveis.
8. **Base de cálculo**: bloco `OriginSection` compacto em contêiner contornado, com período ativo, base (consideradas, saídas, filtros), vendas/trocas fora do gasto. Todas as informações continuam presentes.
9. **Exportação fixa no rodapé**: barra persistente com «Exportar formato» à esquerda, chips PDF/CSV/XLSX à direita (selecionado em coral) e botão coral «Exportar relatório» de largura total abaixo. Feedback de sucesso/falha só depois de gerar o arquivo, mostrado acima da barra sem cobrir resultados. A barra respeita `navigationBars` + `safeDrawing`; o conteúdo reserva espaço no fim para nunca ficar coberto.

## 2. Comportamento

| Ação | Resultado |
|---|---|
| Tocar «Período» | Abre o sheet preenchido com o intervalo ativo (`De`/`Até`). |
| Tocar «Aplicar» | Valida as datas; aplica o intervalo, fecha o sheet, limpa drill-down e mantém filtros. |
| Tocar ícone de filtro | Abre `ModalBottomSheet` com todos os filtros e «Limpar filtros». Badge reflete filtros ativos. |
| Trocar aba | Troca a lista exibida; mantém Top 5 se a aba não estava expandida. |
| Tocar «Ver todos (N)» | Mostra todos os itens da aba; texto vira «Recolher». |
| Tocar escala | Alterna `PROPORTIONAL`/`READABLE`; valores textuais e percentuais não mudam. |
| Tocar cartão | Expande/recolhe detalhes; «Ver aquisições» abre drill-down. |
| Exportar | Gera arquivo com todos os registros do relatório; só então mostra sucesso. Falha mostra mensagem de erro. |
| Sem base de comparação | Cartão neutro com «Sem base de comparação (primeiro período registrado)». |

## 3. Tags de teste

Existentes mantidas: `report-spending-list`, `report-spending-export`, `report-spending-custom-from/to`, `report-spending-drilldown-back`, `report-spending-without-toggle`, `report-spending-group-<KIND>-<key>`, `report-spending-acquisition-<id>`, `report-spending-without-<id>`, `report-spending-metric-<key>`, filtros. Removida: `report-spending-period-<PRESET>` (chips substituídos pelo botão). Novas: `period-button`, `period-sheet`, `period-close`, `period-apply`.

Novas propostas (prefixo `report-spending-`): `filters-button`, `filters-badge`, `filters-sheet`, `tab-<MONTH|MANUFACTURER|SERIES>`, `scale-proportional`, `scale-legible`, `see-all-<KIND>`, `card-<KIND>-<key>`, `detail-<KIND>-<key>`, `comparison-card`, `export-bar`, `export-feedback`.

## 4. Acessibilidade e responsividade

- Alvos de toque ≥ 48 dp (IV.5), rótulos semânticos e `heading()` nos títulos (IV.6).
- Fonte do sistema ≥ 1.3: resumo em 1 coluna; cartões crescem em altura, sem corte.
- Compacto (360 dp) e média/expandida (≥ 600 dp) suportados; sem sobreposição da barra de exportação em nenhuma classe.
- Temas claro e escuro via `MaterialTheme.colorScheme` (sem cores fixas na tela).
