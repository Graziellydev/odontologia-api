# Tasks

## 1. Busca no back-end

- [x] 1.1 Implementar consulta por prefixo de CPF e prontuário com parâmetros vinculados, tratamento literal de curingas e deduplicação; testar múltiplos pacientes, CPF formatado, prontuário textual/nulo, prefixos curtos e ausência.
- [x] 1.2 Adaptar o GET para lista e DTO mínimo, rejeitar termo vazio e preservar autorização SECRETARIA; testar 200 vazio, 400, perfis negados e sessão ausente.
- [x] 1.3 Preservar o GET legado por CPF, catálogo ativo e POST de fila; executar testes de regressão de contratos e registrar resultados. Maven: suíte completa sem falhas; testes de catálogo e POST aprovados.

## 2. Modal e integração de busca

- [x] 2.1 Atualizar o serviço frontend ao novo GET e tratar carregamento, erro e resposta obsoleta; testar requisições concorrentes e limpeza do campo.
- [x] 2.2 Substituir seletor, máscara, botão de busca e cartão por campo único e lista dinâmica; testar resultados por ambos prefixos, lista vazia e seleção por mouse e teclado.
- [x] 2.3 Invalidar o ID ao editar, impedir envio sem seleção e manter IDs numéricos e procedimento no payload; testar seleção, edição, exclusão e envio.
- [ ] 2.4 Verificar rótulos, foco, leitores de tela e visualização em tela estreita; registrar resultados da verificação do modal.

## 3. Toast e cadastro

- [x] 3.1 Criar componente e estilo compartilhados com posicionamento solicitado, anúncio acessível, fechamento manual/automático e movimento reduzido; testar temporização, nova mensagem e interação por teclado.
- [x] 3.2 Aplicar toast ao cadastro e remover atalho, estado e callback de triagem; testar sucesso, erro e permanência na tela nos modos integrado e independente.
- [x] 3.3 Integrar confirmações de FilaEspera e das decisões de ValidacaoSolicitacoes/AnalisarSolicitacao; testar sucesso, erro, ausência de duplicatas e estado persistente.
- [x] 3.4 Integrar AgendamentosSecretaria preservando comprovante, ações e erros; testar criação, remarcação e cancelamento com sucesso e falha. Testes de confirmação e falha aprovados em agenda-confirmacoes.test.mjs.
- [x] 3.5 Integrar AgendaSecretaria/PainelRegistroFalta/PainelReagendamento e TurnosDisponiveisSecretaria; testar falta, reagendamento, criação, bloqueio, desbloqueio e remoção sem sucesso falso. Os cenários de sucesso e falha passaram em agenda-confirmacoes.test.mjs.

## 4. Integração

- [x] 4.1 Executar testes de back-end e frontend, lint e build; registrar comandos, resultados e eventuais testes ignorados. Maven `test -Dspring.profiles.active=supabase-test` diretamente no Supabase de homologação: 257 testes, 0 falhas, 0 erros e 0 ignorados; RF009: 41 execuções, sem falhas ou ignorados, e 0 usuários, pacientes ou procedimentos identificáveis de fixture após a execução. `npm test`: 87 aprovados; `npm run lint` e `npm run build` aprovados.
- [ ] 4.2 Verificar ponta a ponta cadastro, navegação manual, busca por ambos prefixos, troca por edição e gravação da fila; verificar toast em modal e viewport estreita e registrar evidências.
- [x] 4.3 Revisar as tarefas pendentes e os deltas do change anterior para evitar que restaurem busca exata ou atalho; documentar o conteúdo a preservar antes de sincronização ou arquivamento. A reconciliação necessária está registrada em design.md; o change anterior permanece sem alteração.
