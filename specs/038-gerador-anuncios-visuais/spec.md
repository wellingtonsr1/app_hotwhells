# Feature Specification: Gerador de anúncios visuais

**Feature Branch**: `038-gerador-anuncios-visuais`

**Created**: 2026-12-26

**Status**: REVISADA (2026-12-31) — regras de troca pura (FR-008/009/011/013/014/021) e banco v9; auditoria AFTC vigente em [docs/testes/auditorias/038-gerador-anuncios-visuais/](../../docs/testes/auditorias/038-gerador-anuncios-visuais/) (substitui a auditoria v5 de 2026-12-27, mantida como histórico em [auditoria-gerador-anuncios-2026-12-27-v5.md](../../docs/auditoria-gerador-anuncios-2026-12-27-v5.md); encerramento anterior em [encerramento-spec-038.md](../../docs/encerramento-spec-038.md)).

**Input**: User description: "Gerador de Anúncios Visuais: criar artes promocionais de miniaturas disponíveis para venda ou troca, com fotografias e dados já cadastrados, prontas para compartilhar por WhatsApp, Instagram e outros aplicativos. Inclui anúncio individual e de lote, informações comerciais, preferências, modelos visuais, formatos vertical e quadrado, pré-visualização, compartilhamento, área Meus anúncios e integração com Duplicados."

> **Numeração**: a spec foi pedida como 027, mas `specs/027-colecao-composicao-ux` já existe (a 037 é a última concluída). Esta feature recebe o número **038** e a branch `038-gerador-anuncios-visuais` (Art. VII.13; numeração sequencial de `.specify/init-options.json`).

> **Revisão documental 2026-12-28 (SPEC 039, autorizada na Opção B)**: a independência absoluta entre anúncio e acervo foi ajustada. **Desisti de vender** e **Outro motivo** encerram somente o anúncio; **Vendido** e **Trocado** delegam ao fluxo de negociação existente e a conclusão de venda/troca encerra automaticamente os anúncios ativos vinculados. As ações antigas **Negociação concluída** e **Retirar** foram removidas da interface; dados e registros antigos permanecem preservados como «Motivo não informado». Nenhum código foi alterado por esta revisão.

## Clarifications

### Sessão 2026-12-26

- Q: De onde vem a disponibilidade "à venda" / "para troca"? → A: da oferta já existente por exemplar (`duplicate_offer.availability`: `SALE`, `TRADE`, `BOTH`), que vale para qualquer exemplar possuído, único ou duplicado. Nenhuma marcação nova é criada.
- Q: A arte gerada altera o exemplar? → A: não para gerar, editar, salvar, compartilhar, reservar, marcar disponível, desistir, encerrar por Outro motivo ou reativar; encerrar por Vendido/Trocado delega ao fluxo de negociação existente e a conclusão de venda/troca encerra automaticamente os anúncios ativos, conforme SPEC 039 (revisão de 2026-12-28, Opção B).
- Q: Onde moram os anúncios e as preferências? → A: anúncios em tabelas locais novas; preferências comerciais no armazenamento de ajustes já existente (`app_setting`), sem tabela nova.
- Q: Os modelos visuais reproduzem marcas? → A: não; são inspirados apenas em cores, composição e tipografia, sem logotipos ou ativos de terceiros.
- Q: As imagens de referência estão no repositório? → A: não foram anexadas nesta sessão; os modelos seguem a descrição textual do pedido (seção 7) e serão ajustados quando as referências forem fornecidas.
- Q: Quando o anúncio é gravado em Meus anúncios? → A: automaticamente ao tocar em **Salvar** ou **Compartilhar** a arte; não há botão separado «Salvar anúncio» e rascunhos abandonados não entram na lista.
- Q: O local de retirada é obrigatório? → A: o bloco de retirada é opcional, com seletor **Exibir retirada**; quando ligado, cidade e UF são obrigatórias e bairro, referência e frase seguem as regras da spec.
- Q: No lote, a condição Fixo/Negociável é por anúncio ou por item? → A: uma condição para o anúncio inteiro; os preços por item e do conjunto continuam independentes.
- Q: O preço pode ficar vazio («A combinar»)? → A: depende da disponibilidade. Venda e venda/troca (`BOTH`) exigem preço maior que zero; troca pura (`TRADE`) fica sem preço; na arte, o bloco de destaque mostra «Disponível para troca» no lugar do preço. No lote, venda/venda-troca seguem a regra de ao menos um preço informado (por unidade ou do conjunto); lote só de troca fica sem preço.
- Q: Anúncio retirado pode ser excluído de vez? → A: não há exclusão definitiva; o anúncio vai para o estado **Retirado** e pode ser reativado.

### Sessão 2026-12-28 (revisão autorizada — SPEC 039, Opção B)

