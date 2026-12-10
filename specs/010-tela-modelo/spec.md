# Feature Specification: Tela de modelo

**Feature Branch**: `010-tela-modelo`

**Created**: 2026-11-30

**Status**: Aprovada em 2026-11-30 — D-01 decidida (o toque no cartão do acervo abre a tela do modelo) · Implementada (2026-12-10): 24/24 tarefas, captura `c-modelo-detalhe`

**Input**: User description: "Uma tela de modelo (nome, escala, veículo real) com a lista das suas variantes, cada uma com 'Editar' e 'Adicionar exemplar'. Resolve a descoberta do 'Editar modelo', dá contexto ao catálogo e cria o nível de navegação que hoje não existe. É uma feature maior, com rota/tela/testes próprios."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I.1–I.2 (modelo → variante → exemplar, sem fundir entidades), I.4 (identificador estável, nome corrigível), I.9 (desconhecido é `NULL`/"não informado"), II.2 (regra no domínio, não no Composable), II.5 (reutilizar componente antes de duplicar), IV.3 (distinguir exemplares de modelos), IV.4 (feedback de sucesso/falha), IV.6 e VII.10 (acessibilidade), VI.10 (offline), VII.2–VII.14 (classes de janela, sem corte/sobreposição, regressão), R.7 (metas provisórias de volume).

> **Âmbito**: uma tela de leitura do modelo, que reúne o cabeçalho do modelo e a lista das suas variantes e encaminha para as telas de edição e de exemplares **já existentes**. Nenhum requisito cria esquema, coluna, migração, dependência, regra de identificação ou formulário novo. A tela não cria nem arquiva modelo; isso continua no fluxo do `+ Mini` e no formulário de modelo.

## Decisões registradas

### D-01 — Tocar no cartão do acervo abre a tela do modelo (decidida em 2026-11-30)

**Decisão**: tocar num cartão do acervo abre a **tela de leitura do modelo** daquela variante, com a variante tocada identificada na lista. O atalho «Ver exemplares» do cartão permanece funcionando com o mesmo destino de antes, e «Adicionar exemplar» continua disponível a um toque na linha da variante (FR-802, FR-814, FR-815).

**Por quê**: o toque no cartão era a única entrada do acervo e levava direto ao cadastro de exemplar, o que (a) abria um formulário de cadastro quando o usuário queria contexto do modelo, (b) escondia a edição do modelo atrás da lista de exemplares ou da lista de incompletos e (c) mantinha o modelo sem nível de navegação próprio, objetivo central desta feature (FR-801).

**Consequências aceitas**:

- o caminho do acervo até «adicionar exemplar» passa de 1 para 2 toques (cartão → linha da variante → «Adicionar exemplar»), troca considerada aceitável por dar contexto antes do cadastro;
- a tela do catálogo passa a entregar a variante (modelo + variante) ao chamador da navegação (FR-802), e o teste do catálogo passa a verificar os dois dados no mesmo toque — asserção mais forte, nunca mais fraca (FR-833);
- a tela do modelo é o único destino novo; nenhuma rota existente muda de nome ou de argumento (FR-805, FR-828).

**Alternativa conservadora (documentada e não adotada)**: manter o toque atual abrindo o cadastro de exemplar e expor «Ver modelo» como ação explícita no cartão do acervo. Preserva o caminho de cadastro em 1 toque, mas deixa o nível «modelo» fora do gesto principal e acrescenta mais um botão a cada cartão, o que adia o objetivo da feature; por isso foi preterida. Reverter é local: o toque do cartão volta a apontar para `AddExemplar` e «Ver modelo» permanece como ação no cartão, sem migração, dado ou rota a desfazer.

## Contexto e análise dos componentes existentes

