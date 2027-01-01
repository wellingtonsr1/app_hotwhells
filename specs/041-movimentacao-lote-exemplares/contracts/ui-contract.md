# UI Contract: Movimentação em Lote de Exemplares entre Localizações

**Feature**: `041-movimentacao-lote-exemplares` · **Data**: 2026-12-31 · **Status**: aprovado em 2026-12-31; aguarda autorização de implementação · **Implementação**: não iniciada

## Rotas e pontos de entrada

| Ponto de entrada | Ação | Destino | Observação |
|---|---|---|---|
| `LocationContentsScreen` (rota `locations/{locationId}`) | Botão **Mover exemplares** na linha de ações (ao lado de «Etiquetar esta localização» e «Etiquetar itens»), visível quando houver exemplares no escopo | mesmo composable em **modo de seleção** | sem rota nova; sem remover ações existentes |
| `LocationsScreen` (árvore) → menu de três pontos do cartão | Item **Mover exemplares** (junto de «Excluir») | rota `locations/{locationId}?mover=true` (argumento opcional; default `false`) | mesmo fluxo; entra já em modo de seleção |
| Catálogo | — | — | **nenhum ponto novo** nesta versão; movimentação individual pela ficha permanece |
| Ficha do exemplar (`exemplar/{exemplarId}`) | **Mover** (inalterado) | sheet Mover existente | fluxo individual preservado |

Regras de rota:
- `Destination.LocationContents` ganha argumento opcional `mover: Boolean = false` (`routeFor(locationId, mover = false)`); consumidores existentes não mudam. Ao abrir com `mover = true`, o `LocationContentsViewModel` inicia o modo de seleção **uma vez** (flag consumida para não reentrar após cancelar).
- Sem pilha extra: o modo de seleção é estado da mesma tela; voltar do Android/app em modo de seleção sai do modo (com confirmação se houver dados a descartar); fora do modo, volta à tela anterior como hoje.
- Nenhuma tela/rota nova no manifesto de ajuda (`HelpContextualCoverageTest` mantém 36 telas).

## Modo de seleção (mesma tela de conteúdo)

### Layout — estados

| Estado | Topo | Linha de ações | Barra inferior fixa (`Scaffold.bottomBar`) | Conteúdo |
|---|---|---|---|---|
| **Normal** (hoje) | voltar + nome da localização + busca + ajuda | «Etiquetar esta localização», «Etiquetar itens» + **Mover exemplares** (quando há itens) | — | busca inline + aviso «Inclui as sublocalizações» + grade (`AdaptiveGrid`, 300 dp); toque na linha abre a ficha do exemplar (como hoje) |
| **Selecionando** | voltar/cancelar + título **Selecionar exemplares** + busca + ajuda | «Selecionar resultados (N)» / «Selecionar todos (M)» / «Desmarcar todos» (conforme pesquisa) | contagem **N selecionados** + botão principal **Mover N exemplares** (desabilitado com 0) | mesma grade; cada linha ganha `Checkbox` + estado selecionado; toque em qualquer ponto da linha ou no `Checkbox` alterna a seleção **só** daquele exemplar e **não** abre a ficha (FR-811; clarificação 2026-12-31); busca inline igual à atual |
| **Sem resultados** (pesquisa) | igual | igual | igual | `LocationNoResults` existente + «Limpar pesquisa»; seleção preservada; botão principal permanece disponível se N > 0 |
| **Localização vazia** | normal | sem «Mover exemplares» | — | mensagem `inventory_empty` existente |
| **Arquivada** | aviso `inventory_archived_notice` mantido | ações normais (movimentação permitida se houver itens) | — | itens OWNED existentes |

### Linha de exemplar no modo de seleção (identificação)

- Componente: mesmo `InventoryRow`/card atual, estendido: `Checkbox` à esquerda (alvo da linha ≥ 48 dp; linha inteira alterna a seleção via `toggleable(role = Role.Checkbox)`), `title` («Fabricante · Modelo»), `internalCode · localização real · condição` (mesmo texto de hoje).
- Selecionado: `Checkbox` marcado + estado semântico (`stateDescription`/`selected`); fundo/destaque discreto do card (não depender só de cor — FR-820).
- Sem seleção automática de irmãos: o ID é o do exemplar; tocar em qualquer ponto da linha (ou no `Checkbox`) alterna a seleção **só** daquele exemplar; a ficha do exemplar **não** abre no modo de seleção — ela só abre no estado normal, como hoje. (FR-811; clarificação 2026-12-31)
- Não há etapa/linha nova para foto, variante ou escala (não existem na linha atual; não duplicar).

