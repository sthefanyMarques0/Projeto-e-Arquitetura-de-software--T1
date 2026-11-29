# Roteiro de demonstração — parte 2

Os 11 itens da seção 7 do enunciado, na ordem, com o que fazer e o que observar. As requisições estão na coleção Postman [`planos-de-voo.postman_collection.json`](../api/planos-de-voo.postman_collection.json) (`baseUrl = http://localhost:8081`, o gateway). Os passos que exigem parar um serviço estão marcados com ⏸.

## Preparação (antes da apresentação)

1. Docker Desktop aberto; JDK 25 no `JAVA_HOME` do PowerShell.
2. Dados limpos: apagar `gestao-planos\data`, `cadastro-rede\data` e `registro-aprovacoes\data` (e, se quiser filas vazias, `docker compose -f infra\docker-compose.yml down -v`).
3. `.\scripts\iniciar.ps1` na raiz. Esperar ~40 s.
4. Conferir: http://localhost:8761 com `API-GATEWAY`, `GESTAO-PLANOS`, `CADASTRO-REDE` e `REGISTRO-APROVACOES`; http://localhost:15672 (planos/planos) com a fila `registro.planos-aprovados`.
5. Para parar um serviço: fechar a janela dele (ou Ctrl+C). Para subir de novo: `.\mvnw.cmd -pl <pasta> spring-boot:run`.

| # | Item do enunciado | Como demonstrar | O que observar |
| --- | --- | --- | --- |
| 1 | Backend preparado para extração | Mostrar `docs/parte2/etapa-1-diagnostico.md`, as interfaces `RedeAereaPort` e `NotificacaoAprovacaoPort` e o `git log --oneline` com as tags `etapa-1` a `etapa-4`. Rodar a pasta **1** a **8** do Postman | Casos de uso e domínio não mudaram nas etapas 2–4; regras da parte 1 com os mesmos resultados |
| 2 | Gateway e Eureka | Painel do Eureka; pasta **10**: instâncias registradas, rotas do gateway, caminho sem rota (404). Opcional: 2ª instância da gestão (`--server.port=8094`) aparece no Eureka | Cliente só conhece a porta 8081; nomes lógicos resolvidos pelo Eureka |
| 3 | Inclusão e consulta no cadastro, com cliente independente | Pasta **11**: consultas direto em `http://localhost:8092` (sem gateway), inclusão de REC (vagas 1, 2, 3, 10) e R10 pelo gateway | Cadastro funciona sozinho; o gateway reescreve `/api/aeroportos` → `/aeroportos` |
| 4 | Plano com dados obtidos por HTTP e cadastro indisponível | Pasta **11**: plano FLN→REC, vaga 4 inválida ("vagas cadastradas: [1, 2, 3, 10]"), vaga 10 válida. ⏸ Parar o cadastro e repetir validar/aprovar | **503** com a causa; reservas vazias; subir o cadastro → volta a validar |
| 5 | Aprovação, reservas locais e registro pelo RabbitMQ | Pasta **3** (aprovar plano 7 → reservas), depois pasta **12**: outbox PUBLICADA, `GET /api/registros/planos/7` | Reservas na gestão; registro com a cópia da mensagem alguns segundos depois |
| 6 | Sem registro para validação e aprovação malsucedida | Pasta **12**: registro do plano 6 (aprovação recusada na pasta 4) e do plano novo da pasta 5 (validado e abandonado) | **404** nos dois; outbox sem linha para eles |
| 7 | Aprovação com consumidor parado | ⏸ Parar o **registro**. Pasta **13**: criar, definir percurso e aprovar o plano D (200); outbox PUBLICADA; no painel do RabbitMQ a fila tem 1 mensagem. Subir o registro | A aprovação não depende do consumidor; a mensagem espera na fila durável e é processada ao voltar |
| 8 | Recuperação após broker parado ou produtor interrompido | ⏸ `docker compose -f infra\docker-compose.yml stop`. Pasta **13**: aprovar o plano E (200); `GET /api/admin/outbox` mostra PENDENTE, `tentativas` subindo e `ultimoErro`. `docker compose ... start` → em segundos vira PUBLICADA e o registro aparece. Variação "produtor interrompido": aprovar com o broker parado, fechar a gestão, subir o broker, subir a gestão → a linha PENDENTE é publicada | A aprovação e a intenção de envio ficam no banco da gestão; nada é esquecido |
| 9 | Reenvio sem duplicar | Pasta **12**: reenvio do plano 7, publicar, diagnóstico | `duplicadasIgnoradasDesdeAInicializacao` sobe; continua um registro do plano 7 |
| 10 | Cancelamento futuro com liberação e registro preservado | Pasta **3** (cancelar plano 7 → reservas vazias) e pasta **12** (`GET /api/registros/planos/7`) | Reservas liberadas na gestão; o registro da aprovação continua |
| 11 | Persistência após reinício | Fechar todas as aplicações e o broker (`stop`); subir tudo de novo; repetir `GET /api/planos/7`, `GET /api/aeroportos/REC`, `GET /api/registros` | Plano cancelado, REC/R10 e registros continuam (H2 em arquivo; fila durável) |

## Perguntas prováveis

| Pergunta | Resposta curta |
| --- | --- |
| Por que outbox? | A intenção de envio nasce na mesma transação da aprovação; publicar antes ou depois do commit pode gerar mensagem falsa ou esquecida (D28) |
| E se publicar duas vezes? | O `eventoId` é estável por plano; o registro tem chave no `eventoId` e `UNIQUE` no `planoId` e ignora a repetição (D29) |
| Como sabe que publicou? | Publisher confirms + mandatory: só a confirmação do broker marca PUBLICADA; tentativas ficam contadas à parte |
| E se a gravação no registro falhar? | O consumo não é confirmado; a mensagem vai para a fila de falhas e pode ser reprocessada (`POST /api/registros/falhas/reprocessamento`) |
| A gestão ainda tem tabela de aeroportos? | Não. A V7 removeu as tabelas e as chaves estrangeiras; ficam só os identificadores (D25) |
| Como diferencia 404 de 503? | 404 do cadastro vira `Optional.empty()`; conexão recusada, tempo esgotado, 5xx ou nenhuma instância viram `RedeAereaIndisponivelException` → 503 |
| Os dois bancos podem ficar inconsistentes? | Por alguns segundos sim (consistência eventual), nunca de forma permanente: a outbox repete até confirmar |
