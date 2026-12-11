# Auditoria da documentação — 2026-12-10

**Versão auditada**: 0.1.0 (versionCode 1) · commit `3be3215`
**Escopo**: manual do usuário (36 capítulos), índice de funcionalidades, matriz de cobertura,
pacote de ajuda gerado, limitações declaradas, `docs/operacao.md`, `docs/matriz-sc-testes.md`,
`docs/validacao.md`, `docs/avaliacao-app.md` e `docs/auditoria-geral-2026-12-04.md`.
**Fora de escopo**: Constituição (somente leitura), ADRs (conferidos, não reescritos), código
de produção, banco, navegação, permissões e dependências.
**Cobertura**: 30 de 30 destinos verificados por rota, capítulo, tópico, figura e conferência
visual com captura no emulador `hw_test`; 6 telas exercitadas também por 66 testes
instrumentados.
**Limitações**: conferência feita na classe compacta (411×914 dp) e sem TalkBack; a
revalidação de fonte 200% foi remedida em 10/12/2026 (§0 do `validacao.md`); ver §10.

Spec de origem: [specs/020-sincronizar-documentacao/spec.md](../specs/020-sincronizar-documentacao/spec.md)
· contexto técnico: [plan.md](../specs/020-sincronizar-documentacao/plan.md).

---

## 1. Resumo

| Classificação | Achados | Corrigidos | Históricos | Pendentes |
|---|---|---|---|---|
| desatualizado | 5 | 5 | 0 | 0 |
| contraditório | 6 | 4 | 2 | 0 |
| ausente | 1 | 1 | 0 | 0 |
| obsoleto | 1 | 1 | 0 | 0 |
| correto (confirmado) | 2 | — | — | — |
| **Total** | **15** | **11** | **2** | **0** |

Estado final: 11 corrigidos (AD-001 a AD-005 e AD-008 a AD-015), 2
históricos (AD-006 e AD-007, encerrados com a aprovação da FR-021 e com a remediação de 10/12),
nenhuma pendência aberta (§9) e 2 confirmações (AD-010 e AD-011).

Números do resumo conferem com a tabela da §4.

Além dos 15 achados, a auditoria das 19 specs (§5, T013 e T031) achou 12 descrições de
estado desatualizadas e nenhum requisito do escopo sem implementação.

---

## 2. Método e evidências

| Etapa | Comando / instrumento | Resultado observado |
|---|---|---|
| Destinos reais | `./gradlew :app:manualRoutes` | 30 destinos em `app/build/generated/manual/routes.txt` |
| Fonte do manual | `./gradlew :tools:manualgen:test` | `BUILD SUCCESSFUL` (parser, marcação `help`, rotas e figuras) |
| Pacote de ajuda | `./gradlew :app:generateManualHelp` | `manualgen: 35 tópicos, 67 figuras (0 ausentes), 1612 termos, 8605 KB` |
| Sincronia do pacote | `./gradlew :app:verifyManualHelp` | `Pacote de ajuda confere com a fonte (37b017b5…b8e884e) e o commit b829257.` |
| Cruzamento manual ↔ rotas ↔ matriz ↔ índice | script de leitura (`re`) sobre os três documentos | ver achados AD-001 a AD-012 |
| Figuras | `<img src>` vs `docs/manual/capturas/` | 83 referências, 68 arquivos, 0 ausentes, 0 sem `alt`, 0 arquivos não usados |
| APKs | `./gradlew :app:assembleDebug :app:assembleRelease` (auditoria e recompilação após AD-015) | `BUILD SUCCESSFUL`; na recompilação final `app-debug.apk` 54.654.244 B e `app-release.apk` 21.080.623 B, ambos com o texto novo do capítulo 8 em `assets/manual/topics/` |
| PDF do manual | script do `specs/002-manual-usuario/quickstart.md` §4 com WeasyPrint 70.0 | `PDF gerado: … 8198749 B`; 136 páginas (`pdfinfo`/`PyPDF2`) |
| Conferência visual das 30 telas | `ResponsiveCapturesTest` (vazia e semeada) por `am instrument` + `adb pull` | `OK (1 test)` em cada caminhada; 37 PNGs na 1ª rodada e 16 + 21 na recaptura; 30 destinos conferidos (§3.1) |
| Remedição de 10/12 (fonte 200%) | `:app:testDebugUnitTest`, `:core:*:test`, `:app:lintDebug`, builds, `am instrument` com `font_scale 2.0` | 699 testes JVM com 6 falhas de ambiente; lint 0 erros e 30 avisos; 68 testes de responsividade/acessibilidade com 9 falhas; 21 capturas com 4 cortes (§0 do `validacao.md`) |
| Ajuda e telas alteradas | `./gradlew :app:connectedDebugAndroidTest` com 10 classes (comando completo em §2.1) | `Finished 66 tests on hw_test(AVD) - 16`, `0 skipped`, `0 failed`, `BUILD SUCCESSFUL in 7m 23s` |
| Reprodução dos capítulos (T024) | `:app:assembleDebug` de HEAD, instalação em `hw_test_26` e passos dos capítulos 16, 17, 18, 19, 28 e da amostra 5, 13–15, 26–27 pela UI | 11 capítulos conferidos sem divergência (§3.4); APK anterior de 09/12 trocado pelo de HEAD |

### 2.1 Testes instrumentados executados

```bash
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=\
br.com.diecastcollector.help.HelpContextualTest,\
br.com.diecastcollector.help.HelpSearchTest,\
br.com.diecastcollector.help.HelpQuickHelpTest,\
br.com.diecastcollector.feature.settings.SettingsScreenTest,\
br.com.diecastcollector.feature.locations.LocationsTest,\
br.com.diecastcollector.feature.organization.CollectionDetailTest,\
br.com.diecastcollector.feature.organization.OrganizationResponsiveTest,\
br.com.diecastcollector.feature.catalog.ModelDetailScreenTest,\
br.com.diecastcollector.feature.catalog.CatalogSearchScreenTest,\
br.com.diecastcollector.feature.wishlist.WishlistScreenTest
```

Conferência por classe no XML de resultado (`app/build/outputs/androidTest-results/connected/`):

| Classe | Testes | Falhas |
|---|---|---|
| `CatalogSearchScreenTest` | 22 | 0 |
| `CollectionDetailTest` | 8 | 0 |
| `ModelDetailScreenTest` | 8 | 0 |
| `LocationsTest` | 6 | 0 |
| `OrganizationResponsiveTest` | 5 | 0 |
| `WishlistScreenTest` | 5 | 0 |
| `HelpQuickHelpTest` | 4 | 0 |
| `HelpSearchTest` | 3 | 0 |
| `SettingsScreenTest` | 3 | 0 |
| `HelpContextualTest` | 2 | 0 |
| **Total** | **66** | **0** |

Ambiente: emulador `hw_test`, Android 16 (API 36), iniciado com
`emulator -avd hw_test -no-window -no-audio -no-snapshot-save -gpu swiftshader_indirect`.
0 testes ignorados; nenhum teste foi afrouxado ou removido.

Toda evidência é saída real de comando ou contagem de arquivo. Seis telas foram exercitadas
por teste instrumentado; as outras 24 aparecem como «verificada por documento e rota», nunca
como «verificada no aparelho».

---

## 3. Inventário de telas

