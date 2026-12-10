# Feature Specification: Manual do Usuário integrado ao aplicativo

**Feature Branch**: `012-manual-no-app`

**Created**: 2026-12-02

**Status**: Implementado, aguardando aprovação (G1) — 58/59 tarefas e 12 classes `Help*Test`; pendente T1050 (memória de figuras)

**Input**: User description: "Integrar o Manual do Usuário diretamente ao aplicativo Android Diecast Collector, transformando-o em uma central de ajuda acessível dentro do próprio app. O usuário deve consultar as instruções de cada funcionalidade sem sair do aplicativo: central de ajuda com manual completo, índice organizado, pesquisa textual, perguntas frequentes, solução de problemas, ajuda contextual por tela, ajuda rápida de campos, ilustrações e histórico de leitura, tudo offline. O documento `docs/manual/MANUAL_USUARIO_COMPLETO.md` permanece como fonte oficial; o app não deve manter uma segunda versão do conteúdo. Não iniciar a implementação nesta etapa."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I (integridade dos dados existentes), II.5 (reutilização antes de duplicar), IV.1 (pt-BR), IV.5–IV.7 (alvos de 48 dp, acessibilidade, estado preservado), V.1–V.10 (verificação, testes, medição), VI.1 e VI.10 (offline, sem dependência externa), VII.2–VII.14 (classes de janela, responsividade, identidade visual, regressão), G1 e G5.

> **Âmbito**: uma funcionalidade de consulta. A central de ajuda lê conteúdo derivado do manual oficial, exibe tópicos, pesquisa, índice, ajuda contextual e ajuda rápida de campos. Nenhum requisito cria, altera ou remove funcionalidade de negócio, esquema de banco, migração, permissão, `applicationId` ou nome do aplicativo. O que a feature acrescenta é leitura e navegação sobre um conteúdo que já existe em `docs/manual/MANUAL_USUARIO_COMPLETO.md`.

---

## Contexto e problema

O Diecast Collector já tem um manual completo, em pt-BR, tela por tela. Hoje esse manual só existe fora do aplicativo: para consultar «o que significa este campo» ou «por que o backup falhou», o usuário precisa abrir um PDF ou um arquivo Markdown no computador. Quem está com o celular na mão, cadastrando uma miniatura, não tem esse recurso.

O manual também envelhece longe do código. A tela do modelo (spec 010) entrou no aplicativo sem capítulo correspondente, e a descrição do cartão do Catálogo ficou para trás. Um manual dentro do app que fosse copiado à mão herdaria o mesmo problema, agora em duas cópias.

A proposta é transformar o manual em parte da experiência: uma central de ajuda que abre do próprio aplicativo, funciona sem internet, permite pesquisar e leva direto ao trecho da tela em que o usuário está — com **uma única fonte de conteúdo** e verificação de que app e manual não divergiram.

## Diagnóstico da documentação atual (verificado em 2026-12-02)

| Item | Situação verificada |
|---|---|
| Fonte oficial | `docs/manual/MANUAL_USUARIO_COMPLETO.md` — 3.388 linhas, 35 capítulos numerados, sumário manual no início |
| Ilustrações | 69 arquivos em `docs/manual/capturas/` (7,8 MB), 117 referências no texto; figuras em HTML (`<figure>`/`<figcaption>`) |
| Documentos auxiliares | `INDICE_FUNCIONALIDADES.md` (tabela tela → capítulo), `MATRIZ_COBERTURA.md` (30 destinos), `LIMITACOES_DOCUMENTACAO.md`, `manual.css`, PDF |
| Estrutura do manual | Capítulos por **tela/assunto**, cada um com Finalidade, Como acessar, Elementos da tela, Como utilizar, Exemplos, Regras e validações, Mensagens, Dicas e Problemas comuns |
| Versão declarada | 0.1.0 (versionCode 1); referência de árvore 28/11/2026; `INDICE_FUNCIONALIDADES.md` e `MATRIZ_COBERTURA.md` citam commits diferentes (`85564c8`, `424e4fb`) |
| Conteúdo no app | Não existe: `app/src/main/assets/` vazio; nenhuma tela, rota ou recurso de ajuda no aplicativo |
| Destinos do app | 30 destinos no host de navegação, 5 abas inferiores (Painel, Catálogo, Desejos, Financeiro, Ajustes) |

### Divergências encontradas entre manual e aplicativo

Estas divergências **existem hoje** e MUST ser corrigidas na fonte antes de a integração ser considerada concluída. Elas não são justificativa para o app manter texto próprio.

| ID | Divergência | Evidência | Correção exigida na fonte |
|---|---|---|---|
| DG-01 | A tela do modelo (`catalog/model/{modelId}/detail`, spec 010) não tem capítulo | `ModelDetail` existe no host de navegação; nenhum capítulo correspondente no manual | Escrever o capítulo da tela do modelo (cabeçalho, variantes, ações do nível modelo) |
| DG-02 | O capítulo 6 (Catálogo) descreve o toque no cartão como «abre o cadastro de uma nova unidade» | O cartão hoje abre a tela do modelo, destacando a variante de origem (spec 010, D-07) | Corrigir o capítulo 6 e a tabela de elementos |
| DG-03 | O capítulo 7 (Busca) documenta uma tela aposentada | Spec 011, D-12: rota, tela, filtros e ordenação removidos | Marcar o capítulo como histórico na própria fonte e excluí-lo do app |
| DG-04 | Três carimbos de referência diferentes entre manual, índice e matriz de cobertura | `85564c8`, `424e4fb`, «árvore de trabalho 28/11/2026» | Um único carimbo de versão/commit por geração, vindo da fonte, exibido junto da versão declarada do manual (FR-1010) |
| DG-05 | O manual não tem seção «Perguntas frequentes» | O conteúdo equivalente está em «Problemas comuns» e «Mensagens e situações especiais» de cada capítulo | Montar FAQ e solução de problemas a partir dessas seções, sem inventar novas |

> **Regra derivada**: o aplicativo MUST NOT conter texto de manual escrito à mão. Todo texto exibido na ajuda vem do manual oficial; quando falta conteúdo, corrige-se o manual.

## Decisões registradas

### D-01 — Ponto de entrada: hub Ajustes + ajuda contextual, sem sexta aba

**Decisão**: a central é um destino próprio, aberto por uma opção **«Ajuda e Manual»** no hub **Ajustes** (tela de primeiro nível, hoje o «hub de opções do app»), e por um botão de **ajuda contextual** no topo de cada tela do aplicativo, somado ao topo existente sem substituir, reordenar ou remover ações (FR-1007). A barra inferior continua com cinco abas.

**Por quê**: a barra inferior já está no limite de cinco destinos recomendado pelo Material 3 e documentado no manual (capítulo 1). Uma sexta aba em 360 dp comprime ícones e rótulos, contraria VII.5/VII.10 (alvo de 48 dp e texto legível) e muda a navegação principal de todo o app por causa de um conteúdo de consulta. Ajustes já é o lugar das opções do aplicativo, e o botão contextual cobre o caso de uso principal — consultar a ajuda **da tela atual** sem passar pelo índice.

**Alternativa documentada e não adotada**: sexta aba «Ajuda» na barra inferior. Rejeitada por custo de usabilidade em janela compacta e por alterar a navegação principal, que esta feature MUST preservar (FR-1007).

**Alternativa documentada e não adotada**: item no Painel. Rejeitada por poluir o resumo do acervo, que é a primeira tela do app.

### D-02 — Fonte única: o manual oficial, convertido no build

