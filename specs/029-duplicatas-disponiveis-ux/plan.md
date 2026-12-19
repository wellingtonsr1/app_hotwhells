# Plano de Implementação: Tela «Duplicatas disponíveis» (UX/UI — spec 029)

**Spec**: [spec.md](spec.md) | **Research**: [research.md](research.md) | **Modelo**: [data-model.md](data-model.md) | **Contrato**: [contracts/duplicates-ui.md](contracts/duplicates-ui.md) | **Validação**: [quickstart.md](quickstart.md)
**Branch**: implementação no mesmo tronco da 025/026/027/028; branch da feature: `029-duplicatas-disponiveis-ux`
**Arquitetura**: MVVM + Clean Architecture (`core:domain`, `core:data`, `app/feature/reports`)
**Base visual**: tela **Composição da coleção** (feature 027), com 026/028 como referências complementares

---

## Technical Context

**Language/Version**: Kotlin 2.1.0, Android `minSdk 26`, `compileSdk/targetSdk 36`
**Primary Dependencies**: Jetpack Compose (BOM 2025.01.00), Material 3 (`ModalBottomSheet`), Hilt, Lifecycle ViewModel Compose. Sem dependências novas.
**Storage**: Não altera dados persistidos nem banco (sem migração). Filtros continuam em `SavedStateHandle` com as mesmas 6 chaves (`report_duplicates_*`). Exportação via SAF (`ReportExportController`).
**Testing**: JUnit em `core:domain` (`DuplicatesReportTest.kt` existente + testes novos das contagens derivadas e da contagem de filtros ativos); Compose UI Test em `app/src/androidTest` (`DuplicatesReportUiTest.kt` atualizado + novos casos); benchmark (`ReportBenchmarkTest.kt`); regressão dos relatórios 026/027/028 e do fluxo Duplicados/Negociação.
**Target Platform**: Android (smartphones compactos ≥ 360 dp, tablets e dobráveis; retrato e paisagem).
**Project Type**: Aplicativo móvel (Kotlin/Compose).
**Performance Goals**: manter limites da 025 (abertura < 2000 ms; filtro < 1000 ms; exportação < 5000 ms no benchmark de 500 exemplares).
**Constraints**: Não mudar identificação de duplicatas (`variant_id`, > 1 exemplar), disponibilidade, ordenação, agrupamento, filtros nem colunas exportadas; Top 5 só visual; linhas de exemplares sempre visíveis; sem filtros novos; não alterar tema global, navegação ou outras telas; idioma pt-BR; alvos ≥ 48 dp; contraste AA; temas claro e escuro; título em 1 linha sem subtítulo; sem edição de oferta/negociação na tela de relatório.
**Scale/Scope**: 1 tela (`DuplicatesScreen`), 1 ViewModel (`DuplicatesViewModel`), 1 arquivo de domínio para derivados de leitura, 1 arquivo de strings, 1 contrato de UI, testes de domínio/UI/benchmark.

## Referência visual (base: «Composição da coleção»)

| Elemento | Decisão de implementação (padrão da 027/028) |
|---|---|
| Cabeçalho: voltar, título, funil, ajuda | `SubscreenTopBar` com título «Duplicatas disponíveis» em 1 linha (`titleMaxLines = 1`, `fitTitle = true`, sem subtítulo; `titleMaxLines = 2` se `fontScale >= 1.3f`), funil (`Icons.Outlined.FilterList`) com badge numérico `activeFilterCount` e `HelpTopBarAction` |
| Filtros em sheet | `ModalBottomSheet` com as 6 dimensões atuais, «Limpar filtros» e «Concluir», aplicação imediata, seções recolhíveis e «Ver mais»/«Ver menos» |
| Resumo compacto | Título «Resumo» + 3 `MetricCard`: **Variantes duplicadas**, **Exemplares adicionais**, **Exemplares disponíveis**; em linha com fonte < 130%, 1 coluna com fonte ≥ 130%; linha de apoio «N grupos · M com exemplar disponível» |
| Distribuição | «Disponibilidade dos exemplares»: «N exemplares em grupos duplicados» + 5 `ReportProgressRow` (Troca, Venda, Ambos, Não disponível, Sem oferta) com contagem e barra proporcional ao total de exemplares em grupos |
| Resultados | Cartões compactos por grupo: foto (`ItemThumbnail`), fabricante/modelo/série/variante, totais, aviso sem disponível, negociação ativa e **todas as linhas de exemplares visíveis**; Top 5 visual + «Ver todos (N)»/«Recolher» |
| Seleção e cores | `LocalSelectionColors` do tema (ciano no escuro, laranja no claro) nos chips do sheet; ações/barras via `colorScheme`; sem cor fixa nova |
| Base e exportação | `ReportOriginNote` (origem + nota) no fim da rolagem + barra fixa de exportação abaixo da lista (`Surface` + `ReportExportBottomBar`, formatos PDF/CSV/XLSX em `ModalBottomSheet`) |

