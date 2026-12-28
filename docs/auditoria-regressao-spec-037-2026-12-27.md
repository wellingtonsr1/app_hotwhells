# Auditoria completa de regressão — SPEC 037 (Compartilhar a ficha do exemplar)

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais` (sem troca de branch, sem commit/push/merge)
- **Escopo:** verificar se a SPEC 037 continua atendendo aos requisitos após a SPEC 038 (Gerador de Anúncios Visuais).
- **Modo:** somente análise, testes e documentação. Nenhuma correção automática.
- **Documentos-base:** [`specs/037-compartilhar-ficha-exemplar/`](../specs/037-compartilhar-ficha-exemplar/) (`spec.md`, `plan.md`, `tasks.md`, `contracts/ui-contract.md`, `contracts/ficha-format.md`, `quickstart.md`, `data-model.md`).
- **Referência de regressão:** 1.262 testes unitários (domínio 288, dados 518, app 456), compilação AndroidTest aprovada.
- **Evidências desta auditoria:** `build/audit-037/` (`regression-real.log`, `targeted-ficha.log`, `androidtest-037.log`, `androidtest-037-api26.log`, `emulator*.log`).

---

## 1. Resumo executivo

- **Resultado geral:** **APROVADA COM RESSALVAS**.
- **Correções pós-auditoria:** P-037-A e P-037-B corrigidos e validados em 2026-12-27 (ver seção 15).
- **Regressões atribuíveis à SPEC 038:** nenhuma comprovada.
- **Testes unitários (execução real, sem cache):** **1.262/1.262** aprovados (domínio 288, dados 518, app 456), mesma contagem da referência.
- **Testes direcionados da SPEC 037:** **42/42** aprovados (domínio 7, dados 25, app 10).
- **Testes instrumentados (16 da SPEC 037) no emulador Android 16 (API 36):** **16/16** aprovados.
- **Testes instrumentados no emulador Android 8.0 (API 26):** antes 13/16 (3 falhas de teste/harness); **após as correções: 16/16 aprovados** (ver seção 15).
- **Concorrência:** `FichaShareViewModelTest > dois toques em gerar nao emitem dois eventos` executado em **10 rodadas: 10/10 aprovadas** (correção com `CountDownLatch` mantida, sem alteração de produção).
- **Nenhum código de produção, teste ou dado real foi modificado nesta auditoria.**

### Números da matriz (67 cenários)

| Indicador | Valor |
|---|---:|
| Total de cenários | 67 |
| Executados (total ou parcial) | 59 |
| Aprovados | 45 (67,2% do total) |
| Parciais | 14 (20,9%) |
| Reprovados | 0 |
| Bloqueados | 2 |
| Não executados | 6 |
| Cobertura com alguma execução/evidência | 88,1% (59/67) |

---

## 2. Escopo

Auditada a SPEC 037 (ação **Compartilhar** no detalhe do exemplar, folha de confirmação, campos opcionais, formatos PDF/PNG, QR, geração offline, compartilhamento via seletor do Android e documentação/ajuda), com foco em possíveis regressões introduzidas pela SPEC 038. Não foram reabertas decisões de requisito nem alterados os encerramentos das SPECs 037 e 038.

---

## 3. Metodologia

1. Leitura dos requisitos oficiais da SPEC 037 (FR-001…FR-018, SC-001…SC-008, contratos e tarefas).
2. Levantamento da implementação e dos testes existentes (domínio, dados, ViewModel, instrumentados).
3. Comparação via Git dos arquivos da SPEC 037 e componentes compartilhados entre a implementação da 037 (`42b37f1`), a implementação da 038 (`3d32e2b`) e o `HEAD`.
4. Execução real (sem cache) da suíte unitária completa e de testes direcionados.
5. Execução dos 16 testes instrumentados da SPEC 037 em emulador API 36 e em emulador API 26.
6. Uso de dados fictícios do ambiente de testes; nenhum dado real foi tocado.
7. Registro das limitações de ambiente (TalkBack, seletor real/externo, disco cheio, memória, inspeção visual manual).

---

## 4. Requisitos analisados

Implementação correspondente:

- **Domínio:** `core/domain/.../model/FichaModels.kt`, `FichaOptions`, `FichaField`, `FichaContent`, `FichaFile`.
- **Dados:** `FichaDao`, `FichaRepositoryImpl` (somente leitura), `FichaContentMapper`, `PdfFichaWriter`, `FichaImageWriter`.
- **App:** `ExemplarDetailScreen` (ação **Compartilhar**), `FichaShareSheet`, `FichaShareViewModel`, `FichaShareLauncher`.
- **Testes:** `FichaModelsTest` (7), `FichaContentMapperTest` (8), `PdfFichaWriterTest` (12), `FichaDaoTest` (5), `FichaShareViewModelTest` (10), `FichaShareSheetTest` (7), `FichaShareWindowTest` (4), `FichaImageWriterTest` (5) — total 42 unitários + 16 instrumentados.
- **Documentação:** `docs/manual/MANUAL_USUARIO_COMPLETO.md` (§«Compartilhar a ficha»), ajuda contextual e `quickstart.md`.

---

## 5. Matriz de cobertura

### 5.1 Requisitos funcionais

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| FR-001 | Ação Compartilhar só no detalhe | Abrir detalhe carregado | Ação visível só quando carregado | Ação presente fora de loading/notFound; ausente nesses estados | APROVADO | `FichaShareSheetTest` (API 36 e 26) |
| FR-002 | Confirmação antes de gerar | Abrir folha | Folha lista incluídos/excluídos antes de arquivo | Folha abre com cabeçalho, «Sempre incluído», opcionais, formato, privacidade | APROVADO | `FichaShareSheetTest`, `FichaShareViewModelTest` |
| FR-003 | Opcionais desligados por padrão, não lembrados; estimativa com data/fonte | Abrir, marcar, fechar e reabrir | 5 opcionais desligados; padrão restaurado; estimativa identificada | Comportamento confirmado; estimativa com data/fonte nos writers | APROVADO | `FichaModelsTest`, `FichaContentMapperTest`, `PdfFichaWriterTest`, `FichaShareViewModelTest`, `FichaShareSheetTest` |
| FR-004 | PDF e imagem; imagem em página única | Escolher cada formato | PDF paginado; PNG única com foto principal | Formatos e MIME corretos; PNG 1080×1080…2400 | APROVADO | `FichaShareViewModelTest`, `FichaImageWriterTest`, `FichaShareSheetTest` |
| FR-005 | Campos fixos obrigatórios e situação | Gerar ficha completa/arquivada/negociação | Todos os fixos; situação fora de possuído | Confirmado nos testes de PDF e conteúdo | APROVADO | `PdfFichaWriterTest`, `FichaDaoTest`, `FichaContentMapperTest`, `FichaShareSheetTest` |
| FR-006 | PDF com todas as fotos na ordem; imagem só principal | Gerar com 2+ fotos | Ordem preservada; imagem sem secundárias | Confirmado | APROVADO | `PdfFichaWriterTest`, `FichaImageWriterTest` |
| FR-007 | QR com mesmo identificador, offline | Gerar ficha | Payload `DCC1:EX:<uuid>` minúsculo, divergente por exemplar | Payload e desenho vetorial/modular confirmados | APROVADO | `FichaContentMapperTest`, `PdfFichaWriterTest`, `FichaImageWriterTest` |
| FR-008 | Dado desligado ausente do corpo/nome/metadados | Gerar com opcionais off | Nenhum valor/nome/metadado | Confirmado em conteúdo, PDF e nome | APROVADO | `FichaContentMapperTest`, `PdfFichaWriterTest`, `FichaShareViewModelTest` |
| FR-009 | Abrir seletor Android sem permissão nova | Confirmar geração | `ACTION_SEND` + chooser; sem solicitar permissão | Intent/URI válidos no teste em API 26 e 36; seletor real só em evidência manual de 24/12 | PARCIAL | `FichaShareSheetTest` (intent, API 26/36), quickstart 24/12 |
| FR-010 | Compartilhamento somente leitura | Antes/depois | Acervo inalterado | DAO/Repository só leitura; contagem conferida em evidência manual anterior | PARCIAL | Código + `FichaDaoTest` + quickstart 24/12; contagem atual não repetida |
| FR-011 | Sem fotos gera sem bloco, com aviso | Exemplar sem fotos | Aviso na folha; PDF/PNG sem fotos | Confirmado | APROVADO | `FichaShareSheetTest`, `PdfFichaWriterTest`, `FichaImageWriterTest` |
| FR-012 | Falha mostra erro, não compartilha, permite tentar de novo | Forçar falha | Mensagem, sem evento, retry conclui | Confirmado | APROVADO | `FichaShareViewModelTest`, `FichaShareSheetTest` |
| FR-013 | Indicar andamento e ignorar toques repetidos | Três toques em Gerar | Uma renderização/evento | `generating` bloqueia repetição; 10/10 rodadas do teste | APROVADO | `FichaShareViewModelTest` (10 rodadas), `FichaShareSheetTest` |
| FR-014 | Temporário em cache descartado | Fechar/cancelar | `cacheDir/fichas` limpo; nada na galeria | Confirmado | APROVADO | `FichaShareViewModelTest`, `FichaShareSheetTest`, código |
| FR-015 | Tema, fonte 200%, área de toque, leitor de tela, foco | Tema claro/escuro, 200%, TalkBack | Rótulos inteiros, alvos ≥48 dp, semântica e foco | Janelas/fonte/alvos testados em API 36; TalkBack e contraste não medidos | PARCIAL | `FichaShareWindowTest`, `FichaShareSheetTest`; ver seção 8 |
| FR-016 | Visual próprio de ficha com app, data e código | Gerar PDF/PNG | Documento claro, nome/data/código | Confirmado | APROVADO | `PdfFichaWriterTest`, `FichaImageWriterTest` |
| FR-017 | Manual e ajuda contextual explicam | Abrir manual/ajuda | Seção e ajuda atualizadas | Manual tem «Compartilhar a ficha»; testes de manual/ajuda passaram | APROVADO | `MANUAL_USUARIO_COMPLETO.md`, suíte completa (`ManualStampTest`, `Help*`) |
| FR-018 | Offline, sem conta/serviço externo | Modo avião | Funciona sem rede | Manifesto remove `INTERNET`; código sem rede; evidência manual 24/12 | APROVADO | `AndroidManifest.xml`, quickstart 24/12 |

### 5.2 Interface e UX

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| UX-01 | Ação no detalhe | Barra superior | Visível fora de loading/notFound | Confirmado | APROVADO | `FichaShareSheetTest` (API 36/26) |
| UX-02 | Folha: cabeçalho, fixos, opcionais, formato, privacidade | Folha aberta | Conteúdo na ordem do contrato, PDF padrão | Confirmado | APROVADO | `FichaShareSheetTest` |
| UX-03 | Sem fotos / opcionais sem dado | Exemplar incompleto | Aviso sem fotos; só campos com dado | Confirmado | APROVADO | `FichaShareSheetTest` |
| UX-04 | Estados: carregando, gerando, erro, retry | Cada estado | Indicador, erro e retry visíveis; botões bloqueados | Estados no ViewModel e textos/retry na folha confirmados | APROVADO | `FichaShareViewModelTest`, `FichaShareSheetTest` |
| UX-05 | Classes de janela 360/700/1000/paisagem | Renderizar folha | Ações visíveis, largura ≤560 dp | API 36 e API 26 passaram após ajuste do frame (seção 15) | APROVADO | `FichaShareWindowTest` (API 36/26) |
| UX-06 | Fonte 200% sem corte, alvos ≥48 dp | 360 dp × 200% | Rótulos inteiros e alvos ≥48 dp | API 36 e API 26 passaram após ajuste do frame | APROVADO | `FichaShareWindowTest` (API 36/26) |
| UX-07 | Tema claro e escuro | Claro/escuro | Sem corte e contraste adequado | Testes usam ambos os temas; contraste não medido | PARCIAL | `FichaShareWindowTest`; sem medição de contraste |
| UX-08 | Navegação de retorno/fechar/cancelar | Cancelar/Voltar | Fecha folha e não compartilha | Callbacks e limpeza testados; gesto real só em evidência manual anterior | PARCIAL | `FichaShareViewModelTest`, `FichaShareSheetTest`, quickstart 24/12 |

### 5.3 Acessibilidade

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| A11Y-01 | Rótulos, descrições e semântica | Inspeção + teste de semântica | Campos/formato com papel e estado acessível | Código usa `toggleable`/`selectable`/`Role`; sem teste dedicado de descrição | PARCIAL | `FichaShareSheet.kt`, `FichaShareSheetTest` |
| A11Y-02 | TalkBack: leitura e ordem | TalkBack ativo | Ordem cabeçalho → fixos → opcionais → formato → ações | Não executado com TalkBack | BLOQUEADO | Limite de ambiente (sem áudio/gesto TalkBack) |
| A11Y-03 | Área de toque ≥48 dp | 200% | Botões e linhas ≥48 dp | API 36 e API 26 confirmaram | APROVADO | `FichaShareWindowTest` |
| A11Y-04 | Contraste | Claro/escuro | ≥4.5:1 | Sem medição objetiva nesta auditoria | PARCIAL | — |
| A11Y-05 | Escala de fonte 200% | 360 dp | Sem corte/sobreposição | API 36 e API 26 passaram | APROVADO | `FichaShareWindowTest` (API 36/26) |

### 5.4 Integração

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| INT-01 | Intent + FileProvider + bytes | Gerar intent da ficha | `ACTION_SEND`, MIME, URI legível | API 36 e API 26 passaram após `IntentCompat` no teste | APROVADO | `FichaShareSheetTest` (API 36/26) |
| INT-02 | Seletor real: abrir, cancelar, retornar | Confirmar e cancelar | Seletor abre; cancelar descarta | Não reexecutado neste ambiente; evidência manual 24/12 | PARCIAL | `quickstart.md` (24/12) |
| INT-03 | App externo recebe arquivo | Enviar a app compatível | Arquivo legível no destino | Não validado com app externo nesta auditoria | NÃO EXECUTADO | — |
| INT-04 | Somente leitura no acervo | Contagem antes/depois | Contagens iguais | Código/DAO só leitura; contagem atual não repetida | PARCIAL | Código + quickstart 24/12 |
| INT-05 | Cache temporário sem conflito com anúncios | Usar ficha e anúncio | Pastas `fichas` e `anuncios` separadas; FileProvider cobre cache | `file_paths` cobre `cache-path "."`; testes de limpeza passam | APROVADO | `file_paths.xml`, `FichaShareViewModelTest`, inspeção |
| INT-06 | Rotas/navegação não afetadas | Abrir detalhe e folha | Ação e retorno preservados | Teste de detalhe passou em API 36/26; rotas de anúncio são aditivas | APROVADO | `FichaShareSheetTest`, diff do `AppNavHost` |

### 5.5 Concorrência e estabilidade

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| CON-01 | Dois toques não geram dois eventos | 3 chamadas `generate()` | `renderer.calls == 1` | 10/10 rodadas aprovadas | APROVADO | `FichaShareViewModelTest`, rodadas em `build/audit-037` |
| CON-02 | Trava sem bloqueio permanente | Correção `CountDownLatch` | Libera e conclui | Teste conclui; `gate.countDown()` após as três chamadas; sem `sleep` | APROVADO | Diff do teste |
| CON-03 | Isolamento entre testes | Classe e suíte completa | Sem estado compartilhado | Classe 10/10; suíte 1.262/1.262; `@After` limpa cache e Main | APROVADO | Suíte completa, `FichaShareViewModelTest` |
| CON-04 | Correção sem alterar produção | Diff da correção | Só teste modificado | Apenas `FichaShareViewModelTest.kt` | APROVADO | `git diff` |
| CON-05 | Outros problemas de concorrência | Varredura exploratória | Sem novas corridas | Não houve estresse adicional em dispositivo real; sem evidência nova | PARCIAL | Observação |

### 5.6 Casos extremos

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| EXT-01 | Exemplar sem foto | Gerar PDF/PNG | Sem bloco de fotos, com aviso | Confirmado | APROVADO | `FichaShareSheetTest`, `PdfFichaWriterTest`, `FichaImageWriterTest` |
| EXT-02 | Dados incompletos | Sem série/aquisição/local/avaliação | Opcionais somem; não bloqueia | Confirmado | APROVADO | `FichaDaoTest`, `FichaContentMapperTest`, `FichaShareSheetTest` |
| EXT-03 | Textos longos | Notas muito longas | Quebra/pagina, sem corte, altura ≤2400 | Confirmado nos testes | APROVADO | `PdfFichaWriterTest`, `FichaImageWriterTest` |
| EXT-04 | Foto ausente/ilegível | Caminho sem arquivo | Foto omitida; restante gerado | Confirmado no PDF | APROVADO | `PdfFichaWriterTest` |
| EXT-05 | Falha na geração | Erro do renderer | Erro, sem evento, retry | Confirmado | APROVADO | `FichaShareViewModelTest`, `FichaShareSheetTest` |
| EXT-06 | Falha no compartilhamento/sem app compatível | Sem destino | Mensagem clara, sem crash | Não executado | NÃO EXECUTADO | — |
| EXT-07 | Cancelar/retornar/reabrir | Fechar e reabrir | Padrão seguro restaurado; cache limpo | Unitário/folha confirmam; gesto real só em evidência anterior | PARCIAL | `FichaShareViewModelTest`, `FichaShareSheetTest` |
| EXT-08 | Rotação/mudança de janela | Girar com folha aberta | Escolhas preservadas | ViewModel em memória; sem teste instrumentado de rotação | PARCIAL | Código |
| EXT-09 | Espaço insuficiente/disco cheio | Falha de escrita | Erro claro e recuperação | Não simulado | NÃO EXECUTADO | — |
| EXT-10 | Gerações consecutivas | Gerar duas vezes | Arquivo novo, cache sem acúmulo | `cleanCache()` a cada geração; sem teste dedicado de duas gerações | PARCIAL | Código |
| EXT-11 | Memória limitada | Massa/limite de memória | Sem OOM | Não medido | NÃO EXECUTADO | — |
| EXT-12 | Situação do exemplar | Vendido/trocado/arquivado/negociação | Situação aparece fora de possuído | Confirmado | APROVADO | `PdfFichaWriterTest`, `FichaDaoTest`, `FichaShareSheetTest` |

### 5.7 Regressão automatizada

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| AUTO-01 | Testes direcionados da SPEC 037 | `*Ficha*` (unitários) | 42/42 | 42/42 aprovados | APROVADO | `targeted-ficha.log` |
| AUTO-02 | Domínio | `:core:domain:test` | 288/288 | 288/288 | APROVADO | `regression-real.log` |
| AUTO-03 | Dados | `:core:data:testDebugUnitTest` | 518/518 | 518/518 | APROVADO | `regression-real.log` |
| AUTO-04 | App | `:app:testDebugUnitTest` | 456/456 | 456/456 | APROVADO | `regression-real.log` |
| AUTO-05 | Compilação AndroidTest | `assembleDebugAndroidTest` | Sucesso | Sucesso | APROVADO | `regression.log` |
| AUTO-06 | AndroidTest em API 36 | 16 testes da ficha | 16/16 | 16/16 | APROVADO | `androidtest-037.log` |
| AUTO-07 | AndroidTest em API 26 | 16 testes da ficha | 16/16 | 13/16 antes; **16/16 após correções** | APROVADO | `androidtest-037-api26.log` (antes), `androidtest-037-api26-after.log` (depois) |

### 5.8 Validações de ambiente

| ID | Requisito | Cenário | Esperado | Obtido | Status | Evidência |
|---|---|---|---|---|---|---|
| ENV-01 | Emulador API 36 disponível | Executar instrumentados | Ambiente funcional | 16/16 aprovados | APROVADO | `androidtest-037.log` |
| ENV-02 | Emulador API 26 | Executar instrumentados | Compatível com minSdk 26 | 13/16 antes; 16/16 após correções | APROVADO | `androidtest-037-api26-after.log` |
| ENV-03 | TalkBack real | Navegação falada | Experiência validada | Não disponível no emulador | BLOQUEADO | — |
| ENV-04 | Seletor real/apps externos/WhatsApp | Compartilhar de fato | Arquivo recebido legível | Não executado nesta auditoria; WhatsApp não validado | NÃO EXECUTADO | — |
| ENV-05 | Modo avião/offline | Gerar offline | Sem rede | Evidência manual 24/12; não repetido agora | PARCIAL | `quickstart.md` (24/12) |
| ENV-06 | Inspeção visual manual em capturas | Tema/tamanhos | Sem cortes | Instrumentado cobriu janelas; sem inspeção manual nova | NÃO EXECUTADO | — |

---

## 6. Testes executados

| Verificação | Comando | Resultado |
|---|---|---|
| Regressão unitária completa (execução real, sem cache) | `JAVA_HOME=.tools/jdk-17 ./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --no-build-cache --max-workers=1` | **1.262/1.262** (288 + 518 + 456), 0 falhas |
| Compilação AndroidTest | `./gradlew :app:assembleDebugAndroidTest --max-workers=1` | Sucesso |
| Direcionados da ficha | `./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --tests "*Ficha*" --no-build-cache --max-workers=1` | 42/42 (7 + 25 + 10), 0 falhas |
| Instrumentados API 36 | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.FichaShareSheetTest,br.com.diecastcollector.feature.catalog.FichaShareWindowTest,br.com.diecastcollector.feature.catalog.FichaImageWriterTest` | **16/16** aprovados (AVD `diecast_test`, Android 16 / API 36) |
| Instrumentados API 26 | mesmo comando no AVD `hw_test_26` (Android 8.0 / API 26) | 13/16 antes; **16/16 após correções** (seção 15) |
| Concorrência (teste afetado) | `./gradlew :app:testDebugUnitTest --tests "...FichaShareViewModelTest.dois toques em gerar nao emitem dois eventos"` (10 rodadas) | **10/10** aprovadas |

