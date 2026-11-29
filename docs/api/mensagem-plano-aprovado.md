# Contrato da mensagem "plano aprovado" (versão 1)

Produtor: **gestao-planos** (outbox transacional). Consumidor: **registro-aprovacoes**.

## Quando é produzida

Somente quando uma aprovação é **efetivada**: o plano passou na revalidação, todas as reservas foram gravadas e o plano mudou para `APROVADO`, na mesma transação. Criar, editar e validar planos, e aprovações que falham, **não** produzem mensagem. Os planos aprovados da carga inicial entram no mesmo fluxo ao iniciar a gestão. Cancelamentos não produzem mensagem (não exigido): o registro da aprovação continua.

## Topologia RabbitMQ

| Elemento | Nome | Características |
| --- | --- | --- |
| Exchange | `planos.eventos` | topic, durável |
| Chave de roteamento | `plano.aprovado` | |
| Fila do registro | `registro.planos-aprovados` | durável; rejeitadas vão para a DLX |
| Exchange de falhas | `planos.eventos.dlx` | direct, durável |
| Fila de falhas | `registro.planos-aprovados.dlq` | durável, chave `plano.aprovado.falha` |

As duas aplicações declaram a mesma topologia ao conectar (idempotente). Assim a fila existe mesmo que o consumidor nunca tenha sido iniciado.

## Propriedades AMQP

| Propriedade | Valor |
| --- | --- |
| `content_type` | `application/json` |
| `content_encoding` | `UTF-8` |
| `message_id` | igual a `eventoId` |
| `delivery_mode` | 2 (persistente) |
| cabeçalho `tipo` | `PlanoAprovado` |
| cabeçalho `versaoContrato` | `1` |
| cabeçalho `planoId` | identificador do plano |

## Corpo (JSON)

| Campo | Tipo | Descrição |
| --- | --- | --- |
| `eventoId` | string (UUID) | Identificador único e **estável**: derivado do plano (um plano é aprovado no máximo uma vez). Reenvios usam o mesmo valor. |
| `versaoContrato` | inteiro | `1`. O consumidor rejeita versões que não conhece. |
| `planoId` | inteiro | Identificador do plano na gestão |
| `aprovadoEm` | data-hora | Instante da aprovação (`AAAA-MM-DDTHH:mm:ss`, America/Sao_Paulo) |
| `criador` | string | Usuário que criou e aprovou o plano |
| `piloto` | objeto | `id`, `nome` |
| `aeronave` | objeto | `prefixo`, `categoria` (`PARTICULAR`, `COMERCIAL_PASSAGEIROS`, `COMERCIAL_CARGA`), `velocidadeCruzeiroKmH`, `autonomiaNominalKm`, `companhiaAerea`, `empresaManutencao`, `capacidadeMaximaPassageiros`, `capacidadeMaximaToneladas` (os que não se aplicam à categoria vêm `null`) |
| `origem`, `destino` | string | Códigos dos aeroportos |
| `partidaPrevista` | data-hora | |
| `chegadaPrevistaDestino` | data-hora | Chegada calculada do último trecho |
| `trechos` | lista | Em ordem: `ordem`, `aeroviaId`, `origem`, `destino`, `distanciaKm`, `altitude`, `entradaPrevista`, `chegadaPrevista` (calculada), `tipoPassagem` (`SOBREVOO`/`POUSO`), `vagaPretendida` e `permanenciaMinutos` (só em pouso) |

Não há credenciais nem senhas na mensagem. Campos novos podem ser acrescentados sem mudar a versão (o consumidor ignora campos desconhecidos); mudanças incompatíveis exigem nova versão.

## Exemplo

```json
{
  "eventoId": "8d3c3f0e-8c0e-3a6f-9a55-6c3f7a4b1e02",
  "versaoContrato": 1,
  "planoId": 7,
  "aprovadoEm": "2027-01-14T12:00:00",
  "criador": "demo",
  "piloto": {"id": 104, "nome": "Cmte. Mariana Souza"},
  "aeronave": {"prefixo": "PP-GLO", "categoria": "COMERCIAL_PASSAGEIROS", "velocidadeCruzeiroKmH": 850.00,
               "autonomiaNominalKm": 4500.00, "companhiaAerea": "Gol Transportes Aéreos", "empresaManutencao": null,
               "capacidadeMaximaPassageiros": 186, "capacidadeMaximaToneladas": null},
  "origem": "GRU",
  "destino": "CWB",
  "partidaPrevista": "2027-01-15T16:00:00",
  "chegadaPrevistaDestino": "2027-01-15T16:25:25",
  "trechos": [
    {"ordem": 1, "aeroviaId": "R7", "origem": "GRU", "destino": "CWB", "distanciaKm": 360.00, "altitude": 31000,
     "entradaPrevista": "2027-01-15T16:00:00", "chegadaPrevista": "2027-01-15T16:25:25",
     "tipoPassagem": "POUSO", "vagaPretendida": 10, "permanenciaMinutos": 30}
  ]
}
```
(valores ilustrativos)

## Garantias e responsabilidades

| Lado | Garantia |
| --- | --- |
| Produtor | A intenção de envio é gravada na transação da aprovação (outbox). Uma tentativa só vira "publicada" depois da confirmação do broker (publisher confirms) e se a mensagem foi roteada para uma fila (mandatory). Falhas ficam pendentes e são repetidas a cada 2 s. Pode haver **mais de uma entrega** da mesma mensagem. |
| Broker | Fila durável + mensagem persistente: sobrevive a reinícios do RabbitMQ. |
| Consumidor | Confirma o consumo **somente depois** de gravar. Idempotente por `eventoId` e por `planoId`. Mensagem fora do contrato ou com falha de gravação vai para a fila de falhas, nunca é confirmada como processada. |
