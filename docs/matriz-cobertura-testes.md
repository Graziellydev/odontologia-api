# Matriz inicial de cobertura de testes

Escopo: RF004–RF010, RF016, RNF002, RNF003 e LGPD. A tela Visão Geral e Avaliação/Satisfação (RF015) estão excluídas. A existência de um teste não significa execução ou cobertura integral.

| Requisito | Evidência existente | Lacunas a verificar |
|---|---|---|
| RF004 | `AutorizacaoProntuarioServiceTest`, `ProntuarioSupabaseIntegrationTest`, `frontend/tests/rf004.test.mjs` | Fluxo Selenium real, rede e dados isolados; imutabilidade no banco de homologação |
| RF005 | `PacienteFichaFisicaTest`, `PacientePrefixoIntegrationTest`, `PacienteTriagemTest`, `frontend/tests/triagem.test.mjs` | Cadastro e busca Selenium real |
| RF006 | `FilaEsperaServiceTest`, `FilaEsperaControllerTest`, `ConsultaTriagemPermissoesTest`, `frontend/tests/triagem.test.mjs` | Fluxo completo Selenium e autorização cruzada |
| RF007 | `AgendamentoServiceTest`, `GestaoVagasServiceTest`, `VagaUniqueConstraintTest`, `frontend/tests/agenda-confirmacoes.test.mjs` | Fluxo com banco real e Selenium |
| RF008 | `MetaAlunoServiceTest` | Metas no navegador e autorização cruzada |
| RF009 | `Lembrete24hServiceTest`, `LinkWhatsappTest`, `WebhookWhatsappControllerTest`, `WebhookWhatsappPostgresIntegrationTest`, `frontend/tests/rf009.test.mjs` | Execução integrada isolada e Selenium |
| RF010 | `ConsultaFaltaServiceTest`, `RecusaSolicitacaoServiceTest`, `SolicitacaoPacientePermissoesTest`, `frontend/tests/rf010.test.mjs` | Fluxos Selenium de falta e reagendamento |
| RF016 | `AutenticacaoServiceTest`, `AutenticacaoSegurancaMvcTest`, `PasswordRecoveryIntegrationTest`, `LoginRateLimiterTest`, `frontend/tests/rf016.test.mjs` | Bloqueio e perfis em Selenium |
| RNF002 | `LoginRateLimiterTest`, `SecurityAuditIntegrationTest`, `SessionCookieIntegrationTest`, `FlywayChecksumTest` | Benchmark isolado e validação operacional de sessão/segurança |
| RNF003 | `ProntuarioSupabaseIntegrationTest`, `CidrMatcherTest`, `ProntuarioNetworkFilterTest` | Evidência real de imutabilidade e fluxo E2E |
| LGPD | `SecurityAuditIntegrationTest`, `AutorizacaoProntuarioServiceTest`, `ConsultaTriagemPermissoesTest` | Auditoria por objeto e perfis no banco e navegador |

Os arquivos `rf013.test.mjs` e os testes de satisfação existem, mas não são evidência para os requisitos acima. A execução e os resultados devem ser vinculados aos relatórios reais antes da geração das planilhas.

Em 30/11/2026, a suíte completa de backend com perfil `supabase-test` executou 268 testes, com 0 falhas, 0 erros e 0 ignorados. A auditoria Flyway passou e o teste da V19 no Supabase foi somente leitura; a idempotência da V19 também passou em H2. O frontend executou 87 testes com 0 falhas em execução anterior. Esses totais não incluem Selenium ou benchmark, ainda pendentes.
