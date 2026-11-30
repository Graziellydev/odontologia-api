package br.com.unicatolica.odontologia_api.e2e;

import java.sql.DriverManager;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;

/** Exercita login por perfil com contas sintéticas próprias, removidas ao final. */
@Tag("e2e")
class SeleniumLoginPerfisE2ETest {
    private record Conta(long id, String email, String perfil, String aba) { }

    @Test void loginValidoNosTresPerfis() throws Exception {
        String url = required("DB_URL");
        String username = required("DB_USERNAME");
        String password = required("DB_PASSWORD");
        String run = UUID.randomUUID().toString().replace("-", "");
        String syntheticPassword = "E2e-Sintetico-2026!";
        String hash = new BCryptPasswordEncoder().encode(syntheticPassword);
        List<Conta> contas = new ArrayList<>();
        try (var connection = DriverManager.getConnection(url, username, password)) {
            try {
                for (String[] perfil : new String[][] {{"ALUNO", "Aluno"}, {"SECRETARIA", "Secretaria"}, {"COORDENADOR", "Coordenador"}}) {
                    String email = "e2e-" + run + "-" + perfil[0].toLowerCase() + "@test.invalid";
                    try (var statement = connection.prepareStatement("INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,?,?) RETURNING id")) {
                        statement.setString(1, "E2E " + run); statement.setString(2, email);
                        statement.setString(3, hash); statement.setString(4, perfil[0]);
                        statement.setString(5, "E2E-" + run + "-" + perfil[0]);
                        try (var result = statement.executeQuery()) {
                            assertTrue(result.next());
                            contas.add(new Conta(result.getLong(1), email, perfil[0], perfil[1]));
                        }
                    }
                }
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox");
                EdgeDriver driver = new EdgeDriver(options);
                try {
                    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
                    for (Conta conta : contas) {
                        driver.get("http://localhost:5173/");
                        driver.manage().deleteAllCookies();
                        driver.executeScript("window.localStorage.clear()");
                        driver.navigate().refresh();
                        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='" + conta.aba() + "']"))).click();
                        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(conta.email());
                        driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys(syntheticPassword);
                        driver.findElement(By.cssSelector("button[type='submit']")).click();
                        wait.until(d -> ((org.openqa.selenium.JavascriptExecutor) d).executeScript("return window.localStorage.getItem('usuarioLogado')") != null);
                        String stored = String.valueOf(driver.executeScript("return window.localStorage.getItem('usuarioLogado')"));
                        assertTrue(stored.contains("\"perfil\":\"" + conta.perfil() + "\""));
                    }
                } finally {
                    driver.quit();
                }
            } finally {
                List<Long> falhasLimpeza = new ArrayList<>();
                for (Conta conta : contas) {
                    try (var statement = connection.prepareStatement("DELETE FROM usuarios WHERE id=? AND email=?")) {
                        statement.setLong(1, conta.id()); statement.setString(2, conta.email());
                        if (statement.executeUpdate() != 1) falhasLimpeza.add(conta.id());
                    } catch (java.sql.SQLException ex) { falhasLimpeza.add(conta.id()); }
                }
                assertTrue(falhasLimpeza.isEmpty(), "Falha na remoção das contas fictícias com IDs: " + falhasLimpeza);
            }
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException(name + " deve estar configurada em memória");
        return value;
    }
}