## Constitution Check

| Princípio | Situação | Observação |
|---|---|---|
| I — Integridade dos dados | PASS | Nenhuma escrita, exclusão ou migração; tela só lê a população e abre a ficha. |
| I.3 — Variante + Exemplar | PASS | `DuplicatesReportCalculator` inalterado: só variantes com > 1 exemplar; variantes do mesmo modelo não se misturam. |
| II — Modularidade | PASS | Agregações de leitura no domínio (`DuplicatesReport`); estado/apresentação no ViewModel; tela só apresenta. |
| III — Segurança | PASS | Sem permissão nova; SAF já usado na exportação. |
| IV.1 pt-BR | PASS | Textos em `strings.xml`; chaves existentes preservadas; rótulos atuais mantidos. |
| IV.4 Feedback | PASS | Feedback de exportação só depois de gerar o arquivo (`createdFile`). |
| IV.5 Toque ≥ 48 dp / 360 dp | PASS | Coberto no contrato e nos testes. |
| IV.6 Acessibilidade AA | PASS | Cores via `colorScheme`/`LocalSelectionColors`; `heading()`; fonte do sistema; descrições atuais preservadas. |
| IV.7 Perda de entrada | PASS | Filtros continuam no `SavedStateHandle` com as mesmas chaves; sheet/Top 5 são só apresentação e não persistidos. |
| V.1/V.4 Testes verdes | PASS | Testes da 025 adaptados + novos testes de domínio, UI e exportação. |
| V.10 Classes de janela | PASS | Verificação compacta e maior com evidência registrada. |
| VII.5 Sem corte/sobreposição | PASS | Barra fixa fora do `LazyColumn`; lista rola até o fim; sheet e cartões adaptam à fonte. |
| VII (R.17/R.18) | PASS | Compose/Material 3; sem `screenOrientation` fixa. |
| Restrição da diretriz | PASS | Sem mudança de regra, banco, tema global, dependências, navegação ou outras telas. |

**Portão**: OK (sem violações). Reavaliado após o desenho: continua OK.

## Project Structure

```text
specs/029-duplicatas-disponiveis-ux/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── duplicates-ui.md
└── checklists/requirements.md

core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/
└── DuplicatesReport.kt        # só derivados de leitura (adicionais, disponíveis, distribuição, filtros ativos)

core/domain/src/test/kotlin/br/com/diecastcollector/domain/model/
├── DuplicatesReportTest.kt         # existente, preservado
└── DuplicatesReportMetricsTest.kt  # novo: fórmulas derivadas e preservação das regras

app/src/main/java/br/com/diecastcollector/feature/reports/
├── DuplicatesScreen.kt        # reorganização visual (principal arquivo alterado)
└── DuplicatesViewModel.kt     # estado de apresentação (sheet, Top 5, contagem de filtros)

app/src/main/res/values/strings.xml   # só chaves novas necessárias

app/src/androidTest/java/br/com/diecastcollector/feature/reports/
├── DuplicatesReportUiTest.kt  # testes adaptados + novos (sheet, badge, Top 5, distribuição, exportação fixa)
└── ReportBenchmarkTest.kt     # ajuste de chamada, se necessário

docs/validacao.md              # registro após a implementação (fora desta etapa)
```

