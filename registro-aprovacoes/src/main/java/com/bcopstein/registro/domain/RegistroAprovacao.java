package com.bcopstein.registro.domain;

import java.time.LocalDateTime;

/**
 * Registro histórico de uma aprovação efetivada, com os dados do plano no momento da aprovação.
 * {@code conteudo} é a cópia integral da mensagem recebida (JSON): a consulta não depende de outros serviços.
 * Não é a base operacional dos planos: um cancelamento posterior não altera o registro.
 */
public record RegistroAprovacao(
        String eventoId,
        int versaoContrato,
        Long planoId,
        LocalDateTime aprovadoEm,
        String criador,
        Long pilotoId,
        String pilotoNome,
        String prefixoAeronave,
        String categoriaAeronave,
        String origem,
        String destino,
        LocalDateTime partidaPrevista,
        LocalDateTime chegadaPrevistaDestino,
        int quantidadeTrechos,
        String conteudo,
        LocalDateTime recebidoEm) {}
