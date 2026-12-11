# Data Model — Identificação e classificação de raridades

**Feature**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Plano**: [plan.md](./plan.md)

Schema atual: **v4**. Alvo: **v5**. Todas as mudanças são aditivas; nenhuma coluna existente é alterada, renomeada ou reinterpretada. `Variant.fingerprint` não participa deste modelo.

## 1. Visão geral

```text
manufacturer ──< rarity_type_manufacturer >── rarity_type
                                                   │
variant ──────────────< rarity_classification >────┘
                              │  │
                              │  └──< rarity_source
                              │
                              └──< rarity_classification_photo >── photo
exemplar ─────────────< rarity_classification (exemplar_id opcional)
```

- **Tipo** (`rarity_type`): catálogo de referência, local e evolutível.
- **Classificação** (`rarity_classification`): vínculo entre tipo e alvo (variante; exemplar quando o tipo exigir).
- **Fonte** (`rarity_source`): origem que sustenta a classificação.
- **Evidência** (`rarity_classification_photo`): referência a foto já existente do exemplar.
- **Aplicabilidade** (`rarity_type_manufacturer`): fabricantes aos quais o tipo se aplica, quando declarado.

## 2. Enums persistidos (TEXT)

| Enum | Valores | Regra |
|---|---|---|
| `RarityFamily` | `TREASURE_HUNT`, `CHASE_SPECIAL`, `VARIANT`, `OTHER` | Agrupamento de exibição/filtro; não altera regra |
| `RarityTargetScope` | `VARIANT`, `EXEMPLAR` | Define onde o tipo pode ser associado |
| `RarityStatus` | `CONFIRMED`, `REPORTED`, `PENDING`, `DISPUTED` | Ordem de força: `CONFIRMED > DISPUTED > REPORTED > PENDING` |
| `RaritySourceCategory` | `MANUFACTURER_OFFICIAL`, `DISTRIBUTOR`, `SPECIALIST_PUBLICATION`, `COLLECTOR`, `USER`, `OTHER` | Apenas as três primeiras são **elegíveis** para `CONFIRMED` |

Valores são persistidos como texto estável; nomes exibidos ficam em `strings.xml`/domínio, nunca no banco. Leitura de valor desconhecido (backup futuro) cai em `OTHER`/`PENDING` com aviso, sem crash.

## 3. Tabelas

### 3.1 `rarity_type`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT | não | PK; seed com ID estável (`rarity-th`), usuário com UUID |
| `code` | TEXT | não | Código estável único (ex.: `TH`, `STH`, `ERROR_CAR`); usado na importação |
| `name` | TEXT | não | 1–80 caracteres, único sem diferenciar caixa/acento na aplicação |
| `family` | TEXT | não | `RarityFamily` |
| `target_scope` | TEXT | não | `VARIANT` (padrão) ou `EXEMPLAR` |
| `description` | TEXT | sim | Texto curto de exibição |
| `identifying_features` | TEXT | sim | Como reconhecer (sem prometer automação) |
| `is_system` | INTEGER | não | 1 para seed; 0 para tipo criado pelo usuário |
| `is_active` | INTEGER | não | 1 padrão; desativar não apaga classificações |
| `sort_order` | INTEGER | não | Ordem dentro da família |
| `archived_at` | INTEGER | sim | Remoção lógica de tipo de usuário sem uso |
| `created_at` | INTEGER | não | Epoch millis |
| `updated_at` | INTEGER | não | Epoch millis |

Índices: `UNIQUE(code)`, `UNIQUE(name COLLATE NOCASE)` não é expressável em `@Index`; a unicidade de nome é garantida no caso de uso. `INDEX(family, sort_order)`.

**Regras**:
- Tipo de sistema não pode ser excluído; pode ser desativado e renomeado (nome exibido).
- Tipo de usuário com classificações vinculadas só pode ser desativado; exclusão física exige zero vínculos (inclusive históricos ativos).
- Desativar não altera classificações existentes; apenas remove o tipo do seletor de novas associações.

