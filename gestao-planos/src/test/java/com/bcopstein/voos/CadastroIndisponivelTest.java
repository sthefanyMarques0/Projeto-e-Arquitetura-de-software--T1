package com.bcopstein.voos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.bcopstein.voos.application.exception.RedeAereaIndisponivelException;
import com.bcopstein.voos.application.port.in.AprovarPlano;
import com.bcopstein.voos.application.port.in.ConsultarPlanos;
import com.bcopstein.voos.application.port.in.CriarPlano;
import com.bcopstein.voos.application.port.in.DadosPlanoCommand;
import com.bcopstein.voos.application.port.in.ValidarPlano;
import com.bcopstein.voos.domain.model.plano.SituacaoPlano;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Etapa 3: sem os dados da rede aérea, a gestão não valida nem aprova, e nada é reservado. */
@SpringBootTest
@Transactional
class CadastroIndisponivelTest {
    private static final String DEMO = "demo";

    @Autowired RedeAereaEmMemoria rede;
    @Autowired ValidarPlano validarPlano;
    @Autowired AprovarPlano aprovarPlano;
    @Autowired CriarPlano criarPlano;
    @Autowired ConsultarPlanos consultarPlanos;

    @Test
    void naoValidaNemAprovaSemOCadastro() {
        rede.simularIndisponivel(true);
        try {
            assertThrows(RedeAereaIndisponivelException.class, () -> validarPlano.validar(DEMO, 7L));
            assertThrows(RedeAereaIndisponivelException.class, () -> aprovarPlano.aprovar(DEMO, 7L));
            assertThrows(RedeAereaIndisponivelException.class, () -> criarPlano.criar(DEMO,
                    new DadosPlanoCommand(103L, "PP-GLO", "POA", "GRU", LocalDateTime.of(2027, 1, 15, 18, 0))));
        } finally {
            rede.simularIndisponivel(false);
        }
        assertEquals(SituacaoPlano.EM_EDICAO, consultarPlanos.porId(7L).getSituacao());
        assertEquals(0, consultarPlanos.reservasDoPlano(7L).size());
    }

    @Test
    void comOCadastroDeVoltaOPlanoEhAprovado() {
        rede.simularIndisponivel(true);
        rede.simularIndisponivel(false);
        assertEquals(SituacaoPlano.APROVADO, aprovarPlano.aprovar(DEMO, 7L).getSituacao());
    }
}
