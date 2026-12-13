# Contrato de UI — ação e elementos interativos

**Feature**: `022-padronizar-elementos-interativos` | **Data**: 2026-12-12

Contrato entre o padrão aprovado e as telas. Toda tela que executa ação deve cumprir os itens
abaixo. A verificação é por teste instrumentado ou por revisão registrada.

## 1. Tabela categoria → aparência

| Categoria | Componente | Fundo | Rótulo | Uso |
|---|---|---|---|---|
| Principal (`PRIMARY`) | `Button` | `colorScheme.primary` | `onPrimary` | ação que conclui a operação da tela |
| Destrutiva (`DESTRUCTIVE`) | `OutlinedButton` | transparente | `colorScheme.error` | excluir, remover, desistir, arquivar |
| Secundária (`SECONDARY`) | `OutlinedButton` | transparente | `onSurface` | alternativa principal, cancelar em folha |
| Contextual (`CONTEXTUAL`) | `FilledTonalButton` | `secondaryContainer` | `onSecondaryContainer` | ação principal de um cartão ou item |
| Complementar (`TERTIARY`) | `TextButton` | transparente | `primary` | só em bloco com outras ações e na barra de diálogo |

Rótulos destrutivos já existentes em `app/src/main/res/values/strings.xml` (T002). Nenhum
rótulo novo é necessário:

| Chave | Texto |
|---|---|
| `wishlist_dismiss` | Desistir |
| `variant_archive` / `variant_archive_confirm` | Arquivar variante / Arquivar |
| `exemplar_archive` / `exemplar_archive_confirm` | Arquivar exemplar / Arquivar |
| `exemplar_delete` / `exemplar_delete_confirm` | Excluir definitivamente / Excluir |
| `collection_detail_archive` | Arquivar |
| `collection_detail_remove` | Remover |
| `series_archive` | Arquivar série? |
| `locations_delete` / `locations_delete_confirm` | Excluir / Excluir |
| `locations_delete_archive` | Arquivar os exemplares |
| `data_control_delete` | Excluir todos os dados |
| `photo_remove` / `photo_remove_confirm` | Remover foto / Remover |
| `wishlist_form_clear_variant` | Remover vínculo |

Proibições:
- `DESTRUCTIVE` nunca preenchida (FR-4007).
- Mais de um `PRIMARY` visível no mesmo bloco (FR-4004).
- Cor fora do tema (`Color(0x…)`) em ação (FR-4008, NFR-402).

## 2. Diálogos

| Elemento | Contrato |
|---|---|
| `confirmButton` | `TextButton`; ação destrutiva com rótulo em `colorScheme.error` |
| `dismissButton` | `TextButton` neutro |
| Texto do diálogo | explica o que sai e o que fica (Art. IV.9) |
| Foco inicial | nunca na ação destrutiva (RN-403) |

## 3. Ações de cartão

| Item | Contrato |
|---|---|
| Ação principal do cartão | `CONTEXTUAL` (tonal) |
| Ações neutras | `SECONDARY` (contorno) |
| Ação destrutiva | `DESTRUCTIVE` (contorno + `error`) |
| Não cabe na largura | menu de três pontos com os mesmos rótulos inteiros |
| Durante gravação | ações desabilitadas; toque ignorado (FR-4016/FR-4017) |

Exemplo aprovado na Lista de desejos: «Comprei» tonal · «Abrir link» contorno · «Desistir»
contorno com rótulo em `error`.

## 4. Elementos que não são botão

| Elemento | Mantém | Corrigir se faltar |
|---|---|---|
| Cartão clicável | superfície e área de toque atuais | indicação de que é tocável (contorno de superfície ou ação visível) |
| `IconButton` | desenho do Material 3 | `contentDescription` com a ação e o alvo quando repetido |
| `FilterChip` | estado selecionado por forma e peso | seleção sem depender só de cor |
| Campo, seletor, `Checkbox`, `RadioButton`, `Switch`, abas, menu | componente próprio | alvo de 48 dp e rótulo semântico |

## 5. Estados

| Estado | Exigência |
|---|---|
| Normal | cores do tema; nenhum destaque extra |
| Pressionado | fornecido pelo componente do Material 3 |
| Foco | visível, na ordem de leitura |
| Selecionado | forma e peso além da cor |
| Desabilitado | parece desabilitado e não executa (FR-4016) |
| Carregando | indica o andamento e bloqueia repetição (FR-4017) |

## 6. Acessibilidade

