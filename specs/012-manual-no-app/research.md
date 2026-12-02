# Research — Manual do Usuário integrado ao aplicativo (012)

**Data**: 2026-12-02 · **Fase 0** do `/speckit-plan`

Cada decisão abaixo resolve um ponto que a especificação deixou aberto («Pontos para o `/speckit-plan` confirmar» na checklist: formato do pacote, rotina de geração, escopo da ajuda rápida, mapa tela → tópico). O formato do pacote está detalhado em [`contracts/manual-package.md`](./contracts/manual-package.md); a marcação da fonte, em [`contracts/source-markup.md`](./contracts/source-markup.md).

---

## R-01 — Geração no build, em módulo JVM próprio, com saída no diretório de build

**Decisão**: novo módulo Gradle `:tools:manualgen` (`kotlin("jvm")`, sem dependência de Android) contendo o parser do manual e o escritor do pacote. A task `:app:generateManualHelp` (tipo `JavaExec`) roda o `main` desse módulo com `--source docs/manual --output app/build/generated/manual/assets/manual` e o módulo `:app` registra a saída como asset gerado: `android.sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/manual/assets"))`.

**Por quê**: a spec exige geração na compilação (FR-1012, D-02) e o projeto não tem processador de Markdown. Um módulo JVM separado dá três coisas de graça: teste unitário do parser em segundos (`./gradlew :tools:manualgen:test`), nenhuma classe de geração no APK, e nenhum acoplamento com Android/AGP. A saída em `build/` garante que o pacote nunca é versionado — não existe cópia manual para envelhecer (DG-01/DG-02).

**Alternativas consideradas**:
- *buildSrc / script Kotlin no `app/build.gradle.kts`*: sem testes próprios e com o parser dentro do build script, que fica sem cobertura.
- *Task `Exec` chamando script Python/Node*: cria dependência de runtime fora do JDK do Gradle (R.5) e quebra em ambiente sem Python.
- *Pacote gerado e **commitado** em `app/src/main/assets/manual`*: reintroduz o artefato que envelhece e exige a verificação de «desatualizado» mais frágil; só faria sentido se o manual não estivesse no mesmo repositório, e está.

**Consequência para FR-1012**: como o pacote é gerado antes de `mergeDebugAssets`/`mergeReleaseAssets` e o `inputs` da task são o manual, as capturas e o commit (`git describe`/`rev-parse`), não há artefato embarcável sem geração. A verificação de sincronização é feita **sobre o pacote empacotado, sem regenerar**: `:app:verifyManualHelp` lê `manifest.json` em `app/build/generated/manual/assets/manual/` e compara `manual.sha256` com o SHA-256 atual de `docs/manual/MANUAL_USUARIO_COMPLETO.md` e `stamp.commit` com `git rev-parse --short HEAD`, falhando em qualquer divergência; `ManualStampTest` faz a mesma comparação pelo asset empacotado no APK de teste. Regenerar é o conserto, não a condição da checagem — se a tarefa regenerasse antes de comparar, ela passaria sempre.

---

## R-02 — Metadados da fonte em comentário HTML por capítulo

**Decisão**: cada capítulo do manual ganha, logo depois do título, um bloco invisível:

```html
<!-- help
tela: catalog/variant/{modelId}
elementos:
  variant-series: Série
  variant-year: Ano
-->
```

O exemplo é do formato do bloco e do estado atual (R-13): nenhum capítulo usa `cobre` hoje, e `historico` só aparece com `true` no capítulo 7. A ausência de `tela`/`cobre` com `assunto: true` declara capítulo de assunto; `historico: true` marca o capítulo 7 (DG-03). O bloco não aparece no Markdown renderizado, no HTML nem no PDF.

**Por quê**: a spec pede marcação documental que não altere o texto lido (Assumptions «Marcação»), e comentário HTML é o único recurso do Markdown que é invisível em todos os renderizadores. Uma coluna nova na tabela de elementos seria visível ao leitor; um arquivo de metadados separado criaria a segunda fonte que a feature quer eliminar.

**Alternativas consideradas**: cabeçalho YAML (`---`), que aparece como texto em vários renderizadores e no PDF; tabela auxiliar no fim do capítulo, visível ao leitor.

---

## R-03 — Identificador estável de elemento pela rótulo da linha, validado na geração

**Decisão**: o mapa `elementos:` (R-02) associa **identificador estável** → **rótulo do elemento** exatamente como aparece na primeira coluna da tabela «Elementos da tela» do capítulo. A geração resolve cada identificador para a linha correspondente e emite o texto dessa linha (o que é/faz/resultado) na entrada de ajuda rápida; identificador cujo rótulo não existe na tabela falha a geração com o nome do capítulo e do identificador.

