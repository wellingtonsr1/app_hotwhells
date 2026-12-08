# Tasks: Reorganização da tela Ajustes em grupos funcionais

**Input**: `specs/018-reorganizar-ajustes/` · **Data**: 2026-12-08
**Plano**: [plan.md](./plan.md) · **Spec**: [spec.md](./spec.md) ·
**Contrato**: [contracts/ajustes-grupos.md](./contracts/ajustes-grupos.md) ·
**Ordem canônica**: [data-model.md](./data-model.md) §5

Legenda: `[P]` pode rodar em paralelo com outras `[P]` da mesma fase; `[USn]` rastreia a
história. Cada tarefa termina com `app` compilando. Testes são obrigatórios nesta feature
(spec §9).

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: confirmar o inventário e o estado atual antes de mover qualquer cartão.

- [x] T001 Conferir o inventário de `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` contra a spec (11 cartões, 2 avisos, bloco informativo) e registrar a linha de base dos testes de Ajustes (`SettingsScreenTest`, `SettingsResponsiveTest`) antes da mudança. **Evidência**: inventário confirmado; baseline `SettingsScreenTest` 3/3 com 2 falhas por texto duplicado entre aviso de backup e diálogo — corrigido escopando as asserções ao diálogo, sem remover verificações; `SettingsResponsiveTest` 10/10.

**Checkpoint**: inventário confirmado; nenhuma divergência entre spec e código.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: títulos e cabeçalho reutilizável que todas as histórias usam.

**⚠️ CRITICAL**: nenhuma história começa antes desta fase.

- [x] T002 [P] Adicionar os quatro títulos de grupo em `app/src/main/res/values/strings.xml`: "Dados e backup", "Organização da coleção", "Importação e relatórios", "Ajuda, privacidade e informações" (sem alterar nenhuma string existente).
- [x] T003 Criar `SettingsSectionHeader(title: String)` privado em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt`: `Text` com `labelLarge`, `onSurfaceVariant`, `Modifier.semantics { heading() }`, sem `Card` e sem `clickable` (R-01).

**Checkpoint**: cabeçalho compila e não é interativo.

---

## Phase 3: User Story 1 — Dados e backup (Priority: P1) 🎯 MVP

**Goal**: grupo 1 com os três cartões na ordem, avisos condicionais e texto informativo ao final; Aparência isolada no topo.

**Independent Test**: abrir Ajustes e conferir Aparência no topo, "Dados e backup" com os três cartões, avisos condicionais entre eles e o texto, e o texto integral e não clicável.

### Implementation for User Story 1

- [x] T004 [US1] Reordenar `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt`: manter `AppearanceSection` como primeiro item (sem título), inserir `SettingsSectionHeader("Dados e backup")`, depois "Backup e restauração", "Lembrete de backup" e "Dados da coleção"; avisos `BackupWarningCard`/`PhotoMissingCard` depois dos três cartões e antes de `backup_promise_shared` (FR-003, FR-011, FR-012).
- [x] T005 [US1] Garantir em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` que o bloco informativo continua sendo o último elemento do grupo 1, com o mesmo estilo `bodySmall`/`onSurfaceVariant`, sem `clickable` (FR-004, FR-005).

### Tests for User Story 1

