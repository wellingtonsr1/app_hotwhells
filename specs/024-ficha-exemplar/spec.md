# Feature Specification: Ficha somente leitura do exemplar e tela de edição

**Feature Branch**: `024-ficha-exemplar`

**Created**: 2026-12-15

**Status**: Draft — aguardando aprovação (G1)

**Input**: User description: "O app tem a tela «Exemplar» que abre já em modo edição, com chips de Condição e Embalagem, Observações, «Salvar alterações» e fotos. O usuário quer apenas ver as informações da miniatura numa ficha somente leitura e, quando precisar corrigir ou alterar algo, ir para a tela de campos editáveis. Nesta versão, só o exemplar; a variante continua como está."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I (integridade dos dados), Art. II (modularidade e reutilização), Art. IV (pt-BR, usabilidade, acessibilidade), Art. V (testes e verificabilidade), Art. VII (classes de janela).

> **Âmbito desta SPEC**: documentação e especificação apenas. Nenhum código foi escrito. A implementação depende de `/speckit-plan` e `/speckit-tasks`.

## Clarifications

### Session 2026-12-15

- Q: A visualização deve ser uma ficha separada ou o mesmo botão «Editar» alterna a tela para campos no mesmo lugar? → A: Ficha somente leitura separada da tela de edição.
- Q: Deve haver salvamento automático dos campos? → A: Não. Só gravar ao tocar em «Salvar alterações»; «Cancelar»/voltar descarta, com confirmação se houver mudança não salva.
- Q: A ficha é só do exemplar ou também da variante? → A: Só do exemplar nesta versão. A variante continua como está: «Editar variante» abre o formulário atual direto.
- Q: Onde fica a ação «Editar» na ficha? → A: Ícone de lápis na barra do topo, sempre visível, com descrição de acessibilidade «Editar exemplar».
- Q: Na tela de edição deve haver botão «Cancelar» explícito? → A: Sim, «Cancelar» ao lado de «Salvar alterações»; seta de voltar e gesto do sistema descartam com a mesma confirmação.
- Q: Na ficha, as fotos são só visualização ou permitem remover/editar? → A: Só visualização e ampliação; toda alteração de foto fica na tela de edição.
- Q: Negociação, Aquisição e Classificações ficam na ficha como ações explícitas ou vão para a edição? → A: Ficam na ficha como ações explícitas com o diálogo/confirmação atual; só campos e fotos vão para a edição.
- Q: O botão «Salvar alterações» fica desabilitado enquanto não houver alteração pendente? → A: Sim; só fica ativo quando há alteração pendente.
- Q: Onde ficam «Cancelar» e «Salvar alterações» na tela de edição? → A: Barra fixa no rodapé, sempre visível, acima do teclado quando aberto.
- Q: Como a ficha mostra campos sem valor? → A: Mantém as seções com texto de vazio: «Não informado» nos campos e «Sem fotos» na galeria; Embalagem mantém «Não informada».
- Q: Como a ficha mostra fotos de ângulos diferentes? → A: Mantém as abas/seletor de ângulo como filtro, igual ao formulário atual, sem ações de alterar foto.
- Q: Qual layout as telas novas devem seguir? → A: O padding e o padrão visual atuais do app: `SubscreenTopBar`, insets, margens e tipografia atuais, `FormColumn` nos formulários, botões do padrão 022 e o padrão UX da spec 022 (ações principais, ações destrutivas, estados e feedback), sem introduzir novo estilo visual.
- Q: Qual a base de padding da ficha e da edição? → A: A ficha mantém a coluna e o padding atuais (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, espaçamento 14 dp, largura total); a edição usa `FormColumn` como os demais formulários.
- Q: As alterações de foto entram em «Salvar alterações»/«Cancelar»? → A: Sim para adicionar, remover e definir principal: ficam pendentes e entram em «Salvar alterações»/«Cancelar». Editar/restaurar a versão de uma foto pelo editor continua gravando na hora.
- Q: Como ficam Aquisição, Avaliação e Localização, que hoje usam campos inline? → A: Na ficha são leitura + ação explícita que abre sheet/diálogo com os campos atuais; os handlers e validações atuais são mantidos.
- Q: Onde ficam Arquivar/Excluir e a ajuda `?`? → A: Mantêm os componentes atuais: Arquivar/Excluir no `CompactActionRow` no fim do conteúdo da ficha; a ajuda `?` (`HelpTopBarAction`) continua na barra do topo, junto de «Editar exemplar» e «Etiqueta».

