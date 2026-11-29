# Modelo de domínio

## Gestão dos planos

![Modelo de domínio](diagrama-dominio.png)

Fonte PlantUML: [`diagrama-dominio.puml`](diagrama-dominio.puml).

## Principais decisões de modelagem

- **`PlanoDeVoo` é a raiz do agregado** que contém os `Trecho`s. Toda alteração passa por ele (`alterarDados`, `definirPercurso`, `aprovar`, `abandonar`, `cancelar`), e ele recusa mudanças fora de `EM_EDICAO`.
- **`Trecho` calcula a própria chegada** a partir da aerovia e da aeronave: `ceil(distância / velocidade × 3600)` segundos. Assim a chegada nunca vem do cliente.
- **`Aeronave` é abstrata**; cada categoria é uma subclasse com sua regra de operação. A validação usa só `permiteOperar`, sem conhecer as categorias.
- **`Periodo` e `Slot` são objetos de valor** que concentram a regra de slots `[início, fim)` de uma hora alinhados à hora cheia.
- **`Reserva` referencia o plano pelo identificador**, não pelo objeto, para não puxar o agregado do plano ao consultar ocupação.
- **Serviços de domínio** recebem as reservas existentes como parâmetro, sem acessar o banco: o caso de uso as carrega pela porta de saída.
- **Pilotos e aeronaves** continuam na gestão (carga inicial e cadastro pela API).
- **Parte 2 — rede aérea extraída:** `Aeroporto` e `Aerovia` passaram a pertencer ao microsserviço `cadastro-rede`. Na gestão eles são uma cópia de leitura obtida pela porta `RedeAereaPort` (HTTP); planos, trechos e reservas guardam só os identificadores. O `Aeroporto` tem **vagas identificadas por número** (`possuiVaga`, `getVagas`), separando a existência da vaga (cadastro) da ocupação por slot (`Reserva`, na gestão).
- **Parte 2 — propriedade e aprovação:** `PlanoDeVoo` guarda o `criador` (somente ele opera sobre o plano, `garantirCriador`) e o instante `aprovadoEm`, que compõe a mensagem de aprovação.

## Cadastro da rede aérea (microsserviço)

![Domínio do cadastro](diagrama-dominio-cadastro.png)

Fonte: [`diagrama-dominio-cadastro.puml`](diagrama-dominio-cadastro.puml). Aeroporto com vagas identificadas; aerovia imutável que liga dois aeroportos do próprio serviço.

## Registro das aprovações (microsserviço)

![Domínio do registro](diagrama-dominio-registro.png)

Fonte: [`diagrama-dominio-registro.puml`](diagrama-dominio-registro.puml). Cada registro é a cópia histórica de uma aprovação, criada a partir da mensagem v1 de forma idempotente.
