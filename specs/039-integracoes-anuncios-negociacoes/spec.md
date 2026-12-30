# Feature Specification: Integração de anúncios com negociações

**Feature Branch**: `039-integracoes-anuncios-negociacoes`

**Created**: 2026-12-28

**Status**: APROVADA (G1), PLANEJADA (G3) e IMPLEMENTADA (working tree) — D-603 e D-605 resolvidas no planejamento; revisões documentais das SPECs 007, 038 e 039 autorizadas (Opção B) e aplicadas em 2026-12-28; auditoria das 4 etapas concluída em 2026-12-29 (recomendação: aprovada com ressalvas) e correções autorizadas aplicadas em 2026-12-29 (P-001, P-002, P-012, P-016, P-017).

**Input**: User description: "Integração entre o encerramento de anúncios (SPEC 038) e a negociação de exemplares (SPEC 007), garantindo consistência entre acervo, anúncios, histórico de negociações e registros financeiros existentes, sem duplicidade e sem retirada indevida de exemplares."

**Base**: relatório de análise de integração já concluído nesta conversa (código atual na branch `main`, commit `fd7446e`). Em 2026-12-28, as SPECs 007 e 038 receberam as revisões documentais autorizadas (Opção B, ver **Procedência desta etapa**); nenhum código, banco de dados, migração, commit, push ou merge foi alterado.

> **Numeração**: FR-601+, NFR-601+, BR-601+, SC-601+, R-601+ para não colidir com as numerações existentes (SPEC 005 usa FR-3xx, 006 FR-4xx, 007 FR-5xx, 038 FR-001 a FR-058).

## Clarifications

### Decisões de negócio aprovadas (entrada desta spec)

- Motivo **Vendido** → anúncio `CLOSED`, exemplar `SOLD`; reutiliza o fluxo existente de venda.
- Motivo **Trocado** → anúncio `CLOSED`, exemplar `TRADED`; reutiliza o fluxo existente de troca.
- Motivo **Desisti de vender** → anúncio `WITHDRAWN`, exemplar `OWNED`; sem negociação, financeiro ou evento.
- Motivo **Outro motivo** → anúncio `WITHDRAWN`, exemplar `OWNED`; exige descrição, sem negociação, financeiro ou evento.
- Venda ou troca concluída pela ficha do exemplar encerra automaticamente todos os anúncios ativos vinculados.
- Anúncio de lote é encerrado por inteiro quando qualquer item é vendido ou trocado; os demais exemplares permanecem no acervo e sem novos registros.
- Reativação e compartilhamento validam o estado real de todos os exemplares vinculados.
- Nenhum registro histórico é inventado para anúncios antigos.
- **Q1 (revisada em 2026-12-28, Opção B)**: a interface de **Meus anúncios** oferece **Encerrar anúncio** com os motivos **Vendido**, **Trocado**, **Desisti de vender** e **Outro motivo**, além de **Cancelar**; as ações antigas **Negociação concluída** e **Retirar** foram removidas da interface, sem ação redundante. A regra é centralizada no domínio, não na interface: o mesmo encerramento está acessível pela tela do anúncio e pelo fluxo de negociação iniciado na tela da miniatura.
- **Q2 (revisada em 2026-12-28, Opção B)**: registros antigos de anúncios encerrados pelas ações removidas ou por versões anteriores permanecem preservados e são exibidos como **motivo não informado**, sem vínculo, descrição ou data/hora inventados; não existe ação nova para gerar esse tipo de registro.
- **Q3 (2026-12-28)**: com negociação ativa em aberto, **Encerrar anúncio → Vendido/Trocado** abre a negociação existente para conclusão e nunca cria uma segunda.
- **Q4 (2026-12-28)**: somente anúncios ativos (`AVAILABLE`/`RESERVED`), com todos os exemplares `OWNED`, podem ser compartilhados; anúncios `CLOSED` e `WITHDRAWN` precisam de reativação antes de compartilhar.
- **Q5 (2026-12-28)**: na restauração de backup com vínculo de negociação inexistente, restaurar o anúncio e o encerramento, remover apenas o vínculo inválido e avisar o usuário.

### Session 2026-12-28

- Q: A nova ação «Encerrar anúncio» deve substituir as ações atuais «Negociação concluída» e «Retirar» em Meus anúncios? → A: Sim (revisão de 2026-12-28, Opção B); as ações antigas são removidas da interface por serem redundantes, sem manter ações apenas por compatibilidade; os dados e registros antigos permanecem preservados.
- Q: Como os registros antigos encerrados por «Negociação concluída» ou «Retirar» devem ser exibidos? → A: Como motivo não informado, sem inventar motivo, vínculo ou data.
- Q: Por onde o encerramento fica acessível? → A: pela tela do anúncio (**Encerrar anúncio**: Vendido, Trocado, Desisti de vender, Outro motivo ou Cancelar) e pelo fluxo de negociação existente iniciado na tela da miniatura, que encerra automaticamente os anúncios ativos quando a venda ou troca é concluída. A regra é centralizada no domínio; os dois caminhos usam a mesma regra, sem processamento duplicado.
- Q: Ao iniciar «Encerrar anúncio → Vendido/Trocado» para exemplar com negociação ativa, o que o app deve fazer? → A: Reaproveitar a negociação ativa existente para conclusão; nunca criar uma segunda.
- Q: Um anúncio `CLOSED` legado com exemplar ainda no acervo deve poder ser compartilhado diretamente? → A: Não; bloquear todo anúncio encerrado (`CLOSED`/`WITHDRAWN`); reativar antes, com validação dos exemplares.
- Q: Ao restaurar backup com vínculo de encerramento para negociação inexistente, o que o app deve fazer? → A: Restaurar o anúncio e o encerramento, remover somente o vínculo inválido e avisar o usuário.

### Decisões de negócio resolvidas no planejamento (ver tabela no fim da spec)

- **D-603**: Limite da descrição de **Outro motivo** fixado em 200 caracteres, obrigatória (descrição complementar opcional até 200 caracteres); registrado em `research.md` R-039-11 e `data-model.md`.
- **D-605**: Apresentação do encerramento pelo anúncio reutiliza a rota/tela de negociação existente com argumentos opcionais e diálogos compartilhados; registrado em `research.md` R-039-04/10/11 e `contracts/ui-contract.md`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Encerrar anúncio como Vendido (Priority: P1)

O colecionador está em **Meus anúncios**, abre o menu de um anúncio ativo, toca em **Encerrar anúncio** e escolhe **Vendido**. O app reaproveita o fluxo de venda existente, pede o valor recebido e os demais dados exigidos, confirma as consequências, registra a venda e o exemplar passa a `SOLD`; todos os anúncios ativos do exemplar ficam `CLOSED` com motivo e data.

**Why this priority**: é o caminho principal de fechamento real do anúncio sem criar um segundo fluxo de venda nem duplicar financeiro.

**Independent Test**: criar exemplar disponível com anúncio individual ativo, encerrar por **Vendido** com valor válido e conferir: uma única negociação concluída, um exemplar `SOLD`, um lançamento financeiro, anúncio `CLOSED` com motivo `SOLD`, data e vínculo com a negociação.

**Acceptance Scenarios**:

1. **Given** um anúncio `AVAILABLE` ou `RESERVED` vinculado a um exemplar `OWNED`, **When** o colecionador toca em **Encerrar anúncio**, **Then** o app oferece os quatro motivos e permite cancelar.
2. **Given** o motivo **Vendido** escolhido, **When** o fluxo de venda é concluído com valor válido, **Then** o exemplar fica `SOLD`, a negociação é registrada uma única vez, o anúncio selecionado e todos os anúncios ativos do mesmo exemplar ficam `CLOSED` com motivo `SOLD`, data/hora e vínculo com a negociação.
3. **Given** o motivo **Vendido** escolhido e o valor vazio ou inválido, **When** tenta concluir, **Then** o app mostra a causa em pt-BR e não altera exemplar, anúncio, negociação nem financeiro.
4. **Given** a confirmação de conclusão, **When** o usuário cancela antes de confirmar, **Then** nada é gravado e o app retorna à origem.

---

### User Story 2 - Encerrar anúncio como Trocado (Priority: P1)

