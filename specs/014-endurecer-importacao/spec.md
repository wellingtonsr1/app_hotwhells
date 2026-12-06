# Feature Specification: Endurecer a importação de planilhas XLSX

**Feature Branch**: `014-endurecer-importacao`

**Created**: 2026-12-04

**Status**: Implementado — 2026-12-05 (evidências em [`docs/validacao.md`](../../docs/validacao.md) §13; tarefas em [`tasks.md`](./tasks.md) concluídas)

**Input**: User description: "Criar a spec 014-endurecer-importacao a partir do achado AF-01 no relatório de auditoria — endurecer a leitura de XLSX contra XXE, zip bomb e duplo unescape, sem quebrar arquivos legítimos, sem alterar esquema, backup, dependências ou funcionamento offline."

**Constituição aplicável**: `.specify/memory/constitution.md` v1.3.0 — Art. I.6/I.9/I.10 (sem perda silenciosa, desconhecido é `NULL`, migração não destrutiva), II.2/II.4/II.5 (regra no domínio/serviço, acesso a dados isolado, ponto único de verdade), III.3/III.4/III.8/III.10/III.11 (validação também no servidor, proteção contra upload malicioso, sem segredo em erro, dependências verificadas, nenhum controle desabilitado), IV.4 (feedback explícito de falha), V.1/V.2/V.4/V.6/V.7/V.8/V.9 (prova por teste, pirâmide de testes, sem afrouxar teste, erro tipado, log correlacionável, desempenho medido, metas quantificadas), VI.1/VI.7/VI.10 (autossuficiência, exportação íntegra, offline), VII.2/VII.5/VII.14 (classes de janela, sem conteúdo inacessível, teste de regressão), R.5/R.8/R.13/R.14/R.16 (dependência registrada, migração não destrutiva, memória monitorada, stack fixada, sem decisão discricionária).

> **Âmbito desta especificação**: correção de segurança e confiabilidade na **leitura de arquivos `.xlsx`**, rastreada como achado **AF-01** em [`docs/auditoria-geral-2026-12-04.md`](../../docs/auditoria-geral-2026-12-04.md). Nenhum requisito cria tela, rota, funcionalidade de produto, dependência ou migração de dados. Nenhum requisito altera o formato do pacote de backup, o `applicationId`, a identidade visual ou a taxonomia de catálogo. O comportamento de arquivos **CSV** não muda.

## Clarifications

### Session 2026-12-04

- Q: Quando o usuário escolhe um arquivo para importar, o aplicativo deve limitar também o tamanho do arquivo compactado (não apenas o conteúdo descompactado) e esse limite vale só para XLSX ou também para CSV? → A: Só XLSX, com limite de 20 MB no arquivo compactado e leitura em fluxo; o CSV permanece exatamente como hoje.

## Contexto

### O que existe hoje (verificado no código em 2026-12-04)

| Área | Situação real | Evidência |
|---|---|---|
| Descompactação | Cada entrada do ZIP é lida **inteira** para memória, sem limite de tamanho nem de quantidade: `result[entry.name] = zip.readBytes()` | `core/data/src/main/kotlin/br/com/diecastcollector/data/importexport/XlsxReader.kt` (`readEntries`, linhas 44–52) |
| Entrada do arquivo | O arquivo escolhido é lido **inteiro** para memória antes de qualquer limite: `openInputStream(source)?.use { it.readBytes() }`; o tipo só é decidido depois, pela assinatura ZIP ou pelo MIME | `app/src/main/java/br/com/diecastcollector/feature/transfer/TransferIo.kt` (`readImportText`) |
| Parser XML | `DocumentBuilderFactory.newInstance()` recebe apenas `isNamespaceAware = false`; **não** desabilita DTD, entidades externas, entidades de parâmetro nem expansão de referências | `XlsxReader.kt` (`newDocument`, linhas 126–129) |
| Texto de célula | O texto do DOM (`textContent`) passa por **nova** substituição manual de `&lt;`, `&gt;`, `&quot;`, `&apos;` e `&amp;` — ou seja, **duplo unescape** | `XlsxReader.kt` (`unescapeXml`, linhas 166–172; usos nas linhas 64 e 91) |
| Fluxo de importação | O leitor entrega um CSV em texto para o pipeline existente; a pré-visualização e a gravação são atômicas por lote (`withTransaction`) | `XlsxReader.kt` (`toCsvText`); `CsvImportService.kt` (linha 80) |
| Contrato | O contrato de importação vigente fixa 30 colunas, até 10.000 linhas e 20 MB para CSV/XLSX | `specs/001-diecast-collector/contracts/import-format.md` |
| Erros atuais | E001–E010 cobrem formato, valores, localização, série, coleção e aquisição; nenhum código cobre pacote inseguro ou acima do limite | `CsvImportPipeline.kt`, `CsvImportService.kt` |
| Testes atuais | `XlsxReaderTest` cobre leitura de planilha, abas adicionais e erros básicos; **não** há teste de DTD/entidade, de limite de descompactação nem de duplo unescape | `core/data/src/test/kotlin/.../importexport/XlsxReaderTest.kt` |
| Dependências | A leitura usa apenas APIs da plataforma (`java.util.zip`, `javax.xml.parsers`); nenhuma biblioteca de XLSX | `core/data/build.gradle.kts` |
| Permissões/rede | Nenhuma permissão de rede; o arquivo chega pelo seletor de documentos (SAF) | `AndroidManifest.xml`; `ImportScreen.kt` |

### Conclusão do diagnóstico

1. **A leitura aceita um pacote hostil como se fosse uma planilha.** Sem limite de descompactação, um arquivo pequeno pode expandir para centenas de megabytes ou milhares de entradas e derrubar o app por falta de memória — o pior defeito para quem está importando o acervo.
2. **O parser está aberto a DTD e entidades.** A configuração padrão permite declarar entidades e, dependendo do parser do aparelho, resolver recursos externos. A leitura de um arquivo escolhido pelo usuário não pode, em nenhuma circunstância, buscar outro arquivo.
3. **O texto é decodificado duas vezes.** O DOM já resolve `&amp;`; a substituição manual transforma um `&amp;` literal em `&` e corrompe nomes de série, coleção e observações — perda silenciosa de dado (Art. I.6).
4. **A falha não é explicada de forma específica.** O usuário precisa saber que o arquivo foi recusado por segurança/limite e que nada foi importado, sem caminho interno nem detalhe técnico (III.8, IV.4).
5. **O arquivo é lido inteiro antes de qualquer limite.** Mesmo com o `XlsxReader` endurecido, `TransferIo.readImportText` carrega o arquivo compactado completo em memória e só depois decide se é XLSX. Um arquivo de 2 GB derruba o app antes da proteção — o limite precisa começar na entrada, não só na descompactação.

## Objetivos e escopo

**Objetivos**

1. Recusar pacotes acima de limites explícitos do arquivo compactado (20 MB) e da descompactação (entradas, bytes por entrada e bytes totais), com verificação durante a leitura e não apenas no tamanho declarado.
2. Recusar qualquer parte XML que declare DTD ou entidade, antes de o parser interpretá-la, e endurecer o parser como defesa em profundidade.
3. Garantir que nenhum recurso externo (arquivo, rede ou URI) seja resolvido durante a importação.
4. Decodificar o texto da célula **uma única vez** e preservar exatamente o que o usuário digitou.
5. Entregar erro tipado em pt-BR para cada recusa, sem importar nada e sem alterar os dados já existentes.

