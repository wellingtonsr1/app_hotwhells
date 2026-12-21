# Quickstart — Validação da Spec 033: Diagnóstico e integridade

**Data**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Contratos**: [diagnostics-integrity.md](contracts/diagnostics-integrity.md), [backup-restore-reports.md](contracts/backup-restore-reports.md)

Guia de validação. Não contém implementação nem código de produção.

## Pré-requisitos

```bash
export JAVA_HOME=$PWD/.tools/jdk-17
export ANDROID_HOME=$PWD/.tools/android-sdk
export ANDROID_USER_HOME=$PWD/.tools/android-user-home
export ANDROID_AVD_HOME=$PWD/.tools/avd
```

- Emulador: AVD `diecast_test` (`.tools/avd`), API ≥ 26 (`adb devices` para conferir).
- Nunca usar o banco real em teste de inconsistência: sempre banco isolado/temporário.
- Nenhuma ferramenta nova é instalada; usar os SDKs/JDK existentes.

## 1. Compilar

```bash
./gradlew :core:domain:compileKotlin :core:data:compileDebugKotlin :app:compileDebugKotlin --offline
./gradlew :app:assembleDebug --offline
```

> **Correção (2026-12-21):** `:core:domain` é um módulo Kotlin JVM; as tarefas são `compileKotlin` e `test`, não `compileDebugKotlin`.

## 2. Testes automatizados (mínimos)

```bash
# Domínio e classificação pura (matriz Íntegro/Atenção/Falha/Não concluído)
./gradlew :core:domain:test --offline --tests "*Integrity*"

# Dados: backup/restauração, integridade em banco isolado, diagnóstico (eventos/filtros/detalhe/privacidade)
./gradlew :core:data:testDebugUnitTest --offline --tests "*BackupServiceTest" --tests "*DatabaseIntegrity*" --tests "*Diagnostics*"

# App: ViewModels, correlação de operações, TransferOutput
./gradlew :app:testDebugUnitTest --offline --tests "*DiagnosticsViewModelTest" --tests "*DiagnosticsOperationCorrelationTest" --tests "*TransferOutputTest" --tests "*TransferWorkerCorrelationTest"
```

Resultado esperado: todos verdes. Casos mínimos:
- **Diagnóstico**: listagem ordenada (mais recente primeiro), filtros de nível/período/categoria, contagem, detalhe, estado vazio, paginação, ausência de dados sensíveis e exportação igual à fonte.
- **Integridade**: banco íntegro → `INTACT`; violação de chave estrangeira/estrutura ausente/versão incompatível → `FAILED`; banco íntegro com fotos ausentes/órfãs → `ATTENTION`; erro/interrupção → `NOT_COMPLETED`; dados do banco inalterados antes/depois; banco em teste isolado.
- **Backup**: válido → `validated=true` e itens `OK`; contagem divergente, esquema incompatível, arquivo obrigatório ausente, hash de foto divergente → falha sem abrir/alterar destino; falta de espaço/gravação → falha e temporário removido; backup anterior preservado.
- **Restauração**: `REPLACE` e `MERGE` com relatório, contagens antes/depois e fotos; distinção substituição × inclusão; backup antigo compatível; falha/cancelamento com preservação e evento correto.

Interface (emulador ou Robolectric conforme o teste):

```bash
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.settings.DiagnosticsScreenTest
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.transfer.BackupScreenTest
./gradlew :app:connectedDebugAndroidTest --offline \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.ResponsiveAccessibilityTest
```

## 3. Validação manual no emulador

