# UI Contract: Gerador de anúncios visuais

## Pontos de entrada

| Local | Ação | Condição | Rota |
|---|---|---|---|
| Detalhe do exemplar (`SubscreenTopBar`, slot `actions`) | **Gerar anúncio** (`AppActionButton` compacto `SECONDARY`, marca `ad_action_generate`) | exemplar `OWNED` e oferta `SALE`/`TRADE`/`BOTH` | `ads/edit?exemplarId={id}` |
| Catálogo (linha de atalhos, ao lado de Duplicados) | **Anúncios** | sempre | `ads` (tela **Meus anúncios**) |
| Meus anúncios (vazio e lista) | **Anúncio individual** / **Anúncio em lote** | exemplares disponíveis | `ads/edit` (individual) / seleção de lote dentro de `ads/edit?kind=batch` |
| Duplicados (cada exemplar disponível; seleção múltipla) | **Gerar anúncio** | oferta `SALE`/`TRADE`/`BOTH` | `ads/edit?exemplarId={id}` ou lote com selecionados |

Sem oferta/vendido/arquivado: a ação não aparece. Sem oferta, o detalhe continua explicando como marcar disponibilidade (texto existente ou ajuda contextual).

## Fluxo de edição em etapas (`AdEditorScreen`)

1. **Dados e foto**: foto do exemplar (seletor entre as fotos do próprio exemplar, padrão principal; espaço reservado se não houver), modelo, fabricante e escala somente leitura (não editáveis, não há série). Lote: lista dos exemplares selecionados, foto de cada um, quantidade, remover/adicionar itens (revalida disponibilidade).
2. **Preço e pagamento**: preço em R$ (individual) ou preços por unidade por item + preço do conjunto (lote), condição Fixo/Negociável (uma só para o anúncio inteiro), formas de pagamento (chips selecionáveis), Outra forma (texto), condição de pagamento (opcional, escolha única; texto se Outra).
3. **Retirada, contato e texto**: seletor **Exibir retirada**; ligado, cidade e UF obrigatórias, bairro e referência opcionais, frase de retirada; seletor **Exibir contato** + texto; texto promocional com sugestões e edição; botão **Salvar como preferências** (salva/limpa).
4. **Pré-visualização e arte**: modelo visual (Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo; Lote no lote), formato (Vertical/Quadrado), imagem renderizada, **Salvar**, **Compartilhar**, **Voltar** para etapas. Não há botão «Salvar anúncio»: tocar em **Salvar** ou **Compartilhar** grava o anúncio em Meus anúncios junto com a imagem final; sair sem salvar nem compartilhar não cria anúncio.

Regras:
- Avançar só com a etapa válida; erros em pt-BR junto ao campo e resumo no topo quando houver.
- Navegação Wizard: o editor mantém uma única rota com etapas internas. O cabeçalho exibe a seta **Voltar** (descrição acessível «Voltar»), o título, o indicador de etapa e a barra de progresso, sem botão **X**. A seta retorna à etapa anterior nas etapas 2, 3 e 4; na etapa 1, retorna à origem sem dados ou pede confirmação com dados pendentes. O botão **Cancelar** (secundário, alvo ≥ 48 dp) fica no rodapé nas quatro etapas e desiste do gerador: sem dados pendentes retorna direto à origem; com dados pendentes abre «Descartar alterações?» com «As alterações não salvas serão descartadas. Deseja realmente sair?», «Continuar editando» e «Descartar e sair». Confirmar descarta só o rascunho temporário e retorna direto à origem. O botão Voltar do Android segue a mesma regra da seta. Rodapé: etapas 1 a 3 com **Cancelar** e **Continuar**; etapa 4 com **Cancelar**, **Salvar** e **Compartilhar**.
- Voltar preserva os dados; sair com alterações não salvas pede confirmação (descartar/manter).
- **Salvar** com sucesso grava o anúncio e a imagem, retorna à tela de origem e exibe «Anúncio salvo.» (via `SavedStateHandle`/Snackbar). **Compartilhar** grava o anúncio e abre o seletor do Android, mas permanece na etapa 4: não é possível identificar com segurança conclusão ou cancelamento do seletor. Guardas evitam salvamento/compartilhamento duplicado.
- `discardDraft()` limpa o rascunho temporário e as chaves do `SavedStateHandle`, sem alterar anúncios salvos.
- Estado em `SavedStateHandle`; rotação, tema e recriação não perdem dados.
- Enquanto renderiza, botões de gerar/salvar/compartilhar ficam desabilitados com indicador.
- Gerar arte ou salvar anúncio nunca altera exemplar, oferta ou negociação.

## Classes de janela

| Classe | Layout |
|---|---|
| Compacta < 600 dp | uma coluna; etapas em `LinearProgressIndicator`; ações fixas no rodapé; pré-visualização em largura total com `ContentScale.Fit` |
| Média 600–839 dp | formulário com largura máxima de leitura (~560 dp); pré-visualização abaixo ou ao lado; lista em grade 2 colunas |
| Expandida ≥ 840 dp | dois painéis: formulário à esquerda (largura limitada), pré-visualização à direita; lista em grade; folhas modais podem virar painéis |
| Paisagem compacta | rolagem vertical; ações alcançáveis; sem rolagem horizontal; insets e dobra respeitados |

## Meus anúncios (`AdsListScreen`)

