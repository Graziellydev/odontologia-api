package br.com.unicatolica.odontologia_api.notificacoes.templates;

import jakarta.validation.constraints.NotNull;

public record AtivarTemplateWhatsappDTO(@NotNull Boolean ativo) {
}