### Ações de seleção (regras)

| Situação | Ação exibida | Comportamento |
|---|---|---|
| Sem pesquisa ativa | **Selecionar todos (M)** | marca todos os M exemplares do escopo (localização aberta + sublocalizações) |
| Pesquisa ativa (N resultados, M no escopo) | **Selecionar resultados (N)** | marca apenas os N exibidos, preservando seleções anteriores |
| Pesquisa ativa | **Selecionar todos (M)** | pede confirmação em `AlertDialog` («Inclui X exemplar(es) fora da pesquisa») e, se confirmado, marca os M |
| Sempre (com N > 0) | **Desmarcar todos** | limpa a seleção; mantém a pesquisa; não sai do modo |
| Sempre | **Cancelar** (topo/voltar) | sai do modo; se houver seleção ou observação preenchida, pede confirmação para descartar; nada é gravado |
| N > 0 | **Mover N exemplares** (botão principal) | abre o sheet de destino/observação |

Contagem: `pluralStringResource` («1 selecionado»/«N selecionados»); botão principal «Mover 1 exemplar» / «Mover N exemplares»; desabilitado/ausente com 0 selecionados.

### Pesquisa

- Reutiliza exatamente o campo atual (`LocationSearchField`), o predicado `locationSearchMatches(title, query)`, o estado sem resultado (`LocationNoResults`) e as strings existentes (`inventory_search_hint`, `inventory_search_empty`, `catalog_search_clear`, `catalog_search_close`), **sem novos filtros**.
- `query` e `searchOpen` passam a viver no estado do ViewModel (`query` no `SavedStateHandle`), mantendo o mesmo comportamento (lupa abre, seta fecha e limpa, X limpa, foco pedido ao abrir).
- Mudança de termo não altera a seleção; limpar a pesquisa não altera a seleção; fechar/reabrir a busca preserva a seleção.
- Itens filtrados fora da tela continuam selecionados (contagem inclui); «Selecionar resultados (N)» considera apenas os exibidos no momento.

## Etapa de destino e observação (sheet)

- Componente: `AlertDialog` (mesmo padrão do `MoveSheet` individual) com scroll de conteúdo; título **Mover N exemplares** (ou **Mover exemplar**); botões **Cancelar** e **Continuar** (vai à confirmação).
- Campo **Destino** (seletor): reaproveita o campo dropdown do seletor individual (D-041-07): `«Sem localização»` + localizações **ativas**, exibindo o **caminho hierárquico** (`Estante / Prateleira 1`) para desambiguar; lista ordenada conforme a árvore. Requer escolha explícita (não assume destino).
- Campo **Observação da movimentação (opcional)**: mesmo `OutlinedTextField` singleLine, string `exemplar_move_note`, regras do individual; vazia permitida.
- Validação ao tocar em **Continuar**:
  - Nenhum destino escolhido → não avança (mensagem inline/estado).
  - Destino igual à origem real de exemplares selecionados → não avança; aviso com a quantidade e a lista/códigos dos afetados; ação **Desmarcar exemplares já no destino** (obrigatória; D-041-06 confirmada em 2026-12-31); alterar o destino também resolve.
  - Seleção com exemplares que saíram do escopo/elegibilidade → não avança; aviso e revisão da seleção.
- **Cancelar** no sheet volta ao modo de seleção preservando seleção, pesquisa e observação (FR-860).

## Confirmação

`AlertDialog` (padrão `DeleteLocationDialog`/diálogos existentes), título **Confirmar movimentação**:

- **Origem única** (todos os selecionados com a mesma `locationId`):
  ```text
  Origem: Caixa Preta - 01
  Destino: Caixa Preta - 02            (ou: Destino: Sem localização)
  Exemplares selecionados: 90
  Observação: Reorganização da coleção (somente se informada)
  Deseja movimentar os exemplares selecionados?
  ```
- **Múltiplas origens** (exemplares de localização aberta e/ou sublocalizações diferentes):
  ```text
  Origens:
  Caixa Preta - 01: 60 exemplares
  Caixa Preta - 03: 30 exemplares
  Localizações de origem: 2
  Destino: Caixa Preta - 02
  Exemplares selecionados: 90
  Observação: ... (se houver)
  Deseja movimentar os exemplares selecionados?
  ```
  Origens ordenadas pelo caminho/nome; nomes com caminho hierárquico quando necessário para desambiguar.
- Botões: **Cancelar** (volta à seleção/destino preservando) e **Confirmar movimentação** (principal). Durante a execução: diálogo permanece com indicador de andamento e botão confirmar desabilitado; nenhum segundo toque dispara operação (FR-839). Na falha, o diálogo fecha ou exibe o erro no contexto da seleção, preservando a seleção para revisão/retentativa; na falha de conflito/validação, seleção reconciliada.