O colecionador escolhe **Encerrar anúncio → Trocado** em um anúncio ativo. O app reutiliza o fluxo de troca existente, permite informar o exemplar recebido (opcional, `OWNED` e diferente do negociado), registra a troca e marca o exemplar negociado como `TRADED`; todos os anúncios ativos vinculados ficam `CLOSED` com motivo `TRADED`.

**Why this priority**: completa o outro desfecho real de anúncio, com as mesmas garantias de consistência da venda.

**Independent Test**: encerrar anúncio ativo por **Trocado** sem exemplar recebido e depois com exemplar recebido válido; conferir exemplar `TRADED`, anúncios ativos encerrados e ausência de movimentação financeira.

**Acceptance Scenarios**:

1. **Given** o motivo **Trocado** escolhido, **When** a troca é concluída sem exemplar recebido, **Then** o exemplar negociado fica `TRADED`, os anúncios ativos vinculados ficam `CLOSED` com motivo `TRADED` e não há movimentação financeira.
2. **Given** o motivo **Trocado** escolhido e um exemplar recebido informado, **When** o recebido não está `OWNED` ou é o próprio exemplar negociado, **Then** o app recusa com mensagem em pt-BR e não grava nada.
3. **Given** o motivo **Trocado** escolhido e um exemplar recebido válido, **When** conclui, **Then** o vínculo com o recebido é preservado sem alterar o status do recebido, conforme regra existente.

---

### User Story 3 - Concluir venda ou troca pela ficha do exemplar (Priority: P1)

O colecionador abre a ficha de um exemplar e conclui **Negociar → Venda** ou **Negociar → Troca**. Os anúncios ativos vinculados ao exemplar são encerrados automaticamente, com motivo correspondente, data/hora e vínculo com a negociação, sem exigir que o colecionador volte para Meus anúncios.

**Why this priority**: a integração inversa evita anúncios ativos de exemplares já fora do acervo.

**Independent Test**: concluir venda pela ficha de exemplar que possui dois anúncios ativos (individual e lote) e conferir que ambos ficaram `CLOSED` com motivo `SOLD`, sem alterar outros anúncios.

**Acceptance Scenarios**:

1. **Given** um exemplar `OWNED` com anúncios `AVAILABLE` e `RESERVED` de outros exemplares também, **When** a venda é concluída pela ficha do exemplar, **Then** somente os anúncios ativos vinculados ao exemplar negociado são encerrados e os anúncios não relacionados permanecem iguais.
2. **Given** um exemplar com dois anúncios ativos, **When** a troca é concluída pela ficha, **Then** os dois anúncios ficam `CLOSED` com motivo `TRADED`, data/hora e vínculo com a negociação, e o histórico é preservado.
3. **Given** conclusão de venda ou troca em qualquer tela do app, **When** a operação termina, **Then** não resta nenhum anúncio ativo vinculado ao exemplar negociado.

---

### User Story 4 - Desistir de vender ou encerrar por outro motivo (Priority: P2)

O colecionador desiste de vender ou informa outro motivo. O anúncio selecionado vai para `WITHDRAWN`, o exemplar continua `OWNED`, nenhum registro de negociação ou financeiro é criado e os demais anúncios do exemplar não mudam. O anúncio pode ser reativado depois se o exemplar continuar no acervo.

**Why this priority**: separa o simples encerramento comercial da saída real do exemplar.

**Independent Test**: encerrar um anúncio por **Desisti de vender** e outro por **Outro motivo** com descrição; conferir exemplar `OWNED`, ausência de negociação/financeiro/evento, demais anúncios intactos e reativação permitida.

**Acceptance Scenarios**:

1. **Given** um anúncio ativo e o motivo **Desisti de vender**, **When** confirma, **Then** somente esse anúncio fica `WITHDRAWN`, o exemplar e a oferta ficam iguais, não há negociação/financeiro/evento e os outros anúncios do exemplar não mudam.
2. **Given** o motivo **Outro motivo**, **When** a descrição está vazia, **Then** o app bloqueia com mensagem em pt-BR e não encerra o anúncio.
3. **Given** o motivo **Outro motivo** com descrição válida, **When** confirma, **Then** a descrição, o motivo e a data/hora ficam registrados no anúncio, o anúncio fica `WITHDRAWN` e o exemplar continua `OWNED`.
4. **Given** um anúncio `WITHDRAWN` por desistência ou outro motivo com o exemplar `OWNED`, **When** o colecionador solicita **Reativar**, **Then** a reativação é permitida.

---

### User Story 5 - Anúncio de lote com venda ou troca de um item (Priority: P2)

O colecionador encerra um anúncio de lote escolhendo **Vendido** ou **Trocado**. O app permite selecionar um dos exemplares do lote, avisa claramente que o anúncio inteiro será encerrado e que os demais exemplares ficam no acervo, e pede confirmação antes de concluir. Somente o exemplar negociado muda de estado; os demais não recebem negociação nem financeiro.

**Why this priority**: lote é um caso frequente e não pode retirar exemplares indevidamente.

**Independent Test**: criar lote com dois exemplares `OWNED` ativos, encerrar por **Vendido** selecionando um deles; conferir o primeiro `SOLD`, o segundo `OWNED` sem negociação nem financeiro, anúncio inteiro `CLOSED` com a composição histórica preservada, reativação e compartilhamento bloqueados.

**Acceptance Scenarios**:

1. **Given** um anúncio de lote ativo com dois ou mais exemplares, **When** escolhe **Encerrar anúncio → Vendido**, **Then** o app permite selecionar o exemplar negociado entre os itens disponíveis e exibe aviso de encerramento integral do lote e permanência dos demais exemplares.
2. **Given** o lote com um exemplar selecionado e a venda concluída, **When** consulta o acervo, **Then** somente o exemplar negociado está `SOLD`; os demais continuam `OWNED`, sem negociação e sem movimentação financeira; o anúncio inteiro fica `CLOSED` com motivo `SOLD` e a composição de itens do lote permanece no histórico.
3. **Given** o lote encerrado pela venda de um item, **When** tenta reativar ou compartilhar o anúncio, **Then** o app bloqueia e explica que existe exemplar fora do acervo.
4. **Given** o aviso de lote, **When** o usuário cancela antes de confirmar, **Then** nada é alterado e o app retorna à origem.

---

### User Story 6 - Proteger reativação e compartilhamento (Priority: P2)

O colecionador tenta reativar um anúncio cujo exemplar está vendido, trocado ou fora do acervo, ou tenta compartilhar um anúncio desatualizado em qualquer ponto de entrada. O app bloqueia com mensagem em pt-BR explicando o motivo, inclusive para lotes.

**Why this priority**: impede que um anúncio antigo divulgue como disponível um exemplar que já saiu do acervo.

**Independent Test**: tentar reativar e compartilhar anúncios com exemplar `SOLD`, `TRADED` e `ARCHIVED` a partir de Meus anúncios, editor, pré-visualização e gerador; todas as tentativas devem ser bloqueadas.

**Acceptance Scenarios**:

1. **Given** um anúncio `CLOSED` ou `WITHDRAWN` cujo exemplar está `SOLD`, `TRADED` ou `ARCHIVED`, **When** o colecionador tenta **Reativar**, **Then** o app bloqueia, explica em pt-BR qual exemplar impede a operação e não altera o anúncio.
2. **Given** um anúncio de lote em que um item está fora do acervo, **When** tenta reativar, **Then** o app bloqueia mesmo que os demais itens estejam `OWNED`.
3. **Given** um anúncio com exemplar vendido, trocado ou ausente, **When** o usuário toca em **Compartilhar** em Meus anúncios, editor, pré-visualização, gerador, compartilhamento individual ou de lote, **Then** o app revalida o estado atual, bloqueia com mensagem em pt-BR e não abre o seletor de compartilhamento.
4. **Given** um anúncio de exemplar `OWNED` sem pendências, **When** o usuário reativa ou compartilha, **Then** a operação funciona como antes, com reserva/marcar disponível preservados.

---

### User Story 7 - Histórico, dados legados e backup (Priority: P3)

O colecionador consulta anúncios encerrados com motivo e data, entende registros antigos sem motivo como "não informado" e restaura um backup mantendo os novos campos.

**Why this priority**: preserva rastreabilidade sem inventar dados.

**Independent Test**: abrir um anúncio encerrado novo e um legado, conferir motivo/data e rótulo de legado; gerar backup, restaurar e conferir campos, vínculos e histórico.

**Acceptance Scenarios**:

