# Quickstart de validação — Spec 030: Modelos mais valorizados

**Feature**: 030-modelos-mais-valorizados-ux | **Data**: 2026-12-19

## Pré-requisitos
- JDK 17 (`export JAVA_HOME=$PWD/.tools/jdk-17`) e Android SDK (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- Emulador `hw_test` ligado (`ANDROID_AVD_HOME=$PWD/.tools/avd`).
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [data-model.md](data-model.md), [contracts/valuation-ui.md](contracts/valuation-ui.md).

## 1. Testes unitários (domínio)
```bash
./gradlew :core:domain:test --tests "*ValuationReportTest*" --tests "*ValuationFilterCountTest*" --tests "*ReportModelsTest*" --offline
```
Esperado: verde. Os testes atuais da 025 permanecem iguais; os novos provam:
- `ValuationFilter.activeDimensionCount`: vazio = 0; 6 dimensões = 6; período conta 1 com só `fromDate` ou só `toDate`; faixa conta 1 com só mínimo ou só máximo; todas = 8.
- `ValuationItem.scale` transportada de `ReportExemplar.scale` sem mudar `absoluteDiffCents`, `percentTenths`, exclusões ou ordenação.
- Regras de custo zero, datas inconsistentes, desempates, filtros e população intactas.

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ValuationReportUiTest
```
Esperado: casos da 025 adaptados + novos cobrindo:
- topo: voltar, título «Modelos mais valorizados» sem «…», subtítulo «Valorização da coleção», ajuda, funil com badge 0..8; fonte 1.0/1.3/2.0; 360 dp;
- sheet: abre/fecha, 8 seções, «Mostrar mais», seleção única aplica imediatamente, «Limpar filtros», «Concluir»; erro de data/faixa dentro do sheet e «Concluir» mantém último filtro válido; texto preservado ao reabrir;
- resumo: 6 indicadores presentes e corretos; 3 colunas (fonte normal), 1 coluna em compacto e 2 em médio/expandido (fonte ≥ 1.3); sem totais monetários novos;
- ordem: 2 critérios, seleção visível no tema, troca recalcula ranking e recolhe Top 5/cartões;
- cartões: posição, foto/placeholder, modelo, fabricante, série, escala, valores, «Variação percentual: -20,0% · desvalorização», «não calculável (aquisição igual a zero)», saída; expandir mostra variante, código, datas, fonte e base; corpo abre ficha e chevron expande sem abrir ficha;
- barras: positivos proporcionais ao maior percentual positivo; negativos/estáveis/não calculáveis com trilho vazio e texto; sem positivos → legenda «Sem valorização positiva no ranking»; descrição acessível;
- Top 5: com > 5 itens só 5 visíveis; «Ver todos (N)»/«Recolher»; indicadores e exportação usam todos; abrir ficha e voltar preserva Top 5 aberto, cartão expandido e rolagem;
- exclusões: seção completa, motivos e datas; sem clique; oculta quando não há exclusões;
- estados: carregando, erro + «Tentar novamente», coleção vazia, filtro vazio + «Limpar filtros»;
- barra fixa: botão ≥ 48 dp, fora da `LazyColumn`, sem cobrir o último cartão/nota em 360 dp/fonte 200% e tablet/paisagem (ranking em 1 coluna, largura útil ≤ 720 dp); sheet de formatos com PDF marcado;
- exportação: `valuationExportSpec` mantém resumo, nota, tabela de ranking com 12 colunas e exclusões com 6 colunas, todos os itens e filtros aplicados; desabilitada em loading/erro/vazio.

## 3. Benchmark e regressão
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ReportBenchmarkTest
```
Esperado: limites da 025 mantidos (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms) com o seed de 500 exemplares; `ValuationContent` mantém a assinatura, então `ReportBenchmarkTest` não deve precisar mudar.

Regressão dos relatórios e da ficha: rodar `CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `DuplicatesReportUiTest`, `CompletionReportUiTest` e verificar abertura/retorno da ficha do exemplar a partir do ranking. Confirmar que nenhum outro relatório mudou.

## 4. Verificação visual e responsiva
- Instalar `app/build/outputs/apk/debug/app-debug.apk`, abrir Ajustes → Relatórios → Modelos mais valorizados com dados de amostra: > 5 itens no ranking, exemplares valorizados, desvalorizados, estáveis, custo zero, sem avaliação, sem aquisição, datas inconsistentes, saída, com e sem foto, valores altos.
- Conferir temas claro e escuro, fonte 1.0, 1.3 e 2.0, largura compacta (360 dp), tablet/paisagem (720 dp), sheet com teclado.
- Conferir título/subtítulo, funil+badge (visível só com filtro ativo), resumo, chips, Top 5, cartão expandido, barras/legendas, barra fixa sem sobreposição, foco visível e navegação por D-pad/teclado; abrir o botão `?` e confirmar que a ajuda mostra a subseção de valorização (capítulo 38).
- Conferir o estado «sem dados financeiros» com exemplares só fora do ranking.
- Capturas em `build-logs/` e registro em `docs/validacao.md`.

## 5. Matriz de preservação (preencher após a implementação)
- [x] Linha = exemplar; custo/avaliação válidos; modelo e variante são identificação
- [x] Custo de aquisição, valor atual estimado (última avaliação) e rótulo de estimativa inalterados
- [x] Variação absoluta/percentual com sinal; custo zero sem percentual; arredondamento intacto
- [x] Exclusões por sem avaliação, sem aquisição e datas inconsistentes
- [x] População com todos os status e marca de saída
- [x] Ordenação por percentual (padrão) e absoluta com desempates atuais
- [x] 6 indicadores atuais somando os considerados; sem totais financeiros novos
- [x] 8 filtros atuais (incluindo período e faixa de valor), «Limpar filtros» e validações
- [x] Persistência no `SavedStateHandle` com as mesmas chaves
- [x] Cartões com todos os campos essenciais e complementares; expansão sem dados fictícios
- [x] Toque abre a ficha; voltar preserva estado visual e rolagem
- [x] Nota de origem preservada
- [x] Exportação PDF/CSV/XLSX com todos os resultados, resumo, 12 + 6 colunas e nota
- [x] Barra fixa sem encobrir conteúdo
- [x] Estados carregando/erro/coleção vazia/filtro vazio/sem dados financeiros
- [x] Ajuda contextual com regras de valorização
