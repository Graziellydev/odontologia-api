package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

@Tag("e2e")
class SeleniumAgendaFaltasRetornoE2ETest {
    @Test @DisplayName("TC-E2E-20 - bloqueia e desbloqueia vaga com motivo")
    void bloqueiaEDesbloqueiaVagaComMotivo() throws Exception {
        try (var f = Fixture.create(false, false)) {
            EdgeDriver d = login(f.secretaria);
            try {
                abrirDia(d, f.date);
                var wait=E2ESupport.waitFor(d);
                var card=wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//article[contains(@class,'turno-card') and contains(.,'"+f.chairNumber+"')]")));
                E2ESupport.safeClick(d, card.findElement(By.xpath(".//button[normalize-space(.)='Bloquear']")));
                card=wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//article[contains(@class,'turno-card') and contains(.,'"+f.chairNumber+"')]")));
                card.findElement(By.cssSelector("input[maxlength='200']")).sendKeys("Manutenção E2E " + f.run);
                E2ESupport.safeClick(d, card.findElement(By.xpath(".//button[normalize-space(.)='Salvar bloqueio']")));
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//article[contains(@class,'estado-bloqueada') and contains(.,'"+f.chairNumber+"') and contains(.,'Manutenção E2E')]")));
                card= d.findElement(By.xpath("//article[contains(@class,'turno-card') and contains(.,'"+f.chairNumber+"')]"));
                E2ESupport.safeClick(d, card.findElement(By.xpath(".//button[normalize-space(.)='Desbloquear']")));
                wait.until(driver -> driver.findElements(By.cssSelector(".toast-confirmacao")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Turno desbloqueado.")));
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//article[contains(@class,'estado-livre') and contains(.,'"+f.chairNumber+"')]")));
                assertEquals(0, f.scalar("SELECT count(*) FROM vagas WHERE id=? AND bloqueada", f.vagaId));
            } finally { d.quit(); }
        }
    }

    @Test @DisplayName("TC-E2E-21 - gera semana sem duplicar cadeira, data e turno")
    void geraTurnosDaSemanaSemDuplicidade() throws Exception {
        try (var f = Fixture.create(false, false)) {
            EdgeDriver d=login(f.secretaria);
            try {
                E2ESupport.clickButton(d,"Agenda");
                var wait=E2ESupport.waitFor(d);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-grade-painel")));
                ensureTurnosFormOpen(d, wait);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-geracao")));
                var inputs=d.findElements(By.cssSelector(".turnos-geracao input[type=date]"));
                setDate(d,inputs.get(0),f.week.toString()); setDate(d,inputs.get(1),f.week.plusDays(6).toString());
                E2ESupport.safeClick(d, By.xpath("//form[contains(@class,'turnos-geracao')]//button[@type='submit']"));
                String firstGenerationToast = wait.until(driver -> driver.findElements(By.cssSelector(".toast-confirmacao")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed).map(org.openqa.selenium.WebElement::getText)
                        .filter(text -> text.contains("turnos criados")).findFirst().orElse(null));
                assertNotNull(firstGenerationToast);
                int first=f.scalar("SELECT count(*) FROM vagas WHERE cadeira_id=? AND data BETWEEN ? AND ?",f.chairId,f.week,f.week.plusDays(6));
                assertTrue(first>=2,"Geração deve produzir os turnos semanais da cadeira sintética");
                ensureTurnosFormOpen(d, wait);
                inputs=d.findElements(By.cssSelector(".turnos-geracao input[type=date]"));
                setDate(d,inputs.get(0),f.week.toString()); setDate(d,inputs.get(1),f.week.plusDays(6).toString());
                E2ESupport.safeClick(d, By.xpath("//form[contains(@class,'turnos-geracao')]//button[@type='submit']"));
                wait.until(driver -> driver.findElements(By.cssSelector(".toast-confirmacao")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("turnos criados")
                                && !toast.getText().equals(firstGenerationToast)));
                assertEquals(first,f.scalar("SELECT count(*) FROM vagas WHERE cadeira_id=? AND data BETWEEN ? AND ?",f.chairId,f.week,f.week.plusDays(6)));
                assertEquals(first,f.scalar("SELECT count(DISTINCT (data,turno)) FROM vagas WHERE cadeira_id=? AND data BETWEEN ? AND ?",f.chairId,f.week,f.week.plusDays(6)));
            } finally { d.quit(); }
        }
    }

    @Test @DisplayName("TC-E2E-22 - grade mantém vaga ocupada após recarga")
    void gradeMantemVagaOcupadaAposRecarga() throws Exception {
        try (var f=Fixture.create(true,false)) {
            EdgeDriver d=login(f.secretaria);
            try {
                E2ESupport.clickButton(d,"Agenda");
                var form=E2ESupport.waitFor(d).until(ExpectedConditions.visibilityOfElementLocated(By.id("novo-agendamento-form")));
                var queueSelect=form.findElement(By.xpath(".//label[contains(.,'Paciente da fila')]/select"));
                E2ESupport.waitFor(d).until(x->new Select(queueSelect).getOptions().stream().anyMatch(o->Long.toString(f.queueId).equals(o.getAttribute("value"))));
                new Select(queueSelect).selectByValue(Long.toString(f.queueId));
                setDate(d,form.findElement(By.cssSelector("input[type=date]")),f.date.toString());
                new Select(form.findElement(By.xpath(".//label[contains(.,'Turno')]/select"))).selectByValue("MANHA");
                var chairSelect=form.findElement(By.xpath(".//label[contains(.,'Cadeira')]/select"));
                E2ESupport.waitFor(d).until(x->new Select(chairSelect).getOptions().stream().anyMatch(o->Long.toString(f.chairId).equals(o.getAttribute("value"))));
                new Select(chairSelect).selectByValue(Long.toString(f.chairId));
                var studentSelect=form.findElement(By.xpath(".//label[contains(.,'Aluno responsável')]/select"));
                E2ESupport.waitFor(d).until(x->new Select(studentSelect).getOptions().stream().anyMatch(o->(f.aluno.id()+":"+f.turmaId).equals(o.getAttribute("value"))));
                new Select(studentSelect).selectByValue(f.aluno.id()+":"+f.turmaId);
                E2ESupport.safeClick(d, form.findElement(By.cssSelector("button[type=submit]")));
                E2ESupport.waitFor(d).until(driver -> driver.findElements(By.cssSelector(".toast-confirmacao")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("Consulta adicionada à agenda com sucesso.")));
                assertEquals(1,f.scalar("SELECT count(*) FROM consultas WHERE fila_espera_id=? AND vaga_id=? AND status_consulta='AGENDADO'",f.queueId,f.vagaId));
                d.navigate().refresh();
                abrirDia(d,f.date);
                var wait=E2ESupport.waitFor(d);
                By occupied=By.xpath("//article[contains(@class,'estado-ocupada') and contains(.,'"+f.chairNumber+"')]");
                wait.until(ExpectedConditions.visibilityOfElementLocated(occupied));
                assertFalse(d.findElement(occupied).findElements(By.xpath(".//button[normalize-space(.)='Agendar']")).size()>0);
                d.navigate().refresh();
                abrirDia(d,f.date);
                wait.until(ExpectedConditions.visibilityOfElementLocated(occupied));
                assertEquals(1,f.scalar("SELECT count(*) FROM consultas WHERE vaga_id=? AND status_consulta='AGENDADO'",f.vagaId));
            } finally {d.quit();}
        }
    }

    @Test @DisplayName("TC-E2E-23 - cancelar consulta libera vaga e retorna demanda à fila")
    void cancelaConsultaLiberaVagaERetornaFila() throws Exception {
        try (var f=Fixture.create(true,true)) {
            EdgeDriver d=login(f.secretaria);
            try {
                E2ESupport.clickButton(d,"Agenda");
                var wait=E2ESupport.waitFor(d);
                var row=wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//tr[contains(.,'"+f.patientName+"')]")));
                E2ESupport.safeClick(d, row.findElement(By.cssSelector("button[title='Cancelar consulta']")));
                d.switchTo().alert().accept();
                wait.until(ExpectedConditions.invisibilityOfElementLocated(By.xpath("//tr[contains(.,'"+f.patientName+"') and .//span[contains(.,'Agendado')]]")));
                assertEquals("CANCELADO_SECRETARIA",f.string("SELECT status_consulta FROM consultas WHERE id=?",f.consultaId));
                assertEquals("AGUARDANDO",f.string("SELECT status_fila FROM fila_espera WHERE id=?",f.queueId));
                abrirDia(d,f.date);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//article[contains(@class,'estado-livre') and contains(.,'"+f.chairNumber+"')]")));
            } finally {d.quit();}
        }
    }

    @Test @DisplayName("TC-E2E-24 - falta justificada exige motivo e grava histórico")
    void faltaJustificadaExigeMotivo() throws Exception {
        try (var f=Fixture.create(false,true)) {
            EdgeDriver d=login(f.secretaria);
            try {
                E2ESupport.clickButton(d,"Agenda");
                var wait=E2ESupport.waitFor(d);
                var form=wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.painel-registro")));
                wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button.btn-atualizar:not(:disabled)")));
                form.findElement(By.cssSelector("input[type=number]")).sendKeys(Long.toString(f.consultaId));
                new Select(form.findElement(By.tagName("select"))).selectByValue("PACIENTE");
                var justified = form.findElement(By.cssSelector("input[type=checkbox]"));
                E2ESupport.safeClick(d, justified);
                assertTrue(justified.isSelected(), "A fixture precisa enviar a falta como justificada.");
                E2ESupport.safeClick(d, form.findElement(By.xpath(".//button[normalize-space(.)='Registrar falta']")));
                var error = wait.until(driver -> driver.findElements(By.cssSelector(".agenda-secretaria .mensagem-erro[role='alert']")).stream()
                        .filter(org.openqa.selenium.WebElement::isDisplayed).findFirst().orElse(null));
                assertTrue(error.getText().contains("Informe") && error.getText().contains("justificativa textual"),
                        "The API must reject a justified absence without a textual reason.");
                assertEquals("AGENDADO",f.string("SELECT status_consulta FROM consultas WHERE id=?",f.consultaId));
                form.findElement(By.tagName("textarea")).sendKeys("Consulta clínica E2E, motivo informado.");
                E2ESupport.safeClick(d, form.findElement(By.xpath(".//button[normalize-space(.)='Registrar falta']")));
                wait.until(driver -> driver.findElements(By.cssSelector(".toast-confirmacao[role='status']")).stream()
                        .anyMatch(toast -> toast.isDisplayed() && toast.getText().contains("registrada com sucesso")));
                assertEquals("FALTOU_PACIENTE",f.string("SELECT status_consulta FROM consultas WHERE id=?",f.consultaId));
                assertEquals("Consulta clínica E2E, motivo informado.",f.string("SELECT justificativa_falta FROM consultas WHERE id=?",f.consultaId));
                assertTrue(f.scalar("SELECT count(*) FROM consulta_historico WHERE consulta_id=? AND status_novo='FALTOU_PACIENTE'",f.consultaId)>0);
            } finally {d.quit();}
        }
    }

    @Test @DisplayName("TC-E2E-25 - reagendamento em vaga ocupada é rejeitado")
    void reagendamentoEmVagaOcupadaEhRejeitado() throws Exception {
        try (var f=Fixture.create(true,true)) {
            f.markPatientAbsent("Falta E2E com motivo histórico");
            long occupiedVaga=f.createOccupiedSecondSlot();
            EdgeDriver d=login(f.secretaria);
            try {
                E2ESupport.clickButton(d,"Agenda");
                var wait=E2ESupport.waitFor(d);
                var absence=wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//tr[.//td[contains(.,'Paciente')] and .//button[contains(.,'Reagendar')]]")));
                E2ESupport.safeClick(d, absence.findElement(By.tagName("button")));
                var panel=wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.painel-reagendamento")));
                panel.findElement(By.cssSelector("input[type=number]")).sendKeys(Long.toString(occupiedVaga));
                E2ESupport.safeClick(d, panel.findElement(By.xpath(".//button[normalize-space(.)='Confirmar reagendamento']")));
                var error = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".agenda-secretaria .mensagem-erro[role='alert']")));
                assertTrue(error.getText().contains("ocupada"));
                assertEquals(0,f.scalar("SELECT count(*) FROM consultas WHERE consulta_origem_id=?",f.consultaId));
                assertEquals("FALTOU_PACIENTE",f.string("SELECT status_consulta FROM consultas WHERE id=?",f.consultaId));
                assertTrue(f.string("SELECT justificativa_falta FROM consultas WHERE id=?",f.consultaId).contains("histórico"));
            } finally {d.quit();}
        }
    }

    @Test @DisplayName("TC-E2E-28 - encerra com retorno justificado e reconcilia fila e painel")
    void encerraComRetornoEConfereIndicadoresDoCoordenador() throws Exception {
        try (var f=Fixture.create(false,true,LocalDate.now())) {
            EdgeDriver d=login(f.aluno);
            try {
                E2ESupport.clickButton(d,"Encerrar atendimento");
                var wait=E2ESupport.waitFor(d);
                var patient=wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//li[contains(@class,'retorno-item') and contains(.,'"+f.patientName+"')]")));
                patient.findElement(By.xpath(".//button[normalize-space(.)='Encerrar atendimento']")).click();
                var form=wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.retorno-painel")));
                form.findElement(By.xpath(".//label[contains(.,'Necessita retorno')]//input")).click();
                var confirm=form.findElement(By.xpath(".//button[normalize-space(.)='Confirmar']"));
                assertTrue(confirm.isDisplayed());
                assertFalse(confirm.isEnabled(),"Sem justificativa, o botão de confirmação deve permanecer bloqueado");
                var justification=wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("form.retorno-painel textarea")));
                justification.sendKeys("Tratamento endodôntico iniciado; retorno para obturação.");
                E2ESupport.safeClick(d, confirm);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".retorno-sucesso[role='status']")));
                assertEquals("REALIZADO",f.string("SELECT status_consulta FROM consultas WHERE id=?",f.consultaId));
                assertTrue(Boolean.parseBoolean(f.string("SELECT retorno_sugerido::text FROM consultas WHERE id=?",f.consultaId)));
                assertEquals("Tratamento endodôntico iniciado; retorno para obturação.",f.string("SELECT justificativa_retorno FROM consultas WHERE id=?",f.consultaId));
                assertEquals(1,f.scalar("SELECT count(*) FROM fila_espera WHERE paciente_id=? AND origem='RETORNO' AND status_fila='AGUARDANDO'",f.patientId));
                E2ESupport.safeClick(d, By.cssSelector("button.profile-logout"));
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']")));
                E2EUserFixture coordenador=E2EUserFixture.create(f.scope,"COORDENADOR");
                loginExisting(d,coordenador);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".coordenador-summary")));
                var semester = new Select(wait.until(ExpectedConditions.elementToBeClickable(By.id("coordenador-periodo"))));
                wait.until(driverRef -> semester.getOptions().stream().anyMatch(option -> "2026.2".equals(option.getAttribute("value"))));
                semester.selectByValue("2026.2");
                wait.until(ExpectedConditions.textToBePresentInElementLocated(By.cssSelector(".coordenador-summary-period"), "2026.2"));
                assertTrue(d.getPageSource().contains("Atendimentos concluídos"));
                int completed=f.scalar("SELECT count(*) FROM consultas WHERE turma_id=? AND status_consulta='REALIZADO'", f.turmaId);
                String shown=d.findElement(By.cssSelector(".coordenador-summary .coordenador-summary-copy strong")).getText();
                long displayed=java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("pt-BR")).parse(shown).longValue();
                assertTrue(completed >= 1, "A fixture precisa estar contabilizada no semestre filtrado.");
                assertTrue(displayed >= completed, "O indicador consolidado deve incluir os atendimentos da turma da fixture.");
            } finally {d.quit();}
        }
    }

    static void abrirDia(EdgeDriver d,LocalDate date) {
        E2ESupport.clickButton(d,"Agenda");
        var wait=E2ESupport.waitFor(d);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-grade-painel")));
        LocalDate week=date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long weeks=java.time.temporal.ChronoUnit.WEEKS.between(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),week);
        for(int i=0;i<weeks;i++) E2ESupport.safeClick(d, By.xpath("//button[@aria-label='Próxima semana']"));
        String day=String.format("%02d",date.getDayOfMonth());
        E2ESupport.safeClick(d, By.xpath("//div[@aria-label='Dias da semana']//button[.//strong[normalize-space(.)='"+day+"']]"));
    }
    private static void ensureTurnosFormOpen(EdgeDriver driver, org.openqa.selenium.support.ui.WebDriverWait wait) {
        var details = wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".turnos-geracao-menu")));
        if (!Boolean.parseBoolean(details.getAttribute("open"))) {
            E2ESupport.safeClick(driver, details.findElement(By.tagName("summary")));
        }
        wait.until(d -> Boolean.parseBoolean(d.findElement(By.cssSelector(".turnos-geracao-menu")).getAttribute("open")));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-geracao button[type='submit']")));
    }
    private static EdgeDriver login(E2EUserFixture user) { EdgeDriver d=E2ESupport.newDriver(); d.get(E2ESupport.baseUrl()); E2ESupport.login(d,user.profileTab(),user.username(),user.password()); return d; }
    private static void loginExisting(EdgeDriver d,E2EUserFixture user) { E2ESupport.login(d,user.profileTab(),user.username(),user.password()); }
    private static void setDate(EdgeDriver d,org.openqa.selenium.WebElement element,String value) { ((JavascriptExecutor)d).executeScript("const setter=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;setter.call(arguments[0],arguments[1]);arguments[0].dispatchEvent(new Event('input',{bubbles:true}));arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",element,value); }

    private static final class Fixture implements AutoCloseable {
        final E2ESupport.FixtureScope scope; final E2EUserFixture secretaria,aluno; final String run,patientName,chairNumber;
        final LocalDate week,date; final long patientId,procedureId,disciplineId,turmaId,chairId,vagaId,queueId,consultaId;
        private Fixture(E2ESupport.FixtureScope s,E2EUserFixture sec,E2EUserFixture a,String r,String pn,String cn,LocalDate w,LocalDate dt,long p,long pr,long di,long t,long ch,long v,long q,long c){scope=s;secretaria=sec;aluno=a;run=r;patientName=pn;chairNumber=cn;week=w;date=dt;patientId=p;procedureId=pr;disciplineId=di;turmaId=t;chairId=ch;vagaId=v;queueId=q;consultaId=c;}
        static Fixture create(boolean withQueue,boolean withConsultation)throws Exception { return create(withQueue,withConsultation,null); }
        static Fixture create(boolean withQueue,boolean withConsultation,LocalDate forcedDate)throws Exception {
            var scope=new E2ESupport.FixtureScope(E2EDatabase.connect()); var db=scope.connection(); String run=E2ESupport.uniqueRunId();
            var sec=E2EUserFixture.create(scope,"SECRETARIA"); var aluno=E2EUserFixture.create(scope,"ALUNO");
            String patientName="E2E agenda "+run, chairNumber="A"+run.substring(0,9);
            long patient=insert(scope,"INSERT INTO pacientes(nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES(?,?,DATE '1990-01-01','88990000000','E2E','Quixadá') RETURNING id",patientName,E2ESupport.uniqueValidCpf()); scope.cleanup("DELETE FROM pacientes WHERE id=?",patient);
            long proc=insert(scope,"INSERT INTO procedimentos(nome,especialidade,exige_dente,exige_classe) VALUES(?,'E2E',TRUE,FALSE) RETURNING id","E2E proc "+run); scope.cleanup("DELETE FROM procedimentos WHERE id=?",proc);
            long disc=insert(scope,"INSERT INTO disciplinas(nome,periodo_curso) VALUES(?,6) RETURNING id","E2E disciplina "+run); scope.cleanup("DELETE FROM disciplinas WHERE id=?",disc);
            long mapping=insert(scope,"INSERT INTO disciplina_procedimentos(disciplina_id,procedimento_id,restricao_dente) VALUES(?,?,'QUALQUER') RETURNING id",disc,proc); scope.cleanup("DELETE FROM disciplina_procedimentos WHERE id=?",mapping);
            long turma=insert(scope,"INSERT INTO turmas(disciplina_id,semestre_letivo,codigo_turma) VALUES(?,'2026.2',?) RETURNING id",disc,"E2E-"+run); scope.cleanup("DELETE FROM turmas WHERE id=?",turma);
            insert(scope,"INSERT INTO matriculas_turma(turma_id,aluno_id) VALUES(?,?) RETURNING id",turma,aluno.id()); scope.cleanup("DELETE FROM matriculas_turma WHERE turma_id=? AND aluno_id=?",turma,aluno.id());
            long chair=insert(scope,"INSERT INTO cadeiras(numero) VALUES(?) RETURNING id",chairNumber); scope.cleanup("DELETE FROM cadeiras WHERE id=?",chair);
            LocalDate week=forcedDate==null?LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).plusWeeks(1):forcedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            LocalDate date=forcedDate==null?week.plusDays(2):forcedDate;
            long vaga=insert(scope,"INSERT INTO vagas(cadeira_id,data,turno) VALUES(?,?,'MANHA') RETURNING id",chair,date); scope.cleanup("DELETE FROM vagas WHERE cadeira_id=?",chair); long queue=0,consulta=0;
            if(withQueue){ queue=insert(scope,"INSERT INTO fila_espera(paciente_id,procedimento_id,dente,nivel_urgencia,status_fila) VALUES(?,?,'36','MEDIA','AGUARDANDO') RETURNING id",patient,proc); scope.cleanup("DELETE FROM fila_espera WHERE id=?",queue); }
            if(withConsultation) { consulta=insertConsultation(db,sec.id(),patient,aluno.id(),turma,proc,vaga,queue==0?null:queue); scope.cleanup("DELETE FROM consultas WHERE id=?",consulta); scope.cleanup("DELETE FROM consulta_historico WHERE consulta_id=?",consulta); if(queue!=0)try(var q=db.prepareStatement("UPDATE fila_espera SET status_fila='ALOCADO' WHERE id=?")){q.setLong(1,queue);q.executeUpdate();} }
            return new Fixture(scope,sec,aluno,run,patientName,chairNumber,week,date,patient,proc,disc,turma,chair,vaga,queue,consulta);
        }
        void markPatientAbsent(String reason)throws Exception { Connection c=scope.connection(); c.setAutoCommit(false); try { try(var s=c.prepareStatement("SELECT set_config('app.origem','SECRETARIA',true),set_config('app.usuario_id',?,true)")){s.setString(1,Long.toString(secretaria.id()));s.execute();} try(var s=c.prepareStatement("UPDATE consultas SET status_consulta='FALTOU_PACIENTE',falta_justificada=FALSE,justificativa_falta=? WHERE id=?")){s.setString(1,reason);s.setLong(2,consultaId);s.executeUpdate();}c.commit(); } catch(Exception e){c.rollback();throw e;} finally {c.setAutoCommit(true);} }
        long createOccupiedSecondSlot()throws Exception { long chair2=insert(scope,"INSERT INTO cadeiras(numero) VALUES(?) RETURNING id","B"+run.substring(0,9)); scope.cleanup("DELETE FROM cadeiras WHERE id=?",chair2);long v=insert(scope,"INSERT INTO vagas(cadeira_id,data,turno) VALUES(?,?,'TARDE') RETURNING id",chair2,date);scope.cleanup("DELETE FROM vagas WHERE id=?",v);long c=insertConsultation(scope.connection(),secretaria.id(),patientId,aluno.id(),turmaId,procedureId,v,null);scope.cleanup("DELETE FROM consultas WHERE id=?",c);scope.cleanup("DELETE FROM consulta_historico WHERE consulta_id=?",c);return v; }
        private static long insertConsultation(Connection c,long secretary,long patient,long student,long turma,long proc,long vaga,Long queue)throws Exception { c.setAutoCommit(false); try(var s=c.prepareStatement("SELECT set_config('app.origem','SECRETARIA',true),set_config('app.usuario_id',?,true)")){s.setString(1,Long.toString(secretary));s.execute();} long id; try(var s=c.prepareStatement("INSERT INTO consultas(paciente_id,aluno_id,turma_id,procedimento_id,dente,vaga_id,fila_espera_id,criado_por_id) VALUES(?,?,?,?,'36',?,?,?) RETURNING id")){s.setLong(1,patient);s.setLong(2,student);s.setLong(3,turma);s.setLong(4,proc);s.setLong(5,vaga);if(queue==null)s.setNull(6,java.sql.Types.BIGINT);else s.setLong(6,queue);s.setLong(7,secretary);try(var r=s.executeQuery()){r.next();id=r.getLong(1);}}c.commit();c.setAutoCommit(true);return id; }
        int scalar(String sql,Object...v)throws Exception {try(var s=scope.connection().prepareStatement(sql)){for(int i=0;i<v.length;i++)s.setObject(i+1,v[i]);try(var r=s.executeQuery()){r.next();return r.getInt(1);}}}
        String string(String sql,Object...v)throws Exception {try(var s=scope.connection().prepareStatement(sql)){for(int i=0;i<v.length;i++)s.setObject(i+1,v[i]);try(var r=s.executeQuery()){r.next();return r.getString(1);}}}
        @Override public void close()throws Exception {scope.close();}
    }
    private static long insert(E2ESupport.FixtureScope f,String sql,Object...v)throws Exception {try(var s=f.connection().prepareStatement(sql)){for(int i=0;i<v.length;i++)s.setObject(i+1,v[i]);try(var r=s.executeQuery()){r.next();return r.getLong(1);}}}
}
