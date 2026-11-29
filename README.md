# Sistema de Gestão de Planos de Voo — Trabalho Final PAS (parte 2: microsserviços)

Backend em **Java 25 + Spring Boot 4.1 + Spring Cloud 2025.1** formado por três aplicações de negócio, **API Gateway**, **Eureka** e **RabbitMQ**:

| Aplicação | Pasta | Porta | Papel |
|---|---|---|---|
| API Gateway | `infra/api-gateway` | **8081** | Entrada única dos clientes |
| Eureka | `infra/eureka-server` | 8761 | Registro e descoberta (painel web) |
| Gestão dos planos | `gestao-planos` | 8091 | Planos, reservas, pilotos, aeronaves, propriedade, outbox das aprovações |
| Cadastro da rede aérea | `cadastro-rede` | 8092 | Aeroportos, vagas cadastradas, aerovias |
| Registro das aprovações | `registro-aprovacoes` | 8093 | Histórico das aprovações recebidas pelo RabbitMQ |
| RabbitMQ | `infra/docker-compose.yml` | 5672 / 15672 | Fila durável das aprovações e fila de falhas |

> **Data de referência: `2027-01-15`.** Os planos da carga inicial e as demonstrações de disponibilidade e conflito usam essa data. Ela fica no futuro durante o semestre, então aprovação e cancelamento funcionam com o relógio real.

A evolução foi feita em **quatro etapas**, marcadas por tags Git: `etapa-1` (monólito preparado), `etapa-2` (gateway e Eureka), `etapa-3` (cadastro extraído), `etapa-4` (registro assíncrono). Documentação de cada etapa em [`docs/parte2`](docs/parte2). A parte 1 corresponde ao commit anterior à tag `etapa-1`.

## Pré-requisitos

- **JDK 25** com `JAVA_HOME` apontando para ele (`java -version` mostra 25). No PowerShell, por sessão:
  ```powershell
  $env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -Filter "jdk-25*")[0].FullName
  $env:Path = "$env:JAVA_HOME\bin;$env:Path"
  ```
- **Docker Desktop** (só para o RabbitMQ).
- Internet na primeira execução: o Maven Wrapper baixa o Maven e as dependências. Não é preciso instalar Maven nem banco (H2 embutido, um arquivo por aplicação).

## Compilar e testar

```bash
./mvnw clean test          # Linux/macOS — todas as aplicações
.\mvnw.cmd clean test      # Windows
```

Os testes não precisam de RabbitMQ, Eureka nem dos outros serviços (H2 em memória; integrações substituídas por dublês).

| Aplicação | Testes |
|---|---|
| gestão | domínio (`domain/*Test`); regras da parte 1 (`PlanosDeVooIntegracaoTest`, `RoteiroDemonstracaoTest`, `CadastrosIntegracaoTest`); propriedade e notificação (`PropriedadeENotificacaoTest`); cadastro indisponível (`CadastroIndisponivelTest`); contrato HTTP com o cadastro (`RedeAereaHttpAdapterTest`); outbox e publicação recuperável (`OutboxDasAprovacoesTest`) |
| cadastro | carga inicial, inclusão, duplicados, filtros (`CadastroRedeAereaTest`); contrato HTTP (`ContratoHttpCadastroTest`); domínio |
| registro | consumo idempotente, cópia integral, mensagem fora do contrato (`ConsumidorPlanosAprovadosTest`) |
| gateway, Eureka | a aplicação sobe com a configuração |

## Executar

**Tudo de uma vez (Windows):** na raiz, `.\scripts\iniciar.ps1`. O script sobe o RabbitMQ (Docker) e abre uma janela para cada aplicação, na ordem Eureka → cadastro e registro → gestão → gateway.

**Manualmente**, nesta ordem, cada comando num terminal na raiz:

```bash
docker compose -f infra/docker-compose.yml up -d
./mvnw -pl infra/eureka-server spring-boot:run
./mvnw -pl cadastro-rede spring-boot:run
./mvnw -pl registro-aprovacoes spring-boot:run
./mvnw -pl gestao-planos spring-boot:run
./mvnw -pl infra/api-gateway spring-boot:run
```

Espere ~30 s até as quatro aplicações aparecerem em http://localhost:8761. A ordem não é obrigatória (todas tentam de novo até achar Eureka e RabbitMQ), mas assim a demonstração começa mais rápido.

