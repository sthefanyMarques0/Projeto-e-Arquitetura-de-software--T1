package com.bcopstein.cadastro.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RedeAereaDominioTest {

    @Test
    void aeroportoComVagasIdentificadas() {
        Aeroporto ssa = new Aeroporto("ssa", "Salvador", List.of(3, 1, 2));
        assertEquals("SSA", ssa.getCodigo());
        assertEquals(List.of(1, 2, 3), ssa.getVagas());
        assertEquals(List.of(1, 2, 3, 4), Aeroporto.vagasNumeradas(4));
    }

    @Test
    void vagasInvalidasSaoRecusadas() {
        assertThrows(DadosInvalidosException.class, () -> new Aeroporto("SSA", "Salvador", List.of(0)));
        assertThrows(DadosInvalidosException.class, () -> new Aeroporto("SSA", "Salvador", List.of(1, 1)));
        assertThrows(DadosInvalidosException.class, () -> Aeroporto.vagasNumeradas(-1));
    }

    @Test
    void aeroviaExigeOrigemDiferenteDoDestinoEDistanciaPositiva() {
        assertThrows(DadosInvalidosException.class, () -> new Aerovia("R9", "POA", "poa", BigDecimal.TEN));
        assertThrows(DadosInvalidosException.class, () -> new Aerovia("R9", "POA", "SSA", BigDecimal.ZERO));
        assertEquals("R9", new Aerovia("r9", "poa", "ssa", BigDecimal.TEN).getId());
    }
}
