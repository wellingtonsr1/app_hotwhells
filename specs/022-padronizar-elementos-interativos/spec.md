# Feature Specification: Sistema visual e padronização dos elementos interativos

**Feature Branch**: `022-padronizar-elementos-interativos`

**Created**: 2026-12-12

**Status**: Implementada nas etapas 1 a 5; pendentes só as evidências que exigem aparelho com KVM (execução dos testes instrumentados, capturas finais e revisão com TalkBack). Ver `docs/validacao.md` e `tasks.md`.

**Input**: User description: "Padronizar a aparência e a identificação dos botões e demais elementos interativos em todas as telas do Diecast Collector, seguindo o Material Design 3, sem alterar funcionalidades, regras de negócio nem a identidade visual. Hoje várias ações são só texto clicável — por exemplo «Comprei» e «Desistir» na Lista de desejos. A especificação deve cobrir botões, ícones, cartões clicáveis, campos, seletores, caixas de seleção, abas, filtros, estados visuais, acessibilidade, reutilização de componentes e testes."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. II (modularidade e reutilização), IV (usabilidade, pt-BR, acessibilidade, área de toque de 48 dp), V (testes e verificabilidade), VII (responsividade, tema claro/escuro, fonte 200%), R.7 (desempenho) e Anexo B (rastreabilidade).

**Vínculo**: esta SPEC nasce da `005-interface-responsiva` e a complementa. A 005 trata de **onde** a interface se adapta; esta trata de **como** cada elemento interativo se apresenta e se identifica.

> **Âmbito desta SPEC**: diagnóstico, padrões e critérios de aceitação. A implementação só começa após aprovação e depois de `/speckit-plan` e `/speckit-tasks`.

## Clarifications

### Session 2026-12-12

- Q: Como o botão de uma ação destrutiva (Excluir, Remover, Desistir, Arquivar) deve aparecer na tela? → A: Botão com contorno e texto na cor de erro (`OutlinedButton` com `error` no rótulo e no contorno), com peso menor que a ação principal.
- Q: Na Lista de desejos, como devem aparecer as três ações de cartão «Comprei», «Abrir link» e «Desistir»? → A: «Comprei» com preenchimento tonal (ação contextual principal do cartão); «Abrir link» e «Desistir» com contorno, e «Desistir» com o rótulo na cor de erro.
- Q: Nos diálogos de confirmação, os botões devem continuar como texto ou mudar de componente? → A: Continuam como `TextButton` na barra do diálogo; só a ação destrutiva do diálogo usa o rótulo em `error`.
- Q: Em que ordem a mudança deve ser entregue? → A: Por etapas: primeiro o componente compartilhado de ações de cartão e quem o usa; depois as telas com mais ações em texto; por último a revisão geral com capturas.

---

## 1. Contexto e problema (verificado no código em 2026-12-12)

O aplicativo usa Material 3 e um tema único em `core/ui/src/main/kotlin/br/com/diecastcollector/ui/theme/Theme.kt`, com tema claro, escuro e a opção «Sistema». Existem componentes compartilhados em `core/ui/.../ui/components/` (`AdaptableCardActions`, `AdaptiveFieldPair`, `FlowChipGroup`, `DialogList`, `SubscreenTopBar`, `ItemThumbnail`, `HelpFieldButton` e outros).

Ainda assim, a apresentação das ações não é uniforme. Contagem de elementos no código de produção (`app/src/main/java`, só chamadas de composable):

| Elemento | Ocorrências |
|---|---|
| `TextButton` | 154 |
| `Button` (filled) | 32 |
| `OutlinedButton` | 23 |
| `IconButton` | 32 |
| `FilterChip` | 31 |
| `DropdownMenuItem` | 20 |
| `FloatingActionButton` | 7 |
| `ExtendedFloatingActionButton` | 3 |
| `RadioButton` | 4 |
| `Checkbox` | 3 |
| `Switch` | 1 |
| `FilledTonalButton` | 1 |
| `Card` | 78 |
| `Surface` | 23 |
| `Modifier.clickable` | 2 |

Consequências observadas:

1. **Ação principal apresentada como texto.** O componente `AdaptableCardActions` desenha cada ação de cartão com `TextButton`. Na Lista de desejos, «Comprei», «Abrir link» e «Desistir» saem como texto sem contorno; nada no desenho indica que são botões. O mesmo componente é usado em outras telas.
2. **Volume de ações em texto.** `LocationsScreen` (12), `RaritySection` (10), `HelpHubScreen` (9), `NegotiationScreen` (9), `DataControlScreen` (8), `VariantFormScreen` (8), `ExemplarDetailScreen` (8), `CatalogScreen` (8), `PhotoEditorScreen` (7), `CollectionDetailScreen` (7), `DeleteOrArchiveSheet` (6) e `WishlistScreen` (5) concentram `TextButton`. Boa parte é ação de baixa ênfase legítima (por exemplo «Limpar filtros»); outra parte é ação principal ou destrutiva no mesmo estilo.
3. **Ação destrutiva sem sinal próprio.** «Desistir», «Remover», «Excluir» e «Arquivar» aparecem, em vários pontos, com o mesmo peso visual de uma ação neutra. O Material 3 não tem papel de cor «destrutivo»; hoje não há regra escrita sobre quando usar `error` e quando não usar.
4. **Peso visual de ações homônimas varia entre telas.** «Salvar» aparece como `Button` em formulários, como `TextButton` em diálogos e como `OutlinedButton` em folhas — a leitura de importância depende da tela, não da ação.
5. **Sem catálogo de padrões.** Não existe documento que diga qual componente usar para ação principal, secundária, destrutiva, contextual ou de navegação.

