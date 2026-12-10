# Research: Auditoria e sincronização da documentação e do manual

**Fase**: 0 (`/speckit-plan`) | **Data**: 2026-12-09
**Contexto**: [spec.md](./spec.md) · [plan.md](./plan.md)

Cada decisão registra o que **já existe** no repositório e o que será reutilizado, para
reduzir risco e não criar uma segunda fonte de verdade.

---

### R-01 — O manual é a fonte única da ajuda; não editar o pacote gerado

**Decisão**: toda correção de ajuda contextual começa em
`docs/manual/MANUAL_USUARIO_COMPLETO.md` e é propagada por `:app:generateManualHelp`.
Nenhum arquivo em `app/build/generated/manual/` é editado à mão ou versionado.

**Rationale**: o ADR-007 e a spec 012 estabelecem que o app não mantém segunda versão do
conteúdo (FR-1011/D-02). O pacote é gerado no build a partir do Markdown e o app lê
`manual/manifest.json`. Editar o JSON gerado criaria divergência que o build acusa e que a
próxima geração apagaria.

**Alternativas consideradas**: editar o JSON gerado (artefato efêmero e não versionado);
criar capítulos de ajuda em Kotlin (segunda fonte, proibida); manter cópia em `assets/`
versionada (reintroduz o artefato que envelhece).

---

### R-02 — Inventário de telas vem da navegação, não de uma lista manual

**Decisão**: gerar a lista de destinos com `:app:manualRoutes`, que extrai os padrões de rota
de `AppNavHost.kt`, e cruzar com a `MATRIZ_COBERTURA.md`. Telas novas ou reorganizadas que
não estiverem na matriz entram como achado de ausência.

**Rationale**: a task já existe (T1016) exatamente para impedir cópia paralela da navegação.
Uma lista digitada à mão volta a envelhecer na próxima tela. A central de ajuda é excluída da
lista por decisão do próprio gerador, pois é o veículo, não um destino documentado.

**Alternativas consideradas**: percorrer o app e montar a lista manualmente (útil como
conferência, mas não como fonte); manter a matriz como fonte primária (ela é consequência,
não origem).

---

### R-03 — Marcação do manual preservada ao corrigir capítulos

**Decisão**: manter os comentários HTML de marcação (`tela`, `cobre`, `assunto`, `historico`,
`elementos`) em cada capítulo e ajustar somente o texto e as relações que mudaram. A
marcação continua sendo a ligação verificável entre capítulo e tela.

**Rationale**: o gerador usa essa marcação para montar índice, ajuda contextual por rota e
ajuda rápida por campo. Remover ou renomear uma marcação quebra a resolução de ajuda mesmo
que o texto esteja correto. O build falha com capítulo e linha quando a marcação é inválida.

**Alternativas consideradas**: reescrever capítulos do zero (perde a ligação e aumenta o
risco de o gerador rejeitar); mover a relação capítulo↔tela para um arquivo separado
(segunda fonte de verdade).

---

### R-04 — Capturas: refazer só o que mudou e validar o restante

**Decisão**: manter capturas cuja tela não mudou, após conferência contra a versão auditada;
refazer somente as de telas alteradas, com dados de exemplo e o tema real do app. Toda
imagem recebe texto alternativo que descreve a ação ou o estado mostrado.

**Rationale**: clarificação de 2026-12-09. Refazer 69 capturas sem necessidade aumenta o
esforço e o risco de introduzir imagens divergentes; manter uma captura antiga de tela
alterada viola FR-007. A distinção é registrada no relatório por captura.

**Alternativas consideradas**: refazer todas (custo alto, ganho pequeno); marcar todas como
ilustrativas (não atende à exigência de correspondência com a interface atual).

---

### R-05 — Documentos históricos reescritos, sem duplicação

**Decisão**: reescrever `docs/auditoria-geral-2026-12-04.md`, `docs/validacao.md` e demais
documentos de estado para descrever o aplicativo atual, substituindo o conteúdo anterior.
Cada documento mantém ligação com as specs e decisões de governança que explicam o estado
atual, para preservar rastreabilidade sem manter versões antigas lado a lado.

