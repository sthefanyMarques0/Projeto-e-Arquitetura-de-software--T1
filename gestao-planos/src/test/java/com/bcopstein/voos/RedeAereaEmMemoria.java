package com.bcopstein.voos;

import com.bcopstein.voos.application.exception.RedeAereaIndisponivelException;
import com.bcopstein.voos.application.port.out.RedeAereaPort;
import com.bcopstein.voos.domain.model.rede.Aeroporto;
import com.bcopstein.voos.domain.model.rede.Aerovia;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Rede aérea dos testes da gestão: mesmos dados da carga inicial do microsserviço cadastro-rede,
 * sem HTTP. Pode simular o cadastro indisponível.
 */
public class RedeAereaEmMemoria implements RedeAereaPort {
    private final Map<String, Aeroporto> aeroportos = new LinkedHashMap<>();
    private final Map<String, Aerovia> aerovias = new LinkedHashMap<>();
    private boolean indisponivel;

    public RedeAereaEmMemoria() {
        aeroporto("POA", "Aeroporto Internacional Salgado Filho - Porto Alegre", 41);
        aeroporto("FLN", "Aeroporto Internacional de Florianópolis/Hercílio Luz", 16);
        aeroporto("CWB", "Aeroporto Internacional Afonso Pena - Curitiba", 26);
        aeroporto("GRU", "Aeroporto Internacional de São Paulo/Guarulhos", 115);
        aerovia("R1", "POA", "FLN", 363);
        aerovia("R2", "POA", "GRU", 865);
        aerovia("R3", "GRU", "POA", 865);
        aerovia("R4", "FLN", "CWB", 245);
        aerovia("R5", "CWB", "FLN", 245);
        aerovia("R6", "CWB", "GRU", 360);
        aerovia("R7", "GRU", "CWB", 360);
        aerovia("R8", "FLN", "POA", 363);
    }

    private void aeroporto(String codigo, String nome, int vagas) {
        aeroportos.put(codigo, new Aeroporto(codigo, nome, vagas));
    }

    private void aerovia(String id, String origem, String destino, int km) {
        aerovias.put(id, new Aerovia(id, aeroportos.get(origem), aeroportos.get(destino), new BigDecimal(km)));
    }

    /** Simula o cadastro fora do ar (true) ou de volta (false). */
    public void simularIndisponivel(boolean valor) {
        this.indisponivel = valor;
    }

    @Override
    public Optional<Aeroporto> buscarAeroporto(String codigo) {
        verificar();
        return Optional.ofNullable(aeroportos.get(codigo));
    }

    @Override
    public Optional<Aerovia> buscarAerovia(String id) {
        verificar();
        return Optional.ofNullable(aerovias.get(id));
    }

    private void verificar() {
        if (indisponivel) {
            throw new RedeAereaIndisponivelException("Cadastro da rede aérea indisponível (simulado no teste).", null);
        }
    }
}
