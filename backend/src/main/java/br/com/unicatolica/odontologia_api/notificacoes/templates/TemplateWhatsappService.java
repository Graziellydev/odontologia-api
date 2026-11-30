package br.com.unicatolica.odontologia_api.notificacoes.templates;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TemplateWhatsappService {

    private static final List<String> CODIGOS = List.of(
            "LEMBRETE_24H", "AVISO_REMARCACAO", "AVISO_CANCELAMENTO",
            "OFERTA_VAGA_DESISTENCIA", "PESQUISA_SATISFACAO");
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public List<TemplateWhatsappDTO> listar() {
        String placeholders = String.join(",", java.util.Collections.nCopies(CODIGOS.size(), "?"));
        return jdbc.query("""
                SELECT codigo, descricao, conteudo, ativo, atualizado_por_id, atualizado_em
                FROM templates_mensagem
                WHERE codigo IN (%s)
                ORDER BY array_position(ARRAY['LEMBRETE_24H','AVISO_REMARCACAO',
                    'AVISO_CANCELAMENTO','OFERTA_VAGA_DESISTENCIA','PESQUISA_SATISFACAO'], codigo)
                """.formatted(placeholders), (rs, row) -> {
            long responsavel = rs.getLong("atualizado_por_id");
            Long responsavelId = rs.wasNull() ? null : responsavel;
            Timestamp atualizado = rs.getTimestamp("atualizado_em");
            return new TemplateWhatsappDTO(
                    rs.getString("codigo"), rs.getString("descricao"), rs.getString("conteudo"),
                    rs.getBoolean("ativo"), responsavelId,
                    atualizado == null ? null : atualizado.toInstant().atOffset(ZoneOffset.UTC),
                    TemplateWhatsappRenderer.variaveisDisponiveis());
        }, CODIGOS.toArray());
    }

    @Transactional
    public TemplateWhatsappDTO atualizar(String codigo, String conteudo, Long usuarioId) {
        String canonico = validarCodigo(codigo);
        TemplateWhatsappRenderer.validarConteudo(conteudo);
        int atualizadas = jdbc.update("""
                UPDATE templates_mensagem
                SET conteudo = ?, atualizado_por_id = ?, atualizado_em = now()
                WHERE codigo = ?
                """, conteudo, usuarioId, canonico);
        if (atualizadas == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo de mensagem não encontrado.");
        }
        return buscar(canonico);
    }

    @Transactional
    public TemplateWhatsappDTO ativar(String codigo, boolean ativo, Long usuarioId) {
        String canonico = validarCodigo(codigo);
        TemplateWhatsappDTO atual = buscar(canonico);
        if (ativo) TemplateWhatsappRenderer.validarConteudo(atual.conteudo());
        jdbc.update("""
                UPDATE templates_mensagem
                SET ativo = ?, atualizado_por_id = ?, atualizado_em = now()
                WHERE codigo = ?
                """, ativo, usuarioId, canonico);
        return buscar(canonico);
    }

    private TemplateWhatsappDTO buscar(String codigo) {
        return jdbc.query("""
                SELECT codigo, descricao, conteudo, ativo, atualizado_por_id, atualizado_em
                FROM templates_mensagem WHERE codigo = ?
                """, rs -> {
            if (!rs.next()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo de mensagem não encontrado.");
            }
            long responsavel = rs.getLong("atualizado_por_id");
            Long responsavelId = rs.wasNull() ? null : responsavel;
            Timestamp atualizado = rs.getTimestamp("atualizado_em");
            return new TemplateWhatsappDTO(
                    rs.getString("codigo"), rs.getString("descricao"), rs.getString("conteudo"),
                    rs.getBoolean("ativo"), responsavelId,
                    atualizado == null ? null : atualizado.toInstant().atOffset(ZoneOffset.UTC),
                    TemplateWhatsappRenderer.variaveisDisponiveis());
        }, codigo);
    }

    private String validarCodigo(String codigo) {
        String canonico = TemplateWhatsappRenderer.normalizarCodigo(codigo);
        if (!CODIGOS.contains(canonico)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo de mensagem não encontrado.");
        }
        return canonico;
    }
}
