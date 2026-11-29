package com.bcopstein.cadastro.domain;

/** Dados que não formam um aeroporto ou aerovia válidos (400). */
public class DadosInvalidosException extends RuntimeException {
    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
