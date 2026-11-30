package br.com.unicatolica.odontologia_api.notificacoes.webhook;

import br.com.unicatolica.odontologia_api.notificacoes.service.LinkWhatsapp;
import br.com.unicatolica.odontologia_api.notificacoes.service.NotificacaoErrorLogger;
import br.com.unicatolica.odontologia_api.notificacoes.templates.TemplateWhatsappRenderer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class WebhookWhatsappService {
    private static final Logger log = LoggerFactory.getLogger(WebhookWhatsappService.class);
    private static final Pattern CONFIRMACAO = Pattern.compile("^(?:1\\b|CONFIRMAR\\b|SIM\\b).*");
    private static final Pattern CANCELAMENTO = Pattern.compile("^(?:2\\b|CANCELAR\\b|NAO\\b).*");
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcTemplate jdbc;

    @Transactional
    public RespostaWebhookDTO processar(String telefone, String mensagem) {
        try {
            String canonico = LinkWhatsapp.telefoneCanonico(telefone);
            if (canonico == null) return new RespostaWebhookDTO("TELEFONE_INVALIDO");
            String resposta = normalizarMensagem(mensagem);
            boolean confirmar = CONFIRMACAO.matcher(resposta).matches();
            boolean cancelar = CANCELAMENTO.matcher(resposta).matches();
            if (!confirmar && !cancelar) return new RespostaWebhookDTO("RESPOSTA_NAO_RECONHECIDA");
            List<NotificacaoPendenteWebhook> pendentes = buscarPendentes(canonico);
            if (pendentes.isEmpty()) return new RespostaWebhookDTO("NAO_ENCONTRADA");
            if (pendentes.size() != 1) return new RespostaWebhookDTO("AMBIGUA");
            NotificacaoPendenteWebhook notificacao = pendentes.getFirst();
            if ("OFERTA_VAGA_DESISTENCIA".equals(notificacao.tipo())) {
                if (!confirmar) return new RespostaWebhookDTO("RESPOSTA_NAO_RECONHECIDA");
                return aceitarVaga(notificacao);
            }
            if (!"LEMBRETE_24H".equals(notificacao.tipo())) return new RespostaWebhookDTO("NAO_ENCONTRADA");
            return confirmar ? confirmarConsulta(notificacao) : cancelarConsulta(notificacao);
        } catch (RuntimeException falha) {
            NotificacaoErrorLogger.registrar(log, "whatsapp_webhook_processing_failed", falha);
            throw falha;
        }
    }

    private List<NotificacaoPendenteWebhook> buscarPendentes(String telefoneCanonico) {
        String semDdi = telefoneCanonico.substring(2);
        return jdbc.query("""
                SELECT n.id AS notificacao_id, n.paciente_id, n.consulta_id,
                       n.tipo_mensagem, p.telefone, c.status_consulta, c.fila_espera_id
                FROM notificacoes_whatsapp n
                JOIN pacientes p ON p.id = n.paciente_id
                JOIN consultas c ON c.id = n.consulta_id
                WHERE n.status_envio = 'PENDENTE'
                  AND n.tipo_mensagem IN ('LEMBRETE_24H', 'OFERTA_VAGA_DESISTENCIA')
                  AND (regexp_replace(p.telefone, '[^0-9]', '', 'g') = ?
                       OR regexp_replace(p.telefone, '[^0-9]', '', 'g') = ?)
                  AND ((n.tipo_mensagem = 'LEMBRETE_24H'
                        AND c.status_consulta IN ('AGENDADO', 'CONFIRMADA_24H'))
                    OR (n.tipo_mensagem = 'OFERTA_VAGA_DESISTENCIA'
                        AND c.status_consulta = 'CANCELADO_PACIENTE'))
                ORDER BY n.id
                """, (rs, row) -> {
            long fila = rs.getLong("fila_espera_id");
            Long filaId = rs.wasNull() ? null : fila;
            return new NotificacaoPendenteWebhook(rs.getLong("notificacao_id"),
                    rs.getLong("paciente_id"), rs.getLong("consulta_id"),
                    rs.getString("tipo_mensagem"), rs.getString("telefone"),
                    rs.getString("status_consulta"), filaId);
        }, telefoneCanonico, semDdi);
    }

    private RespostaWebhookDTO confirmarConsulta(NotificacaoPendenteWebhook n) {
        if (!"AGENDADO".equals(n.statusConsulta())) return new RespostaWebhookDTO("JA_PROCESSADA");
        definirOrigemAuditoria();
        int atualizadas = jdbc.update("""
                UPDATE consultas SET status_consulta='CONFIRMADA_24H', versao=versao+1
                WHERE id=? AND status_consulta='AGENDADO'
                """, n.consultaId());
        if (atualizadas != 1) return new RespostaWebhookDTO("JA_PROCESSADA");
        registrarResposta(n.notificacaoId(), "1");
        gravarMensagem(n.pacienteId(), n.consultaId(),
                "COMPROVANTE_AGENDAMENTO", "Presenca confirmada. Ate amanha!");
        return new RespostaWebhookDTO("CONFIRMADA");
    }

    private RespostaWebhookDTO cancelarConsulta(NotificacaoPendenteWebhook n) {
        if (!"AGENDADO".equals(n.statusConsulta()) && !"CONFIRMADA_24H".equals(n.statusConsulta()))
            return new RespostaWebhookDTO("JA_PROCESSADA");
        if (n.filaEsperaId() == null) return new RespostaWebhookDTO("NAO_ELEGIVEL");
        jdbc.queryForObject("SELECT id FROM fila_espera WHERE id=? FOR UPDATE", Long.class, n.filaEsperaId());
        definirOrigemAuditoria();
        int atualizadas = jdbc.update("""
                UPDATE consultas SET status_consulta='CANCELADO_PACIENTE', versao=versao+1
                WHERE id=? AND status_consulta IN ('AGENDADO','CONFIRMADA_24H')
                """, n.consultaId());
        if (atualizadas != 1) return new RespostaWebhookDTO("JA_PROCESSADA");
        boolean outraAguardando = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM fila_espera atual JOIN fila_espera outra
                  ON outra.paciente_id=atual.paciente_id
                 AND outra.procedimento_id=atual.procedimento_id
                 AND COALESCE(outra.dente,'')=COALESCE(atual.dente,'')
                 AND COALESCE(outra.classe,'')=COALESCE(atual.classe,'')
                 AND outra.status_fila='AGUARDANDO'
                 WHERE atual.id=? AND outra.id<>atual.id)
                """, Boolean.class, n.filaEsperaId()));
        jdbc.update("UPDATE fila_espera SET status_fila=?, data_saida_fila=? WHERE id=?",
                outraAguardando ? "INATIVO" : "AGUARDANDO",
                outraAguardando ? java.time.OffsetDateTime.now() : null, n.filaEsperaId());
        registrarResposta(n.notificacaoId(), "2");
        gravarAvisoCancelamento(n.consultaId(), n.pacienteId());
        notificarChamadaRapida(n.consultaId());
        return new RespostaWebhookDTO("CANCELADA");
    }

    private RespostaWebhookDTO aceitarVaga(NotificacaoPendenteWebhook n) {
        Map<String,Object> c = jdbc.queryForMap("""
                SELECT c.id,c.aluno_id,c.turma_id,c.procedimento_id,c.dente,c.classe,c.vaga_id,
                       c.status_consulta,v.data AS data_vaga,v.turno,v.bloqueada
                FROM consultas c JOIN vagas v ON v.id=c.vaga_id WHERE c.id=? FOR UPDATE OF c
                """, n.consultaId());
        if (!"CANCELADO_PACIENTE".equals(c.get("status_consulta")))
            return indisponivel(n, "A vaga nao esta mais disponivel.");
        long vagaId=((Number)c.get("vaga_id")).longValue();
        Map<String,Object> v=jdbc.queryForMap("SELECT id,bloqueada FROM vagas WHERE id=? FOR UPDATE",vagaId);
        if (Boolean.TRUE.equals(v.get("bloqueada")) || Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM consultas WHERE vaga_id=?
                AND status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                """,Boolean.class,vagaId)))
            return indisponivel(n,"A vaga foi preenchida por outra demanda.");
        Long filaId=selecionarDemanda(n.pacienteId(),c);
        if(filaId==null) return indisponivel(n,"A demanda nao e mais elegivel para esta vaga.");
        definirOrigemAuditoria();
        Number novaId=jdbc.queryForObject("""
                INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,dente,classe,
                    vaga_id,fila_espera_id,criado_por_id,status_consulta)
                SELECT ?,c.aluno_id,c.turma_id,c.procedimento_id,c.dente,c.classe,c.vaga_id,?,NULL,'AGENDADO'
                FROM consultas c WHERE c.id=? RETURNING id
                """,Number.class,n.pacienteId(),filaId,n.consultaId());
        jdbc.update("UPDATE fila_espera SET status_fila='ALOCADO',data_saida_fila=now() WHERE id=?",filaId);
        registrarResposta(n.notificacaoId(),"1");
        gravarMensagem(n.pacienteId(),novaId.longValue(),"COMPROVANTE_AGENDAMENTO",
                "Sua vaga foi confirmada. A Secretaria acompanhara o agendamento.");
        jdbc.update("""
                UPDATE notificacoes_whatsapp SET conteudo_mensagem =
                  'Esta vaga foi preenchida por outra demanda. A Secretaria avisara se surgir nova oportunidade.'
                WHERE consulta_id=? AND tipo_mensagem='OFERTA_VAGA_DESISTENCIA'
                  AND id<>? AND status_envio='PENDENTE'
                """,n.consultaId(),n.notificacaoId());
        return new RespostaWebhookDTO("VAGA_CONFIRMADA");
    }

    private Long selecionarDemanda(Long pacienteId, Map<String,Object> c) {
        Number procedimento=(Number)c.get("procedimento_id");
        if(procedimento==null) return null;
        List<Long> filas=jdbc.query("""
                SELECT f.id FROM fila_espera f
                JOIN pacientes p ON p.id=f.paciente_id AND p.situacao='ATIVO'
                JOIN procedimentos pr ON pr.id=f.procedimento_id AND pr.ativo
                JOIN turmas t ON t.id=? AND t.ativa
                JOIN disciplinas d ON d.id=t.disciplina_id AND d.ativo
                JOIN vagas v ON v.id=?
                WHERE f.paciente_id=? AND f.status_fila='AGUARDANDO'
                  AND f.procedimento_id=? AND f.dente IS NOT DISTINCT FROM ?
                  AND f.classe IS NOT DISTINCT FROM ?
                  AND fn_procedimento_permitido(d.id,f.procedimento_id,f.dente,f.classe)
                  AND NOT EXISTS (SELECT 1 FROM consultas a WHERE a.fila_espera_id=f.id
                    AND a.status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                  AND NOT EXISTS (SELECT 1 FROM consultas cp JOIN vagas vp ON vp.id=cp.vaga_id
                    WHERE cp.paciente_id=f.paciente_id AND vp.data=v.data AND vp.turno=v.turno
                    AND cp.status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                  AND NOT EXISTS (SELECT 1 FROM consultas ca JOIN vagas va ON va.id=ca.vaga_id
                    WHERE ca.aluno_id=? AND va.data=v.data AND va.turno=v.turno
                    AND ca.status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                ORDER BY CASE f.nivel_urgencia WHEN 'ALTA' THEN 1 WHEN 'PNE' THEN 2
                         WHEN 'MEDIA' THEN 3 ELSE 4 END,
                         f.data_entrada_fila ASC,f.prioridade_reagendamento DESC
                LIMIT 1 FOR UPDATE OF f SKIP LOCKED
                """,(rs,row)->rs.getLong(1),c.get("turma_id"),c.get("vaga_id"),pacienteId,
                procedimento.longValue(),c.get("dente"),c.get("classe"),c.get("aluno_id"));
        return filas.isEmpty()?null:filas.getFirst();
    }

    private RespostaWebhookDTO indisponivel(NotificacaoPendenteWebhook n,String mensagem) {
        registrarResposta(n.notificacaoId(),"1");
        jdbc.update("UPDATE notificacoes_whatsapp SET conteudo_mensagem=? WHERE id=?",mensagem,n.notificacaoId());
        return new RespostaWebhookDTO("VAGA_INDISPONIVEL");
    }

    private void notificarChamadaRapida(long consultaId) {
        String codigo = "OFERTA_VAGA_DESISTENCIA";
        if (!automacaoAtiva(codigo)) {
            registrarExecucao(codigo, "DESATIVADA", 0, null);
            return;
        }
        List<Map<String, Object>> candidatos = jdbc.queryForList("""
                SELECT f.paciente_id, p.nome_completo, c.id AS consulta_id, v.data, v.turno,
                       responsavel.nome AS profissional, pr.nome AS procedimento, tm.conteudo
                FROM consultas c JOIN vagas v ON v.id=c.vaga_id
                JOIN turmas t ON t.id=c.turma_id JOIN disciplinas d ON d.id=t.disciplina_id AND d.ativo
                JOIN fila_espera f ON f.status_fila='AGUARDANDO'
                  AND f.procedimento_id=c.procedimento_id AND f.dente IS NOT DISTINCT FROM c.dente
                  AND f.classe IS NOT DISTINCT FROM c.classe
                JOIN pacientes p ON p.id=f.paciente_id AND p.situacao='ATIVO'
                JOIN procedimentos pr ON pr.id=f.procedimento_id AND pr.ativo
                LEFT JOIN usuarios responsavel ON responsavel.id=c.aluno_id
                JOIN automacoes_whatsapp a ON a.codigo=? AND a.ativo=TRUE
                JOIN templates_mensagem tm ON tm.codigo=a.template_codigo AND tm.ativo=TRUE
                WHERE c.id=? AND c.status_consulta='CANCELADO_PACIENTE'
                  AND f.id IS DISTINCT FROM c.fila_espera_id
                  AND fn_procedimento_permitido(d.id,f.procedimento_id,f.dente,f.classe)
                  AND NOT EXISTS (SELECT 1 FROM consultas ativa WHERE ativa.fila_espera_id=f.id
                    AND ativa.status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                  AND NOT EXISTS (SELECT 1 FROM consultas cp JOIN vagas vp ON vp.id=cp.vaga_id
                    WHERE cp.paciente_id=f.paciente_id AND vp.data=v.data AND vp.turno=v.turno
                    AND cp.status_consulta NOT IN ('CANCELADO_SECRETARIA','CANCELADO_PACIENTE'))
                ORDER BY CASE f.nivel_urgencia WHEN 'ALTA' THEN 1 WHEN 'PNE' THEN 2
                         WHEN 'MEDIA' THEN 3 ELSE 4 END,
                         f.data_entrada_fila ASC,f.prioridade_reagendamento DESC
                """, codigo, consultaId);
        int preparadas = 0;
        for (Map<String, Object> candidato : candidatos) {
            Map<String, String> valores = new HashMap<>();
            String nome = (String) candidato.get("nome_completo");
            String data = DATA_BR.format(((java.sql.Date) candidato.get("data")).toLocalDate());
            String turno = "MANHA".equals(candidato.get("turno")) ? "manhã" : "tarde";
            valores.put("nome_paciente", nome);
            valores.put("nomePaciente", nome);
            valores.put("nome_clinica", "Clínica de Odontologia da UniCatólica");
            valores.put("nomeClinica", "Clínica de Odontologia da UniCatólica");
            valores.put("data", data);
            valores.put("data_consulta", data);
            valores.put("dataConsulta", data);
            valores.put("turno", turno);
            valores.put("profissional", (String) candidato.get("profissional"));
            valores.put("procedimento", (String) candidato.get("procedimento"));
            String conteudo = TemplateWhatsappRenderer.renderizar(codigo,
                    (String) candidato.get("conteudo"), valores);
            preparadas += jdbc.update("""
                    INSERT INTO notificacoes_whatsapp
                        (paciente_id, consulta_id, tipo_mensagem, conteudo_mensagem,
                         enviado_por_id, status_envio)
                    VALUES (?, ?, ?, ?, NULL, 'PENDENTE')
                    ON CONFLICT DO NOTHING
                    """, candidato.get("paciente_id"), candidato.get("consulta_id"), codigo, conteudo);
        }
        registrarExecucao(codigo, "PREPARADA", preparadas, null);
    }

    private void gravarAvisoCancelamento(long consultaId, Long pacienteId) {
        String codigo = "AVISO_CANCELAMENTO";
        if (!automacaoAtiva(codigo)) {
            registrarExecucao(codigo, "DESATIVADA", 0, null);
            return;
        }
        Map<String, Object> dados = jdbc.queryForMap("""
                SELECT p.nome_completo,v.data,v.turno,tm.conteudo,
                       responsavel.nome AS profissional,pr.nome AS procedimento
                FROM consultas c JOIN pacientes p ON p.id=c.paciente_id
                JOIN vagas v ON v.id=c.vaga_id
                LEFT JOIN usuarios responsavel ON responsavel.id=c.aluno_id
                LEFT JOIN procedimentos pr ON pr.id=c.procedimento_id
                JOIN automacoes_whatsapp a ON a.codigo=? AND a.ativo=TRUE
                JOIN templates_mensagem tm ON tm.codigo=a.template_codigo AND tm.ativo=TRUE
                WHERE c.id=?
                """, codigo, consultaId);
        String data = DATA_BR.format(((java.sql.Date) dados.get("data")).toLocalDate());
        String turno = "MANHA".equals(dados.get("turno")) ? "manhã" : "tarde";
        String nome = (String) dados.get("nome_completo");
        Map<String, String> valores = new HashMap<>();
        valores.put("nome_paciente", nome);
        valores.put("nomePaciente", nome);
        valores.put("nome_clinica", "Clínica de Odontologia da UniCatólica");
        valores.put("nomeClinica", "Clínica de Odontologia da UniCatólica");
        valores.put("data", data);
        valores.put("data_consulta", data);
        valores.put("dataConsulta", data);
        valores.put("turno", turno);
        valores.put("profissional", (String) dados.get("profissional"));
        valores.put("procedimento", (String) dados.get("procedimento"));
        String mensagem = TemplateWhatsappRenderer.renderizar(codigo,
                (String) dados.get("conteudo"), valores);
        int preparadas = jdbc.update("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id,consulta_id,tipo_mensagem,conteudo_mensagem,enviado_por_id,status_envio)
                VALUES (?,?,'AVISO_CANCELAMENTO',?,NULL,'PENDENTE')
                """, pacienteId, consultaId, mensagem);
        registrarExecucao(codigo, "PREPARADA", preparadas, null);
    }

    private boolean automacaoAtiva(String codigo) {
        Boolean ativa = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM automacoes_whatsapp a
                    JOIN templates_mensagem tm ON tm.codigo=a.template_codigo
                    WHERE a.codigo=? AND a.ativo=TRUE AND tm.ativo=TRUE
                )
                """, Boolean.class, codigo);
        return Boolean.TRUE.equals(ativa);
    }

    private void registrarExecucao(String codigo, String resultado, int preparados, String erro) {
        jdbc.update("""
                INSERT INTO execucoes_automacao_whatsapp
                    (automacao_codigo, iniciada_em, concluida_em, resultado,
                     registros_preparados, erro_resumido)
                VALUES (?, now(), now(), ?, ?, ?)
                """, codigo, resultado, preparados, erro);
    }

    private void gravarMensagem(Long pacienteId,Long consultaId,String tipo,String conteudo) {
        jdbc.update("""
                INSERT INTO notificacoes_whatsapp
                    (paciente_id,consulta_id,tipo_mensagem,conteudo_mensagem,enviado_por_id,status_envio)
                VALUES (?,?,?, ?,NULL,'PENDENTE')
                """,pacienteId,consultaId,tipo,conteudo);
    }

    private void registrarResposta(Long id,String resposta) {
        jdbc.update("""
                UPDATE notificacoes_whatsapp SET resposta_recebida=?,respondido_em=now(),
                    status_envio='CONFIRMADO_RESPOSTA'
                WHERE id=? AND status_envio='PENDENTE'
                """,resposta,id);
    }

    private void definirOrigemAuditoria() {
        jdbc.queryForObject("SELECT set_config('app.usuario_id','',true)",String.class);
        jdbc.queryForObject("SELECT set_config('app.origem','PACIENTE_WHATSAPP',true)",String.class);
    }

    private static String normalizarMensagem(String mensagem) {
        String texto=Normalizer.normalize(mensagem==null?"":mensagem,Normalizer.Form.NFD)
                .replaceAll("\\p{M}+","");
        return texto.trim().toUpperCase(Locale.ROOT);
    }
}

