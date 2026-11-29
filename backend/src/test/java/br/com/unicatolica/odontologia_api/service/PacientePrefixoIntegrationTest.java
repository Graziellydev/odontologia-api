package br.com.unicatolica.odontologia_api.service;

import br.com.unicatolica.odontologia_api.model.Paciente;
import br.com.unicatolica.odontologia_api.repository.PacienteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:pacienteprefixo;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect"
})
@ActiveProfiles("test")
@Transactional
class PacientePrefixoIntegrationTest {
    @Autowired PacienteRepository repository;
    @Autowired PacienteService service;

    private Paciente paciente(String nome, String cpf, String prontuario) {
        var p = new Paciente();
        p.setNomeCompleto(nome); p.setCpf(cpf); p.setNumeroProntuario(prontuario);
        p.setDataNascimento(LocalDate.of(1990, 1, 1)); p.setTelefone("123");
        p.setBairro("Centro"); p.setCidade("Cidade");
        return repository.saveAndFlush(p);
    }

    @Test void prefixosReaisComCuringasLiteraisESemDuplicatas() {
        paciente("Ana", "62212345678", "622-A");
        paciente("Bia", "62298765432", null);
        paciente("Caio", "11198765432", "P%_123");
        assertEquals(2, service.buscarParaTriagem("622").size());
        assertEquals(2, service.buscarParaTriagem("622.").size());
        assertEquals(1, service.buscarParaTriagem("P%_").size());
        assertEquals(0, service.buscarParaTriagem("P_X").size());
        assertEquals(0, service.buscarParaTriagem("999").size());
    }
}
