# Tasks

## 1. Consultas no back-end

- [x] 1.1 Implementar consulta exata por CPF normalizado e prontuário, com DTO mínimo; verificar entradas formatadas, ausência, prontuário nulo e validação em testes.
- [x] 1.2 Expor catálogo de procedimentos ativos à secretaria; testar ativos, inativos, lista vazia e autorização.
- [x] 1.3 Verificar em testes de controller os perfis permitidos e não autenticados e preservar consumidores existentes da consulta de CPF.
- [x] 1.4 Testar regressão do POST de fila com pacienteId e procedimentoId e registrar os resultados. Teste FilaEsperaControllerTest aprovado no Maven.

## 2. Modal e cadastro

- [x] 2.1 Integrar consultas ao serviço frontend e tratar carregamento, erros e respostas antigas; verificar os estados correspondentes.
- [x] 2.2 Implementar alternância, máscara, busca, cartão e troca de paciente; verificar ausência e bloqueio de envio sem seleção.
- [x] 2.3 Adicionar ação pós-cadastro para abrir a triagem com paciente pré-selecionado; verificar os fluxos integrado e independente.
- [x] 2.4 Substituir código pelo select de procedimentos ativos e atualizar subtítulo; verificar payload, catálogo vazio e erro.
- [ ] 2.5 Ajustar estilos e acessibilidade do modal e verificar teclado, rótulos e mensagens em tela estreita.

## 3. Integração

- [ ] 3.1 Executar testes relevantes e verificar ponta a ponta busca por ambos identificadores, cadastro para triagem e criação da fila; registrar resultados.
