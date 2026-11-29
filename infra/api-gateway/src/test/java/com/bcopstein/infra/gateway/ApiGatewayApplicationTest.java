package com.bcopstein.infra.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Garante que a configuração das rotas é válida e o gateway sobe. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTest {
    @Test
    void contextoSobeComAsRotas() {
    }
}