Não há indício de que o problema se limite à Lista de desejos: ele aparece em todo lugar que usa `AdaptableCardActions` e nas telas com muitas ações em texto.

## 2. Escopo

### 2.1 No escopo

- Catálogo de padrões de botão (filled, filled tonal, outlined, text, icon, FAB) por categoria de ação.
- Classificação de ações em principal, secundária, destrutiva, complementar e contextual, com representação visual definida.
- Auditoria de todas as telas e relatório de inconsistências.
- Padrões de estados visuais (normal, pressionado, foco, selecionado, desabilitado, carregando) e de feedback.
- Regras de acessibilidade: área de toque, contraste, rótulo semântico, independência de cor, fonte 200%.
- Reutilização: avaliação de um componente compartilhado de ação de cartão, com o peso certo por categoria.
- Auditoria de dimensionamento e integridade dos elementos interativos (seção 15): texto cortado, largura insuficiente, transbordo, alinhamento, distribuição em cartões, FAB e espaçamento.
- Compactação e proporção dos botões (seção 16): largura pelo conteúdo, dois padrões de apresentação (compacto em cartões, convencional em formulários e telas), texto em uma linha sem dividir palavra e espaçamento equilibrado.
- Plano de testes e critérios de aceitação verificáveis.

### 2.2 Fora do escopo

- Mudança de paleta, tipografia, espaçamento global ou identidade visual.
- Mudança de funcionalidade, regra de negócio, navegação, persistência ou contrato de dados.
- Redesenho de telas, reorganização de fluxos, novos recursos.
- Substituição de componentes por bibliotecas novas ou dependências extras.
- Alteração de textos e rótulos já aprovados (a SPEC 020 mantém a documentação; a 012 mantém a ajuda).

### 2.3 Ordem de entrega

A implementação vai por etapas, cada uma verificável:

1. **Etapa 1 — componente compartilhado de cartão:** peso por categoria no componente de ações de cartão e em quem o usa (Lista de desejos e demais cartões).
2. **Etapa 2 — telas com mais ações em texto:** Locais, Raridades, Ajuda, Negociação, Dados, formulários e detalhes; rebaixamento ou promoção de ações conforme a categoria.
3. **Etapa 3 — revisão geral:** varredura de todos os elementos interativos, capturas antes/depois, matriz de rastreabilidade e fechamento dos critérios de aceitação.
4. **Etapa 4 — dimensionamento:** auditoria medida de largura, corte de rótulo, distribuição em cartão e FAB em 360 dp, tablet, retrato, paisagem e fonte 200% (seção 15), com correção no componente, não na tela.
5. **Etapa 5 — compactação:** dois padrões de apresentação (compacto para ações de cartão, convencional para ações principais de formulários e telas), largura pelo conteúdo e rótulo em uma linha sem dividir palavra (seção 16), aplicados no componente compartilhado.

Cada etapa só fecha quando os testes instrumentados das telas que ela toca passam.

## 3. Decisões propostas (sujeitas a aprovação na revisão)

- **D-01 — Uma ação, um peso.** O componente escolhido depende da **categoria da ação**, não do lugar onde ela aparece. «Salvar» é principal em qualquer tela; «Cancelar» é secundária; «Excluir» é destrutiva.
- **D-02 — Texto só quando a interação já está clara.** `TextButton` fica reservado a ações complementares dentro de um bloco que já mostra outras ações, ou a ações em barra de diálogo (`confirmButton`/`dismissButton`), onde o padrão Material já é textual. Ação que abre fluxo, confirma operação ou altera dados não usa texto puro.
- **D-03 — Cor de alerta é exceção.** A cor `error` marca a ação destrutiva e o rótulo do risco. Não se usa cor de alerta para ação neutra, para destaque, nem para indicar seleção.
- **D-04 — Cartão com ação visível.** Em cartões, a ação contextual principal usa botão tonal (ex.: «Comprei»); as demais usam contorno, com rótulo inteiro. Ação destrutiva usa contorno com rótulo em `error` (ex.: «Desistir»). O menu de três pontos continua existindo para quando não couber (regra atual de `AdaptableCardActions`).
- **D-05 — Nada de novo sistema visual.** Reaproveitar tema, tokens e componentes de `core/ui`. Se faltar um componente de ação, criar um único componente compartilhado, e não variantes por tela.
- **D-06 — Comportamento intacto.** Trocar a aparência não pode mudar `onClick`, `enabled`, ordem de foco, texto, descrição de acessibilidade nem o resultado da operação.

## 4. User Scenarios & Testing *(mandatory)*

### User Story 1 - Identificar a ação principal de cada tela (Priority: P1)

O colecionador abre uma tela e reconhece, sem ler o código nem tocar em tudo, qual é a ação mais importante e quais são as secundárias.

