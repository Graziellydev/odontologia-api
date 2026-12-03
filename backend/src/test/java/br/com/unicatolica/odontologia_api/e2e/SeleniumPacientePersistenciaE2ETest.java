package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

@Tag("e2e")
class SeleniumPacientePersistenciaE2ETest {
    @Test
    @DisplayName("TC-E2E-13 - cadastro persiste após recarga")
    void cadastraEConfirmaPersistenciaDoPaciente() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            String run = E2ESupport.uniqueRunId();
            String nome = "E2E persistencia " + run;
            String cpf = E2ESupport.uniqueValidCpf();
            fixtures.cleanup("DELETE FROM pacientes WHERE cpf=? AND nome_completo=?", cpf, nome);

            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                E2ESupport.clickButton(driver, "Pacientes");
                preencherCadastro(driver, nome, cpf, "88990000000", "Rua E2E " + run);
                driver.findElement(By.cssSelector(".cadastro-formulario button[type='submit']")).click();

                var toast = E2ESupport.waitFor(driver)
                        .until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".toast-confirmacao")));
                assertTrue(toast.getText().contains(nome));
                var rect = toast.getRect();
                Number width = (Number) driver.executeScript("return window.innerWidth");
                Number height = (Number) driver.executeScript("return window.innerHeight");
                assertTrue(rect.getX() > width.intValue() / 2 && rect.getY() > height.intValue() / 2,
                        "Toast de confirmação deve ficar no canto inferior direito");

                driver.navigate().refresh();
                E2ESupport.waitFor(driver).until(ExpectedConditions.elementToBeClickable(
                        By.xpath("//button[normalize-space(.)='Pacientes']"))).click();
                try (PreparedStatement query = fixtures.connection().prepareStatement(
                        "SELECT nome_completo, telefone, logradouro FROM pacientes WHERE cpf=?")) {
                    query.setString(1, cpf);
                    try (ResultSet result = query.executeQuery()) {
                        assertTrue(result.next(), "Paciente cadastrado deve existir após recarga");
                        assertEquals(nome, result.getString("nome_completo"));
                        assertEquals("88990000000", result.getString("telefone"));
                        assertEquals("Rua E2E " + run, result.getString("logradouro"));
                        assertTrue(!result.next(), "CPF exclusivo deve localizar somente um paciente");
                    }
                }
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    @DisplayName("TC-E2E-14 - CPF duplicado preserva campos preenchidos")
    void rejeitaCpfDuplicadoSemLimparFormulario() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            String run = E2ESupport.uniqueRunId();
            String nomeBase = "E2E base cpf " + run;
            String cpf = E2ESupport.uniqueValidCpf();
            try (PreparedStatement insert = fixtures.connection().prepareStatement(
                    "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,'1990-01-01','88990000000','Teste','Teste')")) {
                insert.setString(1, nomeBase);
                insert.setString(2, cpf);
                insert.executeUpdate();
            }
            fixtures.cleanup("DELETE FROM pacientes WHERE cpf=? AND nome_completo=?", cpf, nomeBase);

            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                E2ESupport.clickButton(driver, "Pacientes");
                preencherCadastro(driver, "E2E duplicado " + run, cpf, "88991112222", "Rua preservada " + run);
                driver.findElement(By.cssSelector(".cadastro-formulario button[type='submit']")).click();

                var alert = E2ESupport.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='status']")));
                assertTrue(alert.getText().toLowerCase().contains("cpf"));
                assertEquals("E2E duplicado " + run, driver.findElement(By.name("nomeCompleto")).getAttribute("value"));
                assertEquals(cpf, driver.findElement(By.name("cpf")).getAttribute("value"));
                assertEquals("88991112222", driver.findElement(By.name("telefone")).getAttribute("value"));
                try (var query = fixtures.connection().prepareStatement("SELECT COUNT(*) FROM pacientes WHERE cpf=?")) {
                    query.setString(1, cpf);
                    try (var rows = query.executeQuery()) {
                        rows.next();
                        assertEquals(1, rows.getInt(1), "Rejeição não deve inserir outro paciente");
                    }
                }
            } finally {
                driver.quit();
            }
        }
    }

    private static void preencherCadastro(EdgeDriver driver, String nome, String cpf, String telefone, String logradouro) {
        driver.findElement(By.name("nomeCompleto")).sendKeys(nome);
        driver.findElement(By.name("cpf")).sendKeys(cpf);
        driver.findElement(By.name("dataNascimento")).sendKeys("01011990");
        driver.findElement(By.name("telefone")).sendKeys(telefone);
        driver.findElement(By.name("cep")).sendKeys("12345"); // evita dependência externa de consulta de CEP
        driver.findElement(By.name("logradouro")).sendKeys(logradouro);
        driver.findElement(By.name("numeroEndereco")).sendKeys("10");
        driver.findElement(By.name("bairro")).sendKeys("Teste E2E");
        driver.findElement(By.name("cidade")).sendKeys("Quixadá");
        driver.findElement(By.name("disponibilidadeHorario")).sendKeys("Manhã");
    }
}
