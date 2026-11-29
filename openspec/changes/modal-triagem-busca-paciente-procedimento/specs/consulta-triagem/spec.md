# Consulta para triagem

## Purpose

Disponibilizar à secretaria dados mínimos de pacientes e procedimentos para registrar entradas na fila.

## ADDED Requirements

### Requirement: Consulta exata de paciente
O sistema MUST fornecer GET autorizado à SECRETARIA para localizar paciente exclusivamente por CPF ou número do prontuário e retornar id, nomeCompleto, cpf, numeroProntuario e dataNascimento.

#### Scenario: CPF formatado
- **WHEN** a secretaria consulta um CPF cadastrado com pontos e traço ou somente dígitos
- **THEN** o sistema normaliza a pontuação e retorna o paciente correspondente

#### Scenario: Prontuário
- **WHEN** a secretaria consulta um número de prontuário cadastrado
- **THEN** o sistema compara exatamente após remover espaços externos e retorna o paciente correspondente

#### Scenario: Não encontrado ou entrada inválida
- **WHEN** o identificador não corresponde a paciente ou é inválido
- **THEN** o sistema informa respectivamente ausência ou erro de validação sem retornar outro paciente

### Requirement: Catálogo ativo
O sistema MUST oferecer GET à SECRETARIA com id, nome e especialidade dos procedimentos ativos.

#### Scenario: Listagem
- **WHEN** a secretaria consulta o catálogo
- **THEN** recebe os procedimentos ativos cadastrados, sem os inativos

### Requirement: Compatibilidade da criação
O sistema MUST preservar o POST existente de criação de entrada na fila com pacienteId e procedimentoId.

#### Scenario: Envio compatível
- **WHEN** uma entrada válida é enviada com esses IDs e os demais campos exigidos
- **THEN** o contrato existente de criação continua aceito
