# Feature Specification: Fotografias na tela Duplicados

**Feature Branch**: `009-fotos-duplicados`

**Created**: 2026-11-30

**Status**: Implementado e verificado — 12/12 tarefas; `DuplicatesResponsiveTest` e captura `c-duplicados`

**Input**: User description: "Adicionar fotografias das miniaturas na tela Duplicados do Diecast Collector, seguindo o padrão visual e o comportamento já utilizado na tela Catálogo. Não criar um mecanismo novo de fotografias: reutilizar exatamente a mesma origem (foto principal) e o mesmo padrão do Catálogo."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I.2 (contagem na consulta), I.6/I.9 (sem perda silenciosa, ausência é `NULL`), II.2 (regra no domínio, não no Composable), IV.4/IV.6 (feedback e acessibilidade), V.1/V.4 (verificação por teste, sem afrouxar), VII.2/VII.14 (classes de janela e regressão).

> **Âmbito**: apresentação da foto principal nas linhas de grupo da tela Duplicados. Nenhum requisito cria tela, rota, tabela, coluna, migração, dependência ou regra nova de identificação de duplicados. A foto é a mesma que o Catálogo já exibe, obtida pela mesma prioridade.

## Contexto e análise dos componentes existentes

| Área | Situação verificada no código | Reaproveitamento |
|---|---|---|
| Origem da foto no Catálogo | `VariantSummary.primaryPhotoPath` é preenchido pela subconsulta de `VariantDao.observeSummaries()`: `ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at LIMIT 1`, por variante | A consulta de duplicados passa a usar **a mesma subconsulta**, com o mesmo critério de prioridade |
| Componente visual | `ItemThumbnail` (64 dp, canto arredondado de 10 dp, `ContentScale.Crop`, `AsyncImage` sobre `filesDir`), já usado pelo cartão do Catálogo | Reutilizado sem alteração |
| Ausência de foto | `ItemThumbnail` cai no marcador neutro (`DirectionsCar` sobre `surfaceVariant`) quando o caminho é nulo/vazio ou o arquivo falha ao carregar | Reaproveitado — nenhum espaço vazio nem imagem quebrada |
| Dados da tela Duplicados | `DuplicateDao.observeDuplicates()` devolve uma linha por exemplar com fabricante, modelo, cor, oferta e negociação ativa; `DuplicateRepositoryImpl` agrupa por `variant_id` | A foto principal entra na mesma linha/consulta, sem N+1 |
| Agrupamento | `DuplicateGroup` agrupa por `variant_id` (nunca por modelo) | Inalterado |
| Layout do cartão | `DuplicateGroupCard` empilhava título, contagem e linhas de exemplar | Passa a ter miniatura à esquerda e identificação/contagem à direita |

Nenhum componente, consulta ou regra nova é criado: a tela Duplicados passa a consumir a mesma projeção de foto principal e o mesmo `ItemThumbnail` do Catálogo.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Reconhecer o grupo de duplicados pela foto (Priority: P1)

O colecionador abre Duplicados e vê, em cada grupo, a mesma foto principal que já reconhece no Catálogo, à esquerda das informações de fabricante, modelo, variante e cor. A quantidade de exemplares continua em destaque e cada exemplar mantém código, estado, disponibilidade e ação de negociação.

**Why this priority**: é o valor central da feature — reconhecer visualmente os grupos repetidos sem depender só do texto.

**Independent Test**: semear uma variante com mais de um exemplar e uma foto principal, abrir Duplicados e conferir que a miniatura exibida é a mesma do cartão do Catálogo.

**Acceptance Scenarios**:

1. **Given** uma variante com dois ou mais exemplares possuídos e uma foto principal, **When** o usuário abre Duplicados, **Then** o grupo mostra a foto principal à esquerda e modelo/variante à direita.
2. **Given** fotos de vários exemplares da variante, **When** o grupo é exibido, **Then** a foto escolhida é a de mesma prioridade usada pelo Catálogo (`is_primary`, depois `sort_order`, depois `captured_at`).
3. **Given** um grupo, **When** o usuário lê a linha, **Then** fabricante, modelo, variante, cor, quantidade, código de cada exemplar, estado de conservação, disponibilidade e negociação continuam presentes e inalterados.