**Dentro do escopo**

- `XlsxReader` e a entrada da importação (`TransferIo.readImportText`): leitura limitada do arquivo, leitura de entradas, parser XML, decodificação de texto e erros.
- `CsvImportPipeline`/`CsvImportService`: códigos E011–E014 e mensagem associada, sem mudar o comportamento de E001–E010.
- `ImportViewModel`/`ImportScreen`: apresentação do erro e possibilidade de escolher outro arquivo, sem estado de carregamento preso.
- Fixtures de teste: pacotes legítimos (Excel, Google Sheets, LibreOffice) e pacotes hostis (DTD, entidade externa, entidade de parâmetro, "bomba", entradas demais, XML malformado, texto com `&amp;` literal).
- Contrato de importação, manual do usuário e inventário de ajuda, com a descrição dos códigos novos e dos limites.

**Fora do escopo**

- Arquivos CSV (o leitor de CSV não descompacta nem interpreta XML).
- Formatos diferentes de OOXML (`.xls` binário, `.ods`, `.csv` compactado).
- Planilhas protegidas por senha ou criptografadas — continuam não suportadas, com o erro atual.
- Executar macros ou qualquer conteúdo executável: o leitor aceita `.xlsm` como dados, ignora as macros e nada executa (D-17).
- Alterar o contrato de 30 colunas, o limite de 10.000 linhas, o fluxo de pré-visualização ou a atomicidade do lote.
- `PdfReportWriter`, `AppLogger`, `toFtsMatch`, OCR de cartela e demais itens de médio prazo (registrados em `specs/008-estabilizar-fluxos-criticos/spec.md` §Itens registrados para depois).
- Migração de esquema, formato/versão do pacote de backup, `applicationId` ou identidade visual.

## Decisões e suposições

| ID | Decisão | Justificativa |
|---|---|---|
| D-01 | Antes de qualquer parse, **cada parte XML é inspecionada por texto** e recusada se contiver `<!DOCTYPE` ou `<!ENTITY` (comparação sem diferenciar caixa e ignorando espaços internos), com o código E011 | A inspeção por texto não depende de o parser do aparelho suportar features de segurança; é a garantia portátil entre API 26 e 36. A inspeção ocorre em bytes, antes de o XML ser interpretado, então nenhuma entidade é resolvida |
| D-02 | O parser é configurado para proibir DTD, entidades externas e expansão de referências, como **defesa em profundidade**; feature não suportada pela plataforma não enfraquece D-01 e MUST NOT ser motivo para aceitar o arquivo | Reduz a superfície mesmo se a inspeção falhar; a garantia normativa continua sendo a inspeção. Alternativa rejeitada: depender só de features, porque o parser varia entre aparelhos e versões |
| D-03 | Limites (valores iniciais): **512 entradas**, **32 MB por entrada** e **96 MB no total descompactado**. Acima de qualquer limite → E012 | 96 MB cobre com folga uma planilha de 10.000 linhas (o contrato limita o CSV a 20 MB), 32 MB cobre a maior parte de sheet/sharedStrings e 512 entradas cobrem os pacotes reais (Excel típico tem dezenas). Os valores MUST ser confirmados por medição antes de a feature ser declarada concluída; ajuste exige emenda a esta spec |
| D-04 | O limite é verificado **durante a leitura em fluxo** (contador de bytes e entradas), e também no tamanho declarado quando ele existir; tamanho declarado ausente, negativo ou mentiroso MUST NOT permitir ultrapassar o limite | O ZIP pode declarar tamanho errado ou `-1`; só o contador durante a leitura é confiável. Verificar o declarado antes evita esforço desnecessário, mas não é a garantia |
| D-05 | O pacote **não é extraído para disco**; nomes de entrada são usados apenas como chaves em memória | Sem extração não há path traversal nem arquivo residual; a única memória envolvida é a das partes necessárias, já limitada por D-03 |
| D-06 | O texto da célula é usado **como o parser o entrega**, sem substituição manual de entidades; `&amp;` literal (cinco caracteres) MUST permanecer `&amp;` | O DOM já decodifica uma vez. A segunda substituição corrompe textos legítimos e é perda silenciosa de dado (Art. I.6). Alternativa rejeitada: manter a substituição só para `&lt;`/`&gt;`, porque continua corrompendo o literal `&amp;lt;` |
| D-07 | Códigos novos: **E011** pacote inseguro (DTD/entidade), **E012** limites excedidos, **E013** pacote inválido/truncado, **E014** XML malformado ou profundidade excessiva. E001–E010 permanecem exatamente como estão | Mensagem acionável e correlacionável (V.6/V.7) sem renumerar o que o usuário e os testes já conhecem. O código é estável e não expõe caminho interno |
| D-08 | A recusa é **atômica**: nenhuma linha, entidade auxiliar, aquisição, trilha de auditoria ou item de índice é gravado; o banco permanece byte a byte como estava | Importação parcial é perda silenciosa (I.6). O fluxo atual já grava em uma transação; a recusa acontece antes de a transação começar |
| D-09 | Arquivos legítimos de Excel, Google Sheets e LibreOffice MUST continuar sendo lidos; `sharedStrings`, `inlineStr`, rich text (`<r><t>`) e `xml:space="preserve"` MUST ser preservados | Endurecer não pode quebrar o uso real. O corpus de teste é o contrato de não regressão |
| D-10 | Nenhuma dependência nova; a leitura continua com APIs da plataforma. Nenhuma permissão nova, nenhuma chamada de rede, nenhuma telemetria | R.4/R.5/R.14 e o princípio offline (VI.10). Uma biblioteca de XLSX aumentaria APK e superfície sem necessidade |
| D-11 | Os limites são uma **política central** do leitor, verificável em teste com valores reduzidos, sem criar arquivo gigante no repositório | Permite provar E012 com fixture pequena e mantém o repositório leve. Os valores de produção são os de D-03; os de teste são explícitos no teste |
| D-12 | Profundidade máxima de aninhamento XML: **256**. Acima → E014 | Planilhas reais têm profundidade pequena (dezenas); o limite protege contra aninhamento artificial sem rejeitar arquivo legítimo |
| D-13 | A leitura de XML aceita **UTF-8 com BOM opcional**; nenhuma outra codificação é presumida | OOXML declara UTF-8; aceitar BOM evita recusar arquivo legítimo de algumas ferramentas, sem abrir caminho para conteúdo ambíguo |
| D-14 | O arquivo **XLSX compactado** tem limite próprio de **20 MB**, verificado **antes** de carregar o arquivo inteiro; acima → E012. O limite do CSV não muda | Fecha o caminho que lê o arquivo inteiro antes do limite (AF-01) e respeita o escopo (CSV inalterado). 20 MB é o limite do contrato para o arquivo; acima disso não é uma planilha de 10.000 linhas razoável |
| D-15 | São inspecionadas **todas as entradas cujo nome termina em `.xml` ou `.rels`**, inclusive as não usadas pela primeira aba | Uma parte não usada hoje pode ser lida amanhã; a inspeção é barata e fecha a superfície. Alternativa rejeitada: inspecionar só as partes usadas, que deixaria uma parte com DTD passar |
| D-16 | A ordem de verificação é: **(1) tamanho do arquivo compactado; (2) entradas e limites descompactados; (3) DTD/entidade; (4) parse/estrutura**. Pacote com mais de uma violação recebe o código da primeira que falhar | Verificações baratas primeiro e nenhuma descompactação de bomba para descobrir DTD; torna o código determinístico e testável |
| D-17 | Arquivo **`.xlsm`** (OOXML com macros) é aceito como planilha e as macros são **ignoradas**; nenhum conteúdo executável é executado | O leitor só interpreta XML de dados; não há execução de macro. Rejeitar quebraria usuários que exportam `.xlsm`; aceitar mantém o comportamento atual sem aumentar a superfície |
| D-18 | A inspeção é **fail closed**: qualquer ocorrência do token de declaração em parte XML, inclusive dentro de comentário ou CDATA, recusa o pacote com E011 | Inspecionar comentários exigiria parse (contrariando D-01). Arquivo legítimo não contém `<!DOCTYPE`/`<!ENTITY` em comentário; recusar é mais seguro e determinístico |
| D-19 | O limite do CSV (arquivo grande/leitura integral) **não é alterado** nesta feature; fica registrado como **S-07** para spec própria | Respeita FR-1223 e o escopo aprovado; o risco de CSV grande é real, mas tratá-lo aqui mudaria o comportamento prometido |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Importar planilha legítima sem perder nenhum caractere (Priority: P1)

