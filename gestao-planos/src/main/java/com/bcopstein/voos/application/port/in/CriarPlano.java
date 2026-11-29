package com.bcopstein.voos.application.port.in;

import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;

public interface CriarPlano {
    /** Cria um plano em edição pertencente ao usuário informado. */
    PlanoDeVoo criar(String usuario, DadosPlanoCommand dados);
}
