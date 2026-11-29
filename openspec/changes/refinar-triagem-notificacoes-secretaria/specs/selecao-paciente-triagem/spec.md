# Seleção de paciente na triagem

## Purpose

Permitir escolher o paciente correto na triagem a partir de resultados de busca por identificador.

## ADDED Requirements

### Requirement: Busca dinâmica única
O modal MUST ter um único campo rotulado e identificado pelo placeholder “Número do prontuário ou CPF”, sem seletor de tipo, máscara obrigatória ou botão de busca.

#### Scenario: Digitação de prefixo
- **WHEN** a secretaria digita um termo não vazio, como `622`
- **THEN** a interface consulta o prefixo durante a digitação e apresenta imediatamente abaixo do campo todos os resultados, com nome completo, CPF e prontuário quando disponível

#### Scenario: Nenhum resultado ou falha
- **WHEN** a consulta retorna lista vazia ou falha
- **THEN** a interface distingue ausência de paciente de erro de consulta e não seleciona nenhum paciente

#### Scenario: Resposta antiga
- **WHEN** uma resposta de termo anterior chega depois de nova digitação, seleção ou fechamento do modal
- **THEN** ela não altera os resultados nem a seleção atual

### Requirement: Seleção e invalidação
Ao selecionar um resultado, o sistema MUST preencher o campo com a identificação do paciente e guardar seu `pacienteId` internamente; MUST remover o cartão separado e o botão “Trocar paciente”.

#### Scenario: Selecionar paciente
- **WHEN** a secretaria escolhe um resultado da lista
- **THEN** a lista é fechada, o campo identifica o paciente e o ID selecionado fica associado ao formulário

#### Scenario: Alterar seleção
- **WHEN** a secretaria edita ou apaga o texto após selecionar
- **THEN** o ID anterior é imediatamente invalidado e uma nova busca ocorre para texto não vazio

#### Scenario: Envio sem seleção
- **WHEN** nenhum resultado válido está selecionado
- **THEN** salvar triagem fica bloqueado mesmo que haja texto no campo

### Requirement: Acessibilidade da lista
O campo e seus resultados MUST ser operáveis com teclado e identificáveis por tecnologias assistivas.

#### Scenario: Escolha por teclado
- **WHEN** a secretaria navega e seleciona um resultado usando o teclado
- **THEN** obtém a mesma seleção que ao clicar e recebe indicação do estado de carregamento ou ausência de resultados
