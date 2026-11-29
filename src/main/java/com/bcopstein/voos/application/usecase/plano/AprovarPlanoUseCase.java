package com.bcopstein.voos.application.usecase.plano;

import com.bcopstein.voos.application.exception.PlanoInvalidoException;
import com.bcopstein.voos.application.port.in.AprovarPlano;
import com.bcopstein.voos.application.event.MontadorAprovacaoEfetivada;
import com.bcopstein.voos.application.port.out.NotificacaoAprovacaoPort;
import com.bcopstein.voos.application.port.out.PlanoDeVooPort;
import com.bcopstein.voos.application.port.out.RelogioPort;
import com.bcopstein.voos.application.port.out.ReservaPort;
import com.bcopstein.voos.domain.exception.OperacaoNaoPermitidaException;
import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;
import com.bcopstein.voos.domain.model.plano.ResultadoValidacao;
import com.bcopstein.voos.domain.service.ServicoReservas;
import com.bcopstein.voos.domain.service.ServicoValidacaoPlano;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aprovação integral ("tudo ou nada"), numa única transação local:
 * revalida no instante atual, grava todas as reservas, muda o plano para APROVADO e registra a
 * notificação da aprovação efetivada. Qualquer falha desfaz a transação: nenhuma reserva fica,
 * o plano continua EM_EDICAO e nenhuma notificação é registrada.
 * A restrição de unicidade do banco impede reserva dupla mesmo com aprovações concorrentes.
 * <p>
 * Limite transacional: estado do plano, reservas e intenção de envio da notificação pertencem à mesma
 * transação. O consumidor da notificação não participa da decisão de aprovação.
 */
@Service
public class AprovarPlanoUseCase implements AprovarPlano {
    private final ReferenciasDoPlano referencias;
    private final ReservasVigentes reservasVigentes;
    private final PlanoDeVooPort planos;
    private final ReservaPort reservas;
    private final RelogioPort relogio;
    private final ServicoValidacaoPlano servicoValidacao;
    private final ServicoReservas servicoReservas;
    private final NotificacaoAprovacaoPort notificacao;

    public AprovarPlanoUseCase(ReferenciasDoPlano referencias, ReservasVigentes reservasVigentes, PlanoDeVooPort planos,
                               ReservaPort reservas, RelogioPort relogio, ServicoValidacaoPlano servicoValidacao,
                               ServicoReservas servicoReservas, NotificacaoAprovacaoPort notificacao) {
        this.referencias = referencias;
        this.reservasVigentes = reservasVigentes;
        this.planos = planos;
        this.reservas = reservas;
        this.relogio = relogio;
        this.servicoValidacao = servicoValidacao;
        this.servicoReservas = servicoReservas;
        this.notificacao = notificacao;
    }

    @Override
    @Transactional
    public PlanoDeVoo aprovar(String usuario, Long planoId) {
        PlanoDeVoo plano = referencias.planoDoUsuario(planoId, usuario);
        plano.garantirEmEdicao("aprovado");

        LocalDateTime agora = relogio.agora();
        if (!plano.partidaEhPosteriorA(agora)) {
            throw new OperacaoNaoPermitidaException("A aprovação exige partida estritamente futura. Partida prevista: "
                    + plano.getPartidaPrevista() + "; agora: " + agora + ".");
        }

        ResultadoValidacao resultado = servicoValidacao.validar(plano, reservasVigentes.paraPlano(plano));
        if (!resultado.isValido()) {
            throw new PlanoInvalidoException(resultado.getErros());
        }

        reservas.registrar(servicoReservas.reservasNecessarias(plano));
        plano.aprovar(agora);
        PlanoDeVoo aprovado = planos.salvar(plano);
        // Ponto em que a aprovação é confirmada: a notificação entra na mesma transação.
        notificacao.aprovacaoEfetivada(MontadorAprovacaoEfetivada.montar(aprovado));
        return aprovado;
    }
}
