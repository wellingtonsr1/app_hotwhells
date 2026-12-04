# Quickstart — Navegação inteligente do Manual Completo (013)

Roteiro para provar, no app instalado, que o sumário, a navegação, a posição e o retorno à origem
funcionam — e que nada do conteúdo ou da ajuda contextual foi perdido. Os detalhes de formato estão
nos [contratos](./contracts/) e no [modelo de dados](./data-model.md); aqui ficam só os passos e os
resultados esperados.

---

## 1. Pré-requisitos

| Item | Valor |
|---|---|
| JDK | 17 |
| Android SDK | API 36 (`compileSdk`/`targetSdk`), aparelho/emulador API 26+ |
| Build | `./gradlew :app:assembleDebug` |
| Pacote da ajuda | gerado por `:app:generateManualHelp` (dependência automática de `assemble`/`check`) |
| Fonte | `docs/manual/MANUAL_USUARIO_COMPLETO.md` (não editar nesta feature) |

Antes de começar, registre o hash da fonte:

```bash
sha256sum docs/manual/MANUAL_USUARIO_COMPLETO.md
./gradlew :app:verifyManualHelp
```

**Esperado**: verificação verde; nenhuma alteração no hash durante a feature.

Instale:

```bash
./gradlew :app:installDebug
adb shell am start -n br.com.diecastcollector/.MainActivity
```

---

## 2. Roteiro manual no aparelho

### 2.1 Abrir o sumário de qualquer capítulo

1. Ajustes → **Ajuda e Manual** → **Manual completo**.
2. No capítulo 1, toque no ícone de **sumário** no topo.
3. Expanda «Acervo» e o capítulo «Duplicados»; toque em «Regras e validações».

**Esperado**:

- o sumário mostra 9 grupos, 35 capítulos e as seções de cada capítulo;
- «Duplicados» aparece destacado e expandido ao abrir;
- a seção escolhida abre visível, no ponto correspondente, sem percorrer o capítulo anterior;
- a faixa de posição mostra grupo, «Capítulo 21 de 35 · 60%» e «Regras e validações».

### 2.2 Navegação sequencial e bordas

1. No primeiro capítulo, confira «Anterior» desabilitado e «Próximo» habilitado.
2. Toque em «Próximo» 3 vezes; depois em «Anterior» 2 vezes.
3. Vá ao último capítulo pelo sumário e confira «Próximo» desabilitado.

**Esperado**: cada toque troca o capítulo (não empilha); a posição e o progresso acompanham;
controles desabilitados não navegam; nenhum capítulo é pulado ou repetido.

### 2.3 Início e retorno à origem

1. Abra **Catálogo → Duplicados** (tela do app) e toque no «?» do topo.
2. No capítulo 21, abra o sumário, salte para «Adicionar exemplar» e depois toque em «Início».
3. Na página inicial do manual, toque na seta «Voltar».

**Esperado**: a página inicial é a central (índice, pesquisa, FAQ, retomada); a seta volta à tela
de Duplicados com o mesmo estado; nenhum capítulo intermediário é percorrido.

### 2.4 Retomada da última posição

1. Abra «Detalhe do exemplar» pelo sumário, role até «Regras e validações» e saia da ajuda.
2. Force o encerramento do app (`adb shell am force-stop br.com.diecastcollector`), reabra.
3. Ajustes → Ajuda e Manual → **Continuar leitura**.

**Esperado**: o mesmo capítulo abre na seção «Regras e validações»; a posição e o progresso
correspondem. A lista «Continuar de onde parei» continua abaixo.

4. Toque em **Limpar histórico** e confirme.

**Esperado**: a lista fica vazia **e** «Continuar leitura» desaparece.

### 2.5 Posição inválida

1. Com uma posição salva, altere o pacote (regeneração) ou use uma build com capítulo removido.
2. Abra a central.

**Esperado**: se o capítulo sumiu, a retomada não é oferecida; se só a seção sumiu, abre no início
do capítulo. Nenhuma tela vazia ou erro técnico.

### 2.6 Ajuda contextual preservada

Percorra as telas com «?» (Painel, Catálogo, Duplicados, Ajustes, Backup, Relatórios, Importação,
Localizações, Coleções, Séries, Negociação, Desejo, Financeiro, tela do modelo etc.):

