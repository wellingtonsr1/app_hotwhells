# Plano de Implementação: Tela Financeiro (UX/UI — spec 032)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/finance-ui.md](contracts/finance-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch da feature**: `032-financeiro-ux` (implementação no mesmo tronco da 025–031, salvo orientação diferente)
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/finance`, `app/feature/reports`)
**Base visual**: Composição da coleção (027), Gastos por período (026) e relatórios 028–031

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`, JDK 17.
**Primary Dependencies**: Jetpack Compose, Material 3, Hilt, Lifecycle ViewModel Compose, `LocalWindowSizeClass` já existente. **Sem dependências novas.**
**Storage**: Não altera banco, schema, migrações, DAOs, consultas ou regras de domínio. `FinanceViewModel`, `FinanceRepository` e modelos de domínio permanecem com os mesmos dados e cálculos.
**Testing**: `FinanceScreenTest.kt` (androidTest) adaptado e ampliado; testes de unidade para derivados de exibição (percentual/barra) se extraídos; regressão dos testes financeiros existentes (`FinanceRepositoryTest`, `FinanceSummary`, `SpendingReport`); validação visual no emulador com tema claro/escuro, 360 dp, tablet, paisagem e fonte ampliada.
**Target Platform**: Android — smartphones ≥ 360 dp, tablets e dobráveis; retrato e paisagem.
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: abrir a tela e alternar grupo/período sem novas consultas além das atuais; derivados de exibição calculados uma vez por lista, sem cálculo em recomposição; listas com `LazyColumn` onde houver ganho (seção de mês/histórico/grupos) sem quebrar a rolagem única e os testes existentes.
**Constraints**: não alterar cálculo, filtros, agrupamentos, ordenação, formatação, banco, tema global, navegação principal, dependências ou outros relatórios; preservar `FinanceContent`/`FinanceUiState` como ponto de teste; pt-BR; alvos ≥ 48 dp; contraste AA; temas claro/escuro; sem cores fixas novas; largura útil máxima de 720 dp em telas largas.
**Scale/Scope**: 1 tela (`FinanceScreen.kt`), 1 ViewModel (`FinanceViewModel.kt`), `AppNavHost.kt` (callback do botão para `ReportSpending`), `strings.xml`, `FinanceScreenTest.kt`, documentação (manual do usuário e ajuda contextual). Nenhum arquivo de domínio/dados muda.

## Referência visual e decisões de design

| Elemento | Decisão de implementação (padrão 026–031) |
|---|---|
| Cabeçalho | Mantém ícone `AttachMoney`, título "Financeiro" em 1 linha e `HelpTopBarAction`; sem subtítulo; padding atual (16 dp laterais, topo 12 dp). |
| Resumo financeiro | Título de seção; 4 `MetricCard` atuais (investido, estimado, diferença, custo médio) com `valueFirst = true` e formatos atuais; grade adaptativa: fonte < 1,3 → 2 colunas em compacto e 4 em médio/expandido; fonte ≥ 1,3 → 1 coluna em compacto e 2 em médio/expandido; máximo 720 dp centralizado. Notas técnicas atuais em bloco compacto abaixo. |
| Histórico financeiro | Título + 2 `MetricCard` atuais (vendas, trocas), dica e lista preservadas; 5 + "Ver todos (N)"/"Recolher"; linhas com separação visual discreta; nenhum dado/cálculo alterado. |
| Gastos por grupo | Título "Gastos por grupo"; chips `Fabricante │ Série │ Coleção` em `HorizontalScrollHintBox`, seleção única; padrão inicial `Fabricante`; apenas o grupo selecionado é exibido. Cartões com nome (até 2 linhas), valor, percentual sobre o total do agrupamento (1 casa decimal, pt-BR), `ProgressBar` proporcional ao percentual e descrição acessível. 5 + "Ver todos (N)"/"Recolher"; trocar de grupo recolhe para 5. |
| Estados vazios | Componente local compacto com ícone contextual, título e descrição; mensagens distintas para fabricante/série/coleção/mês e para período sem resultados. Sem cartões altos. |
| Gastos por mês | Título; chips `Este mês`, `Mês passado`, `Últimos 3 meses` em `HorizontalScrollHintBox`; cartão de período com ícone, rótulo "PERÍODO", intervalo e seta, usando tokens do tema; ao tocar abre o diálogo atual com `DE`/`ATÉ`, máscara, calendário, `Limpar` e `Aplicar`, sem cores fixas e com teclado que não cobre os campos. |
| Total do período | Cartão `Surface` do tema com "Total no período", total (`sumOf { it.cents }`) e contagem de meses (`byMonth.size`). |
| Lista mensal | Corrigir a duplicidade removendo o bloco de renderização repetido; cada mês aparece uma vez, no formato atual `MM/AAAA`, 5 + "Ver todos (N)"/"Recolher"; estado vazio quando `byMonth` vazio. |
| Relatório completo | Botão `TextButton`/`OutlinedButton` "Ver relatório completo" ao fim da seção de mês; chama `onOpenSpendingReport`; `AppNavHost` navega para `Destination.ReportSpending.route`; a lista mensal permanece na Financeiro. |
| Cores e acessibilidade | Remover `Color(0xFF1C1C1E)` e `Color(0xFF2A2A2A)`; usar `surfaceContainer*`/`outlineVariant`/`primary`/`onSurfaceVariant` e `LocalSelectionColors`. Chips, cartões, botões e barras com semântica e alvos ≥ 48 dp. |
| Insets/rolagem | Manter `Scaffold` e rolagem única; garantir `imePadding()` e inset inferior para que a navegação não cubra o último item nem o botão de relatório. |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Nenhuma escrita, exclusão ou migração. Correção da duplicidade é só de apresentação. |
| I.3 — Modelo / variante / exemplar | PASS | Rótulos e agrupamentos atuais preservados; nenhum cálculo muda. |
| II — Modularidade | PASS | Domínio/repositório intactos; derivados de percentual/barra são funções puras de exibição. |
| III — Segurança | PASS | Sem permissão nova; navegação interna existente. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; formatação monetária e de datas preservada. |
| IV.4 Feedback | PASS | Mensagens de período inválido e estados vazios preservados/melhoria de texto. |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes; sem corte em 360 dp e fonte ampliada. |
| IV.6 Acessibilidade AA | PASS | Semântica de seções, chips, cartões, barras, estados e botão; contraste via tokens; estado nunca só por cor. |
| IV.7 Perda de entrada | PASS | Filtros e período atuais preservados; seleção de grupo é estado de apresentação. |
| V.1/V.4 Testes verdes | PASS | Testes atuais adaptados; novos testes de duplicidade, agrupamento, vazio, acessibilidade e navegação. |
| V.10 Classes de janela | PASS | Resumo adapta colunas à classe de janela e `fontScale`; corpo com largura máxima 720 dp. |
| VII.5 Sem corte/sobreposição | PASS | Correção da duplicidade; rolagem até o fim; teclado tratado; navegação inferior respeitada. |
| VII (R.17/R.18) | PASS | Compose/Material 3; retrato/paisagem; sem orientação fixa nem dimensões rígidas. |
| Restrição da diretriz | PASS | Sem mudança de regra financeira, banco, tema global, dependências, arquitetura ou outros relatórios. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/032-financeiro-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── contracts/finance-ui.md
├── quickstart.md
└── checklists/requirements.md