**Decisão**: `docs/manual/MANUAL_USUARIO_COMPLETO.md` é a **única fonte** do conteúdo. O app recebe um pacote de ajuda gerado a partir dele **durante a compilação**, com identificação de versão e carimbo de geração. Nenhum capítulo é copiado, colado ou reescrito no código do aplicativo. Se o pacote gerado estiver desatualizado em relação ao manual, a verificação falha e o build não é aceito.

**Por quê**: o pedido exige evitar duas versões independentes que divirjam com o tempo, e o projeto já demonstrou o problema (DG-01, DG-02). Gerar no build mantém o manual como documento oficial para leitura humana e garante que o app nunca exiba uma cópia editada à parte.

**Alternativa documentada e não adotada**: embutir o PDF do manual. Rejeitada porque não permite índice, pesquisa, ajuda contextual nem ajuda de campo, e não é navegável por leitor de tela.

**Alternativa documentada e não adotada**: manter um segundo manual em Markdown dentro do app. Rejeitada por duplicar a fonte — exatamente o que a feature quer evitar.

### D-03 — Três níveis de ajuda, um só conteúdo

**Decisão**: a ajuda tem três níveis, todos derivados do mesmo tópico do manual:

1. **Ajuda rápida**: explicação de um campo, botão ou ação, aberta do próprio formulário, sem sair da tela.
2. **Ajuda contextual**: instruções completas do tópico correspondente à tela atual, aberta pelo botão de ajuda do topo.
3. **Manual completo**: leitura sequencial, índice, pesquisa, FAQ e solução de problemas.

**Por quê**: é o que o pedido descreve. Um nível não substitui o outro: a ajuda rápida responde «o que é este campo» sem tirar o usuário do cadastro; a contextual resolve a tela inteira; o manual serve para aprender e para consultas amplas.

**Consequência para o conteúdo**: cada linha de «Elementos da tela» dos capítulos não históricos leva um identificador estável no próprio texto do manual, e o campo do formulário referencia esse identificador para abrir a explicação (Clarifications 2026-12-02). Onde a explicação não existir, o manual é completado — o app não improvisa texto (DG-05 e regra derivada).

### D-04 — Capítulos históricos ficam no manual e saem do app

**Decisão**: capítulos marcados como históricos na fonte (hoje o capítulo 7 — Busca, aposentada pela spec 011) permanecem no documento oficial, para registro, e MUST NOT aparecer no índice, na pesquisa, na ajuda contextual ou na leitura do app. O pacote gerado exclui capítulos históricos e registra quantos foram excluídos.

**Por quê**: apagar o capítulo destruiria o registro histórico do produto; exibi-lo no app ensinaria uma tela que não existe. A marcação fica na fonte, não no código.

### D-05 — FAQ e solução de problemas são visões derivadas, não texto novo

**Decisão**: «Perguntas frequentes» e «Solução de problemas» são montadas a partir das seções «Problemas comuns» (sintoma, causa provável, o que fazer) e «Mensagens e situações especiais» dos capítulos não históricos, agrupadas pelo **grupo do índice** a que pertence o capítulo de origem (D-07), cada item ligado a esse capítulo e à posição do item dentro dele (Clarifications 2026-12-02).

**Por quê**: o conteúdo já existe e está verificado; uma FAQ escrita à parte seria uma segunda fonte e poderia contradizer o manual.

### D-06 — Histórico de leitura é preferência local, fora do backup

**Decisão**: o histórico guarda em ordem os últimos tópicos abertos (no máximo 5), com título e data de acesso; abre o tópico direto e pode ser limpo em uma ação. É estado de interface guardado no aparelho, **não** integra o banco da coleção nem o pacote de backup, e é apagado ao limpar os dados do app.

**Por quê**: é conveniência de navegação, não dado do colecionador. Misturá-lo ao acervo contrariaria Art. I (integridade) sem necessidade, e o backup existe para reconstruir a coleção, não preferências de leitura.

### D-07 — A estrutura do índice é a do manual, não a do pedido inicial

**Decisão**: a lista de dez assuntos do pedido («Introdução», «Catálogo», «Modelos e miniaturas», «Fotos e imagens»…) é uma **proposta inicial**. O índice definitivo agrupa os capítulos reais do manual, sem criar assuntos que não têm capítulo e sem partir um capítulo em dois. A estrutura proposta está na seção seguinte e MUST ser conferida contra o manual no plano.

**Por quê**: o próprio pedido determina que o Spec Kit confira o manual real antes de definir a estrutura. «Fotos e imagens», por exemplo, não é um capítulo do manual hoje: captura e edição aparecem dentro do cadastro. Criar um assunto sem conteúdo produziria entradas vazias.

### D-08 — Relação capítulo ↔ tela: principal, mãe e capítulo de assunto

**Definição**: o **capítulo principal** de uma tela é o capítulo cujo assunto **é** aquela tela. O **capítulo-mãe** é o capítulo não histórico que **cobre** uma tela que não tem capítulo próprio, porque essa tela é um passo, diálogo, folha ou variação de um fluxo que o capítulo-mãe já descreve por inteiro — dar-lhe capítulo próprio duplicaria o texto do fluxo e criaria um tópico sem assunto independente. O **capítulo de assunto** é o terceiro caso: um capítulo que trata de conceito, convenção, prática ou roteiro (por exemplo, «Antes de começar», «Estrutura do domínio», «Exemplo completo») e a que **nenhuma tela** do aplicativo corresponde; ele não tem relação principal nem cobre telas.

**Onde é declarado**: na marcação documental da fonte (a mesma de FR-1015), nos metadados do capítulo, com três campos:

- `tela` — **zero ou um** destino: o próprio assunto do capítulo (relação **principal**);
- `cobre` — **zero ou mais** destinos: telas sem capítulo próprio que este capítulo cobre (relação **mãe**);
- `assunto` — **marca sem valor**: declara que o capítulo é de assunto, e é mutuamente exclusiva com `tela` e `cobre`.

Todo capítulo não histórico MUST estar em **um** destes estados, sem ambiguidade: **(i) capítulo com telas** — tem `tela` e/ou `cobre`, ao menos um dos dois; **(ii) capítulo de assunto** — tem `assunto` e não tem `tela` nem `cobre`. Um destino MUST aparecer em `tela` de no máximo um capítulo e em `cobre` de no máximo um capítulo, e MUST NOT aparecer nas duas formas nem em dois capítulos: cada destino tem **no máximo uma** relação.

**Como a ajuda contextual escolhe**:

1. destino declarado em `tela` de um capítulo → abre **esse** capítulo; a relação principal sempre vence;
2. destino sem `tela` e declarado em `cobre` → abre o capítulo-mãe **no início**, com título visível e caminho de volta ao índice;
3. destino em nenhuma das duas formas → não há botão de ajuda na tela e a verificação de cobertura falha (FR-1016); nunca se escolhe capítulo por semelhança de nome ou proximidade;
4. capítulo de assunto (`assunto`) **nunca** é aberto pela ajuda contextual: ele não tem destino, e continua alcançável pelo índice, pela pesquisa e pela leitura sequencial.

**Por quê**: sem definição, «capítulo-mãe» seria interpretado tela a tela — telas de diálogo e folhas ganhariam capítulos artificiais ou ficariam sem ajuda, e a mesma tela poderia abrir dois capítulos diferentes. E, sem o terceiro estado, capítulos que não são de tela (conceitos, convenções, roteiro de exemplo) violariam a exigência de `tela` ou seriam silenciosamente tolerados pela verificação. Declarada como metadado com precedência fixa, a escolha é mecânica, verificável e não depende de julgamento de quem implementa.

## Estrutura proposta da central

