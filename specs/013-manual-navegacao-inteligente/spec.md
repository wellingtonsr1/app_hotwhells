# Feature Specification: Navegação inteligente do Manual Completo

**Feature Branch**: `013-manual-navegacao-inteligente`

**Created**: 2026-12-03

**Status**: Implementado (2026-12-04) — US1–US5 entregues, com testes unitários e instrumentados verdes. Pendências registradas em `tasks.md`: medição de latência em aparelho físico (T057; no emulador as três medidas ficaram acima de 300 ms) e anúncios do TalkBack (o emulador roda sem áudio; a semântica é coberta por `HelpAccessibilityTest`).

**Nome da spec**: `spec-manual-navegacao-inteligente`

**Input**: User description: "Analisar e aprimorar a navegação do Manual Completo do Diecast Collector, hoje predominantemente sequencial (apenas «Próximo capítulo» e seta superior), implementando índice geral hierárquico, acesso direto a capítulos e seções, índice permanentemente acessível, retorno ao início, identificação da posição e do progresso, memorização da última posição e navegação responsiva, preservando obrigatoriamente a ajuda contextual existente e permitindo voltar à tela de origem. Não presumir substituição da estrutura atual: reaproveitar componentes, conteúdo e associações tela ↔ capítulo já existentes."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I (nada do conteúdo ou do acervo é perdido), II.5 (reutilização antes de duplicar), IV.1 (pt-BR), IV.5–IV.7 (48 dp, acessibilidade, estado preservado), V (verificação e testes), VI.10 (offline), VII.2–VII.14 (classes de janela, responsividade, temas, regressão), G1 e G5.

> **Âmbito**: esta é uma feature de **navegação e leitura** sobre o manual que já está embarcado. Nenhum requisito cria, altera ou remove capítulo, texto, figura, associação tela ↔ capítulo, tela do aplicativo, esquema de banco, migração, permissão, `applicationId` ou nome do produto. A fonte oficial continua sendo `docs/manual/MANUAL_USUARIO_COMPLETO.md`.

---

## 1. Análise obrigatória do sistema existente (verificada em 2026-12-03)

### 1.1 Estrutura e organização do Manual Completo

| Item | Situação verificada |
|---|---|
| Fonte oficial | `docs/manual/MANUAL_USUARIO_COMPLETO.md`, 3.705 linhas, versão declarada 0.1.0 (versionCode 1) |
| Capítulos | 36 capítulos numerados por título `# N. Título`; o capítulo 7 (Busca) é **histórico** e fica fora do app (D-04 da spec 012), restando 35 tópicos no pacote |
| Seções | 363 seções `### Título` (Finalidade, Como acessar, Identificação visual, Elementos da tela, Como utilizar, Exemplos, Regras e validações, Mensagens, Dicas, Problemas comuns, Assuntos relacionados). **Não há subseções `####`** |
| Sumário | Lista manual de 36 linhas no início do documento (linhas 22–59), com links para as âncoras dos capítulos |
| Agrupamento editorial | 9 grupos (Introdução e primeiros passos, Acervo, Coleções e séries, Código de barras e duplicados, Lista de desejos, Financeiro, Localizações, Ajustes/dados/privacidade, Exemplo completo), definidos na geração por faixas de capítulo |
| Associação com telas | Metadados `<!-- help ... -->` em cada capítulo, com `tela` (relação principal), `cobre` (capítulo-mãe) ou `assunto`; o capítulo histórico usa `historico` |

### 1.2 Componentes responsáveis pela exibição e navegação

| Componente | Papel atual |
|---|---|
| `tools/manualgen` | Converte a fonte, na compilação, em `manifest.json`, `topics/<id>.json`, `search.json` e figuras. Os grupos são atribuídos por `GROUP_RANGES` em `Main.kt`; seções existem **apenas** no JSON do tópico, não no manifest |
| `HelpModels.kt` / `AssetManualContentRepository.kt` | Decodificam o pacote; manifest e tópicos são memorizados sob demanda |
| `HelpHubScreen.kt` | Central: pesquisa, FAQ, «Continuar de onde parei» e índice **plano por grupo → capítulo**. Não lista seções e não expande/recolhe |
| `HelpTopicScreen.kt` | Leitura do capítulo: título, introdução, seções e blocos; ao final, apenas «Próximo capítulo» |
| `HelpCenterScreen.kt` | Em janela média/expandida, índice à esquerda e capítulo à direita (lista-detalhe); em compacta, empilha por rotas |
| `HelpResolver.kt` + `HelpTopBarAction.kt` | Ajuda contextual: resolve a rota atual pelo manifest (`tela` antes de `cobre`) e abre o capítulo correspondente |
| `AppNavHost.kt` | Rotas `help` e `help/topic/{topicId}?blockId&entry&from`; fornece ao shell o manifest e a navegação da ajuda |

### 1.3 Funcionamento atual dos controles anterior/próximo

- **Avançar**: somente «Próximo capítulo», no **fim** do conteúdo do capítulo (não é fixo na tela e exige rolar até o final). O próximo é calculado por `order` no manifest.
- **Retroceder**: **não existe** controle de capítulo anterior. A seta superior executa `popBackStack()`; ela volta para a tela anterior da pilha — que pode ser o índice, a busca, outra tela do app ou, após avançar por «Próximo capítulo», o capítulo anterior.
- O `contentDescription` da seta diz «Voltar ao índice», mas o comportamento real é «voltar na pilha»: rótulo e ação divergem quando o capítulo foi aberto pela ajuda contextual.
- O argumento de rota `from` já é gravado pela ajuda contextual e pela central, mas **não é lido** por `HelpTopicViewModel` nem por `HelpCenterScreen`. O retorno à origem hoje depende só da pilha.
- Avançar por «Próximo capítulo» empilha uma nova rota sem `from`: a volta passa a percorrer capítulos e deixa de ser um retorno direto à origem.

### 1.4 Apresentação em celular, tablet e computador

- **Compacta (< 600 dp)**: índice e capítulo são telas separadas; o capítulo ocupa a largura toda, com coluna de leitura limitada a 720 dp.
- **Média/expandida (≥ 600 dp)**: lista-detalhe com índice à esquerda e capítulo à direita; o painel direito não troca a rota ao escolher um capítulo.
- Texto, figuras e tabelas já são responsivos; alvos de toque de 48 dp; temas claro/escuro herdados do Material 3 e fonte do sistema respeitada.
- «Computador» é atendido pela mesma interface adaptativa (janela expandida / emulador desktop), não por uma versão separada.

