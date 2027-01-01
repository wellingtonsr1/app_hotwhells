# Feature Specification: Movimentação em Lote de Exemplares entre Localizações

**Feature Branch**: `041-movimentacao-lote-exemplares`

**Created**: 2026-12-31

**Status**: ESPECIFICAÇÃO, PESQUISA, MODELO, CONTRATOS, PLANO, TAREFAS E ANÁLISE ELABORADOS — DECISÕES D-041-01…D-041-14 APROVADAS EM 2026-12-31 — IMPLEMENTAÇÃO NÃO INICIADA (AGUARDA AUTORIZAÇÃO EXPRESSA — G6)

**Input**: User description: "Permitir movimentar vários exemplares entre localizações em uma única operação, inclusive para Sem localização, com observação opcional e registro individual no histórico, reaproveitando ao máximo os recursos existentes do Diecast Collector. A movimentação individual deverá permanecer integralmente disponível, inclusive pelo Catálogo, sem qualquer regressão."

> **Numeração**: `041-movimentacao-lote-exemplares` está livre; a última SPEC é `040-comprovantes-vendas-trocas`. Nenhum diretório, arquivo ou requisito com identificador 041 existia antes desta etapa.
>
> **Convenção de IDs desta SPEC**: `FR-8xx` (requisitos funcionais), `NFR-8xx` (não funcionais), `BR-8xx` (regras de negócio), `CA-8xx` (critérios de aceite) e `T041-NNN` (cenários de teste; coincidem com os IDs da futura matriz AFTC). Decisões técnicas: `D-041-NN`, em [`research.md`](research.md).

## Contexto verificado no projeto

Análise feita no código e nos registros existentes em 2026-12-31 (HEAD `9fb077c`, banco v9). Nenhuma movimentação em lote existia: não há rota, tela, string, DAO, caso de uso ou teste com esse nome.

- **Localizações** (`core/domain/.../model/LocationModels.kt`; `core/data/.../db/entity/LocationEntity.kt`; `dao/InventoryDao.kt`; `repository/SupportRepositories.kt`; `feature/locations/`): `location` tem `type`, `name`, `parent_id` (hierarquia livre, FK RESTRICT), `archived_at`. `LocationTree` monta a árvore e deriva o total da subárvore (não há contador armazenado). `LocationDao` oferece `observeActive`, `observeOwnedCounts`, `findOwnedExemplarIdsAt` e `observeContents` — CTE recursiva que lista exemplares **OWNED** da localização **e das sublocalizações**, com `location_name` real de cada exemplar. `LocationRepositoryImpl.archive` já implementa um **lote atômico** na política `MoveTo` (transação única, `setLocation` com `row_version`, um `movement` por exemplar, `auditLogWriter`), com a regra "a primeira versão vencida desfaz o lote inteiro".
- **Tela de Localizações** (`LocationsScreen.kt`, `LocationsViewModel.kt`): árvore em grade adaptativa; busca por nome (`locationSearchMatches`); FAB «Adicionar»; cartão com contagem e ações «Adicionar sublocalização», «Renomear», «Etiquetar»; menu de três pontos com «Excluir» (diálogo com política: mover exemplares ou arquivar; destinos = locais ativos exceto a própria e descendentes; bloqueia com sublocalização ativa).
- **Detalhamento da localização** (`LocationContentsScreen.kt`, `LocationContentsViewModel.kt`): mostra os exemplares OWNED da localização e sublocalizações («Inclui as sublocalizações»), ordenados por fabricante/modelo/código; busca inline (`LocationSearchField` + `locationSearchMatches` sobre o título «Fabricante · Modelo»), estado vazio e sem resultado; ações «Etiquetar esta localização» e «Etiquetar itens»; grade adaptativa (`AdaptiveGrid`, 300 dp); toque abre a ficha do exemplar. Localização arquivada continua visível com aviso (`inventory_archived_notice`).
- **Movimentação individual** (`core/domain/.../repository/ItemRepositories.kt`; `core/data/.../repository/ExemplarRepositoryImpl.kt`; `feature/catalog/ExemplarDetailScreen.kt`/`ExemplarDetailViewModel.kt`): a ficha tem «Mover» → sheet **Mover** com «Mover para» (dropdown com «Sem localização» + localizações ativas), «Observação da movimentação (opcional)», Cancelar e Mover, e a seção «Histórico de movimentação». `ExemplarRepository.move(id, toLocationId, expectedRowVersion, note)` grava em transação única: `setLocation` (com `row_version`), um `MovementEntity` (id UUID, `at`, `from_location_id`, `to_location_id`, `note`) e `history_entry` (`location_id`, origem→destino). `StaleWrite` abre o conflito e oferece recarregar/repetir. Regra individual atual: a mesma localização só é aceita **com observação** («Escolha outro local ou escreva uma observação.»); sem isso, erro. Sucesso: «Localização atualizada.».
- **Pontos de acesso à movimentação individual**: a ficha do exemplar (`Destination.ExemplarDetail`, rota `exemplar/{exemplarId}`), aberta pelo Catálogo, por Duplicados, pela pesquisa e por outras listas. A movimentação individual pelo Catálogo é a mesma ficha — não existe outro fluxo.
- **Histórico** (`MovementEntity`; `MovementDao` em `InventoryDao.kt`): tabela imutável (`movement`), FK RESTRICT para exemplar e localizações, índices `(exemplar_id, at DESC)`, `from_location_id`, `to_location_id`; `observeByExemplar`; `insert` ABORT; nunca é atualizada nem apagada. `history_entry` registra a trilha de auditoria.
- **Sem localização**: `exemplar.location_id` e `movement.from_location_id`/`to_location_id` aceitam NULL; a opção «Sem localização» já existe no seletor individual e em filtros de relatório; `ExemplarEntity` representa ausência de local com NULL (nunca sentinela).
- **Pesquisa existente**: `locationSearchMatches` (termos alfanuméricos como prefixo de palavras do nome, sem acento, caixa ou ordem) é usada na árvore de localizações (nome) e no conteúdo da localização (título `Fabricante · Modelo`). Não há filtros por localização, código ou condição na tela; a pesquisa é client-side sobre a lista já carregada.
- **Seleção múltipla existente**: apenas em etiquetagem (`LabelSelectionScreen.kt`, `LabelsViewModel.kt`): linha com `Checkbox`, `selectedIds`, «Selecionar todos»/«Desmarcar todos», contagem, barra fixa no rodapé e seleção no `SavedStateHandle`. Não há pesquisa nessa tela; a seleção é limitada ao escopo do preset. Não há seleção múltipla em Localizações/Exemplares.
- **Persistência e transações**: Room, `AppDatabase.VERSION = 9`, 37 entidades; `TransactionRunner.inTransaction` (Room `withTransaction`); `AuditLogWriter.record` para `history_entry`; `exemplar.row_version` sustenta a concorrência (Art. I.12); `setLocation` incrementa versão e `updated_at`.
- **Backup e restauração**: `FileBackupService` gera ZIP com `data/diecast.db`, imagens e metadados; `DatabaseSchema.TABLES`/`EXPORT_TABLES` já incluem `location` e `movement`; restaurar valida e troca o banco. Nenhuma mudança de formato é necessária.
- **Integrações**: relatórios observam `locationDao().observeActive()` (filtro por localização) e leem o banco; etiquetagem usa exemplares/localizações e o histórico `source = "label"`; anúncios/negociações/comprovantes/financeiro leem e escrevem suas próprias tabelas sem depender de `location_id` para estado; a movimentação individual já altera só `location_id`, `movement` e `history_entry`.
- **Ajuda e documentação**: ajuda contextual por tela (`feature/help`; `HelpContextualCoverageTest` com contagem fixa de 36 telas e rotas no manifesto) e manual embarcado (`specs/002-manual-usuario`, `AssetManualContentRepository`/`ManualContentRepository`). Nenhum tópico menciona movimentação em lote.

## Clarifications

### Session 2026-12-31

Respostas dadas pelo próprio pedido do responsável e pelas clarificações de 2026-12-31 (decisões registradas em `research.md`; todas aprovadas em 2026-12-31):

