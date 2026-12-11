# Tasks: Auditoria e sincronização da documentação e do manual

**Input**: `specs/020-sincronizar-documentacao/` — [spec.md](./spec.md) · [plan.md](./plan.md) ·
[research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/documentacao.md](./contracts/documentacao.md) · [quickstart.md](./quickstart.md)

**Prerequisites**: spec clarificada (2026-12-09), plano e artefatos de desenho concluídos.

**Organization**: fases por história, na ordem de prioridade da spec. Nenhuma tarefa altera
comportamento do aplicativo; a única saída executável é a regeneração do pacote de ajuda.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: pode rodar em paralelo (arquivos diferentes, sem dependência pendente)
- **[Story]**: US1–US4, conforme a spec
- Caminhos de arquivo explícitos em todas as tarefas

## Path Conventions

- Documentação vigente: `docs/`, `docs/manual/`, `docs/manual/capturas/`
- Artefatos da feature: `specs/020-sincronizar-documentacao/`
- Fonte única da ajuda: `docs/manual/MANUAL_USUARIO_COMPLETO.md`
- Pacote gerado (não versionado): `app/build/generated/manual/assets/manual/`
- Relatório: `docs/auditoria-documentacao-$DATA_ISO.md`, com `DATA_ISO` definido em T001

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Confirmar ambiente e inventário de navegação antes de auditar.

- [x] T001 Confirmar a feature ativa em `.specify/feature.json`, definir `DATA_ISO` como a data da execução (AAAA-MM-DD) e criar `docs/auditoria-documentacao-$DATA_ISO.md` a partir do cabeçalho do contrato em `specs/020-sincronizar-documentacao/contracts/documentacao.md`
- [x] T002 [P] Exportar os destinos reais de `app/src/main/java/br/com/diecastcollector/navigation/AppNavHost.kt` com `./gradlew :app:manualRoutes` e anexar `app/build/generated/manual/routes.txt` ao inventário do relatório
- [x] T003 [P] Registrar a versão auditada (versionName/versionCode e commit) no cabeçalho de `docs/auditoria-documentacao-$DATA_ISO.md`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Base de inventário, observação e método que todas as histórias usam.

**⚠️ CRITICAL**: Nenhuma correção documental começa antes do inventário e da observação das telas.

- [x] T004 [P] Montar o inventário de telas em `docs/auditoria-documentacao-$DATA_ISO.md` (seção “Inventário de telas”), uma linha por destino de `routes.txt`, com tipo, capítulo do manual e tópico de ajuda
- [x] T005 Auditar cada tela do inventário no app instalado e registrar em `docs/auditoria-documentacao-$DATA_ISO.md` título, ações, campos, mensagens e estados vazio/carregando/erro, com uma evidência por tela — **concluída em 10/12/2026**: matriz das 30 telas em §3.5, com 17 telas com carregando e 24 com alguma forma de erro; spinner do Painel e validação do cadastro capturados em `docs/capturas-t024/`; ausências justificadas e limitações em §10
- [x] T006 [P] Conferir `docs/manual/MATRIZ_COBERTURA.md` contra `routes.txt` e registrar telas ausentes, órfãs ou com contagem de elementos divergente como achados preliminares
- [x] T007 [P] Levantar os tópicos de ajuda de `app/src/main/java/br/com/diecastcollector/feature/help/HelpResolver.kt` e mapear tela → tópico → capítulo de `docs/manual/MANUAL_USUARIO_COMPLETO.md`
- [x] T008 Definir em `docs/auditoria-documentacao-$DATA_ISO.md` o método de evidência (tela observada, comando, teste, captura) conforme `specs/020-sincronizar-documentacao/contracts/documentacao.md` §1.3

**Checkpoint**: inventário, observação das telas, matriz e mapa de ajuda prontos para a auditoria.

---

## Phase 3: User Story 1 — Auditar a documentação contra o aplicativo real (Priority: P1) 🎯 MVP

**Goal**: Produzir inventário confiável de divergências, com evidência e classificação.

**Independent Test**: percorrer as telas do app instalado e confrontar com manual, índice e ajuda, obtendo a lista de achados classificados.

- [x] T009 [P] [US1] Auditar `docs/manual/MANUAL_USUARIO_COMPLETO.md` capítulo a capítulo contra as telas observadas e registrar achados com trecho, comportamento real e evidência no relatório
- [x] T010 [P] [US1] Auditar `docs/manual/INDICE_FUNCIONALIDADES.md` e `docs/manual/MATRIZ_COBERTURA.md` contra o inventário e registrar entradas órfãs ou funcionalidades ausentes
- [x] T011 [P] [US1] Auditar a ajuda contextual: para cada tela do inventário, conferir tópico resolvido, elementos citados e rótulos atuais em `docs/manual/MANUAL_USUARIO_COMPLETO.md`
- [x] T012 [P] [US1] Auditar `docs/validacao.md`, `docs/avaliacao-app.md`, `docs/operacao.md`, `docs/matriz-sc-testes.md` e `docs/auditoria-geral-2026-12-04.md` contra o estado atual e registrar divergências
- [x] T013 [P] [US1] Auditar `specs/001`–`019` (status, descrição e pendências) contra o entregue e distinguir requisito não implementado de descrição desatualizada — relatório §5: nenhum requisito no escopo ficou sem implementação; 12 status desatualizados
- [x] T014 [US1] Classificar cada achado como `desatualizado`, `ausente`, `obsoleto`, `contraditorio` ou `correto`, com impacto e evidência, na seção “Achados” de `docs/auditoria-documentacao-$DATA_ISO.md`
- [x] T015 [US1] Publicar em `docs/auditoria-documentacao-$DATA_ISO.md` o resumo quantitativo por classificação e estado final e declarar limitações de cobertura, sem marcar tela não verificada como conforme

