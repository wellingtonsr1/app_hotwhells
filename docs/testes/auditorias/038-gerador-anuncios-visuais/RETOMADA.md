# RETOMADA — SPEC 038 — Gerador de anúncios visuais

- **Feature auditada:** Gerador de anúncios visuais
- **SPEC relacionada:** `specs/038-gerador-anuncios-visuais/spec.md`
- **Etapa atual:** 4 de 4 + revalidação + encerramento (2026-12-31)
- **Último teste concluído:** execução adicional de cenários (`EV-015`, `EV-016`)
- **Próximo teste:** — (AFTC encerrada em 2026-12-31; 12 cenários `NÃO EXECUTADO` aceitos como ressalva; classificação `INCONCLUSIVA`)
- **Branch/commit de referência:** `main` / `d0d20a3` + correções locais não commitadas (inclui correções de `P-001`…`P-004` em 2026-12-31)
- **Versão do procedimento AFTC:** 1.1
- **Data do checkpoint:** 2026-12-31

## Testes pendentes (`NÃO EXECUTADO` na Etapa 2)

- `T038-001`, `T038-002`, `T038-006`, `T038-010`, `T038-025`, `T038-029`, `T038-036`, `T038-038`, `T038-043`, `T038-045`, `T038-047`, `T038-048`, `T038-063`, `T038-064`, `T038-065`, `T038-071`, `T038-072`, `T038-073`.

## Testes reprovados

- `T038-061` (`REPROVADO`) — `DuplicatesUnchangedTest` desatualizado após a oferta de comprovante da SPEC 040 (`P-004`).
- `T038-066` (`REPROVADO`) — manual/spec desatualizados (`P-001`, `P-002`, `P-003`).

## Problemas em aberto

- Nenhum em aberto (`P-001`…`P-004` com estado `CORRIGIDO` / `REVALIDADO_OK` em 2026-12-31).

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
2. AFTC encerrada por decisão do responsável com classificação `INCONCLUSIVA`; 12 cenários `NÃO EXECUTADO` permanecem documentados na matriz como ressalva. Nenhum problema aberto.
3. Reutilizar evidências aprovadas (`EV-001`, `EV-004`…`EV-006`, `EV-009`) sem repetir testes sem justificativa.
4. A auditoria não corrige código nem altera dados reais sem autorização explícita.
