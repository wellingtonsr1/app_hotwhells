# Specification Quality Checklist: Navegação inteligente do Manual Completo

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-03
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

- A seção **1. Análise obrigatória do sistema existente** nomeia componentes e arquivos por exigência explícita do pedido; os requisitos (FR/NFR) e os critérios de sucesso permanecem focados em comportamento e resultado, sem prescrever linguagem, biblioteca ou estrutura de código.
- Nenhum marcador [NEEDS CLARIFICATION] foi necessário: as escolhas de escopo (painel de sumário, «Início» = página inicial da central, progresso por posição, retomada explícita) estão registradas em **D-01 a D-07** e nas **Assumptions**.
- Pontos para o `/speckit-plan` confirmar (não bloqueiam G1): formato exato do resumo de seções no manifest gerado; estratégia de medição da gravação da última posição; tratamento visual do estado desabilitado de anterior/próximo.
- Invariantes que a implementação deve provar: hash da fonte do manual inalterado; cobertura tela → capítulo idêntica ao baseline; nenhum teste removido ou afrouxado; nenhuma tela, rota ou permissão de negócio alterada.

## Implementation status (2026-12-04)

Atualizado depois da implementação e das medições; só entra como concluído o que tem evidência
registrada em `tasks.md`, `quickstart.md` ou nos relatórios de teste.

| Item | Situação | Evidência |
|---|---|---|
| Sumário hierárquico com 9 grupos, 35 capítulos e seções, aberto em um toque | Atendido | `HelpTocTest` (4 testes), rodada `t1073` |
| Salto para capítulo e para seção, com o item atual destacado | Atendido | `HelpTocTest.selecionarSecaoDoCapituloAtualFechaOPainelERolaAteEla` e `selecionarOutroCapituloAbreOCapituloEFechaOPainel` |
| Anterior/próximo sempre visíveis, desabilitados nas bordas | Atendido | `HelpSequentialTest` (3 testes) |
| «Início» em um toque e retorno à origem da ajuda contextual | Atendido | `HelpSequentialTest.primeiroCapituloNaoTemAnteriorEInicioVoltaACentral`, `HelpContextualReturnTest` |
| Posição, seção atual e progresso | Atendido | `HelpTocTest`, faixa confirmada no roteiro `T062` em seis configurações |
| Retomada após processo encerrado e posição inválida | Atendido | `force-stop` + «Continuar leitura» no emulador (`build-logs/t062-retomada.txt`); `HelpLastPositionTest`; regra de posição inválida em `HelpNavigationTest.validacao descarta topico removido e seção removida` |
| Ajuda contextual: mesmas telas, sem capítulo histórico, retorno à origem | Atendido | `HelpContextualCoverageTest` (30 rotas, 0 coberturas, sem duplicidade), `HelpContextualTest` |
| Classes compacta/média/expandida, paisagem, tema escuro, fonte 200% | Atendido no emulador | Roteiro `T062` em `quickstart.md` §8.3, com capturas em `build-logs/t062-*` |
| TalkBack e D-pad | Parcial | Semântica coberta por `HelpAccessibilityTest`; D-pad com foco visível no roteiro. **Anúncios do TalkBack não foram ouvidos** (emulador sem áudio) e a ativação por Enter não foi exercitada |
| Hash da fonte e integridade do pacote | Atendido | T059 (`590697d7…` igual ao baseline), `:app:verifyManualHelp` verde |
| Sem alteração de esquema, migração, permissão, `applicationId`, nome ou telas de negócio | Atendido | T061 (`git diff` revisado) |
| Regressão e tempos medidos | Parcial | Regressão completa em `tasks.md` (T060) com falhas pré-existentes registradas; latência medida no emulador ficou **acima de 300 ms** nas três medidas, então NFR-2001/SC-2011 fica **não confirmado** até aparelho físico |

**Riscos e pendências**: (1) medição de latência em aparelho físico; (2) auditoria dos anúncios do
TalkBack em modo de voz; (3) a central em janela média/expandida é lista-detalhe e o leitor dessa
lista não tem botão de sumário — o painel lateral só existe no leitor aberto por rota (ajuda
contextual), o que o roteiro documenta.
