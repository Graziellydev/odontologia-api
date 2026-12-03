# Proposal

## Why

A suíte atual contém oito métodos E2E que cobrem fluxos importantes, mas deixa lacunas em validações negativas, controle de acesso por navegação direta, gestão de agenda, encerramento clínico e indicadores gerenciais. Ampliar a cobertura para os casos TC-E2E-09 a TC-E2E-28 torna verificáveis esses comportamentos na interface real e dá continuidade à suíte já isolada.

## What Changes

- Especificar vinte cenários novos e distintos, numerados TC-E2E-09 a TC-E2E-28, para autenticação e RBAC, pacientes, solicitações, agenda, faltas, prontuário e painel do coordenador.
- Substituir a busca/triagem por prefixo (já coberta) por TC-E2E-15 de filtros da grade semanal por disciplina e situação; validar persistência de TC-E2E-13 por consulta de verificação, sem depender de tela de listagem de pacientes, e documentar a matriz dos oito métodos atuais.
- Definir comportamento determinístico para WebDriverWait/ExpectedConditions, execução headless configurável e execução visível para demonstração.
- Exigir fixtures sintéticas identificáveis e limpeza controlada, sem escrita em dados permanentes de homologação; quando a limpeza não for garantida, usar banco descartável/isolado.
- Parametrizar a origem do frontend e manter compatibilidade com os serviços locais existentes (Vite em 5173 e backend em 8080 no proxy de desenvolvimento).

## Capabilities

### New Capabilities

- `e2e-clinical-workflows`: Contratos observáveis e rastreáveis para os fluxos sistêmicos de autenticação, secretaria, aluno, prontuário e coordenação exercitados pelo navegador.

### Modified Capabilities

Nenhuma especificação principal existente foi encontrada em `openspec/specs/`; esta mudança introduz uma capacidade nova.

## Impact

Impacta os testes Selenium existentes em `backend/src/test/java/.../e2e`, a configuração de execução dos testes no Maven e a interface React acessada em navegador. A suíte atual usa Selenium Java com EdgeDriver, contém esperas explícitas em alguns fluxos e cria fixtures com UUID via conexão JDBC; um caso de prontuário usa H2 isolado. Não há arquivo `.env` na raiz do projeto. Contas seed são descritas em V19, mas os artefatos não registrarão credenciais; as novas provas devem usar credenciais fornecidas pelo ambiente de teste ou fixtures efêmeras. A capacidade nova deve somar vinte casos distintos aos oito existentes, totalizando 28.
