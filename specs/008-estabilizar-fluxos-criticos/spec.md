# Feature Specification: Estabilizar fluxos críticos de importação, imagem, backup e busca

**Feature Branch**: `008-estabilizar-fluxos-criticos`

**Created**: 2026-11-29

**Status**: Implementado, aguardando revisão e aprovação — 53/53 tarefas

**Input**: User description: "Estabilizar fluxos críticos de importação, captura/leitura de imagens, restauração de backup, diálogos adaptativos e reatividade da busca no aplicativo Android Diecast Collector, eliminando perdas silenciosas de dados, bloqueio da thread principal, vazamento de cache e inconsistências de estado, sem alterar o esquema do banco Room nem quebrar compatibilidade com backups existentes."

**Constituição aplicável**: `.specify/memory/constitution.md` v1.3.0 — Art. I.6/I.8/I.9/I.10 (sem perda silenciosa, trilha auditável, desconhecido é `NULL`, migração não destrutiva), II.2/II.4/II.5 (regra no domínio, acesso a dados isolado, ponto único de verdade), III.7/III.8 (minimização e ausência de dado sensível em log), IV.4/IV.6 (feedback explícito, acessibilidade AA), V.1/V.2/V.4/V.6/V.10 (verificação por teste, sem teste afrouxado, erro tipado, verificação por classe de janela), VI.7/VI.10 (exportação íntegra, offline), VII.2/VII.5/VII.8/VII.10/VII.14 (classes de janela, insets, contraste/tamanho, regressão), R.1/R.2/R.6/R.8/R.11/R.12/R.13 (relacional, imagem fora do BLOB, backup testado, migração não destrutiva, ML Kit on-device, sem bloqueio da thread principal, memória monitorada), R.16 (stack fixada).

> **Âmbito desta especificação**: correção de defeitos verificados no código em 2026-11-29, rastreados em `docs/avaliacao-app.md` (itens 1, 2, 5, 6, 7, 11 e 12 da lista de riscos). Nenhum requisito cria tela, rota, funcionalidade de produto, dependência ou migração de dados. Nenhum requisito altera o formato do pacote de backup, o `applicationId`, a identidade visual ou a taxonomia de catálogo.

## Contexto

### O que existe hoje (verificado no código em 2026-11-29)

| Área | Situação real | Evidência |
|---|---|---|
| Importação — leitura e validação | O pipeline aceita e valida **30 colunas** (aquisitivas, localização, série, coleção, marca, veículo real, cores secundárias) e produz pré-visualização com totais e relatório por linha | `core/data/.../importexport/CsvImportPipeline.kt` (`KNOWN_COLUMNS`, `validateRow`) |
| Importação — persistência | A aplicação grava **apenas** fabricante, modelo, cor principal, variante básica e exemplar. `preco`, `frete`, `desconto`, `data_aquisicao`, `loja`, `vendedor`, `moeda`, `localizacao`, `serie`, `colecao`, `marca`, `veiculo_real`, `ano_veiculo_real` e `cores_secundarias` são **descartados sem aviso** depois de validados | `core/data/.../importexport/CsvImportService.kt` (`apply`); contraste com `CsvImportPipeline.kt` |
| Importação — identidade de variante | `calculateFingerprint` já inclui `seriesId` e `secondaryColorIds`, e o índice único parcial de variante ativa existe; a importação passa `seriesId = null` e `secondaryColorIds = emptyList()` | `core/domain/.../usecase/CreateVariantUseCase.kt`; `SearchIndexTest`, `VariantRepositoryTest` |
| Captura de fotos | `openInputStream(uri)?.use { readBytes() }` roda no callback do `ActivityResultLauncher`, ou seja, na thread principal, para galeria e câmera | `app/.../feature/catalog/PhotoCapture.kt` |
| Leitura de código de barras | O mesmo `readBytes()` síncrono no callback da câmera; nenhum estado de carregamento durante a leitura do arquivo | `app/.../feature/recognition/BarcodeScanScreen.kt` |
| ML Kit | `BitmapFactory.decodeByteArray` em resolução máxima, sem amostragem, e sem `recycle()` após o `InputImage` | `core/data/.../recognition/MlKitBarcodeProvider.kt`, `MlKitTextProvider.kt` |
| Backup — arquivos temporários | `copyUriToCache(..., "backup-restore-")` cria `backup-restore-*.bin` no `cacheDir`; o arquivo não é removido após restaurar nem ao dispensar a restauração pendente | `app/.../feature/transfer/TransferWorker.kt` (`inspect`/`restore`), `BackupViewModel.kt` (`dismissPending`) |
| Backup — modo mesclar | `RestoreMode.MERGE` grava por uma conexão `SQLiteDatabase` paralela, fora do `InvalidationTracker` do Room; a tela permite **Dispensar** sem reiniciar, deixando `Flow`s abertos com dados antigos | `core/data/.../storage/FileBackupService.kt` (`merge`), `app/.../feature/transfer/BackupScreen.kt` (cartão de mesclagem) |
| Diálogos em tela cheia | `dialogInsetsPadding` registra `setOnApplyWindowInsetsListener` no `decorView` da Activity e **apaga com `null`** no `onDispose`; usa `resources.getIdentifier("navigation_bar_height", ...)` | `app/.../ui/components/DialogInsets.kt`; usado em `MediaDialogScaffold.kt` e `PhotoEditorScreen.kt` |
| Busca | `observeResults` declara `observedEntities` sem `PhotoEntity::class`; trocar/remover a foto principal não reemite a consulta | `core/data/.../db/dao/SearchDao.kt` |
| Restauração — comportamento do REPLACE | Fecha o banco e exige reinício do processo; a tela mostra **Reiniciar app** e não oferece permanecer na sessão | `FileBackupService.kt` (`replace`), `BackupScreen.kt` (`restore`) |
| Esquema e backup | Room **v4**, `exportSchema = true`, migrações 1→2→3→4 não destrutivas; pacote de backup versionado com `manifest.json`, banco, fotos e exportações | `core/data/.../db/AppDatabase.kt`, `core/data/.../storage/FileBackupService.kt` |

### Conclusão do diagnóstico

1. **A importação valida mais do que grava.** A distância entre `KNOWN_COLUMNS` (30) e o que `apply` persiste é uma perda silenciosa de dado — o pior defeito possível segundo o Art. I. Não é preciso esquema novo: `acquisition`, `location`, `series`, `collection`/`collection_item`, `brand`, `real_vehicle` e `variant_secondary_color` já existem.
2. **A thread principal é usada para I/O de arquivo** em dois pontos, e o ML Kit decodifica imagens inteiras sem amostragem; com fotos de câmera atuais isso é travamento perceptível e risco de `OutOfMemoryError` (R.12, R.13).
3. **O ciclo de backup deixa cópias integrais no cache** e o MERGE escreve por fora da camada de observação do Room — o usuário vê dados velhos se não reiniciar, e o app acumula pacotes com fotos no cache.
4. **`DialogInsets` mexe em estado que não é seu** (o listener da janela da Activity) e inventa uma dimensão por `getIdentifier`, o que é frágil entre aparelhos, versões e modos de navegação.
5. **A busca não reage a foto** porque a consulta não declara a tabela `photo` como dependência de invalidação — uma linha de correção com efeito visível imediato.

## Objetivos e escopo

**Objetivos**

1. Persistir **todas** as colunas aceitas pela importação CSV/XLSX, na mesma transação do lote, com regras explícitas para entidades auxiliares e aquisição parcial.
2. Tirar a leitura de foto da thread de interface e tornar a decodificação do ML Kit segura para fotos de alta resolução.
3. Encerrar o ciclo de restauração de backup sem lixo no cache e sem estado de observação inconsistente no modo mesclar.
4. Corrigir os insets dos diálogos de tela cheia sem tocar na janela da Activity e sem dimensões por identificador de recurso.
5. Fazer a busca reagir imediatamente a adição, remoção e troca de foto principal.

**Dentro do escopo**