### 1.5 Mecanismos já existentes que podem ser reaproveitados

1. **Manifest e tópicos gerados**: já contêm grupos, ordem editorial, títulos, âncoras, telas associadas e seções (no JSON do tópico). Não é preciso criar uma segunda estrutura de capítulos.
2. **Índice por grupos** da central: já é a base do índice geral; falta profundidade e navegação a partir do capítulo.
3. **Rota de capítulo com `blockId` e rolagem para o bloco**: a busca já prova que é possível abrir um capítulo em um ponto específico; o mesmo mecanismo atende o salto para uma seção.
4. **Ajuda contextual existente**: `HelpResolver` + metadados `tela`/`cobre` já mapeiam 100% dos destinos cobertos; a associação **não** deve ser recriada.
5. **Persistência local da ajuda**: `ManualHistoryStore` (DataStore `manual_history`, até 5 entradas) já guarda leituras, sobrevive ao encerramento do processo e fica fora do backup.
6. **Layout adaptativo**: `helpUsesTwoPane` e a largura máxima de leitura já resolvem as classes de janela; faltam os controles persistentes.
7. **Temas, tipografia e componentes**: tudo já vem do tema do app; nenhuma biblioteca nova é necessária.

### 1.6 Limitações verificadas da implementação atual

| ID | Limitação | Consequência para o usuário |
|---|---|---|
| L-01 | O índice mostra grupo → capítulo, mas **não lista seções** | Não há como ir direto a «Problemas comuns» ou «Regras e validações» de um capítulo |
| L-02 | O manifest não publica as seções | Um índice com seções exigiria abrir os 35 JSONs de tópico ou duplicar a estrutura — nenhuma das duas é aceitável |
| L-03 | O capítulo **não oferece acesso ao índice**; a seta apenas volta na pilha | Em compacta, o usuário precisa sair do capítulo e chegar à central para consultar outro assunto |
| L-04 | Não existe **capítulo anterior**; «Próximo» só existe no fim da rolagem | Retroceder exige voltar e reabrir; avançar exige rolar o capítulo inteiro |
| L-05 | Não existe **retorno imediato ao início** | O usuário refaz o caminho até a primeira página |
| L-06 | A barra superior mostra só o título | Não há número do capítulo, grupo, seção atual nem posição relativa |
| L-07 | Não há **indicador de progresso** | O usuário não sabe quanto do manual já percorreu |
| L-08 | O histórico guarda apenas **capítulo**, sem seção nem posição de rolagem, e é uma lista de até 5 itens | Retomar a leitura cai no início do capítulo, não no ponto em que parou |
| L-09 | `from` é gravado e ignorado | O retorno à tela de origem funciona só por acidente da pilha e deixa de funcionar após navegar entre capítulos |
| L-10 | O rótulo «Voltar ao índice» não corresponde à ação | Leitor de tela anuncia um destino que a seta não cumpre |

### 1.7 Conclusão da análise

A estrutura atual **não precisa ser substituída**. Ela já tem a fonte única, a hierarquia editorial (grupo → capítulo → seção), o salto para bloco, a ajuda contextual e a preferência local. O que falta é **expor a hierarquia que já existe** e **tornar os controles persistentes**. A implementação deve, portanto:

- publicar as seções no manifest gerado (derivadas da mesma fonte, sem segunda lista);
- transformar o índice em um **sumário navegável hierárquico** disponível sobre o capítulo;
- acrescentar controles fixos de anterior/próximo/início e a identificação de posição/progresso;
- estender a preferência local existente para guardar **capítulo + seção** da última leitura;
- consumir o `from` já existente para o retorno explícito à tela de origem, sem tocar nas associações tela ↔ capítulo.

---

## 2. Decisões de escopo e interface

### D-01 — O sumário é um painel sobre a leitura, não uma nova tela obrigatória

**Decisão**: o índice geral hierárquico é aberto por uma ação fixa no topo do capítulo e apresentado como **painel de navegação** (gaveta modal em janela compacta; painel lateral em janela média/expandida, aberto sob demanda e fechável para devolver a largura de leitura). A central existente continua sendo a página inicial do manual, com pesquisa, FAQ e «Continuar de onde parei».

**Por quê**: manter o capítulo na pilha garante que abrir o índice e escolher outro capítulo **não perca a origem**, e evita o vaivém tela de índice → capítulo → tela de índice. Reaproveita o índice por grupos já existente em vez de criar uma segunda central.

**Alternativa não adotada**: empurrar a rota da central a cada consulta ao índice. Rejeitada porque aprofunda a pilha, transforma «voltar» em histórico de consultas e afasta o usuário da tela de origem.

### D-02 — As seções passam a vir do manifest gerado, sem lista paralela

**Decisão**: a geração publica, para cada tópico, um resumo ordenado de suas seções (identificador, título e âncora), derivado do mesmo conteúdo já convertido. O app monta o sumário **somente** a partir do pacote gerado; nenhuma lista de capítulos ou seções é escrita à mão no código do app.

**Por quê**: atende RF12 (índice acompanha a estrutura real) e NFR05 (manutenibilidade) sem abrir 35 arquivos para desenhar um sumário e sem duplicar a estrutura oficial. A geração continua falhando se um capítulo ficar fora de grupo ou se uma âncora não resolver.

### D-03 — Navegação sequencial substitui o capítulo atual e preserva a origem

**Decisão**: anterior/próximo **trocam o capítulo em exibição** (mesma posição na pilha, com o mesmo `from`), em vez de empilhar um capítulo após o outro. A seta superior passa a ser rotulada pelo que realmente faz: voltar à tela anterior (origem da ajuda, central ou tela do app).

**Por quê**: «voltar» deve significar «sair da ajuda» em qualquer ponto da leitura; empilhar capítulos fazia a seta percorrer o histórico de capítulos e perder a tela de origem (L-09). O comportamento também evita pilha crescente em leituras longas.

### D-04 — «Início do manual» é a página inicial da central

**Decisão**: o controle «Início» leva à primeira página do Manual Completo — a central de ajuda com índice, pesquisa, FAQ e retomada. É acessível em **um toque** de qualquer capítulo ou seção, por controle fixo. «Início» **substitui o capítulo na pilha**: a seta de voltar da página inicial leva à tela de origem que abriu a ajuda (ou à central, quando a ajuda foi aberta por ela), preservando o estado.

