package br.com.unicatolica.odontologia_api.notificacoes.webhook;

import br.com.unicatolica.odontologia_api.notificacoes.service.Lembrete24hService;
import br.com.unicatolica.odontologia_api.notificacoes.service.NotificacaoConclusaoService;
import br.com.unicatolica.odontologia_api.notificacoes.repository.Lembrete24hRepository;
import br.com.unicatolica.odontologia_api.notificacoes.chamadas.ChamadaRapidaService;
import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static br.com.unicatolica.odontologia_api.CsrfTestSupport.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("supabase-test")
@TestPropertySource(properties = "app.whatsapp.webhook-token=rf009-webhook-test-token")
@EnabledIf("credenciaisDisponiveis")
class WebhookWhatsappPostgresIntegrationTest {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;
    @Autowired private Lembrete24hService lembretes;
    @Autowired private NotificacaoConclusaoService conclusao;
    @Autowired private ChamadaRapidaService chamadasRapidas;
    @Autowired private TemplateWhatsappService templatesWhatsapp;
    @MockitoSpyBean private Lembrete24hRepository lembreteRepository;

    private Long usuarioId;
    private Long pacienteId;
    private Long procedimentoId;
    private Long disciplinaId;
    private Long turmaId;
    private Long cadeiraId;
    private Long vagaId;
    private Long filaId;
    private Long consultaId;
    private Long notificacaoId;
    private Long consultaAmbiguaId;
    private Long vagaAmbiguaId;
    private Long cadeiraAmbiguaId;
    private Long notificacaoAmbiguaId;
    private String telefone;
    private LocalDate dataConsulta;
    private final List<Long> pacientesOferta = new ArrayList<>();
    private final List<Long> filasOferta = new ArrayList<>();
    private final List<String> telefonesOferta = new ArrayList<>();
    private final List<Long> consultasOferta = new ArrayList<>();
    private final List<Long> vagasOfertaExtra = new ArrayList<>();
    private final List<Long> cadeirasOfertaExtra = new ArrayList<>();
    private final List<Long> procedimentosOfertaExtra = new ArrayList<>();

    static boolean credenciaisDisponiveis() {
        Properties locais = new Properties();
        for (Path caminho : List.of(Path.of("../.env"), Path.of(".env"))) {
            if (Files.isRegularFile(caminho)) {
                try (var leitor = Files.newBufferedReader(caminho)) { locais.load(leitor); }
                catch (IOException erro) { return false; }
            }
        }
        return valorConfigurado(locais, "SUPABASE_TEST_JDBC_URL", "DB_URL")
                && valorConfigurado(locais, "SUPABASE_TEST_USERNAME", "DB_USERNAME")
                && valorConfigurado(locais, "SUPABASE_TEST_PASSWORD", "DB_PASSWORD");
    }

    private static boolean valorConfigurado(Properties locais, String especifico, String geral) {
        return List.of(especifico, geral).stream().anyMatch(chave -> {
            String valor = System.getenv(chave);
            if (valor == null || valor.isBlank()) valor = locais.getProperty(chave);
            return valor != null && !valor.isBlank();
        });
    }

