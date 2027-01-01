# Análise de Consistência (G5): Movimentação em Lote de Exemplares entre Localizações

**Feature**: `041-movimentacao-lote-exemplares`
**Data**: 2026-12-31
**Escopo**: `spec.md`, `plan.md`, `tasks.md`, `data-model.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`, `research.md`, `quickstart.md`, `checklists/requirements.md`, `.specify/memory/constitution.md`
**Modo**: análise documental da elaboração; correções aplicadas somente nos artefatos da própria SPEC (nenhum código, banco, teste ou dado alterado).

## Resultado

- 10 fases, 7 histórias, 73 tarefas (`T001`–`T097`, numeração com lacunas; nenhuma duplicada).
- 62 FR (`FR-801`–`FR-862`; as citações `FR-028` e `FR-091` são referências externas à movimentação individual/SPEC 024), 14 NFR (`NFR-801`–`NFR-814`), 25 BR (`BR-801`–`BR-825`), 34 CA (`CA-801`–`CA-834`), 93 cenários (`T041-001`–`T041-093`) e 14 decisões (`D-041-01`–`D-041-14`).
- Cobertura semântica: 100% dos FR/NFR/BR/CA têm tarefa(s) que os cobrem; 24 IDs transversais não tinham citação literal em `tasks.md` e foram mapeados na nova seção «Rastreabilidade complementar (G5)».
- 6 achados (0 críticos, 0 altos, 2 médios, 4 baixos); todos os documentais foram tratados.

## Achados e tratativas

| ID | Categoria | Severidade | Resumo | Tratativa |
|---|---|---|---|---|
| A1 | Rastreabilidade | Média | `T055` citava `T096` para a atualização dos tópicos de ajuda; a tarefa correta é `T091`. | Corrigido em `tasks.md` (`T055` → `T091`). |
| A2 | Rastreabilidade | Média | Requisitos transversais/de escopo sem citação literal nas tarefas: `FR-808, FR-818, FR-861, FR-862`; `CA-803, CA-809, CA-822`; `BR-801, BR-805, BR-807, BR-814, BR-816, BR-817, BR-820, BR-822, BR-823`; `NFR-802, NFR-803, NFR-806, NFR-807, NFR-808, NFR-809, NFR-814`. | Adicionada a tabela «Rastreabilidade complementar (G5)» em `tasks.md` com as tarefas que cobrem cada ID. |
| A3 | Divergência de regra | Baixa | O fluxo individual atual permite mesma localização com observação (`R.string.exemplar_move_note_required`); a 041 propõe **bloquear** destino = origem real no lote. Não é contradição: a spec separa lote e individual; a escolha está registrada em `D-041-06` | **Resolvido na clarificação de 2026-12-31**: D-041-06 confirmada (opção A — bloquear no lote, com ação para desmarcar; individual inalterado); `spec.md` (BR-804), `data-contract.md` (regra 7) e `ui-contract.md` documentam a diferença e a preservação do individual. |
| A4 | Numeração | Baixa | `tasks.md` tem lacunas de numeração (`T027–T030`, `T038–T040`, `T047–T050`, `T056–T057`, `T065–T070`, `T078–T080`, `T089–T090`) por consolidação de tarefas de teste/UI. | Aceito como está: IDs únicos, sem duplicidade; as lacunas não afetam rastreabilidade (referências usam os IDs existentes). |
| A5 | Precisão de caminhos | Baixa | Em `plan.md`/`tasks.md`, alguns caminhos estão relativos ao módulo/pacote (`feature/locations/...`, `LocationContentsScreen.kt`), com a base definida em «Path Conventions». | Aceito para a elaboração; na implementação, expandir para o caminho completo do repositório. |
| A6 | Referência externa | Baixa | `FR-028`/`FR-091` aparecem em `spec.md` como referência a requisitos da movimentação individual (SPEC 024), não como requisitos da 041. | Documentado aqui; não contabilizados como requisitos da 041. |

