# Contrato — Persistência da importação CSV/XLSX

**Requisitos**: FR-609–FR-627, SC-601–SC-606 | **Modelo**: [`../data-model.md`](../data-model.md) | **Contrato vigente**: [`../../001-diecast-collector/contracts/import-format.md`](../../001-diecast-collector/contracts/import-format.md)

Este contrato descreve o que o aplicativo **grava** a partir do arquivo. Complementa o contrato de formato (que descreve o que o aplicativo **lê**) e fecha a lacuna que existia entre os dois: toda coluna aceita passa a ter destino ou motivo de rejeição.

## 1. Regras gerais

| Item | Regra |
|---|---|
| Unidade de gravação | Lote confirmado, em **uma transação** |
| Linha inválida | Nada da linha é gravado; consta no relatório com linha, campo, código e mensagem |
| Linha duplicata | Nada da linha é gravado; contada como ignorada (FR-138) |
| Falha inesperada | Transação desfeita por inteiro; a linha que falhou é informada (FR-139) |
| Criação automática | Só para entidade ausente e **ativa**; homônima arquivada não é reutilizada |
| Correspondência de nome | `trim` + sem diferenciar caixa; acento é significante |
| Valor existente | Nunca sobrescrito; apenas campo nulo é completado |
| Campos não informados | `NULL` (nunca `0`, `""` ou sentinela) — Art. I.9 |
| Auditoria | Uma entrada por exemplar criado, com os valores gravados, `source = "import"`, na mesma transação |
| Índice de busca | Derivado por gatilho; após o lote reflete modelo, veículo real, série, coleção e fabricante |
| XLSX | Primeira aba convertida em CSV; todas as regras abaixo valem igualmente |

## 2. Destino de cada coluna (30)

| # | Coluna | Entidade/campo | Regra de criação/resolução | Falha |
|---|---|---|---|---|
| 1 | `fabricante` | `manufacturer.name` | Chave `name`; obrigatória | E001 se vazia |
| 2 | `marca` | `brand` + `car_model.brand_id` | Chave `(manufacturer_id, name)`; preenche modelo quando `brand_id` é nulo; divergente → mantém e audita | E006 > 120 |
| 3 | `modelo` | `car_model.name` | Identidade `(manufacturer_id, name, scale)`; cria se ausente | E001 se vazio |
| 4 | `veiculo_real` | `real_vehicle.make` + `.model` | 1ª palavra = `make`, restante = `model`; cria se ausente; vincula ao modelo quando `real_vehicle_id` é nulo | E010 se < 2 palavras |
| 5 | `ano_veiculo_real` | `real_vehicle.year` | 1900–2100; exige `veiculo_real` | E002/E004; E010 sem veículo |
| 6 | `escala` | `car_model.scale` | Padrão `1:64`; entra na identidade do modelo | — |
| 7 | `serie` | `series` + `variant.series_id` | Chave `(manufacturer_id, name)` na raiz; cria se ausente; entra no fingerprint | E006 > 120 |
| 8 | `colecao` | `collection` + `collection_item` | Hierarquia `>`; fabricante da linha; vincula variante à coleção mais profunda, idempotente | E006/E007 |
| 9 | `ano_lancamento` | `variant.release_year` | Inteiro; entra no fingerprint | E002 |
| 10 | `numero_colecao` | `variant.collection_number` | Gravado na criação; se a variante já existe e o campo é nulo, completa; divergente → mantém e audita | — |
| 11 | `codigo_fabricante` | `variant.manufacturer_code` | Entra no fingerprint | — |
| 12 | `cor_principal` | `color` + `variant.primary_color_id` | Chave `name`; cria se ausente | — |
| 13 | `cores_secundarias` | `color` + `variant_secondary_color` | Lista por `;`; sem vazios nem repetição; cria cores ausentes; vínculos ausentes inseridos; entra no fingerprint ordenado | — |
| 14 | `tipo_carroceria` | `car_model.body_type` | Completa quando nulo | — |
| 15 | `material` | `car_model.material` | Completa quando nulo | — |
| 16 | `rodas` | `variant.wheels_type` | Entra no fingerprint | — |
| 17 | `base` | `variant.base_type` | Entra no fingerprint | — |
| 18 | `decoracao` | `variant.decoration` | Entra no fingerprint | — |
| 19 | `condicao` | `exemplar.condition` | Enum pt-BR → nome do enum; padrão `LOOSE` | E004 |
| 20 | `condicao_embalagem` | `exemplar.packaging_condition` e `variant.packaging_type` | Enum; na variante, completa quando nula | E004 |
| 21 | `codigo_interno` | `exemplar.internal_code` | Único; existente/repetido = duplicata; ausente = gerado `IMP-XXXXXXXX` | E005 |
| 22 | `data_aquisicao` | `acquisition.date` | ISO ou `dd/MM/aaaa` estrita; normalizada para ISO | E003 |
| 23 | `preco` | `acquisition.price_cents` | Decimal ≥ 0 → centavos (meio-para-cima) | E002/E008 |
| 24 | `frete` | `acquisition.shipping_cents` | Idem | E002/E008 |
| 25 | `desconto` | `acquisition.discount_cents` | Idem | E002/E008 |
| 26 | `moeda` | `acquisition.currency` | Vazio com data → `BRL` | — |
| 27 | `loja` | `acquisition.store` | Texto aparado; `NULL` se vazio | — |
| 28 | `vendedor` | `acquisition.seller` | Texto aparado; `NULL` se vazio | — |
| 29 | `localizacao` | `location` (hierarquia) + `exemplar.location_id` | Níveis por `>`; tipo por profundidade; exemplar aponta para o mais profundo | E007/E006 |
| 30 | `observacoes` | `exemplar.notes` | ≤ 2.000 caracteres | E006 |

