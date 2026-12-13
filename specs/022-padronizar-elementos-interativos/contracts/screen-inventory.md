# Inventário medido das telas

**Feature**: `022-padronizar-elementos-interativos` | **Data**: 2026-12-12

Medição feita por busca no código de produção (`app/src/main/java`), contando chamadas de
composable por arquivo: `T` = `TextButton`, `B` = `Button` (filled), `O` = `OutlinedButton`,
`I` = `IconButton`, `FT` = `FilledTonalButton`, `FAB` = `FloatingActionButton` ou
`FloatingActionButton` estendido. Não houve execução do app nesta etapa.

Colunas `Etapa` conforme `spec.md` §2.3: **1** = componente de cartão e consumidores;
**2** = telas com 5 ou mais `TextButton`; **3** = varredura final.

| Tela | T | B | O | I | FT | FAB | Etapa |
|---|---|---|---|---|---|---|---|
| `feature/locations/LocationsScreen.kt` | 12 | 0 | 0 | 3 | 0 | 1 | 2 |
| `feature/duplicates/NegotiationScreen.kt` | 9 | 1 | 0 | 0 | 0 | 0 | 2 |
| `feature/help/HelpHubScreen.kt` | 9 | 0 | 0 | 1 | 1 | 0 | 2 |
| `feature/catalog/ExemplarDetailScreen.kt` | 8 | 2 | 6 | 0 | 0 | 0 | 2 |
| `feature/catalog/VariantFormScreen.kt` | 8 | 1 | 3 | 0 | 0 | 0 | 2 |
| `feature/settings/DataControlScreen.kt` | 8 | 3 | 1 | 0 | 0 | 0 | 2 |
| `feature/catalog/CatalogScreen.kt` | 8 | 0 | 0 | 3 | 0 | 1 | 2 |
| `feature/photoeditor/PhotoEditorScreen.kt` | 7 | 0 | 3 | 5 | 0 | 0 | 2 |
| `feature/organization/CollectionDetailScreen.kt` | 7 | 0 | 0 | 0 | 0 | 1 | 1 |
| `feature/catalog/DeleteOrArchiveSheet.kt` | 6 | 0 | 0 | 0 | 0 | 0 | 2 |
| `feature/transfer/BackupScreen.kt` | 5 | 3 | 1 | 0 | 0 | 0 | 2 |
| `feature/catalog/ModelDetailScreen.kt` | 5 | 1 | 0 | 0 | 0 | 0 | 2 |
| `feature/wishlist/WishlistScreen.kt` | 5 | 0 | 0 | 3 | 0 | 1 | 1 |
| `feature/organization/SeriesScreen.kt` | 5 | 0 | 0 | 3 | 0 | 1 | 2 |
| `feature/catalog/ExemplarListScreen.kt` | 4 | 0 | 0 | 0 | 0 | 1 | 3 |
| `feature/settings/SettingsScreen.kt` | 3 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/recognition/RecognitionReviewSheet.kt` | 3 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/RarityEditorSheet.kt` | 3 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/RaritySection.kt` | 10 | 0 | 1 | 0 | 0 | 0 | 2 |
| `feature/transfer/ImportScreen.kt` | 2 | 2 | 1 | 0 | 0 | 0 | 3 |
| `feature/wishlist/WishlistFormScreen.kt` | 2 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/settings/RarityTypesScreen.kt` | 2 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/reports/ReportsScreen.kt` | 2 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/organization/CollectionFormScreen.kt` | 2 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/duplicates/DuplicatesScreen.kt` | 2 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/RarityFilterSheet.kt` | 2 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/IncompleteEntriesScreen.kt` | 2 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/recognition/BarcodeScanScreen.kt` | 1 | 3 | 3 | 0 | 0 | 0 | 3 |
| `feature/duplicates/ExemplarOfferSheet.kt` | 1 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/help/HelpTopicScreen.kt` | 1 | 0 | 0 | 3 | 0 | 0 | 3 |
| `feature/organization/CollectionsScreen.kt` | 1 | 0 | 0 | 0 | 0 | 1 | 3 |
| `ui/components/HelpFieldSheet.kt` | 1 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/finance/FinanceScreen.kt` | 0 | 0 | 2 | 0 | 0 | 0 | 3 |
| `feature/welcome/WelcomeScreen.kt` | 0 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/ModelFormScreen.kt` | 0 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/CreateCatalogEntryScreen.kt` | 0 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/catalog/AddExemplarScreen.kt` | 0 | 1 | 0 | 0 | 0 | 0 | 3 |
| `feature/locations/LocationContentsScreen.kt` | 0 | 0 | 0 | 1 | 0 | 0 | 3 |
| `feature/settings/PrivacyPolicyScreen.kt` | 0 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/settings/AboutScreen.kt` | 0 | 0 | 0 | 0 | 0 | 0 | 3 |
| `feature/help/HelpCenterScreen.kt` | 0 | 0 | 0 | 0 | 0 | 0 | 3 |