`cobre` indica capítulo transversal, que não é um destino; `assunto` indica capítulo de
conteúdo. Todos os 30 destinos de `routes.txt` têm capítulo com `tela:` igual à rota.

| Cap. | Título | Rota (`tela`/`cobre`/`assunto`) | Tópico de ajuda | Figuras |
|---|---|---|---|---|
| 1 | Navegação principal | `cobre` (todas as telas de primeiro nível) | `01-navegacao-principal` | 2 |
| 2 | Antes de começar | `assunto` (introdução) | `02-antes-de-comecar` | 3 |
| 3 | Primeiros passos | `assunto` (procedimento) | `03-primeiros-passos` | 9 |
| 4 | Estrutura do domínio | `assunto` (domínio) | `04-estrutura-do-dominio` | 0 |
| 5 | Painel | `dashboard` | `05-painel` | 2 |
| 6 | Catálogo | `catalog` | `06-catalogo` | 4 |
| 7 | Busca | histórico (`catalog/search`, aposentada na spec 011) | excluído do pacote | 1 |
| 8 | Cadastro inicial | `catalog/create` | `08-cadastro-inicial` | 2 |
| 9 | Formulário de variante e primeiro exemplar | `catalog/variant/{modelId}` | `09-formulario-de-variante-e-primeiro-exemplar` | 4 |
| 10 | Incompletos | `catalog/incomplete` | `10-incompletos` | 2 |
| 11 | Edição de modelo | `catalog/model/{modelId}` | `11-edicao-de-modelo` | 1 |
| 36 | Tela do modelo | `catalog/model/{modelId}/detail` | `36-tela-do-modelo` | 0 |
| 12 | Edição de variante | `catalog/variant/{variantId}/edit` | `12-edicao-de-variante` | 1 |
| 13 | Adicionar exemplar | `exemplar/add/{variantId}` | `13-adicionar-exemplar` | 1 |
| 14 | Lista de exemplares | `catalog/variant/{variantId}/exemplars` | `14-lista-de-exemplares` | 3 |
| 15 | Detalhe do exemplar | `exemplar/{exemplarId}` | `15-detalhe-do-exemplar` | 6 |
| 16 | Coleções | `catalog/collections` | `16-colecoes` | 2 |
| 17 | Detalhe de coleção | `collections/{collectionId}` | `17-detalhe-de-colecao` | 3 |
| 18 | Formulário de coleção | `collections/form` | `18-formulario-de-colecao` | 1 |
| 19 | Séries | `catalog/series` | `19-series` | 1 |
| 20 | Leitura de código de barras | `catalog/barcode` | `20-leitura-de-codigo-de-barras` | 1 |
| 21 | Duplicados | `duplicates` | `21-duplicados` | 3 |
| 22 | Negociação | `duplicates/{exemplarId}/negotiation` | `22-negociacao` | 3 |
| 23 | Lista de desejos | `wishlist` | `23-lista-de-desejos` | 2 |
| 24 | Formulário de desejo | `wishlist/form` | `24-formulario-de-desejo` | 1 |
| 25 | Financeiro | `finance` | `25-financeiro` | 1 |
| 26 | Localizações | `locations` | `26-localizacoes` | 3 |
| 27 | Conteúdo da localização | `locations/{locationId}` | `27-conteudo-da-localizacao` | 1 |
| 28 | Ajustes | `settings` | `28-ajustes` | 2 |
| 29 | Backup e restauração | `settings/backup` | `29-backup-e-restauracao` | 6 |
| 30 | Relatórios | `settings/reports` | `30-relatorios` | 5 |
| 31 | Importação | `settings/import` | `31-importacao` | 3 |
| 32 | Dados da coleção | `settings/data` | `32-dados-da-colecao` | 1 |
| 33 | Sobre | `settings/about` | `33-sobre` | 1 |
| 34 | Privacidade | `settings/privacy` | `34-privacidade` | 1 |
| 35 | Exemplo completo: Nissan Skyline GT-R R34 | `assunto` (procedimento) | `35-exemplo-completo-nissan-skyline-gt-r-r34` | 6 |

Não há tela alcançável sem capítulo: as 30 rotas aparecem com `tela:` e as 35 entradas do
pacote resolvem para uma tela por `HelpResolver` (rota antes de `cobre`). O capítulo 7 é
declarado histórico em `excluded.historicalChapters`, e a rota `catalog/search` não existe
mais.

### 3.1 Conferência visual das 30 telas (2026-12-10)

Emulador `hw_test` (Android 16, API 36), build de debug, pacote
`br.com.diecastcollector.debug`. A caminhada é a do `ResponsiveCapturesTest` no app real:
um percurso **vazio** (abas e atalhos por toque) e um **semeado** (fabricante, modelo,
variantes, exemplares, fotos, coleção, local e desejo gravados no banco; navegação por rota).

```bash
# 1. emulador e APKs
"$ANDROID_HOME/emulator/emulator" -avd hw_test -no-window -no-audio \
  -no-snapshot-save -gpu swiftshader_indirect &
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk

# 2. caminhada vazia e semeada (1 teste cada), runner do projeto
adb shell am instrument -w -r \
  -e class 'br.com.diecastcollector.ResponsiveCapturesTest#capturasCompacta' \
  br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner
# OK (1 test)
adb shell am instrument -w -r \
  -e class 'br.com.diecastcollector.ResponsiveCapturesTest#capturasSemeadasCompacta' \
  br.com.diecastcollector.debug.test/br.com.diecastcollector.DiecastTestRunner
# OK (1 test)

# 3. capturas para o projeto
adb pull /sdcard/Download/responsive build/responsive/conferencia-30/
# 37 arquivos PNG
```

As 37 capturas foram agrupadas em folhas de 6 e conferidas uma a uma. Extra: a caminhada
também grava a pesquisa inline (`c-pesquisa`) e o autocomplete (`c-autocomplete`). Não há
arquivo ausente para nenhum dos 30 destinos; a captura `c-modelo-detalhe` (cap. 36, rota
`catalog/model/{modelId}/detail`) não existia e foi acrescentada ao teste nesta rodada.

