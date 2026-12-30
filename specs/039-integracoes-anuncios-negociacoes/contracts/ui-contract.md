# UI Contract: Integração de anúncios com negociações

## Pontos de entrada e ações

| Local | Ação | Condição | Resultado |
|---|---|---|---|
| `AdsListScreen` — cartão e menu ⋮ | **Encerrar anúncio** (`ad_action_close`, `AdTags.CLOSE`) | anúncio `AVAILABLE`/`RESERVED` | diálogo de motivo |
| `AdsListScreen` — cartão e menu ⋮ | **Reservar**, **Marcar disponível**, **Reativar** | estados atuais preservados | comportamento atual; Reativar com nova validação de exemplares; ações antigas removidas da interface |
| `NegotiationScreen` — fluxo iniciado pela tela da miniatura, ficha ou Duplicados | fluxo de negociação existente | venda/troca concluída | mesmo hook transacional encerra todos os anúncios ativos vinculados; nenhuma regra na interface |
| `AdsListScreen` — menu ⋮ | **Ver histórico de encerramentos** (`AdTags.CLOSURE_HISTORY`) | qualquer anúncio salvo | diálogo de histórico |
| `AdsListScreen` — menu ⋮ | **Compartilhar** | anúncio ativo; clicar aciona revalidação | abre seletor só se `validateShare` passar; senão mensagem |
| `AdEditorScreen` — etapa 4 | **Compartilhar** | anúncio novo ou existente | revalidação imediata; bloqueia `CLOSED`, `WITHDRAWN` ou exemplar fora do acervo |
| `NegotiationScreen` — rota existente | modo encerramento vindo de anúncio | argumentos `adId` e `closeReason` | conclui e fecha anúncios; retorna a `ads` |

As ações antigas **Negociação concluída** e **Retirar** não aparecem na interface (Q1/Q2 revisadas, Opção B); registros históricos permanecem e exibem «Motivo não informado». O fluxo de negociação iniciado pela tela da miniatura, ficha ou Duplicados continua igual e usa o mesmo hook transacional (`closeSale`/`closeTrade`), que encerra automaticamente os anúncios ativos vinculados — a regra é centralizada no domínio, não na interface.

Nenhuma rota nova. A rota `duplicates/{exemplarId}/negotiation` ganha argumentos opcionais de consulta:

- `adId` — anúncio de origem (identifica o modo anúncio e o retorno).
- `closeReason` — `SOLD` ou `TRADED`; pré-seleciona `NegotiationType.SALE`/`TRADE` e exibe contexto «Encerrar anúncio como vendido/trocado».
- `closeSource=ADS` — indica retorno para Meus anúncios após sucesso.

Regras da rota:
- Sem esses argumentos, a tela de negociação se comporta como hoje (aberta pelo exemplar/Duplicados).
- Com `adId` e negociação ativa existente: mostra a negociação ativa e o botão de conclusão existente (nenhuma segunda negociação é criada).
- Com `adId` e sem negociação ativa: mantém o formulário de abertura existente na mesma tela; depois de aberta, a conclusão usa o diálogo existente.
- Sucesso: retorna à tela anterior (`ads`), que exibe «Anúncio encerrado como vendido.» / «Anúncio encerrado como trocado.» via `SavedStateHandle` (mesmo padrão de `AD_SAVED_MESSAGE`).
- Cancelar/Voltar antes de concluir: retorna a `ads` sem alterar exemplar, anúncio, negociação ou financeiro.

## Diálogo **Encerrar anúncio** (`AdClosureDialogs.kt`)

1. **Seleção de motivo**: título «Encerrar anúncio», lista de opções únicas:
   - **Vendido** (`AdTags.CLOSE_REASON_SOLD`): «Venda o exemplar e encerre os anúncios dele.»
   - **Trocado** (`AdTags.CLOSE_REASON_TRADED`): «Registre a troca e encerre os anúncios do exemplar.»
   - **Desisti de vender** (`AdTags.CLOSE_REASON_GAVE_UP`): «Encerra só este anúncio. O exemplar continua no acervo.»
   - **Outro motivo** (`AdTags.CLOSE_REASON_OTHER`): «Encerra só este anúncio e guarda a descrição. O exemplar continua no acervo.»
   - Ações: **Cancelar** e **Continuar** (desabilitado sem seleção). Cancelar fecha sem gravar.
