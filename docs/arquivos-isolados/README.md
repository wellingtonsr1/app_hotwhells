# Arquivos isolados de outros aplicativos

Este diretório guarda arquivos que não pertencem ao projeto Diecast Collector.
Eles ficam fora de qualquer source set do Android, por isso não entram no build.

## minhasfinancas/visual/VisualCaptureTest.kt

- **Origem:** teste de captura visual do aplicativo «Minhas Finanças» (`package br.com.minhasfinancas.visual`).
- **Como apareceu:** estava em `app/src/androidTest/kotlin/br/com/minhasfinancas/visual/` como arquivo não versionado.
- **Problema:** o pacote e a `MainActivity` não existem neste projeto. O build `:app:assembleDebugAndroidTest` falhava com «Unresolved reference 'MainActivity'» e «onRoot».
- **Ação (2026-12-27):** o arquivo foi movido para cá, sem alteração de conteúdo, para preservar o trabalho alheio.
- **Retorno:** se o teste for necessário, copie-o para o repositório do Minhas Finanças em `app/src/androidTest/kotlin/br/com/minhasfinancas/visual/`.
