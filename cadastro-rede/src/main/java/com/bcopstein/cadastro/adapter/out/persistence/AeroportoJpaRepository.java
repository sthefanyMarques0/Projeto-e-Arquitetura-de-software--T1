package com.bcopstein.cadastro.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AeroportoJpaRepository extends JpaRepository<AeroportoEntity, String> {
    List<AeroportoEntity> findAllByOrderByCodigoAsc();
}
