# Proposal

## Why

A aplicação não oferece um controle global para pessoas que precisam ampliar ou reduzir a interface. Um widget persistente e simples permitirá ajustar a escala em telas de login e nos três perfis sem retrabalhar os estilos de cada tela.

## What Changes

- Adicionar controles flutuantes para diminuir a escala, restaurar 100% e aumentar a escala, em passos de 10% dentro dos limites de 90% e 130%.
- Aplicar a escala ao documento raiz, incluindo elementos dimensionados com valores fixos em pixels, e persistir a escolha em `localStorage`.
- Disponibilizar os controles em todas as rotas/telas da aplicação por uma única montagem no nível superior.
- Identificar os três botões com `aria-label` e preservar sua operação por teclado como controles HTML nativos.
- Manter famílias de fonte e CSS das telas como estão; não criar tokens tipográficos globais nem refatorar estilos existentes.

## Capabilities

### New Capabilities
- `interface-scaling`: Ajuste global, persistente e acessível da escala visual da interface.

### Modified Capabilities

## Impact

- Frontend React/Vite: composição de `App` e novo componente isolado em `frontend/src`.
- Aplicação do zoom via `document.documentElement.style.zoom` (ou equivalente simples) e persistência local no navegador.
- Sem alterações na API, dependências, famílias tipográficas ou folhas de estilo existentes das telas.