- Q: A movimentação em lote substitui a individual? → A: Não. É capacidade adicional; a individual permanece integralmente disponível, inclusive pelo Catálogo. Regressão na individual é impeditiva.
- Q: Quantos exemplares a operação deve suportar? → A: De 1 a pelo menos 1.000, sem limite arbitrário; volumes compatíveis com os limites do projeto (10.000 exemplares no acervo).
- Q: A pesquisa será criada ou reutilizada? → A: Reutilizada integralmente (campo, critério, comportamento, vazios e desempenho), inclusive durante a seleção; não haverá segunda pesquisa.
- Q: As seleções sobrevivem a mudanças de pesquisa? → A: Sim; pesquisar outro modelo não limpa seleções anteriores.
- Q: «Selecionar todos» é ambíguo? → A: Deve haver ações distintas e rotuladas: resultados da pesquisa versus todos os exemplares do escopo da localização, além de «Desmarcar todos»; nunca selecionar exemplares não visíveis sem informar.
- Q: Qual é o destino? → A: Localização principal, sublocalização, outra localização ativa válida, ou **Sem localização**, reaproveitando o seletor de localização da movimentação individual; destino igual à origem real de um exemplar não é permitido.
- Q: A observação é obrigatória? → A: Não; é opcional, reutiliza o campo e as regras do fluxo individual, e vale para os registros de histórico da operação; não sobrescreve as observações do exemplar.
- Q: Cada exemplar tem registro próprio no histórico? → A: Sim: um registro `movement` por exemplar, com origem real, destino, data/horário e a observação da operação; histórico anterior preservado; nada de origem genérica.
- Q: A operação é atômica? → A: Sim: tudo ou nada na mesma transação; não é aceito sucesso parcial; rollback em qualquer falha.
- Q: O que acontece se um exemplar for alterado/removido durante a seleção? → A: A operação é recusada por inteiro com mensagem clara; o app não ignora exemplares inválidos nem informa sucesso parcial.
- Q: Desfazer última movimentação em lote? → A: Decisão de escopo; não faz parte desta versão (registrada como melhoria futura). Nenhuma tabela/coluna nova será criada para isso.
- Q: Haverá identificador comum da operação em lote? → A: Não nesta versão; não há requisito de agrupamento/exibição por operação e a criação de coluna/tabela exigiria migração e aprovação. Registro do histórico permanece por exemplar.
- Q: Haverá novos pontos de acesso no Catálogo? → A: Não nesta versão; o Catálogo continua com a movimentação individual pela ficha. Pontos de acesso em escopo: detalhamento da localização e menu do cartão da localização (ver D-041-01).
- Q: Novas dependências, migração de banco ou mudança de backup? → A: Não; schema v9, backup e restauração permanecem; nenhuma migração.
- Q: Ajuda contextual e manual? → A: Atualizados na implementação, nos tópicos existentes; nenhuma rota nova no manifesto se o modo de seleção for embutido na tela de conteúdo (ver D-041-02).
- Q: No lote, o que fazer quando o destino escolhido é a localização real de um dos exemplares selecionados? → A: Bloquear o avanço no lote, com aviso (quantidade/exemplares) e ação para desmarcar os exemplares que já estão no destino; o repositório repete a validação e recusa o lote inteiro. O fluxo individual permanece como está (mesma localização aceita com observação). Decisão D-041-06 confirmada pelo responsável em 2026-12-31.
- Q: Por onde o usuário deve acessar a movimentação em lote nesta versão? → A: Pelo botão «Mover exemplares» no detalhamento da localização e pelo item «Mover exemplares» no menu de três pontos do cartão (mesmo fluxo); nenhum ponto novo no Catálogo. Decisão D-041-01 confirmada pelo responsável em 2026-12-31.
- Q: Com uma pesquisa ativa, o que a ação «Selecionar todos (M)» deve selecionar? → A: Todo o escopo da localização (incluindo sublocalizações e itens fora da pesquisa), com aviso e confirmação antes quando houver filtro ativo; «Selecionar resultados (N)» marca apenas os N exibidos; «Desmarcar todos» limpa a seleção mantendo a pesquisa. Decisão D-041-04 confirmada pelo responsável em 2026-12-31.
- Q: A movimentação em lote desta versão deve oferecer uma ação «Desfazer»? → A: Não. Desfazer fica fora do escopo desta versão e registrado como melhoria futura; sem tabela/coluna nova, sem migração e sem estado extra. Decisão D-041-10 confirmada pelo responsável em 2026-12-31.
- Q: No modo de seleção, o que deve acontecer ao tocar em um exemplar da lista? → A: Tocar em qualquer ponto da linha (ou no checkbox) alterna a seleção apenas daquele exemplar; a ficha do exemplar só abre fora do modo de seleção.
- Q: As decisões técnicas restantes (D-041-02, D-041-03, D-041-05, D-041-07, D-041-08, D-041-09, D-041-11, D-041-12, D-041-13 e D-041-14) estão aprovadas? → A: Sim. Aprovadas em bloco pelo responsável em 2026-12-31, conforme a recomendação de `research.md` (opção A em todas). Decisões D-041-01…D-041-14 aprovadas; implementação aguarda autorização expressa (G6).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Mover vários exemplares de uma localização (Priority: P1)

A partir da localização aberta, o usuário entra em **Mover exemplares**, marca alguns exemplares da lista (ou usa «Selecionar todos»), escolhe o destino (inclusive **Sem localização**), informa uma observação opcional, confere o resumo e confirma. Os exemplares passam para o destino e cada um recebe sua movimentação no histórico.

**Why this priority**: é o valor central — eliminar a repetição de 90 ou centenas de movimentações individuais.

**Independent Test**: abrir uma localização com exemplares fictícios; tocar em «Mover exemplares»; selecionar 3 exemplares; escolher outra localização; confirmar; verificar vínculo, histórico individual, contadores e mensagem de sucesso.

**Acceptance Scenarios**:

1. **Given** uma localização com exemplares OWNED, **When** o usuário toca em «Mover exemplares», **Then** a tela entra em modo de seleção com a mesma listagem e a mesma pesquisa, contagem zerada e ações de seleção/cancelar.
2. **Given** o modo de seleção com 1, 10 ou 90 exemplares marcados, **When** o usuário Prossegue, escolhe o destino e confirma, **Then** todos são movidos em uma única operação, a mensagem de sucesso informa a quantidade e o destino com plural correto, e a tela volta ao modo normal.
3. **Given** exemplares selecionados e destino **Sem localização**, **When** confirma, **Then** o vínculo de localização fica NULL, os exemplares continuam OWNED, e cada histórico registra a origem real → Sem localização.
4. **Given** observação preenchida, **When** confirma, **Then** cada registro de movimentação dos exemplares movimentados contém a observação; sem observação, os registros ficam sem nota e o exemplar mantém suas observações próprias.

### User Story 2 - Pesquisar, selecionar em várias buscas e distinguir «selecionar» (Priority: P1)

O usuário pesquisa «CKS», marca 15 exemplares; pesquisa «Hot Wheels», marca 25; pesquisa outro modelo, marca 50; a seleção anterior é preservada. As ações «Selecionar resultados (N)», «Selecionar todos (M)» e «Desmarcar todos» são distintas e informam o que fazem.

**Why this priority**: é o fluxo real de organizar a coleção por fabricante/modelo sem perder o que já foi escolhido.

**Independent Test**: com 145 exemplares fictícios e a pesquisa retornando 20, conferir os rótulos com contagem; selecionar resultados, selecionar todos (com confirmação por incluir itens fora da pesquisa), desmarcar um, desmarcar todos, pesquisar sem resultado e continuar com a seleção anterior.

**Acceptance Scenarios**:

1. **Given** seleção ativa, **When** o termo de pesquisa muda, **Then** as seleções anteriores permanecem e a contagem continua correta.
2. **Given** pesquisa ativa com N resultados e M exemplares no escopo, **When** o usuário toca em «Selecionar resultados (N)», **Then** apenas os N são marcados; **When** toca em «Selecionar todos (M)», **Then** o app informa que incluirá os exemplares fora da pesquisa e exige confirmação antes de marcar todos.
3. **Given** pesquisa sem resultados, **Then** aparece o estado vazio existente, a seleção anterior permanece, é possível limpar a pesquisa e continuar a movimentação.
4. **Given** «Desmarcar todos», **Then** só a seleção é limpa; a pesquisa permanece. «Cancelar» sai do modo de seleção.

### User Story 3 - Sublocalizações, múltiplas origens e destino dentro da hierarquia (Priority: P1)

A localização aberta mostra exemplares dela e das sublocalizações, cada um com sua localização real. O usuário pode selecionar exemplares de origens diferentes; a confirmação agrupa as origens com contagem; cada histórico registra a origem real do respectivo exemplar. O destino pode ser uma sublocalização da origem, mas nunca a própria origem real de um exemplar selecionado.

**Why this priority**: a árvore já é mostrada no detalhamento; mover em lote sem respeitar a origem real corromperia o histórico.

**Independent Test**: com exemplares em «Estante» e «Estante / Prateleira 1», selecionar 60 + 30; destino «Caixa Preta - 02»; conferir resumo por origem, históricos com origens reais; tentar destino «Estante» com exemplares que já estão nela (bloqueio e mensagem); tentar destino «Estante / Prateleira 2» (permitido).

**Acceptance Scenarios**:

1. **Given** exemplares selecionados de mais de uma origem, **When** o resumo é exibido, **Then** cada origem aparece com sua contagem, o destino e o total; não há origem genérica.
2. **Given** um exemplar selecionado cuja origem real é o destino, **When** o usuário tenta prosseguir, **Then** a tela bloqueia, informa quais exemplares já estão no destino e permite revisar a seleção; o repositório repete a validação.
3. **Given** exemplares de sublocalizações, **Then** eles só são movidos se explicitamente selecionados; nenhum descendente é movido automaticamente pela escolha da localização principal.

### User Story 4 - Preservar a movimentação individual e todos os fluxos existentes (Priority: P1)

A ficha do exemplar continua com **Mover**, o mesmo dialog, Sem localização, observação opcional e histórico; pelo Catálogo também. Nada de novo é exigido para mover um exemplar.

**Why this priority**: critério impeditivo — qualquer regressão na movimentação individual reprova a entrega.

**Independent Test**: repetir o roteiro da movimentação individual pela ficha e pelo Catálogo (abrir a ficha a partir do Catálogo), mover para localização e para Sem localização, com e sem observação, cancelar; comparar com o comportamento atual.

**Acceptance Scenarios**:

1. **Given** a ficha de um exemplar, **When** o usuário toca em Mover, **Then** o sheet atual abre com os mesmos campos e ações; o fluxo não exige modo de seleção nem lista.
2. **Given** a ficha aberta a partir do Catálogo, **Then** Mover funciona como antes.
3. **Given** ações existentes (etiquetagem, busca, contadores, anúncios, negociações, relatórios, backup), **Then** continuam funcionando; a novidade não remove nem dificulta ações.

### User Story 5 - Cancelar, errar, repetir e sobreviver a interrupções sem duplicar (Priority: P2)

Cancelar em qualquer etapa não grava nada. Toque duplo/toques repetidos/rotação/interrupção não duplicam registros nem deixam operação parcial. Falhas de banco ou no histórico desfazem tudo.

**Why this priority**: movimentar 90+ exemplares em falha parcial seria corrupção de acervo.

**Independent Test**: cancelar na seleção, no destino e na confirmação; simular toque duplo; rotacionar; matar o app no meio; simular falha na inserção de histórico; conferir zero alterações e dados íntegros.

**Acceptance Scenarios**:

1. **Given** seleção/destino/observação preenchidos, **When** o usuário cancela antes de confirmar, **Then** nenhum exemplar, contador ou histórico muda; se houver dados a descartar, o app pede confirmação.
2. **Given** confirmação e toque duplo, **Then** uma única operação é executada; durante a execução há indicação de andamento e o botão não aceita nova confirmação.
3. **Given** falha simulada de banco ou de registro de histórico, **Then** o lote inteiro é desfeito e o usuário vê mensagem clara em pt-BR.
4. **Given** exemplar removido, arquivado, vendido, movido ou editado após o início da seleção, **When** confirma, **Then** a operação é recusada por inteiro, sem ignorar o exemplar, e a seleção é revisada.

### User Story 6 - Refletir em todo o app e integrar sem efeitos colaterais (Priority: P2)

Depois da movimentação, listagens, contadores (origem, destino, superiores), árvore, Catálogo, detalhe, histórico, etiquetagem, relatórios e backup refletem o estado novo. Anúncios, negociações, financeiro e comprovantes ficam iguais.

