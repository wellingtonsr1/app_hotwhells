# Feature Specification: Etiquetas e identificação física da coleção

**Feature Branch**: `023-etiquetas-identificacao`

**Created**: 2026-12-14

**Status**: G1 aprovado em 2026-12-14 — decisões P-01 a P-05, P-07 e P-09 aprovadas na alternativa A (ver Clarifications); P-06 e P-08 seguem a recomendação

**Input**: User description: "Criar um sistema de geração e gerenciamento de etiquetas de identificação com QR Code e código textual para miniaturas, caixas, estantes, prateleiras e compartimentos, integrado ao Catálogo, às Localizações, à busca e à leitura de códigos existentes, com pré-visualização, impressão em lote e localização do registro pela leitura da etiqueta. Reaproveitar os recursos atuais e não criar estruturas duplicadas. Nesta etapa, apenas documentação e especificação."

**Constituição aplicável**: `.specify/memory/constitution.md` — Art. I.1–I.4 (Modelo/Variante/Exemplar e identificador estável), I.5–I.8 (integridade e histórico), II (modularidade e reutilização), III (segurança e privacidade), IV (pt-BR, usabilidade, acessibilidade), V (testes e verificabilidade), VI.4–VI.5 (leitura como assistente, provedor substituível), VI.10 (offline obrigatório), VI.11 (UUID no cliente), VII (classes de janela), R.4/R.5 (dependência nova exige decisão registrada), R.7 (volume), R.9 (permissões mínimas), R.11 (processamento no aparelho), R.12 (tarefa longa fora da thread principal).

> **Âmbito desta SPEC**: documentação e especificação apenas. Nenhum código foi escrito. A implementação depende de `/speckit-plan` e `/speckit-tasks`.

## Clarifications

### Session 2026-12-14

- Q: Como o código legível de uma localização (caixa, estante, prateleira) deve existir no banco de dados? → A: Derivado do UUID, sem coluna nova (P-02-A).
- Q: O usuário deve poder salvar um modelo de etiqueta próprio e reutilizá-lo em outra sessão? → A: Não na v1: só modelos predefinidos e ajustes da sessão (P-01-A).
- Q: Qual codificador de QR Code o projeto deve usar para gerar as etiquetas? → A: `com.google.zxing:core`, só para codificar (P-03-A).
- Q: Qual é a saída de impressão aceita nesta versão? → A: Só PDF A4 via SAF, com diálogo de impressão opcional; PNG por etiqueta e impressora térmica ficam fora da v1 (P-04-A, P-05).
- Q: A geração e a reimpressão de etiquetas devem ser registradas no histórico do acervo? → A: Sim, em `history_entry` com `source` próprio, só elemento, data e quantidade (P-09-A).
- Q: O ajuste de modelo continua aplicado quando o usuário sai da tela de etiquetas e volta, ou só em rotação e recriação? → A: Continua ao sair e voltar (cenário 4 da US4 mantido). A configuração vive num detentor em memória com escopo de aplicação, sem gravar ficheiro, preferência ou tabela; morre quando o processo termina. P-01-A e FR-4025 continuam válidos. Decisão registada em `research.md` D9.

---

## 1. Contexto e problema (verificado no código em 2026-12-14)

O colecionador já organiza a coleção no aplicativo, mas a organização física depende da memória:

1. **O exemplar já tem identidade estável e legível.** `exemplar.internal_code` é `NOT NULL`, único (`Index(value = ["internal_code"], unique = true)`) e gerado na criação como `HW-%06d`, com nova tentativa em caso de colisão e queda para `HW-XXXXXXXX` quando o contador esgota (`core/data/.../repository/ExemplarRepositoryImpl.kt:359`). Ele já é exibido no detalhe do exemplar, na lista de exemplares e no inventário por localização (`InventoryItem.internalCode`).
2. **A localização já é uma árvore de profundidade livre.** A tabela `location` tem `id`, `type`, `name`, `parent_id`, `archived_at` e nove tipos: `ENVIRONMENT` (Ambiente), `CABINET` (Armário), `RACK` (Estante), `SHELF` (Prateleira), `CRATE` (Caixa), `DRAWER` (Gaveta), `DISPLAY` (Vitrine), `COMPARTMENT` (Compartimento) e `CUSTOM` (Personalizado) — rótulos em `app/src/main/res/values/strings.xml` (`location_type_*`). Existe a tela `locations` e o conteúdo por localização (`locations/{locationId}`). **Logo, "caixa", "estante" e "prateleira" já existem: não se cria um segundo sistema de localização.**
3. **A localização de um exemplar é uma referência viva.** `ExemplarEntity.locationId` é chave estrangeira para `location`, com histórico em `movement` (`from_location_id`, `to_location_id`). Mudar o exemplar de caixa altera só o vínculo.
4. **Já existe leitura de código no aparelho.** `MlKitBarcodeProvider` usa ML Kit on-device (`com.google.mlkit:barcode-scanning`) e devolve o primeiro valor decodificado como sugestão do campo `CODE`, com confiança 1.0. A tela `BarcodeScanScreen` captura uma **foto estática** com a câmera do sistema e a decodifica; não há leitura em tempo real. O app não tem permissão de internet (removida com `tools:node="remove"`).
5. **Já existe geração de PDF e exportação por SAF.** `ReportsRepository` gera o inventário em PDF/XLSX/CSV no aparelho e `ReportsViewModel` grava no destino escolhido no seletor do Android (`contentResolver.openOutputStream`). Não há arquivo temporário nem ampliação do `FileProvider`. É o mesmo padrão de backup e diagnóstico.
6. **Não existe nada de etiqueta.** Não há geração de QR Code, pré-visualização de página, impressão, código de localização nem resolução de código lido para tela interna. `RecognitionSource` tem `BARCODE`, mas a tela de leitura só usa o código para sugerir cadastro.

Consequências hoje: o colecionador tem o código do exemplar no app, mas não consegue colá-lo na caixa física; não há identificador legível para estante, prateleira, caixa ou compartimento; e não existe caminho "apontei a câmera, o app abriu o registro".

O risco a evitar é criar um **segundo sistema de identificação** paralelo ao `internal_code`, ou um **segundo cadastro de caixas e estantes** paralelo a `location`.

## 2. Escopo

### 2.1 No escopo

- Identificador de etiqueta para **exemplar** (reaproveitando `internal_code`) e para **localização** de qualquer tipo (estante, prateleira, caixa, gaveta, armário, compartimento, vitrine, ambiente, personalizado).
- Código textual legível e QR Code com a mesma identidade, ambos estáveis.
- Escolha dos elementos a etiquetar: um, vários, todos os de uma localização (incluindo subárvore), todos os resultados de uma busca/filtro do Catálogo e todos os exibidos na tela.
- Modelos de etiqueta por tipo de elemento (miniatura, caixa, estante/prateleira), com campos configuráveis.
- Configuração de tamanho, margens, espaçamento, quantidade por página, orientação e quantidade de cópias.
- Pré-visualização fiel antes de gerar o arquivo.
- Geração de PDF paginado no aparelho e exportação pelo seletor do Android (SAF), com nome sugerido.
- Leitura da etiqueta pelo app, abertura do registro correto e navegação para os itens da localização.
- Pesquisa manual pelo código textual quando a etiqueta não pode ser lida.
- Tratamento de etiqueta desconhecida, inválida, de registro arquivado ou de versão incompatível.
- Registro do evento de geração/reimpressão na trilha já existente, quando aplicável.
- Testes de todos os fluxos, incluindo offline, tema e classes de janela.

