package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

public record CandidatoChamadaRapidaDTO(
        Long pacienteId,
        String paciente,
        String telefoneMascarado,
        String prioridade,
        int diasDeEspera,
        boolean prioridadeRemarcacao,
        String situacaoOferta,
        boolean aceitou) {
}