| # | Destino | Captura | O que a imagem mostra | Conferido |
|---|---|---|---|---|
| 1 | `dashboard` | `c-painel` | título Painel, aviso «Backup completo pendente», «Coleção vazia», 5 abas | sim |
| 2 | `catalog` | `c-catalogo` | título Coleção, atalhos Coleções/Duplicados/Código de barras, «Nenhuma miniatura ainda» | sim |
| 3 | `catalog/barcode` | `c-codigo-barras` | campo Código, «Ler código digitado», «Usar câmera» | sim |
| 4 | `catalog/collections` | `c-colecoes` | título Coleções, atalho Séries, estado vazio, «+ Coleção» | sim |
| 5 | `catalog/create` | `c-criacao`, `c-autocomplete` | «Nova miniatura», Fabricante/Modelo/Escala, sugestão «Fabricantes já cadastrados» | sim |
| 6 | `catalog/incomplete` | `c-incompletos` | «Cadastros incompletos», 3 cartões com motivo e «Editar modelo/variante» | sim |
| 7 | `catalog/model/{modelId}` | `c-modelo` | «Modelo e veículo real», campos e «Salvar» (edição de modelo, cap. 11) | sim |
| 8 | `catalog/model/{modelId}/detail` | `c-modelo-detalhe` | Twin Mill, 2 variantes, 4 exemplares, «Editar modelo», «+ Exemplar» (tela do modelo, cap. 36) | sim |
| 9 | `catalog/series` | `c-series` | título Séries, filtro Fabricante, «Buscar série…», estado vazio | sim |
| 10 | `catalog/variant/{modelId}` | `c-variante` | «Cadastrar variante», campos, condição, Fotografias | sim |
| 11 | `catalog/variant/{variantId}/edit` | `c-variante-edicao` | «Editar variante», campos, «Salvar alterações», «Ações da variante» | sim (O-01 é artefato da captura, §3.2) |
| 12 | `catalog/variant/{variantId}/exemplars` | `c-exemplares` | 3 exemplares, «Disponibilidade» e «Negociar» | sim |
| 13 | `collections/form` | `c-colecao-form` | «Nova coleção», nome/descrição, «Salvar coleção» | sim |
| 14 | `collections/{collectionId}` | `c-colecao` | Mainline 2024, «2 de 2 unidades», «Faltando (0)», item, «+ Item» | sim |
| 15 | `duplicates` | `c-duplicados` | título Duplicados, «Nenhum duplicado» | sim (fixture sem duplicata) |
| 16 | `duplicates/{exemplarId}/negotiation` | `c-negociacao` | «Negociação», Venda/Troca, campos, «Histórico» | sim |
| 17 | `exemplar/add/{variantId}` | `c-exemplar-form` | «Novo exemplar», condição, valores, data, fotos | sim, com O-02 |
| 18 | `exemplar/{exemplarId}` | `c-ficha`, `c-fotos` | HW-0001, condição, embalagem, observações, grade de fotos | sim |
| 19 | `finance` | `c-financeiro` | Financeiro, 4 cartões, vendas e trocas, gastos, filtro de datas | sim |
| 20 | `locations` | `c-locais` | título Localizações, «Nenhuma localização ainda», «+ Local» | sim |
| 21 | `locations/{locationId}` | `c-local-conteudo` | «Estante A», «1 exemplar · Inclui as sublocalizações», cartão do exemplar | sim |
| 22 | `settings` | `c-ajustes` | Ajustes, Aparência com Sistema/Claro/Escuro, Dados e backup | sim |
| 23 | `settings/about` | `c-sobre` | «Sobre», versão 0.1.0-debug (build 1), compilação 10/12/2026 | sim |
| 24 | `settings/backup` | `c-backup` | «Backup e restauração», criar e restaurar | sim |
| 25 | `settings/data` | `c-dados` | «Dados da coleção», exportar e excluir | sim |
| 26 | `settings/import` | `c-importar` | «Importar», «Escolher arquivo CSV» | sim |
| 27 | `settings/privacy` | `c-privacidade` | «Privacidade», quatro parágrafos | sim |
| 28 | `settings/reports` | `c-relatorios` | «Relatórios», formatos PDF/CSV/XLSX, «Gerar relatório» | sim |
| 29 | `wishlist` | `c-desejos` | «Lista de desejos», estado vazio, «Novo desejo» | sim |
| 30 | `wishlist/form` | `c-desejo-form` | «Novo desejo», campos, prioridade, foto | sim |

Resultado: 30 de 30 telas abertas e conferidas por imagem; nenhuma imagem em branco ou com
erro de renderização; nenhum texto de título divergente do capítulo correspondente. As
capturas ficam em `build/responsive/conferencia-30/` (diretório de build, fora do git).

**Limite da caminhada**: o percurso mostra o título, os elementos e o estado vazio de cada
tela, não cada passo dos capítulos do manual; a reprodução dos capítulos foi feita à parte
(§3.4). Também não foram exercitados carregando/erro em todas as telas nem TalkBack.

### 3.2 Observações de interface

| ID | Tela | O que a captura mostra | Estado |
|---|---|---|---|
| O-01 | Edição de variante (`c-variante-edicao`) | os rótulos «Ano», «Tipo de rodas», «Série / Coleção» e «Código do fabricante» ficam sobrepostos aos valores «2024», «5SP», «Mainline» e «HW-2024» | **não é defeito** — artefato da captura; ver abaixo |
| O-02 | Adicionar exemplar (`c-exemplar-form`) | texto «Esta variante já tem 3 exemplar(es).» usava a forma fixa `exemplar(es)` (`strings.xml`, `add_exemplar_duplicate_variant`) | **corrigido em 10/12** — virou `plurals`, com «1 exemplar» e «N exemplares» |

**O-01 — concluído em 2026-12-10: artefato da captura.** `captureToImage` desenha a
composição sem avançar o relógio de animação. Quando o valor do campo chega depois do
primeiro quadro (o caso da edição de variante, que carrega o registro do banco), o rótulo
fica no quadro inicial, parado sobre o valor. Na tela real o rótulo sobe.

```bash
# app real, banco com Mattel/Twin Mill/2024 e navegação por toque
adb shell am start -n br.com.diecastcollector.debug/br.com.diecastcollector.MainActivity
adb shell input tap 320 2160     # aba Catálogo
adb shell input tap 210 350      # Incompletos (1)
adb shell input tap 237 543      # Editar variante
adb exec-out screencap -p > docs/validacao-variante-edicao-rotulos.png
# «Ano», «Tipo de rodas», «Série / Coleção» e «Código do fabricante»
# aparecem no alto da caixa, com os valores abaixo, sem sobreposição.
```

Repetido com valor digitado em «Cor principal» (`Vermelho`): o rótulo sobe e o valor fica
na linha de baixo. Nenhuma correção de código de produção foi necessária. A conclusão está
anotada em `ResponsiveCapturesTest.capturar`, para que a próxima pessoa não leia a captura
como defeito.

![Tela Editar variante no app real, com «Ano», «Tipo de rodas», «Série / Coleção» e «Código do fabricante» no alto da caixa e os valores abaixo, sem sobreposição](./validacao-variante-edicao-rotulos.png)

*Tela «Editar variante» no app real (`hw_test`, 10/12/2026 12:59; exemplar `v1`: `2024`,
`5SP`, `Metal`, `Tampo branco`, `Mainline` e `HW-2024`), aberta por toque a partir de
Catálogo → Incompletos → Editar variante. É a referência correta da tela.*

**Correção do percurso (2026-12-10)**: `ResponsiveCapturesTest.capturar` passou a avançar o
relógio de animação (1 s) e a esperar o ocioso antes de desenhar; a edição de variante espera
o valor «2024» aparecer antes da captura. Os dois percursos compactos foram refeitos:
`OK (1 test)` na caminhada vazia e na semeada, 16 e 21 PNGs. A captura `c-variante-edicao`
agora mostra o mesmo quadro desta imagem — rótulos no alto e valores abaixo, sem
sobreposição — e não contradiz mais o relatório.

O-02 é de interface, não de documentação, mas coube numa correção pequena: a string virou
`plurals` e o aviso agora escreve «1 exemplar» ou «3 exemplares» (P-03, fechada na §9).

---

### 3.3 Mapa tela → capítulo → tópico de ajuda → evidência

Cada linha liga o destino à rota, ao capítulo e ao tópico de ajuda (já conferidos na §3.1) e
à evidência de comportamento. «Sem teste dedicado» indica tela coberta só por captura e pela
resolução de ajuda (`HelpContextualTest`), não por teste de fluxo próprio.

