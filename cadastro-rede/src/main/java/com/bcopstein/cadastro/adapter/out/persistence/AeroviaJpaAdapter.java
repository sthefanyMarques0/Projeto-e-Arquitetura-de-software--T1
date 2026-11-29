package com.bcopstein.cadastro.adapter.out.persistence;

import com.bcopstein.cadastro.application.port.out.AeroviaRepositorio;
import com.bcopstein.cadastro.domain.Aerovia;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class AeroviaJpaAdapter implements AeroviaRepositorio {
    private final AeroviaJpaRepository repository;

    public AeroviaJpaAdapter(AeroviaJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<Aerovia> listar(String origem, String destino) {
        return repository.filtrar(origem, destino).stream().map(AeroviaJpaAdapter::toDomain).toList();
    }

    @Override
    public Optional<Aerovia> buscar(String id) {
        return repository.findById(id).map(AeroviaJpaAdapter::toDomain);
    }

    @Override
    public boolean existe(String id) {
        return repository.existsById(id);
    }

    @Override
    public Aerovia incluir(Aerovia a) {
        repository.saveAndFlush(new AeroviaEntity(a.getId(), a.getOrigem(), a.getDestino(), a.getDistanciaKm()));
        return a;
    }

    private static Aerovia toDomain(AeroviaEntity e) {
        return new Aerovia(e.getId(), e.getOrigemCodigo(), e.getDestinoCodigo(), e.getDistanciaKm());
    }
}