**Esperado**: cada botão abre o mesmo capítulo que abria antes da feature; nenhum botão
desapareceu; nenhum capítulo histórico aparece. A cobertura é a mesma do baseline da spec 012.

---

## 3. Classes de janela, tema e acessibilidade

| Configuração | Como testar | Esperado |
|---|---|---|
| Compacta 360 × 640 | emulador de celular | sumário em gaveta; faixa e barra inferior sem cobrir texto; sem rolagem horizontal |
| Média 700 × 900 | redimensionar janela / tablet | no leitor, sumário abre ao lado sob demanda e fecha devolvendo a largura; capítulo não é coberto; a central mantém a lista-detalhe existente |
| Expandida 900 × 800 | tablet/paisagem | no leitor, sumário lateral fechável; largura de leitura ≤ 720 dp; controles alinhados à coluna; a central mantém a lista-detalhe existente |
| Paisagem 640 × 360 | rotação | faixa e controles alcançáveis; conteúdo rolável; nada sob insets/dobra |
| Fonte 200% | Ajustes do sistema | rótulos quebram sem truncar informação essencial; barra inferior cresce; nenhum controle cortado |
| Tema escuro | Ajustes do app | contraste ≥ 4.5:1; destaque do item atual visível |
| TalkBack | leitor de tela | grupo anuncia expandido/recolhido; capítulo/seção atual anunciados; progresso legível; ordem de foco topo → faixa → conteúdo → barra |
| D-pad | teclado externo | foco visível; ativar item do sumário e controles funciona |

Testes automatizados equivalentes:

```bash
./gradlew :app:connectedDebugAndroidTest --tests '*HelpResponsiveTocTest*'
./gradlew :app:connectedDebugAndroidTest --tests '*HelpAccessibilityTest*'
```

---

## 4. Suíte automatizada

```bash
# 1. Pacote e sumário
./gradlew :tools:manualgen:test

# 2. Regras puras e persistência
./gradlew :app:testDebugUnitTest --tests '*HelpNavigationTest*' --tests '*ManualHistoryStoreTest*'

# 3. Unidade do app (ajuda existente + nova)
./gradlew :app:testDebugUnitTest

# 4. Navegação, retomada e adaptação
./gradlew :app:connectedDebugAndroidTest \
  --tests '*HelpTocTest*' \
  --tests '*HelpSequentialTest*' \
  --tests '*HelpContextualReturnTest*' \
  --tests '*HelpLastPositionTest*' \
  --tests '*HelpResponsiveTocTest*'

# 5. Regressão completa
./gradlew :app:connectedDebugAndroidTest :core:domain:test :core:data:testDebugUnitTest

# 6. Verificações de build
./gradlew :app:verifyManualHelp :app:lintDebug
```

**Esperado**: tudo verde; nenhum teste removido, ignorado ou afrouxado; nenhuma falha nova em
relação ao baseline registrado em `docs/validacao.md`.

---

## 5. Medições

Registre em `plan.md`/`quickstart.md` com data e aparelho:

| Medida | Como | Meta (provisória) |
|---|---|---|
| Abertura do sumário | macrobenchmark ou `adb shell am start -W` + tempo de composição | ≤ 300 ms |
| Troca de capítulo | macrobenchmark de navegação | ≤ 300 ms |
| Salto para seção | macrobenchmark/medição registrada | ≤ 300 ms |
| Tamanho do manifest | `stat -c%s app/build/generated/manual/assets/manual/manifest.json` | ≤ 400 KB |
| Tamanho do APK | `assembleRelease` antes/depois | ∆ apenas do manifest (~KB), sem novas figuras |
| Conteúdo | `sha256sum docs/manual/MANUAL_USUARIO_COMPLETO.md` | idêntico ao início |

Nenhum número é declarado atendido sem a medição correspondente (V.8, V.9).

---

## 6. Critérios de saída

- [ ] Sumário hierárquico completo, aberto em 1 toque de qualquer capítulo, com salto para
      capítulo e seção (SC-2001, SC-2002).
- [ ] Início em 1 toque; anterior/próximo sempre visíveis e corretos nas bordas (SC-2003, SC-2004).
- [ ] Posição, seção atual e progresso corretos em 100% dos capítulos (SC-2005).
- [ ] Ajuda contextual: mesmos capítulos, cobertura sem regressão e retorno à origem após qualquer
      navegação (SC-2006, SC-2007).
