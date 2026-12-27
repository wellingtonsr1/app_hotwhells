# Data Model: Gerador de anúncios visuais

## Banco de dados

Migração **5 → 6** aditiva (`AppDatabase.VERSION = 6`, `MIGRATION_5_6`). Três tabelas novas, nenhuma coluna existente alterada.

### `advertisement`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID gerado no cliente (VI.11) |
| `kind` | TEXT | não | `INDIVIDUAL` ou `BATCH` |
| `status` | TEXT | não | `AVAILABLE`, `RESERVED`, `CLOSED`, `WITHDRAWN` (padrão `AVAILABLE`) |
| `template` | TEXT | não | `SPORT`, `PREMIUM`, `PROMO` (individual) ou `BATCH` (lote) |
| `format` | TEXT | não | `VERTICAL` ou `SQUARE` (padrão `VERTICAL`) |
| `promo_text` | TEXT | sim | até 80 caracteres |
| `price_mode` | TEXT | não | `FIXED` ou `NEGOTIABLE`, condição única do anúncio inteiro (individual ou lote) |
| `batch_price_cents` | INTEGER | sim | preço do conjunto (lote); `NULL` se não informado |
| `payment_condition` | TEXT | sim | `ON_RESERVATION`, `ON_PICKUP`, `OTHER` |
| `payment_condition_text` | TEXT | sim | obrigatório quando `OTHER`, até 60 caracteres |
| `pickup_phrase` | TEXT | sim | `HANDS_ON`, `AGREED_LOCATION`, `INFORMED_CITY` |
| `pickup_city` | TEXT | sim | obrigatória se retirada exibida |
| `pickup_state` | TEXT | sim | UF, 2 letras |
| `pickup_neighborhood` | TEXT | sim | até 60 caracteres |
| `pickup_reference` | TEXT | sim | ponto de encontro/referência; até 60 caracteres |
| `payment_other_text` | TEXT | sim | descrição de «Outra forma»; até 40 caracteres |
| `contact_text` | TEXT | sim | até 80 caracteres; só vai à arte se `contact_enabled = 1` |
| `contact_enabled` | INTEGER | não | 0/1 (padrão 0) |
| `created_at` | INTEGER | não | epoch millis |
| `updated_at` | INTEGER | não | epoch millis |
| `row_version` | INTEGER | não | detecta escrita concorrente (Art. I.12); padrão 0 |

Índices: `status`, `created_at`.

### `advertisement_item`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT PK | não | UUID |
| `ad_id` | TEXT FK → `advertisement.id` | não | `ON DELETE CASCADE` |
| `exemplar_id` | TEXT FK → `exemplar.id` | não | `ON DELETE RESTRICT` (FR-043) |
| `photo_id` | TEXT FK → `photo.id` | sim | `ON DELETE SET NULL`; foto escolhida do exemplar |
| `unit_price_cents` | INTEGER | sim | preço por unidade; individual exige; lote opcional |
| `quantity` | INTEGER | não | 1..99, padrão 1 |
| `sort_order` | INTEGER | não | ordem de exibição; define as 6 fotos exibidas no lote |

Índices: único (`ad_id`, `exemplar_id`), índice `exemplar_id`, índice `photo_id`.

### `advertisement_payment`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `ad_id` | TEXT FK → `advertisement.id` | não | `ON DELETE CASCADE` |
| `method` | TEXT | não | `PIX`, `CASH`, `CREDIT_CARD`, `DEBIT_CARD`, `BANK_TRANSFER`, `OTHER` |

PK composta (`ad_id`, `method`).

### Regras de integridade

- `advertisement` sem itens não existe: criação grava anúncio + itens + pagamentos numa única transação (`@Transaction`).
- Individual: exatamente 1 item; lote: 2 ou mais itens.
- Pelo menos uma forma de pagamento por anúncio (validado no domínio antes de gravar).
- `exemplar` com `advertisement_item` não pode ser apagado (`RESTRICT`); a exclusão existente continua bloqueada por outros vínculos e passa a exibir a explicação de anúncio.
- Vender/trocar/arquivar exemplar (fluxo existente) não apaga anúncio; `photo` apagada zera `photo_id`.

### Preferências comerciais (sem tabela nova)

Em `app_setting`, chave `ads.preferences`, valor JSON versionado:

