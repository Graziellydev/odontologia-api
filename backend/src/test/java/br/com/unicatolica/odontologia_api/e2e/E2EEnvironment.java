package br.com.unicatolica.odontologia_api.e2e;

import java.util.Map;

/** Reads test-only configuration without echoing secret values. */
final class E2EEnvironment {
    private E2EEnvironment() { }

    static String required(String name) {
        return required(System.getenv(), name);
    }

    static String required(Map<String, String> values, String name) {
        String value = values.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " deve estar configurada no ambiente E2E");
        }
        return value;
    }

    static Credentials credentialsFor(String profile) {
        return credentialsFor(System.getenv(), profile);
    }

    static Credentials credentialsFor(Map<String, String> values, String profile) {
        String normalized = profile == null ? "" : profile.trim().toUpperCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("SECRETARIA", "ALUNO", "COORDENADOR").contains(normalized)) {
            throw new IllegalArgumentException("Perfil E2E não suportado");
        }
        String prefix = "E2E_" + normalized + "_";
        return new Credentials(required(values, prefix + "USERNAME"), required(values, prefix + "PASSWORD"));
    }

    record Credentials(String username, String password) { }
}
