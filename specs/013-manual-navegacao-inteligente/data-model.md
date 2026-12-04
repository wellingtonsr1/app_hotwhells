# Modelo de dados — Navegação inteligente do Manual Completo (013)

**Fase 1** · Nenhuma entidade nova em banco. O conteúdo continua vindo do pacote gerado no build;
a única gravação nova é uma preferência local no DataStore já usado pela ajuda. Room, migrações,
backup, importação, relatórios e dados da coleção permanecem intocados (FR-2038).

---

## 1. Entidades de leitura (derivadas do pacote)

### 1.1 `HelpSectionSummary` — seção publicada no manifest

| Campo | Tipo | Origem | Regra |
|---|---|---|---|
| `id` | String | `Section.id` da fonte (`finalidade`, `acesso`, `utilizar`, `elementos`, `regras`, `problemas`, …) | único dentro do tópico; usado na rota e na posição salva |
| `title` | String | `### Título` do manual | não vazio; exibido como está |
| `anchor` | String | slug do título | igual à âncora do tópico (`topics/<id>.json > sections[].anchor`) |

Relação: `ManualManifest.topics[] 1 → N HelpSectionSummary`. O JSON completo do tópico continua
sendo a fonte dos blocos; o resumo existe só para desenhar o sumário e validar a posição salva.
`HelpTopicSummary.sections` é `emptyList()` quando o campo está ausente (pacote antigo).

### 1.2 `HelpTocEntry` — item exibido na árvore (não persistido)

| Campo | Tipo | Regra |
|---|---|---|
| `kind` | `GROUP` \| `TOPIC` \| `SECTION` | define o recuo e a semântica |
| `id` | String | id do grupo, do tópico ou da seção |
| `title` | String | título editorial; para tópico, prefixado pelo número na apresentação |
| `parentId` | String? | tópico para uma seção; grupo para um tópico; `null` para grupo |
| `expanded` | Boolean | só para `GROUP`/`TOPIC`; derivado do estado de expansão |
| `current` | Boolean | `true` no tópico/seção em leitura |
| `enabled` | Boolean | `false` só para item sem destino (não deve existir; a geração falha antes) |

Construído em memória a partir de `ManualManifest.groups` + `topics` + `sections`; a ordem é a do
manifest (grupos por `order`, tópicos por `order`). Não é serializado.

### 1.3 `ChapterItem` — item da lista do capítulo (não persistido)

Contêiner: `HelpChapterItems`.

| Variante | Conteúdo | Chave estável |
|---|---|---|
| `Title` | título e número do tópico | `title` |
| `IntroBlock` | `HelpBlock` da introdução | id do bloco |
| `SectionHeader` | `sectionId`, título | `section-<id>` |
| `Block` | `sectionId`, `HelpBlock` | id do bloco |

`sectionItemIndex(topic, sectionId): Int?` devolve o índice do `SectionHeader`; o índice 0 é o
título e o 1 a introdução. `sectionAt(itemIndex, items): String?` devolve a seção do item visível
(`null` para título/introdução).

### 1.4 `ReaderPosition` — posição exibida (derivada, não persistida)

| Campo | Tipo | Regra |
|---|---|---|
| `topicId` | String | tópico aberto |
| `chapterPosition` | Int | 1-based na ordem de leitura (`ordered.indexOf + 1`) |
| `totalChapters` | Int | total de tópicos não históricos do manifest |
| `percent` | Int | `round(chapterPosition / totalChapters * 100)`, 0 quando total = 0 |
| `sectionId` | String? | seção visível; `null` na introdução |
| `sectionTitle` | String? | título da seção visível; na interface, `null` vira «Introdução» |
| `previousTopicId` | String? | `null` no primeiro |
| `nextTopicId` | String? | `null` no último |
| `fromRoute` | String? | rota de origem, lida de `RouteArgs.FROM` |

Invariantes: `1 ≤ chapterPosition ≤ totalChapters` quando há tópicos; `percent ∈ [0, 100]`;
`sectionId`, quando presente, existe em `topic.sections` e em `manifest.topics[].sections`.

---

## 2. Entidade persistida nova (preferência local)

### 2.1 `StoredReadingPosition` — `manual_last_position`

| Campo | Tipo | Regra |
|---|---|---|
| `topicId` | String | obrigatório; validado contra o manifest na leitura |
| `sectionId` | String? | opcional; se não existir mais, cai no início do capítulo |
| `updatedAt` | Instant (ISO-8601) | data da última gravação; usada só para desempate/diagnóstico |

