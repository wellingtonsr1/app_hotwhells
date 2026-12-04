# Research — Navegação inteligente do Manual Completo (013)

**Data**: 2026-12-03 · **Fase 0** do `/speckit-plan`

Cada decisão abaixo resolve um ponto que a especificação deixou aberto na checklist: formato do
sumário no pacote, modelo de navegação, painel adaptativo, posição/progresso, persistência da
retomada e integração com a ajuda contextual. Nenhuma dependência nova é necessária.

---

## R-01 — Seções publicadas no `manifest.json`, sem arquivo de sumário separado

**Decisão**: o gerador passa a incluir, em cada item de `manifest.json > topics[]`, um array
ordenado `sections` com `{id, title, anchor}`. O `schema` continua `1` e o campo é opcional para
leitores (campo ausente = lista vazia), mas o gerador sempre o emite. O JSON completo do tópico
continua sendo a fonte dos blocos; o manifest carrega apenas o necessário para desenhar o sumário.

**Por quê**: o app já carrega o manifest uma vez para montar grupos e capítulos. Publicar as
seções ali permite abrir o sumário em uma única leitura, sem abrir 35 arquivos de tópico
(NFR-2002), e sem criar uma segunda estrutura mantida à mão (FR-2006). O custo é pequeno: ~363
seções com três campos curtos, muito abaixo do limite de 400 KB do manifest (contrato 012 §4).
O campo opcional mantém compatibilidade com um pacote antigo e permite que a verificação de
carimbo continue valendo sem bump de esquema.

**Alternativas consideradas**:

- *`toc.json` separado*: um arquivo a mais no pacote e um segundo carregamento na abertura da
  ajuda; o manifest já é o índice natural.
- *Abrir cada `topics/<id>.json` para montar o sumário*: 35 leituras e decodificações para
  desenhar uma tela; custo desnecessário e risco de travamento em aparelho lento.
- *Lista de seções no código do app*: duplicaria a estrutura oficial e violaria FR-2006.

**Contrato atualizado**: [`contracts/toc-package.md`](./contracts/toc-package.md).

---

## R-02 — Navegação sequencial substitui o capítulo; não empilha capítulos

**Decisão**: anterior, próximo e qualquer seleção do sumário navegam para a mesma rota
`help/topic/{topicId}` com `popUpTo` da rota de capítulo (inclusive) e `launchSingleTop`. O
argumento `from` da tela de origem é carregado adiante em cada troca. A seta superior continua
sendo `popBackStack()` e passa a se chamar «Voltar».

**Por quê**: a pilha passa a ter no máximo `origem → capítulo` (ou `origem → central → capítulo`).
Fechar a ajuda em qualquer ponto volta direto à tela de origem; sem isso, avançar 10 capítulos
exigiria 10 toques em «voltar» e o retorno à origem se perderia (limitação L-09 da análise,
FR-2015, FR-2020, SC-2007). `launchSingleTop` protege contra toque duplo.

**Alternativas consideradas**:

- *Empilhar cada capítulo*: mantém histórico de leitura, mas transforma «voltar» em histórico de
  consultas e contraria o requisito de retorno imediato à origem.
- *Uma única rota com um `chapterIndex` mutável*: exigiria estado global e quebraria o padrão de
  argumentos de rota já usado pelo app (`RouteArgs`).

**Contrato atualizado**: [`contracts/manual-navigation-ui.md`](./contracts/manual-navigation-ui.md).

---

## R-03 — Sumário: gaveta modal na compacta, painel lateral sob demanda na média/expandida

**Decisão**:

- **Compacta (< 600 dp)**: `ModalNavigationDrawer` com `ModalDrawerSheet`; o capítulo permanece na
  árvore atrás do scrim e o mesmo ponto de rolagem é retomado ao fechar.
- **Média/expandida (≥ 600 dp)**: `Row` dentro do `Scaffold` do capítulo, com o painel de sumário
  à esquerda (`widthIn(min = 300.dp, max = 400.dp)`) **apenas enquanto aberto**; fechado, o
  capítulo ocupa a largura disponível. O painel não cobre o conteúdo.
- Em ambas, `BackHandler(tocOpen)` fecha o painel em vez de sair da ajuda.
- A árvore de itens é a mesma em qualquer classe: grupo → capítulo → seção.

**Por quê**: atende D-01 e a clarificação Q5 (abrir sob demanda, sem painel permanente), mantém a
largura de leitura em tablet/desktop e evita reimplementar a lista-detalhe da central dentro do
leitor. `ModalNavigationDrawer` já faz parte do Material 3 em uso (nenhuma dependência nova) e
resolve scrim, gesto, foco e leitor de tela na compacta.

**Alternativas consideradas**:

- *`PermanentNavigationDrawer` em tablet*: contradiz a clarificação de que o sumário não fica
  permanente e reduz a coluna de leitura.
