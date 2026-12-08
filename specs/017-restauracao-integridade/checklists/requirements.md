# Checklist de requisitos: 017-restauracao-integridade

**Spec**: [spec.md](../spec.md) | **Data**: 2026-12-07

Verificação de qualidade da especificação antes da implementação. Nenhum item de requisito novo é
introduzido aqui.

## Completude

- [x] Cada afirmação falsa identificada na auditoria (AF-04, AF-05, AF-13, AF-14) tem requisito.
- [x] As quatro histórias têm prioridade, teste independente e cenários de aceitação.
- [x] Casos de borda cobrem fotos ausentes/presentes/órfãs, backup nunca/vencido/corrompido e falha
  da exclusão em cada fase.
- [x] Requisitos funcionais FR-001–FR-018 são verificáveis e rastreáveis em `tasks.md`.
- [x] Critérios mensuráveis SC-001–SC-007 definem o que conta como pronto.

## Clareza e consistência

- [x] “Foto ausente” (referência sem arquivo) está separada de “sem foto” (sem referência).
- [x] “Falha total”, “dados apagados com fotos pendentes” e “tudo apagado” são estados distintos.
- [x] A promessa de backup é definida uma vez e referenciada por Ajustes, política, tela de backup e ajuda.
- [x] O aviso de backup reutiliza o intervalo existente; não há segunda preferência.
- [x] Concorrência é tratada por verificação de versão, não por documentação.

## Escopo e decisões

- [x] Backup automático permanece ativo e sem fotos (G2/G5, R.6); desativar está fora de escopo.
- [x] Formato do pacote manual, esquema, `applicationId` e assinatura não mudam (FR-016).
- [x] AF-01/02/06–12/15/16 permanecem fora desta etapa.
- [x] Alternativas descartadas estão registradas em `research.md`.

## Testes e rastreabilidade

- [x] Restauração sem/com fotos e após pacote manual tem teste previsto (FR-007/FR-008/FR-009).
- [x] Conflito é exercitado nas três operações (FR-010/FR-011/FR-012).
- [x] Exclusão total é exercitada nos três desfechos e na nova tentativa (FR-013/FR-014).
- [x] Nenhum teste pode ser removido, ignorado ou afrouxado (FR-015, SC-006).
- [x] A verificação em API 26 e API 36 está prevista com registro dos dois resultados (SC-007).
