package com.bcopstein.voos.application.port.out;

import com.bcopstein.voos.domain.model.rede.Aeroporto;
import com.bcopstein.voos.domain.model.rede.Aerovia;
import java.util.Optional;

/**
 * Contrato de consulta da rede aérea (aeroportos, vagas cadastradas e aerovias) usado pela gestão dos planos.
 * Isola a origem desses dados: os casos de uso e o domínio não sabem se vêm do banco local ou de outro serviço.
 * <ul>
 *   <li>{@code Optional.empty()}: o recurso não existe na rede aérea;</li>
 *   <li>{@link com.bcopstein.voos.application.exception.RedeAereaIndisponivelException}: não foi possível
 *       obter a informação (falha de comunicação, tempo esgotado ou serviço indisponível).</li>
 * </ul>
 */
public interface RedeAereaPort {
    Optional<Aeroporto> buscarAeroporto(String codigo);

    Optional<Aerovia> buscarAerovia(String id);
}