**Why this priority**: sem isso o usuário não descobre as ações; é a base de todas as outras histórias.

**Independent Test**: percorrer as telas de formulário, detalhe e catálogo e conferir que cada ação principal tem o mesmo peso visual e que as secundárias têm peso menor, sem mudar o resultado de nenhum toque.

**Acceptance Scenarios**:

1. **Given** um formulário com «Salvar» e «Cancelar», **When** a tela abre, **Then** «Salvar» aparece como botão preenchido e «Cancelar» como ação de menor ênfase, ambos com o mesmo comportamento de hoje.
2. **Given** duas telas diferentes que gravam dados, **When** as duas abrem, **Then** a ação de gravar tem o mesmo componente e o mesmo peso nas duas.

---

### User Story 2 - Reconhecer ações destrutivas antes de tocar (Priority: P1)

O colecionador vê «Desistir», «Remover», «Excluir» e «Arquivar» com sinal claro de risco, diferente das ações positivas.

**Why this priority**: erro aqui apaga ou desfaz dado do acervo; o custo é alto e imediato.

**Independent Test**: abrir cada tela que oferece ação destrutiva, conferir a sinalização e confirmar que a operação continua pedindo confirmação quando já pedia.

**Acceptance Scenarios**:

1. **Given** um cartão de desejo aberto, **When** o usuário olha as ações, **Then** «Desistir» se distingue de «Comprei» sem depender só da cor, por rótulo e posição.
2. **Given** o diálogo de confirmação de uma exclusão, **When** ele abre, **Then** o botão que executa a exclusão usa a sinalização de risco e o que cancela não.

---

### User Story 3 - Ver que o texto é ação (Priority: P1)

O colecionador identifica que um elemento é tocável mesmo quando ele é um cartão, um ícone, um chip ou um campo — e o contrário também: nada parece botão sem ser.

**Why this priority**: é a queixa de origem («texto clicável que parece texto»); afeta a descoberta de todas as funções.

**Independent Test**: numa tela só, conferir cartão clicável, ícone de topo, chip de filtro e texto de apoio; cada um deve ter aparência compatível com a própria função.

**Acceptance Scenarios**:

1. **Given** a Lista de desejos com um item aberto, **When** o usuário vê «Comprei», «Abrir link» e «Desistir», **Then** os três se apresentam como ações tocáveis, com contorno ou preenchimento, e não como texto de conteúdo.
2. **Given** um cartão do Catálogo, **When** o usuário toca no cartão, **Then** nada mudou: a navegação é a mesma de hoje.
3. **Given** um filtro ativo, **When** o usuário procura a forma de limpar, **Then** «Limpar filtros» continua legível e tocável, com a mesma função.

---

### User Story 4 - Usar o app com tema, fonte e acessibilidade do sistema (Priority: P2)

O colecionador com fonte ampliada, tema escuro ou leitor de tela usa os mesmos botões sem corte, sem sobreposição e com rótulo audível.

**Why this priority**: acessibilidade é exigência da Constituição (Art. IV e VII); quebra aqui exclui usuários.

**Independent Test**: repetir os fluxos das histórias 1–3 com fonte 200%, tema escuro e leitor de tela ativo.

**Acceptance Scenarios**:

1. **Given** fonte em 200%, **When** a tela mostra três ações de cartão, **Then** nenhum rótulo é cortado; se não couber, as ações vão para o menu, como hoje.
2. **Given** um botão só de ícone, **When** o leitor de tela o foca, **Then** anuncia a ação, e não «botão».
3. **Given** tema escuro, **When** a tela abre, **Then** rótulo, contorno e fundo mantêm contraste suficiente.

---

### User Story 5 - Manter o padrão nas próximas telas (Priority: P3)

O mantenedor do projeto cria uma tela nova e encontra o padrão escrito, com o componente certo por categoria, em vez de escolher por imitação.

**Why this priority**: evita que a inconsistência volte; não bloqueia as entregas anteriores.

**Independent Test**: escrever uma tela de exemplo só com o catálogo de padrões e conferir que ela passa nos mesmos critérios de aceitação.

**Acceptance Scenarios**:

1. **Given** o catálogo de padrões aprovado, **When** uma tela nova precisa de ação destrutiva, **Then** existe um componente e uma regra escrita para ela.

---

### Edge Cases

- **Ação desabilitada durante gravação:** cartão de desejo salvando o item; a ação precisa parecer desabilitada e continuar sem efeito (regra atual: toque ignorado enquanto `working`).
- **Ação que não cabe na linha:** com fonte grande ou tela estreita, três ações viram menu; o menu mantém os rótulos inteiros.
- **Ação repetida na mesma tela:** dois botões iguais nomeados igual (por exemplo «Remover» num item e no diálogo); os rótulos de acessibilidade devem dizer de qual item se trata.
- **Diálogo com ação destrutiva:** a ação de risco fica à direita e o cancelamento à esquerda, sem trocar o comportamento atual.
- **Ação principal em tela sem conteúdo:** por exemplo, Catálogo vazio; a ação principal continua visível e com o mesmo peso.
- **Somente ícone:** a ação tem descrição semântica e área de toque de 48 × 48 dp.
- **Estado de carregamento:** a tela mostra que está trabalhando; durante esse estado nenhuma ação destrutiva pode disparar duas vezes.