- `CsvImportService`: persistência de aquisição, localização hierárquica, série, coleção, marca, veículo real e cores secundárias; contagens de criação ampliadas; trilha de auditoria e índice de busca coerentes.
- `CsvImportPipeline`: novas regras de borda explícitas (aquisição sem data, veículo real incompleto), notificadas no relatório de erros.
- Captura e leitura de imagem: leitura de URI em dispatcher de I/O com estado de carregamento e erro em pt-BR.
- ML Kit: amostragem por limite de dimensão e reciclagem de bitmap.
- Backup: remoção dos temporários de restauração e exigência de reinício após mesclar.
- `DialogInsets`: leitura passiva apenas da própria janela do diálogo e das métricas da janela.
- `SearchDao`: `PhotoEntity` nas entidades observadas.
- Testes unitários, de repositório e instrumentados descritos em §Testes e verificação; atualização do contrato de importação.

**Fora do escopo**

- Migração de esquema Room (permanece **v4**) ou alteração do formato/versão do pacote de backup.
- Paginação com Paging 3, scanner ao vivo com CameraX, novas telas, rotas ou funcionalidades de produto.
- Endurecimento de `XlsxReader` (zip bomb/XXE), `PdfReportWriter` (quebra de página/encoding), `AppLogger`, `toFtsMatch` e demais itens de médio prazo da avaliação.
- Renomear tabelas, colunas, classes ou chaves existentes.
- Recalcular o fingerprint de variantes já existentes (exigiria migração e quebraria compatibilidade).
- Alterar regras de negócio de catálogo, localização, coleção, financeiro ou negociação além do necessário para gravar o que já foi validado.

## Decisões e suposições

| ID | Decisão | Justificativa |
|---|---|---|
| D-01 | A leitura de bytes de imagem sai da thread principal para um dispatcher de I/O, com estado de carregamento visível e erro em pt-BR quando o arquivo não puder ser lido; **os bytes capturados não são recomprimidos** | R.12 e IV.4. Recomprimir na captura mudaria o arquivo do usuário e a qualidade da foto; o problema é a thread, não o conteúdo. O caminho de redimensionamento/recompressão continua sendo o `ImageStore`/`PhotoProcessor` existente (R.3) |
| D-02 | No ML Kit, a imagem é decodificada com amostragem de potência de 2 calculada a partir dos limites, com **dimensão máxima de 1.280 px** no maior lado, e o bitmap é reciclado em `finally` | 1.280 px preserva a legibilidade de código de barras e de texto de cartela com folga, reduz o pico de memória de dezenas de MB para poucos MB e é a referência registrada na avaliação. Potência de 2 é exigência do decodificador. Reciclar em `finally` garante liberação também quando o ML Kit falha |
| D-03 | Aquisição é gravada **somente quando existe `data_aquisicao`**. Linha com qualquer valor monetário/loja/vendedor/moeda e **sem** data é **inválida** (novo código E009) e nada dela é gravado | `acquisition.date` é obrigatória no modelo. Gravar sem data é impossível; inventar a data viola I.9; ignorar os valores é exatamente a perda silenciosa que a feature elimina. Data sem preço é válida: preço desconhecido é `NULL`, nunca zero (I.9) |
| D-04 | `veiculo_real` é lido como **marca + modelo**: a primeira palavra vira a marca e o restante, o modelo. Texto com uma única palavra, ou `ano_veiculo_real` sem `veiculo_real`, torna a linha inválida (E010) | O contrato já descreve a coluna como "marca + modelo do veículo real" (`specs/001-diecast-collector/contracts/import-format.md`). Separar por espaço é a única leitura compatível com o contrato; completar o que falta inventando valor violaria I.9 e VI.4 |
| D-05 | Hierarquia de localização por profundidade: nível 1 = `CABINET`, 2 = `SHELF`, 3 = `CRATE`, 4 ou mais = `COMPARTMENT` | Cobre o exemplo do contrato ("Armário A > Estante 2 > Caixa 12"). O tipo é classificação de apresentação; o usuário pode reclassificar depois. Alternativa rejeitada: `CUSTOM` em todos os níveis perderia a intenção do arquivo |
| D-06 | `colecao` usa `>` para subcoleção; cada nível é criado com o fabricante da linha e o nível anterior como pai. A variante é vinculada à **coleção mais profunda** informada, por item de coleção de variante | Segue o contrato (`Premium > Car Culture`) e o modelo de `collection`/`collection_item`, que já suporta hierarquia e vínculo por variante. Vínculo é idempotente |
| D-07 | `marca` preenche `car_model.brand_id` quando estiver vazio; se o modelo já tem outra marca, a existente é **mantida** e a divergência fica registrada na auditoria | Nunca sobrescrever dado existente em silêncio (I.6/I.12). A importação completa o que falta, não corrige o catálogo |
| D-08 | `serie` e `cores_secundarias` entram no fingerprint **daqui para frente**, via `CreateVariantUseCase.calculateFingerprint`; variantes já gravadas **não** são recalculadas | O algoritmo já as considera; o defeito era a importação passar vazio. Recalcular exigiria migração e invalidaria fingerprints referenciados por backups — proibido pelo escopo |
| D-09 | Depois de `RestoreMode.MERGE`, o app **exige reinício do processo**, como o REPLACE: o cartão de resultado oferece apenas **Reiniciar app** e deixa de oferecer **Dispensar**; além disso, a camada de observação do Room é atualizada antes de o resultado ser exibido | A escrita do MERGE acontece por conexão paralela e não é detectada imediatamente pelo Room; o reinício continua sendo a ação oferecida e é determinístico, e a atualização explícita da observação garante que, se o usuário sair da tela sem reiniciar, nenhuma tela exiba dado anterior à mesclagem. A atualização usa apenas API pública do Room; se a versão em uso não expuser a operação, o plano MUST recusar a alternativa e voltar a exigir o fechamento do banco |
| D-10 | Nenhuma dependência nova; nenhuma mudança de esquema; nenhuma mudança no formato do backup | R.4/R.5/R.8 e o escopo aprovado da feature |
| D-11 | A importação não cria movimentação de localização nem qualquer evento histórico; a localização informada na criação é atributo inicial do exemplar | Movimentação é histórico de mudança; criar uma "movimentação inicial" para importação seria registrar um fato que não aconteceu. A trilha de auditoria registra a criação do exemplar e os valores importados |
| D-12 | A correspondência de nome de entidade auxiliar ignora **caixa** e espaços nas pontas, mas respeita **acento** | "Hot Wheels" e "hot wheels" são o mesmo fabricante; "Série" e "Serie" são grafias que o catálogo deve poder distinguir, e a decisão é do usuário. Somente entidades **ativas** são reaproveitadas; homônima arquivada não é reativada por importação (Art. I.7) |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Importar planilha completa e reencontrar tudo no app (Priority: P1)

O colecionador exporta a planilha que mantinha fora do aplicativo, com preço, frete, loja, localização, série, coleção, marca, veículo real e cores secundárias, e importa o arquivo. Depois de confirmar a pré-visualização, abre um exemplar importado e encontra **todos** os dados que preencheu: aquisição com data e valores, localização na hierarquia certa, série, coleção, marca, veículo real e cores. Nenhuma coluna validada é descartada.

**Why this priority**: é perda silenciosa de dado do colecionador — o defeito mais grave que a constituição reconhece (I.6). Sem isso, a importação "funciona" apenas na aparência.

**Independent Test**: importar um CSV de uma linha com as 30 colunas preenchidas e conferir, no banco e nas telas, aquisição, localização, série, coleção, marca, veículo real, cores secundárias, variante e exemplar; repetir com XLSX equivalente.

**Acceptance Scenarios**:

1. **Given** uma instalação limpa e um arquivo com uma linha completa, **When** o usuário confirma a importação, **Then** nascem fabricante, modelo, marca, veículo real, série, coleção, localização e cores; o exemplar fica com a localização mais profunda; a aquisição fica com data ISO, preço/frete/desconto em centavos, moeda, loja e vendedor; a variante fica com série e cores secundárias.
2. **Given** o mesmo arquivo importado com a **mesma** `codigo_interno`, **When** o usuário importa de novo, **Then** nenhum exemplar, aquisição, item de coleção ou cor secundária é duplicado; a contagem de ignorados é informada.
3. **Given** duas linhas idênticas exceto pela `serie`, **When** a importação é aplicada, **Then** nascem **duas variantes** distintas (fingerprints diferentes), cada uma com a sua série.
4. **Given** duas linhas idênticas exceto por `cores_secundarias`, **When** a importação é aplicada, **Then** nascem **duas variantes** distintas e cada uma tem exatamente as suas cores secundárias, sem repetição.
5. **Given** um arquivo com localização `Armário A > Estante 2 > Caixa 12`, **When** a importação é aplicada em uma base que já tem `Armário A > Estante 2`, **Then** só `Caixa 12` é criada, do tipo `CRATE`, sob `Estante 2`, e o exemplar aponta para ela.
6. **Given** um arquivo com `colecao = Premium > Car Culture`, **When** a importação é aplicada, **Then** as duas coleções são criadas (a segunda filha da primeira), o fabricante da linha é associado e a variante aparece na coleção mais profunda, uma única vez.
7. **Given** um modelo existente com marca `Mattel` e uma linha com `marca = Hot Wheels`, **When** a importação é aplicada, **Then** a marca existente é preservada, nada é sobrescrito e a divergência fica na auditoria.

