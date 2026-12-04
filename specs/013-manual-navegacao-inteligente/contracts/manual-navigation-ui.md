# Contrato — Navegação e sumário do Manual Completo

**Feature**: 013-manual-navegacao-inteligente · **Consumidores**: `HelpTopicScreen`, `HelpHubScreen`,
`HelpCenterScreen`, `AppNavHost` e os testes instrumentados.

---

## 1. Rotas e argumentos

### 1.1 Rota de capítulo (alterada de forma aditiva)

```text
help/topic/{topicId}?blockId={blockId}&sectionId={sectionId}&entry={entry}&from={from}
```

| Argumento | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `topicId` | String | sim | id do tópico no manifest |
| `blockId` | String? | não | ponto aberto por busca/FAQ; tem precedência sobre `sectionId` |
| `sectionId` | String? | não (novo) | seção escolhida no sumário; ignorado se não existir no tópico |
| `entry` | String? | não | `start` abre o capítulo-mãe no início (spec 012) |
| `from` | String? | não | rota de origem; **carregado adiante em toda troca de capítulo** |

`Destination.HelpTopic.routeFor(topicId, blockId = null, sectionId = null, startAtBeginning = false,
from = null)` monta a URL. A rota `help?focus=search&from=...` da central não muda.

### 1.2 Precedência de posição ao abrir

1. `blockId` existente → rola até o bloco (busca/FAQ);
2. senão `sectionId` existente → rola até o cabeçalho da seção;
3. senão `entry=start` → início do capítulo;
4. senão → início do capítulo.

Seção ou bloco inexistente não gera erro: cai no passo seguinte.

---

## 2. Payload e callbacks

```kotlin
public data class HelpDestination(
    public val topicId: String,
    public val blockId: String? = null,
    public val sectionId: String? = null,
)
```

| Tela | Callback | Semântica |
|---|---|---|
| `HelpTopicScreen` | `onOpenTopic: (HelpDestination) -> Unit` | substitui o capítulo atual (R-02) |
| `HelpTopicScreen` | `onHome: () -> Unit` | abre a central (página inicial) |
| `HelpTopicScreen` | `onBack: () -> Unit` | `popBackStack()`; rótulo «Voltar» |
| `HelpTopicScreen` | `onSearch: () -> Unit` | mantém o comportamento da spec 012 |
| `HelpHubScreen` | `onOpenTopic: (HelpDestination) -> Unit` | abre capítulo/seção; `blockId` para busca/FAQ |
| `HelpCenterScreen` | `onOpenTopic: (HelpDestination) -> Unit` | em compacta navega; em média/expandida seleciona o painel |

`HelpTopicScreen` preserva a assinatura pública de teste (`HelpTopicContent`) com os mesmos
callbacks. Os testes existentes que passavam `onBackToIndex`/`onOpenTopic(String)` são atualizados
para `onBack`/`onOpenTopic(HelpDestination)` — nenhuma asserção é afrouxada.

---

## 3. Estrutura da tela de capítulo

```text
Scaffold
├── topBar: TopAppBar
│   ├── navigationIcon: voltar (48 dp, «Voltar»)
│   ├── title: "<n>. <título>" (1 linha, ellipsis)
│   └── actions: sumário (48 dp) · pesquisa (48 dp)
├── content:
│   ├── faixa de posição (grupo · capítulo N de T · P% / seção atual)
│   ├── LinearProgressIndicator (P%)
│   └── [média/expandida, se aberto] Row { painel de sumário · divisor · capítulo }
└── bottomBar: barra fixa
    ├── Início
    ├── Anterior (desabilitado no primeiro)
    └── Próximo (desabilitado no último)
```

- O capítulo mantém a `LazyColumn` atual, com largura de leitura ≤ 720 dp e os blocos tipados.
- O link «Próximo capítulo» ao fim do texto foi removido: o avanço fica exclusivamente na barra inferior fixa, sem ação duplicada.
- Em compacta, o sumário é uma `ModalNavigationDrawer`; em média/expandida, o painel fica ao lado
  somente enquanto aberto (R-03). `BackHandler` fecha o painel antes de sair da ajuda.
- O conteúdo usa `Scaffold` + `padding`; a barra inferior e a faixa de posição nunca sobrepõem o
  texto (FR-2033).
- A estrutura acima é do **leitor de capítulo**. A central (`HelpCenterScreen`) mantém a
  lista-detalhe existente em média/expandida, com o índice à esquerda; essa superfície não é o
  painel de sumário do leitor.

### 3.1 Faixa de posição

| Elemento | Conteúdo | Regra |
|---|---|---|
| Linha 1 | `<grupo> · Capítulo <N> de <T> · <P>%` | grupo do tópico; posição 1-based; percentual da clarificação Q4 |
| Linha 2 | título da seção atual ou «Introdução» | atualiza com a primeira seção visível |
| Barra | `LinearProgressIndicator(P / 100f)` | sem animação infinita; `progressBarRangeInfo` acessível |

Primeiro capítulo mostra 3% (1/35); último mostra 100%. Total 0 → 0% e sem divisão por zero.

### 3.2 Barra inferior

| Controle | Ícone | Estado | Ação |
|---|---|---|---|
| «Início» | casa | sempre habilitado | central, conforme R-08 |
| «Anterior» | seta para trás | desabilitado no primeiro | capítulo anterior no início |
| «Próximo» | seta para frente | desabilitado no último | próximo capítulo no início |

