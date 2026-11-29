package com.bcopstein.registro.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "registros_aprovacao")
public class RegistroEntity {
    @Id
    @Column(name = "evento_id")
    private String eventoId;

    @Column(name = "versao_contrato", nullable = false)
    private Integer versaoContrato;

    @Column(name = "plano_id", nullable = false)
    private Long planoId;

    @Column(name = "aprovado_em", nullable = false)
    private LocalDateTime aprovadoEm;

    @Column(name = "criador")
    private String criador;

    @Column(name = "piloto_id")
    private Long pilotoId;

    @Column(name = "piloto_nome")
    private String pilotoNome;

    @Column(name = "prefixo_aeronave")
    private String prefixoAeronave;

    @Column(name = "categoria_aeronave")
    private String categoriaAeronave;

    @Column(name = "origem")
    private String origem;

    @Column(name = "destino")
    private String destino;

    @Column(name = "partida_prevista")
    private LocalDateTime partidaPrevista;

    @Column(name = "chegada_prevista_destino")
    private LocalDateTime chegadaPrevistaDestino;

    @Column(name = "quantidade_trechos", nullable = false)
    private Integer quantidadeTrechos;

    @Lob
    @Column(name = "conteudo", nullable = false)
    private String conteudo;

    @Column(name = "recebido_em", nullable = false)
    private LocalDateTime recebidoEm;

    protected RegistroEntity() {}

    public RegistroEntity(String eventoId, Integer versaoContrato, Long planoId, LocalDateTime aprovadoEm, String criador,
                          Long pilotoId, String pilotoNome, String prefixoAeronave, String categoriaAeronave,
                          String origem, String destino, LocalDateTime partidaPrevista,
                          LocalDateTime chegadaPrevistaDestino, Integer quantidadeTrechos, String conteudo,
                          LocalDateTime recebidoEm) {
        this.eventoId = eventoId;
        this.versaoContrato = versaoContrato;
        this.planoId = planoId;
        this.aprovadoEm = aprovadoEm;
        this.criador = criador;
        this.pilotoId = pilotoId;
        this.pilotoNome = pilotoNome;
        this.prefixoAeronave = prefixoAeronave;
        this.categoriaAeronave = categoriaAeronave;
        this.origem = origem;
        this.destino = destino;
        this.partidaPrevista = partidaPrevista;
        this.chegadaPrevistaDestino = chegadaPrevistaDestino;
        this.quantidadeTrechos = quantidadeTrechos;
        this.conteudo = conteudo;
        this.recebidoEm = recebidoEm;
    }

    public String getEventoId() { return eventoId; }
    public Integer getVersaoContrato() { return versaoContrato; }
    public Long getPlanoId() { return planoId; }
    public LocalDateTime getAprovadoEm() { return aprovadoEm; }
    public String getCriador() { return criador; }
    public Long getPilotoId() { return pilotoId; }
    public String getPilotoNome() { return pilotoNome; }
    public String getPrefixoAeronave() { return prefixoAeronave; }
    public String getCategoriaAeronave() { return categoriaAeronave; }
    public String getOrigem() { return origem; }
    public String getDestino() { return destino; }
    public LocalDateTime getPartidaPrevista() { return partidaPrevista; }
    public LocalDateTime getChegadaPrevistaDestino() { return chegadaPrevistaDestino; }
    public Integer getQuantidadeTrechos() { return quantidadeTrechos; }
    public String getConteudo() { return conteudo; }
    public LocalDateTime getRecebidoEm() { return recebidoEm; }
}
