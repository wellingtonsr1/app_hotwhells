# Research — Busca tolerante e remoção do OCR

**Data**: 2026-12-08 · **Plano**: [plan.md](./plan.md) · **Spec**: [spec.md](./spec.md)

## R-01 — Tokenização da consulta pelos mesmos separadores do índice

**Decisão**: dividir o termo digitado em sequências alfanuméricas (mesmo critério do
tokenizador do índice), descartar o que for vazio e emitir um prefixo por sequência,
justapostos por espaço: `F-150` → `f* 150*`; `GT-R` → `gt* r*`; `1:64` → `1* 64*`.

**Rationale**: o índice FTS já quebra `F-150` em `f` e `150`; a consulta atual removia o
hífen e virava um único prefixo `f150*`, que nunca casa. A justaposição é a conjunção
implícita do FTS4 no SQLite do Android (já usada e documentada no código), então todas as
partes precisam existir no item, sem exigir ordem.

**Alternativas consideradas**:

- Concatenar tudo e usar `NEAR`/frase: mais complexo, muda a semântica de vários termos e
  pode gerar falso-positivo; rejeitada para esta etapa.
- Trocar o tokenizador do índice: exigiria reconstruir a tabela e migrar dados; rejeitada.
- Busca `LIKE`: perde o índice e a meta de 300 ms; rejeitada.

## R-02 — Forma concatenada fica fora do escopo

**Decisão**: `F150`, `GTR` e `164` continuam sem correspondência nesta etapa; a limitação
está declarada na spec (SC-1908).

**Rationale**: o achado AF-06 e o pedido falam da grafia da embalagem (com separador).
Suportar a forma concatenada exigiria casar termos vizinhos (`f` + `150`) e aumentaria o
risco de falso-positivo; é candidata a etapa futura, com decisão própria.

## R-03 — Função única e testável

**Decisão**: extrair a preparação para uma função interna de `:core:data`
(`buildSearchMatch`), usada pelo repositório, com teste JVM dedicado. A suíte Robolectric
de `SearchRepositoryTest` cobre o efeito real no banco FTS.

**Rationale**: atende II.5 (um só ponto de verdade) e permite testar a tabela de exemplos
sem emulador, além de proteger contra divergência entre consulta e índice.

**Alternativas**: testar só via Robolectric (mais lento e menos direto para bordas) ou
duplicar a lógica no teste (não prova o código de produção).

## R-04 — Inventário de remoção do OCR

Sai:

- `core/data/.../recognition/MlKitTextProvider.kt`
- `core/data/.../recognition/PackagingTextParser.kt`
- binding `@TextRecognition` em `DatabaseModule.kt`
- anotação `TextRecognition` em `RecognitionQualifiers.kt`
- `implementation(libs.mlkit.text)` em `core/data/build.gradle.kts`
- `mlkit-text` e `mlkitText` em `gradle/libs.versions.toml`
- casos de teste exclusivos de OCR em `RecognitionProviderTest.kt`

Fica (com justificativa):

- `mlkit-barcode` e `MlKitBarcodeProvider`: reconhecimento em uso.
- `RecognitionSource.OCR`, o rótulo `recognition_source_ocr` e o ramo da folha de revisão:
  `recognition_result.source` é string e o mapper usa `valueOf`; remover o valor quebraria a
  leitura de registros históricos e exigiria migração de dados sem ganho funcional.
- `RecognitionInput.Image`: usado pelo código de barras.
- Textos que falam de “texto/embalagem” apenas no histórico — auditar os recursos visíveis e
  remover qualquer promessa de OCR alcançável (ex.: rótulo de origem só permanece para
  registros antigos).

**Rationale**: encerra o código órfão sem tocar em dados existentes nem no fluxo que
funciona. A exceção do enum é compatibilidade de leitura, não recurso prometido.

## R-05 — Medição de tamanho e evidência

**Decisão**: gerar `assembleRelease` antes e depois da remoção e registrar o tamanho do
`app-release.apk` em `docs/validacao.md`, junto do comando e da data. Não prometer redução
antes de medir.

**Rationale**: V.10 exige evidência real; o número depende de R8/shrink e do conteúdo do
ML Kit.

## R-06 — Regressão de busca

**Decisão**: manter `SearchRepositoryTest` e `SearchPerformanceTest`; acrescentar casos
`F-150`, `GT-R`, `1:64`, separadores repetidos e falso-positivo de parte única. Testes de
UI de busca existentes continuam como regressão de ponta a ponta.

**Rationale**: o risco declarado é regressão em acentos e prefixos; a suíte existente é o
melhor detector e não deve ser substituída por testes novos.

## R-07 — Sem alteração de dados

**Decisão**: nenhuma entidade, coluna, índice, migração ou `row_version` muda. O índice FTS
é reconstruído pelo mecanismo atual quando necessário; a correção só muda a string de
consulta.

## Pontos em aberto

Nenhum bloqueante. A decisão do OCR está registrada (remoção) e a limitação da forma
concatenada está declarada.