2. **Lote — seleção de exemplar** (somente para lote em Vendido/Trocado): título «Qual exemplar será negociado?»; lista dos itens `OWNED` com código/modelo; itens fora do acervo não selecionáveis com indicação; aviso obrigatório:
   - «O anúncio de lote inteiro será encerrado. Os demais exemplares continuam no acervo, sem alteração.»
   - Se nenhum item estiver `OWNED`: bloqueia com «Nenhum exemplar do lote está disponível no acervo.» e não permite continuar.
3. **Confirmação**:
   - Vendido/Trocado (individual): «Ao concluir, o exemplar sai do acervo e todos os anúncios ativos vinculados a ele serão encerrados. Deseja continuar?» com **Cancelar** e **Continuar para venda/troca** (leva à tela de negociação).
   - Desisti de vender: «Encerrar somente este anúncio? O exemplar continua no acervo e pode ser anunciado de novo depois.» com **Cancelar** e **Encerrar anúncio**.
   - Outro motivo: campo **Descrição do motivo** (obrigatório, até 200 caracteres, contador quando chegar ao limite), erro inline «Informe a descrição do motivo.» / «A descrição deve ter até 200 caracteres.»; aviso «Encerrar somente este anúncio? O exemplar continua no acervo.» com **Cancelar** e **Encerrar anúncio**.
4. **Resultado**: sucesso exibe «Anúncio encerrado.» / «Anúncio retirado. O exemplar continua no acervo.»; falha exibe mensagem em pt-BR (de `DomainError.Validation` ou genérica) e mantém o diálogo/estado sem alterar dados.

Bloqueios na lista:
- Reativar anúncio com exemplar fora do acervo/ausente: mensagem «Não é possível reativar: o exemplar X está fora do acervo (status) / não existe mais.» (em pt-BR; identificar o impedimento; em lote, listar o primeiro impedimento ou quantidade).
- Compartilhar anúncio encerrado: «Este anúncio está encerrado. Reative antes de compartilhar.» (para `WITHDRAWN`: texto atual «Este anúncio está retirado de circulação…»; para `CLOSED`: «Este anúncio está encerrado. Reative antes de compartilhar.»).
- Compartilhar anúncio ativo com exemplar fora do acervo: «Não é possível compartilhar: o exemplar X está fora do acervo / não existe mais.»

## Histórico de encerramentos (diálogo)

- Título «Histórico de encerramentos».
- Lista em ordem mais recente primeiro; cada item mostra motivo (rótulo pt-BR; «Motivo não informado» para `null`), descrição quando houver, data/hora quando houver, e vínculo quando houver («Venda concluída · R$ …» / «Troca concluída» conforme dados da negociação, sem expor id interno).
- Sem linhas de histórico (legado/registros de ações antigas): texto «Motivo não informado. Este anúncio foi encerrado por uma versão anterior ou por uma ação antiga.»
- Fechar por botão «Fechar» e botão/gesto Voltar.

## Cartão em Meus anúncios

- Estado atual com rótulos pt-BR: `Disponível` (`AVAILABLE`), `Reservado` (`RESERVED`), `Encerrado` (`CLOSED`) e `Retirado` (`WITHDRAWN`).
- Para `CLOSED`/`WITHDRAWN`: linha adicional com motivo e data (`Vendido em 28/12/2026 14:30`, `Trocado em …`, `Desisti de vender em …`, `Outro motivo em …`, ou `Motivo não informado`). Sem data exibida para legado/registro de ação antiga (não inventar).
- Ações: manter **Visualizar**, **Editar**, **Compartilhar** (com validação), **Reservar**, **Marcar disponível** e **Encerrar anúncio** para ativos. **Reativar** continua disponível para `CLOSED`/`WITHDRAWN`, sujeito à validação. As ações antigas **Negociação concluída** e **Retirar** não aparecem mais no cartão/menu.