### 3.2 `rarity_type_manufacturer`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `rarity_type_id` | TEXT | não | FK → `rarity_type.id` (`RESTRICT`), parte da PK |
| `manufacturer_id` | TEXT | não | FK → `manufacturer.id` (`RESTRICT`), parte da PK |

PK composta. Sem linha = tipo aplicável a qualquer fabricante. A ausência de restrição é o padrão para não bloquear fabricantes (IP.2).

### 3.3 `rarity_classification`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT | não | PK (UUID) |
| `rarity_type_id` | TEXT | não | FK → `rarity_type.id` (`RESTRICT`) |
| `variant_id` | TEXT | não | FK → `variant.id` (`RESTRICT`); sempre preenchido |
| `exemplar_id` | TEXT | sim | FK → `exemplar.id` (`RESTRICT`); obrigatório se o tipo for `EXEMPLAR`; proibido se `VARIANT` |
| `status` | TEXT | não | `RarityStatus`; padrão `REPORTED` |
| `edition_name` | TEXT | sim | Ex.: "Holiday Edition 2024" |
| `series_id` | TEXT | sim | FK → `series.id` (`RESTRICT`); série relacionada à classificação |
| `year` | INTEGER | sim | 1900–2100 (validação existente de ano) |
| `manufacturer_id` | TEXT | sim | FK → `manufacturer.id` (`RESTRICT`); fabricante relacionado |
| `edition_code` | TEXT | sim | ≤ 60 caracteres |
| `production_quantity` | INTEGER | sim | > 0; ausente = desconhecido (nunca 0) |
| `region` | TEXT | sim | Região/país de distribuição |
| `event_name` | TEXT | sim | Evento relacionado |
| `store_name` | TEXT | sim | Loja/distribuidor relacionado |
| `special_features` | TEXT | sim | Descrição das características especiais |
| `notes` | TEXT | sim | Observações do colecionador |
| `created_at` | INTEGER | não | Epoch millis |
| `updated_at` | INTEGER | não | Epoch millis |

Índices:
- `INDEX(variant_id)`, `INDEX(exemplar_id)`, `INDEX(rarity_type_id)`, `INDEX(status)`, `INDEX(series_id)`, `INDEX(manufacturer_id)`.
- Índices únicos parciais no `CALLBACK` (R-01):
  - `index_rarity_variant_type` em `(variant_id, rarity_type_id) WHERE exemplar_id IS NULL`.
  - `index_rarity_exemplar_type` em `(exemplar_id, rarity_type_id) WHERE exemplar_id IS NOT NULL`.

**Invariantes**:
- I-R1: `exemplar_id` só é aceito se o exemplar pertence a `variant_id` (validado no caso de uso; teste de integridade).
- I-R2: `exemplar_id` é obrigatório para tipo `EXEMPLAR` e proibido para tipo `VARIANT`.
- I-R3: no máximo uma classificação ativa do mesmo tipo para o mesmo alvo (índices parciais).
- I-R4: `status = CONFIRMED` exige ≥ 1 fonte com categoria elegível (validado no caso de uso e na importação).
- I-R5: `production_quantity`, quando presente, é > 0.
- I-R6: nenhuma coluna financeira existe nesta tabela nem é derivada dela.

### 3.4 `rarity_source`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `id` | TEXT | não | PK (UUID) |
| `classification_id` | TEXT | não | FK → `rarity_classification.id` (`CASCADE`) |
| `category` | TEXT | não | `RaritySourceCategory` |
| `title` | TEXT | não | 1–160 caracteres; ex.: "Catálogo 2024 do fabricante" |
| `reference` | TEXT | sim | URL ou referência textual; não é baixada |
| `consulted_at` | INTEGER | sim | Data da consulta |
| `notes` | TEXT | sim | Observação |
| `created_at` | INTEGER | não | Epoch millis |

Índice: `INDEX(classification_id)`. Excluir a classificação remove as fontes (CASCADE); o histórico da classificação permanece em `history_entry`.

### 3.5 `rarity_classification_photo`