O colecionador exporta a planilha no Excel, no Google Sheets ou no LibreOffice, com acentos, `&`, `<`, `>`, aspas, emoji e nomes de série/coleção que contêm `&amp;` literal. Importa o arquivo e confere que cada texto chega exatamente como foi digitado — inclusive o `&amp;` literal, que antes virava `&`.

**Why this priority**: endurecer não pode quebrar o uso real; e o duplo unescape é perda silenciosa de dado (Art. I.6), o defeito mais grave que a constituição reconhece. É a primeira prova de que a correção é segura.

**Independent Test**: importar um corpus de três arquivos legítimos (Excel, Google Sheets, LibreOffice) e comparar, campo a campo, o texto recuperado no banco com o texto esperado; repetir com um arquivo que contém `&amp;` literal, `&lt;` literal, `<`, `>`, `"`, `'`, acentos e emoji.

**Acceptance Scenarios**:

1. **Given** uma planilha legítima com as 30 colunas preenchidas, **When** o usuário confirma a importação, **Then** todas as linhas são importadas como hoje, e cada texto é idêntico ao do arquivo, sem perda de caractere.
2. **Given** uma célula com o texto literal `&amp;` (cinco caracteres), **When** a planilha é lida, **Then** o valor gravado é `&amp;`, e não `&`, em modelo, série, coleção, observações e qualquer outro campo textual.
3. **Given** uma célula com `A & B`, `x < y` e `aspas "duplas"`, **When** a planilha é lida, **Then** o valor gravado é exatamente `A & B`, `x < y` e `aspas "duplas"`.
4. **Given** `sharedStrings` com rich text em vários `<t>` e `xml:space="preserve"`, **When** a planilha é lida, **Then** os trechos são concatenados na ordem do documento e os espaços das pontas são preservados.
5. **Given** uma célula `inlineStr`, **When** a planilha é lida, **Then** o texto é o mesmo de uma célula `sharedStrings` equivalente.

---

### User Story 2 - Recusar planilha que tenta ler outro arquivo (Priority: P1)

O colecionador recebe de terceiro uma planilha "complementar" e a importa. O arquivo contém uma declaração de entidade apontando para um arquivo do aparelho. O app recusa o pacote com mensagem clara e nada é lido, gravado ou exibido do arquivo externo — nem no relatório de erro.

**Why this priority**: a leitura de um arquivo escolhido pelo usuário nunca pode buscar outro arquivo (III.4/III.8). É a falha de segurança do achado AF-01.

**Independent Test**: importar um XLSX com `<!DOCTYPE` e entidade externa apontando para um arquivo de teste com sentinela; verificar a recusa (E011), a ausência da sentinela em qualquer texto importado, no relatório e na mensagem, e a ausência de alteração no banco.

**Acceptance Scenarios**:

1. **Given** um XLSX com `<!DOCTYPE ... [<!ENTITY xxe SYSTEM "file:///...">]>` em qualquer parte XML, **When** o usuário confirma a importação, **Then** o arquivo é recusado com E011, nenhuma entidade é resolvida e o banco permanece como estava.
2. **Given** o mesmo arquivo com a entidade usada em uma célula, **When** a importação é recusada, **Then** o conteúdo do arquivo externo não aparece em nenhum campo, no relatório de erros, na pré-visualização, na mensagem ou no log.
3. **Given** um XLSX com entidade de parâmetro ou com expansão recursiva ("billion laughs"), **When** o arquivo é lido, **Then** é recusado com E011 antes de qualquer expansão, sem consumo crescente de memória.
4. **Given** um XLSX sem DTD e sem entidade, **When** o arquivo é lido, **Then** é aceito normalmente e nenhuma parte é recusada por engano.
5. **Given** um XLSX com a palavra `DOCTYPE` apenas como texto de célula (não como declaração), **When** o arquivo é lido, **Then** o texto é preservado e o arquivo é aceito — a inspeção reconhece a declaração, não a palavra solta.

---

### User Story 3 - Recusar planilha "bomba" sem travar nem faltar memória (Priority: P1)

O colecionador baixa uma planilha de aparência pequena, mas que se expande para centenas de megabytes (ou tem milhares de entradas). Ao importar, o app recusa o pacote com mensagem clara, continua respondendo e não fecha por falta de memória. Nada é importado.

**Why this priority**: o app não pode cair por causa de um arquivo — é falha de estabilidade (R.13) e de confiança do colecionador, que está no meio da importação do acervo.

**Independent Test**: importar um pacote com uma entrada que se expande além do limite, um pacote com entradas acima do limite e um pacote com tamanho declarado mentiroso; verificar E012, ausência de OOM/ANR, resposta da interface, banco inalterado e memória de pico medida.

**Acceptance Scenarios**:

1. **Given** um XLSX cuja soma descompactada passa de 96 MB, **When** o usuário importa, **Then** o app recusa com E012 antes de carregar o conteúdo excedente e a interface continua respondendo.
2. **Given** um XLSX com mais de 512 entradas, **When** o usuário importa, **Then** o app recusa com E012 sem ler todas as entradas.
3. **Given** um XLSX com uma única entrada acima de 32 MB, **When** o usuário importa, **Then** o app recusa com E012 sem manter a entrada inteira em memória.
4. **Given** um XLSX com tamanho declarado menor que o real, **When** o usuário importa, **Then** o contador durante a leitura ainda recusa com E012 ao ultrapassar o limite.
5. **Given** um XLSX truncado ou que não é ZIP, **When** o usuário importa, **Then** o app recusa com E013 e nada é gravado.
6. **Given** uma planilha legítima de 10.000 linhas, **When** o usuário importa, **Then** ela é aceita dentro dos limites e o tempo não degrada além da tolerância medida.

---

### User Story 4 - Entender a recusa e escolher outro arquivo (Priority: P2)

