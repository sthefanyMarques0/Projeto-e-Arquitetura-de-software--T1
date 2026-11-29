package com.bcopstein.voos.application.usecase.plano;

import com.bcopstein.voos.application.event.MontadorAprovacaoEfetivada;
import com.bcopstein.voos.application.port.in.RegistrarAprovacoesExistentes;
import com.bcopstein.voos.application.port.out.NotificacaoAprovacaoPort;
import com.bcopstein.voos.application.port.out.PlanoDeVooPort;
import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;
import com.bcopstein.voos.domain.model.plano.SituacaoPlano;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Planos aprovados antes da existência do registro (carga inicial) entram no mesmo fluxo de mensagens.
 * Planos cancelados também foram aprovados um dia: o histórico guarda a aprovação.
 * O identificador do evento é estável por plano, então repetir este caso de uso não duplica nada.
 */
@Service
public class RegistrarAprovacoesExistentesUseCase implements RegistrarAprovacoesExistentes {
    private final PlanoDeVooPort planos;
    private final NotificacaoAprovacaoPort notificacao;

    public RegistrarAprovacoesExistentesUseCase(PlanoDeVooPort planos, NotificacaoAprovacaoPort notificacao) {
        this.planos = planos;
        this.notificacao = notificacao;
    }

    @Override
    @Transactional
    public int registrar() {
        Set<Long> jaRegistrados = notificacao.planosComAprovacaoRegistrada();
        int registrados = 0;
        for (SituacaoPlano situacao : List.of(SituacaoPlano.APROVADO, SituacaoPlano.CANCELADO)) {
            for (PlanoDeVoo plano : planos.listarPorSituacao(situacao)) {
                if (!jaRegistrados.contains(plano.getId()) && plano.getAprovadoEm().isPresent()) {
                    notificacao.aprovacaoEfetivada(MontadorAprovacaoEfetivada.montar(plano));
                    registrados++;
                }
            }
        }
        return registrados;
    }
}