---

### User Story 2 - Fotografar, escolher da galeria e ler código sem travar a tela (Priority: P1)

O usuário tira uma foto, escolhe uma imagem de 12 MP da galeria ou fotografa uma embalagem para ler o código de barras. A tela permanece respondendo durante a leitura do arquivo, mostra que está trabalhando e conclui a revisão ou a leitura sem travar e sem fechar o app por falta de memória, mesmo em aparelho modesto.

**Why this priority**: bloqueio da thread principal e OOM em foto de alta resolução são falhas de estabilidade (R.12/R.13) que impedem o fluxo de foto inteiro — e a foto é a base do cadastro.

**Independent Test**: com uma imagem grande, escolher pela galeria e observar o estado de carregamento, a resposta da interface e a conclusão da revisão; repetir na tela de código de barras; medir o pico de memória e a dimensão do bitmap decodificado.

**Acceptance Scenarios**:

1. **Given** o seletor de fotos aberto, **When** o usuário escolhe uma imagem de 12 MP, **Then** a interface continua respondendo, um estado de carregamento aparece enquanto os bytes são lidos e a revisão da foto abre ao final, com a imagem correta e sem rotação perdida.
2. **Given** a captura pela câmera concluída, **When** o arquivo temporário é lido, **Then** a leitura acontece fora da thread principal e o temporário continua sendo apagado depois.
3. **Given** uma imagem que não pode ser lida (URI revogada, arquivo removido), **When** a leitura falha, **Then** o usuário vê mensagem em pt-BR, a tela continua utilizável e nenhum estado de carregamento fica preso.
4. **Given** a foto de embalagem de 12 MP, **When** o código de barras é lido, **Then** a decodificação usa no máximo 1.280 px no maior lado, não ocorre `OutOfMemoryError` e o resultado é o mesmo de uma imagem pequena.
5. **Given** uma leitura de texto de cartela (OCR) sobre foto grande, **When** o reconhecimento termina — com sucesso ou falha —, **Then** o bitmap decodificado é liberado e a memória não cresce a cada tentativa.
6. **Given** texto do sistema em 200% e janela compacta, **When** o estado de carregamento aparece, **Then** ele é legível, não desloca os botões de forma inalcançável e mantém rótulo semântico.

---

### User Story 3 - Restaurar backup sem lixo no cache e sem dados velhos na tela (Priority: P2)

O usuário inspeciona um pacote, confirma a restauração, ou mescla o backup com a coleção atual. Ao terminar, o app não guarda cópias integrais do pacote no cache, e o modo mesclar não deixa a sessão exibindo dados antigos: o app pede reinício, como já faz na substituição total. Se o usuário desistir da restauração pendente, o temporário também é removido.

**Why this priority**: R.6 exige restauração confiável e testada; cache acumulado consome armazenamento do aparelho e a inconsistência pós-mesclagem mostra dado errado sem aviso.

**Independent Test**: inspecionar um pacote grande e verificar que o arquivo temporário existe durante o fluxo e não existe ao final; dispensar uma restauração pendente e verificar o cache; mesclar e verificar que só existe a ação de reiniciar e que, após reiniciar, os dados mesclados aparecem.

**Acceptance Scenarios**:

1. **Given** um pacote validado e a restauração confirmada, **When** ela termina com sucesso, **Then** nenhum arquivo `backup-restore-*` permanece no cache e o resumo é exibido com a ação de reiniciar.
2. **Given** uma restauração que falha por pacote inválido, **When** o erro é exibido, **Then** o temporário também foi removido, o banco e as fotos anteriores permanecem intactos e o usuário recebe mensagem acionável.
3. **Given** uma inspeção concluída e a restauração pendente, **When** o usuário escolhe **Cancelar**, **Then** o temporário é removido, nada é gravado e a tela volta ao estado inicial.
4. **Given** um pacote mesclado com sucesso, **When** o resultado aparece, **Then** a única ação oferecida é **Reiniciar app**, o texto explica que os dados mesclados só aparecem após reiniciar e não há caminho que mantenha a sessão exibindo o estado anterior.
5. **Given** o processo encerrado no meio de uma inspeção, **When** o app volta, **Then** uma varredura remove temporários órfãos `backup-restore-*` antes de qualquer nova operação de transferência.
6. **Given** uma auditoria de armazenamento após dez inspeções e restaurações, **When** o diretório de cache é inspecionado, **Then** não há nenhum pacote de backup residual.

---

### User Story 4 - Usar diálogos de tela cheia em qualquer aparelho sem quebrar a tela que os abriu (Priority: P2)

O usuário abre a revisão/edição de foto em um aparelho com navegação por gestos, com três botões, em tablet e em janela expandida, nos temas claro e escuro. O rodapé do diálogo fica acessível, nada fica sob a barra de navegação e, ao fechar o diálogo, a tela que o abriu continua tratando corretamente os seus próprios insets.

**Why this priority**: a correção atual apaga o listener da Activity ao fechar o diálogo e depende de uma dimensão privada do sistema; isso é regressão silenciosa em telas de foto (Art. VII.8, IV.6).

**Independent Test**: abrir e fechar o diálogo em aparelho com gestos e com três botões e confirmar que a tela hospedeira mantém o padding correto antes e depois; repetir em tablet, janela expandida, tema claro e escuro, fonte 200%.

**Acceptance Scenarios**:

1. **Given** a tela de foto aberta, **When** o diálogo de tela cheia fecha, **Then** o padding de insets da tela hospedeira permanece idêntico ao de antes da abertura, em gestos e em três botões.
2. **Given** navegação por gestos ativa, **When** o diálogo abre, **Then** o conteúdo e as ações do rodapé ficam acima da área de gesto e são tocáveis.
3. **Given** navegação com três botões, **When** o diálogo abre, **Then** o rodapé não fica sob a barra e nenhum botão fica parcialmente encoberto.
4. **Given** janela compacta (360 dp), média (700 dp) e expandida (1.000 dp), **When** o diálogo é aberto em retrato e paisagem, **Then** não há corte, sobreposição nem rolagem horizontal, e as ações principais permanecem alcançáveis.
5. **Given** tema claro e tema escuro, **When** o diálogo é aberto, **Then** o contraste do conteúdo e das ações atende ao mínimo de 4.5:1 e nenhum inset é aplicado duas vezes.

---

### User Story 5 - Busca reflete a foto nova imediatamente (Priority: P3)

O usuário está na busca, abre um resultado, troca a foto principal e volta. O cartão na busca mostra a foto nova sem precisar de outra busca, sem fechar a tela e sem reiniciar o app. O mesmo vale ao remover a foto ou ao adicionar a primeira foto de um exemplar.

**Why this priority**: é a menor das correções, mas é a única que o usuário percebe imediatamente como "dado errado" na tela principal de consulta.

**Independent Test**: com a busca aberta, alterar a foto principal por outra tela, voltar e comparar a miniatura do cartão; repetir removendo a foto.

**Acceptance Scenarios**:

1. **Given** uma busca aberta com um resultado, **When** a foto principal daquele exemplar é trocada, **Then** o cartão passa a mostrar a nova foto sem nova consulta do usuário.
2. **Given** uma busca aberta, **When** a foto principal é removida, **Then** o cartão deixa de exibi-la e cai para a próxima foto disponível ou para o estado sem foto.
3. **Given** um exemplar sem foto visível na busca, **When** uma foto principal é adicionada, **Then** o cartão passa a exibi-la sem recarregar a tela.
4. **Given** duas telas de busca abertas (janela dividida ou dobra), **When** a foto muda, **Then** as duas são atualizadas.

---

### Edge Cases

