# Implementation Plan: Baseline verificável de build, lint e testes

**Branch**: `main` (feature `016-baseline-verificavel`) | **Date**: 2026-12-07
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/016-baseline-verificavel/spec.md`, com as cinco
clarificações de 2026-12-07 (lint por regra + arquivo; falha parametrizada por iteração; sem retry
automático; dois hashes de commit; subseção datada por execução).

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/baseline-report.md](./contracts/baseline-report.md) · [quickstart.md](./quickstart.md)

---

## Summary

Registrar, em uma execução reproduzível, o estado real de build, lint e testes unitários do
projeto antes de qualquer correção do plano de evolução. O produto é **um relatório documental**
em `docs/validacao.md`, com: estado do repositório (HEAD medido e commit do relatório, árvore
limpa/suja, branch), ambiente (JDK 17, SDK/build-tools, Gradle, sistema), resultado e duração de
cada etapa, caminho/tamanho/SHA-256 do APK e dos logs, contagens de testes por módulo, cada falha
nomeada e classificada (pré-existente de T501, ainda presente, corrigida/não reproduzida ou nova),
cada aviso de lint identificado por regra + arquivo, e a divergência AF-15 entre os números
declarados e os medidos.

Abordagem em uma frase: **medir com comandos isolados e saídas limpas, extrair contagens dos
relatórios XML que o próprio Gradle gera, nomear e classificar cada falha, guardar logs com hash e
registrar tudo em uma subseção datada — sem tocar em código, testes, build, dependências ou lint**.

Nenhum código de produção, teste, configuração de build ou dependência é alterado. O commit desta
etapa contém somente `docs/validacao.md`, os artefatos de spec e (se aplicável) notas de
dependências; `build-logs/` permanece fora do controle de versão, com caminho e hash no relatório.

## Technical Context

**Language/Version**: Kotlin 2.1.0 / JVM target 17; Android Gradle Plugin 8.9.2; Gradle wrapper
8.11.1; JDK **17** é obrigatório (o JDK 11 padrão do ambiente não configura o projeto — evidência
em `research.md` R-01).

**Primary Dependencies**: **nenhuma nova**. Extração de contagens usa ferramentas já presentes no
ambiente (`python3` 3.10, `xmllint`, `sha256sum`, `awk`, `sed`) sobre os XMLs gerados pelo Gradle;
não entra dependência no app nem no build.

**Storage**: relatório versionado em `docs/validacao.md` (uma subseção datada por execução); logs
brutos em `build-logs/` (ignorado pelo Git), referenciados por caminho, tamanho e SHA-256. Nenhuma
tabela, migração, esquema ou arquivo de dados do app é tocado.

**Testing**: a própria etapa é a verificação. Executa `:app:assembleDebug`, `:app:lintDebug`,
`:core:domain:test`, `:core:data:testDebugUnitTest`, `:core:ui:testDebugUnitTest` e
`:app:testDebugUnitTest` em invocações separadas, registrando código de saída e logs. Nenhum teste
novo é criado; nenhum teste existente é removido, ignorado ou afrouxado.

**Target Platform**: estação de desenvolvimento Linux com Android SDK 36 e build-tools 36.0.0;
dispositivo/aparelho não é usado nesta etapa.

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`, `core:ui`,
`benchmark`); esta feature é **governança/documentação** e não altera os módulos.

**Performance Goals**: concluir todas as etapas em **uma sessão** na máquina de referência
(SC-004), sem meta de tempo rígida; durações são registradas como informação, não como meta
(V.8/V.9). Contagens e lista de falhas são normativas; tempos variam com cache/daemon.

**Constraints**: 0 mudanças de código/testes/build/dependências; 0 supressões de lint; 0 retry
automático; 0 remoção/ignorância de teste; 0 rede; 0 permissão; 0 alteração de esquema, backup,
`applicationId` ou comportamento; logs fora do Git; relatório com estrutura estável e falhas
nomeadas.

**Scale/Scope**: 6 comandos de medição; ~583 testes unitários e ~28 avisos de lint no baseline
atual (valores a medir, não premissas); 1 subseção nova em `docs/validacao.md`; 4 artefatos de
desenho nesta pasta; nenhum arquivo de código novo.

**Pontos em aberto**: nenhum. As dúvidas de escopo e critério foram fechadas na spec
(§Clarifications); as decisões de execução estão em `research.md` R-01–R-12.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Artigo / princípio | Exigência | Como o plano atende | Situação |
|---|---|---|---|
| **I.6 / I.9** | Nada perdido em silêncio; desconhecido explícito | Etapa não executada é registrada com motivo; falha nomeada; nenhuma contagem esconde falha | PASSA |
| **II.1–II.6** | Fronteiras, regra em um ponto, sem abstração | Nenhum código novo; medição documentada em um contrato de relatório; sem módulo novo | PASSA |
| **III.11** | Nenhum controle desabilitado para passar | Proíbe retry automático, remoção/ignorância de teste e supressão de lint; resultados vermelhos ficam visíveis | PASSA |
| **V.1 / V.2 / V.4** | Prova por teste, pirâmide, sem afrouxar | A etapa não cria teste; preserva e executa a suíte existente sem alteração | PASSA |
| **V.8 / V.9** | Nenhum número sem medição; metas provisórias | É o objeto da feature: números com data, comando, ambiente e hash | PASSA |
| **IV.1 / IV.4** | pt-BR, feedback explícito | Relatório e documentação em pt-BR; divergências declaradas | PASSA |
| **R.4 / R.5** | Decisão tecnológica, dependência registrada | Nenhuma dependência nova; ferramentas do ambiente não entram no build | PASSA |
| **G1–G6** | Governança e decisões registradas | T002-equivalente é o próprio baseline; decisões R-01–R-12 e contrato do relatório | PASSA |