**Rationale**: clarificação de 2026-12-09 (substituição integral). A rastreabilidade exigida
pela Constituição (G3–G6) continua no histórico de specs e no relatório novo; o documento
antigo deixa de afirmar um estado que não existe.

**Alternativas consideradas**: preservar achados antigos com status (rejeitada pelo usuário);
criar novo documento ao lado do antigo (duas versões conflitantes).

**Estado em 2026-12-10 — R-05 suspensa**: a substituição integral não foi executada. Os dois
documentos são, em boa parte, medições que exigem reexecução (suíte instrumentada, lint,
abertura fria, macrobenchmark, 200%, TalkBack, SC-011 com usuários) e a baseline de `e925c98`
seria perdida. A proposta de mudança de decisão está na
[spec](./spec.md#proposta-de-mudança-de-decisão--2026-12-10-fr-021) e aguarda aprovação;
enquanto isso, AD-006 e AD-007 seguem pendentes.

---

### R-06 — Ajuda contextual coberta por tela alcançável, com decisão explícita de ausência

**Decisão**: cada destino do inventário deve resolver para um tópico via `HelpResolver` ou
ter uma decisão registrada de que não se aplica. Telas de detalhe, formulários e subfluxos
seguem a mesma regra. Elementos citados nos tópicos são conferidos contra os rótulos reais.

**Rationale**: clarificação de 2026-12-09 e FR-010. `HelpTopBarAction` se omite quando o
resolvedor devolve `null`; sem registro, a ausência do botão é indistinguível de esquecimento.
O contrato da spec 012 já define a resolução pelo padrão de rota.

**Alternativas consideradas**: exigir tópico para toda tela, inclusive centrais e telas
técnicas (gera conteúdo artificial); aceitar ausência sem registro (impede auditoria).

---

### R-07 — Evidência por reprodução + verificação automatizada

**Decisão**: cada achado cita a evidência usada (tela observada, captura, teste, trecho de
código ou documento). A conclusão da entrega exige `:tools:manualgen:test`,
`:app:verifyManualHelp`, testes instrumentados das telas/ajuda afetadas e build debug/release.
Limitações de cobertura são registradas, não convertidas em aprovação.

**Rationale**: V.1 e V.4 da Constituição; FR-014 e FR-020. A verificação do pacote compara
hash da fonte e commit, então uma edição de manual sem regeneração falha o build. Testes
instrumentados comprovam que a ajuda resolve e que os textos continuam acessíveis.

**Alternativas consideradas**: validação só visual (não reproduzível); confiar apenas no
build (não prova que o texto corresponde à tela).

---

### R-08 — Relatório datado em `docs/`, ligado à spec

**Decisão**: criar `docs/auditoria-documentacao-2026-12-09.md` (data da execução) com escopo,
fontes, inventário, achados, correções, evidências, pendências e limitações. A spec 020 aponta
para o arquivo; o relatório aponta para specs e capítulos, sem copiar o manual.

**Rationale**: clarificação de 2026-12-09 e FR-013. `docs/` é onde a documentação vigente é
consultada; a data no nome evita sobrescrever auditorias futuras e preserva o histórico de
auditorias como registros datados.

**Alternativas consideradas**: relatório só na pasta da spec (menos visível para quem consulta
a documentação); resumo na spec + completo em `docs/` (duplicação desnecessária).

---

### R-09 — Nenhuma alteração de comportamento nesta feature

**Decisão**: não alterar telas, navegação, banco, preferências, permissões ou dependências.
Lacunas de produto encontradas na auditoria são registradas como pendências separadas, com
impacto e condição de conclusão, em vez de corrigidas silenciosamente.

**Rationale**: o escopo da spec é documental. A Constituição proíbe implementar fora do
escopo e exige aprovação para mudança de requisito. Corrigir produto durante uma auditoria
misturaria evidência com intervenção e invalidaria a própria auditoria.

**Alternativas consideradas**: corrigir pequenas divergências de UI durante a auditoria
(mistura escopos e exige nova verificação de interface); ignorar lacunas (esconde dívida).