- **Importação — aquisição parcial**: `preco` sem `data_aquisicao` → linha inválida (E009), nada gravado, e o relatório explica que a data é obrigatória; `data_aquisicao` sem valores monetários → aquisição válida com preço/frete/desconto `NULL` e moeda `BRL`; `moeda` sem demais dados e sem data → também E009.
- **Importação — valores monetários**: vírgula ou ponto aceitos; mais de duas casas decimais são arredondadas para centavos (meio para cima); negativo continua E008; texto não numérico continua E002.
- **Importação — `veiculo_real`**: com duas ou mais palavras, a primeira é a marca e o restante o modelo; com uma palavra, E010; `ano_veiculo_real` sem `veiculo_real` também E010.
- **Importação — hierarquia de localização**: nível vazio continua E007 e invalida a linha; nome acima de 120 caracteres continua E006; profundidade acima de 4 usa `COMPARTMENT`; localização homônima arquivada não é reutilizada nem reativada — cria-se uma nova ativa sob o mesmo pai.
- **Importação — série/coleção/marca/cor**: nome igual sem diferenciar caixa é reaproveitado; entidade homônima arquivada não é reutilizada; cor secundária repetida na mesma linha é deduplicada; `cor_principal` igual a uma cor secundária não duplica o vínculo nem entra duas vezes no fingerprint.
- **Importação — coleção sem hierarquia**: `colecao = JDM Favoritos` cria/usa a coleção raiz e vincula a variante; coleção já contendo a variante não ganha segundo item.
- **Importação — duplicata**: linha com `codigo_interno` existente continua sendo contada como ignorada e não grava aquisição/localização/coleção/série daquela linha; duplicata dentro do arquivo idem.
- **Importação — arquivo sem `codigo_interno`**: a idempotência continua sendo a atual (não é por linha); a spec **não** promete importação idempotente nesse caso, e o comportamento MUST NOT piorar.
- **Importação — falha inesperada no meio do lote**: nada do lote é gravado (FR-139 preservado), inclusive aquisições, localizações e vínculos criados nas linhas anteriores.
- **Importação — catálogo antigo**: variante importada antes desta feature mantém o fingerprint antigo e continua única e válida; reimportar o mesmo arquivo com `codigo_interno` não cria variante nova, porque a linha é ignorada antes da resolução de variante.
- **Foto — seletor cancelado**: nenhum estado de carregamento fica ativo e nenhum temporário é criado.
- **Foto — leitura falha**: mensagem em pt-BR, temporário da câmera removido, nenhuma revisão aberta com conteúdo vazio.
- **Foto — captura durante rotação**: o estado de carregamento não é perdido nem vira tela branca; a revisão abre quando a leitura termina; nenhuma permissão é solicitada de novo sem ação do usuário.
- **ML Kit — imagem pequena**: nenhuma amostragem é aplicada (fator 1), sem perda de qualidade de leitura.
- **ML Kit — imagem com dimensão ímpar ou EXIF rotacionado**: a amostragem não altera a orientação percebida; o resultado é o mesmo.
- **ML Kit — falha do scanner**: bitmap reciclado, erro de reconhecimento tipado, tela oferece o caminho manual.
- **Backup — cancelar inspeção antes de terminar**: nenhum temporário sobra; se o worker concluir depois, o arquivo é removido mesmo assim.
- **Backup — duas operações concorrentes**: a política de trabalho único continua impedindo duplicidade; a limpeza não apaga o arquivo de uma restauração em andamento.
- **Backup — restauração em andamento**: o arquivo temporário só é apagado depois que o worker terminou de usá-lo, em sucesso ou falha.
- **Backup — processo morto no meio**: a varredura de temporários órfãos na próxima operação remove os resíduos.
- **Backup — mesclagem sem reiniciar**: não existe caminho de interface que mantenha a sessão após mesclar; voltar pelo sistema e reabrir o app equivale a reiniciar para a leitura dos dados.
- **Diálogo — API 26 a 29**: quando a janela do diálogo não reporta inset inferior, o app não inventa altura por recurso interno; o conteúdo continua alcançável pela própria janela e o comportamento é verificado em teste instrumentado.
- **Diálogo — acessibilidade**: fonte 200%, TalkBack e D-pad mantêm foco visível, rótulos e ordem coerente; nenhum inset aplicado em dobro.
- **Busca — foto trocada em outra janela**: todas as buscas abertas reagem, sem cópia local de estado.
- **Busca — muitas fotos**: a reemissão não dispara consulta por linha nem altera a ordenação de resultados.

## Requirements *(mandatory)*

> Numeração a partir de FR-601 para não colidir com as especificações 001–007 (a 005 usa FR-3xx, a 006 FR-4xx e a 007 FR-5xx).

### Leitura de imagens fora da thread principal

- **FR-601**: A leitura dos bytes de uma imagem escolhida ou capturada MUST ocorrer fora da thread principal; nenhuma operação de `ContentResolver`/fluxo de arquivo MUST bloquear a interface (R.12).
- **FR-602**: Enquanto a leitura estiver em andamento, a superfície MUST indicar carregamento com rótulo semântico e MUST impedir uma segunda leitura concorrente da mesma origem, sem travar os demais controles da tela.
- **FR-603**: A falha de leitura (URI revogada, arquivo ausente, permissão negada, conteúdo vazio) MUST produzir mensagem em pt-BR acionável, MUST encerrar o estado de carregamento e MUST NOT abrir revisão, leitura ou captura com conteúdo vazio; o temporário da câmera MUST ser removido (IV.4, V.6).
- **FR-604**: A captura MUST preservar o comportamento atual de revisão, edição, "tirar novamente" e cancelamento; os bytes entregues MUST ser os mesmos do arquivo lido, sem recompressão adicional (D-01).

### Decodificação segura para reconhecimento

- **FR-605**: A decodificação de imagem para código de barras e para OCR MUST amostrar a imagem antes de carregá-la na memória, por fator de potência de 2 derivado das dimensões de origem e de destino, com a maior dimensão resultante **≤ 1.280 px**; imagem menor que o limite MUST ser decodificada sem amostragem (D-02).
- **FR-606**: O bitmap decodificado MUST ser liberado explicitamente ao final do processamento, **inclusive** quando o provedor falhar ou lançar erro; nenhuma referência ao bitmap MUST sobreviver à chamada de reconhecimento.
- **FR-607**: O reconhecimento MUST continuar funcionando offline, produzindo sugestões com confiança e sem gravar no catálogo (VI.4, VI.10, R.11); a amostragem MUST NOT alterar o valor lido de um código de barras legível.
- **FR-608**: Quando a decodificação falhar (arquivo inválido, memória insuficiente, erro do provedor), o resultado MUST ser "não identificado" com erro tipado, e a tela MUST oferecer o caminho manual sem encerrar o app (V.6, VI.4).

### Persistência completa da importação