**Por quê**: é a página inicial real do manual no app, e não o capítulo 1; voltar ao capítulo 1 confundiria «início» com «primeiro capítulo». A central já é o ponto de entrada documentado em Ajustes.

### D-05 — Retomada explícita da última posição, na preferência local existente

**Decisão**: a central passa a oferecer uma ação principal de **continuar a última leitura** no capítulo **e na seção** em que o usuário parou. A gravação reutiliza o DataStore local da ajuda, sem banco, sem backup e sem sincronização. A lista «Continuar de onde parei» (até 5 capítulos) continua existindo.

**Por quê**: atende RF10 com o menor impacto possível (Art. I e II.5). Retomar automaticamente ao abrir a ajuda surpreenderia quem quer consultar outro assunto; a ação explícita mantém o controle com o usuário.

### D-06 — Progresso significa posição no manual, não capítulos já visitados

**Decisão**: o progresso exibido é a **posição relativa** do capítulo atual na ordem editorial (por exemplo, «Capítulo 12 de 35 · 34%»), acompanhada da seção atual. Não há contagem de capítulos lidos, meta, selo ou gamificação.

**Por quê**: é o que responde «onde estou e quanto falta» sem criar estado paralelo de leitura nem incentivar leitura artificial. A posição usa a mesma ordem do manifest que alimenta anterior/próximo. O percentual é calculado como **(posição do capítulo ÷ total de capítulos) × 100, arredondado**: o primeiro capítulo nunca aparece como 0% e o último mostra 100%.

### D-07 — Ajuda contextual é preservada e integrada, não recriada

**Decisão**: o mapa tela → capítulo continua vindo exclusivamente dos metadados `tela`/`cobre` já existentes, resolvido por `HelpResolver`. A nova navegação apenas **acrescenta** caminhos a partir do capítulo (sumário, início, anterior/próximo, posição) e passa a **consumir** o `from` já gravado. Nenhum botão de ajuda, associação ou conteúdo é removido ou substituído.

**Por quê**: as associações atuais são verificadas por teste de cobertura e são a garantia de que cada tela abre o capítulo correto; criar um segundo mecanismo de direcionamento violaria II.5 e o requisito adicional da spec.

### D-08 — Controles de leitura na barra inferior, Sumário no topo

**Decisão**: «Início», «Anterior» e «Próximo» ocupam uma **barra fixa na parte inferior** da leitura; «Sumário» e pesquisa ficam nas ações do topo. A barra reserva espaço próprio e não sobrepõe o conteúdo; em janela expandida, acompanha a coluna de leitura.

**Por quê**: os controles de leitura ficam ao alcance do polegar em celulares, o título do capítulo permanece legível no topo e a navegação estrutural (sumário) fica separada da navegação sequencial. Uma barra superior com voltar, título, sumário, pesquisa, início, anterior e próximo comprimiria o título em 360 dp.

---

## Clarifications

### Session 2026-12-03

- Q: Ao tocar em «Início» no meio de um capítulo, o que a seta de voltar da página inicial do manual deve fazer? → A: «Início» substitui o capítulo na pilha; a seta volta à tela de origem (ou à central, quando a ajuda foi aberta por ela), preservando o estado.
- Q: Quando o usuário aciona «Limpar histórico» na central, a última posição de leitura usada por «Continuar leitura» também deve ser apagada? → A: Sim; a mesma ação de limpeza apaga a lista de até 5 capítulos e a última posição de retomada.
- Q: Onde devem ficar os controles fixos de «Início», «Anterior» e «Próximo» durante a leitura? → A: Em barra fixa na parte inferior; «Sumário» e pesquisa ficam nas ações do topo.
- Q: Como o percentual de progresso deve ser calculado em relação ao capítulo atual? → A: (posição do capítulo ÷ total de capítulos) × 100, arredondado; o primeiro capítulo nunca aparece como 0% e o último mostra 100%.
- Q: Em tablet e computador, o sumário deve ficar sempre visível ao lado do capítulo ou abrir somente quando solicitado? → A: No leitor de capítulo, abre ao lado sob demanda e pode ser fechado; não fica permanente nem sobrepõe o conteúdo. A central mantém a lista-detalhe existente.

---

## 3. User Scenarios & Testing

### User Story 1 — Encontrar qualquer capítulo ou seção pelo sumário (Priority: P1)

O usuário está no capítulo «Duplicados» e quer conferir «Regras e validações» de «Negociação», que não é o próximo capítulo. Toca no sumário no topo, expande o grupo «Código de barras e duplicados», vê os capítulos e suas seções, e toca em «Negociação → Regras e validações». O capítulo abre já no ponto certo, com a seção destacada. Em qualquer outro capítulo, o mesmo sumário está a um toque.

**Why this priority**: é o núcleo do pedido — eliminar a dependência da navegação sequencial e permitir acesso direto a qualquer conteúdo, sobretudo no celular.

**Independent Test**: abrir o manual, percorrer o sumário de todos os grupos, conferir capítulos e seções, abrir um capítulo pelo título e outro por uma seção intermediária, e verificar que cada destino corresponde ao conteúdo selecionado.

**Acceptance Scenarios**:

1. **Given** um capítulo aberto, **When** o usuário aciona o sumário, **Then** vê todos os grupos editoriais, todos os capítulos não históricos e as seções de cada capítulo, na ordem do manual.
2. **Given** o sumário aberto, **When** o usuário expande e recolhe um grupo ou capítulo, **Then** as seções aparecem e somem sem perder a posição de rolagem do sumário.
3. **Given** um capítulo listado, **When** o usuário o seleciona, **Then** o capítulo abre no início, com título e número visíveis.
4. **Given** uma seção listada, **When** o usuário a seleciona, **Then** o capítulo abre diretamente no ponto da seção, sem exigir percorrer os conteúdos anteriores.
5. **Given** o sumário aberto, **When** o usuário observa o capítulo atual, **Then** o capítulo e a seção atual aparecem visualmente destacados e expandidos.
6. **Given** que o manual recebeu um capítulo ou seção novo e o pacote foi regerado, **When** o usuário abre o sumário, **Then** a nova entrada aparece no grupo e na posição corretos, sem alteração no código do app.

---

### User Story 2 — Consultar a ajuda da tela e voltar exatamente para ela (Priority: P1)

O usuário está preenchendo o cadastro de uma variante, toca no «?» do topo e lê o capítulo correspondente. No meio da leitura, abre o sumário, salta para «Adicionar exemplar», volta para o capítulo original pelo anterior, e então fecha a ajuda. Chega à tela de cadastro com tudo o que havia digitado, na mesma posição.

