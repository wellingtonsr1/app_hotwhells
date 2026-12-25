# Quickstart: Compartilhar a ficha do exemplar

## Pré-requisitos

- Android Studio com SDK do projeto; emulador ou aparelho com Google APIs.
- Banco local com pelo menos um exemplar com foto principal, outra foto secundária, condição, série, aquisição com valor e ao menos uma avaliação; um segundo exemplar sem fotos; um terceiro exemplar vendido ou arquivado.
- Um app de destino que abra PDF e PNG (Drive, Gmail, WhatsApp ou visualizador de arquivos) para conferir o arquivo recebido.
- Leitor de QR (o próprio app em Catálogo → Código de barras) para conferir o QR da ficha.

## Cenários de validação

1. **Ação no detalhe**: abrir um exemplar e tocar em «Compartilhar» na barra superior. A folha abre com o nome do exemplar, o bloco «Sempre incluído», os campos opcionais existentes e o formato PDF marcado. Contar os toques: no máximo 3 depois de confirmar (SC-001).
2. **Padrão seguro**: conferir que Localização, Notas, Data de aquisição, Valor de compra e Valor estimado começam desmarcados, e que o PDF está marcado. Fechar a folha e abrir de novo: as escolhas voltam ao padrão.
3. **Gerar PDF**: confirmar sem marcar opcionais. O seletor do Android abre com um PDF chamado `ficha-<codigo-sanitizado>.pdf`. Abrir o arquivo e conferir cabeçalho, identificação, fotos (todas, inteiras, com rótulo do ângulo quando houver), condição, QR e rodapé; nenhum valor financeiro, localização, nota ou data de aquisição aparece.
4. **Gerar imagem**: escolher Imagem e confirmar. O seletor abre com `ficha-<codigo-sanitizado>.png`. Conferir a foto principal, os dados, a condição e o QR; o visual é claro mesmo com o app no tema escuro.
5. **Opcionais**: marcar Valor de compra e Valor estimado; gerar PDF; conferir os dois valores e que o estimado aparece como «Estimativa» com data e fonte. Repetir com Localização, Notas e Data de aquisição: cada um aparece só quando marcado.
6. **QR**: ler o QR da ficha com o app. Ele abre o mesmo exemplar (identificador `DCC1:EX:<uuid>` das etiquetas), sem internet.
7. **Sem fotos**: abrir a ficha de um exemplar sem fotos. A folha mostra o aviso «Este exemplar não tem fotos…» e permite gerar; o PDF/imagem sai sem o bloco de fotos.
8. **Situação e falta de dados**: no exemplar vendido/arquivado, conferir a situação na ficha. No exemplar sem avaliação ou sem aquisição, conferir que esses opcionais não aparecem na folha.
9. **Cancelamento e falha**: abrir e fechar a folha sem gerar (nenhum arquivo fica disponível). Cancelar o seletor do Android e conferir que nada é compartilhado. Com a pasta de fotos indisponível (ou arquivo apagado), a ficha gera sem travar e a foto ausente é omitida.
10. **Acessibilidade e janelas**: conferir a folha em 360 dp, 700 dp e 1.000 dp, com fonte 200% e tema claro/escuro. Rótulos inteiros, caixas com estado lido pelo leitor de tela, alvos ≥ 48 dp, ações acessíveis em paisagem compacta.
11. **Somente leitura**: antes e depois de compartilhar, conferir que exemplares, fotos, valores, locais e negociações não mudaram.
12. **Desempenho e offline**: medir o tempo de geração do PDF e da imagem em um exemplar típico (meta ≤ 2 s, SC-003) e repetir com o aparelho em modo avião (FR-018), conferindo que a funcionalidade opera sem rede.

## Comandos

```bash
# 1. Domínio: opções, conteúdo, nome do arquivo (JUnit puro)
./gradlew :core:domain:testDebugUnitTest --tests "*Ficha*"

# 2. Dados: Room em memória e PDF em JVM
./gradlew :core:data:testDebugUnitTest --tests "*Ficha*"

# 3. ViewModel (Robolectric + Turbine)
./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.catalog.FichaShareViewModelTest"

# 4. Folha e fluxo Compose no emulador
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=br.com.diecastcollector.feature.catalog.FichaShareSheetTest,br.com.diecastcollector.feature.catalog.FichaShareWindowTest,br.com.diecastcollector.feature.catalog.FichaImageWriterTest

# 5. Compilação geral
./gradlew :app:compileDebugKotlin
```

## Critérios de aceite (ligação com a spec)