Armazenamento: `DataStore<Preferences>` já existente, arquivo `manual_history`, chave
`manual_last_position` (String JSON). **Não** entra no banco da coleção, no backup, na importação,
nos relatórios ou em qualquer sincronização.

Serialização:

```json
{"topicId":"15-detalhe-do-exemplar","sectionId":"regras","updatedAt":"2026-12-03T18:20:11Z"}
```

Leitura tolerante: JSON inválido, campo vazio, `sectionId` inexistente ou `topicId` desconhecido
não derrubam a ajuda. `sectionId` inválido é descartado e o capítulo abre no início; `topicId`
inválido faz a ação de retomar não aparecer.

Assinatura: `validateReadingPosition(position, manifest): StoredReadingPosition?` devolve `null`
para `topicId` ausente/ilegível, uma cópia com `sectionId = null` para seção inexistente e a
posição original quando tudo existe.

### 2.2 Entidade existente `HistoryEntry` (inalterada)

`topicId`, `title`, `readAt`; até 5, mais recente primeiro. A nova posição é **complementar** à
lista, mas a central as apresenta juntas: «Continuar leitura» é o primeiro item da seção
«Continuar de onde parei» e os capítulos restantes continuam abaixo, sem repetir o mesmo tópico.
A mesma ação de limpeza apaga as duas (clarificação Q2).

### 2.3 Transições

```text
(nenhuma posição) --abrir capítulo/seção--> {topicId, sectionId}
{topicId A, sectionId X} --rolar para Y--> {topicId A, sectionId Y}   (após ~300–400 ms)
{topicId A} --próximo--> {topicId B, sectionId null}                   (capítulo abre no início)
{topicId A, sectionId X} --sumário/seção--> {topicId B, sectionId Z}
{topicId A, sectionId X} --«Início»--> posição preservada; central aberta
{topicId A, sectionId X} --limpar histórico--> (nenhuma posição) + lista vazia
```

Gravação: somente quando o capítulo abre ou a seção visível muda; o atraso é cancelado se a
seção mudar antes de gravar. Leitura no início da central (`HelpHistoryViewModel.refresh`).

---

## 3. Estruturas de navegação (não persistidas)

### 3.1 `HelpTopicRoute` (argumentos)

| Argumento | Obrigatório | Uso |
|---|---|---|
| `topicId` | sim | tópico a abrir |
| `blockId` | não | ponto aberto pela busca/FAQ (mantido) |
| `sectionId` | não (novo) | seção escolhida no sumário; ignorado se não existir |
| `entry` | não | `start` para capítulo-mãe no início (mantido) |
| `from` | não | rota de origem; carregada adiante em toda troca de capítulo |

Precedência de rolagem ao abrir: `blockId` > `sectionId` > `entry=start` > início do capítulo.

### 3.2 `HelpDestination`

`topicId`, `blockId?`, `sectionId?` — payload canônico de navegação do sumário, da busca e da FAQ.
Na central, selecionar um tópico troca o painel; selecionar uma seção troca o tópico e rola até a
seção. No leitor, a seleção substitui o capítulo atual (R-02). `blockId` tem precedência sobre
`sectionId` (contrato `manual-navigation-ui` §1.2).

---

## 4. Validações derivadas dos requisitos

| Regra | Requisito |
|---|---|
| Todo tópico do manifest tem `sections` na ordem do JSON do tópico e ids únicos | FR-2002, FR-2006, NFR-2004 |
| Seção publicada tem `id`, `title` e `anchor` não vazios; âncora existe no tópico | contrato do pacote, NFR-2004 |
| Nenhum grupo/capítulo/seção vazio aparece no sumário | FR-2008 |
| `chapterPosition` e `percent` derivados da ordem do manifest; primeiro = 3%, último = 100% | FR-2013, clarificação Q4 |
| Seção atual existe no tópico ou é `null` (introdução) | FR-2013 |
| Posição salva é validada contra o manifest ao abrir a central | FR-2025–FR-2028 |
| Limpar histórico apaga lista e posição | FR-2029, clarificação Q2 |
| Nenhum texto de manual é adicionado a `strings.xml`; só rótulos/estados | FR-2037, FR-2038 |
| Nenhuma associação `screens`/`covers` é alterada | FR-2017–FR-2024 |

---

## 5. O que **não** muda

`core:domain`, `core:data`, Room, DAOs, migrações, backup, importação, relatórios, telas de
negócio, `bottomTabs`, `applicationId`, `versionName`/`versionCode`, `manifest.topics[].screens`,
`manifest.topics[].covers`, `manifest.topics[].relation`, `HelpResolver` e os metadados `help` da
fonte. O módulo `:tools:manualgen` só acrescenta o resumo de seções ao manifest.
