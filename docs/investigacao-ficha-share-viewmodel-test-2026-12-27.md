# Investigação de falha intermitente — FichaShareViewModelTest

- **Data:** 2026-12-27
- **Branch:** `038-gerador-anuncios-visuais` (sem troca de branch, sem commit/push/merge)
- **Teste:** `app/src/test/java/br/com/diecastcollector/feature/catalog/FichaShareViewModelTest.kt`
- **Método:** `dois toques em gerar nao emitem dois eventos`
- **ViewModel:** `FichaShareViewModel` (SPEC 037)
- **Contexto:** falha intermitente observada durante a auditoria da SPEC 038.
- **Evidências desta investigação:** `build/ficha-share-investigation/` (`regression.log`, `core-regression.log`).

## 1. Problema observado

O teste falhou de forma intermitente em rodadas anteriores (auditorias de 2026-12-26, v1 e v2, e v5 de 2026-12-27) e passou na reexecução. As asserções do teste são:

```kotlin
model.generate()
model.generate()
model.generate()

waitFor { model.state.value.shareEvent != null }
waitFor { !model.state.value.generating }
assertThat(renderer.calls).isEqualTo(1)
```

**Limitação de log:** o log original da falha não foi preservado. Havia apenas o registro da v1 (teste FAILED) e o resumo da v5 (`build/ads-audit-5/tests/resumo-testes.md`), sem a mensagem completa da asserção. A mensagem exata foi obtida na reprodução controlada (seção 3): `expected: 1` / `but was : 2`, na linha da asserção `renderer.calls`.

## 2. Causa raiz comprovada

Corrida de temporização **no teste**, não no código de produção:

1. O teste define `Dispatchers.setMain(UnconfinedTestDispatcher())`. Em `kotlinx-coroutines-test 1.9.0`, `UnconfinedTestDispatcherImpl.isDispatchNeeded()` retorna `false`: a continuação da corrotina roda inline na thread que a retoma.
2. O `FichaShareViewModel.generate()` usa `withContext(Dispatchers.IO)` (thread real de IO). Ao terminar a renderização, a corrotina retoma no contexto `Main` (test dispatcher) inline na própria thread de IO e atualiza `generating = false` e `shareEvent`.
3. A guarda de `generate()` é baseada no estado (`if (snapshot.generating) return`) e é definida de forma síncrona antes do `launch`. No aparelho, `Dispatchers.Main` é serializado, então a guarda funciona: toques são processados em ordem na thread principal.
4. No teste, a thread de teste executa as três chamadas `generate()` em sequência, enquanto a thread de IO pode concluir a primeira geração entre elas. Se isso acontece antes da segunda/terceira chamada, `generating` já voltou a `false`; a próxima chamada inicia uma nova geração legítima e `renderer.calls` passa a 2.
5. A janela é muito curta (três chamadas em microssegundos contra a latência de acordar a thread de IO), por isso a falha é rara e intermitente.

Não há defeito comprovado em `FichaShareViewModel` ou em código de produção: a guarda contra toques repetidos está correta para a thread principal do Android. Nenhuma alteração de produção foi feita.

## 3. Evidências coletadas

- **Inspeção do bytecode** (`kotlinx-coroutines-test-jvm 1.9.0`): `UnconfinedTestDispatcherImpl.isDispatchNeeded` retorna `false` (confirma a retomada inline).
- **Execuções sem correção:** teste/arquivo original executado isoladamente 15 vezes (0 falhas) e mais 10 vezes sob carga de CPU em todos os núcleos (0 falhas) — 25/25 aprovadas, compatível com falha rara.
- **Reprodução controlada temporária:** inserido `Thread.sleep(25)` entre a primeira e a segunda chamada `generate()` no teste original (alteração temporária, revertida em seguida). Resultado: **FAILED** — `expected: 1` / `but was : 2` na linha `assertThat(renderer.calls).isEqualTo(1)`. Isso comprova que, se a geração em IO concluir entre os toques, a próxima chamada gera de novo.
- Após a reprodução, o arquivo original foi restaurado antes da correção definitiva.

Grau de confiança: **alto** (mecanismo comprovado por bytecode e por reprodução controlada com a mensagem exata da asserção).

## 4. Correção aplicada

Somente no teste (`app/src/test/java/br/com/diecastcollector/feature/catalog/FichaShareViewModelTest.kt`):

- Adicionada trava `CountDownLatch` opcional (`gate`) ao dublê `FakeFichaRenderer`; `render()` aguarda a trava quando definida.
- No teste `dois toques em gerar nao emitem dois eventos`, a trava é fechada antes das três chamadas `generate()` e liberada depois delas.
- Assim, a primeira geração permanece em andamento (`generating = true`) durante as três chamadas, tornando a verificação determinística.
- As asserções originais foram mantidas integralmente (incluindo `renderer.calls == 1`). Não foi usado atraso artificial (`sleep`); a trava é apenas sincronização.

Produção, dependências, funcionalidades e outros testes não foram alterados.

## 5. Validação

| Verificação | Comando / condição | Resultado |
|---|---|---|
| Teste afetado (10 rodadas) | `:app:testDebugUnitTest --tests "...FichaShareViewModelTest.dois toques em gerar nao emitem dois eventos"` | 10/10 aprovadas (0 falhas) |
| Classe completa | `:app:testDebugUnitTest` (suíte) | 10/10 testes da classe, 0 falhas |
| Suíte de domínio | `:core:domain:test` (execução real, sem cache) | 288/288 |
| Suíte de dados | `:core:data:testDebugUnitTest` (execução real, sem cache) | 518/518 |
| Suíte do app | `:app:testDebugUnitTest` | 456/456 |
| **Total** | — | **1.262/1.262 (0 falhas)** |
| Testes Android | `:app:assembleDebugAndroidTest` | BUILD SUCCESSFUL |

A quantidade total de testes permanece **1.262**, igual à última execução aprovada. Testes relacionados de ficha (`FichaContentMapperTest`, `FichaModelsTest`, entre outros da suíte) passaram.

## 6. Riscos residuais

- Nenhum risco residual conhecido específico deste teste após a correção.
- Permanecem inalteradas as ressalvas e validações de ambiente da SPEC 038 (B-04, B-05, R-11, R-12; API 27/28; WhatsApp), que não fazem parte desta investigação.

## 7. Situação final

**RESOLVIDO** — causa comprovada, correção aplicada no teste e validada (10/10 no teste afetado; 1.262/1.262 na suíte completa; AndroidTest compila).
