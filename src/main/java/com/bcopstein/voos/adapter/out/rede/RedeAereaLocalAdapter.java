package com.bcopstein.voos.adapter.out.rede;

import com.bcopstein.voos.application.port.out.ConsultaAeroportosPort;
import com.bcopstein.voos.application.port.out.ConsultaAeroviasPort;
import com.bcopstein.voos.application.port.out.RedeAereaPort;
import com.bcopstein.voos.domain.model.rede.Aeroporto;
import com.bcopstein.voos.domain.model.rede.Aerovia;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Etapa 1: atende o contrato {@link RedeAereaPort} com o cadastro local (tabelas aeroportos e aerovias).
 * Na etapa 3 este adaptador é substituído pelo acesso HTTP ao microsserviço de cadastro,
 * sem alterar casos de uso nem domínio.
 */
@Component
public class RedeAereaLocalAdapter implements RedeAereaPort {
    private final ConsultaAeroportosPort aeroportos;
    private final ConsultaAeroviasPort aerovias;

    public RedeAereaLocalAdapter(ConsultaAeroportosPort aeroportos, ConsultaAeroviasPort aerovias) {
        this.aeroportos = aeroportos;
        this.aerovias = aerovias;
    }

    @Override
    public Optional<Aeroporto> buscarAeroporto(String codigo) {
        return aeroportos.buscar(codigo);
    }

    @Override
    public Optional<Aerovia> buscarAerovia(String id) {
        return aerovias.buscar(id);
    }
}
