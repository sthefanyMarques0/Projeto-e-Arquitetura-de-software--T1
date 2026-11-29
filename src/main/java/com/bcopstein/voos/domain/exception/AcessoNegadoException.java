package com.bcopstein.voos.domain.exception;

/** O usuário identificado não tem permissão para a operação (ex.: alterar plano criado por outro usuário). */
public class AcessoNegadoException extends RegraDeNegocioException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
