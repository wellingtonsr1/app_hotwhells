# Feature Specification: Compartilhar a ficha do exemplar

**Feature Branch**: `037-compartilhar-ficha-exemplar`

**Created**: 2026-12-24

**Status**: Draft

**Input**: User description: "Compartilhar a ficha do exemplar (ideia 2 em docs/ideias-recursos.md): botão «Compartilhar» que gera imagem ou PDF da ficha (fotos, dados, condição, valor e QR de identificação) e abre o seletor do Android. Útil em trocas, vendas e grupos de colecionadores. Risco: expor dados financeiros por engano; pedir confirmação do que entra na ficha."

## Clarifications

### Session 2026-12-24

- Q: Quais dados entram sempre e quais são opcionais? → A: sempre: identificação, condição, situação, fotos e QR; opcionais, todos desligados por padrão: localização, notas, data de aquisição, valor de compra e valor estimado.
- Q: O colecionador deve poder escolher quais fotos entram na ficha? → A: não; o PDF inclui todas as fotos do exemplar e a imagem inclui a foto principal.
- Q: O que a ficha em imagem deve mostrar? → A: uma página única com a foto principal, dados, condição, valor escolhido e QR; o PDF leva todas as fotos, paginando quando precisar.
- Q: De onde o colecionador deve poder compartilhar a ficha? → A: somente do detalhe do exemplar.
- Q: As escolhas de campos e formato devem ser lembradas na próxima vez? → A: não; cada abertura volta ao padrão seguro, com financeiros e pessoais desligados.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Compartilhar a ficha de um exemplar (Priority: P1)

O colecionador abre o detalhe de um exemplar, toca em **Compartilhar**, confirma o que entra na ficha e escolhe o formato. O app gera a ficha e abre o seletor do Android para enviar o arquivo a outra pessoa. Serve para mostrar um exemplar em trocas, vendas e grupos de colecionadores sem foto solta nem captura de tela.

**Why this priority**: É o valor central da ideia 2. Sozinho já substitui a captura de tela e a foto solta.

**Independent Test**: Abrir um exemplar com foto, tocar em **Compartilhar**, confirmar as opções padrão, escolher PDF e conferir que o seletor do Android abre com um arquivo de ficha válido.

**Acceptance Scenarios**:

1. **Given** um exemplar no detalhe, **When** o colecionador toca em **Compartilhar**, **Then** aparece a confirmação do conteúdo da ficha, com os campos que entram e os que ficam de fora.
2. **Given** a confirmação aberta, **When** o colecionador confirma em PDF, **Then** o app gera a ficha em PDF e abre o seletor do Android com esse arquivo.
3. **Given** a confirmação aberta, **When** o colecionador escolhe imagem e confirma, **Then** o app gera a ficha em imagem e abre o seletor do Android com esse arquivo.
4. **Given** o seletor do Android aberto, **When** o colecionador escolhe um destino e envia, **Then** o destinatário recebe a ficha legível, com os dados confirmados.
5. **Given** a confirmação aberta, **When** o colecionador cancela, **Then** nenhum arquivo é gerado e nada é compartilhado.

---

### User Story 2 - Controlar o que entra na ficha (Priority: P1)

Antes de gerar o arquivo, o colecionador vê o que entra na ficha e pode ligar ou desligar os dados opcionais. Valores financeiros ficam desligados por padrão, para não expor compra ou valor estimado por engano.

**Why this priority**: O risco apontado na ideia é justamente expor dados financeiros sem querer. Sem essa confirmação, a ficha não é segura para compartilhar.

**Independent Test**: Abrir a confirmação e conferir que os dados de identificação, condição e fotos entram por padrão; preço de compra, valor estimado, localização e notas ficam desligados; ligar um campo opcional e conferir que ele aparece na ficha gerada; desligar e conferir que ele não aparece.

**Acceptance Scenarios**:

