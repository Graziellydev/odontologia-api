# Proposal

## Why

Os perfis de Aluno, Secretaria e Coordenador mantêm sidebars e topbars independentes, com diferenças de dimensões, conteúdo de navegação e informações exibidas. A Secretaria já oferece um padrão de navegação completo; alinhar os outros perfis a esse padrão melhora a continuidade visual sem remover suas opções ou alterar suas permissões.

## What Changes

- Definir a navegação visual da Secretaria como referência para largura e apresentação da sidebar, tipografia, ícones, itens ativos, identidade institucional, dimensões da topbar e alinhamento de seus controles.
- Adaptar as sidebars de Aluno e Coordenador ao padrão visual da Secretaria, preservando integralmente seus itens, grupos, estados ativos e ações.
- Padronizar as topbars dos três perfis com breadcrumb dinâmico, ícone de notificações, data atual, avatar com inicial e nome do usuário autenticado e ação de logout no extremo direito.
- Reaproveitar ou criar componentes e tokens visuais compartilhados quando isso mantiver os comportamentos específicos de cada perfil.
- Manter a renderização da Secretaria visualmente inalterada; qualquer extração de estrutura para componente compartilhado deve preservar dimensões, cores, conteúdo, ordem e comportamento atuais.
- Não alterar rotas, permissões, autenticação, negócio ou conteúdo das páginas internas.

## Capabilities

### New Capabilities

- `profile-navigation`: estrutura visual consistente de sidebar e topbar entre os perfis autenticados, com conteúdo dinâmico e navegação específica por perfil.

### Modified Capabilities

Nenhuma. O repositório ainda não possui capabilities publicadas em `openspec/specs/`.

## Impact

Componentes e estilos de navegação em `frontend/src/FilaEspera.jsx` e `FilaEspera.css` (referência visual da Secretaria), `frontend/src/Aluno/AplicacaoAluno.jsx` e `frontend/src/style.css`, e `frontend/src/Coordenador/PainelCoordenador.jsx` e `PainelCoordenador.css`. Uma camada compartilhada de navegação poderá envolver esses componentes se a análise de implementação confirmar que a paridade visual da Secretaria pode ser mantida. O arquivo `frontend/src/Secretaria/AgendaConsultas.css`, que contém estilos da tela de consultas e possui alterações locais preexistentes, não compõe o layout de navegação e fica fora do escopo.

Existe também a mudança OpenSpec ativa `padronizar-layout-perfis`, que já trata cabeçalhos fixos e a posição de logout e está com uma tarefa de verificação visual pendente. Esta proposta parte do estado atual do código e deve coordenar seus ajustes com esse trabalho, sem duplicar mudanças já aplicadas nem alterar visualmente a Secretaria.
