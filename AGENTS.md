# Política Global de Eficiência e Economia de Tokens

Estas regras são obrigatórias para todas as execuções de agentes de IA neste projeto.

## 1. Gerenciamento de contexto
- Trabalhe exclusivamente com o contexto necessário para a tarefa atual.
- Evite carregar arquivos, documentos e históricos sem relevância direta.
- Consulte primeiro índices, resumos, registros de decisões e referências existentes.
- Leia somente os arquivos e trechos necessários.
- Não releia documentos já analisados, salvo quando houver necessidade técnica.

## 2. Eliminação de redundâncias
- Não repita diagnósticos, análises, pesquisas ou verificações já concluídas.
- Reutilize resultados anteriores que continuem válidos.
- Preserve decisões aprovadas e não solicite novamente informações já documentadas.
- Antes de iniciar uma nova análise, verifique o trabalho já realizado.

## 3. Otimização das operações
- Agrupe operações relacionadas sempre que isso reduzir chamadas desnecessárias ao modelo.
- Evite executar comandos, pesquisas e inspeções redundantes.
- Prefira consultas direcionadas a varreduras completas do projeto.
- Não produza relatórios extensos quando um resultado objetivo for suficiente.

## 4. Uso eficiente dos modelos
- Utilize modelos e níveis de raciocínio compatíveis com a complexidade da tarefa.
- Reserve modelos mais avançados para decisões arquiteturais, segurança, problemas complexos e tarefas críticas.
- Utilize configurações econômicas para tarefas simples e repetitivas, quando disponíveis.
- Não acione agentes paralelos sem benefício técnico justificável.

## 5. Continuidade do trabalho
- Ao concluir cada etapa, produza um resumo técnico compacto.
- Registre arquivos modificados, decisões tomadas, testes executados e pendências.
- Utilize esses registros para dar continuidade às próximas etapas sem reconstruir todo o contexto.

## 6. Preservação da qualidade
- A economia de tokens nunca deve comprometer qualidade, segurança, integridade, testes, documentação ou rastreabilidade.
- Não omita verificações obrigatórias.
- Não altere requisitos ou decisões aprovadas para reduzir consumo.
- Em caso de conflito entre economia e confiabilidade, priorize a confiabilidade.

## 7. Regra de execução
Antes de cada tarefa:
1. Identifique o objetivo.
2. Consulte o contexto e os registros existentes.
3. Determine os arquivos estritamente necessários.
4. Execute somente as operações pertinentes.
5. Registre os resultados de maneira compacta.

## 8. Economia de tokens no Spec Kit

Estas regras devem ser aplicadas durante todas as etapas do Spec Kit:

1. Não releia integralmente a Constituição, o Documento Mestre ou todas as Specs em cada execução.
2. Consulte primeiro os índices, registros de decisões e documentos de referência.
3. Leia apenas os requisitos e trechos relacionados à especificação atual.
4. Preserve integralmente as decisões aprovadas anteriormente.
5. Não repita perguntas já respondidas e documentadas.
6. Evite reconstruir especificações que já estejam concluídas e aprovadas.
7. Ao atualizar uma Spec, altere somente as partes necessárias, preservando os demais requisitos.
8. Não replique conteúdo entre Constituição, Documento Mestre, Specs e Tasks sem necessidade.
9. Utilize referências cruzadas para evitar duplicação de conteúdo.
10. Mantenha rastreabilidade entre requisitos, especificações, tarefas, implementação e testes.
11. Produza resumos compactos ao concluir cada etapa do Spec Kit.
12. Antes de executar uma nova etapa, verifique o estado atual e identifique o que já foi concluído.

### Regra de qualidade

A economia de tokens não pode reduzir:
- A completude dos requisitos.
- A profundidade da análise técnica.
- A identificação de riscos e dependências.
- A segurança e a conformidade.
- A rastreabilidade.
- A qualidade dos critérios de aceitação.
- A cobertura dos testes.

Em caso de conflito, prevalecem a Constituição, o Documento Mestre, os requisitos aprovados e a qualidade técnica.

Esta política deve ser aplicada continuamente durante todo o desenvolvimento.

## 9. Auditoria Funcional e Técnica Completa (AFTC)

Quando o usuário solicitar uma Auditoria Funcional e Técnica Completa (AFTC), o agente deverá seguir o procedimento permanente documentado em `docs/testes/procedimentos/aftc/README.md`, consultar os registros existentes antes de iniciar ou retomar uma auditoria, salvar checkpoints incrementais e respeitar as autorizações entre etapas. A auditoria não corrige código nem altera dados reais sem autorização explícita.
