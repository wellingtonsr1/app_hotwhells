# Contrato de interface — Hub e relatórios analíticos

**Feature**: 025-relatorios-avancados | **Data**: 2026-12-16

Contrato interno de UI/navegação (sem API externa). Serve a testes de UI e à implementação. Complementa [spec.md](../spec.md), [data-model.md](../data-model.md) e [tasks.md](../tasks.md).

## Destinos

| Destino | Rota | Entrada | Saída |
|---|---|---|---|
| `settings/reports` (hub) | atual | Ajustes → Relatórios | voltar → Ajustes |
| `settings/reports/composition` (RF01) | nova | cartão «Coleção por fabricante, série e escala» | voltar → hub |
| `settings/reports/priciest` (RF02) | nova | cartão «Miniaturas mais caras» | voltar → hub |
| `settings/reports/spending` (RF03) | nova | cartão «Gastos por período» | voltar → hub |
| `settings/reports/duplicates` (RF04) | nova | cartão «Duplicatas disponíveis» | voltar → hub |
| `settings/reports/valuations` (RF05) | nova | cartão «Modelos mais valorizados» | voltar → hub |
| `settings/reports/completion` (RF06) | nova | cartão «Coleção completa versus incompleta» | voltar → hub |

Regra: nenhuma rota, destino ou aba existente muda; as cinco abas principais ficam iguais (FR-6001). Drill-down de exemplar abre `ExemplarDetail`; drill-down de coleção abre `CollectionDetail`; voltar preserva o estado do relatório (FR-6008, FR-6205).

## Padrão comum das telas

**Cabeçalho (`SubscreenTopBar`)**
- Voltar (seta e voltar do sistema → hub).
- Título do relatório.
- Ajuda `?` (`HelpTopBarAction`).

**Corpo**
- `FormColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = spacedBy(12.dp))`.
- Ordem: filtros e «Limpar filtros» → indicadores → visualização/ranking → listas/detalhes → nota de origem → exportação.
- Cartões com `padding(16.dp)`; métricas `Arrangement.spacedBy(12.dp)`.
- Sem filtro «Categoria» nem filtro «Situação do exemplar» (FR-6167, PD-03); a população inclui todos os status, com saídas identificadas (PD-01).
- Texto de origem: exemplares considerados, filtros ativos (ou «nenhum filtro»), período quando existir, exclusões e limitações (FR-6007).

**Estados (FR-6006)**
- Carregando: indicador + texto.
- Vazio (sem acervo/dados): texto explicativo; sem 0% nem gráfico falso.
- Vazio por filtro: «Nenhum resultado para os filtros» + «Limpar filtros»; exportação desabilitada.
- Erro: causa acionável + «Tentar novamente».

**Filtros (FR-6160–FR-6168)**
- `FlowChipGroup`; seleção única por dimensão (exceto faixa mínimo/máximo); combinação por E; estado local por relatório (PD-07); preservar em rotação/recriação e no retorno do detalhe.
- No RF01 e no RF02, cada dimensão fica em uma seção recolhível (inicialmente recolhida) com cabeçalho de toque ≥ 48 dp, rótulo da opção ativa e contagem «1 selecionado»; recolher/expandir preserva a seleção. Listas com mais de 20 opções mostram 20 chips e «Mostrar mais/Mostrar menos», mantendo visível a opção selecionada. «Limpar filtros» fica visível na área de filtros e desabilitado sem filtro ativo. No RF02, período e faixa de valor também são recolhíveis.
- Valores inválidos: mensagem, mantém o último estado válido.
- «Limpar filtros» restaura os padrões do relatório.

**Exportação (FR-6280–FR-6288)**
- Barra compacta: botão «Exportar relatório» com ícone de documento (RF01–RF03 em barra inferior fixa; RF04–RF06 no fim da lista). Ao tocar, abre `ModalBottomSheet` com os formatos PDF/CSV/XLSX, descrição, rádio de seleção e «Continuar exportação»; o resultado/erro aparece junto ao botão.
- Desabilitada sem dados; nome via `ReportWriters.fileName`; geração fora da thread principal.
- Conteúdo: título, data/hora, período, filtros, resumo, tabelas, unidades, ressalvas.

## Hub (`ReportsScreen`)

1. Título «Relatórios» e texto explicativo curto.
2. Seção «Relatórios analíticos»: seis cartões/linhas clicáveis com título, descrição de uma linha e ícone, na ordem RF01–RF06.
3. Seção «Inventário»: fluxo atual de exportação (PDF/CSV/XLSX + botão + cartão de resultado/erro), preservado sem regressão (FR-6002, FR-6202).
4. Ajuda `?` no hub (FR-6206).

## RF01 — Coleção por fabricante, série e escala

