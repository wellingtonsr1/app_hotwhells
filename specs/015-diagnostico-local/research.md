# Research: Diagnóstico local estruturado

**Feature**: `015-diagnostico-local` | **Date**: 2026-12-05

Este documento resolve os pontos de engenharia da spec antes do desenho. Cada decisão tem
alternativas rejeitadas; nenhuma introduz dependência, permissão ou serviço externo.

---

## R-01 — Onde persistir

**Decision**: arquivos JSON Lines em `context.filesDir/diagnostics/`, um objeto JSON por linha,
UTF-8, com um arquivo ativo e até três arquivos rotacionados.

**Rationale**: o banco Room é a fonte de verdade da coleção e tem migrações, FTS, triggers e
backup próprios; colocar log nele cria acoplamento, exige migração e coloca o acervo em risco se
a rotação falhar (Art. I). `filesDir` é privado, não é limpo pelo sistema como `cacheDir`, e
append sobrevive a encerramento sem transação pendente. A leitura linha a linha tolera a última
linha truncada.

**Alternatives considered**:
- Tabela Room `diagnostic_event`: consultas melhores, mas migração, inflação do banco, risco de
  contenção com escrita de negócio e backup automático do banco levaria o log para a nuvem.
- `cacheDir`: o sistema pode apagar; a evidência de crash desapareceria.
- `SharedPreferences`: não é append-only, reescreve o XML inteiro e não tem rotação por tamanho.

---

## R-02 — Serialização JSON

**Decision**: `org.json.JSONObject`/`JSONArray` da plataforma, com encode manual de uma linha e
escape garantido pela API; decode na leitura para validação.

**Rationale**: `org.json` já faz parte do Android em API 26–36 e está disponível no módulo
`core:data`. Não adiciona artefato, licença ou superfície. O formato é simples (valores string,
número e nulo), sem polimorfismo.

**Alternatives considered**:
- Gson, Moshi ou kotlinx-serialization: dependência nova sem necessidade; R.4/R.5 exigem
  justificativa e inventário, e a feature não justifica.
- Montar JSON por concatenação: escape de aspas, barras e quebras é fácil de errar e cria JSON
  inválido.
- `android.util.Log` apenas: não é consultável nem exportável como arquivo estruturado e não
  atende V.7.

---

## R-03 — Concorrência e caminho normal de escrita

**Decision**: `DiagnosticsLogger` expõe API síncrona barata que monta o evento, aplica a política
e faz `Channel.trySend` em um canal de capacidade **256**. Um único consumidor, em
`CoroutineScope(SupervisorJob() + Dispatchers.IO)`, serializa a escrita. Fila cheia incrementa um
`AtomicLong` de descartados; o próximo evento persistido carrega o contador em
`DIAGNOSTICS_DROPPED`.

**Rationale**: a thread chamadora (inclusive main) nunca espera I/O; um único consumidor evita
intercalação de linhas e mantém a ordem; `SupervisorJob` impede que uma falha de escrita cancele
o logger inteiro. A fila limitada protege memória em volume alto (RNF-01/RNF-02).

**Alternatives considered**:
- Escrita síncrona em todo evento: bloqueia a UI e viola RNF-3001.
- `GlobalScope`: sem supervisão e sem possibilidade de teste determinístico.
- Múltiplos escritores com trava: mais contenção e risco de linha intercalada.
- Fila ilimitada: cresce sem limite quando o disco está lento.

---

## R-04 — Handler global de falhas

**Decision**: instalar em `DiecastApp.onCreate`, guardando `Thread.getDefaultUncaughtExceptionHandler()`
como delegado. Em `uncaughtException(thread, throwable)`:
1. `AtomicBoolean` garante uma única execução por falha; se já estiver registrando, não reentra.
2. Monta um `DiagnosticEntry` FATAL com `occurrenceId`, `correlationId` (ThreadLocal/ativo),
   thread, versão do app, API e stack sanitizado.
3. Serializa **uma linha** e faz `append` síncrono no arquivo ativo, com timeout de escrita
   limitado (operação local; sem rede).
4. Em `finally`, chama o delegado anterior (ou o comportamento padrão) **exatamente uma vez**.

**Rationale**: preserva o comportamento padrão do Android (RF-3010), não tenta manter a UI viva e
não engole a falha. A fila assíncrona não serve nesse caminho porque o processo está morrendo
(D-11). A guarda impede loop se o próprio logger falhar.

**Alternatives considered**:
- `Thread.setDefaultUncaughtExceptionHandler` com fila: perderia o evento se a morte for imediata.
- Handler que mostra Activity de erro: viola RF-02, cria estado indefinido e pode gerar novo crash.
- Crash reporting SDK: dependência, rede e violação de VI.10/V.7.
- `Process.killProcess`/`exitProcess` no handler: desnecessário e pode impedir o comportamento
  padrão do sistema; o delegado já encerra.

