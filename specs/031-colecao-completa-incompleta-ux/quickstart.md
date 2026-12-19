# Quickstart de validação — Spec 031: Coleção completa versus incompleta

**Feature**: 031-colecao-completa-incompleta-ux | **Data**: 2026-12-19

## Pré-requisitos
- JDK 17 (`export JAVA_HOME=$PWD/.tools/jdk-17`) e Android SDK (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- Emulador `hw_test` ligado (`ANDROID_AVD_HOME=$PWD/.tools/avd`).
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [data-model.md](data-model.md), [contracts/completion-ui.md](contracts/completion-ui.md).

## 1. Testes unitários (domínio + helpers)
```bash
./gradlew :core:domain:test --tests "*CompletionReportTest*" --offline
./gradlew :app:testDebugUnitTest --tests "*CompletionBarTest*" --offline
```
Esperado: verde. `CompletionReportTest` permanece **sem alteração** (prova de preservação das regras da 025). `CompletionBarTest` prova:
- `completionOverallPercent`: soma de `owned` ÷ soma de `known` das coleções `COMPLETA`/`INCOMPLETA`, inteiro para baixo; exclui `SEM_DEFINICAO` e `DADOS_INSUFICIENTES`; `null` sem base; 0% e 100% reais.
- `completionBarFraction`: `null` → sem barra; 0, 25, 50, 75 e 100 → fração correspondente.
- `completionBarDescription`: texto «Nome, situação, P% de completude, X de Y exemplares» e variante «completude não calculável».

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.CompletionReportUiTest
```
Esperado: casos da 025 adaptados + novos cobrindo:
- topo: voltar, título curto «Completude» em 1 linha, sem «…» e sem subtítulo, ajuda, funil com badge 0/1; 360 dp e fonte 1.0/1.3/2.0; o nome completo permanece na lista e na exportação;
- sheet: abre/fecha, chips «Todos» + 4 situações, aplicação imediata, «Limpar filtros», «Concluir»; sem filtros novos;
- resumo: 7 cartões presentes e corretos (total, completas, incompletas, sem definição, dados insuficientes, exemplares esperados, exemplares adquiridos); contadores não mudam com filtro; grade 3 colunas / 1 em compacto e 2 em médio+expandido (fonte ≥ 1.3);
- completude geral: percentual derivado das coleções completas e incompletas, barra e legenda da base; «—» sem barra quando não há base; não é média de percentuais;
- ordem: 2 critérios, seleção visível, troca recalcula a lista e recolhe cartões;
- cartões: recolhido mostra nome, situação textual, percentual ou «—», X de Y exemplares, barra só quando percentual calculável, faltantes e «Abrir coleção»; expandido mostra itens/esperados/adquiridos/faltantes e as listas «Faltantes»/«Adquiridos»; cartão sem percentual não mostra barra nem 0%/100%;
- «Abrir coleção» funciona no recolhido e no expandido; voltar preserva filtro, ordem, cartões expandidos, séries e rolagem;
- séries sem definição: fechadas por padrão, abrem/recolhem pelo cabeçalho, mesmo conteúdo e ordem;
- estados: carregando, erro + «Tentar novamente», coleção vazia, filtro vazio + «Limpar filtros»;
- barra fixa: botão ≥ 48 dp, fora da `LazyColumn`, não encobre o último cartão/série/nota em 360 dp/fonte 200% e tablet/paisagem (largura útil ≤ 720 dp); sheet de formatos com PDF marcado;
- exportação: `completionExportSpec` mantém resumo, notas, tabela de coleções com 7 colunas e séries sem definição com 2 colunas, todos os resultados filtrados; desabilitada em loading/erro/vazio.

## 3. Regressão
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.CompositionReportUiTest,br.com.diecastcollector.feature.reports.SpendingReportUiTest,br.com.diecastcollector.feature.reports.PriceRankingReportUiTest,br.com.diecastcollector.feature.reports.DuplicatesReportUiTest,br.com.diecastcollector.feature.reports.ValuationReportUiTest
```
Esperado: todos verdes; com os mesmos dados e filtros, as métricas e listas da tela de completude são idênticas às da 025. `CompletionReport.kt` e `ReportComponents.kt` inalterados.

## 4. Verificação visual e responsiva
- Instalar `app/build/outputs/apk/debug/app-debug.apk`, abrir Ajustes → Relatórios → Coleção completa versus incompleta com dados de amostra: coleção completa, incompleta, sem definição, dados insuficientes, coleção vazia, séries sem definição, percentual 0% e 100%.
- Conferir temas claro e escuro, fonte 1.0, 1.3 e 2.0, largura compacta (360 dp), tablet/paisagem (720 dp), sheet de filtros e de exportação.
- Conferir título (sem subtítulo), funil+badge, resumo, completude geral, chips, cartões recolhidos/expandidos, barras/legendas, séries recolhíveis, barra fixa sem sobreposição, foco visível e navegação por D-pad/teclado; abrir o botão `?` e confirmar a subseção de completude (capítulo 38).
- Capturas em `build-logs/` e registro em `docs/validacao.md`.

## 5. Matriz de preservação (preencher após a implementação)
- [x] Classificação completa/incompleta/sem definição/dados insuficientes pela regra única
- [x] Percentual inteiro para baixo e nulo quando `known ≤ 0`; barra só com percentual real
- [x] Faltantes = `known − owned`, nunca negativo
- [x] Listas de faltantes e adquiridos com conteúdo e ordem atuais
- [x] 4 contadores + total sobre todas as coleções ativas, mesmo com filtro
- [x] Filtro de situação (Todos + 4), aplicação imediata e «Limpar filtros»
- [x] Persistência de filtro e ordem no `SavedStateHandle` (mesmas chaves)
- [x] Ordenação alfabética (padrão) e por percentual com desempates atuais
- [x] Séries sem definição preservadas (agora recolhíveis)
- [x] Cartão com todos os campos; expansão sem dados fictícios
- [x] «Abrir coleção» sempre visível e funcional
- [x] Nota de origem e nota de histórico preservadas
- [x] Exportação PDF/CSV/XLSX com todos os resultados filtrados, resumo, 7 + 2 colunas
- [x] Barra fixa sem encobrir conteúdo
- [x] Estados carregando/erro/coleção vazia/filtro vazio
- [x] Ajuda contextual com as regras de completude
