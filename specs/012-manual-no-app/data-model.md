# Modelo de dados — Manual do Usuário integrado ao aplicativo (012)

**Fase 1** · Nenhuma entidade é persistida em banco: o conteúdo é asset gerado no build e só o histórico de leitura é gravado, em `DataStore`. O esquema do Room, as migrações e o backup ficam intocados (FR-1035).

---

## 1. Entidades do pacote (somente leitura)

### ManualManifest

| Campo | Tipo | Origem | Regra |
|---|---|---|---|
| `schema` | Int | gerador | deve ser `1`; outro valor é erro de pacote |
| `manualVersion` | String | cabeçalho do manual | exibido como «versão declarada» (FR-1010) |
| `manualSha256` | String | hash do arquivo fonte | prova de derivação (SC-1012) |
| `commit` / `commitDate` / `dirty` | String / Instant / Boolean | git na geração | carimbo único de geração (FR-1010) |
| `appVersionName` / `appVersionCode` | String / Int | build do `:app` | exibidos junto do carimbo |
| `groups` | List\<HelpGroup\> | D-07 | todo grupo tem ≥ 1 tópico |
| `topics` | List\<TopicSummary\> | capítulos não históricos | ordem de leitura |
| `figures` | List\<FigureEntry\> | capturas referenciadas | nome, sha256, bytes, dimensões, tópicos que a usam |
| `excludedHistorical` | Int + lista de ids | capítulos com `historico: true` | ≥ 0; hoje 1 |

### HelpGroup

`id`, `title`, `order`, `topicIds` (não vazio).

### TopicSummary / HelpTopic

| Campo | Tipo | Regra |
|---|---|---|
| `id` | String (`<nn>-<slug>`) | único |
| `number`, `title`, `anchor` | Int, String, String | `anchor` = slug do manual |
| `groupId`, `order` | String, Int | posição no índice e na leitura sequencial |
| `relation` | enum `TELA` \| `MAE` \| `ASSUNTO` | derivada de `tela`/`cobre`/`assunto` (D-08) |
| `screens`, `covers` | List\<String\> (padrões de rota) | vazios conforme a relação |
| `sections` | List\<HelpSection\> | na ordem do manual, sem seção vazia |
| `figures` | List\<FigureBlock\> | só as que existem no pacote |
| `faqItems` | List\<FaqItem\> | derivados de D-05 |
| `elements` | List\<ElementHelp\> | só em capítulos de formulário |

### HelpSection / HelpBlock

`HelpSection` = `id`, `title`, `anchor`, `blocks`. `HelpBlock` = `id` (`<tópico>#<seção>#<índice>`), `kind` (`PARAGRAPH`, `LIST`, `STEPS`, `TABLE`, `FIGURE`, `CALLOUT`), texto/matriz conforme o kind, e referências de inline (negrito/ênfase/código/links internos já resolvidos para `topicId`).

### ElementHelp (ajuda rápida)

`id` (identificador estável da fonte), `label`, `text`, `rule: String?`, `example: String?`, `blockId`. Invariante: `id` referencia um destino com `relation = TELA` e existe em `SourceElementId` usado pelo código (validado em teste).

### FaqItem

`id`, `kind` (`PROBLEMA` \| `MENSAGEM`), `question`, `answer`, `blockId`, `topicId`, `group` — o grupo é o do tópico de origem (Clarifications 2026-12-02, FR-1009).

### SearchIndex / Posting

`term` normalizado → `Posting(topicId, blockId, inTitle: Boolean)`. Índice carregado uma vez em memória (R-06); não é persistido.

### Mapa tela → tópico (derivado, não persistido em banco)

Construído na abertura da central a partir de `topics[].screens`/`covers`:

| Relação | Origem | Escolha da ajuda contextual |
|---|---|---|
| principal | `screens` | abre o tópico no início |
| mãe | `covers` | abre o tópico no início, marcado como capítulo-mãe |
| — | nenhuma das duas | sem botão de ajuda; verificação de build falha (FR-1016) |

Invariantes: cada padrão de rota aparece no máximo uma vez no mapa; nenhum padrão aparece em `screens` e `covers`; tópico `ASSUNTO` não aparece no mapa.

---

## 2. Entidade persistida (a única)

### Histórico de leitura — `ManualHistory`

| Campo | Tipo | Regra |
|---|---|---|
| `entries` | lista ordenada de `HistoryEntry` | no máximo **5**; mais recente primeiro |
| `HistoryEntry.topicId` | String | existente no manifest; id desconhecido é descartado na leitura |
| `HistoryEntry.title` | String | título do tópico no momento da leitura |
| `HistoryEntry.readAt` | Long (epoch millis) | para ordenar e exibir |

Persistência: `DataStore<Preferences>`, arquivo `manual_history`, chave única `history_json` com a lista serializada. Escrita: `recordRead(topicId)` remove duplicata do mesmo tópico, insere no início, corta em 5; `clearHistory()` grava lista vazia.

Fora do escopo, por decisão (D-06): não entra no banco da coleção, não entra no pacote de backup, não é exportado, é apagado ao limpar os dados do app.

Transições:

```text
(vazio) --recordRead--> [A] --recordRead(B)--> [B, A] --recordRead(A)--> [A, B]
[A, B, C, D, E] --recordRead(F)--> [F, A, B, C, D]      (descarta o mais antigo)
[A, B] --clear--> (vazio)
```

---

## 3. Validações derivadas dos requisitos

| Regra | Requisito |
|---|---|
| Pacote com `schema` desconhecido não é exibido; erro com código no log | V.6, contrato §1 |
| Todo destino do host aparece em exatamente um `screens`/`covers` | FR-1015, FR-1016 |
| `ASSUNTO` sem `screens`/`covers`; `historico` fora do manifest de tópicos | FR-1013, FR-1016 e |
| Bloco com `id` único por tópico; link interno sempre resolve | NFR-1006 |
| `ElementHelp.text` nunca vazio e sempre proveniente de linha da tabela | FR-1030 |
| Histórico ≤ 5 e sobrevive ao processo | NFR-1008 |
| Nenhum texto de manual em `strings.xml` (só rótulos de interface) | FR-1011, FR-1037 |

---

## 4. O que **não** muda

`core:domain`, `core:data`, esquema Room, migrações, DAOs, backup, importação, relatórios, `applicationId`, `versionName`/`versionCode` e `bottomTabs`. O módulo novo `:tools:manualgen` não entra no APK.
