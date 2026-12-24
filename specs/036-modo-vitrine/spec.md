# Feature Specification: Modo vitrine / apresentação

**Feature Branch**: `036-modo-vitrine`

**Created**: 2026-12-24

**Status**: Draft

**Input**: User description: "Modo vitrine / apresentação (ideia 6 em docs/ideias-recursos.md): tela cheia com as fotos dos exemplares em sequência, em modo só leitura, para exibir a coleção a alguém e gravar vídeo. Manter a tela ligada durante a vitrine e desligar ao sair; respeitar o tema e a fonte escolhidos; pausar e retomar em interrupções do sistema."

## Clarifications

### Session 2026-12-24

- Q: De onde a vitrine é aberta? → A: do detalhe de uma coleção (exemplares daquela coleção) e do Catálogo (todo o acervo).
- Q: Quais exemplares entram na sequência? → A: os exemplares possuídos (na estante, não vendidos, trocados ou arquivados) que tenham ao menos uma foto; a vitrine exibe a foto principal.
- Q: A sequência avança sozinha? → A: sim, a cada 4 segundos por padrão, com controle manual: toque avança, e há pausar/retomar e sair.
- Q: Como a vitrine respeita o tema e a fonte? → A: fundo e cores seguem o tema escolhido em Ajustes (claro, escuro ou sistema); os textos seguem a escala de fonte do sistema.
- Q: O que acontece em interrupções do sistema? → A: chamada, bloqueio ou ida para segundo plano pausam a sequência; ao voltar, a vitrine retoma no mesmo exemplar.
- Q: Como a foto ocupa a tela na vitrine? → A: a foto aparece inteira, sem corte, com o fundo do tema ao redor.
- Q: A legenda com fabricante, modelo e variante fica sempre visível? → A: aparece visível por padrão e pode ser ocultada por um botão, deixando só a foto.
- Q: O intervalo de troca automática deve ser fixo ou ajustável? → A: fixo em 4 segundos; o ritmo se controla com Pausar e toque para avançar.
- Q: Na vitrine, o colecionador deve poder só avançar ou também voltar? → A: avançar e voltar; toque avança e deslizar para o lado volta ao exemplar anterior.
- Q: As barras do sistema devem ficar ocultas ou visíveis? → A: ocultas; a foto e a legenda ocupam a tela toda, e o Voltar do sistema continua funcionando para sair.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Apresentar os exemplares em sequência (Priority: P1)

O colecionador abre a vitrine a partir de uma coleção ou do Catálogo e vê, em tela cheia, a foto principal de cada exemplar possuído, uma por vez, avançando sozinha. Serve para mostrar a coleção a alguém e gravar vídeo sem navegar tela a tela.

**Why this priority**: É o valor central da ideia 6. Sozinho já entrega uma apresentação utilizável.

**Independent Test**: Abrir a vitrine de uma coleção com pelo menos 2 exemplares com foto e conferir que as fotos aparecem em sequência, em tela cheia, e que a sequência volta ao início depois do último.

**Acceptance Scenarios**:

1. **Given** uma coleção com exemplares possuídos e com foto, **When** o colecionador abre a vitrine, **Then** aparece em tela cheia a foto principal do primeiro exemplar.
2. **Given** a vitrine aberta e sem interação, **When** passam 4 segundos, **Then** a foto do próximo exemplar aparece.
3. **Given** a vitrine no último exemplar, **When** a sequência avança, **Then** volta ao primeiro exemplar e continua.
4. **Given** a vitrine aberta pelo Catálogo, **When** ela inicia, **Then** entram todos os exemplares possuídos com foto, de todas as coleções.
5. **Given** nenhum exemplar com foto no escopo, **When** o colecionador abre a vitrine, **Then** vê uma mensagem explicando o motivo e a opção de voltar.

---

### User Story 2 - Controlar a apresentação e sair (Priority: P1)

Durante a apresentação, o colecionador controla o ritmo e pode encerrar a qualquer momento. A vitrine é só leitura: nada é editado ou apagado.

**Why this priority**: Sem controle e saída claros, a tela cheia prenderia o usuário.

**Independent Test**: Na vitrine, tocar na foto para avançar, pausar, retomar, usar o botão de sair e o Voltar do sistema; conferir que a tela anterior volta e que nenhum dado mudou.

**Acceptance Scenarios**:

1. **Given** a vitrine aberta, **When** o colecionador toca na foto, **Then** passa para o próximo exemplar.
2. **Given** a vitrine aberta, **When** o colecionador desliza o dedo para o lado, **Then** volta ao exemplar anterior; no primeiro exemplar, vai para o último.
3. **Given** a vitrine aberta, **When** toca em **Pausar**, **Then** o avanço automático para e a tela mostra que está pausada; ao tocar em **Retomar**, o avanço volta.
4. **Given** a vitrine aberta, **When** toca em **Sair** ou usa o Voltar do sistema, **Then** a vitrine fecha e volta à tela de origem.
5. **Given** uma sessão completa de vitrine, **When** o colecionador sai, **Then** nenhum exemplar, foto ou coleção foi alterado.

