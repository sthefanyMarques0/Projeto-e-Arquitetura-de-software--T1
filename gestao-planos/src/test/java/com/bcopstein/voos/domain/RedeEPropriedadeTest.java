package com.bcopstein.voos.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bcopstein.voos.domain.exception.AcessoNegadoException;
import com.bcopstein.voos.domain.exception.DadosInvalidosException;
import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;
import com.bcopstein.voos.domain.model.rede.Aeroporto;
import java.util.List;
import org.junit.jupiter.api.Test;

class RedeEPropriedadeTest {

    @Test
    void vagasSaoIdentificadasPorNumero() {
        Aeroporto sem3 = new Aeroporto("SSA", "Salvador", List.of(1, 2, 4, 10));
        assertTrue(sem3.possuiVaga(4));
        assertFalse(sem3.possuiVaga(3));
        assertEquals(List.of(1, 2, 4, 10), sem3.getVagas());
        assertEquals("[1, 2, 4, 10]", sem3.descreverVagas());
        assertEquals("de 1 a 26", Fixtures.CWB.descreverVagas());
        assertEquals(26, Fixtures.CWB.getQuantidadeVagas());
        assertThrows(DadosInvalidosException.class, () -> new Aeroporto("X", "X", List.of(0)));
    }

    @Test
    void somenteOCriadorPassaNaVerificacao() {
        PlanoDeVoo plano = Fixtures.plano(Fixtures.PASSAGEIROS, Fixtures.POA, Fixtures.FLN, Fixtures.REF_08H, List.of());
        plano.garantirCriador("demo");
        assertThrows(AcessoNegadoException.class, () -> plano.garantirCriador("outro"));
        assertThrows(AcessoNegadoException.class, () -> plano.garantirCriador(null));
    }

    @Test
    void aprovarRegistraOInstante() {
        PlanoDeVoo plano = Fixtures.plano(Fixtures.PASSAGEIROS, Fixtures.POA, Fixtures.FLN, Fixtures.REF_08H, List.of());
        assertTrue(plano.getAprovadoEm().isEmpty());
        plano.aprovar(Fixtures.REF_08H.minusDays(1));
        assertEquals(Fixtures.REF_08H.minusDays(1), plano.getAprovadoEm().orElseThrow());
    }

    @Test
    void criarExigeCriador() {
        assertThrows(DadosInvalidosException.class, () -> PlanoDeVoo.criar(" ", Fixtures.PILOTO, Fixtures.PASSAGEIROS,
                Fixtures.POA, Fixtures.FLN, Fixtures.REF_08H));
    }
}
