package com.bcopstein.voos.adapter.out.persistence.mapper;

import com.bcopstein.voos.adapter.out.persistence.entity.PilotoEntity;
import com.bcopstein.voos.domain.model.piloto.Piloto;

public final class PilotoPersistenceMapper {
    private PilotoPersistenceMapper() {}

    public static Piloto toDomain(PilotoEntity entity) {
        return new Piloto(entity.getId(), entity.getNome());
    }

    public static PilotoEntity toEntity(Piloto piloto) {
        return new PilotoEntity(piloto.getId(), piloto.getNome());
    }
}