## 5. Requirements *(mandatory)*

### 5.1 Catálogo de padrões de ação

- **FR-4001**: O sistema MUST definir, para cada categoria de ação, um único componente padrão do Material 3: principal (filled), destrutiva (outlined com cor de erro, conforme D-03), secundária (outlined), complementar (`TextButton` só nas hipóteses de D-02) e contextual (`IconButton` com descrição, ou ação de cartão).
- **FR-4002**: Toda ação que altera dados ou abre um fluxo MUST ter aparência de botão reconhecível (preenchido, tonal ou com contorno), e MUST NOT ser apresentada como texto sem contorno.
- **FR-4003**: `TextButton` MUST ficar restrito a ação complementar dentro de um bloco que já mostre outras ações e a barra de botões de diálogo. Na barra de diálogo, confirmar e cancelar continuam como texto; a ação destrutiva usa o rótulo em `error`.
- **FR-4004**: O sistema MUST usar no máximo uma ação principal visível por bloco de tela; quando houver duas candidatas, uma delas MUST ser rebaixada a secundária.
- **FR-4005**: A mesma ação, em telas diferentes, MUST usar o mesmo componente e o mesmo peso visual.

### 5.2 Ações destrutivas

- **FR-4006**: Ação destrutiva MUST ser distinguida por rótulo explícito («Excluir», «Remover», «Desistir», «Arquivar») e por sinalização visual própria, sem depender só da cor: botão com contorno (não preenchido) e rótulo na cor de erro.
- **FR-4007**: Ação destrutiva MUST NOT ser preenchida e MUST NOT receber a ênfase visual da ação principal da tela.
- **FR-4008**: A cor de alerta MUST ser usada só em ação destrutiva e na mensagem do risco; MUST NOT ser usada em ação neutra, em destaque de seleção ou em decoração.
- **FR-4009**: Quando a operação já pede confirmação, a confirmação MUST manter o texto atual e apresentar a ação de risco e o cancelamento conforme FR-4006.

### 5.3 Elementos interativos que não são botão

- **FR-4010**: Cartão, item de lista e superfície clicável MUST ter indicação visual de toque (superfície, elevação, contorno ou seta) e MUST manter sua área de toque atual.
- **FR-4011**: Botão só de ícone MUST ter descrição semântica que diga a ação e o alvo quando o ícone se repetir na tela.
- **FR-4012**: Chip de filtro MUST mostrar estado selecionado por forma e peso, não só por cor.
- **FR-4013**: Campo de entrada, seletor, caixa de seleção, opção, chave e aba MUST manter o desenho próprio de cada componente; MUST NOT ser convertidos em botão.
- **FR-4014**: Menu suspenso e menu contextual MUST usar o mesmo peso de rótulo e a mesma ordem de ações em todas as telas.

### 5.4 Estados e feedback

- **FR-4015**: Todo elemento interativo MUST apresentar os estados normal, pressionado, foco, selecionado e desabilitado, conforme o componente do Material 3.
- **FR-4016**: Ação desabilitada MUST parecer desabilitada e MUST NOT executar a operação.
- **FR-4017**: Operação em andamento MUST indicar o estado de carregamento e MUST impedir o toque repetido na mesma ação.
- **FR-4018**: O foco de teclado e de leitor de tela MUST seguir a ordem de leitura da tela, sem saltos.

### 5.5 Acessibilidade e responsividade

- **FR-4019**: Todo elemento interativo MUST ter área de toque de pelo menos 48 × 48 dp.
- **FR-4020**: Elementos interativos vizinhos MUST ter separação mínima de 8 dp entre as áreas de toque, para evitar toque acidental.
- **FR-4021**: Contraste entre rótulo, ícone e superfície MUST atender ao nível AA nos temas claro e escuro.
- **FR-4022**: Com fonte em 200%, nenhum rótulo de ação MUST ser cortado; quando não couber, as ações MUST ir para o menu, como a regra atual.
- **FR-4023**: O padrão MUST valer de 360 dp a tablet/dobrável, em retrato e paisagem.

### 5.6 Reutilização e arquitetura

- **FR-4024**: O padrão MUST ser aplicado por meio de componentes compartilhados em `core/ui/.../ui/components/`; MUST NOT haver cópia de estilo por tela.
- **FR-4025**: O componente de ações de cartão MUST receber a categoria da ação para escolher o peso visual, mantendo a API atual ou uma evolução compatível.
- **FR-4026**: Nenhuma tela MUST ganhar dependência nova para cumprir esta SPEC.
- **FR-4027**: A alteração MUST NOT mudar `onClick`, `enabled`, textos, navegação, contratos de dados ou persistência.

### 5.7 Não regressão

- **FR-4028**: Os testes instrumentados existentes das telas afetadas MUST continuar passando, sem afrouxar asserção.
- **FR-4029**: Nenhuma ação existente MUST ser removida ou escondida por causa do novo peso visual.
- **FR-4030**: A ajuda contextual (SPEC 012) e a documentação (SPEC 020) MUST ser atualizadas quando um rótulo ou uma posição de ação mudar.

### 5.8 Requisitos não funcionais

