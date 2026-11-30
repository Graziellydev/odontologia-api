# Spec Delta

## Purpose

Medir desempenho de requisições de forma reproduzível sem sobrecarregar o banco compartilhado.

## ADDED Requirements

### Requirement: Benchmark isolado
O benchmark SHALL usar persistência local isolada ou simulada e impedir acesso ao Supabase compartilhado.

#### Scenario: Alvo remoto
- **WHEN** a configuração aponta para um banco remoto não isolado
- **THEN** a execução é recusada antes de gerar carga.

### Requirement: Relatório de capacidade
O benchmark SHALL medir RPS, latência média, p95, p99 e taxa de erro por cenário e nível de concorrência.

#### Scenario: Carga progressiva
- **WHEN** são executados níveis de 10, 25 e 50 usuários virtuais
- **THEN** o relatório inclui resultados, duração, ambiente, dados, endpoints e limitações para cada nível.

#### Scenario: Resultado ausente
- **WHEN** o benchmark ainda não foi executado
- **THEN** resultados são registrados como pendentes, sem números inventados.
