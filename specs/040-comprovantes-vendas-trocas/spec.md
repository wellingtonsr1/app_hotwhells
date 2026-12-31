# Feature Specification: Emissão Opcional de Comprovantes de Vendas e Trocas

**Feature Branch**: `040-comprovantes-vendas-trocas`

**Created**: 2026-12-30

**Status**: ESPECIFICAÇÃO, PLANO TÉCNICO E TAREFAS CONCLUÍDOS — DECISÕES ARQUITETURAIS APROVADAS (D-040-01…D-040-16, 2026-12-30) — AGUARDA AUTORIZAÇÃO EXPRESSA DE IMPLEMENTAÇÃO

**Input**: User description: "Emitir, visualizar, salvar, compartilhar e reemitir comprovantes particulares de vendas e trocas registradas no Diecast Collector, de forma totalmente opcional, offline, sem alterar negociações, acervo, anúncios ou financeiro."

> **Numeração**: `040-comprovantes-vendas-trocas` está livre. A última SPEC é `039-integracoes-anuncios-negociacoes`. Nenhum diretório, arquivo ou requisito com identificador 040 existia antes desta etapa.

## Contexto verificado no projeto

A análise desta etapa confirmou no código e nas SPECs existentes:

- **Negociação individual (SPEC 007)**: cada negociação cobre **um exemplar negociado** (`negotiation.exemplar_id`) e tem tipo `SALE` ou `TRADE`, estado `OPEN`, `RESERVED`, `CLOSED` ou `CANCELLED`, contraparte, canal, valor (`amount_cents`), observações e, na troca, **um exemplar recebido opcional** (`received_exemplar_id`). Fechamento grava `closed_at` e evento; venda exige valor recebido. Não existe negociação com vários itens de venda, vários itens recebidos, mistura de venda e troca na mesma negociação nem campos de forma de pagamento, desconto, valor unitário ou quem pagou complemento.
- **Histórico de negociações**: é apresentado por exemplar na tela de negociação (`NegotiationHistoryScreen`), com negociações e eventos; não existe tela global de histórico de negociações. Negociação concluída não tem ação de edição, correção ou cancelamento; cancelamento só existe para `OPEN`/`RESERVED`.
- **Anúncios (SPEC 038 e 039)**: anúncio de lote é encerrado por inteiro quando um item é vendido/trocado, mas **somente o exemplar negociado** muda de estado e recebe a negociação. Os demais itens do lote permanecem `OWNED` e não fazem parte da negociação. A conclusão da negociação encerra anúncios ativos vinculados; a emissão de comprovante não pode alterar esse resultado.
- **Financeiro**: é leitura derivada do banco (`FinanceRepositoryImpl`/`FinanceDao`); vendas e trocas aparecem como disposições a partir de `negotiation`. Não existe lançamento financeiro criado pela emissão de documento.
- **Persistência**: Room, esquema atual **v7** (`AppDatabase.VERSION = 7`), com 31 entidades. Preferências ficam em `app_setting` (chave/valor textual), sem tabela própria. Backup gera ZIP com `data/diecast.db`, imagens referenciadas por `photo.path`, manifest e exportações; a restauração valida e troca o banco.
- **Fotos**: arquivos privados em `filesDir/images/<exemplarId>/`; `photo.path` é relativo a `filesDir`. A emissão de comprovante não pode alterar a tabela `photo` nem o acervo.
- **Exportação e compartilhamento existentes**: relatórios usam `PdfReportWriter` próprio (PDF 1.4 com WinAnsi, sem imagens) e SAF (`CreateDocument`); etiquetas usam `PdfLabelWriter` e impressão nativa (`PrintManager`); anúncios usam `Bitmap`/renderer próprio, salvamento em galeria via `MediaStore` (`Pictures/DiecastCollector`) e compartilhamento `ACTION_SEND` via `FileProvider`; ficha usa `FichaShareLauncher`.
- **Configurações**: tela **Ajustes** (`SettingsScreen`) com seções e grupos; não existe seção **Comprovantes**.
- **Documentação de ajuda**: manual embarcado com ajuda contextual por tela; não existe tópico de comprovantes.
- **Comprovantes**: nenhuma funcionalidade, tabela, rota ou requisito de comprovante existia antes desta SPEC.

## Clarifications

### Session 2026-12-30

- Q: A emissão do comprovante é obrigatória para concluir venda ou troca? → A: Não. Concluir sem comprovante continua sendo o caminho normal; a oferta de emissão aparece apenas depois da negociação já persistida e nunca bloqueia a conclusão.
- Q: A emissão cria nova negociação, evento, movimentação financeira ou altera exemplar, anúncio ou disponibilidade? → A: Não. É somente leitura dos dados da negociação e de seus itens; a única escrita nova é o próprio registro de comprovante/snapshot histórico e preferências, quando houver emissão confirmada.
- Q: Quais modalidades de negociação existem hoje? → A: Uma negociação por exemplar, do tipo venda ou troca; na troca pode haver um exemplar recebido opcional. **Não existem** negociação com múltiplos exemplares de venda, negociação mista (venda+troca) nem negociação em lote. Anúncio em lote encerra o lote inteiro, mas a negociação continua sendo de um único exemplar.
- Q: Como atender a negociação em lote e as trocas com múltiplos exemplares? → A: A SPEC prepara o comprovante para receber **N itens** por lado, sem inventar ou agrupar negociações independentes. No fluxo atual, o comprovante consolidado terá os itens que existirem na mesma negociação (1 na venda; 1 entregue + 0 ou 1 recebido na troca). Venda em lote de vários exemplares e troca com múltiplos itens por lado ficam registradas como **limitação atual e proposta futura**, fora do escopo criar nova modalidade.
- Q: Como representar troca com complemento em dinheiro se não existe campo específico? → A: Somente com o valor já registrado na negociação (`amount_cents`, aberto como «Valor discutido»). O comprovante deve chamá-lo de **Valor informado na negociação** (subtítulo opcional «Complemento informado»), nunca afirmar que foi pago. «Quem pagou» só aparece se houver dado registrado; no modelo atual não há esse campo, então é omitido. Proposta futura separada.
- Q: Forma de pagamento, desconto, valor unitário, quantidade e série de venda? → A: Só aparecem quando existirem nos dados registrados. No modelo atual não há forma de pagamento, desconto nem valor unitário; quantidade é 1 exemplar por negociação; os demais campos vêm do cadastro do exemplar e, se ausentes, são omitidos. Nenhum valor é inventado.
- Q: O que acontece com negociações antigas sem snapshot? → A: Podem gerar comprovante quando houver dados mínimos. No primeiro uso, o conteúdo disponível é congelado no snapshot do comprovante com origem «legado — dados no momento da emissão» e aviso de que o cadastro pode ter mudado desde a negociação. Não se apresenta isso como dado original comprovado; campos ausentes são omitidos.
- Q: A foto pode mudar depois da negociação? → A: Sim, e o comprovante não pode mostrar silenciosamente a foto nova como se fosse a original. Para negociações novas, a foto selecionada é congelada no snapshot na conclusão. Para legado, congela-se a foto disponível na primeira emissão. Foto ausente, alterada sem cópia ou corrompida usa alternativa visual e, quando aplicável, aviso discreto.
- Q: Quando o comprovante passa a existir? → A: A pré-visualização e o cancelamento antes da confirmação **não** criam registro. O comprovante é registrado na primeira emissão confirmada (salvar, compartilhar ou imprimir), com identificador estável; a partir daí pode ser visualizado e reemitido pelo histórico. Cancelar o seletor de compartilhamento depois de confirmar não desfaz o comprovante nem a negociação.
- Q: Reemitir gera outro comprovante ou outra negociação? → A: Não. Mantém o mesmo identificador do comprovante e a mesma negociação; cada emissão confirmada gera uma nova **revisão** numerada e imutável do mesmo comprovante. O documento anterior não é sobrescrito.
- Q: O comprovante é documento fiscal ou prova de pagamento? → A: Não. É **comprovante particular de negociação**, sem selo, símbolo ou alegação de autenticação governamental, bancária ou fiscal, e não afirma pagamento recebido sem dado registrado. Inclui a ressalva: «Documento particular de registro da negociação. Não substitui documento fiscal ou comprovante bancário.»
- Q: A emissão pode alterar anúncios ou financeiro? → A: Não. Não reabre, não encerra nem altera anúncios; não cria receita, despesa, transferência, lançamento ou disposição; relatórios e cálculos financeiros permanecem iguais.
- Q: De onde vem o «valor estimado» de cada miniatura na troca? → A: Da última avaliação registrada de cada exemplar até a data da negociação, congelada no snapshot e exibida com a data da avaliação; a diferença só aparece quando os dois lados tiverem valor. O valor único da negociação continua separado como «valor informado», sem afirmar pagamento.
- Q: Quais dados começam desligados por padrão no comprovante? → A: Somente participantes ficam desligados por padrão; fotos, valores, observações e detalhes do exemplar aparecem por padrão e podem ser ocultados individualmente antes de emitir.
- Q: Qual foto do exemplar entra no comprovante? → A: A foto principal do exemplar; se não houver, a primeira foto disponível; se não houver nenhuma, alternativa visual. Não há etapa extra de escolha de foto.
- Q: Onde a oferta de comprovante aparece quando a negociação foi concluída pelo fluxo «Encerrar anúncio»? → A: Em todos os fluxos de conclusão de venda/troca, inclusive iniciado por anúncio, depois de tudo persistido e antes de voltar à tela anterior; ao fechar a emissão, o retorno normal e a mensagem existente de Meus anúncios são preservados.
- Q: Como preencher os nomes dos participantes com os dados atuais? → A: O nome de exibição opcional de Ajustes identifica o colecionador; a contraparte registrada na negociação identifica o outro lado. Na venda, colecionador = vendedor e contraparte = comprador; na troca, ambos = participantes. Lado sem nome é omitido; com participantes desligados, a seção de nomes é omitida.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Emitir comprovante após venda (Priority: P1)

Após concluir uma venda, o usuário vê a oferta opcional **Emitir comprovante** ou **Concluir sem comprovante**. Escolhendo emitir, confere a pré-visualização, ajusta o que deseja ocultar, salva ou compartilha o comprovante em PDF ou PNG.

**Why this priority**: é o caso central: registrar de forma particular uma venda já concluída sem mexer na negociação.

**Independent Test**: concluir uma venda com valor e data; tocar em **Emitir comprovante**; conferir o conteúdo na pré-visualização; salvar PDF e compartilhar PNG; verificar que exemplar, financeiro, anúncios e negociação não mudaram.

