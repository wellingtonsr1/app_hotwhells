# Contrato — Importação, exportação e backup de raridades

**Feature**: `021-classificacao-raridades` | **Date**: 2026-12-10 | **Modelo**: [data-model.md](../data-model.md)

## 1. Compatibilidade retroativa

- O CSV atual continua válido: sem as três colunas novas, o comportamento é idêntico ao de hoje.
- Cabeçalhos são reconhecidos sem diferenciar caixa, acentos ou espaços nas extremidades (comportamento existente do importador).
- Colunas desconhecidas continuam ignoradas.
- Um arquivo exportado por versão anterior importa normalmente e não cria classificações.

## 2. Colunas novas

| Cabeçalho aceito | Obrigatório | Formato | Exemplo |
|---|---|---|---|
| `raridades` | não | tipos separados por `;` (nome ou código estável) | `Treasure Hunt (TH);Chase` |
| `raridade_situacao` | não | `confirmada`, `informada`, `pendente`, `contestada` | `informada` |
| `raridade_fonte` | não | `título\|categoria\|referência` (categoria e referência opcionais) | `Guia 2024\|publicacao\|https://exemplo` |

Categorias aceitas em `raridade_fonte`: `oficial`, `distribuidor`, `publicacao`, `colecionador`, `usuario`, `outra`. Ausente = `outra`.

### 2.1 Regras de leitura

1. `raridades` vazio ou ausente → nenhuma classificação é criada ou alterada.
2. Cada item é resolvido primeiro por `code` (sem caixa) e depois por `name` (sem caixa/acento). Item desconhecido → erro localizado na linha; nenhuma classificação daquela linha é gravada.
3. Tipo inativo → erro localizado; o importador não reativa o tipo.
4. `raridade_situacao` ausente → `informada`.
5. `raridade_situacao = confirmada` exige categoria elegível (`oficial`, `distribuidor`, `publicacao`) e título de fonte; caso contrário → erro localizado e nenhuma classificação da linha é gravada.
6. Uma única situação e uma única fonte são aplicadas a **todas** as classificações da linha. Limitação declarada: para situações diferentes por tipo, o usuário ajusta depois na ficha.
7. A variante é a mesma já resolvida pelo importador (modelo + atributos + fingerprint). A classificação nunca cria variante nova.
8. Reimportação: chave `(tipo, variante)`. Se já existe, não duplica; atualiza situação apenas se a nova for mais forte e **somente** se a validação de fonte permitir; campos complementares só preenchem vazios.
9. Importação nunca cria Error Car (escopo exemplar) por CSV; a coluna se aplica à variante. Error Car permanece fluxo manual na ficha do exemplar.
10. Nenhum valor financeiro é lido ou escrito pelas colunas de raridade.

## 3. Exemplos normativos

### 3.1 Válido — TH informada

```csv
fabricante,modelo,escala,cor_principal,ano,raridades,raridade_situacao,raridade_fonte
Fabricante A,Modelo X,1:64,Azul,2024,Treasure Hunt (TH),informada,
```

Resultado: variante com uma classificação `TH`, `REPORTED`, sem fonte.

### 3.2 Válido — STH confirmada com fonte oficial

```csv
fabricante,modelo,escala,cor_principal,ano,raridades,raridade_situacao,raridade_fonte
Fabricante A,Modelo X,1:64,Dourado,2024,Super Treasure Hunt (STH),confirmada,Catálogo 2024|oficial|https://exemplo/catalogo
```

Resultado: `CONFIRMED` + fonte `MANUFACTURER_OFFICIAL` com título e referência.

### 3.3 Inválido — confirmada com fonte de colecionador

```csv
...,raridades,raridade_situacao,raridade_fonte
...,Chase,confirmada,Blog do colecionador|colecionador|
```

Resultado: erro `RARITY_SOURCE_INELIGIBLE` na linha; nenhuma classificação gravada; o restante da linha (se válido) pode ser importado conforme a política atual de erros por campo.

### 3.4 Válido — múltiplos tipos

```csv
...,raridades,raridade_situacao
...,"Chase;Exclusividade de loja ou distribuidor",informada
```

Resultado: duas classificações independentes, ambas `REPORTED`.