## 1. Contexto e problema (verificado no código em 2026-12-15)

1. **`ExemplarDetailScreen` abre em modo edição.** Mostra código `HW-000081`, ação «Etiqueta», ajuda `?`, datas, chips de Condição e Embalagem, campo de Observações, botão «Salvar alterações», Classificações (raridades), Negociação, Aquisição (campos inline), Avaliação (campos inline), Localização/movimentação (campos inline) e Fotografias (foto + Galeria/Câmera). Tocar num chip altera o estado do formulário na hora; não há indicação de que a tela é um formulário nem de alteração pendente.
2. **Não existe ficha somente leitura do exemplar.** Quem só quer consultar precisa usar o formulário, com risco de toque acidental.
3. **O padrão de ficha já existe no projeto**: `ModelDetailScreen` é somente leitura do Modelo, com `DetailLine` para texto e ações explícitas.
4. **A variante fica fora desta versão.** `VariantFormScreen` («Editar variante») continua igual, aberto pelos mesmos pontos de hoje.

O risco a evitar é criar uma cópia do formulário do exemplar com lógica própria de gravação.

## 2. Escopo

### 2.1 No escopo

- **Ficha do exemplar** (somente leitura): cabeçalho com código, ação «Etiqueta», ajuda `?` e ação «Editar exemplar» (lápis no topo); cartão-resumo da variante (miniatura, nome, cor/ano), sem edição; Condição, Embalagem, Observações e datas como texto e selos; Classificações, Negociação, Aquisição, Avaliação e Localização/histórico como informação e ações explícitas (as de Aquisição, Avaliação e Localização abrem sheet/diálogo com os campos atuais); fotos em galeria com ampliação; Arquivar/Excluir no fim do conteúdo, como hoje.
- **Tela «Editar exemplar»**: o formulário atual do exemplar (condição, embalagem, observações, fotos), aberto pela ficha, com título «Editar exemplar HW-000081»; botão «Cancelar» ao lado de «Salvar alterações»; voltar/gesto descartam com confirmação se houver alteração não salva.
- Navegação entre ficha e edição preservando a tela de origem (Catálogo, lista de exemplares, localização, duplicados, negociação).
- Tratamento de exemplar arquivado ou inexistente na ficha.
- Testes dos fluxos, incluindo tema, fonte e classes de janela.

### 2.2 Fora do escopo (nesta versão)

- Ficha somente leitura da variante e qualquer alteração em `VariantFormScreen` ou «Editar variante».
- Alterar o modelo de dados, as regras de negócio ou a persistência.
- Redesenhar as telas de criação (nova miniatura, nova variante com primeiro exemplar).
- Mover fotos para fora do formulário de edição.
- Editar Modelo (já tem ficha em `ModelDetailScreen`).
- Mudar o comportamento das ações «Etiqueta», «Arquivar», «Excluir», «Negociar» ou Classificações; os campos de Aquisição, Avaliação e Localização passam a sheet/diálogo com os mesmos handlers e validações (FR-5005).

## 3. Reutilização e conflitos verificados

1. **`ExemplarDetailScreen` e `ExemplarDetailViewModel`** já concentram estado, carregamento, gravação, exclusão, arquivamento, fotos, classificações, negociação e aquisição. A ficha reaproveita o mesmo carregamento/estado; a tela de edição reaproveita o formulário e a gravação atuais.
2. **`ModelDetailScreen`** serve de padrão visual de ficha (`DetailLine`, seções, ações explícitas).
3. **Rota `labels` com `autoPreview`** já trata «Etiqueta» no detalhe do exemplar; a ficha mantém a mesma chamada.
4. **Fotos** continuam com `PhotoGrid` e edição atuais; a ficha usa a mesma exibição em modo somente leitura.