1. Abrir **Ajustes** → cartão **Diagnóstico e suporte**; conferir resumo, **Exportar diagnóstico** e o atalho para abrir a tela.
2. Na tela **Diagnóstico e suporte**, conferir as seis seções e o resumo (total, erros, avisos, evento mais recente e mais antigo; texto de vazio quando sem eventos).
3. Em **Eventos recentes**, alternar Todos/Informações/Avisos/Erros, período (Hoje, 7, 30 dias e personalizado) e categoria; conferir a contagem, a ordem do mais recente ao mais antigo, paginação e estado vazio com filtro sem resultado.
4. Tocar em um evento; conferir data/hora, nível, categoria, origem, mensagem técnica e campos; confirmar que não há preço, nota, foto nem nome do acervo.
5. Em **Integridade do banco**, tocar em **Verificar integridade do banco**; confirmar indicador, bloqueio de toque duplo, resultado (íntegro em aparelho de teste), data/hora, duração e itens; tocar em detalhes.
6. Em **Última operação de backup** e **Última restauração**, conferir estado vazio antes e resultados depois das operações abaixo; reabrir a tela e confirmar que os resultados persistem pelo diagnóstico.
7. Criar um backup em **Backup e restauração**; conferir a tabela de validação e **Backup validado**. Em teste isolado, confirmar falha com backup anterior preservado (não usar backup válido do usuário para corromper).
8. Restaurar o backup por **Substituir** e por **Mesclar** (em conjunto de teste); conferir relatório, tabela Antes/Depois com o rótulo do modo e fotos; conferir o aviso de reabrir o app.
9. Cancelar/invalidar uma restauração em teste isolado; conferir mensagem de cancelada/interrompida e de preservação.
10. Exportar diagnóstico pela tela e pelo cartão; conferir arquivo JSONL com eventos novos e sem dados sensíveis.
11. Repetir em tema claro e escuro, 360 dp com fonte 200%, tablet (classe média/expandida) e TalkBack: sem corte, sobreposição, botão encoberto ou rolagem horizontal; anúncio do resultado da verificação.
12. Ajuda: conferir que o botão do cabeçalho abre o capítulo de diagnóstico e os botões de seção abrem a âncora correspondente no manual.

## 4. Documentação e verificação do manual

```bash
./gradlew :app:verifyManualHelp --offline
```

Conferir:
- Capítulo de **Diagnóstico e suporte** no manual com `tela: settings/diagnostics` e seções com âncoras.
- Capítulo 29 atualizado (validação de backup e relatório de restauração), política de privacidade do diagnóstico mantida.
- `INDICE_FUNCIONALIDADES.md`, `MATRIZ_COBERTURA.md` e histórico do manual atualizados.

## 5. Regressão e entrega

- Exportação de diagnóstico e backup v1 continuam compatíveis.
- Nenhum registro do acervo alterado por verificação, inspeção ou diagnóstico; nenhuma migração (Room continua v5).
- Funcionalidades de Configurações, Backup/restauração e demais telas sem regressão nos testes existentes.
- No fim, gerar e instalar os APKs conforme o fluxo do projeto:

```bash
./gradlew :app:assembleDebug :app:assembleRelease --offline
```

APKs: `app/build/outputs/apk/debug/app-debug.apk` e `app/build/outputs/apk/release/app-release.apk`.

## Nota de execução (2026-12-21)

- Correção: `:core:domain` é módulo Kotlin JVM (`compileKotlin`, `test`), não `compileDebugKotlin`.
- Domínio: `DatabaseIntegrityTest` 10/10 verde.
- Dados: `DiagnosticsListingTest` 9/9, `DatabaseIntegrityTest` 8/8, `BackupServiceTest` verde (com T020/T028).
- App: `DiagnosticsViewModelTest`/`DiagnosticsIntegrityViewModelTest` 11/11, `TransferOutputTest`/`TransferWorkerCorrelationTest` 19/19.
- Interface: 35 testes em `DiagnosticsScreenTest`, `BackupScreenTest` e `SettingsDiagnosticsWindowTest`; 4 falhas corrigidas em `DiagnosticsScreenTest` e a suíte repetida (log `build-logs/033-diagnostics-ui.log`).
- Serviço de privacidade em aparelho: `DiagnosticsPrivacyDeviceTest` ampliado com eventos novos.
