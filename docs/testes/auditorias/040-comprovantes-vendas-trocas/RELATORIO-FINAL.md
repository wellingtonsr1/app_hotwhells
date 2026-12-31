# RELATÓRIO FINAL DA AFTC — SPEC 040 — Emissão opcional de comprovantes de vendas e trocas

## 1. Identificação

- **Feature:** Emissão opcional de comprovantes de vendas e trocas
- **SPEC relacionada:** `specs/040-comprovantes-vendas-trocas/spec.md`
- **Diretório da auditoria:** `docs/testes/auditorias/040-comprovantes-vendas-trocas/`
- **Versão do procedimento AFTC:** 1.1
- **Período:** 2026-12-30 a 2026-12-30

## 2. Escopo auditado

Funcionalidade da SPEC 040: emissão opcional, visualização, salvamento, compartilhamento, impressão e reemissão de comprovantes particulares de vendas e trocas. Inclui elegibilidade, opcionalidade, integridade dos dados, conteúdo fiel (venda, troca, legado), preservação histórica (snapshot e foto congelada), identificação e revisões, personalização e privacidade, pré-visualização, PDF/PNG, entrega nativa, erros, interface, acessibilidade, migração 7→8, backup e regressões relacionadas (negociação, anúncios, ajuda contextual).

Auditoria somente leitura: nenhum código, spec, requisito ou dado real foi alterado; nenhum commit/push/merge foi feito.

## 3. Ambiente utilizado

- JVM com JDK 17 (`JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2`); Gradle do projeto.
- Emulador Android `emulator-5554` (AVD `hotwheels_test`, API 36, 1080x2400), com TalkBack e serviço de impressão instalados.
- Testes JVM/Robolectric e testes instrumentados com dados fictícios e bancos/arquivos descartáveis; nenhum dado real do acervo.
- Branch `main`, commit `d0d20a3` + alterações da SPEC 040 no working tree (sem commit).

## 4. Etapas executadas

| Etapa | Descrição | Estado | Resumo |
|---|---|---|---|
| 1 | Análise e planejamento | CONCLUÍDA | SPEC, planos, contratos, código e testes mapeados; matriz com 68 cenários; problemas estáticos `P-001` e `P-002` |
| 2 | Testes funcionais | CONCLUÍDA | JVM: domínio 331/0 falhas, dados 607/0, app 520 com 2 falhas (`P-003`); instrumentados: render 7/0, app 35 com 3 falhas (`P-004`, `P-005`, `P-006`); reexecução (EV-005); manual OK (EV-006) |
| 3 | Integridade e integração | CONCLUÍDA | Reuso de EV-002/EV-004: migração 7→8, unicidade/FK, idempotência/concorrência, transações/rollback, recuperação, snapshot imutável, backup de conteúdo; restauração com comprovantes sem teste (`P-007`) |
| 4 | UX, acessibilidade, regressão e relatório final | CONCLUÍDA | 16 testes de UI aprovados com fonte 200% e tema escuro (EV-008); documento mantém fundo branco; matriz consolidada; relatório emitido |

## 5. Cobertura

- **Testes planejados (Total):** 68
- **Não aplicáveis:** 0 (0%)
- **Total aplicável (Total − Não aplicáveis):** 68
- **Aprovados:** 57 (83,8%)
- **Reprovados:** 1 (1,5%) — `T040-055`
- **Bloqueados:** 0 (0%)
- **Em execução:** 0 (0%)
- **Necessitam revalidação:** 0 (0%)
- **Não executados:** 10 (14,7%) — `T040-017`, `T040-022`, `T040-029`, `T040-030`, `T040-040`, `T040-041`, `T040-042`, `T040-043`, `T040-047`, `T040-052`
- **Pendentes:** 0 (0%)
- **Cobertura de execução ((Aprovados + Reprovados) ÷ Total aplicável):** 85,3%
- **Taxa de aprovação (Aprovados ÷ Total aplicável):** 83,8%

## 6. Problemas

| Severidade | Aberto | Em correção | Corrigido (não revalidado) | Em revalidação | Revalidado OK | Revalidado falha | Descartado |
|---|---:|---:|---:|---:|---:|---:|---:|
| Crítica | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Alta | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| Média | 5 | 0 | 0 | 0 | 0 | 0 | 0 |
| Baixa | 2 | 0 | 0 | 0 | 0 | 0 | 0 |

