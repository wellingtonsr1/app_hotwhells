# Feature Specification: Integridade da restauração e promessa de backup

**Feature Branch**: `017-restauracao-integridade`

**Created**: 2026-12-07

**Status**: Implementado (2026-12-10) — 21/21 tarefas; `BackupIntegrityTest`, `RestorationIntegrityTest`, `BackupPromiseTextTest` (artefatos em [plan.md](./plan.md) e [tasks.md](./tasks.md))

**Input**: User description: "### Etapa 3 — Integridade da restauração (AF-04/AF-05/AF-13)

- **Objetivo:** alinhar promessa, backup automático e concorrência. **Problemas:** AF-04, AF-05, AF-13, AF-14. **Módulos:** `:app`, `:core:data`. **Benefícios:** confiança do colecionador. **Dependências:** decisão de produto (G2/G5). **Riscos:** mudar `allowBackup` afeta atualização; exigir emenda. **Esforço:** M. **Testes:** restauração com fotos ausentes/presentes; teste de corrida com `row_version`. **Conclusão:** texto e comportamento consistentes; restauração testada."

## Contexto e problema

A auditoria de 2026-12-04 confirmou quatro problemas ligados à confiança nos dados:

- **AF-05**: a tela Ajustes afirma que “nada do acervo sai do aparelho”, mas o backup
  automático do Android copia banco e preferências — inclusive preços, avaliações, localizações e
  desejos. A política de privacidade é mais precisa, mas a promessa da tela é absoluta.
- **AF-04**: esse mesmo backup automático **não inclui as fotos**. Depois de trocar ou restaurar o
  aparelho, o acervo reaparece com marcadores de “sem foto”. Os relacionamentos continuam íntegros,
  mas a restauração é incompleta e não foi testada nesse cenário.
- **AF-13**: mover, mudar o estado e arquivar um exemplar não verificam a versão do registro. Duas
  escritas concorrentes podem sobrescrever um campo silenciosamente, contrariando o princípio de
  integridade dos dados (I.12).
- **AF-14**: a exclusão total apaga primeiro o banco e depois as fotos. Se a remoção das fotos
  falhar, a pessoa recebe uma mensagem de falha total mesmo com o acervo já apagado, e não há ação
  para concluir apenas as fotos.

O resultado é uma promessa inconsistente com o comportamento e uma restauração que o colecionador
não consegue interpretar. Esta etapa alinha texto, comportamento e testes, sem ampliar o escopo do
backup nem trocar o formato do pacote manual.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Entender exatamente o que volta após restaurar o aparelho (Priority: P1)

O colecionador lê a promessa de privacidade em Ajustes e entende que o aplicativo não envia nada,
mas que o backup automático do sistema pode copiar o catálogo e os dados financeiros — e nunca as
fotos. Ele também encontra um aviso quando o backup manual está vencido ou nunca foi feito, e um
roteiro curto para restaurar o acervo completo, fotos incluídas, pelo pacote manual.

**Why this priority**: sem isso, a pessoa confia em uma restauração que não devolve as fotos e
descobre a perda depois. É o risco prático mais alto da etapa e o que mais afeta a confiança.

**Independent Test**: conferir os textos de Ajustes, da política de privacidade e do roteiro de
restauração; simular “nunca fiz backup” e “backup vencido” e verificar o aviso e o caminho para o
backup manual.

**Acceptance Scenarios**:

1. **Given** um acervo com fotos, finanças e desejos, **When** a pessoa abre Ajustes, **Then** a
   promessa distingue o que o app faz do que o backup do sistema pode copiar e afirma que as fotos
   só são preservadas pelo backup manual.
2. **Given** que nunca houve backup manual, **When** Ajustes ou o Painel é aberto, **Then** um aviso
   visível informa que o backup automático não é completo e oferece o caminho para o backup manual.
3. **Given** um backup manual mais antigo que o intervalo configurado, **When** a pessoa abre
   Ajustes, **Then** o aviso mostra a data do último backup e o caminho para gerar um novo.
