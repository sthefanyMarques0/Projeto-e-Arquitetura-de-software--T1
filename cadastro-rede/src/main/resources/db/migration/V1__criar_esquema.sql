-- Banco do microsserviço de cadastro da rede aérea. Só este serviço acessa estas tabelas.

CREATE TABLE aeroportos (
    codigo VARCHAR(10) PRIMARY KEY,
    nome VARCHAR(255) NOT NULL
);

-- Vagas cadastradas (existência e identificação). A ocupação por slot fica na gestão dos planos.
CREATE TABLE aeroporto_vagas (
    aeroporto_codigo VARCHAR(10) NOT NULL REFERENCES aeroportos (codigo),
    numero INTEGER NOT NULL,
    PRIMARY KEY (aeroporto_codigo, numero),
    CONSTRAINT ck_numero_vaga CHECK (numero >= 1)
);

-- Aerovias são imutáveis: a API só inclui; identificador repetido é recusado.
CREATE TABLE aerovias (
    id VARCHAR(20) PRIMARY KEY,
    origem_codigo VARCHAR(10) NOT NULL REFERENCES aeroportos (codigo),
    destino_codigo VARCHAR(10) NOT NULL REFERENCES aeroportos (codigo),
    distancia_km NUMERIC(38, 2) NOT NULL,
    CONSTRAINT ck_distancia_aerovia CHECK (distancia_km > 0),
    CONSTRAINT ck_aerovia_orientada CHECK (origem_codigo <> destino_codigo)
);
CREATE INDEX ix_aerovias_origem ON aerovias (origem_codigo);
CREATE INDEX ix_aerovias_destino ON aerovias (destino_codigo);
