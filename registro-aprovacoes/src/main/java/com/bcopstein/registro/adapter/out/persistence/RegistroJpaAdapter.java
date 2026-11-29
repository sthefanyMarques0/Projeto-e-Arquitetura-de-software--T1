package com.bcopstein.registro.adapter.out.persistence;

import com.bcopstein.registro.application.port.out.RegistroRepositorio;
import com.bcopstein.registro.domain.RegistroAprovacao;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

/** Banco próprio do registro (H2 em arquivo). Não consulta a gestão nem o cadastro. */
@Repository
public class RegistroJpaAdapter implements RegistroRepositorio {
    private final RegistroJpaRepository repository;

    public RegistroJpaAdapter(RegistroJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existeEvento(String eventoId) {
        return repository.existsById(eventoId);
    }

    @Override
    public boolean existePlano(Long planoId) {
        return repository.existsByPlanoId(planoId);
    }

    @Override
    public void incluir(RegistroAprovacao r) {
        repository.saveAndFlush(new RegistroEntity(r.eventoId(), r.versaoContrato(), r.planoId(), r.aprovadoEm(),
                r.criador(), r.pilotoId(), r.pilotoNome(), r.prefixoAeronave(), r.categoriaAeronave(), r.origem(),
                r.destino(), r.partidaPrevista(), r.chegadaPrevistaDestino(), r.quantidadeTrechos(), r.conteudo(),
                r.recebidoEm()));
    }

    @Override
    public List<RegistroAprovacao> listar() {
        return repository.findAllByOrderByPlanoIdAsc().stream().map(RegistroJpaAdapter::toDomain).toList();
    }

    @Override
    public Optional<RegistroAprovacao> porPlano(Long planoId) {
        return repository.findByPlanoId(planoId).map(RegistroJpaAdapter::toDomain);
    }

    @Override
    public long contar() {
        return repository.count();
    }

    private static RegistroAprovacao toDomain(RegistroEntity e) {
        return new RegistroAprovacao(e.getEventoId(), e.getVersaoContrato(), e.getPlanoId(), e.getAprovadoEm(),
                e.getCriador(), e.getPilotoId(), e.getPilotoNome(), e.getPrefixoAeronave(), e.getCategoriaAeronave(),
                e.getOrigem(), e.getDestino(), e.getPartidaPrevista(), e.getChegadaPrevistaDestino(),
                e.getQuantidadeTrechos(), e.getConteudo(), e.getRecebidoEm());
    }
}
