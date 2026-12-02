# Design

## Context

O webhook aceita token vazio e pode alterar consultas; login não limita falhas. A sessão já usa CSRF e rotação de ID. O coordenador atualmente lê histórico individual. Hikari tem quatro conexões e houve timeout intermitente no Supabase. O relatório de segurança antigo sobre CSRF está desatualizado.

Testes existentes incluem segurança, autenticação, prontuário, fila, consultas, solicitações, notificações e frontend rf004/rf009/rf010/rf016/triagem/agenda; a correspondência completa de RF005–RF008, RNF002, RNF003 e LGPD exige rastreamento por cenário, não inferência pelo nome. RF015 e Visão Geral são exclídos.

## Goals / Non-Goals

**Goals:** evidência reproduzível com dados sintéticos, autorização explícita e preservação de integridade.

**Non-Goals:** inferir capacidade de produção a partir de H2; modificar V1–V20 ou `../../../.env`; testar carga no Supabase compartilhado.

## Decisions

- Webhook falha fechado com comparação constante; token fixo exclusivamente no perfil de teste. Em produção a ausência do segredo impede processamento. Alternativa permissiva rejeitada.
- Limitador por par IP e identificador normalizado, apenas falhas, janela e limite configuráveis, 429 após limite excedido e limpeza após sucesso. Estado local por processo como recuperação existente; para múltiplas instâncias exigir armazenamento compartilhado antes de depender do limite global. Não registrar senha ou identificador bruto.
- Auditar legado apenas com contagem: `SELECT count(*) FROM usuarios WHERE senha_hash IS NOT NULL AND senha_hash !~ '^[$]2[aby][$][0-9]{2}[$]';` Validar formato e casos anômalos antes de classificar. Marco proposto: inventário antes do deploy, migração/reset das contas em até 30 dias, revisão em 60 dias e remoção do fallback após 90 dias somente após zerar pendências e aprovação operacional. Não imprimir hashes.
- Ativar `spring.flyway.validate-on-migrate=true`, conservar IPv4 no plugin e Hikari máximo 4; `http-only=true`, `same-site=lax`, `secure=${SESSION_COOKIE_SECURE:false}` com true sob HTTPS. Validar antes de implantar e não usar repair automático.
- Negar leitura individual ao coordenador conforme TS-07, em conflito com o comportamento existente; revisar contratos e testes de leitura, sem restringir relatórios agregados.
- A verificação dos usuários da V19 no Supabase de homologação é somente leitura, incluindo perfis e BCrypt; a reaplicação idempotente da V19 ocorre em H2 em memória e integra o `mvn test` padrão. Nunca reaplicar a V19 no Supabase para esse teste.
- Selenium Java em escopo test, tag e perfil `-Pe2e`; usar dados sintéticos identificados e navegador headless. O Supabase do `../../../.env` foi autorizado como homologação acadêmica: remover somente os registros criados pela suíte e preservar dados iniciais V10/V19/V20. Quando triggers de imutabilidade impedirem limpeza segura, usar ambiente descartável isolado, sem DROP/TRUNCATE no banco autorizado.
- Benchmark local com mock ou banco isolado, usuários autorizados, aquecimento, estágios 10/25/50, duração e taxa de chegada documentadas, repetição e métricas por endpoint. As rotas indicadas no pedido devem ser corrigidas para contratos reais: login `/api/auth/login`; descobrir rota real de pacientes do turno e não tratar 404 como sucesso. Resultados: pendentes de execução. Quatro conexões são limite concorrente por instância, não RPS; H2/mock não estima capacidade do Session Pooler remoto.
- Gerador openpyxl consome catálogo versionado e relatórios reais de execução; ausências são não executadas. Planilhas incluem ID, requisito, módulo, cenário, pré-condições, dados, passos, esperado, obtido, status e origem, mais resumo com exclusões e indicadores disponíveis. Não incluir dados reais ou segredos.

## Risks / Trade-offs

