-- Parte 2, etapa 4: outbox transacional das aprovações.
-- A linha é gravada na MESMA transação que aprova o plano e grava as reservas, guardando a intenção de envio.
-- Um processo separado publica no RabbitMQ e só marca PUBLICADA depois da confirmação do broker.
CREATE TABLE outbox_aprovacoes (
    evento_id VARCHAR(36) PRIMARY KEY,
    plano_id BIGINT NOT NULL,
    tipo VARCHAR(50) NOT NULL,
    versao_contrato INTEGER NOT NULL,
    payload CLOB NOT NULL,
    criado_em TIMESTAMP NOT NULL,
    situacao VARCHAR(20) NOT NULL,
    tentativas INTEGER DEFAULT 0 NOT NULL,
    ultima_tentativa_em TIMESTAMP,
    publicado_em TIMESTAMP,
    ultimo_erro VARCHAR(1000),
    -- um plano é aprovado no máximo uma vez: no máximo uma mensagem de aprovação por plano
    CONSTRAINT uk_outbox_plano UNIQUE (plano_id),
    CONSTRAINT ck_outbox_situacao CHECK (situacao IN ('PENDENTE', 'PUBLICADA'))
);
CREATE INDEX ix_outbox_pendentes ON outbox_aprovacoes (situacao, criado_em);
