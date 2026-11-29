# Etapa 1 — Diagnóstico dos acoplamentos e preparação para a extração

Este documento registra a análise do monólito da parte 1 antes da distribuição, as alterações feitas para isolar as responsabilidades que serão extraídas e as evidências de que os fluxos anteriores continuam funcionando.

A arquitetura hexagonal da parte 1 foi mantida. Ela já separava domínio, casos de uso e adaptadores; o trabalho desta etapa foi **estreitar os contratos** entre a gestão dos planos e as duas responsabilidades que vão sair do processo: o cadastro da rede aérea (etapa 3) e o registro das aprovações (etapa 4).

## 1. Pontos que consultam aeroportos, vagas e aerovias

| Ponto | O que consulta | Para quê |
| --- | --- | --- |
| `ReferenciasDoPlano.aeroporto/aerovia` | aeroporto por código, aerovia por id | criar e editar plano (origem e destino), definir percurso, consultar disponibilidade |
| `PlanoDeVooJpaAdapter.toDomain` | aeroportos de origem e destino, aerovia de cada trecho | reconstituir o agregado lido do banco |
| `ServicoValidacaoPlano` (domínio) | vagas cadastradas do aeroporto de pouso (`Aeroporto.possuiVaga`) | validar se a vaga pretendida existe |
| `ServicoDisponibilidade` (domínio) | vagas cadastradas do aeroporto | listar vagas livres no período |
| `Trecho.criar` / `Aerovia.duracaoPara` (domínio) | distância, origem e destino da aerovia | calcular chegada, continuidade e autonomia |
| `ConsultarAeroportosUseCase`, `ConsultarAeroviasUseCase`, `CadastrarAeroportoUseCase`, `CadastrarAeroviaUseCase`, `RedeAereaController` | tabelas `aeroportos` e `aerovias` | API de cadastro e consulta da rede (vai inteira para o novo serviço) |

O domínio recebe objetos `Aeroporto` e `Aerovia` já montados e não sabe de onde vêm. O acoplamento estava nos **casos de uso e no adaptador de persistência dos planos**, que dependiam diretamente das portas do cadastro local (`ConsultaAeroportosPort`, `ConsultaAeroviasPort`), as mesmas que também gravavam (`salvar`).

## 2. Dependências de entidades, repositórios, tabelas e chaves estrangeiras

- **Código:** `AeroportoEntity`, `AeroviaEntity`, `AeroportoJpaRepository`, `AeroviaJpaRepository`, `ConsultaAeroportosJpaAdapter`, `ConsultaAeroviasJpaAdapter`, `RedeAereaPersistenceMapper`.
- **Tabelas:** `aeroportos` (com `vagas` como quantidade) e `aerovias`.
- **Chaves estrangeiras que impedem separar os bancos:**
  - `aerovias.origem_codigo` e `aerovias.destino_codigo` → `aeroportos`;
  - `planos_de_voo.origem_codigo` e `planos_de_voo.destino_codigo` → `aeroportos`;
  - `trechos.aerovia_id` → `aerovias`;
  - `reservas.aerovia_id` → `aerovias` e `reservas.aeroporto_codigo` → `aeroportos`.
- **Vagas sem identidade própria:** o aeroporto guardava só a quantidade (as vagas eram implicitamente 1..N). O enunciado da parte 2 exige vagas identificáveis no cadastro, separadas da ocupação.

## 3. Pontos em que uma aprovação é confirmada

Somente em `AprovarPlanoUseCase.aprovar`: depois de revalidar no instante atual, gravar todas as reservas (`ReservaPort.registrar`, com `saveAllAndFlush` para disparar as restrições `UNIQUE` dentro da transação) e gravar o plano como `APROVADO`. O commit acontece ao final do método `@Transactional`. Validar, criar, editar e aprovações que falham nunca chegam a esse ponto.

## 4. Limites transacionais

| Operação | Dentro da transação | Observação |
| --- | --- | --- |
| Aprovar | revalidação, todas as reservas, situação do plano e, a partir desta etapa, o registro da notificação | tudo ou nada; o banco impede reserva dupla |
| Cancelar | situação do plano e liberação das reservas | não gera notificação (não exigido) |
| Definir percurso, editar, abandonar | somente o plano | não reservam nada |
| Validar | somente leitura | não reserva nem notifica |

