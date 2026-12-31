# Revalidação de correções

Objetivo: verificar se um problema registrado foi resolvido, com esforço direcionado, sem repetir toda a auditoria.

## Procedimento

1. Consultar `PROBLEMAS.md` e identificar os problemas a revalidar (por comando do usuário ou lista de abertos).
2. Identificar arquivos alterados desde a auditoria/correção (`git diff`, `git log`, hash registrado em `RETOMADA.md`).
3. Verificar se a alteração atende ao resultado esperado do problema.
4. Reexecutar os testes relacionados (cenários marcados em `PROBLEMAS.md` → «teste relacionado»).
5. Executar testes de regressão diretamente relacionados à correção.
6. Verificar efeitos colaterais e cenários vizinhos.
7. Registrar novas evidências (`EV-NNN`) em `EVIDENCIAS.md` e na pasta `evidencias/`.
8. Atualizar o problema: estado da correção, estado da revalidação e `Data de correção` / `Data de revalidação`. Se resolvido, atualizar o cenário na matriz (ex.: `REPROVADO` → `APROVADO`) **preservando o histórico** da falha e da evidência anterior (acrescentar a nova evidência e a data de revalidação sem apagar as originais).
9. Atualizar `PROGRESSO.md` e `RETOMADA.md`.

## Regras

- Não considerar resolvido só porque houve alteração no código; exige evidência de execução.
- Não repetir a auditoria inteira quando a revalidação direcionada for suficiente.
- Revalidação ainda é auditoria: não corrigir código, requisitos, specs ou Constituição sem autorização explícita.
- Usar ambiente isolado e dados fictícios.
- Problema reaberto volta a `ABERTO`/`EM CORREÇÃO` conforme o caso e o cenário impactado volta a `NECESSITA REVALIDAÇÃO` ou `REPROVADO`.
- Registrar no `RELATORIO-FINAL.md` (adendo) ou gerar novo relatório quando o usuário pedir «Gere o relatório final».
