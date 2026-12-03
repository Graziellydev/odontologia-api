package br.com.unicatolica.odontologia_api.e2e;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@Tag("e2e")
class SeleniumAgendamentoSolicitacaoE2ETest {
    @Test @DisplayName("TC-E2E-05 - aprovação e agendamento de solicitação") void secretariaAprovaSolicitacaoEAgendaPaciente() throws Exception {
        String token = UUID.randomUUID().toString().replace("-", "");
        String nome = "E2E paciente " + token, email = "e2e-" + token + "@test.invalid";
        String senha = "E2e-Sintetico-2026!";
        String cpf = String.format("%011d", java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
        try (Connection db = DriverManager.getConnection(required("E2E_DB_URL"), required("E2E_DB_USERNAME"), required("E2E_DB_PASSWORD"))) {
            Long secretaria = null, aluno = null, paciente = null, procedimento = null, disciplina = null;
            Long turma = null, cadeira = null, fila = null, solicitacao = null;
            try {
                secretaria = insert(db, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'SECRETARIA',?) RETURNING id", "E2E secretaria " + token, email, new BCryptPasswordEncoder().encode(senha), "E2E-S-" + token);
                aluno = insert(db, "INSERT INTO usuarios (nome,email,senha_hash,perfil,matricula_ou_registro) VALUES (?,?,?,'ALUNO',?) RETURNING id", "E2E aluno " + token, "e2e-aluno-" + token + "@test.invalid", new BCryptPasswordEncoder().encode(senha), "E2E-A-" + token);
                paciente = insert(db, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','85999990000','Teste','Teste') RETURNING id", nome, cpf);
                procedimento = insert(db, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'Teste',TRUE,FALSE) RETURNING id", "E2E proc " + token);
                disciplina = insert(db, "INSERT INTO disciplinas (nome,periodo_curso) VALUES (?,6) RETURNING id", "E2E disciplina " + token);
                insert(db, "INSERT INTO disciplina_procedimentos (disciplina_id,procedimento_id,restricao_dente) VALUES (?,?,'QUALQUER') RETURNING id", disciplina, procedimento);
                turma = insert(db, "INSERT INTO turmas (disciplina_id,semestre_letivo,codigo_turma) VALUES (?,'2026.2',?) RETURNING id", disciplina, "E2E-" + token);
                insert(db, "INSERT INTO matriculas_turma (turma_id,aluno_id) VALUES (?,?) RETURNING id", turma, aluno);
                cadeira = insert(db, "INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", "E" + token.substring(0, 9));
                fila = insert(db, "INSERT INTO fila_espera (paciente_id,procedimento_id,dente,nivel_urgencia,status_fila) VALUES (?,?,'36','MEDIA','AGUARDANDO') RETURNING id", paciente, procedimento);
                solicitacao = insert(db, "INSERT INTO solicitacoes_pacientes (aluno_id,turma_id,procedimento_id,dente) VALUES (?,?,?,'36') RETURNING id", aluno, turma, procedimento);
                LocalDate data = LocalDate.now().plusDays(5);
                insert(db, "INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?,'MANHA') RETURNING id", cadeira, data);
                EdgeDriver driver = E2ESupport.newDriver();
                try {
                    var wait = E2ESupport.waitFor(driver);
                    driver.get(E2ESupport.baseUrl());
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[@role='tab' and normalize-space(.)='Secretaria']"))).click();
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']"))).sendKeys(email);
                    driver.findElement(By.cssSelector("input[autocomplete='current-password']")).sendKeys(senha);
                    driver.findElement(By.cssSelector("button[type='submit']")).click();
                    E2ESupport.safeClick(driver, By.xpath("//nav//button[normalize-space(.)='Solicitações']"));
                    var row = wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//tr[td/strong[normalize-space(.)='REQ-" + solicitacao + "']]")));
                    var analisar = row.findElement(By.tagName("button"));
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center',inline:'center'})", analisar);
                    wait.until(ExpectedConditions.elementToBeClickable(analisar)).click();
                    wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("input[name='demanda-compativel'][value='" + fila + "']"))).click();
                    driver.findElement(By.xpath("//button[normalize-space(.)='Aprovar e Vincular']")).click();
                    wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//*[@role='dialog']//button[normalize-space(.)='Confirmar aprovação']"))).click();
                    wait.until(driverRef -> driverRef.findElements(By.cssSelector(".toast-confirmacao[role='status']")).stream()
                            .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Solicitação aprovada e paciente vinculado com sucesso.")));
                    try (var q = db.prepareStatement("SELECT status_solicitacao,paciente_alocado_id,fila_espera_id FROM solicitacoes_pacientes WHERE id=?")) {
                        q.setLong(1, solicitacao); try (var rs = q.executeQuery()) { assertTrue(rs.next()); assertEquals("APROVADO_E_ALOCADO", rs.getString(1)); assertEquals(paciente.longValue(), rs.getLong(2)); assertEquals(fila.longValue(), rs.getLong(3)); }
                    }
                    E2ESupport.clickButton(driver, "Agenda");
                    wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("h1.agenda-titulo")));
                    var form = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("novo-agendamento-form")));
                    var filaSelect = form.findElement(By.xpath(".//label[contains(.,'Paciente da fila')]/select"));
                    final String filaValue = fila.toString();
                    wait.until(d -> new Select(filaSelect).getOptions().stream().anyMatch(o -> filaValue.equals(o.getAttribute("value"))));
                    new Select(filaSelect).selectByValue(filaValue);
                    var dateInput = form.findElement(By.cssSelector("input[type=date]"));
                    ((JavascriptExecutor) driver).executeScript("const s=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;s.call(arguments[0],arguments[1]);arguments[0].dispatchEvent(new Event('input',{bubbles:true}));arguments[0].dispatchEvent(new Event('change',{bubbles:true}));", dateInput, data.toString());
                    new Select(form.findElement(By.xpath(".//label[contains(.,'Turno')]/select"))).selectByValue("MANHA");
                    var cadeiraSelect = form.findElement(By.xpath(".//label[contains(.,'Cadeira')]/select"));
                    final String cadeiraValue = cadeira.toString();
                    wait.until(d -> new Select(cadeiraSelect).getOptions().stream().anyMatch(o -> cadeiraValue.equals(o.getAttribute("value"))));
                    new Select(cadeiraSelect).selectByValue(cadeiraValue);
                    var alunoSelect = form.findElement(By.xpath(".//label[contains(.,'Aluno responsável')]/select"));
                    final String alunoValue = aluno + ":" + turma;
                    wait.until(d -> new Select(alunoSelect).getOptions().stream().anyMatch(o -> alunoValue.equals(o.getAttribute("value"))));
                    new Select(alunoSelect).selectByValue(alunoValue);
                    E2ESupport.safeClick(driver, form.findElement(By.cssSelector("button[type=submit]")));
                    wait.until(driverRef -> driverRef.findElements(By.cssSelector(".toast-confirmacao[role='status']")).stream()
                            .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Consulta adicionada à agenda com sucesso.")));
                    try (var q = db.prepareStatement("SELECT count(*) FROM consultas WHERE paciente_id=? AND fila_espera_id=? AND status_consulta='AGENDADO'")) {
                        q.setLong(1, paciente); q.setLong(2, fila); try (var rs = q.executeQuery()) { assertTrue(rs.next()); assertEquals(1, rs.getInt(1)); }
                    }
                } finally { driver.quit(); }
            } finally {
                var errors = new ArrayList<String>();
                if (paciente != null) {
                    clean(db, errors, "DELETE FROM notificacoes_whatsapp WHERE paciente_id=?", paciente);
                    clean(db, errors, "DELETE FROM consulta_historico WHERE consulta_id IN (SELECT id FROM consultas WHERE paciente_id=?)", paciente);
                    clean(db, errors, "DELETE FROM avaliacoes_satisfacao WHERE consulta_id IN (SELECT id FROM consultas WHERE paciente_id=?)", paciente);
                    clean(db, errors, "DELETE FROM transferencias_paciente WHERE consulta_origem_id IN (SELECT id FROM consultas WHERE paciente_id=?) OR consulta_destino_id IN (SELECT id FROM consultas WHERE paciente_id=?)", paciente, paciente);
                    clean(db, errors, "DELETE FROM prontuario_adendos WHERE prontuario_id IN (SELECT id FROM prontuarios WHERE paciente_id=?)", paciente);
                    clean(db, errors, "DELETE FROM prontuarios WHERE paciente_id=?", paciente);
                    clean(db, errors, "DELETE FROM consultas WHERE paciente_id=?", paciente);
                }
                if (solicitacao != null) clean(db, errors, "DELETE FROM solicitacoes_pacientes WHERE id=?", solicitacao);
                if (fila != null) clean(db, errors, "DELETE FROM fila_espera WHERE id=?", fila);
                if (paciente != null) clean(db, errors, "DELETE FROM pacientes WHERE id=?", paciente);
                if (cadeira != null) { clean(db, errors, "DELETE FROM vagas WHERE cadeira_id=?", cadeira); clean(db, errors, "DELETE FROM cadeiras WHERE id=?", cadeira); }
                if (turma != null) { clean(db, errors, "DELETE FROM matriculas_turma WHERE turma_id=?", turma); clean(db, errors, "DELETE FROM turmas WHERE id=?", turma); }
                if (disciplina != null) { clean(db, errors, "DELETE FROM disciplina_procedimentos WHERE disciplina_id=?", disciplina); clean(db, errors, "DELETE FROM disciplinas WHERE id=?", disciplina); }
                if (procedimento != null) clean(db, errors, "DELETE FROM procedimentos WHERE id=?", procedimento);
                if (aluno != null) clean(db, errors, "DELETE FROM usuarios WHERE id=?", aluno);
                if (secretaria != null) clean(db, errors, "DELETE FROM usuarios WHERE id=?", secretaria);
                assertTrue(errors.isEmpty(), "Falha na limpeza das fixtures: " + errors);
            }
        }
    }
    private static long insert(Connection db, String sql, Object... values) throws Exception {
        try (var s = db.prepareStatement(sql)) { for (int i=0; i<values.length; i++) s.setObject(i+1, values[i]); try (var rs=s.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); } }
    }
    private static void clean(Connection db, ArrayList<String> errors, String sql, Object... values) {
        try (var s=db.prepareStatement(sql)) { for (int i=0; i<values.length; i++) s.setObject(i+1,values[i]); s.executeUpdate(); }
        catch (Exception e) { errors.add(sql + " [SQLState=" + (e instanceof java.sql.SQLException sqlException ? sqlException.getSQLState() : "unknown") + "]"); }
    }
    private static String required(String key) { String value=System.getenv(key); if (value==null || value.isBlank()) throw new IllegalStateException(key + " ausente"); return value; }
}
