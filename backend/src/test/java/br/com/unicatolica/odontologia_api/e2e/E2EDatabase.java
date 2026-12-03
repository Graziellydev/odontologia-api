package br.com.unicatolica.odontologia_api.e2e;

import java.sql.Connection;
import java.sql.DriverManager;

/** Connections for mutable E2E fixtures must target an explicitly configured isolated database. */
final class E2EDatabase {
    private E2EDatabase() { }

    static Connection connect() throws java.sql.SQLException {
        String url = E2EEnvironment.required("E2E_DB_URL");
        String username = E2EEnvironment.required("E2E_DB_USERNAME");
        String password = E2EEnvironment.required("E2E_DB_PASSWORD");
        return DriverManager.getConnection(url, username, password);
    }
}
