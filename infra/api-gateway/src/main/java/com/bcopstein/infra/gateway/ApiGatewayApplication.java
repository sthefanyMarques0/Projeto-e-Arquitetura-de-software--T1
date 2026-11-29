package com.bcopstein.infra.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway: ponto de entrada único dos clientes externos (porta 8081).
 * As rotas são explícitas (application.yml) e os destinos "lb://nome-da-aplicacao" são resolvidos
 * pelo catálogo do Eureka, com balanceamento entre as instâncias registradas.
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