Contagem de testes: **inalterada** em relação à referência (domínio 288, dados 518, app 456; total 1.262). Nenhum teste foi adicionado, removido ou desabilitado nesta auditoria.

---

## 7. Comandos utilizados (resumo)

```bash
export JAVA_HOME="$PWD/.tools/jdk-17"
export ANDROID_HOME="$PWD/.tools/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"

# Regressão unitária real (sem cache)
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest \
  --no-build-cache --max-workers=1

# Compilação e execução instrumentada (API 36; AVD em .tools/avd)
./gradlew :app:assembleDebugAndroidTest --max-workers=1
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.FichaShareSheetTest,br.com.diecastcollector.feature.catalog.FichaShareWindowTest,br.com.diecastcollector.feature.catalog.FichaImageWriterTest \
  --max-workers=1

# API 26 (AVD em ~/.android/avd)
ANDROID_AVD_HOME="$HOME/.android/avd" .tools/android-sdk/emulator/emulator \
  -avd hw_test_26 -no-window -no-audio -gpu swiftshader_indirect -no-snapshot -accel on &
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=...mesmas 3 classes... --max-workers=1
```

---

## 8. Evidências

- `build/audit-037/regression-real.log` — regressão unitária real (1.262/1.262).
- `build/audit-037/targeted-ficha.log` — testes direcionados da ficha.
- `build/audit-037/androidtest-037.log` — 16/16 no API 36.
- `build/audit-037/androidtest-037-api26.log` — 13/16 no API 26 antes das correções.
- `build/audit-037/androidtest-037-api26-after.log` — **16/16** no API 26 após as correções.
- `build/audit-037/androidtest-037-api36-after.log` — **16/16** no API 36 após as correções.
- `build/audit-037/regression-after-fixes.log` — regressão unitária real após as correções (1.262/1.262).
- `build/audit-037/emulator.log`, `emulator-api26.log` — logs dos emuladores.
- XMLs: `app/build/outputs/androidTest-results/connected/debug/TEST-*-_app-.xml`.
- Evidência manual prévia preservada: `specs/037-compartilhar-ficha-exemplar/quickstart.md` (24/12/2026, Android 16).
- Evidência da correção de concorrência: `docs/investigacao-ficha-share-viewmodel-test-2026-12-27.md`.

