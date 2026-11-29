package com.bcopstein.infra.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Servidor de nomes (Eureka). Mantém o catálogo das instâncias registradas.
 * Não transporta requisições de negócio nem mensagens: o gateway e a gestão o consultam para
 * descobrir em que endereço está cada instância.
 * Painel: http://localhost:8761
 */
@SpringBootApplication
@EnableEurekaServer
public class EurekaServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(EurekaServerApplication.class, args);
    }
}
