package br.com.unicatolica.odontologia_api.notificacoes.templates;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AtualizarTemplateWhatsappDTO(
        @NotBlank @Size(max = 4000) String conteudo) {
}
