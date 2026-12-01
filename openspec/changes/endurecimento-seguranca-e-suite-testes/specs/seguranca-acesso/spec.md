# Spec Delta

## Purpose

Proteger autenticação, dados clínicos e integridade das migrações do sistema.

## ADDED Requirements

### Requirement: Webhook autenticado
O webhook SHALL exigir token configurado e correspondente ao cabeçalho.

#### Scenario: Token ausente ou inválido
- **WHEN** o token configurado ou recebido estiver vazio, ou não coincidir
- **THEN** retorna 401 sem processar dados.

#### Scenario: Token válido
- **WHEN** o token recebido coincide com o configurado
- **THEN** o processamento autorizado ocorre.

### Requirement: Limitação de falhas no login
O sistema SHALL limitar falhas por par IP e identificador normalizado em janela e limite configuráveis.

#### Scenario: Limite excedido
- **WHEN** o limite de falhas for excedido dentro da janela
- **THEN** o login recebe 429 temporariamente.

#### Scenario: Login válido
- **WHEN** um login válido ocorre antes do bloqueio
- **THEN** o contador da chave é limpo.

### Requirement: Senhas legadas
O sistema SHALL converter senha legada para BCrypt após autenticação válida e registrar evento estruturado sem senha.

#### Scenario: Conversão de senha
- **WHEN** usuário com senha legada autentica com sucesso
- **THEN** o hash é atualizado e a conversão é auditada sem revelar credenciais.

### Requirement: Sessão e integridade
O sistema SHALL proteger sessão com HttpOnly, SameSite Lax e Secure configurável, preservar CSRF e validar checksums Flyway na migração.

#### Scenario: Configuração de produção
- **WHEN** Secure estiver habilitado sob HTTPS
- **THEN** o cookie de sessão possui Secure, HttpOnly e SameSite Lax.

#### Scenario: Checksum divergente
- **WHEN** uma migration aplicada possuir checksum divergente
- **THEN** a inicialização é interrompida pela validação.

### Requirement: Acesso ao prontuário
O sistema SHALL bloquear leitura clínica individual por SECRETARIA e COORDENADOR e permitir acesso ao ALUNO autorizado.

#### Scenario: Perfil sem acesso clínico
- **WHEN** secretaria ou coordenador solicita histórico individual
- **THEN** recebe 403 sem dados clínicos.

#### Scenario: Aluno autorizado
- **WHEN** aluno atende às regras de vínculo, rede e turno
- **THEN** o histórico autorizado é disponibilizado.
