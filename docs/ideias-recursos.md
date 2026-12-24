# Ideias de recursos — Diecast Collector

**Data:** 24/12/2026
**Estado de referência:** 35 specs entregues, auditoria de 22/12/2026 (nota 7,9/10).
**Regra do app:** offline-first, sem conta e sem permissão `INTERNET`. Toda ideia aqui
mantém essa regra.

Este documento é uma lista de oportunidades, não uma especificação aprovada. Cada ideia
precisa de spec própria (`specify` → `plan` → `tasks`) antes de ir para o código.

## Resumo

| # | Ideia | Valor | Esforço | Observação |
|---|---|---|---|---|
| 1 | Widget na tela inicial | Alto | Médio | Não existe widget hoje. |
| 2 | Compartilhar a ficha do exemplar | Alto | Baixo/Médio | Exporta PDF de relatórios; ficha individual não. |
| 3 | «Faltam N» com atalho para desejos | Médio | Baixo | Depende de decisão nova (ver spec 025). |
| 4 | Importar desejos e coleções por CSV/XLSX | Médio | Médio | Importação atual cobre exemplares. |
| 5 | Gráficos de evolução no Financeiro | Médio | Médio | Gastos por período e calendário já existem. |
| 6 | Modo vitrine / apresentação | Médio | Baixo | Só leitura das fotos. |
| 7 | Empréstimo e reserva pessoal | Médio | Baixo/Médio | Reserva só existe em negociação. |
| 8 | Preço de mercado visto na rua | Alto | Baixo | Guarda preço e loja para consulta. |
| 9 | Alerta de duplicidade no cadastro | Médio | Baixo | Relatório de duplicatas já existe. |
| 10 | Moeda estrangeira com câmbio manual | Alto | Médio | Impacto para quem importa. |
| 11 | Metas de coleção | Médio | Baixo | Percentual da série já existe. |
| 12 | Modo «feira» / lista de compras | Médio | Baixo | Filtro simples dos desejos. |

Prioridade sugerida: **8**, **6** e **2** primeiro (baixo esforço, uso frequente).
**10** é o de maior impacto para quem compra do exterior. **1** é o mais chamativo, mas
exige mais estrutura.

---

## 1. Widget na tela inicial

- **Problema:** ver o resumo da coleção exige abrir o app.
- **Proposta:** widget com total de exemplares, investido e valor estimado, lidos do
  Room. Atualiza ao abrir o app ou em segundo plano.
- **Valor:** alto — consulta rápida sem abrir o app.
- **Esforço:** médio — precisa de novo componente (Glance ou App Widget), provedor e
  atualização.
- **Riscos:** manter o widget sincronizado com o banco sem custo de bateria.

## 2. Compartilhar a ficha do exemplar

- **Problema:** mostrar um exemplar para outra pessoa exige foto solta ou captura de tela.
- **Proposta:** botão «Compartilhar» que gera imagem ou PDF da ficha (fotos, dados,
  condição, valor e QR de identificação) e abre o seletor do Android.
- **Valor:** alto — útil em trocas, vendas e grupos de colecionadores.
- **Esforço:** baixo/médio — o app já gera PDF em relatórios e etiquetas.
- **Riscos:** expor dados financeiros por engano; pedir confirmação do que entra na ficha.

## 3. «Faltam N» com atalho para a lista de desejos

- **Problema:** a spec 031 mostra o que está completo e incompleto, mas não leva o modelo
  faltante para a lista de desejos.
- **Proposta:** na série ou coleção, listar os modelos que faltam e permitir enviar um
  deles direto para a lista de desejos.
- **Valor:** médio — fecha o ciclo entre relatório e planejamento de compra.
- **Esforço:** baixo.
- **Riscos:** a spec 025 registra a decisão de que «lista de desejos não é item previsto de
  coleção». Precisa de decisão nova; os relatórios existentes não mudam.

## 4. Importar desejos e coleções por CSV/XLSX

- **Problema:** quem mantém planilhas de desejos ou coleções precisa cadastrar à mão.
- **Proposta:** estender a importação CSV/XLSX atual para lista de desejos e coleções.
- **Valor:** médio — facilita migrar de planilhas.
- **Esforço:** médio — novos mapeamentos de coluna, validação e testes.
- **Riscos:** nomes ambíguos de fabricante e modelo; usar as mesmas sugestões do cadastro.

