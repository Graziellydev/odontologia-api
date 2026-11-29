# Design

## Context

O endpoint `GET /api/pacientes/consulta-triagem` recebe `tipo` e `valor`, retorna um DTO único ou 404 e exige CPF completo ou prontuário exato. O repositório oferece `findByCpf` e `findByNumeroProntuario`. O frontend atual usa seletor, máscara, botão de busca, cartão e `pacienteId`; o cadastro guarda a resposta e oferece `onSeguirTriagem`. O catálogo clínico e o POST de fila já usam IDs.

O change `modal-triagem-busca-paciente-procedimento` está em andamento (8/10 tarefas) e especifica a busca exata, cartão e atalho pós-cadastro. Esta proposta os substitui; as validações remanescentes devem ser revisadas para o novo comportamento. Não arquivar ou sincronizar ambos os deltas com as mesmas capacidades sem reconciliar o conteúdo: preservar catálogo e POST existentes e fazer prevalecer os requisitos novos de busca e cadastro.

## Goals / Non-Goals

**Goals:** Atualizar busca e confirmação com seleção inequívoca, preservar autorização e reduzir inconsistência de posicionamento.

**Non-Goals:** Converter automaticamente todas as mensagens de outras áreas; remover erros contextuais, comprovantes, dados persistentes ou mudar regras clínicas.

## Inventário de confirmações e estados

| Local | Situação observada | Tratamento nesta mudança |
| --- | --- | --- |
| `Pacientes/CadastroPaciente` | sucesso e erro no mesmo bloco acima do formulário; botão de seguir à triagem | sucesso em toast, erro contextual; remover atalho |
| `FilaEspera` | sucesso de triagem/alocação em notificação fixa bottom 22/right 22/z-index 110; também usa aviso para erros e telas indisponíveis | confirmação no componente comum; não transformar erros em sucesso |
| `Secretaria/AgendamentosSecretaria` | comprovante modal para criação/remarcação; cancelamento atualiza lista; erros inline | toast de confirmação após êxito, manter comprovante detalhado e suas ações |
| `ValidacaoSolicitacoes` | listagem e erros, sem sucesso próprio; decisão é em `AnalisarSolicitacao` | integrar confirmação da decisão no fluxo; não fabricar sucesso na listagem |
| `AnalisarSolicitacao` | aprovação/recusa em parágrafo inline | toast na análise ligada à validação; manter erro e estado da decisão |
| `AgendaSecretaria` / `PainelRegistroFalta` / `PainelReagendamento` | agenda exibe sucesso inline ao registrar falta/reagendar; painéis delegam ação | toast no proprietário da confirmação, sem duplicar |
| `TurnosDisponiveisSecretaria` | criação, bloqueio, desbloqueio e remoção em mensagem inline | toast para sucesso; preservar erro inline |
| `ComunicacaoWhatsapp` | aviso inline de lembretes preparados e simulação; também há confirmação persistente de resposta na prévia | inventariar para etapa posterior; manter distinção entre simulação e envio real e o estado persistente |
| `Aluno/AplicacaoAluno` | solicitação registrada em alerta inline | inventariado; fora da aplicação obrigatória às telas da secretaria |
| `PainelAluno/ProntuarioDigital` | evolução, adendo e encerramento em sucesso inline | inventariado; preservar confirmação clínica e histórico nesta etapa |
| `Retornos/EncerrarAtendimento` | sucesso inline após encerramento | inventariado; fora da aplicação obrigatória |
| `Login/Login` | confirmação de senha redefinida e resposta neutra de recuperação em página | inventariado; preservar resposta neutra e conclusão do fluxo de autenticação |
| `PainelAluno/PainelAluno`, `PacientesDoTurno`, `Coordenador/*`, `Secretaria/TabelaHistoricoAusencias` | indicadores, estado vazio e leitura; sem confirmação transitória de gravação identificada | manter estados informativos |

## Decisions

- Introduzir busca por termo em GET protegido, retornando lista sem truncar silenciosamente; CPF compara dígitos após remoção de pontos/traço, prontuário compara prefixo literal aparado, sem converter a número. Usar parâmetros de consulta vinculados e escapar curingas de LIKE para que `%` e `_` não ampliem a busca; combinar resultados sem duplicar IDs. CPF com letras não é interpretado como CPF, mas pode ser prontuário. A alternativa de baixar todos os pacientes para filtrar no navegador amplia exposição e foi descartada.
- Atualizar cliente e servidor juntos, pois o endpoint atual retorna objeto e exige tipo. Preservar `GET /api/pacientes/cpf/{cpf}` e demais consumidores. A resposta vazia será `200 []`, e termo vazio será `400`; manter `dataNascimento` adicional no DTO se necessário para compatibilidade de dados, sem exibi-la na lista.
- Consultar ao digitar, com debounce curto (por exemplo 200 ms) e cancelamento ou contador de sequência; resultados só se aplicam ao termo atual. Nenhum mínimo de três caracteres é imposto; limpar campo cancela e limpa seleção. O debounce evita uma requisição por tecla sem exigir ação extra.
- Usar combobox/listbox acessível com teclado, estado de carregamento/erro/nenhum resultado, texto selecionado legível e ID separado. Alteração de texto invalida imediatamente o ID; manter validação do POST e o select de procedimento existentes.
- Criar toast compartilhado com `role=status`, botão rotulado, temporizador reiniciado por nova confirmação, animação discreta e respeito a movimento reduzido. Manter texto legível em viewport estreita e sem colisão com modais. Somente confirmar após resposta bem-sucedida; o modal de comprovante continua disponível. Alternativa de trocar todas as mensagens por toast foi descartada para não ocultar erros e instruções persistentes.

## Risks / Trade-offs

- [Prefixos curtos podem retornar muitos dados] → autorização SECRETARIA, projeção mínima, consulta no servidor e testes com múltiplos resultados; não limitar silenciosamente a lista solicitada.
- [Respostas fora de ordem selecionam paciente errado] → descartar respostas antigas e invalidar ID em toda edição.
- [Deltas OpenSpec concorrentes] → reconciliar ambos antes de sincronizar ou arquivar, preservando os requisitos não substituídos.
- [Notificações sobrepostas ou pouco acessíveis] → componente único, gestão de temporizador, botão acessível e teste de viewport/modais.

## Migration Plan

Publicar servidor e cliente em conjunto, atualizar testes de busca exata e pós-cadastro, verificar POST e catálogo. Na reversão, restaurar os dois lados do contrato anterior juntos. Nenhuma migração de dados é prevista.
