# Procedimento permanente — Auditoria Funcional e Técnica Completa (AFTC)

Documento de entrada do procedimento AFTC do Diecast Collector. Aplica-se a qualquer feature, SPEC ou conjunto de funcionalidades. **Não executa auditorias**: define como planejar, executar, registrar, retomar, revalidar e relatar.

- **Versão:** 1.1 · **Última atualização:** 2026-12-30 · **Responsável:** Engenharia / QA

## Quando usar

Quando o responsável solicitar uma AFTC (por exemplo: «Execute a AFTC da SPEC 040.» ou «Execute a AFTC da funcionalidade de exportação de relatórios.»).

## Estrutura do procedimento

| Arquivo | Conteúdo |
|---|---|
| `01-analise-planejamento.md` | Etapa 1 — análise de requisitos, implementação, fluxos, riscos e matriz completa |
| `02-testes-funcionais.md` | Etapa 2 — testes funcionais de todos os fluxos relevantes |
| `03-integridade-integracao.md` | Etapa 3 — dados, transações, migrações e integrações |
| `04-ux-acessibilidade-regressao.md` | Etapa 4 — interface, responsividade, acessibilidade, regressão e relatório final |
| `05-retomada.md` | Retomada segura após interrupção |
| `06-revalidacao.md` | Revalidação direcionada após correções |
| `modelos/` | Modelos reutilizáveis dos arquivos de controle (sem dados de feature) |

Os modelos ficam em [`modelos/`](modelos/) e são copiados para o diretório de cada auditoria.

## Diretório de cada auditoria

```text
docs/testes/auditorias/<identificador-da-feature>/
├── PROGRESSO.md
├── MATRIZ-TESTES.md
├── EVIDENCIAS.md
├── PROBLEMAS.md
├── RETOMADA.md
└── RELATORIO-FINAL.md
```

- Identificador: `NNN-nome-curto` (ex.: `039-integracoes-anuncios-negociacoes`) ou `nome-curto` quando não houver SPEC.
- Evidências (capturas, logs, saídas) ficam em subpastas do próprio diretório da auditoria.
- O diretório `docs/testes/auditorias/` guarda o índice das auditorias.

## Quatro etapas e autorização explícita

1. Análise e planejamento.
2. Testes funcionais.
3. Integridade e integração.
4. UX, acessibilidade, regressão e relatório final.

Ao concluir cada etapa: salvar todos os registros, atualizar o checkpoint, apresentar resumo e problemas, informar a próxima etapa e **aguardar autorização explícita**. A autorização de uma etapa não autoriza as seguintes.

## Estados padronizados dos testes

`PENDENTE`, `EM EXECUÇÃO`, `APROVADO`, `REPROVADO`, `BLOQUEADO`, `NÃO APLICÁVEL`, `NÃO EXECUTADO`, `NECESSITA REVALIDAÇÃO`.

- Só há `APROVADO` com evidência de execução registrada.
- `NÃO EXECUTADO` e `BLOQUEADO` não podem ser classificados como aprovados.
- Teste interrompido não é aprovado.
- Teste impactado por alteração de código volta a `NECESSITA REVALIDAÇÃO`.

## Severidades e prioridades dos problemas

A auditoria não corrige código; identifica, documenta e apresenta.

| Severidade | Critério objetivo |
|---|---|
| `Crítica` | Perda/corrupção de dados, crash bloqueante no fluxo principal, falha grave de segurança ou inviabilidade de uso da feature |
| `Alta` | Funcionalidade importante quebrada ou incorreta sem contorno seguro, regressão relevante ou quebra de requisito essencial |
| `Média` | Comportamento incorreto parcial com contorno viável, falha de validação secundária, inconsistência de UX ou acessibilidade relevante |
| `Baixa` | Defeito cosmético, texto/alinhamento menor ou melhoria sem impacto funcional relevante |

- **Escala de prioridade:** `P0` (imediata / bloqueia liberação), `P1` (alta / próximo ciclo), `P2` (normal / planejável), `P3` (baixa / oportunidade).

## Identificadores e arquivos de evidência

- **Cenário da matriz:** `T<fff>-NNN` — `<fff>` = número da SPEC com 3 dígitos (ex.: `T040-001`) ou sigla curta de 3–4 letras sem SPEC (ex.: `TEXP-001`).
- **Evidência:** `EV-NNN` em `EVIDENCIAS.md`; arquivos salvos em `evidencias/EV-NNN-<descricao-curta>.<ext>`.
- **Problema:** `P-NNN` em `PROBLEMAS.md`.