## Strings novas (nomes propostos em `strings.xml`)

`ads_action_close`, `ads_close_title`, `ads_close_reason_sold`, `ads_close_reason_traded`, `ads_close_reason_gave_up`, `ads_close_reason_other`, `ads_close_reason_other_hint`, `ads_close_reason_required`, `ads_close_description_too_long`, `ads_close_batch_title`, `ads_close_batch_warning`, `ads_close_batch_empty`, `ads_close_confirm_sold`, `ads_close_confirm_traded`, `ads_close_confirm_gave_up`, `ads_close_confirm_other`, `ads_close_confirm_action_sold`, `ads_close_confirm_action_traded`, `ads_close_confirm_action_gave_up`, `ads_close_confirm_action_other`, `ads_close_success`, `ads_close_withdrawn_success`, `ads_close_error`, `ads_close_legacy_reason`, `ads_closure_history_title`, `ads_closure_history_empty`, `ads_closure_reason_sold`, `ads_closure_reason_traded`, `ads_closure_reason_gave_up`, `ads_closure_reason_other`, `ads_closure_reason_unknown`, `ads_closure_linked_sale`, `ads_closure_linked_trade`, `ads_reactivate_blocked_missing`, `ads_reactivate_blocked_not_owned`, `ads_share_blocked_closed`, `ads_share_blocked_out_of_collection`, `ads_share_blocked_missing`, `ads_close_nav_sold_title`, `ads_close_nav_traded_title`, `ads_close_saved_running`, `ads_close_saved_trade`. (Textos finais em pt-BR e revisão de acessibilidade em tarefas.)

## Acessibilidade

- Cada diálogo com título semântico, foco inicial no título/primeira opção, ordem de foco coerente, botões com rótulos claros, opções de motivo como `RadioButton`/linha tocável com alvo ≥ 48 dp e estado selecionado anunciado ao TalkBack.
- Campo de descrição com rótulo, erro inline anunciado (`liveRegion`/semântica de erro) e contador quando aplicável; ações desabilitadas quando inválidas.
- Não depender só de cor para estado/bloqueio; textos de consequência legíveis em contraste ≥ 4.5:1.
- `BackHandler`/botão Voltar fecha o diálogo (equivale a Cancelar), sem gravar; recriação de tela fecha diálogos transitórios sem efeitos colaterais; formulários pendentes preservam o texto em `SavedStateHandle` quando aplicável (descrição de motivo).
- Alvos ≥ 48 × 48 dp; fonte do sistema até 200% sem corte; `AlertDialog`/folha modal com rolagem quando necessário.

## Classes de janela

| Classe | Comportamento |
|---|---|
| Compacta (< 600 dp) | diálogos/folhas em largura disponível, conteúdo rolável, ações **Cancelar** e principal alcançáveis; textos quebram sem corte; lote em lista vertical rolável |
| Média (600–839 dp) | diálogos com largura de leitura limitada (~560 dp); sem esticar ações pela largura total; lista em grade existente preservada |
| Expandida (≥ 840 dp) | diálogo centralizado com largura limitada (ou painel se padrão existente); ações visíveis; sem conteúdo sobreposto |
| Paisagem compacta | rolagem vertical dentro do diálogo; sem rolagem horizontal; insets e dobra respeitados |
| Tema claro/escuro | tokens do tema; contraste mantido; estado não depende de cor |

## Navegação e retorno

- Origem `ads` → tela de negociação: ao concluir com sucesso, `popBackStack()` para `ads` + mensagem; ao cancelar/Voltar, `popBackStack()` para `ads` sem mensagem de sucesso.
- Origem `ads` → diálogos de Desisti/Outro: permanece em `ads`; fecha diálogo e mostra feedback.
- Origem exemplar/Duplicados → negociação: comportamento atual preservado (sem retorno forçado a `ads`), mas o hook transacional encerra os anúncios ativos e o histórico é atualizado.
- Botão Voltar do app e do dispositivo seguem as mesmas regras; rotação/recriação não perde seleção de motivo no fluxo de encerramento quando houver estado salvo (mínimo: descrição de Outro motivo preservada em `SavedStateHandle`).
