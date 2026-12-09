# Research: Reorganização da tela Ajustes em grupos funcionais

**Fase**: 0 (`/speckit-plan`) | **Data**: 2026-12-08
**Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md)

Cada decisão abaixo registra o que **já existe** no repositório (verificado no código) e o
que será reutilizado, para reduzir intervenção e risco de regressão.

---

### R-01 — Cabeçalho de seção: texto semântico, não cartão

**Decisão**: criar um composable privado `SettingsSectionHeader(title: String)` em
`SettingsScreen.kt`, usando `Text` com `MaterialTheme.typography.labelLarge` e
`color = onSurfaceVariant`, mais `Modifier.semantics { heading() }`.

**Rationale**: `heading()` é o mecanismo do Compose/TalkBack para navegação por cabeçalhos;
`labelLarge` fica abaixo de `titleMedium` (título do cartão), preservando a hierarquia pedida
na spec. Não usa `Card`, `Surface` clicável nem `SettingsRow`, então o título não se
confunde com item de navegação.

**Alternativas consideradas**: `titleSmall` (concorre com o título do cartão);
`ListItem`/`SettingsRow` desabilitado (aparência de cartão); `Text` sem semântica (não
atende à clarificação de 2026-12-08).

---

### R-02 — Marcação de agrupamento na composição

**Decisão**: quatro chamadas explícitas de `SettingsSectionHeader` envolvendo os cartões na
ordem da spec. Os títulos são recursos novos em `strings.xml` com os textos literais:
"Dados e backup", "Organização da coleção", "Importação e relatórios" e "Ajuda, privacidade
e informações".

**Rationale**: a tela já é uma `FormColumn` estática; uma lista de dados com `when` por grupo
adicionaria indireção para 11 elementos. Chamadas explícitas mantêm a leitura direta e o
`@Preview`/teste simples.

**Alternativas consideradas**: lista `data class Section(title, items)` + `forEach` (mais
abstração e lambdas de callback sem ganho); `stickyHeader` (a tela não é `LazyColumn`).

---

### R-03 — Aparência no topo, sem título próprio *(superada pela emenda de 2026-12-09)*

> **Estado**: não vale mais. Desde a emenda de 2026-12-09 a seção tem cabeçalho de grupo
> "Aparência" (ícone e acento próprios) e o cartão se chama "Esquema de cores". A decisão
> continua registrada abaixo como histórico.

**Decisão**: manter `AppearanceSection` como primeira composição depois do cabeçalho da
tela, antes de "Dados e backup", sem `SettingsSectionHeader`.

**Rationale**: clarificação de 2026-12-08 — o cartão já se chama "Aparência"; um título
duplicaria o texto e criaria um grupo de um item. A posição no topo preserva o destaque
atual e não interfere na ordem dos quatro grupos.

**Alternativas consideradas**: título "Aparência" (duplicação); grupo "Preferências" (novo
conceito fora da spec). A duplicação deixou de existir quando o cartão passou a se chamar
"Esquema de cores" (emenda de 2026-12-09).

---

### R-04 — Avisos condicionais no fim do grupo de backup

**Decisão**: `BackupWarningCard` (quando o lembrete está vencido) e `PhotoMissingCard`
(quando há foto ausente) ficam **depois** dos três cartões de "Dados e backup" e **antes**
do texto informativo.

**Rationale**: clarificação de 2026-12-08. Mantém intacta a ordem verificável dos três
cartões, preserva os avisos dentro do contexto de backup e deixa o texto como fecho do
grupo. O comportamento condicional (`reminder.isOverdue`, `integrity.missing > 0`) não muda.

**Alternativas consideradas**: antes do cartão de backup (quebra a ordem especificada);
topo do grupo (empurra o conteúdo e separa o aviso do cartão que o origina).

---

### R-05 — Sem ícones novos

**Decisão**: não adicionar ícones aos cartões nesta entrega.

**Rationale**: o `SettingsRow` atual é título + descrição, sem ícone; a spec condiciona
ícones a "quando aplicável" e proíbe redesenhar os cartões. Introduzir ícones seria mudança
visual não solicitada e exigiria novos recursos/verificação de contraste.

**Alternativas consideradas**: ícones por grupo (mudança de identidade); ícone em cada
cartão (altera o padrão atual e os testes de captura).

---

