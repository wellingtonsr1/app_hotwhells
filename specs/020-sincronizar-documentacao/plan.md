# Implementation Plan: Auditoria e sincronização da documentação e do manual

**Branch**: `main` (feature `020-sincronizar-documentacao`) | **Date**: 2026-12-09
**Spec**: [spec.md](./spec.md)

**Input**: `specs/020-sincronizar-documentacao/spec.md` e as cinco clarificações de 2026-12-09
(histórico reescrito, capturas refeitas só para telas que mudaram, relatório em `docs/`,
cobertura de toda tela alcançável, substituição integral do conteúdo histórico).

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/documentacao.md](./contracts/documentacao.md) · [quickstart.md](./quickstart.md)

---

## Summary

Auditar a documentação do Diecast Collector contra o aplicativo real e sincronizar as fontes
vigentes: Constituição (somente leitura), specs, planos, documentação técnica, manual do
usuário, índice de funcionalidades, matriz de cobertura e ajuda contextual embarcada.
O manual `docs/manual/MANUAL_USUARIO_COMPLETO.md` continua sendo a **fonte única** da ajuda:
o pacote lido pelo app é gerado no build por `:app:generateManualHelp` e conferido por
`:app:verifyManualHelp`.

Abordagem em uma frase: **inventariar todas as telas alcançáveis, confrontar cada uma com as
fontes documentais, corrigir o manual e as fontes técnicas, regenerar a ajuda embarcada e
registrar achados e evidências em um relatório datado**, sem alterar comportamento do
aplicativo, banco, navegação ou dependências.

Nenhuma rota nova, nenhuma tabela, nenhuma permissão, nenhuma dependência nova. A mudança
fica em Markdown versionado, capturas de tela e na regeneração do pacote de ajuda.

## Technical Context

**Language/Version**: documentação em Markdown (pt-BR); validação com Gradle 8.11.1,
JDK 17 (`.tools/jdk-17`), Kotlin 2.1.0 e o módulo JVM `:tools:manualgen`.

**Primary Dependencies**: **nenhuma nova**. O fluxo usa `:app:generateManualHelp`,
`:app:verifyManualHelp`, `:tools:manualgen:test`, Compose UI Test e os testes existentes de
ajuda e de telas. O manual não pode ser editado apenas no pacote gerado: a fonte é o Markdown.

**Storage**: N/A — nenhum dado do colecionador é lido ou alterado; nenhum esquema Room muda.

**Testing**: `:tools:manualgen:test` (parser e validação da fonte), `:app:verifyManualHelp`
(hash da fonte e commit), `:app:assembleDebug`/`assembleRelease` (pacote empacotado),
testes instrumentados de ajuda (`HelpResolver`, ajuda contextual e central) e os testes
instrumentados das telas cujo texto mudou. A verificação por reprodução complementa, mas não
substitui, os testes automatizados.

