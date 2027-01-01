# Research: Movimentação em Lote de Exemplares entre Localizações

**Feature**: `041-movimentacao-lote-exemplares` · **Data**: 2026-12-31 · **Status**: decisões D-041-01…D-041-14 **aprovadas em 2026-12-31**; implementação não iniciada (aguarda autorização expressa — G6)

## Base analisada

Arquivos e registros consultados (leitura direcionada; sem releitura integral do projeto):

- Normas: `AGENTS.md`, `specs/AGENTS.md`, `.specify/memory/constitution.md`, `docs/testes/procedimentos/aftc/README.md`.
- Domínio/dados: `core/domain/.../model/LocationModels.kt` (LocationNode, LocationTree, LocationArchivePolicy, InventoryItem); `model/CollectionModels.kt` (Movement); `model/CatalogModels.kt` (Exemplar); `repository/ItemRepositories.kt` (LocationRepository, ExemplarRepository.move); `core/data/.../entity/LocationEntity.kt`, `ExemplarEntity.kt`, `MovementEntity.kt`; `db/dao/InventoryDao.kt` (LocationDao, MovementDao; CTE `observeContents`); `db/AppDatabase.kt` (VERSION 9); `db/DatabaseSchema.kt`; `db/AuditLogWriter.kt` (TransactionRunner); `repository/ExemplarRepositoryImpl.kt` (move); `repository/SupportRepositories.kt` (LocationRepositoryImpl.archive/MoveTo, observeContents, movements); `mapper/LocationMappers.kt`; `storage/FileBackupService.kt` (uso de DatabaseSchema); `repository/ReportRepositoryImpl.kt`.
- App: `feature/locations/LocationsScreen.kt`/`LocationsViewModel.kt`; `LocationContentsScreen.kt`/`LocationContentsViewModel.kt`; `feature/catalog/ExemplarDetailScreen.kt`/`ExemplarDetailViewModel.kt` (onMove, MoveSheet, MovementRow); `feature/labels/LabelSelectionScreen.kt`/`LabelsViewModel.kt` (seleção múltipla); `navigation/AppNavHost.kt`; `res/values/strings.xml`; `feature/help/HelpModels.kt`/`HelpContextualCoverageTest.kt`.
- Testes citados: `LocationRepositoryTest` (12), `LocationTreeTest` (4), `LocationsViewModelTest` (4), `LocationsNameMatchesTest` (3), `ExemplarRepositoryTest` (move), `BackupServiceTest`, `BackupIntegrityTest`, instrumentados de Localizações/Etiquetas.
- SPECs vizinhas: 024 (ficha/exemplar), 039 (integração anúncios/negociações), 040 (comprovantes), 023 (etiquetagem), 019 (busca), 017/034 (backup).

**Fatos confirmados**:

1. `observeContents` já lista exemplares **OWNED** da localização **e sublocalizações** (`WITH RECURSIVE subtree`), com `location_name` real; `InventoryItem` tem `exemplarId, variantId, title ("Fabricante · Modelo"), internalCode, condition, locationName` — não tem `locationId` nem `rowVersion`.
2. `LocationRepositoryImpl.archive(MoveTo)` já é um **lote atômico**: uma transação, `setLocation` com `row_version`, `movement` por exemplar, `auditLogWriter` por exemplar; lança e desfaz tudo se a versão vencer. `ExemplarRepositoryImpl.move` é o caso individual (uma transação por exemplar).
3. A movimentação individual aceita a mesma localização **se houver observação** (`ExemplarDetailViewModel.onMove`: `target == current && note.blank()` → mensagem `exemplar_move_note_required` = «Escolha outro local ou escreva uma observação.»). Sem observação exige outro local.
4. A busca da tela de conteúdo é client-side com `locationSearchMatches(title, query)` sobre a lista já observada; o campo é `LocationSearchField` (inline, lupa/voltar, X); estado sem resultado `LocationNoResults`; a pesquisa da árvore usa o mesmo helper sobre o nome.
5. A seleção múltipla existente (etiquetagem) usa `Checkbox` + linha clicável + `selectedIds` + «Selecionar todos»/«Desmarcar todos» + barra fixa no rodapé; não tem pesquisa e o escopo é o preset.
6. A tela de conteúdo tem: topo com voltar, busca, ajuda; linha de ações «Etiquetar esta localização» e «Etiquetar itens»; grade `AdaptiveGrid(minItemSize = 300.dp)` com `PaddingValues(bottom = 24.dp)`; localização arquivada mostra aviso; toque abre a ficha.
7. A tela de Localizações tem menu de três pontos por cartão com «Excluir» (diálogo com política de destino/arquivamento) e ações visíveis «Adicionar sublocalização», «Renomear», «Etiquetar».
8. `movement` não tem coluna de identificação de lote; `AppDatabase.VERSION = 9`; backup usa `data/diecast.db` (todas as tabelas exportáveis) — sem alteração necessária.
9. `HelpContextualCoverageTest` fixa 36 telas e valida rotas do manifesto; criar rota/tela nova exigiria atualizar manifesto e contagem.
10. Nenhum artefato de movimentação em lote existia no projeto.

