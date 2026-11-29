# Data Model: estabilizar fluxos críticos

**Feature**: `008-estabilizar-fluxos-criticos` | **Fase**: 1 (desenho) | **Data**: 2026-11-29

> **Nenhuma entidade, coluna, índice, tabela virtual ou migração nova.** O esquema permanece **v4**. Este documento descreve as entidades existentes que a feature passa a preencher por completo, as regras de resolução/validação e os modelos de leitura (não persistidos) que a importação e a interface usam.

## 1. Entidades persistidas envolvidas

### 1.1 Catálogo

| Entidade (tabela) | Campos usados pela importação | Papel nesta feature |
|---|---|---|
| **Manufacturer** (`manufacturer`) | `id`, `name`, `archived_at` | Chave natural `name` (NOCASE, ativa). Criado se ausente. Sem alteração de estrutura |
| **Brand** (`brand`) | `id`, `manufacturer_id`, `name`, `archived_at` | `marca`; chave `(manufacturer_id, name)`; única por fabricante |
| **RealVehicle** (`real_vehicle`) | `id`, `make`, `model`, `year`, `country` | `veiculo_real` + `ano_veiculo_real`; chave `(make, model, year)` normalizada |
| **CarModel** (`car_model`) | `manufacturer_id`, `name`, `scale`, `brand_id`, `real_vehicle_id`, `body_type`, `material` | Identidade `(manufacturer_id, name, scale)`; recebe marca, veículo real, carroceria e material |
| **Series** (`series`) | `id`, `manufacturer_id`, `name`, `parent_id`, `kind`, `year`, `archived_at` | `serie`; criada na raiz do fabricante; entra no fingerprint |
| **Collection** (`collection`) | `id`, `name`, `description`, `parent_id`, `manufacturer_id`, `archived_at` | `colecao` com hierarquia `>`; fabricante da linha |
| **CollectionItem** (`collection_item`) | `id`, `collection_id`, `variant_id`, `model_id`, `expected`, `non_collectible`, `notes` | Vínculo variante ↔ coleção mais profunda; idempotente |
| **Color** (`color`) | `id`, `name`, `hex` | `cor_principal` e cada `cores_secundarias`; chave `name` (NOCASE) |
| **Variant** (`variant`) | `model_id`, `fingerprint`, `series_id`, `primary_color_id`, `wheels_type`, `base_type`, `decoration`, `release_year`, `collection_number`, `series_number`, `edition`, `manufacturer_code`, `packaging_type`, `archived_at` | Variante resolvida por fingerprint; série, número de coleção e embalagem completados quando nulos |
| **VariantSecondaryColor** (`variant_secondary_color`) | `variant_id`, `color_id` (PK composta) | Cores secundárias; entrada no fingerprint como conjunto ordenado |
| **Exemplar** (`exemplar`) | `variant_id`, `internal_code`, `condition`, `packaging_condition`, `location_id`, `status`, `notes`, `row_version` | Unidade importada; sempre `OWNED`, `row_version = 0` |
| **Location** (`location`) | `id`, `type`, `name`, `parent_id`, `archived_at` | Níveis de `localizacao`; tipo por profundidade |
| **Acquisition** (`acquisition`) | `exemplar_id`, `date`, `price_cents`, `shipping_cents`, `discount_cents`, `currency`, `store`, `seller`, `method`, `notes` | 1:1 com exemplar; só existe com `date` |
| **HistoryEntry** (`history_entry`) | `entity_type`, `entity_id`, `field`, `old_value`, `new_value`, `at`, `source` | Trilha da importação (`source = "import"`), append-only |
| **SearchIndex** (`search_index`, FTS4) | `variant_id`, `model_name`, `real_vehicle_name`, `series_name`, `collection_names`, `manufacturer_name`, `manufacturer_code`, `notes` | Derivado por triggers; nenhuma escrita manual |

### 1.2 Chaves naturais de resolução

| Entidade | Chave usada pela importação | Ativa apenas? |
|---|---|---|
| Manufacturer | `name` (sem caixa, espaços aparados) | Sim |
| Brand | `(manufacturer_id, name)` | Sim |
| RealVehicle | `(make, model, year)` | Não há arquivamento |
| CarModel | `(manufacturer_id, name, scale)` — consulta existente `findByIdentity` | Sim |
| Series | `(manufacturer_id, name)` na raiz (`parent_id IS NULL`) | Sim |
| Collection | `(parent_id, name)` | Sim |
| Color | `name` | Não há arquivamento |
| Location | `(parent_id, name)` | Sim |
| Variant | `fingerprint` (índice único parcial de ativas) | Sim |
| Exemplar | `internal_code` (índice único) | Não há arquivamento por código |

