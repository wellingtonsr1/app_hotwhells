# Contrato — Formato da etiqueta

**Requisitos**: FR-4001–FR-4012, FR-4041, D-02, D-03, D-04, D-10, RN-01–RN-04, RN-09, RN-11.

## 1. Conteúdo do QR

```text
DCC1:<TIPO>:<uuid>
```

| Parte | Aceito | Regra |
|---|---|---|
| Versão | `DCC1` | literal; qualquer outro valor → `UnsupportedVersion` |
| Tipo | `EX` (exemplar), `LC` (localização) | distingue a tabela sem consulta cega |
| UUID | 8-4-4-4-12 hexadecimal, minúsculas | forma canônica de `UUID.toString()` |

- Correção de erro: **M** (tolera ~15% de dano); versão do símbolo é automática (41 caracteres → versão 3).
- Zona quieta: 4 módulos em cada lado; o layout da etiqueta reserva esse espaço.
- Proibido no conteúdo: nome, fabricante, série, condição, valor, observação, localização, data, nome de pessoa, URL, token (FR-4008, RN-09).
- Decodificação: o texto completo é comparado com o padrão antes de qualquer consulta; texto com espaço, quebra de linha ou caractere extra é recusado.

## 2. Código textual

| Elemento | Formato | Exemplo |
|---|---|---|
| Exemplar | `internal_code` existente, sem reformatação | `HW-000123` |
| Localização | `L-` + 8 caracteres Crockford em 2 grupos | `L-7K3M-9QX2` |

- Alfabeto Crockford: `0123456789ABCDEFGHJKMNPQRSTVWXYZ` (sem `I`, `L`, `O`, `U`).
- Derivação: primeiros 8 caracteres da codificação Big-Endian dos 16 bytes de `location.id`; determinística e sem armazenamento (FR-4003).
- Normalização na digitação: minúsculas → maiúsculas; `O`→`0`, `I`/`L`→`1`; hífens e espaços ignorados; comprimento diferente de 8 recusado com mensagem de formato.
- O código do exemplar nunca é gerado de novo nem renumerado (FR-4004, RN-11).

## 3. Erros tipados (nomes estáveis para o plano e os testes)

| Erro | Gatilho | Mensagem ao usuário (pt-BR) |
|---|---|---|
| `UnknownLabel` | texto sem `DCC1` e sem formato de código conhecido | "Esta etiqueta não é do Diecast Collector." |
| `UnsupportedVersion` | prefixo `DCCx`, `x ≠ 1` | "Esta etiqueta foi criada por uma versão mais nova do aplicativo." |
| `MalformedPayload` | tipo inválido, UUID inválido, separador extra | "Etiqueta ilegível. Digite o código impresso." |
| `InvalidCode` | código digitado fora do formato | "Código não reconhecido. Confira os caracteres." |
| `NotFound` | UUID/código válido sem registro | "Nenhum registro corresponde a esta etiqueta." |
| `Archived` | registro existe e está arquivado | "Este registro está arquivado." |

`Archived` não é falha: abre a ficha com a situação (RN-08).

## 4. Legibilidade mínima (RN-04)

| Medida | Valor | Verificação |
|---|---|---|
| Lado impresso do QR | ≥ 20 mm | `FR-4012`: recusa com explicação |
| Módulo impresso | ≥ 0,33 mm a 300 dpi | teste de dimensões do PDF (T18) |
| Zona quieta | 4 módulos | layout reserva a margem |
| Leitor de referência | ML Kit on-device + leitor externo comum | T08, T09, SC-4004 |

## 5. Invariantes testáveis

1. Duas gerações do mesmo registro produzem o mesmo `DCC1` (T08).
2. O QR do exemplar decodificado nunca contém `R$`, vírgula decimal, nome de localização ou texto livre (SC-4007).
3. Mudar nome, fabricante, série, condição, valor ou `location_id` não altera o payload (T11, T12).
4. O código da localização é igual em dois processos e em dois aparelhos com o mesmo banco (FR-4003).
5. Nenhum código é reciclado depois de exclusão de registro: a leitura devolve `NotFound`, nunca outro registro (RN-11).
