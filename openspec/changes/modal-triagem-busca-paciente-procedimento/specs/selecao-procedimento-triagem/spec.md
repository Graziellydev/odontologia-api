# Seleção de procedimento para triagem

## Purpose

Permitir à secretaria escolher um procedimento clínico pelo nome ao registrar uma entrada na fila.

## ADDED Requirements

### Requirement: Seleção de procedimento ativo
O modal MUST apresentar um select obrigatório “Procedimento *” preenchido automaticamente com o catálogo ativo, exibindo nome e especialidade quando disponível.

#### Scenario: Seleção e envio
- **WHEN** a secretaria seleciona procedimento e envia uma triagem válida
- **THEN** o payload contém o procedimentoId correspondente

#### Scenario: Catálogo indisponível ou vazio
- **WHEN** o catálogo falha ou não contém procedimentos
- **THEN** o modal informa a situação e impede o envio sem seleção válida

### Requirement: Orientação do modal
O modal MUST exibir o subtítulo solicitado para orientar a seleção.

#### Scenario: Abertura
- **WHEN** o modal Nova triagem é aberto
- **THEN** apresenta “Busque o paciente pelo CPF ou número do prontuário e selecione o procedimento clínico.”