- [ ] Retomada após processo encerrado e fallback para posição inválida (SC-2008).
- [ ] Hash da fonte idêntico e nenhum capítulo/seção/figura perdido (SC-2009).
- [ ] Compacta/média/expandida, paisagem, tema escuro, fonte 200%, TalkBack/D-pad (SC-2010).
- [ ] Tempos medidos e registrados; suíte verde; `git diff` sem esquema, permissão,
      `applicationId`, nome ou telas de negócio (SC-2011, SC-2012).

---

## 8. Baseline registrado (T001)

| Item | Valor |
|---|---|
| SHA-256 da fonte | `590697d70e8878321a40c7e6e39c1266c6b4138996f95ba671c6a2ff8f5ca92a` |
| Kotlin | 2.1.0 |
| Compose BOM | 2025.01.00 |
| Navigation Compose | 2.8.5 |
| DataStore Preferences | 1.1.1 |
| Dependências novas | nenhuma; `gradle/libs.versions.toml` inalterado |

A suíte `:tools:manualgen:test` e `:app:testDebugUnitTest` foi executada com JDK 17 após as
mudanças de navegação e permaneceu verde com as regras puras e o pacote contendo `sections`.

### 8.1 Medição do pacote (T058)

| Artefato | Tamanho |
|---|---|
| `manifest.json` | 82.503 bytes (≈ 80,6 KB), limite 400 KB |
| Pacote `assets/manual/` | 8.704 KB (≈ 8,5 MB), limite 12 MB |
| `app-debug.apk` | 96.300.311 bytes (build debug; inclui símbolos e não é comparável ao release) |

Nenhuma figura, dependência ou permissão nova foi adicionada. O APK debug não tem baseline
release nesta máquina; o valor fica registrado como medição atual, não como ganho.

### 8.2 Medições de latência (T057)

**Data**: 2026-12-04 · **Aparelho**: emulador `hw_test` (`emulator-5554`, `sdk_gphone64_x86_64`,
API 36), 1080 × 2400 px a 420 dpi, `-no-window -no-audio -no-boot-anim -gpu swiftshader_indirect`
· **Build**: `debug` (`:app:installDebug`).

**Como foi medido**: `app/src/androidTest/java/br/com/diecastcollector/help/HelpLatencyTest.kt`
cronometra de o toque até o estado esperado ficar disponível (painel do sumário na árvore de
semântica, capítulo novo na tela, sumário fechado depois do salto). O número **inclui** a
sincronização do `ComposeTestRule` e a animação de abertura, então é um limite superior do
tempo de interface — se coubesse em 300 ms, o tempo real também caberia. 15 amostras por medida
(30 na troca de capítulo: ida e volta).

| Medida | min | mediana | p90 | máx | Meta |
|---|---|---|---|---|---|
| Abertura do sumário | 223 ms | **343 ms** | 448 ms | 552 ms | ≤ 300 ms |
| Troca de capítulo | 301 ms | **397 ms** | 485 ms | 720 ms | ≤ 300 ms |
| Salto para seção | 317 ms | **422 ms** | 492 ms | 538 ms | ≤ 300 ms |

**Comparação com a meta**: as três medidas ficaram **acima de 300 ms** neste emulador com
renderização por software. Como o valor é um limite superior, não se pode afirmar que o
tempo real atende; também não se pode afirmar que não atende. A meta NFR-2001/SC-2011 fica
**não confirmada** até a medição em aparelho físico. A amostra de 720 ms é a primeira troca
de capítulo, com o pacote ainda frio (os seguintes estabilizam entre 300 e 480 ms).

### 8.3 Roteiro em classes de janela, tema, fonte e acessibilidade (T062)

Executado em 2026-12-04 no mesmo emulador, por script de `adb`/`uiautomator` em `build-logs/`
(ignorado pelo git) que força cada configuração, reabre o app, percorre
Ajustes → Ajuda e Manual → Manual completo → capítulo 1, abre e fecha o sumário e compara a
hierarquia de tela com a janela. Dumps e capturas em `build-logs/t062-*`.