- [Limite local reinicia e não é global] → documentar e exigir solução compartilhada para múltiplas instâncias.
- [Retirada de acesso da coordenação quebra fluxo existente] → validar interface e comunicação de mudança.
- [Banco real tem triggers e isolamento diferentes de H2] → integração em PostgreSQL descartável e não extrapolar benchmark.
- [Histórico pode conter credenciais] → verificar rotação sem exibir segredos; propor rotação operacional se ainda pendente.
- [Flyway pode falhar por rede ou checksum] → diagnosticar separadamente, sem desabilitar validação automaticamente.

## Benchmark local executado em 30/11/2026

Windows 11 amd64, JVM 25.0.4.1; servidor Tomcat local, H2 em memória e serviços de autenticação/persistência simulados, respostas de lista vazias. Dois estágios de 2 segundos após aquecimento de 1 segundo para cada rota e 10, 25 e 50 usuários; modelo de usuários fechados. O arquivo `docs/testes/benchmark-local.json` contém todos os 24 resultados individuais, duração, média, p95, p99 e erros. Não houve erro HTTP nos estágios.

| Rota com 50 usuários | RPS (duas repetições) | Média ms | p95 ms | p99 ms |
|---|---:|---:|---:|---:|
| POST `/api/auth/login` | 3150–4144 | 11,99–15,59 | 28,79–35,80 | 51,67–55,39 |
| GET `/api/fila-espera` | 9223–9521 | 5,22–5,37 | 9,77–10,87 | 30,95–35,60 |
| GET `/api/pacientes` | 12568–14991 | 3,33–3,96 | 5,61–7,37 | 8,13–13,81 |
| GET `/api/retornos/meus-atendimentos` | 13105–14223 | 3,46–3,80 | 6,02–6,77 | 11,25–11,64 |

Esses resultados não medem consultas reais, BCrypt ou conexão de rede; respostas vazias e serviços simulados elevam artificialmente a vazão. O limite Hikari de quatro conexões por instância limita apenas o paralelismo de operações que usam o banco; não equivale a quatro requisições por segundo. Como os serviços medidos não consultam o banco remoto, não é possível estimar o efeito real do Session Pooler com esses números. Os estágios curtos são uma medição exploratória, não uma capacidade sustentada de produção.

## Migration Plan

## Evidência clínica TS-06

O cenário Selenium TS-06 foi executado com servidor real em H2 em memória, sem credenciais ou conexão ao Supabase. O login, consulta, evolução assinada e adendo usam os serviços e persistência reais da aplicação. A função de permissão e os gatilhos de imutabilidade no H2 são implementações locais de teste, não os gatilhos PostgreSQL; o cenário não comprova a equivalência integral desses mecanismos. O esquema mínimo não contempla módulos acadêmicos alheios ao fluxo clínico, cujas consultas de segundo plano podem responder erro no perfil isolado.

As sete classes Selenium de homologação foram executadas duas vezes consecutivas, com 7/7 aprovadas em cada execução e limpeza sem erros; TS-06 foi executado separadamente no H2. A suíte frontend gerou relatório JUnit com 88 casos aprovados. A execução mais recente do backend usou `mvnw.cmd -o -Dspring.profiles.active=supabase-test -Dtest=*,!ProntuarioSupabaseIntegrationTest test`: 264 testes, zero falhas, erros ou ignorados. A classe clínica remota foi excluída após rejeição da revisão automática; a validação alternativa foi feita com EXPLAIN somente leitura e a escrita clínica foi exercitada no H2. Relatórios dessa classe de execuções anteriores não representam uma nova execução. O benchmark local anterior está registrado na seção própria e não mede a capacidade do Supabase.

Configurar segredos e HTTPS antes de ativar fail-closed e Secure; validar migrations sem alterá-las, implantar com testes e monitorar 401/429. Reverter aplicação/configuração se necessário sem repair ou alteração de migrations; manter token e proteção de dados. Registrar resultados e evidências após execução real.