---

### User Story 3 - Respeitar a aparência, a acessibilidade e a tela ligada (Priority: P2)

A vitrine segue o tema e a fonte que o usuário já escolheu, mantém a tela ligada enquanto está ativa e não atrapalha o uso normal do aparelho depois.

**Why this priority**: Evita que a tela nova pareça de outro app, que o texto fique ilegível e que a tela apague no meio da apresentação.

**Independent Test**: Abrir a vitrine com tema claro e com tema escuro, com fonte do sistema em 100% e em 200%, manter a tela aberta sem toque por 2 minutos e depois sair; conferir que a tela não apagou na vitrine e que o tempo normal de apagamento voltou depois.

**Acceptance Scenarios**:

1. **Given** a vitrine aberta, **When** o tempo de apagamento do aparelho vence, **Then** a tela não apaga enquanto a vitrine estiver ativa e em primeiro plano.
2. **Given** a vitrine aberta, **When** o colecionador sai ou o app vai para segundo plano, **Then** o pedido de manter a tela ligada é desligado e o comportamento normal do aparelho volta.
3. **Given** tema claro, escuro ou sistema, **When** a vitrine é exibida, **Then** fundo e cores seguem o tema escolhido; se o tema do sistema mudar, a vitrine acompanha.
4. **Given** fonte do sistema em 200%, **When** a vitrine é exibida, **Then** os textos de apoio aparecem completos, sem corte nem sobreposição.
5. **Given** uma chamada ou ida para segundo plano durante a vitrine, **When** o colecionador retorna, **Then** a vitrine retoma no mesmo exemplar.

---

### Edge Cases

- Exemplar possuído sem foto: fica fora da sequência.
- Foto cadastrada cujo arquivo não pode ser carregado: o exemplar é pulado sem travar a sequência.
- Apenas 1 exemplar com foto: a foto permanece visível; avançar, voltar e o avanço automático não mudam a tela.
- Exemplar vendido, trocado ou arquivado: não entra na sequência, mesmo estando na coleção.
- Item de coleção não colecionável: entra normalmente se houver exemplar possuído com foto; a marcação só afeta o cálculo de progresso.
- Tema do sistema muda durante a vitrine (por exemplo, modo escuro agendado): a vitrine acompanha sem sair.
- Rotação da tela ou mudança de tamanho da janela: a apresentação continua no mesmo exemplar.
- Vitrine aberta sem nenhum exemplar com foto: estado vazio claro com botão de voltar.
- Notificações e chamadas: o app não as bloqueia; a sequência pausa e retoma.

### Comportamento por classe de janela

A vitrine não usa grade nem menu de navegação: a foto ocupa a área livre e legenda e controles ficam nas bordas inferiores. O comportamento por classe (Material 3, VII.2):

