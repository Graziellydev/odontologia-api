package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

@Tag("e2e")
class SeleniumAutenticacaoAcessoE2ETest {
    @Test
    @DisplayName("TC-E2E-09 - senha incorreta de conta existente")
    void senhaIncorretaNaoCriaSessao() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                var wait = E2ESupport.waitFor(driver);
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='Secretaria']"))).click();
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(secretaria.username());
                driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys("wrong-" + secretaria.password());
                driver.findElement(By.cssSelector("button[type='submit']")).click();
                var alert = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='alert']")));
                assertTrue(alert.getText().toLowerCase().contains("inválid") || alert.getText().toLowerCase().contains("incorret"));
                assertTrue(driver.findElements(By.cssSelector("[data-testid='secretaria-app']")).isEmpty());
                assertTrue(driver.executeScript("return localStorage.getItem('usuarioLogado')") == null);
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    @DisplayName("TC-E2E-10 - aluno não abre rotas da Secretaria")
    void alunoNaoVeFilaOuAgendaSecretariaPorUrlDireta() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var aluno = E2EUserFixture.create(fixtures, "ALUNO");
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, aluno.profileTab(), aluno.username(), aluno.password());
                driver.get(E2ESupport.baseUrl() + "secretaria/fila");
                var wait = E2ESupport.waitFor(driver);
                wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("header")));
                assertFalse(driver.getPageSource().contains("Agenda oficial"));
                assertFalse(driver.getPageSource().contains("Nova triagem"));
                assertTrue(driver.findElements(By.xpath("//button[contains(.,'Pacientes do turno')]")).size() > 0);
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    @DisplayName("TC-E2E-11 - Secretaria não abre painel do Coordenador")
    void secretariaNaoVeVisaoGerencialPorUrlDireta() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                driver.get(E2ESupport.baseUrl() + "coordenador/metricas");
                var wait = E2ESupport.waitFor(driver);
                wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("header")));
                assertFalse(driver.getPageSource().contains("Painel de métricas"));
                assertFalse(driver.getPageSource().contains("Desempenho acadêmico"));
                assertTrue(driver.findElements(By.xpath("//button[normalize-space(.)='Fila de espera']")).size() > 0);
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    @DisplayName("TC-E2E-12 - logout invalida retorno pelo histórico")
    void logoutExigeNovaAutenticacaoAoVoltar() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                driver.get(E2ESupport.baseUrl() + "secretaria/fila");
                E2ESupport.safeClick(driver, By.cssSelector("button.profile-logout"));
                var login = E2ESupport.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']")));
                assertTrue(login.isDisplayed());
                driver.navigate().back();
                driver.navigate().refresh();
                E2ESupport.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("input[autocomplete='username']")));
                assertTrue(driver.findElements(By.cssSelector("button.profile-logout")).isEmpty());
                assertTrue(((org.openqa.selenium.JavascriptExecutor) driver)
                        .executeScript("return localStorage.getItem('usuarioLogado')") == null);
            } finally {
                driver.quit();
            }
        }
    }
}
