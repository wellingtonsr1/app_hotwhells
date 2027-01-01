# RETOMADA — SPEC 041 — Movimentação em Lote de Exemplares entre Localizações

- **Feature auditada:** Movimentação em lote de exemplares entre localizações
- **SPEC relacionada:** 041
- **Etapa atual:** 4 de 4 (concluída); auditoria encerrada e correções revalidadas em 2027-01-01
- **Último teste concluído:** `T041-083` (revalidação de `P-001`; `EV-014`)
- **Próximo teste:** nenhum — auditoria encerrada
- **Branch/commit de referência:** `main` / `9fb077c` + alterações da SPEC 041 no working tree (sem commit)
- **Versão do procedimento AFTC:** 1.1
- **Data do checkpoint:** 2027-01-01

## Testes pendentes

- Nenhum. 93/93 cenários `APROVADO`.

## Testes bloqueados

- Nenhum.

## Problemas em aberto

- Nenhum. `P-001` e `P-002` corrigidos e revalidados em 2027-01-01 (`EV-014`).

## Resultado final

- 93 cenários: **93 `APROVADO`**, 0 `NÃO EXECUTADO`, 0 `PENDENTE`, 0 `REPROVADO`, 0 `BLOQUEADO`.
- Cobertura de execução: 100%. Taxa de aprovação: 100%.
- **Classificação final:** `APROVADA` (adendo de revalidação em `RELATORIO-FINAL.md`).
- Evidências: `EV-001`…`EV-014` em `EVIDENCIAS.md` e `evidencias/`.

## Arquivos relevantes

- Auditoria: `PROGRESSO.md`, `MATRIZ-TESTES.md`, `EVIDENCIAS.md`, `PROBLEMAS.md`, `RETOMADA.md`, `RELATORIO-FINAL.md`, `evidencias/`.
- Spec: `specs/041-movimentacao-lote-exemplares/spec.md` (cenários `T041-001`…`T041-093`).
- Código e testes: ver `specs/041-movimentacao-lote-exemplares/PROGRESSO.md` e `docs/adr-041-movimentacao-lote.md`.

## Comandos utilizados

- JVM: `export JAVA_HOME=$PWD/.tools/jdk-17 ANDROID_HOME=$PWD/.tools/android-sdk; ./gradlew :core:domain:test :core:data:test :app:testDebugUnitTest --console=plain`
- Instrumentado: `adb shell am instrument -w -r -e class <classe> br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner`
- Emulador: `ANDROID_AVD_HOME=$PWD/.tools/avd .tools/android-sdk/emulator/emulator -avd diecast_test -no-window -no-audio -gpu swiftshader_indirect -no-snapshot -accel on`

## Ambiente utilizado

AVD `diecast_test` (Google `sdk_gphone64_x86_64`, API 36), headless; APKs de debug e de teste reconstruídos e reinstalados em 2027-01-01 após as correções de `P-001`/`P-002`. Dados fictícios/semeados pelos testes. TalkBack desligado e modo avião desligado ao final. Dispositivo com permissão `POST_NOTIFICATIONS` concedida ao TalkBack.

## Próximo passo

Auditoria encerrada com zero problemas abertos. Qualquer nova alteração exige nova autorização expressa.