| Cap. | Rota | Tópico de ajuda | Evidência |
|---|---|---|---|
| 5 | `dashboard` | `05-painel` | `c-painel`; `DashboardScreenTest` |
| 6 | `catalog` | `06-catalogo` | `c-catalogo`, `c-catalogo-com-dados`; `CatalogScreenTest`, `CatalogFlowTest` |
| 8 | `catalog/create` | `08-cadastro-inicial` | `c-criacao`, `c-autocomplete`; `CreateCatalogEntryScreenTest` |
| 9 | `catalog/variant/{modelId}` | `09-formulario-de-variante-e-primeiro-exemplar` | `c-variante`; `CadastroToquesTest` |
| 10 | `catalog/incomplete` | `10-incompletos` | `c-incompletos`; `IncompleteEntriesTest` |
| 11 | `catalog/model/{modelId}` | `11-edicao-de-modelo` | `c-modelo`; `ModelFormScreenTest` |
| 12 | `catalog/variant/{variantId}/edit` | `12-edicao-de-variante` | `c-variante-edicao`; `VariantEditScreenTest` |
| 13 | `exemplar/add/{variantId}` | `13-adicionar-exemplar` | `c-exemplar-form`; `AddExemplarScreenTest` |
| 14 | `catalog/variant/{variantId}/exemplars` | `14-lista-de-exemplares` | `c-exemplares`; sem teste dedicado |
| 15 | `exemplar/{exemplarId}` | `15-detalhe-do-exemplar` | `c-ficha`, `c-fotos`; `ExemplarDetailScreenTest` |
| 16 | `catalog/collections` | `16-colecoes` | `c-colecoes`, `c-colecoes-com-dados`; `OrganizationResponsiveTest` |
| 17 | `collections/{collectionId}` | `17-detalhe-de-colecao` | `c-colecao`; `CollectionDetailTest` |
| 18 | `collections/form` | `18-formulario-de-colecao` | `c-colecao-form`; sem teste dedicado |
| 19 | `catalog/series` | `19-series` | `c-series`; sem teste dedicado |
| 20 | `catalog/barcode` | `20-leitura-de-codigo-de-barras` | `c-codigo-barras`; `BarcodeScanScreenTest`, `BarcodeManualFlowTest` |
| 21 | `duplicates` | `21-duplicados` | `c-duplicados`; `DuplicatesFlowTest` |
| 22 | `duplicates/{exemplarId}/negotiation` | `22-negociacao` | `c-negociacao`; `ExemplarNegotiationFlowTest` |
| 23 | `wishlist` | `23-lista-de-desejos` | `c-desejos`; `WishlistScreenTest` |
| 24 | `wishlist/form` | `24-formulario-de-desejo` | `c-desejo-form`; `WishlistScreenTest` |
| 25 | `finance` | `25-financeiro` | `c-financeiro`; `FinanceScreenTest` |
| 26 | `locations` | `26-localizacoes` | `c-locais`; `LocationsTest` |
| 27 | `locations/{locationId}` | `27-conteudo-da-localizacao` | `c-local-conteudo`; `LocationsTest` |
| 28 | `settings` | `28-ajustes` | `c-ajustes`; `SettingsScreenTest` |
| 29 | `settings/backup` | `29-backup-e-restauracao` | `c-backup`; `BackupScreenTest`, `BackupIntegrityTest` |
| 30 | `settings/reports` | `30-relatorios` | `c-relatorios`; sem teste dedicado |
| 31 | `settings/import` | `31-importacao` | `c-importar`; `ImportFlowTest` |
| 32 | `settings/data` | `32-dados-da-colecao` | `c-dados`; `DataControlScreenTest` |
| 33 | `settings/about` | `33-sobre` | `c-sobre`; sem teste dedicado |
| 34 | `settings/privacy` | `34-privacidade` | `c-privacidade`; sem teste dedicado |
| 36 | `catalog/model/{modelId}/detail` | `36-tela-do-modelo` | `c-modelo-detalhe`; `ModelDetailScreenTest` |

Seis telas não têm teste de fluxo próprio: lista de exemplares, formulário de coleção,
séries, relatórios, sobre e privacidade. Todas têm captura conferida (§3.1), capítulo e
tópico de ajuda com resolução verificada por `HelpContextualTest`.

### 3.4 Reprodução dos capítulos do manual (T024, 2026-12-10)

APK de debug recompilado de `b829257` com `:app:assembleDebug` (`manualgen: 35 tópicos,
67 figuras, 0 ausentes`) e instalado em `hw_test_26` (API 36, 1080×1920, fonte 100%), pacote
`br.com.diecastcollector.debug`. O APK anterior era de 09/12/2026 e ainda mostrava «1
exemplar(es)»; a recompilação de HEAD confirmou o plural corrigido. Dados (fabricante, modelo,
variante, exemplar, coleção, série e localização) criados pela própria interface. Capturas em
[`docs/capturas-t024/`](capturas-t024/).

| Cap. | Tela | Passos do capítulo | Observado | Evidência |
|---|---|---|---|---|
| 16 (alterado) | `catalog/collections` | Catálogo → Coleções | Título **Coleções**, **Séries** e **Voltar** no topo, «Nenhuma coleção ainda» e a dica de criar a primeira, **+ Coleção** no canto inferior direito | `t024-16-colecoes.png` |
| 18 | `collections/form` | **+ Coleção** → preencher | Título **Nova coleção**, campos **Nome da coleção** e **Descrição (opcional)**, **Coleção superior** / **Sem coleção superior**, **Salvar coleção** e **Cancelar**; «Skyline 2025» criada | `t024-18-formulario.png` |
| 17 | `collections/{id}` | abrir a coleção; **+ Item** → **Variante** → escolher | Nome, percentual, **Voltar**, **Editar**, **Arquivar**, «0 de 0 unidades», **Faltando (0)**, **Itens da coleção**; folha «Adicionar item» com **Buscar…**, **Variante**, **Modelo** e **Fechar**; ao adicionar, `100%`, «1 de 1 unidades» e «Item adicionado à coleção.» | `t024-17-detalhe-com-item.png` |
| 19 (alterado) | `catalog/series` | Coleções → **Séries**; filtrar, buscar, criar, menu ⋮ | **Voltar** à esquerda, título **Séries**, **?** à direita, chip «Fabricante: Hot Wheels», contagem «0 séries»/«1 série», **Limpar fabricante**, **Buscar série…**, **+ Série** e ⋮ com **Editar**/**Arquivar**; «Nenhuma série cadastrada para este fabricante.», «Nenhuma série encontrada.» na busca e «Série criada.»; **Editar** abre **Renomear série** | `t024-19-series.png`, `t024-19-busca-vazia.png` |
| 28 (alterado) | `settings` | aba **Ajustes**; trocar o tema | Cabeçalho de grupo **Aparência** e cartão **Esquema de cores** com **Sistema**, **Claro** e **Escuro**; **Escuro** aplicou a paleta na hora e marcou a opção; **Claro** restaurou | `t024-28-ajustes-escuro.png` |
| 5 (amostra) | `dashboard` | aba **Painel** | Contagens coerentes com o cadastro: 1 Exemplar, 1 Modelo, 1 Variante, 1 Fabricante, 0 Séries (a série criada não está em uso), 1 Coleção; aviso de backup pendente | `t024-05-painel.png` |
| 13 (amostra) | `catalog/variant/{id}/add` | Exemplares → **+ Exemplar** | «Esta variante já tem 1 exemplar.» (plural corrigido), **Condição**, **Localização**, preço/frete/desconto e **Data da compra** | `t024-13-exemplar-plural.png` |
| 14 (amostra) | `catalog/variant/{id}` | Catálogo → **Ver exemplares** | Título **Exemplares**, modelo e ano, **Ver modelo**/**Editar modelo**, cartão `HW-000001`, «Lacrado · Sem localização», **Disponibilidade**, **Negociar** e **+ Exemplar** | `t024-14-lista-exemplares.png` |
| 15 (amostra) | `exemplar` | tocar no cartão do exemplar | Título `HW-000001`, datas de cadastro/alteração, **Condição**, **Embalagem** (Lacrada/Aberta/Danificada/Sem embalagem/Não informada), **Observações**, **Salvar alterações** e **Fotografias** com os quatro ângulos | `t024-15-detalhe-exemplar.png` |
| 26 (amostra) | `locations` | Ajustes → **Localizações** | «Nenhuma localização ainda», **+ Local**; «Caixa 1» criada como **Prateleira**, com **Sublocal**, **Renomear**, **Excluir** e «0 exemplares» | `t024-26-localizacoes.png` |
| 27 (amostra) | `locations/{id}` | tocar em **Caixa 1** | Título **Caixa 1**, busca e «Nenhum exemplar nesta localização.»; a contagem «N exemplares · Inclui as sublocalizações» só aparece com inventário (o capítulo já registra a mensagem de vazio) | `t024-27-localizacao.png` |