**Problemas pendentes (todos `ABERTO` / `NAO_REVALIDADO`):**
- `P-001` (Baixa/P3): documento público oculta o UUID da negociação, divergindo do texto de FR-712/FR-715; contrato e código seguem a decisão de revisão visual.
- `P-002` (Média/P2): venda concluída com data sem hora pode exibir horário 00:00 gravado em `closed_at`.
- `P-003` (Média/P1): `HelpContextualCoverageTest` mantém contagens fixas de ajuda (45→47 rotas; 35→36 telas) e falha.
- `P-004` (Média/P1): `BackupIntegrityTest` espera schema 7 e recebe 8 com a migração 7→8.
- `P-005` (Média/P1): `ExemplarAdAutoCloseFlowTest` não reconhece o diálogo de oferta pós-conclusão e falha em timeout.
- `P-006` (Baixa/P3): timeout intermitente de `AdClosureFlowTest` em lote; passou na reexecução isolada.
- `P-007` (Média/P2): restauração de backup com comprovantes/vínculo inválido sem teste automatizado de preservação.

## 7. Evidências

- `EV-001` — análise estática (`evidencias/EV-001-analise-estatica.txt`)
- `EV-002` — suítes JVM: domínio 331/0, dados 607/0, app 520/2 falhas (`evidencias/EV-002-jvm-testes.log`)
- `EV-003` — instrumentados de renderização core:data: 7/0 (`evidencias/EV-003-core-data-instrumentado.log`)
- `EV-004` — instrumentados do app: 35 testes, 32 OK, 3 falhas (`evidencias/EV-004-app-instrumentado.log`)
- `EV-005` — reexecução AdClosureFlowTest/ExemplarAdAutoCloseFlowTest (`evidencias/EV-005-app-instrumentado-reexecucao.log`)
- `EV-006` — `:app:verifyManualHelp` OK (`evidencias/EV-006-verifica-manual.log`)
- `EV-007` — revisão de integridade/migração/restauração (`evidencias/EV-007-integridade-revisao.txt`)
- `EV-008` — 16 testes de UI com fonte 200% e tema escuro, 0 falhas; amostras PNG com fundo branco (`evidencias/EV-008-fonte200-tema-escuro.log`, `evidencias/EV-008-resultado-ui.txt`)
- Matriz completa em `MATRIZ-TESTES.md`; problemas em `PROBLEMAS.md`.

## 8. Limitações da auditoria

- A auditoria não alterou código nem testes; correções dependem de autorização expressa.
- Cenários `NÃO EXECUTADO` (10): a maioria por ausência de teste automatizado dedicado ou por exigir verificação manual/navegação não realizada: cancelamento do seletor do sistema após confirmação (`T040-017`), diálogo nativo de impressão com serviço (`T040-029`), permissão negada em Android 8–9 (`T040-030`), valor zero/negativo legado em execução (`T040-040`), data sem hora (`T040-041`), 500 itens (`T040-043`), PNG segmentado em múltiplos arquivos (`T040-047`), restauração de backup com comprovantes/vínculo inválido (`T040-022`, `T040-042`), TalkBack falado/ordem de foco/contraste ≥ 4.5:1/alvos ≥ 48 dp manuais (`T040-052`).
- Verificação visual manual de corte/sobreposição nas telas (janelas compacta/média/expandida, retrato/paisagem) não foi feita; a cobertura veio de testes instrumentados de classes de janela e de UI.
- As falhas `P-003`, `P-004` e `P-005` estão em testes existentes desatualizados, não em comportamento funcional comprovado; ainda assim, a suíte de regressão não está verde.

## 9. Riscos residuais

- Suíte de testes vermelha (app JVM e instrumentados) pode esconder regressões reais e bloquear CI/liberação.
- Restauração de backup com comprovantes é requisito de preservação (CA-722) sem prova de execução.
- Falta de verificação manual de acessibilidade (TalkBack/contraste/alvos) e de Android 8–9.
- Horário 00:00 e ocultação do UUID da negociação são decisões/limitações a documentar na SPEC.

## 10. Recomendações

