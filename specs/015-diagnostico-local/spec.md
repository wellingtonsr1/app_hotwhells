# Feature Specification: Diagnóstico local estruturado, correlacionado e exportável

**Feature Branch**: `015-diagnostico-local`

**Created**: 2026-12-05

**Status**: **Concluída em 2026-12-07** — implementação e verificação registradas em
`docs/validacao.md` §16–§19, `analysis.md` §Final Status e `tasks.md` (68/68); nenhuma pendência
aberta, com as ressalvas de escopo ali documentadas

**Input**: User description: "Criar a SPEC da Etapa 2 — Diagnóstico Local (AF-02) do plano de evolução da auditoria: log estruturado, handler global de falhas, correlação de eventos, armazenamento local com limites e exportação segura, sem expor preços, notas ou dados da coleção."

**Constituição aplicável**: `.specify/memory/constitution.md` v1.3.0 — Art. I.6/I.9/I.10 (nada é perdido em silêncio, desconhecido é explícito, migração não destrutiva), II.1–II.6 (fronteiras de módulo, regra em um ponto, sem abstração desnecessária), III.7/III.8/III.10/III.11 (controle de dados do usuário, nenhum segredo em erro, dependências verificadas, nenhum controle desabilitado), IV.1/IV.4/IV.6/IV.7 (pt-BR, feedback explícito, acessibilidade, estado preservado), **V.6/V.7/V.8/V.9** (erro tipado, log estruturado sem dado sensível, medição registrada, metas quantificadas), VI.1/VI.7/VI.10 (autossuficiência, exportação íntegra, offline), VII.2/VII.5/VII.14 (classes de janela, conteúdo acessível, regressão), R.4/R.5/R.13/R.14/R.16 (decisão tecnológica, dependências registradas, tamanho/startup, stack fixada, sem decisão discricionária).

> **Âmbito desta especificação**: mecanismo de diagnóstico **local** rastreado como achado **AF-02** em [`docs/auditoria-geral-2026-12-04.md`](../../docs/auditoria-geral-2026-12-04.md) e como requisito **Art. V.7** da Constituição. A feature **não** envia dados para fora, **não** cria conta, **não** altera o esquema Room, **não** altera o pacote de backup, **não** altera o `applicationId` e **não** muda regra de negócio.

## Clarifications

### Session 2026-12-05

- Q: O prompt de origem trata "AF-14" como "correlação de eventos". A auditoria trata AF-14 como o erro de exclusão total depois de os dados já terem sido apagados. Qual é a fonte de verdade? → A: a auditoria. A correlação é requisito de **V.7/RF-03**, não o AF-14. Esta spec entrega correlação e **não** altera a exclusão total; o AF-14 continua na Etapa 3 do plano de evolução (ver §Conflito de identificadores).
- Q: O diagnóstico deve usar o banco Room (tabela própria) ou arquivos? → A: **arquivos** em diretório privado do app. O banco funcional é fonte de verdade da coleção e não pode ser colocado em risco por log, rotação ou exportação; arquivo também sobrevive a falha de processo sem transação pendente (D-01).

## Contexto

### O que existe hoje (verificado no código em 2026-12-05)

| Área | Situação real | Evidência |
|---|---|---|
| Log | `AppLogger` é **código morto**: nenhum ponto do app o chama | `core/data/src/main/kotlin/br/com/diecastcollector/data/logging/AppLogger.kt`; busca por `AppLogger` retorna só o próprio arquivo |
| Dependência | `org.slf4j:slf4j-api:2.0.7` está **hardcoded** em `core/data/build.gradle.kts`, fora do version catalog, e **sem binding** (não há `slf4j-android` nem Logback) | `core/data/build.gradle.kts`, linha 59 |
| Correlação | `AppLogger.log` cria um `UUID` **por linha**; nada relaciona dois eventos da mesma operação | `AppLogger.kt`, `log()` |
| Timestamp | O formatador UTC existe, mas **nunca é usado** na saída | `AppLogger.kt`, `timestampUtc()` |
| Falha global | **Não existe** `Thread.setDefaultUncaughtExceptionHandler` em lugar nenhum | `DiecastApp.kt` só configura o WorkManager |
| Diagnóstico de saída | Não há exportação de log; o backup exporta **banco + fotos + JSON/CSV**, não diagnóstico | `DataControlViewModel`, `BackupService` |
| Erros tratados | `DomainError`/`DomainResult` são tipados e em pt-BR, mas a causa original é descartada em vários pontos (ex.: captura de foto e leitura de código de barras) | `PhotoCapture.kt`, `BarcodeScanScreen.kt` |
| Armazenamento privado | Já existe `filesDir` para fotos e `cacheDir` para temporários; `FileProvider` é **não exportado** e expõe apenas `cache-path` | `AndroidManifest.xml`, `res/xml/file_paths.xml` |
| Backup do Android | `allowBackup="true"` com regras que incluem banco e preferências | `AndroidManifest.xml`, `res/xml/backup_rules.xml`, `data_extraction_rules.xml` |
| Ajustes | Tela única com cartões; exportação de dados usa o seletor de documentos (SAF) | `SettingsScreen.kt`, `DataControlViewModel.exportTo` |
| Versões | `minSdk` 26, `compileSdk`/`targetSdk` 36; sem permissão de INTERNET | `app/build.gradle.kts`, `AndroidManifest.xml` |
| Testes | Não há teste de logger, de handler de falha, de correlação nem de exportação de diagnóstico | `core/data/src/test`, `app/src/test`, `app/src/androidTest` |

### Conclusão do diagnóstico

1. **O requisito V.7 está formalmente descumprido.** Existe uma classe chamada `AppLogger`, mas ela não registra nada em produção e não tem destino de escrita; o SLF4J sem binding descarta a chamada mesmo que ela existisse.
2. **Uma falha não deixa rastro.** Sem handler global, um `FATAL EXCEPTION` ou um ANR só é conhecido se o usuário relatar. Não há como distinguir falha do app, do aparelho ou de um arquivo importado.
3. **A "correlação" atual é decorativa.** Um identificador por linha não relaciona eventos; é o oposto do que V.7 pede.
4. **Não existe política de dados para log.** Sem um catálogo fechado de eventos e campos, o primeiro `log("falha ao salvar $exemplar")` colocaria nome, preço e observações no arquivo.
5. **Exportar sem limites seria pior que não exportar.** Um arquivo de log sem teto cresce indefinidamente, pode ser copiado pelo backup do Android e vazaria dados pessoais se fosse montado a partir de `toString()` de objetos de domínio.
6. **A correção não exige infraestrutura nova.** Arquivo append-only em diretório privado, `org.json` da plataforma, `UUID`, `Thread.setDefaultUncaughtExceptionHandler` e o SAF já usado pelo app cobrem todo o escopo, sem biblioteca nem permissão nova.

## Conflito de identificadores (registrado, não resolvido por suposição)

| Identificador | O que o prompt desta etapa afirma | O que a auditoria diz | Decisão desta spec |
|---|---|---|---|
| **AF-02** | Diagnóstico local | "ausência de diagnóstico. Nenhum log, nenhum handler global" | **É o escopo desta feature** (coerente) |
| **AF-14** | "Correlação de eventos", problema relacionado | "a exclusão total apaga o banco e depois as fotos; se a remoção das fotos falhar, o usuário recebe mensagem de erro depois de o acervo já ter sido apagado" — Etapa 3 | A correlação é entregue por **RF-03/V.7**, não por AF-14. **Nenhuma mudança** no fluxo de exclusão. AF-14 permanece na Etapa 3 |
| **V.7** | Risco de segurança | "Logs MUST ser estruturados o suficiente para diagnóstico (nível, timestamp, contexto, identificador de correlação), sem dados sensíveis" | Tratado como requisito central (RF-06–RF-08) |

> **Decisão de escopo submetida à aprovação em T002**: a correção do AF-14 (exclusão total) permanece na Etapa 3. Se a intenção era incluí-la nesta etapa, isso é uma **emenda de escopo** e precisa ser aprovada antes de qualquer código. A spec padrão não altera exclusão de dados. Nenhuma tarefa desta feature toca `DataControlRepositoryImpl`.

## Objetivos e escopo

**Objetivos**