---

### User Story 2 - Grupo sem foto continua utilizável (Priority: P2)

Um grupo de duplicados cujos exemplares nunca tiveram foto, ou cujo arquivo não pôde ser carregado, aparece com o mesmo marcador neutro do Catálogo. O grupo continua listado e negociável.

**Why this priority**: duplicados sem foto são legítimos; a ausência de imagem não pode esconder o grupo nem quebrar a tela.

**Independent Test**: semear um grupo sem nenhuma foto, abrir Duplicados e conferir o marcador neutro e as ações funcionando.

**Acceptance Scenarios**:

1. **Given** um grupo sem foto cadastrada, **When** a tela abre, **Then** aparece o marcador neutro do Catálogo, sem espaço vazio nem imagem quebrada.
2. **Given** um caminho de foto cujo arquivo não carrega, **When** a miniatura tenta exibir, **Then** o cartão cai no marcador neutro e permanece legível.
3. **Given** um grupo sem foto, **When** o usuário aciona Disponibilidade ou Negociar, **Then** as ações funcionam exatamente como antes.

---

### User Story 3 - A foto se adapta à tela e ao tema (Priority: P3)

A miniatura mantém proporção e não empurra nem sobrepõe a identificação em telas compactas, médias ou expandidas, nos temas claro e escuro, com fonte ampliada.

**Why this priority**: a composição não pode regredir a leitura em telas estreitas nem em janelas maiores.

**Independent Test**: renderizar DuplicatesContent em 360 dp, 700 dp e 1.000 dp, em tema claro e escuro e com fonte 200%, e conferir ausência de corte ou sobreposição.

**Acceptance Scenarios**:

1. **Given** janela compacta, **When** o grupo é exibido, **Then** a miniatura e o texto cabem na coluna e o texto quebra em vez de sobrepor.
2. **Given** janela média ou expandida, **When** a grade é exibida, **Then** as colunas por classe de janela continuam como antes.
3. **Given** tema claro ou escuro, **When** o marcador ou a foto aparece, **Then** as cores vêm do `MaterialTheme` e o contraste é preservado.

---

### Edge Cases

- Grupo com muitos exemplares: a foto aparece uma vez por grupo, não por exemplar.
- Variantes diferentes do mesmo modelo: cada grupo exibe a foto da sua própria variante.
- Foto principal de um exemplar vendido/arquivado: a prioridade é a mesma do Catálogo (que não filtra por status na subconsulta), garantindo a mesma imagem nas duas telas.
- Foto apagada ou arquivo corrompido: marcador neutro, sem exceção.
- Lista vazia: nenhum cartão, portanto nenhuma miniatura; comportamento atual preservado.
- Rolagem: a imagem é carregada sob demanda pelo `AsyncImage`, sem bloquear a lista.

## Requirements *(mandatory)*

> Numeração a partir de FR-701 para não colidir com as especificações 001–008.

### Fotografia

- **FR-701**: Cada grupo de duplicados MUST exibir uma fotografia representativa da variante.
- **FR-702**: A fotografia MUST ser a **foto principal** já usada pelo Catálogo, obtida com a mesma prioridade (`is_primary`, `sort_order`, `captured_at`) — nenhum critério novo de escolha.
- **FR-703**: A fotografia MUST ser carregada pelo mesmo componente de miniatura (`ItemThumbnail`) e pelo mesmo mecanismo de cache/`AsyncImage` do Catálogo, sem lógica de carregamento duplicada.
- **FR-704**: A foto MUST ser obtida na mesma consulta que já monta o grupo, sem consulta individual por variante ou por exemplar (NFR-701).
- **FR-705**: Quando não houver fotografia (caminho nulo/vazio) ou o arquivo não puder ser carregado, o grupo MUST exibir o mesmo marcador neutro do Catálogo, sem espaço vazio ou imagem quebrada, e MUST continuar listado e negociável.

### Preservação de dados e ações

- **FR-706**: A identificação do grupo MUST continuar exibindo fabricante, modelo, variante e cor.
- **FR-707**: A quantidade de exemplares MUST continuar visível e em destaque.
- **FR-708**: A identificação individual de cada exemplar, o estado de conservação, a linha de disponibilidade e a ação de negociação MUST permanecer inalterados e funcionais.
- **FR-709**: O agrupamento por `variant_id` MUST NOT ser alterado; variantes diferentes do mesmo modelo continuam sendo grupos distintos.

