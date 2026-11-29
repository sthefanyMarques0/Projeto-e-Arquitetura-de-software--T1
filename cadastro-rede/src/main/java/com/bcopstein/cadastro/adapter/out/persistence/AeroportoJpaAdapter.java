package com.bcopstein.cadastro.adapter.out.persistence;

import com.bcopstein.cadastro.application.port.out.AeroportoRepositorio;
import com.bcopstein.cadastro.domain.Aeroporto;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;
import org.springframework.stereotype.Repository;

/** Banco próprio do cadastro (H2 em arquivo). Nenhuma outra aplicação acessa estas tabelas. */
@Repository
public class AeroportoJpaAdapter implements AeroportoRepositorio {
    private final AeroportoJpaRepository repository;

    public AeroportoJpaAdapter(AeroportoJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Aeroporto> listar() {
        return repository.findAllByOrderByCodigoAsc().stream().map(AeroportoJpaAdapter::toDomain).toList();
    }

    @Override
    public Optional<Aeroporto> buscar(String codigo) {
        return repository.findById(codigo).map(AeroportoJpaAdapter::toDomain);
    }

    @Override
    public boolean existe(String codigo) {
        return repository.existsById(codigo);
    }

    @Override
    public Aeroporto incluir(Aeroporto a) {
        repository.saveAndFlush(new AeroportoEntity(a.getCodigo(), a.getNome(), new TreeSet<>(a.getVagas())));
        return a;
    }

    private static Aeroporto toDomain(AeroportoEntity e) {
        return new Aeroporto(e.getCodigo(), e.getNome(), e.getVagas());
    }
}