Ao ter o arquivo recusado, o usuário lê uma mensagem em pt-BR que diz o motivo (pacote inseguro, acima do limite, inválido) e o que fazer, sem termos técnicos, sem caminho interno e sem detalhe do conteúdo. A tela volta ao estado inicial, sem carregamento preso, e ele pode escolher outro arquivo imediatamente.

**Why this priority**: recusar sem explicar é quase tão ruim quanto aceitar; e estado de carregamento preso é falha de estabilidade percebida (IV.4).

**Independent Test**: forçar cada código E011–E014 e conferir mensagem, ausência de termos internos, retorno ao estado inicial e nova seleção de arquivo.

**Acceptance Scenarios**:

1. **Given** um arquivo recusado por DTD/entidade, **When** a mensagem aparece, **Then** ela está em pt-BR, diz que o pacote não é seguro e orienta escolher outro arquivo, sem caminho, hash ou nome de parte interna.
2. **Given** um arquivo recusado por limite, **When** a mensagem aparece, **Then** ela diz que o arquivo é grande demais para importar e orienta dividir a planilha, sem revelar o valor exato do limite interno.
3. **Given** qualquer recusa, **When** o usuário fecha a mensagem, **Then** a tela está no estado inicial, nenhum indicador de carregamento permanece e escolher outro arquivo funciona.
4. **Given** uma recusa, **When** o usuário abre o relatório de erros, **Then** há uma única entrada com o código e a mensagem, sem conteúdo do arquivo e sem caminho interno.

---

### Edge Cases

- **Zip com entrada de diretório**: entradas de diretório continuam ignoradas e não contam como linha; entram na contagem de entradas para o limite.
- **Zip com entradas duplicadas com o mesmo nome**: continua valendo a última lida, como hoje; a contagem de entradas considera todas.
- **Zip com nome de entrada contendo `..` ou `/`**: nenhum arquivo é gravado, então não há path traversal; o nome é apenas chave em memória.
- **Zip com comentário, extra field ou entrada vazia**: aceito; entrada vazia não consome memória relevante.
- **XML com BOM UTF-8**: aceito (D-13).
- **XML com declaração XML ausente**: aceito, como hoje.
- **XML com CDATA**: o texto é lido como o parser entrega; CDATA não é tratado como entidade.
- **XML com `&amp;` literal**: preservado (D-06).
- **XML com entidade declarada em minúsculas/espaçadas** (`<! doctype`, `<!ENTITY` com espaços): recusado (D-01).
- **XML com a palavra `DOCTYPE` em texto de célula**: aceito; a inspeção reconhece declaração, não palavra solta.
- **Zip com tamanho declarado `-1`**: o contador durante a leitura continua valendo (D-04).
- **Zip com entrada que declara 1 KB e expande 40 MB**: recusado durante a leitura, sem carregar os 40 MB.
- **Arquivo XLSX compactado de 21 MB**: recusado com E012 antes de o arquivo inteiro ser lido (D-14).
- **Arquivo XLSX compactado de 2 GB**: recusado sem carregar o arquivo inteiro, com pico de memória ≤ 22 MB (D-14, NFR-1211).
- **Arquivo `.xlsm` com macro**: aceito como planilha, macro ignorada e nada executado (D-17).
- **DTD em parte não usada (`docProps/core.xml`) ou em `.rels`**: recusado com E011 (D-15).
- **`<!DOCTYPE` dentro de comentário XML ou CDATA**: recusado com E011, por inspeção fail closed (D-18).
- **Pacote que viola limite e DTD ao mesmo tempo**: recusado com o código da primeira verificação (E012, D-16).
- **CSV de 2 GB**: comportamento atual inalterado, fora do escopo desta feature (S-07).
- **Arquivo com 513 entradas**: recusado (D-03).
- **Arquivo com 96 MB exatos**: aceito; o limite é ultrapassado apenas acima dele.
- **Arquivo com 32 MB exatos em uma entrada**: aceito; acima é recusado.
- **Arquivo com XML de 257 níveis**: recusado com E014 (D-12).
- **Planilha protegida por senha/criptografada**: continua sem suporte, com erro claro, sem entrar no parser.
- **Planilha `.xls` binária renomeada para `.xlsx`**: recusada com E013, sem tentar interpretar.
- **Processo encerrado durante a recusa**: nada foi gravado; reabrir o app mostra a coleção intacta.
- **Duas importações simultâneas**: a política atual de trabalho único continua; a recusa de uma não apaga o resultado da outra.
- **Fonte ampliada em 200% e janela compacta**: a mensagem de recusa continua legível e o botão de escolher outro arquivo alcançável (IV.6, VII.5).
- **Tema claro e escuro**: a mensagem de recusa mantém contraste ≥ 4.5:1.

## Requirements *(mandatory)*

> Numeração a partir de FR-1201 para não colidir com as especificações 001–013 (a 007 usa a faixa 500, a 008 a faixa 600, a 009 a 700, a 010 a 800, a 011 a 900, a 012 a 1000 e a 013 a 2000).

### Functional Requirements

Os requisitos estão agrupados por área de comportamento; cada código é estável e rastreável na matriz.

#### Limites de descompactação

- **FR-1201**: O leitor MUST recusar o pacote cuja contagem de entradas ultrapasse **512**, cujo conteúdo descompactado de qualquer entrada ultrapasse **32 MB** ou cujo total descompactado ultrapasse **96 MB** (D-03), antes da pré-visualização e antes de qualquer gravação.
- **FR-1202**: O limite MUST ser verificado durante a leitura, byte a byte e entrada a entrada; tamanho declarado ausente, negativo ou incorreto MUST NOT permitir ultrapassar o limite (D-04).
- **FR-1203**: O leitor MUST NOT manter em memória mais do que o limite por entrada acrescido de uma margem fixa de processo; nenhuma entrada MUST ser lida até o fim depois de ultrapassar o limite.
- **FR-1204**: O leitor MUST NOT extrair entradas para disco; nomes de entrada MUST NOT ser usados como caminho de arquivo (D-05).
- **FR-1205**: Pacote que não seja ZIP válido, truncado ou com entrada corrompida MUST ser recusado com código próprio (D-07), sem exceção não tratada.

#### Endurecimento de XML

- **FR-1206**: Toda parte XML MUST ser inspecionada por texto antes do parse; se contiver declaração `DOCTYPE` ou `ENTITY` (sem diferenciar caixa e tolerando espaços internos), o pacote MUST ser recusado com **E011** antes de qualquer interpretação (D-01).
- **FR-1207**: O parser XML MUST ser configurado para proibir DTD, entidades externas, entidades de parâmetro e expansão de referências, como defesa em profundidade; feature não suportada pela plataforma MUST NOT enfraquecer FR-1206 nem servir de justificativa para aceitar o arquivo (D-02).
- **FR-1208**: Nenhum recurso externo — arquivo, rede ou URI — MUST ser resolvido durante a leitura; nenhuma entidade MUST ser expandida. Conteúdo de arquivo externo MUST NOT aparecer em campo importado, pré-visualização, relatório, mensagem ou log (III.4, III.8).
- **FR-1209**: A inspeção MUST distinguir **declaração** de DTD/entidade da **palavra** `DOCTYPE`/`ENTITY` usada como texto de célula; esta última MUST ser preservada e o arquivo aceito.
- **FR-1210**: O XML MUST ser interpretado como UTF-8, com BOM opcional; profundidade de aninhamento acima de **256** MUST ser recusada com **E014** (D-12, D-13).
- **FR-1211**: XML malformado MUST ser recusado com **E014**, com mensagem em pt-BR que não exponha caminho, parte interna, hash ou trecho do conteúdo (III.8, V.6).

