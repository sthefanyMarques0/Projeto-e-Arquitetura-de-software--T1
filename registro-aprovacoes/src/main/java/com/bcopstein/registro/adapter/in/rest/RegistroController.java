package com.bcopstein.registro.adapter.in.rest;

import com.bcopstein.registro.adapter.in.mensageria.ConsumidorPlanosAprovados;
import com.bcopstein.registro.adapter.in.mensageria.FilaDeFalhas;
import com.bcopstein.registro.adapter.in.mensageria.TopologiaMensageria;
import com.bcopstein.registro.adapter.in.rest.dto.DiagnosticoResponse;
import com.bcopstein.registro.adapter.in.rest.dto.ErroResponse;
import com.bcopstein.registro.adapter.in.rest.dto.RegistroCompletoResponse;
import com.bcopstein.registro.adapter.in.rest.dto.RegistroResumoResponse;
import com.bcopstein.registro.application.port.in.ConsultarRegistros;
import com.bcopstein.registro.domain.RegistroAprovacao;
import com.bcopstein.registro.domain.RegistroNaoEncontradoException;
import java.util.List;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Consulta do registro histórico (contrato em docs/api/registro-aprovacoes.openapi.yaml).
 * Pelo gateway: /api/registros/**.
 */
@RestController
@RequestMapping("/registros")
public class RegistroController {
    private final ConsultarRegistros consultar;
    private final ConsumidorPlanosAprovados consumidor;
    private final FilaDeFalhas filas;
    private final RabbitListenerEndpointRegistry listeners;

    public RegistroController(ConsultarRegistros consultar, ConsumidorPlanosAprovados consumidor, FilaDeFalhas filas,
                              RabbitListenerEndpointRegistry listeners) {
        this.consultar = consultar;
        this.consumidor = consumidor;
        this.filas = filas;
        this.listeners = listeners;
    }

    @GetMapping
    public List<RegistroResumoResponse> listar() {
        return consultar.listar().stream().map(RegistroController::resumo).toList();
    }

    @GetMapping("/planos/{planoId}")
    public RegistroCompletoResponse porPlano(@PathVariable Long planoId) {
        RegistroAprovacao r = consultar.porPlano(planoId);
        return new RegistroCompletoResponse(r.eventoId(), r.planoId(), r.versaoContrato(), r.recebidoEm(), r.conteudo());
    }

    @GetMapping("/diagnostico")
    public DiagnosticoResponse diagnostico() {
        var container = listeners.getListenerContainer("consumidorPlanosAprovados");
        return new DiagnosticoResponse(consultar.contar(), consumidor.registradasDesdeAInicializacao(),
                consumidor.duplicadasIgnoradas(), filas.mensagensNaFila(TopologiaMensageria.FILA_REGISTRO),
                filas.mensagensNaFila(TopologiaMensageria.FILA_FALHAS), container != null && container.isRunning());
    }

    /** Recuperação: devolve as mensagens da fila de falhas para a fila principal, para nova tentativa. */
    @PostMapping("/falhas/reprocessamento")
    public String reprocessarFalhas() {
        return "Mensagens devolvidas para a fila principal: " + filas.reprocessar() + ".";
    }

    @ExceptionHandler(RegistroNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> naoEncontrado(RegistroNaoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErroResponse(404, HttpStatus.NOT_FOUND.getReasonPhrase(), e.getMessage()));
    }

    private static RegistroResumoResponse resumo(RegistroAprovacao r) {
        return new RegistroResumoResponse(r.eventoId(), r.planoId(), r.aprovadoEm(), r.criador(), r.pilotoNome(),
                r.prefixoAeronave(), r.origem(), r.destino(), r.partidaPrevista(), r.quantidadeTrechos(), r.recebidoEm());
    }
}
