# Retomada após interrupção

Objetivo: continuar uma auditoria do último checkpoint válido, sem repetir trabalho e sem perder evidências.

## Procedimento obrigatório

1. Localizar o diretório da auditoria (`docs/testes/auditorias/<id>/`; auditorias antigas podem estar em outro caminho, ver índice em `docs/testes/auditorias/README.md`).
2. Ler primeiro `RETOMADA.md`.
3. Consultar `PROGRESSO.md`.
4. Consultar testes pendentes e em execução na matriz (`MATRIZ-TESTES.md`).
5. Verificar problemas ainda abertos (`PROBLEMAS.md`).
6. Verificar alterações no código desde a última execução (`git log --oneline`, `git status --short`, hash do último commit registrado em `RETOMADA.md`).
7. Validar se as evidências anteriores continuam aplicáveis (código, banco, ambiente).
8. Identificar exatamente o próximo teste.
9. Continuar do último checkpoint válido.

## Regras

- Não repetir testes `APROVADO` sem justificativa técnica.
- Se o código mudou, marcar testes impactados como `NECESSITA REVALIDAÇÃO` e revalidar apenas os relacionados; preservar resultados ainda válidos.
- Teste interrompido não é aprovado; registrar estado real na matriz.
- Preservar todas as evidências anteriores; não apagar nem sobrescrever.
- Sem `RETOMADA.md` ou registros, inspecionar diretório/matriz e registrar o estado antes de prosseguir; não presumir aprovação.

## Conteúdo obrigatório de `RETOMADA.md`

Feature auditada; etapa atual; último teste concluído; próximo teste; testes pendentes; testes bloqueados; problemas em aberto; arquivos relevantes; comandos utilizados; ambiente utilizado; alterações identificadas desde a última execução; instruções específicas para continuar. Incluir também branch e commit/hash de referência.

## Retomada em auditoria antiga (formato anterior)

- Reutilizar arquivos existentes no local original; não recriar.
- Registrar ponteiro no índice `docs/testes/auditorias/README.md`.
- Adaptação de formato: apresentar proposta e aguardar autorização antes de alterar.
