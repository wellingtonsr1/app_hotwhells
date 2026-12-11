# Feature Specification: Auditoria e sincronização da documentação e do manual

**Feature Branch**: `020-sincronizar-documentacao`

**Created**: 2026-12-09

**Status**: Implementado (2026-12-10) — 15 achados encerrados (11 corrigidos, 2 históricos, 0 pendentes), 30 de 30 telas conferidas, capítulos do manual reproduzidos no app (§3.4) e estados de carregando/erro catalogados por tela (§3.5); 39/39 tarefas

**Input**: User description: "SPEC — Auditoria, atualização e sincronização da documentação e do manual. Objetivo: revisar e atualizar integralmente a documentação do Diecast Collector com base na implementação real do aplicativo, garantindo consistência entre código-fonte, Constituição, SPECs, planos, documentação técnica, manual e ajuda contextual."

## Contexto e problema

O aplicativo evoluiu por várias etapas — organização, ajustes, busca tolerante, localizações, Lista de desejos, Duplicados, Código de barras — e cada etapa alterou telas, textos e comportamentos. A documentação acompanhou essas mudanças de forma desigual: o manual do usuário, o índice de funcionalidades, os relatórios de validação, as specs e a ajuda embarcada foram escritos em momentos diferentes e nem sempre descrevem o que o aplicativo faz hoje.

O risco é o colecionador seguir um passo do manual que não existe mais, a ajuda contextual apontar para um elemento que mudou de lugar, uma spec registrar como pendente algo já entregue ou um requisito aprovado ser silenciosamente contrariado por uma descrição desatualizada. Como a documentação é usada para validar o produto e orientar as próximas etapas, uma divergência não é apenas texto velho: é uma decisão tomada sobre informação errada.

Esta spec trata da auditoria e da sincronização documental. Ela não altera o comportamento do aplicativo; altera o que se afirma sobre ele.

## Clarifications

### Session 2026-12-09

- Q: A auditoria deve reescrever também os documentos históricos (relatórios de auditoria e validação antigos) ou apenas contextualizá-los? → A: Reescrever também os documentos históricos, para refletirem o app atual.
- Q: Quantas capturas de tela devem ser refeitas no manual? → A: Somente as capturas de telas que mudaram, validadas contra a versão auditada.
- Q: Onde deve ficar o relatório final da auditoria? → A: Em `docs/auditoria-documentacao-<data>.md`, com link na spec 020.
- Q: O que conta como “tela principal” para exigir tópico de ajuda e cobertura no inventário? → A: Toda tela alcançável pelo usuário, incluindo detalhes, formulários e subfluxos.
- Q: Ao reescrever documentos históricos, os achados originais devem ser preservados com status atualizado? → A: Substituir integralmente o conteúdo histórico pela descrição atual do app.

## Proposta de mudança de decisão — 2026-12-10 (FR-021)

**Status**: **aprovada em 2026-12-10**. Vale, desde a aprovação, a redação abaixo: nota de estado
atual datada, com links, preservando as medições originais. A FR-021 e a FR-022 são atendidas
assim, sem substituir os textos de `docs/validacao.md` e `docs/auditoria-geral-2026-12-04.md`.
AD-006 e AD-007 foram encerrados como `histórico` no relatório de 2026-12-10, e a revalidação
de fontes 200% foi executada (`validacao.md` §0).

**Pedido**: manter `docs/validacao.md` e `docs/auditoria-geral-2026-12-04.md` como registros
históricos datados, com nota de estado atual no topo e link para as specs que mudaram o app, em
vez de substituir o conteúdo. Revoga-se, se aprovada, apenas a parte «substituir integralmente»
da clarificação de 2026-12-09; o restante (capturas, relatório em `docs/`, cobertura de toda
tela) não muda.

**Motivo**:

1. Os dois documentos são, em boa parte, **medições** (`e925c98` e `3be3215`: 51/68/235 testes
   instrumentados, lint, abertura fria, APKs, cenários em 200%). Reescrever para o estado atual
   exigiria reexecutar tudo; sem reexecução, o texto novo afirmaria números não medidos e
   violaria o Artigo V.1 da Constituição.
2. Parte do conteúdo **não é reproduzível por agente**: SC-011 exige uso real de usuários,
   TalkBack exige leitor de tela no aparelho e a rolagem do macrobenchmark falha no
   `swiftshader` (`Observed no renderthread slices`).
3. O texto atual é a **única baseline registrada** de vários números (1.552 ms de abertura,
   235/235, 26 casos de aparência, 48 capturas). A substituição apagaria a referência usada
   pelas specs 003, 005 e 006.
