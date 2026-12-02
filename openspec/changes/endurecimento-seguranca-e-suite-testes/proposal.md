# Proposal

## Why

Existem lacunas de segurança e não há medida reproduzível de capacidade ou evidências consolidadas dos testes dos fluxos ativos. Esta mudança define controles verificáveis e uma suíte rastreável para a disciplina.

## What Changes

- Exigir autenticação fail-closed no webhook, limitar falhas de login, auditar senhas legadas, reforçar cookies e restaurar validação Flyway.
- **BREAKING:** impedir leitura individual de prontuário pela coordenação e secretaria; o código atual permite coordenação. Preservar acesso autorizado do aluno.
- Consolidar testes unitários e de integração, criar E2E Selenium isolado e benchmark controlado, com evidências e três planilhas.
- Excluir Visão Geral e Avaliação/Satisfação RF015 do escopo funcional e das planilhas.
- Preservar migrations V1–V20 e o arquivo `../../../.env`; não executar carga pesada no Supabase compartilhado.

## Capabilities

### New Capabilities

- `seguranca-acesso`: autenticação, sessão, webhook e integridade de migrações.
- `capacidade-controlada`: benchmark isolado e relatório reproduzível.
- `evidencias-testes`: cobertura automatizada, Selenium e planilhas rastreáveis.

### Modified Capabilities

Nenhuma especificação principal existente.

## Impact

Backend Spring Security, Flyway, testes Java e Selenium, frontend de fluxos ativos, infraestrutura isolada de testes, documentação e geração Python/openpyxl. Dados de testes devem ser sintéticos e isolados.
