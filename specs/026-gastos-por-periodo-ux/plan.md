# Plano de Implementação: Tela «Gastos por período» (UX/UI — spec 026)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/spending-ui.md](contracts/spending-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025; branch da feature: `026-gastos-por-periodo-ux` (sem alterar código da 025)
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3, Hilt, Lifecycle ViewModel Compose, `material3-window-size-class` (já no projeto). Sem dependências novas.
**Storage**: Não altera dados persistidos. Período e filtros continuam em `SavedStateHandle`. Exportação via SAF (`ActivityResultContracts.CreateDocument`).
**Testing**: JUnit/Coroutines Test em `core:domain` (`SpendingReportTest.kt`); Compose UI Test em `app/src/androidTest` (`SpendingReportUiTest.kt`, `ReportBenchmarkTest.kt`).
**Target Platform**: Android (smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem).
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms no benchmark de 500 exemplares).
**Constraints**: Não mudar cálculo financeiro, filtros, agrupamentos nem campos exportados; não alterar tema global; não gravar normalização de nomes; não limitar exportação a Top 5; idioma pt-BR; alvos ≥ 48 dp; contraste AA; temas claro e escuro.
**Scale/Scope**: 1 tela (`SpendingScreen`), 1 ViewModel (`SpendingViewModel`), 2 arquivos de domínio lidos sem alteração de regra, 1 arquivo de contrato de UI (novo), 1 teste de UI ampliado.

## Referência visual (imagens anexadas)

As imagens anexadas orientam organização, hierarquia, espaçamentos, cartões, abas, rankings e exportação. Elas **não** representam todas as funcionalidades da 025; a implementação continua sendo a fonte do escopo (todos os filtros, agrupamentos, indicadores, detalhes, base e exportação são preservados).

