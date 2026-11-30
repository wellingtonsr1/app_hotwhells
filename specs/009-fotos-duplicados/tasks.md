# Tasks: Fotografias na tela Duplicados

**Input**: Design documents from `specs/009-fotos-duplicados/`

**Prerequisites**: plan.md, spec.md

**Tests**: testes de consulta incluídos por serem o critério verificável da origem da foto.

**Organization**: a feature é uma única fatia de apresentação (US1 com US2/US3 como comportamento do mesmo cartão); as tarefas são ordenadas pela dependência de dados.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes)
- **[Story]**: US1 (foto principal), US2 (sem foto), US3 (responsividade/tema)

## Phase 1: Projeção de dados

- [X] T701 [US1] Adicionar `primaryPhotoPath: String? = null` a `DuplicateGroup` em `core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/DuplicateModels.kt`
- [X] T702 [US1] Adicionar a coluna `primary_photo_path` e a subconsulta de prioridade do Catálogo a `DuplicateDao.observeDuplicates()` em `core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/DuplicateDao.kt`
- [X] T703 [US1] Propagar `first.primaryPhotoPath` para o `DuplicateGroup` em `core/data/src/main/kotlin/br/com/diecastcollector/data/repository/DuplicateRepositories.kt`

## Phase 2: Apresentação

- [X] T704 [US1] Exibir `ItemThumbnail` à esquerda e identificação/contagem à direita em `DuplicateGroupCard` em `app/src/main/java/br/com/diecastcollector/feature/duplicates/DuplicatesScreen.kt`
- [X] T705 [US2] Reutilizar o marcador neutro de `ItemThumbnail` para grupo sem foto ou arquivo inválido (nenhuma alteração adicional necessária)
- [X] T706 [US1] Descrever a miniatura para leitor de tela com modelo e cor em `DuplicatesScreen.kt`
- [X] T707 [US3] Preservar a grade adaptativa (`AdaptiveGrid` 320 dp) e o texto com `weight(1f)` para não sobrepor em telas estreitas

## Phase 3: Verificação

- [X] T708 [US1] Teste `grupo carrega a foto principal da variante` em `core/data/src/test/kotlin/br/com/diecastcollector/data/repository/DuplicateQueryTest.kt`
- [X] T709 [US2] Teste `grupo sem foto fica com caminho nulo` em `DuplicateQueryTest.kt`
- [X] T710 [US1] Compilar `:app:compileDebugKotlin` e executar `:core:data:testDebugUnitTest --tests DuplicateQueryTest`
- [X] T711 [US3] Confirmar que `DuplicatesContent` continua compilando para os testes de responsividade existentes (`DuplicatesResponsiveTest`)
- [X] T712 [US3] Executar no emulador `hw_test` (API 36) `DuplicatesResponsiveTest`, `DuplicatesFlowTest` e `DuplicatesUnchangedTest` — 5 testes, 0 falhas

## Dependencies & Execution Order

- T701 → T702 → T703 (projeção e consulta antes do mapeamento)
- T703 → T704/T706/T707 (Composable consome a projeção)
- T708/T709 dependem de T702/T703
- T710/T711 verificam o conjunto

## Notes

- Nenhuma migração de banco foi criada; a foto já existe em `photo`.
- Nenhuma regra de identificação de duplicados foi tocada.
- Testes instrumentados de UI executados no emulador `hw_test` (API 36): 5/5 verdes, incluindo responsividade, fluxo de negociação e preservação de duplicados.
