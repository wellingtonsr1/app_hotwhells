# Data Model: Emissão Opcional de Comprovantes de Vendas e Trocas (proposta)

**Feature**: `040-comprovantes-vendas-trocas` | **Data**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Status**: **MODELO APROVADO em 2026-12-30** (decisões D-040-01…D-040-16 aprovadas em `research.md`). Nada foi migrado nem implementado. A versão atual do banco é **7**; a versão proposta é **8**, com migração apenas aditiva, sujeita à elaboração do plano e autorização de implementação.

## Princípios do modelo proposto

- Preservar integralmente as tabelas existentes de negociação, exemplar, foto, anúncio, oferta e financeiro.
- Registrar **snapshot imutável** dos dados da negociação e dos itens; para negociação nova, na conclusão; para legado, na primeira emissão confirmada.
- Guardar **1 comprovante lógico por negociação** e **N revisões imutáveis** por comprovante.
- Não guardar PDF/PNG no banco; guardar somente snapshot, opções, hash e referências de arquivos privados necessários à reemissão.
- Preferências em `app_setting` (chave `receipts.preferences`), como `ads.preferences`.
- Nenhuma coluna existente é alterada ou removida; nenhuma linha existente é reescrita pela migração.

## Tabelas novas propostas

### `negotiation_snapshot`

Um registro por negociação com conteúdo congelado.

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `negotiation_id` | TEXT PK, FK → `negotiation.id` | não | `ON DELETE RESTRICT`; 1:1 com negociação |
| `source` | TEXT | não | `NEGOTIATION_CLOSE` (criado na conclusão) ou `LEGACY_AT_EMISSION` (legado congelado na 1ª emissão) |
| `captured_at` | INTEGER | não | epoch millis da captura |
| `negotiation_type` | TEXT | não | `SALE` ou `TRADE` no momento da captura |
| `negotiation_status` | TEXT | não | `CLOSED` no momento da captura |
| `started_at` | INTEGER | não | cópia de `negotiation.started_at` |
| `closed_at` | INTEGER | não | cópia de `negotiation.closed_at` |
| `counterparty` | TEXT | sim | cópia; opcional |
| `channel` | TEXT | sim | cópia; opcional |
| `amount_cents` | INTEGER | sim | cópia exata; `NULL` se não registrado |
| `currency` | TEXT | sim | ex.: `BRL`; `NULL` se ausente |
| `notes` | TEXT | sim | cópia; opcional |
| `delivered_exemplar_id` | TEXT | sim | id de origem do exemplar negociado (informativo, sem FK para sobreviver a restauração/legado) |
| `received_exemplar_id` | TEXT | sim | id de origem do exemplar recebido na troca; `NULL` se ausente |
| `row_version` | INTEGER | não | padrão 0; reservado para controle futuro de leitura/escrita concorrente |

Regras: o snapshot é **imutável** após criação. Nenhum `UPDATE` de conteúdo. Exclusão somente em exclusão total de dados (controle de dados), nunca por operação de comprovante. `source = NEGOTIATION_CLOSE` exige que a negociação tivesse sido concluída na mesma transação; `LEGACY_AT_EMISSION` é criado na primeira emissão confirmada de negociação já concluída.

### `negotiation_snapshot_item`