## Decisões

Cada decisão traz: situação atual, necessidade, alternativas, vantagens, desvantagens, impactos, riscos, recomendação e status. Nenhuma foi aplicada ao código.

**Status em 2026-12-31**: as decisões **D-041-01…D-041-14 estão aprovadas**. D-041-01, D-041-04, D-041-06 e D-041-10 na clarificação; D-041-02, D-041-03, D-041-05, D-041-07, D-041-08, D-041-09, D-041-11, D-041-12, D-041-13 e D-041-14 aprovadas em bloco conforme a recomendação (opção A). A implementação não foi iniciada e aguarda autorização expressa (G6).

### D-041-01 — Pontos de acesso à movimentação em lote

- **Situação atual**: detalhe da localização tem «Etiquetar esta localização» e «Etiquetar itens»; o cartão da árvore tem «Adicionar sublocalização», «Renomear», «Etiquetar» e menu de três pontos com «Excluir». O Catálogo não tem visão por localização; a movimentação individual ocorre na ficha.
- **Necessidade**: oferecer «Mover exemplares» sem poluir a tela nem remover/dificultar ações atuais (seções 7.1, 7.2, 7.3).
- **Alternativas**:
  - **A (recomendada)**: ação visível **Mover exemplares** na linha de ações do detalhe da localização + item **Mover exemplares** no menu de três pontos do cartão da árvore; ambos abrem o mesmo fluxo (a tela de conteúdo em modo de seleção, via argumento opcional na rota existente `locations/{locationId}?mover=true`). Sem novo ponto de acesso no Catálogo.
  - **B**: só a ação no detalhe da localização (sem menu). Não atende ao 7.2 e obriga abrir a localização antes.
  - **C**: incluir também o Catálogo (ex.: seleção múltipla na lista de exemplares/filtro). Amplia escopo, cria novo estado de seleção no Catálogo e risco de regressão na pesquisa/filtros e na ficha; foge ao pedido ("movimentação individual pelo Catálogo inalterada").
- **Vantagens A**: reaproveita o fluxo/tela existentes; dois acessos ao mesmo fluxo; nenhuma tela nova no manifesto de ajuda; sem excesso de botões (um botão + um item de menu).
- **Desvantagens A**: acrescenta um botão visível na tela de conteúdo (ao lado de dois já existentes) e um argumento opcional na rota de conteúdo (retrocompatível).
- **Impactos**: `LocationContentsScreen` (linha de ações), `LocationsScreen` (menu), `AppNavHost.kt` (argumento opcional da rota `locations/{locationId}`), `LocationContentsViewModel` (iniciar modo de seleção).
- **Riscos**: aglomeração visual em fonte ampliada/tela compacta (mitigar com `CompactActionRow`/quebra, como no cartão da árvore); regressão de navegação (testes de rota/voltar).
- **Recomendação**: **A**.
- **Status**: **confirmada em 2026-12-31** (clarificação): opção **A** — detalhe + menu do cartão; sem Catálogo.

### D-041-02 — Estratégia do modo de seleção (embutido × tela nova)