## 4. Decisões de projeto

### D-01 — Ficha e edição separadas
O exemplar tem uma ficha somente leitura e uma tela de edição. Não há campos editáveis na ficha nem alternância no mesmo lugar.

### D-02 — Nenhum dado é alterado sem «Salvar alterações»
Na ficha não existe gravação. Na edição, só «Salvar alterações» grava; «Cancelar»/voltar descarta, com confirmação se houver alteração não salva.

### D-03 — Variante só como resumo na ficha
A ficha mostra a variante apenas como cartão-resumo (miniatura, nome, cor/ano), sem campos e sem link de edição de variante.

### D-04 — Título explícito no modo edição
Edição: «Editar exemplar HW-000081».

### D-05 — «Etiqueta» fica na ficha
A ação «Etiqueta» permanece no topo da ficha, fora da edição, com o mesmo comportamento atual.

### D-06 — Ações explícitas permanecem na ficha
Negociação, Classificações e as ações de Arquivar/Excluir mantêm os fluxos atuais na ficha. Aquisição, Avaliação e Localização mantêm os handlers e validações atuais, mas os campos passam a sheet/diálogo aberto por ação explícita. Só os campos de edição (condição, embalagem, observações, fotos) ficam na tela de edição. A ajuda `?` continua na barra do topo.

### D-07 — Mesmos estados existentes
Exemplar arquivado, inexistente, negociação, aquisição e classificações mantêm o comportamento atual.

### D-08 — Padding e padrão UX atuais
A ficha mantém a coluna e o padding atuais da tela de detalhe (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, espaçamento 14 dp, largura total). A edição usa `FormColumn` como os demais formulários (`VariantFormScreen`/`ModelFormScreen`). As duas usam `SubscreenTopBar`, insets do sistema, tipografia e botões do padrão 022, sem introduzir novo espaçamento, componente ou estilo visual. Exceção documentada: a barra fixa de ações da edição (D-02/FR-5011).

## 5. User Scenarios & Testing *(mandatory)*

### User Story 1 — Consultar o exemplar sem risco de alterar (Priority: P1)

O colecionador abre um exemplar para ver sua condição, embalagem, observações, fotos e a que variante pertence. Não encontra campos, teclado nem botão «Salvar».

**Why this priority**: É o pedido principal; hoje consultar exige entrar num formulário.

**Independent Test**: Abrir um exemplar pela lista, conferir os dados e fechar; nenhum dado muda e nenhum campo editável aparece.

**Acceptance Scenarios**:

1. **Given** um exemplar existente, **When** o usuário toca nele na lista, **Then** abre a ficha somente leitura com código, cartão-resumo da variante, condição, embalagem, observações, datas, classificações, negociação, aquisição e galeria de fotos. Campos sem valor aparecem como «Não informado»; sem fotos, aparece «Sem fotos».
2. **Given** a ficha aberta, **When** o usuário toca em qualquer selo ou texto, **Then** nenhum dado é alterado e nenhum campo de edição aparece.
3. **Given** a ficha aberta, **When** o usuário toca em «Etiqueta», **Then** abre a prévia da etiqueta com este exemplar (comportamento atual preservado).
4. **Given** a ficha aberta, **When** o usuário toca em uma foto, **Then** a foto amplia; ao fechar, volta à ficha. As abas/seletor de ângulo continuam filtrando as fotos, sem ações de alterar.
5. **Given** a ficha aberta, **When** o usuário procura ações de foto (adicionar, remover, editar), **Then** não há nenhuma; essas ações existem só na tela de edição.
6. **Given** a ficha aberta, **When** o usuário procura edição da variante, **Then** não há; a ficha só mostra o resumo.

### User Story 2 — Editar o exemplar quando precisar corrigir (Priority: P1)

O colecionador percebe que a condição está errada e corrige pela tela de edição, sem alterar o restante.

**Why this priority**: Corrigir dados sem sair do fluxo é a segunda metade do pedido.

