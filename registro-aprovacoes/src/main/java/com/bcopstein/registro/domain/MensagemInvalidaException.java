package com.bcopstein.registro.domain;

/** A mensagem não segue o contrato (versão desconhecida ou campos obrigatórios ausentes). */
public class MensagemInvalidaException extends RuntimeException {
    public MensagemInvalidaException(String mensagem) {
        super(mensagem);
    }
}
