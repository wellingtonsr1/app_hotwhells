# Feature Specification: Baseline verificável de build, lint e testes

**Feature Branch**: `016-baseline-verificavel`

**Created**: 2026-12-07

**Status**: Executado, aguardando revisão — 30 tarefas concluídas; resultado em `docs/validacao.md` (identificador `016-2026-12-07-020547`) · os logs `build-logs/016-*` citados não estão mais na pasta

**Input**: User description: "Etapa 0 — Baseline verificável (bloqueante para as demais): registrar build/lint/testes atuais. Problemas: AF-15 (status divergente). Módulos: todos. Benefícios: toda correção passa a ter 'antes/depois'. Dependências: JDK 17 + SDK 36. Riscos: falhas pré-existentes (T501). Esforço: P. Testes: `assembleDebug`, `lint`, `:core:*:test`, `:app:testDebugUnitTest`; guardar log. Conclusão: relatório com hashes, data, contagens e falhas nomeadas."

## Contexto e problema

A auditoria de 2026-12-04 registrou que os números de qualidade do projeto divergem entre
documentos e realidade (**AF-15**): o `README.md` afirma 118 testes unitários, 32 instrumentados e
6 avisos, enquanto a auditoria encontrou 529/360 e 27 avisos; `docs/avaliacao-app.md` descreve
achados já corrigidos. Além disso, as 4 falhas pré-existentes da spec 007 (**T501**, registradas em
27/11 — 3 em `DataControlRepositoryTest` e 1 em `RestorePerformanceTest`) **não foram
reexecutadas**, portanto o estado atual é desconhecido.

Sem um retrato confiável do ponto de partida, nenhuma correção das etapas seguintes pode provar
"antes/depois", e uma falha antiga pode ser confundida com regressão nova — ou uma regressão real
pode ser aceita como "já existia".

Esta etapa é **bloqueante** para as demais e tem escopo de **registro**, não de correção.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Registrar o estado real antes de corrigir qualquer coisa (Priority: P1)

O mantenedor executa um único procedimento documentado e obtém um relatório do estado atual do
projeto: commit exato, ambiente, resultado do build, do lint e dos testes unitários, contagens por
módulo e **cada falha nomeada**. O relatório fica registrado na documentação de validação.

**Why this priority**: é a razão de existir da etapa. Sem ele, todo o restante do plano de evolução
fica sem base comparável e o AF-15 continua sem fonte de verdade.

**Independent Test**: executar o procedimento em uma cópia limpa do repositório e conferir que o
relatório contém todos os campos exigidos, que os números batem com a execução e que cada falha
aparece pelo nome.

**Acceptance Scenarios**:

1. **Given** o repositório no commit atual e o ambiente com JDK 17 e SDK 36, **When** o mantenedor
   executa o procedimento de baseline, **Then** o relatório registra commit, data/hora com fuso,
   JDK, SDK, versão do Gradle, resultado e duração de cada etapa, e contagens de testes e lint.
2. **Given** que existam falhas de teste, **When** o baseline termina, **Then** cada falha aparece
   identificada por módulo, classe e método, com a causa, e classificada como pré-existente ou nova.
3. **Given** que o documento `README.md` afirme números diferentes dos medidos, **When** o relatório
   é escrito, **Then** a divergência é registrada com os números antigos, os medidos e a data.

---

### User Story 2 - Repetir e comparar sem reconstruir contexto (Priority: P2)

O mantenedor repete o baseline depois de uma correção e compara os dois relatórios para provar o
"antes/depois" sem recontar nada manualmente.

**Why this priority**: é o benefício declarado da etapa e o que sustenta as etapas seguintes. Sem
estrutura estável, o relatório vira um texto avulso que não serve para comparação.

**Independent Test**: rodar o baseline duas vezes no mesmo commit e comparar as contagens; depois
introduzir uma mudança controlada em um teste de mentira (em cópia descartável) e verificar que a
diferença aparece no relatório como falha nova, sem confundir com a lista pré-existente.

**Acceptance Scenarios**:

1. **Given** dois relatórios do mesmo commit, **When** são comparados, **Then** todas as contagens
   de testes e lint coincidem e a lista de falhas nomeadas é idêntica.
2. **Given** um relatório anterior com falhas pré-existentes, **When** o mantenedor roda o baseline
   após uma correção, **Then** cada falha é classificada como "ainda presente", "corrigida" ou
   "nova", referenciando o relatório anterior.
3. **Given** que uma falha pré-existente não se reproduza, **When** o baseline termina, **Then** o
   relatório declara explicitamente que ela não se reproduziu, sem removê-la do histórico.

---

### User Story 3 - Não mascarar nem afrouxar o que já está vermelho (Priority: P3)

Qualquer pessoa que leia o relatório entende o que está quebrado, o que é antigo e o que não foi
executado — sem que testes tenham sido ignorados, lint suprimido ou falhas escondidas atrás de
uma contagem.

**Why this priority**: protege o Artigo III.11 e V.8/V.9 da constituição e evita que o baseline se
torne um mecanismo de "destravar" o build.

**Independent Test**: inspecionar o relatório e o diff do commit de baseline e confirmar que não há
teste removido/ignorado, nem supressão de lint, nem etapa registrada como "passou" sem execução.

**Acceptance Scenarios**:

1. **Given** uma etapa que não pôde ser executada (ambiente incompleto, tempo esgotado, erro de
   infraestrutura), **When** o relatório é escrito, **Then** ela aparece como "não executada" com o
   motivo, nunca como aprovada.
2. **Given** o commit de baseline, **When** seu diff é inspecionado, **Then** ele contém apenas
   documentação e evidências — nenhuma mudança de código de produção, teste, build, dependência,
   regra ou supressão de lint.
3. **Given** que o build de debug falhe, **When** o baseline termina, **Then** a falha é registrada
   como resultado do build e as demais etapas ainda são tentadas e registradas.

---

### Edge Cases

- **Árvore de trabalho suja**: se houver arquivos alterados ou não rastreados, o relatório registra
  a lista e marca o resultado como **provisório**, pois contagens podem não corresponder ao commit;
  o baseline definitivo exige árvore limpa.
- **Falha que desaparece**: uma falha pré-existente de T501 pode ter sido corrigida por outra etapa
  ou não se reproduzir; o relatório diz isso explicitamente em vez de silenciar.
- **Ambiente diferente do registrado**: JDK, SDK, build-tools ou versão do Gradle divergentes do
  baseline anterior tornam durações e avisos não comparáveis; o relatório marca a diferença.
- **Aquecimento de cache/daemon**: a primeira execução pode ser mais lenta; durações variam, mas as
  contagens de testes e a lista de falhas são normativas.
- **Teste instável**: uma falha que não se repete em execução explícita de reprodutibilidade é
  registrada como falha observada + instabilidade, nunca como verde.
- **Etapa interrompida**: se o processo for cancelado, o relatório parcial identifica até onde foi e
  não é aceito como baseline.
- **Log ausente ou sobrescrito**: cada execução usa nomes de arquivo únicos; um relatório que aponta
  para log inexistente é inválido.
- **Falha de infraestrutura** (sem rede para dependências, sem SDK, sem espaço): registrada como
  "não executada" com o motivo; não conta como verde nem como vermelho de produto.
- **Build de release**: não faz parte desta etapa; só o build de debug é medido.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: O baseline MUST ser registrado em `docs/validacao.md` como uma **subseção datada
  própria**, antes de qualquer correção das etapas seguintes. Execuções anteriores MUST NOT ser
  sobrescritas: cada repetição acrescenta uma subseção nova com data e commit.
- **FR-002**: O relatório MUST identificar o estado do repositório: hash do commit medido (HEAD),
  hash do commit que adiciona o relatório quando diferente, branch, se a árvore estava limpa e, se
  não estava, a lista de arquivos alterados/não rastreados.
- **FR-003**: O relatório MUST identificar o ambiente: data/hora com fuso, sistema operacional,
  versão do JDK, versão do Android SDK e das build-tools, e versão do Gradle usada.
