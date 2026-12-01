package br.com.unicatolica.odontologia_api.prontuarios.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.sql.DriverManager;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifica somente a sintaxe e o plano, sem ler registros clínicos ou gravar no banco. */
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:postgresql:.*")
class ProntuarioSqlPostgresReadOnlyTest {
    @Test
    void postgresAceitaConsultasClinicasPortaveis() throws Exception {
        try (var connection = DriverManager.getConnection(System.getenv("DB_URL"),
                System.getenv("DB_USERNAME"), System.getenv("DB_PASSWORD"))) {
            connection.setReadOnly(true);
            try (var statement = connection.createStatement()) {
                for (String query : new String[] {
                        "EXPLAIN SELECT id, nome_completo, numero_prontuario, data_nascimento, CURRENT_DATE AS data_atual FROM pacientes WHERE id = -1",
                        "EXPLAIN SELECT queixa_principal, historia_queixa, CAST(respostas_questionario AS VARCHAR) AS respostas, pressao_arterial, pulso_bpm, temperatura_c, frequencia_respiratoria, medo_dentista_escala, frequencia_escovacao, usa_fio_dental, usa_enxaguante, limpa_lingua FROM paciente_anamnese WHERE paciente_id = -1 ORDER BY atualizado_em DESC, criado_em DESC LIMIT 1"
                }) {
                    try (var result = statement.executeQuery(query)) { assertTrue(result.next()); }
                }
            }
        }
    }
}