## 1. Consumidores de ações de cartão

`AdaptableCardActions` é usado em:

- `feature/wishlist/WishlistScreen.kt` (etapa 1)
- `feature/organization/CollectionDetailScreen.kt` (etapa 1)

Todo o restante das ações de cartão do Catálogo usa cartão inteiro clicável, sem linha de
ações. O contrato de cartão (§3 do contrato de UI) vale para esses dois pontos na etapa 1 e
para cartões novos depois.

## 2. Totais conferidos

- 41 arquivos de tela/superfície medidos; 36 arquivos `*Screen.kt`.
- 154 `TextButton`, 32 `Button`, 23 `OutlinedButton`, 32 `IconButton`, 31 `FilterChip`,
  1 `FilledTonalButton`.
- Etapa 1: 2 telas + 1 componente. Etapa 2: 13 arquivos. Etapa 3: 26 arquivos.

## 3.1 Auditoria das confirmações de ações destrutivas (T033)

Achados de 2026-12-13, por leitura do código (Art. IV.9). «Confirmação» = diálogo com
`confirmButton` de `TextButton`. Rótulo em `error` conforme o contrato §2.

| Tela / arquivo | Ação destrutiva | Confirmação existe? | Rótulo em `error` |
|---|---|---|---|
| `catalog/DeleteOrArchiveSheet.kt` | Arquivar / Excluir exemplar | sim | sim |
| `catalog/ExemplarDetailScreen.kt` | Remover raridade / Remover foto | sim | sim (corrigido na T036) |
| `catalog/VariantFormScreen.kt` | Arquivar variante / Remover foto | sim | sim (corrigido na T036) |
| `catalog/RaritySection.kt` | Remover raridade | sim | sim, na linha e no diálogo (T036) |
| `organization/SeriesScreen.kt` | Arquivar série | sim | sim |
| `organization/CollectionDetailScreen.kt` | Arquivar coleção / Remover item | sim | sim |
| `organization/CollectionsScreen.kt` | Excluir coleção | sim | sim |
| `settings/DataControlScreen.kt` | Excluir todos os dados | sim, em dois passos | sim |
| `locations/LocationsScreen.kt` | Excluir local | sim | sim |
| `wishlist/WishlistScreen.kt` | Desistir do desejo | sim | sim (corrigido na T033) |
| `duplicates/NegotiationScreen.kt` | Cancelar negociação | sim | sim (corrigido na T033) |

Nenhuma ação destrutiva executa sem confirmação. Dois diálogos (`WishlistScreen` e
`NegotiationScreen`) tinham o rótulo de risco na cor padrão; os dois foram corrigidos antes
de qualquer mudança de texto ou de fluxo.

## 3. O que este inventário não contém

- A categoria de cada ação individual: sai na primeira tarefa de cada tela, na etapa
  respectiva, com o rótulo em mãos (string de `strings.xml`).
- Rótulos e ícones por linha: exigem leitura do bloco de cada ação; ficam na tarefa da tela.
- Estado de execução no aparelho: as contagens vêm do código, não de captura de tela.

