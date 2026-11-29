# Etapa 2 — Gateway e servidor de nomes ao redor do monólito

Nesta etapa a gestão dos planos ainda contém toda a lógica de negócio (inclusive a rede aérea). Foram acrescentados o **Eureka** (servidor de nomes) e o **API Gateway** (Spring Cloud Gateway), e o cliente externo passou a usar somente o gateway.

## 1. Organização do repositório

| Pasta | Aplicação | Porta | Papel |
| --- | --- | --- | --- |
| `infra/eureka-server` | Eureka | 8761 | Catálogo das instâncias (registro e descoberta). Painel em http://localhost:8761 |
| `infra/api-gateway` | Gateway | 8081 | Ponto de entrada único; rotas explícitas resolvidas pelo Eureka |
| `gestao-planos` | Gestão dos planos | 8091 | O monólito da parte 1, agora registrado no Eureka |

O `pom.xml` da raiz só agrega os módulos para compilar e testar tudo com `./mvnw test`. Cada aplicação continua independente (próprio `pom.xml`, configuração e banco).

## 2. Portas publicadas e como o ambiente foi organizado

- **Publicada para clientes:** somente a **8081** (gateway). A coleção Postman usa `baseUrl = http://localhost:8081`.
- **Painel do Eureka:** 8761, para observar registro e descoberta.
- **Aplicações de negócio:** escutam apenas em `127.0.0.1` (`server.address`), ou seja, não ficam acessíveis por outras máquinas. Continuam acessíveis na própria máquina para depuração e para clientes HTTP independentes (exigido para o cadastro na etapa 3). O gateway não elimina esse acesso direto; ele organiza a entrada e esconde host e porta de quem usa a API.
- **Variáveis:** `PORTA` (porta da instância), `EUREKA_URL` e `BIND_ADDRESS` permitem mudar a configuração sem editar arquivos.

## 3. Fluxo de acesso e descoberta

```mermaid
sequenceDiagram
    participant G as Gestão (8091)
    participant E as Eureka (8761)
    participant GW as Gateway (8081)
    participant C as Cliente (Postman)
    G->>E: registra gestao-planos (renova a cada 5 s)
    GW->>E: busca o catálogo (a cada 5 s)
    C->>GW: GET /api/planos/7
    GW->>GW: rota gestao-planos -> lb://gestao-planos
    GW->>G: GET /api/planos/7 (instância escolhida pelo balanceador)
    G-->>GW: 200 + JSON
    GW-->>C: 200 + JSON (mesmo corpo e mesmos códigos de erro)
```

O Eureka nunca recebe a requisição de negócio: ele só informa ao gateway em que endereço está cada instância.

## 4. Rotas explícitas

| Rota | Caminhos | Destino |
| --- | --- | --- |
| `gestao-planos` | `/`, `/api/planos/**`, `/api/pilotos/**`, `/api/aeronaves/**`, `/api/disponibilidade/**` | `lb://gestao-planos` |
| `rede-aerea` | `/api/aeroportos/**`, `/api/aerovias/**` | `lb://gestao-planos` nesta etapa; muda para o cadastro na etapa 3 |

O localizador automático de rotas está desligado: um caminho que não está na tabela responde 404 no gateway. Nesta etapa não é preciso adaptar caminhos, porque a gestão já usa `/api/...`. A adaptação aparece na etapa 3 (o cadastro expõe `/aeroportos` e o gateway reescreve `/api/aeroportos`).

## 5. Preservação das operações, erros e regras de acesso

- O gateway repassa método, corpo, parâmetros e cabeçalhos sem alteração, então os códigos 400/401/403/404/409/422 e os corpos de erro são os mesmos da gestão.
- O cabeçalho `X-Usuario` é repassado; a regra "somente o criador opera sobre o plano" continua sendo aplicada pela gestão. Não há provedor de identidade (não exigido): `X-Usuario` identifica o usuário, mas não o autentica.
- Requisições `GET` que falham por erro de servidor ou de conexão são repetidas até 2 vezes (filtro `Retry`), o que permite trocar de instância quando há mais de uma.

## 6. Comportamento quando o destino não está disponível

| Situação | O que o cliente recebe |
| --- | --- |
| Nenhuma instância registrada (gestão parada há mais de ~15 s) | **503 Service Unavailable** do gateway |
| Instância ainda no catálogo mas parada (primeiros segundos) | erro **5xx** do gateway (conexão recusada) até o Eureka remover a instância |
| Instância lenta (mais de 15 s) | **504 Gateway Timeout** |

Os intervalos curtos de renovação (5 s), expiração (15 s) e limpeza (5 s) foram escolhidos para a demonstração; em produção usam-se os padrões (30 s/90 s) com autopreservação ligada.

## 7. Como demonstrar

1. `.\scripts\iniciar.ps1` (ou iniciar Eureka, gestão e gateway nessa ordem).
2. Abrir http://localhost:8761: aparecem `GESTAO-PLANOS` e `API-GATEWAY`.
3. No Postman, com `baseUrl = http://localhost:8081`, rodar a coleção: mesmas respostas da parte 1.
4. Subir uma segunda instância da gestão: `.\mvnw.cmd -pl gestao-planos spring-boot:run "-Dspring-boot.run.arguments=--server.port=8094"`. As duas aparecem no Eureka e o gateway distribui as requisições.
5. Parar todas as instâncias da gestão e repetir um `GET /api/planos`: o gateway responde 503.
