package br.com.unicatolica.odontologia_api.notificacoes.automacoes;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notificacoes/automacoes")
@RequiredArgsConstructor
public class AutomacaoWhatsappController {

    private final AutomacaoWhatsappService automacoes;
    private final SessaoAluno sessao;

    @GetMapping
    public List<AutomacaoWhatsappDTO> listar(HttpServletRequest request) {
        sessao.exigirSecretaria(request);
        return automacoes.listar();
    }

    @GetMapping("/{codigo}/historico")
    public List<ExecucaoAutomacaoWhatsappDTO> historico(
            @PathVariable String codigo, HttpServletRequest request) {
        sessao.exigirSecretaria(request);
        return automacoes.historico(codigo);
    }

    @PutMapping("/{codigo}")
    public AutomacaoWhatsappDTO atualizar(
            @PathVariable String codigo,
            @Valid @RequestBody AtualizarAutomacaoWhatsappDTO dados,
            HttpServletRequest request) {
        Long usuarioId = sessao.exigirSecretaria(request);
        return automacoes.atualizar(codigo, dados.ativo(), dados.templateCodigo(), usuarioId);
    }
}
