package com.bcopstein.voos.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

/** Situação de uma intenção de envio: tentativa (tentativas, ultimaTentativaEm) x publicação confirmada (publicadoEm). */
public record OutboxItemResponse(
        String eventoId,
        Long planoId,
        String situacao,
        int tentativas,
        @JsonFormat(pattern = FormatoDataHora.PADRAO) LocalDateTime criadoEm,
        @JsonFormat(pattern = FormatoDataHora.PADRAO) LocalDateTime ultimaTentativaEm,
        @JsonFormat(pattern = FormatoDataHora.PADRAO) LocalDateTime publicadoEm,
        String ultimoErro) {}
