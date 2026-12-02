# ADR-007 — Ajuda embarcada gerada no build, em pacote JSON sem dependência nova

**Status**: aceito em 2026-12-02 · **Spec**: [012-manual-no-app](../specs/012-manual-no-app/spec.md) · **Constituição**: R.4, R.5, R.13, II.1, II.5, VI.10, G3

## Contexto

A spec 012 transforma `docs/manual/MANUAL_USUARIO_COMPLETO.md` (3.388 linhas, 35 capítulos, 69 capturas, 7,8 MB) na central de ajuda do aplicativo: índice por grupos, leitura sequencial, pesquisa incremental, FAQ derivada, ajuda contextual por rota e ajuda rápida por campo, tudo offline.

Três restrições estreitam a decisão. Primeira, o app **não pode** manter uma segunda versão do conteúdo (FR-1011, D-02): o manual oficial é a única fonte. Segunda, o conteúdo precisa ser gerado **na compilação**, com verificação de que não divergiu (FR-1012, SC-1012). Terceira, o projeto é offline-first, sem serviço externo em runtime (VI.10), e nenhuma dependência deve entrar sem avaliação de impacto em tamanho e startup (R.13).

O aplicativo não tem processador de Markdown, não tem banco de conteúdo e usa `org.json` é parte da plataforma Android. O manual já é Markdown com tabelas e blocos HTML de figura, e os dados de capa — capítulo, seção, elemento de tela, problema comum — têm forma estável o suficiente para serem lidos por um parser pequeno e testado.

## Alternativas consideradas

| Alternativa | Prós | Contras |
|---|---|---|
| **Módulo JVM `:tools:manualgen` gerando pacote JSON no diretório de build** (escolhida) | Parser testável em segundos (`./gradlew :tools:manualgen:test`); nenhuma classe de geração no APK; saída reprodutível com carimbo do commit; app lê com `org.json`, sem dependência nova; nada é versionado, então não existe cópia para envelhecer | Um módulo Gradle a mais para manter; duas linguagens de build (JVM + Android) no mesmo repositório |
| `buildSrc` ou script Kotlin dentro de `app/build.gradle.kts` | Menos um módulo | Parser sem teste próprio; build script vira programa; erro de conteúdo aparece como erro de configuração do Gradle |
| Task `Exec` chamando script Python/Node | Rápido de escrever | Dependência de runtime fora do JDK do Gradle (R.5); quebra em ambiente sem o interpretador; não é reproduzível |
| Pacote gerado e **commitado** em `app/src/main/assets/manual` | Nenhuma task de geração; app compila sem o manual | Reintroduz exatamente o artefato que envelhece (DG-01/DG-02); exige verificação de «desatualizado» frágil; revisão de código passa a incluir megabytes de JSON |
| Embutir o PDF do manual | Um arquivo | Não permite índice, pesquisa, ajuda contextual nem ajuda de campo; não é navegável por leitor de tela; busca textual inviável |
| Interpretar o Markdown em tempo de execução no app | Uma representação só | Parser no APK, sem bloqueio de tipo, busca por varredura a cada tecla; contraria FR-1028 e NFR-1001 |
| Conteúdo em Room (tabelas de tópico/bloco) | Consultas SQL e FTS | Mudaria esquema e migração (proibido por FR-1035); misturaria conteúdo de ajuda ao dado do colecionador; FTS não é necessária para 35 capítulos |
| Re-codificar as figuras para WebP no build | Pacote menor | Exige biblioteca de imagem no classpath do Gradle (R.5) com comportamento variável por SO; ganho não demonstrado: o subconjunto referenciado cabe na meta de 12 MB |

## Decisão

1. **Geração em módulo JVM próprio**: `:tools:manualgen` (`kotlin("jvm")`, `application`), sem Android, com `main(args)` lendo `--source`, `--output` e o carimbo do git. `settings.gradle.kts` inclui o módulo; o `:app` não depende dele em runtime.
2. **Saída no diretório de build, registrada como asset**: `app/build/generated/manual/assets/manual/`, ligada por `android.sourceSets["main"].assets.srcDir(...)`; nada é escrito em `app/src` e nenhum asset de manual é versionado.
3. **Formato do pacote** (contrato em [`contracts/manual-package.md`](../specs/012-manual-no-app/contracts/manual-package.md)): `manifest.json` + um JSON por tópico + figuras referenciadas com o nome original + `search.json` com índice invertido já normalizado. Leitura no app com `org.json` da plataforma — **nenhuma dependência nova**.
4. **Marcação na fonte por comentário HTML** (`tela`, `cobre`, `assunto`, `historico`, `elementos`), invisível no Markdown renderizado e no PDF: a fonte continua sendo o documento de leitura humana, e a relação capítulo ↔ tela é verificável.
5. **Verificação de sincronização**: `:app:verifyManualHelp` **não regenera** — lê o pacote empacotado e compara `manual.sha256` com o hash atual de `docs/manual/MANUAL_USUARIO_COMPLETO.md` e `stamp.commit` com o `HEAD`; divergência falha o build. `generateManualHelp` continua sendo pré-requisito do merge de assets, então o caminho normal está sempre atualizado, e a verificação pega cache/artefato restaurado ou fonte editada sem regeneração.
6. **Figuras copiadas sem re-codificação**; impacto no APK medido antes de concluir (SC-1013). Se a meta de 12 MB for excedida, a spec é revista e a otimização vira decisão nova, com ADR próprio.

## Consequências

- **Positivas**: fonte única e verificável (FR-1011, FR-1012, SC-1012); app sem parser de Markdown e sem dependência nova (R.5); conteúdo abrível por capítulo em ~300 ms sem carregar o manual inteiro (NFR-1001); geração reprodutível (mesma fonte + mesmo commit ⇒ mesmos bytes), o que torna a verificação significativa; qualquer erro de marcação falha o build com capítulo e linha, em vez de virar tela errada no aparelho.
- **Negativas**: um módulo Gradle a mais e uma linguagem de build adicional; toda alteração do manual passa a exigir regeneração no build (custo de segundos, já embutido no `assemble`); o parser é código de manutenção com testes próprios.
- **Limites conhecidos**: as figuras não são otimizadas na geração — se o APK crescer além de 12 MB, a decisão precisa ser revista; `cobre` (capítulo-mãe) não tem destino real hoje (todos os 30 têm capítulo principal), então esse ramo é coberto por teste com fixture até surgir uma tela sem capítulo próprio; o pacote não tem cache incremental por tópico — a geração é inteira a cada build.
- **Rastreabilidade**: FR-1011–FR-1016a, FR-1019, NFR-1001–NFR-1006, SC-1003, SC-1004, SC-1012, SC-1013; alternativas detalhadas em [`specs/012-manual-no-app/research.md`](../specs/012-manual-no-app/research.md) R-01 a R-14.

## Registro

- Plano: [`specs/012-manual-no-app/plan.md`](../specs/012-manual-no-app/plan.md) §Formato do pacote de ajuda.
- Marcação da fonte: [`contracts/source-markup.md`](../specs/012-manual-no-app/contracts/source-markup.md).
- Nenhuma mudança de `applicationId`, versão publicada, banco, esquema Room, permissões ou funcionamento offline.
