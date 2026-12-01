package br.com.unicatolica.odontologia_api.e2e;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@Tag("e2e")
class SeleniumFaltaE2ETest {
    @Test
    void faltaRetornaPacientePrioritarioEPermiteReagendar() throws Exception {
        String token = UUID.randomUUID().toString().replace("-", "");
        String nome = "E2E " + token, email = "e2e-" + token + "@test.invalid";
        String senha = "E2e-Sintetico-2026!";
        String cpf = String.format("%011d", java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        try (Connection db = DriverManager.getConnection(required("DB_URL"), required("DB_USERNAME"), required("DB_PASSWORD"))) {
            Long secretaria = null, aluno = null, paciente = null, outroPaciente = null, procedimento = null, disciplina = null;
            Long turma = null, cadeira = null, fila = null, vaga1 = null, vaga2 = null;
            try {
                secretaria = insert(db, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'SECRETARIA',?) RETURNING id", nome, email, new BCryptPasswordEncoder().encode(senha), "E2E-S-" + token);
                aluno = insert(db, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'ALUNO',?) RETURNING id", nome, "e2e-aluno-" + token + "@test.invalid", new BCryptPasswordEncoder().encode(senha), "E2E-A-" + token);
                paciente = insert(db, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','85999990000','Teste','Teste') RETURNING id", nome, cpf);
                String outroNome = "E2E anterior " + token;
                String outroCpf = String.format("%011d", (Long.parseLong(cpf) + 1) % 100_000_000_000L);
                outroPaciente = insert(db, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','85999990000','Teste','Teste') RETURNING id", outroNome, outroCpf);
                procedimento = insert(db, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'Teste',FALSE,FALSE) RETURNING id", "E2E proc " + token);
                disciplina = insert(db, "INSERT INTO disciplinas (nome,periodo_curso) VALUES (?,6) RETURNING id", "E2E disciplina " + token);
                turma = insert(db, "INSERT INTO turmas (disciplina_id,semestre_letivo,codigo_turma) VALUES (?,'2026.2',?) RETURNING id", disciplina, "E2E-" + token);
                cadeira = insert(db, "INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", "E" + token.substring(0, 9));
                fila = insert(db, "INSERT INTO fila_espera (paciente_id,procedimento_id,nivel_urgencia,status_fila) VALUES (?,?,'MEDIA','ALOCADO') RETURNING id", paciente, procedimento);
                insert(db, "INSERT INTO fila_espera (paciente_id,procedimento_id,nivel_urgencia,status_fila,data_entrada_fila) VALUES (?,?,'MEDIA','AGUARDANDO',CURRENT_TIMESTAMP - INTERVAL '1 day') RETURNING id", outroPaciente, procedimento);
                vaga1 = insert(db, "INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,CURRENT_DATE,'MANHA') RETURNING id", cadeira);
                vaga2 = insert(db, "INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,CURRENT_DATE + 1,'MANHA') RETURNING id", cadeira);
                long consulta = insert(db, "INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,vaga_id,fila_espera_id,criado_por_id) VALUES (?,?,?,?,?,?,?) RETURNING id", paciente, aluno, turma, procedimento, vaga1, fila, secretaria);
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--headless=new", "--disable-gpu", "--no-sandbox", "--window-size=1280,900");
                EdgeDriver driver = new EdgeDriver(options);
                try {
                    var wait = new WebDriverWait(driver, Duration.ofSeconds(30));
                    driver.get("http://localhost:5173/");
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='Secretaria']"))).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(email);
                    driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys(senha);
                    driver.findElement(By.cssSelector("button[type='submit']")).click();
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//nav//button[normalize-space(.)='Agenda']"))).click();
                    var registro = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.painel-registro")));
                    registro.findElement(By.cssSelector("input[type=number]")).sendKeys(Long.toString(consulta));
                    new Select(registro.findElement(By.tagName("select"))).selectByValue("ALUNO");
                    registro.findElement(By.cssSelector("button[type=submit]")).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//*[contains(@class,'toast') and contains(.,'registrada com sucesso')]")));
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//nav//button[normalize-space(.)='Fila de espera']"))).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//tbody/tr[td/strong[text()='" + nome + "']]")));
                    var linhas = driver.findElements(By.cssSelector("tbody tr"));
                    int primeiro = -1, segundo = -1;
                    for (int i = 0; i < linhas.size(); i++) {
                        String texto = linhas.get(i).getText();
                        if (texto.contains(nome)) primeiro = i;
                        if (texto.contains(outroNome)) segundo = i;
                    }
                    assertTrue(primeiro >= 0 && segundo > primeiro, "Paciente prioritário deve preceder entrada mais antiga da mesma urgência");
                    try (var query = db.prepareStatement("SELECT prioridade_reagendamento, status_fila FROM fila_espera WHERE id=?")) {
                        query.setLong(1, fila);
                        try (var rs = query.executeQuery()) { assertTrue(rs.next()); assertTrue(rs.getBoolean(1)); assertEquals("AGUARDANDO", rs.getString(2)); }
                    }
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//nav//button[normalize-space(.)='Agenda']"))).click();
                    var row = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//section[contains(@class,'historico-ausencias')]//tr[td[contains(.,'" + nome + "')]]")));
                    row.findElement(By.tagName("button")).click();
                    var reagendar = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.painel-reagendamento")));
                    reagendar.findElement(By.cssSelector("input[type=number]")).sendKeys(vaga2.toString());
                    reagendar.findElement(By.cssSelector("button[type=submit]")).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//*[contains(@class,'toast') and contains(.,'concluído com sucesso')]")));
                    try (var query = db.prepareStatement("SELECT count(*) FROM consultas WHERE consulta_origem_id=? AND vaga_id=? AND status_consulta='AGENDADO'")) {
                        query.setLong(1, consulta); query.setLong(2, vaga2);
                        try (var rs = query.executeQuery()) { assertTrue(rs.next()); assertEquals(1, rs.getInt(1)); }
                    }
                } finally { driver.quit(); }
            } finally {
                var errors = new ArrayList<String>();
                if (paciente != null) {
                    clean(db, errors, "DELETE FROM consulta_historico WHERE consulta_id IN (SELECT id FROM consultas WHERE paciente_id=?)", paciente);
                    clean(db, errors, "DELETE FROM consultas WHERE paciente_id=? AND consulta_origem_id IS NOT NULL", paciente);
                    clean(db, errors, "DELETE FROM consultas WHERE paciente_id=? AND consulta_origem_id IS NULL", paciente);
                    clean(db, errors, "DELETE FROM fila_espera WHERE paciente_id=?", paciente);
                    clean(db, errors, "DELETE FROM pacientes WHERE id=?", paciente);
                }
                if (outroPaciente != null) {
                    clean(db, errors, "DELETE FROM fila_espera WHERE paciente_id=?", outroPaciente);
                    clean(db, errors, "DELETE FROM pacientes WHERE id=?", outroPaciente);
                }
                if (vaga1 != null) clean(db, errors, "DELETE FROM vagas WHERE id=?", vaga1);
                if (vaga2 != null) clean(db, errors, "DELETE FROM vagas WHERE id=?", vaga2);
                if (cadeira != null) clean(db, errors, "DELETE FROM cadeiras WHERE id=?", cadeira);
                if (turma != null) clean(db, errors, "DELETE FROM turmas WHERE id=?", turma);
                if (disciplina != null) clean(db, errors, "DELETE FROM disciplinas WHERE id=?", disciplina);
                if (procedimento != null) clean(db, errors, "DELETE FROM procedimentos WHERE id=?", procedimento);
                if (aluno != null) clean(db, errors, "DELETE FROM usuarios WHERE id=?", aluno);
                if (secretaria != null) clean(db, errors, "DELETE FROM usuarios WHERE id=?", secretaria);
                assertTrue(errors.isEmpty(), "Falha na limpeza de fixtures: " + errors);
            }
        }
    }
    private static long insert(Connection db, String sql, Object... values) throws Exception {
        try (var statement = db.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            try (var result = statement.executeQuery()) { assertTrue(result.next()); return result.getLong(1); }
        }
    }
    private static void clean(Connection db, ArrayList<String> errors, String sql, long id) {
        try (var statement = db.prepareStatement(sql)) { statement.setLong(1, id); statement.executeUpdate(); }
        catch (Exception e) { errors.add(sql + " [id=" + id + "]: " + e.getMessage()); }
    }
    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException(name + " ausente");
        return value;
    }
}
