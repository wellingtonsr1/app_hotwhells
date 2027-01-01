# Progresso — Elaboração da SPEC 041

**Feature**: `041-movimentacao-lote-exemplares` · **Registro**: 2026-12-31 · **Fase**: elaboração da SPEC concluída; **implementação NÃO iniciada**

## Situação atual

**ESPECIFICAÇÃO, PESQUISA, MODELO, CONTRATOS, PLANO, TAREFAS E ANÁLISE ELABORADOS — DECISÕES D-041-01…D-041-14 APROVADAS EM 2026-12-31 — IMPLEMENTAÇÃO INICIADA E EM ANDAMENTO (RETOMADA DE 2026-12-31; VER SEÇÃO «IMPLEMENTAÇÃO — RETOMADA 2026-12-31»)**

- Tarefa desta etapa: exclusivamente elaborar a SPEC e a documentação correspondente (pedido 041; seção 51), sem implementar código.
- Numeração verificada: `041-movimentacao-lote-exemplares` livre (última SPEC: 040).
- Nenhum código, teste, banco, migração, dependência, build, SPEC anterior, Constituição, branch ou commit foi alterado.

## O que foi analisado (somente leitura)

- Constituição v1.3.0 (Art. I–VII, R.4/R.5/R.8/R.14/R.16, portões G1–G6, classes de janela); padrão Spec Kit das specs 039/040; `AGENTS.md`/`specs/AGENTS.md`.
- Localizações/exemplares: `LocationModels.kt`, `LocationMappers.kt`, `InventoryDao.kt` (`observeContents`), `LocationRepositoryImpl`, `LocationsScreen/ViewModel`, `LocationContentsScreen/ViewModel`, `LocationEntity`, `ExemplarEntity`, `MovementEntity`.
- Movimentação individual: `ExemplarRepository`/`ExemplarRepositoryImpl.move`, `ExemplarDetailScreen/ViewModel` (`onMove`, `MoveSheet`), regra de mesma localização (`exemplar_move_note_required`).
- Persistência/integração: `AppDatabase` (VERSION 9, 37 entidades), `DatabaseSchema`, transações, backup (`data/diecast.db` inclui `location`/`movement`), relatórios, anúncios/negociações/financeiro/comprovantes, etiquetagem (`LabelSelectionScreen`/`LabelsViewModel`), ajuda (`HelpContextualCoverageTest`, 36 telas), manual (`specs/002-manual-usuario`), `strings.xml`, `AppNavHost`.
- Resumo dos achados: em `research.md` (10 fatos confirmados).

## Arquivos criados nesta elaboração (somente em `specs/041-movimentacao-lote-exemplares/`)

| Arquivo | Conteúdo |
|---|---|
| `spec.md` | contexto, clarificações, 7 histórias, casos de borda, FR-801…FR-862, NFR-801…NFR-814, entidades/estados, BR-801…BR-825, CA-801…CA-834, cenários T041-001…T041-093, riscos R-041-01…R-041-11, dependências/fora de escopo, decisões aprovadas, rastreabilidade, procedência |
| `research.md` | base analisada, fatos, decisões D-041-01…D-041-14 (recomendação, alternativas, impactos), riscos, encaminhamento |
| `data-model.md` | modelo existente reutilizado, extensão de leitura (`locationId`/`rowVersion`), transação `moveMany`, invariantes I-041-01…I-041-09, backup/migração (sem mudança) |
| `contracts/ui-contract.md` | pontos de entrada, modo de seleção, fluxo, estados, textos `location_batch_*`, mensagens/erros, acessibilidade, classes de janela, testes de UI |
| `contracts/data-contract.md` | `ExemplarMoveRequest`, `ExemplarRepository.moveMany`, leitura estendida, tabela de validações 1–9 e erros, transação, contrato de VM, compatibilidade, testes |
| `plan.md` | summary, contexto técnico, Constitution Check, estrutura, integração por módulo, estratégia de testes, riscos, entregáveis |
| `quickstart.md` | comandos previstos, roteiro manual em AVD com dados fictícios, critérios de sucesso |
| `tasks.md` | 10 fases, 73 tarefas T001…T097 com arquivo/critério/teste, dependências, matriz de rastreabilidade e rastreabilidade complementar G5 |
| `checklists/requirements.md` | checklist de qualidade preenchido; decisões aprovadas; aguarda autorização de implementação |
| `analysis.md` | análise G5, achados e tratativas, alinhamento constitucional, decisões aprovadas |
| `PROGRESSO.md` | este registro |

## Decisões

- **Confirmadas em 2026-12-31 (clarificação)**:
  - **D-041-01**: acessos pelo botão no detalhe + item no menu do cartão; **sem** ponto novo no Catálogo.
  - **D-041-04**: «Selecionar resultados (N)» marca só os visíveis; «Selecionar todos (M)» marca todo o escopo e pede confirmação quando há filtro; «Desmarcar todos» limpa a seleção e mantém a pesquisa.
  - **D-041-06**: bloquear destino = origem real no lote (aviso + ação para desmarcar os que já estão no destino); o individual permanece como está (mesma localização aceita com observação).
  - **D-041-10**: sem desfazer nesta versão (melhoria futura).
- **Aprovadas em bloco em 2026-12-31 (conforme recomendação — opção A)**:
  - **D-041-02**: modo de seleção embutido na tela de conteúdo (sem rota nova); argumento opcional `mover=true`.
  - **D-041-03**: escopo de exemplares e sublocalizações (manter `observeContents`; origem real por linha).
  - **D-041-05**: estender `InventoryItem`/`InventoryRow`/`observeContents` com `locationId`/`rowVersion` (defaults; sem schema novo).
  - **D-041-07**: extração neutra do campo de destino do sheet individual; caminho hierárquico no lote.
  - **D-041-08**: observação única replicada em cada `movement.note`; não sobrescreve `exemplar.notes`.
  - **D-041-09**: sem identificador de lote/coluna/tabela/migração (v9).
  - **D-041-11**: `ExemplarRepository.moveMany` em transação única com helper compartilhado e erros tipados.
  - **D-041-12**: estado/execução no `LocationContentsViewModel`, resultado via Flow, mensagem após sucesso, reconciliação.
  - **D-041-13**: sem dependência nova; ajuda contextual/manual nos tópicos existentes.
  - **D-041-14**: metas provisórias de desempenho (NFR-801), a medir e registrar.
