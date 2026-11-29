package com.bcopstein.voos.adapter.out.rede;

import com.bcopstein.voos.application.exception.RedeAereaIndisponivelException;
import com.bcopstein.voos.application.port.out.RedeAereaPort;
import com.bcopstein.voos.domain.model.rede.Aeroporto;
import com.bcopstein.voos.domain.model.rede.Aerovia;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Etapa 3: obtém aeroportos, vagas e aerovias do microsserviço de cadastro por HTTP síncrono (JSON).
 * Todos os detalhes da integração ficam aqui: caminhos, DTOs de transporte e tratamento de falhas.
 * <ul>
 *   <li>404 do cadastro: o recurso não existe ({@code Optional.empty()});</li>
 *   <li>falha de conexão, tempo esgotado, nenhuma instância no Eureka ou outra resposta de erro:
 *       {@link RedeAereaIndisponivelException} (503 na API da gestão).</li>
 * </ul>
 * O endereço é o nome lógico "cadastro-rede", resolvido pelo Eureka com balanceamento (RestClient @LoadBalanced).
 */
@Component
public class RedeAereaHttpAdapter implements RedeAereaPort {
    private final RestClient cadastro;

    public RedeAereaHttpAdapter(@Qualifier(RedeAereaHttpConfig.CLIENTE_CADASTRO) RestClient cadastro) {
        this.cadastro = cadastro;
    }

    /** Contrato de transporte: GET /aeroportos/{codigo}. */
    record AeroportoDto(String codigo, String nome, Integer quantidadeVagas, List<Integer> vagas) {}

    /** Contrato de transporte: GET /aerovias/{id}. */
    record AeroviaDto(String id, String origem, String destino, BigDecimal distanciaKm) {}

    @Override
    public Optional<Aeroporto> buscarAeroporto(String codigo) {
        return buscar("/aeroportos/{codigo}", codigo, AeroportoDto.class, "aeroporto")
                .map(dto -> new Aeroporto(dto.codigo(), dto.nome(), dto.vagas() == null ? List.of() : dto.vagas()));
    }

    @Override
    public Optional<Aerovia> buscarAerovia(String id) {
        return buscar("/aerovias/{id}", id, AeroviaDto.class, "aerovia")
                .map(dto -> new Aerovia(dto.id(), exigirAeroporto(dto.origem(), id), exigirAeroporto(dto.destino(), id),
                        dto.distanciaKm()));
    }

    private Aeroporto exigirAeroporto(String codigo, String aeroviaId) {
        return buscarAeroporto(codigo).orElseThrow(() -> new RedeAereaIndisponivelException(
                "Cadastro da rede aérea inconsistente: a aerovia " + aeroviaId + " referencia o aeroporto " + codigo
                        + ", que não foi encontrado.", null));
    }

    private <T> Optional<T> buscar(String caminho, String identificador, Class<T> tipo, String recurso) {
        try {
            return Optional.ofNullable(cadastro.get().uri(caminho, identificador).retrieve().body(tipo));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException | IllegalStateException e) {
            // IllegalStateException: o balanceador não encontrou instância registrada no Eureka.
            throw new RedeAereaIndisponivelException("Não foi possível obter o " + recurso + " " + identificador
                    + " do cadastro da rede aérea (serviço indisponível ou sem resposta): " + e.getMessage(), e);
        }
    }
}
