# Contrato — Validação de backup e relatório de restauração (Spec 033)

**Data**: 2026-12-20 | **Spec**: [spec.md](../spec.md) | **Plano**: [plan.md](../plan.md) | **Modelo**: [data-model.md](../data-model.md)

Comportamento obrigatório de criação/validação de backup e de restauração. Formato do pacote permanece **v1**.

## 1. Criação e validação (`BackupService.create`)

Fluxo obrigatório:

1. Snapshot consistente do banco + contagens esperadas da origem (todas as tabelas de `DatabaseSchema.TABLES` e imagens referenciadas existentes).
2. Gerar o ZIP completo (v1) em arquivo temporário privado (cache), com `manifest.json`, `data/diecast.db` (e `-wal` se houver), `images/...`, exportação aberta e `README.txt` — mesmo conteúdo atual.
3. Validar o pacote gerado com a mesma rotina de `inspect`/`validate` **antes** de abrir o destino:
   - **Formato** (`FORMAT`): `format_version == 1`; manifesto legível; data de criação válida.
   - **Esquema** (`SCHEMA`): `schema_version` ≥ 1, ≤ versão do app; igual à versão do banco do pacote.
   - **Estrutura** (`STRUCTURE`): pacote contém `manifest.json`, `data/diecast.db` e todos os arquivos listados no manifesto; na criação, todas as tabelas de `DatabaseSchema.TABLES` presentes; nenhum arquivo obrigatório ausente.
   - **Banco** (`DATABASE`): `PRAGMA integrity_check == ok`.
   - **Chaves estrangeiras** (`FOREIGN_KEYS`): `PRAGMA foreign_key_check` sem violações.
   - **Contagens** (`COUNTS`): contagem de cada tabela no banco do pacote = contagem declarada no manifesto; contagem declarada = contagem esperada da origem (RF-011). Divergência → `COUNT_MISMATCH`.
   - **Fotos** (`PHOTOS`): toda foto referenciada em `photo.path` tem entrada no manifesto com tamanho e SHA-256 conferidos; `missing_images` declarado = fotos referenciadas ausentes na origem. Referenciada ausente na origem → `WARN` (não bloqueia); arquivo listado ausente/divergente ou vínculo inválido → `FAIL` (`MISSING_FILE`/`SIZE_MISMATCH`/`CHECKSUM_MISMATCH`). Sem decodificação visual das imagens (D3).
4. Só depois de `BackupValidation.validated == true`, abrir o `OutputStream` do destino e copiar o temporário; apagar o temporário em `finally`.
5. Devolver `BackupSummary` com `validation` preenchida. Em qualquer falha: lançar `BackupException` com o motivo atual (`BackupFailure`); nenhum destino é aberto; o backup válido anterior permanece; arquivos temporários são removidos; o chamador registra `BACKUP_FAILED` no diagnóstico com `errorCode` e `validationChecks` parciais.
6. Sucesso registra evento de conclusão de backup com `validationChecks`, contagens principais, `schemaVersion`, `warningCount` e `missingCount`.

**Compatibilidade**: `inspect()` em backup antigo (esquema menor) continua aceitando pacote v1 cuja versão ≤ versão atual; tabelas novas ausentes no pacote não são exigidas (a migração do Room as cria na restauração). Arquivo de esquema mais novo continua recusado (`NEWER_SCHEMA`).

## 2. Inspeção (`inspect`) e restauração (`restore`)

- `inspect` continua sem gravar dados do usuário; devolve `ValidatedBackup` com `validation` (itens verificados + avisos).
- `restore(packageFile, mode)` mantém: revalidação do pacote, backup de cópia do banco e fotos, fechamento do banco, rollback em falha, confirmação explícita anterior (tela) e aviso de reabrir o app.
- `restore` devolve `RestoreReport`; em falha com rollback executado, a mensagem e o registro indicam que os dados anteriores foram preservados (`PRESERVED=true`); se o rollback falhar, `PRESERVED=false` e a falha é informada com clareza.

### 2.1 Contagens e modo

