package com.bcopstein.cadastro.adapter.in.rest;

import com.bcopstein.cadastro.adapter.in.rest.dto.AeroportoRequest;
import com.bcopstein.cadastro.adapter.in.rest.dto.AeroportoResponse;
import com.bcopstein.cadastro.adapter.in.rest.dto.AeroviaRequest;
import com.bcopstein.cadastro.adapter.in.rest.dto.AeroviaResponse;
import com.bcopstein.cadastro.adapter.in.rest.dto.VagasResponse;
import com.bcopstein.cadastro.application.port.in.CadastroRedeAerea;
import com.bcopstein.cadastro.application.port.in.ConsultaRedeAerea;
import com.bcopstein.cadastro.domain.Aeroporto;
import com.bcopstein.cadastro.domain.Aerovia;
import com.bcopstein.cadastro.domain.DadosInvalidosException;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API do cadastro da rede aérea (contrato em docs/api/cadastro-rede.openapi.yaml).
 * Caminhos próprios do serviço (/aeroportos, /aerovias), independentes da gestão; o gateway os publica
 * como /api/aeroportos e /api/aerovias.
 */
@RestController
public class RedeAereaController {
    private final CadastroRedeAerea cadastro;
    private final ConsultaRedeAerea consulta;

    public RedeAereaController(CadastroRedeAerea cadastro, ConsultaRedeAerea consulta) {
        this.cadastro = cadastro;
        this.consulta = consulta;
    }

    @GetMapping("/aeroportos")
    public List<AeroportoResponse> aeroportos() {
        return consulta.aeroportos().stream().map(RedeAereaController::toResponse).toList();
    }

    @GetMapping("/aeroportos/{codigo}")
    public AeroportoResponse aeroporto(@PathVariable String codigo) {
        return toResponse(consulta.aeroporto(codigo));
    }

    @GetMapping("/aeroportos/{codigo}/vagas")
    public VagasResponse vagas(@PathVariable String codigo) {
        Aeroporto a = consulta.aeroporto(codigo);
        return new VagasResponse(a.getCodigo(), a.getQuantidadeVagas(), a.getVagas());
    }

    @PostMapping("/aeroportos")
    public ResponseEntity<AeroportoResponse> cadastrarAeroporto(@Valid @RequestBody AeroportoRequest r) {
        if ((r.vagas() == null) == (r.quantidadeVagas() == null)) {
            throw new DadosInvalidosException("Informe as vagas por número (vagas) ou a quantidade (quantidadeVagas), "
                    + "não os dois.");
        }
        List<Integer> vagas = r.vagas() != null ? r.vagas() : Aeroporto.vagasNumeradas(r.quantidadeVagas());
        Aeroporto a = cadastro.cadastrarAeroporto(r.codigo(), r.nome(), vagas);
        return ResponseEntity.created(URI.create("/aeroportos/" + a.getCodigo())).body(toResponse(a));
    }

    /** Lista aerovias; filtros opcionais por origem e/ou destino. */
    @GetMapping("/aerovias")
    public List<AeroviaResponse> aerovias(@RequestParam(required = false) String origem,
                                          @RequestParam(required = false) String destino) {
        return consulta.aerovias(origem, destino).stream().map(RedeAereaController::toResponse).toList();
    }

    @GetMapping("/aerovias/{id}")
    public AeroviaResponse aerovia(@PathVariable String id) {
        return toResponse(consulta.aerovia(id));
    }

    @PostMapping("/aerovias")
    public ResponseEntity<AeroviaResponse> cadastrarAerovia(@Valid @RequestBody AeroviaRequest r) {
        Aerovia a = cadastro.cadastrarAerovia(r.id(), r.origem(), r.destino(), r.distanciaKm());
        return ResponseEntity.created(URI.create("/aerovias/" + a.getId())).body(toResponse(a));
    }

    private static AeroportoResponse toResponse(Aeroporto a) {
        return new AeroportoResponse(a.getCodigo(), a.getNome(), a.getQuantidadeVagas(), a.getVagas());
    }

    private static AeroviaResponse toResponse(Aerovia a) {
        return new AeroviaResponse(a.getId(), a.getOrigem(), a.getDestino(), a.getDistanciaKm());
    }
}