```json
{
  "version": 1,
  "paymentMethods": ["PIX", "CASH"],
  "paymentMethodOther": null,
  "paymentCondition": "ON_PICKUP",
  "paymentConditionText": null,
  "pickupCity": "São Paulo",
  "pickupState": "SP",
  "pickupNeighborhood": "Mooca",
  "promoText": "Consulte disponibilidade!",
  "contact": null
}
```

Chave ausente = sem preferências. Limpar = apagar a chave.

### Backup / integridade / exportação

- `DatabaseSchema.TABLES`, `EXPORT_TABLES` e `MERGE_ORDER` incluem `advertisement`, `advertisement_item`, `advertisement_payment` (`ad` antes dos filhos; `advertisement_item` depois de `exemplar` e `photo`).
- `DatabaseSchema.PRIMARY_KEYS`: `advertisement_payment` → `[ad_id, method]`.
- `BackupService.ReportEntity.canonical`: rótulos pt-BR (`advertisements` "Anúncios", `advertisementItems` "Itens de anúncio", `advertisementPayments` "Pagamentos de anúncio").
- `DirectoryBackupService`/`FileBackupService` incluem as tabelas automaticamente via `DatabaseSchema`; validar restauração e mesclar (itens dependem de `exemplar` e `photo`).

## Entidades de domínio (não persistidas)

### `AdvertisementContent` (montado para renderizar)

Campos: `kind`, `template`, `format`, `appName = "Diecast Collector"`, `promoText?`, `priceMode`, `items: List<AdItemContent>`, `batchPrice?`, `paymentMethods: List<PaymentMethod>` (+ `otherText?`), `paymentCondition?` (+ texto), `pickup?` (`phrase`, `city`, `state`, `neighborhood?`, `reference?`), `contact?`, `generatedAt`.

`AdItemContent`: `exemplarId`, `modelName`, `manufacturerName`, `scale`, `photoBytes?`, `unitPrice?`, `quantity`.

### Enums de domínio

| Enum | Valores |
|---|---|
| `AdvertisementKind` | `INDIVIDUAL`, `BATCH` |
| `AdvertisementStatus` | `AVAILABLE`, `RESERVED`, `CLOSED`, `WITHDRAWN` |
| `AdsTemplate` | `SPORT`, `PREMIUM`, `PROMO`, `BATCH` |
| `AdsFormat` | `VERTICAL` (1080 × 1920), `SQUARE` (1080 × 1080) |
| `AdPriceMode` | `FIXED`, `NEGOTIABLE` |
| `AdPaymentMethod` | `PIX`, `CASH`, `CREDIT_CARD`, `DEBIT_CARD`, `BANK_TRANSFER`, `OTHER` |
| `AdPaymentCondition` | `ON_RESERVATION`, `ON_PICKUP`, `OTHER` |
| `AdPickupPhrase` | `HANDS_ON`, `AGREED_LOCATION`, `INFORMED_CITY` |

### Invariantes validados no domínio

- Preço individual: `> 0` e `≤ 100_000_000` centavos (R$ 1.000.000,00).
- Lote: `items.size ≥ 2`; ≥ 1 preço entre unitários e do conjunto; `quantity ∈ 1..99`.
- `promoText.length ≤ 80`; `contact.length ≤ 80` se ligado; `paymentOtherText.length ≤ 40` se `OTHER`; `paymentConditionText.length ≤ 60` se `OTHER`; textos de retirada ≤ 60.
- Nenhum campo `series`, `internalCode`, `acquisition`, `valuation`, `notes` ou endereço completo existe no modelo de anúncio.
- Formatação monetária em pt-BR na renderização (`R$ 1.234,56`), nunca em ponto flutuante (valores em centavos, Art. I.11).

## Dicionário de telas e fluxo (resumo)

- **Detalhe do exemplar** → **Gerar anúncio** (`adExemplarId`) → `ads/edit` (individual) com oferta conferida.
- **Catálogo** → **Meus anúncios** → `ads` → **Novo anúncio individual** ou **Novo anúncio de lote**.
- **Duplicados** → ação de anúncio (individual ou lote com disponíveis).
- **ads/edit** salva anúncio (`advertisement`) e gera imagem sob demanda; não altera acervo.
