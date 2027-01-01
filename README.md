<p align="center">
  <img src="docs/banner.png" alt="Diecast Collector — catálogo offline de miniaturas 1:64" width="100%">
</p>

<h1 align="center">Diecast Collector</h1>

<p align="center">
  Catálogo <strong>offline-first</strong> para Android de miniaturas 1:64 de qualquer fabricante —<br>
  Hot Wheels, Matchbox, Mini GT, Greenlight e outros. Organize <strong>modelo → variante → exemplar</strong>.
</p>

<p align="center">
  <a href="https://kotlinlang.org/"><img src="https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.1"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="https://developer.android.com/training/data-storage/room"><img src="https://img.shields.io/badge/Room-SQLite-003B57?logo=sqlite&logoColor=white" alt="Room"></a>
  <img src="https://img.shields.io/badge/Hilt-DI-2E7D32" alt="Hilt">
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
  <img src="https://img.shields.io/badge/Offline-sem%20INTERNET-6B6B6B" alt="Offline">
</p>

---

## Sobre o app

Toda a coleção vive no banco Room do próprio aparelho. O app não pede conta, não tem
telemetria e não declara a permissão `INTERNET`: nenhum dado sai do celular. Importação
e backup usam o Storage Access Framework (SAF), sem permissão ampla de armazenamento.

- **Modelo → variante → exemplar**: o fabricante é registro do banco, não uma lista
  fechada — o nome é digitado no cadastro e reaproveitado por sugestão.
- **Tema claro e escuro** com paleta própria (Chalk e Ink Black, com acentos Flame Red e
  Hot Orange), tipografia escalável e telas responsivas.
- **Ficha completa do exemplar**: fotos, condição, embalagem, observações, localização,
  aquisição e histórico de movimentações.

## Funcionalidades

| Área | O que faz |
|---|---|
| **Painel** | Resumo da coleção com atalhos para cadastro e busca. |
| **Catálogo** | Lista, busca com acentos e ordem (índice FTS4), filtros combináveis, modos lista/grade/galeria, incompletos, modelos, variantes e exemplares. |
| **Lista de desejos** | Prioridade, valores mínimo/máximo, loja, link; «Comprei» gera o exemplar e a aquisição; «Desistir» mantém o histórico. |
| **Financeiro** | Investido, estimado, diferença, custo médio e gastos por fabricante, série, coleção e mês, com intervalo livre. |
| **Relatórios** | Composição da coleção, miniaturas mais caras, gastos por período, duplicatas disponíveis, modelos mais valorizados, coleção completa/incompleta. |
| **Coleções e séries** | Agrupamentos da coleção, com localizações e duplicados para negociação. |
| **Anúncios** | Gera artes JPEG individuais ou em lote (vertical 1080×1920 e quadrado 1080×1080) com dados e fotos do acervo; modelos Esportivo, Premium, Promocional, Minimalista, Futurista, Racing, Vintage, Luxo e Catálogo (individual) e Lote (lote), preferências comerciais, estados do anúncio, encerramento por motivo (Vendido, Trocado, Desisti de vender, Outro motivo) integrado a negociações, histórico e compartilhamento. |
| **Etiquetas** | Geração de código QR, seleção em lote, leitura e pré-visualização para impressão. |
| **Backup e restauração** | Backup manual em ZIP (manifesto + SHA-256 + escrita atômica), backup automático agendado (WorkManager, com retenção de cópias), importação CSV/XLSX e diagnóstico local. |
| **Ajuda e acessibilidade** | Ajuda embarcada, contraste validado, suporte a fonte ampliada e leitor de tela. |

## Capturas de tela

<p align="center">
  <img src="docs/validacao-035-painel.png" alt="Painel do Diecast Collector (tema claro)" width="300">
</p>

<p align="center"><em>Painel — tema claro (captura real do app, dez/2026).</em></p>

A simulação animada do app está em [`docs/simulacao-app.mp4`](docs/simulacao-app.mp4)
(maquete animada, não gravação de tela), gerada por
[`tools/mockup/simulacao.py`](tools/mockup/simulacao.py). O banner do topo sai de
[`tools/banner.py`](tools/banner.py), usando o ícone e a captura reais.

## Arquitetura

Kotlin 2.1 + Jetpack Compose (Material 3) + Room + Hilt, em quatro módulos Gradle:

| Módulo | Responsabilidade |
|---|---|
| `:core:domain` | Regras de domínio em Kotlin puro (sem Android). |
| `:core:data` | Room (banco v5, com migrações e validação de integridade), arquivos, import/export e ML Kit. |
| `:core:ui` | Design system: paleta, tipografia, componentes. |
| `:app` | Navegação, telas, ViewModels e injeção de dependência. |
| `:benchmark` / `:tools:manualgen` | Baseline de desempenho e gerador do manual. |