### Layout e acessibilidade

- **FR-710**: A fotografia MUST ficar à esquerda da identificação do grupo; modelo/variante e contagem ficam à direita.
- **FR-711**: As dimensões, proporções e cantos da miniatura MUST ser as mesmas do Catálogo (64 dp, canto de 10 dp), com recorte `Crop`.
- **FR-712**: A composição MUST se adaptar às classes de janela compacta, média e expandida, sem sobreposição nem corte, inclusive com fonte do sistema em 200%.
- **FR-713**: A fotografia MUST ter descrição semântica derivada de modelo e cor, como no Catálogo.
- **FR-714**: A tela MUST NOT introduzir cor fixa: miniatura, marcador e textos usam o `MaterialTheme`, funcionando nos temas claro e escuro.

### Técnicas e de preservação

- **FR-715**: A feature MUST NOT alterar esquema Room, migração, tabela, coluna, `applicationId`, dependência ou o formato de backup.
- **FR-716**: A feature MUST NOT alterar as regras de identificação de duplicados nem o comportamento de Disponibilidade/Negociar.
- **FR-717**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado.
- **FR-718**: A projeção de foto MUST ser adicionada ao modelo de domínio como dado de apresentação (`DuplicateGroup.primaryPhotoPath`), sem regra de negócio no Composable (Art. II.2).

### Requisitos não funcionais

- **NFR-701**: A tela MUST obter todas as fotos dos grupos em uma única consulta reativa; nenhuma consulta por linha (NFR-503 preservado).
- **NFR-702**: A promessa de performance da tela MUST permanecer; a subconsulta usa índice existente de `photo` por `exemplar_id/angle/sort_order` e `is_primary`.
- **NFR-703**: A miniatura MUST carregar de forma assíncrona e liberar a lista durante a rolagem.
- **NFR-704**: Tudo MUST funcionar offline, sem permissão nova e sem telemetria.

### Key Entities

- **Grupo de duplicados**: variante com mais de um exemplar possuído, com fabricante, modelo, cor, contagem, exemplares e a foto principal da variante.
- **Foto principal**: arquivo de imagem associado a um exemplar, escolhido para representar a variante; o caminho é relativo a `filesDir`.
- **Exemplar**: unidade física do grupo, com código interno, condição, oferta e negociação.

## Success Criteria *(mandatory)*

- **SC-701**: Em 100% dos grupos com foto, a imagem exibida em Duplicados é idêntica à exibida no Catálogo para a mesma variante (mesmo caminho).
- **SC-702**: Em 100% dos grupos sem foto ou com arquivo inválido, aparece o marcador neutro e o grupo permanece listado.
- **SC-703**: A tela continua obtendo os grupos em uma única consulta reativa (0 consultas por linha), verificado por teste de consulta.
- **SC-704**: Fabricante, modelo, variante, cor, quantidade, código/estado de cada exemplar, disponibilidade e negociação continuam presentes em todos os cartões.
- **SC-705**: A composição não apresenta corte nem sobreposição em 360 dp, 700 dp e 1.000 dp, nos temas claro e escuro, com fonte 100% e 200%.
- **SC-706**: A suíte existente permanece verde e os novos testes de foto principal passam.
- **SC-707**: `git diff` comprova ausência de mudança de esquema, migração, dependência ou regra de identificação de duplicados.

## Assumptions

- A foto principal do Catálogo já é a fonte de verdade para a imagem da variante; a feature a reutiliza sem reinterpretação.
- O cartão de Duplicados usa 64 dp de miniatura, como o Catálogo, porque a coluna mínima de 320 dp comporta a miniatura e duas linhas de texto.
- A subconsulta de foto não filtra por status de exemplar porque o Catálogo também não filtra; manter o mesmo critério evita divergência entre as telas.
- A descrição semântica reutiliza `catalog_thumbnail_photo` com modelo e cor; ano não existe no `DuplicateGroup`.
- Nenhuma regra de negócio nova é necessária: a foto é apenas projeção de leitura.
