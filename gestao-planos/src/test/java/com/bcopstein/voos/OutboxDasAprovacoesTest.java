package com.bcopstein.voos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bcopstein.voos.adapter.out.mensageria.CanalDePublicacao;
import com.bcopstein.voos.adapter.out.mensageria.FalhaDePublicacaoException;
import com.bcopstein.voos.adapter.out.mensageria.OutboxAprovacaoEntity;
import com.bcopstein.voos.adapter.out.mensageria.OutboxAprovacaoJpaRepository;
import com.bcopstein.voos.adapter.out.mensageria.ProcessadorOutbox;
import com.bcopstein.voos.application.event.MontadorAprovacaoEfetivada;
import com.bcopstein.voos.application.exception.PlanoInvalidoException;
import com.bcopstein.voos.application.port.in.AprovarPlano;
import com.bcopstein.voos.application.port.in.RegistrarAprovacoesExistentes;
import com.bcopstein.voos.application.port.in.ValidarPlano;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

/**
 * Etapa 4: outbox transacional e publicação recuperável (sem RabbitMQ: o canal é simulado).
 * Validação e aprovação malsucedida não geram mensagem; aprovação efetivada grava a intenção de envio
 * na mesma transação; só a confirmação do canal marca PUBLICADA; falhas mantêm a mensagem pendente.
 */
@SpringBootTest
@Transactional
class OutboxDasAprovacoesTest {
    private static final String DEMO = "demo";

    @TestConfiguration
    static class CanalSimulado {
        @Bean
        @Primary
        Canal canal() {
            return new Canal();
        }
    }

    /** Canal que registra o que recebeu e pode simular o broker fora do ar. */
    static class Canal implements CanalDePublicacao {
        final List<String> publicados = new ArrayList<>();
        boolean foraDoAr;

        @Override
        public void publicar(String eventoId, Long planoId, String tipo, int versaoContrato, String json)
                throws FalhaDePublicacaoException {
            if (foraDoAr) {
                throw new FalhaDePublicacaoException("Connection refused (simulado)", null);
            }
            publicados.add(eventoId);
        }
    }

    @Autowired Canal canal;
    @Autowired ProcessadorOutbox processador;
    @Autowired OutboxAprovacaoJpaRepository outbox;
    @Autowired AprovarPlano aprovarPlano;
    @Autowired ValidarPlano validarPlano;
    @Autowired RegistrarAprovacoesExistentes aprovacoesExistentes;

    @BeforeEach
    void limpar() {
        canal.publicados.clear();
        canal.foraDoAr = false;
        outbox.deleteAll();
    }

    @Test
    void validacaoEAprovacaoMalsucedidaNaoGravamIntencaoDeEnvio() {
        validarPlano.validar(DEMO, 7L);
        assertThrows(PlanoInvalidoException.class, () -> aprovarPlano.aprovar(DEMO, 6L));
        assertEquals(0, outbox.count());
    }

    @Test
    void aprovacaoGravaIntencaoDeEnvioNaMesmaTransacao() {
        aprovarPlano.aprovar(DEMO, 7L);
        OutboxAprovacaoEntity item = outbox.findByPlanoId(7L).orElseThrow();
        assertEquals(MontadorAprovacaoEfetivada.eventoIdDoPlano(7L), item.getEventoId());
        assertEquals(OutboxAprovacaoEntity.PENDENTE, item.getSituacao());
        assertEquals(0, item.getTentativas().intValue());
        assertTrue(item.getPayload().contains("\"planoId\":7"), item.getPayload());
        assertTrue(item.getPayload().contains("\"aeroviaId\":\"R7\""), item.getPayload());
    }

    @Test
    void brokerForaDoArMantemPendenteEDepoisPublica() {
        aprovarPlano.aprovar(DEMO, 7L);

        canal.foraDoAr = true;
        assertEquals(0, processador.publicarPendentes());
        OutboxAprovacaoEntity item = outbox.findByPlanoId(7L).orElseThrow();
        assertEquals(OutboxAprovacaoEntity.PENDENTE, item.getSituacao());
        assertEquals(1, item.getTentativas().intValue());
        assertNotNull(item.getUltimoErro());
        assertNull(item.getPublicadoEm());

        canal.foraDoAr = false;
        assertEquals(1, processador.publicarPendentes());
        item = outbox.findByPlanoId(7L).orElseThrow();
        assertEquals(OutboxAprovacaoEntity.PUBLICADA, item.getSituacao());
        assertEquals(2, item.getTentativas().intValue());
        assertNotNull(item.getPublicadoEm());
        assertEquals(List.of(item.getEventoId()), canal.publicados);
    }

    @Test
    void reenvioPublicaAMesmaMensagem() {
        aprovarPlano.aprovar(DEMO, 7L);
        processador.publicarPendentes();
        processador.reenviar(7L);
        processador.publicarPendentes();
        String evento = MontadorAprovacaoEfetivada.eventoIdDoPlano(7L);
        assertEquals(List.of(evento, evento), canal.publicados);
    }

    @Test
    void aprovacoesDaCargaInicialEntramNoFluxoUmaUnicaVez() {
        // planos 1 a 5 da carga inicial estão aprovados
        assertEquals(5, aprovacoesExistentes.registrar());
        assertEquals(0, aprovacoesExistentes.registrar());
        assertEquals(5, outbox.count());
        assertEquals(MontadorAprovacaoEfetivada.eventoIdDoPlano(1L), outbox.findByPlanoId(1L).orElseThrow().getEventoId());
    }
}
