package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AutomacaoWhatsappControllerTest {

    @Test
    void listaHistoricoEAtualizaSomenteAposExigirSecretaria() {
        AutomacaoWhatsappService automacoes = mock(AutomacaoWhatsappService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        AutomacaoWhatsappController controller = new AutomacaoWhatsappController(automacoes, sessao);
        var item = new AutomacaoWhatsappDTO("LEMBRETE_24H", "Lembrete", "CONSULTA_AGENDADA",
                1440, "LEMBRETE_24H", "Modelo", true, null, null, 0, null, null);
        when(sessao.exigirSecretaria(request)).thenReturn(33L);
        when(automacoes.listar()).thenReturn(List.of(item));
        when(automacoes.historico("LEMBRETE_24H")).thenReturn(List.of());
        when(automacoes.atualizar("LEMBRETE_24H", false, "LEMBRETE_24H", 33L)).thenReturn(item);

        assertEquals(List.of(item), controller.listar(request));
        assertEquals(List.of(), controller.historico("LEMBRETE_24H", request));
        assertEquals(item, controller.atualizar("LEMBRETE_24H",
                new AtualizarAutomacaoWhatsappDTO(false, "LEMBRETE_24H"), request));
        verify(sessao, org.mockito.Mockito.times(3)).exigirSecretaria(request);
        verify(automacoes).atualizar("LEMBRETE_24H", false, "LEMBRETE_24H", 33L);
    }

    @Test
    void negacaoDePerfilImpedeListarConfiguracao() {
        AutomacaoWhatsappService automacoes = mock(AutomacaoWhatsappService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(sessao.exigirSecretaria(request)).thenThrow(
                new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN));
        AutomacaoWhatsappController controller = new AutomacaoWhatsappController(automacoes, sessao);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> controller.listar(request));
        verifyNoInteractions(automacoes);
    }
}
