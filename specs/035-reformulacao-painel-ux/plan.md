# Implementation Plan: Reformulação visual e funcional da tela Painel

**Branch**: `035-reformulacao-painel-ux` | **Date**: 2026-12-22 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/035-reformulacao-painel-ux/spec.md`

## Summary

Refatorar a tela Painel para uma organização visual moderna, com card principal da coleção, indicadores rápidos, últimas aquisições com fotografias reais, resumo financeiro reorganizado e estatísticas. A implementação deve reutilizar os dados e cálculos existentes, sem migração de banco.

## Technical Context

**Language/Version**: Kotlin, Jetpack Compose

**Primary Dependencies**: Jetpack Compose Material 3, Hilt, Room, Coil, Coroutines/Flow

**Storage**: Room (SQLite) local

**Testing**: JUnit, Compose UI Test, Room tests

**Target Platform**: Android (smartphones, tablets, dobráveis)

**Project Type**: mobile-app

**Performance Goals**: abertura de listas < 1 s; busca < 300 ms (metas provisórias)

**Constraints**: offline-first, acessibilidade, temas claro/escuro, responsividade

**Scale/Scope**: até 10.000 exemplares e 50.000 fotografias

## Constitution Check

- Art. I: sem migração destrutiva; reutiliza consultas existentes.
- Art. II: regra de negócio permanece no repositório/domínio.
- Art. IV: interface em pt-BR, acessibilidade e alvos de toque.
- Art. V: testes existentes preservados.
- Art. VII: adaptação por WindowSizeClass.
- Art. VI: funcionamento offline mantido.

Gates: aprovados.

## Project Structure

### Documentation (this feature)

```text
specs/035-reformulacao-painel-ux/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
└── tasks.md
```

### Source Code (repository root)

```text
app/src/main/java/br/com/diecastcollector/feature/dashboard/
├── DashboardScreen.kt
└── DashboardViewModel.kt
core/data/src/main/kotlin/br/com/diecastcollector/data/repository/
└── DashboardRepositoryImpl.kt
core/data/src/main/kotlin/br/com/diecastcollector/data/db/dao/
└── DashboardDao.kt
core/domain/src/main/kotlin/br/com/diecastcollector/domain/model/
└── DashboardModels.kt
```

**Structure Decision**: Reutilizar a estrutura existente do módulo dashboard e dos módulos core/data e core/domain. Não criar novos módulos.

## Complexity Tracking

Nenhuma violação identificada.
