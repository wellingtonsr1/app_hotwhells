# Data Model — Busca tolerante e remoção do OCR

**Data**: 2026-12-08 · **Spec**: [spec.md](./spec.md) · **Plano**: [plan.md](./plan.md)

## 1. Mudanças de esquema

**Nenhuma.** Esta feature não cria tabela, coluna, índice, migração, `row_version` nem
entidade de domínio. O banco e o índice FTS permanecem exatamente como estão; a correção
atua apenas sobre o texto da consulta enviada ao índice.

## 2. Termo de busca (estado transitório)

| Campo conceitual | Regra |
|---|---|
| Texto digitado | Estado de interface, não persistido; sobrevive à rotação conforme o comportamento atual |
| Sequências alfanuméricas | Cada sequência vira um prefixo independente |
| Separadores | Qualquer caractere não alfanumérico separa; repetidos ou nas pontas são ignorados |
| Conjunção | Todas as sequências precisam existir no item (justaposição FTS), sem exigir ordem |
| Vazio / só separadores | Consulta nula: listagem normal, sem estado de nenhum resultado |
| Vários termos | Ordem livre, como hoje |

### Exemplos normativos

| Entrada | Termo preparado | Resultado esperado |
|---|---|---|
| `F-150` | `f* 150*` | Item com `F-150` |
| `f-150` | `f* 150*` | Mesmo item (caixa indiferente) |
| `GT-R` | `gt* r*` | Item com `GT-R` |
| `1:64` | `1* 64*` | Item com `1:64` |
| `F--150` | `f* 150*` | Mesmo item (separador repetido) |
| `  GT-R  ` | `gt* r*` | Mesmo item (espaços nas pontas) |
| `Skyline R34` | `skyline* r34*` | Item com as duas palavras, em qualquer ordem |
| `Série` / `serie` | prefixos equivalentes | Mesmo item (acento indiferente, como hoje) |
| `---` | — (nulo) | Listagem normal |
| `F150` | `f150*` | Sem correspondência nesta etapa (limitação declarada) |

## 3. Item indexado (existente)

Sem alteração. O índice já contém tokens como `f`, `150`, `gt`, `r`, `1`, `64`; a consulta
passa a falar a mesma língua. Nenhum backfill ou reconstrução é necessário.

## 4. Resultado de reconhecimento (existente)

| Campo | Efeito |
|---|---|
| `source` | Continua string; registros antigos com `"OCR"` permanecem legíveis |
| Enum `RecognitionSource.OCR` | Mantido por compatibilidade de leitura; não há produtor novo |
| `recognition_result` | Sem migração; nenhum registro é apagado |

## 5. Invariantes

- Nenhum dado do usuário é alterado pela busca.
- A remoção do OCR não apaga registros históricos nem muda o esquema.
- O código de barras continua produzindo `RecognitionSource.BARCODE` como hoje.
