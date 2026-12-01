package br.com.unicatolica.odontologia_api.prontuarios.repository;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ProntuarioQueryRepositoryH2Test {
    @Test
    void idadeConsideraAniversarioNaDataDoBanco() {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:idade;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE pacientes (id BIGINT PRIMARY KEY, nome_completo VARCHAR(100), numero_prontuario VARCHAR(30), data_nascimento DATE)");
        LocalDate hoje = jdbc.queryForObject("SELECT CURRENT_DATE", LocalDate.class);
        jdbc.update("INSERT INTO pacientes VALUES (1, 'E2E', 'E2E', ?)", hoje.minusYears(20).plusDays(1));
        jdbc.update("INSERT INTO pacientes VALUES (2, 'E2E', 'E2E', ?)", hoje.minusYears(20));
        var repository = new ProntuarioQueryRepository(jdbc);
        assertEquals(19, repository.buscarPaciente(1).idade());
        assertEquals(20, repository.buscarPaciente(2).idade());
        assertNull(repository.buscarPaciente(3));
    }
}