**Why this priority**: a ajuda contextual já existe e é o caminho mais usado; a nova navegação não pode quebrá-la nem transformar o retorno em um labirinto. É requisito explícito da spec.

**Independent Test**: percorrer as telas com ajuda contextual, abrir o capítulo por cada botão, navegar pelo sumário e pelos controles sequenciais e, ao fechar, conferir a tela de origem e seu estado. Comparar as associações tela → capítulo com as do manifest anterior.

**Acceptance Scenarios**:

1. **Given** qualquer tela com ajuda contextual, **When** o usuário aciona o botão de ajuda, **Then** abre o mesmo capítulo que abria antes desta feature.
2. **Given** o capítulo aberto pela ajuda contextual, **When** o usuário abre o sumário, **Then** consegue ver o índice geral, navegar para qualquer outro capítulo ou seção, voltar ao início e usar anterior/próximo sem sair da ajuda.
3. **Given** o capítulo aberto pela ajuda contextual, **When** o usuário fecha a ajuda pela seta superior, **Then** volta à tela de origem com os dados, a rolagem e o estado preservados.
4. **Given** o capítulo aberto pela ajuda contextual, **When** o usuário navega para outro capítulo pelo sumário ou por próximo e depois fecha a ajuda, **Then** ainda volta à tela de origem — e não ao capítulo anterior.
5. **Given** a ajuda aberta pela central (Ajustes → Ajuda e Manual), **When** o usuário fecha o capítulo, **Then** volta à central, e não direto a Ajustes.

---

### User Story 3 — Avançar, retroceder, voltar ao início e saber onde está (Priority: P2)

O usuário lê o manual em sequência no celular. Usa controles fixos para avançar e retroceder capítulos sem rolar até o fim, vê «Capítulo 12 de 35 · 34%» e a seção atual, e pode voltar à página inicial do manual a qualquer momento com um toque.

**Why this priority**: preserva e melhora o hábito de leitura sequencial que já existe, e resolve a falta de posição e de retorno imediato. Depende do sumário (US1) apenas para o destino do «Início».

**Independent Test**: abrir o primeiro capítulo, avançar dois capítulos pelos controles fixos, retroceder um, voltar ao início e conferir a posição, o progresso e a seção exibidos em cada passo; repetir no último e no primeiro capítulo.

**Acceptance Scenarios**:

1. **Given** um capítulo com próximo, **When** o usuário aciona «Próximo», **Then** o próximo capítulo da ordem editorial abre no início, com o sumário e os controles disponíveis.
2. **Given** um capítulo com anterior, **When** o usuário aciona «Anterior», **Then** o capítulo anterior abre no início.
3. **Given** o primeiro capítulo, **When** o usuário observa o controle «Anterior», **Then** ele está identificado como indisponível e não navega para lugar nenhum.
4. **Given** o último capítulo, **When** o usuário observa o controle «Próximo», **Then** ele está identificado como indisponível e não cria destino vazio.
5. **Given** qualquer capítulo ou seção, **When** o usuário aciona «Início», **Then** chega à página inicial do manual em um toque.
6. **Given** um capítulo aberto, **When** o usuário observa a barra de posição, **Then** vê o grupo, o número e o título do capítulo, o total de capítulos e o percentual correspondente.
7. **Given** que o usuário rola pelas seções do capítulo, **When** uma nova seção entra na leitura, **Then** a identificação da seção atual é atualizada.

---

### User Story 4 — Retomar a leitura no ponto em que parou (Priority: P3)

O usuário fecha o aplicativo no meio de «Regras e validações» do capítulo «Detalhe do exemplar». Dias depois, abre Ajustes → Ajuda e Manual e toca em «Continuar leitura»; o capítulo abre na mesma seção, com a posição e o progresso correspondentes.

**Why this priority**: fecha o ciclo de leitura e evita reencontrar o ponto manualmente. Depende de a posição e a seção já estarem implementadas (US1/US3), por isso vem depois.

**Independent Test**: abrir um capítulo, rolar até uma seção intermediária, sair da ajuda, encerrar o processo do aplicativo, reabrir a central e conferir a retomada no capítulo e na seção; simular posição inválida e conferir a queda segura.

**Acceptance Scenarios**:

1. **Given** um capítulo aberto em uma seção, **When** o usuário sai da ajuda e a reabre depois, **Then** a central oferece continuar a leitura naquele capítulo e seção.
2. **Given** a ação de continuar acionada, **When** o capítulo abre, **Then** a seção salva está visível e a identificação de posição corresponde a ela.
3. **Given** que o processo do aplicativo foi encerrado, **When** o usuário reabre a ajuda, **Then** a última posição continua disponível.
4. **Given** uma posição salva de um capítulo ou seção que não existe mais no manual, **When** o usuário tenta continuar, **Then** a ajuda abre em um destino seguro (início do capítulo ou página inicial), sem erro técnico nem tela vazia.
5. **Given** o histórico anterior de até 5 capítulos, **When** a central é aberta, **Then** ele continua disponível e ordenado do mais recente, junto da nova ação de continuar.

---

### User Story 5 — Navegar bem em qualquer tela, tema e tamanho de fonte (Priority: P2)

O usuário consulta o manual no celular em retrato, no tablet em paisagem e no computador, com fonte do sistema em 200% e tema escuro. O sumário, a barra de posição e os controles continuam alcançáveis, legíveis e sem cobrir o texto.

**Why this priority**: a nova navegação acrescenta elementos fixos; se eles cobrirem conteúdo ou sumirem em telas menores, o recurso piora a leitura em vez de melhorá-la. É exigência constitucional.

**Independent Test**: percorrer sumário e capítulo nas classes compacta, média e expandida, retrato e paisagem, temas claro e escuro e fonte 100%/200%, conferindo alcance dos controles, ausência de sobreposição e leitura com TalkBack/D-pad.

**Acceptance Scenarios**:

1. **Given** janela compacta, **When** o capítulo é aberto, **Then** o sumário abre como painel sobre a leitura, fecha de volta ao mesmo ponto e todos os controles têm no mínimo 48 dp.
2. **Given** janela média ou expandida, **When** o sumário é aberto, **Then** ele aparece ao lado do conteúdo, sem esconder o capítulo nem esticar a linha de leitura.
3. **Given** qualquer classe de janela, **When** o usuário rola até o fim do capítulo, **Then** nenhum texto, figura ou controle fica encoberto pela barra de posição ou pelos controles fixos.
4. **Given** tema escuro ou fonte em 200%, **When** o usuário usa o sumário e os controles, **Then** rótulos, destaque do item atual e barra de progresso continuam legíveis e sem corte.
5. **Given** TalkBack ou D-pad, **When** o usuário percorre o sumário e os controles, **Then** cada item anuncia título, nível hierárquico, estado expandido/recolhido e posição atual, e a ordem de foco é coerente.

