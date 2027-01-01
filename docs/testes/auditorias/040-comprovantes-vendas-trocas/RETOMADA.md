# RETOMADA — SPEC 040 — Comprovantes de vendas e trocas

- **Feature auditada:** Emissão opcional de comprovantes de vendas e trocas
- **SPEC relacionada:** `specs/040-comprovantes-vendas-trocas/spec.md`
- **Etapa atual:** 4 de 4 + revalidação + fechamento (concluídas)
- **Último teste concluído:** fechamento complementar — EV-015 (`T040-043`, 500 itens)
- **Próximo teste:** — (todos os 68 cenários executados)
- **Branch/commit de referência:** `main` / `d0d20a3` + correções no working tree (sem commit)
- **Versão do procedimento AFTC:** 1.1
- **Data do checkpoint:** 2026-12-30

## Testes pendentes

- Nenhum (`T040-043` aprovado em `EV-015`).

## Testes bloqueados

- Nenhum registrado como `BLOQUEADO`.

## Problemas em aberto

- Nenhum (`P-001`…`P-010` com estado `CORRIGIDO` / `REVALIDADO_OK`).

## Classificação atual

- `APROVADA COM RESSALVAS` — 68/68 cenários aprovados; zero problemas `Crítica`/`Alta` abertos; ressalva de acessibilidade: a fala/ordem do TalkBack não foi ouvida manualmente (semântica exercitada com TalkBack ativo).

## Arquivos alterados no fechamento (2026-12-30)

- `core/domain/src/main/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilder.kt` — nota de zero omitida no valor informado (`T040-040`)
- `core/domain/src/test/kotlin/br/com/diecastcollector/domain/usecase/ReceiptContentBuilderTest.kt` — testes de valor zero e contraste (`T040-040`, `T040-052`)
- `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/NegotiationSnapshotRecorderTest.kt` — valor negativo inválido no legado (`T040-040`)
- `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewViewModel.kt` — `onPngPermissionDenied` (`P-009`)
- `app/src/main/java/br/com/diecastcollector/feature/receipts/ReceiptPreviewScreen.kt` — pedido de READ+WRITE em API < 29 e `OptionSwitch` com 48 dp/`Role.Switch` (`P-009`, `P-010`)
- `app/src/main/AndroidManifest.xml` — `READ_EXTERNAL_STORAGE` com `maxSdkVersion=28` (`P-009`)
- `app/src/test/java/br/com/diecastcollector/feature/receipts/ReceiptOptionsViewModelTest.kt` — cancelamento do seletor PDF e recusa de permissão (`T040-017`, `T040-030`)
- `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptDeliveryFlowTest.kt` — impressão nativa, salvamento Android 8 e permissão negada (`T040-029`, `T040-030`)
- `app/src/androidTest/java/br/com/diecastcollector/feature/receipts/ReceiptAccessibilityTest.kt` — alvos ≥ 48 dp e erro como estado vivo (`T040-052`)
- `core/data/src/test/kotlin/br/com/diecastcollector/data/receipt/ReceiptLayoutEngineTest.kt` — 500 itens com nome/código longos (`T040-043`)
- `docs/testes/auditorias/README.md` — índice atualizado

## Comandos utilizados (fechamento)

- `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain` (EV-011)
- `JAVA_HOME=/home/wellington/.jdks/jdk-17.0.21.1+2 ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=<classes *Test de feature/receipts> --console=plain` (EV-012, EV-014)
- `adb -s emulator-5556 shell am instrument ...` no AVD `hw_test_26` (API 26) (EV-013)

## Ambiente

- `emulator-5554` (AVD `hotwheels_test`, API 36) ficou ligado; animações restauradas para 1; `font_scale=1.0`; tema claro; TalkBack ativo (estado anterior preservado).
- AVD `hw_test_26` (API 26) usado no fechamento e desligado; dados fictícios e isolados; nenhum dado real.

## Instruções específicas para continuar

1. Ler `RELATORIO-FINAL.md` (inclui Adendo de revalidação e Adendo de fechamento), `PROGRESSO.md`, `MATRIZ-TESTES.md` e `PROBLEMAS.md`.
2. Todos os cenários obrigatórios estão aprovados; resta apenas `T040-043` (não obrigatório).
3. Todos os 68 cenários estão aprovados; resta apenas a ressalva de áudio do TalkBack em `T040-052`.
4. Não fazer commit/push/merge sem pedido expresso.

## Verificação de estado (2026-12-31)

- **HEAD:** `9fb077c` (main). Baseline da auditoria: `d0d20a3` + working tree; correções consolidadas em `228ded2`.
- **Resultado (EV-016):** nenhum arquivo de código, teste ou spec da SPEC 040 foi alterado após `228ded2`. O commit `9fb077c` alterou apenas 2 testes instrumentados de `feature/catalog` (SPEC 039) e registros da auditoria 039/índice.
- **Estado:** auditoria permanece **fechada**; classificação `APROVADA COM RESSALVAS`; 68/68 cenários aprovados; nenhum problema aberto; sem cenários `NECESSITA REVALIDAÇÃO`. Nenhuma nova rodada foi necessária.
- **Evidência:** `evidencias/EV-016-verificacao-estado-2026-12-31.txt`.
