package com.bcopstein.voos.application.port.in;

/**
 * Garante que toda aprovação já efetivada (inclusive as da carga inicial) tenha sua intenção de envio registrada,
 * para que chegue ao registro histórico pelo fluxo de mensagens. Idempotente.
 */
public interface RegistrarAprovacoesExistentes {
    /** @return quantas aprovações foram registradas agora (0 se todas já estavam). */
    int registrar();
}