**Acceptance Scenarios**:

1. **Given** uma negociação de venda ativa, **When** o usuário a conclui com sucesso, **Then** o app mostra a oferta opcional de emissão com **Emitir comprovante** e **Concluir sem comprovante**, sem bloquear a conclusão.
2. **Given** a oferta exibida, **When** o usuário escolhe **Concluir sem comprovante**, **Then** nenhum comprovante é criado e o comportamento existente permanece.
3. **Given** a oferta exibida, **When** o usuário escolhe **Emitir comprovante**, **Then** o app abre a pré-visualização do comprovante de venda com os dados efetivamente registrados da negociação e do exemplar.
4. **Given** a pré-visualização aberta, **When** o usuário toca em **Voltar** ou cancela, **Then** nenhum comprovante é criado e a negociação permanece concluída, sem alteração de acervo ou financeiro.
5. **Given** a venda concluída sem emissão, **When** o usuário abre o histórico da negociação, **Then** aparece a ação de comprovante para emitir depois.

### User Story 2 - Emitir comprovante após troca (Priority: P1)

Após concluir uma troca, o usuário pode emitir um comprovante com estrutura própria, separando miniaturas entregues e recebidas.

**Why this priority**: a troca não é venda; o documento precisa distinguir os dois lados e não gerar financeiro.

**Independent Test**: concluir uma troca com exemplar recebido e um valor informado; emitir o comprovante; conferir «Miniaturas entregues» e «Miniaturas recebidas», valores e ressalva; verificar que nenhuma movimentação financeira foi criada.

**Acceptance Scenarios**:

1. **Given** uma troca concluída com exemplar recebido, **When** o usuário emite o comprovante, **Then** o documento mostra as seções **Miniaturas entregues** e **Miniaturas recebidas**, com os dados de cada exemplar.
2. **Given** uma troca concluída sem exemplar recebido, **When** o usuário emite o comprovante, **Then** a seção de recebidas informa a ausência de item registrado ou é omitida com nota clara, sem inventar exemplar.
3. **Given** uma troca com valor registrado na abertura, **When** o comprovante é gerado, **Then** o valor aparece como **Valor informado na negociação** (complemento informado, quando aplicável), sem afirmar pagamento efetivado e sem identificar pagador inexistente.
4. **Given** a troca emitida, **When** o usuário confere o financeiro, o acervo e os anúncios, **Then** nada mudou além do registro do comprovante.

### User Story 3 - Emitir depois e reemitir pelo histórico (Priority: P1)

O usuário abre o histórico de uma negociação concluída e emite o comprovante que não emitiu antes, visualiza um já emitido ou reemite com outras opções.

**Why this priority**: a emissão é opcional em qualquer momento, e a reemissão precisa preservar a identidade do comprovante.

**Independent Test**: concluir uma negociação sem comprovante; abrir o histórico; emitir; reabrir e reemitir com valores ocultos; conferir mesmo identificador, nova revisão e nenhum novo registro de negociação.

**Acceptance Scenarios**:

1. **Given** uma negociação concluída sem comprovante, **When** o usuário abre o histórico do exemplar, **Then** a ação **Emitir comprovante** está disponível somente para negociação concluída de venda ou troca.
2. **Given** um comprovante já emitido, **When** o usuário abre o histórico, **Then** a ação permite visualizar/reemitir o mesmo comprovante, sem criar outro identificador.
3. **Given** o usuário reemite com opções diferentes, **Then** o comprovante mantém o mesmo identificador, recebe nova revisão numerada e a revisão anterior permanece preservada.
4. **Given** uma negociação `OPEN`, `RESERVED` ou `CANCELLED`, **When** o usuário abre o histórico, **Then** não há ação de emitir comprovante e o app explica que só negociação concluída é elegível.
5. **Given** uma venda ou troca concluída que encerrou anúncio e deixou o exemplar fora do acervo ativo, **When** o usuário abre **Meus anúncios → Histórico de encerramentos**, **Then** o encerramento oferece **Emitir comprovante** (sem comprovante) ou **Ver comprovante** (com comprovante) e abre `receipts/{negotiationId}`; o exemplar continua arquivado e nada mais muda.
6. **Given** um encerramento sem negociação vinculada, de outro motivo (`GAVE_UP`, `OTHER`) ou com negociação inelegível/inexistente, **Then** não há ação de comprovante naquele encerramento.

### User Story 4 - Personalizar, ocultar dados e conferir a pré-visualização (Priority: P2)

O usuário escolhe o que aparece no comprovante: fotos, valores, participantes, observações, campos do exemplar e identificação visual do app; no primeiro uso, pode definir preferências e identidade do colecionador em **Ajustes → Comprovantes**.

**Why this priority**: privacidade e controle do conteúdo são essenciais antes de compartilhar.

**Independent Test**: abrir a pré-visualização; desligar valores, participantes e fotos; conferir que o documento e a exportação mudam somente nesses itens; voltar e conferir dados originais intactos.

**Acceptance Scenarios**:

1. **Given** a pré-visualização, **When** o usuário altera as opções de exibição, **Then** a pré-visualização reflete o conteúdo que será exportado.
2. **Given** valores, participantes e observações ocultados, **When** o usuário salva ou compartilha, **Then** esses dados não aparecem no arquivo e continuam preservados no banco.
3. **Given** o usuário sem nome de exibição ou logotipo, **When** emite, **Then** o comprovante é gerado normalmente, sem exigir dados pessoais.
4. **Given** preferências salvas em **Ajustes → Comprovantes**, **When** uma nova emissão começa, **Then** os padrões são aplicados, mas cada emissão pode ajustar as opções sem alterar os dados originais nem obrigatoriamente os padrões.

### User Story 5 - Salvar, compartilhar e imprimir offline (Priority: P1)

O usuário gera PDF ou PNG e usa os mecanismos nativos do Android para salvar, compartilhar ou imprimir, sem internet e sem integração direta com aplicativos de mensagens.

**Why this priority**: é a finalidade prática do comprovante: entregar um arquivo legível ao destinatário.

**Independent Test**: em modo avião, gerar comprovante em PDF e PNG, salvar ambos, abrir o seletor de compartilhamento e o diálogo de impressão; conferir arquivos e conteúdo.

**Acceptance Scenarios**:

1. **Given** uma pré-visualização válida, **When** o usuário escolhe PDF, **Then** o app gera um PDF legível, com acentos corretos, imagens proporcionais e quebras de página sem cortes.
2. **Given** uma pré-visualização válida, **When** o usuário escolhe PNG, **Then** o app gera imagem legível para mensagens; conteúdo muito extenso é dividido em imagens sequenciais numeradas, sem reduzir a fonte abaixo do legível.
3. **Given** o arquivo gerado, **When** o usuário escolhe **Compartilhar**, **Then** o seletor nativo do Android é aberto com o arquivo e permissão temporária de leitura, sem envio automático.
4. **Given** o arquivo gerado, **When** o usuário escolhe **Imprimir**, **Then** o diálogo nativo de impressão do Android recebe o documento gerado; sem impressora, os demais recursos continuam disponíveis.
5. **Given** o dispositivo sem internet, **When** o usuário gera, salva, compartilha ou imprime, **Then** tudo funciona offline.
6. **Given** o usuário cancela o seletor de compartilhamento ou de salvamento, **Then** o app não mostra erro de negociação e os dados da negociação permanecem intactos.

### User Story 6 - Preservação histórica, negociações antigas e backup (Priority: P2)

Depois de mudar o cadastro de uma miniatura ou removê-la do acervo, o usuário reemite o comprovante e vê os dados congelados da negociação. Negociações antigas sem snapshot podem ser emitidas com aviso de limitação. Backup e restauração preservam comprovantes e snapshots.

**Why this priority**: um comprovante que muda sozinho ou se perde no backup não é confiável.

**Independent Test**: emitir comprovante; alterar nome, cor, estado e foto do exemplar; reemitir e conferir os dados originais; arquivar/remover o exemplar e reemitir; criar backup, restaurar em outro banco e reemitir.

**Acceptance Scenarios**:

1. **Given** um comprovante emitido com snapshot, **When** o cadastro do exemplar muda depois, **Then** a reemissão mantém os dados e a foto congelados, sem alteração silenciosa.
2. **Given** um comprovante emitido, **When** o exemplar é removido ou arquivado do acervo, **Then** o comprovante continua acessível e reemitível pelo snapshot.
3. **Given** uma negociação antiga sem snapshot, **When** o usuário emite pela primeira vez, **Then** o app usa somente os dados disponíveis, omite campos ausentes, exibe aviso de dados atuais e bloqueia com motivo claro se não houver dados mínimos.
4. **Given** um backup criado após a emissão, **When** restaurado, **Then** comprovantes, snapshots, revisões, preferências e logotipo são preservados, sem duplicar negociações ou comprovantes e sem colisão de identificadores.
5. **Given** um backup antigo sem tabelas de comprovante, **When** restaurado, **Then** o app restaura os dados existentes e trata a ausência de comprovantes como estado normal, sem perda.

### User Story 7 - Funcionar em qualquer tela, com acessibilidade e erros claros (Priority: P2)

Em celular ou tablet, retrato ou paisagem, tema claro ou escuro, fonte ampliada e TalkBack, o usuário consegue emitir, conferir, salvar e compartilhar. Falhas de geração, foto ou armazenamento são explicadas sem afetar a negociação.

**Why this priority**: a funcionalidade precisa ser confiável e utilizável por todos, sem comprometer dados já concluídos.

**Independent Test**: repetir o fluxo em compacta/expandida, claro/escuro, fonte 200%, com TalkBack; provocar falha de foto, falta de espaço e cancelamento; conferir mensagens, foco e integridade.

**Acceptance Scenarios**:

1. **Given** janela compacta, média ou expandida, **When** o usuário abre a pré-visualização, **Then** o layout se adapta sem corte, sobreposição ou botão fixo cobrindo conteúdo.
2. **Given** fonte do sistema em 200% e tema escuro, **When** o usuário usa o fluxo, **Then** textos não são cortados, o documento exportado mantém fundo claro/contraste para leitura e o app não depende só de cor.
3. **Given** TalkBack ativo, **When** o usuário percorre a tela, **Then** títulos, ações, opções, estados, erros e progresso têm descrições semânticas e ordem de foco coerente.
4. **Given** foto ausente ou corrompida, **When** o usuário emite, **Then** o comprovante é gerado com alternativa visual ou sem foto, conforme a opção, sem falhar.
5. **Given** falha de geração, armazenamento ou compartilhamento, **When** ocorre, **Then** o app informa em pt-BR, permite tentar de novo quando seguro, limpa temporários e não altera negociação, acervo, anúncios ou financeiro.
6. **Given** o app é encerrado durante a geração, **When** o usuário reabre, **Then** a negociação continua concluída, não há comprovante pela metade e temporários abandonados são limpos.

