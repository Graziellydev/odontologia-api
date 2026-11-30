package br.com.unicatolica.odontologia_api;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import br.com.unicatolica.odontologia_api.dto.LoginResponseDTO;
import br.com.unicatolica.odontologia_api.model.Perfil;
import br.com.unicatolica.odontologia_api.service.AutenticacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.servlet.session.cookie.secure=true")
@ActiveProfiles("test")
class SessionCookieIntegrationTest {
    @LocalServerPort int port;
    @MockitoBean AutenticacaoService autenticacao;

    @Test void cookieDeSessaoIncluiAtributosDeProducao() throws Exception {
        when(autenticacao.autenticar(any())).thenReturn(new LoginResponseDTO(1L, "Teste", "teste@invalid",
                Perfil.ALUNO, "TESTE", "ok"));
        var client = HttpClient.newHttpClient();
        var csrf = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/csrf"))
                .GET().build(), HttpResponse.BodyHandlers.discarding());
        String cookie = csrf.headers().allValues("set-cookie").stream()
                .filter(value -> value.startsWith("XSRF-TOKEN=")).findFirst().orElseThrow().split(";", 2)[0];
        String token = cookie.substring("XSRF-TOKEN=".length());
        var login = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                .header("Cookie", cookie).header("X-XSRF-TOKEN", token).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"teste@invalid\",\"senha\":\"teste\"}"))
                .build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(200, login.statusCode());
        String session = login.headers().allValues("set-cookie").stream()
                .filter(value -> value.startsWith("JSESSIONID=")).findFirst().orElseThrow().toLowerCase();
        assertTrue(session.contains("httponly"));
        assertTrue(session.contains("secure"));
        assertTrue(session.contains("samesite=lax"));
    }
}
