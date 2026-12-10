# Feature Specification: Reorganização da tela Ajustes em grupos funcionais

**Feature Branch**: `018-reorganizar-ajustes`

**Created**: 2026-12-08

**Status**: Implementado (2026-12-10) — 20/20 tarefas; `SettingsGroupingDeviceTest` e capturas `c-ajustes` · aprovação formal não registrada

**Input**: Descrição do usuário: reorganizar a tela Ajustes em quatro grupos funcionais
(Dados e backup; Organização da coleção; Importação e relatórios; Ajuda, privacidade e
informações), preservando todos os cartões, textos, ações e destinos existentes.

## Clarifications

### Session 2026-12-08

- Q: Quando o aviso de backup pendente ou o aviso de fotos ausentes estiverem visíveis, em que posição eles devem aparecer dentro do grupo "Dados e backup"? → A: Depois dos três cartões, antes do texto informativo.
- Q: Os títulos dos quatro grupos devem ser anunciados pelo leitor de tela como cabeçalhos de seção? → A: Sim, os quatro títulos são cabeçalhos de seção.
- Q: A seção de Aparência deve ter um título de seção acima do cartão ou apenas o cartão sozinho no topo? → A: Apenas o cartão Aparência no topo, sem título de seção. **(Revisto pela emenda de 2026-12-09: Aparência passa a ter cabeçalho de grupo e o cartão se chama «Esquema de cores».)**

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Encontrar backup, lembrete e dados no mesmo grupo (Priority: P1)

Um colecionador abre Ajustes para cuidar da segurança do acervo e encontra, juntos e na
ordem previsível, **Backup e restauração**, **Lembrete de backup** e **Dados da coleção**.
Logo abaixo dos três cartões, lê a explicação sobre armazenamento local e backup automático
do Android sem confundi-la com uma ação.

**Why this priority**: backup é a tarefa de maior consequência da tela; agrupar as três
ações e a explicação reduz o risco de o usuário achar que o backup do sistema preserva as
fotos.

**Independent Test**: abrir Ajustes e conferir que o grupo existe com os três cartões na
ordem definida e o texto informativo ao final, sem que o texto pareça clicável.

**Acceptance Scenarios**:

1. **Given** Ajustes aberto, **When** o usuário percorre o primeiro grupo, **Then** vê
   "Backup e restauração", "Lembrete de backup" e "Dados da coleção", nessa ordem.
2. **Given** o primeiro grupo visível, **When** o usuário toca em qualquer um dos três
   cartões, **Then** chega à mesma funcionalidade de hoje.
3. **Given** o primeiro grupo visível, **When** o usuário lê o bloco após os cartões,
   **Then** encontra o texto original completo e não o percebe como botão ou cartão.

---

### User Story 2 - Separar organização, importação e relatórios (Priority: P2)

Um colecionador procura onde guardar exemplares ou trazer dados de fora e encontra
**Localizações** em "Organização da coleção" e, em "Importação e relatórios",
**Importar planilha** seguido de **Relatórios**.

**Why this priority**: são tarefas de manutenção do acervo que hoje competem visualmente
com backup e ajuda; separá-las encurta a busca.

**Independent Test**: abrir Ajustes, localizar os dois grupos e executar cada destino.

**Acceptance Scenarios**:

1. **Given** Ajustes aberto, **When** o usuário procura localizações, **Then** encontra o
   cartão no grupo "Organização da coleção".
2. **Given** o grupo de importação e relatórios, **When** o usuário toca em "Importar
   planilha" ou "Relatórios", **Then** chega à tela correspondente sem mudança de fluxo.
3. **Given** o grupo de importação e relatórios, **When** comparado à ordem especificada,
   **Then** "Importar planilha" aparece antes de "Relatórios".

---

### User Story 3 - Encontrar ajuda, privacidade e informações (Priority: P3)