- **Filtros**: fabricante, série (inclui «Sem série»), escala, variante, localização (com sublocalizações), condição. Sem período, faixa de valores.
- **Seletor de agrupamento**: fabricante; série; escala; fabricante e série; fabricante e escala; série e escala (FR-6020).
- **Indicadores**: total de modelos, total de exemplares, nº de grupos.
- **Visualização/lista**: um bloco único «Por grupo» (sem gráfico repetido): linhas com barra, rótulo do grupo, «Modelos» (distintos), «Exemplares» e percentual (1 casa; «Sem dados» se total zero), com alternância de escala Proporcional/Legível; cartão de grupo com seta expande/recolhe os detalhes no próprio cartão (mesmo padrão de toque do RF03) e «Ver exemplares» abre o drill-down e Top 5 + «Ver todos» — FR-6021–FR-6024. Ordenação: exemplares desc, modelos desc, rótulo asc.
- **Drill-down**: tocar num grupo lista exemplares (código, modelo, variante, condição, localização); linha abre a ficha (FR-6025).
- Sem valores monetários (FR-6028).

## RF02 — Miniaturas mais caras

- **Filtros**: fabricante, série, escala, variante, localização, condição, período (pela data de referência da base), faixa de valores (valor da base).
- **Base**: «Valor estimado» (padrão, PD-09) ou «Valor pago»; sempre visível; alternar ordem maior→menor (padrão) e menor→maior (FR-6040, FR-6042).
- **Linha**: foto/placeholder, modelo, fabricante, série ou «Sem série», variante, código interno, valor da base, data de referência, «Pago», «Estimado», «Diferença» (só com ambos), fonte quando existir (FR-6041, FR-6046, FR-6049). Tocar abre a ficha.
- **Ressalva** na base estimado: «Estimativa do colecionador — não é preço de mercado» (FR-6043).
- **Ausentes**: fora do ranking; contagem no rodapé/nota («N exemplares sem avaliação» / «N exemplares sem valor de aquisição»); nunca R$ 0,00 (FR-6045).
- **Lista**: rolagem eficiente sem limite arbitrário (FR-6048).

## RF03 — Gastos por período

- **Período**: Últimos 7 dias; Últimos 30 dias (padrão, PD-09); Últimos 90 dias; Últimos 12 meses; Ano atual; Ano anterior; Personalizado (de/até, ponta aberta). Período ativo visível (FR-6060).
- **Filtros**: fabricante, série, escala, variante, localização, condição, faixa de valores (custo total).
- **Indicadores**: total gasto, compras, sem valor informado, comparação (total atual, anterior, diferença absoluta, percentual com 1 casa ou «sem base de comparação») (FR-6062, FR-6063, FR-6067).
- **Visualização**: barras por mês (meses com R$ 0,00 só quando as duas pontas existem), barras horizontais por fabricante e por série (FR-6064, FR-6065), num único bloco por agrupamento: cada barra mostra rótulo e valor (alternativa textual da FR-6182) e é clicável para abrir o drill-down; não há cartões repetidos abaixo do gráfico. Sem «Gastos por categoria» (FR-6066).
- **Drill-down**: mês/fabricante/série lista aquisições (código, modelo, fabricante, série, data, preço, frete, desconto, total); linha abre a ficha (FR-6070).
- **«Sem valor informado»**: bloco separado com lista, fora do total (FR-6071).
- **Período inválido**: mensagem atual de período invertido, mantém o período válido (FR-6072).
- **Nota**: base = aquisições de exemplares (todos os status, PD-01); sem outros tipos de despesa; vendas/trocas não são gasto (FR-6069, FR-6074).

## RF04 — Duplicatas disponíveis

- **Filtros**: fabricante, série, escala, variante, localização, condição. Sem período nem faixa.
- **Indicadores/resumo**: «N grupos · M com exemplar disponível» (FR-6083).
- **Cartão por grupo**: foto principal, fabricante, modelo, série ou «Sem série», variante, total de exemplares, exemplares disponíveis; grupo aparece mesmo com 0 disponíveis («Nenhum exemplar disponível»).
- **Exemplar**: código, condição, disponibilidade (Troca/Venda/Ambos/Não disponível/Sem oferta) e negociação ativa separada; tocar abre a ficha (FR-6084).
- **Preço pedido**: se exibido, rótulo «Preço pedido na oferta»; nunca usar aquisição/avaliação como preço pedido (FR-6086).
- **Ordem**: total desc, disponível desc, fabricante/modelo/variante asc (FR-6087).
- **Vazio**: sem duplicatas → estado vazio explicativo, sem gráfico (FR-6088).

## RF05 — Modelos mais valorizados