#### Decodificação de texto

- **FR-1212**: O texto da célula MUST ser usado exatamente como o parser o entrega; nenhuma substituição manual de `&lt;`, `&gt;`, `&quot;`, `&apos;` ou `&amp;` MUST ocorrer depois do parse (D-06).
- **FR-1213**: Texto literal `&amp;` (cinco caracteres) MUST permanecer `&amp;`; texto com `&`, `<`, `>`, `"`, `'`, acentos e emoji MUST chegar ao banco idêntico ao original.
- **FR-1214**: `sharedStrings`, `inlineStr`, rich text com múltiplos `<t>` e `xml:space="preserve"` MUST ser concatenados na ordem do documento, preservando os espaços das pontas (D-09).
- **FR-1215**: A leitura de arquivos legítimos de Excel, Google Sheets e LibreOffice MUST produzir o mesmo resultado do leitor anterior, excluindo-se apenas a correção do duplo unescape.

#### Erro, privacidade e experiência

- **FR-1216**: Cada recusa MUST ter código estável e mensagem em pt-BR acionável: **E011** pacote inseguro, **E012** limites excedidos, **E013** pacote inválido/truncado, **E014** XML malformado/profundo (D-07); E001–E010 MUST permanecer inalterados.
- **FR-1217**: A mensagem MUST NOT conter caminho de arquivo, nome de parte interna, hash, conteúdo da planilha ou detalhe de implementação; o relatório de erros MUST conter uma única entrada por recusa, com código e linha quando aplicável (III.8, IV.4).
- **FR-1218**: Após a recusa, a tela MUST voltar ao estado inicial, MUST encerrar qualquer indicador de carregamento e MUST permitir escolher outro arquivo imediatamente; nenhum estado de erro MUST impedir nova tentativa.
- **FR-1219**: A recusa MUST ser atômica: nenhuma linha, entidade auxiliar, aquisição, localização, série, coleção, marca, veículo real, cor secundária, trilha de auditoria ou item de índice MUST ser gravado; o banco MUST permanecer byte a byte como estava (D-08, Art. I.6).
- **FR-1220**: Nenhuma informação do arquivo recusado MUST ser enviada para fora do aparelho; nenhuma permissão, serviço ou telemetria nova MUST ser usada (VI.10, III.7, R.9).

#### Preservação, compatibilidade e documentação

- **FR-1221**: A feature MUST NOT alterar esquema Room, migração, tabela, coluna, `applicationId`, `app_name` ou formato/versão do pacote de backup (Art. I.10, R.8, IP.4).
- **FR-1222**: A feature MUST NOT adicionar dependência, permissão, serviço externo ou chamada de rede (R.4, R.5, R.14).
- **FR-1223**: O contrato de importação (30 colunas, 10.000 linhas, 20 MB) MUST permanecer o mesmo; o comportamento de CSV MUST permanecer idêntico (FR-134 a FR-139 da spec 001).
- **FR-1224**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, marcado como ignorado ou afrouxado para liberar a entrega (V.4).
- **FR-1225**: `specs/001-diecast-collector/contracts/import-format.md`, o manual do usuário (`docs/manual/MANUAL_USUARIO_COMPLETO.md`) e o inventário da ajuda (`specs/002-manual-usuario/inventario.md`) MUST descrever os códigos E011–E014, os limites e o que fazer ao receber a recusa.
- **FR-1226**: Nenhum aviso novo de Lint MUST surgir nos arquivos alterados; nenhuma supressão de Lint MUST ser adicionada para liberar a entrega (III.11, V.1).
- **FR-1227**: A leitura MUST continuar funcionando offline, no aparelho, com o arquivo escolhido pelo usuário pelo seletor de documentos (VI.10, R.9).
- **FR-1228**: O arquivo XLSX **compactado** MUST ser recusado com E012 quando exceder **20 MB**, antes de ser carregado inteiro em memória; a verificação MUST ocorrer sobre o fluxo do seletor, com leitura limitada (D-14).
- **FR-1229**: O caminho de importação MUST detectar o tipo do arquivo sem carregar o arquivo inteiro; assinatura ZIP ou MIME de planilha MUST seguir para a leitura XLSX limitada, e os demais MUST seguir o caminho CSV atual, sem mudança de comportamento (D-14, FR-1223).
- **FR-1230**: A inspeção de DTD/entidade MUST cobrir todas as entradas cujo nome termina em `.xml` ou `.rels`, inclusive as não usadas pela primeira aba (D-15).
- **FR-1231**: Quando o pacote violar mais de uma regra, o código MUST ser o da primeira verificação na ordem de D-16: tamanho compactado, limites descompactados, DTD/entidade, parse.
- **FR-1232**: Arquivo `.xlsm` MUST ser aceito como planilha e as macros MUST ser ignoradas, sem execução (D-17).
- **FR-1233**: A inspeção MUST ser fail closed: qualquer ocorrência do token de declaração em parte XML, inclusive em comentário ou CDATA, MUST recusar o pacote com E011 (D-18).

#### Requisitos não funcionais

- **NFR-1201**: Um pacote hostil dentro dos limites de D-03 MUST ser recusado sem `OutOfMemoryError`, sem ANR e sem bloquear a thread principal; a interface MUST permanecer responsiva durante a recusa (R.12, R.13).
- **NFR-1202**: O pico de memória da leitura MUST ficar limitado ao maior limite por entrada acrescido de uma margem fixa (≤ 2 MB) e MUST NOT crescer com o total de entradas do pacote (R.13).
- **NFR-1203**: A recusa de um pacote no limite máximo MUST ocorrer em **≤ 5 s** no aparelho de referência das Assumptions; a meta MUST ser medida e registrada, não presumida (V.8).
- **NFR-1204**: A importação de uma planilha legítima de 10.000 linhas MUST NOT degradar o tempo em mais de **10%** em relação à medição de base registrada antes da mudança, com o mesmo volume e no mesmo aparelho de referência (V.8).
- **NFR-1205**: A recusa MUST deixar o banco com o mesmo hash de antes da tentativa, comprovado por teste (Art. I.6).
- **NFR-1206**: As verificações de segurança MUST passar em **API 26 e API 36**, em teste instrumentado, porque o parser XML e o comportamento de ZIP variam entre versões (V.10).
- **NFR-1207**: A correção MUST preservar contraste, alvos de toque ≥ 48 dp, fonte do sistema até 200%, rótulos semânticos e ordem de foco na mensagem de recusa, nos temas claro e escuro (IV.6, VII.10).
- **NFR-1208**: A arquitetura MUST ser preservada: leitura e regra de segurança em `core:data`, sem regra de negócio em Composable; a mensagem é apresentada pelo ViewModel e pela tela existentes (II.1–II.6, VII.13).
- **NFR-1209**: Erros novos MUST ser tipados e correlacionáveis no log, sem conteúdo do arquivo ou dado sensível (V.6, V.7).
- **NFR-1210**: O tamanho do APK MUST NOT aumentar por causa desta feature; nenhuma biblioteca nova entra no artefato (R.13).
- **NFR-1211**: O pico de memória ao abrir um XLSX MUST ficar limitado a **20 MB** (arquivo compactado) acrescido de **2 MB** de margem, mesmo para arquivo que declare ou expanda mais; nenhuma leitura MUST carregar o arquivo inteiro antes da verificação (R.13).
- **NFR-1212**: A detecção de tipo (ZIP/planilha vs CSV) MUST ocorrer nos primeiros bytes do fluxo, sem ler o arquivo inteiro; o caminho CSV MUST manter o comportamento e o consumo atuais (D-14, D-19).