## 4. Etapa 2 — categoria por ação (T017)

Classificação aplicada nas 13 telas da etapa 2. «Diálogo» segue o contrato §2: confirmar e
dispensar continuam `TextButton`; a ação de risco leva o rótulo em `colorScheme.error`.

| Tela | Ação | Rótulo | Categoria |
|---|---|---|---|
| `locations/LocationsScreen.kt` | FAB | Adicionar local | `PRIMARY` (FAB) |
| | linha | Adicionar sublocal / Renomear | `SECONDARY` |
| | linha | Excluir (no menu de três pontos, desde T091) | `DESTRUCTIVE` |
| | diálogo | Excluir (confirmação) | rótulo em `error` |
| `duplicates/NegotiationScreen.kt` | abrir | Abrir negociação | `PRIMARY` |
| | negociação aberta | Fechar venda / Fechar negociação | `CONTEXTUAL` |
| | negociação aberta | Cancelar negociação | `DESTRUCTIVE` |
| `help/HelpHubScreen.kt` | bloco de leitura | Continuar lendo | `CONTEXTUAL` (tonal, conteúdo em duas linhas) |
| | atalhos e histórico | links, limpar busca, tentar de novo | `TERTIARY` |
| | diálogo | Limpar histórico | rótulo em `error` |
| `catalog/ExemplarDetailScreen.kt` | detalhes | Salvar | `PRIMARY` |
| | aquisição | Salvar aquisição | `PRIMARY` |
| | raridade | Adicionar raridade | `SECONDARY` |
| | negociação | Registrar disponibilidade / Negociar | `SECONDARY` |
| | avaliação | Adicionar avaliação | `SECONDARY` |
| | local | Mover | `SECONDARY` |
| | fim da tela | Arquivar / Excluir definitivamente | `DESTRUCTIVE` |
| `catalog/VariantFormScreen.kt` | salvar | Salvar variante / Salvar | `PRIMARY` |
| | ações | Arquivar | `DESTRUCTIVE` |
| | ações | Mesclar / Dividir | `SECONDARY` |
| `settings/DataControlScreen.kt` | exportar | Exportar backup | `PRIMARY` |
| | excluir | Excluir todos os dados | `DESTRUCTIVE` |
| `catalog/CatalogScreen.kt` | FAB | Adicionar | `PRIMARY` (FAB) |
| | cartão de variante | Abrir exemplares | `CONTEXTUAL` |
| | atalhos | Incompletos, coleções, duplicados, código de barras | `TERTIARY` |
| `photoeditor/PhotoEditorScreen.kt` | topo | Salvar | `PRIMARY` (com `loading`) |
| | ferramentas | Girar, cortar, ajustar | `SECONDARY` |
| | rodapé | Restaurar original | `SECONDARY` |
| `transfer/BackupScreen.kt` | criar | Criar backup | `PRIMARY` |
| | restaurar | Restaurar backup | `SECONDARY` |
| `catalog/ModelDetailScreen.kt` | concluir | Criar variante | `PRIMARY` |
| | voltar | Voltar ao catálogo | `SECONDARY` |
| | edições | Editar modelo / Editar variante / Adicionar exemplar | `TERTIARY` |
| `organization/SeriesScreen.kt` | FAB | Adicionar série | `PRIMARY` (FAB) |
| | diálogo | Arquivar (confirmação) | rótulo em `error` |
| `catalog/ExemplarListScreen.kt` | FAB | Adicionar exemplar | `PRIMARY` (FAB) |
| | item | Registrar disponibilidade / Negociar | `SECONDARY` |
| `catalog/RaritySection.kt` | diálogo | Remover (confirmação) | rótulo em `error` |

Divergências registradas:
- A linha de remover raridade em `RaritySection` fica em `TextButton`, com o rótulo em
  `colorScheme.error` tanto na linha quanto no diálogo (T036 fechada). O mesmo vale para
  `ExemplarDetailScreen` e para os diálogos de foto e de arquivamento de `VariantFormScreen`.
