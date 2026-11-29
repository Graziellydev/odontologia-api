package br.com.unicatolica.odontologia_api.filaespera.controller;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("supabase-test")
@EnabledIfEnvironmentVariable(named = "SUPABASE_TEST_JDBC_URL", matches = "jdbc:postgresql:.*")
class CatalogoProcedimentosSupabaseIntegrationTest {

    @Autowired private MockMvc mvc;

    @Test
    void secretariaRecebeOsCincoProcedimentosIniciaisAtivos() throws Exception {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "secretaria-teste", null, List.of(new SimpleGrantedAuthority("SECRETARIA"))));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        mvc.perform(get("/api/fila-espera/catalogo-procedimentos").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome", hasItems(
                        "Restauração", "Endodontia", "Extração", "Raspagem periodontal", "Profilaxia")));
    }
}