| # | Grupo no app | Capítulos do manual | Observação |
|---|---|---|---|
| 1 | Introdução e primeiros passos | 1 Navegação principal, 2 Antes de começar, 3 Primeiros passos, 4 Estrutura do domínio | leitura inicial |
| 2 | Painel | 5 Painel | tela de primeiro nível |
| 3 | Catálogo e pesquisa | 6 Catálogo | 7 Busca é histórico (D-04) |
| 4 | Cadastro e edição | 8 Cadastro inicial, 9 Formulário de variante e primeiro exemplar, 10 Incompletos, 11 Edição de modelo, 12 Edição de variante, 13 Adicionar exemplar, 14 Lista de exemplares, 15 Detalhe do exemplar, 20 Leitura de código de barras, **novo capítulo da tela do modelo (DG-01)** | maior grupo; inclui o capítulo a criar |
| 5 | Coleções, séries e localizações | 16 Coleções, 17 Detalhe de coleção, 18 Formulário de coleção, 19 Séries, 26 Localizações, 27 Conteúdo da localização | organização física e planejamento |
| 6 | Duplicados, negociação e desejos | 21 Duplicados, 22 Negociação, 23 Lista de desejos, 24 Formulário de desejo | |
| 7 | Financeiro | 25 Financeiro | |
| 8 | Ajustes, dados e privacidade | 28 Ajustes, 29 Backup e restauração, 30 Relatórios, 31 Importação, 32 Dados da coleção, 33 Sobre, 34 Privacidade | |
| 9 | Exemplo completo | 35 Exemplo completo: Nissan Skyline GT-R R34 | roteiro ponta a ponta |
| 10 | Perguntas frequentes e solução de problemas | derivado (D-05) | não é capítulo do manual |

**Capítulos de assunto (D-08)**: os capítulos 1 Navegação principal, 2 Antes de começar, 3 Primeiros passos, 4 Estrutura do domínio e 35 Exemplo completo são candidatos a **capítulo de assunto**, por descreverem convenções, conceitos ou um roteiro em vez de uma tela; o plano MUST conferir cada um contra o manual e marcá-lo como `assunto` ou, se ele documentar um destino, com `tela`/`cobre`.

Além do índice por grupos, a central oferece: campo de pesquisa sempre visível no topo, «Continuar de onde parei» (D-06), leitura sequencial do manual completo e rodapé com a versão declarada do manual, o carimbo único de geração e a versão do aplicativo (FR-1010).

## Clarifications

### Session 2026-12-02

- Q: Como se define o conjunto de telas que **precisam** ter capítulo, já que FR-1016 acusa «tela sem capítulo» apenas para as telas cobertas e uma tela entra nesse conjunto por já ter capítulo? → A: O conjunto vem do app: todos os destinos do host de navegação precisam de capítulo ou de um capítulo-mãe declarado, e a verificação lê essa lista e acusa destino não mapeado.
- Q: Como a geração descobre que um campo do formulário tem explicação no manual, se o manual é organizado por tela e não por campo? → A: Cada linha de «Elementos da tela» dos capítulos não históricos leva um identificador estável no texto do manual; o campo do formulário referencia esse identificador, e campo sem identificador não tem ajuda rápida.
- Q: FR-1003 exige botão de ajuda no topo de cada tela coberta, mas FR-1007 proíbe alterar o comportamento de telas existentes — o botão novo conta como alteração? → A: O botão é acréscimo permitido em toda tela coberta; FR-1007 vale para abas, rotas, ações existentes e comportamento de negócio.
- Q: D-05 e FR-1009 dizem que a FAQ e a solução de problemas são «agrupadas por tema», mas nenhum tema está definido — de onde sai esse agrupamento? → A: O tema é o grupo do índice (D-07): cada item de «Problemas comuns»/«Mensagens» aparece sob o grupo do capítulo de origem, ligado a esse capítulo.
- Q: FR-1010 exige exibir a «versão do manual», mas o manual declara 0.1.0 e DG-04 acusa três carimbos de commit diferentes — qual dos dois identifica o conteúdo embarcado? → A: Os dois: a versão declarada, o carimbo único de geração (commit e data) e a versão do aplicativo vinda do build.

## User Scenarios & Testing *(mandatory)*

### User Story 1 — Consultar o manual dentro do app, sem internet (Priority: P1)

Um colecionador está com o celular na mão, sem sinal, e quer entender como o backup funciona. Abre **Ajustes → Ajuda e Manual**, vê o índice agrupado, entra em «Ajustes, dados e privacidade → Backup e restauração» e lê o capítulo com as figuras, no tema do aplicativo. Ao terminar, volta ao índice e continua lendo outro assunto.

**Why this priority**: é a razão de existir da feature — o manual precisa estar acessível no aparelho, sozinho e legível, mesmo sem rede. Sem isso, nada mais importa.

**Independent Test**: instalar o app em modo avião, abrir Ajustes → Ajuda e Manual, navegar pelo índice até um capítulo, ler o texto e as figuras, voltar e abrir a leitura sequencial do manual do início ao próximo capítulo.

**Acceptance Scenarios**:

1. **Given** o aplicativo instalado e sem conexão, **When** o usuário abre Ajustes, **Then** vê a opção «Ajuda e Manual» e consegue abrir a central.
2. **Given** a central aberta, **When** o usuário observa o índice, **Then** vê os grupos da estrutura proposta com seus capítulos, sem entradas vazias e sem o capítulo histórico da Busca.
3. **Given** um capítulo aberto, **When** o usuário rola o conteúdo, **Then** vê título, finalidade, como acessar, como utilizar, regras, dicas e problemas comuns, com as figuras no ponto em que o manual as coloca e legendas legíveis.
4. **Given** um capítulo com figuras, **When** o usuário está sem internet, **Then** as figuras aparecem do próprio aparelho, sem ícone de imagem quebrada.
5. **Given** a central aberta, **When** o usuário aciona «Manual completo», **Then** começa a leitura sequencial no primeiro capítulo não histórico e avança capítulo a capítulo.
6. **Given** a central aberta, **When** o usuário observa o rodapé, **Then** vê a versão declarada do manual, o carimbo de geração (commit e data) e a versão do aplicativo a que ele corresponde.

---

### User Story 2 — Encontrar um assunto pela pesquisa (Priority: P2)

O usuário lembra da palavra «frete» mas não sabe em qual capítulo ela aparece. Digita no campo de pesquisa da central e vê, a cada caractere, a lista de tópicos correspondentes com um trecho do texto. Toca em um resultado e cai no capítulo certo, no ponto do trecho.

**Why this priority**: o manual tem 35 capítulos e milhares de linhas; sem pesquisa, a central é um índice longo. A pesquisa é o caminho mais rápido para uma dúvida pontual.

**Independent Test**: abrir a central, digitar «frete», conferir que os resultados aparecem sem confirmação e citam o termo; digitar «FRETE» e «fréte» e conferir o mesmo conjunto; apagar o termo e conferir a volta do índice; buscar um termo inexistente e conferir a mensagem de nenhum resultado.

**Acceptance Scenarios**:

1. **Given** a central aberta, **When** o usuário digita a primeira letra de um termo existente no manual, **Then** a lista de resultados já aparece, sem Enter nem botão de pesquisar.
2. **Given** um termo digitado, **When** o usuário acrescenta ou apaga caracteres, **Then** os resultados são refinados ou ampliados a cada alteração.
3. **Given** o termo «frete», **When** o usuário digita «FRETE» ou «fréte», **Then** obtém o mesmo conjunto de resultados (caixa e acentuação não importam).
4. **Given** resultados exibidos, **When** o usuário observa cada item, **Then** vê o título do tópico e um trecho do texto com o termo destacado.
5. **Given** um resultado, **When** o usuário toca nele, **Then** o capítulo abre no ponto correspondente ao trecho.
6. **Given** um termo sem correspondência, **When** os resultados são atualizados, **Then** aparece uma mensagem em pt-BR de nenhum resultado, distinta do estado inicial, com o caminho para limpar a busca ou voltar ao índice.
7. **Given** um termo buscado, **When** os resultados são exibidos, **Then** nenhum capítulo histórico (Busca) aparece entre eles.