### 2.2 Fora do escopo (nesta versão)

- Impressão direta em impressora térmica (Bluetooth, USB, rede) e linguagem ZPL/EPL/TSPL.
- Etiquetas com fotografia, logotipo ou imagem da miniatura.
- Abrir o app por deep link a partir de um leitor externo (o app não tem deep links e só a `MainActivity` é exportada).
- Servidor, sincronização ou verificação de etiqueta online.
- Gestão de estoque, quantidade, entrada e saída de caixas.
- Alteração do `internal_code` de exemplares existentes ou renumeração em massa.
- Modelo de etiqueta próprio salvo entre sessões: FR-4025 fica adiado; os ajustes vivem só na sessão (P-01-A).
- Saída em PNG por etiqueta ou pacote ZIP de imagens (P-04).
- Etiqueta como autorização de acesso a dados protegidos.
- Leitura contínua em tempo real (câmera ao vivo); a leitura continua sendo por foto capturada, como hoje.

## 3. Reutilização e conflitos verificados

| Área | Situação real hoje | O que esta funcionalidade reaproveita / altera |
|---|---|---|
| Identidade do exemplar | `exemplar.id` (UUID) e `internal_code` único `HW-000123` | O código textual da etiqueta **é** o `internal_code`; o QR carrega o `id`. Nenhum campo novo no exemplar |
| Localização | `location` com árvore livre e 9 tipos, arquivamento por `archived_at` | Etiqueta de localização usa o registro existente; nenhuma tabela nem tipo novo. "Coleção → Estante → Prateleira → Caixa → Miniatura" é obtido pela árvore `parent_id` |
| Conteúdo da localização | `InventoryDao` e tela `locations/{locationId}` com contagem por subárvore | A leitura da etiqueta de localização reusa essa tela; nenhuma lista nova |
| Leitura de código | `MlKitBarcodeProvider` (ML Kit on-device) + `BarcodeScanScreen` (foto estática) | Reusa o provedor; **acrescenta** uma rota de leitura de etiqueta. A leitura de código de barras de produto continua intacta |
| Reconhecimento | `RecognitionProvider` substituível; contrato "sugere, não grava" | A leitura de etiqueta **não** é reconhecimento assistido: é resolução determinística de identidade. Mantém-se provedor separado para não misturar semântica |
| PDF | `PdfReportWriter` gera PDF em memória (`ByteArray`) | O gerador de etiquetas é um escritor próprio, no mesmo módulo e padrão; não altera o relatório de inventário |
| Exportação | SAF `ACTION_CREATE_DOCUMENT` em relatórios, backup e diagnóstico | Mesmo padrão; sem `FileProvider` novo e sem temporário residual |
| Busca | Pesquisa integrada do Catálogo (SPEC 011) e `internal_code` no índice | Permite achar o registro pelo código digitado; sem índice novo se o código já estiver indexado |
| Histórico | `history_entry` append-only (`entity_type`, `entity_id`, `field`, `old_value`, `new_value`, `at`, `source`) | Registra geração e reimpressão quando o plano decidir que isso é dado do acervo (D-09) |
| Backup | `FileBackupService` valida e mescla por lista de tabelas | Só muda se a decisão D-01 criar tabela nova; nesse caso entra em `TABLES` e `MERGE_ORDER` |
| Migração | Room schema 5, migrações 1→5 testadas | Migração 5→6 **apenas** se D-01 criar armazenamento novo |
| Rede | Nenhuma dependência online | Tudo local; nenhuma permissão nova de rede |

**Conflitos identificados**

1. **Identificador duplicado.** Criar um "código de etiqueta" para o exemplar, diferente do `internal_code`, daria dois códigos para a mesma peça. A SPEC usa o `internal_code` como código humano do exemplar (D-02).
2. **Localização sem código.** `location` não tem código legível. Criar coluna nova exigiria migração; derivar o código do UUID não exige (D-03, aprovada em P-02-A).
3. **Modelo de etiqueta "Caixa" com quantidade.** A quantidade de miniaturas de uma caixa existe em tempo de geração (`subtreeExemplarCount`), mas **não** pode ser impressa como número permanente: muda com o uso e invalidaria a etiqueta. A quantidade impressa é um retrato da data, sinalizado como tal, ou fica de fora (RN-06).
4. **Impressão.** Não há impressão no app hoje. `RF07` do pedido presume impressão; a v1 entrega PDF (imprimível por qualquer app) e, opcionalmente, o diálogo de impressão do Android. Impressora térmica fica fora do escopo (seção 2.2).

## 4. Decisões de projeto

### D-01 — Nenhum segundo cadastro de locais; nenhuma tabela nova

Estantes, prateleiras, caixas e compartimentos **são** registros de `location` com `type` próprio. A etiqueta aponta para o `location.id`. A hierarquia conceitual do pedido (Coleção → Estante → Prateleira → Caixa → Miniatura) é resolvida por `parent_id` + `exemplar.location_id`; não se cria entidade "caixa".

Consequência: nesta versão não se cria tabela. Se a aprovação exigir código de localização persistido, entra uma coluna anulável em `location` com migração 5→6 (D-03).

### D-02 — O código humano do exemplar é o `internal_code` existente

Não se gera segundo código. Regras: o código é único (índice único já existente), estável (não há edição de `internal_code` na interface) e independente de nome, fabricante, série e localização. A etiqueta impressa antes de uma correção de nome continua válida.

### D-03 — Código da localização derivado do UUID (aprovada em P-02-A)

`location.id` é UUID. O código legível é uma codificação determinística do `id` em alfabeto sem caracteres ambíguos (Base32 Crockford), com prefixo de tipo: `L-7K3M-9QX2`. Consequências: nenhuma migração, nenhum contador, nenhuma colisão nova (a colisão seria a do próprio UUID), e o mesmo código é reproduzível em qualquer aparelho. A alternativa com coluna persistida foi recusada na seção 17 (P-02-B).

Formato do código do exemplar: mantém `HW-000123` como está. Para etiquetas, o prefixo é o existente; não se renomeia nem se reformata.

### D-04 — QR Code carrega só identidade, versionada e validável

Conteúdo: `DCC1:<tipo>:<uuid>`.

| Parte | Valor | Motivo |
|---|---|---|
| Prefixo | `DCC1` | Marca o formato e a versão do conteúdo |
| Tipo | `EX` (exemplar) ou `LC` (localização) | Permite resolver sem consultar duas tabelas às cegas |
| Carga | UUID do registro | Estável, opaco, sem dado pessoal, sem preço, sem observação |

Tamanho típico: 41 caracteres — QR versão 3, correção de erro M, legível a partir de ~20 mm de lado. Nome, modelo, localização, preço e notas **não** entram no QR. A localização atual é lida do banco no momento da leitura.

### D-05 — O QR identifica; não autoriza

Ler uma etiqueta não concede acesso a nada que o app já não mostre. Não há token de sessão, nem link público, nem URL. Uma etiqueta copiada ou fotografada por terceiro continua sendo só um UUID.

### D-06 — Leitura é resolução determinística, não reconhecimento

A leitura de etiqueta tem contrato próprio: recebe texto, valida o formato, resolve o registro e devolve um destino ou um erro tipado. Não usa `RecognitionProposal`, não tem confiança, não sugere cadastro e não grava. O provedor ML Kit continua sendo o decodificador de imagem.

### D-07 — Pré-visualização é a mesma composição do PDF

A prévia desenha a mesma página que o PDF vai gerar, na mesma proporção física, reduzida para a tela. Não há duas implementações de layout: uma composição lógica de página é compartilhada por prévia e arquivo. A prévia nunca distorce a proporção da etiqueta.

