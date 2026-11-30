package br.com.unicatolica.odontologia_api.notificacoes;

import org.flywaydb.core.Flyway;
import br.com.unicatolica.odontologia_api.notificacoes.automacoes.AutomacaoWhatsappService;
import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappDTO;
import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WhatsappMigrationPostgresIntegrationTest {

    @Test
    @EnabledIfEnvironmentVariable(named = "WHATSAPP_TEST_PG_URL", matches = "jdbc:postgresql:.*")
    void appliesCompleteHistoryAndSeedsPersistedAutomationSettings() {
        String url = System.getenv("WHATSAPP_TEST_PG_URL");
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "postgres", "");
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .cleanDisabled(true)
                .load()
                .migrate();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        assertEquals(21, jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = TRUE", Integer.class));
        assertEquals(5, jdbc.queryForObject("SELECT COUNT(*) FROM automacoes_whatsapp", Integer.class));
        assertEquals(5, jdbc.queryForObject("""
                SELECT COUNT(*) FROM templates_mensagem
                WHERE codigo IN ('LEMBRETE_24H','AVISO_REMARCACAO','AVISO_CANCELAMENTO',
                                 'OFERTA_VAGA_DESISTENCIA','PESQUISA_SATISFACAO')
                  AND atualizado_em IS NOT NULL
                """, Integer.class));
        assertEquals(1440, jdbc.queryForObject(
                "SELECT antecedencia_minutos FROM automacoes_whatsapp WHERE codigo='LEMBRETE_24H'", Integer.class));
        assertNotNull(jdbc.queryForObject("""
                SELECT indexname FROM pg_indexes WHERE indexname='uk_notificacoes_lembrete_consulta'
                """, String.class));

        Long secretariaId = jdbc.queryForObject(
                "SELECT id FROM usuarios WHERE perfil='SECRETARIA' ORDER BY id LIMIT 1", Long.class);
        TemplateWhatsappService templates = new TemplateWhatsappService(jdbc);
        TemplateWhatsappDTO inicial = templates.listar().stream()
                .filter(modelo -> modelo.codigo().equals("LEMBRETE_24H")).findFirst().orElseThrow();
        Long pacienteId = jdbc.queryForObject("""
                INSERT INTO pacientes (nome_completo, cpf, data_nascimento, telefone, bairro, cidade)
                VALUES (?, ?, DATE '2000-01-01', '85999990000', 'Centro', 'Fortaleza')
                RETURNING id
                """, Long.class, "Paciente template snapshot", "9" + UUID.randomUUID()
                .toString().replaceAll("\\D", "").substring(0, 10));
        Long notificacaoAnterior = jdbc.queryForObject("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id, tipo_mensagem, conteudo_mensagem, status_envio)
                VALUES (?, 'LEMBRETE_24H', 'Conteúdo original imutável', 'PENDENTE')
                RETURNING id
                """, Long.class, pacienteId);
        String novoConteudo = "Olá {{nomePaciente}}, sua consulta é {{dataConsulta}}.";
        try {
            TemplateWhatsappDTO salvo = templates.atualizar("LEMBRETE_24H", novoConteudo, secretariaId);
            assertEquals(novoConteudo, salvo.conteudo());
            assertEquals(secretariaId, salvo.atualizadoPorId());
            assertEquals(novoConteudo, templates.listar().stream()
                    .filter(modelo -> modelo.codigo().equals("LEMBRETE_24H"))
                    .findFirst().orElseThrow().conteudo());
            assertEquals("Conteúdo original imutável", jdbc.queryForObject(
                    "SELECT conteudo_mensagem FROM notificacoes_whatsapp WHERE id = ?",
                    String.class, notificacaoAnterior));
            assertThrows(org.springframework.web.server.ResponseStatusException.class,
                    () -> templates.atualizar("LEMBRETE_24H", "{{cpfPaciente}}", secretariaId));
            templates.ativar("LEMBRETE_24H", false, secretariaId);
            assertFalse(jdbc.queryForObject(
                    "SELECT ativo FROM templates_mensagem WHERE codigo='LEMBRETE_24H'", Boolean.class));
        } finally {
            templates.atualizar("LEMBRETE_24H", inicial.conteudo(), secretariaId);
            templates.ativar("LEMBRETE_24H", inicial.ativo(), secretariaId);
        }

        AutomacaoWhatsappService automacoes = new AutomacaoWhatsappService(jdbc);
        var automacaoInicial = automacoes.listar().stream()
                .filter(item -> item.codigo().equals("LEMBRETE_24H")).findFirst().orElseThrow();
        try {
            automacoes.atualizar("LEMBRETE_24H", false,
                    automacaoInicial.templateCodigo(), secretariaId);
            assertFalse(automacoes.ativa("LEMBRETE_24H"));
            automacoes.registrarExecucao("LEMBRETE_24H", "DESATIVADA", 0, null);
            assertEquals("DESATIVADA", automacoes.historico("LEMBRETE_24H").getFirst().resultado());
        } finally {
            automacoes.atualizar("LEMBRETE_24H", automacaoInicial.ativo(),
                    automacaoInicial.templateCodigo(), secretariaId);
        }
        assertTrue(automacoes.ativa("LEMBRETE_24H"));
    }
}