- **Situação atual**: a listagem/pesquisa vivem em `LocationContentsScreen`/`LocationContentsViewModel`; a etiquetagem tem tela própria de seleção; `/speckit` não exige rota nova.
- **Necessidade**: selecionar exemplares com a listagem atual, indicar o modo, cancelar e voltar ao fluxo normal (seções 8, 9.4, 28.4) sem criar listagem paralela.
- **Alternativas**:
  - **A (recomendada)**: modo de seleção **embutido** na tela de conteúdo: `LocationContentsViewModel` passa a ter estado do modo (`selectionMode`, `selected` com id→rowVersion/locationId, `query` no VM, `destinationChosen`, `destinationId`, `note`, `saving`), preservado em `SavedStateHandle`; a mesma grade/pesquisa ganha checkbox/estado selecionado, barra de ações do modo e barra inferior fixa (Scaffold) com «Mover N exemplares».
  - **B**: rota/tela nova `locations/{id}/mover` reutilizando os mesmos composables e ViewModel próprio. Vantagem: isola complexidade; desvantagem: nova tela/rota, ajuda contextual e `HelpContextualCoverageTest` (36 telas) precisam mudar, estado duplicado, mais uma pilha.
- **Vantagens A**: zero rota nova; lista, ordem, vazios e busca são os mesmos; estado do modo isolado no ViewModel (testável sem UI); "cancelar volta ao fluxo normal" natural; menos risco de divergência entre listagens.
- **Desvantagens A**: a tela de conteúdo fica com mais responsabilidades/estado (mitigar separando componentes de UI em arquivos e funções puras no domínio/VM).
- **Impactos**: `LocationContentsScreen.kt`, `LocationContentsViewModel.kt`, novos arquivos de componentes/testes; `LocationContentsUiState` ampliado; `rememberSaveable` de busca migrado para o estado (mesmo comportamento). Nenhuma rota nova.
- **Riscos**: regressão de busca/estado normal (R-041-02) e complexidade do ViewModel (mitigar com testes unitários).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — modo de seleção embutido na tela de conteúdo (mesma lista/pesquisa; sem rota nova).

### D-041-03 — Escopo de exemplares e sublocalizações

- **Situação atual**: `observeContents` já inclui a subárvore e traz a localização real por nome; a tela mostra «Inclui as sublocalizações».
- **Necessidade**: respeitar a hierarquia; exemplares de sublocalizações movidos só se explícitos; origem real por exemplar; destino pode ser sublocalização da origem (seções 11, 11.2, 11.3, 11.4).
- **Alternativas**:
  - **A (recomendada)**: manter exatamente o escopo atual (localização aberta + sublocalizações; só OWNED). Cada linha mostra a localização real; a confirmação agrupa por origem real. «Selecionar todos (M)» cobre o escopo inteiro (toda a hierarquia do escopo); nenhuma ação separada «toda a hierarquia» é necessária, e a confirmação informa origens, contagem por origem, total e nº de localizações de origem.
  - **B**: restringir a seleção a exemplares diretamente na localização aberta e criar outra ação para sublocalizações. Contraria a listagem atual e adiciona conceito novo.
  - **C**: permitir selecionar exemplares de outras localizações fora da árvore aberta. Sem acesso na tela; exigiria busca global e amplia escopo.
- **Vantagens A**: fiel ao pedido e ao comportamento atual; histórico correto por exemplar; sem consulta nova.
- **Desvantagens A**: em uma localização raiz grande, «Selecionar todos» pode incluir exemplares em sublocalizações — por isso rótulo com contagem e confirmação quando há filtro (D-041-04).
- **Impactos**: linhas/「Selecionar todos」/confirmação; nenhuma mudança de consulta além de campos de leitura (D-041-05).
- **Riscos**: usuário não perceber que inclui sublocalizações (mitigar com o aviso já existente «Inclui as sublocalizações» e contagem no resumo).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — manter `observeContents` (localização aberta + sublocalizações, somente OWNED); origem real por linha.

### D-041-04 — Semântica de «Selecionar…» e «Desmarcar todos»

- **Situação atual**: a etiquetagem tem «Selecionar todos»/«Desmarcar todos» sobre a lista disponível (sem pesquisa). A tela de conteúdo tem pesquisa.
- **Necessidade**: distinguir resultados da pesquisa × todos da localização × desmarcar × cancelar, sem selecionar ocultos inadvertidamente (seções 9.2, 28.1, 28.2).
- **Alternativas**:
  - **A (recomendada)**: rótulos com contagem e regra clara:
    - sem pesquisa: «Selecionar todos (M)» marca todo o escopo (os M exibidos);
    - com pesquisa: **«Selecionar resultados (N)»** marca só os N exibidos, preservando os demais; **«Selecionar todos (M)»** pede confirmação («Inclui X exemplares fora da pesquisa»); «Desmarcar todos» limpa a seleção e mantém a pesquisa; «Cancelar» sai do modo (com confirmação se houver dados a descartar).
  - **B**: só «Selecionar todos» com o significado de «resultados atuais». Simples, mas não atende ao pedido de selecionar toda a localização com filtro ativo (seção 9.2 e cenário 26).
  - **C**: «Selecionar todos» sempre marca o escopo inteiro sem confirmação. Risco de seleção inadvertida de itens não visíveis (proibido pelo pedido).
