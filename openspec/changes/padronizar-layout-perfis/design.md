# Design

## Context

Consulte `proposal.md` e os requisitos em `specs/`. A aplicação tem três estruturas autenticadas separadas: `AplicacaoAluno` no perfil de Aluno, `FilaEspera` para Secretaria e `PainelCoordenador` para Coordenação. Secretaria já possui uma topbar com breadcrumb e identificação do usuário; Coordenação tem cabeçalho próprio com botão de saída; o Aluno também declara cabeçalho e ação de sair próprios. Os estilos são CSS por área, e o CSS da Secretaria inclui regras compartilhadas com telas de agenda. A página `AgendamentosSecretaria` tem estilos próprios e um container de tabela com rolagem horizontal.

Há um change ativo, `gestao-consultas-agenda-oficial`, que inclui a integração do formulário de novo agendamento e resumo na agenda oficial. Este change especifica somente a apresentação, o espaçamento e a responsividade desses elementos e não altera o fluxo funcional previsto na agenda.

## Goals / Non-Goals

**Goals:**

- Manter os cabeçalhos existentes visíveis durante a rolagem do conteúdo e preservar o fluxo independente de navegação de cada perfil.
- Uniformizar o local e a apresentação do botão “Sair” onde solicitado, reutilizando os padrões visuais já presentes sempre que possível.
- Corrigir espaçamentos da área de agendamentos sem retirar a rolagem horizontal necessária à tabela.

**Non-Goals:**

- Unificar a arquitetura dos perfis ou refatorar toda a navegação para um novo componente compartilhado.
- Alterar o estado, destinos ou lógica das ações de navegação e logout.
- Alterar conteúdo, comportamento ou integração de negócio dos agendamentos.

## Decisions

### Ajustar os cabeçalhos dentro das estruturas de perfil existentes

Tratar cada cabeçalho em seu próprio contexto de layout e CSS, mantendo o cabeçalho vinculado à coluna principal e coordenando-o com o menu lateral em desktop e com o menu recolhido em telas estreitas. Preferir posicionamento aderente ao topo que continue ocupando espaço no fluxo (por exemplo, `position: sticky`) quando a estrutura de rolagem permitir; usar posicionamento fixo apenas se necessário e compensar explicitamente a altura ocupada no conteúdo. A escolha final deve considerar ancestrais com `overflow`, contexto de empilhamento e quais elementos rolam em cada perfil.

Uma única refatoração para componente compartilhado foi descartada nesta mudança: os perfis têm estruturas, estilos e interações de navegação diferentes, e a padronização visual não exige alterar essa arquitetura.

### Manter a saída no cabeçalho e reutilizar o padrão já exibido

Posicionar e estilizar a ação de saída da Secretaria e da Coordenação na região superior direita de seus cabeçalhos, tomando a apresentação existente em outro perfil como referência. Preservar os handlers, estados de carregamento, desabilitação e tratamento de erro já definidos pelos componentes; nenhuma regra de autenticação muda.

### Limitar ajustes da Secretaria à camada visual da página de agendamentos

Aplicar espaçamento ao painel “Novo Agendamento” em relação ao menu lateral por meio do container da página ou do painel, respeitando a largura disponível e evitando margens duplicadas em breakpoints. Aplicar padding ao container apropriado da tabela sem remover o `overflow-x` que permite consultar colunas em telas estreitas. Verificar as regras CSS gerais de agenda para evitar que seletores compartilhados causem alterações em outras telas.

### Validar visualmente cada perfil e estados de tela

Verificar rolagem vertical, alinhamento com o menu lateral, abertura e uso do menu em tela estreita, posição do botão de saída e ausência de conteúdo encoberto. Para agendamentos, verificar desktop e tela estreita com painel, filtros, tabela e rolagem horizontal. A validação deve usar as páginas e fluxos existentes, sem modificar chamadas ou dados.

## Risks / Trade-offs

- [Um ancestral com `overflow` pode impedir o cabeçalho aderente de acompanhar a rolagem esperada] → Identificar o elemento que realmente rola em cada perfil e ajustar o contexto de posicionamento antes de compensar alturas.
- [Camadas do cabeçalho e do menu móvel podem se sobrepor] → Conferir ordem de empilhamento, backdrop e interação do menu nos breakpoints existentes.
- [Seletores compartilhados da agenda podem afetar outras telas da Secretaria] → Preferir seletores escopados à área de agendamentos e revisar as telas que usam regras compartilhadas.
- [Um padding no container pode reduzir a largura disponível da tabela] → Preservar o wrapper de rolagem horizontal e ajustar o espaçamento em telas estreitas.

## Migration Plan

Não há migração de dados ou implantação de API. Após as alterações de CSS e marcação estritamente visual, verificar os três perfis autenticados e a tela de agendamentos em larguras ampla e estreita. Em caso de regressão, reverter somente os ajustes visuais correspondentes, preservando os fluxos existentes de navegação, logout e agenda.
