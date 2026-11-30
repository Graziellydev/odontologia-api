# Refatoração: centralização das consultas na Agenda

## Objetivo

Eliminar a entrada independente **Agendamentos** da navegação da Secretaria e centralizar a gestão de consultas na funcionalidade **Agenda**, sem remover operações necessárias ao funcionamento do sistema.

## Alterações realizadas

### Frontend

- Removida a opção independente **Agendamentos** do menu da Secretaria.
- Removido o estado e o ramo de renderização que abriam a tela de agendamentos fora da Agenda.
- Renomeado o componente incorporado à Agenda para `AgendaConsultas.jsx`.
- Renomeado o CSS correspondente para `AgendaConsultas.css`.
- A `AgendaSecretaria.jsx` continua compondo a grade de turnos, a gestão de consultas e os painéis de faltas/histórico.
- O cliente de API foi renomeado para `agendaService.js`; as operações de consulta passaram a usar nomes como `listarConsultas`, `criarConsulta`, `cancelarConsulta` e `remarcarConsulta`.
- A tela de Comunicação via WhatsApp foi atualizada para importar o serviço compartilhado `agendaService.js`. Assim, a integração não perde as operações de notificações e simulação.
- Testes de frontend foram atualizados para carregar o componente e verificar as mensagens da Agenda.

### Backend

- `AgendamentoController` foi renomeado para `AgendaController`.
- `AgendamentoService` foi renomeado para `AgendaService`.
- `NotificacaoAgendamentoService` foi renomeado para `NotificacaoAgendaService`.
- Os DTOs específicos do fluxo foram renomeados para `ConsultaRequestDTO`, `ConsultaResponseDTO`, `AlunoAgendaDTO` e `FilaAgendaDTO`.
- Métodos de consulta no serviço e repositório passaram a usar nomes como `listarConsultas` e `buscarConsulta`.
- O contrato HTTP existente foi preservado em `/api/consultas`, incluindo listagem, criação, disponibilidade, cancelamento, remarcação e notificações.

## O que foi preservado intencionalmente

- Entidade `Consulta` e os registros de consultas.
- Tabela `consultas`, relacionamentos, constraints e migrations do banco.
- Endpoints `/api/consultas` para não quebrar clientes e integrações já existentes.
- Serviço compartilhado com Comunicação via WhatsApp.
- Registro de faltas, reagendamento após falta, histórico de ausências, turnos e cadeiras.
- Chaves de templates e códigos de notificação já persistidos, inclusive `COMPROVANTE_AGENDAMENTO`.

## Validação

- Referências de importação relativas do frontend verificadas: nenhuma importação local ausente foi encontrada.
- A instalação das dependências do frontend não foi concluída neste ambiente por indisponibilidade/tempo limite ao acessar o registry do npm; portanto, `npm run build`, `npm run lint` e os testes do frontend não puderam ser executados.
- Os testes do backend também não puderam ser executados: o Maven Wrapper tentou baixar a distribuição do Maven, mas o acesso ao repositório Maven não estava disponível neste ambiente.

Antes de integrar a alteração, executar localmente:

```bash
cd frontend
npm ci
npm run lint
npm test
npm run build
```

Em outro terminal:

```bash
cd backend
./mvnw test
```

No Windows PowerShell, se o wrapper não estiver executável, use `mvnw.cmd test`.