| Elemento da imagem | Decisão de implementação |
|---|---|
| Cabeçalho: voltar, título, ícone de funil, ajuda em círculo | `SubscreenTopBar` com duas ações no slot; `HelpTopBarAction` mantido; funil recebe badge `activeFilterCount` |
| Chips de período roláveis, selecionado em coral | `LazyRow` de `FilterChip` com `colorScheme.primary` |
| «RESUMO» à esquerda + pílula «0 sem valor informado» à direita | Cabeçalho do bloco de resumo; a pílula usa tom neutro/informativo |
| Dois cartões grandes lado a lado: valor em destaque e rótulo embaixo | `MetricCard` com `valueFirst = true` (Total gasto, Compras); «Sem valor informado» mantido no bloco |
| Cartão de comparação com duas colunas (Período anterior / Diferença) e pílula de aviso | `ComparisonCard`; pílula informativa (âmbar do tema, não `error`) quando sem base |
| Abas como controle segmentado (Por mês / Por fabricante / Por série) | Abas em pílulas com seleção em coral; mesma ordem e conteúdo |
| «Nomes normalizados (ex: Hot Wheels)» + «Proporcional / Legível» na mesma linha | Nota discreta à esquerda; seletor segmentado à direita; padrão Proporcional |
| Lista em cartão único, linhas com nome + selo «unificado», valor + seta, «N compras» + percentual, barra coral | `RankingCard` em coluna com divisórias; detalhe expansível no toque |
| Botão largo «Ver todos (9)» | Botão de contorno largura total abaixo do cartão; alterna para «Recolher» |
| Pílula de base: «Base: aquisições · N consideradas · N saídas · filtros» | `OriginSection` compacto em contêiner contornado, mantendo todas as informações |
| Rodapé fixo: «Exportar formato» + chips PDF/CSV/XLSX + botão coral «Exportar relatório» | `ReportExportPanel(compactFormatLabel = ...)` na barra fixa inferior |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Nenhuma escrita; normalização só de exibição (clarify 2026-12-17). |
| II — Modularidade | PASS | Domínio expõe dados; ViewModel orquestra; tela só apresenta. |
| III — Segurança | PASS | Sem segredo nem permissão nova; SAF já usado. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; as chaves `report_spending_*` da 026 já existem. |
| IV.4 Feedback | PASS | Exportação só confirma após gerar o arquivo (`createdFile`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes. |
| IV.6 Acessibilidade AA | PASS | Cores via `colorScheme`; `heading()`; fonte do sistema respeitada. |
| IV.7 Perda de entrada | PASS | Filtros e datas continuam no `SavedStateHandle`; sheet não bloqueia o estado. |
| V.1/V.4 Testes verdes | PASS | Testes existentes mantidos; novos testes de UI. |
| V.10 Classes de janela | PASS | Verificação compacta + maior com evidência registrada. |
| VII (R.17/R.18) | PASS | Usa Compose/Material 3 e `material3-window-size-class`; sem `screenOrientation` fixa. |
| Restrição 4.5 da diretriz | PASS | Sem mudança de regra, tema global ou dependência. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/026-gastos-por-periodo-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── tasks.md
└── contracts/
    └── spending-ui.md

app/src/main/java/br/com/diecastcollector/feature/reports/
├── SpendingScreen.kt        # reorganização visual (principal arquivo alterado)
├── SpendingViewModel.kt     # estado de UI (aba, escala, top5, sheet)
├── ReportComponents.kt      # reutilizado; ajuste mínimo se necessário (não alterar outras telas)
└── ReportExport.kt          # reutilizado; modo barra (compactFormatLabel já existe)

app/src/main/res/values/strings.xml   # só chaves necessárias (muitas já existem)
specs/025-relatorios-avancados/contracts/reports-ui.md  # somente referência, não editar

app/src/androidTest/java/br/com/diecastcollector/feature/reports/SpendingReportUiTest.kt
core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/SpendingReportTest.kt
```

**Structure Decision**: manter a estrutura modular existente. O trabalho fica concentrado na tela e no ViewModel; o domínio não muda e os componentes comuns (`ReportComponents`, `ReportExport`, `ui/components`) são reutilizados para não afetar outras telas.

## Inventory 025 → preservação na 026

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Cabeçalho voltar + título + ajuda contextual | Preservado; filtros passam a ícone com badge |
| Período (7 presets) + campos `De`/`Até` | Preservados em chips roláveis (`LazyRow`); coral na seleção |
| Filtros (fabricante, série, escala, variante, localização, condição, faixa) | Preservados no `ModalBottomSheet`; mesmas opções e tags |
| «Limpar filtros» | Preservado; também limpa período e textos |
| Validação de data/valor | Preservada no ViewModel; mensagem continua na tela |
| Indicadores (total, compras, sem valor) | Preservados em cartões compactos; `MetricCard` reutilizado |
| Comparação (anterior, diferença, variação, sem base) | Preservada em cartão próprio; sem base em tom neutro |
| Rankings por mês/fabricante/série | Preservados em 3 abas; ordem e cálculo iguais |
| Normalização de nomes (exibição) | Preservada; selo discreto «unificado»; nomes originais nos detalhes |
| Ticket médio | Preservado; exposto no detalhe do cartão |
| Participação percentual | Nova (exibição) no cartão/detalhe |
| Escala legível (raiz quadrada) | Preservada e exposta em seletor Proporcional/Legível (padrão Proporcional) |
| Top 5 / Ver todos / Recolher | Expansão só visual; lista completa continua disponível |
| Drill-down do grupo | Preservado; aberto pelo detalhe do cartão («Ver aquisições») |
| Ficha do exemplar (toque na aquisição) | Preservada |
| «Sem valor informado» expansível | Preservado |
| Base de cálculo | Preservada em bloco compacto no fim dos resultados |
| Exportação PDF/CSV/XLSX + feedback | Preservada em barra fixa no rodapé; exporta todas as tabelas |
| Estados carregamento/erro/base vazia/vazio por filtro | Preservados |
| Persistência de período/filtros/drill | Preservada (`SavedStateHandle`) |

Nenhum item é removido ou descontinuado.

## Componentes

**Reutilizados**: `SubscreenTopBar`, `HelpTopBarAction`, `MetricCard`, `FilterChip`, `FlowChipGroup` (via `ReportComponents`/`ui.components`), `ReportCollapsibleFilterGroup`, `HorizontalBarChart`, `ReportBar`, `reportBarFraction`, `ReportSectionTitle`, `ReportOriginNote`, `ReportStateMessage`, `ReportExportPanel(compactFormatLabel=...)`, `rememberReportExportController`, `formatMoneyPtBr`, `formatYearMonthPtBr`, `ReportMath`.

**Reorganizados/criados (internos de `SpendingScreen.kt`)**: `PeriodChipsRow`, `SummaryCards`, `ComparisonCard` (refatorado de `ComparisonSection`), `RankingTabs`, `ScaleSelector`, `RankingCard` (com detalhe expansível e barra), `showAllToggle`, `ExportBottomBar`, `FilterBottomSheet` (conteúdo do `FilterSection` movido).

## Phases

- **Phase 0 — Research**: feito em [research.md](research.md).
- **Phase 1 — Design**: feito em [data-model.md](data-model.md), [contracts/spending-ui.md](contracts/spending-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: ViewModel (aba, escala, top5, sheet) → tela (cabeçalho, chips, resumo, comparação, abas/cartões, detalhe, base, barra de exportação) → testes → evidência visual.
- **Phase 4 — Validação**: rodar unitários, instrumentados e benchmark; registrar em `docs/validacao.md` e preencher a matriz de preservação.

## Riscos

| Risco | Mitigação |
|---|---|
| Barra fixa cobrir o último item | `contentPadding` inferior = altura da barra + insets; teste de rolagem até o fim. |
| Exportação limitada ao Top 5 | `spendingExportSpec` lê `state.report` inteiro; teste de contagem. |
| Regressão em outros relatórios ao mexer em `ReportComponents`/`ReportExport` | Preferir composição local; se alterar componentes comuns, rodar os 6 testes de UI de relatórios. |
| Quebrar testes atuais por causa de novas tags/textos | Manter tags e strings existentes; só adicionar. |
| Filtro no sheet perder estado ao fechar | Estado continua no ViewModel (`SavedStateHandle`). |
| Contraste no tema claro / coral | Usar `colorScheme.primary`, testar claro e escuro. |
| Fonte grande quebrar cartões lado a lado | `fontScale >= 1.3` → 1 coluna (regra já usada). |

## Complexity Tracking

Sem violações da constituição; nenhuma complexidade adicional.
