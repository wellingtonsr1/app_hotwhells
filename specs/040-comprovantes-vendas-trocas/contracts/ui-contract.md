# UI Contract: Emissão Opcional de Comprovantes de Vendas e Trocas

**Feature**: `040-comprovantes-vendas-trocas` | **Data**: 2026-12-30 | **Spec**: [spec.md](../spec.md) | **Plano**: [plan.md](../plan.md)

## Rotas novas

| Rota | Destino | Argumentos | Origem | Retorno |
|---|---|---|---|---|
| `receipts/{negotiationId}` | Pré-visualização/emissão do comprovante | `negotiationId` (obrigatório) | Oferta pós-conclusão; ação do histórico | Volta à origem; no fluxo de anúncio, preserva o retorno a Meus anúncios e a mensagem existente |
| `settings/receipts` | **Ajustes → Comprovantes** | nenhum | Linha **Comprovantes** em Ajustes | Volta a Ajustes |

As rotas devem constar do manual e da cobertura de rotas (`manualRoutes`/`verifyManualHelp`). Nenhuma outra rota nova é necessária.

## Pontos de entrada e ações

| Local | Ação | Condição | Resultado |
|---|---|---|---|
| `NegotiationScreen` — diálogo de oferta | **Emitir comprovante** | Venda ou troca recém-concluída com sucesso, em qualquer fluxo, inclusive **Encerrar anúncio** | Abre `receipts/{negotiationId}`; negociação já persistida; não cria arquivo antes da confirmação |
| `NegotiationScreen` — diálogo de oferta | **Concluir sem comprovante** | Oferta aberta | Nenhum comprovante criado; segue o caminho atual (mensagem de conclusão ou retorno a Meus anúncios com mensagem existente) |
| `NegotiationHistoryScreen` — cartão de negociação | **Emitir comprovante** | Negociação `CLOSED`, tipo `SALE` ou `TRADE`, sem comprovante emitido | Abre `receipts/{negotiationId}` |
| `NegotiationHistoryScreen` — cartão de negociação | **Ver comprovante** | Negociação `CLOSED`, tipo `SALE` ou `TRADE`, com comprovante emitido | Abre `receipts/{negotiationId}` mostrando comprovante/revisão atual |
| Diálogo **Histórico de encerramentos** (Meus anúncios) — item de encerramento | **Emitir comprovante** / **Ver comprovante** | Encerramento com `negotiationId` de negociação `CLOSED` do tipo `SALE` ou `TRADE`; texto pela existência de comprovante | Abre `receipts/{negotiationId}`; não altera anúncio, encerramento, exemplar nem acervo; fechar o fluxo volta ao diálogo/lista atuais |
| Diálogo **Histórico de encerramentos** — item sem vínculo válido | nenhuma ação de comprovante | `negotiationId` ausente, negociação inexistente ou não elegível | Item mantém apenas os dados atuais do encerramento |
| `NegotiationHistoryScreen` — cartão | nenhuma ação de comprovante | `OPEN`, `RESERVED` ou `CANCELLED` | Cartão mantém comportamento atual; se aplicável, explica que só negociação concluída é elegível |
| `SettingsScreen` — grupo **Dados e backup** | **Comprovantes** | Sempre visível | Abre `settings/receipts` |
| `ReceiptPreviewScreen` | **Voltar** / botão Voltar do Android | Sempre | Volta sem criar comprovante se nada foi confirmado; se já emitido, mantém comprovante |
| `ReceiptPreviewScreen` | **Salvar** | Pré-visualização carregada e válida | Confirma a emissão, gera arquivo e abre seletor de destino (PDF) ou salva PNG na galeria |
| `ReceiptPreviewScreen` | **Compartilhar** | Pré-visualização carregada e válida | Confirma a emissão, gera arquivo e abre seletor nativo do Android |
| `ReceiptPreviewScreen` | **Imprimir** | Serviço de impressão disponível | Confirma a emissão com `format = PRINT` (sempre gera PDF, mesmo que o formato selecionado seja PNG) e abre o diálogo nativo de impressão; sem serviço, ação oculta/desabilitada com explicação |

