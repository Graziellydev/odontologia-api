# Design

## Context

Consulte `proposal.md` e `specs/interface-scaling/spec.md`. O frontend usa React 19 com Vite e monta `App` a partir de `main.jsx`. `App.jsx` controla os estados globais de sessão e decide entre login, telas de estado e os três layouts autenticados. Os layouts de perfil são separados, portanto inserir o controle neles individualmente duplicaria a integração.

## Goals / Non-Goals

**Goals:**
- Aplicar e restaurar uma escala única no navegador, independente da tela ou do perfil atual.
- Manter a implementação isolada num componente novo e numa inclusão única no nível de `App`.

**Non-Goals:**
- Alterar tipografia, criar tokens, revisar contraste ou reorganizar CSS das telas.
- Alterar autenticação, APIs, navegação dos perfis ou dependências.

## Decisions

### Montar o widget no componente `App`

Renderizar o widget uma única vez na composição de `App.jsx`, fora dos retornos condicionais de login, estados da sessão e perfis. Essa posição permite que o componente permaneça disponível no login e nos três perfis sem tocar nos seus shells. A alternativa de montar em `main.jsx` foi considerada; `App` é preferível por manter a interface no domínio React e evitar modificar a inicialização do ponto de entrada.

### Aplicar `zoom` no elemento raiz do documento

Usar a propriedade `style.zoom` de `document.documentElement` com valores percentuais inteiros permitidos (90, 100, 110, 120 ou 130). A escala do elemento raiz abrange os descendentes da interface, incluindo dimensões fixadas em pixels, sem refatorar CSS local. Uma transformação CSS foi considerada, mas transformações não alteram o fluxo do layout e podem deixar áreas clicáveis e rolagem desalinhadas.

### Persistir a preferência localmente

Ler a escala salva ao inicializar o widget, validar contra os valores permitidos e usar 100% para valor ausente ou inválido. Ao alterar a escolha, atualizar a escala do documento e gravar o valor no `localStorage`. A preferência é local ao navegador e não requer API nem sincronização entre dispositivos.

### Usar controles nativos e isolados

Criar um componente isolado com três botões HTML nativos, rótulos visuais `A-`, `100%` e `A+`, `aria-label` descritivo e desabilitação dos botões de incremento/decremento nos limites. A ordem natural do foco e o acionamento nativo por teclado atendem à navegação básica. O posicionamento flutuante e os estilos ficam limitados ao componente novo, sem seletores que refaçam estilos de páginas existentes.

## Risks / Trade-offs

- [A propriedade `zoom` pode produzir diferenças de comportamento em navegadores] → Aplicar somente percentuais inteiros e verificar visualmente a interface em navegador suportado.
- [Ampliar a página pode exigir mais rolagem e afetar regiões fixas] → Conferir login e cada perfil nos limites inferior e superior da escala.
- [O armazenamento local pode estar indisponível ou conter dado inválido] → Validar o valor ao ler e falhar de forma segura para 100% caso a leitura/gravação gere exceção.