---

### User Story 3 — Pedir ajuda na tela em que está (Priority: P2)

O usuário está na tela de Duplicados, em dúvida sobre o que aquele grupo significa, e toca no botão de ajuda do topo. A central abre diretamente no capítulo «Duplicados», sem passar pelo índice e sem perder o contexto de onde veio: ao fechar, volta para a tela de Duplicados como estava.

**Why this priority**: é o ganho específico de ter o manual no app. A dúvida acontece na tela, e a resposta deve estar a um toque, no assunto certo.

**Independent Test**: percorrer as telas do app, acionar a ajuda contextual em cada uma e conferir que abre o capítulo correspondente (ou o capítulo-mãe, quando não houver capítulo próprio); fechar e conferir que a tela de origem continua no mesmo estado.

**Acceptance Scenarios**:

1. **Given** qualquer tela do aplicativo com conteúdo no manual, **When** o usuário aciona o botão de ajuda, **Then** a central abre diretamente no capítulo relacionado àquela tela.
2. **Given** a ajuda contextual aberta, **When** o usuário fecha a ajuda, **Then** volta à tela de origem com o mesmo estado anterior (rolagem, filtros, conteúdo digitado).
3. **Given** uma tela cujo capítulo tem seções, **When** a ajuda contextual abre, **Then** o capítulo aparece no início, com o título visível e o caminho de volta ao índice disponível.
4. **Given** a tela do modelo (DG-01), **When** o usuário aciona a ajuda, **Then** abre o capítulo da tela do modelo — e não um capítulo vizinho por aproximação.
5. **Given** o capítulo histórico da Busca, **When** qualquer tela pede ajuda contextual, **Then** nenhum botão de ajuda leva a esse capítulo.

---

### User Story 4 — Entender um campo, uma dúvida comum e o histórico (Priority: P3)

No formulário de variante, o usuário não sabe o que preencher em «Série». Toca no ícone de ajuda ao lado do campo e vê a explicação curta, sem sair do formulário e sem perder o que já digitou. Mais tarde, na central, abre «Perguntas frequentes» para a dúvida «por que o backup falhou» e, no topo, vê os últimos assuntos que consultou.

**Why this priority**: reduz erro de cadastro e fecha o ciclo de ajuda no ponto exato da dúvida. Depende dos níveis anteriores estarem prontos, por isso vem depois.

**Independent Test**: abrir o cadastro, preencher um campo, tocar na ajuda de outro campo, conferir a explicação e o valor preservado; abrir a FAQ e conferir que cada item leva ao capítulo de origem; abrir dois capítulos, voltar à central e conferir os dois no histórico; limpar o histórico.

**Acceptance Scenarios**:

1. **Given** um formulário com campo que tem explicação no manual, **When** o usuário aciona a ajuda do campo, **Then** vê a explicação em pt-BR sem sair do formulário.
2. **Given** a ajuda de campo aberta, **When** o usuário a fecha, **Then** os valores já digitados continuam no formulário e o foco volta ao campo.
3. **Given** a seção «Perguntas frequentes», **When** o usuário abre um item, **Then** vê a resposta com sintoma, causa provável e o que fazer, com ligação para o capítulo de origem, e o item aparece no grupo do índice a que esse capítulo pertence (D-07).
4. **Given** dois capítulos consultados, **When** o usuário volta à central, **Then** os dois aparecem em «Continuar de onde parei», do mais recente para o mais antigo.
5. **Given** o histórico com entradas, **When** o usuário aciona limpar, **Then** o histórico fica vazio e a ação é confirmada na tela.

---

### User Story 5 — Ler bem em qualquer tela, tema e tamanho de fonte (Priority: P4)

O usuário lê o manual no celular em pé, depois no tablet em paisagem e, por fim, com a fonte do sistema em 200% e tema escuro. O texto continua legível, as figuras cabem, o índice continua alcançável e nada fica cortado ou sobreposto.

**Why this priority**: o manual é leitura; se o texto não for legível na configuração do usuário, o recurso falha para quem mais precisa dele. É obrigação constitucional (VII.2, VII.10), não polimento.

**Independent Test**: abrir a central em janela compacta, média e expandida, retrato e paisagem, nos temas claro e escuro e com fonte 100% e 200%, percorrendo índice, capítulo, pesquisa e ajuda de campo.

**Acceptance Scenarios**:

1. **Given** janela compacta, **When** a central é aberta, **Then** o índice, o capítulo e a pesquisa ocupam a largura disponível, com rolagem vertical e sem rolagem horizontal.
2. **Given** janela média ou expandida, **When** a central é aberta, **Then** o índice e o conteúdo aparecem lado a lado (lista-detalhe), com largura de leitura limitada e sem esticar linhas pela tela inteira.
3. **Given** tema escuro ou fonte em 200%, **When** o usuário lê um capítulo, **Then** texto, legendas, títulos e ações continuam legíveis e alcançáveis, sem corte.
4. **Given** paisagem com altura reduzida ou dobra de dispositivo, **When** a central é aberta, **Then** nada fica sob insets, sob a dobra ou inacessível.
5. **Given** TalkBack ou D-pad, **When** o usuário percorre um capítulo, **Then** títulos e parágrafos são anunciados em ordem, as figuras têm descrição e os alvos de toque têm no mínimo 48 dp.

---

### Edge Cases

- Manual sem figuras em um capítulo: o capítulo é exibido normalmente, sem espaço reservado vazio.
- Figura ausente do pacote: aparece um marcador neutro com a legenda; o layout não quebra e o texto continua legível.
- Capítulo histórico: não aparece no índice, na pesquisa, na leitura sequencial nem na ajuda contextual (D-04).
- Tela sem capítulo próprio: se o destino estiver em `cobre` de um capítulo, a ajuda contextual abre esse capítulo-mãe no início; se não estiver em `tela` nem em `cobre`, não há botão de ajuda, a tela entra no relatório de destinos não mapeados e a verificação falha (FR-1016).
- Tela declarada em `tela` de um capítulo e em `cobre` de outro: a ambiguidade não é resolvida por escolha silenciosa; a verificação falha e a declaração MUST ser corrigida na fonte antes da conclusão (FR-1016).
- Capítulo sem tela própria («Antes de começar», «Estrutura do domínio», «Exemplo completo»): marcado como capítulo de assunto, aparece no índice, na pesquisa e na leitura sequencial, nunca é aberto pela ajuda contextual e não é acusado pela verificação (D-08, FR-1016).
- Capítulo sem `tela`/`cobre` e sem a marca `assunto`: a verificação falha por estado indefinido, em vez de tratar a omissão como capítulo de assunto (FR-1016).
- Pesquisa com termo só de espaços: tratada como vazia; o índice volta.
- Pesquisa com caracteres especiais, emoji ou termo muito longo: não quebra, não fecha a central, não mostra erro técnico.
- Pesquisa com termo que só aparece em capítulo histórico: nenhum resultado, sem citar o capítulo excluído.
- Termo sem resultados: mensagem própria, distinta do estado inicial; o termo permanece visível para correção.
- Ajuda contextual aberta a partir de um formulário com dados digitados: fechar a ajuda preserva os dados e o foco.
- Ajuda de campo em formulário rolado: a explicação aparece sem perder a posição de rolagem.
- Campo do formulário sem identificador correspondente na fonte: o campo aparece sem acesso à ajuda rápida; nenhum texto é escrito no código para cobrir a ausência, e o relatório de geração lista o identificador ausente.
- Rotação, redimensionamento ou recriação de janela: capítulo aberto, posição de rolagem, termo de pesquisa e folha de ajuda rápida aberta (com o mesmo elemento e os dados já digitados no formulário) são preservados.
- Processo encerrado em segundo plano: ao reabrir, a central volta ao índice; o histórico de leitura permanece.
- Versão do manual diferente da versão do app: o rodapé exibe as duas; nenhuma tela do app depende de conteúdo que não exista.
- Ajuda aberta duas vezes por toque duplo: não empilha telas nem duplica entradas no histórico de navegação.
- Voltar a partir do capítulo: retorna ao índice ou à tela de origem, sem ciclo.
- Fonte 200% em janela compacta: títulos longos quebram em mais de uma linha, sem truncar informação essencial.
- TalkBack durante a pesquisa: o número de resultados é anunciado quando a lista muda.
- Backup restaurado em outro aparelho: o histórico de leitura não vem no pacote (D-06) e a central funciona normalmente.
- Limpeza total dos dados do app: a ajuda continua disponível (vem do pacote instalado) e o histórico fica vazio.

