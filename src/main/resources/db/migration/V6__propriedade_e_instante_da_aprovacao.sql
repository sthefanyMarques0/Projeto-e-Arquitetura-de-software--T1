-- Parte 2, etapa 1: propriedade dos planos e instante em que a aprovação foi efetivada.
-- Planos existentes passam a pertencer ao usuário de demonstração "demo".
ALTER TABLE planos_de_voo ADD COLUMN criador VARCHAR(100) DEFAULT 'demo' NOT NULL;
ALTER TABLE planos_de_voo ADD COLUMN aprovado_em TIMESTAMP;

-- Os planos aprovados da carga inicial não têm o instante real da aprovação: usa-se 7 dias antes da partida.
UPDATE planos_de_voo SET aprovado_em = DATEADD('DAY', -7, partida_prevista)
 WHERE situacao IN ('APROVADO', 'CANCELADO');
