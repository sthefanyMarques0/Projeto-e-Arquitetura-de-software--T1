-- Banco do microsserviço de registro. Guarda o histórico das aprovações recebidas pelo RabbitMQ.
-- evento_id (chave) e plano_id (único) garantem um único registro por aprovação, mesmo com reenvios.
CREATE TABLE registros_aprovacao (
    evento_id VARCHAR(36) PRIMARY KEY,
    versao_contrato INTEGER NOT NULL,
    plano_id BIGINT NOT NULL,
    aprovado_em TIMESTAMP NOT NULL,
    criador VARCHAR(100),
    piloto_id BIGINT,
    piloto_nome VARCHAR(255),
    prefixo_aeronave VARCHAR(255),
    categoria_aeronave VARCHAR(50),
    origem VARCHAR(10),
    destino VARCHAR(10),
    partida_prevista TIMESTAMP,
    chegada_prevista_destino TIMESTAMP,
    quantidade_trechos INTEGER NOT NULL,
    conteudo CLOB NOT NULL,
    recebido_em TIMESTAMP NOT NULL,
    CONSTRAINT uk_registro_plano UNIQUE (plano_id)
);
