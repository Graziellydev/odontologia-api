# Requisitos da tela Visão geral da Secretaria

Use este documento junto com a imagem de referência `Captura de tela 2026-11-30 105000.png` para implementar a tela **Visão geral** no projeto Odonto Uni.

## Pedido de implementação

Implemente uma tela inicial funcional para o perfil Secretaria, seguindo a organização visual da imagem anexada e os padrões já existentes no front-end. A tela deve usar dados verdadeiros retornados pelo sistema. Não invente números ou registros de demonstração.

**Não inclua o botão laranja “Novo agendamento”.** O acesso e a criação de agendamentos já existem na área própria de Agendamentos. Não duplique essa ação no painel.

Altere somente o necessário para esta tela e sua integração. Preserve as funcionalidades e rotas existentes das demais áreas.

## Referência visual

Reproduzir a composição da imagem, adaptada aos dados reais e à identidade visual atual:

1. Cabeçalho com saudação personalizada e texto curto de contexto.
2. Quatro cartões de indicadores na primeira linha:
   - Atendimentos hoje, com divisão por turno quando disponível.
   - Pacientes na fila de espera, com quantidade prioritária quando disponível.
   - Agendamentos em triagem, se houver um estado equivalente no domínio.
   - Taxa de confirmação, com numerador e denominador visíveis.
3. Coluna principal com “Agenda de hoje”, mostrando os próximos atendimentos.
4. Coluna lateral com “Atenção necessária”, contendo pendências relevantes e acionáveis.
5. Área “Fila por prioridade”, exibindo distribuição atual por níveis de urgência.
6. Cartão “Disponibilidade por turno”, com ocupação/capacidade e vagas restantes de manhã e tarde, somente se houver uma fonte confiável desses dados.
7. Rodapé discreto com identificação institucional, se consistente com as demais telas.

Use cartões claros, fundo cinza muito suave, bordas finas, cantos arredondados e tipografia consistente com as páginas Secretaria. Use laranja para ação/ênfase, verde para confirmações e estados positivos, e cores semânticas acessíveis para alertas. Não dependa apenas da cor para comunicar estados.

## Comportamento e navegação

- O item “Visão geral” do menu deve abrir esta tela e aparecer selecionado quando ela estiver ativa.
- A saudação deve usar o nome da pessoa autenticada; usar um texto neutro se o nome não estiver disponível.
- A data deve ser a data local da clínica, sem deslocamento de dia por conversão UTC.
- A agenda de hoje deve listar atendimentos futuros primeiro e permitir abrir a consulta ou a área Agenda correspondente, respeitando as permissões existentes.
- “Ver agenda” deve navegar para a área Agenda, se esse link existir no desenho final. Não criar links sem destino funcional.
- Pendências devem levar à tela correspondente (Solicitações, Pacientes, Agendamentos ou Comunicação) quando existir destino apropriado.
- A lista de atendimentos deve ter limite visual razoável e link para ver a agenda completa. Se estiver vazia, mostrar estado vazio explicativo.
- A tela deve oferecer atualização dos dados, com indicação de carregamento e feedback acessível de erro/recuperação.
- Ao trocar de área no menu, não manter a Visão geral sobreposta às outras páginas.
- **Não renderizar “Novo agendamento”, outro botão laranja de criação ou atalho redundante para criar consulta.**

## Requisitos de dados e integração

- Antes de criar chamadas, inspecionar endpoints e serviços existentes para consultas, agenda oficial, fila, solicitações e disponibilidade.
- Reutilizar serviços/endpoints já disponíveis. Não alterar contratos do backend sem necessidade demonstrada.
- Se um indicador não tiver fonte de dados existente, não fabricar valor: omitir o indicador ou exibir indisponibilidade de forma clara, conforme o restante do painel.
- Não calcular taxa de confirmação com denominador zero. Definir no código/documentação quais status contam como confirmados e quais consultas entram no denominador.
- “Atendimentos em triagem” só pode ser mostrado se houver um estado de domínio claramente equivalente. Não confundir pacientes na fila com agendamentos em triagem.
- Prioridade deve seguir a regra oficial já usada na fila, sem criar ordenação concorrente.
- Disponibilidade deve distinguir capacidade total, ocupada e livre e respeitar a data/turno. Não inferir que existe vaga a partir de dados incompletos.
- Tratar respostas vazias, campos nulos, falha de rede, sessão expirada e acesso negado sem quebrar o restante da tela.
- Não expor dados clínicos sensíveis em cartões agregados. Na agenda, mostrar apenas os dados necessários ao perfil autorizado.

## Estados da interface

Implementar estados separados para:

- carregamento inicial;
- dados carregados;
- lista sem atendimentos/pendências;
- erro ao carregar, com ação para tentar novamente;
- atualização em andamento sem apagar dados válidos já exibidos, se possível.

Evitar `NaN`, `undefined`, datas inválidas, contadores negativos e cartões vazios sem explicação.

## Responsividade e acessibilidade

- Desktop: quatro indicadores em linha quando houver largura; agenda principal e cartões laterais em duas colunas.
- Tablet e celular: cartões e colunas empilhados sem rolagem horizontal da página.
- Ações com elementos semânticos, foco de teclado visível e nomes acessíveis para ícones.
- Contraste suficiente para texto, estados e controles.
- Respeitar preferências de movimento reduzido, se houver animações.

## Restrições de escopo

- A solicitação é para o front-end da tela Visão geral, com integração aos dados já oferecidos pela API.
- Não redesenhar a sidebar/topbar global.
- Não alterar as telas de Agendamentos, Agenda, Fila, Pacientes, Solicitações ou Comunicação, exceto o mínimo necessário para a navegação até elas.
- Não incluir o botão “Novo agendamento”.
- Não inserir dados fictícios para preencher cartões.

## Critérios de aceite

1. A opção “Visão geral” abre o painel da Secretaria e aparece ativa.
2. O layout segue a composição da referência sem o botão laranja “Novo agendamento”.
3. Cada dado exibido vem de serviço/API existente e tem significado verificável.
4. Quando um dado não pode ser obtido, a tela explica a indisponibilidade sem inventar valores.
5. Agenda e pendências têm navegação funcional para as áreas correspondentes.
6. Carregamento, erro, vazio e atualização são apresentados corretamente.
7. O layout funciona em desktop, tablet e celular sem quebrar a estrutura.
8. As outras áreas da Secretaria continuam funcionando e mantendo suas rotas atuais.
9. A implementação não inclui alterações de backend sem necessidade e justificativa.
10. A implementação é validada com o comando de build do front-end e as verificações já existentes no projeto, sem adicionar testes novos sem solicitação.

## Instrução para iniciar a implementação

Ao enviar este documento e a imagem, peça: **“Implemente a tela Visão geral da Secretaria conforme estes requisitos e a imagem. Inspecione os serviços/endpoints existentes, não invente dados e não inclua o botão laranja ‘Novo agendamento’. Faça as alterações necessárias no front-end, valide o build e me informe os arquivos alterados e limitações encontradas.”**