1. Registrar eventos técnicos estruturados, com nível, timestamp UTC, categoria, origem, código estável de evento, identificador único e identificador de correlação.
2. Capturar falhas não tratadas sem mudar o comportamento padrão do Android: registra e **deixa o processo encerrar** como encerraria sem o handler.
3. Correlacionar todos os eventos de uma mesma operação, inclusive entre módulos e threads, sem usar dado pessoal como identificador.
4. Persistir localmente em diretório privado, com teto de tamanho, rotação, retenção e recuperação tolerante a linha truncada.
5. Exportar os registros por ação explícita do usuário, em formato estruturado, legível por ferramenta e sem dado proibido.
6. Garantir, na origem e na exportação, que preço, nota/observação, credenciais e conteúdo de arquivo **nunca** cheguem ao arquivo de diagnóstico.

**Dentro do escopo**

- `:core:data`: logger estruturado, catálogo de eventos/campos, sanitização, correlação, escrita/rotação/retenção, leitura para exportação.
- `:app`: instalação do handler global em `DiecastApp`, ponte de ciclo de vida, ação "Exportar diagnóstico" em Ajustes, feedback de sucesso/falha, exclusão do diagnóstico do backup do Android.
- Remoção do `AppLogger` e da dependência `slf4j-api` hardcoded (S-02 da spec 014), substituídos pelo mecanismo novo.
- Testes unitários, instrumentados e de privacidade listados em §Testes e verificação.
- Documentação: manual do usuário, inventário da ajuda, inventário de dependências e registro em `docs/validacao.md`.

**Fora do escopo**

- Envio automático, telemetria, crash reporting remoto, conta ou sincronização (VI.1, VI.10).
- Diagnóstico de ANR em tempo real, `tombstone`, `logcat` completo ou captura de áudio/vídeo.
- Tela de visualização de logs, busca em logs, upload manual para servidor.
- Exclusão total/AF-14, backup automático (AF-04/AF-05), paginação (AF-10), OCR (AF-03).
- Alterar o pacote de backup, o esquema Room ou o `applicationId`.
- Logar conteúdo de arquivos importados, nomes de modelos, séries, coleções, fotos ou qualquer dado do acervo.

## Decisões e suposições

| ID | Decisão | Justificativa |
|---|---|---|
| D-01 | Persistência em **arquivos JSON Lines** (um objeto JSON por linha, UTF-8) em `filesDir/diagnostics/`, **não** em tabela Room | Não coloca o banco da coleção em risco (RF-04, Art. I); append é atômico o suficiente para sobreviver a falha de processo; não exige migração; `org.json` já está na plataforma |
| D-02 | **Nenhuma dependência nova.** Serialização com `org.json`; IDs com `java.util.UUID`; tempo com `java.time` (API 26+); escrita com `java.io`/`kotlinx.coroutines` já presentes | R.4/R.5/R.14: a tarefa não justifica biblioteca; `slf4j-api` é **removida** e o `AppLogger` é substituído |
| D-03 | Níveis: **DEBUG, INFO, WARN, ERROR, FATAL**. `TRACE` não é usado (o enum antigo o tinha; a API nova não) | RF-01 pede o mínimo de cinco níveis; TRACE não tem uso no app e só aumentaria volume |
| D-04 | Categorias fechadas: **APP, DATA, IMPORT, BACKUP, RECOGNITION, UI, SECURITY, DIAGNOSTICS** | Filtragem e análise sem texto livre; a lista cresce por emenda, não por string arbitrária |
| D-05 | **Catálogo fechado de códigos de evento** (`DiagnosticEvent`, ex.: `APP_START`, `APP_CRASH`, `IMPORT_FAILED`, `BACKUP_FAILED`). A mensagem é derivada do código; **não existe** `log("texto qualquer")` na API pública | RF-01/RF-07: impede que o primeiro `log("$exemplar")` vaze dado. Texto livre é a origem do vazamento |
| D-06 | **Allowlist de campos** (`DiagnosticField`), com tipo e limite de tamanho. Campo desconhecido é **descartado** e gera `DIAGNOSTICS_FIELD_REJECTED` (sem o valor) | Proteção na origem (RF-07), não na exportação. Alternativa rejeitada: mapa `String→Any` com “limpeza depois”, que sempre esquece um caminho |
| D-07 | Campos permitidos: ids técnicos (correlação, ocorrência), códigos de erro, contagens, duração em ms, tamanho em bytes, versão do app, API, modelo do aparelho, tela/rota, módulo, operação e status. **Proibidos**: preço/valor, nota/observação, nome de modelo/série/coleção, foto, caminho/URI escolhido pelo usuário, senha, PIN, token, chave, credencial, conteúdo de arquivo | V.7 e RF-06/RF-07; o inventário completo está em [`data-model.md`](./data-model.md) e [`contracts/diagnostics-log.md`](./contracts/diagnostics-log.md) |
| D-08 | Correlação por **`UUID` criado no início da operação** e propagado explicitamente; um `CorrelationScope` em `CoroutineContext` cobre chamadas assíncronas. Sem estado global mutável compartilhado entre operações | RF-03/AF-14 do prompt: relaciona eventos da mesma operação e isola concorrentes. Alternativa rejeitada: `ThreadLocal` sozinho, que se perde em corrotinas e em troca de dispatcher |
| D-09 | `occurrenceId` próprio para cada falha; o evento de falha e os eventos seguintes da mesma ocorrência compartilham esse id, distinto da correlação da operação | Permite agrupar “esta falha” sem confundir com “esta importação”, que pode ter mais de uma falha tratada |
| D-10 | Handler global instalado em `DiecastApp.onCreate`, **antes** de qualquer inicialização pesada, guardando o handler anterior e **delegando a ele exatamente uma vez** | Preserva o comportamento padrão de encerramento (RF-02). Não tenta manter o app vivo depois de falha fatal |
| D-11 | Na falha fatal, a gravação é **síncrona e limitada** (uma linha, sem fila), com guarda de reentrância `AtomicBoolean`; se falhar, não tenta de novo e não lança | Processo está morrendo: fila assíncrona perderia o registro. A limitação de persistência é documentada (D-12) |
| D-12 | **Estratégia de recuperação**: no início de cada sessão, gravar `APP_START`; se a sessão anterior não gravou `APP_STOP`, registrar `APP_UNCLEAN_EXIT` na próxima abertura. Em API 30+, ler `ApplicationExitInfo` (motivo: crash/ANR/óbito do sistema) **sem permissão nova** e registrar `APP_EXIT_REASON`; em API 26–29, o marcador de sessão é a única evidência | Cobre ANR e falha em que a gravação síncrona não aconteceu, sem serviço externo. `ApplicationExitInfo` é API de plataforma, não dependência |
| D-13 | Escrita normal (não fatal) por **fila limitada + um único consumidor em `Dispatchers.IO`**; `trySend` não bloqueia a thread chamadora; fila cheia incrementa contador de descartados e nunca derruba o app | RNF-01/RNF-02: UI nunca espera I/O; falha do logger não vira falha em cascata |
| D-14 | Rotação por tamanho: **512 KB por arquivo, no máximo 4 arquivos** (teto de **2 MB**), retenção de **14 dias**, limpeza na abertura e quando a rotação ocorre; sem job periódico | RNF-01/RF-04; valores iniciais, a confirmar por medição antes de declarar concluído (V.8/V.9) |
| D-15 | Formato de exportação: **`.jsonl`**, com uma primeira linha de metadados (`schemaVersion`, `exportedAt`, versão do app, API, modelo, intervalo coberto) e uma linha por evento. Exporta **todo o conjunto retido**; não há seleção de período nesta versão | RF-05 pede formato estruturado e seleção “conforme o planejamento”; o conjunto é pequeno (≤ 2 MB) e a seleção adicionaria UI sem valor. Decisão revista por emenda se o volume real justificar |
| D-16 | Exportação por **SAF (`ACTION_CREATE_DOCUMENT`)**, como o backup; **sem arquivo temporário** e sem ampliar o `FileProvider`; nome sugerido `diagnostico-diecast-AAAA-MM-DD-HHmmss.jsonl` | RF-05/RF-08: o usuário escolhe o destino, nada é compartilhado em segundo plano e não há cópia residual em cache. Alternativa rejeitada: `ACTION_SEND` com `FileProvider`, que exigiria novo path e deixaria temporário para limpar |
| D-17 | A ação fica em **Ajustes**, em um cartão “Diagnóstico” com uma linha de situação e o botão “Exportar diagnóstico”; **sem rota nova** | Menor superfície possível; o padrão de Ajustes já é cartão + ação. Uma tela de logs não é necessária para o objetivo de suporte |
| D-18 | O diagnóstico é **excluído do backup automático do Android** (`backup_rules.xml` e `data_extraction_rules.xml`) e **não** entra no pacote de backup manual | V.7/AF-05: log não deve ir para a nuvem nem para um arquivo que o usuário compartilha como “meus dados”. O pacote de backup continua com banco, fotos, JSON e CSV, sem mudança de formato |
| D-19 | Toda falha do próprio diagnóstico é **silenciosa para o usuário e não recursiva**: no máximo um fallback para `android.util.Log` com uma mensagem fixa, sem dados do evento | RNF-02; e o fallback não pode reentrar no logger |
| D-20 | Não há tela de leitura de log; a evidência para suporte é o arquivo exportado. O cartão em Ajustes mostra apenas quantidade de eventos retidos e data do mais antigo | RF-05 não pede visualizador; manter o escopo P/M e a superfície de privacidade pequena |
| D-21 | O handler **não** captura ANR em tempo real; ANR é evidenciado por `ApplicationExitInfo` (API 30+) na sessão seguinte, quando o sistema reportar | Não existe API pública para interceptar ANR no processo; prometer isso seria falso. A limitação é explícita no manual e nos testes |
| D-22 | Stack trace é permitido, mas **somente** do `Throwable` da falha, com mensagem sanitizada e truncada; nunca `toString()` de objeto de domínio, `Bundle`, `Intent` ou `Cursor` | RF-07: stack contém caminho de código, não dado do acervo; `toString()` de entidade é justamente onde preço/nota apareceriam |
| D-23 | Testes de privacidade usam **sentinelas fictícias e únicas** (preço, nota, token, senha) e varrem **arquivo e exportação** por elas, inclusive dentro de stack trace e mensagem de exceção | RT-04: prova de ausência de vazamento, não inspeção visual |
| D-24 | O teste instrumentado de falha **não derruba o processo de instrumentação**: instala o handler com um delegado de teste, chama o caminho de falha e verifica registro e delegação. A limitação é registrada; a prova de processo real fica como verificação manual documentada | RT-03 pede teste seguro; matar o processo de teste inviabiliza a suíte. O caminho de produção é idêntico e coberto pelo teste com delegado |
| D-25 | Remover `AppLogger` e `slf4j-api`; atualizar `docs/dependencias.md` e a linha do `core/data/build.gradle.kts` | S-02 da spec 014 e R.5: dependência sem finalidade registrada não permanece |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Saber por que o app fechou (Priority: P1)