### R-06 — Textos preservados, apenas títulos novos

**Decisão**: nenhuma string existente de cartão, descrição, aviso ou bloco informativo é
alterada. São adicionados somente os quatro títulos de grupo.

**Rationale**: FR-013 da spec e proibição de alterar conteúdo. A string
`backup_promise_shared` continua sendo o bloco informativo, mantendo a fonte única adotada
na spec 017. "Ajuda e Manual" conserva a descrição completa com "— funciona offline".

**Alternativas consideradas**: encurtar descrições para uniformizar (viola FR-013).

---

### R-07 — Como testar a ordem sem fragilidade

**Decisão**: teste **instrumentado** coleta os nós de texto visíveis na ordem de composição
(`onAllNodes(hasText(...))` com `useUnmergedTree = true` quando necessário) e compara com a
sequência esperada; cada cartão tem seu callback verificado individualmente. Nada é validado
por coordenada de tela. A suíte JVM do app não usa Compose UI Test, então a ordem não pode
ser provada em teste local.

**Rationale**: coordenadas variam com fonte e classe de janela; a ordem semântica é o que a
spec exige. Callbacks individuais provam que a reorganização não trocou destinos.

**Alternativas consideradas**: `assertIsDisplayed` em sequência sem ordem (não prova ordem);
captura de tela comparada pixel a pixel (frágil e não cobre semântica).

---

### R-08 — Responsividade e acessibilidade verificadas nas classes existentes

**Decisão**: usar `SettingsResponsiveTest` + `WindowSizeRule` para C (411 dp), M (700 dp) e
E (1000 dp), e acrescentar ao teste novo: semântica de `heading` nos quatro títulos, ordem
na classe compacta e média, e ausência de clique no título. Fonte 200% é coberta pelo teste
de largura já existente; contraste reaproveita o helper de contraste usado em Ajustes.

**Rationale**: atende V.10/VII.14 sem inventar infraestrutura; `WindowSizeRule` é o padrão
do projeto e mede a classe pelo provider de produção.

**Alternativas consideradas**: emulador redimensionado por `wm size` (mais lento, já usado
em capturas); teste apenas em compacta (viola V.10).

---

### R-09 — Foco visível e teclado/D-pad explícitos

**Decisão**: novo teste instrumentado `SettingsFocusDeviceTest` percorre a tela com
`performKeyInput { pressKey(Key.Tab) }` (e D-pad equivalente) e usa `assertIsFocused()` para
provar a ordem: Aparência → Backup e restauração → Lembrete de backup → Dados da coleção →
Localizações → Importar planilha → Relatórios → botão de exportar do Diagnóstico → Ajuda e
Manual → Política de privacidade → Sobre o app. Também confere que os títulos de grupo não
recebem foco, que o indicador aparece nos dois temas e que fechar o diálogo do lembrete
devolve o foco ao cartão de origem.

**Rationale**: a Constituição IV.6 exige foco visível e navegação por D-pad/teclado externo.
`heading()` resolve a navegação por cabeçalhos no TalkBack, mas **não** garante ordem de foco
nem foco visível. Sem esse teste, o reagrupamento pode deixar um cartão inalcançável ou
prender o foco sem que nenhum teste falhe.

**Alternativas consideradas**: depender apenas de TalkBack (não cobre teclado/D-pad);
inspeção manual isolada (não reprodutível); teste de ordem visual sem foco (não atende IV.6).

---

### R-10 — Emenda visual: cartão único, ícones e chevrons (2026-12-08)

**Decisão**: substituir os cartões soltos por um cartão por grupo, com divisórias, ícone e
acento de cor no cabeçalho, e chevron nas linhas que navegam. Revisa R-01 (cabeçalho deixa
de ser só texto neutro) e R-05 (passam a existir ícones novos).

**Rationale**: reduz o ruído de 11 cartões flutuantes, dá affordance às linhas e mantém a
cor como reforço — o ícone e o texto identificam o grupo mesmo sem cor.

**Restrições**: acentos medidos nos dois temas (≥ 4,5:1, ver `docs/validacao.md`); ícones
decorativos (`contentDescription = null`); títulos continuam `heading()` e sem foco;
Diagnóstico, avisos e Aparência preservados.

## Pontos em aberto

Nenhum. As decisões de produto foram fechadas na spec; as de execução, acima.
