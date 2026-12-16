# Data Model — Ficha somente leitura do exemplar e tela de edição

**Feature**: 024-ficha-exemplar | **Date**: 2026-12-15

Nenhuma alteração de dados: sem tabela, coluna, migração, índice ou entidade nova. O schema Room continua **5**. Este documento registra como os dados existentes alimentam as duas telas.

## Entidades existentes usadas

### Exemplar (`Exemplar` + `ExemplarDetailUiState`)

| Campo/Dado | Origem atual | Uso na ficha | Uso na edição |
|---|---|---|---|
| `id`, `internalCode` | load | código no cabeçalho | título «Editar exemplar <código>» |
| `status` (OWNED/archived) | load | selo de arquivado, bloqueios de negociação | não editável |
| `condition` | load | selo de leitura | chip editável (dirty) |
| `packagingCondition` | load | selo de leitura («Não informada» se nulo) | chip editável (dirty) |
| `notes` | load | texto de leitura («Não informado» se vazio) | campo editável (dirty) |
| `createdAt`, `updatedAt` | load | linha de datas | não exibido |
| `photos` (+ `angle`, `isPrimary`, `isEdited`) | load | galeria somente leitura por ângulo, toque amplia | `PhotoGrid` com ações atuais; adicionar/remover/principal pendentes até «Salvar alterações» |
| `rarityTypes` / classificações | load | lista de leitura + ação adicionar/remover | não aparece |
| `offer`, `activeNegotiation`, `status` | load | disponibilidade/negociação em leitura + ações Ofertar/Negociar | não aparece |
| `acquisition` e campos do formulário de aquisição | load | resumo em leitura + ação «Editar/Adicionar aquisição» (sheet) | não aparece |
| `valuations` e campos da avaliação | load | histórico em leitura + ação «Adicionar avaliação» (sheet) | não aparece |
| `locations`, `currentLocationId`, `movements` e campos de movimentação | load | localização atual + histórico em leitura + ação «Mover» (sheet) | não aparece |
| `dependents` | load | avisos/bloqueios atuais em leitura | não aparece |
| `rowVersion` e `conflict` | load | diálogo de conflito atual mantido | conflito atual mantido na gravação |
| `saving`, `loading`, `notFound`, `finished`, `message` | load | estados atuais (carregando, inexistente, snackbar, sair ao concluir) | estados atuais |

### Snapshot de alteração pendente (novo, só em memória no ViewModel)

- `originalCondition: Condition`
- `originalPackaging: PackagingCondition?`
- `originalNotes: String`
- `hasPendingChanges: Boolean` derivado: `condition != originalCondition || packagingCondition != originalPackaging || notes.trim() != originalNotes.trim()`

Validação: o snapshot é atualizado no carregamento e após gravação com sucesso. Inclui fotos pendentes (`pendingPhotos`, `pendingRemovedPhotoIds`, `pendingPrimaryPhotoId` — research D4). Sobrevive à recriação da janela (ViewModel/SavedStateHandle).

### Variante (somente leitura na ficha)

| Dado | Uso |
|---|---|
| miniatura (`ItemThumbnail`) | cartão-resumo |
| nome do modelo | cartão-resumo |
| cor principal e ano | cartão-resumo |

Sem link ou ação de edição de variante na ficha; a variante continua fora do escopo.

## Estados e transições relevantes

- **Ficha**: `loading` → `conteúdo` | `notFound`; `message` → snackbar; `finished` (arquivou/excluiu) → `onDone()`.
- **Edição**: `edição(base)` → `alterado (hasPendingChanges)` → `salvando` → `salvo` (pop back) ou `erro` (mensagem/versão/conflito); `alterado` + Cancelar/voltar → `confirmar descarte` → `pop back` | `edição`; `não alterado` + Cancelar/voltar → `pop back`.
- **Conflito de versão**: diálogo atual mantido na edição.

Nenhuma máquina de estados de domínio muda.
