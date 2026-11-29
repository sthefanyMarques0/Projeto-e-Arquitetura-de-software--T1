package com.bcopstein.cadastro.application.port.in;

import com.bcopstein.cadastro.domain.Aeroporto;
import com.bcopstein.cadastro.domain.Aerovia;
import java.util.List;

public interface ConsultaRedeAerea {
    List<Aeroporto> aeroportos();

    /** 404 (RecursoNaoEncontradoException) se não existir. */
    Aeroporto aeroporto(String codigo);

    List<Aerovia> aerovias(String origem, String destino);

    Aerovia aerovia(String id);
}
