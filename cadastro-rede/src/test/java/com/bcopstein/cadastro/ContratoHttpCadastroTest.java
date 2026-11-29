package com.bcopstein.cadastro;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bcopstein.cadastro.adapter.in.rest.RedeAereaController;
import com.bcopstein.cadastro.adapter.in.rest.TratadorDeErros;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

/** Contrato HTTP usado pela gestão e por clientes independentes: caminhos, campos e códigos de erro. */
@SpringBootTest
@Transactional
class ContratoHttpCadastroTest {
    @Autowired RedeAereaController controller;
    @Autowired TratadorDeErros tratador;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(tratador).build();
    }

    @Test
    void consultaIndividualDeAeroportoEVagas() throws Exception {
        mvc.perform(get("/aeroportos/CWB")).andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("CWB"))
                .andExpect(jsonPath("$.quantidadeVagas").value(26))
                .andExpect(jsonPath("$.vagas.length()").value(26));
        mvc.perform(get("/aeroportos/CWB/vagas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.aeroporto").value("CWB"))
                .andExpect(jsonPath("$.vagas[0]").value(1));
        mvc.perform(get("/aeroportos/XXX")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void consultaDeAerovias() throws Exception {
        mvc.perform(get("/aerovias/R7")).andExpect(status().isOk())
                .andExpect(jsonPath("$.origem").value("GRU"))
                .andExpect(jsonPath("$.destino").value("CWB"))
                .andExpect(jsonPath("$.distanciaKm").value(360.0));
        mvc.perform(get("/aerovias").param("origem", "CWB")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/aerovias/R99")).andExpect(status().isNotFound());
    }

    @Test
    void inclusaoEErros() throws Exception {
        mvc.perform(post("/aeroportos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"SSA\",\"nome\":\"Salvador\",\"quantidadeVagas\":30}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/aeroportos/SSA"))
                .andExpect(jsonPath("$.vagas.length()").value(30));
        mvc.perform(post("/aerovias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"R9\",\"origem\":\"POA\",\"destino\":\"SSA\",\"distanciaKm\":2340}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/aerovias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"R1\",\"origem\":\"POA\",\"destino\":\"GRU\",\"distanciaKm\":865}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/aerovias").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"R10\",\"origem\":\"POA\",\"destino\":\"XXX\",\"distanciaKm\":100}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/aeroportos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"REC\",\"nome\":\"Recife\"}"))
                .andExpect(status().isBadRequest());
    }
}