4. **Given** que a pessoa quer desativar o backup automático, **When** ela consulta a orientação,
   **Then** encontra o passo correspondente nas configurações do sistema, sem promessa de que o app
   controla essa opção.

---

### User Story 2 - Restaurar com fotos ausentes ou presentes sem perder o acervo (Priority: P2)

Depois de uma restauração do sistema, o colecionador vê o catálogo de volta, com os mesmos
relacionamentos, contagens e valores. As fotos ausentes aparecem como ausentes — com explicação e
caminho para recuperá-las pelo pacote manual — e o app continua utilizável. Quando as fotos estão
presentes, elas são exibidas normalmente; quando o pacote manual é restaurado, as fotos voltam e os
marcadores desaparecem.

**Why this priority**: é a prova de que a restauração é íntegra mesmo incompleta. Sem esse teste, a
AF-04 continua sendo apenas uma suposição.

**Independent Test**: preparar um estado restaurado com banco íntegro e sem imagens; abrir o app e
conferir acervo, relações, contagens, finanças e marcadores de foto; repetir com as imagens
presentes e após restaurar o pacote manual.

**Acceptance Scenarios**:

1. **Given** um banco restaurado e nenhuma foto no armazenamento, **When** o app abre, **Then**
   catálogo, variantes, exemplares, localizações, desejos e finanças mantêm ids, vínculos e valores,
   e cada foto ausente é sinalizada sem erro.
2. **Given** o mesmo banco e as fotos presentes, **When** o app abre, **Then** as fotos são exibidas
   e nenhum marcador de ausência aparece.
3. **Given** um banco restaurado sem fotos, **When** a pessoa restaura o pacote manual completo,
   **Then** as fotos voltam, os marcadores desaparecem e os vínculos continuam os mesmos.
4. **Given** uma restauração interrompida ou inválida, **When** o app abre, **Then** ele não apresenta
   dados parciais como restauração concluída e oferece a recuperação pelo pacote anterior.

---

### User Story 3 - Não perder uma alteração por escrita concorrente (Priority: P3)

O colecionador move um exemplar de local enquanto outra tela altera o estado ou arquiva o mesmo
exemplar. A segunda escrita não sobrescreve silenciosamente a primeira: ela é recusada como
desatualizada, e a pessoa vê que o registro mudou e pode recarregar e repetir a ação.

**Why this priority**: em uso single-user o risco é baixo, mas a inconsistência contraria a regra
de integridade e pode produzir um dado que “volta” sozinho.

**Independent Test**: abrir duas visões do mesmo exemplar, alterar a versão em uma e tentar mover,
mudar estado ou arquivar na outra; conferir a recusa e a ausência de sobrescrita.

**Acceptance Scenarios**:

1. **Given** duas leituras do mesmo exemplar, **When** a primeira altera a localização e a segunda
   tenta alterar o estado com a versão antiga, **Then** a segunda é recusada e o valor da primeira
   permanece.
2. **Given** a mesma situação com arquivamento, **When** a versão está desatualizada, **Then** o
   arquivamento não acontece e o exemplar continua ativo.
3. **Given** uma recusa por versão desatualizada, **When** a pessoa recarrega e repete a ação,
   **Then** a operação conclui normalmente.

---

### User Story 4 - Saber o que foi apagado na exclusão total (Priority: P4)

Ao excluir todos os dados, o colecionador recebe um resultado fiel: ou tudo foi apagado, ou os
dados foram apagados e restaram fotos que podem ser removidas com uma nova tentativa. Ele nunca vê
“falha total” depois de o acervo já ter sido apagado.

**Why this priority**: é um caso de borda, mas a mensagem atual esconde um estado parcial e induz a
repetir uma exclusão que já ocorreu.

**Independent Test**: simular falha na remoção das fotos depois da limpeza do banco; conferir a
mensagem parcial, a ação de tentar novamente apenas as fotos e o resultado final.

**Acceptance Scenarios**:

1. **Given** a limpeza do banco concluída e a remoção das fotos falhando, **When** a operação
   termina, **Then** a mensagem informa que os dados foram apagados e que restam fotos, com ação de
   tentar novamente.
