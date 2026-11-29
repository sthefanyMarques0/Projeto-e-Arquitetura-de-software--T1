package com.bcopstein.cadastro.application.port.out;

import com.bcopstein.cadastro.domain.Aeroporto;
import java.util.List;
import java.util.Optional;

public interface AeroportoRepositorio {
    List<Aeroporto> listar();

    Optional<Aeroporto> buscar(String codigo);

    boolean existe(String codigo);

    Aeroporto incluir(Aeroporto aeroporto);
}
