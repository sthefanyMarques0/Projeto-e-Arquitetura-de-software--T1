package com.bcopstein.cadastro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microsserviço de cadastro da rede aérea: aeroportos, suas vagas cadastradas e aerovias.
 * Tem API e banco próprios e não depende das classes da gestão dos planos.
 * Porta 8092; pelo gateway: /api/aeroportos e /api/aerovias.
 */
@SpringBootApplication
public class CadastroRedeApplication {
    public static void main(String[] args) {
        SpringApplication.run(CadastroRedeApplication.class, args);
    }
}