- **Vantagens A**: sem ambiguidade; não seleciona oculto sem aviso; atende 9.2 e 26.
- **Desvantagens A**: duas ações de seleção quando há filtro (mais texto); mitigar com `CompactActionRow`/quebra e contagem.
- **Impactos**: barra de ações do modo; textos `location_batch_*`; confirmação de inclusão (reaproveitar AlertDialog padrão).
- **Riscos**: confundir «Desmarcar todos» com «Cancelar» (textos distintos e confirmação de descarte); layout em fonte 200%.
- **Recomendação**: **A**.
- **Status**: **confirmada em 2026-12-31** (clarificação): opção **A** — «Selecionar resultados (N)» marca só os visíveis; «Selecionar todos (M)» marca todo o escopo e pede confirmação quando há filtro; «Desmarcar todos» limpa a seleção e mantém a pesquisa.

### D-041-05 — Captura de `rowVersion`/`locationId` por exemplar (leitura)

- **Situação atual**: `InventoryItem` tem `exemplarId, variantId, title, internalCode, condition, locationName`; a consulta não seleciona `location_id` nem `row_version`. A ficha individual usa `state.rowVersion` como `expectedRowVersion`.
- **Necessidade**: validar alterações desde o início da seleção (seção 18) e usar a origem real por exemplar (destino≠origem; agrupamento por origem) com concorrência por `row_version` (Art. I.12).
- **Alternativas**:
  - **A (recomendada)**: estender `InventoryItem` com `locationId: String? = null` e `rowVersion: Long = 0L` (defaults preservam construtores/testes existentes) e `observeContents` com `e.location_id AS location_id`, `e.row_version AS row_version`; `InventoryRow`/`LocationMappers` mapeiam; a seleção guarda `id → (locationId, rowVersion)` lidos da lista.
  - **B**: nova consulta só para o lote. Duplicaria a listagem/consulta (contraria "não criar listagem paralela" e Art. II.5).
  - **C**: validar apenas existência/status na transação, sem versão por exemplar. Mais simples, mas não detecta edição/movimentação concorrente desde a seleção (risco de sobrescrita de histórico/estado; falha no requisito 18/19).
- **Vantagens A**: uma consulta/lista; concorrência alinhada à ficha; sem migração de schema.
- **Desvantagens A**: dois campos novos no modelo de leitura e na consulta; impactos pequenos em mappers/testes (aditivos).
- **Impactos**: `LocationModels.kt` (InventoryItem), `InventoryDao.kt` (LocationDao/InventoryRow), `LocationMappers.kt`; testes de mapeamento/lista; `LabelLocationItemsTest`/`LocationsTest` continuam válidos (named/defaults).
- **Riscos**: esquecer de atualizar todos os construtores (defaults + compilação); nenhum risco de schema.
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — extensão aditiva da leitura com `locationId` e `rowVersion` (defaults; sem schema novo, sem migração).

### D-041-06 — Destino igual à origem real (divergência com a regra individual)

- **Situação atual (confirmada no código)**: o fluxo individual **permite** mover para a mesma localização quando há observação preenchida (`exemplar_move_note_required` = «Escolha outro local ou escreva uma observação.»); o `MoveSheet` oferece todas as localizações ativas. A seção 10.3/18 da 041 pede "não permitir movimentar um exemplar para sua própria localização atual, conforme as regras existentes" e "Destino diferente da origem real".
- **Necessidade**: cumprir o requisito do lote sem alterar o fluxo individual nem ignorar exemplares inválidos.
- **Alternativas**:
  - **A (recomendada)**: no lote, bloquear quando o destino for a origem real de qualquer selecionado (mesmo com observação): a tela valida antes de prosseguir, informa quais/cantos exemplares já estão no destino e permite revisar/desmarcar; o repositório repete a validação e recusa o lote inteiro. O fluxo individual permanece exatamente como está (registro de nota na mesma localização continua permitido).
  - **B**: imitar o individual (permitir se houver observação). Contraria a regra 10.3/18 para o lote e permite uma operação sem mudança de localização em massa.
  - **C**: alterar o individual para bloquear também. Fora do escopo e potencial regressão na individual (impeditivo).