Itens congelados do snapshot, em ordem, separados por papel.

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID |
| `negotiation_id` | TEXT, FK → `negotiation_snapshot.negotiation_id` | não | `ON DELETE RESTRICT` |
| `role` | TEXT | não | `DELIVERED` ou `RECEIVED` |
| `sort_order` | INTEGER | não | ordem estável no documento (0..N-1 por papel) |
| `exemplar_id` | TEXT | sim | id de origem; informativo, sem FK |
| `internal_code` | TEXT | sim | cópia do código interno no momento da captura |
| `model_name` | TEXT | sim | cópia |
| `manufacturer_name` | TEXT | sim | cópia |
| `series_name` | TEXT | sim | cópia |
| `scale` | TEXT | sim | cópia |
| `manufacturer_code` | TEXT | sim | código do fabricante; cópia |
| `color_name` | TEXT | sim | cópia |
| `variant_name` | TEXT | sim | cópia |
| `condition` | TEXT | sim | estado de conservação no momento da captura |
| `quantity` | INTEGER | não | padrão 1; no fluxo atual sempre 1; preparado para N |
| `estimated_value_cents` | INTEGER | sim | última avaliação registrada do exemplar até a data da negociação, congelada; `NULL` se não houver avaliação |
| `estimated_value_date` | TEXT (ISO date) | sim | data da última avaliação usada; `NULL` quando `estimated_value_cents` for `NULL` |
| `notes` | TEXT | sim | observações do item, se houver |
| `photo_snapshot_path` | TEXT | sim | caminho relativo a `filesDir/receipts/photos/...` da cópia congelada da foto principal (ou primeira disponível) |
| `photo_sha256` | TEXT | sim | SHA-256 da cópia congelada |
| `photo_unavailable` | INTEGER (0/1) | não | 1 quando não houve foto ou a cópia falhou; padrão 0 |

Restrições: `UNIQUE(negotiation_id, role, sort_order)`; índice por `negotiation_id`; `quantity >= 1`; `estimated_value_cents` vem da última avaliação do exemplar com data até a data da negociação (nunca de uma avaliação posterior) e é acompanhado de `estimated_value_date`; pode ser 0 somente se registrado como 0, mas valores negativos inválidos não entram. Item identificável é o item com `exemplar_id`, `internal_code` ou `model_name` não vazio; sem nenhum desses campos, a emissão é bloqueada com motivo claro. O valor único da negociação (`negotiation_snapshot.amount_cents`) é exibido separado como «Valor informado na negociação» (complemento informado, quando aplicável). O modelo suporta N itens por papel para extensão futura, mas o fluxo atual grava 1 `DELIVERED` e 0 ou 1 `RECEIVED`.

### `negotiation_receipt`

Identidade lógica única por negociação.

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID estável gerado no cliente |
| `negotiation_id` | TEXT, FK → `negotiation.id` UNIQUE | não | `ON DELETE RESTRICT`; impede segundo comprovante lógico |
| `display_code` | TEXT UNIQUE | não | `CP-` + 12 hex do UUID (ex.: `CP-7F3A9C2B1D4E`), gerado e verificado |
| `created_at` | INTEGER | não | epoch millis da primeira emissão confirmada |
| `updated_at` | INTEGER | não | atualizado só quando nova revisão é criada |
| `current_revision` | INTEGER | não | >= 1; aponta a última revisão |
| `row_version` | INTEGER | não | padrão 0; controle de concorrência/idempotência |

Índices: único `negotiation_id`, único `display_code`. Sem `DELETE` de comprovante pela UI. Sem estado `INVALIDADO` persistente nesta versão.

### `negotiation_receipt_revision`

