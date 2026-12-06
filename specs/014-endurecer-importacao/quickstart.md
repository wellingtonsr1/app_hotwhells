# Quickstart — Endurecer a importação de planilhas XLSX (014)

Roteiro para provar, no app instalado, que o XLSX hostil (DTD, zip bomb, pacote inválido, estrutura
profunda) é recusado com mensagem acionável, que o arquivo legítimo continua aceito e que o CSV, o
banco e o backup não mudaram. O formato exato dos limites e das mensagens está nos
[contratos](./contracts/) e no [modelo de dados](./data-model.md); aqui ficam só os passos e os
resultados esperados.

---

## 1. Pré-requisitos

| Item | Valor |
|---|---|
| JDK | 17 |
| Android SDK | API 36 (`compileSdk`/`targetSdk`), aparelho/emulador API 26+ |
| Build | `./gradlew :app:assembleDebug` |
| Módulo do leitor | `core/data` (`data/importexport`) |
| Fonte do manual | `docs/manual/MANUAL_USUARIO_COMPLETO.md` (não editar nesta feature) |
| Dependências | nenhuma nova; `gradle/libs.versions.toml` inalterado |

Antes de começar, registre o hash do banco de um aparelho com coleção e o hash da fonte do manual:

```bash
./gradlew :app:installDebug
adb shell am start -n br.com.diecastcollector/.MainActivity
sha256sum docs/manual/MANUAL_USUARIO_COMPLETO.md
```

**Esperado**: nenhuma mudança no hash do manual durante a feature; o hash do banco é comparado
antes/depois de cada cenário de recusa.

---

## 2. Corpus de teste

Arquivos preparados fora do repositório (o conteúdo hostil não entra no git), com nomes neutros:

| Arquivo | Conteúdo |
|---|---|
| `legitimo.xlsx` | planilha de 100 linhas, `sharedStrings` + `inlineStr`, acentos e emoji |
| `legitimo-10000.xlsx` | 10.000 linhas válidas do contrato |
| `amp.xlsx` | célula com `&amp;` literal (`&amp;amp;` no XML) |
| `lt.xlsx` | célula com `&lt;` literal (`&amp;lt;` no XML) |
| `dtd-shared.xlsx` | DTD em `xl/sharedStrings.xml` |
| `dtd-unused.xlsx` | DTD em `docProps/core.xml` (parte não usada) |
| `dtd-rels.xlsx` | DTD em `xl/_rels/workbook.xml.rels` |
| `dtd-comment.xlsx` | `<!DOCTYPE` dentro de comentário XML |
| `entity-ext.xlsx` | entidade externa com `file:///.../sentinela` |
| `laughs.xlsx` | `billion laughs` pequeno |
| `depth.xlsx` | 257 níveis de aninhamento |
| `zip-bomb.xlsx` | 1 KB declarado que expande 40 MB |
| `entradas-513.xlsx` | 513 entradas |
| `grande-21mb.xlsx` | arquivo compactado de 21 MB |
| `quebrado.xlsx` | ZIP truncado |
| `falso.xlsx` | `.xls` binário renomeado para `.xlsx` |
| `macro.xlsm` | OOXML com `vbaProject.bin`, sem execução |
| `legitimo.csv` | CSV de 100 linhas (inalterado) |

**Esperado**: nenhuma sentinela de `entity-ext.xlsx` aparece em campo, pré-visualização, relatório,
mensagem ou log.

---

## 3. Roteiro manual no aparelho

### 3.1 XLSX legítimo continua aceito

1. Ajustes → **Importar planilha** → escolha `legitimo.xlsx`.

**Esperado**: a pré-visualização abre com os totais e as 20 primeiras linhas; nenhum erro; a
aplicação continua como hoje.

2. Repita com `legitimo-10000.xlsx`.

**Esperado**: 10.000 linhas válidas; sem recusa; tempo dentro de 10% do baseline (medir).

### 3.2 Texto decodificado uma vez

1. Importe `amp.xlsx` e confira a célula com `&amp;` literal.
2. Importe `lt.xlsx` e confira a célula com `&lt;` literal.

**Esperado**: `&amp;` continua `&amp;`; `&lt;` continua `&lt;`; `A & B` continua `A & B`;
`x < y` continua `x < y`; acentos e emoji idênticos ao arquivo.