### Edge Cases

- Negociação concluída cujo exemplar não existe mais no cadastro (por restauração antiga ou inconsistência): emitir com os dados mínimos disponíveis ou bloquear com motivo; nunca inventar item.
- Venda sem data explícita: usar `closed_at` registrado; não usar data de emissão como data da negociação.
- Troca sem exemplar recebido, sem valor, sem observações ou sem participantes: omitir campos, sem bloquear.
- Troca com valor zero ou negativo inválido no legado: não exibir como complemento válido; mostrar o valor registrado ou omitir com nota.
- Negociação com valor ausente (legado): ocultar valores ou mostrar «Não informado» somente quando a opção de valores estiver ligada; não inventar zero.
- Foto primária apagada, arquivo ausente, checksum divergente ou imagem corrompida: alternativa visual; não apresentar imagem diferente como original.
- Comprovante muito extenso (muitos itens): PDF multipágina e PNG segmentado; nunca cortar totais ou última linha.
- Duplo toque em **Emitir**, **Salvar** ou **Compartilhar** e tentativas simultâneas: uma única criação de comprovante/revisão para a mesma solicitação; sem duplicidade.
- Encerramento do app, rotação, morte de processo ou reinício do aparelho durante geração: estado preservado, sem comprovante parcial nem rollback da negociação.
- Compartilhamento cancelado, destino indisponível, permissão negada em Android 8–9 ao salvar PNG, falta de espaço ou arquivo corrompido.
- Backup restaurado com comprovante cuja negociação não exista (backup corrompido/manipulado): não reemitir com vínculo inválido; informar indisponibilidade sem apagar outros dados.
- Negociação cancelada depois de comprovante? Não existe cancelamento de negociação concluída no app atual; se o dado legado estiver `CANCELLED`, não emitir nem reemitir como válido.
- Dispositivo sem serviço de impressão: ocultar ou desabilitar **Imprimir** com explicação; demais ações disponíveis.
- Exemplar vendido/trocado sai do acervo ativo e não abre mais a tela de negociação por exemplar: o comprovante continua acessível e reemitível pelo **Histórico de encerramentos** do anúncio vinculado, sem restaurar o exemplar.
- Fonte 200%, retrato/paisagem, tablet, dobra e insets: nenhum conteúdo essencial cortado.

## Requirements *(mandatory)*

### Functional Requirements

#### Elegibilidade, opcionalidade e integridade

- **FR-701**: A emissão de comprovante MUST ser totalmente opcional; o usuário MUST conseguir concluir venda ou troca sem emitir, informar dados pessoais ou alterar o fluxo existente. (BR-701, BR-725)
- **FR-702**: Somente negociação com estado `CLOSED` e tipo `SALE` ou `TRADE` MUST ser elegível a comprovante; a elegibilidade MUST ser reavaliada no domínio antes de criar ou reemitir. (BR-701)
- **FR-703**: Negociação `OPEN`, `RESERVED` ou `CANCELLED`, inexistente ou em estado incompatível MUST NOT gerar novo comprovante válido; o app MUST explicar o motivo em pt-BR. (BR-701, BR-716)
- **FR-704**: Criar, visualizar, salvar, compartilhar, imprimir ou reemitir comprovante MUST NOT alterar negociação, eventos, exemplar, variante, modelo, fotos, ofertas, anúncios, disponibilidade, financeiro ou relatórios; a única escrita nova MUST ser o registro de comprovante/snapshot e as preferências de comprovante. (BR-702, BR-707)
- **FR-705**: Cancelar a emissão em qualquer ponto (oferta, pré-visualização, opções, salvamento, compartilhamento ou impressão) MUST NOT desfazer a negociação, alterar acervo/financeiro/anúncios, criar nova negociação ou apresentar erro de negociação. (BR-709)
- **FR-706**: A oferta de emissão após conclusão MUST aparecer somente depois de a negociação estar concluída e persistida com sucesso; nenhum documento MUST ser gerado antes da solicitação do usuário. (BR-701)
- **FR-707**: Nenhum dado pessoal (CPF, RG, endereço, telefone, e-mail, dados bancários) ou conta MUST ser exigido para emitir; nomes de participantes e campos de identidade do colecionador MUST ser opcionais. (BR-713)
- **FR-708**: Toda a funcionalidade MUST funcionar offline, sem chamada de rede, conta ou serviço externo. (BR-711)
- **FR-709**: O usuário MUST poder emitir depois pelo histórico de negociação e reemitir um comprovante já emitido, sem depender da escolha feita na conclusão. (BR-716)
- **FR-710**: Negociação concluída MUST ser tratada como imutável; o app atual não permite corrigir ou cancelar negociação concluída e esta SPEC MUST NOT criar novos estados persistentes de invalidação. Documentos já emitidos MUST NOT ser sobrescritos silenciosamente. (BR-716)

#### Conteúdo e fidelidade dos dados

- **FR-711**: O comprovante MUST representar fielmente os dados registrados da negociação e de seus exemplares; campos ausentes MUST ser omitidos, nunca inventados, estimados ou preenchidos com sentinela. (BR-705)
- **FR-712**: O comprovante de venda MUST apresentar, conforme disponibilidade e opções: título do documento, identificador do comprovante, vínculo interno com a negociação (identificador não exibido no documento público, conforme `contracts/receipt-format.md`), data e horário da negociação (somente data quando o horário não foi informado), foto, modelo, fabricante, série, escala, código do fabricante, cor, variante, estado de conservação, quantidade, valor unitário (quando registrado), valor total/final, descontos (quando registrados), forma de pagamento (quando registrada), nome do vendedor/comprador opcionais e observações opcionais. (BR-705)
- **FR-713**: Na ausência de quantidade, valor unitário, desconto ou forma de pagamento no modelo atual, o comprovante MUST usar quantidade 1 para o exemplar e MUST omitir os demais campos, sem deduzir valores que não existam registrados. (BR-705)
- **FR-714**: O comprovante MUST NOT afirmar que pagamento foi recebido, concluído ou confirmado quando essa informação não estiver registrada; o valor de venda MUST ser apresentado como valor registrado da negociação. (BR-712)
- **FR-715**: O comprovante de troca MUST ter estrutura própria com **Miniaturas entregues** e **Miniaturas recebidas**, cada uma com os campos disponíveis (foto, modelo, fabricante, série, escala, variante, quantidade, valor estimado quando registrado), além de identificador do comprovante, vínculo interno com a negociação (identificador não exibido no documento público, conforme `contracts/receipt-format.md`), data da troca, participantes opcionais, valores estimados, diferença, valor único registrado na negociação rotulado **Valor informado na negociação** (complemento informado, quando aplicável), identificação de quem pagou quando registrada e observações. (BR-707)
- **FR-716**: Na troca, o valor estimado de cada item MUST vir da última avaliação registrada do exemplar até a data da negociação, congelada no snapshot com a data da avaliação; a diferença MUST ser calculada somente quando os dois lados tiverem valor estimado; o valor único registrado na negociação MUST ser exibido como **Valor informado na negociação** (complemento informado, quando aplicável), separado do valor estimado; sem campo de pagador registrado MUST omitir «quem pagou»; a troca MUST NOT ser tratada como venda nem gerar movimentação financeira. (BR-707)
- **FR-717**: Nomes de participantes e observações MUST aparecer apenas quando existirem e a opção correspondente estiver ligada; o nome de exibição opcional de Ajustes identifica o colecionador e a contraparte da negociação identifica o outro lado (na venda: vendedor/comprador; na troca: participantes), omitindo cada lado sem nome; ausência de participantes ou observações MUST NOT impedir a emissão. (BR-713)
- **FR-718**: O comprovante MUST respeitar a granularidade real da negociação: uma negociação = um exemplar negociado, mais o exemplar recebido opcional na troca; negociações independentes MUST NOT ser agrupadas como uma só; em venda originada de anúncio de lote, o comprovante MUST conter somente o exemplar negociado, nunca os demais itens do lote; o modelo de comprovante MUST suportar N itens por lado para extensão futura, sem criar nova modalidade de negociação. (BR-708)

#### Preservação histórica e negociações antigas

- **FR-719**: Para negociações concluídas após a implementação, o app MUST capturar snapshot imutável dos dados da negociação e dos itens (incluindo foto selecionada) na mesma transação da conclusão, antes de qualquer emissão. (BR-706)
- **FR-720**: Negociação concluída antes da implementação sem snapshot MUST gerar snapshot no momento da primeira emissão confirmada com origem `LEGACY_AT_EMISSION`, usando somente os dados disponíveis, com aviso de que o cadastro pode ter mudado desde a negociação; esse snapshot MUST ser congelado para reemissões. (BR-705, BR-706)
- **FR-721**: Se não houver dados mínimos para comprovante válido (negociação concluída existente, tipo, data e ao menos um item identificável, assim definido: item com `exemplar_id`, `internal_code` ou `model_name` não vazio), o app MUST bloquear a emissão com motivo claro e MUST NOT inventar item, data, valor ou participante. (BR-705)
- **FR-722**: Alterações posteriores em modelo, cor, variante, fabricante, série, escala, código do fabricante, estado de conservação, foto, valores ou observações, bem como arquivamento/remoção do exemplar do acervo, MUST NOT alterar snapshot, comprovante ou revisão já emitidos; o comprovante MUST continuar acessível e reemitível. (BR-706)
- **FR-723**: O snapshot MUST conter, quando disponíveis: identificadores de origem, tipo/estado/data da negociação, contraparte/canal/valor/moeda/observações, papel e ordem de cada item (`DELIVERED`/`RECEIVED`), identificador do exemplar, código interno, modelo, fabricante, série, escala, código do fabricante, cor, variante, estado de conservação, quantidade, valor estimado (última avaliação registrada até a data da negociação) com sua data, valor informado da negociação, observações e referência da foto congelada. (BR-706)
- **FR-724**: A foto do snapshot MUST ser a foto principal do exemplar (ou a primeira disponível, na ausência de principal) e MUST ser preservada de forma imutável (cópia privada com checksum); foto ausente, arquivo removido, imagem corrompida ou checksum divergente MUST usar alternativa visual adequada ou omitir a foto conforme a opção, sem bloquear a emissão e sem apresentar imagem nova como original. (BR-719)