### D-08 — Sem rede, sem conta, sem serviço

Geração de código, QR, prévia, PDF e leitura rodam no aparelho. Nenhum recurso externo é consultado. O app continua sem permissão de internet.

### D-09 — Histórico mínimo

A geração e a reimpressão de etiquetas são registradas apenas se o plano provar que isso é dado do acervo (rastreabilidade pedida em RF13 do pedido). O registro não duplica auditoria: usa `history_entry` com `entity_type` do registro etiquetado e `source` próprio. Não se cria log paralelo.

### D-10 — Etiqueta antiga continua válida

O prefixo de versão `DCC1` permite evoluir o formato sem quebrar etiquetas impressas. Um leitor futuro aceita `DCC1` e qualquer versão nova; um leitor antigo recusa versão desconhecida com mensagem clara, em vez de abrir o registro errado.

## 5. Histórias de usuário

### User Story 1 — Etiquetar uma miniatura e achá-la depois (Priority: P1)

Como colecionador, quero gerar uma etiqueta com QR Code e código para uma miniatura, colocá-la na caixa ou na proteção da peça e, depois, apontar a câmera para abrir a ficha desse exemplar.

**Why this priority**: é o menor incremento útil; sozinho já resolve "onde está esta peça".

**Independent Test**: em instalação limpa, com um exemplar cadastrado, gerar a etiqueta, exportar o PDF, ler o QR de uma cópia impressa (ou de uma imagem do QR) e verificar que o app abre o exemplar correto.

**Acceptance Scenarios**:

1. **Given** um exemplar `HW-000123`, **When** o usuário escolhe "Etiqueta" no detalhe, **Then** a prévia mostra QR, `HW-000123` e o nome do modelo, e o PDF exportado contém o mesmo conteúdo.
2. **Given** o PDF exportado, **When** o usuário lê o QR com o app, **Then** o app abre o detalhe do exemplar `HW-000123`.
3. **Given** a etiqueta impressa, **When** o usuário corrige o nome do modelo, **Then** a mesma etiqueta continua abrindo o mesmo exemplar.
4. **Given** a etiqueta danificada no QR, **When** o usuário digita `HW-000123` na busca, **Then** o app encontra o exemplar e permite abrir a ficha.

---

### User Story 2 — Identificar estantes, prateleiras e caixas (Priority: P1)

Como colecionador, quero etiquetar a estante, a prateleira e a caixa que já cadastrei em Localizações, para saber o que guardo em cada lugar sem abrir tudo.

**Why this priority**: sem etiqueta de local, a organização física continua dependente da memória; é o que o pedido chama de "identificação física da coleção".

**Independent Test**: com uma árvore "Estante 01 → Prateleira A → Caixa 03" e três exemplares na caixa, gerar etiquetas dos três níveis, ler cada uma e verificar que o app abre a localização certa com a contagem correta.

**Acceptance Scenarios**:

1. **Given** uma localização do tipo Caixa, **When** o usuário gera a etiqueta, **Then** a prévia mostra QR, código da localização, nome e o caminho hierárquico.
2. **Given** a etiqueta da caixa, **When** o usuário a lê, **Then** o app abre o conteúdo daquela caixa, com os exemplares e as sublocalizações.
3. **Given** uma caixa movida da Estante 01 para a Estante 02, **When** o usuário lê a etiqueta, **Then** o app mostra a localização **atual** e a etiqueta continua válida.
4. **Given** uma localização arquivada, **When** a etiqueta é lida, **Then** o app informa que a localização foi arquivada e não abre uma tela vazia sem explicação.

---

### User Story 3 — Imprimir muitas etiquetas de uma vez (Priority: P2)

Como colecionador, quero escolher várias miniaturas (ou todos os itens de uma caixa, ou todos os resultados de uma busca) e gerar uma folha com várias etiquetas, com prévia antes de exportar.

**Why this priority**: sem lote, etiquetar 200 peças é inviável; depende das US1 e US2.

**Independent Test**: selecionar 30 exemplares de uma localização, gerar a prévia com 30 etiquetas, exportar o PDF e conferir paginação, margens e ausência de repetição.

**Acceptance Scenarios**:

1. **Given** 30 exemplares selecionados, **When** o usuário abre a prévia, **Then** vê a contagem de etiquetas e de páginas e pode voltar para ajustar.
2. **Given** 30 exemplares e um modelo de 24 por página, **When** o PDF é gerado, **Then** há duas páginas, sem etiqueta cortada na quebra.
3. **Given** um exemplar selecionado duas vezes, **When** a prévia é aberta, **Then** o app avisa a repetição e mostra a quantidade efetiva antes de exportar.
4. **Given** a seleção "todos os itens desta localização", **When** a localização tem sublocalizações, **Then** o app pergunta se deve incluir a subárvore e mostra a contagem de cada opção.

---

### User Story 4 — Escolher o modelo e o tamanho da etiqueta (Priority: P2)

Como colecionador, quero escolher entre modelos prontos (miniatura, caixa, estante) e ajustar tamanho, margens e informações exibidas, para usar a folha adesiva que tenho em casa.

**Why this priority**: uma etiqueta que não cabe na folha disponível não é usável; depende da US3.

**Independent Test**: para cada modelo predefinido, gerar uma página A4 e medir as dimensões do PDF contra o tamanho declarado, incluindo margens e espaçamento.

**Acceptance Scenarios**:

1. **Given** o modelo "Miniatura 50 × 30 mm", **When** a prévia é aberta, **Then** a etiqueta mostra QR, código, nome e fabricante, e nada além disso.
2. **Given** o usuário oculta o QR, **When** a prévia é aberta, **Then** o código textual ocupa o espaço e continua legível.
3. **Given** um tamanho em que o QR ficaria menor que o mínimo legível, **When** o usuário confirma, **Then** o app recusa o tamanho e explica o mínimo (RN-04).
4. **Given** um ajuste de tamanho feito na sessão, **When** o usuário sai da tela e volta, **Then** o ajuste continua aplicado e nenhum modelo novo é salvo (FR-4026, P-01-A).

---

### User Story 5 — Ler etiqueta desconhecida sem quebrar o app (Priority: P2)

Como colecionador, quero que uma etiqueta de outro sistema, um QR ilegível ou um código de registro apagado produzam uma mensagem clara e um caminho manual.

**Why this priority**: protege o fluxo principal; sem isso, uma leitura errada parece defeito.

**Independent Test**: ler um QR de outro produto, um texto `DCC1:EX:<uuid inexistente>`, um `DCC2:...` e um código digitado inválido; verificar mensagem, ausência de travamento e possibilidade de digitar.

**Acceptance Scenarios**:

1. **Given** um QR de outro aplicativo, **When** o usuário lê, **Then** o app informa que a etiqueta não é do Diecast Collector e oferece digitar o código.
2. **Given** `DCC1:EX:<uuid inexistente>`, **When** o usuário lê, **Then** o app informa que o registro não existe mais e não abre tela vazia.
3. **Given** um QR com versão desconhecida, **When** o usuário lê, **Then** o app pede atualização do aplicativo, sem abrir registro incorreto.
4. **Given** um código digitado inexistente, **When** o usuário confirma, **Then** a mensagem diz que nenhum registro corresponde e o campo continua editável.

---

### User Story 6 — Etiquetar a partir do Catálogo e das Localizações (Priority: P3)