    @BeforeEach
    void prepararFixture() {
        pacientesOferta.clear();
        filasOferta.clear();
        telefonesOferta.clear();
        consultasOferta.clear();
        vagasOfertaExtra.clear();
        cadeirasOfertaExtra.clear();
        procedimentosOfertaExtra.clear();
        String sufixo = UUID.randomUUID().toString().replace("-", "");
        String cpf = cpfDisponivel();
        telefone = telefoneDisponivel();
        dataConsulta = LocalDate.now().plusDays(1);

        usuarioId = inserirId("INSERT INTO usuarios (nome,email,senha_hash,perfil) VALUES (?,?,?,'ALUNO') RETURNING id",
                "RF009 aluno", "rf009-" + sufixo + "@test.invalid", "hash");
        pacienteId = inserirId("""
                INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade,uf)
                VALUES (?,?,DATE '1990-01-01',?,'Teste','Fortaleza','CE') RETURNING id
                """, "RF009 paciente", cpf, telefone);
        procedimentoId = inserirId("""
                INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe)
                VALUES (?,?,TRUE,TRUE) RETURNING id
                """, "RF009-" + sufixo, "Odontologia");
        disciplinaId = inserirId("INSERT INTO disciplinas (nome,periodo_curso) VALUES (?,5) RETURNING id",
                "RF009-" + sufixo);
        jdbc.update("INSERT INTO disciplina_procedimentos (disciplina_id,procedimento_id) VALUES (?,?)",
                disciplinaId, procedimentoId);
        turmaId = inserirId("""
                INSERT INTO turmas (disciplina_id,semestre_letivo,codigo_turma)
                VALUES (?,'2026.2',?) RETURNING id
                """, disciplinaId, "RF009-" + sufixo);
        cadeiraId = inserirId("INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", numeroCadeira());
        vagaId = inserirId("INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?,'MANHA') RETURNING id",
                cadeiraId, dataConsulta);
        filaId = inserirId("""
                INSERT INTO fila_espera (paciente_id,procedimento_id,dente,classe,nivel_urgencia,status_fila)
                VALUES (?,?,'11','I','ALTA','ALOCADO') RETURNING id
                """, pacienteId, procedimentoId);
        consultaId = inserirId("""
                INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,dente,classe,vaga_id,
                    fila_espera_id,status_consulta)
                VALUES (?,?,?,?,'11','I',?,?,'AGENDADO') RETURNING id
                """, pacienteId, usuarioId, turmaId, procedimentoId, vagaId, filaId);
    }

    @AfterEach
    void removerFixture() {
        if (pacienteId != null) jdbc.update("DELETE FROM notificacoes_whatsapp WHERE paciente_id=?", pacienteId);
        if (consultaId != null) {
            jdbc.update("DELETE FROM notificacoes_whatsapp WHERE consulta_id=?", consultaId);
            jdbc.update("DELETE FROM consulta_historico WHERE consulta_id=?", consultaId);
            jdbc.update("DELETE FROM consultas WHERE id=?", consultaId);
        }
        if (consultaAmbiguaId != null) {
            jdbc.update("DELETE FROM notificacoes_whatsapp WHERE consulta_id=?", consultaAmbiguaId);
            jdbc.update("DELETE FROM consulta_historico WHERE consulta_id=?", consultaAmbiguaId);
            jdbc.update("DELETE FROM consultas WHERE id=?", consultaAmbiguaId);
        }
        for (Long id : filasOferta) {
            jdbc.update("DELETE FROM notificacoes_whatsapp WHERE paciente_id IN "
                    + "(SELECT paciente_id FROM fila_espera WHERE id=?)", id);
            jdbc.update("DELETE FROM consulta_historico WHERE consulta_id IN "
                    + "(SELECT id FROM consultas WHERE fila_espera_id=?)", id);
            jdbc.update("DELETE FROM consultas WHERE fila_espera_id=?", id);
            jdbc.update("DELETE FROM fila_espera WHERE id=?", id);
        }
        for (Long id : consultasOferta) {
            jdbc.update("DELETE FROM notificacoes_whatsapp WHERE consulta_id=?", id);
            jdbc.update("DELETE FROM consulta_historico WHERE consulta_id=?", id);
            jdbc.update("DELETE FROM consultas WHERE id=?", id);
        }
        for (Long id : pacientesOferta) jdbc.update("DELETE FROM pacientes WHERE id=?", id);
        for (Long id : procedimentosOfertaExtra) jdbc.update("DELETE FROM procedimentos WHERE id=?", id);
        for (Long id : vagasOfertaExtra) jdbc.update("DELETE FROM vagas WHERE id=?", id);
        for (Long id : cadeirasOfertaExtra) jdbc.update("DELETE FROM cadeiras WHERE id=?", id);
        if (vagaAmbiguaId != null) jdbc.update("DELETE FROM vagas WHERE id=?", vagaAmbiguaId);
        if (cadeiraAmbiguaId != null) jdbc.update("DELETE FROM cadeiras WHERE id=?", cadeiraAmbiguaId);
        if (filaId != null) jdbc.update("DELETE FROM fila_espera WHERE id=?", filaId);
        if (vagaId != null) jdbc.update("DELETE FROM vagas WHERE id=?", vagaId);
        if (cadeiraId != null) jdbc.update("DELETE FROM cadeiras WHERE id=?", cadeiraId);
        if (turmaId != null) jdbc.update("DELETE FROM turmas WHERE id=?", turmaId);
        if (disciplinaId != null) jdbc.update("DELETE FROM disciplina_procedimentos WHERE disciplina_id=?", disciplinaId);
        if (procedimentoId != null) jdbc.update("DELETE FROM procedimentos WHERE id=?", procedimentoId);
        if (disciplinaId != null) jdbc.update("DELETE FROM disciplinas WHERE id=?", disciplinaId);
        if (pacienteId != null) jdbc.update("DELETE FROM pacientes WHERE id=?", pacienteId);
        if (usuarioId != null) jdbc.update("DELETE FROM usuarios WHERE id=?", usuarioId);
    }