- **FR-609**: Toda coluna aceita e validada pela importação MUST ser persistida ou explicitamente rejeitada com erro na linha; nenhuma coluna MUST ser descartada em silêncio (Art. I.6, FR-134–FR-139).
- **FR-610**: A gravação de uma linha MUST ocorrer na mesma transação do lote e MUST incluir, quando informados: fabricante, modelo (com marca, veículo real e tipo de carroceria/material), variante (série, cor principal, cores secundárias, rodas, base, decoração, ano, número de coleção, código de fabricante, embalagem), exemplar (condição, embalagem, código interno, observações, localização), aquisição e vínculo de coleção.
- **FR-611**: A aquisição MUST ser gravada quando a linha informar `data_aquisicao`, com data normalizada para `AAAA-MM-DD`, valores monetários convertidos exatamente para centavos, moeda padrão `BRL` e loja/vendedor quando informados; campos não informados MUST ser `NULL`, nunca zero ou texto vazio (Art. I.9, I.11).
- **FR-612**: Linha que informe qualquer dado de aquisição **sem** `data_aquisicao` MUST ser inválida, MUST NOT gravar nada e MUST constar no relatório com código próprio (E009) e mensagem em pt-BR que diga qual campo falta (D-03).
- **FR-613**: `localizacao` MUST ser interpretada como hierarquia separada por `>`; cada nível MUST ser reaproveitado quando existir localização **ativa** com o mesmo nome e o mesmo pai, ou criado na mesma transação, com o tipo por profundidade definido em D-05; o exemplar MUST apontar para o nível mais profundo (FR-088–FR-095 preservados).
- **FR-614**: Hierarquia com nível vazio, nome acima do limite ou texto que não forme hierarquia válida MUST invalidar a linha com o código existente (E007/E006), sem criar localização parcial.
- **FR-615**: `serie` MUST resolver ou criar a série do fabricante da linha, reaproveitando série ativa de mesmo nome na raiz desse fabricante, e MUST vinculá-la à variante e ao fingerprint (D-08).
- **FR-616**: `colecao` MUST resolver ou criar a hierarquia de coleções (`>` = subcoleção), associando o fabricante da linha, e MUST vincular a variante à coleção mais profunda por item de coleção, de forma idempotente (FR-049–FR-056 preservados, D-06).
- **FR-617**: `marca` MUST resolver ou criar a marca do fabricante da linha e MUST preencher o modelo quando ele não tiver marca; marca existente divergente MUST ser preservada e a divergência MUST constar na trilha de auditoria (D-07, Art. I.8).
- **FR-618**: `veiculo_real` MUST ser resolvido ou criado como veículo real (marca = primeira palavra, modelo = restante) e vinculado ao modelo quando este não tiver veículo real; `ano_veiculo_real` MUST ser gravado no veículo real. Texto incompleto ou ano sem veículo real MUST invalidar a linha com código próprio (E010) (D-04).
- **FR-619**: `cores_secundarias` MUST ser lida como lista separada por `;`, com nomes aparados, vazios descartados e repetições deduplicadas; cada cor MUST ser resolvida ou criada e vinculada à variante, entrando no fingerprint como conjunto ordenado, sem repetição (FR-035, FR-040).
- **FR-620**: A identidade da variante MUST considerar série e cores secundárias informadas; linhas que difiram apenas nesses atributos MUST gerar variantes distintas; variantes já existentes MUST NOT ser recalculadas nem reescritas (D-08, I.12).
- **FR-621**: A importação MUST NOT sobrescrever valor existente divergente em modelo, variante, exemplar, aquisição ou vínculo; o que já existe é preservado e o que falta é completado, com a decisão registrada na auditoria (I.6, I.8).
- **FR-622**: Cada exemplar importado MUST gerar trilha de auditoria na mesma transação, com origem identificada como importação, registrando a criação e os valores relevantes gravados (preço, avaliação inexistente, condição, localização, vínculo de variante) (I.8).
- **FR-623**: O índice de busca MUST refletir os dados importados ao final do lote — modelo, veículo real, série, coleção e fabricante — sem depender de reinício do app nem de reconstrução manual (FR-114–FR-122).
- **FR-624**: A pré-visualização MUST informar, antes da confirmação, as entidades auxiliares que serão criadas — fabricantes, modelos, variantes, cores, séries, coleções, marcas, veículos reais e localizações —, para que nenhuma criação automática surpreenda o usuário (FR-136; D-05, D-06).
- **FR-625**: Entidade auxiliar homônima **arquivada** MUST NOT ser reutilizada nem reativada por importação; uma nova entidade ativa é criada (Art. I.7).
- **FR-626**: A importação MUST continuar atômica por lote; qualquer falha inesperada MUST desfazer o lote inteiro, incluindo aquisições, localizações, séries, coleções, marcas, veículos reais, cores e vínculos, e informar a linha que falhou (FR-139).
- **FR-627**: Repetir a importação de um arquivo cujos `codigo_interno` já existem MUST NOT duplicar exemplar, aquisição, localização, item de coleção, cor secundária, série, marca ou veículo real (FR-138).

### Ciclo de restauração de backup

- **FR-628**: Os arquivos temporários `backup-restore-*` criados no cache para inspecionar/restaurar um pacote MUST ser removidos ao término da restauração, com sucesso **ou** falha (R.6, R.13).
- **FR-629**: Dispensar uma restauração pendente MUST remover o temporário correspondente; cancelar a inspeção ou falhar na inspeção MUST NOT deixar cópia do pacote no cache.
- **FR-630**: Resíduos de temporários de restauração deixados por processo encerrado MUST ser removidos na próxima operação de transferência, antes de criar um novo temporário, sem apagar o arquivo de uma operação em andamento.
- **FR-631**: Depois de `RestoreMode.MERGE` concluído com sucesso, o aplicativo MUST exigir reinício do processo para a sessão continuar, oferecendo **somente** a ação de reiniciar, sem caminho de interface que mantenha a sessão como fonte de verdade (D-09, FR-632).
- **FR-632**: A exigência de reinício MUST valer mesmo se o usuário voltar pelo sistema, reabrir a tela de backup ou navegar por outra tela; o aviso MUST explicar em pt-BR que os dados mesclados aparecem ao reiniciar (IV.4). Antes de o resultado ser exibido, as consultas reativas já abertas MUST refletir o estado mesclado, de modo que nenhuma tela mostre dado anterior à mesclagem mesmo que o reinício não aconteça.
- **FR-633**: O modo mesclar MUST continuar sem sobrescrever nada, preservando a contagem de inseridos, mantidos e ignorados, e sem alterar o formato do pacote ou a versão de esquema (FR-144).
- **FR-634**: Falha na restauração MUST manter banco e fotos anteriores e remover o temporário; nenhuma mensagem MUST expor caminho interno ou conteúdo de dado (V.6, III.8).

### Insets de diálogos adaptativos

- **FR-635**: O diálogo de tela cheia MUST NOT registrar, sobrescrever ou remover listener de insets da janela da Activity hospedeira; ao fechar o diálogo, o tratamento de insets da tela hospedeira MUST permanecer exatamente como estava (VII.8, VII.13).
- **FR-636**: Os insets do diálogo MUST ser derivados apenas da própria janela do diálogo e de leitura passiva das métricas/insets da janela (sem instalar listener na Activity); medidas por identificador privado de recurso (`navigation_bar_height` e equivalentes) MUST NOT ser usadas (Art. IV.6, VII.8).
- **FR-637**: Com navegação por gestos, três botões, barra oculta e recorte de câmera/dobra, nenhuma ação ou conteúdo obrigatório MUST ficar sob um inset, cortado ou fora da área tocável, nas classes de janela compacta, média e expandida, em retrato e paisagem (VII.5, VII.8).
- **FR-638**: Em versões de sistema que não reportem inset para a janela do diálogo, o aplicativo MUST NOT inventar altura por dimensão interna; o conteúdo MUST continuar alcançável pela própria janela e o comportamento MUST ser verificado em teste instrumentado (IV.6, VII.8).
- **FR-639**: A correção MUST preservar contraste, alvos de toque ≥ 48 dp, fonte do sistema até 200%, rótulos semânticos e ordem de foco, nos temas claro e escuro (IV.6, VII.10).

### Reatividade da busca

- **FR-640**: A consulta de resultados da busca MUST observar a tabela de fotos, de modo que incluir, remover, trocar o vínculo ou alterar a foto principal reemita o resultado em todas as telas de busca abertas (FR-114–FR-122).
- **FR-641**: A reemissão MUST preservar filtros, ordenação e paginação em memória existentes; MUST NOT introduzir consulta por linha nem alterar o conjunto de resultados por causa da foto.
- **FR-642**: A atualização MUST ocorrer sem ação do usuário e sem reiniciar o app, inclusive com duas instâncias da busca abertas (janela dividida/dobra) (VII.1).

### Preservação, compatibilidade e documentação

- **FR-643**: A feature MUST NOT criar ou alterar esquema Room, migração, índice, tabela, coluna, `applicationId`, `app_name` ou formato/versão do pacote de backup (Art. I.10, R.8, IP.4).
- **FR-644**: A feature MUST NOT adicionar dependência, permissão, serviço externo ou telemetria (R.4, R.5, VI.10).
- **FR-645**: A feature MUST NOT alterar regra de negócio de catálogo, coleção, localização, financeiro, negociação ou reconhecimento além do necessário para persistir o que já foi validado; comportamento existente fora deste escopo MUST permanecer idêntico (V.4).
- **FR-646**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, marcado como ignorado ou afrouxado para liberar a entrega (V.4).
- **FR-647**: O contrato `specs/001-diecast-collector/contracts/import-format.md` MUST ser atualizado com as regras de aquisição parcial (E009), veículo real (E010), criação automática de entidades auxiliares, tipos de localização por profundidade e vínculo de coleção (Art. I.8, documentação no G6).
- **FR-648**: A documentação de usuário afetada (`docs/manual/MANUAL_USUARIO_COMPLETO.md` e `specs/002-manual-usuario/inventario.md`, capítulos de importação e backup) MUST deixar explícito o que a importação grava, o que exige data de aquisição, o que acontece ao mesclar backup e que a busca reflete a foto atual.