Como colecionador, quero iniciar a geração de etiquetas de onde já estou trabalhando (Catálogo, detalhe do exemplar, lista de exemplares, conteúdo da localização, árvore de localizações), sem decorar outro caminho.

**Why this priority**: melhora descoberta; não bloqueia as demais.

**Independent Test**: em cada um dos cinco pontos de entrada, verificar que a tela de etiquetas abre com a seleção já preenchida pelo contexto.

**Acceptance Scenarios**:

1. **Given** o detalhe do exemplar, **When** o usuário toca em "Etiqueta", **Then** a tela abre com esse exemplar selecionado e a prévia pronta.
2. **Given** o conteúdo de uma localização com 12 exemplares, **When** o usuário toca em "Etiquetar itens", **Then** os 12 chegam selecionados.
3. **Given** o Catálogo com filtro ativo, **When** o usuário escolhe "Etiquetar resultados", **Then** a seleção corresponde exatamente ao que está na tela.

### Edge cases

- Exemplar sem localização: a etiqueta do exemplar é gerada; a linha de localização fica ausente, não vazia.
- Localização com nome repetido em ramos diferentes: o código e o caminho completo distinguem os dois.
- Localização raiz sem pai: o caminho é o próprio nome.
- Exemplar vendido, trocado ou arquivado: a etiqueta lê o registro e informa a situação; não é tratado como "não encontrado".
- Registro excluído depois da impressão: mensagem de registro inexistente e opção de digitar.
- Duas etiquetas do mesmo exemplar: permitido, com aviso na prévia (RN-07).
- Seleção vazia: a ação de prévia fica desabilitada com explicação.
- Volume grande: 1.000 etiquetas não travam a interface e não esgotam memória (NFR-4003).
- Fonte do sistema a 200%: o código e o QR mantêm legibilidade; o QR não encolhe abaixo do mínimo.
- Tema escuro: a prévia simula papel claro, porque a etiqueta é impressa; a interface ao redor segue o tema.
- Alteração do tamanho da janela durante a prévia: as configurações e a seleção são preservadas.

## 6. Requisitos funcionais

### Identificação e código

- **FR-4001**: O sistema MUST gerar etiqueta para um exemplar, usando `exemplar.internal_code` como código textual e `exemplar.id` no QR (D-02, D-04).
- **FR-4002**: O sistema MUST gerar etiqueta para qualquer localização da árvore existente, independentemente do `type` (D-01).
- **FR-4003**: O código textual da localização MUST ser derivado do `location.id` de forma determinística, com prefixo de tipo e alfabeto sem caracteres ambíguos (`0/O`, `1/I/L`), sem coluna nova e sem contador (D-03, P-02-A).
- **FR-4004**: O sistema MUST NOT criar um segundo código para o exemplar nem renomear `internal_code` existente.
- **FR-4005**: O código e o QR MUST permanecer válidos após alteração de nome, fabricante, série, condição, valor ou localização.
- **FR-4006**: O sistema MUST validar o formato lido antes de consultar o banco: prefixo, versão, tipo e UUID bem formados.
- **FR-4007**: O sistema MUST distinguir etiqueta desconhecida, versão não suportada, registro inexistente e registro arquivado, com mensagens distintas em pt-BR.

### QR Code

- **FR-4008**: O QR MUST conter apenas `DCC1:<EX|LC>:<uuid>` (D-04); preço, observações, notas, nome, localização e qualquer dado pessoal MUST NOT entrar no conteúdo.
- **FR-4009**: O QR MUST ser gerado no aparelho, sem rede e sem serviço externo.
- **FR-4010**: O QR MUST ser legível pelo leitor já usado no app (ML Kit on-device) e por leitores externos comuns.
- **FR-4011**: O QR MUST usar correção de erro que tolere sujeira leve na impressão, e o lado mínimo impresso MUST respeitar RN-04.
- **FR-4012**: O sistema MUST recusar a geração quando o tamanho configurado deixar o QR abaixo do mínimo legível, explicando o mínimo e oferecendo um modelo válido.

### Seleção e lote

- **FR-4013**: O usuário MUST poder selecionar um item, vários itens, todos os itens de uma localização (com opção de incluir a subárvore), todos os resultados da busca/filtro atual do Catálogo e todos os itens de uma página do Catálogo.
- **FR-4014**: A tela MUST mostrar a quantidade selecionada e a quantidade de etiquetas que será gerada antes da prévia.
- **FR-4015**: O sistema MUST detectar item repetido na seleção, avisar e gerar uma etiqueta por item, salvo escolha explícita de cópias (RN-07).
- **FR-4016**: O sistema MUST permitir definir a quantidade de cópias por item, de 1 a 50, e mostrar o total.
- **FR-4017**: O sistema MUST permitir remover um item da seleção sem sair da tela.
- **FR-4018**: A geração MUST aceitar no mínimo 1.000 etiquetas em uma única operação (NFR-4003).

### Modelos e personalização

- **FR-4019**: O sistema MUST oferecer modelos predefinidos para miniatura, caixa e estante/prateleira, com tamanhos em milímetros e quantidade por página A4.
- **FR-4020**: Cada modelo MUST definir quais campos aparecem: QR, código textual, nome, fabricante/série (miniatura), caminho hierárquico (localização) e quantidade de itens (caixa).
- **FR-4021**: O usuário MUST poder ajustar largura, altura, margens da página, espaçamento entre etiquetas, orientação (retrato/paisagem) e quantidade por página.
- **FR-4022**: O usuário MUST poder ocultar o QR ou o código textual, mantendo pelo menos um dos dois (RN-03).
- **FR-4023**: O sistema MUST validar combinações impossíveis (etiqueta maior que a área útil, margens que não deixam espaço para uma etiqueta) e explicar a correção.
- **FR-4024**: O sistema MUST oferecer um limite de caracteres por campo para não estourar a etiqueta, truncando com reticências e mantendo o código intacto.
- **FR-4025 (adiado)**: A v1 MUST NOT persistir modelo próprio. O usuário escolhe um modelo predefinido e ajusta os parâmetros na sessão; salvar modelo entre sessões fica para versão futura (P-01-A, seção 2.2).
- **FR-4026**: A configuração escolhida MUST ser preservada durante a sessão de geração (mudança de tela, rotação, recriação da atividade).

### Pré-visualização

- **FR-4027**: O sistema MUST apresentar prévia antes de gerar o arquivo, com a mesma composição do PDF (D-07).
- **FR-4028**: A prévia MUST mostrar a página com proporção física correta, sem distorcer a etiqueta, e permitir alternar entre páginas.
- **FR-4029**: A prévia MUST mostrar a contagem de etiquetas, de páginas e de cópias.
- **FR-4030**: O usuário MUST poder voltar da prévia para ajustar modelo, tamanho ou seleção sem perder o que já configurou.
- **FR-4031**: A prévia MUST sinalizar quando o texto foi truncado e quando o QR está no limite mínimo.

### Exportação e impressão

- **FR-4032**: O sistema MUST gerar um único PDF paginado em A4 (ou no tamanho escolhido), no aparelho.
- **FR-4033**: A exportação MUST usar o seletor de documentos do Android (SAF), com nome sugerido `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf`, sem arquivo temporário residual (padrão do relatório de inventário e do backup).
- **FR-4034**: O PDF MUST ter marcas de corte ou guias de recorte quando o modelo não for de folha adesiva.
- **FR-4035**: O sistema MUST informar o resultado da exportação (sucesso, cancelamento, falha com causa) e permitir repetir.
- **FR-4036**: O sistema SHOULD oferecer a impressão pelo diálogo do sistema Android a partir do mesmo PDF, quando o aparelho tiver serviço de impressão.
- **FR-4037**: A ausência de impressora, de serviço de impressão ou de permissão MUST NOT impedir a exportação do PDF.