| Regra | Verificação |
|---|---|
| Área de toque ≥ 48 × 48 dp | medida dos limites semânticos |
| Descrição semântica em ação de ícone | leitura da descrição no nó |
| Contraste ≥ 4.5:1 | rótulo × fundo do componente, nos dois temas |
| Ordem de foco = ordem visual | inspeção do teste |
| Sem depender só de cor | revisão + teste de estado selecionado |

## 7. API do componente de ação (contrato de código)

```text
AppActionButton(
    label: String,
    emphasis: ActionEmphasis,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    contentDescription: String? = null,
    presentation: ActionPresentation = ActionPresentation.CONVENTIONAL,
)
```

Garantias:
1. Repassa `onClick` e `enabled` sem alteração (FR-4027).
2. Com `loading = true`, fica desabilitado e mostra o andamento.
3. Se `icon != null` e `label` for vazio, exige `contentDescription` (FR-4011).
4. Não cria cor; usa só papéis do tema (NFR-402).

Forma evoluída do cartão:

```text
CardAction(
    label: String,
    onClick: () -> Unit,
    emphasis: ActionEmphasis = ActionEmphasis.SECONDARY,
)
```

## 8. Dimensionamento do elemento interativo (seção 15)

| Item | Regra |
|---|---|
| Rótulo | cabe inteiro; nunca elipsado nem cortado em uso normal (FR-4031) |
| Largura | vem do conteúdo + `contentPadding` do componente, nunca de `width` fixa que corte o rótulo (FR-4032) |
| Fonte | usa a escala do sistema; reduzir `fontSize` para caber é proibido (FR-4034) |
| Sem espaço | reorganizar, quebrar linha de forma controlada, empilhar ou ir para o menu (FR-4033) |
| Ícone + rótulo | mesma linha de base, sem deslocamento (FR-4035) |
| Cartão com N ações | distribuição equilibrada; sem sobra de largura nem aperto entre botões (FR-4036) |
| FAB / FAB estendido | dimensão acompanha o rótulo, mantendo o formato do componente (FR-4037) |
| Limites | nenhum conteúdo pode sair do componente nem se sobrepor a outro elemento (FR-4038) |
| Cenários | 360 dp, tablet, retrato, paisagem, densidades diferentes e fonte 200% (FR-4039) |
| Toque e legibilidade | área mínima preservada; espaçamento separa as áreas de toque (FR-4040) |

Medição em teste: limites semânticos do botão × limites do texto do rótulo. O texto deve
estar contido e sem elipse.

## 9. Compactação e proporção (seção 16)

Dois padrões, expostos pelo mesmo componente `AppActionButton` pelo parâmetro
`presentation`. A tela não define padding, altura nem largura de botão.

| Padrão | Onde usar | Padding horizontal | Altura visível | Toque | Largura |
|---|---|---|---|---|---|
| `COMPACT` | ações de cartão, linha, item de lista e seção | 12 dp | 32–36 dp (pílula) | 48 dp, fora da cápsula | do conteúdo |
| `CONVENTIONAL` | ação principal de formulário, tela, folha e diálogo | 24 dp (Material 3) | ≥ 48 dp | 48 dp | do conteúdo |

Regras de layout do grupo:

| Item | Regra |
|---|---|
| Largura | conteúdo + padding; nunca `weight` nem `fillMaxWidth` para igualar botões (FR-4041) |
| Rótulo | uma linha; palavra nunca dividida (FR-4045) |
| Espaço entre botões | 8 dp (FR-4046) |
| Altura | uniforme no mesmo grupo (FR-4047) |
| Sem largura | quebrar o grupo em linhas, empilhar ou ir para o menu (FR-4048) |
| Toque | ≥ 48 × 48 dp no compacto, sem aumentar a cápsula de 32–36 dp (FR-4049, FR-4053) |
| Grupo | alinhado ao início do bloco, 8 dp entre cápsulas (FR-4054) |
| Proibições | reduzir `fontSize`/padding para caber (FR-4050); padding próprio por tela (FR-4051) |

Exemplos: cartão de desejo usa compacto («Comprei», «Abrir link», «Desistir»); ações de seção
do exemplar usam compacto («Disponibilidade», «Negociar», «Excluir»); rodapé de formulário usa
convencional («Salvar»).

## 10. Não conformidades a registrar (não corrigir sem revisão)

- Ação destrutiva sem confirmação (Art. IV.9): registrar tela e rótulo e tratar antes da
  mudança daquela tela (RN-402).
- Qualquer ação que hoje muda de componente entre telas: registrar o par e a categoria
  escolhida.