### Requisitos não funcionais

- **NFR-601**: A leitura de uma imagem de 12 MP MUST NOT bloquear a thread principal por mais de um quadro perceptível; a interface MUST permanecer responsiva durante a leitura (R.12, VII.5).
- **NFR-602**: A decodificação para ML Kit MUST limitar o pico de bitmap a ≤ 1.280 px no maior lado e a memória liberada ao fim de cada leitura; cem leituras consecutivas de 12 MP MUST NOT elevar a memória residente de forma crescente (R.13).
- **NFR-603**: A importação de 10.000 linhas MUST continuar concluindo dentro do limite atual de volume (contrato: 10.000 linhas/20 MB) e MUST NOT criar consulta por linha além das resoluções necessárias por entidade informada; nenhuma resolução MUST varrer o catálogo inteiro quando houver consulta por chave natural disponível (R.7).
- **NFR-604**: O cache do aplicativo MUST NOT conter pacotes de backup após o fim de qualquer operação, medido por inspeção do diretório (R.13).
- **NFR-605**: Após mesclar, o estado exibido MUST corresponder ao banco imediatamente após reiniciar; nenhuma tela MUST exibir contagem anterior ao mesclar depois do reinício (Art. I.6).
- **NFR-606**: Nenhum requisito MUST introduzir aviso novo de Lint para os arquivos alterados; os avisos atuais de `DialogInsets` (`InternalInsetResource`, `DiscouragedApi`, `ModifierFactoryExtensionFunction`) MUST ser eliminados (V.1).
- **NFR-607**: Tudo MUST funcionar offline e sem permissão nova (VI.10, R.9).
- **NFR-608**: A arquitetura MUST ser preservada: regra de importação em serviço de dados, sem regra de negócio em Composable; `core:ui` sem dependência de `core:data`; ViewModels expondo estado/intenção (II.1–II.6, VII.13).
- **NFR-609**: Erros novos MUST ser tipados e com mensagem pt-BR correlacionável no log, sem dado sensível (V.6, V.7).

### Key Entities

- **Linha de importação**: registro tipado e validado do arquivo, com os 30 campos aceitos, problemas por campo e marca de duplicata.
- **Aquisição**: dados financeiros do exemplar (data, preço, frete, desconto em centavos, moeda, loja, vendedor), 1:1 com o exemplar; existe apenas com data.
- **Localização**: nó de hierarquia livre (`parent_id`), com tipo e nome; a importação cria os níveis ausentes e vincula o exemplar ao mais profundo.
- **Série**: agrupamento editorial do fabricante, hierárquico; entra na identidade da variante.
- **Coleção / Item de coleção**: agrupamento curatorial hierárquico, que pode apontar para modelo ou variante; a importação vincula a variante à coleção informada.
- **Marca**: marca comercial dentro do fabricante, única por fabricante; pertence ao modelo.
- **Veículo real**: carro do mundo real (marca, modelo, ano), reutilizável entre modelos.
- **Cor / Cor secundária de variante**: cor principal da variante e conjunto de cores secundárias que participa da identidade da variante.
- **Variante**: versão distinta do modelo, identificada por fingerprint dos atributos que a distinguem (inclui série e cores secundárias).
- **Exemplar**: unidade física importada, com código interno, condição, embalagem, observações e localização.
- **Trilha de auditoria**: registro append-only da criação e dos valores gravados pela importação, com origem.
- **Índice de busca**: índice textual derivado, que deve refletir o que a importação gravou.
- **Temporário de restauração**: cópia do pacote no cache, com ciclo de vida limitado à inspeção/restauração.

## Regras de negócio

- **BR-601**: Nenhuma coluna validada pode ser ignorada; ou é gravada, ou a linha é rejeitada com motivo.
- **BR-602**: Aquisição sem data não existe; dados de aquisição sem data invalidam a linha, e data sem valores grava aquisição com valores desconhecidos.
- **BR-603**: Valor monetário é convertido para centavos com duas casas; ausência é `NULL`, nunca zero.
- **BR-604**: Reconhecimento é assistente: sugere, não grava; e a amostragem de imagem nunca muda o valor lido de um código legível.
- **BR-605**: Entidade auxiliar só é reaproveitada se estiver ativa e for homônima sem diferenciar caixa; homônima arquivada não é reativada.
- **BR-606**: A importação completa o catálogo, nunca corrige nem sobrescreve valor existente divergente; divergência vai para a auditoria.
- **BR-607**: A identidade da variante inclui série e cores secundárias; importações futuras respeitam isso e as variantes existentes permanecem como estão.
- **BR-608**: O lote de importação é atômico: ou todas as linhas válidas entram com todos os seus dados, ou nada entra.
- **BR-609**: A idempotência da importação é por `codigo_interno`; sem ele, a importação não promete idempotência (comportamento atual preservado).
- **BR-610**: Pacote de restauração só existe no cache enquanto a operação que o usa está viva.
- **BR-611**: Depois de mesclar, a sessão não é fonte de verdade: só o processo reiniciado mostra o banco mesclado.
- **BR-612**: Um diálogo não altera o estado de insets da janela que o hospeda.
- **BR-613**: A busca mostra a foto atual do exemplar sem exigir nova consulta.

## Fluxos de navegação e de dados

| Origem | Ação | Efeito |
|---|---|---|
| Importação → pré-visualização | Confirmar lote | Grava, na mesma transação, catálogo, variante, exemplar, aquisição, localização, coleção, série, marca, veículo real, cores secundárias, auditoria e índice |
| Importação → pré-visualização | Cancelar | Nada é gravado; nenhuma entidade auxiliar é criada |
| Fotos → galeria/câmera | Escolher/capturar | Leitura em I/O com carregamento → revisão → salvar entrega bytes ao fluxo atual |
| Fotos → edição | Abrir/fechar diálogo | Insets apenas da janela do diálogo; listener da Activity intocado |
| Ajustes → Backup | Inspecionar e restaurar | Temporário usado e removido ao final (sucesso/falha) |
| Ajustes → Backup | Cancelar restauração pendente | Temporário removido; estado inicial |
| Ajustes → Backup | Mesclar | Temporário removido; resultado exige reinício |
| Busca | Foto alterada em qualquer tela | Resultado reemitido em todas as buscas abertas |

Nenhuma rota nova é criada e nenhuma navegação muda de destino nesta feature.

## Success Criteria *(mandatory)*

- **SC-601**: Em 100% das linhas válidas de um arquivo com as 30 colunas preenchidas, todos os valores informados são recuperáveis no banco e nas telas (aquisição, localização, série, coleção, marca, veículo real e cores secundárias), verificado por teste de importação para CSV e para XLSX.
- **SC-602**: Em 100% dos casos, linha com dado de aquisição sem data é rejeitada com código e mensagem que apontam o campo faltante, e nenhum valor dessa linha é gravado.
- **SC-603**: Duas linhas que difiram apenas por série geram duas variantes em 100% dos casos; o mesmo vale para cores secundárias. Nenhum fingerprint de variante preexistente muda (verificado por comparação antes/depois).
- **SC-604**: Importar o mesmo arquivo duas vezes mantém as contagens de exemplar, aquisição, item de coleção, localização, marca, veículo real e cor secundária idênticas às da primeira importação.
- **SC-605**: Falha forçada no meio do lote deixa o banco exatamente como antes (0 linhas do lote, 0 entidades auxiliares novas), em 100% das tentativas.
- **SC-606**: A importação de 10.000 linhas conclui sem bloquear a interface e sem exceder o limite de memória observado antes da mudança, medido com comando reproduzível.
- **SC-607**: Com imagem de 12 MP, a leitura na captura e no scanner não bloqueia a thread principal (nenhum quadro perdido na animação de carregamento durante a leitura) e o estado de carregamento aparece em 100% das leituras.
- **SC-608**: O bitmap enviado ao ML Kit tem no máximo 1.280 px no maior lado em 100% das leituras, e 100 reconhecimentos consecutivos de 12 MP não elevam a memória residente de forma crescente.
- **SC-609**: Após qualquer restauração (sucesso ou falha) e após dispensar uma restauração pendente, o cache contém 0 arquivos `backup-restore-*`; após processo encerrado no meio, a próxima operação remove o resíduo.
- **SC-610**: Depois de mesclar, 0 caminhos de interface permitem permanecer na sessão exibindo dados anteriores; após reiniciar, as contagens do banco e da tela coincidem em 100% dos casos.
- **SC-611**: Fechar qualquer diálogo de tela cheia não altera os insets da tela hospedeira em 100% das combinações verificadas (gestos/três botões × claro/escuro × compacta/média/expandida), e nenhum conteúdo do diálogo fica sob inset.
- **SC-612**: Alterar a foto principal reemite a busca aberta em menos de **300 ms** após a gravação, sem ação do usuário e sem recarregar a tela, em 100% das tentativas (inclusive duas buscas abertas).
- **SC-613**: `git diff` comprova ausência de mudança em esquema Room, migrações, `applicationId`, `app_name`, versão do pacote de backup e dependências.
- **SC-614**: A suíte existente permanece verde (0 falhas; nenhum teste removido, ignorado ou afrouxado) e os novos testes passam.
- **SC-615**: O relatório de Lint não apresenta avisos novos nos arquivos alterados e não apresenta mais `InternalInsetResource`, `DiscouragedApi` e `ModifierFactoryExtensionFunction` em `DialogInsets`; as telas de diálogo passam em 360 dp, 700 dp e 1.000 dp, retrato e paisagem, fonte 100% e 200%.