O colecionador estava cadastrando um exemplar quando o app fechou sozinho. Ao reabrir, ele vai a Ajustes → Diagnóstico e exporta o arquivo. O suporte encontra uma entrada `FATAL` com timestamp, versão do app, aparelho e um identificador de correlação que também aparece nos eventos anteriores daquele cadastro — e não encontra preço, nota nem nome do exemplar.

**Why this priority**: é o critério central de aceite do AF-02; sem isso, o requisito V.7 continua não atendido e qualquer falha permanece invisível.

**Independent Test**: provocar uma falha controlada com correlação ativa, reabrir o app, exportar e conferir a entrada FATAL, o timestamp, a correlação compartilhada com os eventos anteriores e a ausência de dados proibidos.

**Acceptance Scenarios**:

1. **Given** o app aberto com uma operação em andamento, **When** ocorre uma falha não tratada, **Then** é gravada uma entrada de nível FATAL com timestamp UTC, código de evento, identificador único, identificador de correlação da operação e stack trace sanitizado.
2. **Given** a falha registrada, **When** o processo encerra, **Then** o Android segue o comportamento padrão (o app fecha); o handler não tenta manter a interface viva, não exibe diálogo próprio e não engole a falha.
3. **Given** a próxima abertura após a falha, **When** o app inicia, **Then** a sessão anterior é reconhecida como encerrada sem `APP_STOP` e uma entrada `APP_UNCLEAN_EXIT` é registrada, sem duplicar a entrada FATAL.
4. **Given** uma falha durante a gravação síncrona (armazenamento cheio ou sem permissão de escrita), **When** o handler tenta registrar, **Then** ele não lança, não entra em loop e ainda delega ao handler padrão; a limitação fica documentada.
5. **Given** uma falha cujo `Throwable` contém uma sentinela de preço ou nota na mensagem, **When** o registro é gravado, **Then** a sentinela não aparece no arquivo nem na exportação.

---

### User Story 2 - Exportar diagnóstico sem levar dados pessoais (Priority: P1)

O usuário abre Ajustes → Diagnóstico, toca em “Exportar diagnóstico”, escolhe uma pasta e recebe confirmação com a quantidade de eventos e o tamanho. O arquivo abre em qualquer editor ou ferramenta de análise; não contém preço, nota, nome de modelo, foto, caminho escolhido por ele, token ou senha.

**Why this priority**: o valor do diagnóstico só existe se ele puder sair do aparelho para o suporte; e exportar sem política de dados transformaria uma correção em incidente de privacidade (V.7, RF-06–RF-08).

**Independent Test**: gravar eventos com sentinelas de preço, nota, token e senha (inclusive em mensagem de exceção), exportar, abrir o arquivo e provar que nenhuma sentinela aparece, que os campos permitidos e a correlação permanecem e que o banco e as fotos não foram incluídos.

**Acceptance Scenarios**:

1. **Given** eventos retidos, **When** o usuário confirma a exportação em um destino SAF, **Then** o arquivo `.jsonl` é criado, com metadados na primeira linha e um evento por linha.
2. **Given** a exportação concluída, **When** a tela volta, **Then** há feedback de sucesso com número de eventos e bytes, e a exportação não deixa indicador de carregamento preso.
3. **Given** uma falha de escrita no destino (cancelamento, armazenamento cheio, destino somente leitura), **When** a exportação falha, **Then** a mensagem em pt-BR explica o que aconteceu, nada é gravado parcialmente no destino e o app continua utilizável.
4. **Given** nenhum evento retido, **When** o usuário exporta, **Then** o arquivo contém metadados e zero eventos, e a mensagem informa que não há registros.
5. **Given** o arquivo exportado, **When** ele é inspecionado, **Then** não contém banco, fotos, JSON/CSV do acervo, caminho de arquivo escolhido pelo usuário nem URI de destino.
6. **Given** o app sem conexão, **When** o usuário exporta, **Then** a operação funciona integralmente e nenhuma requisição de rede é feita.

---

### User Story 3 - Investigar um problema que não derrubou o app (Priority: P2)

Uma importação é recusada, um backup falha e uma foto não é lida. O usuário relata “não consigo importar”. O suporte exporta o diagnóstico e vê a sequência: início da importação, código do erro, contagem de linhas lida e fim da operação, todos com o mesmo identificador de correlação — sem o conteúdo do arquivo.

**Why this priority**: a maior parte dos problemas não é crash; é falha tratada que hoje desaparece. A correlação é o que transforma linhas soltas em uma história.

**Independent Test**: executar uma importação recusada e um backup com falha simulada, exportar e conferir que cada operação tem um identificador próprio, que os eventos internos compartilham esse identificador e que operações simultâneas não se misturam.

**Acceptance Scenarios**:

1. **Given** o início de uma operação, **When** o logger registra eventos dela em módulos diferentes, **Then** todos carregam o mesmo identificador de correlação e a ordem dos timestamps reconstrói a sequência.
2. **Given** duas operações concorrentes (ex.: importação e backup), **When** ambas registram, **Then** cada uma mantém o seu identificador e nenhum evento é atribuído à operação errada.
3. **Given** uma falha tratada, **When** ela é registrada, **Then** o evento tem nível WARN ou ERROR, código estável, `occurrenceId` próprio e o `correlationId` da operação.
4. **Given** uma operação cancelada ou encerrada, **When** o escopo termina, **Then** o identificador não é reutilizado por outra operação, mesmo que ela comece no mesmo instante.
5. **Given** um erro de importação, **When** o evento é gravado, **Then** ele contém o código E0xx e a contagem de linhas, mas não o nome do arquivo, o caminho, o conteúdo da planilha nem os valores das células.

---

### User Story 4 - O diagnóstico não pode custar a coleção (Priority: P2)

Depois de meses de uso, o diretório de diagnóstico continua pequeno. O app abre no mesmo tempo, a interface não trava ao registrar eventos e nada do diagnóstico aparece no backup do Android. Se o armazenamento estiver cheio, o app continua funcionando; só o diagnóstico deixa de registrar.

