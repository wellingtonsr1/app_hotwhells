# Contrato de UI: grupos da tela Ajustes

**Feature**: 018-reorganizar-ajustes | **Data**: 2026-12-08
**Referências**: [spec.md](../spec.md) · [data-model.md](../data-model.md)

Contrato verificável por testes de UI. Não descreve implementação interna além do necessário
para asserção.

---

## 1. Estrutura e ordem

Ao abrir Ajustes, a árvore de composição deve conter, nesta ordem:

1. Título da tela "Ajustes".
2. Cartão "Aparência" (sem título de grupo).
3. Cabeçalho "Dados e backup".
4. Cartões "Backup e restauração", "Lembrete de backup", "Dados da coleção".
5. Avisos condicionais, quando visíveis: "Backup completo pendente" e "Restauração incompleta".
6. Texto informativo de armazenamento local/backup automático.
7. Cabeçalho "Organização da coleção".
8. Cartão "Localizações".
9. Cabeçalho "Importação e relatórios".
10. Cartões "Importar planilha", "Relatórios".
11. Cabeçalho "Ajuda, privacidade e informações".
12. Cartões "Diagnóstico", "Ajuda e Manual", "Política de privacidade", "Sobre o app".

---

## 2. Semântica dos cabeçalhos

| Item | Regra |
|---|---|
| Papel | `heading()` no nó de texto do título |
| Clique | nenhum `clickable`/`onClick` no título |
| Ordem de leitura | igual à ordem visual |
| Texto | literal, sem abreviação |

Teste: `onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))` deve conter
exatamente os quatro títulos, na ordem.

---

## 3. Preservação de textos

| Elemento | Texto esperado |
|---|---|
| Título do grupo 1 | "Dados e backup" |
| Título do grupo 2 | "Organização da coleção" |
| Título do grupo 3 | "Importação e relatórios" |
| Título do grupo 4 | "Ajuda, privacidade e informações" |
| Bloco informativo | conteúdo integral de `backup_promise_shared` |
| Descrições dos cartões | inalteradas em relação ao produto atual |

Teste: comparar com os recursos de string, sem duplicar o texto em código de produção.

---

## 4. Matriz de ações (inalteradas)

| Cartão | Ação esperada |
|---|---|
| Backup e restauração | `onBackup` |
| Lembrete de backup | abre diálogo; intervalo chama `onIntervalChange`; "Fazer backup agora" chama `onBackup` |
| Dados da coleção | `onDataControl` |
| Localizações | `onLocations` |
| Importar planilha | `onImport` |
| Relatórios | `onReports` |
| Diagnóstico | exporta via `onExportDiagnostics` (sem navegação) |
| Ajuda e Manual | `onHelp` |
| Política de privacidade | `onPrivacy` |
| Sobre o app | `onAbout` |
| Aparência | seleciona tema via `onAppearanceChange` (sem navegação) |

Teste: tocar em cada cartão e verificar o callback correspondente, um por um.

---

## 5. Layout e responsividade

| Classe | Regra |
|---|---|
| Compacta (411 dp) | uma coluna; todos os grupos presentes; rolagem vertical |
| Média (700 dp) | uma coluna com largura de leitura limitada; sem rolagem horizontal |
| Expandida (1000 dp) | mesma estrutura, largura de leitura limitada; sem cartões esticados |
| Paisagem | rolagem vertical; nada cortado ou sobreposto |

Teste: `SettingsResponsiveTest` + asserções de ordem nas classes compacta e média; fonte do
sistema em 200% sem truncamento de títulos/descrições.

---

## 6. Tema e contraste

| Item | Regra |
|---|---|
| Claro | títulos e texto informativo com contraste ≥ 4,5:1 |
| Escuro | idem |
| Cor dos títulos | `onSurfaceVariant` (discreto, distinto do título do cartão) |

Teste: helper de contraste já usado em Ajustes; inspeção visual registrada nas capturas.

---

## 7. Foco e teclado/D-pad

| Item | Regra |
|---|---|
| Ordem de foco | igual à ordem visual da seção 1, incluindo as opções de tema |
| Títulos de grupo | não recebem foco |
| Botão de exportar do Diagnóstico | alcançável por Tab/D-pad e acionável |
| Indicador de foco | visível nos temas claro e escuro |
| Armadilhas | nenhuma; ao fechar o diálogo do lembrete, o foco volta ao cartão de origem |

Sequência esperada (cartões e controles):

```text
Aparência (opções de tema) → Backup e restauração → Lembrete de backup →
Dados da coleção → Localizações → Importar planilha → Relatórios →
Exportar diagnóstico → Ajuda e Manual → Política de privacidade → Sobre o app
```

Teste: `SettingsKeyboardFocusDeviceTest`, no app real, com eventos de tecla do sistema;
`heading()` cobre a navegação por cabeçalhos no leitor de tela, não substitui esta
verificação.

## 8. Linguagem visual (emenda de 2026-12-08)

| Item | Regra |
|---|---|
| Grupo | um `Card` com linhas separadas por `HorizontalDivider` |
| Cabeçalho | ícone + texto no acento do grupo; `heading()`, sem clique e sem foco |
| Acento | por grupo e por tema, contraste ≥ 4,5:1 sobre o fundo |
| Ícones de linha | decorativos; 24 dp; `onSurfaceVariant` |
| Chevron | só em linhas que navegam; ausente no Lembrete (diálogo) e no Diagnóstico |
| Alvo | linha inteira clicável, altura mínima 56 dp |
