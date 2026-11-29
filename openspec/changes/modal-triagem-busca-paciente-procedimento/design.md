# Design

## Context

V2 define `pacientes.cpf` como 11 dígitos únicos e `numero_prontuario` como varchar(30), único e anulável; Paciente mapeia este último como `numeroProntuario`. V9 adiciona detalhes da ficha e V13 adiciona UF. A busca atual por CPF delega diretamente ao repositório. V3 define `procedimentos` com nome, especialidade e ativo; V10 insere dados iniciais. O catálogo de solicitações exige turma e não é um catálogo geral para secretaria. A fila recebe IDs; o cadastro atual informa sucesso e limpa o formulário, sem fluxo para triagem.

## Goals / Non-Goals

**Goals:** Manter o contrato de criação e vincular escolhas confirmadas a IDs reais.

**Non-Goals:** Alterar regras clínicas existentes ou criar uma nova ficha de prontuário.

## Decisions

- Criar consultas GET restritas à secretaria, com DTO mínimo. Reaproveitar ou adaptar a busca CPF existente preservando seus consumidores; busca por prontuário usa comparação exata após aparar espaços, sem converter para número. Pesquisa por nome ou correspondência parcial foi descartada por permitir seleção ambígua.
- Consultar `procedimentos.ativo` diretamente para o catálogo geral; o catálogo por turma não representa todos os procedimentos disponíveis à secretaria.
- Guardar o objeto selecionado no estado do modal e invalidá-lo ao trocar paciente. Após cadastro, oferecer ação explícita para seguir à triagem usando a resposta do cadastro; não persistir dados sensíveis em URL ou armazenamento permanente.
- Carregar o catálogo na abertura e tratar carregamento, vazio e erro; conservar os demais campos e validações da fila.

## Risks / Trade-offs

- [Prontuário nulo] → Exibir ausência claramente e permitir busca por CPF.
- [Respostas assíncronas antigas] → Descartar respostas ultrapassadas após troca ou fechamento.
- [Catálogo muda durante uso] → Exibir erro do servidor e permitir atualizar a seleção.

## Migration Plan

Disponibilizar primeiro os GETs compatíveis e depois o frontend. Reverter o frontend e os endpoints adicionados se necessário; nenhuma migração de dados é prevista.
