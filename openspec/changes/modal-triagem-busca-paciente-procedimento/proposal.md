# Proposal

## Why

A secretaria precisa conhecer IDs internos para registrar uma entrada na fila, o que dificulta a identificação segura de pacientes e procedimentos.

## What Changes

- Consultar pacientes por CPF ou número de prontuário e oferecer catálogo de procedimentos ativos à secretaria.
- Selecionar e confirmar o paciente e o procedimento pelo nome no modal, inclusive após um novo cadastro.
- Preservar o contrato de criação da fila com `pacienteId` e `procedimentoId`.

## Capabilities

### New Capabilities

- `consulta-triagem`: consultas de paciente e catálogo para a secretaria.
- `selecao-paciente-triagem`: busca e confirmação de paciente no modal.
- `selecao-procedimento-triagem`: seleção de procedimento no modal.

### Modified Capabilities

Nenhuma.

## Impact

Back-end de pacientes e catálogo, autorização e testes; componentes de cadastro e fila, serviço frontend e estilos. As APIs de criação existentes permanecem compatíveis.
