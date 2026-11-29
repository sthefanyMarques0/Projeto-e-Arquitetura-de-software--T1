package com.bcopstein.voos.adapter.in.rest.seguranca;

/** A requisição não informou o usuário (cabeçalho X-Usuario). Resulta em 401. */
public class UsuarioNaoIdentificadoException extends RuntimeException {
    public UsuarioNaoIdentificadoException() {
        super("Informe o usuário no cabeçalho " + Usuario.CABECALHO + ".");
    }
}