- **Status**: todas as decisões D-041-01…D-041-14 aprovadas em 2026-12-31; nenhuma pendente.

## Riscos registrados (ver `spec.md`)

- R-041-01 regressão da movimentação individual (impeditivo; mitigação: extração neutra + testes).
- R-041-02 comportamento de pesquisa/lista divergente (reusar componentes/predicado).
- R-041-03 leitura estendida (defaults + testes).
- R-041-04 rota/tela nova quebrar `HelpContextualCoverageTest`/navegação (D-041-02 aprovada: modo embutido, sem rota nova).
- R-041-05 ambiguidade de «selecionar todos»/seleção oculta (ações distintas, confirmação).
- R-041-06 divergência origem=destino com o individual (D-041-06 aprovada: bloquear no lote; individual mantido).
- R-041-07 desempenho com 1.000 exemplares (uma transação; medir).
- R-041-08 concorrência/morte do app (transação + `row_version` + rollback).
- R-041-09 backup/restauração ou relatórios (regressão; testes).
- R-041-10 destino com nomes semelhantes (caminho hierárquico no seletor).
- R-041-11 seleção restaurada após morte do processo (reconciliação; bloquear avanço até revisão).

## Bloqueios e pendências

- **Bloqueio**: aguardar autorização expressa para implementar (G6). Sem isso, nenhuma tarefa de código deve ser executada. Decisões (G2/G3) aprovadas em 2026-12-31.
- Pendências documentais: nenhuma identificada na revisão G5 (`analysis.md`).
- Pendências de validação: execução de testes, medições e futura AFTC somente após a implementação (não executadas nesta fase).

## Próxima ação recomendada

1. Aprovar as decisões — **concluído em 2026-12-31**: D-041-01…D-041-14 aprovadas.
2. Autorizar expressamente a implementação (Fase 2 → T002 em diante; T001 concluída).
3. Na implementação: seguir `tasks.md` na ordem das fases, registrar evidências e atualizar este `PROGRESSO.md`.

## Clarificações (speckit-clarify) — 2026-12-31

Sessão executada com a skill `speckit-clarify`. O script `check-prerequisites.ps1` não rodou (sem `pwsh`); caminhos obtidos diretamente da feature em foco (041). Sem `.specify/extensions.yml` (nenhum hook).

Perguntas e respostas registradas em `spec.md` > `## Clarifications` > `### Session 2026-12-31`:

1. Destino igual à origem real no lote → **bloquear no lote**; individual inalterado (D-041-06).
2. Pontos de acesso → **detalhe + menu do cartão**; sem Catálogo (D-041-01).
3. «Selecionar todos (M)» com pesquisa ativa → **todo o escopo, com aviso e confirmação**; «Selecionar resultados (N)» só os visíveis (D-041-04).
4. Desfazer → **não incluir** nesta versão (D-041-10).
5. Toque no exemplar no modo de seleção → **alternar a seleção** (a ficha só abre fora do modo) — incorporado em FR-811.

Arquivos atualizados pela clarificação: `spec.md` (Status, Clarifications, FR-811, BR-804, Decisões pendentes), `research.md` (status de D-041-01/04/06/10), `contracts/ui-contract.md` (ação «Desmarcar exemplares já no destino» obrigatória), `analysis.md`, `checklists/requirements.md` (revalidado; sem mudança de estado) e este `PROGRESSO.md`.

## Planejamento (speckit-plan) — 2026-12-31

Skill `speckit-plan` executada sobre a feature 041. O script `setup-plan.ps1` não rodou neste ambiente (não há `pwsh`; `.specify/feature.json` aponta para a SPEC 038 — não usar). Caminhos usados: os da feature em foco (041). Sem `.specify/extensions.yml` (nenhum hook).

- `plan.md` revisado e alinhado ao template oficial: cabeçalho (Branch/Date/Spec/Input), Technical Context (Language/Version, Primary Dependencies, Storage, Testing, Target Platform, Project Type, Performance Goals, Constraints, Scale/Scope), Constitution Check + re-check pós-Fase 1, Structure Decision, Complexity Tracking (sem violações), títulos Phase 0/Phase 1.
- Status das decisões atualizado: D-041-01, 04, 06 e 10 confirmadas; D-041-02, 03, 05, 07, 08, 09, 11, 12, 13 e 14 pendentes.
- Artefatos da Fase 0/1 conferidos: `research.md` (sem `NEEDS CLARIFICATION`), `data-model.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`, `quickstart.md`.
- Nenhum código, banco, dependência ou teste alterado; nada commitado.

## Ajustes pós-clarificação (FR-811 e rastreabilidade) — 2026-12-31

- `contracts/ui-contract.md`: toque na linha no modo de seleção explicitado (alterna a seleção só daquele exemplar e **não** abre a ficha; a ficha só abre no estado normal), na tabela de estados, na seção da linha e nos testes de UI previstos; referência a FR-811 e à clarificação de 2026-12-31.
- `tasks.md`: T001 reduzida às 10 decisões ainda pendentes; T015 com a ação obrigatória «Desmarcar exemplares já no destino» (D-041-06); T017, T024, T025 e T052 com o toque na linha (FR-811); matriz de rastreabilidade e tabela complementar atualizadas; nota de clarificação adicionada.
- Coerência pós-clarificação: `contracts/data-contract.md` (status de D-041-06), `analysis.md` (achado A3 resolvido) e `checklists/requirements.md` (observações atualizadas; item de aprovação continua aberto).
- `quickstart.md`: roteiro atualizado com o toque na linha (modo de seleção alterna e não abre a ficha; fora do modo abre a ficha) e as regras confirmadas (D-041-01, D-041-04, D-041-06 e D-041-10) nos itens 1, 2, 3, 5, 7, 8, 12 e nos critérios de sucesso.
- Nenhum código, banco, dependência ou teste alterado; nada commitado.

## Aprovação das decisões (2026-12-31)

