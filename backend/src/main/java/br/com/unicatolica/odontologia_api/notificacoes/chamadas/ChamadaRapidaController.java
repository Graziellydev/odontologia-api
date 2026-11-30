package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

import br.com.unicatolica.odontologia_api.security.SessaoAluno;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notificacoes/chamadas-rapidas")
@RequiredArgsConstructor
public class ChamadaRapidaController {

    private final ChamadaRapidaService chamadas;
    private final SessaoAluno sessao;

    @GetMapping
    public List<ChamadaRapidaDTO> listar(HttpServletRequest request) {
        sessao.exigirSecretaria(request);
        return chamadas.listar();
    }
}