- **NFR-401 (desempenho)**: a mediana do tempo de abertura das telas afetadas MUST NOT piorar mais de 10% em relação à medição anterior da mesma tela, medida em 3 execuções com partida fria.
- **NFR-402 (tema)**: os botões MUST herdar o tema claro/escuro e a opção «Sistema», sem cor fixa em código.
- **NFR-403 (idioma)**: rótulos e mensagens MUST ficar em pt-BR, com identificadores de código em inglês.
- **NFR-404 (rastreabilidade)**: cada tela alterada MUST registrar antes/depois em `docs/validacao.md`.
- **NFR-405 (privacidade)**: nenhuma tela nova MUST abrir conexão de rede.

### 5.9 Regras de negócio (comportamento)

- **RN-401**: A aparência não autoriza nem impede operação; as validações continuam nas regras de domínio.
- **RN-402**: Ação destrutiva continua exigindo confirmação onde já exige; a SPEC não cria nem remove confirmações.
- **RN-403**: A ação de risco nunca é a ação padrão de um diálogo (o foco inicial fica na saída segura ou no cancelamento).
- **RN-404**: Um bloco de tela não repete a mesma ação com dois componentes diferentes.

### 5.10 Dimensionamento responsivo e integridade (seção 15)

- **FR-4031**: Nenhum rótulo de botão MUST ser cortado, truncado ou parcialmente ocultado em condições normais de uso.
- **FR-4032**: As dimensões de um botão MUST considerar o conteúdo, o tamanho da fonte do sistema e a área disponível; largura fixa em dp MUST NOT cortar o rótulo.
- **FR-4033**: Quando não houver espaço, a tela MUST usar solução responsiva: reorganização, quebra de linha controlada, disposição vertical ou menu, conforme a largura.
- **FR-4034**: O dimensionamento MUST NOT ser corrigido reduzindo o tamanho da fonte abaixo do definido no tema.
- **FR-4035**: O componente MUST suportar rótulo curto e longo e texto de outro idioma sem corte, alinhando ícone e rótulo na mesma linha de base.
- **FR-4036**: Cartão com múltiplas ações MUST distribuir os botões de forma equilibrada, sem amontoar nem deixar sobra de largura.
- **FR-4037**: `FloatingActionButton` e `ExtendedFloatingActionButton` MUST ter dimensão compatível com o rótulo, mantendo o formato próprio do componente.
- **FR-4038**: Nenhum conteúdo de elemento interativo MUST ultrapassar os limites do componente nem se sobrepor a outro elemento.
- **FR-4039**: O padrão MUST funcionar em telas estreitas e largas, diferentes densidades de pixels, retrato e paisagem, e com fonte ampliada pelo sistema.
- **FR-4040**: Espaçamento entre elementos interativos MUST ser suficiente para separar áreas de toque, e a legibilidade do rótulo MUST ser preservada em qualquer ajuste.

### 5.11 Compactação e proporção dos botões (seção 16)

- **FR-4041**: O botão MUST ter largura determinada pelo conteúdo: rótulo mais `contentPadding` horizontal do padrão. Largura fixa, `weight` e `fillMaxWidth` MUST NOT ser usados para igualar botões de um mesmo grupo.
- **FR-4042**: O sistema MUST oferecer exatamente dois padrões de apresentação: **compacto**, para ações dentro de cartões, linhas e itens de lista, e **convencional**, para ações principais de formulários, telas, folhas e diálogos.
- **FR-4043**: O padrão compacto MUST usar padding horizontal de 12 dp, altura visível de 32 a 36 dp e área de toque de 48 dp.
- **FR-4044**: O padrão convencional MUST usar o `contentPadding` do Material 3 (24 dp horizontal) e altura mínima de 48 dp.
- **FR-4045**: O rótulo de ação MUST ser desenhado em uma única linha. Palavra MUST NOT ser dividida entre duas linhas (ex.: «Exclu/ir»).
- **FR-4046**: Botões vizinhos MUST ter 8 dp de espaço entre as áreas de toque; o espaço restante do grupo MUST NOT ser distribuído esticando os botões.
- **FR-4047**: Botões do mesmo grupo MUST ter altura visual uniforme.
- **FR-4048**: Quando o grupo não couber na largura disponível, o componente MUST reorganizar a apresentação: quebra do grupo em mais de uma linha, empilhamento ou menu, sem cortar rótulo e sem dividir palavra.
- **FR-4049**: O padrão compacto MUST manter área de toque de pelo menos 48 × 48 dp, mesmo com o desenho mais estreito.
- **FR-4050**: O ajuste de compactação MUST NOT reduzir `fontSize`, `contentPadding` abaixo do mínimo do padrão nem a área de toque.
- **FR-4051**: O padrão MUST ser exposto pelo componente compartilhado de ação; telas MUST NOT redefinir padding, altura ou largura de botão.
- **FR-4052**: A compactação MUST NOT mudar rótulo, ordem das ações, `onClick` ou `enabled` (mantém FR-4027 e RN-404).
- **FR-4053**: A cápsula do padrão compacto MUST ter de 32 a 36 dp de altura visível, com forma de pílula, e a área de toque de 48 dp MUST ser obtida fora da cápsula, sem aumentar o desenho dela.
- **FR-4054**: O grupo compacto MUST ficar alinhado ao início do bloco, em uma linha quando couber, com 8 dp entre as cápsulas.