Cada emissão confirmada (salvar/compartilhar/imprimir) gera uma revisão imutável.

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID da revisão |
| `request_id` | TEXT UNIQUE | não | identificador da tentativa de emissão gerado no cliente; reenvio da mesma solicitação devolve a mesma revisão (idempotência)
| `receipt_id` | TEXT, FK → `negotiation_receipt.id` | não | `ON DELETE RESTRICT` |
| `revision_number` | INTEGER | não | sequencial 1..N por comprovante; `UNIQUE(receipt_id, revision_number)` |
| `issued_at` | INTEGER | não | epoch millis da emissão confirmada |
| `format` | TEXT | não | `PDF`, `PNG` ou `PRINT` (impressão sempre gera PDF e persiste `PRINT`; `PRINT` nunca é salvo em preferências) |
| `snapshot_source` | TEXT | não | cópia de `negotiation_snapshot.source` para rastreabilidade |
| `include_photos` | INTEGER (0/1) | não | opção da revisão |
| `include_values` | INTEGER (0/1) | não | opção da revisão |
| `include_participants` | INTEGER (0/1) | não | opção da revisão |
| `include_notes` | INTEGER (0/1) | não | opção da revisão |
| `include_manufacturer_code` | INTEGER (0/1) | não | opção da revisão |
| `include_series` | INTEGER (0/1) | não | opção da revisão |
| `include_scale` | INTEGER (0/1) | não | opção da revisão |
| `include_color` | INTEGER (0/1) | não | opção da revisão |
| `include_variant` | INTEGER (0/1) | não | opção da revisão |
| `include_condition` | INTEGER (0/1) | não | opção da revisão |
| `include_app_branding` | INTEGER (0/1) | não | opção da revisão |
| `display_name` | TEXT | sim | identidade usada na revisão; opcional |
| `collection_name` | TEXT | sim | opcional |
| `alias` | TEXT | sim | nome comercial/apelido; opcional |
| `logo_snapshot_path` | TEXT | sim | cópia congelada do logotipo em `filesDir/receipts/branding/...` |
| `logo_sha256` | TEXT | sim | checksum do logotipo congelado |
| `content_hash` | TEXT | não | SHA-256 canônico de snapshot+itens+opções+identidade+logotipo da revisão (rastreabilidade/render determinístico) |

Regras: revisão é imutável; nova emissão cria nova linha com `revision_number + 1` na mesma transação que atualiza `negotiation_receipt.current_revision`/`updated_at` e incrementa `row_version`; conflito de versão exige releitura/retry e nunca duplica. `content_hash` não substitui teste de conteúdo; serve para integridade e diagnóstico. Para participantes, a revisão usa `display_name` (identidade do colecionador) e `negotiation_snapshot.counterparty` (contraparte): na venda, vendedor = colecionador e comprador = contraparte; na troca, ambos = participantes; lado sem nome é omitido.

## Relacionamentos conceituais

```text
negotiation (existente, 1)
  ├── 0..1 negotiation_snapshot (1:1, imutável)
  │      └── 0..N negotiation_snapshot_item (DELIVERED/RECEIVED, N por papel)
  └── 0..1 negotiation_receipt (1:1 lógico, único por negotiation_id)
         └── 1..N negotiation_receipt_revision (sequencial, imutável)

app_setting (existente)
  └── chave "receipts.preferences" (JSON de preferências padrão + logo base64 validado)

filesDir/receipts/photos/<negotiation_id>/...   (cópias congeladas do snapshot)
filesDir/receipts/branding/<revision_id>.<ext>  (cópia congelada do logotipo da revisão)
cacheDir/receipts/...                           (PDF/PNG temporários; nunca backup)
```

## Preferências em `app_setting`

Chave `receipts.preferences`, valor JSON versionado (`version: 1`):

| Campo | Tipo | Regra |
|---|---|---|
| `preferredFormat` | string | `PDF` ou `PNG`; padrão `PDF` |
| `displayName` | string? | opcional; limite proposto 120 caracteres |
| `collectionName` | string? | opcional; limite proposto 120 caracteres |
| `alias` | string? | opcional; limite proposto 80 caracteres |
| `logoBase64` | string? | opcional; imagem validada (PNG/JPEG/WebP), tamanho máximo proposto 256 KB após compressão; decodificada e congelada em cada revisão |
| `includePhotos` | boolean | padrão `true` |
| `includeValues` | boolean | padrão `true` |
| `includeParticipants` | boolean | padrão `false` (privacidade por padrão; ajustável com um toque) |
| `includeNotes` | boolean | padrão `true` |
| `includeManufacturerCode` | boolean | padrão `true` |
| `includeSeries` | boolean | padrão `true` |
| `includeScale` | boolean | padrão `true` |
| `includeColor` | boolean | padrão `true` |
| `includeVariant` | boolean | padrão `true` |
| `includeCondition` | boolean | padrão `true` |
| `includeAppBranding` | boolean | padrão `true` |

