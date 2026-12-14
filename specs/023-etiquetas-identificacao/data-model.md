# Data Model — Etiquetas e identificação física (spec 023)

**Sem tabela nova, sem coluna nova, sem migração** (P-01-A, P-02-A). Todo o estado novo é derivado ou vive na sessão da tela.

## 1. Elementos etiquetáveis (persistidos, sem alteração de esquema)

### 1.1 `exemplar` — leitura (não muda)

| Campo | Uso na etiqueta | Regra |
|---|---|---|
| `id` (UUID, PK) | carga do QR: `DCC1:EX:<id>` | imutável |
| `internal_code` | texto principal (`HW-000123`) | único, imutável na prática (FR-4004) |
| modelo, fabricante, série | texto secundário do modelo "Miniatura" | exibição; nunca entra no QR (FR-4008) |
| `location_id` (FK) | caminho atual na leitura | resolvido no momento da leitura (RN-10) |

### 1.2 `location` — leitura (não muda)

| Campo | Uso na etiqueta | Regra |
|---|---|---|
| `id` (UUID, PK) | carga do QR: `DCC1:LC:<id>` | imutável |
| `type` (9 tipos, inclusive `CRATE` = caixa) | escolhe o modelo predefinido e o prefixo visual | nenhum tipo novo (D-01) |
| `name`, `parent_id` | nome e caminho hierárquico | caminho muda; etiqueta não (FR-4005) |
| `archived` (se existir no esquema atual) | leitura informa arquivamento | RN-08 |

### 1.3 `history_entry` — escrita (a única)

Registro da geração/reimpressão (FR-4045, D-09, P-09-A). Campos existentes, sem alteração de esquema:

| Campo | Valor gravado |
|---|---|
| `id` | UUID do evento |
| `entity_type` | `"exemplar"` ou `"location"` (um evento por elemento etiquetado) |
| `entity_id` | `id` do elemento |
| `field` | `"label_printed"` |
| `old_value` | `null` |
| `new_value` | quantidade de etiquetas geradas (decimal, sem texto livre) |
| `at` | instante da geração |
| `source` | `"label"` |

Regras: nunca grava valor financeiro, observação ou nome de pessoa (FR-4046, RN-09); um lote de 30 exemplares grava 30 eventos, em uma transação, sem evento para elemento repetido com a quantidade somada de cópias.

## 2. Entidades derivadas (não persistidas)

### 2.1 `LabelCode` (código da localização)

```text
valor   = "L-" + Crockford32(uuid.bytes)[0..7]   // 2 grupos: L-7K3M-9QX2
alfabeto = 0123456789ABCDEFGHJKMNPQRSTVWXYZ       (sem I, L, O, U)
```

- Determinístico: mesmo `location.id` → mesmo código em qualquer aparelho e em qualquer execução (FR-4003).
- 40 bits úteis (8 caracteres). Risco de colisão por aniversário para 1.000 localizações ≈ 0,045%.
- Colisão detectada na geração: a tela avisa que duas localizações compartilham o código curto e oferece a leitura por QR; nenhum código é renumerado (RN-11).
- Digitação tolerante: `0→O`, `1→I/L`, minúsculas e hífens são normalizados no parse.

**Formato do parse**: `^L-[0-9A-HJKMNP-TV-Z]{4}-[0-9A-HJKMNP-TV-Z]{4}$`.

### 2.2 `LabelPayload` (conteúdo do QR)

```text
DCC1:<EX|LC>:<uuid>
```

- 41 caracteres para UUID canônico de 36 caracteres + prefixo de 9.
- Versão `DCC1` obrigatória; qualquer outra versão → erro tipado `UnsupportedVersion` (não abre registro).
- Parse estrito antes de qualquer consulta (FR-4006). Nada além de versão, tipo e UUID é aceito.

### 2.3 `LabelField` / `LabelTemplate` (predefinidos em código, P-01-A)

| Modelo | Largura × altura | Por página A4 | Campos |
|---|---|---|---|
| Miniatura | 50 × 30 mm | 24 (4 × 6) | QR, código, nome, fabricante/série |
| Caixa | 70 × 40 mm | 12 (3 × 4) | QR, código, nome, caminho, quantidade + data |
| Estante/Prateleira | 90 × 50 mm | 6 (2 × 3) | QR, código, nome, tipo, caminho |

Campos: `Qr`, `Code`, `Name`, `Manufacturer`, `Series`, `Path`, `ItemCount`, `Type`. Cada modelo liga/desliga campos; o usuário ajusta na sessão sem persistir (FR-4025 adiado).

### 2.4 `LabelSheetConfig` (sessão)

| Campo | Tipo | Validação |
|---|---|---|
| `templateId` | predefinido | sempre um dos três modelos |
| `labelWidthMm` / `labelHeightMm` | 20,0–200,0 | ≥ 20 mm quando há QR (RN-04) |
| `marginMm` | 0,0–30,0 | área útil positiva (FR-4023) |
| `gapXMm` / `gapYMm` | 0,0–10,0 | cabe ao menos uma etiqueta |
| `orientation` | `PORTRAIT` / `LANDSCAPE` | A4 nos dois |
| `perPage` | 1–40 | derivado e revalidado contra as dimensões |
| `copies` | 1–50 por item | total ≤ 1.000 (FR-4018) |
| `showQr`, `showCode` | booleano | pelo menos um verdadeiro (RN-03) |