---

### Edge Cases

- Manual com um único capítulo: anterior e próximo ficam indisponíveis; o sumário e o início continuam funcionando.
- Capítulo sem seções: aparece no sumário sem ramo expansível e abre normalmente.
- Seção com título repetido em capítulos diferentes: cada uma aponta para o próprio capítulo e âncora; não há colisão de destino.
- Âncora de seção inexistente ou alterada após regeração: o capítulo abre no início, sem erro; a verificação de geração acusa a referência quebrada.
- Posição salva de capítulo removido, histórico ou renomeado: retomada cai em destino seguro; nenhuma tela vazia.
- Posição salva de seção removida, mas capítulo existente: abre no início do capítulo.
- Sumário aberto e rotação/redimensionamento: painel, grupo expandido, foco e capítulo de origem são preservados.
- Troca de capítulo com o sumário aberto: o painel fecha ao navegar, e a seleção atual passa a refletir o novo capítulo.
- Navegação sequencial no primeiro/último capítulo: controles desabilitados, sem navegação para destino inexistente.
- Ajuda contextual acionada em tela cujo capítulo é coberto por capítulo-mãe: continua abrindo o capítulo-mãe, e o sumário/controles funcionam igualmente.
- Ajuda contextual em tela sem relação com o manual: nenhum botão de ajuda; nenhuma mudança de comportamento.
- Toque duplo em um item do sumário ou em próximo/anterior: não empilha telas nem duplica a gravação da posição.
- Processo encerrado durante a leitura: capítulo e seção continuam retomáveis; estados de interface do sumário não precisam sobreviver.
- Pacote de ajuda ausente ou inválido: a central mantém a mensagem de erro em pt-BR com código de correlação; nenhuma navegação nova quebra a tela.
- Busca abre um capítulo em um bloco: soma-se ao sumário e aos controles, sem perder o ponto encontrado.
- Fonte 200% em janela compacta: títulos longos e o rótulo de posição quebram em mais de uma linha sem truncar informação essencial.

---

## 4. Requirements

> Numeração a partir de FR-2001 para não colidir com as especificações 001–012.

### Índice e estrutura

- **FR-2001**: O Manual Completo MUST oferecer um **índice geral** com todos os grupos editoriais e todos os capítulos não históricos, na ordem do manual, sem entradas vazias.
- **FR-2002**: O índice MUST apresentar a hierarquia **grupo → capítulo → seção**, com expandir/recolher em cada nível, refletindo a estrutura real do manual. Subseções só aparecem se existirem na fonte.
- **FR-2003**: Selecionar um capítulo no índice MUST abrir o capítulo no início; selecionar uma seção MUST abrir o capítulo no ponto correspondente, sem percorrer o conteúdo anterior.
- **FR-2004**: O índice MUST estar acessível a partir de **qualquer** capítulo ou seção, por ação fixa e visível, sem exigir rolar até o topo nem voltar à central.
- **FR-2005**: O índice MUST destacar visualmente o capítulo atual e a seção atual, mantendo o capítulo atual expandido ao abrir.
- **FR-2006**: O índice MUST ser derivado do pacote gerado a partir da fonte oficial, sem lista de capítulos ou seções escrita à mão no aplicativo e sem segunda estrutura independente; inclusão, remoção ou reorganização na fonte MUST aparecer no índice após a regeração, sem alteração de código do app.
- **FR-2007**: O índice MUST manter a posição de rolagem e os grupos expandidos durante a exploração, e MUST fechar ao selecionar um destino, deixando a leitura no ponto escolhido.
- **FR-2008**: O índice MUST NOT exibir capítulos históricos, entradas sem destino ou seções cujo título esteja vazio.

### Navegação dentro do manual

- **FR-2009**: Os controles de **capítulo anterior** e **próximo capítulo** MUST existir em posição fixa na **barra inferior da leitura**, junto do controle «Início», funcionando sem exigir rolar até o início ou o fim do capítulo.
- **FR-2010**: A navegação sequencial MUST respeitar a ordem editorial do manual e MUST desabilitar, com identificação clara, o controle que não tem destino (anterior no primeiro capítulo, próximo no último).
- **FR-2011**: MUST existir uma ação de **retorno imediato ao início do manual**, disponível em um toque de qualquer capítulo ou seção. Acioná-la MUST substituir o capítulo em leitura na pilha, de modo que a seta de voltar da página inicial leve à tela de origem (ou à central, quando a ajuda foi aberta por ela).
- **FR-2012**: A troca de capítulo por anterior, próximo, índice ou início MUST NOT duplicar a gravação da posição nem empilhar capítulos indefinidamente.
- **FR-2013**: A leitura MUST exibir claramente a **posição atual**: grupo, número e título do capítulo, total de capítulos, percentual calculado como **(posição do capítulo ÷ total de capítulos) × 100, arredondado**, e a seção atual enquanto o usuário rola.
- **FR-2014**: MUST existir um **indicador visual de progresso** coerente com a posição exibida, que não cubra conteúdo e acompanhe a troca de capítulo.
- **FR-2015**: O comportamento de «voltar» MUST corresponder ao seu rótulo: retornar à tela anterior da pilha (origem da ajuda, central ou tela do app), e não percorrer capítulos já visitados.
- **FR-2016**: A navegação por busca MUST continuar abrindo o capítulo no bloco encontrado e MUST coexistir com o sumário, a posição e os controles, sem perder o ponto de abertura.

### Ajuda contextual e retorno à origem

