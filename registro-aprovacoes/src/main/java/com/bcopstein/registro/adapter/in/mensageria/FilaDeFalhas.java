package com.bcopstein.registro.adapter.in.mensageria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Diagnóstico das filas e recuperação: devolve as mensagens da fila de falhas para a fila principal. */
@Component
public class FilaDeFalhas {
    private static final Logger LOG = LoggerFactory.getLogger(FilaDeFalhas.class);

    private final RabbitTemplate rabbit;
    private final AmqpAdmin admin;

    public FilaDeFalhas(RabbitTemplate rabbit, AmqpAdmin admin) {
        this.rabbit = rabbit;
        this.admin = admin;
    }

    /** Quantidade de mensagens na fila, ou -1 se o broker não estiver acessível. */
    public long mensagensNaFila(String fila) {
        try {
            QueueInformation info = admin.getQueueInfo(fila);
            return info == null ? 0 : info.getMessageCount();
        } catch (RuntimeException e) {
            return -1;
        }
    }

    /** Republica na fila principal (mesmo conteúdo e eventoId) cada mensagem da fila de falhas. */
    public int reprocessar() {
        int movidas = 0;
        Message mensagem;
        while ((mensagem = rabbit.receive(TopologiaMensageria.FILA_FALHAS)) != null) {
            rabbit.send(TopologiaMensageria.EXCHANGE, TopologiaMensageria.ROTA_PLANO_APROVADO, mensagem);
            movidas++;
        }
        LOG.info("{} mensagem(ns) devolvida(s) da fila de falhas para a fila principal.", movidas);
        return movidas;
    }
}