| Coluna | Tipo | Nulo | Regra |
|---|---|---|---|
| `classification_id` | TEXT | não | FK → `rarity_classification.id` (`CASCADE`), parte da PK |
| `photo_id` | TEXT | não | FK → `photo.id` (`CASCADE`), parte da PK |
| `caption` | TEXT | sim | Legenda opcional ("frente", "verso", "embalagem") |
| `sort_order` | INTEGER | não | 0 padrão |

PK composta; `INDEX(photo_id)`. A foto continua pertencendo ao exemplar; excluir a foto remove apenas o vínculo. Nenhum arquivo é copiado.

## 4. Seed de tipos predefinidos

Instalado por `RaritySeed.install` (`INSERT OR IGNORE`, IDs estáveis). Nomes em pt-BR; códigos/siglas preservados.

| ID | code | Nome | Família | Escopo |
|---|---|---|---|---|
| `rarity-th` | `TH` | Treasure Hunt (TH) | TREASURE_HUNT | VARIANT |
| `rarity-sth` | `STH` | Super Treasure Hunt (STH) | TREASURE_HUNT | VARIANT |
| `rarity-chase` | `CHASE` | Chase | CHASE_SPECIAL | VARIANT |
| `rarity-limited` | `LIMITED` | Edição limitada | CHASE_SPECIAL | VARIANT |
| `rarity-event` | `EVENT` | Exclusividade de evento | CHASE_SPECIAL | VARIANT |
| `rarity-store` | `STORE` | Exclusividade de loja ou distribuidor | CHASE_SPECIAL | VARIANT |
| `rarity-special` | `SPECIAL` | Edição especial | CHASE_SPECIAL | VARIANT |
| `rarity-var-color` | `VAR_COLOR` | Variante de cor | VARIANT | VARIANT |
| `rarity-var-paint` | `VAR_PAINT` | Variante de pintura | VARIANT | VARIANT |
| `rarity-var-finish` | `VAR_FINISH` | Variante de acabamento | VARIANT | VARIANT |
| `rarity-var-wheels` | `VAR_WHEELS` | Variante de rodas | VARIANT | VARIANT |
| `rarity-var-components` | `VAR_COMPONENTS` | Variante de componentes | VARIANT | VARIANT |
| `rarity-var-packaging` | `VAR_PACKAGING` | Variante de embalagem | VARIANT | VARIANT |
| `rarity-error-car` | `ERROR_CAR` | Error Car | OTHER | EXEMPLAR |
| `rarity-pre-production` | `PRE_PRODUCTION` | Pré-produção/protótipo | OTHER | VARIANT |
| `rarity-promotional` | `PROMOTIONAL` | Modelo promocional | OTHER | VARIANT |
| `rarity-other` | `OTHER` | Outra classificação | OTHER | VARIANT |

`sort_order`: TH=10, STH=20, CHASE=30, LIMITED=40, EVENT=50, STORE=60, SPECIAL=70, variantes 80–130, Error Car 140, pré-produção 150, promocional 160, outra 170.

### 4.1 Descrições e características de identificação (FR-3099)

Textos do seed para `description` e `identifying_features`. São orientação ao colecionador, não critério de classificação automática.