Sem persistência entre sessões e sem `label_code` em `location` (seção 8 da spec).

Tempo de vida da configuração (D9): vive no `LabelSessionStore`, em memória, com escopo de aplicação. Sobrevive a sair da tela e voltar, a rotação e a recriação; morre quando o processo termina. Não grava ficheiro, DataStore, preferência ou tabela. A seleção e as cópias vivem no `SavedStateHandle` do ViewModel e recomeçam a partir do contexto de cada abertura.

### 2.5 Limites de caracteres por campo (FR-4024)

Limite de **exibição**, não de dados: o valor guardado não muda. O excesso é cortado com reticências e o código nunca é truncado.

| Campo | Limite (caracteres) | Vale para | Racional |
|---|---|---|---|
| `Code` | sem limite (nunca truncado) | todos | identidade da etiqueta |
| `Name` | 28 | Miniatura, Caixa, Estante | ~46 mm úteis a 7 pt |
| `Manufacturer` | 22 | Miniatura | linha secundária |
| `Series` | 20 | Miniatura | linha secundária |
| `Path` | 30 | Caixa, Estante | caminho completo em uma linha |
| `ItemCount` | 12 | Caixa | contagem + data `dd/MM/aaaa` |
| `Type` | 14 | Estante | nome do tipo de localização |

Regras: os limites vivem em `LabelTemplates` (uma tabela por modelo, sem números soltos no layout); o layout corta, mede e registra em `truncations`; a prévia sinaliza (FR-4031). Teste: T057, T018.

## 3. Máquina de estados da geração

```text
Idle → Selecting → Configuring → Preview → Exporting → Done
                                  ↑          │
                                  └── falha/cancelamento ──┘
```

| Estado | Invariantes |
|---|---|
| `Selecting` | seleção sem repetição implícita; repetição avisada (FR-4015) |
| `Configuring` | configuração sempre válida; inválida bloqueia "Prévia" com explicação (FR-4023) |
| `Preview` | mesma composição do PDF (D-07); contagem de etiquetas e páginas visível |
| `Exporting` | gravação por SAF; nenhuma escrita no acervo além de `history_entry` |
| `Done` / falha | resultado explícito; seleção e configuração preservadas para repetir |

## 4. Casos-limite obrigatórios

| Caso | Regra | Verificação |
|---|---|---|
| Exemplar sem localização | A etiqueta é gerada; a linha de localização fica **ausente**, nunca vazia nem com traço | T060 |
| Localização raiz sem pai | O caminho é o próprio nome, sem separador à esquerda | T060 |
| Nome repetido em ramos diferentes | Código e caminho completo distinguem; nada é renomeado | T045 |
| Registro excluído depois da impressão | Leitura devolve `NotFound`; campo de digitação continua disponível | T034, T041 |
| Fonte do sistema a 200 % | QR não encolhe abaixo de 20 mm; código continua legível | T052 |
| Redimensionar a janela na prévia | Seleção e configuração preservadas | T026, T051 |

### 4.1 Privacidade do texto impresso (NFR-4009)

O NFR-4009 não vale só para o QR: **todo** o texto impresso é verificado. Proibido em qualquer campo da etiqueta: valor ou preço, observação, nota pessoal, nome de pessoa, nome de loja ou vendedor, telefone, endereço, e-mail e caminho de arquivo.

- Origem permitida: apenas campos do registo (nome, fabricante, série, tipo, caminho de localização, contagem e data).
- O caminho de localização é permitido porque descreve o acervo; nomes de pessoa não são.
- Teste: T059, com decodificação do QR e leitura de todos os `TextBlock` da página.

### 4.2 Resolução da leitura (contrato de domínio)

```text
LabelScanInput  = Text(raw)            // do decodificador ou digitado
LabelResolution = Exemplar(id) | Location(id) | LocationArchived(id)
                | UnknownLabel | UnsupportedVersion | NotFound | InvalidCode
```

Ordem: normalizar → detectar formato (`DCC1:...` ou código `HW-…`/`L-…`) → validar → consultar → devolver destino. Nenhuma escrita, nenhuma confiança, nenhuma sugestão de cadastro (D-06).

## 5. Rastreabilidade requisito → modelo

| Requisito | Elemento |
|---|---|
| FR-4001, FR-4002 | 1.1, 1.2 |
| FR-4003, RN-11 | 2.1 |
| FR-4008, D-04, D-10 | 2.2 |
| FR-4019–FR-4024 | 2.3, 2.4 |
| FR-4045–FR-4046 | 1.3 |
| FR-4006–FR-4007, FR-4038–FR-4041 | 4.2 |
| FR-4024 | 2.5 |
| NFR-4009 | 4.1 |
| Casos-limite da spec §edge cases | 4 |
| FR-4049 | inexistente por decisão: nenhum armazenamento novo |