## Como compilar

**Pré-requisitos**

- **JDK 17** (Temurin 17 é o que o projeto usa). Java 11 **não compila**: o
  `compileOptions`/`jvmTarget` do projeto é 17.
- **Android SDK** com `platforms;android-36` e `build-tools;36.0.0`, apontado em
  `local.properties`:
  ```properties
  sdk.dir=/caminho/para/Android/Sdk
  ```
- Para os testes instrumentados: emulador ou aparelho com **API 36** (o debug inclui
  x86_64; o release filtra para ARM).

Neste checkout a toolchain usada na verificação foi instalada em `.tools/` (fora do git):

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_HOME="$PWD/.tools/android-sdk"
export ANDROID_AVD_HOME="$PWD/.tools/avd"
```

**Comandos**

```bash
# Testes de domínio, dados e ViewModel + APK de debug + lint
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest \
          :app:assembleDebug :app:lint

# Fluxo completo no emulador (catálogo → modelo → variante → exemplar)
./gradlew :app:connectedDebugAndroidTest

# Só o APK
./gradlew :app:assembleDebug
# saída: app/build/outputs/apk/debug/app-debug.apk
```

O lint reprova o build com erro (avisos não bloqueiam); o relatório fica em
`app/build/reports/lint-results-debug.txt`.

## Assinatura e atualização

O release é assinado com `keystore.properties` e `keystore/release.jks`, ambos fora do
versionamento (`.gitignore`). **Guarde uma cópia dos dois e da senha:** sem essa chave não
há como instalar uma atualização por cima — só reinstalar do zero.

**Estado nesta máquina (2026-11-23):** os dois arquivos existem e o build de release sai
assinado — certificado `CN=Diecast Collector`, alias `diecast`, SHA-256
`a7daef55…484f`. A senha existe **apenas** dentro de `keystore.properties`.

Essa chave foi gerada aqui e é **diferente** da documentada em
[specs/001-diecast-collector/tasks.md](specs/001-diecast-collector/tasks.md) (T136,
`CN=Colecao de Miniaturas`, SHA-256 `45c4bed6…f4775`, de outra máquina). Se algum aparelho
já tem o app assinado por aquela chave, instalar o APK gerado aqui exige desinstalar antes
— e isso apaga os dados.

```bash
./gradlew :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk
./gradlew :app:bundleRelease     # app/build/outputs/bundle/release/app-release.aab
```

O debug usa o pacote `br.com.diecastcollector.debug`; o release, `br.com.diecastcollector`.
Para trocar de um para o outro sem perder a coleção: crie um backup no app instalado,
instale o release e restaure o pacote em **Ajustes → Backup e restauração**.

## Documentação

- **Manual do usuário:** [`docs/manual/MANUAL_USUARIO_COMPLETO.md`](docs/manual/MANUAL_USUARIO_COMPLETO.md)
- **Especificações funcionais (001–039):** [`specs/`](specs/)
- **SPEC 039 — Integração de anúncios com negociações:** [`specs/039-integracoes-anuncios-negociacoes/spec.md`](specs/039-integracoes-anuncios-negociacoes/spec.md); relatório de auditoria em [`specs/039-integracoes-anuncios-negociacoes/auditoria/RELATORIO-FINAL.md`](specs/039-integracoes-anuncios-negociacoes/auditoria/RELATORIO-FINAL.md)
- **Retomar o trabalho em outra máquina:** [`docs/continua.md`](docs/continua.md)
- **Última auditoria de saúde (22/12/2026, nota 7,9/10):** [`docs/auditoria-geral-2026-12-22.md`](docs/auditoria-geral-2026-12-22.md)
- **Decisões de arquitetura (ADRs):** [`docs/`](docs/) (`adr-*.md`)

## Estado atual

- **Testes JVM:** 1.324 executados, 0 falhas (verificado em 24/12/2026).
- **Lint:** 1 erro conhecido em `BackupViewModel.kt:217` (`getStorageVolume` exige API 29,
  mínimo é 26), que reprova `:app:lintDebug`. Os demais apontamentos são avisos.
- **Auditoria 22/12/2026:** 0 problemas críticos, 7 médios (sem paginação em listas e
  relatórios, índice de busca verificado a cada abertura, leitura de imagem sem limite de
  bytes, notificações, entre outros).
- **Versão:** `0.1.0` (versionCode 1).

Nenhum dado sai do aparelho: sem conta, sem telemetria, sem permissão ampla de
armazenamento (importação e backup usam Storage Access Framework).