Homônima **arquivada** não é reutilizada nem reativada: cria-se uma nova ativa sob a mesma chave de pai (Art. I.7).

## 2. Modelos de leitura (não persistidos)

### 2.1 `ImportCatalogIndex`

Snapshot em memória, construído no início de `preview` e de `apply`, a partir de uma consulta por tabela. Não é cache entre operações.

```text
ImportCatalogIndex
├── manufacturers: Map<normalizedName, id>
├── brands: Map<manufacturerId + normalizedName, id>
├── realVehicles: Map<normalizedMake + normalizedModel + year, id>
├── seriesRoot: Map<manufacturerId + normalizedName, id>
├── collections: Map<parentIdOrRoot + normalizedName, id>
├── locations: Map<parentIdOrRoot + normalizedName, id>
└── colors: Map<normalizedName, id>
```

- `normalizedName` = `trim().lowercase(Locale.ROOT)`.
- Entidades criadas durante `apply` entram no índice imediatamente, na mesma transação.
- O índice é descartado ao fim da operação; nada é persistido.
- Limite de memória: algumas tabelas de catálogo com poucos milhares de nomes; independente do número de linhas do arquivo (NFR-603).

### 2.2 `ImportRowResult` (existente, estendido)

| Campo | Regra |
|---|---|
| `line`, `values`, `problems`, `duplicate` | Mantidos |
| `isValid` / `isInvalid` | Derivados de `problems` |

Novos problemas: `INCOMPLETE_ACQUISITION` (`E009`) e `INCOMPLETE_REAL_VEHICLE` (`E010`), ambos ancorados no campo que falta (`data_aquisicao` e `veiculo_real`, respectivamente).

### 2.3 `ImportCreationEstimate` (novo, embutido em `ImportPreview`)

```text
ImportCreationEstimate(
  manufacturers, models, variants, colors,
  series, collections, brands, realVehicles, locations
)
```

Simulação da resolução com ids sintéticos determinísticos (`preview:<tipo>:<chave>`), apenas para contar. Nunca é usado para gravar. Default `EMPTY` para não quebrar chamadas existentes do pipeline.

### 2.4 `ImportApplyResult` (existente, estendido)

Mantém `importedExemplars`, `skippedDuplicates`, `invalidRows`, `createdManufacturers`, `createdModels`, `createdVariants`, `createdColors` e ganha `createdSeries`, `createdCollections`, `createdBrands`, `createdRealVehicles`, `createdLocations`, `createdAcquisitions`. Os campos novos têm default `0` e são transportados pelo `Data` do WorkManager (`TransferOutput`), para que o resultado exibido após a importação reflita o lote inteiro.

## 3. Ciclo de uma linha na importação

```text
recebida
  └─ parse (CsvReader/XlsxReader → texto CSV)
       └─ validação (pipeline): obrigatórios, limites, enums, números, data,
       │                       hierarquia, aquisição (E009), veículo real (E010)
       │
       ├─ inválida ───────────────► contabilizada, nada gravado
       ├─ duplicata (codigo_interno existente ou repetido no arquivo)
       │                          ► contabilizada, nada gravado
       └─ válida
            └─ resolução (índice): fabricante → marca → veículo real → modelo
                 → série → cor principal → cores secundárias → coleção
                 → fingerprint → variante → cor secundária da variante
                 → localização → exemplar → aquisição → item de coleção
                 → auditoria
                    └─ erro inesperado ► transação do lote desfeita inteira
```

Ordem obrigatória: entidades-pai antes das filhas, variante antes do exemplar, item de coleção depois da variante (trigger de índice), auditoria no mesmo lote.

## 4. Regras de validação e conversão

| Entrada | Regra | Resultado |
|---|---|---|
| `data_aquisicao` | ISO `AAAA-MM-DD` ou `dd/MM/aaaa`, estrita | `LocalDate` → ISO no banco; inválida → E003 |
| `preco`, `frete`, `desconto` | vírgula ou ponto, `BigDecimal`, ≥ 0, arredondamento meio-para-cima em 2 casas | centavos `Long`; inválido → E002; negativo → E008 |
| Qualquer dado de aquisição sem data | — | E009, linha inválida |
| `data_aquisicao` sem valores | válido | `price/shipping/discount = NULL`, `currency = BRL`, `store/seller = NULL` |
| `moeda` vazia com data | padrão | `BRL` |
| `veiculo_real` | ≥ 2 palavras | `make` = 1ª palavra, `model` = restante |
| `veiculo_real` com 1 palavra, ou `ano_veiculo_real` sem veículo | — | E010, linha inválida |
| `ano_veiculo_real` | 1900–2100 | E002/E004 existentes |
| `cores_secundarias` | `;`, sem vazios, sem repetição | lista de ids ordenada no fingerprint |
| `localizacao` | `>` com níveis não vazios, ≤ 120 caracteres | E007/E006; níveis criados/resolvidos |
| `colecao` | `>` com níveis não vazios | hierarquia criada/resolvida |
| `marca`, `serie`, `colecao` | ≤ 120 caracteres | E006 |

