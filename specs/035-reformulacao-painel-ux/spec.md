# Feature Specification: Reformulação visual e funcional da tela Painel

**Feature Branch**: `035-reformulacao-painel-ux`

**Created**: 2026-12-22

**Status**: Draft

**Input**: User description: "Reformulação visual e funcional da tela Painel do Diecast Collector: layout moderno, card principal da coleção, indicadores rápidos, últimas aquisições com fotografias reais, resumo financeiro reorganizado, estatísticas e destaques, preservando funcionalidades e cálculos existentes."
n## Clarifications

### Session 2026-12-22

- Q: A seção "Destaques da coleção" deve ser incluída na primeira versão do Painel reformulado? → A: Omitir a seção na v1.
- Q: O botão "Ver todas" da seção "Últimas aquisições" deve navegar para o catálogo ou expandir a lista no próprio Painel? → A: Expandir a lista no próprio Painel.
- Q: Os cards dos indicadores rápidos devem ser clicáveis para navegar para telas existentes ou apenas informativos? → A: Todos apenas informativos.
- Q: A seção "Últimas aquisições" deve usar lista vertical com miniaturas ou carrossel horizontal de fotos? → A: Lista vertical com miniaturas grandes.
- Q: Quantas aquisições recentes devem aparecer inicialmente antes do botão "Ver todas"? → A: 5 itens.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Visualizar o resumo da coleção de forma moderna e hierárquica (Priority: P1)

O colecionador abre o Painel e vê, no topo, um card de destaque com o total de exemplares cadastrados e, logo abaixo, indicadores rápidos em cards organizados. A hierarquia visual permite identificar rapidamente o estado da coleção sem leitura de uma grade numérica única.

**Why this priority**: O Painel é a tela inicial e a primeira impressão do acervo; a nova hierarquia reduz a aparência de painel exclusivamente numérico e valoriza a coleção.

**Independent Test**: Abrir o Painel com uma coleção não vazia e verificar que o card principal e os indicadores rápidos aparecem em ordem e com valores corretos.

**Acceptance Scenarios**:

1. **Given** uma coleção com exemplares cadastrados, **When** o colecionador abre o Painel, **Then** o card principal exibe o total de exemplares e os indicadores rápidos aparecem abaixo dele.
2. **Given** uma coleção com muitos itens, **When** o Painel é exibido, **Then** a rolagem vertical apresenta as seções na ordem definida sem cortes ou sobreposições.
3. **Given** uma coleção vazia, **When** o Painel é exibido, **Then** a mensagem de estado vazio é apresentada de forma clara.

### User Story 2 - Acessar últimas aquisições com fotografias reais (Priority: P1)

O colecionador vê as miniaturas adquiridas recentemente em uma seção destacada, com fotografia real quando disponível, nome do modelo, fabricante, série e data de aquisição. Tocar em um exemplar abre seus detalhes.

**Why this priority**: As fotografias aumentam o valor emocional e visual do Painel e conectam a tela à coleção física.

**Independent Test**: Com exemplares que possuem foto, verificar que as miniaturas aparecem sem deformação e que o toque abre os detalhes.

**Acceptance Scenarios**:

1. **Given** exemplares recentes com fotografia, **When** a seção Últimas aquisições é exibida, **Then** as fotos preservam a proporção original.
2. **Given** um exemplar sem fotografia, **When** a seção é exibida, **Then** o placeholder padrão do aplicativo aparece.
3. **Given** uma lista de aquisições, **When** o colecionador toca em um item, **Then** os detalhes do exemplar são abertos.
4. **Given** a seção Últimas aquisições, **When** o colecionador toca em "Ver todas", **Then** a lista de aquisições recentes é expandida no próprio Painel.

### User Story 3 - Consultar resumo financeiro e estatísticas (Priority: P2)

O colecionador acessa uma seção financeira com total investido, valor estimado, diferença, informações sobre avaliações e quantidade de exemplares sem avaliação, além de uma seção de estatísticas com modelos, variantes, fabricantes, séries, coleções e variantes repetidas.

**Why this priority**: Preserva informações financeiras e estatísticas existentes em uma organização mais clara.