| Área | Situação verificada no código | Reaproveitamento |
|---|---|---|
| Nível de navegação | O catálogo lista **variantes**; o cartão abre `AddExemplar` e o atalho «Ver exemplares» abre `ExemplarList`. Não existe destino que represente o **modelo**; ele só é alcançável pelo formulário de edição (`catalog/model/{modelId}`), que é uma tela de edição | A tela nova passa a ser o nível «modelo» entre o acervo e a variante |
| Dados do modelo | `CarModel` tem `name`, `scale`, `manufacturerId`, `realVehicleId`, `bodyType`, `material`, `countryOfManufacture` e `notes`; `RealVehicle` tem `make`, `model`, `year` e `country`; `ManufacturerRepository.findById` e `CarModelRepository.findById` já existem | Cabeçalho lê apenas o modelo pedido — não carrega o catálogo inteiro |
| Variantes do modelo | `VariantRepository.observeByModel(modelId)` devolve entidades `Variant` **sem** foto principal e **sem** contagem de exemplares; a projeção com foto e contagem existe em `ItemDao.observeSummaries()`, mas para o catálogo inteiro | A lista por modelo passa a usar uma projeção equivalente, filtrada por `model_id`, com a mesma subconsulta de foto e a contagem no SQL |
| Foto principal | `ItemDao.observeSummaries()` escolhe a foto com `ORDER BY (1 - p.is_primary), p.sort_order, p.captured_at LIMIT 1`; `ItemThumbnail` exibe e cai no marcador neutro | Mesma prioridade e mesmo componente, sem lógica nova |
| Edição | `Destination.VariantEdit` (`catalog/variant/{variantId}/edit`) e `Destination.ModelForm` (`catalog/model/{modelId}`) já existem e cobrem todos os campos; a confirmação de edição do modelo já volta por `SavedStateHandle` na lista de exemplares | A tela só navega; nenhuma regra de edição é duplicada |
| Lista de exemplares | `ExemplarListScreen` já mostra o contexto da variante e o atalho permanente «Editar modelo» | A tela nova não remove nem esconde esse atalho |
| Rota | `catalog/model/{modelId}` já pertence ao formulário de modelo; duas rotas idênticas fariam o NavHost resolver uma pela outra (o mesmo problema já documentado em `VariantEdit`) | A rota de detalhe precisa de sufixo próprio |
| Layout | `AdaptiveGrid`, `FormColumn`, `FlowChipGroup` e as classes de janela já são usados nas telas do catálogo | Reaproveitados; nenhuma biblioteca nova |

O que falta hoje não é capacidade de gravação — o modelo tem formulário e a variante tem edição. Falta um **lugar de leitura e de entrada** para o modelo: por isso a feature é de navegação e apresentação, não de domínio.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Abrir o modelo pelo acervo e reconhecer suas variantes (Priority: P1)

O colecionador toca num cartão do acervo e chega à tela do **modelo** daquela miniatura, não ao cadastro de mais um exemplar. A tela mostra nome do modelo, fabricante, escala e veículo real, além de todas as variantes daquele modelo, cada uma com foto, cor, ano e quantidade de exemplares. A variante tocada no catálogo aparece identificada, para o usuário saber de onde veio.

**Why this priority**: é o valor central — criar o nível «modelo» que hoje não existe e dar contexto ao catálogo, sem o qual os demais atalhos continuam parecendo órfãos.

**Independent Test**: semear um modelo com duas variantes de cores diferentes, uma com foto e outra sem; abrir o acervo, tocar no cartão de uma delas e conferir que a tela do modelo lista as duas, com a tocada identificada.

**Acceptance Scenarios**:

1. **Given** um modelo com duas variantes ativas, **When** o usuário toca no cartão de uma delas no acervo, **Then** a tela do modelo abre com nome, fabricante, escala e veículo real, e lista as duas variantes com foto, cor, ano e contagem de exemplares.
2. **Given** o cartão tocado pertence a uma variante específica, **When** a tela abre, **Then** essa variante aparece marcada como a que originou a navegação.
3. **Given** uma variante sem foto, **When** a linha é exibida, **Then** aparece o mesmo marcador neutro do catálogo, sem espaço vazio nem imagem quebrada.
4. **Given** um modelo sem nenhuma variante ativa, **When** a tela abre, **Then** aparece um estado vazio explicando que ainda não há variante, com ação para criar uma.
5. **Given** um identificador de modelo inexistente, **When** a tela abre, **Then** aparece uma mensagem em pt-BR e um caminho de volta, sem tela em branco nem erro técnico.

---

### User Story 2 - Corrigir os dados do modelo a partir da própria tela (Priority: P2)

Na tela do modelo, o colecionador aciona «Editar modelo» e chega ao formulário já existente. Ao salvar, volta para a tela do modelo com os dados atualizados e uma confirmação. Nome, escala, veículo real, carroceria, material, país e notas refletem o que está gravado; o que não foi informado aparece como «não informado», nunca como valor inventado.

**Why this priority**: resolve a descoberta do «Editar modelo», que hoje depende de chegar à lista de exemplares ou à lista de incompletos.

**Independent Test**: abrir um modelo pela tela nova, acionar «Editar modelo», alterar o nome e salvar; conferir o novo nome no cabeçalho e na volta ao acervo.

**Acceptance Scenarios**:

