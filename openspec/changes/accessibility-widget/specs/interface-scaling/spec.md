# Spec Delta

## Purpose

Permite que cada pessoa ajuste a escala visual da aplicação de forma global e persistente, com controles simples acessíveis por mouse e teclado em todas as telas.

## ADDED Requirements

### Requirement: Ajuste de escala em passos limitados
A aplicação SHALL oferecer controles para reduzir a escala, restaurar 100% e aumentá-la em passos de 10%, limitando os valores entre 90% e 130%.

#### Scenario: Reduzir e aumentar escala
- **WHEN** a pessoa aciona os controles de reduzir ou aumentar
- **THEN** a escala muda em um passo de 10% sem ultrapassar os limites de 90% e 130%

#### Scenario: Restaurar escala padrão
- **WHEN** a pessoa aciona o controle de tamanho padrão
- **THEN** a escala retorna a 100%

### Requirement: Escala aplicada a toda a interface
A aplicação SHALL aplicar a escala selecionada à interface inteira, inclusive textos e elementos dimensionados em pixels fixos, em telas de login e nos perfis de Aluno, Secretaria e Coordenação.

#### Scenario: Escala durante o uso em qualquer tela
- **WHEN** a pessoa seleciona uma escala na tela de login ou em qualquer perfil
- **THEN** os elementos visuais da tela refletem a escala selecionada

### Requirement: Preferência de escala persistida
A aplicação SHALL salvar a escala selecionada localmente e restaurá-la ao carregar ou navegar para outra tela da aplicação.

#### Scenario: Restaurar preferência salva
- **WHEN** a aplicação é carregada após uma escala ter sido escolhida anteriormente no mesmo navegador
- **THEN** a interface aplica a preferência salva e os controles refletem o valor atual

### Requirement: Controles acessíveis por teclado
Os controles de escala SHALL ter nomes acessíveis e permitir acionamento pela navegação nativa por teclado.

#### Scenario: Operar controles com teclado
- **WHEN** a pessoa navega até os controles usando teclado
- **THEN** cada controle recebe foco visível e pode ser acionado com as teclas nativas do botão