O responsável aprovou em bloco as decisões restantes **D-041-02, D-041-03, D-041-05, D-041-07, D-041-08, D-041-09, D-041-11, D-041-12, D-041-13 e D-041-14**, conforme a recomendação de `research.md` (opção A). Com isso, **todas as decisões D-041-01…D-041-14 estão aprovadas** (G2/G3 atendidos).

Documentos atualizados: `spec.md` (Status, Clarifications, R-041-04/R-041-06, entidade Item de inventário, seção Decisões), `research.md` (Status geral e de cada decisão, Encaminhamento), `plan.md` (Status, Stack decisions, Constitution Check, Phase 0, Entregáveis), `data-model.md`, `contracts/ui-contract.md`, `contracts/data-contract.md`, `quickstart.md`, `checklists/requirements.md`, `tasks.md` (Status, aviso, T001 concluída, nota de clarificação), `analysis.md` e este `PROGRESSO.md`.

- Nenhum código, banco, migração, dependência ou teste foi alterado.
- A implementação **não** foi iniciada; aguarda autorização expressa (G6).
- Nada foi commitado.

## Observações de continuidade

- Trabalho em `specs/041-movimentacao-lote-exemplares/` não foi commitado (não solicitado).
- Alterações não relacionadas já existentes no working tree (docs auditoria 038/040, `AdEditorScreen.kt`, `AdsImageWriter.kt`, imagens/zip) **não fazem parte** desta elaboração e não foram tocadas.
- Retomada: ler este arquivo, `analysis.md` e as decisões aprovadas em `research.md` antes de qualquer nova etapa.

## Implementação — retomada 2026-12-31

Autorização: pedido do responsável («continue a implementação da spec»). Base de partida já
presente no working tree (sem commit): T002, T004–T008, T010–T011, T031–T032, T041, T044,
T058–T059 e parte de T015/T016/T064 (domínio, dados, `LocationBatchRules`, `LocationContentsViewModel`
e strings). Esta retomada completou o fluxo e corrigiu a compilação.

### Arquivos modificados/criados nesta retomada

- `app/.../feature/locations/LocationBatchRules.kt` — tipos `SelectedItem`, `BatchOrigin`,
  `LocationOption` tornados públicos (expostos pelo `LocationContentsUiState`).
- `app/.../feature/locations/LocationContentsViewModel.kt` — corrigido `item.rowVersion` em `withItems`.
- `app/.../feature/locations/LocationContentsScreen.kt` — UI completa do modo de seleção:
  ação «Mover exemplares», linhas com checkbox/toggleable, barra de ações (selecionar
  resultados/todos, desmarcar), barra inferior fixa (contagem + botão), diálogos de
  destino/observação, confirmação (origem única/múltiplas), selecionar todos com filtro,
  descarte por voltar/BackHandler, snackbar e avisos de validação.
- `app/.../ui/components/LocationTargetField.kt` — componente neutro do campo de destino (D-041-07).
- `app/.../feature/catalog/ExemplarDetailScreen.kt` — `MoveSheet` usa `LocationTargetField`
  (mesmos textos, ordem e opções do individual).
- `app/.../feature/locations/LocationsScreen.kt` — item «Mover exemplares» no menu do cartão.
- `app/.../navigation/AppNavHost.kt` — `RouteArgs.MOVER`, rota `locations/{locationId}?mover={mover}`
  (default `false`), `routeFor(locationId, mover = false)` e encaminhamento do menu da árvore.
- `app/src/main/res/values/strings.xml` — `location_batch_error_same_origin` (mapa de erro do VM).
- `app/src/test/.../locations/LocationBatchRulesTest.kt` — expectativas alinhadas à regra
  aprovada (ordem por nome/caminho; ciclo quebra sem repetir o nó).
- `app/src/test/.../locations/LocationBatchMoveViewModelTest.kt` — novo; 13 testes JVM do VM.
- `app/src/androidTest/.../locations/LocationContentsBatchSelectionTest.kt` — novo; 16 testes
  instrumentados de UI (seleção, pesquisa, destino, confirmação, descarte, vazio).
