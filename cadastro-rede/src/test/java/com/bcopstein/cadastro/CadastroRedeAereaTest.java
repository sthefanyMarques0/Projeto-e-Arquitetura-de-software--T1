package com.bcopstein.cadastro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.bcopstein.cadastro.application.port.in.CadastroRedeAerea;
import com.bcopstein.cadastro.application.port.in.ConsultaRedeAerea;
import com.bcopstein.cadastro.domain.Aerovia;
import com.bcopstein.cadastro.domain.DadosInvalidosException;
import com.bcopstein.cadastro.domain.RecursoDuplicadoException;
import com.bcopstein.cadastro.domain.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Banco H2 em memória com as migrações reais (carga inicial). Cada teste é desfeito ao final. */
@SpringBootTest
@Transactional
class CadastroRedeAereaTest {
    @Autowired CadastroRedeAerea cadastro;
    @Autowired ConsultaRedeAerea consulta;

    @Test
    void cargaInicialIgualAImplementacaoAnterior() {
        assertEquals(4, consulta.aeroportos().size());
        assertEquals(8, consulta.aerovias(null, null).size());
        assertEquals(41, consulta.aeroporto("POA").getQuantidadeVagas());
        assertEquals(115, consulta.aeroporto("GRU").getVagas().get(114));
        assertEquals(0, new BigDecimal("363").compareTo(consulta.aerovia("R1").getDistanciaKm()));
    }

    @Test
    void incluiAeroportoComVagasIdentificadasEAeroviaParaEle() {
        cadastro.cadastrarAeroporto("SSA", "Aeroporto de Salvador", List.of(1, 2, 7));
        cadastro.cadastrarAerovia("R9", "POA", "SSA", new BigDecimal("2340"));

        assertEquals(List.of(1, 2, 7), consulta.aeroporto("SSA").getVagas());
        assertEquals("SSA", consulta.aerovia("R9").getDestino());
        assertEquals(5, consulta.aeroportos().size());
    }

    @Test
    void identificadorRepetidoNaoSubstituiORegistro() {
        assertThrows(RecursoDuplicadoException.class, () -> cadastro.cadastrarAeroporto("POA", "Outro", List.of(1)));
        assertThrows(RecursoDuplicadoException.class,
                () -> cadastro.cadastrarAerovia("R1", "POA", "GRU", new BigDecimal("865")));
        assertEquals("FLN", consulta.aerovia("R1").getDestino());
        assertEquals(41, consulta.aeroporto("POA").getQuantidadeVagas());
    }

    @Test
    void aeroviaExigeAeroportosCadastradosNoProprioServico() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> cadastro.cadastrarAerovia("R9", "POA", "XXX", new BigDecimal("100")));
        assertThrows(DadosInvalidosException.class,
                () -> cadastro.cadastrarAerovia("R9", "POA", "POA", new BigDecimal("100")));
    }

    @Test
    void filtraAeroviasPorOrigemEDestino() {
        assertEquals(List.of("R1", "R2"), consulta.aerovias("POA", null).stream().map(Aerovia::getId).toList());
        assertEquals(List.of("R2"), consulta.aerovias("poa", "GRU").stream().map(Aerovia::getId).toList());
        assertEquals(List.of("R3", "R8"), consulta.aerovias(null, "POA").stream().map(Aerovia::getId).toList());
    }

    @Test
    void inexistenteResultaEmNaoEncontrado() {
        assertThrows(RecursoNaoEncontradoException.class, () -> consulta.aeroporto("XXX"));
        assertThrows(RecursoNaoEncontradoException.class, () -> consulta.aerovia("R99"));
    }
}