As opções técnicas (código do fabricante, série, escala, cor, variante, condição) ficam agrupadas em «Detalhes do exemplar» (R-040-10). Alteração de padrões só grava em `app_setting` quando o usuário salvar em **Ajustes → Comprovantes**; ajustes na pré-visualização valem só para a revisão em curso.

## Migração proposta 7 → 8

- `AppDatabase.VERSION = 8`; `MIGRATION_7_8` aditiva.
- Criar `negotiation_snapshot`, `negotiation_snapshot_item`, `negotiation_receipt`, `negotiation_receipt_revision` e índices/unicidades.
- Não alterar tabelas existentes; não fazer backfill de snapshots de negociações antigas (legado é capturado na primeira emissão confirmada, conforme D-040-05).
- Exportar schema `8.json`; preservar `7.json`.
- Testes obrigatórios: migração 7→8 preserva contagens/valores; abertura de banco novo cria schema 8; restauração de backup v7 atualiza para v8 sem perda; a ida e volta é verificada por restauração de backup/versão anterior (8→7 não se aplica como downgrade direto do Room); nenhum dado real alterado nesta etapa.

SQL conceitual (não executar):

```sql
CREATE TABLE IF NOT EXISTS negotiation_snapshot (...);
CREATE TABLE IF NOT EXISTS negotiation_snapshot_item (...);
CREATE UNIQUE INDEX IF NOT EXISTS index_snapshot_item_role_order
  ON negotiation_snapshot_item (negotiation_id, role, sort_order);
CREATE TABLE IF NOT EXISTS negotiation_receipt (...);
CREATE UNIQUE INDEX IF NOT EXISTS index_receipt_negotiation
  ON negotiation_receipt (negotiation_id);
CREATE UNIQUE INDEX IF NOT EXISTS index_receipt_display_code
  ON negotiation_receipt (display_code);
CREATE TABLE IF NOT EXISTS negotiation_receipt_revision (...);
CREATE UNIQUE INDEX IF NOT EXISTS index_revision_receipt_number
  ON negotiation_receipt_revision (receipt_id, revision_number);
CREATE UNIQUE INDEX IF NOT EXISTS index_revision_request_id
  ON negotiation_receipt_revision (request_id);
```

## Operações transacionais propostas

1. **Conclusão de venda/troca** (nova negociação): na mesma transação já existente de `closeSale`/`closeTrade`, após atualizar negociação/exemplar/eventos/anúncios, gravar `negotiation_snapshot` (`source = NEGOTIATION_CLOSE`) e `negotiation_snapshot_item` (`DELIVERED`/`RECEIVED`). A cópia da foto é feita em arquivo temporário privado e promovida com `rename` atômico; falha de cópia **não** desfaz a negociação: marca `photo_unavailable = 1` e limpa temporário. Se a transação do banco falhar, o arquivo promovido é removido (D-040-04/D-040-01).
2. **Primeira emissão confirmada**: em transação única, se não houver snapshot (legado), criar snapshot `LEGACY_AT_EMISSION` + itens a partir dos dados atuais (marcando `photo_unavailable` se foto faltar); criar `negotiation_receipt` (UUID/código), revisão 1 e arquivos congelados de logotipo/foto quando existirem; atualizar `current_revision`. Se já existir comprovante (corrida), não duplicar: retornar o existente ou criar revisão conforme solicitação idempotente.
3. **Reemissão confirmada**: em transação única, bloquear se não houver comprovante (ou criar conforme operação), calcular `revision_number = current_revision + 1`, inserir revisão com opções/identidade/logotipo congelados, atualizar `current_revision`/`updated_at`/`row_version` com verificação otimista; conflito = retry sem duplicar.
4. **Pré-visualização**: somente leitura; não cria snapshot/comprovante/revisão. Para legado, a pré-visualização mostra os dados atuais e o aviso de limitação; a captura ocorre na confirmação.
5. **Geração de arquivo**: lê snapshot+revisão, renderiza em IO, grava temporário em `cacheDir/receipts/`, entrega via SAF/MediaStore/FileProvider/PrintManager e limpa temporário. Falha não toca banco.

