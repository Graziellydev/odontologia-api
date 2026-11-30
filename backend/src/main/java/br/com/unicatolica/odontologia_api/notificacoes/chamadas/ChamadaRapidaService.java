package br.com.unicatolica.odontologia_api.notificacoes.chamadas;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ChamadaRapidaService {

    private final ChamadaRapidaRepository chamadas;

    @Transactional(readOnly = true)
    public List<ChamadaRapidaDTO> listar() {
        return chamadas.listar();
    }
}
