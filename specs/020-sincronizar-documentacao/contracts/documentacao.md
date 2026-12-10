# Contrato — Artefatos da auditoria e da sincronização documental

**Feature**: `020-sincronizar-documentacao` · **Consumidores**: mantenedores, revisores de
documentação, `:tools:manualgen` e `:app:verifyManualHelp`.

Este contrato define **o que cada artefato deve conter** para ser considerado sincronizado.
Os contratos já existentes continuam valendo e não são duplicados aqui:

- Marcação da fonte do manual: [`specs/012-manual-no-app/contracts/source-markup.md`](../../012-manual-no-app/contracts/source-markup.md)
- Pacote de ajuda gerado: [`specs/012-manual-no-app/contracts/manual-package.md`](../../012-manual-no-app/contracts/manual-package.md)
- Matriz de cobertura: [`specs/002-manual-usuario/contracts/coverage-contract.md`](../../002-manual-usuario/contracts/coverage-contract.md)
- Superfície de ajuda no app: [`specs/012-manual-no-app/contracts/help-ui.md`](../../012-manual-no-app/contracts/help-ui.md)

---

## 1. Relatório de auditoria

**Arquivo**: `docs/auditoria-documentacao-<YYYY-MM-DD>.md`
**Obrigatório**: sim (FR-013). A spec 020 linka o arquivo; o arquivo linka a spec.

### 1.1 Cabeçalho

```markdown
# Auditoria da documentação — <data>

**Versão auditada**: <versionName> (versionCode <n>) · commit <hash>
**Escopo**: <telas, fluxos e fontes percorridos>
**Fora de escopo**: <o que não foi auditado>
**Cobertura**: <n> de <total> telas alcançáveis verificadas
**Limitações**: <telas ou comportamentos não reproduzidos>
```

### 1.2 Seções obrigatórias, nesta ordem

1. **Resumo** — achados por classificação e por estado final, em números.
2. **Método e evidências** — como cada tela foi confrontada, ferramentas e comandos usados.
3. **Inventário de telas** — uma linha por tela alcançável, com capítulo, tópico de ajuda e
   captura correspondentes.
4. **Achados** — tabela com `ID`, tela/fluxo, fonte, classificação, impacto, evidência e
   estado final.
5. **Correções realizadas** — por arquivo/capítulo, com o que mudou e a evidência da correção.
6. **Documentos históricos reescritos** — lista de arquivos substituídos e link para as specs
   que sustentam o novo texto.
7. **Capturas** — mantidas validadas, refeitas e removidas, com motivo.
8. **Pendências** — achados não corrigidos, com motivo, impacto, responsável e condição de
   conclusão.
9. **Limitações de cobertura** — o que não foi verificado e por quê.
10. **Conclusão** — o que está sincronizado, o que permanece pendente, sem declarar concluído
    o que não foi verificado.

### 1.3 Regras

- Nenhum achado sem classificação, evidência e estado final (FR-002, FR-018).
- Nenhuma tela alcançável omitida do inventário (FR-001).
- Nenhuma tela não verificada marcada como conforme (FR-014, SC-010).
- Números do resumo conferem com as tabelas; divergência é erro do relatório.
- Relatório não copia o manual: referencia capítulo e âncora (FR-015).

---

## 2. Manual do usuário

**Arquivo**: `docs/manual/MANUAL_USUARIO_COMPLETO.md` — fonte única da ajuda.

### 2.1 Estrutura por capítulo

Cada capítulo mantém o bloco de marcação exigido pelo contrato da spec 012 e as seções
usadas pelo manual atual (`Finalidade`, `Como acessar`, `Identificação visual`,
`Elementos da tela`, `Como utilizar`, `Exemplos`, `Regras e validações`,
`Mensagens e situações especiais`, `Dicas`, `Problemas comuns`).

### 2.2 Regras de sincronização

1. Título do capítulo e nomes de ações coincidem com o app (FR-004).
2. Todo elemento interativo da tela aparece na tabela «Elementos da tela» com o rótulo
   exibido; elemento citado no texto existe na tela.
3. Estados vazio, carregando e erro têm descrição quando visíveis ao usuário.
4. Mensagens citadas existem em `strings.xml` ou são descritas como exemplo sem aspas de
   citação literal.
5. Passos descritos são reproduzíveis na versão auditada (FR-020).
6. A marcação `tela`/`cobre`/`assunto`/`historico`/`elementos` permanece válida; a geração
   falha com capítulo e linha quando não for.