4. A nota de estado atual já resolve a contradição que gerou AD-006/AD-007: o leitor sabe que
   o texto descreve 2026-11-20/2026-12-04 e onde está o estado vigente.

**O que muda se aprovada**: FR-021 e FR-022 passam a exigir «nota de estado atual datada, com
links, preservando as medições originais»; AD-006 e AD-007 encerram como `histórico` com
motivo, no relatório de 2026-12-10; `research.md` R-05, contrato §6/§7, checklist e `tasks.md`
são ajustados para a nova redação.

**Custo da alternativa (reescrita integral)**: suíte instrumentada completa (~18 min), lint,
release, 10 aberturas frias, macrobenchmark, análise de `screenrecord`, 14 cenários em fonte
200%, TalkBack, 30 telas com captura — e SC-011 continua impossível sem usuários. Entrega:
dois documentos reescritos e a baseline antiga perdida.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Auditar a documentação contra o aplicativo real (Priority: P1)

Como responsável pelo produto, quero comparar cada tela e comportamento entregue com o que Constituição, specs, planos, documentação técnica, manual e ajuda contextual afirmam, para saber exatamente onde a documentação diverge antes de corrigi-la.

**Why this priority**: Sem um inventário confiável de divergências, a atualização vira reescrita parcial e volta a envelhecer. A auditoria é a base de todo o restante.

**Independent Test**: Percorrer as telas do aplicativo instalado e confrontá-las com o manual, o índice de funcionalidades e os tópicos de ajuda, produzindo uma lista de achados classificados (desatualizado, ausente, obsoleto, contraditório, correto) com evidência de cada um.

**Acceptance Scenarios**:

1. **Given** o conjunto de telas e fluxos entregues, **When** a auditoria é executada, **Then** cada tela aparece no inventário com o status de sua documentação (coberta, divergente ou ausente).
2. **Given** uma afirmação do manual que não corresponde ao aplicativo, **When** o achado é registrado, **Then** ele indica o trecho, a tela ou comportamento real e a evidência usada para a conclusão.
3. **Given** um requisito aprovado em spec anterior, **When** a documentação é comparada, **Then** a auditoria distingue requisito não implementado de requisito implementado com descrição desatualizada.
4. **Given** uma tela sem qualquer menção no manual ou na ajuda, **When** o inventário é concluído, **Then** a ausência é registrada como achado, e não tratada como cobertura presumida.

---

### User Story 2 - Atualizar o manual do usuário fielmente ao que existe hoje (Priority: P1)

Como colecionador, quero que o manual descreva exatamente os caminhos, botões e mensagens que encontro no aplicativo, para conseguir concluir as tarefas sem descobrir sozinho que o texto está errado.

**Why this priority**: O manual é a referência de uso do produto. Uma instrução incorreta bloqueia a tarefa do usuário e gera suporte desnecessário.

**Independent Test**: Escolher tarefas do manual, executá-las no aplicativo instalado e confirmar que nomes de tela, ações, ordem dos passos e resultados descritos correspondem ao que aparece.

**Acceptance Scenarios**:

1. **Given** uma tela cujo título, ações ou textos mudaram, **When** o manual é atualizado, **Then** nomes de tela, botões, campos e mensagens passam a coincidir com a interface atual.
2. **Given** uma funcionalidade entregue depois da última revisão do manual, **When** a atualização é concluída, **Then** ela aparece no índice de funcionalidades e no capítulo correspondente.
3. **Given** uma funcionalidade removida ou substituída, **When** o manual é revisado, **Then** a descrição antiga é removida ou marcada como histórica, sem deixar instruções executáveis que já não funcionam.
4. **Given** uma captura de tela desatualizada, **When** o capítulo é publicado, **Then** a imagem corresponde à interface atual e tem texto alternativo que descreve a mesma ação.
5. **Given** a conclusão da atualização, **When** o manual é consultado, **Then** cada tarefa descrita pode ser reproduzida no aplicativo sem passos ausentes.

---

### User Story 3 - Sincronizar a ajuda contextual com cada tela (Priority: P2)

Como usuário que abre a ajuda a partir de uma tela, quero receber orientação sobre os elementos que estão naquela tela, para não ser levado a procurar botões ou seções que não existem mais.

**Why this priority**: A ajuda contextual perde utilidade quando aponta para elementos obsoletos; a correção depende da auditoria, mas pode ser entregue depois do manual.

**Independent Test**: Abrir a ajuda em cada tela principal e conferir se os tópicos, nomes de ação e caminhos citados correspondem aos elementos visíveis e às rotas existentes.

**Acceptance Scenarios**:

