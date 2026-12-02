# Contrato — Superfície de ajuda no aplicativo

**Feature**: 012-manual-no-app · Consumidores: telas existentes (ajuda contextual e rápida) e o hub de Ajustes (entrada da central).

---

## 1. Rotas novas (duas, nenhuma alterada)

| Rota | Tela | Entrada | Saída |
|---|---|---|---|
| `help` | Central de ajuda (índice + busca + FAQ + histórico + leitura sequencial) | Ajustes → «Ajuda e Manual»; botão de ajuda contextual (abre já no capítulo); **ação de pesquisa da tela de capítulo** (`help?focus=search`) | Voltar ao índice ou à tela de origem |
| `help/topic/{topicId}` | Capítulo, opcionalmente posicionado em `blockId` e com o termo de busca destacado | Índice, busca, FAQ, histórico, leitura sequencial | Voltar |

Argumentos (padrões já usados no projeto, `RouteArgs`):

| Argumento | Tipo | Opcional | Uso |
|---|---|---|---|
| `topicId` | string | não (na rota de tópico) | id do tópico no manifest |
| `blockId` | string | sim (query) | posição do trecho (search/FAQ) |
| `query` | string | sim (query) | termo a destacar |
| `from` | string | sim (query) | rota de origem, para o «fechar ajuda» voltar ao contexto |
| `focus` | string | sim (query) | `search` abre a central com o campo de pesquisa em foco (FR-1006): vem da ação de pesquisa da barra do capítulo, que não sai da central nem empilha ajuda sobre ajuda |

**Pesquisa a partir de qualquer ponto (FR-1006)**: toda tela da central mantém o caminho para a pesquisa a um toque — a central e as visões de FAQ pelo campo sempre visível; capítulo pela ação de lupa na barra superior, que navega para `help?focus=search&from=<tópico atual>` e deixa o capítulo na pilha (o «voltar» retorna a ele, com rolagem preservada).

A ajuda contextual **não** cria rota intermediária: `navController.navigate("help/topic/$topicId?from=<rotaAtual>")`. O botão de ajuda não é exibido quando `HelpResolver` devolve `null`.

---

## 2. Componentes públicos

```kotlin
// feature/help/HelpResolver.kt  (JVM puro, testável sem Android)
public class HelpResolver(private val manifest: ManualManifest) {
    /** Devolve o tópico de ajuda contextual para o padrão de rota, ou null (D-08). */
    public fun resolve(routePattern: String): HelpTarget?
}
public data class HelpTarget(val topicId: String, val atStart: Boolean) // atStart = capítulo-mãe

// feature/help/ManualContentRepository.kt
public interface ManualContentRepository {
    public suspend fun manifest(): ManualManifest
    public suspend fun topic(topicId: String): HelpTopic
    public suspend fun search(term: String): List<SearchResult>
    public suspend fun quickHelp(elementId: String): ElementHelp?
    public suspend fun history(): List<HistoryEntry>
    public suspend fun recordRead(topicId: String)
    public suspend fun clearHistory()
}

// ui/components/HelpTopBarAction.kt
@Composable public fun HelpTopBarAction(modifier: Modifier = Modifier) // lê LocalHelpContext; omite-se quando não há destino

// ui/components/HelpFieldButton.kt
@Composable public fun HelpFieldButton(elementId: String, label: String, modifier: Modifier = Modifier)

// ui/components/HelpFieldSheet.kt
@Composable public fun HelpFieldSheet(help: ElementHelp, onDismiss: () -> Unit)
```

Regras de uso nas telas existentes:

