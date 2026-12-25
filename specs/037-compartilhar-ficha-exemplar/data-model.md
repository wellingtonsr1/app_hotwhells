# Data Model: Compartilhar a ficha do exemplar

## Banco de dados

Nenhuma tabela, coluna ou migração nova. A versão do banco não muda. A funcionalidade só lê as tabelas existentes `exemplar`, `variant`, `car_model`, `manufacturer`, `series`, `color`, `photo`, `location`, `acquisition`, `valuation` e `negotiation` (para a situação em negociação).

## Entidades de leitura

### ExemplarFicha (domínio)

Instantâneo montado para o compartilhamento. Não é persistido.

| Campo | Tipo | Origem | Regra |
|---|---|---|---|
| `exemplarId` | `String` | `exemplar.id` | Chave usada no QR |
| `internalCode` | `String` | `exemplar.internal_code` | Sempre incluído |
| `status` | `ExemplarStatus` | `exemplar.status` | Situação aparece quando diferente de `OWNED` |
| `condition` | `Condition` | `exemplar.condition` | Sempre incluído |
| `packagingCondition` | `PackagingCondition?` | `exemplar.packaging_condition` | Incluído quando houver |
| `notes` | `String?` | `exemplar.notes` | Opcional; só entra quando ligado |
| `manufacturerName` | `String` | `manufacturer.name` | Sempre incluído |
| `modelName` | `String` | `car_model.name` | Sempre incluído |
| `variantName` | `String?` | `color.name` | Parte da variante; omitido quando não houver |
| `releaseYear` | `Int?` | `variant.release_year` | Incluído quando houver |
| `seriesName` | `String?` | `series.name` | Incluído quando houver |
| `seriesNumber` | `String?` | `variant.series_number` | Incluído quando houver |
| `collectionNumber` | `String?` | `variant.collection_number` | Incluído quando houver |
| `locationPath` | `String?` | caminho da localização atual | Opcional; só entra quando ligado e quando houver local |
| `acquisitionDate` | `IsoDate?` | `acquisition.date` | Opcional; só entra quando ligado |
| `purchaseTotal` | `MoneyCents?` | total da aquisição (preço + frete − desconto) | Opcional (financeiro); só entra quando ligado |
| `estimatedValue` | `MoneyCents?` | última `valuation.value` | Opcional (financeiro); só entra quando ligado |
| `estimatedDate` | `IsoDate?` | última `valuation.date` | Junto do valor estimado |
| `estimatedSource` | `String?` | última `valuation.source` | Junto do valor estimado, quando houver |
| `photos` | `List<FichaPhoto>` | `photo` do exemplar | Ordem da galeria (principal primeiro); lista vazia quando não há foto |
| `negotiationOpen` | `Boolean` | negociação aberta do exemplar | Situação «em negociação» quando verdadeiro |

`FichaPhoto`: `photoId`, `angle` (`PhotoAngle`), `path` (relativo a `filesDir`), `isPrimary`, `width`, `height`.

Valores monetários seguem a regra existente: em centavos, formatados em pt-BR (`R$ 1.234,56`) na hora de desenhar; ausência de valor não vira zero — o campo não é oferecido nem desenhado.

### FichaFormat (domínio)

| Valor | Formato do arquivo | Conteúdo |
|---|---|---|
| `PDF` (padrão) | `application/pdf` | Todas as fotos, paginado em A4 |
| `IMAGE` | `image/png` | Página única com a foto principal |

### FichaField (domínio) — campos opcionais

| Valor | Rótulo na folha | Padrão |
|---|---|---|
| `LOCATION` | Localização | desligado |
| `NOTES` | Notas | desligado |
| `ACQUISITION_DATE` | Data de aquisição | desligado |
| `PURCHASE_PRICE` | Valor de compra | desligado |
| `ESTIMATED_VALUE` | Valor estimado | desligado |

