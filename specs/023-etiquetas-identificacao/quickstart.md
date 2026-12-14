# Quickstart — validação da spec 023

**Objetivo**: provar, de ponta a ponta, que a etiqueta gerada abre o registro certo, continua válida depois de mudanças e não quebra o que já existe.

## Pré-requisitos

```bash
export JAVA_HOME=/d/IA/app_hotwhells/.tools/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME="$LOCALAPPDATA/Android/Sdk"
```

- Aparelho ou emulador API 26+ com câmera; app instalado em variante `debug` (a `release` exige `keystore.properties`).
- Um exemplar cadastrado com código `HW-000123` e uma árvore `Estante 01 → Prateleira A → Caixa 03` com 3 exemplares.
- App de PDF/impressão instalado. Sem impressora física, use uma folha A4 comum e a leitura na tela (foto do QR exibido pelo visualizador de PDF).

## 1. Verificação automatizada

```bash
# domínio: código derivado, payload, layout, truncamento, resolução
./gradlew :core:domain:test

# dados: PDF, dimensões, histórico, regressão de backup
./gradlew :core:data:test

# UI: telas, temas, classes de janela, leitura (emulador/aparelho)
./gradlew :app:connectedDebugAndroidTest

# release: tamanho do APK e do startup (R.13)
./gradlew :app:assembleRelease
ls -l app/build/outputs/apk/release/app-release.apk
```

Esperado: todos passam; APK de release até 21,26 MB (linha de base 21,23 MB + 16 KB do zxing, ADR-023).

## 2. Etiqueta de miniatura (US1, T01/T08/T09/T10)

1. Abrir o exemplar `HW-000123` → **Etiqueta**.
2. Conferir a prévia: QR, `HW-000123`, nome e fabricante; nada de preço, nota ou localização.
3. Exportar o PDF, abrir no visualizador e ler o QR com o app (**Ler etiqueta**).
4. Esperado: abre o detalhe de `HW-000123`; o código digitado `HW-000123` também abre.

## 3. Etiqueta de localização (US2, T03–T05, T12)

1. Localizações → `Caixa 03` → **Etiquetar esta localização**.
2. A prévia mostra QR, `L-XXXX-XXXX`, nome, tipo e caminho.
3. Ler a etiqueta: abre o conteúdo da caixa com os 3 exemplares.
4. Renomear a estante e mover a caixa de pai. Ler de novo: o caminho mostrado é o **atual** e a etiqueta continua válida (FR-4005, RN-10).

## 4. Lote e paginação (US3, T15/T17/T18/T20)

1. Conteúdo de `Caixa 03` → **Etiquetar itens** (3 chegam selecionados); acrescentar mais 27 do Catálogo.
2. Prévia: contagem de 30 etiquetas, páginas calculadas pelo modelo escolhido.
3. Modelo "Miniatura 50 × 30 mm" (24 por página): esperado 2 páginas, nenhuma etiqueta cortada.
4. Ajustar margens para valor impossível: a prévia é bloqueada com explicação (FR-4023).
5. Gerar o PDF e medir uma etiqueta impressa: 50 × 30 mm ± 0,5 mm.

## 5. Legibilidade e recusas (T19, RN-04)

1. Reduzir a etiqueta para 25 × 15 mm com QR visível: o app recusa e explica o mínimo de 20 mm.
2. Desligar o QR: o código passa a ocupar o espaço e continua legível.
3. Desligar QR e código: recusa (RN-03).

## 6. Leitura inválida (US5, T13/T14)

| Entrada | Esperado |
|---|---|
| QR de outro app | "Esta etiqueta não é do Diecast Collector." + campo para digitar |
| `DCC9:EX:<uuid>` | "…versão mais nova do aplicativo." |
| `DCC1:EX:<uuid inexistente>` | "Nenhum registro corresponde a esta etiqueta." |
| `HW-999999` | mesma mensagem, campo editável |
| `L-AAAA` (curto) | "Código não reconhecido. Confira os caracteres." |
| Registro arquivado | ficha com a situação, não tela vazia |

Sem permissão de câmera: a digitação continua disponível (FR-4044).

## 7. Tema, responsividade e acessibilidade (T24–T26)

- Tema claro e escuro: a prévia continua simulando papel claro e informa isso.
- 360 dp, tablet 840 dp+, retrato e paisagem: nenhum controle sob a barra do sistema; a prévia não distorce a proporção.
- Fonte do sistema a 200%: código e QR legíveis; TalkBack anuncia QR, código e contagem de páginas.

## 8. Não regressão (SC-4009, SC-4010)

- Catálogo, Localizações, Relatórios e backup: contagem e soma das tabelas iguais antes e depois de gerar etiquetas (a única escrita é `history_entry`).
- Leitura de código de barras de produto continua idêntica (`BarcodeScanScreen` intocada).
- Restauração de pacote de backup antigo continua aceita (nenhuma tabela nova).

## 9. Evidência

Registrar em `docs/validacao.md`: data, aparelho/emulador, medidas do APK, tempo de geração de 1.000 etiquetas, screenshots de claro/escuro e das classes de janela, e o resultado de cada T01–T26.
