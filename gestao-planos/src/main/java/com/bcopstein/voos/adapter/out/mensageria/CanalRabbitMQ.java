package com.bcopstein.voos.adapter.out.mensageria;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Publica no RabbitMQ com confirmação do broker (publisher confirms, modo "simple") e mensagens
 * obrigatoriamente roteáveis (mandatory + returns):
 * <ul>
 *   <li>mensagem persistente (sobrevive ao reinício do broker, numa fila durável);</li>
 *   <li>espera o "ack" do broker por até {@code registro.publicacao.timeout-confirmacao-ms};</li>
 *   <li>se o broker devolver a mensagem por não haver fila ligada, conta como falha.</li>
 * </ul>
 */
@Component
public class CanalRabbitMQ implements CanalDePublicacao {
    private final RabbitTemplate rabbit;
    private final long timeoutConfirmacaoMs;
    private final Map<String, String> devolvidas = new ConcurrentHashMap<>();

    public CanalRabbitMQ(RabbitTemplate rabbit,
                         @Value("${registro.publicacao.timeout-confirmacao-ms:5000}") long timeoutConfirmacaoMs) {
        this.rabbit = rabbit;
        this.timeoutConfirmacaoMs = timeoutConfirmacaoMs;
        this.rabbit.setMandatory(true);
        this.rabbit.setReturnsCallback(devolvida -> devolvidas.put(
                String.valueOf(devolvida.getMessage().getMessageProperties().getMessageId()),
                devolvida.getReplyCode() + " " + devolvida.getReplyText()));
    }

    @Override
    public void publicar(String eventoId, Long planoId, String tipo, int versaoContrato, String json)
            throws FalhaDePublicacaoException {
        MessageProperties propriedades = new MessageProperties();
        propriedades.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        propriedades.setContentEncoding(StandardCharsets.UTF_8.name());
        propriedades.setMessageId(eventoId);
        propriedades.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        propriedades.setHeader("tipo", tipo);
        propriedades.setHeader("versaoContrato", versaoContrato);
        propriedades.setHeader("planoId", planoId);
        Message mensagem = new Message(json.getBytes(StandardCharsets.UTF_8), propriedades);

        devolvidas.remove(eventoId);
        try {
            rabbit.invoke(operacoes -> {
                operacoes.send(TopologiaMensageria.EXCHANGE, TopologiaMensageria.ROTA_PLANO_APROVADO, mensagem);
                operacoes.waitForConfirmsOrDie(timeoutConfirmacaoMs);
                return null;
            });
        } catch (AmqpException e) {
            throw new FalhaDePublicacaoException("Broker indisponível ou sem confirmação: " + e.getMessage(), e);
        }
        String devolucao = devolvidas.remove(eventoId);
        if (devolucao != null) {
            throw new FalhaDePublicacaoException("Mensagem devolvida pelo broker (sem fila ligada): " + devolucao, null);
        }
    }
}
