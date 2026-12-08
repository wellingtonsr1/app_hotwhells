# Contrato — Preparação do termo de busca

**Feature**: 019 · **Data**: 2026-12-08

## 1. Entrada e saída

| Item | Regra |
|---|---|
| Entrada | Texto digitado pelo usuário (pode ser vazio, com acentos, separadores ou operadores) |
| Saída | Termo para o índice, ou `null` quando não há sequência alfanumérica |
| Forma da saída | Prefixos `sequência*` justapostos por um espaço, na ordem em que aparecem |
| Prefixo | Sempre aplicado, preservando a tolerância a termos parciais |
| Conjunção | Espaço entre prefixos (FTS4): todas as sequências precisam casar |
| Ordem | Livre; a ordem digitada não é exigida no item |
| Operadores | Nenhum operador FTS é emitido; aspas, `*`, `(`, `)` e `-` digitados são separadores/descartados |
| Vazio | Entrada vazia ou só com separadores → `null` |

## 2. Tabela de conformidade

| Entrada | Saída esperada |
|---|---|
| `F-150` | `F* 150*` |
| `GT-R` | `GT* R*` |
| `1:64` | `1* 64*` |
| `f--150` | `f* 150*` |
| `  GT-R  ` | `GT* R*` |
| `Skyline R34` | `Skyline* R34*` |
| `Série` | `Série*` (normalização de acento/caixa fica no índice) |
| `---` | `null` |
| `""` | `null` |

> A normalização de acento/caixa continua sendo a do índice; o contrato não duplica essa
> regra e não pode removê-la.

## 3. Efeito no repositório

- `observeResults(filters)` usa o termo preparado no `MATCH` apenas quando ele não é nulo.
- `variantIds(query, limit)` devolve lista vazia quando o termo preparado é nulo.
- Nenhum valor digitado é concatenado no SQL; o termo continua indo por placeholder.
- Nenhuma mudança na forma dos resultados, na ordenação, nos filtros ou na contagem.

## 4. Não conformidades que devem falhar no teste

- Emitir um único prefixo concatenado (`F150*`) para `F-150`.
- Emitir apenas a primeira sequência (`F*`) e ignorar as demais.
- Emitir operadores ou aspas que alterem a semântica do FTS.
- Lançar exceção para entrada vazia, só com separadores ou com caracteres especiais.
- Passar a exigir a forma concatenada (`F150`) — fora do escopo desta etapa.
- Alterar a caixa do termo: o contrato preserva o que foi digitado e deixa a normalização
  para o índice.
- Alterar a caixa do termo: o contrato preserva o que foi digitado e deixa a normalização
  para o índice.

## 5. Verificação

- Unidade: tabela acima, incluindo bordas.
- Robolectric: banco real com itens `F-150`, `GT-R`, `1:64`, acentos e prefixos.
- Instrumentado: busca no Catálogo encontra os itens e preserva estados existentes.