**Reavaliação pós-desenho (fase 1)**: o desenho não introduz código, dependência, permissão,
migração, rota ou chamada de rede. O único artefato versionado novo é documentação; os logs ficam
em diretório já ignorado. Permanece **PASSA**. Não há violação a justificar em Complexity Tracking.

---

## Project Structure

### Documentation (this feature)

```text
specs/016-baseline-verificavel/
├── spec.md                       # Especificação (já existe)
├── plan.md                       # Este arquivo
├── research.md                   # Fase 0: decisões R-01–R-12
├── data-model.md                 # Fase 1: entidades do relatório
├── quickstart.md                 # Fase 1: comandos e validação
├── contracts/
│   └── baseline-report.md        # Fase 1: contrato da subseção do relatório
├── checklists/
│   └── requirements.md           # Checklist da spec (já existe)
└── tasks.md                      # Fase 2 (/speckit-tasks — não criado aqui)
```

### Source Code (repository root)

```text
docs/
└── validacao.md                  # recebe a subseção datada do baseline (único arquivo versionado)

build-logs/                       # fora do Git (já ignorado): logs brutos desta execução
├── 016-<timestamp>-assembleDebug.log
├── 016-<timestamp>-lintDebug.log
├── 016-<timestamp>-core-domain-test.log
├── 016-<timestamp>-core-data-testDebugUnitTest.log
├── 016-<timestamp>-core-ui-testDebugUnitTest.log
└── 016-<timestamp>-app-testDebugUnitTest.log

app/build/outputs/apk/debug/app-debug.apk        # gerado, não versionado
app/build/reports/lint-results-debug.xml         # gerado, fonte dos avisos
<module>/build/test-results/<task>/*.xml         # gerado, fonte das contagens
```

**Structure Decision**: nenhuma estrutura de código é criada ou alterada. A feature reutiliza os
diretórios existentes de documentação (`docs/`, `specs/`) e de evidências locais (`build-logs/`),
e lê os relatórios XML que o Gradle já produz em `build/`. Isso mantém o commit de baseline
restrito a documentação, como exige FR-014.

---

## Phase 0: Research — decisões de execução

Resumo; detalhes e alternativas em [research.md](./research.md).

| ID | Decisão |
|---|---|
| R-01 | Exigir JDK 17 via `JAVA_HOME=.tools/jdk-17` e registrar a versão; o JDK 11 padrão falha na configuração |
| R-02 | Seis invocações Gradle separadas, cada uma com código de saída e log próprios, para uma falha não esconder as demais |
| R-03 | Limpar saídas antigas de teste/lint antes de medir, para não ler XML obsoleto |
| R-04 | Contagens de teste vêm dos XMLs JUnit (`tests`, `skipped`, `failures`, `errors`, `time`), por módulo/tarefa |
| R-05 | Identidade de falha: módulo + classe + método + nome da iteração (o `name` do `testcase` já codifica o parâmetro) |
| R-06 | Avisos de lint vêm de `lint-results-debug.xml`, comparados por `id + arquivo`; linha e mensagem são informativas |
| R-07 | Ambiente e repositório capturados por comandos Git/Java/Gradle/SDK; árvore suja marca o relatório como provisório |
| R-08 | APK e logs com caminho relativo, tamanho e SHA-256 |
| R-09 | Classificação de falhas compara com T501 (27/11) e com o relatório anterior; sem retry automático |
| R-10 | Relatório em subseção datada, com ordem de campos fixa e tabelas estáveis (contrato) |
| R-11 | Nenhum script novo no repositório; comandos de extração documentados no quickstart usando ferramentas já instaladas |
| R-12 | Divergência AF-15 registrada como tabela “declarado × medido”; README/avaliação não são editados nesta etapa |

**Output**: [research.md](./research.md) sem pontos em aberto.

## Phase 1: Design & Contracts

1. **Entidades** → [data-model.md](./data-model.md): execução de baseline, ambiente, medição de
   etapa, falha de teste, achado de lint, artefato de evidência, divergência documental.
2. **Contrato do relatório** → [contracts/baseline-report.md](./contracts/baseline-report.md):
   cabeçalho obrigatório, tabelas de ambiente/etapas/testes/lint/falhas, regras de identidade e
   classificação, ordem estável e critérios de validade.
3. **Quickstart** → [quickstart.md](./quickstart.md): pré-requisitos, comandos exatos por etapa,
   extração de contagens, geração do relatório, conferência de aceitação e repetição para
   “depois”.

**Output**: data-model, contrato e quickstart prontos para `/speckit-tasks`.

---

## Complexity Tracking

Nenhuma violação constitucional. Não há 4º projeto, padrão de repositório, abstração nova,
dependência nova, migração, permissão ou rota. A seção fica vazia por decisão, não por omissão.

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| XML de teste/lint obsoleto de execução anterior | Limpar as saídas antes de rodar (R-03) e registrar o código de saída de cada tarefa |
| Falha instável confundida com regressão | Sem retry automático; segunda execução explícita registra os dois resultados (FR-018) |
| JDK errado no `PATH` | `JAVA_HOME` explícito para `.tools/jdk-17` e versão registrada (R-01) |
| Relatório provisório aceito como definitivo | Árvore suja marca “provisório”; conclusão exige execução limpa (FR-002, SC-001) |
| Logs não versionados | Relatório registra caminho, tamanho e SHA-256; quickstart permite reproduzir |
| Contagem divergente entre duas execuções | Registrar como problema de reprodutibilidade, nunca normalizar (FR-012) |
| Módulo sem testes | Registrar “sem testes” quando a tarefa não produz XML, distinto de “não executada” |
