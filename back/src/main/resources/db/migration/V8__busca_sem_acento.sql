-- Busca de restaurante pelo nome "de qualquer jeito": sem diferenciar maiúsculas,
-- ignorando acentos e tolerando pequenos erros de digitação ("bolsole" acha "Boussolé").

-- unaccent: tira os acentos ("Boussolé" -> "Boussole")
CREATE EXTENSION IF NOT EXISTS unaccent;
-- pg_trgm: compara textos por pedaços de 3 letras e diz o quanto se parecem (0 a 1)
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Nome em minúsculas e sem acento. IMMUTABLE (mesma entrada = mesma saída) para poder
-- ser usada num índice; o dicionário vai com o nome completo para isso ser verdade.
CREATE OR REPLACE FUNCTION sem_acento(texto text) RETURNS text
    LANGUAGE sql IMMUTABLE PARALLEL SAFE STRICT
AS $$ SELECT public.unaccent('public.unaccent'::regdictionary, lower(texto)) $$;

-- Índice de trigramas: deixa a busca por parte do nome rápida mesmo com muitos restaurantes
CREATE INDEX idx_restaurante_nome_sem_acento ON restaurante USING gin (sem_acento(nome) gin_trgm_ops);