**Por quê**: FR-1029 exige identificador na fonte e proíbe texto no código; usar o rótulo como chave evita duplicar o texto explicativo e mantém a ajuda rápida derivada da mesma tabela que o leitor vê. Rótulo é estável o bastante porque é o nome do campo na interface (IV.1), e a validação pega qualquer renomeação na fonte.

**Alternativas consideradas**: identificador embutido em cada linha da tabela (visível na coluna); par campo → trecho em arquivo à parte (segunda fonte).

---

## R-04 — Formato do pacote: manifest + um JSON por tópico + figuras + índice de busca

**Decisão**: quatro partes, todas JSON/arquivo, lidas com `org.json` (plataforma Android — nenhuma dependência nova):

| Parte | Conteúdo |
|---|---|
| `manual/manifest.json` | esquema, versão declarada do manual, carimbo único (commit, data, sujo, sha256 da fonte), versão do app, grupos do índice, lista de tópicos (id, número, título, grupo, relações `tela`/`cobre`/`assunto`, contagem de blocos), lista de figuras (caminho, sha256, largura/altura) e contagem de capítulos históricos excluídos |
| `manual/topics/<nn>-<slug>.json` | um tópico: título, número, âncora, seções com blocos tipados (`paragraph`, `list`, `steps`, `table`, `figure`, `callout`), cada bloco com `id` estável, itens de FAQ/solução de problemas e elementos de ajuda rápida |
| `manual/figures/<arquivo>` | somente as capturas referenciadas por capítulos não históricos, com o **mesmo nome** do manual |
| `manual/search.json` | índice invertido normalizado: termo → pós-listagens `{tópico, bloco, campo}`, gerado na compilação |

**Por quê**: um JSON por tópico permite abrir capítulo em ~300 ms sem carregar os 3.388 linhas (NFR-1001), e o manifest evita N aberturas de arquivo no índice. O detalhamento (campos exatos, exemplo completo) está em `contracts/manual-package.md`.

**Alternativas consideradas**:
- *um único JSON com tudo* (~1,5 MB): decodificar o manual inteiro para abrir um capítulo gasta memória e tempo no aparelho.
- *embutir o Markdown e interpretar em tempo de execução*: exige parser no APK, não tem bloqueio de tipo, e a busca precisaria varrer o texto a cada tecla.
- *SQLite/Room para o conteúdo*: violaria FR-1035 (esquema do banco intocado) e não traria ganho para 35 capítulos.

---

## R-05 — Figuras copiadas como estão; tamanho medido, sem re-codificação no build

**Decisão**: a geração copia apenas as figuras referenciadas por capítulos não históricos, sem re-comprimir. As já ausentes/ilegíveis viram fallback em tempo de execução (FR-1019). O impacto no APK é medido com `assembleRelease` comparando `app-release.apk` antes/depois e registrado em `quickstart.md`.

**Por quê**: re-codificar para WebP no build exigiria biblioteca de imagem no classpath do Gradle (JNI ou Java puro), o que cai em R.5 (registrar dependência) e R.13 (impacto em build) sem necessidade demonstrada: o conjunto referenciado é subconjunto dos 7,8 MB atuais e a meta é 12 MB (NFR-1002). A spec foi ajustada a esta decisão (NFR-1002 e Assumption «Figuras» deixaram de falar em figuras otimizadas); o registro formal está em [`docs/adr-007-ajuda-embarcada.md`](../../docs/adr-007-ajuda-embarcada.md). Se a medição estourar, a spec manda revisar antes de concluir (SC-1013) — e aí a re-codificação entra como decisão nova, com ADR.

**Alternativas consideradas**: re-encode WebP com `webp-imageio`/`ImageIO` (dependência nova, comportamento variável por SO); pré-processamento manual das 69 capturas (passo humano que o build não reproduz).

---

## R-06 — Índice de busca gerado na compilação, consultado em memória na primeira abertura

**Decisão**: `search.json` (R-04) guarda termos já normalizados (minúsculas, sem acento) e pós-listagens por tópico/bloco. No app, `ManualSearchIndex` carrega o arquivo na primeira busca (lazy, `Mutex` para concorrência) e monta `Map<String, List<Posting>>` em memória; consulta de termo faz varredura de prefixo sobre as chaves ordenadas (o manual tem poucos milhares de termos), com debounce de 150 ms no ViewModel (FR-1028) e sem estado vazio intermediário.

**Por quê**: atende FR-1021–FR-1028 com resposta muito abaixo de 200 ms e sem tocar no banco da coleção (FR-1027, FR-1035). Normalização feita uma vez na geração significa que o aparelho não recalcula `Normalizer` para 35 capítulos a cada tecla; o mesmo normalizador é usado no termo digitado (caixa/acento iguais — SC-1006).

