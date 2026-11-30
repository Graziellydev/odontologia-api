package br.com.unicatolica.odontologia_api.notificacoes.service;

import br.com.unicatolica.odontologia_api.notificacoes.repository.CandidatoLembrete24h;
import br.com.unicatolica.odontologia_api.notificacoes.repository.Lembrete24hRepository;
import br.com.unicatolica.odontologia_api.notificacoes.automacoes.AutomacaoWhatsappService;
import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappRenderer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class Lembrete24hService {

    private static final Logger log = LoggerFactory.getLogger(Lembrete24hService.class);

    private static final ZoneId ZONA_CLINICA = ZoneId.of("America/Fortaleza");
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Lembrete24hRepository repository;
    private final AutomacaoWhatsappService automacoes;

    @Scheduled(cron = "0 0 8 * * *", zone = "America/Fortaleza")
    public void processarDiariamente() {
        processar(LocalDate.now(ZONA_CLINICA));
    }

    @Transactional
    public int processar(LocalDate dataReferencia) {
        if (!automacoes.ativa("LEMBRETE_24H")) {
            automacoes.registrarExecucao("LEMBRETE_24H", "DESATIVADA", 0, null);
            return 0;
        }
        try {
            LocalDate dataConsulta = dataReferencia.plusDays(1);
            int criadas = repository.listarCandidatos(dataConsulta).stream()
                    .mapToInt(candidato -> repository.inserirSeAusente(
                            candidato, gerarConteudoComModelo(candidato)))
                    .sum();
            automacoes.registrarExecucao("LEMBRETE_24H", "PREPARADA", criadas, null);
            return criadas;
        } catch (RuntimeException falha) {
            try {
                automacoes.registrarExecucao("LEMBRETE_24H", "FALHA", 0,
                        "Falha ao preparar lembretes; consulte os logs operacionais.");
            } catch (RuntimeException falhaAoRegistrar) {
                falha.addSuppressed(falhaAoRegistrar);
            }
            NotificacaoErrorLogger.registrar(log, "whatsapp_reminder_processing_failed", falha);
            throw falha;
        }
    }

    String gerarConteudoComModelo(CandidatoLembrete24h candidato) {
        String template = candidato.template();
        if (template == null || template.isBlank()) {
            template = "Ola, {{nome_paciente}}! Sua consulta e amanha, {{data}}, turno {{turno}}. "
                    + "Responda 1 para confirmar ou 2 para cancelar.";
        }
        String data = DATA_BR.format(candidato.dataConsulta());
        String turno = "MANHA".equals(candidato.turno()) ? "manhã" : "tarde";
        Map<String, String> valores = new HashMap<>();
        valores.put("nome_paciente", candidato.nomePaciente());
        valores.put("nomePaciente", candidato.nomePaciente());
        valores.put("nome_clinica", "Clínica de Odontologia da UniCatólica");
        valores.put("nomeClinica", "Clínica de Odontologia da UniCatólica");
        valores.put("data", data);
        valores.put("data_consulta", data);
        valores.put("dataConsulta", data);
        valores.put("turno", turno);
        valores.put("profissional", candidato.profissional());
        valores.put("procedimento", candidato.procedimento());
        return TemplateWhatsappRenderer.renderizar("LEMBRETE_24H", template, valores);
    }

    String gerarConteudo(CandidatoLembrete24h candidato) {
        String template = candidato.template();
        if (template == null || template.isBlank()) {
            template = "Ola, {{nome_paciente}}! Sua consulta e amanha, {{data}}, turno {{turno}}. "
                    + "Responda 1 para confirmar ou 2 para cancelar.";
        }
        return template
                .replace("{{nome_paciente}}", candidato.nomePaciente())
                .replace("{{data}}", DATA_BR.format(candidato.dataConsulta()))
                .replace("{{turno}}", "MANHA".equals(candidato.turno()) ? "manhã" : "tarde");
    }
}