## Testes e verificação

**Unitários / de repositório em `:core:data` (e `:core:domain` para a identidade da variante)**

| Alvo | Verificação |
|---|---|
| Importação CSV/XLSX com 30 colunas | Cada campo informado chega ao banco: aquisição (data, centavos, moeda, loja, vendedor), localização hierárquica (reuso e criação por nível), série, coleção e item de coleção, marca no modelo, veículo real e cores secundárias; contagens de criação do resultado e da pré-visualização |
| Regras de borda | E009 (aquisição sem data, incluindo moeda/loja isoladas), E010 (`veiculo_real` de uma palavra, ano sem veículo), E007/E006 inalterados, arredondamento de centavos, deduplicação de cor, homônimo arquivado não reutilizado |
| Identidade de variante | Séries diferentes → variantes diferentes; cores secundárias diferentes → variantes diferentes; mesmo conjunto em ordem diferente → mesma variante; fingerprint de variante existente inalterado |
| Atomicidade e idempotência | Falha no meio do lote reverte tudo; reimportação não duplica; duplicata por código interno não grava dados parciais |
| Auditoria e busca | Trilha criada com origem de importação; índice reflete série/coleção/veículo real/fabricante após o lote |
| Reatividade da busca | `observeResults` reemite ao inserir, remover e trocar foto principal (Room em memória + coleta do `Flow`) |
| Política de amostragem de imagem | Fator calculado por dimensões (12 MP, 8 MP, 2 MP, 800 px), sempre potência de 2 e maior lado ≤ 1.280 px; imagem pequena sem amostragem |
| Backup — cache | Ciclo de vida do temporário: criado na inspeção, removido no sucesso, na falha e ao dispensar; varredura de órfãos não apaga operação viva |

**Instrumentados (Android/Compose)**

| Alvo | Verificação |
|---|---|
| Captura/leitura de imagem | Leitura de URI fora da thread principal (resolvedor falso registra a thread), estado de carregamento visível, falha com mensagem em pt-BR e temporário da câmera removido |
| ML Kit com imagem grande | Imagem de 12 MP decodificada com limite, sem OOM, bitmap reciclado após sucesso e após falha |
| Restauração | Fluxo de inspeção/restauração/limpeza no `TransferWorker`; cartão de mesclagem só com reiniciar; ausência do temporário ao final |
| Diálogos e insets | Abertura/fechamento do diálogo em janela compacta e expandida, claro e escuro, gestos e três botões; hospedeira mantém insets; rodapé alcançável; fonte 200% |
| Busca | Foto trocada reflete no cartão de busca aberto; duas buscas abertas (multijanela) |
| Regressão | `CsvImportContractTest`, `CsvImportServiceTest`, `ImportScaleTest`, `SearchRepositoryTest`, `SearchIndexTest`, `PhotoRepositoryTest`, `BackupServiceTest`, `RestorePerformanceTest`, `BackupIntegrityTest`, `BackupScreenTest`, `TransferWorkerTest`, `PhotoCaptureTest`, `PhotoReviewDialogTest`, `BarcodeScanScreenTest`, `RecognitionProviderTest`, `MultiWindowTest`, `ResponsiveCapturesTest`, `AppShellResponsiveTest` e a suíte completa |

**Lint**: `./gradlew :app:lintDebug` sem avisos novos e sem os três avisos de `DialogInsets` citados em NFR-606.

## Impacto na arquitetura

| Módulo | Alteração prevista | Tipo |
|---|---|---|
| `core:data` (import) | `CsvImportService.apply` passa a resolver/criar e gravar aquisição, localização, série, coleção/item, marca, veículo real e cores secundárias na transação do lote; `CsvImportPipeline` ganha E009/E010 e contagens de criação; novas leituras por chave natural nos DAOs existentes (marca por fabricante+nome, série raiz por fabricante+nome, coleção por pai+nome, veículo real por marca+modelo+ano, localização por pai+nome) | Regra de aplicação + leituras |
| `core:data` (reconhecimento) | Amostragem por limite e reciclagem de bitmap em `MlKitBarcodeProvider`/`MlKitTextProvider`, com política de amostragem testável isoladamente | Correção |
| `core:data` (backup) | `FileBackupService`/`TransferWorker`: nenhuma mudança de formato; limpeza do temporário no fim e varredura de órfãos, sob responsabilidade de quem criou | Correção |
| `core:data` (busca) | `SearchDao.observeResults` declara `PhotoEntity` nas entidades observadas | Correção |
| `app` (fotos/scan) | Leitura de URI em I/O com estado de carregamento e erro; escopo de corrotina do composable, sem vazamento ao sair da tela | Correção de fluxo |
| `app` (backup) | `BackupViewModel` remove o temporário em `dismissPending`; tela de mesclagem passa a oferecer apenas reiniciar | Apresentação |
| `app` (diálogos) | `dialogInsetsPadding` deixa de tocar na janela da Activity e de usar identificador de recurso; passa a combinar insets da janela do diálogo e leitura passiva de métricas | Apresentação |
| `core:domain` | Nenhuma regra nova; `calculateFingerprint` continua com a mesma assinatura e algoritmo (apenas passa a receber valores reais da importação) | Sem mudança estrutural |
| Contrato e documentação | `contracts/import-format.md` (E009/E010 e regras de criação automática), manual e inventário | Documentação |

**Banco de dados**: **nenhuma migração**. Todas as tabelas e colunas necessárias já existem no esquema v4. As novas leituras usam consultas por chave natural sobre colunas existentes, sem índice novo justificado por medição (NFR-603). A única mudança de identidade de variante é a **entrada** correta de série e cores secundárias em importações futuras; variantes existentes não são tocadas.

**Compatibilidade**: pacotes de backup antigos continuam válidos (mesmo formato, mesma versão de esquema); coleções já importadas continuam íntegras, ainda que sem os dados descartados; nenhum dado é reinterpretado.

## Riscos e possíveis regressões

| Risco | Impacto | Mitigação prevista |
|---|---|---|
| Importação criar entidade auxiliar errada (localização/coleção/série) | Catálogo poluído | Reuso por chave natural e caso-insensível, tipos por profundidade documentados, contagens na pré-visualização e teste de reuso |
| Fingerprint mudar para importações futuras | Variantes duplicadas em reimportação | Resolução por `codigo_interno` antes da variante; nenhum recálculo retroativo; teste comparando fingerprint existente |
| Nova regra de aquisição (E009) rejeitar arquivos que antes "importavam" | Usuário vê erro novo | É rejeição explícita de dado que seria perdido; mensagem aponta o campo, relatório exportável e contrato atualizado |
| Lote maior (aquisição + localização + coleção por linha) ficar lento | Importação de 10.000 linhas | Leituras por chave natural, cache das resoluções já feitas no lote, medição em `ImportScaleTest` |
| Amostragem reduzir leitura de código pequeno | Código não lido | Limite de 1.280 px só reduz quando a origem excede; teste com imagem grande e pequena e mesmo resultado |
| Estado de carregamento preso em falha/rotação | Tela travada na percepção do usuário | Estado derivado do fluxo de leitura, limpeza em falha e cancelamento, teste instrumentado |
| Limpeza de cache apagar arquivo de restauração em andamento | Restauração falha | Limpeza restrita a arquivos da própria operação/já concluídos e varredura de órfãos só antes de nova operação |
| Mesclagem exigir reinício irritar o usuário | Fricção | Mesma fricção já aceita no REPLACE; texto explica que os dados mesclados aparecem ao reiniciar |
| Diálogo ficar sem inset inferior em API antiga | Rodapé sob a barra | Verificação em API 26–29 em teste instrumentado; sem altura inventada, o conteúdo continua alcançável pela janela |
| `PhotoEntity` observada aumentar reemissões | Custo de consulta | Uma tabela a mais na lista de invalidação; sem consulta por linha e com medição de busca existente mantida |
| Regressão em fluxos existentes de foto/backup/busca | Quebra de função estável | Suíte completa, incluindo os testes nomeados em §Testes e verificação |

