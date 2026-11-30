package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ChamadaRapidaRepository {

    private final JdbcTemplate jdbc;

    public List<ChamadaRapidaDTO> listar() {
        List<Registro> registros = jdbc.query("""
                SELECT origem.id AS consulta_origem_id, v.id AS vaga_id, pr.nome AS procedimento,
                       ca.numero AS cadeira, origem.dente, origem.classe, v.data, v.turno,
                       oferta.paciente_id, p.nome_completo AS paciente, p.telefone,
                       f.nivel_urgencia, f.prioridade_reagendamento, f.data_entrada_fila,
                       CASE WHEN ativa.id IS NOT NULL AND ativa.paciente_id = oferta.paciente_id
                            THEN TRUE ELSE FALSE END AS aceitou,
                       CASE WHEN ativa.id IS NOT NULL AND ativa.paciente_id = oferta.paciente_id
                            THEN 'ACEITA'
                            WHEN ativa.id IS NOT NULL THEN 'INDISPONIVEL'
                            WHEN oferta.status_envio = 'ERRO' THEN 'FALHA'
                            ELSE 'AGUARDANDO' END AS situacao_oferta,
                       primeiro.nome_completo AS primeiro_aceite
                FROM consultas origem
                JOIN vagas v ON v.id = origem.vaga_id
                JOIN cadeiras ca ON ca.id = v.cadeira_id
                LEFT JOIN procedimentos pr ON pr.id = origem.procedimento_id
                JOIN notificacoes_whatsapp oferta
                  ON oferta.consulta_id = origem.id
                 AND oferta.tipo_mensagem = 'OFERTA_VAGA_DESISTENCIA'
                JOIN pacientes p ON p.id = oferta.paciente_id
                LEFT JOIN LATERAL (
                    SELECT fila.nivel_urgencia, fila.prioridade_reagendamento, fila.data_entrada_fila
                    FROM fila_espera fila
                    WHERE fila.paciente_id = oferta.paciente_id
                      AND fila.procedimento_id = origem.procedimento_id
                      AND fila.dente IS NOT DISTINCT FROM origem.dente
                      AND fila.classe IS NOT DISTINCT FROM origem.classe
                      AND fila.status_fila IN ('AGUARDANDO', 'ALOCADO')
                    ORDER BY CASE fila.nivel_urgencia WHEN 'ALTA' THEN 1 WHEN 'PNE' THEN 2
                             WHEN 'MEDIA' THEN 3 ELSE 4 END,
                             fila.prioridade_reagendamento DESC, fila.data_entrada_fila ASC
                    LIMIT 1
                ) f ON TRUE
                LEFT JOIN consultas ativa ON ativa.vaga_id = origem.vaga_id
                  AND ativa.status_consulta NOT IN ('CANCELADO_SECRETARIA', 'CANCELADO_PACIENTE')
                LEFT JOIN pacientes primeiro ON primeiro.id = ativa.paciente_id
                WHERE origem.status_consulta = 'CANCELADO_PACIENTE'
                ORDER BY origem.id DESC,
                         CASE f.nivel_urgencia WHEN 'ALTA' THEN 1 WHEN 'PNE' THEN 2
                              WHEN 'MEDIA' THEN 3 ELSE 4 END,
                         f.prioridade_reagendamento DESC, f.data_entrada_fila ASC,
                         oferta.criado_em, oferta.id
                """, (rs, row) -> new Registro(
                rs.getLong("consulta_origem_id"), rs.getLong("vaga_id"), rs.getString("procedimento"),
                rs.getString("cadeira"), rs.getString("dente"), rs.getString("classe"),
                rs.getObject("data", java.time.LocalDate.class), rs.getString("turno"),
                rs.getLong("paciente_id"), rs.getString("paciente"), rs.getString("telefone"),
                rs.getString("nivel_urgencia"), rs.getBoolean("prioridade_reagendamento"),
                rs.getTimestamp("data_entrada_fila"), rs.getBoolean("aceitou"),
                rs.getString("situacao_oferta"), rs.getString("primeiro_aceite")));

        Map<Long, Grupo> grupos = new LinkedHashMap<>();
        for (Registro registro : registros) {
            Grupo grupo = grupos.computeIfAbsent(registro.consultaOrigemId(), ignored -> new Grupo(registro));
            int diasEspera = registro.dataEntradaFila() == null ? 0
                    : Math.max(0, (int) java.time.temporal.ChronoUnit.DAYS.between(
                    registro.dataEntradaFila().toInstant().atZone(java.time.ZoneId.of("America/Fortaleza")).toLocalDate(),
                    java.time.LocalDate.now(java.time.ZoneId.of("America/Fortaleza"))));
            grupo.candidatos().add(new CandidatoChamadaRapidaDTO(
                    registro.pacienteId(), registro.paciente(), mascarar(registro.telefone()),
                    registro.prioridade() == null ? "SEM_PRIORIDADE" : registro.prioridade(),
                    diasEspera, registro.prioridadeRemarcacao(), registro.situacaoOferta(), registro.aceitou()));
            if (grupo.primeiroAceite() == null && registro.primeiroAceite() != null) {
                grupo.primeiroAceite(registro.primeiroAceite());
            }
        }
        return grupos.values().stream().map(Grupo::dto).toList();
    }

    private static String mascarar(String telefone) {
        if (telefone == null) return null;
        String digitos = telefone.replaceAll("\\D", "");
        if (digitos.length() < 4) return "••••";
        return "•••••" + digitos.substring(digitos.length() - 4);
    }

    private record Registro(
            long consultaOrigemId, long vagaId, String procedimento, String cadeira,
            String dente, String classe, java.time.LocalDate data, String turno,
            long pacienteId, String paciente, String telefone, String prioridade,
            boolean prioridadeRemarcacao, java.sql.Timestamp dataEntradaFila,
            boolean aceitou, String situacaoOferta, String primeiroAceite) {
    }

    private static final class Grupo {
        private final Registro base;
        private final List<CandidatoChamadaRapidaDTO> candidatos = new ArrayList<>();
        private String primeiroAceite;

        private Grupo(Registro base) {
            this.base = base;
        }

        private List<CandidatoChamadaRapidaDTO> candidatos() {
            return candidatos;
        }

        private String primeiroAceite() {
            return primeiroAceite;
        }

        private void primeiroAceite(String valor) {
            primeiroAceite = valor;
        }

        private ChamadaRapidaDTO dto() {
            String situacao = candidatos.stream().anyMatch(CandidatoChamadaRapidaDTO::aceitou)
                    ? "ACEITA" : candidatos.stream().allMatch(c -> "FALHA".equals(c.situacaoOferta()))
                    ? "FALHA" : "AGUARDANDO";
            return new ChamadaRapidaDTO(base.consultaOrigemId(), base.vagaId(), base.procedimento(),
                    base.cadeira(), base.dente(), base.classe(), base.data(), base.turno(),
                    situacao, primeiroAceite, List.copyOf(candidatos));
        }
    }
}
