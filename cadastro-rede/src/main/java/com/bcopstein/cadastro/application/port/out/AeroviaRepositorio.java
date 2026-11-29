package com.bcopstein.cadastro.application.port.out;

import com.bcopstein.cadastro.domain.Aerovia;
import java.util.List;
import java.util.Optional;

public interface AeroviaRepositorio {
    /** Filtros opcionais (nulos ignorados). */
    List<Aerovia> listar(String origem, String destino);

    Optional<Aerovia> buscar(String id);

    boolean existe(String id);

    Aerovia incluir(Aerovia aerovia);
}