### 5.12 Key Entities

- **Categoria de ação**: principal, secundária, destrutiva, complementar, contextual. Define o componente e a ênfase.
- **Padrão de ação**: combinação aprovada de categoria, componente, rótulo, ícone e estados.
- **Elemento interativo**: botão, ícone, cartão, chip, campo, seletor, aba, menu. Cada um tem desenho próprio e regra de toque.
- **Inventário de telas**: lista das telas, das ações e da categoria de cada ação, usada para a auditoria e para os testes.

## 6. Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-4001**: 100% das ações que alteram dados ou abrem fluxo aparecem com aparência de botão reconhecível (contorno, preenchimento ou tonal), verificado tela a tela no inventário.
- **SC-4002**: 100% das ações destrutivas do app recebem a sinalização de risco definida, sem nenhuma delas com o peso da ação principal.
- **SC-4003**: Cada tela tem no máximo uma ação principal visível por bloco.
- **SC-4004**: A mesma ação (por exemplo «Salvar», «Cancelar», «Remover») usa o mesmo componente em 100% das telas.
- **SC-4005**: Zero regressão funcional: todos os testes instrumentados existentes das telas afetadas passam, e o número de testes não diminui.
- **SC-4006**: 100% dos elementos interativos medidos têm área de toque de pelo menos 48 × 48 dp.
- **SC-4007**: Com fonte em 200%, zero rótulos de ação cortados nas telas do inventário.
- **SC-4008**: 100% dos botões só de ícone têm descrição semântica verificável por teste.
- **SC-4009**: Contraste AA confirmado nos temas claro e escuro nas telas do inventário.
- **SC-4010**: Nenhuma dependência nova no build após a implementação.
- **SC-4011**: Zero rótulos de ação cortados ou ocultados nas telas do inventário, em 360 dp, tablet, retrato, paisagem e fonte 200%.
- **SC-4012**: 100% dos botões medidos cabem no conteúdo sem transbordar o componente nem sobrepor outro elemento.
- **SC-4013**: 100% dos cartões com mais de uma ação distribuem os botões de forma equilibrada, medidos nos mesmos cenários de SC-4011.
- **SC-4014**: 100% dos FABs medidos comportam o próprio rótulo, sem corte e sem perder o formato do componente.
- **SC-4015**: 100% dos botões medidos têm largura igual ao conteúdo mais o padding do padrão, sem botão esticado por `weight` ou `fillMaxWidth` em grupo.
- **SC-4016**: Zero palavras divididas entre linhas em rótulos de ação, em 360 dp, tablet e fonte 200%.
- **SC-4017**: 100% dos grupos medidos têm alturas uniformes e 8 dp entre botões vizinhos.
- **SC-4018**: Os dois padrões são usados conforme a tabela da seção 16; nenhuma tela define padding ou altura de botão por conta própria.
- **SC-4019**: 100% dos botões compactos medidos mantêm área de toque de pelo menos 48 × 48 dp.

## 7. Estratégia de testes

| # | Cenário obrigatório | Tipo | Requisito |
|---|---|---|---|
| T01 | «Comprei» tonal, «Abrir link» e «Desistir» com contorno na Lista de desejos | Instrumentado | FR-4002/FR-4010 |
| T02 | Ação destrutiva com contorno e rótulo em erro; nenhuma delas preenchida | Instrumentado | FR-4006/FR-4007 |
| T03 | Mesmo componente para «Salvar» em todas as telas de formulário | Instrumentado + revisão | FR-4005 |
| T04 | Toque de cada ação continua chamando o mesmo callback | Instrumentado | FR-4027/RN-401 |
| T05 | Ação desabilitada durante gravação não dispara de novo | Instrumentado | FR-4016/FR-4017 |
| T06 | Menu de três pontos quando as ações não couberem | Instrumentado | FR-4022 |
| T07 | Área de toque ≥ 48 × 48 dp e separação ≥ 8 dp entre elementos vizinhos do inventário | Instrumentado | FR-4019/FR-4020 |
| T08 | Descrição semântica dos botões só de ícone | Instrumentado | FR-4011/FR-4008 |
| T09 | Contraste e legibilidade em tema claro e escuro | Instrumentado | FR-4021/NFR-402 |
| T10 | 360 dp, tablet/dobrável, retrato, paisagem e fonte 200% | Instrumentado | FR-4023/FR-4022 |
| T11 | Nenhum uso de cor de alerta fora de ação destrutiva | Revisão de código + teste | FR-4008 |
| T12 | Suíte existente das telas afetadas sem regressão | Regressão | FR-4028 |
| T13 | Nenhum rótulo de ação cortado, truncado ou ocultado nas telas do inventário | Instrumentado | FR-4031/FR-4038 |
| T14 | Botão cabe no conteúdo com rótulo curto, longo e fonte 200%, sem transbordar | Instrumentado | FR-4032/FR-4035 |
| T15 | Cartão com uma, duas e três ações distribuídas de forma equilibrada | Instrumentado | FR-4036 |
| T16 | FAB e FAB estendido com o rótulo inteiro, em 360 dp e em tablet | Instrumentado | FR-4037 |
| T17 | Mesmo conteúdo em 360 dp, tablet, retrato, paisagem e densidades diferentes | Instrumentado | FR-4039 |
| T18 | Nenhum texto de ação com fonte reduzida para caber | Revisão de código | FR-4034 |
| T19 | Largura do botão compacto e do convencional igual ao rótulo mais o padding do padrão | Instrumentado | FR-4041/FR-4043/FR-4044 |
| T20 | «Excluir» e rótulo longo em uma única linha, sem dividir palavra, com fonte 100% e 200% | Instrumentado | FR-4045 |
| T21 | Dois padrões aplicados: cartão compacto e formulário convencional | Instrumentado + revisão | FR-4042/FR-4051 |
| T22 | Grupo que não cabe reorganiza sem cortar rótulo nem dividir palavra | Instrumentado | FR-4048 |
| T23 | Alturas uniformes e 8 dp entre botões vizinhos, sem esticar | Instrumentado | FR-4046/FR-4047 |
| T24 | Área de toque de 48 dp preservada no padrão compacto | Instrumentado | FR-4049 |

