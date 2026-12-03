package br.com.unicatolica.odontologia_api.e2e;

import java.net.URI;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Shared browser settings for the system-level Selenium suite. */
final class E2ESupport {
    private static final String DEFAULT_BASE_URL = "http://localhost:5173/";
    private static final String DEFAULT_API_BASE_URL = "http://localhost:8080/";

    private E2ESupport() { }

    static String baseUrl() {
        return trimTrailingSlash(System.getProperty("selenium.baseUrl", DEFAULT_BASE_URL));
    }

    static Duration timeout() {
        long seconds = Long.getLong("selenium.timeoutSeconds", 30L);
        if (seconds < 1) throw new IllegalArgumentException("selenium.timeoutSeconds deve ser maior que zero");
        return Duration.ofSeconds(seconds);
    }

    static EdgeDriver newDriver() {
        requireServicesReachable();
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--disable-gpu", "--no-sandbox", "--window-size=1440,900");
        if (Boolean.parseBoolean(System.getProperty("selenium.headless", "true"))) {
            options.addArguments("--headless=new");
        }
        return new EdgeDriver(options);
    }

    static WebDriverWait waitFor(EdgeDriver driver) {
        return new WebDriverWait(driver, timeout());
    }

    static void login(EdgeDriver driver, String profileTab, String username, String password) {
        var wait = waitFor(driver);
        safeClick(driver, By.xpath("//button[@role='tab' and normalize-space(.)='" + profileTab + "']"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='username']")))
                .sendKeys(username);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("input[autocomplete='current-password']")))
                .sendKeys(password);
        safeClick(driver, By.cssSelector("button[type='submit']"));
        wait.until(driverRef -> ((JavascriptExecutor) driverRef)
                .executeScript("return localStorage.getItem('usuarioLogado')") != null);
    }

    static void clickButton(EdgeDriver driver, String label) {
        safeClick(driver, By.xpath("//button[normalize-space(.)='" + label + "']"));
    }

    static void safeClick(EdgeDriver driver, By locator) {
        var element = waitFor(driver).until(ExpectedConditions.elementToBeClickable(locator));
        safeClick(driver, element);
    }

    static void safeClick(EdgeDriver driver, org.openqa.selenium.WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', inline: 'nearest'})", element);
        waitFor(driver).until(ExpectedConditions.elementToBeClickable(element)).click();
    }

    static String awaitToast(EdgeDriver driver, String fragment) {
        var toast = By.cssSelector(".toast-confirmacao, .toast, [role='alert']");
        var wait = waitFor(driver);
        wait.until(ExpectedConditions.visibilityOfElementLocated(toast));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(toast, fragment));
        return driver.findElement(toast).getText();
    }

    static String uniqueRunId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    static String uniqueValidCpf() {
        java.util.concurrent.ThreadLocalRandom random = java.util.concurrent.ThreadLocalRandom.current();
        int[] digits = new int[11];
        for (int i = 0; i < 9; i++) digits[i] = random.nextInt(10);
        digits[9] = cpfDigit(digits, 9, 10);
        digits[10] = cpfDigit(digits, 10, 11);
        return java.util.Arrays.stream(digits).mapToObj(String::valueOf).collect(java.util.stream.Collectors.joining());
    }

    private static int cpfDigit(int[] digits, int length, int weight) {
        int sum = 0;
        for (int i = 0; i < length; i++) sum += digits[i] * (weight - i);
        int remainder = (sum * 10) % 11;
        return remainder == 10 ? 0 : remainder;
    }

    static final class FixtureScope implements AutoCloseable {
        private final Connection connection;
        private final List<Cleanup> cleanups = new ArrayList<>();

        FixtureScope(Connection connection) {
            this.connection = connection;
        }

        Connection connection() {
            return connection;
        }

        void cleanup(String sql, Object... values) {
            cleanups.add(new Cleanup(sql, values.clone()));
        }

        @Override
        public void close() throws SQLException {
            SQLException failure = null;
            try {
                connection.setAutoCommit(false);
                cascadeDerivedRows();
                List<Cleanup> reverse = new ArrayList<>(cleanups);
                Collections.reverse(reverse);
                reverse.sort(java.util.Comparator.comparingInt(cleanup -> cleanupPriority(cleanup.sql())));
                for (Cleanup cleanup : reverse) execute(cleanup.sql(), cleanup.values());
                connection.commit();
            } catch (SQLException e) {
                failure = new SQLException("Falha ao remover fixture E2E (SQLState " + e.getSQLState() + ")", e);
                try { connection.rollback(); } catch (SQLException rollbackFailure) { failure.addSuppressed(rollbackFailure); }
            }
            try {
                connection.close();
            } catch (SQLException e) {
                if (failure == null) failure = e;
                else failure.addSuppressed(e);
            }
            if (failure != null) throw failure;
        }

        private record Cleanup(String sql, Object[] values) { }

        private void cascadeDerivedRows() throws SQLException {
            try {
            Set<Long> patientIds = ids("pacientes", "id");
            Set<Long> userIds = ids("usuarios", "id");
            Set<Long> turmaIds = ids("turmas", "id");
            Set<Long> disciplineIds = ids("disciplinas", "id");
            Set<Long> procedureIds = ids("procedimentos", "id");
            Set<Long> chairIds = ids("cadeiras", "id");
            chairIds.addAll(ids("vagas", "cadeira_id"));
            Set<Long> slotIds = ids("vagas", "id");
            Set<Long> queueIds = ids("fila_espera", "id");
            Set<Long> consultationIds = ids("consultas", "id");
            Set<Long> requestIds = ids("solicitacoes_pacientes", "id");

            List<String> consultationConditions = new ArrayList<>();
            List<Object> consultationParams = new ArrayList<>();
            addCondition(consultationConditions, consultationParams, "id", consultationIds);
            addCondition(consultationConditions, consultationParams, "paciente_id", patientIds);
            addCondition(consultationConditions, consultationParams, "aluno_id", userIds);
            addCondition(consultationConditions, consultationParams, "criado_por_id", userIds);
            addCondition(consultationConditions, consultationParams, "turma_id", turmaIds);
            addCondition(consultationConditions, consultationParams, "fila_espera_id", queueIds);
            addCondition(consultationConditions, consultationParams, "vaga_id", slotIds);
            if (!chairIds.isEmpty()) {
                consultationConditions.add("vaga_id IN (SELECT id FROM vagas WHERE cadeira_id " + inClause(chairIds) + ")");
                consultationParams.addAll(chairIds);
            }
            String consultationPredicate = consultationConditions.isEmpty() ? "FALSE" : String.join(" OR ", consultationConditions);
            execute("CREATE TEMP TABLE e2e_fixture_consulta_ids ON COMMIT DROP AS SELECT id FROM consultas WHERE " + consultationPredicate,
                    consultationParams.toArray());

            List<String> prontuarioConditions = new ArrayList<>();
            List<Object> prontuarioParams = new ArrayList<>();
            prontuarioConditions.add("consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)");
            addCondition(prontuarioConditions, prontuarioParams, "paciente_id", patientIds);
            addCondition(prontuarioConditions, prontuarioParams, "aluno_id", userIds);
            addCondition(prontuarioConditions, prontuarioParams, "turma_id", turmaIds);
            addCondition(prontuarioConditions, prontuarioParams, "procedimento_id", procedureIds);
            String prontuarioPredicate = String.join(" OR ", prontuarioConditions);
            execute("DELETE FROM prontuario_adendos WHERE prontuario_id IN (SELECT id FROM prontuarios WHERE " + prontuarioPredicate + ")",
                    prontuarioParams.toArray());
            execute("DELETE FROM prontuarios WHERE " + prontuarioPredicate, prontuarioParams.toArray());

            List<Object> notificationParams = new ArrayList<>();
            String notificationPredicate = "consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)";
            if (!patientIds.isEmpty()) {
                notificationPredicate += " OR paciente_id " + inClause(patientIds);
                notificationParams.addAll(patientIds);
            }
            if (!userIds.isEmpty()) {
                notificationPredicate += " OR enviado_por_id " + inClause(userIds);
                notificationParams.addAll(userIds);
            }
            execute("DELETE FROM notificacoes_whatsapp WHERE " + notificationPredicate, notificationParams.toArray());
            execute("DELETE FROM consulta_historico WHERE consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)");
            execute("DELETE FROM avaliacoes_satisfacao WHERE consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)");
            execute("DELETE FROM transferencias_paciente WHERE consulta_origem_id IN (SELECT id FROM e2e_fixture_consulta_ids) OR consulta_destino_id IN (SELECT id FROM e2e_fixture_consulta_ids)");
            execute("DELETE FROM retiradas_prontuario WHERE consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)"
                    + (patientIds.isEmpty() ? "" : " OR paciente_id " + inClause(patientIds))
                    + (userIds.isEmpty() ? "" : " OR aluno_id " + inClause(userIds) + " OR entregue_por_id " + inClause(userIds)
                    + " OR recebido_por_id " + inClause(userIds)), concat(patientIds, userIds, userIds, userIds).toArray());
            execute("DELETE FROM paciente_exames_clinicos WHERE consulta_id IN (SELECT id FROM e2e_fixture_consulta_ids)"
                    + (patientIds.isEmpty() ? "" : " OR paciente_id " + inClause(patientIds)), concat(patientIds).toArray());
            execute("DELETE FROM consultas WHERE id IN (SELECT id FROM e2e_fixture_consulta_ids)");

            List<Object> solicitationParams = new ArrayList<>();
            List<String> solicitationConditions = new ArrayList<>();
            addCondition(solicitationConditions, solicitationParams, "id", requestIds);
            addCondition(solicitationConditions, solicitationParams, "aluno_id", userIds);
            addCondition(solicitationConditions, solicitationParams, "turma_id", turmaIds);
            addCondition(solicitationConditions, solicitationParams, "procedimento_id", procedureIds);
            addCondition(solicitationConditions, solicitationParams, "paciente_alocado_id", patientIds);
            addCondition(solicitationConditions, solicitationParams, "fila_espera_id", queueIds);
            if (!disciplineIds.isEmpty()) {
                solicitationConditions.add("turma_id IN (SELECT id FROM turmas WHERE disciplina_id " + inClause(disciplineIds) + ")");
                solicitationParams.addAll(disciplineIds);
            }
            if (!solicitationConditions.isEmpty()) execute("DELETE FROM solicitacoes_pacientes WHERE " + String.join(" OR ", solicitationConditions), solicitationParams.toArray());

            List<Object> queueParams = new ArrayList<>();
            List<String> queueConditions = new ArrayList<>();
            addCondition(queueConditions, queueParams, "id", queueIds);
            addCondition(queueConditions, queueParams, "paciente_id", patientIds);
            addCondition(queueConditions, queueParams, "procedimento_id", procedureIds);
            if (!disciplineIds.isEmpty()) {
                queueConditions.add("procedimento_id IN (SELECT procedimento_id FROM disciplina_procedimentos WHERE disciplina_id " + inClause(disciplineIds) + ")");
                queueParams.addAll(disciplineIds);
            }
            if (!queueConditions.isEmpty()) execute("DELETE FROM fila_espera WHERE " + String.join(" OR ", queueConditions), queueParams.toArray());

            List<Object> triageParams = new ArrayList<>();
            String triagePredicate = patientIds.isEmpty() ? "FALSE" : "paciente_id " + inClause(patientIds);
            triageParams.addAll(patientIds);
            if (!userIds.isEmpty()) {
                triagePredicate += " OR aluno_responsavel_id " + inClause(userIds) + " OR secretaria_lancamento_id " + inClause(userIds);
                triageParams.addAll(userIds);
                triageParams.addAll(userIds);
            }
            execute("DELETE FROM triagem_itens WHERE triagem_id IN (SELECT id FROM triagens WHERE " + triagePredicate + ")"
                    + (procedureIds.isEmpty() ? "" : " OR procedimento_id " + inClause(procedureIds)), concat(triageParams, procedureIds).toArray());
            execute("DELETE FROM triagens WHERE " + triagePredicate, triageParams.toArray());
            execute("DELETE FROM paciente_anamnese WHERE paciente_id " + inClause(patientIds), patientIds.toArray());
            execute("DELETE FROM paciente_odontograma WHERE paciente_id " + inClause(patientIds), patientIds.toArray());
            execute("DELETE FROM vagas WHERE id " + inClause(slotIds) + " OR cadeira_id " + inClause(chairIds), concat(slotIds, chairIds).toArray());
            execute("DELETE FROM matriculas_turma WHERE turma_id " + inClause(turmaIds) + " OR aluno_id " + inClause(userIds), concat(turmaIds, userIds).toArray());
            execute("DELETE FROM disciplina_procedimentos WHERE disciplina_id " + inClause(disciplineIds) + " OR procedimento_id " + inClause(procedureIds), concat(disciplineIds, procedureIds).toArray());
            execute("DELETE FROM logs_auditoria WHERE usuario_id " + inClause(userIds), userIds.toArray());
            execute("DELETE FROM password_reset_tokens WHERE usuario_id " + inClause(userIds), userIds.toArray());
            } catch (SQLException e) {
                if (!"42S02".equals(e.getSQLState())) throw e;
            }
        }

        private Set<Long> ids(String table, String column) {
            Set<Long> result = new LinkedHashSet<>();
            String prefix = ("delete from " + table + " where " + column + "=?").toLowerCase(java.util.Locale.ROOT);
            for (Cleanup cleanup : cleanups) {
                if (cleanup.sql().stripLeading().toLowerCase(java.util.Locale.ROOT).startsWith(prefix)
                        && cleanup.values().length > 0 && cleanup.values()[0] instanceof Number number) {
                    result.add(number.longValue());
                }
            }
            return result;
        }

        private static void addCondition(List<String> conditions, List<Object> values, String column, Set<Long> ids) {
            if (!ids.isEmpty()) {
                conditions.add(column + " " + inClause(ids));
                values.addAll(ids);
            }
        }

        private static String inClause(Set<Long> ids) {
            return ids.isEmpty() ? "IN (NULL)" : "IN (" + String.join(",", Collections.nCopies(ids.size(), "?")) + ")";
        }

        private static List<Object> concat(Set<Long>... groups) {
            List<Object> values = new ArrayList<>();
            for (Set<Long> group : groups) values.addAll(group);
            return values;
        }

        private static List<Object> concat(List<Object> first, Set<Long>... groups) {
            List<Object> values = new ArrayList<>(first);
            for (Set<Long> group : groups) values.addAll(group);
            return values;
        }

        private void execute(String sql, Object... values) throws SQLException {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
                statement.executeUpdate();
            }
        }

        private static int cleanupPriority(String sql) {
            String normalized = sql.stripLeading().toLowerCase(java.util.Locale.ROOT);
            if (normalized.startsWith("delete from consultas") || normalized.startsWith("delete from consulta_historico")) return 0;
            if (normalized.startsWith("delete from fila_espera") || normalized.startsWith("delete from solicitacoes_pacientes")) return 10;
            if (normalized.startsWith("delete from vagas")) return 20;
            if (normalized.startsWith("delete from matriculas_turma") || normalized.startsWith("delete from disciplina_procedimentos")) return 30;
            if (normalized.startsWith("delete from turmas")) return 40;
            if (normalized.startsWith("delete from disciplinas") || normalized.startsWith("delete from procedimentos")) return 50;
            if (normalized.startsWith("delete from cadeiras")) return 60;
            if (normalized.startsWith("delete from pacientes")) return 70;
            if (normalized.startsWith("delete from usuarios")) return 80;
            return 25;
        }
    }

    static void requireServicesReachable() {
        requireServicesReachable(baseUrl());
    }

    static void requireServicesReachable(String configuredBaseUrl) {
        URI frontendUri = URI.create(trimTrailingSlash(configuredBaseUrl));
        URI backendUri = URI.create(trimTrailingSlash(System.getProperty("selenium.apiBaseUrl", DEFAULT_API_BASE_URL)));
        var client = java.net.http.HttpClient.newBuilder()
                .version(java.net.http.HttpClient.Version.HTTP_1_1)
                .proxy(java.net.http.HttpClient.Builder.NO_PROXY)
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        verifyEndpoint(client, frontendUri, "Frontend");
        verifyEndpoint(client, frontendUri.resolve("api/auth/login"), "API pelo proxy do frontend");
        verifyEndpoint(client, backendUri.resolve("api/auth/login"), "API do backend");
    }

    private static void verifyEndpoint(java.net.http.HttpClient client, URI endpoint, String label) {
        final int status;
        try {
            var request = java.net.http.HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            status = client.send(request, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(label + " não respondeu na URL " + endpoint, e);
        } catch (Exception e) {
            throw new IllegalStateException(label + " não respondeu na URL " + endpoint, e);
        }
        if (status >= 500) {
            throw new IllegalStateException(label + " respondeu HTTP " + status + " na URL " + endpoint);
        }
    }

    private static String trimTrailingSlash(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("selenium.baseUrl não pode ficar vazio");
        return value.endsWith("/") ? value : value + "/";
    }
}
