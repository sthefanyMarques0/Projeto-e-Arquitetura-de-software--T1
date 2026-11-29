package com.bcopstein.cadastro.domain;

/** Aeroporto ou aerovia inexistente (404). */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