- **Compacta (< 600 dp)**: retrato e paisagem. Foto com `ContentScale.Fit` no espaço entre o topo e a legenda/controles; legenda e controles em uma linha com quebra quando faltar largura. Em paisagem com pouca altura, legenda e controles ocupam no máximo 40% da altura e os textos quebram linha sem cobrir a foto.
- **Média (600–839 dp)**: mesma composição, com largura máxima de leitura da legenda (cerca de 480 dp) centralizada; controles centralizados na borda inferior.
- **Expandida (≥ 840 dp)**: mesma composição; a foto cresce até o limite da área e a legenda mantém a largura máxima de leitura; controles com margem lateral segura.
- **Insets e dobra**: legenda e controles respeitam `WindowInsets.safeDrawing` (barra de status, navegação por gestos, recorte de câmera e dobradiça); em modo tenda/duas janelas cada lado usa a área do seu contêiner.
- **Altura compacta** (paisagem em celular): o layout reduz margens em vez de cortar texto; nenhum controle sai da área tocável.
- **Rotação ou mudança de janela**: a apresentação continua no mesmo exemplar.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O sistema MUST oferecer a ação "Vitrine" no detalhe de uma coleção e no Catálogo.
- **FR-002**: Aberta pelo detalhe de uma coleção, a vitrine MUST incluir os exemplares possuídos vinculados aos itens daquela coleção. Aberta pelo Catálogo, MUST incluir todos os exemplares possuídos do acervo.
- **FR-003**: A vitrine MUST incluir somente exemplares com status possuído (na estante) que tenham foto principal; exemplares vendidos, trocados e arquivados ficam fora.
- **FR-004**: A vitrine MUST exibir a foto principal em tela cheia, inteira e sem corte, com o fundo do tema ao redor, um exemplar por vez, na mesma ordem da tela de origem.
- **FR-005**: A vitrine MUST mostrar uma legenda de apoio com fabricante, modelo e nome da variante do exemplar, sem valores, localização, notas ou outros dados pessoais. A legenda MUST aparecer visível por padrão e MUST poder ser ocultada e exibida de novo por um botão.
- **FR-006**: A sequência MUST avançar automaticamente a cada 4 segundos por padrão.
- **FR-007**: O colecionador MUST poder avançar manualmente tocando na foto, voltar ao exemplar anterior deslizando o dedo para o lado, pausar e retomar o avanço automático, mostrar ou ocultar a legenda e sair da vitrine.
- **FR-008**: A sequência MUST continuar em ciclo até o colecionador sair: ao avançar do último exemplar, volta ao primeiro; ao voltar do primeiro, vai ao último.
- **FR-009**: A vitrine MUST manter a tela ligada enquanto estiver ativa e em primeiro plano, e MUST desligar esse pedido ao sair, ao ir para segundo plano ou ao encerrar a vitrine.
- **FR-010**: A vitrine MUST seguir o tema escolhido em Ajustes (claro, escuro ou sistema), incluindo mudanças do tema do sistema durante a apresentação.
- **FR-011**: Os textos da vitrine MUST seguir a escala de fonte do sistema e permanecer legíveis e sem corte ou sobreposição em fontes grandes.
- **FR-012**: A vitrine MUST ser somente leitura: nenhuma ação disponível nela pode criar, alterar ou apagar exemplares, fotos ou coleções.
- **FR-013**: Interrupções do sistema (chamada, bloqueio de tela, segundo plano) MUST pausar a sequência; ao retornar, a vitrine MUST retomar no mesmo exemplar.
- **FR-014**: Quando não houver nenhum exemplar com foto no escopo, a vitrine MUST exibir um estado vazio que explique o motivo e ofereça a ação de voltar.
- **FR-015**: Se a foto de um exemplar não puder ser carregada, a vitrine MUST pular para o próximo exemplar sem travar.
- **FR-016**: Os controles da vitrine MUST ter descrição para leitor de tela e não devem depender apenas de cor.
- **FR-017**: O manual do usuário e a ajuda contextual do detalhe de coleção e do Catálogo MUST ser atualizados para explicar a vitrine.
- **FR-018**: A vitrine MUST funcionar offline, sem nova permissão e sem novo armazenamento persistente.
- **FR-019**: A vitrine MUST ocultar as barras do sistema (status e navegação) durante a apresentação, mantendo o Voltar do sistema funcional, e MUST restaurá-las ao sair.

### Key Entities

- **Exemplar**: unidade física do acervo; a vitrine usa o status de posse (possuído, vendido, trocado, arquivado) e a foto principal. Nenhum dado novo é criado.
- **Foto do exemplar**: imagem já cadastrada; a vitrine usa a marcada como principal (ou a única disponível). Nenhum dado novo é criado.
- **Coleção**: define o escopo quando a vitrine é aberta pelo seu detalhe. Nenhum dado novo é criado.
- **Estado da apresentação**: exemplar atual e situação de pausa; existe somente em memória, sem persistência.

## Success Criteria *(mandatory)*

- **SC-001**: O colecionador abre a vitrine em até 2 toques a partir do detalhe de uma coleção ou do Catálogo.
- **SC-002**: Em um ciclo completo, 100% dos exemplares possuídos com foto no escopo aparecem exatamente uma vez, na ordem da tela de origem.
- **SC-003**: Com a vitrine ativa, a troca automática de foto ocorre a cada 4 segundos (tolerância de 0,5 segundo).
- **SC-004**: Em 10 minutos contínuos de vitrine sem toque, a tela não apaga; depois de sair, o apagamento automático do aparelho volta ao comportamento normal.
- **SC-005**: Em tema claro, tema escuro e fonte do sistema em 200%, a vitrine exibe a foto e a legenda sem corte, sobreposição ou ilegibilidade.
- **SC-006**: Após qualquer sessão de vitrine, a contagem de exemplares, fotos e itens de coleção permanece igual à de antes.
- **SC-007**: Após uma interrupção do sistema, 100% dos retornos testados abrem a vitrine no mesmo exemplar em que ela parou.
- **SC-008**: Com zero exemplares com foto no escopo, a vitrine mostra o estado vazio, e o colecionador volta em 1 toque.

## Assumptions

- Sem som, música ou transições complexas; a troca de foto é direta.
- O intervalo de 4 segundos é fixo; não há ajuste persistido.
- A vitrine usa apenas a foto principal já cadastrada; não escolhe ângulo nem reproduz vídeos.
- A ordem é a mesma exibida na tela de origem.
- Notificações e chamadas não são bloqueadas pelo app; para uma apresentação limpa, o usuário pode ativar "Não perturbe" no aparelho.
- A vitrine mantém as regras atuais do app: offline-first, sem conta e sem permissão de internet.
- Não há migração de banco nem nova tabela; a funcionalidade só lê dados existentes.

**Fora do escopo**: editar, excluir, adicionar ou reordenar exemplares na vitrine; escolher ângulo de foto; reproduzir vídeo ou áudio; bloquear notificações ou ligações; exportar ou compartilhar a apresentação; modo quiosque persistente; mudar regras de progresso de coleção.