| Configuração | Como foi forçada | Resultado |
|---|---|---|
| Compacta 411 dp · retrato · claro | padrão (1080 × 2400 @ 420 dpi) | sumário em gaveta que cobre a largura, faixa «Introdução e primeiros passos · Capítulo 1 de 35 · 3%», `Seção atual: Introdução`, barra inferior Anterior/Início/Próximo; nenhum texto fora da janela |
| Fonte 200% | `settings put system font_scale 2.0` | faixa quebra em duas linhas, barra inferior cresce, 48 dp preservados; nenhum texto fora da janela |
| Tema escuro | `cmd uimode night yes` | leitor e gaveta legíveis, item atual destacado; nenhum texto fora da janela |
| Paisagem | `user_rotation 1` com `accelerometer_rotation 0` | leitor e sumário alcançáveis, controle inferior dentro da janela |
| Média 702 dp | `wm density 246` | leitor aberto pela ajuda contextual com **sumário lateral**; escolher «1. Navegação principal» fecha o painel e devolve a largura ao texto |
| Expandida 900 dp | `wm density 192` | idem, com coluna de leitura centralizada e controles inferiores alinhados à janela |

**TalkBack**: serviço `com.google.android.marvin.talkback` habilitado; o app abre, a central
fica na árvore com rótulos (`Painel`, `Ajuda desta tela`, abas) e não há falha. Os **anúncios**
não foram ouvidos: o emulador roda com `-no-audio`, então essa parte fica **não verificada**;
o conteúdo anunciado (expandido/recolhido, capítulo e seção atuais, progresso, ordem de foco)
é verificado por `HelpAccessibilityTest`, que roda com a árvore de semântica.

**D-pad**: `input keyevent KEYCODE_DPAD_DOWN` na tela de Ajustes percorreu seis cartões com
destaque visível na captura; a **ativação por Enter** não foi exercitada.

**Limitações registradas**: neste emulador a central em janela média/expandida é lista-detalhe
e o leitor dessa lista não tem botão de sumário (`showTocAction = false`), por isso o roteiro
em média/expandida usa o leitor aberto pela ajuda contextual — é o caminho que tem o painel
lateral. A posição inválida (2.5) não foi reproduzida no aparelho: remover um capítulo exigiria
alterar o pacote; a regra está coberta por `HelpNavigationTest.validacao descarta topico
removido e seção removida`.

### 8.4 Regressão completa (T060)

Comando único (2026-12-04, JDK 17, emulador `hw_test` API 36, `build-logs/t1077-regressao.log`):

```bash
./gradlew :tools:manualgen:test :app:testDebugUnitTest :core:domain:test \
  :core:data:testDebugUnitTest :app:verifyManualHelp :app:lintDebug \
  :app:connectedDebugAndroidTest --continue
```

| Tarefa | Resultado |
|---|---|
| `:tools:manualgen:test` | 22 testes, 0 falhas |
| `:app:testDebugUnitTest` | 213 testes, 0 falhas |
| `:core:domain:test` | 82 testes, 0 falhas (`--rerun` em `build-logs/t1082-domain.log`) |
| `:app:verifyManualHelp` | verde |
| `:app:lintDebug` | verde (`app/build/reports/lint-results-debug.html`) |
| `:core:data:testDebugUnitTest` | 234 testes, **4 falhas idênticas ao baseline** |
| `:app:connectedDebugAndroidTest` | 350 testes; 23 de ajuda verdes |

Falhas de `:core:data:testDebugUnitTest` (mesmas em `build-logs/t501-baseline.log` com 182 testes e
`t801-baseline.log` com 228): `DataControlRepositoryTest` ×3 (`DomainError$Storage` em
`DataControlRepositoryImpl.kt:53` e `AssertionErrorWithFacts`) e
`RestorePerformanceTest.restauraMilExemplaresEDoisMilFotosEmMenosDeCincoMinutos`
(`SQLiteConstraintException`). Não têm relação com a ajuda e não foram alteradas.

Falhas da suíte instrumentada, todas fora da navegação do manual e instáveis por ordem/estado:
`HelpHubTest` ×2 na passada `t1077` (grupo «Acervo» fora da composição quando outra execução deixou
«Continuar leitura» — corrigido no teste rolando até o nó, sem afrouxar o assert e sem falhar em
`t1080`), `CatalogSearchFlowTest.trocarDeAbaNaoDuplicaEntradasNoHistorico` (também falha em
`t915`/`t916`, passou em `t1080`) e `UniqueExemplarWarningTest` (falhou em `t1080`, passa isolada em
`t1081-unicos.log`). Nenhum teste foi removido, ignorado ou afrouxado (V.4).

