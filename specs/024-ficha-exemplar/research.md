# Research — Ficha somente leitura do exemplar e tela de edição

**Feature**: 024-ficha-exemplar | **Date**: 2026-12-15

Todos os pontos foram verificados no código atual em 2026-12-15. Não há `NEEDS CLARIFICATION`.

## D1 — Rota e estado: ficha e edição como destinos separados

- **Decision**: manter `ExemplarDetail` (`exemplar/{exemplarId}`) como ficha e criar `ExemplarEdit` (`exemplar/{exemplarId}/edit`), no mesmo padrão de `VariantForm`/`VariantEdit`. As duas rotas usam `ExemplarDetailViewModel` via `hiltViewModel()`.
- **Rationale**: uma rota por tela mantém a pilha natural: origem → ficha → edição; salvar/cancelar faz `popBackStack()` e volta à ficha, que é recriada e chama `onScreenEntered()` de novo, relendo o exemplar. Evita duplicar a ficha na pilha e preserva a origem (localização, duplicados, negociação).
- **Alternatives considered**: (a) modo na mesma rota com flag no `SavedStateHandle` — a pilha e o voltar ficam ambíguos; (b) ViewModel compartilhado por entrada pai — desnecessário, o custo de recarregar um exemplar é baixo.

## D2 — Separação ficha × formulário

- **Decision**: `ExemplarDetailScreen.kt` passa a conter a ficha somente leitura (e diálogos/sheets de ações explícitas); o formulário vai para `ExemplarEditScreen.kt`. Ambas usam o mesmo `ExemplarDetailViewModel`, que não é alterado nas funções de carregamento, gravação e conflito.
- **Rationale**: `ExemplarDetailContent` hoje tem ~750 linhas com campos e leitura misturados; separar por tela evita flags espalhadas e deixa a ficha sem nenhum controle de edição. Reaproveitar o VM garante uma única lógica de gravação.
- **Alternatives considered**: flag `readOnly` no conteúdo atual — mais barato, mas arrisca vazar campo editável para a ficha e contraria FR-5001.

## D3 — Detecção de alteração pendente

- **Decision**: guardar no `ExemplarDetailUiState` os valores originais carregados de `condition`, `packagingCondition` e `notes` (ou um snapshot interno) e expor `hasPendingChanges`. «Salvar alterações» fica `enabled = hasPendingChanges && !saving`. O estado vive no ViewModel preso ao `SavedStateHandle`, sobrevive à recriação.
- **Rationale**: atende FR-5010/FR-5013 e SC-004 sem gravar nada; a comparação é direta e testável na JVM.
- **Alternatives considered**: salvar sempre habilitado (opção B rejeitada no clarify).

## D4 — Fotos entram em «Salvar/Cancelar»

- **Decision**: na tela de edição, adicionar, remover e definir principal ficam pendentes no estado (`pendingPhotos`, `pendingRemovedPhotoIds`, `pendingPrimaryPhotoId`) e são aplicados no «Salvar alterações», junto com Condição, Embalagem e Observações (`updateDetails`). «Cancelar»/voltar descarta tudo; a confirmação de descarte considera `hasPendingChanges`. Editar/restaurar original pelo diálogo de edição continua imediato.
- **Rationale**: manter o escopo sem criar fila de fotos pendentes nem transação de arquivos; o usuário vê a foto mudar na hora, como hoje. A spec fala em «alterações» do formulário; fotos são operações imediatas.
- **Alternatives considered**: adiar fotos até «Salvar» — exigiria armazenar bytes temporários e reverter remoções, mudança grande e fora do escopo.
- **Atenção**: a mensagem de confirmação de descarte deve citar os campos (ex.: «Descartar alterações de condição, embalagem e observações?») para não sugerir que fotos serão revertidas. Documentar no contrato de UI.

## D5 — Aquisição, Avaliação e Localização na ficha

- **Decision**: na ficha esses blocos são leitura (resumo/valores atuais). Os campos atuais, que hoje são inline, passam a viver em um sheet/diálogo aberto por ação explícita:
  - Aquisição: resumo (total ou «Nenhuma aquisição registrada») + ação «Editar aquisição»/«Adicionar aquisição» → sheet com os campos atuais e «Salvar aquisição».
  - Avaliação: lista/histórico em leitura + ação «Adicionar avaliação» → sheet com valor, data, fonte, observações e botão atual.
  - Localização: localização atual e histórico de movimentação em leitura + ação «Mover» → sheet com destino e nota e botão atual.
  - Classificações e Negociação já usam ações explícitas (sheet de raridade, ofertar/negociar); permanecem.
