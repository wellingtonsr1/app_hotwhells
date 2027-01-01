# RETOMADA — SPEC 038 — Gerador de anúncios visuais

- **Feature auditada:** Gerador de anúncios visuais
- **SPEC relacionada:** `specs/038-gerador-anuncios-visuais/spec.md`
- **Etapa atual:** Rodada 2 — Etapa 4 de 4 (CONCLUÍDA em 2027-01-01). Classificação: `APROVADA` (84/84; `P-006` corrigido e revalidado)
- **Último teste concluído:** revalidação de `P-006` (`EV-034`)
- **Próximo teste:** nenhum — rodada 2 encerrada com classificação `APROVADA`
- **Branch/commit de referência:** `main` / `de5ce38` + alterações da SPEC 042 no working tree (sem commit)
- **Versão do procedimento AFTC:** 1.1
- **Data do checkpoint:** 2027-01-01

## Testes pendentes

- Nenhum na Etapa 2. `T038-066` está `REPROVADO` por `P-006` (documentação).

## Testes reprovados

- Nenhum.

## Problemas em aberto

- Nenhum em aberto. `P-001`…`P-006` estão `CORRIGIDO` / `REVALIDADO_OK`.

## Arquivos relevantes

- `docs/testes/auditorias/038-gerador-anuncios-visuais/` (matriz, evidências, problemas)
- `evidencias/EV-001-unitarios-ads.log` — suítes unitárias (1.480 testes)
- `evidencias/EV-002-instrumentados-ads.log` e `EV-003-instrumentados-ads.log` — tentativas interrompidas
- `evidencias/EV-004`…`EV-007`, `EV-009` — lotes instrumentados
- `evidencias/EV-008-repro-duplicados-unchanged.log` — reprodução de `P-004`
- `evidencias/EV-010-trechos-documentacao.txt` — evidência documental
- `evidencias/EV-011-integridade-focada.log` — reexecução focada de integridade/integração
- `RELATORIO-FINAL.md` — relatório final + adendo de revalidação (classificação inicial `REPROVADA`; após revalidação `INCONCLUSIVA`)
- `evidencias/EV-013`…`EV-016` (revalidação e cenários adicionais)
- Código e testes listados no checkpoint da Etapa 1.

## Comandos utilizados

- `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --no-daemon --console=plain` (EV-001)
- `JAVA_HOME=.tools/jdk-17 ./gradlew :app:connectedDebugAndroidTest --no-daemon --console=plain -Pandroid.testInstrumentationRunnerArguments.class=...` em lotes (EV-004…EV-009)
- Emulador reiniciado com `.tools/android-sdk/emulator/emulator -avd hotwheels_test -no-snapshot -no-boot-anim -no-audio` (execução em lotes para evitar queda do emulador).

## Ambiente utilizado

- Linux; JDK 17 em `.tools/jdk-17`; Android SDK em `.tools/android-sdk`.
- Emulador `emulator-5554` (AVD `hotwheels_test`, API 36), boot limpo `-no-snapshot`; animações 0; `font_scale=1.0`; dados fictícios/isolados. Sem dados reais.
- Observação: execuções instrumentadas longas (>~30 testes) derrubaram o emulador (erros de GPU/color buffer); o contorno foi dividir em lotes de 1–14 testes.

## Alterações identificadas desde a última execução

- SPEC 042 (working tree, sem commit): enum de modelos com 6 valores novos; `AdsStyle.kt` com tokens de forma e paletas; `AdsImageWriter.kt` com desenho dos 6 modelos e uso dos tokens; `AdvertisementRules.individualTemplates`; rótulos em `AdsContentMapper.kt`, `AdEditorScreen.kt` e `strings.xml`; manual atualizado.
- Sem migração de banco (coluna `template` já é TEXT e grava o nome do enum).
- Auditoria não altera código de produção; working tree permanece como recebida.

## Instruções específicas para continuar

1. Ler este arquivo, `PROGRESSO.md`, `MATRIZ-TESTES.md` e `PROBLEMAS.md`.
2. Rodada 2 em Etapa 1 concluída: aguardar autorização explícita para a Etapa 2.
3. Reutilizar evidências da rodada 1 (`EV-001`…`EV-027`) para cenários não impactados; reexecutar os 12 cenários `NECESSITA REVALIDAÇÃO` e os 10 novos (`T038-074`…`T038-083`).
4. A auditoria não corrige código nem altera dados reais sem autorização explícita.
5. Emulador disponível: `emulator-5554` (AVD `diecast_test`, API 36).
