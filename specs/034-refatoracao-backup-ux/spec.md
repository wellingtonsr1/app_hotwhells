# 034 — Refatoração UX/UI de Backup e restauração

## Objetivo
Organizar a tela em: cabeçalho, aviso compacto, cartões **Backup manual**, **Backup automático**
e **Últimas operações**. Preservar todas as funcionalidades, validações, relatórios, o formato
do pacote e o agendamento existente.

## Requisitos principais
- Aviso compacto com **Saiba mais sobre o backup**; o diálogo mantém todas as orientações.
- Backup manual com **Criar backup** (coral, primário) e **Restaurar backup** (contornado).
- Backup automático com interruptor no cabeçalho, estado Ativo/Inativo e linhas selecionáveis
  para **Pasta de destino**, **Frequência** e **Cópias armazenadas**.
- Últimas operações com último backup e última restauração, estados vazios sem dados fictícios
  e detalhes em seções (informações gerais, conteúdo, validação, informações técnicas e
  comparação antes/depois).
- Último backup e última restauração persistidos em `SharedPreferences` fora do banco e do
  pacote (`RecentOperationsStore`), gravados pelos workers somente quando a operação conclui.
- Modal de restauração mantém o resumo, os detalhes expansíveis e o botão **Reabrir o app**.

## Documentação
Manual capítulo 29 atualizado para a nova organização da tela.