1. Corrigir os testes desatualizados (`P-003`, `P-004`, `P-005`) e rodar a suíte completa até ficar verde.
2. Criar teste dedicado de restauração de backup com comprovantes, snapshots, revisões, preferências, logotipo, backup schema 7 e vínculo inválido (`P-007`).
3. Alinhar o texto de FR-712/FR-715 ao contrato sobre o UUID da negociação (`P-001`) e registrar o tratamento do horário 00:00 (`P-002`).
4. Investigar/estabilizar `AdClosureFlowTest` em lote (`P-006`).
5. Fechar os cenários `NÃO EXECUTADO` relevantes (impressão nativa, cancelamento de seletor, Android 8–9, limite de itens, PNG segmentado, acessibilidade manual) e revalidar com `06-revalidacao.md`.

## 11. Conclusão

**Classificação final:** REPROVADA

Há cenário obrigatório `REPROVADO` (`T040-055`, regressão da suíte existente): falham 2 testes JVM do app (`HelpContextualCoverageTest` — `P-003`) e 2 testes instrumentados (`BackupIntegrityTest` — `P-004`; `ExemplarAdAutoCloseFlowTest` — `P-005`). Além disso, 7 cenários obrigatórios estão `NÃO EXECUTADO` e há 5 problemas `Média` e 2 `Baixa` abertos. O comportamento funcional principal de comprovantes foi aprovado em 57 dos 68 cenários (83,8%), sem problemas `Crítica` ou `Alta`; a reprovação decorre da suíte de regressão vermelha e das lacunas de execução, não de defeito funcional confirmado no fluxo de comprovantes. Após corrigir e revalidar `P-003`, `P-004`, `P-005` e `P-007` e tratar as pendências, a tendência é `APROVADA COM RESSALVAS`.

> Critérios objetivos de classificação: `docs/testes/procedimentos/aftc/README.md`.

---

# ADENDO — REVALIDAÇÃO (2026-12-30)

Revalidação autorizada pelo responsável. A classificação inicial `REPROVADA` permanece registrada como histórico; este adendo atualiza o estado.

## Correções aplicadas

- `P-001`: FR-712/FR-715 alinhados ao contrato (UUID da negociação é vínculo interno; data/hora mostra só a data quando não há hora).
- `P-002`: `ReceiptContentBuilder.formatDateTime` exibe apenas a data quando o horário é 00:00; teste novo aprovado.
- `P-003`: `HelpContextualCoverageTest` atualizado (47 rotas, 36 telas, 11 coberturas).
- `P-004`: `BackupIntegrityTest` usa `AppDatabase.VERSION` (8).
- `P-005`: `ExemplarAdAutoCloseFlowTest` dispensa a oferta de comprovante antes da mensagem.
- `P-006`: timeout de `AdClosureFlowTest` aumentado para 30 s.
- `P-007`: testes de restauração de backup com comprovantes, revisões, preferências, logotipo e foto.
- `P-008` (novo): `FileBackupService` corrigido para remover comprovante antes da revisão e snapshot antes dos itens, e conferir contagens do manifesto antes da limpeza; teste de vínculo inválido aprovado.

## Evidências

- `EV-009`: domínio 332/0, dados 609/0, app 520/0.
- `EV-010`: instrumentados 35/35, 0 falhas.

## Cobertura atualizada

- Total 68; não aplicáveis 0; total aplicável 68.
- Aprovados 62 (91,2%); reprovados 0; bloqueados 0; não executados 6 (8,8%); pendentes 0.
- Cobertura de execução: 91,2%. Taxa de aprovação: 91,2%.

## Problemas

- `P-001`…`P-008`: `CORRIGIDO` / `REVALIDADO_OK` (2 Baixa, 6 Média; zero Crítica/Alta).

## Cenários não executados

- `T040-017`, `T040-029`, `T040-030`, `T040-040`, `T040-043`, `T040-052` (5 obrigatórios: `T040-017`, `T040-029`, `T040-030`, `T040-040`, `T040-052`).

## Classificação atualizada

**Classificação final:** INCONCLUSIVA

Não há problema `Crítica`/`Alta` nem cenário obrigatório `REPROVADO`; a suíte está verde e os problemas foram revalidados. Porém 5 cenários obrigatórios continuam `NÃO EXECUTADO`, então não há prova suficiente para `APROVADA`/`APROVADA COM RESSALVAS`. Recomenda-se executar esses cenários (impressão nativa com serviço, cancelamento do seletor, permissão Android 8–9, valor zero/negativo e acessibilidade manual) e então reclassificar.

---

# ADENDO 2 — FECHAMENTO DOS CENÁRIOS OBRIGATÓRIOS (2026-12-30)

Fechamento autorizado pelo responsável após o Adendo 1. Os cenários obrigatórios restantes foram executados; dois problemas reais foram encontrados, corrigidos e revalidados.

