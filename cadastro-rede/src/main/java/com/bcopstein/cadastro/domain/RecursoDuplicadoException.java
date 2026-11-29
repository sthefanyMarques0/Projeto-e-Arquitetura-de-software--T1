package com.bcopstein.cadastro.domain;

/** Identificador já cadastrado: nunca substitui o registro existente (409). */
public class RecursoDuplicadoException extends RuntimeException {
    public RecursoDuplicadoException(String mensagem) {
        super(mensagem);
    }
}