#### Identificação, estados e persistência

- **FR-725**: Cada comprovante MUST ter identificador único estável (UUID gerado no cliente) e código de exibição único derivado do identificador, não exclusivamente de data/horário; o código MUST ser persistido e rastreável à negociação. (BR-715)
- **FR-726**: Haverá no máximo um comprovante lógico por negociação; a reemissão MUST preservar o mesmo identificador, a mesma negociação e os snapshots, criando uma revisão numerada sequencial e imutável quando o usuário confirmar nova emissão; revisões anteriores MUST NOT ser sobrescritas. (BR-703, BR-715)
- **FR-727**: A pré-visualização e o cancelamento antes da confirmação MUST NOT criar registro de comprovante; a primeira emissão confirmada (salvar, compartilhar ou imprimir) MUST criar o comprovante e a revisão 1; cancelar o destino do sistema após confirmar MUST NOT apagar o comprovante nem a negociação. (BR-703)
- **FR-728**: A criação de comprovante/revisão MUST ser atômica e idempotente contra toques repetidos, tentativas simultâneas e reexecução; operações concorrentes para a mesma negociação/solicitação MUST produzir um único comprovante e uma única revisão por solicitação; dados e identificadores MUST sobreviver a reinício do app e do dispositivo. (BR-703, BR-711)
- **FR-729**: O ciclo de vida do comprovante MUST distinguir: **Não emitido** (ausência implícita de registro; não persistir estado vazio), **Em preparação** (estado transitório só da interface, com progresso e cancelamento), **Emitido** (revisão 1 persistida) e **Reemitido** (revisão > 1 persistida); não haverá estado persistente `INVALIDADO` enquanto o app não permitir alteração/cancelamento de negociação concluída. (BR-716)
- **FR-730**: PDF e PNG MUST ser regenerados sob demanda a partir de snapshot e opções da revisão; arquivos finais MUST NOT ser armazenados permanentemente no banco nem como cópia permanente do app; temporários MUST ficar em diretório privado de cache e ser removidos após salvar, compartilhar, imprimir, cancelar, falhar ou na abertura seguinte do app. (BR-714)

#### Personalização e privacidade

- **FR-731**: O comprovante MUST permitir identificação opcional do colecionador com nome de exibição, nome da coleção, nome comercial/apelido e logotipo personalizado, sem tornar nenhum campo obrigatório. (BR-713)
- **FR-732**: Antes de cada emissão, o usuário MUST poder incluir ou ocultar, individualmente: fotos, valores, participantes, observações, código do fabricante, série, escala, cor, variante, estado de conservação e identificação visual do app; a ocultação MUST afetar somente o documento/revisão emitida e preservar os dados originais. (BR-704)
- **FR-733**: **Ajustes → Comprovantes** MUST permitir definir formato preferido (PDF/PNG), nome de exibição, nome da coleção/apelido, logotipo e padrões de inclusão de fotos, valores, participantes e observações; os padrões iniciais MUST deixar participantes desligados e fotos, valores, observações e detalhes do exemplar ligados; cada emissão MUST poder ajustá-los sem alterar os dados originais nem sobrescrever os padrões sem ação explícita. (BR-721)
- **FR-734**: A funcionalidade MUST adotar privacidade por padrão: sem coleta de dados pessoais obrigatórios, sem conta, sem envio a servidor e com participantes desligados por padrão; o documento MUST apresentar apenas o que o usuário escolheu incluir. (BR-713)
- **FR-735**: Antes de compartilhar, o app MUST deixar visível no resumo/pré-visualização quais dados pessoais e financeiros estão incluídos, permitindo ocultá-los e voltar sem emitir. (BR-713)
- **FR-736**: Arquivos temporários e definitivos MUST usar armazenamento privado do app ou destinos escolhidos pelo usuário; compartilhamento MUST usar URI de `FileProvider` com permissão temporária de leitura; logs técnicos MUST NOT conter nomes, valores, observações ou conteúdo de documentos; arquivos abandonados após cancelamento, falha ou morte do app MUST ser limpos. (BR-714)
- **FR-737**: O logotipo personalizado MUST ser opcional, validado (tipo/tamanho) e, se ausente, inválido ou corrompido, omitido com fallback visual sem impedir a emissão. (BR-705)

#### Pré-visualização, formatos e exportação

- **FR-738**: A pré-visualização MUST refletir exatamente o conteúdo e as opções que serão exportados; MUST permitir conferir dados, imagens, valores, participantes e observações, alterar opções de apresentação, voltar sem emitir, salvar, compartilhar e imprimir; MUST NOT alterar dados originais. (BR-704)
- **FR-739**: O documento MUST ser identificado como **Comprovante particular de negociação**, MUST incluir a ressalva «Documento particular de registro da negociação. Não substitui documento fiscal ou comprovante bancário.» em redação adequada a venda e troca, e MUST NOT simular nota fiscal, documento fiscal eletrônico, autoridade pública, comprovante bancário, autenticação governamental ou pagamento confirmado. (BR-712)
- **FR-740**: A emissão em PDF MUST gerar documento profissional, legível em smartphones e computadores, imprimível, com múltiplas páginas, quebras sem cortes/sobreposição, acentos e caracteres especiais corretos, imagens proporcionais, totais corretos e funcionamento offline, inclusive para muitos itens. (BR-720)
- **FR-741**: A emissão em PNG MUST gerar imagem legível para aplicativos de mensagens, com resolução adequada (largura mínima de 1080 px), proporção apropriada, tamanho controlado e sem cortes; para conteúdo muito extenso, MUST dividir em imagens sequenciais numeradas (partes) com cabeçalho/rodapé e continuidade, sem reduzir a fonte abaixo do legível. (BR-720)
- **FR-742**: A impressão MUST usar o mecanismo nativo de impressão do Android com o PDF gerado quando tecnicamente adequado; a ausência de impressora/serviço MUST NOT impedir salvar, compartilhar ou gerar PNG. (BR-723)
- **FR-743**: O compartilhamento MUST usar o seletor nativo do Android (`ACTION_SEND`/múltiplos arquivos para PNG segmentado) com permissão temporária de leitura, sem integração direta com WhatsApp, Telegram, e-mail ou outro serviço e sem envio automático. (BR-723)
- **FR-744**: O salvamento MUST ser explícito: PDF por seletor de documentos do sistema; PNG na galeria do aparelho (`Pictures/DiecastCollector`) com o mesmo tratamento de permissão existente em Android 8–9 e mensagem clara de recusa; destino indisponível, falta de espaço ou falha MUST ser informado em pt-BR e permitir nova tentativa segura. (BR-714)
- **FR-745**: Após concluir venda ou troca em qualquer fluxo, inclusive pelo encerramento de anúncio, o app MUST oferecer a opção de emissão com **Emitir comprovante** e **Concluir sem comprovante**, depois de tudo persistido e antes de voltar à tela anterior, sem bloquear a conclusão nem pré-gerar arquivo; ao concluir ou cancelar a emissão, o retorno e a mensagem existentes do fluxo de origem MUST ser preservados; a oferta MUST seguir os padrões visuais existentes. (FR-701, BR-701)
- **FR-746**: O histórico existente de negociação por exemplar MUST oferecer uma ação contextual de comprovante para negociação `CLOSED` de venda ou troca: **Emitir comprovante** quando não emitido; **Ver comprovante** quando emitido; a visualização/reemissão e as demais ações (salvar, compartilhar, imprimir) ficam dentro do fluxo de comprovante, evitando excesso de botões. (BR-716)
- **FR-746a**: O histórico de encerramentos de anúncio (`AdvertisementClosure` com `negotiationId`) MUST oferecer a mesma ação contextual de comprovante quando a negociação vinculada for `CLOSED` de venda ou troca: **Emitir comprovante** ou **Ver comprovante**, abrindo `receipts/{negotiationId}`. A ação MUST ser somente leitura sobre anúncio, encerramento, exemplar, acervo e financeiro, MUST NOT reativar nem devolver o exemplar ao acervo e MUST NOT criar fluxo paralelo de emissão; inelegibilidade ou vínculo inválido apenas oculta a ação ou explica o motivo em pt-BR. (FR-709, FR-745, FR-746, FR-752, FR-754, FR-756)
- **FR-747**: Ações de comprovante MUST NOT aparecer para negociação `OPEN`, `RESERVED` ou `CANCELLED`; a tela MUST explicar, quando relevante, que só negociação concluída é elegível. (BR-701)

#### Interface, acessibilidade, integrações e ajuda