Resultado: os passos, títulos, ações e mensagens dos capítulos alterados e da amostra
coincidem com o manual, com uma exceção: a validação do cadastro inicial mostra o prefixo
«Não foi possível salvar: …», que o capítulo 8 não registrava — corrigido em AD-015. A única
variação de estado é a do capítulo 27 (a contagem só aparece com inventário), já coberta pela
mensagem registrada no próprio capítulo. O aviso de variante repetida estava errado apenas no
APK anterior à correção de 10/12, não no código de HEAD.

### 3.5 Estados de carregando e erro por tela (T005, 2026-12-10)

Levantamento no código de cada destino e conferência no `hw_test_26`, com o APK de HEAD; onde o
estado depende de dados, a evidência de tela é a da §3.4. `—` significa que a tela não tem esse
estado; nesse caso a ausência é a conclusão registrada, não uma falha de verificação.

| # | Tela (rota) | Carregando | Erro | Evidência |
|---|---|---|---|---|
| 1 | Painel (`dashboard`) | spinner central (`DashboardScreen.kt:133-135`), capturado na abertura | `ErrorBody` com «Não foi possível ler a coleção» (`:137`, `:151-168`); não reproduzido (ver §10) | `t024-05-carregando.png` |
| 2 | Catálogo (`catalog`) | — (a flag existe, mas a tela decide por busca/vazio/lista, `CatalogScreen.kt:252-256`) | — (leitura Room; falha não modelada) | §3.1 |
| 3 | Cadastro inicial (`catalog/create`) | — | snackbar «Não foi possível salvar: Informe o fabricante.» (validação, `CreateCatalogEntryScreen.kt:49-55`, `strings.xml:8`) | `t024-08-validacao.png` |
| 4 | Formulário de variante (`catalog/variant/{modelId}`) | — (usa `saving`, `VariantFormViewModel.kt:84`) | snackbar de falha (`VariantFormScreen.kt:188-208`) | §3.1 |
| 5 | Incompletos (`catalog/incomplete`) | — (flag não renderizada) | snackbar de falha (`IncompleteEntriesScreen.kt:78-91`) | §3.1 |
| 6 | Edição de modelo (`catalog/model/{modelId}`) | spinner enquanto carrega (`ModelFormScreen.kt:119-121`) | erro inline por campo, de «Informe o nome do modelo.» a «Não foi possível salvar. Tente de novo.» (`:286-291`, `:310-316`) | §3.1 |
| 7 | Tela do modelo (`catalog/model/{modelId}/detail`) | spinner (`ModelDetailScreen.kt:123`) | `notFound` com «Modelo não encontrado» (`:126`); falha de leitura não modelada | §3.1 |
| 8 | Edição de variante (`catalog/variant/{variantId}/edit`) | — (mesmo formulário da linha 4) | snackbar de falha | §3.1 |
| 9 | Adicionar exemplar (`exemplar/add/{variantId}`) | — | snackbar de falha e aviso de variante repetida (`AddExemplarScreen.kt:64-70`) | `t024-13-exemplar-plural.png` |
| 10 | Lista de exemplares (`catalog/variant/{variantId}/exemplars`) | — (flag não renderizada) | snackbar de falha (`ExemplarListScreen.kt:73-98`) | `t024-14-lista-exemplares.png` |
| 11 | Detalhe do exemplar (`exemplar/{exemplarId}`) | spinner (`ExemplarDetailScreen.kt:236`) | `notFound` «Exemplar não encontrado…» (`:239`) e snackbar de falha (`:112-120`) | `t024-15-detalhe-exemplar.png` |
| 12 | Coleções (`catalog/collections`) | texto «Carregando coleções…» (`CollectionsScreen.kt:125-127`) | — (leitura Room; falha não modelada) | `t024-16-colecoes.png` |
| 13 | Detalhe de coleção (`collections/{collectionId}`) | texto «Carregando coleções…» (`CollectionDetailScreen.kt:122-124`) | «Coleção não encontrada. Ela pode ter sido arquivada.» (`strings.xml:428`) e snackbar | `t024-17-detalhe-com-item.png` |
| 14 | Formulário de coleção (`collections/form`) | — | snackbar de validação/falha (`CollectionFormScreen.kt:80-93`) | `t024-18-formulario.png` |
| 15 | Séries (`catalog/series`) | texto «Carregando coleções…» (`SeriesScreen.kt:262-264`) | snackbar de falha (`:137-159`) e «Nenhuma série encontrada.» na busca | `t024-19-series.png`, `t024-19-busca-vazia.png` |
| 16 | Código de barras (`catalog/barcode`) | spinner da câmera/leitura (`BarcodeScanScreen.kt:258,284`) | «Não foi possível ler a imagem. Tente escolher o arquivo novamente.» (`:264`, `strings.xml:808`); recusa de câmera não reproduzida (§10) | §3.1 |
| 17 | Duplicados (`duplicates`) | texto «Carregando duplicados…» (`DuplicatesScreen.kt:132-134`) | snackbar de falha (`:88-94`) | §3.1 |
| 18 | Negociação (`duplicates/{exemplarId}/negotiation`) | texto «Carregando negociação…» (`NegotiationScreen.kt:114-116`) | snackbar de falha (`:65-78`) | §3.1 |
| 19 | Lista de desejos (`wishlist`) | texto «Carregando desejos…» (`WishlistScreen.kt:180-182`) | snackbar de falha (`WishlistViewModel.kt:46-91`) | §3.1 |
| 20 | Formulário de desejo (`wishlist/form`) | — | snackbar de falha (`WishlistFormScreen.kt:52-58`) | §3.1 |
| 21 | Financeiro (`finance`) | — (flag não renderizada) | — (leitura Room; falha não modelada) | §3.1 |
| 22 | Localizações (`locations`) | texto «Carregando localizações…» (`LocationsScreen.kt:189-191`) | snackbar `LocationsMessage.Failure` (`LocationsViewModel.kt:37-41`, `:98-118`) | `t024-26-localizacoes.png` |
| 23 | Conteúdo da localização (`locations/{locationId}`) | texto «Carregando inventário…» (`LocationContentsScreen.kt:136-138`) | — (leitura Room; falha não modelada) | `t024-27-localizacao.png` |
| 24 | Ajustes (`settings`) | — | mensagens de diagnóstico com cor de erro (`SettingsScreen.kt:469-482`, `:512-529`) | `t024-28-ajustes-escuro.png` |
| 25 | Backup e restauração (`settings/backup`) | spinner e «Trabalhando…» (`BackupScreen.kt:154`, `strings.xml:674`) | painel de falha tipada (`BackupScreen.kt:174-176`, `:377-386`) | §3.1 |
| 26 | Relatórios (`settings/reports`) | spinner (`ReportsScreen.kt:158`) | painel «Não foi possível gerar o relatório» (`:172-174`) | §3.1 |
| 27 | Importação (`settings/import`) | spinner (`ImportScreen.kt:126`) | painel «Não foi possível importar» (`:149`) e relatório de erros | §3.1 |
| 28 | Dados da coleção (`settings/data`) | spinner e «Trabalhando…» (`DataControlScreen.kt:187`, `strings.xml:758`) | painel de falha de exportação/exclusão (`:263-271`) | §3.1 |
| 29 | Sobre (`settings/about`) | — | — (tela estática) | §3.1 |
| 30 | Privacidade (`settings/privacy`) | — | — (tela estática) | §3.1 |