app/src/main/java/br/com/diecastcollector/
├── feature/finance/FinanceScreen.kt      # UI: resumo, grupo, mês, vazios, remoção do bloco duplicado
├── feature/finance/FinanceViewModel.kt   # mantido; só estado de apresentação se necessário
└── navigation/AppNavHost.kt              # callback FinanceScreen -> Destination.ReportSpending

app/src/main/res/values/strings.xml       # novos textos (grupo, vazios, relatório completo)
app/src/androidTest/java/br/com/diecastcollector/feature/finance/FinanceScreenTest.kt
docs/manual/MANUAL_USUARIO_COMPLETO.md    # capítulo 25 Financeiro
```

## Matriz de preservação (resumo)

| Item atual | Ação |
|---|---|
| 4 indicadores do resumo + notas | Preservados; apenas layout compacto adaptativo |
| Vendas e trocas + lista 5/ver todos | Preservados sem alteração de conteúdo |
| Gastos por fabricante/série/coleção + ordenação + 5/ver todos | Preservados; agrupados pelo seletor único aprovado (Q1) |
| Presets Este mês/Mês passado/Últimos 3 meses + período personalizado | Preservados; chips com indicação de rolagem; sem "Últimos 6 meses" |
| Total do período + contagem de meses | Preservados; cálculo sobre lista única |
| Lista mensal 5/ver todos | Preservada; duplicidade de renderização corrigida |
| Navegação para Gastos por período | Adicionada via "Ver relatório completo" (Q2), mantendo a lista |
| Percentual e barra por grupo | Adicionados como exibição (Q3) |
| Estados vazios, cores fixas, insets, acessibilidade | Ajustados sem remover dados ou ações |

Nenhuma funcionalidade existente é removida, simplificada ou descontinuada.

## Estratégia de implementação

1. **Correção da duplicidade**: remover o bloco repetido da lista mensal; validar total e contagem com teste de UI/estado.
2. **Tokens e insets**: trocar cores fixas por tokens; revisar padding/rolagem/IME.
3. **Resumo e histórico**: extrair grade adaptativa de cartões (função local), manter textos e valores; ajustar histórico com cartões compactos e lista 5/ver todos.
4. **Gastos por grupo**: adicionar seletor com `HorizontalScrollHintBox`, estado de grupo selecionado (`rememberSaveable`), cartões com percentual/barra e acessibilidade; estado vazio por grupo.
5. **Gastos por mês**: chips com hint, cartão de período com tokens, diálogo de datas preservado, total e lista mensal; estado vazio específico; botão "Ver relatório completo".
6. **Navegação**: `FinanceScreen(onOpenSpendingReport: () -> Unit = {})` repassa ao `FinanceContent`; `AppNavHost` liga ao `ReportSpending`.
7. **Testes e documentação**: atualizar `FinanceScreenTest` e manual/ajuda; validar no emulador e gerar APKs.

## Riscos e mitigação

- **Teste existente depende dos títulos "Gastos por fabricante"**: atualizar assertivas para o seletor "Gastos por grupo" + chip "Fabricante"; manter dados e valores esperados.
- **Falha preexistente em `fabricanteLongoNaoEmpurraOValorParaForaEm360ComFonteDobrada`**: confirmar se persiste; se decorrer do novo cartão, garantir quebra/truncamento e não mascarar a falha.
- **Mudança de navegação**: callback opcional evita quebrar testes/previews; a rota `ReportSpending` já existe com voltar.
- **Percentual com total zero/negativo**: exibir "—" e não desenhar barra; não gerar NaN/divisão por zero.
