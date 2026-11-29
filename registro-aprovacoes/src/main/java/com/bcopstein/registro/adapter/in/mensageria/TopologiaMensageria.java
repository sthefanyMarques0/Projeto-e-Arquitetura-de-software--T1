package com.bcopstein.registro.adapter.in.mensageria;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia RabbitMQ das aprovações, declarada de forma idêntica pelo produtor (gestão) e pelo consumidor
 * (registro): quem subir primeiro cria; declarar de novo não altera nada. Assim a fila existe mesmo que o
 * consumidor nunca tenha sido iniciado, e as mensagens esperam por ele.
 * <pre>
 * planos.eventos (topic, durável) --plano.aprovado--> registro.planos-aprovados (durável)
 *     rejeitadas --> planos.eventos.dlx (direct) --plano.aprovado.falha--> registro.planos-aprovados.dlq
 * </pre>
 */
@Configuration
public class TopologiaMensageria {
    public static final String EXCHANGE = "planos.eventos";
    public static final String ROTA_PLANO_APROVADO = "plano.aprovado";
    public static final String FILA_REGISTRO = "registro.planos-aprovados";
    public static final String EXCHANGE_FALHAS = "planos.eventos.dlx";
    public static final String ROTA_FALHA = "plano.aprovado.falha";
    public static final String FILA_FALHAS = "registro.planos-aprovados.dlq";

    @Bean
    public Declarables topologiaAprovacoes() {
        TopicExchange eventos = new TopicExchange(EXCHANGE, true, false);
        DirectExchange falhas = new DirectExchange(EXCHANGE_FALHAS, true, false);
        Queue registro = QueueBuilder.durable(FILA_REGISTRO)
                .deadLetterExchange(EXCHANGE_FALHAS)
                .deadLetterRoutingKey(ROTA_FALHA)
                .build();
        Queue dlq = QueueBuilder.durable(FILA_FALHAS).build();
        Binding ligacao = BindingBuilder.bind(registro).to(eventos).with(ROTA_PLANO_APROVADO);
        Binding ligacaoFalhas = BindingBuilder.bind(dlq).to(falhas).with(ROTA_FALHA);
        return new Declarables(eventos, falhas, registro, dlq, ligacao, ligacaoFalhas);
    }
}