- **Rationale**: FR-5001 proíbe campos na ficha e FR-5009 restringe o formulário do exemplar a condição, embalagem, observações e fotos. Os handlers e validações atuais do VM são reutilizados sem mudança de regra; o usuário não perde nenhuma ação (RN-03).
- **Alternatives considered**: (a) manter os campos inline na ficha — viola FR-5001; (b) mover Aquisição/Avaliação/Localização para a tela «Editar exemplar» — contraria FR-5009 e misturaria operações pontuais com o formulário principal.
- **Risco**: mudança de posição dos campos de Aquisição/Avaliação/Localização; teste de UI existente pode assumir campos inline — atualizar os testes.

## D6 — Padding e padrão UX

- **Decision**: a ficha mantém o arcabouço atual de `ExemplarDetailScreen`: `Scaffold` com insets, `SubscreenTopBar` (voltar, título = código, ações lápis «Editar exemplar», «Etiqueta» e `HelpTopBarAction` `?`), conteúdo em `Column` rolável com o padding atual (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, `spacedBy(14.dp)`, largura total — a ficha **não** usa `FormColumn`), `HorizontalDivider` entre seções, textos/selos de leitura (`Text`/`DetailLine`-style), `AppActionButton`/`CompactActionRow` para ações (incluindo Arquivar/Excluir no fim, como hoje) e `PhotoGrid` em modo leitura nas abas de ângulo. A edição usa `Scaffold`/`SubscreenTopBar` e `FormColumn` (como `VariantFormScreen`/`ModelFormScreen`), com barra fixa no rodapé (`bottomBar` ou superfície com `imePadding`) contendo «Cancelar» e «Salvar alterações».
- **Rationale**: atende FR-5023/FR-5024 e o padrão 022, sem componentes novos.
- **Alternatives considered**: layout próprio de ficha — rejeitado pelo requisito de padding/UX atuais.

## D7 — Navegação e retorno

- **Decision**: todas as entradas atuais que navegam para `Destination.ExemplarDetail` continuam iguais e abrem a ficha. O lápis navega para `Destination.ExemplarEdit.routeFor(exemplarId)`. Salvar (com sucesso) e cancelar/descartar fazem `popBackStack()`; a ficha recomposição relê o exemplar por `onScreenEntered()`. «Etiqueta» na ficha chama o mesmo `onLabel` com `autoPreview = true` (spec 023, US6-1). Excluir/arquivar mantêm `onDone()` atual.
- **Rationale**: atende FR-5014–FR-5017 e evita tocar nos 5 pontos de entrada.
- **Alternatives considered**: `navigate` da edição para a ficha com `popUpTo` — desnecessário; `popBackStack` já entrega a ficha existente.

## D8 — Testes e adaptação

- **Decision**: adaptar `ExemplarDetailScreenTest` e testes instrumentados que hoje interagem com campos na tela de detalhe para o fluxo ficha → lápis → edição. Novos testes:
  - Ficha: nenhum campo de texto/chip interativo; seções e valores; vazios «Não informado»/«Sem fotos»; cartão-resumo; sem ações de foto; «Etiqueta» abre a prévia.
  - Edição: título «Editar exemplar <código>»; «Salvar alterações» desabilitado sem pendência e habilitado após mudança; salvar volta à ficha atualizada; cancelar/voltar com pendência pede confirmação; sem pendência sai direto; Cancelar/voltar não grava.
  - Ações explícitas: Negociação, Classificações, Aquisição, Avaliação, Mover, Arquivar e Excluir mantêm comportamento; a ajuda `?` continua na barra do topo.
  - VM (JVM/Robolectric): `hasPendingChanges` após carregar, após alterar e após gravar; sobrevivência à recriação.
  - Responsividade/tema: compacto, médio/tablet, retrato/paisagem, tema escuro, fonte ampliada.
- **Rationale**: cobre FR-5001–FR-5024 e SC-001–SC-006 sem criar suíte paralela.
- **Alternatives considered**: manter testes antigos e criar tela de edição no mesmo destino — não reflete o fluxo real.

## D9 — Sem novos dados ou dependências

- **Decision**: nenhuma alteração em `:core:domain`, `:core:data`, Room, permissões, rede ou bibliotecas.
- **Rationale**: a feature é só de apresentação e navegação; segue Art. I/II e R.4/R.5.
- **Alternatives considered**: nenhuma necessária.
