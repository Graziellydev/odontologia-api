# Proposal

## Why

A busca exata e o encaminhamento após cadastro impõem etapas extras à secretaria. Confirmações aparecem em posições diferentes entre telas, dificultando a previsibilidade da interface.

## What Changes

- Substituir a busca exata da triagem por pesquisa dinâmica de prefixo de CPF ou prontuário e seleção de um resultado.
- Manter o cadastro na mesma tela após salvar, remover o atalho para triagem e mostrar confirmação em toast reutilizável no canto inferior direito.
- Auditar confirmações em todas as telas e padronizar os fluxos de formulário indicados da secretaria, preservando erros, orientações e comprovantes úteis.
- **BREAKING**: o contrato de busca para triagem passa de resultado único por `tipo` e `valor` para lista por termo; atualizar cliente e testes coordenadamente, preservando os demais endpoints e o POST da fila.

## Capabilities

### New Capabilities

- `consulta-triagem`: busca autorizada de pacientes por prefixo para triagem.
- `selecao-paciente-triagem`: escolha dinâmica de paciente no modal.
- `notificacoes-confirmacao`: confirmação reutilizável e fluxo de cadastro da secretaria.

### Modified Capabilities

Nenhuma especificação principal existe atualmente. `consulta-triagem` e `selecao-paciente-triagem` também constam no change anterior ainda não arquivado: este change substitui os requisitos conflitantes, e o arquivamento/sincronização deverá reconciliá-los sem sobrescrever comportamentos preservados.

## Impact

Controller, serviço, repositório e testes de pacientes; `FilaEspera`, cadastro, serviços React, componentes de secretaria e testes. O catálogo de procedimentos ativos e o POST por IDs permanecem. O inventário das demais telas orienta trabalho posterior sem alterar automaticamente seus fluxos nesta mudança.