## 5. Invariantes

1. Nenhuma coluna validada é descartada: ela é gravada, ou a linha inteira é rejeitada com motivo (FR-609).
2. O lote é atômico: um erro inesperado desfaz linhas já aplicadas, incluindo entidades auxiliares criadas (FR-626).
3. Todo exemplar importado possui aquisição **no máximo uma** (1:1), localização **no máximo uma** e vínculo de coleção **no máximo um por coleção**.
4. `variant_secondary_color` não tem duplicata por (`variant_id`, `color_id`) — PK composta.
5. `fingerprint` de variante ativa é único; a importação nunca grava fingerprint divergente para o mesmo conjunto de atributos.
6. Nenhuma variante existente é recalculada (FR-620).
7. Valor existente divergente não é sobrescrito; só campos nulos são completados (FR-621).
8. Auditoria da importação é append-only e usa `source = "import"`.
9. O índice de busca é derivado; após o lote, toda variante importada tem exatamente uma linha no índice com série, coleção, veículo real e fabricante corretos.
10. Nenhum `Flow` de busca aberto fica desatualizado após mudança de foto.

## 6. Ciclo de vida do temporário de restauração

```text
[inspeção]
  cria cache/backup-restore-*.bin
    ├─ inspeção falha ──► apaga
    ├─ inspeção ok ─────► arquivo referenciado pelo estado pendente
    │                        ├─ cancelar/dispensar ──► apaga
    │                        └─ restaurar (REPLACE|MERGE)
    │                              ├─ sucesso ──► apaga
    │                              └─ falha ────► apaga
    └─ processo morto ──► órfão; varredura (> 24 h) na próxima inspeção apaga
```

Invariantes: o arquivo existe somente enquanto a operação que o usa está viva; a varredura não toca arquivos recentes; apagar é idempotente.

## 7. Estado da restauração na interface

| Estado | Origem | Ações oferecidas |
|---|---|---|
| `pending` | inspeção concluída | Restaurar (REPLACE), Mesclar, Cancelar — todas encerram o temporário |
| `restored` | REPLACE concluído | Reiniciar app (banco fechado pelo serviço) |
| `merged` | MERGE concluído | **Somente** Reiniciar app; observação do Room já atualizada |
| `failure` | qualquer falha | Fechar mensagem; temporário já removido |

## 8. Fontes de insets do diálogo

| Fonte | Escopo | Uso |
|---|---|---|
| `WindowInsets.safeDrawing` (Compose) | janela do diálogo | Principal; reflete barras, gestos e recorte da janela |
| `ViewCompat.getRootWindowInsets(view)` | janela do diálogo | Leitura passiva, repetida uma vez após o primeiro frame |
| `WindowManager.currentWindowMetrics.windowInsets` | janela (API ≥ 30) | Terceira opinião independente de dispatch |
| Dimensão de recurso do sistema | — | **Proibida** (removida) |
| `decorView` da Activity | outra janela | **Proibido** (removido) |

Regra de composição: por lado, o maior valor entre as fontes disponíveis (evita padding duplo). Nenhuma fonte disponível → sem padding inventado; verificação instrumentada em API 26–29.

## 9. Observação reativa

| Consulta | Tabelas observadas | Mudança que deve reemitir |
|---|---|---|
| `SearchDao.observeResults` | 12 entidades atuais + **`PhotoEntity`** | adicionar, remover, trocar vínculo ou foto principal |

O `MERGE` não passa por transação do Room; a atualização da observação é disparada explicitamente ao fim do serviço, e os gatilhos SQL do Room registram as mudanças feitas pela conexão paralela.

## 10. Compatibilidade e migração

- Versão do esquema: **v4**, inalterada; nenhum teste de migração muda.
- Pacotes de backup antigos: mesmo formato e mesma versão; o MERGE continua preservando os dois lados.
- Dados já importados: permanecem válidos; ficam sem os campos que a versão anterior descartou, e isso é documentado (nada é reinterpretado).
- Fingerprints existentes: intocados.
- Nenhuma tabela, coluna ou índice novo; as leituras de snapshot usam estruturas existentes.
