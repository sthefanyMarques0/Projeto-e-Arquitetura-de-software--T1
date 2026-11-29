package com.bcopstein.voos.application.exception;

/**
 * Não foi possível obter dados da rede aérea (falha de comunicação, tempo esgotado ou serviço indisponível).
 * É diferente de "recurso não encontrado": a operação não pode prosseguir porque falta informação.
 */
public class RedeAereaIndisponivelException extends RuntimeException {
    public RedeAereaIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
