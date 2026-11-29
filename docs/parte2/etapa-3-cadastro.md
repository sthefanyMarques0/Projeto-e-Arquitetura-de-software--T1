# Etapa 3 — Extração do cadastro de aeroportos e aerovias

O microsserviço **cadastro-rede** (porta 8092) passou a ser o dono dos aeroportos, das vagas cadastradas e das aerovias. A gestão dos planos deixou de ter essas tabelas e consulta o cadastro por **HTTP síncrono (JSON)**, através da porta `RedeAereaPort` preparada na etapa 1.

## 1. O novo serviço

- Pacotes no mesmo estilo hexagonal da gestão: `domain`, `application.port.in/out`, `application.usecase`, `adapter.in.rest`, `adapter.out.persistence`.
- Banco próprio: H2 em arquivo `cadastro-rede/data/cadastro-rede.mv.db`, criado e carregado pelo Flyway (`V1__criar_esquema.sql`, `V2__carga_inicial.sql`).
- Carga inicial: POA, FLN, CWB e GRU com as vagas numeradas de 1 até a quantidade da parte 1 (41, 16, 26 e 115) e as aerovias R1 a R8 com as mesmas distâncias. O Flyway executa a carga uma única vez: reinícios não duplicam nem sobrescrevem o que foi incluído pela API.
- Regras: código/identificador repetido → 409 (nunca substitui); aerovia exige origem e destino cadastrados **no próprio serviço** (404 se não existirem) e diferentes entre si (400). Não há alteração nem exclusão.
- Contrato completo: [cadastro-rede.openapi.yaml](../api/cadastro-rede.openapi.yaml).

| Operação | Caminho no serviço | Pelo gateway |
| --- | --- | --- |
| Listar / incluir aeroportos | `GET/POST /aeroportos` | `/api/aeroportos` |
| Consultar um aeroporto | `GET /aeroportos/{codigo}` | `/api/aeroportos/{codigo}` |
| Vagas cadastradas | `GET /aeroportos/{codigo}/vagas` | `/api/aeroportos/{codigo}/vagas` |
| Listar (filtro `origem`, `destino`) / incluir aerovias | `GET/POST /aerovias` | `/api/aerovias` |
| Consultar uma aerovia | `GET /aerovias/{id}` | `/api/aerovias/{id}` |

O cadastro usa caminhos próprios, sem o prefixo `/api`, porque seu contrato não pertence à gestão. O gateway adapta `/api/aeroportos/**` → `/aeroportos/**` com o filtro `RewritePath`; para o cliente externo os caminhos não mudaram.

## 2. Integração com a gestão

- `RedeAereaHttpAdapter` implementa `RedeAereaPort` com um `RestClient` **balanceado** (`@LoadBalanced`): a URL `http://cadastro-rede` é resolvida pelo Eureka para uma instância registrada. Detalhes de HTTP, descoberta, DTOs de transporte e tratamento de falhas ficam só nesse adaptador e em `RedeAereaHttpConfig`.
- Limites de espera: `rede-aerea.timeout-conexao=2s` e `rede-aerea.timeout-leitura=3s` (em `application.properties`).
- Casos de uso e domínio não mudaram.

### Comportamento de erro documentado

| Resposta do cadastro | Na gestão | Para o cliente da gestão |
| --- | --- | --- |
| 200 | dado convertido para o domínio | operação segue normalmente |
| 404 | `Optional.empty()` | **404** ("Aeroporto XXX não encontrado") |
| conexão recusada, tempo esgotado, 5xx, nenhuma instância no Eureka | `RedeAereaIndisponivelException` | **503 Service Unavailable** com a causa |

Como a aprovação revalida o plano usando a rede aérea **antes** de gravar qualquer reserva, um plano nunca é aprovado com dados que não puderam ser obtidos: a exceção desfaz a transação, o plano continua `EM_EDICAO` e nada é reservado. Validar, criar e editar planos também respondem 503 nesse caso.

## 3. Separação dos dados e preservação dos planos

- **Antes:** `planos_de_voo`, `trechos` e `reservas` tinham chaves estrangeiras para `aeroportos` e `aerovias`, no mesmo banco.
- **Depois:** a migração Java `V7__retirar_cadastro_local_da_rede` remove essas chaves (os nomes foram gerados pelo H2 e são lidos do catálogo) e apaga as tabelas `aeroportos` e `aerovias` da gestão. Não há segundo cadastro mestre.
- **Referências locais:** planos, trechos e reservas continuam guardando os **identificadores** (`origem_codigo`, `aerovia_id`, `aeroporto_codigo`, `vaga`) como colunas simples. Os dados completos são obtidos do cadastro quando o plano é lido.
- **Planos e reservas existentes:** nenhuma linha de plano, trecho ou reserva foi alterada. Como a carga inicial do cadastro usa os mesmos códigos e números de vaga da parte 1, todas as referências continuam válidas.
- **Cadastro x ocupação:** a existência da vaga (número) é do cadastro; a ocupação por slot (tabela `reservas`, com as restrições `UNIQUE`) continua na gestão.
- Nenhuma aplicação acessa o banco da outra.

## 4. Testes

- `cadastro-rede`: `CadastroRedeAereaTest` (carga inicial, inclusão, duplicados, aerovia exige aeroportos, filtros), `ContratoHttpCadastroTest` (caminhos, campos e códigos HTTP), `RedeAereaDominioTest`.
- `gestao-planos`: `RedeAereaHttpAdapterTest` (mapeamento JSON, 404 → vazio, 503 e conexão recusada → indisponível); `CadastroIndisponivelTest` (sem cadastro não valida nem aprova, e nada é reservado). Os demais testes da gestão usam `RedeAereaEmMemoria`, com os mesmos dados da carga inicial do cadastro.

## 5. Como demonstrar

1. Subir Eureka, cadastro, gestão e gateway (`.\scripts\iniciar.ps1`).
2. Pelo gateway: `POST /api/aeroportos` (SSA) e `POST /api/aerovias` (R9 POA→SSA); consultar `GET /api/aerovias?origem=POA`.
3. **Cliente independente:** `GET http://localhost:8092/aeroportos/SSA` direto no serviço, sem gateway e sem a gestão.
4. Criar e validar um plano que usa R9 e pousa em SSA: os dados vieram do cadastro por HTTP.
5. Parar o cadastro e validar o plano 7: **503**. Aprovar: **503**, e `GET /api/planos/7/reservas` continua vazio. Subir o cadastro de novo: a validação volta a funcionar.