## Resultado

- Sucesso: snackbar na tela de conteúdo (mesmo padrão `LocationsScreen`), modo de seleção encerrado, seleção/observação/query? (query permanece como estava na tela normal), lista reconsultada pelos Flows:
  - mensagem: «1 exemplar movimentado para Caixa Preta - 02.» / «N exemplares movimentados para Caixa Preta - 02.» / «… para Sem localização.»
  - exemplares movidos para fora do escopo somem da lista; movidos para dentro do escopo (destino sublocalização da origem) permanecem com a nova localização real; contadores/árvore atualizam.
  - nenhum reinício ou recarga manual.
- Falha: mensagem em pt-BR (snackbar/inline) com causa acionável; nada foi alterado; seleção preservada para tentar de novo ou revisar.

## Textos (chaves propostas em `strings.xml`)

Novas (`location_batch_*`):
- `location_batch_action_move` = «Mover exemplares»
- `location_batch_title_select` = «Selecionar exemplares»
- `location_batch_selected_count` (plurais): one «%1$d selecionado», other «%1$d selecionados»
- `location_batch_move_button` (plurais): one «Mover %1$d exemplar», other «Mover %1$d exemplares»
- `location_batch_select_results` (plurais): «Selecionar resultados (%1$d)»
- `location_batch_select_all` (plurais): «Selecionar todos (%1$d)»
- `location_batch_select_all_confirm_title` / `location_batch_select_all_confirm_body` («Inclui %1$d exemplar(es) fora da pesquisa. Deseja selecionar todos os %2$d exemplares da localização?»)
- `location_batch_destination_label` = «Destino» (e opção «Sem localização» reutiliza `add_exemplar_no_location`)
- `location_batch_observacao` reutiliza `exemplar_move_note`
- `location_batch_continue` = «Continuar»
- `location_batch_confirm_title` = «Confirmar movimentação»
- `location_batch_confirm_question` = «Deseja movimentar os exemplares selecionados?»
- `location_batch_confirm_button` = «Confirmar movimentação»
- `location_batch_success` (plurais): one «%1$d exemplar movimentado para %2$s», other «%1$d exemplares movimentados para %2$s» (com `%2$s` = nome/caminho do destino ou «Sem localização»)
- `location_batch_summary_origin` = «Origem: %1$s»; `location_batch_summary_origins` = «Origens:»; `location_batch_summary_origin_line` = «%1$s: %2$d exemplar(es)»; `location_batch_summary_origin_locations` = «Localizações de origem: %1$d»; `location_batch_summary_destination` = «Destino: %1$s»; `location_batch_summary_count` = «Exemplares selecionados: %1$d»; `location_batch_summary_note` = «Observação: %1$s»
- Avisos: `location_batch_destination_required`, `location_batch_same_origin` («%1$d exemplar(es) selecionado(s) já está(ão) nesta localização. Desmarque-os ou escolha outro destino.»), `location_batch_unavailable_items` («%1$d exemplar(es) da seleção não está(ão) mais disponível(is). Revise a seleção.»), `location_batch_progress` = «Movendo exemplares…»
- Confirmação de descarte: `location_batch_discard_title` / `location_batch_discard_body` («Descartar a seleção e sair da movimentação em lote?») / `location_batch_discard_confirm`
- Erros: `location_batch_error_empty` («Nenhum exemplar selecionado.»), `location_batch_error_duplicates`, `location_batch_error_destination_missing`, `location_batch_error_destination_archived`, `location_batch_error_item_missing` («Um ou mais exemplares não existem mais. Revise a seleção.»), `location_batch_error_item_changed` («Um ou mais exemplares foram alterados durante a seleção. Revise a seleção.»), `location_batch_error_failed` («Não foi possível movimentar os exemplares. Nada foi alterado. Tente novamente.»)
- Semântica (descrições/contentDescription) para checkbox/linha, contagem e botão principal.

Reutilizadas: `exemplar_move`, `exemplar_move_target`, `exemplar_move_note`, `exemplar_move_note_required`, `add_exemplar_no_location`, `common_cancel`, `common_more_actions`, `common_close`, `inventory_*`, `catalog_search_*`, `labels_select_all`, `labels_clear_all`, `locations_*`, `exemplar_history_title`.

## Mensagens e erros (pt-BR; sem exceção técnica)