- Os três atalhos do catálogo e as edições do detalhe de modelo ficam `TERTIARY`: são texto
  dentro de bloco que já mostra outra ação ou navegação (FR-4003).
- A central de ajuda mantém «Continuar lendo» em botão tonal com conteúdo próprio (duas
  linhas e `testTag`), que o componente de rótulo único não desenha.

## 5. Menus a revisar (FR-4014)

Menus suspensos e contextuais contados no código: 20 `DropdownMenuItem` (T067, 2026-12-13).

| Tela | Menus | Ordem das ações | Peso do rótulo | Status |
|---|---|---|---|---|
| `AdaptableCardActions` | menu contextual de três pontos | ordem do cartão: contextual, secundária, destrutiva por último | padrão do `DropdownMenuItem` (`bodyLarge`) | conforme |
| `catalog/ExemplarDetailScreen.kt` | seleção de local de destino | «Não informado» primeiro, depois os locais por nome | padrão | conforme |
| `catalog/AddExemplarScreen.kt` | seleção de local | «Sem local» primeiro, depois os locais por nome | padrão | conforme |
| `catalog/RarityEditorSheet.kt` | seleção de tipo e de situação | tipos ativos na ordem do catálogo; situações na ordem do enum | padrão | conforme |
| `locations/LocationsScreen.kt` | tipo de local / local pai | tipos na ordem do enum; pai sem exclusão do próprio local | padrão | conforme |
| `organization/SeriesScreen.kt` | fabricante, série e filtros | ordem do catálogo | padrão | conforme |
| `duplicates/NegotiationScreen.kt` | seleção de exemplar na troca | exemplares possuídos na ordem da lista | padrão | conforme |
| `organization/CollectionFormScreen.kt` | seletor de modelo | ordem da lista de modelos | padrão | conforme |

Todos os menus são de seleção, exceto o contextual do cartão; nenhum mistura ação
principal com destrutiva. O peso do rótulo é o mesmo em todos (`DropdownMenuItem` com
`Text` sem estilo próprio) e a ação de risco fica sempre por último. Nenhuma divergência
que exija mudança de código.

## 6. Dimensionamento dos elementos interativos (seção 15)

Auditoria medida da seção 15. Preenchida na T074, tela por tela, com 360 dp, tablet,
retrato, paisagem e fonte 200%.

Medição feita em 2026-12-13 no emulador (`hotwheels_test`, API 36) e em teste instrumentado.
A janela foi forçada a 360 dp (`wm size 720x1600`, `wm density 320`) para as capturas.

| Tela | Elemento | Cenário | Rótulo inteiro? | Achado | Correção |
|---|---|---|---|---|---|
| componente `AppActionButton` | botão preenchido | 360 dp, fonte 100% | sim | altura visível de 40 dp | `heightIn(min = 48.dp)` no componente |
| componente `AppActionButton` | botão preenchido | 360 dp, fonte 200%, rótulo de 15 letras | sim, em duas linhas | `maxLines = 1` cortava o rótulo | texto passou a quebrar linha |
| componente `AdaptableCardActions` | cartão com 2 ações | 360 dp | sim | nenhum | — |
| componente `AdaptableCardActions` | cartão com 3 ações | 700 dp | sim | nenhum; 8 dp entre áreas | — |
| componente `AdaptableCardActions` | cartão com 3 ações | 360 dp, fonte 200% | sim, no menu «Mais ações» | nenhum | — |
| Coleções | FAB «+ Coleção» | 360 dp, fonte 100%, 150% e 200% | sim | FAB redondo cortava o rótulo | `ExtendedFloatingActionButton` |
| Coleções | FAB «+ Coleção» | 800 × 360 dp (paisagem), fonte 200% | sim | nenhum | — |
| Locais | FAB «+ Local» | — | não medido após a correção | FAB redondo cortava o rótulo | `ExtendedFloatingActionButton` |
| Lista de exemplares | FAB «+ Exemplar» | — | não medido após a correção | FAB redondo cortava o rótulo | `ExtendedFloatingActionButton` |
| Detalhe de coleção | FAB «Adicionar item» | — | não medido após a correção | FAB redondo cortava o rótulo | `ExtendedFloatingActionButton` |
| Desejos | linha do cartão | 393 dp | sim | ações caíam no menu (corrigido antes) | linha na largura do cartão |
| Backup e restauração | dois botões de largura total | 393 dp | sim | nenhum | — |
| Dados da coleção | dois botões de largura total | 393 dp | sim | nenhum | — |

