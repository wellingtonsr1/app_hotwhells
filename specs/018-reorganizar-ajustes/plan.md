# Implementation Plan: Reorganização da tela Ajustes em grupos funcionais

**Branch**: `main` (feature `018-reorganizar-ajustes`) | **Date**: 2026-12-08
**Spec**: [spec.md](./spec.md)

**Input**: `specs/018-reorganizar-ajustes/spec.md` e as três clarificações de 2026-12-08
(avisos condicionais depois dos três cartões; títulos como cabeçalhos de seção; Aparência
no topo, com cabeçalho de grupo desde a emenda de 2026-12-09).

**Artefatos desta fase**: [research.md](./research.md) · [data-model.md](./data-model.md) ·
[contracts/ajustes-grupos.md](./contracts/ajustes-grupos.md) · [quickstart.md](./quickstart.md)

---

## Summary

Reorganizar **apenas a apresentação** de `SettingsScreen`: os mesmos cartões, textos,
callbacks e destinos passam a aparecer em quatro grupos com títulos discretos, mantendo
a seção Aparência no topo, avisos condicionais dentro de "Dados e backup" e o texto sobre
armazenamento local como bloco final desse grupo.

Abordagem em uma frase: **extrair um cabeçalho de seção reutilizável** (texto + semântica de
`heading`) e **reordenar as chamadas existentes** de `SettingsRow`, `AppearanceSection`,
`DiagnosticsSection`, `BackupWarningCard`, `PhotoMissingCard` e do texto informativo, sem
tocar em ViewModel, navegação, banco ou strings de conteúdo.

Nenhuma dependência nova, nenhuma rota nova, nenhum dado alterado. A mudança fica contida em
um arquivo de produção (`SettingsScreen.kt`) e nos testes de UI/responsividade.

## Technical Context

**Language/Version**: Kotlin 2.1.0 / JVM 17; Android Gradle Plugin 8.9.2; Gradle 8.11.1;
JDK 17 (`.tools/jdk-17`).

**Primary Dependencies**: **nenhuma nova**. Jetpack Compose + Material 3, Hilt e Room já
presentes. O cabeçalho usa `Text` + `Modifier.semantics { heading() }` do Compose atual.

**Storage**: N/A — a feature não lê nem grava dados; ViewModel e banco permanecem intactos.

**Testing**: unidade de UI em `app/src/test` quando o caso for de estado/callback; Compose UI
Test instrumentado em `app/src/androidTest` para ordem, títulos, semântica e navegação;
`SettingsResponsiveTest`/`WindowSizeRule` para classes compacta, média e expandida;
`ResponsiveCapturesTest` para evidência visual se necessário.

**Target Platform**: Android API 26–36, `minSdk` vigente; retrato e paisagem; larguras a
partir de 360 dp.

**Project Type**: aplicativo Android multi-módulo (`app`, `core:domain`, `core:data`,
`core:ui`); a alteração é só em `app`.

**Performance Goals**: nenhuma meta nova. A tela continua uma coluna rolável com 11 cartões;
sem lista preguiçosa, sem custo de leitura.

**Constraints**: 0 mudança de texto de conteúdo; 0 mudança de callback/destino; 0 mudança de
banco, preferências ou backup; 0 ícone novo obrigatório (o padrão atual de `SettingsRow` não
usa ícone); 0 teste removido, ignorado ou afrouxado.

**Scale/Scope**: 1 arquivo de produção (`SettingsScreen.kt`, ~540 linhas) + 4 strings novas
de título + testes; ~8 tarefas. Aparência e Diagnóstico permanecem com o mesmo conteúdo.

**Pontos em aberto**: nenhum. As três decisões de UX foram fechadas na spec; as decisões de execução estão em `research.md` R-01–R-09.

---

## Constitution Check

*GATE: verificado antes da fase 0 e reavaliado depois do desenho (fase 1).*

| Artigo / princípio | Exigência | Como o plano atende | Situação |
|---|---|---|---|
| **II.5 / VII.13** | Componente reutilizável; não reestruturar camadas | Um `SettingsSectionHeader` privado no mesmo arquivo; nenhuma mudança de ViewModel/navegação | PASSA |
| **IV.1 / IV.4** | pt-BR e feedback preservado | Só strings de título novas; todos os textos e mensagens atuais permanecem | PASSA |
| **IV.5 / IV.6 / VII.10** | 48 dp, 360 dp, contraste ≥ 4,5:1, TalkBack, foco visível/D-pad | Cartões intactos; títulos com `heading()` e cor `onSurfaceVariant`; teste de contraste reaproveitado; T017 verifica ordem de foco, foco visível e ausência de armadilha | PASSA |
| **V.1 / V.2 / V.4** | Prova por teste, sem afrouxar | Testes de ordem/semântica/navegação e responsividade; suíte existente mantida | PASSA |
| **V.10 / VII.14** | Classes compacta e uma maior | `SettingsResponsiveTest` cobre C/M/E; novo teste de ordem roda em duas classes de janela | PASSA |
| **VII.2 / VII.5 / VII.7** | Classes de janela, sem corte/rolagem horizontal, largura de leitura | A tela continua em `FormColumn` com limite de leitura e rolagem vertical | PASSA |
| **VII.9 / VII.11** | Identidade visual e regras inalteradas | Mesmos tokens, cartões e fluxos; apenas agrupamento e títulos | PASSA |
| **G1–G6** | Portões e rastreabilidade | Spec clarificada, plano com artefatos, tarefas e testes rastreáveis | PASSA |

