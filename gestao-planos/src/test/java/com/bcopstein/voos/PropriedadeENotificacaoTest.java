package com.bcopstein.voos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bcopstein.voos.application.event.AprovacaoEfetivada;
import com.bcopstein.voos.application.event.MontadorAprovacaoEfetivada;
import com.bcopstein.voos.application.exception.PlanoInvalidoException;
import com.bcopstein.voos.application.port.in.AbandonarPlano;
import com.bcopstein.voos.application.port.in.AprovarPlano;
import com.bcopstein.voos.application.port.in.ConsultarPlanos;
import com.bcopstein.voos.application.port.in.CriarPlano;
import com.bcopstein.voos.application.port.in.DadosPlanoCommand;
import com.bcopstein.voos.application.port.in.DefinirPercurso;
import com.bcopstein.voos.application.port.in.TrechoCommand;
import com.bcopstein.voos.application.port.in.ValidarPlano;
import com.bcopstein.voos.application.port.out.NotificacaoAprovacaoPort;
import com.bcopstein.voos.domain.exception.AcessoNegadoException;
import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;
import com.bcopstein.voos.domain.model.plano.SituacaoPlano;
import com.bcopstein.voos.domain.model.plano.TipoPassagem;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

/**
 * Parte 2, etapa 1: propriedade dos planos (somente o criador opera sobre o plano) e
 * notificação da aprovação efetivada (somente aprovações bem-sucedidas geram notificação).
 */
@SpringBootTest
@Transactional
class PropriedadeENotificacaoTest {
    private static final String DEMO = "demo";
    private static final String OUTRO = "outro-usuario";

    /** Substitui o adaptador real da notificação por um que apenas guarda o que recebeu. */
    @TestConfiguration
    static class NotificacoesRegistradas {
        @Bean
        @Primary
        Notificacoes notificacoes() {
            return new Notificacoes();
        }
    }

    static class Notificacoes implements NotificacaoAprovacaoPort {
        final List<AprovacaoEfetivada> recebidas = new ArrayList<>();

        @Override
        public void aprovacaoEfetivada(AprovacaoEfetivada aprovacao) {
            recebidas.add(aprovacao);
        }

        @Override
        public java.util.Set<Long> planosComAprovacaoRegistrada() {
            return java.util.Set.of();
        }
    }

    @Autowired Notificacoes notificacoes;
    @Autowired CriarPlano criarPlano;
    @Autowired DefinirPercurso definirPercurso;
    @Autowired ValidarPlano validarPlano;
    @Autowired AprovarPlano aprovarPlano;
    @Autowired AbandonarPlano abandonarPlano;
    @Autowired ConsultarPlanos consultarPlanos;

    @BeforeEach
    void limpar() {
        notificacoes.recebidas.clear();
    }

    @Test
    void planoGuardaOCriador() {
        PlanoDeVoo plano = criarPlano.criar("maria", new DadosPlanoCommand(103L, "PP-GLO", "POA", "GRU",
                LocalDateTime.of(2027, 1, 15, 18, 0)));
        assertEquals("maria", consultarPlanos.porId(plano.getId()).getCriador());
        assertEquals(DEMO, consultarPlanos.porId(7L).getCriador());
    }

    @Test
    void somenteOCriadorOperaSobreOPlano() {
        assertThrows(AcessoNegadoException.class, () -> validarPlano.validar(OUTRO, 7L));
        assertThrows(AcessoNegadoException.class, () -> aprovarPlano.aprovar(OUTRO, 7L));
        assertThrows(AcessoNegadoException.class, () -> abandonarPlano.abandonar(OUTRO, 7L));
        assertThrows(AcessoNegadoException.class, () -> definirPercurso.definir(OUTRO, 7L, List.of()));
        assertEquals(SituacaoPlano.EM_EDICAO, consultarPlanos.porId(7L).getSituacao());
        assertEquals(0, notificacoes.recebidas.size());
    }

    @Test
    void validacaoEAprovacaoMalsucedidaNaoNotificam() {
        assertTrue(validarPlano.validar(DEMO, 7L).isValido());
        assertThrows(PlanoInvalidoException.class, () -> aprovarPlano.aprovar(DEMO, 6L));
        assertEquals(0, notificacoes.recebidas.size());
    }

    @Test
    void aprovacaoEfetivadaNotificaComOsDadosDoPlano() {
        PlanoDeVoo aprovado = aprovarPlano.aprovar(DEMO, 7L);

        assertEquals(1, notificacoes.recebidas.size());
        AprovacaoEfetivada evento = notificacoes.recebidas.get(0);
        assertEquals(MontadorAprovacaoEfetivada.eventoIdDoPlano(7L), evento.eventoId());
        assertEquals(AprovacaoEfetivada.VERSAO_CONTRATO, evento.versaoContrato());
        assertEquals(Long.valueOf(7L), evento.planoId());
        assertEquals(DEMO, evento.criador());
        assertEquals(aprovado.getAprovadoEm().orElseThrow(), evento.aprovadoEm());
        assertEquals("PP-GLO", evento.aeronave().prefixo());
        assertEquals("GRU", evento.origem());
        assertEquals("CWB", evento.destino());
        assertEquals(1, evento.trechos().size());
        AprovacaoEfetivada.TrechoAprovado trecho = evento.trechos().get(0);
        assertEquals("R7", trecho.aeroviaId());
        assertEquals("POUSO", trecho.tipoPassagem());
        assertEquals(Integer.valueOf(10), trecho.vagaPretendida());
    }

    @Test
    void identificadorDoEventoEhEstavelPorPlano() {
        assertEquals(MontadorAprovacaoEfetivada.eventoIdDoPlano(42L), MontadorAprovacaoEfetivada.eventoIdDoPlano(42L));
        assertTrue(!MontadorAprovacaoEfetivada.eventoIdDoPlano(42L).equals(MontadorAprovacaoEfetivada.eventoIdDoPlano(43L)));
    }

    @Test
    void planoNovoAprovadoPeloCriadorNotifica() {
        LocalDateTime partida = LocalDateTime.of(2027, 1, 15, 18, 0);
        PlanoDeVoo plano = criarPlano.criar("maria", new DadosPlanoCommand(103L, "PP-GLO", "POA", "GRU", partida));
        definirPercurso.definir("maria", plano.getId(),
                List.of(new TrechoCommand("R2", 33_000, partida, TipoPassagem.POUSO, 45, 20)));
        assertThrows(AcessoNegadoException.class, () -> aprovarPlano.aprovar(DEMO, plano.getId()));
        aprovarPlano.aprovar("maria", plano.getId());
        assertEquals(1, notificacoes.recebidas.size());
        assertEquals("maria", notificacoes.recebidas.get(0).criador());
    }
}