| Modo | Rótulo na tela | "Antes" | "Depois" | Fotos restauradas | Avisos |
|---|---|---|---|---|---|
| `REPLACE` | Substituição | contagens do banco local antes de restaurar | contagens do pacote validado | `imageCount` do pacote | `missingImages > 0` (fotos ausentes no backup) |
| `MERGE` | Inclusão (mesclagem) | contagens do banco local antes de mesclar | contagens do banco local após a transação | imagens novas copiadas (novas em `images/`) | exemplares ignorados por código existente, itens não sobrescritos, fotos ausentes do pacote |

- Entidades exibidas: `ReportEntity` (`data-model.md` §2); linhas com ambos os valores zero podem ser omitidas.
- **Proibido** afirmar que registros foram "adicionados" no modo `REPLACE`; os títulos/descrições da comparação seguem o modo real.
- Cancelamento antes da confirmação: nada muda, nenhum relatório de sucesso.
- Cancelamento durante a operação: rollback é executado; o evento registra `status=cancelled` e `PRESERVED=true` (ou `false` se o rollback falhar); a tela informa que a restauração foi cancelada/interrompida e se os dados anteriores foram preservados.
- Interrupção por morte do processo: último evento é `RESTORE_STARTED`; a seção "Última restauração" mostra "Interrompida — não foi possível confirmar se os dados anteriores foram preservados; verifique a coleção e o backup".

## 3. Transporte pelo WorkManager (`TransferOutput`)

- `TransferOutput.summary`/`readSummary` continuam carregando `BackupSummary`; acrescentar `validationChecks` (texto `check:state ...`), `warningCount`, `missingCount`, `restoredPhotos`, `mode`, `resultState`, `preserved`.
- `RestoreReport` trafega como primitivos: `beforeCounts`/`afterCounts` no formato `chave:valor` separado por espaço (mesmas chaves de `ReportEntity`); warnings por código/count.
- `TransferWorker`:
  - backup: `OperationKind.BACKUP` (`BACKUP_STARTED`/`OPERATION_FINISHED`/`BACKUP_FAILED`) com campos de validação e contagens;
  - restauração: `OperationKind.RESTORE`, com campos do relatório em `finish`/`fail`/`cancel` (modo, versões, contagens antes/depois, fotos, avisos, resultado, preservado);
  - falha de backup/restauração mantém `TransferOutput.failure` (`BackupFailure` + detalhe) para a tela.
- Nenhum dado pessoal ou conteúdo do acervo trafega.

## 4. Tela de Backup e restauração

- **Após criar**: seção/cartão com tabela de verificação e resultado (formato, esquema, integridade do banco, chaves estrangeiras, contagem de registros, fotografias, resultado final "Backup validado"), com `OK`/`Aviso`/`Falha` em texto + ícone (não só cor); avisos de fotos ausentes aparecem explicitamente; o comportamento atual de "Backup criado" e a dica permanecem.
- **Falha na criação**: mostra o motivo atual traduzido (`BackupFailure`) e informa que o backup anterior foi preservado; nenhum texto de sucesso.
- **Após restaurar (`REPLACE`) ou mesclar (`MERGE`)**: relatório com data/hora, versão do backup, versão do esquema, tabela "Entidade | Antes | Depois" com o rótulo do modo (substituição ou inclusão), quantidade de fotografias restauradas, avisos e resultado final. A seção pode ser expansível para não alongar a tela; o aviso atual de reabrir o app continua.
- **Falha/cancelamento**: mensagem clara de cancelada/interrompida e de preservação dos dados anteriores; nenhum texto de sucesso antes do fim efetivo.
- Ações atuais (criar, inspecionar, restaurar substituindo, mesclar, cancelar, limpar) preservadas; textos em `strings.xml`; acessibilidade (tabelas com descrição por linha, alvos ≥ 48 dp, sem corte em 360 dp/fonte 200%).

## 5. Tags de teste (proposta)

`backup-validation-table`, `backup-validation-final`, `backup-created-validation`, `restore-report`, `restore-compare-table`, `restore-report-mode`, `restore-report-warnings`, `restore-failure-preserved`, `backup-failure-preserved`.

**Testes existentes preservados**: `BackupServiceTest`, `BackupScreenTest`, `BackupIntegrityTest`, `TransferWorkerTest`, `TransferOutputTest`, `RestoreCacheTest`, `RestorePerformanceTest`, `RarityBackupTest`, `RestorationIntegrityTest`, `RestorationWindowTest` — adaptados à nova assinatura/relatório, sem remover verificações.