2. **Given** a nova tentativa, **When** a remoção das fotos conclui, **Then** o estado final é
   “tudo apagado” e nenhuma foto permanece.
3. **Given** falha antes de o banco ser apagado, **When** a operação termina, **Then** a mensagem é
   de falha total e nenhum dado é apresentado como apagado.

---

### Edge Cases

- Restauração do sistema com banco presente e **todas** as fotos ausentes; com **algumas** fotos
  ausentes; e com fotos órfãs sem registro correspondente.
- Banco restaurado de versão anterior do app, com migração necessária antes da leitura.
- Backup automático maior que a cota do sistema: o app não pode prometer que houve cópia.
- Backup manual nunca feito, vencido, corrompido ou de outro aparelho.
- Duas operações concorrentes sobre o mesmo exemplar: localização × estado, localização ×
  arquivamento, estado × arquivamento.
- Exclusão total com falha de armazenamento antes da limpeza do banco, durante e depois.
- Tentativa repetida de remover fotos já removidas.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: A tela Ajustes MUST afirmar que o aplicativo não envia dados para servidores próprios e
  que o backup automático do sistema pode copiar o catálogo e os dados financeiros, mas **não as
  fotos**; nenhuma promessa absoluta como “nada sai do aparelho” pode permanecer.
- **FR-002**: A política de privacidade, a tela Ajustes e o material de ajuda MUST usar a mesma
  descrição sobre o que o backup do sistema copia e o que só o pacote manual preserva.
- **FR-003**: O backup automático do sistema MUST continuar disponível e MUST NOT copiar imagens;
  as fotos MUST ser preservadas exclusivamente pelo pacote manual completo.
- **FR-004**: Quando nunca houve backup manual ou o último estiver além do intervalo configurado, o
  app MUST exibir um aviso visível com a data do último backup (ou “nunca”) e um caminho direto para
  gerar o backup manual — **somente enquanto o lembrete estiver habilitado** (intervalo maior que
  zero); intervalo zero suprime o aviso, sem remover a explicação da tela de backup e da política.
- **FR-005**: A orientação ao usuário MUST explicar como desativar ou conferir o backup automático
  nas configurações do sistema, sem afirmar que o app controla essa opção.
- **FR-006**: O app MUST oferecer um roteiro de restauração com os passos para recuperar o acervo
  pelo pacote manual e o que esperar quando apenas o backup do sistema for restaurado.
- **FR-007**: Após uma restauração em que faltem fotos, o app MUST manter ids, vínculos,
  contagens, localizações, desejos e valores financeiros, sinalizar cada foto ausente **em todas as
  superfícies que exibem a foto** (miniaturas de listas, detalhe do exemplar e galeria) e continuar
  utilizável, sem apresentar a restauração como completa.
- **FR-008**: Quando as fotos estiverem presentes, o app MUST exibi-las normalmente; após restaurar
  o pacote manual completo, MUST recuperar as fotos e remover os marcadores de ausência.
- **FR-009**: Uma restauração MUST validar a integridade referencial e os totais antes de apresentar
  o acervo como restaurado; uma restauração inválida MUST ser recusada com caminho de recuperação,
  sem substituir os dados válidos por um estado parcial.
- **FR-010**: Alterações de localização, estado e arquivamento de um exemplar MUST verificar a versão
  lida; se o registro tiver mudado, a escrita MUST ser recusada como desatualizada em vez de
  sobrescrever o valor atual. “Mudança de estado” abrange as transições existentes: conclusão de
  venda ou troca (`SOLD`/`TRADED`) e arquivamento.
- **FR-011**: A recusa por versão desatualizada MUST ser apresentada como conflito recuperável, com
  opção de recarregar e repetir; ela MUST NOT ser silenciosa nem aparentar sucesso.
- **FR-012**: Uma operação que altere mais de um exemplar MUST aplicar a verificação de versão a
  todos os registros afetados e MUST ser atômica: ou todos são alterados, ou nenhum.
