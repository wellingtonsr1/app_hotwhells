# Implementation Plan: Sistema visual e padronização dos elementos interativos

**Branch**: `022-padronizar-elementos-interativos` | **Date**: 2026-12-12 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/022-padronizar-elementos-interativos/spec.md` (esclarecida em 2026-12-12)

## Summary

Dar um peso visual único a cada ação do aplicativo, sem tocar em comportamento: classificar cada ação em principal, secundária, destrutiva, complementar ou contextual; escolher o componente Material 3 da categoria; e aplicar o padrão por componentes compartilhados em `core/ui`, não por estilo copiado em cada tela.

Abordagem técnica:

1. **Catálogo de categoria em `core/ui`**: um enum `ActionEmphasis` e um composable único de ação (`AppActionButton`) que traduz categoria → `Button`, `FilledTonalButton`, `OutlinedButton` ou `TextButton`. Nenhuma tela escolhe cor ou forma diretamente.
2. **Ações de cartão**: evoluir `AdaptableCardActions` para receber a categoria por ação (`CardAction.emphasis`), com padrão compatível. «Comprei» tonal, demais com contorno, destrutiva com contorno e rótulo em `error`. A regra atual de virar menu de três pontos quando não couber continua igual.
3. **Destrutivas**: um único ponto decide o vermelho; nenhuma tela pinta `error` à mão. A barra de diálogo continua `TextButton`, com o texto da ação destrutiva em `error`.
4. **Elementos que não são botão**: manter o componente próprio (chip, campo, aba, menu) e corrigir só o que falta — descrição semântica de ícone, indicação de toque em cartão, alvo de 48 dp.
5. **Entrega em três etapas** (spec §2.3): componente de cartão e consumidores; telas com mais ações em texto; varredura final com capturas e matriz.
6. **Sem dependência nova, sem mudança de dados, sem mudança de `onClick`**: a migração é de apresentação. Cada etapa fecha com os testes instrumentados das telas que toca verdes.

## Technical Context

**Language/Version**: Kotlin 2.1.0, JVM 17

**Primary Dependencies**: Jetpack Compose (BOM do projeto) + Material 3; componentes internos de `core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/`; **nenhuma dependência nova**

**Storage**: N/A — a SPEC não altera banco, schema nem dados; nenhuma migração

**Testing**: Compose UI Test instrumentado (`app/src/androidTest`), testes JVM de ViewModel já existentes, revisão de código para cor e semântica

**Target Platform**: Android API 26+, `compileSdk`/`targetSdk` 36, offline

**Project Type**: aplicativo Android multi-módulo (`:app`, `:core:domain`, `:core:data`, `:core:ui`)

**Performance Goals**: nenhuma regressão mensurável na abertura das telas tocadas; o padrão não adiciona consulta, laço ou trabalho por item

**Constraints**: sem rede, sem permissão nova, sem dependência nova, sem mudar identidade visual (Art. VII.9), sem mudar rótulos aprovados, sem mudar regra de negócio (FR-4027)

**Scale/Scope**: 36 telas, 154 `TextButton`, 32 `Button`, 23 `OutlinedButton`, 32 `IconButton`, 31 `FilterChip`; 1 componente compartilhado novo e 1 evoluído; ~25 arquivos de tela na etapa 2; 12 cenários de teste

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Princípio | Verificação | Status |
|---|---|---|
| I — integridade dos dados | Nenhuma tabela, campo, migração ou escrita. A mudança é de apresentação | Passa |
| II.1–II.4 — módulos e fronteiras | O padrão vive em `:core:ui`; `:app` só consome. Dependência `:app → :core:ui` já existe | Passa |
| II.5 — reutilização antes de duplicar | Um componente de ação e um componente de ações de cartão; nenhuma cópia de estilo por tela (FR-4024) | Passa |
| II.6 — regra testável sem tela | A tradução categoria → estilo fica em função pura, testável em JVM | Passa |
| IV.1 — pt-BR | Rótulos atuais preservados; nenhum texto novo sem revisão | Passa |
| IV.4 — feedback de operação | Estados habilitado/desabilitado/carregando mantidos e verificados (FR-4016/FR-4017) | Passa |
| IV.5 / VII.10 — 48 dp e 360 dp | Alvo de toque mínimo verificado por teste (FR-4019, T07) | Passa |
| IV.6 / VII.10 — acessibilidade AA | Contraste e descrição semântica verificados (FR-4011, FR-4021, T08, T09) | Passa |
| IV.9 — destrutiva com confirmação | A SPEC não cria confirmação nova nem remove existente (RN-402). **Item de auditoria**: se a etapa 2 achar ação destrutiva sem confirmação, ela é registrada e tratada na spec antes de mudar | Passa com ressalva registrada |
| V.1–V.4 — conclusão exige teste | Cada etapa fecha com testes verdes; nenhum teste afrouxado (FR-4028) | Passa |
| V.10 / VII.14 — classes de janela | Teste em 360 dp, tablet/dobrável, paisagem e fonte 200% (T10) | Passa |
| VII.9 — identidade visual preservada | Só papéis de cor do tema; nenhuma paleta ou tipografia nova (D-05, NFR-402) | Passa |
| VII.11 — sem mudar regra | `onClick`, `enabled`, navegação e validações intactos (FR-4027) | Passa |
| VII.13 — arquitetura preservada | Sem reestruturar domínio, banco ou navegação | Passa |
| Restrições técnicas / proibições | Sem dependência nova (FR-4026); sem remover funcionalidade (FR-4029); sem declarar conclusão sem evidência | Passa |

Nenhuma violação. `Complexity Tracking` não se aplica. A única ressalva (IV.9) é item de auditoria, não mudança de escopo.

## Project Structure

### Documentation (this feature)

```text
specs/022-padronizar-elementos-interativos/
├── plan.md                         # este arquivo
├── research.md                     # Phase 0
├── data-model.md                   # Phase 1 (conceitual: categorias, estilos, inventário)
├── quickstart.md                   # Phase 1 (como validar)
├── contracts/
│   ├── ui-action-contract.md       # categoria → componente, estados, acessibilidade
│   └── screen-inventory.md         # inventário medido das telas
├── checklists/requirements.md
├── spec.md
└── tasks.md                        # /speckit-tasks
```

### Source Code (repository root)

```text
core/ui/src/main/kotlin/br/com/diecastcollector/ui/
├── components/
│   ├── AdaptableCardActions.kt      # evolui: categoria por ação (etapa 1)
│   ├── AppActionButton.kt           # novo: ação com categoria (etapa 1)
│   ├── FlowChipGroup.kt             # mantido
│   └── ...                          # demais componentes mantidos
└── theme/Theme.kt                   # mantido: papéis de cor do Material 3