## Requirements *(mandatory)*

> Numeração a partir de FR-1001 para não colidir com as especificações 001–011.

### Acesso, navegação e presença no aplicativo

- **FR-1001**: O aplicativo MUST oferecer a opção **«Ajuda e Manual»** no hub de Ajustes, com rótulo em pt-BR e subtítulo que descreva o conteúdo, abrindo a central de ajuda.
- **FR-1002**: A central MUST ser um destino próprio do aplicativo, com navegação de volta para a tela de origem e caminho para o índice em qualquer capítulo.
- **FR-1003**: As telas do aplicativo que têm capítulo no manual MUST oferecer um botão de **ajuda contextual** que abre diretamente o capítulo correspondente (D-01, FR-1015). O botão é acréscimo permitido ao topo da tela e MUST NOT substituir, reordenar ou remover ações existentes (Clarifications 2026-12-02, FR-1007).
- **FR-1004**: A central MUST disponibilizar **leitura sequencial** do manual completo, capítulo a capítulo, em ordem de leitura.
- **FR-1005**: A central MUST disponibilizar **índice por grupos**, conforme a estrutura proposta, com todos os capítulos não históricos e sem entradas vazias.
- **FR-1006**: A central MUST disponibilizar **pesquisa** acessível a partir de **qualquer ponto da ajuda, sem sair da central**: o índice e as visões de FAQ mantêm o campo sempre visível, e a tela de capítulo oferece uma **ação de pesquisa** na barra superior que abre o campo de pesquisa da central com o foco, mantendo o capítulo no histórico de navegação para a volta (contrato `help-ui` §1).
- **FR-1007**: A feature MUST NOT criar uma sexta aba, alterar, reordenar ou remover as cinco abas existentes, nem alterar destinos, rotas, ações existentes ou comportamento de negócio de telas já existentes (D-01). O **botão de ajuda contextual** é acréscimo permitido em toda tela coberta e prevalece sobre esta restrição apenas quanto à sua presença no topo (Clarifications 2026-12-02, FR-1003).
- **FR-1008**: A central MUST oferecer **«Continuar de onde parei»**, com os últimos tópicos consultados (até 5), em ordem do mais recente, cada um abrindo o capítulo, e uma ação de limpar histórico com confirmação (D-06).
- **FR-1009**: A central MUST oferecer **«Perguntas frequentes»** e **«Solução de problemas»**, derivadas das seções «Problemas comuns» e «Mensagens e situações especiais» dos capítulos não históricos, cada item ligado ao capítulo de origem (D-05). O agrupamento MUST ser o **grupo do índice** (D-07) do capítulo de origem, e cada item MUST abrir o capítulo na posição do item; MUST NOT existir tema, categoria ou texto de FAQ que não venha da fonte (Clarifications 2026-12-02).
- **FR-1010**: A central MUST exibir, no rodapé ou na tela inicial da ajuda, a **versão declarada do manual**, o **carimbo único de geração** (commit e data, o mesmo usado pela verificação de sincronização) e a **versão do aplicativo** a que o pacote corresponde, de modo que o usuário possa identificar exatamente a que conteúdo e a que app a ajuda corresponde (Clarifications 2026-12-02).

### Conteúdo, sincronização e integridade documental

- **FR-1011**: Todo texto exibido na ajuda MUST ser derivado de `docs/manual/MANUAL_USUARIO_COMPLETO.md`; o código do aplicativo MUST NOT conter texto de manual escrito à mão (D-02).
- **FR-1012**: O conteúdo da ajuda MUST ser gerado a partir do manual **durante a compilação**, e a verificação MUST falhar quando o conteúdo embarcado estiver desatualizado em relação à fonte.
- **FR-1013**: Capítulos marcados como históricos na fonte MUST ser excluídos do índice, da pesquisa, da leitura sequencial e da ajuda contextual, e a geração MUST registrar quantos foram excluídos (D-04).
- **FR-1014**: Cada tópico MUST apresentar as seções que existem no manual — título, finalidade, como acessar, identificação visual, elementos, como utilizar, exemplos, regras e validações, mensagens, dicas, problemas comuns e assuntos relacionados —, omitindo as ausentes, sem deixar títulos vazios.
- **FR-1015**: Cada capítulo não histórico MUST declarar seus metadados na fonte em **um** destes estados, sem ambiguidade (D-08): **(i) capítulo com telas** — campo `tela` (zero ou um destino, o assunto do capítulo) e/ou campo `cobre` (zero ou mais destinos de telas sem capítulo próprio), exigindo ao menos um dos dois; **(ii) capítulo de assunto** — marca `assunto`, sem `tela` e sem `cobre`, para capítulos que tratam de conceito, convenção, prática ou roteiro e a que nenhuma tela corresponde. Cada **destino do host de navegação** MUST aparecer em **exatamente uma** declaração de `tela` ou `cobre`, no máximo uma vez; um destino MUST NOT aparecer em `tela` e em `cobre`, nem em dois capítulos. Só os destinos declarados em `tela`/`cobre` entram no mapa tela → tópico que alimenta a ajuda contextual. O conjunto de telas cobertas é lido do próprio aplicativo, não do manual (Clarifications 2026-12-02).
- **FR-1016**: A verificação MUST acusar (a) **destino do host de navegação sem `tela` nem `cobre`**, (b) **capítulo não histórico sem `tela`, sem `cobre` e sem a marca `assunto`** (estado indefinido — `assunto` declarado é estado válido e MUST NOT ser acusado), (c) referência a capítulo inexistente, (d) **destino declarado em mais de um lugar** (em `tela` e `cobre`, ou em dois capítulos), que é ambiguidade de cobertura e MUST NOT ser resolvida por preferência silenciosa, e (e) **capítulo com marca `assunto` e também com `tela` ou `cobre`**, estado contraditório; o resultado MUST ser zero para os cinco casos antes da conclusão. A lista de destinos MUST ser obtida do host de navegação, de modo que uma tela nova sem mapeamento faça a verificação falhar, qualquer que seja o número de capítulos de assunto.
- **FR-1016a**: A ajuda contextual MUST resolver o capítulo na ordem fixa de D-08 — `tela` antes de `cobre` — e MUST abrir o capítulo-mãe no início, com título visível; quando o destino não tiver relação, a tela MUST NOT exibir botão de ajuda e a verificação MUST falhar (FR-1016). Capítulo de assunto MUST NOT ser destino da ajuda contextual, ainda que o assunto se aproxime do nome da tela.
- **FR-1017**: As divergências DG-01 a DG-05 MUST ser corrigidas no manual oficial antes de a integração ser considerada concluída; o app MUST refletir a correção, não contorná-la. Cada capítulo corrigido MUST declarar `tela`/`cobre` ou, quando não houver tela, a marca `assunto`, conforme D-08, na mesma edição.
- **FR-1018**: O conteúdo MUST NOT descrever funcionalidade, tela, botão ou comportamento que não exista no aplicativo; nenhum tópico novo pode ser criado no app sem capítulo correspondente na fonte.
- **FR-1019**: As figuras exibidas MUST ser as do manual, com a legenda original e descrição alternativa para leitor de tela; figura ausente ou ilegível MUST ser tratada pelo estado de fallback, sem quebrar o layout.
- **FR-1020**: A estratégia de manutenção MUST estabelecer que toda alteração de funcionalidade que mude o que o usuário vê ou faz atualiza o manual na mesma entrega, e que o pacote de ajuda é regenerado nessa entrega (Definição de concluído, G6).