**Verificado no projeto**: não há nenhum `UncaughtExceptionHandler` hoje (`DiecastApp.kt` só
configura WorkManager), então a instalação não conflita com outro mecanismo (AF-02).

---

## R-05 — Recuperação após encerramento não limpo e ANR

**Decision**: gravar `APP_START` no início da sessão e `APP_STOP` quando o app vai para segundo
plano de forma ordenada (via `ProcessLifecycleOwner` ou `ActivityLifecycleCallbacks`, a decidir na
implementação sem dependência nova). Na abertura, se houver `APP_START` sem `APP_STOP` da sessão
anterior, registrar `APP_UNCLEAN_EXIT`. Em API 30+, consultar
`ActivityManager.getHistoricalProcessExitReasons()` e registrar `APP_EXIT_REASON` com
`reason`/`timestamp`/`importance` (sem stack, sem permissão). Em API 26–29, registrar apenas o
marcador de sessão.

**Rationale**: é a estratégia de recuperação exigida por RF-02 quando a persistência imediata
falha; cobre ANR, morte por memória e crash cujo append não ocorreu. `ApplicationExitInfo` é API
de plataforma, não dependência, e não requer permissão.

**Alternatives considered**:
- Interceptar ANR em tempo real: não há API pública; prometer seria falso.
- `ActivityManager` com permissão `GET_TASKS`: permissão desnecessária e restrita.
- Serviço/worker que monitora o processo: complexidade e consumo sem valor para uso pessoal.
- Não fazer nada: deixa buraco justamente nos casos em que o crash não pôde ser gravado.

**Verificado**: `minSdk` 26; `ApplicationExitInfo` existe a partir da API 30. O código precisa de
`Build.VERSION.SDK_INT >= 30` e de tratamento de `SecurityException`/`IllegalArgumentException`
(casos de OEM), sem propagar.

---

## R-06 — Correlação entre componentes e threads

**Decision**: `@JvmInline value class CorrelationId(val value: String)` criado por
`DiagnosticsCorrelation.start(): CorrelationScope`. O escopo é um `CoroutineContext.Element`
(`CorrelationElement`) e também registra o id em um `ThreadLocal` e em um `AtomicReference` de
“operação ativa” (melhor esforço para o handler de crash). `occurrenceId` é criado por falha.
O escopo é fechado em `finally`/`use`, limpando ThreadLocal e a referência ativa.

**Rationale**: a propagação explícita em `CoroutineContext` atravessa `withContext`, `async` e
`flow` sem estado global mutável entre operações. O `ThreadLocal` cobre chamadas síncronas na
mesma thread; a referência ativa serve apenas ao handler, que roda na thread da falha e não tem
acesso ao contexto da corrotina. Operações concorrentes mantêm ids distintos.

**Alternatives considered**:
- Um `UUID` por linha (estado atual): não correlaciona nada (AF-02).
- `ThreadLocal` sozinho: perde a correlação ao trocar de dispatcher.
- Um id global único por processo: mistura operações concorrentes e não tem ciclo de vida.
- Propagar por parâmetro em todas as funções: explícito, mas atravessa domínio e repositórios sem
  necessidade e polui assinaturas; o contexto de corrotina é o mecanismo idiomático.

**Limite aceito**: o handler de crash pode não ver o id se a falha ocorrer em thread sem
ThreadLocal e sem operação ativa; nesse caso usa um id próprio da ocorrência (RF-3022).

---

## R-07 — Política de campos e sanitização na origem

**Decision**:
- A API aceita apenas `DiagnosticEvent`, `DiagnosticLevel`, `DiagnosticCategory`,
  `CorrelationId`, `occurrenceId` opcional, `Map<DiagnosticField, String>` e `cause: Throwable?`.
- `DiagnosticField` é um enum com chave e tamanho máximo. Não existe campo de texto livre.
- `DiagnosticSanitizer` remove padrões de valor/segredo (`R$ …`, `preco=…`, `valor=…`,
  `nota=…`, `senha=…`, `password=…`, `token=…`, `secret=…`, `pin=…`, `authorization=…`,
  `bearer …`, `chave=…`) de mensagens de exceção e stack, trunca a mensagem (200 caracteres) e o
  stack (32 quadros/16 KB).
- O stack é do `Throwable` da falha; nunca `toString()` de entidade, `Bundle`, `Intent` ou
  `Cursor`.

**Rationale**: proteção na origem (RF-3044) é a única forma de garantir que um campo futuro não
vaze. A allowlist também limita tamanho e cardinalidade, o que ajuda o teto de 2 MB.

