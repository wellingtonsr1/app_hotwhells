# Etapa 4 — UX, acessibilidade, regressão e relatório final

Objetivo: verificar interface, responsividade, acessibilidade, regressão e consolidar o relatório final.

## Interface

Consistência visual, alinhamentos, espaçamentos, hierarquia, legibilidade, botões, ícones, mensagens, diálogos, navegação (inclui botão voltar e retorno após cancelar/concluir), estados de carregamento, vazios e de erro, confirmações de operações críticas e prevenção de ações acidentais.

## Responsividade

Smartphones, tablets, retrato, paisagem, dimensões de tela, escala de fontes, rolagem, sobreposição, botões fixos que ocultam conteúdo e acesso ao último item das listas. Conforme os recursos disponíveis, registrar explicitamente cenários não executados.

## Acessibilidade

TalkBack (quando disponível), descrições semânticas, ordem de navegação/foco, contraste, áreas de toque, identificação de títulos, estados dos controles, fontes ampliadas, tema claro e escuro. Não disponível/inviável → `BLOQUEADO` ou `NÃO EXECUTADO` com motivo.

## Desempenho percebido e estabilidade (quando aplicável)

Fluidez de rolagem e transições, feedback imediato em operações pesadas, ausência de travamentos/ANR e comportamento em listas com grande volume de dados.

## Regressão

Verificar se a feature prejudicou funcionalidades existentes. Priorizar módulos diretamente relacionados e ampliar conforme os riscos identificados. Reutilizar testes existentes; não repetir aprovados sem justificativa.

## Consolidação e relatório final

1. Consolidar todos os cenários da matriz com os estados padronizados.
2. Calcular contagens e cobertura conforme as fórmulas de `README.md`; não classificar como aprovado cenário sem evidência suficiente.
3. Consolidar problemas por severidade, estado de correção e revalidação, pendentes e limitações.
4. Preencher `RELATORIO-FINAL.md` com os campos do modelo (identificação, versão da AFTC, SPEC, escopo, ambiente, etapas, contagens, cobertura, problemas, pendentes, limitações, riscos residuais, recomendações e conclusão).
5. Classificação final conforme os critérios objetivos de `README.md`: `APROVADA`, `APROVADA COM RESSALVAS`, `REPROVADA` ou `INCONCLUSIVA`.
6. Salvar todos os registros, atualizar checkpoint e apresentar resumo final.
7. **Aguardar autorização expressa** antes de qualquer correção ou implementação. A auditoria não corrige problemas.

## Responsabilidade

A Etapa 4 encerra a auditoria com o relatório final; correções e revalidações posteriores seguem o `06-revalidacao.md` e novas autorizações.