### 3.5 Válido — sem raridade

```csv
fabricante,modelo,escala,cor_principal,ano
Fabricante A,Modelo Y,1:64,Vermelho,2023
```

Resultado: comportamento atual, sem classificação.

## 4. Exportação

### 4.1 CSV de inventário

Uma linha por exemplar. Cabeçalho, na ordem:

```text
codigo_interno,modelo,fabricante,variante,condicao,raridades,raridade_situacao,raridade_fonte,error_cars
```

| Coluna | Conteúdo |
|---|---|
| `codigo_interno` | código interno do exemplar |
| `modelo` | nome do modelo |
| `fabricante` | nome do fabricante do modelo |
| `variante` | rótulo da variante (cor principal) ou «não informado»; ignorado na importação |
| `condicao` | código do domínio (`SEALED`, `LOOSE`…) |
| `raridades` | tipos de escopo variante da variante do exemplar, separados por `;` |
| `raridade_situacao` | situação mais forte entre as classificações da variante |
| `raridade_fonte` | `título\|categoria` da fonte principal da classificação mais forte (mesma regra de `contracts/rarity-classification.md` §4.3); categorias no vocabulário do importador |
| `error_cars` | tipos de escopo exemplar do próprio exemplar, separados por `;`; ignorado na importação |

#### D-10 — O arquivo exportado é o arquivo de importação

- Exportar, editar em planilha e reimportar não exige renomear nem acrescentar coluna.
- `fabricante` existe no relatório para satisfazer o campo obrigatório da importação.
- `condicao` sai como código; o importador aceita código e rótulo em pt-BR.
- `error_cars` é ignorado na entrada (tipo de escopo exemplar, fluxo manual).
- `variante` é ignorada na entrada: a variante é resolvida por modelo + atributos + fingerprint.
- Vazio quando não há classificação. Nenhum valor financeiro é adicionado ou alterado.

### 4.2 XLSX/PDF

- Planilha/seção **"Raridades — resumo"**: família, tipo, variantes distintas, exemplares distintos (Error Car), pendentes.
- Planilha/seção **"Raridades — por variante"**: modelo, variante, fabricante, tipos, situação mais forte, fonte principal.
- Planilha/seção **"Raridades — pendentes"**: variante, tipo, situação, última atualização.
- Rodapé do resumo: "Cada variante é contada uma vez por tipo; os totais gerais não somam tipos."
- **Fonte principal** no XLSX/PDF: fonte elegível mais antiga por `consulted_at`; em empate/ausência, a mais antiga por `created_at`; sem elegível, a mais antiga de qualquer categoria. Mesma regra do CSV e da ficha.

## 5. Backup e restauração

Tabelas incluídas em `FileBackupService.TABLES` e `MERGE_ORDER`:

```text
rarity_type
rarity_type_manufacturer
rarity_classification
rarity_source
rarity_classification_photo
```

Ordem topológica: tipos → aplicabilidade → classificações → fontes → vínculos de foto.

Regras:
- `search_index` continua fora do backup e é reconstruído na abertura.
- IDs de seed são estáveis; restaurar em banco com seed não duplica tipos.
- Tipos de usuário mantêm UUID e nome; conflito de nome com tipo existente é resolvido pela PK, mantendo o tipo restaurado e registrando aviso no relatório de restauração.
- Vínculo de foto cuja foto não existir no destino é descartado com aviso; a classificação permanece.
- Restauração não altera situação para `CONFIRMED` sem fonte elegível; dados antigos inconsistentes são rebaixados para `REPORTED`.
- Backup de schema 5 não é aberto silenciosamente por versão anterior; a validação de `schemaVersion` existente bloqueia.

## 6. Verificação obrigatória (T18)

1. Exportar acervo com TH, STH, Chase, Error Car e classificação pendente.
2. Conferir colunas e contagens no CSV/XLSX.
3. Restaurar em instalação limpa e comparar tipos, situações, fontes, fotos e históricos.
4. Reimportar o mesmo CSV e confirmar zero duplicatas.
5. Importar CSV sem colunas de raridade e confirmar comportamento atual.
6. Importar `confirmada` sem fonte elegível e confirmar erro localizado, sem gravação parcial de classificação.