**Why this priority**: o valor depende de o restante do app enxergar a mudança na hora.

**Independent Test**: após mover em lote, conferir as telas sem reiniciar; gerar etiquetas; conferir anúncio ativo, negociação, financeiro; gerar e restaurar backup.

**Acceptance Scenarios**:

1. **Given** movimentação concluída, **Then** origem/destino/superiores atualizam contagens; os exemplares saem da origem (ou aparecem com a nova localização real quando o destino está dentro do escopo); o Catálogo e a ficha mostram a nova localização.
2. **Given** exemplar com anúncio ativo, negociação, histórico financeiro e fotos, **When** movido em lote, **Then** esses dados e regras não mudam.
3. **Given** backup gerado após a movimentação, **Then** ao restaurar, vínculos, históricos e observações estão preservados.

### User Story 7 - Interface consistente, responsiva e acessível (Priority: P2)

O modo de seleção segue a identidade Material 3, funciona em compacta/média/expandida, retrato/paisagem, tablets/dobráveis, fonte ampliada e temas claro/escuro, com TalkBack, alvos ≥ 48 dp, contraste e sem depender só de cor.

**Why this priority**: requisito permanente da Constituição (Art. VII, IV.6).

**Independent Test**: fluxo de seleção em compacta/paisagem/tablet; TalkBack ativo; fonte 200%; tema escuro; rolar até o último item com as barras fixas visíveis.

**Acceptance Scenarios**:

1. **Given** fonte 200% ou tela compacta, **Then** rótulos, contagem, checkbox e botões são legíveis e alcançáveis, sem corte ou sobreposição; a barra fixa não cobre o último item.
2. **Given** TalkBack ativo, **Then** cada linha anuncia identificação e estado selecionado/não selecionado; a contagem selecionada e o resultado da ação são anunciados; não se depende só de cor.

### Edge Cases

- Localização vazia, com sublocalizações vazias, ou com exemplares só em sublocalizações.
- Exemplares da mesma variante/modelo (duplicados de coleção) selecionados separadamente.
- Pesquisa retornando muitos, poucos ou nenhum resultado; termo alterado/limpo/fechado; seleção de exemplares filtrados.
- «Selecionar todos» com pesquisa ativa (itens não visíveis); confirmação de inclusão.
- Destino igual à origem real de parte dos selecionados; destino removido/arquivado; destino sublocalização da origem; destino «Sem localização»; destino já contendo exemplares; destino com nome semelhante a outro.
- Exemplar removido, arquivado, vendido, movido ou editado após a seleção; sublocalização modificada; localização de origem inexistente.
- Lista grande (500, 1.000, acervo inteiro); rolagem até o último item com barra fixa; fonte ampliada; paisagem.
- Toque duplo, tentativas simultâneas, rotação, recriação da Activity, morte do processo, retorno à tela com execução em andamento.
- Falha de banco, falha no registro de histórico, disco cheio, rollback; interrupção inesperada.
- Localização aberta arquivada; exemplar sem localização movido individualmente (regressão do individual).
- Acessibilidade com TalkBack; seleção anunciada; confirmação e erro acessíveis.

## Requirements *(mandatory)*

### Functional Requirements

#### Escopo, pontos de acesso e fluxo

- **FR-801**: A movimentação em lote MUST ser uma capacidade adicional para mover **1 ou mais exemplares OWNED** da localização aberta (e sublocalizações) para um destino, em uma única operação; a movimentação individual MUST permanecer disponível e inalterada. (Art. IV, VI.9)
- **FR-802**: A tela de detalhamento da localização (`LocationContents`) MUST oferecer a ação **Mover exemplares** quando houver exemplares no escopo, sem remover, ocultar ou dificultar as ações existentes («Etiquetar esta localização», «Etiquetar itens», busca, voltar, ajuda) e sem excesso de botões. (Art. IV, VII)
- **FR-803**: O menu de três pontos do cartão da localização na árvore (`LocationsScreen`) MUST incluir **Mover exemplares** ao lado de «Excluir», levando ao **mesmo** fluxo da FR-802 (sem implementação independente). (Art. II.5)
- **FR-804**: Nenhum novo ponto de acesso será incluído no Catálogo nesta versão; a movimentação individual pelo Catálogo (ficha do exemplar) MUST permanecer com o comportamento atual. (D-041-01)
- **FR-805**: O modo de seleção MUST usar a listagem e a pesquisa existentes da tela de conteúdo (mesma consulta, ordem, escopo e filtro), sem criar listagem paralela; ao sair do modo, a tela MUST voltar ao comportamento normal com a pesquisa funcionando. (Art. II.5, VII.13)
- **FR-806**: No modo de seleção a interface MUST indicar o modo, mostrar a quantidade selecionada, marcar visual e semanticamente cada exemplar como selecionado/não selecionado, e oferecer «Selecionar resultados (N)», «Selecionar todos (M)» (quando aplicável), «Desmarcar todos», «Cancelar» e a ação principal **Mover N exemplares** (plural correto; desabilitada com zero selecionados). (Art. IV)

#### Preservação da movimentação individual

- **FR-807**: O fluxo individual da ficha MUST permanecer íntegro: ação **Mover**, sheet **Mover** com «Mover para» (seletor), «Sem localização», «Observação da movimentação (opcional)», «Cancelar» e «Mover», e a seção «Histórico de movimentação». (Art. I, IV)
- **FR-808**: O usuário MUST NOT ser obrigado a entrar no modo de seleção, selecionar em lista, usar o fluxo em lote ou executar etapas novas para mover um único exemplar. (seção 5.1 do pedido)
- **FR-809**: A movimentação individual MUST continuar disponível em todos os pontos de acesso atuais, inclusive pela ficha aberta a partir do Catálogo, com o mesmo resultado e regras de antes. (FR-804)
- **FR-810**: Regras de negócio, validações, transação e persistência das movimentações PODEM ser compartilhadas (ex.: atualização de vínculo + registro de histórico), desde que o comportamento individual não mude e sem duplicar regra. (Art. II.5)

#### Seleção múltipla

- **FR-811**: A seleção MUST permitir marcar 1 exemplar, vários, todos os resultados/todos do escopo; desmarcar um; desmarcar todos; ver a quantidade selecionada; cancelar; prosseguir. No modo de seleção, tocar em qualquer ponto da linha (ou no `Checkbox`) MUST alternar a seleção apenas daquele exemplar; a ficha do exemplar só abre fora do modo de seleção. (Art. IV; clarificação 2026-12-31)
- **FR-812**: A seleção MUST ser por identificador único de exemplar (`exemplar_id`); marcar um exemplar MUST NOT marcar irmãos da mesma variante/modelo; exemplares duplicados de coleção são unidades selecionáveis independentes. (Art. I.3)
- **FR-813**: Cada linha MUST identificar o exemplar com os dados já disponíveis na listagem atual: título «Fabricante · Modelo», código interno, localização real e condição; dados adicionais só entram se já existirem na linha, sem duplicação desnecessária. (seção 8.1)
- **FR-814**: A seleção MUST ser preservada quando o texto da pesquisa muda, ao limpar/fechar/reabrir a busca e ao alternar fabricante/modelo; o termo da pesquisa MUST NOT limpar seleções anteriores. (seção 9.1)
- **FR-815**: Pesquisa sem resultados MUST exibir o estado vazio existente, preservar as seleções anteriores, permitir limpar a pesquisa e permitir continuar com os exemplares já selecionados. (seção 9.3)
- **FR-816**: Não haverá limite arbitrário de exemplares; a seleção e a movimentação MUST suportar 1, 10, 20, 50, 90, 100, 500 e 1.000 exemplares (e o volume do acervo) quando a localização os contiver. (seção 6)
- **FR-817**: **Selecionar resultados (N)** MUST marcar apenas os N resultados da pesquisa atual (os exibidos), preservando os já selecionados; o rótulo MUST informar a quantidade. (seção 9.2)
- **FR-818**: **Selecionar todos (M)** MUST marcar todos os exemplares do escopo da localização (incluindo sublocalizações), inclusive os não visíveis pela pesquisa atual; quando houver pesquisa ativa, MUST informar que incluirá os exemplares fora da pesquisa e exigir confirmação antes de marcar; sem pesquisa, marca os M exibidos. (seção 9.2)
- **FR-819**: **Desmarcar todos** MUST remover toda a seleção, mantendo a pesquisa; MUST NOT ser confundido com «Cancelar» (que sai do modo). (seção 9.2)
- **FR-820**: O estado selecionado MUST ser indicado por caixa de marcação e estado semântico, nunca apenas por cor. (Art. IV.6, VII.10)
- **FR-821**: A seleção, a pesquisa e a observação MUST sobreviver à rotação e recriação da Activity e, quando possível, à morte do processo (`SavedStateHandle`); ao recarregar, a seleção MUST ser reconciliada com a lista atual e exemplares que saíram do escopo/elegibilidade MUST ser sinalizados e impedir o avanço até a revisão (FR-837). (Art. IV.7)
- **FR-822**: **Cancelar**/voltar no modo de seleção MUST sair do modo sem gravar nada; se houver seleção ou observação preenchida, MUST pedir confirmação para descartar; o botão voltar do Android segue a mesma regra. (seção 20)

#### Destino e sublocalizações

- **FR-823**: Depois de selecionar, o usuário MUST escolher o destino: localização principal, sublocalização, outra localização ativa válida, ou **Sem localização**; o seletor MUST reaproveitar o padrão do seletor individual (campo dropdown com «Sem localização» + localizações ativas), com o caminho hierárquico para desambiguar nomes semelhantes; localizações arquivadas MUST NOT ser oferecidas. (seções 10, 10.2; D-041-07)
- **FR-824**: **Sem localização** MUST ser um destino válido com as regras atuais: `location_id = NULL`, `to_location_id = NULL`, `from_location_id` = origem real; o exemplar permanece OWNED no acervo; nada é excluído/arquivado; estado, disponibilidade e financeiro não mudam. (seção 10.1)
- **FR-825**: O destino MUST ser diferente da origem real de **cada** exemplar selecionado; havendo exemplar cuja origem real é o destino, o app MUST bloquear o avanço com mensagem clara (indicando os exemplares/quantidade), permitir revisar a seleção e repetir a validação no repositório; MUST NOT ignorar silenciosamente exemplares inválidos. (seções 10.3, 18; D-041-06)
- **FR-826**: O escopo da listagem MUST continuar sendo a localização aberta e suas sublocalizações, com o aviso «Inclui as sublocalizações» e a localização real em cada linha; exemplares de sublocalizações só são movidos se explicitamente selecionados; a movimentação MUST usar a origem real de cada exemplar; o destino PODE ser uma sublocalização da origem, sem alterar a hierarquia. (seções 11, 11.2, 11.4)
- **FR-827**: **Selecionar todos (M)** cobre a localização aberta e sublocalizações (toda a hierarquia do escopo); a confirmação MUST informar, quando houver mais de uma origem: origens agrupadas com contagem por origem, total de exemplares, localização de destino e a quantidade de localizações de origem envolvidas. (seções 11.3, 14.2)

