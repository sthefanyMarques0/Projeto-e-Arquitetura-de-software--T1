package com.bcopstein.cadastro.application.usecase;

import com.bcopstein.cadastro.application.port.in.CadastroRedeAerea;
import com.bcopstein.cadastro.application.port.in.ConsultaRedeAerea;
import com.bcopstein.cadastro.application.port.out.AeroportoRepositorio;
import com.bcopstein.cadastro.application.port.out.AeroviaRepositorio;
import com.bcopstein.cadastro.domain.Aeroporto;
import com.bcopstein.cadastro.domain.Aerovia;
import com.bcopstein.cadastro.domain.RecursoDuplicadoException;
import com.bcopstein.cadastro.domain.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso do cadastro. A inclusão de aerovia verifica os aeroportos no próprio serviço.
 * Registros existentes nunca são substituídos: aeroportos e aerovias são imutáveis depois de cadastrados.
 */
@Service
public class RedeAereaService implements CadastroRedeAerea, ConsultaRedeAerea {
    private final AeroportoRepositorio aeroportos;
    private final AeroviaRepositorio aerovias;

    public RedeAereaService(AeroportoRepositorio aeroportos, AeroviaRepositorio aerovias) {
        this.aeroportos = aeroportos;
        this.aerovias = aerovias;
    }

    @Override
    @Transactional
    public Aeroporto cadastrarAeroporto(String codigo, String nome, List<Integer> vagas) {
        Aeroporto aeroporto = new Aeroporto(codigo, nome, vagas);
        if (aeroportos.existe(aeroporto.getCodigo())) {
            throw new RecursoDuplicadoException("Já existe aeroporto com código " + aeroporto.getCodigo()
                    + ". Cadastros existentes não são substituídos.");
        }
        return aeroportos.incluir(aeroporto);
    }

    @Override
    @Transactional
    public Aerovia cadastrarAerovia(String id, String origem, String destino, BigDecimal distanciaKm) {
        Aerovia aerovia = new Aerovia(id, origem, destino, distanciaKm);
        if (aerovias.existe(aerovia.getId())) {
            throw new RecursoDuplicadoException("Já existe aerovia com identificador " + aerovia.getId()
                    + ". Aerovias não podem ser alteradas nem substituídas.");
        }
        aeroporto(aerovia.getOrigem());
        aeroporto(aerovia.getDestino());
        return aerovias.incluir(aerovia);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Aeroporto> aeroportos() {
        return aeroportos.listar();
    }

    @Override
    @Transactional(readOnly = true)
    public Aeroporto aeroporto(String codigo) {
        return aeroportos.buscar(normalizar(codigo))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aeroporto " + codigo + " não encontrado."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Aerovia> aerovias(String origem, String destino) {
        return aerovias.listar(normalizar(origem), normalizar(destino));
    }

    @Override
    @Transactional(readOnly = true)
    public Aerovia aerovia(String id) {
        return aerovias.buscar(normalizar(id))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aerovia " + id + " não encontrada."));
    }

    private static String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim().toUpperCase();
    }
}
