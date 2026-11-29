package com.bcopstein.registro.adapter.in.mensageria;

import com.bcopstein.registro.application.port.in.RegistrarAprovacao;
import com.bcopstein.registro.domain.MensagemInvalidaException;
import com.bcopstein.registro.domain.RegistroAprovacao;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Consome a fila registro.planos-aprovados.
 * <ul>
 *   <li>Confirmação (ack) automática <b>somente depois</b> que o método termina sem erro, ou seja, depois que
 *       a gravação foi confirmada no banco.</li>
 *   <li>Idempotente: mensagem repetida (reenvio do produtor ou reentrega do broker) é reconhecida pelo
 *       eventoId/planoId e confirmada sem criar outro registro.</li>
 *   <li>Mensagem fora do contrato ou falha ao gravar: a mensagem é rejeitada sem recolocar na fila e vai para a
 *       fila de falhas (registro.planos-aprovados.dlq), de onde pode ser reprocessada.</li>
 * </ul>
 */
@Component
public class ConsumidorPlanosAprovados {
    private static final Logger LOG = LoggerFactory.getLogger(ConsumidorPlanosAprovados.class);
    private static final Clock RELOGIO = Clock.system(ZoneId.of("America/Sao_Paulo"));

    private final RegistrarAprovacao registrar;
    private final ObjectMapper json;
    private final AtomicLong duplicadasIgnoradas = new AtomicLong();
    private final AtomicLong registradas = new AtomicLong();

    public ConsumidorPlanosAprovados(RegistrarAprovacao registrar, ObjectMapper json) {
        this.registrar = registrar;
        this.json = json;
    }

    @RabbitListener(id = "consumidorPlanosAprovados", queues = TopologiaMensageria.FILA_REGISTRO)
    public void receber(Message mensagem) {
        String conteudo = new String(mensagem.getBody(), StandardCharsets.UTF_8);
        RegistroAprovacao registro;
        try {
            registro = converter(conteudo);
        } catch (RuntimeException e) {
            LOG.error("Mensagem fora do contrato enviada para a fila de falhas: {}", e.getMessage());
            throw new AmqpRejectAndDontRequeueException("Mensagem fora do contrato: " + e.getMessage(), e);
        }
        try {
            RegistrarAprovacao.Resultado resultado = registrar.registrar(registro);
            if (resultado == RegistrarAprovacao.Resultado.DUPLICADO) {
                duplicadasIgnoradas.incrementAndGet();
                LOG.info("Mensagem repetida ignorada: plano {} (evento {}) já estava registrado.", registro.planoId(),
                        registro.eventoId());
            } else {
                registradas.incrementAndGet();
                LOG.info("Aprovação do plano {} registrada (evento {}).", registro.planoId(), registro.eventoId());
            }
        } catch (DataIntegrityViolationException e) {
            // Outra entrega da mesma mensagem gravou primeiro (corrida): já está registrada.
            duplicadasIgnoradas.incrementAndGet();
            LOG.info("Mensagem repetida ignorada (gravação concorrente): plano {}.", registro.planoId());
        }
        // Qualquer outra exceção (ex.: banco indisponível) sobe: o consumo NÃO é confirmado e a mensagem
        // vai para a fila de falhas (default-requeue-rejected=false).
    }

    RegistroAprovacao converter(String conteudo) {
        MensagemPlanoAprovado m = json.readValue(conteudo, MensagemPlanoAprovado.class);
        if (m.versaoContrato() == null || m.versaoContrato() != MensagemPlanoAprovado.VERSAO_SUPORTADA) {
            throw new MensagemInvalidaException("versão de contrato não suportada: " + m.versaoContrato());
        }
        if (m.eventoId() == null || m.eventoId().isBlank() || m.planoId() == null || m.aprovadoEm() == null
                || m.trechos() == null || m.piloto() == null || m.aeronave() == null) {
            throw new MensagemInvalidaException("campos obrigatórios ausentes (eventoId, planoId, aprovadoEm, piloto, "
                    + "aeronave, trechos)");
        }
        return new RegistroAprovacao(m.eventoId(), m.versaoContrato(), m.planoId(), m.aprovadoEm(), m.criador(),
                m.piloto().id(), m.piloto().nome(), m.aeronave().prefixo(), m.aeronave().categoria(), m.origem(),
                m.destino(), m.partidaPrevista(), m.chegadaPrevistaDestino(), m.trechos().size(), conteudo,
                LocalDateTime.now(RELOGIO));
    }

    public long duplicadasIgnoradas() {
        return duplicadasIgnoradas.get();
    }

    public long registradasDesdeAInicializacao() {
        return registradas.get();
    }
}