### Pesquisa no manual

- **FR-1021**: A pesquisa MUST atualizar os resultados a cada caractere digitado, sem Enter, botão de pesquisar ou confirmação, inclusive no primeiro caractere (Art. IV.7 para o estado do termo).
- **FR-1022**: A pesquisa MUST ignorar diferenças entre maiúsculas e minúsculas e entre letras acentuadas e não acentuadas, e MUST aceitar termos parciais.
- **FR-1023**: Cada resultado MUST apresentar o título do tópico e um trecho do texto com o termo destacado, em pt-BR.
- **FR-1024**: Tocar em um resultado MUST abrir o tópico no ponto correspondente ao trecho encontrado.
- **FR-1025**: Quando não houver resultados, a central MUST exibir mensagem própria em pt-BR, distinta do estado inicial, mantendo o termo visível e oferecendo limpar a busca e voltar ao índice.
- **FR-1026**: A pesquisa MUST cobrir títulos, corpo do texto, títulos de seção, itens de problemas comuns e itens de FAQ dos capítulos não históricos.
- **FR-1027**: A pesquisa MUST NOT alterar a busca do acervo, os índices do catálogo, os dados da coleção nem o estado das telas de Catálogo e de duplicados.
- **FR-1028**: O intervalo de espera entre a digitação e a consulta MUST ser de **no máximo 150 ms**, e a lista MUST NOT passar por estado vazio ou de carregamento entre dois termos.

### Ajuda rápida de campos

- **FR-1029**: Os campos dos formulários de cadastro de modelo, variante e exemplar que têm explicação no manual MUST oferecer acesso à ajuda rápida, sem sair do formulário nem navegar para outra tela. A explicação é localizada por um **identificador estável** gravado na linha do elemento, em «Elementos da tela» do capítulo do formulário (Clarifications 2026-12-02); campo sem identificador na fonte MUST NOT exibir acesso à ajuda rápida nem texto escrito no código.
- **FR-1030**: A ajuda rápida MUST exibir a explicação do manual para aquele campo, localizada pelo identificador estável e, quando o manual trouxer regra de validação ou exemplo, exibi-los junto; MUST NOT inventar texto que não esteja na fonte.
- **FR-1031**: Abrir e fechar a ajuda rápida MUST preservar todos os valores já digitados no formulário, a posição de rolagem e o foco no campo.
- **FR-1032**: A abertura da ajuda rápida MUST ser possível por toque e por navegação de teclado/D-pad, com rótulo semântico que identifique o campo a que se refere.

### Offline, dados e restrições técnicas

- **FR-1033**: A central MUST funcionar integralmente sem conexão: abrir, navegar, pesquisar, abrir figuras, consultar FAQ e histórico.
- **FR-1034**: A feature MUST NOT exigir permissão nova, conexão de rede, conta, telemetria ou serviço externo obrigatório.
- **FR-1035**: A feature MUST NOT alterar esquema de banco, migração, dados existentes, regras de negócio, backup, importação ou relatórios; o histórico de leitura é preferência local e não entra no backup (D-06).
- **FR-1036**: A feature MUST NOT alterar `applicationId`, nome do aplicativo, versão publicada ou identidade visual definida na Constituição.
- **FR-1037**: Todo texto de interface da central MUST estar em pt-BR nos recursos localizáveis do aplicativo.
- **FR-1038**: A feature MUST reutilizar os componentes de tela, tema e navegação existentes, sem criar uma segunda linguagem visual (Art. VII.9) nem uma segunda implementação de busca, índice ou apresentação de artigo.
- **FR-1039**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado (Art. V.4).
- **FR-1040**: A central MUST atender aos requisitos de acessibilidade do aplicativo: alvos de 48 dp, rótulos semânticos, contraste ≥ 4.5:1, respeito à fonte do sistema e ordem de foco coerente.

### Requisitos não funcionais

- **NFR-1001**: Abrir a central MUST exibir o índice em até **300 ms**; abrir um capítulo MUST exibir o texto em até **300 ms**; pesquisar MUST atualizar os resultados em até **200 ms** para o manual completo. Nenhuma dessas operações MUST deixar a interface sem responder por mais de 100 ms.
- **NFR-1002**: O pacote de ajuda embarcado MUST acrescentar **no máximo 12 MB** ao tamanho do APK (meta provisória, a confirmar por medição), incluindo as figuras referenciadas **copiadas sem re-codificação** (D-02, R-05 do plano).
- **NFR-1003**: A memória usada pelas figuras MUST ser proporcional ao que está visível: figuras fora da tela não MUST permanecer carregadas.
- **NFR-1004**: A leitura de um capítulo MUST permanecer fluida com a fonte em 200% e com figuras: nenhum congelamento perceptível, nenhum salto de rolagem ao abrir a figura.
- **NFR-1005**: A central MUST funcionar offline e MUST NOT depender de nenhum recurso remoto em nenhum de seus fluxos (Art. VI.10).
- **NFR-1006**: O conteúdo embarcado MUST ter **0 referências internas quebradas** (capítulo, figura ou âncora citada e inexistente) e **0 capítulos não históricos ausentes** do índice.
- **NFR-1007**: A ajuda rápida MUST abrir em até **200 ms** e MUST NOT provocar perda de dados digitados em nenhuma abertura ou fechamento.
- **NFR-1008**: O histórico de leitura MUST sobreviver ao encerramento do processo e MUST NOT crescer além do limite definido (5 entradas).

### Key Entities

- **Tópico (capítulo)**: unidade de conteúdo derivada de um capítulo não histórico do manual, com título, número, seções, figuras, telas associadas e posição no índice.
- **Grupo**: agrupamento temático de tópicos, usado no índice e na leitura sequencial (D-07).
- **Mapa tela → tópico**: associação entre cada destino do host de navegação e um capítulo, por relação **principal** (campo `tela` do capítulo) ou **mãe** (campo `cobre`), com no máximo uma relação por destino (D-08); alimenta a ajuda contextual e a verificação de cobertura. Capítulos de assunto não entram no mapa (D-08).
- **Entrada de ajuda rápida**: par campo → explicação/regra/exemplo proveniente do tópico do formulário, ligado pelo identificador estável da linha de «Elementos da tela».
- **Resultado de pesquisa**: tópico e trecho correspondentes ao termo, com posição do trecho no tópico.
- **Entrada de histórico**: tópico consultado e data/hora do último acesso, até 5 entradas, em preferência local.
- **Identificação do manual**: versão declarada do manual, carimbo único de geração (commit e data) e versão do aplicativo vinda do build, exibidos na central.

