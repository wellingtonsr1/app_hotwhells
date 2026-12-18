# Plano de Implementação: Tela «Coleção por fabricante, série e escala» (UX/UI — spec 027)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/composition-ui.md](contracts/composition-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025/026; branch da feature: `027-colecao-composicao-ux`
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3 (`ModalBottomSheet` já usado na 026), Hilt, Lifecycle ViewModel Compose. Sem dependências novas.
**Storage**: Não altera dados persistidos. Filtros, agrupamento e grupo aberto continuam em `SavedStateHandle`. Exportação via SAF (`ActivityResultContracts.CreateDocument`).
**Testing**: JUnit em `core:domain` (`CompositionReportTest.kt`); Compose UI Test em `app/src/androidTest` (`CompositionReportUiTest.kt`) e benchmark (`ReportBenchmarkTest.kt`).
**Target Platform**: Android (smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem).
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms no benchmark de 500 exemplares).
**Constraints**: Não mudar cálculos, ordenação, filtros, agrupamentos nem campos exportados; normalização só de exibição, sem gravar no banco; Top 5 só visual; não alterar tema global nem outras telas; idioma pt-BR; alvos ≥ 48 dp; contraste AA; temas claro e escuro.
**Scale/Scope**: 1 tela (`CompositionScreen`), 1 ViewModel (`CompositionViewModel`), 1 arquivo de domínio (`CompositionReport.kt` — só exibição), 1 arquivo de strings, 2 testes atualizados.

## Referência visual

Referências: captura atual da tela (estado a melhorar) e tela **Gastos por período** após a 026 (direção desejada, inclusive a captura em tema escuro com chips coral, resumo em cartões, abas e barra fixa de exportação). As imagens orientam organização e aparência; o escopo funcional continua sendo o da implementação da 025.