- **Uma segunda instância** da gestão: `./mvnw -pl gestao-planos spring-boot:run "-Dspring-boot.run.arguments=--server.port=8094"` (o banco H2 é compartilhado com `AUTO_SERVER`).
- **Recomeçar do zero:** pare tudo e apague `gestao-planos/data`, `cadastro-rede/data` e `registro-aprovacoes/data`. Para esvaziar também as filas: `docker compose -f infra/docker-compose.yml down -v`.
- **Persistência:** cada aplicação tem seu H2 em arquivo; filas duráveis e mensagens persistentes no volume do RabbitMQ.
- **Painéis:** Eureka http://localhost:8761 · RabbitMQ http://localhost:15672 (planos / planos) · consoles H2 em `/h2-console` de cada aplicação (usuário `sa`, senha vazia).

### Se uma porta estiver ocupada

No Windows, algumas portas ficam reservadas pelo sistema mesmo sem processo usando (foi o caso da 8080). Para ver os intervalos reservados: `netsh interface ipv4 show excludedportrange protocol=tcp`. Qualquer aplicação aceita outra porta pela variável `PORTA` ou por `--server.port`; as aplicações de negócio se encontram pelo Eureka, então só a porta do gateway e a do Eureka (`EUREKA_URL`) precisam ser conhecidas.

## Usar a API

Sempre pelo gateway: `http://localhost:8081`.

- **Usuário:** operações sobre planos exigem o cabeçalho `X-Usuario` (planos da carga inicial pertencem a `demo`). Sem ele: 401; plano de outro usuário: 403.
- **Postman:** importe [`docs/api/planos-de-voo.postman_collection.json`](docs/api/planos-de-voo.postman_collection.json). Pastas 1–8: regras da parte 1; 9–13: parte 2.
- **Contratos:** [`gestao-planos.openapi.yaml`](docs/api/gestao-planos.openapi.yaml), [`cadastro-rede.openapi.yaml`](docs/api/cadastro-rede.openapi.yaml), [`registro-aprovacoes.openapi.yaml`](docs/api/registro-aprovacoes.openapi.yaml), mensagem [`mensagem-plano-aprovado.md`](docs/api/mensagem-plano-aprovado.md). Guia com exemplos: [`endpoints.md`](docs/api/endpoints.md).

```bash
curl http://localhost:8081/api/aerovias?origem=POA
curl -X POST -H "X-Usuario: demo" http://localhost:8081/api/planos/7/validacao
curl http://localhost:8081/api/registros
```

## Dados iniciais

| Aplicação | Migrações (Flyway, executadas uma vez) |
|---|---|
| cadastro | `V1` esquema; `V2` POA, FLN, CWB, GRU (vagas 1..41, 1..16, 1..26, 1..115) e aerovias R1–R8 |
| gestão | `V1` esquema; `V2` rede (removida pela `V7`); `V3` pilotos e aeronaves; `V4`/`V5` planos e reservas na data de referência; `V6` criador e instante da aprovação; `V7` (Java) retira o cadastro local; `V8` outbox |
| registro | `V1` tabela do histórico. Os planos aprovados da carga chegam **pelas mensagens**, enviados pela gestão ao subir |

Na data de referência, 6 das 8 aerovias (75%) estão ocupadas por planos aprovados, e ainda há altitudes e vagas livres.

## Documentação

- Arquitetura e C4 (contexto, contêineres, componentes de cada serviço, dinâmico): [`docs/arquitetura`](docs/arquitetura/README.md)
- Decisões (D1–D32, com alternativas e justificativas): [`docs/arquitetura/decisoes/decisoes.md`](docs/arquitetura/decisoes/decisoes.md)
- Modelos de domínio (gestão, cadastro, registro): [`docs/dominio`](docs/dominio/README.md)
- Etapas: [diagnóstico](docs/parte2/etapa-1-diagnostico.md) · [infraestrutura](docs/parte2/etapa-2-infraestrutura.md) · [cadastro](docs/parte2/etapa-3-cadastro.md) · [registro](docs/parte2/etapa-4-registro.md)
- Roteiro da demonstração (11 itens): [`docs/parte2/roteiro-demonstracao.md`](docs/parte2/roteiro-demonstracao.md)
- Enunciados: [parte 1](PAS_TF_2026_2_PlanosDeVoo.md) · [parte 2](PAS_TF_2026_2_PlanosDeVoo_Parte2_Microsservicos.md)
