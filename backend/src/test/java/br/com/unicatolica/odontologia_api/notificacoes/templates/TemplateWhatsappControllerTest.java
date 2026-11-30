package br.com.unicatolica.odontologia_api.notificacoes.templates;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TemplateWhatsappControllerTest {

    @Test
    void listarExigeSecretaria() {
        TemplateWhatsappService templates = mock(TemplateWhatsappService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var modelo = new TemplateWhatsappDTO("LEMBRETE_24H", "Lembrete", "Olá {{nome_paciente}}",
                true, null, OffsetDateTime.now(), List.of("nome_paciente"));
        when(templates.listar()).thenReturn(List.of(modelo));
        TemplateWhatsappController controller = new TemplateWhatsappController(templates, sessao);

        assertEquals(List.of(modelo), controller.listar(request));

        verify(sessao).exigirSecretaria(request);
        verify(templates).listar();
    }

    @Test
    void usuarioSemPerfilSecretariaNaoConsultaModelos() {
        TemplateWhatsappService templates = mock(TemplateWhatsappService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var proibido = new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN);
        when(sessao.exigirSecretaria(request)).thenThrow(proibido);
        TemplateWhatsappController controller = new TemplateWhatsappController(templates, sessao);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> controller.listar(request));
        verifyNoInteractions(templates);
    }

    @Test
    void editarEAtivarUsamOIdDaSecretariaAutenticada() {
        TemplateWhatsappService templates = mock(TemplateWhatsappService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(sessao.exigirSecretaria(request)).thenReturn(77L);
        var modelo = new TemplateWhatsappDTO("LEMBRETE_24H", "Lembrete", "Olá {{nome_paciente}}",
                true, 77L, OffsetDateTime.now(), List.of("nome_paciente"));
        when(templates.atualizar("LEMBRETE_24H", modelo.conteudo(), 77L)).thenReturn(modelo);
        when(templates.ativar("LEMBRETE_24H", false, 77L)).thenReturn(modelo);
        TemplateWhatsappController controller = new TemplateWhatsappController(templates, sessao);

        assertEquals(modelo, controller.atualizar("LEMBRETE_24H",
                new AtualizarTemplateWhatsappDTO(modelo.conteudo()), request));
        assertEquals(modelo, controller.ativar("LEMBRETE_24H",
                new AtivarTemplateWhatsappDTO(false), request));

        verify(sessao, org.mockito.Mockito.times(2)).exigirSecretaria(request);
        verify(templates).atualizar("LEMBRETE_24H", modelo.conteudo(), 77L);
        verify(templates).ativar("LEMBRETE_24H", false, 77L);
    }
}
