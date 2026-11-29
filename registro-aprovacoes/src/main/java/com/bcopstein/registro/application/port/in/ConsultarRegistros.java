package com.bcopstein.registro.application.port.in;

import com.bcopstein.registro.domain.RegistroAprovacao;
import java.util.List;

public interface ConsultarRegistros {
    List<RegistroAprovacao> listar();

    /** RegistroNaoEncontradoException (404) se o plano não tiver aprovação registrada. */
    RegistroAprovacao porPlano(Long planoId);

    long contar();
}