- *Overlay próprio com `Box` + `Surface`*: reimplementaria scrim, back e semântica da gaveta.
- *Abrir a central inteira como rota*: aprofunda a pilha e perde a origem (R-02).

**Contrato atualizado**: [`contracts/manual-navigation-ui.md`](./contracts/manual-navigation-ui.md).

---

## R-04 — Lista tipada de itens do capítulo para rolar até a seção e identificar a seção atual

**Decisão**: extrair a construção da `LazyColumn` do capítulo para uma lista imutável de itens
tipados (`ChapterItem.Title`, `IntroBlock`, `SectionHeader`, `Block`, `Next`), com chaves estáveis.
A lista é derivada do `HelpTopic` já carregado. `sectionItemIndex(topic, sectionId)` devolve o
índice do cabeçalho da seção; `currentSectionId(listState, items)` mapeia
`firstVisibleItemIndex` para a seção visível. O salto por seção usa `scrollToItem` nesse índice.

**Por quê**: o `blockIndex` atual só acha blocos por id e não tem cabeçalho de seção como alvo.
Uma lista tipada elimina índices mágicos, serve para o salto por seção (FR-2003), para o destaque
do item atual no sumário (FR-2005) e para a seção exibida na faixa de posição (FR-2013). O mesmo
mecanismo atende rota compacta e painel da central.

**Alternativas consideradas**:

- *Reutilizar `blockId` do primeiro bloco da seção*: o manifest do sumário passaria a carregar um
  bloco por seção (mais dados) e o cabeçalho não ficaria visível ao chegar.
- *`LazyListState.animateScrollToItem` com cálculos inline*: mantém os índices frágeis e duplica a
  regra entre rota e painel.

**Contrato atualizado**: [`contracts/manual-navigation-ui.md`](./contracts/manual-navigation-ui.md).

---

## R-05 — Posição de leitura no DataStore existente, com validação contra o pacote

**Decisão**: a chave `manual_last_position` entra no DataStore `manual_history` já existente
(`ManualHistoryStore`), com JSON curto `{topicId, sectionId, updatedAt}`. A gravação é disparada
quando o capítulo abre e quando a seção visível muda, com atraso de 300–400 ms que é cancelado se
a seção mudar de novo (sem gravar a cada quadro). `clearHistory()` apaga a lista **e** a posição.

**Por quê**: reaproveita o dono único do arquivo e o padrão de preferência local da ajuda (D-05,
FR-2025, NFR-2003), sem tocar em Room, backup ou sincronização. A validação na leitura compara o
`topicId` com o manifest e o `sectionId` com as seções publicadas (R-01); se o capítulo sumiu, a
retomada não é oferecida; se só a seção sumiu, abre no início do capítulo (FR-2028).

**Alternativas consideradas**:

- *Tabela Room*: exigiria esquema, migração e backup, contrariando FR-2038.
- *`SavedStateHandle`*: não sobrevive ao encerramento do processo (FR-2027).
- *Gravar a cada mudança de seção sem debounce*: gravações desnecessárias durante a rolagem
  (NFR-2003).

**Contrato atualizado**: [`contracts/reading-position.md`](./contracts/reading-position.md).

---

## R-06 — Progresso por posição do capítulo e faixa de posição fixa sob o topo

**Decisão**: `positionPercent = round((chapterPosition / totalChapters) * 100)` com
`chapterPosition` 1-based; `1/35 = 3%`, `35/35 = 100%`, `0` capítulos = `0%`. A faixa exibe grupo,
«Capítulo N de T · P%» e a seção atual (ou «Introdução» antes da primeira seção), com
`LinearProgressIndicator` sincronizado. O texto é atualizado por `snapshotFlow` sobre o índice
visível; a seção atual vem de R-04.

**Por quê**: a clarificação Q4 fixou a fórmula; usar a posição do capítulo evita 0% dentro de um
capítulo válido e dá uma leitura estável. A faixa fica dentro do `Scaffold`, acima do conteúdo, e
não sobrepõe texto (FR-2014, FR-2033).

**Alternativas consideradas**: progresso pela fração de rolagem (instável e difícil de testar);
contagem de capítulos lidos (exigiria estado paralelo e não foi pedido).

---

## R-07 — Controles fixos na barra inferior e sumário no topo

**Decisão**: `BottomAppBar` com três `TextButton` de peso igual — «Início», «Anterior» e
«Próximo» —, cada um com ícone + rótulo, altura mínima de 56 dp e estados desabilitados nos
limites. O topo mantém seta de voltar, título, ação de sumário (`Icons.AutoMirrored.Filled.List`
ou `FormatListBulleted`) e a lupa de pesquisa existente. O link «Próximo capítulo» ao fim do
texto foi removido; o avanço fica só na barra fixa.