| code | `description` | `identifying_features` |
|---|---|---|
| `TH` | Versão especial inserida na linha regular, com decoração e acabamento diferenciados. | Marcador/logo TH na embalagem ou na base, decoração temática e rodas da linha regular. |
| `STH` | Treasure Hunt de produção mais rara, com pintura e rodas superiores à versão regular. | Pintura metálica/espectral, rodas especiais, marcação STH e diferenças em relação à variante comum. |
| `CHASE` | Unidade rara e não anunciada dentro de uma série, com variação sutil em relação ao item regular. | Diferença de cor, acabamento, rodas ou decoração não presente no item de catálogo; confirmação por fonte especializada. |
| `LIMITED` | Edição com produção declaradamente limitada ou numerada. | Tiragem oficial, numeração, selo ou certificado do fabricante/distribuidor. |
| `EVENT` | Edição vendida ou distribuída exclusivamente em evento. | Embalagem/adesivo do evento, catálogo do organizador e registro de distribuição no local. |
| `STORE` | Edição exclusiva de loja, rede ou distribuidor. | Embalagem com marca da loja, catálogo do distribuidor e tiragem restrita ao canal. |
| `SPECIAL` | Edição especial que não se enquadra nas demais famílias. | Selo, série ou embalagem comemorativa; descrever o motivo no campo de características. |
| `VAR_COLOR` | Variante com cor principal ou secundária diferente da versão de referência. | Cor distinta documentada, com o mesmo molde e demais atributos. |
| `VAR_PAINT` | Variante de esquema de pintura ou decoração. | Padrão de pintura/tampos diferente, mantendo molde e rodas. |
| `VAR_FINISH` | Variante de acabamento (fosco, brilhante, metálico, cromado). | Acabamento distinto da versão regular, observável em luz natural. |
| `VAR_WHEELS` | Variante de rodas. | Tipo, cor ou tamanho de roda diferente da versão de referência. |
| `VAR_COMPONENTS` | Variante de componentes (base, vidros, interior, peças). | Base ou componente distinto, com número de molde compatível. |
| `VAR_PACKAGING` | Variante de embalagem (cartela, caixa, blister, arte). | Arte, formato ou idioma de embalagem diferente para o mesmo item. |
| `ERROR_CAR` | Unidade com erro de fabricação, montagem ou pintura. | Peça faltante, montagem invertida, pintura falha ou decalque desalinhado; registrar no exemplar. |
| `PRE_PRODUCTION` | Protótipo, test shot ou amostra de pré-produção. | Ausência de acabamento comercial, marcações de fábrica e proveniência documentada. |
| `PROMOTIONAL` | Modelo promocional de marca, campanha ou brinde. | Logotipo do promotor, embalagem promocional e distribuição fora do canal regular. |
| `OTHER` | Classificação especial definida pelo colecionador. | Descrever a característica no próprio tipo e na classificação. |

Nenhum tipo é associado automaticamente a fabricante; a tabela `rarity_type_manufacturer` nasce vazia.

## 5. Migração 4→5

1. `DROP INDEX IF EXISTS index_variant_fingerprint_active` (padrão das migrações anteriores, para a validação do Room).
2. `CREATE TABLE` das cinco tabelas com as colunas acima (DDL gerado pelo schema do Room).
3. Criar índices não parciais (`CREATE INDEX`).
4. `PRAGMA`/validação do Room; o `CALLBACK.onOpen` recria o índice parcial do fingerprint, cria os dois índices parciais de raridade e executa o seed.

Não há `ALTER TABLE` em tabela existente, `UPDATE`, `DELETE` ou reindexação de variantes. `search_index` não é tocado pela migração e continua sendo reconstruído por `SearchIndexSync` na abertura.

**Teste de migração**: banco v4 com modelo/variante/exemplar/foto/histórico → migrar → conferir contagens e conteúdo, presença dos 17 tipos, índices parciais e ausência de classificações inventadas. Banco novo → criar → mesmas tabelas e seed.

## 6. Transições de situação

```text
PENDING ──informar──> REPORTED ──adicionar fonte elegível──> CONFIRMED
   ▲                     ▲   │                                  │
   │                     │   └────── contestar ──────> DISPUTED ─┘
   └──── remover fonte ──┴───────────────────────────────────────┘
```

Regras:
- `CONFIRMED` só é alcançável com ≥ 1 fonte elegível; remover a última fonte elegível rebaixa automaticamente para `REPORTED`.
- `DISPUTED` pode ser atingido a partir de qualquer situação, com motivo opcional; exige ao menos uma fonte registrada (qualquer categoria) ou uma observação justificando.
- Toda transição grava `history_entry` com `field = "status"`, valores anteriores/novos, `at` e `source = "rarity"`.
- `CONFIRMED` com fonte de categoria não elegível (dado antigo/importação) é lido como `REPORTED` e marcado para revisão; nunca exibido como confirmado.

## 7. Projeções de leitura

