package br.com.unicatolica.odontologia_api.e2e;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TS-01 parcial: credencial fictícia inexistente e bloqueio, sem gravar dados. */
@Tag("e2e")
class SeleniumLoginE2ETest {
    @Test void loginInvalidoEBloqueioDoIdentificadorFicticio() {
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox");
        EdgeDriver driver = new EdgeDriver(options);
        try {
            driver.get("http://localhost:5173/");
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
            String identifier = "e2e-" + UUID.randomUUID() + "@test.invalid";
            var username = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']")));
            username.sendKeys(identifier);
            driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys("invalida");
            for (int attempt = 0; attempt < 5; attempt++) {
                var button = wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button[type='submit']")));
                button.click();
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='alert']")));
                assertTrue(driver.findElement(By.cssSelector("[role='alert']")).getText().contains("Login ou senha inválidos"));
                wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button[type='submit']")));
            }
            Object result = ((JavascriptExecutor) driver).executeAsyncScript("""
                    const done=arguments[arguments.length-1], email=arguments[0];
                    const token=document.cookie.split('; ').find(v=>v.startsWith('XSRF-TOKEN='))?.split('=')[1];
                    fetch('/api/auth/login',{method:'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','X-XSRF-TOKEN':decodeURIComponent(token || '')},body:JSON.stringify({identificador:email,senha:'invalida'})})
                      .then(r=>done(r.status)).catch(()=>done(0));
                    """, identifier);
            assertEquals(429L, result);
        } finally {
            driver.quit();
        }
    }
}