- **FR-013**: A exclusão total MUST distinguir três resultados: falha antes de apagar dados; dados
  apagados com fotos pendentes; e exclusão completa. No resultado parcial, MUST oferecer ação para
  tentar remover apenas as fotos.
- **FR-014**: A nova tentativa de remover fotos MUST ser segura e idempotente: fotos já removidas não
  causam erro, e o resultado final MUST informar quando tudo foi apagado.
- **FR-015**: A etapa MUST incluir testes de restauração com fotos ausentes e presentes, de
  integridade após restauração e de concorrência nas três operações; os testes MUST NOT ser
  removidos, ignorados ou afrouxados.
- **FR-016**: A etapa MUST NOT alterar o formato do pacote manual, o esquema do banco de dados, o
  `applicationId` ou a assinatura; qualquer necessidade de migração MUST ser registrada e aprovada
  antes.
- **FR-017**: Os textos de privacidade e restauração MUST citar a limitação do backup automático
  também na primeira explicação de backup — a tela “Backup e restauração” e o material de ajuda —,
  não apenas na política. Não há tela de onboarding nesta etapa.
- **FR-018**: Fotos órfãs (arquivos em `images` sem registro correspondente) MUST ser contadas e
  informadas na auditoria de integridade; esta etapa MUST NOT apagar arquivos órfãos
  automaticamente.

### Key Entities

- **Promessa de backup**: descrição pública do que o app envia, do que o backup do sistema copia e
  do que só o pacote manual preserva; deve ser idêntica em Ajustes, política e ajuda.
- **Estado de backup manual**: última data de backup, intervalo configurado e situação (nunca,
  vencido, em dia); determina o aviso exibido.
- **Restauração**: resultado de aplicar um pacote ou um backup do sistema; contém origem, integridade
  verificada, contagens preservadas e lista de fotos ausentes.
- **Foto ausente**: referência de imagem sem arquivo correspondente; mantém o vínculo com o registro
  e é apresentada como ausência recuperável, não como corrupção.
- **Versão de exemplar**: marcador que acompanha a leitura de um exemplar e permite detectar escrita
  concorrente.
- **Resultado de exclusão total**: um dos três estados (falha, dados apagados com fotos pendentes,
  conclusão), com contagem de fotos restantes e ação de nova tentativa quando aplicável.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: **100%** dos textos que descrevem backup e privacidade (Ajustes, política, tela de
  backup e ajuda) apresentam a mesma promessa, sem expressão absoluta que contradiga o backup do
  sistema.
- **SC-002**: Em uma restauração sem fotos, **100%** dos ids, vínculos, contagens e valores
  financeiros são preservados; **0** tela quebra e **100%** das fotos ausentes são sinalizadas.
- **SC-003**: Com as fotos presentes, **100%** delas são exibidas; após o pacote manual,
  **100%** das fotos voltam e **0** marcador de ausência permanece.
- **SC-004**: Em **100%** das corridas testadas (localização, estado e arquivamento), a escrita
  desatualizada é recusada e **0** valor é sobrescrito silenciosamente.
- **SC-005**: Em **100%** dos cenários de exclusão, a mensagem corresponde ao estado real; no caso
  parcial, a nova tentativa conclui a remoção e o resultado final é “tudo apagado”.
- **SC-006**: A suíte existente continua verde, com **0** migração de esquema, **0** alteração de
  `applicationId` e **0** teste removido, ignorado ou afrouxado.
- **SC-007**: Os testes de restauração e concorrência são executados em **API 26 e API 36** e
  registram os dois resultados.

## Assumptions

- **Decisão de produto (G2/G5)**: o backup automático do sistema permanece **ativado** e restrito a
  banco e preferências, sem imagens; o pacote manual continua sendo o único caminho para preservar
  fotos. Essa escolha mantém a restrição R.6 da Constituição e **não exige emenda**. Desativar o
  backup automático seria uma alternativa, mas reduziria a cobertura de restauração e exigiria
  emenda; fica fora desta spec.