- **FR-748**: A interface MUST atender às classes de janela compacta, média e expandida, em retrato e paisagem, com rolagem quando necessária, sem botões fixos cobrindo conteúdo, sem corte/truncamento de cabeçalhos ou informações e com áreas de toque ≥ 48 dp. (Art. VII)
- **FR-749**: O app MUST suportar tema claro e escuro; o tema escuro do app MUST NOT obrigar o documento exportado a ter fundo escuro; o documento MUST manter fundo claro e contraste adequado para leitura e impressão. (FR-739)
- **FR-750**: A experiência MUST ser acessível com TalkBack e navegação por foco: descrições semânticas de títulos, ações, opções, estados, erros, progresso e imagens, ordem de foco coerente, rótulos de controle, contraste ≥ 4.5:1, mensagens de erro acessíveis e nenhuma informação transmitida apenas por cor; a pré-visualização MUST oferecer resumo textual compreensível do documento para leitor de tela. (Art. IV)
- **FR-751**: A interface MUST suportar fonte do sistema até 200%, rotação e recriação de tela preservando o estado essencial (negociação, opções em edição) em `SavedStateHandle`; geração pesada MUST rodar fora da thread principal, com indicador de progresso e cancelamento seguro. (R.12)
- **FR-752**: A emissão MUST respeitar as integrações da SPEC 039: MUST NOT reabrir anúncios, encerrar anúncios adicionais, alterar anúncios de outros exemplares, modificar resultado de negociação ou alterar disponibilidade do exemplar. (BR-702)
- **FR-753**: A emissão MUST NOT gerar nova receita, despesa, transferência, lançamento financeiro, disposição ou duplicação de valores; os dados financeiros usados MUST ser somente os já registrados na negociação. (BR-702)
- **FR-754**: A emissão MUST usar somente dados já existentes do catálogo/exemplar/foto, sem alterar catálogo, acervo, histórico ou eventos; exclusão/arquivamento posterior do exemplar MUST NOT remover comprovante ou snapshot. (BR-706)
- **FR-755**: Relatórios MUST NOT sofrer alteração de cálculo nem incluir comprovantes como transações financeiras; não há requisito de listar comprovantes em relatórios nesta versão. (BR-707)
- **FR-756**: Componentes de composição visual, renderização de bitmap, tratamento de fotografia, logotipo, exportação, compartilhamento e pré-visualização de anúncios PODEM ser reutilizados tecnicamente, mas as regras de negócio de anúncio e de comprovante MUST permanecer separadas, sem dependência indevida entre as funcionalidades. (Art. II)
- **FR-757**: Backup MUST incluir os dados de comprovante (tabelas novas), snapshots, revisões, preferências de comprovante e logotipo persistido; MUST NOT incluir PDF/PNG exportados para destinos externos nem arquivos de cache; a restauração MUST preservar identificadores, vínculos e valores, sem duplicar negociações ou comprovantes e sem colisão. (BR-718)
- **FR-758**: Após restaurar backup antigo sem as tabelas novas, o app MUST funcionar normalmente e tratar negociações existentes como legado para primeira emissão; após restaurar backup com comprovante cujo vínculo de negociação esteja inválido/corrompido, MUST informar indisponibilidade sem apagar dados válidos nem inventar vínculo. (BR-718)
- **FR-759**: O app MUST tratar e informar em pt-BR: falha na geração de PDF/PNG, falha no carregamento de foto, falta de espaço, falha ao salvar, falha ao compartilhar, cancelamento do compartilhamento, arquivo de destino indisponível, permissão negada, dados históricos incompletos, negociação inexistente ou em estado incompatível, encerramento inesperado do app, repetição rápida de comandos, tentativas simultâneas e falha parcial; quando seguro, MUST permitir nova tentativa. (BR-710)
- **FR-760**: Nenhuma falha de emissão, geração, salvamento, compartilhamento ou impressão MUST desfazer ou comprometer negociação já concluída, acervo, anúncios ou financeiro; falha parcial MUST limpar artefatos temporários e nunca deixar comprovante/revisão pela metade. (BR-710)
- **FR-761**: O desempenho MUST ser adequado: em aparelho de referência, pré-visualização típica (até 10 itens) em até 1 s, geração de PDF/PNG típica em até 2 s, geração para até 100 itens em até 5 s, sem bloquear a interface, sem OOM e com memória controlada para fotos de alta resolução; não gerar documento antes do pedido. (NFR-703)
- **FR-762**: Manual do usuário, ajuda contextual nas telas de negociação/comprovante e FAQ MUST ser atualizados após a implementação com emissão, emissão posterior, personalização, ocultar valores/dados, salvar, compartilhar, reemitir, limitações, diferença entre comprovante particular e documento fiscal e tratamento de problemas. (Art. IV)
- **FR-763**: Os fluxos existentes de catálogo, exemplares, Duplicados, negociação, anúncios, financeiro, relatórios, backup e ajuda MUST continuar funcionando com o mesmo comportamento, sem remoção, afrouxamento ou corte de testes. (V.4)

### Non-Functional Requirements

- **NFR-701**: Segurança: geração 100% local; nenhuma dependência de rede, conta ou serviço externo; arquivos temporários em diretório privado; compartilhamento apenas por permissão temporária de leitura. (III, VI.10)
- **NFR-702**: Privacidade: minimização de dados; nenhum dado pessoal obrigatório; nenhum dado pessoal/financeiro sensível em logs, URLs, nomes de arquivo ou telemetria; dados só saem do app por ação explícita do usuário. (III.7, III.8)
- **NFR-703**: Desempenho: metas mensuráveis de FR-761 em aparelho de referência; pré-visualização ≤ 1 s; PDF/PNG típicos ≤ 2 s; até 100 itens ≤ 5 s; interface responsiva e cancelável.
- **NFR-704**: Disponibilidade offline: 100% das operações de comprovante funcionam sem internet e sem conta. (VI.10)
- **NFR-705**: Usabilidade: emissão a partir da oferta ou histórico em até 2 ações até a pré-visualização; salvar/compartilhar em até 2 ações adicionais; nenhuma etapa obrigatória de dados pessoais; conclusão de negociação inalterada. (Art. IV)
- **NFR-706**: Acessibilidade: 100% dos fluxos com TalkBack, rótulos semânticos, ordem de foco, contraste ≥ 4.5:1, alvos ≥ 48 dp, fonte 200%, erros acessíveis e nenhuma dependência exclusiva de cor. (Art. IV, VII.9)
- **NFR-707**: Responsividade: compacta, média e expandida; retrato e paisagem; smartphone, tablet e dobrável; sem corte/sobreposição; insets e dobra respeitados. (Art. VII)
- **NFR-708**: Manutenibilidade: regra de negócio no domínio/repositório, UI sem regra, sem duplicação de regra, componentes reutilizáveis isolados e domínios de anúncio/comprovante separados. (Art. II)
- **NFR-709**: Testabilidade: regras, elegibilidade, identificadores, cálculo, formatação, personalização e dados ausentes testáveis sem UI/rede; persistência e migração testáveis em banco isolado; renderização e fluxo com testes JVM/instrumentados. (Art. V)
- **NFR-710**: Compatibilidade: Android 8+ (`minSdk 26`), `targetSdk 36`; `FileProvider`, SAF, `MediaStore`, `PrintManager` e `PdfDocument`/Canvas nativos compatíveis; sem permissão nova além do tratamento existente de Android 8–9 para salvar imagem. (R.9, R.14)
- **NFR-711**: Integridade: transações atômicas para snapshot/comprovante/revisão; idempotência e concorrência; snapshot e revisões imutáveis; nenhuma escrita em acervo, anúncios ou financeiro. (Art. I)
- **NFR-712**: Rastreabilidade: cada comprovante tem UUID, código de exibição, negociação de origem, origem do snapshot, revisão, data/hora de emissão, formato/opções e vínculo com a negociação; toda entrega futura referencia requisitos, critérios e testes. (Anexo B)
- **NFR-713**: Recuperação após falhas: nenhuma operação deixa estado parcial; temporários são limpos; após reinício ou morte do app, negociação permanece íntegra e comprovante só existe se a transação tiver concluído. (V.5)
- **NFR-714**: Consistência visual: Material Design 3, componentes/tokens existentes, documentos com paleta legível e fundo claro independente do tema do app. (Art. IV, VII)
- **NFR-715**: Dependências e governança: nenhuma biblioteca externa nova deve ser necessária; se alguma for proposta, depende de aprovação; a Constituição MUST NOT ser alterada por esta SPEC. (R.4, R.5)

### Key Entities *(conceptual)*

- **Negociação** (existente): registro de venda ou troca de um exemplar; origem do comprovante. Não é alterada pela emissão.
- **Snapshot da negociação e itens** (novo, conceitual): cópia imutável dos dados da negociação e dos exemplares/fotos no momento da conclusão (ou primeira emissão para legado), com origem `NEGOTIATION_CLOSE` ou `LEGACY_AT_EMISSION`.
- **Comprovante** (novo, conceitual): identidade lógica única por negociação, com UUID estável, código de exibição, vínculo com a negociação e histórico de revisões.
- **Revisão do comprovante** (novo, conceitual): registro imutável de cada emissão confirmada, com número sequencial, data/hora, formato, opções de exibição, identidade do colecionador/logotipo usados, origem do snapshot e hash de conteúdo.
- **Preferências de comprovante** (existentes em `app_setting`): formato preferido, identidade opcional, logotipo e padrões de exibição.
- **Arquivo exportado** (temporário/externo): PDF ou PNG gerado sob demanda, entregue por salvamento, compartilhamento ou impressão; não é entidade persistente do banco.

### State transitions

#### Negociação (existente, preservada)

`OPEN` → `RESERVED`/`CLOSED`/`CANCELLED`; `RESERVED` → `CLOSED`/`CANCELLED`; `CLOSED` e `CANCELLED` são finais no app atual (não há edição/cancelamento de concluída). Comprovante só existe para `CLOSED`.

#### Comprovante

| Estado | Persistido? | Como entra | Como sai | Efeito em outros dados |
|---|---|---|---|---|
| **Não emitido** | Não (ausência de linha) | Negociação concluída sem emissão; cancelamento antes da confirmação | Emissão confirmada | Nenhum |
| **Em preparação** | Não (transitório de UI) | Usuário abre emissão/pré-visualização | Salvar/compartilhar/imprimir confirmado, cancelar, voltar, falhar | Nenhum; geração fora da thread principal |
| **Emitido** | Sim (revisão 1) | Primeira emissão confirmada | Reemissão | Cria snapshot legado se necessário + comprovante + revisão 1 em transação única |
| **Reemitido** | Sim (revisão > 1) | Nova emissão confirmada de comprovante existente | Permanente (histórico) | Cria nova revisão imutável; não altera revisão anterior |

Não há estado persistente **Invalidado** nesta versão: negociação concluída não é corrigida/cancelada pelo app. Se o dado legado estiver `CANCELLED`, nenhum comprovante é elegível. Documentos anteriores nunca são sobrescritos.

### Regras de negócio

