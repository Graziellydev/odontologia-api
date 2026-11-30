package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import java.time.OffsetDateTime;

public record ExecucaoAutomacaoWhatsappDTO(
        Long id,
        OffsetDateTime iniciadaEm,
        OffsetDateTime concluidaEm,
        String resultado,
        int registrosPreparados,
        String erroResumido) {
}