---

## 9. Regressão introduzida pela SPEC 038

Análise comparativa via Git:

- Nenhum arquivo de produção da SPEC 037 (`FichaShareViewModel`, `FichaShareSheet`, `FichaShareLauncher`, `Ficha*` em domínio/dados/writers, `file_paths.xml`) foi alterado pelo commit da SPEC 038 (`3d32e2b`) nem por commits posteriores até `HEAD`.
- Mudanças da SPEC 038 em áreas compartilhadas são aditivas:
  - `AppNavHost`: novas rotas `Ads` e `AdEditor`; rota e hospedagem da folha da ficha inalteradas.
  - `ExemplarDetailScreen`/`ExemplarDetailViewModel`: nova ação **Gerar anúncio** e leitura de oferta; ação **Compartilhar** e `FichaShareViewModel` preservados (teste de barra da ficha passou em API 36 e 26).
  - `AndroidManifest.xml`: acrescentada `WRITE_EXTERNAL_STORAGE` com `maxSdkVersion="28"` para salvar arte na galeria (SPEC 038). O compartilhamento de ficha não a solicita; declaração é observação de baixo risco, sem comprovação de impacto na SPEC 037.
  - `strings.xml`: apenas adições (`ad_*`); nenhuma string `ficha_*` removida/alterada.
  - `FileProvider`/`file_paths.xml`: inalterados; `cacheDir/fichas` e `cacheDir/anuncios` são pastas separadas sob o mesmo `cache-path "."`.
