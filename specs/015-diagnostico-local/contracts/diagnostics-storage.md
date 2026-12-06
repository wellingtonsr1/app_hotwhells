# Contrato: Armazenamento local (`DiagnosticsStore`)

**Feature**: `015-diagnostico-local` | **Versão**: 1

## Localização

```text
filesDir/
└── diagnostics/
    ├── diagnostics-1764950000000.jsonl   # arquivo ativo ou rotacionado
    ├── diagnostics-1764949000000.jsonl
    └── diagnostics-1764948000000.jsonl
```

- Diretório privado do app; criado sob demanda com `mkdirs()`.
- Fora de `databases/`, de `files/images/` e de `cacheDir`.
- **Nunca** acessado pelo Room, pelo backup manual ou pela exportação de dados do acervo.
- Excluído do backup do Android por `backup_rules.xml` e `data_extraction_rules.xml`
  (`<exclude domain="file" path="diagnostics" />`).

## Limites

| Parâmetro | Valor | Verificação |
|---|---|---|
| Tamanho por arquivo | 512 KB (524.288 bytes) | antes de anexar; se `atual + linha > limite`, rotaciona |
| Arquivos mantidos | 4 (ativo + 3 rotacionados) | ao rotacionar, remove os mais antigos acima de 4 |
| Teto total | 2 MB (2.097.152 bytes) | após rotação; remove o mais antigo até caber |
| Retenção | 14 dias | na abertura e em cada rotação, por `lastModified` |
| Linha | ≤ 24 KB após sanitização | stack truncado em 16 KB; se exceder, corta e marca `truncated` |

Valores provisórios (V.8/V.9), confirmados por `DiagnosticsStorageTest` com 100.000 eventos
(SC-3006) e registrados em `docs/validacao.md`.

## Operações

### `append(entry): Result<Unit>` (assíncrono)

Chamado pelo consumidor único. Serializa, mede, rotaciona se necessário e escreve com
`FileOutputStream(file, append = true)`. Falha é contida e reportada ao logger; nunca propaga.

### `appendSync(entry): Boolean` (crash)

Caminho da falha fatal: abre o arquivo ativo em append, escreve **uma** linha e faz `flush`/`close`
em `try/finally`. Não usa fila, não rotaciona (se o arquivo estiver no limite, escreve mesmo assim
e a próxima abertura aplica a rotação), não tenta novamente. Retorna `false` se não conseguiu;
o handler segue para o delegado.

### `summary(): DiagnosticsSummary`

Lê apenas metadados e conta linhas válidas; não carrega o conteúdo na memória da UI. Arquivo
inválido é ignorado. Diretório ausente → `eventCount = 0`, `oldestTimestamp = null`,
`totalBytes = 0`.

### `readValidEntries(): Sequence<DiagnosticEntry>`

Leitura linha a linha, em ordem do arquivo mais antigo para o mais novo. Linha vazia, truncada,
JSON inválido, `schemaVersion` desconhecido ou campo fora da allowlist é ignorada. A exportação
usa esta sequência e **revalida** cada entrada.

### `prune(now)`

Remove arquivos com `lastModified < now - 14 dias` e aplica o teto de 4 arquivos/2 MB. Executado
na abertura e após cada rotação. Nunca remove o arquivo que está sendo escrito.

## Regras de falha

| Situação | Comportamento | Efeito no app |
|---|---|---|
| Diretório não existe | `mkdirs()` antes da escrita | Nenhum |
| Sem permissão/armazenamento cheio | `append` falha, contida | Nenhum; `DIAGNOSTICS_WRITE_FAILED` se possível |
| Arquivo corrompido | Linhas inválidas ignoradas; rotação seguinte cria arquivo novo | Nenhum |
| Arquivo ativo removido externamente | Recriado na próxima escrita | Nenhum |
| Relógio retrocede | Nome do arquivo pode repetir; sufixo `-1` evita sobrescrever | Nenhum |
| Duas escritas síncronas concorrentes | Trava de arquivo (`FileLock`/mutex) e append atômico por linha | Nenhum |

## Invariantes

1. O diretório nunca passa de 2 MB (exceto a linha síncrona de crash, que pode ultrapassar o
   limite do arquivo ativo em no máximo uma linha; a próxima abertura corrige).
2. O arquivo ativo nunca é removido por rotação/retenção.
3. Toda linha gravada é uma unidade JSON completa; linha truncada só pode existir por morte
   durante a escrita e é ignorada.
4. O diagnóstico não escreve fora de `filesDir/diagnostics/`.
5. O banco e as fotos não são lidos, alterados ou incluídos.

## Testes de contrato

`DiagnosticsStorageTest`: rotação em 512 KB, teto de 2 MB, retenção, arquivo ativo preservado,
linha truncada ignorada, diretório ausente recriado, falha de escrita contida, 100.000 eventos,
relógio retrocedendo, duas escritas concorrentes.
