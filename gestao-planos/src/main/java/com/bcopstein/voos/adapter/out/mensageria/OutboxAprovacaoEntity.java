package com.bcopstein.voos.adapter.out.mensageria;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Intenção de envio de uma aprovação. PENDENTE até o broker confirmar a publicação. */
@Entity
@Table(name = "outbox_aprovacoes")
public class OutboxAprovacaoEntity {
    public static final String PENDENTE = "PENDENTE";
    public static final String PUBLICADA = "PUBLICADA";

    @Id
    @Column(name = "evento_id")
    private String eventoId;

    @Column(name = "plano_id", nullable = false)
    private Long planoId;

    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "versao_contrato", nullable = false)
    private Integer versaoContrato;

    @Lob
    @Column(name = "payload", nullable = false)
    private String payload;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    @Column(name = "situacao", nullable = false)
    private String situacao;

    @Column(name = "tentativas", nullable = false)
    private Integer tentativas;

    @Column(name = "ultima_tentativa_em")
    private LocalDateTime ultimaTentativaEm;

    @Column(name = "publicado_em")
    private LocalDateTime publicadoEm;

    @Column(name = "ultimo_erro")
    private String ultimoErro;

    protected OutboxAprovacaoEntity() {}

    public OutboxAprovacaoEntity(String eventoId, Long planoId, String tipo, int versaoContrato, String payload,
                                 LocalDateTime criadoEm) {
        this.eventoId = eventoId;
        this.planoId = planoId;
        this.tipo = tipo;
        this.versaoContrato = versaoContrato;
        this.payload = payload;
        this.criadoEm = criadoEm;
        this.situacao = PENDENTE;
        this.tentativas = 0;
    }

    /** Uma tentativa de envio não é uma publicação: só a confirmação do broker muda a situação. */
    public void registrarTentativa(LocalDateTime instante) {
        this.tentativas = tentativas + 1;
        this.ultimaTentativaEm = instante;
    }

    public void marcarPublicada(LocalDateTime instante) {
        this.situacao = PUBLICADA;
        this.publicadoEm = instante;
        this.ultimoErro = null;
    }

    public void registrarFalha(String erro) {
        this.ultimoErro = erro == null ? null : erro.substring(0, Math.min(erro.length(), 1000));
    }

    /** Volta a publicar a mesma mensagem (mesmo eventoId): demonstra reenvio sem duplicar o registro. */
    public void marcarParaReenvio() {
        this.situacao = PENDENTE;
        this.publicadoEm = null;
    }

    public String getEventoId() { return eventoId; }

    public Long getPlanoId() { return planoId; }

    public String getTipo() { return tipo; }

    public Integer getVersaoContrato() { return versaoContrato; }

    public String getPayload() { return payload; }

    public LocalDateTime getCriadoEm() { return criadoEm; }

    public String getSituacao() { return situacao; }

    public Integer getTentativas() { return tentativas; }

    public LocalDateTime getUltimaTentativaEm() { return ultimaTentativaEm; }

    public LocalDateTime getPublicadoEm() { return publicadoEm; }

    public String getUltimoErro() { return ultimoErro; }
}
