# Design

## Context

See `proposal.md` for motivation and `specs/e2e-clinical-workflows/spec.md` for acceptance behavior. A inspeção encontrou oito métodos Selenium em `backend/src/test/java/br/com/unicatolica/odontologia_api/e2e`: testes separados de login inválido, login nos três perfis, cadastro, triagem, aprovação/agendamento, falta/reagendamento, prontuário/adendo e privacidade/comunicação. A maioria instancia `EdgeDriver`, usa `http://localhost:5173/` e algumas classes acessam o banco com `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`; o teste de prontuário usa H2 em memória isolado. O frontend Vite encaminha chamadas para o backend local em 8080. Não há `.env` no diretório raiz.

## Goals / Non-Goals

**Goals:**

- Entregar vinte casos novos TC-E2E-09 a TC-E2E-28, com IDs estáveis e uma diferença observável em relação aos oito métodos atuais.
- Reutilizar Selenium Java e os perfis reais da aplicação, mantendo os fluxos na interface web.
- Centralizar URL, browser, modo headless e tempos de espera para que CI e demonstração executem os mesmos critérios.
- Isolar dados mutáveis da homologação e permitir repetição dos casos sem colisões.

**Non-Goals:**

- Reescrever os oito métodos existentes ou alterar comportamento da aplicação fora dos fluxos explicitados na spec.
- Usar ChromeDriver como requisito: o código atual usa EdgeDriver; a escolha é manter o navegador já adotado e configurá-lo.
- Automatizar inicialização/deploy dos serviços frontend e backend.
- Usar serviços externos de mensagens ou incluir credenciais em código, planilhas, logs ou artefatos OpenSpec.

## Decisions

### Matriz de não sobreposição com os oito métodos existentes

| Método existente | Cobertura já presente | Cobertura nova que não deve ser reimplementada como duplicata |
|---|---|---|
| `SeleniumLoginE2ETest.loginInvalidoEBloqueioDoIdentificadorFicticio` | Identificador inexistente, alerta de erro e limitação após tentativas repetidas | TC-E2E-09 usa conta ativa existente com senha errada e verifica que nenhum estado autenticado é criado |
| `SeleniumLoginPerfisE2ETest.loginValidoNosTresPerfis` | Login válido e perfil salvo para ALUNO, SECRETARIA e COORDENADOR | TC-E2E-10/11 testam entrada direta em páginas não autorizadas; TC-E2E-12 testa logout e retorno pelo histórico |
| `SeleniumCadastroPacienteE2ETest.cadastraPacienteEMostraToast` | Cadastro de paciente, toast e posição do toast; registro é removido na limpeza | TC-E2E-13 acrescenta recarga da tela e confirmação independente por CPF; TC-E2E-14 valida CPF rejeitado sem perder entradas |
| `SeleniumTriagemE2ETest.buscaPorPrefixoERegistraTriagem` | Pesquisa dinâmica por prefixos de CPF/prontuário e criação de item na fila | Nenhum dos novos IDs repete pesquisa ou criação de triagem; TC-E2E-15 filtra a grade semanal e TC-E2E-16 limita-se a filtros/ordenação da fila |
| `SeleniumAgendamentoSolicitacaoE2ETest.secretariaAprovaSolicitacaoEAgendaPaciente` | Solicitação pré-criada como fixture, aprovação pela Secretaria e agendamento da fila | TC-E2E-17 cria solicitação pela interface de ALUNO; TC-E2E-18 verifica o resultado no perfil do aluno após recarga; TC-E2E-19 trata recusa; TC-E2E-22 verifica persistência da ocupação e indisponibilidade da vaga após recarga |
| `SeleniumFaltaE2ETest.faltaRetornaPacientePrioritarioEPermiteReagendar` | Registra falta, verifica prioridade de reagendamento e conclui reagendamento para vaga livre | TC-E2E-24 cobre validação de justificativa; TC-E2E-25 tenta vaga ocupada e confirma rejeição sem novo vínculo |
| `SeleniumProntuarioH2E2ETest.clinicaComEvolucaoImutavelEAdendo` | Abre prontuário do turno, marca d'água, salva evolução assinada, verifica imutabilidade no banco e inclui um adendo | TC-E2E-26 consulta histórico cronológico somente leitura; TC-E2E-27 verifica ordem de múltiplos adendos e assinatura após reabertura |
| `SeleniumPrivacidadeComunicacaoE2ETest.perfisNaoLeemProntuarioEComunicacaoMostraLink` | Resposta 403 de leitura individual para Secretaria/Coordenador, link de comunicação e painel vazio do aluno | TC-E2E-10/11 verificam autorização de rota por interface; TC-E2E-28 verifica encerramento com retorno e indicadores consolidados após a alteração |

Os identificadores dos oito testes atuais permanecem anteriores à faixa TC-E2E-09 a TC-E2E-28. Uma matriz/reporte de execução deve distinguir casos antigos e novos e associar cada novo ID ao método correspondente; a soma esperada é 28 casos distintos.

### Inventário dos métodos Selenium

