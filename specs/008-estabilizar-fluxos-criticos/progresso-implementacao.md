# Progresso da implementação — feature 008

> Registro de pausa em **29/11/2026**. Nada foi commitado; o trabalho está na árvore de
> trabalho (`git status` abaixo). Este arquivo existe só para retomar sem redescobrir o
> estado; pode ser removido ao concluir a feature.

## Como retomar

```bash
export JAVA_HOME=$PWD/.tools/jdk-17
./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleDebug :app:lintDebug
```

Emulador usado: `hotwheels_test` (KVM disponível). Subir com:

```bash
.tools/android-sdk/emulator/emulator -avd hotwheels_test -no-window -no-audio \
  -no-boot-anim -gpu swiftshader_indirect -no-snapshot &
.tools/android-sdk/platform-tools/adb wait-for-device
```

## O que já está implementado

### Importação (US1)
- `ImportValueParsers` (datas estritas, centavos com `BigDecimal`, cores e hierarquia).
- Códigos `E009`/`E010` e validação no `CsvImportPipeline` com as mensagens do contrato.
- `ImportCatalogIndex` + snapshots por tabela nos DAOs (sem N+1).
- `CsvImportService` reescrito: marca, veículo real, modelo, série, cores primária/secundárias,
  localização hierárquica, coleção, variante, exemplar e aquisição; contadores novos; auditoria
  `source = "import"`; divergências preservadas e registradas (FR-617/FR-621).
- Estimativa de criações em `ImportPreview.creationEstimate`, exibida em `ImportScreen`.
- `TransferOutput` transporta as seis contagens novas.
- Testes novos: parsers, índice, E009/E010, persistência completa, estimativa, escala 900
  linhas com auxiliares, índice de busca após importação.

### Imagens (US2)
- `ImageUriReader.readImageBytes` (I/O fora da main).
- `BitmapSampling` (maior lado ≤ 1.280 px, potência de 2) integrado aos dois provedores ML Kit,
  com `recycle()` em `finally`.
- `PhotoCaptureActions` e `BarcodeScanScreen` leem o URI em `LaunchedEffect`, mostram
  carregamento e erro próprios.

### Backup (US3)
- `TransferIo.deleteRestoreFile`/`sweepRestoreCache` (24 h).
- `TransferWorker` limpa cópia ao falhar a inspeção e o temporário após restaurar.
- `BackupViewModel.dismissPending()` apaga em I/O.
- Cartão de mesclagem só com **Reabrir o app**.
- **Decisão técnica**: o MERGE passou a usar a conexão e a transação do Room em vez de abrir
  uma conexão SQLite paralela. Os gatilhos de invalidação são `TEMP` da conexão do Room;
  escrever em conexão paralela não acorda `Flow`s e o `refreshVersionsAsync()` não vê a
  escrita. Com a transação do Room, a consulta reativa é notificada no commit — sem fechar
  o banco e sem exigir reinício para consistência. Teste novo em `BackupServiceTest`.

### Diálogos e busca (US4/US5)
- `Modifier.dialogInsetsPadding()` só com fontes da janela do diálogo (sem listener na
  Activity, sem `getIdentifier`).
- `SearchDao.observeResults` observa `PhotoEntity::class`.
- Teste de reatividade do DAO e teste de tela do diálogo.

### Documentação
- `specs/001-diecast-collector/contracts/import-format.md`.
- `docs/manual/MANUAL_USUARIO_COMPLETO.md` e `specs/002-manual-usuario/inventario.md`.

## Verificações já executadas

| Comando | Resultado |
|---|---|
| `:core:data:testDebugUnitTest` | **verde** (após as correções) |
| `:app:testDebugUnitTest` | **verde** |
| `:app:assembleDebug` + `:app:lintDebug` | **BUILD SUCCESSFUL**; 23 avisos, nenhum `HardcodedText`, `InternalInsetResource`, `DiscouragedApi` ou `ModifierFactoryExtensionFunction` |
| `git diff --stat` em `AppDatabase.kt`, `core/data/schemas`, `AndroidManifest.xml`, `app/build.gradle.kts`, `libs.versions.toml` | **vazio** (preservação OK) |
| Instrumentados `PhotoCaptureTest`, `BarcodeScanScreenTest`, `BackupScreenTest` | verdes na última execução (17 testes, exceto os 3 abaixo) |
| `DialogInsetsResponsiveTest` | **corrigido, ainda não reexecutado** (o teste comparava a moldura errada; agora usa `onRoot`) |

## Pendências

1. Reexecutar `DialogInsetsResponsiveTest` no emulador.
2. Criar/executar os instrumentados ainda não escritos:
   - `SearchPhotoReactivityTest` (T649);
   - `MlKitLargeImageTest` (T634);
   - extensões de thread/carregamento em `PhotoCaptureTest` (T631) e `BarcodeScanScreenTest` (T632)
     — os estados de UI já foram adicionados; falta o caso de thread com resolvedor falso.
3. Rodar a suíte instrumentada de `feature.transfer` completa (T642) e conferir cache vazio.
4. Marcar as tarefas concluídas em `tasks.md` (`[X]`).
5. Acrescentar a seção de evidências em `docs/validacao.md` (T652/T653) com os comandos e
   resultados acima, incluindo as limitações.
6. Revisão final de `git diff` e commit (não feito).

## Arquivos novos

- `core/data/.../importexport/{ImportValueParsers,ImportCatalogIndex}.kt`
- `core/data/.../recognition/BitmapSampling.kt`
- `app/.../feature/media/ImageUriReader.kt`
- testes: `ImportValueParsersTest`, `ImportCatalogIndexTest`, `CsvImportEdgeCasesTest`,
  `CsvImportPersistenceTest`, `BitmapSamplingTest`, `SearchDaoPhotoReactivityTest`,
  `RestoreCacheTest`, `DialogInsetsResponsiveTest`
- este arquivo.