### Leitura e localização do registro

- **FR-4038**: O sistema MUST oferecer uma leitura de etiqueta que usa a câmera e o decodificador já existentes, sem remover nem alterar a leitura de código de barras de produto.
- **FR-4039**: Ao ler uma etiqueta válida de exemplar, o app MUST abrir o detalhe do exemplar.
- **FR-4040**: Ao ler uma etiqueta válida de localização, o app MUST abrir o conteúdo da localização, com exemplares e sublocalizações.
- **FR-4041**: A tela de leitura MUST oferecer digitação manual do código, tanto do código do exemplar (`HW-000123`) quanto do código de localização.
- **FR-4042**: A leitura MUST funcionar offline e sem conta.
- **FR-4043**: O sistema MUST NOT tratar a etiqueta como autorização: nenhuma tela protegida é aberta por causa da leitura (D-05).
- **FR-4044**: Se o usuário recusar a permissão de câmera, a digitação manual MUST continuar disponível.

### Histórico e rastreabilidade

- **FR-4045**: O sistema MUST registrar geração e reimpressão em `history_entry` com `source = "label"`, sem criar log paralelo nem tabela nova (D-09, P-09-A).
- **FR-4046**: O registro MUST conter qual elemento foi etiquetado, quando e quantas etiquetas, e MUST NOT conter dados financeiros ou observações.

### Integração com o que existe

- **FR-4047**: O acesso à geração de etiquetas MUST existir no detalhe do exemplar, na lista de exemplares, no conteúdo da localização e na árvore de localizações, com a seleção já preenchida pelo contexto (US6).
- **FR-4048**: A busca MUST encontrar o registro pelo código textual digitado, sem exigir que o usuário saiba a rota.
- **FR-4049**: Se a aprovação criar armazenamento novo (P-01/P-02), esse armazenamento MUST entrar no backup, na mesclagem e no teste de restauração, sem quebrar pacotes antigos.
- **FR-4050**: Nenhuma funcionalidade existente MUST mudar de comportamento: catálogo, localizações, duplicados, financeiro, relatórios e leitura de código de barras continuam como estão.

## 7. Regras de negócio

- **RN-01 — Identidade não é conteúdo.** O QR identifica; não descreve. Nome, localização e preço mudam; a etiqueta não.
- **RN-02 — Um código por elemento.** Exemplar usa `internal_code`; localização usa o código derivado. Não há segundo código.
- **RN-03 — Pelo menos um identificador por etiqueta.** Sem QR, o código textual é obrigatório; sem código, o QR é obrigatório. Etiqueta sem nenhum dos dois não é gerada.
- **RN-04 — Legibilidade mínima do QR.** O lado impresso do QR MUST ser de no mínimo 20 mm, com 4 módulos de zona quieta. Abaixo disso, a geração é recusada com explicação.
- **RN-05 — Autoria do conteúdo.** Só entram dados que o app já tem; nada é estimado, arredondado ou inventado.
- **RN-06 — Quantidade de itens é retrato, não identidade.** A quantidade de exemplares de uma caixa, se exibida, leva a data de geração e não é tratada como dado permanente.
- **RN-07 — Repetição é explícita.** O mesmo elemento duas vezes na seleção gera aviso antes da prévia; a quantidade final é sempre mostrada.
- **RN-08 — Registro arquivado não desaparece.** A leitura de etiqueta de registro arquivado abre a ficha com a situação e o caminho de restauração, quando existir.
- **RN-09 — Sem dado pessoal na etiqueta.** Nenhum nome de pessoa, loja, vendedor, valor ou nota entra no QR ou no texto impresso.
- **RN-10 — Localização é sempre a atual.** O texto da etiqueta de localização pode mostrar o caminho no momento da impressão; a leitura resolve o caminho atual.
- **RN-11 — Nada de renumeração.** Etiquetas antigas nunca são invalidadas por mudança de esquema; um formato novo usa prefixo novo.
- **RN-12 — Falha não bloqueia o acervo.** Erro de geração, de PDF ou de impressão não altera dados da coleção.

## 8. Modelo conceitual de dados

Aprovado em 2026-12-14: **nenhuma tabela nova** e nenhuma migração (P-01-A, P-02-A).

| Elemento etiquetável | Origem | Código textual | Carga do QR | Dados de exibição |
|---|---|---|---|---|
| Exemplar | `exemplar` | `internal_code` (`HW-000123`) | `DCC1:EX:<exemplar.id>` | nome do modelo, fabricante, série, condição, localização atual |
| Localização | `location` | derivado de `location.id` (`L-7K3M-9QX2`) | `DCC1:LC:<location.id>` | nome, tipo, caminho hierárquico, contagem de exemplares |
| Configuração de etiqueta | memória da sessão (P-01-A) | — | — | modelo, dimensões, margens, campos visíveis, cópias |
| Evento de geração | `history_entry` com `source = "label"` (P-09-A) | — | — | elemento, data, quantidade, origem |

As alternativas B/C de P-01 e P-02 foram recusadas: não haverá `location.label_code` nem tabela de modelos de etiqueta. Se uma versão futura adotar qualquer uma delas, o caminho já está descrito em FR-4049: migração 5→6, entrada em `FileBackupService.TABLES` e `MERGE_ORDER`, e teste de restauração com pacote antigo.

Invariantes: nenhum código é reutilizado; nenhum código muda depois de impresso; nenhuma etiqueta referencia registro inexistente sem aviso.

## 9. Fluxos

### 9.1 Fluxo principal — etiqueta de miniatura

1. O usuário abre o detalhe do exemplar e toca em "Etiqueta".
2. O app abre a tela de etiquetas com o exemplar selecionado e o modelo "Miniatura" ativo.
3. A prévia mostra QR, código, nome e fabricante.
4. O usuário confirma e escolhe o destino no seletor de arquivos.
5. O app gera o PDF, grava no destino e confirma o resultado.
6. O usuário imprime pelo app de sua escolha e cola a etiqueta.

### 9.2 Fluxo principal — etiqueta de localização

1. O usuário abre Localizações, toca na estante, na prateleira ou na caixa.
2. Toca em "Etiquetar esta localização".
3. A prévia mostra QR, código da localização, nome, tipo e caminho.
4. Exporta o PDF e imprime.
5. Depois, lê a etiqueta com o app e vê o conteúdo atual da localização.

### 9.3 Fluxo principal — leitura

1. O usuário abre a leitura de etiqueta.
2. Captura a foto da etiqueta (câmera do sistema) ou digita o código.
3. O app valida o formato, resolve o registro e abre o destino.
4. Para localização, oferece a lista de itens; para exemplar, a ficha.

### 9.4 Fluxos alternativos

- **Sem câmera ou permissão recusada**: digitação manual do código.
- **Etiqueta de outro sistema**: mensagem "não é uma etiqueta do Diecast Collector" e campo de digitação.
- **Registro arquivado**: ficha com situação e caminho de restauração.
- **Sem serviço de impressão**: exportação do PDF segue disponível.
- **Seleção grande**: prévia mostra contagem e o PDF é gerado em segundo plano com progresso.
- **Usuário cancela o seletor de arquivos**: nada é gravado e a seleção é preservada.

### 9.5 Tratamento de erros

