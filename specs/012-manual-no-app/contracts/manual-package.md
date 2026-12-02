# Contrato — Pacote de ajuda embarcado

**Feature**: 012-manual-no-app · **Versão do formato**: `1` · **Gerado por**: `:tools:manualgen`

O pacote é **saída de build**, nunca versionado. Fica em `app/build/generated/manual/assets/manual/` e entra no APK pelo asset source set gerado (R-01). Todo texto aqui vem de `docs/manual/MANUAL_USUARIO_COMPLETO.md` (FR-1011): este contrato define **forma**, não conteúdo.

```text
manual/
├── manifest.json
├── topics/
│   ├── 05-painel.json
│   ├── 06-catalogo.json
│   ├── …
│   └── 36-tela-do-modelo.json
├── figures/
│   ├── 01-painel-vazio.png
│   └── …
└── search.json
```

---

## 1. `manifest.json`

```json
{
  "schema": 1,
  "manual": {
    "version": "0.1.0 (versionCode 1)",
    "declaredAt": "2026-11-28",
    "sha256": "9f1c…"
  },
  "stamp": {
    "commit": "85564c8",
    "date": "2026-12-02T14:07:11Z",
    "dirty": false
  },
  "app": { "versionName": "0.1.0", "versionCode": 1 },
  "excluded": { "historical": 1, "historicalChapters": ["7-busca"] },
  "groups": [
    { "id": "introducao", "title": "Introdução e primeiros passos", "order": 1,
      "topics": ["01-navegacao-principal", "02-antes-de-comecar", "03-primeiros-passos", "04-estrutura-do-dominio"] },
    { "id": "painel", "title": "Painel", "order": 2, "topics": ["05-painel"] }
  ],
  "topics": [
    {
      "id": "09-formulario-de-variante-e-primeiro-exemplar",
      "number": 9,
      "title": "Formulário de variante e primeiro exemplar",
      "group": "cadastro",
      "order": 9,
      "anchor": "9-formulario-de-variante-e-primeiro-exemplar",
      "relation": "tela",
      "screens": ["catalog/variant/{modelId}"],
      "covers": [],
      "subject": false,
      "blocks": 42,
      "figures": ["09-formulario-variante.png"],
      "hasQuickHelp": true
    }
  ],
  "figures": [
    { "path": "09-formulario-variante.png", "sha256": "ab12…", "bytes": 148223, "width": 1080, "height": 2280, "usedBy": ["09-formulario…"] }
  ],
  "search": { "terms": 8123 }
}
```

Regras:

| Campo | Regra |
|---|---|
| `schema` | inteiro; o app recusa pacote com valor diferente de `1` (erro de build, não de tela) |
| `manual.version` | **versão declarada** no cabeçalho da fonte, copiada como texto (FR-1010) |
| `manual.sha256` | SHA-256 do arquivo `MANUAL_USUARIO_COMPLETO.md` lido na geração |
| `stamp.commit` / `stamp.date` | `git rev-parse --short HEAD` e data do commit; `dirty: true` quando a árvore tinha alterações não commitadas. É o **carimbo único** de FR-1010/SC-1012. `:app:verifyManualHelp` **não regenera**: lê este valor no pacote empacotado e compara com `HEAD` e com o SHA-256 atual da fonte — divergência falha o build (ADR-007 §5) |
| `app.versionName` / `app.versionCode` | lidos de `versionName`/`versionCode` do módulo `:app` na geração; exibidos na central (FR-1010) |
| `excluded` | quantos e quais capítulos históricos ficaram fora (FR-1013) |
| `groups[].topics` | lista completa e ordenada; grupo sem tópico é erro de geração (FR-1005, SC-1003) |
| `topics[].relation` | `tela` \| `mãe` \| `assunto` (D-08) — derivada de `tela`/`cobre`/`assunto` da fonte |
| `topics[].screens` / `covers` | padrões de rota **normalizados** (sem query, argumento mantido como `{nome}`) |
| `topics[].subject` | `true` só para capítulo de assunto |
| `topics[].figures` | apenas as figuras deste tópico que existem em `figures/`; figura citada e ausente fica de fora do inventário e aparece como `missing` no tópico (regra 5) |
| `figures[].usedBy` | tópicos que a referenciam — permite descartar figura órfã antes de empacotar |

Invariantes verificadas na geração (falham o build):

1. todo destino coletado do código aparece em exatamente um `screens` ou `covers` (FR-1015, FR-1016a);
2. nenhum padrão aparece duas vezes, nem em `screens` e `covers` (FR-1016 d);
3. todo capítulo não histórico tem `relation` definida; `assunto` não tem `screens`/`covers` (FR-1016 b/e);
4. todo item de FAQ aponta para um `blockId` que existe no tópico;
5. figura citada e ausente do disco **não** falha a geração: o tópico a mantém em `figures[]` com `missing: true` e **sem** arquivo em `figures/`; o app renderiza o marcador neutro com a legenda (FR-1019). A existência no disco e o registro da pendência em `LIMITACOES_DOCUMENTACAO.md` são regra da **fonte** (`contracts/source-markup.md` §3) e não se repetem aqui — este contrato descreve só a forma do pacote (achado A3: regra única);
6. toda referência `#âncora` do texto resolve para um tópico ou seção do pacote (NFR-1006).

---

## 2. `topics/<nn>-<slug>.json`