#### Observação da movimentação

- **FR-828**: A tela de destino/observação MUST reaproveitar o campo «Observação da movimentação (opcional)» do fluxo individual, com as mesmas regras de formatação, tamanho, validação e persistência; uma única observação por operação; vazia/em branco → `note = NULL`; MUST NOT sobrescrever `exemplar.notes`; MUST NOT criar campo paralelo. (seções 12, 12.3)
- **FR-829**: Quando informada, a observação MUST ser gravada no `note` de cada registro `movement` dos exemplares movimentados, e cada exemplar MUST exibir sua movimentação com a observação no histórico. (seções 12.1, 13)

#### Confirmação e resultado

- **FR-830**: Antes de executar, MUST existir confirmação explícita em diálogo com componente padrão, contendo origem, destino, quantidade de exemplares selecionados, observação (quando houver), pergunta e ações **Cancelar** e **Confirmar movimentação**; nada é gravado antes da confirmação. (seção 14)
- **FR-831**: Caso de origem única: o resumo MUST mostrar «Origem: X», «Destino: Y» (ou «Sem localização»), «Exemplares selecionados: N», «Observação: …» (se houver) e a pergunta. (seções 14, 14.1)
- **FR-832**: Caso de múltiplas origens: o resumo MUST agrupar as origens com a contagem de cada uma, o destino e o total. (seção 14.2)
- **FR-833**: Após sucesso, listagens, contadores (origem, destino, superiores), árvore, Catálogo, detalhes e históricos MUST refletir o estado novo sem reiniciar o app e sem recarga manual por item; a tela MUST sair do modo de seleção, limpar seleção/observação e permanecer na localização aberta. (seção 15)
- **FR-834**: Após sucesso, MUST ser exibida mensagem em pt-BR com plural correto e destino explícito (ex.: «1 exemplar movimentado para Caixa Preta - 02.», «90 exemplares movimentados para Sem localização.»). (seção 15)

#### Validação, atomicidade, duplicidade, cancelamento e erros

- **FR-835**: A execução MUST validar antes: lista não vazia e sem IDs duplicados; exemplares existentes e elegíveis (OWNED); destino nulo ou existente/ativo; destino diferente da origem real de cada exemplar; versão lida de cada exemplar (`row_version`) coerente com o início da seleção; qualquer falha → operação recusada por inteiro, com mensagem clara; nenhum sucesso parcial. (seções 17, 18)
- **FR-836**: A execução MUST ocorrer em **uma única transação** que altera `exemplar.location_id` (com `row_version`/`updated_at` conforme `setLocation`), insere um `movement` por exemplar e grava a trilha `history_entry` por exemplar; tudo ou nada; rollback em qualquer falha; MUST NOT repetir a ação individual sem garantia de atomicidade. (seções 13.4, 17; Art. I; R.8)
- **FR-837**: Se um exemplar for removido, arquivado, vendido, movido ou editado após o início da seleção, a operação MUST ser recusada por inteiro com mensagem clara; a seleção MUST ser revisada (exemplares inválidos sinalizados) e MUST NOT ignorar inválidos. (seção 18)
- **FR-838**: A concorrência MUST ser detectada por exemplar com `row_version`; qualquer versão divergente MUST impedir toda a gravação e informar o conflito (sem sobrescrita silenciosa). (Art. I.12)
- **FR-839**: Toque duplo, toques repetidos, repetição rápida e tentativas simultâneas MUST resultar em no máximo uma execução; durante a execução a interface MUST informar andamento, impedir nova confirmação e permanecer responsiva (fora da thread principal); MUST NOT gerar históricos duplicados. (seção 19)
- **FR-840**: Rotação/recriação da Activity durante a seleção ou o processamento MUST preservar seleção, pesquisa e observação e MUST NOT duplicar a operação; morte do processo MUST deixar o banco em estado consistente (tudo ou nada); ao reabrir, a tela MUST refletir o estado real e reconciliar a seleção restaurada. (seções 17, 19)
- **FR-841**: Cancelar antes da confirmação em qualquer etapa (seleção, destino, confirmação) MUST não movimentar exemplar, não criar histórico e não alterar dado/contador; a navegação MUST retornar ao ponto apropriado; cancelar a confirmação/destino MUST voltar à seleção preservando-a; após a transação iniciada não há cancelamento parcial. (seções 15, 20)
- **FR-842**: Erros MUST ser tratados com mensagens claras e acionáveis em pt-BR, sem exceção técnica exposta, registrando diagnóstico sem dados sensíveis: localização de origem inexistente, destino inexistente/arquivado, exemplar inexistente/removido/alterado, destino igual à origem, nenhum selecionado, falha de banco, falha no histórico, falha/interrupção na transação, aplicativo encerrado, operação duplicada, falha de atualização da interface e dados inconsistentes. (seção 21; V.6, V.7)
- **FR-843**: O histórico MUST permanecer consistente com a localização atual: nunca existir `movement` sem a alteração correspondente nem alteração de `location_id` sem o `movement` previsto; ambos na mesma transação. (seção 13.4)
- **FR-859**: Localização aberta arquivada: o aviso existente MUST ser mantido; a movimentação em lote é permitida para destino ativo ou Sem localização, com as mesmas validações; destino arquivado MUST NOT ser oferecido nem aceito. (seção 21; FR-823)

#### Preservação de dados, integrações e documentação

- **FR-844**: A operação MUST alterar exclusivamente `exemplar.location_id` (com `row_version`/`updated_at` pelo mecanismo existente), um registro `movement` por exemplar e a trilha `history_entry` por exemplar; MUST preservar identificadores, modelo, fabricante, série, escala, cor, variante, fotos, condição, estado, valores, datas, observações do exemplar, histórico anterior, vínculos financeiros, anúncios, negociações e comprovantes. (seção 16)
- **FR-845**: A movimentação MUST NOT criar, excluir ou duplicar exemplares; MUST NOT alterar valores, criar movimento financeiro, alterar disponibilidade, condição, estado, encerrar/reativar anúncios, criar/encerrar negociações, alterar comprovantes, fotografias ou a hierarquia de localizações. (seção 16)
- **FR-846**: O Catálogo (localização exibida, pesquisa, filtros, detalhes, listagens) MUST refletir o novo vínculo sem reiniciar; pesquisas e filtros existentes MUST NOT ser alterados. (seção 23)
- **FR-847**: A etiquetagem (localizações, exemplares, seleção, códigos, QR, compartilhamento/exportação) MUST ser preservada; a movimentação MUST NOT gerar nem imprimir etiquetas; etiquetas futuras usam os dados atualizados. (seção 24)
- **FR-848**: Anúncios, negociações e financeiro (SPEC 007, 038, 039) MUST permanecer inalterados pela movimentação: estado de anúncios, disponibilidade, negociações, vendas, trocas, registros financeiros, comprovantes e históricos não mudam; regras desses módulos não são modificadas. (seção 25)
- **FR-849**: Relatórios MUST refletir a localização atual em contagens e filtros, sem duplicidades, preservando dados financeiros e históricos e sem alterar cálculos/critérios existentes. (seção 26)
- **FR-850**: Backup e restauração MUST permanecer com o formato atual; backups futuros incluem os vínculos, históricos e observações resultantes; a restauração preserva localizações/exemplares/sublocalizações/observações, sem duplicidade e com compatibilidade com backups antigos. (seção 27)
- **FR-851**: A funcionalidade MUST funcionar 100% offline, sem internet, conta ou serviço externo, sem novas dependências. (seção 31; VI.10)
- **FR-852**: A interface MUST seguir a identidade Material 3 existente (cores, tipografia, espaçamentos, componentes, diálogos, menus, mensagens, navegação) e ser responsiva em compacta/média/expandida, retrato/paisagem, tablets/dobráveis, fontes ampliadas e temas claro/escuro; barras fixas MUST NOT cobrir os últimos itens (insets/`Scaffold`/padding); rolagem até o último; voltar (app/Android) coerente, sem pilhas desnecessárias; sem corte/sobreposição. (seção 28; Art. VII)
- **FR-853**: A funcionalidade MUST ser acessível: TalkBack, descrições semânticas, identificação dos exemplares, estado de seleção, anúncio da quantidade selecionada, alvos ≥ 48 dp, ordem de foco coerente, contraste ≥ 4.5:1, fontes ampliadas, erros acessíveis, confirmação acessível e nenhuma dependência exclusiva de cor. (seção 29; IV.6, VII.10)
- **FR-854**: A funcionalidade MUST suportar os volumes de FR-816 sem travamento, ANR, bloqueio da interface, consultas desnecessárias, recargas repetitivas, atualização individual desnecessária de contadores, processamento pesado na thread principal ou consumo excessivo de memória; MUST NOT sacrificar integridade para obter desempenho. (seção 30; Art. V.8, V.9)
- **FR-855**: A movimentação em lote MUST NOT abrir/guiar fluxos de anúncio, negociação, comprovante, etiqueta ou relatório. (seções 24, 25)
- **FR-856**: Ajuda contextual e manual do usuário MUST ser atualizados na implementação (tópicos existentes de Localizações/Exemplares), explicando acesso, seleção, selecionar todos/resultados, pesquisa durante a seleção, destino, Sem localização, observação, sublocalizações, confirmação, cancelamento, histórico, resultado e a permanência da movimentação individual. (seção 40)
- **FR-857**: A operação em lote MUST ofertar somente os exemplares e destinos válidos previstos nesta SPEC; exemplares de fora do escopo da localização aberta (outra localização não descendente) não podem ser alcançados por esta tela. (seção 11)
- **FR-858**: As mensagens MUST ser em pt-BR, com pluralização correta e destino explícito; erros com causa acionável; nenhuma mensagem técnica de exceção. (Art. IV.1; V.6)
- **FR-860**: Cancelar na escolha do destino ou na confirmação MUST voltar à seleção preservando seleção, pesquisa e observação. (FR-841)
- **FR-861**: **Desfazer** a última movimentação em lote MUST NOT ser implementado nesta versão; fica registrado como melhoria futura. (seção 22; D-041-10)
- **FR-862**: Identificação comum da operação em lote (coluna/tabela) MUST NOT ser criada nesta versão; o registro do histórico é por exemplar. (seção 13.5; D-041-09)