| Situação | Mensagem (pt-BR) | Ação oferecida |
|---|---|---|
| QR de outro aplicativo | "Esta etiqueta não é do Diecast Collector." | Digitar o código |
| Versão desconhecida (`DCC9`) | "Esta etiqueta foi criada por uma versão mais nova do aplicativo." | Atualizar; digitar o código |
| UUID inexistente | "Nenhum registro corresponde a esta etiqueta." | Digitar o código |
| Registro arquivado | "Este registro está arquivado." | Abrir ficha; restaurar quando possível |
| Código digitado inválido | "Código não reconhecido. Confira os caracteres." | Corrigir o campo |
| QR abaixo do mínimo | "O QR Code ficaria pequeno demais para leitura confiável." | Usar modelo válido; aumentar tamanho |
| Etiqueta maior que a página | "A etiqueta não cabe na área útil com estas margens." | Ajustar dimensões |
| Falha ao gravar PDF | "Não foi possível salvar o arquivo." | Tentar de novo; escolher outro destino |
| Sem espaço de armazenamento | "Sem espaço para salvar o arquivo." | Liberar espaço |
| Seleção vazia | "Selecione pelo menos um item para gerar etiquetas." | Voltar à seleção |

## 10. Requisitos não funcionais

- **NFR-4001 (offline)**: geração de código, QR, prévia, PDF e leitura MUST funcionar sem rede; nenhuma permissão de internet é adicionada.
- **NFR-4002 (desempenho)**: prévia de 100 etiquetas MUST aparecer em até 2 s após a confirmação; PDF de 1.000 etiquetas MUST ser gerado em até 20 s, em segundo plano, sem bloquear a interface (R.12). Metas provisórias até medição (V.9).
- **NFR-4003 (volume)**: 1.000 etiquetas em uma operação, com uso de memória estável e sem esgotar o heap em aparelho de 2 GB.
- **NFR-4004 (qualidade de impressão)**: o PDF MUST manter texto vetorial e QR nítido na impressão a 300 dpi; nenhuma etiqueta cortada na quebra de página.
- **NFR-4005 (acessibilidade)**: alvos de toque ≥ 48 dp, rótulos semânticos em QR, código e prévia, contraste ≥ 4.5:1, funcionamento com TalkBack e fonte do sistema até 200% (IV.6).
- **NFR-4006 (tema)**: interface em tema claro e escuro; a prévia simula papel claro e informa isso.
- **NFR-4007 (responsividade)**: ver tabela abaixo (VII.2, VII.5, VII.8).
- **NFR-4008 (i18n)**: todos os rótulos e mensagens em pt-BR, com terminologia do manual (exemplar, variante, localização).
- **NFR-4009 (privacidade)**: nenhum dado pessoal, financeiro ou observação na etiqueta; nenhuma telemetria (III.7, III.8).
- **NFR-4010 (integridade)**: geração de etiqueta não escreve no acervo; a única escrita é o registro em `history_entry` previsto em FR-4045.
- **NFR-4011 (dependências)**: a codificação de QR MUST usar `com.google.zxing:core` (Apache-2.0, JVM puro, offline, ~500 KB), usada apenas para codificar (P-03-A). A dependência MUST ser registrada em ADR com licença, tamanho medido, impacto em R.13 e plano de substituição (R.4/R.5).

### Responsividade por classe de janela

| Tela / etapa | Compacta (< 600 dp) | Média (600–839 dp) | Expandida (≥ 840 dp) |
|---|---|---|---|
| Seleção | Lista em coluna única, seleção por caixa de marcação, ação fixa no rodapé | Lista mais densa, painel de filtros em linha | Lista à esquerda e resumo da seleção à direita (lista-detalhe) |
| Configuração do modelo | Controles empilhados em uma coluna, folha modal para opções avançadas | Duas colunas de controles | Painel de controles ao lado da prévia |
| Prévia | Página com zoom e rolagem vertical; controles compactos | Página maior, sem rolagem horizontal | Página em tamanho grande com painel lateral de páginas |
| Leitura | Câmera em tela inteira com campo manual abaixo | Câmera e instruções lado a lado | Câmera e resultado em painel duplo |
| Paisagem em celular | Conteúdo rolável; nenhum controle sob a barra do sistema | idem | idem |

Em todas as classes: nenhum conteúdo cortado, nenhum controle sob a dobra ou sob insets, prévia sem distorcer proporção e ordem de foco igual à ordem visual.

## 11. Privacidade e segurança

- O QR contém apenas versão, tipo e UUID: nada que identifique o colecionador, a loja, o preço ou a localização da casa.
- O código textual também é opaco: um número sequencial ou uma codificação de UUID, sem nome de rua, ambiente ou pessoa.
- Ler etiqueta não autentica nem autoriza; não há token, link ou sessão.
- O PDF gerado é dado do usuário: vai para o destino que ele escolher e não é indexado nem enviado a lugar nenhum.
- Etiqueta copiada por terceiro não dá acesso ao acervo: a leitura exige o app e o banco local.
- Nenhum dado de etiqueta entra em log de diagnóstico além de identificador e quantidade.

## 12. Estratégia de testes

Testes de domínio (JVM) para código, formato e resolução; testes de dados para busca por código e para backup quando houver armazenamento novo; testes instrumentados/Compose para telas, prévia, PDF, tema e classes de janela.

| # | Cenário obrigatório do pedido | Tipo | Requisito |
|---|---|---|---|
| T01 | Gerar etiqueta de uma miniatura | Domínio + UI | FR-4001 |
| T02 | Gerar etiqueta de várias miniaturas | Domínio + UI | FR-4013 |
| T03 | Gerar etiqueta de uma caixa | Domínio + UI | FR-4002 |
| T04 | Gerar etiqueta de uma estante | Domínio + UI | FR-4002 |
| T05 | Gerar etiqueta de uma prateleira | Domínio + UI | FR-4002 |
| T06 | Gerar identificadores únicos | Domínio | FR-4003, D-02 |
| T07 | Detectar possíveis duplicidades | Domínio + UI | FR-4015 |
| T08 | Gerar QR Codes válidos e decodificáveis | Domínio + instrumentado | FR-4008–4011 |
| T09 | Ler QR Codes gerados pelo app | Instrumentado | FR-4038, T08 |
| T10 | Localizar corretamente o registro | Domínio + UI | FR-4039–4040 |
| T11 | Localizar após alteração de nome | Domínio | FR-4005 |
| T12 | Localizar após mudança de localização | Domínio + UI | FR-4005, RN-10 |
| T13 | Tratar QR inválido | Domínio + UI | FR-4006–4007 |
| T14 | Tratar registro inexistente | Domínio + UI | FR-4007 |
| T15 | Gerar etiquetas em lote | Domínio + UI | FR-4018 |
| T16 | Visualizar a prévia | UI | FR-4027–4031 |
| T17 | Gerar PDF | Dados | FR-4032 |
| T18 | Verificar dimensões e margens do PDF | Dados | FR-4021, RN-04 |
| T19 | Verificar legibilidade em diferentes tamanhos | Dados + instrumentado | FR-4012, RN-04 |
| T20 | Verificar composição em folha de etiquetas | Dados | FR-4019–4024, FR-4034 |
| T21 | Verificar diálogo de impressão, quando disponível | Instrumentado | FR-4036 |
| T22 | Funcionar offline | Instrumentado | NFR-4001 |
| T23 | Preservar dados do acervo | Dados | NFR-4010, FR-4050 |
| T24 | Tema claro e escuro | UI | NFR-4006 |
| T25 | Smartphone e tablet, retrato e paisagem, fonte 200% | UI | NFR-4005, NFR-4007 |
| T26 | Acessibilidade (TalkBack, rótulos, foco) | UI | NFR-4005 |

