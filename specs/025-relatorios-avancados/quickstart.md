# Quickstart — Relatórios avançados da coleção

**Feature**: 025-relatorios-avancados | **Data**: 2026-12-16
Guia de validação ponta a ponta. Complementa [spec.md](./spec.md), [plan.md](./plan.md), [data-model.md](./data-model.md) e [tasks.md](./tasks.md).

## Pré-requisitos
- JDK 17: `export JAVA_HOME="$PWD/.tools/jdk-17"; export PATH="$JAVA_HOME/bin:$PATH"`.
- Build: `./gradlew :app:assembleDebug --offline --console=plain`.
- Emulador/dispositivo com a base de teste; opcional `tools/benchmark_seed.py` para volume (500).

## Cenários
### 1. Hub (Ajustes → Relatórios)
1. Abrir Relatórios: seção «Relatórios analíticos» com 6 relatórios e seção «Inventário» com exportação atual.
2. Exportar inventário: fluxo igual ao atual (PDF/CSV/XLSX).
3. Cada relatório abre com barra do topo (voltar, título, ajuda `?`).

### 2. RF01 — Coleção por fabricante, série e escala
1. Alternar os 6 agrupamentos; conferir modelos distintos, exemplares e percentual.
2. Abrir um grupo; ver exemplares; abrir ficha; voltar mantém agrupamento e filtros.
3. Acervo vazio: estado vazio, sem 0%.

### 3. RF02 — Miniaturas mais caras
1. Base padrão «Valor estimado»; alternar para «Valor pago»; ordem desc/asc.
2. Ver rótulos «Pago», «Estimado», «Diferença» e a ressalva «Estimativa do colecionador — não é preço de mercado».
3. Exemplar sem avaliação fica fora e é contado; não aparece R$ 0,00.
4. Tocar numa linha abre a ficha.

### 4. RF03 — Gastos por período
1. Período padrão «Últimos 30 dias»; testar os 7 presets e personalizado.
2. Intervalo invertido mostra erro e mantém o período anterior.
3. Comparação com a janela anterior; anterior zero mostra «sem base de comparação».
4. Drill-down de mês/fabricante/série lista aquisições; bloco «Sem valor informado» separado.

### 5. RF04 — Duplicatas disponíveis
1. Só variantes com >1 exemplar aparecem; variantes diferentes do mesmo modelo não.
2. Distinguir disponível (Troca/Venda/Ambos) de negociação ativa e de «Não disponível».
3. Tocar num exemplar abre a ficha.

### 6. RF05 — Modelos mais valorizados
1. Conferir indicadores (valorizados, desvalorizados, estáveis, sem dados, datas inconsistentes).
2. Aquisição zero: variação absoluta calculada, percentual «não calculável».
3. Variação negativa com sinal e texto.
4. Data de avaliação anterior à aquisição: fora do ranking, em «Datas inconsistentes».

### 7. RF06 — Coleção completa versus incompleta
1. Conferir status (Completa/Incompleta/Sem definição/Dados insuficientes), percentual e listas.
2. Filtrar por status e ordenar; «Limpar filtros» volta a «Todas».
3. Série sem coleção aparece como «Sem definição de itens esperados».
4. Nota «Evolução histórica não disponível» visível.
5. Abrir `CollectionDetail` e voltar mantém o estado.

### 8. Transversal
1. Tema claro/escuro, fonte 200%, 360 dp, paisagem e tablet (700/1000 dp): sem corte nem sobreposição.
2. Exportar cada relatório: PDF/CSV/XLSX com título, data, filtros, unidades e ressalvas; botão desabilitado sem dados.
3. Sem filtro «Categoria» e sem filtro «Situação» (PD-03).
4. Sem rede obrigatória; nenhuma permissão nova.

## Testes automatizados
- Unitários: `./gradlew :app:testDebugUnitTest core:domain:test core:data:test --offline`.
- Instrumentados (emulador/dispositivo): testes de UI dos 6 relatórios, hub, responsividade, tema e acessibilidade.
- Regressão: suíte atual de Relatórios/Inventário, Financeiro, Painel, Duplicados, Coleções, Ficha, Responsividade e Tema (SC-012).
- Benchmark: `tools/benchmark_seed.py` no `hw_test_26`; registrar tempos de abertura, filtro e exportação (SC-010).
