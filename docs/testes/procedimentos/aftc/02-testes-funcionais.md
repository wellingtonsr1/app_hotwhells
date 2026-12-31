# Etapa 2 — Testes funcionais

Objetivo: provar o comportamento real da feature além do caminho feliz, prioritariamente com testes automatizados existentes e ambiente isolado.

## Abrangência

Quando aplicável à feature: cadastro; consulta; edição; exclusão; cancelamento; confirmação; filtros; ordenação; pesquisa; navegação; ações individuais; ações em lote; estados da entidade; transições de estado; validações; mensagens; operações repetidas; persistência após fechar/reabrir o app; comportamento sem dados; grande volume de dados; falhas durante operações.

- Avaliar sistematicamente combinações relevantes de entrada × estado × ação.
- Cobrir também fluxos de erro, cancelamentos, limites, estados vazios/inconsistentes e dados inválidos.
- Se o número de combinações tornar a execução integral inviável, registrar a limitação e a estratégia de cobertura adotada. **Não declarar cobertura completa.**
- Usar dados fictícios e ambientes isolados (emulador/dispositivo de teste do projeto — ex.: `diecast_test`, bancos descartáveis, seeds de teste). Nunca dados reais.

## Execução

1. **Verificar estado e registros** — `RETOMADA.md` primeiro, depois `PROGRESSO.md`, matriz e problemas.
2. **Antes de operação demorada** — registrar o cenário em execução e atualizar estado para `EM EXECUÇÃO`.
3. **Priorizar** — suíte automatizada existente relevante (unitária/dados/VM, instrumentada); depois execução manual/exploratória só para o que não houver evidência.
4. **Registrar evidência** — comando e resultado (log/saída) ou captura com identificador `EV-NNN` em `EVIDENCIAS.md` e pasta `evidencias/` do diretório da auditoria.
5. **Registrar cada cenário** — resultado obtido, estado padronizado, problema relacionado e data. Estado só vira `APROVADO` com evidência de execução.
6. **Registrar problemas imediatamente** em `PROBLEMAS.md` com todos os campos obrigatórios.
7. **Salvar incrementalmente** após cada grupo de testes, cenário relevante, problema ou antes de interrupção.

## Reprovação, bloqueio e não aplicável

- Resultado diferente do esperado → `REPROVADO` + problema com passos de reprodução.
- Teste inviável ou inseguro → `BLOQUEADO` com motivo e o que falta para desbloquear.
- Cenário que perdeu sentido na feature → `NÃO APLICÁVEL` com justificativa.
- Não executado → `NÃO EXECUTADO`.
- Interrompido → não aprovar; registrar checkpoint.

## Encerramento da etapa

1. Salvar todos os registros e evidências.
2. Atualizar `RETOMADA.md` com último teste concluído e próximo teste.
3. Apresentar resumo (executados, aprovados, reprovados, bloqueados, não executados, problemas novos).
4. **Aguardar autorização explícita** para a Etapa 3.