### Non-Functional Requirements

- **NFR-801**: Desempenho (metas provisórias, a medir e registrar): busca sobre 1.000 exemplares ≤ 300 ms (meta R.7); abertura do modo de seleção ≤ 1 s; movimentação de 100 exemplares ≤ 2 s e de 1.000 ≤ 10 s em dispositivo de referência (AVD API 36), sem ANR nem bloqueio da thread principal. (Art. V.8, V.9)
- **NFR-802**: Integridade e concorrência: transação única por operação; `row_version` por exemplar; rollback total; nenhum histórico órfão; schema v9 com FK ativas. (Art. I.5, I.10, I.12; R.8)
- **NFR-803**: Offline: 100% das operações em lote, seleção, pesquisa e confirmação funcionam sem internet, conta ou serviço externo. (VI.10)
- **NFR-804**: Acessibilidade: WCAG 2.1 AA na plataforma Android; TalkBack, rótulos semânticos, estado de seleção, anúncio da quantidade, 48 dp, contraste ≥ 4.5:1, fonte do sistema (inclusive 200%), ordem de foco, sem dependência só de cor. (IV.6; VII.10)
- **NFR-805**: Responsividade: compacta (< 600 dp), média (600–839 dp) e expandida (≥ 840 dp); retrato e paisagem; smartphones, tablets e dobráveis; insets e dobra; verificação e regressão por classe de janela. (Art. VII; V.10)
- **NFR-806**: Compatibilidade retroativa: Android 8+ (`minSdk 26`), `targetSdk 36`; banco v9 sem migração; backups antigos; todos os fluxos existentes preservados, especialmente a movimentação individual. (R.8, R.9, R.14)
- **NFR-807**: Manutenibilidade: regra no domínio/repositório, UI sem regra, sem duplicação, extensão retrocompatível dos componentes existentes (mesma consulta/listagem/pesquisa/seletor). (Art. II)
- **NFR-808**: Testabilidade: regras, seleção, filtro, validação, contagem e mensagens testáveis sem UI/rede; persistência/transação em banco real isolado; interface em Compose UI Test/instrumentado. (V.1, V.2, V.3)
- **NFR-809**: Privacidade e segurança: nenhum dado sensível em logs; sem permissões novas; sem coleta externa; sem rede. (III.8, R.9)
- **NFR-810**: Dependências e governança: nenhuma biblioteca/serviço novo; a Constituição não é alterada; decisão arquitetural registrada em ADR se necessária (ver `docs/adr-*.md`). (R.4, R.5)
- **NFR-811**: Consistência visual: tokens, tipografia, ícones, diálogos, menus e mensagens existentes; nenhuma segunda linguagem visual. (VII.9)
- **NFR-812**: Diagnóstico: erros tipados e correlacionáveis no log, sem conteúdo sensível nem exceção técnica para o usuário. (V.6, V.7)
- **NFR-813**: Documentação: ajuda contextual e manual atualizados na implementação; ADRs e rastreabilidade mantidos. (Art. IV; FR-856)
- **NFR-814**: Recuperação após interrupção: nenhuma operação parcial; após morte do app/reinício, o estado real do banco é exibido e a seleção reconciliada. (V.5; FR-840)

### Key Entities *(conceptual)*

- **Localização** (existente, `location`): árvore hierárquica (`parent_id`), com `archived_at`; origem (aberta + sublocalizações) e possíveis destinos.
- **Exemplar** (existente, `exemplar`): unidade física; `location_id` opcional (NULL = sem localização), `status` (OWNED/…), `row_version`, `updated_at`. A movimentação altera apenas o vínculo de localização e os campos de versão/atualização.
- **Movimentação** (existente, `movement`): registro imutável por exemplar (`id` UUID, `exemplar_id`, `at`, `from_location_id`, `to_location_id`, `note`); um por exemplar movido; nunca atualizado/apagado.
- **Trilha de auditoria** (existente, `history_entry`): registrada por exemplar para `location_id` (origem→destino), `source = "app"`.
- **Item de inventário** (modelo de leitura existente, `InventoryItem`/`InventoryRow`): visão de leitura usada pela listagem de conteúdo; extensão aditiva aprovada (D-041-05) com `locationId` (real) e `rowVersion`, para a validação e o resumo por origem (sem nova consulta de listagem; ver `data-model.md`).
- **Solicitação de movimentação** (objeto de domínio transitório, `ExemplarMoveRequest`): `exemplarId` + `expectedRowVersion`; não é persistido.
- **Operação em lote** (conceito transitório, não persistido): conjunto de solicitações + destino (`locationId` ou NULL) + observação opcional; executada em uma transação; sem identificador comum nesta versão (FR-862).
- **Observação da operação**: texto opcional único da operação, replicado em cada `movement.note`; não é coluna nova nem sobrescreve `exemplar.notes`.

### State transitions

#### Modo de seleção da localização (transitório de UI, não persistido)

| Estado | Como entra | Como sai | Efeito em dados |
|---|---|---|---|
| **Fora do modo** (normal) | Tela de conteúdo aberta; conclusão; cancelamento confirmado | Tocar «Mover exemplares» (tela ou menu do cartão) | Nenhum |
| **Selecionando** | Entrada no modo com a lista/pesquisa existentes | Cancelar/voltar (com descarte); tocar «Mover N exemplares»; queda para seleção vazia | Nenhum |
| **Escolhendo destino/observação** | Seleção com ≥ 1 exemplar e «Mover N exemplares» | Confirmar destino (vai a Confirmando); Cancelar (volta a Selecionando preservando); voltar | Nenhum |
| **Confirmando** | Destino/observação válidos | «Confirmar movimentação» (vai a Executando); Cancelar (volta a Escolhendo/secundariamente Selecionando) | Nenhum |
| **Executando** | Confirmação aceita | Sucesso (volta a Fora do modo) ou falha (volta a Selecionando com mensagem) | Transcrição atômica: tudo ou nada |

#### Exemplar e histórico (persistido)

`exemplar.location_id` (valor/ NULL) → novo valor/ NULL na transação; `row_version` incrementada; `movement` inserido (imutável); `history_entry` inserido. Não há estado persistido de «operação em lote»: a identidade da operação é transitória.

### Regras de negócio

- **BR-801**: Somente exemplares `OWNED` da localização aberta e de suas sublocalizações são listados/selecionados; vendidos e arquivados não entram. (LocationDao.observeContents)
- **BR-802**: O lote é atômico: uma transação; qualquer falha → zero alterações; nunca sucesso parcial. (FR-836)
- **BR-803**: Só `exemplar.location_id` muda (mais `row_version`/`updated_at` do mecanismo existente); para cada exemplar movido há exatamente um `movement` e uma trilha `history_entry`; nada mais. (FR-844)
- **BR-804**: No lote, o destino MUST ser diferente da origem real de cada exemplar, mesmo com observação; o fluxo individual mantém a regra atual (mesma localização aceita com observação). Confirmado em 2026-12-31 (clarificação; D-041-06). A tela oferece ação para desmarcar os exemplares já no destino.
- **BR-805**: «Sem localização» é destino válido; o exemplar permanece OWNED; nada é excluído/arquivado; estado/disponibilidade/financeiro não mudam. (FR-824)
- **BR-806**: Sublocalizações: cada exemplar usa sua origem real; nenhum descendente é movido automaticamente; destino pode ser sublocalização da origem; a hierarquia não muda. (FR-826)
- **BR-807**: Observação é opcional, única por operação e vale para todos os registros; não sobrescreve `exemplar.notes`; regras iguais às do individual. (FR-828)
- **BR-808**: Cada exemplar movido recebe 1 `movement` (origem real, destino, `at`, `note`) e 1 `history_entry`; sem duplicar; histórico anterior intacto. (FR-829, FR-843, FR-844)
- **BR-809**: «Selecionar resultados (N)» = só os resultados atuais; «Selecionar todos (M)» = todo o escopo (inclui sublocalizações e não visíveis), com confirmação quando há filtro; «Desmarcar todos» ≠ «Cancelar». (FR-817–FR-819)
- **BR-810**: Seleção por ID único; irmãos da mesma variante/modelo não são marcados juntos; duplicados de coleção são unidades distintas. (FR-812)
- **BR-811**: Confirmação obrigatória antes de gravar; cancelar antes da execução não grava nada. (FR-830, FR-841)
- **BR-812**: Execução única; toque duplo/repetição não duplica; em andamento impede nova confirmação. (FR-839)
- **BR-813**: Alteração desde o início da seleção (exemplar removido/arquivado/vendido/movido/editado; destino removido/arquivado) → recusa total com mensagem; não ignorar inválidos. (FR-835, FR-837)
- **BR-814**: Anúncios, negociações, comprovantes, financeiro, etiquetagem e relatórios: regras intactas; movimentação não altera esses dados nem disponibilidade/estado. (FR-847–FR-849)
- **BR-815**: Sem mudança de schema (v9), migração ou formato de backup; `location`/`movement` já fazem parte do backup. (FR-850, FR-862)
- **BR-816**: Sem novas dependências; offline. (FR-851)
- **BR-817**: «Desfazer» fora do escopo nesta versão (melhoria futura). (FR-861)
- **BR-818**: Sem nova rota/tela no manifesto de ajuda; a ação é modo na tela de conteúdo (D-041-02).
- **BR-819**: Movimentar exemplar com anúncio ativo, negociação, histórico financeiro ou fotos é permitido e não altera esses dados. (FR-845, FR-848)
- **BR-820**: Localização aberta arquivada: aviso mantido; movimentação permitida para destino ativo ou Sem localização; destino arquivado nunca oferecido/aceito. (FR-859)
- **BR-821**: Qualquer regressão na movimentação individual (ficha ou Catálogo) é impeditiva; a aprovação depende de comprovação. (seção 5.3)
- **BR-822**: A movimentação em lote não cria/exclui/duplica exemplares nem altera valores/condição/estado. (FR-845)
- **BR-823**: Mensagens em pt-BR com plural correto e destino explícito; erro com causa acionável; sem exceção técnica. (FR-858)
- **BR-824**: A ação «Mover exemplares» só aparece quando há exemplares no escopo (lista não vazia); sem exemplares, a tela mantém o estado vazio existente e não oferece a ação. (FR-802)
- **BR-825**: O estado de seleção/escolha/execução vive no ViewModel da tela de conteúdo (+ `SavedStateHandle`); a UI não guarda regra nem grava direto no banco. (NFR-807)