1. **Given** um anúncio encerrado após a SPEC 039, **When** abre o histórico, **Then** motivo, descrição (quando houver), data/hora e vínculo com a negociação (quando houver) são exibidos.
2. **Given** um anúncio `CLOSED` ou `WITHDRAWN` legado sem motivo, **When** abre o histórico, **Then** o app informa que o motivo não foi registrado (registro anterior), sem inventar venda, troca ou data de encerramento.
3. **Given** backup com anúncios encerrados novos, **When** restaura o backup, **Then** motivo, descrição, data/hora, vínculo e composição do lote são preservados e os vínculos permanecem íntegros.
4. **Given** backup antigo sem os novos campos, **When** restaura, **Then** os anúncios ficam como legado, sem perda silenciosa de informação.

---

### Edge Cases

- Registro antigo de anúncio encerrado por ação removida (**Negociação concluída** ou **Retirar**) ou por versão anterior: dados e registros preservados; exibe «Motivo não informado», sem data/hora, vínculo ou descrição inventados; validações de reativação e compartilhamento continuam orientadas pelo estado real dos exemplares.
- Anúncio `WITHDRAWN`/`CLOSED` legado com motivo não informado; exibição explícita de legado.
- Exemplar já tem negociação ativa ao iniciar encerramento por Vendido/Trocado pela tela do anúncio: reaproveitar a negociação ativa existente; nunca abrir segunda.
- Venda/troca concluída após o anúncio ter sido retirado por desistência: anúncio já está `WITHDRAWN` e não é reescrito; histórico anterior preservado; o anúncio permanece não ativo.
- Anúncio reativado e encerrado novamente: novo registro de encerramento sem apagar os anteriores.
- Cliques repetidos em **Concluir**; dupla confirmação; tela recriada durante a operação.
- Falha de banco/I/O no meio da transação: rollback integral, mensagem em pt-BR, possibilidade de tentar de novo.
- Lote com item já fora do acervo antes do encerramento: não permitir selecionar item não `OWNED`; se todos estiverem indisponíveis, bloquear com explicação.
- Lote com 1 exemplar restante no acervo: permitir negociar esse exemplar e encerrar o lote inteiro; demais itens históricos permanecem no anúncio.
- Exemplar do anúncio apagado/ausente (dado inconsistente): bloquear reativação e compartilhamento com mensagem explicativa; não inventar estado `OWNED`.
- Fonte do sistema em 200%, tema claro/escuro, rotação, paisagem, tablet e dobra.
- Cancelamento pelo botão do app, botão Voltar do dispositivo ou fechamento do diálogo: nenhuma alteração.
- Restauração de backup com vínculo de negociação inexistente: restaurar anúncio e encerramento, remover somente o vínculo inválido e avisar o usuário; nenhum outro dado é descartado.

### Comportamento por classe de janela

- **Compacta (< 600 dp)**: seleção de motivo e avisos em folha modal/diálogo de largura total; rolagem vertical; ações **Cancelar** e **Confirmar/Continuar** alcançáveis; textos quebram sem corte com fonte até 200%.
- **Média (600–839 dp)**: conteúdo em largura de leitura limitada; diálogos/folhas sem esticar pela tela; lista de anúncios mantém adaptação existente.
- **Expandida (≥ 840 dp)**: diálogos/folhas podem virar painel; nenhum conteúdo cortado ou sobreposto; ações primárias visíveis.
- **Paisagem em celular**: rolagem vertical única, sem rolagem horizontal; insets e dobra respeitados.
- **Tema claro e escuro**: segue o tema do app; mensagens, motivos e ícones permanecem legíveis e não dependem só de cor.

## Requirements *(mandatory)*

### Functional Requirements

#### Encerramento de anúncio por motivo

- **FR-601**: **Meus anúncios** MUST oferecer a ação **Encerrar anúncio** para anúncios ativos (`AVAILABLE` ou `RESERVED`), individuais e de lote, e MUST manter as ações existentes **Reservar**, **Marcar disponível** e **Reativar** com as novas validações. Anúncio já `CLOSED` ou `WITHDRAWN` MUST NOT oferecer **Encerrar anúncio**. As ações antigas **Negociação concluída** e **Retirar** MUST NOT ser oferecidas na interface, por serem redundantes (Q1); os registros históricos dessas ações permanecem preservados.
- **FR-602**: **Encerrar anúncio** MUST apresentar as opções **Vendido**, **Trocado**, **Desisti de vender**, **Outro motivo** e **Cancelar**, em pt-BR, e MUST permitir cancelar antes de qualquer gravação.
- **FR-603**: **Vendido** MUST reutilizar o fluxo de venda existente (`NegotiationViewModel`/`NegotiationScreen`, `CloseSaleUseCase`, `updateStatus`/conclusão existente), exigir valor recebido e os demais dados exigidos hoje, registrar a negociação uma única vez com eventos e auditoria existentes, marcar o exemplar negociado como `SOLD` e encerrar todos os anúncios ativos vinculados ao exemplar com motivo `SOLD`, data/hora e vínculo com a negociação, preservando o histórico (FR-063).
- **FR-604**: **Trocado** MUST reutilizar o fluxo de troca existente, preservar a possibilidade de informar o exemplar recebido opcional e validá-lo conforme as regras existentes (`OWNED` e diferente do negociado), registrar a negociação uma única vez e marcar o exemplar negociado como `TRADED`, encerrando todos os anúncios ativos vinculados com motivo `TRADED`, data/hora e vínculo com a negociação.
- **FR-605**: **Desisti de vender** MUST alterar somente o anúncio selecionado para `WITHDRAWN`, manter o exemplar e os demais exemplares do lote como `OWNED`, não criar negociação, evento de conclusão nem movimentação financeira e não alterar outros anúncios vinculados ao mesmo exemplar. A reativação posterior MUST ser permitida quando o exemplar continuar `OWNED` (FR-618).
- **FR-606**: **Outro motivo** MUST exigir descrição não vazia (limite proposto: 200 caracteres, ver D-603), registrar motivo `OTHER`, a descrição e a data/hora no anúncio, alterar somente o anúncio selecionado para `WITHDRAWN`, manter o exemplar no acervo e não criar negociação, evento de conclusão nem movimentação financeira.
- **FR-607**: Cancelar o preenchimento, o aviso ou a confirmação de qualquer motivo MUST NOT concluir venda ou troca, alterar o estado do exemplar, encerrar o anúncio, gerar registro financeiro ou evento de conclusão; o app MUST retornar de forma previsível à tela de origem.
- **FR-608**: Operações que alteram o acervo (**Vendido** e **Trocado**) MUST exigir confirmação explícita que informe as consequências (exemplar sai do acervo, anúncios ativos vinculados serão encerrados; no lote, o anúncio inteiro será encerrado e os demais exemplares ficarão no acervo). **Desisti de vender** e **Outro motivo** MUST informar que só o anúncio será encerrado e o exemplar ficará no acervo.
- **FR-609**: Ao encerrar por **Vendido** ou **Trocado**, se o exemplar já possuir negociação ativa (`OPEN`/`RESERVED`), o app MUST abrir a negociação existente para conclusão e MUST NOT criar segunda negociação; sem negociação ativa, MUST abrir o fluxo existente para conclusão (Q3).

#### Integração inversa (exemplar → anúncios)

- **FR-610**: Quando uma venda ou troca for concluída diretamente pela ficha do exemplar, por **Negociar**, pelo fluxo de negociação iniciado na tela da miniatura ou por qualquer outra tela que chame a conclusão existente, o app MUST identificar todos os anúncios ativos (`AVAILABLE`/`RESERVED`) vinculados ao exemplar negociado e encerrá-los automaticamente com o motivo correspondente (`SOLD`/`TRADED`), data/hora e vínculo com a negociação, preservando o histórico e sem alterar anúncios sem relação com o exemplar.
- **FR-611**: Anúncios já `CLOSED` ou `WITHDRAWN` vinculados ao exemplar MUST NOT ser reescritos pela integração inversa; o histórico e o motivo anterior permanecem.
- **FR-612**: A integração inversa MUST funcionar independentemente da tela de origem e MUST produzir o mesmo resultado que o encerramento iniciado pelo anúncio.

#### Lote