- Q: O anúncio pode alterar o acervo? → A: somente os motivos **Vendido** e **Trocado** delegam ao fluxo de negociação existente e alteram o exemplar; **Desisti de vender** e **Outro motivo** encerram somente o anúncio, preservando o exemplar no acervo. A conclusão de venda/troca iniciada pela tela da miniatura, pela ficha do exemplar, por Duplicados ou pelo anúncio encerra automaticamente todos os anúncios ativos vinculados.
- Q: Quais ações a interface de Meus anúncios oferece? → A: **Reservar**, **Marcar disponível**, **Reativar** e **Encerrar anúncio** (Vendido, Trocado, Desisti de vender, Outro motivo ou Cancelar). As ações antigas **Negociação concluída** e **Retirar** são removidas da interface por serem redundantes; dados e registros antigos permanecem preservados como «Motivo não informado».
- Q: Onde a regra de encerramento fica centralizada? → A: no domínio e no repositório, não na interface; a tela do anúncio e o fluxo de negociação iniciado pela tela da miniatura usam a mesma regra e o mesmo hook transacional, sem processamento duplicado.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Gerar anúncio individual (Priority: P1)

O colecionador está no detalhe de um exemplar marcado como disponível para venda, troca ou ambos. Toca em **Gerar anúncio**, escolhe a foto, complementa preço, pagamento, retirada, contato e texto, escolhe o modelo visual e o formato, confere a pré-visualização e compartilha ou salva a imagem.

**Why this priority**: é o valor central: substituir a foto solta e a captura de tela por uma arte pronta para vender ou trocar.

**Independent Test**: abrir um exemplar disponível com foto, tocar em **Gerar anúncio**, preencher os campos mínimos, gerar a pré-visualização, salvar e compartilhar; conferir que a imagem contém apenas os dados informados.

**Acceptance Scenarios**:

1. **Given** um exemplar possuído, disponível para venda, com foto, **When** o colecionador abre o detalhe, **Then** aparece a ação **Gerar anúncio**.
2. **Given** o exemplar não está disponível ou nunca recebeu oferta, **When** abre o detalhe, **Then** **Gerar anúncio** não é oferecido e o app explica que é preciso marcar a disponibilidade primeiro.
3. **Given** o formulário preenchido com dados válidos, **When** confirma, **Then** a pré-visualização mostra a arte com modelo, fabricante, escala, foto, preço, pagamento, retirada, contato (se exibido) e texto promocional.
4. **Given** a pré-visualização, **When** toca em **Salvar**, **Then** a imagem é gravada no dispositivo e o app informa o sucesso.
5. **Given** a pré-visualização, **When** toca em **Compartilhar**, **Then** o seletor do Android abre com a imagem gerada.

---

### User Story 2 - Conferir e editar antes de gerar (Priority: P1)

Antes da imagem definitiva, o colecionador vê a arte e altera modelo visual, foto, preço, texto, pagamento, retirada e contato; a pré-visualização reflete cada alteração.

**Why this priority**: evita publicar dado errado, expor dado privado ou cortar texto.

**Independent Test**: alterar cada campo na pré-visualização e conferir que a arte muda; gerar e conferir que o arquivo final é igual à pré-visualização.

**Acceptance Scenarios**:

1. **Given** a pré-visualização aberta, **When** o colecionador troca o modelo visual, **Then** a arte é redesenhada no novo modelo.
2. **Given** a pré-visualização aberta, **When** altera preço, texto, pagamento, retirada ou contato, **Then** a arte mostra o novo valor e nenhum texto fica cortado ou sobreposto.
3. **Given** uma alteração inválida (preço vazio, zero ou acima do limite; nenhuma forma de pagamento; "Outra forma" sem descrição), **When** tenta gerar, **Then** o app mostra a causa em pt-BR e não gera a imagem.

---

### User Story 3 - Gerar anúncio de lote (Priority: P2)

O colecionador seleciona vários exemplares disponíveis e gera uma arte conjunta com as miniaturas, quantidade, preço por unidade e/ou preço do conjunto e texto próprio do lote.

**Why this priority**: vender ou trocar vários itens de uma vez é um caso frequente; depende do fluxo individual já existente.

**Independent Test**: selecionar dois exemplares disponíveis com preços diferentes, gerar o lote, conferir que cada preço aparece no lugar certo, a quantidade e a composição de fotos.

**Acceptance Scenarios**:

1. **Given** o colecionador está em **Meus anúncios** ou em **Duplicados**, **When** escolhe **Novo anúncio de lote**, **Then** o app lista somente exemplares possuídos disponíveis para venda, troca ou ambos.
2. **Given** dois ou mais exemplares selecionados, **When** informa preços diferentes por unidade e um preço de conjunto, **Then** a arte mostra cada preço unitário e o preço do conjunto, sem repetir um preço nos outros itens.
3. **Given** a seleção de lote, **When** um exemplar selecionado deixa de estar disponível antes da geração, **Then** o app avisa, remove o exemplar da seleção e pede confirmação do lote atualizado.
4. **Given** um lote com mais exemplares do que cabem em fotos legíveis, **When** gera a arte, **Then** a arte mostra as fotos que cabem e informa o total de exemplares do lote.

---

### User Story 4 - Preferências comerciais (Priority: P2)

O colecionador salva formas de pagamento, condição de pagamento, cidade, estado, bairro, texto promocional padrão e contato opcional. Novos anúncios já vêm preenchidos; mudar um anúncio não altera as preferências.

**Why this priority**: reduz o preenchimento repetido em cada anúncio.

