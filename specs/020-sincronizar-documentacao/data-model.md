# Data Model: Auditoria e sincronização da documentação e do manual

**Fase**: 1 (`/speckit-plan`) | **Data**: 2026-12-09
**Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md) · [research.md](./research.md)

Este modelo descreve **artefatos documentais**, não dados do colecionador. Nenhuma entidade
é persistida no aplicativo; todas vivem em Markdown versionado em `docs/` e `specs/`, e o
pacote de ajuda é derivado do manual no build.

---

## Entidades

### Tela

Unidade de interface auditada.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `id` | texto | sim | Padrão de rota vindo de `AppNavHost.kt` (ex.: `locations/{locationId}`). |
| `titulo` | texto | sim | Título exibido no cabeçalho, em pt-BR, idêntico ao app. |
| `tipo` | enum | sim | `aba`, `detalhe`, `formulario`, `subfluxo`, `central`. |
| `alcancavel` | booleano | sim | Verdadeiro quando o usuário chega à tela pela navegação normal. |
| `fonteManual` | referência | sim | Capítulo e âncora que descrevem a tela, ou `ausente`. |
| `topicoAjuda` | referência | sim | Tópico resolvido por `HelpResolver`, ou `nao_aplicavel` com decisão. |

**Regras**
- Toda tela com `alcancavel = true` aparece no inventário e na matriz de cobertura.
- `fonteManual = ausente` é achado, nunca cobertura presumida.
- `topicoAjuda` vazio sem decisão registrada é achado.

### Fluxo

Sequência de telas e ações que conclui uma tarefa.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `nome` | texto | sim | Nome da tarefa do usuário (ex.: “mover exemplar de localização”). |
| `telas` | lista de Tela | sim | Ordem real percorrida no app. |
| `capitulo` | referência | sim | Capítulo do manual que descreve o fluxo. |
| `passosVerificados` | inteiro | sim | Quantidade de passos reproduzidos com sucesso. |
| `passosTotais` | inteiro | sim | Quantidade de passos descritos. |

**Regra**: `passosVerificados = passosTotais` é condição para o fluxo ser considerado conforme.

### Artefato documental

Fonte consultada ou atualizada.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `caminho` | caminho | sim | Relativo à raiz do repositório. |
| `tipo` | enum | sim | `constituicao`, `spec`, `plano`, `adr`, `manual`, `indice`, `matriz`, `ajuda`, `relatorio`, `tecnico`. |
| `estado` | enum | sim | `vigente`, `historico`, `reescrito`. |
| `versaoOuData` | texto | sim | Versão declarada, data do carimbo ou data do relatório. |
| `autoridade` | enum | sim | `constituicao`, `requisito`, `descricao`, `evidencia`. |

**Regras**
- Constituição é somente leitura nesta feature (`autoridade = constituicao`).
- Artefato `historico` reescrito passa a `reescrito` e descreve o estado atual.
- Nenhum artefato pode contradizer a Constituição; contradição é achado bloqueante.

### Achado

Divergência ou confirmação identificada na auditoria.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `id` | texto | sim | `AD-001`, `AD-002`, … na ordem do relatório. |
| `telaOuFluxo` | referência | sim | Tela ou fluxo afetado. |
| `fonte` | referência | sim | Artefato e trecho onde a divergência aparece. |
| `classificacao` | enum | sim | `desatualizado`, `ausente`, `obsoleto`, `contraditorio`, `correto`. |
| `descricao` | texto | sim | O que a fonte afirma e o que o app faz. |
| `evidencia` | lista de Evidência | sim | No mínimo uma evidência por achado. |
| `impacto` | enum | sim | `alto`, `medio`, `baixo`. |
| `estadoFinal` | enum | sim | `corrigido`, `historico`, `pendente`. |
| `correcao` | texto | condicional | Obrigatório quando `estadoFinal = corrigido`. |
| `pendencia` | texto | condicional | Obrigatório quando `estadoFinal = pendente`. |

