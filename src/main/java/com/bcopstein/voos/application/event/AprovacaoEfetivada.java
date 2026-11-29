package com.bcopstein.voos.application.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Dados de um plano no instante em que sua aprovação foi efetivada.
 * É o conteúdo da mensagem "plano aprovado" (contrato versão {@link #VERSAO_CONTRATO}), documentado em
 * docs/api/mensagem-plano-aprovado.md. Não contém credenciais.
 */
public record AprovacaoEfetivada(
        String eventoId,
        int versaoContrato,
        Long planoId,
        LocalDateTime aprovadoEm,
        String criador,
        PilotoAprovado piloto,
        AeronaveAprovada aeronave,
        String origem,
        String destino,
        LocalDateTime partidaPrevista,
        LocalDateTime chegadaPrevistaDestino,
        List<TrechoAprovado> trechos) {

    public static final int VERSAO_CONTRATO = 1;

    public record PilotoAprovado(Long id, String nome) {}

    public record AeronaveAprovada(String prefixo, String categoria, BigDecimal velocidadeCruzeiroKmH,
                                   BigDecimal autonomiaNominalKm, String companhiaAerea, String empresaManutencao,
                                   Integer capacidadeMaximaPassageiros, BigDecimal capacidadeMaximaToneladas) {}

    public record TrechoAprovado(int ordem, String aeroviaId, String origem, String destino, BigDecimal distanciaKm,
                                 int altitude, LocalDateTime entradaPrevista, LocalDateTime chegadaPrevista,
                                 String tipoPassagem, Integer vagaPretendida, Integer permanenciaMinutos) {}
}
