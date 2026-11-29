# Notificações de confirmação

## Purpose

Padronizar as confirmações de operações da secretaria e preservar informações de contexto necessárias ao usuário.

## ADDED Requirements

### Requirement: Confirmação reutilizável
O sistema MUST disponibilizar toast reutilizável de confirmação fixo no canto inferior direito, com `bottom: 24px`, `right: 24px` e `z-index: 1100`, fechamento automático e manual suaves e anúncio acessível.

#### Scenario: Operação concluída
- **WHEN** uma operação abrangida é confirmada pelo servidor
- **THEN** a confirmação aparece no toast sem exigir rolagem e pode ser dispensada manualmente ou desaparecer automaticamente

#### Scenario: Falha
- **WHEN** uma operação falha
- **THEN** o sistema não apresenta confirmação de sucesso e preserva feedback de erro compreensível

### Requirement: Cadastro permanece na página
Após cadastro bem-sucedido, o sistema MUST apresentar o sucesso no toast e permanecer no cadastro, sem mensagem de sucesso acima do formulário, atalho “Seguir para triagem” ou abertura automática do modal.

#### Scenario: Cadastro concluído
- **WHEN** a secretaria cadastra um paciente
- **THEN** vê seu sucesso no toast e pode navegar para Fila de espera quando desejar

### Requirement: Abrangência da secretaria
O toast MUST padronizar confirmações dos fluxos de CadastroPaciente, FilaEspera, AgendamentosSecretaria, ValidacaoSolicitacoes e sua análise, PainelRegistroFalta por AgendaSecretaria, e TurnosDisponiveisSecretaria.

#### Scenario: Falta ou decisão registrada
- **WHEN** o servidor confirma falta, reagendamento, aprovação ou recusa nesses fluxos
- **THEN** a confirmação correspondente aparece no toast, preservando estados e dados da operação

#### Scenario: Comprovante de agendamento
- **WHEN** o agendamento produz comprovante detalhado
- **THEN** o comprovante e suas ações continuam disponíveis e a confirmação usa o toast

### Requirement: Inventário de outros pontos
O inventário MUST identificar confirmações em outras telas sem presumir que mensagens de erro, orientação, situação persistente ou comprovantes sejam confirmações transitórias.

#### Scenario: Auditoria do estado atual
- **WHEN** se revisa o inventário
- **THEN** constam CadastroPaciente, FilaEspera, AgendaSecretaria/PainelRegistroFalta, TurnosDisponiveisSecretaria, AnalisarSolicitacao, AgendamentosSecretaria, ComunicacaoWhatsapp, AplicacaoAluno, ProntuarioDigital, EncerrarAtendimento e Login; ValidacaoSolicitacoes é identificada como listagem sem confirmação própria, e PainelAluno e Coordenador como sem confirmação transacional identificada
