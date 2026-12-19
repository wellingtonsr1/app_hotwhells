# Quickstart de validação — Spec 029: Duplicatas disponíveis

**Feature**: 029-duplicatas-disponiveis-ux | **Data**: 2026-12-18

## Pré-requisitos
- JDK 17 (`export JAVA_HOME=$PWD/.tools/jdk-17`) e Android SDK (`ANDROID_HOME=$PWD/.tools/android-sdk`).
- Emulador `hw_test` ligado (`ANDROID_AVD_HOME=$PWD/.tools/avd`).
- Usar `--offline` nos comandos Gradle.
- Referências: [spec.md](spec.md), [plan.md](plan.md), [contracts/duplicates-ui.md](contracts/duplicates-ui.md), [data-model.md](data-model.md).

## 1. Testes unitários (domínio — cálculos e derivados)
```bash
./gradlew :core:domain:test --tests "*DuplicatesReportTest*" --tests "*DuplicatesReportMetricsTest*" --offline
```
Esperado: verde. Os 7 testes atuais continuam iguais; os novos provam:
- `additionalExemplarCount = Σ(total − 1)` e `availableExemplarCount = Σ grupo.available` (inclui principal com oferta);
- `availabilityCounts`: troca + venda + ambos = disponíveis; soma das 5 modalidades = total de exemplares; `NONE` e `UNAVAILABLE` fora de disponíveis;
- exemplares adicionais ≠ disponíveis (grupo sem oferta conta adicionais, não disponíveis);
- `DuplicatesFilter.activeDimensionCount` de 0 a 6; regras de agrupamento/filtro/ordenação inalteradas.

## 2. Testes instrumentados da tela
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.DuplicatesReportUiTest
```
Esperado: testes da 025 adaptados + novos cobrindo:
- topo: voltar, título «Duplicatas disponíveis» em 1 linha sem subtítulo/«…», ajuda, funil com badge 0..6;
- sheet de filtros: abre, aplica seleção única imediatamente, «Ver mais»/«Ver menos», «Limpar filtros», «Concluir», badge atualizado; sem filtros novos;
- resumo: 3 cartões (Variantes duplicadas, Exemplares adicionais, Exemplares disponíveis), linha «N grupos · M com exemplar disponível», 1 coluna com fonte ≥ 130%;
- distribuição: 5 linhas (Troca, Venda, Ambos, Não disponível, Sem oferta) com contagens e barras;
- cartão de grupo: foto/placeholder/descrição, fabricante, modelo, série, variante, totais, aviso sem disponível, negociação ativa, linhas de exemplar sempre visíveis;
- toque no exemplar abre a ficha; nenhuma ação de edição de oferta/negociação na tela;
- Top 5 → «Ver todos (N)» → «Recolher»; indicadores/distribuição/exportação continuam usando todos os grupos;
- estados: carregando, erro + tentar, coleção vazia, filtro vazio + limpar;
- barra fixa de exportação abaixo da lista, sem cobrir o último cartão/nota; formatos PDF/CSV/XLSX em sheet (PDF padrão); verificação de que o `ReportExportSpec` mantém resumo, nota, 9 colunas e todos os exemplares;
- persistência dos filtros em `SavedStateHandle` com as mesmas chaves.

## 3. Benchmark e regressão
```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.reports.ReportBenchmarkTest
```
Esperado: limites da 025 mantidos (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms) com o seed de 500 exemplares; ajustar a chamada de `DuplicatesContent` só se a assinatura mudar (parâmetros novos com padrão evitam mudança).

Regressão dos relatórios e fluxos relacionados: rodar `CompositionReportUiTest`, `SpendingReportUiTest`, `PriceRankingReportUiTest`, `ValuationReportUiTest`, `CompletionReportUiTest` e os testes de Duplicados/Negociação do Catálogo. Confirmar que «Catálogo → Duplicados → Negociar» e a abertura da ficha continuam funcionando e que alterações de oferta feitas fora refletem ao voltar.

## 4. Verificação visual e responsiva
- Instalar `app/build/outputs/apk/debug/app-debug.apk`, abrir Ajustes → Relatórios → Duplicatas disponíveis com dados de amostra (incluir > 5 grupos duplicados e grupos sem exemplar disponível).
- Conferir temas claro e escuro, fonte 1.0 e 1.3/2.0, largura compacta (360 dp) e uma classe maior (tablet/paisagem).
- Conferir título em 1 linha, cores de seleção do tema, Top 5, barra fixa sem sobreposição e sheet de filtros.
- Capturas em `build-logs/` e registro em `docs/validacao.md`.

## 5. Matriz de preservação (preencher após a implementação)
- [ ] Filtros existentes (fabricante, série + «Sem série», escala, variante, localização, condição) e «Limpar filtros»
- [ ] Agrupamento por variante (> 1 exemplar), disponibilidade e ordenação inalterados
- [ ] Indicadores: Variantes duplicadas, Exemplares adicionais, Exemplares disponíveis + «N grupos · M com exemplar disponível»
- [ ] Disponibilidade dos exemplares (Troca, Venda, Ambos, Não disponível, Sem oferta)
- [ ] Cartão de grupo com todos os campos, foto, aviso, negociação ativa e linhas de exemplar
- [ ] Toque no exemplar abre a ficha; sem edição de oferta/negociação na tela
- [ ] Top 5 → «Ver todos (N)» → «Recolher» sem limitar dados/exportação
- [ ] Origem e nota
- [ ] Exportação PDF/CSV/XLSX com todos os resultados filtrados, resumo, nota e 9 colunas
- [ ] Barra fixa sem encobrir conteúdo
- [ ] Estados carregando/erro/coleção vazia/filtro vazio
- [ ] Persistência de filtros (`SavedStateHandle`, mesmas chaves)