- `app/src/androidTest/.../locations/LocationsTest.kt` — teste do menu atualizado para
  conferir «Mover exemplares» e o callback.
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` — capítulos 26/27 com o fluxo de movimentação em lote
  e a permanência da movimentação individual.
- `specs/041-movimentacao-lote-exemplares/tasks.md` — tarefas concluídas marcadas e notas de
  pendência; status atualizado.

### Verificações executadas (2026-12-31)

- `:app:compileDebugKotlin` — verde.
- `:app:compileDebugAndroidTestKotlin` — verde.
- `:app:testDebugUnitTest` (suíte JVM do app) — verde, incluindo `LocationBatchMoveViewModelTest`,
  `LocationBatchRulesTest`, `LocationsViewModelTest`, `LocationsNameMatchesTest` e
  `HelpContextualCoverageTest`.
- `:core:data:test` e `:core:domain:test` — verdes (`ExemplarRepositoryTest`, `LocationRepositoryTest`).
- `manualgen` via build: 41 tópicos, 67 figuras (0 ausentes), 2081 termos.
- **Não executado**: testes instrumentados em aparelho/emulador (nenhum AVD ativo); medições
  de desempenho (NFR-801/CA-829); AFTC.

### Pendências

- Executar em aparelho/emulador `LocationContentsBatchSelectionTest` e os instrumentados de
  regressão (`LocationsTest`, etiquetas, ficha, Catálogo).
- T009 (foreign_key_check/snapshot/backup), T053/T054 instrumentados, T062/T063 (rotação/morte
  do app), T071–T077 (integrações/regressão ampla), T081–T088 (janelas/tema/fonte/TalkBack/
  desempenho/volume), T092–T096 (ADR/G5/QA/GOV/AFTC).
- Nada foi commitado.

### Notas de continuidade

- O working tree tinha alterações anteriores não relacionadas (docs de auditoria 038/040,
  `AdEditorScreen.kt`, `AdsImageWriter.kt`, imagens/zip) que não foram tocadas.

## Implementação — execução no emulador (2026-12-31, segunda etapa)

Emulador iniciado de `.tools`: AVD `diecast_test` (API 36), `ANDROID_AVD_HOME=$PWD/.tools/avd`,
`-no-window -no-audio -gpu swiftshader_indirect -no-snapshot -accel on`.

### Classes executadas (todas verdes)

- `LocationContentsBatchSelectionTest` — 16 testes.
- `LocationsTest` — 6 testes (inclui a grade por classes de janela e o menu com «Mover exemplares»).
- `LabelLocationItemsTest` — 1 teste.
- `ExemplarDetailScreenTest` — 5 testes (MoveSheet usando `LocationTargetField`).
- `ActionLabelIntegrityTest` — 1 teste.
- `ResponsiveCapturesTest` — 12 testes.
- Total executado: **41 testes instrumentados, 0 falhas**.

A suíte instrumentada completa (827 testes) foi iniciada e interrompida aos 73 testes
(0 falhas) por duração; não foi concluída.

### Ajustes feitos após a primeira execução instrumentada

- `LocationContentsScreen.kt`: a linha de ações normais passou a usar `FlowRow` (a `Row`
  simples espremia o terceiro botão em largura compacta e derrubava o layout da grade); o
  aviso de validação só aparece na tela durante o passo de seleção (o diálogo de destino já
  mostra o mesmo aviso, sem duplicar o nó de semântica).
- `LocationContentsBatchSelectionTest.kt`: o botão de confirmação é localizado por
  `location_batch_confirm` (o título do diálogo e o botão usam o mesmo texto).

### Pendências após esta etapa

- Regressão instrumentada ampla (T077) e cenários restantes de T046/T053/T062/T063.
- T009, T071–T076, T081–T088, T092–T096.

## Regressão instrumentada em lotes — 2026-12-31 (terceira etapa)

> Atualização: a suíte passou a ter 183 classes e 838 entradas (contraste, capturas da
> seleção, desempenho e TalkBack). A execução completa mais recente está em «Regressão
> instrumentada completa — 2026-12-31 (quarta etapa)», no final deste arquivo.

Pedido do responsável. Execução via `adb shell am instrument -w -r` com os APKs de debug e
de teste instalados no AVD `diecast_test` (API 36, `ANDROID_AVD_HOME=$PWD/.tools/avd`).
As 180 classes de teste instrumentado foram divididas em 15 lotes de 12 classes. O emulador
caiu algumas vezes durante a execução (swiftshader/headless); o script reiniciou o emulador,
refez o lote incompleto e reexecutou em sub-lotes o que não completava. Logs e JSONs ficaram
em `.tools/spec041-regression/` (`results.json`, `consolidado.json`, `lote-XX.log`,
`retry-*.log`), fora do repositório versionado.

### Resultado consolidado (827 entradas de teste)

- **823 ok**
- **2 falhas consistentes** (abaixo)
- **1 pulada** por `AssumptionViolatedException`
- **1 não executada** (o emulador caiu durante o teste)

Por lote (lotes concluídos: 796 testes; o lote-05 foi refeito em sub-lotes):

| Lote | Classes | Testes | Resultado |
|---|---|---|---|
| 01 | 12 | 40 | 1 falha flaky (`CadastroToquesTest#celularPaisagemMantemOsToquesDoFluxo`); passou no retry isolado (3 ok) |
| 02 | 12 | 31 | OK |
| 03 | 12 | 40 | OK |
| 04 | 12 | 73 | OK (2ª tentativa; emulador caiu na 1ª) |
| 05 | 12 | 33 (sub-lotes) | 32 ok; 1 método não executou (emulador caiu 4 vezes) |
| 06 | 12 | 56 | OK |
| 07 | 12 | 58 | OK |
| 08 | 12 | 45 | OK |
| 09 | 12 | 89 | OK |
| 10 | 12 | 36 | 1 pulado por assumption (lote OK) |
| 11 | 12 | 112 | OK |
| 12 | 12 | 74 | 2 falhas; 1 flaky (`SettingsKeyboardFocusDeviceTest#tabPercorreOsCartoesNaOrdemVisual`, passou no retry); 1 consistente (abaixo) |
| 13 | 12 | 47 | OK |
| 14 | 12 | 45 | 1 consistente (abaixo) |
| 15 | 12 | 50 | OK |

### Falhas e ocorrências registradas

1. **`SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao`** (lote 12;
   falhou também no retry isolado): esperava foco em «Lembrete de backup», veio
   «Backup e restauração». O teste e a tela de Ajustes são idênticos ao `HEAD` e não foram
   tocados pela spec 041. Parece pré-existente/ambiente de teclado; investigar fora desta spec.
2. **`HelpSequentialTest#ultimoCapituloNaoTemProximo`** (lote 14; falhou também no retry):
   esperava «Capítulo 40 de 40»; o app mostra «Capítulo 40 de 41» (manual com 42 capítulos
   numerados e 41 tópicos). O teste e o manual em `HEAD` já são assim; falha pré-existente,
   não relacionada à spec 041.
3. **`ExemplarDetailResponsiveTest#edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes`**
   (lote 05): **não executou**; o emulador caiu (qemu) 4 vezes, inclusive com o método
   isolado. Não houve falha de asserção nem crash do app; o teste exercita
   `ExemplarEditContent` em várias janelas/temas/fontes (não usa `LocationTargetField` nem o
   código alterado). Verificar em aparelho físico ou com o AVD menos carregado.
4. **`ReceiptDeliveryFlowTest#salvarPngNoAndroid8SemPermissaoFalhaComSeguranca`** (lote 10):
   **pulada** por `AssumptionViolatedException` (`assumeTrue` — depende de Android 8); não é falha.
5. **Flaky (passaram no retry)**: `CadastroToquesTest#celularPaisagemMantemOsToquesDoFluxo`
   (timeout de Compose de 10 s) e `SettingsKeyboardFocusDeviceTest#tabPercorreOsCartoesNaOrdemVisual`
   (árvore de foco vazia no lote).

Nenhuma falha foi relacionada às mudanças da spec 041. Os instrumentados diretamente
relacionados passaram: `LocationContentsBatchSelectionTest` (16), `LocationsTest` (6),
`LabelLocationItemsTest` (1), `ExemplarDetailScreenTest` (5), `ActionLabelIntegrityTest` (1)
e `ResponsiveCapturesTest` (12).

### Pendências após esta etapa

- Executar o método `edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes` em ambiente estável
  e confirmar o resultado.
