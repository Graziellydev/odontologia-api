package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

import java.time.LocalDate;
import java.util.List;

public record ChamadaRapidaDTO(
        Long consultaOrigemId,
        Long vagaId,
        String procedimento,
        String cadeira,
        String dente,
        String classe,
        LocalDate data,
        String turno,
        String situacaoOferta,
        String primeiroAceite,
        List<CandidatoChamadaRapidaDTO> candidatos) {
}