### Success Criteria *(mandatory)* — Critérios de aceite

- **CA-801**: A funcionalidade permite movimentar múltiplos exemplares (1, 10, 20, 50, 90, 100, 500, 1.000) em uma única operação confirmada, com sucesso integral. (FR-801, FR-811, FR-816, FR-854)
- **CA-802**: «Selecionar todos» marca o escopo completo (localização + sublocalizações), com rótulo/contagem e confirmação quando há pesquisa ativa. (FR-818, FR-827; BR-809)
- **CA-803**: «Desmarcar todos» limpa a seleção mantendo a pesquisa; não sai do modo. (FR-819; BR-809)
- **CA-804**: A pesquisa existente é reaproveitada (campo, critério, vazio, sem-resultado, desempenho), sem segunda pesquisa. (FR-805, FR-814, FR-815)
- **CA-805**: As seleções são preservadas ao alterar/limpar/refazer a pesquisa e ao alternar fabricante/modelo. (FR-814, FR-815; BR-809)
- **CA-806**: O destino pode ser escolhido entre localização principal, sublocalização e outra ativa, com desambiguação hierárquica. (FR-823)
- **CA-807**: O destino **Sem localização** é oferecido e grava `location_id = NULL`, `to_location_id = NULL` e `from_location_id` real, mantendo o exemplar OWNED. (FR-824; BR-805)
- **CA-808**: A observação é opcional; preenchida, vai para o `note` de cada movimentação; vazia, funciona sem nota; nunca altera `exemplar.notes`. (FR-828, FR-829; BR-807)
- **CA-809**: Cada exemplar efetivamente movido tem seu registro individual no histórico com origem real, destino, data/horário e observação. (FR-829, FR-836; BR-808)
- **CA-810**: Históricos anteriores são preservados integralmente; nada é apagado ou sobrescrito. (FR-844; BR-808)
- **CA-811**: A hierarquia é respeitada: exemplares de sublocalizações só são movidos se selecionados; a origem real de cada exemplar é usada; a hierarquia não muda. (FR-826, FR-827; BR-806)
- **CA-812**: A confirmação é obrigatória e mostra origem/origens agrupadas, destino, quantidade, observação (se houver) e pergunta; nada é gravado antes. (FR-830–FR-832; BR-811)
- **CA-813**: Cancelar em qualquer etapa antes da execução não move exemplar, não cria histórico e não altera contadores; a navegação retorna ao ponto apropriado. (FR-822, FR-841, FR-860; BR-811)
- **CA-814**: Movimentação inválida é impedida: sem seleção, destino inexistente/arquivado, destino igual à origem real, exemplar inexistente/removido/alterado, IDs duplicados, versão divergente. (FR-825, FR-835, FR-837; BR-804, BR-813)
- **CA-815**: A operação é atômica: falha em qualquer ponto desfaz tudo; não há movimentação parcial nem histórico sem alteração. (FR-836, FR-843; BR-802)
- **CA-816**: Toque duplo, repetição, rotação, recriação e interrupção não duplicam processamento nem registros. (FR-839, FR-840; BR-812)
- **CA-817**: Todos os demais dados do exemplar são preservados (identificadores, modelo, fabricante, série, escala, cor, variante, fotos, condição, estado, valores, datas, observações, histórico, vínculos). (FR-844, FR-845; BR-803, BR-822)
- **CA-818**: Após a conclusão, contadores da origem, do destino e das localizações superiores estão corretos sem reiniciar o app. (FR-833, FR-834; BR-803)
- **CA-819**: O Catálogo (localização exibida, pesquisa, filtros, detalhes, listagens) reflete a mudança sem reiniciar; filtros/pesquisas existentes não mudam. (FR-846)
- **CA-820**: A etiquetagem permanece íntegra; a movimentação não gera nem imprime etiquetas. (FR-847, FR-855)
- **CA-821**: Anúncios não são alterados (estado, encerramento, reativação, disponibilidade). (FR-845, FR-848; BR-819)
- **CA-822**: Negociações não são alteradas (abertas, concluídas, histórico, comprovantes). (FR-845, FR-848; BR-819)
- **CA-823**: O financeiro não é alterado (valores, lançamentos, cálculos, relatórios financeiros). (FR-845, FR-848)
- **CA-824**: A movimentação individual permanece integral (ficha: Mover, sheet, Sem localização, observação, histórico), sem etapas novas. (FR-807, FR-808, FR-810; BR-821)
- **CA-825**: A movimentação individual pelo Catálogo permanece funcionando igual. (FR-804, FR-809; BR-821)
- **CA-826**: A funcionalidade funciona 100% offline, sem conta/serviço/dependência nova. (FR-851; NFR-803)
- **CA-827**: A interface é consistente e responsiva (compacta/média/expandida, retrato/paisagem, tablets/dobráveis, fonte ampliada, temas claro/escuro), sem corte/sobreposição e sem barra fixa cobrindo o último item. (FR-852; NFR-805, NFR-811)
- **CA-828**: A funcionalidade é acessível (TalkBack, semântica, estado de seleção, anúncio da quantidade, 48 dp, contraste, foco, erros e confirmação acessíveis, sem depender só de cor). (FR-853; NFR-804)
- **CA-829**: Grandes volumes são suportados com responsividade e sem ANR/bloqueio, dentro das metas provisórias medidas e registradas. (FR-816, FR-854; NFR-801)
- **CA-830**: Não há regressão nos fluxos existentes; a suíte de regressão relacionada permanece verde e a movimentação individual é comprovada. (FR-807, FR-846–FR-850; NFR-806; BR-821)
- **CA-831**: Backup e restauração preservam vínculos, históricos e observações resultantes, sem duplicidade e com compatibilidade com backups antigos. (FR-850; BR-815)
- **CA-832**: O modo de seleção é acessível pela tela de conteúdo e pelo menu do cartão da localização, usando o mesmo fluxo; a ajuda contextual e o manual estão previstos para atualização na implementação. (FR-802, FR-803, FR-856)
- **CA-833**: Cada linha identifica o exemplar com os dados existentes; a seleção é por ID único; exemplares semelhantes/duplicados são selecionados individualmente. (FR-812, FR-813)
- **CA-834**: Erros (origem inexistente, destino inexistente/arquivado, exemplar removido/alterado, falha de banco/histórico/transação, interrupção, dados inconsistentes, localização arquivada) têm mensagem clara em pt-BR e comportamento seguro. (FR-842, FR-859)

## Cenários de teste

Os cenários `T041-001` a `T041-080` correspondem, na ordem, aos 80 cenários obrigatórios do pedido; `T041-081` a `T041-093` são complementares. A futura matriz AFTC deve reutilizar estes IDs.