Um colecionador quer entender o app ou consultar a política e encontra **Ajuda e Manual**,
**Política de privacidade** e **Sobre o app** no mesmo grupo, na ordem definida.

**Why this priority**: são destinos de leitura e suporte; agrupá-los libera os grupos
anteriores para as tarefas operacionais.

**Independent Test**: abrir Ajustes, localizar o grupo e executar os quatro cartões
(Diagnóstico, Ajuda e Manual, Política de privacidade e Sobre o app).

**Acceptance Scenarios**:

1. **Given** Ajustes aberto, **When** o usuário percorre o último grupo, **Then** vê
   "Diagnóstico", "Ajuda e Manual", "Política de privacidade" e "Sobre o app", nessa
   ordem.
2. **Given** o último grupo, **When** o usuário toca em cada cartão, **Then** o diagnóstico,
   o manual, a política e as informações técnicas abrem como hoje.
3. **Given** Ajustes aberto, **When** o usuário olha o topo da tela, **Then** encontra
   "Aparência" antes do grupo "Dados e backup", com as mesmas opções de tema.

---

### Edge Cases

- Lembrete de backup desligado (intervalo 0): o cartão de lembrete e o aviso de backup
  condicional seguem o comportamento atual, sem quebrar a ordem do grupo.
- Aviso de backup pendente e aviso de restauração incompleta visíveis: ambos continuam
  aparecendo depois dos três cartões e antes do texto informativo, sem deslocar os cartões
  para fora do grupo de backup.
- Fonte do sistema em 200% e largura compacta (a partir de 360 dp): títulos de grupo,
  cartões e texto informativo quebram linha sem corte, sobreposição ou rolagem horizontal.
- Tablet, dobrável e paisagem: a coluna de leitura mantém a largura e o alinhamento atuais.
- Tema claro e escuro: títulos de seção, cartões e texto informativo preservam contraste.
- Texto informativo longo: permanece legível e associado ao primeiro grupo, sem virar
  elemento interativo.
- Um cartão falha ao abrir: o comportamento de erro existente é preservado; a reorganização
  não introduz novos caminhos.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: A tela Ajustes MUST manter todos os destinos e cartões existentes hoje:
  Ajuda e Manual, Lembrete de backup, Localizações, Backup e restauração, Relatórios,
  Importar planilha, Dados da coleção, Sobre o app e Política de privacidade, além dos
  avisos condicionais de backup e de fotos ausentes e do texto informativo.
- **FR-002**: A tela MUST organizar o conteúdo em quatro grupos com títulos próprios, na
  ordem: "Dados e backup", "Organização da coleção", "Importação e relatórios",
  "Ajuda, privacidade e informações", mantendo **Aparência** em seção própria antes do
  primeiro grupo.
- **FR-003**: O grupo "Dados e backup" MUST apresentar, nesta ordem, "Backup e
  restauração", "Lembrete de backup" e "Dados da coleção" e, depois dos três cartões, o
  texto informativo sobre armazenamento local e backup automático.
- **FR-004**: O texto informativo MUST ser exibido integralmente, sem resumo ou alteração
  de sentido: "Este app não envia dados para servidores próprios. O backup automático do
  Android pode copiar o catálogo e os dados financeiros, mas não as fotos: só o pacote
  manual preserva tudo. Para desativar o backup automático, use as configurações do
  sistema — o app não controla essa opção."
- **FR-005**: O texto informativo MUST NOT ser botão, cartão ou elemento clicável, e MUST
  permitir quebra automática de linha e adaptação à largura da tela.
- **FR-006**: O grupo "Organização da coleção" MUST conter "Localizações".
- **FR-007**: O grupo "Importação e relatórios" MUST conter "Importar planilha" antes de
  "Relatórios".
- **FR-008**: O grupo "Ajuda, privacidade e informações" MUST conter "Diagnóstico",
  "Ajuda e Manual", "Política de privacidade" e "Sobre o app", nessa ordem.