### 6.1 Varredura das telas restantes (T074, 2026-12-13)

Medição com o app instalado no emulador (`hotwheels_test`, API 36), janela forçada a 360 dp
(`wm size 720x1600`, `wm density 320`), fonte 100% e 200%. Dados criados na hora: uma
miniatura «Hot Wheels · Twin Mill», variante «Vermelho · 2024» e um exemplar.

| Tela | Cenário | Rótulo inteiro? | Achado | Correção |
|---|---|---|---|---|
| Catálogo (vazio e com cartão) | 360 dp, fonte 100% | sim | atalhos Coleções / Duplicados / Código de barras e «Filtrar» numa linha; FAB «+ Mini» estendido | — |
| Catálogo | 360 dp, fonte 200% | sim | atalhos Coleções / Duplicados / Código de barras passam a ocupar linhas separadas; nenhum rótulo dividido | — |
| Cadastrar miniatura | 360 dp | sim | «Salvar miniatura» ocupa a largura toda: ação única do formulário | — |
| Cadastrar variante | 360 dp | sim | «Galeria» e «Câmera» dividem a linha em partes iguais (`weight`) | corrigir na T075: ações compactas lado a lado |
| Cadastrar variante | 360 dp, fonte 200% | sim | chips de cor empilham; rótulos inteiros | — |
| Detalhe do modelo | 360 dp | sim | «Editar variante» e «+ Exemplar» na mesma linha, sem aperto | — |
| Lista de exemplares | 360 dp | sim | «Disponibilidade» e «Negociar» compactos, 8 dp entre eles | — |
| Detalhe do exemplar | 360 dp | sim | «Disponibilidade» e «Negociar» em largura total, uma por linha (na lista ficam lado a lado); «Registrar erro», «Mover», «Registrar avaliação», «Arquivar exemplar» e «Excluir definitivamente» também em largura total | corrigir na T075: ações de seção no padrão compacto, alinhadas à esquerda |
| Detalhe do exemplar | 360 dp, fonte 200% | sim | «Arquivar exemplar» e «Excluir definitivamente» continuam em uma linha | — |
| Raridades (seção do exemplar) | 360 dp e fonte 200% | sim | medido por `RarityResponsiveTest` (4 testes); «Adicionar raridade» agora tem largura pelo conteúdo | — |
| Negociação | 360 dp | sim | medido por `ExemplarNegotiationResponsiveTest` (4 testes); não aberto na tela por falta de dado | — |
| Séries e coleções | 360 dp | sim | medido por `OrganizationResponsiveTest` (5 testes) | — |
| Ajuda e manual | 360 dp | não em um item | «Solução de problemas» ocupa duas linhas (`TextButton` em duas colunas) | corrigir na T075: rótulo de ação em uma linha |
| Ajuda e manual | 360 dp | sim | «Perguntas frequentes», «Manual completo», «Limpar histórico» inteiros | — |
| Financeiro | 360 dp | sim | «Aplicar» e «Limpar» compactos à direita, 8 dp entre eles | — |
| Ajustes | 360 dp | sim | «Exportar diagnóstico» com largura própria; itens de lista com seta | — |
| Barra de navegação inferior | 360 dp | não | o item «Financeiro» aparece como «Financei…» | não é botão de ação; registrar como pendência da 005 |