**Reavaliação pós-desenho (fase 1)**: o desenho não cria entidade, tabela, migração,
permissão, dependência nem rota; muda ordem de composição e adiciona um cabeçalho semântico.
**PASSA**. Nada a justificar em Complexity Tracking.

---

## Project Structure

### Documentation (this feature)

```text
specs/018-reorganizar-ajustes/
├── spec.md
├── plan.md                       # este arquivo
├── research.md                   # fase 0: R-01–R-09
├── data-model.md                 # fase 1: entidades de UI
├── quickstart.md                 # fase 1: execução e verificação
├── contracts/
│   └── ajustes-grupos.md         # contrato visual/semântico dos grupos
├── checklists/
│   └── requirements.md
└── tasks.md                      # fase 2 (/speckit-tasks)
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/feature/settings/
└── SettingsScreen.kt             # ordem dos grupos, cabeçalho e bloco informativo

app/src/main/res/values/
└── strings.xml                   # 4 títulos de grupo, sem rótulo extra para Aparência

app/src/androidTest/java/br/com/diecastcollector/feature/settings/
├── SettingsScreenTest.kt         # ajustar expectativas de posição, se necessário
├── SettingsGroupingDeviceTest.kt # ordem, headings e callbacks (novo)
├── SettingsFocusDeviceTest.kt    # foco e teclado/D-pad (novo)
└── SettingsResponsiveTest.kt     # classes C/M/E existentes
```

**Structure Decision**: sem arquivo de produção novo. O cabeçalho é privado a
`SettingsScreen.kt` porque só esta tela tem grupos; extrair para `ui/components` criaria
abstração sem segundo consumidor (II.5). Os testes ficam em `app`, onde a tela mora.

---

## Phase 0: Research — decisões de execução

Resumo; detalhes em [research.md](./research.md).

| ID | Decisão |
|---|---|
| R-01 | Cabeçalho de seção = `Text` com `labelLarge`, `onSurfaceVariant` e semântica `heading()`; não é cartão |
| R-02 | Quatro títulos literais: "Dados e backup", "Organização da coleção", "Importação e relatórios", "Ajuda, privacidade e informações" |
| R-03 | Aparência fica antes do primeiro grupo, com cabeçalho próprio e o cartão "Esquema de cores" (emenda de 2026-12-09; nenhum título "Preferências") |
| R-04 | Avisos `BackupWarningCard`/`PhotoMissingCard` entram depois dos três cartões e antes do texto informativo |
| R-05 | Nenhum ícone novo: `SettingsRow` atual não tem ícone; FR-010 preserva o padrão existente |
| R-06 | Textos de cartão e o bloco informativo não mudam; só há 4 recursos novos de título |
| R-07 | Ordem verificada por lista de nós de texto na ordem de composição + callbacks individuais, não por coordenadas (teste instrumentado, porque não há Compose UI Test na suíte JVM) |
| R-08 | Responsividade verificada nas classes C/M/E com `WindowSizeRule`; fonte 200% no teste de largura existente |
| R-09 | Foco por teclado/D-pad verificado com `performKeyInput` + `assertIsFocused`, na ordem visual; `heading()` cobre leitor de tela, não foco |

**Output**: [research.md](./research.md) sem pontos em aberto.

## Phase 1: Design & Contracts

1. **Entidades de UI** → [data-model.md](./data-model.md): grupo, cartão, bloco informativo,
   aviso condicional e as invariantes de ordem.
2. **Contrato** → [contracts/ajustes-grupos.md](./contracts/ajustes-grupos.md): estrutura
   esperada, semântica de cabeçalho, textos preservados e matriz de navegação.
3. **Quickstart** → [quickstart.md](./quickstart.md): comandos de teste, classes de janela e
   checklist manual de tema/fonte.

**Output**: pronto para `/speckit-tasks`.

---

## Complexity Tracking

Nenhuma violação constitucional. Sem módulo, arquivo de produção, abstração compartilhada,
dependência, migração, permissão ou rota nova. A seção fica vazia por decisão.

## Riscos e mitigação

| Risco | Mitigação |
|---|---|
| Testes existentes de Ajustes assumirem a ordem antiga | Atualizar apenas asserções de posição; manter todas as verificações de conteúdo e adicionar a ordem nova |
| Cabeçalho virar “cartão” visual e competir com os itens | `Text` puro, `labelLarge`/`onSurfaceVariant`, sem `Card`/`clickable`; teste de ausência de clique |
| Ordem quebrar com fonte 200% ou largura compacta | Teste em C/M/E e com `fontScale`; rolagem vertical já existente |
| Aparência perder destaque ao sair de “primeiro cartão” | Mantê-la no topo, como primeiro cabeçalho de grupo, com cartão "Esquema de cores" coberto por teste |
| Texto informativo ser movido para fora do grupo | Teste de que ele é o último nó do grupo, após os avisos |
| Reagrupamento prender o foco ou pular o botão de exportar do Diagnóstico | T017 percorre todos os cartões e o botão por Tab/D-pad, confirma foco visível e ausência de armadilha |
| Diagnóstico ser tratado como cartão navegável | Manter a ação de exportar e o teste de callback existente |
