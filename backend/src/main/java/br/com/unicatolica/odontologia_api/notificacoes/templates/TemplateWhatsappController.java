package br.com.unicatolica.odontologia_api.notificacoes.templates;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notificacoes/modelos")
@RequiredArgsConstructor
public class TemplateWhatsappController {

    private final TemplateWhatsappService templates;
    private final SessaoAluno sessao;

    @GetMapping
    public List<TemplateWhatsappDTO> listar(HttpServletRequest request) {
        sessao.exigirSecretaria(request);
        return templates.listar();
    }

    @PutMapping("/{codigo}")
    public TemplateWhatsappDTO atualizar(
            @PathVariable String codigo,
            @Valid @RequestBody AtualizarTemplateWhatsappDTO dados,
            HttpServletRequest request) {
        Long usuarioId = sessao.exigirSecretaria(request);
        return templates.atualizar(codigo, dados.conteudo(), usuarioId);
    }

    @PatchMapping("/{codigo}/ativo")
    public TemplateWhatsappDTO ativar(
            @PathVariable String codigo,
            @Valid @RequestBody AtivarTemplateWhatsappDTO dados,
            HttpServletRequest request) {
        Long usuarioId = sessao.exigirSecretaria(request);
        return templates.ativar(codigo, dados.ativo(), usuarioId);
    }
}