**Alternativas consideradas**: FTS do SQLite no banco da coleção (mudaria esquema e misturaria conteúdo de ajuda ao dado do colecionador); busca linear no texto em memória (simples, mas ~3.400 linhas por tecla e sem destaque por bloco).

---

## R-07 — Marcação do bloco encontrado e destaque sem alterar o texto

**Decisão**: cada bloco tem `id` determinístico (`<tópico>#<seção>#<índice>`); o resultado de busca carrega `topicId` + `blockId` e o app faz `LazyListState.scrollToItem` até o bloco, destacando as ocorrências por `buildAnnotatedString` sobre o texto do bloco (o texto em si vem do pacote, sem alteração).

**Por quê**: FR-1024/FR-1008 (SC-1008) exigem abrir no trecho; destacar em AnnotatedString mantém o conteúdo idêntico ao da fonte e não exige pré-marcação no JSON.

---

## R-08 — Histórico de leitura em DataStore próprio, 5 entradas, sem Room

**Decisão**: `ManualHistoryStore` (`app/.../feature/help/ManualHistoryStore.kt`) usa `DataStore<Preferences>` com arquivo `manual_history`, provido por um `@Singleton` novo em `di/PreferencesModule.kt` (mesmo padrão e mesmo dono único do arquivo adotados em 006 para `appearance`). Guarda uma lista serializada (JSON curto: `topicId`, `title`, `epochMillis`), no máximo 5, mais recente primeiro; limpar grava lista vazia. Nada entra no backup (D-06): é preferência local, fora do banco da coleção (FR-1035).

**Por quê**: seguir o padrão já existente evita segunda tecnologia de preferência (II.5, ADR-006) e o limite de 5 é aplicado na escrita, não na leitura (NFR-1008).

**Alternativas consideradas**: tabela Room (mudaria esquema/migração — proibido por FR-1035); `SavedStateHandle` (não sobrevive ao processo, NFR-1008).

---

## R-09 — Ajuda contextual resolvida pela rota atual, com `tela` > `cobre`

**Decisão**: o shell do app expõe por `CompositionLocal` (`LocalHelpContext`) o **padrão de rota** da tela atual, lido de `navController.currentBackStackEntry?.destination?.route`. `HelpResolver` (domínio de ajuda, testável em JVM) normaliza o padrão (remove query e valores de argumento) e consulta o manifest: `tela` → capítulo; senão `cobre` → capítulo-mãe no início; senão `null` (sem botão). O botão é um `HelpTopBarAction()` compartilhado, acrescentado à lista `actions` da barra superior existente de cada tela coberta.

**Por quê**: FR-1016a/D-08 exigem precedência fixa e nenhuma escolha por semelhança; a rota é a única chave que identifica o destino sem inventar estado por tela. Um componente único satisfaz II.5 e FR-1038 e evita 30 variações do mesmo ícone de ajuda.

**Alternativas consideradas**: cada tela passar seu `topicId` (30 pontos de configuração manual, com risco de divergir); casar por título da tela (aproximação proibida por D-08).

---

## R-10 — Ajuda rápida em folha modal, com o formulário intacto

**Decisão**: `HelpFieldButton(elementId)` (ícone de interrogação, 48 dp, rótulo semântico «Ajuda sobre <campo>») abre `HelpFieldSheet`, `ModalBottomSheet` cujo conteúdo vem de `manifest`/tópico do formulário: texto do elemento, regra de validação quando o capítulo a declara e exemplo quando existir. Como a folha é sobreposta ao formulário (mesma árvore Compose, sem navegação), valores, rolagem e foco permanecem (FR-1031); ao fechar, o foco volta ao campo (`FocusRequester`). Campo sem identificador na fonte simplesmente não recebe o botão (FR-1029).

**Por quê**: atende FR-1029–FR-1032 e NFR-1007 sem criar rota nova nem guardar rascunho do formulário; reaproveita `MediaDialogScaffold`/padrões de folha já existentes no módulo de UI.

**Alternativas consideradas**: diálogo modal (mais pesado, pior em paisagem com fonte 200%); navegar para o capítulo (perderia o formulário — o oposto do que a spec pede).

---

## R-11 — FAQ e solução de problemas derivadas na geração, agrupadas pelo grupo do índice

**Decisão**: a geração extrai as tabelas «Problemas comuns» (sintoma/causa/o que fazer) e as listas de «Mensagens e situações especiais» de cada capítulo não histórico, gera um item com `id`, texto e `blockId` de origem, e o app os apresenta nos dois modos (FAQ e solução de problemas) **sob o grupo do índice** do capítulo de origem (Clarifications 2026-12-02). Nenhum item é escrito no app.

**Por quê**: D-05 + decisão de clarificação; reaproveitar as tabelas garante que a FAQ não contradiga o capítulo e que o item leve ao ponto exato.