| ID | Cenário | Fluxo esperado | Requisitos |
|---|---|---|---|
| **T041-001** | Movimentar 1 exemplar pelo detalhe | Ficha → Mover → destino → confirmar → vínculo e histórico | FR-807; CA-824 |
| **T041-002** | Movimentar 1 exemplar pelo Catálogo | Abrir ficha pelo Catálogo → Mover → destino → confirmar | FR-804, FR-809; CA-825 |
| **T041-003** | Movimentar 1 exemplar para outra localização | Destino localização ativa → histórico origem→destino | FR-807; CA-824 |
| **T041-004** | Movimentar 1 exemplar para Sem localização | Destino Sem localização → location NULL, OWNED | FR-824; CA-807 |
| **T041-005** | Movimentar 1 exemplar com observação | Observação preenchida → note no histórico | FR-828, FR-829; CA-808 |
| **T041-006** | Movimentar 1 exemplar sem observação | Observação vazia → note NULL, funciona | FR-828; CA-808 |
| **T041-007** | Cancelar a movimentação individual | Cancelar no sheet → nada muda | FR-807; CA-824 |
| **T041-008** | Consultar o histórico individual | Ficha → histórico após movimentação | FR-807, FR-843; CA-809 |
| **T041-009** | Movimentar individualmente após lote | Lote → ficha → Mover exemplar | FR-807, FR-810; CA-824 |
| **T041-010** | Selecionar 1 exemplar | Modo seleção → marcar 1 → contagem 1 | FR-811, FR-812; CA-801 |
| **T041-011** | Selecionar 10 exemplares | Marcar 10 → contagem 10 → Mover 10 | FR-811, FR-816; CA-801 |
| **T041-012** | Selecionar 90 exemplares | Marcar 90 em buscas → contagem 90 | FR-811, FR-814, FR-816; CA-801, CA-805 |
| **T041-013** | Selecionar todos os exemplares | «Selecionar todos (M)» → M marcados | FR-818, FR-827; CA-802 |
| **T041-014** | Selecionar parte dos exemplares | Marcar subconjunto → só eles | FR-811; CA-801 |
| **T041-015** | Desmarcar todos | «Desmarcar todos» → seleção 0, pesquisa mantida | FR-819; CA-803 |
| **T041-016** | Desmarcar um exemplar específico | Marcar 3 → desmarcar 1 → 2 | FR-811; CA-801 |
| **T041-017** | Selecionar exemplares do mesmo modelo | Dois exemplares iguais → marcar apenas um | FR-812; CA-833 |
| **T041-018** | Selecionar exemplares de modelos diferentes | Marcar modelos distintos → contagem correta | FR-811; CA-801 |
| **T041-019** | Selecionar exemplares com estados diferentes | LOOSE/SEALED/DAMAGED → todos selecionáveis | FR-811, FR-813; CA-833 |
| **T041-020** | Pesquisar e selecionar | Pesquisar modelo → marcar resultados | FR-814, FR-817; CA-804 |
| **T041-021** | Pesquisar outro modelo mantendo a seleção anterior | Buscar A → marcar; buscar B → A continua | FR-814; CA-805 |
| **T041-022** | Selecionar todos os resultados da pesquisa | «Selecionar resultados (N)» → só N | FR-817; CA-802 |
| **T041-023** | Pesquisar sem resultados | Termo sem resultado → estado vazio; seleção preservada | FR-815; CA-804, CA-805 |
| **T041-024** | Limpar a pesquisa | X/limpar → lista completa, seleção preservada | FR-814, FR-815; CA-805 |
| **T041-025** | Continuar com seleções após pesquisa sem resultado | Selecionar em A → buscar sem resultado → Mover N | FR-815; CA-805 |
| **T041-026** | Selecionar todos da localização com pesquisa ativa | «Selecionar todos (M)» com filtro → confirmação → M | FR-818, FR-827; CA-802 |
| **T041-027** | Movimentar para localização principal | Destino localização ativa → sucesso e contadores | FR-823, FR-833; CA-806, CA-818 |
| **T041-028** | Movimentar para sublocalização | Destino filho → vínculo no filho | FR-823, FR-826; CA-806 |
| **T041-029** | Movimentar para Sem localização | Lote → Sem localização → OWNED/ NULL | FR-824; CA-807 |
| **T041-030** | Movimentar exemplares de sublocalizações | Selecionar só exemplares de sublocalizações | FR-826, FR-827; CA-811 |
| **T041-031** | Movimentar exemplares de origens diferentes | Selecionar de A e A/sub → resumo agrupado | FR-827, FR-832; CA-811, CA-812 |
| **T041-032** | Tentar movimentar para a própria origem | Destino = origem real → bloqueio e mensagem | FR-825; CA-814 |
| **T041-033** | Tentar movimentar sem selecionar exemplares | Botão principal desabilitado/ausente | FR-806; CA-801 |
| **T041-034** | Destino removido antes da confirmação | Destino arquivado/removido → recusa total | FR-835, FR-837; CA-814 |
| **T041-035** | Movimentar em lote com observação | Observação → todos os notes iguais | FR-829; CA-808, CA-809 |
| **T041-036** | Movimentar em lote sem observação | Sem observação → notes NULL | FR-828; CA-808 |
| **T041-037** | Verificar o histórico de cada exemplar | Ficha de cada movido → registro próprio | FR-829, FR-836; CA-809 |
| **T041-038** | Verificar a origem real de cada exemplar | Históricos com origens distintas corretas | FR-826, FR-843; CA-809, CA-811 |
| **T041-039** | Verificar o destino registrado | Destino em cada movement | FR-829, FR-831; CA-809 |
| **T041-040** | Verificar a preservação dos históricos anteriores | Mover de novo → histórico antigo intacto | FR-844; CA-810 |
| **T041-041** | Verificar a ausência de históricos duplicados | Toque duplo/repetição → 1 registro por exemplar | FR-839; CA-816 |
| **T041-042** | Movimentações sucessivas do mesmo exemplar | A→B→C → histórico e localização finais | FR-829, FR-843; CA-809 |
| **T041-043** | Movimentar exemplar originalmente sem localização | Sem localização → destino no histórico individual | FR-824, FR-844; CA-807, CA-817 |
| **T041-044** | Cancelar a seleção | Cancelar no modo → nada muda | FR-822; CA-813 |
| **T041-045** | Cancelar a escolha do destino | Cancelar destino → volta à seleção | FR-841, FR-860; CA-813 |
| **T041-046** | Cancelar a confirmação | Cancelar resumo → volta, nada grava | FR-830, FR-841; CA-813 |
| **T041-047** | Remover um exemplar antes da confirmação | Exemplar removido → recusa total | FR-837; CA-814 |
| **T041-048** | Alterar um exemplar antes da confirmação | Editado/movido → row_version diverge → recusa | FR-837, FR-838; CA-814 |
| **T041-049** | Simular falha durante a transação | Falha no meio → rollback total | FR-836, FR-842; CA-815 |
| **T041-050** | Simular falha no registro do histórico | Insert de movement falha → rollback | FR-836, FR-843; CA-815 |
| **T041-051** | Interromper o aplicativo | Morte durante execução → tudo ou nada | FR-840; CA-816 |
| **T041-052** | Reabrir após a movimentação | Reiniciar → estado e histórico íntegros | FR-840, FR-850; CA-816 |
| **T041-053** | Executar toque duplo na confirmação | Dois toques → 1 operação | FR-839; CA-816 |
| **T041-054** | Rotacionar durante a seleção | Girar → seleção/filtro/observação mantidos | FR-821, FR-840; CA-816 |
| **T041-055** | Rotacionar durante o processamento | Girar executando → 1 operação, estado correto | FR-839, FR-840; CA-816 |
| **T041-056** | Atualizar contadores da origem | Após lote → contagem reduzida | FR-833, FR-834; CA-818 |
| **T041-057** | Atualizar contadores do destino | Após lote → contagem somada | FR-833, FR-834; CA-818 |
| **T041-058** | Atualizar contadores das superiores | Sublocalização → pai/raiz atualizados | FR-833, FR-834; CA-818 |
| **T041-059** | Atualizar o Catálogo | Ficha/lista do Catálogo → nova localização | FR-846; CA-819 |
| **T041-060** | Consultar o detalhe do exemplar | Ficha → localização e histórico novos | FR-833, FR-843; CA-809, CA-819 |
| **T041-061** | Gerar etiquetas após movimentação | Etiquetar localização/itens → dados novos | FR-847; CA-820 |
| **T041-062** | Movimentar exemplar com anúncio ativo | Lote → anúncio intacto | FR-845, FR-848; CA-821 |
| **T041-063** | Movimentar exemplar vinculado a negociação | Lote → negociação intacta | FR-848; CA-822 |
| **T041-064** | Movimentar exemplar com histórico financeiro | Lote → financeiro intacto | FR-848; CA-823 |
| **T041-065** | Movimentar exemplares com fotografias | Lote → fotos intactas | FR-844, FR-845; CA-817 |
| **T041-066** | Realizar backup após movimentação | Backup → zip contém vínculos/histórico | FR-850; CA-831 |
| **T041-067** | Restaurar backup após movimentação | Restaurar → vínculos/históricos/observações | FR-850; CA-831 |
| **T041-068** | Validar relatórios | Relatório por localização → contagens novas | FR-849; CA-830 |
| **T041-069** | Validar funcionamento offline | Modo avião → todo o fluxo funciona | FR-851; CA-826 |
| **T041-070** | Movimentar 100 exemplares | Lote 100 → sucesso, mensagem, contadores | FR-816, FR-854; CA-801, CA-829 |
| **T041-071** | Movimentar 500 exemplares | Lote 500 → sucesso sem travar | FR-816, FR-854; CA-801, CA-829 |
| **T041-072** | Movimentar 1.000 exemplares | Lote 1.000 → sucesso/desempenho medido | FR-816, FR-854; CA-801, CA-829 |
| **T041-073** | Movimentar todos de uma localização | «Selecionar todos (M)» → lote completo | FR-818, FR-827; CA-802 |
| **T041-074** | Localização vazia | Sem exemplares → sem ação/estado vazio | FR-802, FR-815; CA-832 |
| **T041-075** | Localização com sublocalizações vazias | Sublocalizações sem exemplares → lista só do que existe | FR-826; CA-811 |
| **T041-076** | Localizações com nomes semelhantes | Destino com caminho hierárquico → escolha correta | FR-823; CA-806 |
| **T041-077** | Destino já contendo exemplares | Lote para local com itens → adiciona, não substitui | FR-823, FR-844; CA-806, CA-817 |
| **T041-078** | Repetir movimentação em lote dos mesmos exemplares | Mover de volta os mesmos → novos registros | FR-829, FR-844; CA-809, CA-810 |
| **T041-079** | Movimentação individual após movimentação em lote | Ficha → Mover → funciona | FR-807; CA-824 |
| **T041-080** | Movimentação em lote após movimentação individual | Mover 1 → selecionar vário → lote funciona | FR-807, FR-810; CA-824 |
| **T041-081** | Exemplo das três buscas (90 exemplares) | CKS 15 + Hot Wheels 25 + outro 50 → 90 selecionados → resumo e sucesso | FR-814, FR-816, FR-827, FR-832; CA-805, CA-811 |
| **T041-082** | Busca existente preservada | Busca por nome na árvore e por título no conteúdo mantém critério atual | FR-805, FR-814; CA-804 |
| **T041-083** | Abrir pelo menu do cartão | Menu → Mover exemplares → mesmo modo de seleção | FR-803; CA-832 |
| **T041-084** | Cancelar com seleção/observação | Confirmar descarte → sair sem gravar; voltar → cancelar | FR-822, FR-841; CA-813 |
| **T041-085** | Selecionar todos com filtro (confirmação) | Confirmar inclusão → M marcados; cancelar → nada | FR-818; CA-802 |
| **T041-086** | Rótulo do botão principal | 1 → «Mover 1 exemplar»; 10/90 → plural; 0 → desabilitado | FR-806, FR-858; CA-801 |
| **T041-087** | Morte do processo na seleção | Reabrir → seleção reconciliada, inválidos sinalizados | FR-821, FR-840; CA-816 |
| **T041-088** | Acessibilidade com TalkBack | Anúncio de linha, estado, quantidade, confirmação | FR-853; CA-828 |
| **T041-089** | Classes de janela compacta/média/expandida | Retrato/paisagem, tablet/dobrável, sem corte | FR-852; CA-827 |
| **T041-090** | Tema claro e escuro | Contraste e legibilidade em seleção e confirmação | FR-852, FR-853; CA-827 |
| **T041-091** | Fonte ampliada (200%) | Textos quebram sem truncar contagem/ação | FR-852, FR-853; CA-827, CA-828 |
| **T041-092** | Localização aberta arquivada | Aviso; mover para destino ativo/Sem localização permitido; destino arquivado bloqueado | FR-859; CA-834 |
| **T041-093** | Origem inexistente/erro de banco na tela | Mensagem clara em pt-BR, sem exceção técnica; nada parcial | FR-842; CA-834 |

## Riscos de regressão e mitigação

