# PROBLEMAS — SPEC 040 — Comprovantes de vendas e trocas

Severidades padronizadas: `Crítica`, `Alta`, `Média`, `Baixa`.
Escala de prioridade: `P0`, `P1`, `P2`, `P3`. (Critérios em `docs/testes/procedimentos/aftc/README.md`.)

Estados da correção: `ABERTO`, `EM_CORRECAO`, `CORRIGIDO`, `DESCARTADO`.
Estados da revalidação: `NAO_REVALIDADO`, `EM_REVALIDACAO`, `REVALIDADO_OK`, `REVALIDADO_FALHA`.

## Problemas identificados na Etapa 2 (testes funcionais)

### P-004 — Teste de integridade de backup espera schema 7 após a migração 7→8

- **Identificador:** P-004
- **Título:** `BackupIntegrityTest` falha com schemaVersion 7 vs 8
- **Descrição:** `BackupIntegrityTest.pacoteValidaComIndiceFtsNoSQLiteReal` espera `validated.summary.schemaVersion == 7`, mas com a migração 7→8 (SPEC 040) o backup gerado informa 8. O teste já foi alterado no working tree para incluir `MIGRATION_7_8`, porém a expectativa de versão permaneceu 7.
- **Severidade:** Média
- **Prioridade:** P1
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** backup/restauração — teste instrumentado
- **Requisito relacionado:** FR-757, FR-763; CA-721, CA-730
- **Teste relacionado:** `T040-055`, `T040-057`, `T040-058`
- **Passos para reprodução:** executar `BackupIntegrityTest.pacoteValidaComIndiceFtsNoSQLiteReal` em emulador.
- **Resultado esperado:** teste verde com a versão de schema atual (8) ou com contrato de backup atualizado.
- **Resultado obtido:** `java.lang.AssertionError: expected:<7> but was:<8>`.
- **Evidências:** `EV-004` (`evidencias/EV-004-app-instrumentado.log`).
- **Possível impacto:** suíte instrumentada vermelha; backup/restauração da SPEC 040 sem prova de restauração de comprovantes.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-005 — Teste instrumentado de encerramento automático de anúncios não reconhece a oferta de comprovante

- **Identificador:** P-005
- **Título:** `ExemplarAdAutoCloseFlowTest` aguarda «Venda concluída.» com o diálogo de oferta aberto
- **Descrição:** Após concluir a venda, o fluxo da SPEC 040 exibe o diálogo de oferta **Emitir comprovante** / **Concluir sem comprovante** (FR-745). A mensagem «Venda concluída.» só aparece após «Concluir sem comprovante». O teste existente `vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar` não trata o diálogo e fica em timeout aguardando «Venda concluída.». Não há defeito funcional no fluxo: a oferta aparece depois da persistência e a mensagem é preservada após a decisão.
- **Severidade:** Média
- **Prioridade:** P1
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** negociação/anúncios — teste instrumentado de regressão
- **Requisito relacionado:** FR-701, FR-745, FR-763; CA-701, CA-730
- **Teste relacionado:** `T040-055`, `T040-033`
- **Passos para reprodução:** executar `ExemplarAdAutoCloseFlowTest.vendaPelaNegociacaoEncerraOsDoisAnunciosAtivosDoExemplar` em emulador.
- **Resultado esperado:** teste atualizado conclui ou dispensa a oferta antes de aguardar a mensagem; suíte verde.
- **Resultado obtido:** `ComposeTimeoutException` após 15 s aguardando «Venda concluída.»; reprodutível em duas execuções.
- **Evidências:** `EV-004`, `EV-005`.
- **Possível impacto:** regressão instrumentada vermelha; comportamento real preservado (a oferta é requisito aprovado).
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-006 — Timeout intermitente no AdClosureFlowTest em execução de lote