**Why this priority**: um mecanismo de observabilidade que degrada o produto ou cresce sem limite é pior que a ausência dele (R.13, RNF-01/RNF-02).

**Independent Test**: gravar volume acima do teto, simular falha de escrita e conferir rotação, retenção, contagem descartada, tempo de abertura e ausência de impacto no banco.

**Acceptance Scenarios**:

1. **Given** o teto de 2 MB atingido, **When** um novo evento chega, **Then** o arquivo mais antigo é removido e o total permanece ≤ 2 MB, sem apagar o arquivo ativo.
2. **Given** eventos com mais de 14 dias, **When** o app abre ou rotaciona, **Then** eles são removidos e os recentes permanecem.
3. **Given** uma linha truncada por encerramento durante a escrita, **When** o arquivo é lido para exportação, **Then** a linha inválida é ignorada, os demais eventos são exportados e nenhuma exceção chega à UI.
4. **Given** o armazenamento indisponível, **When** o app tenta registrar, **Then** a operação de negócio continua normalmente, o usuário não vê erro de diagnóstico e o app não fecha.
5. **Given** a inicialização do app, **When** o handler é instalado, **Then** o acréscimo de tempo é imperceptível e nenhuma escrita de log ocorre na thread principal.
6. **Given** o backup automático do Android, **When** ele roda, **Then** o diretório de diagnóstico não é incluído; o backup manual continua com o mesmo conteúdo de antes.

---

### Edge Cases

- **Falha antes de o logger inicializar**: o handler é instalado o mais cedo possível em `onCreate`; falha anterior a ele não é capturada (limitação documentada).
- **Falha durante a própria escrita do crash**: guarda de reentrância impede recursão; nenhum segundo registro é tentado; o handler padrão ainda é chamado.
- **Falha em thread de background e em thread principal**: ambas são capturadas pelo handler global; a thread de origem é registrada como campo permitido (`thread`), sem nome de usuário.
- **Duas falhas quase simultâneas**: cada uma tem `occurrenceId` próprio; a escrita síncrona usa append com trava de arquivo; uma linha não corrompe a outra.
- **Processo morto pelo sistema (low memory)**: sem evento FATAL; na próxima abertura, `ApplicationExitInfo` (API 30+) registra o motivo; em API 26–29, só o marcador de sessão.
- **ANR**: não interceptado em tempo real; evidenciado por `ApplicationExitInfo` quando o sistema reportar (D-21).
- **Relógio do aparelho alterado**: timestamps podem retroceder; a ordem é reconstruída pelo timestamp e pelo id, e a exportação registra o intervalo observado; nenhum evento é descartado por causa disso.
- **Arquivo de log corrompido no meio**: linhas inválidas são ignoradas na leitura; a rotação seguinte começa um arquivo novo.
- **Diretório removido pelo usuário ou pelo sistema**: o logger recria o diretório na próxima escrita; se não conseguir, segue o fallback silencioso.
- **Exportação cancelada no seletor**: nenhum arquivo é criado; a tela volta ao estado normal sem mensagem de erro enganosa.
- **Destino escolhido é o mesmo arquivo de log**: o SAF entrega um `OutputStream` novo; o logger não escreve nesse destino e a exportação lê o conjunto retido antes de abrir o destino.
- **Volume muito alto de DEBUG**: a fila limitada descarta e conta; a UI não bloqueia, e o contador aparece em `DIAGNOSTICS_DROPPED` no próximo evento bem-sucedido.
- **Evento com campo não permitido**: o campo é descartado e um evento `DIAGNOSTICS_FIELD_REJECTED` registra apenas o nome do campo rejeitado, nunca o valor.
- **Mensagem de exceção com token/senha/preço**: a sanitização remove o trecho e registra apenas tipo da exceção e stack; teste com sentinela prova a ausência.
- **Fonte 200% e janela compacta**: o cartão de diagnóstico e a confirmação continuam legíveis, com alvo ≥ 48 dp e rótulo semântico.
- **Tema claro e escuro**: o cartão e as mensagens mantêm contraste ≥ 4.5:1.
- **Rotação de tela durante a exportação**: o estado do seletor sobrevive; nenhuma exportação é disparada duas vezes.
- **Usuário abre Ajustes → Diagnóstico sem nunca ter havido evento**: a linha de situação informa “nenhum registro” e o botão de exportar continua disponível (gera arquivo só com metadados).

## Requirements *(mandatory)*

> Numeração a partir de FR-3001 para não colidir com as especificações 001–014 (a 007 usa a faixa 500, a 008 a 600, a 009 a 700, a 010 a 800, a 011 a 900, a 012 a 1000, a 013 a 2000 e a 014 a 1200).

### Functional Requirements

#### Log estruturado (RF-01)

- **FR-3001**: Todo evento MUST ser gravado como um objeto JSON por linha, com `schemaVersion`, `eventId` (UUID único), `timestamp` (ISO-8601 UTC com milissegundos), `level`, `category`, `origin` (módulo/componente), `event` (código estável), `correlationId` e `occurrenceId` quando aplicável. `message` e `stack` MUST existir somente quando houver exceção (`cause`) e MUST ser a mensagem/stack sanitizados dela; eventos sem exceção MUST omitir os dois campos (D-22).
- **FR-3002**: Os níveis MUST ser **DEBUG, INFO, WARN, ERROR e FATAL**; cada evento MUST ter exatamente um nível.
- **FR-3003**: O código do evento MUST vir de um catálogo fechado e estável; a API pública MUST NOT aceitar mensagem livre, texto formatado arbitrário ou `toString()` de objeto de domínio (D-05).
- **FR-3004**: Os campos de contexto MUST vir de uma allowlist tipada, com limite de tamanho por campo; campo fora da allowlist MUST ser descartado, e o descarte MUST ser registrado sem o valor (D-06/D-07).
- **FR-3005**: O formato MUST permitir filtragem por nível, categoria, código, correlação e intervalo de tempo, e MUST ser legível por ferramenta de análise sem o app.
- **FR-3006**: O logger MUST NOT lançar exceção para o chamador; falha interna MUST ser contida e, no máximo, usar um fallback fixo e não recursivo (D-19).
- **FR-3007**: Cada evento de falha MUST preservar a causa técnica disponível (tipo da exceção, stack trace e código de erro), após sanitização (D-22).

#### Handler global de falhas (RF-02)

- **FR-3008**: O handler global MUST ser instalado em `DiecastApp.onCreate`, antes de qualquer trabalho que possa falhar, preservando o handler anterior.
- **FR-3009**: Toda exceção não tratada MUST gerar uma entrada **FATAL** com timestamp, `occurrenceId`, `correlationId` quando houver operação ativa, thread de origem, versão do app e stack trace sanitizado.
- **FR-3010**: Depois de registrar, o handler MUST delegar ao handler anterior/default **exatamente uma vez**, preservando o encerramento e o comportamento padrão do Android; MUST NOT exibir diálogo próprio, manter a UI viva ou engolir a falha.
- **FR-3011**: O handler MUST ter guarda de reentrância e MUST NOT entrar em loop se a gravação falhar ou se o próprio handler lançar.
- **FR-3012**: A gravação na falha fatal MUST ser síncrona, limitada a uma linha e sem bloquear a thread principal por tempo indeterminado; se não for possível persistir, a limitação MUST ser documentada e nenhuma tentativa repetida MUST ocorrer (D-11).
- **FR-3013**: Na abertura seguinte a um encerramento sem `APP_STOP`, MUST ser registrado `APP_UNCLEAN_EXIT`; em API 30+, o motivo reportado por `ApplicationExitInfo` MUST ser registrado como `APP_EXIT_REASON`, sem permissão nova (D-12).
- **FR-3014**: O handler MUST NOT capturar nem simular ANR; a limitação MUST ser documentada e a evidência de ANR MUST vir da estratégia de recuperação (D-21).
- **FR-3015**: O handler MUST cobrir falhas em thread principal e em threads de background do processo.

#### Correlação (RF-03 / V.7)

