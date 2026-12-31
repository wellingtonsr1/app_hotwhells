# Análise de Consistência (G5): Emissão de Comprovantes de Vendas e Trocas

**Feature**: `040-comprovantes-vendas-trocas`  
**Data**: 2026-12-30  
**Escopo**: `spec.md`, `plan.md`, `tasks.md`, `data-model.md`, `contracts/`, `research.md`, `quickstart.md`, `.specify/memory/constitution.md`  
**Modo original**: somente leitura (`/speckit-analyze`). As correções foram aplicadas depois de autorização explícita.

## Resultado

- 96 tarefas (`T001`–`T096`), 10 fases, 7 histórias.
- 63 FR, 15 NFR, 32 CA e 32 CT.
- Cobertura semântica de 63/63 FR e referência explícita de 32/32 CT.
- 11 achados encontrados: 1 crítico, 3 altos, 3 médios, 4 baixos.
- Todos os achados foram corrigidos nos artefatos.

## Achados e correções aplicadas

| ID | Categoria | Severidade | Resumo | Correção aplicada |
|---|---|---|---|---|
| C1 | Constituição / Rastreabilidade | Crítica | Faltava rastreabilidade constitucional por tarefa/teste e o artefato G5. | Adicionada matriz «Rastreabilidade constitucional e de requisitos (Anexo B / G5)» em `tasks.md`, cobrindo T001–T096, e criado este `analysis.md`. |
| U1 | Subespecificação | Alta | «Item identificável» não estava definido. | Definido em `spec.md` (FR-721 e BR-717), `data-model.md`, T004, T068 e T071: item com `exemplar_id`, `internal_code` ou `model_name` não vazio. |
| I2 | Inconsistência / Caminho | Alta | T072 apontava para `data/storage/ReferencedImagePaths.kt`. | Corrigido para `core/data/src/main/kotlin/br/com/diecastcollector/data/db/ReferencedImagePaths.kt`. T010 também foi corrigido para `data/db/DatabaseSchema.kt`. |
| C2 | Cobertura de testes | Alta | T074/T075 sem teste associado explícito; `deleteAll` citado no teste independente sem tarefa de teste. | T069 passou a testar `DataControlRepositoryImpl.deleteAll` e arquivos; T075 referencia teste de integridade. |
| I1 | Ambiguidade / Inconsistência | Média | Formato da revisão ao imprimir não estava fechado. | Fixado: **Imprimir** sempre gera PDF e persiste `format = PRINT`; `PRINT` nunca entra em preferências. Atualizados `data-model.md`, contratos, T003, T049, T050 e T055. |
| C3 | Cobertura de migração | Média | T021 não citava banco novo schema 8 nem ida/volta por restauração. | T021 e `data-model.md` atualizados; 8→7 direto não se aplica e a ida/volta é verificada por backup/versão anterior. |
| U2 | Subespecificação | Média | Seleção/cópia do logotipo não estava detalhada em tarefas. | Detalhados Photo Picker/SAF, cópia pelo `ReceiptFileStore`, validação, URI/permissão negada em T060–T063 e no contrato de UI. |
| A1 | Ambiguidade / Terminologia | Baixa | Rótulo do valor da troca variava entre «valor informado» e «complemento informado». | Fixado **Valor informado na negociação** (subtítulo opcional «Complemento informado») em `spec.md`, `data-model.md`, contrato de formato, T035 e T037. |
| C4 | Cobertura de NFR | Baixa | NFR-705 sem verificação de contagem de ações. | Acrescentada verificação em T027 e T049. |
| M1 | Texto obsoleto | Baixa | `data-model.md` mantinha condicionais «sujeito à aprovação» e «avaliar se». | Texto atualizado para as decisões aprovadas e R-040-10. |
| L1 | Precisão de caminhos | Baixa | Várias tarefas usavam nomes soltos de arquivo. | Caminhos completos aplicados em T043, T055, T061, T066, T067, T071, T076 e T083–T087, entre outras correções pontuais. |

## Alinhamento constitucional

- Art. I (integridade, modelos, desconhecidos, migração aditiva): sem violação restante.
- Art. II (modularidade e regra fora da UI): sem violação.
- Art. III (privacidade, logs, sem dados sensíveis): sem violação.
- Art. IV (pt-BR, usabilidade, acessibilidade): sem violação.
- Art. V (testes, migração, erros, desempenho): lacunas C2/C3/C4 corrigidas.
- Art. VI (offline, backup, independência): sem violação.
- Art. VII (classes de janela, insets, acessibilidade): sem violação.
- Anexo B/G5: matriz adicionada e `analysis.md` criado.

## Observações finais

- Nenhuma implementação, migração, build, teste, commit ou push foi executado.
- A implementação continua dependendo de autorização expressa.
- Os caminhos de teste e de produção citados nas tarefas seguem a estrutura do plano e os arquivos existentes do repositório.
- Próxima etapa: `/speckit-implement`.
