# Diecast Collector

![Banner](docs/banner.png)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.1-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Room](https://img.shields.io/badge/Room-SQLite-3DDC84?logo=android&logoColor=white)](https://developer.android.com/training/data-storage/room)
[![Offline first](https://img.shields.io/badge/Offline-first-555555)](#privacidade-e-offline)

Aplicativo Android nativo para catalogar miniaturas 1:64 de **qualquer fabricante**
(Hot Wheels, Matchbox, Mini GT, Greenlight e outros). Distingue
**modelo → variante → exemplar**, trata fabricante como dado do banco (não enum) e funciona
**100% offline**: o banco Room local é a coleção.

## Destaques

- Cadastro rápido em dois passos, com fotos, condição, embalagem e localização.
- Catálogo com busca tolerante a acentos, sem sair da tela.
- Painel com totais, investido, estimado e diferença.
- Financeiro por fabricante, série, coleção e mês.
- Lista de desejos com prioridade e vínculo ao catálogo.
- Movimentação com histórico e arquivamento.
- Backup e restauração via Storage Access Framework, sem permissão ampla de armazenamento.
- Importação e exportação de dados.
- Tema claro e escuro.

## Capturas

| Painel | Catálogo | Novo exemplar |
|---|---|---|
| ![Painel](docs/demo_dashboard.png) | ![Catálogo](docs/e2e-6-catalogo-com-exemplar.png) | ![Novo exemplar](docs/e2e-4-novo-exemplar.png) |

## Arquitetura

Quatro módulos Gradle:

- `:core:domain` — Kotlin puro, modelos e casos de uso.
- `:core:data` — Room, arquivos, importação e exportação.
- `:core:ui` — design system compartilhado.
- `:app` — navegação, features e injeção de dependência.

Stack: Kotlin 2.1, Jetpack Compose (Material 3), Room, Hilt, Coroutines/Flow.

## Pré-requisitos

- **JDK 17** (Java 11 não compila).
- **Android SDK** com `platforms;android-36` e `build-tools;36.0.0`.
- Emulador ou aparelho com **API 36** para os testes instrumentados.

## Como compilar

```bash
# Testes + APK debug + lint
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest \
          :app:assembleDebug :app:lint

# APK release
./gradlew :app:assembleRelease

# Bundle (Play Store)
./gradlew :app:bundleRelease
```

Saídas:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

## Assinatura

O release usa `keystore.properties` e `keystore/release.jks`, ambos ignorados pelo Git.
**Guarde uma cópia dos dois e da senha.** Sem eles não é possível atualizar o app por cima.

O debug usa o pacote `br.com.diecastcollector.debug`; o release, `br.com.diecastcollector`.
Para trocar sem perder a coleção: crie um backup no app instalado, instale o release e
restaure em **Ajustes → Backup e restauração**.

## Privacidade e offline

Nenhum dado sai do aparelho: sem conta, sem telemetria, sem permissão ampla de
armazenamento. Importação e backup usam Storage Access Framework.

## Documentação

- Especificação funcional e plano: [`specs/001-diecast-collector/`](specs/001-diecast-collector/)
- Retomar o trabalho em outra máquina: [`docs/continua.md`](docs/continua.md)
- Simulação animada do app: [`docs/simulacao-app.mp4`](docs/simulacao-app.mp4)

## Estado atual

Fases 1–5 verificadas no emulador. Entregues também: busca no catálogo, financeiro,
lista de desejos, movimentação com histórico e backup agendado. Ver detalhes em
[`specs/001-diecast-collector/tasks.md`](specs/001-diecast-collector/tasks.md).