- **BR-701**: Somente negociação `CLOSED` de venda ou troca gera comprovante; `OPEN`, `RESERVED` e `CANCELLED` não geram nem reemitem.
- **BR-702**: A emissão nunca cria/altera negociação, evento, exemplar, acervo, oferta, anúncio, disponibilidade, financeiro, relatório ou cálculo; só grava comprovante/snapshot/revisão e preferências.
- **BR-703**: Reemissão não cria segunda negociação nem segundo comprovante lógico; preserva o identificador e gera revisão numerada; operações repetidas/simultâneas são idempotentes.
- **BR-704**: Ocultar campos altera somente o documento/revisão; dados originais permanecem intactos.
- **BR-705**: Campo ausente é omitido; nunca se inventa valor, data, participante, item, foto ou pagamento; legado sem snapshot recebe aviso de limitação.
- **BR-706**: Snapshot é imutável: para negociação nova, é criado na conclusão; para legado, na primeira emissão confirmada; mudanças posteriores ou remoção do exemplar não o alteram nem apagam.
- **BR-707**: Troca não é venda; o comprovante separa entregues/recebidas e não gera novo financeiro; diferença/complemento só aparecem com dados registrados.
- **BR-708**: Não agrupar negociações independentes; em lote de anúncio, só o exemplar negociado entra; o formato suporta N itens por lado sem criar nova modalidade de negociação.
- **BR-709**: Cancelar a emissão em qualquer etapa não cancela nem faz rollback da negociação.
- **BR-710**: Falha de geração, salvamento, compartilhamento, impressão ou encerramento inesperado não afeta a negociação já concluída nem deixa estado parcial.
- **BR-711**: Tudo funciona offline; sem rede, conta ou serviço externo.
- **BR-712**: Documento é comprovante particular de negociação, não fiscal/bancário/governamental; não afirma pagamento recebido sem dado registrado; inclui a ressalva.
- **BR-713**: Privacidade por padrão: nenhum dado pessoal obrigatório; nomes e identidade do colecionador opcionais; dados pessoais/financeiros podem ser ocultados antes de compartilhar; nada é enviado automaticamente.
- **BR-714**: Temporários são privados e limpos após uso/cancelamento/falha/início; logs não contêm dados sensíveis; compartilhamento usa URI temporária de leitura.
- **BR-715**: Identificador é único e estável, derivado de UUID, não apenas de data/horário; código de exibição é único e persistido; reemissão preserva o identificador.
- **BR-716**: Negociação concluída é imutável no app atual; não há invalidação persistente nem edição retroativa; documentos não são sobrescritos.
- **BR-717**: Dados mínimos para comprovante válido: negociação concluída existente, tipo, data e ao menos um item identificável (item com `exemplar_id`, `internal_code` ou `model_name` não vazio); caso contrário, bloquear com motivo.
- **BR-718**: Backup inclui dados/snapshots/revisões/preferências/logotipo; PDF/PNG exportados não fazem parte do backup; restauração preserva vínculos e não duplica nem colide identificadores.
- **BR-719**: Foto ausente, removida, corrompida ou alterada sem cópia nunca bloqueia a emissão nem é substituída silenciosamente pela foto nova; usar alternativa/omissão.
- **BR-720**: Documentos extensos têm quebra de página/segmentação sem cortes, com totais corretos e legibilidade preservada.
- **BR-721**: Padrões de **Ajustes → Comprovantes** valem para novas emissões; ajustes individuais não alteram dados originais nem padrões sem ação explícita.
- **BR-722**: Existe no máximo um comprovante lógico por negociação; revisões são imutáveis e numeradas.
- **BR-723**: Impressão, salvamento e compartilhamento usam mecanismos nativos do Android; o app não envia documento automaticamente nem escolhe destinatário.
- **BR-724**: Manual, ajuda contextual e FAQ são atualizados na implementação e descrevem limitações e diferença para documento fiscal.
- **BR-725**: Ficam fora do escopo nota fiscal, documento fiscal eletrônico, Receita Federal, pagamento, banco, assinatura certificada, autenticação governamental, envio automático, marketplace e novas modalidades de negociação; propostas futuras ficam registradas separadamente.

### Success Criteria *(mandatory)*

- **CA-701**: Em 100% das vendas concluídas, a oferta **Emitir comprovante** aparece após a persistência, **Concluir sem comprovante** não cria registro e a conclusão não depende da emissão. (FR-701, FR-706, FR-745; BR-701; NFR-705)
- **CA-702**: Em 100% das trocas concluídas, a oferta opcional aparece e o comprovante separa **Miniaturas entregues** e **Miniaturas recebidas**. (FR-702, FR-715, FR-745)
- **CA-703**: Em 100% das negociações concluídas sem comprovante, a ação de emitir depois aparece no histórico; negociações `OPEN`/`RESERVED`/`CANCELLED` não oferecem ação. (FR-703, FR-709, FR-710, FR-746, FR-747; BR-701, BR-716)
- **CA-704**: Em 100% das negociações individuais de venda e troca, o comprovante é gerado com os dados da negociação correspondente e sem agrupar outra negociação. (FR-711, FR-712, FR-713, FR-718; BR-708)
- **CA-705**: Em 100% das vendas originadas de anúncio de lote, o comprovante contém somente o exemplar negociado; nenhum outro item do lote entra; negociações independentes nunca são agrupadas. (FR-718; BR-708)
- **CA-706**: Em 100% das trocas, valores/diferença/valor informado aparecem apenas quando registrados, com o rótulo **Valor informado na negociação**; sem pagador registrado, «quem pagou» é omitido; a troca nunca é tratada como venda. (FR-716; BR-707)
- **CA-707**: Em 100% das emissões sem foto, com foto removida, corrompida ou divergente, o comprovante é gerado com alternativa visual/omissão, sem bloquear nem mostrar foto nova como original. (FR-724; BR-719)
- **CA-708**: Em 100% das emissões sem participantes ou sem observações, o comprovante é gerado e esses campos são omitidos. (FR-707, FR-717; BR-705)
- **CA-709**: Em 100% das vezes que o usuário oculta valores, participantes ou campos, esses dados não aparecem no documento/arquivo e permanecem intactos no banco. (FR-732, FR-734, FR-735; BR-704, BR-713)
- **CA-710**: Em 100% dos PDFs gerados, o documento abre, contém acentos corretos, imagens proporcionais, quebras sem corte/sobreposição, totais corretos e ressalva de documento particular. (FR-739, FR-740, FR-744; BR-712, BR-720)
- **CA-711**: Em 100% dos PNGs gerados, a largura é ≥ 1080 px, o conteúdo é legível e documentos extensos são divididos em partes numeradas sem reduzir a fonte abaixo do legível. (FR-741, FR-744; BR-720)
- **CA-712**: Em 100% dos casos, a pré-visualização reflete o arquivo exportado e permite conferir dados, imagens, valores, participantes, observações e opções antes de salvar/compartilhar/imprimir. (FR-738)
- **CA-713**: Em 100% dos compartilhamentos, o seletor nativo do Android abre com o arquivo e permissão temporária de leitura; o app não envia automaticamente nem escolhe destinatário. (FR-743; BR-723)
- **CA-714**: Em 100% dos cancelamentos de emissão (antes ou depois da confirmação, botão do app, Voltar, recriação de tela), a negociação permanece concluída e acervo/financeiro/anúncios permanecem iguais. (FR-705, FR-727; BR-709)
- **CA-715**: Em 100% das reemissões, o comprovante mantém o mesmo identificador e recebe nova revisão numerada; revisão anterior permanece; nenhuma segunda negociação ou comprovante lógico é criado. (FR-725, FR-726, FR-729; BR-703, BR-715, BR-716, BR-722)
- **CA-716**: Após alterar nome, cor, variante, fabricante, série, escala, código, estado, foto, valores ou observações do exemplar e após arquivar/remover o exemplar, 100% das reemissões mantêm os dados/foto do snapshot e continuam acessíveis. (FR-719, FR-722, FR-723, FR-724, FR-754; BR-706)
- **CA-717**: Em 100% dos testes offline (modo avião), emitir, visualizar, salvar, compartilhar, imprimir e reemitir funcionam sem rede. (FR-708; BR-711; NFR-701, NFR-704)
- **CA-718**: Em 100% de toques repetidos, tentativas simultâneas e reexecuções, existe no máximo um comprovante e uma revisão por solicitação; reinício do app/dispositivo preserva os dados. (FR-728; BR-703; NFR-711)
- **CA-719**: Depois de qualquer operação de comprovante, contagens e estados de negociações, eventos, exemplares, fotos, ofertas, anúncios, financeiro e relatórios permanecem iguais aos de antes; nenhum lançamento financeiro novo aparece. (FR-704, FR-752, FR-753, FR-755; BR-702, BR-707)
- **CA-720**: Em 100% das negociações antigas com dados mínimos, o comprovante é emitido com aviso de dados atuais e congelado no snapshot; sem dados mínimos, a emissão é bloqueada com motivo claro, sem invenção. (FR-720, FR-721; BR-705, BR-717)
- **CA-721**: Quando aprovada a migração 7 → 8, 100% dos dados existentes são preservados, a migração é aditiva e testada ida e volta, e backups antigos restauram sem perda. (FR-757, FR-758; BR-718)
- **CA-722**: Após backup e restauração, 100% dos comprovantes, snapshots, revisões, preferências e logotipo são preservados, sem duplicar negociações/comprovantes nem colidir identificadores; PDF/PNG exportados não entram no backup. (FR-757, FR-758; BR-718)
- **CA-723**: Em tema claro/escuro, fonte 200%, compacta/média/expandida, retrato/paisagem e tablet, 100% dos fluxos funcionam sem corte/sobreposição; o documento mantém fundo claro/contraste. (FR-748, FR-749, FR-751; NFR-707, NFR-714)
- **CA-724**: Em 100% dos fluxos com TalkBack, controles têm rótulos semânticos, ordem de foco coerente, erros acessíveis, contraste ≥ 4.5:1, alvos ≥ 48 dp e nenhuma informação só por cor. (FR-750; NFR-706)
- **CA-725**: Em 100% das falhas simuladas (PDF/PNG, foto, espaço, salvamento, compartilhamento, permissão, negociação inválida, morte do app), o app informa em pt-BR, permite nova tentativa segura quando aplicável, limpa temporários e não altera a negociação. (FR-759, FR-760; BR-710; NFR-713)
- **CA-726**: Em 100% dos testes de desempenho no aparelho de referência, pré-visualização típica ≤ 1 s, PDF/PNG típicos ≤ 2 s e até 100 itens ≤ 5 s, sem travar a interface nem OOM. (FR-761; NFR-703)
- **CA-727**: Em 100% dos documentos, o título é **Comprovante particular de negociação**, a ressalva de não ser documento fiscal/bancário aparece e não há símbolo/selo/afirmação de autenticação governamental ou pagamento confirmado. (FR-714, FR-739; BR-712, BR-725)
- **CA-728**: Em 100% das emissões com personalização, nome de exibição/coleção/apelido/logotipo são opcionais e aplicados conforme a revisão; preferências padrão podem ser salvas em **Ajustes → Comprovantes** e ajustadas por emissão. (FR-731, FR-733, FR-737; BR-721)
- **CA-729**: Em 100% dos dispositivos com serviço de impressão, o diálogo nativo recebe o PDF; sem serviço/impressora, salvar/compartilhar/PNG continuam disponíveis. (FR-742; BR-723)
- **CA-730**: 100% da suíte de regressão existente permanece verde e manual/ajuda contextual/FAQ descrevem a funcionalidade, limitações e diferença para documento fiscal. (FR-756, FR-762, FR-763; BR-724; NFR-708, NFR-709, NFR-710, NFR-712, NFR-715)
- **CA-731**: Em 100% das emissões, arquivos temporários são privados, o compartilhamento usa URI temporária de leitura, logs não contêm dados sensíveis e temporários são limpos após uso, cancelamento, falha ou início do app. (FR-730, FR-736; BR-714; NFR-701, NFR-702)
- **CA-732**: A implementação mantém regra de negócio no domínio/repositório, sem duplicação indevida, com testes sem UI/rede, rastreabilidade de IDs/revisões e nenhuma dependência externa nova sem aprovação. (FR-725, FR-756; NFR-708, NFR-709, NFR-712, NFR-715)