## Verificações realizadas (documentais)

- IDs únicos: `T041-001…T041-093` (93), FR 801–862, NFR 801–814, BR 801–825, CA 801–834, D-041-01…14.
- `tasks.md`: todas as tarefas têm arquivo, critério de aceite e teste associado (ou verificação documental nas tarefas de governança/documentação).
- Referências `FR-*` citadas nas tarefas existem na spec; `FR-*` da spec sem citação literal foram mapeados (A2).
- Contratos coerentes entre si e com a spec: `moveMany(requests, toLocationId, note)` com retorno `DomainResult<Int>`; erros `NotFound`/`Validation`/`Blocked`/`StaleWrite`/`Storage`; validações 1–9 na mesma ordem; `InventoryItem.locationId/rowVersion`; `movement` + `history_entry` por exemplar.
- `data-model.md` sem mudança de schema (v9, 37 entidades); nenhuma migração; backup intacto.
- UI: pontos de entrada (botão no detalhe + menu do cartão; sem rota nova; sem Catálogo), seleção resultados × todos, confirmação, textos `location_batch_*`, acessibilidade e classes de janela alinhados a `spec.md` e `plan.md`.
- Nenhuma alteração fora de `specs/041-movimentacao-lote-exemplares/` foi feita nesta elaboração.

## Alinhamento constitucional (v1.3.0)

- Art. I (integridade dos dados): sem violação — transação única, FK, `movement` imutável, `row_version`, nenhuma migração destrutiva, preservação de dados.
- Art. II (modularidade; regra fora da UI): sem violação — validação/execução no repositório/VM; UI sem regra; helper compartilhado; extensão aditiva.
- Art. III (privacidade/segurança): sem violação — offline, sem permissões novas, logs sem dados sensíveis, sem exceção técnica para o usuário.
- Art. IV (usabilidade/idioma/acessibilidade): sem violação — pt-BR, feedback, confirmação, alvos ≥ 48 dp, TalkBack, estado sem depender de cor.
- Art. V (testes/qualidade): sem violação — unidade, Room real isolado, instrumentados, regressão, desempenho medido (NFR-801 provisório), sem resultados fictícios.
- Art. VI (extensão/independência/offline/backup): sem violação — sem dependência nova, backup preservado.
- Art. VII (responsividade): sem violação — classes de janela declaradas na spec e no contrato de UI, barras/insets, testes por classe.
- Anexo B/G5: rastreabilidade FR↔CA↔T↔tarefa nesta análise; sem emenda à Constituição; sem exceção (G.5).

## Decisões

- **Confirmadas em 2026-12-31 (clarificação)**: `D-041-01` acessos (detalhe + menu do cartão, sem Catálogo) · `D-041-04` «Selecionar resultados (N)» × «Selecionar todos (M)» com confirmação sob filtro; «Desmarcar todos» mantém a pesquisa · `D-041-06` bloquear destino = origem real no lote (aviso + ação para desmarcar); individual inalterado · `D-041-10` sem desfazer. Também incorporado em FR-811: no modo de seleção, o toque na linha alterna a seleção (a ficha só abre fora do modo).
- **Aprovadas em bloco em 2026-12-31 (opção A, conforme recomendação)**: `D-041-02` modo de seleção embutido (sem rota nova) · `D-041-03` escopo de `observeContents` · `D-041-05` extensão de leitura `locationId`/`rowVersion` · `D-041-07` extração neutra do campo de destino · `D-041-08` observação única replicada · `D-041-09` sem identificador de lote · `D-041-11` `moveMany` transacional com helper · `D-041-12` estado/execução no VM + reconciliação · `D-041-13` sem dependência/rota nova; ajuda nos tópicos existentes · `D-041-14` metas provisórias de desempenho. **Nenhuma decisão pendente.**

Detalhes e alternativas em `research.md`.

## Observações finais (elaboração)

