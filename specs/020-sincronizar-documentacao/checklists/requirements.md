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
- Documentos históricos: a reescrita integral (clarificação de 2026-12-09) foi revogada pela FR-021; valem nota de estado atual datada e links, preservando as medições originais.
- Nenhuma clarificação pendente. Sessão de 2026-12-09 definiu: capturas refeitas só para telas que mudaram, relatório em `docs/auditoria-documentacao-<data>.md` e cobertura de toda tela alcançável; a substituição integral do conteúdo histórico foi revogada pela FR-021 (2026-12-10).

## Implementation status (2026-12-10)

- [x] Relatório publicado em [docs/auditoria-documentacao-2026-12-10.md](../../../docs/auditoria-documentacao-2026-12-10.md) e linkado na spec (FR-013).
- [x] Inventário de 30 destinos com capítulo, tópico de ajuda e figuras (FR-001).
- [x] Achados classificados, com evidência e estado final (FR-002, FR-018).
- [x] Índice, matriz e manual descrevem o mesmo conjunto (FR-006).
- [x] Figuras com texto alternativo e sem arquivo ausente (FR-007, FR-008).
- [x] Pacote de ajuda regenerado e conferido por `:app:verifyManualHelp` (FR-009).
- [x] `:tools:manualgen:test`, `:app:assembleDebug` e `:app:assembleRelease` sem falha.
- [x] Conferência visual das 30 telas (FR-020, SC-003): caminhada vazia + semeada no `hw_test`, 37 capturas, 0 imagem quebrada; classe compacta apenas (relatório §3.1).
- [x] FR-021 atendida pela via aprovada: `validacao.md` e `auditoria-geral-2026-12-04.md` receberam a medição vigente no topo; AD-006 e AD-007 encerrados como `histórico`.
- [x] PDF do manual regerado do Markdown com WeasyPrint 70.0 (AD-008, AD-015): 136 páginas, 8.198.749 B.
- [x] Capítulos alterados e amostra reproduzidos no app (T024): 11 capítulos, com a divergência de mensagem do capítulo 8 corrigida (AD-015); capturas em `docs/capturas-t024/` e tabela na §3.4 do relatório.
- [x] Estados de carregando e erro catalogados nas 30 telas (T005): matriz na §3.5 do relatório, spinner do Painel e validação do cadastro capturados em `docs/capturas-t024/`.
- [x] Testes instrumentados de ajuda e de telas (FR-009, T029 e T036): 66 testes, 0 falhas em `hw_test` (API 36).
