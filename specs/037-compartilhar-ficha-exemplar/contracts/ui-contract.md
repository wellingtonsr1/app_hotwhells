# UI Contract: Compartilhar a ficha do exemplar

## Entrada

| Origem | Elemento | Rótulo | Regra |
|---|---|---|---|
| Detalhe do exemplar (`exemplar/{exemplarId}`) | Ação na barra superior (`SubscreenTopBar`, slot `actions`), `AppActionButton` compacto `SECONDARY`, marca `exemplar_share` | `ficha_share` («Compartilhar») | Sempre visível quando o exemplar carregou; oculta em `loading` e `notFound`. Em 360 dp com fonte 200% segue o mesmo comportamento das outras ações da barra (o componente quebra ou o título cede espaço; nenhum rótulo é cortado). |

Nenhuma rota nova. Nenhuma outra tela oferece a ação nesta versão (FR-001).

## Folha de confirmação (de cima para baixo)

`ModalBottomSheet` com `WindowInsets.safeDrawing`, rolagem interna e altura limitada à janela; título «Compartilhar ficha». Conteúdo:

1. **Cabeçalho da ficha**: `fabricante · modelo · variante` e código interno.
2. **Sempre incluído** (somente leitura, sem caixa): fabricante, modelo, variante e ano, série e número na série, número na coleção, código interno, condição, condição da embalagem, situação (quando diferente de possuído), fotos e QR de identificação. Quando não há foto, mostrar o aviso `ficha_no_photos_warning` («Este exemplar não tem fotos. A ficha será gerada sem fotos.»).
3. **Campos opcionais**: linhas com caixa de seleção (`Checkbox` ou `Switch`) apenas para os opcionais que têm dado no exemplar:
   - `ficha_field_location` — Localização (mostra o caminho do local como apoio);
   - `ficha_field_notes` — Notas;
   - `ficha_field_acquisition_date` — Data de aquisição;
   - `ficha_field_purchase_price` — Valor de compra (mostra o valor como apoio; financeiro);
   - `ficha_field_estimated_value` — Valor estimado (mostra «Estimativa · data · fonte» como apoio; financeiro).
   Todos começam **desmarcados** em toda abertura. Cada linha tem área de toque ≥ 48 dp e o texto inteiro quebra linha em fonte 200%.
4. **Formato**: duas opções mutuamente exclusivas (`RadioButton` em linha ou em cartões), `ficha_format_label`:
   - `ficha_format_pdf` — PDF (padrão; «Todas as fotos, paginado»);
   - `ficha_format_image` — Imagem («Foto principal em uma página»).
5. **Aviso de privacidade**: `ficha_privacy_note` («Valores financeiros, localização, notas e data de aquisição só entram se você marcar acima.»).
6. **Ações no rodapé**: «Gerar e compartilhar» (`PRIMARY`, largura pelo conteúdo, desabilitado durante leitura/geração) e «Cancelar» (`SECONDARY`). Em altura compacta as ações continuam visíveis; a lista rola. Enquanto gera: indicador de andamento no botão e texto «Gerando ficha…»; toque duplo ignorado.
7. **Erro**: mensagem `ficha_error_load` ou `ficha_error_generate` dentro da folha, com o botão «Tentar de novo» (`SECONDARY`) e «Cancelar». Não abre o seletor.

Fechar a folha por gesto para baixo, «Cancelar», fora da folha ou Voltar do sistema: gera nenhum arquivo novo e descarta o temporário; as opções se perdem. Voltar durante a geração: cancela e não abre o seletor.

## Interações

| Toque | Efeito |
|---|---|
| «Compartilhar» no detalhe | Abre a folha com o padrão seguro (PDF, nenhum opcional marcado) |
| Marcar/desmarcar opcional | Atualiza `FichaOptions.enabledFields`; não altera os dados do exemplar |
| Escolher PDF ou Imagem | Atualiza `FichaOptions.format` |
| «Gerar e compartilhar» | Lê a ficha atual, gera o arquivo no formato escolhido e abre o seletor do Android com o arquivo. Depois de gerado, a folha permanece aberta se o usuário voltar do seletor |
| «Cancelar» / fechar | Descarta a folha e limpa `cacheDir/fichas` |
| «Tentar de novo» | Repete a leitura (se falhou ao abrir) ou a geração (se falhou ao gerar) |
| Voltar do sistema | Fecha a folha, não o detalhe, quando a folha está aberta |

O seletor do Android é aberto com `Intent.createChooser`; o app não escolhe destino nem faz envio automático.

## Acessibilidade

- Ação «Compartilhar» tem rótulo visível e `contentDescription` próprio; alvo ≥ 48 dp.
- Cada opcional tem rótulo associado à caixa (nó mesclado com texto do campo e do apoio) e estado marcado/desmarcado lido pelo leitor de tela.
- As opções de formato usam `selectableGroup`/`Role.RadioButton`; seleção visível por forma além de cor (ponto do `RadioButton`).
- Ordem de foco = ordem visual: cabeçalho → fixos → opcionais → formato → aviso → ações.
- Contraste do texto e dos controles nos temas claro e escuro; nenhuma cor fixa na folha.
- Fonte do sistema até 200% sem corte, elipse ou sobreposição em 360 dp; largura a partir de 360 dp e tablet.
- Aviso de privacidade e aviso sem fotos são texto simples, não dependem só de cor.
- Botão em geração informa o estado («Gerando ficha…») e fica desabilitado.

