# Specification Quality Checklist: Auditoria e sincronização da documentação e do manual

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-09
**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- Escopo explicitamente documental: a spec não altera comportamento do aplicativo e registra lacunas de produto como pendências separadas.
- Documentos históricos são **reescritos** para o estado atual (clarificação de 2026-12-09), mantendo ligação com as specs que sustentam o texto novo.
- **Em revisão (2026-12-10)**: proposta de manter os dois documentos de medição com nota de estado atual, em vez de reescrever; aguarda aprovação (ver `spec.md`, “Proposta de mudança de decisão”).
- Nenhuma clarificação pendente. Sessão de 2026-12-09 definiu: documentos históricos reescritos, capturas refeitas só para telas que mudaram, relatório em `docs/auditoria-documentacao-<data>.md`, cobertura de toda tela alcançável e substituição integral do conteúdo histórico.

## Implementation status (2026-12-10)

- [x] Relatório publicado em [docs/auditoria-documentacao-2026-12-10.md](../../../docs/auditoria-documentacao-2026-12-10.md) e linkado na spec (FR-013).
- [x] Inventário de 30 destinos com capítulo, tópico de ajuda e figuras (FR-001).
- [x] Achados classificados, com evidência e estado final (FR-002, FR-018).
- [x] Índice, matriz e manual descrevem o mesmo conjunto (FR-006).
- [x] Figuras com texto alternativo e sem arquivo ausente (FR-007, FR-008).
- [x] Pacote de ajuda regenerado e conferido por `:app:verifyManualHelp` (FR-009).
- [x] `:tools:manualgen:test`, `:app:assembleDebug` e `:app:assembleRelease` sem falha.
- [x] Conferência visual das 30 telas (FR-020, SC-003): caminhada vazia + semeada no `hw_test`, 37 capturas, 0 imagem quebrada; classe compacta apenas (relatório §3.1).
- [ ] Substituição integral dos documentos históricos (FR-021) — AD-006 e AD-007 pendentes; os arquivos receberam nota de estado atual e há proposta de mudança de decisão registrada na spec.
- [x] PDF do manual regerado do Markdown com WeasyPrint 70.0 (AD-008): 136 páginas, 8.052.242 B.
- [x] Testes instrumentados de ajuda e de telas (FR-009, T029 e T036): 66 testes, 0 falhas em `hw_test` (API 36).
