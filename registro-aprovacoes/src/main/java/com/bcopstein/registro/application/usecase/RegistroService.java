package com.bcopstein.registro.application.usecase;

import com.bcopstein.registro.application.port.in.ConsultarRegistros;
import com.bcopstein.registro.application.port.in.RegistrarAprovacao;
import com.bcopstein.registro.application.port.out.RegistroRepositorio;
import com.bcopstein.registro.domain.RegistroAprovacao;
import com.bcopstein.registro.domain.RegistroNaoEncontradoException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistroService implements RegistrarAprovacao, ConsultarRegistros {
    private final RegistroRepositorio repositorio;

    public RegistroService(RegistroRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional
    public Resultado registrar(RegistroAprovacao registro) {
        if (repositorio.existeEvento(registro.eventoId()) || repositorio.existePlano(registro.planoId())) {
            return Resultado.DUPLICADO;
        }
        repositorio.incluir(registro);
        return Resultado.REGISTRADO;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroAprovacao> listar() {
        return repositorio.listar();
    }

    @Override
    @Transactional(readOnly = true)
    public RegistroAprovacao porPlano(Long planoId) {
        return repositorio.porPlano(planoId).orElseThrow(() -> new RegistroNaoEncontradoException(
                "Não há aprovação registrada para o plano " + planoId + " (ainda não aprovado ou mensagem ainda não processada)."));
    }

    @Override
    @Transactional(readOnly = true)
    public long contar() {
        return repositorio.contar();
    }
}