**Alternatives considered**:
- Mapa `String→Any` com limpeza na exportação: sempre esquece um caminho; viola RF-3044.
- Criptografar o log: não resolve o vazamento na exportação e adiciona gestão de chave.
- Não registrar stack: perde a causa-raiz, que é o objetivo do AF-02.

**Verificado**: preço é `Long` em centavos e nota é texto livre no domínio; ambos só chegariam ao
log se um chamador passasse `toString()` ou mensagem interpolada. A API torna isso impossível.

---

## R-08 — Rotação, teto e retenção

**Decision**: arquivo ativo `diagnostics-<epochMillis>.jsonl`; antes de anexar, se
`tamanho + linha > 512 KB`, fecha, remove arquivos além dos 3 mais recentes e abre um novo
(`epochMillis` novo). Na abertura e em cada rotação, remove arquivos com `lastModified` anterior a
14 dias. Teto total verificado após a rotação; se ainda exceder 2 MB, remove o mais antigo.

**Rationale**: limites simples, determinísticos e testáveis com arquivos pequenos. O teto de 2 MB
é suficiente para semanas de uso pessoal e não pesa no backup (que o exclui de qualquer forma).

**Alternatives considered**:
- Rotação por data: previsível, mas um dia de DEBUG pode crescer sem limite.
- Um arquivo único com `truncate`: perde o histórico recente de uma vez.
- Job periódico de limpeza: consumo e complexidade; a limpeza na abertura/rotação basta.

**Valores provisórios**: 512 KB, 4 arquivos, 14 dias e 2 MB; a medição de volume (SC-3006) pode
levar a ajuste por emenda.

---

## R-09 — Exportação

**Decision**: `ActivityResultContracts.CreateDocument("application/jsonl")` (ou
`application/octet-stream` se o provedor não aceitar `jsonl`) com nome sugerido
`diagnostico-diecast-AAAA-MM-DD-HHmmss.jsonl`; o ViewModel abre o `OutputStream` pelo
`ContentResolver` e o store escreve, em streaming, uma linha de metadados e uma por evento.
Nenhum arquivo temporário; nenhum novo path no `FileProvider`.

**Rationale**: o SAF é o mecanismo seguro já usado pelo backup (`DataControlViewModel`), dá ao
usuário o controle do destino e não deixa cópia residual. O formato JSONL preserva evento por
evento e permite leitura parcial.

**Alternatives considered**:
- `ACTION_SEND` + `FileProvider`: exigiria `cache-path` novo e limpeza de temporário; mais
  superfície e risco de resíduo.
- Exportar direto para `Downloads` sem SAF: exige permissão/MediaStore e menos controle.
- ZIP com vários arquivos: desnecessário para ≤ 2 MB e menos legível.

**Formato**: primeira linha
`{"schemaVersion":1,"type":"export","exportedAt":"…","appVersion":"…","apiLevel":36,"device":"…","from":"…","to":"…"}`;
depois, exatamente as linhas de evento já validadas e re-sanitizadas. Sem contagem no cabeçalho
(a UI conta as linhas exportadas).

---

## R-10 — Integração na UI

**Decision**: um cartão “Diagnóstico” em Ajustes, no `FormColumn` existente, com:
- linha de situação (`N eventos · mais antigo em dd/MM/yyyy` ou “Nenhum registro”);
- botão “Exportar diagnóstico” com alvo ≥ 48 dp;
- estado de exportação e mensagem de sucesso/falha no próprio cartão, sem diálogo modal;
- `rememberLauncherForActivityResult(CreateDocument)` na rota, repassando a Uri ao ViewModel.

**Rationale**: menor superfície, sem rota nova, sem tela de leitura. O padrão de cartões de Ajustes
já cobre acessibilidade, limites de largura e rolagem (Spec 005/006).

**Alternatives considered**:
- Tela de logs com filtros: escopo maior e mais risco de exposição na tela.
- Ação dentro de “Controle de dados”: mistura exportação de acervo com diagnóstico e aumenta o
  risco de o usuário compartilhar o pacote errado.
- Ícone na barra superior: menos descoberta e mais ruído visual.

---

## R-11 — Fronteiras de módulo e injeção

**Decision**: o pacote `data/diagnostics` contém logger, catálogo, sanitizador, codec, store,
correlação e `DiagnosticsRepository` (interface + impl). O módulo `app` contém a ponte Android do
handler, a instalação em `DiecastApp`, o `DiagnosticsModule` (bind Hilt) e a UI/ViewModel de
Ajustes. A correlação é criada nos ViewModels/use cases de operação e passada ao logger.

**Rationale**: mantém o acesso a arquivos e a política longe da UI (II.3/II.4), sem criar módulo
novo (R.13) e sem dependência circular (`app` → `core:data` → `core:domain`). A UI não recebe
`DiagnosticEntry` cru; recebe apenas `DiagnosticsSummary` e resultado de exportação.