As consultas à rede aérea feitas durante a aprovação acontecem **antes** de qualquer gravação. Se faltar um dado da rede, a exceção desfaz a transação e nada é reservado.

## 5. Contratos definidos nesta etapa

### 5.1 Consulta da rede aérea: `RedeAereaPort`

```java
public interface RedeAereaPort {
    Optional<Aeroporto> buscarAeroporto(String codigo);
    Optional<Aerovia> buscarAerovia(String id);
}
```

- `Optional.empty()` significa que o recurso **não existe** (resulta em 404 na API da gestão).
- `RedeAereaIndisponivelException` significa que **não foi possível obter** o dado (resulta em 503). Essa distinção já está no contrato antes de existir HTTP.
- Só leitura: a gestão não cadastra rede aérea. Os casos de uso de cadastro continuam usando as portas locais apenas até a extração.
- Implementação nesta etapa: `RedeAereaLocalAdapter` (banco local). Na etapa 3: adaptador HTTP para o microsserviço de cadastro, sem tocar em casos de uso nem domínio.

### 5.2 Comunicação da aprovação: `NotificacaoAprovacaoPort`

```java
public interface NotificacaoAprovacaoPort {
    void aprovacaoEfetivada(AprovacaoEfetivada aprovacao);
}
```

- Chamada pelo caso de uso **dentro da transação** da aprovação, logo depois de gravar plano e reservas. Se o registro falhar, a aprovação é desfeita.
- `AprovacaoEfetivada` é o contrato da mensagem (versão 1): identificador estável do evento, plano, instante, criador, piloto, aeronave, origem, destino, partida e trechos completos. Ver [mensagem-plano-aprovado.md](../api/mensagem-plano-aprovado.md).
- Implementação nesta etapa: `NotificacaoAprovacaoLogAdapter` (só registra no log). Na etapa 4: outbox transacional e publicação no RabbitMQ.

## 6. Alterações feitas

| O que mudou | Por quê | Mudanças futuras concentradas aqui |
| --- | --- | --- |
| Nova porta `RedeAereaPort` (só leitura) usada por `ReferenciasDoPlano` e `PlanoDeVooJpaAdapter` | Casos de uso e persistência dos planos deixam de depender do cadastro local | Etapa 3 troca só o adaptador |
| `RedeAereaIndisponivelException` → HTTP 503 | Distinguir "não existe" de "não consegui consultar" | Etapa 3 só lança a exceção no adaptador HTTP |
| `Aeroporto` com vagas identificadas por número (`possuiVaga`, `getVagas()` como lista) | Separar cadastro da vaga (existência) de ocupação (reserva) | O cadastro devolve a lista de vagas |
| Nova porta `NotificacaoAprovacaoPort` e evento `AprovacaoEfetivada` chamados no ponto de confirmação | Fixar o momento e o conteúdo da comunicação sem RabbitMQ nos casos de uso | Etapa 4 troca só o adaptador (outbox) |
| `PlanoDeVoo` com `criador` e `aprovadoEm`; cabeçalho `X-Usuario`; 401 sem usuário e 403 para plano de outro usuário | A parte 2 exige controle de propriedade e a mensagem precisa do criador e do instante da aprovação | Regras mantidas pelo gateway (o cabeçalho é repassado) |
| Migração `V6__propriedade_e_instante_da_aprovacao.sql` | Planos existentes passam a pertencer ao usuário `demo`; aprovados recebem um instante de aprovação | — |

O que **não** mudou: regras de percurso, horários, autonomia, ocupação, validação, aprovação, abandono e cancelamento; códigos HTTP anteriores; carga inicial.

## 7. Evidências de que os fluxos anteriores continuam funcionando

- Todos os testes da parte 1 continuam passando, agora informando o usuário `demo` (dono dos planos da carga inicial): `PlanosDeVooIntegracaoTest`, `RoteiroDemonstracaoTest`, `CadastrosIntegracaoTest` e os testes de domínio.
- Novos testes da etapa: `PropriedadeENotificacaoTest` (somente o criador opera; validação e aprovação malsucedida não notificam; aprovação efetivada notifica com os dados do plano; identificador de evento estável) e `domain/RedeEPropriedadeTest` (vagas identificadas, criador obrigatório, instante da aprovação).
- A coleção Postman continua funcionando com o cabeçalho `X-Usuario: demo` nas operações sobre planos.
