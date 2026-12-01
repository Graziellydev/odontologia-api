package br.com.unicatolica.odontologia_api.notificacoes.webhook;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.MediaType;

class WebhookWhatsappControllerTest {
    @Test
    void requisicoesHttpExigemTokenValido() throws Exception {
        var service = mock(WebhookWhatsappService.class);
        var env = new MockEnvironment().withProperty("app.whatsapp.webhook-token", "secret-value");
        var mvc = MockMvcBuilders.standaloneSetup(new WebhookWhatsappController(service, env)).build();
        String json = "{\"telefone\":\"11999999999\",\"mensagem\":\"1\"}";
        mvc.perform(post("/api/webhooks/whatsapp").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/webhooks/whatsapp").header("X-Webhook-Token", "errado")
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
        when(service.processar("11999999999", "1")).thenReturn(new RespostaWebhookDTO("CONFIRMADA"));
        mvc.perform(post("/api/webhooks/whatsapp").header("X-Webhook-Token", "secret-value")
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isOk());
    }
    @Test
    void tokenNaoConfiguradoFalhaFechado() {
        WebhookWhatsappService service = mock(WebhookWhatsappService.class);
        WebhookWhatsappController controller = new WebhookWhatsappController(service, new MockEnvironment());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> controller.receber("qualquer", new ReceberWebhookDTO("11999999999", "1"))).getStatusCode());
        verifyNoInteractions(service);
    }

    @Test
    void tokenConfiguradoEhObrigatorioEValidado() {
        WebhookWhatsappService service = mock(WebhookWhatsappService.class);
        MockEnvironment env = new MockEnvironment().withProperty("app.whatsapp.webhook-token", "secret-value");
        WebhookWhatsappController controller = new WebhookWhatsappController(service, env);
        var body = new ReceberWebhookDTO("11999999999", "1");

        ResponseStatusException semToken = assertThrows(ResponseStatusException.class,
                () -> controller.receber(null, body));
        assertEquals(HttpStatus.UNAUTHORIZED, semToken.getStatusCode());
        verifyNoInteractions(service);

        ResponseStatusException tokenInvalido = assertThrows(ResponseStatusException.class,
                () -> controller.receber("wrong-token", body));
        assertEquals(HttpStatus.UNAUTHORIZED, tokenInvalido.getStatusCode());
        verifyNoInteractions(service);

        when(service.processar("11999999999", "1")).thenReturn(new RespostaWebhookDTO("CONFIRMADA"));
        assertEquals("CONFIRMADA", controller.receber("secret-value", body).getBody().resultado());
    }
}