## Diálogo de oferta pós-conclusão

- Título: **Negociação concluída**.
- Texto: **A negociação foi registrada com sucesso. Deseja emitir um comprovante?**
- Ações: **Emitir comprovante** (primária) e **Concluir sem comprovante** (secundária); exclusivo de acordo com o padrão de diálogos do app (M3, alvos ≥ 48 dp).
- Pode ser dispensado por Voltar/fora do diálogo? **Não** para a oferta inicial: a escolha explícita evita ambiguidade; Back do sistema equivale a **Concluir sem comprovante** e não cria comprovante.
- Oferta aparece somente depois de a negociação e efeitos existentes (exemplar, evento, encerramento de anúncios) terem sido persistidos com sucesso.
- No fluxo de anúncio, ao confirmar **Emitir comprovante** o retorno após a emissão deve ser **Meus anúncios** com a mensagem existente (`ads_close_saved_running`/`ads_close_saved_trade`); nenhuma mensagem é perdida.

## Histórico de negociação

- Cartão `CLOSED` de `SALE`/`TRADE` pode exibir **uma** ação textual/botão no próprio cartão ou menu contextual, sem multiplicar botões:
  - sem comprovante: **Emitir comprovante**;
  - com comprovante: **Ver comprovante** (rótulo deixa claro que é o mesmo comprovante; reemissão ocorre dentro da tela de comprovante).
- Mostrar código de exibição e revisão atual quando houver comprovante (ex.: `CP-7F3A9C2B1D4E · rev. 2`), ou apenas o código em espaço compacto.
- Não mostrar ação para negociação `OPEN`, `RESERVED` ou `CANCELLED`.

## Tela `receipts/{negotiationId}`

### Estados

- **Carregando**: indicador e texto «Carregando comprovante…».
- **Inelegível**: mensagem específica (negociação inexistente, aberta/reservada, cancelada ou sem dados mínimos); sem botões de salvar/compartilhar/imprimir; apenas **Voltar**.
- **Pronta**: pré-visualização + controles + ações.
- **Gerando**: indicador («Gerando comprovante…»), ações desabilitadas, cancelamento seguro quando possível.
- **Erro**: mensagem clara em pt-BR (inline/banner + snackbar), ação **Tentar novamente** quando seguro; Voltar preservado.
- **Emitida**: feedback com código e revisão (ex.: «Comprovante CP-7F3A9C2B1D4E emitido · revisão 1.»); se salvou/compartilhou/imprimiu, comportamento do destino é mantido.

### Conteúdo

1. **Barra superior**: título «Comprovante», seta Voltar, ação de ajuda contextual.
2. **Resumo de privacidade**: antes de compartilhar, linha/tarja com «Inclui valores» / «Valores ocultos», «Inclui participantes» / «Participantes ocultos» e lembrete «Documento particular de negociação — não substitui documento fiscal ou comprovante bancário.». Se ocultar dados, atualiza imediatamente.
3. **Pré-visualização**: mostra as páginas/partes do documento no formato escolhido (PDF: páginas A4; PNG: partes numeradas), com fundo claro e proporção correta, sem cortes; em expandida, painel à direita; em compacta, acima dos controles.
4. **Acessibilidade da pré-visualização**: cada página/parte tem descrição semântica («Página 1 de 2 do comprovante»); seção expansível **Conteúdo do comprovante** oferece resumo textual dos campos exibidos e omitidos, na ordem do documento, para TalkBack.
5. **Ajustes da emissão**:
   - **Formato**: PDF (padrão ou preferência) / PNG;
   - **Exibir**: switches para Fotos, Valores, Participantes, Observações, Identificação visual do app; seção expansível **Detalhes do exemplar** com Código do fabricante, Série, Escala, Cor, Variante, Estado de conservação;
   - **Personalização** (expansível): Nome de exibição, Nome da coleção, Nome comercial/apelido, Logotipo (escolher/trocar/remover); campos opcionais pré-preenchidos pelas preferências; alterações aqui valem para esta revisão e não alteram dados originais nem padrões sem salvar em Ajustes;
   - **Legado**: aviso visível quando `snapshot_source = LEGACY_AT_EMISSION`: «Dados disponíveis na primeira emissão. O cadastro pode ter mudado após a negociação.»