| Projeção | Conteúdo | Uso |
|---|---|---|
| `RaritySummary` | `variantId`, lista de `(typeId, typeName, family, status)`, `strongestStatus`, `count` | Selo do Catálogo, ficha, filtro, resumo do modelo |
| `RarityTotalRow` | tipo/família, `COUNT(DISTINCT variant_id)`, `COUNT(DISTINCT exemplar_id)` para Error Car | Relatório |
| `RarityDimensionRow` | fabricante/série/ano, `COUNT(DISTINCT variant_id)` | Relatório |
| `RarityPendingRow` | variante, tipo, situação, última atualização | Relatório de pendências |
| `RarityHistoryRow` | reaproveita a leitura de `history_entry` por `entity_type`/`entity_id` | Ficha |

Os selos vêm de **uma** consulta (`RarityDao.observeBadges()`), nunca de consulta por cartão (R-04).

**Fonte principal** (usada em ficha, CSV e relatório): a fonte elegível mais antiga por `consulted_at` e, em empate ou ausência, por `created_at`; se não houver fonte elegível, a fonte mais antiga de qualquer categoria. Empate final pelo menor `id`. A regra é única para UI, exportação e relatório.

## 8. Merge e split

**Merge (destino T, absorvida A)** — na transação de `mergeVariants`:
1. Classificações de escopo variante de A passam a apontar para T.
2. Se T já tem o mesmo tipo: mantém a de situação mais forte (ordem do item 2); as fontes de A são anexadas à vencedora; o histórico registra `field = "status"`/`"source"` com a consolidação.
3. Classificações de escopo exemplar acompanham os exemplares movidos (permanecem ligadas ao exemplar e ao mesmo `variant_id`, que já é T após a movimentação).
4. Nenhuma classificação permanece apontando para A.

**Split (origem S, destino D, exemplares E)**:
1. Classificações de escopo exemplar de cada `e ∈ E` continuam ligadas ao exemplar; `variant_id` passa a D junto com o exemplar.
2. Classificações de escopo variante permanecem em S; não são copiadas para D.
3. Nenhuma classificação de S é apagada.

**Arquivamento de variante**: classificações permanecem no banco e saem das projeções/relatórios ativos; voltam se a variante for reativada. Nenhuma exclusão em cascata a partir de `variant`.

**Exclusão física de exemplar**: o fluxo existente de `ExemplarRepository.delete` encerra antes, na mesma transação, as classificações de escopo exemplar daquela unidade — gravando `history_entry` com `field = "deleted"` e motivo "exemplar excluído" — e só então remove o exemplar. O FK `RESTRICT` impede exclusão silenciosa por qualquer outro caminho. Classificações de escopo variante não são afetadas.

## 9. Mapeamento importação/exportação

| Coluna CSV | Origem/destino | Regra |
|---|---|---|
| `raridades` | nomes/códigos de tipo separados por `;` | Vazio = sem classificação; desconhecido = erro localizado |
| `raridade_situacao` | `RarityStatus` | Padrão `informada`; `confirmada` exige fonte elegível |
| `raridade_fonte` | `título|categoria|referência` | Categoria vazia = `OUTRO`; usada para validar confirmação |

Exportação: uma linha por exemplar (formato atual do inventário), com os tipos da variante e os Error Cars do exemplar separados por `;` na mesma coluna `raridades` (prefixo `EXEMPLAR:` opcional). O contrato detalhado está em [contracts/rarity-import-export.md](./contracts/rarity-import-export.md).

## 10. Invariantes globais

- IG-1: classificação sempre referencia variante existente; exemplar, quando presente, pertence à variante.
- IG-2: nenhum campo financeiro é lido/escrito por este modelo.
- IG-3: `fingerprint` e agrupamento de duplicados não mudam.
- IG-4: classificação de variante arquivada não aparece em listas/relatórios ativos, mas não é apagada.
- IG-5: fonte elegível é a única via para `CONFIRMED`.
- IG-6: remover classificação/fonte/foto não remove fotos, notas, valores ou localização.
- IG-7: IDs de seed são estáveis e a instalação é idempotente.
