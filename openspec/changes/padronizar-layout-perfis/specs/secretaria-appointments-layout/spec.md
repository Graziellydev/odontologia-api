# Spec Delta

## Purpose

Define os espaçamentos e a apresentação responsiva da área de agendamentos da Secretaria para que o formulário de novo agendamento e a tabela de consultas fiquem organizados e confortáveis de ler.

## ADDED Requirements

### Requirement: Painel de novo agendamento mantém afastamento do menu lateral
O sistema SHALL manter espaçamento visual adequado entre o menu lateral e o painel branco que contém o formulário “Novo Agendamento” na página de agendamentos da Secretaria.

#### Scenario: Visualização do formulário em tela ampla
- **WHEN** a Secretaria visualiza o formulário “Novo Agendamento” em uma tela ampla
- **THEN** o painel branco mantém afastamento visível do menu lateral e alinhamento com o restante do conteúdo

#### Scenario: Visualização do formulário em tela estreita
- **WHEN** a Secretaria visualiza o formulário em uma tela estreita
- **THEN** o espaçamento se adapta à largura disponível sem sobrepor o menu, cortar o painel ou causar rolagem horizontal indevida

### Requirement: Container da tabela de consultas aplica padding adequado
O sistema SHALL aplicar padding ao container da tabela de consultas para afastar seus elementos das bordas sem prejudicar a leitura ou a rolagem horizontal quando necessária.

#### Scenario: Tabela de consultas em tela ampla
- **WHEN** a Secretaria visualiza a tabela de consultas em uma tela ampla
- **THEN** os elementos da tabela permanecem visualmente afastados das bordas do container conforme o padrão de espaçamento da página

#### Scenario: Tabela de consultas em tela estreita
- **WHEN** a Secretaria visualiza a tabela de consultas em uma tela estreita
- **THEN** o padding continua apropriado e a tabela mantém acesso aos dados sem comprometer a responsividade