- **FR-009**: Os títulos dos grupos MUST ser visualmente discretos, distintos dos títulos
  dos cartões, não interativos, sem aparência de cartão e anunciados pelo leitor de tela
  como cabeçalhos de seção.
- **FR-010**: Cada cartão MUST manter título, descrição, ícone quando já aplicável e área
  de toque adequada; os cartões navegáveis MUST abrir o mesmo destino de hoje e os cartões
  de conteúdo (Aparência e Diagnóstico) MUST manter as mesmas ações de hoje.
- **FR-011**: A tela MUST continuar exibindo a seção **Aparência** no topo, **antes** do
  grupo "Dados e backup", com cabeçalho de grupo próprio e o cartão **«Esquema de cores»**
  logo abaixo (emenda de 2026-12-09), e **Diagnóstico** como primeiro cartão do grupo
  "Ajuda, privacidade e informações".
- **FR-012**: Os avisos condicionais de backup pendente e de restauração incompleta MUST
  permanecer visíveis quando suas condições existirem e MUST aparecer dentro do grupo
  "Dados e backup", depois dos três cartões e antes do texto informativo.
- **FR-013**: Todos os textos de cartão e de ajuda existentes MUST ser preservados; a
  reorganização não altera conteúdo, apenas posição e agrupamento.
- **FR-014**: A tela MUST manter rolagem vertical natural, sem rolagem horizontal
  indevida, cortes ou sobreposições em retrato e paisagem.
- **FR-015**: A tela MUST preservar a identidade visual atual (paleta, tipografia,
  formato dos cartões e estados) nos temas claro e escuro.
- **FR-016**: A barra de navegação inferior MUST permanecer inalterada em itens, ícones,
  rótulos, estados e destinos.
- **FR-017**: A reorganização MUST NOT alterar banco de dados, persistência, formatos de
  arquivo, permissões, validações, regras de negócio ou processamento de backup,
  restauração, exportação, exclusão, localizações, importação e relatórios.
- **FR-018**: A tela MUST continuar acessível: áreas de toque com pelo menos 48 dp,
  identificação acessível dos elementos interativos e contraste adequado nos dois temas.
- **FR-019**: A navegação por foco MUST seguir a ordem visual: teclado externo e D-pad
  alcançam todos os cartões e controles na sequência em que aparecem, os títulos de grupo
  não recebem foco, o indicador de foco é visível e nenhum elemento prende o foco.

### Key Entities

- **Grupo de Ajustes**: seção visual com título discreto e sequência ordenada de cartões.
- **Cartão de Ajustes**: item interativo com título, descrição, destino e, quando
  aplicável, ícone.
- **Bloco informativo**: texto não interativo que complementa o grupo "Dados e backup".
- **Aviso condicional**: cartão informativo exibido apenas quando o backup está vencido ou
  há fotos ausentes.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% dos elementos existentes na tela Ajustes continuam presentes após a
  reorganização (9 cartões navegáveis, Aparência, Diagnóstico, 2 avisos condicionais e 1
  texto informativo).
- **SC-002**: os 4 grupos aparecem exatamente na ordem especificada e agrupam 100% dos
  cartões indicados.
- **SC-003**: o texto informativo aparece após os três cartões do primeiro grupo com 100%
  do conteúdo original preservado.
- **SC-004**: cada um dos 9 cartões abre o mesmo destino de antes da mudança, sem regressão
  de fluxo.
- **SC-005**: a suíte existente de testes de Ajustes, navegação e responsividade termina
  com 0 falhas e 0 testes removidos ou ignorados.
- **SC-006**: em larguras compacta e média/expandida, retrato e paisagem, nenhuma tela
  apresenta corte, sobreposição ou rolagem horizontal.
- **SC-007**: com fonte do sistema em 200%, todos os títulos, descrições e o texto
  informativo permanecem legíveis e os alvos de toque continuam com pelo menos 48 dp.
- **SC-008**: nos temas claro e escuro, todos os textos e títulos atendem ao contraste
  mínimo de acessibilidade adotado pelo app.