- Investigar as 2 falhas pré-existentes fora do escopo da spec 041.
- T009, T071–T076, T081–T088, T092–T096 permanecem pendentes.

## Testes de acessibilidade, tema, fonte e desempenho (T081–T088) — 2026-12-31

Execução no AVD `diecast_test` (Google `sdk_gphone64_x86_64`, API 36), com os APKs de debug
e de teste instalados. Testes instrumentados e medições:

### Testes de UI, acessibilidade, janelas, tema e fonte

Arquivo `LocationContentsBatchSelectionTest.kt` ampliado (16 → 22 testes; **22/22 OK**):

- `classesDeJanelaMantemColunasEBarraFixaNoModoDeSelecao`: 360 dp (1 coluna), 700 dp (2),
  1.000 dp (3) e paisagem compacta 640 × 360 dp (2); em todas, a rolagem até o último item
  o mantém acima da barra fixa.
- `rolagemAlcancaOUltimoItemSemCobrirABarraFixa`: 30 itens; rola até o último e confere que
  ele não fica atrás da barra.
- `temaEscuroMantemSelecaoEConfirmacaoAcessiveis`: estado selecionado e diálogo de confirmação
  no tema escuro, usando apenas tokens existentes.
- `fonteDuzentosPorCentoNaoTruncaContagemAcoesELinhaEResumo`: fonte 200% em 360 dp; contagem,
  botão, linha e resumo não passam da janela; o título da linha quebra em linhas. Ajuste de
  UI: removido `maxLines = 1` do título na `InventoryRow`.
- `linhaContagemEBotaoExpoemSemanticaEAlvosMinimos`: `Role.Checkbox`, `stateDescription`
  «Selecionado»/«Não selecionado», `liveRegion` na contagem, `Role.Button` e altura ≥ 48 dp
  na linha e no botão «Mover N exemplares». Ajuste de UI: botão com `heightIn(min = 48.dp)`.
- `volumeDeCemQuinhentosEMilMantemContagemERolagem`: 100, 500 e 1.000 exemplares; contagem,
  botão e rolagem até o último item.

Também foram adicionados `tags` de teste (`location_contents_grid`,
`location_batch_bottom_bar`) para os testes.

JVM: `LocationBatchMoveViewModelTest` com volume 100/500/1.000 (seleção e lote único) e a
suíte `br.com.diecastcollector.feature.locations.*` passaram. Após a otimização da busca,
`LocationsTest` + `LocationContentsBatchSelectionTest` = 30 instrumentados OK.

### Desempenho (NFR-801) — `LocationBatchPerformanceTest`

Semeação real no Room do app: Caixa A com 1.000 exemplares e Caixa B com 100; medição pelo
relógio monotônico do aparelho (`SystemClock.uptimeMillis()`). **2/2 OK**.

| Medida | Resultado | Meta | Veredito |
|---|---|---|---|
| Abertura do modo de seleção com 1.000 | 257 ms | ≤ 1.000 ms | CUMPRIDA |
| Busca sobre 1.000 (mediana de 3, aquecida) | 182 ms | ≤ 300 ms | CUMPRIDA |
| Lote de 100 | 520 ms | ≤ 2.000 ms | CUMPRIDA |
| Lote de 1.000 | 905 ms | ≤ 10.000 ms | CUMPRIDA |

A busca é medida pela última tecla digitada até o resultado aparecer («1 exemplar»), com
aquecimento e mediana de três rodadas (mesmo critério do `CatalogSearchPerformanceTest`,
que no mesmo emulador mediu 1 ms na consulta e 194 ms na lista do Catálogo).

**Otimização feita durante a medição**: a primeira medição da busca deu 473 ms (NÃO
CUMPRIDA). A causa estava em `locationSearchMatches`/`withoutAccents` (`LocationsScreen.kt`):
`java.text.Normalizer` e uma `Regex` eram recriados/lidos para cada palavra de cada um dos
1.000 títulos a cada tecla. `withoutAccents` passou a retornar `lowercase()` direto para
texto ASCII (sem marcas combinantes) e a `Regex` de marcas ficou estática; a semântica de
acentos/caixa foi preservada (testes JVM de `locations` OK). A busca caiu de 473 ms para
182 ms. Nenhuma mudança de transação foi necessária (o lote de 1.000 já ficou em 905 ms).

Logs: `.tools/spec041-selection-tests.log`, `.tools/spec041-performance.log`,
`.tools/spec041-ui-regressao.log`, `.tools/spec041-catalog-perf.log` (fora do repo
versionado).

### Pendências desta etapa

- T082: gerar captura de tela do modo de seleção nos temas claro e escuro (o instrumentado
  verifica estado/semântica; o contraste é o dos tokens existentes, não medido aqui).
- T084: validação manual com TalkBack ativo em aparelho (a semântica exigida foi verificada
  por instrumentado).

## Capturas do modo de seleção e validação com TalkBack (T082/T084) — 2026-12-31

### Capturas (T082)

Teste `ResponsiveCapturesTest#capturasSelecaoClaroEEscuro` (AVD `diecast_test`, API 36;
**1/1 OK**): usa o app real, os dados semeados (Estante A com 5 exemplares, 2 selecionados) e
o tema do `AppearancePreferences` (`ThemeMode.LIGHT`/`DARK`, como em Ajustes). Quatro PNGs
de 822 × 1828 em `build/responsive/capturas/` (e `.tools/spec041-capturas/responsive/`):

- `c-selecao-claro.png` e `c-selecao-escuro.png`: modo de seleção com 5 exemplares, 2
  selecionados, contagem «2 selecionados» e botão «Mover 2 exemplares»; barra fixa no rodapé.
- `c-selecao-confirmacao-claro.png` e `c-selecao-confirmacao-escuro.png`: diálogo «Confirmar
  movimentação» com origem («Estante A»), destino («Sem localização»), quantidade (2),
  pergunta e botões «Confirmar movimentação»/«Cancelar».

As quatro imagens foram conferidas visualmente: temas e estados corretos. O diálogo foi
capturado pela tela inteira (`UiAutomation.takeScreenshot`), porque a captura pela raiz do
Compose devolvia um recorte da janela errada (o popup do seletor de destino). O `montarHost`
compartilhado do `ResponsiveCapturesTest` passou a aplicar `DiecastTheme(mode =
appearance.mode)` como o `MainActivity`; antes o host substituído ignorava o tema e as
capturas claro/escuro saíam idênticas.