1. **Given** uma tela com ajuda contextual, **When** o tópico é aberto, **Then** os elementos citados existem na tela e com o mesmo nome exibido.
2. **Given** uma tela nova ou reorganizada, **When** a ajuda é revisada, **Then** ela passa a ter um tópico alcançável a partir da própria tela.
3. **Given** um tópico que descreve um fluxo, **When** o fluxo é seguido, **Then** todos os passos citados continuam disponíveis e na mesma ordem.
4. **Given** uma tela sem ajuda aplicável, **When** a ausência é registrada, **Then** a decisão de não criar tópico fica explícita, em vez de ser confundida com esquecimento.

---

### User Story 4 - Manter rastreabilidade e evitar reincidência (Priority: P3)

Como mantenedor, quero que cada afirmação relevante da documentação esteja ligada a uma tela, requisito ou teste, para que a próxima mudança saiba o que precisa ser atualizado e a auditoria não precise recomeçar do zero.

**Why this priority**: É o mecanismo que mantém a documentação sincronizada depois desta entrega; sem ele, o problema volta na próxima funcionalidade.

**Independent Test**: Partir de uma tela alterada e verificar se é possível localizar, pelos registros da auditoria, quais capítulos do manual, tópicos de ajuda, requisitos e evidências de teste precisam ser revistos.

**Acceptance Scenarios**:

1. **Given** uma tela alterada, **When** o mantenedor consulta o mapa de rastreabilidade, **Then** encontra os documentos e tópicos afetados.
2. **Given** um achado corrigido, **When** o relatório de auditoria é encerrado, **Then** ele registra a correção e a evidência que comprova a nova descrição.
3. **Given** um achado ainda não corrigido, **When** o relatório é publicado, **Then** ele permanece listado com impacto e pendência, sem ser apresentado como concluído.
4. **Given** uma mudança futura de requisito, **When** ela for aprovada, **Then** o fluxo de documentação indica quais artefatos devem ser atualizados no mesmo ciclo.

---

### Edge Cases

- Tela existe no código mas está inacessível na navegação: a auditoria registra a divergência e não documenta como se estivesse disponível.
- Manual descreve versão anterior de uma tela que ainda existe, mas com ações diferentes: a descrição é corrigida, preservando o requisito aprovado que continua válido.
- Ajuda contextual cita nome antigo de botão que mudou apenas de rótulo: o texto é ajustado ao rótulo atual, sem alterar o comportamento.
- Captura de tela mostra dados de exemplo que não existem mais: a imagem é refeita com dados reais ou marcada como ilustrativa.
- Documento afirma um requisito que a Constituição proíbe: prevalece a Constituição e o achado é classificado como contradição, não como simples desatualização.
- Funcionalidade documentada como pendente já foi entregue: o status é corrigido e a evidência de entrega é anexada.
- Funcionalidade documentada como entregue não tem implementação: o texto é corrigido e a lacuna é registrada como pendência de produto, não escondida na documentação.
- Duas fontes descrevem a mesma tela com termos diferentes: a auditoria aponta a divergência e define o termo único a ser usado.
- Documento histórico, como relatório de auditoria antigo, é reescrito para o estado atual; se um achado original deixar de existir, o texto substituído não pode ser confundido com um achado ainda aberto.
- Acesso à tela depende de dados ou permissões que o ambiente de auditoria não possui: a limitação é registrada e a cobertura é marcada como parcial, não como aprovada.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: A auditoria MUST manter um inventário de todas as telas alcançáveis pelo usuário — incluindo detalhes, formulários e subfluxos — e dos fluxos entregues, com o status da documentação correspondente em cada fonte (Constituição, specs, planos, documentação técnica, manual e ajuda contextual).
- **FR-002**: Cada achado MUST ser classificado como desatualizado, ausente, obsoleto, contraditório ou correto, com trecho afetado, comportamento real observado e evidência utilizada.
- **FR-003**: A auditoria MUST distinguir requisito aprovado não implementado de requisito implementado cuja descrição está desatualizada.
- **FR-004**: A documentação MUST descrever apenas telas, ações, campos e mensagens alcançáveis na versão auditada do aplicativo.
- **FR-005**: O manual MUST ser atualizado por capítulo, cobrindo todas as funcionalidades entregues e removendo instruções que já não funcionam.
- **FR-006**: O índice de funcionalidades MUST refletir o mesmo conjunto de funcionalidades do manual, sem entradas órfãs em nenhum dos dois.
- **FR-007**: As capturas de tela do manual MUST corresponder à interface atual; uma captura MUST ser refeita sempre que a tela que ela mostra tiver mudado, e capturas mantidas MUST ser validadas contra a versão auditada.
- **FR-008**: Toda imagem do manual MUST ter texto alternativo que descreva a ação ou o estado mostrado.
- **FR-009**: A ajuda contextual MUST citar apenas elementos existentes na tela de origem, com os nomes exibidos no aplicativo.
- **FR-010**: Cada tela alcançável pelo usuário MUST ter um tópico de ajuda alcançável a partir dela, ou uma decisão registrada de que não se aplica; telas de detalhe, formulários e subfluxos seguem a mesma regra.
- **FR-011**: Termos de interface, nomes de entidades e nomes do produto MUST ser usados de forma idêntica entre aplicativo, manual, ajuda e documentação técnica.
- **FR-012**: A atualização MUST preservar as decisões e requisitos aprovados como conteúdo vigente; qualquer mudança de requisito MUST passar pelo registro de governança da Constituição, sem ser introduzida como correção documental.
- **FR-013**: A auditoria MUST produzir um relatório datado em `docs/auditoria-documentacao-<data>.md`, com escopo, fontes consultadas, achados, correções realizadas, evidências e pendências, e a spec 020 MUST apontar para esse arquivo.
- **FR-014**: O relatório MUST registrar limitações de cobertura, incluindo telas não acessadas ou comportamentos não reproduzidos, sem apresentá-los como verificados.
- **FR-015**: A documentação técnica MUST apontar para as specs e decisões que explicam o comportamento descrito, evitando duplicar conteúdo sem referência.
- **FR-016**: O mapa de rastreabilidade MUST ligar cada tela às fontes que a descrevem e às evidências de teste que comprovam seu comportamento.
- **FR-017**: O processo de atualização MUST indicar, para cada mudança futura relevante, quais artefatos documentais precisam ser revistos no mesmo ciclo.
- **FR-018**: A revisão MUST registrar o estado final de cada achado como corrigido, aceito como histórico ou pendente, sem deixar itens sem classificação.
- **FR-019**: A documentação MUST permanecer integralmente em português brasileiro, com identificadores técnicos preservados no idioma definido pela Constituição.
- **FR-020**: A entrega MUST ser verificável por reprodução: qualquer passo documentado pode ser executado na versão auditada e produz o resultado descrito.
- **FR-021**: Os documentos históricos de auditoria e validação MUST ser reescritos para descrever o estado atual do aplicativo, substituindo integralmente o conteúdo anterior em vez de manter versões antigas lado a lado.
- **FR-022**: A reescrita MUST manter ligação com as specs e decisões de governança que explicam o estado atual, para que a substituição do conteúdo não elimine a rastreabilidade.

