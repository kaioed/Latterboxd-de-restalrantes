-- Etapa 2: usuários e autoria dos restaurantes.

CREATE TABLE usuario (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome        VARCHAR(80)  NOT NULL,
    -- Guardado sempre em minúsculas (o service normaliza), por isso o UNIQUE basta
    email       VARCHAR(254) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    foto_url    VARCHAR(500),
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT uk_usuario_email UNIQUE (email)
);

-- Restaurantes cadastrados na etapa 1 ficam sem autor (NULL).
ALTER TABLE restaurante
    ADD COLUMN criado_por_id BIGINT REFERENCES usuario (id);

CREATE INDEX ix_restaurante_criado_por ON restaurante (criado_por_id);
