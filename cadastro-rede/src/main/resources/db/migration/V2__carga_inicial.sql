-- Carga inicial: a mesma malha da implementação anterior (POA, FLN, CWB, GRU e R1 a R8).
-- O Flyway executa uma única vez; inclusões feitas depois pela API são preservadas nos reinícios.

INSERT INTO aeroportos (codigo, nome) VALUES
    ('POA', 'Aeroporto Internacional Salgado Filho - Porto Alegre'),
    ('FLN', 'Aeroporto Internacional de Florianópolis/Hercílio Luz'),
    ('CWB', 'Aeroporto Internacional Afonso Pena - Curitiba'),
    ('GRU', 'Aeroporto Internacional de São Paulo/Guarulhos');

-- Vagas numeradas de 1 até a quantidade que cada aeroporto tinha na parte 1.
INSERT INTO aeroporto_vagas (aeroporto_codigo, numero) SELECT 'POA', X FROM SYSTEM_RANGE(1, 41);
INSERT INTO aeroporto_vagas (aeroporto_codigo, numero) SELECT 'FLN', X FROM SYSTEM_RANGE(1, 16);
INSERT INTO aeroporto_vagas (aeroporto_codigo, numero) SELECT 'CWB', X FROM SYSTEM_RANGE(1, 26);
INSERT INTO aeroporto_vagas (aeroporto_codigo, numero) SELECT 'GRU', X FROM SYSTEM_RANGE(1, 115);

INSERT INTO aerovias (id, origem_codigo, destino_codigo, distancia_km) VALUES
    ('R1', 'POA', 'FLN', 363),
    ('R2', 'POA', 'GRU', 865),
    ('R3', 'GRU', 'POA', 865),
    ('R4', 'FLN', 'CWB', 245),
    ('R5', 'CWB', 'FLN', 245),
    ('R6', 'CWB', 'GRU', 360),
    ('R7', 'GRU', 'CWB', 360),
    ('R8', 'FLN', 'POA', 363);