### Key Entities

- **Pacote XLSX**: arquivo ZIP escolhido pelo usuário, com partes XML (`workbook.xml`, `sharedStrings.xml`, folhas, relações) e metadados; é a entrada da leitura.
- **Entrada do pacote**: item do ZIP, com nome, tamanho declarado e conteúdo; o nome é chave em memória, nunca caminho.
- **Parte XML**: conteúdo textual de uma entrada, inspecionado antes do parse e interpretado somente se não contiver DTD/entidade.
- **Política de limites**: conjunto de valores (entradas, bytes por entrada, bytes totais, profundidade) aplicado durante a leitura; valores de produção fixos e valores reduzidos apenas em teste.
- **Código de recusa**: classificação estável da falha (E011–E014), com mensagem em pt-BR e correlacionabilidade.
- **Relatório de importação**: resultado exibido ao usuário, com uma entrada por recusa, sem conteúdo do arquivo.
- **Corpus de não regressão**: conjunto de planilhas legítimas e hostis que prova o comportamento esperado.

## Regras de negócio

- **BR-1201**: Pacote acima do limite é recusado inteiro; não existe importação parcial nem "importar o que couber".
- **BR-1202**: A recusa acontece antes de qualquer gravação; nada do arquivo recusado chega ao banco.
- **BR-1203**: Arquivo com DTD ou entidade declarada é inseguro, independentemente de a entidade ser usada; a recusa não depende de a entidade ser referenciada.
- **BR-1204**: A palavra `DOCTYPE`/`ENTITY` em texto de célula não é declaração e não recusa o arquivo.
- **BR-1205**: O texto é decodificado uma vez; nenhuma etapa posterior desfaz a decodificação.
- **BR-1206**: Nenhum recurso externo é lido em nenhuma circunstância; não há exceção por "arquivo confiável".
- **BR-1207**: Limite é limite: valor exatamente igual é aceito; acima é recusado.
- **BR-1208**: A mensagem de recusa informa o motivo e o próximo passo, nunca o caminho ou o conteúdo.
- **BR-1209**: A correção não altera o contrato de importação, o esquema, o backup, o `applicationId` nem a identidade visual.
- **BR-1210**: Arquivo legítimo continua sendo importado exatamente como antes, exceto pela correção do duplo unescape.

## Fluxos de navegação e de dados

| Origem | Ação | Efeito |
|---|---|---|
| Ajustes → Importação | Escolher `.xlsx` | Arquivo escolhido pelo seletor de documentos; nenhuma permissão nova |
| Importação → leitura | Abrir pacote | Inspeção de limites e de XML; nada é gravado |
| Importação → leitura | Pacote válido | Pré-visualização como hoje, com o texto corrigido uma única vez |
| Importação → leitura | Pacote inseguro | Recusa E011; mensagem; banco intacto |
| Importação → leitura | Pacote acima do limite | Recusa E012; mensagem; banco intacto |
| Importação → leitura | Pacote inválido/truncado | Recusa E013; mensagem; banco intacto |
| Importação → leitura | XML malformado/profundo | Recusa E014; mensagem; banco intacto |
| Importação → confirmação | Lote válido | Gravação atômica existente, sem mudança |
| Importação → recusa | Fechar mensagem | Estado inicial; escolher outro arquivo disponível |

Nenhuma rota nova é criada e nenhuma navegação muda de destino nesta feature. O fluxo de CSV não é alterado.

## Success Criteria *(mandatory)*

- **SC-1201**: Em **100%** dos pacotes hostis de teste (DTD, entidade externa, entidade de parâmetro, "billion laughs", entradas acima do limite, entrada acima do limite, total acima do limite, tamanho declarado mentiroso), a recusa ocorre com o código correto e o banco permanece com o **mesmo hash** de antes.
- **SC-1202**: Em **100%** dos casos, nenhum conteúdo de arquivo externo aparece em campo importado, pré-visualização, relatório de erros, mensagem ou log, comprovado por sentinela única no arquivo de teste.
- **SC-1203**: Em **100%** do corpus legítimo (Excel, Google Sheets, LibreOffice, `sharedStrings`, `inlineStr`, rich text, `xml:space`), o texto recuperado é idêntico ao esperado, incluindo `&amp;` literal, `&`, `<`, `>`, aspas, acentos e emoji.
- **SC-1204**: O pico de memória de uma recusa no limite máximo é **≤ limite por entrada + 2 MB**, medido por ferramenta de perfil, e **não cresce** com o total de entradas.
- **SC-1205**: A recusa de um pacote no limite máximo ocorre em **≤ 5 s** no aparelho de referência das Assumptions, com medição registrada.
- **SC-1206**: A importação legítima de 10.000 linhas mantém o tempo dentro de **10%** da base registrada antes da mudança, com medição reproduzível.
- **SC-1207**: As verificações de segurança passam em **API 26 e API 36**, em teste instrumentado, com o mesmo resultado.
- **SC-1208**: **Zero** avisos novos de Lint nos arquivos alterados e **zero** supressões adicionadas; a suíte existente permanece verde (0 falhas; nenhum teste removido, ignorado ou afrouxado).
- **SC-1209**: `git diff` comprova ausência de mudança em esquema Room, migrações, `applicationId`, `app_name`, formato/versão do pacote de backup e dependências.
- **SC-1210**: A mensagem de recusa é legível e acionável em **360 dp com fonte 200%**, nos temas claro e escuro, com alvo de toque ≥ 48 dp e rótulo semântico.
- **SC-1211**: Em **100%** dos casos, XLSX compactado acima de 20 MB é recusado com E012 **antes** de o arquivo inteiro ser carregado; o pico de memória é **≤ 22 MB**, medido.
- **SC-1212**: Em **100%** dos casos, um CSV dentro do contrato (≤ 20 MB) mantém o comportamento e o consumo atuais; CSV acima do contrato permanece como hoje, declarado fora do escopo (S-07), sem mudança observável.

## Testes e verificação

**Unitários em `:core:data` (JVM/Robolectric)**

