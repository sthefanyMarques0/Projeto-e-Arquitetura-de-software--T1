package com.bcopstein.voos.adapter.out.mensageria;

/** Envia uma mensagem e só retorna normalmente quando o broker confirmou que a recebeu e roteou. */
public interface CanalDePublicacao {
    void publicar(String eventoId, Long planoId, String tipo, int versaoContrato, String json)
            throws FalhaDePublicacaoException;
}
