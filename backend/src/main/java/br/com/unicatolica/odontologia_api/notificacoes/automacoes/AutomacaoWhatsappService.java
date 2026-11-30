package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AutomacaoWhatsappService {

    private static final Set<String> CODIGOS = Set.of(
            "LEMBRETE_24H", "AVISO_REMARCACAO", "AVISO_CANCELAMENTO",
            "OFERTA_VAGA_DESISTENCIA", "PESQUISA_SATISFACAO");
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public List<AutomacaoWhatsappDTO> listar() {
        return jdbc.query("""
                SELECT a.codigo, a.descricao, a.evento_disparador, a.antecedencia_minutos,
                       a.template_codigo, tm.descricao AS template_descricao, a.ativo,
                       exec.iniciada_em AS ultima_execucao_em, exec.resultado AS ultimo_resultado,
                       COALESCE(exec.registros_preparados, 0) AS registros_preparados,
                       falha.iniciada_em AS ultima_falha_em, falha.erro_resumido AS ultima_falha
                FROM automacoes_whatsapp a
                JOIN templates_mensagem tm ON tm.codigo = a.template_codigo
                LEFT JOIN LATERAL (
                    SELECT e.iniciada_em, e.resultado, e.registros_preparados
                    FROM execucoes_automacao_whatsapp e
                    WHERE e.automacao_codigo = a.codigo
                    ORDER BY e.iniciada_em DESC, e.id DESC LIMIT 1
                ) exec ON TRUE
                LEFT JOIN LATERAL (
                    SELECT e.iniciada_em, e.erro_resumido
                    FROM execucoes_automacao_whatsapp e
                    WHERE e.automacao_codigo = a.codigo AND e.resultado = 'FALHA'
                    ORDER BY e.iniciada_em DESC, e.id DESC LIMIT 1
                ) falha ON TRUE
                ORDER BY a.codigo
                """, (rs, row) -> new AutomacaoWhatsappDTO(
                rs.getString("codigo"), rs.getString("descricao"), rs.getString("evento_disparador"),
                rs.getInt("antecedencia_minutos"), rs.getString("template_codigo"),
                rs.getString("template_descricao"), rs.getBoolean("ativo"),
                offset(rs, "ultima_execucao_em"), rs.getString("ultimo_resultado"),
                rs.getInt("registros_preparados"), offset(rs, "ultima_falha_em"),
                rs.getString("ultima_falha")));
    }

    @Transactional(readOnly = true)
    public List<ExecucaoAutomacaoWhatsappDTO> historico(String codigo) {
        String canonico = validarCodigo(codigo);
        exigirExistente(canonico);
        return jdbc.query("""
                SELECT id, iniciada_em, concluida_em, resultado, registros_preparados, erro_resumido
                FROM execucoes_automacao_whatsapp
                WHERE automacao_codigo = ?
                ORDER BY iniciada_em DESC, id DESC
                LIMIT 50
                """, (rs, row) -> new ExecucaoAutomacaoWhatsappDTO(
                rs.getLong("id"), offset(rs, "iniciada_em"), offset(rs, "concluida_em"),
                rs.getString("resultado"), rs.getInt("registros_preparados"),
                rs.getString("erro_resumido")), canonico);
    }

    @Transactional
    public AutomacaoWhatsappDTO atualizar(
            String codigo, boolean ativo, String templateCodigo, Long usuarioId) {
        String canonico = validarCodigo(codigo);
        String modelo = validarCodigo(templateCodigo);
        Boolean modeloAtivo = jdbc.queryForObject(
                "SELECT ativo FROM templates_mensagem WHERE codigo = ?", Boolean.class, modelo);
        if (modeloAtivo == null || !modeloAtivo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A automação precisa estar associada a um modelo ativo.");
        }
        int atualizados = jdbc.update("""
                UPDATE automacoes_whatsapp
                SET ativo = ?, template_codigo = ?, atualizado_por_id = ?, atualizado_em = now()
                WHERE codigo = ?
                """, ativo, modelo, usuarioId, canonico);
        if (atualizados == 0) throw naoEncontrada();
        return listar().stream().filter(item -> item.codigo().equals(canonico))
                .findFirst().orElseThrow(AutomacaoWhatsappService::naoEncontrada);
    }

    @Transactional(readOnly = true)
    public boolean ativa(String codigo) {
        String canonico = validarCodigo(codigo);
        Boolean ativa = jdbc.queryForObject("""
                SELECT COALESCE((
                    SELECT a.ativo AND tm.ativo
                    FROM automacoes_whatsapp a
                    JOIN templates_mensagem tm ON tm.codigo = a.template_codigo
                    WHERE a.codigo = ?
                ), TRUE)
                """, Boolean.class, canonico);
        return Boolean.TRUE.equals(ativa);
    }

    @Transactional
    public void registrarExecucao(String codigo, String resultado, int registros, String erro) {
        String canonico = validarCodigo(codigo);
        if (!Set.of("PREPARADA", "DESATIVADA", "FALHA").contains(resultado)) {
            throw new IllegalArgumentException("Resultado de automação inválido.");
        }
        String resumo = erro == null ? null : erro.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (resumo != null && resumo.length() > 1000) resumo = resumo.substring(0, 1000);
        jdbc.update("""
                INSERT INTO execucoes_automacao_whatsapp
                    (automacao_codigo, iniciada_em, concluida_em, resultado,
                     registros_preparados, erro_resumido)
                VALUES (?, now(), now(), ?, ?, ?)
                """, canonico, resultado, Math.max(registros, 0), resumo);
    }

    private void exigirExistente(String codigo) {
        Boolean existe = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM automacoes_whatsapp WHERE codigo = ?)",
                Boolean.class, codigo);
        if (!Boolean.TRUE.equals(existe)) throw naoEncontrada();
    }

    private String validarCodigo(String codigo) {
        String canonico = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
        if (!CODIGOS.contains(canonico)) throw naoEncontrada();
        return canonico;
    }

    private static ResponseStatusException naoEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Automação não encontrada.");
    }

    private static java.time.OffsetDateTime offset(java.sql.ResultSet rs, String coluna)
            throws java.sql.SQLException {
        Timestamp valor = rs.getTimestamp(coluna);
        return valor == null ? null : valor.toInstant().atOffset(ZoneOffset.UTC);
    }
}