Resultado: 17 telas exibem carregando (spinner ou texto) e 24 exibem algum erro (painel,
snackbar, validação ou `notFound`); 6 telas não têm estado de erro modelado e 13 não
renderizam carregando. Nenhuma afirmação do manual sobre carregar/erro foi contrariada,
exceto a mensagem do capítulo 8 (AD-015).

---

## 4. Achados

| ID | Tela/fluxo | Fonte e trecho | Classificação | Impacto | Evidência | Estado final |
|---|---|---|---|---|---|---|
| AD-001 | Matriz de cobertura | `MATRIZ_COBERTURA.md`, linhas de destino 3 (Busca) e contagens de elementos dos capítulos 8, 14, 19, 28 e 36 | desatualizado | alto | `routes.txt` não tem `catalog/search`; tabelas «Elementos da tela» têm 6, 5, 13, 20 e 13 linhas contra 4, 4, 8, 16 e 14 na matriz | corrigido |
| AD-002 | Índice de funcionalidades | `INDICE_FUNCIONALIDADES.md`, tabela «Elementos de interface» | desatualizado | médio | mesmas contagens de AD-001; a tabela omitia «Tela do modelo» (capítulo 36) | corrigido |
| AD-003 | Operação | `operacao.md`, abertura: «sem prometer importação de planilha, relatórios em PDF/XLSX ou reconhecimento por câmera — fora do escopo» | contraditório | alto | as três funções existem: capítulos 20, 30 e 31 do manual, rotas `catalog/barcode`, `settings/reports` e `settings/import` | corrigido |
| AD-004 | Operação | `operacao.md`, linha «Backup demora… não há trabalho em segundo plano nesta versão» | contraditório | médio | §3.1 do mesmo documento e `TransferWorker*` descrevem WorkManager; `TransferWorkerCorrelationTest` existe | corrigido |
| AD-005 | Matriz SC → testes | `matriz-sc-testes.md`, SC-006, SC-007 e SC-010 marcados como «escopo v2» | desatualizado | alto | importação (cap. 31, capturas `31b`/`31c`), relatórios (cap. 30, capturas `30b`–`30e`) e sugestões (spec 011, `AutocompleteTest`) foram entregues | corrigido |
| AD-006 | Auditoria geral | `auditoria-geral-2026-12-04.md`, resumo com sete pendências | contraditório | alto | diagnóstico (spec 015), XXE/ZIP na importação (spec 014), promessa de backup (spec 017), busca com hífen e decisão do OCR (spec 019); a auditoria não registrava o fechamento | histórico — FR-021 aprovada em 10/12; fechamento na §0 da auditoria |
| AD-007 | Validação | `validacao.md`, veredito «SC-012 reprova em fonte 200%» | contraditório | alto | veredito é de `e925c98` (2026-11-20); não há reexecução registrada em fonte 200% depois das correções | histórico — remedido em 10/12 (§0 do `validacao.md`): reprova de novo, agora com evidência (AD-014) |
| AD-013 | Suíte JVM | `:app` e `:core:data` na execução de 10/12 | contraditório | médio | 699 testes, 6 falhas: 5 de ambiente (SQLite do Robolectric ignora `defer_foreign_keys`) e 1 do teste (`Uri.fromFile` no Windows) | corrigido: teste ajustado; 5 falhas de ambiente com prova no aparelho |
| AD-014 | Acessibilidade | SC-012 em `font_scale 2.0` no `hw_test` | contraditório | alto | 68 testes de responsividade e acessibilidade: 9 falhas; 4 cortes nas capturas das telas (`c-catalogo-com-dados`, `c-variante`, `c-colecao`, `c-ficha`) | corrigido em 10/12: 4 telas ajustadas e `OK (68 tests)` em 2.0 |
| AD-015 | Cadastro inicial | `MANUAL_USUARIO_COMPLETO.md`, capítulo 8, tabela de mensagens: «Informe o fabricante.», «Informe o modelo.» e «Escala deve estar no formato 1:N, como 1:64.» | desatualizado | baixo | o app exibe o texto com o prefixo de `error_validation`: «Não foi possível salvar: …» (snackbar capturado em `t024-08-validacao.png`); as três linhas do manual foram corrigidas | corrigido |
| AD-008 | Manual publicado | `MANUAL_USUARIO_COMPLETO.pdf` | obsoleto | médio | PDF era anterior às mudanças dos capítulos 16, 19 e 28. Regenerado com WeasyPrint 70.0 em 10/12/2026: 136 páginas, 8.198.749 B, com «Aparência», «Esquema de cores», «Buscar série» e «Tela do modelo» no texto extraído; regerado de novo após AD-015 | corrigido |
| AD-009 | Avaliação do app | `avaliacao-app.md` (2026-11-28) | desatualizado | baixo | análise estática anterior a nove specs; nada contradiz o app atual, mas o retrato está velho | corrigido (nota de estado) |
| AD-010 | Figuras | manual completo | correto | — | 83 referências, 68 arquivos, 0 ausentes, 0 sem `alt`, 0 órfãs | confirmado |
| AD-011 | Ajuda contextual | pacote gerado + `HelpResolver` | correto | — | 30 rotas cobertas por `tela:`, 35 tópicos, capítulo 7 excluído por decisão | confirmado |
| AD-012 | Limitações | `LIMITACOES_DOCUMENTACAO.md` | ausente (limitação nova) | médio | não registrava a ausência de verificação no aparelho nesta execução nem o PDF defasado | corrigido (lac-02 a lac-04) |

---

## 5. Auditoria das specs 001–019 (T013 e T031)

