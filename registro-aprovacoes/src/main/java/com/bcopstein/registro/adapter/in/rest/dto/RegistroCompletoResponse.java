package com.bcopstein.registro.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonRawValue;
import java.time.LocalDateTime;

/** Registro com a cópia integral da mensagem recebida em {@code aprovacao} (exatamente o JSON do contrato). */
public record RegistroCompletoResponse(
        String eventoId,
        Long planoId,
        int versaoContrato,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime recebidoEm,
        @JsonRawValue String aprovacao) {}
