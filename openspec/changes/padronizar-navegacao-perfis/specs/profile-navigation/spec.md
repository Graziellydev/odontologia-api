# Spec Delta

## Purpose

Define uma navegação consistente para os perfis autenticados, usando a apresentação da Secretaria como padrão visual de sidebar e topbar sem unificar as opções nem as permissões específicas de cada perfil.

## ADDED Requirements

### Requirement: Sidebar dos perfis segue o padrão visual da Secretaria
A aplicação SHALL apresentar as sidebars de Aluno, Secretaria e Coordenador com as mesmas dimensões, tipografia, ícones, espaçamentos, identidade institucional, agrupamentos e destaque do item ativo, mantendo o conteúdo de navegação próprio de cada perfil.

#### Scenario: Navegação lateral em cada perfil
- **WHEN** uma pessoa autenticada abre a área de Aluno, Secretaria ou Coordenador
- **THEN** a sidebar usa o padrão visual da Secretaria na largura e breakpoint correspondentes, enquanto conserva os itens, rótulos, grupos e permissões do perfil acessado

#### Scenario: Seleção de item de navegação
- **WHEN** uma pessoa seleciona uma opção disponível na sidebar
- **THEN** o item correspondente recebe o mesmo destaque visual ativo usado pela Secretaria e a ação de navegação original do perfil é preservada

### Requirement: Topbar dos perfis segue a estrutura visual da Secretaria
A aplicação SHALL apresentar nos três perfis uma topbar de mesmas dimensões, tipografia, cores, proporções e alinhamentos do padrão da Secretaria, contendo breadcrumb, ícone de notificações, data, identidade do usuário e ação de logout.

#### Scenario: Topbar da Secretaria como referência
- **WHEN** a pessoa autenticada visualiza a topbar da Secretaria
- **THEN** a apresentação de referência permanece visualmente inalterada

#### Scenario: Topbar do Aluno ou Coordenador
- **WHEN** a pessoa autenticada visualiza a topbar do Aluno ou do Coordenador
- **THEN** os elementos e alinhamentos seguem o padrão visual da Secretaria, com o botão de logout no extremo direito

### Requirement: Breadcrumb acompanha a página atual do perfil
A aplicação SHALL apresentar na topbar o caminho de navegação correspondente à página atual e à hierarquia do perfil ativo.

#### Scenario: Mudança de página dentro do Aluno
- **WHEN** o Aluno navega para outra página ou abre um prontuário contextual
- **THEN** o breadcrumb identifica a seção atual do Aluno e, quando aplicável, sua página contextual

#### Scenario: Mudança de página dentro do Coordenador
- **WHEN** o Coordenador navega entre métricas, desempenho acadêmico e avaliações de satisfação
- **THEN** o breadcrumb identifica a página selecionada sob a área de Coordenação

#### Scenario: Mudança de página dentro da Secretaria
- **WHEN** a Secretaria navega entre suas áreas disponíveis
- **THEN** o breadcrumb continua identificando a hierarquia e a página ativa da Secretaria

### Requirement: Data e identidade exibidas correspondem à sessão atual
A aplicação SHALL mostrar a data corrente no formato visual e localidade usados pela Secretaria e identificar o usuário autenticado por sua inicial e seu nome, sem valores fixos de usuário.

#### Scenario: Data atual na topbar
- **WHEN** qualquer perfil autenticado exibe sua topbar
- **THEN** a data mostrada é obtida da data atual do sistema e segue o formato da Secretaria

#### Scenario: Identificação do usuário autenticado
- **WHEN** qualquer perfil autenticado exibe sua topbar
- **THEN** o avatar contém a inicial do usuário da sessão e o nome ao lado corresponde a esse mesmo usuário

### Requirement: Controles de navegação preservam seus comportamentos
A aplicação SHALL preservar as ações de navegação e logout existentes e manter o ícone de notificações com o comportamento existente, sem criar permissões ou fluxos de notificação novos como parte da padronização visual.

#### Scenario: Logout em qualquer perfil
- **WHEN** a pessoa aciona “Sair” na topbar
- **THEN** o perfil executa o fluxo de logout já associado à sua sessão

#### Scenario: Ícone de notificações
- **WHEN** a pessoa visualiza ou usa o ícone de notificações na topbar
- **THEN** sua apresentação e eventual comportamento correspondem ao padrão existente da Secretaria

### Requirement: Navegação mantém-se utilizável em diferentes resoluções
A aplicação SHALL adaptar sidebars e topbars aos mesmos breakpoints e padrões responsivos da Secretaria, mantendo os elementos legíveis e operáveis sem sobreposição ou rolagem horizontal indevida.

#### Scenario: Perfil em viewport estreita
- **WHEN** uma pessoa acessa um perfil em viewport estreita
- **THEN** sidebar e topbar usam a apresentação responsiva correspondente à Secretaria e permanecem utilizáveis sem esconder breadcrumb, data, identidade ou logout