1. **Given** a tela de um modelo, **When** o usuário aciona «Editar modelo», **Then** o formulário de edição existente abre para aquele modelo.
2. **Given** uma edição salva com sucesso, **When** o usuário volta, **Then** o cabeçalho e a lista já mostram os dados novos e há confirmação visível.
3. **Given** um campo opcional vazio, **When** a tela exibe o modelo, **Then** o valor aparece como «não informado» e não como texto inventado.
4. **Given** uma edição de nome ou escala, **When** ela é salva, **Then** as variantes, os exemplares e a contagem permanecem os mesmos — nenhum registro é recriado.

---

### User Story 3 - Agir sobre a variante sem passar pelo acervo (Priority: P3)

Em cada variante listada, o colecionador vê «Editar variante» e «Adicionar exemplar». Editar abre a tela de edição da variante; adicionar abre o cadastro rápido de exemplar; tocar na própria variante abre a lista de exemplares. As quantidades e a foto se atualizam ao voltar.

**Why this priority**: a tela vira o hub do modelo — é o que justifica listar as variantes em vez de apenas exibir o cabeçalho.

**Independent Test**: a partir da tela do modelo, adicionar um exemplar a uma variante, voltar e conferir que a contagem daquela linha aumentou, sem alterar as demais.

**Acceptance Scenarios**:

1. **Given** uma variante na lista, **When** o usuário aciona «Editar variante», **Then** a tela de edição existente abre para aquela variante.
2. **Given** uma variante na lista, **When** o usuário aciona «Adicionar exemplar», **Then** o cadastro rápido existente abre para aquela variante.
3. **Given** uma linha de variante, **When** o usuário toca na linha (fora dos botões), **Then** a lista de exemplares daquela variante abre.
4. **Given** um exemplar adicionado ou uma variante editada, **When** o usuário volta à tela do modelo, **Then** a contagem, a cor, o ano e a foto daquela linha refletem o novo estado, sem recarregar manualmente.
5. **Given** os botões de ação, **When** o usuário toca em «Adicionar exemplar», **Then** nenhuma outra navegação acontece por engano — os alvos são distintos e têm no mínimo 48 dp.

---

### User Story 4 - A tela se adapta à janela, ao tema e à fonte (Priority: P4)

A tela funciona em janela compacta (a partir de 360 dp), média e expandida, em retrato e paisagem, nos temas claro e escuro e com fonte do sistema ampliada, sem cortar informação nem esconder ações.

**Why this priority**: a constituição exige declarar e verificar o comportamento em cada classe de janela; uma tela de navegação nova não pode nascer presa a um tamanho.

**Independent Test**: renderizar a tela em 360 dp, 700 dp e 1.000 dp, nos dois temas e com fonte 200%, e conferir ausência de corte, sobreposição e rolagem horizontal.

**Acceptance Scenarios**:

1. **Given** janela compacta, **When** a tela abre, **Then** cabeçalho e variantes ficam em coluna única, com rolagem vertical e ações alcançáveis.
2. **Given** janela média ou expandida, **When** a tela abre, **Then** a largura de leitura do cabeçalho é limitada e as variantes usam o espaço extra em colunas, sem esticar textos pela tela inteira.
3. **Given** fonte em 200% ou tema escuro, **When** a tela é exibida, **Then** nenhum texto essencial é cortado, nenhuma ação fica inalcançável e as cores vêm do `MaterialTheme`.
4. **Given** rotação de tela, **When** a orientação muda, **Then** a tela continua no mesmo modelo e variante identificada, sem perder contexto.

---

### Edge Cases

- Modelo com muitas variantes (por exemplo, 50): a lista carrega sob demanda e a tela não bloqueia a abertura.
- Variante arquivada: não aparece na lista, como já acontece no catálogo e na lista de incompletos.
- Modelo arquivado alcançado por histórico/deep link: a tela informa que o modelo está arquivado e permanece somente leitura, sem ações de edição ou de adicionar exemplar.
- Foto apagada ou arquivo corrompido: marcador neutro, sem exceção.
- Variante com zero exemplares: contagem zero explícita e ação de adicionar disponível.
- Duas variantes do mesmo modelo com a mesma cor: são linhas distintas, identificadas por ano/atributos; nada é fundido.
- Modelo sem veículo real, sem carroceria, sem material ou sem notas: campos ausentes não geram seções vazias nem valores inventados.
- Modelo sem foto própria: não existe foto de modelo; a imagem vem sempre das variantes.
- Contagem: considera apenas exemplares com status «possuído», igual ao catálogo, para os números das duas telas baterem.

## Requirements *(mandatory)*