- **Vantagens A**: atende ao pedido; protege histórico (sem "movimentações" sem mudança de origem em lote); individual intacto.
- **Desvantagens A**: coexistência de duas regras (individual × lote) — documentar e confirmar com o responsável.
- **Impactos**: validação no VM e no repositório; mensagem/aviso; decisão registrada.
- **Riscos**: se o responsável quiser o lote idêntico ao individual, reabrir D-041-06 e ajustar (sem impacto estrutural).
- **Recomendação**: **A**.
- **Status**: **confirmada em 2026-12-31** (clarificação): opção **A** — bloquear no lote (aviso + ação para desmarcar os exemplares já no destino); fluxo individual inalterado.

### D-041-07 — Seletor de destino e identificação do destino

- **Situação atual**: o `MoveSheet` individual usa `ExposedDropdownMenuBox` com «Sem localização» + localizações ativas (`state.locations`), exibindo apenas `location.name`; a árvore (`LocationsScreen`) usa profundidade/indentação e a etiquetagem monta caminho hierárquico (`"Pai / Filho"`) em `LabelsViewModel.buildAvailable`.
- **Necessidade**: reaproveitar o seletor existente (seção 10) e desambiguar nomes semelhantes (10.2) sem alterar o individual.
- **Alternativas**:
  - **A (recomendada)**: extrair o campo de destino do `MoveSheet` para um composable reutilizável (ex.: `LocationTargetField`) com parâmetros default que preservam exatamente o comportamento/texto individual (nome simples, mesma ordem); o fluxo de lote usa o mesmo componente com caricatura de caminho hierárquico (nomes dos ancestrais separados por ` / `), ordenado pela árvore de localizações ativas; opções: «Sem localização» + todas as ativas (incluindo sublocalizações da origem).
  - **B**: criar um segundo seletor independente para o lote. Simplifica o individual, mas duplica componente equivalente (contraria a seção 10 e Art. II.5).
  - **C**: alterar o `MoveSheet` individual para mostrar caminho. Muda a experiência individual (risco de regressão).
- **Vantagens A**: um único componente; individual inalterado; desambiguação no lote.
- **Desvantagens A**: pequena refatoração de UI no `ExemplarDetailScreen.kt` (extração neutra), coberta por testes instrumentados do fluxo individual.
- **Impactos**: `ExemplarDetailScreen.kt` (extração; comportamento idêntico), novo componente em `ui/components` ou `feature/locations`, `strings.xml`.
- **Riscos**: regressão visual no individual (testes `ExemplarDetail*` e instrumentados; CA-824/825).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — extração neutra do campo de destino do sheet individual; caminho hierárquico no lote.

### D-041-08 — Observação da operação

- **Situação atual**: o individual tem `OutlinedTextField` com `exemplar_move_note` («Observação da movimentação (opcional)»), `singleLine`, sem limite adicional no ViewModel; `onMove` faz `moveNote.trim().ifBlank { null }` e grava em `MovementEntity.note`; não mexe em `exemplar.notes`.
- **Necessidade**: reaproveitar conceito/regras (seção 12), opcional, aplicada a todos os registros (12.1), sem campo paralelo (12.3).
- **Alternativas**:
  - **A (recomendada)**: uma observação única por operação, mesmo rótulo/string e mesma regra (trim, vazio→null), reaproveitando o mesmo `OutlinedTextField` no sheet de destino; replicada no `note` de cada `movement`.
  - **B**: observação por exemplar. Amplia UI/escopo sem pedido.
  - **C**: observação obrigatória. Contraria a seção 12.2.
- **Vantagens A**: simples, consistente com o individual, rastreável.
- **Desvantagens A**: todos os exemplares da operação compartilham a mesma nota (intencional pelo pedido).
- **Impactos**: VM/estado, sheet de destino, testes de histórico/observação.
- **Riscos**: confundir `note` da movimentação com `exemplar.notes` (testes explícitos de não sobrescrita).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — observação única replicada em cada `movement.note`; não sobrescreve `exemplar.notes`.