**Alternativas consideradas**: seção de FAQ escrita à mão no manual (segunda fonte, exige reescrever 35 capítulos); temas próprios por palavra-chave (taxonomia inventada, proibida pela clarificação).

---

## R-12 — Leitura adaptativa com lista-detalhe reaproveitando os componentes de janela

**Decisão**: a central usa `WindowSizeClassLocal` (já existente em `ui/components`) para escolher entre empilhamento (compacta) e lista-detalhe (média/expandida) com `FormColumn` limitando a largura de leitura; figuras usam `ItemThumbnail`/Coil com `AsyncImage` e altura máxima proporcional. Tema, tipografia e cores vêm do tema atual (VII.9).

**Por quê**: VII.2/V.10 exigem comportamento declarado por classe e verificação; reusar os componentes existentes cumpre II.5/VII.6 sem segunda linguagem visual.

---

## R-13 — Mapa tela → tópico inicial (30 destinos)

**Decisão**: o mapa parte da lista real de `Destination` (30 destinos) e da estrutura do manual, com os cinco capítulos de assunto e o capítulo histórico fora do mapa:

| Destino (padrão de rota) | Capítulo | Relação |
|---|---|---|
| `dashboard` | 5 Painel | tela |
| `catalog` | 6 Catálogo | tela |
| `catalog/create` | 8 Cadastro inicial | tela |
| `catalog/variant/{modelId}` | 9 Formulário de variante e primeiro exemplar | tela |
| `catalog/incomplete` | 10 Incompletos | tela |
| `catalog/model/{modelId}` | 11 Edição de modelo | tela |
| `catalog/model/{modelId}/detail` | **36 Tela do modelo (novo, DG-01)** | tela |
| `catalog/variant/{variantId}/edit` | 12 Edição de variante | tela |
| `exemplar/add/{variantId}` | 13 Adicionar exemplar | tela |
| `catalog/variant/{variantId}/exemplars` | 14 Lista de exemplares | tela |
| `exemplar/{exemplarId}` | 15 Detalhe do exemplar | tela |
| `catalog/collections` | 16 Coleções | tela |
| `collections/{collectionId}` | 17 Detalhe de coleção | tela |
| `collections/form` | 18 Formulário de coleção | tela |
| `catalog/series` | 19 Séries | tela |
| `catalog/barcode` | 20 Leitura de código de barras | tela |
| `duplicates` | 21 Duplicados | tela |
| `duplicates/{exemplarId}/negotiation` | 22 Negociação | tela |
| `wishlist` | 23 Lista de desejos | tela |
| `wishlist/form` | 24 Formulário de desejo | tela |
| `finance` | 25 Financeiro | tela |
| `locations` | 26 Localizações | tela |
| `locations/{locationId}` | 27 Conteúdo da localização | tela |
| `settings` | 28 Ajustes | tela |
| `settings/backup` | 29 Backup e restauração | tela |
| `settings/reports` | 30 Relatórios | tela |
| `settings/import` | 31 Importação | tela |
| `settings/data` | 32 Dados da coleção | tela |
| `settings/about` | 33 Sobre | tela |
| `settings/privacy` | 34 Privacidade | tela |

**Capítulos de assunto** (D-08): 1 Navegação principal, 2 Antes de começar, 3 Primeiros passos, 4 Estrutura do domínio, 35 Exemplo completo. **Histórico**: 7 Busca.

**Por quê**: cobre os 30 destinos do host de navegação exatamente uma vez, deixa 1–4 e 35 explícitos como assunto (não silenciosos) e acrescenta o capítulo 36 exigido por DG-01. O `cobre` fica reservado a telas que venham a existir sem capítulo próprio (por exemplo, folhas de seleção e etapas internas de um fluxo) — nenhuma hoje.

**Limitação registrada (achado I5)**: como nenhum destino usa `cobre` hoje, o ramo «capítulo-mãe abre no início» só é exercitado por fixture (T1030/T1034) até existir tela sem capítulo próprio; `HelpContextualCoverageTest` (T1049) passa a cobri-lo automaticamente quando o mapa ganhar a primeira linha `cobre`, e o validador (T1010) reprova `cobre` que cite rota inexistente ou já usada como `tela`.

---

## R-14 — Ajuda rápida inicial: capítulos 8, 9, 11, 12 e 13

**Decisão**: identificadores de elemento apenas nos capítulos dos formulários citados pela spec — 8 (fabricante, modelo, escala), 9 (variante + primeiro exemplar), 11 (edição de modelo), 12 (edição de variante) e 13 (adicionar exemplar). Os demais capítulos podem ganhar `elementos:` depois, sem mudança de código, porque o app resolve tudo pelo manifest.

**Por quê**: é o escopo da Assumption «Ajuda rápida — escopo inicial», e o formato do pacote já é genérico: ampliar é editar a fonte, não o app.
