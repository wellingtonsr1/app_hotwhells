# Contrato — Marcação da fonte

**Feature**: 012-manual-no-app · **Fonte**: `docs/manual/MANUAL_USUARIO_COMPLETO.md` · **Consumidor**: `:tools:manualgen`

A marcação é **documental**: vive em comentários HTML, não aparece no Markdown renderizado, no HTML do PDF nem na leitura humana. Nenhuma palavra do texto existente muda por causa dela (Assumption «Marcação»).

---

## 1. Bloco `help` por capítulo

Posição: imediatamente depois da linha de título do capítulo (`# 9. Formulário de variante…`) e antes da citação de contexto (`> **Tela**: …`).

### 1.1 Capítulo de tela

```html
<!-- help
tela: catalog/variant/{modelId}
-->
```

### 1.2 Capítulo que também cobre telas sem capítulo próprio

```html
<!-- help
tela: catalog
cobre: catalog/{rota-sem-capitulo}
-->
```

O bloco acima é **exemplo de formato**, não do estado atual: no mapa de R-13 todo destino do host de navegação tem `tela` e nenhum capítulo usa `cobre`, por isso a rota do exemplo é um marcador e não uma rota real. Na fonte, `cobre` só recebe rotas que existam no host (regra 5) e que **não** sejam `tela` de outro capítulo (regra 4): repetir `catalog/collections` ou `catalog/series`, por exemplo, seria erro de duplicidade, porque são `tela` dos capítulos 16 e 19.

### 1.3 Capítulo de assunto

```html
<!-- help
assunto: true
-->
```

### 1.4 Capítulo histórico

```html
<!-- help
assunto: true
historico: true
-->
```

### Campos

| Campo | Obrigatório | Valores | Regra |
|---|---|---|---|
| `tela` | não | padrão de rota do host de navegação, um só | relação principal (D-08) |
| `cobre` | não | lista separada por vírgula, zero ou mais | telas sem capítulo próprio (D-08) |
| `assunto` | não | `true` | vale **somente** sem `tela` e sem `cobre` (FR-1016 e) |
| `historico` | não | `true` | capítulo excluído do app (FR-1013); hoje só o capítulo 7 |
| `elementos` | não | mapa `identificador: Rótulo` em linhas indentadas | ajuda rápida (R-03, §2) |

### Regras de validação (a geração falha com capítulo e linha)

1. todo capítulo não histórico do documento tem um bloco `help`;
2. o capítulo tem `tela`, `cobre` ou `assunto: true` — nunca nenhum;
3. `assunto: true` não convive com `tela`/`cobre`;
4. cada destino aparece em no máximo um `tela` e em no máximo um `cobre`, em todo o documento;
5. todo padrão de rota declarado existe no host de navegação (a lista vem do código, R-05 do `research.md`) — nome de destino que não existe é erro, não aviso;
6. `elementos:` só em capítulo com `tela` (formulário), e cada Rótulo precisa existir na primeira coluna da tabela «Elementos da tela» daquele capítulo;
7. identificadores em `elementos:` são `kebab-case`, únicos no documento e estáveis entre gerações.

---

## 2. `elementos:` — ajuda rápida

```html
<!-- help
tela: catalog/variant/{modelId}
elementos:
  variant-series: Série
  variant-year: Ano
  exemplar-condition: Condição
-->
```

- A chave é o **identificador** que o código do formulário referencia (`HelpFieldButton(elementId = "variant-series")`); o valor é o rótulo exato da tabela.
- O texto exibido vem da linha da tabela; `regra` e `exemplo` só são preenchidos quando o capítulo declara, respectivamente, uma regra em «Regras e validações» que cite o elemento e um exemplo que o mencione — caso contrário ficam nulos (FR-1030).
- Identificador presente na fonte e ausente no código (ou vice-versa) é divergência: a geração lista os identificadores do pacote e um teste JVM confere que todo identificador usado em `HelpFieldButton` existe no pacote (FR-1029).

---

## 3. Âncoras e figuras

| Item | Situação atual | Regra do contrato |
|---|---|---|
| Âncoras | `#9-formulario-de-variante-e-primeiro-exemplar` (slug GitHub) | a geração produz o mesmo slug em `anchor`; link interno que não resolve é erro (NFR-1006) |
| Figuras | `<figure><img src="capturas/…"><figcaption>…</figcaption></figure>` dentro de `<div class="fig-row">` | a geração lê `src`, `alt` e `figcaption`; figura sem `alt` é erro (FR-1019) |
| Figuras ausentes | `LIMITACOES_DOCUMENTACAO.md` | se a figura não existe no disco, o tópico registra o fallback e a geração não falha (o app mostra o marcador neutro) |
| Texto alternativo | toda `<img>` tem `alt` descritivo | `alt` é obrigatório e não vazio: figura sem `alt` (ou com `alt` em branco) é erro de geração com capítulo, linha e `src` (FR-1019) |
| Sumário | lista manual de 35 links no início | ignorado na geração: o índice do app vem dos grupos do manifest (D-07) |

---

## 4. Estrutura de capítulo que a geração espera

O parser reconhece `# N. Título` para capítulo e `### Título` para seção, exatamente como o manual já usa. Seções conhecidas e seu destino:

| Seção no manual | Uso no app |
|---|---|
| `Finalidade`, `Como acessar`, `Como utilizar`, `Exemplos`, `Dicas`, `Identificação visual` | seções do tópico (FR-1014) |
| `Elementos da tela` | tabela do tópico + base da ajuda rápida |
| `Regras e validações` | seção; alimenta `elements[].rule` |
| `Mensagens e situações especiais` | itens de «Solução de problemas» |
| `Problemas comuns` | itens de «Solução de problemas» e «Perguntas frequentes» (D-05) |
| `Assuntos relacionados` | seção com links internos verificados |

Seção desconhecida não é descartada: entra como seção genérica com o título original (FR-1014 exige omitir apenas as ausentes, nunca inventar). Seção presente e vazia gera erro de geração — títulos vazios são proibidos por FR-1014.
