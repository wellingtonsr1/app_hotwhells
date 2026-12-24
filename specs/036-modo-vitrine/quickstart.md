# Quickstart: Modo vitrine / apresentação

## Pré-requisitos

- Android Studio com SDK do projeto; emulador ou aparelho com Google APIs.
- Banco local com pelo menos uma coleção e exemplares possuídos com foto principal; alguns exemplares devem ter também foto secundária e outros devem estar vendidos/trocados/arquivados para validar os filtros.
- Um exemplar possuído sem foto, para conferir que ele fica fora da sequência.
- Coleção com item de modelo (todas as variantes do modelo) e item de variante, para validar o escopo.

## Cenários de validação

1. **Abrir pela coleção**: abrir o detalhe da coleção e tocar em «Vitrine». A tela abre em tela cheia com a foto principal, a legenda `fabricante · modelo · variante` e os controles Pausar, Ocultar legenda e Sair. Conferir que só aparecem exemplares possuídos com foto daquela coleção, sem repetição.
2. **Abrir pelo Catálogo**: menu de três pontos → «Vitrine». A sequência contém todos os exemplares possuídos com foto.
3. **Avanço e ciclo**: esperar 4 s e ver o avanço (contador `i de n` ou mudança de foto). Tocar na foto avança; arrastar na horizontal para a direita volta; no primeiro, voltar vai para o último; no último, avançar vai para o primeiro.
4. **Pausa**: tocar Pausar; a foto não muda após 4 s. Sair para segundo plano (Home) e voltar; continua pausada no mesmo exemplar. Tocar Retomar e conferir o avanço depois de 4 s.
5. **Interrupção**: com a sequência ativa, bloquear a tela (ou receber uma chamada/notificação que cubra a tela) e voltar. A vitrine retoma no mesmo exemplar; espera 4 s antes de avançar de novo.
6. **Legenda**: tocar Ocultar legenda; a legenda some e o botão muda para Mostrar legenda. O avanço continua. Tocar de novo mostra a legenda.
7. **Tela e barras**: com a vitrine aberta, conferir que o aparelho não apaga a tela e que status e navegação estão ocultos. Sair (botão ou Voltar do sistema); conferir que as barras voltam e que a tela volta a apagar pelo tempo do sistema.
8. **Tema e fonte**: alternar o tema do app (claro/escuro/sistema) e reconferir a vitrine. Aumentar a fonte do sistema para 200% e conferir que legenda e controles não se sobrepõem e não cortam.
9. **Estado vazio**: abrir a vitrine de uma coleção sem nenhum exemplar possuído com foto; deve mostrar «Nenhuma foto para mostrar» e o botão Sair.
10. **Somente leitura**: conferir que nenhuma ação altera exemplar, foto, coleção ou progresso, e que a legenda não mostra valores, localização nem notas.

## Comandos

```bash
# 1. Regras e ViewModel (JUnit puro + Robolectric/Turbine)
./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.showcase.*"

# 2. Consultas de leitura (Room em memória)
./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.repository.ShowcaseQueryTest"

# 3. Fluxo Compose no emulador
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.showcase.ShowcaseScreenTest

# 4. Compilação geral
./gradlew :app:compileDebugKotlin
```

## Critérios de aceite (ligação com a spec)

- Cenários 1–4 e 6 cobrem FR-001 a FR-010, FR-013 e SC-001 a SC-004.
- Cenário 5 cobre FR-011 e SC-006.
- Cenário 7 cobre FR-015, FR-016 e SC-005.
- Cenário 8 cobre FR-017 e SC-007.
- Cenário 9 cobre FR-014 e SC-008.
- Cenário 10 cobre FR-012 e FR-019.

## Evidência (2026-12-24)