| Alvo | Verificação |
|---|---|
| `XlsxReaderTest` (atualizado) | Leitura de planilha válida, abas adicionais ignoradas com aviso, planilha vazia, cabeçalho, múltiplas linhas e `inlineStr` — comportamento atual preservado |
| `XlsxSecurityTest` | DTD em `sharedStrings`/folha → E011; DTD em parte não usada/`.rels` → E011; DTD em comentário/CDATA → E011 (fail closed); entidade externa com sentinela → E011 e sentinela ausente; entidade de parâmetro → E011; `billion laughs` → E011 sem crescimento de memória; `DOCTYPE` como texto → aceito; `<! doctype` minúsculo/espaçado → E011; `.xlsm` com macro → aceito e macro ignorada |
| `XlsxLimitsTest` | 513 entradas → E012; entrada acima de 32 MB (limite reduzido em teste) → E012; total acima de 96 MB (limite reduzido em teste) → E012; tamanho declarado `-1`/mentiroso → contador ainda recusa; valor exatamente no limite → aceito |
| `XlsxFileSizeTest` | XLSX compactado acima de 20 MB (limite reduzido em teste) → E012 antes de ler o arquivo inteiro; pico de memória ≤ 22 MB; arquivo dentro do limite → aceito |
| `ImportSourceTest` | Assinatura ZIP/MIME detectada nos primeiros bytes sem leitura integral; CSV mantém comportamento e consumo; `.xls` renomeado → E013; `.xlsm` → aceito |
| `XlsxTextDecodingTest` | `&amp;` literal → `&amp;`; `A & B` → `A & B`; `x < y` → `x < y`; `&lt;` literal → `&lt;`; rich text e `xml:space` → concatenação e espaços preservados; acentos e emoji → idênticos |
| `XlsxDepthTest` | 257 níveis → E014; 256 níveis → aceito; XML malformado → E014 |
| `XlsxPackageTest` | ZIP truncado → E013; arquivo que não é ZIP → E013; entrada corrompida → E013; entrada de diretório ignorada; nome com `..`/`/` não cria arquivo |
| `XlsxReaderRegressionTest` | Corpus legítimo de Excel, Google Sheets e LibreOffice gera o mesmo CSV de antes, exceto pelo texto corrigido |
| `CsvImportPipelineTest` / `CsvImportContractTest` | E011–E014 aparecem com mensagem em pt-BR; E001–E010 inalterados; CSV não é afetado |
| `CsvImportServiceTest` | Recusa antes da transação; banco com hash idêntico ao anterior; nenhuma entidade auxiliar criada |
| `ImportScaleTest` | Planilha legítima de 10.000 linhas continua concluindo dentro do limite atual, com tempo medido |

**Instrumentados (Android)**

| Alvo | Verificação |
|---|---|
| `XlsxSecurityDeviceTest` | Mesmos casos de DTD/entidade em **API 26** e **API 36**: recusa E011, nenhuma leitura externa, sentinela ausente |
| `ImportFlowTest` | Fluxo de escolher arquivo → recusa → mensagem → escolher outro, sem estado preso, em janela compacta e expandida |
| `ImportAccessibilityTest` | Mensagem de recusa com fonte 200%, TalkBack, contraste e alvo ≥ 48 dp, nos temas claro e escuro |
| `MultiWindowTest` | Recusa em janela dividida não afeta a outra janela e não apaga estado da importação em andamento |
| Regressão | `CsvImportPersistenceTest`, `CsvImportEdgeCasesTest`, `ImportCatalogIndexTest`, `XlsxReaderTest` e a suíte completa |

**Lint**: `./gradlew :app:lintDebug` sem avisos novos e sem supressão adicionada.

**Evidências**: saída dos comandos com data, aparelho/API, hashes do banco antes/depois, medição de memória e de tempo, e captura do corpus de teste em `docs/validacao.md` (seção desta feature).

## Impacto na arquitetura

| Módulo | Alteração prevista | Tipo |
|---|---|---|
| `core:data` (import) | `XlsxReader`: leitura em fluxo com contador de bytes/entradas, inspeção de DTD/entidade antes do parse, parser endurecido, remoção do `unescapeXml`, erros E011–E014 | Correção de segurança |
| `core:data` (import) | `CsvImportPipeline`/`CsvImportService`: códigos novos e mensagem, sem mudar E001–E010 nem a atomicidade | Correção |
| `app` (importação) | `ImportViewModel`/`ImportScreen`: apresentação do erro já existente, garantindo retorno ao estado inicial e nova seleção | Apresentação |
| `core:domain` | Nenhuma regra nova; o modelo de importação continua o mesmo | Sem mudança estrutural |
| Contrato e documentação | `contracts/import-format.md` (E011–E014, limites), manual e inventário da ajuda | Documentação |

**Banco de dados**: **nenhuma migração**. O esquema permanece v4, sem tabela, coluna ou índice novo.

**Dependências**: **nenhuma nova**. A leitura continua com APIs da plataforma; nenhuma biblioteca de XLSX entra no artefato.

**Compatibilidade**: pacotes de backup antigos continuam válidos; coleções já importadas não são reinterpretadas; planilhas legítimas continuam aceitas; arquivos CSV não mudam.

## Riscos e possíveis regressões

| Risco | Impacto | Mitigação prevista |
|---|---|---|
| Limite rejeitar planilha legítima grande | Usuário não consegue importar | Corpus de 10.000 linhas e de arquivos reais; medição de tamanho descompactado antes de fixar D-03; ajuste por emenda |
| Limite de 20 MB rejeitar XLSX legítimo | Usuário não consegue importar | Medir o tamanho compactado de arquivos reais e do corpus de 10.000 linhas antes de fixar D-14; ajuste por emenda |
| Leitura em fluxo alterar o caminho CSV | Regressão em CSV | Detecção de tipo nos primeiros bytes e teste de regressão de CSV; FR-1223 preservado |
| `.xlsm` com macro executar algo | Segurança | Nenhum interpretador de macro no app; teste com macro inerte e inspeção de que nada é executado |
| Inspeção por texto recusar `DOCTYPE`/`ENTITY` em texto de célula | Falso positivo | Teste específico com a palavra em célula; inspeção reconhece declaração (`<!DOCTYPE`/`<!ENTITY`), não palavra solta |
| Feature de parser não suportada no Android | Configuração incompleta | D-01 é a garantia; features são defesa em profundidade; teste em API 26 e 36 |
| Remoção do unescape mudar texto de arquivos antigos | Diferença em reimportação | Correção é a esperada (D-06); corpus golden com `&amp;` literal e documentação do contrato |
| Leitura em fluxo aumentar tempo de importação | Importação lenta | Contador simples, sem segunda passagem; medição em `ImportScaleTest` e NFR-1204 |
| Teste de limite exigir arquivo gigante | Suíte pesada | Limites reduzidos em teste (D-11), sem alocar o limite de produção |
| Recusa deixar estado de carregamento preso | Tela travada | Estado derivado do fluxo de importação, limpeza em falha e teste instrumentado |
| Erro expor caminho/conteúdo | Vazamento de informação | Mensagem fixa por código, sem interpolação de caminho; teste com sentinela no relatório e na mensagem |
| Regressão em CSV ou backup | Quebra de função estável | Suíte completa, incluindo os testes nomeados em §Testes e verificação |
| Aumento de memória no pior caso ainda derrubar o app | OOM | Limite por entrada + margem; medição de pico (SC-1204) e recusa durante a leitura |

**Dependências**: nenhuma externa ou nova. Depende do fluxo de importação existente, do seletor de documentos (SAF), do Room v4 e das telas de importação atuais.

## Matriz de rastreabilidade

