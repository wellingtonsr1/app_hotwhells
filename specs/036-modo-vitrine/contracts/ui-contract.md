# UI Contract: Modo vitrine / apresentação

## Rota

- `Destination.Showcase` — rota `showcase?collectionId={collectionId}`, argumento `collectionId` do tipo texto, opcional (`null` = acervo inteiro).
- `Destination.Showcase.routeFor(collectionId: String? = null)`.
- Entrada pela coleção: `Showcase.routeFor(collectionId)`.
- Entrada pelo Catálogo: `Showcase.routeFor()`.

## Pontos de entrada

| Origem | Elemento | Rótulo | Regra |
|---|---|---|---|
| Detalhe da coleção | Ação no cabeçalho (`AdaptableCardActions`) | `showcase_open` («Vitrine») | Aparece quando há progresso carregado; em 360 dp com fonte ampliada pode ir para o menu do componente |
| Catálogo | Item no menu de três pontos (junto às ações de etiqueta) | `showcase_open` («Vitrine») | Sempre visível; abre com o acervo inteiro |

Quando não há exemplar possuído com foto no escopo, a vitrine abre e mostra o estado vazio (não bloqueia o toque).

## Estrutura da tela (de cima para baixo, em sobreposição)

1. Fundo do tema (`colorScheme.background`), ocupando a tela toda, inclusive atrás das barras ocultas.
2. Foto principal do exemplar atual: `AsyncImage` com `File(filesDir, photoPath)`, `ContentScale.Fit`, centralizada, sem corte. Enquanto carrega, mostra indicador discreto sobre o fundo; em erro, avança para o próximo exemplar.
3. Legenda (quando `legendVisible`): `fabricante · modelo · variante` em `titleMedium`, no rodapé, em faixa com contraste do tema. Sem valores, localização nem notas.
4. Controles: Pausar/Retomar, Ocultar/Mostrar legenda, Sair.
5. Estado vazio: título, mensagem e botão Sair.
6. Estado de leitura: indicador de carregamento; em falha, título, mensagem e botão Sair.

## Interações

| Gesto / toque | Efeito |
|---|---|
| Tocar na foto (ou na área da foto) | Avança um exemplar; com 1 item, não faz nada |
| Arrastar na horizontal (para a direita) | Volta um exemplar; com 1 item, não faz nada |
| Pausar | Para o avanço automático; o botão vira Retomar; permanece até tocar Retomar |
| Ocultar legenda | Esconde a legenda; o botão vira Mostrar legenda; o avanço continua |
| Sair | Fecha a vitrine e volta à tela de origem; também encerra pelo Voltar do sistema |
| Voltar do sistema | Sai da vitrine; com as barras ocultas, o primeiro Voltar sai da tela |
| Tempo (4 s) | Avança quando há mais de 1 item e a sequência está ativa |
| App para segundo plano / tela bloqueada / interrupção | Pausa automática; ao voltar, retoma no mesmo exemplar; pausa manual é mantida |
| Arrastar a partir da borda | Mostra as barras temporariamente (comportamento do sistema); elas somem de novo |

## Barras e tela

- Ao entrar: `FLAG_KEEP_SCREEN_ON` ligado; barras do sistema (status e navegação) ocultas com comportamento transitório por gesto.
- Ao sair: flag desligado; barras visíveis de novo.
- Tema: acompanha a preferência do app (claro/escuro/sistema) pelo `DiecastTheme`; nenhuma cor fixa na tela nova.
- Fonte: tamanhos em sp pelos estilos do tema; em 200% a legenda e os controles quebram linha ou rolam sem cortar e sem sobrepor a foto inteira.
- Retrato e paisagem; largura a partir de 360 dp e tablet: a foto usa `ContentScale.Fit` e legenda e controles respeitam `WindowInsets.safeDrawing` (inclusive recorte de câmera e dobradiça).

## Acessibilidade

- Cada controle tem `contentDescription` e rótulo visível; alvo de toque ≥ 48 dp.
- O botão de pausa informa o estado («Pausar» / «Retomar»).
- O botão da legenda informa a ação («Ocultar legenda» / «Mostrar legenda»).
- O leitor de tela lê a legenda; a foto tem descrição com «fabricante, modelo, variante» do exemplar atual.
- Nenhuma informação depende só de cor; pausa e sequência têm estado textual ou descrição.
- Contraste do texto da legenda e dos controles sobre o fundo nos temas claro e escuro.

## Strings (pt-BR em `values/strings.xml`)

| Chave | Texto |
|---|---|
| `showcase_title` | Vitrine |
| `showcase_open` | Vitrine |
| `showcase_pause` | Pausar |
| `showcase_resume` | Retomar |
| `showcase_paused` | Pausada |
| `showcase_hide_legend` | Ocultar legenda |
| `showcase_show_legend` | Mostrar legenda |
| `showcase_exit` | Sair |
| `showcase_loading` | Carregando vitrine… |
| `showcase_empty_title` | Nenhuma foto para mostrar |
| `showcase_empty_message` | A vitrine mostra exemplares possuídos com foto principal. |
| `showcase_error_title` | Não foi possível carregar a vitrine |
| `showcase_error_message` | Tente novamente mais tarde. |
| `showcase_photo_description` | %1$s |
| `showcase_counter` | %1$d de %2$d |

## Marcas de teste (`ShowcaseTags` no `:app`)

| Constante | Valor | Uso |
|---|---|---|
| `ROOT` | `showcase-root` | Tela inteira |
| `PHOTO` | `showcase-photo` | Área da foto (alvo de toque e arrasto) |
| `LEGEND` | `showcase-legend` | Texto da legenda |
| `PAUSE` | `showcase-pause` | Botão Pausar/Retomar |
| `LEGEND_TOGGLE` | `showcase-legend-toggle` | Botão Ocultar/Mostrar legenda |
| `EXIT` | `showcase-exit` | Botão Sair |
| `EMPTY` | `showcase-empty` | Estado vazio |
| `COUNTER` | `showcase-counter` | Contador «i de n» em texto curto, lido pelos testes |

## Não-objetivos da tela

- Nenhuma edição, venda, arquivamento ou marcação de não colecionável.
- Nenhum botão de compartilhar, exportar ou alterar tema.
- Nenhuma chamada de rede, permissão nova ou gravação de preferência.
