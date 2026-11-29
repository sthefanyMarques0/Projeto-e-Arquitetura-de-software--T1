package com.bcopstein.registro.application.port.out;

import com.bcopstein.registro.domain.RegistroAprovacao;
import java.util.List;
import java.util.Optional;

public interface RegistroRepositorio {
    boolean existeEvento(String eventoId);

    boolean existePlano(Long planoId);

    /** Lança DataIntegrityViolationException se o evento ou o plano já estiverem registrados (corrida). */
    void incluir(RegistroAprovacao registro);

    List<RegistroAprovacao> listar();

    Optional<RegistroAprovacao> porPlano(Long planoId);

    long contar();
}
