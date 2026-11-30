package br.com.unicatolica.odontologia_api.notificacoes.service;

import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappRenderer;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class NotificacaoConclusaoService {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcTemplate jdbc;

    @Transactional
    public int registrarPesquisaSatisfacao(long consultaId) {
        List<ContextoMensagem> contextos = jdbc.query("""
                SELECT c.paciente_id, c.id AS consulta_id, p.nome_completo, v.data,
                       v.turno, u.nome AS profissional, pr.nome AS procedimento, tm.conteudo
                FROM consultas c
                JOIN pacientes p ON p.id = c.paciente_id
                JOIN vagas v ON v.id = c.vaga_id
                LEFT JOIN usuarios u ON u.id = c.aluno_id
                LEFT JOIN procedimentos pr ON pr.id = c.procedimento_id
                JOIN automacoes_whatsapp a
                  ON a.codigo = 'PESQUISA_SATISFACAO' AND a.ativo = TRUE
                JOIN templates_mensagem tm
                  ON tm.codigo = a.template_codigo AND tm.ativo = TRUE
                WHERE c.id = ? AND c.status_consulta = 'REALIZADO'
                """, (rs, row) -> new ContextoMensagem(
                rs.getLong("paciente_id"), rs.getLong("consulta_id"),
                rs.getString("nome_completo"), rs.getObject("data", LocalDate.class),
                rs.getString("turno"), rs.getString("profissional"),
                rs.getString("procedimento"), rs.getString("conteudo")), consultaId);
        if (contextos.isEmpty()) return 0;

        ContextoMensagem contexto = contextos.getFirst();
        Map<String, String> valores = new HashMap<>();
        valores.put("nome_paciente", contexto.nomePaciente());
        valores.put("nomePaciente", contexto.nomePaciente());
        valores.put("nome_clinica", "Clínica de Odontologia da UniCatólica");
        valores.put("nomeClinica", "Clínica de Odontologia da UniCatólica");
        String data = DATA_BR.format(contexto.data());
        valores.put("data", data);
        valores.put("data_consulta", data);
        valores.put("dataConsulta", data);
        valores.put("turno", "MANHA".equals(contexto.turno()) ? "manhã" : "tarde");
        valores.put("profissional", contexto.profissional());
        valores.put("procedimento", contexto.procedimento());
        String mensagem = TemplateWhatsappRenderer.renderizar(
                "PESQUISA_SATISFACAO", contexto.template(), valores);

        return jdbc.update("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id, consulta_id, tipo_mensagem, conteudo_mensagem,
                     enviado_por_id, status_envio)
                SELECT ?, ?, 'PESQUISA_SATISFACAO', ?, NULL, 'PENDENTE'
                WHERE NOT EXISTS (
                    SELECT 1 FROM notificacoes_whatsapp n
                    WHERE n.consulta_id = ? AND n.tipo_mensagem = 'PESQUISA_SATISFACAO'
                )
                ON CONFLICT DO NOTHING
                """, contexto.pacienteId(), contexto.consultaId(), mensagem, consultaId);
    }

    private record ContextoMensagem(
            long pacienteId, long consultaId, String nomePaciente, LocalDate data,
            String turno, String profissional, String procedimento, String template) {
    }
}