**Independent Test**: salvar preferências, abrir um novo anúncio e conferir os campos preenchidos; alterar um campo no anúncio e conferir que a preferência salva continua igual.

**Acceptance Scenarios**:

1. **Given** preferências salvas, **When** abre um novo anúncio individual, **Then** os campos salvos aparecem preenchidos.
2. **Given** um anúncio em edição com dados diferentes da preferência, **When** salva o anúncio, **Then** as preferências permanecem inalteradas.
3. **Given** preferências salvas, **When** o colecionador as limpa, **Then** novos anúncios abrem sem valores preenchidos.
4. **Given** o contato nas preferências, **When** o colecionador não liga "Exibir contato" no anúncio, **Then** o contato salvo não entra na arte.

---

### User Story 5 - Meus anúncios (Priority: P3)

O colecionador consulta os anúncios gerados, visualiza a arte, compartilha de novo, edita dados comerciais, gera nova arte e encerra um anúncio escolhendo o motivo; controla o estado de cada anúncio. **Desisti de vender** e **Outro motivo** não mexem no acervo; **Vendido** e **Trocado** usam o fluxo de negociação existente e atualizam o exemplar e os anúncios conforme a SPEC 039.

**Why this priority**: organiza o uso repetido. O anúncio pode ser gerado e compartilhado sem esta área, mas ela fecha o ciclo.