| Item do achado AF-01 | Regra | Requisitos | Critérios | Verificação prevista |
|---|---|---|---|---|
| Zip sem limite de descompactação | BR-1201, BR-1207 | FR-1201–FR-1205, NFR-1201–NFR-1203 | SC-1201, SC-1204, SC-1205 | `XlsxLimitsTest`, `XlsxPackageTest`, medição de memória/tempo |
| Arquivo lido inteiro antes do limite (AF-01) | BR-1201, BR-1207 | FR-1228–FR-1231, NFR-1211–NFR-1212 | SC-1211, SC-1212 | `XlsxFileSizeTest`, `ImportSourceTest`, medição de memória |
| Parser aberto a DTD/entidades externas | BR-1203, BR-1206 | FR-1206–FR-1211, NFR-1206 | SC-1201, SC-1202, SC-1207 | `XlsxSecurityTest`, `XlsxSecurityDeviceTest` (API 26/36) |
| Duplo unescape do texto | BR-1205 | FR-1212–FR-1215 | SC-1203 | `XlsxTextDecodingTest`, `XlsxReaderRegressionTest` |
| Falta de erro específico e acionável | BR-1208 | FR-1216–FR-1218 | SC-1201, SC-1210 | `CsvImportPipelineTest`, `ImportFlowTest`, `ImportAccessibilityTest` |
| Nenhuma gravação parcial | BR-1202 | FR-1219 | SC-1201 | `CsvImportServiceTest` (hash do banco) |
| Preservação de dados, esquema e backup | BR-1209, BR-1210 | FR-1221–FR-1227, NFR-1208–NFR-1210 | SC-1208, SC-1209 | `git diff`, suíte completa, revisão de contrato/manual |
| Offline e sem dependência nova | BR-1206 | FR-1220, FR-1222, FR-1227 | SC-1209 | Inspeção do manifesto/build + `git diff` |

## Plano preliminar de implementação *(detalhamento na fase `/speckit-plan`)*

1. **Política de limites**: centralizar os valores de D-03/D-12/D-14 em um ponto único, com injeção de valores reduzidos apenas em teste (D-11).
2. **Entrada e leitura em fluxo**: detectar o tipo nos primeiros bytes, aplicar o limite de 20 MB antes de ler o arquivo inteiro e substituir a leitura integral por leitura com contador de entradas e de bytes; não extrair para disco.
3. **Inspeção de DTD/entidade**: varrer cada parte XML antes do parse, reconhecendo declarações e não palavras soltas; recusar o pacote inteiro com E011.
4. **Parser endurecido**: configurar features de segurança como defesa em profundidade, sem depender delas para a garantia.
5. **Texto**: remover `unescapeXml` e usar o texto do DOM; ajustar os pontos de uso; criar corpus golden.
6. **Erros**: adicionar E011–E014 ao pipeline e ao relatório, com mensagens em pt-BR e sem caminho/conteúdo; preservar E001–E010.
7. **Testes**: unitários de segurança, limites, texto, profundidade, pacote e regressão; instrumentados em API 26 e 36; acessibilidade e fluxo.
8. **Documentação e evidências**: contrato, manual, inventário e registro em `docs/validacao.md`; medir memória, tempo e hash do banco.
9. **Fechamento**: suíte completa verde, lint sem avisos novos, `git diff` de preservação e revisão de risco.

## Itens registrados para depois (fora do escopo)

- **S-01**: endurecer `PdfReportWriter` (quebra de página/encoding) e revisar o `DialogInsets` legado — já registrado em `specs/008-estabilizar-fluxos-criticos/spec.md` §Itens registrados para depois.
- **S-02**: remover `AppLogger`/`slf4j-api` mortos ou conectá-los a diagnóstico local (AF-02).
- **S-03**: corrigir `toFtsMatch` para termos com hífen/dois-pontos (AF-06).
- **S-04**: conectar o OCR de cartela a um fluxo de cadastro (AF-03).
- **S-05**: paginação e carregamento incremental nas listas grandes (AF-10).
- **S-06**: política explícita de backup automático do Android e comunicação de privacidade (AF-04/AF-05).
- **S-07**: aplicar limite de arquivo e leitura em fluxo ao CSV (hoje lido inteiro, como o XLSX antes desta feature), com contrato e teste de regressão próprios.

## Assumptions

- Instância pessoal única no aparelho (A1), sem conta, rede ou telemetria; o arquivo chega pelo seletor de documentos (SAF).
- **Aparelho de referência**: emulador `hw_test`, Android 16 (API 36), x86_64, `-gpu swiftshader_indirect`, perfil Pixel 5 (1080×2340) — o mesmo registrado em `docs/validacao.md`, usado no baseline de T001 e nas medições de NFR-1203–NFR-1205.
- O contrato de importação vigente (30 colunas, 10.000 linhas, 20 MB) permanece o mesmo; esta feature não altera o que é gravado.
- Planilhas reais de Excel, Google Sheets e LibreOffice usam `sharedStrings` e/ou `inlineStr` em UTF-8, com DTD ausente; nenhuma planilha legítima depende de entidade.
- Os limites de D-03 (512 entradas, 32 MB por entrada, 96 MB no total) são suficientes para o uso real e serão confirmados por medição; ajuste exige emenda.
- O limite de 20 MB do contrato se aplica ao arquivo XLSX compactado; o CSV permanece fora do escopo (S-07).
- `.xlsm` é OOXML de dados com macros ignoradas; nenhum interpretador de macro existe no app.
- O corpus de teste é suficiente para provar a não regressão; arquivos reais adicionais podem ser incluídos sem mudar requisito.
- Planilhas protegidas por senha ou criptografadas continuam fora de escopo; o erro atual permanece.
- Nenhuma alteração de esquema, backup ou `applicationId` será necessária; se a implementação descobrir o contrário, a spec MUST ser revista antes do código (G2/G3).
- A mensagem de recusa usa os componentes de erro já existentes; nenhuma tela nova é criada.

## Critérios de conclusão

1. Pacote acima de 512 entradas, 32 MB por entrada ou 96 MB no total é recusado com E012, sem carregar o excedente e sem OOM/ANR.
2. Pacote com DTD/entidade em qualquer parte XML é recusado com E011 antes do parse; nenhum recurso externo é lido e nenhuma sentinela aparece em campo, relatório, mensagem ou log.
3. Texto é decodificado uma única vez; `&amp;` literal, `&`, `<`, `>`, aspas, acentos e emoji chegam idênticos; `sharedStrings`, `inlineStr`, rich text e `xml:space` são preservados.
4. Arquivos legítimos de Excel, Google Sheets e LibreOffice continuam aceitos, com o mesmo resultado do leitor anterior exceto pela correção do duplo unescape.
5. Recusa é atômica: banco com o mesmo hash de antes, nenhuma linha/entidade auxiliar/auditoria/índice gravado.
6. Mensagem em pt-BR por código (E011–E014), sem caminho/conteúdo, com retorno ao estado inicial e nova seleção de arquivo; E001–E010 inalterados.
7. Verificações de segurança passam em API 26 e API 36; memória de pico ≤ limite por entrada + 2 MB e tempo de recusa ≤ 5 s medidos; importação legítima de 10.000 linhas dentro de 10% da base.
8. Esquema v4, formato de backup, `applicationId`, identidade visual e dependências intactos; suíte existente verde e novos testes cobrindo os cinco objetivos.
9. Lint sem avisos novos nos arquivos alterados e sem supressão adicionada; contrato, manual e inventário atualizados; evidências registradas em `docs/validacao.md`.
10. XLSX compactado acima de 20 MB é recusado com E012 antes da leitura integral; `.xlsm` é aceito com macros ignoradas; DTD em parte não usada, `.rels`, comentário ou CDATA é recusado; a precedência de D-16 é determinística; o CSV permanece inalterado (S-07).