| ID | Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|---|
| **R-041-01** | Regressão na movimentação individual (ficha/Catálogo) ao extrair o seletor de destino ou compartilhar regras. | Média | **Crítico (impeditivo)** | Manter o sheet individual com os mesmos textos, ordem e comportamento; extração neutra do campo de destino com parâmetros default; testes existentes + novos testes de UI do fluxo individual (CA-824, CA-825; BR-821). |
| **R-041-02** | Alterar o comportamento da pesquisa/lista existente (termo, vazio, fechar/reabrir) ao levá-la ao ViewModel. | Média | Alto | Preservar `LocationSearchField`, `locationSearchMatches`, `LocationNoResults` e textos; testes de regressão de busca e vazios; sem filtros novos. |
| **R-041-03** | Extensão de `InventoryItem`/`InventoryRow`/`observeContents` (locationId, rowVersion) impactar mappers/testes/consumidores. | Baixa | Médio | Campos aditivos com default; mesma consulta com duas colunas a mais; testes do mapper/lista existentes; conferir `LabelLocationItemsTest`/`LocationsTest`. |
| **R-041-04** | Criação de rota/tela nova quebrar `HelpContextualCoverageTest` (36 telas fixas) ou a navegação. | Baixa | Médio | D-041-02 aprovada: modo embutido na tela de conteúdo (sem rota nova); qualquer rota própria futura exigiria atualizar manifesto e teste na mesma tarefa. |
| **R-041-05** | Frase «selecionar todos» ambígua ou seleção silenciosa de itens fora do filtro. | Média | Alto | Ações distintas com contagem; confirmação ao incluir itens fora da pesquisa; textos explícitos (FR-817–FR-819; CA-802). |
| **R-041-06** | Regra de origem=destino divergente do fluxo individual (que aceita com observação). | Média | Médio | D-041-06 aprovada em 2026-12-31: bloquear no lote (com ação para desmarcar) e manter o individual; registrar a divergência. |
| **R-041-07** | Desempenho com 1.000 exemplares: transação longa, recomposição pesada, contadores. | Média | Alto | Uma transação com inserts/updates em lote; seleção em `Set`; lista lazy existente; contadores derivados das consultas; metas provisórias medidas (NFR-801). |
| **R-041-08** | Concorrência/edição concorrente ou morte do app durante a transação. | Baixa | Crítico | Transação única + `row_version` por exemplar + rollback; teste instrumentado/de integração com falha simulada e reinício. |
| **R-041-09** | Regressão em backup/restauração ou relatórios por mudança de dados. | Baixa | Médio | Não alterar schema/backup/relatórios; testes de backup/restore e relatório pós-lote (CA-831, T041-068). |
| **R-041-10** | Ambiguidade de destino com nomes semelhantes. | Média | Médio | Caminho hierárquico no seletor do lote; resumo de confirmação com o mesmo caminho (FR-823; CA-806). |
| **R-041-11** | Seleção restaurada após morte do processo apontar para exemplares já movidos/arquivados. | Baixa | Médio | Reconciliação com a lista atual; inválidos sinalizados e bloqueio do avanço; validação no repositório (FR-821, FR-837). |

## Dependências, premissas, limitações e fora de escopo

- **Dependências**: nenhuma nova biblioteca/serviço; depende apenas de Compose/Material 3, Room, Hilt e componentes já existentes.
- **Premissas**: o banco está na versão 9; `location`/`movement`/`history_entry` já existem e estão no backup; `observeContents` já define o escopo de exemplares OWNED da árvore; a ficha individual é o único fluxo de movimentação individual.
- **Limitações atuais preservadas**: a pesquisa continua por título «Fabricante · Modelo» (não por código/condição); não há movimentação em lote a partir de «Sem localização» nem do Catálogo; não há desfazer; não há identificador de operação em lote.
- **Fora do escopo** (seção 42 do pedido): reconstrução do módulo de Localizações; nova pesquisa independente; novo catálogo; novo sistema paralelo de histórico; alteração do financeiro, das regras de negociação, do gerador de anúncios ou da etiquetagem; sincronização em nuvem/serviços externos; reformulação arquitetural; alterações visuais não relacionadas; desfazer (melhoria futura); identificação comum de lote; novos pontos de acesso no Catálogo; alteração de schema/migração/backup.

## Decisões

Todas as decisões técnicas estão detalhadas com situação, necessidade, alternativas, vantagens, desvantagens, impactos, riscos, recomendação e status em [`research.md`](research.md). **Aprovadas em 2026-12-31** (D-041-01, 04, 06 e 10 na clarificação; as demais em bloco, conforme recomendação — opção A):

- **D-041-01** *(confirmada em 2026-12-31 — clarificação)*: pontos de acesso — botão no detalhe da localização + item no menu do cartão; sem ponto novo no Catálogo.
- **D-041-02** *(aprovada em 2026-12-31)*: modo de seleção embutido na tela de conteúdo (mesma lista/pesquisa; sem rota nova).
- **D-041-03** *(aprovada em 2026-12-31)*: escopo de exemplares e sublocalizações (manter `observeContents`; origem real por linha).
- **D-041-04** *(confirmada em 2026-12-31 — clarificação)*: semântica de «Selecionar resultados (N)» (só visíveis), «Selecionar todos (M)» (todo o escopo, com confirmação quando houver filtro) e «Desmarcar todos» (limpa a seleção, mantém a pesquisa).
- **D-041-05** *(aprovada em 2026-12-31)*: captura de `rowVersion`/`locationId` por exemplar (extensão aditiva da leitura, sem migração).
- **D-041-06** *(confirmada em 2026-12-31 — clarificação)*: destino igual à origem real — bloquear no lote, com aviso e ação para desmarcar os exemplares já no destino; o fluxo individual mantém a regra atual (mesma localização aceita com observação).
- **D-041-07** *(aprovada em 2026-12-31)*: seletor de destino — reaproveitar o padrão do individual (extração neutra) com caminho hierárquico no lote.
- **D-041-08** *(aprovada em 2026-12-31)*: observação única da operação replicada em cada `movement.note`; regras do individual.
- **D-041-09** *(aprovada em 2026-12-31)*: sem identificador de operação em lote (sem coluna/tabela/migração; v9 permanece).
- **D-041-10** *(confirmada em 2026-12-31 — clarificação)*: sem desfazer nesta versão (fora de escopo; melhoria futura).
- **D-041-11** *(aprovada em 2026-12-31)*: contrato de repositório `ExemplarRepository.moveMany` em transação única, com helper compartilhado com `move` e erros tipados.
- **D-041-12** *(aprovada em 2026-12-31)*: estado/execução no `LocationContentsViewModel`, resultado via Flow, mensagem após sucesso, reconciliação da seleção.
- **D-041-13** *(aprovada em 2026-12-31)*: sem nova dependência; ajuda contextual/manual nos tópicos existentes (atualização na implementação).
- **D-041-14** *(aprovada em 2026-12-31)*: critérios provisórios de desempenho (NFR-801), a medir e registrar.

## Rastreabilidade — requisitos existentes que precisam ser revalidados

| Requisito existente | Fonte | Por que revalidar | Evidência futura |
|---|---|---|---|
| Movimentação individual (ficha e Catálogo) | SPEC 024; FR-028/091; `ExemplarDetailViewModel.onMove` | Critério impeditivo; compartilha regra/transação e pode ter o seletor extraído | Testes existentes + UI/T041-001…008, 079–080 |
| Histórico de movimentação e observações | SPEC 003/024; `movement`; `MovementRow` | Reutilizado; origem real/nota/ordem | Testes de repositório + T041-035…043 |
| Localizações (árvore, contagem, exclusão com política, edição, etiquetagem) | SPEC 003; `LocationRepositoryTest` (12), `LocationTreeTest` (4), `LocationsViewModelTest` (4) | Tela e menu alterados; contadores/menu | Suíte existente + T041-056/058/061/083/092 |
| Pesquisa de localizações e de conteúdo | SPEC 019/039; `LocationsNameMatchesTest` (3) | Reutilizada/movida para o ViewModel | Suíte existente + T041-020–026, 082 |
| Etiquetagem | SPEC 023; `LabelSelectionScreen`, `LabelsViewModel` | Seleção múltipla reaproveitada; etiquetas após movimentação | Testes existentes + T041-061 |
| Anúncios, negociações, financeiro e comprovantes | SPEC 007/038/039/040; `Advertisement…`, `ExemplarAdAutoCloseTest`, `NegotiationRepositoryTest`, `FinanceRepositoryTest` | Garantir que a movimentação não altera estado/valores/regras | Suíte existente + T041-062…064 |
| Relatórios | SPEC 025; `ReportRepositoryImpl` | Filtro/contagem por localização | Testes existentes + T041-068 |
| Backup e restauração | SPEC 017/034; `BackupServiceTest`, `BackupIntegrityTest` | Novos vínculos/históricos no backup | Suíte existente + T041-066/067 |
| Acessibilidade e responsividade | Constituição IV.6/VII; testes de UI existentes | Nova interface de seleção e confirmação | T041-088…091; V.10 |
| Ajuda contextual e manual | `HelpContextualCoverageTest` (6), `specs/002-manual-usuario` | Prever atualização; contagem de telas | Teste existente + tarefa de documentação |

## Procedência e validação

- **Base analisada (não exaustiva)**: `AGENTS.md`, `specs/AGENTS.md`, `.specify/memory/constitution.md`, `LocationModels.kt`, `LocationEntity.kt`, `ExemplarEntity.kt`, `MovementEntity.kt`, `InventoryDao.kt`, `ExemplarRepositoryImpl.kt`, `SupportRepositories.kt` (LocationRepositoryImpl/archive), `ItemRepositories.kt`, `LocationMappers.kt`, `AppDatabase.kt`/`DatabaseSchema.kt`, `LocationsScreen.kt`/`LocationsViewModel.kt`, `LocationContentsScreen.kt`/`LocationContentsViewModel.kt`, `ExemplarDetailScreen.kt`/`ExemplarDetailViewModel.kt`, `LabelSelectionScreen.kt`/`LabelsViewModel.kt`, `HelpContextualCoverageTest.kt`, `strings.xml`, testes citados e SPECs 024/039/040.
- **Validação final**: checklist em [`checklists/requirements.md`](checklists/requirements.md); consistência em [`analysis.md`](analysis.md). Nenhum código de produção, banco, migração, dependência ou dado real foi alterado; nenhuma implementação foi iniciada.