- **FR-2017**: A feature MUST preservar integralmente o funcionamento da ajuda contextual existente: cada botão de ajuda MUST continuar abrindo o capítulo correspondente à tela de origem, pela mesma associação `tela`/`cobre` do manual.
- **FR-2018**: A feature MUST NOT remover, desativar, substituir, reordenar ou alterar o destino de botões de ajuda contextual existentes, nem criar uma segunda associação tela → capítulo.
- **FR-2019**: Quando o manual for aberto por ajuda contextual, o capítulo MUST oferecer, além do conteúdo daquela tela, acesso ao índice geral, navegação para qualquer outro capítulo ou seção, retorno ao início e controles de anterior/próximo.
- **FR-2020**: O aplicativo MUST identificar a tela de origem no momento em que a ajuda é acionada e MUST oferecer o retorno a ela preservando o estado da tela (dados digitados, rolagem e filtros), ainda que o usuário tenha navegado por outros capítulos antes de fechar a ajuda.
- **FR-2021**: O retorno à tela de origem MUST usar o registro de origem já existente na navegação da ajuda; nenhuma tela, rota ou parâmetro novo de negócio MUST ser criado para isso.
- **FR-2022**: A ajuda aberta pela central MUST voltar à central ao fechar o capítulo; a ajuda aberta por tela MUST voltar à tela de origem. Os dois caminhos MUST ser distinguíveis pelo contexto de abertura, sem heurística por nome de tela.
- **FR-2023**: Se a tela de origem não estiver mais disponível (por exemplo, após recriação anormal do processo), o fechamento da ajuda MUST levar a um destino seguro — a página inicial do manual — sem erro nem tela vazia.
- **FR-2024**: Nenhuma associação entre tela e conteúdo do manual pode ser perdida: a cobertura de destinos existente MUST permanecer a mesma depois da feature, e a verificação de cobertura MUST continuar falhando para destino novo sem capítulo.

### Última posição e progresso

- **FR-2025**: O sistema MUST memorizar a **última posição de leitura** — capítulo e seção — em **qualquer layout de leitura (empilhado ou lista-detalhe)**, em preferência local, respeitando o mecanismo de persistência já usado pela ajuda e sem integrar o banco da coleção, o backup ou a sincronização.
- **FR-2026**: A central MUST oferecer uma ação explícita para **continuar a última leitura**, abrindo o capítulo e a seção salvos; a retomada MUST NOT ocorrer automaticamente ao abrir a ajuda.
- **FR-2027**: A última posição MUST sobreviver ao encerramento do processo e à recriação da atividade.
- **FR-2028**: Posição salva inválida (capítulo ou seção inexistente, pacote regerado ou dado ilegível) MUST ser tratada com queda segura para o início do capítulo ou para a página inicial, sem erro técnico e sem impedir o uso da ajuda.
- **FR-2029**: A lista existente «Continuar de onde parei» MUST continuar disponível, com até 5 capítulos em ordem do mais recente, limpeza com confirmação e gravação a cada capítulo aberto; a última posição MUST aparecer como primeiro item da mesma seção («Continuar leitura»), sem repetir esse capítulo na lista, e a mesma ação de limpeza MUST apagar a lista e a posição.
- **FR-2030**: A gravação da posição MUST ocorrer quando o capítulo ou a seção visível muda, sem exigir ação de salvar do usuário, e MUST NOT gravar em excesso a cada quadro de rolagem.

### Responsividade, interface e acessibilidade

- **FR-2031**: Todos os mecanismos de navegação MUST funcionar em janela compacta, média e expandida, retrato e paisagem, incluindo dobras e janelas redimensionáveis.
- **FR-2032**: **No leitor de capítulo**, em janela compacta, o sumário MUST abrir como painel sobre a leitura; em janela média/expandida, MUST abrir ao lado do conteúdo somente quando solicitado, podendo ser fechado para devolver a largura de leitura. O sumário do leitor MUST NOT ficar permanentemente aberto nem cobrir o capítulo atual em janela média/expandida. A central (página inicial) mantém a lista-detalhe existente em média/expandida, com o índice sempre visível, por ser a superfície de navegação da central, e não o painel do leitor.
- **FR-2033**: Os controles de posição e navegação MUST permanecer em posições previsíveis e MUST NOT encobertar texto, figuras ou tabelas; o conteúdo MUST reservar o espaço dos controles fixos.
- **FR-2034**: A interface nova MUST preservar a identidade visual do Diecast Collector, usar os componentes e a tipografia existentes e respeitar os temas claro e escuro.
- **FR-2035**: Todo controle novo MUST ter rótulo em pt-BR, alvo de toque de no mínimo 48 dp, descrição semântica que identifique sua função e estado (incluindo desabilitado, expandido/recolhido e item atual), e MUST funcionar com TalkBack e D-pad.
- **FR-2036**: A navegação MUST funcionar com a fonte do sistema em 200%, sem truncar informação essencial nem criar rolagem horizontal não intencional.

### Preservação, compatibilidade e restrições

- **FR-2037**: O conteúdo do Manual Completo MUST permanecer inalterado: textos, capítulos, seções, sequência editorial, figuras, legendas, links internos e referências MUST ser os mesmos antes e depois da feature.
- **FR-2038**: A feature MUST NOT alterar telas, rotas, ações, abas, comportamento de negócio, esquema de banco, migração, backup, importação, relatórios, permissões, `applicationId` ou nome do aplicativo.
- **FR-2039**: A feature MUST NOT introduzir dependência externa, serviço remoto, permissão nova ou biblioteca de navegação/editoração desnecessária; MUST reutilizar o pacote, os componentes e a persistência existentes.
- **FR-2040**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado.

### Requisitos não funcionais

- **NFR-2001**: Abrir o sumário MUST exibir a estrutura em até **300 ms**; trocar de capítulo ou saltar para uma seção MUST exibir o conteúdo em até **300 ms**, sem congelamento perceptível.
- **NFR-2002**: O sumário completo (grupos, capítulos e seções) MUST ser montado sem leitura de um arquivo por capítulo e sem bloquear a interface; o custo de memória MUST ser proporcional ao índice, não ao manual inteiro.
- **NFR-2003**: A gravação da última posição MUST ser durável entre processos e limitada em frequência, sem degradar a fluidez da rolagem.
- **NFR-2004**: O destino de todo item do sumário MUST corresponder ao conteúdo exibido, inclusive após regeração do manual; 0 links quebrados e 0 seções sem destino.
- **NFR-2005**: A feature MUST funcionar integralmente offline, sem telemetria e sem recurso remoto.
- **NFR-2006**: A navegação nova MUST ser verificável por testes automatizados de unidade e de interface para os fluxos de sumário, anterior/próximo, início, posição, retomada, ajuda contextual e retorno à origem.

---

## 5. Key Entities

