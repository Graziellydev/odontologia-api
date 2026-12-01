package br.com.unicatolica.odontologia_api.e2e;

import java.sql.Connection;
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

@Tag("e2e")
class SeleniumPrivacidadeComunicacaoE2ETest {
    record Conta(long id, String email, String aba) { }
    @Test void perfisNaoLeemProntuarioEComunicacaoMostraLink() throws Exception {
        String run = UUID.randomUUID().toString().replace("-", "");
        String nome = "E2E " + run, senha = "E2e-Sintetico-2026!";
        String cpf = String.format("%011d", java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        try (Connection connection = DriverManager.getConnection(required("DB_URL"), required("DB_USERNAME"), required("DB_PASSWORD"))) {
            List<Conta> contas = new ArrayList<>(); Long paciente = null, notificacao = null;
            try {
                String hash = new BCryptPasswordEncoder().encode(senha);
                for (String[] p : new String[][] {{"SECRETARIA", "Secretaria"}, {"COORDENADOR", "Coordenador"}, {"ALUNO", "Aluno"}}) {
                    String email = "e2e-" + run + "-" + p[0].toLowerCase() + "@test.invalid";
                    long id = insert(connection, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,?,?) RETURNING id", nome, email, hash, p[0], "E2E-" + run + "-" + p[0]);
                    contas.add(new Conta(id, email, p[1]));
                }
                paciente = insert(connection, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','88999999999','Teste','Teste') RETURNING id", nome, cpf);
                notificacao = insert(connection, "INSERT INTO notificacoes_whatsapp (paciente_id,tipo_mensagem,conteudo_mensagem,status_envio) VALUES (?,'LEMBRETE_24H',?,'PENDENTE') RETURNING id", paciente, "E2E lembrete " + run);
                EdgeOptions options = new EdgeOptions(); options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox", "--window-size=1280,900");
                EdgeDriver driver = new EdgeDriver(options);
                try {
                    WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(25));
                    for (Conta conta : contas) {
                        driver.get("http://localhost:5173/"); driver.manage().deleteAllCookies();
                        driver.executeScript("window.localStorage.clear()"); driver.navigate().refresh();
                        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='" + conta.aba() + "']"))).click();
                        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(conta.email());
                        driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys(senha);
                        driver.findElement(By.cssSelector("button[type='submit']")).click();
                        wait.until(d -> ((org.openqa.selenium.JavascriptExecutor) d).executeScript("return localStorage.getItem('usuarioLogado')") != null);
                        if (!conta.aba().equals("Aluno")) {
                            Object status = driver.executeAsyncScript("const done=arguments[arguments.length-1]; fetch('/api/prontuarios/paciente/' + arguments[0],{credentials:'same-origin'}).then(r=>done(r.status)).catch(()=>done(0));", paciente);
                            assertEquals(403L, status);
                        }
                        if (conta.aba().equals("Secretaria")) {
                            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[contains(.,'Comunicação')]"))).click();
                            wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//tr[contains(.,'" + nome + "')]"))).click();
                            assertTrue(driver.findElement(By.cssSelector(".cw-selected")).getText().contains("Lembrete 24h"));
                            String link = driver.findElement(By.cssSelector("a.cw-whatsapp")).getAttribute("href");
                            assertTrue(link.startsWith("https://wa.me/"));
                        }
                        if (conta.aba().equals("Aluno"))
                            assertTrue(wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".painel-vazio"))).getText().contains("Nenhuma meta"));
                    }
                } finally { driver.quit(); }
            } finally {
                List<String> errors = new ArrayList<>();
                if (notificacao != null && paciente != null) cleanup(connection, errors, "DELETE FROM notificacoes_whatsapp WHERE id=? AND paciente_id=?", notificacao, paciente);
                if (paciente != null) cleanup(connection, errors, "DELETE FROM pacientes WHERE id=? AND cpf=?", paciente, cpf);
                for (Conta conta : contas) cleanup(connection, errors, "DELETE FROM usuarios WHERE id=? AND email=?", conta.id(), conta.email());
                assertTrue(errors.isEmpty(), "Falha na limpeza das fixtures: " + errors);
            }
        }
    }
    private static long insert(Connection c, String sql, Object... values) throws Exception {
        try (var s = c.prepareStatement(sql)) { for (int i=0; i<values.length; i++) s.setObject(i+1, values[i]); try (var rs=s.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); } }
    }
    private static void cleanup(Connection c, List<String> errors, String sql, Object a, Object b) {
        try (var s=c.prepareStatement(sql)) { s.setObject(1,a); s.setObject(2,b); if(s.executeUpdate()!=1) errors.add(sql); }
        catch(java.sql.SQLException ex) { errors.add(sql+": "+ex.getSQLState()); }
    }
    private static String required(String name) {
        String value=System.getenv(name); if(value==null || value.isBlank()) throw new IllegalStateException(name+" deve estar configurada em memória"); return value;
    }
}