Testes adicionais exigidos por esta SPEC: código derivado de localização estável entre execuções (FR-4003), truncamento com código intacto (FR-4024), seleção com subárvore (FR-4013), restauração de backup quando houver tabela nova (FR-4049), e regressão da leitura de código de barras de produto (FR-4050).

## 13. Critérios de sucesso

- **SC-4001**: O usuário gera a etiqueta de um exemplar em **até 3 toques** a partir do detalhe, sem preencher campo novo obrigatório.
- **SC-4002**: **100%** das etiquetas geradas abrem o registro correto quando lidas pelo próprio app.
- **SC-4003**: **100%** das etiquetas continuam válidas após alteração de nome e após mudança de localização.
- **SC-4004**: **100%** dos QR gerados são decodificados por leitor externo comum em impressão a 300 dpi.
- **SC-4005**: Gerar 500 etiquetas produz PDF em **menos de 15 s** e mantém a interface responsiva.
- **SC-4006**: **Zero** etiqueta cortada em quebra de página nos modelos predefinidos.
- **SC-4007**: Preço, observação e dado pessoal aparecem em **zero** QR Codes (verificação por decodificação em teste).
- **SC-4008**: **100%** dos cenários T01–T26 aprovados, incluindo offline, tema e classes de janela.
- **SC-4009**: Nenhum dado do acervo é alterado pela geração de etiquetas (verificação por contagem e soma de tabelas antes e depois).
- **SC-4010**: A leitura de código de barras de produto continua passando nos testes existentes, sem alteração de comportamento.

## 14. Dependências

| Dependência | Situação | Impacto |
|---|---|---|
| `exemplar.internal_code` único e estável | Implementado | Código do exemplar sem campo novo |
| Árvore de `location` com 9 tipos e arquivamento | Implementado | Nenhum cadastro novo de caixa/estante |
| `InventoryDao` e conteúdo da localização | Implementado | Destino da leitura de etiqueta de local |
| `MlKitBarcodeProvider` (ML Kit on-device) | Implementado | Decodificação de QR sem dependência nova |
| `RecognitionProvider` substituível | Implementado | Mantém o decodificador trocável |
| `PdfReportWriter` e exportação por SAF | Implementado | Padrão a seguir para o PDF de etiquetas |
| Pesquisa integrada do Catálogo (SPEC 011) | Implementado | Busca por código digitado |
| `history_entry` append-only | Implementado | Rastreabilidade sem tabela nova |
| `FileBackupService` com lista de tabelas | Implementado | Só muda se houver tabela nova |
| Room schema 5 e testes de migração | Implementado | Migração 5→6 só se P-01/P-02 exigirem |
| Codificador de QR | **Não existe** | `com.google.zxing:core` aprovado (P-03-A); exige ADR (R.4/R.5) antes de adicionar a dependência |
| Impressão direta / térmica | **Não existe** | Fora de escopo na v1 |
| Deep link / app fechado | **Não existe** | Fora de escopo na v1 |
| Aprovação das decisões da seção 17 | Aprovada em 2026-12-14: P-01–P-05, P-07 e P-09 na alternativa A; P-06 e P-08 aceites pela recomendação | Desbloqueia `/speckit-plan` |

## 15. Riscos

| Risco | Prob. | Impacto | Mitigação |
|---|---|---|---|
| Criar segundo código para o exemplar | Média | Alto | D-02, FR-4004, T06 |
| Criar segundo cadastro de caixa/estante | Média | Alto | D-01, FR-4002; revisão em G5 |
| QR com dado pessoal ou preço | Baixa | Alto | D-04, FR-4008, SC-4007 |
| QR pequeno demais e ilegível | Média | Alto | RN-04, FR-4012, T19 |
| Etiqueta inválida após mudança de localização | Média | Alto | D-04, FR-4005, T12 |
| Dependência de QR inchar o APK ou quebrar offline | Média | Médio | ADR com licença e tamanho (P-03, R.13) |
| PDF lento ou sem memória em lote grande | Média | Médio | NFR-4002–4003, geração em segundo plano |
| Tabela nova quebrar restauração de pacote antigo | Baixa | Crítico | FR-4049; teste com pacote anterior, como na correção de `rarity_type` |
| Escopo crescer para estoque ou impressora térmica | Alta | Médio | Seção 2.2 explícita; revisão de escopo |
| Prévia diferente do PDF | Média | Médio | D-07, uma única composição |
| Usuário imprimir quantidade desatualizada na caixa | Média | Baixo | RN-06 com data de geração |

## 16. Matriz de rastreabilidade (resumo)

| Requisito do pedido | Requisitos desta SPEC | Testes |
|---|---|---|
| RF01 geração de etiquetas | FR-4001–4003, FR-4013 | T01–T06, T15 |
| RF02 identificação única | FR-4004–4005, D-02, RN-02 | T06, T11, T12 |
| RF03 QR Code | FR-4008–4012, D-04, D-10 | T08, T09, T13 |
| RF04 código legível | FR-4003, RN-04, FR-4041 | T06, T19 |
| RF05 modelos de etiqueta | FR-4019–4021 | T03–T05, T20 |
| RF06 personalização | FR-4021–4024, FR-4026 (FR-4025 adiado) | T16, T18, T20 |
| RF07 impressão e exportação | FR-4032–4037 | T17, T20, T21 |
| RF08 pré-visualização | FR-4027–4031, D-07 | T16, T18 |
| RF09 lote | FR-4013–4018 | T02, T07, T15 |
| RF10 leitura e localização | FR-4038–4044 | T09, T10, T12 |
| RF11 etiqueta inválida | FR-4006–4007 | T13, T14 |
| RF12 mudança de localização | FR-4005, RN-10 | T12 |
| RF13 histórico | FR-4045–4046, D-09 | T23 |
| Hierarquia física | Seção 3, D-01 | T03–T05, T12 |
| UX e padrões | NFR-4005–4008 | T24–T26 |
| Responsividade | NFR-4007 + tabela da seção 10 | T25, T26 |
| Offline | NFR-4001 | T22 |
| Segurança e privacidade | Seção 11, FR-4043, RN-09 | T08, SC-4007 |
| Desempenho | NFR-4002–4004 | T15, T17 |
| Testes do pedido (26) | Seção 12 | T01–T26 |
| Critérios de aceitação | SC-4001–4010 | T01–T26 |

## 17. Decisões de projeto (resolvidas em 2026-12-14)

Todas as decisões foram resolvidas na sessão de esclarecimento de 2026-12-14. P-01 a P-05, P-07 e P-09 foram **aprovadas** na alternativa A, com escolha explícita do responsável pelo produto.

P-06 e P-08 foram **aceitas pela recomendação**: não houve escolha entre alternativas. A recomendação desta SPEC foi aceita como decisão em vigor, sem alteração do escopo. Se o responsável pelo produto quiser outra opção depois, a decisão muda só na P-06 ou na P-08, sem afetar as outras.

### P-01 — Onde guardar a configuração de modelo de etiqueta (aprovada: A)

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| **A. Nenhum armazenamento na v1: modelos predefinidos em código e ajustes só na sessão (recomendada)** | Sem migração; sem risco no backup; entrega o essencial | Modelo próprio não persiste entre sessões; reconfigurar a cada uso |
| B. Preferências (`SharedPreferences`/DataStore) | Sem migração de banco; persiste entre sessões | Formato fora do backup; modelos não viajam para outro aparelho |
| C. Tabela `label_template` no Room | Modelos viajam no backup; consultável | Migração 5→6; entra em `TABLES`/`MERGE_ORDER`; mais testes |