- **FR-3016**: Cada operação de usuário relevante (importação, backup, restauração, exclusão, cadastro/edição de exemplar, leitura de foto/código) MUST receber um `correlationId` novo no início.
- **FR-3017**: Todos os eventos da mesma operação, em qualquer módulo e thread, MUST carregar o mesmo `correlationId`; a propagação MUST funcionar em corrotinas e troca de dispatcher (D-08).
- **FR-3018**: Cada falha tratada MUST receber um `occurrenceId` novo, compartilhado pelos eventos daquela ocorrência e distinto do `correlationId` da operação (D-09).
- **FR-3019**: O `correlationId` MUST ser único, MUST NOT ser reutilizado depois do fim da operação e MUST NOT conter dado pessoal, nome de usuário, nome de modelo ou identificador da coleção.
- **FR-3020**: Operações concorrentes MUST permanecer isoladas; nenhum evento MUST ser atribuído à operação errada.
- **FR-3021**: O ciclo de vida do `correlationId` MUST terminar no sucesso, na falha ou no cancelamento da operação; o encerramento MUST ocorrer mesmo em exceção.
- **FR-3022**: Uma falha fatal MUST usar o `correlationId` da operação ativa quando existir; sem operação ativa, MUST registrar um identificador de correlação próprio da ocorrência.

#### Armazenamento local (RF-04)

- **FR-3023**: Os registros MUST ser gravados em diretório privado do app (`filesDir/diagnostics/`), fora do banco Room e fora do diretório de fotos.
- **FR-3024**: O armazenamento MUST ter rotação por tamanho (512 KB por arquivo, no máximo 4 arquivos) e teto total de **2 MB** (D-14).
- **FR-3025**: A retenção MUST ser de **14 dias**, com limpeza na abertura e quando a rotação ocorrer; registros mais antigos MUST ser removidos.
- **FR-3026**: O crescimento MUST ser limitado: com o teto atingido, o arquivo mais antigo MUST ser removido antes de um novo ser criado, sem apagar o arquivo ativo.
- **FR-3027**: A escrita MUST ser tolerante a encerramento inesperado; linha truncada ou inválida MUST ser ignorada na leitura, sem exceção para a UI (D-01).
- **FR-3028**: O diagnóstico MUST NOT impedir, atrasar ou alterar a gravação de dados de negócio; falha de armazenamento do log MUST ser contida (RNF-02).
- **FR-3029**: A escrita normal MUST ocorrer fora da thread principal, por fila limitada e consumidor único; a thread chamadora MUST NOT aguardar I/O (D-13).
- **FR-3030**: Eventos descartados por fila cheia MUST ser contados e reportados no próximo evento persistido, sem registrar o conteúdo descartado.
- **FR-3031**: O diretório de diagnóstico MUST ser excluído do backup automático do Android e MUST NOT fazer parte do pacote de backup manual (D-18).
- **FR-3032**: O diagnóstico MUST funcionar com zero eventos, com diretório ausente e com arquivo corrompido, recriando o necessário.

#### Exportação (RF-05)

- **FR-3033**: Ajustes MUST oferecer a ação “Exportar diagnóstico”, com uma linha de situação (quantidade de eventos e data do mais antigo) e feedback de resultado.
- **FR-3034**: A exportação MUST usar o seletor de documentos do Android (`ACTION_CREATE_DOCUMENT`), com nome sugerido `diagnostico-diecast-AAAA-MM-DD-HHmmss.jsonl`, sem arquivo temporário e sem ampliar o `FileProvider` (D-16).
- **FR-3035**: O arquivo exportado MUST ser JSON Lines, com uma linha de metadados (schema, data, versão do app, API, modelo, intervalo coberto) e uma linha por evento retido.
- **FR-3036**: A exportação MUST preservar nível, timestamp, categoria, origem, código, `correlationId`, `occurrenceId` e stack traces seguros.
- **FR-3037**: A exportação MUST incluir **todos** os registros retidos; não há seleção de período nesta versão (D-15).
- **FR-3038**: A exportação MUST reaplicar a política de campos e a sanitização, como defesa em profundidade, mesmo que o arquivo de origem tenha sido alterado (RF-07).
- **FR-3039**: A exportação MUST NOT incluir banco, fotos, JSON/CSV do acervo, conteúdo de arquivo importado, caminho/URI escolhido pelo usuário ou qualquer dado da coleção.
- **FR-3040**: A exportação MUST informar sucesso com quantidade de eventos e bytes, e falha com mensagem em pt-BR acionável; falha MUST NOT deixar estado de carregamento preso nem encerrar o app.
- **FR-3041**: A exportação MUST funcionar sem conexão e MUST NOT enviar nada automaticamente a serviço externo; o evento técnico da exportação MUST conter apenas resultado, quantidade e bytes, sem URI ou caminho (VI.10, RF-08).
- **FR-3042**: A exportação MUST ser segura contra destino inválido, cancelamento, armazenamento cheio e destino somente leitura, sem gravação parcial no destino. Se o documento já tiver sido criado e a escrita falhar, a exportação MUST tentar removê-lo (`DocumentsContract.deleteDocument`); quando a remoção não for possível, MUST informar que o arquivo pode ter ficado vazio e orientar apagá-lo (C10).

#### Proteção de dados (RF-06/RF-07/RF-08, V.7)

- **FR-3043**: É **proibido** registrar ou exportar: preço/valor financeiro, nota/observação pessoal, nome de modelo/série/coleção, foto ou conteúdo de imagem, senha, PIN, token, credencial, chave criptográfica, dado de autenticação, conteúdo de arquivo e informação pessoal desnecessária.
- **FR-3044**: A proteção MUST ocorrer **na origem**: a API do logger MUST NOT aceitar esses dados, nem por campo, nem por mensagem, nem por `Throwable.toString()` (D-05–D-07).
- **FR-3045**: Mensagens de exceção e stack traces MUST ser sanitizados por padrão de segredo/valor e truncados; o evento MUST manter o tipo da exceção e os quadros úteis, sem o trecho sensível (D-22).
- **FR-3046**: Testes com sentinelas fictícias MUST provar que preço e nota não aparecem no arquivo de diagnóstico nem na exportação, inclusive quando presentes em mensagem de exceção (D-23).
- **FR-3047**: O inventário de campos permitidos, mascarados e proibidos MUST ser documentado e revisado antes da implementação ([`data-model.md`](./data-model.md), [`contracts/diagnostics-log.md`](./contracts/diagnostics-log.md)).
- **FR-3048**: Nenhum dado de diagnóstico MUST ser enviado para fora do aparelho sem ação explícita do usuário; não há conta, telemetria, SDK de crash reporting ou permissão de INTERNET.
- **FR-3049**: O diagnóstico MUST NOT registrar caminho de arquivo escolhido, URI de destino, nome de arquivo do usuário ou qualquer identificador de conta/dispositivo além do modelo técnico do aparelho.

#### Arquitetura, compatibilidade e documentação

- **FR-3050**: O mecanismo MUST residir em `:core:data` (log, catálogo, sanitização, correlação, armazenamento, leitura) e a inicialização/UI/exportação em `:app`, sem dependência circular e sem regra de interface na camada de dados (II.1–II.6).
- **FR-3051**: A feature MUST NOT alterar esquema Room, migração, tabela, coluna, índice, `applicationId`, `app_name`, identidade visual ou formato/versão do pacote de backup.
- **FR-3052**: A feature MUST NOT adicionar dependência, permissão, serviço ou chamada de rede; `slf4j-api` e o `AppLogger` morto MUST ser removidos (D-02, D-25).
- **FR-3053**: O diagnóstico MUST funcionar em **API 26 a 36**, com `ApplicationExitInfo` apenas onde a API existe e degradação explícita abaixo dela.
- **FR-3054**: Os testes existentes MUST continuar verdes; nenhum teste MUST ser removido, ignorado ou afrouxado (V.4).
- **FR-3055**: Nenhum aviso novo de Lint MUST surgir nos arquivos alterados; nenhuma supressão de Lint MUST ser adicionada para liberar a entrega (III.11).
- **FR-3056**: O manual do usuário (`docs/manual/MANUAL_USUARIO_COMPLETO.md`), o inventário da ajuda (`specs/002-manual-usuario/inventario.md`) e `docs/dependencias.md` MUST descrever a função, os limites, o que é e o que não é registrado, e a remoção do SLF4J (R.5).
- **FR-3057**: A confirmação e a linha de situação MUST ter alvo ≥ 48 dp, rótulo semântico, contraste ≥ 4.5:1 e funcionar em 360 dp com fonte 200%, nos temas claro e escuro (IV.6, VII.5/VII.10).
- **FR-3058**: O estado da tela de Ajustes MUST sobreviver a rotação/recriação, e a exportação MUST NOT ser disparada duas vezes pela recriação (IV.7).

#### Requisitos não funcionais

