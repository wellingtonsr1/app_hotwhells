# Implementation Plan: Modo vitrine / apresentação

**Branch**: `036-modo-vitrine` | **Date**: 2026-12-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/036-modo-vitrine/spec.md`

## Summary

Criar uma tela de vitrine em tela cheia, somente leitura, que mostra a foto principal dos exemplares possuídos em sequência, aberta pelo detalhe de uma coleção ou pelo Catálogo. A sequência avança a cada 4 segundos, com toque para avançar, deslizar para voltar, pausa, legenda que pode ser ocultada e saída. A tela mantém o aparelho ligado enquanto está ativa, oculta as barras do sistema, segue o tema e a fonte do sistema e pausa/retoma em interrupções. Não há migração de banco nem dependência nova: a vitrine só lê exemplares e fotos já existentes.

## Technical Context

**Language/Version**: Kotlin, Jetpack Compose

**Primary Dependencies**: Jetpack Compose Material 3, Hilt, Room, Coil, Coroutines/Flow, Navigation Compose, Lifecycle (`LocalLifecycleOwner`), AndroidX Core (controle de barras do sistema)

**Storage**: Room (SQLite) local, somente leitura para esta feature; caminhos de foto relativos a `filesDir`

**Testing**: JUnit + Robolectric (unitários de ViewModel/regras), Room em memória (consultas), Compose UI Test instrumentado (fluxo e acessibilidade)

**Target Platform**: Android (smartphones, tablets, dobráveis)

**Project Type**: mobile-app

**Performance Goals**: primeira foto em menos de 1 s com cache quente; troca de foto em até 0,5 s; nenhuma consulta por exemplar (uma consulta por escopo)

**Constraints**: offline-first; somente leitura; sem permissão nova; sem migração; tema claro/escuro/sistema; fonte do sistema até 200%; Imersivo com Voltar funcional; barras e tela ligada restauradas ao sair

**Scale/Scope**: até 10.000 exemplares e 50.000 fotografias; uma tela nova, uma rota, dois pontos de entrada, uma consulta por escopo

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Art. I (integridade dos dados)**: nenhuma escrita, nenhuma migração, nenhum dado novo persistido. A feature só lê exemplares e fotos existentes. Passa.
- **Art. II (modularidade)**: leitura via repositório e consulta; regra de navegação (avançar, voltar, ciclo) em helper puro no domínio, testável sem interface. Passa.
- **Art. III (segurança e privacidade)**: sem rede, sem permissão nova, sem dados pessoais em tela; a legenda exclui valores, localização e notas. Passa.
- **Art. IV (interface e acessibilidade)**: pt-BR, alvos de toque ≥ 48 dp, descrições para leitor de tela, tema e fonte do sistema respeitados, sem dependência só de cor. Passa.
- **Art. V (testes)**: testes de regra, de consulta e de fluxo; nenhum teste existente alterado sem necessidade. Passa.
- **Art. VI (offline-first)**: funciona sem internet; regras atuais do app preservadas. Passa.
- **Art. VII (responsividade)**: foto com ajuste proporcional e legenda/controles que se adaptam a largura e fonte; sem corte em 200%. Passa.

Gates: aprovados. Reavaliados depois da Phase 1: sem violações.

## Project Structure

### Documentation (this feature)

```text
specs/036-modo-vitrine/
├── plan.md              # Este arquivo
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/
│   └── ui-contract.md   # Phase 1
├── checklists/
│   └── requirements.md
├── spec.md
└── tasks.md             # Phase 2 (/speckit-tasks — não criado aqui)
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/
├── navigation/AppNavHost.kt                      # rota Showcase + 2 pontos de entrada
├── feature/showcase/
│   ├── ShowcaseScreen.kt                         # tela cheia, imersiva, gestos e controles
│   ├── ShowcaseViewModel.kt                      # estado, avanço automático, pausa, ciclo
│   └── ShowcaseTags.kt                           # marcas de teste
├── feature/organization/CollectionDetailScreen.kt  # ação «Vitrine» no cabeçalho
└── feature/catalog/CatalogScreen.kt              # item «Vitrine» no menu de três pontos

app/src/main/res/values/strings.xml               # strings pt-BR da vitrine

core/domain/src/main/kotlin/br/com/diecastcollector/domain/
├── model/ShowcaseModels.kt                       # ShowcaseScope, ShowcaseItem, ShowcasePager
└── repository/ShowcaseRepository.kt              # contrato de leitura (Flow)

core/data/src/main/kotlin/br/com/diecastcollector/data/
├── db/dao/ShowcaseDao.kt                         # 2 consultas: acervo e coleção
└── repository/ShowcaseRepositoryImpl.kt          # liga DAO ao contrato do domínio

app/src/test/java/br/com/diecastcollector/feature/showcase/   # ViewModel e regras
app/src/androidTest/java/br/com/diecastcollector/feature/showcase/  # fluxo Compose
core/data/src/test/kotlin/br/com/diecastcollector/data/repository/  # consultas Room
docs/manual/MANUAL_USUARIO_COMPLETO.md            # seção da vitrine
```

**Structure Decision**: Seguir a estrutura já existente por feature no `:app`, domínio e dados nos módulos `:core:domain` e `:core:data`. Não criar módulo novo nem tabela nova.

## Complexity Tracking

Nenhuma violação identificada.
