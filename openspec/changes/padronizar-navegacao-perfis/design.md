# Design

## Context

Consulte `proposal.md` e `specs/profile-navigation/spec.md`. O padrão da Secretaria está implementado em `FilaEspera.jsx`/`FilaEspera.css`: sidebar de 226 px em desktop, marca com nome de 22 px e subtítulo de 11 px, itens com ícones de 17 px, tipografia Inter/system, topbar de 69 px e controles de data, sino, avatar de 30 px, nome e logout. A sidebar reduz para 210 px em largura intermediária e vira drawer de 250 px até 850 px; a topbar reduz para 62 px em telas até 580 px.

Aluno usa uma estrutura `.shell` e estilos globais em `style.css`, com sidebar de 235 px e topbar sem sino ou data. Coordenador tem estrutura e CSS próprios em `PainelCoordenador.jsx`/`PainelCoordenador.css`; sua sidebar já mede 226 px, mas tipografia, item ativo, responsividade e topbar divergem da Secretaria. O Coordenador usa um handler de logout com estado de espera e erro; o Aluno e a Secretaria recebem callbacks próprios. Os menus e a topbar da Secretaria apresentam o conteúdo atual da navegação e não devem ter alteração visual.

A mudança `padronizar-layout-perfis` está ativa e já introduziu ajustes de cabeçalho fixo e logout, com inspeção visual integrada pendente. Esta implementação deve partir do working tree atual, preservar os ajustes existentes e não reaplicar o layout fixo. `AgendaConsultas.css` é uma folha de estilos da página de consultas, contém alterações locais preexistentes e não define a navegação institucional.

## Goals / Non-Goals

**Goals:**

- Fazer Aluno e Coordenador corresponderem às medidas e regras visuais de sidebar e topbar da Secretaria, incluindo seus breakpoints.
- Centralizar a apresentação reutilizável sem acoplar itens de menu, estado de página ou permissões de um perfil a outro.
- Manter breadcrumbs, usuário, data e ações derivados do perfil e da sessão ativos.
- Garantir que a Secretaria continue visualmente idêntica à referência atual.

**Non-Goals:**

- Alterar conteúdo, rotas, permissões, regras de negócio, endpoints ou autenticação.
- Adicionar um fluxo de notificações ou comportamento novo ao sino.
- Modificar telas internas, inclusive `AgendaConsultas.css`, para além de correções necessárias de integração do shell.

## Decisions

### Usar as medidas da Secretaria como tokens visuais de navegação

Centralizar os valores da sidebar e topbar usados para compatibilidade entre perfis: largura desktop de 226 px, redução intermediária conforme o breakpoint da Secretaria, drawer móvel de 250 px até 850 px, topbar de 69 px e 62 px até 580 px, tipografia Inter/system, escala de textos, ícones de 17 px para navegação e 30 px para avatar, cores, bordas, raios, gaps e paddings da referência. Aluno e Coordenador devem consumir esses valores, em vez de manter cópias independentes dos estilos atuais.

Os valores e regras da Secretaria são a fonte da verdade. Alterá-los para acomodar um perfil de destino foi descartado, pois a Secretaria não pode mudar de aparência.

### Reutilizar primitivas de navegação configuráveis sem compartilhar regras de perfil

Extrair primitivas de sidebar e topbar que aceitam rótulos/grupos, estado ativo, breadcrumb, usuário, data e callbacks por props, e integrá-las primeiro ao Aluno e ao Coordenador. A Secretaria continua servindo de referência visual e pode permanecer com a marcação atual; só deve passar a consumir a primitiva compartilhada se isso não mudar em nada o resultado renderizado. Assim, os destinos e permissões continuam nos componentes de cada perfil e a camada compartilhada cuida apenas da apresentação.

Um componente que implementa diretamente as rotas ou a autorização foi descartado porque isso misturaria apresentação com responsabilidades de cada perfil. Copiar o CSS inteiro da Secretaria para os dois perfis também foi descartado por perpetuar divergências futuras.

### Derivar os breadcrumbs das páginas atualmente selecionadas

Fornecer a topbar compartilhada com o breadcrumb calculado nos componentes consumidores a partir do estado atual. No Aluno, cobrir metas, pacientes do turno, solicitação, requisições, encerramento e prontuário contextual. No Coordenador, cobrir métricas, desempenho acadêmico e avaliações de satisfação. Não modificar as transições ou estados existentes para produzir esses rótulos.

### Replicar somente a apresentação dos controles de topbar

Mostrar nos perfis de destino o sino no mesmo local e dimensão da Secretaria, a data corrente em `pt-BR`, a primeira inicial e o nome autenticado, e o logout alinhado à direita. Não atribuir interação nova ao sino. Passar o callback de logout original do Aluno e do Coordenador; conservar o estado `Saindo...`, desabilitação e tratamento de erro do Coordenador.

### Tratar a responsividade no mesmo padrão de navegação

Aplicar os mesmos breakpoints da Secretaria aos componentes compartilhados. Em telas estreitas, preservar breadcrumb, data, avatar, nome e logout com truncamento de texto quando necessário, e manter a navegação lateral acessível sem sobrepor conteúdo. A ordem de camadas deve respeitar drawer e backdrop já estabelecidos para a Secretaria. Evitar seletores globais que atinjam cabeçalhos de páginas internas.

### Coordenar com as alterações existentes no working tree

Antes de integrar os componentes, comparar os arquivos afetados com o estado atual e manter os ajustes de `padronizar-layout-perfis` e as alterações locais de `AgendaConsultas.css`. Essa folha não deve ser usada para definir tokens ou aplicar regras do shell, porque sua responsabilidade observada é a página de consultas.

## Risks / Trade-offs

- [A extração de componentes pode alterar dimensões, ordem ou comportamento da Secretaria] → Não migrar a Secretaria automaticamente; se a migração for necessária para compartilhar a primitiva, exigir comparação visual da referência antes e depois em todos os breakpoints.
- [Regras globais em `style.css` podem atingir elementos internos e perfis não relacionados] → Escopar estilos aos componentes do shell e evitar redefinições globais de `header`, `aside`, `nav` ou `button`.
- [Breadcrumb condicional pode omitir telas contextuais] → Mapear os estados de navegação atualmente renderizados e verificar cada rótulo e hierarquia sem alterar suas transições.
- [Topbar tem muitos elementos em larguras pequenas] → Usar os mesmos breakpoints e truncamento da referência, e conferir que nenhum dos campos obrigatórios desaparece.
- [Mudança ativa de layout cobre parte destes elementos] → Reutilizar seu código já aplicado e coordenar a tarefa de verificação pendente; não repetir nem reverter alterações existentes.

## Migration Plan

Não há migração de dados ou mudança de API. Integrar primeiro as primitivas visuais nos perfis de Aluno e Coordenador, conferir cada menu e breadcrumb e então validar a Secretaria como baseline invariável. Fazer revisão de diffs para confirmar que nenhum callback, destino ou regra de autorização mudou. Se houver regressão, reverter somente os novos componentes/estilos, preservando as alterações que já existiam no working tree.