### Cenários de teste

| ID | Cenário | Fluxo esperado | Requisitos |
|---|---|---|---|
| **CT-701** | Venda individual com emissão | Concluir venda → oferta → emitir → conferir prévia → salvar/compartilhar | FR-701, FR-712, FR-745; CA-701 |
| **CT-702** | Venda individual sem emissão | Concluir venda → **Concluir sem comprovante** → nenhum registro criado | FR-701, FR-745; CA-701 |
| **CT-703** | Venda originada de anúncio em lote | Fechar item do lote → concluir venda → comprovante contém só o exemplar negociado | FR-718; CA-705 |
| **CT-704** | Troca individual com emissão | Concluir troca → emitir → seções entregues/recebidas | FR-715, FR-745; CA-702 |
| **CT-705** | Troca com exemplar recebido | Troca com recebido → emitir → dois lados com dados próprios | FR-715, FR-723; CA-702 |
| **CT-706** | Troca com complemento informado | Troca com valor registrado → emitir → valor como **Valor informado na negociação**, sem pagador inventado | FR-716; CA-706 |
| **CT-707** | Emissão posterior pelo histórico | Concluir sem emitir → histórico → **Emitir comprovante** | FR-709, FR-746; CA-703 |
| **CT-708** | Reemissão | Emitido → reemitir com outra opção → mesmo id, nova revisão, revisão anterior preservada | FR-726, FR-729; CA-715 |
| **CT-709** | Emissão sem fotos/ foto corrompida | Exemplar sem foto, foto apagada e imagem corrompida → emitir → alternativa/omissão | FR-724; CA-707 |
| **CT-710** | Emissão sem valores | Ocultar valores → salvar → nenhum valor no arquivo; banco intacto | FR-732; CA-709 |
| **CT-711** | Emissão sem participantes | Sem contraparte → emitir → campo omitido; com nome e opção desligada → omitido | FR-717; CA-708 |
| **CT-712** | Emissão com personalização | Definir nome/coleção/apelido/logotipo → emitir → aplicados; sem dados → emite normalmente | FR-731, FR-737; CA-728 |
| **CT-713** | Salvamento em PDF | Salvar PDF via seletor → abrir → conferir acentos, páginas, imagens, ressalva | FR-740, FR-744; CA-710 |
| **CT-714** | Salvamento em PNG | Salvar PNG → conferir largura/legibilidade; documento extenso → múltiplas partes numeradas | FR-741, FR-744; CA-711 |
| **CT-715** | Compartilhamento nativo | Compartilhar → seletor Android → permissão temporária; cancelar → sem erro | FR-743; CA-713 |
| **CT-716** | Cancelamento da pré-visualização | Abrir prévia → Voltar → nenhum registro, negociação intacta | FR-705, FR-727; CA-714 |
| **CT-717** | Cancelamento do compartilhamento/salvamento | Confirmar emissão → cancelar seletor do sistema → comprovante permanece, negociação intacta | FR-705, FR-727; CA-714 |
| **CT-718** | Falha na geração | Simular falha PDF/PNG → mensagem clara, temporários limpos, sem estado parcial | FR-759, FR-760; CA-725 |
| **CT-719** | Negociação antiga com dados incompletos | Negociação legada sem snapshot → emitir → aviso de dados atuais; sem dados mínimos → bloqueio | FR-720, FR-721; CA-720 |
| **CT-720** | Alteração posterior do cadastro | Emitir → mudar nome/cor/condição/foto → reemitir → dados originais preservados | FR-722, FR-723; CA-716 |
| **CT-721** | Remoção/arquivamento do exemplar | Emitir → arquivar/remover exemplar → reemitir → comprovante continua acessível | FR-722, FR-724; CA-716 |
| **CT-722** | Restauração de backup | Backup após emissão → restaurar → reemitir; backup antigo sem tabelas → funciona como legado | FR-757, FR-758; CA-721, CA-722 |
| **CT-723** | Negociação com muitos itens (layout extensível) | Renderer com 100 itens sintéticos → PDF multipágina/PNG segmentado/cálculo de totais, sem corte | FR-718, FR-740, FR-741, FR-761; CA-726 |
| **CT-724** | Tentativa de emissão duplicada/concorrente | Duplo toque e duas emissões simultâneas → um comprovante/revisão por solicitação | FR-728; CA-718 |
| **CT-725** | Emissão de negociação cancelada/aberta | `OPEN`, `RESERVED`, `CANCELLED` → ação ausente/bloqueada com motivo | FR-702, FR-703, FR-747; CA-703 |
| **CT-726** | Encerramento inesperado durante geração | Matar app no meio → reabrir → sem comprovante parcial; temporários limpos; negociação intacta | FR-730, FR-760; CA-725 |
| **CT-727** | Troca sem exemplar recebido | Troca «só saída» → emitir → recebidas indicada como ausente/omitida sem invenção | FR-715, FR-717; CA-702 |
| **CT-728** | Ocultar dados antes de compartilhar | Prévia mostra dados incluídos; ocultar valores/nomes → compartilhar → dados ausentes | FR-732, FR-735; CA-709 |
| **CT-729** | Impressão nativa | **Imprimir** → diálogo do Android recebe PDF; sem serviço → demais ações disponíveis | FR-742; CA-729 |
| **CT-730** | Falha de espaço/permissão/destino | Sem espaço, permissão negada Android 8–9, destino indisponível → mensagens e nova tentativa segura | FR-744, FR-759; CA-725 |
| **CT-731** | Troca em lote (limitação atual) | Fluxo atual não tem troca com múltiplos itens por lado → não agrupar negociações; layout testado com N itens sintéticos | FR-718; CA-705 |
| **CT-732** | Operação offline | Modo avião → emitir, salvar, compartilhar, imprimir, reemitir → tudo funciona | FR-708; CA-717 |

Cada cenário MUST ter teste automatizado ou evidência registrada na implementação. A futura AFTC (procedimento em `docs/testes/procedimentos/aftc/`) MUST usar estes cenários e critérios como base da matriz, sem resultados fictícios.

### Assumptions

- O fluxo existente de negociação (`closeSale`/`closeTrade`) continua sendo a única implementação de venda/troca; a emissão apenas lê os dados e registra comprovante/snapshot.
- Negociação concluída não é editável nem cancelável no app atual; por isso não há regra de invalidação retroativa nesta SPEC.
- O modelo de comprovante aceita N itens por lado, mas o fluxo atual fornece 1 item em venda e 1 entregue + 0/1 recebido em troca; modalidades mistas/lote não existentes ficam fora do escopo.
- A arquitetura, tabelas, migração 7 → 8, bibliotecas e formato de layout permanecem propostas sujeitas a aprovação (D-040-01…D-040-16 em `research.md`); esta SPEC não antecipa implementação.
- Preferências de comprovante ficam em `app_setting`, seguindo o padrão de `ads.preferences`.
- Ajuda contextual e manual são atualizados na implementação, não nesta etapa.

**Fora do escopo**: nota fiscal, documento fiscal eletrônico, Receita Federal, processamento/confirmação de pagamentos, integração bancária, assinatura digital certificada, autenticação governamental, envio automático de documentos, serviços externos obrigatórios, marketplace, criação de novas modalidades de negociação, alteração retroativa de negociação existente e alterações não relacionadas.

## Limitações atuais e propostas futuras

| Limitação atual | Tratamento nesta SPEC | Proposta futura (fora do escopo) |
|---|---|---|
| Venda em lote de vários exemplares não existe; anúncio de lote negocia um item e encerra o lote | Comprovante só do exemplar negociado; nunca agrupar itens do lote | Nova modalidade de negociação em lote em SPEC própria |
| Troca com mais de um item por lado não existe | Comprovante aceita N itens por lado no modelo; fluxo atual gera 1+1 | Ampliar fluxo de troca para múltiplos itens |
| Negociação mista (venda+troca) não existe | Não criar modalidade; registrar limitação | SPEC própria, se desejada |
| Sem campo de forma de pagamento, desconto, valor unitário | Omitir quando ausente; não deduzir | Estruturar campos financeiros da negociação em SPEC própria |
| Sem campo de quem pagou complemento | Omitir «quem pagou» quando não registrado | Campo opcional na negociação |
| Sem histórico global de negociações | Ação de comprovante no histórico existente por exemplar | Central global de negociações (candidata já registrada na SPEC 007) |
| Sem parallel editing/cancelamento de negociação concluída | Comprovante não tem estado invalidado; documentos históricos preservados | Regra de correção/invalidação em SPEC própria |

## Riscos e medidas de mitigação

- **R-701 — Efeito colateral indevido**: emissão alterar negociação, acervo, anúncio ou financeiro. Mitigação: operação de leitura + escrita restrita a comprovante/snapshot; testes de contagem/estado antes/depois em todas as camadas; nenhuma escrita em tabelas existentes salvo snapshot na conclusão aprovado.
- **R-702 — Snapshot tardio ou mutável**: mudança de cadastro/foto alterar comprovante antigo. Mitigação: snapshot na conclusão para novas negociações; congelamento na primeira emissão para legado; teste de alteração/remoção do exemplar.
- **R-703 — Duplicidade/concorrência**: duas emissões criarem dois comprovantes, duas revisões ou segunda negociação. Mitigação: unicidade por negociação, idempotência transacional, UUID, teste de duplo toque e execução concorrente.
- **R-704 — Dados inventados**: preencher campos ausentes com zero, data de emissão, participante genérico ou foto atual. Mitigação: regra de omissão, teste de legado incompleto e foto corrompida, aviso de dados atuais.
- **R-705 — Documento sem validade aparente ou enganoso**: parecer nota fiscal/comprovante bancário ou afirmar pagamento. Mitigação: título e ressalva obrigatórios, sem símbolos, testes de conteúdo.
- **R-706 — Privacidade e vazamento**: dados em cache, logs ou compartilhamento amplo. Mitigação: cache privado, limpeza, URI temporária, sem logs sensíveis, opções de ocultação e revisão antes de compartilhar.
- **R-707 — Regressão no fluxo de negociação/anúncios**: oferta de emissão bloquear conclusão ou alterar anúncios/financeiro. Mitigação: oferta somente após persistência, **Concluir sem comprovante** como caminho normal, regressão das SPECs 007/038/039.
- **R-708 — Renderização/acentos/imagens**: PDF/PNG cortado, sem acento, com imagem distorcida ou memória excessiva. Mitigação: layout paginado, teste com acentos e 100 itens, imagens proporcionais, processamento em IO com downscale.
- **R-709 — Backup/restauração**: perder snapshot/comprovante, duplicar ou colidir após restauração. Mitigação: incluir tabelas, fotos de snapshot e preferências no backup; testes com backup novo e antigo; validação de vínculo.
- **R-710 — Acessibilidade/responsividade/ajuda**: tela inacessível ou documentação desatualizada. Mitigação: M3, TalkBack, foco, contraste, fonte 200%, classes de janela; atualizar manual/ajuda/FAQ e testar.

