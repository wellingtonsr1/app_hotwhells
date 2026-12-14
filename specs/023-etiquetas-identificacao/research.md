# Research — Etiquetas e identificação física (spec 023)

**Data**: 2026-12-14 · **Spec**: [spec.md](./spec.md) · **Entrada**: spec com 5 decisões aprovadas (P-01-A, P-02-A, P-03-A, P-04-A, P-09-A) e 2 aceites pela recomendação (P-06, P-08).

Resultado: nenhum `NEEDS CLARIFICATION` resta. As decisões abaixo fecham a fase 0.

---

## D1 — Codificador de QR Code

**Decisão**: `com.google.zxing:core` **3.5.3**, só para codificar, atrás da interface de domínio `QrEncoder`; implementação em `:core:data`.

**Motivo**: ML Kit decodifica mas não codifica; gerador em nuvem violaria offline. O zxing é JVM puro, Apache-2.0 e o R8 mantém apenas o caminho do `QRCodeWriter`.

**Impacto medido (R.13)**: APK release de 21.228.323 → 21.244.707 bytes, **+16.384 bytes (+0,077%)**, com sonda temporária que manteve o codificador alcançável; removida depois. Sem inicializador nem `ContentProvider`: nenhum custo de startup.

**Alternativas descartadas**: `zxing-android-embedded` (traz Activity de leitura), codificador próprio (risco de Reed-Solomon/máscaras), API web (proibida), `qrose` como codificador (ainda precisa de um).

**Registro**: [`docs/adr-023-codificador-qr.md`](../../docs/adr-023-codificador-qr.md).

---

## D2 — Conteúdo e versão do QR

**Decisão**: `DCC1:<EX|LC>:<uuid>`, correção de erro **M**, versão automática (41 caracteres → versão 3), zona quieta de 4 módulos reservada pelo layout.

**Motivo**: cabe só identidade (RN-01); 41 caracteres mantêm o símbolo pequeno o bastante para 20 mm com módulo ≥ 0,33 mm a 300 dpi. Nível M tolera sujeira leve sem inflar a matriz como Q/H.

**Alternativas**: nível L (menos robusto), Q (símbolo maior, exigiria mais área), URL/deep link (o app não tem deep link e só `MainActivity` é exportada), JSON no QR (dado mutável dentro do símbolo, contra D-04).

**Risco tratado**: etiqueta velha com formato novo → prefixo de versão e erro `UnsupportedVersion` (RN-11, D-10).

---

## D3 — Código textual da localização

**Decisão**: derivar do `location.id` em Base32 Crockford, 8 caracteres em dois grupos (`L-7K3M-9QX2`), sem coluna e sem contador (P-02-A).

**Motivo**: `internal_code` único já resolve o exemplar (D-02). Para localização, derivar evita migração, contador e risco de reuso após arquivamento. O alfabeto Crockford remove `I`, `L`, `O`, `U` e trata `O→0`, `I→1` na digitação.

**Colisão**: 40 bits; para 1.000 localizações a probabilidade por aniversário é ≈ 0,045%. Tratamento: a geração avisa quando dois registros produzem o mesmo código curto e o QR continua sendo o caminho confiável; nada é renumerado.

**Alternativas**: coluna `label_code` sequencial (`CX-001`, legível, mas exige migração 5→6, contador e risco de reuso), UUID completo (26 caracteres, digitação inviável), só QR (perde o RF04).

---

## D4 — Composição única de prévia e PDF

**Decisão**: um `LabelLayoutEngine` puro em `:core/domain` converte `LabelSheetConfig` + itens em `List<LabelPage>` com primitivas em milímetros. Dois renderizadores consomem a mesma lista: Compose (prévia) e `PdfDocument` (arquivo).

**Motivo**: garante D-07 e SC-4006 (nada cortado) com um único cálculo; a prévia vira desenho do mesmo modelo, sem segunda implementação de layout.

**Alternativas**: desenhar a prévia direto do PDF em bitmap (perde nitidez e zoom, e acopla a prévia ao `PdfDocument`); calcular layout duas vezes (risco de divergência).

**Testes**: layout puro em JVM (dimensões, paginação, truncamento) e comparação prévia × PDF pela contagem de páginas.

---

## D5 — Geração do PDF

**Decisão**: `android.graphics.pdf.PdfDocument`, página A4 em pontos (1 mm = 2,8346 pt), texto vetorial, QR desenhado como retângulos por módulo, em `Dispatchers.Default` com progresso; gravação por SAF com `createDocument` e nome `etiquetas-diecast-AAAA-MM-DD-HHmmss.pdf`.

**Motivo**: já é o padrão do app (`PdfReportWriter`, relatório de inventário) e atende NFR-4004 sem dependência nova.

**Alternativas**: biblioteca PDF externa (dependência grande, sem ganho), WebView/HTML (contra R.14), PNG por etiqueta (P-04-A: fora da v1).