- **FR-613**: Quando qualquer exemplar de um anúncio de lote for vendido ou trocado, o anúncio inteiro MUST ser encerrado (`CLOSED`) com o motivo correspondente, data/hora e vínculo com a negociação; os demais exemplares do lote MUST permanecer `OWNED`, sem negociação, sem movimentação financeira e sem eventos de conclusão, e a composição histórica dos itens do lote MUST ser preservada.
- **FR-614**: Iniciar **Vendido** ou **Trocado** por um anúncio de lote MUST permitir selecionar o exemplar que está sendo negociado entre os itens `OWNED` do lote, informar claramente que o anúncio inteiro será encerrado e que os demais exemplares permanecem no acervo, e solicitar confirmação antes da conclusão.
- **FR-615**: Se nenhum item do lote estiver `OWNED`, o app MUST bloquear o início da negociação pelo lote com mensagem em pt-BR; itens fora do acervo MUST NOT ser selecionáveis.
- **FR-616**: A reativação de um lote MUST ser bloqueada enquanto qualquer exemplar vinculado estiver fora do acervo, mesmo que os demais estejam `OWNED` (FR-618).

#### Reativação

- **FR-617**: Antes de reativar qualquer anúncio, o app MUST validar a existência e o estado atual de todos os exemplares vinculados; a reativação MUST ser permitida somente quando todos estiverem `OWNED`.
- **FR-618**: A reativação MUST ser bloqueada com mensagem explicativa em pt-BR quando qualquer exemplar estiver `SOLD`, `TRADED`, `ARCHIVED` ou ausente, identificando o impedimento; a regra MUST existir na camada de domínio e de persistência, não somente na interface.
- **FR-619**: A validação de reativação MUST valer para anúncios individuais e de lote e MUST considerar o estado real no momento da operação, não apenas o estado visual da tela.

#### Compartilhamento

- **FR-620**: O app MUST permitir compartilhar somente anúncios ativos (`AVAILABLE`/`RESERVED`) cujos exemplares vinculados existam e estejam todos `OWNED`; MUST bloquear com mensagem explicativa em pt-BR qualquer anúncio `CLOSED` ou `WITHDRAWN` e qualquer anúncio com exemplar fora do acervo, sem abrir o seletor de compartilhamento nem gerar arte como disponível (Q4).
- **FR-621**: A validação de compartilhamento MUST ser aplicada em todos os pontos de entrada: **Meus anúncios**, tela de edição, tela de pré-visualização, gerador de anúncios, compartilhamento individual, compartilhamento de lote e demais caminhos existentes.
- **FR-622**: A disponibilidade MUST ser revalidada imediatamente antes da operação de compartilhar, na camada de domínio/persistência, sem depender exclusivamente do estado visual da tela ou de dados em memória.
- **FR-623**: Anúncio `CLOSED` ou `WITHDRAWN` MUST NOT ser compartilhado diretamente; o app MUST explicar e oferecer **Reativar**, que valida os exemplares (FR-617 a FR-619); a validação de exemplar fora do acervo é adicional ao bloqueio de anúncio encerrado (Q4).

#### Persistência, histórico e dados legados

