# Research: Modo vitrine / apresentação

## Decisions

### R-001 — Consulta única de leitura para o escopo
- **Decision**: Criar `ShowcaseDao` com duas consultas: acervo inteiro e exemplares de uma coleção. Cada linha traz exemplar, fabricante, modelo, variante (cor) e caminho da foto principal, na ordem da tela de origem.
- **Rationale**: Evita uma consulta por exemplar; reaproveita a prioridade de foto já usada no catálogo (`is_primary`, `sort_order`, `captured_at`); não muda o banco.
- **Alternatives considered**: Reutilizar `observeSummaries()` do acervo (perde o exemplar e só cobre variantes, não coleção); consultar por exemplar (N+1).

### R-002 — Rota única com escopo opcional
- **Decision**: `Destination.Showcase` com rota `showcase?collectionId={collectionId}` (argumento opcional). Sem `collectionId`, a vitrine usa o acervo inteiro; com valor, usa a coleção.
- **Rationale**: Uma tela só, estado explícito na rota, sem guardar nada em memória entre telas (padrão do app).
- **Alternatives considered**: Duas rotas separadas (duplica a tela); objeto em memória (quebra o padrão de navegação).

### R-003 — Avanço automático, gestos e ciclo
- **Decision**: O `ShowcaseViewModel` guarda `currentIndex` e avança com laço de coroutine de 4 s enquanto a sequência estiver ativa (itens > 1, não pausada, em primeiro plano). A regra de avançar/voltar com ciclo vive em helper puro `ShowcasePager` no domínio. Toque avança; arrastar na horizontal volta ao anterior. Sem `HorizontalPager`.
- **Rationale**: Regra testável sem interface; ciclo nos dois sentidos em um ponto só; um único item não reinicia nem pisca.
- **Alternatives considered**: `HorizontalPager` (ciclo contínuo com ida e volta exige saltos de página e animação, mais complexo); tempo no próprio Composable (perde estado ao sair para segundo plano).

### R-004 — Tela ligada e barras ocultas
- **Decision**: Em `ShowcaseScreen`, um `DisposableEffect` com a janela da activity liga `FLAG_KEEP_SCREEN_ON` e oculta as barras do sistema via `WindowInsetsControllerCompat` com comportamento transitório por gesto. Um observador do ciclo de vida desliga o flag e mostra as barras em `ON_PAUSE`; em `ON_RESUME` liga o flag e oculta as barras de novo; em `onDispose` desliga o flag e mostra as barras.
- **Rationale**: Cumpre FR-009 também quando o app vai para segundo plano; ao sair, nada fica ligado. O Voltar do sistema continua funcionando.
- **Alternatives considered**: `android:keepScreenOn` no tema (afetaria todas as telas); modo quiosque (fora do escopo).

### R-005 — Interrupções do sistema
- **Decision**: A tela observa o ciclo de vida (`LifecycleEventObserver`/`LifecycleResumeEffect`): ao pausar, marca `pausedBySystem = true`; ao retomar, limpa a marca. A pausa manual (`pausedByUser`) é separada e mantida.
- **Rationale**: Retoma no mesmo exemplar e preserva a escolha do usuário de deixar pausado; interrupções (chamada, bloqueio, segundo plano) não são bloqueadas pelo app.
- **Alternatives considered**: Pausar só por perda de foco da janela (não detecta bloqueio de tela); tempo congelado manualmente (erro de precisão).

### R-006 — Tema e fonte do sistema
- **Decision**: Usar só `MaterialTheme.colorScheme` e `MaterialTheme.typography`; fundo `background`, área da foto com `ContentScale.Fit`. A fonte do sistema já entra pelo `DiecastTheme`; a legenda e os controles usam componentes que quebram linha em vez de cortar.
- **Rationale**: O tema é aplicado no `MainActivity` e acompanha o modo do sistema; nenhuma cor ou tamanho fixo na tela nova.
- **Alternatives considered**: Fundo preto fixo (contraria a spec e o tema claro); tamanhos fixos em sp (ignoram a fonte do sistema).

### R-007 — Carregamento da foto e arquivo ausente
- **Decision**: `AsyncImage` do Coil com `File(context.filesDir, path)` e `ContentScale.Fit`. Em erro de carregamento, o ViewModel pula para o próximo exemplar com foto.
- **Rationale**: Reaproveita o carregador de imagens do app e o mesmo caminho usado nas listas; um arquivo ausente não trava a apresentação.
- **Alternatives considered**: Pré-carregar todas as fotos (memória alta em coleções grandes); bitmap manual (reinventa o cache do Coil).

### R-008 — Somente leitura garantida por construção
- **Decision**: A camada de dados da vitrine só expõe `Flow` de leitura; não há método de escrita no repositório nem ação de edição na tela. A legenda não mostra valores, localização nem notas.
- **Rationale**: Cumpre FR-012 e o Artigo I sem depender de validação na interface.
- **Alternatives considered**: Reaproveitar repositórios de escrita (abre caminho para alteração sem intenção).

### R-009 — Testes
- **Decision**: Três camadas: (1) JUnit puro para `ShowcasePager` (avançar, voltar, ciclo, item único, lista vazia); (2) Robolectric + Turbine para o `ShowcaseViewModel` (avanço de 4 s com tempo virtual, pausa manual e do sistema, legenda, pular foto com erro, estado vazio); (3) Room em memória para o DAO (só possuídos, só com foto, escopo de coleção com item de variante e de modelo, item não colecionável incluído, exemplar vendido/arquivado fora); (4) Compose instrumentado para abrir pela coleção e pelo Catálogo, tocar, arrastar, pausar, ocultar legenda, sair, estado vazio e tema/fonte.
- **Rationale**: Segue a divisão já usada no projeto e cobre cada requisito com o teste mais barato possível.
- **Alternatives considered**: Só teste instrumentado (lento e frágil para tempo); só unitário (não cobre gesto e barras).
