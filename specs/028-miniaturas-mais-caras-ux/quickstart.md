# Quickstart de validação — Spec 028: Miniaturas mais caras

**Feature**: 028-miniaturas-mais-caras-ux | **Data**: 2026-12-18

## Pré-requisitos
- JDK 17 (`export JAVA_HOME=$PWD/.tools/jdk-17`) e Android SDK (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- Emulador `hw_test` ligado (`ANDROID_AVD_HOME=$PWD/.tools/avd`).
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [contracts/ranking-ui.md](contracts/ranking-ui.md), [data-model.md](data-model.md).

## 1. Testes unitários (domínio — preservação dos cálculos)
```bash
./gradlew :core:domain:test --tests "*PriceRankingReportTest*" --offline
```
Esperado: verde, sem alteração (base estimado/pago, ordenação, desempate, filtros, valores ausentes).

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.PriceRankingReportUiTest
```
Esperado: testes da 025 adaptados + novos cobrindo:
- funil abre o sheet; badge mostra filtros ativos (0..8); «Limpar filtros» limpa; «Concluir» fecha;
- dimensões, período e faixa de valor no sheet, com «Ver mais» e validação;
- «Base de valor» e «Ordem» em duas linhas de chips, selecionadas na cor de seleção do tema; fade + seta quando há itens escondidos;
- indicadores em linha (3) e em 1 coluna na fonte ≥ 130%;
- Top 5 → «Ver todos (N)» → «Recolher»; exportação com todos os itens;
- posição no ranking e preservação de todos os campos do cartão; cartão abre a ficha;
- barra fixa de exportação abaixo da lista, sem cobrir o último cartão; formatos em sheet (PDF padrão);
- título em 1 linha sem «…».

## 3. Benchmark e regressão
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ReportBenchmarkTest
```
Esperado: limites da 025 mantidos (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms) com o seed de 500 exemplares.

Regressão dos demais relatórios: rodar `CompositionReportUiTest`, `SpendingReportUiTest`, `DuplicatesReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest` (classe separada por vírgula). Atenção especial à 027 após a extração do helper de rolagem horizontal.

## 4. Verificação visual e responsiva
- Instalar `app/build/outputs/apk/debug/app-debug.apk`, abrir Ajustes → Relatórios → Miniaturas mais caras com dados de amostra.
- Conferir temas claro e escuro, fonte 1.0 e 1.3, largura compacta (360 dp) e uma classe maior.
- Capturas em `build-logs/` e registro em `docs/validacao.md`.

## 5. Matriz de preservação (preencher após a implementação)
- [ ] Filtros (fabricante, série + «Sem série», escala, variante, localização, condição) e «Limpar filtros»
- [ ] Período pela data da base e faixa de valor da base, com validação
- [ ] Indicadores (Considerados, No ranking, Sem avaliação / Sem valor de aquisição)
- [ ] Base de valor (Valor estimado / Valor pago)
- [ ] Ordem (Maior → menor / Menor → maior)
- [ ] Nota de estimativa e contagem de sem valor
- [ ] Ranking com todos os campos + posição; toque abre a ficha
- [ ] Top 5 → «Ver todos (N)» → «Recolher» sem limitar dados/exportação
- [ ] Origem e base ativa
- [ ] Exportação PDF/CSV/XLSX com todos os itens e 10 colunas
- [ ] Estados carregando/erro/vazio/filtro vazio
- [ ] Persistência de base, ordem, filtros e textos