- **FR-624**: O anúncio encerrado pelos fluxos desta SPEC (**Encerrar anúncio** ou integração inversa) MUST registrar, de forma persistente, o motivo (`AdClosureReason`: `SOLD`, `TRADED`, `GAVE_UP`, `OTHER`, além do estado explícito de não informado), a descrição complementar (obrigatória para `OTHER`, opcional nos demais), a data/hora do encerramento e o vínculo com a negociação quando aplicável. Registros antigos encerrados pelas ações removidas **Negociação concluída**/**Retirar** ou por versões anteriores MUST permanecer com os campos de encerramento nulos e ser exibidos como **não informado**, sem descrição, sem vínculo com negociação e sem data/hora de encerramento (Q2).
- **FR-625**: Anúncios encerrados por **Encerrar anúncio** MUST exibir motivo e data no histórico/lista; anúncios legados e registros antigos de ações removidas MUST exibir indicação explícita de que o motivo não foi registrado, sem inventar motivo, negociação ou data de encerramento.
- **FR-626**: Reativar um anúncio e encerrá-lo novamente MUST NOT apagar o registro de encerramento anterior; o histórico de encerramentos MUST ser preservado de forma append-only (conceitualmente, registro de encerramento).
- **FR-627**: A evolução de persistência MUST ser aditiva e não destrutiva (proposta: migração 6 → 7, sujeita à confirmação do planejamento técnico), preservando todos os anúncios e dados existentes; registros antigos recebem ausência explícita de motivo/data, sem valores inventados.
- **FR-628**: O backup e a restauração MUST preservar motivo, descrição, data/hora, vínculo com negociação, histórico de encerramento e composição do lote; backups antigos MUST restaurar conforme a política existente sem perda silenciosa. Se um vínculo de encerramento apontar para negociação inexistente no pacote, o app MUST restaurar o anúncio e os demais dados do encerramento, remover somente o vínculo inválido e avisar o usuário em pt-BR, sem inventar negociação (Q5).
- **FR-629**: MUST NOT existir exclusão de anúncios nem de exemplares; encerrar, reativar, vender ou trocar MUST preservar o histórico (Art. I.7).

#### Transação, idempotência e reutilização

- **FR-630**: A conclusão de venda/troca MUST ser atômica entre negociação, exemplar, eventos, financeiro, encerramento dos anúncios ativos e registro de histórico; qualquer falha MUST causar rollback integral, sem dados parcialmente atualizados.
- **FR-631**: A operação MUST ser idempotente contra cliques repetidos, dupla confirmação, reexecução ou recriação de tela; MUST NOT criar segunda negociação, segundo evento, segundo lançamento financeiro ou segundo registro de encerramento para a mesma operação.
- **FR-632**: MUST ser reutilizada uma única implementação de venda/troca (`closeSale`/`closeTrade` existentes e casos de uso existentes); MUST NOT ser criado fluxo paralelo de negociação nem segunda regra de negócio. A regra de encerramento MUST ser centralizada no domínio e no repositório, não na interface; a tela do anúncio e o fluxo de negociação iniciado pela tela da miniatura MUST usar a mesma regra e o mesmo hook transacional, sem processamento duplicado.
- **FR-633**: O encerramento de anúncio MUST reutilizar `AdvertisementRepository`, `AdvertisementRules`, mecanismos existentes de auditoria, histórico, backup e restauração; componentes compartilhados podem ser extraídos no planejamento, sem duplicar regra de negócio.
- **FR-634**: Encerrar um anúncio por **Vendido** ou **Trocado** MUST registrar exatamente a mesma negociação, eventos e lançamentos financeiros que a conclusão iniciada pela ficha do exemplar; não pode haver diferença de resultado entre as origens.

#### Interface, acessibilidade e responsividade

- **FR-635**: A interface MUST manter o padrão visual e o Design System existentes, com Material Design 3, textos claros em pt-BR, feedback explícito de sucesso ou falha (Art. IV.4) e mensagens acionáveis.
- **FR-636**: Novos diálogos, folhas e fluxos MUST permitir cancelar antes da confirmação, garantir navegação correta após concluir ou cancelar, evitar telas intermediárias desnecessárias e respeitar o retorno pelo botão do app e pelo botão Voltar do dispositivo (Art. IV.7, IV.9).
- **FR-637**: A interface MUST atender às classes de janela compacta, média e expandida, retrato e paisagem, sem conteúdo cortado, sobreposto ou inacessível, respeitando insets e dobra (Art. VII).
- **FR-638**: A interface MUST ser acessível: alvos de toque ≥ 48 × 48 dp, contraste ≥ 4.5:1, rótulos semânticos e leitura adequada pelo TalkBack, ordem de foco coerente, identificação de controles, suporte a D-pad/teclado externo e fonte do sistema até 200% sem corte, sem depender apenas de cor (Art. IV.6, VII.10).

#### Documentação e preservação

- **FR-639**: Manual do usuário (capítulo 41 e capítulo de negociação), ajuda contextual, testes de cobertura da ajuda, README, `docs/continua.md`, `docs/encerramento-spec-038.md` e `tools/manualgen` MUST ser atualizados na etapa de implementação, não nesta especificação.
- **FR-640**: A implementação MUST NOT alterar funcionalidades sem relação com esta SPEC, MUST preservar as alterações locais existentes e MUST NOT modificar a SPEC 007 ou a SPEC 038 sem autorização. As revisões documentais autorizadas em 2026-12-28 estão registradas nesta SPEC e aplicadas nas SPECs 007 e 038; qualquer outra alteração continua dependendo de autorização.

### Non-Functional Requirements

- **NFR-601**: Consistência transacional: conclusão de venda/troca e encerramento de anúncios MUST ocorrer na mesma transação; teste de falha MUST provar rollback integral (Art. I.10, R.8).
- **NFR-602**: Desempenho: reativação, compartilhamento e encerramento MUST validar os exemplares vinculados sem consulta por linha; abertura de listas MUST permanecer abaixo de 1 s com 10.000 exemplares e 50.000 fotos (meta provisória de R.7).
- **NFR-603**: Funcionamento offline integral, sem conta ou serviço externo (VI.10).
- **NFR-604**: Arquitetura preservada: regra de negócio em domínio/repositório, `core:ui` sem dependência de `core:data`/`app`, ViewModels expondo estado e intenção; nenhuma dependência nova sem ADR (R.4, R.5, II.1–II.6, VII.13).
- **NFR-605**: Migração de banco versionada, determinística, reproduzível e não destrutiva, com teste de ida e, quando aplicável, reversão (I.10, R.8, V.5).
- **NFR-606**: Cobertura de testes conforme a seção **Estratégia de testes**, incluindo domínio, dados, migração, backup/restauração, interface instrumentada, acessibilidade, classes de janela, falha/rollback, idempotência e regressão (V.1–V.3, V.10).
- **NFR-607**: Erros tipados e explícitos, mensagens em pt-BR, logs estruturados com identificador de correlação e sem dados sensíveis (V.6, V.7).
- **NFR-608**: Fonte única de verdade para estado de disponibilidade do anúncio, do exemplar e da negociação; divergência entre telas é defeito (Art. I.12, VII.11).

### Key Entities *(conceptual)*

- **Anúncio**: arte comercial salva; tipo individual ou lote, estado `AVAILABLE`/`RESERVED`/`CLOSED`/`WITHDRAWN`, dados comerciais existentes. Aqui ganha o **registro de encerramento atual**: motivo (`AdClosureReason`), descrição complementar, data/hora do encerramento e vínculo com a negociação; para legado, ausência explícita de motivo/data. Nunca é excluído.
- **AdClosureReason (enum)**: `SOLD` (vendido), `TRADED` (trocado), `GAVE_UP` (desisti de vender), `OTHER` (outro motivo), mais representação explícita de **não informado/legado** (sem inventar valor).
- **Registro de encerramento do anúncio**: registro append-only, um por encerramento, com motivo, descrição, data/hora, vínculo com negociação e identificador do anúncio; preserva encerramentos anteriores após reativação. O planejamento decide se os dados atuais ficam também no próprio anúncio.
- **Exemplar**: unidade física; atributos relevantes `id`, `internalCode`, `variantId`, `condition`, `status` (`OWNED`, `SOLD`, `TRADED`, `ARCHIVED`); não sofre alteração de status por desistência/outro motivo. Nunca é excluído.
- **Negociação**: tentativa existente de venda ou troca (`SALE`/`TRADE`; `OPEN`/`RESERVED`/`CLOSED`/`CANCELLED`), com valor, exemplar recebido, eventos e histórico; continua sendo o único registro financeiro/de conclusão da operação.
- **Item do anúncio**: exemplar e foto que compõem o anúncio (individual: 1; lote: 2+); a composição é preservada como histórico mesmo após o encerramento do lote.
- **Disponibilidade (`duplicate_offer`)**: intenção atual de venda/troca do exemplar (`SALE`, `TRADE`, `BOTH`, `UNAVAILABLE`); não é alterada por desistência do anúncio nem pelo encerramento automático.

### State transitions

#### Anúncio

| Estado atual | Ação | Novo estado | Motivo/registro | Efeito no exemplar |
|---|---|---|---|---|
| `AVAILABLE` / `RESERVED` | Reservar | `RESERVED` | — | nenhum |
| `RESERVED` | Marcar disponível | `AVAILABLE` | — | nenhum |
| `AVAILABLE` / `RESERVED` | Encerrar → Vendido | `CLOSED` | `SOLD`, data/hora, vínculo negociação | exemplar negociado → `SOLD` (via fluxo existente) |
| `AVAILABLE` / `RESERVED` | Encerrar → Trocado | `CLOSED` | `TRADED`, data/hora, vínculo negociação | exemplar negociado → `TRADED` (via fluxo existente) |
| `AVAILABLE` / `RESERVED` | Encerrar → Desisti de vender | `WITHDRAWN` | `GAVE_UP`, data/hora | nenhum (`OWNED`) |
| `AVAILABLE` / `RESERVED` | Encerrar → Outro motivo | `WITHDRAWN` | `OTHER`, descrição, data/hora | nenhum (`OWNED`) |
| `AVAILABLE` / `RESERVED` | Venda/troca concluída pela ficha | `CLOSED` | `SOLD`/`TRADED`, data/hora, vínculo | exemplar → `SOLD`/`TRADED` (negociação existente) |
| `CLOSED` / `WITHDRAWN` | Reativar | `AVAILABLE` | registro anterior preservado | somente se todos os exemplares existirem e estiverem `OWNED` |
| `CLOSED` / `WITHDRAWN` | Reativar com exemplar fora do acervo | inalterado | bloqueio com mensagem | nenhum |
| qualquer | Excluir | não existe | proibido | — |

#### Exemplar

| Estado atual | Operação | Novo estado | Observação |
|---|---|---|---|
| `OWNED` | Venda concluída | `SOLD` | retira do acervo ativo; histórico preservado |
| `OWNED` | Troca concluída | `TRADED` | exemplar recebido, se houver, permanece `OWNED` |
| `OWNED` | Desisti de vender / Outro motivo | `OWNED` | sem alteração |
| `OWNED` | Cancelamento de negociação | `OWNED` | sem alteração |
| `SOLD` / `TRADED` / `ARCHIVED` | Nova negociação ou encerramento de anúncio | inalterado | bloqueado conforme regras existentes |

### Regras de negócio

- **BR-601**: Encerrar anúncio é decisão comercial; somente os motivos **Vendido** e **Trocado** alteram o acervo, e sempre pelo fluxo de negociação existente.
- **BR-602**: **Desisti de vender** e **Outro motivo** nunca retiram exemplar do acervo, nunca geram negociação, evento de conclusão ou financeiro.
- **BR-603**: Um anúncio ativo é `AVAILABLE` ou `RESERVED`; somente anúncios ativos são encerrados automaticamente.
- **BR-604**: Concluir venda/troca encerra todos os anúncios ativos do exemplar negociado na mesma operação atômica; não pode restar anúncio ativo de exemplar fora do acervo.
- **BR-605**: Em lote, a venda/troca de um exemplar encerra o anúncio inteiro, mas só o exemplar negociado muda de estado; os demais permanecem `OWNED` sem novos registros.
- **BR-606**: Reativação exige todos os exemplares vinculados existentes e `OWNED`; qualquer exemplar fora do acervo bloqueia, inclusive em lote.
- **BR-607**: Compartilhamento exige todos os exemplares vinculados existentes e `OWNED` no momento da operação; anúncio `WITHDRAWN` continua bloqueado.
- **BR-608**: Motivo, descrição, data/hora e vínculo de encerramento são registrados para novos encerramentos; registros legados e de ações antigas removidas exibem motivo não informado, sem invenção de dados.
- **BR-609**: Cancelar não altera acervo, anúncio, negociação, financeiro ou eventos de conclusão.
- **BR-610**: Operações idempotentes: a mesma conclusão/encerramento não pode gerar mais de uma negociação, evento, financeiro ou registro de encerramento.
- **BR-611**: Histórico de encerramentos, negociações, eventos e itens do lote é preservado; nunca há exclusão.

### Success Criteria *(mandatory)*

- **SC-601**: Em 100% dos encerramentos por **Vendido** ou **Trocado** (individual ou lote, iniciados pelo anúncio ou pela ficha), o resultado é igual: exatamente 1 negociação concluída, 1 evento de conclusão, 1 movimentação financeira (somente venda), exemplar negociado em `SOLD`/`TRADED` e todos os anúncios ativos vinculados em `CLOSED` com motivo, data/hora e vínculo corretos.
- **SC-602**: Após qualquer conclusão de venda/troca, 0 anúncios ativos vinculados ao exemplar negociado permanecem ativos.
- **SC-603**: Em 100% dos encerramentos por **Desisti de vender** ou **Outro motivo**, o exemplar permanece `OWNED`, o anúncio selecionado fica `WITHDRAWN` e não existe negociação, financeiro ou evento de conclusão novos; os demais anúncios do exemplar não mudam.
- **SC-604**: Em 100% das falhas simuladas no meio da operação, o rollback é integral e nenhum registro fica parcialmente atualizado.
- **SC-605**: Em 100% dos cliques repetidos ou reexecuções, não há duplicidade de negociação, evento, financeiro ou registro de encerramento.
- **SC-606**: Em 100% das tentativas de reativar anúncio com qualquer exemplar fora de `OWNED`, a operação é bloqueada na interface, no domínio e na persistência, com mensagem em pt-BR.
- **SC-607**: Em 100% das tentativas de compartilhar anúncio encerrado (`CLOSED`/`WITHDRAWN`) ou com exemplar fora do acervo, em qualquer ponto de entrada, a operação é bloqueada na revalidação imediata, sem abrir o seletor de compartilhamento.
- **SC-608**: Anúncios legados `CLOSED`/`WITHDRAWN` permanecem consultáveis sem motivo inventado; registros novos exibem motivo, descrição, data e vínculo; a migração não perde dados.
- **SC-609**: Após backup e restauração, 100% dos novos campos, vínculos e itens de lote são preservados; backups antigos restauram como legado sem perda silenciosa; vínculo inválido é removido apenas no próprio registro e o usuário é avisado.
- **SC-610**: Em 100% dos cancelamentos (antes ou depois da confirmação, botão do app, Voltar do dispositivo, recriação de tela), nada é alterado e o retorno de tela é previsível.
- **SC-611**: Em 100% das vendas/trocas de um item de lote, o anúncio inteiro é encerrado e nenhum outro exemplar recebe alteração de estado, negociação ou movimentação financeira.
- **SC-612**: 100% dos novos fluxos passam em TalkBack, foco, contraste, alvos ≥ 48 dp, fonte 200% e classes de janela compacta, média e expandida, sem corte ou sobreposição.
- **SC-613**: 100% da suíte de regressão (SPEC 007, SPEC 038, negociação, gerador, Meus anúncios, compartilhamento, histórico, backup/restauração, ajuda contextual) permanece verde.

### Assumptions

- O fluxo existente de negociação (`closeSale`/`closeTrade`) é a única implementação de venda/troca e será estendido para encerrar anúncios ativos na mesma transação.
- As regras de disponibilidade e negociação da SPEC 007 permanecem válidas; esta spec acrescenta o encerramento automático de anúncios e novos bloqueios.
- O estado `CLOSED`/`WITHDRAWN` continua sendo estado do anúncio, complementado por motivo, descrição, data/hora e vínculo; a independência de FR-002/FR-040 da SPEC 038 é substituída conforme a seção de impactos.
- A migração 6 → 7 e o formato conceitual de registro de encerramento serão confirmados no planejamento técnico; esta spec não antecipa tabelas, colunas, classes ou rotas.
- D-603 (200 caracteres) e D-605 (reúso da rota de negociação) foram resolvidas no planejamento (G3) e estão registradas em `research.md`; Q1 e Q2 foram revisadas em 2026-12-28 pela autorização da Opção B (ações antigas removidas da interface; registros históricos preservados); Q3 a Q5 permanecem decididas em Clarifications.
- Ajuda contextual e manual são atualizados na implementação, não nesta etapa.

**Fora do escopo**: leilões, pagamentos integrados, marketplace, comunicação com compradores, sincronização em nuvem, exclusão definitiva de anúncios ou exemplares, alteração de regras financeiras existentes, renegociação de vendas já concluídas, múltiplos motivos por encerramento e idiomas além do pt-BR.

## Riscos e medidas de mitigação

Os 10 riscos abaixo são requisitos obrigatórios; cada um tem regra, requisito, critério, cenário de teste e comportamento de falha na matriz da seção seguinte.

- **R-601 — Conflito com a SPEC 038 (e impactos na 007)**: a SPEC 038 afirmava independência entre anúncios e acervo (FR-002, FR-040, FR-041, SC-006), o que contradiz o encerramento por motivo e a integração inversa. Mitigação: requisitos conflitantes documentados e revisados formalmente em 2026-12-28 (Opção B, seção **Impactos nas especificações existentes**); autorização registrada em **Procedência desta etapa**. A implementação permanece bloqueada até a aprovação do relatório consolidado e de nova autorização de implementação.
- **R-602 — Transação parcial**: venda/troca concluída com anúncios ainda ativos ou dados pela metade. Mitigação: transação única para negociação, exemplar, eventos, financeiro e anúncios; rollback integral; testes de falha injetada.
- **R-603 — Anúncios de lote**: venda de um item encerrar errado, retirar os demais ou gerar registros extras. Mitigação: encerrar o lote inteiro, alterar só o exemplar negociado, avisar consequências, selecionar item, manter composição histórica e bloquear reativação com qualquer item fora do acervo.
- **R-604 — Duplicidade de registros**: segunda implementação de venda/troca ou duplicação de negociação, evento ou financeiro. Mitigação: reutilizar `closeSale`/`closeTrade` e casos de uso; encerramento pelo anúncio delega ao mesmo fluxo; idempotência contra cliques repetidos e reexecução.
- **R-605 — Reativação indevida**: reativar anúncio de exemplar vendido, trocado, arquivado ou ausente. Mitigação: validar existência e estado de todos os exemplares no domínio e na persistência; bloquear para individual e lote; mensagem em pt-BR.
- **R-606 — Dados antigos**: anúncios `CLOSED`/`WITHDRAWN` sem motivo, data ou vínculo. Mitigação: compatibilidade com legado, estado explícito "motivo não informado", ausência de valores inventados e preservação dos dados na migração.
- **R-607 — Backup e restauração**: perda dos novos campos, vínculos ou histórico após restaurar/exportar. Mitigação: incluir os novos dados no backup, preservar vínculos entre anúncio, exemplar e negociação, testar migração, backup e restauração, inclusive backups antigos, sem perda silenciosa.
- **R-608 — Cancelamento da negociação**: cancelar encerrando anúncio ou alterando exemplar/financeiro. Mitigação: cancelamento não grava nada; cobrir botão do app, Voltar do dispositivo, recriação de tela e nova tentativa.
- **R-609 — Compartilhamento indevido**: divulgar anúncio de exemplar fora do acervo por qualquer ponto de entrada. Mitigação: validação única no domínio/persistência, revalidada imediatamente antes de compartilhar, em Meus anúncios, editor, pré-visualização, gerador, individual e lote; mensagem pt-BR.
- **R-610 — Acessibilidade e ajuda contextual**: novos diálogos inacessíveis ou documentação desatualizada. Mitigação: seguir padrão M3, TalkBack, foco, contraste, alvos ≥ 48 dp, fonte 200%, classes de janela; atualizar ajuda, manual, testes de cobertura da ajuda e documentação.

## Matriz de rastreabilidade

| Risco | Descrição | Regra de negócio | Requisito funcional | Critério de aceitação | Cenário de teste | Comportamento em falha | Specs impactadas |
|---|---|---|---|---|---|---|---|
| **R-601** | Conflito com a independência da SPEC 038/007 | BR-601 | FR-634, FR-640 | SC-613 | Revisão de requisitos + regressão documentada | Revisão documental autorizada em 2026-12-28 (Opção B) e aplicada em 007/038/039; bloquear implementação (T013 em diante) até aprovação do relatório consolidado e autorização de implementação; não alterar 007/038 sem autorização | 007, 038, 039 |
| **R-602** | Transação parcial | BR-604 | FR-630 | SC-604 | Falha injetada no meio da conclusão (repositório/DB) | Rollback integral, mensagem pt-BR, tentar de novo; nenhum anúncio ativo residual | 007, 038, 039 |
| **R-603** | Anúncios de lote | BR-605 | FR-613, FR-614, FR-615, FR-616 | SC-611 | Venda/troca de um item de lote; reativação e compartilhamento do lote | Cancelar conclusão sem alterar lote; bloquear reativação/compartilhamento se item fora do acervo | 007, 038, 039 |
| **R-604** | Duplicidade de registros | BR-610 | FR-609, FR-631, FR-632, FR-633, FR-634 | SC-605, SC-601 | Cliques repetidos, dupla confirmação, reexecução, conclusão pelas duas origens | Rejeitar/no-op idempotente; 1 negociação, 1 evento, 1 financeiro mantido | 007, 038, 039 |
| **R-605** | Reativação indevida | BR-606 | FR-617, FR-618, FR-619 | SC-606 | Reativar anúncio individual/lote com exemplar `SOLD`, `TRADED`, `ARCHIVED` ou ausente | Bloquear em domínio e persistência, mensagem pt-BR, estado inalterado | 007, 038, 039 |
| **R-606** | Dados antigos | BR-608 | FR-624, FR-625, FR-626, FR-627 | SC-608 | Abrir anúncio legado `CLOSED`/`WITHDRAWN` após migração | Exibir "motivo não informado" sem inventar dados; preservar registros | 038, 039 |
| **R-607** | Backup e restauração | BR-611 | FR-628 | SC-609 | Backup/restauração novo e restauração de backup antigo; vínculo ausente | Restaurar anúncio e encerramento, remover somente vínculo inválido e avisar; backups antigos restauram como legado, sem perda silenciosa | 017, 034, 038, 039 |
| **R-608** | Cancelamento da negociação | BR-609 | FR-607, FR-636 | SC-610 | Cancelar no preenchimento, confirmação, Voltar e recriação de tela | Nada gravado; anúncio, exemplar, negociação e financeiro inalterados; retorno previsível | 007, 038, 039 |
| **R-609** | Compartilhamento indevido | BR-607 | FR-620, FR-621, FR-622, FR-623 | SC-607 | Compartilhar anúncio de exemplar fora do acervo em todos os pontos de entrada | Revalidação bloqueia imediatamente; não abrir seletor; mensagem pt-BR | 038, 039 |
| **R-610** | Acessibilidade e ajuda contextual | BR-601–BR-611 | FR-635, FR-636, FR-637, FR-638, FR-639 | SC-612, SC-613 | TalkBack, foco, contraste, fonte 200%, classes de janela; cobertura da ajuda | Corrigir antes da entrega; teste de ajuda falha se texto não cobrir os motivos/flows | 002, 038, 039 |

Nenhum risco fica sem regra, requisito, critério de aceitação, cenário de teste, comportamento de falha e spec impactada.

## Impactos nas especificações existentes

> **Revisão aplicada em 2026-12-28 (Opção B, autorizada).** As tabelas abaixo registram as revisões acordadas; o estado final está nas SPECs 007 e 038. A autorização cobre apenas documentação: implementação, banco, migração, commit, push e merge seguem bloqueados até aprovação do relatório consolidado.

### SPEC 007 — Negociar qualquer exemplar

**Impacto**: complementar a conclusão de venda/troca com o encerramento automático de anúncios na mesma transação; cancelamento continua sem efeitos colaterais.

| Requisito atual | Situação | Alteração proposta |
|---|---|---|
| **FR-516** (concluir venda: valor, `SOLD`, retirada do acervo, histórico) | Complementar | Acrescentar: encerrar todos os anúncios ativos vinculados ao exemplar com motivo `SOLD`, data/hora e vínculo com a negociação, na mesma transação; preservar histórico e composição de lote |
| **FR-517** (concluir troca: `TRADED`, recebido válido, evento) | Complementar | Acrescentar: encerrar todos os anúncios ativos vinculados com motivo `TRADED`, data/hora e vínculo; exemplar recebido permanece sem alteração de status |
| **FR-518** (cancelar negociação não altera exemplar nem disponibilidade) | Complementar | Acrescentar: também não encerra anúncio, não registra venda/troca concluída nem gera financeiro/evento de conclusão |
| **FR-519** (histórico não é apagado) | Preservado | Incluir também histórico de encerramento dos anúncios |
| **FR-527** (regressão de fluxos existentes) | Preservado | Manter; ampliar regressão para anúncios e fechamento vinculado |
| **BR-508** (`SOLD`/`TRADED`, cancelamento) | Complementar | Registrar que venda/troca concluída também encerra anúncios ativos do exemplar |
| **NFR-501** (nenhuma migração necessária para a 007) | Contexto histórico | Permanece válido para a entrega da 007; a migração 6 → 7 pertence à SPEC 039 e exige revisão da política quando aprovada |
| Todo o alcance de `NegotiationRepositoryTest`, `ExemplarNegotiationFlowTest`, `ExemplarNegotiationLifecycleTest`, `ExemplarStateConsistencyTest` | Ampliar | Novos cenários de encerramento automático, atomicidade, idempotência e cancelamento |
| Fluxos de navegação (conclusão permanece na tela de negociação) | Preservado/complementado | Conclusão atualiza anúncios sem rota nova; encerramento pelo anúncio reutiliza o fluxo de negociação |

### SPEC 038 — Gerador de Anúncios Visuais

**Impacto**: a SPEC 038 precisa deixar de afirmar independência absoluta entre anúncio e acervo para os motivos que alteram o acervo, mantendo a independência nas ações de arte (gerar, editar, salvar, reservar, desistir, outro motivo, reativar quando permitido).

| Requisito atual | Conflito | Alteração proposta |
|---|---|---|
| **FR-002**: gerar, editar, salvar, compartilhar ou mudar o estado do anúncio nunca cria/altera/apaga exemplar, oferta, negociação ou outro dado do acervo | **Conflito** com encerramento por Vendido/Trocado e com integração inversa (negociação concluída altera anúncios) | Reescrever: gerar, editar, salvar, compartilhar, reservar, marcar disponível, desistir, outro motivo e reativar não alteram o acervo; encerrar por Vendido/Trocado delega ao fluxo de negociação existente e a conclusão de negociação encerra anúncios ativos, conforme SPEC 039 |
| **FR-039**: Meus anúncios permite retirar de circulação | Parcial | Substituir "retirar de circulação" por **Encerrar anúncio** com os quatro motivos e **Cancelar** (FR-601/602 da 039); manter visualizar, compartilhar, editar e gerar nova arte; remover as ações antigas **Negociação concluída** e **Retirar** da interface |
| **FR-040**: estado do anúncio é independente da situação física/cadastro do exemplar e da negociação existente | **Conflito** | Reescrever: o anúncio tem estado próprio (`AVAILABLE`/`RESERVED`/`CLOSED`/`WITHDRAWN`), mas `CLOSED`/`WITHDRAWN` por motivo registram motivo, data/hora e vínculo, e a elegibilidade e a reativação dependem do estado dos exemplares conforme SPEC 039 |
| **FR-041**: marcar Negociação concluída exige confirmação informando que o acervo não muda | **Conflito** | Substituir a ação direta por **Encerrar anúncio**: Vendido/Trocado exigem o fluxo de negociação existente e confirmação com consequências no acervo; Desisti/Outro informam que o acervo não muda; a ação antiga é removida da interface |
| **FR-042**: anúncio Retirado não pode ser compartilhado; oferece Reativar | Complementar | Manter o bloqueio de `WITHDRAWN`; acrescentar bloqueio de compartilhamento por exemplar fora do acervo em todos os pontos de entrada e condicionar Reativar a todos os exemplares `OWNED` |
| **FR-043**: exemplar com anúncio não pode ser apagado; vender/trocar não apaga o anúncio | Preservado/complementar | Manter; acrescentar que vender/trocar encerra automaticamente os anúncios ativos vinculados e preserva histórico/composição |
| **FR-045**: Duplicados gera anúncio de exemplares disponíveis | Preservado | Manter; a geração continua exigindo exemplar `OWNED` e oferta disponível; anúncios encerrados não participam de nova geração |
| **SC-006**: depois de gerar, editar, compartilhar, retirar ou concluir um anúncio, contagem e estado de exemplares, fotos, ofertas e negociações permanecem iguais | **Conflito** | Reescrever: o critério vale para gerar, editar, compartilhar, reservar, desistir e outro motivo; concluir por Vendido/Trocado e concluir venda/troca pela ficha alteram exemplar, negociação e anúncios conforme SPEC 039 |
| **Clarifications** ("a arte gerada não altera o exemplar" e "anúncio retirado não é excluído") | Parcial | Manter para arte/edição; acrescentar que a ação de encerramento com motivo Vendido/Trocado é a exceção e delega ao fluxo de negociação |
| **Cenários US5/2 e US5/3** (mudar estado só altera anúncio; Negociação concluída avisa que acervo não muda) | **Conflito** | Revisar para refletir os quatro motivos, a remoção das ações antigas e a integração inversa |
| **Assumptions** (estado do anúncio independente do acervo) | **Conflito** | Atualizar para remeter à SPEC 039 |
| Testes `AdsListViewModelTest`, `AdEditorViewModelTest`, `AdEditorNavigationTest` | Ampliar | Novos cenários de encerramento por motivo, validação de reativação/compartilhamento e regressão |

## Estratégia de testes

### Camadas e cenários obrigatórios

| Camada | Cenários | Alvos previstos (existentes a ampliar + novos) |
|---|---|---|
| Domínio (unitário) | Regras de motivo/estado; `Desisti`/`Outro` não alteram acervo; validação de descrição; bloqueio de reativação por qualquer exemplar não `OWNED`; elegibilidade de compartilhamento; regras de lote; transições de estado; idempotência das regras | `AdvertisementRulesTest` (ampliar) + novo teste de regras de encerramento |
| Dados/repositório | Venda/troca pelo anúncio e pela ficha; encerramento de todos os anúncios ativos; anúncio já fechado não é reescrito; rollback em falha injetada; cliques repetidos/reexecução; validação de reativação e compartilhamento na persistência; vínculo com negociação; histórico append-only; composição de lote | `NegotiationRepositoryTest`, `AdvertisementRepositoryImplTest` (ampliar) |
| Migração | 6 → 7 (se confirmada): dados preservados, novos campos nulos/legado, nenhum motivo inventado, ida (e reversão quando aplicável) | `MigrationTest` (ampliar) |
| Backup/restauração | Novos campos e vínculos preservados; backup antigo restaurado como legado; inconsistência de vínculo informada; sem perda silenciosa | Testes de backup existentes (ampliar) |
| ViewModel | Ação Encerrar anúncio, motivos, confirmação, cancelamento, erros, bloqueios de reativação/compartilhamento, lote, recriação de estado | `AdsListViewModelTest`, `AdEditorViewModelTest`, teste de negociação (ampliar) |
| Interface instrumentada | Fluxo completo pelos quatro motivos; aviso e seleção de lote; cancelar/Voltar/recriação; TalkBack e rótulos semânticos; foco e contraste; fonte 200%; classes compacta/média/expandida e paisagem; regressão visual e de navegação | `AdEditorNavigationTest`, `ExemplarNegotiationFlowTest`, `ExemplarNegotiationLifecycleTest`, `ExemplarStateConsistencyTest`, novo teste de fluxo de encerramento de anúncios (ampliar) |
| Ajuda/documentação | Novo texto de ajuda cobre os quatro motivos, consequências, bloqueios de reativação/compartilhamento e lote | `HelpContextualCoverageTest` (ampliar) |
| Regressão | SPEC 007, SPEC 038, fluxo de negociação, gerador, Meus anúncios, compartilhamento individual e de lote, histórico, financeiro, backup/restauração | Suíte completa existente (executar ao final) |

### Cenários por requisito (rastreamento mínimo)

- **Venda**: pelo anúncio individual; pelo anúncio de lote com seleção; pela ficha do exemplar; valor válido/inválido; sem duplicidade; destinos iguais pelas duas origens.
- **Troca**: pelo anúncio; pela ficha; com e sem exemplar recebido; recebido inválido; encerramento dos vinculados; sem financeiro.
- **Encerramento sem negociação**: Desisti; Outro com e sem descrição; preservação de exemplar e demais anúncios; reativação permitida.
- **Cancelamento**: antes/depois da confirmação; durante preenchimento; botão do app; botão Voltar; recriação de tela; nova tentativa.
- **Lote**: venda e troca de um item; encerramento integral; demais exemplares intactos; composição preservada; bloqueio de reativação e compartilhamento.
- **Integridade**: rollback; idempotência; cliques repetidos; falha de persistência; consistência entre acervo, anúncios, negociações e financeiro.
- **Banco/legado**: migração 6 → 7; anúncios antigos; backup; restauração; histórico preservado.
- **Interface**: acessibilidade, TalkBack, navegação, responsividade, mensagens, ajuda contextual, regressão visual.

### Evidência de conclusão (portão G6)

Cada cenário MUST ter teste automatizado ou evidência registrada; falhas MUST NOT ser ignoradas ou afrouxadas (V.1–V.4); a suíte de regressão MUST estar verde antes de declarar a feature concluída.

## Decisões de negócio resolvidas no planejamento

| ID | Decisão | Valor adotado | Onde |
|---|---|---|---|
| **D-603** | Limite da descrição de **Outro motivo** | 200 caracteres, obrigatória (complementar opcional até 200) | `research.md` R-039-11, `data-model.md` |
| **D-605** | Apresentação do encerramento pelo anúncio | Reutilizar a rota/tela de negociação existente com argumentos opcionais e diálogos compartilhados | `research.md` R-039-04/10/11, `contracts/ui-contract.md` |

## Procedência desta etapa

- **Autorização documental (2026-12-28, Opção B)**: o responsável autorizou as revisões documentais das SPECs 007, 038 e 039 com os ajustes: (1) regra centralizada no domínio, não na interface, com encerramento acessível pela tela do anúncio e pelo fluxo de negociação da miniatura; (2) na tela do anúncio, **Encerrar anúncio** oferece Vendido, Trocado, Desisti/Outro motivo ou Cancelar; (3) na tela da miniatura, o fluxo de negociação existente é preservado e a venda/troca concluída encerra automaticamente os anúncios ativos; (4) os dois caminhos usam a mesma regra, sem processamento duplicado; (5) desistência ou outro motivo afeta somente o anúncio e preserva o exemplar no acervo; (6) dados e registros antigos preservados, sem ações redundantes na interface; (7) requisitos, regras, cenários e matrizes de rastreabilidade atualizados. A autorização é exclusiva para revisão das especificações: não inclui implementação, banco de dados, migração, commit, push ou merge.
- Revisões aplicadas em 2026-12-28 nas SPECs 007 e 038 e nos artefatos de suporte da 039 (`plan.md`, `research.md`, `contracts/`, `quickstart.md`, `tasks.md`).
- Esclarecimentos aplicados em 2026-12-28: Q1 e Q2 revisadas pela Opção B (ações antigas removidas da interface; registros históricos preservados como motivo não informado), Q3 (reaproveitar negociação ativa), Q4 (bloquear compartilhamento de anúncio encerrado) e Q5 (backup com vínculo inválido). D-603 (200 caracteres) e D-605 (reúso da rota de negociação) foram resolvidas no planejamento (G3).
- Nenhum código foi implementado; nenhum banco, migração, commit, push ou merge foi alterado.
- Entregável desta etapa: `specs/039-integracoes-anuncios-negociacoes/spec.md` e revisões documentais em `specs/007-negociar-qualquer-exemplar/spec.md` e `specs/038-gerador-anuncios-visuais/spec.md`.
- Próximo passo: aprovação do relatório consolidado pelo responsável; depois, autorização de implementação e execução de G6 (T013 em diante).
- **Aprovação do relatório consolidado (2026-12-28)**: o responsável aprovou o relatório consolidado e encerrou a etapa de revisão documental da Opção B, com as revisões das SPECs 007, 038 e 039 aprovadas conforme os sete ajustes autorizados.

## Condições aprovadas para as próximas etapas

1. A pasta `specs/039-integracoes-anuncios-negociacoes/` deverá ser incluída no controle de versão em momento oportuno, somente mediante autorização.
2. A migração 6 → 7 deverá ter procedimento, compatibilidade, preservação dos dados históricos e recuperação documentados e, depois, validados (T008–T011 e quickstart seção 8).
3. A implementação deverá comprovar a atomicidade da negociação e do encerramento dos anúncios vinculados nos dois fluxos de entrada (tela do anúncio e fluxo de negociação da tela da miniatura/ficha), coberto por T015, T029 e T014.

Esta aprovação encerra exclusivamente a etapa documental. A implementação (T013 em diante), alterações no banco de dados, migrações, testes de implementação, commits, pushes e merges continuam bloqueados até autorização expressa do responsável.