- Cenários 1–2 cobrem FR-001, FR-002, FR-003, FR-004 e SC-001.
- Cenários 3–6 cobrem FR-005, FR-006, FR-007, FR-016 e SC-002, SC-003, SC-006.
- Cenário 5 cobre FR-008 e SC-002.
- Cenário 7 cobre FR-011 e SC-007.
- Cenário 8 cobre FR-005 e FR-011.
- Cenário 9 cobre FR-012, FR-014 e SC-008.
- Cenário 10 cobre FR-013, FR-015 e SC-004.
- Cenário 11 cobre FR-010 e SC-005.
- Cenário 12 cobre SC-003 e FR-018.

## Evidência

Data: 24/12/2026.

| Comando | Resultado |
|---|---|
| `./gradlew :core:domain:test --tests "*Ficha*"` | passou (FichaModelsTest) |
| `./gradlew :core:data:testDebugUnitTest --tests "*Ficha*"` | passou (FichaDaoTest, FichaContentMapperTest, PdfFichaWriterTest) |
| `./gradlew :app:testDebugUnitTest --tests "br.com.diecastcollector.feature.catalog.FichaShareViewModelTest"` | passou (10 testes) |
| `./gradlew :app:connectedDebugAndroidTest` para FichaShareSheetTest, FichaShareWindowTest, FichaImageWriterTest | passou (16 testes, emulador `hotwheels_test`, Android 16) |
| `./gradlew :app:generateManualHelp` | passou (`manualgen: 39 tópicos, 67 figuras (0 ausentes)`) |
| `./gradlew :app:compileDebugKotlin` | passou |

### T035 — cenários manuais (24/12/2026, emulador `hotwheels_test`, Android 16)

Dados: backup `docs/colecao-backup-20261223-121140.zip` (291 exemplares, 1351 fotos)
carregado no app de debug; exemplar principal `HW-000281` (6 fotos, local, notas,
aquisição e avaliação). O backup não tem exemplar sem fotos; para o cenário 7 foram
removidas só as linhas de foto de `HW-000019` na cópia do emulador.

| Cenário | Resultado |
|---|---|
| 1. Ação no detalhe | passou: «Compartilhar» abre a folha com cabeçalho, «Sempre incluído», opcionais e PDF; 2 toques até o seletor |
| 2. Padrão seguro | passou: 5 caixas desmarcadas, PDF marcado; fechar e reabrir restaura o padrão |
| 3. Gerar PDF | passou: seletor com `ficha-HW-000281.pdf`; 6 páginas, 6 fotos JPEG, condição, rodapé, `%PDF-1.4`/`%%EOF`; sem localização, notas, data, 100,00 ou estimativa |
| 4. Gerar imagem | passou: `ficha-HW-000281.png` 1080×1644, fundo branco, foto principal, QR |
| 5. Opcionais | passou: só «Valor de compra: R$ 100,00» e «Valor estimado: Estimativa: R$ 180,00 · 20/12/2026 · Colecionador» entraram no PDF |
| 6. QR | passou: QR da imagem decodificado = `DCC1:EX:5ad93997-6d1e-4429-9824-925489a7c339` (mesmo exemplar) |
| 7. Sem fotos | passou: aviso «Este exemplar não tem fotos…», PNG 1080×1080 gerado sem bloco de fotos |
| 8. Situação e falta de dados | parcial: `HW-000019` mostrou só os opcionais com dado (sem Notas/Estimativa). O backup tem 2 arquivados fora da lista ativa e nenhum vendido/trocado; a linha «Situação» é coberta por `PdfFichaWriterTest` |
| 9. Cancelamento e falha | passou: «Cancelar» fecha a folha e esvazia `cache/fichas`; Voltar do sistema fecha a folha e mantém o detalhe; com uma foto apagada o PDF saiu com 5 imagens sem travar; seletor cancelado não compartilha |
| 10. Acessibilidade e janelas | passou nos testes instrumentados; no emulador, tema escuro + fonte 200% manteve rótulos inteiros e ações fixas visíveis |
| 11. Somente leitura | passou: contagens de exemplares, fotos, aquisições, avaliações, locais e negociações iguais antes/depois (a única diferença de foto foi a edição intencional do cenário 7) |
| 12. Desempenho e offline | ver T036 |

### T036 — desempenho e offline

- Geração do PDF (`HW-000281`, 6 fotos): ~0,37 s do toque até o arquivo gravado.
- Geração da imagem (`HW-000281`): ~0,44 s.
- Modo avião ligado: PDF gerado em ~0,39 s; abertura do seletor e ficha funcionaram sem rede.
- Meta SC-003 (≤ 2 s): atendida no emulador.