6. **Ações inferiores**: **Salvar**, **Compartilhar**, **Imprimir** (quando disponível). Evitar botão fixo cobrindo conteúdo: barra inferior dentro do layout/insets ou rolagem com folga; alvos ≥ 48 dp; rótulos completos.

### Regras de interação

- Alterar opção não grava comprovante nem altera a negociação; atualiza apenas a pré-visualização (com debounce; geração em IO).
- **Voltar** antes de qualquer confirmação não cria snapshot/comprovante/revisão.
- Confirmar **Salvar/Compartilhar/Imprimir** cria a revisão (primeira vez: comprovante + revisão 1; depois: próxima revisão) e gera o arquivo. Cancelar o seletor do Android depois de confirmar NÃO apaga o comprovante nem a negociação; não exibir erro de negociação.
- Toques repetidos e ações simultâneas são bloqueados pelo estado `working` e pelo `request_id`/idempotência do repositório.
- Falha de geração não cria registro; falha de persistência não deixa registro pela metade; falha ao salvar/compartilhar/imprimir informa e permite tentar de novo com o comprovante já emitido (reemissão) ou nova tentativa da entrega, sem alterar negociação.
- Em rotação/recriação, preservar em `SavedStateHandle`: negociação, formato, opções e campos de personalização em edição; reiniciar a pré-visualização se necessário sem perder a negociação.
- **Imprimir** sempre gera PDF e registra a revisão com `format = PRINT`; a preferência de formato continua limitada a PDF/PNG e `PRINT` nunca é salvo em `receipts.preferences`.

## Tela `settings/receipts` (Ajustes → Comprovantes)

- Título: **Comprovantes**; seta Voltar; ajuda contextual.
- Seções:
  1. **Formato preferido**: PDF (padrão) / PNG.
  2. **Identificação do colecionador** (opcional): Nome de exibição, Nome da coleção, Nome comercial/apelido; contadores/limites; nenhum obrigatório.
  3. **Logotipo** (opcional): botão **Selecionar logotipo** com o seletor de imagens já usado no app (Photo Picker/SAF), cópia para armazenamento privado pelo `ReceiptFileStore`, pré-visualização, remover; validação de tipo/tamanho/dimensões; mensagem clara se inválido ou se o seletor/permissão for negado; sem logotipo o comprovante funciona.
  4. **Exibir por padrão**: switches — Fotos (ligado), Valores (ligado), Participantes (**desligado**), Observações (ligado), Identificação visual do app (ligado), e **Detalhes do exemplar** (Código do fabricante, Série, Escala, Cor, Variante, Estado de conservação — todos ligados).
- Ações: **Salvar** (persiste em `app_setting` chave `receipts.preferences`; feedback de sucesso/erro) e Voltar/Cancelar (descarta alterações não salvas; se houver alterações, confirmar descarte quando o padrão do app exigir).
- Nenhuma configuração obrigatória impede a emissão; restaurar padrões não é necessário (o usuário pode desligar/ligar manualmente).

## Mensagens e erros (pt-BR; chaves propostas `receipt_*`)

- Sucesso: «Comprovante emitido.» / «Comprovante salvo.» / «Comprovante compartilhado.» (quando o seletor abrir) / «Comprovante enviado para impressão.» / «Preferências de comprovante salvas.»
- Elegibilidade: «Esta negociação ainda não foi concluída.», «Negociação cancelada não gera comprovante.», «Negociação não encontrada.», «Esta negociação não tem dados suficientes para um comprovante.»
- Geração: «Não foi possível gerar o comprovante. Tente novamente.», «Não foi possível carregar a foto do exemplar; o comprovante será gerado sem ela.»
- Armazenamento: «Não há espaço suficiente para salvar o comprovante.», «Não foi possível salvar o comprovante. Escolha outro destino.», «Permissão negada para salvar a imagem.»
- Compartilhamento/impressão: «Não foi possível compartilhar o comprovante.», «Não há serviço de impressão disponível neste aparelho.»
- Legado: «Dados disponíveis na primeira emissão. O cadastro pode ter mudado após a negociação.»