1. a tela acrescenta **uma** entrada em `actions` da barra superior: `HelpTopBarAction()`. Nada mais muda: título, navegação, ações e conteúdo ficam como estão (FR-1003/FR-1007).
2. formulários acrescentam `HelpFieldButton(elementId = …)` ao lado do rótulo do campo que tiver identificador no pacote; campo sem identificador não recebe botão (FR-1029).
3. nenhuma tela recebe texto de ajuda próprio: `HelpFieldSheet` e o capítulo leem do `ManualContentRepository`.
4. a folha de ajuda rápida é estado do formulário que a abriu: com a folha aberta, rotação, redimensionamento ou recriação de janela reexibem a **mesma** `ElementHelp`, sem fechar a folha, perder o que foi digitado nem o foco de retorno (FR-1031, NFR-1007). O estado aberto (identificador do elemento) vive em `rememberSaveable`/`ViewModel` do formulário, nunca só em memória de composição.

---

## 3. `LocalHelpContext`

Fornecido uma vez pelo shell (`AppNavHost`), com o padrão de rota atual:

```kotlin
public data class HelpContext(val routePattern: String?, val navigateToHelp: (String) -> Unit)
public val LocalHelpContext: ProvidableCompositionLocal<HelpContext>
```

- `routePattern` vem de `navController.currentBackStackEntryAsState().value?.destination?.route` — o **padrão** com argumentos (`catalog/model/{modelId}`), não a URL resolvida. É o que o manifest declara.
- `HelpTopBarAction` consulta `HelpResolver.resolve(routePattern)`; sem resultado, não desenha nada (não há botão morto).
- Em telas dentro da própria central, `LocalHelpContext` é sobrescrito com `routePattern = null` para não empilhar ajuda sobre ajuda.

---

## 4. Ajustes → «Ajuda e Manual»

Novo item no hub de Ajustes, no mesmo formato dos existentes (título + uma linha de situação):

| Elemento | Valor |
|---|---|
| Título | `Ajuda e Manual` (`R.string.help_entry_title`) |
| Subtítulo | `Manual completo, busca e ajuda por tela — funciona offline` (`R.string.help_entry_subtitle`) |
| Ação | navega para `Destination.Help` |
| Ícone | `Icons.Outlined.HelpOutline` (já disponível via `material-icons-extended`) |

Nenhuma aba nova; `bottomTabs` permanece com cinco itens (FR-1007, D-01).

---

## 5. Estados de tela

| Estado | Gatilho | Apresentação |
|---|---|---|
| Carregando | abertura da central antes de ler o manifest | indicador central, sem esqueleto de conteúdo falso |
| Índice | manifest pronto | grupos + tópicos + histórico + atalhos FAQ/solução de problemas |
| Busca com resultados | termo não vazio e ≥ 1 resultado | lista com título, trecho destacado e grupo |
| Busca sem resultados | termo não vazio e 0 resultados | mensagem própria (FR-1025), termo visível, ações «Limpar» e «Voltar ao índice» |
| Erro de pacote | manifest ausente/ilegível/schema ≠ 1 | mensagem em pt-BR com código de correlação no log; a central não fecha o app (V.6) |
| Figura ausente | arquivo citado não existe | marcador neutro com a legenda (FR-1019) |

---

## 6. Acessibilidade e janelas

| Requisito | Como |
|---|---|
| Alvos ≥ 48 dp | botões de ajuda, itens do índice e ações da folha usam o mínimo do tema |
| Rótulos semânticos | `HelpTopBarAction` → «Ajuda desta tela»; `HelpFieldButton` → «Ajuda sobre <rótulo do campo>»; resultados anunciam «N resultados» ao mudar (TalkBack) |
| Contraste | tokens do tema atual; nenhuma cor nova |
| Fonte 200% | títulos de capítulo e células de tabela quebram em múltiplas linhas; tabelas largas viram pares rótulo/valor em compacta |
| Classes de janela | compacta: empilhada; média/expandida: lista-detalhe com largura de leitura ≤ 720 dp (`FormColumn`) |
| Estado | capítulo, rolagem e termo sobrevivem a rotação/recriação (estado no `ViewModel`, sem `SavedStateHandle` obrigatório; o argumento de rota preserva o tópico); a folha de ajuda rápida aberta reabre com o mesmo `ElementHelp` e o formulário mantém dados e foco |