**Independent Test**: Da ficha, tocar no lápis «Editar exemplar», mudar a condição, salvar e conferir o novo valor na ficha.

**Acceptance Scenarios**:

1. **Given** a ficha do exemplar, **When** o usuário toca no lápis «Editar exemplar», **Then** abre a tela de edição com título «Editar exemplar <código>», os campos atuais (condição, embalagem, observações, fotos) e a barra fixa no rodapé com «Cancelar» e «Salvar alterações»; o botão «Salvar alterações» começa desabilitado, sem alteração pendente, e habilita quando o usuário altera algo.
2. **Given** a tela de edição com alterações, **When** o usuário toca em «Salvar alterações», **Then** grava e volta à ficha com os dados atualizados e a data de alteração atualizada.
3. **Given** a tela de edição com alterações, **When** o usuário toca em «Cancelar» ou no voltar e confirma descartar, **Then** Condição, Embalagem e Observações não são gravadas e a ficha mostra os dados anteriores; fotos já gravadas permanecem.
4. **Given** a tela de edição sem alterações, **When** o usuário volta ou toca em «Cancelar», **Then** sai direto sem pedir confirmação.

### User Story 3 — Manter as ações do exemplar na ficha (Priority: P2)

O colecionador continua conseguindo etiquetar, negociar, registrar preço, classificar, arquivar e excluir o exemplar, e entende o que é leitura e o que é ação.

**Why this priority**: Evita regressão nas ações atuais ao separar leitura de edição.

**Independent Test**: Na ficha, executar cada ação existente e conferir o mesmo resultado de hoje.

**Acceptance Scenarios**:

1. **Given** a ficha do exemplar, **When** o usuário usa uma ação de Negociação, Classificações, Aquisição, Avaliação ou Localização, **Then** o fluxo abre (sheet/diálogo com os campos atuais, quando for o caso) e conclui como hoje.
2. **Given** a ficha do exemplar, **When** o usuário rola até o fim do conteúdo e toca em Arquivar ou Excluir, **Then** as ações atuais continuam ali e funcionam como hoje.
3. **Given** a ficha do exemplar, **When** o usuário olha a barra do topo, **Then** a ajuda `?` continua disponível, como hoje.
3. **Given** a ficha do exemplar, **When** o usuário toca em «Etiqueta», **Then** abre a prévia da etiqueta com este exemplar.

### User Story 4 — Consultar em qualquer tema e tamanho de tela (Priority: P3)

A ficha e a edição continuam legíveis e tocáveis em celular, dobra e tablet, com tema claro/escuro e fonte ampliada.

**Why this priority**: Consistência com o restante do app (Art. IV e VII).

**Independent Test**: Abrir ficha e edição nos tamanhos e temas suportados e conferir legibilidade e toque.

**Acceptance Scenarios**:

1. **Given** qualquer classe de janela suportada, **When** a ficha abre, **Then** os dados são legíveis, os botões têm alvo de toque mínimo e o padding, a barra de topo, a largura de conteúdo e os botões são os mesmos das telas atuais.
2. **Given** fonte do sistema ampliada, **When** a ficha ou a edição abre, **Then** nenhum texto essencial é cortado e as ações continuam acessíveis.
3. **Given** a ficha ou a edição, **When** o usuário olha os elementos de leitura, **Then** nenhum deles parece campo editável ou botão.

### Edge Cases

- Exemplar inexistente ao abrir a ficha ou a edição: mensagem atual («exemplar não encontrado») e retorno seguro.
- Exemplar arquivado: ficha mostra o selo de arquivado e permite editar como hoje; ações compatíveis.
- Mudança não salva e rotação de tela ou recriação: o estado de edição e a alteração pendente (`hasPendingChanges`) sobrevivem à recriação.
- Alteração de foto na edição: fica pendente e só grava em «Salvar alterações»; «Cancelar»/descartar descarta também as fotos.
- Voltar do sistema (gesto/botão) na edição com alteração pendente: mesmo pedido de confirmação que «Cancelar».
- Salvar com campos obrigatórios inválidos: validação atual permanece na edição; a ficha nunca grava.
- Voltar da edição sem alteração e salvando com sucesso: retorna à ficha sem duplicar a tela na pilha.
- Exemplar sem fotos: a ficha mostra «Sem fotos» no lugar da galeria.
- Teclado aberto na edição: a barra «Cancelar»/«Salvar alterações» sobe acima do teclado.
- Abrir o exemplar a partir de localização, duplicados ou negociação: voltar da ficha retorna à origem; voltar da edição retorna à ficha.

