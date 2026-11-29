package com.bcopstein.cadastro.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Inclusão de aeroporto. Informe as vagas por número ({@code vagas}: [1, 2, 5]) ou só a quantidade
 * ({@code quantidadeVagas}: 30, gera as vagas 1..30).
 */
public record AeroportoRequest(
        @NotBlank @Size(max = 10) String codigo,
        @NotBlank String nome,
        List<Integer> vagas,
        @PositiveOrZero Integer quantidadeVagas) {}
