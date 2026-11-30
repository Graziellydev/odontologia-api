package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ChamadaRapidaControllerTest {

    @Test
    void devolveCandidatosComTelefoneJaMascaradoASecretaria() {
        ChamadaRapidaService chamadas = mock(ChamadaRapidaService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var candidato = new CandidatoChamadaRapidaDTO(19L, "Paciente", "•••••4321",
                "ALTA", 14, false, "AGUARDANDO", false);
        var oferta = new ChamadaRapidaDTO(12L, 8L, "Restauração", "C05", "11", "I",
                LocalDate.of(2026, 11, 30), "TARDE", "AGUARDANDO", null, List.of(candidato));
        when(sessao.exigirSecretaria(request)).thenReturn(7L);
        when(chamadas.listar()).thenReturn(List.of(oferta));
        ChamadaRapidaController controller = new ChamadaRapidaController(chamadas, sessao);

        assertEquals(List.of(oferta), controller.listar(request));
        assertEquals("•••••4321", controller.listar(request).getFirst().candidatos().getFirst()
                .telefoneMascarado());
        verify(sessao, org.mockito.Mockito.times(2)).exigirSecretaria(request);
    }

    @Test
    void usuarioSemPerfilSecretariaNaoConsultaDadosDaFila() {
        ChamadaRapidaService chamadas = mock(ChamadaRapidaService.class);
        SessaoAluno sessao = mock(SessaoAluno.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(sessao.exigirSecretaria(request)).thenThrow(
                new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.FORBIDDEN));
        ChamadaRapidaController controller = new ChamadaRapidaController(chamadas, sessao);

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> controller.listar(request));
        verifyNoInteractions(chamadas);
    }
}
