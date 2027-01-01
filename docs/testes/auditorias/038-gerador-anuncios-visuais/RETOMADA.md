# RETOMADA — SPEC 038 — Gerador de anúncios visuais

- **Feature auditada:** Gerador de anúncios visuais
- **SPEC relacionada:** `specs/038-gerador-anuncios-visuais/spec.md`
- **Etapa atual:** 4 de 4 + revalidação + execução complementar concluída (2026-12-31)
- **Último teste concluído:** revalidação de `P-005` (`EV-027`)
- **Próximo teste:** — (nenhum cenário ou problema pendente; 73/73 `APROVADO`; `P-001`…`P-005` `REVALIDADO_OK`; classificação `APROVADA`)
- **Branch/commit de referência:** `main` / `d0d20a3` + correções locais não commitadas (inclui correções de `P-001`…`P-004` em 2026-12-31)
- **Versão do procedimento AFTC:** 1.1
- **Data do checkpoint:** 2026-12-31

## Testes pendentes

- Nenhum. Os 12 cenários antes `NÃO EXECUTADO` (`T038-001`, `T038-002`, `T038-006`, `T038-010`, `T038-038`, `T038-043`, `T038-047`, `T038-048`, `T038-063`, `T038-064`, `T038-071`, `T038-072`) foram executados e aprovados em 2026-12-31 (`EV-017`…`EV-026`).

## Testes reprovados

- Nenhum.

## Problemas em aberto

- Nenhum em aberto. `P-001`…`P-005` estão `CORRIGIDO` / `REVALIDADO_OK` em 2026-12-31.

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

- Nenhuma alteração de código feita pela auditoria. Working tree segue com as correções não commitadas da SPEC 038.

## Instruções específicas para continuar

1. Ler este arquivo, `PROGRESSO.md`, `MATRIZ-TESTES.md` e `PROBLEMAS.md`.
2. AFTC concluída com 73/73 cenários `APROVADO` e classificação final `APROVADA`; nenhum problema aberto.
3. Reutilizar evidências aprovadas (`EV-001`, `EV-004`…`EV-027`) sem repetir testes sem justificativa.
4. A auditoria não corrige código nem altera dados reais sem autorização explícita.
5. Emuladores API 36 (`hotwheels_test`) e API 26 (`hw_test_26`) foram encerrados ao final; no API 26 o APK release é arm-only (usado `app-debug.apk` x86_64).