## Window Classes *(obrigatório pela Art. VII.2)*

| Classe de janela | Comportamento da central de ajuda |
|---|---|
| **Compacta** (< 600 dp) | Índice e capítulo ocupam a tela inteira; navegação por empilhamento (índice → capítulo → pesquisa). Texto em coluna única, figuras na largura disponível, ações no topo com alvos de 48 dp. |
| **Média** (600–839 dp) | Lista-detalhe: índice/grupos à esquerda, capítulo à direita; pesquisa acima do conteúdo; largura de leitura limitada; resultados da pesquisa na coluna do índice. |
| **Expandida** (≥ 840 dp) | Lista-detalhe com painel de índice mais largo e conteúdo com largura máxima de leitura; figuras limitadas à coluna de texto; nenhum texto esticado pela tela inteira. |
| **Paisagem / altura compacta** | Índice e conteúdo roláveis, ações sempre alcançáveis; nada sob insets ou sob a dobra; figura visível junto do texto que a cita. |
| **Fonte 200% e tema escuro** | Títulos, parágrafos, legendas, trechos destacados e ações legíveis; títulos longos quebram em mais de uma linha sem truncar informação essencial. |
| **Dobra / duas janelas** | Conteúdo respeita a dobradiça/separador; nenhuma ação ou texto obrigatório fica sob a dobra. |

## Success Criteria *(mandatory)*

- **SC-1001**: 100% da central funciona em modo avião: abrir, navegar no índice, abrir capítulos, ver figuras, pesquisar, abrir FAQ e usar o histórico; 0 requisições de rede.
- **SC-1002**: O usuário consegue ir de Ajustes ao texto de um capítulo em **até 3 toques** (opção, grupo/capítulo, capítulo) e voltar sem perder o estado da tela de origem.
- **SC-1003**: 100% dos capítulos não históricos do manual aparecem no índice e são alcançáveis pela leitura sequencial; **0** capítulos históricos aparecem (D-04).
- **SC-1004**: **0** destinos do host de navegação sem `tela` nem `cobre`, **0** destinos declarados em mais de um lugar, **0** capítulos não históricos em estado indefinido (sem `tela`/`cobre` e sem marca `assunto`), **0** capítulos com estado contraditório (`assunto` junto de `tela`/`cobre`) e **0** referências internas quebradas (FR-1015, FR-1016, NFR-1006).
- **SC-1005**: Uma busca por termo existente mostra resultados a partir do primeiro caractere em 100% dos casos, e o refinamento a cada caractere é perceptível, sem Enter.
- **SC-1006**: Buscar com caixa diferente ou sem acento devolve o mesmo conjunto de resultados em 100% dos casos.
- **SC-1007**: 100% das buscas sem correspondência exibem a mensagem de nenhum resultado, distinta do estado inicial, com caminho para limpar e voltar ao índice.
- **SC-1008**: 100% dos toques em resultado abrem o tópico no trecho correspondente.
- **SC-1009**: Em **100%** das telas cobertas, o botão de ajuda abre o capítulo correto; fechar a ajuda devolve a tela de origem com os dados digitados preservados (0 perdas).
- **SC-1010**: A central e a ajuda rápida funcionam nas classes compacta, média e expandida, retrato e paisagem, temas claro e escuro, fonte 100% e 200%, sem corte, sobreposição ou rolagem horizontal não intencional.
- **SC-1011**: Nenhuma regressão: suíte existente verde; nenhum teste removido, ignorado ou afrouxado; `git diff` sem alteração de esquema, migração, permissão, `applicationId` ou nome do aplicativo.
- **SC-1012**: O conteúdo embarcado é comprovadamente derivado do manual oficial: a verificação compara o `manual.sha256` e o carimbo do pacote **empacotado** com o hash e o commit atuais da fonte e **falha quando divergirem**, passando depois de regenerar (FR-1012, ADR-007).
- **SC-1013**: O crescimento do APK atribuível à ajuda é medido e registrado; se exceder 12 MB, a spec MUST ser revista antes da conclusão (NFR-1002).
- **SC-1014**: Tempos de abertura, troca de capítulo e pesquisa são medidos em aparelho/emulador e registrados, conforme NFR-1001.

## Assumptions

- **Ponto de entrada**: Ajustes é o hub das opções do aplicativo e recebe a opção «Ajuda e Manual»; não há sexta aba (D-01).
- **Fonte**: o manual é Markdown com blocos HTML para figuras, e continuará sendo o documento oficial de leitura humana; o app não é editor de conteúdo.
- **Geração**: a conversão acontece na compilação, com o manual e o código no mesmo repositório; o pacote gerado não é editado à mão.
- **Marcação**: a fonte passará a marcar capítulos históricos, a declarar em cada capítulo o destino do seu assunto (`tela`), as telas que ele cobre (`cobre`) ou, quando não houver tela, a marca `assunto`, e a dar identificador estável a cada linha de «Elementos da tela»; essa marcação é documental e não altera o texto lido pelo usuário no PDF/Markdown.
- **Telas cobertas**: o conjunto é o dos destinos do host de navegação, lidos do próprio aplicativo; cada destino precisa de capítulo principal ou de capítulo-mãe declarado, e a verificação falha para destino sem mapa. Novas telas entram na verificação no mesmo momento em que forem criadas (FR-1016).
- **Ajuda rápida — escopo inicial**: os campos dos formulários de modelo, variante e exemplar que tiverem identificador nas linhas de «Elementos da tela», porque são os que o pedido cita e os que têm explicação no manual; os demais formulários entram quando tiverem identificador e explicação na fonte.
- **Histórico**: até 5 entradas, em preferência local, fora do backup (D-06); não é sincronizado nem exportado.
- **Pesquisa**: o volume do manual (35 capítulos, ~3.400 linhas) permite pesquisa em memória com resposta na meta, sem criar índice persistente no banco da coleção.
- **Figuras**: as 69 capturas somam 7,8 MB; apenas as referenciadas por capítulos não históricos entram no pacote, **como estão** — a geração não re-codifica imagens para não introduzir dependência de imagem no build (R-05 do plano, ADR-007); o impacto no APK é medido (SC-1013) e, se exceder a meta, a spec é revista antes da conclusão.
- **Acessibilidade**: vale o padrão já praticado no app — 48 dp, rótulos semânticos, contraste e respeito à fonte do sistema.
- **Escopo**: a entrega é de leitura e navegação; não altera negócio, banco, permissões ou dependências obrigatórias de terceiros.

## Riscos e possíveis regressões

| Risco | Impacto | Mitigação |
|---|---|---|
| Duas versões do manual (uma no app, outra em `docs/`) | Divergência crescente e conteúdo errado no app | Fonte única e geração no build com verificação de atualização (FR-1011, FR-1012, SC-1012) |
| Manual desatualizado em relação ao app (DG-01, DG-02) | Ajuda ensina comportamento que não existe | Corrigir a fonte antes de concluir (FR-1017) e verificação de telas sem capítulo (FR-1016) |
| Capítulo histórico exibido por engano | Usuário procura tela removida | Marcação na fonte e exclusão verificável (FR-1013, SC-1003) |
| Tamanho do APK com 7,8 MB de figuras | Download e instalação maiores | Incluir apenas figuras de capítulos não históricos, **sem re-codificação** (ADR-007); medir e comparar com a meta (NFR-1002, SC-1013) |
| Conversão de Markdown/HTML com figuras e tabelas | Layout quebrado, tabela ilegível, legenda perdida | Testes de conteúdo com capítulos de referência; renderização adaptativa de tabelas (FR-1019) |
| Ajuda contextual apontando para o capítulo errado | Usuário lê o assunto errado e perde confiança | Mapa tela → tópico explícito com precedência `tela` > `cobre` e verificação de cobertura e ambiguidade (FR-1015, FR-1016, FR-1016a, SC-1009) |
| Ajuda rápida em formulário aberto | Perda do que foi digitado | Abrir/fechar sem navegar; teste de preservação de dados (FR-1031, NFR-1007) |
| Pesquisa lenta com manual completo | Sensação de travamento | Meta de 200 ms, atualização incremental e medição registrada (NFR-1001, SC-1014) |
| Novas telas sem capítulo | Ajuda contextual some silenciosamente | Verificação no build/teste que lista telas sem capítulo (FR-1016) |
| Alteração de navegação existente | Regressão em todo o app | Nenhuma aba nova, nenhuma rota ou ação existente alterada; o botão de ajuda é apenas somado ao topo (FR-1003, FR-1007, SC-1011) |

