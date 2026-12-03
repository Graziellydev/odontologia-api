# Tasks

## 1. Base compartilhada e ambiente isolado

- [x] 1.1 Centralizar a criação do WebDriver e ler `selenium.baseUrl`, `selenium.headless` e timeout configurável; verificar inicialização nos modos headless e visível sem alterar os critérios dos oito testes atuais.
- [x] 1.2 Preparar leitura de credenciais dos perfis SECRETARIA, ALUNO e COORDENADOR por variáveis de ambiente/secret store e configurar banco dedicado `E2E_DB_*`; verificar que configuração ausente falha sem imprimir valores secretos e que nenhuma operação mutável usa implicitamente `DB_*` compartilhado.
- [x] 1.3 Criar helpers reutilizáveis de login, navegação, espera explícita, toast, saúde de frontend/API e fixtures sintéticas com limpeza em ordem; verificar falha clara quando frontend/backend estiver indisponível e ausência de registros após limpeza.

## 2. Autenticação e pacientes

- [x] 2.1 Implementar TC-E2E-09 a TC-E2E-12 para senha incorreta em conta existente, bloqueio de rotas por perfil e logout com botão voltar; verificar alerta/ausência de sessão e bloqueio de conteúdo sem repetir login inválido por usuário inexistente ou login válido já cobertos.
- [x] 2.2 Implementar TC-E2E-13 e TC-E2E-14 para toast e persistência do cadastro após recarga via consulta de verificação pelo CPF, além de rejeição de CPF com preservação dos campos; verificar ausência de paciente criado no caso inválido.
- [x] 2.3 Implementar TC-E2E-15 para filtrar a grade semanal por disciplina e por situação LIVRE, OCUPADA e BLOQUEADA; verificar cada conjunto exibido com vagas sintéticas e limpeza completa.
- [x] 2.4 Implementar TC-E2E-16 para filtro por procedimento e ordenação por PNE, ALTA, MEDIA e BAIXA; verificar conjunto e ordem dos resultados com fixtures que discriminem os critérios.

## 3. Solicitações clínicas

- [x] 3.1 Implementar TC-E2E-17 e TC-E2E-18 para criação de solicitação por ALUNO e consulta do resultado aprovado pelo aluno após nova navegação/recarga; verificar transição de estado e vínculo sem reutilizar fixture inserida diretamente para a tela de análise.
- [x] 3.2 Implementar TC-E2E-19 para impedir recusa sem justificativa e registrar a resposta após preenchimento; verificar mensagem de campo obrigatório, estado final e justificativa persistida.

## 4. Cadeiras, vagas e agenda

- [x] 4.1 Implementar TC-E2E-20 e TC-E2E-21 para cadastrar/bloquear/desbloquear vaga com motivo e gerar semana de turnos MANHA/TARDE; verificar estado e unicidade por cadeira, data e turno na grade.
- [x] 4.2 Implementar TC-E2E-22 e TC-E2E-23 para verificar vaga ocupada e indisponível após recarga e cancelar consulta liberando horário e retornando paciente à fila; verificar estado visual da grade e relações persistidas.

## 5. Faltas e reagendamento

- [x] 5.1 Implementar TC-E2E-24 e TC-E2E-25 para validação de justificativa de falta e rejeição de reagendamento em vaga ocupada; verificar histórico da ausência e que a tentativa inválida não cria consulta nem vínculo novo.

## 6. Prontuário e encerramento

- [x] 6.1 Implementar TC-E2E-26 e TC-E2E-27 para histórico cronológico somente leitura e ordenação de múltiplos adendos após reabertura; verificar marca d'água RNF003, estabilidade da assinatura e imutabilidade da evolução.
- [x] 6.2 Implementar TC-E2E-28 para encerrar atendimento com opção Necessita Retorno, exigir justificativa técnica e conferir fila/indicadores do COORDENADOR; verificar tentativa inválida, estado final e reconciliação dos indicadores com a fixture.

## 7. Integração e rastreabilidade

- [x] 7.1 Associar os vinte métodos novos aos IDs TC-E2E-09 a TC-E2E-28 e manter os oito IDs antigos; verificar que a matriz de execução não repete cobertura já existente e que o inventário totaliza 28 casos distintos.
- [x] 7.2 Executar separadamente os 20 novos casos e os 8 existentes com serviços ativos e banco isolado, em modo headless e modo visível; registrar comandos, pré-condições e resultados sem segredos e verificar limpeza após reexecução sequencial.
  - Evid?ncias: sequ?ncia headless completa repetida ap?s limpeza, Etapa 1 (12 classes, 25 testes) = 25/25 e Etapa 2 (`SeleniumProntuarioH2E2ETest`, H2 isolado e porta 8080 livre) = 3/3; total 28/28, sem falhas, erros ou ignorados. Classes corrigidas tamb?m validadas em modo vis?vel: `SeleniumAgendaFaltasRetornoE2ETest` 7/7 e `SeleniumProntuarioH2E2ETest` 3/3.
  - Pr?-condi??es/comandos: Vite em `http://localhost:5173/`; API Spring Boot na porta 8080 para Etapa 1; execu??o H2 sem API externa na porta 8080 para Etapa 2. Etapa 1: `-Pe2e -Dtest=SeleniumLoginE2ETest,SeleniumLoginPerfisE2ETest,SeleniumCadastroPacienteE2ETest,SeleniumTriagemE2ETest,SeleniumAgendamentoSolicitacaoE2ETest,SeleniumFaltaE2ETest,SeleniumPrivacidadeComunicacaoE2ETest,SeleniumAutenticacaoAcessoE2ETest,SeleniumPacientePersistenciaE2ETest,SeleniumFiltrosAgendaFilaE2ETest,SeleniumSolicitacoesClinicasE2ETest,SeleniumAgendaFaltasRetornoE2ETest -Dselenium.headless=true -Dselenium.baseUrl=http://localhost:5173/ test`; Etapa 2: `-Pe2e -Dtest=SeleniumProntuarioH2E2ETest -Dselenium.headless=true -Dselenium.baseUrl=http://localhost:5173/ test`. As duas classes citadas foram executadas com `-Dselenium.headless=false`.
  - Relat?rios XML atualizados em `backend/target/surefire-reports-e2e-1-final/` e `backend/target/surefire-reports-e2e-2-final/`; consulta somente leitura ap?s a reexecu??o confirmou zero fixtures sint?ticas residuais nos marcadores verificados. Nenhum segredo foi registrado.
