package com.bcopstein.registro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bcopstein.registro.adapter.in.mensageria.ConsumidorPlanosAprovados;
import com.bcopstein.registro.application.port.in.ConsultarRegistros;
import com.bcopstein.registro.domain.RegistroAprovacao;
import com.bcopstein.registro.domain.RegistroNaoEncontradoException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Consumo idempotente, cópia integral do conteúdo e rejeição de mensagens fora do contrato (sem RabbitMQ). */
@SpringBootTest
@Transactional
class ConsumidorPlanosAprovadosTest {
    static final String EVENTO = "4f1b2c3d-0000-3000-8000-000000000007";

    static String mensagem(String eventoId, long planoId, int versao) {
        return """
                {"eventoId":"%s","versaoContrato":%d,"planoId":%d,"aprovadoEm":"2027-01-14T12:00:00","criador":"demo",
                 "piloto":{"id":104,"nome":"Cmte. Daniel Oliveira"},
                 "aeronave":{"prefixo":"PP-GLO","categoria":"COMERCIAL_PASSAGEIROS","velocidadeCruzeiroKmH":840,
                             "autonomiaNominalKm":3800,"companhiaAerea":"GOL","empresaManutencao":null,
                             "capacidadeMaximaPassageiros":186,"capacidadeMaximaToneladas":null},
                 "origem":"GRU","destino":"CWB","partidaPrevista":"2027-01-15T16:00:00",
                 "chegadaPrevistaDestino":"2027-01-15T16:25:43",
                 "trechos":[{"ordem":1,"aeroviaId":"R7","origem":"GRU","destino":"CWB","distanciaKm":360,"altitude":31000,
                             "entradaPrevista":"2027-01-15T16:00:00","chegadaPrevista":"2027-01-15T16:25:43",
                             "tipoPassagem":"POUSO","vagaPretendida":10,"permanenciaMinutos":30}]}
                """.formatted(eventoId, versao, planoId);
    }

    static Message amqp(String json) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        return new Message(json.getBytes(StandardCharsets.UTF_8), props);
    }

    @Autowired ConsumidorPlanosAprovados consumidor;
    @Autowired ConsultarRegistros consultar;

    @Test
    void registraACopiaDaAprovacao() {
        String json = mensagem(EVENTO, 7, 1);
        consumidor.receber(amqp(json));

        RegistroAprovacao r = consultar.porPlano(7L);
        assertEquals(EVENTO, r.eventoId());
        assertEquals("GRU", r.origem());
        assertEquals(1, r.quantidadeTrechos());
        assertEquals("PP-GLO", r.prefixoAeronave());
        assertEquals(json, r.conteudo());
    }

    @Test
    void mensagemRepetidaNaoDuplicaORegistro() {
        long antes = consumidor.duplicadasIgnoradas();
        consumidor.receber(amqp(mensagem(EVENTO, 7, 1)));
        consumidor.receber(amqp(mensagem(EVENTO, 7, 1)));
        assertEquals(1, consultar.contar());
        assertEquals(antes + 1, consumidor.duplicadasIgnoradas());
    }

    @Test
    void outraMensagemDoMesmoPlanoTambemNaoDuplica() {
        consumidor.receber(amqp(mensagem(EVENTO, 7, 1)));
        consumidor.receber(amqp(mensagem("99999999-0000-3000-8000-000000000007", 7, 1)));
        assertEquals(1, consultar.contar());
    }

    @Test
    void mensagemForaDoContratoVaiParaAFilaDeFalhas() {
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumidor.receber(amqp(mensagem(EVENTO, 7, 2))));
        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumidor.receber(amqp("{isto nao e json")));
        assertEquals(0, consultar.contar());
    }

    @Test
    void consultaDePlanoSemRegistro() {
        RegistroNaoEncontradoException e = assertThrows(RegistroNaoEncontradoException.class, () -> consultar.porPlano(42L));
        assertTrue(e.getMessage().contains("42"));
    }
}
