package br.com.unicatolica.odontologia_api.e2e;

import java.sql.DriverManager;
import java.time.Duration;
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

@Tag("e2e")
class SeleniumCadastroPacienteE2ETest {
    @Test void cadastraPacienteEMostraToast() throws Exception {
        String run = UUID.randomUUID().toString().replace("-", "");
        String email = "e2e-" + run + "@test.invalid";
        String nome = "E2E " + run;
        String cpf = String.format("%011d", java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        String senha = "E2e-Sintetico-2026!";
        try (var connection = DriverManager.getConnection(required("DB_URL"), required("DB_USERNAME"), required("DB_PASSWORD"))) {
            Long userId = null;
            boolean[] cadastrado = {false};
            try {
                try (var insert = connection.prepareStatement("INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'SECRETARIA',?) RETURNING id")) {
                    insert.setString(1, nome); insert.setString(2, email);
                    insert.setString(3, new BCryptPasswordEncoder().encode(senha)); insert.setString(4, "E2E-" + run);
                    try (var result = insert.executeQuery()) { assertTrue(result.next()); userId = result.getLong(1); }
                }
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox", "--window-size=1280,900");
                EdgeDriver driver = new EdgeDriver(options);
                try {
                    driver.get("http://localhost:5173/");
                    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(25));
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='Secretaria']"))).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(email);
                    driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys(senha);
                    driver.findElement(By.cssSelector("button[type='submit']")).click();
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[normalize-space(.)='Pacientes']"))).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("nomeCompleto"))).sendKeys(nome);
                    driver.findElement(By.name("cpf")).sendKeys(cpf);
                    var date = driver.findElement(By.name("dataNascimento"));
                    date.sendKeys("01011990");
                    driver.findElement(By.name("telefone")).sendKeys("88999999999");
                    driver.findElement(By.name("cep")).sendKeys("62500000");
                    driver.findElement(By.name("logradouro")).sendKeys("Rua E2E");
                    driver.findElement(By.name("numeroEndereco")).sendKeys("1");
                    driver.findElement(By.name("bairro")).sendKeys("Teste");
                    driver.findElement(By.name("cidade")).sendKeys("Teste");
                    driver.findElement(By.name("disponibilidadeHorario")).sendKeys("Manhã");
                    driver.findElement(By.cssSelector(".cadastro-formulario button[type='submit']")).click();
                    var toast = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".toast-confirmacao")));
                    assertTrue(toast.getText().contains(nome));
                    cadastrado[0] = true;
                    var rect = toast.getRect();
                    Number width = (Number) driver.executeScript("return window.innerWidth");
                    Number height = (Number) driver.executeScript("return window.innerHeight");
                    assertTrue(rect.getX() > width.intValue() / 2 && rect.getY() > height.intValue() / 2);
                } finally { driver.quit(); }
            } finally {
                java.sql.SQLException falhaLimpeza = null;
                int removidosPaciente = 0;
                try (var del = connection.prepareStatement("DELETE FROM pacientes WHERE cpf=? AND nome_completo=?")) {
                    del.setString(1, cpf); del.setString(2, nome); removidosPaciente = del.executeUpdate();
                } catch (java.sql.SQLException ex) { falhaLimpeza = ex; }
                if (userId != null) try (var del = connection.prepareStatement("DELETE FROM usuarios WHERE id=? AND email=?")) {
                    del.setLong(1, userId); del.setString(2, email); assertEquals(1, del.executeUpdate());
                } catch (java.sql.SQLException ex) { if (falhaLimpeza == null) falhaLimpeza = ex; else falhaLimpeza.addSuppressed(ex); }
                if (falhaLimpeza != null) throw falhaLimpeza;
                if (cadastrado[0]) assertEquals(1, removidosPaciente, "Paciente fictício não foi removido");
            }
        }
    }
    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException(name + " deve estar configurada em memória");
        return value;
    }
}
