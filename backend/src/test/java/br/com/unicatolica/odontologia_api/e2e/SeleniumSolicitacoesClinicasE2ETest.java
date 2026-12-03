package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

@Tag("e2e")
class SeleniumSolicitacoesClinicasE2ETest {
    @Test
    @DisplayName("TC-E2E-17 - aluno cria solicitação clínica pela interface")
    void alunoCriaSolicitacaoClinicaPelaInterface() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var f = SolicitationFixture.create(fixtures, false);
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                login(driver, f.aluno());
                E2ESupport.clickButton(driver, "Solicitar paciente");
                var form = selecionarNovaSolicitacao(driver, f);
                E2ESupport.safeClick(driver, form.findElement(By.cssSelector("button[type='submit']")));
                var success = E2ESupport.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert.success[role='status']")));
                assertTrue(success.getText().contains("Solicitação registrada!"));
                assertTrue(driver.getPageSource().contains("Pendente de aprovação"));
                assertEquals("PENDENTE_APROVACAO", f.status());
                long requestId = f.requestId();
                var wait=E2ESupport.waitFor(driver);
                driver.findElement(By.cssSelector("button.profile-logout")).click();
                E2ESupport.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']")));
                login(driver,f.secretaria());
                E2ESupport.clickButton(driver,"Solicitações");
                var pendingRow = wait.until(ExpectedConditions.visibilityOfElementLocated(requestRow(requestId)));
                assertTrue(pendingRow.getText().contains("Pendente"), "A solicitação recém-criada deve permanecer pendente para a Secretaria.");
            } finally { driver.quit(); }
        }
    }

    @Test
    @DisplayName("TC-E2E-18 - aluno consulta aprovação após recarga")
    void alunoConsultaAprovacaoAposRecarga() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var f = SolicitationFixture.create(fixtures, true);
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                login(driver, f.aluno());
                E2ESupport.clickButton(driver, "Solicitar paciente");
                var form = selecionarNovaSolicitacao(driver, f);
                E2ESupport.safeClick(driver, form.findElement(By.cssSelector("button[type='submit']")));
                var wait = E2ESupport.waitFor(driver);
                var success = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert.success[role='status']")));
                assertTrue(success.getText().contains("Solicita\u00e7\u00e3o registrada!"));
                long requestId = f.requestId();
                driver.findElement(By.cssSelector("button.profile-logout")).click();
                login(driver, f.secretaria());
                E2ESupport.clickButton(driver, "Solicita\u00e7\u00f5es");
                var request = wait.until(ExpectedConditions.presenceOfElementLocated(requestRow(requestId)));
                E2ESupport.safeClick(driver, request.findElement(By.tagName("button")));
                wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("input[name='demanda-compativel'][value='" + f.queueId() + "']"))).click();
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[normalize-space(.)='Aprovar e Vincular']"))).click();
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//*[@role='dialog']//button[normalize-space(.)='Confirmar aprova\u00e7\u00e3o']"))).click();
                wait.until(driverRef -> driverRef.findElements(By.cssSelector(".toast-confirmacao[role='status']")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Solicita\u00e7\u00e3o aprovada e paciente vinculado com sucesso.")));
                assertEquals("APROVADO_E_ALOCADO", f.status());
                driver.findElement(By.cssSelector("button.profile-logout")).click();
                login(driver, f.aluno());
                E2ESupport.clickButton(driver, "Minhas requisi\u00e7\u00f5es");
                var approvedRow = wait.until(ExpectedConditions.visibilityOfElementLocated(requestRow(requestId)));
                assertTrue(approvedRow.getText().contains("Aprovada") && approvedRow.getText().contains("vinculado"),
                        "A tabela deve mostrar que a solicita\u00e7\u00e3o foi aprovada e vinculada.");
                driver.navigate().refresh();
                E2ESupport.clickButton(driver, "Minhas requisi\u00e7\u00f5es");
                approvedRow = wait.until(ExpectedConditions.visibilityOfElementLocated(requestRow(requestId)));
                assertTrue(approvedRow.getText().contains("Aprovada") && approvedRow.getText().contains("vinculado"),
                        "O status aprovado e vinculado deve persistir ap\u00f3s recarregar a p\u00e1gina.");
                assertNotNull(f.allocatedPatientId());
            } finally { driver.quit(); }
        }
    }

    @Test
    @DisplayName("TC-E2E-19 - recusa exige justificativa e persiste resposta")
    void recusaExigeJustificativaEPersisteResposta() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var f = SolicitationFixture.create(fixtures, false);
            long requestId = f.createRequestDirectly();
            EdgeDriver driver = E2ESupport.newDriver();
            try {
                login(driver, f.secretaria());
                E2ESupport.clickButton(driver, "Solicitações");
                var wait = E2ESupport.waitFor(driver);
                var row = wait.until(ExpectedConditions.presenceOfElementLocated(requestRow(requestId)));
                E2ESupport.safeClick(driver, row.findElement(By.tagName("button")));
                wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//button[normalize-space(.)='Recusar solicitação']"))).click();
                var dialog = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("[role='dialog']")));
                var textarea = dialog.findElement(By.tagName("textarea"));
                assertTrue(Boolean.parseBoolean(textarea.getAttribute("required")));
                textarea.sendKeys("Solicitação de teste sem justificativa primeiro");
                textarea.clear();
                assertFalse(Boolean.parseBoolean((String)((JavascriptExecutor)driver).executeScript("return arguments[0].checkValidity().toString()",textarea)),
                        "O formulário nativo deve bloquear a recusa sem justificativa");
                assertEquals("PENDENTE_APROVACAO", f.status());
                textarea.sendKeys("Não há compatibilidade clínica para este caso E2E.");
                E2ESupport.safeClick(driver, dialog.findElement(By.xpath(".//button[normalize-space(.)='Confirmar recusa']")));
                wait.until(driverRef -> driverRef.findElements(By.cssSelector(".toast-confirmacao[role='status']")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Solicitação recusada com sucesso.")));
                assertEquals("RECUSADO", f.status());
                assertTrue(f.response().contains("compatibilidade clínica"));
            } finally { driver.quit(); }
        }
    }

    private static void login(EdgeDriver driver, E2EUserFixture user) {
        driver.get(E2ESupport.baseUrl());
        E2ESupport.login(driver, user.profileTab(), user.username(), user.password());
    }

    private static By requestRow(long requestId) {
        return By.xpath("//tr[.//strong[normalize-space(.)='REQ-" + requestId + "'] or td[1][normalize-space(.)='REQ-"
                + String.format("%03d", requestId) + "']]");
    }

    private static WebElement selecionarNovaSolicitacao(EdgeDriver driver, SolicitationFixture f) {
        var wait = E2ESupport.waitFor(driver);
        var form = wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//form[.//button[normalize-space(.)='Solicitar paciente']]")));
        var turma = new Select(form.findElement(By.xpath(".//label[contains(.,'Disciplina / turma')]/select")));
        wait.until(d -> turma.getOptions().stream().anyMatch(o -> o.getText().contains(f.classCode())));
        turma.selectByValue(Long.toString(f.turmaId()));
        var specialty = new Select(wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//label[contains(.,'Especialidade')]/select"))));
        wait.until(d -> specialty.getOptions().stream().anyMatch(o -> o.getText().equals("E2E")));
        specialty.selectByVisibleText("E2E");
        var procedure = new Select(wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//label[contains(.,'Procedimento')]/select"))));
        wait.until(d -> procedure.getOptions().stream().anyMatch(o -> o.getText().equals(f.procedureName())));
        procedure.selectByValue(Long.toString(f.procedimentoId()));
        form.findElement(By.xpath(".//label[contains(.,'Dente (FDI)')]/input")).sendKeys("36");
        return form;
    }

    private record SolicitationFixture(E2ESupport.FixtureScope scope, E2EUserFixture aluno,
            E2EUserFixture secretaria, long disciplinaId, long procedimentoId, long turmaId,
            long pacienteId, long queueId, String procedureName, String classCode) {
        static SolicitationFixture create(E2ESupport.FixtureScope scope, boolean withQueue) throws Exception {
            Connection db = scope.connection();
            var aluno = E2EUserFixture.create(scope, "ALUNO");
            var secretaria = E2EUserFixture.create(scope, "SECRETARIA");
            String run = E2ESupport.uniqueRunId();
            String procedureName = "E2E solicitacao " + run;
            long discipline = insert(scope, "INSERT INTO disciplinas (nome,periodo_curso) VALUES (?,6) RETURNING id", "E2E disciplina " + run);
            scope.cleanup("DELETE FROM disciplinas WHERE id=?", discipline);
            long procedure = insert(scope, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'E2E',TRUE,FALSE) RETURNING id", procedureName);
            scope.cleanup("DELETE FROM procedimentos WHERE id=?", procedure);
            long mapping = insert(scope, "INSERT INTO disciplina_procedimentos (disciplina_id,procedimento_id,restricao_dente) VALUES (?,?,'QUALQUER') RETURNING id", discipline, procedure);
            scope.cleanup("DELETE FROM disciplina_procedimentos WHERE id=?", mapping);
            long turma = insert(scope, "INSERT INTO turmas (disciplina_id,semestre_letivo,codigo_turma) VALUES (?,'2026.2',?) RETURNING id", discipline, "E2E-" + run);
            scope.cleanup("DELETE FROM turmas WHERE id=?", turma);
            insert(scope, "INSERT INTO matriculas_turma (turma_id,aluno_id) VALUES (?,?) RETURNING id", turma, aluno.id());
            scope.cleanup("DELETE FROM matriculas_turma WHERE turma_id=? AND aluno_id=?", turma, aluno.id());
            long patient = insert(scope, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','88990000000','E2E','Quixadá') RETURNING id", "E2E paciente " + run, E2ESupport.uniqueValidCpf());
            scope.cleanup("DELETE FROM pacientes WHERE id=?", patient);
            long queue = 0;
            if (withQueue) {
                queue = insert(scope, "INSERT INTO fila_espera (paciente_id,procedimento_id,dente,nivel_urgencia,status_fila) VALUES (?,?, '36','MEDIA','AGUARDANDO') RETURNING id", patient, procedure);
                scope.cleanup("DELETE FROM fila_espera WHERE id=?", queue);
            }
            scope.cleanup("DELETE FROM solicitacoes_pacientes WHERE aluno_id=? AND turma_id=?", aluno.id(), turma);
            return new SolicitationFixture(scope, aluno, secretaria, discipline, procedure, turma, patient, queue, procedureName, "E2E-" + run);
        }

        long requestId() throws Exception {
            try (var q=scope.connection().prepareStatement("SELECT id FROM solicitacoes_pacientes WHERE aluno_id=? AND turma_id=? ORDER BY id DESC LIMIT 1")) { q.setLong(1,aluno.id()); q.setLong(2,turmaId); try(var r=q.executeQuery()){if(!r.next()) throw new AssertionError("Solicitação não encontrada"); return r.getLong(1);} }
        }
        long createRequestDirectly() throws Exception {
            long id=insert(scope,"INSERT INTO solicitacoes_pacientes (aluno_id,turma_id,procedimento_id,dente) VALUES (?,?,?,'36') RETURNING id",aluno.id(),turmaId,procedimentoId);
            scope.cleanup("DELETE FROM solicitacoes_pacientes WHERE id=?",id);
            return id;
        }
        String status() throws Exception { try(var q=scope.connection().prepareStatement("SELECT status_solicitacao FROM solicitacoes_pacientes WHERE aluno_id=? AND turma_id=? ORDER BY id DESC LIMIT 1")){q.setLong(1,aluno.id());q.setLong(2,turmaId);try(var r=q.executeQuery()){return r.next()?r.getString(1):"AUSENTE";}} }
        String response() throws Exception { try(var q=scope.connection().prepareStatement("SELECT resposta_secretaria FROM solicitacoes_pacientes WHERE aluno_id=? AND turma_id=? ORDER BY id DESC LIMIT 1")){q.setLong(1,aluno.id());q.setLong(2,turmaId);try(var r=q.executeQuery()){return r.next()?r.getString(1):"";}} }
        Long allocatedPatientId() throws Exception { try(var q=scope.connection().prepareStatement("SELECT paciente_alocado_id FROM solicitacoes_pacientes WHERE aluno_id=? AND turma_id=? ORDER BY id DESC LIMIT 1")){q.setLong(1,aluno.id());q.setLong(2,turmaId);try(var r=q.executeQuery()){return r.next()?r.getLong(1):null;}} }
        private static long insert(E2ESupport.FixtureScope scope,String sql,Object...values)throws Exception {try(PreparedStatement s=scope.connection().prepareStatement(sql)){for(int i=0;i<values.length;i++)s.setObject(i+1,values[i]);try(var r=s.executeQuery()){if(!r.next())throw new IllegalStateException("Fixture sem ID");return r.getLong(1);}}}
    }
}