- **NFR-3001**: Um evento registrado em contexto normal MUST NOT bloquear a thread chamadora por I/O; o custo por evento MUST ser medido e registrado (V.8).
- **NFR-3002**: O acréscimo de tempo de abertura causado pela instalação do handler e pela limpeza de retenção MUST ser ≤ **50 ms** no aparelho de referência; meta medida, não presumida.
- **NFR-3003**: O diretório de diagnóstico MUST permanecer ≤ **2 MB** em qualquer cenário de volume, incluindo 100.000 eventos simulados. A única exceção é a linha síncrona de crash: ela pode ultrapassar o teto em no máximo **uma linha** até a próxima abertura, quando a rotação/retenção é aplicada (D-11, C8).
- **NFR-3004**: A gravação de um volume alto de eventos MUST NOT causar ANR, queda de quadros perceptível ou crescimento ilimitado de memória.
- **NFR-3005**: O mecanismo MUST ser resiliente a falha de escrita, diretório ausente, arquivo corrompido e concorrência, sem propagar exceção e sem recursão.
- **NFR-3006**: Nenhum evento, arquivo ou exportação MUST conter dado proibido, comprovado por teste com sentinelas (V.7).
- **NFR-3007**: O mecanismo MUST ser 100% local e offline; nenhuma permissão de rede, SDK externo ou envio automático.
- **NFR-3008**: O comportamento do app MUST permanecer o mesmo em falha fatal: o processo encerra como encerraria sem o handler.
- **NFR-3009**: O novo cartão de Ajustes MUST respeitar as classes de janela compacta/média/expandida já tratadas por `FormColumn`, sem corte ou sobreposição; a verificação MUST cobrir regressão de Ajustes (V.10, VII.2/VII.14).
- **NFR-3010**: A exportação de 2 MB MUST concluir em ≤ **3 s** no aparelho de referência, com medição registrada.
- **NFR-3011**: O diagnóstico MUST NOT alterar o conteúdo do banco nem o resultado de qualquer operação de negócio; prova por teste de regressão e por hash do banco antes/depois.
- **NFR-3012**: Erros do próprio diagnóstico MUST ser observáveis apenas no arquivo de diagnóstico (quando possível) e nunca na interface como erro de negócio.

### Key Entities

- **Evento de diagnóstico**: unidade imutável de registro, com id, timestamp, nível, categoria, origem, código, correlação, ocorrência e campos permitidos.
- **Catálogo de eventos**: lista fechada de códigos estáveis (ex.: `APP_START`, `APP_CRASH`, `APP_UNCLEAN_EXIT`, `IMPORT_FAILED`, `BACKUP_FAILED`, `EXPORT_SUCCEEDED`, `DIAGNOSTICS_FIELD_REJECTED`), versionada com o schema.
- **Política de campos**: classificação de cada campo em permitido, permitido com mascaramento, proibido ou dependente de justificativa.
- **Correlação**: identificador de uma operação, com ciclo de vida e propagação; não é dado pessoal.
- **Ocorrência**: identificador de uma falha específica dentro de uma operação.
- **Arquivo de diagnóstico**: arquivo JSONL rotativo em diretório privado, com teto e retenção.
- **Exportação**: arquivo JSONL com metadados e eventos, criado por ação do usuário em destino escolhido por ele.
- **Sessão**: intervalo entre `APP_START` e `APP_STOP`, usado para detectar encerramento não limpo.

## Regras de negócio

- **BR-3001**: Nenhum dado da coleção é pré-requisito para diagnosticar; o diagnóstico registra códigos, contagens e tempos, não conteúdo.
- **BR-3002**: Preço e nota são proibidos em qualquer forma — valor, texto, mensagem de exceção, stack, campo futuro ou exportação.
- **BR-3003**: Falha fatal encerra o app; o diagnóstico registra e sai do caminho.
- **BR-3004**: Identificador de correlação não é identificador de usuário, de aparelho nem de coleção.
- **BR-3005**: O arquivo de diagnóstico nunca cresce sem limite e nunca entra no backup.
- **BR-3006**: Exportar é ação explícita do usuário; não existe envio automático.
- **BR-3007**: Falha do diagnóstico nunca vira falha do app.
- **BR-3008**: O diagnóstico não altera dados, esquema, backup, `applicationId` nem regra de negócio.
- **BR-3009**: O que não está na allowlist não é registrado; não há exceção “só desta vez”.

## Fluxos de navegação e de dados

| Origem | Ação | Efeito |
|---|---|---|
| Abertura do app | `DiecastApp.onCreate` | Instala o handler, registra `APP_START`, detecta encerramento não limpo e aplica retenção |
| Operação de negócio | Início | Cria `correlationId`; eventos da operação carregam o id |
| Operação de negócio | Falha tratada | Evento WARN/ERROR com `occurrenceId`; operação segue o fluxo atual |
| Operação de negócio | Fim/cancelamento | Encerra o escopo de correlação, sem reutilizar o id |
| Falha não tratada | Handler global | Evento FATAL síncrono, sanitizado; delega ao handler padrão; processo encerra |
| Abertura seguinte | Recuperação | `APP_UNCLEAN_EXIT` e, em API 30+, `APP_EXIT_REASON` |
| Ajustes → Diagnóstico | Abrir cartão | Mostra quantidade de eventos e data do mais antigo; nenhuma rota nova |
| Ajustes → Diagnóstico | “Exportar diagnóstico” | Abre o seletor de documentos; nada é enviado |
| Seletor | Destino escolhido | Escreve JSONL com metadados + eventos; feedback com eventos e bytes |
| Seletor | Cancelado | Nenhum arquivo; volta ao cartão sem erro enganoso |
| Seletor | Falha de escrita | Mensagem em pt-BR; sem arquivo parcial; app utilizável |

Nenhuma rota nova é criada; a ação vive na tela de Ajustes existente.

## Success Criteria *(mandatory)*

- **SC-3001**: Em **100%** das falhas não tratadas simuladas, existe uma entrada FATAL com nível, timestamp UTC, `eventId`, `correlationId`, `occurrenceId` e stack trace sanitizado.
- **SC-3002**: Em **100%** dos casos, o processo encerra pelo handler padrão exatamente uma vez; nenhum diálogo próprio, nenhuma tentativa de manter a UI e nenhum loop.
- **SC-3003**: Em **100%** dos eventos de uma mesma operação, o `correlationId` é idêntico; em **100%** de operações concorrentes, não há evento atribuído à operação errada.
- **SC-3004**: Preço e nota fictícios (sentinelas únicas) aparecem **zero vezes** no arquivo de diagnóstico e **zero vezes** na exportação, inclusive quando injetados em mensagem de exceção.
- **SC-3005**: **Zero** ocorrências de token, senha, PIN, chave ou credencial no arquivo e na exportação, comprovado por sentinela.
- **SC-3006**: O diretório de diagnóstico permanece **≤ 2 MB** após 100.000 eventos simulados; nenhum arquivo acima do teto e nenhum evento além da retenção de 14 dias. A única exceção admissível é uma linha de crash até a próxima abertura (C8).
- **SC-3007**: O arquivo exportado abre em ferramenta de análise, contém metadados + eventos e preserva nível, timestamp, categoria, correlação e ocorrência em **100%** dos registros válidos.
- **SC-3008**: A exportação funciona **offline**, em **100%** das tentativas com destino válido, e informa sucesso com eventos/bytes; falha de destino é explicada e não deixa arquivo parcial.
- **SC-3009**: **Zero** mudanças em esquema Room, migrações, `applicationId`, `app_name`, formato do pacote de backup e permissões; `git diff` comprova.
- **SC-3010**: **Zero** avisos novos de Lint nos arquivos alterados e **zero** supressões adicionadas; a suíte existente permanece verde (0 falhas; nenhum teste removido, ignorado ou afrouxado).
- **SC-3011**: O acréscimo de tempo de abertura é **≤ 50 ms** e a exportação de 2 MB conclui em **≤ 3 s** no aparelho de referência, com medição registrada.
- **SC-3012**: O cartão de diagnóstico é legível e acionável em **360 dp com fonte 200%**, nos temas claro e escuro, com alvo ≥ 48 dp e rótulo semântico; não há corte nas classes compacta, média e expandida.
- **SC-3013**: O diagnóstico funciona em **API 26 e API 36**; em API 26–29, a ausência de `ApplicationExitInfo` é tratada sem erro e documentada.
- **SC-3014**: O diretório de diagnóstico **não** aparece no backup automático do Android nem no pacote de backup manual.

