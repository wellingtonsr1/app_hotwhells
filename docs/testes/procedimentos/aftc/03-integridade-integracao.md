# Etapa 3 — Integridade e integração

Objetivo: verificar regras, dados, transações, migrações e integrações da feature em ambiente isolado.

## Verificações

- Regras de negócio e consistência dos dados.
- Integridade referencial (chaves estrangeiras e restrições).
- Persistência após fechamento/reabertura e após reinicialização do app.
- Transações, atomicidade, rollback em falha no meio e recuperação após falhas.
- Concorrência e operações simultâneas (quando aplicável), idempotência e prevenção de duplicidade.
- Migrações de banco de dados (ida e reversão quando aplicável) e compatibilidade com dados antigos.
- Integração com outras features, efeitos colaterais e consistência interface × banco.
- Interrupções durante gravações.
- Ciclo de vida e recuperação (quando aplicável): encerramento pelo sistema (*process death*), recriação de tela e preservação/restauração de estado.
- Segurança e privacidade básica (quando aplicável): validação de entradas, permissões mínimas, armazenamento local seguro e ausência de dados sensíveis em logs ou exportações.

## Regras de segurança

- Usar dados fictícios, bancos descartáveis/cópias de banco de teste e emulador/dispositivo de teste.
- **Proibido usar dados reais do acervo do usuário em testes destrutivos.**
- Simulações SQL, injeção de falha e migrações rodam fora do banco real (arquivos descartáveis, preferencialmente fora do repositório).
- Se um teste não puder ser executado com segurança, registrar `BLOQUEADO` e explicar.

## Execução

1. Consultar registros existentes antes de iniciar/retomar (ver `05-retomada.md`).
2. Registrar cenário `EM EXECUÇÃO` antes de operações demoradas.
3. Registrar comandos, versões/ambiente e resultados em `EVIDENCIAS.md`.
4. Para cada cenário: estado padronizado, evidência, problema relacionado e data; salvar incrementalmente.
5. Testar rollback e falhas com verificação de estado final (nenhum resíduo parcial).
6. Ao final, consolidar problemas e riscos remanescentes.

## Encerramento da etapa

1. Salvar todos os registros e evidências.
2. Atualizar checkpoint em `RETOMADA.md`.
3. Apresentar resumo e problemas novos/atualizados.
4. **Aguardar autorização explícita** para a Etapa 4.
