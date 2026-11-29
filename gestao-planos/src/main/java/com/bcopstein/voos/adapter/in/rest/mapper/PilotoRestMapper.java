package com.bcopstein.voos.adapter.in.rest.mapper;

import com.bcopstein.voos.adapter.in.rest.dto.PilotoResponse;
import com.bcopstein.voos.domain.model.piloto.Piloto;

public final class PilotoRestMapper {
    private PilotoRestMapper() {}

    public static PilotoResponse toResponse(Piloto p) {
        return new PilotoResponse(p.getId(), p.getNome());
    }
}
