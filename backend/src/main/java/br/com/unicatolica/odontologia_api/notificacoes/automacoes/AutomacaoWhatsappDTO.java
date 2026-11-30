package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import java.time.OffsetDateTime;

public record AutomacaoWhatsappDTO(
        String codigo,
        String descricao,
        String eventoDisparador,
        int antecedenciaMinutos,
        String templateCodigo,
        String templateDescricao,
        boolean ativo,
        OffsetDateTime ultimaExecucaoEm,
        String resultadoUltimaExecucao,
        int registrosPreparados,
        OffsetDateTime ultimaFalhaEm,
        String ultimaFalha) {
}