- **Entrada de sumário**: grupo, capítulo ou seção exibido no índice, com título, nível hierárquico, identificador e âncora de destino.
- **Posição de leitura**: capítulo atual, seção atual, índice do capítulo na ordem editorial e percentual correspondente; estado derivado do pacote, não persistido além do necessário.
- **Última posição salva**: capítulo e seção a retomar, gravados em preferência local, com data de atualização e validação contra o pacote vigente.
- **Origem da ajuda**: tela do aplicativo que acionou o botão de ajuda, preservada na navegação para o retorno com estado.
- **Associação tela → capítulo**: relação existente, derivada dos metadados `tela`/`cobre` da fonte; esta feature apenas a consome e a verifica.

---

## 6. Window Classes *(obrigatório pela Art. VII.2)*

| Classe de janela | Comportamento da navegação do manual |
|---|---|
| **Compacta (< 600 dp)** | Sumário em painel modal sobre o capítulo, fechando de volta ao ponto de leitura; posição e progresso em faixa compacta sob o topo; anterior/próximo/início em barra fixa inferior com alvos de 48 dp; sem rolagem horizontal. |
| **Média (600–839 dp)** | Sumário em painel lateral aberto sob demanda ao lado do capítulo, fechável para devolver a largura de leitura; posição e controles fixos na barra inferior; largura de leitura limitada. |
| **Expandida (≥ 840 dp)** | Sumário lateral mais largo, aberto sob demanda e fechável; capítulo com largura máxima de leitura; controles e progresso alinhados à coluna de conteúdo, sem esticar pela tela inteira. |
| **Paisagem / altura compacta** | Sumário e capítulo roláveis de forma independente; barra de posição e controles sempre alcançáveis; nada sob insets ou sob a dobra. |
| **Fonte 200% e tema escuro** | Títulos de grupo, capítulo e seção quebram em mais de uma linha; posição, progresso e estados desabilitado/expandido legíveis; nenhum controle cortado. |
| **Dobra / duas janelas** | Sumário e conteúdo respeitam a dobradiça; nenhuma ação obrigatória fica sob o separador. |

A lista-detalhe da central (página inicial) mantém o índice visível em média/expandida; as linhas «Média» e «Expandida» descrevem o leitor de capítulo.

---

## 7. Success Criteria

- **SC-2001**: **100%** dos capítulos não históricos e **100%** das seções existentes aparecem no sumário e são alcançáveis em **no máximo 2 toques** a partir de qualquer capítulo (ação de sumário + item).
- **SC-2002**: O usuário consegue abrir o sumário a partir de **qualquer** capítulo ou seção em **1 toque**, sem rolar até o topo.
- **SC-2003**: O usuário consegue voltar à página inicial do manual a partir de **qualquer** capítulo ou seção em **1 toque**.
- **SC-2004**: Anterior e próximo funcionam em **100%** dos capítulos, com **0** destinos vazios e **0** capítulos pulados ou repetidos; os controles ficam sempre visíveis, sem rolar até o fim.
- **SC-2005**: Em **100%** dos capítulos, a posição exibida (grupo, número, total, percentual e seção) corresponde ao ponto realmente lido.
- **SC-2006**: **100%** dos botões de ajuda contextual continuam abrindo o mesmo capítulo de antes, e a verificação de cobertura continua com **0** destinos sem capítulo ou com associação ambígua.
- **SC-2007**: Após navegar por qualquer sequência de capítulos a partir da ajuda contextual — inclusive passando pelo sumário, por anterior/próximo ou por «Início» —, fechar a ajuda devolve a tela de origem com os dados preservados em **100%** dos casos.
- **SC-2008**: A última posição (capítulo + seção) é recuperada após encerramento do processo em **100%** dos casos, e uma posição inválida cai em destino seguro em **100%** dos casos.
- **SC-2009**: O conteúdo é comprovadamente preservado: o hash da fonte do manual é idêntico antes e depois da feature, e **0** capítulos, seções ou figuras desaparecem do pacote.
- **SC-2010**: A navegação funciona nas classes compacta, média e expandida, retrato e paisagem, temas claro/escuro e fonte 100%/200%, com **0** sobreposições, cortes ou rolagem horizontal não intencional.
- **SC-2011**: A abertura do sumário e a troca de capítulo/seção são medidas e registradas, atendendo às metas de NFR-2001.
- **SC-2012**: Nenhuma regressão: suíte existente verde, nenhum teste removido ou afrouxado, e `git diff` sem alteração de esquema, migração, permissão, `applicationId`, nome do produto ou telas de negócio.

---

## 8. Assumptions

- **Terminologia**: «sumário» e «índice geral» designam a mesma estrutura hierárquica do manual; «central» designa a página inicial com pesquisa, FAQ e retomada; «início» é essa página, não o capítulo 1.
- **Central em duas colunas**: a central existente mantém a lista-detalhe em média/expandida (índice à esquerda, capítulo à direita); a regra de sumário sob demanda vale para o leitor de capítulo.
- **Fonte e geração**: o manual continua sendo Markdown com blocos HTML; a geração no build continua sendo a única origem do conteúdo e agora também publica o resumo de seções de cada tópico.
- **Grupos**: os grupos editoriais continuam definidos na geração, e a geração continua falhando se um capítulo não pertencer a nenhum grupo. Uma eventual reorganização de grupos é feita na fonte/geração, não no app.
- **Hierarquia disponível**: o manual atual não tem subseções `####`; a interface já suporta o nível de seção e só exibirá níveis adicionais se a fonte os tiver.
- **«Início»**: significa a página inicial da central de ajuda, não o capítulo 1.
- **Progresso**: é a posição relativa na ordem editorial (por exemplo, capítulo 12 de 35 · 34%), não uma contagem de capítulos concluídos nem um estado gamificado.
- **Retomada**: é uma ação explícita da central; abrir a ajuda nunca desvia automaticamente para a última leitura.
- **Persistência**: a última posição usa o DataStore local já existente para a ajuda e fica fora do backup, como o histórico atual.
- **Origem**: a navegação do app preserva o estado da tela de origem; a feature apenas mantém o registro de origem vivo até o fechamento da ajuda.
- **Responsividade**: as classes de janela e o padrão de componentes do app não mudam; «computador» usa a mesma interface expandida.
- **Escopo**: não há pesquisa global do app, reescrita do manual, novo sistema de documentação, alteração de telas de negócio ou de cadastro de miniaturas.

---

## 9. Riscos e possíveis regressões

