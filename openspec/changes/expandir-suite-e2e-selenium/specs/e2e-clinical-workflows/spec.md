# Spec Delta

## Purpose

Define os comportamentos adicionais verificáveis da aplicação Odonto_Uni através do navegador, com rastreabilidade entre casos E2E, perfis autenticados e resultados persistidos em ambiente de teste isolado.

## ADDED Requirements

### Requirement: Autenticação e autorização por rota
A aplicação SHALL manter o estado de autenticação e aplicar autorização por perfil nas rotas protegidas, inclusive após navegação direta ou retorno do histórico do navegador.

#### Scenario: TC-E2E-09 rejeita senha incorreta de conta existente
- **WHEN** uma pessoa envia senha incorreta para uma conta de teste existente e ativa
- **THEN** a interface informa falha, permanece na tela de login e não cria estado autenticado para essa conta

#### Scenario: TC-E2E-10 bloqueia aluno em rotas da Secretaria
- **WHEN** ALUNO navega diretamente para Fila de Espera ou Agenda Oficial
- **THEN** a aplicação bloqueia a visão protegida ou redireciona para uma página autorizada sem exibir os dados restritos

#### Scenario: TC-E2E-11 bloqueia Secretaria na visão gerencial exclusiva
- **WHEN** SECRETARIA navega diretamente para uma rota exclusiva do COORDENADOR
- **THEN** a aplicação bloqueia a visão ou redireciona sem exibir indicadores gerenciais

#### Scenario: TC-E2E-12 logout invalida retorno protegido
- **WHEN** pessoa autenticada encerra a sessão e usa o comando voltar do navegador para retornar a uma rota protegida
- **THEN** a aplicação exige nova autenticação e não restaura conteúdo protegido a partir do cache de navegação

### Requirement: Cadastro, triagem e consulta da fila
A interface SHALL validar cadastros e permitir criar e consultar itens de fila de espera com dados coerentes, sem descartar entradas válidas quando a submissão for rejeitada.

#### Scenario: TC-E2E-13 confirma persistência após recarregar o cadastro
- **WHEN** SECRETARIA conclui cadastro válido de paciente, recarrega a tela e a fixture consulta o registro pelo CPF exclusivo
- **THEN** o toast de confirmação aparece no canto inferior direito e a consulta de verificação encontra o paciente persistido com os dados enviados

#### Scenario: TC-E2E-14 preserva formulário após CPF rejeitado
- **WHEN** SECRETARIA submete CPF inválido ou já cadastrado
- **THEN** a interface informa o erro, não cria paciente e mantém os demais campos preenchidos

#### Scenario: TC-E2E-15 filtra a grade semanal por disciplina e situação
- **WHEN** SECRETARIA seleciona uma disciplina e cada situação LIVRE, OCUPADA ou BLOQUEADA nos filtros da Agenda Oficial
- **THEN** a grade exibe somente os turnos que correspondem simultaneamente aos filtros escolhidos

#### Scenario: TC-E2E-16 filtra e ordena fila por prioridade e procedimento
- **WHEN** SECRETARIA aplica filtro de procedimento e ordenação por prioridade PNE, ALTA, MEDIA ou BAIXA
- **THEN** a lista apresenta somente itens compatíveis e respeita a prioridade selecionada

### Requirement: Solicitação clínica e decisão da Secretaria
A interface SHALL permitir registrar solicitações clínicas válidas e exigir resposta para recusas, refletindo a decisão final na listagem.

#### Scenario: TC-E2E-17 aluno cria solicitação clínica válida
- **WHEN** ALUNO envia solicitação com disciplina, procedimento permitido e dente ou classe requeridos
- **THEN** a solicitação é persistida como pendente e aparece para análise da SECRETARIA

#### Scenario: TC-E2E-18 aluno consulta decisão após aprovação
- **WHEN** SECRETARIA aprova solicitação pendente e ALUNO abre novamente sua lista de solicitações
- **THEN** a lista do aluno apresenta o estado aprovado e os dados de decisão persistem após recarregar a tela

#### Scenario: TC-E2E-19 Secretaria precisa justificar recusa
- **WHEN** SECRETARIA tenta confirmar recusa sem justificativa e depois envia uma justificativa
- **THEN** a primeira tentativa é bloqueada com indicação do campo obrigatório e a segunda registra a recusa e sua resposta