Testes visuais: captura antes/depois por tela, guardadas em `docs/`, com o nome da tela e a data, no mesmo padrão das capturas já usadas na SPEC 021.

## 8. Dependências e impacto em outras SPECs

| SPEC | Impacto |
|---|---|
| `005-interface-responsiva` | Origem do componente de ações de cartão; esta SPEC trata o peso visual e, na seção 15, o dimensionamento dos elementos interativos. A 005 continua responsável por largura de janela e classe de tamanho; nenhuma regra dela muda. |
| `006-preferencia-aparencia` | Tema claro/escuro. Nenhuma mudança de cor; só o uso correto dos papéis existentes. |
| `012-manual-no-app` | Ajuda contextual cita nomes de botão; se um rótulo mudar, a ajuda precisa acompanhar (FR-4030). |
| `018-reorganizar-ajustes` | Tela de Ajustes com muitas ações em texto; entra na auditoria. |
| `020-sincronizar-documentacao` | Manuais e documentação citam telas; revisão depois da implementação. |
| `021-classificacao-raridades` | `RaritySection` tem 10 `TextButton`; as ações Editar/Remover/Histórico entram na auditoria, sem mudar as regras de classificação. |

## 9. Identificação de impactos (governança)

- **Mudança visível de identidade?** Não. Os papéis de cor e a tipografia continuam os mesmos; muda o componente usado para cada ação.
- **Mudança de comportamento?** Não é permitida por esta SPEC (FR-4027).
- **Mudança de dados?** Nenhuma tabela, campo ou migração.
- **Aprovação necessária**: a revisão desta SPEC antes de `/speckit-plan`. Se a revisão pedir mudança de paleta ou tipografia, a decisão precisa de aprovação explícita e de ADR.

## 10. Assumptions

- O Material 3 já presente no projeto cobre todos os componentes necessários; não é preciso biblioteca nova.
- As capturas e os testes usam o emulador e o aparelho já usados nas SPECs 005 e 021.
- A ordem de leitura atual das telas é correta; a SPEC ajusta aparência e rótulos, não a estrutura de navegação.
- A identificação das ações destrutivas parte dos rótulos em uso («Excluir», «Remover», «Desistir», «Arquivar»); rótulos novos só entram depois da revisão.
- Textos aprovados na SPEC 012 e no manual não mudam nesta etapa; se um rótulo precisar mudar, a mudança passa pela revisão desta SPEC.

## 11. Dimensionamento responsivo e integridade dos elementos interativos (seção 15)

Auditoria específica do dimensionamento dos botões e dos demais elementos interativos de
todas as telas. Complementa a `005-interface-responsiva` (que trata largura e classe de
janela) sem repetir o escopo dela.

### 11.1 O que a auditoria procura e corrige

- Texto cortado ou parcialmente exibido.
- Botão com largura insuficiente.
- Conteúdo ultrapassando os limites do componente.
- Ícone e texto desalinhados.
- Botão excessivamente estreito ou alto.
- Distribuição inadequada de botões em cartões.
- Componente que não se adapta à largura disponível.
- FAB com dimensão incompatível com o rótulo.
- Sobreposição de elementos.
- Espaçamento insuficiente.

### 11.2 Regras obrigatórias

1. Nenhum texto de botão cortado, truncado ou parcialmente oculto em uso normal — FR-4031.
2. Dimensão considera conteúdo, tamanho da fonte e área disponível — FR-4032.
3. Sem espaço, usar solução responsiva: reorganização, quebra de linha controlada ou
   disposição vertical — FR-4033.
4. Não corrigir dimensionamento reduzindo excessivamente a fonte — FR-4034.
5. Textos longos e de outros idiomas entram na definição do componente — FR-4035.
6. Cartão com várias ações distribui os botões de forma equilibrada — FR-4036.
7. FAB com dimensão adequada ao conteúdo e ao formato do componente — FR-4037.
8. Compatibilidade com resoluções, densidades, orientações e tamanhos de tela — FR-4039.
9. Configurações de acessibilidade, incluindo ampliação da fonte, respeitadas — FR-4039.
10. Legibilidade e área mínima de toque preservadas — FR-4040.

