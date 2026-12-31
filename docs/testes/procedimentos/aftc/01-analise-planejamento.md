# Etapa 1 — Análise e planejamento

Objetivo: entender a feature, o que deve ser provado e a matriz completa de testes, sem executar testes de comportamento.

## Atividades

1. **Identificar a SPEC e a feature** — número, nome, caminho da spec/plano/tarefas/contratos e requisitos aplicáveis (FR, NFR, critérios de aceite, histórico de decisões). Sem SPEC: usar nome da funcionalidade e telas/módulos envolvidos.
2. **Analisar requisitos e critérios de aceite** — listar requisitos verificáveis com identificador e fonte; não inventar requisito.
3. **Analisar a implementação existente** — telas, componentes, ViewModels, regras de negócio, repositórios, DAOs/entidades, navegação e dependências. Ler apenas trechos necessários.
4. **Identificar persistência** — tabelas, campos, índices, chaves estrangeiras, transações, migrações e compatibilidade com dados antigos.
5. **Identificar integrações** — features que consomem ou produzem dados da feature, efeitos colaterais e telas afetadas.
6. **Mapear fluxos** — principal, alternativos, erro, cancelamento, repetição, estados vazios, dados inválidos, limites, combinações, estados inconsistentes, interrupções, retomadas, integrações, regressões, interface e acessibilidade.
7. **Identificar riscos de regressão** — módulos vizinhos e testes existentes que precisam ser aproveitados ou reexecutados.
8. **Verificar testes existentes e cobertura** — classes, casos, lacunas e testes que podem ser reutilizados como evidência.
9. **Verificar ambiente e isolamento** — emulador/dispositivo de teste, banco de teste, dados fictícios e comandos de execução.
10. **Elaborar a matriz completa** — cada cenário com identificador único (`T<fff>-NNN`, conforme convenção em `README.md`) e todos os campos de `modelos/MATRIZ-TESTES.md`.
11. **Registrar problema estático** — divergências documento × código entram em `PROBLEMAS.md`; severidade inicial pode mudar com execução.
12. **Preparar arquivos de controle** — copiar modelos para o diretório da auditoria; preencher `RETOMADA.md` e `PROGRESSO.md` com a versão do procedimento AFTC em vigor.

## Cobertura mínima da matriz

Fluxo principal; fluxos alternativos; fluxos de erro; cancelamentos; operações repetidas; estados vazios; dados inválidos; limites mínimos e máximos; combinações de opções; estados inconsistentes; interrupções e retomadas; integrações; regressões; interface e acessibilidade.

## Encerramento da etapa

1. Salvar todos os registros: `PROGRESSO.md`, `MATRIZ-TESTES.md`, `EVIDENCIAS.md`, `PROBLEMAS.md`, `RETOMADA.md` e relatório da etapa (somente se previsto na auditoria ou solicitado pelo responsável).
2. Atualizar o checkpoint em `RETOMADA.md`.
3. Apresentar resumo objetivo, problemas identificados e próxima etapa.
4. **Aguardar autorização explícita** para executar a Etapa 2.

## Saída esperada

- Matriz completa de testes com requisitos e critérios rastreáveis.
- Lista preliminar de problemas e riscos de regressão.
- Plano de ambiente isolado e de execução por etapas.
