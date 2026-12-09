# Data Model: Reorganização da tela Ajustes

**Fase**: 1 (`/speckit-plan`) | **Data**: 2026-12-08
**Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md) · [research.md](./research.md)

Esta feature **não cria dado persistido**. As entidades abaixo são de apresentação e
existem para tornar a ordem e a preservação verificáveis por teste.

---

## 1. Grupo de Ajustes

| Campo | Tipo | Regra |
|---|---|---|
| `id` | `DADOS_BACKUP`, `ORGANIZACAO`, `IMPORTACAO_RELATORIOS`, `AJUDA_PRIVACIDADE` | fixo e único |
| `titulo` | texto pt-BR | literal da spec; semântica de cabeçalho |
| `ordem` | inteiro 1–4 | ordem fixa na composição |
| `cartoes` | lista ordenada de Cartão de Ajustes | ver seção 2 |

**Invariantes**

- Os quatro grupos aparecem exatamente uma vez, na ordem acima.
- O título não é clicável, não é cartão e não abre destino.
- O título de grupo é anunciado como cabeçalho de seção pelo leitor de tela.

**Fora dos grupos**: a seção de tema aparece uma única vez, antes do grupo 1, com
**cabeçalho de grupo "Aparência"** (ícone e acento próprios, emenda de 2026-12-09) e o
cartão **"Esquema de cores"** logo abaixo, com as mesmas opções de tema.

---

## 2. Cartão de Ajustes

| Campo | Tipo | Regra |
|---|---|---|
| `titulo` | texto pt-BR | preservado do produto atual |
| `descricao` | texto pt-BR | preservado; não é resumido |
| `acao` | callback | mesmo callback/destino de hoje |
| `tipo` | `NAVEGAVEL` ou `CONTEUDO` | ver abaixo |
| `condicao` | opcional | somente para avisos condicionais |

**Tipos**

- `NAVEGAVEL`: dispara navegação ao toque. Membros: Ajuda e Manual, Lembrete de backup,
  Localizações, Backup e restauração, Relatórios, Importar planilha, Dados da coleção,
  Sobre o app, Política de privacidade (9).
- `CONTEUDO`: não navega; mantém ações internas. Membros: Esquema de cores (seleção de
tema, na seção "Aparência") e Diagnóstico (exportação).

**Invariantes**

- Cada cartão tem alvo de toque de pelo menos 48 dp.
- Nenhum cartão é perdido, duplicado ou reordenado dentro do grupo além do definido.
- O texto do cartão não muda nesta feature.

---

## 3. Bloco informativo

| Campo | Tipo | Regra |
|---|---|---|
| `texto` | recurso de string existente | integral, sem resumo |
| `interativo` | booleano | sempre `false` |
| `posicao` | após avisos condicionais do grupo 1 | último elemento do grupo |

**Invariantes**

- O texto é exatamente o de `backup_promise_shared`, sem alteração de pontuação ou sentido.
- Não é botão, cartão nem alvo de toque.
- Quebra linha automaticamente e acompanha a largura de leitura da coluna.

---

## 4. Aviso condicional

| Aviso | Condição de exibição | Posição |
|---|---|---|
| Backup pendente (`BackupWarningCard`) | lembrete habilitado e vencido/nunca feito | após os 3 cartões do grupo 1 |
| Restauração incompleta (`PhotoMissingCard`) | `PhotoIntegrity.missing > 0` | após os 3 cartões do grupo 1 |

**Invariantes**

- A ordem relativa entre os avisos é a atual: backup pendente antes de fotos ausentes.
- Quando ausentes, não deixam espaço vazio nem alteram a ordem dos cartões.
- O texto informativo continua depois deles.

---

## 5. Ordem canônica da tela

```text
Aparência (cabeçalho de grupo)
  Esquema de cores (cartão: Sistema, Claro, Escuro)
Dados e backup
  Backup e restauração
  Lembrete de backup
  Dados da coleção
  [aviso de backup pendente?]
  [aviso de restauração incompleta?]
  texto informativo
Organização da coleção
  Localizações
Importação e relatórios
  Importar planilha
  Relatórios
Ajuda, privacidade e informações
  Diagnóstico
  Ajuda e Manual
  Política de privacidade
  Sobre o app
```

Esta sequência é a fonte única para os testes de ordem (R-07).