## Cenários fechados

- `T040-017` — `APROVADO` (`EV-011`): teste de unidade do cancelamento do seletor PDF; comprovante/revisão permanecem, sem erro e sem nova emissão.
- `T040-029` — `APROVADO` (`EV-012`, `EV-013`): PDF real gerado e entregue ao `PrintManager` com serviço de impressão em API 36 e API 26; ação oculta sem serviço já coberta.
- `T040-030` — `APROVADO` (`EV-011`, `EV-013`): no API 26, sem permissão a gravação falha sem crash; com READ+WRITE concedidos grava em `Pictures/DiecastCollector` e lê de volta; mensagem de recusa testada.
- `T040-040` — `APROVADO` (`EV-011`): valor zero mostra `R$ 0,00` sem «Complemento informado»; valor negativo inválido no legado é omitido sem inventar valor.
- `T040-052` — `APROVADO` com ressalva (`EV-012`, `EV-014`): rótulos, resumo textual, erro como estado vivo, contraste ≥ 4.5:1, alvos ≥ 48 dp e `ReceiptAccessibilityTest` 6/6 com TalkBack ativo. A fala/ordem percebida por áudio do TalkBack não foi ouvida manualmente.

## Problemas encontrados e corrigidos no fechamento

- `P-009` (Média/P2) — Android 8–9: salvar PNG não pedia permissão; só `WRITE` não bastava para gravar. Corrigido: pedir `WRITE`+`READ` em API < 29; recusa mostra `receipt_error_permission`; `READ_EXTERNAL_STORAGE` declarada (maxSdk 28); `onPngPermissionDenied` testado. `CORRIGIDO`/`REVALIDADO_OK`.
- `P-010` (Média/P2) — `OptionSwitch` expunha o `Switch` com 32 dp. Corrigido: linha inteira `toggleable` com `Role.Switch` e altura mínima 48 dp; teste instrumentado. `CORRIGIDO`/`REVALIDADO_OK`.

## Evidências

- `EV-011`: JVM final — domínio 334/0, dados 610/0, app 522/0.
- `EV-012`: instrumentados de comprovantes (API 36) — 26 executados, 25 aprovados, 1 pulado (exclusivo de Android 8), 0 falhas.
- `EV-013`: Android 8 (API 26) — permissão revogada, READ+WRITE e impressão nativa.
- `EV-014`: acessibilidade com TalkBack ativo — 6/6.

## Cobertura e classificação atualizadas

- Total 68; não aplicáveis 0; total aplicável 68.
- Aprovados 67 (98,5%); reprovados 0; bloqueados 0; não executados 1 (1,5%); pendentes 0.
- Cobertura de execução: 98,5%. Taxa de aprovação: 98,5%.
- `NÃO EXECUTADO` restante: `T040-043` (não obrigatório, 500 itens).
- Problemas: `P-001`…`P-010` `CORRIGIDO`/`REVALIDADO_OK`; zero `Crítica`/`Alta`.

**Classificação final:** APROVADA COM RESSALVAS

Critério: todos os cenários obrigatórios `APROVADO`; zero problemas `Crítica` abertos; há 1 cenário não obrigatório `NÃO EXECUTADO` (`T040-043`) e a ressalva de acessibilidade (fala/ordem do TalkBack não verificada por áudio), registrada em `T040-052`.

---

# NOTA DE ATUALIZAÇÃO — FECHAMENTO COMPLEMENTAR (2026-12-30)

- `T040-043` aprovado (`EV-015`): teste de layout com 500 itens, nome e código longos em PDF A4 e PNG 1080, sem estouro, omissão ou operação fora da página. Suítes JVM finais: domínio 334/0, dados 611/0, app 522/0.
- Matriz final: 68 `APROVADO`, 0 `REPROVADO`, 0 `NÃO EXECUTADO`; cobertura de execução 100%; taxa de aprovação 100%.
- Problemas: `P-001`…`P-010` `CORRIGIDO`/`REVALIDADO_OK`; zero `Crítica`/`Alta`.
- **Classificação mantida:** `APROVADA COM RESSALVAS` — todos os cenários (obrigatórios e não obrigatórios) aprovados; permanece a ressalva de acessibilidade de `T040-052` (fala/ordem do TalkBack não ouvida manualmente; semântica exercitada com o TalkBack ativo em `EV-014`).
