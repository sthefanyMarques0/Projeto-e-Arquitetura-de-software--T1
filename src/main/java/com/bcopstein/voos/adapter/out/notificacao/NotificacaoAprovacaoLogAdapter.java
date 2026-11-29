package com.bcopstein.voos.adapter.out.notificacao;

import com.bcopstein.voos.application.event.AprovacaoEfetivada;
import com.bcopstein.voos.application.port.out.NotificacaoAprovacaoPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Etapa 1: apenas registra no log o ponto em que a aprovação foi efetivada.
 * Na etapa 4 é substituído pela outbox transacional, que publica a mensagem no RabbitMQ.
 */
@Component
public class NotificacaoAprovacaoLogAdapter implements NotificacaoAprovacaoPort {
    private static final Logger LOG = LoggerFactory.getLogger(NotificacaoAprovacaoLogAdapter.class);

    @Override
    public void aprovacaoEfetivada(AprovacaoEfetivada aprovacao) {
        LOG.info("Aprovação efetivada: plano {} (evento {}), {} trecho(s), criador {}.", aprovacao.planoId(),
                aprovacao.eventoId(), aprovacao.trechos().size(), aprovacao.criador());
    }
}