## Plano de testes (resumo; detalhamento em `/speckit-tasks`)

| Nível | O que cobre |
|---|---|
| Conversão e integridade do conteúdo | Geração do pacote; capítulos não históricos presentes; históricos excluídos; telas sem capítulo; referências e figuras quebradas; carimbo único de versão exibido junto da versão declarada do manual e da versão do aplicativo; verificação do pacote empacotado contra o hash e o commit atuais da fonte (FR-1011–FR-1019, NFR-1006, SC-1012) |
| Busca no manual | Primeiro caractere, refino, remoção, caixa, acentuação, termos parciais, trecho destacado, abertura no ponto, nenhum resultado, exclusão do capítulo histórico (FR-1021–FR-1028, SC-1005–SC-1008) |
| Navegação e ajuda contextual | Ajustes → central, índice, leitura sequencial, voltar preservando estado, botão de ajuda em cada tela coberta, precedência `tela` > `cobre`, abertura do capítulo-mãe no início, ambiguidade de declaração, capítulo de assunto nunca aberto pela ajuda (FR-1001–FR-1007, FR-1015, FR-1016, FR-1016a, SC-1002, SC-1009) |
| Ajuda rápida de campos | Abrir/fechar sem perder dados, foco de retorno, conteúdo vindo do manual pelo identificador estável, campo sem identificador sem ajuda, teclado/D-pad (FR-1029–FR-1032, NFR-1007) |
| Histórico e FAQ | Ordem, limite de 5, persistência após encerrar o processo, limpeza com confirmação, itens de FAQ agrupados pelos grupos do índice e ligados ao capítulo e à posição do item (FR-1008, FR-1009, NFR-1008) |
| Offline | Modo avião: abrir, navegar, pesquisar, figuras, FAQ, histórico; sem permissão nova (FR-1033, FR-1034, SC-1001) |
| Janelas, tema e acessibilidade | Compacta/média/expandida, retrato/paisagem, dobra, tema claro/escuro, fonte 100%/200%, TalkBack e D-pad, alvos de 48 dp (FR-1040, SC-1010) |
| Desempenho | Abertura, troca de capítulo, pesquisa e ajuda rápida medidos e registrados; tamanho do APK (NFR-1001–NFR-1004, SC-1013, SC-1014) |
| Regressão | Suíte existente verde; navegação, Ajustes e formulários inalterados; `git diff` sem esquema, permissão, `applicationId` ou nome (FR-1007, FR-1035, FR-1036, FR-1039, SC-1011) |

## Matriz de rastreabilidade

| Requisito | Princípio | Verificação |
|---|---|---|
| FR-1001–FR-1007 | Art. IV.5, VII.5, VII.9 | Testes instrumentados de entrada, índice, leitura e volta; regressão da navegação |
| FR-1008–FR-1010 | Art. IV.7, VI.10 | Testes de histórico, FAQ e identificação de versão |
| FR-1011–FR-1020 | Art. I, II.5, VI.10, V.1, G6 | Testes de geração, cobertura tela → capítulo, conteúdo histórico e `git diff` |
| FR-1021–FR-1028 | Art. IV.7, VII.10 | Testes de busca (primeiro caractere, caixa, acento, parcial, trecho, vazio) |
| FR-1029–FR-1032 | Art. IV.6, IV.7 | Testes de ajuda rápida e preservação de dados |
| FR-1033–FR-1040 | Art. I, IV.1, IV.6, V.4, VI.1, VI.10, VII.9, VII.10 | Teste offline, suíte de regressão, `git diff`, testes de acessibilidade |
| NFR-1001–NFR-1008 | Art. V.8, V.9, R.7 | Medições reproduzíveis registradas |

## Plano preliminar de implementação *(detalhamento na fase `/speckit-plan`)*

1. **Diagnóstico e fonte**: corrigir no manual as divergências DG-01 a DG-05; acrescentar marcação de capítulos históricos e a associação capítulo ↔ telas nos campos `tela`/`cobre` (D-08); conferir a estrutura de grupos contra os capítulos reais.
2. **Conversão**: definir o formato do pacote de ajuda e a rotina de geração a partir do manual, incluindo tópicos, seções, figuras, FAQ, índice e identificação de versão; incluir verificação de atualização no build.
3. **Conteúdo embarcado**: empacotar apenas capítulos não históricos e as figuras referenciadas, copiadas sem re-codificação (ADR-007); medir o impacto no tamanho do APK.
4. **Leitura**: tela de índice por grupos, tela de capítulo com as seções do manual, figuras com legenda, leitura sequencial e rodapé de versão.
5. **Pesquisa**: campo na central, resultados incrementais com título e trecho, caixa/acento/parcial, abertura no ponto e estados vazio/sem resultado.
6. **Ajuda contextual**: botão nas telas cobertas, mapa tela → tópico, abertura direta do capítulo e retorno preservando estado.
7. **Ajuda rápida de campos**: acesso nos formulários de modelo, variante e exemplar, conteúdo do manual, sem perder dados.
8. **FAQ e histórico**: visões derivadas de problemas comuns/mensagens; histórico local de até 5 tópicos com limpeza.
9. **Adaptação e acessibilidade**: lista-detalhe em janelas maiores, coluna única na compacta, paisagem, dobra, temas, fonte 200%, TalkBack/D-pad e alvos de 48 dp.
10. **Verificação**: testes automatizados (conteúdo, busca, navegação, ajuda contextual, ajuda rápida, histórico, offline), medições de tempo e tamanho, regressão completa e `git diff` de garantia.

## Critérios de conclusão

- Central de ajuda acessível por Ajustes e por ajuda contextual, com manual completo, índice por grupos, pesquisa, FAQ, solução de problemas, histórico e identificação de versão, tudo offline.
- Ajuda rápida disponível nos formulários de modelo, variante e exemplar, preservando dados digitados.
- Conteúdo integralmente derivado do manual oficial, com verificação de sincronização no build e nenhum texto de manual no código.
- DG-01 a DG-05 corrigidas na fonte; capítulo histórico excluído do app; cobertura tela ↔ capítulo em 100% das telas cobertas.
- Testes automatizados do conteúdo, da busca, da navegação, da ajuda contextual e da ajuda rápida verdes, sem remover, ignorar ou afrouxar testes existentes.
- Verificação nas classes compacta, média e expandida, retrato e paisagem, temas claro e escuro e fonte 200%, sem corte, sobreposição ou ação inalcançável.
- Tempos de abertura/pesquisa e tamanho do APK medidos e registrados; meta de 12 MB confirmada ou revisada com justificativa.
- `git diff` sem alteração de esquema, migração, dependência obrigatória, permissão, `applicationId` ou nome do aplicativo.