```json
{
  "id": "09-formulario-de-variante-e-primeiro-exemplar",
  "number": 9,
  "title": "Formulário de variante e primeiro exemplar",
  "anchor": "9-formulario-de-variante-e-primeiro-exemplar",
  "intro": [
    { "id": "09#intro#0", "kind": "paragraph", "text": "Tela de cadastro de uma variante…" }
  ],
  "sections": [
    {
      "id": "finalidade",
      "title": "Finalidade",
      "anchor": "finalidade",
      "blocks": [
        { "id": "09#finalidade#0", "kind": "paragraph", "text": "…" }
      ]
    },
    {
      "id": "elementos",
      "title": "Elementos da tela",
      "anchor": "elementos-da-tela",
      "blocks": [
        {
          "id": "09#elementos#0",
          "kind": "table",
          "header": ["Elemento", "Tipo", "Onde fica", "O que faz", "Resultado"],
          "rows": [["**Série**", "campo", "2ª linha", "série do fabricante", "texto livre"]]
        }
      ]
    },
    {
      "id": "problemas",
      "title": "Problemas comuns",
      "anchor": "problemas-comuns",
      "blocks": [
        { "id": "09#problemas#0", "kind": "table",
          "header": ["Sintoma", "Causa provável", "O que fazer"],
          "rows": [["Série em branco", "campo opcional não preenchido", "preencha se souber"]] }
      ]
    }
  ],
  "figures": [
    { "id": "09#fig#1", "path": "09-formulario-variante.png", "alt": "Formulário de variante",
      "caption": "Figura 9.4 — Formulário de variante" }
  ],
  "faq": [
    { "id": "09#problemas#0#0", "kind": "problema", "question": "Série em branco",
      "answer": "campo opcional não preenchido — preencha se souber", "blockId": "09#problemas#0",
      "group": "cadastro", "topicId": "09-formulario-de-variante-e-primeiro-exemplar" }
  ],
  "elements": [
    { "id": "variant-series", "label": "Série", "text": "**Série** — série do fabricante.",
      "rule": "opcional; texto livre", "example": "Mainline 2023", "blockId": "09#elementos#0" }
  ]
}
```

### Blocos

| `kind` | Campos | Renderização |
|---|---|---|
| `paragraph` | `text` (inline Markdown limitado: `**negrito**`, `*ênfase*`, `` `código` ``, links internos) | parágrafo |
| `list` | `items` (lista de textos), `ordered` (bool) | lista |
| `steps` | `items` (lista de textos) | lista numerada com passo |
| `table` | `header`, `rows` (matriz de textos inline) | tabela; em compacta, colunas viram linhas de rótulo/valor quando houver mais de 3 colunas |
| `figure` | `path`, `alt`, `caption`, `figureId`, `missing` (bool) | figura com legenda e descrição; `missing: true` quando o arquivo não existe no disco e o app mostra o marcador neutro |
| `callout` | `text`, `tone` (`info` \| `attention`) | bloco destacado do próprio texto do manual; não existe callout de «capítulo histórico»: o capítulo histórico é excluído do pacote (FR-1013), logo não há bloco a marcar (achado I6) |

`blockId` = `<nn>#<seção>#<índice>`; é estável enquanto a ordem do capítulo não mudar e é o que a busca e a ajuda rápida usam para abrir no ponto (FR-1024, SC-1008). A geração falha se dois blocos do mesmo tópico tiverem o mesmo `id`.

### `elements` (ajuda rápida)

| Campo | Regra |
|---|---|
| `id` | identificador estável vindo do mapa `elementos:` do capítulo (R-03) |
| `label` | rótulo do elemento como aparece na tabela |
| `text` | texto da linha da tabela (o que é/faz/resultado) — sem invenção (FR-1030) |
| `rule`, `example` | preenchidos **só** quando o capítulo traz regra de validação ou exemplo para aquele elemento; `null` caso contrário |
| `blockId` | bloco da tabela de elementos a que a linha pertence |

`elements` só existe em capítulos de formulário (R-14). `manifest.topics[].hasQuickHelp` é `true` quando `elements` não está vazio.

---

## 3. `search.json`

```json
{
  "schema": 1,
  "normalization": "lower+strip-diacritics+hyphen-split",
  "terms": {
    "serie":  [["09-formulario…", "09#elementos#0", 0], ["11-edicao-de-modelo", "11#elementos#0", 1]],
    "frete":  [["15-detalhe-do-exemplar", "15#regras#2", 0]]
  }
}
```

- Chave: termo normalizado (minúsculo, sem acento, tokens de 2 a 40 caracteres; hífen e pontuação separam tokens).
- Postagem: `[topicId, blockId, títuloDoBloco]` com `1` quando o termo aparece no título da seção e `0` no corpo — o app ordena títulos primeiro e depois por número de ocorrências (calculado em memória sobre o bloco).
- `terms` cobre títulos, corpo, títulos de seção, itens de problemas comuns e itens de FAQ dos capítulos não históricos (FR-1026). Nada do capítulo 7 aparece aqui (FR-1013).
- Prefixo é resolvido no app por varredura das chaves ordenadas (R-06); não há entradas curinga no arquivo.

---

## 4. Regras de tamanho e empacotamento

| Item | Limite / regra |
|---|---|
| Pacote total | meta ≤ 12 MB no APK (NFR-1002), medido em `quickstart.md` |
| `manifest.json` | ≤ 400 KB (35 tópicos + 69 figuras) |
| Um tópico | ≤ 120 KB |
| `search.json` | ≤ 800 KB |
| Figuras | só as referenciadas por capítulos não históricos, com o nome original (R-05) |
| Texto | UTF-8 sem BOM; JSON com chaves ordenadas para a saída ser determinística |
| Determinismo | mesma fonte + mesmo commit ⇒ mesmos bytes: não há horário de relógio no pacote (`stamp.date` é a data do commit), o que permite comparação byte a byte e verificação por hash |