1. **Given** a confirmação aberta, **When** ela aparece pela primeira vez, **Then** os dados de identificação, a condição, as fotos e o QR de identificação estão incluídos, e os dados financeiros (valor de compra e valor estimado) estão fora por padrão.
2. **Given** a confirmação aberta, **When** o colecionador liga o valor de compra ou o valor estimado, **Then** a ficha gerada mostra esse valor; quando desligado, o valor não aparece no arquivo.
3. **Given** um campo opcional desligado, **When** a ficha é gerada, **Then** o campo não aparece no corpo, no nome do arquivo nem nos metadados do arquivo.
4. **Given** um exemplar sem algum dado opcional, **When** a confirmação é exibida, **Then** o campo indisponível não é oferecido e não bloqueia o compartilhamento.
5. **Given** a confirmação alterada, **When** o colecionador sai sem compartilhar e volta depois, **Then** os opcionais voltam ao padrão (financeiros desligados).

---

### User Story 3 - Ficha completa, legível e fiel ao exemplar (Priority: P2)

A ficha gerada mostra fotos nítidas, dados completos, condição, valor quando escolhido e o QR de identificação, em layout legível tanto na tela quanto impresso ou encaminhado em conversa.

**Why this priority**: A ficha só tem valor se quem recebe conseguir ler e identificar o exemplar. Corrige também o layout para telas pequenas e fontes grandes na hora da confirmação.

**Independent Test**: Gerar uma ficha PDF de um exemplar com várias fotos, condição, notas e valor; abrir o PDF em outro app e conferir todos os blocos; gerar a imagem do mesmo exemplar e conferir que a foto principal, os dados, a condição, o valor e o QR legível aparecem.

**Acceptance Scenarios**:

1. **Given** um exemplar com mais de uma foto, **When** o PDF é gerado, **Then** todas as fotos do exemplar aparecem na ficha, sem corte e na ordem de exibição da galeria.
2. **Given** um exemplar com foto principal, **When** a ficha em imagem é gerada, **Then** a foto principal aparece junto dos dados, da condição, do valor escolhido e do QR.
3. **Given** a ficha gerada, **When** o QR é lido, **Then** ele contém o identificador do exemplar já usado nas etiquetas, gerado no aparelho, sem internet.
4. **Given** um exemplar sem fotos, **When** a confirmação é exibida, **Then** o app avisa que a ficha sairá sem fotos e permite continuar ou cancelar.
5. **Given** a confirmação em 360 dp com fonte do sistema em 200%, **When** a tela é exibida, **Then** os rótulos e as opções ficam inteiros, sem corte nem sobreposição, e os controles têm área de toque acessível.
6. **Given** a ficha gerada, **When** ela é aberta em tema claro ou escuro do aparelho, **Then** o arquivo continua legível; o visual da ficha não depende do tema do app.

---

### Edge Cases

- Exemplar sem fotos: a ficha é gerada sem o bloco de fotos, com aviso na confirmação.
- Exemplar com muitas fotos: o PDF cresce em páginas e continua legível; a imagem usa a foto principal.
- Exemplar vendido, trocado, arquivado ou em negociação: o compartilhamento continua disponível no detalhe, com a situação atual do exemplar na ficha.
- Exemplar sem valor de compra, sem valor estimado, sem localização ou sem notas: o campo correspondente não é oferecido nem aparece vazio na ficha.
- Notas longas: o texto quebra linha e a ficha cresce em altura ou páginas, sem cortar o conteúdo.
- Falha ao gerar o arquivo (sem espaço, foto ausente ou erro de leitura): o app mostra mensagem clara, não abre o seletor e permite tentar de novo.
- Foto do exemplar ausente no armazenamento: a ficha é gerada sem essa foto e o restante continua.
- Cancelamento do seletor do Android: o arquivo temporário não fica disponível para sempre nem aparece na galeria.
- Escolhas de campos e formato não são lembradas: cada abertura de **Compartilhar** volta ao padrão seguro, com financeiros e dados pessoais desligados.
- Giro da tela ou mudança de tamanho da janela na confirmação: a escolha marcada continua na mesma confirmação.
- Dois toques seguidos em **Compartilhar** ou em **Gerar**: o app ignora o segundo toque enquanto gera.
- Compartilhamento repetido do mesmo exemplar: gera um arquivo novo a cada vez, sem acumular lixo permanente.

### Comportamento por classe de janela