    @Test
    void criaLembreteD1EImpedeDuplicidadeEmExecucoesConcorrentes() throws Exception {
        var candidatos = lembreteRepository.listarCandidatos(dataConsulta).stream()
                .filter(candidato -> consultaId.equals(candidato.consultaId())).toList();
        assertEquals(1, candidatos.size());
        // O serviço continuará exercitando o INSERT real e concorrente, mas só para a fixture.
        doReturn(candidatos).when(lembreteRepository).listarCandidatos(dataConsulta);
        var inicio = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeira = executor.submit(() -> { inicio.await(); return lembretes.processar(LocalDate.now()); });
            var segunda = executor.submit(() -> { inicio.await(); return lembretes.processar(LocalDate.now()); });
            inicio.countDown();
            primeira.get(15, TimeUnit.SECONDS);
            segunda.get(15, TimeUnit.SECONDS);
        }
        assertEquals(1, contar("LEMBRETE_24H"));
        assertEquals("PENDENTE", statusNotificacao("LEMBRETE_24H"));
    }

    @Test
    void lembreteSeguinteUsaModeloEditadoPersistido() {
        String templateInicial = jdbc.queryForObject(
                "SELECT conteudo FROM templates_mensagem WHERE codigo='LEMBRETE_24H'", String.class);
        try {
            jdbc.update("UPDATE templates_mensagem SET conteudo=? WHERE codigo='LEMBRETE_24H'",
                    "Olá {{nome_paciente}}: versão Secretaria {{data}} {{turno}}.");
            var candidatos = lembreteRepository.listarCandidatos(dataConsulta).stream()
                    .filter(candidato -> consultaId.equals(candidato.consultaId())).toList();
            assertEquals(1, candidatos.size());
            doReturn(candidatos).when(lembreteRepository).listarCandidatos(dataConsulta);

            assertEquals(1, lembretes.processar(LocalDate.now()));

            String mensagem = jdbc.queryForObject(
                    "SELECT conteudo_mensagem FROM notificacoes_whatsapp WHERE consulta_id=? AND tipo_mensagem='LEMBRETE_24H'",
                    String.class, consultaId);
            assertTrue(mensagem.contains("versão Secretaria"));
            assertTrue(mensagem.contains("RF009 paciente"));
        } finally {
            jdbc.update("UPDATE templates_mensagem SET conteudo=? WHERE codigo='LEMBRETE_24H'", templateInicial);
        }
    }

    @Test
    void endpointSecretariaPersisteModeloELeituraRetornaEdicao() throws Exception {
        String original = jdbc.queryForObject(
                "SELECT conteudo FROM templates_mensagem WHERE codigo='LEMBRETE_24H'", String.class);
        Long secretariaId = jdbc.queryForObject(
                "SELECT id FROM usuarios WHERE perfil='SECRETARIA' ORDER BY id LIMIT 1", Long.class);
        String email = jdbc.queryForObject(
                "SELECT email FROM usuarios WHERE id=?", String.class, secretariaId);
        String editado = "Olá {{nomePaciente}}. Confirme {{dataConsulta}}.";
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                email, null, List.of(new SimpleGrantedAuthority("SECRETARIA"))));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        try {
            mvc.perform(put("/api/notificacoes/modelos/LEMBRETE_24H")
                            .session(session).with(csrf()).contentType("application/json")
                            .content("{\"conteudo\":\"" + editado + "\"}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                    .andExpect(jsonPath("$.conteudo").value(editado))
                    .andExpect(jsonPath("$.atualizadoPorId").value(secretariaId));
            assertEquals(editado, templatesWhatsapp.listar().stream()
                    .filter(modelo -> modelo.codigo().equals("LEMBRETE_24H"))
                    .findFirst().orElseThrow().conteudo());
        } finally {
            jdbc.update("UPDATE templates_mensagem SET conteudo=?, atualizado_por_id=NULL, atualizado_em=now() "
                    + "WHERE codigo='LEMBRETE_24H'", original);
        }
    }

    @Test
    void confirmaConsultaPorEndpointERespostaDuplicadaNaoDuplicaHistorico() throws Exception {
        criarLembrete();
        postar("1", "CONFIRMADA");
        postar("SIM", "NAO_ENCONTRADA");

        assertEquals("CONFIRMADA_24H", jdbc.queryForObject(
                "SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
        assertEquals("1", jdbc.queryForObject(
                "SELECT resposta_recebida FROM notificacoes_whatsapp WHERE id=?", String.class, notificacaoId));
        assertEquals("PACIENTE_WHATSAPP", jdbc.queryForObject(
                "SELECT origem FROM consulta_historico WHERE consulta_id=? ORDER BY id DESC LIMIT 1",
                String.class, consultaId));
        assertEquals(1, contar("COMPROVANTE_AGENDAMENTO"));
    }

    @Test
    void aceitaRespostaTextualDeConfirmacao() throws Exception {
        criarLembrete();
        postar("CONFIRMAR", "CONFIRMADA");
        assertEquals("CONFIRMADA_24H", jdbc.queryForObject(
                "SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
    }

    @Test
    void tokenConfiguradoExigeCabecalhoERejeitaAntesDeAlterarEstado() throws Exception {
        criarLembrete();
        String corpo = "{\"telefone\":\"" + telefone + "\",\"mensagem\":\"1\"}";
        mvc.perform(post("/api/webhooks/whatsapp").contentType("application/json").content(corpo))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/webhooks/whatsapp").header("X-Webhook-Token", "invalido")
                        .contentType("application/json").content(corpo))
                .andExpect(status().isUnauthorized());
        assertEquals("AGENDADO", jdbc.queryForObject(
                "SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
        assertEquals("PENDENTE", jdbc.queryForObject(
                "SELECT status_envio FROM notificacoes_whatsapp WHERE id=?", String.class, notificacaoId));

        postar("1", "CONFIRMADA");
        assertEquals("CONFIRMADA_24H", jdbc.queryForObject(
                "SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
    }

    @Test
    void pesquisaDeSatisfacaoFicaPendenteEIdempotenteAposConclusao() {
        jdbc.update("UPDATE consultas SET status_consulta='REALIZADO' WHERE id=?", consultaId);
        assertEquals(1, conclusao.registrarPesquisaSatisfacao(consultaId));
        assertEquals(0, conclusao.registrarPesquisaSatisfacao(consultaId));
        assertEquals("PENDENTE", statusNotificacao("PESQUISA_SATISFACAO"));
        assertEquals(1, contar("PESQUISA_SATISFACAO"));
    }

    @Test
    void cancelaConsultaPorRespostaTextualLiberaFilaERegistraAuditoria() throws Exception {
        criarLembrete();
        postar("CANCELAR", "CANCELADA");
        postar("2", "NAO_ENCONTRADA");

        assertEquals("CANCELADO_PACIENTE", jdbc.queryForObject(
                "SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
        assertEquals("AGUARDANDO", jdbc.queryForObject(
                "SELECT status_fila FROM fila_espera WHERE id=?", String.class, filaId));
        assertEquals("2", jdbc.queryForObject(
                "SELECT resposta_recebida FROM notificacoes_whatsapp WHERE id=?", String.class, notificacaoId));
        assertEquals("PACIENTE_WHATSAPP", jdbc.queryForObject(
                "SELECT origem FROM consulta_historico WHERE consulta_id=? ORDER BY id DESC LIMIT 1",
                String.class, consultaId));
        assertEquals(1, contar("AVISO_CANCELAMENTO"));
    }

    @RepeatedTest(30)
    void umaSoChamadaRapidaOcupaAOfertaEmAceitesConcorrentes() throws Exception {
        criarPacienteNaFila("RF009 oferta A");
        criarPacienteNaFila("RF009 oferta B");
        criarLembrete();
        postar("2", "CANCELADA");
        assertEquals(2, contar("OFERTA_VAGA_DESISTENCIA"));

        CountDownLatch inicio = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<String> a = executor.submit(() -> { inicio.await(); return respostaOferta(telefonesOferta.get(0)); });
            Future<String> b = executor.submit(() -> { inicio.await(); return respostaOferta(telefonesOferta.get(1)); });
            inicio.countDown();
            String resultadoA = a.get(20, TimeUnit.SECONDS);
            String resultadoB = b.get(20, TimeUnit.SECONDS);
            assertEquals(1, (resultadoA.contains("VAGA_CONFIRMADA") ? 1 : 0)
                    + (resultadoB.contains("VAGA_CONFIRMADA") ? 1 : 0));
            assertEquals(1, (resultadoA.contains("VAGA_INDISPONIVEL") ? 1 : 0)
                    + (resultadoB.contains("VAGA_INDISPONIVEL") ? 1 : 0));
        }

        assertEquals(1, jdbc.queryForObject("""
                SELECT COUNT(*) FROM consultas WHERE vaga_id=?
                  AND status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE')
                """, Integer.class, vagaId));
        assertEquals(1, filasOferta.stream().mapToInt(id -> jdbc.queryForObject(
                "SELECT COUNT(*) FROM fila_espera WHERE id=? AND status_fila='ALOCADO'", Integer.class, id)).sum());
        assertEquals(2, contarRespostasOferta());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM notificacoes_whatsapp "
                + "WHERE paciente_id IN (?,?) AND tipo_mensagem='COMPROVANTE_AGENDAMENTO'",
                Integer.class, pacientesOferta.get(0), pacientesOferta.get(1)));
    }

    @RepeatedTest(3)
    void duasVagasDistintasPodemSerAceitasEmParalelo() throws Exception {
        criarPacienteNaFila("RF009 oferta A");
        criarPacienteNaFila("RF009 oferta B");
        criarLembrete();
        postar("2", "CANCELADA");

        jdbc.update("UPDATE notificacoes_whatsapp SET status_envio='CONFIRMADO_RESPOSTA', "
                + "resposta_recebida='1', respondido_em=now() WHERE paciente_id=? "
                + "AND consulta_id=? AND tipo_mensagem='OFERTA_VAGA_DESISTENCIA'",
                pacientesOferta.get(1), consultaId);

        Long cadeiraExtra = inserirId("INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", numeroCadeira());
        cadeirasOfertaExtra.add(cadeiraExtra);
        Long vagaExtra = inserirId("INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?, 'TARDE') RETURNING id",
                cadeiraExtra, dataConsulta.plusDays(2));
        vagasOfertaExtra.add(vagaExtra);
        Long consultaExtra = inserirId("""
                INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,dente,classe,vaga_id,
                    fila_espera_id,status_consulta)
                VALUES (?,?,?,?, '11','I',?,?,'CANCELADO_PACIENTE') RETURNING id
                """, pacienteId, usuarioId, turmaId, procedimentoId, vagaExtra, filaId);
        consultasOferta.add(consultaExtra);
        jdbc.update("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id,consulta_id,tipo_mensagem,conteudo_mensagem,status_envio)
                VALUES (?,?,'OFERTA_VAGA_DESISTENCIA','Oferta de teste','PENDENTE')
                """, pacientesOferta.get(1), consultaExtra);

        var inicio = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<String> a = executor.submit(() -> { inicio.await(); return respostaOferta(telefonesOferta.get(0)); });
            Future<String> b = executor.submit(() -> { inicio.await(); return respostaOferta(telefonesOferta.get(1)); });
            inicio.countDown();
            assertEquals(true, a.get(20, TimeUnit.SECONDS).contains("VAGA_CONFIRMADA"));
            assertEquals(true, b.get(20, TimeUnit.SECONDS).contains("VAGA_CONFIRMADA"));
        }

        assertEquals(1, contarConsultasAtivas(vagaId));
        assertEquals(1, contarConsultasAtivas(vagaExtra));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM consultas WHERE vaga_id IN (?,?) "
                + "AND status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE')",
                Integer.class, vagaId, vagaExtra));
        assertEquals(2, filasOferta.stream().mapToInt(id -> jdbc.queryForObject(
                "SELECT COUNT(*) FROM fila_espera WHERE id=? AND status_fila='ALOCADO'", Integer.class, id)).sum());
    }

    @Test
    void chamadaRapidaFiltraCompatibilidadeESeguePrioridadeAtualDaFila() throws Exception {
        for (int i = 0; i < 6; i++) criarPacienteNaFila("RF009 compatibilidade " + i);
        jdbc.update("UPDATE fila_espera SET nivel_urgencia='PNE', data_entrada_fila=? WHERE id=?",
                java.time.OffsetDateTime.parse("2020-01-01T00:00:00Z"), filasOferta.get(0));
        jdbc.update("UPDATE fila_espera SET nivel_urgencia='ALTA', data_entrada_fila=?, prioridade_reagendamento=FALSE WHERE id=?",
                java.time.OffsetDateTime.parse("2026-01-01T00:00:00Z"), filasOferta.get(1));
        jdbc.update("UPDATE fila_espera SET nivel_urgencia='ALTA', data_entrada_fila=?, prioridade_reagendamento=TRUE WHERE id=?",
                java.time.OffsetDateTime.parse("2026-01-01T00:00:00Z"), filasOferta.get(2));
        jdbc.update("UPDATE fila_espera SET dente='12' WHERE id=?", filasOferta.get(3));
        jdbc.update("UPDATE fila_espera SET classe='II' WHERE id=?", filasOferta.get(4));
        Long outroProcedimento = inserirId("INSERT INTO procedimentos (nome,especialidade) VALUES (?,?) RETURNING id",
                "RF009 incompatível " + UUID.randomUUID(), "Odontologia");
        procedimentosOfertaExtra.add(outroProcedimento);
        jdbc.update("UPDATE fila_espera SET procedimento_id=? WHERE id=?", outroProcedimento, filasOferta.get(5));

        criarLembrete();
        postar("2", "CANCELADA");

        List<Long> notificados = jdbc.query("""
                SELECT n.paciente_id FROM notificacoes_whatsapp n
                WHERE n.consulta_id=? AND n.tipo_mensagem='OFERTA_VAGA_DESISTENCIA'
                ORDER BY n.id
                """, (rs, row) -> rs.getLong(1), consultaId);
        assertEquals(List.of(pacientesOferta.get(2), pacientesOferta.get(1), pacientesOferta.get(0)), notificados);
        var painel = chamadasRapidas.listar().stream()
                .filter(item -> item.consultaOrigemId().equals(consultaId))
                .findFirst().orElseThrow();
        assertEquals(List.of(pacientesOferta.get(2), pacientesOferta.get(1), pacientesOferta.get(0)),
                painel.candidatos().stream().map(candidato -> candidato.pacienteId()).toList());
        assertEquals("•••••" + telefonesOferta.get(2).replaceAll("\\D", "")
                        .substring(telefonesOferta.get(2).replaceAll("\\D", "").length() - 4),
                painel.candidatos().getFirst().telefoneMascarado());
        assertEquals("AGUARDANDO", painel.candidatos().getFirst().situacaoOferta());
        assertNull(painel.primeiroAceite());
        assertEquals(3, contar("OFERTA_VAGA_DESISTENCIA"));
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM notificacoes_whatsapp "
                + "WHERE consulta_id=? AND tipo_mensagem='OFERTA_VAGA_DESISTENCIA' AND status_envio='PENDENTE'",
                Integer.class, consultaId));
    }

    @Test
    void rejeitaTelefoneInvalidoSemCorrespondenciaEAmbiguidadeSemMutarConsultas() throws Exception {
        postarComTelefone("12", "1", "TELEFONE_INVALIDO");
        postarComTelefone(telefoneDisponivel(), "1", "NAO_ENCONTRADA");
        criarLembrete();

        cadeiraAmbiguaId = inserirId("INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", numeroCadeira());
        vagaAmbiguaId = inserirId("INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?, 'TARDE') RETURNING id",
                cadeiraAmbiguaId, dataConsulta.plusDays(1));
        consultaAmbiguaId = inserirId("""
                INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,dente,classe,vaga_id,
                    fila_espera_id,status_consulta)
                VALUES (?,?,?,?,'11','I',?,?,'AGENDADO') RETURNING id
                """, pacienteId, usuarioId, turmaId, procedimentoId, vagaAmbiguaId, filaId);
        notificacaoAmbiguaId = inserirId("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id,consulta_id,tipo_mensagem,conteudo_mensagem,status_envio)
                VALUES (?,?,'LEMBRETE_24H','Segundo lembrete','PENDENTE') RETURNING id
                """, pacienteId, consultaAmbiguaId);

        postarComTelefone(telefone, "1", "AMBIGUA");
        assertEquals("AGENDADO", jdbc.queryForObject("SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaId));
        assertEquals("AGENDADO", jdbc.queryForObject("SELECT status_consulta FROM consultas WHERE id=?", String.class, consultaAmbiguaId));
        assertEquals("PENDENTE", jdbc.queryForObject("SELECT status_envio FROM notificacoes_whatsapp WHERE id=?", String.class, notificacaoId));
        assertEquals("PENDENTE", jdbc.queryForObject("SELECT status_envio FROM notificacoes_whatsapp WHERE id=?", String.class, notificacaoAmbiguaId));
    }

    private void criarLembrete() {
        notificacaoId = inserirId("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id,consulta_id,tipo_mensagem,conteudo_mensagem,status_envio)
                VALUES (?,?,'LEMBRETE_24H','Confirme sua consulta','PENDENTE') RETURNING id
                """, pacienteId, consultaId);
    }

    private void criarPacienteNaFila(String nome) {
        String cpf = cpfDisponivel();
        String contato = telefoneDisponivel();
        Long novoPaciente = inserirId("""
                INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade,uf)
                VALUES (?,?,DATE '1990-01-01',?,'Teste','Fortaleza','CE') RETURNING id
                """, nome, cpf, contato);
        pacientesOferta.add(novoPaciente);
        Long novaFila = inserirId("""
                INSERT INTO fila_espera (paciente_id,procedimento_id,dente,classe,nivel_urgencia,status_fila)
                VALUES (?,?,'11','I','ALTA','AGUARDANDO') RETURNING id
                """, novoPaciente, procedimentoId);
        filasOferta.add(novaFila);
        telefonesOferta.add(contato);
    }

    private String cpfDisponivel() {
        String cpf;
        do {
            cpf = String.format("%011d", java.util.concurrent.ThreadLocalRandom.current().nextLong(100_000_000_000L));
        } while (Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM pacientes WHERE cpf=?)", Boolean.class, cpf)));
        return cpf;
    }

    private String telefoneDisponivel() {
        String numero;
        do {
            numero = String.format("119%08d", java.util.concurrent.ThreadLocalRandom.current().nextInt(100_000_000));
        } while (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM pacientes
                WHERE regexp_replace(telefone, '[^0-9]', '', 'g') IN (?, ?))
                """, Boolean.class, numero, "55" + numero)));
        return numero;
    }

    private String numeroCadeira() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 9);
    }

    private String respostaOferta(String numero) throws Exception {
        return mvc.perform(post("/api/webhooks/whatsapp")
                        .header("X-Webhook-Token", "rf009-webhook-test-token")
                        .contentType("application/json")
                        .content("{\"telefone\":\"" + numero + "\",\"mensagem\":\"1\"}"))
                .andReturn().getResponse().getContentAsString();
    }

    private void postar(String mensagem, String resultado) throws Exception {
        postarComTelefone(telefone, mensagem, resultado);
    }

    private void postarComTelefone(String numero, String mensagem, String resultado) throws Exception {
        mvc.perform(post("/api/webhooks/whatsapp")
                        .header("X-Webhook-Token", "rf009-webhook-test-token")
                        .contentType("application/json")
                        .content("{\"telefone\":\"" + numero + "\",\"mensagem\":\"" + mensagem + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value(resultado));
    }

    private Long inserirId(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private int contar(String tipo) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM notificacoes_whatsapp WHERE consulta_id=? AND tipo_mensagem=?",
                Integer.class, consultaId, tipo);
    }

    private int contarConsultasAtivas(Long idVaga) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM consultas WHERE vaga_id=? "
                + "AND status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE')",
                Integer.class, idVaga);
    }

    private int contarRespostasOferta() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM notificacoes_whatsapp "
                + "WHERE consulta_id=? AND tipo_mensagem='OFERTA_VAGA_DESISTENCIA' "
                + "AND status_envio='CONFIRMADO_RESPOSTA' AND resposta_recebida='1'",
                Integer.class, consultaId);
    }

    private String statusNotificacao(String tipo) {
        return jdbc.queryForObject("SELECT status_envio FROM notificacoes_whatsapp WHERE consulta_id=? AND tipo_mensagem=?",
                String.class, consultaId, tipo);
    }
}