- **Identificador:** P-006
- **Título:** `AdClosureFlowTest.outroMotivoExigeDescricaoValida` falhou uma vez em lote e passou na reexecução
- **Descrição:** Na execução de 35 testes instrumentados, `outroMotivoExigeDescricaoValida` estourou timeout de 15 s em `openAds` aguardando «Meus anúncios». Na reexecução isolada da classe, os 5 testes passaram (inclusive o mesmo teste, em 6,9 s). Indica instabilidade por concorrência/tempo de lote, não defeito funcional confirmado.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** anúncios — teste instrumentado
- **Requisito relacionado:** FR-763; CA-730
- **Teste relacionado:** `T040-055`
- **Passos para reprodução:** executar a suíte instrumentada completa em lote; repetir o teste isolado.
- **Resultado esperado:** teste estável em lote e isolado.
- **Resultado obtido:** falha intermitente em lote; aprovação na reexecução.
- **Evidências:** `EV-004`, `EV-005`.
- **Possível impacto:** ruído em CI; acompanhar recorrência.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

## Problemas identificados durante a revalidação e o fechamento (2026-12-30)

### P-009 — Android 8–9: salvar PNG não pedia permissão de armazenamento completa

- **Identificador:** P-009
- **Título:** Fluxo de salvamento PNG não solicitava `WRITE_EXTERNAL_STORAGE`/`READ_EXTERNAL_STORAGE` no Android 8–9
- **Descrição:** A tela de pré-visualização chamava `onAction(SAVE)` direto. No Android 8–9 o salvamento em `Pictures/DiecastCollector` falhava por permissão sem pedir autorização ao usuário; a string `receipt_error_permission` existia sem uso. No emulador API 26, só `WRITE` concedido não bastou para gravar (`FileNotFoundException: Permission denied`); com `READ` + `WRITE` gravou.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** comprovantes — salvar PNG no Android 8–9
- **Requisito relacionado:** FR-744, FR-759; CA-725
- **Teste relacionado:** `T040-030`
- **Passos para reprodução:** Em Android 8–9, configurar formato PNG e tocar Salvar sem permissão de armazenamento.
- **Resultado esperado:** Pedir READ+WRITE; se recusar, mensagem em pt-BR (`receipt_error_permission`) e nova tentativa segura; se aceitar, gravar o PNG na galeria.
- **Resultado obtido (antes):** erro genérico de salvamento sem pedido de permissão; com só WRITE, `Permission denied`.
- **Correção aplicada:** `ReceiptPreviewScreen` usa `RequestMultiplePermissions` para READ+WRITE em API < 29 e chama `onPngPermissionDenied()` na recusa; `ReceiptPreviewViewModel.onPngPermissionDenied()` exibe `receipt_error_permission`; `READ_EXTERNAL_STORAGE` (maxSdk 28) declarada no manifesto; testes de unidade e execução no API 26.
- **Evidências:** `EV-011`, `EV-013`.
- **Possível impacto:** usuário Android 8–9 não conseguia salvar PNG.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-010 — Alvo de toque do interruptor de opções abaixo de 48 dp

- **Identificador:** P-010
- **Título:** `OptionSwitch` expunha o `Switch` com 32 dp de altura
- **Descrição:** O teste de alvos mínimos (T040-052) mediu 32 dp no nó `OPTION_PHOTOS`; o alvo ficava abaixo dos 48 dp exigidos, embora a linha tivesse 48 dp.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** comprovantes — acessibilidade dos ajustes da prévia
- **Requisito relacionado:** FR-750; CA-724
- **Teste relacionado:** `T040-052`
- **Passos para reprodução:** Medir o nó `receipt_option_photos` na pré-visualização.
- **Resultado esperado:** Alvo de toque com pelo menos 48 dp e papel `Switch`.
- **Resultado obtido (antes):** altura real de 32 dp.
- **Correção aplicada:** a linha inteira é `toggleable` com `Role.Switch` e `heightIn(min = 48.dp)`, com a descrição no nó da linha; o `Switch` interno ficou visual, sem ação própria; teste instrumentado `assertHeightIsAtLeast(48.dp)`.
- **Evidências:** `EV-012`, `EV-014`.
- **Possível impacto:** dificuldade de toque para usuários com mobilidade reduzida.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-008 — Limpeza de vínculo inválido de comprovante no backup falhava por ordem de exclusão e contagem

