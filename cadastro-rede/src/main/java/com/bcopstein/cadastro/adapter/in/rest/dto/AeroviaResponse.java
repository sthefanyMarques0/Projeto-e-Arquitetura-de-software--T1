package com.bcopstein.cadastro.adapter.in.rest.dto;

import java.math.BigDecimal;

public record AeroviaResponse(String id, String origem, String destino, BigDecimal distanciaKm) {}
