# RETOMADA — Auditoria da SPEC 039

**Estado (2026-12-31):** nova rodada de revalidação das 4 etapas concluída e **auditoria encerrada**. **Classificação final: APROVADA COM RESSALVAS** (165 `APROVADO`, 0 `REPROVADO`, 76 `PARCIAL`, 9 `NÃO EXECUTADO`). P-018 foi **corrigido e revalidado** após autorização («corrija»). A auditoria original de 2026-12-29 (`APROVADA COM RESSALVAS`) está preservada em `RELATORIO-FINAL.md` e adendos (Adendos 5 e 6). Encerramento decidido pelo responsável em 2026-12-31 (opção 1 — encerrar como está). Nenhuma ação pendente; sem commit, push ou merge.

## Feature auditada

SPEC 039 — Integração de anúncios com negociações (`specs/039-integracoes-anuncios-negociacoes/`).

## Baseline e alterações

- Branch `main`. HEAD atual: `228ded2` (2026-12-31, «Conclui anúncios de troca pura e implementa comprovantes de vendas e trocas»).
- Baseline da auditoria anterior: `d0d20a3` (auditoria registrada sobre `fd7446e` + working tree).
- Working tree: entradas originais preservadas + registros da auditoria; nenhum código, spec ou teste alterado nesta rodada; sem commit/push/merge.
- Alterações em `d0d20a3..HEAD` que impactam a SPEC 039:
  1. `NegotiationViewModel.kt` / `NegotiationScreen.kt`: oferta de comprovante após concluir venda/troca (`ReceiptOfferPending`); no modo anúncio `finished` só ocorre em «Concluir sem comprovante».
  2. `AdsListViewModel.kt` / `AdsListScreen.kt` / `AdClosureDialogs.kt`: histórico recarrega ao abrir; ação Emitir/Ver comprovante por linha; cartão sem preço mostra «Disponível para troca».
  3. `AdEditorViewModel.kt` / `AdEditorScreen.kt`: troca pura sem preço/condição/pagamento; sincronização de disponibilidade; reabertura; layout local em fonte > 1,3.
  4. Persistência: `AdvertisementEntity.priceMode` anulável; `MIGRATION_8_9` recria `advertisement`; schema `9.json`.
  5. `AdvertisementRepositoryImpl.kt` não foi alterado; `AppNavHost.kt` ganhou rotas de comprovante.
- Origem confirmada pelo responsável em 2026-12-31: os ajustes nas áreas da 039 decorrem da implementação da SPEC 040 (comprovantes) e são necessários.

## Etapa atual

Nenhuma — as 4 etapas da nova rodada estão concluídas (E1 análise de impacto; E2 testes funcionais; E3 integridade e integração; E4 UX/acessibilidade/regressão e relatório final). A correção de P-018 foi aplicada e revalidada após a E4.

## Último grupo concluído / próximo passo

- Último grupo concluído: correção de P-018 e revalidação — `ExemplarNegotiationFlowTest` e `ExemplarNegotiationLifecycleTest` ajustados; 2 classes/2 testes verdes (EV-034) e 16 classes/47 testes verdes (EV-035). Matriz final: 165 `APROVADO`, 0 `REPROVADO`, 76 `PARCIAL`, 9 `NÃO EXECUTADO`. Relatório: Adendos 5 e 6.
- Próximo passo: nenhum — auditoria encerrada. Permanecem como ressalvas os itens manuais de acessibilidade/responsividade (R-07) e os riscos R-11, R-12 e R-13.

## Testes pendentes / a revalidar

- P-018: **CORRIGIDO/REVALIDADO** (T039-234 e T039-236 → `APROVADO`).
- Itens manuais não executados (limitação de ambiente): T039-207, 208, 221, 222, 223, 165, 243, 227, 232; R-07 (TalkBack/contraste/dobra/aparelho físico/tablet).
- Riscos remanescentes: R-11 (sem índice único de banco), R-12 (sem teste de concorrência simultânea), R-13 (migração 8→9 depende de FK desligada no onUpgrade; sem impacto no app).

## Problemas em aberto

- Nenhum problema Crítico, Alto ou Médio aberto. **P-018 corrigido e revalidado em 2026-12-31** (EV-034/EV-035).
- P-001 a P-017 constam corrigidos/documentados e revalidados (testes verdes; P-016/P-017 por revalidação manual — EV-030/EV-033).

## Bloqueios

- Nenhum. Auditoria encerrada.

## Ambiente

- Linux; JDK 17 em `.tools/jdk-17`; Android SDK/ADB em `.tools/android-sdk`; Gradle do projeto.
- AVD `diecast_test` (API 36) ativo em headless (`emulator-5554`); APK debug instalado (`br.com.diecastcollector.debug`) com banco de teste v9 contendo dados fictícios de teste. Configurações restauradas: rotação automática, retrato, tema claro. Nunca usar banco real.

## Comandos utilizados

- E1: `git log/diff/status`, inspeção de `AppDatabase.kt`/schema `9.json`.
- E2: `JAVA_HOME=$PWD/.tools/jdk-17 ./gradlew :core:domain:test :core:data:test :core:ui:test :app:testDebugUnitTest --rerun-tasks`; `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<16 classes>` (e repetição isolada das 2 classes com falha).
- E3: `MODO=app DB_NAME=v8_9_reval_app.db python3 .tools/audit039-e3-reval/run_e3_reval.py` (e `MODO=fk_on` para diagnóstico).
- E4: helper `.tools/audit039-e4-reval/ui.py` (uiautomator dump, tap, screencap, back); `adb exec-in` para cópia do banco descartável; `adb shell settings put system user_rotation/accelerometer_rotation` para rotação.
- Correção de P-018: `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<2 classes>` (EV-034) e `<16 classes>` (EV-035).

## Arquivos relevantes

- `RELATORIO-FINAL.md` — auditoria original + adendos das correções + **Adendo 5** (nova rodada, classificação `REPROVADA`).
- `MATRIZ-TESTES.md` — seções «Revalidação — 2026-12-31», «Resultado da revalidação — Etapa 2/3» e «Resultado da Etapa 4».
- `PROBLEMAS.md` — P-018 e notas das etapas.
- `EVIDENCIAS.md` — seções 21 a 25.
- `PROGRESSO.md` — blocos «Nova rodada de revalidação» e «Correção autorizada de P-018».
- `evidencias-revalidacao/` — EV-021 a EV-035 (logs, resumos e capturas; EV-034/EV-035 = correção/revalidação de P-018).
- `evidencias-etapa2/`, `evidencias-etapa3/` — evidências de 2026-12-29 preservadas.

## Encerramento

- Correção de P-018 aplicada somente nos dois testes instrumentados (`ExemplarNegotiationFlowTest`, `ExemplarNegotiationLifecycleTest`); nenhum código de produção foi alterado.
- Revalidação concluída: P-018 fechado; T039-234 e T039-236 aprovados; matriz e relatório atualizados.
- Sem commit, push ou merge. Para nova rodada futura, seguir o procedimento AFTC (`05-retomada.md` / `06-revalidacao.md`).
