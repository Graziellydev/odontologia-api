# Tasks

## 1. Sidebar compartilhada

- [x] 1.1 Centralizar dimensões, tipografia, ícones, cores e espaçamentos observados na sidebar da Secretaria e aplicá-los à sidebar do Aluno e do Coordenador; verificar largura e estilo dos itens ativos em cada perfil.
- [x] 1.2 Integrar grupos e itens configuráveis à apresentação compartilhada sem alterar destinos, rótulos, permissões ou ações; verificar que todas as opções atuais dos três perfis continuam acessíveis.
- [x] 1.3 Alinhar o comportamento da sidebar móvel aos breakpoints da Secretaria, verificando abertura, fechamento, sobreposição e navegação em 850 px e 320 px.

## 2. Topbar compartilhada

- [x] 2.1 Padronizar as dimensões e os controles das topbars do Aluno e do Coordenador com o padrão da Secretaria, incluindo sino, data corrente, avatar com inicial, nome autenticado e logout; verificar dados dinâmicos e posição dos elementos.
- [x] 2.2 Mapear os breadcrumbs a partir das páginas e estados contextuais atuais de cada perfil; verificar mudanças entre todas as páginas do Aluno, do Coordenador e da Secretaria.
- [x] 2.3 Preservar os callbacks e estados de logout existentes ao integrar a apresentação compartilhada; verificar saída, estado de carregamento e tratamento de erro sem alterar autenticação.

## 3. Revisão integrada

- [ ] 3.1 Comparar Secretaria, Aluno e Coordenador em 1440 px, 1024 px, 850 px, 580 px e 320 px; verificar dimensões, elementos obrigatórios, breadcrumb, menu lateral e ausência de sobreposições ou rolagem horizontal indevida.
- [x] 3.2 Confirmar que a aparência da Secretaria permanece igual à referência antes da mudança e revisar os diffs para verificar que `AgendaConsultas.css`, rotas, permissões, APIs e regras de negócio não foram alterados.
- [ ] 3.3 Executar build e lint do frontend e fazer uma verificação funcional de navegação e logout nos três perfis; registrar resultados e eventuais limitações de validação visual.
