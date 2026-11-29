package br.com.unicatolica.odontologia_api.service;

import br.com.unicatolica.odontologia_api.model.Paciente;
import br.com.unicatolica.odontologia_api.repository.PacienteRepository;
import br.com.unicatolica.odontologia_api.controller.PacienteController;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PacienteTriagemTest {
    @Test
    void consultaIdentificadoresExatosEValidaEntrada() {
        PacienteRepository repo = mock(PacienteRepository.class);
        PacienteService service = new PacienteService();
        ReflectionTestUtils.setField(service, "pacienteRepository", repo);
        Paciente paciente = new Paciente();
        when(repo.buscarPrefixoTriagem("123", "123.")).thenReturn(List.of(paciente));
        when(repo.buscarPrefixoTriagem("", "P-01")).thenReturn(List.of(paciente));
        assertSame(paciente, service.buscarParaTriagem("123.").getFirst());
        assertSame(paciente, service.buscarParaTriagem(" P-01 ").getFirst());
        assertTrue(service.buscarParaTriagem("desconhecido").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.buscarParaTriagem("  "));
        PacienteController controller = new PacienteController();
        ReflectionTestUtils.setField(controller, "pacienteService", service);
        var resposta = controller.consultarTriagem("123.");
        var dto = (PacienteController.PacienteTriagem) ((List<?>) resposta.getBody()).getFirst();
        assertNotNull(dto);
        assertNull(dto.numeroProntuario());
        assertEquals(400, controller.consultarTriagem(" ").getStatusCode().value());
    }
}
