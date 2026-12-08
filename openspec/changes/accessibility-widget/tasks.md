# Tasks

## 1. Widget de escala

- [x] 1.1 Criar o componente isolado com os três botões, valores permitidos de 90% a 130% em passos de 10%, limites desabilitados e nomes acessíveis; verificar foco e acionamento com teclado nativo por inspeção do markup e build de produção.
- [x] 1.2 Aplicar a escala ao elemento raiz e persistir/restaurar o valor em `localStorage`, validando dados inválidos e indisponibilidade do armazenamento para manter fallback em 100%; confirmar os caminhos de fallback no código e compilar a produção.

## 2. Integração global

- [x] 2.1 Montar o widget uma única vez em `App.jsx`, fora dos ramos condicionais; verificar pela composição do wrapper global e build de produção que acompanha qualquer tela ou estado renderizado por `AppContent`.
- [ ] 2.2 Verificar visualmente as escalas mínima, padrão e máxima em login e nos três perfis, observando conteúdo, rolagem e controles flutuantes sem alterações nos estilos existentes das telas.
