package com.bcopstein.registro.adapter.in.rest.dto;

/** Quantidades para observar o consumo. Filas com -1: broker inacessível no momento. */
public record DiagnosticoResponse(
        long registrosGravados,
        long registradosDesdeAInicializacao,
        long duplicadasIgnoradasDesdeAInicializacao,
        long mensagensAguardandoNaFila,
        long mensagensNaFilaDeFalhas,
        boolean consumidorAtivo) {}