- **Identificador:** P-008
- **Título:** `FileBackupService` deixava revisões/itens órfãos e rejeitava pacote com comprovante sem negociação
- **Descrição:** Ao validar backup com comprovante cujo vínculo de negociação não existe, a limpeza apagava o comprovante antes das revisões e o snapshot antes dos itens, deixando vínculos quebrados (`PRAGMA foreign_key_check`); além disso, a conferência de contagens do manifesto ocorria depois da limpeza e acusava divergência. O resultado era `BackupException` em vez de remover só o comprovante inválido com aviso (FR-758).
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** backup/restauração — vínculo inválido de comprovante
- **Requisito relacionado:** FR-758; CA-722
- **Teste relacionado:** `T040-042`
- **Passos para reprodução:** emitir comprovante, apagar a negociação mantendo snapshot/comprovante, gerar/restaurar backup.
- **Resultado esperado:** remover apenas comprovante/revisão/snapshot inválidos com aviso `RECEIPT_LINKS`, preservando dados válidos.
- **Resultado obtido (antes):** `O banco do backup tem 1 vínculo(s) quebrado(s)` e depois `A contagem de negotiation_snapshot no backup (0) não confere com o manifesto (1)`.
- **Correção aplicada:** exclusão do comprovante antes da revisão e do snapshot antes dos itens; conferência de contagens do manifesto antes da limpeza.
- **Evidências:** `EV-009` (`evidencias/EV-009-revalidacao-jvm.log`); `ReceiptBackupTest` 5/5 aprovados.
- **Possível impacto:** restauração de backup com comprovante corrompido era recusada; dados válidos preservados.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

## Problemas identificados na Etapa 3 (integridade e integração)

### P-007 — Restauração de backup com comprovantes sem teste automatizado de preservação

- **Identificador:** P-007
- **Título:** Sem prova de execução de restauração de backup com comprovantes, snapshots, revisões, preferências e logotipo
- **Descrição:** `ReceiptBackupTest` prova que o backup inclui tabelas, foto congelada e logotipo e exclui cache/temporários; `BackupServiceTest` prova restauração em geral, sem dados de comprovante. Não existe teste que crie backup com comprovantes, restaure em banco/arquivos descartáveis e verifique preservação de comprovantes/snapshots/revisões/preferências/logotipo, ausência de duplicidade/colisão e tratamento de backup antigo schema 7. O código (`FileBackupService`) trata o diretório `receipts` e vínculos inválidos com aviso `RECEIPT_LINKS`, mas a execução não foi comprovada.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** backup/restauração — comprovantes
- **Requisito relacionado:** FR-757, FR-758; CA-721, CA-722
- **Teste relacionado:** `T040-022`, `T040-042`
- **Passos para reprodução:** não há teste automatizado; ver revisão estática em `EV-007`.
- **Resultado esperado:** teste dedicado cria backup com comprovantes e restaura, conferindo dados/arquivos e backup schema 7.
- **Resultado obtido:** comportamento implementado e revisado estaticamente; restauração com comprovantes não executada.
- **Evidências:** `EV-007` (`evidencias/EV-007-integridade-revisao.txt`).
- **Possível impacto:** critério CA-722 sem evidência de execução; risco de regressão futura em restauração.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

## Problemas identificados na Etapa 1 (análise estática)

### P-001 — Documento público oculta o identificador da negociação, divergindo do texto da SPEC

- **Identificador:** P-001
- **Título:** Contrato/implementação ocultam o UUID da negociação no documento público
- **Descrição:** FR-712 e FR-715 pedem que o comprovante apresente o «identificador da negociação». O contrato `contracts/receipt-format.md` (atualizado na revisão visual de 2026-12-30, por instrução do usuário) define que o UUID completo da negociação é vínculo interno e MUST NOT aparecer no documento público, no resumo acessível nem no rodapé. O código segue o contrato (`ReceiptContentBuilder`/`ReceiptLayoutEngine` e testes de ocultação). A SPEC não foi atualizada para refletir a decisão.
- **Severidade:** Baixa
- **Prioridade:** P3
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** comprovante — identificação do documento
- **Requisito relacionado:** FR-712, FR-715, CA-704
- **Teste relacionado:** `T040-001`, `T040-004`, `T040-062`
- **Passos para reprodução:** comparar o texto de FR-712/FR-715 com `contracts/receipt-format.md` (linhas 19–22) e com o documento gerado.
- **Resultado esperado:** requisito e contrato devem dizer a mesma coisa sobre o identificador da negociação no documento.
- **Resultado obtido:** SPEC exige o identificador da negociação; contrato e implementação o ocultam do documento público (vínculo mantido em snapshot/comprovante/revisão). Decisão de revisão visual registrada em `specs/040-comprovantes-vendas-trocas/PROGRESSO.md` e `docs/testes/matrizes/040-comprovantes-vendas-trocas.md`.
- **Evidências:** `EV-001`; `specs/040-comprovantes-vendas-trocas/contracts/receipt-format.md` linhas 19–22; `docs/testes/matrizes/040-comprovantes-vendas-trocas.md` seção «Revisão visual».
- **Possível impacto:** divergência documental; risco de um teste futuro tratá-la como defeito funcional. Não afeta a emissão nem a rastreabilidade interna.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-003 — Teste de regressão de ajuda contextual falha com as rotas novas de comprovante