> Numeração a partir de FR-801 para não colidir com as especificações 001–009.

### Navegação e descoberta

- **FR-801**: O modelo MUST ter uma tela de leitura própria, distinta do formulário de edição.
- **FR-802**: Tocar num cartão do acervo MUST abrir a tela do modelo daquela variante; a variante tocada MUST ser identificada na lista, e o atalho «Ver exemplares» do cartão MUST permanecer funcionando.
- **FR-803**: A tela do modelo MUST ser alcançável a partir da lista de exemplares por uma ação «Ver modelo», sem remover o «Editar modelo» existente.
- **FR-804**: A tela MUST oferecer «Editar modelo», que abre o formulário de edição já existente para aquele modelo.
- **FR-805**: A rota da tela de leitura MUST coexistir com a rota do formulário de modelo sem colisão; identificador ausente ou inexistente MUST produzir mensagem em pt-BR e caminho de volta.
- **FR-806**: Voltar da tela MUST retornar à origem (acervo ou lista de exemplares) preservando o estado anterior.

### Conteúdo do modelo

- **FR-807**: O cabeçalho MUST exibir nome do modelo, fabricante e escala.
- **FR-808**: O cabeçalho MUST exibir o veículo real (marca, modelo, ano e país) quando vinculado; sem vínculo, MUST declarar «não informado».
- **FR-809**: Carroceria, material, país de fabricação e notas MUST ser exibidos quando informados; quando todos estiverem vazios, a seção correspondente MUST ser omitida.
- **FR-810**: A tela MUST exibir o total de variantes ativas e o total de exemplares possuídos do modelo.
- **FR-811**: A tela MUST listar todas as variantes ativas do modelo, cada uma com foto principal, cor, ano e quantidade de exemplares possuídos.
- **FR-812**: A variante que originou a navegação MUST aparecer visualmente identificada na lista.
- **FR-813**: Cada variante MUST ter a ação «Editar variante», que abre a tela de edição existente.
- **FR-814**: Cada variante MUST ter a ação «Adicionar exemplar», que abre o cadastro rápido existente.
- **FR-815**: Tocar na linha da variante, fora das ações, MUST abrir a lista de exemplares daquela variante.
- **FR-816**: Modelo sem variante ativa MUST exibir estado vazio explicativo e ação para criar a primeira variante.
- **FR-817**: Variante sem foto, ou com arquivo que não carrega, MUST exibir o marcador neutro já usado pelo catálogo.
- **FR-818**: Variante arquivada MUST NOT ser listada; a contagem MUST refletir apenas exemplares possuídos.
- **FR-819**: Campo desconhecido MUST ser apresentado como «não informado», nunca como valor inventado, vazio ambíguo ou sentinela (Art. I.9).
- **FR-820**: Após qualquer edição ou inclusão feita a partir da tela, a volta MUST refletir os dados novos sem recarga manual e com feedback de sucesso (Art. IV.4).

### Layout e acessibilidade

- **FR-821**: Em janela compacta, cabeçalho e variantes MUST ficar em coluna única, com rolagem vertical e ações visíveis.
- **FR-822**: Em janela média e expandida, a largura de leitura do cabeçalho MUST ser limitada e a lista MUST aproveitar o espaço em colunas, sem esticar textos pela tela inteira.
- **FR-823**: A tela MUST NOT apresentar corte, sobreposição, rolagem horizontal ou ação inalcançável entre 360 dp e 1.000 dp, em retrato e paisagem, com fonte 100% e 200%.
- **FR-824**: Cores, superfícies e marcadores MUST vir do `MaterialTheme`, funcionando nos temas claro e escuro.
- **FR-825**: Todo alvo de toque MUST ter no mínimo 48 dp; as ações de editar, adicionar e abrir exemplares MUST ser alvos distintos, sem navegação acidental.
- **FR-826**: A foto MUST ter descrição semântica derivada de modelo, cor e ano; os botões MUST ter rótulos legíveis por TalkBack e ordem de foco coerente.
- **FR-827**: Rotações e recriações de janela MUST preservar o modelo exibido e a variante identificada.

### Técnicas e de preservação

