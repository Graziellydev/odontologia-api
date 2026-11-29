package br.com.unicatolica.odontologia_api.filaespera.controller;

import br.com.unicatolica.odontologia_api.controller.PacienteController;
import br.com.unicatolica.odontologia_api.service.PacienteService;
import br.com.unicatolica.odontologia_api.repository.PacienteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultaTriagemPermissoesTest {
    @Configuration @EnableMethodSecurity
    static class Config {
        @Bean PacienteService pacienteService() { return mock(PacienteService.class); }
        @Bean PacienteRepository pacienteRepository() { return mock(PacienteRepository.class); }
        @Bean JdbcTemplate jdbc() { return mock(JdbcTemplate.class); }
        @Bean PacienteController pacientes() { return new PacienteController(); }
        @Bean CatalogoTriagemController catalogo(JdbcTemplate jdbc) { return new CatalogoTriagemController(jdbc); }
    }
    @Test void somenteSecretariaConsulta() {
        try (var context = new AnnotationConfigApplicationContext(Config.class)) {
            var pacientes = context.getBean(PacienteController.class);
            var catalogo = context.getBean(CatalogoTriagemController.class);
            SecurityContextHolder.clearContext();
            assertThrows(AuthenticationCredentialsNotFoundException.class, () -> pacientes.consultarTriagem("123"));
            assertThrows(AuthenticationCredentialsNotFoundException.class, catalogo::listar);
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("aluno", "", List.of(new SimpleGrantedAuthority("ALUNO"))));
            assertThrows(AccessDeniedException.class, () -> pacientes.consultarTriagem("123"));
            assertThrows(AccessDeniedException.class, catalogo::listar);
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("secretaria", "", List.of(new SimpleGrantedAuthority("SECRETARIA"))));
            when(context.getBean(PacienteService.class).buscarParaTriagem("123")).thenReturn(List.of());
            assertEquals(200, pacientes.consultarTriagem("123").getStatusCode().value());
            assertNotNull(catalogo.listar());
        } finally { SecurityContextHolder.clearContext(); }
    }
}