**Decisão**: A. FR-4025 fica adiado e nenhuma tabela ou preferência é criada na v1 (seção 2.2, FR-4025).

### P-02 — Código da localização (aprovada: A)

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| **A. Derivado do UUID, sem coluna nova (recomendada)** | Sem migração; determinístico; nenhum contador; nenhuma reutilização | Código menos "bonito" que `CX-001`; exige digitação de 8 caracteres |
| B. Coluna `label_code` em `location`, sequencial por tipo | Códigos curtos e memoráveis (`CX-001`) | Migração 5→6; precisa de contador único; risco de reuso após arquivamento; campo novo para manter |
| C. Sem código para localização; só QR | Simples | Perde o RF04 para caixas e estantes; etiqueta danificada fica inútil |

**Decisão**: A. O prefixo `L-` e o alfabeto Crockford resolvem leitura e digitação sem schema novo (FR-4003).

### P-03 — Codificador de QR Code (aprovada: A)

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| **A. `com.google.zxing:core` só para codificar (recomendada)** | Maduro, Apache-2.0, JVM puro, sem rede, ~500 KB | Dependência nova exige ADR e avaliação de tamanho (R.4/R.5/R.13) |
| B. Codificador próprio | Zero dependência | Implementar Reed-Solomon e máscaras de QR é risco alto para pouco ganho |
| C. Usar ML Kit para gerar | Já presente | ML Kit não gera QR; não é opção real |

**Decisão**: A, com ADR curto registrando licença, tamanho medido e plano de substituição (NFR-4011).

### P-04 — Formato de exportação (aprovada: A)

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| **A. PDF via SAF, A4, com prévia (recomendada)** | Imprime em qualquer lugar; padrão já usado no app; vetorial | Depende de app externo para imprimir |
| B. PDF + PNG por etiqueta | PNG serve para recortar em app de etiqueta | Muitos arquivos; ZIP adicional; mais código |
| C. Impressão direta (`PrintManager`) como único caminho | Um toque | Sem serviço de impressão no aparelho, não há saída |

**Decisão**: A na v1; B em evolução se houver pedido real; FR-4036 (diálogo do sistema) entra como complemento opcional.

### P-05 — Impressora térmica (aprovada: fora da v1)

**Recomendação**: fora da v1. Sem padrão comum entre fabricantes (Bluetooth, USB, ZPL, TSPL), o custo é alto e o PDF cobre o caso de folhas adesivas. Evolução futura.

### P-06 — Leitura com o app fechado (aceite pela recomendação: fora da v1)

**Recomendação**: fora da v1. O app não tem deep link e só a `MainActivity` é exportada; abrir por link exigiria superfície nova de segurança (III.5, A9). A leitura acontece com o app aberto.

**Decisão**: aceita pela recomendação em 2026-12-14, sem escolha de alternativa. A leitura com o app fechado fica fora da v1.

### P-07 — Integração com a leitura de código de barras existente (aprovada: A)

| Alternativa | Vantagens | Desvantagens |
|---|---|---|
| **A. Rota própria de leitura de etiqueta, reusando o mesmo decodificador (recomendada)** | Não arrisca o fluxo de produto; mensagens próprias | Duas telas de câmera parecidas |
| B. Uma única tela que decide pelo formato lido | Menos telas | Mistura dois fluxos com desfechos diferentes; risco de regressão |
| C. Detectar `DCC1` dentro da tela de produto | Nenhuma tela nova | Confunde "cadastrar produto" com "achar registro" |

**Recomendação**: A. O decodificador é compartilhado; a semântica é separada (D-06).

### P-08 — Estrutura de localização (aceite pela recomendação: manter `location`)

**Recomendação**: manter `location` como está. A hierarquia do pedido é obtida por `parent_id`; "caixa" é `CRATE`. Não se cria entidade "caixa" nem tabela de compartimentos.

**Decisão**: aceita pela recomendação em 2026-12-14, sem escolha de alternativa. A estrutura `location` vigente é mantida.

### P-09 — Histórico de geração (aprovada: A)

**Decisão**: registrar em `history_entry` a geração, a reimpressão e a criação de código (se houver), com `source = "label"`. Sem tabela de log própria (D-09, FR-4045, II.5).

## 18. Assumptions

- Instância pessoal única, offline-first, sem conta (A1/A10), portanto sem conflito de etiquetas entre usuários.
- O usuário tem uma impressora comum (jato de tinta ou laser) ou acesso a uma; a v1 não presume impressora térmica.
- O usuário usa folha A4 ou folha adesiva A4; tamanhos de papel especiais ficam fora da v1.
- O volume de referência continua o da Constituição: até 10.000 exemplares (A6/R.7); 1.000 etiquetas por operação cobre o uso real.
- O `internal_code` é imutável na prática: não há tela que o edite, e esta SPEC não cria uma.
- A leitura continua sendo por foto estática, como no fluxo atual de código de barras.
- O app é o único leitor: leitores externos mostram o texto `DCC1:...`, o que é aceitável.
- Nenhum requisito legal específico de retenção se aplica a etiquetas; valem as regras de backup e privacidade existentes.

## 19. Critérios de conclusão

- [x] Decisões P-01 a P-05, P-07 e P-09 aprovadas na alternativa A e registradas (G1/G2) — 2026-12-14.
- [x] Decisões P-06 e P-08 aceitas pela recomendação desta SPEC, sem escolha de alternativa, e registradas com esse estado (G1/G2) — 2026-12-14.
- [x] Plano (`/speckit-plan`) derivado desta SPEC — 2026-12-14 (`plan.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`).
- [x] Tarefas (`/speckit-tasks`) derivadas do plano — 2026-12-14 (`tasks.md`, 62 tarefas em 8 fases + fase complementar, com rastreabilidade para FR-4001–FR-4050 e T01–T26).
- [x] ADR da dependência de QR registrado (P-03, R.4/R.5/R.13): `docs/adr-023-codificador-qr.md`, com tamanho medido de +16.384 bytes no APK release.
- [x] Migração 5→6 descartada: P-01-A e P-02-A não criam coluna nem tabela.
- [ ] FR-4001 a FR-4050 e NFR-4001 a NFR-4011 verificados.
- [ ] T01–T26 aprovados, incluindo offline, tema claro/escuro e classes de janela.
- [ ] SC-4001 a SC-4010 medidos e registrados em `docs/validacao.md`.
- [ ] Matriz de rastreabilidade completa (G5), sem requisito órfão.
- [ ] Confirmação de que catálogo, localizações, relatórios e leitura de código de barras não regrediram.

---

## 20. Entrega desta etapa

- **Identificador e nome**: `023-etiquetas-identificacao` — "Etiquetas e identificação física da coleção".
- **Arquivos criados**: `specs/023-etiquetas-identificacao/spec.md` e `specs/023-etiquetas-identificacao/checklists/requirements.md`.
- **Documentos consultados**: `.specify/memory/constitution.md` (v1.3.0), `.specify/templates/spec-template.md`, `AGENTS.md`, `docs/manual/INDICE_FUNCIONALIDADES.md`, `specs/021-classificacao-raridades/spec.md`, e o código real de `exemplar`, `location`, `movement`, `MlKitBarcodeProvider`, `RecognitionProvider`, `ExemplarRepositoryImpl`, `LocationModels.kt`, `strings.xml` e a exportação de relatórios por SAF.
- **Implementação de código nesta etapa**: nenhuma.