## 5. Gráficos de evolução no Financeiro

- **Problema:** o Financeiro mostra o retrato atual (investido, estimado, diferença) e
  gastos por período, mas não mostra a evolução ao longo do tempo.
- **Proposta:** gráfico de evolução do investido e do estimado por mês, a partir das
  aquisições e avaliações já registradas.
- **Valor:** médio — mostra a evolução da coleção sem cadastro extra.
- **Esforço:** médio — cálculo histórico e desenho simples no Compose.
- **Riscos:** leitura em coleções grandes; aplicar a paginação já existente.

## 6. Modo vitrine / apresentação

- **Problema:** mostrar a coleção a alguém exige navegar tela a tela.
- **Proposta:** tela cheia com as fotos dos exemplares em sequência, em modo só leitura.
- **Valor:** médio — bom para exibir a coleção e gravar vídeo.
- **Esforço:** baixo — usa as fotos que já existem.
- **Riscos:** manter a tela ligada; respeitar o tema e a fonte escolhidos.

## 7. Empréstimo e reserva pessoal

- **Problema:** o status «reservado» só existe dentro de negociação. Não há como registrar
  que um exemplar está emprestado a alguém.
- **Proposta:** registrar empréstimo (pessoa, data, prazo) e mostrar aviso de atraso.
- **Valor:** médio — útil para quem troca ou empresta peças.
- **Esforço:** baixo/médio — novo estado ou campo no exemplar e no histórico.
- **Riscos:** não confundir com a reserva de negociação; manter a exclusão bloqueada
  enquanto houver empréstimo ativo.

## 8. Preço de mercado visto na rua

- **Problema:** durante uma compra, o colecionador vê preços em lojas ou feiras e não tem
  onde registrar para comparar.
- **Proposta:** registrar «vi por R$ X em tal loja, data» em um modelo ou variante, e
  comparar com o valor estimado.
- **Valor:** alto — ajuda a decidir a compra na hora.
- **Esforço:** baixo — novo registro local com data, valor e lugar.
- **Riscos:** não misturar com avaliação do exemplar; o preço visto é referência externa.

## 9. Alerta de duplicidade no cadastro

- **Problema:** o relatório de duplicatas existe, mas o aviso não aparece na hora de
  cadastrar.
- **Proposta:** ao salvar um exemplar de variante que já existe, mostrar quantos existem,
  com condição e localização, e deixar continuar ou cancelar.
- **Valor:** médio — evita cadastro repetido por engano.
- **Esforço:** baixo — a consulta de duplicatas já existe.
- **Riscos:** o alerta não pode atrapalhar o cadastro rápido de vários exemplares iguais.

## 10. Moeda estrangeira com câmbio manual

- **Problema:** compras em dólar ou euro não têm onde registrar a moeda nem a taxa.
- **Proposta:** aceitar valor em outra moeda com taxa de câmbio informada por você, guardar
  a moeda de origem e converter para reais nos totais.
- **Valor:** alto — para quem compra do exterior.
- **Esforço:** médio — mudança no modelo de dados, formatação e relatórios.
- **Riscos:** migração de banco; manter os totais em reais para não quebrar relatórios.

## 11. Metas de coleção

- **Problema:** o percentual da série já aparece, mas não há meta nem prazo.
- **Proposta:** definir meta por série ou coleção (ex.: «completar a série X até
  dezembro») com barra de progresso e prazo.
- **Valor:** médio — dá objetivo ao colecionador.
- **Esforço:** baixo — o percentual já é calculado.
- **Riscos:** não alterar os relatórios de composição existentes.

## 12. Modo «feira» / lista de compras

- **Problema:** numa feira de trocas, abrir o app e filtrar desejos exige vários toques.
- **Proposta:** tela simples com os desejos em aberto, prioridade e valor máximo, em lista
  curta para consulta rápida.
- **Valor:** médio — agiliza a decisão na feira.
- **Esforço:** baixo — é um filtro dos desejos já existentes.
- **Riscos:** manter atualização instantânea ao marcar «Comprei».

---

## Próximos passos

1. Escolher uma ideia e rodar o `speckit-specify`.
2. Antes, resolver as pendências de qualidade: erro de lint em `BackupViewModel.kt:217`,
   README com a chave de assinatura errada e `docs/continua.md` desatualizado.
3. A ideia 3 exige decisão explícita sobre a regra da spec 025.