### D-041-09 — Identificador comum da operação em lote

- **Situação atual**: `movement` não tem `batch_id`; `AppDatabase.VERSION = 9`; backup usa `data/diecast.db` (todas as tabelas exportáveis).
- **Necessidade**: avaliar (seção 13.5); não criar coluna/tabela automaticamente. Requisitos de histórico atendem com registro individual por exemplar (13.1–13.4); não há requisito de agrupar/exibir por operação nem de desfazer.
- **Alternativas**:
  - **A (recomendada)**: **não** criar identificador comum nesta versão; manter v9 sem migração; cada exemplar com seu `movement`; a unidade da operação fica na transação.
  - **B**: coluna `batch_id` em `movement` (migração 9→10, índice, backup/restauração, testes de migração, data-model, telas de histórico). Sem requisito que a justifique.
- **Vantagens A**: zero migração, zero risco de schema/backup; atende 13.1–13.6.
- **Desvantagens A**: não é possível agrupar visualmente por operação nem desfazer por lote (registrado como melhoria futura).
- **Impactos**: nenhum de banco.
- **Riscos**: nenhum imediato; se um requisito futuro de desfazer for aprovado, exige migração e aprovação próprias.
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — sem identificador de lote (sem coluna/tabela/migração; schema v9 permanece).

### D-041-10 — Desfazer movimentação em lote

- **Situação atual**: não existe desfazer para movimentação individual; `movement` é imutável; não há identificador de operação.
- **Necessidade**: decisão de escopo (seção 22) — não implementar automaticamente.
- **Alternativas**:
  - **A (recomendada)**: fora de escopo nesta versão; registrar como melhoria futura (exigiria identificador de lote, validação de alterações posteriores por exemplar, origem restaurada incluindo NULL, transação e confirmação próprias).
  - **B**: implementar desfazer agora. Amplia escopo, banco, UI, testes e riscos; contraria "não implementar automaticamente".
- **Vantagens A**: escopo enxuto e seguro; foco no valor central.
- **Desvantagens A**: o usuário usa a movimentação em lote (sem desfazer) como qualquer movimentação atual.
- **Impactos**: nenhum além do registro em "Fora de escopo"/melhoria futura.
- **Recomendação**: **A**.
- **Status**: **confirmada em 2026-12-31** (clarificação): opção **A** — sem desfazer nesta versão; melhoria futura.

### D-041-11 — Contrato de repositório e transação

- **Situação atual**: `ExemplarRepository.move` (individual, transação única, `setLocation` + `movement` + audit, `StaleWrite`); `LocationRepositoryImpl.archive(MoveTo)` já faz lote atômico no repositório de localizações; `TransactionRunner.inTransaction` centraliza `withTransaction`.
- **Necessidade**: atomicidade (seção 17), não duplicar regra, não alterar o individual, validar tudo antes.
- **Alternativas**:
  - **A (recomendada)**: adicionar à interface `ExemplarRepository` um método de lote (`moveMany(requests: List<ExemplarMoveRequest>, toLocationId: String?, note: String?): DomainResult<Int>`) e implementar em `ExemplarRepositoryImpl` com **uma** `transactionRunner.inTransaction`; extrair no impl um helper privado `applyMove` (utilizado por `move` e `moveMany`) para não duplicar regra; validações na transação (destino ativo/existente, exemplares existentes/OWNED, origem real ≠ destino, sem duplicados, sem lista vazia, `row_version` igual à esperada); qualquer falha → lança (rollback). Erros tipados existentes (`DomainError.NotFound/Validation/Blocked/StaleWrite/Storage`) e mensagens pt-BR.
  - **B**: chamar `move` em loop. **Não** garante atomicidade (cada chamada abre transação); vedado pela seção 17.
  - **C**: colocar o lote em `LocationRepository`. Possível (já tem precedente no `archive`), mas espalha a regra de movimentação de exemplares em outro repositório; o individual continuaria em `ExemplarRepository`.
