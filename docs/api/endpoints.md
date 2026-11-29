# API REST — operações, parâmetros, requisições e respostas

Guia da API com exemplos. Especificações formais (OpenAPI 3), uma por serviço:
[`gestao-planos.openapi.yaml`](gestao-planos.openapi.yaml), [`cadastro-rede.openapi.yaml`](cadastro-rede.openapi.yaml) e [`registro-aprovacoes.openapi.yaml`](registro-aprovacoes.openapi.yaml). Mensagem assíncrona: [`mensagem-plano-aprovado.md`](mensagem-plano-aprovado.md).

Base: **`http://localhost:8081`** (API Gateway). Datas no formato `AAAA-MM-DDTHH:mm:ss`, sem fuso, interpretadas em America/Sao_Paulo.

**Usuário:** as operações que alteram ou validam planos exigem o cabeçalho `X-Usuario` (ex.: `X-Usuario: demo`). Sem ele: `401`. Plano de outro usuário: `403`. Os planos da carga inicial pertencem a `demo`. Consultas não exigem o cabeçalho.

| Caminho no gateway | Serviço |
|---|---|
| `/api/planos/**`, `/api/pilotos/**`, `/api/aeronaves/**`, `/api/disponibilidade/**`, `/api/admin/**`, `/` | gestão dos planos |
| `/api/aeroportos/**`, `/api/aerovias/**` | cadastro da rede aérea (`/aeroportos`, `/aerovias` no serviço) |
| `/api/registros/**` | registro das aprovações (`/registros` no serviço) |

O roteiro completo de demonstração está em [`planos-de-voo.postman_collection.json`](planos-de-voo.postman_collection.json) (Postman → Import).

## Rede aérea, pilotos e aeronaves

Aeroportos e aerovias pertencem ao microsserviço **cadastro-rede** (carga inicial própria); pilotos e aeronaves continuam na gestão (migração V3). Todos podem receber novos itens pela API.

| Método | Rota | Caso de uso | Sucesso | Erros |
|---|---|---|---|---|
| GET | `/api/aeroportos` | UC01 Consultar aeroportos | `200` lista de `{codigo, nome, quantidadeVagas, vagas[]}` | |
| GET | `/api/aeroportos/{codigo}` e `/api/aeroportos/{codigo}/vagas` | Consultar um aeroporto / vagas cadastradas | `200` | 404 |
| POST | `/api/aeroportos` | UC01 Cadastrar aeroporto | `201` + `Location` | 400, 409 |
| GET | `/api/aerovias[?origem=&destino=]` | UC02 Consultar aerovias (filtros opcionais) | `200` lista de `{id, origem, destino, distanciaKm}` | |
| GET | `/api/aerovias/{id}` | Consultar uma aerovia | `200` | 404 |
| POST | `/api/aerovias` | UC02 Cadastrar aerovia | `201` + `Location` | 400, 404, 409 |
| GET | `/api/pilotos` | UC03 Consultar pilotos | `200` lista de `{id, nome}` | |
| POST | `/api/pilotos` | UC03 Cadastrar piloto | `201` + `Location` | 400, 409 |
| GET | `/api/aeronaves` | UC04 Consultar aeronaves | `200` lista com `prefixo, categoria, velocidadeCruzeiroKmH, autonomiaNominalKm` e os campos da categoria | |
| POST | `/api/aeronaves` | UC04 Cadastrar aeronave | `201` + `Location` | 400, 409 |

Erros dos cadastros: `409` quando o código, id ou prefixo já existe (nada é sobrescrito; aerovias são imutáveis); `404` quando a aerovia referencia aeroporto inexistente; `400` para campo faltando ou inválido (vagas e quantidadeVagas juntos ou nenhum dos dois, vaga não positiva, distância ou velocidade não positivas, origem igual ao destino, campos que não combinam com a categoria).

### Cadastrar aeroporto (AeroportoRequest)

```json
{ "codigo": "SSA", "nome": "Aeroporto de Salvador", "quantidadeVagas": 30 }
```

ou, com as vagas identificadas uma a uma:

```json
{ "codigo": "REC", "nome": "Aeroporto do Recife", "vagas": [1, 2, 3, 10] }
```

### Cadastrar aerovia (AeroviaRequest)

```json
{ "id": "R9", "origem": "POA", "destino": "SSA", "distanciaKm": 2340 }
```