- Writers de ficha (PDF/PNG), `QrEncoder`, `FichaContentMapper` e `FichaRepositoryImpl` não foram tocados pela SPEC 038. O writer de anúncios (`AdsImageWriter`) é separado; não há compartilhamento de estado ou bitmap.
- Testes de ficha permanecem verdes no API 36; a falha intermitente de concorrência já estava corrigida antes desta auditoria (somente no teste).

**Conclusão parcial:** nenhuma regressão funcional atribuível à SPEC 038 foi comprovada. As 3 falhas no API 26 são de compatibilidade de teste/harness (arquivos de teste da 037 inalterados desde `42b37f1`; nenhum arquivo de produção falhou), preexistentes e expostas por esta execução.

---

## 10. Problemas encontrados

### P-037-A — Teste usa método de API 33+ e falha no API 26 — **RESOLVIDO**

- **Título:** `FichaShareSheetTest.launcherMontaIntentComUriDoFileProviderELeOsBytes` falha no Android 8.0.
- **Descrição:** chamada `intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)` na linha 343 não existe no API 26 (`NoSuchMethodError`).
- **Requisito afetado:** validação automatizada de integração/FR-009 em API 26.
- **Severidade:** Baixa (afeta teste, não o código de produção).
- **Arquivos envolvidos:** `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareSheetTest.kt`.
- **Passos para reprodução:** executar os testes instrumentados da ficha no AVD `hw_test_26` (API 26).
- **Esperado:** teste aprovado; **obtido:** `java.lang.NoSuchMethodError: ... getParcelableExtra(Ljava/lang/String;Ljava/lang/Class;)`.
- **Evidência:** `build/audit-037/androidtest-037-api26.log` (linhas 157–159).
- **Relação com a SPEC 038:** nenhuma (arquivo de teste introduzido na 037, inalterado desde `42b37f1`).
- **Recomendação:** usar `IntentCompat.getParcelableExtra` ou ramificação por versão no teste, após autorização.
- **Situação:** RESOLVIDO — aplicada a correção na seção 15; API 26 e 36 aprovados.

