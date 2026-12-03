package br.com.unicatolica.odontologia_api.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(br.com.unicatolica.odontologia_api.prontuarios.security.ProntuarioProperties.class)
public class SecurityConfig {

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOriginPatterns(List.of(
                                "http://localhost:5173",
                                "https://odontologia-api.vercel.app",
                                "https://*.vercel.app"));
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("*"));
                config.setAllowCredentials(true);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }

        private static final RequestMatcher COORDENADOR_REQUEST_MATCHER = request -> {
                String path = request.getServletPath();
                return path.startsWith("/api/coordenador/");
        };

        private static final AuthenticationEntryPoint METRICAS_AUTHENTICATION_ENTRY_POINT =
                        (request, response, exception) -> escreverErroSeguranca(
                                        response,
                                        HttpStatus.UNAUTHORIZED,
                                        "{\"codigo\":\"NAO_AUTENTICADO\",\"mensagem\":\"Autentica\u00e7\u00e3o necess\u00e1ria.\"}");

        private static final AccessDeniedHandler METRICAS_ACCESS_DENIED_HANDLER =
                        (request, response, exception) -> escreverErroSeguranca(
                                        response,
                                        HttpStatus.FORBIDDEN,
                                        "{\"codigo\":\"SEM_PERMISSAO\",\"mensagem\":\"Perfil COORDENADOR necess\u00e1rio.\"}");

        private static final AuthenticationEntryPoint API_AUTHENTICATION_ENTRY_POINT =
                        (request, response, exception) -> escreverErroSeguranca(
                                        response,
                                        HttpStatus.UNAUTHORIZED,
                                        "{\"codigo\":\"NAO_AUTENTICADO\",\"mensagem\":\"Autentica\\u00e7\\u00e3o necess\\u00e1ria.\"}");

        private static final AccessDeniedHandler API_ACCESS_DENIED_HANDLER =
                        (request, response, exception) -> escreverErroSeguranca(
                                        response,
                                        HttpStatus.FORBIDDEN,
                                        "{\"codigo\":\"SEM_PERMISSAO\",\"mensagem\":\"Perfil sem permissao para esta operacao.\"}");

        private static void escreverErroSeguranca(
                        HttpServletResponse response,
                        HttpStatus status,
                        String json) throws IOException {
                response.setStatus(status.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.getWriter().write(json);
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http) throws Exception {

                CookieCsrfTokenRepository csrfRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
                csrfRepository.setCookieCustomizer(cookie -> cookie
                                .sameSite("None")
                                .secure(true));

                http
                                .cors(Customizer.withDefaults())
                                .csrf(csrf -> csrf
                                                .csrfTokenRepository(csrfRepository)
                                                .ignoringRequestMatchers(request -> "POST".equals(request.getMethod())
                                                                && ("/api/webhooks/whatsapp".equals(request.getServletPath())
                                                                        || "/api/webhooks/whatsapp".equals(request.getRequestURI())))
                                                .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers("/api/auth/**").permitAll()
                                                .requestMatchers(HttpMethod.POST, "/api/webhooks/whatsapp").permitAll()
                                                .requestMatchers("/api/pacientes/**").hasAuthority("SECRETARIA")

                                                .requestMatchers(HttpMethod.GET, "/api/prontuarios/paciente/**")
                                                .hasAuthority("ALUNO")
                                                .requestMatchers(HttpMethod.POST, "/api/prontuarios")
                                                .hasAuthority("ALUNO")
                                                .requestMatchers(HttpMethod.POST, "/api/prontuarios/*/adendos")
                                                .hasAuthority("ALUNO")
                                                .requestMatchers("/api/prontuarios/**").denyAll()

                                                .requestMatchers(
                                                                "/api/coordenador/metricas",
                                                                "/api/coordenador/metricas/**",
                                                                "/api/coordenador/desempenho-historico",
                                                                "/api/coordenador/desempenho-historico/**")
                                                .hasAuthority("COORDENADOR")

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/solicitacoes-pacientes")
                                                .hasAuthority("ALUNO")
                                                .requestMatchers(
                                                                "/api/solicitacoes-pacientes/minhas")
                                                .hasAuthority("ALUNO")
                                                .requestMatchers(
                                                                "/api/solicitacoes-pacientes/pendentes",
                                                                "/api/solicitacoes-pacientes/*/aprovar",
                                                                "/api/solicitacoes-pacientes/*/recusar")
                                                .hasAuthority("SECRETARIA")
                                                .requestMatchers("/api/fila-espera/**")
                                                .hasAuthority("SECRETARIA")

                                                .requestMatchers("/api/retornos/**", "/api/metas/**", "/api/catalogo-solicitacoes/**")
                                                .hasAuthority("ALUNO")

                                                .requestMatchers("/api/notificacoes/**").hasAuthority("SECRETARIA")
                                                .requestMatchers("/api/consultas/**")
                                                .hasAuthority("SECRETARIA")

                                                .requestMatchers("/api/vagas/**", "/api/cadeiras/**")
                                                .hasAuthority("SECRETARIA")

                                                .anyRequest().authenticated())
                                .exceptionHandling(exceptions -> exceptions
                                                .authenticationEntryPoint(API_AUTHENTICATION_ENTRY_POINT)
                                                .accessDeniedHandler(API_ACCESS_DENIED_HANDLER)
                                                .defaultAuthenticationEntryPointFor(
                                                                METRICAS_AUTHENTICATION_ENTRY_POINT,
                                                                COORDENADOR_REQUEST_MATCHER)
                                                .defaultAccessDeniedHandlerFor(
                                                                METRICAS_ACCESS_DENIED_HANDLER,
                                                                COORDENADOR_REQUEST_MATCHER))
                                .httpBasic(httpBasic -> httpBasic.disable());

                return http.build();
        }
}