## Testes e verificação

**Unitários em `:core:data` (JVM/Robolectric)**

| Alvo | Verificação |
|---|---|
| `DiagnosticsLoggerTest` (RT-01) | Campos obrigatórios; níveis DEBUG–FATAL; timestamp UTC; `eventId` único; categoria/origem/código; campos permitidos; campo fora da allowlist descartado com evento de rejeição sem valor; mensagem livre impossível pela API; falha de escrita não lança |
| `DiagnosticsSanitizerTest` (RT-04) | Sentinela de preço, nota, token, senha e chave em mensagem de exceção/stack → ausente; stack útil preservada; valor truncado; `toString()` de objeto de domínio nunca usado |
| `DiagnosticsCodecTest` | Ida e volta do schema JSONL v1; escape de aspas/quebra; linha truncada e JSON inválido ignorados; `schemaVersion` desconhecido descartado; campo fora da allowlist removido na leitura |
| `DiagnosticsCorrelationTest` (RT-02) | Geração de id; propagação em corrotina e troca de dispatcher; dois escopos concorrentes isolados; `occurrenceId` distinto por falha; id não reutilizado após `close` |
| `DiagnosticsStorageTest` (RT-06) | Rotação em 512 KB; teto de 2 MB; remoção do mais antigo; retenção de 14 dias; arquivo ativo preservado; linha truncada ignorada; diretório ausente recriado; falha de escrita contida; 100.000 eventos sem crescer além do teto |
| `DiagnosticsExportTest` (RT-05) | Metadados + eventos; campos e correlação preservados; política reaplicada; zero eventos gera arquivo válido; banco/fotos/caminho/URI ausentes; falha de destino não deixa conteúdo parcial (documento vazio removido ou explicitamente sinalizado, C10) |
| `AppLoggerRemovalTest` / inspeção de build | `AppLogger` e `slf4j-api` ausentes do código e do grafo de dependências; nenhuma referência órfã |

**Unitários em `:app`**

| Alvo | Verificação |
|---|---|
| `SettingsDiagnosticsViewModelTest` | Estado de exportação (ocioso, exportando, sucesso com eventos/bytes, falha), sem estado preso; exportação duplicada bloqueada; mensagens sem caminho/URI |
| `CrashHandlerTest` (RT-03, unidade com delegado falso) | Instalação, captura, nível FATAL, timestamp, ocorrência, correlação ativa, delegação exatamente uma vez, guarda de reentrância, falha de escrita ainda delega |
| `SessionRecoveryTest` | `APP_START` + ausência de `APP_STOP` → `APP_UNCLEAN_EXIT`; `APP_STOP` presente → sem falso positivo; API < 30 sem `ApplicationExitInfo` → sem erro |
| `BackupExclusionTest` | `backup_rules.xml` e os dois blocos de `data_extraction_rules.xml` excluem `diagnostics`; `images` continua excluído; nenhuma regra de banco/preferências foi removida |

**Instrumentados (Android)**

| Alvo | Verificação |
|---|---|
| `DiagnosticsCrashDeviceTest` (RT-03) | Handler instalado no processo de teste com delegado falso: falha em thread principal e de background gera registro persistido; delegado chamado uma vez; arquivo legível na reabertura; nenhuma perda de dados reais |
| `DiagnosticsExportDeviceTest` (RT-05) | SAF real no emulador: criar documento, exportar, ler de volta, conferir metadados/eventos; cancelamento não cria arquivo; destino somente leitura falha com mensagem |
| `DiagnosticsPrivacyDeviceTest` (RT-04) | Sentinelas de preço/nota/token/senha em execução real; arquivo e exportação sem sentinela; banco e fotos inalterados |
| `SettingsDiagnosticsWindowTest` | Cartão presente, situação “N eventos · mais antigo em …”/“Nenhum registro”, alvo ≥ 48 dp, semântica, contraste, fonte 200%, classes compacta (360 dp), média (700 dp) e expandida (1000 dp), estado preservado na recriação (V.10, C1) |
| `DiagnosticsApiLevelTest` | Exportação e recuperação de sessão em **API 26 e API 36**, com o mesmo resultado observável |
| Regressão | Suíte existente de Ajustes, backup, importação e fluxos críticos permanece verde |

**Lint**: `./gradlew :app:lintDebug` sem avisos novos e sem supressão adicionada.

**Documentação (C4)**: após atualizar o manual e o inventário, rodar
`./gradlew :app:generateManualHelp :app:verifyManualHelp` e `ManualStampTest`; o carimbo
(sha/commit) MUST ser atualizado e nenhum teste pode ser afrouxado.

**Rede e permissões (C11)**: inspecionar manifesto e build em busca de `INTERNET`,
`ACCESS_NETWORK_STATE`, `OkHttp`/`HttpURLConnection` e SDK de crash; o resultado MUST ser zero
ocorrência nova, comprovando NFR-3007.

**Evidências**: saída dos comandos com data, JDK, aparelho/API, contagem de testes, hashes do banco antes/depois, medição de abertura/exportação e captura do arquivo exportado (sem dados reais) em `docs/validacao.md`, seção própria desta feature.

## Impacto na arquitetura

| Módulo | Alteração prevista | Tipo |
|---|---|---|
| `core:data` | Novo pacote `diagnostics`: logger estruturado, catálogo de eventos, política de campos, sanitizador, escopo de correlação, armazenamento rotativo, leitor para exportação | Infraestrutura local |
| `core:data` | Remoção de `AppLogger.kt` e da dependência `org.slf4j:slf4j-api` | Limpeza (R.5, S-02) |
| `app` | `DiecastApp`: instalação do handler e recuperação de sessão; `SettingsScreen`/`SettingsViewModel`: cartão e exportação; ponte de `correlationId` nos ViewModels das operações | Integração |
| `app` | `res/xml/backup_rules.xml` e `data_extraction_rules.xml`: exclusão de `diagnostics` | Privacidade |
| `core:domain` | Nenhuma regra nova; repositórios e erros tipados continuam os mesmos | Sem mudança |
| Documentação | Manual, inventário da ajuda, `docs/dependencias.md`, `docs/validacao.md` | Documentação |

**Banco de dados**: **nenhuma migração**. O esquema permanece v4, sem tabela, coluna ou índice novo. O log não é dado funcional.

**Dependências**: **nenhuma nova**. Uma dependência é **removida** (`slf4j-api`). O formato JSON usa `org.json` da plataforma.

**Compatibilidade**: coleção, fotos, pacotes de backup antigos e fluxos existentes não mudam. `ApplicationExitInfo` é usado apenas em API 30+, com fallback explícito.

## Riscos e possíveis regressões

| Risco | Impacto | Mitigação prevista |
|---|---|---|
| Vazamento de preço/nota por campo futuro ou mensagem de exceção | Incidente de privacidade (V.7) | Catálogo fechado, allowlist, sanitização na origem, sentinelas em teste, revisão do inventário antes do código |
| Handler mascarar falha ou manter app vivo | Comportamento anormal e dados inconsistentes | Delegação única ao handler padrão, teste com delegado falso, proibição de diálogo próprio |
| Falha do logger derrubar o app | Nova fonte de falhas | `runCatching`, fila `trySend`, fallback fixo, teste de armazenamento indisponível |
| Crescimento ilimitado ou cópia no backup | Consumo e vazamento | Teto de 2 MB, rotação/retenção, exclusão explícita dos XMLs de backup, teste de 100.000 eventos |
| Loop de exceções no handler | ANR/travamento | Guarda `AtomicBoolean`, escrita única, nenhuma repetição |
| Correlação vazar entre operações concorrentes | Diagnóstico enganoso | Escopo em `CoroutineContext`, teste com duas operações simultâneas |
| Perda do registro de crash por I/O | Sem evidência | Escrita síncrona limitada + `APP_UNCLEAN_EXIT`/`ApplicationExitInfo` na próxima abertura |
| Exportação incluir dados proibidos | Vazamento no arquivo | Reaplicação da política na exportação, teste com sentinela, exclusão de banco/fotos |
| Arquivo temporário residual | Exposição local | SAF direto, sem temporário; se necessário no futuro, cache privado + limpeza |
| Novo item em Ajustes quebrar responsividade | Regressão visual | `FormColumn` existente, teste em 360/600/840 dp e fonte 200% |
| Impacto no tempo de abertura | Percepção de lentidão | Instalação leve, limpeza fora da main, meta de 50 ms medida |
| Remoção do SLF4J quebrar algo | Build quebrado | Busca por referências, compilação e suíte completa; nenhuma referência real hoje |
| Teste de crash derrubar a instrumentação | Suíte inviável | Handler com delegado falso (D-24); verificação manual documentada para processo real |
| Mudança de relógio do aparelho | Ordem confusa | Timestamp + id; exportação registra intervalo observado |
| `ApplicationExitInfo` indisponível em API 26 | Expectativa frustrada | Degradação explícita e documentada; marcador de sessão como fallback |

