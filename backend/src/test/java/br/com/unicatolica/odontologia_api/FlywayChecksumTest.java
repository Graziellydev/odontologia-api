package br.com.unicatolica.odontologia_api;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FlywayChecksumTest {
    @TempDir Path migrations;

    @Test void migracaoAlteradaEhRejeitadaNaValidacao() throws Exception {
        Path sql = migrations.resolve("V1__teste.sql");
        Files.writeString(sql, "CREATE TABLE exemplo (id INTEGER);\n");
        Flyway flyway = Flyway.configure()
                .dataSource("jdbc:h2:mem:checksum_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1", "sa", "")
                .locations("filesystem:" + migrations.toAbsolutePath())
                .validateOnMigrate(true).load();
        flyway.migrate();
        Files.writeString(sql, "CREATE TABLE exemplo (id BIGINT);\n");
        assertThrows(FlywayException.class, flyway::migrate);
    }
}