- **Filtros**: fabricante, série, escala, variante, localização, condição, período (data da avaliação atual), faixa de valores (valor atual estimado).
- **Indicadores** (somam a base): base completa, valorizados, desvalorizados, estáveis, sem dados suficientes, datas inconsistentes (FR-6109).
- **Ordem**: variação percentual desc (padrão) ou variação absoluta desc; percentual não calculável nunca ordenado como 0% (FR-6108).
- **Linha**: modelo, variante, código, foto/placeholder, valor de aquisição, valor atual estimado (com data e fonte, rotulado como estimativa do colecionador), variação absoluta, variação percentual (ou «não calculável (aquisição igual a zero)»), período aquisição → avaliação; variação negativa com sinal e texto «desvalorização»; tocar abre a ficha (FR-6102–FR-6107).
- **Exclusões**: sem avaliação, sem valor de aquisição e «Datas inconsistentes» (avaliação anterior à aquisição) listados com motivo, fora do ranking; contagem na nota de origem (FR-6104, FR-6105, FR-6113).
- **Histórico**: mais de uma avaliação consultável no detalhe/ficha; comparação das duas últimas rotulada «desde a avaliação anterior» (FR-6107).

## RF06 — Coleção completa versus incompleta

- **Filtro local**: status (Todas/Completas/Incompletas/Sem definição/Dados insuficientes); ordenação alfabética ou por percentual (FR-6138). Sem filtros de fabricante/série/escala/localização/condição/período.
- **Indicadores**: completas, incompletas, sem definição, dados insuficientes.
- **Por coleção**: barra de progresso, itens previstos (linhas), unidades esperadas, adquiridas, faltantes, percentual e status (Completa/Incompleta/Sem definição de itens esperados/Dados insuficientes); percentual «—» quando `known = 0` (FR-6131–FR-6133).
- **Listas**: itens faltantes (rótulo, unidades faltantes) e adquiridos (rótulo, unidades adquiridas/esperadas) (FR-6134).
- **Ações**: abrir `CollectionDetail`; exemplares relacionados quando aplicável (FR-6135).
- **Séries sem coleção**: listadas como «Sem definição de itens esperados», sem percentual nem selo (FR-6136).
- **Nota**: «Evolução histórica não disponível» (FR-6137, PD-06). Desejos não são referência de completude (FR-6141).
- **Vazio**: sem coleções ativas ou sem resultado para o filtro → estado vazio explicativo (FR-6142).

## Acessibilidade e responsividade

- Todos os textos vêm de `strings.xml` (pt-BR), com distinção «modelos», «exemplares», «variantes», «itens», «unidades» (FR-6009, FR-6208).
- Gráficos: título, unidade, rótulos legíveis, sem depender só de cor; descrição acessível do conjunto e lista textual equivalente sempre visível (FR-6181, FR-6182, FR-6241, FR-6242).
- Alvos de toque ≥ 48 dp; ícones com `contentDescription` em pt-BR (FR-6224, FR-6240).
- Classes de janela compacta (< 600 dp), média (600–839 dp) e expandida (≥ 840 dp): `FormColumn`, `AdaptiveGrid` no hub em telas maiores, sem rolagem horizontal nem corte; fonte 200% e paisagem compacta funcionais; tema claro/escuro do `DiecastTheme` (FR-6220–FR-6226, FR-6243).
- Nenhum elemento somente leitura parece campo editável ou botão (FR-6207).

## Mapa de testes por requisito

| Requisito | Teste principal |
|---|---|
| FR-6001, FR-6002, FR-6202, SC-012 | hub: seções, 6 relatórios, inventário sem regressão |
| FR-6003, FR-6006, FR-6007, FR-6204 | padrão comum: cabeçalho, estados, nota de origem |
| FR-6020–FR-6028, SC-003 | RF01: agrupamentos, contagens, drill-down, vazio |
| FR-6040–FR-6050, SC-002 | RF02: base padrão, ordem, ausentes, ressalva, ficha |
| FR-6060–FR-6074, SC-004 | RF03: períodos, comparação, drill-down, sem valor |
| FR-6080–FR-6088 | RF04: grupos, disponibilidade vs negociação, vazio |
| FR-6100–FR-6114, SC-002 | RF05: indicadores, zero, negativa, datas inconsistentes |
| FR-6130–FR-6142, SC-011 | RF06: status, percentual, listas, séries sem coleção |
| FR-6160–FR-6168 | filtros: combinação, limpar, inválidos, estado local (PD-07) |
| FR-6180–FR-6187, FR-6240–FR-6245, SC-008/009 | gráficos nativos, alternativa textual, acessibilidade, tema |
| FR-6220–FR-6226 | responsividade por classe de janela e fonte 200% |
| FR-6280–FR-6288, FR-6265, SC-006 | exportação PDF/CSV/XLSX, filtros, ressalvas, fórmulas |
| FR-6005, FR-6306, SC-005 | atualização após alteração cadastral e consistência (subconjunto `OWNED`, PD-01) |
