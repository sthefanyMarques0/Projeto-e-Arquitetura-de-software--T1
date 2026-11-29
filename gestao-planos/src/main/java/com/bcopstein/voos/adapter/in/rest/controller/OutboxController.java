package com.bcopstein.voos.adapter.in.rest.controller;

import com.bcopstein.voos.adapter.in.rest.dto.OutboxItemResponse;
import com.bcopstein.voos.adapter.out.mensageria.OutboxAprovacaoEntity;
import com.bcopstein.voos.adapter.out.mensageria.ProcessadorOutbox;
import com.bcopstein.voos.application.exception.RecursoNaoEncontradoException;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operação e diagnóstico da publicação das aprovações (não é API de negócio):
 * ver o que está pendente, quantas tentativas houve e o último erro; forçar a publicação; pedir reenvio.
 */
@RestController
@RequestMapping("/api/admin/outbox")
public class OutboxController {
    private final ProcessadorOutbox processador;

    public OutboxController(ProcessadorOutbox processador) {
        this.processador = processador;
    }

    @GetMapping
    public List<OutboxItemResponse> listar() {
        return processador.listar().stream().map(OutboxController::toResponse).toList();
    }

    /** Publica agora as pendentes (sem esperar a próxima rodada automática). */
    @PostMapping("/publicacao")
    public ResponseEntity<String> publicarAgora() {
        int publicadas = processador.publicarPendentes();
        return ResponseEntity.ok("Publicadas nesta rodada: " + publicadas + ". Pendentes: " + processador.pendentes() + ".");
    }

    /** Publica de novo a aprovação do plano, com o mesmo eventoId (o registro não deve duplicar). */
    @PostMapping("/{planoId}/reenvio")
    public OutboxItemResponse reenviar(@PathVariable Long planoId) {
        return processador.reenviar(planoId).map(OutboxController::toResponse).orElseThrow(
                () -> new RecursoNaoEncontradoException("Não há aprovação registrada para o plano " + planoId + "."));
    }

    private static OutboxItemResponse toResponse(OutboxAprovacaoEntity o) {
        return new OutboxItemResponse(o.getEventoId(), o.getPlanoId(), o.getSituacao(), o.getTentativas(), o.getCriadoEm(),
                o.getUltimaTentativaEm(), o.getPublicadoEm(), o.getUltimoErro());
    }
}