**Alternatives considered**:
- Módulo `core:diagnostics`: isolamento maior, mas novo módulo, configuração e custo sem
  necessidade para ~8 arquivos.
- Logger em `core:ui`: camada errada, daria à UI acesso a arquivo.
- Handler dentro de `core:data`: depende de `Application` e ciclo de vida; a ponte fica melhor em
  `app`.

---

## R-12 — Remoção do AppLogger e do SLF4J

**Decision**: apagar `core/data/src/main/kotlin/br/com/diecastcollector/data/logging/AppLogger.kt`
e remover `implementation("org.slf4j:slf4j-api:2.0.7")` de `core/data/build.gradle.kts`. Não há
outra referência no repositório. Atualizar `docs/dependencias.md` com a nota de remoção.

**Rationale**: S-02 da spec 014 e R.5. Manter um logger morto e uma dependência sem binding é
ruído e falsa sensação de cobertura de V.7. A remoção reduz o artefato.

**Verificado**: busca por `AppLogger` retorna apenas o próprio arquivo; `slf4j` não aparece no
version catalog nem em outro `build.gradle.kts`. A remoção não quebra compilação.

**Alternatives considered**:
- Manter e conectar ao mecanismo novo: o nome e a API por mensagem livre contrariam a política de
  campos; substituir é mais seguro.
- Mover para o catálogo e registrar: ainda seria código morto.

---

## R-13 — Como testar a falha fatal sem derrubar a instrumentação

**Decision**: `CrashHandler` recebe o delegado por parâmetro (em produção,
`Thread.getDefaultUncaughtExceptionHandler()`; em teste, um `RecordingHandler`). O teste
instrumentado instala o handler, chama `uncaughtException` em uma thread de teste e verifica:
arquivo persistido, FATAL, timestamp, ocorrência, correlação e delegado chamado uma vez. O
processo do teste continua vivo. A prova em processo real (matar e reabrir) fica como verificação
manual registrada em `docs/validacao.md` no fechamento.

**Rationale**: RT-03 exige teste seguro; derrubar o processo de instrumentação inviabiliza a
suíte e pode perder dados de outros testes. O caminho de produção é o mesmo, com outro delegado.

**Alternatives considered**:
- `UiAutomation.executeShellCommand("am crash <pkg>")`: derruba o processo e interrompe a suíte;
  útil apenas em roteiro manual.
- `Process.killProcess`: idem.
- Não testar: viola V.1/V.2.

**Limitação registrada**: o teste automatizado não prova o encerramento real do processo pelo
Android; prova o registro e a delegação. O roteiro manual cobre o encerramento.

---

## R-14 — Backup do Android

**Decision**: adicionar `<exclude domain="file" path="diagnostics" />` em `backup_rules.xml`
(API 26–30) e em `data_extraction_rules.xml` nos blocos `cloud-backup` e `device-transfer`
(API 31+). O pacote manual permanece inalterado e não inclui o diretório.

**Rationale**: V.7/RF-3031 e AF-05: log não é dado do usuário para backup e não deve ir para a
nuvem. O `include domain="file" path="."` já existente continua válido; o exclude é mais
específico e o lint aceita.

**Alternatives considered**:
- Deixar fora das regras: o include de `file` copiaria `diagnostics` para o Google.
- Desligar `allowBackup`: mudaria comportamento de produto (AF-04/AF-05) e está fora do escopo.
- Guardar em `no_backup/`: `Context.getNoBackupFilesDir()` também é opção e dispensa XML, mas o
  diretório é menos descoberto em suporte e o teste de exclusão explícita fica menos claro;
  `filesDir` + exclusão é o que o plano adota.

---

## R-15 — Medição e aparelho de referência

**Decision**: usar o mesmo `hw_test` (Android 16/API 36, x86_64, `-gpu swiftshader_indirect`,
Pixel 5 1080×2340) de `docs/validacao.md`, com JDK 17 em `.tools/jdk-17` e SDK em
`.tools/android-sdk`. Medir: abertura (3 execuções, mediana), exportação de 2 MB (3 execuções),
100.000 eventos (tamanho final e tempo), memória do processo antes/depois, e hash do banco antes/
depois de uma operação com diagnóstico ativo. Rodar os instrumentados de API em `hw_test` (36) e
em um AVD API 26.

**Rationale**: V.8/V.9 e a prática já registrada nas specs 003/007/014. Sem medição, 50 ms/3 s/2 MB
são metas provisórias, não garantias.

**Alternatives considered**:
- Declarar os números como garantia: viola V.8.
- Medir só em emulador com GPU de software e extrapolar: aceitável como meta provisória, mas
  registrado como limitação.
- Não medir volume: o teto de 2 MB é justamente o que precisa de prova (SC-3006).
