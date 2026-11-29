package com.bcopstein.voos.adapter.out.rede;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP do cadastro da rede aérea, com limites de espera configurados
 * (rede-aerea.timeout-conexao e rede-aerea.timeout-leitura) e destino resolvido pelo Eureka.
 */
@Configuration
public class RedeAereaHttpConfig {
    public static final String CLIENTE_CADASTRO = "clienteCadastroRede";

    /** Builder com balanceamento: "http://cadastro-rede" vira o endereço de uma instância registrada. */
    @Bean
    @LoadBalanced
    public RestClient.Builder restClientBuilderBalanceado() {
        return RestClient.builder();
    }

    /**
     * Builder comum (sem balanceamento) para quem injeta RestClient.Builder sem qualificador — por exemplo, o
     * cliente do próprio Eureka, que precisa chamar http://localhost:8761 diretamente.
     */
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean(CLIENTE_CADASTRO)
    public RestClient clienteCadastroRede(@LoadBalanced RestClient.Builder restClientBuilderBalanceado,
                                          @Value("${rede-aerea.url}") String url,
                                          @Value("${rede-aerea.timeout-conexao}") Duration timeoutConexao,
                                          @Value("${rede-aerea.timeout-leitura}") Duration timeoutLeitura) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(timeoutConexao).build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
        fabrica.setReadTimeout(timeoutLeitura);
        return restClientBuilderBalanceado.baseUrl(url).requestFactory(fabrica).build();
    }
}