### TalkBack (T084)

Teste `LocationBatchTalkBackTest#modoDeSelecaoExpoeEstadoEAnunciosParaOTalkBack` com o
TalkBack ativo no AVD API 36 (`com.google.android.marvin.talkback/.TalkBackService`;
`enabled=true`, `touchExploration=true`; **1/1 OK**). Como a exploração por toque do TalkBack
intercepta toques sintéticos, a navegação usou ações de acessibilidade
(`SemanticsActions.OnClick`/`ACTION_CLICK`). Evidência registrada (`TALKBACK:` em
`.tools/spec041-talkback-evidencia.txt`):

- Árvore de acessibilidade lida antes da seleção: linha com `checkable=true`,
  `clickable=true`, `stateDescription="Não selecionado"`; título «Mattel · Twin Mill»;
  `CheckBox`; contagem «0 selecionados»; botão «Mover 0 exemplares».
- `ACTION_CLICK` na linha (o que o duplo toque do TalkBack dispara) retornou `true`.
- Estado após a ação (semântica do Compose, fonte da árvore de acessibilidade):
  `Role.Checkbox`, `ToggleableState.On`, `stateDescription="Selecionado"`; contagem «1
  selecionado» com `liveRegion=Polite`; botão «Mover 1 exemplar» com `Role.Button`; a
  contagem «0 selecionados» sumiu.
- O logcat mostrou o TalkBack pedindo foco de áudio e inicializando o TTS durante a
  interação; o emulador é headless, então não houve escuta do áudio.
- Limitação registrada: a leitura seguinte pela árvore do Android via `UiAutomation` ficou no
  snapshot anterior (o `UiAutomation` não recebeu eventos de conteúdo; 0 eventos no
  listener); por isso o estado atual é conferido na semântica do Compose.

O teste é pulado com `assumeTrue` quando o TalkBack não está ativo (a suíte comum não falha);
as instruções `adb` para ligá-lo estão no KDoc. Ao final, o TalkBack foi desligado e as
configurações restauradas (`enabled_accessibility_services=null`, `accessibility_enabled=0`).

Ressalva: a validação foi no emulador (não em aparelho físico) e sem escuta de áudio; o
contraste foi medido depois em `LocationBatchContrastTest` (seção «Contraste WCAG» abaixo).

Logs: `.tools/spec041-capturas.log`, `.tools/spec041-talkback.log`,
`.tools/spec041-talkback-evidencia.txt` (fora do repo versionado).

## Contraste WCAG do modo de seleção e da confirmação (T082) — 2026-12-31

Teste `LocationBatchContrastTest#textosEEstadosDoModoDeSelecaoEConfirmacaoAtendemNosTemasClaroEEscuro`
(AVD `diecast_test`, API 36; **1/1 OK**). O cálculo usa `ContrastAssert` (o mesmo do projeto,
T371/FR-326): razão WCAG 2.1 sobre as cores, compostas sobre o fundo quando há alfa, lidas
dos componentes do Material 3 dentro do `DiecastTheme` de cada tema — não sobre as capturas.
Limiares: texto normal ≥ 4,5:1; componente/indicador de estado ≥ 3:1 (WCAG 1.4.11).

| Par medido | Claro | Escuro | Mínimo |
|---|---:|---:|---:|
| Título da linha sobre o card (`onSurface` / card) | 18,73:1 | 14,82:1 | 4,5:1 |
| Subtítulo da linha sobre o card (`onSurfaceVariant` / card) | 5,33:1 | 14,82:1 | 4,5:1 |
| Contorno do checkbox não marcado (`onSurfaceVariant` / card) | 5,33:1 | 14,82:1 | 3:1 |
| Marca do checkbox selecionado (`onPrimary` / `primary`) | 5,18:1 | 6,75:1 | 3:1 |
| Contagem selecionada sobre a barra inferior (`onSurface` / Surface a 3 dp) | 16,46:1 | 13,25:1 | 4,5:1 |
| Botão «Mover N exemplares» habilitado (`onPrimary` / `primary`) | 5,18:1 | 6,75:1 | 4,5:1 |
| Título do diálogo (`AlertDialog`: `onSurface` / `surfaceContainerHigh`) | 18,73:1 | 12,41:1 | 4,5:1 |
| Texto do diálogo (`onSurfaceVariant` / `surfaceContainerHigh`) | 5,33:1 | 12,41:1 | 4,5:1 |
| Botões do diálogo (`primary` / `surfaceContainerHigh`) | 5,18:1 | 5,03:1 | 4,5:1 |
| Botão «Mover 0 exemplares» desabilitado (medido, sem mínimo) | 2,32:1 | 2,74:1 | isento (WCAG 1.4.3) |

Resultado: todos os pares de texto normal e todos os indicadores de estado atendem aos
limiares nos dois temas. O menor par de texto é o botão do diálogo no tema escuro
(5,03:1, acima de 4,5:1). O botão desabilitado fica abaixo de 4,5:1 porque é componente
inativo, isento pela WCAG 1.4.3; o estado selecionado também é indicado pelo
`stateDescription` e pelo checkbox, sem depender só de cor. Nenhuma cor fixa foi adicionada:
a tela usa os tokens existentes (`MaterialTheme.colorScheme.*` e componentes do Material 3).

Evidência: `.tools/spec041-contraste-evidencia.txt` (20 linhas `CONTRASTE:`), log
`.tools/spec041-contraste.log`. Nada commitado.

## Regressão instrumentada completa — 2026-12-31 (quarta etapa)

Pedido do responsável: rodar a suíte instrumentada completa no AVD (incluindo contraste,
capturas, TalkBack e lote). APKs de debug e de teste instalados no AVD `diecast_test`
(API 36, `ANDROID_AVD_HOME=$PWD/.tools/avd`). Suíte atual: **183 classes, 838 entradas de
teste**. O TalkBack ficou **desligado** durante a suíte: com ele ligado, a exploração por
toque intercepta os toques sintéticos dos outros testes. O teste de TalkBack fica pulado por
`assumeTrue` e foi validado à parte com o TalkBack ativo (1/1 OK, seção anterior).