- **FR-004**: O baseline MUST executar e registrar o build de debug, incluindo resultado, duração,
  caminho, tamanho e hash SHA-256 do APK gerado.
- **FR-005**: O baseline MUST executar e registrar o lint de debug, incluindo resultado, total de
  erros e avisos, e cada aviso pela **regra + arquivo** (a linha é informativa), para permitir
  comparação de conjunto sem que um deslocamento de linha pareça aviso novo.
- **FR-006**: O baseline MUST executar e registrar os testes unitários de todos os módulos `core:*`
  e os testes unitários de debug do módulo `app`, com contagens separadas de executados, aprovados,
  falhos e ignorados por módulo, além do total.
- **FR-007**: Cada falha de teste MUST ser nomeada individualmente por módulo, classe e método e,
  quando o teste for parametrizado, pelo identificador da iteração/parâmetro, com a mensagem/causa
  observada; é proibido representar falhas apenas por contagem agregada.
- **FR-008**: Cada falha MUST ser classificada como **pré-existente** (com referência ao registro
  de T501 de 27/11) ou **nova**, e o relatório MUST declarar explicitamente as falhas de T501 cujo
  estado atual é "não reproduzida".
- **FR-009**: O relatório MUST declarar as etapas **não executadas** com o motivo (ambiente,
  timeout, falha de infraestrutura), sem apresentá-las como aprovadas.
- **FR-010**: O baseline MUST preservar os logs brutos de cada etapa em `build-logs/`, com nomes
  únicos que incluam a data, e o relatório MUST apontar para cada arquivo e seu SHA-256.
- **FR-011**: O procedimento MUST ser reexecutável a partir de comandos documentados no próprio
  relatório ou em documento referenciado, gerando a mesma estrutura de dados na mesma ordem.
- **FR-012**: Duas execuções no mesmo commit e ambiente MUST produzir as mesmas contagens de testes
  e o mesmo conjunto de avisos de lint; divergência MUST ser registrada como problema de
  reprodutibilidade, não normalizada.
- **FR-013**: O relatório MUST comparar os números medidos com os números declarados no
  `README.md` e em `docs/avaliacao-app.md`, registrando a divergência como evidência do AF-15,
  sem corrigir esses documentos nesta etapa.
- **FR-014**: O baseline MUST NOT alterar código de produção, testes, configuração de build,
  dependências, regras/supressões de lint ou comportamento do aplicativo; o commit de baseline
  contém somente documentação e evidências.
- **FR-015**: O baseline MUST NOT remover, ignorar, desabilitar ou afrouxar testes ou verificações
  para obter um resultado verde.
- **FR-016**: O relatório MUST declarar as limitações de comparabilidade: testes instrumentados e
  de aparelho não fazem parte desta etapa, e durações locais não são metas de desempenho.
- **FR-017**: O baseline MUST registrar o resultado mesmo quando uma execução falhar por completo,
  para que a falha seja visível e rastreável no histórico.
- **FR-018**: O baseline MUST NOT repetir testes automaticamente para obter verde; uma repetição
  só pode ocorrer como segunda execução explícita de reprodutibilidade, e os dois resultados
  (falha e eventual aprovação) MUST aparecer no relatório, com o teste marcado como instável.

### Key Entities

- **Relatório de baseline**: retrato de uma execução; identificado por data e commit; contém
  ambiente, etapas, contagens, falhas nomeadas, divergências documentais e limitações.
- **Medição de etapa**: uma etapa executada (build, lint, testes de um módulo), com resultado,
  duração, contagens e referência ao log bruto.
- **Registro de falha**: módulo, classe, método, identificador de iteração/parâmetro quando
  aplicável, mensagem/causa, classificação (pré-existente ou nova) e referência ao registro anterior
  quando aplicável.
- **Evidência**: arquivo de log ou artefato gerado, com caminho, tamanho e SHA-256.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Uma execução completa do baseline produz um relatório com **100% dos campos exigidos**
  (commit, ambiente, build, lint, testes, falhas e limitações), sem contagem manual.
