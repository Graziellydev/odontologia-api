package br.com.unicatolica.odontologia_api.notificacoes.templates;

import java.time.OffsetDateTime;
import java.util.List;

public record TemplateWhatsappDTO(
        String codigo,
        String descricao,
        String conteudo,
        boolean ativo,
        Long atualizadoPorId,
        OffsetDateTime atualizadoEm,
        List<String> variaveisDisponiveis) {
}
