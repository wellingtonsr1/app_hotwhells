# Contrato: Exportação de diagnóstico (`DiagnosticsExporter`)

**Feature**: `015-diagnostico-local` | **Versão do formato**: 1

## Entrada e saída

- **Entrada**: conjunto retido em `filesDir/diagnostics/` (≤ 2 MB) + `OutputStream` aberto pelo
  app a partir de uma Uri escolhida pelo usuário no SAF.
- **Saída**: arquivo `.jsonl` UTF-8, sem BOM, com uma linha de metadados e uma linha por evento
  válido, terminadas em `\n`.
- **Não há**: arquivo temporário, novo `FileProvider`, cópia em cache, envio automático.

## Fluxo

```text
Ajustes → "Exportar diagnóstico"
  → ActivityResultContracts.CreateDocument("application/jsonl")
      sugestão: diagnostico-diecast-AAAA-MM-DD-HHmmss.jsonl
  → Uri entregue ao DiagnosticsViewModel
  → ContentResolver.openOutputStream(uri, "wt")
  → DiagnosticsStore.exportTo(stream, metadata)
      linha 1: metadados
      linhas 2..N: eventos válidos, re-sanitizados
  → close/flush; UI recebe eventCount e bytes
```

Cancelamento no seletor = nenhuma Uri = nenhuma exportação, nenhuma mensagem de erro.

**Falha depois de o documento ser criado**: se a escrita falhar e o SAF já tiver criado um
documento de 0 byte (ou parcial), o app MUST tentar `DocumentsContract.deleteDocument(uri)`.
Quando a remoção não for possível (provedor não permite), a mensagem MUST informar que o arquivo
pode ter ficado vazio e orientar apagá-lo; o app MUST NOT deixar conteúdo parcial e MUST NOT
reportar sucesso (C10). O teste aceita documento ausente ou vazio, nunca com evento pela metade.

## Cabeçalho (linha 1)

```json
{"schemaVersion":1,"type":"export","exportedAt":"2026-12-05T17:10:00.001Z","appVersion":"0.1.0","apiLevel":36,"device":"Google sdk_gphone64_x86_64","from":"2026-12-05T16:58:02.110Z","to":"2026-12-05T17:09:59.900Z"}
```

- `from`/`to` refletem os eventos **exportados**, não o período pedido (não há seleção nesta
  versão). Sem eventos: `from` e `to` nulos.
- `device` é o modelo técnico, sanitizado e truncado; nunca serial, IMEI, `androidId` ou conta.

## Eventos

- Mesmo schema de `data-model.md` §5.
- Todos os eventos retidos são exportados (D-15); não há filtro por período.
- Nível, timestamp, categoria, origem, código, `correlationId`, `occurrenceId`, campos permitidos
  e stack seguro são preservados.
- A política de campos é **reaplicada** na exportação: campo desconhecido/proibido é removido;
  `message`/`stack` passam novamente pelo sanitizador. Se o arquivo tiver sido adulterado, o
  resultado continua seguro.
- Linha inválida/truncada/`schemaVersion` desconhecido é ignorada e contada em
  `skippedCount` (resultado da operação), sem conteúdo.

## Proibições

O arquivo exportado **não pode conter**:

- banco de dados, fotos, JSON/CSV do acervo;
- preço/valor financeiro, nota/observação, nome de modelo/série/coleção;
- senha, PIN, token, credencial, chave, dado de autenticação;
- conteúdo de arquivo importado ou texto de célula;
- caminho/URI escolhido pelo usuário ou URI de destino;
- e-mail, nome de usuário, conta, IMEI, serial ou `androidId`.

## Resultado e erros

```kotlin
sealed interface ExportResult {
    data class Success(val eventCount: Int, val skippedCount: Int, val bytes: Long) : ExportResult
    data object Empty : ExportResult          // arquivo válido só com metadados
    data class Failure(val reason: ExportFailure) : ExportResult
}

enum class ExportFailure { OPEN_FAILED, WRITE_FAILED, CANCELLED, UNKNOWN }
```

Mensagens em pt-BR (IV.1/IV.4), sem caminho, URI ou detalhe interno:

| Situação | Mensagem (exemplo) | Efeito |
|---|---|---|
| Sucesso | “Diagnóstico exportado: N eventos (X KB).” | Arquivo fechado; estado `success` |
| Vazio | “Não há registros de diagnóstico para exportar.” | Arquivo com metadados; estado `empty` |
| Destino inválido/sem permissão | “Não foi possível abrir o destino escolhido. Escolha outra pasta.” | Nada parcial no destino |
| Falha de escrita | “Não foi possível exportar o diagnóstico. Tente novamente.” | Sem arquivo parcial; documento vazio removido ou sinalizado; app segue |
| Cancelado no seletor | Nenhuma mensagem | Estado volta a `idle` |

- O evento técnico `EXPORT_SUCCEEDED`/`EXPORT_FAILED` registra apenas resultado, `eventCount` e
  `exportBytes`; **não** registra URI, caminho ou nome do arquivo.
- A exportação funciona offline e não chama serviço externo (VI.10).
- Exportar duas vezes: a segunda só começa depois de a primeira terminar; o botão fica
  desabilitado durante `exporting`.

## Segurança do destino

- O app só escreve na Uri concedida pelo SAF; não reutiliza a Uri depois do fluxo.
- Não amplia `file_paths.xml` nem exporta `FileProvider`.
- Não cria temporário; se uma implementação futura precisar, deve usar `cacheDir` privado e
  apagar em `finally`.
- O arquivo exportado é responsabilidade do usuário; o app informa que ele contém dados técnicos
  e não dados da coleção.

## Testes de contrato

`DiagnosticsExportTest` (JVM, `ByteArrayOutputStream`): metadados + eventos, campos/correlação
preservados, re-sanitização de arquivo adulterado, zero eventos, linha truncada ignorada, ausência
de banco/fotos/caminho/URI, falha de escrita sem conteúdo parcial.

`DiagnosticsExportDeviceTest`: além do SAF feliz, cobre falha de escrita com documento já criado
e confirma remoção (`deleteDocument`) ou ausência de conteúdo; documento vazio é aceitável apenas
com a mensagem de orientação (C10).

`DiagnosticsExportDeviceTest` (SAF real, API 26 e 36): criar documento, exportar, ler de volta,
cancelar, destino somente leitura.