Os nomes finais das strings devem ser adicionados em `strings.xml` com namespace `receipt_`; nenhuma string técnica ou dado sensível em log.

## Acessibilidade

- Títulos semânticos (`heading`), botões com rótulo/ação clara, switches com estado anunciado, campos com rótulo e erro inline, listas de opções com `Role`/seleção.
- Ordem de foco: barra superior → resumo de privacidade → pré-visualização (com descrição e resumo textual) → ajustes → ações inferiores.
- Progresso anunciado (`liveRegion`/texto acessível); erros anunciados e associados à ação; não depender só de cor (estado do switch tem texto/posição além da cor).
- Contraste ≥ 4.5:1; alvos ≥ 48 × 48 dp; fonte do sistema até 200% sem corte/truncamento; rolagem quando necessário; pré-visualização não é a única forma de acessar os dados (resumo textual).
- Imagens decorativas sem descrição repetida; imagem do comprovante tem descrição de página/parte, não leitura de texto pixelado como única fonte.

## Classes de janela e temas

| Classe | Pré-visualização | Ajustes → Comprovantes | Diálogo de oferta |
|---|---|---|---|
| Compacta (< 600 dp) | Coluna única: prévia + resumo + controles + ações; rolagem | Coluna única; rolagem; campos em largura total | Largura padrão M3, botões empilhados se necessário |
| Média (600–839 dp) | Coluna única com largura limitada; prévia maior | Coluna limitada; grupos visíveis | Centralizado |
| Expandida (≥ 840 dp) | Dois painéis: controles/ajustes à esquerda, pré-visualização à direita com rolagem independente | Largura limitada/duas colunas quando couber | Centralizado |

- Retrato e paisagem; tablet e dobrável: respeitar insets de barras, câmera e dobra; sem conteúdo sob botões fixos; sem corte de cabeçalhos/títulos.
- Tema claro e escuro do app suportados; o documento/prévia mantém fundo claro e contraste de leitura; nunca gerar PDF/PNG com fundo escuro por causa do tema.
- Fonte 200%: layouts crescem verticalmente, sem truncar rótulos de ações; botões podem quebrar linha/empilhar.

## Strings e test tags propostas

- Tags (`ReceiptTags`): `receipt_offer_dialog`, `receipt_offer_emit`, `receipt_offer_decline`, `receipt_preview`, `receipt_preview_page_{n}`, `receipt_preview_summary`, `receipt_format_pdf`, `receipt_format_png`, `receipt_option_{photos,values,participants,notes,app_branding,manufacturer_code,series,scale,color,variant,condition}`, `receipt_identity_{display_name,collection_name,alias,logo}`, `receipt_action_save`, `receipt_action_share`, `receipt_action_print`, `receipt_action_back`, `receipt_progress`, `receipt_error`, `receipt_retry`, `receipt_history_action_{negotiationId}`, `receipt_closure_action_{closureId}`, `receipt_settings`, `receipt_settings_save`, `receipt_settings_logo`, `receipt_legacy_notice`.
- Strings: `receipt_*` em pt-BR; textos finais revisados na implementação com testes de acessibilidade e de conteúdo.

## Manual e ajuda contextual

- Adicionar ajuda contextual (`HelpTopBarAction`) nas telas `receipts/{negotiationId}` e `settings/receipts` e apontar para tópicos documentados.
- Atualizar `docs/manual/MANUAL_USUARIO_COMPLETO.md` com capítulo próprio de **Comprovantes**, incluindo: como emitir na conclusão, como emitir depois, personalizar, ocultar valores/dados, salvar, compartilhar, imprimir, reemitir, limitações (lote/misto, forma de pagamento/desconto/pagador inexistentes), diferença entre comprovante particular e documento fiscal, e perguntas frequentes/tratamento de problemas.
- Atualizar `INDICE_FUNCIONALIDADES.md` com as rotas novas e executar `:app:generateManualHelp`; manter `verifyManualHelp`, `ManualCoverageTest`, `HelpContextualCoverageTest` e testes equivalentes verdes.