**Risco tratado**: 1.000 etiquetas sem estourar memória — páginas escritas em sequência, sem bitmap intermediário (NFR-4003).

---

## D6 — Leitura de etiqueta

**Decisão**: rota própria `LabelScanScreen` reusando a captura de foto e o `MlKitBarcodeProvider`; resolução em `ResolveLabelUseCase` + `LabelResolver` no domínio, com resultado tipado (`LabelResolution`). Sem `RecognitionProposal`, sem confiança, sem gravação.

**Motivo**: a semântica é outra (achar registro vs. cadastrar produto) e separar evita regressão no fluxo de código de barras (FR-4050, P-07-A). O contrato está em [`contracts/label-resolution.md`](./contracts/label-resolution.md).

**Alternativas**: decidir pelo formato dentro da tela de produto (mistura fluxos e desfechos), detecção contínua na câmera (o app usa foto estática; mudaria o modelo de captura).

---

## D7 — Código de exemplar e busca por código

**Decisão**: usar `internal_code` como texto e a busca integrada do Catálogo (spec 011) para achar por código digitado; nenhum índice novo.

**Motivo**: o índice único de `internal_code` já existe (FR-4004, FR-4048). A digitação cobre QR danificado sem tela nova de busca.

**Verificação**: consulta por `internal_code` continua < 300 ms (R.7); teste de leitura por código inexistente devolve `NotFound` sem travar.

---

## D8 — Histórico

**Decisão**: um `history_entry` por elemento etiquetado, `field = "label_printed"`, `new_value` = quantidade de etiquetas, `source = "label"`, em transação única do lote (P-09-A, FR-4045).

**Motivo**: reusa a trilha append-only existente, sem tabela de log e sem duplicar auditoria (D-09, II.5). `history_entry` é polimórfica por (`entity_type`, `entity_id`), então serve para exemplar e localização.

**Alternativas**: tabela `label_print_log` (duplicaria auditoria), nada registrado (perderia a rastreabilidade pedida em RF13).

**Risco**: lote de 1.000 grava 1.000 linhas — trancamento aceitável em transação única curta; medir no teste de performance.

---

## D9 — Estado da tela e seleção

**Decisão**: dois níveis de estado, ambos **só em memória**.

| Estado | Onde vive | Sobrevive a |
|---|---|---|
| Seleção e cópias (`EX:<id>` / `LC:<id>`) | `SavedStateHandle` do `LabelsViewModel` | rotação, recriação, voltar da prévia |
| `LabelSheetConfig` (modelo, dimensões, margens, campos, cópias padrão) | `LabelSessionStore` — `@Singleton` em memória em `app/.../feature/labels/` | sair da tela e voltar, troca de contexto, rotação |

**Motivo**: o cenário 4 da US4 pede que o ajuste continue aplicado quando o usuário sai da tela e volta; o `SavedStateHandle` do destino morre ao remover a entrada da pilha, e por isso não basta. O store é memória pura: morre com o processo, não grava ficheiro, DataStore nem tabela, então continua a respeitar P-01-A (nenhum modelo persistido) e FR-4025. A seleção **não** é herdada de outra abertura: cada entrada recomeça a partir do contexto (detalhe, localização, catálogo).

**Limites**: o ajuste vale para a execução atual do app; depois de fechar o app, volta o modelo predefinido. Sem sync, sem backup, sem migração — nada disso muda.

**Limite**: seleção de 1.000 chaves em `Bundle` fica bem abaixo do limite de transação (~500 KB); acima disso a tela carrega a seleção por consulta de origem ("todos os itens desta localização").

**Limpeza**: o `LabelSessionStore` expõe `reset()` para uso futuro (ex.: "restaurar modelo padrão"); na v1 nada o chama sozinho, porque limpar a cada saída anularia o cenário 4.

---

## D10 — Teste de QR sem aparelho

**Decisão**: teste JVM em `:core/domain`/`:core/data` codifica o payload com `QrEncoder` e decodifica a matriz com o leitor do zxing em escopo de teste; teste instrumentado confirma a leitura pelo ML Kit na tela real.

**Motivo**: T08 fica rápido e determinístico; T09 cobre o leitor de produção. O zxing em modo leitura existe só no classpath de teste, sem entrar na produção.

**Alternativas**: só instrumentado (lento e dependente de emulador), só JVM (não prova o leitor real).

---

## Pendências de verificação (entram nas tarefas, não bloqueiam o plano)

| Item | Quando |
|---|---|
| Tempo de abertura do app (R.13/startup) medido com zxing presente | tarefa de medição do lote de dependência |
| Tempo de geração de 1.000 etiquetas contra NFR-4002 | tarefa de performance |
| Linha do zxing em `docs/dependencias.md` | junto com a dependência no build |