Duas tentativas da suíte inteira foram interrompidas pelo emulador (o qemu/swiftshader
headless cai com erros «Failed to find ColorBuffer»): a tentativa 1 parou em 183/838
(`CreateCatalogEntryScreenTest#cadastroCompletoComFotoChegaAoColecao`); a tentativa 2 parou
em 189/838 (`ExemplarDetailResponsiveTest#edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes`,
o mesmo teste que já não executava na terceira etapa). A execução foi então feita em 14 lotes
de 12 classes (lote-01 com 26 classes), com reinício automático do emulador e nova tentativa
quando um lote caía. A classe `ExemplarDetailResponsiveTest` ficou em lote próprio (lote-99),
tentada 2 vezes: o emulador caiu em `edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes`
nas duas.

### Resultado consolidado (838 entradas de teste)

- **831 ok**
- **2 falhas consistentes** (as mesmas da terceira etapa, pré-existentes)
- **2 puladas** por `AssumptionViolatedException`
- **3 não executadas** (classe `ExemplarDetailResponsiveTest`: 1 teste iniciado derrubou o
  emulador e 2 não rodaram)

| Lote | Classes | Testes | Resultado |
|---|---:|---:|---|
| 01 | 26 | 61 | OK |
| 02 | 12 | 77 | OK |
| 03 | 12 | 25 | OK (2ª tentativa; emulador caiu na 1ª) |
| 04 | 12 | 49 | OK |
| 05 | 12 | 73 | OK |
| 06 | 12 | 43 | OK |
| 07 | 12 | 52 | 51 ok + 1 pulada (TalkBack desligado) |
| 08 | 12 | 85 | 84 ok + 1 pulada (pré-existente, Android 8) |
| 09 | 12 | 79 | OK |
| 10 | 12 | 86 | 1 falha consistente (abaixo) |
| 11 | 12 | 66 | OK |
| 12 | 12 | 39 | 1 falha consistente (abaixo) |
| 13 | 12 | 50 | OK |
| 14 | 12 | 50 | OK (bloco `ui.*`; ver nota) |
| 99 | 1 | 3 | 0 ok, 2 não executados; emulador caiu 2 vezes |

Nota: na geração dos lotes novos, um nome repetido (`lote-99`) sobrescreveu o bloco de 12
classes `ui.*`; esse bloco foi refeito como lote-14 (50 ok).

### Testes da spec 041 nesta execução

- `LocationBatchContrastTest#textosEEstadosDoModoDeSelecaoEConfirmacaoAtendemNosTemasClaroEEscuro`: OK.
- `LocationBatchPerformanceTest` (2 métodos): OK.
- `LocationContentsBatchSelectionTest` (22 métodos): OK.
- `ResponsiveCapturesTest` (9 métodos, incluindo `capturasSelecaoClaroEEscuro`): OK.
- `LocationBatchTalkBackTest#modoDeSelecaoExpoeEstadoEAnunciosParaOTalkBack`: pulado
  (TalkBack desligado); com TalkBack ativo: 1/1 OK.

### Falhas, pulados e não executados

1. **`SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao`** (lote-10):
   esperava «Lembrete de backup», veio «Backup e restauração». Mesma falha da terceira etapa;
   tela e teste não foram tocados pela spec 041 (pré-existente). **Investigada**: teste defasado (o botão de ajuda da barra superior passou a ser o 1º Tab; a contagem fixa de 5 Tabs ficou curta); proposta de correção em `docs/correcoes-falhas-regressao-2026-12-31.md` (T-REG-01).
2. **`HelpSequentialTest#ultimoCapituloNaoTemProximo`** (lote-12): «Capítulo 40 de 40 não
   apareceu». Mesma falha da terceira etapa (pré-existente). **Investigada**: teste defasado após o manual ganhar «42. Comprovantes» (spec 040); proposta de correção em `docs/correcoes-falhas-regressao-2026-12-31.md` (T-REG-02).
3. **`LocationBatchTalkBackTest#modoDeSelecaoExpoeEstadoEAnunciosParaOTalkBack`** (lote-07):
   pulado por `assumeTrue` (TalkBack desligado).
4. **`ReceiptDeliveryFlowTest#salvarPngNoAndroid8SemPermissaoFalhaComSeguranca`** (lote-08):
   pulado por `assumeTrue` (pré-existente).
5. **`ExemplarDetailResponsiveTest`** (lote-99): o emulador caiu durante
   `edicaoMantemCamposEBotoesEmTodasAsJanelasTemasEFontes` nas 2 tentativas; os outros 2
   métodos da classe não rodaram.

Logs: `.tools/spec041-regressao-lote-01..14.log`, `.tools/spec041-regressao-lote-99.log`
(execução em lotes), `.tools/spec041-regressao-completa-tentativa1.log`,
`.tools/spec041-regressao-completa.log` (tentativas da suíte inteira), `.tools/spec041-lista-testes.log`
(lista das 838 entradas), logs do emulador `.tools/emulator-spec041-retry4..6.log` (fora do
repositório versionado). Nada commitado.

## Fechamento das pendências de testes (T009, T046, T053, T062, T063, T071–T077) — 2026-12-31

Pedido do responsável. As 12 tarefas de teste que estavam abertas foram fechadas; restam
abertas só as de governança/QA (T092–T096). Nenhum código de produção, schema ou migração
foi alterado.

### Testes novos / ampliados

- **`core/data/src/test/kotlin/.../repository/LocationBatchIntegrityTest.kt`** (novo; JVM
  com Robolectric + Room em memória; **2/2 OK**): T009 — `PRAGMA foreign_key_check` vazio,
  schema v9 (`user_version`=9), snapshot linha a linha de todas as tabelas (só `exemplar`,
  `movement` e `history_entry` mudam; anúncio, negociação, financeiro, fotos e aquisição
  intocadas), contagem por localização e ficha refletem o destino, observação própria e
  versão preservadas. Também serve de evidência para T063 (estado real do banco), T071/T074
  (consultas) e T072 (invariantes).
