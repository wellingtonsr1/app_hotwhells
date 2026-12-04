# Contrato — Sumário no pacote de ajuda

**Feature**: 013-manual-navegacao-inteligente · **Pacote da spec 012** · **Esquema**: `1` (campo aditivo)

Este contrato estende [`specs/012-manual-no-app/contracts/manual-package.md`](../../012-manual-no-app/contracts/manual-package.md)
sem alterar o conteúdo do manual. O gerador `:tools:manualgen` publica as seções de cada tópico no
`manifest.json`; o app monta o sumário inteiro com uma única leitura do manifest.

---

## 1. Campo novo em `manifest.json > topics[]`

```json
{
  "id": "09-formulario-de-variante-e-primeiro-exemplar",
  "number": 9,
  "title": "Formulário de variante e primeiro exemplar",
  "group": "acervo",
  "order": 9,
  "anchor": "9-formulario-de-variante-e-primeiro-exemplar",
  "relation": "tela",
  "screens": ["catalog/variant/{modelId}"],
  "covers": [],
  "subject": false,
  "blocks": 42,
  "figures": ["09-formulario-variante.png"],
  "hasQuickHelp": true,
  "sections": [
    { "id": "finalidade", "title": "Finalidade", "anchor": "finalidade" },
    { "id": "acesso", "title": "Como acessar", "anchor": "como-acessar" },
    { "id": "elementos", "title": "Elementos da tela", "anchor": "elementos-da-tela" }
  ]
}
```

| Campo | Tipo | Regra |
|---|---|---|
| `sections` | array | ordenado na mesma sequência do `topics/<id>.json > sections[]`; pode ser vazio |
| `sections[].id` | string | igual ao `id` da seção no JSON do tópico; único dentro do tópico |
| `sections[].title` | string | igual ao título da seção; não vazio |
| `sections[].anchor` | string | igual ao `anchor` da seção no JSON do tópico; não vazio |

Compatibilidade:

- `schema` continua `1`; um leitor antigo ignora o campo, e o leitor novo trata ausência como
  lista vazia.
- O pacote é sempre gerado e embarcado na mesma compilação; não há cenário de manifest com seções
  e tópico sem as mesmas seções em execução, mas a geração verifica a igualdade para falhar cedo.

---

## 2. Regras de geração (falham o build)

1. Todo tópico não histórico emite `sections` na ordem exata de `parseContent(...).sections`.
2. `sections[].id`, `title` e `anchor` são copiados do `Section` já gerado — nenhuma transformação
   nova e nenhuma seção sintética.
3. Dois tópicos não podem compartilhar `id` de tópico; duas seções do mesmo tópico não podem
   compartilhar `id`.
4. O array não pode conter seção com título vazio.
5. O tamanho do manifest continua ≤ 400 KB (contrato 012 §4). O acréscimo esperado é de ~20–40 KB
   para 363 seções; a verificação mede o arquivo gerado.
6. O hash da fonte (`manual.sha256`) e o carimbo (`stamp`) continuam sendo os da spec 012; esta
   feature não altera o texto do manual.
7. O determinismo continua: mesma fonte + mesmo commit ⇒ mesmos bytes, incluindo `sections`.

---

## 3. Consumo no app

```kotlin
public data class HelpSectionSummary(
    public val id: String,
    public val title: String,
    public val anchor: String,
)

public data class HelpTopicSummary(
    // campos da spec 012…
    public val sections: List<HelpSectionSummary> = emptyList(),
)
```

- `HelpJson.manifest` lê `sections` com `optJSONArray`, aceitando ausência; cada item exige `id` e
  `title`, e `anchor` pode cair para o `id` se ausente (defesa contra pacote antigo).
- O sumário usa `manifest.topics[].sections`; **não** abre `topics/<id>.json` para desenhar a
  árvore. O JSON do tópico só é aberto ao entrar no capítulo, como hoje.
- A posição salva valida `sectionId` contra essa lista; se não existir, abre no início do capítulo.

---

## 4. Invariantes verificadas em teste

| Invariante | Teste |
|---|---|
| Manifest e JSON do tópico têm as mesmas seções, na mesma ordem | `:tools:manualgen:test` (`ManifestSectionsTest`) |
| Seções sem título/âncora são recusadas | `:tools:manualgen:test` |
| Manifest sem `sections` é lido como lista vazia | `:app:testDebugUnitTest` (`AssetManualContentRepositoryTest`) |
| Manifest com `sections` popula `HelpTopicSummary.sections` | `:app:testDebugUnitTest` |
| Nenhuma seção do manual fica fora do manifest | `:tools:manualgen:test` + verificação de contagem contra a fonte |
| Manifest gerado continua ≤ 400 KB | `:tools:manualgen:test` / `verifyManualHelp` |
| Hubs, busca, FAQ e ajuda contextual não dependem de `sections` | suíte existente da spec 012 verde |