- **Vantagens A**: um lugar para a regra de movimentação de exemplar; lote e individual compartilham o mesmo helper; transaction único; individual sem mudança de assinatura/comportamento.
- **Desvantagens A**: interface e impl de `ExemplarRepository` ganham método; mocks/fakes de teste precisam implementar (buscar implementações existentes na tarefa).
- **Impactos**: `ItemRepositories.kt` (interface + `ExemplarMoveRequest`), `ExemplarRepositoryImpl.kt` (helper + `moveMany`), testes de repositório; `LocationRepository` intocado.
- **Riscos**: regressão no `move` individual (helper com mesmo comportamento; testes existentes + novos); implementações/fakes de `ExemplarRepository` (compilação guia).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — `ExemplarRepository.moveMany` em transação única, com helper compartilhado com `move` e erros tipados.

### D-041-12 — Estado, execução, feedback e mensagens

- **Situação atual**: a tela de conteúdo tem VM pequeno (combine de `observeActive` + `observeContents` + `findById`); `LocationsViewModel` usa `busy` + `message` (snackbar) e `LocationsMessage` (plurais em `strings.xml`); `LocationContentsScreen` não tem snackbar nem `Scaffold` bottom bar.
- **Necessidade**: estado do modo, validação, execução única, mensagens, rotação/recuperação (FR-806–FR-842).
- **Alternativas**:
  - **A (recomendada)**: ampliar `LocationContentsViewModel` com estado/etapas do modo de seleção e operações (`startSelection`, `onToggle`, `onSelectVisible`, `onSelectAll`, `onClearAll`, `onQueryChange`, `onProceed`, `onDestinationChange`, `onNoteChange`, `onConfirm`, `onCancel`, `onDismissMessage`); `selected: Map<String, SelectedItem>` com `locationId` e `rowVersion`; `query` no estado; `destinationId` + flag `destinationChosen` (para distinguir «não escolhido» de «Sem localização»); `saving/executing`; `message` (snackbar) e resultados/erros; execução em `viewModelScope` (sobrevive à rotação); a UI observa `state` e desenha. Mensagens novas em `strings.xml` (plurais `location_batch_move_success`, etc.), reutilizando as existentes de busca/ações/observação.
  - **B**: `rememberSaveable`/estado local na tela. Perde execução na rotação e dificulta testes; descartado.
  - **C**: VM separado só de lote. Duplica acesso à lista/filtro; o modo é da mesma tela (D-041-02).
- **Vantagens A**: testável sem UI (JVM), única fonte de verdade, estado sobrevive à rotação, mensagens e validações no VM + repositório.
- **Desvantagens A**: VM cresce (mitigar com classes de estado puras/testes).
- **Impactos**: `LocationContentsViewModel.kt`, `LocationContentsScreen.kt`, `strings.xml`, novos testes de VM/UI.
- **Riscos**: regressão na busca/vazios (R-041-02); estado restaurado inválido (reconciliação, R-041-11).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — estado/execução no `LocationContentsViewModel`, resultado via Flow, mensagem após sucesso e reconciliação da seleção.

### D-041-13 — Dependências, ajuda contextual e manual

- **Situação atual**: nenhuma biblioteca/serviço novo é necessário; `HelpContextualCoverageTest` fixa 36 telas/rotas; manual em `specs/002-manual-usuario` e `ManualContentRepository`/`AssetManualContentRepository`.
- **Necessidade**: seções 40 e 31; preservar ajuda.
- **Alternativas**:
  - **A (recomendada)**: zero dependências; zero rota nova (D-041-02); atualizar na implementação os tópicos existentes de Localizações/Exemplares (ajuda contextual) e o manual do usuário (como acessar, selecionar, pesquisar, selecionar todos, destino, Sem localização, observação, sublocalizações, confirmar, cancelar, histórico, resultado e a permanência da movimentação individual); `HelpContextualCoverageTest` permanece verde sem alterar a contagem.
  - **B**: nova tela/rota e novo tópico de ajuda. Exige manifesto, contagem e mais escopo.
- **Vantagens A**: muda só conteúdo textual; sem impacto em testes de contagem.
- **Desvantagens A**: a ação aparece no tópico existente, não em tópico próprio.
- **Impactos**: arquivos de ajuda/manual na implementação (tarefas específicas).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — sem dependência nova; ajuda contextual/manual nos tópicos existentes.

### D-041-14 — Desempenho e metas provisórias

