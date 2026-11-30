package br.com.unicatolica.odontologia_api.benchmark;

import br.com.unicatolica.odontologia_api.dto.LoginDTO;
import br.com.unicatolica.odontologia_api.dto.LoginResponseDTO;
import br.com.unicatolica.odontologia_api.filaespera.service.FilaEsperaService;
import br.com.unicatolica.odontologia_api.model.Perfil;
import br.com.unicatolica.odontologia_api.retornos.service.RetornoService;
import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import br.com.unicatolica.odontologia_api.service.AutenticacaoService;
import br.com.unicatolica.odontologia_api.service.PacienteService;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@Tag("benchmark")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:benchmark_local;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.flyway.enabled=false", "spring.jpa.hibernate.ddl-auto=none",
        "spring.config.import=optional:file:benchmark-no-config.properties", "spring.jpa.show-sql=false",
        "logging.level.root=WARN", "logging.level.org.springframework.web=WARN"
})
@ActiveProfiles("test")
class CapacityBenchmarkTest {
    @LocalServerPort int port;
    @Autowired DataSource dataSource;
    @MockitoBean AutenticacaoService auth;
    @MockitoBean PacienteService pacientes;
    @MockitoBean FilaEsperaService fila;
    @MockitoBean RetornoService retornos;
    @MockitoBean SessaoAluno sessao;
    final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Test void medeSomenteServidorEDataSourceLocais() throws Exception {
        try (var connection = dataSource.getConnection()) {
            CapacityTargetSafety.exigirBancoLocal(connection.getMetaData().getURL());
        }
        when(auth.autenticar(any(LoginDTO.class))).thenAnswer(inv -> {
            LoginDTO dto = inv.getArgument(0);
            Perfil perfil = dto.getEmail().startsWith("aluno") ? Perfil.ALUNO : Perfil.SECRETARIA;
            return new LoginResponseDTO(1L, "Teste", dto.getEmail(), perfil, "BENCH", "ok");
        });
        when(pacientes.listarTodos()).thenReturn(List.of());
        when(fila.listarFila(any(), any(), any(), any(), any(), any(), any())).thenReturn(List.of());
        when(sessao.exigirAluno(any())).thenReturn(1L);
        when(retornos.listarAtendimentosDeHoje(anyLong())).thenReturn(List.of());
        List<Map<String, Object>> results = new ArrayList<>();
        for (String endpoint : List.of("/api/auth/login", "/api/fila-espera", "/api/pacientes", "/api/retornos/meus-atendimentos")) {
            for (int users : List.of(10, 25, 50)) {
                List<Session> sessions = new ArrayList<>();
                for (int i = 0; i < users; i++) sessions.add(login(endpoint.contains("retornos") ? "aluno@bench.invalid" : "secretaria@bench.invalid"));
                runStage(endpoint, sessions, 1);
                for (int repeat = 1; repeat <= 2; repeat++) {
                    Map<String, Object> result = runStage(endpoint, sessions, 2);
                    result.put("repeticao", repeat);
                    results.add(result);
                }
            }
        }
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("timestamp", Instant.now().toString());
        report.put("ambiente", "Tomcat local + H2 em memória; serviços de persistência simulados");
        report.put("limite", "Não representa capacidade do Supabase nem Hikari remoto");
        report.put("resultados", results);
        Path target = Path.of("..", "docs", "testes", "benchmark-local.json");
        Files.createDirectories(target.getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(target.toFile(), report);
        assertTrue(results.stream().allMatch(r -> ((Number) r.get("erros")).intValue() == 0), "Há respostas não bem-sucedidas");
    }

    private record Session(String cookie, String csrf, String email) { }

    private Session login(String email) throws Exception {
        var csrfResponse = client.send(HttpRequest.newBuilder(uri("/api/auth/csrf")).GET().build(), HttpResponse.BodyHandlers.discarding());
        assertEquals(204, csrfResponse.statusCode());
        String csrfCookie = csrfResponse.headers().allValues("set-cookie").stream().filter(v -> v.startsWith("XSRF-TOKEN="))
                .findFirst().orElseThrow().split(";", 2)[0];
        String token = csrfCookie.substring("XSRF-TOKEN=".length());
        var response = client.send(loginRequest(email, csrfCookie, token), HttpResponse.BodyHandlers.discarding());
        assertEquals(200, response.statusCode());
        String session = response.headers().allValues("set-cookie").stream().filter(v -> v.startsWith("JSESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];
        return new Session(csrfCookie + "; " + session, token, email);
    }

    private HttpRequest loginRequest(String email, String cookie, String token) {
        return HttpRequest.newBuilder(uri("/api/auth/login")).header("Cookie", cookie).header("X-XSRF-TOKEN", token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"email\":\"" + email + "\",\"senha\":\"teste\"}"))
                .timeout(Duration.ofSeconds(10)).build();
    }

    private URI uri(String path) {
        URI result = URI.create("http://127.0.0.1:" + port + path);
        CapacityTargetSafety.exigirServidorLocal(result);
        return result;
    }

    private Map<String, Object> runStage(String endpoint, List<Session> sessions, int seconds) throws Exception {
        List<Long> timings = Collections.synchronizedList(new ArrayList<>());
        List<Integer> statuses = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(sessions.size())) {
            List<Callable<Void>> workers = new ArrayList<>();
            long[] deadline = new long[1];
            for (Session initial : sessions) workers.add(() -> {
                Session current = initial;
                start.await();
                while (System.nanoTime() < deadline[0]) {
                    long began = System.nanoTime();
                    try {
                        HttpRequest req = endpoint.equals("/api/auth/login") ? loginRequest(current.email(), current.cookie(), current.csrf())
                                : HttpRequest.newBuilder(uri(endpoint)).header("Cookie", current.cookie()).timeout(Duration.ofSeconds(10)).GET().build();
                        var response = client.send(req, HttpResponse.BodyHandlers.discarding());
                        statuses.add(response.statusCode());
                        if (endpoint.equals("/api/auth/login") && response.statusCode() == 200) {
                            String replacement = response.headers().allValues("set-cookie").stream()
                                    .filter(v -> v.startsWith("JSESSIONID=")).findFirst().map(v -> v.split(";", 2)[0]).orElse(null);
                            if (replacement != null) current = new Session("XSRF-TOKEN=" + current.csrf() + "; " + replacement, current.csrf(), current.email());
                        }
                    } catch (Exception ex) { statuses.add(0); }
                    timings.add(System.nanoTime() - began);
                }
                return null;
            });
            var futures = workers.stream().map(executor::submit).toList();
            long began = System.nanoTime();
            deadline[0] = began + Duration.ofSeconds(seconds).toNanos();
            start.countDown();
            for (var future : futures) future.get();
            double elapsed = (System.nanoTime() - began) / 1_000_000_000.0;
            List<Long> sorted = timings.stream().sorted().toList();
            long errors = statuses.stream().filter(status -> status != 200).count();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("endpoint", endpoint); result.put("usuarios", sessions.size()); result.put("duracao_s", elapsed);
            result.put("requisicoes", sorted.size()); result.put("erros", errors);
            result.put("taxa_erro", sorted.isEmpty() ? 1.0 : errors / (double) sorted.size());
            result.put("rps", sorted.size() / elapsed);
            result.put("media_ms", sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0);
            result.put("p95_ms", percentile(sorted, .95)); result.put("p99_ms", percentile(sorted, .99));
            return result;
        }
    }
    private static double percentile(List<Long> values, double quantile) {
        return values.isEmpty() ? 0 : values.get((int) Math.ceil(values.size() * quantile) - 1) / 1_000_000.0;
    }
}
