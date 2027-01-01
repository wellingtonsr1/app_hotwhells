# EVIDENCIAS — SPEC 042 — Ampliação dos temas visuais do Gerador de Anúncios

## EV-042-01 — Suíte JVM completa (2027-01-01)

- **Comando:** `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain`
- **Resultado obtido:** `BUILD SUCCESSFUL in 1m 6s`; 0 falhas nos módulos `core:domain`, `core:data` e `app`.
- **Cobre:** regras de modelos, renderização dos 9 modelos nos 2 formatos, persistência pelo nome, troca de modelo no ViewModel e regressão dos testes existentes de anúncios.

## EV-042-02 — Testes instrumentados de anúncios (2027-01-01)

- **Ambiente:** AVD `diecast_test`, API 36, headless; APKs de debug e de teste instalados.
- **Comandos:**
  - `adb shell am instrument -w -r -e class br.com.diecastcollector.feature.ads.AdEditorNavigationTest br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner` → **OK (14 tests)** em 30,2 s.
  - Classes `AdClosureAccessibilityTest`, `AdClosureFlowTest`, `AdClosureHistoryReceiptTest`, `AdShareBlockedFlowTest` → **OK (14 tests)** em 44,2 s.
- **Cobre:** 9 modelos na etapa 4, seleção única, troca sem perder dados, 360/700/1000 dp, paisagem e fonte 200%, além da regressão de encerramento e compartilhamento de anúncios.

## EV-042-03 — Evidências visuais (2027-01-01)

- **Local:** `evidencias/EV-042-*.jpg`.
- **Conteúdo:** 18 imagens (Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo × vertical e quadrado) com os mesmos dados e a mesma foto de teste, mais 4 imagens sem foto (Catálogo, Minimalista, Racing e Vintage).
- **Inspeção:** amostra revisada (Minimalista, Futurista, Racing, Vintage, Luxo, Catálogo, Esportivo no formato vertical e Catálogo quadrado). Sem cortes de texto, sem sobreposição e com identidade distinta entre os modelos.