Campos fixos (nunca desligáveis): identificação (fabricante, modelo, variante, ano, série, número na série, número na coleção, código interno), condição, condição da embalagem, situação (quando diferente de possuído), fotos e QR de identificação.

### FichaOptions (domínio)

| Campo | Tipo | Regra |
|---|---|---|
| `format` | `FichaFormat` | `PDF` em toda abertura |
| `enabledFields` | `Set<FichaField>` | `emptySet()` em toda abertura |

Opções só existem em memória; fechar a folha descarta as escolhas.

### FichaContent (domínio)

Recorte fechado que vai para os escritores. Campos fixos + apenas os blocos opcionais ligados e com dado disponível. `photos = List<FichaPhoto>` (com `angle`, `path`, `isPrimary`, `width`, `height`); `qrPayload = "DCC1:EX:<uuid>"`; `generatedAt: Instant`; `appName = "Diecast Collector"`.

Regras:
- Campo desligado não gera bloco, não entra no nome do arquivo e não entra em metadado.
- `estimatedValue` sempre acompanhado de identificação de estimativa e, quando houver, data e fonte (Art. IV.8).
- Sem fotos: `photos` vazia; a folha avisa antes de gerar.
- Sem dado opcional: o campo não aparece na folha nem em `FichaContent`, mesmo se ligado.

### FichaFile (domínio/app)

| Campo | Tipo | Regra |
|---|---|---|
| `file` | `File` | `cacheDir/fichas/ficha-<codigo-sanitizado>.<pdf\|png>` |
| `mimeType` | `String` | `application/pdf` ou `image/png` |
| `displayName` | `String` | `ficha-<codigo>.pdf` ou `.png`; sem valor, local ou nome de pessoa |

O arquivo não aparece na galeria. A pasta `fichas` é limpa antes de cada geração e ao fechar/cancelar a folha.

## Estado da folha (não persistido)

| Campo | Tipo | Regra |
|---|---|---|
| `open` | `Boolean` | `false` até o toque em «Compartilhar» |
| `loading` | `Boolean` | `true` enquanto a ficha é lida |
| `ficha` | `ExemplarFicha?` | `null` quando não encontrado |
| `options` | `FichaOptions` | Padrão seguro a cada abertura |
| `availableFields` | `Set<FichaField>` | Só os opcionais com dado presente |
| `generating` | `Boolean` | `true` entre o toque em «Gerar» e o fim/erro |
| `error` | `UiMessage?` | Falha de leitura ou de geração; permite tentar de novo |
| `shareEvent` | `FichaShareEvent?` | Um arquivo gerado por vez; consumido uma vez |

## Transições

- `open()`: lê a ficha atual, redefine `options` para o padrão seguro, zera erro e evento.
- `close()` / `onDismiss()`: descarta estado e limpa a pasta `fichas`; se gerando, o resultado é descartado sem abrir o seletor.
- `toggleField(field)`: alterna só se `field` estiver em `availableFields`.
- `selectFormat(format)`: troca PDF/Imagem.
- `generate()`: ignora se `generating`, `loading` ou `ficha == null`; cria `FichaContent`, chama o escritor do formato em `Dispatchers.IO`, grava em `cacheDir/fichas`, emite `shareEvent`; em falha define `error` e não emite evento.
- `onShareHandled()`: limpa o evento para não compartilhar duas vezes.
- `retry()`: limpa erro e repete a leitura ou a geração, conforme a falha.

## Invariantes

- Nenhuma operação de escrita no acervo existe nesta feature.
- Com `options` recém-abertas, `enabledFields` é vazio e `format == PDF`.
- O conteúdo desenhado é sempre subconjunto de `FichaContent`; nenhum escritor consulta o banco.
- `FichaContent.photos` nunca contém caminho vazio; foto ausente no disco é omitida com registro, sem travar o restante.
- O QR é sempre `DCC1:EX:<exemplarId>` em minúsculas, o mesmo das etiquetas.
