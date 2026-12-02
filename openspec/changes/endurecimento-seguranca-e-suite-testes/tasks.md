# Tasks

## 1. Segurança e integridade

- [x] 1.1 Exigir token webhook fail-closed e configurar segredo apenas para testes; verificar 401 para ausente/incorreto e sucesso para correto com MockMvc.
- [x] 1.2 Implementar limite de falhas por IP e identificador, janela configurável e limpeza após sucesso; testar limite, expiração, isolamento de chaves e concorrência.
- [x] 1.3 Registrar conversão legada sem segredos e preservar BCrypt; testar credenciais inválidas e conversão, documentar inventário e cronograma.
- [x] 1.4 Restringir prontuário individual a aluno autorizado e adaptar interface; testar secretaria/coordenador 403 e aluno autorizado/não autorizado.
- [x] 1.5 Reativar validação Flyway, manter IPv4 e pool 4, configurar cookies e atualizar relatório de segurança; testar CSRF, rotação de sessão, cookies e checksum divergente em banco descartável.
- [x] 1.6 Verificar documentalmente rotação de credenciais históricas e registrar situação sem revelar valores; conferir que `../../../.env` e V1–V20 não foram alterados.

## 2. Cobertura unitária e integração

- [x] 2.1 Catalogar testes existentes por RF004–RF010, RF016, RNF002, RNF003 e LGPD, indicando lacunas e excluindo Visão Geral e RF015; revisar matriz contra fontes e testes.
- [x] 2.2 Preencher lacunas de regras, autorização e segurança com testes unitários e MockMvc; executar suítes e registrar evidências reais.
- [x] 2.3 Verificar usuários V19 no Supabase somente por leitura e testar reaplicação idempotente da V19 em H2 no `mvn test` padrão; exercitar integração de homologação com dados fictícios próprios, sem modificar dados iniciais, e verificar triggers e limpeza.

## 3. Benchmark

- [x] 3.1 Implementar ambiente local isolado e proteção que rejeita alvo compartilhado; verificar recusa antes de gerar carga.
- [x] 3.2 Implementar cenários de login real `/api/auth/login`, fila, pacientes e rota real de pacientes do turno, com sessões válidas e sem considerar erros sucesso; testar respostas e isolamento.
- [x] 3.3 Executar estágios 10/25/50 com aquecimento e repetições; registrar RPS, média, p95, p99, erro, ambiente e limitações em design/documentação sem extrapolar para Supabase.

## 4. Selenium

- [x] 4.1 Adicionar Selenium test e perfil Maven/tag e2e com navegador headless e fixtures sintéticas no Supabase de homologação autorizado ou banco descartável; comprovar que `mvn test` não inicia navegador.
- [x] 4.2 Implementar TS-01 login inválido, 429 e perfis e TS-02 cadastro/toast; executar e registrar resultados.
- [x] 4.3 Implementar TS-03 triagem por prefixo/procedimento e TS-04 fila, vaga e solicitação; executar e registrar resultados.
- [x] 4.4 Implementar TS-05 falta e reagendamento e TS-06 turno, marca d'água, evolução imutável e adendo; executar e registrar resultados.
- [x] 4.5 Implementar TS-07 RBAC/LGPD e metas e TS-08 lembretes e links WhatsApp; executar e registrar resultados.
- [x] 4.6 Garantir limpeza determinística apenas dos registros criados pela suíte mesmo após falha, preservando dados iniciais; testar duas execuções consecutivas.

## 5. Planilhas e integração final

- [x] 5.1 Criar gerador Python/openpyxl para as três planilhas `docs/testes/planilha_testes_unitarios.xlsx`, `planilha_testes_integracao.xlsx` e `planilha_testes_sistemicos_selenium.xlsx`; verificar abas, colunas, exclusões e ausência de segredos.
- [x] 5.2 Alimentar planilhas com catálogo e evidências reais, distinguindo aprovado, falho e não executado; conferir totais e rastreabilidade às classes e scripts.
- [x] 5.3 Executar testes padrão backend/frontend, integração isolada, E2E e benchmark controlado; registrar comandos, resultados e limitações sem alterar `../../../.env` ou migrations existentes.