7. Capturas seguem o contrato da seção 4.

---

## 3. Índice e matriz

**Arquivos**: `docs/manual/INDICE_FUNCIONALIDADES.md` e
`docs/manual/MATRIZ_COBERTURA.md`.

- Toda funcionalidade do manual tem entrada no índice e vice-versa; nenhuma entrada órfã
  (FR-006, SC-004).
- A matriz segue o contrato da spec 002, com uma linha por destino de `AppNavHost.kt`,
  funcionalidade transversal e entidade exigida.
- Tela nova ou reorganizada entra na matriz com `Status`, `Evidência` e `Observação`
  preenchidos; `AUSENTE` e `PARCIAL` exigem motivo.
- A contagem de elementos da matriz bate com a tabela do capítulo.

---

## 4. Capturas de tela

**Diretório**: `docs/manual/capturas/`

| Situação | Ação | Registro |
|---|---|---|
| Tela inalterada e captura correspondente | manter | `mantida_validada` |
| Tela alterada | refazer | `refeita` + motivo |
| Captura de tela removida do app | remover do manual e do diretório | `removida` + motivo |

- Toda imagem tem texto alternativo que descreve a ação ou o estado mostrado (FR-008,
  SC-007).
- Capturas usam dados de exemplo; nenhum dado pessoal ou de coleção real.
- Captura refeita é gerada na versão auditada, com o tema real do app.

---

## 5. Ajuda contextual

**Fonte**: capítulo do manual · **Entrega**: pacote gerado por `:app:generateManualHelp`.

- Cada tela alcançável resolve para um tópico por `HelpResolver`, ou tem decisão registrada
  de `nao_aplicavel` (FR-010).
- Elementos citados no tópico existem na tela com o mesmo rótulo (FR-009).
- Correção de texto de ajuda é feita no manual; o pacote é regenerado e conferido por
  `:app:verifyManualHelp` (R-01).
- Ajuda rápida por campo usa identificadores estáveis e rótulos da tabela de elementos;
  identificador usado no código e ausente no pacote é divergência (contrato da spec 012).

---

## 6. Documentos históricos e técnicos

**Alvos**: `docs/auditoria-geral-2026-12-04.md`, `docs/validacao.md`,
`docs/avaliacao-app.md`, `docs/operacao.md`, `docs/matriz-sc-testes.md`, ADRs e specs
anteriores.

- O documento descreve o estado atual, sem manter narrativa antiga concorrente (FR-021).
  **Em revisão (2026-12-10)**: para documentos cujo valor principal é a medição, a proposta é
  manter o texto original com nota de estado atual datada e links; depende de aprovação
  registrada na spec.
- Cada afirmação relevante aponta para a spec, ADR ou teste que a sustenta (FR-015).
- Decisão de arquitetura registrada em ADR não é reescrita: ADR é registro histórico da
  decisão. Se a decisão mudou, um novo ADR é criado; o antigo permanece.
- Requisito aprovado em spec não muda por correção documental; mudança exige governança
  (FR-012).
- Specs concluídas têm status atualizado (`Implementado`, data) sem reescrever o histórico
  de decisões.

---

## 7. Critérios de aceite do contrato

- [x] Relatório cobre 100% das telas alcançáveis (30 de 30 por rota, capítulo, tópico e figura)
      e registra a conferência por captura (caminhada vazia + semeada no `hw_test`, 37 PNGs).
- [x] Todo achado tem evidência e estado final (12 achados, 0 sem classificação).
- [x] Manual, índice e matriz descrevem o mesmo conjunto de funcionalidades (0 órfão).
- [x] Toda captura de tela alterada foi refeita e tem texto alternativo (68 imagens, 0 sem `alt`).
- [x] Toda tela alcançável tem tópico de ajuda ou decisão de ausência (capítulo 7 excluído por decisão).
- [x] `:tools:manualgen:test` e `:app:verifyManualHelp` passam; os testes instrumentados de
      ajuda e das telas alteradas passam (66 testes, 0 falhas, `hw_test` API 36).
- [ ] Documentos históricos descrevem o estado atual e linkam suas fontes — parcial: nota de
      estado atual em `validacao.md`, `avaliacao-app.md` e `auditoria-geral-2026-12-04.md`;
      reescrita integral pendente e com proposta de mudança de decisão (AD-006 e AD-007).
- [x] Nenhum requisito aprovado foi alterado sem registro de governança.