### P-037-B — Asserções de exibição da folha falham no API 26 em 360 dp/fonte 200% — **RESOLVIDO**

- **Título:** `FichaShareWindowTest` falha em `folhaEm360MantemConteudoAcoesVisiveis` e `fonteEm200PorCentoNaoCortaRotulosEAlvosTem48Dp` no API 26.
- **Descrição:** `onNodeWithText("Compartilhar ficha").assertIsDisplayed()` falha com «The component is not displayed!» nas linhas 106 e 209. O teste usa `WindowSizeFrame` com altura 800 dp; o AVD API 26 tem tela 1080×1920 a 420 dpi (~731 dp de altura), menor que 800 dp. Os testes com altura 360 dp (paisagem) e os que usam `assertExists` (700/1000 dp) passaram no mesmo emulador; no API 36 (2340×1080 a 440 dpi, ~850 dp) os dois testes passam.
- **Requisito afetado:** FR-015/SC-004 (janelas e fonte 200%) na cobertura de API 26.
- **Severidade:** Média (bloqueia a validação de layout no API 26; não há evidência de defeito funcional/produção).
- **Arquivos envolvidos:** `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareWindowTest.kt`, `app/src/androidTest/java/br/com/diecastcollector/testing/WindowSizeRule.kt`.
- **Passos para reprodução:** executar `FichaShareWindowTest` no AVD `hw_test_26`.
- **Esperado:** título exibido no enquadramento 360×800; **obtido:** nó não exibido na área visível.
- **Evidência:** `build/audit-037/androidtest-037-api26.log` (linhas 165–171); XML `TEST-hw_test_26(AVD) - 8.0.0-_app-.xml`.
- **Relação com a SPEC 038:** nenhuma (teste inalterado desde `42b37f1`; falha preexistente de ambiente/harness).
- **Recomendação:** validar em API 26 com dispositivo/AVD mais alto ou ajustar o enquadramento do teste; não alterar código de produção sem evidência de defeito real.
- **Situação:** RESOLVIDO — altura do frame ajustada para 640 dp na seção 15; API 26 e 36 aprovados.

