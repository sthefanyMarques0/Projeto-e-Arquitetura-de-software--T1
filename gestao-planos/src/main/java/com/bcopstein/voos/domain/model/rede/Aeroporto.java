package com.bcopstein.voos.domain.model.rede;

import com.bcopstein.voos.domain.exception.DadosInvalidosException;
import java.util.Collection;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;

/**
 * Aeroporto e suas vagas cadastradas. Cada vaga tem um número que a identifica.
 * O cadastro (existência das vagas) é diferente da ocupação (reservas por slot), que fica na gestão dos planos.
 */
public class Aeroporto {
    private final String codigo;
    private final String nome;
    private final SortedSet<Integer> vagas;

    /** Aeroporto com as vagas numeradas de 1 até a quantidade informada. */
    public Aeroporto(String codigo, String nome, int quantidadeVagas) {
        this(codigo, nome, numeradas(quantidadeVagas));
    }

    /** Aeroporto com as vagas identificadas pelos números informados. */
    public Aeroporto(String codigo, String nome, Collection<Integer> vagas) {
        if (codigo == null || codigo.isBlank()) {
            throw new DadosInvalidosException("Aeroporto deve ter código.");
        }
        if (vagas == null || vagas.stream().anyMatch(v -> v == null || v < 1)) {
            throw new DadosInvalidosException("As vagas devem ser identificadas por números positivos.");
        }
        this.codigo = codigo;
        this.nome = nome;
        this.vagas = new TreeSet<>(vagas);
    }

    private static List<Integer> numeradas(int quantidade) {
        if (quantidade < 0) {
            throw new DadosInvalidosException("Quantidade de vagas não pode ser negativa.");
        }
        return IntStream.rangeClosed(1, quantidade).boxed().toList();
    }

    public boolean possuiVaga(int numero) {
        return vagas.contains(numero);
    }

    /** Descrição curta para mensagens: "de 1 a 26" quando a numeração é contínua; senão, a lista. */
    public String descreverVagas() {
        if (vagas.isEmpty()) {
            return "nenhuma vaga cadastrada";
        }
        boolean continua = vagas.first() == 1 && vagas.last() == vagas.size();
        return continua ? "de 1 a " + vagas.last() : vagas.toString();
    }

    public String getCodigo() { return codigo; }

    public String getNome() { return nome; }

    /** Números das vagas cadastradas, em ordem crescente. */
    public List<Integer> getVagas() { return List.copyOf(vagas); }

    public int getQuantidadeVagas() { return vagas.size(); }
}
