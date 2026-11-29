# Consulta de pacientes para triagem

## Purpose

Permitir à secretaria localizar pacientes por prefixos de identificadores para selecionar a pessoa correta na fila.

## ADDED Requirements

### Requirement: Consulta por prefixo
O sistema MUST fornecer GET autenticado e autorizado à SECRETARIA que receba um único termo e retorne lista de pacientes cujo CPF normalizado ou número de prontuário comece pelo termo correspondente, sem buscar por nome ou ID.

#### Scenario: Prefixo numérico
- **WHEN** a secretaria consulta `622`
- **THEN** recebe todos os pacientes cujo CPF começa com `622` ou cujo prontuário começa com `622`, sem duplicatas

#### Scenario: CPF formatado e prontuário textual
- **WHEN** o termo contém pontos ou traços de CPF ou caracteres de prontuário
- **THEN** a comparação de CPF desconsidera pontos e traços, e a de prontuário preserva caracteres significativos após aparar espaços externos

#### Scenario: Nenhum resultado
- **WHEN** um termo válido não corresponde a nenhum paciente
- **THEN** a resposta é uma lista vazia

#### Scenario: Sem termo
- **WHEN** o termo está vazio ou contém apenas espaços
- **THEN** a API rejeita a consulta e não retorna a lista completa de pacientes

#### Scenario: Acesso não autorizado
- **WHEN** a consulta é realizada sem autenticação ou por perfil não autorizado
- **THEN** os dados de pacientes não são retornados

### Requirement: Dados mínimos e compatibilidade da fila
Cada resultado MUST conter `id`, `nomeCompleto`, `cpf` e `numeroProntuario`, que pode ser nulo. O catálogo ativo e o POST de entrada da fila com IDs numéricos MUST continuar funcionando.

#### Scenario: Seleção enviada à fila
- **WHEN** um paciente e um procedimento válidos são selecionados
- **THEN** a criação continua aceitando `pacienteId` e `procedimentoId` numéricos e os demais campos existentes