| Elemento | Decisão de implementação |
|---|---|
| Cabeçalho: voltar, título, funil, ajuda | `SubscreenTopBar` com ícone de funil (badge `activeFilterCount`) + `HelpTopBarAction` |
| Filtros em sheet | `ModalBottomSheet` com as 6 seções recolhíveis, «Limpar filtros» e «Concluir» |
| Resumo compacto | 3 `MetricCard` em linha (1 coluna com fonte ≥ 130%), mesma altura, rótulo em até 2 linhas |
| Agrupar por em linha rolável | `LazyRow` de `FilterChip` coral (padrão dos períodos da 026) |
| Gráfico de barras | `HorizontalBarChart` + seletor «Proporcional»/«Legível» (`colorScheme.primary`) |
| Lista de grupos com barra | Cartão compacto: nome, participação %, exemplares/modelos, barra coral; toque abre drill-down |
| Top 5 | Primeiros 5 grupos + botão «Ver todos (N)»/«Recolher» |
| Base e exportação | `ReportOriginNote` no fim da rolagem + barra fixa de exportação abaixo da lista |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Nenhuma escrita; normalização só de exibição na agregação. |
| II — Modularidade | PASS | Domínio agrega e rotula; ViewModel orquestra; tela só apresenta. |
| III — Segurança | PASS | Sem permissão nova; SAF já usado. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; chaves existentes preservadas. |
| IV.4 Feedback | PASS | Feedback de exportação só após gerar o arquivo (`createdFile`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes. |
| IV.6 Acessibilidade AA | PASS | Cores via `colorScheme`; `heading()`; fonte do sistema respeitada. |
| IV.7 Perda de entrada | PASS | Filtros, agrupamento e grupo aberto continuam em `SavedStateHandle`. |
| V.1/V.4 Testes verdes | PASS | Testes da 025 adaptados + novos testes de UI e domínio. |
| V.10 Classes de janela | PASS | Verificação compacta e maior com evidência registrada. |
| VII (R.17/R.18) | PASS | Compose/Material 3; sem `screenOrientation` fixa. |
| Restrição 4.5 da diretriz | PASS | Sem mudança de regra, tema global ou dependência. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/027-colecao-composicao-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── composition-ui.md
└── checklists/requirements.md

app/src/main/java/br/com/diecastcollector/feature/reports/
├── CompositionScreen.kt     # reorganização visual (principal arquivo alterado)
├── CompositionViewModel.kt  # estado de apresentação (sheet, escala, lista expandida)
└── ReportComponents.kt      # reutilizado sem alteração

core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/
└── CompositionReport.kt     # normalização só de exibição + flag `normalized`

app/src/main/res/values/strings.xml   # só chaves novas necessárias

app/src/androidTest/java/br/com/diecastcollector/feature/reports/CompositionReportUiTest.kt
core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/CompositionReportTest.kt
```

**Structure Decision**: manter a estrutura atual. O trabalho fica em `CompositionScreen`, `CompositionViewModel` e `CompositionReport` (exibição). Não alterar `SpendingScreen`, `ReportComponents`, `ReportExport` nem outras telas; pequenos blocos novos (sheet e barra de exportação) ficam internos em `CompositionScreen.kt`, modelados nos da 026.

## Inventory 025 → preservação na 027

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Cabeçalho voltar + título (2 linhas) + ajuda contextual | Preservado; ganha ícone de funil com badge |
| Filtros: fabricante, série (+ «Sem série»), escala, variante, localização, condição | Preservados no `ModalBottomSheet`; mesma seleção única, aplicação imediata, «Ver mais» e tags |
| «Limpar filtros» sempre visível | Preservado no sheet e no estado filtrado vazio |
| Persistência de filtros, agrupamento e grupo aberto | Preservada (`SavedStateHandle`) |
| Indicadores (modelos distintos, exemplares, grupos) | Preservados em 3 cartões equilibrados; mesmos cálculos |
| 6 agrupamentos (inclui combinações) | Preservados em linha rolável de chips coral |
| Estados carregando / erro + tentar / coleção vazia / filtro vazio + limpar | Preservados |
| Gráfico de barras (exemplares, modelos, %) | Preservado; ganha escala Proporcional/Legível |
| Lista de grupos (nome, modelos, exemplares, %) | Preservada em cartões compactos com barra; Top 5 visual |
| Ordenação dos grupos (exemplares ↓, modelos ↓, rótulo) | Preservada |
| Drill-down do grupo (título, nome, voltar, exemplares) | Preservado |
| Linhas de exemplar + abertura da ficha | Preservadas |
| Base de cálculo e resumo de filtros | Preservados |
| Exportação PDF/CSV/XLSX (todos os grupos) + feedback | Preservada em barra fixa; todos os grupos |
| Ajuda contextual | Preservada |
| Normalização de nomes | Passa a unificar equivalentes só na exibição (RF-08) |
| Cálculos e contratos de dados | Inalterados |

Nenhum item é removido ou descontinuado.

## Componentes

**Reutilizados**: `SubscreenTopBar`, `HelpTopBarAction`, `MetricCard`, `FilterChip`, `ReportCollapsibleFilterGroup`, `ReportFilterBar`, `ReportSectionTitle`, `ReportStateMessage`, `ReportOriginNote`, `HorizontalBarChart`, `ReportBar`, `reportBarFraction`, `ReportExportPanel(compactFormatLabel=...)`, `rememberReportExportController`, `CompositionReportCalculator`, `CompositionOptionsBuilder`, `SpendingNameNormalizer`.

**Reorganizados/criados (internos de `CompositionScreen.kt`)**: `CompositionFiltersSheet` (conteúdo do `FilterSection` movido), `GroupingChipsRow`, `Indicators` (3 colunas / 1 coluna), `ChartSection` + seletor de escala, `GroupRow` (cartão com barra), `seeAllToggle`, `CompositionExportBar`.

**Domínio (`CompositionReport.kt`)**: agrupamento com chave normalizada só para exibição, rótulo canônico e `CompositionGroup.normalized`; `CompositionReportCalculator.build` mantém a assinatura e o comportamento atuais para os cálculos.

## Phases

- **Phase 0 — Research**: [research.md](research.md).
- **Phase 1 — Design**: [data-model.md](data-model.md), [contracts/composition-ui.md](contracts/composition-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: domínio (normalização só de exibição) → ViewModel (sheet, escala, Top 5) → tela → testes → evidência visual.
- **Phase 4 — Validação**: unitários, instrumentados, benchmark e regressão dos relatórios; registar em `docs/validacao.md` e preencher a matriz de preservação.

## Riscos

| Risco | Mitigação |
|---|---|
| Mudar chave dos grupos (`manufacturer:<id>` → `manufacturer:<chave normalizada>`) quebrar testes/tags | Atualizar os testes que usam chaves; as tags são montadas pela função `CompositionReportTags.group`, sem contrato externo. |
| Unificação indevida de nomes parecidos | Usar as regras da 026 (caixa, acentos, espaços, prefixo `HW `); manter nomes originais em opções de filtro e detalhes. |
| Barra fixa cobrir o último item | Barra abaixo do `LazyColumn` (`weight(1f)`), como na 026; teste de rolagem até o fim. |
| Top 5 limitar exportação/gráfico | `compositionExportSpec` e gráfico leem `state.report.groups` inteiro; teste de contagem. |
| Regressão noutros relatórios | Não alterar `ReportComponents`/`ReportExport`/`SpendingScreen`; rodar a suíte de relatórios UI. |
| Testes atuais quebrados por novas tags/textos | Manter tags e strings existentes; só adicionar; adaptar os testes de comportamento alterado (normalização, chips roláveis, Top 5). |
| Fonte grande / tela estreita | 3 colunas em fonte normal, 1 coluna ≥ 130%; `LazyRow` para os grupos; cartões com altura mínima 48 dp. |
| Contraste coral nos dois temas | Usar `colorScheme.primary`/`onPrimary`, como na 026; testar claro e escuro. |

## Complexity Tracking

Sem violações da constituição; nenhuma complexidade adicional.
