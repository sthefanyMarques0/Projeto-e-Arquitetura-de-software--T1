package com.bcopstein.registro.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

public record RegistroResumoResponse(
        String eventoId,
        Long planoId,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime aprovadoEm,
        String criador,
        String pilotoNome,
        String prefixoAeronave,
        String origem,
        String destino,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime partidaPrevista,
        int quantidadeTrechos,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime recebidoEm) {}