**Target Platform**: Android API 26–36, retrato e paisagem, larguras a partir de 360 dp;
manual também lido fora do app (Markdown/PDF).

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`,
`core:ui`, `tools:manualgen`); esta entrega é documental e não altera módulos de produção.

**Performance Goals**: nenhuma meta nova de runtime. A geração do pacote de ajuda e a
verificação devem continuar concluindo dentro do tempo atual de build; nenhuma captura nova
além das telas efetivamente alteradas.

**Constraints**: nenhuma mudança de comportamento, navegação, banco, permissões ou
dependências; nenhum texto de ajuda pode citar elemento inexistente; nenhuma captura mantida
sem validação; nenhum requisito aprovado pode ser trocado por correção documental; todo
achado precisa de evidência; documentos históricos são reescritos, não duplicados.

**Scale/Scope**: 30 destinos mapeados na matriz de cobertura, 35+ capítulos do manual,
20 arquivos de ajuda em `app/src/main/java/.../feature/help`, 69 capturas referenciadas,
7 fontes documentais principais (`docs/manual/*`, `docs/validacao.md`,
`docs/auditoria-geral-2026-12-04.md`, `docs/avaliacao-app.md`, `docs/operacao.md`,
`docs/matriz-sc-testes.md`, ADRs) e o histórico de specs em `specs/001`–`019`.

**Pontos em aberto**: nenhum. As cinco decisões de escopo foram fechadas na spec; as decisões
de execução estão em `research.md` R-01–R-09.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Artigo / princípio | Exigência | Como o plano atende | Situação |
|---|---|---|---|
| **I.1–I.12** | Integridade do dado e modelo modelo/variante/exemplar | Nenhum dado ou esquema é tocado; a auditoria verifica que manual e ajuda usam os três termos corretamente | PASSA |
| **II.5** | Fonte única, sem duplicação | Manual é a fonte única da ajuda; índice e matriz referenciam capítulos em vez de copiar conteúdo; relatório referencia specs | PASSA |
| **III.1–III.11** | Segurança e privacidade | Nenhum segredo, permissão ou dado pessoal entra na documentação; capturas usam dados de exemplo | PASSA |
| **IV.1** | pt-BR e terminologia de colecionador | Auditoria normaliza termos e nomes de tela no manual, índice, ajuda e documentação técnica | PASSA |
| **IV.4 / IV.6** | Feedback e acessibilidade | Textos alternativos obrigatórios; nomes de ações e mensagens conferidos contra a interface; nenhum elemento citado sem existir | PASSA |
| **V.1 / V.4 / V.8** | Evidência, sem afrouxar verificação | Cada achado tem evidência; `:app:verifyManualHelp` e testes existentes continuam obrigatórios; nenhuma meta de desempenho é afirmada sem medição | PASSA |
| **VI.10 / VI.11** | Offline e fonte local | Ajuda continua embarcada e gerada no build; nenhum serviço externo é introduzido | PASSA |
| **VII.9 / VII.10** | Identidade visual e acessibilidade | Capturas refeitas seguem o tema real; texto alternativo descreve a mesma ação exibida | PASSA |
| **G1–G6** | Portões e rastreabilidade | Spec clarificada (G1/G2), plano com artefatos (G3), tarefas e análise nas fases seguintes (G4/G5), implementação com verificação (G6) | PASSA |

**Reavaliação pós-desenho (fase 1)**: o desenho não cria código de produção, entidade,
migração, permissão, dependência nem rota. A única saída executável é a regeneração do pacote
de ajuda já existente. **PASSA**. Nada a justificar em Complexity Tracking.

---

## Project Structure

### Documentation (this feature)

```text
specs/020-sincronizar-documentacao/
├── spec.md
├── plan.md                       # este arquivo
├── research.md                   # fase 0: R-01–R-09
├── data-model.md                 # fase 1: entidades documentais
├── quickstart.md                 # fase 1: execução e verificação
├── contracts/
│   └── documentacao.md           # contrato dos artefatos e da ajuda
├── checklists/
│   └── requirements.md
└── tasks.md                      # fase 2 (/speckit-tasks)
```

### Documentation (repository root)

```text
docs/
├── auditoria-documentacao-<data>.md   # relatório novo da auditoria (FR-013)
├── auditoria-geral-2026-12-04.md      # reescrito para o estado atual (FR-021)
├── validacao.md                       # reescrito para o estado atual
├── avaliacao-app.md                   # conferido e atualizado
├── operacao.md                        # conferido e atualizado
├── matriz-sc-testes.md                # conferido e atualizado
├── manual/
│   ├── MANUAL_USUARIO_COMPLETO.md     # fonte única: capítulos corrigidos
│   ├── INDICE_FUNCIONALIDADES.md      # sem entradas órfãs
│   ├── MATRIZ_COBERTURA.md            # 30 destinos + telas novas
│   ├── LIMITACOES_DOCUMENTACAO.md     # limitações declaradas
│   └── capturas/                      # só capturas de telas que mudaram
└── adr-*.md                           # conferidos; sem reescrita de decisão

specs/001..019/
└── */spec.md, plan.md, tasks.md       # status e descrições sincronizados
```

**Structure Decision**: sem arquivo de código novo. O único artefato gerado é o pacote de
ajuda em `app/build/generated/manual/assets/manual/`, produzido a partir de
`docs/manual/MANUAL_USUARIO_COMPLETO.md` por `:app:generateManualHelp`; o app lê
`assets/manual/manifest.json`. Por isso, toda correção de ajuda contextual começa no manual e
termina na regeneração — nunca em um JSON editado à mão.

---

## Fases de execução

### Fase A — Inventário e evidência (corresponde à US1)

1. Extrair os destinos reais de `AppNavHost.kt` com `:app:manualRoutes` e cruzar com a
   `MATRIZ_COBERTURA.md`; toda tela alcançável entra no inventário, incluindo detalhes,
   formulários e subfluxos.
2. Percorrer cada tela no app instalado e registrar título, ações, campos, mensagens e
   estados vazios/carregando/erro.
3. Confrontar com manual, índice, ajuda, specs, planos, ADRs e documentos técnicos.
4. Classificar cada achado (desatualizado, ausente, obsoleto, contraditório, correto) com
   trecho, comportamento observado e evidência.
5. Registrar limitações de cobertura no relatório, sem marcar tela não verificada como conforme.

### Fase B — Correção do manual e dos artefatos (US2 e US3)

1. Corrigir capítulo a capítulo em `MANUAL_USUARIO_COMPLETO.md`, preservando a marcação
   (`tela`, `cobre`, `assunto`, `elementos`) usada pelo gerador.
2. Atualizar `INDICE_FUNCIONALIDADES.md` e `MATRIZ_COBERTURA.md` no mesmo ciclo.
3. Refazer apenas as capturas de telas que mudaram; validar as mantidas contra a versão
   auditada e preencher texto alternativo.
4. Revisar os documentos históricos e técnicos para o estado atual, substituindo o conteúdo
   antigo e mantendo ligação com specs e governança.
5. Corrigir specs/planos cujo status ou descrição divergem do entregue, sem mudar requisito
   aprovado; mudança de requisito só pelo registro de governança da Constituição.

### Fase C — Regeneração e verificação (US4)

1. `:tools:manualgen:test` — parser e marcação da fonte.
2. `:app:generateManualHelp` — pacote de ajuda a partir do manual corrigido.
3. `:app:verifyManualHelp` — hash da fonte e commit sem divergência.
4. Testes instrumentados de ajuda e das telas cujos textos mudaram.
5. `:app:assembleDebug` e `:app:assembleRelease` — pacote empacotado e APK íntegro.
6. Relatório em `docs/auditoria-documentacao-<data>.md` com achados, correções, evidências,
   pendências e limitações; link na spec 020.

---

## Complexity Tracking

Nenhuma violação da Constituição. Sem entradas.