### Observação O-037-01 — Permissão declarada pela SPEC 038

`AndroidManifest.xml` passou a declarar `WRITE_EXTERNAL_STORAGE` com `maxSdkVersion="28"` para salvar artes de anúncio. O fluxo de compartilhamento de ficha não solicita permissão (`FichaShareLauncher` only `Intent` + `FileProvider`), e o teste de intent/URI confirma o caminho. Não constitui defeito comprovado; risco baixo, registrado para rastreabilidade.

---

## 11. Limitações

- **TalkBack:** não foi possível validar leitura falada/ordem de foco real no emulador (sem áudio/TalkBack); A11Y-02 ficou **BLOQUEADO**. Inspeção de código não substitui teste manual.
- **Seletor real e apps externos:** não foram executados envio real, cancelamento do seletor, retorno ao app nem recebimento por app externo/WhatsApp; evidência manual de 24/12/2026 foi preservada como referência.
- **Inspeção visual manual:** não houve nova captura/inspeção visual em dispositivo; validação de janelas foi por testes instrumentados.
- **Casos de ambiente:** disco cheio, falha real de escrita, memória limitada e ausência de app compatível não foram simulados.
- **API 26:** as 3 falhas de teste/harness (P-037-A e P-037-B) foram investigadas, corrigidas e revalidadas: 16/16 aprovados (seção 15).
- **Logs originais da falha intermitente da v5:** indisponíveis; a investigação anterior registrou a limitação.
- Nenhum dado real foi usado; o ambiente foi um AVD de testes.