- **Situação atual**: a lista usa `AdaptiveGrid` lazy; a busca é filtro em memória; o projeto tem metas R.7 (lista < 1 s; busca < 300 ms) e `AdValidationPerformanceTest` como precedente de teste de desempenho.
- **Necessidade**: suportar 1.000 exemplares sem travar (seção 30; V.8/V.9).
- **Alternativas**:
  - **A (recomendada)**: manter lista lazy e filtro em memória; seleção em `Set`/`Map` (O(1)); executar o lote em uma transação com operações em lote no DAO (inserir movimentos com `insertAll` se disponível ou loop inside transação) e **uma** atualização por exemplar via `setLocation` (row_version); contadores derivados das consultas; metas provisórias a medir e registrar: busca ≤ 300 ms sobre 1.000; abertura do modo ≤ 1 s; lote de 100 ≤ 2 s; lote de 1.000 ≤ 10 s (AVD API 36); sem ANR.
  - **B**: processar na thread principal ou recarregar a lista item a item. Vedado por FR-854.
- **Vantagens A**: simples, medível, sem nova infraestrutura.
- **Desvantagens A**: metas provisórias até medição (declaradas como tal, Art. V.9).
- **Impactos**: consulta/dão (opcional `insertAll`), testes de performance/VM com 1.000 itens; nenhum requisito de otimização prematura.
- **Riscos**: lote de 1.000 lento em aparelho fraco (medir; se necessário, otimizar inserção com `insertAll` dentro da mesma transação, sem mudar semântica).
- **Recomendação**: **A**.
- **Status**: **aprovada em 2026-12-31** (aprovação em bloco): opção **A** — metas provisórias de desempenho (NFR-801), a medir e registrar.

## Impactos previstos (não implementados)

| Camada | Arquivo/componente | Alteração prevista |
|---|---|---|
| Domínio | `core/domain/.../model/LocationModels.kt` | `InventoryItem` ganha `locationId`/`rowVersion` (defaults). |
| Domínio | `core/domain/.../repository/ItemRepositories.kt` | `ExemplarMoveRequest`; `ExemplarRepository.moveMany(...)` (aditivo). |
| Dados | `core/data/.../db/dao/InventoryDao.kt` | `observeContents` seleciona `e.location_id`, `e.row_version`; `InventoryRow` ampliado. |
| Dados | `core/data/.../mapper/LocationMappers.kt` | mapeia os novos campos. |
| Dados | `core/data/.../repository/ExemplarRepositoryImpl.kt` | helper `applyMove` compartilhado; `moveMany` transacional. |
| Dados | `AppDatabase`, `DatabaseSchema`, backup, `LocationRepositoryImpl` | **Sem alteração.** |
| App | `feature/locations/LocationContentsScreen.kt`/`LocationContentsViewModel.kt` | modo de seleção, estado, validações, execução, mensagens, barra fixa/diálogos. |
| App | `feature/locations/LocationsScreen.kt`/`LocationsViewModel.kt` | item «Mover exemplares» no menu do cartão. |
| App | `navigation/AppNavHost.kt` | argumento opcional `mover` na rota de conteúdo (retrocompatível). |
| App | `feature/catalog/ExemplarDetailScreen.kt` | extração neutra do campo de destino (D-041-07) — comportamento individual idêntico. |
| App | `ui/components/` ou `feature/locations/` | componente do seletor de destino (caminho hierárquico) reutilizado. |
| App | `res/values/strings.xml` | chaves/plurais `location_batch_*`; reutilização das existentes. |
| Ajuda/manual | `feature/help` e manual (`specs/002-manual-usuario`) | atualização textual dos tópicos existentes na implementação. |
| Testes | `core/data`, `core/domain`, `app/src/test`, `app/src/androidTest` | novos testes de `moveMany`, leitura, VM, UI/acessibilidade e regressão do individual. |

## Riscos de regressão (resumo)

Detalhados em `spec.md` (R-041-01…R-041-11): movimentação individual (impeditivo), pesquisa/lista existente, extensão de leitura, ajuda contextual, ambiguidade de «selecionar todos», divergência origem=destino, desempenho com 1.000, concorrência/morte do app, backup/relatórios, nomes semelhantes e seleção restaurada.

## Encaminhamento

- Nenhuma decisão acima foi aplicada ao código; todas aprovadas em 2026-12-31 (portões G2/G3 atendidos).
- Implementação (após autorização expressa — G6): seguir `plan.md` e `tasks.md`, com testes e evidências; depois, futura AFTC usando `T041-001…T041-093` e a matriz proposta em `tasks.md`/`spec.md`.
