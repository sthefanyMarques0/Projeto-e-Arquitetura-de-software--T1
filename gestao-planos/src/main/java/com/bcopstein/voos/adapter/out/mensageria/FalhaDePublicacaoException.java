package com.bcopstein.voos.adapter.out.mensageria;

/** O broker não confirmou a publicação (indisponível, recusou ou não havia fila para a mensagem). */
public class FalhaDePublicacaoException extends Exception {
    public FalhaDePublicacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
