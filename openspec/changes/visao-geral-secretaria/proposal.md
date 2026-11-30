# Proposal

## Why

A opção “Visão geral” já aparece na navegação da Secretaria, mas não apresenta um painel que reúna a agenda e as pendências do dia. A Secretaria precisa de uma entrada rápida para acompanhar o movimento da clínica usando dados atuais, sem duplicar ações de criação de agendamento nem mostrar números fictícios.

## What Changes

- Introduzir um painel responsivo de Visão geral para Secretaria, preservando a navegação e o shell global existentes.
- Mostrar saudação personalizada, data local, indicadores apoiados por dados existentes, agenda do dia, pendências, distribuição da fila e disponibilidade por turno quando as fontes permitirem.
- Reutilizar os serviços atuais para consultas, fila, solicitações e grade de vagas; tratar ausência de uma fonte de forma explícita em vez de inventar métricas.
- Oferecer estados de carregamento, vazio, erro e atualização, com ações de navegação para as áreas existentes.
- Não incluir o botão “Novo agendamento” nem outra ação redundante de criação de consulta.

## Capabilities

### New Capabilities

- `secretary-overview`: Painel inicial da Secretaria com resumo do dia, dados operacionais existentes e navegação para áreas relacionadas.

### Modified Capabilities

Nenhuma.

## Impact

- Front-end: `frontend/src/FilaEspera.jsx` e novos componentes/estilos/serviços em `frontend/src/Secretaria/` conforme necessário.
- APIs existentes a reutilizar: `GET /api/consultas`, `GET /api/fila-espera`, `GET /api/solicitacoes-pacientes/administrativas` e `GET /api/vagas/grade`.
- Não se prevê alteração de backend ou de contratos de API. Indicadores sem dados de origem suficientes, como taxa de confirmação se não houver denominador/status confiável, devem ser omitidos ou marcados como indisponíveis.
- As áreas atuais de Agendamentos, Agenda, Fila, Pacientes, Solicitações e Comunicação permanecem funcionais e sem mudanças visuais fora do necessário para seleção/navegação do painel.
