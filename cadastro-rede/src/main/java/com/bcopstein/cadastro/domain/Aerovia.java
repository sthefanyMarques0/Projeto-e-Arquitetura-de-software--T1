package com.bcopstein.cadastro.domain;

import java.math.BigDecimal;

/** Ligação orientada entre dois aeroportos cadastrados. Imutável depois de cadastrada. */
public class Aerovia {
    private final String id;
    private final String origem;
    private final String destino;
    private final BigDecimal distanciaKm;

    public Aerovia(String id, String origem, String destino, BigDecimal distanciaKm) {
        if (id == null || id.isBlank() || origem == null || origem.isBlank() || destino == null || destino.isBlank()) {
            throw new DadosInvalidosException("Aerovia deve ter identificador, origem e destino.");
        }
        if (origem.trim().equalsIgnoreCase(destino.trim())) {
            throw new DadosInvalidosException("Origem e destino da aerovia devem ser diferentes.");
        }
        if (distanciaKm == null || distanciaKm.signum() <= 0) {
            throw new DadosInvalidosException("Distância da aerovia deve ser positiva.");
        }
        this.id = id.trim().toUpperCase();
        this.origem = origem.trim().toUpperCase();
        this.destino = destino.trim().toUpperCase();
        this.distanciaKm = distanciaKm;
    }

    public String getId() { return id; }

    public String getOrigem() { return origem; }

    public String getDestino() { return destino; }

    public BigDecimal getDistanciaKm() { return distanciaKm; }
}
