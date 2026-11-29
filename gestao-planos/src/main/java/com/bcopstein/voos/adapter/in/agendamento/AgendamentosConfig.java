package com.bcopstein.voos.adapter.in.agendamento;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga as tarefas periódicas (desligadas nos testes com registro.agendamentos.habilitados=false). */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "registro.agendamentos.habilitados", havingValue = "true", matchIfMissing = true)
public class AgendamentosConfig {
}