**Por quê**: atende D-08 e a clarificação Q3, mantém o alcance do polegar na compacta e deixa o
título legível. Com a barra sempre visível, o link do fim do capítulo duplicava a mesma ação e
foi retirado para reduzir ruído no fim da leitura.

**Alternativas consideradas**: todos os controles no topo (comprime o título em 360 dp); setas
laterais (cobrem texto em compacta).

---

## R-08 — Consumir o `from` existente e definir a volta a partir da página inicial

**Decisão**: `HelpTopicViewModel` passa a ler `RouteArgs.FROM` (já gravado hoje) e o estado
`Ready` carrega `fromRoute`. Todas as trocas de capítulo preservam esse argumento. A seta superior
faz `popBackStack()` com rótulo «Voltar». «Início» usa:

1. `popBackStack(Destination.Help.route, inclusive = false)` quando a central já está na pilha
   (volta a ela, removendo os capítulos intermediários);
2. caso contrário, `navigate(help?from=<origem>)` com `popUpTo(HelpTopic.route, inclusive = true)`
   — a central entra no lugar do capítulo e o «voltar» leva à tela de origem.

**Por quê**: resolve a limitação L-09 sem inventar um segundo mecanismo de origem: a informação já
existe na rota e a pilha é preservada por R-02. Atende a clarificação Q1, FR-2020/FR-2022 e
SC-2007. O teste instrumentado cobre os dois ramos (central presente e ausente).

**Alternativas consideradas**: um `returnRoute` global em `CompositionLocal` (estado paralelo à
navegação e perdido em recriação); limpar a pilha até a raiz (perderia a tela de origem).

---

## R-09 — Reutilizar o índice da central no painel, sem uma segunda árvore

**Decisão**: extrair a renderização dos níveis grupo/capítulo/seção para uma extensão de
`LazyListScope` (`helpTocItems`) usada pela central e pelo painel do capítulo. A central mantém
seus itens extras (pesquisa, FAQ, histórico, versão) como cabeçalho/rodapé. Os conjuntos de grupos
e capítulos expandidos vivem em `rememberSaveable`; no leitor, o capítulo atual começa expandido.

**Por quê**: II.5 e FR-2038 proíbem duas implementações da mesma árvore; a central e o painel
precisam do mesmo comportamento de expandir/recolher, destaque e seleção. Uma extensão de escopo
permite reutilizar a mesma lista em `LazyColumn`s diferentes, sem mover o estado de pesquisa ou
histórico para dentro do painel.

**Alternativas consideradas**: um composable `HelpToc` que contém a própria `LazyColumn` — não
permitiria misturar os atalhos da central na mesma lista sem duplicar código.

**Contrato atualizado**: [`contracts/manual-navigation-ui.md`](./contracts/manual-navigation-ui.md).

---

## R-10 — Testes: unidade para regras, instrumentados para navegação e adaptação

**Decisão**:

| Camada | Cobertura |
|---|---|
| `:tools:manualgen:test` | `sections` do manifest iguais às do tópico, ordem, ids únicos, título não vazio, determinismo e limites de tamanho |
| `:app:testDebugUnitTest` | parse do manifest com/sem `sections`; progresso (1/35, 35/35, 0); anterior/próximo nas bordas; índice de seção; retomada válida/ inválida; DataStore (roundtrip, corrupção, limpeza dupla) |
| `:app:connectedDebugAndroidTest` | abrir sumário, expandir/recolher, salto para capítulo e seção, destaque do atual; anterior/próximo/início; retorno à origem após sumário/próximo; retomada; compacta vs média/expandida; fonte 200% e tema escuro; TalkBack/D-pad |
| Regressão | suíte existente da ajuda (hub, busca, contextual, acessibilidade, cobertura, carimbo) e do app |

**Por quê**: as regras puras (progresso, índice, validação da posição) são baratas em JVM e não
exigem emulador; a pilha de navegação e o painel adaptativo só se provam instrumentados. Atende
V.1, V.2, V.10 e FR-2039/NFR-2006.

**Alternativas consideradas**: testar tudo instrumentado (lento e frágil); testar navegação só em
unidade (não prova `popUpTo`/`popBackStack`).

---

## R-11 — Sem dependência nova e sem ADR de tecnologia

**Decisão**: usar apenas `androidx.compose.material3` (já presente), `navigation-compose` 2.8.5,
`datastore-preferences` 1.1.1 e `org.json`. Nenhum item de `gradle/libs.versions.toml` muda. O
manifest ganha um campo compatível; nenhum ADR novo é necessário (R.4 vale para escolha de
tecnologia, e não há escolha nova).

**Por quê**: toda a funcionalidade é composição de componentes e APIs já usados; uma biblioteca
de sumário/árvore seria dependência desnecessária (FR-2039, R.13).

**Alternativas consideradas**: `androidx.compose.material3.adaptive` (já disponível? não é
necessária para um painel de largura fixa) e bibliotecas de árvore expansível (dependência nova
sem ganho).
