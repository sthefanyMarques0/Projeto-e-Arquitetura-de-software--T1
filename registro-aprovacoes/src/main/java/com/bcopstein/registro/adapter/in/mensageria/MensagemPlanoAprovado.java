package com.bcopstein.registro.adapter.in.mensageria;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contrato de transporte da mensagem "plano aprovado" (versão 1), lido pelo consumidor.
 * Definido aqui, sem depender das classes da gestão: os dois lados seguem docs/api/mensagem-plano-aprovado.md.
 * Campos desconhecidos são ignorados (evolução compatível do contrato).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MensagemPlanoAprovado(
        String eventoId,
        Integer versaoContrato,
        Long planoId,
        LocalDateTime aprovadoEm,
        String criador,
        Piloto piloto,
        Aeronave aeronave,
        String origem,
        String destino,
        LocalDateTime partidaPrevista,
        LocalDateTime chegadaPrevistaDestino,
        List<Trecho> trechos) {

    public static final int VERSAO_SUPORTADA = 1;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Piloto(Long id, String nome) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Aeronave(String prefixo, String categoria, BigDecimal velocidadeCruzeiroKmH,
                           BigDecimal autonomiaNominalKm, String companhiaAerea, String empresaManutencao,
                           Integer capacidadeMaximaPassageiros, BigDecimal capacidadeMaximaToneladas) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Trecho(Integer ordem, String aeroviaId, String origem, String destino, BigDecimal distanciaKm,
                         Integer altitude, LocalDateTime entradaPrevista, LocalDateTime chegadaPrevista,
                         String tipoPassagem, Integer vagaPretendida, Integer permanenciaMinutos) {}
}
