# Proposal

## Why

Os perfis autenticados usam estruturas de cabeçalho e navegação diferentes, e o cabeçalho com breadcrumb e usuário deixa de acompanhar o conteúdo durante a rolagem. Na tela de agendamentos da Secretaria, o formulário e a tabela também precisam de espaçamento mais consistente para manter leitura e alinhamento.

## What Changes

- Manter visível no topo o cabeçalho com caminho de navegação e informações do usuário nos perfis de Aluno, Secretaria e Coordenador, sem encobrir o conteúdo e em conjunto com o menu lateral responsivo.
- Padronizar a apresentação e o posicionamento do botão “Sair” da Secretaria e do Coordenador no canto superior direito, preservando o fluxo de logout existente.
- Ajustar o espaçamento entre o menu lateral e o painel branco de “Novo Agendamento” e o padding do container da tabela de consultas na área de agendamentos da Secretaria.
- Restringir esta mudança a apresentação e layout; regras de negócio, APIs, navegação funcional, formulários, agendamentos e autenticação permanecem inalterados.

## Capabilities

### New Capabilities

- `frontend-profile-layout`: comportamento visual comum do cabeçalho e da ação de sair nos perfis autenticados.
- `secretaria-appointments-layout`: espaçamento e apresentação responsiva do formulário e da tabela de consultas na tela de agendamentos da Secretaria.

### Modified Capabilities

Nenhuma. O repositório ainda não possui capabilities publicadas em `openspec/specs/`.

## Impact

Frontend React e CSS associados às estruturas dos perfis Aluno, Secretaria e Coordenador, incluindo os componentes de aplicação em `frontend/src/Aluno/AplicacaoAluno.jsx`, `frontend/src/FilaEspera.jsx` e `frontend/src/Coordenador/PainelCoordenador.jsx`, além da tela e estilos de `frontend/src/Secretaria/AgendamentosSecretaria.jsx` e `AgendamentosSecretaria.css`. A proposta visual da agenda oficial existente também cita o formulário de novo agendamento; sua integração funcional permanece sob aquele change, e estes requisitos tratam apenas de layout e espaçamento.
