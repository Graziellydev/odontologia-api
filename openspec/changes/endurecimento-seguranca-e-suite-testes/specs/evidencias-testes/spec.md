# Spec Delta

## Purpose

Produzir evidências verificáveis de qualidade, segurança e fluxos clínicos ativos.

## ADDED Requirements

### Requirement: Cobertura rastreável
As suítes SHALL mapear RF004–RF010, RF016, RNF002, RNF003 e LGPD a testes e evidências, explicitando lacunas.

#### Scenario: Cobertura de segurança
- **WHEN** os testes de segurança forem executados
- **THEN** verificam webhook, limite de login, BCrypt legado, CSRF, cookies e autorização.

### Requirement: E2E isolado
Os testes Selenium SHALL executar separadamente dos testes padrão, com dados sintéticos e ambiente isolado.

#### Scenario: Fluxos sistemicos
- **WHEN** a suíte E2E for executada
- **THEN** verifica TS-01 login e perfis; TS-02 cadastro; TS-03 triagem; TS-04 fila, vaga e solicitação; TS-05 falta e reagendamento; TS-06 prontuário e adendo; TS-07 bloqueios e metas; TS-08 comunicação WhatsApp.

#### Scenario: Limpeza
- **WHEN** a suíte cria registros
- **THEN** seu ambiente descartável é removido ou reinicializado deterministicamente sem afetar dados compartilhados.

### Requirement: Planilhas de evidências
O sistema de relatórios SHALL gerar três planilhas XLSX de testes unitários, integração e Selenium com resumo e casos rastreáveis.

#### Scenario: Geração das planilhas
- **WHEN** o gerador consome evidências de execução
- **THEN** cada resumo apresenta totais, aprovados, requisitos, indicadores disponíveis e exclusão de Visão Geral e RF015.

#### Scenario: Caso não executado
- **WHEN** não houver evidência de execução de um caso
- **THEN** seu status é não executado e não é contabilizado como aprovado.

#### Scenario: Dados de caso
- **WHEN** a aba Casos de Teste é gerada
- **THEN** contém ID, requisito, módulo, cenário, pré-condições, entradas, passos, esperado, obtido, status e classe ou script.