**Structure Decision**: manter a estrutura atual. O trabalho fica em `DuplicatesScreen.kt`, `DuplicatesViewModel.kt`, em derivados de leitura de `DuplicatesReport.kt`, nas strings novas e nos testes. Não alterar `DuplicatesReportCalculator` (identificação, filtros, disponibilidade, ordenação), `DuplicatesFilter`, `ReportExport.kt`, `ReportComponents.kt`, navegação, banco, tema global ou outras telas. A sheet de filtros e a barra fixa são internas de `DuplicatesScreen.kt`, modeladas nas da 027/028. `DuplicatesContent` mantém assinatura e parâmetros atuais; parâmetros novos, se necessários, têm valor padrão.

## Inventory 025 → preservação na 029

| Funcionalidade existente (código real) | Situação após refatoração |
|---|---|
| Cabeçalho voltar + título + ajuda contextual | Preservado; título em 1 linha; ganha funil com badge 0..6 |
| Filtros de dimensão (fabricante, série + «Sem série», escala, variante, localização, condição) | Preservados no `ModalBottomSheet`; mesma seleção única, aplicação imediata, «Ver mais» e tags |
| «Limpar filtros» sempre visível | Preservado no sheet e no estado filtrado vazio |
| Persistência de filtros | Preservada (`SavedStateHandle`, mesmas 6 chaves) |
| Indicadores (grupos, com exemplar disponível, exemplares em grupos) | Reorganizados em 3 cartões + derivados adicionais/disponíveis; valor «Com exemplar disponível» preservado na linha de apoio |
| Distribuição por modalidade | Nova, só agregação de exibição sobre `offerStatus` |
| Cartão de grupo (foto, fabricante/modelo/série/variante, totais, aviso, negociação ativa) | Preservado; linhas de exemplares sempre visíveis |
| Linhas de exemplar (código, condição, disponibilidade, preço pedido, negociação ativa, saída) | Preservadas; toque abre a ficha |
| Fotografia principal + placeholder + descrição | Preservada |
| Abertura da ficha do exemplar | Preservada (`onOpenExemplar`) |
| Negociação (fluxo externo Catálogo → Duplicados → Negociar) | Inalterada; tela não edita oferta/negociação |
| Ordenação e agrupamento | Inalterados (`DuplicatesReportCalculator`) |
| Lista de grupos | Todos → Top 5 visual + «Ver todos (N)»/«Recolher» |
| Origem (considerados, saídas, filtros) e nota | Preservadas |
| Exportação PDF/CSV/XLSX com resumo, nota, 9 colunas e todos os exemplares | Preservada; movida para barra fixa abaixo da lista |
| Estados (carregando, erro + tentar, coleção vazia, filtro vazio + limpar) | Preservados |

Nenhum item é removido ou descontinuado.

## Componentes

**Reutilizados**: `SubscreenTopBar`, `HelpTopBarAction`, `FilterChip`, `ReportCollapsibleFilterGroup`, `ReportCollapsibleFilterHeader`, `ReportFilterBar`, `MetricCard`, `ReportSectionTitle`, `ReportProgressRow`, `ReportStateMessage`, `ReportOriginNote`, `ItemThumbnail`, `ReportExportBottomBar`, `rememberReportExportController`, `ExportTable`, `ReportExportSpec`, `CompositionOptionsBuilder`, `DuplicatesReportCalculator`, `DuplicatesReport`/`DuplicatesReportGroup`/`DuplicateReportExemplar`, `LocalSelectionColors`.

**Reorganizados (internos de `DuplicatesScreen.kt`)**: `Indicators` (3 cartões em linha/1 coluna), novo `AvailabilitySection` (5 `ReportProgressRow`), `DuplicatesGroupCard` (preservado, compactado), `DuplicateExemplarRow` (preservado), `FilterSection` → `DuplicatesFiltersSheet` (conteúdo do sheet), `seeAllToggle`, `DuplicatesExportBar` (barra fixa com `ReportExportBottomBar`).

