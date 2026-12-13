# Data Model (conceitual): padronização dos elementos interativos

**Feature**: `022-padronizar-elementos-interativos` | **Data**: 2026-12-12

Esta feature **não tem banco de dados**. Não há tabela, coluna, chave nem migração. Os
modelos abaixo são conceitos de código em `:core:ui` e listas de trabalho; nenhum é
persistido.

## 1. ActionEmphasis (categoria de ação)

Enum fechado. É a única entrada para escolher o peso visual.

| Valor | Significado | Componente resolvido |
|---|---|---|
| `PRIMARY` | ação mais importante do bloco | `Button` (filled) |
| `DESTRUCTIVE` | exclusão, remoção, desistência, arquivamento | `OutlinedButton` com rótulo e contorno em `error` |
| `SECONDARY` | ação complementar com corpo de botão | `OutlinedButton` |
| `CONTEXTUAL` | ação principal **de um item** (cartão) | `FilledTonalButton` |
| `TERTIARY` | ação de baixa ênfase, texto | `TextButton` (só nas hipóteses de FR-4003) |

Regras de validação:
- Um bloco de tela tem no máximo um `PRIMARY` visível (FR-4004).
- `DESTRUCTIVE` nunca é `PRIMARY` do bloco (FR-4007).
- `TERTIARY` só dentro de bloco que já mostra outra ação, ou na barra de diálogo (FR-4003).

## 2. ActionSpec (padrão de ação)

Combinação aprovada de categoria, rótulo, ícone e estados.

| Campo | Tipo | Regra |
|---|---|---|
| `label` | texto pt-BR | obrigatório; vem de `strings.xml` |
| `emphasis` | `ActionEmphasis` | obrigatório |
| `icon` | ícone opcional | se for só ícone, `contentDescription` obrigatório (FR-4011) |
| `enabled` | booleano | reflete o estado atual da tela; não muda por causa do estilo |
| `loading` | booleano | ação em andamento: desabilitada e com indicação (FR-4017) |
| `onClick` | ação | repassada sem alteração (FR-4027) |
| `contentDescription` | texto opcional | obrigatório quando o ícone se repete na tela |

## 3. CardAction (evolução)

| Campo | Antes | Depois |
|---|---|---|
| `label` | texto | texto |
| `onClick` | ação | ação |
| `emphasis` | — | `ActionEmphasis = SECONDARY` (valor padrão, compatível) |

A decisão de mostrar linha de botões ou menu de três pontos continua igual:
`maxWidth >= minActionWidth × quantidade × fontScale`.

## 3.1 ActionPresentation (padrão de compactação)

| Valor | Onde | Padding horizontal | Altura |
|---|---|---|---|
| `COMPACT` | ações dentro de cartões, linhas e itens | 12 dp | ≥ 48 dp |
| `CONVENTIONAL` | ação principal de formulário, tela, folha e diálogo | 24 dp (Material 3) | ≥ 48 dp |

Regra: a largura vem do rótulo em uma linha; nenhum padrão usa `weight` nem `fillMaxWidth`
para igualar botões de um grupo (FR-4041, FR-4045).

## 4. InventoryRow (inventário de telas, só documento)

| Campo | Conteúdo |
|---|---|
| `screen` | arquivo da tela |
| `actions` | ações com rótulo e categoria proposta |
| `counts` | `TextButton`, `Button`, `OutlinedButton`, `IconButton`, `FAB` hoje |
| `stage` | 1, 2 ou 3 (ordem de entrega) |
| `status` | pendente / feito / sem mudança necessária |

O inventário medido está em [contracts/screen-inventory.md](./contracts/screen-inventory.md).

## 5. Transições de estado

Nenhuma transição nova. O modelo só precisa refletir os estados que já existem:

```text
normal ──toque──▶ pressionado ──solta──▶ ação executada ──▶ (gravação) ──▶ carregando ──▶ normal
   │                                                                    └──▶ desabilitado
   └── sem permissão de ação (campo inválido): desabilitado
```

Regra: o estado `carregando` impede toque repetido na mesma ação (FR-4017) e não muda a
ordem de foco (FR-4018).

## 6. Relação com o domínio

Nenhuma. Nenhum modelo desta SPEC cruza a fronteira de `:core:domain` ou `:core:data`
(Art. II.3). A matriz de rastreabilidade em [spec.md §13](../spec.md) continua válida.
