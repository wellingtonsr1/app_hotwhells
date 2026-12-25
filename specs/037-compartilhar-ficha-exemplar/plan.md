# Implementation Plan: Compartilhar a ficha do exemplar

**Branch**: `037-compartilhar-ficha-exemplar` | **Date**: 2026-12-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/037-compartilhar-ficha-exemplar/spec.md`

## Summary

Adicionar a ação **Compartilhar** no detalhe do exemplar. A ação abre uma folha de confirmação (bottom sheet) com o que entra na ficha, o formato (PDF ou imagem) e os campos opcionais. Dados financeiros (valor de compra e valor estimado), localização, notas e data de aquisição começam desligados em toda abertura. Ao confirmar, o app monta a ficha em PDF (todas as fotos, paginada) ou em imagem PNG (página única com a foto principal), com o QR de identificação da etiqueta (`DCC1:EX:<uuid>`), grava o arquivo temporário no cache e abre o seletor do Android. A operação é somente leitura, offline, sem permissão nova, sem dependência nova e sem migração de banco.

## Technical Context

**Language/Version**: Kotlin, Jetpack Compose

**Primary Dependencies**: Jetpack Compose Material 3, Hilt, Room, Coroutines/Flow, Navigation Compose, AndroidX Core (`FileProvider`), ZXing core (já usado no QR das etiquetas), Android `Bitmap`/`Canvas` (já usado no armazenamento de imagens)

**Storage**: Room (SQLite) local, somente leitura para esta feature; fotos JPEG em `filesDir/images/...`; arquivo gerado em `cacheDir/fichas/`

**Testing**: JUnit + Robolectric (regras, ViewModel, PDF em JVM), Room em memória (consulta da ficha), Compose UI Test instrumentado (folha, acessibilidade, classes de janela); imagem PNG verificada em teste instrumentado/Robolectric

**Target Platform**: Android (smartphones, tablets, dobráveis)

**Project Type**: mobile-app

**Performance Goals**: ficha de exemplar típico (1–4 fotos) gerada em até 2 s; confirmação abre em menos de 300 ms (dados já em memória após a leitura)

**Constraints**: offline-first; somente leitura; sem permissão nova; sem dependência nova; dados desligados nunca aparecem no corpo, nome ou metadados; arquivo temporário descartado; tema do app na confirmação e visual fixo de documento na ficha; fonte do sistema até 200%; classes de janela compacta/média/expandida

**Scale/Scope**: exemplar com até 50 fotos (PDF paginado); uma ação nova no detalhe, uma folha, um repositório de leitura, dois escritores (PDF e imagem), um ViewModel

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Art. I (integridade dos dados)**: nenhuma escrita, nenhuma migração, nenhum dado novo persistido. A ficha só lê dados existentes. Passa.
- **Art. II (modularidade)**: leitura via repositório de leitura; montagem do conteúdo, regras de campos opcionais e nomes de arquivo em helpers puros no domínio, testáveis sem interface. Passa.
- **Art. III (segurança e privacidade)**: sem rede, sem permissão nova; financeiros e dados pessoais desligados por padrão; o escritor só recebe o conteúdo confirmado; arquivo em cache do app via `FileProvider`. Passa.
- **Art. IV (idioma, usabilidade, acessibilidade)**: pt-BR; alvos ≥ 48 dp; leitor de tela; fonte do sistema; confirmação antes de gerar; valor estimado identificado como estimativa com data e fonte (IV.8). Passa.
- **Art. V (testes)**: testes de domínio, de consulta Room em memória, de PDF em JVM, de imagem, de ViewModel e de fluxo Compose; nenhum teste existente alterado sem necessidade. Passa.
- **Art. VI (offline, independência)**: reaproveita ZXing, FileProvider e os escritores de PDF do projeto; sem serviço externo e sem biblioteca nova. Passa.
- **Art. VII (responsividade)**: folha em compacta/média/expandida, retrato e paisagem, fonte 200% sem corte nem sobreposição; ficha em documento de layout fixo. Passa.

Gates: aprovados. Reavaliados depois da Phase 1: sem violações.

## Project Structure

### Documentation (this feature)

```text
specs/037-compartilhar-ficha-exemplar/
├── plan.md              # Este arquivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   ├── ui-contract.md       # Phase 1 — entrada, folha, acessibilidade, strings, tags
│   └── ficha-format.md      # Phase 1 — conteúdo, PDF, imagem, QR, arquivo
├── checklists/
│   └── requirements.md
├── spec.md
└── tasks.md             # Phase 2 (/speckit-tasks — não criado aqui)
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt                      # passa onShare ao detalhe (sem rota nova)
├── feature/catalog/
│   ├── ExemplarDetailScreen.kt                   # ação «Compartilhar» e hospedagem da folha
│   ├── FichaShareSheet.kt                        # confirmação: campos, formato, gerar/cancelar
│   ├── FichaShareViewModel.kt                    # estado da folha, geração, evento de compartilhar
│   ├── FichaShareLauncher.kt                     # Intent ACTION_SEND + chooser + FileProvider
│   └── FichaTags.kt                              # marcas de teste
└── feature/share/ ou catalog/                    # (definido na implementação; sem rota nova)

app/src/main/res/values/strings.xml               # strings pt-BR da ficha
app/src/main/res/xml/file_paths.xml               # cache-path "." já cobre cacheDir/fichas

core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/FichaModels.kt                          # ExemplarFicha, FichaFormat, FichaField, FichaOptions, FichaContent, FichaFile
└── repository/FichaRepository.kt                 # contrato de leitura (suspend load)

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── repository/FichaRepositoryImpl.kt             # lê exemplar, variante/modelo/fabricante/série, condição, situação, fotos, local, aquisição, última avaliação
├── db/dao/FichaDao.kt                            # consultas de leitura (sem migração)
├── ficha/PdfFichaWriter.kt                       # PDF 1.4 puro (texto/QR vetoriais + fotos JPEG DCTDecode)
├── ficha/FichaImageWriter.kt                     # PNG com Bitmap/Canvas (página única, foto principal)
└── ficha/FichaContentMapper.kt                   # monta FichaContent a partir de ExemplarFicha + FichaOptions

core/data/src/test/kotlin/br/com/diecastcollector/data/   # Room em memória e escritores
app/src/test/java/br/com/diecastcollector/feature/catalog/ # ViewModel e regras
app/src/androidTest/java/br/com/diecastcollector/feature/catalog/ # folha, acessibilidade, janela
docs/manual/MANUAL_USUARIO_COMPLETO.md            # capítulo do detalhe do exemplar (tela exemplar/{exemplarId})
```

**Structure Decision**: Seguir a estrutura existente por feature no `:app`, domínio em `:core:domain` e dados em `:core:data`. Sem rota nova (a folha vive no detalhe do exemplar), sem módulo novo e sem tabela nova.

## Complexity Tracking

Nenhuma violação identificada.
