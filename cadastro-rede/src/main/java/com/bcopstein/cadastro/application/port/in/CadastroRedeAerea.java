package com.bcopstein.cadastro.application.port.in;

import com.bcopstein.cadastro.domain.Aeroporto;
import com.bcopstein.cadastro.domain.Aerovia;
import java.math.BigDecimal;
import java.util.List;

/** Inclusão de aeroportos e aerovias. Não há alteração nem exclusão: identificador repetido é recusado. */
public interface CadastroRedeAerea {
    Aeroporto cadastrarAeroporto(String codigo, String nome, List<Integer> vagas);

    Aerovia cadastrarAerovia(String id, String origem, String destino, BigDecimal distanciaKm);
}