> **Relação com a seção 16:** a quebra de linha prevista no item 3 vale para o grupo de
> botões, não para a palavra do rótulo. O rótulo fica em uma linha só (FR-4045) e o grupo se
> reorganiza quando não couber (FR-4048).

### 11.3 Critério de aceitação

Todos os textos, ícones e conteúdos dos elementos interativos MUST permanecer
integralmente visíveis, legíveis, alinhados e acessíveis, sem corte, sobreposição ou
transbordo dos limites do componente. Verificação: SC-4011 a SC-4014 e testes T13–T18.

### 11.4 Cenários de teste

Smartphone e tablet; tela estreita e larga; densidades diferentes; fonte ampliada; rótulo
curto e longo; cartão com uma e com várias ações; tema claro e escuro; retrato e paisagem.

## 12. Compactação e dimensionamento proporcional dos botões (seção 16)

Os botões usam dimensão proporcional ao conteúdo e à importância da ação. Não ocupam espaço
horizontal desnecessário e não ficam todos com a mesma largura.

### 12.1 O que a seção corrige

- Botão esticado para ocupar a largura toda do bloco, com sobra de espaço.
- Grupo de botões com largura igual por `weight`, que aperta o rótulo.
- Palavra dividida entre duas linhas (ex.: «Exclu/ir»).
- Espaçamento grande entre botões de um mesmo grupo.
- Alturas diferentes entre botões vizinhos.
- Fonte ou padding reduzidos para conseguir caber.

### 12.2 Dois padrões de apresentação

| Padrão | Onde | Padding horizontal | Altura visível | Área de toque | Largura |
|---|---|---|---|---|---|
| **Compacto** | ações dentro de cartões, linhas, itens de lista e seções | 12 dp | 32–36 dp (pílula) | 48 dp, fora da cápsula | do conteúdo |
| **Convencional** | ações principais de formulários, telas, folhas e diálogos | 24 dp (Material 3) | 48 dp | 48 dp | do conteúdo |

Desenho aprovado da seção 16: cápsulas pequenas, alinhadas à esquerda, com o texto em uma
linha. Exemplo: «Disponibilidade» e «Negociar» lado a lado; «Excluir» em cápsula com contorno
e rótulo na cor de erro.

O padrão compacto serve para o cartão não ficar visualmente carregado. O convencional mantém
o peso de ação principal de formulário e de tela.

### 12.3 Regras obrigatórias

1. Nenhum botão é expandido automaticamente para ocupar a mesma largura do vizinho — FR-4041.
2. A largura vem do conteúdo, com padding horizontal do padrão — FR-4041, FR-4043, FR-4044.
3. O espaço horizontal entre botões do grupo é de 8 dp, e não uma sobra distribuída — FR-4046.
4. Botões do mesmo grupo têm altura visual uniforme — FR-4047.
5. O rótulo é apresentado em uma única linha — FR-4045.
6. Palavra nunca é dividida entre linhas — FR-4045.
7. O espaço restante fica com o contêiner; os botões não são esticados — FR-4041, FR-4046.
8. Sem largura suficiente, o grupo se reorganiza: mais de uma linha, empilhamento ou menu — FR-4048.
9. Área de toque de pelo menos 48 × 48 dp é preservada fora da cápsula, que continua com 32–36 dp — FR-4049, FR-4053.
10. Fonte e padding não são reduzidos para caber — FR-4050.

### 12.4 Critério de aceitação

Os botões MUST apresentar aparência compacta, com largura proporcional ao conteúdo, rótulos
integralmente visíveis em uma linha e espaçamento equilibrado, mantendo acessibilidade e
responsividade em smartphones e tablets. Verificação: SC-4015 a SC-4019 e testes T19–T24.

### 12.5 Cenários de teste

Smartphone (360 dp) e tablet; retrato e paisagem; fonte 100% e 200%; rótulo de uma palavra
(«Excluir») e rótulo longo; grupo com uma, duas e três ações; cartão, seção e formulário.

## 13. Rastreabilidade (esqueleto)

| Requisito | História | Teste | Tela |
|---|---|---|---|
| FR-4001–FR-4005 | US1, US5 | T03, T04 | todas as telas do inventário |
| FR-4006–FR-4009 | US2 | T02, T11 | Desejos, Duplicados, Catálogo, detalhes, Ajustes |
| FR-4010–FR-4014 | US3 | T01, T06, T08, T067 | Desejos, Catálogo, filtros, menus |
| FR-4015–FR-4018 | US3, US4 | T05, T06, T068 | formulários e cartões |
| FR-4019–FR-4023 | US4 | T07, T09, T10 | todas |
| FR-4024–FR-4027 | US5 | T03, T12 | `core/ui` e telas afetadas |
| FR-4028–FR-4030 | US5 | T12 | suíte existente e ajuda |
| FR-4031–FR-4040 | auditoria de dimensionamento | T13–T18 | todas as telas do inventário |
| FR-4041–FR-4054 | auditoria de compactação | T19–T24 | cartões, seções, formulários e telas do inventário |

A matriz completa, com tela, ação, categoria e componente escolhido, é entregável do `/speckit-plan` (inventário) e do `/speckit-tasks`.