A confirmação usa a mesma linguagem do app: uma folha inferior ou tela de apoio com lista de campos, escolha do formato e ações no rodapé.

- **Compacta (< 600 dp)**: retrato e paisagem. Lista de campos em uma coluna; ações no rodapé com largura pelo conteúdo, empilhando quando faltar espaço. Em paisagem com pouca altura, a lista rola e as ações continuam visíveis.
- **Média (600–839 dp)**: a mesma composição, com largura máxima de leitura e conteúdo centralizado.
- **Expandida (≥ 840 dp)**: confirmação em painel central com largura máxima de leitura; ações mantêm a ordem visual e a ordem de foco.
- **Insets e dobra**: a folha respeita `WindowInsets.safeDrawing`; em modo tenda/duas janelas cada lado usa a área do seu contêiner.
- **Altura compacta** (paisagem em celular): o layout reduz margens antes de cortar texto; nenhum controle sai da área tocável.
- **Rotação ou mudança de janela**: a seleção de campos e de formato permanece.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O detalhe de um exemplar MUST oferecer a ação "Compartilhar"; nenhuma outra tela oferece essa ação nesta versão.
- **FR-002**: Ao tocar em "Compartilhar", o sistema MUST exibir uma confirmação do conteúdo da ficha antes de gerar qualquer arquivo, listando os campos incluídos e os excluídos.
- **FR-003**: A confirmação MUST permitir ligar e desligar os dados opcionais: localização, notas, data de aquisição, valor de compra e valor estimado. Todos os opcionais, inclusive os dados financeiros (valor de compra e valor estimado), MUST começar desligados em toda abertura; as escolhas MUST NOT ser lembradas entre compartilhamentos. Quando o valor estimado entrar, a ficha MUST identificá-lo como estimativa, com a data e a fonte disponíveis (Art. IV.8).
- **FR-004**: A confirmação MUST oferecer os formatos PDF e imagem; o usuário MUST escolher um antes de gerar. Em imagem, a ficha MUST ser uma página única com a foto principal, os dados, a condição, os valores escolhidos e o QR.
- **FR-005**: A ficha MUST incluir sempre: fabricante, modelo, variante (nome e ano, quando houver), série e número na série quando houver, código interno, condição, condição da embalagem quando houver, fotos disponíveis e QR de identificação. A situação do exemplar (possuído, vendido, trocado, arquivado, em negociação) MUST aparecer sempre que for diferente de possuído. Esses itens MUST NOT poder ser retirados na confirmação.
- **FR-006**: Em PDF, a ficha MUST incluir todas as fotos do exemplar, sem corte, na ordem da galeria; em imagem, a ficha MUST incluir somente a foto principal. O colecionador MUST NOT escolher quais fotos entram nesta versão.
- **FR-007**: O QR de identificação MUST conter o mesmo identificador do exemplar já usado nas etiquetas, ser gerado no aparelho e não depender de internet.
- **FR-008**: Todo dado desligado na confirmação MUST ficar ausente do corpo, do nome do arquivo e dos metadados do arquivo gerado.
- **FR-009**: O sistema MUST abrir o seletor do Android para compartilhar o arquivo gerado e MUST NOT solicitar permissão nova para isso.
- **FR-010**: O compartilhamento MUST ser somente leitura: nenhum exemplar, foto, valor, local ou negociação pode ser criado, alterado ou apagado.
- **FR-011**: Exemplares sem fotos MUST gerar a ficha sem o bloco de fotos, após aviso na confirmação; a falta de um dado opcional MUST NOT impedir o compartilhamento.
- **FR-012**: Se a geração falhar, o sistema MUST mostrar uma mensagem clara, MUST NOT abrir o seletor do Android e MUST permitir tentar de novo.
- **FR-013**: Enquanto gera, o sistema MUST indicar o andamento e MUST ignorar toques repetidos.
- **FR-014**: Arquivos gerados MUST ficar em armazenamento temporário do app e MUST ser descartados quando não forem mais necessários; eles MUST NOT aparecer na galeria nem acumular lixo permanente.
- **FR-015**: A confirmação MUST seguir o tema e a escala de fonte do sistema, com rótulos inteiros, área de toque acessível, descrição para leitor de tela e ordem de foco igual à ordem visual.
- **FR-016**: O arquivo gerado MUST ter visual próprio de ficha (independente do tema do app), com o nome do app, a data de geração e o código interno no rodapé ou no cabeçalho.
- **FR-017**: O manual do usuário e a ajuda contextual do detalhe do exemplar MUST explicar como compartilhar a ficha e quais dados são opcionais.
- **FR-018**: A funcionalidade MUST funcionar offline, sem conta e sem serviço externo.