- `./gradlew :core:data:testDebugUnitTest --tests "br.com.diecastcollector.data.repository.ShowcaseQueryTest"`: 5 testes, 0 falhas (só `OWNED`, só com foto, foto principal pela prioridade do catálogo, escopo de coleção com item de variante e de modelo sem repetição, item não colecionável incluído, coleção/variante arquivada fora, ordem estável).
- `./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.showcase.*"`: 17 testes, 0 falhas (`ShowcasePagerTest` 5 + `ShowcaseViewModelTest` 12: avanço de 4 s, ciclo, pausa manual e do sistema, legenda, pulo de foto com erro, vazio, erro).
- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.showcase.ShowcaseScreenTest,br.com.diecastcollector.feature.showcase.ShowcaseWindowTest`: 16 testes, 0 falhas no emulador `diecast_test` (API 36): foto/legenda/contador/controles, toque e arrasto, pausa e legenda, saída, estado vazio, erro, alvos ≥ 48 dp, fonte 200% sem sobreposição, classes 360/700/1000 dp, contraste em tema claro e escuro, ação «Vitrine» no detalhe da coleção e no menu do Catálogo, `FLAG_KEEP_SCREEN_ON` e barras do sistema ao entrar e ao sair.
- `./gradlew :app:compileDebugKotlin`: passou.
- `./gradlew :app:generateManualHelp`: `manualgen: 39 tópicos, 67 figuras (0 ausentes)` com o capítulo 39 «Vitrine».
- Banco inalterado (`AppDatabase.VERSION` continua 5, sem migração); manifesto e permissões sem alteração.
- Limitação anterior (coberta pela execução manual abaixo): o caminho de interrupção real por chamada/bloqueio de tela não foi simulado no aparelho; `onSystemPause`/`onSystemResume` foram provados em teste unitário e o segundo plano foi exercitado no app.

## Execução manual (T030, 2026-12-24)

Dados: `docs/colecao-backup-20261223-121140.zip` restaurado no emulador `diecast_test` (API 36) com o APK de debug. O banco do backup tem 289 exemplares possuídos com foto e 1.351 fotos, mas nenhuma coleção; para os cenários 1 e 9 foram inseridas duas coleções locais no banco do aparelho: «Car Culture» (item de modelo Die-Cast Kombi T2 Pickup, 7 exemplares possuídos com foto) e «Sem fotos» (sem itens).

| # | Cenário | Resultado |
|---|---|---|
| 1 | Abrir pela coleção | Passou: detalhe → **Vitrine** mostrou «2 de 7» com legenda «Die-Cast · Kombi T2 Pickup · Marrom» e botões Pausar, Ocultar legenda e Sair |
| 2 | Abrir pelo Catálogo | Passou: menu de três pontos → **Vitrine** mostrou «7 de 289» (e depois 9 de 289) com legenda `fabricante · modelo · variante` |
| 3 | Avanço e ciclo | Passou: «7 de 289» → «9 de 289» em cerca de 7 s de deslocamento e de dumps (avanço a cada 4 s); toque avançou 19 → 20; arrastar para a direita voltou 20 → 19 |
| 4 | Pausa | Passou: **Pausar** mostrou «Pausada» e «Retomar»; depois de 5 s o contador ficou em «19 de 289»; **Retomar** voltou a avançar |
| 5 | Interrupção | Passou para segundo plano: com «3 de 7», Home e volta pelo app abriram no mesmo «3 de 7» e então avançaram (+4,5 s → «5 de 7»). Chamada e bloqueio de tela não foram simulados no aparelho (coberto em teste unitário) |
| 6 | Legenda | Passou: **Ocultar legenda** escondeu legenda e contador, deixando só foto e **Mostrar legenda**; **Mostrar legenda** exibiu de novo |
| 7 | Tela e barras | Parcial: barras ocultas nas capturas e o modo imersivo exibiu o aviso do Android «Viewing full screen»; **Sair** voltou ao detalhe da coleção e restaurou as barras. O flag `FLAG_KEEP_SCREEN_ON` foi provado no teste instrumentado `ShowcaseWindowTest`; a espera contínua de 10 minutos não foi feita |
| 8 | Tema e fonte | Passou: com a vitrine aberta, `cmd uimode night no` trocou o fundo para claro sem sair; `font_scale 2.0` quebrou a legenda em duas linhas e os controles em duas fileiras, todos dentro da tela e abaixo da foto. Capturas: `docs/validacao-036-vitrine.png` (escuro), `docs/validacao-036-vitrine-claro.png`, `docs/validacao-036-vitrine-fonte200.png` |
| 9 | Estado vazio | Passou: coleção «Sem fotos» → **Vitrine** mostrou «Nenhuma foto para mostrar», a explicação e **Sair** |
| 10 | Somente leitura | Passou: antes e depois das sessões o banco do aparelho manteve 289 exemplares possuídos com foto, 1.351 fotos, 1 item de coleção e 2 coleções |
