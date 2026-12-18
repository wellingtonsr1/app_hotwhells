# Quickstart de validação — Spec 027: Coleção por fabricante, série e escala

**Feature**: 027-colecao-composicao-ux | **Data**: 2026-12-17

## Pré-requisitos
- JDK 17 (`export JAVA_HOME=$PWD/.tools/jdk-17`) e Android SDK (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- Emulador `hw_test` ligado (`ANDROID_AVD_HOME=$PWD/.tools/avd`).
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [contracts/composition-ui.md](contracts/composition-ui.md), [data-model.md](data-model.md).

## 1. Testes unitários (domínio — preservação dos cálculos e normalização)
```bash
./gradlew :core:domain:test --tests "*CompositionReportTest*" --offline
```
Esperado: verde, incluindo agrupamento pelos 6 modos, filtros, percentuais e normalização só de exibição (`Hot Wheels`/`hotwheels`; `HW Race Day`/`Race Day`) com nomes originais preservados.

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.CompositionReportUiTest
```
Esperado: testes da 025 adaptados + novos cobrindo:
- funil abre o sheet; badge mostra filtros ativos; «Limpar filtros» limpa; «Concluir» fecha;
- seis filtros (fabricante, série + «Sem série», escala, variante, localização, condição) com «Ver mais»;
- seis agrupamentos em linha rolável, selecionado em coral;
- indicadores em linha (3) e em 1 coluna na fonte 2.0;
- Top 5 → «Ver todos (N)» → «Recolher»; exportação com todos os grupos;
- escala Proporcional (padrão) ↔ Legível sem mudar percentuais;
- cartão abre drill-down e exemplar abre ficha; retorno preserva estado;
- nomes equivalentes unificados só na exibição; nomes originais no drill-down;
- barra fixa de exportação não cobre o último item.

## 3. Benchmark e regressão
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ReportBenchmarkTest
```
Esperado: limites da 025 mantidos (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms) com o seed de 500 exemplares.

Regressão dos demais relatórios: rodar as classes de UI de `SpendingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest`, `PriceRankingReportUiTest` (mesma lista de classes separada por vírgula).

## 4. Verificação visual e responsiva
- Instalar `app/build/outputs/apk/debug/app-debug.apk`, abrir Ajustes → Relatórios → Coleção por fabricante, série e escala com dados de amostra.
- Conferir temas claro e escuro, fonte 1.0 e 1.3, largura compacta (360 dp) e uma classe maior.
- Capturas em `build-logs/` e registro em `docs/validacao.md`.

## 5. Matriz de preservação (preencher após a implementação)
- [x] Filtros (fabricante, série + «Sem série», escala, variante, localização, condição) e «Limpar filtros»
- [x] Seis agrupamentos
- [x] Indicadores (modelos distintos, exemplares, grupos)
- [x] Gráfico de barras + escala Proporcional/Legível
- [x] Lista de grupos + Top 5/Ver todos/Recolher (sem limitar dados)
- [x] Drill-down + ficha do exemplar
- [x] Normalização só de exibição (nomes originais preservados)
- [x] Base de cálculo
- [x] Exportação PDF/CSV/XLSX com todos os grupos
- [x] Ajuda contextual
- [x] Estados carregamento/erro/vazio/filtro vazio
- [x] Persistência de filtros, agrupamento e grupo aberto