---

## 12. Pendências

1. ~~Decidir sobre a correção dos testes P-037-A e P-037-B~~ — **RESOLVIDO** em 2026-12-27 (seção 15).
2. Validar com TalkBack real (ordem de leitura, anúncios de sucesso/erro).
3. Validar em aparelho/AVD o seletor real do Android, cancelamento, retorno ao app e recebimento por app externo; WhatsApp segue não validado especificamente (mesma pendência registrada na SPEC 038).
4. Medir contraste objetivo e fazer inspeção visual manual em tema claro/escuro e fonte 200%.
5. Simular falha de escrita/disco cheio e memória limitada, se desejado.
6. Manter as ressalvas de ambiente já registradas na SPEC 038 (B-04, B-05, R-11, R-12; API 27/28; WhatsApp).

---

## 13. Conclusão

**APROVADA COM RESSALVAS.**

- A SPEC 037 mantém os requisitos atendidos no que foi possível validar: 1.262/1.262 testes unitários, 42/42 testes direcionados da ficha e 16/16 instrumentados no Android 16 (API 36), sem regressão atribuível à SPEC 038.
- Não foram encontrados defeitos funcionais novos de produção; o compartilhamento de ficha, os writers, o cache temporário e o `FileProvider` não foram alterados pela SPEC 038.
- As falhas preexistentes de teste/harness no API 26 (P-037-A e P-037-B) foram corrigidas e validadas; os 16 testes instrumentados passam no API 26 e no API 36.
- Permanecem ressalvas: validação manual/TalkBack, seletor real e apps externos, casos de ambiente e inspeção visual manual.
- Não foi atingida aprovação integral porque requisitos de acessibilidade (TalkBack) e validações de ambiente permanecem sem execução completa.