| ID | Classe e método |
|---|---|
| TC-E2E-01 | `SeleniumLoginE2ETest.loginInvalidoEBloqueioDoIdentificadorFicticio` |
| TC-E2E-02 | `SeleniumLoginPerfisE2ETest.loginValidoNosTresPerfis` |
| TC-E2E-03 | `SeleniumCadastroPacienteE2ETest.cadastraPacienteEMostraToast` |
| TC-E2E-04 | `SeleniumTriagemE2ETest.buscaPorPrefixoERegistraTriagem` |
| TC-E2E-05 | `SeleniumAgendamentoSolicitacaoE2ETest.secretariaAprovaSolicitacaoEAgendaPaciente` |
| TC-E2E-06 | `SeleniumFaltaE2ETest.faltaRetornaPacientePrioritarioEPermiteReagendar` |
| TC-E2E-07 | `SeleniumProntuarioH2E2ETest.clinicaComEvolucaoImutavelEAdendo` |
| TC-E2E-08 | `SeleniumPrivacidadeComunicacaoE2ETest.perfisNaoLeemProntuarioEComunicacaoMostraLink` |
| TC-E2E-09–12 | `SeleniumAutenticacaoAcessoE2ETest` (quatro métodos, um ID por método) |
| TC-E2E-13–14 | `SeleniumPacientePersistenciaE2ETest` (dois métodos) |
| TC-E2E-15–16 | `SeleniumFiltrosAgendaFilaE2ETest` (dois métodos) |
| TC-E2E-17–19 | `SeleniumSolicitacoesClinicasE2ETest` (três métodos) |
| TC-E2E-20–25, 28 | `SeleniumAgendaFaltasRetornoE2ETest` (sete métodos) |
| TC-E2E-26–27 | `SeleniumProntuarioH2E2ETest` (dois métodos adicionais) |

Cada método tem um `@DisplayName` com o ID acima. A faixa nova contém vinte métodos: 4 + 2 + 2 + 3 + 7 + 2 = 20; somada aos oito métodos existentes, resulta em 28 IDs sem reutilização.

### Manter o WebDriver e concentrar configuração

Manter Selenium Java e EdgeDriver para aproveitar o driver presente nos testes. Introduzir leitura centralizada das propriedades `selenium.baseUrl` (padrão `http://localhost:5173/`), `selenium.headless` (padrão adequado à execução automatizada) e timeout explícito. `-Dselenium.headless=true` deve ocultar a janela; a propriedade falsa deve permitir demonstração visível. Não fixar `--headless=new` em cada método. Uma alternativa seria trocar todos os testes para ChromeDriver; isso adicionaria mudança de navegador e ambiente sem benefício necessário para o escopo.

### Fixtures de perfil e dados sintéticos

Usar contas de teste dos perfis SECRETARIA, ALUNO e COORDENADOR disponibilizadas pelo ambiente a partir dos usuários seed V19. Buscar identificadores e senhas apenas em variáveis de ambiente/secret store; nunca imprimir valores ou copiá-los para arquivos. Para fluxos que exigem dados próprios, criar fixtures sintéticas com UUID por execução, associar todos os registros filhos ao identificador criado e limpar em ordem de dependência em `finally`. Usar um banco dedicado à suíte (`E2E_DB_URL`, `E2E_DB_USERNAME`, `E2E_DB_PASSWORD`) em vez de direcionar mutações ao banco compartilhado de homologação. Testes que não precisem de fixtures no banco devem permanecer independentes dele. Manter o H2 isolado do teste de prontuário existente até eventual migração deliberada.

Uma alternativa seria usar os dados de homologação para todos os cenários; isso não permite reexecução segura nem garante que os casos deixem o ambiente sem alterações. Se as contas seed não estiverem disponíveis no ambiente de teste, falhar com mensagem que cite somente o nome da variável ausente ou utilizar fixture efêmera isolada, sem expor segredos.

### Aguardar condições observáveis

Criar helpers pequenos para login por perfil, espera de elemento/toast, navegação por rota e limpeza de fixtures. Usar `WebDriverWait` e `ExpectedConditions` para atualização assíncrona da UI, disponibilidade de opções e desaparecimento de modais; não usar sleeps fixos. Para persistência, combinar confirmação visual com recarga da página e leitura pela interface; consultar o banco apenas quando a aceitação exigir estado relacional não exposto pela UI, como ausência de vínculo duplicado. Uma alternativa de aguardar tempos fixos é mais simples, mas causa flakiness diante de variações de rede e renderização React/Axios.

### Pré-condições dos serviços

Os testes assumem frontend e backend ativos e acessíveis pela URL configurada. Antes da suíte, verificar conectividade com o frontend e com o proxy/API configurado; reportar claramente a URL que não respondeu e encerrar sem iniciar processos externos. A URL do frontend é configurável para manter o Vite local como padrão e permitir execução em ambiente de demonstração.

## Risks / Trade-offs

- [Contas seed podem não existir ou ter senha alterada no ambiente] → Receber segredos por variáveis de ambiente, validar perfil/ativação sem exibir credenciais e permitir fixtures efêmeras em banco isolado.
- [Uma variável de banco pode apontar para homologação compartilhada] → Usar namespace `E2E_DB_*`, documentar o banco dedicado como pré-condição e bloquear a suíte se a configuração segura estiver ausente; não reaproveitar `DB_*` implicitamente para operações mutáveis.
- [Alterações de UI podem invalidar seletores] → Preferir rótulos acessíveis, roles e nomes estáveis; centralizar seletores em Page Objects e manter asserções focadas no comportamento.
- [Cenários compostos podem falhar por estado residual] → Cada método recebe fixtures exclusivas e limpeza verificável; conflito em cleanup deve falhar o teste com IDs sintéticos, sem incluir dados sensíveis.

## Migration Plan

1. Adicionar configuração e helpers compatíveis com a suíte atual, mantendo as oito classes existentes executáveis.
2. Preparar banco E2E isolado, contas por perfil via ambiente e serviços frontend/backend ativos; executar primeiro os novos testes contra dados sintéticos.
3. Rodar separadamente os 20 novos casos e os oito atuais; consolidar os resultados pela matriz de IDs e confirmar total de 28 casos.
4. Em falha de adoção, remover as novas classes/configuração e preservar os testes atuais. Não há migração de dados de produção nem mudança de schema necessária para esta expansão de testes.