## 6. Requisitos funcionais

### Ficha do exemplar

- **FR-5001**: A ficha do exemplar DEVE ser somente leitura: nenhum campo editável, nenhum teclado e nenhum botão de salvar.
- **FR-5002**: A ficha DEVE mostrar o código do exemplar na barra do topo, a ação «Editar exemplar» (lápis), a ação «Etiqueta» e a ajuda `?` atual; Arquivar e Excluir continuam no fim do conteúdo, como hoje.
- **FR-5003**: A ficha DEVE mostrar um cartão-resumo da variante com miniatura, nome do modelo e cor/ano, sem campos e sem ação de editar variante.
- **FR-5004**: A ficha DEVE mostrar Condição, Embalagem, Observações e as datas de cadastro/alteração como texto/selos. Campo sem valor DEVE mostrar «Não informado» (Embalagem mantém «Não informada»); a seção não é ocultada.
- **FR-5005**: A ficha DEVE mostrar Classificações (raridades), Negociação, Aquisição, Avaliação e Localização/movimentação conforme os dados atuais, em leitura. Classificações e Negociação mantêm os fluxos atuais; Aquisição, Avaliação e Localização abrem sheet/diálogo por ação explícita, com os campos, handlers e validações atuais.
- **FR-5006**: A ficha DEVE mostrar as fotos em galeria somente leitura, com as abas/seletor de ângulo como filtro (igual ao formulário atual) e sem ações de alterar foto; tocar numa foto amplia e fechar volta à ficha. Sem fotos, mostra «Sem fotos». Adicionar, remover, girar e editar fotos existem só na tela de edição.
- **FR-5007**: A ficha DEVE oferecer «Editar exemplar» como ícone de lápis na barra do topo, sempre visível, com descrição de acessibilidade «Editar exemplar».
- **FR-5008**: Tocar em qualquer elemento de leitura da ficha NÃO DEVE alterar dados.

### Edição do exemplar

- **FR-5009**: «Editar exemplar» DEVE abrir a tela de edição com o título «Editar exemplar <código>» e todos os controles do formulário atual (condição, embalagem, observações, fotos).
- **FR-5010**: A edição DEVE gravar Condição, Embalagem e Observações somente ao tocar em «Salvar alterações»; ao concluir, volta à ficha com os dados atualizados. «Salvar alterações» DEVE ficar desabilitado enquanto não houver alteração pendente (`hasPendingChanges`) e habilitar quando houver. Alterações de foto (adicionar, remover, definir principal) também são pendentes e entram em «Salvar alterações»/«Cancelar» (FR-5006).
- **FR-5011**: A tela de edição DEVE ter uma barra fixa no rodapé, sempre visível, com «Cancelar» e «Salvar alterações», que sobe acima do teclado quando um campo está em foco. «Cancelar», a seta de voltar e o gesto do sistema DEVEM descartar Condição, Embalagem e Observações (fotos já gravadas não são revertidas); se houver alteração pendente nesses campos, o app DEVE pedir confirmação antes de sair, com texto que deixa claro o que é descartado.
- **FR-5012**: Sem alterações, «Cancelar»/voltar DEVE sair direto, sem confirmação.
- **FR-5013**: A alteração pendente (`hasPendingChanges`) e o estado dos campos DEVEM sobreviver à recriação da tela.
- **FR-5014**: Ao salvar ou descartar, o app DEVE retornar à ficha do exemplar sem duplicá-la na pilha de navegação.

### Navegação e integração