**ViewModel (`DuplicatesViewModel.kt`)**: `DuplicatesUiState` ganha `activeFilterCount` (0..6), `isFilterSheetOpen` e `expanded` (todos com padrão, sem persistir). Ações novas: `setFilterSheetOpen(Boolean)`, `setExpanded(Boolean)`. `applyFilter` e `clearFilters` recolhem a lista (`expanded = false`). `retry` e chaves do `SavedStateHandle` inalterados.

**Domínio (`DuplicatesReport.kt`)**: ganha apenas derivados de leitura e a contagem de dimensões ativas:
- `DuplicatesReportGroup.additionalExemplars = (total - 1).coerceAtLeast(0)` (grupos só existem com `total >= 2`).
- `DuplicatesReport.additionalExemplarCount = groups.sumOf { it.total - 1 }`.
- `DuplicatesReport.availableExemplarCount = groups.sumOf { it.available }`.
- `DuplicatesReport.availabilityCounts`: contagens de exemplares por `offerStatus` (`TRADE`, `SALE`, `BOTH`, `UNAVAILABLE`, `NONE`) e total.
- `DuplicatesFilter.activeDimensionCount`: número de dimensões não nulas (0..6).

Nenhuma fórmula de agrupamento, disponibilidade, filtragem ou ordenação é alterada.

## Phases

- **Phase 0 — Research**: [research.md](research.md).
- **Phase 1 — Design**: [data-model.md](data-model.md), [contracts/duplicates-ui.md](contracts/duplicates-ui.md), [quickstart.md](quickstart.md).
- **Phase 2 — Tasks**: gerar `tasks.md` com `/speckit-tasks`.
- **Phase 3 — Implementação**: derivados de domínio e testes → ViewModel (sheet, Top 5, contagem) → tela (topo, sheet, resumo, distribuição, cartões, barra fixa) → strings → testes de UI → evidência visual.
- **Phase 4 — Validação**: unitários, instrumentados, benchmark e regressão dos relatórios/Duplicados; registrar em `docs/validacao.md`.

## Riscos

| Risco | Mitigação |
|---|---|
| Indicadores derivados e distribuição introduzirem cálculo divergente | Derivados em `DuplicatesReport.kt` com testes de fórmula (soma das modalidades = total; adicionais = total − grupos; disponíveis usa `group.available` já existente). |
| Top 5 limitar exportação/indicadores | Indicadores, distribuição, contagem e `duplicatesExportSpec` leem `state.report` inteiro; testes com > 5 grupos. |
| Barra fixa cobrir o último cartão/nota | Barra abaixo do `LazyColumn` (`weight(1f)`), como na 027/028; teste de rolagem até o fim, fonte 200% e tablet. |
| Testes atuais quebrados (filtros na tela, exportação como item da lista) | Adaptar `DuplicatesReportUiTest` para abrir o sheet e para a barra fixa; manter tags existentes e adicionar novas; `DuplicatesContent` com parâmetros novos opcionais. |
| Sheet de filtros pouco acessível em fonte grande | Seções recolhíveis, alvos ≥ 48 dp, `ModalBottomSheet` com rolagem e «Concluir» fixo no fluxo; teste com fonte 200%. |
| Rótulo «Indisponível» divergir do texto atual «Não disponível» | Preservar o rótulo existente (`report_unavailable` = «Não disponível») e «Sem oferta»; a spec usa «Indisponível» como conceito, o contrato fixa o texto exibido. |
| Regressão noutros relatórios/Duplicados | Não alterar `ReportExport`/`ReportComponents` nem outras telas; rodar suíte de relatórios UI e testes de Duplicados/Negociação. |
| Cobertura de exportação (formatos) ausente na 028 | Incluir teste do sheet de formato/confirmação e verificação de que o conteúdo exportado inclui todos os grupos, filtros e 9 colunas. |

## Complexity Tracking

Sem violações da constituição; nenhuma complexidade adicional.
