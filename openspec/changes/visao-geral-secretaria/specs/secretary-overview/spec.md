# Spec Delta

## Purpose

Esta capacidade oferece à Secretaria um painel inicial para acompanhar o movimento diário da clínica e chegar às áreas operacionais relevantes. Ela apresenta somente informações cuja origem e significado possam ser confirmados nos dados disponíveis.

## ADDED Requirements

### Requirement: Secretaria acessa um resumo operacional do dia
O sistema SHALL apresentar à Secretaria uma Visão geral com saudação usando o nome autenticado quando disponível, data local da clínica e indicadores calculados exclusivamente a partir de dados válidos das fontes existentes. Indicadores sem fonte ou denominador confiável SHALL ser omitidos ou identificados como indisponíveis, nunca preenchidos com dados fictícios.

#### Scenario: Resumo com dados disponíveis
- **WHEN** a Secretaria abre a Visão geral e as fontes de dados respondem com dados válidos
- **THEN** o sistema apresenta os indicadores calculáveis e a data local sem deslocamento por conversão UTC

#### Scenario: Métrica sem fonte suficiente
- **WHEN** uma métrica como taxa de confirmação ou atendimentos em triagem não possui dados de origem que sustentem seu cálculo
- **THEN** o sistema não apresenta um valor inventado nem trata outro estado de domínio como equivalente

### Requirement: Visão geral apresenta a agenda do dia
O sistema SHALL apresentar os agendamentos do dia agrupados por turno (manhã antes de tarde), limitar a quantidade exibida sem ocultar a existência de mais registros e não inventar horários individuais que a API não fornece. Cada ação de navegação SHALL abrir uma área ou consulta existente e respeitar as permissões da Secretaria.

#### Scenario: Há consultas para hoje
- **WHEN** a lista de agendamentos de hoje contém registros
- **THEN** o sistema apresenta os atendimentos agrupados por turno, mostra a situação retornada e oferece navegação funcional para a agenda completa sem exibir horários individuais indisponíveis na API

#### Scenario: Não há consultas para hoje
- **WHEN** a lista de agendamentos de hoje está vazia
- **THEN** o sistema apresenta um estado vazio explicativo e mantém a navegação para a área Agenda

### Requirement: Visão geral apresenta pendências e fila por prioridade
O sistema SHALL resumir pendências acionáveis e a distribuição atual da fila usando respostas reais das fontes autorizadas. Contagens e apresentação da prioridade SHALL respeitar a ordem oficial `ALTA > PNE > MEDIA > BAIXA`, e cada pendência navegável SHALL direcionar à área correspondente existente.

#### Scenario: Existem pendências e entradas de fila
- **WHEN** as fontes de solicitações administrativas e fila retornam registros
- **THEN** o sistema exibe contagens derivadas dessas listas e ações que levam às áreas correspondentes

#### Scenario: Uma fonte de pendência falha
- **WHEN** uma fonte de pendência ou fila falha enquanto outras fontes respondem
- **THEN** o sistema informa a indisponibilidade daquela seção sem substituir os dados ausentes por zero ou por valores de outra fonte

### Requirement: Disponibilidade por turno usa a grade oficial
O sistema SHALL exibir ocupação, capacidade ou vagas restantes por turno somente quando esses valores puderem ser calculados sem ambiguidade a partir da grade oficial de vagas para a data apresentada. Estados bloqueados ou sem vaga não SHALL ser contados como vagas livres.

#### Scenario: Grade oficial permite cálculo
- **WHEN** a grade oficial da data contém os estados necessários para distinguir vagas ocupadas, bloqueadas e livres
- **THEN** o sistema apresenta os totais por turno com sua data e significado identificados

#### Scenario: Grade ausente ou insuficiente
- **WHEN** a grade não está disponível ou não permite calcular capacidade e ocupação com segurança
- **THEN** o sistema omite o cartão ou indica indisponibilidade sem inferir valores

### Requirement: Secretaria pode recuperar a Visão geral
O sistema SHALL apresentar estados de carregamento, atualização, vazio e erro de forma acessível. Uma falha em uma fonte SHALL preservar as informações válidas obtidas das demais fontes, e a Secretaria SHALL poder tentar novamente.

#### Scenario: Falha parcial de carregamento
- **WHEN** uma ou mais fontes falham durante o carregamento do painel
- **THEN** o sistema mantém as seções carregadas com sucesso, identifica as seções indisponíveis e oferece uma ação para tentar novamente

#### Scenario: Atualização manual
- **WHEN** a Secretaria solicita atualização dos dados
- **THEN** o sistema indica que a atualização está em andamento e atualiza o painel sem ocultar dados válidos existentes quando possível

### Requirement: Visão geral não duplica criação de agendamentos
O sistema SHALL manter a criação e gestão de agendamentos na área própria e SHALL NOT apresentar na Visão geral o botão “Novo agendamento” nem um atalho redundante de criação.

#### Scenario: Painel renderizado
- **WHEN** a Secretaria abre a Visão geral
- **THEN** o sistema não apresenta botão ou ação de criação de novo agendamento

### Requirement: Visão geral adapta-se a telas menores
O sistema SHALL manter legibilidade, navegação e controles utilizáveis em desktop, tablet e celular, sem rolagem horizontal da página.

#### Scenario: Visualização em viewport estreito
- **WHEN** a Visão geral é apresentada em tablet ou celular
- **THEN** os cartões e colunas reorganizam-se em uma disposição empilhada sem cortar conteúdo nem exigir rolagem horizontal