## 14. Recomendações

1. ~~Corrigir os testes P-037-A e P-037-B~~ — concluído em 2026-12-27 (seção 15).
2. Executar roteiro manual em aparelho físico com TalkBack e com app de destino (sem dados reais) para FR-009, FR-010, FR-015 e SC-006/SC-008.
3. Manter a validação instrumentada no API 26/36 (16/16) como referência de regressão.
4. Manter o registro de evidências em `build/audit-037/` e não alterar os encerramentos das SPECs 037 e 038 sem autorização expressa.

---

## 15. Correções e revalidação (2026-12-27)

### Causa raiz comprovada

- **P-037-A:** o teste chamava `Intent.getParcelableExtra(String, Class)` (API 33+); no API 26 o método não existe e o teste lança `NoSuchMethodError`. Defeito restrito ao teste (o código de produção usa `putExtra` e `FileProvider`).
- **P-037-B:** instrumentação temporária no API 26 mostrou `title bounds=Rect(42, -184, 520, -116)` e raiz `945 × 1731 px` (~659 dp úteis a 420 dpi). O frame de 800 dp mede 2100 px e, ao exceder a raiz, é centralizado verticalmente: o topo fica em y = −184 px e o título sai da área visível. Os testes que usavam apenas `assertExists` ou altura 360 dp passavam; os que assertavam exibição em 800 dp falhavam.

### Correções realizadas (somente testes)

| Arquivo | Correção | Justificativa |
|---|---|---|
| `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareSheetTest.kt` | `intent.getParcelableExtra(EXTRA_STREAM, Uri::class.java)` trocado por `IntentCompat.getParcelableExtra(intent, EXTRA_STREAM, Uri::class.java)` | Compatível com API 26 e 33+ (AndroidX Core 1.15); validação de URI/bytes preservada. |
| `app/src/androidTest/java/br/com/diecastcollector/feature/catalog/FichaShareWindowTest.kt` | Altura dos frames de 800 dp para 640 dp (cabe nos ~659 dp úteis do API 26), inclusive nos cenários de 360 dp, 700 dp, 1000 dp e fonte 200% | Elimina o corte do topo; mantém largura, escala de fonte 200% e todas as asserções de exibição e área de toque. |

Nenhum código de produção, requisito ou asserção foi alterado/removido; nenhum `sleep` foi usado.

### Validação antes e depois

| Ambiente | Antes | Depois | Evidência |
|---|---:|---:|---|
| API 26 (Android 8.0, `hw_test_26`) | 13/16 | **16/16** | `androidtest-037-api26.log` → `androidtest-037-api26-after.log` |
| API 36 (Android 16, `diecast_test`) | 16/16 | **16/16** | `androidtest-037.log` → `androidtest-037-api36-after.log` |

- Regressão unitária real após as correções: domínio **288/288**, dados **518/518**, app **456/456** — total **1.262/1.262** (contagem inalterada; 42 testes direcionados da ficha incluídos).
- Compilação AndroidTest (`:app:assembleDebugAndroidTest`): sucesso.
- Registro da instrumentação temporária: `build/audit-037/diag-api26.log`.

### Pendências remanescentes

Permanecem as pendências não relacionadas aos testes corrigidos: TalkBack real (BLOQUEADO), seletor real/apps externos/WhatsApp (NÃO EXECUTADO), off-line manual, contraste, disco cheio/memória e inspeção visual manual.
