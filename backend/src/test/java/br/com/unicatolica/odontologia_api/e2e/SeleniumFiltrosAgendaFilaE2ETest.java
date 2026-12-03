package br.com.unicatolica.odontologia_api.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.PreparedStatement;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

@Tag("e2e")
class SeleniumFiltrosAgendaFilaE2ETest {
    @Test
    @DisplayName("TC-E2E-15 - filtros da grade semanal por disciplina e situação")
    void filtraGradeSemanalPorDisciplinaESituacao() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            var aluno = E2EUserFixture.create(fixtures, "ALUNO");
            String run = E2ESupport.uniqueRunId();
            String disciplineName = "E2E disciplina " + run;
            String procName = "E2E procedimento grade " + run;
            long disciplineId = insert(fixtures, "INSERT INTO disciplinas (nome,periodo_curso) VALUES (?,6) RETURNING id", disciplineName);
            fixtures.cleanup("DELETE FROM disciplinas WHERE id=?", disciplineId);
            long procedureId = insert(fixtures, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'E2E',FALSE,FALSE) RETURNING id", procName);
            fixtures.cleanup("DELETE FROM procedimentos WHERE id=?", procedureId);
            long turmaId = insert(fixtures, "INSERT INTO turmas (disciplina_id,semestre_letivo,codigo_turma) VALUES (?,'2026.2',?) RETURNING id", disciplineId, "E2E-" + run);
            fixtures.cleanup("DELETE FROM turmas WHERE id=?", turmaId);
            long patientId = insert(fixtures, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','88990000000','Teste','Teste') RETURNING id", "E2E grade " + run, E2ESupport.uniqueValidCpf());
            fixtures.cleanup("DELETE FROM pacientes WHERE id=?", patientId);

            LocalDate monday = LocalDate.now().with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).plusWeeks(1);
            LocalDate testDay = monday.plusDays(2);
            String chairFree = "F" + run.substring(0, 8);
            String chairOccupied = "O" + run.substring(0, 8);
            String chairBlocked = "B" + run.substring(0, 8);
            long freeChairId = insert(fixtures, "INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", chairFree);
            fixtures.cleanup("DELETE FROM cadeiras WHERE id=?", freeChairId);
            long occupiedChairId = insert(fixtures, "INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", chairOccupied);
            fixtures.cleanup("DELETE FROM cadeiras WHERE id=?", occupiedChairId);
            long blockedChairId = insert(fixtures, "INSERT INTO cadeiras (numero) VALUES (?) RETURNING id", chairBlocked);
            fixtures.cleanup("DELETE FROM cadeiras WHERE id=?", blockedChairId);

            long freeSlotId = insert(fixtures, "INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?,'MANHA') RETURNING id", freeChairId, testDay);
            fixtures.cleanup("DELETE FROM vagas WHERE id=?", freeSlotId);
            long occupiedSlotId = insert(fixtures, "INSERT INTO vagas (cadeira_id,data,turno) VALUES (?,?,'TARDE') RETURNING id", occupiedChairId, testDay);
            fixtures.cleanup("DELETE FROM vagas WHERE id=?", occupiedSlotId);
            long blockedSlotId = insert(fixtures, "INSERT INTO vagas (cadeira_id,data,turno,bloqueada,motivo_bloqueio) VALUES (?,?,'MANHA',TRUE,'Bloqueio E2E') RETURNING id", blockedChairId, testDay);
            fixtures.cleanup("DELETE FROM vagas WHERE id=?", blockedSlotId);

