package com.bcopstein.cadastro.adapter.in.rest.dto;

import java.util.List;

/** Vagas cadastradas (existência). A ocupação por slot é controlada pela gestão dos planos. */
public record VagasResponse(String aeroporto, int quantidade, List<Integer> vagas) {}
