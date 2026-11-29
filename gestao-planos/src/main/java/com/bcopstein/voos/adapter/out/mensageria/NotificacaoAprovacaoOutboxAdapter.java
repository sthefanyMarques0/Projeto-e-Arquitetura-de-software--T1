package com.bcopstein.voos.adapter.out.mensageria;

import com.bcopstein.voos.application.event.AprovacaoEfetivada;
import com.bcopstein.voos.application.port.out.NotificacaoAprovacaoPort;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Etapa 4: outbox transacional. Grava a mensagem da aprovação (JSON do contrato v1) numa tabela do banco
 * da gestão, <b>dentro da transação da aprovação</b> (propagação MANDATORY: falha se for chamado fora dela).
 * Se a transação for desfeita, a intenção de envio também é; se for confirmada, a intenção não se perde
 * mesmo que a aplicação ou o RabbitMQ caiam logo em seguida. A publicação é feita por {@link ProcessadorOutbox}.
 */
@Component
public class NotificacaoAprovacaoOutboxAdapter implements NotificacaoAprovacaoPort {
    static final String TIPO = "PlanoAprovado";
    private static final Clock RELOGIO = Clock.system(ZoneId.of("America/Sao_Paulo"));

    private final OutboxAprovacaoJpaRepository outbox;
    private final ObjectMapper json;

    public NotificacaoAprovacaoOutboxAdapter(OutboxAprovacaoJpaRepository outbox, ObjectMapper json) {
        this.outbox = outbox;
        this.json = json;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void aprovacaoEfetivada(AprovacaoEfetivada aprovacao) {
        String payload = json.writeValueAsString(aprovacao);
        outbox.saveAndFlush(new OutboxAprovacaoEntity(aprovacao.eventoId(), aprovacao.planoId(), TIPO,
                aprovacao.versaoContrato(), payload, LocalDateTime.now(RELOGIO)));
    }

    @Override
    @Transactional(readOnly = true)
    public Set<Long> planosComAprovacaoRegistrada() {
        return new HashSet<>(outbox.planosRegistrados());
    }
}