## Critérios de cobertura e classificação final

- `Total aplicável = Total − NÃO APLICÁVEL`
- `Cobertura de execução = (APROVADO + REPROVADO) ÷ Total aplicável`
- `Taxa de aprovação = APROVADO ÷ Total aplicável`
- **Cenário obrigatório:** vinculado a requisito funcional/critério de aceite essencial, regra de negócio ou integridade de dados (salvo justificativa explícita em contrário).

| Classificação | Critério objetivo |
|---|---|
| `APROVADA` | 100% dos cenários obrigatórios `APROVADO` com evidência; zero problemas `Crítica` ou `Alta` abertos/revalidados com falha |
| `APROVADA COM RESSALVAS` | Cenários obrigatórios aprovados; zero `Crítica` abertos; há problemas `Média`/`Baixa` abertos, `Alta` com contorno aceito e documentado, ou cenários não obrigatórios `BLOQUEADO`/`NÃO EXECUTADO` |
| `REPROVADA` | Há problema `Crítica` aberto, ou `Alta` sem contorno aceito, ou cenário obrigatório `REPROVADO` |
| `INCONCLUSIVA` | Sem prova suficiente para aprovar ou reprovar (cenários obrigatórios `BLOQUEADO`, `NÃO EXECUTADO` ou `NECESSITA REVALIDAÇÃO` sem reprovação crítica confirmada) |

## Registro incremental obrigatório

Salvar após cada grupo de testes, ao identificar problema, ao concluir cenário relevante, antes de operação demorada, antes de interrupção, ao finalizar etapa e antes de pedir autorização. Nunca esperar o fim da auditoria para gravar.

## Comandos padronizados

| Objetivo | Comando |
|---|---|
| Iniciar auditoria | `Execute a AFTC da SPEC 040.` |
| Retomar auditoria | `Retome a AFTC da SPEC 040 do último checkpoint salvo.` |
| Executar etapa específica | `Execute a etapa 3 da AFTC da SPEC 040.` |
| Consultar progresso | `Informe o progresso da AFTC da SPEC 040.` |
| Revalidar correções | `Revalide os problemas encontrados na AFTC da SPEC 040.` |
| Consultar problemas | `Liste os problemas pendentes da AFTC da SPEC 040.` |
| Gerar relatório | `Gere o relatório final da AFTC da SPEC 040.` |
| Auditar feature sem SPEC | `Execute a AFTC da funcionalidade de exportação de relatórios.` |

O procedimento aceita SPEC ou funcionalidade identificada pelo nome.

## Economia de tokens e recursos

- Ler primeiro os registros existentes (`RETOMADA.md`, `PROGRESSO.md`, matriz, problemas).
- Não reler arquivos sem necessidade; não analisar módulos sem relação com a feature.
- Reutilizar evidências válidas e não repetir testes aprovados sem justificativa.
- Agrupar testes relacionados; evitar saídas extensas no terminal.
- Registrar detalhes nos arquivos da auditoria e apresentar resumos objetivos ao usuário.
- Não reduzir cobertura necessária para economizar tokens (prevalece a Constituição e o `AGENTS.md`).

## Segurança da auditoria

Sem autorização explícita, não: alterar código de produção; corrigir problemas; alterar requisitos, Constituição ou especificações; modificar dados reais; rodar testes destrutivos em ambiente real; excluir arquivos; fazer commit, push, merge; trocar de branch; descartar alterações locais.

- Usar ambiente isolado (emulador/dispositivo de teste, bancos descartáveis, dados fictícios).
- É proibido usar dados reais do acervo em testes destrutivos.
- Teste inseguro ou inviável: registrar `BLOQUEADO` com motivo.

## Compatibilidade com auditorias existentes

- Auditorias já iniciadas ou concluídas são aproveitáveis sem recriação (ex.: `specs/039-integracoes-anuncios-negociacoes/auditoria/`).
- Não apagar nem sobrescrever evidências existentes.
- No novo padrão, a auditoria fica em `docs/testes/auditorias/<id>/`; para auditorias antigas fora desse caminho, registrar o ponteiro no índice `docs/testes/auditorias/README.md` e reutilizar os arquivos no local original.
- Adaptação de formato de auditoria antiga exige proposta prévia e autorização.
- Atualizações de versão deste procedimento (ex.: 1.0 → 1.1) não exigem migração de auditorias já concluídas.