- **Identificador:** P-003
- **Título:** `HelpContextualCoverageTest` falha após adicionar `receipts/{negotiationId}` e `settings/receipts`
- **Descrição:** A suíte `:app:testDebugUnitTest` falha em 2 testes de `HelpContextualCoverageTest`: «cada rota resolve para o capitulo declarado no manifest» (esperado 45 rotas, obtido 47) e «metadados de tela e cobertura nao mudaram nem tem segunda associacao» (esperado 35 telas, obtido 36). O manifest de ajuda já contém o capítulo `42-comprovantes` com as duas rotas; os testes mantêm contagens fixas da situação anterior à SPEC 040. Resultado: build de testes unitários do app vermelho (520 testes, 2 falhas). Os 331 testes de domínio e 607 de dados passaram.
- **Severidade:** Média
- **Prioridade:** P1
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** ajuda contextual / regressão de testes do app
- **Requisito relacionado:** FR-762, FR-763; CA-730
- **Teste relacionado:** `T040-055`, `T040-056`
- **Passos para reprodução:** executar `JAVA_HOME=... ./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.help.HelpContextualCoverageTest"`.
- **Resultado esperado:** suíte existente verde, com contagens/metadados de ajuda atualizados para incluir o capítulo e as rotas da SPEC 040.
- **Resultado obtido:** 2 falhas (`expected: 45 but was: 47`; `expected: 35 but was: 36`); demais 518 testes do app passaram.
- **Evidências:** `EV-002` (`evidencias/EV-002-jvm-testes.log`).
- **Possível impacto:** build/CI vermelho e sinal de manutenção de testes pendente; a ajuda contextual em si existe para as rotas novas (capítulo 42).
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`

### P-002 — Horário 00:00 exibido em venda concluída com data explícita sem hora

- **Identificador:** P-002
- **Título:** Comprovante pode mostrar horário 00:00 não informado pelo usuário
- **Descrição:** FR-712 pede data e horário da negociação. A regra existente de `closeSale` grava `closed_at` à meia-noite quando a data é informada sem hora; o comprovante exibe esse horário (00:00) como horário da negociação. O dado não foi inventado pelo comprovante, mas pode ser lido como horário real. Limitação já registrada em `specs/040-comprovantes-vendas-trocas/PROGRESSO.md`.
- **Severidade:** Média
- **Prioridade:** P2
- **Data de abertura:** 2026-12-30
- **Data de correção:** 2026-12-30
- **Data de revalidação:** 2026-12-30
- **Funcionalidade afetada:** comprovante — data/horário da negociação
- **Requisito relacionado:** FR-711, FR-712, CA-704; Edge Case «Venda sem data explícita»
- **Teste relacionado:** `T040-041`
- **Passos para reprodução:** concluir venda informando apenas a data (sem hora); emitir o comprovante; conferir o campo Horário.
- **Resultado esperado:** apresentar data/hora fiel ao registrado, sem induzir a um horário que o usuário não informou (ex.: exibir só a data quando o horário não foi informado, ou documentar a regra como aceita).
- **Resultado obtido:** exibe o horário gravado em `closed_at` (00:00) — a confirmar em execução na Etapa 2.
- **Evidências:** `EV-001`; `PROGRESSO.md` da SPEC 040 (limitação conhecida).
- **Possível impacto:** imprecisão percebida pelo destinatário do comprovante; sem impacto em integridade de dados.
- **Estado da correção:** `CORRIGIDO`
- **Estado da revalidação:** `REVALIDADO_OK`