- **`app/src/androidTest/.../LocationContentsBatchSelectionTest.kt`** ampliado de 22 para
  25 testes (**25/25 OK** no AVD API 36): `destinoComNomesSemelhantesUsaCaminhoHierarquico`
  (T046/T041-076), `sublocalizacoesVaziasMostramSoOsExemplaresQueExistemEAceitamDestino`
  (T046/T041-075) e `rotacaoDuranteSelecaoEProcessamentoMantemEstadoEBotoes` (T062).

### Suítes JVM

`./gradlew :core:data:test :core:domain:test :app:testDebugUnitTest` → **887 testes, 0
falhas, 0 pulados** (`.tools/spec041-jvm-fechamento.log`). Cobre T009 (suíte de dados
existente), T053 (`ExemplarRepositoryTest`, `ExemplarDetailViewModelTest`,
`ExemplarDetailConflictTest`, `ExemplarDetailNegotiationTest`), T063 (rollback no meio e
reconciliação) e T071–T075 (relatórios, backup, etiquetas, anúncios, negociação e
financeiro). `LocationBatchIntegrityTest` 2/2 OK à parte
(`.tools/spec041-integridade-teste.log`).

### Regressão instrumentada (4ª etapa, já registrada)

Classes usadas como evidência, todas verdes: `ExemplarDetailScreenTest` 3/3,
`BackupIntegrityTest` 1/1, `BackupScreenTest` 16/16, `LocationsTest` 8/8,
`CatalogScreenTest` 12/12, `LabelSelectionTest` 6/6, `LabelAccessibilityTest` 3/3,
`LabelLocationItemsTest` 1/1, `LabelCodeSearchTest` 4/4, `LabelOfflineTest` 4/4,
`LabelPreviewTest` 11/11.

### Offline (T076)

AVD em modo avião (`adb shell cmd connectivity airplane-mode enable`; `ping 8.8.8.8` →
«Network is unreachable»): `LocationContentsBatchSelectionTest` + `LocationBatchContrastTest`
= **26/26 OK**; rede restaurada depois (`airplane-mode disable`, ping ok). Log
`.tools/spec041-offline.log`.

### Resultado por tarefa

| Tarefa | Resultado |
|---|---|
| T009 | Fechada — `LocationBatchIntegrityTest` 2/2 + `BackupIntegrityTest` + JVM 887 |
| T046 | Fechada — 2 cenários novos no instrumentado (25/25) |
| T053 | Fechada — JVM 887 + `ExemplarDetailScreenTest` 3/3 |
| T062 | Fechada — rotação na seleção/processamento, toque duplo e recriação (VM/UI) |
| T063 | Fechada com limitação — rollback e reconciliação testados; morte do processo não simulada (transação única; seleção não persistida) |
| T071–T075 | Fechadas — JVM 887 + regressão instrumentada + snapshot do lote |
| T076 | Fechada — 26/26 OK em modo avião |
| T077 | Fechada — nota atualizada com a 4ª etapa (183 classes / 838 entradas: 831 ok, 2 falhas pré-existentes, 2 pulados, 3 não executados) |

Checklist `checklists/requirements.md`: o portão «Aprovado para implementação (G6)» foi
marcado como cumprido (implementação autorizada e executada).

Abertas no `tasks.md`: só T092–T096 (governança, QA e pacote da futura AFTC).

Logs: `.tools/spec041-jvm-fechamento.log`, `.tools/spec041-integridade-teste.log`,
`.tools/spec041-selection-tests-fechamento.log`, `.tools/spec041-offline.log` (fora do repo
versionado). Nada commitado.

## Fechamento de governança, QA e pacote AFTC (T092–T096) — 2026-12-31

Pedido do responsável («continue a implementação da spec»). Fechadas as tarefas restantes, todas
documentais/QA. Nenhum código de produção, schema ou migração foi alterado.

### O que foi feito

- **T092**: ADR criada em `docs/adr-041-movimentacao-lote.md` (modo de seleção embutido,
  leitura estendida `locationId`/`rowVersion`, `LocationTargetField`, `moveMany` transacional com
  `applyMove`, sem `batch_id`; alternativas, consequências e rastreabilidade). Constituição não
  alterada.
- **T093**: Seção «Revisão de consistência pós-implementação (G5)» em `analysis.md`, com as
  conferências `spec` ↔ `plan` ↔ `tasks` ↔ `data-model` ↔ `contracts` ↔ Constituição e as
  limitações registradas. Sem contradição nova.
- **T094**: Suítes JVM reexecutadas com JDK 17 (`.tools/jdk-17`):
  `:core:data:test` (624, debug; variante release também verde), `:app:testDebugUnitTest` (546),
  `:core:domain:test` (341, em cache) — **0 falhas, 0 erros, 0 puladas**
  (`.tools/spec041-jvm-t094.log`). Os instrumentados já registrados nas etapas anteriores
  (`PROGRESSO.md`, `.tools/spec041-*.log`) foram consolidados em `EVIDENCIAS.md` do pacote AFTC.
  Obs.: o primeiro comando falhou por JVM 11; refeito com `JAVA_HOME=.tools/jdk-17`.
- **T095**: Conferidos schema v9 (`AppDatabase.VERSION = 9`, arquivo sem alteração), migrações
  (nenhuma nova), dependências (`libs.versions.toml` e `build.gradle.kts` sem alteração), arquivos
  alterados somente os previstos (mais alterações anteriores não relacionadas), nenhum commit.
- **T096**: Pacote da futura AFTC em `docs/testes/auditorias/041-movimentacao-lote-exemplares/`:
  `PROGRESSO.md`, `MATRIZ-TESTES.md` (93 cenários `T041-001`…`T041-093`, todos `PENDENTE`),
  `EVIDENCIAS.md` (evidências de implementação reaproveitáveis + limitações), `PROBLEMAS.md`
  (nenhum problema da AFTC; observações de implementação) e `RETOMADA.md`. Índice atualizado em
  `docs/testes/auditorias/README.md`. **AFTC não iniciada**; aguarda autorização.

### Pendências

- Autorizar e executar a AFTC da SPEC 041 (Etapas 1–4) a partir do pacote preparado.
- Investigar as 2 falhas instrumentadas pré-existentes fora do escopo (`SettingsKeyboardFocusDeviceTest`,
  `HelpSequentialTest`); propostas em `docs/correcoes-falhas-regressao-2026-12-31.md`.
- Nada foi commitado.
