package com.bcopstein.cadastro.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AeroviaJpaRepository extends JpaRepository<AeroviaEntity, String> {
    @Query("""
            SELECT a FROM AeroviaEntity a
             WHERE (:origem IS NULL OR a.origemCodigo = :origem)
               AND (:destino IS NULL OR a.destinoCodigo = :destino)
             ORDER BY a.id""")
    List<AeroviaEntity> filtrar(@Param("origem") String origem, @Param("destino") String destino);
}