### 3.3 DTD/entidade recusado antes do parse

1. Importe, um a um: `dtd-shared.xlsx`, `dtd-unused.xlsx`, `dtd-rels.xlsx`, `dtd-comment.xlsx`,
   `entity-ext.xlsx` e `laughs.xlsx`.

**Esperado**: cada um é recusado com `E011: pacote XLSX com DTD ou entidade não é aceito.`; nada é
importado; a sentinela externa não aparece; o botão **Fechar** devolve ao estado inicial e permite
escolher outro arquivo.

2. Importe um arquivo com a palavra `DOCTYPE` em uma célula.

**Esperado**: aceito; a palavra é preservada; nenhum erro.

### 3.4 Limites de descompactação e estrutura

1. Importe `entradas-513.xlsx`, `zip-bomb.xlsx`, `depth.xlsx` e `quebrado.xlsx`.

**Esperado**: `entradas-513.xlsx` e `zip-bomb.xlsx` → `E012: pacote XLSX acima do limite de
tamanho.`; `depth.xlsx` → `E014: planilha XLSX com estrutura inválida.`; `quebrado.xlsx` →
`E013: pacote XLSX inválido ou truncado.`; nenhum OOM/ANR; nenhum arquivo gravado.

2. Confira no aparelho que a memória não cresce com o `zip-bomb.xlsx` (seção 5).

### 3.5 Limite do arquivo compactado (só XLSX)

1. Importe `grande-21mb.xlsx`.

**Esperado**: `E012` antes de o arquivo ser lido inteiro; nenhum OOM; nada importado.

2. Importe `legitimo.csv` e um CSV de 2 GB (se houver).

**Esperado**: comportamento **idêntico** ao de antes da feature; o limite de 20 MB não se aplica ao
CSV; CSV grande continua como hoje (S-07).

### 3.6 `.xls`, `.xlsm` e formato inválido

1. Importe `falso.xlsx` (`.xls` binário renomeado).

**Esperado**: `E013: pacote XLSX inválido ou truncado.`

2. Importe `macro.xlsm`.

**Esperado**: aceito como planilha; macros ignoradas; nada executado; nenhuma permissão pedida.

### 3.7 Fluxo de recusa e nova escolha

1. Importe `dtd-shared.xlsx`; toque em **Fechar**; escolha `legitimo.xlsx`.

**Esperado**: a recusa não deixa o estado de carregamento preso; a nova escolha abre a
pré-visualização; nada da recusa vazou para a nova importação.

2. Repita em janela dividida (tablet/dobrável).

**Esperado**: a outra janela não é afetada; o estado da importação em andamento não é apagado.

---

## 4. Classes de janela, tema e acessibilidade

| Configuração | Como testar | Esperado |
|---|---|---|
| Compacta 360 × 640 | emulador de celular | cartão de erro, mensagem e **Fechar** sem corte ou sobreposição |
| Média 700 × 900 | redimensionar janela/tablet | mensagem legível; botão alcançável; sem rolagem horizontal |
| Expandida 900 × 800 | tablet/paisagem | mensagem centralizada; sem esticar a linha pela tela |
| Paisagem 640 × 360 | rotação | mensagem e botão alcançáveis; conteúdo rolável |
| Fonte 200% | Ajustes do sistema | mensagem quebra sem truncar; **Fechar** ≥ 48 dp; nada sob inset |
| Tema escuro | Ajustes do app | contraste ≥ 4.5:1; código e mensagem legíveis |
| TalkBack | leitor de tela | título, código, mensagem e **Fechar** anunciados na ordem visual |
| D-pad | teclado externo | foco visível; **Fechar** ativável |

---

## 5. Suíte automatizada

