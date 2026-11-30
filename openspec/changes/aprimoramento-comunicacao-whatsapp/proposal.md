# Proposal

## Why

A área de comunicação atual concentra consulta de notificações, prévia e simulações em uma única tela, enquanto a Secretaria não consegue administrar os textos usados pelos serviços. O aprimoramento organiza a operação em abas, apresenta dados persistidos e permite editar modelos e configurações sem alterar o código.

## What Changes

- Reorganizar a tela em Mensagens, Automações e Chamada rápida, aproximando-a da referência fornecida e mantendo a identidade visual institucional.
- Apresentar notificações e estado real das consultas, incluindo telefone mascarado, status de registro, lembretes, cancelamentos, remarcações e satisfação.
- Permitir à Secretaria editar, pré-visualizar, ativar e desativar modelos persistidos com variáveis validadas e trilha de atualização.
- Persistir configurações de automações e impedir a criação de novas notificações por automações desativadas.
- Apresentar ofertas e candidatos de chamada rápida sem alterar prioridade da fila, transações ou proteções contra concorrência existentes.
- Preservar links `wa.me`, webhook, respostas 1/2, deduplicação e histórico da RF009; um link aberto ou registro interno não será apresentado como envio confirmado.
- Não integrar API paga nem enviar mensagens automaticamente. A aplicação permanece preparada para evolução futura com provedor, mas tal envio depende de autorização e configuração compatíveis com as regras do projeto.

## Capabilities

### New Capabilities
- `whatsapp-communication-workspace`: Painel da Secretaria para mensagens, lembretes, histórico e cartões de comunicação responsivos.
- `whatsapp-message-templates`: Edição persistente e validada dos modelos e variáveis usadas por notificações futuras.
- `whatsapp-automation-management`: Consulta e administração persistente das automações e de seu histórico de execução.
- `whatsapp-quick-call-management`: Consulta de ofertas e candidatos compatíveis, preservando prioridade e aceitação transacional já existentes.

### Modified Capabilities

Nenhuma spec principal foi encontrada em `openspec/specs/`. Os contratos RF009 permanecem preservados na change original.

## Impact

Frontend React em `frontend/src/Secretaria/ComunicacaoWhatsapp.*` e serviços de agenda; backend Spring Boot nos módulos de notificações, consultas, fila e segurança; DTOs, repositórios e serviços; PostgreSQL e Flyway para modelos editáveis e configurações de automação. A auditoria encontrou migrações até V20 (incluindo duas migrações V19/V20 fora do inventário inicial), então esta mudança acrescenta V21. A interface usa sessão SECRETARIA e CSRF; nenhuma credencial externa será adicionada ao repositório.
