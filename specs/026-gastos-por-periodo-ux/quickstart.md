# Quickstart de validação — Spec 026: Gastos por período

**Feature**: 026-gastos-por-periodo-ux | **Data**: 2026-12-17

## Pré-requisitos
- JDK 17, Android SDK com `hw_test_26` (ou emulador API 26) ligado.
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [contracts/spending-ui.md](contracts/spending-ui.md), [data-model.md](data-model.md).

## 1. Testes unitários (domínio, preservação dos cálculos)
```bash
./gradlew :core:domain:testDebugUnitTest --offline --tests "*SpendingReportTest"
```
Esperado: verde, incluindo normalização de nomes, ticket médio e soma dos grupos = total.

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.SpendingReportUiTest
```
Esperado: os 5 testes atuais + os novos abaixo verdes:
- chip de período selecionado em coral e rolagem horizontal acessível;
- ícone de filtro abre o sheet; aplicar filtro mostra badge; «Limpar filtros» limpa;
- troca entre abas Mês/Fabricante/Série;
- Top 5 → «Ver todos (N)» → «Recolher»; exportação continua com todos os registros (checar `spendingExportSpec`/tabela gerada);
- escala Proporcional (padrão) ↔ Legível, sem mudar os valores textuais;
- toque no cartão abre detalhes (ticket médio, participação);
- comparação sem base em estado neutro;
- pluralização `1 compra`/`N compras`, `1 saída`/`N saídas`;
- barra de exportação fixa não cobre o último item do `LazyColumn`.

## 3. Benchmark (regressão de desempenho)
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ReportBenchmarkTest
```
Esperado: abertura de Gastos < 2000 ms, filtro < 1000 ms, exportação < 5000 ms (limites da 025).

## 4. Verificação visual e responsiva (V.10)
- Abrir o app → Ajustes → Relatórios → Gastos por período com dados de amostra.
- Conferir tema claro e escuro (modo noturno do sistema).
- Conferir fonte do sistema 1.0 e 1.3.
- Conferir largura compacta (360 dp) e uma classe maior (tablet/dobrável ou `DeviceConfigurationOverride`).
- Registrar em `docs/validacao.md` com capturas em `build-logs/`.

## 5. Matriz de preservação (preencher após a implementação)
- [ ] Filtros (7 dimensões + faixa de valor + limpar)
- [ ] Períodos (7 presets + personalizado com datas)
- [ ] Indicadores (total, compras, sem valor)
- [ ] Comparação (anterior, diferença, variação, sem base)
- [ ] Rankings (mês, fabricante, série) + normalização só de exibição
- [ ] Drill-down + ficha do exemplar
- [ ] Sem valor informado (lista expansível)
- [ ] Base de cálculo
- [ ] Exportação PDF/CSV/XLSX com todos os registros
- [ ] Ajuda contextual
- [ ] Estados de carregamento/erro/vazio
