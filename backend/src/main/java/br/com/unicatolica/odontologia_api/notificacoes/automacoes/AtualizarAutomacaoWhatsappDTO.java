package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AtualizarAutomacaoWhatsappDTO(
        @NotNull Boolean ativo,
        @NotBlank @Size(max = 50) String templateCodigo) {
}