- O aviso de backup reutiliza o intervalo já configurável em Ajustes; não se cria uma segunda
  preferência de frequência. Desligar o lembrete (intervalo 0) suprime o aviso, por escolha
  explícita da pessoa; a limitação do backup automático continua descrita na tela de backup, na
  política e na ajuda.
- A restauração real do Google não é automatizável de ponta a ponta nos testes; o cenário é
  reproduzido sembrando o estado restaurado (banco sem imagens, banco com imagens e fotos órfãs) e o
  roteiro de restauração real é verificado manualmente em aparelho.
- O uso é single-user, mas a verificação de versão é obrigatória porque a Constituição (I.12) não
  abre exceção para uso single-user.
- Não há mudança de escopo do produto, do formato do backup manual nem da política de retenção.
- Um backup automático pode ser descartado pelo sistema por cota ou configuração; o app não promete
  que ele existiu, apenas descreve o que ele copiaria.

## Fora de escopo

- Incluir fotos no backup automático do sistema — na nuvem ou apenas em `device-transfer` — (cota,
  opacidade e dependência do sistema impedem tratá-lo como restauração completa; exigiria emenda à
  R.6).
- Sincronização entre aparelhos ou nuvem própria.
- Alterar o formato, a criptografia ou o conteúdo do pacote manual.
- Corrigir AF-01, AF-02, AF-06, AF-07, AF-08, AF-09, AF-10, AF-11, AF-12, AF-15 ou AF-16.
- Migração de esquema, mudança de `applicationId` ou de assinatura.

## Clarifications

### Session 2026-12-07

- **Q: O backup automático será desativado?** → A: Não nesta etapa. Ele permanece ativado, sem
  fotos, e a promessa passa a descrever essa limitação; desativá-lo exigiria emenda à R.6 e fica
  registrado como alternativa descartada.
- **Q: A concorrência será tratada por documentação ou por verificação?** → A: Por verificação em
  localização, estado e arquivamento, conforme I.12; não se registra exceção.
- **Q: Como testar a restauração do sistema sem conta Google?** → A: Reproduzindo o estado
  restaurado no aparelho (banco e fotos) e mantendo um roteiro manual para a restauração real.
- **Q: O aviso de backup aparece com o lembrete desligado (intervalo 0)?** → A: Não. Desligar o
  lembrete suprime o aviso; a limitação continua explicada na tela de backup, na política e na ajuda.
- **Q: “Mudar o estado” inclui quais operações?** → A: Conclusão de venda/troca (`SOLD`/`TRADED`) e
  arquivamento; o lote de localização permanece coberto por FR-012.
- **Q: Onde o marcador de foto ausente aparece?** → A: Em todas as superfícies que exibem a foto —
  miniaturas de listas, detalhe do exemplar e galeria.
- **Q: O que fazer com fotos órfãs?** → A: Contar e informar na auditoria; nenhuma exclusão
  automática nesta etapa (FR-018).
- **Q: O backup automático poderia levar as fotos, como o pacote manual?** → A: Não. A cota de
  ~25 MB por app, a opacidade do backup do sistema e a dependência de conta/configuração impedem
  tratá-lo como completo; incluir fotos (inclusive só em `device-transfer`) fica fora desta etapa e
  exigiria emenda à R.6. O pacote manual continua sendo o caminho completo.

## Testes e verificação

- Restauração instrumentada: banco sem fotos, banco com fotos e banco com fotos órfãs, em API 26 e
  API 36; conferência de ids, vínculos, contagens, finanças e marcadores.
- Restauração do pacote manual após o cenário sem fotos, provando o retorno das imagens.
- Concorrência: duas leituras do mesmo exemplar e escrita desatualizada em localização, estado e
  arquivamento; recusa e nova tentativa após recarregar.
- Exclusão total: falha antes da limpeza, falha só nas fotos e sucesso; mensagem e nova tentativa.
- Unidade para os textos? A consistência textual é verificada por inspeção e, se já houver teste de
  strings, por asserção existente; não se cria teste frágil de redação.
