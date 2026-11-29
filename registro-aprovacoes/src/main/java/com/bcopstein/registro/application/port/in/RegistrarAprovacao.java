package com.bcopstein.registro.application.port.in;

import com.bcopstein.registro.domain.RegistroAprovacao;

public interface RegistrarAprovacao {
    enum Resultado { REGISTRADO, DUPLICADO }

    /** Idempotente: o mesmo evento (ou outra mensagem do mesmo plano) não gera segundo registro. */
    Resultado registrar(RegistroAprovacao registro);
}