**Dependências**: nenhuma externa ou nova. Depende dos módulos e telas existentes, do `ImageStore`/`PhotoProcessor` (sem alteração), do Room v4 e do WorkManager atual.

## Matriz de rastreabilidade

| Item do pedido | Regra | Requisitos | Critérios | Verificação prevista |
|---|---|---|---|---|
| 1 — Leitura de fotos fora da Main Thread | BR-604 / R.12 | FR-601, FR-602, FR-603, FR-604 | SC-607 | Instrumentado com resolvedor falso + teste de estado de carregamento |
| 1 — Decodificação segura no ML Kit | BR-604 / R.11, R.13 | FR-605, FR-606, FR-607, FR-608 | SC-608 | Unitário da política de amostragem + instrumentado com 12 MP e reciclagem |
| 2 — Persistência completa da importação | BR-601–BR-603, BR-608 / Art. I, FR-134–FR-139 | FR-609–FR-627 | SC-601–SC-606 | `CsvImportServiceTest`, `CsvImportContractTest`, `ImportScaleTest` (CSV e XLSX) |
| 2 — Regras de borda de entidades auxiliares e aquisição parcial | BR-602, BR-605, BR-606 | FR-611–FR-618, FR-625 | SC-602, SC-604 | Unitário de importação + contrato atualizado |
| 2 — Série e cores secundárias no fingerprint | BR-607 | FR-615, FR-619, FR-620 | SC-603 | Unitário de domínio/dados |
| 2 — Atomicidade, auditoria e índice | BR-608, I.8 | FR-622, FR-623, FR-626, FR-627 | SC-604, SC-605 | Unitário de dados (`AuditLogWriter`, `SearchIndexTest`) |
| 3 — Limpeza de temporários | BR-610 / R.6 | FR-628, FR-629, FR-630, FR-634 | SC-609 | Unitário/instrumentado do worker e do ViewModel |
| 3 — Consistência pós-mesclagem | BR-611 | FR-631, FR-632, FR-633 | SC-610 | Instrumentado de tela + inspeção de banco após reinício |
| 4 — Insets de diálogos | BR-612 / Art. IV, VII | FR-635–FR-639 | SC-611, SC-615 | Instrumentado por classe de janela, tema e modo de navegação + Lint |
| 5 — Reatividade da busca | BR-613 / Art. II | FR-640, FR-641, FR-642 | SC-612 | Unitário de DAO com Room + instrumentado de tela |
| Preservação e documentação | Art. I.10, IP.4, V.4 | FR-643–FR-648, NFR-601–NFR-609 | SC-613, SC-614 | `git diff`, suíte completa, revisão de contrato/manual |

## Plano preliminar de implementação *(detalhamento na fase `/speckit-plan`)*

1. **Importação — leituras de resolução**: adicionar aos DAOs existentes as consultas por chave natural (marca, série raiz, coleção por pai, veículo real, localização por pai) e caches por lote no serviço; nenhum esquema novo.
2. **Importação — aquisição**: converter valores para centavos, normalizar data, criar aquisição 1:1 e aplicar E009 no pipeline.
3. **Importação — localização e coleção**: resolver/criar hierarquias por `>`, tipos por profundidade, vínculo do exemplar e item de coleção idempotente.
4. **Importação — catálogo**: marca no modelo (sem sobrescrever), veículo real com E010, série na variante, cores secundárias com deduplicação, fingerprint com série e cores reais.
5. **Importação — fechamento**: contagens ampliadas na pré-visualização e no resultado, trilha de auditoria na transação, coerência do índice de busca, testes de contrato e de escala.
6. **Imagens**: leitura em I/O com estado de carregamento e erro em `PhotoCaptureActions` e `BarcodeScanScreen`; política de amostragem + reciclagem nos provedores ML Kit; testes.
7. **Backup**: limpeza de temporários no worker e no `dismissPending`, varredura de órfãos e exigência de reinício após mesclar na tela.
8. **Diálogos**: reescrever `dialogInsetsPadding` para insets da própria janela + métricas passivas, remover `getIdentifier` e o listener na Activity; instrumentados por classe de janela e tema; Lint.
9. **Busca**: `PhotoEntity` em `observedEntities`; teste de reatividade.
10. **Documentação**: contrato de importação, manual e inventário; suíte completa e registro de evidências.

## Itens registrados para depois (fora do escopo)

- **S-01**: invalidar tabelas do Room após MERGE para permitir permanecer na sessão (substituiria a exigência de reinício), se houver API pública estável e teste de concorrência.
- **S-02**: endurecer `XlsxReader` (limite de descompactação, XXE, duplo unescape) e `PdfReportWriter` (quebra de página, encoding).
- **S-03**: remover `AppLogger`/`slf4j-api` mortos ou conectá-los a diagnóstico local.
- **S-04**: corrigir `toFtsMatch` para termos com hífen, barra e dois-pontos.
- **S-05**: conectar o OCR de cartela a um fluxo de cadastro (avaliação, item 5.1).
- **S-06**: paginação e carregamento incremental nas listas grandes.

## Assumptions

- Instância pessoal única no aparelho (A1), sem conta, rede ou telemetria.
- O contrato de importação vigente (30 colunas, 10.000 linhas, 20 MB) permanece o mesmo; esta feature só passa a **gravar** o que ele já manda validar.
- `data_aquisicao` é a única âncora temporal da aquisição no modelo atual; por isso dados de aquisição sem data são rejeitados, e não completados.
- A primeira palavra de `veiculo_real` é a marca, conforme o contrato descreve a coluna; arquivos que fogem disso recebem erro acionável, não valor inventado.
- Localização e coleção aceitam hierarquia de profundidade livre; a classificação automática de tipo é reclassificável pelo usuário.
- O limite de 1.280 px é suficiente para código de barras e texto de cartela e será validado por teste com as duas leituras.
- A captura continua entregando os bytes originais; o tratamento de tamanho/orientação/EXIF continua no pipeline de armazenamento existente (R.3).
- O reinício após mesclar é aceitável porque preserva dados e já é o comportamento do REPLACE; nenhuma tela promete o contrário.
- Nenhuma alteração de esquema, backup ou `applicationId` será necessária; se a implementação descobrir o contrário, a spec MUST ser revista antes do código (G2/G3).

## Critérios de conclusão

1. Importação CSV e XLSX grava todas as 30 colunas aceitas, com aquisição, localização hierárquica, série, coleção, marca, veículo real e cores secundárias; regras de borda documentadas e testadas.
2. Série e cores secundárias participam da identidade da variante em importações novas, sem tocar em variantes existentes.
3. Nenhuma linha é descartada em silêncio: ou é gravada, ou é rejeitada com motivo em pt-BR.
4. Leitura de imagem nunca ocorre na thread principal; ML Kit decodifica com limite e libera bitmap.
5. Nenhum temporário `backup-restore-*` permanece no cache; mesclar exige reinício e não deixa estado exibido desatualizado.
6. Diálogos de tela cheia respeitam insets sem tocar na janela hospedeira e sem dimensão por identificador interno.
7. Busca aberta reflete foto nova, removida ou adicionada sem ação do usuário.
8. Esquema v4, formato de backup, `applicationId`, identidade visual e dependências intactos; suíte existente verde e novos testes cobrindo os cinco itens.
9. Lint sem avisos novos nos arquivos alterados e sem os três avisos de `DialogInsets`.