```bash
# 1. Leitor: limites, pacote, segurança, texto e profundidade
./gradlew :core:data:testDebugUnitTest \
  --tests '*XlsxLimitsTest*' \
  --tests '*XlsxPackageTest*' \
  --tests '*XlsxSecurityTest*' \
  --tests '*XlsxTextDecodingTest*' \
  --tests '*XlsxDepthTest*'

# 2. Entrada, limite de 20 MB e CSV preservado
./gradlew :app:testDebugUnitTest \
  --tests '*ImportSourceTest*' \
  --tests '*CsvImportPipelineTest*' \
  --tests '*CsvImportServiceTest*'

# 3. Regressão do leitor e do pipeline
./gradlew :core:data:testDebugUnitTest --tests '*XlsxReaderTest*' \
  --tests '*XlsxReaderRegressionTest*'
./gradlew :app:testDebugUnitTest

# 4. Segurança no aparelho, fluxo, acessibilidade e janela dividida
./gradlew :app:connectedDebugAndroidTest \
  --tests '*XlsxSecurityDeviceTest*' \
  --tests '*ImportFlowTest*' \
  --tests '*ImportAccessibilityTest*' \
  --tests '*MultiWindowTest*'

# 5. Regressão completa e lint
./gradlew :core:data:testDebugUnitTest :app:testDebugUnitTest \
  :app:connectedDebugAndroidTest :app:lintDebug
```

**Esperado**: tudo verde; nenhum teste removido, ignorado ou afrouxado; nenhuma falha nova em
relação ao baseline registrado em `docs/validacao.md`.

---

## 6. Medições

Registre em `docs/validacao.md` com data, aparelho e comando, sempre no aparelho de referência
(emulador `hw_test`, Android 16/API 36, x86_64, o mesmo do baseline):

| Medida | Como | Meta (provisória) |
|---|---|---|
| Pico de memória ao abrir XLSX | macrobenchmark/`dumpsys meminfo` antes/depois | ≤ 22 MB (20 MB compactado + 2 MB) |
| Pico de memória com `zip-bomb.xlsx` | `dumpsys meminfo` durante a recusa | não crescer com o conteúdo declarado |
| Tempo de recusa | `adb shell am start -W` + log de importação | ≤ 5 s no aparelho de referência |
| Importação legítima de 10.000 linhas | `ImportScaleTest`/macrobenchmark | dentro de 10% do tempo atual |
| Hash do banco antes/depois | `sha256sum` do arquivo do banco | idêntico em toda recusa |
| Hash da fonte do manual | `sha256sum docs/manual/MANUAL_USUARIO_COMPLETO.md` | idêntico ao início (se o manual não mudar) |
| Tamanho do APK | `assembleRelease` antes/depois | sem biblioteca nova; diferença só do código |
| Corpus legítimo | `XlsxReaderRegressionTest` | mesmo CSV de antes, exceto texto corrigido |

Nenhum número é declarado atendido sem a medição correspondente (V.8, V.9).

---

## 7. Critérios de saída

- [ ] `legitimo.xlsx` e `legitimo-10000.xlsx` continuam aceitos; 10.000 linhas dentro de 10%.
- [ ] `&amp;` e `&lt;` literais preservados; `A & B` e `x < y` idênticos; rich text e
      `xml:space` preservados.
- [ ] DTD/entidade em `sharedStrings`, parte não usada, `.rels`, comentário e CDATA → `E011`;
      sentinela externa ausente; palavra `DOCTYPE` em célula aceita.
- [ ] 513 entradas, 32 MB por entrada, 96 MB no total e `size` mentiroso → `E012`; exatamente no
      limite aceito; 257 níveis e XML malformado → `E014`; ZIP truncado/não ZIP → `E013`.
- [ ] Compactado de 21 MB → `E012` antes da leitura integral; pico ≤ 22 MB; CSV inalterado.
- [ ] `.xlsm` aceito com macro ignorada; `.xls` renomeado → `E013`; nenhuma permissão nova.
- [ ] Recusa atômica: hash do banco idêntico; nenhuma linha/entidade/auditoria/índice.
- [ ] Mensagem com código E011–E014, pt-BR, sem caminho/conteúdo; **Fechar** e nova escolha sem
      estado preso.
- [ ] Compacta/média/expandida, paisagem, fonte 200%, tema escuro, TalkBack/D-pad sem corte,
      sobreposição ou conteúdo inacessível.
- [ ] Suíte completa verde; `lintDebug` sem aviso novo; `git diff` sem esquema, migração,
      permissão, `applicationId`, nome, backup, dependência ou tela de negócio.
- [ ] Contrato 001 emendado, manual e inventário atualizados; evidências registradas.