### Key Entities

- **Tela**: unidade de interface auditada, identificada por título, rota de acesso e funcionalidade principal.
- **Fluxo**: sequência de telas e ações que conclui uma tarefa do usuário.
- **Artefato documental**: Constituição, spec, plano, documentação técnica, capítulo do manual, índice, tópico de ajuda ou relatório.
- **Achado**: divergência ou confirmação de conformidade, com classificação, trecho, evidência e impacto.
- **Evidência**: tela observada, teste executado, captura atualizada ou trecho de código que sustenta o achado.
- **Tópico de ajuda**: conteúdo contextual associado a uma tela ou elemento, com caminho de acesso e elementos citados.
- **Mapa de rastreabilidade**: ligação entre tela, requisito, artefato documental e evidência.
- **Pendência**: achado não corrigido nesta entrega, com motivo, impacto e condição para conclusão.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% das telas e fluxos entregues aparecem no inventário da auditoria, cada um com status documental explícito.
- **SC-002**: 100% dos achados são classificados, evidenciados e encerrados como corrigidos, históricos ou pendentes.
- **SC-003**: Nenhuma afirmação do manual descreve ação, botão ou mensagem inexistente na versão auditada; a verificação por reprodução não encontra instruções quebradas.
- **SC-004**: 100% das funcionalidades entregues constam simultaneamente no índice de funcionalidades e no capítulo correspondente do manual.
- **SC-005**: 100% das telas alcançáveis pelo usuário — incluindo detalhes, formulários e subfluxos — têm tópico de ajuda alcançável ou decisão registrada de ausência aplicável.
- **SC-006**: Nenhum termo de interface ou nome do produto diverge entre aplicativo, manual, ajuda e documentação técnica nas telas revisadas.
- **SC-007**: Todas as imagens do manual revisado têm texto alternativo e correspondem à interface atual, com capturas refeitas para 100% das telas que mudaram.
- **SC-008**: 100% das decisões e requisitos aprovados permanecem preservados; toda mudança de requisito tem registro de governança.
- **SC-009**: O relatório final permite, a partir de uma tela alterada, localizar em até uma consulta os documentos e testes afetados.
- **SC-010**: A auditoria declara explicitamente a cobertura alcançada e as limitações, sem apresentar tela não verificada como conforme.

