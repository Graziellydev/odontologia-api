package br.com.unicatolica.odontologia_api.notificacoes.templates;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TemplateWhatsappRendererTest {

    @Test
    void substituiVariaveisLegadasENovasSemReinterpretarDadosDoPaciente() {
        String resultado = TemplateWhatsappRenderer.renderizar(
                "LEMBRETE_24H",
                "{{nomePaciente}} em {{data_consulta}} na {{nome_clinica}}",
                Map.of("nomePaciente", "Ana {{data}}", "data_consulta", "04/12/2026",
                        "nome_clinica", "Clínica UniCatólica"));

        assertEquals("Ana {{data}} em 04/12/2026 na Clínica UniCatólica", resultado);
    }

    @Test
    void informaQuandoDadoOpcionalNaoExiste() {
        String resultado = TemplateWhatsappRenderer.renderizar(
                "AVISO_REMARCACAO", "Responsável: {{profissional}}", Map.of());

        assertEquals("Responsável: informação não disponível", resultado);
    }

    @Test
    void substituiTodosOsCamposDePacienteClinicaConsultaProfissionalEProcedimento() {
        assertEquals("Ana | UniCatólica | 04/12/2026 | 14h | Dra. Lia | Restauração",
                TemplateWhatsappRenderer.renderizar("LEMBRETE_24H",
                        "{{nomePaciente}} | {{nomeClinica}} | {{dataConsulta}} | {{horarioConsulta}} | {{profissional}} | {{procedimento}}",
                        Map.of("nomePaciente", "Ana", "nomeClinica", "UniCatólica",
                                "dataConsulta", "04/12/2026", "horarioConsulta", "14h",
                                "profissional", "Dra. Lia", "procedimento", "Restauração")));
    }

    @Test
    void rejeitaVariavelDesconhecidaOuMalFormada() {
        assertThrows(ResponseStatusException.class, () ->
                TemplateWhatsappRenderer.validarConteudo("Olá {{cpfPaciente}}"));
        assertThrows(ResponseStatusException.class, () ->
                TemplateWhatsappRenderer.validarConteudo("Olá {{nomePaciente"));
    }

    @Test
    void preservaTiposRF009ForaDoCatalogoEditavel() {
        assertEquals("Paciente A", TemplateWhatsappRenderer.renderizar(
                "COMPROVANTE_AGENDAMENTO", "{{nome_paciente}}", Map.of("nome_paciente", "Paciente A")));
    }
}
