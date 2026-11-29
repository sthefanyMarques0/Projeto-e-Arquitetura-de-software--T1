package com.bcopstein.registro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microsserviço de registro das aprovações: consome as mensagens "plano aprovado" da fila RabbitMQ,
 * guarda uma cópia histórica no próprio banco e oferece consultas REST.
 * Não participa da decisão de aprovação. Porta 8093; pelo gateway: /api/registros.
 */
@SpringBootApplication
public class RegistroAprovacoesApplication {
    public static void main(String[] args) {
        SpringApplication.run(RegistroAprovacoesApplication.class, args);
    }
}