Alvos ≥ 48 dp; rótulo visível (não só ícone); `enabled=false` não navega.

---

## 4. Sumário

### 4.1 Hierarquia e estados

```text
▾ Introdução e primeiros passos        (grupo, expandido)
   1. Navegação principal       [▸]     (capítulo; toque abre)
      Finalidade                        (seção, recuada)
      Como acessar
   ...
▸ Acervo                               (grupo, recolhido)
```

- Grupos começam expandidos; capítulos começam recolhidos, exceto o atual.
- Tocar no título do grupo expande/recolhe; tocar no título do capítulo abre o capítulo; o ícone
  lateral expande/recolhe as seções sem abrir o capítulo.
- Tocar numa seção abre o capítulo naquela seção.
- O item atual (capítulo e seção) usa `secondaryContainer` e `semantics { selected = true }`.
- Ao abrir no leitor, o grupo e o capítulo atuais já vêm expandidos.
- O painel mantém rolagem e conjuntos expandidos enquanto aberto; a seleção fecha o painel.
- Nenhum item sem destino, grupo vazio, capítulo histórico ou seção sem título é exibido.

### 4.2 Reuso

`helpTocItems(...)` é uma extensão de `LazyListScope` usada pela central e pelo painel. A central
mantém seus atalhos (FAQ, histórico, versão) como cabeçalho/rodapé da mesma `LazyColumn`. O painel
não carrega tópicos: usa `manifest.topics[].sections`.

---

## 5. Integração com a ajuda contextual

1. `HelpTopBarAction` e `HelpResolver` **não mudam**; a associação `tela`/`cobre` continua sendo a
   única fonte do capítulo de origem.
2. A abertura contextual usa `HelpTopic.routeFor(topicId, startAtBeginning = target.openAtStart,
   from = <rota atual>)`.
3. `HelpTopicViewModel` lê `RouteArgs.FROM` e o expõe em `HelpTopicUiState.Ready.fromRoute`; toda
   troca de capítulo (sumário, anterior, próximo, seção) repassa o mesmo `from`.
4. A seta superior é `popBackStack()` com rótulo «Voltar». Com R-02, ela volta à tela de origem
   mesmo depois de navegar por vários capítulos.
5. «Início» segue R-08: se `popBackStack(help, inclusive = false)` encontrar a central, volta a ela;
   senão navega para `help?from=<origem>` removendo o capítulo da pilha.
6. O retorno à central aberta por Ajustes continua voltando a Ajustes na sequência da pilha.

---

## 6. Estados e falhas

| Estado | Apresentação |
|---|---|
| Carregando | indicador central; sem faixa de posição falsa |
| Erro de pacote | mensagem pt-BR com correlação (comportamento da spec 012) |
| Sem `sections` no manifest | sumário mostra grupos e capítulos, sem ramo de seção; nenhuma tela vazia |
| `sectionId` inválido | abre no início do capítulo; nenhum erro |
| `blockId` inválido | abre no início do capítulo (comportamento atual) |
| Posição salva inválida | «Continuar leitura» não aparece (tópico sumiu) ou abre no início do capítulo (seção sumiu) |
| Último/primeiro capítulo | controle correspondente desabilitado |
| Toque duplo em item/controle | `launchSingleTop`/estado já aplicado; não empilha |

---

## 7. Acessibilidade e semântica

| Elemento | Requisito |
|---|---|
| Voltar | `contentDescription = "Voltar"` (`help_back`) |
| Sumário | `contentDescription = "Sumário do manual"` (`help_toc_action`) |
| Painel | cabeçalho «Sumário»; fechar com `contentDescription = "Fechar sumário"` |
| Grupo | expandido/recolhido em `stateDescription`; alvo 48 dp |
| Capítulo | título completo na semântica; `selected` no atual; ação «Abrir capítulo» |
| Seção | nível hierárquico anunciado; `selected` na atual |
| Posição | texto legível; barra com `ProgressBarRangeInfo` |
| Controles | rótulo visível + semântica; `enabled=false` anunciado |
| Ordem de foco | topo → faixa → conteúdo → barra inferior; painel à frente quando aberto |

Fonte 200%: títulos quebram em mais de uma linha; a barra inferior cresce verticalmente em vez de
truncar; nenhuma rolagem horizontal.

O capítulo e a central usam «Voltar» nas setas; o botão de erro usa «Tentar novamente».
Testes do capítulo e da central usam «Voltar».

---

## 8. Test tags

| Tag | Elemento |
|---|---|
| `help-toc-action` | ação de sumário no topo |
| `help-toc-panel` | painel/gaveta do sumário |
| `help-toc-group-<id>` | linha de grupo |
| `help-toc-topic-<topicId>` | linha de capítulo |
| `help-toc-section-<topicId>-<sectionId>` | linha de seção |
| `help-position` | faixa de posição (texto) |
| `help-progress` | indicador de progresso |
| `help-bottom-home` | controle «Início» |
| `help-bottom-previous` | controle «Anterior» |
| `help-bottom-next` | controle «Próximo» |
| `help-continue-reading` | ação «Continuar leitura» na central |

As tags são adicionadas ao objeto existente `AppShellTags` ou a um `HelpTestTags` no pacote
`feature/help`; nenhuma tag existente muda.