## Backup e restauração

- O banco (`data/diecast.db`) já leva as tabelas novas automaticamente; nenhuma exportação destrutiva.
- `FileBackupService` deve incluir no ZIP as cópias privadas referenciadas por `negotiation_snapshot_item.photo_snapshot_path` e `negotiation_receipt_revision.logo_snapshot_path`, com caminho relativo a `filesDir`, validação de caminho e checksum.
- Backup antigo (schema ≤ 7) restaura e migra para 8; ausência de comprovantes é normal; não cria snapshots retroativos.
- Restauração valida manifest e banco; comprovante com negociação inexistente é tratado como vínculo inválido: não reemitir, informar indisponibilidade; não inventar vínculo nem apagar dados válidos.
- Não entram no backup: PDF/PNG exportados pelo usuário (SAF/galeria) e `cacheDir/receipts/`.
- Contagens do manifest podem incluir `receipts`/`receipt_revisions` para diagnóstico; restauração de manifest antigo sem essas chaves continua válida.
- Identificadores são UUID/código únicos; restauração não recria nem duplica negociações/comprovantes.

## Testes de dados/migração propostos

- Unicidade `negotiation_receipt.negotiation_id`, `display_code` e `(receipt_id, revision_number)`.
- Imutabilidade: nenhum caminho de atualização de snapshot/itens/revisão; tentativa de segundo insert do mesmo snapshot falha.
- Transação: falha injetada em snapshot desfaz conclusão (ou política aprovada); falha em revisão não deixa comprovante com `current_revision` divergente.
- Concorrência/idempotência: duas primeiras emissões simultâneas → um comprovante/revisão conforme chave de solicitação; duas reemissões simultâneas → números distintos sem sobrescrita; `row_version` detecta conflito.
- Legado: snapshot `LEGACY_AT_EMISSION` criado só na 1ª emissão e reutilizado depois; sem snapshot para negociações nunca emitidas.
- Migração 7→8 e backup/restauração descritos acima; restauração com vínculo inválido.
- Integridade referencial: `negotiation` com snapshot/comprovante não pode ser apagada por cascade invisível (`RESTRICT`).
- `request_id` único: duas chamadas com o mesmo `request_id` devolvem a mesma revisão; chamadas com `request_id` diferentes são emissões distintas e recebem números sequenciais.
- `DatabaseSchema.TABLES`, `MERGE_ORDER` e `PRIMARY_KEYS` (e `EXPORT_TABLES`, derivado de `TABLES`) devem incluir as quatro tabelas novas; `negotiation_snapshot` usa `negotiation_id` como chave primária e as demais usam `id`.
- Exclusão total de dados (`DataControlRepositoryImpl`) limpa as tabelas novas via `clearAllTables` e remove os arquivos privados de `filesDir/receipts/` e `cacheDir/receipts/`.

## Extensão 040-A — vínculo do histórico de encerramento (proposta)

- `AdvertisementClosureEntity` / `AdvertisementClosure` já possuem `negotiation_id` / `negotiationId` (opcional, índice, FK para `negotiation.id` com `ON DELETE SET NULL`).
- Nenhuma coluna, tabela, migração ou schema novo é necessário. O vínculo existente é a única fonte para a ação de comprovante no histórico de encerramento.
- A ação consulta a negociação vinculada e o resumo de comprovante já existente; não grava no encerramento, anúncio, exemplar ou acervo. A gravação continua restrita ao registro de comprovante/revisão e preferências na primeira emissão confirmada.
- Encerramentos antigos sem `negotiation_id` (ou com `NULL` após exclusão da negociação) não mostram ação de comprovante.
