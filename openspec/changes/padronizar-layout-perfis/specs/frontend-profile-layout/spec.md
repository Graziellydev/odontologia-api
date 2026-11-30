# Spec Delta

## Purpose

Define o comportamento visual compartilhado do cabeçalho dos perfis autenticados e a posição consistente da ação de saída, mantendo navegação legível em telas e tamanhos diferentes.

## ADDED Requirements

### Requirement: Cabeçalho do perfil permanece visível durante a rolagem
O sistema SHALL manter visível no topo da área principal o cabeçalho que apresenta o caminho da página e as informações do usuário nos perfis de Aluno, Secretaria e Coordenador.

#### Scenario: Rolagem do conteúdo do perfil
- **WHEN** uma pessoa rola verticalmente o conteúdo de qualquer perfil autenticado
- **THEN** o cabeçalho com caminho da página e informações do usuário permanece visível no topo da área principal

### Requirement: Cabeçalho e conteúdo não se sobrepõem
O sistema SHALL posicionar o conteúdo da página e o menu lateral de forma que o cabeçalho fixo não encubra conteúdo nem cause sobreposição entre as regiões de navegação.

#### Scenario: Conteúdo próximo ao topo após rolagem
- **WHEN** uma pessoa acessa uma página e rola até seu início ou fim
- **THEN** títulos e conteúdo permanecem legíveis abaixo do cabeçalho e o menu lateral mantém seu posicionamento e interação

### Requirement: Layout do cabeçalho adapta-se à tela
O sistema SHALL preservar a visibilidade e a legibilidade do cabeçalho e do menu lateral em tamanhos de tela suportados, sem criar rolagem horizontal indevida.

#### Scenario: Perfil em tela estreita
- **WHEN** uma pessoa usa um perfil em uma tela estreita com navegação adaptada
- **THEN** o cabeçalho continua acessível e não cobre o conteúdo nem impede o uso do menu

### Requirement: Botão de saída segue posição visual consistente
O sistema SHALL apresentar o botão “Sair” nos perfis de Secretaria e Coordenador no canto superior direito do cabeçalho, de forma consistente com o padrão visual de referência dos demais perfis, sem alterar seu comportamento de logout.

#### Scenario: Saída pela Secretaria ou Coordenação
- **WHEN** uma pessoa autenticada visualiza o cabeçalho da Secretaria ou do Coordenador
- **THEN** o botão “Sair” aparece no canto superior direito e, ao ser acionado, preserva o fluxo de logout já existente