## Assumptions

- A versão auditada é o aplicativo construído a partir do código atual da branch principal, com dados de exemplo representativos do uso real.
- A Constituição permanece como autoridade máxima; em caso de conflito, a documentação é corrigida, não a Constituição.
- Requisitos aprovados em specs anteriores continuam válidos, salvo decisão de governança registrada.
- Documentos históricos de auditoria e validação mantêm o texto original com nota de estado atual datada e links (FR-021 aprovada em 2026-12-10), preservando as medições e a ligação com specs e decisões de governança.
- O manual, o índice e a ajuda contextual são mantidos em português brasileiro e usam os mesmos nomes de tela do aplicativo.
- Apenas as capturas de telas que mudaram são refeitas; as demais são validadas e mantidas, e dados pessoais ou de coleções reais não são usados.
- A entrega desta spec é documental e não altera o comportamento do aplicativo; eventuais lacunas de produto são registradas como pendências separadas.
- O trabalho é executado em etapas por fonte documental, priorizando manual e ajuda contextual por serem os artefatos consultados pelo usuário final.

## Implementation status (2026-12-10)

**Relatório da auditoria**: [docs/auditoria-documentacao-2026-12-10.md](../../docs/auditoria-documentacao-2026-12-10.md)

Versão auditada: 0.1.0 (versionCode 1), commit `3be3215`. Executado:

- inventário de 30 destinos a partir de `:app:manualRoutes`, com capítulo, tópico de ajuda e
  figuras (FR-001, FR-016);
- 15 achados classificados com evidência e estado final: 11 corrigidos (AD-001 a AD-005 e
  AD-008 a AD-015), 2 históricos (AD-006 e AD-007, com a FR-021 aprovada) e 2 confirmações
  (AD-010, AD-011); nenhuma pendência aberta (FR-002, FR-018);
- 83 referências de imagem sobre 68 capturas, 0 ausente e 0 sem texto alternativo; 0 captura
  órfã (FR-007, FR-008);
- pacote de ajuda regenerado e conferido: `manualgen: 35 tópicos, 67 figuras (0 ausentes)` e
  `verifyManualHelp` com hash `37b017b5…b8e884e` no commit `b829257` (FR-009, FR-010);
- `:app:assembleDebug` (54.654.244 B) e `:app:assembleRelease` (21.080.623 B) sem falha, recompilados após AD-015 com a ajuda embarcada conferida em `assets/manual/`;
- `:app:connectedDebugAndroidTest` com as classes de ajuda e das telas alteradas no emulador
  `hw_test` (API 36): 66 testes, 0 ignorados, 0 falhas, `BUILD SUCCESSFUL in 7m 23s`
  (FR-009);
- conferência por reprodução (FR-020, SC-003): caminhada vazia + semeada do
  `ResponsiveCapturesTest` no `hw_test`, 30 de 30 telas abertas e conferidas por captura
  (37 PNGs, 0 imagem quebrada), relatório §3.1;
- PDF do manual regerado do Markdown com WeasyPrint 70.0 (136 páginas, 8.198.749 B);
- estados de carregando e erro catalogados nas 30 telas, com spinner do Painel e validação do
  cadastro inicial capturados (relatório §3.5, `docs/capturas-t024/`).

Fechamento em 2026-12-10: P-01, P-02 e P-03 fechadas (30 telas conferidas por captura; O-01
não se reproduz no app; aviso de duplicado em `plurals`); AD-013 fechada (1 falha de teste
corrigida, 5 de ambiente JVM); a revalidação em fonte 200% reprovou na primeira medição
(AD-014), foi corrigida e passou (`OK (68 tests)` em `font_scale 2.0`); `validacao.md` e
`auditoria-geral-2026-12-04.md` receberam a medição vigente com a FR-021 aprovada. FR-020 e
SC-003 ficam atendidos na classe compacta; média, expandida, paisagem e TalkBack não foram
reconferidos nesta data. T024 foi executada em 10/12/2026 (11 capítulos reproduzidos pela UI,
relatório §3.4) e T005 foi concluída com a matriz de estados por tela (relatório §3.5). A
validação do cadastro inicial revelou a divergência de mensagem do capítulo 8, corrigida em
AD-015 e acompanhada da regeneração da ajuda e do PDF. As limitações restantes (captura dos
textos de carregando das listas e indução dos painéis de falha de E/S) estão declaradas no
relatório §10.
