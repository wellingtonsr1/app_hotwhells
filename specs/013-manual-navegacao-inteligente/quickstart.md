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