- **FR-5015**: As entradas atuais que abrem `ExemplarDetailScreen` (Catálogo, lista de exemplares, localização, duplicados, negociação) DEVEM abrir a ficha do exemplar.
- **FR-5016**: O retorno da ficha e da edição DEVE preservar a tela de origem e o estado da navegação.
- **FR-5017**: A ação «Etiqueta» no exemplar DEVE manter o salto direto para a prévia da etiqueta (spec 023, US6-1).
- **FR-5018**: A ficha do exemplar DEVE tratar exemplar inexistente e exemplar arquivado como hoje, sem regressão.
- **FR-5019**: As entradas e telas de variante («Editar variante», `VariantFormScreen`) NÃO DEVEM ser alteradas por esta feature.

### Acessibilidade, tema e responsividade

- **FR-5020**: Todos os textos das fichas e edições DEVEM vir dos recursos de texto pt-BR do app.
- **FR-5021**: Controles das fichas e edições DEVEM ter rótulo de acessibilidade e alvo de toque mínimo, e funcionar com leitor de tela.
- **FR-5022**: Fichas e edições DEVEM suportar tema claro/escuro, fonte ampliada e as classes de janela suportadas.
- **FR-5023**: A ficha DEVE manter a coluna e o padding atuais do detalhe (`Scaffold.contentPadding` + `horizontal = 20.dp`, `vertical = 16.dp`, espaçamento 14 dp, largura total); a edição DEVE usar `FormColumn` como os demais formulários. As duas usam `SubscreenTopBar`, insets, tipografia e estilo de botões já usados nas telas hoje. Não introduzir novo espaçamento nem estilo visual; a única exceção é a barra fixa de ações da edição (FR-5011).
- **FR-5024**: A ficha e a edição DEVEM seguir o padrão UX da spec 022: uma ação principal por tela, ação destrutiva com confirmação, estados vazios com texto, feedback de ação concluída e nenhuma ação sem retorno visível. Elementos só de leitura não podem ter aparência de campo editável ou de botão.

## 7. Regras de negócio

- **RN-01**: A ficha nunca grava. Na edição, Condição, Embalagem, Observações e alterações de foto só gravam por «Salvar alterações»; as demais ações (Aquisição, Avaliação, Localização, negociação, classificações) gravam pelos fluxos atuais.
- **RN-02**: Excluir e arquivar continuam sendo as ações do fim do conteúdo da ficha, com a confirmação atual.
- **RN-03**: Regras de validação de condição, embalagem, observações, fotos, classificações, negociação e aquisição permanecem as atuais.
- **RN-04**: A variante não é editada nesta versão; o cartão-resumo é apenas informativo.

## 8. Modelo conceitual de dados (Key Entities)

Sem alteração de dados. Entidades já existentes:

- **Exemplar**: item físico da coleção; atributos editáveis condição, embalagem, observações, fotos, classificações, negociação e aquisição; pertence a uma Variante.
- **Variante**: caracterização da miniatura; exibida só como resumo na ficha do exemplar.
- **Modelo**: agrupa Variantes; já tem ficha em `ModelDetailScreen`.

## 9. Fluxos

### 9.1 Consultar e editar exemplar

1. Lista/Catálogo → Ficha do exemplar (leitura).
2. Ficha → lápis «Editar exemplar» → Editar exemplar.
3. Editar → «Salvar alterações» → Ficha (atualizada). Editar → «Cancelar»/voltar → confirmação se houver alteração → Ficha (mantida).

### 9.2 Ações que permanecem

- «Etiqueta» na ficha do exemplar → prévia direta da etiqueta (spec 023, US6-1).
- Menu (Arquivar/Excluir) → confirmação atual.
- Classificações e Negociação → ações explícitas atuais na ficha.
- Aquisição, Avaliação e Localização → leitura na ficha + ação explícita que abre sheet/diálogo com os campos atuais.
- Arquivar/Excluir → `CompactActionRow` no fim do conteúdo, com as confirmações atuais.

## 10. Requisitos não funcionais