**Checkpoint**: US1 entregue — auditoria completa e verificável, mesmo antes das correções.

---

## Phase 4: User Story 2 — Atualizar o manual do usuário (Priority: P1)

**Goal**: Manual, índice, matriz e capturas descrevem exatamente o app auditado, com terminologia única.

**Independent Test**: executar tarefas do manual no app e confirmar nomes, passos e resultados.

- [x] T016 [US2] Corrigir os capítulos afetados em `docs/manual/MANUAL_USUARIO_COMPLETO.md`, preservando as marcações `tela`/`cobre`/`assunto`/`historico`/`elementos` do contrato da spec 012
- [x] T017 [P] [US2] Atualizar `docs/manual/INDICE_FUNCIONALIDADES.md` para cobrir exatamente as funcionalidades descritas no manual, sem entradas órfãs
- [x] T018 [P] [US2] Atualizar `docs/manual/MATRIZ_COBERTURA.md` com uma linha por destino, funcionalidade transversal e entidade, preenchendo status, evidência e observação
- [x] T019 [P] [US2] Refazer em `docs/manual/capturas/` apenas as capturas de telas que mudaram e validar as mantidas contra a versão auditada
- [x] T020 [US2] Preencher o texto alternativo de todas as imagens usadas no manual e registrar em `docs/auditoria-documentacao-$DATA_ISO.md` quais foram mantidas, refeitas ou removidas, com a contagem final e a lista das mantidas validadas
- [x] T021 [P] [US2] Revisar `docs/validacao.md` e `docs/auditoria-geral-2026-12-04.md` para o estado atual, substituindo o conteúdo antigo e linkando as specs que sustentam o novo texto — **atendida pela via aprovada (FR-021)**: nota datada substituída por medição vigente (`validacao.md` §0, `auditoria-geral` §0); texto original preservado
- [x] T022 [P] [US2] Revisar `docs/avaliacao-app.md`, `docs/operacao.md` e `docs/matriz-sc-testes.md` para o estado atual, sem introduzir requisito novo
- [x] T023 [US2] Atualizar `docs/manual/LIMITACOES_DOCUMENTACAO.md` com as limitações e pendências da auditoria
- [x] T024 [US2] Reproduzir no app todos os capítulos alterados (aba, formulário, detalhe e subfluxo) e uma amostra dos capítulos não alterados; conferir passos, títulos, ações e mensagens e registrar a evidência de cada capítulo no relatório — **executada em 10/12/2026**: capítulos 16, 17, 18, 19 e 28 reproduzidos no `hw_test_26` com o APK de HEAD, além da amostra 5, 13–15, 26–27; tabela em §3.4 e capturas em `docs/capturas-t024/`
- [x] T025 [P] [US2] Conferir terminologia e idioma em `docs/manual/MANUAL_USUARIO_COMPLETO.md`, `docs/manual/INDICE_FUNCIONALIDADES.md`, `docs/manual/MATRIZ_COBERTURA.md`, `docs/auditoria-documentacao-$DATA_ISO.md` e `app/src/main/res/values/strings.xml`: nomes de tela e entidades idênticos, pt-BR preservado e identificadores técnicos inalterados; registrar divergências e correções no relatório

**Checkpoint**: US2 entregue — manual, derivados e terminologia sincronizados com o app.

---

## Phase 5: User Story 3 — Sincronizar a ajuda contextual (Priority: P2)

**Goal**: Toda tela alcançável tem tópico de ajuda correspondente ou decisão registrada.

**Independent Test**: abrir a ajuda em cada tela principal e conferir tópico, elementos e caminhos.

- [x] T026 [US3] Corrigir em `docs/manual/MANUAL_USUARIO_COMPLETO.md` os tópicos de ajuda cujos elementos, rótulos ou passos divergem, mantendo a marcação `tela`/`elementos` válida
- [x] T027 [US3] Registrar em `docs/auditoria-documentacao-$DATA_ISO.md` a decisão de `nao_aplicavel` para telas alcançáveis sem tópico aplicável e criar/ajustar capítulo em `docs/manual/MANUAL_USUARIO_COMPLETO.md` para as que precisam de ajuda
- [x] T028 [US3] Rodar `./gradlew :app:generateManualHelp` e `./gradlew :app:verifyManualHelp` e registrar a saída em `docs/auditoria-documentacao-$DATA_ISO.md`
- [x] T029 [US3] Rodar os testes instrumentados de ajuda (`HelpContextualTest`, `HelpSearchTest`, `HelpQuickHelpTest`) e registrar o resultado em `docs/auditoria-documentacao-$DATA_ISO.md`