- [x] T006 [US1] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsGroupingDeviceTest.kt` com: ordem do grupo 1 (título → 3 cartões → aviso de backup → aviso de fotos → texto), Aparência antes do primeiro título e sem título próprio, texto igual a `backup_promise_shared`, título e descrição de cada um dos 11 cartões iguais às strings atuais (FR-002–FR-005, FR-009, FR-011–FR-013).

**Checkpoint**: US1 testável isoladamente; grupos 2–4 ainda na ordem antiga.

---

## Phase 4: User Story 2 — Organização e importação/relatórios (Priority: P2)

**Goal**: Localizações em "Organização da coleção"; Importar planilha antes de Relatórios em "Importação e relatórios".

**Independent Test**: abrir Ajustes e localizar os dois grupos, executando cada cartão.

### Implementation for User Story 2

- [x] T007 [US2] Inserir `SettingsSectionHeader("Organização da coleção")` e mover `Localizações` para ele em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` (FR-006).
- [x] T008 [US2] Inserir `SettingsSectionHeader("Importação e relatórios")` e posicionar "Importar planilha" antes de "Relatórios" em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` (FR-007).

### Tests for User Story 2

- [x] T009 [US2] Acrescentar a `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsGroupingDeviceTest.kt` a ordem e os callbacks dos grupos 2 e 3: `onLocations`, `onImport`, `onReports`, cada um disparado pelo cartão correto (FR-006, FR-007, FR-010).

**Checkpoint**: US1 e US2 verdes; grupo 4 ainda na ordem antiga.

---

## Phase 5: User Story 3 — Ajuda, privacidade e informações (Priority: P3)

**Goal**: grupo 4 com Diagnóstico, Ajuda e Manual, Política de privacidade e Sobre o app, nessa ordem.

**Independent Test**: abrir Ajustes e executar os quatro cartões do último grupo.

### Implementation for User Story 3

- [x] T010 [US3] Inserir `SettingsSectionHeader("Ajuda, privacidade e informações")` antes de `DiagnosticsSection` e reordenar os cartões para Diagnóstico → Ajuda e Manual → Política de privacidade → Sobre o app em `app/src/main/java/br/com/diecastcollector/feature/settings/SettingsScreen.kt` (FR-008, FR-011).

### Tests for User Story 3

- [x] T011 [US3] Acrescentar a `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsGroupingDeviceTest.kt` a ordem do grupo 4 e os callbacks `onHelp`, `onPrivacy`, `onAbout`, além de verificar que Diagnóstico mantém a exportação e não navega (FR-008, FR-010, FR-011).

**Checkpoint**: as três histórias verdes de forma independente.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: acessibilidade, responsividade, temas e regressão exigidos pela spec §9.

- [x] T012 [P] Ajustar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsScreenTest.kt` para a nova ordem (rolagem até "Sobre o app" e "Política de privacidade"), sem remover asserções de conteúdo ou callback.
- [x] T013 Verificar em `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsGroupingDeviceTest.kt` a semântica de `heading()` nos quatro títulos, na ordem, e a ausência de `clickable` neles (FR-009, SC-010).
- [x] T014 [P] Acrescentar a `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsResponsiveTest.kt` a verificação das classes compacta (411 dp), média (700 dp) e paisagem compacta (640×360 dp) com os quatro grupos presentes, sem rolagem horizontal e com alvos ≥ 48 dp; conferir fonte 200% sem truncamento (FR-014, FR-018, SC-006, V.10).
- [x] T015 Conferir tema claro e escuro das seções e do bloco informativo (contraste ≥ 4,5:1) e registrar capturas e tamanhos usados em `docs/validacao.md` (FR-015, FR-018, SC-008).
- [x] T016 Rodar `:app:testDebugUnitTest`, `:app:connectedDebugAndroidTest` (Ajustes e `NavigationBarTest`) e `:app:lintDebug`; confirmar 0 testes removidos/ignorados, barra inferior com itens/rótulos/estados/destinos inalterados e atualizar o checklist desta spec (FR-016, FR-017, SC-005).
- [x] T017 [P] Criar `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsKeyboardFocusDeviceTest.kt` com teclado/D-pad: percorrer os cartões e o botão de exportar do Diagnóstico na ordem visual, confirmar foco, títulos sem foco, ausência de armadilha e retorno do foco ao cartão de origem ao fechar o diálogo do lembrete (FR-019, SC-011, IV.6). **Evidência**: 2/2 aprovados no app real (API 36); o host sintético do `createComposeRule` não recebe foco de entrada, por isso a travessia roda em `createAndroidComposeRule<MainActivity>` com instalação limpa. Foco visível conferido nas capturas de `docs/validacao.md`.

---

## Dependencies & Execution Order

| Bloco | Depende de |
|---|---|
| T002, T003 | T001 |
| T004, T005 | T002, T003 |
| T006 | T004, T005 |
| T007, T008 | T004 (grupo 1 já reposicionado) |
| T009 | T007, T008 |
| T010 | T008 |
| T011 | T010 |
| T012–T017 | T006, T009, T011 |

Histórias são sequenciais na composição (mesmo arquivo), mas cada uma tem checkpoint
testável. Tarefas `[P]` tocam arquivos diferentes.

## Parallel Execution Examples

```text
# Fase 2: strings e cabeçalho em arquivos diferentes
T002 (strings.xml)  |  T003 (SettingsScreen.kt)

# Fase 6: testes independentes
T012 (SettingsScreenTest.kt)  |  T014 (SettingsResponsiveTest.kt)  |  T017 (SettingsFocusDeviceTest.kt)
```

## Implementation Strategy

**MVP**: T001–T006 — grupo de backup correto com avisos e texto, Aparência no topo e prova
instrumentada. Entrega a maior parte do valor de UX e já valida a mecânica de cabeçalhos.

**Incrementos**: depois, T007–T009 (organização/importação) e T010–T011 (ajuda/privacidade);
fechar com T012–T017 para acessibilidade, responsividade, foco/teclado e regressão.

## Format Validation

Todas as tarefas seguem `- [ ] Tnnn [P?] [USn?] descrição com caminho`; tarefas de setup e
polish não têm rótulo de história.

---

## Phase 7: Emenda visual (2026-12-08)

Aprovada depois da entrega inicial; preserva requisitos, textos, callbacks e destinos.

- [x] T018 Tornar cada grupo um cartão único com divisórias e linhas com ícone, chevron e alvo de 56 dp em `SettingsScreen.kt`, preservando Aparência, Diagnóstico e avisos (FR-001–FR-019, R-10). **Evidência**: `SettingsGroupCard`, `SettingsDivider`, `SettingsRow(icon, showChevron)`; Diagnóstico dentro do cartão do grupo 4.
- [x] T019 Dar ícone e acento de cor por grupo ao cabeçalho, com cores por tema e contraste ≥ 4,5:1 (FR-009, SC-010, R-10). **Evidência**: `GroupAccent` claro/escuro; contrastes 5,72–7,04:1 no claro e 9,31–12,18:1 no escuro (`docs/validacao.md`).
- [x] T020 Revalidar testes de ordem, callbacks, responsividade, foco/teclado e capturas nos dois temas (FR-014, FR-019, SC-006, SC-011). **Evidência**: Ajustes 21/21; `SettingsKeyboardFocusDeviceTest` 2/2 no app real; capturas refeitas em `docs/validacao.md`.