- Lista: miniatura (última arte gerada ou espaço reservado), título (modelo ou "Lote com N exemplares"), preço, estado (rótulo), data; `HorizontalDivider` antes das ações.
- Ações por item (MD3): no cartão ficam só **Visualizar** e **Editar** (ou **Reativar** e **Editar** quando Retirado), com alvo ≥ 48 dp; **Visualizar**/**Reativar** usam `FilledTonalButton` e **Editar** usa `OutlinedButton`; **Compartilhar** e as transições de estado ficam no menu ⋮ (`DropdownMenu`).
- **Visualizar** abre a arte em diálogo em tela cheia (`Dialog` com `usePlatformDefaultWidth = false`, fundo preto, `ContentScale.Fit`), com botão **X** de 48 dp no topo (`common_close`) e fechamento pelo botão/gesto Voltar (`BackHandler` + `onDismissRequest`).
- Máquina de estados: Disponível → Reservar, Negociação concluída, Retirar; Reservado → Marcar disponível, Negociação concluída, Retirar; Negociação concluída → Marcar disponível; Retirado → só **Reativar** (Compartilhar não aparece no menu). Negociação concluída pede confirmação.
- Criar anúncio: `SingleChoiceSegmentedButtonRow` com **Anúncio individual** / **Anúncio em lote**; o item ativo fica preenchido e leva ao editor respectivo.
- Vazio: texto explicando como marcar disponibilidade e gerar o primeiro anúncio; botões para individual/lote.
- Estado `CLOSED`: diálogo de confirmação explícita ("O estado do exemplar no acervo não muda"); `WITHDRAWN`: a lista oferece **Reativar** no cartão e no menu, e o editor mostra o aviso de bloqueio (item 58) sem o botão **Compartilhar**.
- Não existe exclusão definitiva de anúncio: o anúncio se retira de circulação (`WITHDRAWN`) e pode ser reativado.

## Acessibilidade e strings

- Chips de seleção do editor usam o `FilterChip` compartilhado de `core/ui` (laranja de seleção do tema, canto reto e borda mais grossa quando selecionados), igual à tela de fotos do exemplar.
- Rótulos semânticos em todos os campos e botões; `contentDescription` nas imagens ("Pré-visualização do anúncio"); ordem de foco = visual; alvos ≥ 48 dp; contraste ≥ 4.5:1; suporte a fonte do sistema 200%.
- Strings pt-BR em `strings.xml` (prefixo `ad_`): títulos, etapas, rótulos, erros (`ad_error_price`, `ad_error_payment`, `ad_error_other_payment`, `ad_error_contact`, `ad_error_pickup`, `ad_error_save`, `ad_error_render`), sugestões, frases de retirada, estados, confirmações.
- Marcas de teste (`AdTags`): `ad_action_generate`, `ad_list`, `ad_editor`, `ad_step`, `ad_price`, `ad_payment_chips`, `ad_pickup`, `ad_pickup_toggle`, `ad_contact_toggle`, `ad_promo`, `ad_template`, `ad_format`, `ad_preview_image`, `ad_viewer`, `ad_viewer_close`, `ad_save`, `ad_share`, `ad_status`, `ad_cancel`, `ad_next`.
- Strings de navegação/descarte: `ad_back` («Voltar», descrição acessível da seta), `ad_cancel` («Cancelar»), `ad_discard_title` («Descartar alterações?»), `ad_discard_message` («As alterações não salvas serão descartadas. Deseja realmente sair?»), `ad_discard_keep` («Continuar editando»), `ad_discard_confirm` («Descartar e sair»), `ad_saved` («Anúncio salvo.») e `RouteArgs.AD_SAVED_MESSAGE` para a mensagem exibida pela tela de origem.

## Mensagens de confirmação e erro

- **Negociação concluída**: confirmação explícita; explica que só o estado do anúncio muda.
- **Retirado**: explica que está fora de circulação e oferece reativar; não compartilha direto. Na lista não há **Compartilhar**; no editor de um anúncio Retirado o botão **Compartilhar** é substituído por um aviso destacado (Card com `errorContainer`, ícone `Warning`, padding 12 dp, texto em `onErrorContainer`) e o `AdEditorViewModel` bloqueia `onShare` com `ads_withdrawn_block_text` sem salvar.
- **Falha de geração**: mensagem clara, nada é salvo/compartilhado, botão **Tentar de novo**.
- **Permissão negada (API 26–28)**: explica que só o salvamento na galeria precisa da permissão; **Compartilhar** continua disponível.
- **Disponibilidade mudou** (FR-004 / P-27): antes de gerar, salvar ou compartilhar, o editor reconfere a disponibilidade atual dos exemplares no banco. (1) Individual indisponível: diálogo bloqueia a geração, informa o exemplar e oferece só **Voltar à seleção** (etapa 1). (2) Lote com itens indisponíveis e ao menos 2 disponíveis: diálogo lista os afetados e oferece **Continuar sem eles** (remove só os indisponíveis e refaz a conferência) ou **Voltar à seleção** (cancela, preserva o rascunho). (3) Lote com menos de 2 disponíveis: diálogo bloqueia, informa o motivo e oferece só **Voltar à seleção**. Nada é persistido antes da confirmação; a prévia não substitui a conferência; o acervo e a disponibilidade não são alterados. Textos: `ad_availability_title`, `ad_availability_individual_unavailable`, `ad_availability_batch_insufficient`, `ad_availability_batch_confirm`, `ad_availability_continue`, `ad_availability_return`.

## Encerramento

- Contrato alinhado ao comportamento implementado e encerrado em **2026-12-27** como **CONCLUÍDA COM RESSALVAS** (parecer APROVADO COM RESSALVAS, auditoria v5: [auditoria-gerador-anuncios-2026-12-27-v5.md](../../../docs/auditoria-gerador-anuncios-2026-12-27-v5.md)).
- Ressalvas não impeditivas (B-04, B-05, R-11, R-12): ver [encerramento-spec-038.md](../../../docs/encerramento-spec-038.md).
