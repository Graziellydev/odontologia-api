package br.com.unicatolica.odontologia_api.filaespera.controller;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

class CatalogoTriagemControllerTest {
    @Test void listaSomenteAtivosPorNomeEPermiteListaVazia() {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:catalogotriagem;DB_CLOSE_DELAY=-1", "sa", "");
        var jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE procedimentos (id BIGINT, nome VARCHAR(100), especialidade VARCHAR(100), ativo BOOLEAN)");
        var controller = new CatalogoTriagemController(jdbc);
        assertTrue(controller.listar().isEmpty());
        jdbc.update("INSERT INTO procedimentos VALUES (1, 'Z', 'Clínica', TRUE), (2, 'A', 'Dentística', TRUE), (3, 'Oculto', 'Clínica', FALSE)");
        var lista = controller.listar();
        assertEquals(2, lista.size());
        assertEquals("A", lista.get(0).nome());
        assertEquals("Dentística", lista.get(0).especialidade());
    }
}
