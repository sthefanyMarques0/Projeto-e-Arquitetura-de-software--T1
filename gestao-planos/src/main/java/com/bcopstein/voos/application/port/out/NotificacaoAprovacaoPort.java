package com.bcopstein.voos.application.port.out;

import com.bcopstein.voos.application.event.AprovacaoEfetivada;
import java.util.Set;

/**
 * Comunica que uma aprovação foi efetivada. É chamado pelo caso de uso de aprovação <b>dentro da mesma
 * transação</b> que grava o plano e as reservas, somente depois que todas as reservas foram aceitas.
 * <p>
 * A implementação deve registrar a intenção de envio junto da aprovação (se falhar, a aprovação é desfeita)
 * e não pode depender da disponibilidade de quem vai consumir a informação.
 */
public interface NotificacaoAprovacaoPort {
    void aprovacaoEfetivada(AprovacaoEfetivada aprovacao);

    /** Planos cuja aprovação já teve a intenção de envio registrada (evita duplicar na carga inicial). */
    Set<Long> planosComAprovacaoRegistrada();
}
