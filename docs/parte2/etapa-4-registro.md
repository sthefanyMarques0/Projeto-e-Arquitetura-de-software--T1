# Etapa 4 — Registro assíncrono das aprovações

O microsserviço **registro-aprovacoes** (porta 8093) recebe, pelo RabbitMQ, todo plano cuja aprovação foi efetivada e guarda uma cópia histórica no próprio banco. A gestão é a produtora; o registro, o consumidor. O registro não participa da decisão de aprovação.

## 1. Visão geral

```mermaid
sequenceDiagram
    participant C as Cliente
    participant G as Gestão
    participant DB as Banco da gestão
    participant P as Processador da outbox
    participant MQ as RabbitMQ
    participant R as Registro
    participant DR as Banco do registro
    C->>G: POST /api/planos/7/aprovacao
    G->>DB: [uma transação] reservas + plano APROVADO + linha na outbox (PENDENTE)
    G-->>C: 200 (aprovado)
    loop a cada 2 s
        P->>DB: busca PENDENTES
        P->>MQ: publica (persistente, mandatory) e espera confirmação
        MQ-->>P: ack
        P->>DB: marca PUBLICADA
    end
    MQ->>R: entrega da fila registro.planos-aprovados
    R->>DR: grava (se o eventoId ainda não existe)
    R-->>MQ: ack (só depois de gravar)
```

A aprovação continua sendo uma operação **local e atômica** (plano + reservas + intenção de envio). A gravação no registro acontece depois: o registro pode ficar alguns segundos atrasado em relação à aprovação. Essa é a **consistência eventual** aceita pelo enunciado, sem transação distribuída entre os bancos e o RabbitMQ.

## 2. Produtor (gestão)

| Peça | Papel |
| --- | --- |
| `NotificacaoAprovacaoOutboxAdapter` | implementa `NotificacaoAprovacaoPort` (etapa 1); grava o JSON da mensagem na tabela `outbox_aprovacoes` **na mesma transação** da aprovação (`Propagation.MANDATORY`) |
| `V8__outbox_das_aprovacoes.sql` | tabela da outbox: `situacao` (PENDENTE/PUBLICADA), `tentativas`, `ultima_tentativa_em`, `publicado_em`, `ultimo_erro`; `plano_id` único |
| `ProcessadorOutbox` + `AgendadorDaOutbox` | a cada 2 s publica as pendentes em ordem; cada envio é uma **tentativa**; só a confirmação do broker marca **PUBLICADA** |
| `CanalRabbitMQ` | publisher confirms (modo simple, espera até 5 s), `mandatory` + returns (mensagem sem fila = falha), mensagem persistente |
| `RegistrarAprovacoesExistentesUseCase` | ao iniciar, coloca na outbox as aprovações que ainda não estão lá (os 5 planos aprovados da carga inicial), com o mesmo `eventoId` estável; repete até conseguir (precisa do cadastro para montar os trechos) |
| `GET /api/admin/outbox` | diagnóstico: situação, tentativas, último erro de cada aprovação |
| `POST /api/admin/outbox/publicacao` | força uma rodada de publicação |
| `POST /api/admin/outbox/{planoId}/reenvio` | publica de novo a mesma mensagem (mesmo `eventoId`) |

### Por que outbox transacional

| Alternativa | Problema |
| --- | --- |
| Publicar no RabbitMQ dentro do caso de uso, antes do commit | Se o commit falhar depois, o registro recebe uma aprovação que não existiu |
| Publicar depois do commit, direto | Se a aplicação ou o broker caírem entre o commit e a publicação, a aprovação é esquecida |
| Transação distribuída (XA) | Não suportada pelo RabbitMQ; complexa e desnecessária (o enunciado aceita consistência eventual) |
| **Outbox** (escolhida) | A intenção de envio é gravada junto com a aprovação; a publicação é repetida até ser confirmada. O custo é poder publicar mais de uma vez, resolvido com consumidor idempotente |

### Falhas tratadas no produtor

| Falha | O que acontece |
| --- | --- |
| RabbitMQ parado durante a aprovação | A aprovação funciona normalmente (só grava no banco). A mensagem fica PENDENTE, com `tentativas` crescendo e `ultimo_erro` preenchido; é publicada quando o broker volta |
| Gestão cai depois de aprovar e antes de publicar | Ao reiniciar, a linha PENDENTE continua no banco e é publicada |
| Gestão cai depois da confirmação e antes de marcar PUBLICADA | A mensagem é publicada de novo; o consumidor descarta a repetição |
| Broker aceita mas não há fila ligada | A mensagem volta (`mandatory`); conta como falha e é repetida |

## 3. Consumidor (registro)

- `ConsumidorPlanosAprovados` (`@RabbitListener` na fila `registro.planos-aprovados`), modo de confirmação automático: o **ack só acontece se o método terminar sem erro**, depois do commit da gravação.
- **Idempotência:** antes de gravar, verifica `eventoId` e `planoId`; o banco também tem chave primária no `eventoId` e `UNIQUE` no `planoId`. Mensagem repetida é confirmada sem criar registro e contada em `duplicadasIgnoradasDesdeAInicializacao`.
- **Mensagem fora do contrato** (versão desconhecida, JSON inválido, campos obrigatórios ausentes): rejeitada sem recolocar na fila (`AmqpRejectAndDontRequeueException`) e vai para a fila de falhas.
- **Falha ao gravar** (ex.: banco indisponível): a exceção sobe, o consumo **não é confirmado** e a mensagem vai para a fila de falhas (`default-requeue-rejected=false`), em vez de ficar em laço infinito.
- **Recuperação:** `POST /api/registros/falhas/reprocessamento` devolve as mensagens da fila de falhas para a fila principal. `GET /api/registros/diagnostico` mostra registros gravados, repetições ignoradas, mensagens aguardando e mensagens na fila de falhas. O painel do RabbitMQ (http://localhost:15672) mostra as mesmas filas.
- **Cópia histórica:** a coluna `conteudo` guarda o JSON recebido, devolvido sem alteração em `GET /api/registros/planos/{planoId}` (campo `aprovacao`). A consulta não chama a gestão nem o cadastro.
- **Cancelamento:** libera as reservas na gestão e não altera o registro.

## 4. API do registro

| Operação | Pelo gateway | No serviço |
| --- | --- | --- |
| Listar registros | `GET /api/registros` | `GET /registros` |
| Registro de um plano (com a cópia da mensagem) | `GET /api/registros/planos/{planoId}` | `GET /registros/planos/{planoId}` |
| Diagnóstico | `GET /api/registros/diagnostico` | `GET /registros/diagnostico` |
| Reprocessar a fila de falhas | `POST /api/registros/falhas/reprocessamento` | `POST /registros/falhas/reprocessamento` |

Contrato: [registro-aprovacoes.openapi.yaml](../api/registro-aprovacoes.openapi.yaml). Mensagem: [mensagem-plano-aprovado.md](../api/mensagem-plano-aprovado.md).

## 5. Testes

- `OutboxDasAprovacoesTest` (gestão, canal simulado): validação e aprovação malsucedida não gravam intenção de envio; aprovação grava na mesma transação; broker fora do ar mantém PENDENTE com tentativa e erro e depois publica; reenvio publica a mesma mensagem; carga inicial entra uma única vez.
- `ConsumidorPlanosAprovadosTest` (registro, sem broker): cópia integral, repetição não duplica (por evento e por plano), mensagem fora do contrato é rejeitada para a fila de falhas.

## 6. Como demonstrar (itens 5 a 11 da seção 7)

Veja o roteiro completo em [roteiro-demonstracao.md](roteiro-demonstracao.md).