### Cadastrar piloto (PilotoRequest)

```json
{ "id": 105, "nome": "Cmte. Joana Lima" }
```

### Cadastrar aeronave (AeronaveRequest)

`categoria`: `PARTICULAR`, `COMERCIAL_PASSAGEIROS` ou `COMERCIAL_CARGA`. Cada categoria exige os seus campos e não aceita os das outras:

| Categoria | Obrigatórios além de prefixo, velocidade e autonomia |
|---|---|
| `PARTICULAR` | `empresaManutencao` |
| `COMERCIAL_PASSAGEIROS` | `companhiaAerea`, `capacidadeMaximaPassageiros` |
| `COMERCIAL_CARGA` | `companhiaAerea`, `capacidadeMaximaToneladas` |

```json
{ "prefixo": "PR-PAX", "categoria": "COMERCIAL_PASSAGEIROS", "velocidadeCruzeiroKmH": 840,
  "autonomiaNominalKm": 4000, "companhiaAerea": "LATAM", "capacidadeMaximaPassageiros": 180 }
```

## Disponibilidade (não reserva nada)

| Método | Rota | Caso de uso |
|---|---|---|
| GET | `/api/disponibilidade/aerovias/{aeroviaId}/altitudes?inicio=&fim=[&aeronave=]` | UC09 |
| GET | `/api/disponibilidade/aeroportos/{codigo}/vagas?inicio=&fim=` | UC10 |

Altitudes: devolve as altitudes de 25.000 a 35.000 pés livres em **todos** os slots do período. Com `aeronave=<prefixo>`, aplica também as regras da categoria.

```json
{ "aeroviaId": "R1", "inicio": "2027-01-15T08:00:00", "fim": "2027-01-15T09:00:00",
  "altitudesDisponiveis": [25000, 26000, 27000, 28000, 30000, 31000, 32000, 33000, 34000, 35000] }
```

Vagas: `{ "aeroportoCodigo": "CWB", "inicio": ..., "fim": ..., "quantidadeDisponivel": 25, "vagasDisponiveis": [2, 3, ...] }`

## Planos de voo

| Método | Rota | Caso de uso | Sucesso | Erros |
|---|---|---|---|---|
| POST | `/api/planos` | UC05 Criar | `201` + `Location` | 400, 404 |
| PUT | `/api/planos/{id}` | UC06 Editar dados | `200` | 400, 404, 409 |
| PUT | `/api/planos/{id}/percurso` | UC07/UC08 Definir percurso e trechos | `200` | 400, 404, 409 |
| POST | `/api/planos/{id}/validacao` | UC11 Validar | `200` `{valido, erros}` | 404, 409 |
| POST | `/api/planos/{id}/aprovacao` | UC12 Aprovar | `200` | 404, 409, 422 |
| GET | `/api/planos/{id}` | UC13 Consultar | `200` | 404 |
| GET | `/api/planos[?situacao=]` | UC14 Listar por situação | `200` | 400 |
| GET | `/api/planos/{id}/reservas` | Reservas do plano | `200` | 404 |
| POST | `/api/planos/{id}/abandono` | UC15 Abandonar | `200` | 404, 409 |
| POST | `/api/planos/{id}/cancelamento` | UC16 Cancelar | `200` | 404, 409 |

`situacao`: `EM_EDICAO`, `APROVADO`, `CANCELADO`, `ABANDONADO`. Todas as operações `POST`/`PUT` acima exigem `X-Usuario` (401) e, exceto criar, que o usuário seja o criador do plano (403). Qualquer operação que precise de aeroportos ou aerovias responde `503` se o cadastro estiver indisponível.

## Registro das aprovações e operação

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/registros` | Lista os registros históricos (resumo) |
| GET | `/api/registros/planos/{planoId}` | Registro de um plano com a cópia da mensagem (`aprovacao`); 404 se ainda não registrado |
| GET | `/api/registros/diagnostico` | Registros, repetições ignoradas, mensagens na fila e na fila de falhas |
| POST | `/api/registros/falhas/reprocessamento` | Devolve a fila de falhas para a fila principal |
| GET | `/api/admin/outbox` | Situação da publicação das aprovações (tentativas, publicado em, último erro) |
| POST | `/api/admin/outbox/publicacao` | Publica as pendentes agora |
| POST | `/api/admin/outbox/{planoId}/reenvio` | Publica de novo a mesma mensagem (mesmo `eventoId`) |

### Criar ou editar (PlanoRequest)

```json
{ "pilotoId": 103, "prefixoAeronave": "PT-AZU", "origem": "POA", "destino": "CWB",
  "partidaPrevista": "2027-01-15T11:00:00" }