app/src/main/java/br/com/diecastcollector/
├── feature/wishlist/WishlistScreen.kt        # etapa 1 (consumidor de cartão)
├── feature/catalog/CatalogScreen.kt          # etapas 1 e 2
├── feature/locations/LocationsScreen.kt      # etapa 2 (12 TextButton)
├── feature/duplicates/NegotiationScreen.kt   # etapa 2 (9)
├── feature/help/HelpHubScreen.kt             # etapa 2 (9)
├── feature/catalog/ExemplarDetailScreen.kt   # etapa 2 (8)
├── feature/catalog/VariantFormScreen.kt      # etapa 2 (8)
├── feature/settings/DataControlScreen.kt     # etapa 2 (8)
├── feature/photoeditor/PhotoEditorScreen.kt  # etapa 2 (7)
├── feature/organization/CollectionDetailScreen.kt # etapa 2 (7)
└── feature/...                               # demais telas: etapa 3

app/src/androidTest/java/br/com/diecastcollector/
├── ui/AppActionContractTest.kt      # novo (etapa 1): categoria → componente e toque
└── ...                              # suítes existentes de cada tela
```

**Structure Decision**: aplicativo Android multi-módulo já existente. A mudança entra em `:core:ui` (componente e regra) e em `:app` (uso nas telas). Nenhum módulo novo. `:core:ui` não ganha dependência de domínio nem de dados.

## Phases

### Phase 0 — Research (research.md)

- Componente Material 3 por categoria, com o vocabulário disponível no Compose do projeto.
- Como passar a categoria numa lista de ações de cartão sem quebrar as chamadas atuais.
- Como garantir o vermelho só em destrutiva com um único ponto de decisão.
- Como medir alvo de toque, contraste e descrição semântica nos testes.
- Ordem de entrega e o que verificar em cada etapa.

### Phase 1 — Design (data-model.md, contracts/, quickstart.md)

- Modelo conceitual: categoria de ação, padrão de ação, inventário de telas.
- Contrato de UI: tabela categoria → componente → estados → rótulos.
- Inventário medido por tela e etapa de entrega.
- Guia de validação: comandos, telas e o que deve ser visto.

### Phase 2 — Tasks (`/speckit-tasks`)

Quebra em tarefas por etapa, com teste antes ou junto da mudança de cada tela.

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Mudar `onClick` por acidente ao trocar componente | O componente recebe `onClick`/`enabled` e repassa; teste T04 confere o callback em cada tela tocada |
| Duas ações principais na mesma tela | Varredura da etapa 2 com a regra FR-4004 e captura antes/depois |
| Contraste ruim do vermelho no tema escuro | Usar `colorScheme.error` e `errorContainer` do tema; teste de contraste nos dois temas (T09) |
| Regressão nos testes instrumentados já frágeis no emulador | Rodar a classe da tela depois de cada mudança; registrar falha ambiental separada de falha da mudança |
| Rótulo cortado em fonte 200% | O menu de três pontos continua como saída; teste T10 |
| Mudança de texto quebrar ajuda contextual | Rótulos atuais preservados; se um rótulo mudar, a ajuda acompanha na mesma tarefa (FR-4030) |
