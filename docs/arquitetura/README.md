# Arquitetura — Sistema de Gestão de Planos de Voo (parte 2: microsserviços)

Três aplicações de negócio independentes atrás de um **API Gateway**, com **Eureka** para registro e descoberta e **RabbitMQ** para o registro assíncrono das aprovações. Cada aplicação tem o próprio banco. As decisões e alternativas estão em [`decisoes/decisoes.md`](decisoes/decisoes.md) (D1–D18 da parte 1, D19–D32 da parte 2); os modelos de domínio em [`../dominio`](../dominio); a evolução etapa a etapa em [`../parte2`](../parte2).

Diagramas em PlantUML (biblioteca C4 padrão). Para regenerar: `java -jar plantuml.jar -tpng docs/arquitetura/c4/*.puml`.

## Aplicações

| Aplicação | Pasta | Porta | Responsabilidade | Banco |
| --- | --- | --- | --- | --- |
| API Gateway | `infra/api-gateway` | 8081 | Entrada única; rotas explícitas `lb://` resolvidas pelo Eureka | — |
| Eureka | `infra/eureka-server` | 8761 | Catálogo de instâncias | — |
| Gestão dos planos | `gestao-planos` | 8091 | Pilotos, aeronaves, planos, validação, aprovação, abandono, cancelamento, reservas, propriedade, outbox das aprovações | H2 `gestao-planos/data` |
| Cadastro da rede aérea | `cadastro-rede` | 8092 | Aeroportos, vagas cadastradas, aerovias | H2 `cadastro-rede/data` |
| Registro das aprovações | `registro-aprovacoes` | 8093 | Histórico das aprovações recebidas pelo RabbitMQ | H2 `registro-aprovacoes/data` |
| RabbitMQ | `infra/docker-compose.yml` | 5672 / 15672 | Exchange `planos.eventos`, fila `registro.planos-aprovados` e fila de falhas | volume Docker |

## C4 — Nível 1: Contexto

![Contexto](c4/c4-1-contexto.png)

## C4 — Nível 2: Contêineres

![Contêineres](c4/c4-2-containers.png)

| Comunicação | Tipo | Detalhe |
| --- | --- | --- |
| Cliente → Gateway | HTTP/JSON | Porta 8081, caminhos `/api/...`, cabeçalho `X-Usuario` |
| Gateway → aplicações | HTTP | `lb://gestao-planos`, `lb://cadastro-rede`, `lb://registro-aprovacoes`; reescreve `/api/aeroportos`, `/api/aerovias`, `/api/registros` |
| Gestão → Cadastro | HTTP/JSON síncrono | `RestClient` balanceado, timeouts 2 s / 3 s; 404 = não existe, falha = 503 |
| Gestão → RabbitMQ → Registro | AMQP assíncrono | Outbox + publisher confirms; fila durável; consumidor idempotente; DLQ |
| Aplicações → Eureka | HTTP | Registro (renovação a cada 5 s) e descoberta |

## C4 — Nível 3: Componentes

### Gestão dos planos

![Componentes da gestão](c4/c4-3-componentes.png)

Mesma organização hexagonal da parte 1 (`domain`, `application.port.in/out`, `application.usecase`, `adapter.in`, `adapter.out`). O que mudou na parte 2 ficou concentrado em adaptadores:

```
application.port.out.RedeAereaPort            contrato da rede aérea (etapa 1)
application.port.out.NotificacaoAprovacaoPort contrato da comunicação da aprovação (etapa 1)
application.event.AprovacaoEfetivada           conteúdo da mensagem v1
adapter.in.rest.seguranca.Usuario              identificação pelo cabeçalho X-Usuario
adapter.in.agendamento                         tarefas periódicas da outbox
adapter.out.rede.RedeAereaHttpAdapter          HTTP para o cadastro (etapa 3)
adapter.out.mensageria                         outbox, processador, canal RabbitMQ, topologia (etapa 4)
src/main/java/db/migration/V7__...             retirada do cadastro local (etapa 3)
```

### Cadastro da rede aérea

![Componentes do cadastro](c4/c4-3-componentes-cadastro.png)

### Registro das aprovações

![Componentes do registro](c4/c4-3-componentes-registro.png)

Cadastro e registro seguem o mesmo estilo (portas de entrada e saída, adaptadores REST, JPA e mensageria), em versão menor porque têm poucas regras.

## Diagrama dinâmico — aprovação e registro

![Aprovação](c4/c4-dinamico-aprovacao.png)

Passos 1–7 acontecem numa requisição e numa transação local: se faltar dado da rede aérea ou houver conflito, nada é reservado nem registrado. Passos 8–11 acontecem depois (consistência eventual): a outbox é publicada a cada 2 s até o broker confirmar, e o registro grava uma única vez por `eventoId`.

## Como a arquitetura atende ao enunciado da parte 2

- **Isolamento de responsabilidades:** cada serviço tem domínio, API e banco próprios; nenhuma aplicação lê tabelas de outra.
- **Contratos de integração:** OpenAPI de cada serviço e contrato da mensagem em [`../api`](../api).
- **Propriedade dos dados:** a rede aérea é do cadastro; ocupação, reservas e planos são da gestão; o histórico é do registro.
- **Preservação das regras:** casos de uso e domínio da gestão não mudaram nas etapas 2 a 4; os testes da parte 1 continuam passando.
- **Consequências da distribuição:** timeouts e 503 na integração síncrona; outbox, confirmação do broker, idempotência e fila de falhas na assíncrona.
