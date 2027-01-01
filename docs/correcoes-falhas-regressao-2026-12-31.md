# Propostas de tarefas separadas: falhas pré-existentes da regressão (2026-12-31)

As duas falhas consistentes da regressão da spec 041 (quarta etapa) não são da spec 041.
As telas e o app estão corretos; os **testes estão defasados** por mudanças de specs
anteriores. Investigadas em 2026-12-31 no AVD `diecast_test` (API 36). Nada foi corrigido
ainda: as alterações de investigação foram revertidas e os arquivos estão iguais ao `HEAD`.
As propostas abaixo ficam como tarefas separadas (fora da spec 041).

Evidências: `.tools/spec041-invest-foco-evidencia.txt` (sequência de foco),
`.tools/spec041-invest-foco.log`, `-foco2.log`, `-foco3.log`,
`.tools/spec041-invest-hipotese1.log`, `.tools/spec041-invest-hipotese2.log` (fora do
repositório versionado).

## T-REG-01 — `SettingsKeyboardFocusDeviceTest#fecharOLembreteDevolveOFocoAoCartao`

- **Arquivo do teste**: `app/src/androidTest/java/br/com/diecastcollector/feature/settings/SettingsKeyboardFocusDeviceTest.kt`.
- **Causa**: a barra superior de Ajustes tem o botão de ajuda (`HelpTopBarAction`, spec 012),
  que é o primeiro elemento focável. A sequência de Tab medida no aparelho:

  | Tab | Foco |
  |---|---|
  | inicial | nenhum |
  | 1 | botão de ajuda (`role=Button`, sem texto; por isso `focoAtual()` devolve `null`) |
  | 2, 3, 4 | Sistema, Claro, Escuro (opções de Aparência) |
  | 5 | Backup e restauração |
  | 6 | Lembrete de backup |
  | 7 | Comprovantes |

  O teste faz `repeat(5) { tab() }` e espera «Lembrete de backup»; com o Tab extra da ajuda,
  o 5º foco é «Backup e restauração». O app está correto: ao fechar o diálogo, o foco volta
  ao cartão do lembrete.
- **Correção proposta (só no teste; nenhum código de produção muda)**: substituir a
  contagem fixa por avanço até o cartão, com limite:

  ```kotlin
  val lembrete = texto(R.string.settings_backup_reminder)
  var passos = 0
  while (focoAtual() != lembrete && passos < 12) {
      tab()
      passos++
  }
  assertEquals(lembrete, focoAtual())
  // depois: Enter abre o diálogo, «Fechar» fecha e o foco deve voltar ao cartão
  ```

  Alternativa mínima: `repeat(6) { tab() }` com comentário («Ajuda → Aparência (3) → Backup →
  Lembrete»). Quebra de novo se a barra superior ou Aparência mudarem; o laço é mais estável.
- **Critérios de aceitação**: o teste passa no AVD; continua falhando se o foco não voltar ao
  cartão depois de «Fechar»; `SettingsScreen` e o comportamento da tela não mudam.
- **Verificação feita na investigação**: com 6 Tabs, `OK (1 test)`
  (`.tools/spec041-invest-hipotese1.log`).

## T-REG-02 — `HelpSequentialTest#ultimoCapituloNaoTemProximo`

- **Arquivo do teste**: `app/src/androidTest/java/br/com/diecastcollector/help/HelpSequentialTest.kt`.
- **Causa**: o manual ganhou «42. Comprovantes» (spec 040; commit `228ded2`). O manifest
  embarcado (`app/build/generated/manual/assets/manual/manifest.json`) tem 41 tópicos; o
  último é `42-comprovantes`. «41. Anúncios» passou a ser o 40º de 41, e a tela mostra
  «Capítulo 40 de 41»; o último capítulo mostra «Capítulo 41 de 41». O teste ainda toca
  «41. Anúncios» e espera «Capítulo 40 de 40»; por isso falha. O app está correto: o último
  capítulo não tem «Próximo».
- **Correção proposta (só no teste; o manual e o app não mudam)**:

  ```kotlin
  composeRule.onNode(hasScrollToIndexAction())
      .performScrollToNode(hasText("42. Comprovantes"))
  composeRule.onNodeWithText("42. Comprovantes").performClick()
  waitForText("Capítulo 41 de 41", substring = true)
  ```

  Opcional (recomendado para não repetir o problema a cada capítulo novo): ler o manifest do
  app no teste (`topics.maxBy { it.order }` para o título e `topics.size` para o total) e
  montar os textos a partir dele.
- **Critérios de aceitação**: o teste passa no AVD; «Próximo» desabilitado e «Anterior» e
  «Início» habilitados no último capítulo (asserts já existentes).
- **Verificação feita na investigação**: com «42. Comprovantes» e «Capítulo 41 de 41»,
  `OK (1 test)` (`.tools/spec041-invest-hipotese2.log`).

## Enquadramento

- Nenhuma das falhas bloqueia a spec 041: os testes da spec 041 passam (contraste, capturas,
  seleção em lote, desempenho e TalkBack com o TalkBack ativo).
- Sugestão: abrir uma spec curta (por exemplo, «Correção de testes defasados de Ajustes e
  Ajuda») com as duas tarefas acima, ambas restritas a `androidTest`.
