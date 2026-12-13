# Research: padronização dos elementos interativos

**Feature**: `022-padronizar-elementos-interativos` | **Data**: 2026-12-12

Decisões tomadas para fechar as dúvidas do plano. Nenhuma depende de biblioteca nova: o
projeto já usa Compose com Material 3 e tem componentes próprios em
`core/ui/src/main/kotlin/br/com/diecastcollector/ui/components/`.

## 1. Componente por categoria de ação

**Decision**: cinco categorias, cada uma com um componente único.

| Categoria | Componente | Origem da decisão |
|---|---|---|
| Principal | `Button` (filled) | FR-4001, FR-4004 |
| Destrutiva | `OutlinedButton` com rótulo e contorno em `colorScheme.error` | Clarificação de 2026-12-12; FR-4006/FR-4007 |
| Secundária | `OutlinedButton` | FR-4001 |
| Contextual de cartão | `FilledTonalButton` na ação principal do cartão; `OutlinedButton` nas demais | Clarificação de 2026-12-12; D-04 |
| Complementar | `TextButton`, só em bloco que já mostra ações ou na barra de diálogo | FR-4003 |

**Rationale**: o Material 3 não tem papel de cor «destrutivo». Usar contorno com `error` no
rótulo e no contorno mantém a ação abaixo do peso da principal e não cria bloco vermelho
grande. É a mesma escolha que o projeto já faz em textos de aviso.

**Alternatives considered**:
- `Button` preenchido em `error`: sinal mais forte, mas compete com a ação principal da tela.
- `FilledTonalButton` em `error`: meio-termo com contraste pior no tema escuro.
- `TextButton` em `error`: volta ao problema de texto que não parece ação.

## 2. Um único ponto de decisão do estilo

**Decision**: criar `AppActionButton` em `core/ui/.../ui/components/` que recebe
`emphasis: ActionEmphasis`, `label`, ícone opcional, `enabled` e `onClick`, e resolve o
composable e as cores internamente. As telas não chamam `Button`, `OutlinedButton` ou
`TextButton` diretamente para ação de dado ou de fluxo.

**Rationale**: atende FR-4024 (sem cópia por tela), FR-4008 (vermelho num só lugar) e
FR-4025. A tradução categoria → componente fica em função pura, testável em JVM sem
Compose (Art. II.6).

**Alternatives considered**:
- Estilo por `CompositionLocal`: esconde a decisão e dificulta a leitura de cada tela.
- Tema com `ButtonDefaults` copiado em cada tela: mantém a duplicação atual.

## 3. Ações de cartão sem quebrar chamadas atuais

**Decision**: `CardAction` ganha `emphasis: ActionEmphasis = ActionEmphasis.SECONDARY`.
`AdaptableCardActions` passa a escolher o composable por ação. A regra de menu de três
pontos (`minActionWidth` × quantidade × escala de fonte) fica como está.

**Rationale**: o valor padrão preserva as chamadas existentes e deixa a etapa 1 mudar só
os cartões que precisam. A regra de fonte 200% já foi validada na SPEC 005 (FR-309/FR-327)
e não deve ser reescrita.

**Alternatives considered**:
- Criar um segundo componente só para Desejos: duplicaria a regra de menu.
- Passar um `@Composable` de botão pronto por ação: tira a garantia de padrão único.

## 4. Vermelho só em destrutiva

**Decision**: o vermelho vem de `MaterialTheme.colorScheme.error`. Nenhum `Color(0x...)`
novo. Na barra de diálogo, o `TextButton` da ação destrutiva usa `error`; o cancelamento
continua neutro.

**Rationale**: NFR-402 e Art. VII.9. `error`/`errorContainer` já têm par no tema claro e no
escuro, então o contraste AA acompanha o tema.

**Alternatives considered**:
- Cor fixa de vermelho: quebra o tema escuro.
- Ícone de alerta em toda ação destrutiva: polui a tela; o rótulo já é explícito (FR-4006).

## 5. Elementos que não são botão

**Decision**: manter o componente próprio de cada um (chip, campo, seletor, aba, menu) e
corrigir apenas três pontos: descrição semântica de ícone (FR-4011), indicação de toque em
cartão (FR-4010) e alvo de 48 dp (FR-4019).

**Rationale**: o Material 3 já define estados e contraste para esses componentes; trocá-los
por botão quebra a leitura de seleção e filtro. A pergunta da spec era «não transformar tudo
em botão».

**Alternatives considered**:
- Trocar `FilterChip` por `Button`: perde o estado selecionado e a semântica de filtro.
- Reescrever o menu suspenso: sem ganho e com risco de regressão.

## 6. Como medir nos testes

**Decision**:
- **Alvo de toque**: medir os limites semânticos do nó (`getUnclippedBoundsInRoot`) e exigir
  ≥ 48 × 48 dp.
- **Descrição semântica**: ler `SemanticsProperties.ContentDescription` do nó do ícone.
- **Contraste**: comparar a cor do rótulo com a superfície do componente, nos temas claro e
  escuro, com a mesma técnica do `RarityThemeTest` (luminância relativa).
- **Callback**: cada teste toca a ação e confere a chamada capturada, para provar FR-4027.

**Rationale**: reaproveita a técnica já usada nas SPECs 005 e 021, sem biblioteca nova.

**Alternatives considered**:
- Teste de captura por imagem: frágil entre versões do emulador.
- Verificação só manual: não atende Art. V.1 (conclusão exige teste ou evidência).

## 7. Ordem de entrega

**Decision**: três etapas, cada uma com teste próprio:
1. `AppActionButton` + `AdaptableCardActions` + consumidores de cartão (Desejos e cartões do Catálogo).
2. Telas com 5 ou mais `TextButton`: Locais, Negociação, Ajuda, Exemplar, Variante, Dados, Editor de foto, Detalhe de coleção, Backup, Modelo, Série, Lista de exemplares.
3. Varredura das demais telas, capturas antes/depois, matriz de rastreabilidade e fechamento.

**Rationale**: reduz o raio de regressão por rodada e permite revisão intermediária. Mantém
a promessa da spec (§2.3) e a disciplina de alteração do Art. (G-3).

**Alternatives considered**:
- Tudo de uma vez: 25 telas mudam juntas; uma falha esconde a causa.
- Só Desejos: não atende SC-4004 (mesmo componente em 100% das telas).

## 8. Sem alteração de texto e de dados

**Decision**: nenhum rótulo muda nesta feature. Nenhum banco, schema ou contrato de
domínio é tocado. Se a etapa 2 encontrar ação destrutiva sem confirmação (Art. IV.9), o
achado é registrado na spec e tratado antes da mudança daquela tela.

**Rationale**: FR-4030 e RN-402. Mudar texto quebraria a ajuda contextual (SPEC 012) e a
documentação (SPEC 020).

**Alternatives considered**:
- Renomear «Desistir» para «Remover desejo»: mudança de texto fora do escopo aprovado.
