package com.bcopstein.voos.adapter.out.mensageria;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Publica as aprovações pendentes da outbox, em ordem de criação. Executado periodicamente
 * (ver AgendadorDaOutbox) e logo depois de reiniciar a aplicação.
 * <ul>
 *   <li>cada envio conta como tentativa (tentativas, ultima_tentativa_em);</li>
 *   <li>só a confirmação do broker marca PUBLICADA (publicado_em);</li>
 *   <li>em falha, guarda o erro, mantém PENDENTE e interrompe a rodada (o broker provavelmente está fora);
 *       a próxima rodada tenta de novo — a aprovação nunca é esquecida.</li>
 * </ul>
 * Se a aplicação cair depois da confirmação e antes de marcar PUBLICADA, a mensagem é publicada de novo:
 * o consumidor é idempotente pelo eventoId.
 */
@Component
public class ProcessadorOutbox {
    private static final Logger LOG = LoggerFactory.getLogger(ProcessadorOutbox.class);
    private static final Clock RELOGIO = Clock.system(ZoneId.of("America/Sao_Paulo"));

    private final OutboxAprovacaoJpaRepository outbox;
    private final CanalDePublicacao canal;

    public ProcessadorOutbox(OutboxAprovacaoJpaRepository outbox, CanalDePublicacao canal) {
        this.outbox = outbox;
        this.canal = canal;
    }

    /** @return quantas mensagens foram confirmadas pelo broker nesta rodada. */
    public synchronized int publicarPendentes() {
        int publicadas = 0;
        for (OutboxAprovacaoEntity item : outbox.findTop50BySituacaoOrderByCriadoEmAsc(OutboxAprovacaoEntity.PENDENTE)) {
            if (!publicar(item)) {
                break;
            }
            publicadas++;
        }
        return publicadas;
    }

    private boolean publicar(OutboxAprovacaoEntity item) {
        item.registrarTentativa(LocalDateTime.now(RELOGIO));
        try {
            canal.publicar(item.getEventoId(), item.getPlanoId(), item.getTipo(), item.getVersaoContrato(), item.getPayload());
            item.marcarPublicada(LocalDateTime.now(RELOGIO));
            LOG.info("Aprovação do plano {} publicada (evento {}, tentativa {}).", item.getPlanoId(), item.getEventoId(),
                    item.getTentativas());
            return true;
        } catch (FalhaDePublicacaoException | RuntimeException e) {
            item.registrarFalha(e.getMessage());
            LOG.warn("Falha ao publicar a aprovação do plano {} (tentativa {}): {}. Fica pendente para nova tentativa.",
                    item.getPlanoId(), item.getTentativas(), e.getMessage());
            return false;
        } finally {
            outbox.save(item);
        }
    }

    public List<OutboxAprovacaoEntity> listar() {
        return outbox.findAllByOrderByCriadoEmAsc();
    }

    public long pendentes() {
        return outbox.countBySituacao(OutboxAprovacaoEntity.PENDENTE);
    }

    /** Marca a aprovação do plano para ser publicada de novo, com o mesmo eventoId. */
    public Optional<OutboxAprovacaoEntity> reenviar(Long planoId) {
        return outbox.findByPlanoId(planoId).map(item -> {
            item.marcarParaReenvio();
            LOG.info("Reenvio solicitado para a aprovação do plano {} (evento {}).", planoId, item.getEventoId());
            return outbox.save(item);
        });
    }
}