Método: para cada spec, li o `Status` e o `tasks.md` e procurei no código, nos testes e nas
capturas o artefato que a spec promete. Um requisito conta como entregue quando existe
artefato rastreável; conta como **não implementado** só quando o artefato não existe e a
spec não o declara fora do escopo.

**Veredito**: nenhum requisito dentro do escopo das 19 specs ficou sem implementação. O que
faltava era a descrição: 12 specs ainda diziam `Draft`, `Planejada` ou não citavam a entrega.
As pendências restantes são de medição, de aprovação formal ou de evidência perdida — não de
código. Os itens fora do escopo já estão declarados nas próprias specs (S-01 da 007, CSV de
2 GB da 014, AF-14 da 015, que virou a spec 017).

| Spec | Tema | Status anterior | Situação em 10/12/2026 | Evidência |
|---|---|---|---|---|
| 001 | Aplicativo v1 | Ratified | entregue; T138 aberta | 159/160 tarefas; `assembleDebug`/`assembleRelease` (§2) |
| 002 | Manual de usuário | Draft | entregue (documento) | 74/74 tarefas; `docs/manual/MANUAL_USUARIO_COMPLETO.pdf`, 8.198.749 B; `verifyManualHelp` |
| 003 | Miniatura na lista | Implemented (v1) | entregue; SC-003 só pela metade | 28/30 tarefas; T029/T030 abertas (aparelho físico) |
| 004 | Editor de fotografias | Draft | entregue | 32/32 tarefas; `PhotoEditorScreen`, `PhotoEditDialog`, `PhotoEditorScreenTest` |
| 005 | Interface responsiva | Draft | entregue; aprovação pendente | 72/72 tarefas; 30 telas conferidas (§3.1); SC-012 em 200% não remedido (AD-007) |
| 006 | Preferência de aparência | Draft | entregue | 25/25 tarefas; `AppearanceSettingsTest`, ADR-006 |
| 007 | Negociar qualquer exemplar | Draft | entregue; 2 tarefas abertas | 29/31; `ExemplarNegotiationFlowTest`, `ExemplarNegotiationLifecycleTest`, `ExemplarNegotiationResponsiveTest`; T501/T530 abertas |
| 008 | Estabilizar fluxos críticos | Draft | entregue | 53/53; `DialogInsetsResponsiveTest`, `PhotoReviewDialogTest`, `RestorationWindowTest` |
| 009 | Fotos na tela Duplicados | Draft | entregue | 12/12; `DuplicatesResponsiveTest`; captura `c-duplicados` |
| 010 | Tela de modelo | Aprovada | entregue | 24/24; `ModelDetailScreenTest`; captura `c-modelo-detalhe` |
| 011 | Pesquisa no Catálogo | Draft (G1) | entregue; aprovação pendente | 24/24; `CatalogSearchFlowTest`, `CatalogSearchScreenTest`, `CatalogSearchPerformanceTest` |
| 012 | Manual no app | Draft (G1) | entregue; T1050 aberta | 58/59; 12 classes `Help*Test` |
| 013 | Manual com navegação | Implementado | entregue (status já correto) | 64/64 tarefas |
| 014 | Endurecer importação | Implementado | entregue (status já correto) | 39/39 tarefas |
| 015 | Diagnóstico local | Concluída | entregue (status já correto) | 68/68 tarefas |
| 016 | Baseline verificável | Draft | executado; falta revisão | 31/31 tarefas; resultado em `validacao.md` (`016-2026-12-07-020547`); logs `build-logs/016-*` citados não existem mais |
| 017 | Integridade da restauração | Planejada | entregue (status desatualizado) | 21/21 tarefas; `BackupIntegrityTest`, `RestorationIntegrityTest`, `BackupPromiseTextTest` |
| 018 | Ajustes em grupos | Draft | entregue | 20/20 tarefas; `SettingsGroupingDeviceTest`; captura `c-ajustes` |
| 019 | Busca tolerante e OCR | Implementado | entregue (status já correto) | 18/18 tarefas |

### 5.1 Como cada status mudou

- **Entregue e sem pendência de código**: 002, 004, 006, 008, 009, 010, 017, 018.
- **Entregue com aprovação formal ainda não registrada**: 005, 011, 012 (marcadas `G1`), 016.
- **Entregue com pendência de medição**: 001 (T138), 003 (T029/T030), 005 (SC-012), 007 (T530), 012 (T1050).
- **Status que já estavam corretos e não mudaram**: 013, 014, 015, 019. A 001 só recebeu a nota da T138.

Os textos de decisão das specs não foram alterados: onde havia `Draft — aguardando revisão` ou
`G1`, a frase de aprovação continua no `Status`, agora ao lado do estado da entrega.

---

## 6. Correções realizadas

| Arquivo | O que mudou | Evidência da correção |
|---|---|---|
| `docs/manual/MATRIZ_COBERTURA.md` | cabeçalho com a conferência de 2026-12-10; linha 3 passa a «histórico»; contagens 6/6, 5/5, 13/13, 13/13 e 20/20; 68 imagens; rodapé com o comando de conferência | script de cruzamento sem divergência de contagem |
| `docs/manual/MANUAL_USUARIO_COMPLETO.md` (cap. 8) | mensagens de validação passam a citar o prefixo exibido «Não foi possível salvar: …» | `t024-08-validacao.png` e `strings.xml` (`error_validation`) |
| `docs/manual/INDICE_FUNCIONALIDADES.md` | contagens de elementos atualizadas e linha «Tela do modelo» (13) | mesma tabela do manual |
| `docs/operacao.md` | abertura descreve as funções entregues e aponta os capítulos; linha do backup corrigida para o WorkManager | capítulos 20, 28–34 e `TransferWorker*` |
| `docs/matriz-sc-testes.md` | data de revisão, nota de estado atual, situação de SC-006, SC-007 e SC-010 e troca do link absoluto `file:///home/wellington/…` por link relativo | capítulos, capturas citados e verificação de que o alvo do link existe |
| `docs/manual/MANUAL_USUARIO_COMPLETO.pdf` | regerado do Markdown de 10/12/2026 com `manual.css` | `PDF gerado: docs/manual/MANUAL_USUARIO_COMPLETO.pdf 8198749 B`; `pdfinfo`/PyPDF2: 136 páginas; termos dos capítulos 19, 28 e 36 presentes |
| `docs/avaliacao-app.md` | nota de estado atual no cabeçalho | §10 |
| `docs/manual/LIMITACOES_DOCUMENTACAO.md` | lacunas novas (verificação no aparelho e PDF) | §9 |

O manual em si não precisou de correção de conteúdo nesta execução: os capítulos 16, 19 e 28
já registram o cabeçalho novo, o seletor de fabricante e o grupo Aparência, e o gerador aceita
o arquivo sem erro.

---

## 7. Documentos históricos

| Arquivo | Situação | Observação |
|---|---|---|
| `docs/auditoria-geral-2026-12-04.md` | histórico com nota de estado atual (FR-021) | o conteúdo descreve 04/12/2026; a §0 registra o fechamento dos sete achados (AD-006) |
| `docs/validacao.md` | histórico com medição vigente (FR-021) | a §0 traz a medição de 10/12/2026 (699 testes JVM, lint, APKs, SC-012 em 200%); o texto de `e925c98` foi preservado (AD-007) |
| `docs/avaliacao-app.md` | nota de estado atual | retrato estático de 2026-11-28 |
| `docs/operacao.md` | reescrito no que contradizia o app | AD-003 e AD-004 |
| `docs/matriz-sc-testes.md` | reescrito nas linhas de escopo | AD-005 |
| `docs/manual/MANUAL_USUARIO_COMPLETO.pdf` | derivado vigente do Markdown | AD-008 corrigido |