- Nenhuma implementação, migração, build, teste, commit ou push foi executado na elaboração.
- As decisões D-041-01…D-041-14 estão aprovadas (G2/G3 atendidos em 2026-12-31); a implementação foi autorizada (G6) e executada em 2026-12-31 (ver seção seguinte).

## Revisão de consistência pós-implementação (G5) — 2026-12-31 (T093)

Revisão documental final de `spec` ↔ `plan` ↔ `tasks` ↔ `data-model` ↔ `contracts` ↔ `research` ↔ Constituição v1.3.0
após a implementação e os testes. Nenhum código foi alterado nesta revisão.

### Situação

- Tarefas de código e teste `T001`–`T091` e `T097` concluídas com evidência registrada em `PROGRESSO.md`.
- `T092` (ADR), `T093` (esta revisão), `T094` (execução e registro de testes), `T095` (conferência de restrições) e
  `T096` (pacote da futura AFTC) concluídas em 2026-12-31.
- Sem contradição documental encontrada nesta revisão além das já registradas em A1–A6.

### Conferências

| Item | Resultado | Evidência |
|---|---|---|
| Decisões D-041-01…D-041-14 ↔ implementação | Coerentes: modo embutido sem rota nova (D-041-02), leitura estendida (D-041-05), `LocationTargetField` (D-041-07), observação replicada (D-041-08), sem `batch_id` (D-041-09), `moveMany` transacional com `applyMove` (D-041-11), estado no VM (D-041-12), sem dependência nova (D-041-13), metas provisórias (D-041-14) | `ADR-041`, `PROGRESSO.md` |
| Contratos ↔ código | `ExemplarMoveRequest`/`moveMany`/`InventoryItem.locationId,rowVersion`/strings `location_batch_*`/componente de destino correspondem ao implementado | `contracts/data-contract.md`, `contracts/ui-contract.md` |
| Schema e migração | v9 (`AppDatabase.VERSION = 9`), `AppDatabase` sem alteração, sem migração nova, sem `batch_id` | `git diff` vazio em `AppDatabase.kt`; `LocationBatchIntegrityTest` 2/2 |
| Dependências | Sem alteração em `gradle/libs.versions.toml` nem nos `build.gradle.kts` | `git diff` vazio |
| Movimentação individual preservada | `ExemplarRepository.move` com helper compartilhado; `MoveSheet` com `LocationTargetField` mantendo textos/ordem/opções; testes da ficha e `ExemplarRepositoryTest` verdes | `PROGRESSO.md`; JVM + `ExemplarDetailScreenTest` |
| Rastreabilidade FR↔CA↔T↔tarefa | Mantida; 93 cenários `T041-001`…`T041-093` na matriz AFTC; tabela complementar G5 em `tasks.md` | `tasks.md`; `docs/testes/auditorias/041-movimentacao-lote-exemplares/MATRIZ-TESTES.md` |
| Ajuda contextual e manual | Tópicos existentes e manual atualizados; `HelpContextualCoverageTest` verde; sem rota nova | `PROGRESSO.md`; `HelpSequentialTest` tem falha pré-existente fora do escopo |
| Constituição | Sem alteração; nenhuma violação (Art. I–VII) | `git status`; `ADR-041` |
| ADR | Registrada em `docs/adr-041-movimentacao-lote.md` (R.4) | arquivo criado |
| Pacote AFTC | 93 cenários `PENDENTE`, evidências reaproveitáveis listadas, problemas e retomada em branco | `docs/testes/auditorias/041-movimentacao-lote-exemplares/` |

### Limitações e pendências registradas

- Testes instrumentados executados em emulador headless; duas falhas pré-existentes fora do escopo
  (`SettingsKeyboardFocusDeviceTest`, `HelpSequentialTest`) e `ExemplarDetailResponsiveTest` não
  executado por queda do emulador.
- TalkBack validado por semântica/ações de acessibilidade, sem escuta de áudio.
- T063: morte do processo não simulada.
- AFTC da SPEC 041 apenas preparada (T096); aguarda autorização.
- Nada foi commitado.