**Independent Test**: gerar um anúncio, abrir **Meus anúncios**, encerrar por **Desisti de vender** conferindo que o exemplar e a oferta não mudaram, reativar e compartilhar de novo; encerrar outro por **Vendido**/**Trocado** e conferir que o exemplar saiu do acervo e os anúncios ativos foram encerrados.

**Acceptance Scenarios**:

1. **Given** um anúncio salvo, **When** abre **Meus anúncios**, **Then** vê o anúncio com identificação, preço, estado e data.
2. **Given** um anúncio na lista, **When** altera o estado para Reservado ou Marcar disponível, **Then** só o estado do anúncio muda; exemplar, oferta e negociação do acervo ficam iguais.
3. **Given** um anúncio ativo, **When** toca em **Encerrar anúncio**, **Then** o app oferece **Vendido**, **Trocado**, **Desisti de vender**, **Outro motivo** e **Cancelar**: Desisti/Outro encerram só o anúncio, preservando exemplar e oferta; Vendido/Trocado reutilizam o fluxo de negociação existente e a conclusão encerra todos os anúncios ativos vinculados, alterando o exemplar conforme a SPEC 039.
4. **Given** um anúncio Retirado, **When** tenta compartilhar ou abre o editor, **Then** o app explica que ele está retirado e não compartilha; a lista **Meus anúncios** oferece **Reativar**, que reativa o anúncio para compartilhar de novo quando todos os exemplares estão `OWNED`.
5. **Given** um anúncio existente, **When** edita os dados comerciais e gera nova arte, **Then** os dados salvos são atualizados sem alterar o exemplar.
6. **Given** um exemplar com anúncios ativos, **When** a venda ou troca é concluída pela ficha, por Duplicados ou pelo fluxo de negociação iniciado na tela da miniatura, **Then** todos os anúncios ativos vinculados são encerrados automaticamente com motivo, data/hora e vínculo, e anúncios já encerrados não são reescritos.

---

### User Story 6 - Exemplar sem fotografia (Priority: P3)

O exemplar disponível não tem foto. Ao gerar o anúncio, o colecionador é avisado, pode continuar com um espaço reservado para a foto ou cancelar.

**Why this priority**: impede bloqueio do fluxo sem esconder a limitação.

**Independent Test**: gerar anúncio de exemplar sem foto e conferir o aviso e a arte com espaço reservado.

**Acceptance Scenarios**:

1. **Given** um exemplar sem foto, **When** inicia o anúncio, **Then** o app avisa que a arte sairá sem foto e permite continuar ou cancelar.
2. **Given** um exemplar sem foto e o colecionador confirma, **When** gera a arte, **Then** a arte mostra um espaço reservado legível e os demais dados.

---

### Edge Cases

- Exemplar sem foto; foto escolhida apagada depois da criação do anúncio.
- Exemplar deixa de estar disponível ou é vendido, trocado ou arquivado depois da criação do anúncio: o anúncio salvo continua consultável; a arte é gerada com os dados atuais do exemplar e avisos quando houver dado ausente.
- Preço vazio, zero, negativo, não numérico ou acima de R$ 1.000.000,00; preço do conjunto e por unidade ao mesmo tempo; nenhum preço no lote.
- Nenhuma forma de pagamento selecionada; "Outra forma" sem descrição; "Outra condição" sem descrição.
- Contato ligado sem texto; texto promocional no limite de 80 caracteres; texto com emojis ou caracteres fora do latim.
- Lote com 1 exemplar (não permitido: mínimo 2) ou com muitos exemplares (mais que as fotos que cabem).
- Rotação, troca de tema ou processo encerrado no meio do formulário: nenhum dado digitado é perdido.
- Falha de gravação (sem espaço, erro de I/O) ou falha de geração: mensagem clara, nada é compartilhado, é possível tentar de novo.
- Permissão de armazenamento negada em Android 8–9 ao salvar na galeria: o compartilhamento continua funcionando pelo seletor.
- Anúncio Retirado compartilhado por engano: exige reativar antes.
- Tentativa de apagar exemplar que tem anúncio: bloqueada com explicação, para não deixar anúncio sem referência.

### Comportamento por classe de janela

- **Compacta (< 600 dp)**: fluxo em etapas, uma coluna, ações principais fixas na parte inferior; pré-visualização em largura total; fonte do sistema até 200% sem corte.
- **Média (600–839 dp)**: formulário com largura de leitura limitada; pré-visualização ao lado ou logo abaixo, sem esticar campos pela tela; lista de anúncios em grade de 2 colunas.
- **Expandida (≥ 840 dp)**: edição em dois painéis (formulário e pré-visualização lado a lado); lista de anúncios em grade; folhas modais viram painéis quando fizer sentido.
- **Paisagem em celular**: rolagem vertical única, ações alcançáveis, sem rolagem horizontal; nenhum elemento sob insets ou dobra.
- **Tema claro e escuro**: interface segue o tema do app; a imagem gerada tem cores fixas do modelo visual (não segue o tema).

## Requirements *(mandatory)*

### Functional Requirements

#### Acesso e independência do acervo

- **FR-001**: O detalhe do exemplar MUST oferecer a ação **Gerar anúncio** somente quando o exemplar estiver `OWNED` e a oferta atual do exemplar for `SALE`, `TRADE` ou `BOTH`. Exemplar sem oferta ou `UNAVAILABLE` MUST NOT oferecer a ação e MUST explicar como marcar a disponibilidade (a oferta existente em Duplicados/Detalhe).
- **FR-002**: Gerar, editar, salvar, compartilhar, reservar, marcar disponível, desistir, encerrar por **Outro motivo** ou reativar um anúncio MUST NOT criar, alterar ou apagar exemplar, oferta, negociação, foto ou qualquer outro dado do acervo. Encerrar por **Vendido** ou **Trocado** MUST delegar ao fluxo de negociação existente (SPEC 007), que altera o exemplar e encerra os anúncios ativos vinculados; a conclusão de venda/troca de negociação iniciada pela tela da miniatura, pela ficha do exemplar, por Duplicados ou pelo anúncio MUST encerrar automaticamente todos os anúncios ativos vinculados (SPEC 039).
- **FR-003**: MUST existir a área **Meus anúncios**, com atalho no Catálogo (ao lado de Duplicados), que lista os anúncios salvos e oferece **Novo anúncio individual** e **Novo anúncio de lote**.
- **FR-004**: O anúncio de lote MUST aceitar somente exemplares `OWNED` com oferta `SALE`, `TRADE` ou `BOTH`, com seleção individual e mínimo de 2 exemplares; cada exemplar selecionado é identificado na seleção e a disponibilidade MUST ser reconferida na geração. Exemplares que deixaram de estar disponíveis MUST ser informados; só MUST continuar o lote sem eles após confirmação explícita, preservando os demais itens. Exemplar individual indisponível, ou lote com menos de 2 exemplares disponíveis, MUST impedir a geração, com aviso e retorno à seleção, sem salvar anúncio.

#### Dados recuperados do exemplar

- **FR-005**: O anúncio MUST recuperar automaticamente do cadastro: fotografia, nome do modelo, fabricante e escala. A série MUST NOT ser recuperada nem exibida na arte, no formulário ou no arquivo.
- **FR-006**: O colecionador MUST poder escolher qual foto do próprio exemplar entra na arte (padrão: foto principal, na ordem da galeria). É proibido usar foto de outro exemplar.
- **FR-007**: Exemplar sem foto MUST gerar aviso antes da arte, permitir continuar com espaço reservado legível ou cancelar; a falta de foto MUST NOT usar imagem de outro exemplar.

#### Preço e condição comercial

- **FR-008**: O anúncio individual MUST exigir preço informado pelo usuário quando o exemplar estiver disponível para venda (`SALE`) ou venda e troca (`BOTH`), maior que zero e até R$ 1.000.000,00, válido em centavos e exibido em formato monetário brasileiro (ex.: R$ 1.234,56). Anúncio de exemplar disponível só para troca (`TRADE`) MUST dispensar o preço e MUST NOT exibir preço na arte.
- **FR-009**: Quando o anúncio exigir preço, o colecionador MUST escolher a condição do preço: **Preço fixo** ou **Preço negociável**, sem valor padrão presumido. Em anúncio só de troca (todos os itens `TRADE`), a condição do preço MUST ser não aplicável (nula no banco) e os controles MUST NOT aparecer. No lote, a condição vale para o anúncio inteiro; os preços por item e do conjunto continuam independentes entre si.
- **FR-010**: O sistema MUST NOT usar preço de aquisição nem valor estimado como preço do anúncio, e MUST NOT exibi-los na arte.
- **FR-011**: No anúncio de lote com venda ou venda/troca, cada item de venda/venda-troca MUST ter preço por unidade opcional e informado separadamente; item só de troca (`TRADE`) MUST NOT ter preço; o lote MUST ter preço do conjunto opcional; pelo menos um preço (por unidade de item de venda/venda-troca ou do conjunto) MUST ser informado. Lote só de troca (`TRADE` em todos os itens) MUST dispensar preço e condição do preço e MUST NOT exibir preço na arte. O sistema MUST NOT copiar o preço de um item para outro nem criar preço para item de troca.
- **FR-012**: O lote MUST permitir indicar a quantidade disponível de cada item (inteiro de 1 a 99, padrão 1). A arte do lote MUST mostrar a quantidade de cada item quando maior que 1, além do total de exemplares do lote.

#### Forma e condição de pagamento

- **FR-013**: Quando o anúncio exigir preço, o colecionador MUST selecionar uma ou mais formas de pagamento: Pix, Dinheiro, Cartão de crédito, Cartão de débito, Transferência bancária e Outra forma. Pelo menos uma MUST ser selecionada; **Outra forma** MUST exigir descrição (até 40 caracteres). Anúncio só de troca MUST dispensar forma de pagamento e MUST NOT exibir esses controles nem dados de pagamento na arte.
- **FR-014**: Quando o anúncio exigir preço, o colecionador MUST poder configurar a condição de pagamento (opcional, escolha única): **Pagamento na reserva**, **Pagamento na retirada** ou **Outra condição** com texto livre (até 60 caracteres, obrigatório se escolhida). Em anúncio só de troca a condição de pagamento MUST ser não aplicável e os controles MUST NOT aparecer.
- **FR-015**: O sistema MUST NOT presumir parcelamento nem oferecer campo de parcelas; cartão de crédito não implica parcelas.

#### Local de retirada

- **FR-016**: A retirada MUST ser controlada pelo seletor **Exibir retirada**; quando ligado, cidade e estado (UF) são obrigatórios, com bairro e ponto de encontro ou referência opcionais (texto livre, até 60 caracteres). Quando desligado, nenhum dado de retirada MUST aparecer na arte. Logradouro, número e complemento MUST NOT ser pedidos nem preenchidos automaticamente.
- **FR-017**: O colecionador MUST escolher a frase de retirada entre **Retirada em mãos**, **Retirada em local combinado** e **Retirada na cidade informada**; o app pode sugerir a frase conforme os dados, sem impor.
- **FR-018**: Frete, transportadora e Correios MUST NOT existir em campo, texto sugerido ou arte.

#### Contato

- **FR-019**: O contato MUST ser opcional e controlado por um seletor **Exibir contato**; quando ligado, exige texto de contato (até 80 caracteres); quando desligado, o contato MUST ficar ausente da arte, do nome do arquivo e dos metadados.
- **FR-020**: O sistema MUST NOT preencher contato com dados pessoais do dispositivo ou de conta; o campo só é preenchido por digitação ou por preferência salva explicitamente pelo usuário.

#### Texto promocional

- **FR-021**: O anúncio MUST oferecer sugestões automáticas de texto promocional (ex.: "Garanta já o seu!", "Disponível para venda!", "Aceito propostas de troca!", "Consulte disponibilidade!"), permitir texto personalizado e edição antes de gerar, com até 80 caracteres. Sugestões MUST NOT afirmar condição não confirmada pelo usuário ("Aceito propostas de troca!" só pode ser sugerida quando a oferta incluir `TRADE`; "Disponível para venda!" quando incluir `SALE`). Quando o texto promocional estiver vazio, a arte MUST exibir o rótulo padrão conforme a disponibilidade: "Disponível para troca" para troca pura, "Aceito propostas de troca!" para venda e troca (`BOTH`) e nenhum rótulo para venda pura.

#### Preferências comerciais

- **FR-022**: MUST ser possível salvar preferências padrão: formas de pagamento, condição de pagamento, cidade, estado, bairro, texto promocional padrão e contato opcional. Novos anúncios MUST ser preenchidos com as preferências salvas, e o contato salvo só entra na arte quando **Exibir contato** estiver ligado.
- **FR-023**: Alterar dados em um anúncio MUST NOT alterar as preferências salvas; salvar preferências MUST ser uma ação explícita, e MUST ser possível limpá-las. O colecionador MUST poder salvar as preferências a partir do próprio formulário.

#### Modelos visuais

- **FR-024**: O anúncio individual MUST oferecer os modelos **Esportivo**, **Premium**, **Promocional**, **Minimalista**, **Futurista**, **Racing**, **Vintage**, **Luxo** e **Catálogo** (os três originais e os seis da ampliação SPEC 042); o anúncio de lote MUST usar o modelo **Lote**. O modelo MUST poder ser trocado na pré-visualização.
- **FR-025**: **Esportivo**: fundo predominantemente preto, elementos vermelhos e amarelos, preço em destaque, composição dinâmica, elementos gráficos do universo automotivo. **Premium**: fundo escuro, fotografia em destaque, visual elegante, tipografia organizada, poucos elementos decorativos. **Promocional**: preço em grande destaque, cores chamativas, mensagem promocional, pagamento e retirada em evidência. **Minimalista**: fundo claro, linhas finas, moldura discreta e detalhe vermelho. **Futurista**: azul-escuro/preto com ciano e roxo, grade digital e molduras angulares. **Racing**: preto, vermelho e branco com amarelo, faixas de velocidade e bandeira quadriculada. **Vintage**: creme/bege/marrom com vermelho-escuro, moldura retrô e textura suave de papel. **Luxo**: preto/grafite com champanhe e dourado discreto, acabamento metálico. **Catálogo**: branco/cinza com azul e grafite, grade, divisórias e alinhamento reto. **Lote**: foto ou composição das miniaturas selecionadas, identificação do conjunto, quantidade, preço individual ou do conjunto e condições comerciais. Detalhes visuais em `contracts/ad-format.md`.
- **FR-026**: Os modelos MUST NOT reproduzir marcas ou logotipos de terceiros como identidade oficial do app; o nome exibido é **Diecast Collector** (IP.1, IP.3).

#### Formatos de imagem

- **FR-027**: O colecionador MUST escolher o formato **Vertical** (1080 × 1920 px, 9:16, para WhatsApp Status e Instagram Stories) ou **Quadrado** (1080 × 1080 px, 1:1, para publicações). O padrão é Vertical.
- **FR-028**: A arte MUST manter a proporção das fotos originais sem distorção, com margens seguras, legibilidade, hierarquia visual e nenhum texto ou elemento cortado ou sobreposto em qualquer formato.
- **FR-029**: No lote, a arte MUST mostrar fotos dos exemplares selecionados em grade que caiba com legibilidade (até 6 fotos, escolhidas nas primeiras 6 da ordem de seleção); com mais exemplares, MUST mostrar as fotos que cabem e informar o total de exemplares do lote.

#### Pré-visualização e edição

- **FR-030**: Antes da imagem definitiva, o app MUST apresentar uma pré-visualização que reflete o modelo visual, a foto, o preço, o texto, a forma e a condição de pagamento, a retirada e o contato exibido.
- **FR-031**: Toda alteração nos campos MUST atualizar a pré-visualização, e a imagem final MUST ser renderizada pelo mesmo layout da pré-visualização.
- **FR-032**: A validação MUST ocorrer no formulário com mensagens em pt-BR; enquanto houver erro, gerar, salvar e compartilhar MUST ficar bloqueado com a causa visível.
- **FR-033**: Nenhum dado digitado MUST ser perdido em rotação, troca de tema, segundo plano ou recriação da tela (Art. IV.7).

#### Compartilhamento e salvamento

- **FR-034**: O app MUST permitir **Salvar no dispositivo** (Galeria/Pictures em pasta do app) e **Compartilhar** pelo seletor do Android (WhatsApp e outros compatíveis). A imagem MUST ser gerada localmente, sem cadastro, conta ou serviço externo, e MUST funcionar offline.
- **FR-035**: A imagem MUST ser revisada na pré-visualização antes de salvar ou compartilhar; não há publicação automática em rede social ou marketplace.
- **FR-035A**: O anúncio MUST ser gravado em **Meus anúncios** automaticamente no toque de **Salvar** ou **Compartilhar** a arte, na mesma operação que gera a imagem final; MUST NOT existir botão separado «Salvar anúncio», e sair do fluxo sem salvar nem compartilhar MUST NOT criar anúncio na lista.
- **FR-036**: A imagem compartilhada fica em armazenamento temporário do app via `FileProvider`; a imagem salva no dispositivo permanece na galeria. O nome do arquivo MUST NOT conter dados pessoais nem endereço.
- **FR-037**: Enquanto gera, o app MUST indicar andamento e ignorar toques repetidos; em falha MUST mostrar mensagem clara, não abrir o seletor nem salvar e permitir tentar de novo.
- **FR-038**: Salvar na galeria em Android 8–9 (API 26–28) MUST solicitar a permissão de escrita em contexto; a recusa MUST NOT bloquear o compartilhamento pelo seletor. Em Android 10+ MUST salvar sem permissão nova.

#### Navegação e descarte

- **FR-052**: O editor MUST funcionar como uma única rota com etapas internas, sem acumular etapas na pilha de navegação.
- **FR-053**: O cabeçalho MUST exibir, em todas as quatro etapas, a seta **Voltar**, o título, o indicador de etapa e a barra de progresso, com área de toque adequada, e MUST NOT exibir botão **X**.
- **FR-054**: A seta **Voltar** e o botão Voltar do Android MUST retornar à etapa anterior nas etapas 2, 3 e 4; na etapa 1 MUST retornar à origem sem dados pendentes ou pedir confirmação quando houver dados pendentes.
- **FR-055**: O botão **Cancelar** do rodapé MUST estar disponível nas quatro etapas como ação secundária; sem dados pendentes MUST retornar diretamente à origem; com dados pendentes MUST exibir «Descartar alterações?» com «As alterações não salvas serão descartadas. Deseja realmente sair?», «Continuar editando» e «Descartar e sair». Confirmar MUST descartar somente o rascunho temporário, preservar anúncios salvos e retornar diretamente à origem.
- **FR-056**: **Salvar** com sucesso MUST registrar o anúncio, salvar a imagem, retornar à tela de origem e exibir «Anúncio salvo.»; erro de salvamento MUST permanecer na etapa 4 preservando os dados.
- **FR-057**: **Compartilhar** MUST registrar o anúncio e abrir o seletor do Android, mas MUST NOT tratar a abertura do seletor como confirmação de envio; cancelamento ou erro MUST permanecer na etapa 4. A impossibilidade de identificar conclusão com segurança MUST ser documentada.
- **FR-058**: O app MUST evitar múltiplos salvamentos ou compartilhamentos concorrentes e MUST limpar o rascunho temporário apenas ao descartar ou sair sem salvar/compartilhar.

#### Meus anúncios

- **FR-039**: A área **Meus anúncios** MUST listar os anúncios salvos com identificação (modelo ou nome do lote), preço, estado e data, e permitir: visualizar a arte, compartilhar de novo, editar dados comerciais, gerar nova arte e **Encerrar anúncio** (motivos **Vendido**, **Trocado**, **Desisti de vender**, **Outro motivo**, além de **Cancelar**). As ações antigas **Negociação concluída** e **Retirar** MUST NOT ser oferecidas na interface, por serem redundantes (SPEC 039, Q1); os registros históricos permanecem preservados.
- **FR-040**: O anúncio MUST ter estado próprio (`AVAILABLE`, `RESERVED`, `CLOSED`, `WITHDRAWN`, exibidos em pt-BR). Encerrar por motivo MUST registrar motivo, data/hora e vínculo com a negociação quando aplicável (SPEC 039). A elegibilidade de reativação e de compartilhamento MUST depender do estado real dos exemplares vinculados: compartilhar exige anúncio ativo e todos os exemplares existentes `OWNED`; reativar exige todos os exemplares existentes `OWNED`.
- **FR-041**: **Encerrar anúncio** MUST exigir a escolha do motivo e confirmação explícita com as consequências: **Vendido** e **Trocado** informam que o exemplar sai do acervo e que todos os anúncios ativos vinculados serão encerrados, e reutilizam o fluxo de negociação existente; **Desisti de vender** e **Outro motivo** informam que só o anúncio será encerrado e que o exemplar fica no acervo. A ação antiga **Negociação concluída** MUST NOT existir na interface (SPEC 039, Q1/Q2).
- **FR-042**: Um anúncio `CLOSED` ou `WITHDRAWN` MUST NOT ser compartilhado diretamente; o app MUST explicar e oferecer **Reativar**. O compartilhamento MUST ser bloqueado em todos os pontos de entrada quando qualquer exemplar vinculado não existir ou não estiver `OWNED`; **Reativar** MUST ser permitido somente quando todos os exemplares vinculados existirem e estiverem `OWNED` (SPEC 039). MUST NOT existir ação ou meio de exclusão definitiva de anúncio; o anúncio salvo permanece offline no aparelho.
- **FR-043**: Um exemplar que possua anúncio MUST NOT ser apagado sem antes resolver os anúncios vinculados; o app MUST explicar o bloqueio (Art. I.6). Arquivar, vender ou trocar o exemplar pelo fluxo existente MUST NOT apagar o anúncio. Vender ou trocar MUST encerrar automaticamente todos os anúncios ativos vinculados ao exemplar, com motivo, data/hora e vínculo, preservando o histórico e a composição do lote (SPEC 039).
- **FR-044**: Se a foto escolhida ou um exemplar do lote não existir mais na geração (caso distinto de FR-007, exemplar sem foto), o app MUST avisar e usar espaço reservado para a foto ou remover o item ausente com confirmação, sem quebrar os demais dados.

#### Duplicados

- **FR-045**: A tela **Duplicados** MUST permitir iniciar a criação de anúncio individual ou de lote a partir dos exemplares disponíveis (`SALE`, `TRADE`, `BOTH`), inclusive selecionando vários na mesma variante ou em variantes diferentes. As regras de duplicidade existentes MUST NOT ser alteradas.

#### Privacidade

- **FR-046**: A arte, o formulário e o arquivo MUST NOT conter: endereço completo, dados financeiros internos (preço de aquisição, valor estimado), notas privadas, código interno, localização do acervo, série, dados de negociação existente nem qualquer dado não selecionado pelo usuário. O arquivo gerado MUST NOT carregar metadados EXIF ou de localização.

#### Interface, acessibilidade e responsividade

- **FR-047**: A funcionalidade MUST seguir Material Design 3 e o Design System do app, com tema claro e escuro, alvos de toque ≥ 48 dp, contraste ≥ 4.5:1, rótulos semânticos, ordem de foco coerente e respeito à fonte do sistema até 200%.
- **FR-048**: O formulário MUST ser organizado em etapas claras (dados e foto; preço e pagamento; retirada e contato; texto e pré-visualização), com navegação para frente e para trás, sem tela única excessivamente longa.
- **FR-049**: A interface MUST atender às classes de janela compacta, média e expandida descritas nesta spec, em retrato e paisagem, sem conteúdo cortado, sobreposto ou inacessível, respeitando insets e dobra.
- **FR-050**: O app MUST ter estados vazios (nenhum anúncio), mensagens de erro acionáveis e feedback de sucesso em todas as operações (Art. IV.4).
- **FR-051**: Manual do usuário, ajuda contextual, documentação técnica, README e histórico de funcionalidades MUST ser atualizados ao final da implementação.

### Key Entities

- **Anúncio**: arte comercial salva; tipo (individual ou lote), estado (`AVAILABLE` — Disponível, `RESERVED` — Reservado, `CLOSED` — Encerrado, `WITHDRAWN` — Retirado), motivo do encerramento (Vendido, Trocado, Desisti de vender, Outro motivo ou não informado), descrição, data/hora do encerramento e vínculo com a negociação quando houver, modelo visual, formato, texto promocional, condição do preço (fixo ou negociável), preço do conjunto do lote, formas de pagamento, condição de pagamento, dados de retirada e frase, contato exibido, datas e versão de escrita.
- **Item do anúncio**: exemplar anunciado, foto escolhida do exemplar, preço por unidade e quantidade disponível, com ordem de exibição. Um anúncio individual tem 1 item; um anúncio de lote tem 2 ou mais.
- **Preferências comerciais**: formas de pagamento, condição de pagamento, cidade, estado, bairro, texto promocional padrão e contato opcional, guardadas nos ajustes do app.
- **Imagem do anúncio**: arquivo de imagem gerado para um formato e modelo; temporário para compartilhar ou salvo na galeria; não é entidade persistida no banco.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A partir do detalhe de um exemplar disponível, o colecionador chega à pré-visualização de um anúncio individual com dados válidos em até 60 segundos no primeiro uso e em até 30 segundos com preferências salvas.
- **SC-002**: Em 100% das imagens geradas, não aparecem série, frete, preço de aquisição, valor estimado, notas privadas, endereço completo nem qualquer campo não selecionado; o contato só aparece quando **Exibir contato** está ligado.
- **SC-003**: Em 100% das imagens nos formatos vertical e quadrado e nos nove modelos, nenhum texto ou elemento fica cortado, sobreposto ou fora das margens, incluindo textos no limite de caracteres e fonte do app em 200%.
- **SC-004**: Um anúncio individual ou lote típico (até 6 exemplares) gera a pré-visualização em até 1 segundo e a imagem final em até 2 segundos em aparelho de médio porte, com indicador de andamento visível.
- **SC-005**: 100% das operações de geração, edição, salvamento e compartilhamento funcionam sem internet e sem conta.
- **SC-006**: Depois de gerar, editar, salvar, compartilhar, reservar, marcar disponível, desistir, encerrar por Outro motivo ou reativar um anúncio, a contagem e o estado de exemplares, fotos, ofertas e negociações permanecem iguais aos de antes. Encerrar por Vendido/Trocado e concluir venda/troca pela ficha ou pela tela da miniatura alteram exemplar, negociação e anúncios conforme a SPEC 039, sem duplicidade e sem anúncios ativos residuais.
- **SC-007**: Em tema claro, escuro e fonte do sistema em 200%, o fluxo completo funciona sem corte nem sobreposição em janela compacta (360 dp) e em tablet.
- **SC-008**: Em 100% dos testes, **Salvar** grava uma imagem legível na galeria em Android 8 ou superior (com a permissão tratada em Android 8–9) e **Compartilhar** abre o seletor do Android com a imagem.
- **SC-009**: Em 100% dos lotes, cada preço unitário informado aparece somente no seu item, o preço do conjunto aparece como do lote e a quantidade e o total de exemplares estão corretos.
- **SC-010**: Em 100% dos novos anúncios abertos com preferências salvas, os campos salvos aparecem preenchidos; editar um anúncio nunca altera as preferências.

## Assumptions

- A disponibilidade é a oferta por exemplar já existente (`SALE`, `TRADE`, `BOTH`), que vale para qualquer exemplar possuído; não há marcação paralela de "à venda".
- Preço do anúncio é sempre informado pelo usuário; nunca vem de aquisição ou estimativa.
- O anúncio individual tem um único exemplar; o lote tem 2 ou mais, com preços independentes.
- A arte final é gerada localmente em 1080 px de largura, nos formatos 1080 × 1920 e 1080 × 1080, com tema visual fixo do modelo (não segue o tema do app).
- A série, o código interno e a localização do acervo ficam fora da arte; o nome do app aparece sem marca de terceiro.
- O estado do anúncio é próprio, mas a elegibilidade de reativação e compartilhamento e o encerramento por Vendido/Trocado dependem do estado real dos exemplares; concluir venda/troca continua no fluxo existente de Negociação e encerra automaticamente os anúncios ativos vinculados, conforme SPEC 039.
- Preferências comerciais ficam no armazenamento de ajustes existente do app; anúncios ficam em armazenamento local do aparelho.
- Imagens de referência visuais não foram anexadas nesta sessão; os modelos seguem a descrição textual e poderão ser refinados com as referências.
- As preferências de contato e local só são preenchidas se o usuário as salvar explicitamente; nenhum dado pessoal do dispositivo é usado.
- Ajuda contextual e manual são atualizados na implementação, não nesta etapa.

**Fora do escopo**: integração com marketplaces; publicação automática em redes sociais; controle, cálculo ou informação de frete; transportadoras e Correios; série na arte; avaliação automática de preço de mercado; pagamento integrado; negociação financeira dentro do app; comunicação automática com compradores; escolha de foto de outro exemplar; idiomas além do pt-BR; marca d'água configurável; animação ou vídeo.