- **SC-002**: **100% das falhas** de teste aparecem nomeadas individualmente; nenhuma é representada
  apenas por um total.
- **SC-003**: Duas execuções no mesmo commit e ambiente apresentam **zero divergência** nas
  contagens de testes e no conjunto de avisos de lint comparado por regra + arquivo.
- **SC-004**: O baseline é concluído em **uma única sessão** de trabalho na máquina de referência,
  com todas as etapas tentadas e registradas, inclusive as que falharem.
- **SC-005**: O commit de baseline tem **zero alteração** em código de produção, testes, build,
  dependências ou lint; o diff toca apenas documentação e evidências.
- **SC-006**: A divergência entre os números declarados no README/avaliação e os medidos fica
  registrada com os dois conjuntos de números e a data da medição.
- **SC-007**: As 4 falhas de T501 têm estado atual declarado como "presente" ou "não reproduzida",
  com evidência no log correspondente.

## Assumptions

- O ambiente de referência é a estação de desenvolvimento do mantenedor, com **JDK 17** e
  **Android SDK 36** já instalados; o baseline não instala toolchain.
- O projeto continua sem CI; a execução é local e manual, documentada para repetição.
- Somente testes unitários JVM entram no baseline; testes instrumentados, medições de aparelho e
  benchmark ficam para as etapas que os exigirem.
- `build-logs/` continua fora do controle de versão; o relatório versionado registra caminho e hash,
  e a repetição do procedimento é a garantia de reprodutibilidade.
- O lint é medido na variante debug, a mesma usada nos registros anteriores de avisos (27/28).
- As 4 falhas de T501 são o único conjunto pré-existente conhecido; qualquer outra falha encontrada
  é classificada como nova até prova em contrário.
- Não há mudança de escopo do produto: a etapa não corrige falhas, não atualiza README e não altera
  a experiência do aplicativo.

## Clarifications

### Session 2026-12-07

- **Q: Como comparar avisos de lint entre execuções?** → A: Por regra + arquivo, com a linha apenas
  informativa. Assim, mover código não cria divergência falsa e um aviso novo continua detectável.
- **Q: Como identificar uma falha de teste parametrizado?** → A: Classe + método + identificador da
  iteração/parâmetro; duas iterações que falham são duas falhas distintas.
- **Q: Repetir teste instável automaticamente?** → A: Não. A falha é registrada como observada; uma
  segunda execução explícita de reprodutibilidade registra os dois resultados e marca a
  instabilidade.
- **Q: Como identificar o commit medido quando o relatório é commitado depois?** → A: Registrar os
  dois hashes — o HEAD efetivamente medido e o commit que adiciona o relatório — quando forem
  diferentes.
- **Q: Onde ficam os relatórios das execuções repetidas?** → A: Cada execução ganha uma subseção
  datada própria em `docs/validacao.md`; nenhuma anterior é sobrescrita.

## Testes e verificação

- A própria etapa é a verificação: o relatório prova build, lint e testes com contagens, nomes e
  logs. Não se cria teste automatizado para o relatório nesta etapa.
- A conferência de conclusão é documental: relatório presente em `docs/validacao.md`, campos
  completos, logs com hash, falhas nomeadas, limitações declaradas e diff sem código.
- O procedimento deve poder ser repetido depois de cada etapa do plano de evolução, usando os
  mesmos comandos e a mesma estrutura, para gerar o "depois" comparável ao "antes".

## Fora de escopo

- Corrigir qualquer falha encontrada (incluindo as 4 de T501) — cada uma pertence à etapa do seu
  problema de origem ou à Etapa 8.
- Atualizar `README.md`, `docs/avaliacao-app.md` ou status de specs — Etapa 8.
- Criar CI, automação de relatório, dashboard ou dependência nova.
- Medir desempenho, memória, tamanho de APK de release ou testes instrumentados.
- Alterar `applicationId`, esquema, backup, permissões ou qualquer comportamento do aplicativo.