**Dependências**: nenhuma externa. Depende do diretório privado do app, do SAF já usado no backup, do `AppDatabase` v4 (apenas para não interferir) e do ciclo de vida do `Application`.

## Matriz de rastreabilidade

| Item de origem | Regra | Requisitos | Critérios | Verificação prevista |
|---|---|---|---|---|
| AF-02 — ausência de log | BR-3001, BR-3007 | FR-3001–FR-3007, FR-3050–FR-3058 | SC-3001, SC-3007, SC-3010 | `DiagnosticsLoggerTest`, regressão |
| AF-02 — ausência de handler global | BR-3003 | FR-3008–FR-3015 | SC-3001, SC-3002, SC-3013 | `CrashHandlerTest`, `DiagnosticsCrashDeviceTest` |
| AF-02 — sem diagnóstico de ANR | BR-3003 | FR-3013, FR-3014 | SC-3001, SC-3013 | `SessionRecoveryTest`, `DiagnosticsApiLevelTest` |
| Correlação (RF-03 / V.7) | BR-3004 | FR-3016–FR-3022 | SC-3003 | `DiagnosticsCorrelationTest` |
| AF-02 — UUID por linha | BR-3004 | FR-3001, FR-3018, FR-3019 | SC-3001, SC-3003 | `DiagnosticsLoggerTest`, `DiagnosticsCorrelationTest` |
| RF-04 — armazenamento local | BR-3005 | FR-3023–FR-3032 | SC-3006, SC-3009, SC-3014 | `DiagnosticsStorageTest`, `git diff` |
| RF-05 — exportação | BR-3006 | FR-3033–FR-3042 | SC-3007, SC-3008, SC-3010 | `DiagnosticsExportTest`, `DiagnosticsExportDeviceTest` |
| V.7 — dados sensíveis | BR-3001, BR-3002, BR-3009 | FR-3043–FR-3049 | SC-3004, SC-3005, SC-3014 | `DiagnosticsSanitizerTest`, `DiagnosticsPrivacyDeviceTest` |
| R.5 — dependência sem registro | BR-3008 | FR-3052 | SC-3009, SC-3010 | Inspeção de `build.gradle.kts`, `docs/dependencias.md` |
| AF-14 (auditoria) | — | **Fora do escopo** (ver §Conflito de identificadores) | — | Permanece na Etapa 3 |

## Plano preliminar de implementação *(detalhamento na fase `/speckit-plan`)*

1. **Catálogo e política**: definir `DiagnosticEvent`, `DiagnosticField`, níveis, categorias, limites de tamanho e sanitização; revisar o inventário de campos com o usuário antes do código.
2. **Logger e escrita**: implementar o logger com fila limitada, consumidor único em IO, JSONL, timestamps UTC e ids; remover `AppLogger`/SLF4J.
3. **Correlação**: implementar `CorrelationScope` em `CoroutineContext`, `occurrenceId` por falha e encerramento garantido.
4. **Handler global**: instalar em `DiecastApp`, delegar ao handler anterior, gravação síncrona com guarda de reentrância e recuperação de sessão/`ApplicationExitInfo`.
5. **Armazenamento**: rotação 512 KB × 4, teto 2 MB, retenção 14 dias, leitura tolerante a linha inválida; exclusão dos XMLs de backup.
6. **Integração de operações**: correlacionar importação, backup, restauração, exclusão, cadastro/edição e reconhecimento, registrando códigos e contagens (sem conteúdo).
7. **Exportação**: cartão em Ajustes, SAF, JSONL com metadados, feedback, estado preservado e acessível.
8. **Testes**: unitários RT-01/02/04/06, instrumentados RT-03/05 e de API 26/36, regressão de Ajustes/backup/importação.
9. **Documentação e evidências**: manual, inventário, dependências, `docs/validacao.md`; medir abertura, exportação, volume e hashes do banco.
10. **Fechamento**: suíte completa verde, lint sem avisos novos, `git diff` de preservação e revisão de segurança/privacidade.

## Itens registrados para depois (fora do escopo)

- **S-02** (da spec 014): resolvido por esta feature ao remover `AppLogger`/SLF4J.
- **S-08**: visualizador de logs no app e filtros por período — só se o volume real tornar a exportação integral insuficiente.
- **S-09**: investigação de ANR em tempo real e integração com `ApplicationExitInfo` para versões antigas via biblioteca — hoje desnecessário e contrário à decisão de zero dependência.
- **S-10**: correção do AF-14 (resultado da exclusão total) — Etapa 3 do plano de evolução, não desta spec.
- **S-11**: correlação automática em todas as consultas de leitura — hoje só operações relevantes, para não gerar volume sem valor.

## Assumptions

- Instância pessoal única no aparelho (A1), sem conta, rede ou telemetria; o arquivo de diagnóstico só sai por ação do usuário.
- **Aparelho de referência**: emulador `hw_test`, Android 16 (API 36), x86_64, `-gpu swiftshader_indirect`, perfil Pixel 5 (1080×2340) — o mesmo de `docs/validacao.md`, usado nas metas NFR-3002/NFR-3010.
- O volume de diagnóstico de uso pessoal é baixo (dezenas a milhares de eventos por sessão); 2 MB e 14 dias são suficientes. Se a medição mostrar o contrário, os valores são revistos por emenda.
- O modelo do aparelho e a versão do app são informação técnica aceitável para suporte e não identificam o usuário; nenhum dado além disso é coletado.
- `org.json` está disponível em `:core:data` (biblioteca Android) em API 26–36.
- `ApplicationExitInfo` existe a partir da API 30; abaixo disso, o marcador de sessão é a evidência possível.
- O SAF é o mecanismo de compartilhamento seguro já usado pelo app e é suficiente para RF-05; não é necessário `ACTION_SEND` nem ampliar o `FileProvider`.
- A tela de Ajustes existente comporta o cartão sem rota nova; se o teste de responsividade mostrar o contrário, a spec MUST ser revista.
- Nenhuma alteração de esquema, backup ou `applicationId` é necessária; se a implementação descobrir o contrário, a spec MUST ser revista antes do código (G2/G3).
- O teste de crash não derruba o processo de instrumentação; a prova em processo real é verificação manual registrada.
- A remoção do `AppLogger` e do SLF4J não afeta nenhum código vivo, porque hoje não há chamadas.

## Critérios de conclusão

1. Existe log estruturado com nível, timestamp UTC, categoria, origem, código, `eventId`, `correlationId` e `occurrenceId` quando aplicável.
2. O handler global captura falhas não tratadas, registra FATAL e delega ao comportamento padrão exatamente uma vez, sem loop, diálogo ou tentativa de manter o app vivo.
3. Eventos da mesma operação compartilham correlação; operações concorrentes ficam isoladas; ids não são reutilizados.
4. O armazenamento é local, privado, limitado a 2 MB, com rotação e retenção de 14 dias, tolerante a linha truncada, e fora do backup do Android.
5. A exportação por SAF gera JSONL com metadados e eventos, informa sucesso/falha, funciona offline e não inclui banco, fotos, conteúdo de arquivo ou caminho/URI.
6. Preço e nota fictícios não aparecem no arquivo nem na exportação, inclusive em mensagem de exceção; token/senha/chave também não.
7. Testes RT-01–RT-06 executados e registrados; suíte existente verde; lint sem avisos novos e sem supressão.
8. Esquema v4, backup, `applicationId`, identidade visual e permissões intactos; `slf4j-api` removido e `docs/dependencias.md` atualizado.
9. Medições registradas: abertura ≤ 50 ms, exportação de 2 MB ≤ 3 s, volume de 100.000 eventos ≤ 2 MB, API 26 e 36 verificadas.
10. Manual, inventário da ajuda e `docs/validacao.md` descrevem o recurso, os limites, o que não é registrado e a limitação de ANR/`ApplicationExitInfo`.
