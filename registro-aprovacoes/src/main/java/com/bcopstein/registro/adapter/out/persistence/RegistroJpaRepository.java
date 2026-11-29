package com.bcopstein.registro.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroJpaRepository extends JpaRepository<RegistroEntity, String> {
    boolean existsByPlanoId(Long planoId);

    Optional<RegistroEntity> findByPlanoId(Long planoId);

    List<RegistroEntity> findAllByOrderByPlanoIdAsc();
}
