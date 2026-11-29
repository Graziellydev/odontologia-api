# Seleção de paciente para triagem

## Purpose

Permitir identificar e confirmar o paciente correto antes de registrar sua entrada na fila.

## ADDED Requirements

### Requirement: Busca identificada
O modal MUST apresentar o campo “CPF ou número do prontuário *” com alternância clara entre CPF e Nº do prontuário e máscara 000.000.000-00 no modo CPF.

#### Scenario: Busca bem-sucedida
- **WHEN** a secretaria busca um identificador válido e encontra paciente
- **THEN** o modal guarda seu pacienteId e exibe cartão com nome completo, CPF, número do prontuário e botão “Trocar paciente”

#### Scenario: Prontuário ausente
- **WHEN** o paciente localizado não possui número de prontuário
- **THEN** o cartão indica que ele não foi informado

#### Scenario: Não encontrado
- **WHEN** a busca não encontra paciente
- **THEN** o modal apresenta feedback claro e não seleciona paciente

### Requirement: Seleção válida para envio
O modal MUST impedir o envio sem paciente selecionado e permitir trocar o paciente confirmado.

#### Scenario: Troca
- **WHEN** a secretaria aciona “Trocar paciente”
- **THEN** a seleção anterior é removida e uma nova busca fica disponível

#### Scenario: Cadastro seguido de triagem
- **WHEN** a secretaria cadastra um paciente e escolhe seguir para triagem
- **THEN** o modal abre com o paciente recém-cadastrado pré-selecionado e seu cartão de confirmação