### Key Entities

- **Exemplar**: unidade física do acervo; a ficha usa identificação da variante e do modelo, código interno, condição, condição da embalagem, situação e fotos. Nenhum dado novo é criado no acervo.
- **Ficha do exemplar**: arquivo gerado (PDF ou imagem) com o recorte confirmado pelo colecionador; existe só como arquivo temporário para compartilhar.
- **Opções da ficha**: escolha de formato e de campos opcionais na confirmação; existe somente em memória, sem persistência.
- **QR de identificação**: símbolo gerado a partir do mesmo identificador já usado nas etiquetas do exemplar.
- **Dados financeiros**: valor de compra e valor estimado do exemplar; entram na ficha somente quando o colecionador liga o campo correspondente.

## Success Criteria *(mandatory)*

- **SC-001**: A partir do detalhe de um exemplar, o colecionador chega ao seletor do Android em até 3 toques depois de confirmar o conteúdo.
- **SC-002**: Em 100% das fichas geradas com os padrões, os campos obrigatórios, as fotos e o QR aparecem; em 100% das fichas com campos financeiros desligados, nenhum valor financeiro aparece no arquivo.
- **SC-003**: Um exemplar típico gera a ficha em PDF ou imagem em até 2 segundos em aparelho de médio porte, com indicador de andamento visível durante a espera.
- **SC-004**: Em tema claro, escuro e fonte do sistema em 200%, a confirmação exibe todos os rótulos e opções sem corte nem sobreposição em 360 dp e em tablet.
- **SC-005**: Após qualquer compartilhamento, a contagem de exemplares, fotos, valores, locais e negociações permanece igual à de antes.
- **SC-006**: O QR de identificação da ficha é lido com o leitor do app ou de outro aparelho em 100% dos testes e aponta o mesmo identificador do exemplar.
- **SC-007**: Com um exemplar sem fotos, a ficha é gerada sem o bloco de fotos e o colecionador vê o aviso antes de confirmar.
- **SC-008**: Em 100% dos cancelamentos do seletor do Android, nenhum arquivo gerado permanece disponível para o usuário depois.

## Assumptions

- O padrão de formato é PDF; a imagem é uma alternativa para envio rápido em conversas, em página única com a foto principal.
- A ficha em imagem é uma página com a foto principal; o PDF inclui todas as fotos, paginando quando necessário.
- Os dados de identificação, condição, fotos e QR de identificação são sempre incluídos; o colecionador não pode retirar esses itens nesta versão.
- Localização, notas, data de aquisição, valor de compra e valor estimado são opcionais e começam desligados; o colecionador liga o que quiser mostrar.
- O QR usa o mesmo identificador das etiquetas (`DCC1:EX:...`); não há link público nem serviço online.
- A ficha gerada tem visual fixo de documento (fundo claro, texto escuro), legível ao imprimir e ao encaminhar em conversa; a confirmação segue o tema do app.
- O compartilhamento usa o seletor do Android e o que o destinatário faz com o arquivo fica fora do controle do app.
- O app já gera PDF (relatórios e etiquetas) e QR (etiquetas); a funcionalidade reaproveita essas capacidades e o identificador existente.
- Nenhuma migração de banco, tabela nova ou permissão nova é necessária; a funcionalidade só lê dados existentes.

**Fora do escopo**: enviar direto para um app específico; compartilhar vários exemplares de uma vez; ficha em outros idiomas; link público ou nuvem; editar a ficha dentro do app; escolher quais fotos entram (entram todas no PDF e a principal na imagem); incluir dados de negociação ou histórico de aquisição além do recorte citado; marca d'água configurável; compartilhar coleção inteira, modelo ou variante.
