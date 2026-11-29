package com.bcopstein.cadastro.domain;

import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;

/** Aeroporto e as vagas cadastradas, cada uma identificada por um número positivo. */
public class Aeroporto {
    private final String codigo;
    private final String nome;
    private final SortedSet<Integer> vagas;

    public Aeroporto(String codigo, String nome, Collection<Integer> vagas) {
        if (codigo == null || codigo.isBlank()) {
            throw new DadosInvalidosException("Aeroporto deve ter código.");
        }
        if (nome == null || nome.isBlank()) {
            throw new DadosInvalidosException("Aeroporto deve ter nome.");
        }
        if (vagas == null || vagas.stream().anyMatch(v -> v == null || v < 1)) {
            throw new DadosInvalidosException("As vagas devem ser identificadas por números positivos.");
        }
        if (new TreeSet<>(vagas).size() != vagas.size()) {
            throw new DadosInvalidosException("Há vagas com o mesmo número.");
        }
        this.codigo = codigo.trim().toUpperCase();
        this.nome = nome.trim();
        this.vagas = new TreeSet<>(vagas);
    }

    /** Vagas numeradas de 1 até a quantidade. */
    public static List<Integer> vagasNumeradas(int quantidade) {
        if (quantidade < 0) {
            throw new DadosInvalidosException("Quantidade de vagas não pode ser negativa.");
        }
        return IntStream.rangeClosed(1, quantidade).boxed().toList();
    }

    public String getCodigo() { return codigo; }

    public String getNome() { return nome; }

    public List<Integer> getVagas() { return List.copyOf(vagas); }

    public int getQuantidadeVagas() { return vagas.size(); }
}