**Independent Test**: Verificar que todos os valores financeiros e estatísticos permanecem acessíveis e corretos após a reformulação.

**Acceptance Scenarios**:

1. **Given** exemplares com valores e avaliações, **When** o Painel é exibido, **Then** o resumo financeiro apresenta total investido, valor estimado e diferença.
2. **Given** exemplares sem avaliação, **When** o Painel é exibido, **Then** a quantidade e a data de referência das avaliações são informadas.
3. **Given** uma coleção com dados estatísticos, **When** o Painel é exibido, **Then** a seção Estatísticas da coleção apresenta todos os indicadores atuais.

### User Story 4 - Estados de erro, carregamento e temas (Priority: P3)

O colecionador vê estados de carregamento e erro claros, e a tela funciona nos temas claro e escuro, em smartphones e tablets, sem quebra de layout.

**Why this priority**: Garante robustez visual e acessibilidade em diferentes contextos.

**Independent Test**: Simular estados de carregamento e erro e verificar a exibição nos dois temas.

**Acceptance Scenarios**:

1. **Given** o Painel em carregamento, **When** os dados ainda não estão disponíveis, **Then** o indicador de carregamento é exibido.
2. **Given** falha de leitura, **When** o Painel é exibido, **Then** a mensagem de erro é apresentada sem mostrar zero como coleção vazia.
3. **Given** o tema escuro, **When** o Painel é exibido, **Then** o card principal e os indicadores mantêm contraste adequado.

### Edge Cases

- Coleção com um único exemplar.
- Coleção com grande quantidade de exemplares.
- Exemplares sem fotografia.
- Lista de desejos vazia.
- Ausência de duplicatas.
- Ausência de avaliações.
- Ausência de valores de aquisição.
- Coleções sem itens conhecidos.
- Erro de carregamento.
- Fonte do sistema ampliada.
- Orientação horizontal em smartphone.
- Uso em tablet.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O Painel MUST apresentar um cabeçalho compacto com ícone do Painel, título "Painel" e botão de ajuda contextual, seguindo o padrão das demais telas.
- **FR-002**: O Painel MUST apresentar um card principal de destaque com o total de exemplares cadastrados, rótulo descritivo e informações resumidas de modelos e variantes.
- **FR-003**: O card principal MUST obter todos os valores dinamicamente dos dados reais, sem números fixos.
- **FR-004**: O Painel MUST apresentar quatro indicadores rápidos em cards organizados, incluindo lista de desejos, total investido, variantes repetidas e fabricantes; os cards são apenas informativos.
- **FR-005**: Cada indicador rápido MUST apresentar ícone contextual, valor em destaque e descrição abaixo do valor.
- **FR-006**: A grade de indicadores rápidos MUST usar 2 colunas na classe compacta e 4 colunas nas classes média e expandida (FR-022).
- **FR-007**: O Painel MUST apresentar uma seção "Últimas aquisições" em lista vertical de cartões, cada um com fotografia real em largura total e, abaixo dela, nome do modelo e data de aquisição; a lista exibe inicialmente 5 itens.
- **FR-008**: As fotografias MUST preservar a proporção original e não apresentar deformações.
- **FR-009**: Exemplares sem fotografia MUST apresentar placeholder consistente com o aplicativo.
- **FR-010**: Cada aquisição recente MUST apresentar nome do modelo e data de aquisição; fabricante e série MUST aparecer quando disponíveis.
- **FR-011**: O toque em um exemplar da seção de aquisições recentes MUST abrir seus detalhes.
- **FR-012**: O botão "Ver todas" da seção de aquisições recentes MUST expandir a lista no próprio Painel, sem navegação externa. A lista expandida MUST mostrar no máximo 50 aquisições mais recentes e o botão MUST mudar para "Ver menos".
- **FR-013**: O Painel MUST apresentar, dentro da seção recolhível "Resumo da coleção" (FR-026), uma seção "Resumo financeiro" com total investido, valor estimado e diferença entre os valores.
- **FR-014**: O Painel MUST manter informações sobre avaliações, quantidade de exemplares sem avaliação e data de referência das avaliações.
- **FR-015**: O valor estimado MUST NOT ser apresentado como preço de mercado.
- **FR-016**: A explicação sobre a origem das avaliações MUST continuar disponível.
- **FR-017**: O Painel MUST apresentar, dentro da seção recolhível "Resumo da coleção" (FR-026), uma seção "Estatísticas da coleção" com: modelos, variantes, fabricantes, séries, coleções ativas e variantes repetidas.
- **FR-018**: O card principal MUST limitar-se ao total de exemplares e a um resumo de modelos e variantes (FR-002). A seção Estatísticas MUST concentrar os seis indicadores de FR-017. Repetição entre indicadores rápidos (FR-004) e Estatísticas é permitida apenas para fabricantes e variantes repetidas; nenhuma outra repetição MUST existir.
- **FR-019**: A seção "Destaques da coleção" MUST ser omitida na v1, por ausência de funcionalidade existente aplicável.
- **FR-020**: O Painel MUST preservar todos os cálculos financeiros e estatísticos existentes.
- **FR-021**: O Painel MUST funcionar nos temas claro e escuro.
- **FR-022**: O Painel MUST respeitar o padrão responsivo definido na spec 005:
  - **Compacta (< 600 dp)**: card principal em largura total; indicadores rápidos em 2 colunas; aquisições em lista vertical de coluna única.
  - **Média (600–839 dp)**: indicadores rápidos em 4 colunas.
  - **Expandida (≥ 840 dp)**: indicadores rápidos em 4 colunas; conteúdo com largura máxima de leitura.
  - **Fonte ampliada (`fontScale ≥ 1,3`)**: indicadores rápidos em 2 colunas em qualquer classe.