**Regras**
- Nenhum achado termina sem `estadoFinal`.
- `correto` também é registrado, para comprovar cobertura.
- Achado de produto (funcionalidade ausente) vira `pendente`, com impacto e condição de conclusão.

### Evidência

Prova que sustenta um achado.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `tipo` | enum | sim | `tela`, `captura`, `teste`, `codigo`, `documento`. |
| `referencia` | texto | sim | Caminho, comando ou identificador do teste. |
| `resultado` | texto | sim | O que foi observado (ex.: “título atual é Localizações”). |
| `data` | data | sim | Data da verificação. |

**Regra**: evidência de teste cita o comando executado e o resultado; não basta “testes passaram”.

### Tópico de ajuda

Conteúdo contextual derivado do manual.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `topicId` | texto | sim | Identificador gerado a partir do capítulo do manual. |
| `telaOrigem` | referência | sim | Padrão de rota que resolve para o tópico. |
| `elementosCitados` | lista de texto | sim | Rótulos de botões, campos e seções usados no texto. |
| `elementosExistentes` | lista de texto | sim | Rótulos conferidos na tela atual. |
| `estado` | enum | sim | `sincronizado`, `corrigido`, `nao_aplicavel`. |

**Regra**: `elementosCitados` deve ser subconjunto de `elementosExistentes` para o tópico
ser `sincronizado`; caso contrário, é corrigido no manual e regenerado.

### Captura

Imagem usada no manual.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `arquivo` | caminho | sim | Em `docs/manual/capturas/`. |
| `tela` | referência | sim | Tela mostrada. |
| `estado` | enum | sim | `mantida_validada`, `refeita`, `removida`. |
| `textoAlternativo` | texto | sim | Descrição da ação ou do estado mostrado. |
| `motivo` | texto | condicional | Obrigatório quando `refeita` ou `removida`. |

**Regra**: captura de tela alterada não pode permanecer `mantida_validada`.

### Pendência

Achado não corrigido nesta entrega.

| Campo | Tipo | Obrigatório | Regra |
|---|---|---|---|
| `id` | texto | sim | Referencia o achado de origem. |
| `motivo` | texto | sim | Por que não foi corrigido agora. |
| `impacto` | enum | sim | `alto`, `medio`, `baixo`. |
| `condicaoConclusao` | texto | sim | O que precisa acontecer para encerrar. |
| `responsavel` | texto | sim | Papel responsável (produto, engenharia, documentação). |

**Regra**: pendência de produto não é corrigida silenciosamente nesta feature.

---

## Relacionamentos

```text
Tela 1 ── N Fluxo
Tela 1 ── N Achado
Achado 1 ── N Evidência
Tela 1 ── 1 Tópico de ajuda (ou decisão de não aplicável)
Tela 1 ── N Captura
Achado 1 ── 0..1 Pendência (quando estadoFinal = pendente)
Artefato 1 ── N Achado (fonte do achado)
```

## Transições de estado

**Achado**

```text
identificado → classificado → corrigido
                            ↘ pendente → corrigido
                            ↘ historico
```

**Artefato**

```text
vigente → reescrito        (documento histórico atualizado ao estado atual)
vigente → vigente          (conferido sem alteração)
```

**Tópico de ajuda**

```text
corrigido → sincronizado   (após regeneração e conferência no app)
```

## Regras de validação derivadas da spec

- FR-001: toda Tela alcançável tem entrada no inventário.
- FR-003: Achado distingue requisito não implementado de descrição desatualizada.
- FR-007: Captura de tela alterada é `refeita`.
- FR-009/FR-010: Tópico cobre apenas elementos existentes; ausência tem decisão.
- FR-012: Artefato de requisito não muda de conteúdo sem registro de governança.
- FR-013: Relatório contém todos os Achados com Evidência e Pendência.
- FR-021: Artefato histórico termina como `reescrito`, não como duas versões.
