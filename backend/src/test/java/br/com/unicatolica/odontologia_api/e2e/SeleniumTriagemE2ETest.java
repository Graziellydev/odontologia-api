package br.com.unicatolica.odontologia_api.e2e;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

@Tag("e2e")
class SeleniumTriagemE2ETest {
    @Test @DisplayName("TC-E2E-04 - busca dinâmica e registro de triagem") void buscaPorPrefixoERegistraTriagem() throws Exception {
        String run = UUID.randomUUID().toString().replace("-", "");
        String email = "e2e-" + run + "@test.invalid", nome = "E2E " + run;
        String procedimento = "E2E procedimento " + run;
        String prontuario = "E2E" + run.substring(0, 18);
        String cpf = E2ESupport.uniqueValidCpf();
        String senha = "E2e-Sintetico-2026!";
        try (Connection connection = DriverManager.getConnection(required("E2E_DB_URL"), required("E2E_DB_USERNAME"), required("E2E_DB_PASSWORD"))) {
            Long userId = null, patientId = null, procedureId = null;
            boolean triagemCriada = false;
            try {
                userId = insert(connection, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'SECRETARIA',?) RETURNING id",
                        nome, email, new BCryptPasswordEncoder().encode(senha), "E2E-" + run);
                patientId = insert(connection, "INSERT INTO pacientes (nome_completo,cpf,numero_prontuario,data_nascimento,telefone,bairro,cidade) VALUES (?,?,?,DATE '1990-01-01','88999999999','Teste','Teste') RETURNING id", nome, cpf, prontuario);
                procedureId = insert(connection, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'Teste',FALSE,FALSE) RETURNING id", procedimento);
                EdgeDriver driver = E2ESupport.newDriver();
                try {
                    driver.get(E2ESupport.baseUrl());
                    WebDriverWait wait = E2ESupport.waitFor(driver);
                    E2ESupport.login(driver, "Secretaria", email, senha);
                    E2ESupport.clickButton(driver, "Fila de espera");
                    E2ESupport.safeClick(driver, By.xpath("//button[normalize-space(.)='Nova triagem']"));
                    var search = wait.until(ExpectedConditions.visibilityOfElementLocated(
                            By.cssSelector("[role='dialog'] input[role='combobox']")));
                    search.sendKeys(cpf);
                    E2ESupport.safeClick(driver, By.xpath("//*[@role='option' and contains(.,'" + nome + "') and contains(.,'" + cpf + "')]"));
                    assertTrue(driver.findElement(By.cssSelector("[role='dialog'] input[role='combobox']")).getAttribute("value").contains(cpf));
                    var selection = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("[role='dialog'] select[required]")));
                    new Select(selection).selectByValue(procedureId.toString());
                    E2ESupport.safeClick(driver, By.xpath("//button[normalize-space(.)='Salvar triagem']"));
                    wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector("[role='dialog']")));
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//*[contains(@class,'toast-confirmacao') and contains(.,'Triagem')]")));
                    try (PreparedStatement check = connection.prepareStatement("SELECT count(*) FROM fila_espera WHERE paciente_id=? AND procedimento_id=?")) {
                        check.setLong(1, patientId); check.setLong(2, procedureId);
                        try (var rs = check.executeQuery()) { assertTrue(rs.next()); assertEquals(1, rs.getInt(1)); triagemCriada = true; }
                    }
                } finally { driver.quit(); }
            } finally {
                java.util.List<String> errors = new java.util.ArrayList<>();
                if (patientId != null && procedureId != null)
                    cleanup(connection, errors, "DELETE FROM fila_espera WHERE paciente_id=? AND procedimento_id=?", patientId, procedureId, triagemCriada);
                if (patientId != null) {
                    cleanupByPatient(connection, errors,
                            "DELETE FROM triagem_itens WHERE triagem_id IN (SELECT id FROM triagens WHERE paciente_id=?)", patientId);
                    cleanupByPatient(connection, errors, "DELETE FROM triagens WHERE paciente_id=?", patientId);
                }
                if (patientId != null) cleanup(connection, errors, "DELETE FROM pacientes WHERE id=? AND cpf=?", patientId, cpf, true);
                if (procedureId != null) cleanup(connection, errors, "DELETE FROM procedimentos WHERE id=? AND nome=?", procedureId, procedimento, true);
                if (userId != null) cleanup(connection, errors, "DELETE FROM usuarios WHERE id=? AND email=?", userId, email, true);
                assertTrue(errors.isEmpty(), "Falha ao limpar fixtures: " + errors);
            }
        }
    }
    private static void cleanup(Connection connection, java.util.List<String> errors, String sql, Object first, Object second, boolean required) {
        try (var statement = connection.prepareStatement(sql)) {
            statement.setObject(1, first); statement.setObject(2, second);
            int removed = statement.executeUpdate();
            if (required && removed != 1) errors.add(sql);
        } catch (java.sql.SQLException ex) { errors.add(sql + ": " + ex.getSQLState()); }
    }
    private static void cleanupByPatient(Connection connection, java.util.List<String> errors, String sql, long patientId) {
        try (var statement = connection.prepareStatement(sql)) {
            statement.setLong(1, patientId);
            statement.executeUpdate();
        } catch (java.sql.SQLException ex) {
            errors.add(sql + ": " + ex.getSQLState());
        }
    }
    private static long insert(Connection connection, String sql, String... values) throws Exception {
        try (var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setString(i + 1, values[i]);
            try (var rs = statement.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
        }
    }
    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException(name + " deve estar configurada em memória");
        return value;
    }
}
