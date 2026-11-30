package br.com.unicatolica.odontologia_api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static br.com.unicatolica.odontologia_api.CsrfTestSupport.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.unicatolica.odontologia_api.config.SecurityConfig;
import br.com.unicatolica.odontologia_api.controller.AutenticacaoController;
import br.com.unicatolica.odontologia_api.dto.LoginDTO;
import br.com.unicatolica.odontologia_api.repository.UsuarioRepository;
import br.com.unicatolica.odontologia_api.security.PasswordRecoveryRateLimiter;
import br.com.unicatolica.odontologia_api.service.PasswordRecoveryService;
import br.com.unicatolica.odontologia_api.service.AutenticacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AutenticacaoController.class)
@Import({SecurityConfig.class, br.com.unicatolica.odontologia_api.security.LoginRateLimiter.class})
class AutenticacaoSegurancaMvcTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private AutenticacaoService autenticacaoService;
    @MockitoBean private UsuarioRepository usuarioRepository;
    @MockitoBean private PasswordRecoveryService passwordRecoveryService;
    @MockitoBean private PasswordRecoveryRateLimiter rateLimiter;

    @Test
    void loginValidoRenovaIdentificadorDeSessao() throws Exception {
        var sessao = new org.springframework.mock.web.MockHttpSession();
        String anterior = sessao.getId();
        when(autenticacaoService.autenticar(any(LoginDTO.class))).thenReturn(
                new br.com.unicatolica.odontologia_api.dto.LoginResponseDTO(42L, "Aluno",
                        "aluno@teste.invalid", br.com.unicatolica.odontologia_api.model.Perfil.ALUNO,
                        "TESTE", "ok"));
        mvc.perform(post("/api/auth/login").session(sessao).with(csrf()).contentType("application/json")
                        .content("{\"email\":\"aluno@teste.invalid\",\"senha\":\"teste\"}"))
                .andExpect(status().isOk());
        org.junit.jupiter.api.Assertions.assertNotEquals(anterior, sessao.getId());
    }

    @Test
    void bloqueiaAposFalhasDeLogin() throws Exception {
        when(autenticacaoService.autenticar(any(LoginDTO.class)))
                .thenThrow(new BadCredentialsException("invalido"));
        String json = "{\"email\":\"limite@teste.invalid\",\"senha\":\"incorreta\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content(json))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").with(csrf()).contentType("application/json").content(json))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void loginInvalidoRetornaMensagemGenericaSemDistinguirEmailDeSenha() throws Exception {
        when(autenticacaoService.autenticar(any(LoginDTO.class)))
                .thenThrow(new BadCredentialsException("Credenciais inválidas"));

        String porEmail = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType("application/json")
                        .content("{\"email\":\"inexistente@teste.invalid\",\"senha\":\"incorreta\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        String porSenha = mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType("application/json")
                        .content("{\"email\":\"existente@teste.invalid\",\"senha\":\"incorreta\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        org.junit.jupiter.api.Assertions.assertEquals("Login ou senha inválidos", porEmail);
        org.junit.jupiter.api.Assertions.assertEquals(porEmail, porSenha);
    }
}