- Sem nova permissão, sem rede, sem nova dependência.
- Offline obrigatório (Art. VI.10).
- Tempo de abertura de ficha e edição equivalente ao atual; sem trabalho pesado na thread principal.
- Consistência visual com `ModelDetailScreen` (ficha) e formulários atuais (edição), seguindo o padding e o padrão UX atuais (FR-5023/FR-5024).
- Classes de janela: compacta, média e expandida (Art. VII).

## 11. Privacidade e segurança

Sem mudança. Não há coleta, envio nem permissão nova. Dados continuam no aparelho.

## 12. Estratégia de testes

- **UI/instrumentação**: ficha do exemplar sem campos e sem «Salvar»; toque em selos não altera dado; lápis «Editar exemplar» abre edição; salvar atualiza ficha; cancelar/voltar com e sem alteração; ações explícitas (negociação, aquisição, classificações, arquivar/excluir) funcionam na ficha; fotos só ampliam; «Etiqueta» mantém o salto para a prévia; retorno de navegação entre origem, ficha e edição.
- **Unidade/ViewModel**: estado de alteração pendente e sobrevivência à recriação; título da edição.
- **Acessibilidade**: rótulos, alvos de toque e leitor de tela nas fichas e edições.
- **Regressão**: fluxos atuais de edição, exclusão, arquivamento, fotos, classificações, negociação, aquisição, etiqueta e variante continuam passando.

## 13. Critérios de sucesso

- **SC-001**: Um usuário consegue abrir um exemplar e ver seus dados sem encontrar nenhum campo editável (100% dos casos testados).
- **SC-002**: Nenhum dado muda por toque na ficha (0 alterações em teste manual e automatizado).
- **SC-003**: Corrigir um campo do exemplar exige no máximo 4 toques a partir da ficha: lápis «Editar exemplar», alterar, «Salvar alterações».
- **SC-004**: 100% das edições com alteração pendente pedem confirmação antes de descartar; sem alteração, saem direto.
- **SC-005**: Nenhuma regressão nos testes atuais de exemplar, etiqueta, variante e navegação.
- **SC-006**: Fichas e edições passam nas verificações de acessibilidade e nas classes de janela suportadas.

## 14. Dependências

- Spec 022 (padrão de elementos interativos) para botões e ações destrutivas.
- Spec 023 (etiquetas, US6-1) para o salto direto da prévia.
- Nenhuma dependência externa nova.

## 15. Riscos

- **R-01**: Duplicar o formulário do exemplar e criar duas lógicas de gravação. Mitigação: reutilizar o formulário/estado atuais em ambas as telas.
- **R-02**: Regressão em testes de UI que hoje assumem `ExemplarDetailScreen` já editável. Mitigação: atualizar os testes para o novo caminho ficha → edição.
- **R-03**: Voltar da edição para a ficha perdendo a origem (localização, busca, duplicados). Mitigação: manter rotas e pilha atuais, só separando leitura e edição.
- **R-04**: Confundir o usuário sobre onde editar a variante. Mitigação: o cartão-resumo é informativo; «Editar variante» continua nos mesmos pontos de hoje.

## 16. Matriz de rastreabilidade (resumo)

| História | Requisitos |
|----------|-----------|
| US1 | FR-5001 a FR-5008, FR-5015, FR-5018 |
| US2 | FR-5009 a FR-5014 |
| US3 | FR-5002, FR-5005, FR-5017 a FR-5019 |
| US4 | FR-5020 a FR-5024 |
| Regras | RN-01 a RN-04 |

## 17. Assumptions

- A ficha mantém a rota `ExemplarDetail` (`ExemplarDetailScreen` refatorada); a edição é uma tela nova (`ExemplarEditScreen`) em rota própria (`ExemplarEdit`).
- Arquivar/Excluir continuam no fim do conteúdo; a ajuda `?` continua na barra do topo; Negociação, Classificações, Aquisição, Avaliação e Localização mantêm os handlers e validações atuais.
- A variante não muda nesta versão; a ficha da variante fica para incremento futuro, se fizer falta.
- Nenhuma alteração de dados, migração ou permissão é necessária.
