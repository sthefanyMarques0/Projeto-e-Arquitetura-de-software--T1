package com.bcopstein.voos.application.port.in;

import com.bcopstein.voos.domain.model.plano.PlanoDeVoo;

public interface AprovarPlano {
    PlanoDeVoo aprovar(String usuario, Long planoId);
}