- **SC-009**: em janela compacta de 411×914 dp, o título do último grupo ("Ajuda,
  privacidade e informações") aparece a no máximo 1.828 dp do topo da coluna (duas alturas
  de tela), verificado no teste de responsividade.
- **SC-010**: o leitor de tela identifica os 4 títulos de grupo como cabeçalhos de seção e
  permite navegar entre eles.
- **SC-011**: por teclado/D-pad, o foco percorre os 11 cartões e o botão de exportar do
  Diagnóstico na ordem visual, sem armadilhas, com indicador visível nos temas claro e
  escuro; ao fechar o diálogo do lembrete, o foco volta ao cartão de origem.

## Assumptions

- A ordem dos cartões dentro de cada grupo é a definida nesta especificação; os avisos
  condicionais ficam depois dos três cartões do primeiro grupo e antes do texto informativo.
- As descrições dos cartões e o texto informativo são os já existentes no produto; a
  descrição "Manual completo, busca e ajuda por tela — funciona offline" permanece
  integral.
- "Lembrete de backup — A cada 7 dias · em dia" descreve o indicador dinâmico atual; o
  texto continua variando conforme o último backup e o intervalo escolhido.
- A introdução de ícones novos só ocorre se o padrão atual de cartões já os suportar; não
  é objetivo desta spec redesenhar os cartões.
- A tela continua dentro da aba Ajustes, sem nova rota de navegação principal.
- Decisão registrada (revista pela emenda de 2026-12-09): Aparência permanece no topo,
  antes de "Dados e backup", com cabeçalho de grupo e o cartão «Esquema de cores»;
  Diagnóstico passa a ser o primeiro cartão de "Ajuda, privacidade e informações". Nenhuma
  das duas funcionalidades é removida ou alterada.
- Não há mudança de dados, migração de banco ou alteração de pacotes de backup nesta
  entrega.

## Emenda visual — 2026-12-08

Decisão posterior à implementação inicial, aprovada pelo usuário: manter o agrupamento da
spec e adotar a linguagem visual de cartão único por grupo.

- Cada grupo é **um cartão** com linhas separadas por divisória (em vez de um cartão por
  opção).
- Cabeçalhos ganham **ícone e cor de acento por grupo**; o texto continua `heading()` e não
  clicável. As cores são escolhidas por tema para manter contraste ≥ 4,5:1 (medições em
  `docs/validacao.md`).
- Linhas de navegação mostram **chevron**; linhas que abrem diálogo (Lembrete) e o bloco de
  Diagnóstico não mostram.
- **Preservados**: Aparência no topo, Diagnóstico como primeiro item do grupo 4, avisos
  condicionais depois das três linhas de backup e texto informativo ao final do grupo 1.
- Nenhum texto, callback, destino ou regra de negócio muda; FR-001–FR-019 continuam válidos.

## Emenda visual — 2026-12-09: Aparência com cabeçalho de grupo

Decisão posterior, aprovada pelo usuário: a seção de tema deixa de ser um cartão solto no
início da tela e passa a seguir a linguagem dos demais grupos.

- **Aparência** vira cabeçalho de grupo, fora do cartão, com ícone e cor de acento próprios
  (`GroupAccent.APPEARANCE`), igual aos quatro cabeçalhos já existentes.
- O cartão em si passa a se chamar **«Esquema de cores»** (novo recurso
  `settings_appearance_color_scheme`), com o mesmo subtítulo e as mesmas opções Sistema,
  Claro e Escuro.
- Continua sem rota nova, sem mudança de preferência, de texto de opção ou de callback.
- FR-011 passa a valer nesta forma. As demais decisões e requisitos não mudam.
- Evidência: `AppearanceSettingsTest`, `SettingsGroupingDeviceTest` e `RenderedContrastTest`
  executados no emulador em 2026-12-09 (15 testes, 0 falhas).
