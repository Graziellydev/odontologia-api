package br.com.unicatolica.odontologia_api.notificacoes.templates;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TemplateWhatsappRenderer {

    private static final Set<String> CODIGOS = Set.of(
            "LEMBRETE_24H", "AVISO_REMARCACAO", "AVISO_CANCELAMENTO",
            "OFERTA_VAGA_DESISTENCIA", "PESQUISA_SATISFACAO",
            "COMPROVANTE_AGENDAMENTO", "AVISO_FALTA", "CONVITE_REAGENDAMENTO",
            "AVISO_DESLIGAMENTO");
    private static final Set<String> VARIAVEIS = Set.of(
            "nome_paciente", "nomePaciente", "nome_clinica", "nomeClinica",
            "data", "data_consulta", "dataConsulta", "turno",
            "horario_consulta", "horarioConsulta", "profissional", "procedimento",
            "faltas", "motivo");
    private static final Pattern VARIAVEL = Pattern.compile("\\{\\{([A-Za-z][A-Za-z0-9_]*)\\}\\}");
    private static final List<String> VARIAVEIS_ORDENADAS = VARIAVEIS.stream().sorted().toList();

    private TemplateWhatsappRenderer() {
    }

    public static String renderizar(String codigo, String conteudo, Map<String, String> valores) {
        validarCodigo(codigo);
        validarConteudo(conteudo);
        Matcher matcher = VARIAVEL.matcher(conteudo);
        StringBuffer resultado = new StringBuffer();
        while (matcher.find()) {
            String valor = valores.get(matcher.group(1));
            if (valor == null || valor.isBlank()) valor = "informação não disponível";
            matcher.appendReplacement(resultado, Matcher.quoteReplacement(valor));
        }
        matcher.appendTail(resultado);
        return resultado.toString();
    }

    public static void validarConteudo(String conteudo) {
        if (conteudo == null || conteudo.isBlank() || conteudo.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O conteúdo deve ter entre 1 e 4000 caracteres.");
        }
        Matcher matcher = VARIAVEL.matcher(conteudo);
        while (matcher.find()) {
            if (!VARIAVEIS.contains(matcher.group(1))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Variável de modelo não reconhecida: " + matcher.group(1));
            }
        }
        String semVariaveis = matcher.replaceAll("");
        if (semVariaveis.contains("{{") || semVariaveis.contains("}}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Há uma variável com formato inválido.");
        }
    }

    public static String normalizarCodigo(String codigo) {
        String canonico = codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT);
        if (!CODIGOS.contains(canonico)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Modelo de mensagem não encontrado.");
        }
        return canonico;
    }

    public static List<String> variaveisDisponiveis() {
        return VARIAVEIS_ORDENADAS;
    }

    private static void validarCodigo(String codigo) {
        normalizarCodigo(codigo);
    }
}
