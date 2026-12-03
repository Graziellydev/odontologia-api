package br.com.unicatolica.odontologia_api.e2e;

import java.sql.PreparedStatement;
import java.util.UUID;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

record E2EUserFixture(long id, String username, String password, String profile) {
    static E2EUserFixture create(E2ESupport.FixtureScope fixtures, String profile) throws Exception {
        String normalized = profile.toUpperCase(java.util.Locale.ROOT);
        String run = UUID.randomUUID().toString().replace("-", "");
        String username = "e2e-" + run + "@test.invalid";
        String password = "Synthetic-" + run + "!";
        long id;
        try (PreparedStatement statement = fixtures.connection().prepareStatement(
                "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,?,?) RETURNING id")) {
            statement.setString(1, "E2E " + normalized + " " + run);
            statement.setString(2, username);
            statement.setString(3, new BCryptPasswordEncoder().encode(password));
            statement.setString(4, normalized);
            statement.setString(5, "E2E-" + run + "-" + normalized);
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Não foi possível criar usuário de fixture E2E");
                id = result.getLong(1);
            }
        }
        fixtures.cleanup("DELETE FROM usuarios WHERE id=? AND email=?", id, username);
        return new E2EUserFixture(id, username, password, normalized);
    }

    String profileTab() {
        return switch (profile) {
            case "SECRETARIA" -> "Secretaria";
            case "ALUNO" -> "Aluno";
            case "COORDENADOR" -> "Coordenador";
            default -> throw new IllegalStateException("Perfil de fixture sem aba de login");
        };
    }
}