### Requirement: Disponibilidade e agenda oficial
A agenda SHALL refletir bloqueios, disponibilidade, ocupação e cancelamento de vagas sem permitir conflitos e mantendo a relação entre consulta e fila de espera.

#### Scenario: TC-E2E-20 cadastra e alterna bloqueio de vaga
- **WHEN** SECRETARIA cadastra vaga e bloqueia ou desbloqueia a cadeira/vaga com motivo
- **THEN** o estado e o motivo correspondentes ficam visíveis na gestão de vagas e determinam sua disponibilidade para agendamento

#### Scenario: TC-E2E-21 gera turnos livres em lote
- **WHEN** SECRETARIA gera vagas para os turnos MANHA e TARDE de uma semana
- **THEN** a grade semanal exibe os horários livres correspondentes sem duplicar cadeira, data e turno

#### Scenario: TC-E2E-22 grade atualiza disponibilidade após agendamento
- **WHEN** SECRETARIA agenda paciente da fila em uma vaga livre e recarrega a grade semanal
- **THEN** a vaga permanece ocupada e não pode ser selecionada novamente para outra consulta

#### Scenario: TC-E2E-23 cancela consulta e libera vaga
- **WHEN** SECRETARIA cancela consulta agendada
- **THEN** a grade mostra a vaga livre e o paciente retorna à Fila de Espera conforme as regras da aplicação

### Requirement: Ausência e reagendamento
A interface SHALL registrar ausências com justificativas consistentes e permitir reagendamento somente em nova vaga disponível.

#### Scenario: TC-E2E-24 exige justificativa para falta justificada
- **WHEN** SECRETARIA marca falta de paciente ou aluno como justificada sem texto e depois informa justificativa
- **THEN** a primeira submissão é impedida e o envio válido aparece no histórico de ausências com o motivo

#### Scenario: TC-E2E-25 impede reagendamento em vaga ocupada
- **WHEN** SECRETARIA tenta reagendar atendimento com falta para uma vaga já ocupada
- **THEN** a interface rejeita a operação, mantém a consulta sem novo vínculo e preserva o histórico de ausência

### Requirement: Prontuário e encerramento de atendimento
A interface SHALL preservar a integridade e a privacidade do prontuário durante consulta, evolução, encerramento de atendimento e encaminhamento para retorno.

#### Scenario: TC-E2E-26 consulta histórico cronológico somente leitura
- **WHEN** ALUNO abre a aba de histórico cronológico no prontuário de paciente de seu turno
- **THEN** os registros são apresentados em ordem temporal, sem controles de edição, e a marca d'água diagonal de proteção LGPD (RNF003) permanece visível

#### Scenario: TC-E2E-27 preserva assinatura ao exibir múltiplos adendos
- **WHEN** ALUNO adiciona dois adendos a uma evolução já assinada e reabre o prontuário
- **THEN** os adendos aparecem em ordem cronológica, a assinatura mantém seu selo temporal e o conteúdo clínico assinado permanece inalterado

#### Scenario: TC-E2E-28 encerra atendimento com necessidade de retorno
- **WHEN** ALUNO encerra atendimento selecionando Necessita Retorno sem justificativa e depois com justificativa técnica
- **THEN** a primeira tentativa é impedida, a conclusão válida encaminha o paciente à fila e COORDENADOR vê indicadores consolidados compatíveis com a alteração

### Requirement: Execução previsível e isolada da suíte
A suíte E2E SHALL produzir verificações repetíveis na interface real, sem depender de pausas fixas nem alterar dados permanentes compartilhados.

#### Scenario: Execução aguarda resultados assíncronos
- **WHEN** uma ação depende de requisição, atualização de tela, modal ou toast
- **THEN** a prova aguarda condição explícita correspondente e falha com diagnóstico quando o limite configurado é excedido

#### Scenario: Reexecução não conflita com dados anteriores
- **WHEN** os casos são executados repetidamente ou em sequência
- **THEN** os dados sintéticos são identificados por execução e removidos com segurança ou permanecem somente em ambiente descartável isolado, sem colisões de CPF ou horário

#### Scenario: Modo de navegador é configurável
- **WHEN** a suíte é iniciada com `selenium.headless=true` ou com a opção desativada
- **THEN** o navegador executa respectivamente sem janela visível ou em janela visível para demonstração, preservando os mesmos critérios de aceitação
