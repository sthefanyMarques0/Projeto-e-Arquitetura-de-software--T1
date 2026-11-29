package com.bcopstein.voos.adapter.out.mensageria;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OutboxAprovacaoJpaRepository extends JpaRepository<OutboxAprovacaoEntity, String> {
    List<OutboxAprovacaoEntity> findTop50BySituacaoOrderByCriadoEmAsc(String situacao);

    List<OutboxAprovacaoEntity> findAllByOrderByCriadoEmAsc();

    Optional<OutboxAprovacaoEntity> findByPlanoId(Long planoId);

    long countBySituacao(String situacao);

    @Query("SELECT o.planoId FROM OutboxAprovacaoEntity o")
    List<Long> planosRegistrados();
}
