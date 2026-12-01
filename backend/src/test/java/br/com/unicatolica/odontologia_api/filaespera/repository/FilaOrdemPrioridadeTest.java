package br.com.unicatolica.odontologia_api.filaespera.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FilaOrdemPrioridadeTest {
    @Test
    void urgenciaPrecedePrioridadeQuePrecedeData() throws Exception {
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:fila_ordem;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", ""));
        jdbc.execute("CREATE TABLE fila_espera (id INT PRIMARY KEY, nivel_urgencia VARCHAR(10), prioridade_reagendamento BOOLEAN, data_entrada_fila DATE)");
        jdbc.execute("INSERT INTO fila_espera VALUES (1, 'MEDIA', FALSE, DATE '2020-01-01'), (2, 'MEDIA', TRUE, DATE '2025-01-01'), (3, 'ALTA', FALSE, DATE '2026-01-01')");
        String sql = FilaEsperaRepository.class.getMethod("pesquisarFila", Long.class, String.class,
                String.class, String.class, String.class, Integer.class, Integer.class)
                .getAnnotation(Query.class).value();
        String order = sql.substring(sql.lastIndexOf("ORDER BY"));
        assertEquals(java.util.List.of(3, 2, 1), jdbc.queryForList(
                "SELECT f.id FROM fila_espera f " + order, Integer.class));
    }
}
