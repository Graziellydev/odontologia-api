package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;

class E2EEnvironmentTest {
    @Test
    void missingSettingReportsNameWithoutEchoingValue() {
        var error = assertThrows(IllegalStateException.class,
                () -> E2EEnvironment.required(Map.of("OTHER", "secret-value"), "E2E_DB_PASSWORD"));

        assertTrue(error.getMessage().contains("E2E_DB_PASSWORD"));
        assertTrue(!error.getMessage().contains("secret-value"));
    }

    @Test
    void resolvesOnlySupportedSeedProfiles() {
        var values = Map.of(
                "E2E_SECRETARIA_USERNAME", "secretaria@test.invalid",
                "E2E_SECRETARIA_PASSWORD", "secret",
                "E2E_ALUNO_USERNAME", "aluno@test.invalid",
                "E2E_ALUNO_PASSWORD", "secret",
                "E2E_COORDENADOR_USERNAME", "coordenador@test.invalid",
                "E2E_COORDENADOR_PASSWORD", "secret");

        var credentials = E2EEnvironment.credentialsFor(values, "SECRETARIA");

        assertEquals("secretaria@test.invalid", credentials.username());
        assertEquals("secret", credentials.password());
        assertThrows(IllegalArgumentException.class, () -> E2EEnvironment.credentialsFor(values, "PACIENTE"));
    }

    @Test
    void fixtureScopeRemovesRowsInReverseRegisteredOrder() throws Exception {
        try (var keeper = DriverManager.getConnection("jdbc:h2:mem:e2e-fixture-test;DB_CLOSE_DELAY=-1")) {
            keeper.createStatement().execute("CREATE TABLE IF NOT EXISTS fixture_test(id INT PRIMARY KEY)");
            keeper.createStatement().execute("DELETE FROM fixture_test");
            keeper.createStatement().execute("INSERT INTO fixture_test VALUES (1)");
        }
        var scoped = DriverManager.getConnection("jdbc:h2:mem:e2e-fixture-test;DB_CLOSE_DELAY=-1");
        var fixtures = new E2ESupport.FixtureScope(scoped);
        fixtures.cleanup("DELETE FROM fixture_test WHERE id=?", 1);
        fixtures.close();

        try (var check = DriverManager.getConnection("jdbc:h2:mem:e2e-fixture-test;DB_CLOSE_DELAY=-1");
             var statement = check.createStatement();
             var rows = statement.executeQuery("SELECT COUNT(*) FROM fixture_test")) {
            rows.next();
            assertEquals(0, rows.getInt(1));
        }
    }

    @Test
    void unavailableServicesFailWithSafeDiagnostic() {
        var error = assertThrows(IllegalStateException.class,
                () -> E2ESupport.requireServicesReachable("http://127.0.0.1:1/"));
        assertTrue(error.getMessage().contains("127.0.0.1"));
        assertTrue(!error.getMessage().contains("password"));
    }
}