**Checkpoint**: US3 entregue — ajuda embarcada regenerada e verificada.

---

## Phase 6: User Story 4 — Manter rastreabilidade (Priority: P3)

**Goal**: A próxima mudança sabe quais documentos e testes revisar.

**Independent Test**: partir de uma tela alterada e localizar documentos e testes afetados em uma consulta.

- [x] T030 [P] [US4] Preencher em `docs/auditoria-documentacao-$DATA_ISO.md` o mapa tela → capítulo → tópico de ajuda → teste/evidência, usando o inventário da fase 2 — mapa em §3.3, 30 destinos, 6 sem teste dedicado
- [x] T031 [P] [US4] Atualizar o status e as pendências das specs `specs/001`–`019` afetadas, sem reescrever decisões aprovadas — 13 status reescritos; frases de aprovação e decisões preservadas (§5.1 do relatório)
- [x] T032 [US4] Registrar em `docs/auditoria-documentacao-$DATA_ISO.md` o processo de atualização futura: toda mudança de tela indica capítulo, índice, matriz, captura e tópico de ajuda a revisar
- [x] T033 [US4] Encerrar em `docs/auditoria-documentacao-$DATA_ISO.md` todos os achados como `corrigido`, `historico` ou `pendente`, com motivo, impacto, responsável e condição de conclusão para pendências
- [x] T034 [US4] Linkar `docs/auditoria-documentacao-$DATA_ISO.md` na spec 020 e conferir que o relatório linka as specs e capítulos citados

**Checkpoint**: US4 entregue — rastreabilidade e pendências registradas.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Verificação final sem afrouxar nenhum controle.

- [x] T035 [P] Rodar `./gradlew :tools:manualgen:test` e registrar a saída em `docs/auditoria-documentacao-$DATA_ISO.md`
- [x] T036 [P] Rodar os testes instrumentados das telas cujos capítulos mudaram (`LocationsTest`, `WishlistScreenTest`, `SettingsScreenTest` conforme escopo) e registrar cada comando e resultado em `docs/auditoria-documentacao-$DATA_ISO.md`
- [x] T037 Rodar `./gradlew :app:assembleDebug :app:assembleRelease` com `verifyManualHelp` no caminho e registrar o tamanho dos APKs em `docs/auditoria-documentacao-$DATA_ISO.md`
- [x] T038 Revalidar o contrato de `specs/020-sincronizar-documentacao/contracts/documentacao.md` §7 e corrigir o que falhar, sem marcar item não verificado como concluído
- [x] T039 Revisar `docs/auditoria-documentacao-$DATA_ISO.md` para garantir que resumo e tabelas conferem, que limitações estão declaradas e que nenhuma pendência foi apresentada como concluída

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001–T003)**: começa imediatamente.
- **Foundational (T004–T008)**: depende do Setup; bloqueia todas as histórias.
- **US1 (T009–T015)**: depende do inventário e da observação das telas (T004–T008).
- **US2 (T016–T025)**: depende dos achados da US1.
- **US3 (T026–T029)**: depende da correção do manual na US2.
- **US4 (T030–T034)**: depende de US2 e US3 para registrar o estado final.
- **Polish (T035–T039)**: depende de todas as histórias.

### User Story dependencies

```text
Setup → Foundational → US1 → US2 → US3 → US4 → Polish
```

US1 pode ser entregue sozinha como MVP (auditoria completa sem correções).
US2 e US3 são sequenciais porque a ajuda é gerada do manual.
US4 pode começar em paralelo à reprodução final (T024), mas só encerra após US3.

### Parallel opportunities

- Setup: T002 e T003 em paralelo.
- Foundational: T004, T006 e T007 em paralelo; T005 depende de T004; T008 depende de T004.
- US1: T009–T013 em paralelo (fontes diferentes); T014 e T015 consolidam.
- US2: T017, T018 e T021 em paralelo após T016; T019 depende de T016; T020 depende de T019; T025 depende de T016.
- US3: T026 e T027 em paralelo; T028 depende delas; T029 depende de T028.
- US4: T030 e T031 em paralelo; T032–T034 consolidam.
- Polish: T035 e T036 em paralelo; T037–T039 consolidam.

---

## Implementation Strategy

### MVP First

1. Setup e Foundational.
2. US1 completa (T009–T015): inventário e achados publicados.
3. Parar e validar a auditoria antes de corrigir qualquer texto.

### Incremental Delivery

1. US1 → relatório de auditoria confiável.
2. US2 → manual, índice, matriz, capturas e terminologia sincronizados.
3. US3 → ajuda regenerada e verificada.
4. US4 → rastreabilidade e pendências encerradas.
5. Polish → verificações finais e APKs.

### Notes

- Nenhuma tarefa altera código de produção, banco, navegação ou dependências.
- Toda correção de ajuda começa no manual e termina em `generateManualHelp`/`verifyManualHelp`.
- Falha de verificação não é contornada: o texto ou a captura é corrigido.
