package com.bcopstein.cadastro.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "aerovias")
public class AeroviaEntity {
    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "origem_codigo", nullable = false)
    private String origemCodigo;

    @Column(name = "destino_codigo", nullable = false)
    private String destinoCodigo;

    @Column(name = "distancia_km", nullable = false)
    private BigDecimal distanciaKm;

    protected AeroviaEntity() {}

    public AeroviaEntity(String id, String origemCodigo, String destinoCodigo, BigDecimal distanciaKm) {
        this.id = id;
        this.origemCodigo = origemCodigo;
        this.destinoCodigo = destinoCodigo;
        this.distanciaKm = distanciaKm;
    }

    public String getId() { return id; }

    public String getOrigemCodigo() { return origemCodigo; }

    public String getDestinoCodigo() { return destinoCodigo; }

    public BigDecimal getDistanciaKm() { return distanciaKm; }
}