```

Ao trocar a aeronave na edição, as chegadas dos trechos são recalculadas.

### Definir percurso (PercursoRequest)

Substitui o percurso inteiro (adicionar, remover e reordenar = enviar a nova lista). A chegada **não** é enviada: o sistema calcula `entrada + ceil(distância / velocidade × 3600 s)`.

```json
{ "trechos": [
  { "aeroviaId": "R1", "altitude": 30000, "entradaPrevista": "2027-01-15T11:00:00", "tipoPassagem": "SOBREVOO" },
  { "aeroviaId": "R4", "altitude": 30000, "entradaPrevista": "2027-01-15T11:25:38", "tipoPassagem": "POUSO",
    "permanenciaMinutos": 30, "vagaPretendida": 7 }
] }
```

Em `POUSO`, `permanenciaMinutos` (≥ 1) e `vagaPretendida` são obrigatórios; em `SOBREVOO`, não devem ser enviados (400).

### Resposta de plano (PlanoResponse)

```json
{ "id": 100, "situacao": "EM_EDICAO", "pilotoId": 103, "pilotoNome": "Cmte. Daniel Oliveira",
  "prefixoAeronave": "PT-AZU", "categoriaAeronave": "COMERCIAL_PASSAGEIROS",
  "origem": "POA", "destino": "CWB", "partidaPrevista": "2027-01-15T11:00:00",
  "chegadaPrevistaDestino": "2027-01-15T11:42:56",
  "trechos": [ { "ordem": 1, "aeroviaId": "R1", "origem": "POA", "destino": "FLN", "distanciaKm": 363,
                 "altitude": 30000, "entradaPrevista": "2027-01-15T11:00:00",
                 "chegadaPrevista": "2027-01-15T11:25:38", "duracaoSegundos": 1538, "tipoPassagem": "SOBREVOO" } ] }
```

### Validação

`200` sempre que o plano existir e estiver em edição — o corpo diz se é válido:

```json
{ "planoId": 6, "valido": false,
  "erros": ["Trecho 1 (R1): aerovia R1 a 29000 pés indisponível nos slots [2027-01-15 08:00–09:00] (reservado por outro plano aprovado)."] }
```

### Aprovação

Exige partida estritamente futura. Revalida, grava **todas** as reservas e muda para `APROVADO` numa única transação. Se o plano for inválido, responde `422` com a lista de erros; se outro plano reservar o recurso no meio do caminho, `409`. Em ambos os casos nenhuma reserva permanece e o plano continua `EM_EDICAO`.

### Reservas do plano

```json
[ { "id": 1, "planoId": 1, "tipo": "ALTITUDE_AEROVIA", "aeroviaId": "R1", "altitude": 29000,
    "inicioSlot": "2027-01-15T08:00:00", "fimSlot": "2027-01-15T09:00:00" },
  { "id": 3, "planoId": 1, "tipo": "VAGA_AEROPORTO", "aeroportoCodigo": "CWB", "vaga": 1,
    "inicioSlot": "2027-01-15T08:00:00", "fimSlot": "2027-01-15T09:00:00" } ]
```

## Erros

Corpo padronizado: `{ "status": 409, "erro": "Conflict", "mensagem": "...", "detalhes": [...] }`

| Código | Quando |
|---|---|
| 400 | JSON ilegível, data fora do formato, campo obrigatório ausente, pouso sem permanência, período com início ≥ fim |
| 401 | Cabeçalho `X-Usuario` ausente numa operação sobre plano |
| 403 | Plano pertence a outro usuário |
| 404 | Plano, piloto, aeronave, aeroporto ou aerovia inexistente |
| 409 | Operação não permitida na situação atual (alterar/validar/aprovar plano que não está em edição, cancelar plano não aprovado ou já executado, aprovar com partida passada) ou conflito de reserva concorrente |
| 422 | Aprovação recusada porque o plano não passa na validação (`detalhes` traz os erros) |
| 503 | Cadastro da rede aérea indisponível ou sem resposta (a gestão não valida nem aprova sem esses dados); no gateway, nenhuma instância disponível do serviço de destino |