## Classes de janela

- **Compacta (< 600 dp)**: folha de largura total; lista rola; ações no rodapé em linha quando couberem e empilhadas quando não; em paisagem (±360 dp de altura) a lista rola e o rodapé com as ações fica fixo e visível.
- **Média (600–839 dp)**: folha com largura máxima de leitura (~560 dp) centralizada.
- **Expandida (≥ 840 dp)**: folha ou painel central com a mesma largura máxima de leitura; ações mantêm ordem visual e de foco.
- **Insets e dobra**: `WindowInsets.safeDrawing` na folha; em duas janelas cada lado usa a área do seu contêiner.
- **Rotação/mudança de janela**: opções marcadas e formato permanecem enquanto a folha está aberta.

## Strings (pt-BR em `values/strings.xml`)

| Chave | Texto |
|---|---|
| `ficha_share` | Compartilhar |
| `ficha_sheet_title` | Compartilhar ficha |
| `ficha_always_included` | Sempre incluído |
| `ficha_optional_fields` | Campos opcionais |
| `ficha_field_location` | Localização |
| `ficha_field_notes` | Notas |
| `ficha_field_acquisition_date` | Data de aquisição |
| `ficha_field_purchase_price` | Valor de compra |
| `ficha_field_estimated_value` | Valor estimado |
| `ficha_estimated_hint` | Estimativa%1$s |
| `ficha_format_label` | Formato |
| `ficha_format_pdf` | PDF |
| `ficha_format_pdf_hint` | Todas as fotos, paginado |
| `ficha_format_image` | Imagem |
| `ficha_format_image_hint` | Foto principal em uma página |
| `ficha_no_photos_warning` | Este exemplar não tem fotos. A ficha será gerada sem fotos. |
| `ficha_privacy_note` | Valores financeiros, localização, notas e data de aquisição só entram se você marcar acima. |
| `ficha_generate` | Gerar e compartilhar |
| `ficha_generating` | Gerando ficha… |
| `ficha_cancel` | Cancelar |
| `ficha_retry` | Tentar de novo |
| `ficha_loading` | Carregando ficha… |
| `ficha_error_load` | Não foi possível carregar a ficha deste exemplar. |
| `ficha_error_generate` | Não foi possível gerar a ficha. Tente de novo. |
| `ficha_document_title` | Ficha do exemplar |
| `ficha_section_identification` | Identificação |
| `ficha_section_condition` | Condição e situação |
| `ficha_section_photos` | Fotos |
| `ficha_section_optional` | Dados opcionais |
| `ficha_label_manufacturer` | Fabricante |
| `ficha_label_model` | Modelo |
| `ficha_label_variant` | Variante |
| `ficha_label_year` | Ano |
| `ficha_label_series` | Série |
| `ficha_label_series_number` | Número na série |
| `ficha_label_collection_number` | Número na coleção |
| `ficha_label_code` | Código |
| `ficha_label_condition` | Condição |
| `ficha_label_packaging` | Embalagem |
| `ficha_label_status` | Situação |
| `ficha_label_location` | Localização |
| `ficha_label_notes` | Notas |
| `ficha_label_acquisition_date` | Data de aquisição |
| `ficha_label_purchase_price` | Valor de compra |
| `ficha_label_estimated_value` | Valor estimado |
| `ficha_generated_at` | Gerado por Diecast Collector em %1$s |
| `ficha_caption` | Ficha de %1$s |

Rótulos de condição, embalagem e situação reutilizam as strings já existentes do app (`exemplar_condition_*`, `exemplar_packaging_*`, `exemplar_status_*` ou equivalentes); não duplicar texto.

## Marcas de teste (`FichaTags` no `:app`)

| Constante | Valor | Uso |
|---|---|---|
| `SHARE_ACTION` | `exemplar_share` | Botão «Compartilhar» na barra do detalhe |
| `SHEET` | `ficha-sheet` | Raiz da folha |
| `ALWAYS` | `ficha-always` | Bloco sempre incluído |
| `OPTIONAL_PREFIX` | `ficha-option-` | Prefixo das linhas opcionais (`ficha-option-LOCATION`, etc.) |
| `FORMAT_PREFIX` | `ficha-format-` | Prefixo das opções de formato (`ficha-format-PDF`, `ficha-format-IMAGE`) |
| `NO_PHOTOS` | `ficha-no-photos` | Aviso de exemplar sem fotos |
| `GENERATE` | `ficha-generate` | Botão Gerar e compartilhar |
| `CANCEL` | `ficha-cancel` | Botão Cancelar |
| `RETRY` | `ficha-retry` | Botão Tentar de novo |
| `PROGRESS` | `ficha-progress` | Indicador de geração |