| Risco | Impacto | Mitigação |
|---|---|---|
| Sumário com estrutura duplicada | Divergência entre índice e manual | Seções e capítulos publicados pelo gerador a partir da fonte; a geração falha para capítulo sem grupo ou âncora quebrada (FR-2006, NFR-2004) |
| Navegação sequencial empilhando capítulos | «Voltar» deixa de retornar à tela de origem | Troca do capítulo atual preservando `from`; teste do retorno após navegar por sumário e próximo (D-03, FR-2015, FR-2020) |
| Índice/Painel escondendo conteúdo em telas pequenas | Texto encoberto e leitura pior | Painel modal em compacta e lateral em média/expandida; conteúdo reserva espaço dos controles (FR-2032, FR-2033) |
| Controles fixos em fonte 200% | Sobreposição e alvos inalcançáveis | Faixa compacta, quebra de rótulos e teste de 200%/TalkBack (FR-2035, FR-2036) |
| Posição salva obsoleta | Retomada em tela vazia ou erro | Validação contra o pacote e queda segura (FR-2028) |
| Alteração involuntária da ajuda contextual | Botões abrindo o capítulo errado ou sumindo | Mesmo `HelpResolver`, mesmos metadados e verificação de cobertura comparada ao baseline (FR-2017, FR-2024, SC-2006) |
| Conteúdo alterado durante a implementação | Perda de texto ou figura | Hash da fonte e inventário do pacote comparados antes/depois (SC-2009) |
| Gravação excessiva da posição | Rolagem travada e desgaste do armazenamento | Gravação por mudança de seção/capítulo, limitada em frequência (FR-2030, NFR-2003) |

---

## 10. Plano de testes (resumo; detalhamento em `/speckit-tasks`)

| Nível | O que cobre |
|---|---|
| Geração e integridade | Manifest contém todos os grupos, capítulos e seções; nenhuma seção órfã; hash da fonte inalterado; capítulo histórico continua fora; âncoras resolvem; índice gerado bate com o pacote (FR-2006, FR-2008, SC-2001, SC-2009) |
| Sumário | Hierarquia, expandir/recolher, destaque do capítulo/seção atual, salto para capítulo e para seção, preservação da rolagem do painel, fechamento no destino, atualização após regeração (FR-2001–FR-2008, SC-2001, SC-2002) |
| Navegação sequencial e posição | Anterior/próximo em todos os capítulos, limites primeiro/último, controles fixos, início em um toque, posição e progresso corretos, seção atual ao rolar (FR-2009–FR-2016, SC-2003–SC-2005) |
| Ajuda contextual | Cada botão abre o mesmo capítulo do baseline; sumário e controles disponíveis a partir da ajuda; retorno à origem após navegar por sumário/próximo; retorno à central quando aberta por ela; cobertura sem regressão (FR-2017–FR-2024, SC-2006, SC-2007) |
| Última posição | Gravação de capítulo + seção, persistência após encerrar processo, ação de continuar, posição inválida, convivência com o histórico de 5 itens (FR-2025–FR-2030, SC-2008) |
| Responsividade e acessibilidade | Compacta/média/expandida, retrato/paisagem, dobra, temas claro/escuro, fonte 100%/200%, TalkBack/D-pad, 48 dp, sem sobreposição ou rolagem horizontal (FR-2031–FR-2036, SC-2010) |
| Preservação e regressão | Conteúdo, telas, rotas, abas, banco, backup, permissões e `applicationId` inalterados; suíte existente verde (FR-2037–FR-2040, SC-2012) |
| Desempenho | Tempo de abertura do sumário e de troca de capítulo/seção medidos e registrados (NFR-2001, SC-2011) |

---

## 11. Matriz de rastreabilidade

| Requisito | Princípio | Verificação |
|---|---|---|
| FR-2001–FR-2008 | Art. II.5, VII.5, VII.9 | Testes de geração e de interface do sumário; comparação com o manifest |
| FR-2009–FR-2016 | Art. IV.5, IV.7, VII.5 | Testes de navegação sequencial, posição, progresso e acessibilidade |
| FR-2017–FR-2024 | Art. I, II.5, IV.7, G5 | Teste de cobertura tela → capítulo e fluxo de retorno à origem |
| FR-2025–FR-2030 | Art. I, IV.7 | Testes de persistência, processo encerrado e posição inválida |
| FR-2031–FR-2036 | Art. VII.2, VII.5, VII.9, VII.10 | Testes instrumentados nas classes de janela, temas e fonte 200% |
| FR-2037–FR-2040 | Art. I, V.4, VI.10, VII.14 | Hash da fonte, `git diff`, suíte de regressão |
| NFR-2001–NFR-2006 | Art. V.8, V.9 | Medições reproduzíveis e testes automatizados registrados |

---

## 12. Fora do escopo

- Reescrever o conteúdo do manual, alterar procedimentos documentados ou criar um segundo sistema de documentação.
- Modificar telas de negócio, cadastro, catálogo, duplicados, financeiro ou qualquer funcionalidade alheia à leitura do manual.
- Pesquisa global do aplicativo, busca fora do manual ou alteração da busca atual.
- Sexta aba, nova tela de primeiro nível ou mudança na navegação principal do app.
- Sincronização, backup ou exportação da posição/histórico de leitura.
- Gamificação, metas de leitura, contagem de capítulos concluídos ou recomendações.
- Novas dependências, bibliotecas de sumário/editoração ou serviços remotos.

---

## 13. Critérios de conclusão

- Sumário hierárquico completo (grupo → capítulo → seção), aberto em um toque de qualquer ponto da leitura, com destaque do item atual e salto direto para capítulo ou seção.
- Controles fixos de anterior, próximo e início funcionando em todos os capítulos, com limites corretos e sem empilhar capítulos.
- Posição atual (grupo, número, total, percentual e seção) e indicador de progresso consistentes e legíveis.
- Última posição (capítulo + seção) recuperável após encerrar o processo, com queda segura para posição inválida.
- Ajuda contextual preservada: todos os botões abrem o mesmo capítulo de antes, o índice e os controles funcionam a partir dela e o retorno à tela de origem preserva o estado, mesmo após navegar por outros capítulos.
- Conteúdo, estrutura editorial, figuras, links e associações tela ↔ capítulo inalterados; pacote gerado e verificação de cobertura sem regressão.
- Classes compacta, média e expandida, retrato/paisagem, temas claro/escuro, fonte 200%, TalkBack e D-pad verificados, sem corte, sobreposição ou ação inalcançável.
- Testes automatizados verdes, sem remover, ignorar ou afrouxar testes existentes; tempos de abertura e troca medidos e registrados; `git diff` sem alteração de esquema, permissão, `applicationId` ou nome do produto.