- **FR-828**: A feature MUST NOT alterar esquema Room, migração, tabela, coluna, `applicationId`, formato de backup ou dependência.
- **FR-829**: A feature MUST NOT criar regra de negócio nova: edição de modelo e de variante continua nos casos de uso existentes, incluindo fingerprint e recusa de duplicata.
- **FR-830**: A tela MUST obter modelo, fabricante, veículo real, variantes, fotos e contagens sem carregar o catálogo inteiro e sem consulta por linha.
- **FR-831**: Componentes e rotas existentes MUST ser reutilizados (`ItemThumbnail`, classes de janela, `VariantEdit`, `AddExemplar`, `ExemplarList`, `ModelForm`); nenhum componente equivalente MUST ser duplicado (Art. II.5).
- **FR-832**: Textos visíveis MUST estar em pt-BR nos recursos de string; nenhum texto de interface MUST ser fixo no código.
- **FR-833**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado.

### Requisitos não funcionais

- **NFR-801**: A tela MUST abrir com o modelo e sua lista em menos de 1 segundo com até 50 variantes, mantendo a meta provisória do projeto (R.7).
- **NFR-802**: A lista de variantes MUST ser carregada sob demanda, sem bloquear a thread principal.
- **NFR-803**: Tudo MUST funcionar offline, sem permissão nova e sem telemetria.
- **NFR-804**: A navegação entre acervo, modelo, variante e exemplares MUST NOT criar ciclos no histórico nem entradas duplicadas ao voltar.

### Key Entities

- **Modelo**: identidade do veículo em miniatura, com nome, escala, fabricante, vínculo opcional com veículo real, carroceria, material, país e notas.
- **Variante**: versão do modelo que o colecionador distingue, com cor principal, ano, demais atributos, foto principal e quantidade de exemplares possuídos.
- **Veículo real**: carro do mundo real que a miniatura representa, com marca, modelo, ano e país.
- **Exemplar**: unidade física possuída; entra apenas como contagem na tela, sem ser listado individualmente.

## Success Criteria *(mandatory)*

- **SC-801**: Partindo do acervo, o usuário alcança a tela do modelo em 1 toque e o formulário de edição do modelo em 2 toques, para 100% dos modelos com pelo menos uma variante.
- **SC-802**: Em 100% dos modelos abertos, nome, fabricante, escala, veículo real e lista de variantes correspondem exatamente ao que está gravado, com campos ausentes exibidos como «não informado».
- **SC-803**: A tela carrega a lista de variantes com foto e contagem em uma única consulta reativa, com 0 consultas por linha, verificado por teste de consulta.
- **SC-804**: «Editar variante», «Adicionar exemplar» e «Ver modelo» funcionam em 100% das linhas; após adicionar um exemplar, a contagem daquela variante aumenta e as demais não mudam.
- **SC-805**: A tela não apresenta corte, sobreposição, rolagem horizontal nem ação inalcançável em 360 dp, 700 dp e 1.000 dp, nos temas claro e escuro, com fonte 100% e 200%.
- **SC-806**: A suíte existente permanece verde e os novos testes de tela, de consulta e de navegação passam.
- **SC-807**: `git diff` comprova ausência de mudança de esquema, migração, dependência ou regra de identificação.

## Assumptions

- **Destino do cartão do acervo**: **decidido** em D-01 (2026-11-30). Hoje tocar num cartão abre o cadastro de exemplar; o toque passa a abrir a tela do modelo e «Adicionar exemplar» continua a um toque na linha da variante. É a decisão de maior impacto da feature, já aprovada; a alternativa conservadora (manter o toque atual e expor «Ver modelo» como ação explícita no cartão) permanece documentada em D-01 como **não adotada**, com o caminho de reversão.
- **A tela é de leitura e navegação**: criação de modelo continua no `+ Mini`, edição continua no formulário de modelo, criação de variante continua no formulário de variante e edição de variante continua em `VariantEdit`. Nada disso é reimplementado.
- **Rótulos**: a ação da variante usa «Editar variante» (e não apenas «Editar»), para não competir com «Editar modelo» na mesma tela; é a terminologia já usada no restante do app.
- **Escopo de variantes**: apenas variantes ativas aparecem; arquivadas permanecem invisíveis, como no catálogo. A tela não oferece arquivar nem excluir.
- **Contagem**: usa o status «possuído», a mesma regra do cartão do catálogo, para que os dois números coincidam.
- **Fabricante no cabeçalho**: não estava no pedido original, mas é necessário para desambiguar modelos de mesmo nome e escala; é leitura de dado já existente.
- **Foto**: não existe foto de modelo no domínio; a imagem exibida vem sempre da foto principal de cada variante, com a mesma prioridade do catálogo.
- **Volume**: modelos com dezenas de variantes são o caso extremo considerado; a lista é carregada sob demanda.
- **Modelo arquivado**: não é alcançável a partir do acervo; se a rota for aberta por histórico, a tela permanece somente leitura.