## 3. Códigos novos do relatório

| Código | Campo âncora | Condição | Mensagem (pt-BR) |
|---|---|---|---|
| `E009` | `data_aquisicao` | Existe preço, frete, desconto, loja, vendedor ou moeda, e `data_aquisicao` está vazia | "Informe a data de aquisição quando houver preço, frete, desconto, loja, vendedor ou moeda." |
| `E010` | `veiculo_real` | `veiculo_real` tem uma única palavra, **ou** `ano_veiculo_real` informado sem `veiculo_real` | "Informe o veículo real como marca e modelo (ex.: Nissan Skyline) para usar o ano." |

Os códigos `E001`–`E008` mantêm significado e campos. O relatório CSV mantém as colunas `linha,campo,codigo,mensagem,valor_informado`.

## 4. Regras de aquisição

1. Existe aquisição **somente** com `data_aquisicao`.
2. Data sem valores: `price_cents`, `shipping_cents`, `discount_cents`, `store`, `seller` = `NULL`; `currency = "BRL"`; `method`, `notes` = `NULL`.
3. Valores sem data: linha inválida (E009); nada gravado.
4. Valores monetários são convertidos para centavos com `BigDecimal` e `RoundingMode.HALF_UP`; nunca `Double` (Art. I.11).
5. Moeda vazia com data → `BRL`; moeda informada é preservada como veio (aparada).
6. Aquisição é 1:1 com o exemplar recém-criado; exemplar duplicado não recebe segunda aquisição.

## 5. Hierarquias

**Localização** (`a > b > c`):

| Profundidade | Tipo criado |
|---|---|
| 1 | `CABINET` |
| 2 | `SHELF` |
| 3 | `CRATE` |
| 4+ | `COMPARTMENT` |

Reuso por `(parent_id, name)` ativo; nível vazio → E007; nome > 120 → E006.

**Coleção** (`a > b`): cada nível criado/usado com `manufacturer_id` da linha e `parent_id` do nível anterior; a variante é vinculada à coleção mais profunda com `expected = 1`, `model_id = NULL`; item existente para a variante não é duplicado.

## 6. Identidade da variante

`fingerprint = CreateVariantUseCase.calculateFingerprint(modelId, seriesId, primaryColorId, secondaryColorIds, wheelsType, baseType, decoration, releaseYear, edition = null, manufacturerCode)`.

- `secondaryColorIds` = ids das cores informadas, ordenados de forma estável (o algoritmo normaliza e ordena).
- Série e cores secundárias **passam a ser informadas**; variantes existentes não são recalculadas.
- Duas linhas idênticas exceto por série ou por conjunto de cores secundárias geram variantes distintas.
- Duas linhas com o mesmo conjunto de cores em ordem diferente geram a **mesma** variante.

## 7. Estimativa da pré-visualização

`ImportPreview.creationEstimate` informa quantas entidades seriam criadas: fabricantes, modelos, variantes, cores, séries, coleções, marcas, veículos reais e localizações.

- Calculada sem gravar, por simulação com ids sintéticos determinísticos.
- Base limpa ⇒ estimativa igual ao `ImportApplyResult` (verificado por teste).
- Entidades existentes e ativas não entram na contagem; homônima arquivada entra (será criada nova).

## 8. Garantias de consistência

1. **Atomicidade**: falha inesperada desfaz o lote inteiro, inclusive aquisição, localização, coleção, série, marca, veículo real, cores e vínculos (FR-626).
2. **Idempotência por `codigo_interno`**: reimportar não duplica exemplar nem qualquer entidade auxiliar (FR-627).
3. **Sem sobrescrita**: valor existente divergente é mantido e auditado (FR-621).
4. **Auditoria**: entradas `source = "import"` na mesma transação; falha na auditoria desfaz a linha.
5. **Índice**: após o lote, cada variante importada tem uma linha atualizada em `search_index`; nenhuma escrita manual no índice.
6. **Desempenho**: resolução por índice em memória; nenhuma consulta por campo de linha (NFR-603).

## 9. Compatibilidade

- Nenhuma migração; esquema v4.
- Pacotes de backup e exportações não mudam de formato.
- Arquivos com dados de aquisição sem data passam a ser **rejeitados explicitamente** (E009) em vez de importados com perda; essa é a única mudança de aceitação e está documentada no contrato de formato e no manual.
- Arquivos sem `codigo_interno` continuam sem idempotência prometida (comportamento atual, BR-609).
