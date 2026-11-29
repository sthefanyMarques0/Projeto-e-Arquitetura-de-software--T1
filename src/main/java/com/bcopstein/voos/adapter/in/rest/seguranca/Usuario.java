package com.bcopstein.voos.adapter.in.rest.seguranca;

/**
 * Identificação do usuário pela API: cabeçalho {@value #CABECALHO}. A identificação fica no adaptador de entrada;
 * a autorização (somente o criador opera sobre o plano) é regra do domínio.
 */
public final class Usuario {
    public static final String CABECALHO = "X-Usuario";

    private Usuario() {}

    public static String exigir(String valorDoCabecalho) {
        if (valorDoCabecalho == null || valorDoCabecalho.isBlank()) {
            throw new UsuarioNaoIdentificadoException();
        }
        return valorDoCabecalho.trim();
    }
}