| Causa | Origem da verificação | Comportamento |
|---|---|---|
| Nenhum selecionado | tela/VM e repositório | botão principal desabilitado; se chamado, erro `location_batch_error_empty` |
| Destino não escolhido | tela/VM | não avança; aviso `location_batch_destination_required` |
| Destino inexistente/arquivado | tela (lista só ativas) e repositório | recusa total; mensagem `location_batch_error_destination_missing`/`_archived` |
| Destino = origem real | tela/VM e repositório | bloqueio com `location_batch_same_origin`; revisão da seleção |
| Exemplar inexistente/removido | repositório | `NotFound` → `location_batch_error_item_missing`; rollback |
| Exemplar alterado (versão) | repositório (`row_version`) | `StaleWrite` → `location_batch_error_item_changed`; rollback |
| Exemplar não elegível (não OWNED) | repositório | `Validation`/`Blocked` → mensagem clara; rollback |
| IDs duplicados | VM/repositório | `location_batch_error_duplicates`; rollback |
| Falha de banco/transação/histórico | repositório | rollback total; `location_batch_error_failed`; diagnóstico sem dados sensíveis |
| Operação em andamento | VM | botão/confirmar desabilitado; sem nova chamada |
| Interrupção/morte do app | — | sem estado parcial; reabertura íntegra; seleção reconciliada |

Mapeamento de `DomainError`: `NotFound`/`Validation`/`Blocked`/`StaleWrite`/`Storage` → `UiMessage` específico do lote; erros nunca mostram `message` técnica de exceção (V.6). Logs apenas com IDs/contagem (sem conteúdo sensível).

## Acessibilidade (FR-853; NFR-804)

- Linha: `Modifier.toggleable(value = selected, role = Role.Checkbox, onValueChange = ...)` + `semantics { stateDescription = "Selecionado"/"Não selecionado" }`; `Checkbox` como parte do mesmo alvo (não duplicar anúncio); conteúdo com título/código/localização/condição legível.
- Contagem: atualizada em região viva (`liveRegion`/texto semântico) quando a seleção muda; botão principal com rótulo incluindo a quantidade.
- Ações de seleção/「Selecionar todos」/「Desmarcar todos」 com rótulo e contagem; confirmação e erro em diálogo acessível (foco no título, botões com rótulo).
- Alvos ≥ 48 dp; ordem de foco coerente (topo → ações → lista → barra inferior); contraste ≥ 4.5:1; fonte 200% sem truncar contagem/ações; sem depender só de cor (checkbox + estado semântico).

## Classes de janela e temas (FR-852; Art. VII; NFR-805/811)

| Classe | Comportamento |
|---|---|
| Compacta (< 600 dp) | grade 1 coluna (300 dp min); barra inferior fixa + `Scaffold` padding; em paisagem (altura reduzida) topo/barra roláveis/fixos sem cobrir o último item; fonte 200% quebra linha |
| Média (600–839 dp) | grade 2 colunas (`AdaptiveGrid`); barra inferior centralizada com largura limitada; diálogos limitados em largura de leitura |
| Expandida (≥ 840 dp) | grade 2–3 colunas; mesmos componentes; sem esticar textos/diálogos pela tela inteira; insets/dobra respeitados |

- Tema claro/escuro: apenas tokens/cores do Material 3 existentes; nenhum estilo novo.
- Barra fixa: `Scaffold.bottomBar` + `navigationBarsPadding` (padrão `LabelSelectionContent`); padding inferior do conteúdo garante que o último exemplar seja rolável e visível (FR-852).
- Insets: status bar na barra de topo e navigation bar na barra inferior; conteúdo não fica sob dobras/insets.

## Fora deste contrato de UI

- Tela de desfazer; tela de lote no Catálogo; novos filtros; nova rota de ajuda/manual; alteração do sheet individual (exceto extração neutra do campo de destino).

## Testes de UI previstos (para `tasks.md`)

- `LocationContentsBatchSelectionTest` (instrumentado): entrada pelo botão e pelo menu; marcar/desmarcar/contador; toque na linha/checkbox alterna a seleção só do exemplar e não abre a ficha (fora do modo, abre a ficha); selecionar resultados × todos com confirmação; busca preservando seleção; sem resultado; destino/Sem localização; observação; confirmação; sucesso (lista/contadores); cancelar/descartar; TalkBack (anúncio/estado); fonte 200%; tema escuro; compacta/média/expandida e paisagem; barra fixa não cobre o último item.
- Regressão: `LocationsTest`, `LabelLocationItemsTest`, testes de ficha/negociação existentes e instrumentados de Localizações/etiquetas; `HelpContextualCoverageTest` (36 telas) permanece; fluxo individual da ficha (`ExemplarDetail*`).