A FR-021 aprovada em 2026-12-10 substituiu a reescrita integral por nota de estado atual
datada com links, preservando as medições originais (Artigo V.1). `validacao.md` recebeu a
medição de 10/12/2026 na §0 e `auditoria-geral-2026-12-04.md` a nota de fechamento; AD-006 e
AD-007 encerraram como `histórico` (§9).

---

## 8. Capturas

| Situação | Quantidade | Detalhe |
|---|---|---|
| Mantidas e validadas por referência | 68 | todas referenciadas no manual, todas com `alt` |
| Refeitas nesta série (commits anteriores) | 4 | `16`, `16b`, `19` e `28`/`28b` acompanham os capítulos alterados |
| Removidas | 0 | — |
| Órfãs | 0 | nenhum arquivo em `capturas/` sem uso |
| Evidência nova desta auditoria | 1 | `validacao-variante-edicao-rotulos.png`, citada na §3.2 |
| Capturas da conferência T024 | 14 | `docs/capturas-t024/`, uma por capítulo reproduzido (§3.4) e os estados de carregando/erro do Painel e do cadastro (§3.5) |

O manual usa 83 referências de imagem sobre 68 arquivos (algumas figuras aparecem em mais de
um capítulo). `generateManualHelp` confirmou 67 figuras empacotadas, 0 ausentes.

---

## 9. Pendências

| ID | Motivo | Impacto | Responsável | Condição de conclusão |
|---|---|---|---|---|

**P-02 fechada em 2026-12-10**: O-01 não se reproduz no app. A sobreposição vem do método
de captura, que desenha sem avançar o relógio de animação; a tela real mostra o rótulo
acima do valor (§3.2).

**P-01 fechada em 2026-12-10**: as 30 telas foram percorridas no `hw_test` e conferidas
com captura (§3.1).

**P-03 fechada em 2026-12-10**: `add_exemplar_duplicate_variant` virou `<plurals>`, com
«Esta variante já tem 1 exemplar.» e «…3 exemplares.». `UiMessage` ganhou `quantity` e
`UiMessage.plural(...)`; `AddExemplarScreenTest` cobre 1 e 3 exemplares (`OK (6 tests)`) e
`AddExemplarViewModelTest` confere a quantidade.

**AD-013 fechada em 2026-12-10**: das 6 falhas da suíte JVM, 1 era do teste e 5 são do ambiente.
`TransferWorkerCorrelationTest` usava `Uri.fromFile`, que no Windows vira «/C:/…» e não abre; o
teste passou a usar URI de conteúdo com fluxo registrado e passa. As outras 5 vêm do SQLite do
Robolectric, que ignora `defer_foreign_keys`; no aparelho, a mesma exclusão apaga tudo e o app
continua rodando. Nenhum defeito de produto foi encontrado.

**Aprovado em 2026-12-10 (FR-021)**: manter os dois documentos como registro histórico datado,
com a medição vigente no topo, em vez de substituir o texto. Os dois documentos receberam essa
seção: `validacao.md` §0 (699 testes JVM, lint, APKs, SC-012 em 200%) e `auditoria-geral` §0
(fechamento dos sete achados). AD-006 e AD-007 passam a `histórico`.

---

## 10. Limitações de cobertura

- **Um tamanho de tela**: a conferência visual rodou só na classe compacta (411×914 dp).
  Média, expandida e paisagem foram capturadas pelo mesmo teste em rodadas anteriores, não
  conferidas nesta data.
- **Passos do manual**: os capítulos alterados e uma amostra de não alterados foram
  reproduzidos em 10/12/2026 (§3.4); os 36 capítulos não foram percorridos por inteiro.
- **Estados de carregando e erro**: catalogados nas 30 telas (§3.5), mas só o spinner do
  Painel e a validação do cadastro inicial foram capturados. Os textos «Carregando …» das
  listas não apareceram em frame (leitura local conclui antes do `screencap`), e os painéis de
  falha de backup, relatórios, importação e dados exigiriam falha de E/S induzida.
- **Erro de leitura do Painel**: o `ErrorBody` existe, mas não foi reproduzido — o
  `SupportSQLite` apaga e recria o banco corrompido (logcat: «deleting the database file»).
  A recusa de câmera no código de barras também não foi observada: revogar `CAMERA` por `pm`
  derrubou o `GrantPermissionsActivity` do sistema no emulador (crash do
  `com.google.android.packageinstaller`, não do app).
- **TalkBack**: não foi exercitado; a semântica das telas de ajuda é coberta por
  `HelpAccessibilityTest`.
- **Carregamento não forçado**: telas como Catálogo, Financeiro, Incompletos e Lista de
exemplares têm a flag `loading` no estado, mas não a renderizam; a conferência registra a
ausência, não um atraso artificial.
- **Sem medição de desempenho**: nenhuma meta de tempo foi reavaliada.
- **ADRs e Constituição**: conferidos por leitura, não reescritos por decisão da spec.

---

## 11. Conclusão

O manual, o índice, a matriz de cobertura e o pacote de ajuda descrevem o mesmo conjunto: 30
destinos, 35 tópicos, 68 capturas, 0 figura ausente. Ajuda contextual, Ajustes, Localizações,
Coleções, Tela do modelo, busca do Catálogo e Lista de desejos passaram em 66 testes
instrumentados, sem falha e sem teste afrouxado. As 30 telas foram percorridas no `hw_test`
e conferidas por captura, sem imagem quebrada e sem título divergente. As divergências de
contagem e as contradições de `operacao.md` e `matriz-sc-testes.md` foram corrigidas e
verificadas por comando.

O PDF do manual foi regerado do Markdown atual (136 páginas, 8.198.749 B) e está em dia com a
fonte; a ajuda embarcada foi regenerada e confere com o novo hash (`37b017b5…b8e884e`).
P-01 está fechada. Com a FR-021 aprovada, `validacao.md` e `auditoria-geral-2026-12-04.md`
ganharam a medição vigente (§0 de cada um) e AD-006 e AD-007 fecharam como histórico. A
revalidação em fonte 200% foi feita, reprovou na primeira medição (AD-014) e passou depois da
correção: `OK (68 tests)` em `font_scale 2.0`. AD-013 também fechou: 1 falha era do teste e 5
são do ambiente JVM, com a exclusão total verificada no aparelho. T024 foi executada em
10/12/2026: 11 capítulos reproduzidos pela UI (§3.4), com a divergência de mensagem do capítulo
8 corrigida (AD-015) e a ajuda e o PDF regerados. T005 foi concluída com a matriz de
carregando/erro das 30 telas (§3.5). Não há pendência aberta.
Nenhuma delas foi apresentada como concluída. O-01 foi conferida no app e não é defeito; a
observação O-02 foi corrigida (P-03 fechada). O processo de atualização futura
está descrito em
[quickstart.md](../specs/020-sincronizar-documentacao/quickstart.md): toda tela alterada exige
capítulo, índice, matriz, captura e tópico de ajuda no mesmo ciclo, seguidos de
`:app:generateManualHelp` e `:app:verifyManualHelp`.
