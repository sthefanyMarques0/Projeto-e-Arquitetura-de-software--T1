package com.bcopstein.voos.adapter.in.agendamento;

import com.bcopstein.voos.adapter.out.mensageria.ProcessadorOutbox;
import com.bcopstein.voos.application.port.in.RegistrarAprovacoesExistentes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tarefas periódicas do registro das aprovações:
 * <ul>
 *   <li>publicar a outbox a cada {@code registro.outbox.intervalo-ms} (padrão 2 s);</li>
 *   <li>registrar na outbox as aprovações já existentes (carga inicial), tentando até conseguir —
 *       depende do cadastro da rede aérea para montar os trechos.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "registro.agendamentos.habilitados", havingValue = "true", matchIfMissing = true)
public class AgendadorDaOutbox {
    private static final Logger LOG = LoggerFactory.getLogger(AgendadorDaOutbox.class);

    private final ProcessadorOutbox processador;
    private final RegistrarAprovacoesExistentes aprovacoesExistentes;
    private volatile boolean cargaInicialConcluida;

    public AgendadorDaOutbox(ProcessadorOutbox processador, RegistrarAprovacoesExistentes aprovacoesExistentes) {
        this.processador = processador;
        this.aprovacoesExistentes = aprovacoesExistentes;
    }

    @Scheduled(initialDelayString = "${registro.outbox.atraso-inicial-ms:5000}",
            fixedDelayString = "${registro.outbox.intervalo-ms:2000}")
    public void publicarOutbox() {
        processador.publicarPendentes();
    }

    @Scheduled(initialDelayString = "${registro.carga-inicial.atraso-ms:8000}",
            fixedDelayString = "${registro.carga-inicial.intervalo-ms:20000}")
    public void registrarAprovacoesExistentes() {
        if (cargaInicialConcluida) {
            return;
        }
        try {
            int registradas = aprovacoesExistentes.registrar();
            cargaInicialConcluida = true;
            LOG.info("Aprovações existentes verificadas: {} nova(s) intenção(ões) de envio registrada(s).", registradas);
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível registrar as aprovações existentes agora ({}). Nova tentativa em instantes.",
                    e.getMessage());
        }
    }
}
