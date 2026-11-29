package com.bcopstein.cadastro.adapter.in.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErroResponse(int status, String erro, String mensagem, List<String> detalhes) {}