- **FR-023**: O Painel MUST manter a navegação inferior inalterada.
- **FR-024**: O Painel MUST apresentar estados de carregamento, erro e coleção vazia com mensagens claras.
- **FR-025**: O Painel MUST manter compatibilidade com TalkBack e suporte ao aumento do tamanho da fonte.
- **FR-026**: O Painel MUST agrupar "Resumo financeiro" (FR-013), "Estatísticas da coleção" (FR-017), "Progresso das coleções" e "Últimos cadastros" na seção recolhível "Resumo da coleção", com subtítulo "Modelos, variantes, séries, coleções e avaliações"; a seção MUST iniciar recolhida, exibir uma seta de expandir/recolher e preservar o estado de expansão em recriação.

### Key Entities

- **Resumo da coleção**: conjunto de indicadores consolidados do acervo, incluindo quantidades, financeiro e estatísticas.
- **Indicador rápido**: card com ícone, valor e descrição.
- **Aquisição recente**: item da coleção com fotografia opcional, modelo, fabricante, série e data.
- **Progresso de coleção**: percentual de itens conhecidos já adquiridos.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: O Painel apresenta o card principal e os 4 indicadores rápidos sem rolagem em uma janela de 360 × 640 dp.
- **SC-002**: As fotografias das últimas aquisições são exibidas sem deformação em 100% dos casos de teste.
- **SC-003**: Todos os indicadores existentes permanecem acessíveis após a reformulação.
- **SC-004**: Nenhum cálculo financeiro ou estatístico existente é alterado indevidamente.
- **SC-005**: A tela funciona nos temas claro e escuro sem perda de contraste.
- **SC-006**: A interface funciona em smartphones e tablets sem cortes ou sobreposições.
- **SC-007**: Os testes existentes do Painel passam sem regressões.

## Assumptions

- A reformulação é predominantemente de interface e não altera regras de negócio.
- A exibição de fotografias nas últimas aquisições pode exigir a inclusão do caminho da foto principal nos dados já consultados, sem alteração estrutural do banco.
- A seção "Destaques da coleção" fica fora da v1 (FR-019) por ausência de dados de favoritos.
- O botão "Ver todas" expande a lista no próprio Painel, sem novo destino de navegação (FR-012).
- O padrão de cabeçalho, cores, tipografia e componentes existentes será reutilizado.
- O selo de origem da fotografia mostrado no mockup (ex.: "Colepistas.com.br") não é incluído na v1 por não haver campo de origem nos dados do exemplar.