            long consultaId;
            Connection connection = fixtures.connection();
            connection.setAutoCommit(false);
            try (var config = connection.prepareStatement("SELECT set_config('app.origem','SECRETARIA',true), set_config('app.usuario_id',?,true)")) {
                config.setString(1, Long.toString(secretaria.id()));
                config.execute();
            }
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO consultas (paciente_id,aluno_id,turma_id,procedimento_id,vaga_id,criado_por_id) VALUES (?,?,?,?,?,?) RETURNING id")) {
                insert.setLong(1, patientId);
                insert.setLong(2, aluno.id());
                insert.setLong(3, turmaId);
                insert.setLong(4, procedureId);
                insert.setLong(5, occupiedSlotId);
                insert.setLong(6, secretaria.id());
                try (var result = insert.executeQuery()) { result.next(); consultaId = result.getLong(1); }
            }
            connection.commit();
            connection.setAutoCommit(true);
            fixtures.cleanup("DELETE FROM consultas WHERE id=?", consultaId);
            fixtures.cleanup("DELETE FROM consulta_historico WHERE consulta_id=?", consultaId);

            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                E2ESupport.clickButton(driver, "Agenda");
                var wait = E2ESupport.waitFor(driver);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-grade-painel")));
                long weeksToFixture = ChronoUnit.WEEKS.between(
                        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                        testDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
                for (long week = 0; week < weeksToFixture; week++) {
                    E2ESupport.safeClick(driver, By.xpath("//button[@aria-label='Próxima semana']"));
                }
                String dayNumber = String.format("%02d", testDay.getDayOfMonth());
                E2ESupport.safeClick(driver, By.xpath(
                        "//div[@aria-label='Dias da semana']//button[.//strong[normalize-space(.)='" + dayNumber + "']]"));

                var agendaFilters = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".turnos-filtros")));
                var filterSelects = agendaFilters.findElements(By.cssSelector("label.turnos-filtro-estado select"));
                assertEquals(2, filterSelects.size(), "A grade semanal deve exibir os filtros de disciplina e disponibilidade.");
                Select discipline = new Select(wait.until(ExpectedConditions.elementToBeClickable(filterSelects.get(0))));
                wait.until(d -> new Select(d.findElement(By.cssSelector(".turnos-filtros label.turnos-filtro-estado select"))).getOptions().stream().anyMatch(option -> disciplineName.equals(option.getText())));
                filterSelects = agendaFilters.findElements(By.cssSelector("label.turnos-filtro-estado select"));
                discipline = new Select(wait.until(ExpectedConditions.elementToBeClickable(filterSelects.get(0))));
                discipline.selectByVisibleText(disciplineName);
                Select state = new Select(wait.until(ExpectedConditions.elementToBeClickable(filterSelects.get(1))));

                state.selectByValue("OCUPADA");
                By occupiedFixtureCard = By.xpath("//article[contains(@class,'turno-card') and contains(@class,'estado-ocupada') and contains(.,'" + chairOccupied + "')]");
                By freeFixtureCard = By.xpath("//article[contains(@class,'turno-card') and contains(@class,'estado-livre') and contains(.,'" + chairFree + "')]");
                By blockedFixtureCard = By.xpath("//article[contains(@class,'turno-card') and contains(@class,'estado-bloqueada') and contains(.,'" + chairBlocked + "')]");
                wait.until(ExpectedConditions.visibilityOfElementLocated(occupiedFixtureCard));
                assertTrue(driver.findElement(occupiedFixtureCard).getText().contains(chairOccupied));
                wait.until(d -> d.findElements(freeFixtureCard).isEmpty());
                wait.until(d -> d.findElements(blockedFixtureCard).isEmpty());

                discipline.selectByValue("TODAS");
                state.selectByValue("LIVRE");
                wait.until(ExpectedConditions.visibilityOfElementLocated(freeFixtureCard));
                wait.until(d -> d.findElements(occupiedFixtureCard).isEmpty());
                wait.until(d -> d.findElements(blockedFixtureCard).isEmpty());

                state.selectByValue("BLOQUEADA");
                wait.until(ExpectedConditions.visibilityOfElementLocated(blockedFixtureCard));
                wait.until(d -> d.findElements(freeFixtureCard).isEmpty());
                wait.until(d -> d.findElements(occupiedFixtureCard).isEmpty());
            } finally {
                driver.quit();
            }
        }
    }

    @Test
    @DisplayName("TC-E2E-16 - filtro de procedimento e prioridade da fila")
    void filtraFilaPorProcedimentoEConfereOrdenacaoDeUrgencia() throws Exception {
        try (var fixtures = new E2ESupport.FixtureScope(E2EDatabase.connect())) {
            var secretaria = E2EUserFixture.create(fixtures, "SECRETARIA");
            String run = E2ESupport.uniqueRunId();
            long procedureId = insert(fixtures, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'E2E',FALSE,FALSE) RETURNING id", "E2E fila " + run);
            fixtures.cleanup("DELETE FROM procedimentos WHERE id=?", procedureId);
            long otherProcedureId = insert(fixtures, "INSERT INTO procedimentos (nome,especialidade,exige_dente,exige_classe) VALUES (?,'E2E',FALSE,FALSE) RETURNING id", "E2E outra fila " + run);
            fixtures.cleanup("DELETE FROM procedimentos WHERE id=?", otherProcedureId);
            String[] urgency = {"ALTA", "PNE", "MEDIA", "BAIXA"};
            List<String> names = new ArrayList<>();
            for (String level : urgency) {
                String name = "E2E " + level + " " + run;
                names.add(name);
                long patient = insert(fixtures, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','88990000000','Teste','Teste') RETURNING id", name, E2ESupport.uniqueValidCpf());
                fixtures.cleanup("DELETE FROM pacientes WHERE id=?", patient);
                long fila = insert(fixtures, "INSERT INTO fila_espera (paciente_id,procedimento_id,nivel_urgencia,status_fila) VALUES (?, ?, ?, 'AGUARDANDO') RETURNING id", patient, procedureId, level);
                fixtures.cleanup("DELETE FROM fila_espera WHERE id=?", fila);
            }
            String otherName = "E2E outro procedimento " + run;
            long otherPatient = insert(fixtures, "INSERT INTO pacientes (nome_completo,cpf,data_nascimento,telefone,bairro,cidade) VALUES (?,?,DATE '1990-01-01','88990000000','Teste','Teste') RETURNING id", otherName, E2ESupport.uniqueValidCpf());
            fixtures.cleanup("DELETE FROM pacientes WHERE id=?", otherPatient);
            long otherFila = insert(fixtures, "INSERT INTO fila_espera (paciente_id,procedimento_id,nivel_urgencia,status_fila) VALUES (?, ?, 'ALTA', 'AGUARDANDO') RETURNING id", otherPatient, otherProcedureId);
            fixtures.cleanup("DELETE FROM fila_espera WHERE id=?", otherFila);

            EdgeDriver driver = E2ESupport.newDriver();
            try {
                driver.get(E2ESupport.baseUrl());
                E2ESupport.login(driver, secretaria.profileTab(), secretaria.username(), secretaria.password());
                E2ESupport.clickButton(driver, "Fila de espera");
                var wait = E2ESupport.waitFor(driver);
                wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".tabela-container tbody tr")));
                var procedureFilter = new Select(wait.until(ExpectedConditions.elementToBeClickable(
                        By.cssSelector("section.filtros select:nth-of-type(2)"))));
                procedureFilter.selectByVisibleText("E2E fila " + run);
                var rows = wait.until(ExpectedConditions.numberOfElementsToBe(By.cssSelector(".tabela-container tbody tr"), 4));
                List<String> actualOrder = rows.stream().map(row -> row.findElement(By.cssSelector("td strong")).getText()).toList();
                assertEquals(List.of(names.get(0), names.get(1), names.get(2), names.get(3)), actualOrder);
                assertFalse(actualOrder.contains(otherName));
                new Select(driver.findElement(By.cssSelector("section.filtros select:nth-of-type(3)"))).selectByVisibleText("Alta");
                var filtered = wait.until(ExpectedConditions.numberOfElementsToBe(By.cssSelector(".tabela-container tbody tr"), 1));
                assertEquals(names.get(0), filtered.get(0).findElement(By.cssSelector("td strong")).getText());
            } finally {
                driver.quit();
            }
        }
    }

    private static long insert(E2ESupport.FixtureScope fixtures, String sql, Object... values) throws Exception {
        try (PreparedStatement statement = fixtures.connection().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            try (var result = statement.executeQuery()) {
                if (!result.next()) throw new IllegalStateException("Fixture E2E sem ID gerado");
                return result.getLong(1);
            }
        }
    }
}
