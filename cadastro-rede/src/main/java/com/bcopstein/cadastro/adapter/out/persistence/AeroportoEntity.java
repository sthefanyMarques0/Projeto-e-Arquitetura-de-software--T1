package com.bcopstein.cadastro.adapter.out.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.Set;
import java.util.TreeSet;

@Entity
@Table(name = "aeroportos")
public class AeroportoEntity {
    @Id
    @Column(name = "codigo")
    private String codigo;

    @Column(name = "nome", nullable = false)
    private String nome;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "aeroporto_vagas", joinColumns = @JoinColumn(name = "aeroporto_codigo"))
    @Column(name = "numero", nullable = false)
    private Set<Integer> vagas = new TreeSet<>();

    protected AeroportoEntity() {}

    public AeroportoEntity(String codigo, String nome, Set<Integer> vagas) {
        this.codigo = codigo;
        this.nome = nome;
        this.vagas = new TreeSet<>(vagas);
    }

    public String getCodigo() { return codigo; }

    public String getNome() { return nome; }

    public Set<Integer> getVagas() { return vagas; }
}
