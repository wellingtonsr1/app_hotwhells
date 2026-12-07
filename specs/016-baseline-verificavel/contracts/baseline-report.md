# Contrato: relatório de baseline

**Feature**: `016-baseline-verificavel` | **Versão**: 1 | **Data**: 2026-12-07
**Consumidores**: mantenedor e etapas seguintes do plano de evolução
**Fonte de dados**: [data-model.md](../data-model.md) e [research.md](../research.md)

O relatório é uma **subseção Markdown** em `docs/validacao.md`. Não é API, arquivo de máquina nem
formato de exportação do app; o contrato existe para que duas execuções sejam comparáveis e para
que nenhuma falha fique sem nome.

---

## 1. Localização e identidade

- Título: `## Baseline da Etapa 0 — <YYYY-MM-DD HH:MM (fuso)>`
- Subidentificador: `016-<YYYY-MM-DD>-<HHmmss>`
- Cada execução cria uma subseção nova; nenhuma subseção anterior é editada ou removida.
- A subseção MUST vir acompanhada de uma linha com `measuredCommit` e, após o commit,
  `reportCommit` (ou “pendente” até lá).

## 2. Estrutura obrigatória, nesta ordem

```text
## Baseline da Etapa 0 — <data/hora>
<identificador, commits, branch, estado da árvore, status PROVISORIO/DEFINITIVO, data>

### Ambiente
<tabela campo → valor>

### Etapas
<tabela etapa → comando → resultado → duração → log/hash>

### Testes
<tabela módulo → executados → aprovados → falhos → ignorados → duração>
<total>

### Lint
<totais; tabela regra → arquivo → linha → severidade>

### Falhas nomeadas
<tabela módulo → classe → método/iteração → mensagem → classificação → referência>

### Divergência documental (AF-15)
<tabela fonte → declarado → medido → observação>

### Artefatos
<tabela caminho → tipo → bytes → SHA-256>

### Limitações e não executados
<lista: etapa, motivo; itens de comparação; falhas de T501 não reproduzidas>
```

Seções vazias (por exemplo, sem falhas) MUST existir com “Nenhuma falha.” — não podem ser omitidas,
para que ausência seja explícita e comparável.

## 3. Regras de preenchimento

| Campo | Regra |
|---|---|
| `measuredCommit` | Hash completo de `git rev-parse HEAD` no momento da medição |
| `reportCommit` | Hash do commit que adiciona o relatório; “pendente” antes do commit |
| `treeState` | `LIMPA` ou `SUJA`; se suja, listar os arquivos e marcar `PROVISORIO` |
| `status` | `DEFINITIVO` só com árvore limpa, todas as etapas tentadas e resultado definido |
| Etapa | `SUCESSO`, `FALHA`, `SEM_TESTES` ou `NAO_EXECUTADA` + motivo |
| Contagens de teste | Derivadas dos XMLs JUnit, não do console |
| Falha | Uma linha por `classname` + `name` (iteração incluída); nunca agregar por método |
| Lint | Uma linha por `(id, file)`; `line` informativa; ordenar por `id`, depois `file` |
| Artefato | APK e cada log com caminho relativo, bytes e SHA-256 |
| Divergência | Registrar números declarados e medidos; não editar o documento de origem |
| Limitação | Toda etapa `NAO_EXECUTADA`/`SEM_TESTES`; toda falha de T501 não reproduzida |

## 4. Critérios de validade

Um relatório só pode ser aceito se:

1. todos os campos e seções obrigatórios existirem, mesmo vazios;
2. cada etapa tiver `exitCode` real e `outcome` coerente;
3. `passed + failed + skipped = executed` e os totais baterem com a soma dos módulos;
4. toda falha tiver classificação e referência quando pré-existente;
5. todo artefato existir no caminho indicado e o hash conferir;
6. `status = DEFINITIVO` implicar árvore limpa e todas as etapas tentadas; `reportCommit` pode
   estar “pendente” no commit que adiciona o relatório, mas MUST ser preenchido no commit
   documental seguinte;
7. nenhum teste, lint ou etapa tiver sido omitido para produzir um resultado verde.

Falha em qualquer critério invalida o baseline e exige nova execução; não se corrige o número no
texto.

## 5. Comparação entre execuções

- Testes: comparar `executed`, `passed`, `failed`, `skipped` por módulo e o conjunto de falhas por
  `module + className + method`.
- Lint: comparar o conjunto de `(rule, file)`; mudança de linha não é divergência.
- Durações e hashes de artefatos não são comparáveis entre commits diferentes.
- Divergência de reprodutibilidade (mesmo commit, contagens diferentes) MUST ser registrada como
  problema na seção de limitações, nunca normalizada.

## 6. Exemplo mínimo de cabeçalho e falha

```markdown
## Baseline da Etapa 0 — 2026-12-07 14:05 (-03:00)

**Identificador**: `016-2026-12-07-140500`
**Commit medido**: `<hash>`
**Commit do relatório**: pendente
**Branch**: `main`
**Árvore**: LIMPA — **Status**: DEFINITIVO

| Módulo | Classe | Método/iteração | Mensagem | Classificação | Referência |
|---|---|---|---|---|---|
| app | br.com…DataControlRepositoryTest | restauraBancoInvalido | … | PRE_EXISTENTE_PRESENTE | T501 (27/11/2026) |
```

## 7. Fora do contrato

- Formato para consumo automático (JSON/YAML), dashboard, CI ou envio externo.
- Correção de falhas, atualização de README/avaliação, metas de desempenho.
- Qualquer alteração em código, build, testes, dependências ou lint.