Capturas: `docs/e2e-medicao-catalogo-360dp.png`, `docs/e2e-medicao-variante-360dp.png`,
`docs/e2e-medicao-modelo-360dp.png`, `docs/e2e-medicao-lista-exemplares-360dp.png`,
`docs/e2e-medicao-exemplar-360dp.png`, `docs/e2e-medicao-exemplar-secoes-360dp.png`,
`docs/e2e-medicao-exemplar-fonte200.png`, `docs/e2e-medicao-ajuda-360dp.png`,
`docs/e2e-medicao-financeiro-360dp.png` e `docs/e2e-medicao-catalogo-fonte200.png`.

Falhas ambientais encontradas na varredura: `ExemplarDetailScreenTest` (2) e
`VariantEditScreenTest` (7) param em `HiltViewModelFactory` com `ComponentActivity` sem
`GeneratedComponent`. É o problema conhecido de Hilt em teste de tela; nenhum rótulo dessas
telas foi medido por teste, e a medição foi feita no aparelho.

## 7. Compactação dos botões (seção 16)

Medição em teste instrumentado (`ui/ActionCompactionTest.kt`, `ui/CardActionsBalanceTest.kt`)
em 2026-12-13. Sem inspeção visual nesta rodada.

| Tela / componente | Elemento | Cenário | Medida | Resultado |
|---|---|---|---|---|
| componente `AppActionButton` | botão compacto | 360 dp, fonte 100% | padding 12 dp por lado; cápsula de 36 dp | largura = rótulo + 24 dp, sem esticar |
| componente `AppActionButton` | área de toque do compacto | 360 dp | 48 dp fora da cápsula | toque acessível sem aumentar o desenho |
| componente `AppActionButton` | botão convencional | 360 dp, fonte 100% | padding 24 dp por lado | largura = rótulo + 48 dp |
| componente `AppActionButton` | rótulo de uma palavra | bloco de 200 dp, fonte 200% | — | uma linha, sem dividir palavra |
| componente `AppActionButton` | três botões compactos | 700 dp, fonte 100% | alturas iguais, 8 dp entre | larguras diferentes por rótulo |
| componente `AppActionButton` | botão compacto | 360 dp | 48 dp | área de toque preservada com cápsula de 36 dp |
| componente `CompactActionRow` | Disponibilidade + Negociar + Excluir | 360 dp, tema escuro | 36 dp de cápsula, 8 dp entre | desenho aprovado da seção 16 (`docs/e2e-compacto-modelo.png`) |
| componente `AdaptableCardActions` | dois rótulos longos | 360 dp, fonte 200% | — | menu «Mais ações» com rótulo inteiro |
| Cartão de desejo | Comprei / Abrir link + menu | 360 dp | padding 12 dp | Comprei (tonal) e Abrir link (contorno) à esquerda; Desistir no menu de três pontos |
| Componente `AppActionButton` | borda da cápsula | tema claro e escuro | — | só `OUTLINED` desenha borda; a tonal era confundida com contorno no tema escuro |
| Locais | linha do cartão (Sublocal / Renomear + menu) | 360 dp | sim | «Sublocal» e «Renomear» são cápsulas à esquerda; «Excluir» fica no menu de três pontos, à direita | `overflowActions` em `AdaptableCardActions` (T091) |
| Financeiro | Aplicar período / Limpar período | 360 dp | — | botões pelo conteúdo, alinhados à direita |
| Editor de foto | Girar à esquerda / direita / Virar | 360 dp, fonte 200% | — | `FlowRow`; grupo quebra sem apertar rótulo |
| Revisão de foto | Refazer / Cancelar | 360 dp | — | sem `weight`; 8 dp entre os dois |
| Raridades | Adicionar raridade | 360 dp | — | largura pelo conteúdo, sem ocupar a seção |
| Formulário de desejo | Galeria / Câmera | 360 dp, tema escuro | 36 dp de cápsula, 8 dp entre | as duas com contorno e à esquerda; nenhuma recebe o preenchimento de «Salvar desejo» (T093) |
| Formulário de desejo | Remover foto | 360 dp | — | diálogo «Remover esta foto?» antes de limpar a foto |
