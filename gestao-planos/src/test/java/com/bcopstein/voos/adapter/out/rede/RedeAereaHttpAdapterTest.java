package com.bcopstein.voos.adapter.out.rede;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.bcopstein.voos.application.exception.RedeAereaIndisponivelException;
import com.bcopstein.voos.domain.model.rede.Aeroporto;
import com.bcopstein.voos.domain.model.rede.Aerovia;
import java.math.BigDecimal;
import java.net.ConnectException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Contrato HTTP com o cadastro: mapeamento das respostas e distinção entre "não existe" e "indisponível". */
class RedeAereaHttpAdapterTest {
    private MockRestServiceServer cadastro;
    private RedeAereaHttpAdapter adaptador;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://cadastro-rede");
        cadastro = MockRestServiceServer.bindTo(builder).build();
        adaptador = new RedeAereaHttpAdapter(builder.build());
    }

    @Test
    void aeroportoComVagasIdentificadas() {
        cadastro.expect(requestTo("http://cadastro-rede/aeroportos/SSA")).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"codigo":"SSA","nome":"Salvador","quantidadeVagas":3,"vagas":[1,2,5]}""",
                        MediaType.APPLICATION_JSON));
        Aeroporto ssa = adaptador.buscarAeroporto("SSA").orElseThrow();
        assertEquals(List.of(1, 2, 5), ssa.getVagas());
        assertTrue(ssa.possuiVaga(5));
        cadastro.verify();
    }

    @Test
    void aeroviaComSeusAeroportos() {
        cadastro.expect(requestTo("http://cadastro-rede/aerovias/R1")).andRespond(withSuccess("""
                {"id":"R1","origem":"POA","destino":"FLN","distanciaKm":363}""", MediaType.APPLICATION_JSON));
        cadastro.expect(requestTo("http://cadastro-rede/aeroportos/POA")).andRespond(withSuccess("""
                {"codigo":"POA","nome":"Porto Alegre","quantidadeVagas":2,"vagas":[1,2]}""", MediaType.APPLICATION_JSON));
        cadastro.expect(requestTo("http://cadastro-rede/aeroportos/FLN")).andRespond(withSuccess("""
                {"codigo":"FLN","nome":"Florianópolis","quantidadeVagas":1,"vagas":[1]}""", MediaType.APPLICATION_JSON));
        Aerovia r1 = adaptador.buscarAerovia("R1").orElseThrow();
        assertEquals("POA", r1.getOrigem().getCodigo());
        assertEquals("FLN", r1.getDestino().getCodigo());
        assertEquals(0, new BigDecimal("363").compareTo(r1.getDistanciaKm()));
        cadastro.verify();
    }

    @Test
    void naoEncontradoViraVazio() {
        cadastro.expect(requestTo("http://cadastro-rede/aerovias/R99")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertTrue(adaptador.buscarAerovia("R99").isEmpty());
    }

    @Test
    void erroDoServidorViraIndisponivel() {
        cadastro.expect(requestTo("http://cadastro-rede/aeroportos/POA"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        assertThrows(RedeAereaIndisponivelException.class, () -> adaptador.buscarAeroporto("POA"));
    }

    @Test
    void falhaDeConexaoViraIndisponivel() {
        cadastro.expect(requestTo("http://cadastro-rede/aeroportos/POA"))
                .andRespond(withException(new ConnectException("Connection refused")));
        assertThrows(RedeAereaIndisponivelException.class, () -> adaptador.buscarAeroporto("POA"));
    }
}