## Matriz de rastreabilidade (resumo)

| Risco | Regras | Requisitos principais | Critérios | Cenários |
|---|---|---|---|---|
| R-701 | BR-702, BR-707 | FR-704, FR-752–FR-755 | CA-719 | CT-701–CT-706, CT-715 |
| R-702 | BR-705, BR-706, BR-719 | FR-719–FR-724 | CA-716, CA-720 | CT-719–CT-721 |
| R-703 | BR-703, BR-715, BR-722 | FR-725–FR-728 | CA-715, CA-718 | CT-708, CT-724 |
| R-704 | BR-705, BR-717 | FR-711–FR-717, FR-720, FR-721 | CA-706, CA-708, CA-720 | CT-706, CT-709, CT-711, CT-719, CT-727 |
| R-705 | BR-712 | FR-714, FR-739 | CA-727 | CT-701, CT-710, CT-713 |
| R-706 | BR-713, BR-714 | FR-734–FR-736 | CA-709, CA-724 | CT-710, CT-711, CT-728 |
| R-707 | BR-701, BR-709, BR-710 | FR-701, FR-705, FR-745–FR-747, FR-763 | CA-701, CA-703, CA-714, CA-730 | CT-701, CT-702, CT-716, CT-717, CT-725 |
| R-708 | BR-720 | FR-740, FR-741, FR-761 | CA-710, CA-711, CA-726 | CT-713, CT-714, CT-723 |
| R-709 | BR-718 | FR-757, FR-758 | CA-721, CA-722 | CT-722 |
| R-710 | BR-724 | FR-748–FR-751, FR-762 | CA-723, CA-724, CA-730 | CT-716, CT-723, CT-728, CT-731 |

## Estratégia de testes

- **Unitários (JVM)**: elegibilidade; regra de campos ausentes; semântica de troca vs venda; cálculo de diferença/complemento quando houver dados; formatação pt-BR/moeda/data; opções de ocultação; ID/código de exibição; snapshot/congelamento; legado e bloqueio por dados mínimos; estados; layout model/paginação; nomes de arquivo; políticas de limpeza.
- **Integração (Room em memória/migração)**: snapshot na conclusão em transação única (rollback em falha); criação idempotente/concorrente de comprovante; unicidade negociação→comprovante; revisões imutáveis; migração 7→8 aditiva ida e volta (quando aprovada); backup/restauração com tabelas novas, fotos de snapshot e preferências; restauração de backup antigo; vínculo inválido; ausência de escritas em negociação/exemplar/foto/anúncio/financeiro.
- **Renderização**: PDF e PNG em aparelho/emulador e testes instrumentados (ou JVM com biblioteca de render compatível, a decidir); acentos, caracteres especiais, imagens ausentes/corrompidas, imagens proporcionais, múltiplas páginas/partes, 100 itens, totais, ressalva, limites de memória/tempo.
- **Funcionais/instrumentados**: oferta após venda/troca; concluir sem; emissão posterior; reemissão; cancelar prévia/compartilhamento; salvar PDF/PNG; compartilhar; imprimir; erros simulados; offline; rotação/morte do processo; restauração.
- **Interface e acessibilidade**: compacta/média/expandida; retrato/paisagem; tablet; claro/escuro; fonte 200%; TalkBack/foco/contraste/alvos; estado de progresso; mensagens; sem corte.
- **Integridade e regressão**: contagens antes/depois de negociação, exemplares, fotos, ofertas, anúncios, financeiro; duplo toque/concorrência; backup/restauração; suíte existente de domínio, dados e app verde; ajuda contextual e manual.
- **Evidência de conclusão (portão G6)**: cada cenário CT-701…CT-732 com teste ou evidência registrada; nenhuma falha ignorada ou assert enfraquecido; relatório de auditoria futura segue a AFTC sem resultados fictícios.

## Decisões pendentes de aprovação

As decisões arquiteturais detalhadas, com alternativas, impactos e recomendação técnica, estão em `research.md` (D-040-01…D-040-16). Resumo:

| ID | Decisão | Recomendação técnica |
|---|---|---|
| D-040-01 | Momento do snapshot | Na conclusão para novas negociações; primeira emissão congelada para legado |
| D-040-02 | Armazenar ou regenerar documentos | Regenerar PDF/PNG sob demanda a partir de snapshot/opções |
| D-040-03 | Identidade e versões | UUID estável + código de exibição; 1 comprovante por negociação; revisões numeradas imutáveis |
| D-040-04 | Foto histórica | Cópia privada imutável com checksum no snapshot, incluída no backup |
| D-040-05 | Negociação antiga sem snapshot | Permitir emissão com aviso e snapshot `LEGACY_AT_EMISSION`; bloquear se sem dados mínimos |
| D-040-06 | Numeração de exibição | Código derivado do UUID (ex.: `CP-` + 12 hex), não data/hora |
| D-040-07 | Campos financeiros ausentes | Omitir; não criar colunas de negociação nesta SPEC |
| D-040-08 | Bibliotecas PDF/PNG | Sem dependência nova; `PdfDocument`/Canvas nativos e bitmap/PNG, com abstração testável |
| D-040-09 | PNG extenso | Múltiplas imagens sequenciais numeradas com limite de altura e legibilidade |
| D-040-10 | Backup do snapshot | Incluir tabelas novas, fotos de snapshot e logotipo/preferências; excluir exportados/cache |
| D-040-11 | Migração de banco | Aditiva 7→8 com tabelas novas; nenhuma coluna existente alterada; testes ida/volta |
| D-040-12 | Preferências e logotipo | `app_setting` (`receipts.preferences`), logotipo validado/limitado; sem tabela nova de preferência |
| D-040-13 | Lote/mistas | Não criar nova modalidade; suportar N itens no comprovante; limitar ao fluxo atual |
| D-040-14 | Impressão | `PrintManager` nativo com PDF gerado; opcional quando não houver serviço |
| D-040-15 | Salvamento | PDF via SAF; PNG via `MediaStore` na galeria com tratamento existente de Android 8–9 |
| D-040-16 | Escopo da Constituição | Sem emenda; seguir Art. I–VII e R.1–R.15 |

## Procedência desta etapa

- **Geração de tarefas (2026-12-30)**: criado `tasks.md` com 96 tarefas em 10 fases (Setup, Foundational, US1–US7, Polish), rastreabilidade CT-701…CT-732 e critérios de teste independentes. Nenhuma implementação, migração, build, teste, commit ou push foi executado.
- **Planejamento técnico (2026-12-30)**: elaborados `plan.md`, `contracts/ui-contract.md`, `contracts/receipt-format.md` e `quickstart.md`; atualizados `research.md` (pesquisa técnica R-040-01…R-040-10) e `data-model.md` (`request_id`, notas de schema/backup/exclusão). Nenhum código, banco, migração, teste, dependência, build, commit, push ou AFTC foi executado. `tasks.md` não foi criado; depende da próxima etapa.
- **Aprovação das decisões arquiteturais (2026-12-30)**: o responsável aprovou integralmente as decisões D-040-01…D-040-16 apresentadas em `research.md`, com as recomendações técnicas propostas. A aprovação não inclui implementação, migração, alteração de código, testes, commit, push ou merge; `plan.md` e `tasks.md` aguardam autorização expressa.
- **Autorização (2026-12-30)**: elaborar a especificação da SPEC 040 sem implementação, sem alterar funcionalidades, banco, dados, dependências, Constituição, SPECs anteriores, sem testes destrutivos e sem commit/push/merge.
- **Análise realizada**: `AGENTS.md` da raiz e `specs/AGENTS.md`; Constituição; SPECs 007, 038 e 039; código de negociação (`NegotiationEntity`, `NegotiationEventEntity`, `DuplicateRepositories`, `NegotiationScreen`, `NegotiationViewModel`, `NegotiationHistoryScreen`); financeiro (`FinanceDao`, `FinanceRepositoryImpl`); banco (`AppDatabase` v7, `ExemplarEntity`, `PhotoEntity`); backup (`FileBackupService`, `ReferencedImagePaths`); exportação/compartilhamento/impressão (`PdfReportWriter`, `PdfLabelWriter`, `ReportExport`, `AdImageSaver`, `AdShareLauncher`, `FichaShareLauncher`, `LabelPrint`); configurações (`SettingsScreen`, `app_setting`); ajuda (`Help*`, `docs/manual`); padrões de spec/checklists/contratos das SPECs 038 e 039; procedimento AFTC (`docs/testes/procedimentos/aftc/README.md`).
- **Criados nesta etapa**: `specs/040-comprovantes-vendas-trocas/spec.md`, `research.md`, `data-model.md`, `checklists/requirements.md`, `PROGRESSO.md`.
- **Não criados nesta etapa**: `plan.md`, `tasks.md`, `contracts/`, `quickstart.md` — dependem da aprovação das decisões D-040-01…D-040-16, conforme Art. VII e seção 40 do pedido. Serão elaborados após autorização expressa.
- **Integridade da etapa**: nenhum código de produção alterado; nenhuma funcionalidade implementada; nenhum dado real alterado; nenhuma migração executada; nenhum commit, push ou merge; nenhuma auditoria funcional executada; nenhum resultado de teste criado.
- **Próxima etapa recomendada**: revisar e aprovar as decisões em `research.md` (ou indicar alternativas); depois autorizar o planejamento técnico e a geração de tarefas.
