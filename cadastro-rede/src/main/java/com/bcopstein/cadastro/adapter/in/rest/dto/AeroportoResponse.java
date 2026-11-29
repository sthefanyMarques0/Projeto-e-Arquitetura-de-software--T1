package com.bcopstein.cadastro.adapter.in.rest.dto;

import java.util.List;

public record AeroportoResponse(String codigo, String nome, int quantidadeVagas, List<Integer> vagas) {}
