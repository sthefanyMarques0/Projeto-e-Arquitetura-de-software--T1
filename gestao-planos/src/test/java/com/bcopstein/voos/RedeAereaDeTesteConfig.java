package com.bcopstein.voos;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Nos testes da gestão, a rede aérea vem da memória em vez do microsserviço (o adaptador HTTP é testado
 * à parte em RedeAereaHttpAdapterTest). Por ser @Configuration em src/test, vale para todos os @SpringBootTest.
 */
@Configuration
public class RedeAereaDeTesteConfig {
    @Bean
    @Primary
    public RedeAereaEmMemoria redeAereaDeTeste() {
        return new RedeAereaEmMemoria();
    }
}
