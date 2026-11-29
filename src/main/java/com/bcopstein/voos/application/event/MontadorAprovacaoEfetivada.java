package com.bcopstein.voos.application.event;

import com.bcopstein.voos.domain.model.aeronave.Aeronave;
import com.bcopstein.voos.domain.model.aeronave.AeronaveCarga;
import com.bcopstein.voos.domain.model.aeronave.AeronaveComercial;
import com.bcopstein.voos.domain.model.aeronave.AeronaveParticular;
import com.bcopstein.voos.domain.model.aeronave.AeronavePassageiros;
import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;
import com.bcopstein.voos.domain.model.plano.SituacaoPlano;
import com.bcopstein.voos.domain.model.plano.Trecho;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Monta a {@link AprovacaoEfetivada} a partir de um plano aprovado. */
public final class MontadorAprovacaoEfetivada {
    private MontadorAprovacaoEfetivada() {}

    /**
     * Identificador estável do evento: um plano é aprovado no máximo uma vez (depois de aprovado não volta
     * a ficar em edição), então o mesmo plano sempre gera o mesmo identificador. Reenvios e a carga inicial
     * não criam registros duplicados no consumidor.
     */
    public static String eventoIdDoPlano(Long planoId) {
        return UUID.nameUUIDFromBytes(("plano-aprovado:" + planoId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    public static AprovacaoEfetivada montar(PlanoDeVoo plano) {
        if (plano.getId() == null || plano.getSituacao() == SituacaoPlano.EM_EDICAO
                || plano.getSituacao() == SituacaoPlano.ABANDONADO || plano.getAprovadoEm().isEmpty()) {
            throw new IllegalArgumentException("Somente plano gravado e com aprovação efetivada gera aprovação.");
        }
        List<AprovacaoEfetivada.TrechoAprovado> trechos = new ArrayList<>();
        List<Trecho> lista = plano.getTrechos();
        for (int i = 0; i < lista.size(); i++) {
            Trecho t = lista.get(i);
            trechos.add(new AprovacaoEfetivada.TrechoAprovado(i + 1, t.getAerovia().getId(),
                    t.getAerovia().getOrigem().getCodigo(), t.getAerovia().getDestino().getCodigo(),
                    t.getAerovia().getDistanciaKm(), t.getAltitude(), t.getEntradaPrevista(), t.getChegadaPrevista(),
                    t.getTipoPassagem().name(), t.getVagaPretendida(), t.getPermanenciaMinutos()));
        }
        return new AprovacaoEfetivada(
                eventoIdDoPlano(plano.getId()),
                AprovacaoEfetivada.VERSAO_CONTRATO,
                plano.getId(),
                plano.getAprovadoEm().orElseThrow(),
                plano.getCriador(),
                new AprovacaoEfetivada.PilotoAprovado(plano.getPiloto().getId(), plano.getPiloto().getNome()),
                aeronave(plano.getAeronave()),
                plano.getOrigem().getCodigo(),
                plano.getDestino().getCodigo(),
                plano.getPartidaPrevista(),
                plano.getChegadaFinal().orElse(null),
                List.copyOf(trechos));
    }

    private static AprovacaoEfetivada.AeronaveAprovada aeronave(Aeronave a) {
        String companhia = a instanceof AeronaveComercial c ? c.getCompanhiaAerea() : null;
        String manutencao = a instanceof AeronaveParticular p ? p.getEmpresaManutencao() : null;
        Integer passageiros = a instanceof AeronavePassageiros p ? p.getCapacidadeMaximaPassageiros() : null;
        java.math.BigDecimal toneladas = a instanceof AeronaveCarga c ? c.getCapacidadeMaximaToneladas() : null;
        return new AprovacaoEfetivada.AeronaveAprovada(a.getPrefixo(), a.getCategoria().name(),
                a.getVelocidadeCruzeiroKmH(), a.getAutonomiaNominalKm(), companhia, manutencao, passageiros, toneladas);
    }
}
