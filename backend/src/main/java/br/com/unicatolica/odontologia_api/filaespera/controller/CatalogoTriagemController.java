package br.com.unicatolica.odontologia_api.filaespera.controller;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fila-espera/catalogo-procedimentos")
@PreAuthorize("hasAuthority('SECRETARIA')")
public class CatalogoTriagemController {
    private final JdbcTemplate jdbc;
    public CatalogoTriagemController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Procedimento(Long id, String nome, String especialidade) {}

    @GetMapping
    public List<Procedimento> listar() {
        return jdbc.query("SELECT id, nome, especialidade FROM procedimentos WHERE ativo = TRUE ORDER BY nome, id",
                (rs, linha) -> new Procedimento(rs.getLong("id"), rs.getString("nome"), rs.getString("especialidade")));
    }
}
